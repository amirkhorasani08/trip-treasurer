package com.amirkhorasani.triptreasurer.ui

import android.content.res.ColorStateList
import android.graphics.Color
import android.os.Bundle
import android.view.View
import android.view.ViewGroup
import android.widget.ArrayAdapter
import android.widget.Toast
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.appcompat.app.AppCompatDelegate
import androidx.core.os.LocaleListCompat
import androidx.core.view.isVisible
import androidx.fragment.app.Fragment
import com.amirkhorasani.triptreasurer.App
import com.amirkhorasani.triptreasurer.R
import com.amirkhorasani.triptreasurer.data.Trip
import com.amirkhorasani.triptreasurer.data.TripRepository
import com.amirkhorasani.triptreasurer.databinding.ActivityMainBinding
import com.amirkhorasani.triptreasurer.databinding.DialogSettingsBinding
import com.amirkhorasani.triptreasurer.databinding.DialogTripEditBinding
import com.amirkhorasani.triptreasurer.databinding.DialogTripsBinding
import com.amirkhorasani.triptreasurer.databinding.ItemTripBinding
import com.amirkhorasani.triptreasurer.util.CalendarPrefs
import com.amirkhorasani.triptreasurer.util.CalendarType
import com.amirkhorasani.triptreasurer.util.Fmt
import com.amirkhorasani.triptreasurer.util.Texts
import com.amirkhorasani.triptreasurer.util.ThemeManager
import com.amirkhorasani.triptreasurer.util.ThemePalette
import com.amirkhorasani.triptreasurer.util.Ui
import com.google.android.material.dialog.MaterialAlertDialogBuilder

class MainActivity : AppCompatActivity() {

    private data class SwatchRef(
        val palette: ThemePalette,
        val container: View,
        val circle: View,
        val check: View
    )

    private lateinit var binding: ActivityMainBinding
    private lateinit var palette: ThemePalette
    private val repoListener: () -> Unit = { updateTripUi() }

    companion object {
        private const val TAG_FAMILIES = "tab_families"
        private const val TAG_EXPENSES = "tab_expenses"
        private const val TAG_SETTLEMENT = "tab_settlement"
        const val PREFS = TripRepository.PREFS_NAME
        const val KEY_LANG_CHOICE = "lang_choice"
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        palette = ThemeManager.applyTheme(this)
        super.onCreate(savedInstanceState)
        binding = ActivityMainBinding.inflate(layoutInflater)
        setContentView(binding.root)
        window.statusBarColor = palette.primary
        window.navigationBarColor = Color.WHITE

        TripRepository.init(this)

        binding.btnSettings.setOnClickListener { openSettingsDialog() }
        binding.tripSwitcher.setOnClickListener { openTripsDialog() }

        binding.bottomNav.setOnItemSelectedListener { item ->
            when (item.itemId) {
                R.id.nav_families -> showTab(TAG_FAMILIES) { FamiliesFragment() }
                R.id.nav_expenses -> showTab(TAG_EXPENSES) { ExpensesFragment() }
                R.id.nav_settlement -> showTab(TAG_SETTLEMENT) { SettlementFragment() }
                else -> return@setOnItemSelectedListener false
            }
            true
        }
        if (savedInstanceState == null) {
            binding.bottomNav.selectedItemId = R.id.nav_families
        }
        updateTripUi()
    }

    override fun onStart() {
        super.onStart()
        TripRepository.addListener(repoListener)
        updateTripUi()
    }

    override fun onStop() {
        TripRepository.removeListener(repoListener)
        super.onStop()
    }

    private fun showTab(tag: String, factory: () -> Fragment) {
        val current = supportFragmentManager.findFragmentById(R.id.container)
        if (current != null && current.tag == tag) return
        supportFragmentManager.beginTransaction()
            .setReorderingAllowed(true)
            .replace(R.id.container, factory(), tag)
            .commit()
    }

