package com.pharmalens.app.ui.screens

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.camera.core.CameraSelector
import androidx.camera.core.ImageCapture
import androidx.camera.core.ImageCaptureException
import androidx.camera.core.Preview
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.view.PreviewView
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.FlashOff
import androidx.compose.material.icons.filled.FlashOn
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material.icons.filled.WarningAmber
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.pharmalens.app.data.local.entity.PrescriptionWithLines
import com.pharmalens.app.data.model.AiParsedLine
import com.pharmalens.app.data.model.PrescriptionPriority
import com.pharmalens.app.ui.components.StatusPill
import com.pharmalens.app.ui.theme.PharmaColors
import com.pharmalens.app.ui.viewmodel.AiScanState
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.concurrent.Executors

/**
 * Prescription intake screen supporting CameraX live capture, gallery upload,
 * Gemini Live AI reading, and rich clinical manual entry fallback.
 */
@Composable
fun CameraCaptureScreen(
    scanState: AiScanState,
    isAiConfigured: Boolean,
    onBack: () -> Unit,
    onImageReady: (File) -> Unit,
    onManualSubmit: (
        patientName: String,
        patientAge: Int,
        doctorName: String,
        clinicName: String,
        prescriptionDate: String,
        priority: PrescriptionPriority,
        lines: List<AiParsedLine>,
        imageUri: String?
    ) -> Unit,
    onOpenExistingPrescription: (PrescriptionWithLines) -> Unit,
    onSaveDuplicateAnyway: (AiScanState.DuplicateDetected) -> Unit,
    onDismissDuplicate: () -> Unit
) {
    val context = LocalContext.current
    var hasCameraPermission by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) ==
                PackageManager.PERMISSION_GRANTED
        )
    }
    var showManualMode by remember { mutableStateOf(false) }

    val permissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        hasCameraPermission = granted
    }

    val galleryLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.PickVisualMedia()
    ) { uri: Uri? ->
        if (uri != null) {
            copyUriToAppStorage(context, uri)?.let { savedFile ->
                onImageReady(savedFile)
            }
        }
    }

    LaunchedEffect(Unit) {
        if (!hasCameraPermission) {
            permissionLauncher.launch(Manifest.permission.CAMERA)
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(PharmaColors.WarmOffWhite)
    ) {
        // Header bar
        Surface(color = PharmaColors.White, border = BorderStroke(1.dp, PharmaColors.LightSage)) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(onClick = onBack) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Back",
                            tint = PharmaColors.DeepTeal
                        )
                    }
                    Text(
                        text = "New prescription",
                        style = MaterialTheme.typography.titleMedium
                    )
                }
                OutlinedButton(
                    onClick = { showManualMode = !showManualMode },
                    shape = RoundedCornerShape(10.dp),
                    border = BorderStroke(1.dp, PharmaColors.LightSage)
                ) {
                    Text(
                        text = if (showManualMode) "Camera" else "Manual entry",
                        fontSize = 12.sp,
                        color = PharmaColors.DeepTeal
                    )
                }
            }
        }

        when {
            scanState is AiScanState.Analyzing -> {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        CircularProgressIndicator(color = PharmaColors.DeepTeal)
                        Spacer(modifier = Modifier.height(16.dp))
                        Text(
                            text = "Reading prescription lines...",
                            style = MaterialTheme.typography.titleMedium
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = "Extracting doctor, medicines in order, duration & cover schedule.",
                            style = MaterialTheme.typography.bodyMedium
                        )
                    }
                }
            }

            scanState is AiScanState.DuplicateDetected -> {
                DuplicatePrescriptionWarning(
                    duplicateState = scanState,
                    onOpenExisting = { onOpenExistingPrescription(scanState.existing) },
                    onSaveAnyway = { onSaveDuplicateAnyway(scanState) },
                    onBackToScan = onDismissDuplicate
                )
            }

            scanState is AiScanState.NeedsManualEntry -> {
                ManualPrescriptionForm(
                    bannerMessage = scanState.message,
                    attachedImagePath = scanState.imagePath,
                    onSubmit = onManualSubmit
                )
            }

            showManualMode -> {
                ManualPrescriptionForm(
                    bannerMessage = if (isAiConfigured) {
                        "Enter prescription lines manually or switch back to Camera for Live AI reading."
                    } else {
                        "Enter written lines manually to generate clinical table & medicine covers."
                    },
                    attachedImagePath = null,
                    onSubmit = onManualSubmit
                )
            }

            else -> {
                CameraPreviewContent(
                    hasPermission = hasCameraPermission,
                    onRequestPermission = { permissionLauncher.launch(Manifest.permission.CAMERA) },
                    onPickGallery = {
                        galleryLauncher.launch(
                            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                        )
                    },
                    onCaptureFile = onImageReady
                )
            }
        }
    }
}

