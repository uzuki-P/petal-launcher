package dev.uzukip.launcher.ui.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.SizeTransform
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.FolderOff
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.OpenWith
import androidx.compose.material.icons.outlined.PushPin
import androidx.compose.material.icons.outlined.RemoveCircleOutline
import androidx.compose.material.icons.outlined.Shop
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
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.core.graphics.drawable.toBitmap
import dev.uzukip.launcher.data.AppRepository
import dev.uzukip.launcher.data.AppShortcutItem
import dev.uzukip.launcher.model.AppCategory
import dev.uzukip.launcher.model.AppInfo
import dev.uzukip.launcher.model.CustomIconOverride
import dev.uzukip.launcher.model.LauncherSettings
import dev.uzukip.launcher.platform.NotificationBadgeStore
import dev.uzukip.launcher.ui.icons.AdaptiveAppIcon
import dev.uzukip.launcher.ui.icons.LauncherIconGlyphs
import dev.uzukip.launcher.ui.theme.GlassColors
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.coroutines.launch
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.material.icons.outlined.Image
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledTonalButton
import androidx.compose.runtime.rememberCoroutineScope
import dev.uzukip.launcher.data.CustomIconImageStore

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
    onMoveCategoryId: ((String) -> Unit)? = null,
    onRenameApp: ((String?) -> Unit)? = null,
    onEditAppIcon: ((CustomIconOverride?) -> Unit)? = null,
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
    var editingApp by remember(app.componentKey) { mutableStateOf(false) }
    var shortcuts by remember(app.componentKey) { mutableStateOf<List<AppShortcutItem>>(emptyList()) }
    var showAllShortcuts by remember(app.componentKey) { mutableStateOf(false) }
    val allCategories = settings.allDrawerCategories
    val currentCategoryLabel = allCategories.firstOrNull { it.id == app.categoryId }?.label ?: app.category.label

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
                    val menuScrollState = rememberScrollState()
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .verticalScrollEdgeShadows(menuScrollState)
                            .verticalScroll(menuScrollState)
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
                                    text = if (isHidden) "Hidden app" else currentCategoryLabel,
                                    color = scheme.onSurfaceVariant,
                                    style = MaterialTheme.typography.bodySmall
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

                        // Dedicated App Shortcuts section: top 2 collapsed, 4-row scrollable when expanded
                        if (shortcuts.isNotEmpty()) {
                            var shortcutsExpanded by remember(app.packageName) { mutableStateOf(false) }
                            val hasOverflowShortcuts = shortcuts.size > 2
                            HorizontalDivider(
                                color = scheme.outlineVariant.copy(alpha = 0.4f),
                                modifier = Modifier.padding(horizontal = 16.dp)
                            )
                            Spacer(Modifier.height(4.dp))
                            if (!shortcutsExpanded) {
                                shortcuts.take(2).forEach { shortcut ->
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
                                if (hasOverflowShortcuts) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clickable(role = Role.Button) { shortcutsExpanded = true }
                                            .padding(horizontal = 18.dp, vertical = 8.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        Text(
                                            text = "See more (${shortcuts.size - 2})",
                                            style = MaterialTheme.typography.labelLarge,
                                            color = scheme.primary
                                        )
                                        Icon(
                                            imageVector = Icons.Rounded.ExpandMore,
                                            contentDescription = null,
                                            tint = scheme.primary,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                }
                            } else {
                                val shortcutScrollState = rememberScrollState()
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .heightIn(max = 236.dp)
                                        .verticalScrollEdgeShadows(shortcutScrollState)
                                        .verticalScroll(shortcutScrollState)
                                ) {
                                    shortcuts.forEach { shortcut ->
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
                                }
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable(role = Role.Button) { shortcutsExpanded = false }
                                        .padding(horizontal = 18.dp, vertical = 8.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Text(
                                        text = "See less",
                                        style = MaterialTheme.typography.labelLarge,
                                        color = scheme.primary
                                    )
                                    Icon(
                                        imageVector = Icons.Rounded.ExpandLess,
                                        contentDescription = null,
                                        tint = scheme.primary,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }
                            Spacer(Modifier.height(4.dp))
                        }

                        HorizontalDivider(
                            color = scheme.outlineVariant.copy(alpha = 0.4f),
                            modifier = Modifier.padding(horizontal = 16.dp)
                        )

                        // Quick actions pill row: Edit, Hide / Unhide, Play Store, App info
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp, vertical = 10.dp),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            if (onRenameApp != null || onEditAppIcon != null) {
                                AppQuickActionChip(
                                    icon = Icons.Outlined.Edit,
                                    label = "Edit",
                                    onClick = { editingApp = true },
                                    modifier = Modifier.weight(1f)
                                )
                            }
                            if (isHidden && onUnhideApp != null) {
                                AppQuickActionChip(
                                    icon = Icons.Outlined.Visibility,
                                    label = "Unhide",
                                    onClick = {
                                        onDismiss()
                                        onUnhideApp()
                                    },
                                    modifier = Modifier.weight(1f)
                                )
                            } else if (!isHidden && onRequestHideApp != null) {
                                AppQuickActionChip(
                                    icon = Icons.Outlined.VisibilityOff,
                                    label = "Hide",
                                    onClick = {
                                        onDismiss()
                                        onRequestHideApp()
                                    },
                                    modifier = Modifier.weight(1f)
                                )
                            }
                            AppQuickActionChip(
                                icon = Icons.Outlined.Shop,
                                label = "Store",
                                onClick = {
                                    onDismiss()
                                    appRepository.openPlayStoreListing(app.packageName)
                                },
                                modifier = Modifier.weight(1f)
                            )
                            AppQuickActionChip(
                                icon = Icons.Outlined.Info,
                                label = "App info",
                                onClick = {
                                    onDismiss()
                                    onOpenAppInfo()
                                },
                                modifier = Modifier.weight(1f)
                            )
                        }

                        // Unified Organize & Placement list (Category, Folder, Move, Home, Dock)
                        val hasActionsList = !isHidden && (
                            onMoveCategory != null ||
                                onMoveCategoryId != null ||
                                onRemoveFromFolder != null ||
                                onAddToFolder != null ||
                                onMoveIcon != null ||
                                onAddAppToHome != null ||
                                onRemoveFromHome != null ||
                                (dockSlot != null && (onReplaceDockSlot != null || onRemoveFromDock != null))
                            )
                        if (hasActionsList) {
                            HorizontalDivider(
                                color = scheme.outlineVariant.copy(alpha = 0.3f),
                                modifier = Modifier.padding(horizontal = 16.dp)
                            )
                            Spacer(Modifier.height(4.dp))
                            if (onMoveCategory != null || onMoveCategoryId != null) {
                                AppPopupMenuRow(
                                    icon = Icons.AutoMirrored.Outlined.DriveFileMove,
                                    label = "Category",
                                    trailing = {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                                        ) {
                                            Text(
                                                text = currentCategoryLabel,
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
                            if (onRemoveFromFolder != null) {
                                AppPopupMenuRow(
                                    icon = Icons.Outlined.FolderOff,
                                    label = "Remove from folder",
                                    onClick = {
                                        onDismiss()
                                        onRemoveFromFolder()
                                    }
                                )
                            } else if (onAddToFolder != null) {
                                AppPopupMenuRow(
                                    icon = Icons.Outlined.CreateNewFolder,
                                    label = "Add to folder",
                                    onClick = {
                                        onDismiss()
                                        onAddToFolder()
                                    }
                                )
                            }
                            if (onMoveIcon != null) {
                                AppPopupMenuRow(
                                    icon = Icons.Outlined.OpenWith,
                                    label = "Move icon",
                                    onClick = {
                                        onDismiss()
                                        onMoveIcon()
                                    }
                                )
                            }
                            if (onAddAppToHome != null) {
                                AppPopupMenuRow(
                                    icon = Icons.Outlined.AddToHomeScreen,
                                    label = "Add to home",
                                    onClick = {
                                        onDismiss()
                                        onAddAppToHome()
                                    }
                                )
                            }
                            if (onRemoveFromHome != null) {
                                AppPopupMenuRow(
                                    icon = Icons.Outlined.RemoveCircleOutline,
                                    label = "Remove from home",
                                    onClick = {
                                        onDismiss()
                                        onRemoveFromHome()
                                    }
                                )
                            }
                            if (dockSlot != null && (onReplaceDockSlot != null || onRemoveFromDock != null)) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .heightIn(min = 48.dp)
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
                            }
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
                        allCategories.forEach { category ->
                            val selected = category.id == app.categoryId
                            AppPopupMenuRow(
                                icon = LauncherIconGlyphs.resolve(category.iconKey),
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
                                    if (onMoveCategoryId != null) {
                                        onMoveCategoryId(category.id)
                                    } else {
                                        AppCategory.fromId(category.id)?.let { onMoveCategory?.invoke(it) }
                                    }
                                }
                            )
                        }
                    }
                }
            }
        }
    }

    if (editingApp && (onRenameApp != null || onEditAppIcon != null)) {
        AppEditDialog(
            app = app,
            appRepository = appRepository,
            settings = settings,
            canRename = onRenameApp != null,
            canEditIcon = onEditAppIcon != null,
            onDismiss = { editingApp = false },
            onSave = { newLabel, newIcon ->
                editingApp = false
                onDismiss()
                if (onRenameApp != null && newLabel != app.label.takeIf { it != app.defaultLabel }) {
                    onRenameApp(newLabel)
                }
                if (onEditAppIcon != null && newIcon != app.customIcon) {
                    onEditAppIcon(newIcon)
                }
            }
        )
    }
}

