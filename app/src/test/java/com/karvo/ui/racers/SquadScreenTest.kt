package com.karvo.ui.racers

import android.content.Intent
import android.graphics.Bitmap
import android.os.Handler
import android.os.Looper
import android.view.PixelCopy
import android.view.View
import android.view.ViewGroup
import android.view.inspector.WindowInspector
import androidx.activity.compose.setContent
import androidx.compose.ui.platform.ViewRootForTest
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsNode
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getAllSemanticsNodes
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.text.AnnotatedString
import androidx.test.core.app.ApplicationProvider
import com.karvo.KarvoApp
import com.karvo.MainActivity
import com.karvo.R
import com.karvo.data.Racer
import com.karvo.data.ThemeChoice
import com.karvo.ui.theme.KarvoTheme
import java.time.Duration
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.android.controller.ActivityController
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import org.robolectric.shadows.ShadowChoreographer

/** Setup's sections, on the real page (#18). */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], qualifiers = "en-w411dp-h700dp")
class SquadScreenTest {
    private val app = ApplicationProvider.getApplicationContext<KarvoApp>()
    private lateinit var controller: ActivityController<MainActivity>

    @Before fun open() {
        ShadowChoreographer.setPaused(true) // the splash never stops animating
        ShadowChoreographer.setFrameDelay(Duration.ofMillis(16))
        app.container.claimUpdateCheck()
        runBlocking {
            listOf("Anna" to "Masters", "Bea" to "Masters", "Carlo" to "Under 14", "Dora" to "").forEach { (n, s) -> app.container.racerDao.save(Racer(name = n, section = s)) }
        }
        controller = Robolectric.buildActivity(MainActivity::class.java, Intent()).setup()
        controller.get().setContent { KarvoTheme(ThemeChoice.ALPINE_GLASS) { SquadScreen(onBack = {}) } }
    }

    @After fun close() {
        controller.close()
        repeat(20) { shadowOf(Looper.getMainLooper()).idleFor(Duration.ofMillis(16)); Thread.sleep(5) }
    }

    /** Frames, each really drawn: the list only has rows on a page that is. */
    private fun pump() = repeat(20) {
        shadowOf(Looper.getMainLooper()).idleFor(Duration.ofMillis(16))
        Thread.sleep(2) // the database answers from its own thread
        val page = controller.get().window.decorView
        val picture = Bitmap.createBitmap(page.width, page.height, Bitmap.Config.ARGB_8888)
        PixelCopy.request(controller.get().window, picture, {}, Handler(Looper.getMainLooper()))
        shadowOf(Looper.getMainLooper()).idle()
        picture.recycle()
    }

    /** The page's and its dialogs' nodes, the front window's last. */
    private fun nodes(): List<SemanticsNode> {
        fun roots(v: View): List<ViewRootForTest> =
            listOfNotNull(v as? ViewRootForTest) + ((v as? ViewGroup)?.let { g -> (0 until g.childCount).flatMap { roots(g.getChildAt(it)) } }.orEmpty())
        return WindowInspector.getGlobalWindowViews().flatMap(::roots).flatMap { it.semanticsOwner.getAllSemanticsNodes(mergingEnabled = true) }
    }

    private fun label(n: SemanticsNode) = n.config.getOrNull(SemanticsProperties.Text).orEmpty().joinToString(" ") { it.text }

    private fun find(text: String, match: (SemanticsNode) -> Boolean): SemanticsNode {
        repeat(40) { nodes().lastOrNull(match)?.let { return it }; pump() }
        error("no $text among ${nodes().map(::label).filter { it.isNotBlank() }}")
    }

    private fun button(text: String) = find(text) { it.config.contains(SemanticsActions.OnClick) && label(it) == text }
    private fun click(text: String) { button(text).config[SemanticsActions.OnClick].action!!.invoke(); pump() }
    private fun hold(text: String) { button(text).config[SemanticsActions.OnLongClick].action!!.invoke(); pump() }
    private fun type(text: String) { find("field") { it.config.contains(SemanticsActions.SetText) }.config[SemanticsActions.SetText].action!!.invoke(AnnotatedString(text)); pump() }
    private fun canSave() = !button(app.getString(R.string.save)).config.contains(SemanticsProperties.Disabled)
    private fun save() { click(app.getString(R.string.save)); Thread.sleep(100); pump() }
    private fun sections() = runBlocking { app.container.racerDao.observeAll().first() }.associate { it.name to it.section }

    @Test fun `a section is renamed for all its athletes, or joins another`() {
        click("Masters"); type("Seniors"); save()
        assertEquals(mapOf("Anna" to "Seniors", "Bea" to "Seniors", "Carlo" to "Under 14", "Dora" to ""), sections())
        click("Seniors"); type("under 14 "); save()
        assertEquals(mapOf("Anna" to "Under 14", "Bea" to "Under 14", "Carlo" to "Under 14", "Dora" to ""), sections())
    }

    @Test fun `athletes of different sections keep theirs until one is chosen`() {
        hold("Anna"); click("Carlo"); click(app.getString(R.string.racer_section))
        assertTrue(!canSave())
        type("X"); assertTrue(canSave())
        type(""); assertTrue(!canSave())
        click("Under 14"); save()
        assertEquals(mapOf("Anna" to "Under 14", "Bea" to "Masters", "Carlo" to "Under 14", "Dora" to ""), sections())
    }
}
