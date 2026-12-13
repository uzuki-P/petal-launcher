package dev.uzukip.launcher.data

import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.pm.ApplicationInfo
import android.content.pm.LauncherApps
import android.content.pm.PackageManager
import android.content.pm.ShortcutInfo
import android.graphics.drawable.Drawable
import android.net.Uri
import android.os.Process
import android.provider.Settings
import dev.uzukip.launcher.diagnostics.CrashLogStore
import dev.uzukip.launcher.model.AppCategory
import dev.uzukip.launcher.model.AppInfo
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

data class AppShortcutItem(
    val id: String,
    val packageName: String,
    val label: String,
    val shortcutInfo: ShortcutInfo
)

class AppRepository(private val context: Context) {

    private val packageManager: PackageManager = context.packageManager
    private val launcherApps: LauncherApps? = context.getSystemService(LauncherApps::class.java)

    suspend fun loadInstalledApps(
        categoryOverrides: Map<String, String>
    ): List<AppInfo> = withContext(Dispatchers.IO) {
        val launcherIntent = Intent(Intent.ACTION_MAIN).apply {
            addCategory(Intent.CATEGORY_LAUNCHER)
        }
        val resolveInfos = runCatching {
            packageManager.queryIntentActivities(launcherIntent, 0)
        }.onFailure { err ->
            CrashLogStore.log("Apps", "queryIntentActivities failed", err)
        }.getOrDefault(emptyList())
        val selfPackage = context.packageName
        val installTimeByPkg = HashMap<String, Long>()

        resolveInfos
            .asSequence()
            .filter { it.activityInfo != null && it.activityInfo.packageName != selfPackage }
            .distinctBy { "${it.activityInfo.packageName}/${it.activityInfo.name}" }
            .mapNotNull { info ->
                runCatching {
                    val activityInfo = info.activityInfo
                    val pkg = activityInfo.packageName
                    val act = activityInfo.name
                    val label = info.loadLabel(packageManager)?.toString()?.trim().orEmpty()
                        .ifBlank { pkg.substringAfterLast('.') }
                    val appInfo = activityInfo.applicationInfo
                    val isSystem = appInfo != null && (appInfo.flags and ApplicationInfo.FLAG_SYSTEM) != 0
                    val firstInstallTime = if (isSystem) {
                        0L
                    } else {
                        installTimeByPkg.getOrPut(pkg) {
                            runCatching {
                                packageManager.getPackageInfo(pkg, 0).firstInstallTime
                            }.getOrDefault(0L)
                        }
                    }
                    val overrideId = categoryOverrides[pkg]
                    val category = AppCategorizer.categorize(
                        packageName = pkg,
                        label = label,
                        applicationInfo = appInfo,
                        overrideCategory = AppCategory.fromId(overrideId)
                    )
                    AppInfo(
                        packageName = pkg,
                        activityName = act,
                        label = label,
                        category = category,
                        isSystemApp = isSystem,
                        firstInstallTimeMs = firstInstallTime,
                        defaultLabel = label,
                        categoryId = overrideId ?: category.id
                    )
                }.onFailure { err ->
                    CrashLogStore.log("Apps", "Skipping malformed app entry", err)
                }.getOrNull()
            }
            .sortedBy { it.label.lowercase() }
            .toList()
            .also { loaded ->
                CrashLogStore.log("Apps", "Loaded ${loaded.size} launcher activities")
            }
    }

    fun loadAppDrawable(app: AppInfo): Drawable? {
        return runCatching {
            val component = ComponentName(app.packageName, app.activityName)
            packageManager.getActivityIcon(component)
        }.getOrElse {
            runCatching { packageManager.getApplicationIcon(app.packageName) }.getOrNull()
        }
    }