    private fun updateTripUi() {
        if (TripRepository.trips.isEmpty()) return
        val trip = TripRepository.activeTrip
        binding.tvTripSwitcher.text = if (trip.archived) {
            getString(R.string.trip_switcher_archived_fmt, trip.name, getString(R.string.trip_status_archived))
        } else {
            trip.name
        }
    }

    // ------------------------------------------------------------------ trips

    fun openTripsDialog() {
        val db = DialogTripsBinding.inflate(layoutInflater)
        val dialog = MaterialAlertDialogBuilder(this)
            .setTitle(R.string.trips_title)
            .setView(db.root)
            .setNegativeButton(R.string.close, null)
            .create()
        db.btnNewTrip.setOnClickListener {
            openTripEditorDialog(null) { renderTrips(db, dialog) }
        }
        dialog.setOnShowListener { renderTrips(db, dialog) }
        dialog.show()
        renderTrips(db, dialog)
    }

    private fun renderTrips(db: DialogTripsBinding, dialog: AlertDialog) {
        db.containerActive.removeAllViews()
        db.containerArchived.removeAllViews()
        val activeTrips = TripRepository.trips.filter { !it.archived }
        val archivedTrips = TripRepository.trips.filter { it.archived }
        for (t in activeTrips) db.containerActive.addView(buildTripCard(db.containerActive, db, dialog, t))
        for (t in archivedTrips) db.containerArchived.addView(buildTripCard(db.containerArchived, db, dialog, t))
        db.tvNoActiveTrips.isVisible = activeTrips.isEmpty()
        db.tvNoArchivedTrips.isVisible = archivedTrips.isEmpty()
    }

    private fun buildTripCard(
        parent: ViewGroup,
        db: DialogTripsBinding,
        dialog: AlertDialog,
        trip: Trip
    ): View {
        val cb = ItemTripBinding.inflate(layoutInflater, parent, false)
        cb.tvTripCardName.text = trip.name
        val selected = trip.id == TripRepository.activeTripId
        val badgeText: String
        val badgeBg: Int
        val badgeFg: Int
        if (selected) {
            badgeText = getString(R.string.trip_status_selected)
            badgeBg = palette.primary
            badgeFg = Color.WHITE
        } else if (trip.archived) {
            badgeText = getString(R.string.trip_status_archived)
            badgeBg = 0xFFE2E8F0.toInt()
            badgeFg = 0xFF334155.toInt()
        } else {
            badgeText = getString(R.string.trip_status_active)
            badgeBg = palette.soft
            badgeFg = palette.dark
        }
        cb.tvTripCardStatus.text = badgeText
        cb.tvTripCardStatus.background = Ui.pillBackground(this, badgeBg)
        cb.tvTripCardStatus.setTextColor(badgeFg)

        val tripCurrencies = trip.currencies.ifEmpty { listOf(TripRepository.defaultCurrency(this)) }
        val totalText = if (tripCurrencies.size <= 1) {
            Fmt.money(this, trip.expenses.sumOf { it.amount }, tripCurrencies.first())
        } else {
            getString(R.string.currency_count_fmt, Fmt.count(this, tripCurrencies.size))
        }
        cb.tvTripCardMeta.text = getString(
            R.string.trip_card_meta_fmt,
            getString(R.string.family_count_fmt, Fmt.count(this, trip.families.size)),
            getString(R.string.expense_count_short_fmt, Fmt.count(this, trip.expenses.size)),
            totalText
        )
        val dateStr = Texts.formatDate(this, trip.createdAt)
        cb.tvTripCardDate.text = if (trip.note.isBlank()) dateStr else "$dateStr • ${trip.note}"

        cb.root.setOnClickListener {
            TripRepository.selectTrip(trip.id)
            dialog.dismiss()
        }
        cb.btnTripArchive.setText(if (trip.archived) R.string.trip_action_reopen else R.string.trip_action_archive)
        cb.btnTripArchive.setOnClickListener {
            if (trip.archived) {
                TripRepository.setArchived(trip, false)
                renderTrips(db, dialog)
            } else {
                MaterialAlertDialogBuilder(this)
                    .setTitle(R.string.archive_trip_title)
                    .setMessage(getString(R.string.archive_trip_msg, trip.name))
                    .setNegativeButton(R.string.cancel, null)
                    .setPositiveButton(R.string.archive_trip_confirm) { _, _ ->
                        TripRepository.setArchived(trip, true)
                        renderTrips(db, dialog)
                    }
                    .show()
            }
        }
        cb.btnTripRename.setOnClickListener {
            openTripEditorDialog(trip) { renderTrips(db, dialog) }
        }
        cb.btnTripDelete.setOnClickListener {
            MaterialAlertDialogBuilder(this)
                .setTitle(R.string.delete_trip_title)
                .setMessage(getString(R.string.delete_trip_msg, trip.name))
                .setNegativeButton(R.string.cancel, null)
                .setPositiveButton(R.string.delete) { _, _ ->
                    TripRepository.deleteTrip(trip)
                    renderTrips(db, dialog)
                }
                .show()
        }
        return cb.root
    }

