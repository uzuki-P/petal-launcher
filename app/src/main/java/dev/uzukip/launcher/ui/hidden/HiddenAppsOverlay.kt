package dev.uzukip.launcher.ui.hidden

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.fragment.app.FragmentActivity
import androidx.lifecycle.Lifecycle
import dev.uzukip.launcher.data.AppRepository
import dev.uzukip.launcher.data.AppShortcutItem
import dev.uzukip.launcher.data.SecurityHelper
import dev.uzukip.launcher.model.AppInfo
import dev.uzukip.launcher.model.LauncherOverlay
import dev.uzukip.launcher.model.LauncherSettings
import dev.uzukip.launcher.platform.NotificationBadgeStore
import dev.uzukip.launcher.ui.LauncherUiState
import dev.uzukip.launcher.ui.components.AppActionDialog
import dev.uzukip.launcher.ui.components.verticalScrollEdgeShadows
import dev.uzukip.launcher.ui.icons.AdaptiveAppIcon

@Composable
fun HiddenAppsOverlay(
    uiState: LauncherUiState,
    appRepository: AppRepository,
    activity: FragmentActivity,
    session: Int,
    onClose: () -> Unit,
    onLock: () -> Unit,
    onSetupKey: (String) -> Unit,
    onVerifyKey: (String, (Boolean) -> Unit) -> Unit,
    onBiometricAuthenticated: () -> Unit,
    onUpdateSettings: ((LauncherSettings) -> LauncherSettings) -> Unit,
    onLaunchApp: (AppInfo) -> Unit,
    onLaunchShortcut: (AppShortcutItem) -> Unit,
    onHideApp: (String) -> Unit,
    onUnhideApp: (String) -> Unit,
    onOpenAppInfo: (String) -> Unit,
    onRequestUninstall: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val lifecycleState by activity.lifecycle.currentStateFlow.collectAsState()
    val canUseBiometrics = remember(activity, lifecycleState) {
        SecurityHelper.canUseBiometrics(activity)
    }
    val biometricStatus = remember(activity, lifecycleState) {
        SecurityHelper.biometricStatusLabel(activity)
    }
    val isActive = uiState.activeOverlay == LauncherOverlay.HIDDEN_VAULT
    var autoPrompted by remember(isActive) { mutableStateOf(false) }

    Surface(
        modifier = modifier.fillMaxSize(),
        color = MaterialTheme.colorScheme.surface
    ) {
        Box(
            modifier = Modifier.fillMaxSize()
                .safeDrawingPadding()
                .padding(horizontal = 16.dp, vertical = 12.dp),
            contentAlignment = Alignment.BottomCenter
        ) {
            key(session) {
                when {
                    !uiState.isVaultConfigured -> VaultSetupCard(
                        settings = uiState.settings,
                        biometricStatus = biometricStatus,
                        onClose = onClose,
                        onSetupKey = onSetupKey,
                        onUpdateSettings = onUpdateSettings
                    )
                    !uiState.isVaultUnlocked -> VaultUnlockCard(
                        uiState = uiState,
                        activity = activity,
                        canUseBiometrics = canUseBiometrics,
                        canPrompt = isActive && lifecycleState == Lifecycle.State.RESUMED,
                        autoPrompted = autoPrompted,
                        onAutoPrompt = { autoPrompted = true },
                        onClose = onClose,
                        onVerifyKey = onVerifyKey,
                        onBiometricAuthenticated = onBiometricAuthenticated
                    )
                    isActive -> UnlockedVault(
                        uiState = uiState,
                        appRepository = appRepository,
                        onClose = onClose,
                        onLock = {
                            autoPrompted = true
                            onLock()
                        },
                        onLaunchApp = onLaunchApp,
                        onLaunchShortcut = onLaunchShortcut,
                        onHideApp = onHideApp,
                        onUnhideApp = onUnhideApp,
                        onOpenAppInfo = onOpenAppInfo,
                        onRequestUninstall = onRequestUninstall
                    )
                }
            }
        }
    }
}

