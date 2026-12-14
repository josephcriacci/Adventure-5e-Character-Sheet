package it.dnd.scheda.platform

import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier

@Composable
expect fun Modifier.touchVerticalScroll(state: ScrollState): Modifier

@Composable
expect fun Modifier.touchHorizontalScroll(state: ScrollState): Modifier

@Composable
expect fun Modifier.touchDragScrollOnly(
    state: ScrollState,
    vertical: Boolean = true
): Modifier

@Composable
expect fun Modifier.touchLazyVerticalDragScroll(state: LazyListState): Modifier

@Composable
expect fun DesktopVerticalScrollbar(
    scrollState: ScrollState,
    modifier: Modifier = Modifier
)

@Composable
expect fun DesktopLazyVerticalScrollbar(
    lazyListState: LazyListState,
    modifier: Modifier = Modifier
)

@Composable
expect fun DesktopHorizontalScrollbar(
    scrollState: ScrollState,
    modifier: Modifier = Modifier
)

@Composable
expect fun Modifier.touchTextInputSupport(): Modifier
