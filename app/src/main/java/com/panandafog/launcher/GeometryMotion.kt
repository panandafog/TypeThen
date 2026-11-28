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
import androidx.lifecycle.compose.LifecycleStartEffect
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.sign
import kotlin.math.sin
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.isActive

internal const val FULL_TURN = (2 * PI).toFloat()
private const val TILT_DEAD_ZONE = (1.25 * PI / 180).toFloat()
private const val TILT_RESPONSE_RANGE = (25 * PI / 180).toFloat()
private const val TILT_CALIBRATION_NANOS = 280_000_000L
private const val TILT_RECENTER_NANOS = 8_000_000_000f
private val tiltSensorTypes = intArrayOf(
    Sensor.TYPE_ROTATION_VECTOR,
    Sensor.TYPE_GAME_ROTATION_VECTOR,
    Sensor.TYPE_GRAVITY,
    Sensor.TYPE_ACCELEROMETER,
)

internal class GeometryMotion(
    val tilt: State<Offset>,
    val phase: State<Float>,
)

@Composable
internal fun rememberGeometryMotion(active: Boolean): GeometryMotion {
    val tilt = rememberDeviceTilt(active)
    val phase = rememberMotionPhase(active, periodMillis = 14_000)
    return remember(tilt, phase) { GeometryMotion(tilt, phase) }
}

@Composable
internal fun rememberMotionPhase(active: Boolean, periodMillis: Int): State<Float> {
    val phase = remember { mutableFloatStateOf(0f) }
    LaunchedEffect(active, periodMillis) {
        if (!active) return@LaunchedEffect

        val periodNanos = periodMillis * 1_000_000f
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
                    val advance = (frame - previous) / periodNanos / scale * FULL_TURN
                    phase.floatValue = (phase.floatValue + advance) % FULL_TURN
                }
                previousFrame = frame
            }
        }
    }
    return phase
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
        translationX = (depth * (2.1f * tilt.x + horizontalDrift)).toPx()
        translationY = (depth * (1.9f * tilt.y + verticalDrift)).toPx()
        cameraDistance = 650.dp.toPx()
        rotationX = 24f * tilt.y + 6f * cos(angle)
        rotationY = -24f * tilt.x + 6f * sin(angle)
        rotationZ = phase * (180f / PI.toFloat()) * turnsPerCycle +
            rockDegrees * sin(angle + 0.6f) + 16f * tilt.x + 8f * tilt.y
        val scale = 1f + 0.03f * cos(angle)
        scaleX = scale
        scaleY = scale
    }
}

@Composable
internal fun rememberDeviceTilt(active: Boolean): State<Offset> {
    val context = LocalContext.current
    val rotation = LocalView.current.display?.rotation ?: Surface.ROTATION_0
    val sensors = remember(context) { context.getSystemService(SensorManager::class.java) }
    val tilt = remember { mutableStateOf(Offset.Zero) }
    if (!active) return tilt

    LifecycleStartEffect(sensors, rotation) {
        val matrix = FloatArray(9)
        val calibration = TiltCalibration()
        val listener = object : SensorEventListener {
            override fun onSensorChanged(event: SensorEvent) {
                val type = event.sensor.type
                val x: Float
                val y: Float
                val z: Float
                if (type == Sensor.TYPE_ROTATION_VECTOR || type == Sensor.TYPE_GAME_ROTATION_VECTOR) {
                    SensorManager.getRotationMatrixFromVector(matrix, event.values)
                    // The last row expresses the vertical axis in device coordinates.
                    x = matrix[6]
                    y = matrix[7]
                    z = matrix[8]
                } else {
                    x = event.values[0] / SensorManager.GRAVITY_EARTH
                    y = event.values[1] / SensorManager.GRAVITY_EARTH
                    z = event.values[2] / SensorManager.GRAVITY_EARTH
                }
                val magnitude = hypot(hypot(x, y), z)
                if (!magnitude.isFinite() || magnitude < 0.1f) return
                if (type == Sensor.TYPE_ACCELEROMETER && magnitude !in 0.75f..1.25f) return
                val screenTilt = when (rotation) {
                    Surface.ROTATION_90 -> screenTiltAngles(y, x, z)
                    Surface.ROTATION_180 -> screenTiltAngles(-x, y, z)
                    Surface.ROTATION_270 -> screenTiltAngles(-y, -x, z)
                    else -> screenTiltAngles(x, -y, z)
                }

                val target = calibration.update(screenTilt, event.timestamp)
                val smoothing = if (type == Sensor.TYPE_ACCELEROMETER) 0.16f else 0.28f
                tilt.value += (target - tilt.value) * smoothing
            }

            override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) = Unit
        }
        if (sensors != null) {
            tiltSensorTypes.any { type ->
                sensors.getDefaultSensor(type)?.let {
                    sensors.registerListener(listener, it, SensorManager.SENSOR_DELAY_GAME)
                } == true
            }
        }
        onStopOrDispose {
            sensors?.unregisterListener(listener)
        }
    }
    return tilt
}

internal fun screenTiltAngles(x: Float, y: Float, z: Float): Offset =
    Offset(atan2(x, hypot(y, z)), atan2(y, z))

internal fun tiltRelativeTo(angles: Offset, baseline: Offset): Offset {
    val roll = angles.x - baseline.x
    val pitch = wrapAngle(angles.y - baseline.y)
    // Pitch becomes ambiguous when gravity is aligned with the screen's horizontal axis.
    val pitchWeight = minOf(cos(angles.x), cos(baseline.x)).coerceAtLeast(0f)
    return Offset(tiltResponse(roll), tiltResponse(pitch * pitchWeight))
}

private fun wrapAngle(angle: Float): Float = atan2(sin(angle), cos(angle))

private fun tiltResponse(angle: Float): Float {
    val movement = (abs(angle) - TILT_DEAD_ZONE).coerceAtLeast(0f)
    return sign(angle) * movement / (TILT_RESPONSE_RANGE + movement)
}

internal class TiltCalibration {
    private var neutral: Offset? = null
    private var startedAt = 0L
    private var lastSampleAt = 0L

    fun update(angles: Offset, timestamp: Long): Offset {
        val previous = neutral ?: angles.also { startedAt = timestamp }
        val calibrating = timestamp - startedAt < TILT_CALIBRATION_NANOS
        val elapsed = (timestamp - lastSampleAt).coerceIn(0L, 100_000_000L)
        lastSampleAt = timestamp

        val follow = if (calibrating) 0.25f else elapsed / TILT_RECENTER_NANOS
        val reference = Offset(
            previous.x + (angles.x - previous.x) * follow,
            wrapAngle(previous.y + wrapAngle(angles.y - previous.y) * follow),
        )
        neutral = reference
        return if (calibrating) Offset.Zero else tiltRelativeTo(angles, reference)
    }
}
