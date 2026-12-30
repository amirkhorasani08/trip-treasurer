package com.amirkhorasani.triptreasurer.util

import android.content.Context
import com.amirkhorasani.triptreasurer.R
import com.amirkhorasani.triptreasurer.data.CalcGroup
import com.amirkhorasani.triptreasurer.data.Trip
import java.io.ByteArrayOutputStream
import java.util.Locale
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream
import kotlin.math.abs
import kotlin.math.floor
import kotlin.math.roundToLong

/**
 * Builds a real, valid `.xlsx` workbook in pure Kotlin (a ZIP of minimal OOXML parts),
 * with one worksheet per currency, a bold header row, numeric cells and an RTL sheet view
 * for Persian / Arabic.
 */
object XlsxWriter {

    private const val STYLE_DEFAULT = 0
    private const val STYLE_HEADER = 1
    private const val STYLE_TEXT = 2
    private const val STYLE_AMOUNT = 3
    private const val STYLE_SUMMARY_LABEL = 4
    private const val STYLE_NET = 5
    private const val STYLE_TITLE = 6
    private const val STYLE_LABEL_BOLD = 7
    private const val STYLE_DASH = 8
    private const val STYLE_SUMMARY_AMOUNT = 9

    fun buildCalculationWorkbook(ctx: Context, trip: Trip, groups: List<CalcGroup>): ByteArray {
        val rtl = isRtlLanguage(ctx)
        val sheetNames = uniqueSheetNames(groups.map { it.currency.ifBlank { ctx.getString(R.string.calc_table_title) } })
        val out = ByteArrayOutputStream()
        ZipOutputStream(out).use { zip ->
            zip.putText("[Content_Types].xml", contentTypesXml(groups.size))
            zip.putText("_rels/.rels", rootRelsXml())
            zip.putText("xl/workbook.xml", workbookXml(sheetNames))
            zip.putText("xl/_rels/workbook.xml.rels", workbookRelsXml(sheetNames.size))
            zip.putText("xl/styles.xml", stylesXml())
            for ((i, g) in groups.withIndex()) {
                zip.putText("xl/worksheets/sheet${i + 1}.xml", sheetXml(ctx, trip, g, rtl))
            }
        }
        return out.toByteArray()
    }

    private fun ZipOutputStream.putText(name: String, text: String) {
        putNextEntry(ZipEntry(name))
        write(text.toByteArray(Charsets.UTF_8))
        closeEntry()
    }

    private fun isRtlLanguage(ctx: Context): Boolean {
        val lang = Fmt.languageCode(ctx)
        return lang == "fa" || lang == "ar"
    }

    // ------------------------------------------------------------------ package parts

    private fun contentTypesXml(sheetCount: Int): String {
        val sb = StringBuilder()
        sb.append("<?xml version=\"1.0\" encoding=\"UTF-8\" standalone=\"yes\"?>")
        sb.append("<Types xmlns=\"http://schemas.openxmlformats.org/package/2006/content-types\">")
        sb.append("<Default Extension=\"rels\" ContentType=\"application/vnd.openxmlformats-package.relationships+xml\"/>")
        sb.append("<Default Extension=\"xml\" ContentType=\"application/xml\"/>")
        sb.append("<Override PartName=\"/xl/workbook.xml\" ContentType=\"application/vnd.openxmlformats-officedocument.spreadsheetml.sheet.main+xml\"/>")
        for (i in 1..sheetCount) {
            sb.append("<Override PartName=\"/xl/worksheets/sheet$i.xml\" ContentType=\"application/vnd.openxmlformats-officedocument.spreadsheetml.worksheet+xml\"/>")
        }
        sb.append("<Override PartName=\"/xl/styles.xml\" ContentType=\"application/vnd.openxmlformats-officedocument.spreadsheetml.styles+xml\"/>")
        sb.append("</Types>")
        return sb.toString()
    }

    private fun rootRelsXml(): String =
        "<?xml version=\"1.0\" encoding=\"UTF-8\" standalone=\"yes\"?>" +
            "<Relationships xmlns=\"http://schemas.openxmlformats.org/package/2006/relationships\">" +
            "<Relationship Id=\"rId1\" Type=\"http://schemas.openxmlformats.org/officeDocument/2006/relationships/officeDocument\" Target=\"xl/workbook.xml\"/>" +
            "</Relationships>"

