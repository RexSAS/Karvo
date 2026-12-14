package com.karvo.ui.racers

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Color as AndroidColor
import android.graphics.pdf.PdfRenderer
import android.os.Build
import android.os.ParcelFileDescriptor
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.calculatePan
import androidx.compose.foundation.gestures.calculateZoom
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.positionChanged
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.karvo.R
import com.karvo.data.RaceOriginals
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File

/** Longest side a page is drawn at: sharp when zoomed on small print, small enough for memory. */
private const val PAGE_PX = 2800

/**
 * A race's originals full screen: its PDF's pages or its photos, one per swipe, pinch or double-tap to zoom. Drawn
 * over the page it's put on; back closes it.
 */
@Composable
fun OriginalViewer(files: List<File>, onClose: () -> Unit) {
    BackHandler(onBack = onClose)
    val pdf = files.singleOrNull { it.name == RaceOriginals.PDF }
    val count by produceState(if (pdf == null) files.size else 0, pdf) {
        if (pdf != null) value = withContext(Dispatchers.IO) { runCatching { withPdf(pdf) { it.pageCount } }.getOrDefault(0) }
    }
    val pager = rememberPagerState { count }
    var zoomed by remember { mutableStateOf(false) }
    Box(Modifier.fillMaxSize().background(Color.Black).pointerInput(Unit) {}) {
        HorizontalPager(pager, userScrollEnabled = !zoomed, modifier = Modifier.fillMaxSize()) { i ->
            val image by produceState<ImageBitmap?>(null, i, pdf) {
                value = withContext(Dispatchers.IO) { runCatching { if (pdf != null) pdfPage(pdf, i) else photo(files[i]) }.getOrNull()?.asImageBitmap() }
            }
            val shown = image
            if (shown == null) Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) { CircularProgressIndicator() }
            else Zoomable(onZoomed = { if (pager.currentPage == i) zoomed = it }) { Image(shown, contentDescription = null, contentScale = ContentScale.Fit, modifier = Modifier.fillMaxSize()) }
        }
        Row(Modifier.fillMaxWidth().statusBarsPadding().padding(8.dp), verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onClose) { Icon(Icons.Filled.Close, contentDescription = stringResource(R.string.back), tint = Color.White) }
            if (count > 1) Text(stringResource(R.string.race_original_page, pager.currentPage + 1, count), color = Color.White, style = MaterialTheme.typography.titleMedium)
        }
    }
}

/** Pinch to zoom (1–6×) and drag while zoomed; double-tap zooms in or back out. One finger unzoomed is left to the pager. */
@Composable
private fun Zoomable(onZoomed: (Boolean) -> Unit, content: @Composable () -> Unit) {
    var scale by remember { mutableFloatStateOf(1f) }
    var offset by remember { mutableStateOf(Offset.Zero) }
    fun set(s: Float, o: Offset) { scale = s; offset = if (s <= 1f) Offset.Zero else o; onZoomed(s > 1f) }
    Box(
        Modifier.fillMaxSize()
            .pointerInput(Unit) { detectTapGestures(onDoubleTap = { at -> if (scale > 1f) set(1f, Offset.Zero) else set(3f, (Offset(size.width / 2f, size.height / 2f) - at) * 2f) }) }
            .pointerInput(Unit) {
                awaitEachGesture {
                    awaitFirstDown(requireUnconsumed = false)
                    do {
                        val event = awaitPointerEvent()
                        if (event.changes.size > 1 || scale > 1f) {
                            val s = (scale * event.calculateZoom()).coerceIn(1f, 6f)
                            // Kept so the page's edges never pull in past the screen's.
                            val maxX = size.width * (s - 1f) / 2f
                            val maxY = size.height * (s - 1f) / 2f
                            val o = offset + event.calculatePan()
                            set(s, Offset(o.x.coerceIn(-maxX, maxX), o.y.coerceIn(-maxY, maxY)))
                            event.changes.forEach { if (it.positionChanged()) it.consume() }
                        }
                    } while (event.changes.any { it.pressed })
                }
            }
            .graphicsLayer { scaleX = scale; scaleY = scale; translationX = offset.x; translationY = offset.y },
    ) { content() }
}

private fun <T> withPdf(file: File, use: (PdfRenderer) -> T): T =
    ParcelFileDescriptor.open(file, ParcelFileDescriptor.MODE_READ_ONLY).use { fd -> PdfRenderer(fd).use(use) }

private fun pdfPage(file: File, index: Int): Bitmap = withPdf(file) { r ->
    r.openPage(index).use { page ->
        val scale = PAGE_PX.toFloat() / maxOf(page.width, page.height)
        val bitmap = Bitmap.createBitmap((page.width * scale).toInt(), (page.height * scale).toInt(), Bitmap.Config.ARGB_8888)
        bitmap.eraseColor(AndroidColor.WHITE) // PDFs draw on paper, not on transparency
        page.render(bitmap, null, null, PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY)
        bitmap
    }
}

/** A page photo, upright as taken (Android 9+), scaled down to [PAGE_PX]. */
private fun photo(file: File): Bitmap? =
    if (Build.VERSION.SDK_INT >= 28) {
        android.graphics.ImageDecoder.decodeBitmap(android.graphics.ImageDecoder.createSource(file)) { d, info, _ ->
            val longest = maxOf(info.size.width, info.size.height)
            if (longest > PAGE_PX) d.setTargetSize(info.size.width * PAGE_PX / longest, info.size.height * PAGE_PX / longest)
        }
    } else {
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }.also { BitmapFactory.decodeFile(file.path, it) }
        var sample = 1
        while (maxOf(bounds.outWidth, bounds.outHeight) / (sample * 2) >= PAGE_PX) sample *= 2
        BitmapFactory.decodeFile(file.path, BitmapFactory.Options().apply { inSampleSize = sample })
    }
