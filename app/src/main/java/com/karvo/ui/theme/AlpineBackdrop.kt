package com.karvo.ui.theme

import dev.chrisbanes.haze.hazeSource
import dev.chrisbanes.haze.HazeState
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.unit.Density
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AcUnit
import androidx.compose.material.icons.filled.Snowboarding
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.graphics.vector.rememberVectorPainter
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/** The nearest backdrop's scene, for glass tiles to blur; null outside one (e.g. in a dialog). */
val LocalBackdropHaze = staticCompositionLocalOf<HazeState?> { null }

/** The faint figure drawn above the ridges on a screen. */
enum class BackdropFigure { Snowboarder, Snowflakes, None }

/** How far each range scrolls per page, in screen widths: the nearer, the more (parallax). The pages go 0 to 3. */
internal const val FarPan = .14f
internal const val MidPan = .32f
internal const val NearPan = .55f
private const val LastPage = 3f

/**
 * One range as a long landscape: (x in screen widths from the left of the first page, height above the bottom in dp).
 * The first screen is the familiar ridge; past it the range goes on with new summits (fixed: same every time), far
 * enough to reach the last page with a margin, so swiping right always shows new mountains coming in.
 */
private fun panorama(first: List<Pair<Float, Float>>, pan: Float, seed: Int, valleys: ClosedFloatingPointRange<Float>,
                     peaks: ClosedFloatingPointRange<Float>, gap: ClosedFloatingPointRange<Float>): List<Pair<Float, Float>> {
    val random = kotlin.random.Random(seed)
    fun ClosedFloatingPointRange<Float>.pick() = start + random.nextFloat() * (endInclusive - start)
    val points = first.toMutableList()
    val until = 1.3f + LastPage * pan
    var peak = points[points.size - 1].second < points[points.size - 2].second
    while (points.last().first < until) {
        points += (points.last().first + gap.pick()) to (if (peak) peaks else valleys).pick()
        peak = !peak
    }
    return points
}

internal val FarRidge = panorama(listOf(
    0f to 195f, .078f to 220f, .144f to 202f, .244f to 252f, .311f to 224f, .389f to 268f, .489f to 214f,
    .567f to 240f, .656f to 208f, .75f to 260f, .833f to 224f, .917f to 246f, 1f to 220f,
), FarPan, seed = 11, valleys = 200f..222f, peaks = 238f..270f, gap = .06f..0.11f)
internal val MidRidge = panorama(listOf(
    0f to 148f, .1f to 182f, .194f to 152f, .306f to 198f, .417f to 146f, .517f to 176f, .628f to 130f, .728f to 170f, .861f to 126f, 1f to 168f,
), MidPan, seed = 23, valleys = 122f..150f, peaks = 165f..205f, gap = .09f..0.14f)
internal val NearRidge = panorama(listOf(
    0f to 90f, .122f to 118f, .267f to 80f, .417f to 130f, .572f to 74f, .728f to 108f, .867f to 68f, 1f to 96f,
), NearPan, seed = 37, valleys = 64f..86f, peaks = 100f..135f, gap = .12f..0.17f)

/** The sunlit left side of the far summits taller than their neighbours: summit, down the slope, back in. */
private val Alpenglow = FarRidge.indices.drop(1).dropLast(1)
    .filter { FarRidge[it].second > FarRidge[it - 1].second + 15f && FarRidge[it].second > FarRidge[it + 1].second + 15f }
    .map { i -> FarRidge[i].let { (x, h) -> listOf(x to h, x - .061f to h - 30f, x - .011f to h - 21f) } }

/** Height of the band the ridges are drawn in. */
private val RidgeBand = 270.dp

private fun Density.at(point: Pair<Float, Float>, size: Size) = Offset(point.first * size.width, size.height - point.second.dp.toPx())

/** One range's whole landscape, with a lead-in a fifth of a screen to the left, so overscrolling never opens a gap. */
private fun Density.ridgePath(points: List<Pair<Float, Float>>, size: Size) = Path().apply {
    moveTo(-size.width * .2f, size.height)
    lineTo(-size.width * .2f, at(points.first(), size).y)
    points.forEach { at(it, size).let { p -> lineTo(p.x, p.y) } }
    lineTo(points.last().first * size.width, size.height)
    close()
}

/** A ridge's own light: [top] at the first screen's highest summit, [bottom] at the bottom edge. */
private fun Density.ridgeLight(points: List<Pair<Float, Float>>, size: Size, top: Color, bottom: Color) =
    Brush.verticalGradient(listOf(top, bottom), startY = size.height - points.filter { it.first <= 1f }.maxOf { it.second }.dp.toPx(), endY = size.height)

/** Star positions as (x, y) fractions of the screen, with opacity; fixed so they never jump. All in the dark upper sky. */
private val Stars = listOf(
    Triple(.08f, .04f, .9f), Triple(.20f, .12f, .7f), Triple(.33f, .07f, .5f), Triple(.41f, .27f, .6f),
    Triple(.52f, .03f, .8f), Triple(.61f, .18f, .5f), Triple(.70f, .08f, .9f), Triple(.78f, .30f, .6f),
    Triple(.86f, .14f, 1f), Triple(.93f, .40f, .7f), Triple(.12f, .32f, .5f), Triple(.27f, .22f, .6f),
    Triple(.47f, .15f, .4f), Triple(.57f, .34f, .5f), Triple(.66f, .42f, .4f), Triple(.83f, .05f, .5f),
    Triple(.03f, .19f, .6f), Triple(.37f, .38f, .4f), Triple(.74f, .24f, .7f), Triple(.96f, .09f, .5f),
)

