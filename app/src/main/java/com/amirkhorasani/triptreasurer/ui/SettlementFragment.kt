package com.amirkhorasani.triptreasurer.ui

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Toast
import androidx.core.content.ContextCompat
import androidx.core.view.isVisible
import androidx.fragment.app.Fragment
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.amirkhorasani.triptreasurer.R
import com.amirkhorasani.triptreasurer.data.FamilySummary
import com.amirkhorasani.triptreasurer.data.Transfer
import com.amirkhorasani.triptreasurer.data.Trip
import com.amirkhorasani.triptreasurer.data.TripRepository
import com.amirkhorasani.triptreasurer.databinding.FragmentSettlementBinding
import com.amirkhorasani.triptreasurer.databinding.ItemSettlementFamilyBinding
import com.amirkhorasani.triptreasurer.databinding.ItemTransferBinding
import com.amirkhorasani.triptreasurer.util.Fmt
import com.amirkhorasani.triptreasurer.util.Texts
import com.amirkhorasani.triptreasurer.util.Ui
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
        binding.btnShareReport.setOnClickListener { shareReport() }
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
            val ctx = b.root.context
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
                val childWeight = if (f.allFull) 1.0 else f.childWeight
                val childUnit = unit * childWeight
                b.tvSettlePerPerson.text = when {
                    f.adults > 0 && f.children > 0 -> ctx.getString(
                        R.string.settlement_per_adult_child_fmt,
                        Fmt.toman(ctx, unit.roundToLong()),
                        Fmt.toman(ctx, childUnit.roundToLong())
                    )
                    f.adults > 0 -> ctx.getString(
                        R.string.settlement_per_person_fmt,
                        Fmt.toman(ctx, unit.roundToLong())
                    )
                    else -> ctx.getString(
                        R.string.settlement_per_child_fmt,
                        Fmt.toman(ctx, childUnit.roundToLong())
                    )
                }
            } else {
                b.tvSettlePerPerson.text = ""
            }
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
            val ctx = b.root.context
            b.tvTransferFrom.text = t.fromName
            b.tvTransferTo.text = t.toName
            b.tvTransferAmount.text = Fmt.toman(ctx, t.amount)
            val hasPhone = t.fromPhone.isNotBlank()
            b.btnTransferSms.isVisible = hasPhone
            b.btnTransferSms.setOnClickListener {
                if (hasPhone) sendSettlementSms(ctx, t, tripName)
            }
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
