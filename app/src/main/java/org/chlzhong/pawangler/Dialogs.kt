package org.chlzhong.pawangler

import android.graphics.Bitmap
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.materialIcon
import androidx.compose.material.icons.materialPath
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.SheetValue
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import kotlinx.coroutines.delay
import androidx.compose.ui.window.PopupPositionProvider
import androidx.compose.ui.window.Popup
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.IntRect
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.text.TextStyle
import androidx.compose.runtime.setValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.material3.Surface
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/** The content can grow to near full height while the sheet initially rests at its half-expanded anchor. */
internal const val APP_MODAL_BOTTOM_SHEET_HEIGHT_FRACTION = 0.96f

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun rememberAppModalBottomSheetState() =
    rememberModalBottomSheetState(skipPartiallyExpanded = false)

/** Share preview: the card is drawn on a background thread, and written to a cache file on a background thread when sharing. */
@Composable
fun ShareDialog(fishList: List<Fish>, done: Set<String>, onDismiss: () -> Unit) {
    val ctx = LocalContext.current
    val cs = MaterialTheme.colorScheme
    val colors = ShareColors(
        background = cs.surface.toArgb(),
        header = cs.primaryContainer.toArgb(),
        onHeader = cs.onPrimaryContainer.toArgb(),
        card = cs.surfaceContainerHigh.toArgb(),
        stroke = cs.outlineVariant.toArgb(),
        text = cs.onSurface.toArgb(),
        accent = cs.primary.toArgb(),
        quality = LocalQualityPalette.current.colors.map { it.toArgb() },
    )
    val bitmap by produceState<Bitmap?>(initialValue = null, done, colors) {
        value = withContext(Dispatchers.Default) { renderShareCard(ctx, fishList, done, colors) }
    }
    val scope = rememberCoroutineScope()

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.share_title)) },
        text = {
            val bmp = bitmap
            if (bmp == null) {
                Box(Modifier.fillMaxWidth().padding(24.dp), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator()
                }
            } else {
                Column(Modifier.fillMaxWidth().verticalScroll(rememberScrollState())) {
                    Image(
                        bitmap = bmp.asImageBitmap(),
                        contentDescription = stringResource(R.string.cd_share_preview),
                        modifier = Modifier.fillMaxWidth(),
                        contentScale = ContentScale.FillWidth,
                    )
                }
            }
        },
        confirmButton = {
            TextButton(
                enabled = bitmap != null,
                onClick = {
                    bitmap?.let { b ->
                        scope.launch {
                            val intent = withContext(Dispatchers.IO) { createShareIntent(ctx, b) }
                            try {
                                ctx.startActivity(intent)
                            } catch (e: Exception) {
                                // No app can handle the share: ignore
                            }
                        }
                    }
                },
            ) { Text(stringResource(R.string.action_share)) }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text(stringResource(R.string.action_close)) } },
    )
}

@Composable
fun ResetDialog(total: Int, onConfirm: () -> Unit, onDismiss: () -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.reset_title)) },
        text = { Text(stringResource(R.string.reset_body, total)) },
        confirmButton = {
            TextButton(
                onClick = onConfirm,
                colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.error),
            ) { Text(stringResource(R.string.action_reset)) }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text(stringResource(R.string.action_cancel)) } },
    )
}

@Composable
fun RestoreDialog(pending: PendingRestore, currentCount: Int, onConfirm: () -> Unit, onDismiss: () -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.restore_title)) },
        text = {
            Text(
                stringResource(R.string.restore_summary, pending.data.progress.size, pending.data.starred.size) +
                    (if (pending.ignored > 0) stringResource(R.string.restore_ignored, pending.ignored) else "") +
                    stringResource(R.string.restore_replace, currentCount)
            )
        },
        confirmButton = { TextButton(onClick = onConfirm) { Text(stringResource(R.string.action_restore)) } },
        dismissButton = { TextButton(onClick = onDismiss) { Text(stringResource(R.string.action_cancel)) } },
    )
}

