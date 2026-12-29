package com.amirkhorasani.triptreasurer.ui

import android.content.ActivityNotFoundException
import android.content.ClipData
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Typeface
import android.net.Uri
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import android.widget.Toast
import androidx.core.content.ContextCompat
import androidx.core.content.FileProvider
import androidx.core.content.res.ResourcesCompat
import androidx.core.view.isVisible
import androidx.fragment.app.Fragment
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.amirkhorasani.triptreasurer.R
import com.amirkhorasani.triptreasurer.data.FamilySummary
import com.amirkhorasani.triptreasurer.data.Transfer
import com.amirkhorasani.triptreasurer.data.Trip
import com.amirkhorasani.triptreasurer.data.TripRepository
import com.amirkhorasani.triptreasurer.databinding.DialogShareChoiceBinding
import com.amirkhorasani.triptreasurer.databinding.ExportSettlementImageBinding
import com.amirkhorasani.triptreasurer.databinding.FragmentSettlementBinding
import com.amirkhorasani.triptreasurer.databinding.ItemSettlementFamilyBinding
import com.amirkhorasani.triptreasurer.databinding.ItemTransferBinding
import com.amirkhorasani.triptreasurer.util.Fmt
import com.amirkhorasani.triptreasurer.util.Texts
import com.amirkhorasani.triptreasurer.util.Ui
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import java.io.File
import java.io.FileOutputStream
import kotlin.math.abs
import kotlin.math.roundToLong

data class SettleRow(val summary: FamilySummary, val balance: Long)

class SettlementFragment : Fragment() {

