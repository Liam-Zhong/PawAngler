package org.chlzhong.pawangler

import androidx.activity.compose.PredictiveBackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animate
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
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
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.paneTitle
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.unit.Velocity
import androidx.compose.ui.unit.dp
import kotlin.coroutines.cancellation.CancellationException
import kotlinx.coroutines.launch

// ---------------------------------------------------------------------------------------------
// Top sheet: a modal panel whose entrance and exit are anchored to the control that opened it.
// Content scrolling is kept separate from dismissal: only the bottom handle drags the sheet away.
// ---------------------------------------------------------------------------------------------

private val EmphasizedDecelerate = CubicBezierEasing(0.05f, 0.7f, 0.1f, 1f)
private val EmphasizedAccelerate = CubicBezierEasing(0.3f, 0f, 0.8f, 0.15f)
private const val ENTER_MS = 360
private const val EXIT_MS = 220
private const val SCRIM_ALPHA = 0.32f
private const val MAX_HEIGHT_FRACTION = 0.9f
private val SHEET_MAX_WIDTH = 640.dp

/** A deliberate handle drag must move this far before a fast flick can dismiss the sheet. */
private val MIN_FLING_DRAG = 56.dp
private val MIN_DISMISS_DRAG = 72.dp
private const val DISMISS_FRACTION = 0.34f
private val FLING_VELOCITY = 1000.dp

/**
 * A modal panel placed last inside a full-window Box. [origin] is the click point in that Box's
 * coordinate space, so the panel grows from and returns to the control that opened it.
 */
@Composable
internal fun TopSheet(
    visible: Boolean,
    title: String,
    origin: Offset,
    onDismiss: () -> Unit,
    content: @Composable ColumnScope.() -> Unit,
) {
    val cs = MaterialTheme.colorScheme
    val dismiss by rememberUpdatedState(onDismiss)
    BoxWithConstraints(Modifier.fillMaxSize()) {
        val pivot = TransformOrigin(
            (origin.x / with(LocalDensity.current) { maxWidth.toPx() }).coerceIn(0f, 1f),
            (origin.y / with(LocalDensity.current) { maxHeight.toPx() }).coerceIn(0f, 1f),
        )
        AnimatedVisibility(
            visible = visible,
            modifier = Modifier.fillMaxSize(),
            enter = fadeIn(tween(ENTER_MS)),
            exit = fadeOut(tween(EXIT_MS)),
        ) {
            val closeLabel = stringResource(R.string.cd_close_panel)
            Box(
                Modifier
                    .fillMaxSize()
                    .background(cs.scrim.copy(alpha = SCRIM_ALPHA))
                    .pointerInput(Unit) { detectTapGestures { dismiss() } }
                    .semantics {
                        contentDescription = closeLabel
                        onClick(label = closeLabel) { dismiss(); true }
                    },
            )
        }
        AnimatedVisibility(
            visible = visible,
            modifier = Modifier.fillMaxSize(),
            enter = fadeIn(tween(ENTER_MS)) + scaleIn(
                animationSpec = tween(ENTER_MS, easing = EmphasizedDecelerate),
                initialScale = 0.82f,
                transformOrigin = pivot,
            ),
            exit = fadeOut(tween(EXIT_MS)) + scaleOut(
                animationSpec = tween(EXIT_MS, easing = EmphasizedAccelerate),
                targetScale = 0.82f,
                transformOrigin = pivot,
            ),
        ) {
            TopSheetSurface(enabled = visible, title = title, onDismiss = { dismiss() }, content = content)
        }
    }
}

@Composable
private fun TopSheetSurface(
    enabled: Boolean,
    title: String,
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
    val backProgress = remember { Animatable(0f) }
    val flingVelocity = with(density) { FLING_VELOCITY.toPx() }
    val minFlingDrag = with(density) { MIN_FLING_DRAG.toPx() }
    val minDismissDrag = with(density) { MIN_DISMISS_DRAG.toPx() }
    val backShift = with(density) { 24.dp.toPx() }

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

    PredictiveBackHandler(enabled = enabled) { progress ->
        try {
            progress.collect { event -> backProgress.snapTo(event.progress) }
            dismiss()
        } catch (e: CancellationException) {
            scope.launch { backProgress.animateTo(0f) }
            throw e
        }
    }

    BoxWithConstraints(
        Modifier.fillMaxWidth().windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Horizontal)),
        contentAlignment = Alignment.TopCenter,
    ) {
        Surface(
            modifier = Modifier
                .widthIn(max = SHEET_MAX_WIDTH)
                .fillMaxWidth()
                .heightIn(max = maxHeight * MAX_HEIGHT_FRACTION)
                .onSizeChanged { sheetHeight = it.height }
                .graphicsLayer {
                    val p = backProgress.value
                    translationY = dragOffset - p * backShift
                    val scale = 1f - 0.05f * p
                    scaleX = scale
                    scaleY = scale
                    transformOrigin = TransformOrigin(0.5f, 0f)
                }
                .semantics { paneTitle = title },
            shape = RoundedCornerShape(bottomStart = 28.dp, bottomEnd = 28.dp),
            color = cs.surfaceContainerLow,
        ) {
            Column(
                Modifier
                    .windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Top))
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
