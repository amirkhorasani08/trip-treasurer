package com.amirkhorasani.triptreasurer

import android.app.Application
import androidx.appcompat.app.AppCompatDelegate
import androidx.core.os.LocaleListCompat
import com.amirkhorasani.triptreasurer.data.TripRepository

class App : Application() {
    companion object {
        /** BCP-47 tags of every language bundled with the app (values-en is the default). */
        val SUPPORTED_LANGUAGE_TAGS = setOf(
            "en", "fa", "ar", "es", "de", "sv", "fr", "zh-CN", "ko", "ja"
        )
        const val KEY_LANG_CHOICE = "lang_choice"
    }

    override fun onCreate() {
        super.onCreate()
        TripRepository.init(this)

        // Default language is the system language. A user-picked language from Settings is re-applied here.
        val prefs = getSharedPreferences(TripRepository.PREFS_NAME, MODE_PRIVATE)
        val choice = prefs.getString(KEY_LANG_CHOICE, "system") ?: "system"
        val locales = if (choice in SUPPORTED_LANGUAGE_TAGS) {
            LocaleListCompat.forLanguageTags(choice)
        } else {
            LocaleListCompat.getEmptyLocaleList()
        }
        if (AppCompatDelegate.getApplicationLocales() != locales) {
            AppCompatDelegate.setApplicationLocales(locales)
        }
    }
}
