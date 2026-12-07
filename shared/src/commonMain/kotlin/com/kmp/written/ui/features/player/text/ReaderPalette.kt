package com.kmp.written.ui.features.player.text

import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.Color

@Immutable
data class ReaderPalette(
    val hudSurfaceColor: Color,
    val hudContentColor: Color,
    val hudTimeColor: Color,
    val hudTrackColor: Color,
    val tabSurfaceColor: Color,
    val tabContentColor: Color,
    val chromeAlpha: Float,
    val progressAlpha: Float,
)
