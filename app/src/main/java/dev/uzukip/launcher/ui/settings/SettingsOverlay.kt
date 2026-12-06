package dev.uzukip.launcher.ui.settings

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.ArrowForwardIos
import androidx.compose.material.icons.rounded.Apps
import androidx.compose.material.icons.rounded.ArrowDropDown
import androidx.compose.material.icons.rounded.AutoAwesomeMosaic
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.Wallpaper
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LargeTopAppBar
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.LocalLifecycleOwner
import dev.uzukip.launcher.data.AppRepository
import dev.uzukip.launcher.data.SecurityHelper
import dev.uzukip.launcher.model.ColorSource
import dev.uzukip.launcher.model.GestureAction
import dev.uzukip.launcher.model.IconAppearanceConfig
import dev.uzukip.launcher.model.IconBackgroundMode
import dev.uzukip.launcher.model.IconShape
import dev.uzukip.launcher.model.LauncherOverlay
import dev.uzukip.launcher.model.LauncherSettings
import dev.uzukip.launcher.model.SurfaceStyle
import dev.uzukip.launcher.model.ThemeMode
import dev.uzukip.launcher.model.VibrationStrength
import dev.uzukip.launcher.ui.LauncherUiState
import dev.uzukip.launcher.ui.hidden.VaultKeyField
import dev.uzukip.launcher.ui.hidden.vaultKeyValidation
import dev.uzukip.launcher.ui.icons.AdaptiveAppIcon
import dev.uzukip.launcher.ui.theme.GlassColors
import kotlin.math.roundToInt

