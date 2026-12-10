package org.chlzhong.pawangler

import androidx.annotation.DrawableRes
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material3.Badge
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MultiChoiceSegmentedButtonRow
import androidx.compose.material3.RadioButton
import androidx.compose.material3.ScrollableTabRow
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Switch
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.key
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp

/** What the filter UI can change; built once from the ViewModel. */
internal class FilterActions(
    val setStatus: (Int) -> Unit,
    val toggleSeason: (String) -> Unit,
    val toggleTime: (String) -> Unit,
    val toggleWeather: (String) -> Unit,
    val toggleLocation: (String) -> Unit,
    val toggleRod: (String) -> Unit,
    val toggleGear: (String) -> Unit,
    val clear: () -> Unit,
)

// ---------------------------------------------------------------------------------------------
// The filter panel (top bar's filter button, or the "Filter" chip above the grid; shown in a TopSheet).
//
// Filtering is the most frequent action in the app, so the panel is built for repeat use:
//   * one level only: no menu-then-panel navigation. Status (the filter people change most) is a segmented button that is
//     always on top; the other categories are tabs, one tap away, each tab showing how many conditions it holds;
//   * every tap applies at once and the grid behind the scrim updates live; nothing to confirm, nothing to lose;
//   * the panel reopens on the tab that was used last;
//   * the two actions sit on the sheet's bottom edge, the part closest to the thumb: "Clear all" and "Show N", which closes
//     the panel and tells in advance how many fish are left (0 is visible before closing on an empty list);
//   * drag the bottom handle up, tap the scrim or go back to close it; scrolling the options never dismisses it;
//   * single conditions are removed without opening the panel, from the chips above the grid.
// ---------------------------------------------------------------------------------------------

private const val FACET_STATUS = "status"
private const val FACET_GEAR = "gear"
private const val FACET_LOCATION = "loc"
private const val FACET_CONDITION = "cond"
private const val FACET_SORT = "sort"

/** The tabs, left to right. Sorting comes last: it is a way of looking at the list, not a condition, so it has no count. */
private val TABS = listOf(
    FACET_CONDITION to R.string.facet_conditions,
    FACET_LOCATION to R.string.facet_location,
    FACET_GEAR to R.string.facet_gear,
    FACET_SORT to R.string.facet_sort,
)

/** Number of tabs; the screen keeps the last used tab index in 0 until this. */
internal val FILTER_TAB_COUNT: Int get() = TABS.size

/** Side margin of the panel's content. */
private val PANEL_MARGIN = 20.dp

private fun Filters.facetCount(facet: String): Int = when (facet) {
    FACET_STATUS -> if (status != STATUS_ALL) 1 else 0
    FACET_GEAR -> rods.size + gears.size
    FACET_LOCATION -> locations.size
    FACET_CONDITION -> seasons.size + times.size + weathers.size
    else -> 0 // sorting never counts as a condition
}

/** Number of conditions over all categories (the badge on the top bar's filter button). */
internal fun Filters.totalCount(): Int =
    listOf(FACET_STATUS, FACET_CONDITION, FACET_LOCATION, FACET_GEAR).sumOf { facetCount(it) }

@Composable
private fun SectionLabel(title: String) {
    Text(
        title,
        style = MaterialTheme.typography.titleSmall,
        color = MaterialTheme.colorScheme.primary,
        modifier = Modifier.padding(top = 14.dp, bottom = 8.dp),
    )
}

/**
 * A grid of equal-width option tiles, [columns] per row. Tiles in one row share the same height (IntrinsicSize.Min), the
 * last row is padded with empty cells so tiles never stretch, and the grid never wraps raggedly like a chip flow does.
 */
@Composable
private fun TileGrid(columns: Int, options: List<String>, tile: @Composable (String, Modifier) -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        options.chunked(columns).forEach { rowItems ->
            Row(Modifier.fillMaxWidth().height(IntrinsicSize.Min), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                rowItems.forEach { o -> tile(o, Modifier.weight(1f).fillMaxHeight()) }
                repeat(columns - rowItems.size) { Spacer(Modifier.weight(1f)) }
            }
        }
    }
}

/**
 * One filter category as icon tiles: icon above text, filled container plus outline plus a check badge when selected
 * (the check keeps the state readable without relying on color).
 */