@Composable
private fun CameraPreviewContent(
    hasPermission: Boolean,
    onRequestPermission: () -> Unit,
    onPickGallery: () -> Unit,
    onCaptureFile: (File) -> Unit
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    var flashEnabled by remember { mutableStateOf(false) }
    var imageCapture by remember { mutableStateOf<ImageCapture?>(null) }
    val cameraExecutor = remember { Executors.newSingleThreadExecutor() }

    DisposableEffect(Unit) {
        onDispose { cameraExecutor.shutdown() }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        if (!hasPermission) {
            Surface(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                color = PharmaColors.White,
                border = BorderStroke(1.dp, PharmaColors.LightSage)
            ) {
                Column(
                    modifier = Modifier.padding(24.dp),
                    verticalArrangement = Arrangement.Center,
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Icon(
                        imageVector = Icons.Default.CameraAlt,
                        contentDescription = null,
                        tint = PharmaColors.DeepTeal,
                        modifier = Modifier.size(48.dp)
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                    Text(
                        text = "Camera permission needed",
                        style = MaterialTheme.typography.titleMedium
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = "Allow camera access to photograph handwritten or printed prescriptions, or choose a photo from Gallery.",
                        style = MaterialTheme.typography.bodyMedium
                    )
                    Spacer(modifier = Modifier.height(16.dp))
                    Button(
                        onClick = onRequestPermission,
                        colors = ButtonDefaults.buttonColors(containerColor = PharmaColors.DeepTeal)
                    ) {
                        Text("Allow Camera")
                    }
                }
            }
        } else {
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(18.dp))
                    .background(PharmaColors.DeepTeal)
            ) {
                AndroidView(
                    factory = { ctx ->
                        val previewView = PreviewView(ctx)
                        val providerFuture = ProcessCameraProvider.getInstance(ctx)
                        providerFuture.addListener({
                            val provider = providerFuture.get()
                            val preview = Preview.Builder().build().also {
                                it.surfaceProvider = previewView.surfaceProvider
                            }
                            val capture = ImageCapture.Builder()
                                .setCaptureMode(ImageCapture.CAPTURE_MODE_MAXIMIZE_QUALITY)
                                .setFlashMode(
                                    if (flashEnabled) ImageCapture.FLASH_MODE_ON
                                    else ImageCapture.FLASH_MODE_OFF
                                )
                                .build()
                            imageCapture = capture
                            runCatching {
                                provider.unbindAll()
                                provider.bindToLifecycle(
                                    lifecycleOwner,
                                    CameraSelector.DEFAULT_BACK_CAMERA,
                                    preview,
                                    capture
                                )
                            }
                        }, ContextCompat.getMainExecutor(ctx))
                        previewView
                    },
                    update = {
                        imageCapture?.flashMode = if (flashEnabled) {
                            ImageCapture.FLASH_MODE_ON
                        } else {
                            ImageCapture.FLASH_MODE_OFF
                        }
                    },
                    modifier = Modifier.fillMaxSize()
                )

                IconButton(
                    onClick = { flashEnabled = !flashEnabled },
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(12.dp)
                        .background(PharmaColors.DeepTeal.copy(alpha = 0.7f), CircleShape)
                ) {
                    Icon(
                        imageVector = if (flashEnabled) Icons.Default.FlashOn else Icons.Default.FlashOff,
                        contentDescription = "Toggle flash",
                        tint = PharmaColors.White
                    )
                }

                Surface(
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .padding(12.dp),
                    color = PharmaColors.DeepTeal.copy(alpha = 0.78f),
                    shape = RoundedCornerShape(10.dp)
                ) {
                    Text(
                        text = "Align prescription lines clearly inside the frame",
                        color = PharmaColors.White,
                        fontSize = 12.sp,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                    )
                }
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            OutlinedButton(
                onClick = onPickGallery,
                modifier = Modifier
                    .weight(1f)
                    .height(50.dp),
                shape = RoundedCornerShape(12.dp),
                border = BorderStroke(1.dp, PharmaColors.DeepTeal)
            ) {
                Icon(
                    imageVector = Icons.Default.PhotoLibrary,
                    contentDescription = null,
                    tint = PharmaColors.DeepTeal
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text("Gallery", color = PharmaColors.DeepTeal, fontWeight = FontWeight.SemiBold)
            }

            Button(
                onClick = {
                    val capture = imageCapture ?: return@Button
                    val outputFile = createPrescriptionFile(context)
                    val options = ImageCapture.OutputFileOptions.Builder(outputFile).build()
                    capture.takePicture(
                        options,
                        cameraExecutor,
                        object : ImageCapture.OnImageSavedCallback {
                            override fun onImageSaved(output: ImageCapture.OutputFileResults) {
                                ContextCompat.getMainExecutor(context).execute {
                                    onCaptureFile(outputFile)
                                }
                            }

                            override fun onError(exception: ImageCaptureException) {
                                // Ignore transient capture failure
                            }
                        }
                    )
                },
                enabled = hasPermission && imageCapture != null,
                modifier = Modifier
                    .weight(1.4f)
                    .height(50.dp),
                shape = RoundedCornerShape(12.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = PharmaColors.SoftLime,
                    contentColor = PharmaColors.NewRxText
                )
            ) {
                Icon(Icons.Default.CameraAlt, contentDescription = null)
                Spacer(modifier = Modifier.width(6.dp))
                Text("Capture scan", fontWeight = FontWeight.Bold)
            }
        }
    }
}

private data class DraftLine(
    val medicineName: String = "",
    val strength: String = "",
    val form: String = "Tablet",
    val doseText: String = "",
    val direction: String = "tds",
    val duration: String = "5 days",
    val qty: String = "30",
    val mealType: String = "After meal",
    val scheduleType: String = "DAILY",
    val isUnclear: Boolean = false
)

@Composable
private fun ManualPrescriptionForm(
    bannerMessage: String,
    attachedImagePath: String?,
    onSubmit: (
        patientName: String,
        patientAge: Int,
        doctorName: String,
        clinicName: String,
        prescriptionDate: String,
        priority: PrescriptionPriority,
        lines: List<AiParsedLine>,
        imageUri: String?
    ) -> Unit
) {
    val today = remember { SimpleDateFormat("yyyy.MM.dd", Locale.getDefault()).format(Date()) }
    var patientName by remember { mutableStateOf("") }
    var patientAge by remember { mutableStateOf("") }
    var doctorName by remember { mutableStateOf("") }
    var clinicName by remember { mutableStateOf("") }
    var prescriptionDate by remember { mutableStateOf(today) }
    var isUrgent by remember { mutableStateOf(false) }

    val draftLines = remember {
        mutableStateListOf(
            DraftLine(
                medicineName = "Paracetamol",
                strength = "500 mg",
                form = "Tablet",
                doseText = "1g",
                direction = "tds",
                duration = "5 days",
                qty = "30",
                mealType = "After meal"
            )
        )
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Surface(
            shape = RoundedCornerShape(12.dp),
            color = PharmaColors.AmberStatusBg,
            border = BorderStroke(1.dp, PharmaColors.LightSage)
        ) {
            Text(
                text = bannerMessage,
                fontSize = 13.sp,
                color = PharmaColors.AmberStatusText,
                modifier = Modifier.padding(12.dp)
            )
        }

        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            OutlinedTextField(
                value = patientName,
                onValueChange = { patientName = it },
                label = { Text("Patient name") },
                placeholder = { Text("Mr. Samantha") },
                modifier = Modifier.weight(1.5f),
                singleLine = true
            )
            OutlinedTextField(
                value = patientAge,
                onValueChange = { patientAge = it.filter(Char::isDigit) },
                label = { Text("Age") },
                placeholder = { Text("55") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                modifier = Modifier.weight(0.6f),
                singleLine = true
            )
        }

        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            OutlinedTextField(
                value = doctorName,
                onValueChange = { doctorName = it },
                label = { Text("Doctor name") },
                placeholder = { Text("Dr. Silva") },
                modifier = Modifier.weight(1.2f),
                singleLine = true
            )
            OutlinedTextField(
                value = prescriptionDate,
                onValueChange = { prescriptionDate = it },
                label = { Text("Date") },
                placeholder = { Text("2024.04.15") },
                modifier = Modifier.weight(0.9f),
                singleLine = true
            )
        }

        OutlinedTextField(
            value = clinicName,
            onValueChange = { clinicName = it },
            label = { Text("Clinic / Hospital") },
            placeholder = { Text("Outpatient Clinic") },
            modifier = Modifier.fillMaxWidth(),
            singleLine = true
        )

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text("Mark as Urgent priority", style = MaterialTheme.typography.bodyLarge)
            Switch(checked = isUrgent, onCheckedChange = { isUrgent = it })
        }

        Text(
            text = "Prescription medicines (in order)",
            style = MaterialTheme.typography.titleMedium
        )

        draftLines.forEachIndexed { idx, draft ->
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = PharmaColors.White,
                border = BorderStroke(1.dp, PharmaColors.LightSage)
            ) {
                Column(
                    modifier = Modifier.padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Medicine ${idx + 1}",
                            fontWeight = FontWeight.Bold,
                            fontSize = 13.sp,
                            color = PharmaColors.DeepTeal
                        )
                        if (draftLines.size > 1) {
                            IconButton(
                                onClick = { draftLines.removeAt(idx) },
                                modifier = Modifier.size(28.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.DeleteOutline,
                                    contentDescription = "Remove line",
                                    tint = PharmaColors.MutedSage
                                )
                            }
                        }
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = draft.medicineName,
                            onValueChange = { draftLines[idx] = draft.copy(medicineName = it) },
                            label = { Text("Drug name") },
                            placeholder = { Text("Paracetamol") },
                            modifier = Modifier.weight(1.4f),
                            singleLine = true
                        )
                        OutlinedTextField(
                            value = draft.form,
                            onValueChange = { draftLines[idx] = draft.copy(form = it) },
                            label = { Text("Form") },
                            placeholder = { Text("Tablet") },
                            modifier = Modifier.weight(0.9f),
                            singleLine = true
                        )
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = draft.strength,
                            onValueChange = { draftLines[idx] = draft.copy(strength = it) },
                            label = { Text("Strength") },
                            placeholder = { Text("500 mg") },
                            modifier = Modifier.weight(1f),
                            singleLine = true
                        )
                        OutlinedTextField(
                            value = draft.doseText,
                            onValueChange = { draftLines[idx] = draft.copy(doseText = it) },
                            label = { Text("Dose") },
                            placeholder = { Text("1g / 2 tabs") },
                            modifier = Modifier.weight(1f),
                            singleLine = true
                        )
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = draft.direction,
                            onValueChange = { draftLines[idx] = draft.copy(direction = it) },
                            label = { Text("Direction") },
                            placeholder = { Text("tds / bd") },
                            modifier = Modifier.weight(0.9f),
                            singleLine = true
                        )
                        OutlinedTextField(
                            value = draft.duration,
                            onValueChange = { draftLines[idx] = draft.copy(duration = it) },
                            label = { Text("Duration") },
                            placeholder = { Text("5 days") },
                            modifier = Modifier.weight(1f),
                            singleLine = true
                        )
                        OutlinedTextField(
                            value = draft.qty,
                            onValueChange = { draftLines[idx] = draft.copy(qty = it.filter(Char::isDigit)) },
                            label = { Text("Qty") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            modifier = Modifier.weight(0.7f),
                            singleLine = true
                        )
                    }

                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        listOf("After meal", "Before meal", "With meal").forEach { meal ->
                            FilterChip(
                                selected = draft.mealType == meal,
                                onClick = { draftLines[idx] = draft.copy(mealType = meal) },
                                label = { Text(meal, fontSize = 11.sp) }
                            )
                        }
                        listOf("DAILY" to "Daily", "EOD" to "EOD", "SOS" to "SOS").forEach { (code, label) ->
                            FilterChip(
                                selected = draft.scheduleType == code,
                                onClick = { draftLines[idx] = draft.copy(scheduleType = code) },
                                label = { Text(label, fontSize = 11.sp) }
                            )
                        }
                    }
                }
            }
        }

        OutlinedButton(
            onClick = { draftLines.add(DraftLine()) },
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(10.dp)
        ) {
            Icon(Icons.Default.Add, contentDescription = null)
            Spacer(modifier = Modifier.width(6.dp))
            Text("Add another medicine")
        }

        Button(
            onClick = {
                val parsed = draftLines
                    .filter { it.medicineName.isNotBlank() }
                    .mapIndexed { idx, d ->
                        val strengthLabel = d.strength.trim()
                        val qtyVal = d.qty.toIntOrNull()?.coerceAtLeast(1) ?: 1
                        val rawSummary = buildString {
                            append("${d.form.trim()} ${d.medicineName.trim()} ${strengthLabel.ifEmpty { "[unclear]" }}")
                            if (d.doseText.isNotBlank()) append(" · ${d.doseText.trim()}")
                            if (d.direction.isNotBlank()) append(" ${d.direction.trim()}")
                            if (d.duration.isNotBlank()) append(" x ${d.duration.trim()}")
                            append(" · Qty $qtyVal")
                        }
                        AiParsedLine(
                            lineOrder = idx + 1,
                            rawWrittenText = rawSummary,
                            medicineName = d.medicineName.trim(),
                            strength = strengthLabel,
                            form = d.form.trim().ifEmpty { "Tablet" },
                            doseText = d.doseText.trim(),
                            direction = d.direction.trim(),
                            duration = d.duration.trim(),
                            quantity = qtyVal,
                            mealType = d.mealType,
                            scheduleType = d.scheduleType,
                            isUnclear = strengthLabel.isEmpty() || d.isUnclear
                        )
                    }
                if (parsed.isNotEmpty()) {
                    onSubmit(
                        patientName,
                        patientAge.toIntOrNull() ?: 0,
                        doctorName,
                        clinicName,
                        prescriptionDate,
                        if (isUrgent) PrescriptionPriority.URGENT else PrescriptionPriority.NORMAL,
                        parsed,
                        attachedImagePath
                    )
                }
            },
            enabled = draftLines.any { it.medicineName.isNotBlank() },
            modifier = Modifier
                .fillMaxWidth()
                .height(50.dp),
            shape = RoundedCornerShape(12.dp),
            colors = ButtonDefaults.buttonColors(
                containerColor = PharmaColors.DeepTeal,
                contentColor = PharmaColors.White
            )
        ) {
            Text("Start line review", fontWeight = FontWeight.Bold, fontSize = 15.sp)
        }
    }
}