/** Percentage text for a value out of a total: rounded down so 100% only ever means "everything", and "<1%" instead of a misleading 0%. */
private fun percentOf(value: Int, total: Int): String {
    if (total <= 0 || value <= 0) return "0%"
    val p = (value * 100L / total).toInt()
    return if (p == 0) "<1%" else "$p%"
}

private object TipPositionProvider : PopupPositionProvider {
    override fun calculatePosition(anchorBounds: IntRect, windowSize: IntSize, layoutDirection: LayoutDirection, popupContentSize: IntSize): IntOffset {
        val margin = 8
        val x = (anchorBounds.center.x - popupContentSize.width / 2)
            .coerceIn(margin, (windowSize.width - popupContentSize.width - margin).coerceAtLeast(margin))
        val above = anchorBounds.top - popupContentSize.height - margin
        // Above the percentage when there is room, otherwise below it.
        return IntOffset(x, if (above >= 0) above else anchorBounds.bottom + margin)
    }
}

/**
 * A percentage that shows only the percentage by default. Tapping it pops up a small tip with the exact numbers, which goes
 * away by itself after a moment (or when you tap elsewhere).
 */
@Composable
private fun PercentTip(
    percent: String,
    tip: String,
    modifier: Modifier = Modifier,
    style: TextStyle = MaterialTheme.typography.labelMedium,
    color: Color = MaterialTheme.colorScheme.onSurface,
) {
    val cs = MaterialTheme.colorScheme
    var shown by remember { mutableStateOf(false) }
    LaunchedEffect(shown) {
        if (shown) {
            delay(2500)
            shown = false
        }
    }
    Box(
        modifier
            .heightIn(min = 48.dp)
            .clip(MaterialTheme.shapes.small)
            .clickable(onClickLabel = stringResource(R.string.stats_show_numbers)) { shown = !shown }
            .padding(horizontal = 6.dp, vertical = 4.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(percent, style = style.merge(TabularNums), color = color)
        if (shown) {
            Popup(popupPositionProvider = TipPositionProvider, onDismissRequest = { shown = false }) {
                Surface(shape = MaterialTheme.shapes.small, color = cs.inverseSurface, shadowElevation = 4.dp) {
                    Text(
                        tip,
                        style = MaterialTheme.typography.labelMedium.merge(TabularNums),
                        color = cs.inverseOnSurface,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                    )
                }
            }
        }
    }
}

@Composable
private fun ProgressRing(ratio: Float, percent: String, tip: String, modifier: Modifier = Modifier) {
    val cs = MaterialTheme.colorScheme
    val animated by animateFloatAsState(ratio, tween(durationMillis = 700), label = "ring")
    Box(modifier, contentAlignment = Alignment.Center) {
        Canvas(Modifier.matchParentSize()) {
            val stroke = 10.dp.toPx()
            val d = size.minDimension - stroke
            val topLeft = Offset(stroke / 2, stroke / 2)
            drawArc(cs.secondaryContainer, -90f, 360f, false, topLeft, Size(d, d), style = Stroke(stroke, cap = StrokeCap.Round))
            if (animated > 0f) {
                drawArc(cs.primary, -90f, 360f * animated, false, topLeft, Size(d, d), style = Stroke(stroke, cap = StrokeCap.Round))
            }
        }
        PercentTip(percent, tip, style = MaterialTheme.typography.titleLarge)
    }
}

/** Material "bar_chart" icon (not in the core icon set, drawn here like the icons in Icons.kt): the stats button in the top bar. */
val StatsIcon: ImageVector by lazy {
    materialIcon(name = "Filled.BarChart") {
        materialPath {
            moveTo(5.0f, 9.2f)
            horizontalLineToRelative(3.0f)
            verticalLineTo(19.0f)
            horizontalLineTo(5.0f)
            close()
            moveTo(10.6f, 5.0f)
            horizontalLineToRelative(2.8f)
            verticalLineToRelative(14.0f)
            horizontalLineToRelative(-2.8f)
            close()
            moveTo(16.2f, 13.0f)
            horizontalLineTo(19.0f)
            verticalLineToRelative(6.0f)
            horizontalLineToRelative(-2.8f)
            close()
        }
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

/** One progress row: label, bar and the exact "collected / total" count. */
@Composable
private fun StatsRow(
    label: String,
    value: Int,
    total: Int,
    labelWidth: Dp,
    countWidth: Dp,
    countStyle: TextStyle,
    color: Color? = null,
) {
    val ratio = if (total == 0) 0f else value.toFloat() / total
    Row(
        Modifier.fillMaxWidth().heightIn(min = 40.dp).semantics(mergeDescendants = true) {},
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            label,
            style = MaterialTheme.typography.bodyMedium,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.width(labelWidth),
        )
        Spacer(Modifier.width(12.dp))
        LinearProgressIndicator(
            progress = { ratio },
            color = color ?: MaterialTheme.colorScheme.primary,
            modifier = Modifier.weight(1f).height(8.dp).clip(RoundedCornerShape(4.dp)),
        )
        Spacer(Modifier.width(12.dp))
        Text(
            "$value / $total",
            style = countStyle,
            maxLines = 1,
            textAlign = TextAlign.End,
            modifier = Modifier.width(countWidth),
        )
    }
}

@Composable
private fun StatsTitle(text: String) {
    Text(
        text,
        style = MaterialTheme.typography.titleSmall,
        color = MaterialTheme.colorScheme.primary,
        modifier = Modifier.padding(start = 4.dp, top = 16.dp, bottom = 8.dp),
    )
}

/** A titled group of rows on a Material 3 surface container. */
@Composable
private fun StatsSection(title: String, content: @Composable ColumnScope.() -> Unit) {
    StatsTitle(title)
    Surface(
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(Modifier.padding(horizontal = 16.dp, vertical = 8.dp), content = content)
    }
}

/** One headline number. Label and value share a line; with a large system font they are stacked so neither gets squeezed. */
@Composable
private fun StatsMetric(label: String, value: String, emphasized: Boolean = false) {
    val cs = MaterialTheme.colorScheme
    val valueStyle = MaterialTheme.typography.titleSmall.merge(TabularNums)
    val valueColor = if (emphasized) cs.primary else cs.onSurface
    val labelStyle = MaterialTheme.typography.bodyMedium
    if (LocalDensity.current.fontScale > 1.15f) {
        Column(Modifier.fillMaxWidth().semantics(mergeDescendants = true) {}) {
            Text(label, style = labelStyle, color = cs.onSurfaceVariant)
            Text(value, style = valueStyle, color = valueColor)
        }
    } else {
        Row(Modifier.fillMaxWidth().semantics(mergeDescendants = true) {}, verticalAlignment = Alignment.CenterVertically) {
            Text(label, style = labelStyle, color = cs.onSurfaceVariant, modifier = Modifier.weight(1f))
            Spacer(Modifier.width(8.dp))
            Text(value, style = valueStyle, color = valueColor, maxLines = 1, softWrap = false)
        }
    }
}

/** The headline card: overall progress ring plus species caught, species fully completed and qualities collected. */
@Composable
private fun StatsOverview(stats: ShareStats) {
    val ratio = if (stats.qualitiesTotal == 0) 0f else stats.qualitiesCaught.toFloat() / stats.qualitiesTotal
    Surface(
        shape = MaterialTheme.shapes.extraLarge,
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Row(Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
            ProgressRing(
                ratio = ratio,
                percent = percentOf(stats.qualitiesCaught, stats.qualitiesTotal),
                tip = stringResource(R.string.stats_qualities, stats.qualitiesCaught, stats.qualitiesTotal),
                modifier = Modifier.size(80.dp),
            )
            Spacer(Modifier.width(16.dp))
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                StatsMetric(stringResource(R.string.stats_species_caught), "${stats.speciesAny} / ${stats.speciesTotal}")
                StatsMetric(stringResource(R.string.stats_species_complete), "${stats.speciesComplete} / ${stats.speciesTotal}")
                StatsMetric(
                    stringResource(R.string.stats_quality_collection),
                    "${stats.qualitiesCaught} / ${stats.qualitiesTotal}",
                    emphasized = true,
                )
            }
        }
    }
}

/** Collection stats sheet, counted in qualities: overall ring, progress per quality, by season / location, fish one quality short. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun StatsSheet(fishList: List<Fish>, done: Set<String>, onOpenFish: (Fish) -> Unit, onDismiss: () -> Unit) {
    val labels = rememberLabels()
    val stats = remember(fishList, done) { computeStats(fishList, done) }
    val ins = remember(fishList, done) { computeInsights(fishList, done) }
    val qualityColors = LocalQualityPalette.current.colors

    // One shared grid for all rows: the widest label and the widest "collected / total" text of any section.
    val countStyle = MaterialTheme.typography.labelLarge.merge(TabularNums)
    val labelWidth = rememberColumnWidth(
        (0 until QUALITY_COUNT).map { labels.quality(it) } +
            ins.bySeason.map { labels.season(it.id) } +
            ins.byLocation.map { labels.location(it.id) },
        MaterialTheme.typography.bodyMedium,
        max = 124.dp,
    )
    val countWidth = rememberColumnWidth(
        listOf("${stats.speciesTotal} / ${stats.speciesTotal}") +
            (ins.bySeason + ins.byLocation).map { "${it.total} / ${it.total}" },
        countStyle,
        max = 96.dp,
    )

    val sheetState = rememberAppModalBottomSheetState()
    val isExpanded = sheetState.currentValue == SheetValue.Expanded ||
        sheetState.targetValue == SheetValue.Expanded

    // Start half-expanded; the nested scroll gesture expands the sheet as the user reads further down.
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
    ) {
        Column(Modifier.fillMaxWidth().fillMaxHeight(APP_MODAL_BOTTOM_SHEET_HEIGHT_FRACTION)) {
            Column(
                Modifier.fillMaxWidth().weight(1f)
                    .verticalScroll(rememberScrollState()).padding(horizontal = 20.dp),
            ) {
                Text(stringResource(R.string.stats_title), style = MaterialTheme.typography.titleLarge)
                Spacer(Modifier.height(12.dp))
                // Half-expanded: the headline numbers and the five qualities. Everything below them is reached by scrolling.
                StatsOverview(stats)

                StatsSection(stringResource(R.string.stats_per_quality)) {
                    for (q in 0 until QUALITY_COUNT) {
                        StatsRow(labels.quality(q), stats.perQuality[q], stats.speciesTotal, labelWidth, countWidth, countStyle, qualityColors[q])
                    }
                }

                StatsSection(stringResource(R.string.stats_by_season)) {
                    ins.bySeason.forEach { StatsRow(labels.season(it.id), it.collected, it.total, labelWidth, countWidth, countStyle) }
                }
                StatsSection(stringResource(R.string.stats_by_location)) {
                    ins.byLocation.forEach { StatsRow(labels.location(it.id), it.collected, it.total, labelWidth, countWidth, countStyle) }
                }

                // Fully expanded only: fish that are one quality short of complete (tap one to open its detail).
                if (isExpanded && ins.nearComplete.isNotEmpty()) {
                    StatsSection(stringResource(R.string.stats_near)) {
                        ins.nearComplete.take(12).forEach { n ->
                            Row(
                                Modifier.fillMaxWidth()
                                    .clip(MaterialTheme.shapes.small)
                                    .clickable { onOpenFish(n.fish) }
                                    .padding(vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                FishImage(n.fish, displayQuality(n.fish, done), false, Modifier.size(40.dp))
                                Spacer(Modifier.width(12.dp))
                                Text(n.fish.name, style = MaterialTheme.typography.bodyLarge, modifier = Modifier.weight(1f))
                                Spacer(Modifier.width(8.dp))
                                Text(
                                    stringResource(R.string.stats_missing, labels.quality(n.missingQuality)),
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.primary,
                                )
                            }
                        }
                    }
                }

                Spacer(Modifier.height(24.dp).navigationBarsPadding())
            }
        }
    }
}
