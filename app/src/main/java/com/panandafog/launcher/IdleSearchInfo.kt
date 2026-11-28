package com.panandafog.launcher

import android.app.ActivityManager
import android.content.Context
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.currentStateAsState
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.withContext

@Composable
internal fun IdleSearchInfo(apps: List<LauncherApp>?) {
    val lifecycleState by LocalLifecycleOwner.current.lifecycle.currentStateAsState()
    if (!lifecycleState.isAtLeast(Lifecycle.State.STARTED)) return

    val context = LocalContext.current
    val appCount = remember(apps) { apps?.distinctBy(LauncherApp::packageName)?.size }
    val appCountLabel = appCount?.let { pluralStringResource(R.plurals.idle_search_app_count, it, it) }
    val latestAppCountLabel by rememberUpdatedState(appCountLabel)
    var visibleText by remember { mutableStateOf("") }

    LaunchedEffect(context) {
        val durationScale = coroutineContext[MotionDurationScale]
        val messages: List<suspend () -> String?> = listOf(
            { "..." },
            { latestAppCountLabel },
            { usedRamLabel(context) },
        )
        while (isActive) {
            for (message in messages) {
                val text = message() ?: continue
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