    fun openTripEditorDialog(trip: Trip?, onSaved: (() -> Unit)? = null) {
        val db = DialogTripEditBinding.inflate(layoutInflater)
        val defaultCurrency = TripRepository.defaultCurrency(this)
        if (trip != null) {
            db.etTripName.setText(trip.name)
            db.etTripMeta.setText(trip.note)
            val sep = getString(R.string.list_separator)
            val currencies = if (trip.currencies.isNotEmpty()) trip.currencies else listOf(defaultCurrency)
            db.etTripCurrencies.setText(currencies.joinToString(sep))
        } else {
            db.etTripCurrencies.setText(defaultCurrency)
        }
        val dialog = MaterialAlertDialogBuilder(this)
            .setTitle(if (trip == null) R.string.trip_edit_add_title else R.string.trip_edit_rename_title)
            .setView(db.root)
            .setNegativeButton(R.string.cancel, null)
            .setPositiveButton(R.string.save, null)
            .create()
        dialog.setOnShowListener {
            dialog.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener {
                db.tilTripName.error = null
                val name = db.etTripName.text?.toString()?.trim().orEmpty()
                if (name.isEmpty()) {
                    db.tilTripName.error = getString(R.string.error_trip_name_required)
                    return@setOnClickListener
                }
                val note = db.etTripMeta.text?.toString()?.trim().orEmpty()
                val currencies = TripRepository.parseCurrencies(
                    db.etTripCurrencies.text?.toString().orEmpty(),
                    defaultCurrency
                )
                if (trip == null) {
                    TripRepository.addTrip(name, note, currencies)
                } else {
                    TripRepository.updateTripInfo(trip, name, note, currencies)
                }
                dialog.dismiss()
                updateTripUi()
                onSaved?.invoke()
            }
        }
        dialog.show()
    }

    // ------------------------------------------------------------------ settings

