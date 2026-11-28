package com.panandafog.launcher

import android.app.ActivityManager
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.icu.text.MeasureFormat
import android.icu.util.Measure
import android.icu.util.MeasureUnit
import android.os.BatteryManager
import android.os.Build
import android.os.StatFs
import android.os.SystemClock
import android.text.format.Formatter
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.MotionDurationScale
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.currentStateAsState
import java.text.NumberFormat
import java.util.Locale
import java.util.concurrent.TimeUnit
import kotlin.math.roundToInt
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.withContext

@Composable
internal fun IdleSearchInfo(apps: List<LauncherApp>?) {
    val lifecycleState by LocalLifecycleOwner.current.lifecycle.currentStateAsState()
    if (!lifecycleState.isAtLeast(Lifecycle.State.STARTED)) return

    val context = LocalContext.current
    val locale = LocalConfiguration.current.locales[0]
    val resources = LocalResources.current
    val view = LocalView.current
    val appCount = remember(apps) { apps?.distinctBy(LauncherApp::packageName)?.size }
    val appCountLabel = appCount?.let { pluralStringResource(R.plurals.idle_search_app_count, it, it) }
    val latestAppCountLabel by rememberUpdatedState(appCountLabel)
    var visibleText by remember(locale) { mutableStateOf("") }

    LaunchedEffect(context, locale, resources, view) {
        val durationScale = coroutineContext[MotionDurationScale]
        val messages: List<suspend () -> String?> = listOf(
            { "..." },
            { latestAppCountLabel },
            { usedRamLabel(context) },
            { freeStorageLabel(context) },
            { batteryTemperatureLabel(context, locale) },
            {
                batteryExtra(context, BatteryManager.EXTRA_CYCLE_COUNT)?.takeIf { it > 0 }?.let {
                    resources.getString(R.string.idle_search_battery_cycles, it)
                }
            },
            { chargeTimeLabel(context, locale) },
            { uptimeLabel(context, locale) },
            {
                view.display?.mode?.let {
                    resources.getString(R.string.idle_search_resolution, it.physicalWidth, it.physicalHeight)
                }
            },
            {
                view.display?.mode?.refreshRate?.takeIf { it.isFinite() && it > 0f }?.let {
                    resources.getString(R.string.idle_search_refresh_rate, it.roundToInt())
                }
            },
            { resources.getString(R.string.idle_search_android_version, Build.VERSION.RELEASE) },
        )
        var lastMessage: (suspend () -> String?)? = null
        while (isActive) {
            val remaining = ArrayDeque(messages.shuffled())
            while (remaining.isNotEmpty()) {
                val message = remaining.removeFirst()
                if (message === lastMessage && remaining.isNotEmpty()) {
                    remaining.addLast(message)
                    continue
                }
                val text = message() ?: continue
                lastMessage = message
                delay(280L)
                val animateLetters = durationScale?.scaleFactor != 0f
                if (animateLetters) {
                    for (length in 1..text.length) {
                        visibleText = text.take(length)
                        if (length < text.length) delay(95L)
                    }
                } else {
                    visibleText = text
                }

                delay(2_000L)

                if (animateLetters) {
                    for (length in text.lastIndex downTo 0) {
                        visibleText = text.take(length)
                        if (length > 0) delay(55L)
                    }
                } else {
                    visibleText = ""
                }
            }
        }
    }

    Text(
        text = visibleText,
        modifier = Modifier.padding(start = 24.dp).clearAndSetSemantics { },
        style = MaterialTheme.typography.titleMedium,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
    )
}

private suspend fun usedRamLabel(context: Context): String? {
    val memory = withContext(Dispatchers.IO) {
        val manager = context.getSystemService(ActivityManager::class.java) ?: return@withContext null
        ActivityManager.MemoryInfo().also(manager::getMemoryInfo)
    } ?: return null
    if (memory.totalMem <= 0L) return null

    val usedBytes = memory.totalMem - memory.availMem.coerceIn(0L, memory.totalMem)
    return context.getString(R.string.idle_search_ram, Formatter.formatShortFileSize(context, usedBytes))
}

private suspend fun batteryExtra(context: Context, key: String): Int? = withContext(Dispatchers.IO) {
    context.registerReceiver(null, IntentFilter(Intent.ACTION_BATTERY_CHANGED))
        ?.getIntExtra(key, Int.MIN_VALUE)
        ?.takeUnless { it == Int.MIN_VALUE }
}

private suspend fun batteryTemperatureLabel(context: Context, locale: Locale): String? {
    val temperatureTenths = batteryExtra(context, BatteryManager.EXTRA_TEMPERATURE) ?: return null
    val degrees = NumberFormat.getNumberInstance(locale).format(temperatureTenths / 10.0)
    return context.getString(R.string.idle_search_battery_temperature, degrees)
}

private suspend fun chargeTimeLabel(context: Context, locale: Locale): String? {
    val remainingMillis = withContext(Dispatchers.IO) {
        context.getSystemService(BatteryManager::class.java)
            ?.computeChargeTimeRemaining()
    }?.takeIf { it > 0L } ?: return null
    val minutes = TimeUnit.MILLISECONDS.toMinutes(remainingMillis - 1) + 1
    val duration = MeasureFormat.getInstance(locale, MeasureFormat.FormatWidth.SHORT)
        .formatMeasures(Measure(minutes, MeasureUnit.MINUTE))
    return context.getString(R.string.idle_search_charge_time, duration)
}

private fun uptimeLabel(context: Context, locale: Locale): String {
    val minutes = TimeUnit.MILLISECONDS.toMinutes(SystemClock.elapsedRealtime())
    val uptime = when {
        minutes >= 1_440 -> Measure(minutes / 1_440, MeasureUnit.DAY)
        minutes >= 60 -> Measure(minutes / 60, MeasureUnit.HOUR)
        else -> Measure(minutes, MeasureUnit.MINUTE)
    }
    val duration = MeasureFormat.getInstance(locale, MeasureFormat.FormatWidth.SHORT).formatMeasures(uptime)
    return context.getString(R.string.idle_search_uptime, duration)
}

private suspend fun freeStorageLabel(context: Context): String? {
    val availableBytes = withContext(Dispatchers.IO) {
        try {
            StatFs(context.filesDir.path).availableBytes
        } catch (_: IllegalArgumentException) {
            null
        }
    } ?: return null
    return context.getString(R.string.idle_search_free_storage, Formatter.formatShortFileSize(context, availableBytes))
}
