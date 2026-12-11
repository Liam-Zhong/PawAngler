package org.chlzhong.pawangler

import android.os.Build
import androidx.activity.compose.PredictiveBackHandler
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animate
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.draggable
import androidx.compose.foundation.gestures.rememberDraggableState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.geometry.lerp
import androidx.compose.ui.graphics.BlurEffect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Outline
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.TileMode
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.isSpecified
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.paneTitle
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import kotlin.coroutines.cancellation.CancellationException
import kotlinx.coroutines.launch

// ---------------------------------------------------------------------------------------------
// Top sheet motion, the whole algorithm:
//   one spring-driven progress p (0 = folded, 1 = open); the container is a rounded rectangle
//   interpolated from a start rect to the sheet's own bounds, and everything else (scrim, backdrop
//   blur, shadow, colour, content fade) is a plain function of p, evaluated in the draw phase only.
// Two start rects:
//   - with an anchor (stats): the tapped control's rectangle, so the panel bursts out of the spot that
//     lit up under the finger and folds back into it;
//   - without one (filter menu): a zero-height strip at the sheet's top edge, so the panel unrolls from
//     under the top bar like a menu and rolls back up.
// A spring (not a fixed-length tween) keeps re-targeting smooth: tap again mid-way and it turns round
// with its current velocity. Content scrolling is kept separate from dismissal: only the handle drags.
// ---------------------------------------------------------------------------------------------

/** M3 default spatial spring: fast, with a barely visible settle. */
private val OpenSpring = spring<Float>(dampingRatio = 0.9f, stiffness = 700f)
/** Critically damped on the way back, so the container lands on its source without overshooting past it. */
private val CloseSpring = spring<Float>(dampingRatio = 1f, stiffness = 1000f)

private const val SCRIM_ALPHA = 0.32f
private const val MAX_HEIGHT_FRACTION = 0.9f
private val SHEET_MAX_WIDTH = 640.dp
private val SHEET_BOTTOM_CORNER = 28.dp
private val SHEET_SHADOW = 6.dp
private val BACKDROP_BLUR = 12.dp

/** The container fades in over the first part of the motion, so it seems to light up out of its source. */
private const val CONTAINER_FADE_END = 0.15f
/** The panel's content appears only once the container is large enough to hold it (fade-through). */
private const val CONTENT_FADE_START = 0.4f

/** A deliberate handle drag must move this far before a fast flick can dismiss the sheet. */
private val MIN_FLING_DRAG = 56.dp
private val MIN_DISMISS_DRAG = 72.dp
private const val DISMISS_FRACTION = 0.34f
private val FLING_VELOCITY = 1000.dp

/**
 * The progress of one top sheet, hoisted so the screen behind can blur with it.
 * Read [fraction] only inside draw / graphicsLayer blocks: it changes every frame.
 */
@Stable
internal class SheetMotion(open: Boolean) {
    val progress = Animatable(if (open) 1f else 0f)
    val fraction: Float get() = progress.value.coerceIn(0f, 1f)
}

/**
 * Where a bursting sheet comes from and returns to: the control's [bounds] in root coordinates, the [corner] of its
 * rectangle and the [color] it shows while pressed (the container starts in that colour, so the lit spot becomes the panel).
 */
@Immutable
internal data class SheetAnchor(val bounds: Rect, val corner: Dp, val color: Color) {
    companion object {
        val Unspecified = SheetAnchor(Rect.Zero, 0.dp, Color.Unspecified)
    }
}

/**
 * The latest layout position of a control, written on every layout pass without triggering recomposition (a scrolling
 * top bar moves every frame). Copy it into state when a sheet opens.
 */
internal class LayoutProbe<T>(var value: T)

/** Blurs (Android 12+) the content behind an open sheet, in step with it. Below Android 12 the scrim alone dims it. */
internal fun Modifier.sheetBackdrop(motion: SheetMotion): Modifier = graphicsLayer {
    val r = BACKDROP_BLUR.toPx() * motion.fraction
    renderEffect = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && r >= 0.5f) BlurEffect(r, r, TileMode.Clamp) else null
}

/**
 * A modal panel placed last inside a full-window Box. With an [anchor] it bursts out of that control and covers the top
 * bar; without one it unrolls downward from [top] (the top bar's bottom edge), leaving the bar above it usable.
 */
