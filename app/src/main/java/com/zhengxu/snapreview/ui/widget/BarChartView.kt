package com.zhengxu.snapreview.ui.widget

import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import android.util.AttributeSet
import android.view.View

/**
 * Tiny horizontal bar chart drawn with Canvas (EE5415 L08 Graphics) - no charting library.
 */
class BarChartView @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null,
    defStyleAttr: Int = 0
) : View(context, attrs, defStyleAttr) {

    private data class Row(val label: String, val value: Int, val color: Int)

    private val rows = mutableListOf<Row>()

    private val labelPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        textSize = dp(12f)
        color = Color.parseColor("#22333B")
    }
    private val valuePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        textSize = dp(11f)
        color = Color.parseColor("#5A6B70")
        textAlign = Paint.Align.RIGHT
    }
    private val barPaint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val trackPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.parseColor("#EDF1F2")
    }
    private val emptyPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        textSize = dp(12f)
        color = Color.parseColor("#9AA8AD")
    }

    fun setData(data: List<Triple<String, Int, Int>>) {
        rows.clear()
        rows.addAll(data.map { Row(it.first, it.second, it.third) })
        requestLayout()
        invalidate()
    }

    override fun onMeasure(widthMeasureSpec: Int, heightMeasureSpec: Int) {
        val width = MeasureSpec.getSize(widthMeasureSpec)
        val rowHeight = dp(30f).toInt()
        val height = (rows.size.coerceAtLeast(1) * rowHeight + dp(8f)).toInt()
        setMeasuredDimension(width, resolveSize(height, heightMeasureSpec))
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        if (rows.isEmpty()) {
            canvas.drawText("暂无数据", dp(4f), dp(18f), emptyPaint)
            return
        }
        val rowHeight = dp(30f)
        val labelWidth = dp(86f)
        val valueWidth = dp(36f)
        val barLeft = labelWidth
        val barRight = width - valueWidth - dp(6f)
        val trackHeight = dp(10f)
        val max = rows.maxOf { it.value }.coerceAtLeast(1)

        rows.forEachIndexed { index, row ->
            val centerY = index * rowHeight + rowHeight / 2 + dp(2f)
            canvas.drawText(row.label, dp(2f), centerY + dp(4f), labelPaint)
            val track = RectF(
                barLeft,
                centerY - trackHeight / 2,
                barRight,
                centerY + trackHeight / 2
            )
            canvas.drawRoundRect(track, trackHeight / 2, trackHeight / 2, trackPaint)

            val fraction = row.value.toFloat() / max
            val filled = RectF(
                barLeft,
                centerY - trackHeight / 2,
                barLeft + (barRight - barLeft) * fraction,
                centerY + trackHeight / 2
            )
            if (filled.width() > 0) {
                barPaint.color = row.color
                canvas.drawRoundRect(
                    filled,
                    trackHeight / 2,
                    trackHeight / 2,
                    barPaint
                )
            }
            canvas.drawText(
                row.value.toString(),
                width - dp(2f),
                centerY + dp(4f),
                valuePaint
            )
        }
    }

    private fun dp(value: Float): Float = value * resources.displayMetrics.density
}
