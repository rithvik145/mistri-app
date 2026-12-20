package com.example.mistri.ui

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import com.example.mistri.core.Status

/** Warm light palette: off-white paper, white cards, dark ink, one strong yellow. */
object Palette {
    val Bg = Color(0xFFFAF7F2)
    val Card = Color.White
    val Soft = Color(0xFFF3EEE6)
    val Line = Color(0xFFE5DFD5)
    val Ink = Color(0xFF1F2937)
    val Muted = Color(0xFF6B7280)
    val Yellow = Color(0xFFF5B700)
    val YellowDeep = Color(0xFFD99E00)
    val Blue = Color(0xFF2563EB)
    val Green = Color(0xFF16A34A)
    val Amber = Color(0xFFD97706)
    val Red = Color(0xFFDC2626)
    val Grey = Color(0xFF6B7280)
}

fun statusColor(s: Status): Color = when (s) {
    Status.NO_BASELINE -> Palette.Yellow
    Status.LEARNING -> Palette.Blue
    Status.NORMAL -> Palette.Green
    Status.CHECKING -> Palette.Amber
    Status.ALERT -> Palette.Red
    Status.STOPPED -> Palette.Grey
    Status.MOVED -> Palette.Amber
}

@Composable
fun MistriTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = lightColorScheme(
            primary = Palette.Yellow, onPrimary = Palette.Ink,
            secondary = Palette.Ink, onSecondary = Color.White,
            background = Palette.Bg, onBackground = Palette.Ink,
            surface = Palette.Card, onSurface = Palette.Ink,
            surfaceVariant = Palette.Soft, onSurfaceVariant = Palette.Muted,
            error = Palette.Red, outline = Palette.Line,
        ),
        content = content,
    )
}
