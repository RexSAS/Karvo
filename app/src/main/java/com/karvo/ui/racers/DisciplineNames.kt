package com.karvo.ui.racers

import android.content.res.Configuration
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import com.karvo.R
import java.util.Locale

/** The languages Karvo speaks (values/ is English). */
private val APP_LOCALES = listOf(Locale.ENGLISH, Locale.ITALIAN)

/**
 * What to show for a stored discipline: a default one, in whatever language it was stored, shows in the current
 * language ([current]); one the user named or renamed shows as written.
 */
internal fun localizeDiscipline(name: String, current: List<String>, defaultsByLanguage: List<List<String>>): String {
    for (defaults in defaultsByLanguage) {
        val i = defaults.indexOf(name)
        if (i >= 0) return current.getOrElse(i) { name }
    }
    return name
}

/** [localizeDiscipline] for the app's language now; changes with it. */
@Composable
fun rememberDisciplineLabel(): (String) -> String {
    val context = LocalContext.current
    val config = LocalConfiguration.current
    return remember(context, config) {
        val current = context.resources.getStringArray(R.array.default_disciplines).toList()
        val all = APP_LOCALES.map { locale ->
            context.createConfigurationContext(Configuration(config).apply { setLocale(locale) }).resources.getStringArray(R.array.default_disciplines).toList()
        }
        val toLabel: (String) -> String = { name -> localizeDiscipline(name, current, all) }
        toLabel
    }
}
