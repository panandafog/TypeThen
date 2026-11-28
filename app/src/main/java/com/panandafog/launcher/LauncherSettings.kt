package com.panandafog.launcher

import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.Icon
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.ListItemShapes
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MenuDefaults
import androidx.compose.material3.SegmentedListItem
import androidx.compose.material3.SelectableDropdownMenuItem
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp

@Composable
internal fun LauncherSettings(
    appearance: LauncherAppearance,
    onAppearanceChange: (LauncherAppearance) -> Unit,
    onOpenSystemSettings: () -> Unit,
    onDismiss: () -> Unit,
) {
    LauncherSheet(onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(start = 20.dp, end = 20.dp, bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            Text(
                stringResource(R.string.launcher_settings),
                modifier = Modifier.padding(horizontal = 8.dp).semantics { heading() },
                style = MaterialTheme.typography.headlineSmall,
            )
            Column(verticalArrangement = Arrangement.spacedBy(ListItemDefaults.SegmentedGap)) {
                SettingsPicker(
                    title = R.string.palette,
                    selected = appearance.palette,
                    options = LauncherPalette.entries,
                    label = LauncherPalette::label,
                    shapes = ListItemDefaults.segmentedShapes(index = 0, count = 2),
                    onSelect = { onAppearanceChange(appearance.copy(palette = it)) },
                )
                SettingsPicker(
                    title = R.string.theme_mode,
                    selected = appearance.mode,
                    options = LauncherThemeMode.entries,
                    label = LauncherThemeMode::label,
                    shapes = ListItemDefaults.segmentedShapes(index = 1, count = 2),
                    onSelect = { onAppearanceChange(appearance.copy(mode = it)) },
                )
            }
            SegmentedListItem(
                onClick = onOpenSystemSettings,
                shapes = ListItemDefaults.segmentedShapes(index = 0, count = 1),
                verticalAlignment = Alignment.CenterVertically,
                leadingContent = {
                    Icon(painterResource(R.drawable.ic_settings), contentDescription = null)
                },
            ) {
                Text(stringResource(R.string.system_settings))
            }
        }
    }
}

@Composable
private fun <T> SettingsPicker(
    @StringRes title: Int,
    selected: T,
    options: List<T>,
    label: (T) -> Int,
    shapes: ListItemShapes,
    onSelect: (T) -> Unit,
) {
    var expanded by remember { mutableStateOf(false) }
    Box {
        SegmentedListItem(
            onClick = { expanded = true },
            shapes = shapes,
            verticalAlignment = Alignment.CenterVertically,
            supportingContent = { Text(stringResource(label(selected))) },
            trailingContent = {
                Icon(painterResource(R.drawable.ic_expand_more), contentDescription = null)
            },
        ) {
            Text(stringResource(title))
        }
        DropdownMenu(
            expanded = expanded,
            onDismissRequest = { expanded = false },
            modifier = Modifier.widthIn(min = 208.dp),
            shape = MaterialTheme.shapes.large,
            containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
        ) {
            options.forEachIndexed { index, option ->
                SelectableDropdownMenuItem(
                    selected = option == selected,
                    onClick = {
                        expanded = false
                        onSelect(option)
                    },
                    text = { Text(stringResource(label(option))) },
                    shapes = MenuDefaults.itemShape(index, options.size),
                    modifier = Modifier.padding(horizontal = 4.dp),
                )
            }
        }
    }
}
