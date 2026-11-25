package com.kmp.written.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedIconButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.kmp.written.ui.components.models.DevicePreviews
import com.kmp.written.ui.theme.AppTheme
import org.jetbrains.compose.resources.painterResource
import written.shared.generated.resources.Res
import written.shared.generated.resources.ic_keyboard_arrow_left
import written.shared.generated.resources.ic_keyboard_arrow_right

@Composable
fun NavigationControls(
    canGoPrevious: Boolean,
    onPrevious: () -> Unit,
    canGoNext: Boolean,
    onNext: () -> Unit,
    modifier: Modifier = Modifier
) {
    Row(
        horizontalArrangement = Arrangement.spacedBy(4.dp),
        verticalAlignment = Alignment.CenterVertically,
        modifier = modifier
    ) {
        OutlinedIconButton(
            onClick = onPrevious,
            enabled = canGoPrevious
        ) {
            Icon(
                painter = painterResource(Res.drawable.ic_keyboard_arrow_left),
                contentDescription = "Previous"
            )
        }

        OutlinedIconButton(
            onClick = onNext,
            enabled = canGoNext
        ) {
            Icon(
                painter = painterResource(Res.drawable.ic_keyboard_arrow_right),
                contentDescription = "Next"
            )
        }
    }
}

@DevicePreviews
@Composable
fun NavigationControlsPreview() {
    AppTheme {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(MaterialTheme.colorScheme.background),

        ) {
            NavigationControls(
                canGoPrevious = true,
                onPrevious = {},
                canGoNext = true,
                onNext = {}
            )
        }
    }
}