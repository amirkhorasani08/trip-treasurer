package com.amirkhorasani.triptreasurer.ui

import android.content.ActivityNotFoundException
import android.content.ClipData
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.net.Uri
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ArrayAdapter
import android.widget.TextView
import android.widget.Toast
import androidx.core.content.ContextCompat
import androidx.core.content.FileProvider
import androidx.core.content.res.ResourcesCompat
import androidx.core.view.isVisible
import androidx.core.widget.doAfterTextChanged
import androidx.fragment.app.Fragment
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.amirkhorasani.triptreasurer.R
import com.amirkhorasani.triptreasurer.data.Family
import com.amirkhorasani.triptreasurer.data.FamilySummary
import com.amirkhorasani.triptreasurer.data.SettlementMode
import com.amirkhorasani.triptreasurer.data.Transfer
import com.amirkhorasani.triptreasurer.data.Trip
import com.amirkhorasani.triptreasurer.data.TripRepository
import com.amirkhorasani.triptreasurer.databinding.DialogShareChoiceBinding
import com.amirkhorasani.triptreasurer.databinding.ExportSettlementImageBinding
import com.amirkhorasani.triptreasurer.databinding.FragmentSettlementBinding
import com.amirkhorasani.triptreasurer.databinding.ItemCurrencyRateBinding
import com.amirkhorasani.triptreasurer.databinding.ItemCurrencySectionBinding
import com.amirkhorasani.triptreasurer.databinding.ItemExportCurrencySectionBinding
import com.amirkhorasani.triptreasurer.databinding.ItemSettlementFamilyBinding
import com.amirkhorasani.triptreasurer.databinding.ItemTransferBinding
import com.amirkhorasani.triptreasurer.util.Fmt
import com.amirkhorasani.triptreasurer.util.Num
import com.amirkhorasani.triptreasurer.util.Texts
import com.amirkhorasani.triptreasurer.util.ThemeManager
import com.amirkhorasani.triptreasurer.util.ThousandsTextWatcher
import com.amirkhorasani.triptreasurer.util.Ui
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import java.io.File
import java.io.FileOutputStream
import kotlin.math.abs

data class SettleRow(val summary: FamilySummary, val balance: Long)

internal const val TAG_NUMERIC_CELL = "tt_numeric_cell"
private const val KEY_SETTLEMENT_MODE = "settlement_mode"

class SettlementFragment : Fragment() {

