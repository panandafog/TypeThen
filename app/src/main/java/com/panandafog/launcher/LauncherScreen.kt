package com.panandafog.launcher

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.expandHorizontally
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkHorizontally
import androidx.compose.animation.slideInVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.isImeVisible
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.input.TextFieldLineLimits
import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.foundation.text.input.clearText
import androidx.compose.foundation.text.input.rememberTextFieldState
import androidx.compose.foundation.text.selection.TextSelectionColors
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.MaterialShapes
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.material3.toShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun LauncherScreen(
    apps: List<LauncherApp>?,
    onLaunchApp: (LauncherApp) -> Boolean,
    onAppAction: (LauncherApp, AppAction) -> Unit,
    isDefaultHomeRoot: Boolean,
    showDefaultHomeSuggestion: Boolean,
    onChooseDefaultHome: () -> Unit,
    appearance: LauncherAppearance,
    onAppearanceChange: (LauncherAppearance) -> Unit,
    onOpenSystemSettings: () -> Boolean,
) {
    var settingsOpen by rememberSaveable { mutableStateOf(false) }
    var appActionsKey by rememberSaveable { mutableStateOf<String?>(null) }
    val monochrome = appearance.palette.monochrome
    val search = rememberTextFieldState()
    val query = search.text.toString()
    val matches = remember(apps, query) { apps.orEmpty().matching(query) }
    val actionApp = appActionsKey?.let { key -> matches.firstOrNull { it.key == key } }
    val listState = rememberLazyListState()
    val focusManager = LocalFocusManager.current
    val keyboard = LocalSoftwareKeyboardController.current
    val searchInteractions = remember { MutableInteractionSource() }
    val focused by searchInteractions.collectIsFocusedAsState()
    val hasQuery = query.isNotBlank()
    val keyboardVisible = WindowInsets.isImeVisible
    val idle = query.isEmpty() && !keyboardVisible
    val colors = MaterialTheme.colorScheme
    val motion = MaterialTheme.motionScheme
    val background = if (monochrome) {
        SolidColor(colors.surface)
    } else {
        Brush.verticalGradient(listOf(colors.surface, colors.surfaceContainerHigh))
    }
    val resultOffset = with(LocalDensity.current) { 20.dp.roundToPx() }

    // Leaving the empty default Home task sends Android back to the same screen.
    BackHandler(enabled = isDefaultHomeRoot && !keyboardVisible && !settingsOpen && actionApp == null) {
        if (query.isNotEmpty()) search.clearText()
        focusManager.clearFocus()
    }

    LaunchedEffect(query) {
        listState.requestScrollToItem(0)
    }

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .background(background)
            .windowInsetsPadding(WindowInsets.safeDrawing),
    ) {
        if (!monochrome) {
            val artworkOpacity = animateFloatAsState(
                targetValue = if (idle) 1f else 0f,
                animationSpec = motion.fastEffectsSpec(),
                label = "Artwork opacity",
            )
            val artworkSize = minOf(maxWidth * 0.94f, maxHeight * 0.55f, 456.dp)
            LauncherArtwork(
                width = artworkSize,
                modifier = Modifier
                    .align(Alignment.Center)
                    .offset(y = -maxHeight * 0.08f)
                    .graphicsLayer { alpha = artworkOpacity.value },
            )
        }

        Column(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .widthIn(max = 560.dp)
                .fillMaxWidth()
                .padding(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 12.dp),
        ) {
            AnimatedVisibility(
                visible = hasQuery && apps != null,
                modifier = Modifier.weight(1f, fill = false),
                enter = fadeIn(motion.fastEffectsSpec()) + slideInVertically(motion.fastSpatialSpec()) {
                    resultOffset
                },
                exit = ExitTransition.None,
            ) {
                if (matches.isEmpty()) {
                    Text(
                        text = stringResource(R.string.no_matching_apps),
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 20.dp),
                        style = MaterialTheme.typography.bodyLarge,
                        color = colors.onSurfaceVariant,
                    )
                } else {
                    val resultSpacing = 12.dp
                    LazyColumn(
                        modifier = Modifier.fillMaxWidth(),
                        state = listState,
                        reverseLayout = true,
                        verticalArrangement = Arrangement.Bottom,
                        contentPadding = PaddingValues(vertical = resultSpacing),
                    ) {
                        itemsIndexed(matches, key = { _, app -> app.key }) { index, app ->
                            val spacingAbove = when {
                                index == matches.lastIndex -> 0.dp
                                index == 0 -> resultSpacing
                                else -> ListItemDefaults.SegmentedGap
                            }
                            LauncherAppRow(
                                app = app,
                                rank = index,
                                resultCount = matches.size,
                                monochrome = monochrome,
                                modifier = Modifier.padding(top = spacingAbove),
                                onOpen = {
                                    if (onLaunchApp(app)) {
                                        keyboard?.hide()
                                        focusManager.clearFocus()
                                        search.clearText()
                                    }
                                },
                                onShowActions = {
                                    keyboard?.hide()
                                    focusManager.clearFocus()
                                    appActionsKey = app.key
                                },
                            )
                        }
                    }
                }
            }

            if (showDefaultHomeSuggestion && idle) {
                TextButton(onClick = onChooseDefaultHome) {
                    Text(stringResource(R.string.choose_default_home))
                }
            }

            Row(verticalAlignment = Alignment.CenterVertically) {
                SearchField(
                    modifier = Modifier.weight(1f),
                    state = search,
                    interactions = searchInteractions,
                    focused = focused,
                    onSearch = {
                        keyboard?.hide()
                        focusManager.clearFocus()
                    },
                )
                AnimatedVisibility(
                    visible = idle,
                    enter = expandHorizontally(
                        animationSpec = motion.defaultSpatialSpec(),
                        expandFrom = Alignment.End,
                    ) + fadeIn(motion.defaultEffectsSpec()),
                    exit = shrinkHorizontally(
                        animationSpec = motion.defaultSpatialSpec(),
                        shrinkTowards = Alignment.End,
                    ) + fadeOut(motion.defaultEffectsSpec()),
                ) {
                    Box(Modifier.padding(start = 8.dp)) {
                        val buttonColors = IconButtonDefaults.filledTonalIconButtonColors()
                        FilledTonalIconButton(
                            onClick = {
                                focusManager.clearFocus()
                                settingsOpen = true
                            },
                            modifier = Modifier.size(56.dp),
                            enabled = idle,
                            shape = RoundedCornerShape(22.dp),
                            colors = buttonColors.copy(
                                disabledContainerColor = buttonColors.containerColor,
                                disabledContentColor = buttonColors.contentColor,
                            ),
                        ) {
                            Icon(
                                painterResource(R.drawable.ic_settings),
                                contentDescription = stringResource(R.string.launcher_settings),
                            )
                        }
                    }
                }
            }
        }
    }

    if (settingsOpen) {
        LauncherSettings(
            appearance = appearance,
            onAppearanceChange = onAppearanceChange,
            onOpenSystemSettings = { if (onOpenSystemSettings()) settingsOpen = false },
            onDismiss = { settingsOpen = false },
        )
    }
    if (actionApp != null) {
        LauncherAppActions(
            app = actionApp,
            monochrome = monochrome,
            onAction = { action ->
                appActionsKey = null
                onAppAction(actionApp, action)
            },
            onDismiss = { appActionsKey = null },
        )
    }
}

