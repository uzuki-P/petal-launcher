package dev.uzukip.launcher.ui.settings

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.ArrowForwardIos
import androidx.compose.material.icons.rounded.Apps
import androidx.compose.material.icons.rounded.ArrowDropDown
import androidx.compose.material.icons.rounded.AutoAwesomeMosaic
import androidx.compose.material.icons.rounded.Backup
import androidx.compose.material.icons.rounded.Block
import androidx.compose.material.icons.rounded.BugReport
import androidx.compose.material.icons.rounded.Build
import androidx.compose.material.icons.rounded.Call
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.PlayCircle
import androidx.compose.material.icons.rounded.Public
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.SportsEsports
import androidx.compose.material.icons.rounded.TouchApp
import androidx.compose.material.icons.rounded.Wallpaper
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.rememberTopAppBarState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.LocalLifecycleOwner
import dev.uzukip.launcher.BuildConfig
import dev.uzukip.launcher.data.AppRepository
import dev.uzukip.launcher.data.BackupExportFormat
import dev.uzukip.launcher.data.SecurityHelper
import dev.uzukip.launcher.diagnostics.CrashLogStore
import dev.uzukip.launcher.diagnostics.CrashReport
import dev.uzukip.launcher.model.AppInfo
import dev.uzukip.launcher.model.CategoryBarPosition
import dev.uzukip.launcher.model.ColorSource
import dev.uzukip.launcher.model.CustomThemeColors
import dev.uzukip.launcher.model.FolderBackgroundMode
import dev.uzukip.launcher.model.FolderDialogStyle
import dev.uzukip.launcher.model.FolderPreviewStyle
import dev.uzukip.launcher.model.GestureAction
import dev.uzukip.launcher.model.GestureGuideStyle
import dev.uzukip.launcher.model.IconAppearanceConfig
import dev.uzukip.launcher.model.IconBackgroundMode
import dev.uzukip.launcher.model.IconShape
import dev.uzukip.launcher.model.LauncherOverlay
import dev.uzukip.launcher.model.LauncherSettings
import dev.uzukip.launcher.model.SettingsRoute
import dev.uzukip.launcher.model.RefreshRateMode
import dev.uzukip.launcher.model.StatusBarIconStyle
import dev.uzukip.launcher.model.StatusBarVisibility
import dev.uzukip.launcher.model.SurfaceStyle
import dev.uzukip.launcher.model.ThemeMode
import dev.uzukip.launcher.model.VibrationStrength
import dev.uzukip.launcher.platform.NotificationBadgeStore
import dev.uzukip.launcher.ui.LauncherUiState
import dev.uzukip.launcher.ui.components.SmartPickerActionRow
import dev.uzukip.launcher.ui.components.SmartPickerDialog
import dev.uzukip.launcher.ui.components.SmartPickerSectionHeader
import dev.uzukip.launcher.ui.components.SmartPickerSectionPill
import dev.uzukip.launcher.ui.components.verticalScrollEdgeShadows
import dev.uzukip.launcher.ui.hidden.VaultKeyField
import dev.uzukip.launcher.ui.hidden.vaultKeyValidation
import dev.uzukip.launcher.ui.icons.AdaptiveAppIcon
import dev.uzukip.launcher.ui.icons.toComposeShape
import dev.uzukip.launcher.ui.icons.LauncherIconGlyphs
import dev.uzukip.launcher.ui.theme.GlassColors
import dev.uzukip.launcher.ui.theme.launcherSurface
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.roundToInt

private enum class SettingsSection(val title: String) {
    HOME("Settings"),
    GLOBAL_APPEARANCE("Global appearance"),
    ICONS("Icon appearance"),
    GESTURES("Gestures"),
    BACKUP("Backup"),
    HOME_SCREEN("Home screen"),
    APP_PAGE("App page"),
    SECURITY("Security and privacy"),
    MANAGE_HIDDEN_APPS("Manage hidden apps"),
    TROUBLESHOOTING("Troubleshooting")
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun SettingsOverlay(
    uiState: LauncherUiState,
    appRepository: AppRepository,
    supportsWallpaperColors: Boolean,
    supportsVibration: Boolean,
    supportsAmplitudeControl: Boolean,
    onVibrationPreview: (durationMs: Int, amplitude: Int) -> Unit,
    onClose: () -> Unit,
    onUpdateSettings: ((LauncherSettings) -> LauncherSettings) -> Unit,
    onUpdateIconAppearance: ((IconAppearanceConfig) -> IconAppearanceConfig) -> Unit,
    onResetCategories: () -> Unit,
    onOpenWallpaper: () -> Unit,
    onOpenDefaultLauncherSettings: () -> Unit,
    onOpenHiddenVault: () -> Unit,
    onChangeVaultKey: (String?, String, (String?) -> Unit) -> Unit,
    onHideApp: (String) -> Unit,
    onUnhideApp: (String) -> Unit,
    onExportBackup: (Uri, BackupExportFormat) -> Unit,
    onImportBackup: (Uri) -> Unit,
    onShowStatus: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val settings = uiState.settings
    val isActive = uiState.activeOverlay == LauncherOverlay.SETTINGS
    val initialSection = remember(uiState.initialSettingsRoute) {
        when (uiState.initialSettingsRoute) {
            SettingsRoute.HOME -> SettingsSection.HOME
            SettingsRoute.APPEARANCE -> SettingsSection.GLOBAL_APPEARANCE
            SettingsRoute.ICONS -> SettingsSection.ICONS
            SettingsRoute.GESTURES -> SettingsSection.GESTURES
            SettingsRoute.BACKUP -> SettingsSection.BACKUP
            SettingsRoute.HOME_SCREEN -> SettingsSection.HOME_SCREEN
            SettingsRoute.DRAWER -> SettingsSection.APP_PAGE
            SettingsRoute.SECURITY -> SettingsSection.SECURITY
            SettingsRoute.TROUBLESHOOTING -> SettingsSection.TROUBLESHOOTING
            SettingsRoute.VERSION_INFO -> SettingsSection.HOME
        }
    }
    var currentSection by rememberSaveable { mutableStateOf(initialSection) }
    var searchQuery by rememberSaveable { mutableStateOf("") }
    androidx.compose.runtime.LaunchedEffect(isActive, initialSection) {
        if (isActive) {
            currentSection = initialSection
        } else {
            searchQuery = ""
        }
    }
    var iconReturnSection by rememberSaveable { mutableStateOf(SettingsSection.GLOBAL_APPEARANCE) }
    var showChangeKey by remember { mutableStateOf(false) }
    val homeScrollState = rememberScrollState()
    val motion = MaterialTheme.motionScheme
    val towardEnd = if (LocalLayoutDirection.current == LayoutDirection.Ltr) 1 else -1

    val parentSectionOf: (SettingsSection) -> SettingsSection = { section ->
        when (section) {
            SettingsSection.ICONS -> iconReturnSection
            SettingsSection.MANAGE_HIDDEN_APPS -> SettingsSection.SECURITY
            else -> SettingsSection.HOME
        }
    }

    val routeToSection: (SettingsRoute) -> SettingsSection = { route ->
        when (route) {
            SettingsRoute.HOME, SettingsRoute.VERSION_INFO -> SettingsSection.HOME
            SettingsRoute.APPEARANCE -> SettingsSection.GLOBAL_APPEARANCE
            SettingsRoute.ICONS -> SettingsSection.ICONS
            SettingsRoute.GESTURES -> SettingsSection.GESTURES
            SettingsRoute.BACKUP -> SettingsSection.BACKUP
            SettingsRoute.HOME_SCREEN -> SettingsSection.HOME_SCREEN
            SettingsRoute.DRAWER -> SettingsSection.APP_PAGE
            SettingsRoute.SECURITY -> SettingsSection.SECURITY
            SettingsRoute.TROUBLESHOOTING -> SettingsSection.TROUBLESHOOTING
        }
    }

    BackHandler(enabled = isActive && (currentSection != SettingsSection.HOME || searchQuery.isNotBlank())) {
        if (currentSection != SettingsSection.HOME) {
            currentSection = parentSectionOf(currentSection)
        } else {
            searchQuery = ""
        }
    }

    AnimatedContent(
        targetState = currentSection,
        modifier = modifier
            .fillMaxSize()
            .clipToBounds()
            .background(MaterialTheme.colorScheme.surface),
        transitionSpec = {
            val goingBack = targetState == SettingsSection.HOME ||
                (initialState == SettingsSection.ICONS && targetState == iconReturnSection) ||
                (initialState == SettingsSection.MANAGE_HIDDEN_APPS && targetState == SettingsSection.SECURITY)
            val direction = if (goingBack) -towardEnd else towardEnd
            val enter = fadeIn(motion.fastEffectsSpec()) +
                slideInHorizontally(motion.defaultSpatialSpec()) { direction * it / 8 }
            val exit = fadeOut(motion.fastEffectsSpec()) +
                slideOutHorizontally(motion.defaultSpatialSpec()) { -direction * it / 8 }
            enter togetherWith exit
        },
        label = "Settings navigation"
    ) { section ->
        val isHome = section == SettingsSection.HOME
        val isHomeScreenSection = section == SettingsSection.HOME_SCREEN
        val scrollState = if (isHome) homeScrollState else rememberScrollState()
        var homePreviewDockIconSize by remember(settings.dockIconSizeDp) {
            mutableIntStateOf(settings.dockIconSizeDp.coerceIn(38, 60))
        }
        val navigationIcon: @Composable () -> Unit = {
            IconButton(onClick = {
                if (isHome) onClose() else currentSection = parentSectionOf(section)
            }) {
                Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back")
            }
        }
        Scaffold(
            modifier = Modifier
                .fillMaxSize()
                .then(
                    if (isHomeScreenSection) {
                        Modifier.graphicsLayer(compositingStrategy = CompositingStrategy.Offscreen)
                    } else {
                        Modifier
                    }
                ),
            containerColor = MaterialTheme.colorScheme.surface,
            topBar = {
                TopAppBar(
                    title = { Text(section.title) },
                    navigationIcon = navigationIcon
                )
            }
        ) { innerPadding ->
            val useVerticalScroll = section != SettingsSection.MANAGE_HIDDEN_APPS
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
                    .consumeWindowInsets(innerPadding)
                    .imePadding()
            ) {
                if (isHomeScreenSection) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 6.dp)
                    ) {
                        HomeDockPreviewCard(
                            uiState = uiState,
                            appRepository = appRepository,
                            previewIconSizeDp = homePreviewDockIconSize
                        )
                    }
                }
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f)
                        .then(
                            if (useVerticalScroll) {
                                Modifier
                                    .verticalScrollEdgeShadows(scrollState)
                                    .verticalScroll(scrollState)
                            } else {
                                Modifier
                            }
                        )
                        .padding(
                            horizontal = if (isHome) 0.dp else 16.dp,
                            vertical = if (isHome) 4.dp else 10.dp
                        ),
                    verticalArrangement = Arrangement.spacedBy(if (isHome) 4.dp else 14.dp)
                ) {
                when (section) {
                    SettingsSection.HOME -> SettingsHome(
                        uiState = uiState,
                        supportsWallpaperColors = supportsWallpaperColors,
                        searchQuery = searchQuery,
                        onSearchQueryChange = { searchQuery = it },
                        onNavigate = { currentSection = it },
                        onNavigateRoute = { route ->
                            val target = routeToSection(route)
                            if (target == SettingsSection.ICONS) {
                                iconReturnSection = SettingsSection.HOME
                            }
                            currentSection = target
                        },
                        onOpenWallpaper = onOpenWallpaper
                    )
                    SettingsSection.GLOBAL_APPEARANCE -> GlobalAppearanceSettings(
                        settings = settings,
                        supportsWallpaperColors = supportsWallpaperColors,
                        supportsVibration = supportsVibration,
                        supportsAmplitudeControl = supportsAmplitudeControl,
                        onVibrationPreview = onVibrationPreview,
                        onOpenIconAppearance = {
                            iconReturnSection = SettingsSection.GLOBAL_APPEARANCE
                            currentSection = SettingsSection.ICONS
                        },
                        onUpdateSettings = onUpdateSettings
                    )
                    SettingsSection.ICONS -> IconAppearanceControls(uiState, appRepository, onUpdateIconAppearance)
                    SettingsSection.GESTURES -> GestureSettings(
                        uiState = uiState,
                        appRepository = appRepository,
                        onUpdateSettings = onUpdateSettings
                    )
                    SettingsSection.BACKUP -> BackupSettings(
                        onExportBackup = onExportBackup,
                        onImportBackup = onImportBackup
                    )
                    SettingsSection.HOME_SCREEN -> HomeScreenSettings(
                        uiState = uiState,
                        dockIconSize = homePreviewDockIconSize,
                        onDockIconSizeChange = { homePreviewDockIconSize = it },
                        onUpdateSettings = onUpdateSettings,
                        onOpenIconAppearance = {
                            iconReturnSection = SettingsSection.HOME_SCREEN
                            currentSection = SettingsSection.ICONS
                        }
                    )
                    SettingsSection.APP_PAGE -> DrawerSettings(
                        uiState = uiState,
                        appRepository = appRepository,
                        onUpdateSettings = onUpdateSettings,
                        onResetCategories = onResetCategories
                    )
                    SettingsSection.SECURITY -> SecuritySettings(
                        settings = settings,
                        hiddenCount = uiState.hiddenApps.size,
                        onUpdateSettings = onUpdateSettings,
                        onOpenHiddenVault = onOpenHiddenVault,
                        onManageHiddenApps = {
                            if (uiState.isVaultConfigured && !uiState.isVaultUnlocked) {
                                onOpenHiddenVault()
                            } else {
                                currentSection = SettingsSection.MANAGE_HIDDEN_APPS
                            }
                        },
                        onChangeVaultKey = { showChangeKey = true }
                    )
                    SettingsSection.MANAGE_HIDDEN_APPS -> ManageHiddenAppsSettings(
                        uiState = uiState,
                        appRepository = appRepository,
                        onHideApp = onHideApp,
                        onUnhideApp = onUnhideApp
                    )
                    SettingsSection.TROUBLESHOOTING -> TroubleshootingSettings(
                        diagnosticLoggingEnabled = uiState.settings.diagnosticLoggingEnabled,
                        onToggleDiagnosticLogging = { enabled ->
                            onUpdateSettings { it.copy(diagnosticLoggingEnabled = enabled) }
                        },
                        onOpenDefaultLauncherSettings = onOpenDefaultLauncherSettings,
                        onShowStatus = onShowStatus
                    )
                }
            }
            }
        }
    }

    if (showChangeKey && isActive) {
        ChangeVaultKeyDialog(
            configured = uiState.isVaultConfigured,
            onDismiss = { showChangeKey = false },
            onSave = onChangeVaultKey
        )
    }
}

