package dev.uzukip.launcher.data

import android.content.Context
import android.database.sqlite.SQLiteDatabase
import dev.uzukip.launcher.BuildConfig
import dev.uzukip.launcher.diagnostics.CrashLogStore
import dev.uzukip.launcher.model.AppCategory
import dev.uzukip.launcher.model.DockPage
import dev.uzukip.launcher.model.DrawerFolder
import dev.uzukip.launcher.model.HomeShortcutItem
import dev.uzukip.launcher.model.IconShape
import dev.uzukip.launcher.model.LauncherSettings
import dev.uzukip.launcher.model.ThemeMode
import java.io.ByteArrayInputStream
import java.io.File
import java.io.InputStream
import java.io.OutputStream
import java.util.UUID
import java.util.zip.ZipEntry
import java.util.zip.ZipInputStream
import java.util.zip.ZipOutputStream
import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.jsonPrimitive
import org.xmlpull.v1.XmlPullParser
import org.xmlpull.v1.XmlPullParserFactory

@Serializable
data class PetalBackupPayload(
    val formatVersion: Int = 1,
    val appVersion: String = BuildConfig.VERSION_NAME,
    val createdAtMs: Long = System.currentTimeMillis(),
    val settings: LauncherSettings = LauncherSettings(),
    val dockPages: List<DockPage> = listOf(DockPage(), DockPage()),
    val homeShortcuts: List<HomeShortcutItem> = emptyList(),
    val drawerFolders: List<DrawerFolder> = emptyList(),
    val customCategoryOrder: Map<String, List<String>> = emptyMap(),
    val categoryOverrides: Map<String, String> = emptyMap(),
    val hiddenPackages: List<String> = emptyList()
)

data class BackupRestoreResult(
    val source: String,
    val payload: PetalBackupPayload,
    val summary: String
)

object LauncherBackupManager {

    private const val PETAL_BACKUP_ENTRY = "petal_backup.json"
    private const val SL_PREFS_ENTRY = "shared_prefs/ginlemon.flowerfree_preferences.xml"
    private const val SL_CATEGORIES_ENTRY = "sl_categories.json"

    private val json = Json {
        ignoreUnknownKeys = true
        encodeDefaults = true
        prettyPrint = true
    }

    private val packageNameRegex = Regex("^[a-zA-Z][a-zA-Z0-9_]*(\\.[a-zA-Z0-9_]+)+$")

    fun exportBackup(
        state: PersistedLauncherState,
        outputStream: OutputStream
    ) {
        val payload = PetalBackupPayload(
            settings = state.settings,
            dockPages = state.dockPages,
            homeShortcuts = state.homeShortcuts,
            drawerFolders = state.drawerFolders,
            customCategoryOrder = state.customCategoryOrder,
            categoryOverrides = state.categoryOverrides.mapValues { it.value.id },
            hiddenPackages = state.hiddenPackages.sorted()
        )
        val petalJson = json.encodeToString(payload)
        val slPrefsXml = buildSmartLauncherPrefsXml(state.settings)
        val slCategoriesJson = buildSmartLauncherCategoriesJson(state)

        ZipOutputStream(outputStream).use { zos ->
            zos.putNextEntry(ZipEntry(PETAL_BACKUP_ENTRY))
            zos.write(petalJson.toByteArray(Charsets.UTF_8))
            zos.closeEntry()

            zos.putNextEntry(ZipEntry(SL_PREFS_ENTRY))
            zos.write(slPrefsXml.toByteArray(Charsets.UTF_8))
            zos.closeEntry()

            zos.putNextEntry(ZipEntry(SL_CATEGORIES_ENTRY))
            zos.write(slCategoriesJson.toByteArray(Charsets.UTF_8))
            zos.closeEntry()
        }
        CrashLogStore.log(
            "Backup",
            "Exported .slbk backup (${state.categoryOverrides.size} categories, ${state.drawerFolders.size} folders)"
        )
    }