@Composable
private fun VaultSetupCard(
    settings: LauncherSettings,
    biometricStatus: String,
    onClose: () -> Unit,
    onSetupKey: (String) -> Unit,
    onUpdateSettings: ((LauncherSettings) -> LauncherSettings) -> Unit
) {
    val focusManager = LocalFocusManager.current
    var key by remember { mutableStateOf("") }
    var confirmation by remember { mutableStateOf("") }
    var error by remember { mutableStateOf<String?>(null) }
    var saving by remember { mutableStateOf(false) }

    VaultCard("Protect Hidden Apps", onClose) {
        Text(
            "Create a key to protect your hidden apps. You can also unlock with your fingerprint or another enrolled biometric.",
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        VaultKeyField("Key or PIN", key, enabled = !saving, isError = error != null) {
            key = it
            error = null
        }
        VaultKeyField("Confirm key", confirmation, enabled = !saving, isError = error != null) {
            confirmation = it
            error = null
        }
        error?.let { VaultError(it) }
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f).padding(end = 12.dp)) {
                Text("Allow Fingerprint / Biometrics")
                Text(
                    biometricStatus,
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Switch(
                checked = settings.biometricEnabled,
                modifier = Modifier.semantics { contentDescription = "Allow Fingerprint / Biometrics" },
                onCheckedChange = { enabled ->
                    onUpdateSettings {
                        it.copy(
                            biometricEnabled = enabled,
                            requireKeyAndBiometric = enabled && it.requireKeyAndBiometric
                        )
                    }
                }
            )
        }
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Text("Require Both Key + Fingerprint", Modifier.weight(1f).padding(end = 12.dp))
            Switch(
                checked = settings.requireKeyAndBiometric,
                enabled = settings.biometricEnabled,
                modifier = Modifier.semantics { contentDescription = "Require Both Key + Fingerprint" },
                onCheckedChange = { required ->
                    onUpdateSettings { it.copy(requireKeyAndBiometric = required) }
                }
            )
        }
        Button(
            modifier = Modifier.fillMaxWidth(),
            enabled = !saving,
            onClick = {
                val validation = vaultKeyValidation(key, confirmation)
                error = validation
                if (validation == null) {
                    focusManager.clearFocus()
                    saving = true
                    onSetupKey(key)
                    key = ""
                    confirmation = ""
                }
            }
        ) {
            Text("Create Vault Key")
        }
    }
}

@Composable
private fun VaultUnlockCard(
    uiState: LauncherUiState,
    activity: FragmentActivity,
    canUseBiometrics: Boolean,
    canPrompt: Boolean,
    autoPrompted: Boolean,
    onAutoPrompt: () -> Unit,
    onClose: () -> Unit,
    onVerifyKey: (String, (Boolean) -> Unit) -> Unit,
    onBiometricAuthenticated: () -> Unit
) {
    val focusManager = LocalFocusManager.current
    val biometricsEnabled = uiState.settings.biometricEnabled && canUseBiometrics
    val requireBoth = uiState.settings.requireKeyAndBiometric
    val biometricVerified = uiState.vaultBiometricVerifiedStep
    val currentBiometricCallback by rememberUpdatedState(onBiometricAuthenticated)
    var key by remember { mutableStateOf("") }
    var keyError by remember { mutableStateOf<String?>(null) }
    var biometricError by remember { mutableStateOf<String?>(null) }
    var verifyingKey by remember { mutableStateOf(false) }

    fun promptBiometric() {
        biometricError = null
        SecurityHelper.promptBiometric(
            activity = activity,
            onSuccess = { currentBiometricCallback() },
            onError = { biometricError = it }
        )
    }

    LaunchedEffect(canPrompt, biometricsEnabled, biometricVerified, autoPrompted) {
        if (canPrompt && biometricsEnabled && !biometricVerified && !autoPrompted) {
            onAutoPrompt()
            promptBiometric()
        }
    }

    VaultCard("Unlock Hidden Apps", onClose) {
        if (requireBoth) {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                VaultStep(
                    label = "1. Key",
                    verified = uiState.vaultKeyVerifiedStep,
                    modifier = Modifier.weight(1f)
                )
                VaultStep(
                    label = "2. Fingerprint",
                    verified = biometricVerified,
                    available = biometricsEnabled,
                    modifier = Modifier.weight(1f)
                )
            }
            if (!biometricsEnabled) {
                Text(
                    "Biometrics are unavailable. Your key can unlock the vault.",
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
        if (biometricsEnabled) {
            OutlinedButton(
                onClick = { promptBiometric() },
                enabled = canPrompt,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text("Verify Fingerprint")
            }
            biometricError?.let { VaultError(it) }
        }
        VaultKeyField(
            label = "Key or PIN",
            value = key,
            enabled = !verifyingKey && !uiState.vaultKeyVerifiedStep,
            isError = keyError != null
        ) {
            key = it
            keyError = null
        }
        keyError?.let { VaultError(it) }
        Button(
            modifier = Modifier.fillMaxWidth(),
            enabled = key.isNotEmpty() && !verifyingKey && !uiState.vaultKeyVerifiedStep,
            onClick = {
                focusManager.clearFocus()
                verifyingKey = true
                onVerifyKey(key) { ok ->
                    verifyingKey = false
                    if (ok) {
                        key = ""
                        val biometricUnavailable = !uiState.settings.biometricEnabled ||
                            !SecurityHelper.canUseBiometrics(activity)
                        if (requireBoth && biometricUnavailable) {
                            currentBiometricCallback()
                        }
                    } else {
                        keyError = "That key is incorrect. Try again."
                    }
                }
            }
        ) {
            Text("Unlock")
        }
    }
}

@Composable
private fun VaultCard(
    title: String,
    onClose: () -> Unit,
    content: @Composable ColumnScope.() -> Unit
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(28.dp),
        color = MaterialTheme.colorScheme.surfaceContainerHigh
    ) {
        Column(
            modifier = Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Text(title, Modifier.weight(1f), style = MaterialTheme.typography.headlineSmall)
                TextButton(onClick = onClose) { Text("Close") }
            }
            content()
        }
    }
}