    private var _binding: FragmentSettlementBinding? = null
    private val binding get() = _binding!!
    private var mode: SettlementMode = SettlementMode.PER_CURRENCY
    private var buildingUi = false
    private var updatingRates = false
    private val refreshListener: () -> Unit = { refresh() }

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentSettlementBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        val prefs = requireContext().getSharedPreferences(TripRepository.PREFS_NAME, Context.MODE_PRIVATE)
        mode = SettlementMode.fromId(prefs.getString(KEY_SETTLEMENT_MODE, SettlementMode.PER_CURRENCY.id))
        binding.btnReopen.setOnClickListener {
            TripRepository.setArchived(TripRepository.activeTrip, false)
        }
        binding.btnShareReport.setOnClickListener { openShareChoice() }
        binding.btnCalculationTable.setOnClickListener {
            val ctx = context ?: return@setOnClickListener
            openCalculationTableDialog(ctx, TripRepository.activeTrip)
        }
        binding.toggleCurrencyMode.addOnButtonCheckedListener { _, checkedId, isChecked ->
            if (!isChecked || buildingUi) return@addOnButtonCheckedListener
            val newMode = if (checkedId == R.id.btnModeUnified) SettlementMode.UNIFIED else SettlementMode.PER_CURRENCY
            if (newMode != mode) {
                mode = newMode
                val ctx = context ?: return@addOnButtonCheckedListener
                ctx.getSharedPreferences(TripRepository.PREFS_NAME, Context.MODE_PRIVATE)
                    .edit().putString(KEY_SETTLEMENT_MODE, mode.id).apply()
                refresh()
            }
        }
        refresh()
    }

    override fun onStart() {
        super.onStart()
        TripRepository.addListener(refreshListener)
        refresh()
    }

    override fun onStop() {
        TripRepository.removeListener(refreshListener)
        super.onStop()
    }

    override fun onDestroyView() {
        _binding = null
        super.onDestroyView()
    }

    private fun refresh() {
        val b = _binding ?: return
        val ctx = context ?: return
        val trip = TripRepository.activeTrip

        b.archivedBanner.isVisible = trip.archived

        val hasData = trip.families.isNotEmpty()
        b.emptyState.isVisible = !hasData
        b.contentRoot.isVisible = hasData
        if (!hasData) {
            b.containerSections.removeAllViews()
            return
        }

        val multi = trip.currencies.size >= 2
        b.toggleCurrencyMode.isVisible = multi
        if (!multi) mode = SettlementMode.PER_CURRENCY
        buildingUi = true
        if (multi) {
            b.toggleCurrencyMode.check(if (mode == SettlementMode.UNIFIED) R.id.btnModeUnified else R.id.btnModePerCurrency)
        }
        buildingUi = false

        val unified = multi && mode == SettlementMode.UNIFIED
        b.unifiedPanel.isVisible = unified
        if (unified) {
            bindUnifiedPanel(trip)
        } else {
            b.containerRates.removeAllViews()
        }

        b.heroCard.background = Ui.heroBackground(ctx)
        renderGroups(trip)
    }

    private fun bindUnifiedPanel(trip: Trip) {
        val b = _binding ?: return
        val ctx = context ?: return
        val currencies = trip.currencies
        if (currencies.size < 2) return
        val base = TripRepository.baseCurrencyOf(trip)

        b.etBaseCurrency.setAdapter(ArrayAdapter(ctx, android.R.layout.simple_list_item_1, currencies.toTypedArray()))
        b.etBaseCurrency.threshold = 0
        b.etBaseCurrency.setText(base, false)
        b.etBaseCurrency.setOnItemClickListener { _, _, position, _ ->
            if (position in currencies.indices) {
                val picked = currencies[position]
                if (picked != TripRepository.baseCurrencyOf(trip)) {
                    TripRepository.setBaseCurrency(trip, picked)
                }
            }
        }

        b.containerRates.removeAllViews()
        updatingRates = true
        for (c in currencies) {
            if (c == base) continue
            val row = ItemCurrencyRateBinding.inflate(layoutInflater, b.containerRates, false)
            row.tvRatePrefix.text = ctx.getString(R.string.rate_row_prefix_fmt, c)
            row.tilRate.hint = base
            // Live 3-digit thousand grouping of the integer part while keeping decimals intact.
            row.etRate.addTextChangedListener(ThousandsTextWatcher(row.etRate, allowDecimals = true))
            val existing = trip.exchangeRates[c]
            if (existing != null && existing.isFinite() && existing > 0.0) {
                row.etRate.setText(Fmt.digits(ctx, Num.decimal(existing)))
            }
            row.etRate.doAfterTextChanged { text ->
                if (updatingRates) return@doAfterTextChanged
                val raw = text?.toString().orEmpty().trim()
                val v = Num.parseDouble(raw)
                if (raw.isEmpty()) {
                    trip.exchangeRates.remove(c)
                    TripRepository.save()
                } else if (v != null && v.isFinite() && v > 0.0) {
                    trip.exchangeRates[c] = v
                    TripRepository.save()
                }
                // Live refresh of the converted total and the settlement sections (rate rows stay intact).
                renderGroups(trip)
            }
            b.containerRates.addView(row.root)
        }
        updatingRates = false
    }

    private fun renderGroups(trip: Trip) {
        val b = _binding ?: return
        val ctx = context ?: return
        val multi = trip.currencies.size >= 2
        val unified = multi && mode == SettlementMode.UNIFIED
        val groups = TripRepository.calcGroups(trip, mode)
        val totalShares = trip.families.sumOf { it.shares }

        val heroGroup = if (unified) {
            groups.firstOrNull()
        } else {
            groups.firstOrNull { it.rows.isNotEmpty() } ?: groups.firstOrNull()
        }
        if (heroGroup != null) {
            val total = heroGroup.rows.sumOf { it.amount }
            b.tvHeroTotal.text = Fmt.moneyAdaptive(ctx, total, heroGroup.currency, heroGroup.wholeUnits)
            b.chipShares.text = ctx.getString(R.string.settlement_chip_shares_fmt, Fmt.share(ctx, totalShares))
            b.chipUnit.text = if (totalShares > 0.0) {
                ctx.getString(
                    R.string.settlement_chip_unit_fmt,
                    Fmt.moneyAdaptive(ctx, total / totalShares, heroGroup.currency, wholeUnits = false)
                )
            } else {
                ctx.getString(R.string.settlement_chip_unit_fmt, "—")
            }
        }

        b.containerSections.removeAllViews()
        for (g in groups) {
            val sb = ItemCurrencySectionBinding.inflate(layoutInflater, b.containerSections, false)
            if (unified) {
                sb.tvSectionTitle.text = ctx.getString(R.string.unified_section_title_fmt, g.currency)
            } else {
                sb.tvSectionTitle.text = ctx.getString(
                    R.string.settlement_section_with_currency_fmt,
                    ctx.getString(R.string.settlement_section),
                    g.currency
                )
            }
            val total = g.rows.sumOf { it.amount }
            sb.tvSectionTotal.text = ctx.getString(
                R.string.section_total_fmt,
                Fmt.moneyAdaptive(ctx, total, g.currency, g.wholeUnits)
            )
            val hasTreasurer = g.treasurerFamilyId != null
            sb.cardTreasurerPool.isVisible = hasTreasurer
            if (hasTreasurer) {
                val treasurerName = g.summaries.firstOrNull { it.family.id == g.treasurerFamilyId }?.family?.name ?: "—"
                sb.tvPoolTitle.text = ctx.getString(R.string.settlement_pool_title_fmt, treasurerName)
                sb.tvPoolAmount.text = ctx.getString(
                    R.string.settlement_pool_received_fmt,
                    Fmt.moneyAdaptive(ctx, g.poolReceived, g.currency, g.wholeUnits)
                )
                sb.tvPoolHint.isVisible = !trip.archived
                sb.tvPoolHint.text = ctx.getString(R.string.settlement_pool_edit_hint)
            }
            val summaryAdapter = SettlementAdapter(
                g.currency,
                g.wholeUnits,
                g.treasurerFamilyId,
                !trip.archived,
                onEditContribution = { fam -> openEditContributionDialog(ctx, trip, fam) }
            )
            sb.rvSectionSummary.layoutManager = LinearLayoutManager(ctx)
            sb.rvSectionSummary.adapter = summaryAdapter
            summaryAdapter.submit(g.summaries.map { SettleRow(it, g.balances[it.family.id] ?: 0L) })
            val transferAdapter = TransferAdapter(g.currency)
            sb.rvSectionTransfers.layoutManager = LinearLayoutManager(ctx)
            sb.rvSectionTransfers.adapter = transferAdapter
            transferAdapter.submit(g.transfers, trip.name)
            sb.cardSectionAllSettled.isVisible = g.transfers.isEmpty()
            sb.rvSectionTransfers.isVisible = g.transfers.isNotEmpty()
            b.containerSections.addView(sb.root)
        }
        updateUnifiedSummary(trip)
    }

    private fun updateUnifiedSummary(trip: Trip) {
        val b = _binding ?: return
        val ctx = context ?: return
        if (trip.currencies.size < 2 || mode != SettlementMode.UNIFIED) return
        b.tvUnifiedTotal.text = Texts.unifiedTotalText(ctx, trip)
        val breakdown = Texts.unifiedBreakdownText(ctx, trip)
        b.tvUnifiedBreakdown.isVisible = breakdown.isNotBlank()
        b.tvUnifiedBreakdown.text = breakdown
    }

    // ------------------------------------------------------------------ sharing

    private fun openShareChoice() {
        val ctx = context ?: return
        val db = DialogShareChoiceBinding.inflate(layoutInflater)
        val dialog = MaterialAlertDialogBuilder(ctx)
            .setTitle(R.string.share_choice_title)
            .setView(db.root)
            .setNegativeButton(R.string.cancel, null)
            .create()
        db.cardShareText.setOnClickListener {
            dialog.dismiss()
            shareReport()
        }
        db.cardShareImage.setOnClickListener {
            dialog.dismiss()
            shareSettlementImage()
        }
        db.cardSharePdf.setOnClickListener {
            dialog.dismiss()
            shareSettlementPdf()
        }
        dialog.show()
    }

    private fun shareReport() {
        val ctx = context ?: return
        val trip = TripRepository.activeTrip
        val effectiveMode = if (trip.currencies.size >= 2) mode else SettlementMode.PER_CURRENCY
        val text = Texts.buildReport(ctx, trip, effectiveMode)
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_SUBJECT, ctx.getString(R.string.share_subject))
            putExtra(Intent.EXTRA_TEXT, text)
        }
        try {
            startActivity(Intent.createChooser(intent, ctx.getString(R.string.share_chooser_title)))
        } catch (e: ActivityNotFoundException) {
            Toast.makeText(ctx, R.string.share_no_app, Toast.LENGTH_SHORT).show()
        }
    }

    private fun shareSettlementImage() {
        val ctx = context ?: return
        val trip = TripRepository.activeTrip
        val effectiveMode = if (trip.currencies.size >= 2) mode else SettlementMode.PER_CURRENCY
        try {
            val dir = File(ctx.cacheDir, "shared")
            if (!dir.exists()) dir.mkdirs()
            val file = File(dir, "settlement.png")
            val bitmap = renderSettlementBitmap(ctx, trip, effectiveMode)
            try {
                FileOutputStream(file).use { out ->
                    if (!bitmap.compress(Bitmap.CompressFormat.PNG, 100, out)) {
                        throw IllegalStateException("PNG encoding failed")
                    }
                }
            } finally {
                bitmap.recycle()
            }
            val uri = FileProvider.getUriForFile(ctx, ctx.packageName + ".fileprovider", file)
            val intent = Intent(Intent.ACTION_SEND).apply {
                type = "image/png"
                putExtra(Intent.EXTRA_STREAM, uri)
                putExtra(Intent.EXTRA_SUBJECT, ctx.getString(R.string.share_image_subject))
                clipData = ClipData.newUri(ctx.contentResolver, "settlement", uri)
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            startActivity(Intent.createChooser(intent, ctx.getString(R.string.share_image_chooser_title)))
        } catch (e: OutOfMemoryError) {
            Toast.makeText(ctx, R.string.share_image_error, Toast.LENGTH_SHORT).show()
        } catch (e: Exception) {
            Toast.makeText(ctx, R.string.share_image_error, Toast.LENGTH_SHORT).show()
        }
    }

    private fun shareSettlementPdf() {
        val ctx = context ?: return
        val trip = TripRepository.activeTrip
        val effectiveMode = if (trip.currencies.size >= 2) mode else SettlementMode.PER_CURRENCY
        try {
            val dir = File(ctx.cacheDir, "shared")
            if (!dir.exists()) dir.mkdirs()
            val file = File(dir, "settlement-report.pdf")
            val bytes = PdfExports.settlementReportPdf(ctx, trip, effectiveMode)
            FileOutputStream(file).use { it.write(bytes) }
            val uri = FileProvider.getUriForFile(ctx, ctx.packageName + ".fileprovider", file)
            val intent = Intent(Intent.ACTION_SEND).apply {
                type = "application/pdf"
                putExtra(Intent.EXTRA_STREAM, uri)
                putExtra(Intent.EXTRA_SUBJECT, ctx.getString(R.string.share_pdf_subject))
                clipData = ClipData.newUri(ctx.contentResolver, "settlement-pdf", uri)
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            startActivity(Intent.createChooser(intent, ctx.getString(R.string.share_pdf_chooser_title)))
        } catch (e: OutOfMemoryError) {
            Toast.makeText(ctx, R.string.share_pdf_error, Toast.LENGTH_SHORT).show()
        } catch (e: Exception) {
            Toast.makeText(ctx, R.string.share_pdf_error, Toast.LENGTH_SHORT).show()
        }
    }
}

// ------------------------------------------------------------------ rendering helpers

/**
 * True when the app language is Persian/Arabic or the resolved configuration is RTL.
 * Used to force the layout direction on off-screen inflated export layouts, because an
 * off-screen view is not attached to the Activity window and does not inherit RTL.
 */
internal fun isRtlLayout(ctx: Context): Boolean {
    val lang = Fmt.languageCode(ctx)
    if (lang == "fa" || lang == "ar") return true
    return ctx.resources.configuration.layoutDirection == View.LAYOUT_DIRECTION_RTL
}

/**
 * Walks the whole export view tree and forces the resolved layout direction on every view
 * (including dynamically inflated family/transfer/table cards), plus explicit text direction
 * on every TextView. Strictly numeric cells (tagged [TAG_NUMERIC_CELL]) stay LTR so signs
 * like + and − keep their natural position.
 */
internal fun applyExportDirection(root: View, isRtl: Boolean) {
    val dir = if (isRtl) View.LAYOUT_DIRECTION_RTL else View.LAYOUT_DIRECTION_LTR
    val textDir = if (isRtl) View.TEXT_DIRECTION_RTL else View.TEXT_DIRECTION_LTR
    fun walk(v: View) {
        v.layoutDirection = dir
        if (v is TextView) {
            v.textDirection = if (v.tag == TAG_NUMERIC_CELL) View.TEXT_DIRECTION_LTR else textDir
        }
        if (v is ViewGroup) {
            for (i in 0 until v.childCount) walk(v.getChildAt(i))
        }
    }
    walk(root)
}

/** Ensures the exported images use the Estedad font when the app language is Persian. */
internal fun applyEstedadFont(ctx: Context, root: View) {
    val family = ResourcesCompat.getFont(ctx, R.font.estedad) ?: return
    fun apply(v: View) {
        if (v is TextView) {
            val style = v.typeface?.style ?: Typeface.NORMAL
            v.typeface = Typeface.create(family, style)
        }
        if (v is ViewGroup) {
            for (i in 0 until v.childCount) apply(v.getChildAt(i))
        }
    }
    apply(root)
}

/**
 * Makes the transfer arrow deterministic in the exported bitmap: a non-mirrored right-pointing
 * drawable rotated by 180° in RTL (debtor on the right → creditor on the left), so it can never
 * be double-mirrored by a stale autoMirrored resolution off-screen.
 */
private fun prepareExportArrows(b: ItemTransferBinding, isRtl: Boolean) {
    val rotation = if (isRtl) 180f else 0f
    b.ivTransferArrow1.setImageResource(R.drawable.ic_arrow_right)
    b.ivTransferArrow2.setImageResource(R.drawable.ic_arrow_right)
    b.ivTransferArrow1.rotation = rotation
    b.ivTransferArrow2.rotation = rotation
}

/**
 * Renders the full Settlement page — brand header, hero summary card (total trip cost, shares,
 * per-full-unit), per-family balances and minimal transfers — into a PNG-ready bitmap.
 * In per-currency mode each currency gets its own complete block (with its own hero card);
 * in unified mode a single block in the base currency includes the exchange-rate note.
 */
internal fun buildSettlementExportLayout(
    ctx: Context,
    trip: Trip,
    mode: SettlementMode
): ExportSettlementImageBinding {
    val eb = ExportSettlementImageBinding.inflate(LayoutInflater.from(ctx))
    val isRtl = isRtlLayout(ctx)
    val multi = trip.currencies.size >= 2
    val unified = multi && mode == SettlementMode.UNIFIED

    eb.tvExportBrand.text = ctx.getString(R.string.app_name)
    eb.tvExportTrip.text = trip.name
    eb.tvExportDate.text = ctx.getString(
        R.string.report_date_fmt,
        Texts.formatDate(ctx, System.currentTimeMillis())
    )
    if (unified) {
        eb.tvExportMode.isVisible = true
        eb.tvExportMode.text = ctx.getString(R.string.unified_section_title_fmt, TripRepository.baseCurrencyOf(trip))
    } else {
        eb.tvExportMode.isVisible = false
    }

    val inflater = LayoutInflater.from(ctx)
    val groups = TripRepository.calcGroups(trip, mode)
    val totalShares = trip.families.sumOf { it.shares }
    val unifiedNote = if (unified) {
        listOf(
            Texts.unifiedTotalText(ctx, trip),
            Texts.unifiedBreakdownText(ctx, trip),
            Texts.ratesNoteText(ctx, trip)
        ).filter { it.isNotBlank() }.joinToString("\n")
    } else { "" }

    for (g in groups) {
        val sb = ItemExportCurrencySectionBinding.inflate(inflater, eb.containerExportSections, false)
        sb.exportHeroCard.background = Ui.heroBackground(ctx)
        val total = g.rows.sumOf { it.amount }
        sb.tvExportHeroTotal.text = Fmt.moneyAdaptive(ctx, total, g.currency, g.wholeUnits)
        sb.tvExportHeroChipShares.text = ctx.getString(
            R.string.settlement_chip_shares_fmt,
            Fmt.share(ctx, totalShares)
        )
        sb.tvExportHeroChipUnit.text = if (totalShares > 0.0) {
            ctx.getString(
                R.string.settlement_chip_unit_fmt,
                Fmt.moneyAdaptive(ctx, total / totalShares, g.currency, wholeUnits = false)
            )
        } else {
            ctx.getString(R.string.settlement_chip_unit_fmt, "—")
        }

        if (unified) {
            sb.tvExportRatesNote.isVisible = unifiedNote.isNotBlank()
            sb.tvExportRatesNote.text = unifiedNote
            sb.tvExportSectionTitle.text = ctx.getString(R.string.unified_section_title_fmt, g.currency)
        } else {
            sb.tvExportRatesNote.isVisible = false
            sb.tvExportSectionTitle.text = ctx.getString(
                R.string.settlement_section_with_currency_fmt,
                ctx.getString(R.string.settlement_section),
                g.currency
            )
        }

        val hasTreasurer = g.treasurerFamilyId != null
        sb.tvExportPoolSummary.isVisible = hasTreasurer
        if (hasTreasurer) {
            val treasurerName = g.summaries.firstOrNull { it.family.id == g.treasurerFamilyId }?.family?.name ?: "—"
            sb.tvExportPoolSummary.text = ctx.getString(
                R.string.export_pool_summary_fmt,
                treasurerName,
                Fmt.moneyAdaptive(ctx, g.poolReceived, g.currency, g.wholeUnits)
            )
        }

        for (s in g.summaries) {
            val row = SettleRow(s, g.balances[s.family.id] ?: 0L)
            val ib = ItemSettlementFamilyBinding.inflate(inflater, sb.containerExportFamilies, false)
            bindSettlementRow(ctx, ib, row, g.currency, g.wholeUnits, g.treasurerFamilyId)
            sb.containerExportFamilies.addView(ib.root)
        }

        sb.tvExportAllSettled.isVisible = g.transfers.isEmpty()
        sb.containerExportTransfers.isVisible = g.transfers.isNotEmpty()
        for (t in g.transfers) {
            val tb = ItemTransferBinding.inflate(inflater, sb.containerExportTransfers, false)
            bindTransferRow(ctx, tb, t, trip.name, g.currency)
            tb.btnTransferSms.isVisible = false
            prepareExportArrows(tb, isRtl)
            sb.containerExportTransfers.addView(tb.root)
        }
        eb.containerExportSections.addView(sb.root)
    }

    // Off-screen views don't inherit the Activity window's RTL direction — force it explicitly.
    applyExportDirection(eb.root, isRtl)
    if (Fmt.isPersian(ctx)) applyEstedadFont(ctx, eb.root)
    return eb
}

/** Measures, lays out and rasterizes an already-populated settlement export layout. */
internal fun renderSettlementBindingBitmap(
    ctx: Context,
    eb: ExportSettlementImageBinding
): Bitmap {
    val widthPx = ctx.resources.displayMetrics.widthPixels.coerceIn(320, 1440)
    eb.root.measure(
        View.MeasureSpec.makeMeasureSpec(widthPx, View.MeasureSpec.EXACTLY),
        View.MeasureSpec.makeMeasureSpec(0, View.MeasureSpec.UNSPECIFIED)
    )
    val heightPx = eb.root.measuredHeight.coerceAtLeast(1)
    eb.root.layout(0, 0, widthPx, heightPx)

    // Render at up to 2x for crispness while keeping the bitmap under ~32 MB.
    var scale = 2f
    while (widthPx.toDouble() * heightPx * scale * scale > 8_000_000.0 && scale > 1f) scale -= 0.25f
    val outW = (widthPx * scale).toInt().coerceAtLeast(1)
    val outH = (heightPx * scale).toInt().coerceAtLeast(1)
    val bmp = Bitmap.createBitmap(outW, outH, Bitmap.Config.ARGB_8888)
    val canvas = Canvas(bmp)
    canvas.drawColor(Color.WHITE)
    canvas.scale(outW.toFloat() / widthPx, outH.toFloat() / heightPx)
    eb.root.draw(canvas)
    return bmp
}

private fun renderSettlementBitmap(ctx: Context, trip: Trip, mode: SettlementMode): Bitmap {
    return renderSettlementBindingBitmap(ctx, buildSettlementExportLayout(ctx, trip, mode))
}

private fun bindSettlementRow(
    ctx: Context,
    b: ItemSettlementFamilyBinding,
    row: SettleRow,
    currency: String,
    wholeUnits: Boolean,
    treasurerId: String? = null,
    editable: Boolean = false,
    onEditContribution: ((Family) -> Unit)? = null
) {
    val s = row.summary
    val f = s.family
    b.tvSettleFamilyName.text = f.name
    b.tvSettleTreasurerBadge.isVisible = treasurerId != null && f.id == treasurerId
    b.tvSettleFamilyShares.text = ctx.getString(R.string.share_count_fmt, Fmt.share(ctx, f.shares))
    b.tvSettlePaid.text = Fmt.moneyAdaptive(ctx, s.paid, currency, wholeUnits)
    b.tvSettleShare.text = Fmt.moneyAdaptive(ctx, s.fairShare, currency, wholeUnits)
    b.tvSettleBalance.text = Fmt.money(ctx, abs(row.balance), currency)

    // Initial fund transparency row (only when the trip has a treasurer).
    b.fundRow.isVisible = treasurerId != null
    if (treasurerId != null) {
        if (f.id == treasurerId) {
            b.tvSettleFund.text = ctx.getString(
                R.string.settlement_treasurer_fund_row_fmt,
                Fmt.moneyAdaptive(ctx, s.poolReceived, currency, wholeUnits),
                Texts.signedMoneyAdaptive(ctx, s.effectivePaid, currency, wholeUnits)
            )
            b.btnSettleEditFund.isVisible = false
            b.fundRow.isClickable = false
            b.fundRow.isFocusable = false
            b.fundRow.setOnClickListener(null)
        } else {
            b.tvSettleFund.text = ctx.getString(
                R.string.settlement_fund_row_fmt,
                Fmt.moneyAdaptive(ctx, s.deposit, currency, wholeUnits),
                Texts.signedMoneyAdaptive(ctx, s.effectivePaid, currency, wholeUnits)
            )
            b.btnSettleEditFund.isVisible = editable
            b.fundRow.isClickable = editable && onEditContribution != null
            b.fundRow.isFocusable = editable && onEditContribution != null
            b.fundRow.setOnClickListener {
                if (editable && onEditContribution != null) onEditContribution(f)
            }
            b.btnSettleEditFund.setOnClickListener {
                if (editable && onEditContribution != null) onEditContribution(f)
            }
        }
    }

    when {
        row.balance > 0 -> {
            val c = ContextCompat.getColor(ctx, R.color.green_credit)
            b.tvSettleBalance.setTextColor(c)
            b.tvSettleStatus.setTextColor(c)
            b.tvSettleStatus.text = ctx.getString(R.string.settlement_creditor_fmt, Fmt.money(ctx, row.balance, currency))
        }
        row.balance < 0 -> {
            val c = ContextCompat.getColor(ctx, R.color.red_debit)
            b.tvSettleBalance.setTextColor(c)
            b.tvSettleStatus.setTextColor(c)
            b.tvSettleStatus.text = ctx.getString(R.string.settlement_debtor_fmt, Fmt.money(ctx, -row.balance, currency))
        }
        else -> {
            val c = ContextCompat.getColor(ctx, R.color.text_secondary)
            b.tvSettleBalance.setTextColor(c)
            b.tvSettleStatus.setTextColor(c)
            b.tvSettleStatus.text = ctx.getString(R.string.settlement_settled)
        }
    }

    val shares = f.shares
    if (shares > 0.0) {
        val unit = s.fairShare / shares
        val sep = ctx.getString(R.string.list_separator)
        val childWeights = if (f.allFull) List(f.children) { 1.0 } else f.effectiveChildWeights()
        val childAmounts = childWeights.joinToString(sep) {
            Fmt.moneyAdaptive(ctx, unit * it, currency, wholeUnits)
        }
        b.tvSettlePerPerson.text = when {
            f.adults > 0 && f.children > 0 -> ctx.getString(
                R.string.settlement_per_adult_child_fmt,
                Fmt.moneyAdaptive(ctx, unit, currency, wholeUnits),
                childAmounts
            )
            f.adults > 0 -> ctx.getString(
                R.string.settlement_per_person_fmt,
                Fmt.moneyAdaptive(ctx, unit, currency, wholeUnits)
            )
            else -> ctx.getString(
                R.string.settlement_per_child_fmt,
                childAmounts
            )
        }
    } else {
        b.tvSettlePerPerson.text = ""
    }
}

private fun bindTransferRow(
    ctx: Context,
    b: ItemTransferBinding,
    t: Transfer,
    tripName: String,
    currency: String
) {
    b.tvTransferFrom.text = t.fromName
    b.tvTransferTo.text = t.toName
    b.tvTransferAmount.text = Fmt.money(ctx, t.amount, currency)
    val hasPhone = t.fromPhone.isNotBlank()
    b.btnTransferSms.isVisible = hasPhone
    b.btnTransferSms.setOnClickListener {
        if (hasPhone) sendSettlementSms(ctx, t, tripName, currency)
    }
}

private class SettlementAdapter(
    private val currency: String,
    private val wholeUnits: Boolean,
    private val treasurerId: String?,
    private val editable: Boolean,
    private val onEditContribution: ((Family) -> Unit)? = null
) : RecyclerView.Adapter<SettlementAdapter.VH>() {

    private var items: List<SettleRow> = emptyList()

    fun submit(list: List<SettleRow>) {
        items = list
        notifyDataSetChanged()
    }

    override fun getItemCount(): Int = items.size

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): VH {
        return VH(ItemSettlementFamilyBinding.inflate(LayoutInflater.from(parent.context), parent, false))
    }

    override fun onBindViewHolder(holder: VH, position: Int) {
        holder.bind(items[position])
    }

    inner class VH(private val b: ItemSettlementFamilyBinding) : RecyclerView.ViewHolder(b.root) {
        fun bind(row: SettleRow) {
            bindSettlementRow(
                b.root.context,
                b,
                row,
                currency,
                wholeUnits,
                treasurerId,
                editable,
                onEditContribution
            )
        }
    }
}

