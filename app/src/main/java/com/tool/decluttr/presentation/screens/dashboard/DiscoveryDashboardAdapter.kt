package com.tool.decluttr.presentation.screens.dashboard

import android.animation.ValueAnimator
import android.text.Editable
import android.text.TextWatcher
import android.text.format.DateUtils
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.view.animation.DecelerateInterpolator
import android.widget.CheckBox
import android.widget.EditText
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextView
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import coil.load
import com.tool.decluttr.R
import com.tool.decluttr.domain.usecase.GetInstalledAppsUseCase
import com.tool.decluttr.presentation.util.AppIconModel
import com.google.android.material.button.MaterialButton
import com.google.android.material.card.MaterialCardView
import java.util.Locale
import kotlin.math.abs
import kotlin.math.roundToInt

enum class DiscoveryViewState {
    DASHBOARD,
    RARELY_USED,
    LARGE_APPS,
    ALL_APPS
}

enum class SortOption {
    NAME,
    SIZE,
    LAST_USED
}

sealed class DashboardItem {
    data class StorageMeter(
        val estimatedFreedBytes: Long,
        val totalSizeBytes: Long,
        val candidateAppsCount: Int,
        val usesUsageSignal: Boolean,
        val savedBytes: Long = 0L,
        val archivedAppsCount: Int = 0
    ) : DashboardItem()

    data class PermissionWarning(val dummy: Boolean = true) : DashboardItem()

    data class SmartCard(
        val iconRes: Int,
        val title: String,
        val description: String,
        val viewState: DiscoveryViewState
    ) : DashboardItem()

    data class AllAppsHeader(val isSearchActive: Boolean) : DashboardItem()

    data class SearchBar(val query: String) : DashboardItem()

    data class AppItem(
        val info: GetInstalledAppsUseCase.InstalledAppInfo,
        val isSelected: Boolean
    ) : DashboardItem()
}

class DashboardItemDiffCallback : DiffUtil.ItemCallback<DashboardItem>() {
    override fun areItemsTheSame(oldItem: DashboardItem, newItem: DashboardItem): Boolean {
        return when {
            oldItem is DashboardItem.StorageMeter && newItem is DashboardItem.StorageMeter -> true
            oldItem is DashboardItem.PermissionWarning && newItem is DashboardItem.PermissionWarning -> true
            oldItem is DashboardItem.SmartCard && newItem is DashboardItem.SmartCard ->
                oldItem.viewState == newItem.viewState
            oldItem is DashboardItem.AllAppsHeader && newItem is DashboardItem.AllAppsHeader -> true
            oldItem is DashboardItem.SearchBar && newItem is DashboardItem.SearchBar -> true
            oldItem is DashboardItem.AppItem && newItem is DashboardItem.AppItem ->
                oldItem.info.packageId == newItem.info.packageId
            else -> false
        }
    }

    override fun areContentsTheSame(oldItem: DashboardItem, newItem: DashboardItem): Boolean {
        return oldItem == newItem
    }

    override fun getChangePayload(oldItem: DashboardItem, newItem: DashboardItem): Any? {
        if (oldItem is DashboardItem.AppItem && newItem is DashboardItem.AppItem) {
            if (oldItem.info == newItem.info && oldItem.isSelected != newItem.isSelected) {
                return "SELECTION_CHANGED"
            }
        }
        return null
    }
}

