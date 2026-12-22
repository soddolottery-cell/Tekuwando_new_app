package com.example

import com.example.core.calendar.EthiopianCalendarHelper
import com.example.core.i18n.AcademyLanguage
import com.example.core.network.AcademyOpsJsonParsers
import com.example.core.network.StudentSelfRegistrationRequest
import com.example.ui.screens.onboarding.RegistrationCopy
import com.example.ui.screens.onboarding.SelfRegistrationValidation
import com.example.ui.screens.onboarding.StudentSelfRegisterViewModel
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.Calendar
import java.util.TimeZone

class SelfRegistrationValidationTest {

    @Test
    fun `ethiopian phone normalization accepts 09, 07, +251, and bare 9-digit forms`() {
        assertEquals("919110619", SelfRegistrationValidation.normalizeEthiopianLocalDigits("0919110619"))
        assertEquals("919110619", SelfRegistrationValidation.normalizeEthiopianLocalDigits("+251919110619"))
        assertEquals("919110619", SelfRegistrationValidation.normalizeEthiopianLocalDigits("+251 919 110 619"))
        assertEquals("919110619", SelfRegistrationValidation.normalizeEthiopianLocalDigits("919110619"))
        assertEquals("712345678", SelfRegistrationValidation.normalizeEthiopianLocalDigits("0712345678"))
        assertEquals("919 110 619", SelfRegistrationValidation.formatEthiopianLocalDisplay("919110619"))
        assertEquals("+251919110619", SelfRegistrationValidation.toE164("0919110619"))

        assertTrue(SelfRegistrationValidation.isValidEthiopianLocalPhone("919110619"))
        assertTrue(SelfRegistrationValidation.isValidEthiopianLocalPhone("712345678"))
        assertFalse(SelfRegistrationValidation.isValidEthiopianLocalPhone("812345678"))
        assertFalse(SelfRegistrationValidation.isValidEthiopianLocalPhone("91911061"))
    }

    @Test
    fun `ethiopian calendar converts 1997-04-04 and Miyazia 27 1989 EC accurately`() {
        val eth = EthiopianCalendarHelper.gregorianToEthiopian(1997, 4, 4)
        assertEquals(Triple(1989, 7, 26), eth) // Megabit 26, 1989 E.C.
        val roundTrip = EthiopianCalendarHelper.ethiopianToGregorian(eth.first, eth.second, eth.third)
        assertEquals(Triple(1997, 4, 4), roundTrip)

        // Miyazia 27, 1989 E.C. (month 8, day 27) -> May 5, 1997
        assertEquals(Triple(1997, 5, 5), EthiopianCalendarHelper.ethiopianToGregorian(1989, 8, 27))

        val dual = EthiopianCalendarHelper.formatDualDate("1997-04-04")
        assertNotNull(dual)
        assertEquals("Apr 4, 1997", dual?.first)
        assertEquals("Megabit 26, 1989 E.C.", dual?.second)
    }

    @Test
    fun `age calculation distinguishes Ambisa adult from age-12 minor`() {
        val refMillis = Calendar.getInstance(TimeZone.getTimeZone("Africa/Addis_Ababa")).apply {
            clear()
            set(2026, Calendar.DECEMBER, 21, 12, 0, 0)
        }.timeInMillis

        val adultAge = SelfRegistrationValidation.computeAgeYears("1997-04-04", refMillis)
        assertEquals(29, adultAge)

        val minorAge = SelfRegistrationValidation.computeAgeYears("2014-05-10", refMillis)
        assertEquals(12, minorAge)

        assertTrue(SelfRegistrationValidation.isFutureIsoDate("2028-01-01", refMillis))
        assertFalse(SelfRegistrationValidation.isFutureIsoDate("1997-04-04", refMillis))
    }

