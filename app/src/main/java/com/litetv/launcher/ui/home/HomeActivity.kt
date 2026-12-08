package com.litetv.launcher.ui.home

import android.app.Activity
import android.content.ComponentCallbacks2
import android.content.Context
import android.content.Intent
import android.content.res.ColorStateList
import android.graphics.Rect
import android.net.ConnectivityManager
import android.net.Network
import android.net.NetworkCapabilities
import android.os.Bundle
import android.speech.RecognizerIntent
import android.view.KeyEvent
import android.view.View
import android.view.ViewGroup
import android.view.ViewOutlineProvider
import android.widget.Toast
import androidx.activity.OnBackPressedCallback
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import androidx.core.view.ViewCompat
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import androidx.core.view.isVisible
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import androidx.recyclerview.widget.GridLayoutManager
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.litetv.launcher.BuildConfig
import com.litetv.launcher.LiteTvApp
import com.litetv.launcher.R
import com.litetv.launcher.core.model.AccentPreset
import com.litetv.launcher.core.model.AppSortMode
import com.litetv.launcher.core.model.ArtworkPreset
import com.litetv.launcher.core.model.LauncherFilter
import com.litetv.launcher.core.model.OverscanPreset
import com.litetv.launcher.core.model.PrayerCity
import com.litetv.launcher.core.model.PrayerMethod
import com.litetv.launcher.core.model.TvAppItem
import com.litetv.launcher.core.system.PackageChangeReceiver
import com.litetv.launcher.databinding.ActivityHomeBinding
import com.litetv.launcher.ui.overlay.AppActionDialog
import com.litetv.launcher.ui.overlay.ListChoiceDialog
import com.litetv.launcher.ui.overlay.QuickSettingsPanel
import com.litetv.launcher.ui.overlay.SearchDialog
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale
import kotlin.math.roundToInt

class HomeActivity : AppCompatActivity() {

    private lateinit var binding: ActivityHomeBinding
    private val app by lazy { application as LiteTvApp }
    private val dateFormatter: DateTimeFormatter =
        DateTimeFormatter.ofPattern("EEE, d MMM", Locale.getDefault())

    private val viewModel: HomeViewModel by viewModels {
        HomeViewModel.Factory(app.appDiscoveryRepository, app.preferencesStore)
    }

    private lateinit var pinnedRow: AppRow
    private lateinit var recentRow: AppRow
    private lateinit var allRow: AppRow
    private val rows: List<AppRow>
        get() = listOf(pinnedRow, recentRow, allRow)

    private lateinit var packageChangeReceiver: PackageChangeReceiver
    private var connectivityManager: ConnectivityManager? = null
    private var networkCallback: ConnectivityManager.NetworkCallback? = null

    private var lastFocusedKey: String? = null
    private var focusDebounceJob: Job? = null
    private var loadedArtworkId: String? = null
    private var appliedPresetId: String? = null
    private var appliedAccentId: String? = null
    private var appliedOverscan: OverscanPreset? = null
    private var appliedClockFormat: Boolean? = null
    private var activeSearchDialog: SearchDialog? = null
    private var hasStartedOnce = false
    private var initialFocusApplied = false
    private var pendingUninstallPackage: String? = null
    private var headerFocused = false

