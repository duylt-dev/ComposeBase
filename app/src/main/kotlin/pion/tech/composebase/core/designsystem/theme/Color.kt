package pion.tech.composebase.core.designsystem.theme

import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.ui.graphics.Color

/** Replace this scheme and [DarkColors] with the brand colours of the new app. */
internal val LightColors = lightColorScheme(
    primary = Color(0xFF1F4FD8),
    onPrimary = Color(0xFFFFFFFF),
    primaryContainer = Color(0xFFDCE3FF),
    onPrimaryContainer = Color(0xFF00174D),
    background = Color(0xFFF8F9FE),
    onBackground = Color(0xFF191B22),
    surface = Color(0xFFF8F9FE),
    onSurface = Color(0xFF191B22),
    surfaceVariant = Color(0xFFE3E6F1),
    onSurfaceVariant = Color(0xFF454955),
    error = Color(0xFFBA1A1A),
    onError = Color(0xFFFFFFFF),
)

internal val DarkColors = darkColorScheme(
    primary = Color(0xFFB6C4FF),
    onPrimary = Color(0xFF00297A),
    primaryContainer = Color(0xFF0B3BB4),
    onPrimaryContainer = Color(0xFFDCE3FF),
    background = Color(0xFF111319),
    onBackground = Color(0xFFE2E2EA),
    surface = Color(0xFF111319),
    onSurface = Color(0xFFE2E2EA),
    surfaceVariant = Color(0xFF2A2D37),
    onSurfaceVariant = Color(0xFFC5C8D6),
    error = Color(0xFFFFB4AB),
    onError = Color(0xFF690005),
)
