package com.amirkhorasani.triptreasurer.data

import android.content.Context
import android.content.SharedPreferences
import com.amirkhorasani.triptreasurer.R
import org.json.JSONArray
import org.json.JSONObject
import java.util.UUID
import kotlin.math.floor

/**
 * Single source of truth for all trips. Everything is stored locally in SharedPreferences as JSON.
 */
object TripRepository {
    const val PREFS_NAME = "trip_treasurer_prefs"
    private const val KEY_TRIPS = "trips_v1"
    private const val KEY_ACTIVE = "active_trip_id"

    // Legacy single-trip keys (used only for a one-time migration)
    private const val LEGACY_KEY_FAMILIES = "families"
    private const val LEGACY_KEY_EXPENSES = "expenses"
    private const val LEGACY_KEY_ALL_FULL = "global_all_full"
    private const val LEGACY_KEY_CHILD_WEIGHT = "global_child_weight"

    private lateinit var prefs: SharedPreferences
    private lateinit var appContext: Context
    private var initialized = false

    val trips: MutableList<Trip> = mutableListOf()
    var activeTripId: String? = null

    private val listeners = mutableListOf<() -> Unit>()

    val activeTrip: Trip
        get() = trips.firstOrNull { it.id == activeTripId }
            ?: trips.firstOrNull { !it.archived }
            ?: trips.first()

    fun init(context: Context) {
        if (initialized) return
        appContext = context.applicationContext
        prefs = appContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        load()
        initialized = true
        if (trips.isEmpty()) {
            createDefaultTrip(notify = false)
        }
        ensureValidActive()
    }

    fun addListener(l: () -> Unit) {
        if (!listeners.contains(l)) listeners.add(l)
    }

    fun removeListener(l: () -> Unit) {
        listeners.remove(l)
    }

    fun notifyChanged() {
        for (l in listeners.toList()) l.invoke()
    }

    // ---------------------------------------------------------------- persistence

    private fun load() {
        trips.clear()
        try {
            val arr = JSONArray(prefs.getString(KEY_TRIPS, "[]"))
            for (i in 0 until arr.length()) {
                val o = arr.getJSONObject(i)
                trips.add(
                    Trip(
                        id = o.optString("id", UUID.randomUUID().toString()),
                        name = o.optString("name", ""),
                        note = o.optString("note", ""),
                        createdAt = o.optLong("createdAt", System.currentTimeMillis()),
                        archived = o.optBoolean("archived", false),
                        allFull = o.optBoolean("allFull", false),
                        childWeight = o.optDouble("childWeight", 0.5).let { if (it.isNaN() || it <= 0.0 || it > 1.0) 0.5 else it },
                        families = parseFamilies(o.optJSONArray("families") ?: JSONArray()),
                        expenses = parseExpenses(o.optJSONArray("expenses") ?: JSONArray())
                    )
                )
            }
        } catch (e: Exception) {
            trips.clear()
        }
        activeTripId = prefs.getString(KEY_ACTIVE, null)

        // One-time migration from the old single-trip storage format.
        if (trips.isEmpty()) {
            val legacyFamilies = prefs.getString(LEGACY_KEY_FAMILIES, null)
            if (!legacyFamilies.isNullOrBlank() && legacyFamilies != "[]") {
                try {
                    val families = parseFamilies(JSONArray(legacyFamilies))
                    val expenses = parseExpenses(JSONArray(prefs.getString(LEGACY_KEY_EXPENSES, "[]") ?: "[]"))
                    val trip = Trip(
                        id = UUID.randomUUID().toString(),
                        name = appContext.getString(R.string.default_trip_name),
                        createdAt = System.currentTimeMillis(),
                        archived = false,
                        allFull = prefs.getBoolean(LEGACY_KEY_ALL_FULL, false),
                        childWeight = (prefs.getString(LEGACY_KEY_CHILD_WEIGHT, "0.5") ?: "0.5").toDoubleOrNull()
                            ?.takeIf { it > 0.0 && it <= 1.0 } ?: 0.5,
                        families = families,
                        expenses = expenses
                    )
                    trips.add(trip)
                    activeTripId = trip.id
                    prefs.edit().remove(LEGACY_KEY_FAMILIES).remove(LEGACY_KEY_EXPENSES).apply()
                    save()
                } catch (e: Exception) {
                    // Ignore corrupt legacy data
                }
            }
        }
        ensureValidActive()
    }

