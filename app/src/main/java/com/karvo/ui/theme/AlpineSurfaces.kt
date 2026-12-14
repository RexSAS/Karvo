package com.karvo.ui.theme

import dev.chrisbanes.haze.HazeInputScale
import androidx.compose.ui.graphics.lerp
import dev.chrisbanes.haze.HazeTint
import dev.chrisbanes.haze.HazeStyle
import dev.chrisbanes.haze.hazeEffect
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.runtime.LaunchedEffect
import kotlinx.coroutines.launch
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material3.ElevatedCard
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.FloatingActionButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.TextFieldColors
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.karvo.data.ThemeChoice

/** The theme in use, so components can switch between the Alpine Night look and plain Material (Classic). */
// Tracked (not static): the pager keeps its other pages composed, and a static change didn't reach them until rebuilt.
val LocalThemeChoice = compositionLocalOf { ThemeChoice.ALPINE_GLASS }

/** Height of the floating tab bar on the three main pages: their lists scroll on under it and end this far up. */
val LocalTabBarSpace = staticCompositionLocalOf { 0.dp }

/**
 * Behind a screen's header: the top of the sky (the page colour in Classic), solid behind the title and fading out a
 * little below it, so lists scroll away under the header instead of being cut by a straight line.
 */
@Composable
fun Modifier.headerFade(): Modifier {
    val sky = if (isAlpineNight()) AlpineNight.SkyTop else MaterialTheme.colorScheme.background
    return drawBehind {
        val fall = 20.dp.toPx()
        drawRect(Brush.verticalGradient(0f to sky, 0.7f to sky, 1f to sky.copy(alpha = 0f), startY = 0f, endY = size.height + fall),
            size = Size(size.width, size.height + fall))
    }
}

/**
 * Padding for a list that scrolls under its header and the bars below it: the Scaffold's [padding], plus [around] on
 * every side, [extra] more at the bottom and the tab bar's [bottomBar].
 */
fun underBars(padding: PaddingValues, extra: Dp = 0.dp, bottomBar: Dp = 0.dp, around: Dp = 0.dp) = PaddingValues(
    start = around, end = around,
    top = padding.calculateTopPadding() + around,
    bottom = padding.calculateBottomPadding() + bottomBar + around + extra,
)

@Composable
@ReadOnlyComposable
fun isAlpineNight(): Boolean = LocalThemeChoice.current != ThemeChoice.CLASSIC

/** Alpine Glass: Alpine Night's sky and colours, with frosted glass tiles. */
@Composable
@ReadOnlyComposable
fun isAlpineGlass(): Boolean = LocalThemeChoice.current == ThemeChoice.ALPINE_GLASS

/** Alpine Night palette extras that Material's colour scheme has no slot for. */
object AlpineNight {
    // The sky, top to horizon: night, blue hour, then the first warm light.
    val SkyTop = Color(0xFF060918)
    val SkyMid = Color(0xFF0D1538)
    val SkyBottom = Color(0xFF1F2760)
    val SkyHorizon = Color(0xFF3A3672)
    val SkyDawn = Color(0xFF5A4478)
    /** Alpenglow: the warm light low in the sky and on the far summits. Art only, never text. */
    val Alpenglow = Color(0xFFF08F6E)
    // Smoked night glass: the cards. Only just see-through: a hint of the ridges behind, never enough to disturb the text.
    val TileTop = Color(0xF0222E62)
    val TileBottom = Color(0xF5111940)
    /** Dark glass over the blurred scene: clear at the top, the night a little deeper at the bottom (no white sheen). */
    val GlassTop = Color(0x00000000)
    val GlassBottom = Color(0x400B1238)
    /** Solid night glass for list rows and text fields (nothing shows through). */
    val Tile = Color(0xFF151E40)
    val NavBar = Color(0xF00D1330)
    /** The foot of the near ridge: the bottom of every screen. */
    val Ground = Color(0xFF0A1030)
    val Gold = Color(0xFFF4C06A)
    val GoldDeep = Color(0xFFE5A23C)
    val Glacier = Color(0xFF8CCBFF)
}

/** Corner of a card (a chart, a group of rows). */
val CardShape = RoundedCornerShape(24.dp)

/** Corner of a small tile (one number). */
val TileShape = RoundedCornerShape(18.dp)

/** Shape of row [index] of [count] in a grouped list: the first and last rows round the group's corners. */
fun groupedShape(index: Int, count: Int): Shape {
    val r = 24.dp
    return RoundedCornerShape(
        topStart = if (index == 0) r else 0.dp,
        topEnd = if (index == 0) r else 0.dp,
        bottomStart = if (index == count - 1) r else 0.dp,
        bottomEnd = if (index == count - 1) r else 0.dp,
    )
}

