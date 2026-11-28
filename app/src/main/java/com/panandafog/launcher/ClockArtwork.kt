package com.panandafog.launcher

import android.app.LocaleManager
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.res.Configuration
import android.database.ContentObserver
import android.os.Handler
import android.os.Looper
import android.provider.Settings
import android.text.format.DateFormat
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBars
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.MaterialShapes
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.toShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.hideFromAccessibility
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.LifecycleStartEffect
import java.util.Calendar
import kotlin.math.cos
import kotlin.math.sin

private val clockCardShape = RoundedCornerShape(topStart = 44.dp, topEnd = 24.dp, bottomEnd = 44.dp, bottomStart = 24.dp)

@Composable
internal fun ClockArtwork(style: ClockStyle, modifier: Modifier, preview: Boolean, visible: Boolean) {
    val reading = rememberClockReading(live = !preview && visible)
    if (preview) {
        ClockThumbnail(style, reading, modifier)
        return
    }

    val colors = MaterialTheme.colorScheme
    BoxWithConstraints(
        modifier
            .fillMaxSize()
            .windowInsetsPadding(WindowInsets.systemBars.union(WindowInsets.displayCutout))
            .padding(horizontal = 20.dp)
            .then(if (visible) Modifier else Modifier.semantics { hideFromAccessibility() }),
        contentAlignment = Alignment.Center,
    ) {
        val dockClearance = minOf(120.dp, maxHeight * 0.34f)
        val clockHeight = maxHeight - dockClearance
        val sideBySide = clockHeight < 290.dp && maxWidth >= 292.dp
        val dialWidthFraction = if (sideBySide) 0.36f else 0.64f
        val dialSize = minOf(maxWidth * dialWidthFraction, clockHeight * 0.57f, 176.dp)
        Box(Modifier.fillMaxSize().padding(bottom = dockClearance), contentAlignment = Alignment.Center) {
            when (style) {
                ClockStyle.Display -> Column(
                    modifier = Modifier.widthIn(max = 460.dp).fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    ClockTime(reading.time, colors.primary, maxSize = 106.sp, alignment = TextAlign.Center)
                    ClockDate(reading.date, colors.onTertiaryContainer, colors.tertiaryContainer)
                }

                ClockStyle.Card -> Column(
                    modifier = Modifier
                        .widthIn(max = 410.dp)
                        .fillMaxWidth()
                        .background(colors.primaryContainer, clockCardShape)
                        .padding(horizontal = 22.dp, vertical = 14.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    ClockDate(reading.date, colors.onSecondaryContainer, colors.secondaryContainer)
                    ClockTime(reading.time, colors.onPrimaryContainer, maxSize = 88.sp, alignment = TextAlign.Start)
                }

                ClockStyle.Dial -> if (sideBySide) {
                    Row(
                        modifier = Modifier.widthIn(max = 400.dp).fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(16.dp),
                    ) {
                        ClockFace(reading.hours, reading.minutes, Modifier.size(dialSize))
                        DialCaption(reading, Modifier.weight(1f))
                    }
                } else {
                    Column(
                        modifier = Modifier.widthIn(max = 320.dp).fillMaxWidth(),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        ClockFace(reading.hours, reading.minutes, Modifier.size(dialSize))
                        DialCaption(reading)
                    }
                }
            }
        }
    }
}

@Composable
private fun ClockTime(time: String, color: Color, maxSize: TextUnit, alignment: TextAlign) {
    Text(
        text = time,
        modifier = Modifier.fillMaxWidth(),
        color = color,
        style = MaterialTheme.typography.displayLarge.copy(
            fontWeight = FontWeight.Black,
            fontFeatureSettings = "tnum",
            letterSpacing = (-0.045f).em,
            lineHeight = 1.02f.em,
        ),
        textAlign = alignment,
        maxLines = 1,
        softWrap = false,
        autoSize = TextAutoSize.StepBased(minFontSize = 10.sp, maxFontSize = maxSize, stepSize = 1.sp),
    )
}

@Composable
private fun ClockDate(date: String, color: Color, container: Color) {
    Text(
        text = date,
        modifier = Modifier.background(container, CircleShape).padding(horizontal = 14.dp, vertical = 5.dp),
        color = color,
        style = MaterialTheme.typography.titleMedium,
        textAlign = TextAlign.Center,
        maxLines = 1,
        autoSize = TextAutoSize.StepBased(minFontSize = 8.sp, maxFontSize = 16.sp, stepSize = 1.sp),
    )
}

@Composable
private fun DialCaption(reading: ClockReading, modifier: Modifier = Modifier) {
    val colors = MaterialTheme.colorScheme
    Column(modifier, horizontalAlignment = Alignment.CenterHorizontally) {
        ClockTime(reading.time, colors.primary, maxSize = 46.sp, alignment = TextAlign.Center)
        ClockDate(reading.date, colors.onSurface, colors.surfaceContainerHigh)
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun ClockFace(hours: Float, minutes: Int, modifier: Modifier) {
    val colors = MaterialTheme.colorScheme
    val ink = colors.onTertiaryContainer
    Canvas(modifier.background(colors.tertiaryContainer, MaterialShapes.Cookie9Sided.toShape())) {
        val radius = size.minDimension / 2f
        for (mark in 0 until 12) {
            val major = mark % 3 == 0
            drawCircle(
                color = ink.copy(alpha = if (major) 0.72f else 0.38f),
                radius = radius * if (major) 0.028f else 0.017f,
                center = center + clockDirection(mark / 12f) * (radius * 0.75f),
            )
        }
        drawLine(ink, center, center + clockDirection(hours / 12f) * (radius * 0.43f), radius * 0.09f, StrokeCap.Round)
        drawLine(
            ink.copy(alpha = 0.8f), center, center + clockDirection(minutes / 60f) * (radius * 0.65f),
            radius * 0.05f, StrokeCap.Round,
        )
        drawCircle(ink, radius * 0.06f)
    }
}

private fun clockDirection(turn: Float): Offset = Offset(sin(turn * FULL_TURN), -cos(turn * FULL_TURN))

@Composable
private fun ClockThumbnail(style: ClockStyle, reading: ClockReading, modifier: Modifier) {
    val colors = MaterialTheme.colorScheme
    Box(modifier.fillMaxSize().clearAndSetSemantics { }, contentAlignment = Alignment.Center) {
        if (style == ClockStyle.Dial) {
            ClockFace(reading.hours, reading.minutes, Modifier.size(22.dp))
        } else {
            val card = style == ClockStyle.Card
            Column(
                modifier = Modifier
                    .size(width = 33.dp, height = 22.dp)
                    .background(if (card) colors.primaryContainer else colors.surface, RoundedCornerShape(6.dp))
                    .padding(horizontal = 3.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center,
            ) {
                Text(
                    text = reading.time,
                    color = if (card) colors.onPrimaryContainer else colors.primary,
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold, lineHeight = 1.em),
                    maxLines = 1,
                    autoSize = TextAutoSize.StepBased(minFontSize = 3.sp, maxFontSize = 9.sp, stepSize = 1.sp),
                )
                Spacer(
                    Modifier
                        .padding(top = 2.dp)
                        .size(width = 11.dp, height = 2.dp)
                        .background(if (card) colors.secondaryContainer else colors.tertiaryContainer, CircleShape),
                )
            }
        }
    }
}

private data class ClockReading(val time: String, val date: String, val hours: Float, val minutes: Int)

@Composable
private fun rememberClockReading(live: Boolean): ClockReading {
    val context = LocalContext.current
    val locales = LocalConfiguration.current.locales
    var reading by remember(context, locales) { mutableStateOf(readClock(clockFormattingContext(context))) }
    if (live) {
        LifecycleStartEffect(context, locales) {
            var formattingContext = clockFormattingContext(context)
            val receiver = object : BroadcastReceiver() {
                override fun onReceive(context: Context, intent: Intent) {
                    if (intent.action == Intent.ACTION_LOCALE_CHANGED) {
                        formattingContext = clockFormattingContext(context)
                    }
                    reading = readClock(formattingContext)
                }
            }
            val filter = IntentFilter(Intent.ACTION_TIME_TICK).apply {
                addAction(Intent.ACTION_TIME_CHANGED)
                addAction(Intent.ACTION_TIMEZONE_CHANGED)
                addAction(Intent.ACTION_DATE_CHANGED)
                addAction(Intent.ACTION_LOCALE_CHANGED)
            }
            val timeFormatObserver = object : ContentObserver(Handler(Looper.getMainLooper())) {
                override fun onChange(selfChange: Boolean) {
                    reading = readClock(formattingContext)
                }
            }
            ContextCompat.registerReceiver(context, receiver, filter, ContextCompat.RECEIVER_NOT_EXPORTED)
            context.contentResolver.registerContentObserver(
                Settings.System.getUriFor(Settings.System.TIME_12_24), false, timeFormatObserver,
            )
            reading = readClock(formattingContext)
            onStopOrDispose {
                context.unregisterReceiver(receiver)
                context.contentResolver.unregisterContentObserver(timeFormatObserver)
            }
        }
    }
    return reading
}

private fun clockFormattingContext(context: Context): Context {
    val systemLocales = context.getSystemService(LocaleManager::class.java)?.systemLocales ?: return context
    if (systemLocales.isEmpty || systemLocales == context.resources.configuration.locales) return context
    return context.createConfigurationContext(Configuration().apply { setLocales(systemLocales) })
}

private fun readClock(context: Context): ClockReading {
    val now = Calendar.getInstance()
    val date = now.time
    val minutes = now.get(Calendar.MINUTE)
    return ClockReading(
        time = DateFormat.getTimeFormat(context).format(date),
        date = DateFormat.getDateFormat(context).format(date),
        hours = now.get(Calendar.HOUR) + minutes / 60f,
        minutes = minutes,
    )
}