/** Alpine Night's sky, "first light": night at the top, blue hour, then the first warm light low on the left; stars above. */
private fun DrawScope.nightSky() {
    drawRect(Brush.verticalGradient(0f to AlpineNight.SkyTop, .42f to AlpineNight.SkyMid, .74f to AlpineNight.SkyBottom,
        .9f to AlpineNight.SkyHorizon, 1f to AlpineNight.SkyDawn))
    drawRect(Brush.radialGradient(listOf(AlpineNight.Alpenglow.copy(alpha = .34f), Color.Transparent),
        center = Offset(size.width * .25f, size.height * .8f), radius = size.height * .42f))
    Stars.forEachIndexed { i, (x, y, alpha) ->
        val r = if (i % 3 == 0) 1.6f else 1.1f
        drawCircle(Color.White.copy(alpha = alpha), radius = r * density, center = Offset(x * size.width, y * size.height))
    }
}

/**
 * The scene behind a screen. Alpine Night: the sky at first light over three ranges. Classic: two
 * faint ridges in the theme colour. Both can add a faint winter-sports [figure]. Purely decorative (hidden from
 * accessibility); [content] is drawn on top and should use transparent containers to let it show.
 * [drift] is how many pages the content has been swiped: the ranges scroll with it, the near one most.
 */
@Composable
fun AlpineBackdrop(figure: BackdropFigure, modifier: Modifier = Modifier, drift: () -> Float = { 0f }, content: @Composable () -> Unit) {
    val tint = MaterialTheme.colorScheme.primary
    val night = isAlpineNight()
    val still = reducedMotion()
    // Only Alpine Glass blurs the scene (recording it costs a little every frame).
    val haze = if (isAlpineGlass()) remember { HazeState() } else null
    Box(modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
        // The scene is the source the glass tiles above it blur (see AlpineTile).
        Box(Modifier.fillMaxSize().then(if (haze != null) Modifier.hazeSource(haze) else Modifier).clearAndSetSemantics {}) {
            if (night) Canvas(Modifier.fillMaxSize()) { nightSky() }
            // The ranges: one long landscape each, scrolling with the pages so new mountains come in as you swipe. Paths and
            // light are built once per size and theme and only slid each frame (new objects every frame stuttered).
            Spacer(
                Modifier.align(Alignment.BottomCenter).fillMaxWidth().height(RidgeBand).drawWithCache {
                    val far = ridgePath(FarRidge, size)
                    val mid = ridgePath(MidRidge, size)
                    val near = ridgePath(NearRidge, size)
                    val glints = Alpenglow.map { glint ->
                        Path().apply { at(glint[0], size).let { moveTo(it.x, it.y) }; glint.drop(1).forEach { p -> at(p, size).let { lineTo(it.x, it.y) } }; close() }
                    }
                    val farLight = ridgeLight(FarRidge, size, Color(0xFF5D62AC), Color(0xFF2C3478))
                    val midLight = if (night) ridgeLight(MidRidge, size, Color(0xFF2B3579), Color(0xFF161E52)) else SolidColor(tint.copy(alpha = 0.05f))
                    val nearLight = if (night) ridgeLight(NearRidge, size, Color(0xFF151D4C), AlpineNight.Ground) else SolidColor(tint.copy(alpha = 0.09f))
                    val glintColor = Color(0xFFF6B58E)
                    onDrawBehind {
                        val pages = if (still) 0f else drift().coerceIn(-.3f, LastPage + .3f)
                        if (night) {
                            translate(left = -pages * FarPan * size.width) {
                                drawPath(far, farLight)
                                glints.forEach { drawPath(it, glintColor, alpha = .62f) }
                            }
                        }
                        translate(left = -pages * MidPan * size.width) { drawPath(mid, midLight) }
                        translate(left = -pages * NearPan * size.width) { drawPath(near, nearLight) }
                    }
                },
            )
            Figure(figure, if (night) AlpineNight.Glacier else tint)
        }
        CompositionLocalProvider(LocalBackdropHaze provides haze) { content() }
    }
}

/** Just the [figure], for content that slides over a shared backdrop (e.g. a pager page). */
@Composable
fun BackdropFigureLayer(figure: BackdropFigure) {
    val tint = if (isAlpineNight()) AlpineNight.Glacier else MaterialTheme.colorScheme.primary
    Box(Modifier.fillMaxSize().clearAndSetSemantics {}) { Figure(figure, tint) }
}

@Composable
private fun BoxScope.Figure(figure: BackdropFigure, tint: Color) {
    when (figure) {
        BackdropFigure.Snowboarder -> Silhouette(rememberVectorPainter(Icons.Filled.Snowboarding), tint, 120.dp, Alignment.BottomStart, x = 24.dp, y = (-200).dp)
        BackdropFigure.Snowflakes -> {
            Silhouette(rememberVectorPainter(Icons.Filled.AcUnit), tint, 72.dp, Alignment.BottomEnd, x = (-36).dp, y = (-280).dp)
            Silhouette(rememberVectorPainter(Icons.Filled.AcUnit), tint, 40.dp, Alignment.BottomEnd, x = (-130).dp, y = (-370).dp)
            Silhouette(rememberVectorPainter(Icons.Filled.AcUnit), tint, 28.dp, Alignment.BottomStart, x = 48.dp, y = (-320).dp)
        }
        BackdropFigure.None -> Unit
    }
}

@Composable
private fun BoxScope.Silhouette(art: Painter, tint: Color, size: Dp, alignment: Alignment, x: Dp, y: Dp) {
    Icon(
        art,
        contentDescription = null,
        tint = tint.copy(alpha = 0.10f),
        modifier = Modifier.align(alignment).offset(x, y).size(size),
    )
}
