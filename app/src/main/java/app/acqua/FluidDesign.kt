package app.acqua

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

/** MDO Fluid 1.0 — native Compose adapter. No expensive runtime blur. */
internal object FluidDesign {
    val card = 20.dp
    val navigation = 26.dp
    val touch = 48.dp
    val pagePadding = 20.dp
    val shapes = Shapes(extraSmall = RoundedCornerShape(8.dp), small = RoundedCornerShape(12.dp),
        medium = RoundedCornerShape(16.dp), large = RoundedCornerShape(card), extraLarge = RoundedCornerShape(28.dp))
    val light = lightColorScheme(
        primary = Color(0xFF00639B), onPrimary = Color.White,
        primaryContainer = Color(0xFFCDE5FF), onPrimaryContainer = Color(0xFF001D32),
        background = Color(0xFFF3F7FA), surface = Color(0xFFFFFFFF),
        onBackground = Color(0xFF1A1C1E), onSurface = Color(0xFF1A1C1E),
        secondary = Color(0xFF486578), onSecondary = Color.White,
        secondaryContainer = Color(0xFFD3E8F4), onSecondaryContainer = Color(0xFF163344),
        tertiary = Color(0xFF236B68), onTertiary = Color.White,
        tertiaryContainer = Color(0xFFB7ECE5), onTertiaryContainer = Color(0xFF00201F),
        surfaceVariant = Color(0xFFDEE7EE), onSurfaceVariant = Color(0xFF414C55),
        outline = Color(0xFF727F89), outlineVariant = Color(0xFFCDD8E0),
        surfaceContainer = Color(0xFFFFFFFF)
    )
    val dark = darkColorScheme(
        primary = Color(0xFF79D4FF), onPrimary = Color(0xFF003354),
        primaryContainer = Color(0xFF183D60), onPrimaryContainer = Color(0xFFCDE5FF),
        background = Color(0xFF09131F), surface = Color(0xFF142434),
        onBackground = Color(0xFFE2E2E6), onSurface = Color(0xFFE2E2E6),
        secondary = Color(0xFFACCBDD), onSecondary = Color(0xFF193544),
        secondaryContainer = Color(0xFF294555), onSecondaryContainer = Color(0xFFD3E8F4),
        tertiary = Color(0xFF9BD6D0), onTertiary = Color(0xFF003735),
        tertiaryContainer = Color(0xFF134F4D), onTertiaryContainer = Color(0xFFB7ECE5),
        surfaceVariant = Color(0xFF24384B), onSurfaceVariant = Color(0xFFB8C6D5),
        outline = Color(0xFF8293A0), outlineVariant = Color(0xFF2D4357),
        surfaceContainer = Color(0xFF172A3C)
    )
}
