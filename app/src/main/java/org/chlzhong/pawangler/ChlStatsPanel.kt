package org.chlzhong.pawangler

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

// The collection stats panel (opened by tapping the app name; shown in a TopSheet). One flat page on the sheet color, in the
// order of the reference design: the progress ring with the headline numbers, the five qualities in their collection colors,
// the fish that are one quality short, then progress by season and by location.

/** Side margin of the panel's content. */
private val PANEL_MARGIN = 24.dp

/** Percentage text for a value out of a total: rounded down so 100% only ever means "everything", and "<1%" instead of a misleading 0%. */
private fun percentOf(value: Int, total: Int): String {
    if (total <= 0 || value <= 0) return "0%"
    val p = (value * 100L / total).toInt()
    return if (p == 0) "<1%" else "$p%"
}

/** The overall ring: primary arc on a surfaceContainerHighest track, the percentage in the middle. */
@Composable
private fun ProgressRing(ratio: Float, percent: String, modifier: Modifier = Modifier) {
    val cs = MaterialTheme.colorScheme
    val animated by animateFloatAsState(ratio, tween(durationMillis = 700), label = "ring")
    Box(modifier, contentAlignment = Alignment.Center) {
        Canvas(Modifier.matchParentSize()) {
            val stroke = 14.dp.toPx()
            val d = size.minDimension - stroke
            val topLeft = Offset(stroke / 2, stroke / 2)
            drawArc(cs.surfaceContainerHighest, -90f, 360f, false, topLeft, Size(d, d), style = Stroke(stroke))
            if (animated > 0f) {
                drawArc(cs.primary, -90f, 360f * animated, false, topLeft, Size(d, d), style = Stroke(stroke, cap = StrokeCap.Round))
            }
        }
        Text(
            percent,
            style = MaterialTheme.typography.headlineSmall.merge(TabularNums).copy(fontWeight = FontWeight.SemiBold),
            color = cs.onSurface,
        )
    }
}

/**
 * Width of a column of [texts] set in [style] (plus a little slack), capped at [max]. Every row of every section uses the
 * same widths, so the bars line up and nothing is clipped, whatever the language or the system font size.
 */
@Composable
private fun rememberColumnWidth(texts: List<String>, style: TextStyle, max: Dp): Dp {
    val measurer = rememberTextMeasurer()
    val density = LocalDensity.current
    return remember(texts, style, density) {
        val widest = texts.maxOfOrNull { measurer.measure(it, style = style, maxLines = 1).size.width } ?: 0
        (with(density) { widest.toDp() } + 4.dp).coerceAtMost(max)
    }
}

/** One progress row: label, bar (with the Material 3 track gap and stop indicator) and the exact "collected/total" count. */
@Composable
private fun StatsRow(
    label: String,
    value: Int,
    total: Int,
    labelWidth: Dp,
    countWidth: Dp,
    labelStyle: TextStyle,
    countStyle: TextStyle,
    color: Color,
) {
    val ratio = if (total == 0) 0f else value.toFloat() / total
    Row(
        Modifier.fillMaxWidth().heightIn(min = 44.dp).semantics(mergeDescendants = true) {},
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(label, style = labelStyle, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.width(labelWidth))
        Spacer(Modifier.width(16.dp))
        LinearProgressIndicator(
            progress = { ratio },
            color = color,
            trackColor = MaterialTheme.colorScheme.secondaryContainer,
            modifier = Modifier.weight(1f).height(8.dp),
        )
        Spacer(Modifier.width(16.dp))
        Text("$value/$total", style = countStyle, maxLines = 1, textAlign = TextAlign.End, modifier = Modifier.width(countWidth))
    }
}

@Composable
private fun SectionHeading(text: String) {
    Text(
        text,
        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Medium),
        color = MaterialTheme.colorScheme.primary,
        modifier = Modifier.padding(top = 20.dp, bottom = 4.dp).semantics { heading() },
    )
}

