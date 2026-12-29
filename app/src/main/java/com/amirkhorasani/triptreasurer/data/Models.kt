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
    var childWeights: MutableList<Double> = mutableListOf()
) {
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
    var currency: String = ""
)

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
    var exchangeRates: MutableMap<String, Double> = mutableMapOf()
)

data class FamilySummary(
    val family: Family,
    val shares: Double,
    val paid: Double,
    val fairShare: Double,
    val balance: Double
)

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
    val transfers: List<Transfer>
)

enum class SettlementMode(val id: String) {
    PER_CURRENCY("per_currency"),
    UNIFIED("unified");

    companion object {
        fun fromId(id: String?): SettlementMode = values().firstOrNull { it.id == id } ?: PER_CURRENCY
    }
}
