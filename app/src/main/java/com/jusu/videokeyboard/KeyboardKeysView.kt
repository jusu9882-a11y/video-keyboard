package com.jusu.videokeyboard

import android.animation.ValueAnimator
import android.content.Context
import android.graphics.Canvas
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import android.graphics.Shader
import android.view.MotionEvent
import android.view.View
import android.view.animation.DecelerateInterpolator
import kotlin.math.min

/**
 * Canvas-rendered 3D keycaps. The video remains on the sibling TextureView beneath this view.
 * The extrusion is drawn as real geometry (side faces + raised top), not a decorative overlay.
 */
class KeyboardKeysView(context: Context, private val onKey: (String) -> Unit) : View(context) {
    var shifted = false
        set(value) {
            field = value
            invalidate()
        }

    private val density = resources.displayMetrics.density
    private val prefs = context.getSharedPreferences(MainActivity.PREFS, Context.MODE_PRIVATE)
    private val style = prefs.getString(MainActivity.KEY_3D_STYLE, STYLE_MECHANICAL) ?: STYLE_MECHANICAL
    private val depth = (prefs.getInt(MainActivity.KEY_3D_DEPTH, 9).coerceIn(3, 18) * density)
    private val rows = listOf(
        listOf("q","w","e","r","t","y","u","i","o","p"),
        listOf("a","s","d","f","g","h","j","k","l"),
        listOf("⇧","z","x","c","v","b","n","m","⌫"),
        listOf("🌐",","," ",".","↵")
    )

    private data class KeyBounds(val hit: RectF, val label: String)
    private val bounds = mutableListOf<KeyBounds>()
    private var pressedLabel: String? = null
    private var pressProgress = 0f
    private var pressAnimator: ValueAnimator? = null

