package com.amirkhorasani.triptreasurer.ui

import android.content.Context
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ArrayAdapter
import android.widget.LinearLayout
import androidx.appcompat.app.AlertDialog
import androidx.core.view.isVisible
import androidx.fragment.app.Fragment
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.amirkhorasani.triptreasurer.R
import com.amirkhorasani.triptreasurer.data.Expense
import com.amirkhorasani.triptreasurer.data.Trip
import com.amirkhorasani.triptreasurer.data.TripRepository
import com.amirkhorasani.triptreasurer.databinding.DialogDatePickerBinding
import com.amirkhorasani.triptreasurer.databinding.DialogExpenseBinding
import com.amirkhorasani.triptreasurer.databinding.FragmentExpensesBinding
import com.amirkhorasani.triptreasurer.databinding.ItemExpenseBinding
import com.amirkhorasani.triptreasurer.util.CalDate
import com.amirkhorasani.triptreasurer.util.CalendarPrefs
import com.amirkhorasani.triptreasurer.util.CalendarType
import com.amirkhorasani.triptreasurer.util.DateCalc
import com.amirkhorasani.triptreasurer.util.Fmt
import com.amirkhorasani.triptreasurer.util.Num
import com.amirkhorasani.triptreasurer.util.Texts
import com.amirkhorasani.triptreasurer.util.Ui
import com.google.android.material.checkbox.MaterialCheckBox
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import java.util.UUID

class ExpensesFragment : Fragment() {

    private var _binding: FragmentExpensesBinding? = null
    private val binding get() = _binding!!
    private lateinit var adapter: ExpenseAdapter
    private val refreshListener: () -> Unit = { refresh() }

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentExpensesBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        adapter = ExpenseAdapter(
            onEdit = { openExpenseDialog(it) },
            onDelete = { confirmDelete(it) }
        )
        binding.rvExpenses.layoutManager = LinearLayoutManager(requireContext())
        binding.rvExpenses.adapter = adapter
        binding.fabAddExpense.setOnClickListener { openExpenseDialog(null) }
        binding.btnReopen.setOnClickListener {
            TripRepository.setArchived(TripRepository.activeTrip, false)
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
        val editable = !trip.archived

        b.archivedBanner.isVisible = trip.archived
        b.fabAddExpense.isVisible = editable

        b.heroCard.background = Ui.heroBackground(ctx)
        b.tvHeroTotal.text = Texts.tripTotalsText(ctx, trip)
        b.chipExpenseCount.text = ctx.getString(R.string.expense_count_fmt, Fmt.count(ctx, trip.expenses.size))

        b.emptyExpenses.isVisible = trip.expenses.isEmpty()
        b.rvExpenses.isVisible = trip.expenses.isNotEmpty()
        adapter.editable = editable
        adapter.submit(trip)
    }

    private fun openExpenseDialog(existing: Expense?) {
        val ctx = context ?: return
        val trip = TripRepository.activeTrip
        if (trip.archived) return
        val families = trip.families
        if (families.isEmpty()) {
            MaterialAlertDialogBuilder(ctx)
                .setTitle(R.string.no_families_title)
                .setMessage(R.string.no_families_msg)
                .setPositiveButton(R.string.ok, null)
                .show()
            return
        }

        val db = DialogExpenseBinding.inflate(layoutInflater)
        val names = families.map { it.name }.toTypedArray()
        val ids = families.map { it.id }
        var selectedPayerId = existing?.payerFamilyId?.takeIf { id -> families.any { it.id == id } }
            ?: families.first().id

        val payerAdapter = ArrayAdapter(ctx, android.R.layout.simple_list_item_1, names)
        db.etPayer.setAdapter(payerAdapter)
        db.etPayer.threshold = 0
        val initialPayer = families.firstOrNull { it.id == selectedPayerId }
        db.etPayer.setText(initialPayer?.name ?: "", false)
        db.etPayer.setOnItemClickListener { _, _, position, _ ->
            selectedPayerId = ids[position]
        }

        val preselected: Set<String>? = existing?.participantIds?.takeIf { it.isNotEmpty() }?.toSet()
        val checks = LinkedHashMap<String, MaterialCheckBox>()
        for (fam in families) {
            val cb = MaterialCheckBox(ctx)
            cb.text = fam.name
            cb.textSize = 14f
            cb.isChecked = preselected?.contains(fam.id) ?: true
            cb.layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            )
            cb.setOnCheckedChangeListener { _, _ -> db.tvParticipantsError.isVisible = false }
            db.containerParticipants.addView(cb)
            checks[fam.id] = cb
        }