/** The headline: ring on the left; qualities collected, species completed and what is still missing on the right. */
@Composable
private fun StatsOverview(stats: CollectionStats) {
    val cs = MaterialTheme.colorScheme
    val ratio = if (stats.qualitiesTotal == 0) 0f else stats.qualitiesCaught.toFloat() / stats.qualitiesTotal
    val remaining = stats.qualitiesTotal - stats.qualitiesCaught
    Row(
        Modifier.fillMaxWidth().semantics(mergeDescendants = true) {},
        verticalAlignment = Alignment.CenterVertically,
    ) {
        ProgressRing(ratio, percentOf(stats.qualitiesCaught, stats.qualitiesTotal), Modifier.size(112.dp))
        Spacer(Modifier.width(24.dp))
        Column(Modifier.weight(1f)) {
            Text(
                stringResource(R.string.stats_qualities, stats.qualitiesCaught, stats.qualitiesTotal),
                style = MaterialTheme.typography.titleLarge.merge(TabularNums),
                color = cs.onSurface,
            )
            Spacer(Modifier.height(4.dp))
            Text(
                stringResource(R.string.stats_complete_species, stats.speciesComplete, stats.speciesTotal),
                style = MaterialTheme.typography.bodyLarge.merge(TabularNums),
                color = cs.onSurface,
            )
            Spacer(Modifier.height(2.dp))
            Text(
                if (remaining > 0) stringResource(R.string.stats_remaining, remaining) else stringResource(R.string.stats_all_collected),
                style = MaterialTheme.typography.bodyLarge.merge(TabularNums),
                color = cs.onSurfaceVariant,
            )
        }
    }
}

/**
 * The collection stats, counted in qualities. [modifier] should carry the sheet column's weight: the panel scrolls inside the
 * sheet when it is taller than the window allows.
 */
@Composable
internal fun StatsPanel(fishList: List<Fish>, done: Set<String>, onOpenFish: (Fish) -> Unit, modifier: Modifier = Modifier) {
    val cs = MaterialTheme.colorScheme
    val labels = rememberLabels()
    val stats = remember(fishList, done) { computeStats(fishList, done) }
    val ins = remember(fishList, done) { computeInsights(fishList, done) }
    val qualityColors = LocalQualityColors.current

    // One shared grid for all rows: the widest label and the widest "collected/total" text of any section.
    val labelStyle = MaterialTheme.typography.bodyLarge
    val countStyle = MaterialTheme.typography.bodyLarge.merge(TabularNums).copy(fontWeight = FontWeight.Medium)
    val labelWidth = rememberColumnWidth(
        (0 until QUALITY_COUNT).map { labels.quality(it) } +
            ins.bySeason.map { labels.season(it.id) } +
            ins.byLocation.map { labels.location(it.id) },
        labelStyle,
        max = 128.dp,
    )
    val countWidth = rememberColumnWidth(
        listOf("${stats.speciesTotal}/${stats.speciesTotal}") + (ins.bySeason + ins.byLocation).map { "${it.total}/${it.total}" },
        countStyle,
        max = 104.dp,
    )

    Column(modifier.fillMaxWidth().verticalScroll(rememberScrollState()).padding(horizontal = PANEL_MARGIN)) {
        Spacer(Modifier.height(20.dp))
        Text(
            stringResource(R.string.stats_title),
            style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.SemiBold),
            modifier = Modifier.semantics { heading() },
        )
        Spacer(Modifier.height(20.dp))
        StatsOverview(stats)

        SectionHeading(stringResource(R.string.stats_per_quality))
        for (q in 0 until QUALITY_COUNT) {
            StatsRow(labels.quality(q), stats.perQuality[q], stats.speciesTotal, labelWidth, countWidth, labelStyle, countStyle, qualityColors[q].fill)
        }

        // Fish one quality short of complete: tap one to open its detail.
        if (ins.nearComplete.isNotEmpty()) {
            SectionHeading(stringResource(R.string.stats_near))
            ins.nearComplete.forEach { n ->
                val missing = stringResource(R.string.stats_missing, labels.quality(n.missingQuality))
                Row(
                    Modifier
                        .fillMaxWidth()
                        .clip(MaterialTheme.shapes.medium)
                        .clickable { onOpenFish(n.fish) }
                        .heightIn(min = 64.dp)
                        .padding(vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    FishImage(n.fish, displayQuality(n.fish, done), false, Modifier.size(48.dp))
                    Spacer(Modifier.width(16.dp))
                    Text(
                        n.fish.name,
                        style = MaterialTheme.typography.bodyLarge,
                        color = cs.onSurface,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f),
                    )
                    Spacer(Modifier.width(12.dp))
                    Text(missing, style = MaterialTheme.typography.labelLarge, color = cs.primary)
                }
            }
        }

        SectionHeading(stringResource(R.string.stats_by_season))
        ins.bySeason.forEach {
            StatsRow(labels.season(it.id), it.collected, it.total, labelWidth, countWidth, labelStyle, countStyle, cs.primary)
        }
        SectionHeading(stringResource(R.string.stats_by_location))
        ins.byLocation.forEach {
            StatsRow(labels.location(it.id), it.collected, it.total, labelWidth, countWidth, labelStyle, countStyle, cs.primary)
        }
        Spacer(Modifier.height(16.dp))
    }
}
