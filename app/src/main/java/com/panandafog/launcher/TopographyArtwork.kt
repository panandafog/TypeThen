package com.panandafog.launcher

import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.currentStateAsState
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.pow
import kotlin.math.sin

@Composable
internal fun TopographyArtwork(
    modifier: Modifier,
    preview: Boolean,
    effect: TopographyEffect,
    motionActive: Boolean,
) {
    val colors = MaterialTheme.colorScheme
    val ink = colors.primary
    val waveInk = if (LocalLauncherDarkTheme.current) {
        lerp(colors.onSurface, colors.tertiaryContainer, 0.58f)
    } else {
        lerp(colors.primary, colors.primaryContainer, 0.32f)
    }
    val effectEnabled = !preview && effect != TopographyEffect.Static
    val active = if (effectEnabled) {
        val lifecycle by LocalLifecycleOwner.current.lifecycle.currentStateAsState()
        motionActive && lifecycle.isAtLeast(Lifecycle.State.STARTED)
    } else false
    val tiltState = if (effectEnabled && effect == TopographyEffect.Tilt) rememberDeviceTilt(active) else null
    val wavePhase = if (effectEnabled && effect == TopographyEffect.Wave) {
        rememberMotionPhase(active, periodMillis = 6_200)
    } else null
    Spacer(
        modifier.fillMaxSize().clipToBounds().drawWithCache {
            val count = if (preview) 6 else 16
            val peak = if (preview) {
                Offset(size.width * 0.77f, size.height * 0.40f)
            } else {
                Offset(size.width * 0.88f, size.height * 0.22f)
            }
            val verticalScale = if (preview) 0.65f else minOf(0.72f, size.height * 0.32f / size.minDimension)
            val contours = List(count) { index ->
                val level = (index + 0.55f) / count
                val radius = size.minDimension * (0.06f + 0.89f * level.pow(1.25f))
                contourPath(peak, radius, level, verticalScale)
            }
            val fade = Brush.linearGradient(
                0f to ink,
                0.52f to ink.copy(alpha = 0.68f),
                1f to ink.copy(alpha = 0f),
                start = peak,
                end = Offset(0f, size.height * 0.68f),
            )
            val strokeWidth = if (preview) 0.65.dp.toPx() else 0.85.dp.toPx()
            val regularStroke = Stroke(strokeWidth)
            val indexStroke = Stroke(strokeWidth * 1.45f)
            val waveStroke = Stroke(2.2.dp.toPx())
            val haloStroke = Stroke(5.5.dp.toPx())
            val waveBrush = if (wavePhase == null) null else Brush.linearGradient(
                0f to waveInk,
                0.6f to waveInk.copy(alpha = 0.88f),
                1f to waveInk.copy(alpha = 0.38f),
                start = peak,
                end = Offset(0f, size.height * 0.68f),
            )
            val waveWidth = 0.22f
            val parallaxDepth = minOf(60.dp.toPx(), size.minDimension * 0.16f)
            onDrawBehind {
                val tilt = tiltState?.value ?: Offset.Zero
                val waveCenter = wavePhase?.value?.let { (1f + 2f * waveWidth) * it / FULL_TURN - waveWidth }
                contours.forEachIndexed { index, path ->
                    val level = index.toFloat() / (count - 1)
                    val emphasized = index % 4 == 0
                    val glow = waveCenter?.let { (1f - abs(level - it) / waveWidth).coerceAtLeast(0f) } ?: 0f
                    val intensity = glow * glow * (3f - 2f * glow)
                    val depth = parallaxDepth * (1f - 0.52f * level)
                    translate(tilt.x * depth, tilt.y * depth * 0.9f) {
                        drawPath(
                            path = path,
                            brush = fade,
                            alpha = if (emphasized) 0.54f else 0.34f,
                            style = if (emphasized) indexStroke else regularStroke,
                        )
                        if (waveBrush != null && intensity > 0f) {
                            drawPath(path, waveBrush, alpha = intensity * 0.28f, style = haloStroke)
                            drawPath(path, waveBrush, alpha = intensity * 0.94f, style = waveStroke)
                        }
                    }
                }
            }
        },
    )
}

private fun contourPath(peak: Offset, radius: Float, level: Float, verticalScale: Float): Path = Path().apply {
    val center = peak + Offset(-radius * 0.13f, radius * 0.11f * verticalScale)
    val segments = 96
    for (segment in 0 until segments) {
        val angle = (2 * PI * segment / segments).toFloat()
        val outline = 1f + 0.16f * cos(2f * angle + 0.85f) + 0.13f * cos(3f * angle - 0.55f) +
            0.06f * sin(5f * angle + 0.35f) + 0.07f * level * sin(2f * angle - 0.65f)
        val x = cos(angle) * outline * radius
        val y = sin(angle) * outline * radius
        val pointX = center.x + x * 0.95f + y * 0.31f
        val pointY = center.y + (y * 0.95f - x * 0.31f) * verticalScale
        if (segment == 0) moveTo(pointX, pointY) else lineTo(pointX, pointY)
    }
    close()
}
