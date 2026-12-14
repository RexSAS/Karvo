package com.karvo.data

import android.content.Context
import android.net.Uri
import java.io.File

/**
 * The originals a race's results were read from, kept on the phone so they can be shown again: its PDF
 * ("results.pdf") or its page photos ("page-01.jpg" …), in files/races/<race id>/. An import copies them into a
 * staging folder first (in the cache); saving the race moves them into its folder, replacing what was there.
 * Backups don't carry them: they are only what the results were read from.
 */
object RaceOriginals {
    const val PDF = "results.pdf"

    private fun root(context: Context) = File(context.filesDir, "races")

    fun of(context: Context, raceId: Long): List<File> = sorted(File(root(context), raceId.toString()))

    /** A new staging folder holding a copy of [pdf], or of [photos] as pages in order. */
    fun stage(context: Context, pdf: Uri? = null, photos: List<Uri> = emptyList()): File {
        val dir = File(context.cacheDir, "race-originals/${System.nanoTime()}").apply { mkdirs() }
        fun copy(uri: Uri, name: String) {
            context.contentResolver.openInputStream(uri)!!.use { input -> File(dir, name).outputStream().use { input.copyTo(it) } }
        }
        if (pdf != null) copy(pdf, PDF)
        photos.forEachIndexed { i, uri -> copy(uri, "page-%02d.jpg".format(i + 1)) }
        return dir
    }

    fun files(dir: File): List<File> = sorted(dir)

    /** The staged pages renamed into [order] (photo numbers, from 1, in the sheet's order), so they show in it. */
    fun reorder(dir: File, order: List<Int>) {
        val pages = files(dir)
        if (order.sorted() != pages.indices.map { it + 1 }) return
        val moved = order.map { n -> File(dir, "tmp-" + pages[n - 1].name).also { pages[n - 1].renameTo(it) } }
        moved.forEachIndexed { i, f -> f.renameTo(File(dir, "page-%02d.jpg".format(i + 1))) }
    }

    /** The race's originals become [staged]'s (which is emptied). */
    fun keep(context: Context, raceId: Long, staged: File) {
        val dir = File(root(context), raceId.toString())
        dir.deleteRecursively()
        dir.mkdirs()
        staged.listFiles().orEmpty().forEach { f -> f.copyTo(File(dir, f.name), overwrite = true) }
        staged.deleteRecursively()
    }

    fun delete(context: Context, raceId: Long) { File(root(context), raceId.toString()).deleteRecursively() }

    private fun sorted(dir: File): List<File> = dir.listFiles().orEmpty().filter { it.isFile }.sortedBy { it.name }
}
