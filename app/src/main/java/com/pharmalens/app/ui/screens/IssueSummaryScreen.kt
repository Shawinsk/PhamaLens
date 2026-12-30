package com.pharmalens.app.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.material.icons.filled.Check
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.pharmalens.app.data.local.entity.InventoryItemEntity
import com.pharmalens.app.data.local.entity.IssueRecordEntity
import com.pharmalens.app.data.local.entity.PrescriptionLineEntity
import com.pharmalens.app.data.local.entity.PrescriptionWithLines
import com.pharmalens.app.data.model.HeldLineSummary
import com.pharmalens.app.data.model.IssueMode
import com.pharmalens.app.data.model.LineReviewDecision
import com.pharmalens.app.data.model.StockDeduction
import com.pharmalens.app.ui.components.MedicineCoverPreviewCard
import com.pharmalens.app.ui.components.StatusPill
import com.pharmalens.app.ui.theme.PharmaColors
import com.pharmalens.app.util.PrescriptionMatcher

/**
 * Second confirmation step: Issue summary + ordered Medicine Cover Labels.
 * Stock quantities are deducted ONLY when "Confirm issue" is pressed.
 */
@Composable
fun IssueSummaryScreen(
    rxWithLines: PrescriptionWithLines,
    inventory: List<InventoryItemEntity>,
    defaultPharmacistName: String,
    onCommitIssue: (
        deductions: List<StockDeduction>,
        heldSummaries: List<HeldLineSummary>,
        mode: IssueMode,
        pharmacistName: String,
        onDone: (IssueRecordEntity) -> Unit
    ) -> Unit,
    onBackToReview: () -> Unit,
    onBackToDesk: () -> Unit
) {
    var pharmacistName by remember(defaultPharmacistName) { mutableStateOf(defaultPharmacistName) }
    var committedRecord by remember { mutableStateOf<IssueRecordEntity?>(null) }

    val calculation = remember(rxWithLines.lines, inventory) {
        PrescriptionMatcher.buildIssueCalculations(rxWithLines.lines, inventory)
    }
    val orderedConfirmedLines = remember(rxWithLines.lines) {
        rxWithLines.lines
            .filter { it.reviewDecision == LineReviewDecision.CONFIRMED && it.confirmedQuantity > 0 }
            .sortedBy { it.lineNumber }
    }

    if (committedRecord != null) {
        val record = committedRecord!!
        CommittedReceiptView(
            rxWithLines = rxWithLines,
            confirmedLines = orderedConfirmedLines,
            record = record,
            deductions = calculation.deductions,
            heldSummaries = calculation.heldSummaries,
            onBackToDesk = onBackToDesk
        )
        return
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(PharmaColors.WarmOffWhite)
    ) {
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
                    modifier = Modifier.clickable(onClick = onBackToReview)
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = "Back to line review",
                        tint = PharmaColors.DeepTeal
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "Back to review",
                        fontSize = 14.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = PharmaColors.DeepTeal
                    )
                }

                Text(
                    text = rxWithLines.prescription.code,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                    color = PharmaColors.MutedSage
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
            Text(
                text = "Issue summary",
                style = MaterialTheme.typography.displaySmall
            )
            Text(
                text = "Prescribed by ${rxWithLines.prescription.doctorName} · Review stock deductions and medicine covers.",
                style = MaterialTheme.typography.bodyMedium
            )

            // Stock deductions section
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = PharmaColors.White,
                border = BorderStroke(1.dp, PharmaColors.LightSage)
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Items to deduct from stock",
                            style = MaterialTheme.typography.titleMedium
                        )
                        StatusPill(
                            label = "${calculation.deductions.size} confirmed",
                            textColor = PharmaColors.PackMatchedText,
                            backgroundColor = PharmaColors.PackMatchedBg
                        )
                    }

                    if (calculation.deductions.isEmpty()) {
                        Text(
                            text = "No stock items confirmed for issue.",
                            style = MaterialTheme.typography.bodyMedium
                        )
                    } else {
                        calculation.deductions.forEachIndexed { idx, d ->
                            if (idx > 0) HorizontalDivider(color = PharmaColors.LightSage)
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "${d.medicineName} · ${d.strength}",
                                        fontWeight = FontWeight.SemiBold,
                                        fontSize = 15.sp,
                                        color = PharmaColors.DarkInk
                                    )
                                    Text(
                                        text = "${d.location} · Stock: ${d.previousStock} → ${d.newStock}",
                                        fontSize = 12.sp,
                                        color = PharmaColors.MutedSage
                                    )
                                }
                                Text(
                                    text = "-${d.quantityDeducted}",
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 16.sp,
                                    color = PharmaColors.DeepTeal
                                )
                            }
                        }
                    }
                }
            }

            // Held lines section
            if (calculation.heldSummaries.isNotEmpty()) {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = PharmaColors.White,
                    border = BorderStroke(1.dp, PharmaColors.LightSage)
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Held for clarification",
                                style = MaterialTheme.typography.titleMedium
                            )
                            StatusPill(
                                label = "${calculation.heldSummaries.size} held",
                                textColor = PharmaColors.AmberStatusText,
                                backgroundColor = PharmaColors.AmberStatusBg
                            )
                        }

                        calculation.heldSummaries.forEachIndexed { idx, held ->
                            if (idx > 0) HorizontalDivider(color = PharmaColors.LightSage)
                            Column {
                                Text(
                                    text = held.medicineName,
                                    fontWeight = FontWeight.SemiBold,
                                    color = PharmaColors.DarkInk
                                )
                                Text(
                                    text = "Written: ${held.writtenLine}",
                                    fontSize = 12.sp,
                                    color = PharmaColors.MutedSage
                                )
                                Text(
                                    text = held.reason,
                                    fontSize = 12.sp,
                                    color = PharmaColors.AmberStatusText
                                )
                            }
                        }
                    }
                }
            }

            // Ordered Medicine Cover Labels for each confirmed medicine
            if (orderedConfirmedLines.isNotEmpty()) {
                Text(
                    text = "Medicine covers to write (${orderedConfirmedLines.size})",
                    style = MaterialTheme.typography.titleMedium
                )
                orderedConfirmedLines.forEach { line ->
                    MedicineCoverPreviewCard(
                        prescription = rxWithLines.prescription,
                        line = line,
                        selectedStrength = line.interpretedStrength,
                        quantity = line.confirmedQuantity
                    )
                }
            }

            OutlinedTextField(
                value = pharmacistName,
                onValueChange = { pharmacistName = it },
                label = { Text("Confirming pharmacist") },
                modifier = Modifier.fillMaxWidth(),
                singleLine = true
            )
        }

        // Final confirmation CTA
        Surface(color = PharmaColors.White, border = BorderStroke(1.dp, PharmaColors.LightSage)) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Button(
                    onClick = {
                        onCommitIssue(
                            calculation.deductions,
                            calculation.heldSummaries,
                            calculation.mode,
                            pharmacistName
                        ) { record ->
                            committedRecord = record
                        }
                    },
                    enabled = calculation.deductions.isNotEmpty() || calculation.heldSummaries.isNotEmpty(),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp),
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = PharmaColors.DeepTeal,
                        contentColor = PharmaColors.ConfirmIssueText
                    )
                ) {
                    Text(
                        text = if (calculation.mode == IssueMode.SAVE_REVIEW) "Save review" else "Confirm issue",
                        fontWeight = FontWeight.Bold,
                        fontSize = 16.sp
                    )
                }
            }
        }
    }
}

