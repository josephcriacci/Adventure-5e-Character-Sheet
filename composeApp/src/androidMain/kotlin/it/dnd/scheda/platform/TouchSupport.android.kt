package it.dnd.scheda.platform

import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier

@Composable
actual fun Modifier.touchVerticalScroll(state: ScrollState): Modifier =
    this.verticalScroll(state)

@Composable
actual fun Modifier.touchHorizontalScroll(state: ScrollState): Modifier =
    this.horizontalScroll(state)

@Composable
actual fun Modifier.touchDragScrollOnly(
    state: ScrollState,
    vertical: Boolean
): Modifier = this

@Composable
actual fun Modifier.touchLazyVerticalDragScroll(state: LazyListState): Modifier = this

@Composable
actual fun DesktopVerticalScrollbar(
    scrollState: ScrollState,
    modifier: Modifier
) = Unit

@Composable
actual fun DesktopLazyVerticalScrollbar(
    lazyListState: LazyListState,
    modifier: Modifier
) = Unit

@Composable
actual fun DesktopHorizontalScrollbar(
    scrollState: ScrollState,
    modifier: Modifier
) = Unit

@Composable
actual fun Modifier.touchTextInputSupport(): Modifier = this
