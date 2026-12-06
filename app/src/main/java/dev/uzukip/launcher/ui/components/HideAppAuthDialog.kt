package dev.uzukip.launcher.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.fragment.app.FragmentActivity
import dev.uzukip.launcher.data.SecurityHelper
import dev.uzukip.launcher.model.AppInfo
import dev.uzukip.launcher.model.LauncherSettings
import dev.uzukip.launcher.ui.hidden.VaultKeyField
import dev.uzukip.launcher.ui.hidden.vaultKeyValidation

@Composable
fun HideAppAuthDialog(
    app: AppInfo,
    isVaultConfigured: Boolean,
    settings: LauncherSettings,
    activity: FragmentActivity,
    onDismiss: () -> Unit,
    onSetupKeyAndHide: (String) -> Unit,
    onVerifyKey: (String, (Boolean) -> Unit) -> Unit,
    onConfirmedHide: () -> Unit
) {
    val scheme = MaterialTheme.colorScheme
    val focusManager = LocalFocusManager.current
    val canUseBiometrics = remember(activity) { SecurityHelper.canUseBiometrics(activity) }
    val biometricsEnabled = settings.biometricEnabled && canUseBiometrics
    val requireBoth = settings.requireKeyAndBiometric && biometricsEnabled

    var key by remember(app.componentKey) { mutableStateOf("") }
    var confirmation by remember(app.componentKey) { mutableStateOf("") }
    var error by remember(app.componentKey) { mutableStateOf<String?>(null) }
    var keyVerified by remember(app.componentKey) { mutableStateOf(false) }
    var biometricVerified by remember(app.componentKey) { mutableStateOf(false) }
    var busy by remember(app.componentKey) { mutableStateOf(false) }
    var autoPrompted by remember(app.componentKey) { mutableStateOf(false) }
    val latestOnConfirmed by rememberUpdatedState(onConfirmedHide)

    fun finishIfAuthorized(nextKeyVerified: Boolean, nextBioVerified: Boolean) {
        val unlocked = if (requireBoth) {
            nextKeyVerified && nextBioVerified
        } else {
            nextKeyVerified || nextBioVerified
        }
        if (unlocked) {
            latestOnConfirmed()
        }
    }

    fun triggerBiometric() {
        error = null
        SecurityHelper.promptBiometric(
            activity = activity,
            title = "Hide ${app.label}",
            subtitle = "Verify with fingerprint or biometrics to hide this app",
            negativeButtonText = "Use Key",
            onSuccess = {
                biometricVerified = true
                finishIfAuthorized(keyVerified, true)
            },
            onError = { error = it }
        )
    }

    LaunchedEffect(app.componentKey, isVaultConfigured, biometricsEnabled) {
        if (isVaultConfigured && biometricsEnabled && !autoPrompted) {
            autoPrompted = true
            triggerBiometric()
        }
    }

    Dialog(onDismissRequest = onDismiss) {
        Surface(
            shape = RoundedCornerShape(28.dp),
            color = scheme.surfaceContainerHigh,
            contentColor = scheme.onSurface,
            tonalElevation = 6.dp,
            shadowElevation = 10.dp,
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = if (isVaultConfigured) "Hide ${app.label}" else "Create Vault Key",
                        style = MaterialTheme.typography.titleLarge,
                        modifier = Modifier.weight(1f)
                    )
                    TextButton(onClick = onDismiss) {
                        Text("Cancel")
                    }
                }

                if (!isVaultConfigured) {
                    Text(
                        text = "Set a key or PIN before hiding ${app.label}. You will use it to unlock Hidden Apps.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = scheme.onSurfaceVariant
                    )
                    VaultKeyField(
                        label = "Key or PIN",
                        value = key,
                        enabled = !busy,
                        isError = error != null
                    ) {
                        key = it
                        error = null
                    }
                    VaultKeyField(
                        label = "Confirm key",
                        value = confirmation,
                        enabled = !busy,
                        isError = error != null
                    ) {
                        confirmation = it
                        error = null
                    }
                    error?.let {
                        Text(it, color = scheme.error, style = MaterialTheme.typography.labelMedium)
                    }
                    Button(
                        modifier = Modifier.fillMaxWidth(),
                        enabled = !busy,
                        onClick = {
                            val validation = vaultKeyValidation(key, confirmation)
                            error = validation
                            if (validation == null) {
                                focusManager.clearFocus()
                                busy = true
                                val chosen = key
                                key = ""
                                confirmation = ""
                                onSetupKeyAndHide(chosen)
                            }
                        }
                    ) {
                        Text("Save Key & Hide")
                    }
                } else {
                    Text(
                        text = if (requireBoth) {
                            "Verify both your key and fingerprint to hide ${app.label}."
                        } else {
                            "Confirm with your PIN or fingerprint to hide ${app.label}."
                        },
                        style = MaterialTheme.typography.bodyMedium,
                        color = scheme.onSurfaceVariant
                    )
                    if (biometricsEnabled) {
                        OutlinedButton(
                            onClick = { triggerBiometric() },
                            enabled = !biometricVerified,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(if (biometricVerified) "Fingerprint Verified" else "Verify Fingerprint")
                        }
                    }
                    VaultKeyField(
                        label = "Key or PIN",
                        value = key,
                        enabled = !busy && !keyVerified,
                        isError = error != null
                    ) {
                        key = it
                        error = null
                    }
                    error?.let {
                        Text(it, color = scheme.error, style = MaterialTheme.typography.labelMedium)
                    }
                    Button(
                        modifier = Modifier.fillMaxWidth(),
                        enabled = key.isNotEmpty() && !busy && !keyVerified,
                        onClick = {
                            focusManager.clearFocus()
                            busy = true
                            onVerifyKey(key) { ok ->
                                busy = false
                                if (ok) {
                                    key = ""
                                    keyVerified = true
                                    finishIfAuthorized(true, biometricVerified)
                                } else {
                                    error = "That key is incorrect. Try again."
                                }
                            }
                        }
                    ) {
                        Text(if (requireBoth && !biometricVerified) "Verify Key" else "Confirm & Hide")
                    }
                }
            }
        }
    }
}
