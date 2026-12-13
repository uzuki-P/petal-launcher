package dev.uzukip.launcher

import android.app.Activity
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProviderInfo
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.os.PowerManager
import android.os.Bundle
import android.view.KeyEvent
import android.view.MotionEvent
import androidx.activity.SystemBarStyle
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.layout
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import androidx.compose.runtime.SideEffect
import dev.uzukip.launcher.ui.home.DragPayloadIcon
import dev.uzukip.launcher.ui.home.HomeDragController
import dev.uzukip.launcher.ui.home.HomeDragOverlay
import androidx.core.content.ContextCompat
import androidx.fragment.app.FragmentActivity
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.lifecycleScope
import dev.uzukip.launcher.data.LauncherPreferencesRepository
import dev.uzukip.launcher.diagnostics.CrashLogStore
import dev.uzukip.launcher.ui.icons.AdaptiveIconRenderer
import dev.uzukip.launcher.model.AppInfo
import dev.uzukip.launcher.model.GestureAction
import dev.uzukip.launcher.model.HomeWidgetItem
import dev.uzukip.launcher.model.LauncherOverlay
import dev.uzukip.launcher.model.StatusBarIconStyle
import dev.uzukip.launcher.platform.AndroidHaptics
import dev.uzukip.launcher.platform.MatchSystemBarsToTheme
import dev.uzukip.launcher.platform.applyRefreshRate
import dev.uzukip.launcher.platform.NotificationBadgeStore
import dev.uzukip.launcher.platform.supportsWallpaperColors
import dev.uzukip.launcher.platform.wallpaperColorScheme
import dev.uzukip.launcher.ui.LauncherViewModel
import dev.uzukip.launcher.ui.components.HideAppAuthDialog
import dev.uzukip.launcher.ui.drawer.AppDrawerSheet
import dev.uzukip.launcher.ui.drawer.DrawerDragMath
import dev.uzukip.launcher.ui.hidden.HiddenAppsOverlay
import dev.uzukip.launcher.ui.home.HomeScreen
import dev.uzukip.launcher.ui.settings.SettingsOverlay
import dev.uzukip.launcher.ui.theme.PetalLauncherTheme
import dev.uzukip.launcher.ui.widgets.PetalAppWidgetHost
import dev.uzukip.launcher.ui.widgets.PetalAppWidgetHostView
import java.io.IOException
import kotlin.math.roundToInt
import kotlinx.coroutines.CoroutineStart
import androidx.compose.runtime.withFrameNanos
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

class MainActivity : FragmentActivity() {
    companion object {
        private const val APPWIDGET_HOST_ID = 0x50455441
        private const val REQUEST_BIND_WIDGET = 4101
        private const val REQUEST_CONFIGURE_WIDGET = 4102
    }

    private val viewModel by viewModels<LauncherViewModel>()
    private val preferences by lazy { LauncherPreferencesRepository(application) }
    private val haptics by lazy { AndroidHaptics(applicationContext) }
    private val appWidgetManager by lazy { AppWidgetManager.getInstance(applicationContext) }
    private val appWidgetHost by lazy { PetalAppWidgetHost(applicationContext, APPWIDGET_HOST_ID) }
    private val widgetHostViews = mutableMapOf<Int, PetalAppWidgetHostView>()

    private var vaultSession by mutableIntStateOf(0)
    private var editingWidgetId by mutableStateOf<Int?>(null)
    private var pendingHideApp by mutableStateOf<AppInfo?>(null)

    private var pendingBindWidgetId: Int? = null
    private var pendingBindProvider: AppWidgetProviderInfo? = null
    private var pendingConfigureWidgetId: Int? = null
    private var pendingConfigureProvider: AppWidgetProviderInfo? = null
    private var pendingConfigureIsNew: Boolean = false

