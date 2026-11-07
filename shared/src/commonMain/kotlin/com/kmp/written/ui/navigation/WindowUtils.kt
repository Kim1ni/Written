package com.kmp.written.ui.navigation

import androidx.window.core.layout.WindowSizeClass
import androidx.window.core.layout.WindowSizeClass.Companion.WIDTH_DP_MEDIUM_LOWER_BOUND

fun WindowSizeClass.isCompact() = !this.isWidthAtLeastBreakpoint(WIDTH_DP_MEDIUM_LOWER_BOUND)
fun WindowSizeClass.isMedium() = this.isWidthAtLeastBreakpoint(WIDTH_DP_MEDIUM_LOWER_BOUND)
fun WindowSizeClass.isExpanded() = this.isWidthAtLeastBreakpoint(WIDTH_DP_MEDIUM_LOWER_BOUND)