    private fun parseFamilies(arr: JSONArray): MutableList<Family> {
        val list = mutableListOf<Family>()
        for (j in 0 until arr.length()) {
            val fo = arr.getJSONObject(j)
            val weights = mutableListOf<Double>()
            val weightsArr = fo.optJSONArray("childWeights")
            if (weightsArr != null) {
                for (k in 0 until weightsArr.length()) {
                    val w = weightsArr.optDouble(k, Double.NaN)
                    if (!w.isNaN() && w.isFinite() && w > 0.0 && w <= 1.0) weights.add(w)
                }
            }
            list.add(
                Family(
                    id = fo.optString("id", UUID.randomUUID().toString()),
                    name = fo.optString("name", ""),
                    adults = fo.optInt("adults", 1).coerceAtLeast(0),
                    children = fo.optInt("children", 0).coerceAtLeast(0),
                    allFull = fo.optBoolean("allFull", false),
                    childWeight = fo.optDouble("childWeight", 0.5).let { if (it.isNaN() || it <= 0.0 || it > 1.0) 0.5 else it },
                    phoneNumber = fo.optString("phoneNumber", ""),
                    childWeights = weights
                )
            )
        }
        return list
    }

    private fun parseExpenses(arr: JSONArray): MutableList<Expense> {
        val list = mutableListOf<Expense>()
        for (j in 0 until arr.length()) {
            val eo = arr.getJSONObject(j)
            val pIds = mutableListOf<String>()
            val pArr = eo.optJSONArray("participantIds") ?: JSONArray()
            for (k in 0 until pArr.length()) pIds.add(pArr.getString(k))
            list.add(
                Expense(
                    id = eo.optString("id", UUID.randomUUID().toString()),
                    title = eo.optString("title", ""),
                    amount = eo.optLong("amount", 0L),
                    payerFamilyId = eo.optString("payerFamilyId", ""),
                    participantIds = pIds,
                    note = eo.optString("note", ""),
                    createdAt = eo.optLong("createdAt", 0L)
                )
            )
        }
        return list
    }

    fun save() {
        val arr = JSONArray()
        for (t in trips) arr.put(tripToJson(t))
        prefs.edit()
            .putString(KEY_TRIPS, arr.toString())
            .putString(KEY_ACTIVE, activeTripId)
            .apply()
    }

    private fun tripToJson(t: Trip): JSONObject {
        val o = JSONObject()
        o.put("id", t.id)
        o.put("name", t.name)
        o.put("note", t.note)
        o.put("createdAt", t.createdAt)
        o.put("archived", t.archived)
        o.put("allFull", t.allFull)
        o.put("childWeight", t.childWeight)
        val famArr = JSONArray()
        for (f in t.families) {
            val fo = JSONObject()
            fo.put("id", f.id)
            fo.put("name", f.name)
            fo.put("adults", f.adults)
            fo.put("children", f.children)
            fo.put("allFull", f.allFull)
            fo.put("childWeight", f.childWeight)
            fo.put("phoneNumber", f.phoneNumber)
            fo.put("childWeights", JSONArray(f.childWeights))
            famArr.put(fo)
        }
        o.put("families", famArr)
        val expArr = JSONArray()
        for (e in t.expenses) {
            val eo = JSONObject()
            eo.put("id", e.id)
            eo.put("title", e.title)
            eo.put("amount", e.amount)
            eo.put("payerFamilyId", e.payerFamilyId)
            eo.put("participantIds", JSONArray(e.participantIds))
            eo.put("note", e.note)
            eo.put("createdAt", e.createdAt)
            expArr.put(eo)
        }
        o.put("expenses", expArr)
        return o
    }