    fun importBackup(
        context: Context,
        currentState: PersistedLauncherState,
        installedPackages: Set<String>,
        inputStream: InputStream
    ): BackupRestoreResult {
        val rawBytes = inputStream.readBytes()
        if (rawBytes.isEmpty()) {
            throw IllegalArgumentException("Backup file is empty")
        }

        // 1. Plain JSON Petal backup fallback
        val trimmedStart = rawBytes.take(32).toByteArray().toString(Charsets.UTF_8).trimStart()
        if (trimmedStart.startsWith("{")) {
            val payload = json.decodeFromString<PetalBackupPayload>(rawBytes.toString(Charsets.UTF_8))
            CrashLogStore.log("Backup", "Imported plain JSON Petal backup v${payload.appVersion}")
            return BackupRestoreResult(
                source = "Petal Launcher JSON",
                payload = payload,
                summary = "Restored Petal Launcher backup (${payload.categoryOverrides.size} categories, ${payload.drawerFolders.size} folders)"
            )
        }

        // 2. ZIP (.slbk) archive
        val entries = linkedMapOf<String, ByteArray>()
        ZipInputStream(ByteArrayInputStream(rawBytes)).use { zis ->
            var entry = zis.nextEntry
            while (entry != null) {
                if (!entry.isDirectory) {
                    entries[entry.name] = zis.readBytes()
                }
                zis.closeEntry()
                entry = zis.nextEntry
            }
        }
        if (entries.isEmpty()) {
            throw IllegalArgumentException("Unrecognized backup file (not a valid .slbk ZIP or JSON)")
        }

        CrashLogStore.log("Backup", "Inspecting .slbk archive with ${entries.size} entries: ${entries.keys.take(20).joinToString(", ")}")

        // 2a. Native Petal Launcher .slbk
        entries[PETAL_BACKUP_ENTRY]?.let { petalBytes ->
            val payload = json.decodeFromString<PetalBackupPayload>(petalBytes.toString(Charsets.UTF_8))
            CrashLogStore.log("Backup", "Restored native Petal .slbk v${payload.appVersion}")
            return BackupRestoreResult(
                source = "Petal Launcher (.slbk)",
                payload = payload,
                summary = "Restored Petal Launcher backup (${payload.categoryOverrides.size} categories, ${payload.drawerFolders.size} folders)"
            )
        }

        // 2b. Smart Launcher .slbk (best-effort XML + JSON + SQLite inspection)
        return parseSmartLauncherArchive(context, currentState, installedPackages, entries)
    }