@Composable
private fun CommittedReceiptView(
    rxWithLines: PrescriptionWithLines,
    confirmedLines: List<PrescriptionLineEntity>,
    record: IssueRecordEntity,
    deductions: List<StockDeduction>,
    heldSummaries: List<HeldLineSummary>,
    onBackToDesk: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(PharmaColors.WarmOffWhite)
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Surface(
            shape = RoundedCornerShape(18.dp),
            color = PharmaColors.DeepTeal
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Box(
                    modifier = Modifier
                        .size(54.dp)
                        .background(PharmaColors.SoftLime, CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Default.Check,
                        contentDescription = null,
                        tint = PharmaColors.DeepTeal,
                        modifier = Modifier.size(30.dp)
                    )
                }
                Spacer(modifier = Modifier.height(12.dp))
                Text(
                    text = if (record.mode == IssueMode.COMMIT_ISSUE) "Stock Issue Confirmed" else "Review Saved",
                    fontFamily = FontFamily.Serif,
                    fontSize = 25.sp,
                    color = PharmaColors.White
                )
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = if (record.mode == IssueMode.COMMIT_ISSUE) {
                        "Inventory quantities deducted and medicine cover labels ready."
                    } else {
                        "Held lines recorded for prescriber clarification."
                    },
                    fontSize = 13.sp,
                    color = PharmaColors.LightSage
                )
            }
        }

        Surface(
            shape = RoundedCornerShape(16.dp),
            color = PharmaColors.White,
            border = BorderStroke(1.dp, PharmaColors.LightSage)
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column {
                        Text("PRESCRIPTION · DOCTOR", fontSize = 10.sp, fontWeight = FontWeight.Bold, color = PharmaColors.MutedSage)
                        Text(record.prescriptionCode, fontWeight = FontWeight.Bold, color = PharmaColors.DarkInk)
                        Text(rxWithLines.prescription.doctorName, fontSize = 12.sp, color = PharmaColors.MutedSage)
                    }
                    Column(horizontalAlignment = Alignment.End) {
                        Text("PHARMACIST", fontSize = 10.sp, fontWeight = FontWeight.Bold, color = PharmaColors.MutedSage)
                        Text(record.pharmacistName, fontWeight = FontWeight.SemiBold, color = PharmaColors.DarkInk)
                    }
                }
                Text(
                    text = "Recorded at ${record.timestampLabel} · ${if (record.syncedToRemote) "Synced to Supabase" else "Saved locally"}",
                    fontSize = 12.sp,
                    color = PharmaColors.MutedSage
                )
                HorizontalDivider(color = PharmaColors.LightSage)

                deductions.forEach { d ->
                    Text(
                        text = "• ${d.medicineName} (${d.strength}): -${d.quantityDeducted} from ${d.location} (${d.previousStock} → ${d.newStock})",
                        fontSize = 13.sp,
                        color = PharmaColors.DarkInk
                    )
                }
                heldSummaries.forEach { h ->
                    Text(
                        text = "• HELD: ${h.medicineName} — ${h.reason}",
                        fontSize = 13.sp,
                        color = PharmaColors.AmberStatusText
                    )
                }
            }
        }

        if (confirmedLines.isNotEmpty()) {
            Text(
                text = "Medicine Cover Labels (${confirmedLines.size})",
                style = MaterialTheme.typography.titleMedium
            )
            confirmedLines.forEach { line ->
                MedicineCoverPreviewCard(
                    prescription = rxWithLines.prescription,
                    line = line,
                    selectedStrength = line.interpretedStrength,
                    quantity = line.confirmedQuantity
                )
            }
        }

        OutlinedButton(
            onClick = onBackToDesk,
            modifier = Modifier
                .fillMaxWidth()
                .height(48.dp),
            shape = RoundedCornerShape(12.dp),
            border = BorderStroke(1.dp, PharmaColors.DeepTeal)
        ) {
            Text("Return to Prescription desk", color = PharmaColors.DeepTeal, fontWeight = FontWeight.Bold)
        }
    }
}
