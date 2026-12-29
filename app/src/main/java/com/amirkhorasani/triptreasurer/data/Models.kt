package com.amirkhorasani.triptreasurer.data

data class Family(
    var id: String,
    var name: String,
    var adults: Int,
    var children: Int,
    var allFull: Boolean,
    var childWeight: Double,
    var phoneNumber: String = ""
) {
    val peopleCount: Int
        get() = adults + children

    /** Effective share units for this family. */
    val shares: Double
        get() = if (allFull) (adults + children).toDouble() else adults * 1.0 + children * childWeight
}

data class Expense(
    var id: String,
    var title: String,
    var amount: Long,
    var payerFamilyId: String,
    var participantIds: MutableList<String> = mutableListOf(),
    var note: String = "",
    var createdAt: Long = 0L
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
    val expenses: MutableList<Expense> = mutableListOf()
)

data class FamilySummary(
    val family: Family,
    val shares: Double,
    val paid: Long,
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
