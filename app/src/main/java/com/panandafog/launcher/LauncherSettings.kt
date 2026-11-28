package com.panandafog.launcher

import androidx.annotation.StringRes
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.Icon
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.ListItemShapes
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MenuDefaults
import androidx.compose.material3.SegmentedListItem
import androidx.compose.material3.SelectableDropdownMenuItem
import androidx.compose.material3.Switch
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
                AppearancePicker(
                    title = R.string.background,
                    selected = appearance.background,
                    options = LauncherBackground.entries,
                    label = LauncherBackground::label,
                    shapes = ListItemDefaults.segmentedShapes(index = 0, count = 2),
                    onSelect = { onAppearanceChange(appearance.copy(background = it)) },
                    preview = { BackgroundPreview(it, appearance) },
                )
                AppearancePicker(
                    title = R.string.theme_mode,
                    selected = appearance.mode,
                    options = LauncherThemeMode.entries,
                    label = LauncherThemeMode::label,
                    shapes = ListItemDefaults.segmentedShapes(index = 1, count = 2),
                    onSelect = { onAppearanceChange(appearance.copy(mode = it)) },
                )
            }
            Column {
                AnimatedSettingsSection(visible = appearance.background == LauncherBackground.Geometry) {
                    GeometrySettings(
                        motionEnabled = appearance.geometryMotion,
                        onMotionChange = { onAppearanceChange(appearance.copy(geometryMotion = it)) },
                    )
                }
                AnimatedSettingsSection(visible = appearance.background == LauncherBackground.Topography) {
                    AppearancePicker(
                        title = R.string.topography_effect,
                        selected = appearance.topographyEffect,
                        options = TopographyEffect.entries,
                        label = TopographyEffect::label,
                        shapes = ListItemDefaults.segmentedShapes(index = 0, count = 1),
                        onSelect = { onAppearanceChange(appearance.copy(topographyEffect = it)) },
                    )
                }
                AnimatedSettingsSection(visible = appearance.background == LauncherBackground.Clock) {
                    AppearancePicker(
                        title = R.string.clock_style,
                        selected = appearance.clockStyle,
                        options = ClockStyle.entries,
                        label = ClockStyle::label,
                        shapes = ListItemDefaults.segmentedShapes(index = 0, count = 1),
                        onSelect = { onAppearanceChange(appearance.copy(clockStyle = it)) },
                        preview = { BackgroundPreview(LauncherBackground.Clock, appearance.copy(clockStyle = it)) },
                    )
                }
                Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
                    SettingsSwitch(
                        title = R.string.idle_search_info,
                        description = R.string.idle_search_info_description,
                        checked = appearance.showIdleSearchInfo,
                        onCheckedChange = { onAppearanceChange(appearance.copy(showIdleSearchInfo = it)) },
                    )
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
    }
}

@Composable
private fun AnimatedSettingsSection(visible: Boolean, content: @Composable () -> Unit) {
    val motion = MaterialTheme.motionScheme
    AnimatedVisibility(
        visible = visible,
        enter = expandVertically(motion.defaultSpatialSpec(), expandFrom = Alignment.Top) +
            fadeIn(motion.defaultEffectsSpec()),
        exit = shrinkVertically(motion.defaultSpatialSpec(), shrinkTowards = Alignment.Top) +
            fadeOut(motion.defaultEffectsSpec()),
    ) {
        Box(Modifier.padding(bottom = 16.dp)) {
            content()
        }
    }
}

@Composable
private fun GeometrySettings(motionEnabled: Boolean, onMotionChange: (Boolean) -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(
            stringResource(R.string.background_geometry),
            modifier = Modifier.semantics { heading() },
            style = MaterialTheme.typography.titleMedium,
        )
        SettingsSwitch(
            title = R.string.geometry_motion,
            description = R.string.geometry_motion_description,
            checked = motionEnabled,
            onCheckedChange = onMotionChange,
        )
    }
}

@Composable
private fun SettingsSwitch(
    @StringRes title: Int,
    @StringRes description: Int,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
) {
    SegmentedListItem(
        shapes = ListItemDefaults.segmentedShapes(index = 0, count = 1),
        modifier = Modifier.toggleable(value = checked, role = Role.Switch, onValueChange = onCheckedChange),
        verticalAlignment = Alignment.CenterVertically,
        supportingContent = { Text(stringResource(description)) },
        trailingContent = { Switch(checked = checked, onCheckedChange = null) },
    ) {
        Text(stringResource(title))
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun PalettePicker(
    selected: LauncherPalette,
    onSelect: (LauncherPalette) -> Unit,
) {
    val colors = MaterialTheme.colorScheme
    val dark = LocalLauncherDarkTheme.current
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
private fun BackgroundPreview(background: LauncherBackground, appearance: LauncherAppearance) {
    val colors = MaterialTheme.colorScheme
    val shape = MaterialTheme.shapes.small
    Box(
        modifier = Modifier
            .size(width = 40.dp, height = 30.dp)
            .clip(shape)
            .background(background.brush(colors, appearance.palette.monochrome))
            .border(1.dp, colors.outlineVariant, shape),
        contentAlignment = Alignment.Center,
    ) {
        background.Artwork(appearance, preview = true)
    }
}

@Composable
private fun <T> AppearancePicker(
    @StringRes title: Int,
    selected: T,
    options: List<T>,
    label: (T) -> Int,
    shapes: ListItemShapes,
    onSelect: (T) -> Unit,
    preview: (@Composable (T) -> Unit)? = null,
) {
    var expanded by remember { mutableStateOf(false) }
    Box {
        SegmentedListItem(
            onClick = { expanded = true },
            shapes = shapes,
            verticalAlignment = Alignment.CenterVertically,
            leadingContent = if (preview != null) {
                { preview(selected) }
            } else null,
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
            modifier = Modifier.widthIn(min = 208.dp).heightIn(max = 280.dp),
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
                    leadingIcon = if (preview != null) {
                        { preview(option) }
                    } else null,
                    modifier = Modifier.padding(horizontal = 4.dp),
                )
            }
        }
    }
}