    private fun ensureValidActive() {
        if (trips.isEmpty()) return
        if (trips.none { it.id == activeTripId }) {
            activeTripId = trips.firstOrNull { !it.archived }?.id ?: trips.first().id
        }
    }

    // ---------------------------------------------------------------- trips

    private fun createDefaultTrip(notify: Boolean = true): Trip {
        val trip = Trip(
            id = UUID.randomUUID().toString(),
            name = appContext.getString(R.string.default_trip_name),
            createdAt = System.currentTimeMillis()
        )
        trips.add(trip)
        activeTripId = trip.id
        save()
        if (notify) notifyChanged()
        return trip
    }

    fun addTrip(name: String, note: String): Trip {
        val trip = Trip(
            id = UUID.randomUUID().toString(),
            name = name,
            note = note,
            createdAt = System.currentTimeMillis()
        )
        trips.add(trip)
        activeTripId = trip.id
        save()
        notifyChanged()
        return trip
    }

    fun updateTripInfo(trip: Trip, name: String, note: String) {
        trip.name = name
        trip.note = note
        save()
        notifyChanged()
    }

    fun selectTrip(id: String) {
        if (activeTripId != id && trips.any { it.id == id }) {
            activeTripId = id
            save()
            notifyChanged()
        }
    }

    fun setArchived(trip: Trip, archived: Boolean) {
        trip.archived = archived
        if (archived) {
            if (activeTripId == trip.id) {
                activeTripId = trips.firstOrNull { !it.archived }?.id ?: trip.id
            }
        } else {
            activeTripId = trip.id
        }
        save()
        notifyChanged()
    }

    fun deleteTrip(trip: Trip) {
        trips.removeAll { it.id == trip.id }
        if (trips.isEmpty()) {
            createDefaultTrip(notify = false)
        } else if (activeTripId == trip.id) {
            activeTripId = trips.firstOrNull { !it.archived }?.id ?: trips.first().id
        }
        save()
        notifyChanged()
    }

    fun clearAllData() {
        trips.clear()
        activeTripId = null
        createDefaultTrip(notify = false)
        notifyChanged()
    }

    // ---------------------------------------------------------------- families & expenses

    fun addFamily(trip: Trip, f: Family) {
        trip.families.add(f)
        save()
        notifyChanged()
    }

    fun updateFamily() {
        save()
        notifyChanged()
    }

    fun deleteFamily(trip: Trip, id: String) {
        trip.families.removeAll { it.id == id }
        for (e in trip.expenses) e.participantIds.removeAll { it == id }
        save()
        notifyChanged()
    }

    fun addExpense(trip: Trip, e: Expense) {
        trip.expenses.add(e)
        save()
        notifyChanged()
    }

    fun updateExpense() {
        save()
        notifyChanged()
    }

    fun deleteExpense(trip: Trip, id: String) {
        trip.expenses.removeAll { it.id == id }
        save()
        notifyChanged()
    }

    fun setGlobalAllFull(trip: Trip, value: Boolean) {
        trip.allFull = value
        for (f in trip.families) f.allFull = value
        save()
        notifyChanged()
    }

    fun setGlobalChildWeight(trip: Trip, weight: Double) {
        trip.childWeight = weight
        trip.allFull = false
        for (f in trip.families) {
            f.allFull = false
            f.childWeight = weight
            // Applying a global weight resets individual child weights uniformly.
            f.childWeights.clear()
        }
        save()
        notifyChanged()
    }

    // ---------------------------------------------------------------- calculations