@Composable
internal fun TopSheet(
    visible: Boolean,
    title: String,
    motion: SheetMotion,
    onDismiss: () -> Unit,
    anchor: SheetAnchor? = null,
    top: Dp = 0.dp,
    content: @Composable ColumnScope.() -> Unit,
) {
    val cs = MaterialTheme.colorScheme
    val dismiss by rememberUpdatedState(onDismiss)
    LaunchedEffect(visible) {
        motion.progress.animateTo(if (visible) 1f else 0f, if (visible) OpenSpring else CloseSpring)
    }
    val showing by remember(motion) { derivedStateOf { motion.progress.value > 0f } }
    if (!visible && !showing) return

    Box(Modifier.fillMaxSize().padding(top = top)) {
        val closeLabel = stringResource(R.string.cd_close_panel)
        Box(
            Modifier
                .fillMaxSize()
                .graphicsLayer { alpha = motion.fraction }
                .background(cs.scrim.copy(alpha = SCRIM_ALPHA))
                .pointerInput(Unit) { detectTapGestures { dismiss() } }
                .semantics {
                    contentDescription = closeLabel
                    onClick(label = closeLabel) { dismiss(); true }
                },
        )
        TopSheetSurface(
            enabled = visible,
            title = title,
            motion = motion,
            anchor = anchor?.takeUnless { it.bounds.isEmpty },
            insetTop = top == 0.dp,
            onDismiss = { dismiss() },
            content = content,
        )
    }
}

/** The container outline: a rounded rectangle from [start] (sheet-local) to the full sheet; square top, round bottom. */
private class MorphShape(
    private val start: Rect,
    private val startCorner: Float,
    private val endCorner: Float,
    private val fraction: Float,
) : Shape {
    override fun createOutline(size: Size, layoutDirection: LayoutDirection, density: Density): Outline {
        val t = fraction.coerceIn(0f, 1f)
        val r = lerp(start, Rect(Offset.Zero, size), t)
        val max = minOf(r.width, r.height) / 2f
        val topCorner = CornerRadius((startCorner * (1f - t)).coerceIn(0f, max))
        val bottomCorner = CornerRadius((startCorner + (endCorner - startCorner) * t).coerceIn(0f, max))
        return Outline.Rounded(RoundRect(r, topCorner, topCorner, bottomCorner, bottomCorner))
    }
}

