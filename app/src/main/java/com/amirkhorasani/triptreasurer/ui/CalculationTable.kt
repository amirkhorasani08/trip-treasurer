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
import android.text.TextUtils
import android.view.Gravity
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AlertDialog
import androidx.core.content.ContextCompat
import androidx.core.content.FileProvider
import androidx.core.view.isVisible
import com.amirkhorasani.triptreasurer.R
import com.amirkhorasani.triptreasurer.data.CalcGroup
import com.amirkhorasani.triptreasurer.data.Trip
import com.amirkhorasani.triptreasurer.data.TripRepository
import com.amirkhorasani.triptreasurer.databinding.DialogCalcExportBinding
import com.amirkhorasani.triptreasurer.databinding.DialogCalculationTableBinding
import com.amirkhorasani.triptreasurer.databinding.ExportCalculationTableBinding
import com.amirkhorasani.triptreasurer.util.Fmt
import com.amirkhorasani.triptreasurer.util.Texts
import com.amirkhorasani.triptreasurer.util.ThemeManager
import com.amirkhorasani.triptreasurer.util.Ui
import com.amirkhorasani.triptreasurer.util.XlsxWriter
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import java.io.File
import java.io.FileOutputStream
import kotlin.math.roundToLong

private const val CALC_XLSX_FILE_NAME = "TripTreasurer-v1.2.4-calculations.xlsx"
private const val CALC_IMAGE_FILE_NAME = "calculation_table.png"
private const val CALC_PDF_FILE_NAME = "TripTreasurer-v1.2.4-calculation-table.pdf"

/** Width of the first (# / expense) column and of each family column, in dp. */
private const val TABLE_FIRST_COL_DP = 176f
private const val TABLE_FAMILY_COL_DP = 96f

/** Horizontal padding (each side) of the exported calculation table image, in dp. */
private const val EXPORT_SIDE_PADDING_DP = 20f

// ------------------------------------------------------------------ dialog

internal fun openCalculationTableDialog(ctx: Context, trip: Trip) {
    val db = DialogCalculationTableBinding.inflate(LayoutInflater.from(ctx))
    db.tvCalcSubtitle.text = ctx.getString(
        R.string.calc_table_subtitle_fmt,
        trip.name,
        Texts.formatDate(ctx, System.currentTimeMillis())
    )
    val currencies = trip.currencies.ifEmpty { listOf("") }
    val groups = currencies.map { TripRepository.calcPerCurrency(trip, it) }
    val isRtl = isRtlLayout(ctx)
    db.containerTables.addView(buildCalculationTablesView(ctx, trip, groups, isRtl))
    val dialog = MaterialAlertDialogBuilder(ctx)
        .setView(db.root)
        .create()
    db.btnExportTable.setOnClickListener {
        openCalculationExportChoice(ctx, trip)
    }
    db.btnCalcClose.setOnClickListener { dialog.dismiss() }
    dialog.setOnShowListener {
        // Near full-screen width (96%) so the table fills the dialog and has room for
        // several family columns at once.
        val dm = ctx.resources.displayMetrics
        val width = (dm.widthPixels * 0.96f).toInt().coerceAtLeast(1)
        val height = (dm.heightPixels * 0.90f).toInt().coerceAtLeast(1)
        dialog.window?.setLayout(width, height)
        // In RTL, scrollX 0 is the LEFT edge on some devices — explicitly scroll to the
        // start (right-most) edge so the # / expense column is shown first.
        db.scrollArea.post {
            if (isRtl) db.scrollArea.fullScroll(View.FOCUS_RIGHT)
            else db.scrollArea.scrollTo(0, 0)
        }
    }
    dialog.show()
}

