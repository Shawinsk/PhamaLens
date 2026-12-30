package com.pharmalens.app.ui.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.pharmalens.app.data.local.AppPreferences
import com.pharmalens.app.data.local.AppSettings
import com.pharmalens.app.data.local.PharmaLensDatabase
import com.pharmalens.app.data.local.entity.InventoryItemEntity
import com.pharmalens.app.data.local.entity.IssueRecordEntity
import com.pharmalens.app.data.local.entity.PrescriptionEntity
import com.pharmalens.app.data.local.entity.PrescriptionLineEntity
import com.pharmalens.app.data.local.entity.PrescriptionWithLines
import com.pharmalens.app.data.model.AiParsedLine
import com.pharmalens.app.data.model.AiParsedPrescription
import com.pharmalens.app.data.model.HeldLineSummary
import com.pharmalens.app.data.model.IssueMode
import com.pharmalens.app.data.model.PrescriptionPriority
import com.pharmalens.app.data.model.StockDeduction
import com.pharmalens.app.data.repository.PharmaLensRepository
import com.pharmalens.app.data.repository.PrescriptionIntakeResult
import com.pharmalens.app.util.ShelfSpeaker
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.io.File

sealed interface AiScanState {
    data object Idle : AiScanState
    data object Analyzing : AiScanState
    data class NeedsManualEntry(val imagePath: String, val message: String) : AiScanState
    data class DuplicateDetected(
        val parsed: AiParsedPrescription,
        val resolvedDate: String,
        val imageUri: String?,
        val existing: PrescriptionWithLines
    ) : AiScanState
    data class Error(val message: String) : AiScanState
}

/**
 * Shared ViewModel managing all PharmaLens screens, Room flows, TTS,
 * pharmacy inventory management, duplicate check, and AI intake.
 */
class PharmaLensViewModel(application: Application) : AndroidViewModel(application) {

    private val preferences = AppPreferences(application)
    private val database = PharmaLensDatabase.getInstance(application)
    val repository = PharmaLensRepository(database.dao(), preferences)
    private val speaker = ShelfSpeaker(application)

    val settings: StateFlow<AppSettings> = preferences.settings

    val inventory: StateFlow<List<InventoryItemEntity>> = repository.inventory
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val prescriptions: StateFlow<List<PrescriptionWithLines>> = repository.prescriptions
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val issueRecords: StateFlow<List<IssueRecordEntity>> = repository.issueRecords
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    private val _aiScanState = MutableStateFlow<AiScanState>(AiScanState.Idle)
    val aiScanState: StateFlow<AiScanState> = _aiScanState.asStateFlow()

    init {
        viewModelScope.launch {
            repository.ensureSeeded()
        }
    }

    fun observePrescription(id: String) = repository.observePrescription(id)

    fun speakShelfLocation(text: String) {
        if (settings.value.soundEnabled) {
            speaker.speak(text)
        }
    }

    fun toggleSound() {
        val enabled = preferences.toggleSound()
        if (!enabled) {
            speaker.stop()
        }
    }

    fun updateSettings(
        pharmacistName: String,
        soundEnabled: Boolean,
        geminiApiKey: String,
        supabaseUrl: String,
        supabaseAnonKey: String
    ) {
        preferences.updateSettings(
            pharmacistName = pharmacistName,
            soundEnabled = soundEnabled,
            geminiApiKey = geminiApiKey,
            supabaseUrl = supabaseUrl,
            supabaseAnonKey = supabaseAnonKey
        )
    }

    fun confirmLine(
        prescriptionId: String,
        line: PrescriptionLineEntity,
        quantity: Int,
        selectedStrength: String?,
        updatedFields: PrescriptionLineEntity = line
    ) {
        viewModelScope.launch {
            repository.confirmLine(prescriptionId, line, quantity, selectedStrength, updatedFields)
        }
    }

    fun holdLine(
        prescriptionId: String,
        line: PrescriptionLineEntity,
        reason: String
    ) {
        viewModelScope.launch {
            repository.holdExistingLine(prescriptionId, line, reason)
        }
    }

