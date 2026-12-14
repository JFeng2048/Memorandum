package com.jfeng2048.memorandum.core.designsystem.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.LocalContentColor
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.compose.ui.graphics.Color
import com.jfeng2048.memorandum.domain.repository.Atmosphere

@Composable
fun MemorandumTheme(accent: Accent, atmosphere: Atmosphere, content: @Composable () -> Unit) {
    val night = atmosphere.night
    CompositionLocalProvider(LocalNight provides night, LocalTouchFeedback provides atmosphere.touchFeedback) {
        val base = remember(night) { if (night) darkColorScheme() else lightColorScheme() }
        val action = accent.foreground(night)
        val onAction = if (night) NightInk else Color.White
        val colors = base.copy(
            primary = action, onPrimary = onAction, primaryContainer = SurfaceMuted, onPrimaryContainer = Ink,
            secondary = action, onSecondary = onAction, secondaryContainer = TrackGrey, onSecondaryContainer = Ink,
            background = if (night) NightInk else Canvas, onBackground = Ink,
            surface = Canvas, onSurface = Ink, surfaceTint = action,
            surfaceVariant = SurfaceMuted, onSurfaceVariant = TextSecondary,
            outline = Hairline, outlineVariant = DividerSoft, error = DangerRed, onError = onAction,
        )
        MaterialTheme(colorScheme = colors, typography = AppTypography, shapes = AppShapes) {
            CompositionLocalProvider(LocalContentColor provides Ink, content = content)
        }
    }
}