    private fun workbookXml(sheetNames: List<String>): String {
        val sb = StringBuilder()
        sb.append("<?xml version=\"1.0\" encoding=\"UTF-8\" standalone=\"yes\"?>")
        sb.append("<workbook xmlns=\"http://schemas.openxmlformats.org/spreadsheetml/2006/main\" ")
        sb.append("xmlns:r=\"http://schemas.openxmlformats.org/officeDocument/2006/relationships\">")
        sb.append("<sheets>")
        for ((i, name) in sheetNames.withIndex()) {
            sb.append("<sheet name=\"").append(esc(name)).append("\" sheetId=\"").append(i + 1)
                .append("\" r:id=\"rId").append(i + 1).append("\"/>")
        }
        sb.append("</sheets></workbook>")
        return sb.toString()
    }

    private fun workbookRelsXml(sheetCount: Int): String {
        val sb = StringBuilder()
        sb.append("<?xml version=\"1.0\" encoding=\"UTF-8\" standalone=\"yes\"?>")
        sb.append("<Relationships xmlns=\"http://schemas.openxmlformats.org/package/2006/relationships\">")
        for (i in 1..sheetCount) {
            sb.append("<Relationship Id=\"rId$i\" ")
                .append("Type=\"http://schemas.openxmlformats.org/officeDocument/2006/relationships/worksheet\" ")
                .append("Target=\"worksheets/sheet$i.xml\"/>")
        }
        sb.append("<Relationship Id=\"rId").append(sheetCount + 1).append("\" ")
            .append("Type=\"http://schemas.openxmlformats.org/officeDocument/2006/relationships/styles\" ")
            .append("Target=\"styles.xml\"/>")
        sb.append("</Relationships>")
        return sb.toString()
    }

    private fun stylesXml(): String =
        "<?xml version=\"1.0\" encoding=\"UTF-8\" standalone=\"yes\"?>" +
            "<styleSheet xmlns=\"http://schemas.openxmlformats.org/spreadsheetml/2006/main\">" +
            "<numFmts count=\"1\"><numFmt numFmtId=\"164\" formatCode=\"#,##0.##\"/></numFmts>" +
            "<fonts count=\"3\">" +
            "<font><sz val=\"11\"/><name val=\"Calibri\"/></font>" +
            "<font><b/><sz val=\"11\"/><name val=\"Calibri\"/></font>" +
            "<font><b/><sz val=\"12\"/><name val=\"Calibri\"/></font>" +
            "</fonts>" +
            "<fills count=\"4\">" +
            "<fill><patternFill patternType=\"none\"/></fill>" +
            "<fill><patternFill patternType=\"gray125\"/></fill>" +
            "<fill><patternFill patternType=\"solid\"><fgColor rgb=\"FFE8F1EF\"/><bgColor indexed=\"64\"/></patternFill></fill>" +
            "<fill><patternFill patternType=\"solid\"><fgColor rgb=\"FFD1FAE5\"/><bgColor indexed=\"64\"/></patternFill></fill>" +
            "</fills>" +
            "<borders count=\"2\">" +
            "<border><left/><right/><top/><bottom/><diagonal/></border>" +
            "<border>" +
            "<left style=\"thin\"><color rgb=\"FFD1D5DB\"/></left>" +
            "<right style=\"thin\"><color rgb=\"FFD1D5DB\"/></right>" +
            "<top style=\"thin\"><color rgb=\"FFD1D5DB\"/></top>" +
            "<bottom style=\"thin\"><color rgb=\"FFD1D5DB\"/></bottom>" +
            "<diagonal/>" +
            "</border>" +
            "</borders>" +
            "<cellStyleXfs count=\"1\"><xf numFmtId=\"0\" fontId=\"0\" fillId=\"0\" borderId=\"0\"/></cellStyleXfs>" +
            "<cellXfs count=\"10\">" +
            "<xf numFmtId=\"0\" fontId=\"0\" fillId=\"0\" borderId=\"0\" xfId=\"0\"/>" +
            "<xf numFmtId=\"0\" fontId=\"1\" fillId=\"2\" borderId=\"1\" xfId=\"0\" applyFont=\"1\" applyFill=\"1\" applyBorder=\"1\" applyAlignment=\"1\"><alignment horizontal=\"center\" vertical=\"center\" wrapText=\"1\"/></xf>" +
            "<xf numFmtId=\"0\" fontId=\"0\" fillId=\"0\" borderId=\"1\" xfId=\"0\" applyBorder=\"1\" applyAlignment=\"1\"><alignment vertical=\"center\" wrapText=\"1\"/></xf>" +
            "<xf numFmtId=\"164\" fontId=\"0\" fillId=\"0\" borderId=\"1\" xfId=\"0\" applyNumberFormat=\"1\" applyBorder=\"1\" applyAlignment=\"1\"><alignment vertical=\"center\"/></xf>" +
            "<xf numFmtId=\"0\" fontId=\"1\" fillId=\"2\" borderId=\"1\" xfId=\"0\" applyFont=\"1\" applyFill=\"1\" applyBorder=\"1\" applyAlignment=\"1\"><alignment vertical=\"center\" wrapText=\"1\"/></xf>" +
            "<xf numFmtId=\"164\" fontId=\"1\" fillId=\"3\" borderId=\"1\" xfId=\"0\" applyNumberFormat=\"1\" applyFont=\"1\" applyFill=\"1\" applyBorder=\"1\" applyAlignment=\"1\"><alignment vertical=\"center\"/></xf>" +
            "<xf numFmtId=\"0\" fontId=\"2\" fillId=\"0\" borderId=\"0\" xfId=\"0\" applyFont=\"1\" applyAlignment=\"1\"><alignment vertical=\"center\"/></xf>" +
            "<xf numFmtId=\"0\" fontId=\"1\" fillId=\"0\" borderId=\"0\" xfId=\"0\" applyFont=\"1\" applyAlignment=\"1\"><alignment vertical=\"center\"/></xf>" +
            "<xf numFmtId=\"0\" fontId=\"0\" fillId=\"0\" borderId=\"1\" xfId=\"0\" applyBorder=\"1\" applyAlignment=\"1\"><alignment horizontal=\"center\" vertical=\"center\"/></xf>" +
            "<xf numFmtId=\"164\" fontId=\"1\" fillId=\"2\" borderId=\"1\" xfId=\"0\" applyNumberFormat=\"1\" applyFont=\"1\" applyFill=\"1\" applyBorder=\"1\" applyAlignment=\"1\"><alignment vertical=\"center\"/></xf>" +
            "</cellXfs>" +
            "<cellStyles count=\"1\"><cellStyle name=\"Normal\" xfId=\"0\" builtinId=\"0\"/></cellStyles>" +
            "<dxfs count=\"0\"/>" +
            "<tableStyles count=\"0\" defaultTableStyle=\"TableStyleMedium2\" defaultPivotStyle=\"PivotStyleLight16\"/>" +
            "</styleSheet>"

