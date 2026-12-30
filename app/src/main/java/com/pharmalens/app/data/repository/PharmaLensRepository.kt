package com.pharmalens.app.data.repository

import com.pharmalens.app.data.local.AppPreferences
import com.pharmalens.app.data.local.BrandBookSeedData
import com.pharmalens.app.data.local.dao.PharmaLensDao
import com.pharmalens.app.data.local.entity.InventoryItemEntity
import com.pharmalens.app.data.local.entity.IssueRecordEntity
import com.pharmalens.app.data.local.entity.PrescriptionEntity
import com.pharmalens.app.data.local.entity.PrescriptionLineEntity
import com.pharmalens.app.data.local.entity.PrescriptionWithLines
import com.pharmalens.app.data.model.AiParsedLine
import com.pharmalens.app.data.model.AiParsedPrescription
import com.pharmalens.app.data.model.HeldLineSummary
import com.pharmalens.app.data.model.IssueMode
import com.pharmalens.app.data.model.LineMatchStatus
import com.pharmalens.app.data.model.LineReviewDecision
import com.pharmalens.app.data.model.PrescriptionPriority
import com.pharmalens.app.data.model.PrescriptionStatus
import com.pharmalens.app.data.model.StockDeduction
import com.pharmalens.app.data.remote.GeminiPrescriptionReader
import com.pharmalens.app.data.remote.SupabaseSyncClient
import com.pharmalens.app.util.PrescriptionMatcher
import kotlinx.coroutines.flow.Flow
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.UUID

sealed interface PrescriptionIntakeResult {
    data class Created(val prescriptionId: String) : PrescriptionIntakeResult
    data class Duplicate(
        val parsed: AiParsedPrescription,
        val resolvedDate: String,
        val imageUri: String?,
        val existing: PrescriptionWithLines
    ) : PrescriptionIntakeResult
}

/**
 * Central repository coordinating local Room persistence, AI prescription reading,
 * duplicate detection (same patient + same date + same medicines), pharmacy inventory,
 * and optional Supabase synchronization.
 */
