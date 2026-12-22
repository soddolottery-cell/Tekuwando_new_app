package com.example

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import com.example.core.network.BillingCycleStatus
import com.example.core.network.CurrentPeriodFeeState
import com.example.core.network.EthiopianCalendarInfo
import com.example.core.network.PaymentSubmission
import com.example.core.network.SubmissionStatus
import com.example.ui.screens.student.BeltHeroCard
import com.example.ui.screens.student.EtbFormatter
import com.example.ui.screens.student.EthiopianDateFormatter
import com.example.ui.screens.student.PaymentState
import com.example.ui.screens.student.PaymentStatusPanel
import com.example.ui.screens.student.ReferenceFormatter
import com.example.ui.screens.student.rememberDojoProfileColors
import com.example.ui.screens.student.resolveDojoBeltAccent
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
class ProgressAndPaymentsRedesignTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    @Test
    fun etbFormatter_formatsWholeAndDecimalAndSummary() {
        assertEquals("200 ETB", EtbFormatter.format(200.0))
        assertEquals("1,250 ETB", EtbFormatter.format(1250.0))
        assertEquals("200.50 ETB", EtbFormatter.format(200.5))
        assertEquals("400", EtbFormatter.formatPlain(400.0))
        assertEquals("400 of 400 ETB paid so far", EtbFormatter.formatProgressSummary(400.0, 400.0))
    }

    @Test
    fun referenceFormatter_normalizesGroupsAndPicksBest() {
        assertEquals("4D3EFFCD", ReferenceFormatter.normalize("#4d3e ffcd"))
        assertEquals("4D3E FFCD", ReferenceFormatter.formatGrouped("#4D3EFFCD"))
        assertTrue(ReferenceFormatter.isValid("#4D3EFFCD"))
        assertFalse(ReferenceFormatter.isValid("AB12"))
        assertEquals("4D3EFFCD", ReferenceFormatter.pickBest("#4D3EFFCD", "sub-999999999"))
        assertEquals("SUB-1234", ReferenceFormatter.pickBest("", "sub-1234567890123"))
    }

    @Test
    fun ethiopianDateFormatter_formatsDatesAndTimesWithoutRawIso() {
        val pairEth = EthiopianDateFormatter.formatDatePair("2026-12-17T20:35:00+03:00", useEthiopian = true)
        assertNotNull(pairEth)
        assertEquals("Tahsas 8, 2019 E.C.", pairEth!!.first)
        assertEquals("Dec 17, 2026", pairEth.second)

        val dateTime = EthiopianDateFormatter.formatDateTime("2026-12-17T20:35:00+03:00", useEthiopian = true)
        assertNotNull(dateTime)
        assertTrue(dateTime!!.first.contains("Tahsas 8, 2019 E.C."))
        assertTrue(dateTime.first.contains("8:35 PM"))
        assertFalse(dateTime.first.contains("2026-12-17"))

        val pairGreg = EthiopianDateFormatter.formatDatePair("2026-12-17T20:35:00+03:00", useEthiopian = false)
        assertEquals("Dec 17, 2026", pairGreg!!.first)
        assertEquals("Tahsas 8, 2019 E.C.", pairGreg.second)
    }

    @Test
    fun ethiopianDateFormatter_extractsMethodAndMasksName() {
        val sub = PaymentSubmission(
            id = "sub-1",
            studentId = "10001",
            studentName = "Ambisa Girma Ejita",
            amount = 200.0,
            currency = "ETB",
            bankReference = "4D3EFFCD",
            notes = "Paid via Telebirr",
            status = SubmissionStatus.APPROVED,
            submittedAt = "2026-12-17T20:35:00+03:00"
        )
        assertEquals("Telebirr", EthiopianDateFormatter.extractPaymentMethod(sub))
        assertEquals("Hana B.", EthiopianDateFormatter.maskStudentName("Hana Bekele"))
        assertEquals("Ambisa G.", EthiopianDateFormatter.maskStudentName("Ambisa Girma Ejita"))
        assertEquals("Student", EthiopianDateFormatter.maskStudentName("   "))
    }

    @Test
    fun resolvePaymentState_coversAllSixStates() {
        val day8 = EthiopianCalendarInfo(year = 2019, month = 4, day = 8, formattedDate = "Tahsas 8, 2019 E.C.")
        val day13 = EthiopianCalendarInfo(year = 2019, month = 4, day = 13, formattedDate = "Tahsas 13, 2019 E.C.")
        val rejected = PaymentSubmission(id = "r1", status = SubmissionStatus.REJECTED)

        fun cycle(fee: Double?, status: BillingCycleStatus, locked: Boolean = false) = CurrentPeriodFeeState(
            periodLabel = "Tahsas 2019 E.C.",
            ethiopianMonth = 4,
            ethiopianYear = 2019,
            feeAmount = fee,
            status = status,
            isPaymentLocked = locked,
            statusMessage = ""
        )

        assertEquals(
            PaymentState.PAID,
            EthiopianDateFormatter.resolvePaymentState(cycle(200.0, BillingCycleStatus.PAID, locked = true), null, day13)
        )
        assertEquals(
            PaymentState.UNDER_REVIEW,
            EthiopianDateFormatter.resolvePaymentState(cycle(200.0, BillingCycleStatus.PENDING, locked = true), null, day13)
        )
        assertEquals(
            PaymentState.REJECTED,
            EthiopianDateFormatter.resolvePaymentState(cycle(200.0, BillingCycleStatus.UNPAID), rejected, day8)
        )
        assertEquals(
            PaymentState.DUE,
            EthiopianDateFormatter.resolvePaymentState(cycle(200.0, BillingCycleStatus.UNPAID), null, day8)
        )
        assertEquals(
            PaymentState.OVERDUE,
            EthiopianDateFormatter.resolvePaymentState(cycle(200.0, BillingCycleStatus.UNPAID), null, day13)
        )
        assertEquals(
            PaymentState.NO_FEE,
            EthiopianDateFormatter.resolvePaymentState(cycle(0.0, BillingCycleStatus.UNPAID), null, day8)
        )
    }

    @Test
    fun paymentStatusPanel_paidStateRendersSingleStatusAmountAndGroupedReference() {
        val paidSub = PaymentSubmission(
            id = "sub-1",
            studentId = "10001",
            studentName = "Ambisa Girma Ejita",
            amount = 200.0,
            currency = "ETB",
            bankReference = "#4D3EFFCD",
            notes = "Telebirr transfer",
            ethiopianMonth = 4,
            ethiopianYear = 2019,
            status = SubmissionStatus.APPROVED,
            submittedAt = "2026-12-17T20:35:00+03:00",
            reviewedAt = "2026-12-17T20:35:00+03:00"
        )

        composeTestRule.setContent {
            BirukTaekwondoTheme(darkTheme = false) {
                val colors = rememberDojoProfileColors()
                PaymentStatusPanel(
                    paymentState = PaymentState.PAID,
                    periodMonthName = "Tahsas",
                    periodYear = 2019,
                    feeAmount = 200.0,
                    currency = "ETB",
                    dueHint = null,
                    overdueDays = 0,
                    matchingSubmission = paidSub,
                    rejectedSubmission = null,
                    useEthiopianCalendar = true,
                    colors = colors,
                    onPayNow = {},
                    onViewReceipt = {},
                    onCopyReference = {},
                    onShareReceipt = {}
                )
            }
        }
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("student_fee_paid_lock_banner").assertIsDisplayed()
        composeTestRule.onNodeWithText("Tahsas is paid").assertIsDisplayed()
        composeTestRule.onNodeWithText("200 ETB").assertIsDisplayed()
        composeTestRule.onNodeWithText("Reference 4D3E FFCD").assertIsDisplayed()
        composeTestRule.onNodeWithTag("student_fee_view_receipt_button").assertIsDisplayed()
    }

    @Test
    fun beltHeroCard_rendersWhiteBeltRankOnceAndProgressTowardNext() {
        composeTestRule.setContent {
            BirukTaekwondoTheme(darkTheme = false) {
                val colors = rememberDojoProfileColors()
                val accent = resolveDojoBeltAccent("White Belt", isDark = false)
                BeltHeroCard(
                    currentBelt = "White Belt",
                    rankIndex = 0,
                    totalRanks = 12,
                    nextBelt = "Yellow Belt",
                    beltAccent = accent,
                    colors = colors,
                    onOpenProgressInfo = {}
                )
            }
        }
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("student_belt_current_card").assertIsDisplayed()
        composeTestRule.onNodeWithText("White belt").assertIsDisplayed()
        composeTestRule.onNodeWithText("Next: Yellow belt").assertIsDisplayed()
        composeTestRule.onNodeWithText("Rank 1 of 12").assertIsDisplayed()
        composeTestRule.onNodeWithText("8% toward Yellow belt").assertIsDisplayed()
    }
}
