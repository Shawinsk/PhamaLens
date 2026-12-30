package com.pharmalens.app.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.pharmalens.app.data.model.LineMatchStatus
import com.pharmalens.app.data.model.LineReviewDecision
import com.pharmalens.app.ui.theme.PharmaColors

/**
 * Approved PharmaLens master signature (Brand Book pp. 4-5):
 * P-shaped lens in Deep Teal framing a scored Soft Lime capsule,
 * paired with "PharmaLens" wordmark and "mobile app" subtitle.
 */
@Composable
fun PharmaLensHeaderLogo(
    modifier: Modifier = Modifier,
    symbolSize: Dp = 36.dp,
    showSubtitle: Boolean = true
) {
    Row(
        modifier = modifier,
        verticalAlignment = Alignment.CenterVertically
    ) {
        PharmaLensSymbol(size = symbolSize)
        Spacer(modifier = Modifier.width(10.dp))
        Column(verticalArrangement = Arrangement.Center) {
            Text(
                text = buildAnnotatedString {
                    withStyle(SpanStyle(color = PharmaColors.DarkInk, fontWeight = FontWeight.ExtraBold)) {
                        append("Pharma")
                    }
                    withStyle(SpanStyle(color = PharmaColors.DeepTeal, fontWeight = FontWeight.ExtraBold)) {
                        append("Lens")
                    }
                },
                fontFamily = FontFamily.SansSerif,
                fontSize = 18.sp,
                lineHeight = 19.sp,
                letterSpacing = (-0.4).sp
            )
            if (showSubtitle) {
                Text(
                    text = "mobile app",
                    fontFamily = FontFamily.SansSerif,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 11.sp,
                    lineHeight = 12.sp,
                    color = PharmaColors.MutedSage
                )
            }
        }
    }
}

@Composable
fun PharmaLensSymbol(
    size: Dp = 36.dp,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier.size(size)) {
        val w = this.size.width
        val h = this.size.height

        // P-stem and round bowl
        val pPath = Path().apply {
            moveTo(w * 0.18f, h * 0.10f)
            lineTo(w * 0.56f, h * 0.10f)
            cubicTo(w * 0.78f, h * 0.10f, w * 0.90f, h * 0.24f, w * 0.90f, h * 0.44f)
            cubicTo(w * 0.90f, h * 0.64f, w * 0.78f, h * 0.78f, w * 0.56f, h * 0.78f)
            lineTo(w * 0.38f, h * 0.78f)
            lineTo(w * 0.38f, h * 0.92f)
            lineTo(w * 0.18f, h * 0.92f)
            close()
        }
        drawPath(path = pPath, color = PharmaColors.DeepTeal)

        // Lens aperture
        val cx = w * 0.54f
        val cy = h * 0.44f
        drawCircle(
            color = PharmaColors.WarmOffWhite,
            radius = w * 0.18f,
            center = Offset(cx, cy)
        )

        // Diagonal scored Soft Lime capsule
        rotate(degrees = -45f, pivot = Offset(cx, cy)) {
            val capW = w * 0.24f
            val capH = h * 0.12f
            drawRoundRect(
                color = PharmaColors.SoftLime,
                topLeft = Offset(cx - capW / 2f, cy - capH / 2f),
                size = Size(capW, capH),
                cornerRadius = CornerRadius(capH / 2f, capH / 2f)
            )
            drawLine(
                color = PharmaColors.DeepTeal,
                start = Offset(cx, cy - capH / 2f),
                end = Offset(cx, cy + capH / 2f),
                strokeWidth = w * 0.018f,
                cap = StrokeCap.Round
            )
        }
    }
}

@Composable
fun StatusPill(
    label: String,
    textColor: Color,
    backgroundColor: Color,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(999.dp),
        color = backgroundColor
    ) {
        Text(
            text = label,
            color = textColor,
            fontSize = 12.sp,
            fontWeight = FontWeight.SemiBold,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
fun MatchStatusPill(
    matchStatus: LineMatchStatus,
    reviewDecision: LineReviewDecision = LineReviewDecision.PENDING
) {
    val (label, textColor, bgColor) = when {
        reviewDecision == LineReviewDecision.HELD ->
            Triple("Held for clarification", PharmaColors.AmberStatusText, PharmaColors.AmberStatusBg)
        reviewDecision == LineReviewDecision.CONFIRMED ->
            Triple("Confirmed", PharmaColors.ConfirmIssueText, PharmaColors.DeepTeal)
        matchStatus == LineMatchStatus.MATCHED ->
            Triple("Pack matched", PharmaColors.PackMatchedText, PharmaColors.PackMatchedBg)
        matchStatus == LineMatchStatus.OUT_OF_STOCK ->
            Triple("Out of stock", PharmaColors.AmberStatusText, PharmaColors.AmberStatusBg)
        else ->
            Triple("Needs clarification", PharmaColors.AmberStatusText, PharmaColors.AmberStatusBg)
    }
    StatusPill(label = label, textColor = textColor, backgroundColor = bgColor)
}

/**
 * Plain-background pack identification card (Brand Book p. 10:
 * "Show the pharmacy's photo of the actual pack on a plain background.
 * Keep the printed name and strength legible.")
 */
@Composable
fun PackIdentificationCard(
    medicineName: String,
    strength: String,
    form: String,
    batchNumber: String?,
    modifier: Modifier = Modifier
) {
    val isInhaler = form.contains("inhaler", ignoreCase = true)
    val isCapsule = form.contains("capsule", ignoreCase = true)

    Row(
        modifier = modifier
            .fillMaxWidth()
            .background(PharmaColors.WarmOffWhite, RoundedCornerShape(12.dp))
            .border(BorderStroke(1.dp, PharmaColors.LightSage), RoundedCornerShape(12.dp))
            .padding(12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        // Printed pack illustration on plain white surface
        Box(
            modifier = Modifier
                .size(width = 76.dp, height = 56.dp)
                .background(PharmaColors.White, RoundedCornerShape(8.dp))
                .border(1.dp, PharmaColors.LightSage, RoundedCornerShape(8.dp))
                .padding(6.dp),
            contentAlignment = Alignment.Center
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(4.dp)
                        .background(
                            if (isInhaler) PharmaColors.AmberStatusText
                            else if (isCapsule) PharmaColors.PackMatchedText
                            else PharmaColors.DeepTeal,
                            RoundedCornerShape(2.dp)
                        )
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = medicineName.take(10),
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Bold,
                    color = PharmaColors.DarkInk,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = strength,
                    fontSize = 9.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = PharmaColors.MutedSage,
                    maxLines = 1
                )
            }
        }

        Spacer(modifier = Modifier.width(12.dp))

        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = "PACK IDENTIFICATION",
                fontSize = 10.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = 0.6.sp,
                color = PharmaColors.MutedSage
            )
            Text(
                text = "$medicineName · $strength",
                fontSize = 15.sp,
                fontWeight = FontWeight.SemiBold,
                color = PharmaColors.DarkInk
            )
            Text(
                text = buildString {
                    append(form)
                    if (!batchNumber.isNullOrBlank()) {
                        append(" · Batch $batchNumber")
                    }
                },
                fontSize = 12.sp,
                color = PharmaColors.MutedSage
            )
        }
    }
}
