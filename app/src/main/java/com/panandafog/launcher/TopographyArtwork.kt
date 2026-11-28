package com.panandafog.launcher

import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.dp
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.pow
import kotlin.math.sin

@Composable
internal fun TopographyArtwork(modifier: Modifier, preview: Boolean) {
    val ink = MaterialTheme.colorScheme.primary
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
            onDrawBehind {
                contours.forEachIndexed { index, path ->
                    val emphasized = index % 4 == 0
                    drawPath(
                        path = path,
                        brush = fade,
                        alpha = if (emphasized) 0.54f else 0.34f,
                        style = if (emphasized) indexStroke else regularStroke,
                    )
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
