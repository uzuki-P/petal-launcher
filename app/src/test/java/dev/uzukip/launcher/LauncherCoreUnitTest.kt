package dev.uzukip.launcher

import dev.uzukip.launcher.data.AppCategorizer
import dev.uzukip.launcher.data.BackupExportFormat
import dev.uzukip.launcher.data.LauncherBackupManager
import dev.uzukip.launcher.data.PersistedLauncherState
import dev.uzukip.launcher.data.PetalBackupPayload
import dev.uzukip.launcher.data.SecurityHelper
import dev.uzukip.launcher.model.AppCategory
import dev.uzukip.launcher.model.CustomIconOverride
import dev.uzukip.launcher.model.DockPage
import dev.uzukip.launcher.model.DrawerFolder
import dev.uzukip.launcher.model.GestureAction
import dev.uzukip.launcher.model.HomeFolderItem
import dev.uzukip.launcher.model.LauncherSettings
import dev.uzukip.launcher.model.SettingsRoute
import dev.uzukip.launcher.model.VibrationStrength
import dev.uzukip.launcher.ui.components.computeScrollThumbMetrics
import dev.uzukip.launcher.ui.drawer.DrawerDragMath
import dev.uzukip.launcher.ui.drawer.computeFolderGridMaxHeightDp
import dev.uzukip.launcher.ui.home.GestureDirection
import dev.uzukip.launcher.ui.home.GestureGuidePlacement
import dev.uzukip.launcher.ui.home.computeGestureGuidePosition
import dev.uzukip.launcher.ui.home.computeGestureGuideState
import dev.uzukip.launcher.ui.settings.SettingsSearch
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.util.zip.ZipInputStream
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class LauncherCoreUnitTest {

    @Test
    fun categorizerAssignsExpectedDefaultBuckets() {
        assertEquals(
            AppCategory.COMMUNICATION,
            AppCategorizer.categorize("com.whatsapp", "WhatsApp", null)
        )
        assertEquals(
            AppCategory.INTERNET,
            AppCategorizer.categorize("com.brave.browser", "Brave", null)
        )
        assertEquals(
            AppCategory.MEDIA,
            AppCategorizer.categorize("com.android.camera", "Camera", null)
        )
        assertEquals(
            AppCategory.GAMES,
            AppCategorizer.categorize("com.limelight", "Moonlight", null)
        )
        assertEquals(
            AppCategory.SETTINGS,
            AppCategorizer.categorize("com.android.settings", "Settings", null)
        )
        assertEquals(
            AppCategory.UTILITIES,
            AppCategorizer.categorize("com.example.calculator", "Calculator", null)
        )
    }

    @Test
    fun categorizerRespectsUserOverride() {
        assertEquals(
            AppCategory.UTILITIES,
            AppCategorizer.categorize(
                packageName = "com.whatsapp",
                label = "WhatsApp",
                applicationInfo = null,
                overrideCategory = AppCategory.UTILITIES
            )
        )
    }

    @Test
    fun securityHelperHashesAndVerifiesSaltedKey() {
        val saltA = SecurityHelper.generateSalt()
        val saltB = SecurityHelper.generateSalt()
        assertNotEquals(saltA, saltB)

        val hashA = SecurityHelper.hashKey("2468", saltA)
        val hashB = SecurityHelper.hashKey("2468", saltB)
        assertNotEquals(hashA, hashB)

        assertTrue(SecurityHelper.verifyKey("2468", saltA, hashA))
        assertFalse(SecurityHelper.verifyKey("1234", saltA, hashA))
        assertFalse(SecurityHelper.verifyKey("2468", "", hashA))
    }

    @Test
    fun backupExportCreatesValidSlbkZipWithPetalAndSlEntries() {
        val state = PersistedLauncherState(
            settings = LauncherSettings(
                drawerColumns = 6,
                vibrationStrength = VibrationStrength.STRONG
            ),
            dockPages = listOf(DockPage(listOf("com.whatsapp", null, null, null, null))),
            homeFolders = listOf(HomeFolderItem("home-1", "Favorites", listOf("com.whatsapp"))),
            drawerFolders = listOf(DrawerFolder("f1", "Social", AppCategory.COMMUNICATION.id, listOf("com.whatsapp"))),
            categoryOverrides = mapOf("com.whatsapp" to AppCategory.COMMUNICATION.id, "com.example" to "custom"),
            appLabelOverrides = mapOf("com.whatsapp" to "Messages"),
            appIconOverrides = mapOf("com.whatsapp" to CustomIconOverride("chat"))
        )
        val out = ByteArrayOutputStream()
        LauncherBackupManager.exportBackup(state, out)
        val bytes = out.toByteArray()
        assertTrue(bytes.isNotEmpty())

        val entries = mutableMapOf<String, String>()
        ZipInputStream(ByteArrayInputStream(bytes)).use { zis ->
            var entry = zis.nextEntry
            while (entry != null) {
                entries[entry.name] = zis.readBytes().decodeToString()
                zis.closeEntry()
                entry = zis.nextEntry
            }
        }
        assertTrue("shared_prefs/ginlemon.flowerfree_preferences.xml" in entries)
        val payload = Json.decodeFromString<PetalBackupPayload>(entries.getValue("petal_backup.json"))
        assertEquals(state.homeFolders, payload.homeFolders)
        assertEquals(state.appLabelOverrides, payload.appLabelOverrides)
        assertEquals(state.appIconOverrides, payload.appIconOverrides)
        assertEquals(state.categoryOverrides, payload.categoryOverrides)
        assertEquals(
            mapOf("phone" to listOf("com.whatsapp"), "custom" to listOf("com.example")),
            Json.decodeFromString<Map<String, List<String>>>(entries.getValue("sl_categories.json"))
        )
    }

    @Test
    fun petalBackupJsonDefaultsNewFieldsAndRoundTripsThem() {
        val legacy = Json.decodeFromString<PetalBackupPayload>(
            """{"formatVersion":1,"createdAtMs":1,"categoryOverrides":{"com.example":"custom"}}"""
        )
        assertEquals(mapOf("com.example" to "custom"), legacy.categoryOverrides)
        assertTrue(legacy.homeFolders.isEmpty())
        assertTrue(legacy.appLabelOverrides.isEmpty())
        assertTrue(legacy.appIconOverrides.isEmpty())

        val payload = legacy.copy(
            homeFolders = listOf(HomeFolderItem("home-1", "Tools", listOf("com.example"))),
            appLabelOverrides = mapOf("com.example" to "My App"),
            appIconOverrides = mapOf("com.example" to CustomIconOverride("star", 0xFF123456L))
        )
        assertEquals(payload, Json.decodeFromString<PetalBackupPayload>(Json.encodeToString(payload)))
    }

    @Test
    fun smartLauncherSqliteReadsDedicatedFoldersAndChildApps() {
        val result = LauncherBackupManager.extractSmartLauncherSqliteData(
            tables = mapOf(
                "Drawer_Folders" to listOf(
                    mapOf("_ID" to "12", "TITLE" to "Social", "CAT" to "0", "COLOR" to "#336699")
                ),
                "folder_items" to listOf(
                    mapOf("id" to "30", "label" to "Chat", "folder_id" to "12", "component" to "com.chat/.Main"),
                    mapOf("folder_id" to "12", "package" to "com.chat"),
                    mapOf("folder_id" to "12", "package" to "com.not.installed")
                )
            ),
            installedPackages = setOf("com.chat")
        )
        val folder = result.drawerFolders.single()
        assertEquals("Social", folder.name)
        assertEquals(AppCategory.COMMUNICATION.id, folder.categoryId)
        assertEquals(listOf("com.chat"), folder.packageNames)
        assertEquals(0xFF336699L, folder.customColor)
        assertEquals(mapOf("com.chat" to AppCategory.COMMUNICATION.id), result.categoryOverrides)
        assertTrue(result.homeFolders.isEmpty())
    }

    @Test
    fun smartLauncherSqliteSeparatesUnifiedDrawerHomeAndDockFolders() {
        val result = LauncherBackupManager.extractSmartLauncherSqliteData(
            tables = mapOf(
                "favorites" to listOf(
                    mapOf("package" to "com.video", "parent_id" to "1", "app_category" to "media"),
                    mapOf("id" to "1", "label" to "Watch", "item_type" to "2"),
                    mapOf("id" to "2", "title" to "At Home", "is_folder" to "1", "page" to "Home"),
                    mapOf("package" to "com.calendar", "container" to "2", "page" to "Home", "cat" to "settings"),
                    mapOf("id" to "3", "name" to "Pinned", "type" to "user_folder", "container" to "Dock"),
                    mapOf("package" to "com.notes", "container" to "3"),
                    mapOf("package" to "com.phone", "container" to "Dock")
                )
            ),
            installedPackages = emptySet()
        )
        val drawerFolder = result.drawerFolders.single()
        assertEquals("Watch", drawerFolder.name)
        assertEquals(AppCategory.MEDIA.id, drawerFolder.categoryId)
        assertEquals(listOf("com.video"), drawerFolder.packageNames)
        assertEquals(
            mapOf("At Home" to listOf("com.calendar"), "Pinned" to listOf("com.notes")),
            result.homeFolders.associate { it.name to it.packageNames }
        )
        assertEquals(listOf("com.phone"), result.dockPackages)
        assertEquals(mapOf("com.video" to "media", "com.calendar" to "settings"), result.categoryOverrides)
    }

    @Test
    fun smartLauncherSqliteMergesInlineCsvAndJsonFolderPackages() {
        val result = LauncherBackupManager.extractSmartLauncherSqliteData(
            tables = mapOf(
                "folders" to listOf(
                    mapOf("id" to "1", "name" to "Mail", "category" to "phone", "packages" to "com.mail, com.shared"),
                    mapOf(
                        "id" to "2", "name" to "mail", "category" to "phone",
                        "items" to """["com.shared", {"component":"com.work/.Inbox"}, "com.not.installed"]"""
                    )
                )
            ),
            installedPackages = setOf("com.mail", "com.shared", "com.work")
        )
        val packages = listOf("com.mail", "com.shared", "com.work")
        assertEquals(packages, result.drawerFolders.single().packageNames)
        assertEquals(packages.associateWith { AppCategory.COMMUNICATION.id }, result.categoryOverrides)
    }

    @Test
    fun visibleCategoriesFiltersHiddenAndNeverReturnsEmpty() {
        val allVisible = LauncherSettings()
        assertEquals(AppCategory.entries, allVisible.visibleCategories)

        val someHidden = LauncherSettings(
            hiddenCategoryIds = setOf(AppCategory.GAMES.id, AppCategory.SETTINGS.id)
        )
        assertFalse(AppCategory.GAMES in someHidden.visibleCategories)
        assertFalse(AppCategory.SETTINGS in someHidden.visibleCategories)
        assertEquals(AppCategory.entries.size - 2, someHidden.visibleCategories.size)

        val allHidden = LauncherSettings(
            hiddenCategoryIds = AppCategory.entries.map { it.id }.toSet()
        )
        assertEquals(listOf(AppCategory.COMMUNICATION), allHidden.visibleCategories)
    }

    @Test
    fun folderReordersAndSortsPackages() {
        val folder = DrawerFolder(
            id = "f1",
            name = "Social",
            categoryId = AppCategory.COMMUNICATION.id,
            packageNames = listOf("com.zeta", "com.alpha", "com.mid", "com.missing")
        )
        val labels = mapOf(
            "com.zeta" to "Zeta",
            "com.alpha" to "Alpha",
            "com.mid" to "Mid"
        )

        val moved = folder.withMovedPackage("com.mid", "com.zeta")
        assertEquals(
            listOf("com.mid", "com.zeta", "com.alpha", "com.missing"),
            moved.packageNames
        )

        val sortedAsc = folder.withSortedPackages(labelOf = { labels[it] }, descending = false)
        assertEquals(
            listOf("com.alpha", "com.mid", "com.zeta", "com.missing"),
            sortedAsc.packageNames
        )

        val sortedDesc = folder.withSortedPackages(labelOf = { labels[it] }, descending = true)
        assertEquals(
            listOf("com.zeta", "com.mid", "com.alpha", "com.missing"),
            sortedDesc.packageNames
        )
    }

    @Test
    fun drawerDragMathTracksProgressAndReleaseThresholds() {
        assertTrue(DrawerDragMath.isDrawerGestureAction(GestureAction.OPEN_DRAWER))
        assertTrue(DrawerDragMath.isDrawerGestureAction(GestureAction.OPEN_SEARCH))
        assertFalse(DrawerDragMath.isDrawerGestureAction(GestureAction.EXPAND_NOTIFICATIONS))
        assertFalse(DrawerDragMath.isDrawerGestureAction(GestureAction.NONE))

        val travel = DrawerDragMath.computeTravelPx(
            containerHeightPx = 1000f,
            minTravelPx = 220f,
            maxTravelPx = 360f
        )
        assertEquals(360f, travel, 0.01f)
        assertEquals(0f, DrawerDragMath.dragDistanceToProgress(-20f, travel), 0.001f)
        assertEquals(0.5f, DrawerDragMath.dragDistanceToProgress(180f, travel), 0.001f)
        assertEquals(1f, DrawerDragMath.dragDistanceToProgress(600f, travel), 0.001f)

        // Upward fling commits even at small progress
        assertTrue(
            DrawerDragMath.shouldOpenDrawerOnRelease(
                progress = 0.08f,
                velocityYPxPerSec = -900f,
                flingVelocityThresholdPxPerSec = 500f
            )
        )
        // Slow release past threshold commits
        assertTrue(
            DrawerDragMath.shouldOpenDrawerOnRelease(
                progress = 0.30f,
                velocityYPxPerSec = 0f,
                flingVelocityThresholdPxPerSec = 500f
            )
        )
        // Downward fling cancels even past threshold
        assertFalse(
            DrawerDragMath.shouldOpenDrawerOnRelease(
                progress = 0.45f,
                velocityYPxPerSec = 900f,
                flingVelocityThresholdPxPerSec = 500f
            )
        )
        // Small drag without fling cancels
        assertFalse(
            DrawerDragMath.shouldOpenDrawerOnRelease(
                progress = 0.12f,
                velocityYPxPerSec = -50f,
                flingVelocityThresholdPxPerSec = 500f
            )
        )
    }

    @Test
    fun settingsSearchMatchesTitlesKeywordsAndMultiWordQueries() {
        assertTrue(SettingsSearch.search("   ").isEmpty())

        val logResults = SettingsSearch.search("diagnostic logging")
        assertTrue(logResults.isNotEmpty())
        assertEquals(SettingsRoute.TROUBLESHOOTING, logResults.first().route)

        val dockResults = SettingsSearch.search("dock opacity")
        assertTrue(dockResults.any { it.route == SettingsRoute.HOME_SCREEN })

        val backupResults = SettingsSearch.search("slbk")
        assertTrue(backupResults.any { it.route == SettingsRoute.BACKUP })

        assertTrue(LauncherSettings().diagnosticLoggingEnabled)
    }

    @Test
    fun folderGridMaxHeightGuaranteesIconPeekOnOverflow() {
        // Fits completely: returns full budget without shrinking.
        val fits = computeFolderGridMaxHeightDp(
            appCount = 12,
            columns = 6,
            iconSizeDp = 50f,
            showLabels = true,
            labelLines = 2,
            labelLineHeightDp = 15f,
            reverseLayout = true,
            budgetMaxDp = 540f
        )
        assertEquals(540f, fits, 0.01f)

        // Overflows with 2-line labels in reverseLayout (bottom-right flow):
        // Tile height = 50 + 10 + 4 + 30 = 94dp, row step = 106dp, peek = 5 + 34 + 22.5 = 61.5dp.
        // 4 full rows + peek = 16 + 4*106 + 61.5 = 501.5dp (<= 540dp).
        val reverseOverflow = computeFolderGridMaxHeightDp(
            appCount = 36,
            columns = 6,
            iconSizeDp = 50f,
            showLabels = true,
            labelLines = 2,
            labelLineHeightDp = 15f,
            reverseLayout = true,
            budgetMaxDp = 540f
        )
        assertEquals(501.5f, reverseOverflow, 0.01f)

        // Overflows in standard top-to-bottom layout:
        // Peek = 5 + 27.5 = 32.5dp -> 4 full rows + peek = 16 + 4*106 + 32.5 = 472.5dp.
        val topDownOverflow = computeFolderGridMaxHeightDp(
            appCount = 36,
            columns = 6,
            iconSizeDp = 50f,
            showLabels = true,
            labelLines = 2,
            labelLineHeightDp = 15f,
            reverseLayout = false,
            budgetMaxDp = 540f
        )
        assertEquals(472.5f, topDownOverflow, 0.01f)
    }

    @Test
    fun scrollThumbMetricsRespectBoundsAndReverseLayout() {
        val top = computeScrollThumbMetrics(scrollFraction = 0f, viewportFraction = 0.5f, reverseLayout = false)
        assertEquals(0f, top.topFraction, 0.001f)
        assertEquals(0.5f, top.heightFraction, 0.001f)

        val bottom = computeScrollThumbMetrics(scrollFraction = 1f, viewportFraction = 0.5f, reverseLayout = false)
        assertEquals(0.5f, bottom.topFraction, 0.001f)

        // In reverseLayout, scrollFraction = 0 sits at the visual bottom of the track.
        val reverseStart = computeScrollThumbMetrics(scrollFraction = 0f, viewportFraction = 0.4f, reverseLayout = true)
        assertEquals(0.6f, reverseStart.topFraction, 0.001f)
        assertEquals(0.4f, reverseStart.heightFraction, 0.001f)

        // Tiny viewport fraction is clamped to minimum thumb height (0.14).
        val clamped = computeScrollThumbMetrics(scrollFraction = 0.5f, viewportFraction = 0.02f, reverseLayout = false)
        assertEquals(0.14f, clamped.heightFraction, 0.001f)
    }

    @Test
    fun fullBackupExportsValidPetalJsonPayload() {
        val state = PersistedLauncherState(
            settings = LauncherSettings(dockColumns = 6, drawerTwoLineLabels = true),
            dockPages = listOf(DockPage(listOf("com.whatsapp", null, null, null, null))),
            categoryOverrides = mapOf("com.whatsapp" to AppCategory.COMMUNICATION.id),
            hiddenPackages = setOf("com.secret.app")
        )
        val out = ByteArrayOutputStream()
        LauncherBackupManager.exportBackup(state, out, BackupExportFormat.FULL_PETAL)
        val raw = out.toString(Charsets.UTF_8.name())
        assertTrue(raw.trimStart().startsWith("{"))
        val decoded = Json { ignoreUnknownKeys = true }.decodeFromString<PetalBackupPayload>(raw)
        assertEquals(6, decoded.settings.dockColumns)
        assertTrue(decoded.settings.drawerTwoLineLabels)
        assertEquals(listOf("com.secret.app"), decoded.hiddenPackages)
        assertEquals(AppCategory.COMMUNICATION.id, decoded.categoryOverrides["com.whatsapp"])
    }

    @Test
    fun gestureGuideStateTracksDirectionAndArmedThreshold() {
        val belowSlop = computeGestureGuideState(totalX = 3f, totalY = 2f, thresholdPx = 100f, showSlopPx = 10f)
        assertFalse(belowSlop.visible)
        assertFalse(belowSlop.isArmed)

        val leftPartial = computeGestureGuideState(totalX = -50f, totalY = 10f, thresholdPx = 100f, showSlopPx = 10f)
        assertTrue(leftPartial.visible)
        assertEquals(GestureDirection.LEFT, leftPartial.activeDirection)
        assertEquals(0.5f, leftPartial.progress, 0.01f)
        assertFalse(leftPartial.isArmed)

        val rightArmed = computeGestureGuideState(totalX = 120f, totalY = -15f, thresholdPx = 100f, showSlopPx = 10f)
        assertTrue(rightArmed.visible)
        assertEquals(GestureDirection.RIGHT, rightArmed.activeDirection)
        assertEquals(1f, rightArmed.progress, 0.01f)
        assertTrue(rightArmed.isArmed)

        val downArmed = computeGestureGuideState(totalX = 12f, totalY = 100f, thresholdPx = 100f, showSlopPx = 10f)
        assertEquals(GestureDirection.DOWN, downArmed.activeDirection)
        assertTrue(downArmed.isArmed)

        val upPartial = computeGestureGuideState(
            totalX = 5f,
            totalY = -40f,
            thresholdPx = 100f,
            showSlopPx = 10f,
            pointerX = 420f,
            pointerY = 980f
        )
        assertEquals(GestureDirection.UP, upPartial.activeDirection)
        assertFalse(upPartial.isArmed)
        assertEquals(420f, upPartial.pointerX, 0.01f)
        assertEquals(980f, upPartial.pointerY, 0.01f)
    }

    @Test
    fun gestureGuidePositionStaysAboveFingerAndMovesToLeftSideNearTop() {
        // Mid-screen finger: placed above the finger and follows finger movement.
        val midA = computeGestureGuidePosition(
            fingerX = 600f,
            fingerY = 1200f,
            containerWidthPx = 1080f,
            containerHeightPx = 2400f,
            clusterWidthPx = 300f,
            clusterHeightPx = 300f,
            safeTopPx = 100f,
            safeBottomPx = 120f,
            safeHorizontalPx = 30f,
            aboveClearancePx = 120f,
            sideClearancePx = 100f,
            rightHanded = true
        )
        assertEquals(GestureGuidePlacement.ABOVE, midA.placement)
        assertEquals(450f, midA.leftPx, 0.01f)
        assertEquals(780f, midA.topPx, 0.01f)

        val midB = computeGestureGuidePosition(
            fingerX = 700f,
            fingerY = 1100f,
            containerWidthPx = 1080f,
            containerHeightPx = 2400f,
            clusterWidthPx = 300f,
            clusterHeightPx = 300f,
            safeTopPx = 100f,
            safeBottomPx = 120f,
            safeHorizontalPx = 30f,
            aboveClearancePx = 120f,
            sideClearancePx = 100f,
            rightHanded = true
        )
        assertEquals(GestureGuidePlacement.ABOVE, midB.placement)
        assertEquals(550f, midB.leftPx, 0.01f)
        assertEquals(680f, midB.topPx, 0.01f)

        // Finger close to top (right-handed): moves to the left side of the finger.
        val nearTopRight = computeGestureGuidePosition(
            fingerX = 760f,
            fingerY = 260f,
            containerWidthPx = 1080f,
            containerHeightPx = 2400f,
            clusterWidthPx = 300f,
            clusterHeightPx = 300f,
            safeTopPx = 100f,
            safeBottomPx = 120f,
            safeHorizontalPx = 30f,
            aboveClearancePx = 120f,
            sideClearancePx = 100f,
            rightHanded = true
        )
        assertEquals(GestureGuidePlacement.LEFT_OF_FINGER, nearTopRight.placement)
        assertEquals(360f, nearTopRight.leftPx, 0.01f)
        assertEquals(110f, nearTopRight.topPx, 0.01f)

        // Finger in top-left corner (no room above or left): falls back to the right side.
        val nearTopLeft = computeGestureGuidePosition(
            fingerX = 180f,
            fingerY = 220f,
            containerWidthPx = 1080f,
            containerHeightPx = 2400f,
            clusterWidthPx = 300f,
            clusterHeightPx = 300f,
            safeTopPx = 100f,
            safeBottomPx = 120f,
            safeHorizontalPx = 30f,
            aboveClearancePx = 120f,
            sideClearancePx = 100f,
            rightHanded = true
        )
        assertEquals(GestureGuidePlacement.RIGHT_OF_FINGER, nearTopLeft.placement)
        assertEquals(280f, nearTopLeft.leftPx, 0.01f)
        assertEquals(100f, nearTopLeft.topPx, 0.01f)
    }

    @Test
    fun dockFolderSlotRoundTripsAndOldFoldersDefaultToHome() {
        val slot = DockPage.folderSlot("abc")
        assertEquals("abc", DockPage.folderIdOf(slot))
        assertEquals(null, DockPage.folderIdOf("com.android.camera2"))
        assertEquals(null, DockPage.folderIdOf(null))

        val json = Json { ignoreUnknownKeys = true }
        val legacy = json.decodeFromString<HomeFolderItem>("""{"id":"f","name":"Tools"}""")
        assertFalse(legacy.inDock)
    }
}