    private fun parseSmartLauncherArchive(
        context: Context,
        currentState: PersistedLauncherState,
        installedPackages: Set<String>,
        entries: Map<String, ByteArray>
    ): BackupRestoreResult {
        var settings = currentState.settings
        val categoryOverrides = currentState.categoryOverrides.mapValues { it.value.id }.toMutableMap()
        val importedFolders = mutableListOf<DrawerFolder>()
        val dockPackages = mutableListOf<String>()
        var importedPrefsCount = 0
        var importedCatCount = 0

        for ((name, bytes) in entries) {
            val lower = name.lowercase()
            when {
                lower.endsWith(".xml") -> {
                    val prefs = runCatching { parseAndroidPrefsXml(bytes) }.getOrDefault(emptyMap())
                    if (prefs.isNotEmpty()) {
                        val (updated, count) = applySmartLauncherPrefs(settings, prefs)
                        settings = updated
                        importedPrefsCount += count
                        importedCatCount += extractCategoriesFromKeyValues(prefs, installedPackages, categoryOverrides)
                    }
                }
                lower.endsWith(".json") || lower.endsWith(".txt") -> {
                    runCatching {
                        val text = bytes.toString(Charsets.UTF_8).trim()
                        if (text.startsWith("{") || text.startsWith("[")) {
                            val elem = json.parseToJsonElement(text)
                            importedCatCount += extractFromJson(
                                element = elem,
                                installedPackages = installedPackages,
                                categoryOverrides = categoryOverrides,
                                folders = importedFolders,
                                dockPackages = dockPackages
                            )
                        }
                    }
                }
                lower.endsWith(".db") || lower.endsWith(".sqlite") || lower.endsWith(".sqlite3") || isSqliteHeader(bytes) -> {
                    val dbCount = runCatching {
                        extractFromSqlite(
                            context = context,
                            bytes = bytes,
                            installedPackages = installedPackages,
                            categoryOverrides = categoryOverrides,
                            folders = importedFolders,
                            dockPackages = dockPackages
                        )
                    }.onFailure { err ->
                        CrashLogStore.log("Backup", "SQLite parse failed for $name", err)
                    }.getOrDefault(0)
                    importedCatCount += dbCount
                }
            }
        }

        val mergedFolders = (currentState.drawerFolders + importedFolders)
            .distinctBy { "${it.categoryId}:${it.name.lowercase()}" }

        val updatedDockPages = if (dockPackages.isNotEmpty()) {
            val unique = dockPackages.distinct().filter { installedPackages.isEmpty() || it in installedPackages }
            val page1 = List(DockPage.DOCK_COLUMNS) { idx -> unique.getOrNull(idx) }
            val page2 = List(DockPage.DOCK_COLUMNS) { idx -> unique.getOrNull(idx + DockPage.DOCK_COLUMNS) }
            listOf(DockPage(page1), DockPage(page2))
        } else {
            currentState.dockPages
        }

        val payload = PetalBackupPayload(
            settings = settings,
            dockPages = updatedDockPages,
            homeShortcuts = currentState.homeShortcuts,
            drawerFolders = mergedFolders,
            customCategoryOrder = currentState.customCategoryOrder,
            categoryOverrides = categoryOverrides,
            hiddenPackages = currentState.hiddenPackages.toList()
        )

        val parts = buildList {
            if (importedCatCount > 0) add("$importedCatCount category assignments")
            if (importedFolders.isNotEmpty()) add("${importedFolders.size} folders")
            if (dockPackages.isNotEmpty()) add("${dockPackages.distinct().size} dock apps")
            if (importedPrefsCount > 0) add("$importedPrefsCount settings")
        }
        val summary = if (parts.isEmpty()) {
            "Read Smart Launcher archive (${entries.size} files), but no matching layout entries were found. Check Logs & Crash Reports for archive details."
        } else {
            "Imported from Smart Launcher: ${parts.joinToString(", ")}"
        }
        CrashLogStore.log("Backup", summary)

        return BackupRestoreResult(
            source = "Smart Launcher (.slbk)",
            payload = payload,
            summary = summary
        )
    }

    private fun isSqliteHeader(bytes: ByteArray): Boolean {
        if (bytes.size < 16) return false
        val header = bytes.copyOfRange(0, 15).toString(Charsets.US_ASCII)
        return header == "SQLite format 3"
    }

    private fun parseAndroidPrefsXml(bytes: ByteArray): Map<String, String> {
        val result = linkedMapOf<String, String>()
        val parser = XmlPullParserFactory.newInstance().newPullParser()
        parser.setInput(ByteArrayInputStream(bytes), "UTF-8")
        var event = parser.eventType
        while (event != XmlPullParser.END_DOCUMENT) {
            if (event == XmlPullParser.START_TAG) {
                val tag = parser.name
                val key = parser.getAttributeValue(null, "name")
                if (!key.isNullOrBlank()) {
                    val valueAttr = parser.getAttributeValue(null, "value")
                    if (valueAttr != null) {
                        result[key] = valueAttr
                    } else if (tag == "string") {
                        result[key] = parser.nextText().orEmpty()
                    }
                }
            }
            event = parser.next()
        }
        return result
    }