@Composable
private fun VaultStep(
    label: String,
    verified: Boolean,
    modifier: Modifier = Modifier,
    available: Boolean = true
) {
    val colors = MaterialTheme.colorScheme
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(16.dp),
        color = colors.surfaceContainerLow
    ) {
        Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(label, style = MaterialTheme.typography.labelMedium)
            Text(
                text = when {
                    !available -> "Unavailable"
                    verified -> "Verified"
                    else -> "Pending"
                },
                style = MaterialTheme.typography.labelMedium,
                color = if (available && verified) colors.primary else colors.onSurfaceVariant
            )
        }
    }
}

@OptIn(ExperimentalFoundationApi::class, ExperimentalMaterial3Api::class)
@Composable
private fun UnlockedVault(
    uiState: LauncherUiState,
    appRepository: AppRepository,
    onClose: () -> Unit,
    onLock: () -> Unit,
    onLaunchApp: (AppInfo) -> Unit,
    onLaunchShortcut: (AppShortcutItem) -> Unit,
    onHideApp: (String) -> Unit,
    onUnhideApp: (String) -> Unit,
    onOpenAppInfo: (String) -> Unit,
    onRequestUninstall: (String) -> Unit
) {
    var showPicker by remember { mutableStateOf(false) }
    var actionApp by remember { mutableStateOf<AppInfo?>(null) }
    val hiddenApps = uiState.hiddenApps
    val colors = MaterialTheme.colorScheme
    Column(Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text("Hidden Apps", style = MaterialTheme.typography.headlineSmall)
                Text(
                    "${hiddenApps.size} ${if (hiddenApps.size == 1) "app" else "apps"}",
                    color = colors.onSurfaceVariant
                )
            }
            TextButton(onClick = onLock) { Text("Lock") }
            TextButton(onClick = onClose) { Text("Close") }
        }
        if (hiddenApps.isEmpty()) {
            Box(
                modifier = Modifier.fillMaxWidth().weight(1f),
                contentAlignment = Alignment.BottomCenter
            ) {
                Surface(shape = RoundedCornerShape(28.dp), color = colors.surfaceContainerLow) {
                    Text(
                        "Apps you hide will appear here.",
                        modifier = Modifier.padding(horizontal = 20.dp, vertical = 14.dp),
                        color = colors.onSurfaceVariant
                    )
                }
            }
        } else {
            val settings = uiState.settings
            val badgeCounts = if (settings.showNotificationBadges) {
                NotificationBadgeStore.countsByPackage.collectAsState().value
            } else {
                emptyMap()
            }
            val originalDirection = LocalLayoutDirection.current
            val bottomRightFlow = settings.bottomRightIconFlow
            val gridDirection = if (bottomRightFlow) LayoutDirection.Rtl else originalDirection
            val iconSize = settings.drawerIconSizeDp.coerceIn(40, 64).dp
            val labelFontSize = settings.drawerLabelSizeSp.coerceIn(10, 16).sp
            val labelLines = if (settings.drawerTwoLineLabels) 2 else 1

            val hiddenGridState = rememberLazyGridState()
            CompositionLocalProvider(LocalLayoutDirection provides gridDirection) {
                LazyVerticalGrid(
                    state = hiddenGridState,
                    columns = GridCells.Fixed(settings.drawerColumns.coerceIn(4, 6)),
                    reverseLayout = bottomRightFlow,
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f)
                        .verticalScrollEdgeShadows(hiddenGridState, reverseLayout = bottomRightFlow),
                    contentPadding = PaddingValues(vertical = 4.dp),
                    verticalArrangement = if (bottomRightFlow || settings.stackFromBottom) {
                        Arrangement.spacedBy(10.dp, Alignment.Bottom)
                    } else {
                        Arrangement.spacedBy(10.dp, Alignment.Top)
                    },
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    items(hiddenApps, key = { it.componentKey }) { app ->
                        val badgeCount = if (settings.showNotificationBadges) {
                            badgeCounts[app.packageName] ?: 0
                        } else {
                            0
                        }
                        CompositionLocalProvider(LocalLayoutDirection provides originalDirection) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(12.dp))
                                    .combinedClickable(
                                        onClick = { onLaunchApp(app) },
                                        onLongClick = { actionApp = app },
                                        onLongClickLabel = "App options for ${app.label}"
                                    )
                                    .padding(horizontal = 4.dp, vertical = 5.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(3.dp)
                            ) {
                                AdaptiveAppIcon(
                                    app = app,
                                    appRepository = appRepository,
                                    appearance = settings.iconAppearance,
                                    size = iconSize,
                                    badgeCount = badgeCount,
                                    showBadgeCount = settings.showNotificationCount
                                )
                                if (settings.showDrawerLabels) {
                                    Text(
                                        text = app.label,
                                        minLines = labelLines,
                                        maxLines = labelLines,
                                        overflow = TextOverflow.Ellipsis,
                                        textAlign = TextAlign.Center,
                                        style = MaterialTheme.typography.labelSmall.copy(
                                            fontSize = labelFontSize,
                                            lineHeight = (settings.drawerLabelSizeSp.coerceIn(10, 16) + 3).sp
                                        )
                                    )
                                }
                            }
                        }
                    }
                }
            }
            Text(
                "Touch and hold an app for options or to unhide it.",
                color = colors.onSurfaceVariant,
                style = MaterialTheme.typography.labelMedium,
                modifier = Modifier.align(Alignment.CenterHorizontally)
            )
        }
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(28.dp),
            color = colors.surfaceContainerHigh
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Button(onClick = { showPicker = true }, modifier = Modifier.weight(1f)) {
                    Text("Hide More Apps", textAlign = TextAlign.Center)
                }
                OutlinedButton(onClick = onLock) { Text("Lock Vault") }
            }
        }
    }

    if (showPicker) {
        val visibleApps = remember(uiState.allApps, hiddenApps) {
            val hiddenPackages = hiddenApps.mapTo(mutableSetOf()) { it.packageName }
            uiState.allApps.filterNot { it.packageName in hiddenPackages }.distinctBy { it.packageName }
        }
        ModalBottomSheet(
            onDismissRequest = { showPicker = false },
            sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
            containerColor = colors.surfaceContainerHigh,
            contentColor = colors.onSurface
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .fillMaxHeight(0.92f)
                    .padding(horizontal = 16.dp)
                    .padding(bottom = 16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text("Hide More Apps", style = MaterialTheme.typography.headlineSmall)
                if (visibleApps.isEmpty()) {
                    Text("All installed apps are already hidden.", color = colors.onSurfaceVariant)
                } else {
                    Surface(
                        modifier = Modifier.fillMaxWidth().weight(1f),
                        shape = RoundedCornerShape(28.dp),
                        color = colors.surfaceContainerLow
                    ) {
                        val pickerListState = rememberLazyListState()
                        LazyColumn(
                            state = pickerListState,
                            modifier = Modifier
                                .fillMaxSize()
                                .verticalScrollEdgeShadows(pickerListState),
                            contentPadding = PaddingValues(vertical = 6.dp)
                        ) {
                            items(visibleApps, key = { it.componentKey }) { app ->
                                Row(
                                    modifier = Modifier.fillMaxWidth()
                                        .clickable(onClickLabel = "Hide ${app.label}") { onHideApp(app.packageName) }
                                        .padding(horizontal = 12.dp, vertical = 8.dp),
                                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    AdaptiveAppIcon(app, appRepository, uiState.settings.iconAppearance, size = 36.dp)
                                    Text(app.label, Modifier.weight(1f), maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    Text("Hide", color = colors.primary)
                                }
                            }
                        }
                    }
                }
                TextButton(onClick = { showPicker = false }, modifier = Modifier.align(Alignment.End)) {
                    Text("Done")
                }
            }
        }
    }

    actionApp?.let { app ->
        val packageName = app.packageName
        AppActionDialog(
            app = app,
            appRepository = appRepository,
            settings = uiState.settings,
            isHidden = true,
            onDismiss = { actionApp = null },
            onLaunchShortcut = onLaunchShortcut,
            onUnhideApp = { onUnhideApp(packageName) },
            onOpenAppInfo = { onOpenAppInfo(packageName) },
            onRequestUninstall = { onRequestUninstall(packageName) }
        )
    }
}

@Composable
internal fun VaultKeyField(
    label: String,
    value: String,
    enabled: Boolean = true,
    isError: Boolean = false,
    onValueChange: (String) -> Unit
) {
    OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        label = { Text(label) },
        singleLine = true,
        enabled = enabled,
        isError = isError,
        visualTransformation = PasswordVisualTransformation(),
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
        modifier = Modifier.fillMaxWidth()
    )
}

internal fun vaultKeyValidation(key: String, confirmation: String): String? = when {
    key.isBlank() || key.length < 4 -> "Use at least 4 characters for your key."
    key != confirmation -> "The keys do not match."
    else -> null
}

@Composable
private fun VaultError(message: String) {
    Text(message, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.labelMedium)
}