internal fun openCalculationExportChoice(ctx: Context, trip: Trip) {
    val db = DialogCalcExportBinding.inflate(LayoutInflater.from(ctx))
    db.cbExportImage.isChecked = true
    db.cbExportExcel.isChecked = true
    db.cbExportPdf.isChecked = false
    val dialog = MaterialAlertDialogBuilder(ctx)
        .setTitle(R.string.calc_export_title)
        .setView(db.root)
        .setNegativeButton(R.string.cancel, null)
        .setPositiveButton(R.string.calc_export_confirm, null)
        .create()
    dialog.setOnShowListener {
        dialog.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener {
            val wantImage = db.cbExportImage.isChecked
            val wantExcel = db.cbExportExcel.isChecked
            val wantPdf = db.cbExportPdf.isChecked
            if (!wantImage && !wantExcel && !wantPdf) {
                Toast.makeText(ctx, R.string.calc_export_select_one, Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }
            dialog.dismiss()
            shareCalculationExport(ctx, trip, wantImage, wantExcel, wantPdf)
        }
    }
    dialog.show()
}

// ------------------------------------------------------------------ table views

internal fun buildCalculationTablesView(
    ctx: Context,
    trip: Trip,
    groups: List<CalcGroup>,
    isRtl: Boolean
): LinearLayout {
    val root = LinearLayout(ctx)
    root.orientation = LinearLayout.VERTICAL
    // Never let the table wrapper collapse narrower than the full summed column width.
    val famCount = maxOf(1, trip.families.size)
    root.minimumWidth = Ui.dp(ctx, TABLE_FIRST_COL_DP + TABLE_FAMILY_COL_DP * famCount).toInt() +
        Ui.dp(ctx, 8f).toInt()
    for ((i, g) in groups.withIndex()) {
        val title = TextView(ctx)
        title.text = ctx.getString(
            R.string.calc_table_title_currency_fmt,
            ctx.getString(R.string.calc_table_title),
            g.currency
        )
        title.textSize = 15f
        title.setTextColor(ContextCompat.getColor(ctx, R.color.text_primary))
        title.setTypeface(title.typeface, Typeface.BOLD)
        title.textDirection = if (isRtl) View.TEXT_DIRECTION_RTL else View.TEXT_DIRECTION_LTR
        val lp = LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.WRAP_CONTENT,
            LinearLayout.LayoutParams.WRAP_CONTENT
        )
        lp.topMargin = if (i == 0) 0 else Ui.dp(ctx, 16f).toInt()
        lp.bottomMargin = Ui.dp(ctx, 6f).toInt()
        title.layoutParams = lp
        root.addView(title)
        root.addView(buildCalculationTable(ctx, trip, g, isRtl))
    }
    return root
}

