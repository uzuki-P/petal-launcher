package dev.uzukip.launcher

import androidx.compose.ui.test.SemanticsNodeInteraction
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.hasAnyAncestor
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isDialog
import androidx.compose.ui.test.isDisplayed
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.longClick
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.performTextReplacement
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.unit.dp
import androidx.test.platform.app.InstrumentationRegistry
import dev.uzukip.launcher.data.AppRepository
import dev.uzukip.launcher.data.LauncherPreferencesRepository
import dev.uzukip.launcher.data.PersistedLauncherState
import dev.uzukip.launcher.model.AppCategory
import dev.uzukip.launcher.model.CategoryBarPosition
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout
import kotlinx.coroutines.withTimeoutOrNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

class NewFeaturesE2ETest {
    @get:Rule
    val compose = createAndroidComposeRule<MainActivity>()

    private val context get() = InstrumentationRegistry.getInstrumentation().targetContext
    private val preferences by lazy { LauncherPreferencesRepository(context) }

    @Test
    fun homeQuickShortcutOpensGlobalAppearanceAndSavesCustomTheme() = withRestoredState {
        runBlocking {
            preferences.updateSettings { it.copy(customThemeColors = it.customThemeColors.copy(enabled = false)) }
        }

        openHomeMenu()
        compose.onNodeWithText("Global appearance").performClick()
        compose.onNodeWithText("Custom Theme Color Editor").performScrollTo().assertIsDisplayed()
        compose.onNodeWithContentDescription("Enable custom color overrides").performScrollTo().performClick()

        awaitState("custom theme override is enabled") { it.settings.customThemeColors.enabled }
    }

    @Test
    fun categoryBarPositionAndCustomCategoryLifecycle() = withRestoredState {
        val name = "WorkE2E"
        val communication = AppCategory.COMMUNICATION
        runBlocking {
            preferences.updateSettings { settings ->
                settings.copy(
                    categoryBarPosition = CategoryBarPosition.BOTTOM,
                    showCategoryBar = true,
                    showCategoryLabels = true,
                    hiddenCategoryIds = settings.hiddenCategoryIds - communication.id,
                    categoryRenames = settings.categoryRenames - communication.id,
                    customCategories = settings.customCategories.filterNot { it.label == name }
                )
            }
        }

        openHomeMenu()
        compose.onNodeWithText("Launcher Settings").performClick()
        compose.onNodeWithText("App page").performScrollTo().performClick()
        compose.onNodeWithText("Category bar position").performScrollTo().performClick()
        compose.onNodeWithText("Left").performClick()
        compose.onNodeWithContentDescription("Show category labels").performScrollTo().performClick()
        awaitState("the category bar is on the left with labels disabled") {
            it.settings.categoryBarPosition == CategoryBarPosition.LEFT && !it.settings.showCategoryLabels
        }
        repeat(2) { compose.onNodeWithContentDescription("Back").performClick() }

        openHomeMenu()
        compose.onNodeWithText("App Drawer").performClick()
        val communicationTab = compose.onNodeWithContentDescription(communication.label)
        awaitDisplayed(communicationTab)
        assertTrue(communicationTab.getUnclippedBoundsInRoot().left < 40.dp)
        communicationTab.longPress()
        compose.onNodeWithText("Add category").performClick()
        editableField().performTextInput(name)
        compose.onNodeWithText("Add").performClick()

        val category = awaitState("the custom category is saved") { state ->
            state.settings.customCategories.any { it.label == name }
        }.settings.customCategories.single { it.label == name }
        val customTab = compose.onNodeWithContentDescription(name)
        customTab.performScrollTo().assertIsDisplayed().longPress()
        compose.onNodeWithText("Remove category").performClick()

        awaitState("the custom category is removed") { state ->
            state.settings.customCategories.none { it.id == category.id }
        }
        compose.waitUntil(timeoutMillis = timeoutMs) { !customTab.isDisplayed() }
    }

