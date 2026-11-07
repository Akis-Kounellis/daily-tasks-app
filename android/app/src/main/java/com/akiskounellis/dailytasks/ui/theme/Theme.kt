package com.akiskounellis.dailytasks.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

// Approved theme 1c "Warm & Editorial" (same values as the Material prototype).
private val LightColors = lightColorScheme(
    primary = Color(0xFF994A2F), onPrimary = Color(0xFFFFFFFF),
    primaryContainer = Color(0xFFFFDBCE), onPrimaryContainer = Color(0xFF7A3319),
    secondary = Color(0xFF76574B), onSecondary = Color(0xFFFFFFFF),
    secondaryContainer = Color(0xFFFADCCF), onSecondaryContainer = Color(0xFF5C4035),
    tertiary = Color(0xFF3D5B6B), onTertiary = Color(0xFFFFFFFF),
    tertiaryContainer = Color(0xFFC9E4F5), onTertiaryContainer = Color(0xFF244453),
    error = Color(0xFFBA1A1A), onError = Color(0xFFFFFFFF),
    errorContainer = Color(0xFFFFDAD6), onErrorContainer = Color(0xFF93000A),
    background = Color(0xFFFFF8F3), onBackground = Color(0xFF211A17),
    surface = Color(0xFFFFF8F3), onSurface = Color(0xFF211A17),
    surfaceVariant = Color(0xFFE9E0DA), onSurfaceVariant = Color(0xFF52443E),
    surfaceTint = Color(0xFF994A2F),
    surfaceContainerLowest = Color(0xFFFFFFFF), surfaceContainerLow = Color(0xFFFBF1EB),
    surfaceContainer = Color(0xFFF5EBE5), surfaceContainerHigh = Color(0xFFEFE5DF),
    surfaceContainerHighest = Color(0xFFE9E0DA),
    surfaceDim = Color(0xFFE9E0DA), surfaceBright = Color(0xFFFFFFFF),
    outline = Color(0xFF85736C), outlineVariant = Color(0xFFD7C2BA),
    inverseSurface = Color(0xFF372F2B), inverseOnSurface = Color(0xFFFDEEE8), inversePrimary = Color(0xFFFFB59B),
    scrim = Color(0xFF000000),
)

private val DarkColors = darkColorScheme(
    primary = Color(0xFFFFB59B), onPrimary = Color(0xFF5C1A05),
    primaryContainer = Color(0xFF7A3319), onPrimaryContainer = Color(0xFFFFDBCE),
    secondary = Color(0xFFE6BEAF), onSecondary = Color(0xFF442A20),
    secondaryContainer = Color(0xFF5C4035), onSecondaryContainer = Color(0xFFFADCCF),
    tertiary = Color(0xFFA6CBDE), onTertiary = Color(0xFF07344A),
    tertiaryContainer = Color(0xFF244453), onTertiaryContainer = Color(0xFFC9E4F5),
    error = Color(0xFFFFB4AB), onError = Color(0xFF690005),
    errorContainer = Color(0xFF93000A), onErrorContainer = Color(0xFFFFDAD6),
    background = Color(0xFF19120F), onBackground = Color(0xFFEEE0DA),
    surface = Color(0xFF19120F), onSurface = Color(0xFFEEE0DA),
    surfaceVariant = Color(0xFF3C332F), onSurfaceVariant = Color(0xFFD7C2BA),
    surfaceTint = Color(0xFFFFB59B),
    surfaceContainerLowest = Color(0xFF130D0A), surfaceContainerLow = Color(0xFF221A17),
    surfaceContainer = Color(0xFF261E1B), surfaceContainerHigh = Color(0xFF312825),
    surfaceContainerHighest = Color(0xFF3C332F),
    surfaceDim = Color(0xFF3C332F), surfaceBright = Color(0xFF130D0A),
    outline = Color(0xFFA08D85), outlineVariant = Color(0xFF52443E),
    inverseSurface = Color(0xFFEEE0DA), inverseOnSurface = Color(0xFF372F2B), inversePrimary = Color(0xFF994A2F),
    scrim = Color(0xFF000000),
)

@Composable
fun DailyTasksTheme(darkTheme: Boolean, content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = if (darkTheme) DarkColors else LightColors,
        content = content,
    )
}