    private fun applySmartLauncherPrefs(
        current: LauncherSettings,
        prefs: Map<String, String>
    ): Pair<LauncherSettings, Int> {
        var settings = current
        var count = 0
        for ((k, v) in prefs) {
            val key = k.lowercase()
            when {
                key.contains("drawer") && key.contains("col") -> {
                    v.toIntOrNull()?.takeIf { it in 4..6 }?.let {
                        settings = settings.copy(drawerColumns = it)
                        count++
                    }
                }
                key.contains("drawer") && key.contains("label") -> {
                    v.toBooleanStrictOrNull()?.let {
                        settings = settings.copy(showDrawerLabels = it)
                        count++
                    }
                }
                key.contains("dock") && key.contains("label") -> {
                    v.toBooleanStrictOrNull()?.let {
                        settings = settings.copy(showDockLabels = it)
                        count++
                    }
                }
                key.contains("icon") && key.contains("shape") -> {
                    mapIconShape(v)?.let { shape ->
                        settings = settings.copy(iconAppearance = settings.iconAppearance.copy(shape = shape))
                        count++
                    }
                }
                key.contains("dark") && key.contains("theme") -> {
                    v.toBooleanStrictOrNull()?.let { dark ->
                        settings = settings.copy(themeMode = if (dark) ThemeMode.DARK else ThemeMode.LIGHT)
                        count++
                    }
                }
            }
        }
        return settings to count
    }

    private fun extractCategoriesFromKeyValues(
        prefs: Map<String, String>,
        installedPackages: Set<String>,
        out: MutableMap<String, String>
    ): Int {
        var count = 0
        for ((k, v) in prefs) {
            val pkg = extractPackageName(k)
            val cat = mapCategory(v)
            if (pkg != null && cat != null && (installedPackages.isEmpty() || pkg in installedPackages)) {
                out[pkg] = cat.id
                count++
            }
        }
        return count
    }

