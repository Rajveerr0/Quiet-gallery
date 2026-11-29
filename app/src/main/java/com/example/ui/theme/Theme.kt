package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.unit.dp
import com.example.domain.model.GardenAtmosphere

val LocalGardenColors = staticCompositionLocalOf { MidnightLavenderColors }

val QuietGalleryShapes = Shapes(
    extraSmall = RoundedCornerShape(10.dp),
    small = RoundedCornerShape(14.dp),
    medium = RoundedCornerShape(20.dp),
    large = RoundedCornerShape(26.dp),
    extraLarge = RoundedCornerShape(32.dp)
)

object GardenTheme {
    val colors: GardenColors
        @Composable
        @ReadOnlyComposable
        get() = LocalGardenColors.current
}

@Composable
fun QuietGalleryTheme(
    atmosphere: GardenAtmosphere = GardenAtmosphere.MIDNIGHT_LAVENDER,
    content: @Composable () -> Unit
) {
    val gardenColors = when (atmosphere) {
        GardenAtmosphere.MIDNIGHT_LAVENDER -> MidnightLavenderColors
        GardenAtmosphere.MOONLIT_FOREST -> MoonlitForestColors
        GardenAtmosphere.GOLDEN_DUSK -> GoldenDuskColors
    }

    val materialColorScheme = darkColorScheme(
        primary = gardenColors.accentPrimary,
        onPrimary = MidnightNavy,
        primaryContainer = gardenColors.pondGlow,
        onPrimaryContainer = MoonlightWhite,
        secondary = gardenColors.accentSecondary,
        onSecondary = MidnightNavy,
        secondaryContainer = gardenColors.hillNear,
        onSecondaryContainer = MoonlightWhite,
        tertiary = gardenColors.glowGold,
        onTertiary = MidnightNavy,
        background = gardenColors.skyMid,
        onBackground = gardenColors.textPrimary,
        surface = gardenColors.cardSurface,
        onSurface = gardenColors.textPrimary,
        surfaceVariant = gardenColors.hillFar,
        onSurfaceVariant = gardenColors.textSecondary,
        outline = gardenColors.cardBorder,
        error = RoseError,
        onError = MidnightNavy
    )

    CompositionLocalProvider(LocalGardenColors provides gardenColors) {
        MaterialTheme(
            colorScheme = materialColorScheme,
            typography = QuietGalleryTypography,
            shapes = QuietGalleryShapes,
            content = content
        )
    }
}
