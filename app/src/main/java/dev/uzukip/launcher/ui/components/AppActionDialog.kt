package dev.uzukip.launcher.ui.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.SizeTransform
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.DriveFileMove
import androidx.compose.material.icons.automirrored.outlined.Shortcut
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.outlined.AddToHomeScreen
import androidx.compose.material.icons.outlined.CreateNewFolder
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.FolderOff
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.OpenWith
import androidx.compose.material.icons.outlined.PushPin
import androidx.compose.material.icons.outlined.RemoveCircleOutline
import androidx.compose.material.icons.outlined.Visibility
import androidx.compose.material.icons.outlined.VisibilityOff
import androidx.compose.material.icons.rounded.Build
import androidx.compose.material.icons.rounded.Call
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.PlayCircle
import androidx.compose.material.icons.rounded.Public
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.SportsEsports
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.core.graphics.drawable.toBitmap
import dev.uzukip.launcher.data.AppRepository
import dev.uzukip.launcher.data.AppShortcutItem
import dev.uzukip.launcher.model.AppCategory
import dev.uzukip.launcher.model.AppInfo
import dev.uzukip.launcher.model.LauncherSettings
import dev.uzukip.launcher.platform.NotificationBadgeStore
import dev.uzukip.launcher.ui.icons.AdaptiveAppIcon
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

private const val MAX_COLLAPSED_SHORTCUTS = 3

