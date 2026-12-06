package dev.uzukip.launcher

import dev.uzukip.launcher.data.AppCategorizer
import dev.uzukip.launcher.data.SecurityHelper
import dev.uzukip.launcher.model.AppCategory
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
}