private enum class SettingsSection(val title: String) {
    HOME("Settings"),
    THEME("Theme & Colors"),
    ICONS("Icon Appearance"),
    HOME_DOCK("Home Screen & Dock"),
    DRAWER("App Drawer"),
    SECURITY("Hidden Apps & Security")
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun SettingsOverlay(
    uiState: LauncherUiState,
    appRepository: AppRepository,
    supportsWallpaperColors: Boolean,
    supportsVibration: Boolean,
    onVibrationPreview: (Int) -> Unit,
    onClose: () -> Unit,
    onUpdateSettings: ((LauncherSettings) -> LauncherSettings) -> Unit,
    onUpdateIconAppearance: ((IconAppearanceConfig) -> IconAppearanceConfig) -> Unit,
    onResetCategories: () -> Unit,
    onOpenWallpaper: () -> Unit,
    onOpenDefaultLauncherSettings: () -> Unit,
    onOpenHiddenVault: () -> Unit,
    onChangeVaultKey: (String?, String, (String?) -> Unit) -> Unit,
    modifier: Modifier = Modifier
) {
    val settings = uiState.settings
    val isActive = uiState.activeOverlay == LauncherOverlay.SETTINGS
    var currentSection by rememberSaveable { mutableStateOf(SettingsSection.HOME) }
    var showChangeKey by remember { mutableStateOf(false) }
    val homeScrollState = rememberScrollState()
    val homeScrollBehavior = TopAppBarDefaults.exitUntilCollapsedScrollBehavior(rememberTopAppBarState())
    val motion = MaterialTheme.motionScheme
    val towardEnd = if (LocalLayoutDirection.current == LayoutDirection.Ltr) 1 else -1

    BackHandler(enabled = isActive && currentSection != SettingsSection.HOME) {
        currentSection = SettingsSection.HOME
    }

    AnimatedContent(
        targetState = currentSection,
        modifier = modifier
            .fillMaxSize()
            .clipToBounds()
            .background(MaterialTheme.colorScheme.surface),
        transitionSpec = {
            val direction = if (targetState == SettingsSection.HOME) -towardEnd else towardEnd
            val enter = fadeIn(motion.fastEffectsSpec()) +
                slideInHorizontally(motion.defaultSpatialSpec()) { direction * it / 8 }
            val exit = fadeOut(motion.fastEffectsSpec()) +
                slideOutHorizontally(motion.defaultSpatialSpec()) { -direction * it / 8 }
            enter togetherWith exit
        },
        label = "Settings navigation"
    ) { section ->
        val isHome = section == SettingsSection.HOME
        val scrollState = if (isHome) homeScrollState else rememberScrollState()
        val navigationIcon: @Composable () -> Unit = {
            IconButton(onClick = {
                if (isHome) onClose() else currentSection = SettingsSection.HOME
            }) {
                Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back")
            }
        }
        Scaffold(
            modifier = if (isHome) {
                Modifier.fillMaxSize().nestedScroll(homeScrollBehavior.nestedScrollConnection)
            } else {
                Modifier.fillMaxSize()
            },
            containerColor = MaterialTheme.colorScheme.surface,
            topBar = {
                if (isHome) {
                    LargeTopAppBar(
                        title = { Text(section.title) },
                        navigationIcon = navigationIcon,
                        scrollBehavior = homeScrollBehavior
                    )
                } else {
                    TopAppBar(title = { Text(section.title) }, navigationIcon = navigationIcon)
                }
            }
        ) { innerPadding ->
            Column(
                modifier = Modifier.fillMaxSize()
                    .padding(innerPadding)
                    .consumeWindowInsets(innerPadding)
                    .imePadding()
                    .verticalScroll(scrollState)
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(if (isHome) 20.dp else 12.dp)
            ) {
                when (section) {
                    SettingsSection.HOME -> SettingsHome(
                        uiState = uiState,
                        supportsWallpaperColors = supportsWallpaperColors,
                        onNavigate = { currentSection = it },
                        onOpenWallpaper = onOpenWallpaper,
                        onOpenDefaultLauncherSettings = onOpenDefaultLauncherSettings
                    )
                    SettingsSection.THEME -> ThemeSettings(
                        settings, supportsWallpaperColors, supportsVibration, onVibrationPreview, onUpdateSettings
                    )
                    SettingsSection.ICONS -> IconAppearanceControls(uiState, appRepository, onUpdateIconAppearance)
                    SettingsSection.HOME_DOCK -> HomeDockSettings(
                        settings, onUpdateSettings, onOpenWallpaper, onOpenDefaultLauncherSettings
                    )
                    SettingsSection.DRAWER -> DrawerSettings(settings, onUpdateSettings, onResetCategories)
                    SettingsSection.SECURITY -> SecuritySettings(
                        settings, onUpdateSettings, onOpenHiddenVault, onChangeVaultKey = { showChangeKey = true }
                    )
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
    val onClick: () -> Unit
)

@Composable
private fun SettingsHome(
    uiState: LauncherUiState,
    supportsWallpaperColors: Boolean,
    onNavigate: (SettingsSection) -> Unit,
    onOpenWallpaper: () -> Unit,
    onOpenDefaultLauncherSettings: () -> Unit
) {
    val settings = uiState.settings
    val appearance = settings.iconAppearance
    val colors = MaterialTheme.colorScheme
    val colorSource = settings.colorSource.availableSource(supportsWallpaperColors)
    val dockLabels = if (settings.showDockLabels) "on" else "off"
    val dockPages = uiState.dockPages.size
    val dockPageLabel = if (dockPages == 1) "page" else "pages"
    val drawerStack = if (settings.stackFromBottom) "Bottom stack" else "Top stack"

    SettingsLinkGroup(
        "Appearance",
        SettingsLink(
            SettingsSection.THEME.title, Icons.Rounded.Palette, colors.primaryContainer,
            "${settings.themeMode.label} · ${colorSource.label} · ${settings.surfaceStyle.label}"
        ) { onNavigate(SettingsSection.THEME) },
        SettingsLink(
            SettingsSection.ICONS.title, Icons.Rounded.AutoAwesomeMosaic, colors.secondaryContainer,
            "${appearance.shape.label} · ${appearance.backgroundMode.label}"
        ) { onNavigate(SettingsSection.ICONS) }
    )
    SettingsLinkGroup(
        "Launcher",
        SettingsLink(
            SettingsSection.HOME_DOCK.title, Icons.Rounded.Home, colors.tertiaryContainer,
            "$dockPages dock $dockPageLabel · Labels $dockLabels"
        ) { onNavigate(SettingsSection.HOME_DOCK) },
        SettingsLink(
            SettingsSection.DRAWER.title, Icons.Rounded.Apps, colors.primaryContainer,
            "${settings.drawerColumns} columns · $drawerStack"
        ) { onNavigate(SettingsSection.DRAWER) }
    )
    SettingsLinkGroup(
        "Privacy",
        SettingsLink(
            SettingsSection.SECURITY.title, Icons.Rounded.Shield, colors.secondaryContainer,
            if (uiState.isVaultConfigured) "${uiState.hiddenApps.size} hidden · Protected" else "Not configured"
        ) { onNavigate(SettingsSection.SECURITY) }
    )
    SettingsLinkGroup(
        "Quick actions",
        SettingsLink("Change Wallpaper", Icons.Rounded.Wallpaper, colors.tertiaryContainer, onClick = onOpenWallpaper),
        SettingsLink(
            "Set as Default Launcher", Icons.Rounded.Home, colors.primaryContainer,
            onClick = onOpenDefaultLauncherSettings
        ),
        showChevron = false
    )
}

@Composable
private fun SettingsLinkGroup(label: String, vararg links: SettingsLink, showChevron: Boolean = true) {
    val colors = MaterialTheme.colorScheme
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(
            label,
            modifier = Modifier.padding(start = 12.dp),
            style = MaterialTheme.typography.labelLarge,
            color = colors.primary
        )
        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
            links.forEachIndexed { index, link ->
                val shape = when {
                    links.size == 1 -> RoundedCornerShape(24.dp)
                    index == 0 -> RoundedCornerShape(24.dp, 24.dp, 6.dp, 6.dp)
                    index == links.lastIndex -> RoundedCornerShape(6.dp, 6.dp, 24.dp, 24.dp)
                    else -> RoundedCornerShape(6.dp)
                }
                Surface(
                    onClick = link.onClick,
                    modifier = Modifier.fillMaxWidth(),
                    shape = shape,
                    color = colors.surfaceContainerLow
                ) {
                    Row(
                        modifier = Modifier.heightIn(min = 64.dp).padding(horizontal = 16.dp, vertical = 10.dp),
                        horizontalArrangement = Arrangement.spacedBy(14.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Surface(shape = CircleShape, color = link.badgeColor) {
                            Box(Modifier.size(40.dp), contentAlignment = Alignment.Center) {
                                Icon(link.icon, contentDescription = null, modifier = Modifier.size(22.dp))
                            }
                        }
                        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text(link.title, style = MaterialTheme.typography.titleMedium)
                            link.subtitle?.let {
                                Text(it, style = MaterialTheme.typography.bodyMedium, color = colors.onSurfaceVariant)
                            }
                        }
                        if (showChevron) {
                            Icon(
                                Icons.AutoMirrored.Rounded.ArrowForwardIos,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp),
                                tint = colors.onSurfaceVariant
                            )
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ThemeSettings(
    settings: LauncherSettings,
    supportsWallpaperColors: Boolean,
    supportsVibration: Boolean,
    onVibrationPreview: (Int) -> Unit,
    onUpdateSettings: ((LauncherSettings) -> LauncherSettings) -> Unit
) {
    val source = settings.colorSource.availableSource(supportsWallpaperColors)
    var seedHex by rememberSaveable(settings.seedArgb) { mutableStateOf(rgbHex(settings.seedArgb)) }

    SettingsCard("Theme Mode") {
        SettingsSegments(ThemeMode.entries, settings.themeMode, ThemeMode::label) { mode ->
            onUpdateSettings { it.copy(themeMode = mode) }
        }
    }
    SettingsCard("Launcher Aesthetic") {
        SettingsSegments(SurfaceStyle.entries, settings.surfaceStyle, SurfaceStyle::label) { style ->
            onUpdateSettings { it.copy(surfaceStyle = style) }
        }
    }
    SettingsCard("Color Source") {
        val sources = ColorSource.entries.filter { supportsWallpaperColors || it != ColorSource.WALLPAPER }
        SettingsSegments(sources, source, ColorSource::label) { next ->
            onUpdateSettings { it.copy(colorSource = next) }
        }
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
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                for (strength in VibrationStrength.entries) {
                    FilterChip(
                        selected = settings.vibrationStrength == strength,
                        onClick = {
                            val next = settings.copy(vibrationStrength = strength)
                            onUpdateSettings { it.copy(vibrationStrength = strength) }
                            onVibrationPreview(next.vibrationMs)
                        },
                        label = { Text(strength.label) }
                    )
                }
            }
            if (settings.vibrationStrength == VibrationStrength.CUSTOM) {
                var durationMs by remember { mutableIntStateOf(settings.vibrationMs) }
                SettingsSlider(
                    label = "Vibration Duration",
                    value = durationMs.toFloat(),
                    range = 1f..200f,
                    valueLabel = "$durationMs ms",
                    onValueChangeFinished = {
                        val duration = durationMs
                        onUpdateSettings { it.copy(customVibrationMs = duration) }
                        onVibrationPreview(duration)
                    }
                ) { durationMs = it.roundToInt() }
            }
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
    if (previewApps.isNotEmpty()) {
        SettingsCard("Live Icon Preview", color = MaterialTheme.colorScheme.surfaceContainerHigh) {
            FlowRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceEvenly,
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                previewApps.forEach { app ->
                    AdaptiveAppIcon(app, appRepository, appearance, size = 56.dp)
                }
            }
        }
    }
    SettingsCard("Icon Shape") {
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            for (shape in IconShape.entries) {
                FilterChip(
                    selected = appearance.shape == shape,
                    onClick = { onUpdateIconAppearance { it.copy(shape = shape) } },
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
private fun HomeDockSettings(
    settings: LauncherSettings,
    onUpdateSettings: ((LauncherSettings) -> LauncherSettings) -> Unit,
    onOpenWallpaper: () -> Unit,
    onOpenDefaultLauncherSettings: () -> Unit
) {
    SettingsCard("Dock") {
        SettingsToggle("Show dock background", settings.showDockBackground) { enabled ->
            onUpdateSettings { it.copy(showDockBackground = enabled) }
        }
        SettingsToggle("Show dock page indicator", settings.showDockPageIndicator) { enabled ->
            onUpdateSettings { it.copy(showDockPageIndicator = enabled) }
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
    SettingsCard("Gestures") {
        GestureSelector("Swipe Down", settings.swipeDownAction) { action ->
            onUpdateSettings { it.copy(swipeDownAction = action) }
        }
        GestureSelector("Double Tap", settings.doubleTapAction) { action ->
            onUpdateSettings { it.copy(doubleTapAction = action) }
        }
    }
    SettingsCard("Launcher shortcuts") {
        FilledTonalButton(onClick = onOpenWallpaper, modifier = Modifier.fillMaxWidth()) {
            Text("Change Wallpaper")
        }
        OutlinedButton(onClick = onOpenDefaultLauncherSettings, modifier = Modifier.fillMaxWidth()) {
            Text("Set as Default Launcher")
        }
    }
}

@Composable
private fun DrawerSettings(
    settings: LauncherSettings,
    onUpdateSettings: ((LauncherSettings) -> LauncherSettings) -> Unit,
    onResetCategories: () -> Unit
) {
    SettingsCard("Grid Columns") {
        SettingsSegments((4..6).toList(), settings.drawerColumns, Int::toString) { columns ->
            onUpdateSettings { it.copy(drawerColumns = columns) }
        }
    }
    SettingsCard("Drawer behavior") {
        SettingsToggle("Stack icons from the bottom", settings.stackFromBottom) { enabled ->
            onUpdateSettings { it.copy(stackFromBottom = enabled) }
        }
        SettingsToggle("Flow icons from bottom-right first", settings.bottomRightIconFlow) { enabled ->
            onUpdateSettings { it.copy(bottomRightIconFlow = enabled) }
        }
        SettingsToggle("Show app labels", settings.showDrawerLabels) { enabled ->
            onUpdateSettings { it.copy(showDrawerLabels = enabled) }
        }
        SettingsToggle("Remember last category", settings.rememberLastCategory) { enabled ->
            onUpdateSettings { it.copy(rememberLastCategory = enabled) }
        }
    }
    SettingsCard("Categories") {
        FilledTonalButton(onClick = onResetCategories, modifier = Modifier.fillMaxWidth()) {
            Text("Reset Auto-Categories")
        }
    }
}

@Composable
private fun SecuritySettings(
    settings: LauncherSettings,
    onUpdateSettings: ((LauncherSettings) -> LauncherSettings) -> Unit,
    onOpenHiddenVault: () -> Unit,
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
        FilledTonalButton(onClick = onOpenHiddenVault, modifier = Modifier.fillMaxWidth()) {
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
private fun SettingsCard(
    title: String,
    color: Color = MaterialTheme.colorScheme.surfaceContainerLow,
    content: @Composable ColumnScope.() -> Unit
) {
    Surface(modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(28.dp), color = color) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(title, style = MaterialTheme.typography.titleMedium)
            content()
        }
    }
}

@Composable
private fun <T> SettingsSegments(
    choices: List<T>,
    selected: T,
    label: (T) -> String,
    onSelect: (T) -> Unit
) {
    SingleChoiceSegmentedButtonRow(Modifier.fillMaxWidth()) {
        choices.forEachIndexed { index, choice ->
            SegmentedButton(
                shape = SegmentedButtonDefaults.itemShape(index, choices.size),
                selected = choice == selected,
                onClick = { onSelect(choice) },
                contentPadding = PaddingValues(horizontal = 4.dp, vertical = 8.dp)
            ) {
                Text(label(choice), textAlign = TextAlign.Center)
            }
        }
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
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(Modifier.weight(1f)) {
            Text(label, style = MaterialTheme.typography.bodyLarge)
            subtitle?.let {
                Text(it, color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.bodyMedium)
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
    Column {
        Text(label, style = MaterialTheme.typography.bodyLarge)
        Box {
            OutlinedButton(onClick = { expanded = true }, modifier = Modifier.fillMaxWidth()) {
                Text(current.label, Modifier.weight(1f))
                Icon(Icons.Rounded.ArrowDropDown, contentDescription = null)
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
