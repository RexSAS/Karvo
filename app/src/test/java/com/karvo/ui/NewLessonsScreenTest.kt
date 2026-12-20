package com.karvo.ui

import android.content.Intent
import android.graphics.Bitmap
import android.os.Handler
import android.os.Looper
import android.os.SystemClock
import android.view.MotionEvent
import android.view.PixelCopy
import android.view.View
import android.view.ViewGroup
import androidx.compose.ui.platform.ViewRootForTest
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsNode
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getAllSemanticsNodes
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.text.AnnotatedString
import androidx.test.core.app.ApplicationProvider
import com.karvo.BuildConfig
import com.karvo.KarvoApp
import com.karvo.MainActivity
import com.karvo.R
import com.karvo.data.Lesson
import com.karvo.domain.dayTitle
import com.karvo.widget.LessonWidget
import java.time.Duration
import java.time.LocalDate
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.android.controller.ActivityController
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import org.robolectric.shadows.ShadowChoreographer

/** The real page, with its animations running: rows come and go without a crash. */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], qualifiers = "en-w411dp-h700dp")
class NewLessonsScreenTest {
    private val app = ApplicationProvider.getApplicationContext<KarvoApp>()

    private lateinit var controller: ActivityController<MainActivity>
    private lateinit var activity: MainActivity

    @After fun close() {
        controller.close()
        repeat(20) { shadowOf(Looper.getMainLooper()).idleFor(Duration.ofMillis(16)); Thread.sleep(5) }
    }

    /** Frames, each really drawn: panels only animate, and fingers only land, on a page that is. */
    private fun pump(times: Int = 60) = repeat(times) {
        shadowOf(Looper.getMainLooper()).idleFor(Duration.ofMillis(16))
        Thread.sleep(2) // the database answers from its own thread
        val page = activity.window.decorView
        val picture = Bitmap.createBitmap(page.width, page.height, Bitmap.Config.ARGB_8888)
        PixelCopy.request(activity.window, picture, {}, Handler(Looper.getMainLooper()))
        shadowOf(Looper.getMainLooper()).idle()
        picture.recycle()
    }

    private fun nodes(): List<SemanticsNode> {
        fun roots(v: View): List<ViewRootForTest> =
            listOfNotNull(v as? ViewRootForTest) + ((v as? ViewGroup)?.let { g -> (0 until g.childCount).flatMap { roots(g.getChildAt(it)) } }.orEmpty())
        // Only the app's own window: an announcement from the site may be open in front of it.
        return roots(activity.window.decorView).flatMap { it.semanticsOwner.getAllSemanticsNodes(mergingEnabled = true) }
    }

    private fun label(n: SemanticsNode) = n.config.getOrNull(SemanticsProperties.Text).orEmpty().joinToString(" ") { it.text } +
        n.config.getOrNull(SemanticsProperties.ContentDescription).orEmpty().joinToString(" ")

    /** Lets frames pass until it's there (the app starts with a splash). */
    private fun find(what: String, match: (SemanticsNode) -> Boolean): SemanticsNode {
        repeat(40) { nodes().lastOrNull(match)?.let { return it }; pump(10) }
        error("no $what among ${nodes().map(::label).filter { it.isNotBlank() }}")
    }

    private fun click(text: String) = find(text) { it.config.contains(SemanticsActions.OnClick) && label(it).contains(text) }
        .config[SemanticsActions.OnClick].action!!.invoke()

    private fun act(student: String, action: String) = find(student) { it.config.contains(SemanticsActions.CustomActions) && label(it).startsWith(student) }
        .config[SemanticsActions.CustomActions].first { it.label == action }.action()

