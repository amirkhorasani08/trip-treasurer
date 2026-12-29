package com.amirkhorasani.triptreasurer.util

import android.content.Context
import com.amirkhorasani.triptreasurer.R
import java.text.DecimalFormat
import java.text.DecimalFormatSymbols
import java.util.Locale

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

    /** Normalizes Persian / Arabic-Indic digits and separators to ASCII. */
    fun normalize(input: String): String {
        val sb = StringBuilder(input.length)
        for (c in input) {
            when {
                c in '۰'..'۹' -> sb.append(('0'.code + (c.code - '۰'.code)).toChar())
                c in '٠'..'٩' -> sb.append(('0'.code + (c.code - '٠'.code)).toChar())
                c == '٬' || c == '،' || c == ',' || c == ' ' || c == '\u200c' || c == '\u200d' ||
                    c == '\u200e' || c == '\u200f' || c == '\u00a0' -> {}
                c == '٫' -> sb.append('.')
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
}