    private var _binding: FragmentSettlementBinding? = null
    private val binding get() = _binding!!
    private lateinit var summaryAdapter: SettlementAdapter
    private lateinit var transferAdapter: TransferAdapter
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
        summaryAdapter = SettlementAdapter()
        transferAdapter = TransferAdapter()
        binding.rvSummary.layoutManager = LinearLayoutManager(requireContext())
        binding.rvSummary.adapter = summaryAdapter
        binding.rvTransfers.layoutManager = LinearLayoutManager(requireContext())
        binding.rvTransfers.adapter = transferAdapter
        binding.btnReopen.setOnClickListener {
            TripRepository.setArchived(TripRepository.activeTrip, false)
        }
        binding.btnShareReport.setOnClickListener { openShareChoice() }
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
            summaryAdapter.submit(emptyList())
            transferAdapter.submit(emptyList(), trip.name)
            return
        }

        b.heroCard.background = Ui.heroBackground(ctx)
        val sums = TripRepository.summaries(trip)
        val balances = TripRepository.roundedBalances(sums)
        val total = trip.expenses.sumOf { it.amount }
        val totalShares = sums.sumOf { it.shares }

        b.tvHeroTotal.text = Fmt.toman(ctx, total)
        b.chipShares.text = ctx.getString(R.string.settlement_chip_shares_fmt, Fmt.share(ctx, totalShares))
        b.chipUnit.text = if (totalShares > 0.0) {
            ctx.getString(R.string.settlement_chip_unit_fmt, Fmt.toman(ctx, (total / totalShares).roundToLong()))
        } else {
            ctx.getString(R.string.settlement_chip_unit_fmt, "—")
        }

        summaryAdapter.submit(sums.map { SettleRow(it, balances[it.family.id] ?: 0L) })

        val transfers = TripRepository.settlements(trip)
        transferAdapter.submit(transfers, trip.name)
        b.tvAllSettled.isVisible = transfers.isEmpty()
        b.rvTransfers.isVisible = transfers.isNotEmpty()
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
        dialog.show()
    }

    private fun shareReport() {
        val ctx = context ?: return
        val trip = TripRepository.activeTrip
        val text = Texts.buildReport(ctx, trip)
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
        try {
            val dir = File(ctx.cacheDir, "shared")
            if (!dir.exists()) dir.mkdirs()
            val file = File(dir, "settlement.png")
            val bitmap = renderSettlementBitmap(ctx, trip)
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
}

/**
 * Renders the settlement summary (family balances + final transfers) into a PNG-ready bitmap.
 * An off-screen copy of the layout is inflated so the whole content is captured at full height,
 * independent of scroll position or RecyclerView clipping.
 */
private fun renderSettlementBitmap(ctx: Context, trip: Trip): Bitmap {
    val eb = ExportSettlementImageBinding.inflate(LayoutInflater.from(ctx))
    eb.tvExportBrand.text = ctx.getString(R.string.app_name)
    eb.tvExportTrip.text = trip.name
    eb.tvExportDate.text = ctx.getString(
        R.string.report_date_fmt,
        Texts.formatDate(ctx, System.currentTimeMillis())
    )

    val sums = TripRepository.summaries(trip)
    val balances = TripRepository.roundedBalances(sums)
    val inflater = LayoutInflater.from(ctx)
    for (s in sums) {
        val row = SettleRow(s, balances[s.family.id] ?: 0L)
        val ib = ItemSettlementFamilyBinding.inflate(inflater, eb.containerExportFamilies, false)
        bindSettlementRow(ctx, ib, row)
        eb.containerExportFamilies.addView(ib.root)
    }

    val transfers = TripRepository.settlements(trip)
    eb.tvExportAllSettled.isVisible = transfers.isEmpty()
    eb.containerExportTransfers.isVisible = transfers.isNotEmpty()
    for (t in transfers) {
        val tb = ItemTransferBinding.inflate(inflater, eb.containerExportTransfers, false)
        bindTransferRow(ctx, tb, t, trip.name)
        tb.btnTransferSms.isVisible = false
        eb.containerExportTransfers.addView(tb.root)
    }

    if (Fmt.isPersian(ctx)) applyEstedadFont(ctx, eb.root)

    val widthPx = ctx.resources.displayMetrics.widthPixels.coerceAtLeast(320)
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

/** Ensures the exported settlement image uses the Estedad font when the app language is Persian. */
private fun applyEstedadFont(ctx: Context, root: View) {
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

private fun bindSettlementRow(ctx: Context, b: ItemSettlementFamilyBinding, row: SettleRow) {
    val s = row.summary
    val f = s.family
    b.tvSettleFamilyName.text = f.name
    b.tvSettleFamilyShares.text = ctx.getString(R.string.share_count_fmt, Fmt.share(ctx, f.shares))
    b.tvSettlePaid.text = Fmt.toman(ctx, s.paid)
    b.tvSettleShare.text = Fmt.toman(ctx, s.fairShare.roundToLong())
    b.tvSettleBalance.text = Fmt.toman(ctx, abs(row.balance))

    when {
        row.balance > 0 -> {
            val c = ContextCompat.getColor(ctx, R.color.green_credit)
            b.tvSettleBalance.setTextColor(c)
            b.tvSettleStatus.setTextColor(c)
            b.tvSettleStatus.text = ctx.getString(R.string.settlement_creditor_fmt, Fmt.toman(ctx, row.balance))
        }
        row.balance < 0 -> {
            val c = ContextCompat.getColor(ctx, R.color.red_debit)
            b.tvSettleBalance.setTextColor(c)
            b.tvSettleStatus.setTextColor(c)
            b.tvSettleStatus.text = ctx.getString(R.string.settlement_debtor_fmt, Fmt.toman(ctx, -row.balance))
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
        val childAmounts = childWeights.joinToString(sep) { Fmt.toman(ctx, (unit * it).roundToLong()) }
        b.tvSettlePerPerson.text = when {
            f.adults > 0 && f.children > 0 -> ctx.getString(
                R.string.settlement_per_adult_child_fmt,
                Fmt.toman(ctx, unit.roundToLong()),
                childAmounts
            )
            f.adults > 0 -> ctx.getString(
                R.string.settlement_per_person_fmt,
                Fmt.toman(ctx, unit.roundToLong())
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

private fun bindTransferRow(ctx: Context, b: ItemTransferBinding, t: Transfer, tripName: String) {
    b.tvTransferFrom.text = t.fromName
    b.tvTransferTo.text = t.toName
    b.tvTransferAmount.text = Fmt.toman(ctx, t.amount)
    val hasPhone = t.fromPhone.isNotBlank()
    b.btnTransferSms.isVisible = hasPhone
    b.btnTransferSms.setOnClickListener {
        if (hasPhone) sendSettlementSms(ctx, t, tripName)
    }
}

private class SettlementAdapter : RecyclerView.Adapter<SettlementAdapter.VH>() {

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
            bindSettlementRow(b.root.context, b, row)
        }
    }
}

private class TransferAdapter : RecyclerView.Adapter<TransferAdapter.VH>() {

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
            bindTransferRow(b.root.context, b, t, tripName)
        }
    }
}

private fun sendSettlementSms(ctx: Context, t: Transfer, tripName: String) {
    val body = ctx.getString(R.string.transfer_sms_fmt, tripName, Fmt.toman(ctx, t.amount), t.toName)
    val uri = Uri.parse("smsto:" + t.fromPhone.replace(" ", ""))
    val intent = Intent(Intent.ACTION_SENDTO, uri)
    intent.putExtra("sms_body", body)
    try {
        ctx.startActivity(intent)
    } catch (e: Exception) {
        Toast.makeText(ctx, R.string.no_sms_app, Toast.LENGTH_SHORT).show()
    }
}
