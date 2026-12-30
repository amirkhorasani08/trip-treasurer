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
                val trip = Trip(
                    id = o.optString("id", UUID.randomUUID().toString()),
                    name = o.optString("name", ""),
                    note = o.optString("note", ""),
                    createdAt = o.optLong("createdAt", System.currentTimeMillis()),
                    archived = o.optBoolean("archived", false),
                    allFull = o.optBoolean("allFull", false),
                    childWeight = o.optDouble("childWeight", 0.5).let { if (it.isNaN() || it <= 0.0 || it > 1.0) 0.5 else it },
                    families = parseFamilies(o.optJSONArray("families") ?: JSONArray()),
                    expenses = parseExpenses(o.optJSONArray("expenses") ?: JSONArray()),
                    currencies = parseCurrenciesArray(o.optJSONArray("currencies")),
                    baseCurrency = o.optString("baseCurrency", ""),
                    exchangeRates = parseRates(o.optJSONObject("exchangeRates")),
                    treasurerFamilyId = o.optString("treasurerFamilyId", "").trim().takeIf { it.isNotEmpty() }
                )
                normalizeTripCurrency(trip)
                trips.add(trip)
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
                    normalizeTripCurrency(trip)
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

    private fun parseCurrenciesArray(arr: JSONArray?): MutableList<String> {
        val list = LinkedHashSet<String>()
        if (arr != null) {
            for (i in 0 until arr.length()) {
                val c = arr.optString(i, "").trim()
                if (c.isNotEmpty()) list.add(c)
            }
        }
        return list.toMutableList()
    }

    private fun parseRates(obj: JSONObject?): MutableMap<String, Double> {
        val map = LinkedHashMap<String, Double>()
        if (obj != null) {
            val keys = obj.keys()
            while (keys.hasNext()) {
                val k = keys.next()
                val v = obj.optDouble(k, Double.NaN)
                if (k.isNotBlank() && v.isFinite() && v > 0.0) map[k] = v
            }
        }
        return map
    }

    /** Reads per-currency initial fund contributions; ignores blank keys, non-finite and non-positive values. */
    private fun parseContributions(obj: JSONObject?): MutableMap<String, Double> {
        val map = LinkedHashMap<String, Double>()
        if (obj != null) {
            val keys = obj.keys()
            while (keys.hasNext()) {
                val k = keys.next()
                val v = obj.optDouble(k, Double.NaN)
                if (k.isNotBlank() && v.isFinite() && v > 0.0) map[k.trim()] = v
            }
        }
        return map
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
                    childWeights = weights,
                    initialContributions = parseContributions(fo.optJSONObject("initialContributions"))
                )
            )
        }
        return list
    }

    private fun parseMemberExclusions(obj: JSONObject?): MutableMap<String, MemberExclusion> {
        val map = LinkedHashMap<String, MemberExclusion>()
        if (obj == null) return map
        val keys = obj.keys()
        while (keys.hasNext()) {
            val familyId = keys.next()
            val exObj = obj.optJSONObject(familyId) ?: continue
            if (familyId.isBlank()) continue
            val adults = exObj.optInt("excludedAdults", 0).coerceAtLeast(0)
            val childIdx = LinkedHashSet<Int>()
            val childArr = exObj.optJSONArray("excludedChildIndices")
            if (childArr != null) {
                for (k in 0 until childArr.length()) {
                    val idx = childArr.optInt(k, -1)
                    if (idx >= 0) childIdx.add(idx)
                }
            }
            val ex = MemberExclusion(adults, childIdx.sorted().toMutableList())
            if (!ex.isEmpty()) map[familyId] = ex
        }
        return map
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
                    createdAt = eo.optLong("createdAt", 0L),
                    currency = eo.optString("currency", "").trim(),
                    excludedMembers = parseMemberExclusions(eo.optJSONObject("excludedMembers"))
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
        o.put("currencies", JSONArray(t.currencies))
        o.put("baseCurrency", t.baseCurrency)
        if (!t.treasurerFamilyId.isNullOrBlank()) o.put("treasurerFamilyId", t.treasurerFamilyId)
        val rates = JSONObject()
        for ((k, v) in t.exchangeRates) rates.put(k, v)
        o.put("exchangeRates", rates)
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
            val contrib = JSONObject()
            for ((k, v) in f.initialContributions) {
                if (k.isNotBlank() && v.isFinite() && v > 0.0) contrib.put(k, v)
            }
            fo.put("initialContributions", contrib)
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
            eo.put("currency", e.currency)
            if (e.excludedMembers.isNotEmpty()) {
                val excl = JSONObject()
                for ((fid, ex) in e.excludedMembers) {
                    if (fid.isBlank() || ex.isEmpty()) continue
                    val exo = JSONObject()
                    exo.put("excludedAdults", ex.excludedAdults.coerceAtLeast(0))
                    exo.put("excludedChildIndices", JSONArray(ex.excludedChildIndices.distinct().sorted()))
                    excl.put(fid, exo)
                }
                if (excl.length() > 0) eo.put("excludedMembers", excl)
            }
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

    // ---------------------------------------------------------------- currencies

    /** Localized default currency label for a brand-new trip (fa → تومان, ar → ريال, other → USD). */
    fun defaultCurrency(ctx: Context): String = ctx.getString(R.string.default_currency_label)

    /** Splits a comma separated currency list (English `,` or Persian/Arabic `،`), trims and dedupes. */
    fun parseCurrencies(raw: String, fallback: String): List<String> {
        val parts = raw.split(',', '،', '，', '、').map { it.trim() }.filter { it.isNotEmpty() }
        val distinct = LinkedHashSet<String>()
        for (p in parts) distinct.add(p)
        if (distinct.isEmpty()) distinct.add(fallback)
        return distinct.toList()
    }

    /** Makes sure every loaded/new trip has at least one currency, a valid base and no orphan expense currency. */
    fun normalizeTripCurrency(trip: Trip) {
        val cleaned = LinkedHashSet<String>()
        for (c in trip.currencies) {
            val t = c.trim()
            if (t.isNotEmpty()) cleaned.add(t)
        }
        for (e in trip.expenses) {
            val c = e.currency.trim()
            if (c.isNotEmpty()) {
                cleaned.add(c)
                e.currency = c
            }
        }
        if (cleaned.isEmpty()) cleaned.add(defaultCurrency(appContext))
        trip.currencies.clear()
        trip.currencies.addAll(cleaned)
        for (e in trip.expenses) {
            if (e.currency.isBlank()) e.currency = trip.currencies.first()
        }
        if (trip.baseCurrency.isBlank() || !trip.currencies.contains(trip.baseCurrency)) {
            trip.baseCurrency = trip.currencies.first()
        }
        val keys = trip.exchangeRates.keys.toList()
        for (k in keys) {
            if (k == trip.baseCurrency) trip.exchangeRates.remove(k)
        }
        val treasurerId = trip.treasurerFamilyId
        if (treasurerId != null && trip.families.none { it.id == treasurerId }) {
            trip.treasurerFamilyId = null
        }
    }

    /** Effective currency of an expense (blank legacy value → the trip's first currency). */
    fun expenseCurrency(trip: Trip, e: Expense): String =
        e.currency.takeIf { it.isNotBlank() } ?: trip.currencies.firstOrNull() ?: ""

    /** Valid base currency for the trip (falls back to the first currency). */
    fun baseCurrencyOf(trip: Trip): String {
        val b = trip.baseCurrency
        return if (b.isNotBlank() && trip.currencies.contains(b)) b else (trip.currencies.firstOrNull() ?: "")
    }

    /** Rate of [currency] in the base currency (1 for the base itself, 1 if unset/invalid). */
    fun rateFor(trip: Trip, currency: String): Double {
        val base = baseCurrencyOf(trip)
        if (currency == base) return 1.0
        val r = trip.exchangeRates[currency]
        return if (r != null && r.isFinite() && r > 0.0) r else 1.0
    }

    fun hasRate(trip: Trip, currency: String): Boolean {
        val base = baseCurrencyOf(trip)
        if (currency == base) return true
        val r = trip.exchangeRates[currency]
        return r != null && r.isFinite() && r > 0.0
    }

    /** Saves a single exchange rate without notifying listeners (safe to call while typing). */
    fun setExchangeRate(trip: Trip, currency: String, rate: Double?) {
        if (rate != null && rate.isFinite() && rate > 0.0) {
            trip.exchangeRates[currency] = rate
        } else {
            trip.exchangeRates.remove(currency)
        }
        save()
    }

    /** Changes the base currency; existing rates are cleared because they were relative to the old base. */
    fun setBaseCurrency(trip: Trip, currency: String) {
        if (!trip.currencies.contains(currency)) return
        if (trip.baseCurrency == currency) return
        trip.baseCurrency = currency
        trip.exchangeRates.clear()
        save()
        notifyChanged()
    }

    // ---------------------------------------------------------------- trips

    private fun createDefaultTrip(notify: Boolean = true): Trip {
        val def = defaultCurrency(appContext)
        val trip = Trip(
            id = UUID.randomUUID().toString(),
            name = appContext.getString(R.string.default_trip_name),
            createdAt = System.currentTimeMillis(),
            currencies = mutableListOf(def),
            baseCurrency = def
        )
        trips.add(trip)
        activeTripId = trip.id
        save()
        if (notify) notifyChanged()
        return trip
    }

    fun addTrip(name: String, note: String, currencies: List<String> = emptyList()): Trip {
        val list = LinkedHashSet<String>()
        for (c in currencies) {
            val t = c.trim()
            if (t.isNotEmpty()) list.add(t)
        }
        if (list.isEmpty()) list.add(defaultCurrency(appContext))
        val first = list.first()
        val trip = Trip(
            id = UUID.randomUUID().toString(),
            name = name,
            note = note,
            createdAt = System.currentTimeMillis(),
            currencies = list.toMutableList(),
            baseCurrency = first
        )
        trips.add(trip)
        activeTripId = trip.id
        save()
        notifyChanged()
        return trip
    }

    fun updateTripInfo(trip: Trip, name: String, note: String, currencies: List<String> = emptyList()) {
        trip.name = name
        trip.note = note
        if (currencies.isNotEmpty()) {
            val merged = LinkedHashSet<String>()
            for (c in currencies) {
                val t = c.trim()
                if (t.isNotEmpty()) merged.add(t)
            }
            // Never hide a currency that existing expenses are still recorded in.
            for (e in trip.expenses) {
                val c = expenseCurrency(trip, e)
                if (c.isNotBlank()) merged.add(c)
            }
            if (merged.isNotEmpty()) {
                trip.currencies.clear()
                trip.currencies.addAll(merged)
            }
            if (!trip.currencies.contains(trip.baseCurrency)) {
                trip.baseCurrency = trip.currencies.first()
                trip.exchangeRates.clear()
            }
        }
        normalizeTripCurrency(trip)
        save()
        notifyChanged()
    }

    /** Updates only the currency list (keeps name and note). */
    fun updateTripCurrencies(trip: Trip, currencies: List<String>) {
        updateTripInfo(trip, trip.name, trip.note, currencies)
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
        val wasTreasurer = trip.treasurerFamilyId == id
        trip.families.removeAll { it.id == id }
        for (e in trip.expenses) {
            e.participantIds.removeAll { it == id }
            e.excludedMembers.remove(id)
        }
        if (wasTreasurer) {
            // The fund belonged to the deleted treasurer: clear the role and everyone's recorded contributions.
            trip.treasurerFamilyId = null
            for (f in trip.families) f.initialContributions.clear()
        }
        save()
        notifyChanged()
    }

    // ---------------------------------------------------------------- treasurer & initial fund

    /** The designated treasurer family of [trip], or null when none is selected (or it no longer exists). */
    fun treasurerFamily(trip: Trip): Family? {
        val id = trip.treasurerFamilyId ?: return null
        return trip.families.firstOrNull { it.id == id }
    }

    /**
     * Initial fund [f] handed to the treasurer in [currency]. Always 0 for the treasurer itself
     * or when the trip has no treasurer.
     */
    fun depositOf(trip: Trip, f: Family, currency: String): Double {
        val treasurer = treasurerFamily(trip) ?: return 0.0
        if (f.id == treasurer.id) return 0.0
        return f.contributionFor(currency)
    }

    /** Total pool the treasurer received from the other families in one currency (per-currency mode). */
    fun poolReceivedInCurrency(trip: Trip, currency: String): Double {
        val treasurer = treasurerFamily(trip) ?: return 0.0
        return trip.families.filter { it.id != treasurer.id }.sumOf { it.contributionFor(currency) }
    }

    /** Total pool the treasurer received, converted into the trip's base currency (unified mode). */
    fun poolReceivedUnified(trip: Trip): Double {
        val treasurer = treasurerFamily(trip) ?: return 0.0
        var sum = 0.0
        for (f in trip.families) {
            if (f.id == treasurer.id) continue
            for (c in trip.currencies) {
                val v = f.contributionFor(c)
                if (v > 0.0) sum += v * rateFor(trip, c)
            }
        }
        return sum
    }

    /** Marks [familyId] as the trip treasurer; any previous treasurer is replaced (null clears the role). */
    fun setTreasurer(trip: Trip, familyId: String?) {
        val valid = familyId?.takeIf { id -> trip.families.any { it.id == id } }
        if (trip.treasurerFamilyId == valid) return
        trip.treasurerFamilyId = valid
        save()
        notifyChanged()
    }

    /** Saves one family's initial fund for one currency (null/zero/negative removes it). */
    fun setContribution(family: Family, currency: String, amount: Double?) {
        val c = currency.trim()
        if (c.isEmpty()) return
        if (amount != null && amount.isFinite() && amount > 0.0) {
            family.initialContributions[c] = amount
        } else {
            family.initialContributions.remove(c)
        }
        save()
        notifyChanged()
    }

    fun addExpense(trip: Trip, e: Expense) {
        if (e.currency.isBlank()) e.currency = trip.currencies.firstOrNull() ?: ""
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

    private fun sharesForAmount(trip: Trip, e: Expense, amount: Double): Map<String, Double> {
        val ids = validParticipantIds(trip, e)
        val weights = LinkedHashMap<String, Double>()
        var total = 0.0
        for (id in ids) {
            val f = trip.families.firstOrNull { it.id == id } ?: continue
            val w = effectiveWeight(f, e)
            if (w > 0.0) {
                weights[id] = w
                total += w
            }
        }
        if (total <= 0.0) {
            // Every participating family excluded all of its members for this expense.
            // Nobody else shares it, so the payer bears the whole amount (keeps sums exact:
            // sum(fairShares) == amount and sum(netBalances) == 0).
            val payer = trip.families.firstOrNull { it.id == e.payerFamilyId } ?: return emptyMap()
            return mapOf(payer.id to amount)
        }
        return weights.mapValues { (_, w) -> amount * w / total }
    }

    /** Clamps raw stored exclusion values against the family's current members; null when empty. */
    fun normalizeExclusion(family: Family, raw: MemberExclusion?): MemberExclusion? {
        if (raw == null) return null
        val adults = raw.excludedAdults.coerceIn(0, family.adults)
        val kids = raw.excludedChildIndices
            .filter { it in 0 until family.children }
            .distinct()
            .sorted()
            .toMutableList()
        if (adults <= 0 && kids.isEmpty()) return null
        return MemberExclusion(adults, kids)
    }

    /** Clamped effective exclusion of [family] on [expense], or null when nobody is excluded. */
    fun effectiveExclusion(family: Family, expense: Expense): MemberExclusion? =
        normalizeExclusion(family, expense.excludedMembers[family.id])

    /**
     * Effective share weight of [family] on [expense] after per-member exclusions.
     * 0.0 means the whole family (or every member) is excluded and owes nothing for it.
     */
    fun effectiveWeight(family: Family, expense: Expense): Double =
        effectiveWeight(family, effectiveExclusion(family, expense))

    /** Effective share weight of [family] with an explicit (raw or clamped) exclusion. */
    fun effectiveWeight(family: Family, exclusion: MemberExclusion?): Double {
        if (exclusion == null) return family.shares
        val clamped = normalizeExclusion(family, exclusion) ?: return family.shares
        val remainingAdults = (family.adults - clamped.excludedAdults).coerceAtLeast(0)
        val excludedKids = clamped.excludedChildIndices.toSet()
        var childWeightSum = 0.0
        for (i in 0 until family.children) {
            if (i in excludedKids) continue
            childWeightSum += if (family.allFull) 1.0 else family.childWeightAt(i)
        }
        return remainingAdults * 1.0 + childWeightSum
    }

    /** Fair share of each participating family for one expense, in the expense's own currency. */
    fun expenseShares(trip: Trip, e: Expense): Map<String, Double> = sharesForAmount(trip, e, e.amount.toDouble())

    private fun buildCalcGroup(
        trip: Trip,
        currency: String,
        title: String,
        wholeUnits: Boolean,
        rows: List<CalcRow>,
        deposits: Map<String, Double> = emptyMap()
    ): CalcGroup {
        val paid = HashMap<String, Double>()
        val share = HashMap<String, Double>()
        for (f in trip.families) {
            paid[f.id] = 0.0
            share[f.id] = 0.0
        }
        for (r in rows) {
            val currentPaid = paid[r.payerFamilyId]
            if (currentPaid != null) paid[r.payerFamilyId] = currentPaid + r.amount
            for ((id, s) in r.shares) {
                val cur = share[id]
                if (cur != null) share[id] = cur + s
            }
        }
        val treasurer = treasurerFamily(trip)
        val treasurerId = treasurer?.id
        var pool = 0.0
        if (treasurerId != null) {
            for (f in trip.families) {
                if (f.id != treasurerId) {
                    val dep = deposits[f.id] ?: 0.0
                    if (dep.isFinite() && dep > 0.0) pool += dep
                }
            }
        }
        val summaries = trip.families.map { f ->
            val p = paid[f.id] ?: 0.0
            val s = share[f.id] ?: 0.0
            val dep = if (treasurerId != null && f.id != treasurerId) {
                val raw = deposits[f.id] ?: 0.0
                if (raw.isFinite() && raw > 0.0) raw else 0.0
            } else {
                0.0
            }
            val poolReceived = if (treasurerId != null && f.id == treasurerId) pool else 0.0
            val effectivePaid = p + dep - poolReceived
            FamilySummary(f, f.shares, p, s, effectivePaid - s, dep, poolReceived, effectivePaid)
        }
        val balances = roundedBalances(summaries)
        val transfers = transfersForBalances(trip, balances)
        return CalcGroup(
            currency = currency,
            title = title,
            wholeUnits = wholeUnits,
            rows = rows,
            summaries = summaries,
            balances = balances,
            transfers = transfers,
            treasurerFamilyId = treasurerId,
            poolReceived = pool
        )
    }

    /** Calculation for a single currency, using only the expenses paid in that currency. */
    fun calcPerCurrency(trip: Trip, currency: String): CalcGroup {
        val rows = trip.expenses
            .filter { expenseCurrency(trip, it) == currency }
            .map { e ->
                val amt = e.amount.toDouble()
                CalcRow(e, e.payerFamilyId, amt, sharesForAmount(trip, e, amt))
            }
        val deposits = LinkedHashMap<String, Double>()
        for (f in trip.families) deposits[f.id] = depositOf(trip, f, currency)
        return buildCalcGroup(trip, currency, currency, wholeUnits = true, rows = rows, deposits = deposits)
    }

    /** Calculation with every expense converted into the trip's base currency. */
    fun calcUnified(trip: Trip): CalcGroup {
        val base = baseCurrencyOf(trip)
        val rows = trip.expenses.map { e ->
            val cur = expenseCurrency(trip, e)
            val amt = e.amount.toDouble() * rateFor(trip, cur)
            CalcRow(e, e.payerFamilyId, amt, sharesForAmount(trip, e, amt))
        }
        val deposits = LinkedHashMap<String, Double>()
        for (f in trip.families) {
            var sum = 0.0
            for (c in trip.currencies) {
                val v = depositOf(trip, f, c)
                if (v > 0.0) sum += v * rateFor(trip, c)
            }
            deposits[f.id] = sum
        }
        return buildCalcGroup(trip, base, base, wholeUnits = false, rows = rows, deposits = deposits)
    }

    /** One group per trip currency, or a single unified group in the base currency when [mode] is UNIFIED. */
    fun calcGroups(trip: Trip, mode: SettlementMode): List<CalcGroup> {
        val list = trip.currencies.ifEmpty { listOf("") }
        if (list.size <= 1) return listOf(calcPerCurrency(trip, list.first()))
        return if (mode == SettlementMode.UNIFIED) {
            listOf(calcUnified(trip))
        } else {
            list.map { calcPerCurrency(trip, it) }
        }
    }

    /** Raw totals per currency (each in its own currency). */
    fun rawTotalsByCurrency(trip: Trip): Map<String, Long> {
        val out = LinkedHashMap<String, Long>()
        for (c in trip.currencies) out[c] = 0L
        for (e in trip.expenses) {
            val c = expenseCurrency(trip, e)
            out[c] = (out[c] ?: 0L) + e.amount
        }
        return out
    }

    /** Kept for compatibility: summaries in the first currency. */
    fun summaries(trip: Trip): List<FamilySummary> = calcPerCurrency(trip, trip.currencies.firstOrNull() ?: "").summaries

    /** Round balances to whole units while keeping the total at exactly zero (largest remainder method). */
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

    /** Greedy minimal transfer plan from a map of rounded balances. */
    fun transfersForBalances(trip: Trip, balances: Map<String, Long>): List<Transfer> {
        val bal = balances.toMutableMap()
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

    /** Kept for compatibility: settlements of the first currency. */
    fun settlements(trip: Trip): List<Transfer> {
        val first = trip.currencies.firstOrNull() ?: ""
        return calcPerCurrency(trip, first).transfers
    }
}
