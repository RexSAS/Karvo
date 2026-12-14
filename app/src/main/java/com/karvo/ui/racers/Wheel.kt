package com.karvo.ui.racers

import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.snapping.SnapPosition
import androidx.compose.foundation.gestures.snapping.rememberSnapFlingBehavior
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.launch
import kotlin.math.abs

private val WHEEL_ROW = 40.dp
private const val WHEEL_ROWS = 5 // odd, so one row sits in the middle

/**
 * A scrolling wheel (birth year, discipline): the item that stops in the middle band is chosen; tapping an item
 * scrolls it there. [items] must be complete when it first shows: it starts on [selected]. Rows grow and brighten as
 * they near the middle, and the top and bottom rows fade out. [alignStart] lines them up on the left, the band fading out to the right (disciplines).
 */
@Composable
fun <T> Wheel(items: List<T>, selected: T, onSelect: (T) -> Unit, modifier: Modifier = Modifier, alignStart: Boolean = false, text: @Composable (T) -> String) {
    val state = rememberLazyListState(items.indexOf(selected).coerceAtLeast(0))
    val scope = rememberCoroutineScope()
    // The item nearest the middle of the wheel.
    val middle by remember {
        derivedStateOf {
            val info = state.layoutInfo
            val center = (info.viewportStartOffset + info.viewportEndOffset) / 2
            info.visibleItemsInfo.minByOrNull { abs(it.offset + it.size / 2 - center) }?.index ?: 0
        }
    }
    LaunchedEffect(middle) { items.getOrNull(middle)?.let(onSelect) }
    Box(modifier.fillMaxWidth().height(WHEEL_ROW * WHEEL_ROWS), contentAlignment = Alignment.Center) {
        // The middle band; lined up on the left it's 65% wide and fades out to the right (a longer name runs past it).
        val band = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.08f)
        Box(
            Modifier.align(Alignment.CenterStart).fillMaxWidth(if (alignStart) 0.65f else 1f).height(WHEEL_ROW).then(
                if (alignStart) Modifier.background(Brush.horizontalGradient(listOf(band, band.copy(alpha = 0f))), RoundedCornerShape(topStart = 12.dp, bottomStart = 12.dp))
                else Modifier.background(band, RoundedCornerShape(12.dp)),
            ),
        )
        LazyColumn(
            state = state,
            flingBehavior = rememberSnapFlingBehavior(state, SnapPosition.Center),
            contentPadding = PaddingValues(vertical = WHEEL_ROW * (WHEEL_ROWS / 2)),
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier
                .fillMaxSize()
                // The top and bottom rows fade out: the rows are drawn offscreen, then masked by a vertical gradient.
                .graphicsLayer { compositingStrategy = CompositingStrategy.Offscreen }
                .drawWithContent {
                    drawContent()
                    drawRect(Brush.verticalGradient(0f to Color.Transparent, 0.4f to Color.Black, 0.6f to Color.Black, 1f to Color.Transparent), blendMode = BlendMode.DstIn)
                },
        ) {
            itemsIndexed(items) { i, item ->
                val chosen = i == middle
                Box(
                    Modifier
                        .fillMaxWidth()
                        .height(WHEEL_ROW)
                        .selectable(selected = chosen, role = Role.RadioButton) { scope.launch { state.animateScrollToItem(i) } },
                    contentAlignment = if (alignStart) Alignment.CenterStart else Alignment.Center,
                ) {
                    Text(
                        text(item),
                        style = MaterialTheme.typography.titleLarge,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        softWrap = false,
                        overflow = TextOverflow.Visible, // a long name is written in full, never cut to "…"
                        modifier = Modifier
                            .padding(horizontal = 16.dp)
                            .graphicsLayer {
                                // 1 in the middle band, 0 a row or more away; read while drawing, so it follows the finger.
                                val info = state.layoutInfo
                                val center = (info.viewportStartOffset + info.viewportEndOffset) / 2f
                                val row = info.visibleItemsInfo.firstOrNull { it.index == i }
                                val near = row?.let { 1f - (abs(it.offset + it.size / 2f - center) / it.size).coerceIn(0f, 1f) } ?: 0f
                                val scale = 0.8f + 0.2f * near
                                scaleX = scale
                                scaleY = scale
                                alpha = 0.45f + 0.55f * near
                                transformOrigin = if (alignStart) TransformOrigin(0f, 0.5f) else TransformOrigin.Center
                            },
                    )
                }
            }
        }
        if (alignStart) {
            // Right of the band the wheel doesn't take the finger: a drag there scrolls the page (the names still show).
            Box(
                Modifier.align(Alignment.CenterEnd).fillMaxWidth(0.35f).fillMaxHeight()
                    .pointerInput(Unit) { awaitPointerEventScope { while (true) awaitPointerEvent() } },
            )
        }
    }
}