@Composable
private fun TopSheetSurface(
    enabled: Boolean,
    title: String,
    motion: SheetMotion,
    anchor: SheetAnchor?,
    insetTop: Boolean,
    onDismiss: () -> Unit,
    content: @Composable ColumnScope.() -> Unit,
) {
    val cs = MaterialTheme.colorScheme
    val density = LocalDensity.current
    val scope = rememberCoroutineScope()
    val dismiss by rememberUpdatedState(onDismiss)

    // The sheet follows an intentional handle drag. Content itself is never interpreted as a close gesture.
    var dragOffset by remember { mutableFloatStateOf(0f) }
    var sheetSize by remember { mutableStateOf(IntSize.Zero) }
    // The host's position in root coordinates. The host has no graphics layer, so (unlike the sheet) its position never
    // includes the drag / Back transforms; the sheet is top-centred in it.
    var hostTopLeft by remember { mutableStateOf(Offset.Zero) }
    var hostWidth by remember { mutableFloatStateOf(0f) }
    val backProgress = remember { Animatable(0f) }
    val flingVelocity = with(density) { FLING_VELOCITY.toPx() }
    val minFlingDrag = with(density) { MIN_FLING_DRAG.toPx() }
    val minDismissDrag = with(density) { MIN_DISMISS_DRAG.toPx() }
    val backShift = with(density) { 24.dp.toPx() }
    val endCorner = with(density) { SHEET_BOTTOM_CORNER.toPx() }
    val startCorner = with(density) { anchor?.corner?.toPx() ?: 0f }
    val endColor = cs.surfaceContainerLow
    val startColor = anchor?.color?.takeIf { it.isSpecified } ?: endColor

    val settle: suspend (Float) -> Unit = { velocity ->
        val distance = -dragOffset
        val threshold = maxOf(minDismissDrag, sheetSize.height * DISMISS_FRACTION)
        if (distance >= threshold || (distance >= minFlingDrag && velocity < -flingVelocity)) {
            dismiss()
        } else if (dragOffset != 0f) {
            animate(dragOffset, 0f, animationSpec = spring(stiffness = Spring.StiffnessMediumLow)) { value, _ ->
                dragOffset = value
            }
        }
    }
    val dragState = rememberDraggableState { delta ->
        dragOffset = (dragOffset + delta).coerceIn(-sheetSize.height.toFloat(), 0f)
    }

    PredictiveBackHandler(enabled = enabled) { backEvents ->
        try {
            backEvents.collect { event -> backProgress.snapTo(event.progress) }
            dismiss()
        } catch (e: CancellationException) {
            scope.launch { backProgress.animateTo(0f) }
            throw e
        }
    }

    BoxWithConstraints(
        Modifier
            .fillMaxWidth()
            .windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Horizontal))
            .onGloballyPositioned {
                hostTopLeft = it.positionInRoot()
                hostWidth = it.size.width.toFloat()
            },
        contentAlignment = Alignment.TopCenter,
    ) {
        Surface(
            modifier = Modifier
                .widthIn(max = SHEET_MAX_WIDTH)
                .fillMaxWidth()
                .heightIn(max = maxHeight * MAX_HEIGHT_FRACTION)
                .onSizeChanged { sheetSize = it }
                .graphicsLayer {
                    val p = motion.progress.value
                    val f = p.coerceIn(0f, 1f)
                    val back = backProgress.value
                    // Drag / predictive-Back offsets shrink with p, so the container always lands exactly on its source.
                    translationY = (dragOffset - back * backShift) * f
                    val s = 1f - 0.05f * back * f
                    scaleX = s
                    scaleY = s
                    transformOrigin = TransformOrigin(0.5f, 0f)
                    alpha = (p / CONTAINER_FADE_END).coerceIn(0f, 1f)
                    shadowElevation = SHEET_SHADOW.toPx() * f
                    val start = anchor?.bounds
                        ?.translate(-(hostTopLeft.x + (hostWidth - sheetSize.width) / 2f), -hostTopLeft.y)
                        ?: Rect(0f, 0f, size.width, 0f)
                    shape = MorphShape(start, startCorner, endCorner, p)
                    clip = true
                }
                // The container colour, drawn inside the clip: the anchor's pressed colour turning into the sheet's.
                .drawBehind { drawRect(lerp(startColor, endColor, motion.fraction)) }
                .semantics { paneTitle = title },
            color = Color.Transparent,
            contentColor = cs.onSurface,
        ) {
            Column(
                Modifier
                    .then(if (insetTop) Modifier.windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Top)) else Modifier)
                    .graphicsLayer {
                        alpha = ((motion.progress.value - CONTENT_FADE_START) / (1f - CONTENT_FADE_START)).coerceIn(0f, 1f)
                    }
                    .animateContentSize(spring(stiffness = Spring.StiffnessMediumLow)),
            ) {
                content()
                DragHandle(
                    onClose = { dismiss() },
                    modifier = Modifier.draggable(
                        state = dragState,
                        orientation = Orientation.Vertical,
                        onDragStopped = { velocity -> scope.launch { settle(velocity) } },
                    ),
                )
            }
        }
    }
}

/** The bottom handle is the intentional drag target; scrolling filter content never closes the panel. */
@Composable
private fun DragHandle(onClose: () -> Unit, modifier: Modifier = Modifier) {
    val cs = MaterialTheme.colorScheme
    val handleLabel = stringResource(R.string.cd_drag_handle)
    val closeLabel = stringResource(R.string.cd_close_panel)
    Box(
        modifier
            .fillMaxWidth()
            .height(36.dp)
            .semantics {
                contentDescription = handleLabel
                onClick(label = closeLabel) { onClose(); true }
            },
        contentAlignment = Alignment.Center,
    ) {
        Box(
            Modifier
                .size(width = 32.dp, height = 4.dp)
                .background(cs.onSurfaceVariant.copy(alpha = 0.4f), CircleShape),
        )
    }
}