private class TransferAdapter(private val currency: String) : RecyclerView.Adapter<TransferAdapter.VH>() {

    private var items: List<Transfer> = emptyList()
    private var tripName: String = ""

    fun submit(list: List<Transfer>, tripName: String) {
        items = list
        this.tripName = tripName
        notifyDataSetChanged()
    }

    override fun getItemCount(): Int = items.size

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): VH {
        return VH(ItemTransferBinding.inflate(LayoutInflater.from(parent.context), parent, false))
    }

    override fun onBindViewHolder(holder: VH, position: Int) {
        holder.bind(items[position])
    }

    inner class VH(private val b: ItemTransferBinding) : RecyclerView.ViewHolder(b.root) {
        fun bind(t: Transfer) {
            bindTransferRow(b.root.context, b, t, tripName, currency)
        }
    }
}

private fun sendSettlementSms(ctx: Context, t: Transfer, tripName: String, currency: String) {
    val body = ctx.getString(R.string.transfer_sms_fmt, tripName, Fmt.money(ctx, t.amount, currency), t.toName)
    val uri = Uri.parse("smsto:" + t.fromPhone.replace(" ", ""))
    val intent = Intent(Intent.ACTION_SENDTO, uri)
    intent.putExtra("sms_body", body)
    try {
        ctx.startActivity(intent)
    } catch (e: Exception) {
        Toast.makeText(ctx, R.string.no_sms_app, Toast.LENGTH_SHORT).show()
    }
}
