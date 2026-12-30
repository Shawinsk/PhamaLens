package com.pharmalens.app.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.VerticalDivider
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.pharmalens.app.data.local.entity.PrescriptionEntity
import com.pharmalens.app.data.local.entity.PrescriptionLineEntity
import com.pharmalens.app.ui.theme.PharmaColors

private val CoverGreen = Color(0xFF1E6B43)
private val CoverInk = Color(0xFF1B3A7A) // Classic pen-ink blue on green-printed cover
private val CoverPaper = Color(0xFFFCFDF9)

/**
 * Image 1 Layout: Structured green-lined clinical dispensing table
 * showing Doctor, Date, Age, Dosage Form, Drug Name, Strength, Dose,
 * Direction, Duration, Quantity, Meal Type, and Daily / EOD / SOS.
 */
@Composable
fun PrescriptionClinicalTableCard(
    prescription: PrescriptionEntity,
    line: PrescriptionLineEntity,
    selectedStrength: String,
    quantity: Int,
    modifier: Modifier = Modifier
) {
    val formPrefix = when {
        line.interpretedForm.contains("tab", ignoreCase = true) -> "Tab."
        line.interpretedForm.contains("cap", ignoreCase = true) -> "Cap."
        line.interpretedForm.contains("syp", ignoreCase = true) ||
            line.interpretedForm.contains("syrup", ignoreCase = true) -> "Syp."
        else -> ""
    }
    val displayDrug = listOf(formPrefix, line.interpretedName, selectedStrength)
        .filter { it.isNotBlank() }
        .joinToString(" ")

    val schedule = line.scheduleType.uppercase()

    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(14.dp),
        color = CoverPaper,
        border = BorderStroke(1.5.dp, CoverGreen)
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            // Prescriber / Header strip
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(CoverGreen)
                    .padding(horizontal = 12.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "PRESCRIPTION DETAILS · LINE ${line.lineNumber}",
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 0.7.sp,
                        color = PharmaColors.SoftLime
                    )
                    Text(
                        text = "Doctor: ${prescription.doctorName}",
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color.White,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Text(
                    text = prescription.clinicName,
                    fontSize = 11.sp,
                    color = PharmaColors.LightSage,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            ClinicalTableRow("Date", prescription.date.ifBlank { "—" })
            ClinicalTableRow(
                "Age",
                if (prescription.patientAge > 0) "${prescription.patientAge} years" else "—"
            )
            ClinicalTableRow("Dosage Form", line.interpretedForm.ifBlank { "—" })
            ClinicalTableRow("Drug Name", displayDrug)
            ClinicalTableRow("Strength", selectedStrength.ifBlank { "—" })
            ClinicalTableRow("Dose", line.doseText.ifBlank { "—" })
            ClinicalTableRow("Direction", line.direction.ifBlank { "—" })
            ClinicalTableRow("Duration", line.duration.ifBlank { "—" })
            ClinicalTableRow("Quantity", "$quantity ${line.unit}")
            ClinicalTableRow("Meal Type", line.mealType.ifBlank { "—" })

            // D (Daily) | EOD (Every Other Day) | SOS (If necessary)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(IntrinsicSize.Min)
                    .border(BorderStroke(0.5.dp, CoverGreen.copy(alpha = 0.45f)))
            ) {
                ScheduleCell(
                    label = "D (Daily)",
                    checked = schedule == "DAILY",
                    modifier = Modifier.weight(1f)
                )
                VerticalDivider(color = CoverGreen.copy(alpha = 0.45f), thickness = 1.dp)
                ScheduleCell(
                    label = "EOD (Every Other Day)",
                    checked = schedule == "EOD",
                    modifier = Modifier.weight(1.25f)
                )
                VerticalDivider(color = CoverGreen.copy(alpha = 0.45f), thickness = 1.dp)
                ScheduleCell(
                    label = "SOS (If necessary)",
                    checked = schedule == "SOS",
                    modifier = Modifier.weight(1.1f)
                )
            }

            // SOS Reason + Category Flags
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(IntrinsicSize.Min)
            ) {
                Column(
                    modifier = Modifier
                        .weight(1.6f)
                        .padding(horizontal = 10.dp, vertical = 7.dp)
                ) {
                    Text(
                        text = "SOS Reason (If necessary)",
                        fontSize = 10.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = CoverGreen
                    )
                    Text(
                        text = line.sosReason.ifBlank { "—" },
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Medium,
                        color = CoverInk
                    )
                }
                VerticalDivider(color = CoverGreen.copy(alpha = 0.45f), thickness = 1.dp)
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .padding(horizontal = 8.dp, vertical = 7.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = line.drugCategoryFlag.ifBlank { "Standard" },
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        color = if (line.drugCategoryFlag.isNotBlank()) PharmaColors.AmberStatusText else CoverGreen,
                        textAlign = TextAlign.Center
                    )
                }
            }
        }
    }
}

