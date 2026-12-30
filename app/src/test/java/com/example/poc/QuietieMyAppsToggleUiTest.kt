package com.example.poc

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.assertIsOff
import androidx.compose.ui.test.assertIsOn
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.test.core.app.ApplicationProvider
import com.example.poc.data.QuietiePocDatabase
import com.example.poc.ui.QuietieViewModel
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import com.example.poc.permission.OnboardingStage
import com.example.stagea.AlertBehavior
import com.example.stagea.OnboardingPreviewView
import com.example.stagea.PreviewAppRule
import com.example.stagea.QuietieLanguage
import com.example.stagea.QuietiePreviewFixtures
import com.example.stagea.stringsFor
import com.example.ui.theme.QuietieTheme
import com.example.ui.theme.QuietieThemeMode
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class QuietieMyAppsToggleUiTest {

    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun existingAndNewlyAddedAppsCanBeUntickedAndRetickedInPlace() {
        val twoDegrees = PreviewAppRule(
            id = "nz.co.twodegrees",
            name = "2degrees",
            monogram = "2",
            tint = QuietiePreviewFixtures.initialApps.first().tint,
            behavior = AlertBehavior.DEFAULT,
            soundName = "System Default",
            hapticName = "Double Tap",
        )
        val discovered = listOf(twoDegrees)
        var configured by mutableStateOf(QuietiePreviewFixtures.initialApps + twoDegrees)

        composeRule.setContent {
            QuietieTheme(mode = QuietieThemeMode.ZEN) {
                OnboardingPreviewView(
                    strings = stringsFor(QuietieLanguage.EN),
                    onOpenAddApps = {},
                    onOpenAddPeople = {},
                    onOpenNotificationRationale = {},
                    onOpenWidgetManualFallback = {},
                    onOpenTrialIntro = {},
                    onFinishToHomeNormal = {},
                    onBack = {},
                    currentStage = OnboardingStage.MY_APPS,
                    isFirstLaunchFlow = true,
                    selectedLanguage = QuietieLanguage.EN,
                    languageStepCompleted = true,
                    configuredApps = configured,
                    discoveredApps = discovered,
                    onQuickAddApp = { app ->
                        if (configured.none { it.id == app.id }) {
                            configured = configured + app
                        }
                    },
                    onRemoveApp = { appId ->
                        configured = configured.filterNot { it.id == appId }
                    },
                )
            }
        }

        // Initially 5 apps ticked
        composeRule.onNodeWithTag("on03_app_whatsapp").assertIsOn()
        composeRule.onNodeWithTag("on03_app_nz.co.twodegrees").assertIsOn()
        composeRule.onNodeWithText("Continue · 5 apps").assertExists()

        // Untick pre-existing app by tapping the checkbox container on the right
        composeRule.onNodeWithTag("on03_app_checkbox_whatsapp", useUnmergedTree = true).performScrollTo().performClick()
        composeRule.onNodeWithTag("on03_app_whatsapp").assertIsOff()
        composeRule.onNodeWithText("Continue · 4 apps").assertExists()

        // Untick newly added app by tapping the checkbox container on the right
        composeRule.onNodeWithTag("on03_app_checkbox_nz.co.twodegrees", useUnmergedTree = true).performScrollTo().performClick()
        composeRule.onNodeWithTag("on03_app_nz.co.twodegrees").assertIsOff()
        composeRule.onNodeWithText("Continue · 3 apps").assertExists()

        // Re-tick both in place
        composeRule.onNodeWithTag("on03_app_checkbox_whatsapp", useUnmergedTree = true).performScrollTo().performClick()
        composeRule.onNodeWithTag("on03_app_whatsapp").assertIsOn()
        composeRule.onNodeWithTag("on03_app_checkbox_nz.co.twodegrees", useUnmergedTree = true).performScrollTo().performClick()
        composeRule.onNodeWithTag("on03_app_nz.co.twodegrees").assertIsOn()
        composeRule.onNodeWithText("Continue · 5 apps").assertExists()
    }

    @Test
    fun removeAppDeletesBothSeededAndAddedAppsFromRoom() = runBlocking {
        val app = ApplicationProvider.getApplicationContext<android.app.Application>()
        val db = QuietiePocDatabase.getInstance(app)
        val vm = QuietieViewModel(app)
        val customApp = PreviewAppRule(
            id = "nz.co.twodegrees",
            name = "2degrees",
            monogram = "2",
            tint = QuietiePreviewFixtures.initialApps.first().tint,
            behavior = AlertBehavior.DEFAULT,
            soundName = "System Default",
            hapticName = "Double Tap",
        )
        vm.addApps(listOf(QuietiePreviewFixtures.initialApps.first(), customApp))
        var rows = db.managedAppDao().getAllOnce()
        val deadlineAdd = System.currentTimeMillis() + 3_000L
        while (rows.none { it.packageName == "nz.co.twodegrees" } && System.currentTimeMillis() < deadlineAdd) {
            Thread.sleep(50)
            rows = db.managedAppDao().getAllOnce()
        }
        org.junit.Assert.assertTrue(rows.any { it.packageName == "whatsapp" })
        org.junit.Assert.assertTrue(rows.any { it.packageName == "nz.co.twodegrees" })

        vm.removeApp("whatsapp")
        vm.removeApp("nz.co.twodegrees")
        val deadlineDel = System.currentTimeMillis() + 3_000L
        while (rows.any { it.packageName == "whatsapp" || it.packageName == "nz.co.twodegrees" } &&
            System.currentTimeMillis() < deadlineDel
        ) {
            Thread.sleep(50)
            rows = db.managedAppDao().getAllOnce()
        }
        org.junit.Assert.assertFalse(rows.any { it.packageName == "whatsapp" })
        org.junit.Assert.assertFalse(rows.any { it.packageName == "nz.co.twodegrees" })
        val flowIds = vm.apps.first().map { it.id }
        org.junit.Assert.assertFalse("whatsapp" in flowIds)
        org.junit.Assert.assertFalse("nz.co.twodegrees" in flowIds)
    }
}
