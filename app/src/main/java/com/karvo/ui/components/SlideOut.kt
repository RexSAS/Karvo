package com.karvo.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutLinearInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.VisibilityThreshold
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.IntOffset
import kotlinx.coroutines.delay

// Deleting several rows: they slide off to the right one after the other (top first), the data goes once they're
// out of sight (after slideOutMillis), and the rows left spring into the gaps (slideInPlace on each list item).
private const val SLIDE_MS = 280
private const val SLIDE_STAGGER_MS = 50
private const val SLIDE_STAGGER_MAX = 6 // past this many, the rest go together: a big delete stays quick

/** When the last of [count] sliding rows is off the screen. */
fun slideOutMillis(count: Int): Long = (SLIDE_MS + SLIDE_STAGGER_MS * (count - 1).coerceIn(0, SLIDE_STAGGER_MAX)).toLong()

/** Slides the row off to the right once [order] (its place among the leaving rows) is set. */
@Composable
fun Modifier.slideOut(order: Int?): Modifier {
    val out = remember { Animatable(0f) }
    LaunchedEffect(order != null) {
        if (order == null) return@LaunchedEffect
        delay(SLIDE_STAGGER_MS * order.coerceIn(0, SLIDE_STAGGER_MAX).toLong())
        out.animateTo(1f, tween(SLIDE_MS, easing = FastOutLinearInEasing))
    }
    return graphicsLayer { translationX = out.value * size.width }
}

/** The list item's move into a gap: a spring, no fade (the rows that left are already off the screen). */
val slideInPlace = spring(dampingRatio = 0.8f, stiffness = Spring.StiffnessMediumLow, visibilityThreshold = IntOffset.VisibilityThreshold)
