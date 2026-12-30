package com.pharmalens.app.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.MedicalServices
import androidx.compose.material.icons.filled.PauseCircleOutline
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.pharmalens.app.data.local.entity.InventoryItemEntity
import com.pharmalens.app.data.local.entity.PrescriptionLineEntity
import com.pharmalens.app.data.local.entity.PrescriptionWithLines
import com.pharmalens.app.data.model.LineMatchStatus
import com.pharmalens.app.data.model.LineReviewDecision
import com.pharmalens.app.ui.components.MatchStatusPill
import com.pharmalens.app.ui.components.MedicineCoverPreviewCard
import com.pharmalens.app.ui.components.PackIdentificationCard
import com.pharmalens.app.ui.components.PrescriptionClinicalTableCard
import com.pharmalens.app.ui.components.SourcePrescriptionCard
import com.pharmalens.app.ui.theme.PharmaColors

/**
 * Line-by-line review screen with ordered multi-medicine tracking,
 * Doctor/Clinical Table card (Image 1), and Medicine Cover Label card (Image 2).
 */
@Composable
fun ReviewLineScreen(
    rxWithLines: PrescriptionWithLines,
    inventory: List<InventoryItemEntity>,
    currentLineIndex: Int,
    onSelectLineIndex: (Int) -> Unit,
    onConfirmLine: (PrescriptionLineEntity, Int, String?, PrescriptionLineEntity) -> Unit,
    onHoldLine: (PrescriptionLineEntity, String) -> Unit,
    onSpeakLocation: (String) -> Unit,
    onFinishReview: () -> Unit,
    onBackToDesk: () -> Unit
) {
    val lines = rxWithLines.lines.sortedBy { it.lineNumber }
    if (lines.isEmpty()) {
        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            Text("No prescription lines found.")
        }
        return
    }

    val safeIndex = currentLineIndex.coerceIn(0, lines.lastIndex)
    val line = lines[safeIndex]

    var selectedStrength by remember(line.id) { mutableStateOf(line.interpretedStrength) }
    var quantity by remember(line.id) { mutableIntStateOf(line.confirmedQuantity) }
    var editableLine by remember(line.id) { mutableStateOf(line) }
    var showHoldDialog by remember { mutableStateOf(false) }
    var showEditCoverDialog by remember { mutableStateOf(false) }

    LaunchedEffect(line.id) {
        selectedStrength = line.interpretedStrength
        quantity = line.confirmedQuantity
        editableLine = line
    }

    val matchedItem = remember(line.id, selectedStrength, inventory) {
        inventory.firstOrNull { item ->
            item.name.equals(line.interpretedName, ignoreCase = true) &&
                item.strength.equals(selectedStrength, ignoreCase = true)
        } ?: line.matchedInventoryId?.let { id -> inventory.firstOrNull { it.id == id } }
    }

    val isOutOfStock = line.matchStatus == LineMatchStatus.OUT_OF_STOCK ||
        (matchedItem != null && matchedItem.stockQuantity <= 0)
    val needsStrengthChoice = line.matchStatus == LineMatchStatus.UNCLEAR &&
        selectedStrength == "Strength unclear"

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(PharmaColors.WarmOffWhite)
    ) {
        // Top navigation bar
        Surface(color = PharmaColors.White, border = BorderStroke(1.dp, PharmaColors.LightSage)) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.clickable(onClick = onBackToDesk)
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = "Back to desk",
                        tint = PharmaColors.DeepTeal
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "Prescription desk",
                        fontSize = 14.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = PharmaColors.DeepTeal
                    )
                }

                Text(
                    text = "${rxWithLines.prescription.patientName} · ${rxWithLines.prescription.code}",
                    fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = PharmaColors.MutedSage,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }

        Column(
            modifier = Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Header: "Review line" + "1 of N"
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Bottom
            ) {
                Text(
                    text = "Review line",
                    style = MaterialTheme.typography.displaySmall
                )
                Text(
                    text = "${safeIndex + 1} of ${lines.size}",
                    fontSize = 15.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = PharmaColors.MutedSage,
                    modifier = Modifier.padding(bottom = 4.dp)
                )
            }

            // Doctor & Ordered Multi-Medicine Queue Strip
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = PharmaColors.DeepTeal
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
                        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                            Icon(
                                imageVector = Icons.Default.MedicalServices,
                                contentDescription = null,
                                tint = PharmaColors.SoftLime,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = rxWithLines.prescription.doctorName,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Bold,
                                color = PharmaColors.White,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        Text(
                            text = "${rxWithLines.prescription.date} · ${if (rxWithLines.prescription.patientAge > 0) "${rxWithLines.prescription.patientAge} yrs" else ""}",
                            fontSize = 11.sp,
                            color = PharmaColors.LightSage
                        )
                    }

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        lines.forEachIndexed { idx, item ->
                            val isSelected = idx == safeIndex
                            val bg = when {
                                isSelected -> PharmaColors.SoftLime
                                item.reviewDecision == LineReviewDecision.CONFIRMED -> PharmaColors.PackMatchedBg
                                item.reviewDecision == LineReviewDecision.HELD -> PharmaColors.AmberStatusBg
                                else -> PharmaColors.White.copy(alpha = 0.14f)
                            }
                            val fg = when {
                                isSelected -> PharmaColors.NewRxText
                                item.reviewDecision == LineReviewDecision.CONFIRMED -> PharmaColors.PackMatchedText
                                item.reviewDecision == LineReviewDecision.HELD -> PharmaColors.AmberStatusText
                                else -> PharmaColors.White
                            }
                            Surface(
                                modifier = Modifier.clickable { onSelectLineIndex(idx) },
                                shape = RoundedCornerShape(10.dp),
                                color = bg
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    if (item.reviewDecision == LineReviewDecision.CONFIRMED && !isSelected) {
                                        Icon(
                                            imageVector = Icons.Default.CheckCircle,
                                            contentDescription = null,
                                            tint = fg,
                                            modifier = Modifier.size(13.dp)
                                        )
                                    }
                                    Text(
                                        text = "${idx + 1}. ${item.interpretedName}",
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = fg
                                    )
                                    if (item.duration.isNotBlank()) {
                                        Text(
                                            text = "· ${item.duration}",
                                            fontSize = 11.sp,
                                            color = fg.copy(alpha = 0.85f)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // 1. Source written line / captured image
            SourcePrescriptionCard(
                rawWrittenLine = line.rawSampleText,
                imagePath = rxWithLines.prescription.imageUri
            )

            // 2. Image 1 Layout: Structured Clinical Prescription Table
            PrescriptionClinicalTableCard(
                prescription = rxWithLines.prescription,
                line = editableLine,
                selectedStrength = selectedStrength,
                quantity = quantity
            )

            // 3. Shelf Match, Strength Verification & Stock Location Card
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = PharmaColors.White,
                border = BorderStroke(1.dp, PharmaColors.LightSage)
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "${line.interpretedName} · $selectedStrength",
                                style = MaterialTheme.typography.titleMedium
                            )
                            Text(
                                text = "${line.interpretedForm}${if (editableLine.duration.isNotBlank()) " · ${editableLine.duration}" else ""}",
                                fontSize = 14.sp,
                                color = PharmaColors.MutedSage
                            )
                        }
                        MatchStatusPill(
                            matchStatus = if (isOutOfStock) LineMatchStatus.OUT_OF_STOCK else line.matchStatus,
                            reviewDecision = line.reviewDecision
                        )
                    }

                    if (!line.clarificationDetail.isNullOrBlank()) {
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = PharmaColors.AmberStatusBg
                        ) {
                            Text(
                                text = line.clarificationDetail,
                                fontSize = 13.sp,
                                color = PharmaColors.AmberStatusText,
                                modifier = Modifier.padding(10.dp)
                            )
                        }
                    }

                    if (line.availableStrengths.isNotEmpty()) {
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text(
                                text = "Verify strength with prescriber or pack:",
                                fontSize = 12.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = PharmaColors.MutedSage
                            )
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                line.availableStrengths.forEach { option ->
                                    FilterChip(
                                        selected = selectedStrength == option,
                                        onClick = { selectedStrength = option },
                                        label = { Text(option) },
                                        colors = FilterChipDefaults.filterChipColors(
                                            selectedContainerColor = PharmaColors.DeepTeal,
                                            selectedLabelColor = PharmaColors.White
                                        )
                                    )
                                }
                            }
                        }
                    }

                    PackIdentificationCard(
                        medicineName = line.interpretedName,
                        strength = selectedStrength,
                        form = line.interpretedForm,
                        batchNumber = matchedItem?.batchNumber
                    )

                    val locationBg = if (isOutOfStock) PharmaColors.AmberStatusBg else PharmaColors.PackMatchedBg
                    val locationFg = if (isOutOfStock) PharmaColors.AmberStatusText else PharmaColors.PackMatchedText

                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable(enabled = matchedItem != null) {
                                matchedItem?.let {
                                    onSpeakLocation("${it.rack}, ${it.shelf}, ${it.stockQuantity} ${it.unit} in stock")
                                }
                            },
                        shape = RoundedCornerShape(12.dp),
                        color = locationBg
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 10.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    imageVector = Icons.Default.LocationOn,
                                    contentDescription = null,
                                    tint = locationFg,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = matchedItem?.locationLabel ?: "Location pending (add to Inventory)",
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 14.sp,
                                    color = locationFg
                                )
                            }

                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(
                                    text = matchedItem?.stockLabel ?: "0 in stock",
                                    fontWeight = FontWeight.SemiBold,
                                    fontSize = 13.sp,
                                    color = locationFg
                                )
                                if (matchedItem != null) {
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Icon(
                                        imageVector = Icons.AutoMirrored.Filled.VolumeUp,
                                        contentDescription = "Read shelf location aloud",
                                        tint = locationFg,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // 4. Quantity to issue stepper
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = PharmaColors.White,
                border = BorderStroke(1.dp, PharmaColors.LightSage)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(14.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text(
                            text = "Quantity to issue",
                            fontSize = 13.sp,
                            color = PharmaColors.MutedSage
                        )
                        Text(
                            text = "$quantity ${line.unit}",
                            fontSize = 18.sp,
                            fontWeight = FontWeight.Bold,
                            color = PharmaColors.DarkInk
                        )
                    }

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        IconButton(
                            onClick = { if (quantity > 0) quantity -= 1 },
                            modifier = Modifier
                                .size(38.dp)
                                .background(PharmaColors.SubtleTint, CircleShape)
                        ) {
                            Icon(Icons.Default.Remove, contentDescription = "Decrease", tint = PharmaColors.DeepTeal)
                        }
                        IconButton(
                            onClick = {
                                val maxAvail = matchedItem?.stockQuantity ?: 999
                                if (quantity < maxAvail) quantity += 1
                            },
                            modifier = Modifier
                                .size(38.dp)
                                .background(PharmaColors.SubtleTint, CircleShape)
                        ) {
                            Icon(Icons.Default.Add, contentDescription = "Increase", tint = PharmaColors.DeepTeal)
                        }
                    }
                }
            }

            // 5. Image 2 Layout: Medicine Cover Preview (how to write on the dispensing cover)
            MedicineCoverPreviewCard(
                prescription = rxWithLines.prescription,
                line = editableLine,
                selectedStrength = selectedStrength,
                quantity = quantity,
                onEditCoverClick = { showEditCoverDialog = true }
            )
        }

        // Bottom Action Bar
        Surface(
            color = PharmaColors.White,
            border = BorderStroke(1.dp, PharmaColors.LightSage)
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Button(
                    onClick = {
                        onConfirmLine(
                            line,
                            if (isOutOfStock) 0 else quantity,
                            if (selectedStrength != "Strength unclear") selectedStrength else null,
                            editableLine
                        )
                        if (safeIndex < lines.lastIndex) {
                            onSelectLineIndex(safeIndex + 1)
                        } else {
                            onFinishReview()
                        }
                    },
                    enabled = !needsStrengthChoice && !isOutOfStock,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp),
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = PharmaColors.DeepTeal,
                        contentColor = PharmaColors.White
                    )
                ) {
                    Text(
                        text = if (safeIndex == lines.lastIndex) "Confirm line & view summary" else "Confirm & next medicine",
                        fontWeight = FontWeight.Bold,
                        fontSize = 15.sp
                    )
                }

                OutlinedButton(
                    onClick = { showHoldDialog = true },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(44.dp),
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.dp, PharmaColors.AmberStatusText.copy(alpha = 0.45f)),
                    colors = ButtonDefaults.outlinedButtonColors(
                        contentColor = PharmaColors.AmberStatusText
                    )
                ) {
                    Icon(
                        imageVector = Icons.Default.PauseCircleOutline,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = if (isOutOfStock) "Mark unavailable & hold" else "Hold for clarification",
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 14.sp
                    )
                }
            }
        }
    }

    if (showHoldDialog) {
        HoldClarificationDialog(
            initialReason = line.clarificationDetail
                ?: "Strength unclear on written line. Clarification required.",
            onDismiss = { showHoldDialog = false },
            onConfirmHold = { reason ->
                showHoldDialog = false
                onHoldLine(line, reason)
                if (safeIndex < lines.lastIndex) {
                    onSelectLineIndex(safeIndex + 1)
                } else {
                    onFinishReview()
                }
            }
        )
    }

    if (showEditCoverDialog) {
        EditCoverDialog(
            line = editableLine,
            onDismiss = { showEditCoverDialog = false },
            onSave = { updated ->
                editableLine = updated
                showEditCoverDialog = false
            }
        )
    }
}

