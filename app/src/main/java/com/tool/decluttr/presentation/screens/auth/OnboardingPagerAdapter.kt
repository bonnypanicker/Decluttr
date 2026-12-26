package com.tool.decluttr.presentation.screens.auth

import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.recyclerview.widget.RecyclerView
import com.tool.decluttr.databinding.ItemOnboardingSlideBinding

class OnboardingPagerAdapter(
    private val pages: List<OnboardingPage>
) : RecyclerView.Adapter<OnboardingPagerAdapter.PageViewHolder>() {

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
    }

    override fun getItemCount(): Int = pages.size

    class PageViewHolder(
        private val binding: ItemOnboardingSlideBinding
    ) : RecyclerView.ViewHolder(binding.root) {

        fun bind(page: OnboardingPage) {
            binding.textTag.setText(page.tagRes)
            binding.textTitle.setText(page.titleRes)
            binding.textBody.setText(page.bodyRes)

            val container = binding.visualContainer
            if (container.tag != page.visualLayoutRes) {
                container.removeAllViews()
                LayoutInflater.from(container.context)
                    .inflate(page.visualLayoutRes, container, true)
                container.tag = page.visualLayoutRes
            }
        }
    }
}
