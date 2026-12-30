package com.amirkhorasani.triptreasurer.data

data class Family(
    var id: String,
    var name: String,
    var adults: Int,
    var children: Int,
    var allFull: Boolean,
    var childWeight: Double,
    var phoneNumber: String = "",
    /** Optional per-child weights (index 0 = first child). Missing entries fall back to [childWeight]. */
    var childWeights: MutableList<Double> = mutableListOf(),
    /**
     * Amounts (keyed by currency) this family handed to the trip treasurer at the start
     * of the trip. Empty by default; always 0 for the treasurer family itself.
     */
    var initialContributions: MutableMap<String, Double> = mutableMapOf()
) {
    /** Non-negative initial fund this family recorded for [currency] (0 when unset/invalid). */
    fun contributionFor(currency: String): Double {
        val v = initialContributions[currency] ?: return 0.0
        return if (v.isFinite() && v > 0.0) v else 0.0
    }

    /** True when this family has a positive initial contribution in at least one currency. */
    fun hasAnyContribution(): Boolean = initialContributions.values.any { it.isFinite() && it > 0.0 }

    val peopleCount: Int
        get() = adults + children

    /** Weight of the zero-based child: its own weight if set, otherwise the family default. */
    fun childWeightAt(index: Int): Double = childWeights.getOrNull(index) ?: childWeight

    /** Effective weight of every child (length = children count). */
    fun effectiveChildWeights(): List<Double> {
        if (children <= 0) return emptyList()
        return (0 until children).map { childWeightAt(it) }
    }

    /** Effective share units for this family. */
    val shares: Double
        get() {
            if (allFull) return (adults + children).toDouble()
            var total = adults * 1.0
            for (i in 0 until children) total += childWeightAt(i)
            return total
        }
}

data class Expense(
    var id: String,
    var title: String,
    var amount: Long,
    var payerFamilyId: String,
    var participantIds: MutableList<String> = mutableListOf(),
    var note: String = "",
    var createdAt: Long = 0L,
    /** Currency this expense was paid in. Blank on legacy data means the trip's first currency. */
    var currency: String = "",
    /**
     * Per-family member exclusions for this expense, keyed by familyId.
     * Empty by default (backward compatible: existing saved trips load unchanged).
     * Values are always clamped against the family's current members when shares are computed.
     */
    var excludedMembers: MutableMap<String, MemberExclusion> = mutableMapOf()
)

/**
 * Members of one family that do NOT share a particular expense, even though the family itself
 * is included in it (e.g. one adult said "no dinner", or a specific child was not there).
 */
data class MemberExclusion(
    /** How many adults of the family are excluded (clamped to 0..family.adults). */
    var excludedAdults: Int = 0,
    /** Zero-based indices of excluded children (clamped to the family's current children). */
    var excludedChildIndices: MutableList<Int> = mutableListOf()
) {
    fun isEmpty(): Boolean = excludedAdults <= 0 && excludedChildIndices.isEmpty()
}

data class Trip(
    var id: String,
    var name: String,
    var note: String = "",
    var createdAt: Long = 0L,
    var archived: Boolean = false,
    var allFull: Boolean = false,
    var childWeight: Double = 0.5,
    val families: MutableList<Family> = mutableListOf(),
    val expenses: MutableList<Expense> = mutableListOf(),
    /** Currency labels used by this trip (never empty after creation / loading). */
    var currencies: MutableList<String> = mutableListOf(),
    /** Base currency used for the unified settlement. Always one of [currencies]. */
    var baseCurrency: String = "",
    /** 1 unit of a currency = rate units of [baseCurrency]. */
    var exchangeRates: MutableMap<String, Double> = mutableMapOf(),
    /** ID of the designated treasurer (مادرخرج / أمين الصندوق) family. Null when none is selected. */
    var treasurerFamilyId: String? = null
)

data class FamilySummary(
    val family: Family,
    val shares: Double,
    /** Expenses this family paid directly from its own pocket. */
    val paid: Double,
    val fairShare: Double,
    /** effectivePaid − fairShare (where effectivePaid = paid + deposit − poolReceived). */
    val balance: Double,
    /** Initial fund this family handed to the treasurer (always 0 for the treasurer itself). */
    val deposit: Double = 0.0,
    /** For the treasurer: total pool received from the other families (0 for everyone else). */
    val poolReceived: Double = 0.0,
    /** paid + deposit − poolReceived: what this family effectively covered before the fair share. */
    val effectivePaid: Double = paid
) {
    /** Signed initial-fund adjustment added on top of [paid] to reach [effectivePaid]. */
    val fundAdjustment: Double
        get() = deposit - poolReceived
}

data class Transfer(
    val fromId: String,
    val fromName: String,
    val fromPhone: String,
    val toId: String,
    val toName: String,
    val amount: Long
)

/** One expense inside a calculation group, with amounts already expressed in the group's currency. */
data class CalcRow(
    val expense: Expense,
    val payerFamilyId: String,
    val amount: Double,
    val shares: Map<String, Double>
)

/** Complete calculation for one currency (or for the unified base currency). */
data class CalcGroup(
    val currency: String,
    val title: String,
    /** True when amounts are whole units of [currency] (per-currency mode); false for converted unified amounts. */
    val wholeUnits: Boolean,
    val rows: List<CalcRow>,
    val summaries: List<FamilySummary>,
    val balances: Map<String, Long>,
    val transfers: List<Transfer>,
    /** Treasurer family ID when this trip has a treasurer (already validated against trip.families). */
    val treasurerFamilyId: String? = null,
    /** Total pool the treasurer received from the other families, in this group's currency. */
    val poolReceived: Double = 0.0
)

enum class SettlementMode(val id: String) {
    PER_CURRENCY("per_currency"),
    UNIFIED("unified");

    companion object {
        fun fromId(id: String?): SettlementMode = values().firstOrNull { it.id == id } ?: PER_CURRENCY
    }
}