        db.switchAllParticipants.isChecked = preselected == null
        db.containerParticipants.isVisible = !db.switchAllParticipants.isChecked
        db.switchAllParticipants.setOnCheckedChangeListener { _, checked ->
            db.containerParticipants.isVisible = !checked
            db.tvParticipantsError.isVisible = false
        }

        // ---- Currency control (dropdown for 2+ currencies, read-only when the trip has a single currency) ----
        val tripCurrencies = trip.currencies.ifEmpty { listOf(TripRepository.defaultCurrency(ctx)) }
        var selectedCurrency = existing?.let { TripRepository.expenseCurrency(trip, it) } ?: tripCurrencies.first()
        if (!tripCurrencies.contains(selectedCurrency)) selectedCurrency = tripCurrencies.first()
        if (tripCurrencies.size >= 2) {
            db.tilExpenseCurrency.isVisible = true
            db.tilExpenseCurrencyReadonly.isVisible = false
            val curAdapter = ArrayAdapter(ctx, android.R.layout.simple_list_item_1, tripCurrencies.toTypedArray())
            db.etExpenseCurrency.setAdapter(curAdapter)
            db.etExpenseCurrency.threshold = 0
            db.etExpenseCurrency.setText(selectedCurrency, false)
            db.etExpenseCurrency.setOnItemClickListener { _, _, position, _ ->
                if (position in tripCurrencies.indices) {
                    selectedCurrency = tripCurrencies[position]
                    db.tilExpenseAmount.hint = ctx.getString(R.string.expense_amount_hint_fmt, selectedCurrency)
                    db.tilExpenseCurrency.error = null
                }
            }
        } else {
            db.tilExpenseCurrency.isVisible = false
            db.tilExpenseCurrencyReadonly.isVisible = true
            selectedCurrency = tripCurrencies.first()
            db.etExpenseCurrencyReadonly.setText(ctx.getString(R.string.currency_readonly_fmt, selectedCurrency))
        }
        db.tilExpenseAmount.hint = ctx.getString(R.string.expense_amount_hint_fmt, selectedCurrency)

        if (existing != null) {
            db.etExpenseTitle.setText(existing.title)
            db.etExpenseAmount.setText(Fmt.digits(ctx, existing.amount.toString()))
            db.etExpenseNote.setText(existing.note)
        }

        // ---- Expense date field (using the active effective calendar) ----
        val effectiveCal = CalendarPrefs.effective(ctx)
        var selectedDateMillis = existing?.createdAt?.takeIf { it > 0L } ?: System.currentTimeMillis()
        fun renderDateField() {
            db.etExpenseDate.setText(DateCalc.format(ctx, selectedDateMillis, effectiveCal))
            db.tilExpenseDate.helperText = ctx.getString(R.string.calendar_active_fmt, DateCalc.shortLabel(ctx, effectiveCal))
        }
        renderDateField()
        val openDatePicker = View.OnClickListener {
            showDatePickerDialog(ctx, selectedDateMillis, effectiveCal) { picked ->
                selectedDateMillis = picked
                renderDateField()
            }
        }
        db.etExpenseDate.setOnClickListener(openDatePicker)
        db.tilExpenseDate.setOnClickListener(openDatePicker)
        db.tilExpenseDate.setStartIconOnClickListener { openDatePicker.onClick(null) }

        val dialog = MaterialAlertDialogBuilder(ctx)
            .setTitle(if (existing == null) R.string.dialog_add_expense_title else R.string.dialog_edit_expense_title)
            .setView(db.root)
            .setNegativeButton(R.string.cancel, null)
            .setPositiveButton(R.string.save, null)
            .create()

