package app.project.monetra

import android.content.Context
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.RectF
import android.util.AttributeSet
import android.view.View
import androidx.core.content.ContextCompat

data class PieSlice(
    val categoryName: String,
    val amount: Long,
    val colorRes: Int
)

class DonutChartView @JvmOverloads constructor(
    context: Context, attrs: AttributeSet? = null, defStyleAttr: Int = 0
) : View(context, attrs, defStyleAttr) {

    private var slices: List<PieSlice> = emptyList()
    private val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeWidth = 32f
        strokeCap = Paint.Cap.BUTT
    }
    private val rectF = RectF()

    fun setData(newSlices: List<PieSlice>) {
        slices = newSlices
        invalidate()
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        val width = width.toFloat()
        val height = height.toFloat()
        val size = width.coerceAtMost(height) - 40f
        val left = (width - size) / 2f
        val top = (height - size) / 2f
        rectF.set(left + 20f, top + 20f, left + size - 20f, top + size - 20f)

        val total = slices.sumOf { it.amount }.toFloat()
        if (total <= 0f) {
            paint.color = ContextCompat.getColor(context, R.color.monetra_gray_border)
            canvas.drawArc(rectF, 0f, 360f, false, paint)
            return
        }

        var startAngle = -90f
        for (slice in slices) {
            val sweepAngle = (slice.amount.toFloat() / total) * 360f
            paint.color = ContextCompat.getColor(context, slice.colorRes)
            canvas.drawArc(rectF, startAngle, sweepAngle, false, paint)
            startAngle += sweepAngle
        }
    }
}