@Composable
fun AppActionDialog(
    app: AppInfo,
    appRepository: AppRepository,
    settings: LauncherSettings,
    onDismiss: () -> Unit,
    onLaunchShortcut: (AppShortcutItem) -> Unit,
    onAddShortcutToHome: ((AppShortcutItem) -> Unit)? = null,
    onOpenAppInfo: () -> Unit,
    onRequestUninstall: () -> Unit,
    isHidden: Boolean = false,
    dockSlot: Pair<Int, Int>? = null,
    onMoveCategory: ((AppCategory) -> Unit)? = null,
    onAddToFolder: (() -> Unit)? = null,
    onRemoveFromFolder: (() -> Unit)? = null,
    onMoveIcon: (() -> Unit)? = null,
    onAddAppToHome: (() -> Unit)? = null,
    onRemoveFromHome: (() -> Unit)? = null,
    onPinToDock: ((Int) -> Unit)? = null,
    onReplaceDockSlot: (() -> Unit)? = null,
    onRemoveFromDock: (() -> Unit)? = null,
    onRequestHideApp: (() -> Unit)? = null,
    onUnhideApp: (() -> Unit)? = null
) {
    val scheme = MaterialTheme.colorScheme
    var pickingCategory by remember(app.componentKey) { mutableStateOf(false) }
    var shortcuts by remember(app.componentKey) { mutableStateOf<List<AppShortcutItem>>(emptyList()) }
    var showAllShortcuts by remember(app.componentKey) { mutableStateOf(false) }

    LaunchedEffect(app.componentKey) {
        shortcuts = appRepository.loadShortcutsForApp(app)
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
            AnimatedContent(
                targetState = pickingCategory,
                transitionSpec = {
                    (fadeIn(tween(110)) togetherWith fadeOut(tween(80)))
                        .using(SizeTransform(clip = false, sizeAnimationSpec = { _, _ -> tween(120) }))
                },
                label = "appMenuMode"
            ) { showCategories ->
                if (!showCategories) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .verticalScroll(rememberScrollState())
                            .padding(vertical = 10.dp)
                    ) {
                        // Header: App icon, title, subtitle, App Info & Uninstall buttons
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(start = 18.dp, top = 6.dp, end = 10.dp, bottom = 10.dp),
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            AdaptiveAppIcon(
                                app = app,
                                appRepository = appRepository,
                                appearance = settings.iconAppearance,
                                size = 44.dp,
                                modifier = Modifier.clearAndSetSemantics {}
                            )
                            Column(
                                modifier = Modifier.weight(1f),
                                verticalArrangement = Arrangement.spacedBy(2.dp)
                            ) {
                                Text(
                                    text = app.label,
                                    style = MaterialTheme.typography.titleMedium,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = if (isHidden) "Hidden app" else app.category.label,
                                    color = scheme.onSurfaceVariant,
                                    style = MaterialTheme.typography.bodySmall
                                )
                            }
                            IconButton(
                                onClick = {
                                    onDismiss()
                                    onOpenAppInfo()
                                }
                            ) {
                                Icon(
                                    Icons.Outlined.Info,
                                    contentDescription = "App info",
                                    tint = scheme.onSurfaceVariant
                                )
                            }
                            if (!app.isSystemApp) {
                                IconButton(
                                    onClick = {
                                        onDismiss()
                                        onRequestUninstall()
                                    }
                                ) {
                                    Icon(
                                        Icons.Outlined.Delete,
                                        contentDescription = "Uninstall",
                                        tint = scheme.error
                                    )
                                }
                            }
                        }

                        // Active notification previews
                        val appNotifications = if (settings.showNotificationBadges) {
                            NotificationBadgeStore.previewsByPackage.collectAsState().value[app.packageName].orEmpty()
                        } else {
                            emptyList()
                        }
                        if (appNotifications.isNotEmpty()) {
                            HorizontalDivider(
                                color = scheme.outlineVariant.copy(alpha = 0.4f),
                                modifier = Modifier.padding(horizontal = 16.dp)
                            )
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 16.dp, vertical = 8.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Text(
                                    text = "Notifications",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = scheme.primary
                                )
                                appNotifications.take(2).forEach { notif ->
                                    Surface(
                                        shape = RoundedCornerShape(14.dp),
                                        color = scheme.surfaceContainerHighest,
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Column(
                                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                            verticalArrangement = Arrangement.spacedBy(2.dp)
                                        ) {
                                            if (notif.title.isNotEmpty()) {
                                                Text(
                                                    text = notif.title,
                                                    style = MaterialTheme.typography.labelLarge,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                            }
                                            if (notif.text.isNotEmpty()) {
                                                Text(
                                                    text = notif.text,
                                                    style = MaterialTheme.typography.bodySmall,
                                                    color = scheme.onSurfaceVariant,
                                                    maxLines = 2,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }

                        // Dedicated App Shortcuts section (max 3 + Show more)
                        if (shortcuts.isNotEmpty()) {
                            HorizontalDivider(
                                color = scheme.outlineVariant.copy(alpha = 0.4f),
                                modifier = Modifier.padding(horizontal = 16.dp)
                            )
                            Spacer(Modifier.height(4.dp))
                            val visibleShortcuts = if (showAllShortcuts) {
                                shortcuts
                            } else {
                                shortcuts.take(MAX_COLLAPSED_SHORTCUTS)
                            }
                            visibleShortcuts.forEach { shortcut ->
                                ShortcutMenuRow(
                                    shortcut = shortcut,
                                    appRepository = appRepository,
                                    onAddToHome = if (!isHidden && onAddShortcutToHome != null) {
                                        {
                                            onDismiss()
                                            onAddShortcutToHome(shortcut)
                                        }
                                    } else {
                                        null
                                    },
                                    onClick = {
                                        onDismiss()
                                        onLaunchShortcut(shortcut)
                                    }
                                )
                            }
                            if (shortcuts.size > MAX_COLLAPSED_SHORTCUTS) {
                                val remaining = shortcuts.size - MAX_COLLAPSED_SHORTCUTS
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .heightIn(min = 42.dp)
                                        .clickable(role = Role.Button) {
                                            showAllShortcuts = !showAllShortcuts
                                        }
                                        .padding(horizontal = 18.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Icon(
                                        imageVector = if (showAllShortcuts) {
                                            Icons.Rounded.ExpandLess
                                        } else {
                                            Icons.Rounded.ExpandMore
                                        },
                                        contentDescription = null,
                                        modifier = Modifier.size(20.dp),
                                        tint = scheme.primary
                                    )
                                    Text(
                                        text = if (showAllShortcuts) {
                                            "Show less"
                                        } else {
                                            "Show more ($remaining)"
                                        },
                                        style = MaterialTheme.typography.labelLarge,
                                        color = scheme.primary
                                    )
                                }
                            }
                            Spacer(Modifier.height(4.dp))
                        }

                        HorizontalDivider(
                            color = scheme.outlineVariant.copy(alpha = 0.4f),
                            modifier = Modifier.padding(horizontal = 16.dp)
                        )

                        Spacer(Modifier.height(4.dp))

                        // Category row (omitted for hidden apps)
                        if (!isHidden && onMoveCategory != null) {
                            AppPopupMenuRow(
                                icon = Icons.AutoMirrored.Outlined.DriveFileMove,
                                label = "Category",
                                trailing = {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        Text(
                                            text = app.category.label,
                                            style = MaterialTheme.typography.labelMedium,
                                            color = scheme.onSurfaceVariant
                                        )
                                        Icon(
                                            Icons.Rounded.ChevronRight,
                                            contentDescription = null,
                                            modifier = Modifier.size(18.dp),
                                            tint = scheme.onSurfaceVariant
                                        )
                                    }
                                },
                                onClick = { pickingCategory = true }
                            )
                        }

                        if (!isHidden && onRemoveFromFolder != null) {
                            AppPopupMenuRow(
                                icon = Icons.Outlined.FolderOff,
                                label = "Remove from folder",
                                onClick = {
                                    onDismiss()
                                    onRemoveFromFolder()
                                }
                            )
                        } else if (!isHidden && onAddToFolder != null) {
                            AppPopupMenuRow(
                                icon = Icons.Outlined.CreateNewFolder,
                                label = "Add to folder",
                                onClick = {
                                    onDismiss()
                                    onAddToFolder()
                                }
                            )
                        }

                        if (!isHidden && onMoveIcon != null) {
                            AppPopupMenuRow(
                                icon = Icons.Outlined.OpenWith,
                                label = "Move icon",
                                onClick = {
                                    onDismiss()
                                    onMoveIcon()
                                }
                            )
                        }

                        if (!isHidden && onAddAppToHome != null) {
                            AppPopupMenuRow(
                                icon = Icons.Outlined.AddToHomeScreen,
                                label = "Add to home",
                                onClick = {
                                    onDismiss()
                                    onAddAppToHome()
                                }
                            )
                        }

                        if (!isHidden && onRemoveFromHome != null) {
                            AppPopupMenuRow(
                                icon = Icons.Outlined.RemoveCircleOutline,
                                label = "Remove from home",
                                onClick = {
                                    onDismiss()
                                    onRemoveFromHome()
                                }
                            )
                        }

                        // Dock row: Replace/Remove when opened from Dock, Pin Page 1/2 when opened from Drawer
                        if (dockSlot != null && (onReplaceDockSlot != null || onRemoveFromDock != null)) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = 52.dp)
                                    .padding(start = 18.dp, end = 10.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    Icons.Outlined.PushPin,
                                    contentDescription = null,
                                    modifier = Modifier.size(22.dp),
                                    tint = scheme.onSurfaceVariant
                                )
                                Spacer(Modifier.width(14.dp))
                                Text(
                                    text = "Dock slot",
                                    style = MaterialTheme.typography.bodyLarge,
                                    modifier = Modifier.weight(1f)
                                )
                                if (onReplaceDockSlot != null) {
                                    TextButton(
                                        onClick = {
                                            onDismiss()
                                            onReplaceDockSlot()
                                        },
                                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp)
                                    ) {
                                        Text("Replace")
                                    }
                                }
                                if (onRemoveFromDock != null) {
                                    TextButton(
                                        onClick = {
                                            onDismiss()
                                            onRemoveFromDock()
                                        },
                                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp)
                                    ) {
                                        Text("Remove", color = scheme.error)
                                    }
                                }
                            }
                        } else if (!isHidden && onPinToDock != null) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = 52.dp)
                                    .padding(start = 18.dp, end = 10.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    Icons.Outlined.PushPin,
                                    contentDescription = null,
                                    modifier = Modifier.size(22.dp),
                                    tint = scheme.onSurfaceVariant
                                )
                                Spacer(Modifier.width(14.dp))
                                Text(
                                    text = "Pin to dock",
                                    style = MaterialTheme.typography.bodyLarge,
                                    modifier = Modifier.weight(1f)
                                )
                                TextButton(
                                    onClick = {
                                        onDismiss()
                                        onPinToDock(0)
                                    },
                                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp)
                                ) {
                                    Text("Page 1")
                                }
                                TextButton(
                                    onClick = {
                                        onDismiss()
                                        onPinToDock(1)
                                    },
                                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp)
                                ) {
                                    Text("Page 2")
                                }
                            }
                        }

                        // Hide / Unhide row
                        if (isHidden && onUnhideApp != null) {
                            AppPopupMenuRow(
                                icon = Icons.Outlined.Visibility,
                                label = "Unhide app",
                                onClick = {
                                    onDismiss()
                                    onUnhideApp()
                                }
                            )
                        } else if (!isHidden && onRequestHideApp != null) {
                            AppPopupMenuRow(
                                icon = Icons.Outlined.VisibilityOff,
                                label = "Hide app",
                                onClick = {
                                    onDismiss()
                                    onRequestHideApp()
                                }
                            )
                        }
                    }
                } else {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .verticalScroll(rememberScrollState())
                            .padding(vertical = 10.dp)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(start = 6.dp, end = 16.dp, bottom = 4.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            IconButton(onClick = { pickingCategory = false }) {
                                Icon(
                                    Icons.AutoMirrored.Rounded.ArrowBack,
                                    contentDescription = "Back",
                                    tint = scheme.onSurface
                                )
                            }
                            Text(
                                text = "Move to category",
                                style = MaterialTheme.typography.titleMedium
                            )
                        }
                        HorizontalDivider(
                            color = scheme.outlineVariant.copy(alpha = 0.4f),
                            modifier = Modifier.padding(horizontal = 16.dp)
                        )
                        Spacer(Modifier.height(4.dp))
                        AppCategory.entries.forEach { category ->
                            val selected = category == app.category
                            AppPopupMenuRow(
                                icon = category.dialogIcon,
                                label = category.label,
                                highlighted = selected,
                                trailing = if (selected) {
                                    {
                                        Icon(
                                            Icons.Rounded.Check,
                                            contentDescription = "Selected",
                                            modifier = Modifier.size(18.dp),
                                            tint = scheme.primary
                                        )
                                    }
                                } else {
                                    null
                                },
                                onClick = {
                                    onDismiss()
                                    onMoveCategory?.invoke(category)
                                }
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ShortcutMenuRow(
    shortcut: AppShortcutItem,
    appRepository: AppRepository,
    onAddToHome: (() -> Unit)?,
    onClick: () -> Unit
) {
    val scheme = MaterialTheme.colorScheme
    val context = LocalContext.current
    val densityDpi = context.resources.displayMetrics.densityDpi
    val bitmap by produceState<ImageBitmap?>(initialValue = null, shortcut.packageName, shortcut.id) {
        value = withContext(Dispatchers.IO) {
            appRepository.loadShortcutIcon(shortcut.shortcutInfo, densityDpi)
                ?.let { drawable ->
                    runCatching { drawable.toBitmap(width = 72, height = 72).asImageBitmap() }.getOrNull()
                }
        }
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 48.dp)
            .clickable(role = Role.Button, onClick = onClick)
            .padding(start = 18.dp, end = if (onAddToHome != null) 6.dp else 18.dp, top = 4.dp, bottom = 4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (bitmap != null) {
            Box(
                modifier = Modifier
                    .size(28.dp)
                    .background(scheme.surfaceContainerHighest, CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Image(
                    bitmap = bitmap!!,
                    contentDescription = null,
                    modifier = Modifier
                        .size(22.dp)
                        .clip(CircleShape)
                )
            }
        } else {
            Box(
                modifier = Modifier
                    .size(28.dp)
                    .background(scheme.surfaceContainerHighest, CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Outlined.Shortcut,
                    contentDescription = null,
                    modifier = Modifier.size(16.dp),
                    tint = scheme.onSurfaceVariant
                )
            }
        }
        Spacer(Modifier.width(12.dp))
        Text(
            text = shortcut.label,
            style = MaterialTheme.typography.bodyMedium,
            color = scheme.onSurface,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f)
        )
        if (onAddToHome != null) {
            IconButton(
                onClick = onAddToHome,
                modifier = Modifier.size(38.dp)
            ) {
                Icon(
                    imageVector = Icons.Outlined.AddToHomeScreen,
                    contentDescription = "Add ${shortcut.label} to home",
                    modifier = Modifier.size(19.dp),
                    tint = scheme.onSurfaceVariant
                )
            }
        }
    }
}

@Composable
private fun AppPopupMenuRow(
    icon: ImageVector,
    label: String,
    highlighted: Boolean = false,
    trailing: (@Composable () -> Unit)? = null,
    onClick: () -> Unit
) {
    val scheme = MaterialTheme.colorScheme
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 52.dp)
            .clickable(role = Role.Button, onClick = onClick)
            .padding(horizontal = 18.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            modifier = Modifier.size(22.dp),
            tint = if (highlighted) scheme.primary else scheme.onSurfaceVariant
        )
        Spacer(Modifier.width(14.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.bodyLarge,
            color = if (highlighted) scheme.primary else scheme.onSurface,
            modifier = Modifier.weight(1f)
        )
        trailing?.invoke()
    }
}

private val AppCategory.dialogIcon: ImageVector
    get() = when (this) {
        AppCategory.COMMUNICATION -> Icons.Rounded.Call
        AppCategory.INTERNET -> Icons.Rounded.Public
        AppCategory.GAMES -> Icons.Rounded.SportsEsports
        AppCategory.MEDIA -> Icons.Rounded.PlayCircle
        AppCategory.UTILITIES -> Icons.Rounded.Build
        AppCategory.SETTINGS -> Icons.Rounded.Settings
    }
