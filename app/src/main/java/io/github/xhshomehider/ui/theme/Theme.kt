package io.github.xhshomehider.ui.theme

import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext

private val XhsDarkColors = darkColorScheme(
    primary = Color(0xFFFF8A9A),
    onPrimary = Color(0xFF3E0511),
    primaryContainer = Color(0xFF5A1624),
    onPrimaryContainer = Color(0xFFFFD9DF),
    secondary = Color(0xFFE2BDC3),
    onSecondary = Color(0xFF3F272B),
    secondaryContainer = Color(0xFF4D3338),
    onSecondaryContainer = Color(0xFFFFD9DF),
    tertiary = Color(0xFFE7C298),
    onTertiary = Color(0xFF422C12),
    background = Color(0xFF0E1014),
    onBackground = Color(0xFFE6E8EC),
    surface = Color(0xFF0E1014),
    onSurface = Color(0xFFE6E8EC),
    surfaceContainerLowest = Color(0xFF090B0E),
    surfaceContainerLow = Color(0xFF15181E),
    surfaceContainer = Color(0xFF1A1E25),
    surfaceContainerHigh = Color(0xFF222730),
    surfaceContainerHighest = Color(0xFF2C323D),
    onSurfaceVariant = Color(0xFF9EA6B2),
    outline = Color(0xFF454D5A),
    outlineVariant = Color(0xFF2C333E),
    error = Color(0xFFFFB4AB),
    onError = Color(0xFF690005),
    errorContainer = Color(0xFF531E21),
    onErrorContainer = Color(0xFFFFDAD6)
)

private val XhsLightColors = lightColorScheme(
    primary = Color(0xFFD8223E),
    onPrimary = Color(0xFFFFFFFF),
    primaryContainer = Color(0xFFFFD9DF),
    onPrimaryContainer = Color(0xFF3F0010),
    secondary = Color(0xFF74565B),
    onSecondary = Color(0xFFFFFFFF),
    secondaryContainer = Color(0xFFFFD9DF),
    onSecondaryContainer = Color(0xFF2B1519),
    tertiary = Color(0xFF7A5732),
    onTertiary = Color(0xFFFFFFFF),
    background = Color(0xFFFAFAFC),
    onBackground = Color(0xFF1A1C20),
    surface = Color(0xFFFAFAFC),
    onSurface = Color(0xFF1A1C20),
    surfaceContainerLowest = Color(0xFFFFFFFF),
    surfaceContainerLow = Color(0xFFF3F4F7),
    surfaceContainer = Color(0xFFEDEEF2),
    surfaceContainerHigh = Color(0xFFE7E9EE),
    surfaceContainerHighest = Color(0xFFE0E2E8),
    onSurfaceVariant = Color(0xFF555C68),
    outline = Color(0xFF7D8490),
    outlineVariant = Color(0xFFD2D6DE)
)

@Composable
fun XhsHiderTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    dynamicColor: Boolean = true,
    content: @Composable () -> Unit
) {
    val context = LocalContext.current
    val colorScheme = when {
        dynamicColor && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S -> {
            if (darkTheme) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
        }
        darkTheme -> XhsDarkColors
        else -> XhsLightColors
    }

    MaterialTheme(
        colorScheme = colorScheme,
        content = content
    )
}
