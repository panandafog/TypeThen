package com.panandafog.launcher

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.Icon
import androidx.compose.material3.ListItemDefaults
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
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
            PalettePicker(
                selected = appearance.palette,
                onSelect = { onAppearanceChange(appearance.copy(palette = it)) },
            )
            Column(verticalArrangement = Arrangement.spacedBy(ListItemDefaults.SegmentedGap)) {
                ThemeModePicker(
                    selected = appearance.mode,
                    onSelect = { onAppearanceChange(appearance.copy(mode = it)) },
                )
                SegmentedListItem(
                    onClick = onOpenSystemSettings,
                    shapes = ListItemDefaults.segmentedShapes(index = 1, count = 2),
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
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun PalettePicker(
    selected: LauncherPalette,
    onSelect: (LauncherPalette) -> Unit,
) {
    val colors = MaterialTheme.colorScheme
    val dark = isSystemInDarkTheme()
    val shape = MaterialTheme.shapes.large
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(
            stringResource(R.string.palette),
            modifier = Modifier.semantics { heading() },
            style = MaterialTheme.typography.titleMedium,
        )
        FlowRow(
            modifier = Modifier.selectableGroup(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            for (palette in LauncherPalette.entries) {
                val scheme = palette.colorScheme(dark)
                val label = stringResource(palette.label)
                val isSelected = palette == selected
                Box(
                    modifier = Modifier
                        .size(52.dp)
                        .clip(shape)
                        .selectable(
                            selected = isSelected,
                            role = Role.RadioButton,
                            onClick = { onSelect(palette) },
                        )
                        .semantics { contentDescription = label }
                        .border(
                            width = if (isSelected) 2.dp else 1.dp,
                            color = if (isSelected) colors.onSurface else colors.outlineVariant,
                            shape = shape,
                        ),
                ) {
                    Row(Modifier.fillMaxSize()) {
                        Box(Modifier.weight(2f).fillMaxHeight().background(scheme.primary))
                        Box(
                            Modifier.weight(1f).fillMaxHeight().background(
                                if (palette.monochrome) scheme.surface else scheme.secondaryContainer,
                            ),
                        )
                        Box(Modifier.weight(1f).fillMaxHeight().background(scheme.tertiaryContainer))
                    }
                    if (isSelected) {
                        Box(
                            modifier = Modifier
                                .align(Alignment.BottomEnd)
                                .padding(5.dp)
                                .size(20.dp)
                                .background(colors.surface, CircleShape),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(
                                painterResource(R.drawable.ic_check),
                                contentDescription = null,
                                modifier = Modifier.size(14.dp),
                                tint = colors.onSurface,
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ThemeModePicker(
    selected: LauncherThemeMode,
    onSelect: (LauncherThemeMode) -> Unit,
) {
    var expanded by remember { mutableStateOf(false) }
    Box {
        SegmentedListItem(
            onClick = { expanded = true },
            shapes = ListItemDefaults.segmentedShapes(index = 0, count = 2),
            verticalAlignment = Alignment.CenterVertically,
            supportingContent = { Text(stringResource(selected.label)) },
            trailingContent = {
                Icon(painterResource(R.drawable.ic_expand_more), contentDescription = null)
            },
        ) {
            Text(stringResource(R.string.theme_mode))
        }
        DropdownMenu(
            expanded = expanded,
            onDismissRequest = { expanded = false },
            modifier = Modifier.widthIn(min = 208.dp),
            shape = MaterialTheme.shapes.large,
            containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
        ) {
            LauncherThemeMode.entries.forEachIndexed { index, option ->
                SelectableDropdownMenuItem(
                    selected = option == selected,
                    onClick = {
                        expanded = false
                        onSelect(option)
                    },
                    text = { Text(stringResource(option.label)) },
                    shapes = MenuDefaults.itemShape(index, LauncherThemeMode.entries.size),
                    modifier = Modifier.padding(horizontal = 4.dp),
                )
            }
        }
    }
}
