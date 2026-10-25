package uk.dystopiaowo.artisanmobile.ui

import android.content.Context
import android.content.res.Configuration
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Path
import android.util.AttributeSet
import android.view.View
import uk.dystopiaowo.artisanmobile.domain.RoastReading

class RoastChartView @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null,
) : View(context, attrs) {
    enum class Curve(val label: String) {
        BT("豆溫 BT"),
        ET("環境 ET"),
        ROR("升溫率 RoR"),
        DUTY("功率"),
    }

    var visibleCurves: Set<Curve> = setOf(Curve.BT, Curve.ET, Curve.ROR)
        set(value) {
            field = value
            invalidate()
        }

    var readings: List<RoastReading> = emptyList()
        set(value) {
            field = value
            invalidate()
        }

    private val gridPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { strokeWidth = 1f }
    private val textPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { textSize = 28f }
    private val linePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeWidth = 5f
        strokeCap = Paint.Cap.ROUND
        strokeJoin = Paint.Join.ROUND
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        val dark = (resources.configuration.uiMode and Configuration.UI_MODE_NIGHT_MASK) == Configuration.UI_MODE_NIGHT_YES
        val background = if (dark) Color.rgb(20, 28, 36) else Color.rgb(250, 252, 253)
        val grid = if (dark) Color.rgb(62, 76, 89) else Color.rgb(220, 227, 232)
        val text = if (dark) Color.rgb(210, 220, 230) else Color.rgb(90, 103, 115)
        canvas.drawColor(background)
        gridPaint.color = grid
        textPaint.color = text

        val left = 58f
        val right = width - 18f
        val top = 18f
        val bottom = height - 42f
        val chartWidth = right - left
        val chartHeight = bottom - top

        for (step in 0..4) {
            val y = top + chartHeight * step / 4f
            canvas.drawLine(left, y, right, y, gridPaint)
            canvas.drawText((240 - step * 30).toString(), 8f, y + 9f, textPaint)
        }
        for (step in 0..4) {
            val x = left + chartWidth * step / 4f
            canvas.drawLine(x, top, x, bottom, gridPaint)
            canvas.drawText("${step * 3}:00", x - 18f, height - 12f, textPaint)
        }

        val firstCrackX = left + chartWidth * .73f
        val phasePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = if (dark) 0x26F2B35F else 0x26D99232 }
        canvas.drawRect(firstCrackX, top, right, bottom, phasePaint)
        linePaint.color = if (dark) 0xFFFFC46B.toInt() else 0xFFB26A15.toInt()
        linePaint.strokeWidth = 2f
        canvas.drawLine(firstCrackX, top, firstCrackX, bottom, linePaint)
        canvas.drawText("一爆", firstCrackX + 8f, top + 24f, textPaint)

        if (readings.isNotEmpty()) {
            drawCurve(canvas, Curve.ET, { reading -> 1f - reading.etCelsius / 250f }, left, top, chartWidth, chartHeight, if (dark) 0xFFFF91A8.toInt() else 0xFFC24F67.toInt())
            drawCurve(canvas, Curve.BT, { reading -> 1f - reading.btCelsius / 250f }, left, top, chartWidth, chartHeight, if (dark) 0xFF7EC5FF.toInt() else 0xFF1676BD.toInt())
            drawCurve(canvas, Curve.ROR, { reading -> 1f - reading.btRor / 30f }, left, top, chartWidth, chartHeight, if (dark) 0xFFFFC071.toInt() else 0xFFD47C22.toInt())
            drawCurve(canvas, Curve.DUTY, { reading -> 1f - (reading.dutyPercent ?: 0f) / 100f }, left, top, chartWidth, chartHeight, if (dark) 0xFFB6C2CE.toInt() else 0xFF667085.toInt())
        }
    }

    private fun drawCurve(
        canvas: Canvas,
        curve: Curve,
        valueAt: (RoastReading) -> Float,
        left: Float,
        top: Float,
        width: Float,
        height: Float,
        color: Int,
    ) {
        if (curve !in visibleCurves) return
        linePaint.color = color
        linePaint.strokeWidth = if (curve == Curve.DUTY) 3f else 5f
        val path = Path()
        readings.forEachIndexed { index, reading ->
            val x = left + width * index / (readings.size - 1).coerceAtLeast(1)
            val y = top + height * valueAt(reading).coerceIn(0f, 1f)
            if (index == 0) path.moveTo(x, y) else path.lineTo(x, y)
        }
        canvas.drawPath(path, linePaint)
    }
}
