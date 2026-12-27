package com.tool.decluttr.presentation.screens.auth

import android.content.ActivityNotFoundException
import android.content.Intent
import android.graphics.Color
import android.net.Uri
import android.os.Bundle
import android.util.Log
import android.view.View
import android.view.ViewGroup
import android.webkit.ConsoleMessage
import android.webkit.JavascriptInterface
import android.webkit.RenderProcessGoneDetail
import android.webkit.WebChromeClient
import android.webkit.WebResourceError
import android.webkit.WebResourceRequest
import android.webkit.WebResourceResponse
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import android.widget.FrameLayout
import android.widget.Toast
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.credentials.CredentialManager
import androidx.fragment.app.Fragment
import androidx.fragment.app.viewModels
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import androidx.navigation.fragment.findNavController
import com.tool.decluttr.BuildConfig
import com.tool.decluttr.DecluttrApp
import com.tool.decluttr.R
import com.tool.decluttr.presentation.screens.settings.SettingsViewModel
import com.tool.decluttr.presentation.util.AppLinks
import com.tool.decluttr.presentation.util.GuestSession
import dagger.hilt.android.AndroidEntryPoint
import java.io.ByteArrayInputStream
import kotlinx.coroutines.launch

@AndroidEntryPoint
class AuthFragment : Fragment(R.layout.screen_auth) {

    private val viewModel: AuthViewModel by viewModels()
    private val settingsViewModel: SettingsViewModel by viewModels()

    private lateinit var credentialManager: CredentialManager
    private var onboardingWebView: WebView? = null
    private var onboardingError: View? = null
    private var webHost: FrameLayout? = null
    private var pageLoaded = false
    private var mainFrameFailed = false
    private var renderRecoveryAttempts = 0
    private var authInProgress = false
    private var viewModelLoading = false
    private var navigated = false

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        credentialManager = CredentialManager.create(requireContext())
        webHost = view.findViewById(R.id.onboarding_web_host)
        onboardingError = view.findViewById(R.id.onboarding_error)
        view.findViewById<View>(R.id.onboarding_retry).setOnClickListener {
            retryOnboarding()
        }