@Composable
private fun ClinicalTableRow(
    label: String,
    value: String
) {
    Column(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(IntrinsicSize.Min)
        ) {
            Text(
                text = label,
                fontSize = 12.sp,
                fontWeight = FontWeight.SemiBold,
                color = CoverGreen,
                modifier = Modifier
                    .weight(0.38f)
                    .padding(horizontal = 10.dp, vertical = 6.dp)
            )
            VerticalDivider(color = CoverGreen.copy(alpha = 0.45f), thickness = 1.dp)
            Text(
                text = value,
                fontSize = 13.sp,
                fontWeight = FontWeight.SemiBold,
                color = CoverInk,
                modifier = Modifier
                    .weight(0.62f)
                    .padding(horizontal = 10.dp, vertical = 6.dp)
            )
        }
        HorizontalDivider(color = CoverGreen.copy(alpha = 0.35f), thickness = 0.8.dp)
    }
}

@Composable
private fun ScheduleCell(
    label: String,
    checked: Boolean,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier.padding(horizontal = 8.dp, vertical = 8.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = label,
            fontSize = 10.sp,
            fontWeight = FontWeight.SemiBold,
            color = CoverGreen,
            modifier = Modifier.weight(1f)
        )
        Text(
            text = if (checked) "✓" else "—",
            fontSize = 14.sp,
            fontWeight = FontWeight.ExtraBold,
            color = if (checked) CoverInk else CoverGreen.copy(alpha = 0.4f)
        )
    }
}

/**
 * Image 2 Layout: Exact Sri Lankan bilingual Medicine Cover / Dispensing Envelope
 * preview showing how the pharmacist should label each medicine packet.
 */