    fun launchApp(app: AppInfo): Boolean {
        return runCatching {
            val intent = Intent(Intent.ACTION_MAIN).apply {
                addCategory(Intent.CATEGORY_LAUNCHER)
                component = ComponentName(app.packageName, app.activityName)
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_RESET_TASK_IF_NEEDED
            }
            context.startActivity(intent)
            true
        }.getOrElse {
            runCatching {
                val fallback = packageManager.getLaunchIntentForPackage(app.packageName)
                    ?.apply { addFlags(Intent.FLAG_ACTIVITY_NEW_TASK) }
                if (fallback != null) {
                    context.startActivity(fallback)
                    true
                } else {
                    false
                }
            }.getOrDefault(false)
        }
    }

    fun openAppInfo(packageName: String) {
        runCatching {
            val intent = Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
                data = Uri.parse("package:$packageName")
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(intent)
        }
    }

    fun requestUninstall(packageName: String) {
        runCatching {
            val intent = Intent(Intent.ACTION_DELETE).apply {
                data = Uri.parse("package:$packageName")
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(intent)
        }
    }

    fun openDefaultLauncherSettings() {
        runCatching {
            val intent = Intent(Settings.ACTION_HOME_SETTINGS).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(intent)
        }
    }

    fun openWallpaperPicker() {
        runCatching {
            val intent = Intent(Intent.ACTION_SET_WALLPAPER).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(Intent.createChooser(intent, "Choose Wallpaper").apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            })
        }
    }

    fun openPlayStore(): Boolean {
        val vendingIntent = packageManager.getLaunchIntentForPackage("com.android.vending")?.apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        if (vendingIntent != null && runCatching { context.startActivity(vendingIntent) }.isSuccess) {
            return true
        }
        val marketIntent = Intent(Intent.ACTION_VIEW, Uri.parse("market://details?id=")).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        if (runCatching { context.startActivity(marketIntent) }.isSuccess) {
            return true
        }
        return runCatching {
            val webIntent = Intent(Intent.ACTION_VIEW, Uri.parse("https://play.google.com/store")).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(webIntent)
            true
        }.getOrDefault(false)
    }

    fun openPlayStoreListing(packageName: String): Boolean {
        val marketIntent = Intent(Intent.ACTION_VIEW, Uri.parse("market://details?id=$packageName")).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        if (runCatching { context.startActivity(marketIntent) }.isSuccess) {
            return true
        }
        return runCatching {
            val webIntent = Intent(
                Intent.ACTION_VIEW,
                Uri.parse("https://play.google.com/store/apps/details?id=$packageName")
            ).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(webIntent)
            true
        }.getOrDefault(false)
    }

    fun expandNotificationsPanel() {
        runCatching {
            val service = context.getSystemService("statusbar") ?: return
            val statusBarManager = Class.forName("android.app.StatusBarManager")
            val expand = statusBarManager.getMethod("expandNotificationsPanel")
            expand.invoke(service)
        }
    }

    suspend fun loadShortcutsForApp(app: AppInfo): List<AppShortcutItem> = withContext(Dispatchers.IO) {
        val service = launcherApps ?: return@withContext emptyList()
        if (!runCatching { service.hasShortcutHostPermission() }.getOrDefault(false)) {
            return@withContext emptyList()
        }
        val query = LauncherApps.ShortcutQuery().apply {
            setPackage(app.packageName)
            setQueryFlags(
                LauncherApps.ShortcutQuery.FLAG_MATCH_DYNAMIC or
                    LauncherApps.ShortcutQuery.FLAG_MATCH_MANIFEST or
                    LauncherApps.ShortcutQuery.FLAG_MATCH_PINNED
            )
        }
        val shortcuts = runCatching {
            service.getShortcuts(query, Process.myUserHandle()).orEmpty()
        }.getOrDefault(emptyList())

        shortcuts
            .asSequence()
            .filter { it.isEnabled }
            .distinctBy { it.id }
            .sortedWith(
                compareByDescending<ShortcutInfo> { it.isDeclaredInManifest || it.isDynamic }
                    .thenBy { it.rank }
            )
            .mapNotNull { info ->
                val label = (info.shortLabel ?: info.longLabel)?.toString()?.trim().orEmpty()
                if (label.isBlank()) null
                else AppShortcutItem(
                    id = info.id,
                    packageName = info.getPackage(),
                    label = label,
                    shortcutInfo = info
                )
            }
            .toList()
    }