        ViewCompat.setOnApplyWindowInsetsListener(view) { v, insets ->
            val systemBars = insets.getInsets(
                WindowInsetsCompat.Type.systemBars() or WindowInsetsCompat.Type.displayCutout()
            )
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom)
            insets
        }
        ViewCompat.requestApplyInsets(view)

        attachWebView()

        viewLifecycleOwner.lifecycleScope.launch {
            viewLifecycleOwner.repeatOnLifecycle(Lifecycle.State.STARTED) {
                launch {
                    viewModel.isLoading.collect { loading ->
                        val authFlowFinished = viewModelLoading && !loading
                        viewModelLoading = loading
                        if (authFlowFinished) authInProgress = false
                        pushAuthLoadingState()
                    }
                }
                launch {
                    viewModel.errorMessage.collect { error ->
                        if (!error.isNullOrBlank()) toast(error)
                    }
                }
                launch {
                    viewModel.infoMessage.collect { message ->
                        if (message.isNotBlank()) toast(message)
                    }
                }
                launch {
                    settingsViewModel.isLoggedIn.collect { loggedIn ->
                        if (loggedIn == true) navigateToDashboard()
                    }
                }
            }
        }
    }

    override fun onResume() {
        super.onResume()
        onboardingWebView?.onResume()
    }

    override fun onPause() {
        onboardingWebView?.onPause()
        super.onPause()
    }

    override fun onDestroyView() {
        destroyWebView()
        webHost = null
        onboardingError = null
        super.onDestroyView()
    }

    private fun attachWebView() {
        val host = webHost ?: return
        destroyWebView()

        val webView = WebView(requireContext()).apply {
            layoutParams = FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.MATCH_PARENT,
                FrameLayout.LayoutParams.MATCH_PARENT
            )
            setBackgroundColor(ONBOARDING_BACKGROUND)
        }
        configureWebView(webView)
        onboardingWebView = webView
        host.addView(webView)
        loadOnboarding()
    }

    @Suppress("DEPRECATION")
    private fun configureWebView(webView: WebView) {
        webView.setBackgroundColor(ONBOARDING_BACKGROUND)
        webView.overScrollMode = View.OVER_SCROLL_NEVER
        webView.isVerticalScrollBarEnabled = false
        webView.isHorizontalScrollBarEnabled = false
        webView.isLongClickable = false
        webView.setOnLongClickListener { true }
        webView.webViewClient = OnboardingWebViewClient()
        webView.webChromeClient = object : WebChromeClient() {
            override fun onConsoleMessage(consoleMessage: ConsoleMessage): Boolean {
                if (BuildConfig.DEBUG) {
                    Log.d(TAG, "Onboarding console: ${consoleMessage.message()}")
                }
                return true
            }
        }
        webView.settings.apply {
            setJavaScriptEnabled(true)
            setDomStorageEnabled(false)
            setDatabaseEnabled(false)
            setAllowFileAccess(false)
            setAllowContentAccess(false)
            setAllowFileAccessFromFileURLs(false)
            setAllowUniversalAccessFromFileURLs(false)
            setGeolocationEnabled(false)
            setBuiltInZoomControls(false)
            setDisplayZoomControls(false)
            setSupportZoom(false)
            setJavaScriptCanOpenWindowsAutomatically(false)
            setSupportMultipleWindows(false)
            setMediaPlaybackRequiresUserGesture(true)
            mixedContentMode = WebSettings.MIXED_CONTENT_NEVER_ALLOW
            setBlockNetworkLoads(true)
            cacheMode = WebSettings.LOAD_NO_CACHE
            setSafeBrowsingEnabled(true)
        }
        webView.addJavascriptInterface(AuthBridge(), "AndroidAuth")
        if (BuildConfig.DEBUG) {
            WebView.setWebContentsDebuggingEnabled(true)
        }
    }

    private fun loadOnboarding() {
        val webView = onboardingWebView ?: return
        pageLoaded = false
        mainFrameFailed = false
        onboardingError?.visibility = View.GONE
        webView.visibility = View.VISIBLE
        webView.loadUrl(ONBOARDING_URL)
    }

    private fun retryOnboarding() {
        renderRecoveryAttempts = 0
        authInProgress = false
        if (onboardingWebView == null) {
            attachWebView()
        } else {
            loadOnboarding()
        }
    }

    private fun showLoadError() {
        if (view == null) return
        onboardingWebView?.visibility = View.INVISIBLE
        onboardingError?.visibility = View.VISIBLE
    }

    private fun destroyWebView() {
        val webView = onboardingWebView ?: return
        onboardingWebView = null
        pageLoaded = false
        mainFrameFailed = false
        runCatching { webView.stopLoading() }
        runCatching { webView.removeJavascriptInterface("AndroidAuth") }
        webView.webChromeClient = null
        webView.webViewClient = WebViewClient()
        (webView.parent as? ViewGroup)?.removeView(webView)
        runCatching { webView.destroy() }
    }

    private fun pushAuthLoadingState() {
        val webView = onboardingWebView ?: return
        if (!pageLoaded || mainFrameFailed) return
        val loading = authInProgress || viewModelLoading
        webView.evaluateJavascript(
            "window.setAuthLoading && window.setAuthLoading($loading);",
            null
        )
    }

    private fun runOnMain(block: () -> Unit) {
        val hostActivity = activity ?: return
        hostActivity.runOnUiThread {
            if (isAdded && view != null) block()
        }
    }

    private fun toast(message: String) {
        val ctx = context ?: return
        Toast.makeText(ctx.applicationContext, message, Toast.LENGTH_LONG).show()
    }

    private fun logIssue(message: String) {
        if (BuildConfig.DEBUG) Log.w(TAG, message)
        context?.let { DecluttrApp.appendStartupLog(it, message) }
    }

    private fun isAllowedLocalAsset(uri: Uri): Boolean =
        uri.scheme.equals("file", ignoreCase = true) &&
            uri.host.isNullOrEmpty() &&
            uri.path in ALLOWED_ASSET_PATHS

    private fun isAllowedLegalUrl(url: String): Boolean =
        url == AppLinks.TERMS_URL || url == AppLinks.PRIVACY_POLICY_URL

    private fun openExternalUrl(rawUrl: String) {
        if (!isAllowedLegalUrl(rawUrl)) {
            if (BuildConfig.DEBUG) Log.w(TAG, "Blocked onboarding URL: $rawUrl")
            return
        }
        val uri = Uri.parse(rawUrl)
        val intent = Intent(Intent.ACTION_VIEW, uri).addCategory(Intent.CATEGORY_BROWSABLE)
        try {
            startActivity(intent)
        } catch (e: ActivityNotFoundException) {
            toast("No app available to open this link.")
        } catch (e: SecurityException) {
            toast("Unable to open this link.")
        }
    }

    private fun startNativeGoogleSignIn() {
        if (authInProgress) return

        val serverClientId = runCatching { getString(R.string.default_web_client_id) }.getOrNull()
        if (serverClientId.isNullOrBlank()) {
            toast("Google Sign-In is not configured for this build.")
            pushAuthLoadingState()
            return
        }

        authInProgress = true
        pushAuthLoadingState()

        viewLifecycleOwner.lifecycleScope.launch {
            var keepLoading = false
            try {
                when (val result = GoogleSignInHelper.signIn(requireActivity(), credentialManager, serverClientId)) {
                    is GoogleSignInHelper.Result.NativeToken -> {
                        keepLoading = true
                        viewModel.authenticateWithGoogleIdToken(result.idToken, result.rawNonce)
                    }
                    GoogleSignInHelper.Result.WebSignedIn,
                    GoogleSignInHelper.Result.Canceled -> Unit
                    is GoogleSignInHelper.Result.Failed -> {
                        toast(result.error.localizedMessage ?: "Google sign-in failed.")
                    }
                }
            } catch (e: Exception) {
                toast(e.localizedMessage ?: "Google sign-in failed.")
            } finally {
                if (!keepLoading) {
                    authInProgress = false
                    pushAuthLoadingState()
                }
            }
        }
    }

    private fun navigateToDashboard() {
        if (navigated) return
        navigated = true
        runCatching {
            com.google.firebase.crashlytics.FirebaseCrashlytics.getInstance()
                .setCrashlyticsCollectionEnabled(true)
            com.google.firebase.analytics.FirebaseAnalytics.getInstance(requireContext())
                .setAnalyticsCollectionEnabled(true)
        }
        val navController = findNavController()
        if (navController.currentDestination?.id == R.id.authFragment) {
            navController.navigate(R.id.action_auth_to_dashboard)
        }
    }

    private inner class AuthBridge {
        @JavascriptInterface
        fun startGoogleSignIn() {
            runOnMain {
                if (!authInProgress) startNativeGoogleSignIn()
            }
        }

        @JavascriptInterface
        fun continueAsGuest() {
            runOnMain {
                val ctx = context ?: return@runOnMain
                GuestSession.enterAsGuest(ctx.applicationContext)
                navigateToDashboard()
            }
        }

        @JavascriptInterface
        fun openUrl(url: String) {
            runOnMain { openExternalUrl(url) }
        }
    }

    private inner class OnboardingWebViewClient : WebViewClient() {
        override fun shouldOverrideUrlLoading(view: WebView?, request: WebResourceRequest?): Boolean {
            val uri = request?.url ?: return true
            if (isAllowedLocalAsset(uri)) return false
            val url = uri.toString()
            if (isAllowedLegalUrl(url)) {
                openExternalUrl(url)
            } else if (BuildConfig.DEBUG) {
                Log.w(TAG, "Blocked onboarding navigation: $url")
            }
            return true
        }

        override fun shouldInterceptRequest(
            view: WebView?,
            request: WebResourceRequest?
        ): WebResourceResponse? {
            val uri = request?.url ?: return blockedResource()
            if (uri.scheme.equals("data", ignoreCase = true)) return null
            return if (isAllowedLocalAsset(uri)) null else blockedResource()
        }

        override fun onPageFinished(view: WebView?, url: String?) {
            val current = onboardingWebView
            if (view == null || view !== current || mainFrameFailed) return
            pageLoaded = true
            onboardingError?.visibility = View.GONE
            view.visibility = View.VISIBLE
            pushAuthLoadingState()
        }

        override fun onReceivedError(
            view: WebView?,
            request: WebResourceRequest?,
            error: WebResourceError?
        ) {
            if (request?.isForMainFrame != true) return
            mainFrameFailed = true
            logIssue(
                "Onboarding WebView load error: " +
                    "${error?.description ?: "unknown"} (${error?.errorCode ?: -1})"
            )
            showLoadError()
        }

        override fun onRenderProcessGone(
            view: WebView?,
            detail: RenderProcessGoneDetail?
        ): Boolean {
            if (view !== onboardingWebView) return true
            val crashed = detail?.didCrash() == true
            logIssue("Onboarding WebView render process gone (crash=$crashed)")
            destroyWebView()
            if (renderRecoveryAttempts < MAX_RENDER_RECOVERY_ATTEMPTS) {
                renderRecoveryAttempts += 1
                webHost?.post {
                    if (onboardingWebView == null) attachWebView()
                }
            } else {
                showLoadError()
            }
            return true
        }
    }

    private fun blockedResource(): WebResourceResponse =
        WebResourceResponse(
            "text/plain",
            "utf-8",
            403,
            "Forbidden",
            emptyMap<String, String>(),
            ByteArrayInputStream(ByteArray(0))
        )

    companion object {
        private const val TAG = "AuthFragment"
        private const val ONBOARDING_URL = "file:///android_asset/onboarding.html"
        private const val MAX_RENDER_RECOVERY_ATTEMPTS = 1
        private val ONBOARDING_BACKGROUND = Color.rgb(0x0a, 0x0b, 0x0f)
        private val ALLOWED_ASSET_PATHS = setOf(
            "/android_asset/onboarding.html",
            "/android_asset/onboarding.css",
            "/android_asset/onboarding.js",
            "/android_asset/icon_final.png",
            "/android_asset/play_icon.png",
            "/android_asset/fonts/dm-sans-latin.woff2",
            "/android_asset/fonts/dm-serif-display-latin.woff2",
            "/android_asset/fonts/dm-serif-display-italic-latin.woff2"
        )
    }
}
