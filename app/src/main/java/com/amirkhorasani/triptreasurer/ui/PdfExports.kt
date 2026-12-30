package com.amirkhorasani.triptreasurer.ui

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Rect
import android.graphics.RectF
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import android.text.Layout
import android.text.StaticLayout
import android.text.TextDirectionHeuristics
import android.text.TextPaint
import android.view.View
import android.view.ViewGroup
import androidx.core.content.ContextCompat
import androidx.core.content.res.ResourcesCompat
import com.amirkhorasani.triptreasurer.R
import com.amirkhorasani.triptreasurer.data.CalcGroup
import com.amirkhorasani.triptreasurer.data.SettlementMode
import com.amirkhorasani.triptreasurer.data.Trip
import com.amirkhorasani.triptreasurer.util.Fmt
import com.amirkhorasani.triptreasurer.util.Texts
import java.io.ByteArrayOutputStream
import kotlin.math.ceil
import kotlin.math.min

/**
 * Offline PDF exports built on Android's built-in [PdfDocument] — no third-party library.
 *
 * Settlement report: A4 portrait, paginated by visual block (header, hero cards, family cards,
 * transfer cards) so cards are not cut in half, followed underneath the last card by the FULL
 * plain-text report (the exact same text as the "Text report" share option) laid out with
 * [StaticLayout] and paginated line by line across as many A4 pages as needed.
 * Calculation table: one custom page fitted to the full unconstrained table width and height,
 * so every family column stays side by side.
 */
object PdfExports {

    private const val A4_WIDTH_PT = 595
    private const val A4_HEIGHT_PT = 842
    private const val A4_MARGIN_PT = 22f
    private const val MAX_PAGE_DIMENSION_PT = 14400f

    fun settlementReportPdf(ctx: Context, trip: Trip, mode: SettlementMode): ByteArray {
        val eb = buildSettlementExportLayout(ctx, trip, mode)
        val bitmap = renderSettlementBindingBitmap(ctx, eb)
        try {
            val rootH = eb.root.height.coerceAtLeast(1)
            val scaleY = bitmap.height.toFloat() / rootH
            val blocks = collectSettlementBlocks(eb.root)
                .mapNotNull { v ->
                    val top = offsetTopInRoot(eb.root, v)
                    val height = v.height
                    if (height <= 0) return@mapNotNull null
                    val bTop = (top * scaleY).toInt().coerceIn(0, bitmap.height)
                    val bBottom = ((top + height) * scaleY).toInt().coerceIn(bTop, bitmap.height)
                    if (bBottom <= bTop) null else BitmapBlock(bTop, bBottom)
                }
                .sortedBy { it.top }
            return buildReportPdf(ctx, trip, mode, bitmap, blocks)
        } finally {
            bitmap.recycle()
        }
    }

