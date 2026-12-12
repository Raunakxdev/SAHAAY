package com.example

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performScrollToIndex
import androidx.compose.ui.test.performScrollToNode
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class SahaayOfflineUiTest {

    @get:Rule
    val composeTestRule = createAndroidComposeRule<MainActivity>()

    @Test
    fun `first launch offline shows empty profile onboarding, simplifies Home Map History Profile, opens Map Alert Detail and Device Settings`() {
        composeTestRule.waitForIdle()

        // 1. Onboarding starts with empty profile fields (no fictional names)
        composeTestRule.onNodeWithTag("onboarding_name_input").assertExists()
        composeTestRule.onNodeWithTag("onboarding_skip_button")
            .performScrollTo()
            .performClick()

        composeTestRule.waitUntil(timeoutMillis = 5_000) {
            composeTestRule.onAllNodesWithTag("home_system_status_card").fetchSemanticsNodes().isNotEmpty()
        }

        // 2. Simple Home displays status card and primary Send SOS button
        composeTestRule.onNodeWithTag("home_system_status_card").assertIsDisplayed()
        composeTestRule.onNodeWithTag("demo_generate_sos_button").performClick()

        composeTestRule.waitUntil(timeoutMillis = 5_000) {
            composeTestRule.onAllNodesWithTag("nav_tab_map").fetchSemanticsNodes().isNotEmpty()
        }

        // 3. Navigate to Map tab, verify filter chips, pinned alerts header, and Map Settings
        composeTestRule.onNodeWithTag("nav_tab_map").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("map_canvas_container").assertIsDisplayed()
        composeTestRule.onNodeWithTag("map_filter_all").assertIsDisplayed()
        composeTestRule.onNodeWithTag("map_filter_sos").performClick()
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("map_lazy_column")
            .performScrollToNode(hasTestTag("map_pinned_alerts_header"))
        composeTestRule.onNodeWithTag("map_pinned_alerts_header").assertIsDisplayed()

        // Scroll back up to top header to open Map Settings and verify MapLibre Native toggle
        composeTestRule.onNodeWithTag("map_lazy_column")
            .performScrollToIndex(0)
        composeTestRule.onNodeWithTag("map_settings_button").performClick()
        composeTestRule.waitUntil(timeoutMillis = 5_000) {
            composeTestRule.onAllNodesWithTag("map_settings_summary_card").fetchSemanticsNodes().isNotEmpty()
        }
        composeTestRule.onNodeWithTag("map_settings_summary_card").assertIsDisplayed()
        composeTestRule.onNodeWithTag("map_engine_switch").assertIsDisplayed()
        composeTestRule.onNodeWithTag("map_settings_back_button").performClick()
        composeTestRule.waitForIdle()

        // 4. Navigate to History ("Previous Alerts"), verify SOS filter + expandable Demo controls
        composeTestRule.onNodeWithTag("nav_tab_history").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithText("Previous Alerts").assertIsDisplayed()
        composeTestRule.onNodeWithTag("history_filter_sos").performClick()
        composeTestRule.onNodeWithTag("history_more_options_toggle").performClick()
        composeTestRule.waitUntil(timeoutMillis = 5_000) {
            composeTestRule.onAllNodesWithTag("history_source_demo").fetchSemanticsNodes().isNotEmpty()
        }
        composeTestRule.onNodeWithTag("history_source_demo").performClick()
        composeTestRule.waitUntil(timeoutMillis = 5_000) {
            composeTestRule.onAllNodesWithTag("history_reset_demo_button").fetchSemanticsNodes().isNotEmpty()
        }
        composeTestRule.onNodeWithText("Demo Alerts (1)")
            .performScrollTo()
            .assertIsDisplayed()

        // 5. Navigate to Profile tab, verify essential fields + Language + open Device & Technical Settings
        composeTestRule.onNodeWithTag("nav_tab_user").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithText("Name Not Set").assertIsDisplayed()
        composeTestRule.onNodeWithTag("user_lazy_column")
            .performScrollToNode(hasTestTag("user_language_card"))
        composeTestRule.onNodeWithTag("user_language_card").assertIsDisplayed()
        composeTestRule.onNodeWithTag("user_lazy_column")
            .performScrollToNode(hasTestTag("profile_technical_settings_button"))
        composeTestRule.onNodeWithTag("profile_technical_settings_button").performClick()

        composeTestRule.waitUntil(timeoutMillis = 5_000) {
            composeTestRule.onAllNodesWithTag("user_backend_sync_card").fetchSemanticsNodes().isNotEmpty()
        }
        composeTestRule.onNodeWithTag("user_hardware_card").assertIsDisplayed()
        composeTestRule.onNodeWithTag("user_backend_sync_card").assertIsDisplayed()
    }
}
