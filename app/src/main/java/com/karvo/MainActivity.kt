package com.karvo

import android.app.Activity
import android.app.ActivityOptions
import android.content.Context
import android.content.ContextWrapper
import android.content.Intent
import android.window.SplashScreen
import android.graphics.Color
import android.os.Build
import android.os.Bundle
import android.os.SystemClock
import androidx.activity.SystemBarStyle
import androidx.appcompat.app.AppCompatActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.karvo.data.ThemeChoice
import com.karvo.ui.KarvoNavHost
import com.karvo.ui.theme.KarvoTheme
import com.karvo.ui.theme.SPLASH_ANIMATION_MS
import com.karvo.ui.theme.animateSplashExit
import com.karvo.ui.theme.shouldKeepSplash
import com.karvo.widget.LessonWidget
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

class MainActivity : AppCompatActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        val splash = installSplashScreen()
        super.onCreate(savedInstanceState)
        enableAlpineBars()
        val container = (application as KarvoApp).container
        val settings = container.settingsRepository
        container.authenticator.attach(this)
        StoreUpdates.check(this, offer = savedInstanceState == null) // Play build: Play's update dialog, at every opening, when a newer version is out

        // Keep the splash until the theme setting is read, so the first frame already has the right theme.
        var startTheme: ThemeChoice? = null
        val startedAt = SystemClock.elapsedRealtime()
        lifecycleScope.launch { startTheme = settings.theme.first() }
        // Android 12+ animates the logo, so let the animation play out; older versions show it still.
        val minShowMs = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) SPLASH_ANIMATION_MS else 0L
        splash.setKeepOnScreenCondition {
            shouldKeepSplash(startTheme != null, SystemClock.elapsedRealtime() - startedAt, minShowMs)
        }
        var splashLeaving by mutableStateOf(false)
        splash.setOnExitAnimationListener { provider ->
            splashLeaving = true // the first screen rises in while the splash fades
            animateSplashExit(provider)
        }

        if (savedInstanceState == null) takeAddLesson(intent) // not again when the activity is recreated

        setContent {
            val theme by settings.theme.collectAsStateWithLifecycle(initialValue = startTheme ?: ThemeChoice.ALPINE_GLASS)
            LaunchedEffect(theme) {
                if (theme != ThemeChoice.CLASSIC) enableAlpineBars() else enableEdgeToEdge()
            }
            KarvoTheme(theme) { KarvoNavHost(splashLeaving, addLessonRequests) }
        }
    }

    /** Counts the widget's + taps; each new value opens a new lesson. */
    private var addLessonRequests by mutableIntStateOf(0)

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        takeAddLesson(intent)
    }

    private fun takeAddLesson(intent: Intent) {
        if (intent.getBooleanExtra(LessonWidget.EXTRA_ADD_LESSON, false)) addLessonRequests++
    }

    // The phone link is reachable while Karvo is in front; a connected PC keeps it alive via LinkService.
    // News from karvo.rxsas.it is looked for every time Karvo comes to the front.
    override fun onStart() {
        super.onStart()
        (application as KarvoApp).container.linkManager.onForeground()
        (application as KarvoApp).container.announcements.opened()
    }

    override fun onStop() {
        (application as KarvoApp).container.linkManager.onBackground()
        super.onStop()
    }

    override fun onDestroy() {
        (application as KarvoApp).container.authenticator.detach(this)
        super.onDestroy()
    }

    companion object {
        /**
         * Starts Karvo afresh behind its splash, e.g. after a language change: Android would otherwise rebuild the
         * screen in place, black for a moment. Android 13+ shows the splash for this launch; older ones just restart.
         */
        fun restartWithSplash(context: Context) {
            val activity = generateSequence(context) { (it as? ContextWrapper)?.baseContext }.firstOrNull { it is Activity } as? Activity ?: return
            val intent = Intent(activity, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK)
            val options = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                ActivityOptions.makeBasic().setSplashScreenStyle(SplashScreen.SPLASH_SCREEN_STYLE_ICON).toBundle()
            } else {
                null
            }
            activity.startActivity(intent, options)
        }
    }

    /** Alpine Night is always dark, so system bar icons stay light regardless of the system setting. */
    private fun enableAlpineBars() =
        enableEdgeToEdge(SystemBarStyle.dark(Color.TRANSPARENT), SystemBarStyle.dark(Color.TRANSPARENT))
}
