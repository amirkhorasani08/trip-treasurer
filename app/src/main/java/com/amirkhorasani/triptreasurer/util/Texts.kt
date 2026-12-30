package com.amirkhorasani.triptreasurer.util

import android.content.Context
import com.amirkhorasani.triptreasurer.R
import com.amirkhorasani.triptreasurer.data.Expense
import com.amirkhorasani.triptreasurer.data.Family
import com.amirkhorasani.triptreasurer.data.MemberExclusion
import com.amirkhorasani.triptreasurer.data.SettlementMode
import com.amirkhorasani.triptreasurer.data.Trip
import com.amirkhorasani.triptreasurer.data.TripRepository
import kotlin.math.abs
import kotlin.math.roundToLong

object Texts {
    fun isTreasurer(trip: Trip, f: Family): Boolean = TripRepository.treasurerFamily(trip)?.id == f.id

    /** All non-zero initial fund contributions of [f] across the trip currencies, e.g. "٥٠٠٬٠٠٠ تومان, 20 USD". */
    fun contributionSummaryText(ctx: Context, trip: Trip, f: Family): String {
        val sep = ctx.getString(R.string.list_separator)
        val parts = trip.currencies.mapNotNull { c ->
            val v = f.contributionFor(c)
            if (v > 0.0) Fmt.moneyDecimal(ctx, v, c) else null
        }
        if (parts.isEmpty()) return ctx.getString(R.string.contribution_none)
        return parts.joinToString(sep)
    }

    /** Signed amount with explicit + or - prefix, e.g. "+60 USD" / "-60 USD" / "0 USD". */
    fun signedMoneyAdaptive(ctx: Context, value: Double, currency: String, wholeUnits: Boolean): String {
        if (wholeUnits) {
            val l = value.roundToLong()
            val body = Fmt.money(ctx, abs(l), currency)
            return when {
                l > 0L -> "+$body"
                l < 0L -> "-$body"
                else -> body
            }
        }
        val body = Fmt.moneyDecimal(ctx, abs(value), currency)
        return when {
            value > 0.0000001 -> "+$body"
            value < -0.0000001 -> "-$body"
            else -> body
        }
    }
    fun familyDetail(ctx: Context, f: Family): String {
        val parts = ArrayList<String>()
        if (f.adults > 0) {
            parts.add(ctx.getString(R.string.family_detail_adults, Fmt.count(ctx, f.adults)))
        }
        if (f.children > 0) {
            parts.add(ctx.getString(R.string.family_detail_children, Fmt.count(ctx, f.children), childWeightsText(ctx, f)))
        }
        if (parts.isEmpty()) return ctx.getString(R.string.family_detail_empty)
        return ctx.getString(R.string.family_detail_total, parts.joinToString(" + "), Fmt.share(ctx, f.shares))
    }

    /**
     * Human-readable child weights: one value when all children share the same weight,
     * otherwise the individual list (e.g. "0.5, 0.25").
     */
    fun childWeightsText(ctx: Context, f: Family): String {
        if (f.children <= 0) return ""
        if (f.allFull) return Fmt.share(ctx, 1.0)
        val weights = f.effectiveChildWeights()
        val distinct = weights.distinct()
        if (distinct.size <= 1) return Fmt.share(ctx, weights.firstOrNull() ?: f.childWeight)
        val sep = ctx.getString(R.string.list_separator)
        return weights.joinToString(sep) { Fmt.share(ctx, it) }
    }

    /** Compact exclusion summary for one family, e.g. "−۱ بزرگسال، −کودک ۲". */
    fun exclusionBadgeText(ctx: Context, family: Family, exclusion: MemberExclusion): String {
        val clamped = TripRepository.normalizeExclusion(family, exclusion) ?: return ""
        val parts = ArrayList<String>()
        if (clamped.excludedAdults > 0) {
            parts.add(ctx.getString(R.string.excl_adult_fmt, Fmt.count(ctx, clamped.excludedAdults)))
        }
        for (idx in clamped.excludedChildIndices) {
            parts.add(ctx.getString(R.string.excl_child_fmt, Fmt.count(ctx, idx + 1)))
        }
        return parts.joinToString(ctx.getString(R.string.list_separator))
    }

    /** Very compact exclusion tag for dense table cells, e.g. "−۱ب، −ک۲". */
    fun exclusionShortTag(ctx: Context, family: Family, exclusion: MemberExclusion): String {
        val clamped = TripRepository.normalizeExclusion(family, exclusion) ?: return ""
        val parts = ArrayList<String>()
        if (clamped.excludedAdults > 0) {
            parts.add(ctx.getString(R.string.excl_adult_short_fmt, Fmt.count(ctx, clamped.excludedAdults)))
        }
        for (idx in clamped.excludedChildIndices) {
            parts.add(ctx.getString(R.string.excl_child_short_fmt, Fmt.count(ctx, idx + 1)))
        }
        return parts.joinToString(ctx.getString(R.string.list_separator))
    }

