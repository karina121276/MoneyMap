package com.thecorporatedeveloper.moneymap.ui.components

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.relocation.BringIntoViewRequester
import androidx.compose.foundation.relocation.bringIntoViewRequester
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.focus.onFocusEvent
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp

/**
 * Sticky bottom action container that automatically stays above both the system navigation bar
 * (gesture or 3-button) and the soft keyboard (IME) without double-applying bottom insets.
 */
@Composable
fun KeyboardAwareActionBottomBar(
    modifier: Modifier = Modifier,
    content: @Composable BoxScope.() -> Unit
) {
    Surface(
        modifier = modifier
            .fillMaxWidth()
            .testTag("keyboard_aware_bottom_bar"),
        color = MaterialTheme.colorScheme.surface,
        tonalElevation = 3.dp,
        shadowElevation = 6.dp
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            HorizontalDivider(
                color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f),
                thickness = 0.5.dp
            )
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .windowInsetsPadding(WindowInsets.navigationBars.union(WindowInsets.ime))
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                content = content
            )
        }
    }
}

/**
 * Ensures a focused input field scrolls into the visible viewport when it receives focus,
 * when the soft keyboard height changes, or when multi-line input grows taller.
 */
@OptIn(ExperimentalFoundationApi::class)
fun Modifier.bringIntoViewOnFocus(
    extraBottomPadding: Dp = 16.dp
): Modifier = composed {
    val bringIntoViewRequester = remember { BringIntoViewRequester() }
    var isFocused by remember { mutableStateOf(false) }
    var itemSize by remember { mutableStateOf(IntSize.Zero) }
    val density = LocalDensity.current
    val imeBottomPx = WindowInsets.ime.getBottom(density)
    val extraBottomPx = with(density) { extraBottomPadding.toPx() }

    LaunchedEffect(isFocused, imeBottomPx, itemSize.height) {
        if (isFocused) {
            // Wait for the resized viewport layout pass before scrolling into view
            withFrameNanos { }
            val targetRect = if (itemSize.width > 0 && itemSize.height > 0) {
                Rect(
                    left = 0f,
                    top = 0f,
                    right = itemSize.width.toFloat(),
                    bottom = itemSize.height.toFloat() + extraBottomPx
                )
            } else {
                null
            }
            bringIntoViewRequester.bringIntoView(targetRect)
        }
    }

    this
        .onSizeChanged { itemSize = it }
        .bringIntoViewRequester(bringIntoViewRequester)
        .onFocusEvent { focusState ->
            isFocused = focusState.isFocused
        }
}
