package com.example.ui.components

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import com.example.ui.theme.StudioCyan
import com.example.ui.theme.StudioGold
import com.example.ui.theme.StudioRose
import com.example.ui.theme.StudioViolet

fun noteAccentColor(midi: Int): Color {
    val norm = ((midi - 48).coerceIn(0, 36)) / 36f
    return when {
        norm < 0.33f -> lerp(StudioGold, StudioCyan, norm / 0.33f)
        norm < 0.66f -> lerp(StudioCyan, StudioViolet, (norm - 0.33f) / 0.33f)
        else -> lerp(StudioViolet, StudioRose, (norm - 0.66f) / 0.34f)
    }
}
