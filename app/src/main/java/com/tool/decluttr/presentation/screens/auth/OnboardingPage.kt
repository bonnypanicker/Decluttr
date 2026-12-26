package com.tool.decluttr.presentation.screens.auth

import androidx.annotation.LayoutRes
import androidx.annotation.StringRes
import com.tool.decluttr.R

data class OnboardingPage(
    @StringRes val tagRes: Int,
    @StringRes val titleRes: Int,
    @StringRes val bodyRes: Int,
    @LayoutRes val visualLayoutRes: Int
)

object OnboardingPages {
    val all: List<OnboardingPage> = listOf(
        OnboardingPage(
            tagRes = R.string.auth_panel_1_tag,
            titleRes = R.string.auth_panel_1_title,
            bodyRes = R.string.auth_panel_1_body,
            visualLayoutRes = R.layout.view_onboarding_clutter
        ),
        OnboardingPage(
            tagRes = R.string.auth_panel_2_tag,
            titleRes = R.string.auth_panel_2_title,
            bodyRes = R.string.auth_panel_2_body,
            visualLayoutRes = R.layout.view_onboarding_shelf
        ),
        OnboardingPage(
            tagRes = R.string.auth_panel_3_tag,
            titleRes = R.string.auth_panel_3_title,
            bodyRes = R.string.auth_panel_3_body,
            visualLayoutRes = R.layout.view_onboarding_archive_flow
        ),
        OnboardingPage(
            tagRes = R.string.auth_panel_4_tag,
            titleRes = R.string.auth_panel_4_title,
            bodyRes = R.string.auth_panel_4_body,
            visualLayoutRes = R.layout.view_onboarding_note
        ),
        OnboardingPage(
            tagRes = R.string.auth_panel_5_tag,
            titleRes = R.string.auth_panel_5_title,
            bodyRes = R.string.auth_panel_5_body,
            visualLayoutRes = R.layout.view_onboarding_discover
        ),
        OnboardingPage(
            tagRes = R.string.auth_panel_6_tag,
            titleRes = R.string.auth_panel_6_title,
            bodyRes = R.string.auth_panel_6_body,
            visualLayoutRes = R.layout.view_onboarding_cloud
        )
    )
}