private fun buildCalculationTable(ctx: Context, trip: Trip, g: CalcGroup, isRtl: Boolean): LinearLayout {
    val table = LinearLayout(ctx)
    table.orientation = LinearLayout.VERTICAL

    val firstW = Ui.dp(ctx, TABLE_FIRST_COL_DP).toInt()
    val famW = Ui.dp(ctx, TABLE_FAMILY_COL_DP).toInt()
    val border = ContextCompat.getColor(ctx, R.color.border)
    val pal = ThemeManager.selected(ctx)
    val headerFill = pal.soft
    val summaryFill = 0xFFF1F5F9.toInt()
    val netFill = pal.soft
    val textPrimary = ContextCompat.getColor(ctx, R.color.text_primary)
    val textSecondary = ContextCompat.getColor(ctx, R.color.text_secondary)
    val green = ContextCompat.getColor(ctx, R.color.green_credit)
    val red = ContextCompat.getColor(ctx, R.color.red_debit)
    val strokeW = Ui.dp(ctx, 1f).toInt().coerceAtLeast(1)
    val cellPad = Ui.dp(ctx, 4f).toInt()

    fun bg(fill: Int): GradientDrawable = GradientDrawable().apply {
        shape = GradientDrawable.RECTANGLE
        setColor(fill)
        setStroke(strokeW, border)
    }

    fun cell(width: Int, height: Int, fill: Int): LinearLayout {
        val c = LinearLayout(ctx)
        c.orientation = LinearLayout.VERTICAL
        c.gravity = Gravity.CENTER
        c.layoutParams = LinearLayout.LayoutParams(width, height)
        c.background = bg(fill)
        c.setPadding(cellPad, cellPad, cellPad, cellPad)
        return c
    }

    fun textView(text: CharSequence, sizeSp: Float, color: Int, bold: Boolean, numeric: Boolean): TextView {
        val tv = TextView(ctx)
        tv.text = text
        tv.textSize = sizeSp
        tv.setTextColor(color)
        if (bold) tv.setTypeface(tv.typeface, Typeface.BOLD)
        tv.gravity = Gravity.CENTER
        tv.maxLines = 2
        tv.ellipsize = TextUtils.TruncateAt.END
        tv.includeFontPadding = false
        if (numeric) {
            tv.textDirection = View.TEXT_DIRECTION_LTR
            tv.tag = TAG_NUMERIC_CELL
        }
        return tv
    }

    val headerHeight = Ui.dp(ctx, 44f).toInt()
    val rowHeight = Ui.dp(ctx, 66f).toInt()
    val summaryHeight = Ui.dp(ctx, 36f).toInt()

    // ---- Header row: # / Expense + family names
    val headerRow = LinearLayout(ctx)
    headerRow.orientation = LinearLayout.HORIZONTAL
    val firstHeader = cell(firstW, headerHeight, headerFill)
    firstHeader.addView(textView(ctx.getString(R.string.calc_col_expense), 12f, textPrimary, true, false))
    headerRow.addView(firstHeader)
    for (f in trip.families) {
        val c = cell(famW, headerHeight, headerFill)
        c.addView(textView(f.name, 12f, textPrimary, true, false))
        headerRow.addView(c)
    }
    table.addView(headerRow)

    // ---- Expense rows: share + signed impact per family
    if (g.rows.isEmpty()) {
        val emptyRow = LinearLayout(ctx)
        emptyRow.orientation = LinearLayout.HORIZONTAL
        val cols = 1 + maxOf(1, trip.families.size)
        val c = cell(firstW + famW * (cols - 1), summaryHeight, Color.WHITE)
        c.addView(textView(ctx.getString(R.string.calc_no_expenses), 12f, textSecondary, false, false))
        emptyRow.addView(c)
        table.addView(emptyRow)
    }
    for ((idx, r) in g.rows.withIndex()) {
        val row = LinearLayout(ctx)
        row.orientation = LinearLayout.HORIZONTAL

        val first = cell(firstW, rowHeight, Color.WHITE)
        first.gravity = Gravity.CENTER_VERTICAL
        val titleTv = textView(
            "${Fmt.digits(ctx, (idx + 1).toString())}. ${r.expense.title}",
            12f, textPrimary, true, false
        )
        titleTv.gravity = Gravity.START or Gravity.CENTER_VERTICAL
        titleTv.maxLines = 1
        first.addView(titleTv)
        val payerName = trip.families.firstOrNull { it.id == r.payerFamilyId }?.name ?: "—"
        val subTv = textView(
            ctx.getString(
                R.string.calc_cell_payer_amount_fmt,
                payerName,
                Fmt.moneyAdaptive(ctx, r.amount, g.currency, g.wholeUnits)
            ),
            10f, textSecondary, false, false
        )
        subTv.gravity = Gravity.START or Gravity.CENTER_VERTICAL
        subTv.maxLines = 2
        subTv.isSingleLine = false
        subTv.ellipsize = TextUtils.TruncateAt.END
        subTv.textDirection = if (isRtl) View.TEXT_DIRECTION_RTL else View.TEXT_DIRECTION_LTR
        first.addView(subTv)
        row.addView(first)

        val participantIds = TripRepository.validParticipantIds(trip, r.expense).toSet()
        for (f in trip.families) {
            val c = cell(famW, rowHeight, Color.WHITE)
            val isParticipant = participantIds.contains(f.id)
            val share = r.shares[f.id]
            val paid = r.payerFamilyId == f.id
            if (!isParticipant && !paid) {
                c.addView(textView("—", 12f, textSecondary, false, true))
            } else {
                val excluded = if (isParticipant) TripRepository.effectiveExclusion(f, r.expense) else null
                val shareValue = share ?: 0.0
                val shareText = when {
                    share != null -> Fmt.amountNumber(ctx, shareValue, wholeUnits = false)
                    isParticipant -> Fmt.digits(ctx, "0")
                    else -> "—"
                }
                c.addView(textView(shareText, 11f, textPrimary, false, true))
                val impact = (if (paid) r.amount else 0.0) - shareValue
                val impactColor = when {
                    impact > 0.005 -> green
                    impact < -0.005 -> red
                    else -> textSecondary
                }
                c.addView(textView(Fmt.signedNumber(ctx, impact, wholeUnits = false), 11f, impactColor, true, true))
                if (excluded != null) {
                    val tag = Texts.exclusionShortTag(ctx, f, excluded)
                    if (tag.isNotBlank()) {
                        c.addView(textView(tag, 9f, red, false, false))
                    }
                }
            }
            row.addView(c)
        }
        table.addView(row)
    }

    // ---- Summary rows: total paid, initial fund (when a treasurer exists), fair share, net balance
    val summaryLabels = ArrayList<Pair<String, Int>>()
    summaryLabels.add(ctx.getString(R.string.calc_row_total_paid) to 0)
    if (g.treasurerFamilyId != null) summaryLabels.add(ctx.getString(R.string.calc_row_initial_fund) to 3)
    summaryLabels.add(ctx.getString(R.string.calc_row_fair_share) to 1)
    summaryLabels.add(ctx.getString(R.string.calc_row_net_balance) to 2)
    for ((label, kind) in summaryLabels) {
        val fill = if (kind == 2) netFill else summaryFill
        val row = LinearLayout(ctx)
        row.orientation = LinearLayout.HORIZONTAL
        val lc = cell(firstW, summaryHeight, fill)
        lc.gravity = Gravity.CENTER_VERTICAL
        val lt = textView(label, 12f, textPrimary, true, false)
        lt.gravity = Gravity.START or Gravity.CENTER_VERTICAL
        lc.addView(lt)
        row.addView(lc)
        for (s in g.summaries) {
            val c = cell(famW, summaryHeight, fill)
            when (kind) {
                0 -> c.addView(textView(Fmt.amountNumber(ctx, s.paid, g.wholeUnits), 12f, textPrimary, false, true))
                1 -> c.addView(textView(Fmt.amountNumber(ctx, s.fairShare, g.wholeUnits), 12f, textPrimary, false, true))
                3 -> c.addView(
                    textView(
                        Fmt.signedNumber(ctx, s.fundAdjustment, g.wholeUnits),
                        12f,
                        textPrimary,
                        false,
                        true
                    )
                )
                else -> {
                    val bal = g.balances[s.family.id] ?: 0L
                    val col = when {
                        bal > 0L -> green
                        bal < 0L -> red
                        else -> textSecondary
                    }
                    c.addView(textView(Fmt.signedNumber(ctx, bal.toDouble(), wholeUnits = true), 12f, col, true, true))
                }
            }
            row.addView(c)
        }
        table.addView(row)
    }
    return table
}