@Composable
private fun DuplicatePrescriptionWarning(
    duplicateState: AiScanState.DuplicateDetected,
    onOpenExisting: () -> Unit,
    onSaveAnyway: () -> Unit,
    onBackToScan: () -> Unit
) {
    val existingRx = duplicateState.existing.prescription
    val existingLines = duplicateState.existing.lines.sortedBy { it.lineNumber }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Surface(
            shape = RoundedCornerShape(16.dp),
            color = PharmaColors.AmberStatusBg,
            border = BorderStroke(1.5.dp, PharmaColors.AmberStatusText.copy(alpha = 0.4f))
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.WarningAmber,
                        contentDescription = null,
                        tint = PharmaColors.AmberStatusText,
                        modifier = Modifier.size(26.dp)
                    )
                    Text(
                        text = "Prescription already in database",
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Bold,
                        color = PharmaColors.AmberStatusText
                    )
                }
                Text(
                    text = "A prescription with the exact same patient, date, and medicine list is already recorded (${existingRx.code}).",
                    fontSize = 13.sp,
                    color = PharmaColors.AmberStatusText
                )
            }
        }

        Surface(
            shape = RoundedCornerShape(14.dp),
            color = PharmaColors.White,
            border = BorderStroke(1.dp, PharmaColors.LightSage)
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = existingRx.code,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold,
                        color = PharmaColors.MutedSage
                    )
                    StatusPill(
                        label = existingRx.status.label,
                        textColor = PharmaColors.PackMatchedText,
                        backgroundColor = PharmaColors.PackMatchedBg
                    )
                }
                Text(
                    text = "Patient: ${existingRx.patientName}",
                    style = MaterialTheme.typography.titleMedium
                )
                Text(
                    text = "Doctor: ${existingRx.doctorName} · ${existingRx.clinicName}",
                    fontSize = 13.sp,
                    color = PharmaColors.MutedSage
                )
                Text(
                    text = "Date: ${existingRx.date}",
                    fontSize = 13.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = PharmaColors.DarkInk
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "Matched medicines (${existingLines.size}):",
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                    color = PharmaColors.MutedSage
                )
                existingLines.forEach { line ->
                    Text(
                        text = "${line.lineNumber}. ${line.interpretedName} ${line.interpretedStrength} · Qty ${line.confirmedQuantity}",
                        fontSize = 13.sp,
                        color = PharmaColors.DarkInk
                    )
                }
            }
        }

        Button(
            onClick = onOpenExisting,
            modifier = Modifier
                .fillMaxWidth()
                .height(50.dp),
            shape = RoundedCornerShape(12.dp),
            colors = ButtonDefaults.buttonColors(
                containerColor = PharmaColors.DeepTeal,
                contentColor = PharmaColors.White
            )
        ) {
            Text("Open existing prescription", fontWeight = FontWeight.Bold, fontSize = 15.sp)
        }

        OutlinedButton(
            onClick = onSaveAnyway,
            modifier = Modifier
                .fillMaxWidth()
                .height(46.dp),
            shape = RoundedCornerShape(12.dp),
            border = BorderStroke(1.dp, PharmaColors.DeepTeal)
        ) {
            Text("Save as new anyway", color = PharmaColors.DeepTeal, fontWeight = FontWeight.SemiBold)
        }

        OutlinedButton(
            onClick = onBackToScan,
            modifier = Modifier
                .fillMaxWidth()
                .height(44.dp),
            shape = RoundedCornerShape(12.dp),
            border = BorderStroke(1.dp, PharmaColors.LightSage)
        ) {
            Text("Back to scan", color = PharmaColors.MutedSage)
        }
    }
}

private fun createPrescriptionFile(context: Context): File {
    val dir = File(context.filesDir, "prescriptions").apply { mkdirs() }
    return File(dir, "rx_${System.currentTimeMillis()}.jpg")
}

private fun copyUriToAppStorage(context: Context, uri: Uri): File? = runCatching {
    val dest = createPrescriptionFile(context)
    context.contentResolver.openInputStream(uri)?.use { input ->
        dest.outputStream().use { output -> input.copyTo(output) }
    }
    dest
}.getOrNull()
