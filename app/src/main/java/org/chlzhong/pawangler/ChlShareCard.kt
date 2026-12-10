package org.chlzhong.pawangler

import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Typeface
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.core.content.FileProvider
import java.io.File
import java.text.DateFormat
import java.util.Date
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/** Colors used by the share card (taken from the current theme, so it matches light / dark / dynamic color). */
data class ShareColors(
    val background: Int,
    val header: Int,
    val onHeader: Int,
    val card: Int,
    val stroke: Int,
    val text: Int,
    val accent: Int,
    /** One color per quality: the [QualityColors.color] role of the current theme (text-level contrast on [card]). */
    val quality: List<Int>,
)

private fun paint(size: Float, color: Int, bold: Boolean, align: Paint.Align) =
    Paint(Paint.ANTI_ALIAS_FLAG).apply {
        textSize = size
        this.color = color
        textAlign = align
        typeface = if (bold) Typeface.DEFAULT_BOLD else Typeface.DEFAULT
    }

private fun Canvas.text(
    s: String, x: Float, y: Float, size: Float, color: Int,
    bold: Boolean = false, align: Paint.Align = Paint.Align.LEFT,
) = drawText(s, x, y, paint(size, color, bold, align))

private fun Canvas.box(l: Float, t: Float, r: Float, b: Float, cols: ShareColors) {
    drawRoundRect(RectF(l, t, r, b), 36f, 36f, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = cols.card })
    drawRoundRect(RectF(l, t, r, b), 36f, 36f, Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = cols.stroke; style = Paint.Style.STROKE; strokeWidth = 4f
    })
}

private fun Canvas.bar(l: Float, t: Float, r: Float, b: Float, ratio: Float, fill: Int, trackColor: Int) {
    val track = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = trackColor; alpha = 40 }
    drawRoundRect(RectF(l, t, r, b), (b - t) / 2, (b - t) / 2, track)
    if (ratio > 0f) {
        val w = (r - l) * ratio.coerceIn(0f, 1f)
        drawRoundRect(RectF(l, t, l + maxOf(w, b - t), b), (b - t) / 2, (b - t) / 2,
            Paint(Paint.ANTI_ALIAS_FLAG).apply { color = fill })
    }
}

private fun loadBundledBitmap(ctx: Context, id: String, q: Int): Bitmap? = try {
    ctx.assets.open("fish_images/${id}_${QUALITY_IDS[q]}.webp").use { BitmapFactory.decodeStream(it) }
} catch (e: Exception) {
    null
}

