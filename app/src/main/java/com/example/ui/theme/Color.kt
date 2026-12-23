package com.example.ui.theme

import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color

// NEXORA Brand Identity Colors
val NexoraBlue = Color(0xFF2563EB)
val NexoraBlueLight = Color(0xFF60A5FA)
val NexoraPurple = Color(0xFF7C3AED)
val NexoraPurpleLight = Color(0xFFA78BFA)
val NexoraCyan = Color(0xFF06B6D4)

// Dark Theme Neutrals
val DarkBackground = Color(0xFF0F172A)
val DarkSurface = Color(0xFF1E293B)
val DarkSurfaceHigh = Color(0xFF273449)
val DarkSurfaceLowest = Color(0xFF090F1D)
val DarkOutline = Color(0xFF334155)
val DarkTextPrimary = Color(0xFFF8FAFC)
val DarkTextSecondary = Color(0xFF94A3B8)

// Light Theme Neutrals
val LightBackground = Color(0xFFF8FAFC)
val LightSurface = Color(0xFFFFFFFF)
val LightSurfaceHigh = Color(0xFFEFF6FF)
val LightOutline = Color(0xFFE2E8F0)
val LightTextPrimary = Color(0xFF0F172A)
val LightTextSecondary = Color(0xFF475569)

// Semantic Accents
val NexoraSuccess = Color(0xFF10B981)
val NexoraWarning = Color(0xFFF59E0B)
val NexoraError = Color(0xFFEF4444)
val FounderGold = Color(0xFFFBBF24)
val FounderGoldDeep = Color(0xFFD97706)
val VerifiedSky = Color(0xFF38BDF8)

val NexoraGradient = Brush.linearGradient(listOf(NexoraBlue, NexoraPurple))
val NexoraSoftGradient = Brush.linearGradient(
    listOf(NexoraBlue.copy(alpha = 0.22f), NexoraPurple.copy(alpha = 0.22f))
)
val FounderGradient = Brush.linearGradient(listOf(FounderGold, FounderGoldDeep))

val StoryGradients = listOf(
    listOf(Color(0xFF2563EB), Color(0xFF7C3AED)),
    listOf(Color(0xFF0EA5E9), Color(0xFF2563EB)),
    listOf(Color(0xFF7C3AED), Color(0xFFDB2777)),
    listOf(Color(0xFF059669), Color(0xFF0891B2)),
    listOf(Color(0xFFD97706), Color(0xFFDC2626)),
    listOf(Color(0xFF1E293B), Color(0xFF4F46E5)),
)

val AvatarHexPalette = listOf(
    "#2563EB", "#7C3AED", "#0891B2", "#059669", "#D97706", "#DB2777"
)

fun parseHexColor(hex: String, fallback: Color = NexoraBlue): Color = try {
    Color(android.graphics.Color.parseColor(if (hex.startsWith("#")) hex else "#$hex"))
} catch (_: Exception) {
    fallback
}
