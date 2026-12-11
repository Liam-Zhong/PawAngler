package org.chlzhong.pawangler

import androidx.activity.compose.PredictiveBackHandler
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animate
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.gestures.draggable
import androidx.compose.foundation.gestures.detectTapGestures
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
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.paneTitle
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.unit.Velocity
import androidx.compose.ui.unit.dp
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.updateTransition
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.geometry.lerp
import androidx.compose.ui.graphics.Outline
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.isSpecified
import kotlin.coroutines.cancellation.CancellationException
import kotlinx.coroutines.launch

// ---------------------------------------------------------------------------------------------
// Top sheet: a modal panel that opens with a Material container transform. The sheet's container
// grows out of the control that opened it (its bounds and corner shape) and, when dismissed by any
// route (scrim, handle, drag, Back), shrinks back into that same control.
// Content scrolling is kept separate from dismissal: only the bottom handle drags the sheet away.
// ---------------------------------------------------------------------------------------------

private val EmphasizedDecelerate = CubicBezierEasing(0.05f, 0.7f, 0.1f, 1f)
/** M3 standard easing: the collapsing container slows down as it lands on its control. */
private val StandardEasing = CubicBezierEasing(0.2f, 0f, 0f, 1f)
private const val ENTER_MS = 400
private const val EXIT_MS = 300
private const val SCRIM_ALPHA = 0.32f
private const val MAX_HEIGHT_FRACTION = 0.9f
private val SHEET_MAX_WIDTH = 640.dp
private val SHEET_BOTTOM_CORNER = 28.dp

/** The container fades in over the first part of the morph, so it seems to light up from the control itself. */
private const val CONTAINER_FADE_END = 0.2f
/** The panel's content appears only once the container is large enough to hold it (fade-through). */
private const val CONTENT_FADE_START = 0.35f

/** A deliberate handle drag must move this far before a fast flick can dismiss the sheet. */
private val MIN_FLING_DRAG = 56.dp
private val MIN_DISMISS_DRAG = 72.dp
private const val DISMISS_FRACTION = 0.34f
private val FLING_VELOCITY = 1000.dp

/**
 * Where a top sheet comes from and returns to: the opening control's [bounds] in root coordinates (as reported by
 * `boundsInRoot()`), the [corner] radius of its visible shape, and optionally its [visualSize] when the visible
 * shape is smaller than the measured touch target (an IconButton's 40dp state layer inside 48dp, a 32dp chip inside
 * 48dp). An unspecified dimension uses the measured one.
 */
@Immutable
internal data class SheetAnchor(
    val bounds: Rect,
    val corner: Dp,
    val visualSize: DpSize = DpSize.Unspecified,
) {
    companion object {
        /** Not measured yet (e.g. right after a configuration change): the sheet then grows from its own top centre. */
        val Unspecified = SheetAnchor(Rect.Zero, 0.dp)

        /** Material 3 IconButton: a 40dp circular state layer centred in the 48dp minimum touch target. */
        fun iconButton(bounds: Rect) = SheetAnchor(bounds, 20.dp, DpSize(40.dp, 40.dp))

        /** Material 3 chips: 32dp tall with the small (8dp) shape, centred in the 48dp minimum touch target. */
        fun chip(bounds: Rect) = SheetAnchor(bounds, 8.dp, DpSize(Dp.Unspecified, 32.dp))
    }
}

/**
 * A modal panel placed last inside a full-window Box. [anchor] is the control that opened it, in that Box's
 * coordinate space (the window root), so the panel grows from and collapses back into that control.
 */
@Composable
internal fun TopSheet(
    visible: Boolean,
    title: String,
    anchor: SheetAnchor,
    onDismiss: () -> Unit,
    content: @Composable ColumnScope.() -> Unit,
) {
    val cs = MaterialTheme.colorScheme
    val dismiss by rememberUpdatedState(onDismiss)
    // One progress value drives the whole container transform: 0 = folded into the control, 1 = fully open.
    // Reversing midway (e.g. tapping the scrim while it is still opening) continues smoothly from where it is.
    val transition = updateTransition(visible, label = "topSheet")
    val progress = transition.animateFloat(
        transitionSpec = {
            if (targetState) tween(ENTER_MS, easing = EmphasizedDecelerate) else tween(EXIT_MS, easing = StandardEasing)
        },
        label = "topSheetMorph",
    ) { open -> if (open) 1f else 0f }

    if (transition.currentState || transition.targetState) {
        Box(Modifier.fillMaxSize()) {
            val closeLabel = stringResource(R.string.cd_close_panel)
            Box(
                Modifier
                    .fillMaxSize()
                    .graphicsLayer { alpha = progress.value }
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
                anchor = anchor,
                progress = { progress.value },
                onDismiss = { dismiss() },
                content = content,
            )
        }
    }
}

private fun centeredRect(center: Offset, width: Float, height: Float) =
    Rect(center.x - width / 2f, center.y - height / 2f, center.x + width / 2f, center.y + height / 2f)

/**
 * The container outline during the transform: a rounded rectangle interpolated from the anchor's visible shape
 * ([from], in the sheet's local coordinates) to the sheet itself (square top, [toBottomCorner] at the bottom).
 */
