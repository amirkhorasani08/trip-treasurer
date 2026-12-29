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
import com.amirkhorasani.triptreasurer.data.TripRepository
import com.amirkhorasani.triptreasurer.databinding.DialogFamilyBinding
import com.amirkhorasani.triptreasurer.databinding.FragmentFamiliesBinding
import com.amirkhorasani.triptreasurer.databinding.ItemChildWeightBinding
import com.amirkhorasani.triptreasurer.databinding.ItemFamilyBinding
import com.amirkhorasani.triptreasurer.util.Fmt
import com.amirkhorasani.triptreasurer.util.Num
import com.amirkhorasani.triptreasurer.util.Texts
import com.amirkhorasani.triptreasurer.util.Ui
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import java.util.UUID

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
            onCall = { phone -> dialPhone(requireContext(), phone) }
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
                if (!ok) return@setOnClickListener

                val phone = db.etFamilyPhone.text?.toString()?.trim().orEmpty()

                if (existing == null) {
                    TripRepository.addFamily(
                        trip,
                        Family(
                            id = UUID.randomUUID().toString(),
                            name = name,
                            adults = finalAdults,
                            children = finalChildren,
                            allFull = allFull,
                            childWeight = storedWeight,
                            phoneNumber = phone,
                            childWeights = finalWeights
                        )
                    )
                } else {
                    existing.name = name
                    existing.adults = finalAdults
                    existing.children = finalChildren
                    existing.allFull = allFull
                    existing.childWeight = storedWeight
                    existing.phoneNumber = phone
                    existing.childWeights = finalWeights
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
        MaterialAlertDialogBuilder(ctx)
            .setTitle(R.string.delete_family_title)
            .setMessage(ctx.getString(R.string.delete_family_msg, f.name))
            .setNegativeButton(R.string.cancel, null)
            .setPositiveButton(R.string.delete) { _, _ ->
                TripRepository.deleteFamily(trip, f.id)
            }
            .show()
    }
}

private fun childOrdinalLabel(ctx: Context, number: Int): String = when (number) {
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

private class FamilyAdapter(
    private val onEdit: (Family) -> Unit,
    private val onDelete: (Family) -> Unit,
    private val onCall: (String) -> Unit
) : RecyclerView.Adapter<FamilyAdapter.VH>() {

    private var items: List<Family> = emptyList()
    var editable: Boolean = true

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
