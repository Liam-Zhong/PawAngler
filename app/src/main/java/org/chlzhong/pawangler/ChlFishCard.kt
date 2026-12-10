package org.chlzhong.pawangler

import androidx.annotation.DrawableRes
import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ColorMatrix
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage

/** A monochrome condition icon (res/drawable/ic_*), tinted with [tint]. */
@Composable
fun ConditionIcon(@DrawableRes res: Int, modifier: Modifier = Modifier, size: Dp = 20.dp, tint: Color = MaterialTheme.colorScheme.primary) {
    Icon(painterResource(res), contentDescription = null, tint = tint, modifier = modifier.size(size))
}

private val GrayFilter = ColorFilter.colorMatrix(ColorMatrix().apply { setToSaturation(0f) })

/**
 * Fish picture from the bundled assets. Incomplete fish are shown gray when [colored] is false.
 *
 * There is deliberately no placeholder: while loading, if the file is missing, or if decoding fails, nothing is drawn
 * (the slot keeps its size so the layout does not jump). The old drawn-fish placeholder cost a Canvas per card
 * and a SubcomposeLayout per image, which is what made fast scrolling stutter.
 */
@Composable
fun FishImage(fish: Fish, quality: Int, colored: Boolean, modifier: Modifier = Modifier) {
    val model = remember(fish.id, quality) { fishImageModel(fish.id, quality) }
    if (model == null) {
        Spacer(modifier)
        return
    }
    AsyncImage(
        model = model,
        contentDescription = null,
        modifier = modifier,
        contentScale = ContentScale.Fit,
        colorFilter = if (colored) null else GrayFilter,
        alpha = if (colored) 1f else 0.8f,
    )
}

/**
 * Collected: a dot filled with the quality's bright collection color ([QualityColors.fill]); not collected: a hollow ring in the
 * theme's outline color (3:1 on the card). Filled vs. hollow tells them apart without relying on color, and the card's
 * description reads out the count.
 */
@Composable
fun QualityDots(mask: Int, size: Dp = 8.dp) {
    val gray = MaterialTheme.colorScheme.outline
    val colors = LocalQualityColors.current
    Row(horizontalArrangement = Arrangement.spacedBy(3.dp)) {
        for (q in 0 until QUALITY_COUNT) {
            val on = mask and (1 shl q) != 0
            Box(
                Modifier.size(size).clip(CircleShape)
                    .then(
                        if (on) Modifier.background(colors[q].fill)
                        else Modifier.border(1.dp, gray, CircleShape)
                    )
            )
        }
    }
}

/**
 * One grid card. It only receives this fish's own progress [mask], so collecting a quality recomposes
 * just that card instead of every visible one.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FishCard(
    fish: Fish,
    mask: Int,
    starred: Boolean,
    showDots: Boolean,
    grayscale: Boolean,
    onClick: () -> Unit,
) {
    val cs = MaterialTheme.colorScheme
    val complete = mask == FULL_MASK
    val container by animateColorAsState(
        targetValue = if (complete) cs.primaryContainer else cs.surfaceContainer,
        label = "cardContainer",
    )
    val content = if (complete) cs.onPrimaryContainer else cs.onSurfaceVariant
    val description = stringResource(R.string.fish_cd, fish.name, maskCount(mask), QUALITY_COUNT) +
        (if (complete) stringResource(R.string.fish_cd_complete) else "") +
        (if (starred) stringResource(R.string.fish_cd_starred) else "")

    Box {
        Card(
            onClick = onClick,
            shape = MaterialTheme.shapes.medium,
            colors = CardDefaults.cardColors(containerColor = container, contentColor = content),
            modifier = Modifier.semantics(mergeDescendants = true) {
                contentDescription = description
                role = Role.Button
            },
        ) {
            Column(
                Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 10.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                FishImage(fish, maskTopQuality(mask), complete || !grayscale, Modifier.fillMaxWidth().aspectRatio(1f))
                Spacer(Modifier.height(4.dp))
                Text(
                    fish.name,
                    style = MaterialTheme.typography.labelLarge,
                    minLines = 2,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    textAlign = TextAlign.Center,
                )
                if (showDots) {
                    Spacer(Modifier.height(6.dp))
                    QualityDots(mask)
                }
            }
        }
        // Decorative overlays (the card's own description already says "complete" / "followed").
        if (complete) {
            Icon(
                Icons.Filled.CheckCircle,
                contentDescription = null,
                tint = cs.primary,
                modifier = Modifier.align(Alignment.TopStart).padding(6.dp).size(18.dp),
            )
        }
        if (starred) {
            Icon(
                Icons.Filled.Star,
                contentDescription = null,
                tint = cs.primary,
                modifier = Modifier.align(Alignment.TopEnd).padding(6.dp).size(18.dp),
            )
        }
    }
}
