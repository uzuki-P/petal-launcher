package dev.uzukip.launcher

import dev.uzukip.launcher.data.AppCategorizer
import dev.uzukip.launcher.data.LauncherBackupManager
import dev.uzukip.launcher.data.PersistedLauncherState
import dev.uzukip.launcher.data.SecurityHelper
import dev.uzukip.launcher.model.AppCategory
import dev.uzukip.launcher.model.DockPage
import dev.uzukip.launcher.model.DrawerFolder
import dev.uzukip.launcher.model.LauncherSettings
import dev.uzukip.launcher.model.VibrationStrength
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.util.zip.ZipInputStream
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
            drawerFolders = listOf(DrawerFolder("f1", "Social", AppCategory.COMMUNICATION.id, listOf("com.whatsapp"))),
            categoryOverrides = mapOf("com.whatsapp" to AppCategory.COMMUNICATION)
        )
        val out = ByteArrayOutputStream()
        LauncherBackupManager.exportBackup(state, out)
        val bytes = out.toByteArray()
        assertTrue(bytes.isNotEmpty())

        val names = mutableSetOf<String>()
        ZipInputStream(ByteArrayInputStream(bytes)).use { zis ->
            var entry = zis.nextEntry
            while (entry != null) {
                names.add(entry.name)
                zis.closeEntry()
                entry = zis.nextEntry
            }
        }
        assertTrue("petal_backup.json" in names)
        assertTrue("shared_prefs/ginlemon.flowerfree_preferences.xml" in names)
        assertTrue("sl_categories.json" in names)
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
}
