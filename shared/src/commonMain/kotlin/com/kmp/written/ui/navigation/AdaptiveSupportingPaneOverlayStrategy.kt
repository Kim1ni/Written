package com.kmp.written.ui.navigation

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.VerticalDivider
import androidx.compose.material3.adaptive.currentWindowAdaptiveInfoV2
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.navigation3.runtime.NavEntry
import androidx.navigation3.runtime.NavKey
import androidx.navigation3.scene.OverlayScene
import androidx.navigation3.scene.Scene
import androidx.navigation3.scene.SceneStrategy
import androidx.navigation3.scene.SceneStrategyScope

private const val IS_MAIN_PANE = "is_main_pane"
private const val IS_SUPPORTING_PANE = "is_supporting_pane"

fun mainPaneMetaData(): Map<String, Any> = mapOf(IS_MAIN_PANE to true)
fun supportingPaneMetaData(): Map<String, Any> = mapOf(IS_SUPPORTING_PANE to true)

class AdaptiveSupportingPaneOverlayStrategy<T : Any>(
    private val isExpanded: Boolean,
) : SceneStrategy<T> {

    override fun SceneStrategyScope<T>.calculateScene(entries: List<NavEntry<T>>): Scene<T>? {
        val lastEntry = entries.lastOrNull() ?: return null
        if (lastEntry.metadata[IS_SUPPORTING_PANE] != true) return null

        // Find the most recent entry in the backstack that is NOT a supporting pane to act as main content
        val mainEntry = entries.lastOrNull { it.metadata[IS_SUPPORTING_PANE] != true } ?: return null

        return if (isExpanded) {
            TwoPaneScene(
                key = mainEntry.contentKey,
                previousEntries = entries.dropLast(1),
                mainEntry = mainEntry,
                supportingEntry = lastEntry
            )
        } else {
            BottomSheetOverlayScene(
                key = lastEntry.contentKey,
                previousEntries = entries.dropLast(1),
                overlaidEntries = entries.dropLast(1),
                supportingEntry = lastEntry,
                onDismiss = onBack
            )
        }
    }
}

private class TwoPaneScene<T : Any>(
    override val key: Any,
    override val previousEntries: List<NavEntry<T>>,
    private val mainEntry: NavEntry<T>,
    private val supportingEntry: NavEntry<T>
) : Scene<T> {
    override val entries: List<NavEntry<T>>
        get() = listOf(mainEntry, supportingEntry)

    override val content: @Composable () -> Unit
        get() = {
            Row(modifier = Modifier.fillMaxSize()) {
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .widthIn(min = 600.dp)
                        .fillMaxHeight()
                ) {
                    mainEntry.Content()
                }
                VerticalDivider(
                    modifier = Modifier.fillMaxHeight(),
                    thickness = 1.dp,
                    color = MaterialTheme.colorScheme.outlineVariant
                )
                Surface(
                    color = MaterialTheme.colorScheme.surface,
                    contentColor = MaterialTheme.colorScheme.onSurfaceVariant,
                    tonalElevation = 6.dp,
                    modifier = Modifier
                        .widthIn(
                            min = 300.dp,
                            max = 400.dp
                        )
                        .fillMaxHeight()
                ) {
                    supportingEntry.Content()
                }
            }
        }

    override fun equals(other: Any?): Boolean {
        if (this === other) return true
        if (other !is TwoPaneScene<*>) return false

        if (key != other.key) return false
        if (previousEntries != other.previousEntries) return false
        if (mainEntry != other.mainEntry) return false
        return supportingEntry == other.supportingEntry
    }

    override fun hashCode(): Int {
        var result = key.hashCode()
        result = (31 * result) + previousEntries.hashCode()
        result = (31 * result) + mainEntry.hashCode()
        result = (31 * result) + supportingEntry.hashCode()
        return result
    }

    override fun toString(): String {
        return "TwoPaneScene(key=$key, mainEntry=$mainEntry, supportingEntry=$supportingEntry)"
    }
}

@OptIn(ExperimentalMaterial3Api::class)
private class BottomSheetOverlayScene<T : Any>(
    override val key: Any,
    override val previousEntries: List<NavEntry<T>>,
    override val overlaidEntries: List<NavEntry<T>>,
    private val supportingEntry: NavEntry<T>,
    private val onDismiss: () -> Unit
) : OverlayScene<T> {

    override val entries: List<NavEntry<T>>
        get() = listOf(supportingEntry)

    override val content: @Composable () -> Unit
        get() = {
            ModalBottomSheet(
                onDismissRequest = onDismiss,
                modifier = Modifier.widthIn(
                    min = 300.dp,
                    max = 640.dp
                )
            ) {
                supportingEntry.Content()
            }
        }

    override fun equals(other: Any?): Boolean {
        if (this === other) return true
        if (other !is BottomSheetOverlayScene<*>) return false

        if (key != other.key) return false
        if (previousEntries != other.previousEntries) return false
        if (overlaidEntries != other.overlaidEntries) return false
        return supportingEntry == other.supportingEntry
    }

    override fun hashCode(): Int {
        var result = key.hashCode()
        result = (31 * result) + previousEntries.hashCode()
        result = (31 * result) + overlaidEntries.hashCode()
        result = (31 * result) + supportingEntry.hashCode()
        return result
    }

    override fun toString(): String {
        return "BottomSheetOverlayScene(key=$key, supportingEntry=$supportingEntry)"
    }
}

@Composable
fun <T : NavKey> rememberAdaptiveSupportingPaneOverlayStrategy(): SceneStrategy<T> {
    val windowSizeClass = currentWindowAdaptiveInfoV2().windowSizeClass
    val isExpanded = windowSizeClass.isExpanded()
    return remember(isExpanded) {
        AdaptiveSupportingPaneOverlayStrategy(isExpanded)
    }
}
