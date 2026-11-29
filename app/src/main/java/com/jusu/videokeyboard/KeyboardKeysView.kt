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
        textSize = 22f
    }
    private val bounds = mutableListOf<Pair<RectF, String>>()

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        bounds.clear()
        val rowHeight = height / 4f
        val gap = 5f * resources.displayMetrics.density
        rows.forEachIndexed { rowIndex, row ->
            val unit = width / row.size.toFloat()
            row.forEachIndexed { col, label ->
                val extra = if (label == " ") 1.7f else 1f
                val left = col * unit + gap / 2
                val right = left + unit * extra - gap
                val top = rowIndex * rowHeight + gap / 2
                val rect = RectF(left, top, right.coerceAtMost(width - gap / 2), top + rowHeight - gap)
                canvas.drawRoundRect(rect, 12f, 12f, keyPaint)
                val shown = if (shifted && label.length == 1) label.uppercase() else label
                val baseline = rect.centerY() - (textPaint.ascent() + textPaint.descent()) / 2
                canvas.drawText(shown, rect.centerX(), baseline, textPaint)
                bounds += rect to label
            }
        }
    }

    override fun onTouchEvent(event: MotionEvent): Boolean {
        if (event.action == MotionEvent.ACTION_UP) {
            bounds.firstOrNull { it.first.contains(event.x, event.y) }?.second?.let(onKey)
            invalidate()
        }
        return true
    }
}