    @Test
    fun `weight validation allows blank optional and enforces 6 to 250 kg`() {
        assertTrue(SelfRegistrationValidation.isValidWeightKg(""))
        assertTrue(SelfRegistrationValidation.isValidWeightKg("62"))
        assertTrue(SelfRegistrationValidation.isValidWeightKg("51.5"))
        assertTrue(SelfRegistrationValidation.isValidWeightKg("6"))
        assertTrue(SelfRegistrationValidation.isValidWeightKg("250"))
        assertFalse(SelfRegistrationValidation.isValidWeightKg("5.5"))
        assertFalse(SelfRegistrationValidation.isValidWeightKg("251"))
        assertFalse(SelfRegistrationValidation.isValidWeightKg("abc"))
    }

    @Test
    fun `step 3 rejects emergency phone identical to applicant phone and enforces guardian for minors`() {
        val repo = ExpansionFakeRepository()
        val copy = RegistrationCopy.of(AcademyLanguage.EN)
        val vm = StudentSelfRegisterViewModel(repo)

        vm.onFirstNameChange("ambisa")
        vm.onFatherNameChange("girma")
        vm.onGrandfatherNameChange("ejita")
        vm.onDateOfBirthChange("1997-04-04")
        vm.onGenderChange("MALE")
        assertTrue(vm.onContinue(copy))
        assertEquals("Ambisa Girma Ejita", vm.uiState.value.fullName)
        assertFalse(vm.uiState.value.isMinor)

        vm.onPhoneDigitsChange("0919110619")
        assertTrue(vm.onContinue(copy))

        vm.onEmergencyContactChange("Girma Ejita")
        vm.onEmergencyRelationshipChange("Parent")
        vm.onEmergencyPhoneDigitsChange("0919110619")
        assertFalse(vm.onContinue(copy))
        assertEquals(copy.errEmergencyPhoneSame, vm.uiState.value.fieldErrors.emergencyPhone)

        // Switching to age-12 minor enables guardian requirement
        vm.onDateOfBirthChange("2014-05-10")
        assertTrue(vm.uiState.value.isMinor)
        vm.onEmergencyPhoneDigitsChange("0912345678")
        val minorErrors = vm.validateStep(3, copy)
        assertNotNull(minorErrors.guardianName)
        assertNotNull(minorErrors.guardianPhone)
        assertNotNull(minorErrors.guardianConsent)
        assertNull(minorErrors.emergencyPhone)
    }

    @Test
    fun `registration review validates PIN length and confirmation`() {
        val vm = StudentSelfRegisterViewModel(ExpansionFakeRepository())
        val copy = RegistrationCopy.of(AcademyLanguage.EN)
        vm.onPinChange("1234"); vm.onConfirmPinChange("1234")
        assertNotNull(vm.validateStep(4, copy).pin)
        vm.onPinChange("123456"); vm.onConfirmPinChange("654321")
        assertNotNull(vm.validateStep(4, copy).confirmPin)
        vm.onConfirmPinChange("123456")
        assertNull(vm.validateStep(4, copy).pin)
        assertNull(vm.validateStep(4, copy).confirmPin)
    }

    @Test
    fun `registration JSON sends the student's PIN in the backend password field`() {
        val request = StudentSelfRegistrationRequest(
            fullName = "Test Applicant",
            phone = "+251911000000",
            dateOfBirth = "2000-01-01",
            gender = "MALE",
            emergencyContact = "Test Contact",
            emergencyPhone = "+251922000000",
            password = "482691"
        )

        val payload = AcademyOpsJsonParsers.buildStudentSelfRegistrationJson(request)
        // Inspect the serialized JSON as text: Android's org.json implementation is
        // not available in the local JVM test runtime.
        assertTrue(payload.contains("\"password\":\"482691\""))
        assertTrue(payload.contains("\"phone\":\"+251911000000\""))
        assertTrue(payload.contains("\"fullName\":\"Test Applicant\""))
    }

    @Test
    fun `capitalizeWords preserves Amharic script and capitalizes Latin names`() {
        assertEquals("Ambisa Girma", SelfRegistrationValidation.capitalizeWords("ambisa girma"))
        assertEquals("አምቢሳ ግርማ", SelfRegistrationValidation.capitalizeWords("አምቢሳ ግርማ"))
        assertEquals("AG", SelfRegistrationValidation.buildInitials("ambisa", "girma"))
    }
}