    private val voiceSearchLauncher = registerForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) { result ->
        if (result.resultCode == Activity.RESULT_OK) {
            val query = result.data
                ?.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS)
                ?.firstOrNull()
            if (!query.isNullOrBlank()) {
                activeSearchDialog?.setQueryFromVoice(query)
            }
        }
    }

    private data class AppRow(
        val recyclerView: RecyclerView,
        val adapter: AppDockAdapter,
        val section: View
    )

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityHomeBinding.inflate(layoutInflater)
        setContentView(binding.root)

        configureFullscreen()
        setupHeaderActions()
        setupRows()
        setupPackageMonitor()
        setupBackNavigation()
        setupTvOsPolish()
        observeUiState()
    }

    private fun setupTvOsPolish() {
        binding.root.viewTreeObserver.addOnGlobalFocusChangeListener { _, _ ->
            val nowHeaderFocused = binding.topHeader.findFocus() != null
            if (nowHeaderFocused != headerFocused) {
                headerFocused = nowHeaderFocused
                binding.topHeader.animate().cancel()
                binding.topHeader.animate()
                    .alpha(if (nowHeaderFocused) 1f else 0.72f)
                    .setDuration(180L)
                    .start()
            }
        }
        binding.topHeader.alpha = 0.72f

        lifecycleScope.launch {
            delay(4500L)
            binding.heroHint.animate()
                .alpha(0f)
                .setDuration(400L)
                .withEndAction { binding.heroHint.visibility = View.GONE }
                .start()
        }
    }

    override fun onStart() {
        super.onStart()
        packageChangeReceiver.register(this)
        registerNetworkMonitor()
        if (hasStartedOnce) {
            viewModel.reloadApps()
        }
        hasStartedOnce = true
    }

    override fun onResume() {
        super.onResume()
        val packageName = pendingUninstallPackage ?: return
        pendingUninstallPackage = null
        val stillInstalled = runCatching {
            packageManager.getPackageInfo(packageName, 0)
        }.isSuccess
        Toast.makeText(
            this,
            if (stillInstalled) R.string.uninstall_cancelled else R.string.uninstall_complete,
            Toast.LENGTH_SHORT
        ).show()
    }

    override fun onStop() {
        packageChangeReceiver.unregister(this)
        unregisterNetworkMonitor()
        super.onStop()
    }

    override fun onTrimMemory(level: Int) {
        super.onTrimMemory(level)
        if (level >= ComponentCallbacks2.TRIM_MEMORY_BACKGROUND) {
            app.artworkCacheManager.clearMemoryCaches()
            loadedArtworkId = null
        }
    }

    override fun onWindowFocusChanged(hasFocus: Boolean) {
        super.onWindowFocusChanged(hasFocus)
        if (hasFocus) {
            binding.root.post { ensureFocus() }
        }
    }

    override fun dispatchKeyEvent(event: KeyEvent): Boolean {
        if (event.action == KeyEvent.ACTION_DOWN && event.repeatCount == 0) {
            val isLeft = event.keyCode == KeyEvent.KEYCODE_DPAD_LEFT
            val isRight = event.keyCode == KeyEvent.KEYCODE_DPAD_RIGHT
            if (isLeft || isRight) {
                val row = rows.firstOrNull { it === pinnedRow && it.recyclerView.findFocus() != null }
                val count = row?.adapter?.itemCount ?: 0
                if (row != null && count > 1) {
                    val focused = row.recyclerView.findFocus()
                    val pos = if (focused != null) {
                        row.recyclerView.getChildAdapterPosition(focused)
                    } else {
                        RecyclerView.NO_POSITION
                    }
                    if (isLeft && pos == 0) {
                        focusRowAt(row, count - 1)
                        return true
                    }
                    if (isRight && pos == count - 1) {
                        focusRowAt(row, 0)
                        return true
                    }
                }
            }
        }
        return super.dispatchKeyEvent(event)
    }

    private fun configureFullscreen() {
        WindowCompat.setDecorFitsSystemWindows(window, false)
        val controller = WindowInsetsControllerCompat(window, binding.root)
        controller.hide(WindowInsetsCompat.Type.systemBars())
        controller.systemBarsBehavior =
            WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
    }

    private fun setupHeaderActions() {
        binding.btnFilterTv.setOnClickListener {
            viewModel.setFilter(LauncherFilter.TV_APPS)
        }
        binding.btnFilterAll.setOnClickListener {
            viewModel.setFilter(LauncherFilter.ALL_APPS)
        }
        binding.btnLiveTv.setOnClickListener {
            viewModel.uiState.value.liveTvApp?.let(::launchApp)
        }
        binding.btnSearch.setOnClickListener { openSearch() }
        binding.networkBadge.setOnClickListener {
            app.appLaunchHelper.openWifiSettings()
        }
        binding.btnSettings.setOnClickListener { openQuickSettings() }
        binding.btnRetry.setOnClickListener { viewModel.reloadApps() }
        binding.btnOpenSettings.setOnClickListener { openQuickSettings() }
    }

    private fun setupRows() {
        binding.contentScrollView.outlineProvider = ViewOutlineProvider.BOUNDS
        binding.contentScrollView.clipToOutline = true

        pinnedRow = createRow(R.id.pinnedRecyclerView, R.id.sectionPinned, isGrid = false)
        recentRow = createRow(R.id.recentRecyclerView, R.id.sectionRecent, isGrid = true)
        allRow = createRow(R.id.allRecyclerView, R.id.sectionAll, isGrid = true)

        ViewCompat.setAccessibilityHeading(binding.titlePinned, true)
        ViewCompat.setAccessibilityHeading(binding.titleRecent, true)
        ViewCompat.setAccessibilityHeading(binding.titleAll, true)
    }

    private fun createRow(recyclerViewId: Int, sectionId: Int, isGrid: Boolean): AppRow {
        val recyclerView = findViewById<RecyclerView>(recyclerViewId)
        val adapter = AppDockAdapter(
            scope = lifecycleScope,
            artworkCacheManager = app.artworkCacheManager,
            isGrid = isGrid,
            onAppClick = { item -> launchApp(item) },
            onAppLongPressOrMenu = { item -> showAppActions(item) },
            onAppAccessibilityAction = { item, action -> handleAccessibilityAction(item, action) },
            onAppFocused = { item, _, ambientColor ->
                onAppFocused(item, ambientColor)
            }
        )
        if (isGrid) {
            recyclerView.layoutManager = GridLayoutManager(
                this,
                calculateGridSpanCount(appliedOverscan?.scale ?: 1f)
            )
            recyclerView.addItemDecoration(
                GridSpacingDecoration(resources.getDimensionPixelSize(R.dimen.grid_card_spacing_horizontal))
            )
            recyclerView.setHasFixedSize(false)
            recyclerView.isNestedScrollingEnabled = false
        } else {
            recyclerView.layoutManager = CenteredHorizontalLayoutManager(this)
            recyclerView.setHasFixedSize(true)
        }
        recyclerView.adapter = adapter
        recyclerView.itemAnimator = null
        recyclerView.isFocusable = false
        recyclerView.descendantFocusability = ViewGroup.FOCUS_AFTER_DESCENDANTS
        return AppRow(recyclerView, adapter, findViewById(sectionId))
    }

    private fun setupPackageMonitor() {
        packageChangeReceiver = PackageChangeReceiver { changedPackage ->
            if (changedPackage != null) {
                app.artworkCacheManager.invalidatePackage(changedPackage)
            }
            viewModel.reloadApps()
        }
    }

    private fun setupBackNavigation() {
        onBackPressedDispatcher.addCallback(this, object : OnBackPressedCallback(true) {
            override fun handleOnBackPressed() {
                val row = rows.firstOrNull { it.recyclerView.findFocus() != null }
                if (row != null) {
                    val focused = row.recyclerView.findFocus()
                    val position = if (focused != null) {
                        row.recyclerView.getChildAdapterPosition(focused)
                    } else {
                        RecyclerView.NO_POSITION
                    }
                    if (position > 0) {
                        focusRowAt(row, 0)
                    } else {
                        binding.btnFilterTv.requestFocus()
                    }
                    return
                }
                if (binding.topHeader.findFocus() != null) return
                focusFirstAvailable()
            }
        })
    }

    private fun observeUiState() {
        lifecycleScope.launch {
            repeatOnLifecycle(Lifecycle.State.STARTED) {
                viewModel.uiState.collect { state ->
                    val pinned = state.pinnedApps
                    val recent = emptyList<TvAppItem>()
                    val all = state.apps.filterNot { it.isPinned }

                    applyFilterButtons(state)
                    applyBackdrop(state)
                    applyAccent(state)
                    applyClock(state)
                    applyOverscan(state)
                    updateNetworkAccessibility()

                    binding.titleAll.visibility = View.GONE

                    updateSectionVisibility(pinnedRow, pinned)
                    updateSectionVisibility(recentRow, recent)
                    updateSectionVisibility(allRow, all)

                    submitRow(pinnedRow, pinned)
                    submitRow(recentRow, recent)
                    submitRow(allRow, all)

                    applyHeaderFocusChain(state, pinned, recent, all)
                    updateEmptyState(state)

                    binding.root.post { ensureFocus() }
                }
            }
        }
    }

    private fun applyFilterButtons(state: HomeUiState) {
        binding.btnFilterTv.isSelected = state.filter == LauncherFilter.TV_APPS
        binding.btnFilterAll.isSelected = state.filter == LauncherFilter.ALL_APPS

        val liveTv = state.liveTvApp
        binding.btnLiveTv.visibility = if (liveTv != null) View.VISIBLE else View.GONE
        binding.btnLiveTv.contentDescription = liveTv?.label ?: getString(R.string.quick_live_tv)
    }

    private fun applyHeaderFocusChain(
        state: HomeUiState,
        pinned: List<TvAppItem>,
        recent: List<TvAppItem>,
        all: List<TvAppItem>
    ) {
        val hasLiveTv = state.liveTvApp != null
        binding.btnFilterAll.nextFocusRightId =
            if (hasLiveTv) R.id.btnLiveTv else R.id.btnSearch
        binding.btnLiveTv.nextFocusLeftId = R.id.btnFilterAll
        binding.btnLiveTv.nextFocusRightId = R.id.btnSearch
        binding.btnSearch.nextFocusLeftId =
            if (hasLiveTv) R.id.btnLiveTv else R.id.btnFilterAll
        binding.btnSearch.nextFocusRightId = R.id.networkBadge
        binding.networkBadge.nextFocusLeftId = R.id.btnSearch
        binding.networkBadge.nextFocusRightId = R.id.btnSettings
        binding.btnSettings.nextFocusLeftId = R.id.networkBadge

        val downTarget = when {
            pinned.isNotEmpty() -> R.id.pinnedRecyclerView
            recent.isNotEmpty() -> R.id.recentRecyclerView
            all.isNotEmpty() -> R.id.allRecyclerView
            state.errorMessage != null -> R.id.btnRetry
            else -> R.id.btnOpenSettings
        }
        binding.btnFilterTv.nextFocusDownId = downTarget
        binding.btnFilterAll.nextFocusDownId = downTarget
        binding.btnLiveTv.nextFocusDownId = downTarget
        binding.btnSearch.nextFocusDownId = downTarget
        binding.networkBadge.nextFocusDownId = downTarget
        binding.btnSettings.nextFocusDownId = downTarget
    }

    private suspend fun applyBackdrop(state: HomeUiState) {
        binding.backdropView.setAmbientTintEnabled(state.adaptiveTintEnabled)
        val artworkKey = "preset:${state.artworkPreset.id}"
        if (loadedArtworkId != artworkKey) {
            loadedArtworkId = artworkKey
            val bitmap = app.artworkCacheManager.loadBackdropBitmap(state.artworkPreset)
            if (bitmap != null) {
                binding.backdropView.setStaticArtwork(
                    state.artworkPreset.drawableRes,
                    bitmap
                )
            }
        }
        if (appliedPresetId != state.artworkPreset.id) {
            appliedPresetId = state.artworkPreset.id
            binding.backdropView.setBaseTint(state.artworkPreset.defaultTintColor)
        }
    }

    private fun applyAccent(state: HomeUiState) {
        binding.loadingIndicator.indeterminateTintList =
            ColorStateList.valueOf(state.accentPreset.color)
        if (appliedAccentId == state.accentPreset.id) return
        appliedAccentId = state.accentPreset.id

        rows.forEach { row ->
            row.adapter.accentColor = state.accentPreset.color
            val focused = row.recyclerView.findFocus() ?: return@forEach
            val holder = row.recyclerView.findContainingViewHolder(focused)
            (holder as? AppDockAdapter.AppCardViewHolder)?.refreshAccent()
        }
    }
    private fun applyClock(state: HomeUiState) {
        binding.headerClock.visibility = if (state.showClock) View.VISIBLE else View.GONE
        if (appliedClockFormat != state.use24HourClock) {
            appliedClockFormat = state.use24HourClock
            val format = if (state.use24HourClock) "HH:mm" else "h:mm a"
            binding.headerClock.format12Hour = format
            binding.headerClock.format24Hour = format
        }
        binding.headerDate.visibility = if (state.showDate) View.VISIBLE else View.GONE
        if (state.showDate) {
            binding.headerDate.text = LocalDate.now().format(dateFormatter)
        }
    }

    private fun applyOverscan(state: HomeUiState) {
        if (appliedOverscan == state.overscanPreset) return
        appliedOverscan = state.overscanPreset

        val scale = state.overscanPreset.scale
        val horizontal = dp(48f * scale)
        val vertical = dp(28f * scale)

        binding.mainContent.setPadding(0, vertical, 0, vertical)
        binding.topHeader.setPadding(horizontal, 0, horizontal, 0)
        binding.heroContainer.setPadding(horizontal, dp(10f), horizontal, dp(8f))
        binding.titlePinned.setPadding(horizontal, 0, horizontal, dp(6f))
        binding.titleRecent.setPadding(horizontal, 0, horizontal, dp(6f))
        binding.titleAll.setPadding(horizontal, 0, horizontal, dp(6f))
        rows.forEach { row ->
            val bottom = if (row === allRow) dp(16f) else 0
            row.recyclerView.setPadding(horizontal, dp(14f), horizontal, bottom)
        }
        val spanCount = calculateGridSpanCount(state.overscanPreset.scale)
        (recentRow.recyclerView.layoutManager as? GridLayoutManager)?.spanCount = spanCount
        (allRow.recyclerView.layoutManager as? GridLayoutManager)?.spanCount = spanCount
        allRow.recyclerView.recycledViewPool.clear()
        allRow.recyclerView.adapter = allRow.adapter
        binding.emptyContainer.setPadding(horizontal, dp(24f), horizontal, dp(24f))
    }

    private fun calculateGridSpanCount(overscanScale: Float): Int {
        val screenWidthPx = resources.displayMetrics.widthPixels
        val horizontalPaddingPx = dp(48f * overscanScale) * 2
        val availablePx = (screenWidthPx - horizontalPaddingPx).coerceAtLeast(1)
        val cardWidthPx = resources.getDimensionPixelSize(R.dimen.grid_card_width)
        val spacingPx = resources.getDimensionPixelSize(R.dimen.grid_card_spacing_horizontal)
        return (availablePx / (cardWidthPx + spacingPx)).coerceIn(2, 6)
    }

    private fun updateSectionVisibility(row: AppRow, items: List<TvAppItem>) {
        row.section.visibility = if (items.isEmpty()) View.GONE else View.VISIBLE
    }

    private fun submitRow(row: AppRow, items: List<TvAppItem>) {
        row.adapter.submitList(items) {
            binding.root.post { ensureFocus() }
        }
    }

    private fun updateEmptyState(state: HomeUiState) {
        val isEmpty = state.apps.isEmpty()
        binding.emptyContainer.visibility = if (isEmpty) View.VISIBLE else View.GONE

        val loading = isEmpty && state.isLoading
        binding.loadingIndicator.visibility = if (loading) View.VISIBLE else View.GONE
        binding.emptyMessage.visibility = if (loading) View.GONE else View.VISIBLE
        binding.emptyMessage.setText(
            if (state.errorMessage != null) R.string.empty_error else R.string.empty_apps
        )
        binding.btnRetry.visibility =
            if (!loading && state.errorMessage != null) View.VISIBLE else View.GONE
        binding.btnOpenSettings.visibility = if (loading) View.GONE else View.VISIBLE
    }

    private fun ensureFocus() {
        if (!initialFocusApplied &&
            binding.root.hasWindowFocus() &&
            rows.any { it.adapter.itemCount > 0 }
        ) {
            initialFocusApplied = true
            focusFirstAvailable()
            return
        }
        if (binding.topHeader.findFocus() != null) return

        val currentRow = rows.firstOrNull { it.recyclerView.findFocus() != null }
        if (currentRow != null && currentRow.adapter.itemCount > 0) return

        val key = lastFocusedKey
        if (key != null && focusByKey(key)) return
        focusFirstAvailable()
    }

    private fun focusByKey(key: String): Boolean {
        rows.forEach { row ->
            val index = row.adapter.currentList.indexOfFirst { itemKey(it) == key }
            if (index >= 0) {
                focusRowAt(row, index)
                return true
            }
        }
        return false
    }

    private fun focusFirstAvailable() {
        val row = rows.firstOrNull { it.adapter.itemCount > 0 }
        if (row != null) {
            focusRowAt(row, 0)
            return
        }
        when {
            binding.btnRetry.isVisible -> binding.btnRetry.requestFocus()
            binding.btnOpenSettings.isVisible -> binding.btnOpenSettings.requestFocus()
            else -> binding.btnFilterTv.requestFocus()
        }
    }

    private fun focusRowAt(row: AppRow, position: Int) {
        if (row.adapter.itemCount == 0) return
        val clamped = position.coerceIn(0, row.adapter.itemCount - 1)
        row.recyclerView.post {
            val holder = row.recyclerView.findViewHolderForAdapterPosition(clamped)
            if (holder != null) {
                holder.itemView.requestFocus()
            } else {
                row.recyclerView.scrollToPosition(clamped)
                row.recyclerView.post {
                    row.recyclerView.findViewHolderForAdapterPosition(clamped)
                        ?.itemView
                        ?.requestFocus()
                }
            }
        }
    }

    private fun onAppFocused(item: TvAppItem, ambientColor: Int) {
        lastFocusedKey = itemKey(item)
        updateHeroAndBackdrop(item, ambientColor)
    }

    private fun updateHeroAndBackdrop(item: TvAppItem, ambientColor: Int) {
        if (binding.heroTitle.text != item.label) {
            binding.heroTitle.animate().cancel()
            binding.heroTitle.alpha = 0.6f
            binding.heroTitle.text = item.label
            binding.heroTitle.animate().alpha(1f).setDuration(150L).start()
        }

        binding.heroSubtitle.text = when {
            item.isPinned -> getString(R.string.app_type_pinned)
            item.isLeanback -> getString(R.string.app_type_tv)
            else -> getString(R.string.app_type_mobile)
        }

        focusDebounceJob?.cancel()
        focusDebounceJob = lifecycleScope.launch {
            delay(75L)
            if (viewModel.uiState.value.adaptiveTintEnabled) {
                binding.backdropView.animateAmbientColor(ambientColor)
            }
        }
    }

    private fun launchApp(item: TvAppItem) {
        viewModel.recordLaunch(item.packageName)
        app.appLaunchHelper.launchApp(item)
    }

    private fun showAppActions(item: TvAppItem) {
        AppActionDialog(
            context = this,
            item = item,
            onLaunch = { launchApp(item) },
            onTogglePin = { viewModel.togglePin(item.packageName) },
            onMoveLeft = { viewModel.movePinned(item.packageName, -1) },
            onMoveRight = { viewModel.movePinned(item.packageName, 1) },
            onHide = { confirmHide(item) },
            onAppInfo = { app.appLaunchHelper.openAppInfo(item.packageName) },
            onUninstall = if (item.isSystemApp) {
                null
            } else {
                {
                    pendingUninstallPackage = item.packageName
                    if (!app.appLaunchHelper.uninstallApp(item)) {
                        pendingUninstallPackage = null
                    }
                }
            }
        ).show()
    }

    private fun confirmHide(item: TvAppItem) {
        AlertDialog.Builder(this)
            .setTitle(R.string.hide_confirm_title)
            .setMessage(getString(R.string.hide_confirm_message, item.label))
            .setPositiveButton(R.string.action_hide) { _, _ ->
                viewModel.hideApp(item.packageName)
            }
            .setNegativeButton(R.string.cancel, null)
            .show()
    }

    private fun handleAccessibilityAction(item: TvAppItem, action: Int) {
        when (action) {
            AppDockAdapter.ACTION_PIN -> viewModel.togglePin(item.packageName)
            AppDockAdapter.ACTION_HIDE -> confirmHide(item)
            AppDockAdapter.ACTION_INFO -> app.appLaunchHelper.openAppInfo(item.packageName)
        }
    }

    private fun openSearch() {
        val dialog = SearchDialog(
            context = this,
            appsProvider = { viewModel.uiState.value.allApps },
            onLaunch = { item -> launchApp(item) },
            onAppActions = { item -> showAppActions(item) },
            onVoiceSearch = { startVoiceSearch() }
        )
        activeSearchDialog = dialog
        dialog.setOnDismissListener {
            if (activeSearchDialog === dialog) {
                activeSearchDialog = null
            }
        }
        dialog.show()
    }

    private fun startVoiceSearch() {
        val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
            putExtra(
                RecognizerIntent.EXTRA_LANGUAGE_MODEL,
                RecognizerIntent.LANGUAGE_MODEL_FREE_FORM
            )
            putExtra(RecognizerIntent.EXTRA_PROMPT, getString(R.string.search_voice_prompt))
        }
        runCatching { voiceSearchLauncher.launch(intent) }
            .onFailure {
                Toast.makeText(this, R.string.voice_unavailable, Toast.LENGTH_SHORT).show()
            }
    }

    private fun openQuickSettings() {
        QuickSettingsPanel(
            context = this,
            stateProvider = { viewModel.uiState.value },
            onToggleAdaptiveTint = { viewModel.toggleAdaptiveTint() },
            onToggleAllApps = { viewModel.toggleFilterAllApps() },
            onToggleShowClock = { viewModel.toggleShowClock() },
            onToggleShowDate = { viewModel.toggleShowDate() },
            onToggleClock24 = {
                viewModel.set24HourClock(!viewModel.uiState.value.use24HourClock)
            },
            onOpenArtwork = { openArtworkPicker() },
            onManageHidden = { openHiddenAppsDialog() },
            onClearRecent = { confirmClearRecent() },
            onOpenSort = { openSortPicker() },
            onOpenAccent = { openAccentPicker() },
            onOpenOverscan = { openOverscanPicker() },
            onOpenPrayerCity = { openPrayerCityPicker() },
            onOpenPrayerMethod = { openPrayerMethodPicker() },
            onOpenPrayerOffset = { openPrayerOffsetPicker() },
            onOpenScreensaver = { app.appLaunchHelper.openScreensaverSettings() },
            onOpenLiveTv = { openLiveTvPicker() },
            onOpenWifi = { app.appLaunchHelper.openWifiSettings() },
            onOpenHomeSettings = { app.appLaunchHelper.openHomeSettings() },
            onOpenLanguage = { app.appLaunchHelper.openAppLanguageSettings() },
            onOpenAndroidSettings = { app.appLaunchHelper.openSystemSettings() },
            onOpenAbout = { showAbout() },
            onReset = { confirmReset() }
        ).show()
    }

    private fun openArtworkPicker() {
        val state = viewModel.uiState.value
        ListChoiceDialog(
            context = this,
            title = getString(R.string.settings_artwork),
            subtitle = getString(R.string.choose_artwork),
            choices = ArtworkPreset.entries.map {
                ListChoiceDialog.Choice(it.id, getString(it.labelRes))
            },
            selectedId = state.artworkPreset.id
        ) { id ->
            viewModel.setArtworkPreset(ArtworkPreset.fromId(id))
        }.show()
    }

    private fun openPrayerCityPicker() {
        val state = viewModel.uiState.value
        ListChoiceDialog(
            context = this,
            title = getString(R.string.settings_prayer_city),
            subtitle = getString(R.string.choose_prayer_city),
            choices = PrayerCity.entries.map {
                ListChoiceDialog.Choice(it.id, it.displayName)
            },
            selectedId = state.prayerCity.id
        ) { id ->
            viewModel.setPrayerCity(PrayerCity.fromId(id))
        }.show()
    }

    private fun openPrayerMethodPicker() {
        val state = viewModel.uiState.value
        ListChoiceDialog(
            context = this,
            title = getString(R.string.settings_prayer_method),
            subtitle = getString(R.string.choose_prayer_method),
            choices = PrayerMethod.entries.map {
                ListChoiceDialog.Choice(it.id, getString(it.labelRes))
            },
            selectedId = state.prayerMethod.id
        ) { id ->
            viewModel.setPrayerMethod(PrayerMethod.fromId(id))
        }.show()
    }

    private fun openPrayerOffsetPicker() {
        val state = viewModel.uiState.value
        val offsets = (-5..5).toList()
        ListChoiceDialog(
            context = this,
            title = getString(R.string.settings_prayer_offset),
            subtitle = getString(R.string.choose_prayer_offset),
            choices = offsets.map { minutes ->
                val label = when {
                    minutes > 0 -> getString(R.string.prayer_offset_positive, minutes)
                    minutes < 0 -> getString(R.string.prayer_offset_negative, -minutes)
                    else -> getString(R.string.prayer_offset_zero)
                }
                ListChoiceDialog.Choice(minutes.toString(), label)
            },
            selectedId = state.prayerOffsetMinutes.toString()
        ) { id ->
            viewModel.setPrayerOffsetMinutes(id.toIntOrNull() ?: 0)
        }.show()
    }

    private fun openSortPicker() {
        val state = viewModel.uiState.value
        ListChoiceDialog(
            context = this,
            title = getString(R.string.settings_sort),
            subtitle = getString(R.string.choose_sort),
            choices = AppSortMode.entries.map {
                ListChoiceDialog.Choice(it.id, getString(it.labelRes))
            },
            selectedId = state.sortMode.id
        ) { id -> viewModel.setSortMode(AppSortMode.fromId(id)) }.show()
    }

    private fun openAccentPicker() {
        val state = viewModel.uiState.value
        ListChoiceDialog(
            context = this,
            title = getString(R.string.settings_accent),
            subtitle = getString(R.string.choose_accent),
            choices = AccentPreset.entries.map {
                ListChoiceDialog.Choice(it.id, getString(it.labelRes))
            },
            selectedId = state.accentPreset.id
        ) { id -> viewModel.setAccentPreset(AccentPreset.fromId(id)) }.show()
    }

    private fun openOverscanPicker() {
        val state = viewModel.uiState.value
        ListChoiceDialog(
            context = this,
            title = getString(R.string.settings_overscan),
            subtitle = getString(R.string.choose_overscan),
            choices = OverscanPreset.entries.map {
                ListChoiceDialog.Choice(it.id, getString(it.labelRes))
            },
            selectedId = state.overscanPreset.id
        ) { id -> viewModel.setOverscanPreset(OverscanPreset.fromId(id)) }.show()
    }

    private fun openLiveTvPicker() {
        val state = viewModel.uiState.value
        val choices = buildList {
            add(ListChoiceDialog.Choice(AUTO_LIVE_TV, getString(R.string.live_tv_auto)))
            state.liveTvCandidates.forEach { app ->
                add(ListChoiceDialog.Choice(app.packageName, app.label))
            }
        }
        ListChoiceDialog(
            context = this,
            title = getString(R.string.settings_live_tv),
            subtitle = getString(R.string.choose_live_tv),
            choices = choices,
            selectedId = state.liveTvPackage ?: AUTO_LIVE_TV
        ) { id ->
            viewModel.setLiveTvPackage(if (id == AUTO_LIVE_TV) null else id)
        }.show()
    }

    private fun openHiddenAppsDialog() {
        val hidden = viewModel.uiState.value.hiddenApps
        val choices = buildList {
            if (hidden.isEmpty()) {
                add(ListChoiceDialog.Choice(HIDDEN_NONE, getString(R.string.hidden_dialog_empty)))
            } else {
                add(ListChoiceDialog.Choice(HIDDEN_RESTORE_ALL, getString(R.string.hidden_restore_all)))
                hidden.forEach { app ->
                    add(ListChoiceDialog.Choice(app.packageName, app.label))
                }
            }
        }
        ListChoiceDialog(
            context = this,
            title = getString(R.string.hidden_dialog_title),
            subtitle = getString(R.string.hidden_dialog_subtitle),
            choices = choices,
            selectedId = null
        ) { id ->
            when (id) {
                HIDDEN_NONE -> Unit
                HIDDEN_RESTORE_ALL -> viewModel.restoreHiddenApps()
                else -> {
                    viewModel.unhideApp(id)
                    val label = hidden.firstOrNull { it.packageName == id }?.label ?: id
                    Toast.makeText(
                        this,
                        getString(R.string.hidden_restored, label),
                        Toast.LENGTH_SHORT
                    ).show()
                }
            }
        }.show()
    }

    private fun confirmClearRecent() {
        AlertDialog.Builder(this)
            .setTitle(R.string.clear_recent_confirm_title)
            .setMessage(R.string.clear_recent_confirm_message)
            .setPositiveButton(R.string.settings_clear_recent) { _, _ ->
                viewModel.clearRecentHistory()
                Toast.makeText(this, R.string.clear_recent_done, Toast.LENGTH_SHORT).show()
            }
            .setNegativeButton(R.string.cancel, null)
            .show()
    }

    private fun showAbout() {
        AlertDialog.Builder(this)
            .setTitle(R.string.settings_about)
            .setMessage(getString(R.string.about_message, BuildConfig.VERSION_NAME))
            .setPositiveButton(android.R.string.ok, null)
            .show()
    }

    private fun confirmReset() {
        AlertDialog.Builder(this)
            .setTitle(R.string.reset_confirm_title)
            .setMessage(R.string.reset_confirm_message)
            .setPositiveButton(R.string.settings_reset) { _, _ ->
                viewModel.resetSettings()
            }
            .setNegativeButton(R.string.cancel, null)
            .show()
    }

    private fun registerNetworkMonitor() {
        val cm = getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager ?: return
        connectivityManager = cm
        updateNetworkIndicator(cm)
        val callback = object : ConnectivityManager.NetworkCallback() {
            override fun onAvailable(network: Network) {
                runOnUiThread { updateNetworkIndicator(cm) }
            }

            override fun onLost(network: Network) {
                runOnUiThread { updateNetworkIndicator(cm) }
            }
        }
        networkCallback = callback
        runCatching { cm.registerDefaultNetworkCallback(callback) }
    }

    private fun unregisterNetworkMonitor() {
        val cm = connectivityManager
        val cb = networkCallback
        if (cm != null && cb != null) {
            runCatching { cm.unregisterNetworkCallback(cb) }
        }
        networkCallback = null
    }

    private fun updateNetworkIndicator(cm: ConnectivityManager) {
        val caps = cm.getNetworkCapabilities(cm.activeNetwork)
        val connected = caps?.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET) == true
        binding.networkDot.backgroundTintList = ColorStateList.valueOf(
            ContextCompat.getColor(
                this,
                if (connected) R.color.status_online else R.color.status_offline
            )
        )
        binding.iconNetwork.alpha = if (connected) 0.9f else 0.4f
        updateNetworkAccessibility()
    }

    private fun updateNetworkAccessibility() {
        val cm = connectivityManager ?: return
        val caps = cm.getNetworkCapabilities(cm.activeNetwork)
        val connected = caps?.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET) == true
        binding.networkBadge.contentDescription = getString(
            if (connected) R.string.status_online else R.string.status_offline
        )
    }

    private fun itemKey(item: TvAppItem): String {
        return "${item.packageName}/${item.activityName}"
    }

    private fun dp(value: Float): Int {
        return (value * resources.displayMetrics.density).roundToInt()
    }

    private class GridSpacingDecoration(
        private val spacingPx: Int
    ) : RecyclerView.ItemDecoration() {
        override fun getItemOffsets(
            outRect: Rect,
            view: View,
            parent: RecyclerView,
            state: RecyclerView.State
        ) {
            val lm = parent.layoutManager as? GridLayoutManager ?: return
            val spanCount = lm.spanCount.coerceAtLeast(1)
            val pos = parent.getChildAdapterPosition(view)
            if (pos == RecyclerView.NO_POSITION) return
            val col = pos % spanCount
            outRect.left = col * spacingPx / spanCount
            outRect.right = spacingPx - (col + 1) * spacingPx / spanCount
        }
    }

    private class CenteredHorizontalLayoutManager(context: Context) :
        LinearLayoutManager(context, HORIZONTAL, false) {

        override fun requestChildRectangleOnScreen(
            parent: RecyclerView,
            child: View,
            rect: Rect,
            immediate: Boolean,
            focusedChildVisible: Boolean
        ): Boolean {
            val parentCenter = parent.width / 2
            val childCenter = (child.left + child.right) / 2
            val dx = childCenter - parentCenter
            if (dx != 0) {
                if (immediate) {
                    parent.scrollBy(dx, 0)
                } else {
                    parent.smoothScrollBy(dx, 0)
                }
                return true
            }
            return false
        }
    }

    companion object {
        private const val AUTO_LIVE_TV = "__auto_live_tv__"
        private const val HIDDEN_NONE = "__hidden_none__"
        private const val HIDDEN_RESTORE_ALL = "__hidden_restore_all__"
    }
}
