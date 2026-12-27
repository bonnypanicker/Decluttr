package com.tool.decluttr

import android.content.res.Configuration
import android.os.Bundle
import android.view.ViewTreeObserver
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.appcompat.app.AppCompatActivity
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import androidx.core.view.WindowCompat
import androidx.navigation.fragment.NavHostFragment
import com.google.firebase.FirebaseApp
import com.google.firebase.auth.FirebaseAuth
import com.tool.decluttr.presentation.screens.billing.PaywallBottomSheet
import com.tool.decluttr.presentation.screens.dashboard.DashboardViewModel
import com.tool.decluttr.presentation.util.AppReviewManager
import com.tool.decluttr.presentation.util.ThemePreferences
import dagger.hilt.android.AndroidEntryPoint

@AndroidEntryPoint
class MainActivity : AppCompatActivity() {
    private val dashboardViewModel: DashboardViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        // Install the splash first: everything below reads persisted state, and the
        // brand mark should already be on screen by the time that finishes.
        val splashScreen = installSplashScreen()
        DecluttrApp.appendStartupLog(this, "MainActivity onCreate start")
        try {
            DecluttrApp.appendStartupLog(this, "Splash screen installed")
            val currentUser = if (FirebaseApp.getApps(this).isNotEmpty()) {
                runCatching { FirebaseAuth.getInstance().currentUser }.getOrNull()
            } else {
                null
            }
            val isGuest = com.tool.decluttr.presentation.util.GuestSession.isGuest(this)
            val isNewUser = currentUser == null && !isGuest

            if (!isNewUser) {
                splashScreen.setKeepOnScreenCondition {
                    !dashboardViewModel.isStartupReady.value
                }
            }

            super.onCreate(savedInstanceState)
            DecluttrApp.appendStartupLog(this, "super.onCreate complete")
            enableEdgeToEdge()
            val isNight = (resources.configuration.uiMode and
                Configuration.UI_MODE_NIGHT_MASK) == Configuration.UI_MODE_NIGHT_YES
            WindowCompat.getInsetsController(window, window.decorView).apply {
                isAppearanceLightStatusBars = !isNight
                isAppearanceLightNavigationBars = !isNight
            }
            setContentView(R.layout.activity_main)
            DecluttrApp.appendStartupLog(this, "Content view set")

            val navHostFragment = supportFragmentManager
                .findFragmentById(R.id.nav_host_fragment) as NavHostFragment
            val navController = navHostFragment.navController
            // activity_main.xml deliberately declares no app:navGraph, so the host has
            // no destination until this point. Assigning the graph here is the only way
            // to guarantee that the throwaway default start destination - the onboarding
            // screen - is never inflated for a signed-in launch. On a restored process
            // the nav controller has already stashed its back stack, and setting the
            // graph replays it.
            val graph = navController.navInflater.inflate(R.navigation.nav_graph)
            val startDestination = if (currentUser != null || isGuest) {
                R.id.dashboardFragment
            } else {
                R.id.authFragment
            }
            graph.setStartDestination(startDestination)
            navController.graph = graph
            DecluttrApp.appendStartupLog(this, "Navigation graph ready with startDestination=$startDestination")

            // Launch counting and the rating card are bookkeeping, not startup work:
            // run them once the first frame has been laid out instead of inside onCreate.
            val decorView = window.decorView
            decorView.viewTreeObserver.addOnPreDrawListener(
                object : ViewTreeObserver.OnPreDrawListener {
                    override fun onPreDraw(): Boolean {
                        decorView.viewTreeObserver.removeOnPreDrawListener(this)
                        AppReviewManager.checkAndShowReview(this@MainActivity)
                        return true
                    }
                }
            )

            maybeShowPaywallFromIntent(intent)
        } catch (throwable: Throwable) {
            DecluttrApp.appendStartupLog(this, "MainActivity onCreate failed", throwable)
            DecluttrApp.recordExceptionIfAvailable(this, throwable)
            throw throwable
        }
    }

    override fun onNewIntent(intent: android.content.Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        maybeShowPaywallFromIntent(intent)
    }

    private fun maybeShowPaywallFromIntent(intent: android.content.Intent) {
        if (!intent.getBooleanExtra("open_paywall", false)) return
        intent.putExtra("open_paywall", false)
        val reason = intent.getStringExtra("paywall_reason") ?: "wishlist_notes_share"
        val tag = "PaywallBottomSheet"
        if (supportFragmentManager.findFragmentByTag(tag) != null) return
        PaywallBottomSheet.newInstance(reason = reason)
            .show(supportFragmentManager, tag)
    }
}
