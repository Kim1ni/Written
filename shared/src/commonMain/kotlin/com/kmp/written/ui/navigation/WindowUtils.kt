package com.kmp.written.ui.navigation

import androidx.window.core.layout.WindowSizeClass
import androidx.window.core.layout.WindowSizeClass.Companion.WIDTH_DP_EXPANDED_LOWER_BOUND
import androidx.window.core.layout.WindowSizeClass.Companion.WIDTH_DP_MEDIUM_LOWER_BOUND

fun WindowSizeClass.isExpanded(): Boolean =
    this.isWidthAtLeastBreakpoint(WIDTH_DP_EXPANDED_LOWER_BOUND)

fun WindowSizeClass.isMedium(): Boolean =
    this.isWidthAtLeastBreakpoint(WIDTH_DP_MEDIUM_LOWER_BOUND) && !this.isExpanded()

fun WindowSizeClass.isCompact(): Boolean =
    !this.isMedium() && !this.isExpanded()