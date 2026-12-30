package com.amirkhorasani.triptreasurer.util

import android.text.Editable
import android.text.TextWatcher
import android.widget.EditText

/**
 * Live 3-digit thousand grouping for money / price inputs.
 *
 * - Groups the integer part with commas while typing ("1000000" -> "1,000,000") and keeps
 *   the caret after the same digit the user was typing.
 * - When [allowDecimals] is true, one decimal point and the fractional digits are preserved
 *   as typed ("1234." stays "1,234.", "1234.50" stays "1,234.50").
 * - Normalizes Persian / Arabic-Indic / full-width digits and decimal marks, and strips
 *   grouping separators and spaces, so numbers typed on fa/ar or full-width keyboards are
 *   always safe for [Num.parseLong] / [Num.parseDouble].
 * - Never recurses infinitely: the internal [updating] flag ignores the callback fired by
 *   its own rewrite of the editable.
 */
class ThousandsTextWatcher(
    private val editText: EditText,
    private val allowDecimals: Boolean = true,
    private val maxIntegerDigits: Int = 15,
    private val maxFractionDigits: Int = 4
) : TextWatcher {

    private var updating = false

    override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) = Unit
    override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) = Unit

    override fun afterTextChanged(s: Editable?) {
        if (updating) return
        val editable = s ?: return
        val raw = editable.toString()
        val rawCursor = editText.selectionStart.coerceIn(0, raw.length)
        val result = format(raw, rawCursor)
        if (result.text == raw) return
        updating = true
        try {
            // setText (rather than editable.replace) keeps grouping commas even when the field's
            // inputType installs a digits KeyListener filter, which would reject commas on replace.
            editText.setText(result.text)
            editText.setSelection(result.cursor.coerceIn(0, result.text.length))
        } finally {
            updating = false
        }
    }

    /** Formatted text plus the caret index that keeps the same significant characters before it. */
    data class Formatted(val text: String, val cursor: Int)

    fun format(raw: String, rawCursor: Int): Formatted {
        // In comma-decimal locales (de/es/fr/sv, fa/ar) the numeric keyboard may send ',' as
        // the decimal key. Treat the last comma as a decimal point when there is no explicit
        // decimal mark and it is not a 3-digit grouping (e.g. "12,5" -> "12.5", "1," -> "1.").
        val commaDecimalIndex = if (allowDecimals &&
            raw.none { it == '.' || it == '٫' || it == '．' }
        ) {
            var lastComma = -1
            for (i in raw.indices) if (raw[i] in ",٬،，") lastComma = i
            if (lastComma >= 0) {
                var digitsAfter = 0
                for (i in lastComma + 1 until raw.length) {
                    val m = mapChar(raw[i])
                    if (m != null && m in '0'..'9') digitsAfter++
                }
                if (digitsAfter != 3) lastComma else -1
            } else {
                -1
            }
        } else {
            -1
        }

        val intPart = StringBuilder()
        val fracPart = StringBuilder()
        var hasDot = false
        var significantBefore = 0

        for (i in raw.indices) {
            val c = raw[i]
            val mapped = if (i == commaDecimalIndex) '.' else (mapChar(c) ?: continue)
            if (mapped == '.') {
                if (!allowDecimals) break // integer-only field: drop the decimal part
                if (hasDot) continue
                hasDot = true
                if (i < rawCursor) significantBefore++
                continue
            }
            if (hasDot) {
                if (fracPart.length >= maxFractionDigits) continue
                fracPart.append(mapped)
            } else {
                if (intPart.length >= maxIntegerDigits) continue
                intPart.append(mapped)
            }
            if (i < rawCursor) significantBefore++
        }

        // Drop redundant leading zeros (keep a single 0 right before a decimal point).
        var firstNonZero = 0
        while (firstNonZero < intPart.length - 1 && intPart[firstNonZero] == '0') firstNonZero++
        val intClean = if (intPart.isEmpty()) "" else intPart.substring(firstNonZero)

        val out = StringBuilder()
        if (intClean.isEmpty()) {
            if (hasDot) {
                out.append('0').append('.')
                if (significantBefore > 0) significantBefore++ // the inserted leading 0
            }
        } else {
            val len = intClean.length
            for (i in intClean.indices) {
                if (i > 0 && (len - i) % 3 == 0) out.append(',')
                out.append(intClean[i])
            }
            if (hasDot) out.append('.')
        }
        out.append(fracPart)

        val text = out.toString()
        var cursor = if (significantBefore <= 0) {
            0
        } else {
            var seen = 0
            var pos = 0
            while (pos < text.length && seen < significantBefore) {
                val ch = text[pos]
                if (ch in '0'..'9' || ch == '.') seen++
                pos++
            }
            if (seen < significantBefore) text.length else pos
        }
        // If the caret sits right after a grouping separator, keep it after the separator
        // instead of pulling it back to the digit before the comma.
        val afterGrouping = rawCursor > 0 && rawCursor <= raw.length &&
            raw[rawCursor - 1] in ",٬،， \u00a0\u202f\u2009"
        if (afterGrouping && cursor < text.length && text[cursor] == ',') cursor++
        return Formatted(text, cursor)
    }

    companion object {
        /**
         * Maps Persian / Arabic-Indic / full-width digits to ASCII, decimal marks to '.',
         * and returns null for grouping separators and invisible directional characters.
         */
        fun mapChar(c: Char): Char? = when (c) {
            in '0'..'9' -> c
            in '۰'..'۹' -> ('0'.code + (c.code - '۰'.code)).toChar()
            in '٠'..'٩' -> ('0'.code + (c.code - '٠'.code)).toChar()
            in '０'..'９' -> ('0'.code + (c.code - '０'.code)).toChar()
            '.', '٫', '．' -> '.'
            ',', '٬', '،', '，', ' ', '\u00a0', '\u202f', '\u2009',
            '\u200c', '\u200d', '\u200e', '\u200f' -> null
            else -> null
        }
    }
}