    // ------------------------------------------------------------------ worksheet

    private fun sheetXml(ctx: Context, trip: Trip, g: CalcGroup, rtl: Boolean): String {
        val sb = StringBuilder()
        sb.append("<?xml version=\"1.0\" encoding=\"UTF-8\" standalone=\"yes\"?>")
        sb.append("<worksheet xmlns=\"http://schemas.openxmlformats.org/spreadsheetml/2006/main\">")
        sb.append("<sheetViews><sheetView workbookViewId=\"0\"")
        if (rtl) sb.append(" rightToLeft=\"1\"")
        sb.append(" tabSelected=\"1\"/></sheetViews>")
        sb.append("<sheetFormatPr defaultRowHeight=\"15\"/>")

        val colCount = 1 + trip.families.size
        sb.append("<cols><col min=\"1\" max=\"1\" width=\"36\" customWidth=\"1\"/>")
        if (colCount >= 2) sb.append("<col min=\"2\" max=\"$colCount\" width=\"16\" customWidth=\"1\"/>")
        sb.append("</cols>")

        sb.append("<sheetData>")
        var rowNum = 0

        // Title block
        val rTitle = ++rowNum
        sb.append("<row r=\"$rTitle\" ht=\"24\" customHeight=\"1\">")
            .append(cellStr("A$rTitle", STYLE_TITLE, trip.name))
            .append("</row>")
        val rSub = ++rowNum
        val subtitle = ctx.getString(
            R.string.calc_table_title_currency_fmt,
            ctx.getString(R.string.calc_table_title),
            g.currency
        )
        sb.append("<row r=\"$rSub\">").append(cellStr("A$rSub", STYLE_LABEL_BOLD, subtitle)).append("</row>")
        val rDate = ++rowNum
        sb.append("<row r=\"$rDate\">")
            .append(cellStr("A$rDate", STYLE_LABEL_BOLD, ctx.getString(R.string.report_date_fmt, Texts.formatDate(ctx, System.currentTimeMillis()))))
            .append("</row>")

        // Header row
        val rHead = ++rowNum
        sb.append("<row r=\"$rHead\" ht=\"22\" customHeight=\"1\">")
        sb.append(cellStr("A$rHead", STYLE_HEADER, ctx.getString(R.string.calc_col_expense)))
        for ((ci, f) in trip.families.withIndex()) {
            sb.append(cellStr("${columnName(ci + 2)}$rHead", STYLE_HEADER, f.name))
        }
        sb.append("</row>")

        if (g.rows.isEmpty()) {
            val rEmpty = ++rowNum
            sb.append("<row r=\"$rEmpty\">")
                .append(cellStr("A$rEmpty", STYLE_TEXT, ctx.getString(R.string.calc_no_expenses)))
                .append("</row>")
        }

        // Expense rows: each family's share (numeric cells)
        for ((idx, r) in g.rows.withIndex()) {
            val rn = ++rowNum
            sb.append("<row r=\"$rn\" ht=\"18\" customHeight=\"1\">")
            val payerName = trip.families.firstOrNull { it.id == r.payerFamilyId }?.name ?: "—"
            val baseLabel = ctx.getString(
                R.string.calc_excel_expense_fmt,
                (idx + 1).toString(),
                r.expense.title,
                payerName,
                Fmt.amountNumber(ctx, r.amount, g.wholeUnits)
            )
            val exclNote = Texts.expenseExclusionsText(ctx, trip, r.expense)
            val label = if (exclNote.isNotBlank()) {
                ctx.getString(R.string.calc_excel_excluded_fmt, baseLabel, exclNote)
            } else {
                baseLabel
            }
            sb.append(cellStr("A$rn", STYLE_TEXT, label))
            for ((ci, f) in trip.families.withIndex()) {
                val col = columnName(ci + 2)
                if (r.shares.containsKey(f.id)) {
                    sb.append(cellNum("$col$rn", STYLE_AMOUNT, r.shares[f.id] ?: 0.0))
                } else {
                    sb.append(cellStr("$col$rn", STYLE_DASH, "—"))
                }
            }
            sb.append("</row>")
        }

        // Summary rows
        val rPaid = ++rowNum
        sb.append("<row r=\"$rPaid\">").append(cellStr("A$rPaid", STYLE_SUMMARY_LABEL, ctx.getString(R.string.calc_row_total_paid)))
        for ((ci, s) in g.summaries.withIndex()) {
            sb.append(cellNum("${columnName(ci + 2)}$rPaid", STYLE_SUMMARY_AMOUNT, s.paid))
        }
        sb.append("</row>")

        // Initial fund adjustment row (only when the trip has a treasurer): +deposit for contributors,
        // -pool for the treasurer — so every column adds up to the net balance.
        if (g.treasurerFamilyId != null) {
            val rFund = ++rowNum
            sb.append("<row r=\"$rFund\">").append(cellStr("A$rFund", STYLE_SUMMARY_LABEL, ctx.getString(R.string.calc_row_initial_fund)))
            for ((ci, s) in g.summaries.withIndex()) {
                sb.append(cellNum("${columnName(ci + 2)}$rFund", STYLE_SUMMARY_AMOUNT, s.fundAdjustment))
            }
            sb.append("</row>")
        }

        val rFair = ++rowNum
        sb.append("<row r=\"$rFair\">").append(cellStr("A$rFair", STYLE_SUMMARY_LABEL, ctx.getString(R.string.calc_row_fair_share)))
        for ((ci, s) in g.summaries.withIndex()) {
            sb.append(cellNum("${columnName(ci + 2)}$rFair", STYLE_SUMMARY_AMOUNT, s.fairShare))
        }
        sb.append("</row>")

        val rBal = ++rowNum
        sb.append("<row r=\"$rBal\">").append(cellStr("A$rBal", STYLE_SUMMARY_LABEL, ctx.getString(R.string.calc_row_net_balance)))
        for ((ci, s) in g.summaries.withIndex()) {
            val bal = g.balances[s.family.id] ?: 0L
            sb.append(cellNum("${columnName(ci + 2)}$rBal", STYLE_NET, bal.toDouble()))
        }
        sb.append("</row>")

        // Signed impact block (paid − share per expense)
        val rBlank = ++rowNum
        sb.append("<row r=\"$rBlank\"/>")
        val rImpactTitle = ++rowNum
        sb.append("<row r=\"$rImpactTitle\">")
            .append(cellStr("A$rImpactTitle", STYLE_LABEL_BOLD, ctx.getString(R.string.calc_excel_impact_section)))
            .append("</row>")
        val rImpactHead = ++rowNum
        sb.append("<row r=\"$rImpactHead\" ht=\"22\" customHeight=\"1\">")
            .append(cellStr("A$rImpactHead", STYLE_HEADER, ctx.getString(R.string.calc_col_impact_expense)))
        for ((ci, f) in trip.families.withIndex()) {
            sb.append(cellStr("${columnName(ci + 2)}$rImpactHead", STYLE_HEADER, f.name))
        }
        sb.append("</row>")
        for ((idx, r) in g.rows.withIndex()) {
            val rn = ++rowNum
            sb.append("<row r=\"$rn\">")
            val exclNote = Texts.expenseExclusionsText(ctx, trip, r.expense)
            val impactLabel = "${idx + 1}. ${r.expense.title}"
            sb.append(
                cellStr(
                    "A$rn",
                    STYLE_TEXT,
                    if (exclNote.isNotBlank()) ctx.getString(R.string.calc_excel_excluded_fmt, impactLabel, exclNote) else impactLabel
                )
            )
            for ((ci, f) in trip.families.withIndex()) {
                val col = columnName(ci + 2)
                val participating = r.shares.containsKey(f.id)
                val share = r.shares[f.id] ?: 0.0
                val paid = r.payerFamilyId == f.id
                if (!participating && !paid) {
                    sb.append(cellStr("$col$rn", STYLE_DASH, "—"))
                } else {
                    sb.append(cellNum("$col$rn", STYLE_AMOUNT, (if (paid) r.amount else 0.0) - share))
                }
            }
            sb.append("</row>")
        }

        sb.append("</sheetData></worksheet>")
        return sb.toString()
    }