    @Test
    fun perAppRenameAndIconOverride() = withRestoredState { saved ->
        val name = "RenamedE2E"
        val installedApps = runBlocking { AppRepository(context).loadInstalledApps(emptyMap()) }
        val appsByPackage = installedApps.associateBy { it.packageName }
        val dockApps = saved.dockPages.first().slots.take(saved.settings.dockColumns.coerceIn(4, 7))
            .filterNotNull()
            .filterNot { it in saved.hiddenPackages }
            .mapNotNull(appsByPackage::get)
        val dockLabels = dockApps.associate { it.packageName to (saved.appLabelOverrides[it.packageName] ?: it.label) }
        val app = dockApps.first { app ->
            val label = dockLabels.getValue(app.packageName)
            label != name && dockLabels.values.count { it == label } == 1
        }
        val packageName = app.packageName
        runBlocking { preferences.setAppIconOverride(packageName, null) }
        val dockIcon = dockIcon(dockLabels.getValue(packageName))

        awaitDisplayed(dockIcon)
        dockIcon.longPress()
        compose.onNodeWithText("Rename").performScrollTo().performClick()
        editableField().performTextReplacement(name)
        compose.onNodeWithText("Save").performClick()

        awaitState("the dock app label is saved") { it.appLabelOverrides[packageName] == name }
        val renamedIcon = dockIcon(name)
        awaitDisplayed(renamedIcon)
        renamedIcon.longPress()
        compose.onNodeWithText("Edit icon").performScrollTo().performClick()
        compose.onNodeWithText("Apply").performClick()

        awaitState("the dock app icon override is saved") { it.appIconOverrides[packageName] != null }
    }

    @Test
    fun homeFolderCreationAndColorPicker() = withRestoredState { saved ->
        val name = "FolderE2E"
        if (saved.homeFolders.any { it.name == name }) {
            runBlocking { preferences.saveHomeFolders(saved.homeFolders.filterNot { it.name == name }) }
        }

        openHomeMenu()
        compose.onNodeWithText("Add Folder").performClick()
        editableField().performTextInput(name)
        compose.onNodeWithText("Create").performClick()

        val folder = awaitState("the home folder is saved") { state ->
            state.homeFolders.any { it.name == name }
        }.homeFolders.single { it.name == name }
        val homeFolder = compose.onNodeWithContentDescription(name)
        awaitDisplayed(homeFolder)
        homeFolder.longPress()
        compose.onNodeWithText("Folder color").performClick()
        val swatches = compose.onAllNodes(hasAnyAncestor(isDialog()) and hasClickAction() and !hasText("Close"))
        swatches[0].performClick()

        awaitState("a custom folder color is saved") { state ->
            state.homeFolders.any { it.id == folder.id && it.customColor != null }
        }
    }

    private fun withRestoredState(test: (PersistedLauncherState) -> Unit) {
        val saved = runBlocking { withTimeout(timeoutMs) { preferences.stateFlow.first { it.dockSeeded } } }
        try {
            test(saved)
        } finally {
            try {
                // Stop drawer observers before restoring the saved category settings.
                compose.activityRule.scenario.close()
            } finally {
                runBlocking {
                    val current = preferences.stateFlow.first()
                    if (current.settings != saved.settings) preferences.updateSettings { saved.settings }
                    if (current.homeFolders != saved.homeFolders) preferences.saveHomeFolders(saved.homeFolders)
                    (current.appLabelOverrides.keys + saved.appLabelOverrides.keys).forEach { pkg ->
                        val label = saved.appLabelOverrides[pkg]
                        if (current.appLabelOverrides[pkg] != label) preferences.setAppLabelOverride(pkg, label)
                    }
                    (current.appIconOverrides.keys + saved.appIconOverrides.keys).forEach { pkg ->
                        val icon = saved.appIconOverrides[pkg]
                        if (current.appIconOverrides[pkg] != icon) preferences.setAppIconOverride(pkg, icon)
                    }
                }
            }
        }
    }

    private fun awaitState(
        description: String,
        predicate: (PersistedLauncherState) -> Boolean
    ): PersistedLauncherState = runBlocking {
        val state = withTimeoutOrNull(timeoutMs) { preferences.stateFlow.first(predicate) }
        checkNotNull(state) { "Timed out waiting until $description" }
    }

    private fun awaitDisplayed(node: SemanticsNodeInteraction) {
        compose.waitUntil(timeoutMillis = timeoutMs) { node.isDisplayed() }
    }

    private fun dockIcon(label: String) = compose.onNode(hasContentDescription(label) and hasClickAction())

    private fun editableField() = compose.onNode(hasAnyAncestor(isDialog()) and hasSetTextAction())

    private fun openHomeMenu() = compose.onRoot().longPress()

    private fun SemanticsNodeInteraction.longPress() = performTouchInput { longClick(center) }

    private companion object {
        const val timeoutMs = 10_000L
    }
}