private data class SettingsLink(
    val title: String,
    val icon: ImageVector,
    val badgeColor: Color,
    val subtitle: String? = null,
    val showChevron: Boolean = true,
    val onClick: (() -> Unit)? = null
)

@Composable
private fun SettingsHome(
    uiState: LauncherUiState,
    supportsWallpaperColors: Boolean,
    searchQuery: String,
    onSearchQueryChange: (String) -> Unit,
    onNavigate: (SettingsSection) -> Unit,
    onNavigateRoute: (SettingsRoute) -> Unit,
    onOpenWallpaper: () -> Unit
) {
    val settings = uiState.settings
    val colors = MaterialTheme.colorScheme

    Surface(
        shape = RoundedCornerShape(24.dp),
        color = colors.surfaceContainerHigh,
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 4.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 46.dp)
                .padding(start = 14.dp, end = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Icon(
                imageVector = Icons.Rounded.Search,
                contentDescription = null,
                tint = colors.onSurfaceVariant,
                modifier = Modifier.size(20.dp)
            )
            Box(
                modifier = Modifier.weight(1f),
                contentAlignment = Alignment.CenterStart
            ) {
                if (searchQuery.isEmpty()) {
                    Text(
                        text = "Search settings",
                        style = MaterialTheme.typography.bodyLarge,
                        color = colors.onSurfaceVariant
                    )
                }
                BasicTextField(
                    value = searchQuery,
                    onValueChange = onSearchQueryChange,
                    singleLine = true,
                    textStyle = MaterialTheme.typography.bodyLarge.copy(color = colors.onSurface),
                    cursorBrush = SolidColor(colors.primary),
                    modifier = Modifier.fillMaxWidth()
                )
            }
            if (searchQuery.isNotEmpty()) {
                IconButton(
                    onClick = { onSearchQueryChange("") },
                    modifier = Modifier.size(36.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Close,
                        contentDescription = "Clear search",
                        tint = colors.onSurfaceVariant,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
        }
    }

    if (searchQuery.isNotBlank()) {
        val results = remember(searchQuery) { SettingsSearch.search(searchQuery) }
        if (results.isEmpty()) {
            Text(
                text = "No settings match \"${searchQuery.trim()}\".",
                style = MaterialTheme.typography.bodyMedium,
                color = colors.onSurfaceVariant,
                modifier = Modifier.padding(horizontal = 20.dp, vertical = 16.dp)
            )
        } else {
            val links = results.map { entry ->
                val icon = when {
                    entry.isWallpaperAction -> Icons.Rounded.Wallpaper
                    entry.route == SettingsRoute.APPEARANCE -> Icons.Rounded.Palette
                    entry.route == SettingsRoute.ICONS -> Icons.Rounded.AutoAwesomeMosaic
                    entry.route == SettingsRoute.GESTURES -> Icons.Rounded.TouchApp
                    entry.route == SettingsRoute.BACKUP -> Icons.Rounded.Backup
                    entry.route == SettingsRoute.HOME_SCREEN -> Icons.Rounded.Home
                    entry.route == SettingsRoute.DRAWER -> Icons.Rounded.Apps
                    entry.route == SettingsRoute.SECURITY -> Icons.Rounded.Shield
                    entry.route == SettingsRoute.TROUBLESHOOTING -> Icons.Rounded.BugReport
                    else -> Icons.Rounded.Settings
                }
                SettingsLink(
                    title = entry.title,
                    icon = icon,
                    badgeColor = colors.surfaceContainerHigh,
                    subtitle = entry.sectionTitle,
                    showChevron = !entry.isWallpaperAction,
                    onClick = {
                        if (entry.isWallpaperAction) onOpenWallpaper()
                        else onNavigateRoute(entry.route)
                    }
                )
            }
            SettingsLinkGroup("Search Results", *links.toTypedArray())
        }
        return
    }

    val colorSource = settings.colorSource.availableSource(supportsWallpaperColors)
    val dockLabels = if (settings.showDockLabels) "on" else "off"
    val dockPages = uiState.dockPages.size
    val dockPageLabel = if (dockPages == 1) "page" else "pages"
    val drawerStack = if (settings.stackFromBottom) "Bottom stack" else "Top stack"
    val categoriesSummary = if (settings.showCategoryBar) {
        "${settings.visibleCategories.size} categories"
    } else {
        "Categories hidden"
    }
    val doubleTapSummary = gestureSummary(settings.doubleTapAction, settings.doubleTapAppPackage, uiState)
    val swipeDownSummary = gestureSummary(settings.swipeDownAction, settings.swipeDownAppPackage, uiState)

    SettingsLinkGroup(
        null,
        SettingsLink(
            title = "Wallpaper",
            icon = Icons.Rounded.Wallpaper,
            badgeColor = colors.surfaceContainerHigh,
            subtitle = "Choose home screen wallpaper",
            showChevron = false,
            onClick = onOpenWallpaper
        ),
        SettingsLink(
            title = SettingsSection.GLOBAL_APPEARANCE.title,
            icon = Icons.Rounded.Palette,
            badgeColor = colors.surfaceContainerHigh,
            subtitle = "${settings.themeMode.label} · ${colorSource.label} · ${settings.surfaceStyle.label}"
        ) { onNavigate(SettingsSection.GLOBAL_APPEARANCE) },
        SettingsLink(
            title = SettingsSection.HOME_SCREEN.title,
            icon = Icons.Rounded.Home,
            badgeColor = colors.surfaceContainerHigh,
            subtitle = "$dockPages dock $dockPageLabel · Labels $dockLabels"
        ) { onNavigate(SettingsSection.HOME_SCREEN) },
        SettingsLink(
            title = SettingsSection.APP_PAGE.title,
            icon = Icons.Rounded.Apps,
            badgeColor = colors.surfaceContainerHigh,
            subtitle = "${settings.drawerColumns} columns · $drawerStack · $categoriesSummary"
        ) { onNavigate(SettingsSection.APP_PAGE) },
        SettingsLink(
            title = SettingsSection.GESTURES.title,
            icon = Icons.Rounded.TouchApp,
            badgeColor = colors.surfaceContainerHigh,
            subtitle = "Double tap: $doubleTapSummary · Swipe down: $swipeDownSummary"
        ) { onNavigate(SettingsSection.GESTURES) }
    )

    HorizontalDivider(
        color = colors.outlineVariant.copy(alpha = 0.28f),
        modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp)
    )

    SettingsLinkGroup(
        "Privacy & Data",
        SettingsLink(
            title = SettingsSection.SECURITY.title,
            icon = Icons.Rounded.Shield,
            badgeColor = colors.surfaceContainerHigh,
            subtitle = if (uiState.isVaultConfigured) "${uiState.hiddenApps.size} hidden · Protected" else "Not configured"
        ) { onNavigate(SettingsSection.SECURITY) },
        SettingsLink(
            title = SettingsSection.BACKUP.title,
            icon = Icons.Rounded.Backup,
            badgeColor = colors.surfaceContainerHigh,
            subtitle = "Export .slbk · Import Petal or Smart Launcher"
        ) { onNavigate(SettingsSection.BACKUP) }
    )

    HorizontalDivider(
        color = colors.outlineVariant.copy(alpha = 0.28f),
        modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp)
    )

    val context = LocalContext.current
    val crashCount = remember(uiState.activeOverlay) { CrashLogStore.listCrashReports(context).size }
    val eventCount = remember(uiState.activeOverlay) { CrashLogStore.readRecentEvents(context).size }
    val loggingEnabled = uiState.settings.diagnosticLoggingEnabled
    val troubleshootingSubtitle = when {
        !loggingEnabled -> "Logging off · Default launcher"
        crashCount > 0 -> "$crashCount crash ${if (crashCount == 1) "report" else "reports"} · $eventCount log lines"
        else -> "Default launcher · Logs & crash reports"
    }

    SettingsLinkGroup(
        "Support",
        SettingsLink(
            title = SettingsSection.TROUBLESHOOTING.title,
            icon = Icons.Rounded.BugReport,
            badgeColor = colors.surfaceContainerHigh,
            subtitle = troubleshootingSubtitle
        ) { onNavigate(SettingsSection.TROUBLESHOOTING) },
        SettingsLink(
            title = "Version info",
            icon = Icons.Rounded.Info,
            badgeColor = colors.surfaceContainerHigh,
            subtitle = "Petal Launcher v${BuildConfig.VERSION_NAME} (${BuildConfig.VERSION_CODE})",
            showChevron = false,
            onClick = null
        )
    )
}

