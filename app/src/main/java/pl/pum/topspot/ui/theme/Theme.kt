package pl.pum.topspot.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

private val TopSpotLightColorScheme = lightColorScheme(
    primary = PineGreen,
    onPrimary = Color.White,
    primaryContainer = PineContainer,
    onPrimaryContainer = OnPineContainer,
    secondary = Terracotta,
    onSecondary = Color.White,
    secondaryContainer = TerracottaSoft,
    onSecondaryContainer = OnTerracottaSoft,
    background = ChalkBackground,
    onBackground = InkText,
    surface = CardWhite,
    onSurface = InkText,
    surfaceVariant = SurfaceContainer,
    onSurfaceVariant = StoneGray,
    surfaceContainerLowest = CardWhite,
    surfaceContainerLow = ChalkBackground,
    surfaceContainer = SurfaceContainer,
    surfaceContainerHigh = SurfaceContainerHigh,
    outline = StoneGray,
    outlineVariant = LimestoneBorder,
    error = ErrorRed,
    onError = Color.White,
    errorContainer = ErrorContainer,
    onErrorContainer = OnErrorContainer
)

@Composable
fun TopSpotTheme(
    content: @Composable () -> Unit
) {
    // Wyłącznie jasny motyw — wysoka czytelność w terenie (dynamicColor wyłączone)
    MaterialTheme(
        colorScheme = TopSpotLightColorScheme,
        typography = TopSpotTypography,
        shapes = TopSpotShapes,
        content = content
    )
}