private class ContainerMorphShape(
    private val from: Rect,
    private val fromCorner: Float,
    private val toBottomCorner: Float,
    private val fraction: Float,
) : Shape {
    override fun createOutline(size: Size, layoutDirection: LayoutDirection, density: Density): Outline {
        val r = lerp(from, Rect(Offset.Zero, size), fraction)
        val maxCorner = minOf(r.width, r.height) / 2f
        val top = (fromCorner * (1f - fraction)).coerceIn(0f, maxCorner)
        val bottom = (fromCorner + (toBottomCorner - fromCorner) * fraction).coerceIn(0f, maxCorner)
        return Outline.Rounded(
            RoundRect(
                rect = r,
                topLeft = CornerRadius(top),
                topRight = CornerRadius(top),
                bottomRight = CornerRadius(bottom),
                bottomLeft = CornerRadius(bottom),
            ),
        )
    }
}

@Composable
private fun TopSheetSurface(
    enabled: Boolean,
    title: String,
    anchor: SheetAnchor,
    progress: () -> Float,
    onDismiss: () -> Unit,
    content: @Composable ColumnScope.() -> Unit,
) {
    val cs = MaterialTheme.colorScheme
    val density = LocalDensity.current
    val scope = rememberCoroutineScope()
    val dismiss by rememberUpdatedState(onDismiss)

    // The sheet follows an intentional handle drag. Content itself is never interpreted as a close gesture.
    var dragOffset by remember { mutableFloatStateOf(0f) }
    var sheetHeight by remember { mutableIntStateOf(0) }
    var sheetWidth by remember { mutableIntStateOf(0) }
    // The host row's position in root coordinates. It carries no graphics layer, so (unlike the sheet itself) its
    // reported position never includes the drag / Back transforms; the sheet's own top-left is derived from it.
    var hostTopLeft by remember { mutableStateOf(Offset.Zero) }
    var hostWidth by remember { mutableIntStateOf(0) }
    val backProgress = remember { Animatable(0f) }
    val flingVelocity = with(density) { FLING_VELOCITY.toPx() }
    val minFlingDrag = with(density) { MIN_FLING_DRAG.toPx() }
    val minDismissDrag = with(density) { MIN_DISMISS_DRAG.toPx() }
    val backShift = with(density) { 24.dp.toPx() }
    val bottomCorner = with(density) { SHEET_BOTTOM_CORNER.toPx() }
    // The anchor's visible shape in px, still in root coordinates; converted to the sheet's own space per frame.
    val anchorRect = with(density) {
        val b = anchor.bounds
        if (b.isEmpty) {
            null
        } else {
            val w = if (anchor.visualSize.isSpecified && anchor.visualSize.width.isSpecified) {
                minOf(anchor.visualSize.width.toPx(), b.width)
            } else b.width
            val h = if (anchor.visualSize.isSpecified && anchor.visualSize.height.isSpecified) {
                minOf(anchor.visualSize.height.toPx(), b.height)
            } else b.height
            centeredRect(b.center, w, h)
        }
    }
    val anchorCorner = with(density) { anchor.corner.toPx() }
    val fallbackSize = with(density) { 48.dp.toPx() }

    val settle: suspend (Float) -> Unit = { velocity ->
        val distance = -dragOffset
        val threshold = maxOf(minDismissDrag, sheetHeight * DISMISS_FRACTION)
        val pushedFar = distance >= threshold
        val intentionalFling = distance >= minFlingDrag && velocity < -flingVelocity
        if (pushedFar || intentionalFling) {
            dismiss()
        } else if (dragOffset != 0f) {
            animate(dragOffset, 0f, animationSpec = spring(stiffness = Spring.StiffnessMediumLow)) { value, _ ->
                dragOffset = value
            }
        }
    }
    val dragState = rememberDraggableState { delta ->
        dragOffset = (dragOffset + delta).coerceIn(-sheetHeight.toFloat(), 0f)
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
                hostWidth = it.size.width
            },
        contentAlignment = Alignment.TopCenter,
    ) {
        Surface(
            modifier = Modifier
                .widthIn(max = SHEET_MAX_WIDTH)
                .fillMaxWidth()
                .heightIn(max = maxHeight * MAX_HEIGHT_FRACTION)
                .onSizeChanged {
                    sheetHeight = it.height
                    sheetWidth = it.width
                }
                .graphicsLayer {
                    val t = progress()
                    val back = backProgress.value
                    // Handle-drag and predictive-Back offsets fade out as the sheet folds up, so the container
                    // lands exactly on the control instead of wherever the gesture left it.
                    translationY = (dragOffset - back * backShift) * t
                    val scale = 1f - 0.05f * back * t
                    scaleX = scale
                    scaleY = scale
                    transformOrigin = TransformOrigin(0.5f, 0f)
                    alpha = (t / CONTAINER_FADE_END).coerceIn(0f, 1f)
                    // The sheet is top-centred in its host (contentAlignment = TopCenter).
                    val sheetTopLeft = Offset(hostTopLeft.x + (hostWidth - sheetWidth) / 2f, hostTopLeft.y)
                    val from = anchorRect?.translate(-sheetTopLeft)
                        ?: centeredRect(Offset(size.width / 2f, fallbackSize / 2f), fallbackSize, fallbackSize)
                    shape = ContainerMorphShape(
                        from = from,
                        fromCorner = if (anchorRect != null) anchorCorner else fallbackSize / 2f,
                        toBottomCorner = bottomCorner,
                        fraction = t,
                    )
                    clip = true
                }
                .semantics { paneTitle = title },
            shape = RoundedCornerShape(bottomStart = SHEET_BOTTOM_CORNER, bottomEnd = SHEET_BOTTOM_CORNER),
            color = cs.surfaceContainerLow,
        ) {
            Column(
                Modifier
                    .windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Top))
                    .graphicsLayer {
                        alpha = ((progress() - CONTENT_FADE_START) / (1f - CONTENT_FADE_START)).coerceIn(0f, 1f)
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
