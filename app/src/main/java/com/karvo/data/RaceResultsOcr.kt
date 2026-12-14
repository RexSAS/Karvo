package com.karvo.data

import android.content.Context
import android.graphics.RectF
import android.net.Uri
import com.google.mlkit.vision.common.InputImage
import com.google.mlkit.vision.text.Text
import com.google.mlkit.vision.text.TextRecognition
import com.google.mlkit.vision.text.latin.TextRecognizerOptions
import com.karvo.domain.Glyph
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException
import kotlin.math.abs
import kotlin.math.tan

/** How tall a recognised word is made, in PDF points, so the PDF parser's gaps fit a photo too. */
private const val WORD_HEIGHT = 7f

/**
 * The words of photos of a results sheet (one page each, in order), for [com.karvo.domain.parseRaceResults] with
 * fromPhoto = true. On-device text recognition; its rows are pieced together left to right
 * along their own tilt, each becoming one line, and words are scaled to about a PDF's size.
 */
suspend fun readPhotoGlyphs(context: Context, photos: List<Uri>): List<Glyph> {
    val recognizer = TextRecognition.getClient(TextRecognizerOptions.DEFAULT_OPTIONS)
    try {
        return photos.flatMapIndexed { page, uri ->
            val text = recognizer.read(InputImage.fromFilePath(context, uri))
            photoGlyphs(text, page + 1)
        }
    } finally {
        recognizer.close()
    }
}

private suspend fun com.google.mlkit.vision.text.TextRecognizer.read(image: InputImage): Text = suspendCancellableCoroutine { cont ->
    process(image).addOnSuccessListener { cont.resume(it) }.addOnFailureListener { cont.resumeWithException(it) }
}

/** A point turned by [cos]/[sin] (undoing the page's turn), as a pair. */
private fun turn(x: Float, y: Float, cos: Float, sin: Float) = (x * cos + y * sin) to (-x * sin + y * cos)

/** A box around [points] after the page's turn is undone. */
private fun turnedBox(points: Array<android.graphics.Point>?, cos: Float, sin: Float): RectF? {
    if (points.isNullOrEmpty()) return null
    val turned = points.map { turn(it.x.toFloat(), it.y.toFloat(), cos, sin) }
    return RectF(turned.minOf { it.first }, turned.minOf { it.second }, turned.maxOf { it.first }, turned.maxOf { it.second })
}

/** A recognised line, in the page's own upright frame: its box, and how much it still tilts. */
private class Piece(val line: Text.Line, val box: RectF, val tilt: Float) {
    val cx = box.centerX()
    val cy = box.centerY()
}

private fun photoGlyphs(text: Text, page: Int): List<Glyph> {
    val lines = text.textBlocks.flatMap { it.lines }.filter { it.cornerPoints != null }
    if (lines.isEmpty()) return emptyList()
    // The sheet may lie at any angle in the photo (even sideways, the phone held across): turn the page by its text's
    // typical angle so its rows run left to right, as they do on paper.
    val pageAngle = lines.map { it.angle }.sorted()[lines.size / 2]
    val rad = Math.toRadians(pageAngle.toDouble())
    val cos = kotlin.math.cos(rad).toFloat()
    val sin = kotlin.math.sin(rad).toFloat()
    val pieces = lines.mapNotNull { l -> turnedBox(l.cornerPoints, cos, sin)?.let { Piece(l, it, l.angle - pageAngle) } }
    val heights = pieces.map { it.box.height() }.sorted()
    val h = heights.getOrNull(heights.size / 2)?.takeIf { it > 0f } ?: return emptyList()
    // A photo's rows are straight but each tilts its own way (perspective), and the recognizer cuts them at wide gaps.
    // So rows are chained left to right: a piece joins the row whose last piece, followed along its tilt, reaches it.
    class Row(first: Piece) { val pieces = mutableListOf(first); var slope = 0f }
    val rows = mutableListOf<Row>()
    for (p in pieces.sortedBy { it.box.left }) {
        val best = rows.filter { r -> r.pieces.last().box.right <= p.box.left + h }.minByOrNull { r ->
            val last = r.pieces.last()
            abs(last.cy + r.slope * (p.cx - last.cx) - p.cy)
        }?.takeIf { r -> val last = r.pieces.last(); abs(last.cy + r.slope * (p.cx - last.cx) - p.cy) < h * 0.6f }
        if (best == null) rows += Row(p) else best.pieces += p
        // A long piece knows the row's tilt better than the page does.
        val row = best ?: rows.last()
        if (p.line.elements.size >= 3 && p.box.width() > 6 * h) row.slope = tan(Math.toRadians(p.tilt.toDouble())).toFloat()
    }
    // Rows top to bottom (where they meet the page's left edge), each its own line for the parser.
    val scale = WORD_HEIGHT / h
    return rows.sortedBy { r -> r.pieces.first().let { it.cy - r.slope * it.cx } }.flatMapIndexed { i, r ->
        r.pieces.flatMap { p ->
            p.line.elements.mapNotNull { e ->
                turnedBox(e.cornerPoints, cos, sin)?.let { b -> Glyph(page, b.left * scale, i * 10f, b.width() * scale, e.text, word = true) }
            }
        }
    }
}
