package com.tool.decluttr.presentation.screens.auth

import android.content.Intent
import android.content.res.ColorStateList
import android.graphics.Color
import android.net.Uri
import android.os.Bundle
import android.text.SpannableStringBuilder
import android.text.Spanned
import android.text.TextPaint
import android.text.method.LinkMovementMethod
import android.text.style.ClickableSpan
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.activity.OnBackPressedCallback
import androidx.core.content.ContextCompat
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.isVisible
import androidx.core.view.updatePadding
import androidx.credentials.CredentialManager
import androidx.fragment.app.Fragment
import androidx.fragment.app.viewModels
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import androidx.navigation.fragment.findNavController
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.PagerSnapHelper
import androidx.recyclerview.widget.RecyclerView
import com.google.android.material.color.MaterialColors
import com.google.android.material.snackbar.Snackbar
import com.google.firebase.FirebaseApp
import com.google.firebase.analytics.FirebaseAnalytics
import com.google.firebase.crashlytics.FirebaseCrashlytics
import com.tool.decluttr.R
import com.tool.decluttr.databinding.ScreenAuthBinding
import com.tool.decluttr.presentation.screens.settings.SettingsViewModel
import com.tool.decluttr.presentation.util.AppLinks
import com.tool.decluttr.presentation.util.GuestSession
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch

@AndroidEntryPoint
class AuthFragment : Fragment() {

    private var _binding: ScreenAuthBinding? = null
    private val binding get() = _binding!!

    private val viewModel: AuthViewModel by viewModels()
    private val settingsViewModel: SettingsViewModel by viewModels()

    private lateinit var credentialManager: CredentialManager
    private var snapHelper: PagerSnapHelper? = null
    private var backCallback: OnBackPressedCallback? = null
    private var currentPage = 0
    private var googleSignInInProgress = false
    private var navigatedToDashboard = false
    private var lastShownError: String? = null
    private val viewedPages = mutableSetOf<Int>()
    private val pages = OnboardingPages.all

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = ScreenAuthBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        credentialManager = CredentialManager.create(requireContext())
        currentPage = (savedInstanceState?.getInt(KEY_CURRENT_PAGE, 0) ?: 0)
            .coerceIn(0, pages.lastIndex)

        ViewCompat.setOnApplyWindowInsetsListener(binding.onboardingRoot) { v, insets ->
            val bars = insets.getInsets(
                WindowInsetsCompat.Type.systemBars() or WindowInsetsCompat.Type.displayCutout()
            )
            v.updatePadding(
                left = bars.left,
                top = bars.top,
                right = bars.right,
                bottom = bars.bottom
            )
            insets
        }
        ViewCompat.requestApplyInsets(binding.onboardingRoot)

