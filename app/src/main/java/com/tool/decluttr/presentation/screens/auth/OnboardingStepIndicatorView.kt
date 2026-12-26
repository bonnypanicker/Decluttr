package com.tool.decluttr.presentation.screens.auth

import android.content.Context
import android.graphics.drawable.GradientDrawable
import android.util.AttributeSet
import android.util.TypedValue
import android.view.Gravity
import android.view.View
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

    private val barHeight = resources.getDimensionPixelSize(R.dimen.ds_space_4)
    private val barInset = resources.getDimensionPixelSize(R.dimen.ds_space_2)

    init {
        orientation = HORIZONTAL
        minimumHeight = resources.getDimensionPixelSize(R.dimen.ds_touch)
    }

    fun configure(
        stepCount: Int,
        labels: List<CharSequence>,
        onStepSelected: (Int) -> Unit
    ) {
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
        currentStep = currentStep.coerceIn(0, (stepCount - 1).coerceAtLeast(0))
        updateAppearance()
    }

    fun setCurrentStep(step: Int) {
        if (stepCount == 0) return
        currentStep = step.coerceIn(0, stepCount - 1)
        updateAppearance()
    }

    private fun updateAppearance() {
        if (segments.isEmpty()) return

        val primary = MaterialColors.getColor(
            this,
            com.google.android.material.R.attr.colorPrimary
        )
        val inactive = MaterialColors.getColor(
            this,
            com.google.android.material.R.attr.colorOutlineVariant
        )
        val completed = ColorUtils.setAlphaComponent(primary, 120)

        segments.forEachIndexed { index, segment ->
            val color = when {
                index == currentStep -> primary
                index < currentStep -> completed
                else -> inactive
            }
            (bars[index].background as? GradientDrawable)?.setColor(color)
            segment.isSelected = index == currentStep
        }
    }
}
