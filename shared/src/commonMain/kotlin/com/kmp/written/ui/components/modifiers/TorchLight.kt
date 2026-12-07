package com.kmp.written.ui.components.modifiers

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.flow.first
import kotlin.math.exp
import kotlin.math.sin
import kotlin.random.Random

private val TorchRoomDark = Color(0xFF050301)
private val TorchBloomInner = Color(0xFFFFD070)
private val TorchBloomOuter = Color(0xFFFFB046)
private val TorchHaloCore = Color(0xFFFFEEBE)
private val TorchHaloOuter = Color(0xFFFFC65C)
private val TorchGooseneck = Color(0xFF17120A)
private val TorchHousingShadow = Color(0xFF0F0C07)
private val TorchHousingHighlight = Color(0xFF2B2419)
private val TorchStripGlow = Color(0xFFFFDE96)
private val TorchLedStrip = Color(0xFFFFFBEA)

/**
 * Everything the draw phase needs. All three values are Compose state, so reading them
 * inside drawWithContent invalidates DRAW only. No recomposition, 60 fps cheap.
 *
 * @property room How dark the room is
 * @property lum The bulb's brightness/stability
 * @property torchY Smoothed Y coordinate of the lamp in viewport pixels
 */
@Stable
class TorchState {
    /** 0 = room light on (paused), 1 = fully dark (playing). Eased over rampMillis. */
    var room by mutableFloatStateOf(0f)
        internal set

    /** Torch brightness 0..1: ambient drift, or the stutter while seeking. */
    var lum by mutableFloatStateOf(1f)
        internal set

    /** Smoothed torch Y in px, relative to the viewport. NaN until first target. */
    var torchY by mutableFloatStateOf(Float.NaN)
        internal set
}

/**
 * Behaviour lives here, drawing lives in [torchLight].
 *
 * @param isRoomDark drives the room (the illuminator is controlled by isPlaying only).
 * @param isBulbFlickering while true the torch stutters like a failing bulb.
 * @param rampMillis how long the lights take to go on/off. Keep it slow at night.
 * @param targetY polled every frame: where the beam should point, in viewport px,
 *                or Float.NaN when there is nothing to point at.
 */
@Composable
fun rememberTorchState(
    isRoomDark: Boolean,
    isBulbFlickering: Boolean,
    rampMillis: Float = 350f,
    targetY: () -> Float,
): TorchState {
    val state = remember { TorchState() }
    val darkRoom by rememberUpdatedState(isRoomDark)
    val flickering by rememberUpdatedState(isBulbFlickering)
    val target by rememberUpdatedState(targetY)

    LaunchedEffect(state) {
        var flickerGoal = 1f
        var nextFlickerNanos = 0L
        while (true) {
            // Sleep (no frame callbacks at all) while paused and the room is fully lit.
            snapshotFlow { darkRoom || state.room > 0.002f }.first { it }
            var last = withFrameNanos { it }
            while (darkRoom || state.room > 0.002f) {
                withFrameNanos { now ->
                    val dt = ((now - last) / 1_000_000f).coerceIn(0f, 50f)
                    last = now

                    // 1. room light
                    val roomGoal = if (darkRoom) 1f else 0f
                    state.room += (roomGoal - state.room) * (1f - exp(-dt / (rampMillis / 3f)))

                    // 2. brightness
                    if (flickering) {
                        if (now > nextFlickerNanos) {
                            flickerGoal = if (Random.nextFloat() < .45f) {
                                .08f + Random.nextFloat() * .3f
                            } else {
                                .75f + Random.nextFloat() * .25f
                            }
                            nextFlickerNanos = now + (60 + Random.nextInt(190)) * 1_000_000L
                        }
                    } else {
                        val ms = ((now / 1_000_000L) % 600_000L).toFloat()
                        flickerGoal = .9f + .05f * sin(ms / 410f) +
                                .03f * sin(ms / 137f + 2f) + .02f * sin(ms / 53f + 1f)
                    }
                    val lumTau = if (flickering) 35f else 90f
                    state.lum += (flickerGoal - state.lum) * (1f - exp(-dt / lumTau))

                    // 3. torch position (smoothed)
                    val goal = target()
                    if (!goal.isNaN()) {
                        state.torchY =
                            if (state.torchY.isNaN()) goal
                            else state.torchY + (goal - state.torchY) * (1f - exp(-dt / 90f))
                    }
                }
            }
        }
    }
    return state
}

/**
 * Put this on the viewport (the LazyColumn or a Box around it), never on the chrome.
 * Light = where the pool of light AND the cone are both clear: two stacked dark layers.
 */
