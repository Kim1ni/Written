package com.kmp.written.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.kmp.written.domain.models.VoiceInfo
import org.jetbrains.compose.resources.painterResource
import written.shared.generated.resources.Res
import written.shared.generated.resources.ic_close
import written.shared.generated.resources.ic_done
import written.shared.generated.resources.ic_record_voice_order

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun VoiceSelectionBottomSheet(
    voices: List<VoiceInfo>,
    selectedVoice: VoiceInfo?,
    onVoiceSelect: (VoiceInfo) -> Unit,
    onVoiceDownload: (VoiceInfo) -> Unit,
    onCancelDownload: (VoiceInfo) -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier
) {
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        modifier = modifier
    ) {
        VoiceSelectionPaneContent(
            voices = voices,
            selectedVoice = selectedVoice,
            onVoiceSelect = { voice ->
                onVoiceSelect(voice)
                onDismiss()
            },
            onVoiceDownload = onVoiceDownload,
            onCancelDownload = onCancelDownload,
            onCloseClick = onDismiss,
            modifier = Modifier.padding(bottom = 24.dp)
        )
    }
}

@Composable
fun VoiceSelectionPaneContent(
    voices: List<VoiceInfo>,
    selectedVoice: VoiceInfo?,
    onVoiceSelect: (VoiceInfo) -> Unit,
    onVoiceDownload: (VoiceInfo) -> Unit,
    onCancelDownload: (VoiceInfo) -> Unit,
    onCloseClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        color = MaterialTheme.colorScheme.surface,
        contentColor = MaterialTheme.colorScheme.onSurface,
        modifier = modifier.fillMaxSize()
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 24.dp, vertical = 16.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Icon(
                        painter = painterResource(Res.drawable.ic_record_voice_order),
                        contentDescription = "Voices",
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(28.dp)
                    )
                    Text(
                        text = "Select Voice",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }

                IconButton(onClick = onCloseClick) {
                    Icon(
                        painter = painterResource(Res.drawable.ic_close),
                        contentDescription = "Close",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            if (voices.isEmpty()) {
                Text(
                    text = "No voices available",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(vertical = 16.dp)
                )
            } else {
                LazyColumn(
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.fillMaxSize()
                ) {
                    items(voices, key = { it.id.value }) { voice ->
                        val isSelected = selectedVoice?.id == voice.id
                        VoiceItemRow(
                            voice = voice,
                            isSelected = isSelected,
                            onVoiceSelect = { onVoiceSelect(voice) },
                            onVoiceDownload = { onVoiceDownload(voice) },
                            onCancelDownload = { onCancelDownload(voice) }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun VoiceItemRow(
    voice: VoiceInfo,
    isSelected: Boolean,
    onVoiceSelect: () -> Unit,
    onVoiceDownload: () -> Unit,
    onCancelDownload: () -> Unit,
    modifier: Modifier = Modifier
) {
    val isDownloaded = voice.downloadFinished()
    val isDownloading = voice.downloadStarted() && !isDownloaded

    Surface(
        onClick = {
            if (isDownloaded) {
                onVoiceSelect()
            } else if (!isDownloading) {
                onVoiceDownload()
            }
        },
        shape = RoundedCornerShape(12.dp),
        color = if (isSelected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceContainer,
        contentColor = if (isSelected) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurface,
        modifier = modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            RadioButton(
                selected = isSelected,
                onClick = {
                    if (isDownloaded) onVoiceSelect()
                    else if (!isDownloading) onVoiceDownload()
                },
                enabled = isDownloaded
            )

            Spacer(modifier = Modifier.width(12.dp))

            Column(
                modifier = Modifier.weight(1f)
            ) {
                Text(
                    text = voice.name,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = voice.description,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            Spacer(modifier = Modifier.width(12.dp))

            when {
                isDownloaded -> {
                    Icon(
                        painter = painterResource(Res.drawable.ic_done),
                        contentDescription = "Downloaded",
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(24.dp)
                    )
                }

                isDownloading -> {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = "${(voice.progress * 100).toInt()}%",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.primary
                        )
                        Box(contentAlignment = Alignment.Center) {
                            CircularProgressIndicator(
                                progress = { voice.progress },
                                modifier = Modifier.size(28.dp),
                                strokeWidth = 3.dp
                            )
                            IconButton(
                                onClick = onCancelDownload,
                                modifier = Modifier.size(20.dp)
                            ) {
                                Icon(
                                    painter = painterResource(Res.drawable.ic_close),
                                    contentDescription = "Cancel",
                                    modifier = Modifier.size(14.dp)
                                )
                            }
                        }
                    }
                }

                else -> {
                    Surface(
                        onClick = onVoiceDownload,
                        shape = RoundedCornerShape(50),
                        color = MaterialTheme.colorScheme.secondaryContainer
                    ) {
                        Text(
                            text = "Download",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSecondaryContainer,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                        )
                    }
                }
            }
        }
    }
}