    private fun extractFromJson(
        element: JsonElement,
        installedPackages: Set<String>,
        categoryOverrides: MutableMap<String, String>,
        folders: MutableList<DrawerFolder>,
        dockPackages: MutableList<String>,
        currentCategoryHint: AppCategory? = null
    ): Int {
        var count = 0
        when (element) {
            is JsonObject -> {
                val objCat = element["category"]?.jsonPrimitive?.contentOrNull?.let(::mapCategory)
                    ?: element["categoryId"]?.jsonPrimitive?.contentOrNull?.let(::mapCategory)
                    ?: element["cat"]?.jsonPrimitive?.contentOrNull?.let(::mapCategory)
                    ?: currentCategoryHint

                val pkg = element["packageName"]?.jsonPrimitive?.contentOrNull?.let(::extractPackageName)
                    ?: element["package"]?.jsonPrimitive?.contentOrNull?.let(::extractPackageName)
                    ?: element["component"]?.jsonPrimitive?.contentOrNull?.let(::extractPackageName)

                if (pkg != null && objCat != null && (installedPackages.isEmpty() || pkg in installedPackages)) {
                    categoryOverrides[pkg] = objCat.id
                    count++
                }

                // Folder-like object: has name/title + apps/items/packages array
                val folderName = element["name"]?.jsonPrimitive?.contentOrNull
                    ?: element["title"]?.jsonPrimitive?.contentOrNull
                val folderAppsArr = (element["packageNames"] ?: element["packages"] ?: element["apps"]) as? JsonArray
                if (!folderName.isNullOrBlank() && folderAppsArr != null) {
                    val pkgs = folderAppsArr.mapNotNull { item ->
                        val raw = (item as? JsonPrimitive)?.contentOrNull
                            ?: (item as? JsonObject)?.get("packageName")?.jsonPrimitive?.contentOrNull
                            ?: (item as? JsonObject)?.get("package")?.jsonPrimitive?.contentOrNull
                        raw?.let(::extractPackageName)
                    }.filter { installedPackages.isEmpty() || it in installedPackages }
                    if (pkgs.isNotEmpty()) {
                        val cat = objCat ?: AppCategory.UTILITIES
                        folders.add(
                            DrawerFolder(
                                id = UUID.randomUUID().toString(),
                                name = folderName.trim(),
                                categoryId = cat.id,
                                packageNames = pkgs.distinct()
                            )
                        )
                        pkgs.forEach { p ->
                            categoryOverrides[p] = cat.id
                            count++
                        }
                    }
                }

                for ((key, value) in element) {
                    val keyCat = mapCategory(key) ?: objCat
                    if (key.lowercase().contains("dock") && value is JsonArray) {
                        value.forEach { item ->
                            val raw = (item as? JsonPrimitive)?.contentOrNull
                                ?: (item as? JsonObject)?.get("packageName")?.jsonPrimitive?.contentOrNull
                                ?: (item as? JsonObject)?.get("package")?.jsonPrimitive?.contentOrNull
                            raw?.let(::extractPackageName)?.let { dockPackages.add(it) }
                        }
                    }
                    val keyPkg = extractPackageName(key)
                    if (keyPkg != null && value is JsonPrimitive) {
                        val mapped = value.contentOrNull?.let(::mapCategory)
                        if (mapped != null && (installedPackages.isEmpty() || keyPkg in installedPackages)) {
                            categoryOverrides[keyPkg] = mapped.id
                            count++
                        }
                    } else {
                        count += extractFromJson(
                            element = value,
                            installedPackages = installedPackages,
                            categoryOverrides = categoryOverrides,
                            folders = folders,
                            dockPackages = dockPackages,
                            currentCategoryHint = keyCat
                        )
                    }
                }
            }
            is JsonArray -> {
                for (child in element) {
                    if (child is JsonPrimitive && currentCategoryHint != null) {
                        val pkg = child.contentOrNull?.let(::extractPackageName)
                        if (pkg != null && (installedPackages.isEmpty() || pkg in installedPackages)) {
                            categoryOverrides[pkg] = currentCategoryHint.id
                            count++
                        }
                    } else {
                        count += extractFromJson(
                            element = child,
                            installedPackages = installedPackages,
                            categoryOverrides = categoryOverrides,
                            folders = folders,
                            dockPackages = dockPackages,
                            currentCategoryHint = currentCategoryHint
                        )
                    }
                }
            }
            else -> Unit
        }
        return count
    }

