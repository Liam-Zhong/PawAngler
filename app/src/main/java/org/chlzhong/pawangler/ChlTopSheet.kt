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
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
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
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.paneTitle
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Velocity
import androidx.compose.ui.unit.dp
import kotlin.coroutines.cancellation.CancellationException
import kotlinx.coroutines.launch

// ---------------------------------------------------------------------------------------------
// Top sheet: the modal panel that drops down from the top edge (collection stats, filters).
//
// Material 3 has no top-sheet component, so this one mirrors the modal bottom sheet exactly, upside down:
//   * a 32% scrim (tap it, or use TalkBack's "Close" action, to dismiss);
//   * surfaceContainerLow container, 28dp corners on the free (bottom) edge, at most 640dp wide and 90% of the window high;
//   * the drag handle on the free edge; drag up anywhere (once the content is scrolled to its end) to dismiss;
//   * predictive back (Android 14+): the sheet follows the back gesture before it closes; a plain back press on Android 10-13;
//   * emphasized easing, 400ms in / 200ms out (the Material 3 motion tokens for sheets).
// The content reaches the status bar edge, with the status bar inset applied inside, the way a bottom sheet handles the
// navigation bar.
// ---------------------------------------------------------------------------------------------

private val EmphasizedDecelerate = CubicBezierEasing(0.05f, 0.7f, 0.1f, 1f)
private val EmphasizedAccelerate = CubicBezierEasing(0.3f, 0f, 0.8f, 0.15f)
private const val ENTER_MS = 400
private const val EXIT_MS = 200
private const val SCRIM_ALPHA = 0.32f
private const val MAX_HEIGHT_FRACTION = 0.9f
private val SHEET_MAX_WIDTH = 640.dp

/** Pushed up by more than this share of its height, the sheet closes when let go. */
private const val DISMISS_FRACTION = 0.25f

/**
 * A modal sheet that slides down from the top edge. Place it last inside a full-window Box so the scrim covers the top bar.
 * [content] is a column; give its scrolling part `Modifier.weight(1f, fill = false)` so short content wraps and long content
 * scrolls inside the sheet.
 */
@Composable
internal fun TopSheet(
    visible: Boolean,
    title: String,
    onDismiss: () -> Unit,
    content: @Composable ColumnScope.() -> Unit,
) {
    val cs = MaterialTheme.colorScheme
    val dismiss by rememberUpdatedState(onDismiss)
    AnimatedVisibility(visible, enter = fadeIn(tween(ENTER_MS)), exit = fadeOut(tween(EXIT_MS))) {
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
        enter = slideInVertically(tween(ENTER_MS, easing = EmphasizedDecelerate)) { -it },
        exit = slideOutVertically(tween(EXIT_MS, easing = EmphasizedAccelerate)) { -it },
    ) {
        TopSheetSurface(enabled = visible, title = title, onDismiss = { dismiss() }, content = content)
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

    // How far a drag has pushed the sheet up (always <= 0), its measured height, and the predictive back progress (0..1).
    var dragOffset by remember { mutableFloatStateOf(0f) }
    var sheetHeight by remember { mutableIntStateOf(0) }
    val backProgress = remember { Animatable(0f) }
    val flingVelocity = with(density) { 600.dp.toPx() }
    val backShift = with(density) { 24.dp.toPx() }

    // Let go: close when pushed far enough or flung upward, otherwise spring back into place.
    val settle: suspend (Float) -> Unit = { velocity ->
        val pushedFar = sheetHeight > 0 && -dragOffset > sheetHeight * DISMISS_FRACTION
        if (pushedFar || velocity < -flingVelocity) {
            dismiss()
        } else if (dragOffset != 0f) {
            animate(dragOffset, 0f, animationSpec = spring(stiffness = Spring.StiffnessMediumLow)) { v, _ -> dragOffset = v }
        }
    }

    // Scrolling content gets the gesture first; only what it cannot use (dragging up at its end) moves the sheet, and while
    // the sheet is pushed up a downward drag first brings it back. Mirrors ModalBottomSheet's nested scrolling.
    val connection = remember {
        object : NestedScrollConnection {
            override fun onPreScroll(available: Offset, source: NestedScrollSource): Offset {
                if (source != NestedScrollSource.UserInput || dragOffset >= 0f || available.y <= 0f) return Offset.Zero
                val used = minOf(available.y, -dragOffset)
                dragOffset += used
                return Offset(0f, used)
            }

            override fun onPostScroll(consumed: Offset, available: Offset, source: NestedScrollSource): Offset {
                if (source != NestedScrollSource.UserInput || available.y >= 0f) return Offset.Zero
                dragOffset += available.y
                return Offset(0f, available.y)
            }

            override suspend fun onPreFling(available: Velocity): Velocity {
                if (dragOffset >= 0f) return Velocity.Zero
                settle(available.y)
                return available
            }
        }
    }
    val dragState = rememberDraggableState { delta -> dragOffset = (dragOffset + delta).coerceAtMost(0f) }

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
                    .nestedScroll(connection)
                    .draggable(dragState, Orientation.Vertical, onDragStopped = { velocity -> settle(velocity) })
                    .windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Top))
                    .animateContentSize(spring(stiffness = Spring.StiffnessMediumLow)),
            ) {
                content()
                DragHandle(onClose = { dismiss() })
            }
        }
    }
}

/**
 * The Material 3 drag handle (32 x 4dp) on the sheet's free edge. The whole sheet is draggable, so the handle is only the visual
 * cue; TalkBack users get a "Close" action on it.
 */
@Composable
private fun DragHandle(onClose: () -> Unit) {
    val cs = MaterialTheme.colorScheme
    val handleLabel = stringResource(R.string.cd_drag_handle)
    val closeLabel = stringResource(R.string.cd_close_panel)
    Box(
        Modifier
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
