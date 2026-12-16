package com.tool.decluttr.presentation.screens.specificapps

import android.os.Bundle
import android.view.View
import android.view.ViewGroup
import android.widget.Button
import android.widget.CheckBox
import android.widget.ImageButton
import android.widget.ImageView
import android.widget.TextView
import android.widget.Toast
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.updateLayoutParams
import androidx.core.view.updatePadding
import androidx.credentials.CredentialManager
import androidx.fragment.app.Fragment
import androidx.fragment.app.activityViewModels
import androidx.fragment.app.viewModels
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import androidx.navigation.fragment.findNavController
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.google.android.material.chip.ChipGroup
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import com.tool.decluttr.R
import com.tool.decluttr.domain.model.ArchiveQuotaResult
import com.tool.decluttr.presentation.screens.auth.AuthViewModel
import com.tool.decluttr.presentation.screens.auth.GoogleSignInHelper
import com.tool.decluttr.presentation.screens.billing.PaywallBottomSheet
import com.tool.decluttr.presentation.screens.dashboard.AppListItem
import com.tool.decluttr.presentation.screens.dashboard.DashboardViewModel
import com.tool.decluttr.presentation.screens.dashboard.DiscoveryAppsAdapter
import com.tool.decluttr.presentation.screens.dashboard.SortOption
import com.tool.decluttr.presentation.util.FastScrollThumb
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.launch
import java.util.Locale

/**
 * Full-screen list for a single discovery category (Rarely Used Apps or Large Apps).
 *
 * Mirrors the Wishlist page: its own back-button header, no app bar, no settings
 * button and no bottom navigation. Batch actions are handed back to Discover through
 * [DashboardViewModel.pendingBatchAction] so the existing uninstall overlay and
 * post-archive review dialog continue to run on the Dashboard destination.
 */
@AndroidEntryPoint
class SpecificAppsFragment : Fragment(R.layout.fragment_specific_app_list) {

    companion object {
        const val ARG_MODE = "mode"
        const val MODE_RARELY_USED = "rarely_used"
        const val MODE_LARGE_APPS = "large_apps"
        private const val SELECTION_LIST_CLEARANCE_DP = 120
    }

    private val viewModel: DashboardViewModel by activityViewModels()
    private val authViewModel: AuthViewModel by viewModels()

    private val mode: String
        get() = arguments?.getString(ARG_MODE) ?: MODE_RARELY_USED
    private val isLargeApps: Boolean
        get() = mode == MODE_LARGE_APPS

    private var selectedApps = emptySet<String>()
    private var sortOption = SortOption.NAME
    private var pendingArchiveAfterLogin = false
    private var systemBottomInset = 0

    private lateinit var adapter: DiscoveryAppsAdapter
    private lateinit var recyclerView: RecyclerView
    private lateinit var sortRow: View
    private lateinit var sortChips: ChipGroup
    private lateinit var selectAllCheckbox: CheckBox
    private lateinit var selectAllLabel: TextView
    private lateinit var selectionInfo: TextView
    private lateinit var deselectAllCheckbox: CheckBox
    private lateinit var actionContainer: View
    private lateinit var btnUninstallOnly: Button
    private lateinit var btnArchive: Button
    private lateinit var emptyState: View
    private lateinit var progressLoading: View
    private var fastScrollThumb: FastScrollThumb? = null

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        ViewCompat.setOnApplyWindowInsetsListener(view) { v, insets ->
            val systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            v.setPadding(
                v.paddingLeft,
                systemBars.top,
                v.paddingRight,
                v.paddingBottom
            )
            insets
        }

        val btnBack = view.findViewById<ImageButton>(R.id.btn_back)
        val title = view.findViewById<TextView>(R.id.tv_title)
        sortRow = view.findViewById(R.id.sort_row)
        sortChips = view.findViewById(R.id.sort_chip_group)
        selectAllCheckbox = view.findViewById(R.id.select_all_checkbox)
        selectAllLabel = view.findViewById(R.id.select_all_label)
        recyclerView = view.findViewById(R.id.specific_recycler_view)
        emptyState = view.findViewById(R.id.empty_state_container)
        progressLoading = view.findViewById(R.id.progress_loading)
        selectionInfo = view.findViewById(R.id.selection_info_title)
        deselectAllCheckbox = view.findViewById(R.id.selection_deselect_all_checkbox)
        actionContainer = view.findViewById(R.id.action_buttons_container)
        btnUninstallOnly = view.findViewById(R.id.btn_uninstall_only)
        btnArchive = view.findViewById(R.id.btn_archive_uninstall)

