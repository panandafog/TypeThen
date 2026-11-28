package com.panandafog.launcher

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBars
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.MaterialShapes
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.toShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.currentStateAsState
import kotlin.random.Random

internal fun LauncherBackground.brush(colors: ColorScheme, monochrome: Boolean): Brush =
    when (this) {
        LauncherBackground.None, LauncherBackground.Topography, LauncherBackground.Clock -> SolidColor(colors.surface)
        LauncherBackground.Geometry -> if (monochrome) {
            SolidColor(colors.surface)
        } else {
            Brush.verticalGradient(listOf(colors.surface, colors.surfaceContainerHigh))
        }
    }

@Composable
internal fun LauncherBackground.Artwork(
    appearance: LauncherAppearance,
    modifier: Modifier = Modifier,
    preview: Boolean = false,
    visible: Boolean = true,
    motionActive: Boolean = false,
) {
    when (this) {
        LauncherBackground.None -> Unit
        LauncherBackground.Topography -> TopographyArtwork(
            modifier, preview, appearance.topographyEffect, motionActive,
        )
        LauncherBackground.Clock -> ClockArtwork(appearance.clockStyle, modifier, preview, visible)
        LauncherBackground.Geometry -> if (preview) {
            GeometryArtwork(width = 30.dp, modifier = modifier, motionEnabled = false, motionActive = false)
        } else {
            BoxWithConstraints(
                modifier.windowInsetsPadding(WindowInsets.systemBars.union(WindowInsets.displayCutout)),
            ) {
                val widthFraction = if (appearance.geometryMotion) 0.86f else 0.94f
                val width = minOf(maxWidth * widthFraction, maxHeight * 0.55f, 456.dp)
                GeometryArtwork(
                    width = width,
                    modifier = Modifier.align(Alignment.Center).offset(y = -maxHeight * 0.08f),
                    motionEnabled = appearance.geometryMotion,
                    motionActive = motionActive,
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun GeometryArtwork(
    width: Dp,
    modifier: Modifier,
    motionEnabled: Boolean,
    motionActive: Boolean,
) {
    val colors = MaterialTheme.colorScheme
    Box(modifier.size(width = width, height = width * 0.77f)) {
        val layout = if (motionEnabled) {
            val seed = rememberSaveable { Random.nextInt() }
            remember(seed) { geometryLayout(seed) }
        } else staticLayout
        val motion = if (motionEnabled) {
            val lifecycleState = LocalLifecycleOwner.current.lifecycle.currentStateAsState()
            rememberGeometryMotion(
                active = motionActive && lifecycleState.value.isAtLeast(Lifecycle.State.STARTED),
            )
        } else null
        Spacer(
            Modifier
                .align(Alignment.Center)
                .offset(x = width * layout.flower.x, y = width * layout.flower.y)
                .size(width * 0.70f)
                .moveGeometry(motion, depth = minOf(width * 0.05f, 15.dp), phaseOffset = 0f, rockDegrees = 10f)
                .rotate(layout.flower.rotation)
                .background(colors.primaryContainer, MaterialShapes.Cookie9Sided.toShape()),
        )
        Spacer(
            Modifier
                .align(Alignment.Center)
                .offset(x = width * layout.clover.x, y = width * layout.clover.y)
                .size(width * 0.29f)
                .moveGeometry(
                    motion,
                    depth = minOf(width * 0.07f, 22.dp),
                    phaseOffset = 2.1f,
                    rockDegrees = 6f,
                    turnsPerCycle = 1,
                )
                .rotate(layout.clover.rotation)
                .background(colors.tertiaryContainer, MaterialShapes.Clover4Leaf.toShape()),
        )
        Spacer(
            Modifier
                .align(Alignment.Center)
                .offset(x = width * layout.pill.x, y = width * layout.pill.y)
                .size(width * 0.36f)
                .moveGeometry(motion, depth = minOf(width * 0.08f, 25.dp), phaseOffset = 4.2f, rockDegrees = 21f)
                .rotate(layout.pill.rotation)
                .background(colors.secondaryContainer, MaterialShapes.Pill.toShape()),
        )
    }
}

private data class FigurePlacement(val x: Float, val y: Float, val rotation: Float)

private data class GeometryLayout(
    val flower: FigurePlacement,
    val clover: FigurePlacement,
    val pill: FigurePlacement,
)

private val staticLayout = GeometryLayout(
    flower = FigurePlacement(x = -0.10f, y = 0.025f, rotation = -14f),
    clover = FigurePlacement(x = 0.29f, y = -0.21f, rotation = 14f),
    pill = FigurePlacement(x = 0.275f, y = 0.155f, rotation = -28f),
)

private fun geometryLayout(seed: Int): GeometryLayout {
    val random = Random(seed)
    val horizontal = if (random.nextBoolean()) 1f else -1f
    val vertical = if (random.nextBoolean()) 1f else -1f
    fun vary(placement: FigurePlacement) = FigurePlacement(
        x = placement.x * horizontal * 0.88f + (random.nextFloat() - 0.5f) * 0.07f,
        y = placement.y * vertical + (random.nextFloat() - 0.5f) * 0.08f,
        rotation = placement.rotation * horizontal * vertical + (random.nextFloat() - 0.5f) * 18f,
    )
    return GeometryLayout(vary(staticLayout.flower), vary(staticLayout.clover), vary(staticLayout.pill))
}