        dialog.setOnShowListener {
            dialog.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener {
                db.tilExpenseTitle.error = null
                db.tilExpenseAmount.error = null
                db.tilPayer.error = null
                db.tilExpenseCurrency.error = null
                db.tvParticipantsError.isVisible = false

                var ok = true
                val title = db.etExpenseTitle.text?.toString()?.trim().orEmpty()
                if (title.isEmpty()) {
                    db.tilExpenseTitle.error = ctx.getString(R.string.error_title_required)
                    ok = false
                }
                val amountText = db.etExpenseAmount.text?.toString().orEmpty()
                val amount = Num.parseLong(amountText)
                if (amountText.isBlank() || amount == null) {
                    db.tilExpenseAmount.error = ctx.getString(R.string.error_amount_required)
                    ok = false
                } else if (amount <= 0L) {
                    db.tilExpenseAmount.error = ctx.getString(R.string.error_amount_positive)
                    ok = false
                }

                val typedPayer = db.etPayer.text?.toString()?.trim().orEmpty()
                val selectedFamily = families.firstOrNull { it.id == selectedPayerId }
                val payerId = when {
                    selectedFamily != null && typedPayer == selectedFamily.name -> selectedFamily.id
                    else -> families.firstOrNull { it.name == typedPayer }?.id
                }
                if (payerId == null) {
                    db.tilPayer.error = ctx.getString(R.string.error_payer_required)
                    ok = false
                }

                if (tripCurrencies.size >= 2) {
                    val typedCurrency = db.etExpenseCurrency.text?.toString()?.trim().orEmpty()
                    val matched = tripCurrencies.firstOrNull { it == typedCurrency }
                    if (matched == null) {
                        db.tilExpenseCurrency.error = ctx.getString(R.string.error_currency_required)
                        ok = false
                    } else {
                        selectedCurrency = matched
                    }
                } else {
                    selectedCurrency = tripCurrencies.first()
                }

                val participants: MutableList<String>
                if (db.switchAllParticipants.isChecked) {
                    participants = mutableListOf()
                } else {
                    val picked = checks.filterValues { it.isChecked }.keys
                    participants = picked.toMutableList()
                    if (participants.isEmpty()) {
                        db.tvParticipantsError.isVisible = true
                        ok = false
                    }
                }
                if (!ok) return@setOnClickListener

                val note = db.etExpenseNote.text?.toString()?.trim().orEmpty()
                val finalAmount = amount ?: 0L
                val finalPayer = payerId ?: families.first().id

                if (existing == null) {
                    TripRepository.addExpense(
                        trip,
                        Expense(
                            id = UUID.randomUUID().toString(),
                            title = title,
                            amount = finalAmount,
                            payerFamilyId = finalPayer,
                            participantIds = participants,
                            note = note,
                            createdAt = selectedDateMillis,
                            currency = selectedCurrency
                        )
                    )
                } else {
                    existing.title = title
                    existing.amount = finalAmount
                    existing.payerFamilyId = finalPayer
                    existing.participantIds = participants
                    existing.note = note
                    existing.createdAt = selectedDateMillis
                    existing.currency = selectedCurrency
                    TripRepository.updateExpense()
                }
                dialog.dismiss()
            }
        }
        dialog.show()
    }

    private fun confirmDelete(e: Expense) {
        val ctx = context ?: return
        val trip = TripRepository.activeTrip
        if (trip.archived) return
        MaterialAlertDialogBuilder(ctx)
            .setTitle(R.string.delete_expense_title)
            .setMessage(ctx.getString(R.string.delete_expense_msg, e.title, Fmt.money(ctx, e.amount, TripRepository.expenseCurrency(trip, e))))
            .setNegativeButton(R.string.cancel, null)
            .setPositiveButton(R.string.delete) { _, _ ->
                TripRepository.deleteExpense(trip, e.id)
            }
            .show()
    }
}