    // ------------------------------------------------------------------ helpers

    private fun cellStr(ref: String, style: Int, text: String): String =
        "<c r=\"$ref\" s=\"$style\" t=\"inlineStr\"><is><t xml:space=\"preserve\">${esc(text)}</t></is></c>"

    private fun cellNum(ref: String, style: Int, value: Double): String =
        "<c r=\"$ref\" s=\"$style\"><v>${plainNumber(value)}</v></c>"

    private fun plainNumber(value: Double): String {
        if (!value.isFinite()) return "0"
        val rounded = (value * 100.0).roundToLong() / 100.0
        return if (rounded == floor(rounded) && abs(rounded) < 1e15) {
            rounded.toLong().toString()
        } else {
            String.format(Locale.US, "%.2f", rounded)
        }
    }

    private fun columnName(index: Int): String {
        var n = index
        val sb = StringBuilder()
        while (n > 0) {
            val rem = (n - 1) % 26
            sb.insert(0, ('A'.code + rem).toChar())
            n = (n - 1) / 26
        }
        return sb.toString()
    }

    private fun uniqueSheetNames(raw: List<String>): List<String> {
        val used = HashSet<String>()
        val out = ArrayList<String>()
        for (item in raw) {
            var base = item.replace(Regex("[\\[\\]:*?/\\\\]"), " ").trim()
            if (base.isEmpty()) base = "Sheet"
            if (base.length > 31) base = base.substring(0, 31).trim()
            if (base.isEmpty()) base = "Sheet"
            if (base.startsWith("'")) base = base.trimStart('\'')
            if (base.endsWith("'")) base = base.trimEnd('\'')
            if (base.isEmpty()) base = "Sheet"
            var name = base
            var n = 2
            while (!used.add(name.lowercase(Locale.US))) {
                val suffix = " ($n)"
                val maxBase = (31 - suffix.length).coerceAtLeast(1)
                val trimmed = if (base.length > maxBase) base.substring(0, maxBase) else base
                name = trimmed + suffix
                n++
            }
            out.add(name)
        }
        return out
    }

    private fun esc(s: String): String {
        val sb = StringBuilder(s.length + 8)
        for (c in s) {
            when (c) {
                '&' -> sb.append("&amp;")
                '<' -> sb.append("&lt;")
                '>' -> sb.append("&gt;")
                '"' -> sb.append("&quot;")
                '\'' -> sb.append("&apos;")
                else -> {
                    if (c.code == 0x9 || c.code == 0xA || c.code == 0xD || c.code >= 0x20) sb.append(c)
                }
            }
        }
        return sb.toString()
    }
}
