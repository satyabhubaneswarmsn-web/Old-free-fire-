package com.example.ui.theme

import android.app.Activity
import androidx.compose.foundation.shape.CutCornerShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.dp
import androidx.core.view.WindowCompat

private val OldEraDarkColorScheme = darkColorScheme(
    primary = CrimsonRed,
    onPrimary = PureWhite,
    primaryContainer = CrimsonTint,
    onPrimaryContainer = PulseRed,
    secondary = PureWhite,
    onSecondary = ObsidianBlack,
    secondaryContainer = ElevatedGraphite,
    onSecondaryContainer = SoftWhite,
    tertiary = VeteranGold,
    onTertiary = ObsidianBlack,
    tertiaryContainer = HighSurface,
    onTertiaryContainer = VeteranGold,
    background = ObsidianBlack,
    onBackground = PureWhite,
    surface = CarbonSurface,
    onSurface = PureWhite,
    surfaceVariant = ElevatedGraphite,
    onSurfaceVariant = MutedSteel,
    surfaceContainerLowest = ObsidianBlack,
    surfaceContainerLow = VoidBlack,
    surfaceContainer = CarbonSurface,
    surfaceContainerHigh = ElevatedGraphite,
    surfaceContainerHighest = HighSurface,
    outline = BorderSlate,
    outlineVariant = ElevatedGraphite,
    error = PulseRed,
    onError = PureWhite
)

val OldEraShapes = Shapes(
    extraSmall = CutCornerShape(4.dp),
    small = RoundedCornerShape(6.dp),
    medium = CutCornerShape(topStart = 10.dp, bottomEnd = 10.dp, topEnd = 2.dp, bottomStart = 2.dp),
    large = RoundedCornerShape(14.dp),
    extraLarge = RoundedCornerShape(20.dp)
)

@Composable
fun FreeFireOldEraTheme(
    content: @Composable () -> Unit
) {
    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as? Activity)?.window
            if (window != null) {
                val controller = WindowCompat.getInsetsController(window, view)
                controller.isAppearanceLightStatusBars = false
                controller.isAppearanceLightNavigationBars = false
            }
        }
    }

    MaterialTheme(
        colorScheme = OldEraDarkColorScheme,
        typography = AppTypography,
        shapes = OldEraShapes,
        content = content
    )
}