    fun commitIssue(
        prescription: PrescriptionEntity,
        deductions: List<StockDeduction>,
        heldSummaries: List<HeldLineSummary>,
        mode: IssueMode,
        pharmacistName: String,
        totalLines: Int,
        onCommitted: (IssueRecordEntity) -> Unit
    ) {
        viewModelScope.launch {
            val record = repository.commitIssue(
                prescription = prescription,
                deductions = deductions,
                heldSummaries = heldSummaries,
                mode = mode,
                pharmacistName = pharmacistName,
                totalLines = totalLines
            )
            onCommitted(record)
        }
    }

    fun updateStock(itemId: String, newStock: Int) {
        viewModelScope.launch {
            repository.updateStockQuantity(itemId, newStock)
        }
    }

    fun saveInventoryItem(item: InventoryItemEntity) {
        viewModelScope.launch {
            repository.saveInventoryItem(item)
        }
    }

    fun deleteInventoryItem(itemId: String) {
        viewModelScope.launch {
            repository.deleteInventoryItem(itemId)
        }
    }

    fun resetDemoData() {
        viewModelScope.launch {
            repository.resetDemoData()
        }
    }

    fun processCapturedImage(
        imageFile: File,
        onPrescriptionCreated: (String) -> Unit
    ) {
        if (!settings.value.isGeminiConfigured) {
            _aiScanState.value = AiScanState.NeedsManualEntry(
                imagePath = imageFile.absolutePath,
                message = "Photo saved. Configure a Gemini API key in Settings for Live AI reading, or enter the prescription lines manually below."
            )
            return
        }

        viewModelScope.launch {
            _aiScanState.value = AiScanState.Analyzing
            val result = repository.createPrescriptionFromImageWithAi(imageFile)
            result.fold(
                onSuccess = { intake ->
                    when (intake) {
                        is PrescriptionIntakeResult.Created -> {
                            _aiScanState.value = AiScanState.Idle
                            onPrescriptionCreated(intake.prescriptionId)
                        }
                        is PrescriptionIntakeResult.Duplicate -> {
                            _aiScanState.value = AiScanState.DuplicateDetected(
                                parsed = intake.parsed,
                                resolvedDate = intake.resolvedDate,
                                imageUri = intake.imageUri,
                                existing = intake.existing
                            )
                        }
                    }
                },
                onFailure = { err ->
                    _aiScanState.value = AiScanState.NeedsManualEntry(
                        imagePath = imageFile.absolutePath,
                        message = "Live AI reading could not complete (${err.message ?: "network error"}). You can still enter lines manually."
                    )
                }
            )
        }
    }

    fun submitManualPrescription(
        patientName: String,
        patientAge: Int,
        doctorName: String,
        clinicName: String,
        prescriptionDate: String,
        priority: PrescriptionPriority,
        lines: List<AiParsedLine>,
        imageUri: String?,
        onCreated: (String) -> Unit
    ) {
        viewModelScope.launch {
            when (
                val intake = repository.createManualPrescription(
                    patientName = patientName,
                    patientAge = patientAge,
                    doctorName = doctorName,
                    clinicName = clinicName,
                    prescriptionDate = prescriptionDate,
                    priority = priority,
                    lines = lines,
                    imageUri = imageUri
                )
            ) {
                is PrescriptionIntakeResult.Created -> {
                    _aiScanState.value = AiScanState.Idle
                    onCreated(intake.prescriptionId)
                }
                is PrescriptionIntakeResult.Duplicate -> {
                    _aiScanState.value = AiScanState.DuplicateDetected(
                        parsed = intake.parsed,
                        resolvedDate = intake.resolvedDate,
                        imageUri = intake.imageUri,
                        existing = intake.existing
                    )
                }
            }
        }
    }

    fun saveDuplicateAnyway(
        duplicateState: AiScanState.DuplicateDetected,
        onCreated: (String) -> Unit
    ) {
        viewModelScope.launch {
            val rxId = repository.forceSaveParsedPrescription(
                parsed = duplicateState.parsed,
                resolvedDate = duplicateState.resolvedDate,
                imageUri = duplicateState.imageUri
            )
            _aiScanState.value = AiScanState.Idle
            onCreated(rxId)
        }
    }

    fun resetScanState() {
        _aiScanState.value = AiScanState.Idle
    }

    suspend fun testSupabase(url: String, key: String): Result<Boolean> =
        repository.testSupabaseConnection(url, key)

    override fun onCleared() {
        super.onCleared()
        speaker.shutdown()
    }
}