private fun gestureSummary(
    action: GestureAction,
    appPackage: String?,
    uiState: LauncherUiState
): String = if (action == GestureAction.OPEN_APP) {
    uiState.resolveApp(appPackage)?.label ?: "Choose app"
} else {
    action.label
}

@Composable
private fun SettingsLinkGroup(label: String?, vararg links: SettingsLink) {
    val colors = MaterialTheme.colorScheme
    Column(modifier = Modifier.fillMaxWidth()) {
        if (!label.isNullOrBlank()) {
            Text(
                text = label,
                modifier = Modifier.padding(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 4.dp),
                style = MaterialTheme.typography.labelLarge,
                color = colors.primary
            )
        }
        links.forEach { link ->
            val rowModifier = Modifier
                .fillMaxWidth()
                .then(
                    if (link.onClick != null) {
                        Modifier.clickable(role = Role.Button, onClick = link.onClick)
                    } else {
                        Modifier
                    }
                )
                .heightIn(min = 62.dp)
                .padding(horizontal = 16.dp, vertical = 10.dp)
            Row(
                modifier = rowModifier,
                horizontalArrangement = Arrangement.spacedBy(16.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(link.badgeColor),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = link.icon,
                        contentDescription = null,
                        tint = colors.primary,
                        modifier = Modifier.size(22.dp)
                    )
                }
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    Text(
                        text = link.title,
                        style = MaterialTheme.typography.titleMedium,
                        color = colors.onSurface
                    )
                    link.subtitle?.let {
                        Text(
                            text = it,
                            style = MaterialTheme.typography.bodySmall,
                            color = colors.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
                if (link.showChevron) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.ArrowForwardIos,
                        contentDescription = null,
                        modifier = Modifier.size(14.dp),
                        tint = colors.onSurfaceVariant.copy(alpha = 0.65f)
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun GlobalAppearanceSettings(
    settings: LauncherSettings,
    supportsWallpaperColors: Boolean,
    supportsVibration: Boolean,
    supportsAmplitudeControl: Boolean,
    onVibrationPreview: (durationMs: Int, amplitude: Int) -> Unit,
    onOpenIconAppearance: () -> Unit,
    onUpdateSettings: ((LauncherSettings) -> LauncherSettings) -> Unit
) {
    val source = settings.colorSource.availableSource(supportsWallpaperColors)
    val appearance = settings.iconAppearance
    val colors = MaterialTheme.colorScheme
    var seedHex by rememberSaveable(settings.seedArgb) { mutableStateOf(rgbHex(settings.seedArgb)) }

    SettingsLinkGroup(
        null,
        SettingsLink(
            title = "Icon appearance",
            icon = Icons.Rounded.AutoAwesomeMosaic,
            badgeColor = colors.secondaryContainer,
            subtitle = "${appearance.shape.label} · ${appearance.backgroundMode.label}",
            onClick = onOpenIconAppearance
        )
    )

    SettingsCard("Theme") {
        SettingsChoiceRow(
            title = "Theme mode",
            choices = ThemeMode.entries,
            selected = settings.themeMode,
            label = ThemeMode::label,
            onSelect = { mode -> onUpdateSettings { it.copy(themeMode = mode) } }
        )
        SettingsChoiceRow(
            title = "Launcher aesthetic",
            choices = SurfaceStyle.entries,
            selected = settings.surfaceStyle,
            label = SurfaceStyle::label,
            onSelect = { style -> onUpdateSettings { it.copy(surfaceStyle = style) } }
        )
        SettingsToggle(
            label = "AMOLED pure black",
            checked = settings.amoledBlack,
            subtitle = "Use true #000000 surfaces in dark mode"
        ) { enabled ->
            onUpdateSettings { it.copy(amoledBlack = enabled) }
        }
    }
    SettingsCard("Custom Theme Color Editor") {
        val custom = settings.customThemeColors
        SettingsToggle(
            label = "Enable custom color overrides",
            checked = custom.enabled,
            subtitle = "Override accent, panel surface, border stroke, and text colors"
        ) { enabled ->
            onUpdateSettings { it.copy(customThemeColors = it.customThemeColors.copy(enabled = enabled)) }
        }
        if (custom.enabled) {
            val accentSwatches = remember {
                listOf(0xFF5B6CE1L, 0xFF3B82F6L, 0xFF8B5CF6L, 0xFF2E7D6FL, 0xFFD96B43L, 0xFFB4536CL)
            }
            val panelSwatches = remember {
                listOf(0xFF121622L, 0xFF1A2033L, 0xFF181426L, 0xFF122320L, 0xFF000000L, 0xFFF3F5FAL)
            }
            val strokeSwatches = remember {
                listOf(0xFF8AB4F8L, 0xFF6366F1L, 0xFF34D399L, 0xFFF59E0BL, 0xFFFFFFFFL, 0xFF475569L)
            }
            val textSwatches = remember {
                listOf(0xFFF5F7FCL, 0xFFE2E8F0L, 0xFFFEF3C7L, 0xFFD1FAE5L, 0xFF111827L)
            }
            Text("Accent color", style = MaterialTheme.typography.bodyMedium)
            ColorSwatches(accentSwatches, custom.accentArgb ?: 0L) { argb ->
                onUpdateSettings { it.copy(customThemeColors = it.customThemeColors.copy(accentArgb = argb)) }
            }
            Text("Panel surface color", style = MaterialTheme.typography.bodyMedium)
            ColorSwatches(panelSwatches, custom.panelArgb ?: 0L) { argb ->
                onUpdateSettings { it.copy(customThemeColors = it.customThemeColors.copy(panelArgb = argb)) }
            }
            Text("Stroke / border color", style = MaterialTheme.typography.bodyMedium)
            ColorSwatches(strokeSwatches, custom.strokeArgb ?: 0L) { argb ->
                onUpdateSettings { it.copy(customThemeColors = it.customThemeColors.copy(strokeArgb = argb)) }
            }
            Text("Text color", style = MaterialTheme.typography.bodyMedium)
            ColorSwatches(textSwatches, custom.textArgb ?: 0L) { argb ->
                onUpdateSettings { it.copy(customThemeColors = it.customThemeColors.copy(textArgb = argb)) }
            }
            OutlinedButton(
                onClick = {
                    onUpdateSettings { it.copy(customThemeColors = CustomThemeColors(enabled = false)) }
                },
                modifier = Modifier.fillMaxWidth()
            ) {
                Text("Reset custom theme colors")
            }
        }
    }

    SettingsCard("Colors") {
        val sources = ColorSource.entries.filter { supportsWallpaperColors || it != ColorSource.WALLPAPER }
        SettingsChoiceRow(
            title = "Color source",
            choices = sources,
            selected = source,
            label = ColorSource::label,
            onSelect = { next -> onUpdateSettings { it.copy(colorSource = next) } }
        )
        if (source == ColorSource.CUSTOM) {
            ColorSwatches(GlassColors.PresetThemeSeeds, settings.seedArgb) { argb ->
                seedHex = rgbHex(argb)
                onUpdateSettings { it.copy(seedArgb = argb) }
            }
            val focusManager = LocalFocusManager.current
            val rgb = seedHex.takeIf { it.length == 6 }?.toLongOrNull(16)
            OutlinedTextField(
                value = seedHex,
                onValueChange = { input ->
                    seedHex = input.filter { it in "0123456789abcdefABCDEF" }.take(6).uppercase()
                },
                label = { Text("Custom color") },
                prefix = { Text("#") },
                supportingText = { Text("Enter six hex digits") },
                keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Characters),
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
            FilledTonalButton(
                onClick = {
                    if (rgb != null) {
                        focusManager.clearFocus()
                        onUpdateSettings { it.copy(seedArgb = 0xFF000000L or rgb) }
                    }
                },
                enabled = rgb != null,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text("Apply")
            }
        }
    }
    if (supportsVibration) {
        SettingsCard("Vibration & Haptics") {
            SettingsChoiceRow(
                title = "Vibration strength",
                choices = VibrationStrength.entries,
                selected = settings.vibrationStrength,
                label = VibrationStrength::label,
                subtitle = "${settings.vibrationStrength.label} (${settings.vibrationMs} ms)",
                onSelect = { strength ->
                    val next = settings.copy(vibrationStrength = strength)
                    onUpdateSettings { it.copy(vibrationStrength = strength) }
                    onVibrationPreview(next.vibrationMs, next.vibrationAmplitude)
                }
            )
            if (settings.vibrationStrength == VibrationStrength.CUSTOM) {
                var durationMs by remember(settings.customVibrationMs) {
                    mutableIntStateOf(settings.customVibrationMs.coerceIn(1, 250))
                }
                SettingsSlider(
                    label = "Vibration Duration",
                    value = durationMs.toFloat(),
                    range = 1f..250f,
                    valueLabel = "$durationMs ms",
                    onValueChangeFinished = {
                        val duration = durationMs
                        onUpdateSettings { it.copy(customVibrationMs = duration) }
                        onVibrationPreview(duration, settings.vibrationAmplitude)
                    }
                ) { durationMs = it.roundToInt() }

                if (supportsAmplitudeControl) {
                    var amplitude by remember(settings.customVibrationAmplitude) {
                        mutableIntStateOf(settings.customVibrationAmplitude.coerceIn(40, 255))
                    }
                    val pct = ((amplitude / 255f) * 100f).roundToInt()
                    SettingsSlider(
                        label = "Vibration Intensity",
                        value = amplitude.toFloat(),
                        range = 40f..255f,
                        valueLabel = "$pct%",
                        onValueChangeFinished = {
                            val amp = amplitude
                            onUpdateSettings { it.copy(customVibrationAmplitude = amp) }
                            onVibrationPreview(settings.vibrationMs, amp)
                        }
                    ) { amplitude = it.roundToInt() }
                }
            }
        }
    }
    val context = LocalContext.current
    val lifecycleState by LocalLifecycleOwner.current.lifecycle.currentStateFlow.collectAsState()
    val notifAccessGranted = remember(context, lifecycleState) {
        NotificationBadgeStore.isListenerEnabled(context)
    }
    SettingsCard("Notifications") {
        Text(
            text = if (notifAccessGranted) {
                "Notification access is enabled. Active apps show badges and long-press previews."
            } else {
                "Grant notification access to display subtle dots/counts on icons and previews on long-press."
            },
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        if (!notifAccessGranted) {
            FilledTonalButton(
                onClick = { NotificationBadgeStore.openNotificationListenerSettings(context) },
                modifier = Modifier.fillMaxWidth()
            ) {
                Text("Enable Notification Access")
            }
        } else {
            OutlinedButton(
                onClick = { NotificationBadgeStore.openNotificationListenerSettings(context) },
                modifier = Modifier.fillMaxWidth()
            ) {
                Text("Notification Access Settings")
            }
        }
        SettingsToggle("Show notification badges", settings.showNotificationBadges) { enabled ->
            onUpdateSettings { it.copy(showNotificationBadges = enabled) }
        }
        SettingsToggle(
            label = "Show badge counts",
            checked = settings.showNotificationCount,
            enabled = settings.showNotificationBadges
        ) { enabled ->
            onUpdateSettings { it.copy(showNotificationCount = enabled) }
        }
    }
    SettingsCard("Screen & Status Bar") {
        val effectiveVis = if (settings.statusBarVisibility == StatusBarVisibility.HIDDEN) {
            StatusBarVisibility.HIDDEN
        } else {
            StatusBarVisibility.VISIBLE
        }
        SettingsChoiceRow(
            title = "Status bar visibility",
            choices = listOf(StatusBarVisibility.VISIBLE, StatusBarVisibility.HIDDEN),
            selected = effectiveVis,
            label = StatusBarVisibility::label,
            onSelect = { vis -> onUpdateSettings { it.copy(statusBarVisibility = vis) } }
        )
        SettingsChoiceRow(
            title = "Status bar icons",
            choices = StatusBarIconStyle.entries,
            selected = settings.statusBarIconStyle,
            label = StatusBarIconStyle::label,
            onSelect = { iconStyle -> onUpdateSettings { it.copy(statusBarIconStyle = iconStyle) } }
        )
        SettingsToggle(
            label = "Lock portrait orientation",
            checked = settings.lockPortrait
        ) { locked ->
            onUpdateSettings { it.copy(lockPortrait = locked) }
        }
        SettingsChoiceRow(
            title = "Refresh rate",
            choices = RefreshRateMode.entries,
            selected = settings.refreshRateMode,
            label = RefreshRateMode::label,
            onSelect = { mode -> onUpdateSettings { it.copy(refreshRateMode = mode) } }
        )
        SettingsToggle(
            label = "Cap to 60 Hz on low battery",
            subtitle = "Drops to 60 Hz in Battery Saver or at 20% and below while unplugged",
            checked = settings.capRefreshRateOnLowBattery,
            enabled = settings.refreshRateMode == RefreshRateMode.MAX ||
                settings.refreshRateMode == RefreshRateMode.HZ_90
        ) { cap ->
            onUpdateSettings { it.copy(capRefreshRateOnLowBattery = cap) }
        }
        SettingsToggle(
            label = "Lower refresh rate when idle",
            subtitle = "Drops to lowest refresh rate after 3s of inactivity and ramps back on touch",
            checked = settings.lowerRefreshRateWhenIdle,
            enabled = settings.refreshRateMode == RefreshRateMode.MAX ||
                settings.refreshRateMode == RefreshRateMode.HZ_90
        ) { lower ->
            onUpdateSettings { it.copy(lowerRefreshRateWhenIdle = lower) }
        }
    }
}

private fun ColorSource.availableSource(supportsWallpaperColors: Boolean): ColorSource =
    if (!supportsWallpaperColors && this == ColorSource.WALLPAPER) ColorSource.DEFAULT else this

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun IconAppearanceControls(
    uiState: LauncherUiState,
    appRepository: AppRepository,
    onUpdateIconAppearance: ((IconAppearanceConfig) -> IconAppearanceConfig) -> Unit
) {
    val appearance = uiState.settings.iconAppearance
    val previewApps = uiState.allApps.take(4)
    val isDarkPreview = uiState.settings.isDark(isSystemInDarkTheme())
    if (previewApps.isNotEmpty()) {
        val checkerA = if (isDarkPreview) Color.White.copy(alpha = 0.035f) else Color.Black.copy(alpha = 0.03f)
        val checkerB = if (isDarkPreview) Color.White.copy(alpha = 0.085f) else Color.Black.copy(alpha = 0.07f)
        SettingsCard("Live Icon Preview", color = MaterialTheme.colorScheme.surfaceContainerHigh) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp))
                    .drawBehind {
                        val cellPx = 12.dp.toPx()
                        val cols = (size.width / cellPx).toInt() + 1
                        val rows = (size.height / cellPx).toInt() + 1
                        for (r in 0 until rows) {
                            for (c in 0 until cols) {
                                drawRect(
                                    color = if ((r + c) % 2 == 0) checkerA else checkerB,
                                    topLeft = Offset(c * cellPx, r * cellPx),
                                    size = Size(cellPx, cellPx)
                                )
                            }
                        }
                    }
                    .padding(horizontal = 8.dp, vertical = 14.dp)
            ) {
                FlowRow(
                    modifier = Modifier.fillMaxWidth().testTag("live-icon-preview"),
                    horizontalArrangement = Arrangement.SpaceEvenly,
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    previewApps.forEach { app ->
                        AdaptiveAppIcon(app, appRepository, appearance, size = 56.dp)
                    }
                }
            }
        }
    }
    SettingsCard("Icon Shape") {
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            for (shape in IconShape.entries) {
                val selected = appearance.shape == shape
                val badgeShape = remember(shape) { shape.toComposeShape() }
                val badgeColor = if (selected) {
                    MaterialTheme.colorScheme.onSecondaryContainer
                } else {
                    MaterialTheme.colorScheme.onSurfaceVariant
                }
                FilterChip(
                    selected = selected,
                    onClick = { onUpdateIconAppearance { it.copy(shape = shape) } },
                    leadingIcon = {
                        Box(
                            modifier = Modifier
                                .size(14.dp)
                                .background(badgeColor, badgeShape)
                        )
                    },
                    label = { Text(shape.label) }
                )
            }
        }
    }
    SettingsCard("Background Style") {
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            for (mode in IconBackgroundMode.entries) {
                FilterChip(
                    selected = appearance.backgroundMode == mode,
                    onClick = { onUpdateIconAppearance { it.copy(backgroundMode = mode) } },
                    label = { Text(mode.label) }
                )
            }
        }
        if (appearance.backgroundMode == IconBackgroundMode.SOLID_CUSTOM) {
            ColorSwatches(GlassColors.PresetIconSwatches, appearance.customBackgroundColor) { color ->
                onUpdateIconAppearance { it.copy(customBackgroundColor = color) }
            }
        }
    }
    SettingsCard("Fine Tuning") {
        SettingsSlider("Foreground Scale", appearance.foregroundScale, 0.8f..1.2f) { scale ->
            onUpdateIconAppearance { it.copy(foregroundScale = scale) }
        }
        SettingsToggle("Glass Rim Border", appearance.glassBorderEnabled) { enabled ->
            onUpdateIconAppearance { it.copy(glassBorderEnabled = enabled) }
        }
    }
}

