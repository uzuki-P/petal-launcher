package dev.uzukip.launcher

import android.graphics.drawable.AdaptiveIconDrawable
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.test.SemanticsNodeInteraction
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.hasAnyAncestor
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.isDisplayed
import androidx.compose.ui.test.junit4.ComposeTestRule
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.longClick
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.unit.dp
import androidx.test.platform.app.InstrumentationRegistry
import dev.uzukip.launcher.data.AppRepository
import dev.uzukip.launcher.data.LauncherPreferencesRepository
import dev.uzukip.launcher.model.IconAppearanceConfig
import dev.uzukip.launcher.model.IconBackgroundMode
import dev.uzukip.launcher.model.IconShape
import dev.uzukip.launcher.ui.icons.AdaptiveAppIcon
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import kotlin.math.abs

class AdaptiveAppIconVisualTest {
    @get:Rule
    val compose = createComposeRule()

    @Test
    fun shapeAndSolidBackgroundRerenderTheSameIcon() {
        val repository = AppRepository(targetContext)
        val app = runBlocking { repository.loadInstalledApps(emptyMap()) }
            .first { repository.loadAppDrawable(it) is AdaptiveIconDrawable }
        val appearance = mutableStateOf(flower)

        compose.setContent {
            Box(Modifier.fillMaxSize().background(Color.White), contentAlignment = Alignment.Center) {
                AdaptiveAppIcon(app, repository, appearance.value, size = 72.dp)
            }
        }

        // The app description exists only after the placeholder is replaced by a bitmap.
        val icon = compose.onNodeWithContentDescription(app.label)
        compose.waitUntil(timeoutMillis = timeoutMs) { icon.isDisplayed() }
        val before = icon.captureToImage()

        compose.runOnIdle { appearance.value = circle }
        val afterShape = compose.awaitPixelChange(icon, before, "AdaptiveAppIcon shape", 0.05)

        compose.runOnIdle { appearance.value = solidCircle }
        compose.awaitPixelChange(
            icon, afterShape, "AdaptiveAppIcon solid background", 0.15, expectSolidColor = true
        )
    }
}

class IconAppearanceE2ETest {
    @get:Rule
    val compose = createAndroidComposeRule<MainActivity>()

    @Test
    fun globalIconAppearanceUpdatesPreviewAndPersistsToDock() {
        val preferences = LauncherPreferencesRepository(targetContext)
        val repository = AppRepository(targetContext)
        val installedApps = runBlocking { repository.loadInstalledApps(emptyMap()) }
        val previewApps = installedApps.take(4)
        val previewApp = previewApps
            .filter { app -> previewApps.count { it.label == app.label } == 1 }
            .first { repository.loadAppDrawable(it) is AdaptiveIconDrawable }
        val persisted = runBlocking {
            withTimeout(timeoutMs) { preferences.stateFlow.first { it.dockSeeded } }
        }
        val dockApps = persisted.dockPages.first().slots.take(persisted.settings.dockColumns)
            .filterNotNull()
            .filterNot { it in persisted.hiddenPackages }
            .mapNotNull { packageName -> installedApps.firstOrNull { it.packageName == packageName } }
        val dockApp = dockApps
            .filter { app -> dockApps.count { it.label == app.label } == 1 }
            .first { repository.loadAppDrawable(it) is AdaptiveIconDrawable }
        val dockIcon = compose.onNode(hasContentDescription(dockApp.label) and hasClickAction())

        try {
            runBlocking { preferences.updateSettings { it.copy(iconAppearance = flower) } }
            compose.waitUntil(timeoutMillis = timeoutMs) { dockIcon.isDisplayed() }
            compose.onRoot().performTouchInput { longClick(center) }
            compose.onNodeWithText("Launcher Settings").performClick()
            compose.onNodeWithText("Global appearance").performScrollTo().performClick()
            compose.onNodeWithText("Icon appearance").performScrollTo().performClick()
            compose.onNodeWithText("Live Icon Preview").performScrollTo()

            val preview = compose.onNode(
                hasContentDescription(previewApp.label) and hasAnyAncestor(hasTestTag("live-icon-preview")),
                useUnmergedTree = true
            )
            compose.waitUntil(timeoutMillis = timeoutMs) { preview.isDisplayed() }
            val before = preview.captureToImage()

            compose.onNodeWithText("Circle").performScrollTo().performClick()
            compose.onNodeWithTag("live-icon-preview").performScrollTo()
            val afterShape = compose.awaitPixelChange(preview, before, "live preview shape", 0.05)

            compose.onNodeWithText("Solid Color").performScrollTo().performClick()
            compose.onNodeWithTag("live-icon-preview").performScrollTo()
            compose.awaitPixelChange(
                preview, afterShape, "live preview solid background", 0.15, expectSolidColor = true
            )

            repeat(3) { compose.onNodeWithContentDescription("Back").performClick() }
            compose.onNodeWithText("Settings").assertDoesNotExist()
            assertEquals(solidCircle, runBlocking { preferences.stateFlow.first().settings.iconAppearance })
            compose.waitUntil(
                conditionDescription = "the dock icon displays the saved solid background",
                timeoutMillis = timeoutMs
            ) {
                dockIcon.isDisplayed() && dockIcon.captureToImage().solidColorFraction() >= 0.10
            }
        } finally {
            runBlocking {
                preferences.updateSettings { it.copy(iconAppearance = persisted.settings.iconAppearance) }
            }
        }
    }
}

private const val timeoutMs = 10_000L
private const val solidColor = 0xFFFF00FFL
private val flower = IconAppearanceConfig(
    shape = IconShape.FLOWER,
    backgroundMode = IconBackgroundMode.ADAPTIVE_ORIGINAL,
    customBackgroundColor = solidColor
)
private val circle = flower.copy(shape = IconShape.CIRCLE)
private val solidCircle = circle.copy(backgroundMode = IconBackgroundMode.SOLID_CUSTOM)
private val targetContext get() = InstrumentationRegistry.getInstrumentation().targetContext

private fun ComposeTestRule.awaitPixelChange(
    icon: SemanticsNodeInteraction,
    before: ImageBitmap,
    description: String,
    minimumChanged: Double,
    expectSolidColor: Boolean = false
): ImageBitmap {
    var after = before
    waitUntil(
        conditionDescription = "$description changes at least ${minimumChanged * 100}% of icon pixels",
        timeoutMillis = timeoutMs
    ) {
        after = icon.captureToImage()
        before.changedFraction(after) >= minimumChanged &&
            (!expectSolidColor || after.solidColorFraction() >= 0.15)
    }
    return after
}

private fun ImageBitmap.changedFraction(after: ImageBitmap): Double {
    assertEquals(width, after.width)
    assertEquals(height, after.height)
    val beforePixels = pixels()
    val afterPixels = after.pixels()
    return beforePixels.indices.count { index ->
        !colorsAreClose(beforePixels[index], afterPixels[index])
    }.toDouble() / beforePixels.size
}

private fun ImageBitmap.solidColorFraction(): Double =
    pixels().count { colorsAreClose(it, solidColor.toInt()) }.toDouble() / (width * height)

private fun ImageBitmap.pixels(): IntArray =
    IntArray(width * height).also { readPixels(it) }

private fun colorsAreClose(first: Int, second: Int): Boolean =
    abs((first shr 16 and 0xFF) - (second shr 16 and 0xFF)) <= 24 &&
        abs((first shr 8 and 0xFF) - (second shr 8 and 0xFF)) <= 24 &&
        abs((first and 0xFF) - (second and 0xFF)) <= 24
