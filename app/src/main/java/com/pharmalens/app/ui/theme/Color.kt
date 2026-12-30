package com.pharmalens.app.ui.theme

import androidx.compose.ui.graphics.Color

/**
 * PharmaLens Core Colour Palette & Functional Status Pairs
 * Strictly follows PharmaLens Brand Book Edition 1.0 (Pages 6-7).
 */
object PharmaColors {
    val DeepTeal = Color(0xFF073E38)         // Hero, primary actions
    val SoftLime = Color(0xFFC8EF9D)         // Focal action on teal ("New prescription")
    val WarmOffWhite = Color(0xFFF8FAF5)     // App background
    val White = Color(0xFFFFFFFF)            // Cards and navigation
    val DarkInk = Color(0xFF183A33)          // Headings and medicine names
    val MutedSage = Color(0xFF536960)        // Labels and units
    val LightSage = Color(0xFFDBE4DB)        // Dividers and borders
    val SubtleTint = Color(0xFFF2F6EE)       // Soft card highlight
    val SampleNoteBg = Color(0xFFF5F1E6)     // Sample written line surface (Page 10)

    // Functional Status Pairs (Page 7 - verified WCAG contrast ratios)
    val NewRxText = Color(0xFF163E2A)        // 9.3:1 on SoftLime
    val ConfirmIssueText = Color(0xFFFFFFFF) // 12.0:1 on DeepTeal

    val PackMatchedText = Color(0xFF1B593E)  // 6.9:1
    val PackMatchedBg = Color(0xFFE0F0D9)

    val AmberStatusText = Color(0xFF744E12)  // 6.4:1 (Needs clarification & Out of stock)
    val AmberStatusBg = Color(0xFFF9EDD3)
}
