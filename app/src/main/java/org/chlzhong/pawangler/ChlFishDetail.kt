package org.chlzhong.pawangler

import androidx.annotation.DrawableRes
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.outlined.Star as StarOutlined
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp

// ---------------------------------------------------------------------------------------------
// Fish details ("fish card").
//
// Information order follows what a player needs mid-session:
//   1. Hero panel   the fish, its progress and the five-quality tracker (tap a quality to mark it collected)
//   2. Where / when  Active time (season + time of day), Active spot, Active weather, Rod & gear: full-width rows of
//                    icon + text chips that can be scanned at a glance, like the in-game codex page
//   3. Lore          flavor text, clamped to 3 lines with an inline "More" so every card opens at a similar height
// ---------------------------------------------------------------------------------------------

/** One non-interactive condition chip: icon + text (the icon is optional). */
@Composable
private fun ConditionChip(label: String, @DrawableRes icon: Int?) {
    val cs = MaterialTheme.colorScheme
    Row(
        Modifier
            .clip(CircleShape)
            .background(cs.secondaryContainer)
            .padding(start = if (icon != null) 8.dp else 12.dp, end = 12.dp, top = 5.dp, bottom = 5.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (icon != null) {
            ConditionIcon(icon, size = 18.dp)
            Spacer(Modifier.width(6.dp))
        }
        Text(label, style = MaterialTheme.typography.bodyMedium, color = cs.onSecondaryContainer)
    }
}

/** A full-width titled card holding one or more rows of [ConditionChip]s. */
@Composable
private fun ConditionGroup(title: String, content: @Composable () -> Unit) {
    val cs = MaterialTheme.colorScheme
    Column(
        Modifier
            .fillMaxWidth()
            .clip(MaterialTheme.shapes.large)
            .background(cs.surfaceContainerHigh)
            .padding(horizontal = 14.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Text(title, style = MaterialTheme.typography.labelLarge, color = cs.onSurfaceVariant)
        content()
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ChipRow(content: @Composable () -> Unit) {
    FlowRow(
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) { content() }
}

/**
 * One slot of the quality tracker: a ring in the quality's color role (filled with its container role and thicker when
 * collected), a check badge when collected (so the state never relies on color alone), the quality name and the sell price.
 * Every slot gets the same width, so long and short names
 * (English "Legendary" vs "Rare") never make the spacing uneven.
 */
@Composable
private fun QualityBadge(
    fish: Fish,
    q: Int,
    collected: Boolean,
    grayscale: Boolean,
    label: String,
    modifier: Modifier = Modifier,
    onToggle: () -> Unit,
) {
    val cs = MaterialTheme.colorScheme
    val roles = LocalQualityColors.current[q]
    Column(
        modifier
            .clip(MaterialTheme.shapes.medium)
            .toggleable(value = collected, role = Role.Checkbox, onValueChange = { onToggle() })
            .padding(vertical = 4.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Box(Modifier.size(54.dp)) {
            Box(
                Modifier
                    .fillMaxSize()
                    .clip(CircleShape)
                    .background(if (collected) roles.container else cs.surfaceContainer)
                    .border(if (collected) 3.dp else 2.dp, roles.color, CircleShape)
                    .padding(7.dp),
            ) { FishImage(fish, q, collected || !grayscale, Modifier.fillMaxSize()) }
            if (collected) {
                Box(
                    Modifier
                        .align(Alignment.BottomEnd)
                        .size(20.dp)
                        .clip(CircleShape)
                        .background(roles.color)
                        .border(1.5.dp, cs.surfaceContainerHighest, CircleShape),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(Icons.Filled.Check, contentDescription = null, tint = roles.onColor, modifier = Modifier.size(12.dp))
                }
            }
        }
        Spacer(Modifier.height(4.dp))
        Text(
            label,
            style = MaterialTheme.typography.labelSmall,
            color = if (collected) cs.onSurface else cs.onSurfaceVariant,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            textAlign = TextAlign.Center,
        )
        Text(
            "${fish.prices[q]}",
            style = MaterialTheme.typography.labelSmall.merge(TabularNums),
            color = cs.onSurfaceVariant,
        )
    }
}

/** Flavor text clamped to 3 lines; "More" / "Less" appears only when the text really is longer. */
@Composable
private fun LoreBlock(fish: Fish) {
    val cs = MaterialTheme.colorScheme
    var expanded by rememberSaveable(fish.id) { mutableStateOf(false) }
    var overflows by remember(fish.id) { mutableStateOf(false) }
    Row(Modifier.fillMaxWidth().height(IntrinsicSize.Min)) {
        Box(Modifier.width(3.dp).fillMaxHeight().clip(CircleShape).background(cs.primary.copy(alpha = 0.45f)))
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Text(
                fish.description,
                style = MaterialTheme.typography.bodyMedium,
                color = cs.onSurfaceVariant,
                maxLines = if (expanded) Int.MAX_VALUE else 3,
                overflow = TextOverflow.Ellipsis,
                onTextLayout = { if (!expanded) overflows = it.hasVisualOverflow },
            )
            if (overflows || expanded) {
                TextButton(onClick = { expanded = !expanded }, contentPadding = PaddingValues(start = 0.dp, end = 8.dp)) {
                    Text(stringResource(if (expanded) R.string.lore_less else R.string.lore_more))
                    Icon(
                        if (expanded) Icons.Filled.KeyboardArrowUp else Icons.Filled.KeyboardArrowDown,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp),
                    )
                }
            }
        }
    }
}

/**
 * Fish details: in a bottom sheet on phones, in the right-hand pane on large screens (>= 840dp).
 * Fish with their own quality aliases (Chinese data only) get an expandable "Quality aliases & notes" section.
 */
@Composable
fun FishDetail(
    fish: Fish,
    done: Set<String>,
    starred: Boolean,
    grayscale: Boolean,
    onToggle: (Int) -> Unit,
    onSetAll: (Boolean) -> Unit,
    onStar: () -> Unit,
    showActions: Boolean = true,
) {
    val cs = MaterialTheme.colorScheme
    val labels = rememberLabels()
    val complete = isComplete(fish, done)
    val count = collectedCount(fish, done)

    Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        // 1. Hero panel: framed fish picture + name + progress, then the quality tracker.
        val heroShape = MaterialTheme.shapes.extraLarge
        Column(
            Modifier
                .fillMaxWidth()
                .clip(heroShape)
                .background(cs.surfaceContainerHighest)
                .padding(start = 14.dp, end = 6.dp, top = 14.dp, bottom = 4.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    Modifier
                        .size(88.dp)
                        .clip(MaterialTheme.shapes.large)
                        // The same tones as the grid cards (collected = primary container, otherwise the neutral card tone),
                        // so the picture reads as part of the card instead of a white sticker.
                        .background(if (complete) cs.primaryContainer else cs.surfaceContainer)
                        .padding(6.dp),
                ) { FishImage(fish, displayQuality(fish, done), complete || !grayscale, Modifier.fillMaxSize()) }
                Spacer(Modifier.width(14.dp))
                Column(Modifier.weight(1f)) {
                    Text(fish.name, style = MaterialTheme.typography.titleLarge, maxLines = 2, overflow = TextOverflow.Ellipsis)
                    Spacer(Modifier.height(2.dp))
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        if (fish.isNew) {
                            Text(
                                stringResource(R.string.detail_new),
                                style = MaterialTheme.typography.labelSmall,
                                color = cs.onPrimary,
                                modifier = Modifier.clip(CircleShape).background(cs.primary).padding(horizontal = 8.dp, vertical = 2.dp),
                            )
                            Spacer(Modifier.width(8.dp))
                        }
                        Text(
                            stringResource(R.string.detail_progress, count, QUALITY_COUNT, fish.fight),
                            style = MaterialTheme.typography.labelMedium.merge(TabularNums),
                            color = cs.onSurfaceVariant,
                        )
                    }
                }
                IconButton(onClick = onStar) {
                    Icon(
                        if (starred) Icons.Filled.Star else Icons.Outlined.StarOutlined,
                        contentDescription = stringResource(if (starred) R.string.cd_unfollow else R.string.cd_follow),
                        tint = if (starred) cs.primary else cs.onSurfaceVariant,
                    )
                }
            }
            Spacer(Modifier.height(8.dp))
            Row(Modifier.fillMaxWidth().padding(end = 8.dp)) {
                for (q in 0 until QUALITY_COUNT) {
                    QualityBadge(
                        fish = fish,
                        q = q,
                        collected = key(fish.id, q) in done,
                        grayscale = grayscale,
                        label = labels.quality(q),
                        modifier = Modifier.weight(1f),
                    ) { onToggle(q) }
                }
            }
        }

        // 2. Where and when.
        ConditionGroup(stringResource(R.string.group_active_time)) {
            ChipRow { fish.seasons.forEach { ConditionChip(labels.season(it), conditionIcon(CAT_SEASON, it)) } }
            ChipRow { fish.times.forEach { ConditionChip(labels.time(it), conditionIcon(CAT_TIME, it)) } }
        }
        ConditionGroup(stringResource(R.string.group_active_spot)) {
            ChipRow { fish.locations.forEach { ConditionChip(labels.location(it), conditionIcon(CAT_LOCATION, it)) } }
        }
        ConditionGroup(stringResource(R.string.group_active_weather)) {
            ChipRow { fish.weather.forEach { ConditionChip(labels.weather(it), conditionIcon(CAT_WEATHER, it)) } }
        }
        ConditionGroup(stringResource(R.string.group_rod_gear)) {
            ChipRow {
                ConditionChip(fish.rodDisplay(labels::rod).ifBlank { "—" }, null)
                // With exactly one concrete rod the rod already says its type and gear class, so the gear chip is left out.
                val gear = fish.gear
                if (gear != null && fish.usableRods.size != 1) ConditionChip(labels.gear(gear), conditionIcon(CAT_GEAR, gear))
            }
        }

        // 3. Lore (and, for the two fish that have them, the Chinese quality aliases).
        Spacer(Modifier.height(2.dp))
        LoreBlock(fish)
        val names = fish.rarityNames
        if (names != null) {
            var open by rememberSaveable(fish.id) { mutableStateOf(false) }
            TextButton(onClick = { open = !open }) {
                Text(stringResource(if (open) R.string.detail_aliases_hide else R.string.detail_aliases_show))
            }
            if (open) {
                for (q in 0 until QUALITY_COUNT) {
                    Text("${labels.quality(q)} · ${names[q]}", style = MaterialTheme.typography.labelLarge)
                    val desc = fish.rarityDescs?.getOrNull(q)
                    if (!desc.isNullOrBlank()) {
                        Text(desc, style = MaterialTheme.typography.bodySmall, color = cs.onSurfaceVariant, modifier = Modifier.padding(bottom = 6.dp))
                    }
                }
            }
        }

        if (showActions) {
            Spacer(Modifier.height(6.dp))
            FishDetailActions(fish = fish, done = done, onSetAll = onSetAll)
        }
    }
}

/**
 * Fixed action area of the details: one full-width action. "Collect all" is the filled primary button; once everything is
 * collected it becomes "Clear collection", which is destructive and therefore an outlined button in the error color
 * (never the heaviest element on the page, so it is hard to hit by accident).
 */
@Composable
fun FishDetailActions(
    fish: Fish,
    done: Set<String>,
    onSetAll: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
) {
    val cs = MaterialTheme.colorScheme
    val complete = isComplete(fish, done)
    if (complete) {
        OutlinedButton(
            onClick = { onSetAll(false) },
            modifier = modifier.fillMaxWidth(),
            colors = ButtonDefaults.outlinedButtonColors(contentColor = cs.error),
            border = BorderStroke(1.dp, cs.error.copy(alpha = 0.6f)),
        ) { Text(stringResource(R.string.action_clear_collection)) }
    } else {
        Button(onClick = { onSetAll(true) }, modifier = modifier.fillMaxWidth()) {
            Text(stringResource(R.string.action_collect_all))
        }
    }
}
