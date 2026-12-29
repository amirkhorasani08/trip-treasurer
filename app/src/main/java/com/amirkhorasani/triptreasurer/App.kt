package com.amirkhorasani.triptreasurer

import android.app.Application
import androidx.appcompat.app.AppCompatDelegate
import androidx.core.os.LocaleListCompat
import com.amirkhorasani.triptreasurer.data.TripRepository

class App : Application() {
    override fun onCreate() {
        super.onCreate()
        TripRepository.init(this)

        // Default language is the system language. A user-picked language from Settings is re-applied here.
        val prefs = getSharedPreferences(TripRepository.PREFS_NAME, MODE_PRIVATE)
        val choice = prefs.getString("lang_choice", "system") ?: "system"
        val locales = when (choice) {
            "fa", "en", "ar" -> LocaleListCompat.forLanguageTags(choice)
            else -> LocaleListCompat.getEmptyLocaleList()
        }
        if (AppCompatDelegate.getApplicationLocales() != locales) {
            AppCompatDelegate.setApplicationLocales(locales)
        }
    }
}