@Composable
fun MedicineCoverPreviewCard(
    prescription: PrescriptionEntity,
    line: PrescriptionLineEntity,
    selectedStrength: String,
    quantity: Int,
    onEditCoverClick: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val isTablet = line.interpretedForm.contains("tab", ignoreCase = true)
    val isCapsule = line.interpretedForm.contains("cap", ignoreCase = true)
    val schedule = line.scheduleType.uppercase()

    val formPrefix = when {
        isTablet -> "Tab."
        isCapsule -> "Cap."
        else -> ""
    }
    val drugCoverTitle = listOf(formPrefix, line.interpretedName, selectedStrength)
        .filter { it.isNotBlank() }
        .joinToString(" ")

    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(14.dp),
        color = CoverPaper,
        border = BorderStroke(1.8.dp, CoverGreen)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            // Header strip
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = "MEDICINE COVER LABEL · PACK ${line.lineNumber}",
                        fontSize = 10.sp,
                        fontWeight = FontWeight.ExtraBold,
                        letterSpacing = 0.7.sp,
                        color = CoverGreen
                    )
                    Text(
                        text = "Dr. ${prescription.doctorName.removePrefix("Dr. ").removePrefix("Dr ")}",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = PharmaColors.MutedSage
                    )
                }
                if (onEditCoverClick != null) {
                    Surface(
                        modifier = Modifier.clickable(onClick = onEditCoverClick),
                        shape = RoundedCornerShape(8.dp),
                        color = PharmaColors.SubtleTint,
                        border = BorderStroke(1.dp, CoverGreen.copy(alpha = 0.4f))
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Default.Edit,
                                contentDescription = "Edit cover instructions",
                                tint = CoverGreen,
                                modifier = Modifier.size(13.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = "Edit cover",
                                fontSize = 11.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = CoverGreen
                            )
                        }
                    }
                }
            }

            // Top section matching Image 2: Date, Patient Name, Drug Name on left; Tablets/Capsules/Qty on right
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.Top
            ) {
                Column(
                    modifier = Modifier.weight(1.45f),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    CoverLabeledField(
                        label = "Date :",
                        value = prescription.date.ifBlank { "—" }
                    )
                    CoverLabeledField(
                        label = "Patient Name :",
                        value = prescription.patientName
                    )
                    CoverLabeledField(
                        label = "Drug Name :",
                        value = drugCoverTitle
                    )
                }

                Column(
                    modifier = Modifier.weight(0.85f),
                    verticalArrangement = Arrangement.spacedBy(5.dp),
                    horizontalAlignment = Alignment.End
                ) {
                    Text(
                        text = "පෙති / Tablets",
                        fontSize = 10.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = CoverGreen
                    )
                    CoverValueBox(
                        value = if (isTablet) "✓" else "—",
                        modifier = Modifier.fillMaxWidth(),
                        isHighlighted = isTablet
                    )
                    Text(
                        text = "කරල් / Capsules",
                        fontSize = 10.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = CoverGreen
                    )
                    CoverValueBox(
                        value = if (isCapsule) "✓" else "—",
                        modifier = Modifier.fillMaxWidth(),
                        isHighlighted = isCapsule
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = "Qty.",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            color = CoverGreen
                        )
                        CoverValueBox(
                            value = quantity.toString(),
                            modifier = Modifier.weight(1f),
                            isHighlighted = true
                        )
                    }
                }
            }

            HorizontalDivider(color = CoverGreen, thickness = 1.2.dp)

            // Middle 3-column grid: Morning/Afternoon/Evening/Night | Meal box | Daily/EOD/If Necessary
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(IntrinsicSize.Min),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                // Left column: Morning / Afternoon / Evening / Night
                Column(
                    modifier = Modifier.weight(1.05f),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    CoverTimeSlotRow("Morning", "උදේ", line.morningDose)
                    CoverTimeSlotRow("Afternoon", "දවල්", line.afternoonDose)
                    CoverTimeSlotRow("Evening", "සවස", line.eveningDose)
                    CoverTimeSlotRow("Night", "රාත්‍රී", line.nightDose)
                }

                // Center rounded meal box
                MealTimingCoverBox(
                    mealType = line.mealType,
                    modifier = Modifier
                        .weight(1.0f)
                        .fillMaxHeight()
                )

                // Right column: Daily / Every Other Day / If Necessary
                Column(
                    modifier = Modifier.weight(1.1f),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    CoverFrequencyRow(
                        sinhala = "දිනපතා",
                        english = "Daily",
                        checked = schedule == "DAILY"
                    )
                    CoverFrequencyRow(
                        sinhala = "දිනක් හැර දිනක්",
                        english = "every Other Day",
                        checked = schedule == "EOD"
                    )
                    CoverFrequencyRow(
                        sinhala = "අවශ්‍ය වූ විට",
                        english = "If Necessary",
                        checked = schedule == "SOS"
                    )
                }
            }

            // Bottom row: At a time / බැගින්   Every / පැය [ ] Hour / වරක්
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 2.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    CoverValueBox(
                        value = line.atATimeDose.ifBlank { "—" },
                        modifier = Modifier.width(46.dp),
                        isHighlighted = line.atATimeDose.isNotBlank()
                    )
                    Column {
                        Text("At a time", fontSize = 11.sp, fontWeight = FontWeight.SemiBold, color = CoverGreen)
                        Text("බැගින්", fontSize = 10.sp, color = CoverGreen)
                    }
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Column(horizontalAlignment = Alignment.End) {
                        Text("Every", fontSize = 11.sp, fontWeight = FontWeight.SemiBold, color = CoverGreen)
                        Text("පැය", fontSize = 10.sp, color = CoverGreen)
                    }
                    CoverValueBox(
                        value = line.everyHours.ifBlank { "—" },
                        modifier = Modifier.width(46.dp),
                        isHighlighted = line.everyHours.isNotBlank()
                    )
                    Column {
                        Text("Hour", fontSize = 11.sp, fontWeight = FontWeight.SemiBold, color = CoverGreen)
                        Text("වරක්", fontSize = 10.sp, color = CoverGreen)
                    }
                }
            }
        }
    }
}

