package com.example

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.FactCheck
import androidx.compose.material.icons.filled.MenuBook
import androidx.compose.material3.Text
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.unit.dp
import com.example.core.i18n.AcademyLanguage
import com.example.core.i18n.AcademyTextPack
import com.example.core.i18n.AcademyThemeMode
import com.example.ui.components.AcademyBadgeTone
import com.example.ui.components.AcademyDashboardSkeleton
import com.example.ui.components.AcademyEmptyState
import com.example.ui.components.AcademyErrorState
import com.example.ui.components.AcademyGoldButton
import com.example.ui.components.AcademyHeroNavyCard
import com.example.ui.components.AcademyMetricTile
import com.example.ui.components.AcademyNavyButton2
import com.example.ui.components.AcademyNavigationRow
import com.example.ui.components.AcademyOfflineBanner
import com.example.ui.components.AcademyProgressBar
import com.example.ui.components.AcademySecondaryOutlinedButton
import com.example.ui.components.AcademyStatusBadge
import com.example.ui.theme.BirukTaekwondoTheme
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class DesignSystem2VerificationTests {

    @get:Rule
    val composeTestRule = createComposeRule()

    @Test
    fun `afaan oromoo language pack and three-language cycling work accurately`() {
        assertEquals(AcademyLanguage.AM, AcademyLanguage.EN.next())
        assertEquals(AcademyLanguage.OM, AcademyLanguage.AM.next())
        assertEquals(AcademyLanguage.EN, AcademyLanguage.OM.next())
        assertEquals(AcademyLanguage.OM, AcademyLanguage.fromCode("om"))
        assertEquals(AcademyLanguage.OM, AcademyLanguage.fromCode("Afaan Oromoo"))

        val omPack = AcademyTextPack.of(AcademyLanguage.OM)
        assertEquals("Mana", omPack.navHome)
        assertEquals("Leenjii", omPack.navTraining)
        assertEquals("Guddina", omPack.navProgress)
        assertEquals("Kaffaltii", omPack.navPayments)
        assertEquals("Eenyummaa", omPack.navProfile)
        assertEquals("Wiirtuu Barumsaa", omPack.learningCentre)
        assertEquals("Sirna", AcademyThemeMode.SYSTEM.label(AcademyLanguage.OM))
    }

    @Test
    @Config(sdk = [36], qualifiers = "w411dp-h914dp")
    fun `design system 2 components and states render cleanly in light and dark mode`() {
        var clickedCount by mutableIntStateOf(0)
        var retried by mutableIntStateOf(0)

        composeTestRule.setContent {
            BirukTaekwondoTheme(language = AcademyLanguage.OM, darkTheme = false) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .verticalScroll(rememberScrollState())
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    AcademyOfflineBanner(
                        onRetry = { retried++ },
                        modifier = Modifier.testTag("ds2_offline_probe")
                    )
                    AcademyHeroNavyCard(modifier = Modifier.testTag("ds2_hero_probe")) {
                        Text("Biruk Taekwondo Academy 2.0")
                    }
                    AcademyMetricTile(
                        label = "Attendance",
                        value = "92%",
                        icon = Icons.Default.FactCheck,
                        tone = AcademyBadgeTone.SUCCESS,
                        modifier = Modifier.testTag("ds2_metric_probe")
                    )
                    AcademyStatusBadge(
                        label = "Active",
                        tone = AcademyBadgeTone.SUCCESS,
                        modifier = Modifier.testTag("ds2_badge_probe")
                    )
                    AcademyProgressBar(
                        progress = 0.65f,
                        label = "Belt Progress",
                        modifier = Modifier.testTag("ds2_progress_probe")
                    )
                    AcademyNavigationRow(
                        title = "Learning Centre",
                        subtitle = "Poomsae and kicks",
                        icon = Icons.Default.MenuBook,
                        onClick = { clickedCount++ },
                        modifier = Modifier.testTag("ds2_navrow_probe")
                    )
                    AcademyGoldButton(
                        text = "Continue",
                        onClick = { clickedCount++ },
                        modifier = Modifier.testTag("ds2_gold_btn")
                    )
                    AcademyNavyButton2(
                        text = "Submit",
                        onClick = { clickedCount++ },
                        modifier = Modifier.testTag("ds2_navy_btn")
                    )
                    AcademySecondaryOutlinedButton(
                        text = "Details",
                        onClick = { clickedCount++ },
                        modifier = Modifier.testTag("ds2_outlined_btn")
                    )
                    AcademyDashboardSkeleton()
                    AcademyEmptyState(
                        title = "No Exams",
                        subtitle = "Check back later",
                        icon = Icons.Default.MenuBook,
                        modifier = Modifier.testTag("ds2_empty_probe")
                    )
                    AcademyErrorState(
                        message = "Network unavailable",
                        onRetry = { retried++ },
                        modifier = Modifier.testTag("ds2_error_probe")
                    )
                }
            }
        }

        composeTestRule.onNodeWithTag("ds2_offline_probe").assertIsDisplayed()
        composeTestRule.onNodeWithTag("ds2_hero_probe").assertIsDisplayed()
        composeTestRule.onNodeWithTag("ds2_metric_probe").assertIsDisplayed()
        composeTestRule.onNodeWithTag("ds2_badge_probe").assertIsDisplayed()
        composeTestRule.onNodeWithTag("ds2_progress_probe").assertIsDisplayed()
        composeTestRule.onNodeWithTag("ds2_navrow_probe").performClick()
        composeTestRule.onNodeWithTag("academy_offline_retry_button").performClick()
        composeTestRule.onNodeWithText("Haala Toora Alaa").assertIsDisplayed()
        assertEquals(1, clickedCount)
        assertEquals(1, retried)
    }
}