    /** Ids of the families that share the given expense (empty list means all families). */
    fun validParticipantIds(trip: Trip, e: Expense): List<String> {
        if (e.participantIds.isEmpty()) return trip.families.map { it.id }
        val valid = e.participantIds.filter { id -> trip.families.any { it.id == id } }
        return if (valid.isEmpty()) trip.families.map { it.id } else valid
    }

    /** Fair share (in Tomans) of each participating family for one expense, weighted by family share units. */
    fun expenseShares(trip: Trip, e: Expense): Map<String, Double> {
        val ids = validParticipantIds(trip, e)
        val weights = LinkedHashMap<String, Double>()
        var total = 0.0
        for (id in ids) {
            val f = trip.families.firstOrNull { it.id == id } ?: continue
            val w = f.shares
            if (w > 0.0) {
                weights[id] = w
                total += w
            }
        }
        if (total <= 0.0) return emptyMap()
        return weights.mapValues { (_, w) -> e.amount.toDouble() * w / total }
    }

    fun summaries(trip: Trip): List<FamilySummary> {
        val paid = HashMap<String, Long>()
        val share = HashMap<String, Double>()
        for (f in trip.families) {
            paid[f.id] = 0L
            share[f.id] = 0.0
        }
        for (e in trip.expenses) {
            val p = paid[e.payerFamilyId]
            if (p != null) paid[e.payerFamilyId] = p + e.amount
            for ((id, s) in expenseShares(trip, e)) {
                val cur = share[id]
                if (cur != null) share[id] = cur + s
            }
        }
        return trip.families.map { f ->
            val p = paid[f.id] ?: 0L
            val s = share[f.id] ?: 0.0
            FamilySummary(f, f.shares, p, s, p - s)
        }
    }

    /** Round balances to whole Tomans while keeping the total at exactly zero. */
    fun roundedBalances(list: List<FamilySummary>): Map<String, Long> {
        if (list.isEmpty()) return emptyMap()
        class Item(val id: String, val floorValue: Long, val frac: Double)

        val items = list.map { s ->
            val fl = floor(s.balance)
            Item(s.family.id, fl.toLong(), s.balance - fl)
        }
        val result = LinkedHashMap<String, Long>()
        for (it0 in items) result[it0.id] = it0.floorValue
        val sumFloors = items.sumOf { it.floorValue }
        var remaining = -sumFloors
        val byFracDesc = items.sortedByDescending { it.frac }
        val byFracAsc = items.sortedBy { it.frac }
        var i = 0
        while (remaining > 0) {
            val it0 = byFracDesc[i % byFracDesc.size]
            result[it0.id] = (result[it0.id] ?: 0L) + 1
            remaining--
            i++
        }
        i = 0
        while (remaining < 0) {
            val it0 = byFracAsc[i % byFracAsc.size]
            result[it0.id] = (result[it0.id] ?: 0L) - 1
            remaining++
            i++
        }
        return result
    }

    /** Greedy minimal set of transfers: largest debtor pays largest creditor until everything is settled. */
    fun settlements(trip: Trip): List<Transfer> {
        val sums = summaries(trip)
        val bal = roundedBalances(sums).toMutableMap()
        val byId = trip.families.associateBy { it.id }
        val out = mutableListOf<Transfer>()
        var guard = 0
        while (guard < 10000) {
            guard++
            val creditor = bal.entries.filter { it.value > 0 }.maxByOrNull { it.value } ?: break
            val debtor = bal.entries.filter { it.value < 0 }.minByOrNull { it.value } ?: break
            val amount = minOf(creditor.value, -debtor.value)
            if (amount <= 0) break
            val from = byId[debtor.key]
            val to = byId[creditor.key]
            out.add(
                Transfer(
                    fromId = debtor.key,
                    fromName = from?.name ?: "",
                    fromPhone = from?.phoneNumber ?: "",
                    toId = creditor.key,
                    toName = to?.name ?: "",
                    amount = amount
                )
            )
            bal[creditor.key] = creditor.value - amount
            bal[debtor.key] = debtor.value + amount
        }
        return out
    }
}
