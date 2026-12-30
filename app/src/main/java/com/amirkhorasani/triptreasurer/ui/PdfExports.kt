package com.amirkhorasani.triptreasurer.ui

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Rect
import android.graphics.RectF
import android.graphics.pdf.PdfDocument
import android.view.View
import android.view.ViewGroup
import com.amirkhorasani.triptreasurer.R
import com.amirkhorasani.triptreasurer.data.CalcGroup
import com.amirkhorasani.triptreasurer.data.SettlementMode
import com.amirkhorasani.triptreasurer.data.Trip
import java.io.ByteArrayOutputStream
import kotlin.math.ceil
import kotlin.math.min

/**
 * Offline PDF exports built on Android's built-in [PdfDocument] — no third-party library.
 *
 * Settlement report: A4 portrait, paginated by visual block (header, hero cards, family cards,
 * transfer cards) so cards are not cut in half. Calculation table: one custom page fitted to the
 * full unconstrained table width and height, so every family column stays side by side.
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
            return buildPaginatedPdf(bitmap, blocks)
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

    private fun buildPaginatedPdf(bitmap: Bitmap, blocks: List<BitmapBlock>): ByteArray {
        val pdf = PdfDocument()
        val out = ByteArrayOutputStream()
        try {
            val margin = A4_MARGIN_PT
            val contentW = A4_WIDTH_PT - margin * 2f
            val contentH = A4_HEIGHT_PT - margin * 2f
            val pageBottom = A4_HEIGHT_PT - margin
            val pxToPt = contentW / bitmap.width.toFloat()
            val paint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)

            var pageNo = 0
            var page: PdfDocument.Page? = null
            var canvas: Canvas? = null
            var cursorY = margin

            fun finishCurrentPage() {
                val p = page
                if (p != null) {
                    pdf.finishPage(p)
                    page = null
                    canvas = null
                }
            }

            fun startPage() {
                finishCurrentPage()
                pageNo += 1
                val info = PdfDocument.PageInfo.Builder(A4_WIDTH_PT, A4_HEIGHT_PT, pageNo).create()
                val p = pdf.startPage(info)
                p.canvas.drawColor(Color.WHITE)
                page = p
                canvas = p.canvas
                cursorY = margin
            }

            startPage()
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
                if (blockH <= contentH && cursorY > margin + 0.5f &&
                    cursorY + gap + blockH > pageBottom
                ) {
                    startPage()
                    gap = 0f
                }

                var srcTop = block.top
                while (srcTop < block.bottom) {
                    var c = canvas
                    if (c == null) {
                        startPage()
                        c = canvas!!
                    }
                    if (cursorY > margin + 0.5f && cursorY + gap >= pageBottom) {
                        startPage()
                        gap = 0f
                        c = canvas!!
                    }
                    var availablePt = pageBottom - cursorY - gap
                    if (availablePt < 4f) {
                        startPage()
                        gap = 0f
                        c = canvas!!
                        availablePt = pageBottom - cursorY
                    }
                    val maxSrcH = (availablePt / pxToPt).toInt().coerceAtLeast(1)
                    val srcH = min(block.bottom - srcTop, maxSrcH)
                    if (srcH <= 0) break
                    val dstH = srcH * pxToPt
                    val src = Rect(0, srcTop, bitmap.width, srcTop + srcH)
                    val dst = RectF(margin, cursorY + gap, margin + contentW, cursorY + gap + dstH)
                    c.drawBitmap(bitmap, src, dst, paint)
                    cursorY += gap + dstH
                    gap = 0f
                    srcTop += srcH
                    if (srcTop < block.bottom) startPage()
                }
                prevBottom = block.bottom
            }
            finishCurrentPage()
            pdf.writeTo(out)
        } finally {
            pdf.close()
        }
        return out.toByteArray()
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