fun Modifier.torchLight(
    state: TorchState,
    /** X (px) where the torch is mounted, given the viewport width. 0 = left edge. */
    anchorX: (viewportWidth: Float) -> Float = { 0f },
): Modifier = drawWithContent {
    drawContent()

    val room = state.room
    val y = state.torchY
    if (room < 0.01f || y.isNaN()) return@drawWithContent

    val lum = state.lum.coerceIn(0f, 1f)
    val left = anchorX(size.width)
    val origin = Offset(left - 4.dp.toPx(), y)
    val a = room * (0.86f + 0.11f * (1f - lum)) // darker when the bulb dips
    val rx = 500.dp.toPx() * (0.82f + 0.18f * lum)
    val ry = 320.dp.toPx() * (0.85f + 0.15f * lum)

    // Layer 1: elliptical pool of light, falling off with distance.
    withTransform({
        scale(
            scaleX = 1f,
            scaleY = ry / rx,
            pivot = origin,
        )
    }) {
        drawRect(
            brush = Brush.radialGradient(
                0f to Color.Transparent,
                .38f to TorchRoomDark.copy(alpha = a * .30f),
                .70f to TorchRoomDark.copy(alpha = a * .78f),
                1f to TorchRoomDark.copy(alpha = a),
                center = origin,
                radius = rx,
            ),
            topLeft = Offset(origin.x - size.width * 2, origin.y - size.height * 3),
            size = Size(size.width * 4, size.height * 6),
        )
    }

    // Layer 2: the cone. Sweep starts at 3 o'clock and runs clockwise.
    // Clear within ~44 deg of the axis, fully dark past ~84 deg (stops are deg / 360).
    drawRect(
        brush = Brush.sweepGradient(
            0f to Color.Transparent,
            .122f to Color.Transparent,
            .233f to TorchRoomDark.copy(alpha = a),
            .767f to TorchRoomDark.copy(alpha = a),
            .878f to Color.Transparent,
            1f to Color.Transparent,
            center = origin,
        ),
    )

    // Warm tint. Not cone-masked, so it reads as bloom around the source.
    drawRect(
        brush = Brush.radialGradient(
            0f to TorchBloomInner.copy(alpha = .38f * room * lum),
            .55f to TorchBloomOuter.copy(alpha = .13f * room * lum),
            1f to Color.Transparent,
            center = origin,
            radius = rx * .6f,
        ),
        blendMode = BlendMode.Screen,
    )

    // The book light itself: halo, gooseneck, housing, LED strip.
    val headH = 92.dp.toPx()
    val stripH = 76.dp.toPx()
    val lens = Offset(left + 6.dp.toPx(), y)

    withTransform({ scale(scaleX = .62f, scaleY = 1f, pivot = lens) }) {
        drawCircle(
            brush = Brush.radialGradient(
                0f to TorchHaloCore.copy(alpha = .85f * lum * room),
                .35f to TorchHaloOuter.copy(alpha = .30f * lum * room),
                1f to Color.Transparent,
                center = lens,
                radius = 120.dp.toPx(),
            ),
            radius = 120.dp.toPx(),
            center = lens,
        )
    }

    val neck = Path().apply {
        val sy = y + headH / 2
        moveTo(left + 8.dp.toPx(), sy)
        cubicTo(
            left + 20.dp.toPx(), sy + 14.dp.toPx(),
            left + 22.dp.toPx(), sy + 40.dp.toPx(),
            left, sy + 88.dp.toPx(),
        )
    }
    drawPath(
        path = neck,
        color = TorchGooseneck.copy(alpha = room),
        style = Stroke(width = 4.dp.toPx(), cap = StrokeCap.Round),
    )

    drawRoundRect(
        brush = Brush.horizontalGradient(listOf(TorchHousingShadow, TorchHousingHighlight)),
        topLeft = Offset(left - 8.dp.toPx(), y - headH / 2),
        size = Size(16.dp.toPx(), headH),
        cornerRadius = CornerRadius(9.dp.toPx()),
        alpha = room,
    )

    // Soft glow under the strip, then the strip
    drawRoundRect(
        color = TorchStripGlow.copy(alpha = .35f * room * lum),
        topLeft = Offset(left + 1.dp.toPx(), y - stripH / 2 - 3.dp.toPx()),
        size = Size(10.dp.toPx(), stripH + 6.dp.toPx()),
        cornerRadius = CornerRadius(5.dp.toPx()),
    )
    drawRoundRect(
        color = TorchLedStrip.copy(alpha = room * (0.55f + 0.45f * lum)),
        topLeft = Offset(left + 4.dp.toPx(), y - stripH / 2),
        size = Size(4.dp.toPx(), stripH),
        cornerRadius = CornerRadius(2.dp.toPx()),
    )
}