    /** "Ali: −1 adults • Sara: −child 2" for one expense, or "" when nobody is excluded. */
    fun expenseExclusionsText(ctx: Context, trip: Trip, e: Expense): String {
        val participantIds = TripRepository.validParticipantIds(trip, e).toSet()
        val items = ArrayList<String>()
        for (f in trip.families) {
            if (f.id !in participantIds) continue
            val ex = TripRepository.effectiveExclusion(f, e) ?: continue
            val badge = exclusionBadgeText(ctx, f, ex)
            if (badge.isNotBlank()) {
                items.add(ctx.getString(R.string.expense_exclusion_item_fmt, f.name, badge))
            }
        }
        if (items.isEmpty()) return ""
        return items.joinToString(ctx.getString(R.string.exclusion_families_separator))
    }

    fun formatDate(ctx: Context, millis: Long): String = DateCalc.format(ctx, millis)

    /** Gregorian to Jalali (Solar Hijri) date conversion. */
    fun toJalali(gy0: Int, gm: Int, gd: Int): Triple<Int, Int, Int> {
        val gdm = intArrayOf(0, 31, 59, 90, 120, 151, 181, 212, 243, 273, 304, 334)
        val gy2 = if (gm > 2) gy0 + 1 else gy0
        var days = 355666 + (365 * gy0) + ((gy2 + 3) / 4) - ((gy2 + 99) / 100) + ((gy2 + 399) / 400) + gd + gdm[gm - 1]
        var jy = -1595 + (33 * (days / 12053))
        days %= 12053
        jy += 4 * (days / 1461)
        days %= 1461
        if (days > 365) {
            jy += (days - 1) / 365
            days = (days - 1) % 365
        }
        val jm: Int
        val jd: Int
        if (days < 186) {
            jm = 1 + days / 31
            jd = 1 + days % 31
        } else {
            jm = 7 + (days - 186) / 30
            jd = 1 + (days - 186) % 30
        }
        return Triple(jy, jm, jd)
    }

    /** Raw totals of the trip, one amount per currency joined with the list separator. */
    fun tripTotalsText(ctx: Context, trip: Trip): String {
        val currencies = trip.currencies.ifEmpty { listOf("") }
        if (currencies.size <= 1) {
            return Fmt.money(ctx, trip.expenses.sumOf { it.amount }, currencies.first())
        }
        val totals = TripRepository.rawTotalsByCurrency(trip)
        val sep = ctx.getString(R.string.list_separator)
        return currencies.joinToString(sep) { c -> Fmt.money(ctx, totals[c] ?: 0L, c) }
    }

    /** "1 USD = 50,000 تومان • 1 EUR = ..." for the unified mode. */
    fun ratesNoteText(ctx: Context, trip: Trip): String {
        val base = TripRepository.baseCurrencyOf(trip)
        val parts = trip.currencies.filter { it != base }.map { c ->
            ctx.getString(
                R.string.rate_line_fmt,
                c,
                Fmt.amountNumber(ctx, TripRepository.rateFor(trip, c), wholeUnits = false),
                base
            )
        }
        if (parts.isEmpty()) return ""
        return ctx.getString(R.string.unified_rates_note_fmt, parts.joinToString(" • "))
    }

    /** Per-currency raw total and its converted value in the base currency, joined with bullets. */
    fun unifiedBreakdownText(ctx: Context, trip: Trip): String {
        val base = TripRepository.baseCurrencyOf(trip)
        val totals = TripRepository.rawTotalsByCurrency(trip)
        val parts = trip.currencies.map { c ->
            val raw = totals[c] ?: 0L
            val converted = raw.toDouble() * TripRepository.rateFor(trip, c)
            ctx.getString(
                R.string.unified_breakdown_line_fmt,
                Fmt.money(ctx, raw, c),
                Fmt.moneyDecimal(ctx, converted, base)
            )
        }
        return parts.joinToString(" • ")
    }

    /** Total trip amount converted into the base currency. */
    fun unifiedTotalText(ctx: Context, trip: Trip): String {
        val base = TripRepository.baseCurrencyOf(trip)
        val totals = TripRepository.rawTotalsByCurrency(trip)
        var sum = 0.0
        for ((c, raw) in totals) sum += raw.toDouble() * TripRepository.rateFor(trip, c)
        return ctx.getString(R.string.unified_total_fmt, base, Fmt.moneyDecimal(ctx, sum, base))
    }