private fun showDatePickerDialog(
    ctx: Context,
    initialMillis: Long,
    type: CalendarType,
    onPicked: (Long) -> Unit
) {
    val db = DialogDatePickerBinding.inflate(LayoutInflater.from(ctx))
    val initial = DateCalc.fromMillis(initialMillis, type)
    val monthNames = DateCalc.monthNames(ctx, type)
    val baseYear = initial.year - 100
    val yearCount = 151

    db.tvDatePickerCalendar.text = ctx.getString(R.string.calendar_active_fmt, DateCalc.shortLabel(ctx, type))

    db.npMonth.minValue = 0
    db.npMonth.maxValue = 11
    db.npMonth.displayedValues = monthNames
    db.npMonth.wrapSelectorWheel = false

    db.npYear.minValue = baseYear
    db.npYear.maxValue = baseYear + yearCount - 1
    db.npYear.displayedValues = Array(yearCount) { Fmt.digits(ctx, (baseYear + it).toString()) }
    db.npYear.wrapSelectorWheel = false

    db.npDay.wrapSelectorWheel = false

    var selYear = initial.year.coerceIn(db.npYear.minValue, db.npYear.maxValue)
    var selMonth = initial.month.coerceIn(1, 12)
    var selDay = initial.day.coerceIn(1, DateCalc.monthLength(type, selYear, selMonth))
    var updating = false

    fun applyDayRange() {
        val maxDay = DateCalc.monthLength(type, selYear, selMonth)
        if (selDay > maxDay) selDay = maxDay
        if (selDay < 1) selDay = 1
        db.npDay.minValue = 1
        db.npDay.maxValue = maxDay
        db.npDay.displayedValues = Array(maxDay) { Fmt.digits(ctx, (it + 1).toString()) }
        db.npDay.value = selDay
    }

    fun updatePreview() {
        val monthName = monthNames.getOrElse(selMonth - 1) { "" }
        db.tvDatePickerPreview.text = DateCalc.formatParts(ctx, selYear, selDay, monthName)
    }

    updating = true
    db.npMonth.value = selMonth - 1
    db.npYear.value = selYear
    applyDayRange()
    updating = false
    updatePreview()

    db.npMonth.setOnValueChangedListener { _, _, newVal ->
        if (updating) return@setOnValueChangedListener
        selMonth = newVal + 1
        updating = true
        applyDayRange()
        updating = false
        updatePreview()
    }
    db.npYear.setOnValueChangedListener { _, _, newVal ->
        if (updating) return@setOnValueChangedListener
        selYear = newVal
        updating = true
        applyDayRange()
        updating = false
        updatePreview()
    }
    db.npDay.setOnValueChangedListener { _, _, newVal ->
        if (updating) return@setOnValueChangedListener
        selDay = newVal
        updatePreview()
    }

    MaterialAlertDialogBuilder(ctx)
        .setTitle(R.string.dialog_date_picker_title)
        .setView(db.root)
        .setNegativeButton(R.string.cancel, null)
        .setPositiveButton(R.string.ok) { _, _ ->
            onPicked(DateCalc.toMillis(CalDate(selYear, selMonth, selDay), type))
        }
        .show()
}

private class ExpenseAdapter(
    private val onEdit: (Expense) -> Unit,
    private val onDelete: (Expense) -> Unit
) : RecyclerView.Adapter<ExpenseAdapter.VH>() {

    private var tripRef: Trip? = null
    var editable: Boolean = true

    fun submit(trip: Trip) {
        tripRef = trip
        notifyDataSetChanged()
    }

    override fun getItemCount(): Int = tripRef?.expenses?.size ?: 0

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): VH {
        return VH(ItemExpenseBinding.inflate(LayoutInflater.from(parent.context), parent, false))
    }

    override fun onBindViewHolder(holder: VH, position: Int) {
        val trip = tripRef ?: return
        if (position < trip.expenses.size) holder.bind(trip, trip.expenses[position])
    }

    inner class VH(private val b: ItemExpenseBinding) : RecyclerView.ViewHolder(b.root) {
        fun bind(trip: Trip, e: Expense) {
            val ctx = b.root.context
            val families = trip.families
            b.tvExpenseTitle.text = e.title
            b.tvExpenseAmount.text = Fmt.money(ctx, e.amount, TripRepository.expenseCurrency(trip, e))

            val payerName = families.firstOrNull { it.id == e.payerFamilyId }?.name ?: "—"
            b.tvExpensePayer.text = ctx.getString(R.string.expense_payer_fmt, payerName)

            val ids = TripRepository.validParticipantIds(trip, e)
            val all = ids.size >= families.size
            val splitText = when {
                all -> ctx.getString(R.string.expense_split_all)
                ids.size <= 1 -> ctx.getString(R.string.expense_split_one)
                else -> ctx.getString(R.string.expense_split_count, Fmt.count(ctx, ids.size))
            }
            b.tvExpenseSplitBadge.text = splitText

            val subset = !all
            val participantNames = ids.mapNotNull { id -> families.firstOrNull { it.id == id }?.name }
            val sep = ctx.getString(R.string.list_separator)
            b.tvExpenseParticipants.isVisible = subset && participantNames.isNotEmpty()
            b.tvExpenseParticipants.text =
                ctx.getString(R.string.expense_participants_fmt, participantNames.joinToString(sep))

            b.tvExpenseNote.isVisible = e.note.isNotBlank()
            b.tvExpenseNote.text = ctx.getString(R.string.expense_note_fmt, e.note)

            b.tvExpenseDate.text = if (e.createdAt > 0L) Texts.formatDate(ctx, e.createdAt) else ""

            b.btnEditExpense.isVisible = editable
            b.btnDeleteExpense.isVisible = editable
            b.btnEditExpense.setOnClickListener { onEdit(e) }
            b.btnDeleteExpense.setOnClickListener { onDelete(e) }
        }
    }
}