        setupPager()
        setupStepIndicator()
        setupActions()
        setupLegalText()
        setupBackNavigation()
        observeAuthState()
        updatePageUi()
        logPageViewed(currentPage)
    }

    override fun onSaveInstanceState(outState: Bundle) {
        outState.putInt(KEY_CURRENT_PAGE, currentPage)
        super.onSaveInstanceState(outState)
    }

    override fun onDestroyView() {
        binding.onboardingPager.clearOnScrollListeners()
        snapHelper?.attachToRecyclerView(null)
        binding.onboardingPager.adapter = null
        snapHelper = null
        backCallback = null
        _binding = null
        super.onDestroyView()
    }

    private fun setupPager() {
        val layoutManager = LinearLayoutManager(
            requireContext(),
            RecyclerView.HORIZONTAL,
            false
        )
        binding.onboardingPager.layoutManager = layoutManager
        binding.onboardingPager.adapter = OnboardingPagerAdapter(pages)
        binding.onboardingPager.itemAnimator = null
        binding.onboardingPager.setHasFixedSize(true)

        val snap = PagerSnapHelper()
        snap.attachToRecyclerView(binding.onboardingPager)
        snapHelper = snap
        binding.onboardingPager.scrollToPosition(currentPage)

        binding.onboardingPager.addOnScrollListener(object : RecyclerView.OnScrollListener() {
            override fun onScrollStateChanged(recyclerView: RecyclerView, newState: Int) {
                if (newState != RecyclerView.SCROLL_STATE_IDLE) return
                val snapView = snapHelper?.findSnapView(recyclerView.layoutManager)
                val position = snapView
                    ?.let { recyclerView.getChildAdapterPosition(it) }
                    ?: RecyclerView.NO_POSITION
                if (position in pages.indices && position != currentPage) {
                    currentPage = position
                    // A manual swipe has already revealed the page; animate the
                    // accent/indicator and start ambient loops without making the
                    // copy blink out for a second entrance.
                    updatePageUi(animate = true, playEntrance = false)
                    logPageViewed(position)
                }
            }
        })
    }

    private fun setupStepIndicator() {
        val labels = pages.map { getString(it.tagRes) }
        binding.stepIndicator.configure(pages.size, labels) { index ->
            showPage(index)
        }
    }

    private fun setupActions() {
        binding.btnSkip.setOnClickListener {
            logEvent("onboarding_skip_to_sign_in")
            showPage(pages.lastIndex)
        }
        binding.btnBack.setOnClickListener { showPage(currentPage - 1) }
        binding.btnNext.setOnClickListener { showPage(currentPage + 1) }
        binding.btnGoogleSignIn.setOnClickListener { startGoogleSignIn() }
        binding.btnMaybeLater.setOnClickListener { continueAsGuest() }
        ViewCompat.setAccessibilityLiveRegion(
            binding.btnGoogleSignIn,
            ViewCompat.ACCESSIBILITY_LIVE_REGION_POLITE
        )
    }

    private fun setupLegalText() {
        val linkColor = MaterialColors.getColor(
            binding.textLegal,
            com.google.android.material.R.attr.colorPrimary
        )
        val builder = SpannableStringBuilder()
        builder.append(getString(R.string.onboarding_legal_prefix))
        builder.appendLink(
            label = getString(R.string.onboarding_terms),
            url = AppLinks.TERMS_URL,
            color = linkColor
        )
        builder.append(' ')
        builder.append(getString(R.string.onboarding_legal_and))
        builder.append(' ')
        builder.appendLink(
            label = getString(R.string.onboarding_privacy_policy),
            url = AppLinks.PRIVACY_POLICY_URL,
            color = linkColor
        )
        binding.textLegal.text = builder
        binding.textLegal.movementMethod = LinkMovementMethod.getInstance()
        binding.textLegal.highlightColor = Color.TRANSPARENT
    }

    private fun SpannableStringBuilder.appendLink(label: String, url: String, color: Int) {
        val start = length
        append(label)
        val end = length
        setSpan(
            object : ClickableSpan() {
                override fun onClick(widget: View) {
                    openExternalUrl(url)
                }

                override fun updateDrawState(ds: TextPaint) {
                    ds.color = color
                    ds.setUnderlineText(true)
                }
            },
            start,
            end,
            Spanned.SPAN_EXCLUSIVE_EXCLUSIVE
        )
    }

    private fun setupBackNavigation() {
        val callback = object : OnBackPressedCallback(false) {
            override fun handleOnBackPressed() {
                if (currentPage > 0) {
                    showPage(currentPage - 1)
                }
            }
        }
        backCallback = callback
        requireActivity().onBackPressedDispatcher.addCallback(viewLifecycleOwner, callback)
    }

    private fun observeAuthState() {
        viewLifecycleOwner.lifecycleScope.launch {
            viewLifecycleOwner.repeatOnLifecycle(Lifecycle.State.STARTED) {
                launch {
                    viewModel.isLoading.collect {
                        updateAuthLoadingUi()
                    }
                }
                launch {
                    viewModel.errorMessage.collect { error ->
                        if (error.isNullOrBlank()) {
                            lastShownError = null
                        } else if (error != lastShownError) {
                            lastShownError = error
                            showMessage(error)
                        }
                    }
                }
                launch {
                    viewModel.infoMessage.collect { message ->
                        showMessage(message)
                    }
                }
                launch {
                    settingsViewModel.isLoggedIn.collect { loggedIn ->
                        if (loggedIn == true) {
                            logEvent("onboarding_signed_in")
                            navigateToDashboard()
                        }
                    }
                }
            }
        }
    }

    private fun updatePageUi(animate: Boolean = true, playEntrance: Boolean = animate) {
        val page = pages[currentPage]
        val accent = ContextCompat.getColor(requireContext(), page.accentColorRes)
        val onAccent = ContextCompat.getColor(requireContext(), page.onAccentColorRes)
        val motion = animate && OnboardingMotion.animationsEnabled()

        binding.onboardingBackdrop.setAccentColor(accent, motion)
        binding.stepIndicator.setState(currentPage, accent, animate = motion)
        (binding.onboardingPager.adapter as? OnboardingPagerAdapter)
            ?.setActivePage(currentPage, motion, motion && playEntrance)

        // Carry the slide accent onto the primary call to action, using the
        // paired foreground colour so both modes stay above AA contrast.
        val accentFill = ColorStateList.valueOf(accent)
        binding.btnNext.backgroundTintList = accentFill
        binding.btnNext.setTextColor(onAccent)
        binding.btnNext.iconTint = ColorStateList.valueOf(onAccent)
        binding.btnGoogleSignIn.backgroundTintList = accentFill
        binding.btnGoogleSignIn.setTextColor(onAccent)

        val isFinalPage = currentPage == pages.lastIndex
        binding.btnSkip.isVisible = !isFinalPage
        binding.stepActions.isVisible = !isFinalPage
        binding.finalActions.isVisible = isFinalPage
        binding.btnBack.isVisible = currentPage > 0
        backCallback?.isEnabled = currentPage > 0
        updateAuthLoadingUi()
    }

    private fun updateAuthLoadingUi() {
        val b = _binding ?: return
        val loading = isAuthBusy()
        // Keep controls enabled so their labels stay readable; actions guard on
        // isAuthBusy() while a sign-in is in flight.
        b.btnGoogleSignIn.text = getString(
            if (loading) R.string.onboarding_signing_in else R.string.auth_google_signin
        )
        if (loading) {
            b.btnGoogleSignIn.icon = null
        } else {
            b.btnGoogleSignIn.setIconResource(R.drawable.ic_google_logo_badge)
        }
        b.btnGoogleSignIn.iconTint = null
    }

    private fun showPage(index: Int, animate: Boolean = true) {
        val target = index.coerceIn(0, pages.lastIndex)
        val pager = binding.onboardingPager
        if (target == currentPage && pager.scrollState == RecyclerView.SCROLL_STATE_IDLE) return
        val motion = animate && OnboardingMotion.animationsEnabled()
        currentPage = target
        updatePageUi(motion)
        logPageViewed(target)
        if (motion) {
            pager.smoothScrollToPosition(target)
        } else {
            pager.scrollToPosition(target)
        }
    }

    private fun startGoogleSignIn() {
        if (isAuthBusy()) return
        val serverClientId = runCatching { getString(R.string.default_web_client_id) }.getOrNull()
        if (serverClientId.isNullOrBlank()) {
            showMessage(getString(R.string.onboarding_google_not_configured))
            return
        }

        googleSignInInProgress = true
        updateAuthLoadingUi()
        logEvent("onboarding_google_sign_in_started")

        viewLifecycleOwner.lifecycleScope.launch {
            var handedOffToViewModel = false
            try {
                when (
                    val result = GoogleSignInHelper.signIn(
                        requireActivity(),
                        credentialManager,
                        serverClientId
                    )
                ) {
                    is GoogleSignInHelper.Result.NativeToken -> {
                        handedOffToViewModel = true
                        googleSignInInProgress = false
                        viewModel.authenticateWithGoogleIdToken(result.idToken, result.rawNonce)
                    }

                    GoogleSignInHelper.Result.WebSignedIn,
                    GoogleSignInHelper.Result.Canceled -> Unit

                    is GoogleSignInHelper.Result.Failed -> {
                        val message = result.error.localizedMessage
                            ?.takeIf { it.isNotBlank() }
                            ?: getString(R.string.onboarding_google_failed)
                        showMessage(message)
                        logEvent("onboarding_google_sign_in_failed")
                    }
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                val message = e.localizedMessage
                    ?.takeIf { it.isNotBlank() }
                    ?: getString(R.string.onboarding_google_failed)
                showMessage(message)
                logEvent("onboarding_google_sign_in_failed")
            } finally {
                if (!handedOffToViewModel) {
                    googleSignInInProgress = false
                }
                updateAuthLoadingUi()
            }
        }
    }

    private fun continueAsGuest() {
        if (isAuthBusy()) return
        logEvent("onboarding_guest_selected")
        GuestSession.enterAsGuest(requireContext())
        navigateToDashboard()
    }

    private fun navigateToDashboard() {
        if (!isAdded || navigatedToDashboard) return
        val navController = findNavController()
        if (navController.currentDestination?.id != R.id.authFragment) return
        navigatedToDashboard = true
        runCatching {
            FirebaseCrashlytics.getInstance().setCrashlyticsCollectionEnabled(true)
            FirebaseAnalytics.getInstance(requireContext()).setAnalyticsCollectionEnabled(true)
        }
        navController.navigate(R.id.action_auth_to_dashboard)
    }

    private fun isAuthBusy(): Boolean =
        googleSignInInProgress || viewModel.isLoading.value

    private fun openExternalUrl(url: String) {
        try {
            startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)))
        } catch (_: Exception) {
            showMessage(getString(R.string.onboarding_link_failed))
        }
    }

    private fun showMessage(message: String) {
        if (message.isBlank() || _binding == null) return
        Snackbar.make(binding.onboardingRoot, message, Snackbar.LENGTH_LONG)
            .setAnchorView(binding.bottomActionsContainer)
            .show()
    }

    private fun logPageViewed(index: Int) {
        if (!viewedPages.add(index)) return
        val params = Bundle().apply { putInt("page", index + 1) }
        logEvent("onboarding_page_viewed", params)
    }

    private fun logEvent(name: String, params: Bundle? = null) {
        val context = context ?: return
        runCatching {
            if (FirebaseApp.getApps(context).isNotEmpty()) {
                FirebaseAnalytics.getInstance(context)
                    .logEvent(name, params ?: Bundle())
            }
        }
    }

    private companion object {
        const val KEY_CURRENT_PAGE = "onboarding_current_page"
    }
}
