package com.kmp.written.ui.features.player

import androidx.compose.foundation.layout.ExperimentalGridApi
import androidx.compose.foundation.layout.GridConfigurationScope
import androidx.compose.foundation.layout.GridTrackSize
import androidx.compose.ui.unit.dp

enum class PlayerArea { Cover, Meta, Actions, Progress, Controls }

@OptIn(ExperimentalGridApi::class)
fun GridConfigurationScope.mediumAndDesktopPlayerGridConfig() {
    column(0.4f)
    column(0.6f)

    row(minmax(0.dp, 1.fr))       // empty, pushes Meta + Actions to the vertical center
    row(GridTrackSize.MaxContent) // Meta
    row(GridTrackSize.Fixed(48.dp)) // Actions (LazyRow, so no intrinsic track)
    row(minmax(0.dp, 1.fr))       // empty
    row(GridTrackSize.MaxContent) // Controls
    row(GridTrackSize.MaxContent) // Progress

    gap(row = 16.dp, column = 24.dp)

    area(PlayerArea.Cover, row = 1, column = 1, rowSpan = 4)
    area(PlayerArea.Meta, row = 2, column = 2)
    area(PlayerArea.Actions, row = 3, column = 2)
    area(PlayerArea.Controls, row = 5, column = 1, columnSpan = 2)
    area(PlayerArea.Progress, row = 6, column = 1, columnSpan = 2)
}

@OptIn(ExperimentalGridApi::class)
fun GridConfigurationScope.compactPlayerGridConfig() {
    column(minmax(0.dp, 1.fr))

    row(minmax(0.dp, 1.fr))         // Cover, takes all leftover height
    row(GridTrackSize.MaxContent)   // Meta
    row(GridTrackSize.Fixed(48.dp)) // Actions (LazyRow, so no intrinsic track)
    row(GridTrackSize.MaxContent)   // Progress
    row(GridTrackSize.MaxContent)   // Controls

    gap(16.dp)

    area(PlayerArea.Cover, row = 1, column = 1)
    area(PlayerArea.Meta, row = 2, column = 1)
    area(PlayerArea.Actions, row = 3, column = 1)
    area(PlayerArea.Progress, row = 4, column = 1)
    area(PlayerArea.Controls, row = 5, column = 1)
}