    /** A finger from the middle of the row: held still for [hold] frames, then moved by ([dx], [dy]). */
    private fun drag(student: String, hold: Int, dx: Float = 0f, dy: Float = 0f, eachFrame: () -> Unit = {}) {
        val row = find(student) { it.config.contains(SemanticsActions.CustomActions) && label(it).startsWith(student) }
        val view = (row.root as ViewRootForTest).view.rootView
        val from = row.boundsInWindow.center
        val start = SystemClock.uptimeMillis()
        fun send(action: Int, part: Float) {
            MotionEvent.obtain(start, SystemClock.uptimeMillis(), action, from.x + dx * part, from.y + dy * part, 0).let { view.dispatchTouchEvent(it); it.recycle() }
            pump(1); eachFrame()
        }
        send(MotionEvent.ACTION_DOWN, 0f)
        pump(hold)
        for (i in 1..12) send(MotionEvent.ACTION_MOVE, i / 12f)
        send(MotionEvent.ACTION_UP, 1f)
    }

    private fun students() = runBlocking { app.container.lessonRepository.allLessons() }.map { it.student }

    @Test fun `lessons are deleted, put back and moved while the page animates`() {
        // Frames only come when the clock moves: something on the page is always animating.
        ShadowChoreographer.setPaused(true)
        ShadowChoreographer.setFrameDelay(Duration.ofMillis(16))
        app.container.claimUpdateCheck()
        runBlocking {
            app.container.settingsRepository.setLastSeenVersion(BuildConfig.VERSION_NAME)
            listOf("Cara", "Bea", "Anna").forEach { app.container.lessonRepository.save(Lesson(date = LocalDate.now(), durationMinutes = 60, student = it)) }
        }
        System.setProperty("robolectric.pixelCopyRenderMode", "hardware")
        controller = Robolectric.buildActivity(MainActivity::class.java, Intent().putExtra(LessonWidget.EXTRA_ADD_LESSON, true))
        activity = controller.setup().get()
        pump(150)
        click(app.getString(R.string.badge_unlocked_ok)); pump() // the first hour earns a badge, shown over everything

        act("Bea", app.getString(R.string.delete)); pump()
        assertEquals(listOf("Anna", "Cara"), students())
        click(app.getString(R.string.undo)); pump()
        assertEquals(listOf("Anna", "Bea", "Cara"), students())
        act("Cara", app.getString(R.string.move_up)); pump()
        assertEquals(listOf("Anna", "Cara", "Bea"), students())
        // By hand: held and moved two places down, slid a little (it comes back), slid away.
        drag("Anna", hold = 40, dy = 2 * 64 * app.resources.displayMetrics.density); pump()
        assertEquals(listOf("Cara", "Bea", "Anna"), students())
        drag("Bea", hold = 0, dx = 60f); pump()
        assertEquals(3, students().size)
        drag("Bea", hold = 0, dx = 300f); pump()
        assertEquals(listOf("Cara", "Anna"), students())
        // One after the other, the second while the first is still shrinking; then the last one.
        act("Anna", app.getString(R.string.delete)); pump(5)
        act("Cara", app.getString(R.string.delete)); pump()
        assertTrue(students().isEmpty())

        // The box opens, is left, opens again; another day and back.
        click(app.getString(R.string.add_a_lesson)); pump(8)
        click(app.getString(R.string.cancel_lesson)); pump(8)
        click(app.getString(R.string.add_a_lesson)); pump()
        find("the name field") { it.config.contains(SemanticsActions.SetText) }.config[SemanticsActions.SetText].action!!.invoke(AnnotatedString("Dino"))
        pump(5); click(app.getString(R.string.next)); pump()
        click("1h 30m"); pump()
        click(app.getString(R.string.no_notes)); pump(5)
        // Opened, the whole of it is above Save.
        pump(); click("Dino 1h 30m"); pump()
        val save = find("Save") { label(it).startsWith("Save 1") }.boundsInRoot.top
        assertTrue(find("the notes") { it.config.contains(SemanticsActions.SetText) && label(it).startsWith(app.getString(R.string.notes)) }.boundsInRoot.bottom < save)
        click(dayTitle(LocalDate.now().minusDays(2))); pump(5)
        click(dayTitle(LocalDate.now())); pump()
        click(app.resources.getQuantityString(R.plurals.save_lessons, 1, 1, "1h 30m")); pump()
        assertEquals(listOf("Dino"), students())
    }
}