    private fun openSettingsDialog() {
        val db = DialogSettingsBinding.inflate(layoutInflater)
        val dialog = MaterialAlertDialogBuilder(this)
            .setTitle(R.string.settings_title)
            .setView(db.root)
            .setNegativeButton(R.string.close, null)
            .create()

        val selected = ThemeManager.selected(this)
        val swatches = listOf(
            SwatchRef(ThemePalette.TEAL, db.swatchTeal, db.circleTeal, db.checkTeal),
            SwatchRef(ThemePalette.OCEAN, db.swatchOcean, db.circleOcean, db.checkOcean),
            SwatchRef(ThemePalette.VIOLET, db.swatchViolet, db.circleViolet, db.checkViolet),
            SwatchRef(ThemePalette.CORAL, db.swatchCoral, db.circleCoral, db.checkCoral),
            SwatchRef(ThemePalette.ROSE, db.swatchRose, db.circleRose, db.checkRose),
            SwatchRef(ThemePalette.SLATE, db.swatchSlate, db.circleSlate, db.checkSlate)
        )
        for (s in swatches) {
            s.circle.backgroundTintList = ColorStateList.valueOf(s.palette.primary)
            s.check.isVisible = s.palette == selected
            s.container.setOnClickListener {
                if (s.palette != ThemeManager.selected(this)) {
                    ThemeManager.setPalette(this, s.palette)
                    dialog.dismiss()
                    recreate()
                } else {
                    dialog.dismiss()
                }
            }
        }

        val prefs = getSharedPreferences(PREFS, MODE_PRIVATE)
        val currentLang = prefs.getString(KEY_LANG_CHOICE, "system") ?: "system"
        // Never use a tall radio list for 11 languages — a compact ExposedDropdownMenu shows
        // the current language and opens a scrollable list with every language's native name.
        val langChoices = listOf(
            "system" to getString(R.string.lang_system),
            "en" to getString(R.string.lang_en),
            "fa" to getString(R.string.lang_fa),
            "ar" to getString(R.string.lang_ar),
            "es" to getString(R.string.lang_es),
            "de" to getString(R.string.lang_de),
            "sv" to getString(R.string.lang_sv),
            "fr" to getString(R.string.lang_fr),
            "zh-CN" to getString(R.string.lang_zh),
            "ko" to getString(R.string.lang_ko),
            "ja" to getString(R.string.lang_ja)
        )
        val langCodes = langChoices.map { it.first }
        val langLabels = langChoices.map { it.second }
        val currentLangIndex = langCodes.indexOf(currentLang).coerceAtLeast(0)
        db.etLanguage.setAdapter(
            ArrayAdapter(this, android.R.layout.simple_list_item_1, langLabels.toTypedArray())
        )
        db.etLanguage.threshold = 0
        db.etLanguage.setText(langLabels[currentLangIndex], false)
        db.etLanguage.setOnItemClickListener { _, _, position, _ ->
            val choice = langCodes.getOrNull(position) ?: return@setOnItemClickListener
            if (choice == currentLang) return@setOnItemClickListener
            prefs.edit().putString(KEY_LANG_CHOICE, choice).apply()
            dialog.dismiss()
            applyLanguage(choice)
        }

        when (CalendarPrefs.selected(this)) {
            CalendarType.AUTO -> db.radioCalAuto.isChecked = true
            CalendarType.JALALI -> db.radioCalJalali.isChecked = true
            CalendarType.HIJRI -> db.radioCalHijri.isChecked = true
            CalendarType.GREGORIAN -> db.radioCalGregorian.isChecked = true
        }
        db.radioGroupCalendar.setOnCheckedChangeListener { _, checkedId ->
            val cal = when (checkedId) {
                R.id.radioCalJalali -> CalendarType.JALALI
                R.id.radioCalHijri -> CalendarType.HIJRI
                R.id.radioCalGregorian -> CalendarType.GREGORIAN
                else -> CalendarType.AUTO
            }
            if (cal == CalendarPrefs.selected(this)) return@setOnCheckedChangeListener
            CalendarPrefs.set(this, cal)
            dialog.dismiss()
            recreate()
        }

        db.btnResetAll.setOnClickListener {
            MaterialAlertDialogBuilder(this)
                .setTitle(R.string.reset_all_confirm_title)
                .setMessage(R.string.reset_all_confirm_msg)
                .setNegativeButton(R.string.cancel, null)
                .setPositiveButton(R.string.delete) { _, _ ->
                    TripRepository.clearAllData()
                    dialog.dismiss()
                    updateTripUi()
                    Toast.makeText(this, R.string.reset_all_done, Toast.LENGTH_SHORT).show()
                }
                .show()
        }
        dialog.show()
    }

    private fun applyLanguage(choice: String) {
        val locales = if (choice in App.SUPPORTED_LANGUAGE_TAGS) {
            LocaleListCompat.forLanguageTags(choice)
        } else {
            LocaleListCompat.getEmptyLocaleList()
        }
        AppCompatDelegate.setApplicationLocales(locales)
    }
}
