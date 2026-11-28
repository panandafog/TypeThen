package com.panandafog.launcher

import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import android.view.Surface
import androidx.compose.animation.core.withInfiniteAnimationFrameNanos
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Modifier
import androidx.compose.ui.MotionDurationScale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.LifecycleResumeEffect
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.isActive

private const val DRIFT_CYCLE_NANOS = 14_000_000_000f
private const val FULL_TURN = (2 * PI).toFloat()

internal class GeometryMotion(
    val tilt: State<Offset>,
    val phase: State<Float>,
)

@Composable
internal fun rememberGeometryMotion(active: Boolean): GeometryMotion {
    val tilt = rememberDeviceTilt(active)
    val phase = remember { mutableFloatStateOf(0f) }
    LaunchedEffect(active) {
        if (!active) return@LaunchedEffect

        val durationScale = coroutineContext[MotionDurationScale]
        var previousFrame: Long? = null
        while (isActive) {
            val scale = durationScale?.scaleFactor ?: 1f
            if (scale == 0f) {
                snapshotFlow { durationScale?.scaleFactor ?: 1f }.first { it > 0f }
                previousFrame = null
                continue
            }
            withInfiniteAnimationFrameNanos { frame ->
                previousFrame?.let { previous ->
                    val advance = (frame - previous) / DRIFT_CYCLE_NANOS / scale * FULL_TURN
                    phase.floatValue = (phase.floatValue + advance) % FULL_TURN
                }
                previousFrame = frame
            }
        }
    }
    return remember(tilt, phase) { GeometryMotion(tilt, phase) }
}

internal fun Modifier.moveGeometry(
    motion: GeometryMotion?,
    depth: Dp,
    phaseOffset: Float,
    rockDegrees: Float,
    turnsPerCycle: Int = 0,
): Modifier {
    if (motion == null) return this
    return graphicsLayer {
        val phase = motion.phase.value
        val angle = phase + phaseOffset
        val horizontalDrift = 0.6f * sin(angle) + 0.18f * sin(2f * angle)
        val verticalDrift = 0.7f * cos(angle + 0.3f) + 0.22f * sin(2f * angle + 0.6f)
        val tilt = motion.tilt.value
        translationX = (depth * (tilt.x + horizontalDrift)).toPx()
        translationY = (depth * (tilt.y + verticalDrift)).toPx()
        cameraDistance = 650.dp.toPx()
        rotationX = 13f * tilt.y + 6f * cos(angle)
        rotationY = -13f * tilt.x + 6f * sin(angle)
        rotationZ = phase * (180f / PI.toFloat()) * turnsPerCycle +
            rockDegrees * sin(angle + 0.6f) + 8f * tilt.x + 4f * tilt.y
        val scale = 1f + 0.03f * cos(angle)
        scaleX = scale
        scaleY = scale
    }
}

@Composable
private fun rememberDeviceTilt(active: Boolean): State<Offset> {
    val context = LocalContext.current
    val rotation = LocalView.current.display?.rotation ?: Surface.ROTATION_0
    val sensors = remember(context) { context.getSystemService(SensorManager::class.java) }
    val tilt = remember { mutableStateOf(Offset.Zero) }
    val neutral = remember(rotation) { mutableStateOf<Offset?>(null) }
    if (!active) return tilt

    LifecycleResumeEffect(sensors, rotation) {
        val sensor = sensors?.getDefaultSensor(Sensor.TYPE_ROTATION_VECTOR)
            ?: sensors?.getDefaultSensor(Sensor.TYPE_GRAVITY)
        val matrix = FloatArray(9)
        val listener = object : SensorEventListener {
            override fun onSensorChanged(event: SensorEvent) {
                val gravity = if (event.sensor.type == Sensor.TYPE_ROTATION_VECTOR) {
                    SensorManager.getRotationMatrixFromVector(matrix, event.values)
                    // The last row expresses the vertical axis in device coordinates.
                    Offset(matrix[6], matrix[7])
                } else {
                    Offset(event.values[0], event.values[1]) / SensorManager.GRAVITY_EARTH
                }
                if (!gravity.x.isFinite() || !gravity.y.isFinite()) return
                val screenTilt = when (rotation) {
                    Surface.ROTATION_90 -> Offset(gravity.y, gravity.x)
                    Surface.ROTATION_180 -> Offset(-gravity.x, gravity.y)
                    Surface.ROTATION_270 -> Offset(-gravity.y, -gravity.x)
                    else -> Offset(gravity.x, -gravity.y)
                }

                val baseline = neutral.value ?: screenTilt.also { neutral.value = it }
                val delta = (screenTilt - baseline) * 3f
                val target = Offset(delta.x.coerceIn(-1f, 1f), delta.y.coerceIn(-1f, 1f))
                tilt.value += (target - tilt.value) * 0.2f
            }

            override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) = Unit
        }
        if (sensor != null) {
            sensors?.registerListener(listener, sensor, SensorManager.SENSOR_DELAY_GAME)
        }
        onPauseOrDispose {
            sensors?.unregisterListener(listener)
        }
    }
    return tilt
}
