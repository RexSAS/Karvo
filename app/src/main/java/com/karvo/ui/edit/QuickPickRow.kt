package com.karvo.ui.edit

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.VectorConverter
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.awaitLongPressOrCancellation
import androidx.compose.foundation.gestures.drag
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.PressInteraction
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.changedToUpIgnoreConsumed
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.positionChange
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.layout.positionInParent
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.toSize
import androidx.compose.ui.window.Popup
import androidx.compose.ui.window.PopupPositionProvider
import androidx.compose.ui.unit.IntRect
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.window.PopupProperties
import androidx.compose.ui.zIndex
import com.karvo.R
import com.karvo.data.MAX_QUICK_PICKS
import com.karvo.domain.formatDuration
import com.karvo.ui.theme.AlpineTile
import com.karvo.ui.theme.TileShape
import com.karvo.ui.theme.tileColor
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/** Beyond this drag (px) the hold is a move, so the Delete pop-up goes away. */
private const val DRAG_SLOP = 12f

/** How long a held chip waits, Delete showing, before it settles back. A tap anywhere else settles it at once. */
private const val MENU_TIMEOUT_MS = 4_000L

/** Key of the + chip in the position maps (shortcuts are > 0 minutes). */
private const val ADD_KEY = -1

/** Soft and fluid: chips glide out of the way and back into their slot, with a hint of bounce. */
private val glide = spring<Offset>(dampingRatio = 0.78f, stiffness = 380f)

/**
 * Hour shortcuts: tap to pick; hold to lift one (Delete pops up over it) and drag it to a new place; the others
 * glide out of its way. + at the end adds one, while there are fewer than [MAX_QUICK_PICKS].
 *
 * The row handles the gestures itself (not each chip): a chip moves under the finger, so its own coordinates would
 * shift while dragging and the drag would lag and stutter.
 */