@Composable
private fun HomeScreenSettings(
    uiState: LauncherUiState,
    dockIconSize: Int,
    onDockIconSizeChange: (Int) -> Unit,
    onUpdateSettings: ((LauncherSettings) -> LauncherSettings) -> Unit,
    onOpenIconAppearance: () -> Unit
) {
    val settings = uiState.settings
    val appearance = settings.iconAppearance
    val colors = MaterialTheme.colorScheme

    SettingsLinkGroup(
        null,
        SettingsLink(
            title = "Icon appearance",
            icon = Icons.Rounded.AutoAwesomeMosaic,
            badgeColor = colors.secondaryContainer,
            subtitle = "${appearance.shape.label} · ${appearance.backgroundMode.label}",
            onClick = onOpenIconAppearance
        )
    )
    SettingsCard("Dock") {
        SettingsChoiceRow(
            title = "Dock columns",
            choices = (4..7).toList(),
            selected = settings.dockColumns.coerceIn(4, 7),
            label = { "$it columns" },
            onSelect = { cols -> onUpdateSettings { it.copy(dockColumns = cols) } }
        )
        SettingsSlider(
            label = "Dock icon size",
            value = dockIconSize.toFloat(),
            range = 38f..60f,
            valueLabel = "$dockIconSize dp",
            onValueChangeFinished = {
                val finalSize = dockIconSize
                onUpdateSettings { it.copy(dockIconSizeDp = finalSize) }
            }
        ) { size ->
            onDockIconSizeChange(size.roundToInt())
        }
        SettingsToggle("Show dock background", settings.showDockBackground) { enabled ->
            onUpdateSettings { it.copy(showDockBackground = enabled) }
        }
        SettingsToggle("Show dock page indicator", settings.showDockPageIndicator) { enabled ->
            onUpdateSettings { it.copy(showDockPageIndicator = enabled) }
        }
        SettingsToggle(
            label = "Wrap dock swipe",
            checked = settings.wrapDockSwipe,
            subtitle = "Loop smoothly from the last dock page back to the first"
        ) { enabled ->
            onUpdateSettings { it.copy(wrapDockSwipe = enabled) }
        }
        SettingsToggle("Show dock labels", settings.showDockLabels) { enabled ->
            onUpdateSettings { it.copy(showDockLabels = enabled) }
        }
        if (settings.showDockBackground) {
            SettingsSlider("Dock Opacity", settings.dockGlassOpacity, 0.15f..0.95f) { opacity ->
                onUpdateSettings { it.copy(dockGlassOpacity = opacity) }
            }
            Column {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text("Dock Corner Radius", style = MaterialTheme.typography.titleMedium)
                    Text("${settings.dockCornerRadiusDp.roundToInt()} dp", color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                Slider(
                    value = settings.dockCornerRadiusDp,
                    onValueChange = { radius -> onUpdateSettings { it.copy(dockCornerRadiusDp = radius) } },
                    valueRange = 0f..36f,
                    modifier = Modifier.semantics { contentDescription = "Dock Corner Radius" }
                )
            }
            SettingsToggle("Custom dock background color", settings.dockUseCustomColor) { enabled ->
                onUpdateSettings { it.copy(dockUseCustomColor = enabled) }
            }
            if (settings.dockUseCustomColor) {
                ColorSwatches(GlassColors.PresetIconSwatches, settings.dockBackgroundColor) { color ->
                    onUpdateSettings { it.copy(dockBackgroundColor = color) }
                }
            }
        }
    }
}

private enum class GestureAppTarget(val title: String) {
    DOUBLE_TAP("Double tap"),
    SWIPE_UP("Swipe up"),
    SWIPE_DOWN("Swipe down"),
    SWIPE_LEFT("Swipe left"),
    SWIPE_RIGHT("Swipe right")
}

@Composable
private fun GestureSettings(
    uiState: LauncherUiState,
    appRepository: AppRepository,
    onUpdateSettings: ((LauncherSettings) -> LauncherSettings) -> Unit
) {
    val settings = uiState.settings
    val scheme = MaterialTheme.colorScheme
    var activeTarget by remember { mutableStateOf<GestureAppTarget?>(null) }

    @Composable
    fun GesturePreferenceRow(
        title: String,
        action: GestureAction,
        appPackage: String?,
        target: GestureAppTarget
    ) {
        val summary = gestureSummary(action, appPackage, uiState)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(14.dp))
                .clickable(role = Role.Button) { activeTarget = target }
                .padding(vertical = 10.dp, horizontal = 2.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(title, style = MaterialTheme.typography.bodyLarge, color = scheme.onSurface)
                Text(summary, style = MaterialTheme.typography.bodySmall, color = scheme.onSurfaceVariant)
            }
            Icon(
                imageVector = Icons.AutoMirrored.Rounded.ArrowForwardIos,
                contentDescription = null,
                modifier = Modifier.size(14.dp),
                tint = scheme.onSurfaceVariant.copy(alpha = 0.65f)
            )
        }
    }

    SettingsCard("Double tap") {
        GesturePreferenceRow(
            title = "Home double tap",
            action = settings.doubleTapAction,
            appPackage = settings.doubleTapAppPackage,
            target = GestureAppTarget.DOUBLE_TAP
        )
    }

    SettingsCard("Single-finger swipes") {
        GesturePreferenceRow(
            title = "Swipe up",
            action = settings.swipeUpAction,
            appPackage = settings.swipeUpAppPackage,
            target = GestureAppTarget.SWIPE_UP
        )
        GesturePreferenceRow(
            title = "Swipe down",
            action = settings.swipeDownAction,
            appPackage = settings.swipeDownAppPackage,
            target = GestureAppTarget.SWIPE_DOWN
        )
        GesturePreferenceRow(
            title = "Swipe left",
            action = settings.swipeLeftAction,
            appPackage = settings.swipeLeftAppPackage,
            target = GestureAppTarget.SWIPE_LEFT
        )
        GesturePreferenceRow(
            title = "Swipe right",
            action = settings.swipeRightAction,
            appPackage = settings.swipeRightAppPackage,
            target = GestureAppTarget.SWIPE_RIGHT
        )
    }

    SettingsCard("Feedback") {
        SettingsChoiceRow(
            title = "Gesture guide",
            choices = GestureGuideStyle.entries,
            selected = settings.gestureGuideStyle,
            label = GestureGuideStyle::label,
            onSelect = { style -> onUpdateSettings { it.copy(gestureGuideStyle = style) } }
        )
    }

    activeTarget?.let { target ->
        val hiddenPkgs = remember(uiState.hiddenApps) {
            uiState.hiddenApps.map { it.packageName }.toSet()
        }
        val visibleGestureApps = remember(uiState.allApps, hiddenPkgs) {
            uiState.allApps
                .filterNot { it.packageName in hiddenPkgs }
                .sortedBy { it.label.lowercase() }
        }
        val currentAction = when (target) {
            GestureAppTarget.DOUBLE_TAP -> settings.doubleTapAction
            GestureAppTarget.SWIPE_UP -> settings.swipeUpAction
            GestureAppTarget.SWIPE_DOWN -> settings.swipeDownAction
            GestureAppTarget.SWIPE_LEFT -> settings.swipeLeftAction
            GestureAppTarget.SWIPE_RIGHT -> settings.swipeRightAction
        }
        val currentPkg = when (target) {
            GestureAppTarget.DOUBLE_TAP -> settings.doubleTapAppPackage
            GestureAppTarget.SWIPE_UP -> settings.swipeUpAppPackage
            GestureAppTarget.SWIPE_DOWN -> settings.swipeDownAppPackage
            GestureAppTarget.SWIPE_LEFT -> settings.swipeLeftAppPackage
            GestureAppTarget.SWIPE_RIGHT -> settings.swipeRightAppPackage
        }
        SmartGesturePickerDialog(
            title = target.title,
            currentAction = currentAction,
            selectedPackage = currentPkg,
            apps = visibleGestureApps,
            appRepository = appRepository,
            settings = settings,
            onDismiss = { activeTarget = null },
            onSelectAction = { action ->
                onUpdateSettings { current ->
                    when (target) {
                        GestureAppTarget.DOUBLE_TAP -> current.copy(doubleTapAction = action)
                        GestureAppTarget.SWIPE_UP -> current.copy(swipeUpAction = action)
                        GestureAppTarget.SWIPE_DOWN -> current.copy(swipeDownAction = action)
                        GestureAppTarget.SWIPE_LEFT -> current.copy(swipeLeftAction = action)
                        GestureAppTarget.SWIPE_RIGHT -> current.copy(swipeRightAction = action)
                    }
                }
                activeTarget = null
            },
            onSelectApp = { app ->
                onUpdateSettings { current ->
                    when (target) {
                        GestureAppTarget.DOUBLE_TAP -> current.copy(
                            doubleTapAction = GestureAction.OPEN_APP,
                            doubleTapAppPackage = app.packageName
                        )
                        GestureAppTarget.SWIPE_UP -> current.copy(
                            swipeUpAction = GestureAction.OPEN_APP,
                            swipeUpAppPackage = app.packageName
                        )
                        GestureAppTarget.SWIPE_DOWN -> current.copy(
                            swipeDownAction = GestureAction.OPEN_APP,
                            swipeDownAppPackage = app.packageName
                        )
                        GestureAppTarget.SWIPE_LEFT -> current.copy(
                            swipeLeftAction = GestureAction.OPEN_APP,
                            swipeLeftAppPackage = app.packageName
                        )
                        GestureAppTarget.SWIPE_RIGHT -> current.copy(
                            swipeRightAction = GestureAction.OPEN_APP,
                            swipeRightAppPackage = app.packageName
                        )
                    }
                }
                activeTarget = null
            }
        )
    }
}