    private val packageReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context, intent: Intent) {
            intent.data?.schemeSpecificPart?.let { pkg ->
                AdaptiveIconRenderer.invalidatePackage(pkg)
            }
            viewModel.refreshApps()
        }
    }

    private val idleHandler = Handler(Looper.getMainLooper())
    private val idleRefreshDelayMs = 3_000L
    private var isDisplayIdle = false
    private val idleRefreshRunnable = Runnable {
        val s = viewModel.uiState.value.settings
        if (s.lowerRefreshRateWhenIdle) {
            isDisplayIdle = true
            applyRefreshRate(
                this@MainActivity,
                s.refreshRateMode,
                s.capRefreshRateOnLowBattery,
                idleLowRefresh = true
            )
        }
    }

    private fun noteUserActivity(scheduleIdleAfter: Boolean) {
        idleHandler.removeCallbacks(idleRefreshRunnable)
        val s = viewModel.uiState.value.settings
        if (isDisplayIdle) {
            isDisplayIdle = false
            applyRefreshRate(
                this,
                s.refreshRateMode,
                s.capRefreshRateOnLowBattery,
                idleLowRefresh = false
            )
        }
        if (scheduleIdleAfter && s.lowerRefreshRateWhenIdle) {
            idleHandler.postDelayed(idleRefreshRunnable, idleRefreshDelayMs)
        }
    }

    private val powerStateReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context, intent: Intent) {
            val s = viewModel.uiState.value.settings
            applyRefreshRate(
                this@MainActivity,
                s.refreshRateMode,
                s.capRefreshRateOnLowBattery,
                idleLowRefresh = isDisplayIdle && s.lowerRefreshRateWhenIdle
            )
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        CrashLogStore.log("MainActivity", "onCreate savedState=${savedInstanceState != null}")
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT)
        )
        val initialSettings = viewModel.uiState.value.settings
        applyRefreshRate(this, initialSettings.refreshRateMode, initialSettings.capRefreshRateOnLowBattery)
        ContextCompat.registerReceiver(
            this,
            powerStateReceiver,
            IntentFilter().apply {
                addAction(PowerManager.ACTION_POWER_SAVE_MODE_CHANGED)
                addAction(Intent.ACTION_BATTERY_LOW)
                addAction(Intent.ACTION_BATTERY_OKAY)
                addAction(Intent.ACTION_POWER_CONNECTED)
                addAction(Intent.ACTION_POWER_DISCONNECTED)
            },
            ContextCompat.RECEIVER_NOT_EXPORTED
        )
        ContextCompat.registerReceiver(
            this,
            packageReceiver,
            IntentFilter().apply {
                addAction(Intent.ACTION_PACKAGE_ADDED)
                addAction(Intent.ACTION_PACKAGE_REMOVED)
                addAction(Intent.ACTION_PACKAGE_REPLACED)
                addDataScheme("package")
            },
            ContextCompat.RECEIVER_NOT_EXPORTED
        )
        setContent {
            val uiState by viewModel.uiState.collectAsStateWithLifecycle()
            val systemDark = isSystemInDarkTheme()
            val isExpressiveDark = uiState.settings.isDark(systemDark)
            val wallpaperScheme = wallpaperColorScheme(dark = isExpressiveDark)
            val autoDarkSystemBarIcons = when (uiState.activeOverlay) {
                LauncherOverlay.SETTINGS, LauncherOverlay.HIDDEN_VAULT -> !isExpressiveDark
                LauncherOverlay.DRAWER ->
                    uiState.settings.surfaceStyle == dev.uzukip.launcher.model.SurfaceStyle.MATERIAL_EXPRESSIVE && !isExpressiveDark
                LauncherOverlay.NONE -> false
            }
            val useDarkSystemBarIcons = when (uiState.settings.statusBarIconStyle) {
                StatusBarIconStyle.AUTO -> autoDarkSystemBarIcons
                StatusBarIconStyle.DARK -> true
                StatusBarIconStyle.LIGHT -> false
            }

            LaunchedEffect(uiState.settings.showNotificationBadges) {
                NotificationBadgeStore.setEnabled(uiState.settings.showNotificationBadges)
            }
            LaunchedEffect(uiState.settings.diagnosticLoggingEnabled) {
                CrashLogStore.setEnabled(applicationContext, uiState.settings.diagnosticLoggingEnabled)
            }

            MatchSystemBarsToTheme(
                activity = this,
                darkStatusIcons = useDarkSystemBarIcons,
                darkNavIcons = autoDarkSystemBarIcons,
                statusBarVisibility = uiState.settings.statusBarVisibility,
                lockPortrait = uiState.settings.lockPortrait,
                refreshRateMode = uiState.settings.refreshRateMode,
                capRefreshRateOnLowBattery = uiState.settings.capRefreshRateOnLowBattery,
                lowerRefreshRateWhenIdle = uiState.settings.lowerRefreshRateWhenIdle,
                onRefreshRateConfigApplied = {
                    isDisplayIdle = false
                    noteUserActivity(scheduleIdleAfter = true)
                }
            )

            PetalLauncherTheme(
                settings = uiState.settings,
                wallpaperScheme = wallpaperScheme
            ) {
                LauncherContent(uiState = uiState)
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        val isHomeIntent = intent.action == Intent.ACTION_MAIN &&
            (intent.hasCategory(Intent.CATEGORY_HOME) || intent.hasCategory(Intent.CATEGORY_LAUNCHER))
        if (isHomeIntent) {
            pendingHideApp = null
            editingWidgetId = null
            if (viewModel.uiState.value.activeOverlay != LauncherOverlay.NONE) {
                closeOverlay()
            }
        }
    }

    override fun dispatchTouchEvent(ev: MotionEvent): Boolean {
        when (ev.actionMasked) {
            MotionEvent.ACTION_DOWN, MotionEvent.ACTION_MOVE, MotionEvent.ACTION_POINTER_DOWN ->
                noteUserActivity(scheduleIdleAfter = false)
            MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL ->
                noteUserActivity(scheduleIdleAfter = true)
        }
        return super.dispatchTouchEvent(ev)
    }

    override fun dispatchKeyEvent(event: KeyEvent): Boolean {
        noteUserActivity(scheduleIdleAfter = true)
        return super.dispatchKeyEvent(event)
    }

    override fun onResume() {
        super.onResume()
        isDisplayIdle = false
        val s = viewModel.uiState.value.settings
        applyRefreshRate(this, s.refreshRateMode, s.capRefreshRateOnLowBattery, idleLowRefresh = false)
        noteUserActivity(scheduleIdleAfter = true)
    }

    override fun onPause() {
        idleHandler.removeCallbacks(idleRefreshRunnable)
        super.onPause()
    }

    override fun onWindowFocusChanged(hasFocus: Boolean) {
        super.onWindowFocusChanged(hasFocus)
        if (hasFocus) {
            isDisplayIdle = false
            val s = viewModel.uiState.value.settings
            applyRefreshRate(this, s.refreshRateMode, s.capRefreshRateOnLowBattery, idleLowRefresh = false)
            noteUserActivity(scheduleIdleAfter = true)
        } else {
            idleHandler.removeCallbacks(idleRefreshRunnable)
        }
    }

    override fun onStart() {
        super.onStart()
        runCatching { appWidgetHost.startListening() }.onFailure { err ->
            CrashLogStore.log("Widgets", "startListening failed", err)
        }
    }

    override fun onStop() {
        runCatching { appWidgetHost.stopListening() }
        lockVault()
        super.onStop()
    }

    override fun onDestroy() {
        idleHandler.removeCallbacks(idleRefreshRunnable)
        widgetHostViews.clear()
        runCatching { unregisterReceiver(packageReceiver) }
        runCatching { unregisterReceiver(powerStateReceiver) }
        super.onDestroy()
    }

    @Deprecated("Required for AppWidgetHost bind/configure results")
    @Suppress("DEPRECATION")
    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        super.onActivityResult(requestCode, resultCode, data)
        when (requestCode) {
            REQUEST_BIND_WIDGET -> {
                val widgetId = pendingBindWidgetId
                val provider = pendingBindProvider
                pendingBindWidgetId = null
                pendingBindProvider = null
                if (widgetId == null || provider == null) return
                if (resultCode == Activity.RESULT_OK) {
                    proceedAfterWidgetBound(widgetId, provider)
                } else {
                    runCatching { appWidgetHost.deleteAppWidgetId(widgetId) }
                }
            }
            REQUEST_CONFIGURE_WIDGET -> {
                val widgetId = pendingConfigureWidgetId
                val provider = pendingConfigureProvider
                val isNew = pendingConfigureIsNew
                pendingConfigureWidgetId = null
                pendingConfigureProvider = null
                pendingConfigureIsNew = false
                if (widgetId == null || provider == null) return
                if (resultCode == Activity.RESULT_OK) {
                    if (isNew) {
                        finalizeNewWidget(widgetId, provider)
                    }
                } else if (isNew) {
                    runCatching { appWidgetHost.deleteAppWidgetId(widgetId) }
                }
            }
        }
    }

    private fun startAddWidget(providerInfo: AppWidgetProviderInfo) {
        val widgetId = runCatching { appWidgetHost.allocateAppWidgetId() }.getOrNull() ?: run {
            viewModel.showStatus("Unable to allocate widget")
            return
        }
        val bound = runCatching {
            appWidgetManager.bindAppWidgetIdIfAllowed(widgetId, providerInfo.provider)
        }.getOrDefault(false)

        if (bound) {
            proceedAfterWidgetBound(widgetId, providerInfo)
        } else {
            pendingBindWidgetId = widgetId
            pendingBindProvider = providerInfo
            val bindIntent = Intent(AppWidgetManager.ACTION_APPWIDGET_BIND).apply {
                putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, widgetId)
                putExtra(AppWidgetManager.EXTRA_APPWIDGET_PROVIDER, providerInfo.provider)
            }
            @Suppress("DEPRECATION")
            runCatching { startActivityForResult(bindIntent, REQUEST_BIND_WIDGET) }.onFailure {
                pendingBindWidgetId = null
                pendingBindProvider = null
                runCatching { appWidgetHost.deleteAppWidgetId(widgetId) }
                viewModel.showStatus("Unable to bind widget")
            }
        }
    }

    private fun proceedAfterWidgetBound(widgetId: Int, providerInfo: AppWidgetProviderInfo) {
        if (providerInfo.configure != null) {
            launchWidgetConfigure(widgetId, providerInfo, isNew = true)
        } else {
            finalizeNewWidget(widgetId, providerInfo)
        }
    }

    private fun launchWidgetConfigure(
        widgetId: Int,
        providerInfo: AppWidgetProviderInfo,
        isNew: Boolean
    ) {
        pendingConfigureWidgetId = widgetId
        pendingConfigureProvider = providerInfo
        pendingConfigureIsNew = isNew
        runCatching {
            appWidgetHost.startAppWidgetConfigureActivityForResult(
                this,
                widgetId,
                0,
                REQUEST_CONFIGURE_WIDGET,
                null
            )
        }.onFailure {
            pendingConfigureWidgetId = null
            pendingConfigureProvider = null
            pendingConfigureIsNew = false
            if (isNew) {
                finalizeNewWidget(widgetId, providerInfo)
            } else {
                viewModel.showStatus("Widget configuration unavailable")
            }
        }
    }

    private fun finalizeNewWidget(widgetId: Int, providerInfo: AppWidgetProviderInfo) {
        val dm = resources.displayMetrics
        val screenWidthDp = (dm.widthPixels / dm.density).coerceAtLeast(320f)
        val canvasHeightDp = ((dm.heightPixels / dm.density) - 180f).coerceAtLeast(360f)

        val desiredCols = ((providerInfo.minWidth.coerceAtLeast(120) / screenWidthDp) * HomeWidgetItem.GRID_COLUMNS)
            .roundToInt()
            .coerceIn(10, HomeWidgetItem.GRID_COLUMNS - 2)
        val desiredRows = ((providerInfo.minHeight.coerceAtLeast(80) / canvasHeightDp) * HomeWidgetItem.GRID_ROWS)
            .roundToInt()
            .coerceIn(6, 16)

        val col = ((HomeWidgetItem.GRID_COLUMNS - desiredCols) / 2).coerceAtLeast(1)
        val existingWidgets = viewModel.uiState.value.homeWidgets
        val suggestedRow = if (existingWidgets.isEmpty()) {
            2
        } else {
            val maxBottom = existingWidgets.maxOf { it.row + it.rowSpan }
            if (maxBottom + desiredRows <= HomeWidgetItem.GRID_ROWS) maxBottom + 1 else 2
        }

        val item = HomeWidgetItem(
            appWidgetId = widgetId,
            providerPackage = providerInfo.provider.packageName,
            providerClass = providerInfo.provider.className,
            col = col,
            row = suggestedRow,
            colSpan = desiredCols,
            rowSpan = desiredRows
        ).clamped()

        viewModel.addHomeWidget(item)
        editingWidgetId = widgetId
        viewModel.showStatus("Drag handles to resize or move widget")
    }

    private fun getOrCreateWidgetHostView(
        appWidgetId: Int,
        providerInfo: AppWidgetProviderInfo
    ): PetalAppWidgetHostView? {
        widgetHostViews[appWidgetId]?.let { return it }
        return runCatching {
            val view = appWidgetHost.createView(applicationContext, appWidgetId, providerInfo)
                as PetalAppWidgetHostView
            view.setAppWidget(appWidgetId, providerInfo)
            widgetHostViews[appWidgetId] = view
            view
        }.onFailure { err ->
            CrashLogStore.log("Widgets", "createView failed for widget $appWidgetId", err)
        }.getOrNull()
    }

    private fun removeWidget(appWidgetId: Int) {
        if (editingWidgetId == appWidgetId) {
            editingWidgetId = null
        }
        widgetHostViews.remove(appWidgetId)
        runCatching { appWidgetHost.deleteAppWidgetId(appWidgetId) }
        viewModel.removeHomeWidget(appWidgetId)
    }

    private fun openVault() {
        haptics.feedback(viewModel.uiState.value.settings)
        editingWidgetId = null
        vaultSession++
        viewModel.openHiddenVault()
    }

    private fun lockVault() {
        vaultSession++
        viewModel.lockVault()
    }

    private fun closeOverlay() {
        vaultSession++
        viewModel.closeOverlay()
    }

    private fun isActiveVaultSession(session: Int): Boolean =
        session == vaultSession && lifecycle.currentState.isAtLeast(Lifecycle.State.STARTED) &&
            viewModel.uiState.value.activeOverlay == LauncherOverlay.HIDDEN_VAULT

    private fun changeVaultKey(currentKey: String?, newKey: String, onResult: (String?) -> Unit) {
        lifecycleScope.launch {
            try {
                if (currentKey != null && !preferences.verifyVaultKey(currentKey)) {
                    onResult("The current key is incorrect. Try again.")
                    return@launch
                }
                preferences.setVaultKey(newKey)
                viewModel.showStatus("Hidden Apps key saved")
                onResult(null)
            } catch (_: IOException) {
                onResult("Unable to save the vault key. Try again.")
            }
        }
    }

    @Composable
    private fun LauncherContent(uiState: dev.uzukip.launcher.ui.LauncherUiState) {
        val appRepository = viewModel.appRepository
        val activeOverlay = uiState.activeOverlay
        val session = vaultSession
        val wallpaperSupported = remember { supportsWallpaperColors() }
        val vibrationSupported = remember { haptics.isSupported }
        val amplitudeSupported = remember { haptics.hasAmplitudeControl }
        val triggerHaptic: () -> Unit = { haptics.feedback(viewModel.uiState.value.settings) }

        BackHandler {
            when {
                pendingHideApp != null -> pendingHideApp = null
                editingWidgetId != null -> editingWidgetId = null
                viewModel.uiState.value.activeOverlay != LauncherOverlay.NONE -> closeOverlay()
            }
        }

        val coroutineScope = rememberCoroutineScope()
        val density = LocalDensity.current
        val minTravelPx = with(density) { DrawerDragMath.MIN_TRAVEL_DP.dp.toPx() }
        val maxTravelPx = with(density) { DrawerDragMath.MAX_TRAVEL_DP.dp.toPx() }
        val defaultHeightPx = with(density) { 780.dp.toPx() }
        var containerHeightPx by remember { mutableFloatStateOf(0f) }
        val travelPx = DrawerDragMath.computeTravelPx(
            containerHeightPx = containerHeightPx.takeIf { it > 0f } ?: defaultHeightPx,
            minTravelPx = minTravelPx,
            maxTravelPx = maxTravelPx
        )
        val drawerProgress = remember {
            Animatable(if (activeOverlay == LauncherOverlay.DRAWER) 1f else 0f)
        }
        var isDraggingDrawer by remember { mutableStateOf(false) }
        var pendingReleaseVelocity by remember { mutableFloatStateOf(0f) }
        // Finger-driven progress is written to plain float state while dragging so each drag
        // delta avoids launching a coroutine and acquiring the Animatable mutex.
        val dragProgress = remember { mutableFloatStateOf(0f) }
        val isDraggingState = rememberUpdatedState(isDraggingDrawer)
        val currentDrawerProgress: () -> Float = remember(drawerProgress) {
            {
                val raw = if (isDraggingState.value) dragProgress.floatValue else drawerProgress.value
                raw.coerceIn(0f, 1f)
            }
        }
        val drawerLayerVisibleState = remember(currentDrawerProgress) {
            derivedStateOf { currentDrawerProgress() > 0.001f }
        }
        var drawerWarmedUp by remember { mutableStateOf(false) }
        LaunchedEffect(Unit) {
            // Let HomeScreen draw its first frame before pre-composing the drawer off-screen.
            withFrameNanos { }
            delay(120)
            drawerWarmedUp = true
        }

        LaunchedEffect(activeOverlay) {
            if (activeOverlay == LauncherOverlay.DRAWER) {
                if (!isDraggingDrawer) {
                    val releaseVelocity = pendingReleaseVelocity
                    pendingReleaseVelocity = 0f
                    val initialVelocity = (-releaseVelocity / travelPx).coerceIn(0f, 8f)
                    drawerProgress.animateTo(
                        targetValue = 1f,
                        animationSpec = spring(stiffness = 620f, dampingRatio = 0.92f),
                        initialVelocity = initialVelocity
                    )
                }
            } else if (!isDraggingDrawer && drawerProgress.value > 0f) {
                drawerProgress.animateTo(
                    targetValue = 0f,
                    animationSpec = tween(durationMillis = 150)
                )
            }
        }

        // One drag controller for home and drawer, so a drawer icon can be carried onto home.
        val iconDragController = remember { HomeDragController() }
        SideEffect {
            iconDragController.onHandOffToHome = {
                // Slide the drawer away under the finger; it closes for real when the drag ends.
                coroutineScope.launch {
                    drawerProgress.animateTo(0f, tween(durationMillis = 220))
                }
            }
            iconDragController.onDragFinished = { handedOff ->
                if (handedOff && viewModel.uiState.value.activeOverlay == LauncherOverlay.DRAWER) {
                    closeOverlay()
                }
            }
        }

        val otherOverlayActive = activeOverlay == LauncherOverlay.SETTINGS ||
            activeOverlay == LauncherOverlay.HIDDEN_VAULT
        val otherOverlayHomeAlpha = animateFloatAsState(
            targetValue = if (otherOverlayActive) 0f else 1f,
            animationSpec = tween(durationMillis = 140),
            label = "otherOverlayHomeAlpha"
        )
        val homeTravelPx = with(density) { 28.dp.toPx() }
        val drawerContentTravelPx = with(density) { 96.dp.toPx() }
        val homeModifier = Modifier
            .fillMaxSize()
            .graphicsLayer {
                val p = currentDrawerProgress()
                translationY = -p * homeTravelPx
                alpha = (otherOverlayHomeAlpha.value * (1f - p)).coerceIn(0f, 1f)
            }

        Box(
            Modifier
                .fillMaxSize()
                .onSizeChanged { containerHeightPx = it.height.toFloat() }
        ) {
            HomeScreen(
                uiState = uiState,
                appRepository = appRepository,
                editingWidgetId = editingWidgetId,
                getOrCreateHostView = ::getOrCreateWidgetHostView,
                onEnterWidgetEditMode = { id ->
                    haptics.feedback(uiState.settings)
                    editingWidgetId = id
                },
                onExitWidgetEditMode = { editingWidgetId = null },
                onPickWidget = ::startAddWidget,
                onUpdateWidget = viewModel::updateHomeWidget,
                onRemoveWidget = ::removeWidget,
                onConfigureWidget = { widgetId, info ->
                    launchWidgetConfigure(widgetId, info, isNew = false)
                },
                onAddAppToHome = viewModel::addAppToHome,
                onAddShortcutToHome = viewModel::addShortcutToHome,
                onLaunchHomeShortcut = viewModel::launchHomeShortcut,
                onUpdateHomeShortcut = viewModel::updateHomeShortcut,
                onRemoveHomeShortcut = viewModel::removeHomeShortcut,
                onCreateHomeFolder = viewModel::createHomeFolder,
                onUpdateHomeFolder = viewModel::updateHomeFolder,
                onRenameHomeFolder = viewModel::renameHomeFolder,
                onSetHomeFolderColor = viewModel::setHomeFolderColor,
                onDeleteHomeFolder = viewModel::deleteHomeFolder,
                onAddAppToHomeFolder = viewModel::addAppToHomeFolder,
                onRemoveAppFromHomeFolder = viewModel::removeAppFromHomeFolder,
                onReorderHomeFolderApp = viewModel::reorderHomeFolderApp,
                onSortHomeFolderApps = viewModel::sortHomeFolderApps,
                onMoveHomeShortcutIntoFolder = viewModel::moveHomeShortcutIntoFolder,
                onCreateHomeFolderFromShortcut = viewModel::createHomeFolderFromShortcut,
                onCreateDockFolder = viewModel::createDockFolder,
                onMoveDockAppIntoFolder = viewModel::moveDockAppIntoFolder,
                onMoveDockFolderToHome = viewModel::moveDockFolderToHome,
                onMoveHomeFolderToDock = { id -> viewModel.moveHomeFolderToDock(id) },
                onApplyHomeDrop = viewModel::applyHomeDrop,
                externalDragController = iconDragController,
                onOpenDrawer = {
                    editingWidgetId = null
                    viewModel.openDrawer()
                },
                onOpenSettings = {
                    editingWidgetId = null
                    viewModel.openSettings()
                },
                onOpenSettingsRoute = { route ->
                    editingWidgetId = null
                    viewModel.openSettings(route)
                },
                onLaunchApp = viewModel::launchApp,
                onLaunchShortcut = viewModel::launchShortcut,
                onMoveCategory = viewModel::moveAppToCategory,
                onMoveCategoryId = viewModel::moveAppToCategoryId,
                onRenameApp = viewModel::setAppCustomLabel,
                onEditAppIcon = viewModel::setAppCustomIcon,
                onRequestHideApp = { app -> pendingHideApp = app },
                onOpenAppInfo = appRepository::openAppInfo,
                onRequestUninstall = appRepository::requestUninstall,
                onGesture = { action, targetPackage ->
                    if (action != GestureAction.NONE) {
                        triggerHaptic()
                    }
                    viewModel.handleGesture(action, targetPackage)
                },
                onSetDockSlot = viewModel::setDockSlot,
                onOpenWallpaper = appRepository::openWallpaperPicker,
                onOpenDefaultLauncherSettings = appRepository::openDefaultLauncherSettings,
                onHapticFeedback = triggerHaptic,
                onDrawerDragStart = {
                    dragProgress.floatValue = drawerProgress.value
                    isDraggingDrawer = true
                    pendingReleaseVelocity = 0f
                    if (drawerProgress.isRunning) {
                        coroutineScope.launch { drawerProgress.stop() }
                    }
                    editingWidgetId = null
                    viewModel.prepareDrawerForDrag()
                },
                onDrawerDragProgress = { progress ->
                    dragProgress.floatValue = progress
                },
                onDrawerDragEnd = { shouldOpen, velocityY ->
                    // Hand the finger position back to the Animatable before any settle animation.
                    val releasedAt = dragProgress.floatValue
                    coroutineScope.launch(start = CoroutineStart.UNDISPATCHED) {
                        drawerProgress.snapTo(releasedAt)
                    }
                    isDraggingDrawer = false
                    if (shouldOpen) {
                        pendingReleaseVelocity = velocityY
                    } else {
                        val cancelVelocity = (-velocityY / travelPx).coerceIn(-8f, 0f)
                        coroutineScope.launch {
                            drawerProgress.animateTo(
                                targetValue = 0f,
                                animationSpec = spring(stiffness = 600f, dampingRatio = 0.92f),
                                initialVelocity = cancelVelocity
                            )
                        }
                    }
                },
                modifier = homeModifier
            )

            val isDrawerOverlayActive = activeOverlay == LauncherOverlay.DRAWER
            val keepDrawerMounted = drawerWarmedUp || isDrawerOverlayActive || drawerLayerVisibleState.value
            if (keepDrawerMounted) {
                val drawerContainerModifier = Modifier
                    .fillMaxSize()
                    .zIndex(1f)
                    .layout { measurable, constraints ->
                        val placeable = measurable.measure(constraints)
                        layout(constraints.maxWidth, constraints.maxHeight) {
                            if (isDrawerOverlayActive || drawerLayerVisibleState.value) {
                                placeable.place(0, 0)
                            }
                        }
                    }
                    .let { mod ->
                        if (isDrawerOverlayActive) {
                            mod.pointerInput(Unit) {
                                awaitPointerEventScope {
                                    while (true) awaitPointerEvent()
                                }
                            }
                        } else {
                            mod
                        }
                    }
                Box(modifier = drawerContainerModifier) {
                    AppDrawerSheet(
                        uiState = uiState,
                        appRepository = appRepository,
                        onClose = ::closeOverlay,
                        onSelectCategory = viewModel::selectCategory,
                        onSelectCategoryId = viewModel::selectCategoryId,
                        onSearchQueryChange = viewModel::updateSearchQuery,
                        onClearSearchFocusRequest = viewModel::clearSearchFocusRequest,
                        onLaunchApp = viewModel::launchApp,
                        onLaunchShortcut = viewModel::launchShortcut,
                        onAddAppToHome = viewModel::addAppToHome,
                        onAddShortcutToHome = viewModel::addShortcutToHome,
                        onMoveCategory = viewModel::moveAppToCategory,
                        onMoveCategoryId = viewModel::moveAppToCategoryId,
                        onRenameApp = viewModel::setAppCustomLabel,
                        onEditAppIcon = viewModel::setAppCustomIcon,
                        onPinToDock = viewModel::pinAppToDock,
                        onRequestHideApp = { app -> pendingHideApp = app },
                        onOpenAppInfo = appRepository::openAppInfo,
                        onRequestUninstall = appRepository::requestUninstall,
                        onCreateFolder = viewModel::createFolder,
                        onCreateFolderInCategory = viewModel::createFolderInCategory,
                        onRenameFolder = viewModel::renameFolder,
                        onSetFolderColor = viewModel::setDrawerFolderColor,
                        onDeleteFolder = viewModel::deleteFolder,
                        onAddAppToFolder = viewModel::addAppToFolder,
                        onRemoveAppFromFolder = viewModel::removeAppFromFolder,
                        onReorderFolderApp = viewModel::reorderFolderApp,
                        onSortFolderApps = viewModel::sortFolderApps,
                        onEnableCustomOrder = viewModel::enableCustomOrderForCategory,
                        onEnableCustomOrderById = viewModel::enableCustomOrderForCategoryId,
                        onReorderCategoryEntry = viewModel::reorderCategoryEntry,
                        onReorderCategoryEntryById = viewModel::reorderCategoryEntryById,
                        onResetCategoryAutoSort = viewModel::resetCategoryToAutoSort,
                        onResetCategoryAutoSortById = viewModel::resetCategoryToAutoSortById,
                        onAddCustomCategory = viewModel::addCustomCategory,
                        onRenameCategory = viewModel::renameCategory,
                        onSetCategoryIcon = viewModel::setCategoryIcon,
                        onHideCategory = { catId ->
                            viewModel.updateSettings { current ->
                                if (current.visibleDrawerCategories.size > 1) {
                                    current.copy(hiddenCategoryIds = current.hiddenCategoryIds + catId)
                                } else {
                                    current
                                }
                            }
                        },
                        onRemoveCustomCategory = viewModel::removeCustomCategory,
                        onOpenHiddenVault = ::openVault,
                        onOpenSettings = viewModel::openSettings,
                        onHapticFeedback = triggerHaptic,
                        scrimAlphaMultiplier = currentDrawerProgress,
                        contentAlpha = currentDrawerProgress,
                        contentTranslationY = { (1f - currentDrawerProgress()) * drawerContentTravelPx },
                        modifier = Modifier.fillMaxSize(),
                        dragController = iconDragController
                    )
                }
            }

            Box(Modifier.fillMaxSize().zIndex(1.5f)) {
                val hiddenPackages = remember(uiState.hiddenApps) { uiState.hiddenApps.map { it.packageName }.toSet() }
                HomeDragOverlay(
                    controller = iconDragController,
                    iconSize = 52.dp,
                    icon = { payload, size ->
                        DragPayloadIcon(
                            payload = payload,
                            uiState = uiState,
                            hiddenPackages = hiddenPackages,
                            appRepository = appRepository,
                            size = size
                        )
                    }
                )
            }

            LauncherLayer(activeOverlay == LauncherOverlay.HIDDEN_VAULT) {
                HiddenAppsOverlay(
                    uiState = uiState,
                    appRepository = appRepository,
                    activity = this@MainActivity,
                    session = session,
                    onClose = ::closeOverlay,
                    onLock = ::lockVault,
                    onSetupKey = { rawKey ->
                        if (isActiveVaultSession(session)) {
                            viewModel.setupVaultKey(rawKey) {
                                if (!isActiveVaultSession(session)) viewModel.lockVault()
                            }
                        }
                    },
                    onVerifyKey = { rawKey, onResult ->
                        if (isActiveVaultSession(session)) {
                            viewModel.verifyVaultKey(rawKey) { verified ->
                                if (isActiveVaultSession(session)) {
                                    onResult(verified)
                                } else if (verified) {
                                    viewModel.lockVault()
                                }
                            }
                        }
                    },
                    onBiometricAuthenticated = {
                        if (isActiveVaultSession(session)) viewModel.onBiometricAuthenticated()
                    },
                    onUpdateSettings = viewModel::updateSettings,
                    onLaunchApp = viewModel::launchApp,
                    onLaunchShortcut = viewModel::launchShortcut,
                    onHideApp = viewModel::hideApp,
                    onUnhideApp = viewModel::unhideApp,
                    onOpenAppInfo = appRepository::openAppInfo,
                    onRequestUninstall = appRepository::requestUninstall
                )
            }

            LauncherLayer(activeOverlay == LauncherOverlay.SETTINGS) {
                SettingsOverlay(
                    uiState = uiState,
                    appRepository = appRepository,
                    supportsWallpaperColors = wallpaperSupported,
                    supportsVibration = vibrationSupported,
                    supportsAmplitudeControl = amplitudeSupported,
                    onVibrationPreview = { ms, amp -> haptics.preview(ms, amp) },
                    onClose = ::closeOverlay,
                    onUpdateSettings = viewModel::updateSettings,
                    onUpdateIconAppearance = viewModel::updateIconAppearance,
                    onResetCategories = viewModel::resetCategories,
                    onOpenWallpaper = appRepository::openWallpaperPicker,
                    onOpenDefaultLauncherSettings = appRepository::openDefaultLauncherSettings,
                    onOpenHiddenVault = ::openVault,
                    onChangeVaultKey = ::changeVaultKey,
                    onHideApp = viewModel::hideApp,
                    onUnhideApp = viewModel::unhideApp,
                    onExportBackup = { uri, format -> viewModel.exportBackup(uri, format) },
                    onImportBackup = viewModel::importBackup,
                    onShowStatus = viewModel::showStatus
                )
            }

            pendingHideApp?.let { targetApp ->
                HideAppAuthDialog(
                    app = targetApp,
                    isVaultConfigured = uiState.isVaultConfigured,
                    settings = uiState.settings,
                    activity = this@MainActivity,
                    onDismiss = { pendingHideApp = null },
                    onSetupKeyAndHide = { rawKey ->
                        lifecycleScope.launch {
                            preferences.setVaultKey(rawKey)
                            pendingHideApp = null
                            viewModel.hideApp(targetApp.packageName)
                        }
                    },
                    onVerifyKey = { rawKey, onResult ->
                        lifecycleScope.launch {
                            val ok = preferences.verifyVaultKey(rawKey)
                            onResult(ok)
                        }
                    },
                    onConfirmedHide = {
                        pendingHideApp = null
                        viewModel.hideApp(targetApp.packageName)
                    }
                )
            }

            val statusMessage = uiState.statusMessage
            LaunchedEffect(statusMessage) {
                if (statusMessage != null) {
                    delay(2_200)
                    if (viewModel.uiState.value.statusMessage == statusMessage) viewModel.clearStatus()
                }
            }
            if (statusMessage != null) {
                Surface(
                    shape = RoundedCornerShape(24.dp),
                    color = MaterialTheme.colorScheme.inverseSurface,
                    contentColor = MaterialTheme.colorScheme.inverseOnSurface,
                    tonalElevation = 6.dp,
                    shadowElevation = 6.dp,
                    modifier = Modifier.align(Alignment.TopCenter)
                        .zIndex(2f)
                        .safeDrawingPadding()
                        .padding(
                            start = 16.dp,
                            end = 16.dp,
                            top = if (activeOverlay == LauncherOverlay.NONE) 12.dp else 64.dp
                        )
                        .semantics { liveRegion = LiveRegionMode.Polite }
                ) {
                    Text(
                        text = statusMessage,
                        style = MaterialTheme.typography.labelLarge,
                        modifier = Modifier.padding(horizontal = 18.dp, vertical = 10.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun LauncherLayer(
    visible: Boolean,
    content: @Composable () -> Unit
) {
    AnimatedVisibility(
        visible = visible,
        modifier = Modifier.zIndex(if (visible) 1f else 0f),
        enter = fadeIn(tween(140)) + slideInVertically(
            animationSpec = spring(stiffness = 750f, dampingRatio = 0.92f)
        ) { it / 12 },
        exit = fadeOut(tween(110)) + slideOutVertically(
            animationSpec = tween(130)
        ) { it / 12 }
    ) {
        Box(
            modifier = Modifier.fillMaxSize().pointerInput(Unit) {
                awaitPointerEventScope {
                    while (true) awaitPointerEvent()
                }
            }
        ) {
            content()
        }
    }
}