        title.text = if (isLargeApps) "Large Apps (>100MB)" else "Rarely Used Apps"
        view.findViewById<ImageView>(R.id.iv_empty_icon)?.setImageResource(
            if (isLargeApps) R.drawable.ic_storage_outlined else R.drawable.ic_archive_outlined
        )

        ViewCompat.setOnApplyWindowInsetsListener(recyclerView) { v, insets ->
            val systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            systemBottomInset = systemBars.bottom
            v.updatePadding(bottom = systemBottomInset + listBottomPadding())
            (v as RecyclerView).clipToPadding = false
            insets
        }

        ViewCompat.setOnApplyWindowInsetsListener(actionContainer) { v, insets ->
            val systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            val baseMargin = resources.getDimensionPixelSize(R.dimen.ds_space_12)
            v.updateLayoutParams<ViewGroup.MarginLayoutParams> {
                bottomMargin = baseMargin + systemBars.bottom
            }
            insets
        }

        btnBack.setOnClickListener { findNavController().navigateUp() }
        btnUninstallOnly.setOnClickListener { executeBatchUninstallOnly() }
        btnArchive.setOnClickListener { executeBatchArchive() }
        deselectAllCheckbox.setOnClickListener {
            selectedApps = emptySet()
            updateUI()
        }

        sortChips.setOnCheckedStateChangeListener { _, checkedIds ->
            if (checkedIds.isEmpty()) return@setOnCheckedStateChangeListener
            sortOption = when (checkedIds.first()) {
                R.id.chip_sort_size -> SortOption.SIZE
                R.id.chip_sort_last_used -> SortOption.LAST_USED
                else -> SortOption.NAME
            }
            updateUI()
        }

        adapter = DiscoveryAppsAdapter(
            onToggle = { packageId ->
                selectedApps = if (packageId in selectedApps) {
                    selectedApps - packageId
                } else {
                    selectedApps + packageId
                }
                updateUI()
            }
        )
        recyclerView.layoutManager = LinearLayoutManager(requireContext())
        recyclerView.adapter = adapter
        recyclerView.setHasFixedSize(true)

        view.findViewById<View>(R.id.fast_scroll_thumb_specific)?.let { thumb ->
            fastScrollThumb = FastScrollThumb(recyclerView, thumb)
        }

