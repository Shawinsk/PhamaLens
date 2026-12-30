package com.pharmalens.app.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.automirrored.filled.VolumeOff
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.DocumentScanner
import androidx.compose.material.icons.filled.Inventory2
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.pharmalens.app.data.local.entity.PrescriptionWithLines
import com.pharmalens.app.data.model.PrescriptionPriority
import com.pharmalens.app.data.model.PrescriptionStatus
import com.pharmalens.app.ui.components.PharmaLensHeaderLogo
import com.pharmalens.app.ui.components.StatusPill
import com.pharmalens.app.ui.theme.PharmaColors

/**
 * Primary counter workspace ("Prescription desk" - Brand Book pp. 6, 8, 9).
 */
@Composable
fun PrescriptionDeskScreen(
    prescriptions: List<PrescriptionWithLines>,
    soundEnabled: Boolean,
    isAiConfigured: Boolean,
    isSupabaseConfigured: Boolean,
    onToggleSound: () -> Unit,
    onOpenSettings: () -> Unit,
    onNewPrescription: () -> Unit,
    onOpenSampleScan: () -> Unit,
    onSelectPrescription: (PrescriptionWithLines) -> Unit,
    onOpenInventory: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(PharmaColors.WarmOffWhite)
    ) {
        // Approved Top Bar with Brand Signature
        Surface(
            color = PharmaColors.White,
            border = BorderStroke(1.dp, PharmaColors.LightSage)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                PharmaLensHeaderLogo()
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(onClick = onToggleSound) {
                        Icon(
                            imageVector = if (soundEnabled) Icons.AutoMirrored.Filled.VolumeUp else Icons.AutoMirrored.Filled.VolumeOff,
                            contentDescription = "Toggle shelf read-aloud",
                            tint = PharmaColors.DeepTeal
                        )
                    }
                    IconButton(onClick = onOpenInventory) {
                        Icon(
                            imageVector = Icons.Default.Inventory2,
                            contentDescription = "Shelf inventory",
                            tint = PharmaColors.DeepTeal
                        )
                    }
                    IconButton(onClick = onOpenSettings) {
                        Icon(
                            imageVector = Icons.Default.Settings,
                            contentDescription = "Integrations and settings",
                            tint = PharmaColors.DeepTeal
                        )
                    }
                }
            }
        }

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            item {
                Text(
                    text = "Prescription desk",
                    style = MaterialTheme.typography.displaySmall
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "Review each written line, locate shelf stock, and confirm what leaves the counter.",
                    style = MaterialTheme.typography.bodyMedium
                )
            }

            // Deep Teal Hero Card with Soft Lime focal CTA (Brand Book p. 6)
            item {
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = PharmaColors.DeepTeal
                ) {
                    Column(modifier = Modifier.padding(18.dp)) {
                        Text(
                            text = "FROM PRESCRIPTION TO SHELF",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 0.8.sp,
                            color = PharmaColors.SoftLime
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = "Start a line-by-line counter review",
                            fontSize = 19.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = PharmaColors.White
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = if (isAiConfigured) {
                                "Live AI reading active · ${if (isSupabaseConfigured) "Shared DB connected" else "Local counter DB"}"
                            } else {
                                "Prototype mode · Tap Settings to connect Gemini AI & Supabase"
                            },
                            fontSize = 12.sp,
                            color = PharmaColors.LightSage
                        )

                        Spacer(modifier = Modifier.height(14.dp))

                        // Reserve Soft Lime for the focal action that starts a review (Page 6)
                        Button(
                            onClick = onNewPrescription,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp),
                            shape = RoundedCornerShape(12.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = PharmaColors.SoftLime,
                                contentColor = PharmaColors.NewRxText
                            )
                        ) {
                            Icon(
                                imageVector = Icons.Default.CameraAlt,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = "New prescription",
                                fontWeight = FontWeight.Bold,
                                fontSize = 15.sp
                            )
                        }

                        Spacer(modifier = Modifier.height(10.dp))

                        OutlinedButton(
                            onClick = onOpenSampleScan,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(44.dp),
                            shape = RoundedCornerShape(12.dp),
                            border = BorderStroke(1.dp, PharmaColors.SoftLime.copy(alpha = 0.55f)),
                            colors = ButtonDefaults.outlinedButtonColors(
                                contentColor = PharmaColors.White
                            )
                        ) {
                            Icon(
                                imageVector = Icons.Default.DocumentScanner,
                                contentDescription = null,
                                modifier = Modifier.size(17.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = "Open sample scan",
                                fontWeight = FontWeight.SemiBold,
                                fontSize = 14.sp,
                                color = PharmaColors.White
                            )
                        }
                    }
                }
            }

            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Counter queue (${prescriptions.size})",
                        style = MaterialTheme.typography.titleMedium
                    )
                    Text(
                        text = "Shelf inventory →",
                        fontSize = 13.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = PharmaColors.DeepTeal,
                        modifier = Modifier.clickable(onClick = onOpenInventory)
                    )
                }
            }

            items(prescriptions, key = { it.prescription.id }) { item ->
                PrescriptionQueueCard(
                    rxWithLines = item,
                    onClick = { onSelectPrescription(item) }
                )
            }
        }
    }
}