@Composable
private fun EditCoverDialog(
    line: PrescriptionLineEntity,
    onDismiss: () -> Unit,
    onSave: (PrescriptionLineEntity) -> Unit
) {
    var doseText by remember { mutableStateOf(line.doseText) }
    var direction by remember { mutableStateOf(line.direction) }
    var duration by remember { mutableStateOf(line.duration) }
    var mealType by remember { mutableStateOf(line.mealType) }
    var scheduleType by remember { mutableStateOf(line.scheduleType) }
    var morning by remember { mutableStateOf(line.morningDose) }
    var afternoon by remember { mutableStateOf(line.afternoonDose) }
    var evening by remember { mutableStateOf(line.eveningDose) }
    var night by remember { mutableStateOf(line.nightDose) }
    var atATime by remember { mutableStateOf(line.atATimeDose) }
    var everyHours by remember { mutableStateOf(line.everyHours) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = PharmaColors.White,
        title = {
            Text(
                text = "Edit medicine cover instructions",
                style = MaterialTheme.typography.titleMedium
            )
        },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = doseText,
                        onValueChange = { doseText = it },
                        label = { Text("Dose") },
                        placeholder = { Text("1g / 2 tabs") },
                        modifier = Modifier.weight(1f),
                        singleLine = true
                    )
                    OutlinedTextField(
                        value = direction,
                        onValueChange = { direction = it },
                        label = { Text("Direction") },
                        placeholder = { Text("tds / bd") },
                        modifier = Modifier.weight(1f),
                        singleLine = true
                    )
                }

                OutlinedTextField(
                    value = duration,
                    onValueChange = { duration = it },
                    label = { Text("Duration") },
                    placeholder = { Text("5 days") },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true
                )

                Text("Meal timing", fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = PharmaColors.MutedSage)
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    listOf("Before meal", "After meal", "With meal", "").forEach { option ->
                        FilterChip(
                            selected = mealType.equals(option, ignoreCase = true),
                            onClick = { mealType = option },
                            label = { Text(option.ifBlank { "None" }, fontSize = 11.sp) }
                        )
                    }
                }

                Text("Frequency", fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = PharmaColors.MutedSage)
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf("DAILY" to "Daily", "EOD" to "EOD", "SOS" to "SOS").forEach { (code, label) ->
                        FilterChip(
                            selected = scheduleType.equals(code, ignoreCase = true),
                            onClick = { scheduleType = code },
                            label = { Text(label, fontSize = 11.sp) }
                        )
                    }
                }

                Text("Cover doses (Morning / Afternoon / Evening / Night)", fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = PharmaColors.MutedSage)
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    OutlinedTextField(
                        value = morning,
                        onValueChange = { morning = it },
                        label = { Text("Morn") },
                        modifier = Modifier.weight(1f),
                        singleLine = true
                    )
                    OutlinedTextField(
                        value = afternoon,
                        onValueChange = { afternoon = it },
                        label = { Text("Noon") },
                        modifier = Modifier.weight(1f),
                        singleLine = true
                    )
                    OutlinedTextField(
                        value = evening,
                        onValueChange = { evening = it },
                        label = { Text("Eve") },
                        modifier = Modifier.weight(1f),
                        singleLine = true
                    )
                    OutlinedTextField(
                        value = night,
                        onValueChange = { night = it },
                        label = { Text("Night") },
                        modifier = Modifier.weight(1f),
                        singleLine = true
                    )
                }

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = atATime,
                        onValueChange = { atATime = it },
                        label = { Text("At a time") },
                        modifier = Modifier.weight(1f),
                        singleLine = true
                    )
                    OutlinedTextField(
                        value = everyHours,
                        onValueChange = { everyHours = it },
                        label = { Text("Every (hrs)") },
                        modifier = Modifier.weight(1f),
                        singleLine = true
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    onSave(
                        line.copy(
                            doseText = doseText.trim(),
                            direction = direction.trim(),
                            duration = duration.trim(),
                            mealType = mealType.trim(),
                            scheduleType = scheduleType,
                            morningDose = morning.trim(),
                            afternoonDose = afternoon.trim(),
                            eveningDose = evening.trim(),
                            nightDose = night.trim(),
                            atATimeDose = atATime.trim(),
                            everyHours = everyHours.trim()
                        )
                    )
                },
                colors = ButtonDefaults.buttonColors(containerColor = PharmaColors.DeepTeal)
            ) {
                Text("Apply to cover")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel", color = PharmaColors.MutedSage)
            }
        }
    )
}

@Composable
private fun HoldClarificationDialog(
    initialReason: String,
    onDismiss: () -> Unit,
    onConfirmHold: (String) -> Unit
) {
    var reason by remember { mutableStateOf(initialReason) }
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = PharmaColors.White,
        title = {
            Text(
                text = "Hold for clarification",
                style = MaterialTheme.typography.titleMedium
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "Preserve the written line and record why this item cannot be issued yet.",
                    style = MaterialTheme.typography.bodyMedium
                )
                OutlinedTextField(
                    value = reason,
                    onValueChange = { reason = it },
                    label = { Text("Reason") },
                    modifier = Modifier.fillMaxWidth(),
                    minLines = 2
                )
            }
        },
        confirmButton = {
            Button(
                onClick = { onConfirmHold(reason) },
                colors = ButtonDefaults.buttonColors(containerColor = PharmaColors.DeepTeal)
            ) {
                Text("Hold line")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel", color = PharmaColors.MutedSage)
            }
        }
    )
}
