package com.exam.app.ui.theme

import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext

private val LightScheme = lightColorScheme(
    primary = Blue40, onPrimary = Color.White, primaryContainer = Blue80,
    secondary = Teal40, onSecondary = Color.White, secondaryContainer = Teal80,
    tertiary = BlueGrey40, surface = Color.White, surfaceVariant = CardBg
)

private val DarkScheme = darkColorScheme(
    primary = Blue80, onPrimary = Blue40, primaryContainer = Blue40,
    secondary = Teal80, onSecondary = Teal40, secondaryContainer = Teal40,
    tertiary = BlueGrey80, surface = Color(0xFF121212), surfaceVariant = Color(0xFF1E1E1E)
)

@Composable
fun ExamAppTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    dynamicColor: Boolean = true,
    content: @Composable () -> Unit
) {
    val colorScheme = when {
        dynamicColor && Build.VERSION.SDK_INT >= 31 -> {
            val context = LocalContext.current
            if (darkTheme) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
        }
        darkTheme -> DarkScheme
        else -> LightScheme
    }
    MaterialTheme(colorScheme = colorScheme, content = content)
}