/**
 * Combined rename + icon editor. [onSave] receives the label override (null = default label)
 * and the icon override (null = original app icon).
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun AppEditDialog(
    app: AppInfo,
    appRepository: AppRepository,
    settings: LauncherSettings,
    canRename: Boolean,
    canEditIcon: Boolean,
    onDismiss: () -> Unit,
    onSave: (String?, CustomIconOverride?) -> Unit
) {
    val scheme = MaterialTheme.colorScheme
    val currentOverride = app.customIcon
    var name by remember(app.componentKey) { mutableStateOf(app.label) }
    var iconMode by remember(app.componentKey) {
        mutableStateOf(
            when {
                currentOverride == null -> IconEditMode.ORIGINAL
                currentOverride.imageFile != null -> IconEditMode.IMAGE
                else -> IconEditMode.GLYPH
            }
        )
    }
    var imageFile by remember(app.componentKey) { mutableStateOf(currentOverride?.imageFile) }
    var importingImage by remember { mutableStateOf(false) }
    var imageFailed by remember { mutableStateOf(false) }
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val pickImage = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        importingImage = true
        imageFailed = false
        scope.launch {
            val stored = withContext(Dispatchers.IO) { CustomIconImageStore.import(context, uri) }
            importingImage = false
            if (stored != null) imageFile = stored else imageFailed = true
        }
    }
    val launchPicker = {
        pickImage.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
    }
    var selectedGlyph by remember(app.componentKey) { mutableStateOf(currentOverride?.glyphKey ?: "star") }
    var selectedColor by remember(app.componentKey) { mutableStateOf(currentOverride?.backgroundColor ?: 0xFF3B82F6L) }
    val colorOptions = remember {
        listOf(
            0xFF3B82F6L, 0xFF5B6CE1L, 0xFF8B5CF6L, 0xFF2E7D6FL,
            0xFFD96B43L, 0xFFB4536CL, 0xFFEAB308L, 0xFF1C2338L,
            0xFFF2F4F8L
        )
    }
    val originalApp = remember(app) { app.copy(customIcon = null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Edit app") },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 460.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    if (iconMode == IconEditMode.IMAGE) {
                        val previewApp = remember(app, imageFile) {
                            app.copy(
                                customIcon = imageFile?.let {
                                    CustomIconOverride(selectedGlyph, selectedColor, imageFile = it)
                                }
                            )
                        }
                        AdaptiveAppIcon(
                            app = previewApp,
                            appRepository = appRepository,
                            appearance = settings.iconAppearance,
                            size = 52.dp,
                            modifier = Modifier.clearAndSetSemantics {}
                        )
                    } else if (iconMode == IconEditMode.GLYPH) {
                        val bg = Color(selectedColor.toInt())
                        val fg = if (bg.luminance() > 0.55f) Color(0xFF121622) else Color.White
                        Box(
                            modifier = Modifier
                                .size(52.dp)
                                .clip(RoundedCornerShape(16.dp))
                                .background(bg),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = LauncherIconGlyphs.resolve(selectedGlyph),
                                contentDescription = null,
                                tint = fg,
                                modifier = Modifier.size(28.dp)
                            )
                        }
                    } else {
                        AdaptiveAppIcon(
                            app = originalApp,
                            appRepository = appRepository,
                            appearance = settings.iconAppearance,
                            size = 52.dp,
                            modifier = Modifier.clearAndSetSemantics {}
                        )
                    }
                    if (canRename) {
                        OutlinedTextField(
                            value = name,
                            onValueChange = { name = it },
                            singleLine = true,
                            label = { Text("Name") },
                            modifier = Modifier.weight(1f)
                        )
                    } else {
                        Text(
                            text = app.label,
                            style = MaterialTheme.typography.titleSmall,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
                if (canRename && name.trim() != app.defaultLabel) {
                    TextButton(
                        onClick = { name = app.defaultLabel },
                        contentPadding = PaddingValues(horizontal = 4.dp)
                    ) {
                        Text("Restore default name (${app.defaultLabel})")
                    }
                }

                if (canEditIcon) {
                    Text("Icon", style = MaterialTheme.typography.labelMedium, color = scheme.onSurfaceVariant)
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(14.dp))
                            .background(scheme.surfaceContainerHighest)
                            .padding(4.dp),
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        IconModeSegment(
                            label = "Original",
                            selected = iconMode == IconEditMode.ORIGINAL,
                            onClick = { iconMode = IconEditMode.ORIGINAL },
                            modifier = Modifier.weight(1f)
                        )
                        IconModeSegment(
                            label = "Glyph",
                            selected = iconMode == IconEditMode.GLYPH,
                            onClick = { iconMode = IconEditMode.GLYPH },
                            modifier = Modifier.weight(1f)
                        )
                        IconModeSegment(
                            label = "Image",
                            selected = iconMode == IconEditMode.IMAGE,
                            onClick = {
                                iconMode = IconEditMode.IMAGE
                                if (imageFile == null && !importingImage) launchPicker()
                            },
                            modifier = Modifier.weight(1f)
                        )
                    }

                    if (iconMode == IconEditMode.IMAGE) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            FilledTonalButton(onClick = launchPicker, enabled = !importingImage) {
                                Icon(Icons.Outlined.Image, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(8.dp))
                                Text(if (imageFile == null) "Choose image" else "Change image")
                            }
                            if (importingImage) {
                                CircularProgressIndicator(modifier = Modifier.size(20.dp), strokeWidth = 2.dp)
                            }
                        }
                        Text(
                            text = when {
                                imageFailed -> "That image could not be read. Try another one."
                                imageFile == null -> "Pick a picture from your gallery. It is cropped to a square and shaped like your other icons."
                                else -> "Cropped to a square and shaped like your other icons."
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = if (imageFailed) scheme.error else scheme.onSurfaceVariant
                        )
                    }

                    if (iconMode == IconEditMode.GLYPH) {
                        Text("Color", style = MaterialTheme.typography.labelMedium, color = scheme.onSurfaceVariant)
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            colorOptions.forEach { argb ->
                                val isSelected = selectedColor == argb
                                Box(
                                    modifier = Modifier
                                        .size(30.dp)
                                        .clip(CircleShape)
                                        .background(Color(argb.toInt()))
                                        .then(
                                            if (isSelected) Modifier.border(2.5.dp, scheme.primary, CircleShape)
                                            else Modifier.border(1.dp, scheme.outlineVariant, CircleShape)
                                        )
                                        .clickable(role = Role.Button) { selectedColor = argb }
                                )
                            }
                        }

                        Text("Glyph", style = MaterialTheme.typography.labelMedium, color = scheme.onSurfaceVariant)
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            LauncherIconGlyphs.all.forEach { glyph ->
                                val isSelected = selectedGlyph == glyph.key
                                Box(
                                    modifier = Modifier
                                        .size(40.dp)
                                        .clip(RoundedCornerShape(12.dp))
                                        .background(
                                            if (isSelected) scheme.primaryContainer else scheme.surfaceContainerHighest
                                        )
                                        .clickable(role = Role.Button) { selectedGlyph = glyph.key },
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = glyph.icon,
                                        contentDescription = glyph.label,
                                        tint = if (isSelected) scheme.onPrimaryContainer else scheme.onSurface,
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val trimmed = name.trim()
                    val labelOverride = if (trimmed.isEmpty() || trimmed == app.defaultLabel) null else trimmed
                    val iconOverride = when (iconMode) {
                        IconEditMode.ORIGINAL -> null
                        IconEditMode.GLYPH -> CustomIconOverride(glyphKey = selectedGlyph, backgroundColor = selectedColor)
                        // No picture chosen yet: keep whatever icon the app had.
                        IconEditMode.IMAGE -> imageFile?.let {
                            CustomIconOverride(glyphKey = selectedGlyph, backgroundColor = selectedColor, imageFile = it)
                        } ?: currentOverride
                    }
                    onSave(labelOverride, iconOverride)
                },
                enabled = !importingImage
            ) { Text("Save") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}

private enum class IconEditMode { ORIGINAL, GLYPH, IMAGE }

@Composable
private fun IconModeSegment(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val scheme = MaterialTheme.colorScheme
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(10.dp),
        color = if (selected) scheme.secondaryContainer else Color.Transparent,
        contentColor = if (selected) scheme.onSecondaryContainer else scheme.onSurfaceVariant,
        modifier = modifier
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelLarge,
            modifier = Modifier.fillMaxWidth().padding(vertical = 9.dp),
            textAlign = TextAlign.Center
        )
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

@Composable
private fun AppQuickActionChip(
    icon: ImageVector,
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val scheme = MaterialTheme.colorScheme
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(16.dp),
        color = scheme.surfaceContainerHighest,
        modifier = modifier
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 6.dp, vertical = 10.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                modifier = Modifier.size(20.dp),
                tint = scheme.primary
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                color = scheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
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
