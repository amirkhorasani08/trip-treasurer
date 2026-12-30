package com.amirkhorasani.triptreasurer.ui

import android.app.Activity
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.provider.ContactsContract
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.view.inputmethod.EditorInfo
import android.widget.LinearLayout
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AlertDialog
import androidx.core.view.isVisible
import androidx.core.widget.doAfterTextChanged
import androidx.fragment.app.Fragment
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.amirkhorasani.triptreasurer.R
import com.amirkhorasani.triptreasurer.data.Family
import com.amirkhorasani.triptreasurer.data.Trip
import com.amirkhorasani.triptreasurer.data.TripRepository
import com.amirkhorasani.triptreasurer.databinding.DialogEditContributionBinding
import com.amirkhorasani.triptreasurer.databinding.DialogFamilyBinding
import com.amirkhorasani.triptreasurer.databinding.FragmentFamiliesBinding
import com.amirkhorasani.triptreasurer.databinding.ItemChildWeightBinding
import com.amirkhorasani.triptreasurer.databinding.ItemContributionFieldBinding
import com.amirkhorasani.triptreasurer.databinding.ItemFamilyBinding
import com.amirkhorasani.triptreasurer.util.Fmt
import com.amirkhorasani.triptreasurer.util.Num
import com.amirkhorasani.triptreasurer.util.Texts
import com.amirkhorasani.triptreasurer.util.ThousandsTextWatcher
import com.amirkhorasani.triptreasurer.util.Ui
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import com.google.android.material.textfield.TextInputLayout
import java.util.UUID
import kotlin.math.floor

class FamiliesFragment : Fragment() {

    private var _binding: FragmentFamiliesBinding? = null
    private val binding get() = _binding!!
    private lateinit var adapter: FamilyAdapter
    private val refreshListener: () -> Unit = { refresh() }
    private var syncingGlobalUi = false
    private var activeFamilyDialog: DialogFamilyBinding? = null
    private var pendingContact: ((String, String) -> Unit)? = null

    private val contactPicker =
        registerForActivityResult(ActivityResultContracts.StartActivityForResult()) { result ->
            val callback = pendingContact
            pendingContact = null
            if (result.resultCode != Activity.RESULT_OK) return@registerForActivityResult
            val uri = result.data?.data ?: return@registerForActivityResult
            val ctx = context ?: return@registerForActivityResult
            var name = ""
            var number = ""
            try {
                ctx.contentResolver.query(
                    uri,
                    arrayOf(
                        ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME,
                        ContactsContract.CommonDataKinds.Phone.NUMBER
                    ),
                    null, null, null
                )?.use { c ->
                    if (c.moveToFirst()) {
                        val ni = c.getColumnIndex(ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME)
                        val numi = c.getColumnIndex(ContactsContract.CommonDataKinds.Phone.NUMBER)
                        if (ni >= 0) name = c.getString(ni) ?: ""
                        if (numi >= 0) number = c.getString(numi) ?: ""
                    }
                }
            } catch (e: Exception) {
                // treated as load error below
            }
            if (name.isBlank() && number.isBlank()) {
                Toast.makeText(ctx, R.string.contact_load_error, Toast.LENGTH_SHORT).show()
                return@registerForActivityResult
            }
            callback?.invoke(name, number)
        }

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentFamiliesBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        adapter = FamilyAdapter(
            onEdit = { openFamilyDialog(it) },
            onDelete = { confirmDelete(it) },
            onCall = { phone -> dialPhone(requireContext(), phone) },
            onEditContribution = { fam ->
                openEditContributionDialog(requireContext(), TripRepository.activeTrip, fam)
            }
        )
        binding.rvFamilies.layoutManager = LinearLayoutManager(requireContext())
        binding.rvFamilies.adapter = adapter

