package com.kmp.written.ui.components.models

import androidx.compose.runtime.Immutable
import org.jetbrains.compose.resources.DrawableResource

@Immutable
data class ActionItem(
    val icon: DrawableResource,
    val label: String,
    val action: () -> Unit,
)
