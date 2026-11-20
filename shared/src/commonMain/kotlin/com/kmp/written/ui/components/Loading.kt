package com.kmp.written.ui.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.FastOutLinearInEasing
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.InfiniteTransition
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.StartOffset
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.keyframes
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.kmp.written.ui.theme.AppTheme
import kotlinx.coroutines.delay
import kotlin.time.Duration.Companion.milliseconds

@Composable
fun Loading(
    texts: List<String> = listOf("Loading", "Loading.", "Loading..", "Loading..."),
    text: String = "Loading",
    modifier: Modifier = Modifier
) {
    var currentIndex by remember(texts) { mutableIntStateOf(0) }
    val intervalMillis = 500L
    LaunchedEffect(texts, intervalMillis) {
        if (texts.size <= 1) return@LaunchedEffect
        while (true) {
            delay(intervalMillis.milliseconds)
            currentIndex = (currentIndex + 1) % texts.size
        }
    }

    val heights = listOf(1f, .4f, .4f, 1f, 1f, .4f)
    val t = rememberInfiniteTransition(label = "bars")

    Box(
        modifier = modifier.fillMaxSize().background(MaterialTheme.colorScheme.surface),
        contentAlignment = Alignment.Center
    ) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.height(96.dp),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.Bottom
            ) {
                heights.forEachIndexed { i, h ->
                    val s by t.animateFloat(
                        initialValue = .3f,
                        targetValue = 1f,
                        animationSpec = infiniteRepeatable(
                            animation = tween(
                                durationMillis = 600,
                                easing = FastOutSlowInEasing
                            ),
                            repeatMode = RepeatMode.Reverse,
                            initialStartOffset = StartOffset(i * 100)
                        ),
                        label = "bar $i"
                    )
                    Box(
                        modifier = Modifier
                            .width(8.dp)
                            .fillMaxHeight(h * s)
                            .background(
                                color = MaterialTheme.colorScheme.primaryContainer,
                                shape = RoundedCornerShape(50)
                            ),
                    )
                }
            }

            if (texts.isNotEmpty()) {
                AnimatedContent(
                    targetState = texts[currentIndex],
                    transitionSpec = { fadeIn() togetherWith fadeOut() },
                    label = "loadingText"
                ) { currentText ->
                    Text(
                        text = currentText,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
            }
        }
    }
}

@DevicePreviews
@Composable
fun LoadingPreview() {
    AppTheme {
        Loading()
    }
}