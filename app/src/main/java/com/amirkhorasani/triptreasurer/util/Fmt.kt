package com.amirkhorasani.triptreasurer.util

import android.content.Context
import com.amirkhorasani.triptreasurer.R
import java.text.DecimalFormat
import java.text.DecimalFormatSymbols
import java.util.Locale
import kotlin.math.roundToLong

object Num {
    fun toPersianDigits(input: String): String {
        val sb = StringBuilder(input.length)
        for (c in input) {
            when {
                c in '0'..'9' -> sb.append(('۰'.code + (c.code - '0'.code)).toChar())
                c == ',' -> sb.append('٬')
                c == '.' -> sb.append('٫')
                else -> sb.append(c)
            }
        }
        return sb.toString()
    }

    /** Normalizes Persian / Arabic-Indic / full-width digits and separators to ASCII. */
    fun normalize(input: String): String {
        val sb = StringBuilder(input.length)
        for (c in input) {
            when {
                c in '۰'..'۹' -> sb.append(('0'.code + (c.code - '۰'.code)).toChar())
                c in '٠'..'٩' -> sb.append(('0'.code + (c.code - '٠'.code)).toChar())
                c in '０'..'９' -> sb.append(('0'.code + (c.code - '０'.code)).toChar())
                c == '٬' || c == '،' || c == ',' || c == '，' || c == ' ' || c == '\u200c' ||
                    c == '\u200d' || c == '\u200e' || c == '\u200f' || c == '\u00a0' ||
                    c == '\u202f' || c == '\u2009' -> {}
                c == '٫' || c == '．' -> sb.append('.')
                else -> sb.append(c)
            }
        }
        return sb.toString()
    }

    fun parseLong(text: String?): Long? {
        if (text == null) return null
        val n = normalize(text)
        if (n.isEmpty()) return null
        for (c in n) if (c !in '0'..'9') return null
        return n.toLongOrNull()
    }

    fun parseInt(text: String?): Int? {
        val l = parseLong(text) ?: return null
        return if (l > Int.MAX_VALUE) null else l.toInt()
    }

    fun parseDouble(text: String?): Double? {
        if (text == null) return null
        val n = normalize(text)
        if (n.isEmpty()) return null
        return n.toDoubleOrNull()
    }

    fun grouped(value: Long): String {
        val df = DecimalFormat("#,##0", DecimalFormatSymbols(Locale.US))
        return df.format(value)
    }

    fun decimal(value: Double): String {
        val df = DecimalFormat("#,##0.##", DecimalFormatSymbols(Locale.US))
        return df.format(value)
    }
}

/** Locale-aware display formatting (Persian digits for Persian, Latin digits otherwise). */
object Fmt {
    fun languageCode(ctx: Context): String {
        return ctx.resources.configuration.locales[0].language
    }

    fun isPersian(ctx: Context): Boolean {
        return languageCode(ctx) == "fa"
    }

    fun digits(ctx: Context, s: String): String = if (isPersian(ctx)) Num.toPersianDigits(s) else s

    fun money(ctx: Context, value: Long): String = digits(ctx, Num.grouped(value))

    fun share(ctx: Context, value: Double): String = digits(ctx, Num.decimal(value))

    fun count(ctx: Context, value: Int): String = digits(ctx, value.toString())

    fun toman(ctx: Context, value: Long): String = ctx.getString(R.string.amount_toman_fmt, money(ctx, value))

    /** Plain grouped number (no currency label). Whole units are rounded when [wholeUnits] is true. */
    fun amountNumber(ctx: Context, value: Double, wholeUnits: Boolean): String =
        if (wholeUnits) digits(ctx, Num.grouped(value.roundToLong())) else digits(ctx, Num.decimal(value))

    /** Number followed by the currency label, e.g. "1,000 USD" or "۱٬۰۰۰ تومان". */
    fun money(ctx: Context, value: Long, currency: String): String =
        ctx.getString(R.string.amount_currency_fmt, digits(ctx, Num.grouped(value)), currency)

    fun moneyDecimal(ctx: Context, value: Double, currency: String): String =
        ctx.getString(R.string.amount_currency_fmt, digits(ctx, Num.decimal(value)), currency)

    fun moneyAdaptive(ctx: Context, value: Double, currency: String, wholeUnits: Boolean): String =
        if (wholeUnits) money(ctx, value.roundToLong(), currency) else moneyDecimal(ctx, value, currency)

    /** Signed number with an explicit + or - prefix, for table balances. */
    fun signedNumber(ctx: Context, value: Double, wholeUnits: Boolean): String {
        if (wholeUnits) {
            val l = value.roundToLong()
            val n = digits(ctx, Num.grouped(kotlin.math.abs(l)))
            return when {
                l > 0L -> "+$n"
                l < 0L -> "-$n"
                else -> n
            }
        }
        val n = digits(ctx, Num.decimal(kotlin.math.abs(value)))
        return when {
            value > 0.0000001 -> "+$n"
            value < -0.0000001 -> "-$n"
            else -> n
        }
    }
}
