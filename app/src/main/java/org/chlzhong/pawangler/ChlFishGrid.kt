package org.chlzhong.pawangler

import androidx.annotation.DrawableRes
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyGridState
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.AssistChip
import androidx.compose.material3.AssistChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.InputChip
import androidx.compose.material3.InputChipDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

@Composable
private fun SectionTitle.label(): String = when (this) {
    is SectionTitle.Letter -> text
    is SectionTitle.Fight -> stringResource(R.string.section_fight, level)
    is SectionTitle.GameTab -> when (number) {
        GAME_TAB_FISH -> stringResource(R.string.section_tab_fish)
        GAME_TAB_OTHER -> stringResource(R.string.section_tab_other)
        else -> stringResource(R.string.section_tab, number)
    }
    SectionTitle.Other -> stringResource(R.string.section_other)
}

/** The fish grid: section headings, cards, the active-filter chips on top and the side letter index. */
@Composable
internal fun FishGrid(
    sections: List<Section>,
    empty: Boolean,
    masks: Map<String, Int>,
    starred: Set<String>,
    filters: Filters,
    cardMinDp: Int,
    sortMode: SortMode,
    fightDescending: Boolean,
    showDots: Boolean,
    grayscale: Boolean,
    alphabetIndex: Boolean,
    haptics: Boolean,
    timeLocked: Boolean,
    seasonLocked: Boolean,
    padding: PaddingValues,
    actions: FilterActions,
    onEditFilters: (SheetAnchor) -> Unit,
    onOpen: (Fish) -> Unit,
) {
    val keys = remember(sections) { sections.map { it.key } }
    val leading = if (filters.isActive) 1 else 0 // the "active filters" row that may appear on top
    // Grid position of every section header, for the side index to jump to.
    val headerIndex = remember(sections, leading) {
        var idx = leading
        val map = HashMap<String, Int>()
        sections.forEach { sec ->
            map[sec.key] = idx
            idx += 1 + sec.fish.size
        }
        map
    }
    val gridState = rememberLazyGridState()
    LaunchedEffect(filters, sortMode, fightDescending) { gridState.scrollToItem(0) }
    // "In-game order" is fixed at 3 per row; other sort modes adapt the column count to the card size.
    val columns = if (sortMode == SortMode.GAME) GridCells.Fixed(3) else GridCells.Adaptive(minSize = cardMinDp.dp)

    Box(Modifier.fillMaxSize().padding(top = padding.calculateTopPadding())) {
        LazyVerticalGrid(
            state = gridState,
            columns = columns,
            // Symmetric margins: the side index only appears while scrolling and floats over the right edge.
            contentPadding = PaddingValues(
                start = 16.dp, end = 16.dp, top = 8.dp,
                bottom = padding.calculateBottomPadding() + 16.dp,
            ),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            if (filters.isActive) {
                item(key = "filters", span = { GridItemSpan(maxLineSpan) }, contentType = "chips") {
                    ActiveFilterChips(filters, actions, timeLocked, seasonLocked, onEditFilters)
                }
            }
            sections.forEach { sec ->
                item(key = "header_${sec.key}", span = { GridItemSpan(maxLineSpan) }, contentType = "header") {
                    Text(
                        sec.title.label(),
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.padding(start = 4.dp, top = 8.dp).semantics { heading() },
                    )
                }
                // contentType lets Compose reuse card compositions across the whole grid instead of mixing them with headers.
                items(sec.fish, key = { it.id }, contentType = { "card" }) { f ->
                    FishCard(f, masks[f.id] ?: 0, f.id in starred, showDots, grayscale) { onOpen(f) }
                }
            }
            if (empty) {
                item(key = "empty", span = { GridItemSpan(maxLineSpan) }, contentType = "empty") {
                    EmptyState(filters, actions.clear)
                }
            }
        }
        if (alphabetIndex) {
            AlphabetIndex(keys = keys, headerIndex = headerIndex, gridState = gridState, haptics = haptics)
        }
    }
}