/** Draws a 1080×1500 share card straight onto an Android Canvas. All text comes from string resources (current language). */
fun renderShareCard(ctx: Context, fishList: List<Fish>, done: Set<String>, cols: ShareColors): Bitmap {
    val w = 1080
    val h = 1500
    val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
    val c = Canvas(bmp)
    val st = computeStats(fishList, done)
    val labels = Labels(ctx)
    val locale = ctx.resources.configuration.locales[0]
    c.drawColor(cols.background)

    // Header
    c.drawRect(0f, 0f, w.toFloat(), 230f, Paint().apply { color = cols.header })
    c.text(ctx.getString(R.string.app_full_name), 60f, 112f, 62f, cols.onHeader, true)
    c.text(ctx.getString(R.string.share_subtitle), 60f, 180f, 36f, cols.onHeader)
    c.text(DateFormat.getDateInstance(DateFormat.MEDIUM, locale).format(Date()),
        w - 60f, 180f, 32f, cols.onHeader, align = Paint.Align.RIGHT)

    // Card 1: overall progress
    c.box(40f, 270f, 1040f, 640f, cols)
    c.text(ctx.getString(R.string.share_caught), 80f, 340f, 38f, cols.text)
    val big = "${st.qualitiesCaught}"
    c.text(big, 80f, 490f, 150f, cols.text, true)
    val bigW = paint(150f, cols.text, true, Paint.Align.LEFT).measureText(big)
    c.text(ctx.getString(R.string.share_total, st.qualitiesTotal), 80f + bigW + 24f, 490f, 48f, cols.text)
    val ratio = if (st.qualitiesTotal == 0) 0f else st.qualitiesCaught.toFloat() / st.qualitiesTotal
    c.text("${(ratio * 100).toInt()}%", 1000f, 340f, 56f, cols.accent, true, Paint.Align.RIGHT)
    c.bar(80f, 530f, 1000f, 556f, ratio, cols.accent, cols.text)
    c.text(ctx.getString(R.string.share_complete_line, st.speciesComplete, st.speciesTotal, st.speciesAny), 80f, 612f, 34f, cols.text)

    // Card 2: per quality
    c.box(40f, 670f, 1040f, 1030f, cols)
    c.text(ctx.getString(R.string.share_by_quality), 80f, 730f, 38f, cols.text)
    for (i in 0 until QUALITY_COUNT) {
        val y = 795f + i * 50f
        val col = cols.quality[i]
        c.drawCircle(100f, y - 12f, 14f, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = col })
        c.text(labels.quality(i), 135f, y, 32f, cols.text)
        val r = if (st.speciesTotal == 0) 0f else st.perQuality[i].toFloat() / st.speciesTotal
        c.bar(330f, y - 26f, 870f, y - 4f, r, col, cols.text)
        c.text("${st.perQuality[i]}/${st.speciesTotal}", 1000f, y, 32f, cols.text, align = Paint.Align.RIGHT)
    }

    // Card 3: the collected fish with the highest fight level
    c.box(40f, 1060f, 1040f, 1420f, cols)
    c.text(ctx.getString(R.string.share_top), 80f, 1120f, 38f, cols.text)
    val top = st.top
    if (top == null) {
        c.text(ctx.getString(R.string.share_none), w / 2f, 1280f, 44f, cols.text, align = Paint.Align.CENTER)
    } else {
        val dst = RectF(80f, 1150f, 320f, 1390f)
        val img = loadBundledBitmap(ctx, top.fish.id, top.quality)
        if (img != null) {
            val s = minOf(dst.width() / img.width, dst.height() / img.height)
            val iw = img.width * s
            val ih = img.height * s
            val d = RectF(dst.centerX() - iw / 2, dst.centerY() - ih / 2, dst.centerX() + iw / 2, dst.centerY() + ih / 2)
            c.drawBitmap(img, null, d, Paint(Paint.FILTER_BITMAP_FLAG))
        } else {
            c.text(ctx.getString(R.string.share_no_image), dst.centerX(), dst.centerY(), 28f, cols.text, align = Paint.Align.CENTER)
        }
        c.text(top.fish.name, 360f, 1235f, 60f, cols.text, true)
        c.text(ctx.getString(R.string.share_fight, top.fish.fight), 360f, 1298f, 38f, cols.text)
        val bestLabel = ctx.getString(R.string.share_best_quality)
        c.text(bestLabel, 360f, 1356f, 38f, cols.text)
        val lw = paint(38f, cols.text, false, Paint.Align.LEFT).measureText(bestLabel)
        c.text(labels.quality(top.quality), 360f + lw, 1356f, 38f, cols.quality[top.quality], true)
    }

    c.text(ctx.getString(R.string.share_footer), w / 2f, 1468f, 28f, cols.text, align = Paint.Align.CENTER)
    return bmp
}

/** Writes the card to a cache file and builds the share Intent (does disk IO, call it off the main thread). */
fun createShareIntent(ctx: Context, bmp: Bitmap): Intent {
    val dir = File(ctx.cacheDir, "shared").apply { mkdirs() }
    val f = File(dir, "pawangler_card.png")
    f.outputStream().use { bmp.compress(Bitmap.CompressFormat.PNG, 100, it) }
    val uri = FileProvider.getUriForFile(ctx, "${ctx.packageName}.fileprovider", f)
    val send = Intent(Intent.ACTION_SEND).apply {
        type = "image/png"
        putExtra(Intent.EXTRA_STREAM, uri)
        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
    }
    return Intent.createChooser(send, ctx.getString(R.string.share_chooser))
}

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
        quality = LocalQualityColors.current.map { it.color.toArgb() },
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
