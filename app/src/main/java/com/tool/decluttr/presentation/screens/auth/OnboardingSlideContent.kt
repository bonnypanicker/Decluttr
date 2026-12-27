package com.tool.decluttr.presentation.screens.auth

import android.content.Context
import android.util.AttributeSet
import android.view.View
import android.widget.LinearLayout
import com.tool.decluttr.R

/**
 * Vertical slide container whose illustration absorbs any spare viewport
 * height. When the copy is taller than the screen the scroll view measures
 * this child with an unbounded height, so the slide scrolls normally instead
 * of clipping. It is only expanded when the parent hands us an exact height.
 */
class OnboardingSlideContent @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null
) : LinearLayout(context, attrs) {

    override fun onMeasure(widthMeasureSpec: Int, heightMeasureSpec: Int) {
        super.onMeasure(widthMeasureSpec, heightMeasureSpec)
        if (MeasureSpec.getMode(heightMeasureSpec) != MeasureSpec.EXACTLY) return

        val visual = findViewById<View>(R.id.visual_container) ?: return
        val available = MeasureSpec.getSize(heightMeasureSpec)

        var nonVisualHeight = paddingTop + paddingBottom
        for (index in 0 until childCount) {
            val child = getChildAt(index)
            if (child === visual) continue
            val lp = child.layoutParams as? MarginLayoutParams
            nonVisualHeight += child.measuredHeight +
                (lp?.topMargin ?: 0) + (lp?.bottomMargin ?: 0)
        }
        val visualLp = visual.layoutParams as? MarginLayoutParams
        nonVisualHeight += (visualLp?.topMargin ?: 0) + (visualLp?.bottomMargin ?: 0)

        val targetVisualHeight = maxOf(visual.measuredHeight, available - nonVisualHeight)
        if (targetVisualHeight <= visual.measuredHeight) return

        val visualWidth = (
            MeasureSpec.getSize(widthMeasureSpec) -
                paddingLeft - paddingRight -
                (visualLp?.leftMargin ?: 0) - (visualLp?.rightMargin ?: 0)
            ).coerceAtLeast(0)
        val widthSpec = MeasureSpec.makeMeasureSpec(visualWidth, MeasureSpec.EXACTLY)
        visual.measure(
            widthSpec,
            MeasureSpec.makeMeasureSpec(targetVisualHeight, MeasureSpec.EXACTLY)
        )
        val totalHeight = nonVisualHeight + visual.measuredHeight
        setMeasuredDimension(measuredWidth, maxOf(available, totalHeight))
    }
}
