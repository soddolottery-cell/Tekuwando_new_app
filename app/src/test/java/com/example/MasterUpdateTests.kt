package com.example

import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertTextContains
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.performTextClearance
import androidx.compose.ui.test.performTextInput
import com.example.core.auth.SessionManager
import com.example.core.auth.TokenStorage
import com.example.core.importexport.BulkImportRowStatus
import com.example.core.importexport.BulkRegistrationState
import com.example.core.importexport.BulkStudentSpreadsheet
import com.example.core.network.AcademyBankAccountRequest
import com.example.core.network.AcademyRole
import com.example.core.network.AdminSession
import com.example.core.network.ApiConfig
import com.example.core.network.AuthInterceptor
import com.example.core.network.BankAccountItem
import com.example.core.network.BirukApiService
import com.example.core.network.RolePermissions
import com.example.core.network.Student
import com.example.core.network.StudentStatus
import com.example.data.BirukAcademyRepository
import com.example.ui.screens.admin.banks.AdminBankAccountsScreen
import com.example.ui.screens.admin.banks.AdminBankAccountsViewModel
import com.example.ui.screens.profile.StudentProfileScreen
import com.example.ui.screens.profile.StudentProfileViewModel
import com.example.ui.screens.register.BulkImportStudentsScreen
import com.example.ui.screens.register.BulkImportViewModel
import com.example.ui.screens.student.AcademyBankTransferCard
import com.example.ui.theme.BirukTaekwondoTheme
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.test.runTest
import okhttp3.Interceptor
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Protocol
import okhttp3.Request
import okhttp3.Response
import okhttp3.ResponseBody.Companion.toResponseBody
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.shadows.ShadowLooper
import java.io.ByteArrayOutputStream
import java.io.IOException
import java.nio.charset.StandardCharsets
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class MasterUpdateTests {

    @get:Rule
    val composeTestRule = createComposeRule()

    private fun awaitCondition(reason: String, condition: () -> Boolean) {
        val deadline = System.currentTimeMillis() + 6_000L
        while (!condition()) {
            if (System.currentTimeMillis() >= deadline) {
                throw AssertionError("Timed out waiting for: $reason")
            }
            ShadowLooper.idleMainLooper()
            composeTestRule.waitForIdle()
            Thread.sleep(10)
        }
        composeTestRule.waitForIdle()
    }

    @Test
    fun `bulk csv and xlsx templates are header only and parse real xlsx shared strings and serial dates`() {
        val csvTemplate = String(BulkStudentSpreadsheet.generateCsvTemplate(), StandardCharsets.UTF_8)
        assertTrue(csvTemplate.contains("Full Name,Phone Number,Date of Birth (YYYY-MM-DD)"))
        // Header-only template has no fake student rows
        val csvTemplateParse = BulkStudentSpreadsheet.parseSpreadsheet(
            fileName = "biruk_student_import_template.csv",
            bytes = BulkStudentSpreadsheet.generateCsvTemplate()
        )
        assertEquals(0, csvTemplateParse.rows.size)

        val xlsxTemplateBytes = BulkStudentSpreadsheet.generateXlsxTemplate()
        val xlsxTemplateParse = BulkStudentSpreadsheet.parseSpreadsheet(
            fileName = "biruk_student_import_template.xlsx",
            bytes = xlsxTemplateBytes
        )
        assertEquals("XLSX", xlsxTemplateParse.formatLabel)
        assertEquals(0, xlsxTemplateParse.rows.size)

        // Build real .xlsx workbook with sharedStrings + Excel serial date (39582 -> 2008-05-14)
        val populatedXlsx = buildSampleXlsxBytes()
        val existingDirectory = listOf(
            Student(studentId = "10001", fullName = "Existing Student", phone = "+251911223344")
        )
        val parsed = BulkStudentSpreadsheet.parseSpreadsheet(
            fileName = "new_batch.xlsx",
            bytes = populatedXlsx,
            existingStudents = existingDirectory
        )
        assertEquals("XLSX", parsed.formatLabel)
        assertEquals(3, parsed.rows.size)

        // Row 2: Valid (DOB serial 39582 -> 2008-05-14)
        assertEquals(BulkImportRowStatus.VALID, parsed.rows[0].status)
        assertEquals("Sara Tadesse", parsed.rows[0].fullName)
        assertEquals("2008-05-14", parsed.rows[0].dateOfBirth)
        assertEquals("FEMALE", parsed.rows[0].gender)

        // Row 3: Duplicate phone against existing directory (+251 911 223 344 == 0911223344)
        assertEquals(BulkImportRowStatus.ALREADY_REGISTERED, parsed.rows[1].status)
        assertTrue(parsed.rows[1].validationErrors.any { it.contains("10001") })

        // Row 4: Intra-file duplicate of Sara (251922334455 == 0922334455) + invalid DOB
        assertEquals(BulkImportRowStatus.DUPLICATE_IN_FILE, parsed.rows[2].status)
        assertTrue(parsed.rows[2].validationErrors.any { it.contains("Duplicate phone") })
    }

    @Test
    fun `bulk import supports inline editing confirmation dialog and safe retry after network interruption`() = runTest {
        val storage = MasterTestTokenStorage()
        val sessionManager = SessionManager(storage)
        sessionManager.onLoginSuccess(
            AdminSession(token = "adm-jwt", email = "admin@biruk.org", displayName = "Admin", role = "ADMIN")
        )

        var failSecondRequestWithNetwork = true
        val registeredPhones = mutableListOf<String>()
        var nextId = 10050

        val repo = buildMockRepository(sessionManager) { req ->
            val path = req.url.encodedPath
            when {
                req.method == "GET" && path.endsWith("/students") -> okJson(
                    req,
                    """{"students":[{"studentId":"10001","fullName":"Ambesa Girma","phone":"+251911000001"}],"total":1,"page":1,"limit":100,"totalPages":1}"""
                )
                req.method == "POST" && path.endsWith("/students") -> {
                    val buf = okio.Buffer()
                    req.body?.writeTo(buf)
                    val json = org.json.JSONObject(buf.readUtf8())
                    val fullName = json.getString("fullName")
                    val phone = json.getString("phone")
                    if (failSecondRequestWithNetwork && registeredPhones.size == 1) {
                        throw IOException("Simulated network drop")
                    }
                    registeredPhones += phone
                    nextId += 1
                    okJson(
                        req,
                        """{"student":{"studentId":"$nextId","fullName":"$fullName","phone":"$phone","status":"active"}}"""
                    )
                }
                else -> okJson(req, """{}""")
            }
        }

        val vm = BulkImportViewModel(repo, RolePermissions.forRole(AcademyRole.ADMIN))
        awaitCondition("directory loaded") { !vm.uiState.value.isLoadingDirectory && vm.uiState.value.directoryCount == 1 }

        val csv = """
            Full Name,Phone Number,Date of Birth (YYYY-MM-DD),Gender (MALE/FEMALE),Emergency Contact Name,Emergency Contact Phone,Notes
            Hanna Kebede,0911556677,2009-04-12,FEMALE,Kebede T,0911889900,Beginner
            Dawit Tesfaye,0911000001,2008-06-20,MALE,Tesfaye A,0911998877,Duplicate directory phone
        """.trimIndent().toByteArray(StandardCharsets.UTF_8)

        vm.loadSpreadsheet("batch.csv", csv)
        awaitCondition("csv loaded") { vm.uiState.value.rows.size == 2 }
        assertEquals(1, vm.uiState.value.validCount)
        assertEquals(1, vm.uiState.value.duplicateCount)

        composeTestRule.setContent {
            BirukTaekwondoTheme {
                BulkImportStudentsScreen(viewModel = vm, onBack = {})
            }
        }
        composeTestRule.waitForIdle()

        // Edit row 3 inline to fix duplicate phone -> both become valid!
        composeTestRule.onNodeWithTag("bulk_import_lazy_list").performScrollToNode(hasTestTag("bulk_row_card_3"))
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("bulk_edit_row_3").performScrollTo().performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("bulk_edit_dialog").assertIsDisplayed()
        composeTestRule.onNodeWithTag("bulk_edit_phone").performTextClearance()
        composeTestRule.onNodeWithTag("bulk_edit_phone").performTextInput("0912778899")
        composeTestRule.onNodeWithTag("bulk_edit_save_button").performClick()
        composeTestRule.waitForIdle()

        assertEquals(2, vm.uiState.value.validCount)
        assertEquals(0, vm.uiState.value.duplicateCount)

        // Start import -> requires confirmation dialog first
        composeTestRule.onNodeWithTag("bulk_import_lazy_list").performScrollToNode(hasTestTag("bulk_start_import_button"))
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("bulk_start_import_button").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("bulk_confirm_import_dialog").assertIsDisplayed()
        composeTestRule.onNodeWithTag("bulk_confirm_import_button").performClick()

        // Row 2 succeeds (10051), Row 3 drops with network interruption
        awaitCondition("first batch paused on network drop") {
            !vm.uiState.value.isImporting && vm.uiState.value.importInterruptedByNetwork
        }
        assertEquals(1, vm.uiState.value.succeededCount)
        assertEquals(1, vm.uiState.value.failedCount)
        assertEquals(listOf("0911556677"), registeredPhones)

        // Retry remaining after restoring network -> registers ONLY Row 3, never duplicates Row 2
        failSecondRequestWithNetwork = false
        composeTestRule.onNodeWithTag("bulk_import_lazy_list").performScrollToNode(hasTestTag("bulk_retry_remaining_button"))
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("bulk_retry_remaining_button").performClick()
        awaitCondition("retry finished") {
            !vm.uiState.value.isImporting && vm.uiState.value.succeededCount == 2
        }
        assertEquals(listOf("0911556677", "0912778899"), registeredPhones)
        assertEquals("10051", vm.uiState.value.rows[0].createdStudentId)
        assertEquals("10052", vm.uiState.value.rows[1].createdStudentId)
        assertEquals(BulkRegistrationState.SUCCEEDED, vm.uiState.value.rows[0].registrationState)
        assertEquals(BulkRegistrationState.SUCCEEDED, vm.uiState.value.rows[1].registrationState)
    }

    @Test
    fun `admin manages multiple bank accounts with RBAC while student card displays active only`() = runTest {
        val storage = MasterTestTokenStorage()
        val sessionManager = SessionManager(storage)
        sessionManager.onLoginSuccess(
            AdminSession(token = "adm-jwt", email = "admin@biruk.org", displayName = "Admin", role = "ADMIN")
        )

        val storedAccounts = mutableListOf(
            BankAccountItem(
                id = "acc-cbe",
                bankName = "Commercial Bank of Ethiopia",
                accountNumber = "1000456789012",
                accountHolder = "Biruk Taekwondo Academy",
                isActive = true
            )
        )

        val repo = buildMockRepository(sessionManager) { req ->
            val path = req.url.encodedPath
            when {
                req.method == "GET" && path.endsWith("/admin/payment-accounts") -> {
                    val arr = storedAccounts.joinToString(",") { acc ->
                        """{"id":"${acc.id}","bankName":"${acc.bankName}","accountNumber":"${acc.accountNumber}","accountHolder":"${acc.accountHolder}","isActive":${acc.isActive}}"""
                    }
                    okJson(req, """{"accounts":[$arr]}""")
                }
                req.method == "POST" && path.endsWith("/admin/payment-accounts") -> {
                    val buf = okio.Buffer()
                    req.body?.writeTo(buf)
                    val json = org.json.JSONObject(buf.readUtf8())
                    val item = BankAccountItem(
                        id = "acc-${storedAccounts.size + 1}",
                        bankName = json.getString("bankName"),
                        accountNumber = json.getString("accountNumber"),
                        accountHolder = json.optString("accountHolder", "Biruk Academy"),
                        isActive = json.optBoolean("isActive", true)
                    )
                    storedAccounts += item
                    okJson(
                        req,
                        """{"account":{"id":"${item.id}","bankName":"${item.bankName}","accountNumber":"${item.accountNumber}","accountHolder":"${item.accountHolder}","isActive":${item.isActive}}}"""
                    )
                }
                req.method == "PATCH" && path.contains("/admin/payment-accounts/") -> {
                    val id = path.substringAfterLast("/")
                    val buf = okio.Buffer()
                    req.body?.writeTo(buf)
                    val json = org.json.JSONObject(buf.readUtf8())
                    val updated = BankAccountItem(
                        id = id,
                        bankName = json.getString("bankName"),
                        accountNumber = json.getString("accountNumber"),
                        accountHolder = json.optString("accountHolder", "Biruk Academy"),
                        isActive = json.optBoolean("isActive", true)
                    )
                    val idx = storedAccounts.indexOfFirst { it.id == id }
                    if (idx >= 0) storedAccounts[idx] = updated
                    okJson(
                        req,
                        """{"account":{"id":"${updated.id}","bankName":"${updated.bankName}","accountNumber":"${updated.accountNumber}","accountHolder":"${updated.accountHolder}","isActive":${updated.isActive}}}"""
                    )
                }
                else -> okJson(req, """{}""")
            }
        }

        // Non-admin coach sees RBAC lock card
        val coachVm = AdminBankAccountsViewModel(repo, RolePermissions.forRole(AcademyRole.COACH))
        assertFalse(coachVm.uiState.value.canManageBankAccounts)

        val adminVm = AdminBankAccountsViewModel(repo, RolePermissions.forRole(AcademyRole.ADMIN))
        awaitCondition("initial account loaded") { !adminVm.uiState.value.isLoading && adminVm.uiState.value.accounts.size == 1 }

        val showStudentCard = androidx.compose.runtime.mutableStateOf(false)
        val activeAccountsState = androidx.compose.runtime.mutableStateOf(emptyList<BankAccountItem>())

        composeTestRule.setContent {
            BirukTaekwondoTheme {
                if (!showStudentCard.value) {
                    AdminBankAccountsScreen(viewModel = adminVm, onBack = {})
                } else {
                    val activeOnly = activeAccountsState.value
                    AcademyBankTransferCard(
                        bankName = activeOnly.firstOrNull()?.bankName.orEmpty(),
                        bankAccountNumber = activeOnly.firstOrNull()?.accountNumber.orEmpty(),
                        bankAccountHolder = activeOnly.firstOrNull()?.accountHolder.orEmpty(),
                        accounts = activeOnly
                    )
                }
            }
        }
        composeTestRule.waitForIdle()

        // Add Telebirr via dialog
        composeTestRule.onNodeWithTag("add_bank_account_button").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("bank_editor_name_input").performTextInput("Telebirr Merchant")
        composeTestRule.onNodeWithTag("bank_editor_number_input").performTextInput("0911223344")
        composeTestRule.onNodeWithTag("bank_editor_save_button").performClick()
        awaitCondition("added telebirr") { adminVm.uiState.value.accounts.size == 2 }

        // Deactivate CBE
        composeTestRule.onNodeWithTag("bank_accounts_lazy_list").performScrollToNode(hasTestTag("bank_account_card_acc-cbe"))
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("bank_toggle_active_acc-cbe").performScrollTo().performClick()
        awaitCondition("cbe deactivated") { adminVm.uiState.value.accounts.first { it.id == "acc-cbe" }.isActive.not() }

        // Student AcademyBankTransferCard hides inactive CBE and displays active Telebirr
        activeAccountsState.value = storedAccounts.filter { it.isActive }
        showStudentCard.value = true
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("academy_bank_name_text", useUnmergedTree = true).assertTextContains("Telebirr Merchant")
        composeTestRule.onAllNodesWithText("Commercial Bank of Ethiopia").assertCountEquals(0)
    }

    @Test
    fun `student profile edit uses mapped backend keys and status toggle sends status-only PATCH with RBAC`() = runTest {
        val storage = MasterTestTokenStorage()
        val sessionManager = SessionManager(storage)
        sessionManager.onLoginSuccess(
            AdminSession(token = "adm-jwt", email = "admin@biruk.org", displayName = "Admin", role = "ADMIN")
        )

        val patchPayloads = mutableListOf<String>()
        var failStatusToggle = false
        var currentName = "Ambesa Girma"
        var currentBelt = "White Belt"
        var currentStatus = "ACTIVE"

        val repo = buildMockRepository(sessionManager) { req ->
            val path = req.url.encodedPath
            when {
                req.method == "GET" && path.endsWith("/students/10001") -> okJson(
                    req,
                    """{"student":{"studentId":"10001","name":"$currentName","phone":"+251911000001","dateOfBirth":"2008-01-01","gender":"MALE","currentBelt":"$currentBelt","status":"$currentStatus","emergencyContact":"Girma T.","emergencyPhone":"+251911000002","notes":"Morning class"}}"""
                )
                req.method == "GET" && path.endsWith("/admin/payment-submissions") -> okJson(
                    req,
                    """{"submissions":[{"id":"pay-101","studentId":"10001","studentName":"Ambesa Girma","amount":200,"currency":"ETB","billingPeriodLabel":"Hidar 2019 E.C.","bankReference":"FT-10001","status":"approved"}]}"""
                )
                req.method == "PATCH" && path.endsWith("/students/10001") -> {
                    val buf = okio.Buffer()
                    req.body?.writeTo(buf)
                    val payload = buf.readUtf8()
                    patchPayloads += payload
                    val json = org.json.JSONObject(payload)

                    // Strictly forbid legacy/unsupported keys
                    val forbiddenKeys = listOf(
                        "fullName", "belt", "isActive",
                        "trainingGroup", "training_group", "group",
                        "emergencyContactName", "emergencyContactPhone"
                    )
                    forbiddenKeys.forEach { badKey ->
                        assertFalse("Forbidden key $badKey sent in PATCH: $payload", json.has(badKey))
                    }

                    if (json.has("status") && json.length() == 1) {
                        if (failStatusToggle) {
                            return@buildMockRepository jsonError(req, 500, """{"success":false,"error":"Status service unavailable"}""")
                        }
                        val statusVal = json.getString("status")
                        assertTrue(statusVal == "ACTIVE" || statusVal == "INACTIVE")
                        currentStatus = statusVal
                        return@buildMockRepository okJson(req, """{"success":true,"status":"$statusVal"}""")
                    }

                    currentName = json.getString("name")
                    currentBelt = json.getString("currentBelt")
                    okJson(
                        req,
                        """{"student":{"studentId":"10001","name":"$currentName","phone":"${json.getString("phone")}","dateOfBirth":"${json.getString("dateOfBirth")}","gender":"${json.getString("gender")}","currentBelt":"$currentBelt","status":"$currentStatus","emergencyContact":"${json.getString("emergencyContact")}","emergencyPhone":"${json.getString("emergencyPhone")}","notes":"${json.getString("notes")}"}}"""
                    )
                }
                else -> okJson(req, """{}""")
            }
        }

        // COACH and REGISTRATION_OFFICER cannot change student status
        val coachVm = StudentProfileViewModel("10001", repo, RolePermissions.forRole(AcademyRole.COACH))
        awaitCondition("coach profile loaded") { !coachVm.uiState.value.isLoading && coachVm.uiState.value.student != null }
        assertFalse(coachVm.uiState.value.canToggleStatus)
        coachVm.toggleStudentStatus(StudentStatus.INACTIVE)
        assertTrue(coachVm.uiState.value.errorMessage?.contains("Only ADMIN", ignoreCase = true) == true)
        assertEquals(0, patchPayloads.size)

        val registrarVm = StudentProfileViewModel("10001", repo, RolePermissions.forRole(AcademyRole.REGISTRATION_OFFICER))
        awaitCondition("registrar profile loaded") { !registrarVm.uiState.value.isLoading && registrarVm.uiState.value.student != null }
        assertFalse(registrarVm.uiState.value.canToggleStatus)
        registrarVm.toggleStudentStatus(StudentStatus.INACTIVE)
        assertTrue(registrarVm.uiState.value.errorMessage?.contains("Only ADMIN", ignoreCase = true) == true)
        assertEquals(0, patchPayloads.size)

        // ADMIN can edit student fields and toggle Active <-> Inactive
        val vm = StudentProfileViewModel("10001", repo, RolePermissions.forRole(AcademyRole.ADMIN))
        awaitCondition("admin profile + payment history loaded") {
            !vm.uiState.value.isLoading && vm.uiState.value.student != null && vm.uiState.value.paymentHistory.isNotEmpty()
        }

        composeTestRule.setContent {
            BirukTaekwondoTheme {
                StudentProfileScreen(viewModel = vm, onBack = {})
            }
        }
        composeTestRule.waitForIdle()

        // 1. Edit profile fields using Edit button
        composeTestRule.onNodeWithTag("profile_edit_button").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("edit_fullname_input").performScrollTo().performTextClearance()
        composeTestRule.onNodeWithTag("edit_fullname_input").performTextInput("Ambesa Girma Updated")
        composeTestRule.onNodeWithTag("edit_save_button").performScrollTo().performClick()

        awaitCondition("profile saved") { vm.uiState.value.student?.fullName == "Ambesa Girma Updated" }
        composeTestRule.onNodeWithTag("profile_success_banner").performScrollTo().assertIsDisplayed()

        val editPayloadJson = org.json.JSONObject(patchPayloads.first())
        assertEquals("Ambesa Girma Updated", editPayloadJson.getString("name"))
        assertEquals("White Belt", editPayloadJson.getString("currentBelt"))
        assertEquals("Girma T.", editPayloadJson.getString("emergencyContact"))
        assertEquals("+251911000002", editPayloadJson.getString("emergencyPhone"))
        assertFalse(editPayloadJson.has("fullName"))
        assertFalse(editPayloadJson.has("belt"))
        assertFalse(editPayloadJson.has("isActive"))
        assertFalse(editPayloadJson.has("trainingGroup"))

        // 2. Deactivate student -> separate PATCH with ONLY {"status":"INACTIVE"}
        composeTestRule.onNodeWithTag("profile_toggle_status_button").performScrollTo().performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("confirm_status_toggle_button").performClick()

        awaitCondition("student deactivated") { vm.uiState.value.student?.status == StudentStatus.INACTIVE }
        val deactivateJson = org.json.JSONObject(patchPayloads.last())
        assertEquals(1, deactivateJson.length())
        assertEquals("INACTIVE", deactivateJson.getString("status"))
        assertEquals("Ambesa Girma Updated", vm.uiState.value.student?.fullName)
        assertEquals("White Belt", vm.uiState.value.student?.belt)
        assertEquals(1, vm.uiState.value.paymentHistory.size)
        composeTestRule.onNodeWithTag("profile_success_banner").performScrollTo().assertIsDisplayed()

        // 3. Error on status toggle shows clear error banner and keeps status unchanged
        failStatusToggle = true
        composeTestRule.onNodeWithTag("profile_toggle_status_button").performScrollTo().performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("confirm_status_toggle_button").performClick()

        awaitCondition("error shown on failed toggle") { !vm.uiState.value.isTogglingStatus && vm.uiState.value.errorMessage != null }
        assertEquals(StudentStatus.INACTIVE, vm.uiState.value.student?.status)
        composeTestRule.onNodeWithTag("profile_error_banner").performScrollTo().assertIsDisplayed()
        failStatusToggle = false

        // 4. Reactivate student -> separate PATCH with ONLY {"status":"ACTIVE"}
        composeTestRule.onNodeWithTag("profile_toggle_status_button").performScrollTo().performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("confirm_status_toggle_button").performClick()

        awaitCondition("student reactivated") { vm.uiState.value.student?.status == StudentStatus.ACTIVE }
        val activateJson = org.json.JSONObject(patchPayloads.last())
        assertEquals(1, activateJson.length())
        assertEquals("ACTIVE", activateJson.getString("status"))
        assertEquals("White Belt", vm.uiState.value.student?.belt)
        assertEquals(1, vm.uiState.value.paymentHistory.size)
        composeTestRule.onNodeWithTag("profile_success_banner").performScrollTo().assertIsDisplayed()
    }

    private fun buildSampleXlsxBytes(): ByteArray {
        val baos = ByteArrayOutputStream()
        ZipOutputStream(baos).use { zip ->
            fun put(name: String, content: String) {
                zip.putNextEntry(ZipEntry(name))
                zip.write(content.toByteArray(StandardCharsets.UTF_8))
                zip.closeEntry()
            }
            put(
                "xl/sharedStrings.xml",
                """<?xml version="1.0" encoding="UTF-8" standalone="yes"?>
<sst xmlns="http://schemas.openxmlformats.org/spreadsheetml/2006/main" count="4" uniqueCount="4">
  <si><t>Full Name</t></si>
  <si><t>Sara Tadesse</t></si>
  <si><t>Bekele Abebe</t></si>
  <si><t>Mekdes Alemu</t></si>
</sst>"""
            )
            put(
                "xl/worksheets/sheet1.xml",
                """<?xml version="1.0" encoding="UTF-8" standalone="yes"?>
<worksheet xmlns="http://schemas.openxmlformats.org/spreadsheetml/2006/main">
  <sheetData>
    <row r="1">
      <c r="A1" t="s"><v>0</v></c>
      <c r="B1" t="inlineStr"><is><t>Phone Number</t></is></c>
      <c r="C1" t="inlineStr"><is><t>Date of Birth (YYYY-MM-DD)</t></is></c>
      <c r="D1" t="inlineStr"><is><t>Gender (MALE/FEMALE)</t></is></c>
      <c r="E1" t="inlineStr"><is><t>Emergency Contact Name</t></is></c>
      <c r="F1" t="inlineStr"><is><t>Emergency Contact Phone</t></is></c>
      <c r="G1" t="inlineStr"><is><t>Notes</t></is></c>
    </row>
    <row r="2">
      <c r="A2" t="s"><v>1</v></c>
      <c r="B2" t="inlineStr"><is><t>0922334455</t></is></c>
      <c r="C2"><v>39582</v></c>
      <c r="D2" t="inlineStr"><is><t>Female</t></is></c>
      <c r="E2" t="inlineStr"><is><t>Tadesse B</t></is></c>
      <c r="F2" t="inlineStr"><is><t>0922001122</t></is></c>
      <c r="G2" t="inlineStr"><is><t>Morning group</t></is></c>
    </row>
    <row r="3">
      <c r="A3" t="s"><v>2</v></c>
      <c r="B3" t="inlineStr"><is><t>0911223344</t></is></c>
      <c r="C3" t="inlineStr"><is><t>2007-10-15</t></is></c>
      <c r="D3" t="inlineStr"><is><t>MALE</t></is></c>
      <c r="E3" t="inlineStr"><is><t>Abebe K</t></is></c>
      <c r="F3" t="inlineStr"><is><t>0911990011</t></is></c>
    </row>
    <row r="4">
      <c r="A4" t="s"><v>3</v></c>
      <c r="B4" t="inlineStr"><is><t>+251 922 334 455</t></is></c>
      <c r="C4" t="inlineStr"><is><t>bad-date</t></is></c>
      <c r="D4" t="inlineStr"><is><t>FEMALE</t></is></c>
      <c r="E4" t="inlineStr"><is><t>Alemu G</t></is></c>
      <c r="F4" t="inlineStr"><is><t>0913445566</t></is></c>
    </row>
  </sheetData>
</worksheet>"""
            )
        }
        return baos.toByteArray()
    }

    private fun buildMockRepository(
        sessionManager: SessionManager,
        handler: (Request) -> Response
    ): BirukAcademyRepository {
        val okHttp = OkHttpClient.Builder()
            .addInterceptor(AuthInterceptor(sessionManager))
            .addInterceptor(Interceptor { chain -> handler(chain.request()) })
            .build()
        val api = retrofit2.Retrofit.Builder()
            .baseUrl(ApiConfig.BASE_URL)
            .client(okHttp)
            .build()
            .create(BirukApiService::class.java)
        return BirukAcademyRepository(api, sessionManager)
    }

    private fun okJson(req: Request, body: String): Response {
        return Response.Builder()
            .request(req)
            .protocol(Protocol.HTTP_1_1)
            .code(200)
            .message("OK")
            .body(body.toResponseBody("application/json".toMediaType()))
            .build()
    }

    private fun jsonError(req: Request, code: Int, body: String): Response {
        return Response.Builder()
            .request(req)
            .protocol(Protocol.HTTP_1_1)
            .code(code)
            .message("Error")
            .body(body.toResponseBody("application/json".toMediaType()))
            .build()
    }
}

private class MasterTestTokenStorage : TokenStorage {
    private var saved: AdminSession? = null
    private val calFlow = MutableStateFlow(true)
    private var bankConfig: AcademyBankAccountRequest? = null
    override suspend fun saveSession(session: AdminSession) { saved = session }
    override suspend fun loadSession(): AdminSession? = saved
    override suspend fun clearSession() { saved = null }
    override fun observeEthiopianCalendarEnabled(): Flow<Boolean> = calFlow
    override suspend fun setEthiopianCalendarEnabled(enabled: Boolean) { calFlow.value = enabled }
    override suspend fun saveAcademyBankConfig(config: AcademyBankAccountRequest) { bankConfig = config }
    override suspend fun loadAcademyBankConfig(): AcademyBankAccountRequest? = bankConfig
}
