package com.example

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import com.example.ui.components.TaekwondoBeltAchievementCard
import com.example.ui.components.resolveTaekwondoBeltPalette
import com.example.ui.theme.BirukTaekwondoTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class TaekwondoBeltShowcaseTests {

    @get:Rule
    val composeTestRule = createComposeRule()

    @Test
    fun `palette resolves solid, split, poom, striped, and dan black belts`() {
        val white = resolveTaekwondoBeltPalette("White Belt")
        assertFalse(white.isSplit)
        assertFalse(white.isBlackBelt)
        assertEquals(0, white.danBars)

        val split = resolveTaekwondoBeltPalette("Yellow-Green Belt")
        assertTrue(split.isSplit)
        assertFalse(split.isBlackBelt)

        val poom = resolveTaekwondoBeltPalette("Red-Black Poom")
        assertTrue(poom.isSplit)
        assertFalse(poom.isBlackBelt)

        val striped = resolveTaekwondoBeltPalette("Yellow Stripe Belt")
        assertNotNull(striped.tipStripeColor)

        val dan1 = resolveTaekwondoBeltPalette("1st Dan Black Belt")
        assertTrue(dan1.isBlackBelt)
        assertEquals(1, dan1.danBars)

        val dan3 = resolveTaekwondoBeltPalette("3rd Dan Black Belt")
        assertTrue(dan3.isBlackBelt)
        assertEquals(3, dan3.danBars)
    }

    @Test
    @Config(sdk = [36], qualifiers = "w411dp-h914dp")
    fun `achievement card displays real belt details and triggers journey action`() {
        var clicked = false
        composeTestRule.setContent {
            BirukTaekwondoTheme {
                TaekwondoBeltAchievementCard(
                    currentBelt = "Green-Blue Belt",
                    rankIndex = 4,
                    totalRanks = 12,
                    nextBelt = "Blue Belt",
                    completedExamsCount = 2,
                    showViewJourneyAction = true,
                    onViewJourney = { clicked = true }
                )
            }
        }
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithContentDescription("Green-Blue Belt Taekwondo belt illustration")
            .assertIsDisplayed()
        composeTestRule.onNodeWithText("Green-Blue Belt").assertIsDisplayed()
        composeTestRule.onNodeWithText("RANK 5 / 12").assertIsDisplayed()
        composeTestRule.onNodeWithText("Next: Blue Belt").assertIsDisplayed()
        composeTestRule.onNodeWithText("5 of 12 ranks").assertIsDisplayed()
        composeTestRule.onNodeWithText("2 exams passed").assertIsDisplayed()
        composeTestRule.onNodeWithTag("view_belt_journey_button").assertIsDisplayed().performClick()
        assertTrue(clicked)
    }

    @Test
    @Config(sdk = [36], qualifiers = "w411dp-h914dp")
    fun `highest rank hides fake next belt and hides journey button when disabled`() {
        composeTestRule.setContent {
            BirukTaekwondoTheme {
                TaekwondoBeltAchievementCard(
                    currentBelt = "3rd Dan Black Belt",
                    rankIndex = 11,
                    totalRanks = 12,
                    nextBelt = null,
                    lastPromotionDate = "2026-08-15T00:00:00Z",
                    completedExamsCount = 0,
                    showViewJourneyAction = false
                )
            }
        }
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithText("3rd Dan Black Belt").assertIsDisplayed()
        composeTestRule.onNodeWithText("Highest academy rank").assertIsDisplayed()
        composeTestRule.onNodeWithText("Promoted Aug 2026").assertIsDisplayed()
        composeTestRule.onNodeWithTag("view_belt_journey_button").assertDoesNotExist()
    }

    @Test
    @Config(sdk = [36], qualifiers = "w411dp-h914dp")
    fun `compact home belt card shows single rank indicator journey track and triggers journey link`() {
        var clicked = false
        composeTestRule.setContent {
            BirukTaekwondoTheme {
                TaekwondoBeltAchievementCard(
                    currentBelt = "Green-Blue Belt",
                    rankIndex = 4,
                    totalRanks = 12,
                    nextBelt = "Blue Belt",
                    showViewJourneyAction = true,
                    compactHomeLayout = true,
                    onViewJourney = { clicked = true }
                )
            }
        }
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithText("My belt").assertIsDisplayed()
        composeTestRule.onNodeWithText("Rank 5 / 12").assertIsDisplayed()
        composeTestRule.onNodeWithText("Green-Blue Belt").assertIsDisplayed()
        composeTestRule.onNodeWithText("Belt journey").assertIsDisplayed()
        composeTestRule.onNodeWithText("Next: Blue Belt").assertIsDisplayed()
        composeTestRule.onNodeWithTag("view_belt_journey_button").assertIsDisplayed().performClick()
        assertTrue(clicked)
    }
}