@Composable
private fun PrescriptionQueueCard(
    rxWithLines: PrescriptionWithLines,
    onClick: () -> Unit
) {
    val rx = rxWithLines.prescription
    val lines = rxWithLines.lines
    val (statusLabel, statusFg, statusBg) = when (rx.status) {
        PrescriptionStatus.NEW -> Triple("New prescription", PharmaColors.NewRxText, PharmaColors.SoftLime)
        PrescriptionStatus.REVIEWING -> Triple("In review", PharmaColors.PackMatchedText, PharmaColors.PackMatchedBg)
        PrescriptionStatus.COMPLETED -> Triple("Issued", PharmaColors.ConfirmIssueText, PharmaColors.DeepTeal)
        PrescriptionStatus.CLARIFICATION_NEEDED -> Triple("Needs clarification", PharmaColors.AmberStatusText, PharmaColors.AmberStatusBg)
    }

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(14.dp),
        color = PharmaColors.White,
        border = BorderStroke(1.dp, PharmaColors.LightSage)
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = rx.code,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        color = PharmaColors.MutedSage
                    )
                    if (rx.priority == PrescriptionPriority.URGENT) {
                        Spacer(modifier = Modifier.width(8.dp))
                        StatusPill(
                            label = "Urgent",
                            textColor = PharmaColors.AmberStatusText,
                            backgroundColor = PharmaColors.AmberStatusBg
                        )
                    }
                }
                StatusPill(label = statusLabel, textColor = statusFg, backgroundColor = statusBg)
            }

            Spacer(modifier = Modifier.height(8.dp))

            Text(
                text = rx.patientName,
                style = MaterialTheme.typography.titleMedium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = "${rx.doctorName} · ${rx.clinicName}",
                fontSize = 13.sp,
                color = PharmaColors.MutedSage,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )

            Spacer(modifier = Modifier.height(10.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "${lines.size} ${if (lines.size == 1) "line" else "lines"} · ${rx.date}",
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Medium,
                    color = PharmaColors.MutedSage
                )
                Box(
                    modifier = Modifier
                        .background(PharmaColors.SubtleTint, RoundedCornerShape(8.dp))
                        .padding(horizontal = 10.dp, vertical = 5.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = if (rx.status == PrescriptionStatus.COMPLETED) "View receipt" else "Review",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = PharmaColors.DeepTeal
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                            contentDescription = null,
                            tint = PharmaColors.DeepTeal,
                            modifier = Modifier.size(14.dp)
                        )
                    }
                }
            }
        }
    }
}
