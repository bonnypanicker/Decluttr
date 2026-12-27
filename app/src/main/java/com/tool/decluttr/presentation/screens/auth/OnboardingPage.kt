package com.tool.decluttr.presentation.screens.auth

import androidx.annotation.ColorRes
import androidx.annotation.LayoutRes
import androidx.annotation.StringRes
import com.tool.decluttr.R

data class OnboardingPage(
    @StringRes val tagRes: Int,
    @StringRes val titleRes: Int,
    @StringRes val bodyRes: Int,
    @LayoutRes val visualLayoutRes: Int,
    @ColorRes val accentColorRes: Int,
    @ColorRes val onAccentColorRes: Int
)

object OnboardingPages {
    val all: List<OnboardingPage> = listOf(
        OnboardingPage(
            tagRes = R.string.auth_panel_1_tag,
            titleRes = R.string.auth_panel_1_title,
            bodyRes = R.string.auth_panel_1_body,
            visualLayoutRes = R.layout.view_onboarding_clutter,
            accentColorRes = R.color.onboarding_accent_clutter,
            onAccentColorRes = R.color.onboarding_on_accent_clutter
        ),
        OnboardingPage(
            tagRes = R.string.auth_panel_2_tag,
            titleRes = R.string.auth_panel_2_title,
            bodyRes = R.string.auth_panel_2_body,
            visualLayoutRes = R.layout.view_onboarding_shelf,
            accentColorRes = R.color.onboarding_accent_shelf,
            onAccentColorRes = R.color.onboarding_on_accent_shelf
        ),
        OnboardingPage(
            tagRes = R.string.auth_panel_3_tag,
            titleRes = R.string.auth_panel_3_title,
            bodyRes = R.string.auth_panel_3_body,
            visualLayoutRes = R.layout.view_onboarding_archive_flow,
            accentColorRes = R.color.onboarding_accent_archive,
            onAccentColorRes = R.color.onboarding_on_accent_archive
        ),
        OnboardingPage(
            tagRes = R.string.auth_panel_4_tag,
            titleRes = R.string.auth_panel_4_title,
            bodyRes = R.string.auth_panel_4_body,
            visualLayoutRes = R.layout.view_onboarding_note,
            accentColorRes = R.color.onboarding_accent_notes,
            onAccentColorRes = R.color.onboarding_on_accent_notes
        ),
        OnboardingPage(
            tagRes = R.string.auth_panel_5_tag,
            titleRes = R.string.auth_panel_5_title,
            bodyRes = R.string.auth_panel_5_body,
            visualLayoutRes = R.layout.view_onboarding_discover,
            accentColorRes = R.color.onboarding_accent_discover,
            onAccentColorRes = R.color.onboarding_on_accent_discover
        ),
        OnboardingPage(
            tagRes = R.string.auth_panel_6_tag,
            titleRes = R.string.auth_panel_6_title,
            bodyRes = R.string.auth_panel_6_body,
            visualLayoutRes = R.layout.view_onboarding_cloud,
            accentColorRes = R.color.onboarding_accent_cloud,
            onAccentColorRes = R.color.onboarding_on_accent_cloud
        )
    )
}
