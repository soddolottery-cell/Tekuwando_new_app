package com.example

import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.unit.Density
import com.example.core.i18n.AcademyLanguage
import com.example.ui.components.CoachCard
import com.example.ui.components.GlowButton
import com.example.ui.components.MidnightLanguageSheet
import com.example.ui.screens.student.MeetYourCoachScreen
import com.example.ui.theme.BirukTaekwondoTheme
import com.example.ui.theme.MidnightPalette
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
class MidnightDojangExperienceTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    @Test
    @Config(sdk = [36], qualifiers = "w360dp-h640dp")
    fun `glow button renders and responds cleanly on narrow 360dp screen`() {
        var clicked = 0
        composeTestRule.setContent {
            BirukTaekwondoTheme(darkTheme = true) {
                GlowButton(
                    label = "Next",
                    palette = MidnightPalette.Dark,
                    reducedEffects = false,
                    showArrow = true,
                    onClick = { clicked++ }
                )
            }
        }
        composeTestRule.onNodeWithText("Next").assertIsDisplayed().performClick()
        assertEquals(1, clicked)
    }

    @Test
    @Config(sdk = [36], qualifiers = "w360dp-h780dp")
    fun `coach card invokes Read more and opens meet your coach content`() {
        var opened = false
        composeTestRule.setContent {
            BirukTaekwondoTheme(darkTheme = true) {
                CoachCard(
                    onReadMore = { opened = true },
                    palette = MidnightPalette.Dark
                )
            }
        }
        composeTestRule.onNodeWithText("From your coach").assertIsDisplayed()
        composeTestRule.onNodeWithText("Read more").assertIsDisplayed().performClick()
        assertTrue(opened)
    }

    @Test
    @Config(sdk = [36], qualifiers = "w411dp-h891dp")
    fun `meet your coach shows honest empty achievements note and telegram cta`() {
        var backed = false
        composeTestRule.setContent {
            BirukTaekwondoTheme(darkTheme = true) {
                CompositionLocalProvider(LocalDensity provides Density(density = 1f, fontScale = 1.3f)) {
                    MeetYourCoachScreen(
                        onBack = { backed = true }
                    )
                }
            }
        }
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("meet_your_coach_screen").assertIsDisplayed()
        composeTestRule.onNodeWithText("Achievements").assertIsDisplayed()
        composeTestRule.onNodeWithText("Message on Telegram").assertIsDisplayed()
        composeTestRule.onNodeWithTag("coach_back_button").performClick()
        assertTrue(backed)
    }

    @Test
    @Config(sdk = [36], qualifiers = "w360dp-h780dp")
    fun `midnight language sheet lists native plus english labels`() {
        var picked: AcademyLanguage? = null
        composeTestRule.setContent {
            BirukTaekwondoTheme(darkTheme = true) {
                MidnightLanguageSheet(
                    selectedLanguage = AcademyLanguage.EN,
                    title = "Language",
                    palette = MidnightPalette.Dark,
                    onSelect = { picked = it },
                    onDismiss = {}
                )
            }
        }
        composeTestRule.onNodeWithText("አማርኛ · Amharic").assertIsDisplayed().performClick()
        assertEquals(AcademyLanguage.AM, picked)
    }
}
