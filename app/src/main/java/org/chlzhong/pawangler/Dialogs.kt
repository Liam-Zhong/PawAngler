package org.chlzhong.pawangler

import android.graphics.Bitmap
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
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
            val stroke = 12.dp.toPx()
            val d = size.minDimension - stroke
            val topLeft = Offset(stroke / 2, stroke / 2)
            drawArc(cs.surfaceContainerHighest, -90f, 360f, false, topLeft, Size(d, d), style = Stroke(stroke, cap = StrokeCap.Round))
            if (animated > 0f) {
                drawArc(cs.primary, -90f, 360f * animated, false, topLeft, Size(d, d), style = Stroke(stroke, cap = StrokeCap.Round))
            }
        }
        PercentTip(percent, tip, style = MaterialTheme.typography.titleLarge)
    }
}

/** One progress row: label, bar, and only the percentage; the exact "value / total" is in the tap tip. */
@Composable
private fun StatsRow(label: String, value: Int, total: Int, color: Color? = null) {
    val ratio = if (total == 0) 0f else value.toFloat() / total
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Text(label, style = MaterialTheme.typography.bodyMedium, maxLines = 1, modifier = Modifier.width(76.dp))
        LinearProgressIndicator(
            progress = { ratio },
            color = color ?: MaterialTheme.colorScheme.primary,
            modifier = Modifier.weight(1f).padding(end = 4.dp).height(8.dp).clip(RoundedCornerShape(4.dp)),
        )
        PercentTip(percentOf(value, total), "$value / $total", Modifier.width(64.dp))
    }
}

@Composable
private fun StatsTitle(text: String) {
    Text(
        text,
        style = MaterialTheme.typography.titleSmall,
        color = MaterialTheme.colorScheme.primary,
        modifier = Modifier.padding(top = 12.dp, bottom = 4.dp),
    )
}

/** Collection stats sheet, counted in qualities: overall ring, progress per quality, by season / location, fish one quality short. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun StatsSheet(fishList: List<Fish>, done: Set<String>, onOpenFish: (Fish) -> Unit, onDismiss: () -> Unit) {
    val labels = rememberLabels()
    val stats = remember(fishList, done) { computeStats(fishList, done) }
    val ins = remember(fishList, done) { computeInsights(fishList, done) }
    val ratio = if (stats.qualitiesTotal == 0) 0f else stats.qualitiesCaught.toFloat() / stats.qualitiesTotal
    val qualityColors = LocalQualityPalette.current.colors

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
                Row(verticalAlignment = Alignment.CenterVertically) {
                    // Everything on this page counts qualities (not species), and shows only percentages until you tap one.
                    ProgressRing(
                        ratio = ratio,
                        percent = percentOf(stats.qualitiesCaught, stats.qualitiesTotal),
                        tip = stringResource(R.string.stats_qualities, stats.qualitiesCaught, stats.qualitiesTotal),
                        modifier = Modifier.size(96.dp),
                    )
                    Spacer(Modifier.width(20.dp))
                    Text(
                        stringResource(R.string.stats_tap_hint),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.weight(1f),
                    )
                }

                StatsTitle(stringResource(R.string.stats_per_quality))
                for (q in 0 until QUALITY_COUNT) {
                    StatsRow(labels.quality(q), stats.perQuality[q], stats.speciesTotal, qualityColors[q])
                }

                StatsTitle(stringResource(R.string.stats_by_season))
                ins.bySeason.forEach { StatsRow(labels.season(it.id), it.collected, it.total) }
                StatsTitle(stringResource(R.string.stats_by_location))
                ins.byLocation.forEach { StatsRow(labels.location(it.id), it.collected, it.total) }

                if (isExpanded) {
                    if (ins.nearComplete.isNotEmpty()) {
                        StatsTitle(stringResource(R.string.stats_near))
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
