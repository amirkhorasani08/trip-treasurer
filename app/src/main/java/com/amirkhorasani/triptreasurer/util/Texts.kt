package com.amirkhorasani.triptreasurer.util

import android.content.Context
import com.amirkhorasani.triptreasurer.R
import com.amirkhorasani.triptreasurer.data.Family
import com.amirkhorasani.triptreasurer.data.Trip
import com.amirkhorasani.triptreasurer.data.TripRepository
import kotlin.math.roundToLong

object Texts {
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

    fun buildReport(ctx: Context, trip: Trip): String {
        val sb = StringBuilder()
        sb.append(ctx.getString(R.string.report_title)).append('\n')
        sb.append(ctx.getString(R.string.report_trip_fmt, trip.name)).append('\n')
        sb.append(ctx.getString(R.string.report_date_fmt, formatDate(ctx, System.currentTimeMillis()))).append("\n\n")

        val families = trip.families
        val sums = TripRepository.summaries(trip)
        val balances = TripRepository.roundedBalances(sums)
        val total = trip.expenses.sumOf { it.amount }

        sb.append(ctx.getString(R.string.report_families_header)).append('\n')
        if (families.isEmpty()) {
            sb.append("—\n")
        } else {
            for (f in families) {
                sb.append(ctx.getString(R.string.report_family_line, f.name, familyDetail(ctx, f))).append('\n')
            }
        }

        sb.append('\n').append(ctx.getString(R.string.report_expenses_header)).append('\n')
        sb.append(
            ctx.getString(
                R.string.report_expenses_summary,
                Fmt.count(ctx, trip.expenses.size),
                Fmt.toman(ctx, total)
            )
        ).append('\n')
        for (e in trip.expenses) {
            val payer = families.firstOrNull { it.id == e.payerFamilyId }?.name ?: "—"
            sb.append(ctx.getString(R.string.report_expense_line, e.title, Fmt.toman(ctx, e.amount), payer)).append('\n')
        }

        sb.append('\n').append(ctx.getString(R.string.report_balances_header)).append('\n')
        for (s in sums) {
            val b = balances[s.family.id] ?: 0L
            val paid = Fmt.toman(ctx, s.paid)
            val fair = Fmt.toman(ctx, s.fairShare.roundToLong())
            val shares = Fmt.share(ctx, s.family.shares)
            val line = when {
                b > 0 -> ctx.getString(R.string.report_balance_line_creditor, s.family.name, shares, paid, fair, Fmt.toman(ctx, b))
                b < 0 -> ctx.getString(R.string.report_balance_line_debtor, s.family.name, shares, paid, fair, Fmt.toman(ctx, -b))
                else -> ctx.getString(R.string.report_balance_line_settled, s.family.name, shares, paid, fair)
            }
            sb.append(line).append('\n')
        }

        sb.append('\n').append(ctx.getString(R.string.report_settlements_header)).append('\n')
        val transfers = TripRepository.settlements(trip)
        if (transfers.isEmpty()) {
            sb.append(ctx.getString(R.string.report_all_settled)).append('\n')
        } else {
            for (t in transfers) {
                sb.append(ctx.getString(R.string.report_settlement_line, t.fromName, Fmt.toman(ctx, t.amount), t.toName)).append('\n')
            }
        }

        sb.append('\n').append(ctx.getString(R.string.report_footer)).append('\n')
        return sb.toString()
    }
}
