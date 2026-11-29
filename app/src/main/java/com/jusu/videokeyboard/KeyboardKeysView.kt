package com.jusu.videokeyboard

import android.content.Context
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.RectF
import android.view.MotionEvent
import android.view.View

class KeyboardKeysView(context: Context, private val onKey: (String) -> Unit) : View(context) {
    var shifted = false
    private val rows = listOf(
        listOf("q","w","e","r","t","y","u","i","o","p"),
        listOf("a","s","d","f","g","h","j","k","l"),
        listOf("⇧","z","x","c","v","b","n","m","⌫"),
        listOf("🌐",","," ",".","↵")
    )
    private val keyPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = 0x990B1220.toInt() }
    private val textPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = 0xFFFFFFFF.toInt()
        textAlign = Paint.Align.CENTER
        textSize = 22f * resources.displayMetrics.density
    }
    private val bounds = mutableListOf<Pair<RectF, String>>()

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        bounds.clear()
        val rowHeight = height / rows.size.toFloat()
        val gap = 4f * resources.displayMetrics.density
        rows.forEachIndexed { rowIndex, row ->
            val weights = row.map { if (it == " ") 1.8f else 1f }
            val total = weights.sum()
            var x = 0f
            row.forEachIndexed { col, label ->
                val cellWidth = width * weights[col] / total
                val rect = RectF(x + gap / 2, rowIndex * rowHeight + gap / 2,
                    x + cellWidth - gap / 2, (rowIndex + 1) * rowHeight - gap / 2)
                x += cellWidth
                val radius = 11f * resources.displayMetrics.density
                canvas.drawRoundRect(rect, radius, radius, keyPaint)
                val shown = if (shifted && label.length == 1) label.uppercase() else label
                val baseline = rect.centerY() - (textPaint.ascent() + textPaint.descent()) / 2
                canvas.drawText(shown, rect.centerX(), baseline, textPaint)
                bounds += rect to label
            }
        }
    }

    override fun onTouchEvent(event: MotionEvent): Boolean {
        when (event.action) {
            MotionEvent.ACTION_DOWN -> return true
            MotionEvent.ACTION_UP -> {
                bounds.firstOrNull { it.first.contains(event.x, event.y) }?.second?.let(onKey)
                invalidate()
                performClick()
                return true
            }
        }
        return true
    }

    override fun performClick(): Boolean {
        super.performClick()
        return true
    }
}
