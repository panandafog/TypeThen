package com.panandafog.launcher

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.expandHorizontally
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkHorizontally
import androidx.compose.animation.slideInVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.isImeVisible
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBars
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.input.TextFieldLineLimits
import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.foundation.text.input.clearText
import androidx.compose.foundation.text.input.rememberTextFieldState
import androidx.compose.foundation.text.selection.TextSelectionColors
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.util.lerp
import kotlinx.coroutines.flow.Flow

private val SearchButtonWidth = 68.dp

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun LauncherScreen(
    apps: List<LauncherApp>?,
    homeRequests: Flow<Unit>,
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
    var wasKeyboardVisible by remember { mutableStateOf(keyboardVisible) }
    val idle = query.isEmpty() && !focused && !keyboardVisible
    val colors = MaterialTheme.colorScheme
    val motion = MaterialTheme.motionScheme
    val background = appearance.background
    val resultOffset = with(LocalDensity.current) { 20.dp.roundToPx() }

    // Leaving the empty default Home task sends Android back to the same screen.
    BackHandler(enabled = isDefaultHomeRoot && !keyboardVisible && !settingsOpen && actionApp == null) {
        if (query.isNotEmpty()) search.clearText()
        focusManager.clearFocus()
    }

    LaunchedEffect(homeRequests, search, focusManager, keyboard) {
        homeRequests.collect {
            settingsOpen = false
            appActionsKey = null
            if (search.text.isNotEmpty()) search.clearText()
            if (focused) {
                keyboard?.hide()
                focusManager.clearFocus()
            }
        }
    }
    LaunchedEffect(query) {
        listState.requestScrollToItem(0)
    }
    LaunchedEffect(keyboardVisible) {
        if (wasKeyboardVisible && !keyboardVisible && search.text.isEmpty()) {
            focusManager.clearFocus()
        }
        wasKeyboardVisible = keyboardVisible
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(background.brush(colors, monochrome)),
    ) {
        if (background != LauncherBackground.None) {
            val artworkOpacity = animateFloatAsState(
                targetValue = if (idle) 1f else 0f,
                animationSpec = motion.fastEffectsSpec(),
                label = "Artwork opacity",
            )
            BoxWithConstraints(
                modifier = Modifier
                    .matchParentSize()
                    .graphicsLayer { alpha = artworkOpacity.value }
                    .windowInsetsPadding(WindowInsets.systemBars.union(WindowInsets.displayCutout)),
            ) {
                val artworkWidthFraction = if (appearance.geometryMotion) 0.86f else 0.94f
                val artworkSize = minOf(maxWidth * artworkWidthFraction, maxHeight * 0.55f, 456.dp)
                background.Artwork(
                    width = artworkSize,
                    motionEnabled = appearance.geometryMotion,
                    motionActive = idle && !settingsOpen,
                    modifier = Modifier
                        .align(Alignment.Center)
                        .offset(y = -maxHeight * 0.08f),
                )
            }
        }

        Column(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .windowInsetsPadding(WindowInsets.safeDrawing)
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
                    placeholder = {
                        if (appearance.showIdleSearchInfo && idle && !settingsOpen) {
                            IdleSearchInfo(apps)
                        }
                    },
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
    placeholder: @Composable () -> Unit,
    onSearch: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = MaterialTheme.colorScheme
    val motion = MaterialTheme.motionScheme
    val searchLabel = stringResource(R.string.search_apps)
    val hintColor = if (isSystemInDarkTheme()) Color.Black else Color.White
    val mergeProgress = animateFloatAsState(
        targetValue = if (focused || state.text.isNotEmpty()) 1f else 0f,
        animationSpec = motion.fastSpatialSpec(),
        label = "Search field merge",
    )
    val searchStyle = MaterialTheme.typography.headlineSmall.copy(
        fontWeight = FontWeight.SemiBold,
        letterSpacing = (-0.4).sp,
    )

    TextField(
        state = state,
        modifier = modifier
            .heightIn(min = 72.dp)
            .searchFieldBackground(mergeProgress, colors.primary, colors.primaryContainer)
            .semantics { contentDescription = searchLabel },
        interactionSource = interactions,
        textStyle = searchStyle,
        placeholder = placeholder,
        leadingIcon = {
            Box(Modifier.size(width = SearchButtonWidth, height = 48.dp), contentAlignment = Alignment.Center) {
                Icon(
                    painterResource(R.drawable.ic_search),
                    contentDescription = null,
                    modifier = Modifier.size(29.dp).graphicsLayer {
                        val iconScale = 1f - 0.17f * mergeProgress.value
                        scaleX = iconScale
                        scaleY = iconScale
                    },
                    tint = colors.onPrimary,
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
        colors = TextFieldDefaults.colors(
            focusedContainerColor = Color.Transparent,
            unfocusedContainerColor = Color.Transparent,
            focusedTextColor = colors.onPrimary,
            unfocusedTextColor = colors.onPrimary,
            unfocusedPlaceholderColor = hintColor,
            focusedTrailingIconColor = colors.onPrimary,
            unfocusedTrailingIconColor = colors.onPrimary,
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

private fun Modifier.searchFieldBackground(
    mergeProgress: State<Float>,
    accent: Color,
    container: Color,
): Modifier = drawWithCache {
    val path = Path()
    val buttonWidth = SearchButtonWidth.toPx().coerceAtMost(size.width)
    val buttonCorner = 27.dp.toPx()
    val fieldCorner = ResultCornerRadius.toPx()
    val capsuleCorner = size.height / 2f
    val rtl = layoutDirection == LayoutDirection.Rtl

    onDrawBehind {
        val progress = mergeProgress.value.coerceIn(0f, 1f)
        // The shapes overlap slightly when joined so the shared edge has no visible seam.
        val gap = lerp(6.dp.toPx(), -2.dp.toPx(), progress)
        val capsuleStart = (buttonWidth + gap).coerceIn(0f, size.width)
        scale(scaleX = if (rtl) -1f else 1f, scaleY = 1f) {
            drawSearchSegment(
                path = path,
                left = capsuleStart,
                right = size.width,
                leftRadius = lerp(capsuleCorner, 0f, progress),
                rightRadius = lerp(capsuleCorner, fieldCorner, progress),
                color = lerp(container, accent, progress),
            )
            drawSearchSegment(
                path = path,
                left = 0f,
                right = buttonWidth,
                leftRadius = lerp(buttonCorner, fieldCorner, progress),
                rightRadius = lerp(buttonCorner, 0f, progress),
                color = accent,
            )
        }
    }
}

private fun DrawScope.drawSearchSegment(
    path: Path,
    left: Float,
    right: Float,
    leftRadius: Float,
    rightRadius: Float,
    color: Color,
) {
    if (right <= left) return
    val maxRadius = minOf(right - left, size.height) / 2f
    val start = CornerRadius(leftRadius.coerceAtMost(maxRadius))
    val end = CornerRadius(rightRadius.coerceAtMost(maxRadius))
    path.rewind()
    path.addRoundRect(
        RoundRect(
            left = left,
            top = 0f,
            right = right,
            bottom = size.height,
            topLeftCornerRadius = start,
            bottomLeftCornerRadius = start,
            topRightCornerRadius = end,
            bottomRightCornerRadius = end,
        ),
    )
    drawPath(path, color)
}