        observeViewModel()
    }

    override fun onDestroyView() {
        fastScrollThumb?.detach()
        fastScrollThumb = null
        super.onDestroyView()
    }

    private fun observeViewModel() {
        viewLifecycleOwner.lifecycleScope.launch {
            viewLifecycleOwner.repeatOnLifecycle(Lifecycle.State.STARTED) {
                launch { viewModel.allInstalledApps.collect { updateUI() } }
                launch { viewModel.unusedApps.collect { updateUI() } }
                launch { viewModel.largeApps.collect { updateUI() } }
                launch { viewModel.archivedApps.collect { updateUI() } }
                launch {
                    viewModel.isLoadingDiscovery.collect { loading ->
                        progressLoading.visibility =
                            if (loading || viewModel.isPreparingAllApps.value) View.VISIBLE else View.GONE
                        if (loading) {
                            recyclerView.visibility = View.GONE
                            emptyState.visibility = View.GONE
                            sortRow.visibility = View.GONE
                        } else {
                            updateUI()
                        }
                    }
                }
                launch {
                    viewModel.isPreparingAllApps.collect { prep ->
                        progressLoading.visibility =
                            if (prep || viewModel.isLoadingDiscovery.value) View.VISIBLE else View.GONE
                    }
                }
                launch {
                    viewModel.isLoggedIn.collect { loggedIn ->
                        if (loggedIn == true) {
                            if (pendingArchiveAfterLogin) {
                                pendingArchiveAfterLogin = false
                                if (selectedApps.isNotEmpty()) {
                                    executeBatchArchive()
                                }
                            }
                        } else {
                            pendingArchiveAfterLogin = false
                        }
                    }
                }
                launch {
                    authViewModel.errorMessage.collect { message ->
                        if (!message.isNullOrBlank() && pendingArchiveAfterLogin) {
                            pendingArchiveAfterLogin = false
                            Toast.makeText(requireContext(), message, Toast.LENGTH_LONG).show()
                        }
                    }
                }
            }
        }
    }

    private fun updateUI() {
        if (viewModel.isLoadingDiscovery.value) return

        val archivedIds = viewModel.archivedApps.value.map { it.packageId }.toSet()
        val appList = if (isLargeApps) {
            viewModel.largeApps.value.filterNot { it.packageId in archivedIds }
        } else {
            viewModel.unusedApps.value.filterNot { it.packageId in archivedIds }
        }

        val sortedList = when (sortOption) {
            SortOption.NAME -> appList.sortedBy { it.name.lowercase() }
            SortOption.SIZE -> appList.sortedByDescending { it.apkSizeBytes }
            SortOption.LAST_USED -> appList.sortedBy { it.lastTimeUsed }
        }

        val visibleIds = sortedList.map { it.packageId }.toSet()
        if (selectedApps.any { it !in visibleIds }) {
            selectedApps = selectedApps.filterTo(mutableSetOf()) { it in visibleIds }
        }

        selectAllCheckbox.setOnCheckedChangeListener(null)
        val allSelected = sortedList.isNotEmpty() && sortedList.all { it.packageId in selectedApps }
        selectAllCheckbox.isChecked = allSelected
        selectAllCheckbox.isEnabled = sortedList.isNotEmpty()
        selectAllLabel.text = if (allSelected) "Deselect all" else "Select all"
        selectAllCheckbox.setOnCheckedChangeListener { _, checked ->
            selectedApps = if (checked) selectedApps + visibleIds else selectedApps - visibleIds
            updateUI()
        }

        if (selectedApps.isNotEmpty()) {
            val selectedSize = sortedList
                .filter { it.packageId in selectedApps }
                .sumOf { it.apkSizeBytes }
            selectionInfo.visibility = View.VISIBLE
            selectionInfo.text = "${selectedApps.size} of ${sortedList.size} · ${bytesToMB(selectedSize)} MB"
            deselectAllCheckbox.isChecked = true
            actionContainer.visibility = View.VISIBLE
        } else {
            selectionInfo.visibility = View.GONE
            actionContainer.visibility = View.GONE
        }
        updateRecyclerBottomPadding()

        sortRow.visibility = if (sortedList.isEmpty()) View.GONE else View.VISIBLE
        if (sortedList.isEmpty()) {
            emptyState.visibility = View.VISIBLE
            recyclerView.visibility = View.GONE
        } else {
            emptyState.visibility = View.GONE
            recyclerView.visibility = View.VISIBLE
            adapter.submitList(sortedList.map { app ->
                AppListItem(app, app.packageId in selectedApps, null)
            })
        }
    }

    private fun listBottomPadding(): Int {
        return if (selectedApps.isNotEmpty()) {
            (SELECTION_LIST_CLEARANCE_DP * resources.displayMetrics.density).toInt()
        } else {
            resources.getDimensionPixelSize(R.dimen.ds_space_24)
        }
    }

    private fun updateRecyclerBottomPadding() {
        recyclerView.updatePadding(bottom = systemBottomInset + listBottomPadding())
    }

    private fun executeBatchUninstallOnly() {
        val ids = selectedApps.toSet()
        if (ids.isEmpty()) return
        selectedApps = emptySet()
        viewModel.requestBatchUninstall(ids)
        findNavController().navigateUp()
    }

    private fun executeBatchArchive() {
        if (viewModel.isLoggedIn.value != true) {
            showLoginPrompt()
            return
        }
        val ids = selectedApps.toSet()
        if (ids.isEmpty()) return

        val selectedAppsInfo = viewModel.allInstalledApps.value.filter { it.packageId in ids }
        val sideloadedIds = selectedAppsInfo
            .filter { !it.isPlayStoreInstalled }
            .map { it.packageId }
            .toSet()

        val continueArchiveFlow = {
            selectedApps = emptySet()
            viewModel.requestBatchArchive(
                packageIds = ids,
                archiveEligiblePackageIds = ids - sideloadedIds
            )
            findNavController().navigateUp()
        }

        viewLifecycleOwner.lifecycleScope.launch {
            val quota = viewModel.checkArchiveQuota((ids - sideloadedIds).size)
            if (quota is ArchiveQuotaResult.Blocked) {
                showPaywall(quota)
                return@launch
            }

            if (sideloadedIds.isNotEmpty()) {
                MaterialAlertDialogBuilder(requireContext())
                    .setTitle("Sideloaded Apps Detected")
                    .setMessage(
                        "Some selected apps are sideloaded and cannot be archived. " +
                            "They will be uninstalled only. Continue?"
                    )
                    .setNegativeButton("Cancel", null)
                    .setPositiveButton("Continue") { _, _ -> continueArchiveFlow() }
                    .show()
            } else {
                continueArchiveFlow()
            }
        }
    }

    private fun showPaywall(quota: ArchiveQuotaResult.Blocked) {
        val tag = "PaywallBottomSheet"
        if (parentFragmentManager.findFragmentByTag(tag) != null) return
        PaywallBottomSheet.newInstance(
            reason = "archive_limit_reached",
            used = quota.used,
            limit = quota.limit
        ).show(parentFragmentManager, tag)
    }

    private fun showLoginPrompt() {
        MaterialAlertDialogBuilder(requireContext())
            .setTitle(getString(R.string.login_required_title))
            .setMessage(getString(R.string.login_required_message))
            .setPositiveButton(getString(R.string.login_required_positive)) { _, _ ->
                pendingArchiveAfterLogin = true
                startGoogleSignIn()
            }
            .setNegativeButton(getString(R.string.login_required_negative)) { _, _ ->
                pendingArchiveAfterLogin = false
            }
            .setOnCancelListener { pendingArchiveAfterLogin = false }
            .show()
    }

    private fun startGoogleSignIn() {
        val credentialManager = CredentialManager.create(requireContext())
        val serverClientId = runCatching { getString(R.string.default_web_client_id) }.getOrNull()
        if (serverClientId.isNullOrBlank()) {
            Toast.makeText(
                requireContext(),
                "Google Sign-In is not configured for this build.",
                Toast.LENGTH_LONG
            ).show()
            return
        }
        viewLifecycleOwner.lifecycleScope.launch {
            try {
                when (val result = GoogleSignInHelper.signIn(requireActivity(), credentialManager, serverClientId)) {
                    is GoogleSignInHelper.Result.NativeToken -> {
                        // Firebase exchange happens in the ViewModel; the isLoggedIn
                        // observer resumes the pending archive once it completes.
                        authViewModel.authenticateWithGoogleIdToken(result.idToken, result.rawNonce)
                    }
                    GoogleSignInHelper.Result.WebSignedIn -> Unit
                    GoogleSignInHelper.Result.Canceled -> {
                        pendingArchiveAfterLogin = false
                    }
                    is GoogleSignInHelper.Result.Failed -> {
                        pendingArchiveAfterLogin = false
                        Toast.makeText(
                            requireContext(),
                            result.error.localizedMessage ?: "Google Sign-In failed.",
                            Toast.LENGTH_LONG
                        ).show()
                    }
                }
            } catch (e: Exception) {
                pendingArchiveAfterLogin = false
                Toast.makeText(
                    requireContext(),
                    e.localizedMessage ?: "Google Sign-In failed.",
                    Toast.LENGTH_LONG
                ).show()
            }
        }
    }

    private fun bytesToMB(bytes: Long): String {
        val mb = bytes / (1024.0 * 1024.0)
        return if (mb < 1.0) String.format(Locale.US, "%.1f", mb)
        else String.format(Locale.US, "%.0f", mb)
    }
}
