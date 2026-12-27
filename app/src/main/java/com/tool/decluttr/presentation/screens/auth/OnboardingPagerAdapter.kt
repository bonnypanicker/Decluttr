package com.tool.decluttr.presentation.screens.auth

import android.animation.Animator
import android.content.res.ColorStateList
import android.view.Gravity
import android.view.LayoutInflater
import android.view.ViewGroup
import android.widget.FrameLayout
import androidx.core.content.ContextCompat
import androidx.core.view.ViewCompat
import androidx.recyclerview.widget.RecyclerView
import com.tool.decluttr.databinding.ItemOnboardingSlideBinding

class OnboardingPagerAdapter(
    private val pages: List<OnboardingPage>
) : RecyclerView.Adapter<OnboardingPagerAdapter.PageViewHolder>() {

    private var activePosition = RecyclerView.NO_POSITION
    private var animateOnBind = false
    private var playEntranceOnBind = false

    /**
     * Marks one page as current. Ambient loops run whenever [animate] is true;
     * [playEntrance] additionally replays the staggered copy and row entrance.
     * Manual swipes pass playEntrance=false because the page has already been
     * revealed by the drag, while button and step-indicator jumps animate it in.
     */
    fun setActivePage(
        position: Int,
        animate: Boolean,
        playEntrance: Boolean = animate
    ) {
        if (position !in pages.indices) return
        val previous = activePosition
        if (
            previous == position &&
            animateOnBind == animate &&
            playEntranceOnBind == playEntrance
        ) return

        activePosition = position
        animateOnBind = animate
        playEntranceOnBind = playEntrance

        if (previous in pages.indices && previous != position) {
            notifyItemChanged(previous, PAYLOAD_INACTIVE)
        }
        val payload = when {
            !animate -> PAYLOAD_ACTIVE_STATIC
            playEntrance -> PAYLOAD_ACTIVE_ENTRANCE
            else -> PAYLOAD_ACTIVE_LOOPS_ONLY
        }
        notifyItemChanged(position, payload)
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): PageViewHolder {
        val binding = ItemOnboardingSlideBinding.inflate(
            LayoutInflater.from(parent.context),
            parent,
            false
        )
        binding.root.layoutParams = RecyclerView.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT,
            ViewGroup.LayoutParams.MATCH_PARENT
        )
        return PageViewHolder(binding)
    }

    override fun onBindViewHolder(holder: PageViewHolder, position: Int) {
        holder.bind(pages[position])
        holder.setActive(
            active = position == activePosition,
            animate = animateOnBind,
            playEntrance = playEntranceOnBind
        )
    }

    override fun onBindViewHolder(
        holder: PageViewHolder,
        position: Int,
        payloads: MutableList<Any>
    ) {
        if (payloads.isEmpty()) {
            onBindViewHolder(holder, position)
            return
        }
        when {
            payloads.contains(PAYLOAD_INACTIVE) ->
                holder.setActive(active = false, animate = false, playEntrance = false)

            payloads.contains(PAYLOAD_ACTIVE_ENTRANCE) ->
                holder.setActive(active = true, animate = true, playEntrance = true)

            payloads.contains(PAYLOAD_ACTIVE_LOOPS_ONLY) ->
                holder.setActive(active = true, animate = true, playEntrance = false)

            payloads.contains(PAYLOAD_ACTIVE_STATIC) ->
                holder.setActive(active = true, animate = false, playEntrance = false)
        }
    }

    override fun onViewAttachedToWindow(holder: PageViewHolder) {
        super.onViewAttachedToWindow(holder)
        holder.onAttachedToWindow()
    }

    override fun onViewDetachedFromWindow(holder: PageViewHolder) {
        holder.onDetachedFromWindow()
        super.onViewDetachedFromWindow(holder)
    }

    override fun getItemCount(): Int = pages.size

    class PageViewHolder(
        private val binding: ItemOnboardingSlideBinding
    ) : RecyclerView.ViewHolder(binding.root) {

        private var isActive = false
        private var pendingAnimate = false
        private var pendingEntrance = false
        private var attached = false
        private var loops: List<Animator> = emptyList()

        fun bind(page: OnboardingPage) {
            val accent = ContextCompat.getColor(binding.root.context, page.accentColorRes)
            val accentStateList = ColorStateList.valueOf(accent)

            binding.textTag.setText(page.tagRes)
            binding.textTag.setTextColor(accent)
            binding.tagDot.backgroundTintList = accentStateList
            binding.textTitle.setText(page.titleRes)
            ViewCompat.setAccessibilityHeading(binding.textTitle, true)
            binding.textBody.setText(page.bodyRes)

            val container = binding.visualContainer
            if (container.tag != page.visualLayoutRes) {
                container.removeAllViews()
                val visual = LayoutInflater.from(container.context)
                    .inflate(page.visualLayoutRes, container, false)
                container.addView(
                    visual,
                    FrameLayout.LayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT,
                        ViewGroup.LayoutParams.MATCH_PARENT,
                        Gravity.CENTER_VERTICAL
                    )
                )
                container.tag = page.visualLayoutRes
            }
        }

        fun setActive(active: Boolean, animate: Boolean, playEntrance: Boolean) {
            isActive = active
            pendingAnimate = animate
            pendingEntrance = playEntrance
            if (attached) applyMotion(animate, playEntrance)
        }

        fun onAttachedToWindow() {
            attached = true
            if (isActive) {
                applyMotion(pendingAnimate, pendingEntrance)
            } else {
                clearMotion()
            }
        }

        fun onDetachedFromWindow() {
            attached = false
            clearMotion()
        }

        private fun applyMotion(animate: Boolean, playEntrance: Boolean) {
            clearMotion()
            val visual = binding.visualContainer.getChildAt(0)
            OnboardingMotion.playEntrance(binding.root, animate && playEntrance)
            if (animate && visual != null) {
                loops = OnboardingMotion.startLoops(visual)
            }
        }

        private fun clearMotion() {
            loops.forEach { it.cancel() }
            loops = emptyList()
            OnboardingMotion.clear(binding.root)
        }
    }

    private companion object {
        const val PAYLOAD_INACTIVE = "onboarding_inactive"
        const val PAYLOAD_ACTIVE_ENTRANCE = "onboarding_active_entrance"
        const val PAYLOAD_ACTIVE_LOOPS_ONLY = "onboarding_active_loops"
        const val PAYLOAD_ACTIVE_STATIC = "onboarding_active_static"
    }
}
