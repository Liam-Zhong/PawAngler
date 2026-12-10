package org.chlzhong.pawangler

import androidx.annotation.DrawableRes
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.MultiChoiceSegmentedButtonRow
import androidx.compose.material3.RadioButton
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.role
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
// Filter menu (top bar) and stats button (bottom right).
//
// There are 8 kinds of conditions and dozens of options, which is too heavy for one big panel. Instead "one category at a
// time" (the way Google Drive / Google Search filter bars handle several dimensions):
//   1. The filter button in the top bar opens a short menu: one row per category, with a count when it has conditions;
//   2. Tapping a row opens a small panel for just that category; ticks apply at once and the title shows "Showing N";
//   3. Sorting is the last row of the same menu: it is a way of looking at the list, not a condition, so it has no count.
// ---------------------------------------------------------------------------------------------

private const val FACET_STATUS = "status"
private const val FACET_GEAR = "gear"
private const val FACET_LOCATION = "loc"
private const val FACET_CONDITION = "cond"
private const val FACET_SORT = "sort"

/** Display order, top to bottom. Sorting comes last and is set apart in the menu. */
private val FACETS = listOf(
    FACET_CONDITION to R.string.facet_conditions,
    FACET_LOCATION to R.string.facet_location,
    FACET_GEAR to R.string.facet_gear,
    FACET_STATUS to R.string.facet_status,
    FACET_SORT to R.string.facet_sort,
)

private fun Filters.facetCount(facet: String): Int = when (facet) {
    FACET_STATUS -> if (status != STATUS_ALL) 1 else 0
    FACET_GEAR -> rods.size + gears.size
    FACET_LOCATION -> locations.size
    FACET_CONDITION -> seasons.size + times.size + weathers.size
    else -> 0 // sorting never counts as a condition
}

/** Number of conditions over all categories (the badge on the top bar's filter button). */
internal fun Filters.totalCount(): Int = FACETS.sumOf { facetCount(it.first) }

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

/** The menu behind the top bar's filter button: one row per category (with its count), then sorting. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun FilterMenuSheet(
    filters: Filters,
    sortMode: SortMode,
    onFacet: (String) -> Unit,
    onClearAll: () -> Unit,
    onDismiss: () -> Unit,
) {
    val cs = MaterialTheme.colorScheme
    val total = filters.totalCount()
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
    ) {
        Column(Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).padding(horizontal = 20.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    stringResource(R.string.cd_filter),
                    style = MaterialTheme.typography.titleLarge,
                    modifier = Modifier.weight(1f),
                )
                TextButton(onClick = onClearAll, enabled = total > 0) { Text(stringResource(R.string.facet_clear_all)) }
            }
            Spacer(Modifier.height(8.dp))
            FACETS.forEach { (key, labelRes) ->
                if (key == FACET_SORT) HorizontalDivider(Modifier.padding(vertical = 8.dp), color = cs.outlineVariant)
                val n = filters.facetCount(key)
                FacetRow(
                    label = stringResource(labelRes),
                    summary = if (key == FACET_SORT) stringResource(sortMode.labelRes) else null,
                    count = n,
                    icon = { FacetIcon(key) },
                    onClick = { onFacet(key) },
                )
            }
            Spacer(Modifier.height(24.dp).navigationBarsPadding())
        }
    }
}

/** One row of the filter menu: icon, label, the current sort (or a count of ticked conditions) and a chevron. */
@Composable
private fun FacetRow(label: String, summary: String?, count: Int, icon: @Composable () -> Unit, onClick: () -> Unit) {
    val cs = MaterialTheme.colorScheme
    Row(
        Modifier
            .fillMaxWidth()
            .clip(MaterialTheme.shapes.large)
            .clickable(onClick = onClick)
            .heightIn(min = 56.dp)
            .padding(horizontal = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            Modifier.size(40.dp).clip(CircleShape).background(if (count > 0) cs.primaryContainer else cs.surfaceContainerHigh),
            contentAlignment = Alignment.Center,
        ) {
            CompositionLocalProvider(LocalContentColor provides if (count > 0) cs.onPrimaryContainer else cs.onSurface) { icon() }
        }
        Spacer(Modifier.width(16.dp))
        Text(label, style = MaterialTheme.typography.bodyLarge, modifier = Modifier.weight(1f))
        if (summary != null) {
            Text(summary, style = MaterialTheme.typography.bodyMedium, color = cs.onSurfaceVariant)
        }
        if (count > 0) {
            Text(
                "$count",
                style = MaterialTheme.typography.labelMedium.merge(TabularNums),
                color = cs.onPrimary,
                modifier = Modifier.clip(CircleShape).background(cs.primary).padding(horizontal = 8.dp, vertical = 2.dp),
            )
        }
        Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = null, tint = cs.onSurfaceVariant)
    }
}