    fun buildReport(ctx: Context, trip: Trip, mode: SettlementMode = SettlementMode.PER_CURRENCY): String {
        val sb = StringBuilder()
        sb.append(ctx.getString(R.string.report_title)).append('\n')
        sb.append(ctx.getString(R.string.report_trip_fmt, trip.name)).append('\n')
        sb.append(ctx.getString(R.string.report_date_fmt, formatDate(ctx, System.currentTimeMillis()))).append("\n\n")

        val families = trip.families
        val treasurer = TripRepository.treasurerFamily(trip)
        sb.append(ctx.getString(R.string.report_families_header)).append('\n')
        if (families.isEmpty()) {
            sb.append("—\n")
        } else {
            for (f in families) {
                val detail = familyDetail(ctx, f)
                if (treasurer != null && f.id == treasurer.id) {
                    sb.append(
                        ctx.getString(
                            R.string.report_family_line_treasurer,
                            f.name,
                            ctx.getString(R.string.treasurer_badge),
                            detail
                        )
                    ).append('\n')
                } else {
                    sb.append(ctx.getString(R.string.report_family_line, f.name, detail)).append('\n')
                }
            }
        }

        sb.append('\n').append(ctx.getString(R.string.report_expenses_header)).append('\n')
        sb.append(
            ctx.getString(
                R.string.report_expenses_summary,
                Fmt.count(ctx, trip.expenses.size),
                tripTotalsText(ctx, trip)
            )
        ).append('\n')
        for (e in trip.expenses) {
            val payer = families.firstOrNull { it.id == e.payerFamilyId }?.name ?: "—"
            val currency = TripRepository.expenseCurrency(trip, e)
            val excluded = expenseExclusionsText(ctx, trip, e)
            val line = if (excluded.isNotBlank()) {
                ctx.getString(
                    R.string.report_expense_line_excluded,
                    e.title,
                    Fmt.money(ctx, e.amount, currency),
                    payer,
                    excluded
                )
            } else {
                ctx.getString(R.string.report_expense_line, e.title, Fmt.money(ctx, e.amount, currency), payer)
            }
            sb.append(line).append('\n')
        }

        val multi = trip.currencies.size >= 2
        val unified = multi && mode == SettlementMode.UNIFIED
        if (unified) {
            sb.append('\n').append(unifiedTotalText(ctx, trip)).append('\n')
            val breakdown = unifiedBreakdownText(ctx, trip)
            if (breakdown.isNotBlank()) sb.append(breakdown).append('\n')
            val rates = ratesNoteText(ctx, trip)
            if (rates.isNotBlank()) sb.append(rates).append('\n')
        }

        for (g in TripRepository.calcGroups(trip, mode)) {
            val balancesHeader = if (unified) {
                ctx.getString(R.string.report_unified_balances_header_fmt, g.currency)
            } else {
                ctx.getString(R.string.report_currency_balances_header_fmt, g.currency)
            }
            sb.append('\n').append(balancesHeader).append('\n')
            val hasTreasurer = g.treasurerFamilyId != null
            if (hasTreasurer) {
                val treasurerName = g.summaries.firstOrNull { it.family.id == g.treasurerFamilyId }?.family?.name ?: "—"
                sb.append(
                    ctx.getString(
                        R.string.report_pool_line_fmt,
                        treasurerName,
                        Fmt.moneyAdaptive(ctx, g.poolReceived, g.currency, g.wholeUnits)
                    )
                ).append('\n')
            }
            for (s in g.summaries) {
                val b = g.balances[s.family.id] ?: 0L
                val paid = Fmt.moneyAdaptive(ctx, s.paid, g.currency, g.wholeUnits)
                val fair = Fmt.moneyAdaptive(ctx, s.fairShare, g.currency, g.wholeUnits)
                val shares = Fmt.share(ctx, s.family.shares)
                val line = if (hasTreasurer) {
                    val fund = signedMoneyAdaptive(ctx, s.fundAdjustment, g.currency, g.wholeUnits)
                    val name = if (s.family.id == g.treasurerFamilyId) {
                        ctx.getString(R.string.name_with_badge_fmt, s.family.name, ctx.getString(R.string.treasurer_badge))
                    } else {
                        s.family.name
                    }
                    when {
                        b > 0 -> ctx.getString(R.string.report_balance_line_fund_creditor, name, shares, paid, fund, fair, Fmt.money(ctx, b, g.currency))
                        b < 0 -> ctx.getString(R.string.report_balance_line_fund_debtor, name, shares, paid, fund, fair, Fmt.money(ctx, -b, g.currency))
                        else -> ctx.getString(R.string.report_balance_line_fund_settled, name, shares, paid, fund, fair)
                    }
                } else {
                    when {
                        b > 0 -> ctx.getString(R.string.report_balance_line_creditor, s.family.name, shares, paid, fair, Fmt.money(ctx, b, g.currency))
                        b < 0 -> ctx.getString(R.string.report_balance_line_debtor, s.family.name, shares, paid, fair, Fmt.money(ctx, -b, g.currency))
                        else -> ctx.getString(R.string.report_balance_line_settled, s.family.name, shares, paid, fair)
                    }
                }
                sb.append(line).append('\n')
            }

            val settlementsHeader = if (unified) {
                ctx.getString(R.string.report_unified_settlements_header_fmt, g.currency)
            } else {
                ctx.getString(R.string.report_currency_settlements_header_fmt, g.currency)
            }
            sb.append('\n').append(settlementsHeader).append('\n')
            if (g.transfers.isEmpty()) {
                sb.append(ctx.getString(R.string.report_all_settled)).append('\n')
            } else {
                for (t in g.transfers) {
                    sb.append(
                        ctx.getString(R.string.report_settlement_line, t.fromName, Fmt.money(ctx, t.amount, g.currency), t.toName)
                    ).append('\n')
                }
            }
        }

        sb.append('\n').append(ctx.getString(R.string.report_footer)).append('\n')
        return sb.toString()
    }
}