@Composable
private fun SmartGesturePickerDialog(
    title: String,
    currentAction: GestureAction,
    selectedPackage: String?,
    apps: List<AppInfo>,
    appRepository: AppRepository,
    settings: LauncherSettings,
    onDismiss: () -> Unit,
    onSelectAction: (GestureAction) -> Unit,
    onSelectApp: (AppInfo) -> Unit
) {
    val scheme = MaterialTheme.colorScheme
    var query by remember { mutableStateOf("") }
    val q = query.trim().lowercase()

    val systemActions = listOf(
        Triple(GestureAction.EXPAND_NOTIFICATIONS, "Show notifications panel", Icons.Rounded.Notifications),
        Triple(GestureAction.OPEN_SETTINGS, "Launcher Settings", Icons.Rounded.Settings),
        Triple(GestureAction.NONE, "None", Icons.Rounded.Block)
    ).filter { (_, label, _) -> q.isEmpty() || label.lowercase().contains(q) }

    val navActions = listOf(
        Triple(GestureAction.OPEN_DRAWER, "App page", Icons.Rounded.Apps),
        Triple(GestureAction.OPEN_SEARCH, "Quick search", Icons.Rounded.Search)
    ).filter { (_, label, _) -> q.isEmpty() || label.lowercase().contains(q) }

    val filteredApps = remember(apps, q) {
        if (q.isEmpty()) apps else apps.filter {
            it.label.lowercase().contains(q) || it.packageName.lowercase().contains(q)
        }
    }

    val actionsItemCount =
        (if (systemActions.isNotEmpty()) 1 + systemActions.size else 0) +
            (if (navActions.isNotEmpty()) 1 + navActions.size else 0)

    val pills = buildList {
        if (actionsItemCount > 0) add(SmartPickerSectionPill("Actions", 0))
        if (filteredApps.isNotEmpty()) add(SmartPickerSectionPill("Apps", actionsItemCount))
    }

    SmartPickerDialog(
        title = title,
        query = query,
        onQueryChange = { query = it },
        onDismiss = onDismiss,
        sectionPills = pills
    ) {
        if (systemActions.isNotEmpty()) {
            item(key = "hdr_system") { SmartPickerSectionHeader("System") }
            systemActions.forEach { (action, label, icon) ->
                item(key = "sys_${action.name}") {
                    SmartPickerActionRow(
                        icon = icon,
                        label = label,
                        selected = currentAction == action,
                        onClick = { onSelectAction(action) }
                    )
                }
            }
        }
        if (navActions.isNotEmpty()) {
            item(key = "hdr_nav") { SmartPickerSectionHeader("Navigation") }
            navActions.forEach { (action, label, icon) ->
                item(key = "nav_${action.name}") {
                    SmartPickerActionRow(
                        icon = icon,
                        label = label,
                        selected = currentAction == action,
                        onClick = { onSelectAction(action) }
                    )
                }
            }
        }
        if (filteredApps.isNotEmpty()) {
            item(key = "hdr_apps") { SmartPickerSectionHeader("Apps") }
            items(filteredApps, key = { it.componentKey }) { app ->
                val isSelected = currentAction == GestureAction.OPEN_APP && app.packageName == selectedPackage
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable(role = Role.Button) { onSelectApp(app) }
                        .padding(horizontal = 20.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    AdaptiveAppIcon(
                        app = app,
                        appRepository = appRepository,
                        appearance = settings.iconAppearance,
                        size = 40.dp,
                        modifier = Modifier.clearAndSetSemantics {}
                    )
                    Text(
                        text = app.label,
                        style = MaterialTheme.typography.titleMedium,
                        color = if (isSelected) scheme.primary else scheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                    if (isSelected) {
                        Icon(Icons.Rounded.Check, contentDescription = null, tint = scheme.primary)
                    }
                }
            }
        }
        if (actionsItemCount == 0 && filteredApps.isEmpty()) {
            item(key = "empty_gesture") {
                Text(
                    text = "No matching actions or apps.",
                    color = scheme.onSurfaceVariant,
                    style = MaterialTheme.typography.bodyMedium,
                    modifier = Modifier.padding(horizontal = 20.dp, vertical = 16.dp)
                )
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun DrawerSettings(
    uiState: LauncherUiState,
    appRepository: AppRepository,
    onUpdateSettings: ((LauncherSettings) -> LauncherSettings) -> Unit,
    onResetCategories: () -> Unit
) {
    val settings = uiState.settings
    var drawerIconSize by remember(settings.drawerIconSizeDp) {
        mutableIntStateOf(settings.drawerIconSizeDp.coerceIn(40, 64))
    }
    var drawerLabelSize by remember(settings.drawerLabelSizeSp) {
        mutableIntStateOf(settings.drawerLabelSizeSp.coerceIn(10, 16))
    }

    AppDrawerPreviewCard(
        uiState = uiState,
        appRepository = appRepository,
        previewIconSizeDp = drawerIconSize,
        previewLabelSizeSp = drawerLabelSize
    )

    SettingsCard("Grid & Labels") {
        SettingsChoiceRow(
            title = "Grid columns",
            choices = (4..6).toList(),
            selected = settings.drawerColumns,
            label = { "$it columns" },
            onSelect = { columns -> onUpdateSettings { it.copy(drawerColumns = columns) } }
        )
        SettingsSlider(
            label = "Icon size",
            value = drawerIconSize.toFloat(),
            range = 40f..64f,
            valueLabel = "$drawerIconSize dp",
            onValueChangeFinished = {
                val finalSize = drawerIconSize
                onUpdateSettings { it.copy(drawerIconSizeDp = finalSize) }
            }
        ) { size ->
            drawerIconSize = size.roundToInt()
        }
        SettingsToggle("Show app labels", settings.showDrawerLabels) { enabled ->
            onUpdateSettings { it.copy(showDrawerLabels = enabled) }
        }
        if (settings.showDrawerLabels) {
            SettingsSlider(
                label = "Label size",
                value = drawerLabelSize.toFloat(),
                range = 10f..16f,
                valueLabel = "$drawerLabelSize sp",
                onValueChangeFinished = {
                    val finalSp = drawerLabelSize
                    onUpdateSettings { it.copy(drawerLabelSizeSp = finalSp) }
                }
            ) { sp ->
                drawerLabelSize = sp.roundToInt()
            }
            SettingsToggle("Two-line app labels", settings.drawerTwoLineLabels) { enabled ->
                onUpdateSettings { it.copy(drawerTwoLineLabels = enabled) }
            }
        }
    }
    SettingsCard("Drawer behavior") {
        SettingsToggle("Stack icons from the bottom", settings.stackFromBottom) { enabled ->
            onUpdateSettings { it.copy(stackFromBottom = enabled) }
        }
        SettingsToggle("Flow icons from bottom-right first", settings.bottomRightIconFlow) { enabled ->
            onUpdateSettings { it.copy(bottomRightIconFlow = enabled) }
        }
        SettingsToggle("Close drawer on app launch", settings.closeDrawerOnLaunch) { enabled ->
            onUpdateSettings { it.copy(closeDrawerOnLaunch = enabled) }
        }
        SettingsToggle("Show Play Store icon", settings.showPlayStoreIcon) { enabled ->
            onUpdateSettings { it.copy(showPlayStoreIcon = enabled) }
        }
        SettingsToggle(
            label = "Highlight newly installed apps",
            checked = settings.highlightNewApps,
            subtitle = "Shows a subtle dot on apps installed in the last 12 hours"
        ) { enabled ->
            onUpdateSettings { it.copy(highlightNewApps = enabled) }
        }
        if (settings.showCategoryBar) {
            SettingsToggle("Remember last category", settings.rememberLastCategory) { enabled ->
                onUpdateSettings { it.copy(rememberLastCategory = enabled) }
            }
        }
    }
    SettingsCard("Folders") {
        SettingsChoiceRow(
            title = "Folder dialog style",
            choices = FolderDialogStyle.entries,
            selected = settings.folderDialogStyle,
            label = FolderDialogStyle::label,
            onSelect = { style -> onUpdateSettings { it.copy(folderDialogStyle = style) } }
        )
        SettingsChoiceRow(
            title = "Folder icon preview",
            choices = FolderPreviewStyle.entries,
            selected = settings.folderPreviewStyle,
            label = FolderPreviewStyle::label,
            onSelect = { style -> onUpdateSettings { it.copy(folderPreviewStyle = style) } }
        )
        SettingsChoiceRow(
            title = "Folder icon background",
            choices = FolderBackgroundMode.entries,
            selected = settings.folderBackgroundMode,
            label = FolderBackgroundMode::label,
            onSelect = { mode -> onUpdateSettings { it.copy(folderBackgroundMode = mode) } }
        )
    }
    SettingsCard("Categories") {
        SettingsToggle(
            label = "Show categories",
            checked = settings.showCategoryBar,
            subtitle = "Turn off to hide category tabs and show all apps in one grid"
        ) { enabled ->
            onUpdateSettings { it.copy(showCategoryBar = enabled) }
        }
        if (settings.showCategoryBar) {
            SettingsChoiceRow(
                title = "Category bar position",
                choices = CategoryBarPosition.entries,
                selected = settings.categoryBarPosition,
                label = CategoryBarPosition::label,
                onSelect = { pos -> onUpdateSettings { it.copy(categoryBarPosition = pos) } }
            )
            SettingsToggle(
                label = "Show category labels",
                checked = settings.showCategoryLabels,
                subtitle = "Turn off for a compact icon-only category bar"
            ) { enabled ->
                onUpdateSettings { it.copy(showCategoryLabels = enabled) }
            }
            SettingsToggle(
                label = "Wrap around category swipe",
                checked = settings.wrapCategorySwipe,
                subtitle = "Loop seamlessly between the last and first category when swiping"
            ) { enabled ->
                onUpdateSettings { it.copy(wrapCategorySwipe = enabled) }
            }
            Text(
                text = "Visible categories (tap to hide or show; long-press tabs in drawer to add/edit)",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                val visibleIds = settings.visibleDrawerCategories.map { it.id }.toSet()
                for (category in settings.allDrawerCategories) {
                    val isVisible = category.id in visibleIds
                    FilterChip(
                        selected = isVisible,
                        onClick = {
                            onUpdateSettings { current ->
                                val nextHidden = current.hiddenCategoryIds.toMutableSet()
                                if (category.id in nextHidden) {
                                    nextHidden.remove(category.id)
                                } else if (current.visibleDrawerCategories.size > 1) {
                                    nextHidden.add(category.id)
                                }
                                current.copy(hiddenCategoryIds = nextHidden)
                            }
                        },
                        label = { Text(category.label) }
                    )
                }
            }
        }
        FilledTonalButton(onClick = onResetCategories, modifier = Modifier.fillMaxWidth()) {
            Text("Reset Auto-Categories")
        }
    }
}

@Composable
private fun SecuritySettings(
    settings: LauncherSettings,
    hiddenCount: Int,
    onUpdateSettings: ((LauncherSettings) -> LauncherSettings) -> Unit,
    onOpenHiddenVault: () -> Unit,
    onManageHiddenApps: () -> Unit,
    onChangeVaultKey: () -> Unit
) {
    val context = LocalContext.current
    val lifecycleState by LocalLifecycleOwner.current.lifecycle.currentStateFlow.collectAsState()
    val biometricStatus = remember(context, lifecycleState) {
        SecurityHelper.biometricStatusLabel(context)
    }

    SettingsCard("Accessing Hidden Apps", color = MaterialTheme.colorScheme.surfaceContainerHigh) {
        Text(
            "To open Hidden Apps discreetly, long-press the Search icon in the App Drawer, or open the drawer's 3-dot menu.",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
    SettingsCard("Vault access") {
        FilledTonalButton(onClick = onManageHiddenApps, modifier = Modifier.fillMaxWidth()) {
            Text(if (hiddenCount == 0) "Manage Hidden Apps" else "Manage Hidden Apps ($hiddenCount)")
        }
        OutlinedButton(onClick = onOpenHiddenVault, modifier = Modifier.fillMaxWidth()) {
            Text("Open Hidden Apps Vault")
        }
        OutlinedButton(onClick = onChangeVaultKey, modifier = Modifier.fillMaxWidth()) {
            Text("Change Vault Key")
        }
    }
    SettingsCard("Unlock options") {
        SettingsToggle("Fingerprint / Biometrics", settings.biometricEnabled, subtitle = biometricStatus) { enabled ->
            onUpdateSettings {
                it.copy(
                    biometricEnabled = enabled,
                    requireKeyAndBiometric = enabled && it.requireKeyAndBiometric
                )
            }
        }
        SettingsToggle(
            label = "Require Key + Fingerprint",
            checked = settings.requireKeyAndBiometric,
            enabled = settings.biometricEnabled
        ) { required ->
            onUpdateSettings { it.copy(requireKeyAndBiometric = required) }
        }
    }
}

@Composable
private fun ColumnScope.ManageHiddenAppsSettings(
    uiState: LauncherUiState,
    appRepository: AppRepository,
    onHideApp: (String) -> Unit,
    onUnhideApp: (String) -> Unit
) {
    var query by remember { mutableStateOf("") }
    val hiddenPackages = remember(uiState.hiddenApps) {
        uiState.hiddenApps.map { it.packageName }.toSet()
    }
    val uniqueApps = remember(uiState.allApps) {
        uiState.allApps.distinctBy { it.packageName }.sortedBy { it.label.lowercase() }
    }
    val filtered = remember(uniqueApps, query) {
        val q = query.trim().lowercase()
        if (q.isEmpty()) uniqueApps else uniqueApps.filter {
            it.label.lowercase().contains(q) || it.packageName.lowercase().contains(q)
        }
    }
    val colors = MaterialTheme.colorScheme

    OutlinedTextField(
        value = query,
        onValueChange = { query = it },
        placeholder = { Text("Search apps to hide or show") },
        singleLine = true,
        modifier = Modifier.fillMaxWidth()
    )
    Text(
        text = "${hiddenPackages.size} hidden of ${uniqueApps.size} apps",
        style = MaterialTheme.typography.labelMedium,
        color = colors.onSurfaceVariant,
        modifier = Modifier.padding(horizontal = 4.dp)
    )
    val hiddenListState = rememberLazyListState()
    LazyColumn(
        state = hiddenListState,
        modifier = Modifier
            .fillMaxWidth()
            .weight(1f)
            .verticalScrollEdgeShadows(hiddenListState),
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        items(filtered, key = { it.packageName }) { app ->
            val isHidden = app.packageName in hiddenPackages
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = colors.surfaceContainerLow,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable {
                            if (isHidden) onUnhideApp(app.packageName) else onHideApp(app.packageName)
                        }
                        .padding(horizontal = 14.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    AdaptiveAppIcon(
                        app = app,
                        appRepository = appRepository,
                        appearance = uiState.settings.iconAppearance,
                        size = 40.dp
                    )
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = app.label,
                            style = MaterialTheme.typography.bodyLarge,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = app.category.label,
                            style = MaterialTheme.typography.bodySmall,
                            color = colors.onSurfaceVariant
                        )
                    }
                    Switch(
                        checked = isHidden,
                        onCheckedChange = { checked ->
                            if (checked) onHideApp(app.packageName) else onUnhideApp(app.packageName)
                        }
                    )
                }
            }
        }
    }
}

@Composable
private fun BackupSettings(
    onExportBackup: (Uri, BackupExportFormat) -> Unit,
    onImportBackup: (Uri) -> Unit
) {
    val colors = MaterialTheme.colorScheme
    val createFullBackupLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/json")
    ) { uri ->
        if (uri != null) onExportBackup(uri, BackupExportFormat.FULL_PETAL)
    }
    val createSlbkBackupLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/octet-stream")
    ) { uri ->
        if (uri != null) onExportBackup(uri, BackupExportFormat.SMART_LAUNCHER_COMPAT)
    }
    val openBackupLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) onImportBackup(uri)
    }

    SettingsCard("Create Backup", color = colors.surfaceContainerHigh) {
        Text(
            text = "Choose Full Backup (.json) for a native Petal Launcher snapshot of all layouts, dock pages, folders, custom icons, and settings, or Smart Launcher Compatible (.slbk) to also include Smart Launcher-style preferences and categories.",
            style = MaterialTheme.typography.bodyMedium,
            color = colors.onSurfaceVariant
        )
        FilledTonalButton(
            onClick = {
                val stamp = SimpleDateFormat("yyyyMMdd_HHmm", Locale.US).format(Date())
                createFullBackupLauncher.launch("petal-launcher-$stamp.json")
            },
            modifier = Modifier.fillMaxWidth()
        ) {
            Text("Export Full Backup (.json)")
        }
        OutlinedButton(
            onClick = {
                val stamp = SimpleDateFormat("yyyyMMdd_HHmm", Locale.US).format(Date())
                createSlbkBackupLauncher.launch("petal-launcher-$stamp.slbk")
            },
            modifier = Modifier.fillMaxWidth()
        ) {
            Text("Export Smart Launcher Compatible (.slbk)")
        }
    }

    SettingsCard("Restore or Import") {
        Text(
            text = "Restore a Petal Launcher backup (.slbk or .json), or import categories, folders, dock apps, and preferences from a Smart Launcher (.slbk) backup.",
            style = MaterialTheme.typography.bodyMedium,
            color = colors.onSurfaceVariant
        )
        OutlinedButton(
            onClick = { openBackupLauncher.launch(arrayOf("*/*")) },
            modifier = Modifier.fillMaxWidth()
        ) {
            Text("Import Backup (.slbk / .json)")
        }
    }
}

