package app.project.monetra

import android.content.Context
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.RectF
import android.util.AttributeSet
import android.view.View
import androidx.core.content.ContextCompat
import androidx.core.content.res.ResourcesCompat

data class DailyBarData(
    val dayLabel: String,
    val income: Long,
    val expense: Long
)

class DashboardBarChartView @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null,
    defStyleAttr: Int = 0
) : View(context, attrs, defStyleAttr) {

    private var dataList: List<DailyBarData> = listOf(
        DailyBarData("Sen", 0, 0),
        DailyBarData("Sel", 0, 0),
        DailyBarData("Rab", 0, 0),
        DailyBarData("Kam", 0, 0),
        DailyBarData("Jum", 0, 0),
        DailyBarData("Sab", 0, 0),
        DailyBarData("Min", 0, 0)
    )

    private val greenPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.FILL
        color = ContextCompat.getColor(context, R.color.monetra_green)
    }

    private val redPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.FILL
        color = ContextCompat.getColor(context, R.color.monetra_red)
    }

    private val borderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeWidth = 2f
        color = ContextCompat.getColor(context, R.color.monetra_black)
    }

    private val linePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeWidth = 2f
        color = ContextCompat.getColor(context, R.color.monetra_black)
    }

    private val textPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        textSize = 26f
        color = ContextCompat.getColor(context, R.color.monetra_black)
        textAlign = Paint.Align.CENTER
        typeface = ResourcesCompat.getFont(
            context,
            R.font.plus_jakarta_sans_regular
        )
    }

    private val rectF = RectF()

    fun setData(data: List<DailyBarData>) {
        if (data.size == 7) {
            dataList = data
            invalidate()
        }
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)

        val w = width.toFloat()
        val h = height.toFloat()
        val bottomY = h - 35f

        // Baseline
        canvas.drawLine(20f, bottomY, w - 20f, bottomY, linePaint)

        val maxVal = dataList
            .maxOf { maxOf(it.income, it.expense) }
            .coerceAtLeast(1L)
            .toFloat()

        val chartHeight = bottomY - 55f
        val groupWidth = (w - 40f) / 7f

        for (i in dataList.indices) {
            val item = dataList[i]
            val groupLeft = 20f + (i * groupWidth)
            val barWidth = groupWidth * 0.3f
            val spacing = groupWidth * 0.08f

            val incHeight = (item.income.toFloat() / maxVal) * chartHeight
            val expHeight = (item.expense.toFloat() / maxVal) * chartHeight

            // Income bar (Green)
            val incLeft = groupLeft + spacing
            val incTop = bottomY - incHeight

            rectF.set(
                incLeft,
                incTop,
                incLeft + barWidth,
                bottomY
            )

            canvas.drawRect(rectF, greenPaint)
            canvas.drawRect(rectF, borderPaint)

            // Expense bar (Red)
            val expLeft = incLeft + barWidth + 2f
            val expTop = bottomY - expHeight

            rectF.set(
                expLeft,
                expTop,
                expLeft + barWidth,
                bottomY
            )

            canvas.drawRect(rectF, redPaint)
            canvas.drawRect(rectF, borderPaint)

            // Label
            canvas.drawText(
                item.dayLabel,
                groupLeft + (groupWidth / 2f),
                h - 8f,
                textPaint
            )
        }
    }
}
