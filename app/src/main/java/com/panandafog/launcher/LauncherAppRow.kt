package com.panandafog.launcher

import android.content.pm.PackageManager
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SegmentedListItem
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ColorMatrix
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.graphics.drawable.toBitmap
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

@Composable
internal fun LauncherAppRow(
    app: LauncherApp,
    rank: Int,
    resultCount: Int,
    monochrome: Boolean,
    onOpen: () -> Unit,
    onShowActions: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val actionsLabel = stringResource(R.string.app_actions, app.label)
    val bestMatch = rank == 0
    val colors = MaterialTheme.colorScheme
    val contentColor = if (bestMatch) colors.onPrimaryContainer else colors.onSurface
    val shapes = if (bestMatch) {
        ListItemDefaults.segmentedShapes(index = 0, count = 1)
    } else {
        ListItemDefaults.segmentedShapes(index = resultCount - rank - 1, count = resultCount - 1)
    }
    val labelStyle = if (bestMatch) {
        MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.SemiBold)
    } else {
        MaterialTheme.typography.titleMedium
    }

    SegmentedListItem(
        onClick = onOpen,
        onLongClick = onShowActions,
        onLongClickLabel = actionsLabel,
        shapes = shapes,
        modifier = modifier.heightIn(min = if (bestMatch) 80.dp else 64.dp),
        verticalAlignment = Alignment.CenterVertically,
        colors = ListItemDefaults.segmentedColors(
            containerColor = if (bestMatch) colors.primaryContainer else colors.surfaceContainer,
            contentColor = contentColor,
        ),
        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp),
        leadingContent = {
            Box(
                modifier = Modifier
                    .size(if (bestMatch) 54.dp else 46.dp)
                    .background(
                        color = if (bestMatch) colors.surface else colors.surfaceContainerHighest,
                        shape = RoundedCornerShape(if (bestMatch) 20.dp else 16.dp),
                    ),
                contentAlignment = Alignment.Center,
            ) {
                AppIcon(
                    app = app,
                    monochrome = monochrome,
                    modifier = Modifier.size(if (bestMatch) 38.dp else 34.dp),
                )
            }
        },
    ) {
        Text(app.label, style = labelStyle, maxLines = 2, overflow = TextOverflow.Ellipsis)
    }
}

@Composable
internal fun LauncherAppActions(
    app: LauncherApp,
    monochrome: Boolean,
    onAction: (AppAction) -> Unit,
    onDismiss: () -> Unit,
) {
    val colors = MaterialTheme.colorScheme
    val actions = AppAction.entries.filter { it != AppAction.Uninstall || app.canUninstall }
    LauncherSheet(onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(start = 20.dp, end = 20.dp, bottom = 20.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(
                    modifier = Modifier
                        .size(44.dp)
                        .background(colors.primaryContainer, MaterialTheme.shapes.medium),
                    contentAlignment = Alignment.Center,
                ) {
                    AppIcon(app, monochrome, Modifier.size(32.dp))
                }
                Text(
                    text = app.label,
                    modifier = Modifier.semantics { heading() },
                    style = MaterialTheme.typography.titleLarge,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
            }

            Column(verticalArrangement = Arrangement.spacedBy(ListItemDefaults.SegmentedGap)) {
                actions.forEachIndexed { index, action ->
                    val actionColor =
                        if (action == AppAction.Uninstall && !monochrome) colors.error else colors.onSurface
                    SegmentedListItem(
                        onClick = { onAction(action) },
                        shapes = ListItemDefaults.segmentedShapes(index, actions.size),
                        verticalAlignment = Alignment.CenterVertically,
                        colors = ListItemDefaults.segmentedColors(
                            containerColor = colors.surfaceContainer,
                            contentColor = actionColor,
                            leadingContentColor = actionColor,
                        ),
                        leadingContent = {
                            Icon(painterResource(action.icon), contentDescription = null)
                        },
                    ) {
                        Text(stringResource(action.label))
                    }
                }
            }
        }
    }
}

private val monochromeIconFilter = ColorFilter.colorMatrix(ColorMatrix().apply { setToSaturation(0f) })

@Composable
private fun AppIcon(app: LauncherApp, monochrome: Boolean, modifier: Modifier = Modifier) {
    val packageManager = LocalContext.current.packageManager
    val pixels = with(LocalDensity.current) { 40.dp.roundToPx() }
    val icon by produceState<ImageBitmap?>(null, app, pixels) {
        value = withContext(Dispatchers.IO) {
            val drawable = try {
                packageManager.getActivityIcon(app.component)
            } catch (_: PackageManager.NameNotFoundException) {
                packageManager.defaultActivityIcon
            }
            drawable.toBitmap(pixels, pixels).asImageBitmap()
        }
    }

    icon?.let {
        Image(
            it,
            contentDescription = null,
            modifier = modifier,
            colorFilter = if (monochrome) monochromeIconFilter else null,
        )
    }
}
