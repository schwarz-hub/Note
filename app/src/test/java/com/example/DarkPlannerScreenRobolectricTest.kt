package com.example

import androidx.activity.ComponentActivity
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertTextEquals
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onChild
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import com.example.ui.theme.DarkPlannerTheme
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class DarkPlannerScreenRobolectricTest {

    @get:Rule
    val composeTestRule = createAndroidComposeRule<ComponentActivity>()

    @Test
    fun plannerTabsAiCoachSettingsAndEditorsWork() {
        composeTestRule.setContent {
            DarkPlannerTheme {
                DarkPlannerScreen()
            }
        }

        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("top_clock_text").assertIsDisplayed()
        composeTestRule.onNodeWithTag("hamburger_menu_button").assertIsDisplayed()

        // Switch through all 4 tabs: Tasks, Calendar, AI Coach
        composeTestRule.onNodeWithTag("tab_tasks").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("tab_calendar").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("calendar_section").assertIsDisplayed()
        composeTestRule.onNodeWithTag("google_calendar_sync_card").performScrollTo().assertIsDisplayed()
        composeTestRule.onNodeWithTag("google_calendar_sync_button").performScrollTo().assertIsDisplayed()

        composeTestRule.onNodeWithTag("tab_ai").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("ai_coach_section").assertIsDisplayed()
        composeTestRule.onNodeWithTag("ai_chip_daily_plan").performScrollTo().assertIsDisplayed()
        composeTestRule.onNodeWithTag("ai_generate_tasks_button").performScrollTo().assertIsDisplayed()

        // Open hamburger menu -> verify theme, counter, and calculator are collapsed by default, then expand and test
        composeTestRule.onNodeWithTag("hamburger_menu_button").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("theme_accordion_header").assertIsDisplayed()
        composeTestRule.onNodeWithTag("counter_accordion_header").assertIsDisplayed()
        composeTestRule.onNodeWithTag("calculator_accordion_header").assertIsDisplayed()
        composeTestRule.onNodeWithTag("mechanical_counter_display").assertDoesNotExist()
        composeTestRule.onNodeWithTag("calculator_display").assertDoesNotExist()

        composeTestRule.onNodeWithTag("counter_accordion_header").performScrollTo().performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("counter_push_button").performScrollTo().performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("counter_digit_2", useUnmergedTree = true)
            .onChild()
            .assertTextEquals("1")

        composeTestRule.onNodeWithTag("counter_sound_accordion_header").performScrollTo().performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("counter_sound_scifi_05").performScrollTo().performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("counter_selected_sound_text", useUnmergedTree = true)
            .performScrollTo()
            .assertTextEquals("05 · HOLOGRAM ŠTART")

        composeTestRule.onNodeWithTag("calculator_accordion_header").performScrollTo().performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("calc_key_7").performScrollTo().performClick()
        composeTestRule.onNodeWithTag("calc_key_+").performScrollTo().performClick()
        composeTestRule.onNodeWithTag("calc_key_3").performScrollTo().performClick()
        composeTestRule.onNodeWithTag("calc_key_=").performScrollTo().performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("calculator_display").performScrollTo().assertTextEquals("10")

        composeTestRule.onNodeWithTag("theme_accordion_header").performScrollTo().performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("theme_option_carbon_titanium").performScrollTo().performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("close_settings_drawer_button").performScrollTo().performClick()
        composeTestRule.waitForIdle()

        // Notes tab & editor
        composeTestRule.onNodeWithTag("tab_notes").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("planner_add_fab").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("note_editor_view").assertIsDisplayed()
        composeTestRule.onNodeWithTag("editor_back_button").performClick()
        composeTestRule.waitForIdle()

        // Tasks tab & new task dialog
        composeTestRule.onNodeWithTag("tab_tasks").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("planner_add_fab").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("task_dialog_input").assertIsDisplayed()
        composeTestRule.onNodeWithTag("cancel_task_dialog_button").performClick()
        composeTestRule.waitForIdle()
    }
}