// ------------------------------------------------------------------ export

private fun shareCalculationExport(ctx: Context, trip: Trip, wantImage: Boolean, wantExcel: Boolean, wantPdf: Boolean) {
    try {
        val dir = File(ctx.cacheDir, "shared")
        if (!dir.exists()) dir.mkdirs()
        val uris = ArrayList<Uri>()
        var singleMime = "*/*"
        val groups = trip.currencies.ifEmpty { listOf("") }.map { TripRepository.calcPerCurrency(trip, it) }

        if (wantImage) {
            val file = File(dir, CALC_IMAGE_FILE_NAME)
            val bitmap = renderCalculationTableBitmap(ctx, trip, groups)
            try {
                FileOutputStream(file).use { out ->
                    if (!bitmap.compress(Bitmap.CompressFormat.PNG, 100, out)) {
                        throw IllegalStateException("PNG encoding failed")
                    }
                }
            } finally {
                bitmap.recycle()
            }
            uris.add(FileProvider.getUriForFile(ctx, ctx.packageName + ".fileprovider", file))
            if (!wantExcel && !wantPdf) singleMime = "image/png"
        }

        if (wantExcel) {
            val file = File(dir, CALC_XLSX_FILE_NAME)
            val bytes = XlsxWriter.buildCalculationWorkbook(ctx, trip, groups)
            FileOutputStream(file).use { it.write(bytes) }
            uris.add(FileProvider.getUriForFile(ctx, ctx.packageName + ".fileprovider", file))
            if (!wantImage && !wantPdf) singleMime = "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet"
        }

        if (wantPdf) {
            val file = File(dir, CALC_PDF_FILE_NAME)
            val bytes = PdfExports.calculationTablePdf(ctx, trip, groups)
            FileOutputStream(file).use { it.write(bytes) }
            uris.add(FileProvider.getUriForFile(ctx, ctx.packageName + ".fileprovider", file))
            if (!wantImage && !wantExcel) singleMime = "application/pdf"
        }

        val chooserTitle = ctx.getString(R.string.calc_export_chooser_title)
        if (uris.size == 1) {
            val intent = Intent(Intent.ACTION_SEND).apply {
                type = singleMime
                putExtra(Intent.EXTRA_STREAM, uris[0])
                putExtra(Intent.EXTRA_SUBJECT, ctx.getString(R.string.calc_export_subject))
                clipData = ClipData.newUri(ctx.contentResolver, "calculation", uris[0])
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            ctx.startActivity(Intent.createChooser(intent, chooserTitle))
        } else {
            val intent = Intent(Intent.ACTION_SEND_MULTIPLE).apply {
                type = "*/*"
                putParcelableArrayListExtra(Intent.EXTRA_STREAM, uris)
                putExtra(Intent.EXTRA_SUBJECT, ctx.getString(R.string.calc_export_subject))
                val cd = ClipData.newUri(ctx.contentResolver, "calculation", uris[0])
                for (i in 1 until uris.size) cd.addItem(ClipData.Item(uris[i]))
                clipData = cd
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            ctx.startActivity(Intent.createChooser(intent, chooserTitle))
        }
    } catch (e: ActivityNotFoundException) {
        Toast.makeText(ctx, R.string.calc_export_error, Toast.LENGTH_SHORT).show()
    } catch (e: OutOfMemoryError) {
        Toast.makeText(ctx, R.string.calc_export_error, Toast.LENGTH_SHORT).show()
    } catch (e: Exception) {
        Toast.makeText(ctx, R.string.calc_export_error, Toast.LENGTH_SHORT).show()
    }
}

internal fun renderCalculationTableBitmap(ctx: Context, trip: Trip, groups: List<CalcGroup>): Bitmap {
    val eb = ExportCalculationTableBinding.inflate(LayoutInflater.from(ctx))
    val isRtl = isRtlLayout(ctx)
    eb.tvExportBrand.text = ctx.getString(R.string.app_name)
    eb.tvExportTrip.text = trip.name
    eb.tvExportDate.text = ctx.getString(R.string.report_date_fmt, Texts.formatDate(ctx, System.currentTimeMillis()))
    eb.containerExportTables.addView(buildCalculationTablesView(ctx, trip, groups, isRtl))

    applyExportDirection(eb.root, isRtl)
    if (Fmt.isPersian(ctx)) applyEstedadFont(ctx, eb.root)

    // Measure with NO width constraint so the exported PNG includes every column and every row
    // unclipped (never constrained to the screen or dialog width).
    eb.root.measure(
        View.MeasureSpec.makeMeasureSpec(0, View.MeasureSpec.UNSPECIFIED),
        View.MeasureSpec.makeMeasureSpec(0, View.MeasureSpec.UNSPECIFIED)
    )
    val naturalW = eb.root.measuredWidth.coerceAtLeast(1)
    // Guarantee the full table width even if a wrapping measure ever comes back short.
    val tableMinW = Ui.dp(ctx, EXPORT_SIDE_PADDING_DP * 2f).toInt() +
        Ui.dp(ctx, TABLE_FIRST_COL_DP).toInt() +
        Ui.dp(ctx, TABLE_FAMILY_COL_DP).toInt() * maxOf(1, trip.families.size)
    val comfortableMin = Ui.dp(ctx, 340f).toInt()
    val widthPx = maxOf(naturalW, tableMinW, comfortableMin)
    eb.root.measure(
        View.MeasureSpec.makeMeasureSpec(widthPx, View.MeasureSpec.EXACTLY),
        View.MeasureSpec.makeMeasureSpec(0, View.MeasureSpec.UNSPECIFIED)
    )
    val heightPx = eb.root.measuredHeight.coerceAtLeast(1)
    eb.root.layout(0, 0, widthPx, heightPx)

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
