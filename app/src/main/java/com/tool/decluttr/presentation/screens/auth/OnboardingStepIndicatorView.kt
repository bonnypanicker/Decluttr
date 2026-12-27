package com.tool.decluttr.presentation.screens.auth

import android.animation.ArgbEvaluator
import android.animation.ValueAnimator
import android.content.Context
import android.graphics.drawable.GradientDrawable
import android.util.AttributeSet
import android.util.TypedValue
import android.view.Gravity
import android.view.View
import android.view.animation.DecelerateInterpolator
import android.widget.FrameLayout
import android.widget.LinearLayout
import androidx.core.graphics.ColorUtils
import com.google.android.material.color.MaterialColors
import com.tool.decluttr.R

/**
 * Six equal touch targets with a quiet bar per step. Each segment is a real
 * clickable node so TalkBack can jump directly to a slide.
 */
class OnboardingStepIndicatorView @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null
) : LinearLayout(context, attrs) {

    private var segments: List<FrameLayout> = emptyList()
    private var bars: List<View> = emptyList()
    private var stepCount: Int = 0
    private var currentStep: Int = 0
    private var accentColor: Int = 0
    private var barColors: IntArray = IntArray(0)
    private var barScales: FloatArray = FloatArray(0)
    private var animator: ValueAnimator? = null

    private val barHeight = resources.getDimensionPixelSize(R.dimen.ds_space_4)
    private val barInset = resources.getDimensionPixelSize(R.dimen.ds_space_2)

    init {
        orientation = HORIZONTAL
        minimumHeight = resources.getDimensionPixelSize(R.dimen.ds_touch)
        accentColor = MaterialColors.getColor(
            this,
            com.google.android.material.R.attr.colorPrimary
        )
    }

    fun configure(
        stepCount: Int,
        labels: List<CharSequence>,
        onStepSelected: (Int) -> Unit
    ) {
        animator?.cancel()
        animator = null
        removeAllViews()
        this.stepCount = stepCount

        val rippleValue = TypedValue()
        val hasRipple = context.theme.resolveAttribute(
            android.R.attr.selectableItemBackgroundBorderless,
            rippleValue,
            true
        ) && rippleValue.resourceId != 0

        val newSegments = ArrayList<FrameLayout>(stepCount)
        val newBars = ArrayList<View>(stepCount)

        for (index in 0 until stepCount) {
            val segment = FrameLayout(context).apply {
                layoutParams = LayoutParams(0, LayoutParams.MATCH_PARENT, 1f)
                isClickable = true
                isFocusable = true
                contentDescription = context.getString(
                    R.string.onboarding_step_description,
                    index + 1,
                    stepCount,
                    labels.getOrElse(index) { "" }
                )
                if (hasRipple) {
                    setBackgroundResource(rippleValue.resourceId)
                }
                setOnClickListener { onStepSelected(index) }
            }

            val bar = View(context).apply {
                layoutParams = FrameLayout.LayoutParams(
                    FrameLayout.LayoutParams.MATCH_PARENT,
                    barHeight,
                    Gravity.CENTER_VERTICAL
                ).apply {
                    marginStart = barInset
                    marginEnd = barInset
                }
                background = GradientDrawable().apply {
                    shape = GradientDrawable.RECTANGLE
                    cornerRadius = barHeight / 2f
                }
            }

            segment.addView(bar)
            addView(segment)
            newSegments += segment
            newBars += bar
        }

        segments = newSegments
        bars = newBars
        barColors = IntArray(stepCount) { inactiveColor() }
        barScales = FloatArray(stepCount) { 1f }
        currentStep = currentStep.coerceIn(0, (stepCount - 1).coerceAtLeast(0))
        applyState(targetColors(), targetScales())
    }

    fun setState(step: Int, accentColor: Int, animate: Boolean = true) {
        if (stepCount == 0) return
        currentStep = step.coerceIn(0, stepCount - 1)
        this.accentColor = accentColor
        updateAppearance(animate && isAttachedToWindow && OnboardingMotion.animationsEnabled())
    }

    private fun updateAppearance(animate: Boolean) {
        if (segments.isEmpty()) return
        if (barColors.size != stepCount) {
            barColors = IntArray(stepCount) { inactiveColor() }
            barScales = FloatArray(stepCount) { 1f }
        }

        val targetColors = targetColors()
        val targetScales = targetScales()
        if (!animate) {
            animator?.cancel()
            animator = null
            applyState(targetColors, targetScales)
            return
        }

        animator?.cancel()
        val startColors = barColors.copyOf()
        val startScales = barScales.copyOf()
        val evaluator = ArgbEvaluator()
        animator = ValueAnimator.ofFloat(0f, 1f).apply {
            duration = 280L
            interpolator = DecelerateInterpolator()
            addUpdateListener { anim ->
                val fraction = anim.animatedValue as Float
                for (index in 0 until stepCount) {
                    val color = evaluator.evaluate(
                        fraction,
                        startColors[index],
                        targetColors[index]
                    ) as Int
                    val scale = startScales[index] +
                        (targetScales[index] - startScales[index]) * fraction
                    barColors[index] = color
                    barScales[index] = scale
                    applyBar(index, color, scale)
                }
            }
            start()
        }
    }

    private fun applyState(colors: IntArray, scales: FloatArray) {
        for (index in 0 until stepCount) {
            barColors[index] = colors[index]
            barScales[index] = scales[index]
            applyBar(index, colors[index], scales[index])
        }
    }

    private fun applyBar(index: Int, color: Int, scale: Float) {
        (bars[index].background as? GradientDrawable)?.setColor(color)
        bars[index].scaleY = scale
        segments[index].isSelected = index == currentStep
    }

    private fun targetColors(): IntArray {
        val active = accentColor
        val completed = ColorUtils.setAlphaComponent(accentColor, 110)
        val inactive = inactiveColor()
        return IntArray(stepCount) { index ->
            when {
                index == currentStep -> active
                index < currentStep -> completed
                else -> inactive
            }
        }
    }

    private fun targetScales(): FloatArray = FloatArray(stepCount) { index ->
        if (index == currentStep) 1.35f else 1f
    }

    private fun inactiveColor(): Int = MaterialColors.getColor(
        this,
        com.google.android.material.R.attr.colorOutlineVariant
    )

    override fun onDetachedFromWindow() {
        animator?.cancel()
        animator = null
        super.onDetachedFromWindow()
    }
}