@Composable
private fun TroubleshootingSettings(
    diagnosticLoggingEnabled: Boolean,
    onToggleDiagnosticLogging: (Boolean) -> Unit,
    onOpenDefaultLauncherSettings: () -> Unit,
    onShowStatus: (String) -> Unit
) {
    val context = LocalContext.current
    val colors = MaterialTheme.colorScheme
    var refreshNonce by remember { mutableIntStateOf(0) }
    val crashes = remember(refreshNonce) { CrashLogStore.listCrashReports(context) }
    val events = remember(refreshNonce) { CrashLogStore.readRecentEvents(context, maxLines = 120) }
    var selectedCrash by remember(crashes) { mutableStateOf<CrashReport?>(crashes.firstOrNull()) }

    SettingsCard("Default Launcher") {
        OutlinedButton(onClick = onOpenDefaultLauncherSettings, modifier = Modifier.fillMaxWidth()) {
            Text("Set or Reset Default Launcher")
        }
    }

    SettingsCard("Logging") {
        SettingsToggle(
            label = "Diagnostic logging",
            checked = diagnosticLoggingEnabled,
            subtitle = "Auto-rotates at ${CrashLogStore.MAX_EVENT_LINES} runtime log lines and ${CrashLogStore.MAX_CRASH_FILES} crash reports",
            onCheckedChange = { enabled ->
                CrashLogStore.setEnabled(context, enabled)
                onToggleDiagnosticLogging(enabled)
                onShowStatus(if (enabled) "Diagnostic logging enabled" else "Diagnostic logging disabled")
            }
        )
    }

    fun copyText(label: String, text: String, toastMsg: String) {
        val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
        cm?.setPrimaryClip(ClipData.newPlainText(label, text))
        onShowStatus(toastMsg)
    }

    fun shareText(subject: String, text: String) {
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_SUBJECT, subject)
            putExtra(Intent.EXTRA_TEXT, text)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        runCatching {
            context.startActivity(
                Intent.createChooser(intent, "Share Crash Report").apply {
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                }
            )
        }.onFailure {
            onShowStatus("Unable to open share sheet")
        }
    }

    SettingsCard("Crash Report Actions", color = colors.surfaceContainerHigh) {
        Text(
            text = "Copy or share diagnostics to report issues. If Petal Launcher crashes unexpectedly, the crash report also opens automatically.",
            style = MaterialTheme.typography.bodyMedium,
            color = colors.onSurfaceVariant
        )
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            FilledTonalButton(
                onClick = {
                    val bundle = CrashLogStore.buildDiagnosticBundle(context)
                    copyText("Petal Launcher Diagnostics", bundle, "Diagnostics copied to clipboard")
                },
                modifier = Modifier.weight(1f)
            ) {
                Text("Copy Report")
            }
            OutlinedButton(
                onClick = {
                    val bundle = CrashLogStore.buildDiagnosticBundle(context)
                    shareText("Petal Launcher Diagnostics", bundle)
                },
                modifier = Modifier.weight(1f)
            ) {
                Text("Share")
            }
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "${crashes.size} saved ${if (crashes.size == 1) "crash" else "crashes"} · ${events.size} log lines",
                style = MaterialTheme.typography.bodySmall,
                color = colors.onSurfaceVariant
            )
            TextButton(
                onClick = {
                    CrashLogStore.clearAll(context)
                    refreshNonce++
                    onShowStatus("Logs cleared")
                }
            ) {
                Text("Clear Logs")
            }
        }
    }

    SettingsCard("Saved Crash Reports") {
        if (crashes.isEmpty()) {
            Text(
                text = "No crashes recorded yet.",
                style = MaterialTheme.typography.bodyMedium,
                color = colors.onSurfaceVariant
            )
        } else {
            if (crashes.size > 1) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    crashes.take(3).forEachIndexed { idx, report ->
                        FilterChip(
                            selected = selectedCrash?.fileName == report.fileName,
                            onClick = { selectedCrash = report },
                            label = { Text(if (idx == 0) "Latest" else "#${idx + 1}") }
                        )
                    }
                }
            }
            val active = selectedCrash ?: crashes.first()
            Text(
                text = active.title,
                style = MaterialTheme.typography.titleSmall,
                color = colors.error
            )
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = colors.surfaceContainerHighest,
                modifier = Modifier.fillMaxWidth()
            ) {
                SelectionContainer {
                    Text(
                        text = active.content.trimEnd(),
                        style = MaterialTheme.typography.bodySmall.copy(
                            fontFamily = FontFamily.Monospace,
                            fontSize = 11.sp,
                            lineHeight = 15.sp
                        ),
                        color = colors.onSurface,
                        modifier = Modifier.padding(12.dp)
                    )
                }
            }
        }
    }

    SettingsCard("Recent Runtime Logs") {
        if (events.isEmpty()) {
            Text(
                text = "No runtime logs yet.",
                style = MaterialTheme.typography.bodyMedium,
                color = colors.onSurfaceVariant
            )
        } else {
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = colors.surfaceContainerHighest,
                modifier = Modifier.fillMaxWidth()
            ) {
                SelectionContainer {
                    Text(
                        text = events.takeLast(40).joinToString("\n"),
                        style = MaterialTheme.typography.bodySmall.copy(
                            fontFamily = FontFamily.Monospace,
                            fontSize = 11.sp,
                            lineHeight = 15.sp
                        ),
                        color = colors.onSurface,
                        modifier = Modifier.padding(12.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun HomeDockPreviewCard(
    uiState: LauncherUiState,
    appRepository: AppRepository,
    previewIconSizeDp: Int
) {
    val settings = uiState.settings
    val dockCols = settings.dockColumns.coerceIn(4, 7)
    val maxForCols = when {
        dockCols >= 7 -> 38
        dockCols == 6 -> 42
        else -> 52
    }
    val iconSize = (previewIconSizeDp * 0.86f).roundToInt().coerceIn(30, maxForCols).dp
    val dockApps = remember(uiState.dockPages, uiState.allApps, dockCols) {
        val page1 = uiState.dockPages.firstOrNull()?.slots.orEmpty()
            .mapNotNull { uiState.resolveApp(it) }
        val extras = uiState.allApps.filter { app -> page1.none { it.packageName == app.packageName } }
        (page1 + extras).take(dockCols)
    }
    val dockShape = RoundedCornerShape(settings.dockCornerRadiusDp.coerceIn(0f, 36f).dp)
    val dockModifier = if (settings.showDockBackground) {
        Modifier.launcherSurface(
            style = settings.surfaceStyle,
            shape = dockShape,
            glassAlpha = settings.dockGlassOpacity,
            tint = if (settings.dockUseCustomColor) Color(settings.dockBackgroundColor) else GlassColors.SurfaceDark,
            useCustomTint = settings.dockUseCustomColor
        )
    } else {
        Modifier
    }

    val previewShape = RoundedCornerShape(28.dp)
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .drawBehind {
                val radius = 28.dp.toPx()
                drawRoundRect(
                    color = Color.Black,
                    cornerRadius = CornerRadius(radius, radius),
                    blendMode = BlendMode.Clear
                )
            }
            .clip(previewShape)
            .background(
                Brush.verticalGradient(
                    listOf(
                        Color.Black.copy(alpha = 0.30f),
                        Color.Black.copy(alpha = 0.08f),
                        Color.Black.copy(alpha = 0.18f)
                    )
                )
            )
            .border(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f), previewShape)
            .padding(horizontal = 14.dp, vertical = 14.dp)
    ) {
            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Home & Dock Preview",
                        style = MaterialTheme.typography.labelLarge,
                        color = GlassColors.TextSecondary
                    )
                    Text(
                        text = "$dockCols cols · $previewIconSizeDp dp",
                        style = MaterialTheme.typography.labelMedium,
                        color = GlassColors.AccentSoft
                    )
                }

                // Subtle placeholder widget card
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 38.dp)
                        .clip(RoundedCornerShape(16.dp))
                        .background(Color.White.copy(alpha = 0.08f))
                        .border(1.dp, Color.White.copy(alpha = 0.10f), RoundedCornerShape(16.dp))
                        .padding(horizontal = 14.dp, vertical = 10.dp),
                    contentAlignment = Alignment.CenterStart
                ) {
                    Text(
                        text = "Home canvas",
                        style = MaterialTheme.typography.labelMedium,
                        color = Color.White.copy(alpha = 0.55f)
                    )
                }

                // Live Dock preview
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .then(dockModifier)
                        .padding(horizontal = 6.dp, vertical = 8.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceEvenly,
                        verticalAlignment = Alignment.Top
                    ) {
                        for (i in 0 until dockCols) {
                            val app = dockApps.getOrNull(i)
                            Column(
                                modifier = Modifier
                                    .weight(1f)
                                    .padding(horizontal = 2.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(2.dp)
                            ) {
                                if (app != null) {
                                    AdaptiveAppIcon(
                                        app = app,
                                        appRepository = appRepository,
                                        appearance = settings.iconAppearance,
                                        size = iconSize
                                    )
                                } else {
                                    Box(
                                        modifier = Modifier
                                            .size(iconSize)
                                            .clip(CircleShape)
                                            .background(Color.White.copy(alpha = 0.12f))
                                    )
                                }
                                if (settings.showDockLabels) {
                                    Text(
                                        text = app?.label.orEmpty(),
                                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                                        color = GlassColors.TextPrimary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        textAlign = TextAlign.Center
                                    )
                                }
                            }
                        }
                    }
                    if (settings.showDockPageIndicator) {
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(5.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                Modifier
                                    .size(width = 9.dp, height = 4.dp)
                                    .background(GlassColors.AccentSoft, CircleShape)
                            )
                            Box(
                                Modifier
                                    .size(4.dp)
                                    .background(GlassColors.TextSecondary.copy(alpha = 0.45f), CircleShape)
                            )
                        }
                    }
                }
            }
        }
    }