/** Background for grouped list rows: solid tile in Alpine Night, Material's low container in Classic. */
@Composable
@ReadOnlyComposable
fun tileColor(): Color = if (isAlpineNight()) AlpineNight.Tile else MaterialTheme.colorScheme.surfaceContainerLow

/**
 * A card: smoked night glass with a fine light edge in Alpine Night (a hint of the ridges stays behind it); frosted
 * glass in Alpine Glass (the scene behind blurred, a light sheen, a bright edge; a deeper tint where nothing can be
 * blurred, e.g. in a dialog);
 * an elevated card in Classic. Drop-in replacement for ElevatedCard.
 */
@Composable
fun AlpineTile(modifier: Modifier = Modifier, shape: Shape = CardShape, content: @Composable ColumnScope.() -> Unit) {
    if (!isAlpineNight()) {
        ElevatedCard(modifier, shape = shape, content = content)
        return
    }
    if (!isAlpineGlass()) {
        Column(
            modifier
                .clip(shape) // no shadow: a shadow would show through the glass
                .background(Brush.verticalGradient(listOf(AlpineNight.TileTop, AlpineNight.TileBottom)))
                .border(
                    BorderStroke(1.dp, Brush.verticalGradient(listOf(Color.White.copy(alpha = 0.16f), Color.White.copy(alpha = 0.06f)))),
                    shape,
                ),
            content = content,
        )
        return
    }
    Column(
        modifier
            .clip(shape)
            .glassPane()
            .border(
                BorderStroke(1.dp, Brush.verticalGradient(listOf(Color(0x478CCBFF), Color(0x0F8CCBFF)))),
                shape,
            ),
        content = content,
    )
}

/** The season total. Alpine Night: straight on the sky, no box. Classic: a card. */
@Composable
fun GlassPanel(modifier: Modifier = Modifier, content: @Composable ColumnScope.() -> Unit) {
    if (isAlpineNight()) Column(modifier, content = content) else AlpineTile(modifier, content = content)
}

/**
 * The thin gold line under the season total: the horizon at first light. Alpine Night only.
 * [glint] from 0 to 1 sends a bright spot along it once (when the earnings come out); 1 is at rest.
 */
@Composable
fun HorizonLine(modifier: Modifier = Modifier, glint: () -> Float = { 1f }) {
    if (!isAlpineNight()) return
    Box(modifier.fillMaxWidth().height(2.dp).drawBehind {
        val y = size.height / 2
        drawLine(Brush.horizontalGradient(listOf(AlpineNight.Gold, AlpineNight.Gold.copy(alpha = 0f))), Offset(0f, y), Offset(size.width, y), 1.dp.toPx())
        val g = glint()
        if (g > 0f && g < 1f) {
            val x = g * size.width
            val half = 40.dp.toPx()
            drawLine(Brush.horizontalGradient(listOf(Color.Transparent, Color(0xFFFFF0CF), Color.Transparent), startX = x - half, endX = x + half),
                Offset(x - half, y), Offset(x + half, y), 2.dp.toPx(), alpha = 1f - g)
        }
    })
}

/**
 * Left-aligned screen title with an optional subtitle, something right after the title ([afterTitle], like the logo)
 * and a trailing control in the corner; replaces the centred top bar.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ScreenHeader(title: String, subtitle: String? = null, afterTitle: (@Composable () -> Unit)? = null, trailing: (@Composable () -> Unit)? = null) {
    Row(
        Modifier
            .fillMaxWidth()
            .headerFade()
            .windowInsetsPadding(TopAppBarDefaults.windowInsets)
            .padding(start = 20.dp, end = 16.dp, top = 12.dp, bottom = 8.dp),
        verticalAlignment = Alignment.Bottom,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Column(Modifier.weight(1f)) {
            if (subtitle != null) {
                Text(subtitle, style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(title, style = MaterialTheme.typography.headlineLarge)
                afterTitle?.invoke()
            }
        }
        trailing?.invoke()
    }
}

/** Text-field colours: a solid tile fill in Alpine Night so the sky's stars never show inside a field. */
@Composable
fun alpineFieldColors(): TextFieldColors =
    if (isAlpineNight()) {
        OutlinedTextFieldDefaults.colors(
            focusedContainerColor = AlpineNight.Tile,
            unfocusedContainerColor = AlpineNight.Tile,
            disabledContainerColor = AlpineNight.Tile,
            errorContainerColor = AlpineNight.Tile,
        )
    } else {
        OutlinedTextFieldDefaults.colors()
    }

/**
 * The add button: a gold disc with a warm glow in Alpine Night, the standard FAB in Classic. When [icon] changes
 * (Athletes: + on Sessions, the flag on Races) the button squeezes and springs back while the old icon spins out and
 * the new one spins in. Drawn by hand (two icons, one progress): AnimatedContent here crashed inside the app's shared
 * transition layout ("Placement happened before lookahead").
 */