/** Leading icon of a facet row; it takes the content color of its container. */
@Composable
private fun FacetIcon(key: String) {
    val modifier = Modifier.size(20.dp)
    when (key) {
        FACET_CONDITION -> Icon(painterResource(R.drawable.ic_weather_sunny), contentDescription = null, modifier = modifier)
        FACET_LOCATION -> Icon(painterResource(R.drawable.ic_loc_riverside), contentDescription = null, modifier = modifier)
        FACET_GEAR -> Icon(painterResource(R.drawable.ic_gear_heavy), contentDescription = null, modifier = modifier)
        FACET_STATUS -> Icon(Icons.Filled.CheckCircle, contentDescription = null, modifier = modifier)
        FACET_SORT -> Icon(SortIcon, contentDescription = null, modifier = modifier)
    }
}

/** The small panel of one category: ticks apply at once and the title shows the result count live. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun FacetSheet(
    facet: String,
    filters: Filters,
    matchCount: Int,
    sortMode: SortMode,
    fightDescending: Boolean,
    onSortMode: (SortMode) -> Unit,
    onFightDescending: (Boolean) -> Unit,
    actions: FilterActions,
    live: LivePhase?,
    seasonLocked: Boolean,
    onDismiss: () -> Unit,
) {
    val cs = MaterialTheme.colorScheme
    val labels = rememberLabels()
    val title = stringResource(FACETS.firstOrNull { it.first == facet }?.second ?: R.string.cd_filter)
    // The live-locked Time and Season conditions are not the user's to clear, so they do not count toward "Clear".
    val locked = if (facet == FACET_CONDITION) (if (live != null) filters.times.size else 0) + (if (seasonLocked) filters.seasons.size else 0) else 0
    val count = filters.facetCount(facet) - locked
    val clear: () -> Unit = {
        when (facet) {
            FACET_STATUS -> actions.setStatus(STATUS_ALL)
            FACET_GEAR -> {
                filters.rods.toList().forEach(actions.toggleRod)
                filters.gears.toList().forEach(actions.toggleGear)
            }
            FACET_LOCATION -> filters.locations.toList().forEach(actions.toggleLocation)
            FACET_SORT -> Unit // sorting is a view option, not a condition: there is nothing to clear
            FACET_CONDITION -> {
                filters.seasons.toList().forEach(actions.toggleSeason)
                filters.times.toList().forEach(actions.toggleTime)
                filters.weathers.toList().forEach(actions.toggleWeather)
            }
        }
    }
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
    ) {
        Column(Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).padding(horizontal = 20.dp)) {
            // The title gets its own line (long titles such as "Season · Time · Weather" must never fight the buttons);
            // the live result count, Clear and Done share the second row.
            Text(title, style = MaterialTheme.typography.titleLarge, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Spacer(Modifier.height(6.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    stringResource(R.string.filter_showing, matchCount),
                    style = MaterialTheme.typography.labelMedium.merge(TabularNums),
                    color = cs.onSecondaryContainer,
                    modifier = Modifier.clip(CircleShape).background(cs.secondaryContainer).padding(horizontal = 10.dp, vertical = 3.dp),
                )
                Spacer(Modifier.weight(1f))
                TextButton(onClick = clear, enabled = count > 0) { Text(stringResource(R.string.action_clear)) }
                Button(onClick = onDismiss) { Text(stringResource(R.string.action_done)) }
            }
            when (facet) {
                FACET_SORT -> {
                    Spacer(Modifier.height(8.dp))
                    SortMode.values().forEach { m ->
                        SortChoiceRow(stringResource(m.labelRes), selected = m == sortMode, onClick = { onSortMode(m) })
                    }
                    if (sortMode == SortMode.FIGHT) {
                        HorizontalDivider(Modifier.padding(vertical = 4.dp), color = cs.outlineVariant)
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
                FACET_STATUS -> {
                    Spacer(Modifier.height(12.dp))
                    SingleChoiceSegmentedButtonRow(Modifier.fillMaxWidth()) {
                        (STATUS_ALL..STATUS_FOLLOWED).forEach { i ->
                            SegmentedButton(
                                selected = filters.status == i,
                                onClick = { actions.setStatus(i) },
                                shape = SegmentedButtonDefaults.itemShape(i, STATUS_FOLLOWED + 1),
                                icon = {},
                            ) { Text(labels.status(i), maxLines = 1) }
                        }
                    }
                }
                FACET_GEAR -> {
                    SectionLabel(stringResource(R.string.info_rod))
                    MultiChoiceSegmentedButtonRow(Modifier.fillMaxWidth()) {
                        ROD_FILTER_ORDER.forEachIndexed { i, k ->
                            val on = k in filters.rods
                            SegmentedButton(
                                checked = on,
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
                FACET_LOCATION -> {
                    Spacer(Modifier.height(12.dp))
                    FilterSection(null, CAT_LOCATION, LOC_ORDER, 4, labels::location, { it in filters.locations }, actions.toggleLocation)
                }
                FACET_CONDITION -> {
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
                    FilterSection(stringResource(R.string.info_weather), CAT_WEATHER, WEATHER_ORDER, 4, labels::weather, { it in filters.weathers }, actions.toggleWeather)
                    Text(
                        stringResource(R.string.filter_hint),
                        style = MaterialTheme.typography.labelSmall,
                        color = cs.onSurfaceVariant,
                        modifier = Modifier.padding(top = 12.dp),
                    )
                }
            }
            Spacer(Modifier.height(24.dp).navigationBarsPadding())
        }
    }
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
