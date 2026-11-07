package com.kmp.written.ui.components

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.layout.ContentScale

@Composable
fun ImageBackgroundWithVerticalGradient(
    imagePath: String?,
    colors: List<Color>,
    modifier: Modifier = Modifier,
) {
    ImageBackground(
        imagePath = imagePath,
        modifier = modifier,
        overlay = {
            val brush = Brush.verticalGradient(
                colors = colors,
            )
            drawRect(brush, blendMode = BlendMode.Multiply)
        },
    )
}
@Composable
fun ImageBackground(
    imagePath: String?,
    overlay: DrawScope.() -> Unit,
    modifier: Modifier = Modifier
) {
    BookImage(
        coverPath = imagePath,
        contentDescription = null,
        contentScale = ContentScale.Crop,
        modifier = modifier
            .fillMaxWidth()
            .drawWithCache {
                onDrawWithContent {
                    drawContent()
                    overlay()
                }
            }
    )
}