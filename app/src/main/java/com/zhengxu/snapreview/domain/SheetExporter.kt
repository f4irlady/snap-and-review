package com.zhengxu.snapreview.domain

import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import android.text.Layout
import android.text.StaticLayout
import android.text.TextPaint
import com.zhengxu.snapreview.data.db.Entry
import com.zhengxu.snapreview.data.model.ErrorType
import com.zhengxu.snapreview.data.storage.ImageStore
import java.io.File
import java.io.FileOutputStream
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/** Turns selected entries into a printable A4 sheet (the "handwritten cheat sheet" link). */
interface SheetExporter {
    suspend fun export(entries: List<Entry>): File?
}

class PdfSheetExporter(
    private val context: Context,
    private val imageStore: ImageStore
) : SheetExporter {

    override suspend fun export(entries: List<Entry>): File? = withContext(Dispatchers.IO) {
        if (entries.isEmpty()) return@withContext null
        runCatching { render(entries) }.getOrElse { error ->
            android.util.Log.w(TAG, "pdf export failed", error)
            null
        }
    }

    private fun render(entries: List<Entry>): File {
        val document = PdfDocument()
        val dateStamp = SimpleDateFormat("yyyyMMdd_HHmm", Locale.getDefault()).format(Date())
        val outputDir = File(context.cacheDir, "exports").apply { mkdirs() }
        val output = File(outputDir, "SnapReview_$dateStamp.pdf")

        var pageIndex = 1
        var page = document.startPage(pageInfo(pageIndex))
        var canvas = page.canvas
        var y = drawHeader(canvas, entries.size)

        for ((index, entry) in entries.withIndex()) {
            val layout = buildLayout(entry)
            val blockHeight = layout.height + PAD * 2 + TITLE_HEIGHT + 6
            if (y + blockHeight > PAGE_HEIGHT - MARGIN) {
                document.finishPage(page)
                pageIndex++
                page = document.startPage(pageInfo(pageIndex))
                canvas = page.canvas
                y = drawHeader(canvas, entries.size)
            }
            y = drawEntry(canvas, entry, index + 1, y, layout)
        }

        document.finishPage(page)
        FileOutputStream(output).use { document.writeTo(it) }
        document.close()
        return output
    }

    private fun pageInfo(number: Int) =
        PdfDocument.PageInfo.Builder(PAGE_WIDTH, PAGE_HEIGHT, number).create()

    private fun drawHeader(canvas: Canvas, count: Int): Float {
        val title = TextPaint().apply {
            isAntiAlias = true
            typeface = Typeface.create("sans-serif-medium", Typeface.NORMAL)
            textSize = 16f
            color = Color.parseColor("#1F3E42")
        }
        val sub = TextPaint().apply {
            isAntiAlias = true
            textSize = 9f
            color = Color.parseColor("#5A6B70")
        }
        canvas.drawText("Snap & Review · 错题复习纸", MARGIN, MARGIN + 6f, title)
        canvas.drawText(
            "共 $count 条 · 生成于 ${SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.getDefault()).format(Date())}",
            MARGIN,
            MARGIN + 22f,
            sub
        )
        val line = Paint().apply {
            color = Color.parseColor("#C9D3D6")
            strokeWidth = 0.8f
        }
        canvas.drawLine(MARGIN, MARGIN + 30f, PAGE_WIDTH - MARGIN, MARGIN + 30f, line)
        return MARGIN + 44f
    }

    private fun drawEntry(
        canvas: Canvas,
        entry: Entry,
        index: Int,
        top: Float,
        layout: StaticLayout
    ): Float {
        val type = ErrorType.fromId(entry.errorType)
        val textPaint = TextPaint().apply {
            isAntiAlias = true
            textSize = 10.5f
            color = Color.parseColor("#22333B")
        }
        val metaPaint = TextPaint().apply {
            isAntiAlias = true
            typeface = Typeface.create("sans-serif-medium", Typeface.NORMAL)
            textSize = 9.5f
            color = Color.parseColor("#1F3E42")
        }
        val tagPaint = TextPaint().apply {
            isAntiAlias = true
            textSize = 8.5f
            color = Color.WHITE
        }

        val height = layout.height + PAD * 2 + TITLE_HEIGHT + 6
        val box = RectF(MARGIN, top, PAGE_WIDTH - MARGIN, top + height)
        val boxPaint = Paint().apply {
            style = Paint.Style.STROKE
            strokeWidth = 0.7f
            color = Color.parseColor("#D5DDE0")
        }
        canvas.drawRoundRect(box, 4f, 4f, boxPaint)

        val meta = "#$index  ${entry.course}  ·  ${entry.text.length} 字"
        canvas.drawText(meta, MARGIN + PAD, top + PAD + 10f, metaPaint)

        // error-type tag
        val tagText = type.label
        val tagWidth = tagPaint.measureText(tagText) + 12f
        val tagLeft = PAGE_WIDTH - MARGIN - PAD - tagWidth
        val tagRect = RectF(tagLeft, top + PAD + 1f, tagLeft + tagWidth, top + PAD + 14f)
        canvas.drawRoundRect(tagRect, 6f, 6f, Paint().apply {
            color = androidx.core.content.ContextCompat.getColor(context, type.colorRes)
        })
        canvas.drawText(tagText, tagLeft + 6f, top + PAD + 11f, tagPaint)

        canvas.save()
        canvas.translate(MARGIN + PAD, top + PAD + TITLE_HEIGHT + 2f)
        layout.draw(canvas)
        canvas.restore()

        // footer note line
        val note = buildString {
            entry.dueAt?.let { append("下次复习：${SimpleDateFormat("MM-dd", Locale.getDefault()).format(Date(it))}") }
            if (entry.note.isNotBlank()) {
                if (isNotEmpty()) append("   ")
                append("备注：${entry.note.take(40)}")
            }
        }
        if (note.isNotBlank()) {
            canvas.drawText(note, MARGIN + PAD, top + height - 6f, TextPaint().apply {
                isAntiAlias = true
                textSize = 8f
                color = Color.parseColor("#7A8A90")
            })
        }
        return top + height + 10f
    }

    private fun buildLayout(entry: Entry): StaticLayout {
        val paint = TextPaint().apply {
            isAntiAlias = true
            textSize = 10.5f
            color = Color.parseColor("#22333B")
        }
        val body = entry.text.trim().ifBlank { "（未识别到文字，见原图）" }
        return StaticLayout(
            body,
            paint,
            (PAGE_WIDTH - MARGIN * 2 - PAD * 2).toInt(),
            Layout.Alignment.ALIGN_NORMAL,
            1.15f,
            0f,
            false
        )
    }

    private companion object {
        const val TAG = "PdfSheetExporter"
        const val PAGE_WIDTH = 595
        const val PAGE_HEIGHT = 842
        const val MARGIN = 40f
        const val PAD = 10f
        const val TITLE_HEIGHT = 16f
    }
}
