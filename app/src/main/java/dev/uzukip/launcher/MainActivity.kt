package dev.uzukip.launcher

import android.app.Activity
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProviderInfo
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.os.Build
import android.os.Bundle
import androidx.activity.SystemBarStyle
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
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
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.blur
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import androidx.core.content.ContextCompat
import androidx.fragment.app.FragmentActivity
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.lifecycleScope
import dev.uzukip.launcher.data.LauncherPreferencesRepository
import dev.uzukip.launcher.diagnostics.CrashLogStore
import dev.uzukip.launcher.model.AppInfo
import dev.uzukip.launcher.model.DrawerTransitionStyle
import dev.uzukip.launcher.model.HomeWidgetItem
import dev.uzukip.launcher.model.LauncherOverlay
import dev.uzukip.launcher.model.StatusBarIconStyle
import dev.uzukip.launcher.platform.AndroidHaptics
import dev.uzukip.launcher.platform.MatchSystemBarsToTheme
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
            viewModel.refreshApps()
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        CrashLogStore.log("MainActivity", "onCreate savedState=${savedInstanceState != null}")
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT)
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
                lockPortrait = uiState.settings.lockPortrait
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
        widgetHostViews.clear()
        runCatching { unregisterReceiver(packageReceiver) }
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

        val transitionStyle = uiState.settings.drawerTransitionStyle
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

        LaunchedEffect(activeOverlay, transitionStyle) {
            if (activeOverlay == LauncherOverlay.DRAWER) {
                if (!isDraggingDrawer) {
                    val releaseVelocity = pendingReleaseVelocity
                    pendingReleaseVelocity = 0f
                    if (transitionStyle == DrawerTransitionStyle.NONE && drawerProgress.value <= 0.001f) {
                        drawerProgress.snapTo(1f)
                    } else {
                        val initialVelocity = (-releaseVelocity / travelPx).coerceIn(0f, 8f)
                        drawerProgress.animateTo(
                            targetValue = 1f,
                            animationSpec = spring(stiffness = 620f, dampingRatio = 0.92f),
                            initialVelocity = initialVelocity
                        )
                    }
                }
            } else if (!isDraggingDrawer && drawerProgress.value > 0f) {
                if (transitionStyle == DrawerTransitionStyle.NONE) {
                    drawerProgress.snapTo(0f)
                } else {
                    drawerProgress.animateTo(
                        targetValue = 0f,
                        animationSpec = tween(durationMillis = 150)
                    )
                }
            }
        }

        val p = drawerProgress.value.coerceIn(0f, 1f)
        val otherOverlayActive = activeOverlay == LauncherOverlay.SETTINGS ||
            activeOverlay == LauncherOverlay.HIDDEN_VAULT
        val otherOverlayHomeAlpha by animateFloatAsState(
            targetValue = if (otherOverlayActive) 0f else 1f,
            animationSpec = tween(durationMillis = if (transitionStyle == DrawerTransitionStyle.NONE) 0 else 140),
            label = "otherOverlayHomeAlpha"
        )
        val drawerHomeAlpha = when (transitionStyle) {
            DrawerTransitionStyle.BLUR -> 1f - 0.55f * p
            else -> 1f - p
        }
        val homeAlpha = (otherOverlayHomeAlpha * drawerHomeAlpha).coerceIn(0f, 1f)
        val homeScale = if (transitionStyle == DrawerTransitionStyle.ZOOM) 1f - 0.06f * p else 1f
        val homeTranslationY = if (transitionStyle == DrawerTransitionStyle.FADE) {
            -p * with(density) { 28.dp.toPx() }
        } else {
            0f
        }
        val homeBlur = if (transitionStyle == DrawerTransitionStyle.BLUR) (16f * p).dp else 0.dp
        val homeModifier = Modifier
            .fillMaxSize()
            .graphicsLayer {
                scaleX = homeScale
                scaleY = homeScale
                translationY = homeTranslationY
            }
            .let { mod ->
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && homeBlur > 0.dp) {
                    mod.blur(homeBlur)
                } else {
                    mod
                }
            }
            .alpha(homeAlpha)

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
                onGesture = viewModel::handleGesture,
                onSetDockSlot = viewModel::setDockSlot,
                onOpenWallpaper = appRepository::openWallpaperPicker,
                onOpenDefaultLauncherSettings = appRepository::openDefaultLauncherSettings,
                onHapticFeedback = triggerHaptic,
                onDrawerDragStart = {
                    isDraggingDrawer = true
                    pendingReleaseVelocity = 0f
                    editingWidgetId = null
                    viewModel.prepareDrawerForDrag()
                },
                onDrawerDragProgress = { progress ->
                    coroutineScope.launch(start = CoroutineStart.UNDISPATCHED) {
                        drawerProgress.snapTo(progress)
                    }
                },
                onDrawerDragEnd = { shouldOpen, velocityY ->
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

            val showDrawerLayer = activeOverlay == LauncherOverlay.DRAWER || p > 0.001f
            if (showDrawerLayer) {
                val drawerContentAlpha = p
                val drawerContentTranslationY = when {
                    transitionStyle == DrawerTransitionStyle.NONE && !isDraggingDrawer -> 0f
                    transitionStyle == DrawerTransitionStyle.ZOOM -> (1f - p) * with(density) { 48.dp.toPx() }
                    transitionStyle == DrawerTransitionStyle.BLUR -> (1f - p) * with(density) { 56.dp.toPx() }
                    else -> (1f - p) * with(density) { 96.dp.toPx() }
                }
                val drawerScale = if (transitionStyle == DrawerTransitionStyle.ZOOM) {
                    0.92f + 0.08f * p
                } else {
                    1f
                }
                val drawerContainerModifier = Modifier
                    .fillMaxSize()
                    .zIndex(1f)
                    .let { mod ->
                        if (activeOverlay == LauncherOverlay.DRAWER) {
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
                        scrimAlphaMultiplier = p,
                        contentAlpha = drawerContentAlpha,
                        contentTranslationY = drawerContentTranslationY,
                        contentScale = drawerScale,
                        modifier = Modifier.fillMaxSize()
                    )
                }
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
                    onExportBackup = viewModel::exportBackup,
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
    transitionStyle: DrawerTransitionStyle = DrawerTransitionStyle.FADE,
    content: @Composable () -> Unit
) {
    val enter = when (transitionStyle) {
        DrawerTransitionStyle.NONE -> EnterTransition.None
        DrawerTransitionStyle.ZOOM -> fadeIn(tween(140)) + scaleIn(
            initialScale = 0.92f,
            animationSpec = spring(stiffness = 750f, dampingRatio = 0.9f)
        )
        DrawerTransitionStyle.BLUR -> fadeIn(tween(160))
        DrawerTransitionStyle.FADE -> fadeIn(tween(140)) + slideInVertically(
            animationSpec = spring(stiffness = 750f, dampingRatio = 0.92f)
        ) { it / 12 }
    }
    val exit = when (transitionStyle) {
        DrawerTransitionStyle.NONE -> ExitTransition.None
        DrawerTransitionStyle.ZOOM -> fadeOut(tween(110)) + scaleOut(
            targetScale = 0.94f,
            animationSpec = tween(120)
        )
        DrawerTransitionStyle.BLUR -> fadeOut(tween(120))
        DrawerTransitionStyle.FADE -> fadeOut(tween(110)) + slideOutVertically(
            animationSpec = tween(130)
        ) { it / 12 }
    }
    AnimatedVisibility(
        visible = visible,
        modifier = Modifier.zIndex(if (visible) 1f else 0f),
        enter = enter,
        exit = exit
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
