package com.tool.decluttr.presentation.screens.auth

import android.animation.Animator
import android.animation.ObjectAnimator
import android.animation.ValueAnimator
import android.view.View
import android.view.ViewGroup
import android.view.animation.AccelerateDecelerateInterpolator
import android.view.animation.DecelerateInterpolator
import com.tool.decluttr.R

/**
 * Native equivalent of the WebView onboarding motion: the page rises in with
 * a short stagger, rows slide in, and a couple of decorative elements drift
 * softly. Everything is skipped when the system animation scale is off.
 */
object OnboardingMotion {

    const val TAG_REVEAL = "onboarding_reveal"
    const val TAG_FLOAT = "onboarding_float"
    const val TAG_PULSE = "onboarding_pulse"
    const val TAG_NUDGE_X = "onboarding_nudge_x"

    private const val ENTRANCE_DURATION = 340L
    private const val REVEAL_DURATION = 300L

    fun animationsEnabled(): Boolean =
        runCatching { ValueAnimator.areAnimatorsEnabled() }.getOrDefault(true)

    fun clear(slideRoot: View) {
        val baseViews = baseViews(slideRoot)
        baseViews.forEach { it.animate().cancel() }
        slideRoot.findViewById<View>(R.id.tag_dot)?.animate()?.cancel()

        val tagged = taggedViews(slideRoot)
        (tagged.reveal + tagged.float + tagged.pulse + tagged.nudgeX).forEach { view ->
            view.animate().cancel()
        }
        resetProperties(baseViews, tagged)
    }

    fun playEntrance(slideRoot: View, animate: Boolean) {
        clear(slideRoot)
        if (!animate || !animationsEnabled()) return

        val baseViews = baseViews(slideRoot)
        val tagRow = baseViews.getOrNull(0)
        val title = baseViews.getOrNull(1)
        val body = baseViews.getOrNull(2)
        val visual = baseViews.getOrNull(3)
        val tagged = taggedViews(slideRoot)
        val start = slideRoot.resources.displayMetrics.density

        tagRow?.let { view ->
            view.alpha = 0f
            view.translationY = 6f * start
            view.animate()
                .alpha(1f)
                .translationY(0f)
                .setDuration(240L)
                .setInterpolator(DecelerateInterpolator())
                .start()
        }
        title?.let { view ->
            view.alpha = 0f
            view.translationY = 12f * start
            view.animate()
                .alpha(1f)
                .translationY(0f)
                .setStartDelay(40L)
                .setDuration(ENTRANCE_DURATION)
                .setInterpolator(DecelerateInterpolator())
                .start()
        }
        body?.let { view ->
            view.alpha = 0f
            view.translationY = 10f * start
            view.animate()
                .alpha(1f)
                .translationY(0f)
                .setStartDelay(100L)
                .setDuration(ENTRANCE_DURATION)
                .setInterpolator(DecelerateInterpolator())
                .start()
        }
        visual?.let { view ->
            view.alpha = 0f
            view.translationY = 16f * start
            view.scaleX = 0.985f
            view.scaleY = 0.985f
            view.animate()
                .alpha(1f)
                .translationY(0f)
                .scaleX(1f)
                .scaleY(1f)
                .setStartDelay(140L)
                .setDuration(420L)
                .setInterpolator(DecelerateInterpolator())
                .start()
        }

        tagged.reveal.forEachIndexed { index, view ->
            view.alpha = 0f
            view.translationX = 14f * start
            view.animate()
                .alpha(1f)
                .translationX(0f)
                .setStartDelay(190L + index * 48L)
                .setDuration(REVEAL_DURATION)
                .setInterpolator(DecelerateInterpolator())
                .start()
        }
    }

    fun startLoops(visualRoot: View): List<Animator> {
        if (!animationsEnabled()) return emptyList()

        val tagged = taggedViews(visualRoot)
        val density = visualRoot.resources.displayMetrics.density
        val animators = mutableListOf<Animator>()

        tagged.float.forEachIndexed { index, view ->
            view.animate().cancel()
            view.translationY = 0f
            val travel = (5f + (index % 2) * 1.5f) * density
            val animator = ObjectAnimator.ofFloat(view, View.TRANSLATION_Y, 0f, -travel)
            animator.duration = 2800L + (index % 3) * 450L
            animator.startDelay = 520L + index * 160L
            animator.repeatCount = ValueAnimator.INFINITE
            animator.repeatMode = ValueAnimator.REVERSE
            animator.interpolator = AccelerateDecelerateInterpolator()
            animator.start()
            animators += animator
        }

        tagged.pulse.forEachIndexed { index, view ->
            view.animate().cancel()
            view.alpha = 1f
            val animator = ObjectAnimator.ofFloat(view, View.ALPHA, 1f, 0.45f)
            animator.duration = 1500L + (index % 2) * 350L
            animator.startDelay = 260L + index * 220L
            animator.repeatCount = ValueAnimator.INFINITE
            animator.repeatMode = ValueAnimator.REVERSE
            animator.interpolator = AccelerateDecelerateInterpolator()
            animator.start()
            animators += animator
        }

        tagged.nudgeX.forEachIndexed { index, view ->
            view.animate().cancel()
            view.translationX = 0f
            val animator = ObjectAnimator.ofFloat(view, View.TRANSLATION_X, 0f, 4f * density)
            animator.duration = 900L
            animator.startDelay = 520L + index * 120L
            animator.repeatCount = ValueAnimator.INFINITE
            animator.repeatMode = ValueAnimator.REVERSE
            animator.interpolator = AccelerateDecelerateInterpolator()
            animator.start()
            animators += animator
        }

        return animators
    }

    private fun baseViews(slideRoot: View): List<View> = listOfNotNull(
        slideRoot.findViewById<View>(R.id.tag_row),
        slideRoot.findViewById<View>(R.id.text_title),
        slideRoot.findViewById<View>(R.id.text_body),
        slideRoot.findViewById<View>(R.id.visual_container)
    )

    private fun taggedViews(root: View): TaggedViews =
        TaggedViews().also { tagged ->
            collectTagged(root, TAG_REVEAL, tagged.reveal)
            collectTagged(root, TAG_FLOAT, tagged.float)
            collectTagged(root, TAG_PULSE, tagged.pulse)
            collectTagged(root, TAG_NUDGE_X, tagged.nudgeX)
        }

    private fun resetProperties(baseViews: List<View>, tagged: TaggedViews) {
        baseViews.forEach { view ->
            view.alpha = 1f
            view.translationY = 0f
            view.translationX = 0f
            view.scaleX = 1f
            view.scaleY = 1f
        }
        tagged.reveal.forEach { view ->
            view.alpha = 1f
            view.translationX = 0f
            view.translationY = 0f
        }
        tagged.float.forEach { view ->
            view.alpha = 1f
            view.translationY = 0f
        }
        tagged.pulse.forEach { view ->
            view.alpha = 1f
        }
        tagged.nudgeX.forEach { view ->
            view.translationX = 0f
        }
    }

    private fun collectTagged(root: View, tag: String, out: MutableList<View>) {
        // Keep descending after a match: a floating phone can contain
        // staggered reveal rows, and the cloud sync row wraps the arrow and
        // cloud loop targets. Returning early here skipped those children.
        if (root.tag == tag) out += root
        if (root is ViewGroup) {
            for (index in 0 until root.childCount) {
                collectTagged(root.getChildAt(index), tag, out)
            }
        }
    }

    private class TaggedViews {
        val reveal = mutableListOf<View>()
        val float = mutableListOf<View>()
        val pulse = mutableListOf<View>()
        val nudgeX = mutableListOf<View>()
    }
}