@Composable
private fun FilterSection(
    title: String?,
    category: String,
    options: List<String>,
    columns: Int,
    label: (String) -> String,
    isSelected: (String) -> Boolean,
    onToggle: (String) -> Unit,
    enabled: Boolean = true,
    banner: (@Composable () -> Unit)? = null,
) {
    Column {
        title?.let { SectionLabel(it) }
        if (banner != null) {
            banner()
            Spacer(Modifier.height(8.dp))
        }
        TileGrid(columns, options) { o, modifier ->
            OptionTile(label(o), conditionIcon(category, o), isSelected(o), modifier, enabled) { onToggle(o) }
        }
    }
}

/** Shown above the Time / Season tiles while the live filter locks them: which phase it is and when it changes, or which seasons are set. */
@Composable
private fun LiveBanner(text: String, @DrawableRes icon: Int?) {
    val cs = MaterialTheme.colorScheme
    Row(
        Modifier
            .fillMaxWidth()
            .clip(MaterialTheme.shapes.medium)
            .background(cs.tertiaryContainer)
            .padding(horizontal = 12.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        icon?.let {
            ConditionIcon(it, size = 22.dp, tint = cs.onTertiaryContainer)
            Spacer(Modifier.width(10.dp))
        }
        Text(
            text,
            style = MaterialTheme.typography.bodySmall,
            color = cs.onTertiaryContainer,
            modifier = Modifier.weight(1f),
        )
        Icon(Icons.Filled.Lock, contentDescription = null, tint = cs.onTertiaryContainer, modifier = Modifier.size(16.dp))
    }
}

@Composable
private fun OptionTile(
    label: String,
    @DrawableRes icon: Int?,
    selected: Boolean,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    onToggle: () -> Unit,
) {
    val cs = MaterialTheme.colorScheme
    val shape = MaterialTheme.shapes.large
    Box(
        modifier
            .clip(shape)
            .background(if (selected) cs.primaryContainer else cs.surfaceContainerHigh)
            .then(if (selected) Modifier.border(2.dp, cs.primary, shape) else Modifier)
            .toggleable(value = selected, enabled = enabled, role = Role.Checkbox, onValueChange = { onToggle() }),
        contentAlignment = Alignment.Center,
    ) {
        // A locked tile that is not the live phase is dimmed; the live phase keeps its full selected look.
        Column(
            Modifier.fillMaxWidth().alpha(if (enabled || selected) 1f else DISABLED_ALPHA).padding(horizontal = 4.dp, vertical = 10.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            if (icon != null) {
                ConditionIcon(icon, size = 28.dp, tint = if (selected) cs.onPrimaryContainer else cs.primary)
                Spacer(Modifier.height(6.dp))
            }
            Text(
                label,
                style = MaterialTheme.typography.labelMedium,
                color = if (selected) cs.onPrimaryContainer else cs.onSurface,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                textAlign = TextAlign.Center,
            )
        }
        if (selected) {
            Box(
                Modifier.align(Alignment.TopEnd).padding(5.dp).size(16.dp).clip(CircleShape).background(cs.primary),
                contentAlignment = Alignment.Center,
            ) { Icon(Icons.Filled.Check, contentDescription = null, tint = cs.onPrimary, modifier = Modifier.size(11.dp)) }
        }
    }
}

/**
 * The filter panel's content, for a [TopSheet]. [tab] is the selected category tab; [live] is the current game phase while the
 * live filter locks the Time condition (null otherwise) and [seasonLocked] whether it also locks Season.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun ColumnScope.FilterPanel(
    filters: Filters,
    matchCount: Int,
    tab: Int,
    onTab: (Int) -> Unit,
    sortMode: SortMode,
    fightDescending: Boolean,
    onSortMode: (SortMode) -> Unit,
    onFightDescending: (Boolean) -> Unit,
    actions: FilterActions,
    live: LivePhase?,
    seasonLocked: Boolean,
    onDone: () -> Unit,
) {
    val cs = MaterialTheme.colorScheme
    val labels = rememberLabels()
    val selected = tab.coerceIn(0, TABS.size - 1)

    // "Clear all" goes back to the defaults (see CollectionViewModel.clearFilters): with the live filter on, that keeps the
    // locked Time / Season and the "Incomplete" status, so those do not make the button active on their own.
    val defaultStatus = if (live != null) STATUS_INCOMPLETE else STATUS_ALL
    val clearable = (if (seasonLocked) 0 else filters.seasons.size) + (if (live != null) 0 else filters.times.size) +
        filters.weathers.size + filters.locations.size + filters.rods.size + filters.gears.size +
        (if (filters.status != defaultStatus) 1 else 0)

    Text(
        stringResource(R.string.cd_filter),
        style = MaterialTheme.typography.titleLarge,
        modifier = Modifier.padding(start = PANEL_MARGIN, end = PANEL_MARGIN, top = 16.dp, bottom = 12.dp),
    )

    // Status: the most used filter, always in view.
    SingleChoiceSegmentedButtonRow(Modifier.fillMaxWidth().padding(horizontal = PANEL_MARGIN)) {
        (STATUS_ALL..STATUS_FOLLOWED).forEach { i ->
            SegmentedButton(
                selected = filters.status == i,
                onClick = { actions.setStatus(i) },
                shape = SegmentedButtonDefaults.itemShape(i, STATUS_FOLLOWED + 1),
                icon = {},
            ) { Text(labels.status(i), maxLines = 1, overflow = TextOverflow.Ellipsis) }
        }
    }
    Spacer(Modifier.height(8.dp))

    // Category tabs (Material 3 secondary tabs). Fixed tabs share the width; with a large system font they scroll instead,
    // so no label is ever cut.
    val tabs: @Composable () -> Unit = {
        TABS.forEachIndexed { i, (facet, labelRes) ->
            Tab(
                selected = i == selected,
                onClick = { onTab(i) },
                selectedContentColor = cs.primary,
                unselectedContentColor = cs.onSurfaceVariant,
                text = { TabLabel(stringResource(labelRes), filters.facetCount(facet)) },
            )
        }
    }
    if (LocalDensity.current.fontScale <= 1.3f) {
        TabRow(selectedTabIndex = selected, containerColor = Color.Transparent, contentColor = cs.primary, tabs = tabs)
    } else {
        ScrollableTabRow(
            selectedTabIndex = selected,
            containerColor = Color.Transparent,
            contentColor = cs.primary,
            edgePadding = PANEL_MARGIN,
            tabs = tabs,
        )
    }

    // The selected tab's options. Each tab keeps its own scroll position (key), so switching never lands mid-list.
    key(selected) {
        Column(
            Modifier
                .weight(1f, fill = false)
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = PANEL_MARGIN),
        ) {
            when (TABS[selected].first) {
                FACET_SORT -> SortOptions(sortMode, fightDescending, onSortMode, onFightDescending)
                FACET_GEAR -> GearOptions(filters, actions)
                FACET_LOCATION -> {
                    Spacer(Modifier.height(16.dp))
                    FilterSection(null, CAT_LOCATION, LOC_ORDER, 4, labels::location, { it in filters.locations }, actions.toggleLocation)
                }
                FACET_CONDITION -> ConditionOptions(filters, actions, live, seasonLocked)
            }
            Spacer(Modifier.height(16.dp))
        }
    }

    // Actions on the edge nearest the thumb.
    HorizontalDivider(color = cs.outlineVariant)
    Row(
        Modifier.fillMaxWidth().padding(start = 12.dp, end = PANEL_MARGIN, top = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        TextButton(onClick = actions.clear, enabled = clearable > 0) { Text(stringResource(R.string.facet_clear_all)) }
        Spacer(Modifier.weight(1f))
        Button(onClick = onDone) {
            Text(stringResource(R.string.filter_show_results, matchCount), style = MaterialTheme.typography.labelLarge.merge(TabularNums))
        }
    }
}

/** A tab's label with the number of conditions set in it (no badge when there are none). */
@Composable
private fun TabLabel(text: String, count: Int) {
    val cs = MaterialTheme.colorScheme
    Row(verticalAlignment = Alignment.CenterVertically) {
        Text(text, maxLines = 1, overflow = TextOverflow.Ellipsis)
        if (count > 0) {
            Spacer(Modifier.width(6.dp))
            Badge(containerColor = cs.primary, contentColor = cs.onPrimary) { Text("$count") }
        }
    }
}

@Composable
private fun SortOptions(
    sortMode: SortMode,
    fightDescending: Boolean,
    onSortMode: (SortMode) -> Unit,
    onFightDescending: (Boolean) -> Unit,
) {
    Spacer(Modifier.height(8.dp))
    SortMode.values().forEach { m ->
        SortChoiceRow(stringResource(m.labelRes), selected = m == sortMode, onClick = { onSortMode(m) })
    }
    if (sortMode == SortMode.FIGHT) {
        HorizontalDivider(Modifier.padding(vertical = 4.dp), color = MaterialTheme.colorScheme.outlineVariant)
        Row(
            Modifier
                .fillMaxWidth()
                .clip(MaterialTheme.shapes.large)
                .toggleable(value = fightDescending, role = Role.Switch, onValueChange = onFightDescending)
                .heightIn(min = 52.dp)
                .padding(horizontal = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(stringResource(R.string.sort_fight_desc), style = MaterialTheme.typography.bodyLarge, modifier = Modifier.weight(1f))
            Switch(checked = fightDescending, onCheckedChange = null)
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun GearOptions(filters: Filters, actions: FilterActions) {
    val labels = rememberLabels()
    SectionLabel(stringResource(R.string.info_rod))
    MultiChoiceSegmentedButtonRow(Modifier.fillMaxWidth()) {
        ROD_FILTER_ORDER.forEachIndexed { i, k ->
            SegmentedButton(
                checked = k in filters.rods,
                onCheckedChange = { actions.toggleRod(k) },
                shape = SegmentedButtonDefaults.itemShape(i, ROD_FILTER_ORDER.size),
            ) { Text(labels.rod(k), maxLines = 1) }
        }
    }
    SectionLabel(stringResource(R.string.info_gear))
    TileGrid(2, GEAR_ORDER) { k, modifier ->
        OptionTile(labels.gear(k), conditionIcon(CAT_GEAR, k), k in filters.gears, modifier) { actions.toggleGear(k) }
    }
}

@Composable
private fun ConditionOptions(filters: Filters, actions: FilterActions, live: LivePhase?, seasonLocked: Boolean) {
    val labels = rememberLabels()
    // Weather is the first condition group so the most immediately useful filter is visible without scrolling.
    FilterSection(stringResource(R.string.info_weather), CAT_WEATHER, WEATHER_ORDER, 4, labels::weather, { it in filters.weathers }, actions.toggleWeather)
    FilterSection(
        title = stringResource(R.string.info_season),
        category = CAT_SEASON,
        options = SEASON_ORDER,
        columns = 4,
        label = labels::season,
        isSelected = { it in filters.seasons },
        onToggle = actions.toggleSeason,
        enabled = !seasonLocked,
        banner = if (seasonLocked) {
            {
                val names = labels.list(SEASON_ORDER.filter { it in filters.seasons }, labels::season)
                LiveBanner(
                    stringResource(R.string.live_season_banner, names),
                    SEASON_ORDER.firstOrNull { it in filters.seasons }?.let { conditionIcon(CAT_SEASON, it) },
                )
            }
        } else null,
    )
    FilterSection(
        title = stringResource(R.string.info_time),
        category = CAT_TIME,
        options = TIME_ORDER,
        columns = 3,
        label = labels::time,
        isSelected = { it in filters.times },
        onToggle = actions.toggleTime,
        enabled = live == null,
        banner = live?.let { { LiveBanner(stringResource(R.string.live_banner, labels.time(it.id), it.minutesLeft), conditionIcon(CAT_TIME, it.id)) } },
    )
    Text(
        stringResource(R.string.filter_hint),
        style = MaterialTheme.typography.labelSmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier.padding(top = 12.dp),
    )
}

/** One radio row of the sort panel. */
@Composable
private fun SortChoiceRow(label: String, selected: Boolean, onClick: () -> Unit) {
    Row(
        Modifier
            .fillMaxWidth()
            .clip(MaterialTheme.shapes.large)
            .selectable(selected = selected, role = Role.RadioButton, onClick = onClick)
            .heightIn(min = 52.dp)
            .padding(horizontal = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        RadioButton(selected = selected, onClick = null)
        Spacer(Modifier.width(16.dp))
        Text(label, style = MaterialTheme.typography.bodyLarge)
    }
}