@Composable
private fun AppDrawerPreviewCard(
    uiState: LauncherUiState,
    appRepository: AppRepository,
    previewIconSizeDp: Int,
    previewLabelSizeSp: Int
) {
    val settings = uiState.settings
    val cols = settings.drawerColumns.coerceIn(4, 6)
    val iconSize = (previewIconSizeDp * 0.84f).roundToInt().coerceIn(32, 54).dp
    val labelSp = previewLabelSizeSp.coerceIn(10, 16)
    val labelLines = if (settings.drawerTwoLineLabels) 2 else 1
    val isAmoled = settings.isDark(isSystemInDarkTheme()) && settings.amoledBlack
    val scheme = MaterialTheme.colorScheme
    val bgColor = when {
        isAmoled -> Color.Black
        settings.surfaceStyle == SurfaceStyle.MATERIAL_EXPRESSIVE -> scheme.surfaceContainerHigh
        settings.surfaceStyle == SurfaceStyle.FLAT -> Color(0xFF0E1118)
        else -> Color(0xFF131929)
    }
    val textColor = if (!isAmoled && settings.surfaceStyle == SurfaceStyle.MATERIAL_EXPRESSIVE) {
        scheme.onSurface
    } else {
        GlassColors.TextPrimary
    }
    val mutedColor = if (!isAmoled && settings.surfaceStyle == SurfaceStyle.MATERIAL_EXPRESSIVE) {
        scheme.onSurfaceVariant
    } else {
        GlassColors.TextSecondary
    }
    val previewApps = remember(uiState.allApps, cols) {
        uiState.allApps.take(cols * 2)
    }
    val folderBg = when (settings.folderBackgroundMode) {
        FolderBackgroundMode.LIGHT -> Color.White.copy(alpha = 0.82f)
        FolderBackgroundMode.DARK -> Color(0xFF141824).copy(alpha = 0.88f)
        FolderBackgroundMode.AUTO -> when (settings.surfaceStyle) {
            SurfaceStyle.MATERIAL_EXPRESSIVE -> scheme.surfaceContainerHighest
            SurfaceStyle.FLAT -> Color(0xFF232836)
            SurfaceStyle.GLASS -> Color(0x66222A3E)
        }
    }
    val folderPadding = when (settings.folderPreviewStyle) {
        FolderPreviewStyle.CONTAINED -> 4.dp
        FolderPreviewStyle.CLIPPED -> 1.dp
        FolderPreviewStyle.UNCLIPPED -> 0.dp
    }
    val folderMiniSize = ((iconSize.value - if (settings.folderPreviewStyle == FolderPreviewStyle.CONTAINED) 12f else 4f) / 2f)
        .roundToInt().coerceIn(12, 24).dp

    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(28.dp),
        color = bgColor
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 4.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "App Drawer Preview",
                    style = MaterialTheme.typography.labelLarge,
                    color = mutedColor
                )
                Text(
                    text = "$cols cols · $previewIconSizeDp dp",
                    style = MaterialTheme.typography.labelMedium,
                    color = scheme.primary
                )
            }

            // Two preview rows: first slot is a live folder preview, rest are real apps
            for (rowIndex in 0 until 2) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    for (colIndex in 0 until cols) {
                        val flatIdx = rowIndex * cols + colIndex
                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .padding(horizontal = 2.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(3.dp)
                        ) {
                            if (flatIdx == 0 && previewApps.isNotEmpty()) {
                                val containerMod = if (settings.folderPreviewStyle == FolderPreviewStyle.UNCLIPPED) {
                                    Modifier.size(iconSize)
                                } else {
                                    Modifier
                                        .size(iconSize)
                                        .clip(RoundedCornerShape(14.dp))
                                        .background(folderBg)
                                        .border(1.dp, Color.White.copy(alpha = 0.16f), RoundedCornerShape(14.dp))
                                        .padding(folderPadding)
                                }
                                Box(modifier = containerMod, contentAlignment = Alignment.Center) {
                                    Column(
                                        verticalArrangement = Arrangement.spacedBy(2.dp),
                                        horizontalAlignment = Alignment.CenterHorizontally
                                    ) {
                                        for (r in 0 until 2) {
                                            Row(horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                                                for (c in 0 until 2) {
                                                    val fApp = previewApps.getOrNull(r * 2 + c)
                                                    if (fApp != null) {
                                                        AdaptiveAppIcon(
                                                            app = fApp,
                                                            appRepository = appRepository,
                                                            appearance = settings.iconAppearance,
                                                            size = folderMiniSize
                                                        )
                                                    } else {
                                                        Box(Modifier.size(folderMiniSize))
                                                    }
                                                }
                                            }
                                        }
                                    }
                                }
                                if (settings.showDrawerLabels) {
                                    Text(
                                        text = "Folder",
                                        style = MaterialTheme.typography.labelSmall.copy(
                                            fontSize = labelSp.sp,
                                            lineHeight = (labelSp + 3).sp
                                        ),
                                        color = textColor,
                                        minLines = labelLines,
                                        maxLines = labelLines,
                                        overflow = TextOverflow.Ellipsis,
                                        textAlign = TextAlign.Center
                                    )
                                }
                            } else {
                                val app = previewApps.getOrNull(flatIdx)
                                if (app != null) {
                                    AdaptiveAppIcon(
                                        app = app,
                                        appRepository = appRepository,
                                        appearance = settings.iconAppearance,
                                        size = iconSize,
                                        highlightNew = settings.highlightNewApps && flatIdx == 1
                                    )
                                    if (settings.showDrawerLabels) {
                                        Text(
                                            text = app.label,
                                            style = MaterialTheme.typography.labelSmall.copy(
                                                fontSize = labelSp.sp,
                                                lineHeight = (labelSp + 3).sp
                                            ),
                                            color = textColor,
                                            minLines = labelLines,
                                            maxLines = labelLines,
                                            overflow = TextOverflow.Ellipsis,
                                            textAlign = TextAlign.Center
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            if (settings.showCategoryBar) {
                val visibleCats = settings.visibleDrawerCategories
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(18.dp))
                        .background(Color.White.copy(alpha = 0.08f))
                        .padding(horizontal = 4.dp, vertical = 4.dp),
                    horizontalArrangement = Arrangement.SpaceEvenly
                ) {
                    visibleCats.take(6).forEachIndexed { idx, cat ->
                        val isSelected = idx == 0
                        val tabTint = if (isSelected) {
                            if (settings.surfaceStyle == SurfaceStyle.MATERIAL_EXPRESSIVE) scheme.onPrimaryContainer
                            else GlassColors.AccentSoft
                        } else {
                            mutedColor
                        }
                        val tabIcon = LauncherIconGlyphs.resolve(cat.iconKey)
                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(14.dp))
                                .background(
                                    if (isSelected) {
                                        if (settings.surfaceStyle == SurfaceStyle.MATERIAL_EXPRESSIVE) scheme.primaryContainer
                                        else GlassColors.AccentBlue.copy(alpha = 0.22f)
                                    } else {
                                        Color.Transparent
                                    }
                                )
                                .padding(vertical = 5.dp, horizontal = 2.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(2.dp)
                        ) {
                            Icon(
                                imageVector = tabIcon,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp),
                                tint = tabTint
                            )
                            if (settings.showCategoryLabels) {
                                Text(
                                    text = cat.shortLabel,
                                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp),
                                    color = tabTint,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SettingsCard(
    title: String,
    color: Color = Color.Unspecified,
    content: @Composable ColumnScope.() -> Unit
) {
    val scheme = MaterialTheme.colorScheme
    if (color != Color.Unspecified) {
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(20.dp),
            color = color
        ) {
            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(title, style = MaterialTheme.typography.labelLarge, color = scheme.primary)
                content()
            }
        }
    } else {
        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.labelLarge,
                color = scheme.primary,
                modifier = Modifier.padding(top = 4.dp)
            )
            content()
            HorizontalDivider(
                color = scheme.outlineVariant.copy(alpha = 0.25f),
                modifier = Modifier.padding(top = 6.dp)
            )
        }
    }
}

@Composable
private fun <T> SettingsChoiceRow(
    title: String,
    choices: List<T>,
    selected: T,
    label: (T) -> String,
    subtitle: String = label(selected),
    onSelect: (T) -> Unit
) {
    var open by remember { mutableStateOf(false) }
    val scheme = MaterialTheme.colorScheme
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .clickable(role = Role.Button) { open = true }
            .padding(vertical = 8.dp, horizontal = 2.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(title, style = MaterialTheme.typography.bodyLarge, color = scheme.onSurface)
            Text(subtitle, style = MaterialTheme.typography.bodySmall, color = scheme.onSurfaceVariant)
        }
        Icon(
            imageVector = Icons.AutoMirrored.Rounded.ArrowForwardIos,
            contentDescription = null,
            modifier = Modifier.size(14.dp),
            tint = scheme.onSurfaceVariant.copy(alpha = 0.65f)
        )
    }
    if (open) {
        AlertDialog(
            onDismissRequest = { open = false },
            title = { Text(title) },
            containerColor = scheme.surfaceContainerHigh,
            text = {
                Column(modifier = Modifier.selectableGroup()) {
                    choices.forEach { choice ->
                        val isSelected = choice == selected
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .selectable(selected = isSelected, role = Role.RadioButton) {
                                    open = false
                                    onSelect(choice)
                                }
                                .padding(vertical = 10.dp, horizontal = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            RadioButton(selected = isSelected, onClick = null)
                            Text(
                                text = label(choice),
                                style = MaterialTheme.typography.bodyLarge,
                                color = if (isSelected) scheme.primary else scheme.onSurface
                            )
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { open = false }) { Text("Cancel") }
            }
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ColorSwatches(colors: List<Long>, selectedColor: Long, onSelect: (Long) -> Unit) {
    val scheme = MaterialTheme.colorScheme
    FlowRow(modifier = Modifier.selectableGroup()) {
        colors.forEach { argb ->
            val selected = selectedColor == argb
            Box(
                modifier = Modifier.size(48.dp)
                    .clip(CircleShape)
                    .selectable(selected = selected, role = Role.RadioButton) { onSelect(argb) }
                    .semantics { contentDescription = "#${rgbHex(argb)}" },
                contentAlignment = Alignment.Center
            ) {
                Box(
                    modifier = Modifier.size(36.dp)
                        .background(Color(argb), CircleShape)
                        .border(
                            width = if (selected) 2.dp else 1.dp,
                            color = if (selected) scheme.primary else scheme.outlineVariant,
                            shape = CircleShape
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    if (selected) {
                        Surface(shape = CircleShape, color = scheme.primaryContainer) {
                            Icon(
                                Icons.Rounded.Check,
                                contentDescription = null,
                                modifier = Modifier.size(20.dp).padding(2.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}

private fun rgbHex(argb: Long): String = (argb and 0xFFFFFFL).toString(16).padStart(6, '0').uppercase()

@Composable
private fun SettingsToggle(
    label: String,
    checked: Boolean,
    subtitle: String? = null,
    enabled: Boolean = true,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .clickable(enabled = enabled, role = Role.Switch) { onCheckedChange(!checked) }
            .padding(vertical = 6.dp, horizontal = 2.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(label, style = MaterialTheme.typography.bodyLarge)
            subtitle?.let {
                Text(it, color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.bodySmall)
            }
        }
        Switch(
            checked = checked,
            enabled = enabled,
            onCheckedChange = onCheckedChange,
            modifier = Modifier.semantics { contentDescription = label }
        )
    }
}

@Composable
private fun SettingsSlider(
    label: String,
    value: Float,
    range: ClosedFloatingPointRange<Float>,
    valueLabel: String = "${(value * 100).roundToInt()}%",
    onValueChangeFinished: (() -> Unit)? = null,
    onValueChange: (Float) -> Unit
) {
    Column {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(label, Modifier.weight(1f), style = MaterialTheme.typography.bodyLarge)
            Text(valueLabel, color = MaterialTheme.colorScheme.primary, style = MaterialTheme.typography.labelLarge)
        }
        Slider(
            value = value,
            onValueChange = onValueChange,
            onValueChangeFinished = onValueChangeFinished,
            valueRange = range,
            modifier = Modifier.fillMaxWidth().semantics { contentDescription = label }
        )
    }
}

@Composable
private fun GestureSelector(label: String, current: GestureAction, onSelect: (GestureAction) -> Unit) {
    var expanded by remember { mutableStateOf(false) }
    val scheme = MaterialTheme.colorScheme
    Box(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(14.dp))
                .clickable(role = Role.Button) { expanded = true }
                .padding(vertical = 10.dp, horizontal = 2.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(label, style = MaterialTheme.typography.bodyLarge, color = scheme.onSurface)
                Text(current.label, style = MaterialTheme.typography.bodySmall, color = scheme.primary)
            }
            Icon(
                imageVector = Icons.Rounded.ArrowDropDown,
                contentDescription = null,
                tint = scheme.onSurfaceVariant
            )
        }
        DropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
            for (action in GestureAction.entries) {
                DropdownMenuItem(
                    text = { Text(action.label) },
                    onClick = {
                        onSelect(action)
                        expanded = false
                    }
                )
            }
        }
    }
}

@Composable
private fun ChangeVaultKeyDialog(
    configured: Boolean,
    onDismiss: () -> Unit,
    onSave: (String?, String, (String?) -> Unit) -> Unit
) {
    val focusManager = LocalFocusManager.current
    var currentKey by remember { mutableStateOf("") }
    var newKey by remember { mutableStateOf("") }
    var confirmation by remember { mutableStateOf("") }
    var saving by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = { if (!saving) onDismiss() },
        title = { Text(if (configured) "Change Vault Key" else "Create Vault Key") },
        containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                if (configured) {
                    VaultKeyField("Current key", currentKey, enabled = !saving) {
                        currentKey = it
                        error = null
                    }
                }
                VaultKeyField("New key or PIN", newKey, enabled = !saving) {
                    newKey = it
                    error = null
                }
                VaultKeyField("Confirm new key", confirmation, enabled = !saving) {
                    confirmation = it
                    error = null
                }
                error?.let { Text(it, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.labelMedium) }
            }
        },
        confirmButton = {
            Button(
                enabled = !saving && (!configured || currentKey.isNotEmpty()),
                onClick = {
                    val validation = vaultKeyValidation(newKey, confirmation)
                    error = validation
                    if (validation == null) {
                        focusManager.clearFocus()
                        saving = true
                        onSave(currentKey.takeIf { configured }, newKey) { result ->
                            saving = false
                            error = result
                            if (result == null) onDismiss()
                        }
                    }
                }
            ) {
                Text("Save Key")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss, enabled = !saving) { Text("Cancel") }
        }
    )
}