/** The search field in the top bar (replaces the title after tapping the magnifier): a slim input row, results update as you type. */
@Composable
internal fun SearchTopField(query: String, onQuery: (String) -> Unit, focusRequester: FocusRequester) {
    val cs = MaterialTheme.colorScheme
    val focusManager = LocalFocusManager.current
    Row(
        Modifier
            .fillMaxWidth()
            .heightIn(min = 48.dp)
            .clip(CircleShape)
            .background(cs.surfaceContainerHigh)
            .padding(start = 16.dp, end = if (query.isEmpty()) 16.dp else 0.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        BasicTextField(
            value = query,
            onValueChange = onQuery,
            modifier = Modifier.weight(1f).focusRequester(focusRequester),
            singleLine = true,
            textStyle = MaterialTheme.typography.bodyLarge.copy(color = cs.onSurface),
            cursorBrush = SolidColor(cs.primary),
            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
            keyboardActions = KeyboardActions(onSearch = { focusManager.clearFocus() }),
            decorationBox = { inner ->
                Box(Modifier.heightIn(min = 40.dp), contentAlignment = Alignment.CenterStart) {
                    if (query.isEmpty()) {
                        Text(stringResource(R.string.search_hint), style = MaterialTheme.typography.bodyLarge, color = cs.onSurfaceVariant)
                    }
                    inner()
                }
            },
        )
        if (query.isNotEmpty()) {
            IconButton(onClick = { onQuery("") }) {
                Icon(Icons.Filled.Close, contentDescription = stringResource(R.string.cd_clear_query))
            }
        }
    }
}

/** Active conditions: one removable chip each (tap to drop it); the leading "Filter" chip opens the filter panel (the same one as the top bar's filter button) to add more. */
@Composable
private fun ActiveFilterChips(filters: Filters, actions: FilterActions, timeLocked: Boolean, seasonLocked: Boolean, onEdit: (SheetAnchor) -> Unit) {
    val labels = rememberLabels()
    val cs = MaterialTheme.colorScheme
    var editChipAnchor by remember { mutableStateOf(SheetAnchor.Unspecified) }
    class ChipSpec(val label: String, @DrawableRes val icon: Int?, val locked: Boolean, val remove: () -> Unit)
    // Order of the groups, left to right: gear, rod, location, weather, time, season, status.
    val chips = buildList<ChipSpec> {
        GEAR_ORDER.filter { it in filters.gears }.forEach { k -> add(ChipSpec(labels.gear(k), conditionIcon(CAT_GEAR, k), false) { actions.toggleGear(k) }) }
        ROD_FILTER_ORDER.filter { it in filters.rods }.forEach { k -> add(ChipSpec(labels.rod(k), null, false) { actions.toggleRod(k) }) }
        LOC_ORDER.filter { it in filters.locations }.forEach { k -> add(ChipSpec(labels.location(k), conditionIcon(CAT_LOCATION, k), false) { actions.toggleLocation(k) }) }
        WEATHER_ORDER.filter { it in filters.weathers }.forEach { k -> add(ChipSpec(labels.weather(k), conditionIcon(CAT_WEATHER, k), false) { actions.toggleWeather(k) }) }
        // With the live filter on, the time chip follows the game clock and the season chips the seasons chosen in Settings;
        // neither can be removed by hand.
        TIME_ORDER.filter { it in filters.times }.forEach { k -> add(ChipSpec(labels.time(k), conditionIcon(CAT_TIME, k), timeLocked) { actions.toggleTime(k) }) }
        SEASON_ORDER.filter { it in filters.seasons }.forEach { k -> add(ChipSpec(labels.season(k), conditionIcon(CAT_SEASON, k), seasonLocked) { actions.toggleSeason(k) }) }
        if (filters.status != STATUS_ALL) add(ChipSpec(labels.status(filters.status), null, false) { actions.setStatus(STATUS_ALL) })
    }
    Row(
        Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        AssistChip(
            // The filter panel grows out of this chip and folds back into it.
            modifier = Modifier.onGloballyPositioned { editChipAnchor = SheetAnchor.chip(it.boundsInRoot()) },
            onClick = { onEdit(editChipAnchor) },
            label = { Text(stringResource(R.string.cd_filter)) },
            leadingIcon = { Icon(FilterListIcon, contentDescription = null, modifier = Modifier.size(AssistChipDefaults.IconSize)) },
        )
        chips.forEach { chip ->
            InputChip(
                selected = true,
                onClick = if (chip.locked) ({}) else chip.remove,
                label = { Text(chip.label) },
                colors = if (chip.locked) {
                    InputChipDefaults.inputChipColors(
                        selectedContainerColor = cs.tertiaryContainer,
                        selectedLabelColor = cs.onTertiaryContainer,
                        selectedLeadingIconColor = cs.onTertiaryContainer,
                        selectedTrailingIconColor = cs.onTertiaryContainer,
                    )
                } else {
                    InputChipDefaults.inputChipColors()
                },
                leadingIcon = chip.icon?.let { res ->
                    { Icon(painterResource(res), contentDescription = null, modifier = Modifier.size(InputChipDefaults.IconSize)) }
                },
                trailingIcon = {
                    if (chip.locked) {
                        Icon(Icons.Filled.Lock, contentDescription = null, modifier = Modifier.size(InputChipDefaults.IconSize))
                    } else {
                        Icon(Icons.Filled.Close, contentDescription = stringResource(R.string.cd_remove, chip.label), modifier = Modifier.size(InputChipDefaults.IconSize))
                    }
                },
            )
        }
        TextButton(onClick = actions.clear) { Text(stringResource(R.string.action_clear)) }
    }
}

/**
 * Side letter index (like a contacts app): completely hidden and taking no layout space by default;
 * it fades in as soon as the list scrolls and fades out about 1.2s after it stops. While visible you can press and
 * slide along the strip to jump quickly, with a bubble showing the current letter and a light haptic tick.
 * While hidden it intercepts no touches. Accessibility: the section headings are marked as headings, so TalkBack can
 * navigate by heading, and the strip itself is hidden from screen readers.
 */
@Composable
private fun AlphabetIndex(
    keys: List<String>,
    headerIndex: Map<String, Int>,
    gridState: LazyGridState,
    haptics: Boolean,
) {
    if (keys.size < 2) return
    val cs = MaterialTheme.colorScheme
    val scope = rememberCoroutineScope()
    val haptic = LocalHapticFeedback.current

    val scrolling = gridState.isScrollInProgress
    var dragging by remember { mutableStateOf(false) }
    var show by remember { mutableStateOf(false) }
    var selected by remember { mutableStateOf<String?>(null) }
    val scrollable = gridState.canScrollForward || gridState.canScrollBackward

    LaunchedEffect(scrolling, dragging) {
        if (scrolling || dragging) {
            show = true
        } else {
            delay(1200)
            show = false
        }
    }
    val currentLetter by remember(keys, headerIndex) {
        derivedStateOf {
            val first = gridState.firstVisibleItemIndex
            keys.lastOrNull { (headerIndex[it] ?: 0) <= first } ?: keys.first()
        }
    }
    val visible = show && scrollable
    val indexAlpha by animateFloatAsState(
        targetValue = if (visible) 1f else 0f,
        animationSpec = tween(durationMillis = 180),
        label = "indexAlpha",
    )

    BoxWithConstraints(Modifier.fillMaxSize()) {
        val stripH = maxHeight * 0.7f
        val stripTop = (maxHeight - stripH) / 2

        val gesture = if (visible) {
            Modifier.pointerInput(keys) {
                val pick: (Float) -> Unit = { y ->
                    val idx = ((y / size.height) * keys.size).toInt().coerceIn(0, keys.size - 1)
                    val l = keys[idx]
                    if (l != selected) {
                        selected = l
                        if (haptics) haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        headerIndex[l]?.let { target -> scope.launch { gridState.scrollToItem(target) } }
                    }
                }
                awaitEachGesture {
                    val down = awaitFirstDown(requireUnconsumed = false)
                    dragging = true
                    pick(down.position.y)
                    var pressed = true
                    while (pressed) {
                        val event = awaitPointerEvent()
                        val change = event.changes.first()
                        pressed = change.pressed
                        if (pressed) {
                            pick(change.position.y)
                            change.consume()
                        }
                    }
                    dragging = false
                    selected = null
                }
            }
        } else {
            Modifier
        }

        Column(
            Modifier
                .align(Alignment.CenterEnd)
                .width(32.dp)
                .height(stripH)
                .graphicsLayer { this.alpha = indexAlpha }
                .clip(RoundedCornerShape(14.dp))
                .background(if (dragging) cs.surfaceContainerHigh else Color.Transparent)
                .then(gesture)
                .clearAndSetSemantics { },
            verticalArrangement = Arrangement.SpaceEvenly,
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            val highlight = selected ?: currentLetter
            keys.forEach { l ->
                Text(
                    l,
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = if (l == highlight) FontWeight.Bold else FontWeight.Medium,
                    color = if (l == highlight) cs.primary else cs.onSurfaceVariant,
                )
            }
        }

        val sel = selected
        if (dragging && sel != null) {
            val idx = keys.indexOf(sel).coerceAtLeast(0)
            val cy = stripTop + stripH * ((idx + 0.5f) / keys.size)
            Box(
                Modifier
                    .align(Alignment.TopEnd)
                    .offset(x = (-48).dp, y = cy - 28.dp)
                    .size(56.dp)
                    .clip(CircleShape)
                    .background(cs.primaryContainer),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    sel,
                    style = MaterialTheme.typography.headlineSmall,
                    color = cs.onPrimaryContainer,
                )
            }
        }
    }
}

@Composable
private fun EmptyState(filters: Filters, onClear: () -> Unit) {
    Column(
        Modifier.fillMaxWidth().padding(32.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Icon(
            Icons.Filled.Search,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.size(48.dp),
        )
        Spacer(Modifier.height(12.dp))
        Text(
            when {
                filters.query.isNotBlank() -> stringResource(R.string.empty_search, filters.query.trim())
                filters.activeCount > 0 -> stringResource(R.string.empty_filters)
                filters.status == STATUS_COMPLETE -> stringResource(R.string.empty_none_complete)
                filters.status == STATUS_INCOMPLETE -> stringResource(R.string.empty_all_complete)
                filters.status == STATUS_FOLLOWED -> stringResource(R.string.empty_none_starred)
                else -> stringResource(R.string.empty_filters)
            },
            style = MaterialTheme.typography.titleMedium,
            textAlign = TextAlign.Center,
        )
        if (filters.isActive) {
            Spacer(Modifier.height(4.dp))
            Text(
                stringResource(R.string.empty_relax),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
            )
            TextButton(onClick = onClear) { Text(stringResource(R.string.empty_clear)) }
        }
    }
}