    private fun extractFromSqlite(
        context: Context,
        bytes: ByteArray,
        installedPackages: Set<String>,
        categoryOverrides: MutableMap<String, String>,
        folders: MutableList<DrawerFolder>,
        dockPackages: MutableList<String>
    ): Int {
        val tempFile = File.createTempFile("slbk_", ".db", context.cacheDir)
        var count = 0
        try {
            tempFile.writeBytes(bytes)
            SQLiteDatabase.openDatabase(tempFile.absolutePath, null, SQLiteDatabase.OPEN_READONLY).use { db ->
                val tables = mutableListOf<String>()
                db.rawQuery("SELECT name FROM sqlite_master WHERE type='table'", null).use { c ->
                    while (c.moveToNext()) {
                        tables.add(c.getString(0))
                    }
                }
                CrashLogStore.log("Backup", "SQLite tables: ${tables.joinToString(", ")}")

                for (table in tables) {
                    if (table.startsWith("sqlite_") || table == "android_metadata") continue
                    runCatching {
                        db.rawQuery("SELECT * FROM \"$table\" LIMIT 1000", null).use { cursor ->
                            val cols = cursor.columnNames.map { it.lowercase() }
                            val pkgIdx = cols.indexOfFirst {
                                it.contains("package") || it.contains("component") || it.contains("intent")
                            }
                            val catIdx = cols.indexOfFirst { it.contains("cat") }
                            val isDockTable = table.lowercase().contains("dock") || table.lowercase().contains("home")

                            while (cursor.moveToNext()) {
                                if (pkgIdx >= 0) {
                                    val rawPkg = runCatching { cursor.getString(pkgIdx) }.getOrNull()
                                    val pkg = rawPkg?.let(::extractPackageName)
                                    if (pkg != null && (installedPackages.isEmpty() || pkg in installedPackages)) {
                                        if (catIdx >= 0) {
                                            val rawCat = runCatching { cursor.getString(catIdx) }.getOrNull()
                                            mapCategory(rawCat)?.let { mapped ->
                                                categoryOverrides[pkg] = mapped.id
                                                count++
                                            }
                                        }
                                        if (isDockTable) {
                                            dockPackages.add(pkg)
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        } finally {
            runCatching { tempFile.delete() }
        }
        return count
    }

    private fun extractPackageName(raw: String?): String? {
        if (raw.isNullOrBlank()) return null
        val trimmed = raw.trim()
        if (packageNameRegex.matches(trimmed)) return trimmed
        // Handle component format "com.pkg/.Activity" or Intent URI "component=com.pkg/.Activity"
        val componentMatch = Regex("([a-zA-Z][a-zA-Z0-9_]*(?:\\.[a-zA-Z0-9_]+)+)/").find(trimmed)
        return componentMatch?.groupValues?.getOrNull(1)
    }

    private fun mapCategory(raw: String?): AppCategory? {
        if (raw.isNullOrBlank()) return null
        val v = raw.trim().lowercase().removePrefix("cat_")
        return when {
            v == "phone" || v == "0" || v.contains("comm") || v.contains("social") -> AppCategory.COMMUNICATION
            v == "internet" || v == "1" || v.contains("web") || v.contains("browser") -> AppCategory.INTERNET
            v == "games" || v == "2" || v.contains("game") -> AppCategory.GAMES
            v == "media" || v == "3" || v.contains("music") || v.contains("video") -> AppCategory.MEDIA
            v == "utility" || v == "utilities" || v == "4" || v.contains("tool") || v.contains("util") -> AppCategory.UTILITIES
            v == "settings" || v == "5" || v.contains("system") || v.contains("setting") -> AppCategory.SETTINGS
            else -> AppCategory.fromId(v)
        }
    }

    private fun mapIconShape(raw: String?): IconShape? {
        val v = raw?.trim()?.lowercase() ?: return null
        return when {
            v.contains("flower") || v.contains("cookie") -> IconShape.FLOWER
            v.contains("squircle") -> IconShape.SQUIRCLE
            v.contains("circle") || v.contains("round") && !v.contains("square") -> IconShape.CIRCLE
            v.contains("square") || v.contains("rounded") -> IconShape.ROUNDED_SQUARE
            v.contains("tear") -> IconShape.TEARDROP
            v.contains("hex") -> IconShape.HEXAGON
            else -> null
        }
    }

    private fun buildSmartLauncherPrefsXml(settings: LauncherSettings): String = buildString {
        appendLine("<?xml version='1.0' encoding='utf-8' standalone='yes' ?>")
        appendLine("<map>")
        appendLine("    <int name=\"drawer_columns\" value=\"${settings.drawerColumns}\" />")
        appendLine("    <boolean name=\"drawer_labels\" value=\"${settings.showDrawerLabels}\" />")
        appendLine("    <boolean name=\"dock_labels\" value=\"${settings.showDockLabels}\" />")
        appendLine("    <string name=\"icon_shape\">${settings.iconAppearance.shape.name.lowercase()}</string>")
        appendLine("    <boolean name=\"dark_theme\" value=\"${settings.themeMode == ThemeMode.DARK}\" />")
        appendLine("</map>")
    }

    private fun buildSmartLauncherCategoriesJson(state: PersistedLauncherState): String {
        val byCat = state.categoryOverrides.entries.groupBy({ it.value.id }, { it.key })
        return json.encodeToString(byCat)
    }
}
