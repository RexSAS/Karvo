package com.karvo.data

import android.content.Context
import com.karvo.domain.Glyph
import com.tom_roush.pdfbox.android.PDFBoxResourceLoader
import com.tom_roush.pdfbox.pdmodel.PDDocument
import com.tom_roush.pdfbox.text.PDFTextStripper
import com.tom_roush.pdfbox.text.TextPosition
import java.io.InputStream

/** Every glyph of a PDF with where it's drawn, for [com.karvo.domain.parseRaceResults]. */
fun readGlyphs(context: Context, pdf: InputStream): List<Glyph> {
    PDFBoxResourceLoader.init(context.applicationContext) // its font tables; once is enough, again is harmless
    return PDDocument.load(pdf).use { doc ->
    val glyphs = mutableListOf<Glyph>()
    val stripper = object : PDFTextStripper() {
        override fun processTextPosition(text: TextPosition) {
            glyphs += Glyph(currentPageNo, text.xDirAdj, text.yDirAdj, text.widthDirAdj, text.unicode.orEmpty())
        }
    }
    stripper.getText(doc) // walks every page, handing each glyph to processTextPosition
    glyphs
    }
}