@Composable
private fun CoverLabeledField(
    label: String,
    value: String
) {
    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Text(
            text = label,
            fontSize = 10.sp,
            fontWeight = FontWeight.SemiBold,
            color = CoverGreen
        )
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .border(1.2.dp, CoverGreen, RoundedCornerShape(4.dp))
                .background(Color.White, RoundedCornerShape(4.dp))
                .padding(horizontal = 8.dp, vertical = 5.dp)
        ) {
            Text(
                text = value,
                fontSize = 13.sp,
                fontWeight = FontWeight.Bold,
                fontFamily = FontFamily.SansSerif,
                color = CoverInk,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun CoverValueBox(
    value: String,
    modifier: Modifier = Modifier,
    isHighlighted: Boolean = false
) {
    Box(
        modifier = modifier
            .height(28.dp)
            .border(1.2.dp, CoverGreen, RoundedCornerShape(4.dp))
            .background(Color.White, RoundedCornerShape(4.dp)),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = value,
            fontSize = 13.sp,
            fontWeight = FontWeight.ExtraBold,
            color = if (isHighlighted) CoverInk else CoverGreen.copy(alpha = 0.45f)
        )
    }
}

@Composable
private fun CoverTimeSlotRow(
    english: String,
    sinhala: String,
    doseValue: String
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(english, fontSize = 11.sp, fontWeight = FontWeight.SemiBold, color = CoverGreen)
            Text(sinhala, fontSize = 10.sp, color = CoverGreen)
        }
        CoverValueBox(
            value = doseValue.ifBlank { "—" },
            modifier = Modifier.width(38.dp),
            isHighlighted = doseValue.isNotBlank()
        )
    }
}

@Composable
private fun CoverFrequencyRow(
    sinhala: String,
    english: String,
    checked: Boolean
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(sinhala, fontSize = 10.sp, fontWeight = FontWeight.SemiBold, color = CoverGreen)
            Text(english, fontSize = 10.sp, color = CoverGreen)
        }
        Spacer(modifier = Modifier.width(4.dp))
        CoverValueBox(
            value = if (checked) "✓" else "—",
            modifier = Modifier.width(34.dp),
            isHighlighted = checked
        )
    }
}

@Composable
private fun MealTimingCoverBox(
    mealType: String,
    modifier: Modifier = Modifier
) {
    val lower = mealType.trim().lowercase()
    val isBefore = lower.contains("before")
    val isAfter = lower.contains("after")
    val isWith = lower.contains("with")
    val hasMealChoice = isBefore || isAfter || isWith

    Box(
        modifier = modifier
            .border(1.4.dp, CoverGreen, RoundedCornerShape(14.dp))
            .background(Color.White.copy(alpha = 0.7f), RoundedCornerShape(14.dp))
            .padding(horizontal = 6.dp, vertical = 10.dp),
        contentAlignment = Alignment.Center
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Text(
                text = buildAnnotatedString {
                    mealOptionSpan(this, "Before", isSelected = isBefore, hasChoice = hasMealChoice)
                    append(" / ")
                    mealOptionSpan(this, "After Meals", isSelected = isAfter, hasChoice = hasMealChoice)
                },
                fontSize = 11.sp,
                textAlign = TextAlign.Center
            )
            Text(
                text = buildAnnotatedString {
                    mealOptionSpan(this, "With Meal", isSelected = isWith, hasChoice = hasMealChoice)
                },
                fontSize = 11.sp,
                textAlign = TextAlign.Center
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = "කෑමට",
                fontSize = 11.sp,
                fontWeight = FontWeight.SemiBold,
                color = CoverGreen,
                textAlign = TextAlign.Center
            )
            Text(
                text = buildAnnotatedString {
                    mealOptionSpan(this, "පෙර", isSelected = isBefore, hasChoice = hasMealChoice)
                    append(" / ")
                    mealOptionSpan(this, "පසු", isSelected = isAfter, hasChoice = hasMealChoice)
                },
                fontSize = 11.sp,
                textAlign = TextAlign.Center
            )
            Text(
                text = buildAnnotatedString {
                    mealOptionSpan(this, "කෑම සමඟ", isSelected = isWith, hasChoice = hasMealChoice)
                },
                fontSize = 11.sp,
                textAlign = TextAlign.Center
            )
        }
    }
}

private fun mealOptionSpan(
    builder: AnnotatedString.Builder,
    text: String,
    isSelected: Boolean,
    hasChoice: Boolean
) {
    val style = when {
        !hasChoice -> SpanStyle(color = CoverGreen, fontWeight = FontWeight.Medium)
        isSelected -> SpanStyle(
            color = CoverInk,
            fontWeight = FontWeight.ExtraBold,
            textDecoration = TextDecoration.Underline
        )
        else -> SpanStyle(
            color = CoverGreen.copy(alpha = 0.5f),
            textDecoration = TextDecoration.LineThrough
        )
    }
    builder.withStyle(style) {
        append(text)
    }
}