    fun loadShortcutIcon(shortcut: ShortcutInfo, densityDpi: Int): Drawable? {
        val service = launcherApps ?: return null
        return runCatching {
            service.getShortcutIconDrawable(shortcut, densityDpi)
        }.getOrNull()
    }

    fun launchShortcut(shortcut: ShortcutInfo): Boolean {
        val service = launcherApps ?: return false
        return runCatching {
            service.startShortcut(shortcut, null, null)
            true
        }.getOrDefault(false)
    }

    fun launchShortcutById(packageName: String, shortcutId: String): Boolean {
        val service = launcherApps ?: return false
        return runCatching {
            service.startShortcut(packageName, shortcutId, null, null, Process.myUserHandle())
            true
        }.getOrDefault(false)
    }

    suspend fun findShortcut(packageName: String, shortcutId: String): AppShortcutItem? = withContext(Dispatchers.IO) {
        val service = launcherApps ?: return@withContext null
        if (!runCatching { service.hasShortcutHostPermission() }.getOrDefault(false)) {
            return@withContext null
        }
        val query = LauncherApps.ShortcutQuery().apply {
            setPackage(packageName)
            setShortcutIds(listOf(shortcutId))
            setQueryFlags(
                LauncherApps.ShortcutQuery.FLAG_MATCH_DYNAMIC or
                    LauncherApps.ShortcutQuery.FLAG_MATCH_MANIFEST or
                    LauncherApps.ShortcutQuery.FLAG_MATCH_PINNED
            )
        }
        val info = runCatching {
            service.getShortcuts(query, Process.myUserHandle())?.firstOrNull()
        }.getOrNull() ?: return@withContext null
        val label = (info.shortLabel ?: info.longLabel)?.toString()?.trim().orEmpty()
            .ifBlank { shortcutId }
        AppShortcutItem(
            id = info.id,
            packageName = info.getPackage(),
            label = label,
            shortcutInfo = info
        )
    }

    suspend fun loadAllShortcuts(apps: List<AppInfo>): List<Pair<AppInfo, AppShortcutItem>> = withContext(Dispatchers.IO) {
        val service = launcherApps ?: return@withContext emptyList()
        if (!runCatching { service.hasShortcutHostPermission() }.getOrDefault(false)) {
            return@withContext emptyList()
        }
        val byPackage = apps.associateBy { it.packageName }
        val query = LauncherApps.ShortcutQuery().apply {
            setQueryFlags(
                LauncherApps.ShortcutQuery.FLAG_MATCH_DYNAMIC or
                    LauncherApps.ShortcutQuery.FLAG_MATCH_MANIFEST or
                    LauncherApps.ShortcutQuery.FLAG_MATCH_PINNED
            )
        }
        val shortcuts = runCatching {
            service.getShortcuts(query, Process.myUserHandle()).orEmpty()
        }.getOrDefault(emptyList())

        shortcuts
            .asSequence()
            .filter { it.isEnabled }
            .distinctBy { "${it.getPackage()}/${it.id}" }
            .mapNotNull { info ->
                val app = byPackage[info.getPackage()] ?: return@mapNotNull null
                val label = (info.shortLabel ?: info.longLabel)?.toString()?.trim().orEmpty()
                if (label.isBlank()) null
                else app to AppShortcutItem(
                    id = info.id,
                    packageName = info.getPackage(),
                    label = label,
                    shortcutInfo = info
                )
            }
            .sortedWith(
                compareBy<Pair<AppInfo, AppShortcutItem>> { it.first.label.lowercase() }
                    .thenBy { it.second.label.lowercase() }
            )
            .toList()
    }
}