class DiscoveryDashboardAdapter(
    private val onNavigateToList: (DiscoveryViewState) -> Unit,
    private val onRequestPermission: () -> Unit,
    private val onToggleApp: (String) -> Unit,
    private val onSearchToggle: () -> Unit,
    private val onSearchQueryChange: (String) -> Unit
) : ListAdapter<DashboardItem, RecyclerView.ViewHolder>(DashboardItemDiffCallback()) {

    companion object {
        private const val VIEW_TYPE_STORAGE_METER = 0
        private const val VIEW_TYPE_PERMISSION_WARNING = 1
        private const val VIEW_TYPE_SMART_CARD = 2
        private const val VIEW_TYPE_ALL_APPS_HEADER = 3
        private const val VIEW_TYPE_SEARCH_BAR = 4
        private const val VIEW_TYPE_APP_ITEM = 5
    }

    override fun getItemViewType(position: Int): Int {
        return when (getItem(position)) {
            is DashboardItem.StorageMeter -> VIEW_TYPE_STORAGE_METER
            is DashboardItem.PermissionWarning -> VIEW_TYPE_PERMISSION_WARNING
            is DashboardItem.SmartCard -> VIEW_TYPE_SMART_CARD
            is DashboardItem.AllAppsHeader -> VIEW_TYPE_ALL_APPS_HEADER
            is DashboardItem.SearchBar -> VIEW_TYPE_SEARCH_BAR
            is DashboardItem.AppItem -> VIEW_TYPE_APP_ITEM
        }
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): RecyclerView.ViewHolder {
        val inflater = LayoutInflater.from(parent.context)
        return when (viewType) {
            VIEW_TYPE_STORAGE_METER -> StorageMeterViewHolder(
                inflater.inflate(R.layout.item_storage_meter, parent, false)
            )
            VIEW_TYPE_PERMISSION_WARNING -> PermissionWarningViewHolder(
                inflater.inflate(R.layout.item_permission_warning, parent, false)
            )
            VIEW_TYPE_SMART_CARD -> SmartCardViewHolder(
                inflater.inflate(R.layout.item_smart_card, parent, false)
            )
            VIEW_TYPE_ALL_APPS_HEADER -> AllAppsHeaderViewHolder(
                inflater.inflate(R.layout.item_all_apps_header, parent, false)
            )
            VIEW_TYPE_SEARCH_BAR -> SearchBarViewHolder(
                inflater.inflate(R.layout.item_search_bar, parent, false)
            )
            VIEW_TYPE_APP_ITEM -> AppItemViewHolder(
                inflater.inflate(R.layout.item_discovery_app, parent, false)
            )
            else -> throw IllegalArgumentException("Unknown view type: $viewType")
        }
    }

    override fun onBindViewHolder(holder: RecyclerView.ViewHolder, position: Int) {
        when (val item = getItem(position)) {
            is DashboardItem.StorageMeter -> (holder as StorageMeterViewHolder).bind(item)
            is DashboardItem.PermissionWarning -> (holder as PermissionWarningViewHolder).bind()
            is DashboardItem.SmartCard -> (holder as SmartCardViewHolder).bind(item)
            is DashboardItem.AllAppsHeader -> (holder as AllAppsHeaderViewHolder).bind(item)
            is DashboardItem.SearchBar -> (holder as SearchBarViewHolder).bind(item)
            is DashboardItem.AppItem -> (holder as AppItemViewHolder).bind(item)
        }
    }

    override fun onBindViewHolder(holder: RecyclerView.ViewHolder, position: Int, payloads: MutableList<Any>) {
        if (payloads.isNotEmpty() && holder is AppItemViewHolder) {
            val item = getItem(position) as? DashboardItem.AppItem ?: return
            holder.bindSelection(item.isSelected)
        } else {
            super.onBindViewHolder(holder, position, payloads)
        }
    }

    override fun onViewRecycled(holder: RecyclerView.ViewHolder) {
        if (holder is StorageMeterViewHolder) holder.cancelAnimation()
        super.onViewRecycled(holder)
    }

    inner class StorageMeterViewHolder(view: View) : RecyclerView.ViewHolder(view) {
        private val storageIcon: ImageView = view.findViewById(R.id.storage_icon)
        private val storageAction: ImageView = view.findViewById(R.id.storage_action)
        private val storageSubtitle: TextView = view.findViewById(R.id.storage_subtitle)
        private val storageValue: TextView = view.findViewById(R.id.storage_value)
        private val storageTotal: TextView = view.findViewById(R.id.storage_total)
        private val storageMotivation: TextView = view.findViewById(R.id.storage_motivation)
        private val storageGauge: View = view.findViewById(R.id.storage_gauge)
        private val wasteScore: TextView = view.findViewById(R.id.waste_score)
        private val storageBar: View = view.findViewById(R.id.storage_bar)
        private val barSaved: View = view.findViewById(R.id.storage_bar_saved)
        private val barPending: View = view.findViewById(R.id.storage_bar_pending)
        private val savedRow: View = view.findViewById(R.id.storage_saved_row)
        private val savedLegend: TextView = view.findViewById(R.id.storage_saved_legend)

        private var savedShare = 0f
        private var barAnimator: ValueAnimator? = null

        fun bind(item: DashboardItem.StorageMeter) {
            val context = itemView.context
            val resources = context.resources
            val hasCandidates = item.candidateAppsCount > 0
            val permissionMissing = !item.usesUsageSignal
            val hasSaved = item.archivedAppsCount > 0

            val exactValue = formatStorageSize(item.estimatedFreedBytes)
            val valueText = when {
                permissionMissing -> context.getString(R.string.discovery_storage_value_unavailable)
                item.estimatedFreedBytes > 0L ->
                    context.getString(R.string.discovery_storage_value_approx, exactValue)
                else -> exactValue
            }
            // Progress is what archiving has already returned against what is left.
            val handledBytes = item.savedBytes.coerceAtLeast(0L) + item.estimatedFreedBytes.coerceAtLeast(0L)
            val archivedPercent = if (handledBytes > 0L) {
                ((item.savedBytes.toDouble() / handledBytes.toDouble()) * 100.0)
                    .roundToInt()
                    .coerceIn(0, 100)
            } else 0
            val scoreText = context.getString(R.string.discovery_storage_score, archivedPercent)

            storageValue.text = valueText
            storageTotal.text = context.getString(
                R.string.discovery_storage_total,
                formatStorageSize(item.totalSizeBytes)
            )
            wasteScore.text = scoreText
            storageSubtitle.text = when {
                hasCandidates -> resources.getQuantityString(
                    R.plurals.discovery_storage_subtitle_usage_only,
                    item.candidateAppsCount,
                    item.candidateAppsCount
                )
                permissionMissing ->
                    context.getString(R.string.discovery_storage_subtitle_permission_needed)
                else -> context.getString(R.string.discovery_storage_subtitle_empty)
            }

            // The gauge means something when there is space to reclaim or space already saved.
            storageGauge.visibility = if (hasCandidates || hasSaved) View.VISIBLE else View.GONE
            bindBar(item.savedBytes, item.estimatedFreedBytes)
            bindSavedRow(item, resources)

            // Clean state: swap the broom for a check so zero doesn't read as failure.
            storageIcon.setImageResource(
                if (!hasCandidates && !permissionMissing) R.drawable.ic_check_circle
                else R.drawable.ic_broom
            )

            storageMotivation.text = context.getString(R.string.discovery_storage_trust_line)

            // Actionable only when there is somewhere to go; the chevron follows.
            val actionable = hasCandidates || permissionMissing
            storageAction.visibility = if (actionable) View.VISIBLE else View.GONE
            itemView.isClickable = actionable
            itemView.isFocusable = actionable
            itemView.setOnClickListener(
                when {
                    hasCandidates -> View.OnClickListener {
                        onNavigateToList(DiscoveryViewState.RARELY_USED)
                    }
                    permissionMissing -> View.OnClickListener { onRequestPermission() }
                    else -> null
                }
            )

            val spokenBase = when {
                hasCandidates -> resources.getQuantityString(
                    R.plurals.discovery_storage_a11y,
                    item.candidateAppsCount,
                    exactValue,
                    scoreText,
                    item.candidateAppsCount
                )
                permissionMissing ->
                    context.getString(R.string.discovery_storage_a11y_permission_needed)
                else -> context.getString(R.string.discovery_storage_a11y_clean)
            }
            val spokenSaved = if (hasSaved && item.savedBytes > 0L) {
                resources.getQuantityString(
                    R.plurals.discovery_storage_a11y_saved,
                    item.archivedAppsCount,
                    item.archivedAppsCount,
                    formatStorageSize(item.savedBytes)
                )
            } else null
            itemView.contentDescription =
                if (spokenSaved != null) "$spokenBase $spokenSaved" else spokenBase
        }

        /**
         * One gauge, two segments: the share of the storage work archiving has already
         * returned, and the share the estimate says is still reclaimable.
         */
        private fun bindBar(savedBytes: Long, pendingBytes: Long) {
            val saved = savedBytes.coerceAtLeast(0L)
            val pending = pendingBytes.coerceAtLeast(0L)
            val total = (saved + pending).toFloat()
            val target = if (total <= 0f) 0f else (saved.toDouble() / total.toDouble()).toFloat()

            barAnimator?.cancel()
            if (abs(target - savedShare) < 0.001f) {
                layoutBar(target)
                return
            }
            barAnimator = ValueAnimator.ofFloat(savedShare, target).apply {
                duration = 420L
                interpolator = DecelerateInterpolator()
                addUpdateListener { layoutBar(it.animatedValue as Float) }
                start()
            }
        }

        private fun layoutBar(share: Float) {
            savedShare = share.coerceIn(0f, 1f)
            barSaved.visibility = if (savedShare > 0.001f) View.VISIBLE else View.GONE
            barPending.visibility = if (savedShare < 0.999f) View.VISIBLE else View.GONE
            (barSaved.layoutParams as LinearLayout.LayoutParams).weight =
                savedShare.coerceAtLeast(0f)
            (barPending.layoutParams as LinearLayout.LayoutParams).weight =
                (1f - savedShare).coerceAtLeast(0f)
            storageBar.requestLayout()
        }

        private fun bindSavedRow(
            item: DashboardItem.StorageMeter,
            resources: android.content.res.Resources
        ) {
            val hasSaved = item.archivedAppsCount > 0
            savedRow.visibility = if (hasSaved) View.VISIBLE else View.GONE
            if (!hasSaved) return

            val savedBytes = item.savedBytes.coerceAtLeast(0L)
            savedLegend.text = if (savedBytes > 0L) {
                resources.getQuantityString(
                    R.plurals.discovery_storage_saved_legend,
                    item.archivedAppsCount,
                    item.archivedAppsCount,
                    formatStorageSize(savedBytes)
                )
            } else {
                resources.getQuantityString(
                    R.plurals.discovery_storage_saved_count,
                    item.archivedAppsCount,
                    item.archivedAppsCount
                )
            }
        }

        fun cancelAnimation() {
            barAnimator?.cancel()
            barAnimator = null
        }
    }

    inner class PermissionWarningViewHolder(view: View) : RecyclerView.ViewHolder(view) {
        private val button: MaterialButton = view.findViewById(R.id.grant_permission_button)

        init {
            button.setOnClickListener { onRequestPermission() }
        }

        fun bind() {
            // Nothing to bind
        }
    }

    inner class SmartCardViewHolder(view: View) : RecyclerView.ViewHolder(view) {
        private val icon: ImageView = view.findViewById(R.id.card_icon)
        private val title: TextView = view.findViewById(R.id.card_title)
        private val description: TextView = view.findViewById(R.id.card_description)
        private val cardButton: ImageView = view.findViewById(R.id.card_button)

        fun bind(item: DashboardItem.SmartCard) {
            icon.setImageResource(item.iconRes)
            title.text = item.title
            description.text = item.description

            itemView.setOnClickListener { onNavigateToList(item.viewState) }
            cardButton.setOnClickListener { onNavigateToList(item.viewState) }
        }
    }

    inner class AllAppsHeaderViewHolder(view: View) : RecyclerView.ViewHolder(view) {
        private val searchButton: ImageView = view.findViewById(R.id.search_icon)

        init {
            searchButton.setOnClickListener { onSearchToggle() }
        }

        fun bind(item: DashboardItem.AllAppsHeader) {
            searchButton.setImageResource(
                if (item.isSearchActive) R.drawable.ic_close
                else R.drawable.ic_search
            )
        }
    }

    inner class SearchBarViewHolder(view: View) : RecyclerView.ViewHolder(view) {
        private val editText: EditText = view.findViewById(R.id.search_edit_text)
        private val clearButton: ImageView = view.findViewById(R.id.clear_button)
        private var textWatcher: TextWatcher? = null

        init {
            clearButton.setOnClickListener {
                editText.setText("")
            }
        }

        fun bind(item: DashboardItem.SearchBar) {
            // Remove old watcher
            textWatcher?.let { editText.removeTextChangedListener(it) }

            // Set text if different
            if (editText.text.toString() != item.query) {
                editText.setText(item.query)
            }

            // Show/hide clear button
            clearButton.visibility = if (item.query.isEmpty()) View.GONE else View.VISIBLE

            // Add new watcher
            textWatcher = object : TextWatcher {
                override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {}
                override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {}
                override fun afterTextChanged(s: Editable?) {
                    val query = s.toString()
                    clearButton.visibility = if (query.isEmpty()) View.GONE else View.VISIBLE
                    onSearchQueryChange(query)
                }
            }
            editText.addTextChangedListener(textWatcher)

            // Request focus when first shown
            if (item.query.isEmpty()) {
                editText.requestFocus()
            }
        }
    }

    inner class AppItemViewHolder(view: View) : RecyclerView.ViewHolder(view) {
        private val cardView = view as MaterialCardView
        private val checkBox: CheckBox = view.findViewById(R.id.app_checkbox)
        private val icon: ImageView = view.findViewById(R.id.app_icon)
        private val name: TextView = view.findViewById(R.id.app_name)
        private val warningIcon: ImageView = view.findViewById(R.id.warning_icon)
        private val details: TextView = view.findViewById(R.id.app_details)

        init {
            itemView.setOnClickListener {
                if (adapterPosition != RecyclerView.NO_POSITION) {
                    val item = getItem(adapterPosition) as? DashboardItem.AppItem
                    item?.let { onToggleApp(it.info.packageId) }
                }
            }
        }

        fun bind(item: DashboardItem.AppItem) {
            val app = item.info

            name.text = app.name
            checkBox.isChecked = item.isSelected
            warningIcon.visibility = if (app.isPlayStoreInstalled) View.GONE else View.VISIBLE

            val sizeLabel = "${bytesToMB(app.apkSizeBytes)} MB"
            val now = System.currentTimeMillis()
            val timeString = if (app.lastTimeUsed > 0) {
                val daysAgo = ((now - app.lastTimeUsed) / DateUtils.DAY_IN_MILLIS).toInt()
                when {
                    daysAgo <= 0 -> "Today"
                    daysAgo == 1 -> "1 day ago"
                    else -> "$daysAgo days ago"
                }
            } else "Never used"

            details.text = "$sizeLabel • $timeString"
            
            cardView.isChecked = item.isSelected

            // Load icon
            icon.load(AppIconModel(app.packageId)) {
                memoryCacheKey(app.packageId)
                crossfade(false)
                size(96)
            }
        }

        /** Partial bind: update only the selection-related views without touching anything else. */
        fun bindSelection(isSelected: Boolean) {
            checkBox.isChecked = isSelected
            cardView.isChecked = isSelected
        }
    }

    private fun bytesToMB(bytes: Long): String {
        val mb = bytes / (1024.0 * 1024.0)
        return if (mb < 1.0) {
            String.format(Locale.US, "%.1f", mb)
        } else {
            String.format(Locale.US, "%.0f", mb)
        }
    }

    private fun formatStorageSize(bytes: Long): String {
        val safeBytes = bytes.coerceAtLeast(0L)
        val mb = safeBytes / (1024.0 * 1024.0)
        if (mb < 1024.0) {
            return if (mb < 1.0) {
                String.format(Locale.US, "%.1f MB", mb)
            } else {
                String.format(Locale.US, "%.0f MB", mb)
            }
        }

        val gb = mb / 1024.0
        return if (gb < 10.0) {
            String.format(Locale.US, "%.1f GB", gb)
        } else {
            String.format(Locale.US, "%.0f GB", gb)
        }
    }
}