    fun calculationTablePdf(ctx: Context, trip: Trip, groups: List<CalcGroup>): ByteArray {
        val bitmap = renderCalculationTableBitmap(ctx, trip, groups)
        val pdf = PdfDocument()
        val out = ByteArrayOutputStream()
        try {
            // 4 bitmap pixels per PDF point (~288 dpi at the rendered size) gives a crisp page
            // whose dimensions follow the measured full-width table instead of clipping it.
            var pageW = bitmap.width / 4f
            var pageH = bitmap.height / 4f
            val largest = maxOf(pageW, pageH)
            if (largest > MAX_PAGE_DIMENSION_PT) {
                val shrink = MAX_PAGE_DIMENSION_PT / largest
                pageW *= shrink
                pageH *= shrink
            }
            val outW = ceil(pageW).toInt().coerceAtLeast(1)
            val outH = ceil(pageH).toInt().coerceAtLeast(1)
            val page = pdf.startPage(PdfDocument.PageInfo.Builder(outW, outH, 1).create())
            val canvas = page.canvas
            canvas.drawColor(Color.WHITE)
            val paint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)
            canvas.drawBitmap(bitmap, null, RectF(0f, 0f, outW.toFloat(), outH.toFloat()), paint)
            pdf.finishPage(page)
            pdf.writeTo(out)
        } finally {
            pdf.close()
            bitmap.recycle()
        }
        return out.toByteArray()
    }

    private data class BitmapBlock(val top: Int, val bottom: Int)

    /** Small state holder that starts/finishes A4 pages while keeping the vertical cursor. */
    private class ReportPageWriter(
        private val pdf: PdfDocument,
        private val pageWidth: Int,
        private val pageHeight: Int,
        private val margin: Float
    ) {
        private var page: PdfDocument.Page? = null
        private var pageNo = 0
        var canvas: Canvas? = null
            private set
        var cursorY: Float = margin
            private set

        fun startPage() {
            finishCurrent()
            pageNo += 1
            val info = PdfDocument.PageInfo.Builder(pageWidth, pageHeight, pageNo).create()
            val p = pdf.startPage(info)
            p.canvas.drawColor(Color.WHITE)
            page = p
            canvas = p.canvas
            cursorY = margin
        }

        fun advance(dy: Float) {
            cursorY += dy
        }

        fun setCursor(y: Float) {
            cursorY = y
        }

        fun finishCurrent() {
            page?.let { pdf.finishPage(it) }
            page = null
            canvas = null
        }
    }

    private fun buildReportPdf(
        ctx: Context,
        trip: Trip,
        mode: SettlementMode,
        bitmap: Bitmap,
        blocks: List<BitmapBlock>
    ): ByteArray {
        val pdf = PdfDocument()
        val out = ByteArrayOutputStream()
        try {
            val margin = A4_MARGIN_PT
            val contentW = A4_WIDTH_PT - margin * 2f
            val contentH = A4_HEIGHT_PT - margin * 2f
            val pageBottom = A4_HEIGHT_PT - margin
            val pxToPt = contentW / bitmap.width.toFloat()
            val paint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)

            val writer = ReportPageWriter(pdf, A4_WIDTH_PT, A4_HEIGHT_PT, margin)
            writer.startPage()
            var prevBottom = blocks.firstOrNull()?.top ?: 0
            var first = true
            for (block in blocks) {
                val blockH = (block.bottom - block.top) * pxToPt
                var gap = if (first) 0f else {
                    val rawGap = (block.top - prevBottom).coerceAtLeast(0) * pxToPt
                    min(rawGap, 18f)
                }
                first = false

                // Whole block fits on a fresh page: move it rather than splitting it.
                if (blockH <= contentH && writer.cursorY > margin + 0.5f &&
                    writer.cursorY + gap + blockH > pageBottom
                ) {
                    writer.startPage()
                    gap = 0f
                }

                var srcTop = block.top
                while (srcTop < block.bottom) {
                    var c = writer.canvas
                    if (c == null) {
                        writer.startPage()
                        c = writer.canvas!!
                    }
                    if (writer.cursorY > margin + 0.5f && writer.cursorY + gap >= pageBottom) {
                        writer.startPage()
                        gap = 0f
                        c = writer.canvas!!
                    }
                    var availablePt = pageBottom - writer.cursorY - gap
                    if (availablePt < 4f) {
                        writer.startPage()
                        gap = 0f
                        c = writer.canvas!!
                        availablePt = pageBottom - writer.cursorY
                    }
                    val maxSrcH = (availablePt / pxToPt).toInt().coerceAtLeast(1)
                    val srcH = min(block.bottom - srcTop, maxSrcH)
                    if (srcH <= 0) break
                    val dstH = srcH * pxToPt
                    val src = Rect(0, srcTop, bitmap.width, srcTop + srcH)
                    val dst = RectF(margin, writer.cursorY + gap, margin + contentW, writer.cursorY + gap + dstH)
                    c.drawBitmap(bitmap, src, dst, paint)
                    writer.advance(gap + dstH)
                    gap = 0f
                    srcTop += srcH
                    if (srcTop < block.bottom) writer.startPage()
                }
                prevBottom = block.bottom
            }

            // Full text report directly below the last visual card, flowing onto new pages.
            appendFullTextReport(ctx, trip, mode, writer, pageBottom, margin, contentW)

            writer.finishCurrent()
            pdf.writeTo(out)
        } finally {
            pdf.close()
        }
        return out.toByteArray()
    }

    /**
     * Renders the same full text report used by the "Text report" share option underneath the
     * visual settlement cards: a subtle divider + heading, then Estedad/RTL-aware body text
     * (~10.5pt, 1.15 line spacing) paginated line by line so no line is ever cut in half.
     */
    private fun appendFullTextReport(
        ctx: Context,
        trip: Trip,
        mode: SettlementMode,
        writer: ReportPageWriter,
        pageBottom: Float,
        margin: Float,
        contentW: Float
    ) {
        val rtl = isRtlLayout(ctx)
        val persian = Fmt.isPersian(ctx)
        val family = if (persian) ResourcesCompat.getFont(ctx, R.font.estedad) else null
        val bodyTypeface = if (family != null) Typeface.create(family, Typeface.NORMAL) else Typeface.DEFAULT
        val boldTypeface = if (family != null) Typeface.create(family, Typeface.BOLD) else Typeface.DEFAULT_BOLD

        val bodyColor = ContextCompat.getColor(ctx, R.color.text_primary)
        val headingColor = ContextCompat.getColor(ctx, R.color.teal_700)
        val dividerColor = ContextCompat.getColor(ctx, R.color.border_strong)

        val headingText = ctx.getString(R.string.report_pdf_full_text_heading)
        val headingPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            textSize = 13f
            color = headingColor
            typeface = boldTypeface
        }
        val bodyPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            textSize = 10.5f
            color = bodyColor
            typeface = bodyTypeface
        }

        // Keep the divider + heading with at least a few lines: move to a fresh page when the
        // current page has almost no room left below the last visual card.
        val minBlockNeeded = headingPaint.fontSpacing + bodyPaint.fontSpacing * 3f + 26f
        if (writer.cursorY > margin + 0.5f && writer.cursorY + minBlockNeeded > pageBottom) {
            writer.startPage()
        }
        if (writer.canvas == null) writer.startPage()

        if (writer.cursorY > margin + 0.5f) {
            val dividerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = dividerColor
                strokeWidth = 0.8f
            }
            writer.canvas!!.drawLine(margin, writer.cursorY, margin + contentW, writer.cursorY, dividerPaint)
            writer.advance(12f)
        }

        headingPaint.textAlign = if (rtl) Paint.Align.RIGHT else Paint.Align.LEFT
        val headingX = if (rtl) margin + contentW else margin
        val headingBaseline = writer.cursorY + headingPaint.textSize
        writer.canvas!!.drawText(headingText, headingX, headingBaseline, headingPaint)
        writer.setCursor(headingBaseline + headingPaint.descent() + 10f)

        val report = Texts.buildReport(ctx, trip, mode)
        if (report.isEmpty()) return
        val widthPx = contentW.toInt().coerceAtLeast(1)
        val layout = StaticLayout.Builder.obtain(report, 0, report.length, bodyPaint, widthPx)
            .setAlignment(Layout.Alignment.ALIGN_NORMAL)
            .setTextDirection(if (rtl) TextDirectionHeuristics.RTL else TextDirectionHeuristics.LTR)
            .setLineSpacing(2.5f, 1.15f)
            .setIncludePad(false)
            .setBreakStrategy(Layout.BREAK_STRATEGY_HIGH_QUALITY)
            .setHyphenationFrequency(Layout.HYPHENATION_FREQUENCY_NONE)
            .build()

        val lineCount = layout.lineCount
        var line = 0
        while (line < lineCount) {
            if (writer.cursorY >= pageBottom - 1f) writer.startPage()
            val yTop = layout.getLineTop(line)
            val firstLineH = (layout.getLineBottom(line) - yTop).toFloat()
            if (writer.cursorY + firstLineH > pageBottom + 0.01f && writer.cursorY > margin + 0.5f) {
                writer.startPage()
            }
            val avail = pageBottom - writer.cursorY
            var endLine = line + 1
            while (endLine < lineCount) {
                val h = (layout.getLineBottom(endLine) - yTop).toFloat()
                if (h > avail + 0.01f) break
                endLine++
            }
            val used = (layout.getLineBottom(endLine - 1) - yTop).toFloat()
            if (writer.canvas == null) writer.startPage()
            val pageCanvas = writer.canvas!!
            val save = pageCanvas.save()
            pageCanvas.clipRect(margin, writer.cursorY, margin + contentW, writer.cursorY + used + 0.5f)
            pageCanvas.translate(margin, writer.cursorY - yTop)
            layout.draw(pageCanvas)
            pageCanvas.restoreToCount(save)
            writer.advance(used)
            line = endLine
            if (line < lineCount) writer.startPage()
        }
    }

    private fun collectSettlementBlocks(root: ViewGroup): List<View> {
        val out = ArrayList<View>()

        fun addCards(container: ViewGroup) {
            for (i in 0 until container.childCount) {
                val child = container.getChildAt(i)
                if (child.visibility == View.VISIBLE && child.height > 0) out.add(child)
            }
        }

        fun addSectionChildren(section: ViewGroup) {
            for (i in 0 until section.childCount) {
                val child = section.getChildAt(i)
                if (child.visibility != View.VISIBLE) continue
                when (child.id) {
                    R.id.containerExportFamilies,
                    R.id.containerExportTransfers -> if (child is ViewGroup) addCards(child)
                    else -> if (child.height > 0) out.add(child)
                }
            }
        }

        for (i in 0 until root.childCount) {
            val child = root.getChildAt(i)
            if (child.visibility != View.VISIBLE) continue
            if (child.id == R.id.containerExportSections && child is ViewGroup) {
                for (j in 0 until child.childCount) {
                    val section = child.getChildAt(j)
                    if (section.visibility != View.VISIBLE) continue
                    if (section is ViewGroup) addSectionChildren(section)
                    else if (section.height > 0) out.add(section)
                }
            } else if (child.height > 0) {
                out.add(child)
            }
        }
        return out
    }

    private fun offsetTopInRoot(root: View, view: View): Int {
        var y = 0
        var cur: View? = view
        while (cur != null && cur !== root) {
            y += cur.top
            val parent = cur.parent
            cur = if (parent is View) parent else null
        }
        return y
    }
}