class PharmaLensRepository(
    private val dao: PharmaLensDao,
    private val preferences: AppPreferences,
    private val geminiReader: GeminiPrescriptionReader = GeminiPrescriptionReader(),
    private val supabaseSync: SupabaseSyncClient = SupabaseSyncClient()
) {
    private val json = Json { ignoreUnknownKeys = true }

    val inventory: Flow<List<InventoryItemEntity>> = dao.observeInventory()
    val prescriptions: Flow<List<PrescriptionWithLines>> = dao.observePrescriptionsWithLines()
    val issueRecords: Flow<List<IssueRecordEntity>> = dao.observeIssueRecords()

    fun observePrescription(id: String): Flow<PrescriptionWithLines?> =
        dao.observePrescriptionById(id)

    suspend fun ensureSeeded() {
        if (dao.getInventoryCount() == 0) {
            dao.upsertInventoryItems(BrandBookSeedData.initialInventory())
            for ((rx, lines) in BrandBookSeedData.initialPrescriptions()) {
                dao.insertPrescriptionWithLines(rx, lines)
            }
        }
    }

    suspend fun resetDemoData() {
        dao.upsertInventoryItems(BrandBookSeedData.initialInventory())
        for ((rx, lines) in BrandBookSeedData.initialPrescriptions()) {
            dao.insertPrescriptionWithLines(rx, lines)
        }
    }

    suspend fun updateStockQuantity(itemId: String, newStock: Int) {
        dao.updateStockQuantity(itemId, newStock.coerceAtLeast(0))
    }

    suspend fun saveInventoryItem(item: InventoryItemEntity) {
        dao.upsertInventoryItem(item)
    }

    suspend fun deleteInventoryItem(itemId: String) {
        dao.deleteInventoryItem(itemId)
    }

    suspend fun confirmLine(
        prescriptionId: String,
        line: PrescriptionLineEntity,
        confirmedQty: Int,
        selectedStrength: String?,
        updatedFields: PrescriptionLineEntity = line
    ) {
        val inventorySnapshot = dao.getAllInventorySnapshot()
        val resolvedStrength = selectedStrength?.takeIf {
            it.isNotBlank() && it != "Strength unclear"
        } ?: updatedFields.interpretedStrength

        val matchedItem = inventorySnapshot.firstOrNull { item ->
            item.name.equals(updatedFields.interpretedName, ignoreCase = true) &&
                item.strength.equals(resolvedStrength, ignoreCase = true)
        } ?: updatedFields.matchedInventoryId?.let { id -> inventorySnapshot.firstOrNull { it.id == id } }

        val updatedStatus = when {
            matchedItem != null && matchedItem.stockQuantity <= 0 -> LineMatchStatus.OUT_OF_STOCK
            selectedStrength != null && matchedItem != null -> LineMatchStatus.MATCHED
            else -> updatedFields.matchStatus
        }

        dao.updateLineReview(
            lineId = line.id,
            decision = LineReviewDecision.CONFIRMED,
            confirmedQty = confirmedQty.coerceAtLeast(0),
            strength = resolvedStrength,
            matchStatus = updatedStatus,
            matchedInventoryId = matchedItem?.id ?: updatedFields.matchedInventoryId,
            clarificationDetail = updatedFields.clarificationDetail,
            doseText = updatedFields.doseText,
            direction = updatedFields.direction,
            duration = updatedFields.duration,
            mealType = updatedFields.mealType,
            scheduleType = updatedFields.scheduleType,
            sosReason = updatedFields.sosReason,
            morningDose = updatedFields.morningDose,
            afternoonDose = updatedFields.afternoonDose,
            eveningDose = updatedFields.eveningDose,
            nightDose = updatedFields.nightDose,
            atATimeDose = updatedFields.atATimeDose,
            everyHours = updatedFields.everyHours
        )
        dao.updatePrescriptionStatus(prescriptionId, PrescriptionStatus.REVIEWING)
    }

    suspend fun holdExistingLine(
        prescriptionId: String,
        line: PrescriptionLineEntity,
        reason: String
    ) {
        dao.updateLineReview(
            lineId = line.id,
            decision = LineReviewDecision.HELD,
            confirmedQty = 0,
            strength = line.interpretedStrength,
            matchStatus = line.matchStatus,
            matchedInventoryId = line.matchedInventoryId,
            clarificationDetail = reason.trim().ifEmpty { "Held for prescriber clarification." },
            doseText = line.doseText,
            direction = line.direction,
            duration = line.duration,
            mealType = line.mealType,
            scheduleType = line.scheduleType,
            sosReason = line.sosReason,
            morningDose = line.morningDose,
            afternoonDose = line.afternoonDose,
            eveningDose = line.eveningDose,
            nightDose = line.nightDose,
            atATimeDose = line.atATimeDose,
            everyHours = line.everyHours
        )
        dao.updatePrescriptionStatus(prescriptionId, PrescriptionStatus.CLARIFICATION_NEEDED)
    }

    suspend fun commitIssue(
        prescription: PrescriptionEntity,
        deductions: List<StockDeduction>,
        heldSummaries: List<HeldLineSummary>,
        mode: IssueMode,
        pharmacistName: String,
        totalLines: Int
    ): IssueRecordEntity {
        val timestampLabel = SimpleDateFormat("hh:mm a, dd MMM yyyy", Locale.getDefault())
            .format(Date())

        val record = IssueRecordEntity(
            id = "issue-${UUID.randomUUID().toString().take(8)}",
            prescriptionId = prescription.id,
            prescriptionCode = prescription.code,
            patientName = prescription.patientName,
            pharmacistName = pharmacistName.trim().ifEmpty { "Pharmacist on Duty" },
            timestampLabel = timestampLabel,
            mode = mode,
            deductionsJson = json.encodeToString(deductions),
            heldLinesJson = json.encodeToString(heldSummaries),
            totalLinesProcessed = totalLines
        )

        dao.commitIssueAndDeductStock(
            prescriptionId = prescription.id,
            deductions = deductions,
            record = record
        )

        val settings = preferences.settings.value
        if (settings.isSupabaseConfigured) {
            val syncResult = supabaseSync.syncIssueCommit(
                supabaseUrl = settings.supabaseUrl,
                anonKey = settings.supabaseAnonKey,
                record = record,
                deductions = deductions
            )
            if (syncResult.isSuccess) {
                dao.markIssueRecordSynced(record.id)
                return record.copy(syncedToRemote = true)
            }
        }

        return record
    }

    suspend fun createPrescriptionFromImageWithAi(
        imageFile: File
    ): Result<PrescriptionIntakeResult> {
        val apiKey = preferences.settings.value.geminiApiKey
        val parsedResult = geminiReader.parsePrescriptionImage(imageFile, apiKey)
        return parsedResult.map { parsed ->
            checkAndSaveParsedPrescription(parsed, imageUri = imageFile.absolutePath)
        }
    }

    suspend fun createManualPrescription(
        patientName: String,
        patientAge: Int,
        doctorName: String,
        clinicName: String,
        prescriptionDate: String,
        priority: PrescriptionPriority,
        lines: List<AiParsedLine>,
        imageUri: String? = null
    ): PrescriptionIntakeResult {
        val parsed = AiParsedPrescription(
            patientName = patientName.trim().ifEmpty { "Walk-in Patient" },
            patientAge = patientAge,
            doctorName = doctorName.trim().ifEmpty { "Prescriber" },
            clinicName = clinicName.trim().ifEmpty { "Counter Intake" },
            prescriptionDate = prescriptionDate.trim(),
            priority = priority.label,
            lines = lines.mapIndexed { idx, l -> l.copy(lineOrder = idx + 1) }
        )
        return checkAndSaveParsedPrescription(parsed, imageUri = imageUri)
    }

    private suspend fun checkAndSaveParsedPrescription(
        parsed: AiParsedPrescription,
        imageUri: String?
    ): PrescriptionIntakeResult {
        val resolvedDate = parsed.prescriptionDate.ifBlank {
            SimpleDateFormat("yyyy.MM.dd", Locale.getDefault()).format(Date())
        }
        val existingList = dao.getAllPrescriptionsWithLinesSnapshot()
        val duplicate = PrescriptionMatcher.findDuplicatePrescription(
            parsed = parsed,
            resolvedDate = resolvedDate,
            existing = existingList
        )
        if (duplicate != null) {
            return PrescriptionIntakeResult.Duplicate(
                parsed = parsed,
                resolvedDate = resolvedDate,
                imageUri = imageUri,
                existing = duplicate
            )
        }
        val rxId = saveParsedPrescription(parsed, resolvedDate, imageUri)
        return PrescriptionIntakeResult.Created(rxId)
    }

    suspend fun forceSaveParsedPrescription(
        parsed: AiParsedPrescription,
        resolvedDate: String,
        imageUri: String?
    ): String = saveParsedPrescription(parsed, resolvedDate, imageUri)

    private suspend fun saveParsedPrescription(
        parsed: AiParsedPrescription,
        resolvedDate: String,
        imageUri: String?
    ): String {
        val inventorySnapshot = dao.getAllInventorySnapshot()
        val rxId = "rx-${UUID.randomUUID().toString().take(8)}"
        val codeSuffix = (1000..9999).random()

        val rx = PrescriptionEntity(
            id = rxId,
            code = "RX-2026-$codeSuffix",
            patientName = parsed.patientName.ifBlank { "Walk-in Patient" },
            patientAge = parsed.patientAge,
            doctorName = parsed.doctorName.ifBlank { "Prescriber" },
            clinicName = parsed.clinicName.ifBlank { "Outpatient Clinic" },
            date = resolvedDate,
            priority = if (parsed.priority.equals("Urgent", ignoreCase = true)) {
                PrescriptionPriority.URGENT
            } else {
                PrescriptionPriority.NORMAL
            },
            status = PrescriptionStatus.NEW,
            imageUri = imageUri
        )

        val matchedLines = PrescriptionMatcher.matchParsedLines(
            prescriptionId = rxId,
            parsedLines = parsed.lines,
            inventory = inventorySnapshot
        )

        dao.insertPrescriptionWithLines(rx, matchedLines)
        return rxId
    }

    suspend fun testSupabaseConnection(url: String, key: String): Result<Boolean> =
        supabaseSync.pingConnection(url, key)

    fun decodeDeductions(jsonText: String): List<StockDeduction> =
        runCatching { json.decodeFromString<List<StockDeduction>>(jsonText) }.getOrDefault(emptyList())

    fun decodeHeldLines(jsonText: String): List<HeldLineSummary> =
        runCatching { json.decodeFromString<List<HeldLineSummary>>(jsonText) }.getOrDefault(emptyList())
}
