package com.antti.walkingrunner.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

/** Color used for the run interval everywhere in the app. */
val RunColor = Color(0xFF43A047)

/** Color used for the walk interval everywhere in the app. */
val WalkColor = Color(0xFF1E88E5)

@Composable
fun WalkingRunnerTheme(content: @Composable () -> Unit) {
    val darkTheme = isSystemInDarkTheme()
    val colorScheme = if (darkTheme) {
        darkColorScheme(
            primary = RunColor,
            tertiary = WalkColor,
            background = Color(0xFF101410),
            surface = Color(0xFF101410)
        )
    } else {
        lightColorScheme(
            primary = RunColor,
            tertiary = WalkColor
        )
    }
    MaterialTheme(
        colorScheme = colorScheme,
        content = content
    )
}
