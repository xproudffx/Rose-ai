package com.example.ui.theme

import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color

// Bold Typography & Modern Indigo / Lavender Cyber Theme Palette
val IndigoPrimary = Color(0xFF6750A4)
val LavenderAccent = Color(0xFFD0BCFF)
val IndigoLight = Color(0xFFA5B4FC)
val IndigoAccent = Color(0xFF818CF8)
val IndigoDeep = Color(0xFF381E72)
val IndigoContainer = Color(0xFF4F378B)
val ActivePillBg = Color(0xFFE8DEF8)
val ActivePillIcon = Color(0xFF1D192B)

// Aliases for compatibility
val RosePrimary = Color(0xFFD0BCFF)
val RosePrimaryVariant = Color(0xFF6750A4)
val RosePrimaryContainer = Color(0xFF4F378B)
val RoseOnPrimary = Color(0xFF381E72)
val RoseOnPrimaryContainer = Color(0xFFEADDFF)

val RoseSecondary = Color(0xFFA5B4FC)
val RoseSecondaryContainer = Color(0xFF3730A3)
val RoseOnSecondary = Color(0xFF1E1B4B)
val RoseOnSecondaryContainer = Color(0xFFE0E7FF)

val RoseTertiary = Color(0xFF818CF8)
val RoseTertiaryContainer = Color(0xFF312E81)
val RoseOnTertiary = Color(0xFFFFFFFF)
val RoseOnTertiaryContainer = Color(0xFFEEF2FF)

// Sleek Dark Canvas
val DarkBackground = Color(0xFF1C1B1F)
val DarkSurface = Color(0xFF2B2930)
val DarkSurfaceVariant = Color(0xFF36343B)
val DarkSurfaceElevated = Color(0xFF333038)
val DarkSurfaceBorder = Color(0xFF49454F)
val ChipBackground = Color(0x8049454F)

// Text Colors
val TextPrimary = Color(0xFFE6E1E5)
val TextSecondary = Color(0xFFCAC4D0)
val TextMuted = Color(0xFF938F99)

// Semantic Accents
val SuccessGreen = Color(0xFF4ADE80)
val WarningAmber = Color(0xFFFBBF24)
val ErrorRed = Color(0xFFF87171)

// Gradient Brushes
val OrbRingGradient = Brush.sweepGradient(
    colors = listOf(
        Color(0xFF6750A4),
        Color(0xFFD0BCFF),
        Color(0xFF818CF8),
        Color(0xFF6750A4)
    )
)

val PrimaryIndigoGradient = Brush.horizontalGradient(
    colors = listOf(Color(0xFF6750A4), Color(0xFF818CF8))
)

val LavenderGradient = Brush.horizontalGradient(
    colors = listOf(Color(0xFFD0BCFF), Color(0xFFA5B4FC))
)

val DarkSurfaceGradient = Brush.verticalGradient(
    colors = listOf(Color(0xFF2B2930), Color(0xFF1C1B1F))
)

val OrbAuraGradient = Brush.radialGradient(
    colors = listOf(Color(0x40818CF8), Color(0x156750A4), Color(0x00000000))
)