        binding.fabAddFamily.setOnClickListener { openFamilyDialog(null) }
        binding.btnImportContacts.setOnClickListener {
            launchContactPicker { name, number -> openFamilyDialog(null, name, number) }
        }
        binding.btnReopen.setOnClickListener {
            TripRepository.setArchived(TripRepository.activeTrip, false)
        }
        binding.switchAllFull.setOnCheckedChangeListener { _, checked ->
            if (syncingGlobalUi) return@setOnCheckedChangeListener
            TripRepository.setGlobalAllFull(TripRepository.activeTrip, checked)
        }
        binding.btnApplyChildWeight.setOnClickListener { applyGlobalChildWeight() }
        binding.etGlobalChildWeight.setOnEditorActionListener { _, actionId, _ ->
            if (actionId == EditorInfo.IME_ACTION_DONE) {
                applyGlobalChildWeight()
                true
            } else {
                false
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
        activeFamilyDialog = null
        _binding = null
        super.onDestroyView()
    }

    private fun launchContactPicker(callback: (String, String) -> Unit) {
        val ctx = context ?: return
        pendingContact = callback
        try {
            contactPicker.launch(
                Intent(Intent.ACTION_PICK, ContactsContract.CommonDataKinds.Phone.CONTENT_URI)
            )
        } catch (e: Exception) {
            pendingContact = null
            Toast.makeText(ctx, R.string.no_contacts_app, Toast.LENGTH_SHORT).show()
        }
    }

    private fun refresh() {
        val b = _binding ?: return
        val ctx = context ?: return
        val trip = TripRepository.activeTrip
        val editable = !trip.archived

        b.archivedBanner.isVisible = trip.archived
        b.fabAddFamily.isVisible = editable
        b.btnImportContacts.isEnabled = editable
        b.btnImportContacts.alpha = if (editable) 1f else 0.5f

        b.heroCard.background = Ui.heroBackground(ctx)
        b.tvHeroShares.text = ctx.getString(R.string.share_units_fmt, Fmt.share(ctx, trip.families.sumOf { it.shares }))
        b.chipFamilies.text = ctx.getString(R.string.family_count_fmt, Fmt.count(ctx, trip.families.size))
        b.chipPeople.text = ctx.getString(R.string.people_count_fmt, Fmt.count(ctx, trip.families.sumOf { it.peopleCount }))
        b.chipChildWeight.text = ctx.getString(
            R.string.child_weight_chip_fmt,
            Fmt.share(ctx, if (trip.allFull) 1.0 else trip.childWeight)
        )

        syncingGlobalUi = true
        b.switchAllFull.isChecked = trip.allFull
        syncingGlobalUi = false
        b.switchAllFull.isEnabled = editable
        b.switchAllFull.alpha = if (editable) 1f else 0.5f
        if (!b.etGlobalChildWeight.hasFocus()) {
            b.etGlobalChildWeight.setText(Fmt.share(ctx, trip.childWeight))
        }
        val weightEnabled = editable && !trip.allFull
        b.etGlobalChildWeight.isEnabled = weightEnabled
        b.btnApplyChildWeight.isEnabled = weightEnabled
        b.tilGlobalChildWeight.alpha = if (weightEnabled) 1f else 0.45f

        b.emptyFamilies.isVisible = trip.families.isEmpty()
        b.rvFamilies.isVisible = trip.families.isNotEmpty()
        adapter.editable = editable
        adapter.trip = trip
        adapter.treasurerId = TripRepository.treasurerFamily(trip)?.id
        adapter.submit(trip.families.toList())
    }

    private fun applyGlobalChildWeight() {
        val b = _binding ?: return
        val ctx = context ?: return
        val w = Num.parseDouble(b.etGlobalChildWeight.text?.toString())
        if (w == null || w <= 0.0 || w > 1.0) {
            b.tilGlobalChildWeight.error = ctx.getString(R.string.error_weight_range)
            return
        }
        b.tilGlobalChildWeight.error = null
        b.etGlobalChildWeight.clearFocus()
        TripRepository.setGlobalChildWeight(TripRepository.activeTrip, w)
        Toast.makeText(ctx, R.string.weight_applied, Toast.LENGTH_SHORT).show()
    }

    private fun openFamilyDialog(existing: Family?, prefillName: String = "", prefillPhone: String = "") {
        val ctx = context ?: return
        val trip = TripRepository.activeTrip
        if (trip.archived) return

        val db = DialogFamilyBinding.inflate(layoutInflater)
        activeFamilyDialog = db

        if (existing != null) {
            db.etFamilyName.setText(existing.name)
            db.etAdults.setText(Fmt.count(ctx, existing.adults))
            db.etChildren.setText(Fmt.count(ctx, existing.children))
            db.etFamilyPhone.setText(existing.phoneNumber)
            db.etFamilyChildWeight.setText(Fmt.share(ctx, existing.childWeight))
            db.switchFamilyAllFull.isChecked = existing.allFull
        } else {
            db.etFamilyName.setText(prefillName)
            db.etAdults.setText(Fmt.count(ctx, 1))
            db.etChildren.setText(Fmt.count(ctx, 0))
            db.etFamilyPhone.setText(prefillPhone)
            db.etFamilyChildWeight.setText(Fmt.share(ctx, trip.childWeight))
            db.switchFamilyAllFull.isChecked = trip.allFull
        }
        db.switchFamilyTreasurer.isChecked = existing != null && trip.treasurerFamilyId == existing.id

        val dialogCurrencies = trip.currencies.ifEmpty { listOf("") }
        val contributionFields = addContributionFields(
            ctx,
            db.containerFamilyContributionFields,
            dialogCurrencies,
            existing?.initialContributions ?: emptyMap()
        )

        fun hasOtherTreasurer(): Boolean {
            val id = trip.treasurerFamilyId ?: return false
            if (existing != null && id == existing.id) return false
            return trip.families.any { it.id == id }
        }

        fun syncTreasurerSection() {
            val isTreas = db.switchFamilyTreasurer.isChecked
            val other = if (hasOtherTreasurer()) trip.families.firstOrNull { it.id == trip.treasurerFamilyId } else null
            when {
                isTreas -> {
                    db.tvFamilyTreasurerHint.isVisible = true
                    db.tvFamilyTreasurerHint.text = ctx.getString(R.string.family_treasurer_selected_hint)
                    db.containerFamilyContributions.isVisible = false
                }
                other != null -> {
                    db.tvFamilyTreasurerHint.isVisible = false
                    db.tvFamilyContributionTitle.text =
                        ctx.getString(R.string.contribution_section_title_fmt, other.name)
                    db.tvFamilyContributionHint.text = ctx.getString(R.string.contribution_section_hint)
                    db.containerFamilyContributions.isVisible = true
                }
                else -> {
                    db.tvFamilyTreasurerHint.isVisible = true
                    db.tvFamilyTreasurerHint.text = ctx.getString(R.string.contribution_no_treasurer_hint)
                    db.containerFamilyContributions.isVisible = false
                }
            }
        }
        db.switchFamilyTreasurer.setOnCheckedChangeListener { _, _ -> syncTreasurerSection() }
        syncTreasurerSection()

        fun typedDefaultWeight(): Double {
            val parsed = Num.parseDouble(db.etFamilyChildWeight.text?.toString())
            return if (parsed != null && parsed > 0.0 && parsed <= 1.0) parsed else trip.childWeight
        }

        // Keeps typed per-child weights when the children count changes while editing.
        val weightMemory = mutableListOf<Double>()
        if (existing != null) {
            for (w in existing.childWeights) if (w.isFinite() && w > 0.0 && w <= 1.0) weightMemory.add(w)
            while (weightMemory.size < existing.children) weightMemory.add(existing.childWeight)
        }
        var lastDefaultWeight = typedDefaultWeight()
        val childRows = mutableListOf<ItemChildWeightBinding>()
        var renderingRows = false

        fun updatePreview() {
            val adults = (Num.parseInt(db.etAdults.text?.toString()) ?: 0).coerceAtLeast(0)
            val children = (Num.parseInt(db.etChildren.text?.toString()) ?: 0).coerceAtLeast(0)
            val allFull = db.switchFamilyAllFull.isChecked
            val defW = typedDefaultWeight()
            val weights = MutableList(children) { idx ->
                val w = weightMemory.getOrNull(idx)
                if (w != null && w.isFinite() && w > 0.0 && w <= 1.0) w else defW
            }
            val temp = Family(
                id = "",
                name = "",
                adults = adults,
                children = children,
                allFull = allFull,
                childWeight = defW,
                childWeights = weights
            )
            db.tvFamilyPreview.text = Texts.familyDetail(ctx, temp)
        }

        fun renderChildRows() {
            renderingRows = true
            db.containerChildWeights.removeAllViews()
            childRows.clear()
            val count = (Num.parseInt(db.etChildren.text?.toString()) ?: 0).coerceIn(0, 99)
            val allFull = db.switchFamilyAllFull.isChecked
            while (weightMemory.size < count) weightMemory.add(typedDefaultWeight())
            val show = !allFull && count >= 1
            db.tvChildWeightsLabel.isVisible = show
            db.containerChildWeights.isVisible = show
            if (show) {
                for (i in 0 until count) {
                    val row = ItemChildWeightBinding.inflate(layoutInflater, db.containerChildWeights, false)
                    row.tvChildWeightLabel.text = childOrdinalLabel(ctx, i + 1)
                    row.etChildWeight.setText(Fmt.share(ctx, weightMemory[i]))
                    row.etChildWeight.doAfterTextChanged { text ->
                        if (renderingRows) return@doAfterTextChanged
                        val w = Num.parseDouble(text?.toString())
                        if (w != null && w.isFinite()) weightMemory[i] = w
                        row.tilChildWeight.error = null
                        updatePreview()
                    }
                    db.containerChildWeights.addView(row.root)
                    childRows.add(row)
                }
            }
            renderingRows = false
        }

        fun syncWeightField() {
            val enabled = !db.switchFamilyAllFull.isChecked
            db.tilFamilyChildWeight.isEnabled = enabled
            db.etFamilyChildWeight.isEnabled = enabled
            db.tilFamilyChildWeight.alpha = if (enabled) 1f else 0.45f
        }
        syncWeightField()

        db.switchFamilyAllFull.setOnCheckedChangeListener { _, _ ->
            syncWeightField()
            renderChildRows()
            updatePreview()
        }
        db.etAdults.doAfterTextChanged { updatePreview() }
        db.etChildren.doAfterTextChanged {
            renderChildRows()
            updatePreview()
        }
        db.etFamilyChildWeight.doAfterTextChanged {
            val parsed = Num.parseDouble(db.etFamilyChildWeight.text?.toString())
            if (parsed != null && parsed > 0.0 && parsed <= 1.0 && parsed != lastDefaultWeight) {
                // Children still using the old shared default follow the new default weight.
                for (idx in weightMemory.indices) {
                    if (weightMemory[idx] == lastDefaultWeight) weightMemory[idx] = parsed
                }
                for ((idx, row) in childRows.withIndex()) {
                    if (idx < weightMemory.size) {
                        val formatted = Fmt.share(ctx, weightMemory[idx])
                        if (row.etChildWeight.text?.toString() != formatted) {
                            row.etChildWeight.setText(formatted)
                        }
                    }
                }
                lastDefaultWeight = parsed
            }
            updatePreview()
        }
        renderChildRows()
        updatePreview()

        val dialog = MaterialAlertDialogBuilder(ctx)
            .setTitle(if (existing == null) R.string.dialog_add_family_title else R.string.dialog_edit_family_title)
            .setView(db.root)
            .setNegativeButton(R.string.cancel, null)
            .setPositiveButton(R.string.save, null)
            .create()

        db.btnPickContact.setOnClickListener {
            launchContactPicker { name, number ->
                val d = activeFamilyDialog ?: return@launchContactPicker
                if (number.isNotBlank()) d.etFamilyPhone.setText(number)
                if (d.etFamilyName.text.isNullOrBlank() && name.isNotBlank()) d.etFamilyName.setText(name)
            }
        }

        dialog.setOnShowListener {
            dialog.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener {
                db.tilFamilyName.error = null
                db.tilAdults.error = null
                db.tilChildren.error = null
                db.tilFamilyChildWeight.error = null
                for (row in childRows) row.tilChildWeight.error = null

                var ok = true
                val name = db.etFamilyName.text?.toString()?.trim().orEmpty()
                if (name.isEmpty()) {
                    db.tilFamilyName.error = ctx.getString(R.string.error_name_required)
                    ok = false
                }
                val adultsText = db.etAdults.text?.toString()?.trim().orEmpty()
                val childrenText = db.etChildren.text?.toString()?.trim().orEmpty()
                val adults = if (adultsText.isEmpty()) 0 else Num.parseInt(adultsText)
                val children = if (childrenText.isEmpty()) 0 else Num.parseInt(childrenText)
                if (adults == null || adults < 0 || adults > 99) {
                    db.tilAdults.error = ctx.getString(R.string.error_people_count)
                    ok = false
                }
                if (children == null || children < 0 || children > 99) {
                    db.tilChildren.error = ctx.getString(R.string.error_people_count)
                    ok = false
                }
                if (ok && (adults ?: 0) + (children ?: 0) <= 0) {
                    db.tilAdults.error = ctx.getString(R.string.error_at_least_one_person)
                    ok = false
                }
                val allFull = db.switchFamilyAllFull.isChecked
                val parsedWeight = Num.parseDouble(db.etFamilyChildWeight.text?.toString())
                if (!allFull && (parsedWeight == null || parsedWeight <= 0.0 || parsedWeight > 1.0)) {
                    db.tilFamilyChildWeight.error = ctx.getString(R.string.error_weight_range)
                    ok = false
                }

                val finalAdults = adults ?: 0
                val finalChildren = children ?: 0
                val storedWeight = if (parsedWeight != null && parsedWeight > 0.0 && parsedWeight <= 1.0) {
                    parsedWeight
                } else if (allFull) 1.0 else trip.childWeight

                val finalWeights = mutableListOf<Double>()
                if (finalChildren > 0) {
                    for (i in 0 until finalChildren) {
                        val row = childRows.getOrNull(i)
                        val parsedChild = if (row != null) Num.parseDouble(row.etChildWeight.text?.toString()) else null
                        val w = parsedChild ?: weightMemory.getOrNull(i) ?: trip.childWeight
                        val valid = w.isFinite() && w > 0.0 && w <= 1.0
                        if (!valid && !allFull) {
                            if (row != null) row.tilChildWeight.error = ctx.getString(R.string.error_weight_range)
                            ok = false
                        } else {
                            finalWeights.add(if (valid) w else trip.childWeight)
                        }
                    }
                }
                val isTreasurer = db.switchFamilyTreasurer.isChecked
                val contributionVisible = !isTreasurer && hasOtherTreasurer()
                var parsedContributions: MutableMap<String, Double>? = null
                if (contributionVisible) {
                    for (c in dialogCurrencies) {
                        val til = contributionFields[c] ?: continue
                        til.error = null
                        if (parseContributionField(til) == null) {
                            til.error = ctx.getString(R.string.error_contribution_amount)
                            ok = false
                        }
                    }
                    if (ok) {
                        parsedContributions = collectContributions(existing, dialogCurrencies, contributionFields)
                            .toMutableMap()
                    }
                }
                if (!ok) return@setOnClickListener

                val phone = db.etFamilyPhone.text?.toString()?.trim().orEmpty()

                if (existing == null) {
                    val newFamily = Family(
                        id = UUID.randomUUID().toString(),
                        name = name,
                        adults = finalAdults,
                        children = finalChildren,
                        allFull = allFull,
                        childWeight = storedWeight,
                        phoneNumber = phone,
                        childWeights = finalWeights,
                        initialContributions = parsedContributions ?: mutableMapOf()
                    )
                    TripRepository.addFamily(trip, newFamily)
                    if (isTreasurer) {
                        trip.treasurerFamilyId = newFamily.id
                        TripRepository.updateFamily()
                    }
                } else {
                    val wasTreasurer = trip.treasurerFamilyId == existing.id
                    existing.name = name
                    existing.adults = finalAdults
                    existing.children = finalChildren
                    existing.allFull = allFull
                    existing.childWeight = storedWeight
                    existing.phoneNumber = phone
                    existing.childWeights = finalWeights
                    if (parsedContributions != null) {
                        existing.initialContributions.clear()
                        existing.initialContributions.putAll(parsedContributions)
                    }
                    when {
                        isTreasurer -> trip.treasurerFamilyId = existing.id
                        wasTreasurer -> trip.treasurerFamilyId = null
                    }
                    TripRepository.updateFamily()
                }
                dialog.dismiss()
            }
        }
        dialog.setOnDismissListener {
            if (activeFamilyDialog === db) activeFamilyDialog = null
        }
        dialog.show()
    }

    private fun confirmDelete(f: Family) {
        val ctx = context ?: return
        val trip = TripRepository.activeTrip
        if (trip.archived) return

        val payerCount = trip.expenses.count { it.payerFamilyId == f.id }
        if (payerCount > 0) {
            MaterialAlertDialogBuilder(ctx)
                .setTitle(R.string.cannot_delete_title)
                .setMessage(ctx.getString(R.string.cannot_delete_payer_msg, Fmt.count(ctx, payerCount)))
                .setPositiveButton(R.string.ok, null)
                .show()
            return
        }
        val blockingParticipant = trip.expenses.any { e ->
            e.participantIds.isNotEmpty() && e.participantIds.contains(f.id) &&
                e.participantIds.none { pid -> pid != f.id && trip.families.any { it.id == pid } }
        }
        if (blockingParticipant) {
            MaterialAlertDialogBuilder(ctx)
                .setTitle(R.string.cannot_delete_title)
                .setMessage(R.string.cannot_delete_participant_msg)
                .setPositiveButton(R.string.ok, null)
                .show()
            return
        }
        val isTreasurer = trip.treasurerFamilyId == f.id
        val hasRecordedFunds = trip.families.any { it.id != f.id && it.hasAnyContribution() }
        val deleteMessage = buildString {
            append(ctx.getString(R.string.delete_family_msg, f.name))
            if (isTreasurer && hasRecordedFunds) {
                append("\n\n")
                append(ctx.getString(R.string.delete_treasurer_warning))
            }
        }
        MaterialAlertDialogBuilder(ctx)
            .setTitle(R.string.delete_family_title)
            .setMessage(deleteMessage)
            .setNegativeButton(R.string.cancel, null)
            .setPositiveButton(R.string.delete) { _, _ ->
                TripRepository.deleteFamily(trip, f.id)
            }
            .show()
    }
}

internal fun childOrdinalLabel(ctx: Context, number: Int): String = when (number) {
    1 -> ctx.getString(R.string.child_ordinal_1)
    2 -> ctx.getString(R.string.child_ordinal_2)
    3 -> ctx.getString(R.string.child_ordinal_3)
    4 -> ctx.getString(R.string.child_ordinal_4)
    5 -> ctx.getString(R.string.child_ordinal_5)
    else -> ctx.getString(R.string.child_ordinal_n_fmt, Fmt.count(ctx, number))
}

private fun dialPhone(ctx: Context, phone: String) {
    try {
        val intent = Intent(Intent.ACTION_DIAL, Uri.fromParts("tel", phone, null))
        ctx.startActivity(intent)
    } catch (e: Exception) {
        Toast.makeText(ctx, R.string.no_contacts_app, Toast.LENGTH_SHORT).show()
    }
}

// ------------------------------------------------------------------ initial fund helpers

internal fun formatContributionInput(ctx: Context, value: Double): String {
    if (!value.isFinite() || value <= 0.0) return ""
    val raw = if (value == floor(value)) Num.grouped(value.toLong()) else Num.decimal(value)
    return Fmt.digits(ctx, raw)
}

/** Inflates one numeric contribution field per currency and returns them keyed by currency. */
internal fun addContributionFields(
    ctx: Context,
    container: LinearLayout,
    currencies: List<String>,
    initial: Map<String, Double>
): MutableMap<String, TextInputLayout> {
    val out = LinkedHashMap<String, TextInputLayout>()
    container.removeAllViews()
    for (c in currencies) {
        val row = ItemContributionFieldBinding.inflate(LayoutInflater.from(ctx), container, false)
        row.tilContribution.hint = ctx.getString(R.string.contribution_amount_hint_fmt, c)
        // Live 3-digit thousand grouping while typing (decimals such as 1234.56 preserved).
        row.etContribution.addTextChangedListener(ThousandsTextWatcher(row.etContribution, allowDecimals = true))
        val v = initial[c] ?: 0.0
        if (v.isFinite() && v > 0.0) row.etContribution.setText(formatContributionInput(ctx, v))
        container.addView(row.root)
        out[c] = row.tilContribution
    }
    return out
}

/** Parses one contribution field: blank = 0, negative or non-numeric = invalid (null). */
internal fun parseContributionField(til: TextInputLayout): Double? {
    val raw = til.editText?.text?.toString()?.trim().orEmpty()
    if (raw.isEmpty()) return 0.0
    val v = Num.parseDouble(raw)
    if (v == null || !v.isFinite() || v < 0.0) return null
    return v
}

/** Builds the new contribution map from the dialog fields, keeping entries in currencies not shown. */
internal fun collectContributions(
    family: Family?,
    currencies: List<String>,
    fields: Map<String, TextInputLayout>
): Map<String, Double> {
    val out = LinkedHashMap<String, Double>()
    if (family != null) {
        for ((k, v) in family.initialContributions) {
            if (!currencies.contains(k) && v.isFinite() && v > 0.0) out[k] = v
        }
    }
    for (c in currencies) {
        val til = fields[c] ?: continue
        val v = parseContributionField(til) ?: continue
        if (v > 0.0) out[c] = v
    }
    return out
}

/**
 * Quick editor for one family's initial fund handed to the treasurer. Opens from a family card
 * or from the Settlement tab at any time during the trip (not available on archived trips).
 */
internal fun openEditContributionDialog(ctx: Context, trip: Trip, family: Family) {
    if (trip.archived) return
    val treasurer = TripRepository.treasurerFamily(trip) ?: return
    if (treasurer.id == family.id) return
    val currencies = trip.currencies.ifEmpty { listOf("") }

    val db = DialogEditContributionBinding.inflate(LayoutInflater.from(ctx))
    db.tvContributionDialogTitle.text = ctx.getString(R.string.contribution_dialog_title_fmt, family.name)
    db.tvContributionDialogHint.text =
        ctx.getString(R.string.contribution_dialog_hint_fmt, family.name, treasurer.name)
    val fields = addContributionFields(ctx, db.containerContributionFields, currencies, family.initialContributions)

    val dialog = MaterialAlertDialogBuilder(ctx)
        .setView(db.root)
        .setPositiveButton(R.string.save, null)
        .setNegativeButton(R.string.cancel, null)
        .setNeutralButton(R.string.clear_all, null)
        .create()
    dialog.setOnShowListener {
        dialog.getButton(AlertDialog.BUTTON_NEUTRAL).setOnClickListener {
            for (c in currencies) fields[c]?.editText?.setText("")
        }
        dialog.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener {
            var ok = true
            for (c in currencies) {
                val til = fields[c] ?: continue
                til.error = null
                if (parseContributionField(til) == null) {
                    til.error = ctx.getString(R.string.error_contribution_amount)
                    ok = false
                }
            }
            if (!ok) return@setOnClickListener
            val updated = collectContributions(family, currencies, fields)
            family.initialContributions.clear()
            family.initialContributions.putAll(updated)
            TripRepository.updateFamily()
            dialog.dismiss()
        }
    }
    dialog.show()
}

private class FamilyAdapter(
    private val onEdit: (Family) -> Unit,
    private val onDelete: (Family) -> Unit,
    private val onCall: (String) -> Unit,
    private val onEditContribution: (Family) -> Unit
) : RecyclerView.Adapter<FamilyAdapter.VH>() {

    private var items: List<Family> = emptyList()
    var editable: Boolean = true
    var trip: Trip? = null
    var treasurerId: String? = null

    fun submit(list: List<Family>) {
        items = list
        notifyDataSetChanged()
    }

    override fun getItemCount(): Int = items.size

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): VH {
        return VH(ItemFamilyBinding.inflate(LayoutInflater.from(parent.context), parent, false))
    }