@Composable
private fun SearchField(
    state: TextFieldState,
    interactions: MutableInteractionSource,
    focused: Boolean,
    onSearch: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = MaterialTheme.colorScheme
    val motion = MaterialTheme.motionScheme
    val searchLabel = stringResource(R.string.search_apps)
    val corners by animateDpAsState(
        targetValue = if (focused || state.text.isNotBlank()) ResultCornerRadius else 40.dp,
        animationSpec = motion.fastSpatialSpec(),
        label = "Search corners",
    )
    val iconBackground by animateColorAsState(
        targetValue = if (focused) colors.onPrimary else colors.primary,
        animationSpec = motion.fastEffectsSpec(),
        label = "Search icon background",
    )
    val iconTint by animateColorAsState(
        targetValue = if (focused) colors.primary else colors.onPrimary,
        animationSpec = motion.fastEffectsSpec(),
        label = "Search icon color",
    )
    val searchStyle = MaterialTheme.typography.headlineSmall.copy(
        fontWeight = FontWeight.SemiBold,
        letterSpacing = (-0.4).sp,
    )

    TextField(
        state = state,
        modifier = modifier
            .heightIn(min = 72.dp)
            .semantics { contentDescription = searchLabel },
        interactionSource = interactions,
        textStyle = searchStyle,
        placeholder = {
            Text(
                stringResource(R.string.search_hint),
                style = searchStyle,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        },
        leadingIcon = {
            Box(
                modifier = Modifier
                    .padding(start = 10.dp, end = 6.dp)
                    .size(44.dp)
                    .background(iconBackground, CircleShape),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    painterResource(R.drawable.ic_search),
                    contentDescription = null,
                    modifier = Modifier.size(26.dp),
                    tint = iconTint,
                )
            }
        },
        trailingIcon = {
            if (state.text.isNotEmpty()) {
                IconButton(onClick = { state.clearText() }) {
                    Icon(
                        painterResource(R.drawable.ic_close),
                        contentDescription = stringResource(R.string.clear_search),
                    )
                }
            }
        },
        lineLimits = TextFieldLineLimits.SingleLine,
        shape = RoundedCornerShape(corners),
        colors = TextFieldDefaults.colors(
            focusedContainerColor = colors.primary,
            unfocusedContainerColor = colors.primaryContainer,
            focusedTextColor = colors.onPrimary,
            unfocusedTextColor = colors.onPrimaryContainer,
            focusedPlaceholderColor = colors.onPrimary.copy(alpha = 0.88f),
            unfocusedPlaceholderColor = colors.onPrimaryContainer,
            focusedTrailingIconColor = colors.onPrimary,
            unfocusedTrailingIconColor = colors.onPrimaryContainer,
            cursorColor = colors.onPrimary,
            selectionColors = TextSelectionColors(colors.onPrimary, colors.onPrimary.copy(alpha = 0.24f)),
            focusedIndicatorColor = Color.Transparent,
            unfocusedIndicatorColor = Color.Transparent,
        ),
        contentPadding = PaddingValues(start = 16.dp, end = 14.dp, top = 16.dp, bottom = 16.dp),
        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
        onKeyboardAction = { onSearch() },
    )
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun LauncherArtwork(width: Dp, modifier: Modifier = Modifier) {
    val colors = MaterialTheme.colorScheme
    Box(modifier.size(width = width, height = width * 0.77f)) {
        Spacer(
            Modifier
                .align(Alignment.Center)
                .offset(x = -width * 0.1f, y = width * 0.025f)
                .size(width * 0.70f)
                .rotate(-14f)
                .background(colors.primaryContainer, MaterialShapes.Cookie9Sided.toShape()),
        )
        Spacer(
            Modifier
                .align(Alignment.TopEnd)
                .offset(x = -width * 0.065f, y = width * 0.03f)
                .size(width * 0.29f)
                .rotate(14f)
                .background(colors.tertiaryContainer, MaterialShapes.Clover4Leaf.toShape()),
        )
        Spacer(
            Modifier
                .align(Alignment.BottomEnd)
                .offset(x = -width * 0.045f, y = -width * 0.05f)
                .size(width * 0.36f)
                .rotate(-28f)
                .background(colors.secondaryContainer, MaterialShapes.Pill.toShape()),
        )
    }
}