@Composable
fun QuickPickRow(
    picks: List<Int>,
    selected: Int?,
    onPick: (Int) -> Unit,
    onAdd: () -> Unit,
    onDelete: (Int) -> Unit,
    onReorder: (List<Int>) -> Unit,
    /** Outlined in gold: the length of this student's last lesson. */
    last: Int? = null,
) {
    val haptics = LocalHapticFeedback.current
    val scope = rememberCoroutineScope()
    val popupGap = with(LocalDensity.current) { 8.dp.roundToPx() }
    val currentPicks by rememberUpdatedState(picks)
    val pick by rememberUpdatedState(onPick)
    val reorder by rememberUpdatedState(onReorder)

    // While dragging, the row shows this working order; it's saved on drop. One state for the row's whole life: the
    // gesture below is set up once and must keep seeing the same one (a remember(picks) would swap it out under it).
    var order by remember { mutableStateOf(picks) }
    val slots = remember { mutableStateMapOf<Int, Rect>() } // each chip's place in the layout
    val shown = remember { mutableMapOf<Int, Animatable<Offset, *>>() } // where each chip is drawn, gliding to its slot
    val presses = remember { mutableMapOf<Int, MutableInteractionSource>() }
    var lifted by remember { mutableStateOf<Int?>(null) }
    var menuFor by remember { mutableStateOf<Int?>(null) }
    var grab by remember { mutableStateOf(Offset.Zero) } // finger position inside the lifted chip
    var finger by remember { mutableStateOf(Offset.Zero) }
    var rowSize by remember { mutableStateOf(IntSize.Zero) }

    /** The lifted chip's top-left: under the finger, but never outside the row. */
    fun liftedAt(minutes: Int): Offset {
        val size = slots[minutes]?.size ?: Size.Zero
        val at = finger - grab
        return Offset(
            at.x.coerceIn(0f, (rowSize.width - size.width).coerceAtLeast(0f)),
            at.y.coerceIn(0f, (rowSize.height - size.height).coerceAtLeast(0f)),
        )
    }

    var dragging by remember { mutableStateOf(false) }
    LaunchedEffect(picks) { if (lifted == null) order = picks } // saved, added or deleted: show it
    // Held without dragging: the chip stays up with Delete for a few seconds, then settles back on its own.
    LaunchedEffect(menuFor) {
        val held = menuFor ?: return@LaunchedEffect
        delay(MENU_TIMEOUT_MS)
        menuFor = null
        if (!dragging && lifted == held) {
            shown[held]?.snapTo(slots[held]?.topLeft ?: return@LaunchedEffect)
            lifted = null
        }
    }

    @Composable
    fun Modifier.glidingSlot(key: Int, isLifted: Boolean): Modifier {
        val anim = remember { Animatable(Offset.Zero, Offset.VectorConverter).also { shown[key] = it } }
        val slot = slots[key]
        var placed by remember { mutableStateOf(false) }
        LaunchedEffect(slot?.topLeft, isLifted) {
            val target = slot?.topLeft ?: return@LaunchedEffect
            when {
                isLifted -> Unit
                !placed -> { anim.snapTo(target); placed = true } // first layout: no slide in from 0,0
                else -> anim.animateTo(target, glide)
            }
        }
        return this
            // onGloballyPositioned, not onPlaced: onPlaced is not called again when the row only reshuffles its chips.
            .onGloballyPositioned { slots[key] = Rect(it.positionInParent(), it.size.toSize()) }
            .zIndex(if (isLifted) 1f else 0f)
            .graphicsLayer {
                val home = slots[key]?.topLeft ?: return@graphicsLayer
                val at = if (isLifted) liftedAt(key) else if (placed) anim.value else home
                translationX = at.x - home.x
                translationY = at.y - home.y
            }
    }

    WrapRow(
        gap = 8.dp,
        modifier = Modifier
            .onSizeChanged { rowSize = it }
            .pointerInput(Unit) {
                awaitEachGesture {
                    val down = awaitFirstDown(requireUnconsumed = false)
                    val minutes = order.firstOrNull { slots[it]?.contains(down.position) == true } ?: return@awaitEachGesture
                    val press = presses[minutes]
                    val pressed = PressInteraction.Press(down.position - (slots[minutes]?.topLeft ?: Offset.Zero))
                    press?.tryEmit(pressed)
                    val long = awaitLongPressOrCancellation(down.id)
                    press?.tryEmit(PressInteraction.Release(pressed))
                    if (long == null) {
                        val up = currentEvent.changes.firstOrNull { it.id == down.id }
                        if (up != null && up.changedToUpIgnoreConsumed()) pick(minutes)
                        return@awaitEachGesture
                    }
                    haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                    grab = down.position - (slots[minutes]?.topLeft ?: Offset.Zero)
                    finger = long.position
                    lifted = minutes
                    menuFor = minutes
                    var moved = false
                    dragging = false
                    drag(long.id) { change ->
                        finger += change.positionChange()
                        change.consume()
                        if (!moved && (finger - long.position).getDistance() > DRAG_SLOP) {
                            moved = true
                            dragging = true
                            menuFor = null
                        }
                        if (!moved) return@drag
                        val mine = slots[minutes] ?: return@drag
                        val me = Rect(liftedAt(minutes), mine.size)
                        val from = order.indexOf(minutes)
                        fun onMyLine(r: Rect) = r.top == mine.top && me.center.y in r.top..r.bottom
                        // On its line, a chip takes a spot once its leading edge passes that chip's middle (left edge going
                        // left, right edge going right), so even a wide chip pinned at the row's edge reaches first or last.
                        // The furthest spot passed wins, so a quick drag lands in one go. Onto another line: by its middle.
                        val target = order.lastOrNull { o -> order.indexOf(o) > from && slots[o]?.let { onMyLine(it) && me.right >= it.center.x } == true }
                            ?: order.firstOrNull { o -> order.indexOf(o) < from && slots[o]?.let { onMyLine(it) && me.left <= it.center.x } == true }
                            ?: order.firstOrNull { o -> o != minutes && slots[o]?.let { it.top != mine.top && it.contains(me.center) } == true }
                        if (target != null) {
                            val to = order.indexOf(target)
                            order = order.toMutableList().apply { add(to, removeAt(from)) }
                            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        }
                    }
                    dragging = false
                    // Settle from where it was let go, not from its old slot.
                    val dropAt = liftedAt(minutes)
                    scope.launch {
                        shown[minutes]?.snapTo(dropAt)
                        lifted = null
                    }
                    if (moved && order != currentPicks) reorder(order)
                }
            },
    ) {
        // Not one of the shortcuts: a button of its own, first, that can't be moved or deleted.
        if (last != null && last !in picks) {
            val text = formatDuration(last.toLong())
            val spoken = text + ", " + stringResource(R.string.last_time)
            FilterChip(selected == last, onClick = { pick(last) }, label = { Text(text) }, border = lastBorder(), modifier = Modifier.semantics { contentDescription = spoken })
        }
        order.forEach { minutes ->
            key(minutes) { // keyed: a chip keeps its state as it moves
                val isLifted = lifted == minutes
                val floating = isLifted || menuFor == minutes // stays up while its Delete pop-up is open
                val scale by animateFloatAsState(
                    if (floating) 1.25f else 1f,
                    spring(dampingRatio = 0.55f, stiffness = Spring.StiffnessMediumLow),
                    label = "lift",
                )
                val elevation by animateDpAsState(if (floating) 10.dp else 0.dp, label = "shadow")
                val press = remember { MutableInteractionSource().also { presses[minutes] = it } }
                // Only the chip is scaled, not the Box: the Delete pop-up anchors on the Box and stays centred.
                Box(Modifier.glidingSlot(minutes, isLifted)) {
                    val spoken = formatDuration(minutes.toLong()) + ", " + stringResource(R.string.last_time)
                    FilterChip(
                        modifier = Modifier.graphicsLayer { scaleX = scale; scaleY = scale }
                            .then(if (minutes == last) Modifier.semantics { contentDescription = spoken } else Modifier),
                        selected = selected == minutes,
                        onClick = { pick(minutes) }, // only TalkBack gets here: touches go to the row's gestures
                        border = if (minutes == last) lastBorder() else FilterChipDefaults.filterChipBorder(enabled = true, selected = selected == minutes),
                        label = { Text(formatDuration(minutes.toLong())) },
                        interactionSource = press,
                        elevation = FilterChipDefaults.filterChipElevation(elevation = elevation),
                        // Lifted: solid, so the chips it passes over don't show through it.
                        colors = if (floating) FilterChipDefaults.filterChipColors(containerColor = tileColor()) else FilterChipDefaults.filterChipColors(),
                    )
                    // Takes the touches off the chip, so only the row's gestures act on it (the ripple is replayed via [press]).
                    Box(Modifier.matchParentSize().pointerInput(Unit) {})
                    if (menuFor == minutes) {
                        Popup(
                            popupPositionProvider = remember { AboveCentered(popupGap) },
                            onDismissRequest = { menuFor = null },
                            // Not focusable: it never takes the touch from a finger still holding the chip.
                            // A tap outside closes it (and still reaches what's under it).
                            properties = PopupProperties(focusable = false, dismissOnClickOutside = true),
                        ) {
                            DeleteBubble {
                                menuFor = null
                                onDelete(minutes)
                            }
                        }
                    }
                }
            }
        }
        if (order.size < MAX_QUICK_PICKS) {
            // While a chip is being moved, + spins a quarter turn and shrinks away, then springs back on drop.
            // It keeps its place in the row, so nothing re-wraps mid-drag.
            val away by animateFloatAsState(
                if (dragging) 1f else 0f,
                if (dragging) spring(stiffness = Spring.StiffnessMediumLow) else spring(dampingRatio = 0.5f, stiffness = Spring.StiffnessLow),
                label = "addAway",
            )
            FilterChip(
                selected = false,
                onClick = onAdd,
                enabled = !dragging,
                label = { Icon(Icons.Filled.Add, contentDescription = stringResource(R.string.add_shortcut)) },
                modifier = Modifier.glidingSlot(ADD_KEY, isLifted = false).graphicsLayer {
                    val s = 1f - 0.6f * away
                    scaleX = s
                    scaleY = s
                    rotationZ = 90f * away
                    alpha = 1f - away
                },
            )
        }
    }
}

