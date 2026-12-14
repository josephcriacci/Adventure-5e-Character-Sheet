package it.dnd.scheda.platform

import androidx.compose.foundation.HorizontalScrollbar
import androidx.compose.foundation.MutatePriority
import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.ScrollbarStyle
import androidx.compose.foundation.VerticalScrollbar
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.gestures.ScrollableDefaults
import androidx.compose.foundation.gestures.ScrollableState
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.rememberScrollbarAdapter
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.PointerType
import androidx.compose.ui.input.pointer.changedToDownIgnoreConsumed
import androidx.compose.ui.input.pointer.changedToUpIgnoreConsumed
import androidx.compose.ui.input.pointer.isPrimaryPressed
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.positionChange
import androidx.compose.ui.input.pointer.util.VelocityTracker
import androidx.compose.ui.unit.dp
import it.dnd.scheda.ui.theme.AppColors
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import kotlin.math.abs
import kotlin.math.sign

private class FlingJobHolder {
    var job: Job? = null
}

private val DesktopScrollbarStyle = ScrollbarStyle(
    minimalHeight = 40.dp,
    thickness = 10.dp,
    shape = RoundedCornerShape(6.dp),
    hoverDurationMillis = 250,
    unhoverColor = AppColors.Muted.copy(alpha = 0.35f),
    hoverColor = AppColors.Teal.copy(alpha = 0.85f)
)

@Composable
actual fun Modifier.touchVerticalScroll(state: ScrollState): Modifier =
    this
        .desktopDragScroll(state = state, orientation = Orientation.Vertical)
        .verticalScroll(state)

@Composable
actual fun Modifier.touchHorizontalScroll(state: ScrollState): Modifier =
    this
        .desktopDragScroll(state = state, orientation = Orientation.Horizontal)
        .horizontalScroll(state)

@Composable
actual fun Modifier.touchDragScrollOnly(
    state: ScrollState,
    vertical: Boolean
): Modifier =
    this.desktopDragScroll(
        state = state,
        orientation = if (vertical) Orientation.Vertical else Orientation.Horizontal,
        canScroll = { state.maxValue > 0 }
    )

@Composable
actual fun Modifier.touchLazyVerticalDragScroll(state: LazyListState): Modifier =
    this.desktopDragScroll(
        state = state,
        orientation = Orientation.Vertical,
        canScroll = { state.canScrollForward || state.canScrollBackward }
    )

@Composable
actual fun DesktopVerticalScrollbar(
    scrollState: ScrollState,
    modifier: Modifier
) {
    if (scrollState.maxValue <= 0) return
    VerticalScrollbar(
        adapter = rememberScrollbarAdapter(scrollState),
        style = DesktopScrollbarStyle,
        modifier = modifier
    )
}

@Composable
actual fun DesktopLazyVerticalScrollbar(
    lazyListState: LazyListState,
    modifier: Modifier
) {
    if (!lazyListState.canScrollForward && !lazyListState.canScrollBackward) return
    VerticalScrollbar(
        adapter = rememberScrollbarAdapter(lazyListState),
        style = DesktopScrollbarStyle,
        modifier = modifier
    )
}

@Composable
actual fun DesktopHorizontalScrollbar(
    scrollState: ScrollState,
    modifier: Modifier
) {
    if (scrollState.maxValue <= 0) return
    HorizontalScrollbar(
        adapter = rememberScrollbarAdapter(scrollState),
        style = DesktopScrollbarStyle,
        modifier = modifier
    )
}

@Composable
actual fun Modifier.touchTextInputSupport(): Modifier =
    this
        .onFocusChanged { focusState ->
            if (focusState.isFocused) {
                WindowsTouchSupport.showTouchKeyboardIfNeeded()
            }
        }
        .pointerInput(Unit) {
            awaitPointerEventScope {
                while (true) {
                    val event = awaitPointerEvent(PointerEventPass.Initial)
                    if (event.changes.any { it.changedToDownIgnoreConsumed() } &&
                        event.buttons.isPrimaryPressed
                    ) {
                        WindowsTouchSupport.showTouchKeyboardIfNeeded()
                    }
                }
            }
        }

@Composable
private fun Modifier.desktopDragScroll(
    state: ScrollableState,
    orientation: Orientation,
    canScroll: () -> Boolean = {
        if (state is ScrollState) state.maxValue > 0 else true
    }
): Modifier {
    val scope = rememberCoroutineScope()
    val flingBehavior = ScrollableDefaults.flingBehavior()
    val flingHolder = remember(state, orientation) { FlingJobHolder() }

    return this.pointerInput(state, orientation) {
        val touchSlop = maxOf(viewConfiguration.touchSlop, 10.dp.toPx())
        awaitEachGesture {
            val down = awaitFirstDown(requireUnconsumed = true, pass = PointerEventPass.Main)
            // Compose Foundation natively handles PointerType.Touch; desktop AWT translates
            // touchscreen single-finger input into PointerType.Mouse primary-button drags.
            if (down.type != PointerType.Mouse) return@awaitEachGesture
            if (!currentEvent.buttons.isPrimaryPressed) return@awaitEachGesture
            if (!canScroll()) return@awaitEachGesture

            val hadActiveFling = flingHolder.job?.isActive == true
            if (hadActiveFling) {
                flingHolder.job?.cancel()
                flingHolder.job = null
                down.consume()
            }

            val velocityTracker = VelocityTracker()
            velocityTracker.addPosition(down.uptimeMillis, down.position)

            val pointerId = down.id
            var totalDragX = 0f
            var totalDragY = 0f
            var isDragging = false

            while (true) {
                val event = awaitPointerEvent(PointerEventPass.Main)
                val change = event.changes.firstOrNull { it.id == pointerId } ?: break

                if (change.changedToUpIgnoreConsumed() || !change.pressed) {
                    if (isDragging) {
                        change.consume()
                        val velocity = velocityTracker.calculateVelocity()
                        val axisVelocity = (
                            if (orientation == Orientation.Vertical) velocity.y else velocity.x
                        ).coerceIn(-6000f, 6000f)

                        if (abs(axisVelocity) > 60f) {
                            flingHolder.job = scope.launch {
                                state.scroll(MutatePriority.UserInput) {
                                    with(flingBehavior) {
                                        performFling(-axisVelocity)
                                    }
                                }
                            }
                        }
                    }
                    break
                }

                if (change.isConsumed) {
                    break
                }

                val delta = change.positionChange()
                if (delta == Offset.Zero) continue

                velocityTracker.addPosition(change.uptimeMillis, change.position)

                if (!isDragging) {
                    totalDragX += delta.x
                    totalDragY += delta.y
                    val primaryAbs = if (orientation == Orientation.Vertical) abs(totalDragY) else abs(totalDragX)
                    val crossAbs = if (orientation == Orientation.Vertical) abs(totalDragX) else abs(totalDragY)

                    if (crossAbs > touchSlop && crossAbs > primaryAbs) {
                        break
                    }

                    if (primaryAbs > touchSlop && primaryAbs >= crossAbs) {
                        isDragging = true
                        change.consume()
                        val initialDelta = if (orientation == Orientation.Vertical) totalDragY else totalDragX
                        val adjustedDelta = initialDelta - sign(initialDelta) * touchSlop
                        if (adjustedDelta != 0f) {
                            state.dispatchRawDelta(-adjustedDelta)
                        }
                    }
                } else {
                    change.consume()
                    val axisDelta = if (orientation == Orientation.Vertical) delta.y else delta.x
                    if (axisDelta != 0f) {
                        state.dispatchRawDelta(-axisDelta)
                    }
                }
            }
        }
    }
}