    override fun onBindViewHolder(holder: VH, position: Int) {
        holder.bind(items[position])
    }

    inner class VH(private val b: ItemFamilyBinding) : RecyclerView.ViewHolder(b.root) {
        fun bind(f: Family) {
            val ctx = b.root.context
            b.tvFamilyName.text = f.name
            b.tvFamilyDetail.text = Texts.familyDetail(ctx, f)
            b.tvFamilyShare.text = ctx.getString(R.string.share_count_fmt, Fmt.share(ctx, f.shares))
            b.tvFamilyAvatar.text = f.name.trim().firstOrNull()?.toString()?.uppercase() ?: "•"

            val tid = treasurerId
            val isTreasurer = tid != null && f.id == tid
            b.tvTreasurerBadge.isVisible = isTreasurer

            val activeTrip = trip
            val showContribution = tid != null && !isTreasurer && activeTrip != null
            b.contributionRow.isVisible = showContribution
            if (showContribution && activeTrip != null) {
                b.tvFamilyContribution.text = ctx.getString(
                    R.string.contribution_summary_fmt,
                    Texts.contributionSummaryText(ctx, activeTrip, f)
                )
                b.ivEditContribution.isVisible = editable
                b.contributionRow.isClickable = editable
                b.contributionRow.isFocusable = editable
                b.contributionRow.setOnClickListener {
                    if (editable) onEditContribution(f)
                }
            }

            val hasPhone = f.phoneNumber.isNotBlank()
            b.phoneRow.isVisible = hasPhone
            if (hasPhone) {
                b.tvFamilyPhone.text = f.phoneNumber
                b.phoneRow.setOnClickListener { onCall(f.phoneNumber) }
            }
            b.btnEditFamily.isVisible = editable
            b.btnDeleteFamily.isVisible = editable
            b.btnEditFamily.setOnClickListener { onEdit(f) }
            b.btnDeleteFamily.setOnClickListener { onDelete(f) }
        }
    }
}