/** The Delete pop-up over a held chip: a small night-glass tile (a card in Classic) that springs up from the chip. */
@Composable
private fun DeleteBubble(onDelete: () -> Unit) {
    val appear = remember { Animatable(0f) }
    LaunchedEffect(Unit) { appear.animateTo(1f, spring(Spring.DampingRatioMediumBouncy, Spring.StiffnessMedium)) }
    AlpineTile(
        shape = TileShape,
        modifier = Modifier.graphicsLayer {
            transformOrigin = TransformOrigin(0.5f, 1f)
            scaleX = 0.7f + 0.3f * appear.value
            scaleY = 0.7f + 0.3f * appear.value
            alpha = appear.value.coerceIn(0f, 1f)
        },
    ) {
        Row(
            Modifier
                .clickable(onClick = onDelete)
                .padding(horizontal = 16.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Icon(Icons.Outlined.Delete, contentDescription = null, tint = MaterialTheme.colorScheme.error, modifier = Modifier.size(18.dp))
            Text(stringResource(R.string.delete), style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.error)
        }
    }
}

/** Puts the pop-up centred just above the anchor, clear of the lifted (1.25×) chip, kept on screen. */
private class AboveCentered(private val gap: Int) : PopupPositionProvider {
    override fun calculatePosition(anchorBounds: IntRect, windowSize: IntSize, layoutDirection: LayoutDirection, popupContentSize: IntSize): IntOffset {
        val x = anchorBounds.center.x - popupContentSize.width / 2
        val y = anchorBounds.top - anchorBounds.height / 8 - gap - popupContentSize.height
        return IntOffset(x.coerceIn(0, (windowSize.width - popupContentSize.width).coerceAtLeast(0)), y.coerceAtLeast(0))
    }
}

/**
 * Children left to right, wrapping onto new lines, in the order they are composed. Not FlowRow: FlowRow (Compose
 * 1.7) keeps keyed children in their old places when their order changes, so a dragged chip could never take a new spot.
 */
@Composable
private fun WrapRow(gap: Dp, modifier: Modifier = Modifier, content: @Composable () -> Unit) {
    Layout(content, modifier) { measurables, constraints ->
        val space = gap.roundToPx()
        val placeables = measurables.map { it.measure(constraints.copy(minWidth = 0, minHeight = 0)) }
        val spots = ArrayList<IntOffset>(placeables.size)
        var x = 0
        var y = 0
        var lineHeight = 0
        var width = 0
        placeables.forEach { p ->
            if (x > 0 && x + p.width > constraints.maxWidth) {
                x = 0
                y += lineHeight + space
                lineHeight = 0
            }
            spots += IntOffset(x, y)
            width = maxOf(width, x + p.width)
            x += p.width + space
            lineHeight = maxOf(lineHeight, p.height)
        }
        layout(width.coerceIn(constraints.minWidth, constraints.maxWidth), (y + lineHeight).coerceIn(constraints.minHeight, constraints.maxHeight)) {
            placeables.forEachIndexed { i, p -> p.place(spots[i]) }
        }
    }
}
