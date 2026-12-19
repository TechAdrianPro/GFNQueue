package pl.xadix0wy.gfnqueue

import android.content.Context
import android.content.res.Configuration
import android.content.res.Resources
import java.util.Locale

object LocaleHelper {
    fun attachBaseContext(context: Context): Context {
        val locale = getLocale(context)
        val configuration = Configuration(context.resources.configuration)
        configuration.setLocale(locale)
        configuration.setLayoutDirection(locale)
        Locale.setDefault(locale)
        return context.createConfigurationContext(configuration)
    }

    @Suppress("DEPRECATION")
    fun applyLanguage(context: Context) {
        val locale = getLocale(context)
        val configuration = Configuration(context.resources.configuration)
        configuration.setLocale(locale)
        configuration.setLayoutDirection(locale)
        Locale.setDefault(locale)
        context.resources.updateConfiguration(configuration, context.resources.displayMetrics)
    }

    fun getLocale(context: Context): Locale {
        val selected = context.getSharedPreferences(OverlayPreferences.NAME, Context.MODE_PRIVATE)
            .getString(OverlayPreferences.LANGUAGE, OverlayPreferences.DEFAULT_LANGUAGE)
        return when (selected) {
            OverlayPreferences.LANGUAGE_POLISH -> Locale.forLanguageTag("pl")
            OverlayPreferences.LANGUAGE_ENGLISH -> Locale.ENGLISH
            else -> {
                val systemLanguage = Resources.getSystem().configuration.locales.get(0).language
                if (systemLanguage == "pl") Locale.forLanguageTag("pl") else Locale.ENGLISH
            }
        }
    }
}