    private val sidePaint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val topPaint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val edgePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeWidth = 1f * density
    }
    private val textPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = 0xFFFFFFFF.toInt()
        textAlign = Paint.Align.CENTER
        textSize = 21f * density
        setShadowLayer(2f * density, 0f, 1f * density, 0x99000000.toInt())
    }
    private val sidePath = Path()

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        bounds.clear()
        val rowHeight = height / rows.size.toFloat()
        val gap = 4f * density
        val horizontalInset = 2f * density

        rows.forEachIndexed { rowIndex, row ->
            val weights = row.map { if (it == " ") 1.8f else 1f }
            val total = weights.sum()
            var x = 0f
            row.forEachIndexed { col, label ->
                val cellWidth = width * weights[col] / total
                val hit = RectF(
                    x + horizontalInset,
                    rowIndex * rowHeight + gap,
                    x + cellWidth - gap,
                    (rowIndex + 1) * rowHeight - gap
                )
                x += cellWidth
                bounds += KeyBounds(hit, label)

                val isPressed = pressedLabel == label
                val depression = if (isPressed) depth * 0.72f * pressProgress else 0f
                val top = RectF(hit).apply {
                    top += depth
                    bottom -= depth * 0.20f
                    offset(0f, -depth + depression)
                }
                val radius = when (style) {
                    STYLE_SOFT -> 15f * density
                    STYLE_GLASS -> 12f * density
                    else -> 9f * density
                }

                // Extruded body: bottom and right faces create visible keycap thickness.
                val body = RectF(top).apply { offset(0f, depth) }
                sidePaint.shader = null
                sidePaint.color = sideColor()
                canvas.drawRoundRect(body, radius, radius, sidePaint)
                sidePath.reset()
                sidePath.moveTo(top.left + radius * 0.65f, top.bottom)
                sidePath.lineTo(top.right - radius * 0.55f, top.bottom)
                sidePath.lineTo(body.right - radius * 0.55f, body.bottom)
                sidePath.lineTo(body.left + radius * 0.65f, body.bottom)
                sidePath.close()
                canvas.drawPath(sidePath, sidePaint)
                sidePath.reset()
                sidePath.moveTo(top.right, top.top + radius)
                sidePath.lineTo(top.right, top.bottom - radius)
                sidePath.lineTo(body.right, body.bottom - radius)
                sidePath.lineTo(body.right, body.top + radius)
                sidePath.close()
                canvas.drawPath(sidePath, sidePaint)

                // Top face gets a style-specific material gradient and a fine highlight edge.
                val colors = topColors()
                topPaint.shader = LinearGradient(
                    top.left, top.top, top.left, top.bottom,
                    colors.first, colors.second, Shader.TileMode.CLAMP
                )
                topPaint.setShadowLayer(3f * density, 0f, 2f * density, 0x88000000.toInt())
                canvas.drawRoundRect(top, radius, radius, topPaint)
                topPaint.clearShadowLayer()
                topPaint.shader = null

                edgePaint.color = edgeColor()
                canvas.drawRoundRect(top, radius, radius, edgePaint)

                if (style == STYLE_GLASS) {
                    val gloss = RectF(top.left + 3f * density, top.top + 2f * density,
                        top.right - 3f * density, top.top + top.height() * 0.30f)
                    val glossPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = 0x28FFFFFF }
                    canvas.drawRoundRect(gloss, radius * 0.65f, radius * 0.65f, glossPaint)
                }

                val shown = if (shifted && label.length == 1) label.uppercase() else label
                val baseline = top.centerY() - (textPaint.ascent() + textPaint.descent()) / 2
                canvas.drawText(shown, top.centerX(), baseline, textPaint)
            }
        }
    }

    private fun topColors(): Pair<Int, Int> = when (style) {
        STYLE_GLASS -> 0xBBDDF7FF.toInt() to 0x775A8FB8
        STYLE_NEON -> 0xFF253B57.toInt() to 0xFF101A30.toInt()
        STYLE_SOFT -> 0xFFF2F5FA.toInt() to 0xFFD0D8E5.toInt()
        else -> 0xFF46566C.toInt() to 0xFF202B3B.toInt()
    }

    private fun sideColor(): Int = when (style) {
        STYLE_GLASS -> 0xAA41627E.toInt()
        STYLE_NEON -> 0xFF087DAB.toInt()
        STYLE_SOFT -> 0xFF9AA8BB.toInt()
        else -> 0xFF111B2A.toInt()
    }

    private fun edgeColor(): Int = when (style) {
        STYLE_GLASS -> 0x99FFFFFF.toInt()
        STYLE_NEON -> 0xFF35D9FF.toInt()
        STYLE_SOFT -> 0x99FFFFFF.toInt()
        else -> 0x667D91AA
    }

    private fun animatePress(target: Float, duration: Long) {
        pressAnimator?.cancel()
        pressAnimator = ValueAnimator.ofFloat(pressProgress, target).apply {
            this.duration = duration
            interpolator = DecelerateInterpolator()
            addUpdateListener {
                pressProgress = it.animatedValue as Float
                invalidate()
            }
            start()
        }
    }

    override fun onTouchEvent(event: MotionEvent): Boolean {
        when (event.actionMasked) {
            MotionEvent.ACTION_DOWN -> {
                val key = bounds.firstOrNull { it.hit.contains(event.x, event.y) }
                pressedLabel = key?.label
                if (pressedLabel != null) animatePress(1f, 65L)
                invalidate()
                return true
            }
            MotionEvent.ACTION_UP -> {
                val key = bounds.firstOrNull { it.hit.contains(event.x, event.y) }
                val activated = key?.label?.takeIf { it == pressedLabel }
                pressedLabel = null
                animatePress(0f, 100L)
                activated?.let(onKey)
                performClick()
                return true
            }
            MotionEvent.ACTION_CANCEL -> {
                pressedLabel = null
                animatePress(0f, 90L)
                return true
            }
            MotionEvent.ACTION_MOVE -> return true
        }
        return true
    }

    override fun performClick(): Boolean {
        super.performClick()
        return true
    }

    override fun onDetachedFromWindow() {
        pressAnimator?.cancel()
        pressAnimator = null
        super.onDetachedFromWindow()
    }

    companion object {
        const val STYLE_MECHANICAL = "mechanical"
        const val STYLE_GLASS = "glass"
        const val STYLE_NEON = "neon"
        const val STYLE_SOFT = "soft"
    }
}