@Composable
fun AddButton(onClick: () -> Unit, contentDescription: String, icon: ImageVector = Icons.Filled.Add) {
    val pop = remember { Animatable(1f) }
    // 1 = the old icon fully shown, 0 = the new one; springs from 1 to 0 on each change.
    val swap = remember { Animatable(0f) }
    var shownIcon by remember { mutableStateOf(icon) }
    var oldIcon by remember { mutableStateOf<ImageVector?>(null) }
    LaunchedEffect(icon) {
        if (icon == shownIcon) return@LaunchedEffect
        oldIcon = shownIcon
        shownIcon = icon
        launch {
            pop.animateTo(0.82f, tween(90))
            pop.animateTo(1f, spring(dampingRatio = 0.35f, stiffness = 500f))
        }
        swap.snapTo(1f)
        swap.animateTo(0f, spring(dampingRatio = 0.6f, stiffness = 300f))
        oldIcon = null
    }
    val content: @Composable (Dp?) -> Unit = { size ->
        val sized = if (size != null) Modifier.size(size) else Modifier
        Box(contentAlignment = Alignment.Center) {
            // Both icons are always there (the old one invisible when idle): adding one mid-animation, as the button
            // left the screen, crashed the shared transition layout too.
            Icon(oldIcon ?: shownIcon, contentDescription = null, modifier = sized.graphicsLayer {
                val t = if (oldIcon == null) 0f else swap.value.coerceIn(0f, 1f)
                alpha = t; scaleX = 0.3f + 0.7f * t; scaleY = scaleX; rotationZ = 120f * (1f - t)
            })
            Icon(shownIcon, contentDescription = contentDescription, modifier = sized.graphicsLayer {
                val t = swap.value
                alpha = (1f - t).coerceIn(0f, 1f); scaleX = 1f - 0.7f * t; scaleY = scaleX; rotationZ = -120f * t
            })
        }
    }
    val scale = Modifier.graphicsLayer { scaleX = pop.value; scaleY = pop.value }
    if (!isAlpineNight()) {
        FloatingActionButton(onClick = onClick, modifier = scale) { content(null) }
        return
    }
    FloatingActionButton(
        onClick = onClick,
        containerColor = AlpineNight.Gold,
        contentColor = Color(0xFF2B1C00),
        shape = CircleShape,
        elevation = FloatingActionButtonDefaults.elevation(0.dp, 0.dp, 0.dp, 0.dp),
        modifier = scale.shadow(16.dp, CircleShape, ambientColor = AlpineNight.Gold, spotColor = AlpineNight.Gold),
    ) { content(28.dp) }
}

/**
 * Alpine Glass's glass, for any surface (clip it first): the scene behind blurred and tinted, a little deeper at the
 * bottom. Opaque, so whatever sits under it (e.g. a row's delete colour) stays hidden. A deep tint where nothing can be
 * blurred (e.g. in a dialog).
 */
@Composable
fun Modifier.glassPane(): Modifier {
    val haze = LocalBackdropHaze.current
    return (if (haze != null) hazeEffect(haze, GlassStyle) { inputScale = HazeInputScale.Auto } else background(AlpineNight.TileBottom))
        .background(Brush.verticalGradient(listOf(AlpineNight.GlassTop, AlpineNight.GlassBottom)))
}

/** The glass: the scene behind blurred and lightly tinted night blue, so the ridges' colours glow through. */
private val GlassStyle = HazeStyle(
    backgroundColor = AlpineNight.Tile,
    tint = HazeTint(Color(0x5C0E1640)),
    blurRadius = 28.dp,
    noiseFactor = 0f,
)

/** Room on the left of an Alpine Glass row for its trail. */
val TrailInset = 28.dp

/**
 * Alpine Glass: a list as a trail on the sky, like a run on a piste map: a faint line down the left with a dot at each
 * row, starting at the first row ([from]) and ending at the last ([to]); each row's stretch in its own [color]
 * (a lesson's rate, a month's paid state).
 */
fun Modifier.trail(
    color: Color,
    from: Boolean,
    to: Boolean,
    /**
     * Turns the row's stretch toward [toward] (0 to 1), e.g. red while a lesson is swiped away: the line goes solid and
     * thicker, the dot grows, and the row gets a wash of it. Read when drawing only.
     */
    toward: Color = color,
    amount: () -> Float = { 0f },
) = drawBehind {
    val a = amount()
    if (a > 0f) drawRect(toward.copy(alpha = 0.16f * a))
    val color = lerp(color, toward, a)
    val x = 30.dp.toPx()
    val mid = size.height / 2
    val line = color.copy(alpha = 0.35f + 0.65f * a)
    drawLine(line, Offset(x, if (from) mid else 0f), Offset(x, if (to) mid else size.height), strokeWidth = (2f + 1.5f * a).dp.toPx())
    drawCircle(color, radius = (4.5f + 2f * a) * density, center = Offset(x, mid))
}
