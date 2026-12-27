package com.tool.decluttr.presentation.screens.auth

import android.animation.ValueAnimator
import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RadialGradient
import android.graphics.Shader
import android.util.AttributeSet
import android.view.View
import android.view.animation.DecelerateInterpolator
import androidx.core.graphics.ColorUtils

/**
 * Soft page-tinted glow behind the onboarding content. Cross-fades between
 * slide accents and stays out of the view hierarchy for accessibility.
 */
class OnboardingBackdropView @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null
) : View(context, attrs) {

    private val paint = Paint(Paint.ANTI_ALIAS_FLAG)
    private var fromColor = Color.TRANSPARENT
    private var toColor = Color.TRANSPARENT
    private var progress = 1f
    private var animator: ValueAnimator? = null

    init {
        importantForAccessibility = IMPORTANT_FOR_ACCESSIBILITY_NO
        isFocusable = false
        setWillNotDraw(false)
    }

    fun setAccentColor(color: Int, animate: Boolean) {
        animator?.cancel()
        if (!animate || !isAttachedToWindow || !OnboardingMotion.animationsEnabled()) {
            fromColor = color
            toColor = color
            progress = 1f
            invalidate()
            return
        }

        val current = if (fromColor == Color.TRANSPARENT) {
            color
        } else {
            blend(fromColor, toColor, progress)
        }
        fromColor = current
        toColor = color
        progress = 0f
        animator = ValueAnimator.ofFloat(0f, 1f).apply {
            duration = 480L
            interpolator = DecelerateInterpolator()
            addUpdateListener { anim ->
                progress = anim.animatedValue as Float
                invalidate()
            }
            start()
        }
    }

    override fun onDetachedFromWindow() {
        animator?.cancel()
        animator = null
        super.onDetachedFromWindow()
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        val width = width.toFloat()
        val height = height.toFloat()
        if (width <= 0f || height <= 0f) return

        if (progress < 1f) {
            drawGlow(canvas, width, height, fromColor, 1f - progress)
        }
        drawGlow(canvas, width, height, toColor, progress)
    }

    private fun drawGlow(
        canvas: Canvas,
        width: Float,
        height: Float,
        color: Int,
        weight: Float
    ) {
        if (color == Color.TRANSPARENT || weight <= 0f) return

        val topAlpha = (42f * weight).toInt().coerceIn(0, 255)
        val midAlpha = (15f * weight).toInt().coerceIn(0, 255)
        paint.shader = RadialGradient(
            width * 0.5f,
            -height * 0.06f,
            maxOf(width, height) * 0.82f,
            intArrayOf(
                ColorUtils.setAlphaComponent(color, topAlpha),
                ColorUtils.setAlphaComponent(color, midAlpha),
                Color.TRANSPARENT
            ),
            floatArrayOf(0f, 0.46f, 1f),
            Shader.TileMode.CLAMP
        )
        canvas.drawRect(0f, 0f, width, height, paint)

        val cornerAlpha = (18f * weight).toInt().coerceIn(0, 255)
        paint.shader = RadialGradient(
            width * 0.94f,
            height * 0.86f,
            width * 0.62f,
            intArrayOf(
                ColorUtils.setAlphaComponent(color, cornerAlpha),
                Color.TRANSPARENT
            ),
            floatArrayOf(0f, 1f),
            Shader.TileMode.CLAMP
        )
        canvas.drawRect(0f, 0f, width, height, paint)
        paint.shader = null
    }

    private fun blend(from: Int, to: Int, fraction: Float): Int {
        val t = fraction.coerceIn(0f, 1f)
        val alpha = (Color.alpha(from) + (Color.alpha(to) - Color.alpha(from)) * t).toInt()
        val red = (Color.red(from) + (Color.red(to) - Color.red(from)) * t).toInt()
        val green = (Color.green(from) + (Color.green(to) - Color.green(from)) * t).toInt()
        val blue = (Color.blue(from) + (Color.blue(to) - Color.blue(from)) * t).toInt()
        return Color.argb(alpha, red, green, blue)
    }
}
