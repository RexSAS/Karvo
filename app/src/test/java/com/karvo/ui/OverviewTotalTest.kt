package com.karvo.ui

import android.content.Intent
import android.graphics.Bitmap
import android.os.Handler
import android.os.Looper
import android.view.PixelCopy
import android.view.View
import android.view.ViewGroup
import androidx.activity.compose.setContent
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.ViewRootForTest
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getAllSemanticsNodes
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.unit.em
import androidx.test.core.app.ApplicationProvider
import com.karvo.KarvoApp
import com.karvo.MainActivity
import com.karvo.data.Lesson
import com.karvo.data.ThemeChoice
import com.karvo.ui.overview.OverviewScreen
import com.karvo.ui.theme.KarvoTheme
import com.karvo.ui.theme.bigDuration
import java.time.Duration
import java.time.LocalDate
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.android.controller.ActivityController
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import org.robolectric.shadows.ShadowChoreographer

/** Overview's big total from 100 hours: the minutes stay on the line of the hours, on a narrow phone too. */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], qualifiers = "en-w360dp-h700dp-xhdpi")
class OverviewTotalTest {
    private lateinit var controller: ActivityController<MainActivity>

    /** The frames after closing let the page finish, or the next test's page stays empty. */
    @After fun close() {
        if (!::controller.isInitialized) return
        controller.close()
        repeat(20) { shadowOf(Looper.getMainLooper()).idleFor(Duration.ofMillis(16)); Thread.sleep(5) }
    }

    @Test fun minutesAreSmallAfterAnyHours() {
        fun small(text: String) = bigDuration(text, Color.Gray).let { t -> t.spanStyles.filter { it.item.fontSize == .35.em }.joinToString("") { t.text.substring(it.start, it.end) } }
        assertEquals(" 30m", small("1h 30m"))
        assertEquals(" 45m", small("288h 45m"))
        assertEquals("", small("45m")) // no hours: the minutes are the big number
    }

    @Test fun minutesFitNextToThreeDigitHours() {
        val app = ApplicationProvider.getApplicationContext<KarvoApp>()
        ShadowChoreographer.setPaused(true) // the splash never stops animating
        ShadowChoreographer.setFrameDelay(Duration.ofMillis(16))
        app.container.claimUpdateCheck()
        // 12 lessons of 24 h and one of 45 min: 288h 45m.
        runBlocking { (List(12) { 24 * 60 } + 45).forEach { app.container.lessonRepository.save(Lesson(date = LocalDate.now(), durationMinutes = it, student = "Anna")) } }
        controller = Robolectric.buildActivity(MainActivity::class.java, Intent()).setup()
        controller.get().setContent { KarvoTheme(ThemeChoice.ALPINE_GLASS) { OverviewScreen({}, {}, {}, {}) } }
        fun roots(v: View): List<ViewRootForTest> =
            listOfNotNull(v as? ViewRootForTest) + ((v as? ViewGroup)?.let { g -> (0 until g.childCount).flatMap { roots(g.getChildAt(it)) } }.orEmpty())
        // The first "288h 45m" on the page is the total.
        fun total() = roots(controller.get().window.decorView).flatMap { it.semanticsOwner.getAllSemanticsNodes(mergingEnabled = false) }
            .firstOrNull { n -> n.config.getOrNull(SemanticsProperties.Text)?.any { it.text.replace('\u00A0', ' ') == "288h 45m" } == true }
        repeat(80) {
            shadowOf(Looper.getMainLooper()).idleFor(Duration.ofMillis(16))
            Thread.sleep(2) // the database answers from its own thread
            val page = controller.get().window.decorView
            val picture = Bitmap.createBitmap(page.width, page.height, Bitmap.Config.ARGB_8888)
            PixelCopy.request(controller.get().window, picture, {}, Handler(Looper.getMainLooper()))
            shadowOf(Looper.getMainLooper()).idle()
        }
        val layouts = mutableListOf<TextLayoutResult>()
        checkNotNull(total()) { "no total on the page" }.config[SemanticsActions.GetTextLayoutResult].action!!(layouts)
        val layout = layouts.single()
        assertEquals(layout.layoutInput.text.length, layout.getLineEnd(0, visibleEnd = true))
        assertFalse(layout.didOverflowWidth)
    }
}
