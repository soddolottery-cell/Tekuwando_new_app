package com.example.ui.screens.student

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.core.auth.SessionManager
import com.example.core.calendar.EthiopianCalendarHelper
import com.example.core.network.AcademyAnnouncement
import com.example.core.network.AcademyNotification
import com.example.core.network.AcademyRole
import com.example.core.network.ActiveHeaderAnnouncement
import com.example.core.network.AnnouncementTimeUtils
import com.example.core.network.ApiResult
import com.example.core.network.BankAccountItem
import com.example.core.network.BeneficiaryLookupResult
import com.example.core.network.BillingCycleStatus
import com.example.core.network.BillingPeriodResolver
import com.example.core.network.CurrentPeriodFeeState
import com.example.core.network.EthiopianCalendarInfo
import com.example.core.network.FeeSettings
import com.example.core.network.HealthStatus
import com.example.core.network.NotificationCategory
import com.example.core.network.OnlineExam
import com.example.core.network.PaymentAttempt
import com.example.core.network.StartPaymentAttemptRequest
import com.example.core.network.PaymentEvidenceSubmissionRequest
import com.example.core.network.PaymentRecipientMode
import com.example.core.network.PaymentSubmission
import com.example.core.network.PortalJsonParsers
import com.example.core.network.RolePermissions
import com.example.core.network.StudentExamResult
import com.example.core.network.StudentPortalData
import com.example.core.network.StudentStatus
import com.example.core.network.SubmissionStatus
import com.example.data.AcademyRepository
import kotlinx.coroutines.async
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class PaymentEvidenceFormState(
    val recipientMode: PaymentRecipientMode = PaymentRecipientMode.SELF,
    val beneficiaryIdInput: String = "",
    val isLookingUpBeneficiary: Boolean = false,
    val beneficiaryLookupError: String? = null,
    val verifiedBeneficiary: BeneficiaryLookupResult? = null,
    val selectedFileName: String = "",
    val selectedMimeType: String = "",
    val selectedFileBytes: ByteArray? = null,
    val receivedMessage: String = "",
    val bankReference: String = "",
    val amountInput: String = "",
    val selectedEthiopianMonth: Int = 1,
    val selectedEthiopianYear: String = "2019",
    val notesInput: String = "",
    val hasConfirmedBankTransfer: Boolean = false,
    val paymentAttemptId: String = "",
    val paymentAttemptExpiresAtMs: Long = 0L,
    val isStartingPaymentAttempt: Boolean = false,
    val showConfirmationDialog: Boolean = false,
    val isSubmitting: Boolean = false,
    val submitError: String? = null,
    val submitSuccess: String? = null
) {
    override fun equals(other: Any?): Boolean {
        if (this === other) return true
        if (other !is PaymentEvidenceFormState) return false
        return recipientMode == other.recipientMode &&
            beneficiaryIdInput == other.beneficiaryIdInput &&
            isLookingUpBeneficiary == other.isLookingUpBeneficiary &&
            beneficiaryLookupError == other.beneficiaryLookupError &&
            verifiedBeneficiary == other.verifiedBeneficiary &&
            selectedFileName == other.selectedFileName &&
            selectedMimeType == other.selectedMimeType &&
            selectedFileBytes.contentEquals(other.selectedFileBytes) &&
            receivedMessage == other.receivedMessage &&
            bankReference == other.bankReference &&
            amountInput == other.amountInput &&
            selectedEthiopianMonth == other.selectedEthiopianMonth &&
            selectedEthiopianYear == other.selectedEthiopianYear &&
            notesInput == other.notesInput &&
            hasConfirmedBankTransfer == other.hasConfirmedBankTransfer &&
            paymentAttemptId == other.paymentAttemptId &&
            paymentAttemptExpiresAtMs == other.paymentAttemptExpiresAtMs &&
            isStartingPaymentAttempt == other.isStartingPaymentAttempt &&
            showConfirmationDialog == other.showConfirmationDialog &&
            isSubmitting == other.isSubmitting &&
            submitError == other.submitError &&
            submitSuccess == other.submitSuccess
    }

    override fun hashCode(): Int {
        var result = recipientMode.hashCode()
        result = 31 * result + beneficiaryIdInput.hashCode()
        result = 31 * result + isLookingUpBeneficiary.hashCode()
        result = 31 * result + (beneficiaryLookupError?.hashCode() ?: 0)
        result = 31 * result + (verifiedBeneficiary?.hashCode() ?: 0)
        result = 31 * result + selectedFileName.hashCode()
        result = 31 * result + selectedMimeType.hashCode()
        result = 31 * result + (selectedFileBytes?.contentHashCode() ?: 0)
        result = 31 * result + receivedMessage.hashCode()
        result = 31 * result + bankReference.hashCode()
        result = 31 * result + amountInput.hashCode()
        result = 31 * result + selectedEthiopianMonth
        result = 31 * result + selectedEthiopianYear.hashCode()
        result = 31 * result + notesInput.hashCode()
        result = 31 * result + hasConfirmedBankTransfer.hashCode()
        result = 31 * result + paymentAttemptId.hashCode()
        result = 31 * result + paymentAttemptExpiresAtMs.hashCode()
        result = 31 * result + isStartingPaymentAttempt.hashCode()
        result = 31 * result + showConfirmationDialog.hashCode()
        result = 31 * result + isSubmitting.hashCode()
        result = 31 * result + (submitError?.hashCode() ?: 0)
        result = 31 * result + (submitSuccess?.hashCode() ?: 0)
        return result
    }
}

data class StudentPortalUiState(
    val isLoading: Boolean = true,
    val isRefreshing: Boolean = false,
    val portalData: StudentPortalData? = null,
    val feeSettings: FeeSettings? = null,
    val ethiopianCalendar: EthiopianCalendarInfo? = null,
    val healthStatus: HealthStatus? = null,
    val onlineExams: List<OnlineExam> = emptyList(),
    val detailedExamResults: List<StudentExamResult> = emptyList(),
    val notifications: List<AcademyNotification> = emptyList(),
    val selectedNotification: AcademyNotification? = null,
    val notificationActionError: String? = null,
    val accountRestrictedMessage: String? = null,
    val errorMessage: String? = null,
    val paymentForm: PaymentEvidenceFormState = PaymentEvidenceFormState(),
    val clockMillis: Long = System.currentTimeMillis(),
    val dismissedBannerIds: Set<String> = emptySet(),
    val profileEditIsSubmitting: Boolean = false,
    val profileEditError: String? = null,
    val profileEditSuccess: String? = null,
    val settingsSaveError: String? = null
) {
    fun currentBillingState(): CurrentPeriodFeeState =
        BillingPeriodResolver.resolve(portalData, ethiopianCalendar)

    fun effectiveBankName(): String =
        portalData?.bankName?.takeIf { it.isNotBlank() }
            ?: feeSettings?.bankName.orEmpty()

    fun effectiveBankAccountNumber(): String =
        portalData?.bankAccountNumber?.takeIf { it.isNotBlank() }
            ?: feeSettings?.bankAccountNumber.orEmpty()

    fun effectiveBankAccountHolder(): String =
        portalData?.bankAccountHolder?.takeIf { it.isNotBlank() }
            ?: feeSettings?.bankAccountHolder.orEmpty()

    fun activeBankAccounts(): List<BankAccountItem> {
        val fromFeeSettings = feeSettings?.activeBankAccounts.orEmpty().filter { it.isActive }
        if (fromFeeSettings.isNotEmpty()) return fromFeeSettings
        val fromPortal = portalData?.activeBankAccounts.orEmpty().filter { it.isActive }
        if (fromPortal.isNotEmpty()) return fromPortal
        val fallbackName = effectiveBankName()
        val fallbackNum = effectiveBankAccountNumber()
        return if (fallbackName.isNotBlank() || fallbackNum.isNotBlank()) {
            listOf(
                BankAccountItem(
                    id = "primary",
                    bankName = fallbackName,
                    accountNumber = fallbackNum,
                    accountHolder = effectiveBankAccountHolder(),
                    isActive = true
                )
            )
        } else {
            emptyList()
        }
    }

    fun mergedAnnouncements(): List<AcademyAnnouncement> {
        val boardItems = portalData?.announcements.orEmpty()
        val notifItems = (notifications + portalData?.notifications.orEmpty())
            .distinctBy { it.id }
            .filter { !it.id.startsWith("pay_notif_") }
            .map { n ->
                AcademyAnnouncement(
                    id = n.id,
                    title = n.title,
                    body = n.message,
                    publishedAt = n.timestamp,
                    author = "Academy Administration",
                    category = n.category
                )
            }
        return (boardItems + notifItems)
            .distinctBy { it.id.ifBlank { "${it.title}_${it.publishedAt}" } }
            .sortedByDescending { AnnouncementTimeUtils.parseTimestampEpochMs(it.publishedAt) ?: 0L }
    }

    fun activeHeaderAnnouncement(
        nowMs: Long = clockMillis,
        windowMs: Long = AnnouncementTimeUtils.HEADER_ANNOUNCEMENT_WINDOW_MS
    ): ActiveHeaderAnnouncement? {
        val explicitNotifs = (notifications + portalData?.notifications.orEmpty())
            .distinctBy { it.id }
            .filter { !it.id.startsWith("pay_notif_") }

        val fromNotifications = explicitNotifs.mapNotNull { n ->
            if (n.id in dismissedBannerIds) return@mapNotNull null
            val remainingSec = AnnouncementTimeUtils.remainingDisplaySeconds(n.timestamp, nowMs, windowMs)
            val publishedMs = AnnouncementTimeUtils.parseTimestampEpochMs(n.timestamp) ?: return@mapNotNull null
            if (remainingSec <= 0L) return@mapNotNull null
            ActiveHeaderAnnouncement(
                id = n.id,
                title = n.title,
                message = n.message,
                category = n.category,
                author = "Academy Administration",
                timestamp = n.timestamp,
                publishedAtMs = publishedMs,
                expiresAtMs = publishedMs + windowMs,
                remainingSeconds = remainingSec,
                sourceNotification = n
            )
        }

        val fromAnnouncements = portalData?.announcements.orEmpty().mapNotNull { ann ->
            if (ann.id in dismissedBannerIds) return@mapNotNull null
            val remainingSec = AnnouncementTimeUtils.remainingDisplaySeconds(ann.publishedAt, nowMs, windowMs)
            val publishedMs = AnnouncementTimeUtils.parseTimestampEpochMs(ann.publishedAt) ?: return@mapNotNull null
            if (remainingSec <= 0L) return@mapNotNull null
            ActiveHeaderAnnouncement(
                id = ann.id,
                title = ann.title,
                message = ann.body,
                category = ann.category,
                author = ann.author.ifBlank { "Academy Administration" },
                timestamp = ann.publishedAt,
                publishedAtMs = publishedMs,
                expiresAtMs = publishedMs + windowMs,
                remainingSeconds = remainingSec,
                sourceNotification = null
            )
        }

        return (fromNotifications + fromAnnouncements)
            .maxByOrNull { it.publishedAtMs }
    }

    fun allExamResults(): List<StudentExamResult> {
        val merged = (detailedExamResults + portalData?.examResults.orEmpty())
            .filter { it.published }
            .distinctBy { it.id.ifBlank { "${it.examTitle}_${it.date}" } }
        return merged
    }

    fun allNotifications(): List<AcademyNotification> {
        val explicit = (notifications + portalData?.notifications.orEmpty())
            .distinctBy { it.id }
        if (explicit.isNotEmpty()) return explicit
        return portalData?.paymentSubmissions.orEmpty().map { sub ->
            val verb = when (sub.status) {
                SubmissionStatus.APPROVED -> "Payment Approved"
                SubmissionStatus.REJECTED -> "Payment Rejected"
                SubmissionStatus.PENDING -> "Payment Pending Review"
            }
            val benLabel = if (sub.isThirdPartyPayment) {
                " for ${sub.effectiveBeneficiaryName()} (${sub.effectiveBeneficiaryId()})"
            } else ""
            AcademyNotification(
                id = "pay_notif_${sub.id}",
                title = "$verb$benLabel (${sub.billingPeriodLabel.ifBlank { "Monthly Fee" }})",
                message = buildString {
                    if (sub.bankReference.isNotBlank()) append("Ref: ${sub.bankReference}. ")
                    if (sub.rejectionReason.isNotBlank()) append(sub.rejectionReason)
                }.ifBlank { "Payment verification status updated." },
                timestamp = sub.reviewedAt.ifBlank { sub.submittedAt },
                kind = "payment",
                isRead = sub.status == SubmissionStatus.APPROVED
            )
        }
    }

    fun unreadNotificationCount(): Int = allNotifications().count { !it.isRead }

    fun latestSubmission(): PaymentSubmission? =
        portalData?.paymentSubmissions?.firstOrNull()

    fun hasPendingSubmission(): Boolean =
        currentBillingState().status == BillingCycleStatus.PENDING

    fun hasApprovedSubmission(): Boolean =
        currentBillingState().status == BillingCycleStatus.PAID

    fun monthCycleStatus(
        month: Int,
        year: Int,
        recipientMode: PaymentRecipientMode = paymentForm.recipientMode
    ): BillingCycleStatus {
        if (recipientMode == PaymentRecipientMode.SELF) {
            val ownId = portalData?.student?.studentId.orEmpty()
            val matching = portalData?.paymentSubmissions.orEmpty().filter {
                BillingPeriodResolver.matchesPeriod(it, month, year, ownId)
            }
            if (matching.any { it.status == SubmissionStatus.APPROVED }) return BillingCycleStatus.PAID
            if (matching.any { it.status == SubmissionStatus.PENDING }) return BillingCycleStatus.PENDING
            val billing = currentBillingState()
            if (billing.ethiopianMonth == month && billing.ethiopianYear == year) {
                return billing.status
            }
            return BillingCycleStatus.UNPAID
        } else {
            val ben = paymentForm.verifiedBeneficiary
            if (ben != null) {
                val matchesLookupCycle = (ben.ethiopianMonth == null || ben.ethiopianMonth == month) &&
                    (ben.ethiopianYear == null || ben.ethiopianYear == year)
                if (matchesLookupCycle && (ben.billingStatus == BillingCycleStatus.PAID || ben.billingStatus == BillingCycleStatus.PENDING)) {
                    return ben.billingStatus
                }
                val matchingOwnLog = portalData?.paymentSubmissions.orEmpty().filter {
                    BillingPeriodResolver.matchesPeriod(it, month, year, ben.studentId)
                }
                if (matchingOwnLog.any { it.status == SubmissionStatus.APPROVED }) return BillingCycleStatus.PAID
                if (matchingOwnLog.any { it.status == SubmissionStatus.PENDING }) return BillingCycleStatus.PENDING
            }
            return BillingCycleStatus.UNPAID
        }
    }

    /**
     * Checks if the currently selected billing month/year + target recipient is locked
     * because an APPROVED or PENDING receipt already exists.
     */
    fun selectedPeriodLockReason(): String? {
        val yearInt = paymentForm.selectedEthiopianYear.trim().toIntOrNull() ?: return null
        val monthInt = paymentForm.selectedEthiopianMonth
        val periodText = "${PortalJsonParsers.ethiopianMonthName(monthInt)} $yearInt E.C."

        if (paymentForm.recipientMode == PaymentRecipientMode.SELF) {
            val ownId = portalData?.student?.studentId.orEmpty()
            val matching = portalData?.paymentSubmissions.orEmpty().filter {
                BillingPeriodResolver.matchesPeriod(it, monthInt, yearInt, ownId)
            }
            val approved = matching.firstOrNull { it.status == SubmissionStatus.APPROVED }
            if (approved != null) {
                val refSuffix = approved.bankReference.takeIf { it.isNotBlank() }?.let { " (Ref: $it)" } ?: ""
                return "You have already paid for this month ($periodText)$refSuffix."
            }
            val pending = matching.firstOrNull { it.status == SubmissionStatus.PENDING }
            if (pending != null) {
                return "A receipt for $periodText is already pending review."
            }
            val billing = currentBillingState()
            if (billing.ethiopianMonth == monthInt && billing.ethiopianYear == yearInt && billing.isPaymentLocked) {
                return if (billing.status == BillingCycleStatus.PAID) {
                    "You have already paid for this month ($periodText)."
                } else {
                    billing.statusMessage
                }
            }
            return null
        } else {
            val ben = paymentForm.verifiedBeneficiary ?: return null
            if (!ben.eligibleForPayment) {
                val matchesLookupCycle = (ben.ethiopianMonth == null || ben.ethiopianMonth == monthInt) &&
                    (ben.ethiopianYear == null || ben.ethiopianYear == yearInt)
                if (matchesLookupCycle) {
                    return ben.lockReason.ifBlank {
                        "${ben.fullName} already has a ${ben.billingStatus.label} record for ${ben.currentBillingPeriod.ifBlank { periodText }}."
                    }
                }
            }
            val matchingOwnLog = portalData?.paymentSubmissions.orEmpty().filter {
                BillingPeriodResolver.matchesPeriod(it, monthInt, yearInt, ben.studentId)
            }
            if (matchingOwnLog.any { it.status == SubmissionStatus.APPROVED }) {
                return "${ben.fullName} is already PAID for $periodText."
            }
            if (matchingOwnLog.any { it.status == SubmissionStatus.PENDING }) {
                return "${ben.fullName} already has a PENDING payment for $periodText."
            }
            return null
        }
    }
}

class StudentPortalViewModel(
    private val repository: AcademyRepository,
    private val sessionManager: SessionManager,
    private val permissions: RolePermissions = RolePermissions.forRole(AcademyRole.STUDENT),
    private val currentTimeProvider: () -> Long = { System.currentTimeMillis() }
) : ViewModel() {

    companion object {
        const val MAX_EVIDENCE_BYTES = 10 * 1024 * 1024 // 10 MB
        private val ALLOWED_MIME_TYPES = setOf(
            "image/jpeg",
            "image/jpg",
            "image/png",
            "image/webp"
        )
    }

    private val _uiState = MutableStateFlow(StudentPortalUiState(clockMillis = currentTimeProvider()))
    val uiState: StateFlow<StudentPortalUiState> = _uiState.asStateFlow()

    val ethiopianCalendarEnabled: StateFlow<Boolean> = sessionManager.ethiopianCalendarEnabled
    val languageCode: StateFlow<String> = sessionManager.languageCode
    val themeMode: StateFlow<String> = sessionManager.themeMode
    val notificationPreferences = sessionManager.notificationPreferences

    init {
        loadPortal(isRefresh = false)
    }

    fun updateClock(nowMs: Long = currentTimeProvider()) {
        _uiState.update { it.copy(clockMillis = nowMs) }
    }

    fun dismissHeaderAnnouncement(id: String) {
        if (id.isBlank()) return
        _uiState.update { state ->
            state.copy(dismissedBannerIds = state.dismissedBannerIds + id)
        }
    }

    fun refreshNotificationsQuietly() {
        if (!permissions.canViewOwnPortal || _uiState.value.accountRestrictedMessage != null) return
        viewModelScope.launch {
            val res = repository.getStudentNotifications()
            if (res is ApiResult.Success) {
                val now = currentTimeProvider()
                _uiState.update { current ->
                    current.copy(
                        notifications = res.data,
                        clockMillis = now
                    )
                }
            }
        }
    }

    fun loadPortal(isRefresh: Boolean = true) {
        if (!permissions.canViewOwnPortal) {
            _uiState.update {
                it.copy(
                    isLoading = false,
                    isRefreshing = false,
                    accountRestrictedMessage = "Student portal access is restricted to authenticated student accounts.",
                    errorMessage = "Student portal access is restricted to authenticated student accounts."
                )
            }
            return
        }

        viewModelScope.launch {
            val refreshTime = currentTimeProvider()
            _uiState.update {
                if (isRefresh) it.copy(isRefreshing = true, errorMessage = null, clockMillis = refreshTime)
                else it.copy(isLoading = true, errorMessage = null, clockMillis = refreshTime)
            }

            val portalDeferred = async { repository.getStudentPortal() }
            val calDeferred = async { repository.getEthiopianCalendar() }
            val healthDeferred = async { repository.getHealth() }
            val examsDeferred = async { repository.getStudentExams() }
            val resultsDeferred = async { repository.getStudentExamResults() }
            val notificationsDeferred = async { repository.getStudentNotifications() }
            val bankSettingsDeferred = async { repository.getStudentBankSettings() }

            val portalRes = portalDeferred.await()
            val calRes = calDeferred.await()
            val healthRes = healthDeferred.await()
            val examsRes = examsDeferred.await()
            val resultsRes = resultsDeferred.await()
            val notifRes = notificationsDeferred.await()
            val bankSettingsRes = bankSettingsDeferred.await()

            val ethCal = (calRes as? ApiResult.Success)?.data
                ?: EthiopianCalendarHelper.today()
            val health = (healthRes as? ApiResult.Success)?.data
                ?: HealthStatus(isHealthy = false, status = "Unreachable")
            val exams = (examsRes as? ApiResult.Success)?.data
            val results = (resultsRes as? ApiResult.Success)?.data
            val notifs = (notifRes as? ApiResult.Success)?.data
            val fetchedBankSettings = (bankSettingsRes as? ApiResult.Success)?.data
            val resolvedNow = currentTimeProvider()

            when (portalRes) {
                is ApiResult.Success -> {
                    val rawPortal = portalRes.data
                    if (rawPortal.student.status != StudentStatus.ACTIVE) {
                        val restriction = "Your student account is ${rawPortal.student.status.label}. " +
                            "Access is restricted — please contact Academy Administration."
                        _uiState.update {
                            it.copy(
                                isLoading = false,
                                isRefreshing = false,
                                portalData = null,
                                onlineExams = emptyList(),
                                detailedExamResults = emptyList(),
                                notifications = emptyList(),
                                accountRestrictedMessage = restriction,
                                errorMessage = restriction,
                                clockMillis = resolvedNow
                            )
                        }
                        return@launch
                    }
                    val serverBankName = rawPortal.bankName.ifBlank { fetchedBankSettings?.bankName.orEmpty() }
                    val serverBankNum = rawPortal.bankAccountNumber.ifBlank { fetchedBankSettings?.bankAccountNumber.orEmpty() }
                    val serverBankHolder = rawPortal.bankAccountHolder.ifBlank { fetchedBankSettings?.bankAccountHolder.orEmpty() }
                    if (serverBankName.isNotBlank() || serverBankNum.isNotBlank()) {
                        sessionManager.saveAcademyBankConfig(serverBankName, serverBankNum, serverBankHolder)
                    }
                    val cachedBank = if (serverBankName.isBlank() && serverBankNum.isBlank()) {
                        sessionManager.loadAcademyBankConfig()
                    } else null
                    val serverAccounts = rawPortal.activeBankAccounts.ifEmpty {
                        fetchedBankSettings?.activeBankAccounts.orEmpty()
                    }
                    // Telegram photos are stored behind an authenticated binary endpoint.
                    // Fetch with the existing student session, then expose a data URI to Coil.
                    val telegramPhotoResult = repository.getStudentPhoto()
                    val telegramPhotoUrl = (telegramPhotoResult as? ApiResult.Success)?.data.orEmpty()
                    val data = rawPortal.copy(
                        student = rawPortal.student.copy(
                            photoUrl = telegramPhotoUrl.ifBlank { rawPortal.student.photoUrl }
                        ),
                        profilePhotoUrl = telegramPhotoUrl.ifBlank { rawPortal.profilePhotoUrl },
                        bankName = serverBankName.ifBlank { cachedBank?.bankName.orEmpty() },
                        bankAccountNumber = serverBankNum.ifBlank { cachedBank?.bankAccountNumber.orEmpty() },
                        bankAccountHolder = serverBankHolder.ifBlank { cachedBank?.bankAccountHolder.orEmpty() },
                        activeBankAccounts = serverAccounts
                    )
                    val resolvedBilling = BillingPeriodResolver.resolve(data, ethCal)
                    _uiState.update { current ->
                        val existingForm = current.paymentForm
                        val prefilledMonth = resolvedBilling.ethiopianMonth
                            ?: ethCal?.month?.takeIf { it in 1..13 }
                            ?: existingForm.selectedEthiopianMonth
                        val prefilledYear = resolvedBilling.ethiopianYear?.toString()
                            ?: ethCal?.year?.toString()
                            ?: existingForm.selectedEthiopianYear
                        val effectiveFee = data.monthlyFee?.takeIf { it > 0.0 }
                            ?: fetchedBankSettings?.currentFee?.takeIf { it > 0.0 }
                        val prefilledAmount = if (existingForm.amountInput.isBlank() && effectiveFee != null) {
                            if (effectiveFee % 1.0 == 0.0) effectiveFee.toLong().toString()
                            else effectiveFee.toString()
                        } else {
                            existingForm.amountInput
                        }

                        val studentBelt = data.student.belt
                        val studentGroup = data.student.trainingGroup
                        val studentCode = data.student.studentId
                        val resolvedExams = (exams?.takeIf { it.isNotEmpty() } ?: data.availableExams)
                            .filter {
                                !it.isArchived && it.isPublished &&
                                    it.isStudentEligible(
                                        studentId = studentCode,
                                        studentBelt = studentBelt,
                                        studentGroup = studentGroup
                                    )
                            }

                        current.copy(
                            isLoading = false,
                            isRefreshing = false,
                            portalData = data,
                            feeSettings = fetchedBankSettings ?: current.feeSettings,
                            ethiopianCalendar = ethCal ?: current.ethiopianCalendar,
                            healthStatus = health,
                            onlineExams = resolvedExams,
                            detailedExamResults = results ?: emptyList(),
                            notifications = notifs?.takeIf { it.isNotEmpty() } ?: data.notifications,
                            accountRestrictedMessage = null,
                            errorMessage = null,
                            clockMillis = resolvedNow,
                            paymentForm = existingForm.copy(
                                selectedEthiopianMonth = prefilledMonth,
                                selectedEthiopianYear = prefilledYear,
                                amountInput = prefilledAmount
                            )
                        )
                    }
                }
                is ApiResult.Error -> {
                    _uiState.update {
                        it.copy(
                            isLoading = false,
                            isRefreshing = false,
                            feeSettings = fetchedBankSettings ?: it.feeSettings,
                            ethiopianCalendar = ethCal ?: it.ethiopianCalendar,
                            healthStatus = health,
                            onlineExams = exams ?: it.onlineExams,
                            detailedExamResults = results ?: it.detailedExamResults,
                            notifications = notifs ?: it.notifications,
                            clockMillis = resolvedNow,
                            errorMessage = portalRes.message
                        )
                    }
                }
            }
        }
    }

    fun onRecipientModeChange(mode: PaymentRecipientMode) {
        _uiState.update {
            it.copy(
                paymentForm = it.paymentForm.copy(
                    recipientMode = mode,
                    beneficiaryLookupError = null,
                    submitError = null,
                    submitSuccess = null,
                    hasConfirmedBankTransfer = false,
                    paymentAttemptId = "",
                    paymentAttemptExpiresAtMs = 0L,
                    verifiedBeneficiary = if (mode == PaymentRecipientMode.SELF) null else it.paymentForm.verifiedBeneficiary
                )
            )
        }
    }

    fun onBeneficiaryIdInputChange(value: String) {
        _uiState.update {
            it.copy(
                paymentForm = it.paymentForm.copy(
                    beneficiaryIdInput = value,
                    beneficiaryLookupError = null,
                    verifiedBeneficiary = null,
                    hasConfirmedBankTransfer = false,
                    paymentAttemptId = "",
                    paymentAttemptExpiresAtMs = 0L,
                    submitError = null
                )
            )
        }
    }

    fun startPaymentAttempt() {
        val state = _uiState.value
        val form = state.paymentForm
        val month = form.selectedEthiopianMonth
        val year = form.selectedEthiopianYear.toIntOrNull()
        val ownId = state.portalData?.student?.studentId?.takeIf { it.isNotBlank() }
            ?: sessionManager.currentSession()?.studentId.orEmpty()
        val beneficiaryId = if (form.recipientMode == PaymentRecipientMode.ANOTHER_STUDENT) {
            form.verifiedBeneficiary?.studentId.orEmpty()
        } else ownId
        if (beneficiaryId.isBlank() || year == null) {
            _uiState.update { it.copy(paymentForm = it.paymentForm.copy(submitError = "Verify the student and payment period first.")) }
            return
        }
        viewModelScope.launch {
            _uiState.update { it.copy(paymentForm = it.paymentForm.copy(isStartingPaymentAttempt = true, submitError = null)) }
            when (val result = repository.startStudentPaymentAttempt(
                StartPaymentAttemptRequest(beneficiaryId, month, year)
            )) {
                is ApiResult.Success -> {
                    val attempt = result.data
                    _uiState.update { current ->
                        current.copy(paymentForm = current.paymentForm.copy(
                            isStartingPaymentAttempt = false,
                            paymentAttemptId = attempt.attemptId,
                            paymentAttemptExpiresAtMs = attempt.expiresAtEpochMs,
                            hasConfirmedBankTransfer = false
                        ))
                    }
                }
                is ApiResult.Error -> _uiState.update { current ->
                    current.copy(paymentForm = current.paymentForm.copy(
                        isStartingPaymentAttempt = false,
                        submitError = result.message
                    ))
                }
            }
        }
    }

    fun confirmBankTransferPaid() {
        _uiState.update {
            it.copy(
                paymentForm = it.paymentForm.copy(
                    hasConfirmedBankTransfer = true,
                    submitError = null
                )
            )
        }
    }

    fun resetBankTransferConfirmation() {
        _uiState.update {
            it.copy(
                paymentForm = it.paymentForm.copy(
                    hasConfirmedBankTransfer = false
                )
            )
        }
    }

    fun lookupBeneficiaryStudent() {
        val currentState = _uiState.value
        val form = currentState.paymentForm
        val queryId = form.beneficiaryIdInput.trim()
        if (queryId.isBlank()) {
            _uiState.update {
                it.copy(
                    paymentForm = it.paymentForm.copy(
                        isLookingUpBeneficiary = false,
                        verifiedBeneficiary = null,
                        beneficiaryLookupError = "Enter a Student ID to verify."
                    )
                )
            }
            return
        }
        if (!Regex("^[A-Za-z0-9_-]{3,24}$").matches(queryId)) {
            _uiState.update {
                it.copy(
                    paymentForm = it.paymentForm.copy(
                        isLookingUpBeneficiary = false,
                        verifiedBeneficiary = null,
                        beneficiaryLookupError = "Invalid Student ID format. Use 3–24 letters, numbers, '-' or '_'."
                    )
                )
            }
            return
        }
        val billing = currentState.currentBillingState()
        val activeMonth = billing.ethiopianMonth
            ?: currentState.ethiopianCalendar?.month?.takeIf { it in 1..13 }
            ?: form.selectedEthiopianMonth
        val activeYear = billing.ethiopianYear
            ?: currentState.ethiopianCalendar?.year?.takeIf { it > 2000 }
            ?: form.selectedEthiopianYear.trim().toIntOrNull()
        val periodLabel = billing.periodLabel.ifBlank {
            if (activeYear != null) "${PortalJsonParsers.ethiopianMonthName(activeMonth)} $activeYear E.C."
            else PortalJsonParsers.ethiopianMonthName(activeMonth)
        }

        val session = sessionManager.currentSession()
        val ownStudent = currentState.portalData?.student
        val ownId = ownStudent?.studentId?.takeIf { it.isNotBlank() }
            ?: session?.studentId?.takeIf { it.isNotBlank() }
            ?: ""
        if (ownId.isNotBlank() && queryId.equals(ownId, ignoreCase = true)) {
            val ownName = ownStudent?.fullName?.takeIf { it.isNotBlank() && it != "Unnamed Student" }
                ?: session?.displayName?.takeIf { it.isNotBlank() }
                ?: ownId
            if (ownStudent?.status == StudentStatus.INACTIVE) {
                _uiState.update {
                    it.copy(
                        paymentForm = it.paymentForm.copy(
                            isLookingUpBeneficiary = false,
                            verifiedBeneficiary = null,
                            beneficiaryLookupError = "Student $ownName ($ownId) is inactive and cannot receive fee payments."
                        )
                    )
                }
                return
            }
            val ownFee = billing.feeAmount
                ?: currentState.portalData?.monthlyFee
                ?: currentState.feeSettings?.currentFee?.takeIf { it > 0.0 }
            val selfResult = BeneficiaryLookupResult(
                studentId = ownId,
                fullName = ownName,
                belt = ownStudent?.belt?.ifBlank { "White Belt" } ?: "White Belt",
                status = StudentStatus.ACTIVE,
                isActive = true,
                currentBillingPeriod = periodLabel,
                ethiopianMonth = activeMonth,
                ethiopianYear = activeYear,
                monthlyFee = ownFee,
                currency = billing.currency,
                billingStatus = billing.status,
                eligibleForPayment = !billing.isPaymentLocked,
                lockReason = if (billing.isPaymentLocked) billing.statusMessage else ""
            )
            _uiState.update { current ->
                val nextAmount = if (ownFee != null && ownFee > 0.0) {
                    if (ownFee % 1.0 == 0.0) ownFee.toLong().toString() else ownFee.toString()
                } else current.paymentForm.amountInput
                current.copy(
                    paymentForm = current.paymentForm.copy(
                        isLookingUpBeneficiary = false,
                        beneficiaryLookupError = null,
                        verifiedBeneficiary = selfResult,
                        hasConfirmedBankTransfer = false,
                        selectedEthiopianMonth = activeMonth,
                        selectedEthiopianYear = activeYear?.toString() ?: current.paymentForm.selectedEthiopianYear,
                        amountInput = nextAmount
                    )
                )
            }
            return
        }

        viewModelScope.launch {
            _uiState.update {
                it.copy(
                    paymentForm = it.paymentForm.copy(
                        isLookingUpBeneficiary = true,
                        beneficiaryLookupError = null,
                        verifiedBeneficiary = null,
                        hasConfirmedBankTransfer = false,
                        submitError = null
                    )
                )
            }
            when (val res = repository.lookupBeneficiaryStudent(queryId, activeMonth, activeYear)) {
                is ApiResult.Success -> {
                    val rawBen = res.data
                    if (!rawBen.isActive || rawBen.status == StudentStatus.INACTIVE) {
                        _uiState.update {
                            it.copy(
                                paymentForm = it.paymentForm.copy(
                                    isLookingUpBeneficiary = false,
                                    verifiedBeneficiary = null,
                                    beneficiaryLookupError = rawBen.lockReason.ifBlank {
                                        "Student ${rawBen.fullName} (${rawBen.studentId}) is inactive and cannot receive fee payments."
                                    }
                                )
                            )
                        }
                        return@launch
                    }
                    val knownFee = rawBen.monthlyFee?.takeIf { it > 0.0 }
                        ?: currentState.portalData?.monthlyFee?.takeIf { it > 0.0 }
                        ?: currentState.feeSettings?.currentFee?.takeIf { it > 0.0 }
                    val localMatch = if (activeYear != null) {
                        currentState.portalData?.paymentSubmissions.orEmpty().firstOrNull { sub ->
                            BillingPeriodResolver.matchesPeriod(sub, activeMonth, activeYear, rawBen.studentId) &&
                                (sub.status == SubmissionStatus.APPROVED || sub.status == SubmissionStatus.PENDING)
                        }
                    } else null
                    val ben = if (rawBen.billingStatus == BillingCycleStatus.UNPAID && localMatch != null) {
                        val st = if (localMatch.status == SubmissionStatus.APPROVED) BillingCycleStatus.PAID else BillingCycleStatus.PENDING
                        rawBen.copy(
                            monthlyFee = knownFee,
                            billingStatus = st,
                            eligibleForPayment = false,
                            lockReason = if (st == BillingCycleStatus.PAID) {
                                "${rawBen.fullName} has already PAID for ${rawBen.currentBillingPeriod.ifBlank { periodLabel }}."
                            } else {
                                "${rawBen.fullName} already has a PENDING payment receipt for ${rawBen.currentBillingPeriod.ifBlank { periodLabel }}."
                            }
                        )
                    } else {
                        rawBen.copy(
                            monthlyFee = knownFee,
                            currentBillingPeriod = rawBen.currentBillingPeriod.ifBlank { periodLabel }
                        )
                    }
                    _uiState.update { current ->
                        val nextAmount = if (knownFee != null && knownFee > 0.0) {
                            if (knownFee % 1.0 == 0.0) knownFee.toLong().toString()
                            else knownFee.toString()
                        } else {
                            current.paymentForm.amountInput
                        }
                        current.copy(
                            paymentForm = current.paymentForm.copy(
                                isLookingUpBeneficiary = false,
                                beneficiaryLookupError = null,
                                verifiedBeneficiary = ben,
                                amountInput = nextAmount
                            )
                        )
                    }
                }
                is ApiResult.Error -> {
                    val errorMsg = if (res.isUnauthorized || res.statusCode == 401) {
                        "Authentication required. Please sign in again."
                    } else {
                        res.message
                    }
                    _uiState.update {
                        it.copy(
                            paymentForm = it.paymentForm.copy(
                                isLookingUpBeneficiary = false,
                                beneficiaryLookupError = errorMsg,
                                verifiedBeneficiary = null
                            )
                        )
                    }
                }
            }
        }
    }

    fun onEvidenceFileSelected(
        fileName: String,
        mimeType: String,
        bytes: ByteArray?
    ) {
        if (bytes == null || bytes.isEmpty()) {
            _uiState.update {
                it.copy(paymentForm = it.paymentForm.copy(submitError = "Could not read selected receipt file."))
            }
            return
        }
        val normalizedMime = mimeType.trim().lowercase()
        val lowerName = fileName.lowercase()
        val isPdf = normalizedMime.contains("pdf") || lowerName.endsWith(".pdf")
        if (isPdf) {
            _uiState.update {
                it.copy(
                    paymentForm = it.paymentForm.copy(
                        submitError = "PDF files are not accepted. Please attach a payment screenshot image (JPG, PNG, or WEBP)."
                    )
                )
            }
            return
        }
        val extValid = lowerName.endsWith(".jpg") || lowerName.endsWith(".jpeg") ||
            lowerName.endsWith(".png") || lowerName.endsWith(".webp")
        if (normalizedMime !in ALLOWED_MIME_TYPES && !extValid) {
            _uiState.update {
                it.copy(
                    paymentForm = it.paymentForm.copy(
                        submitError = "Unsupported file type. Select a JPG, PNG, or WEBP screenshot image."
                    )
                )
            }
            return
        }
        if (bytes.size > MAX_EVIDENCE_BYTES) {
            _uiState.update {
                it.copy(
                    paymentForm = it.paymentForm.copy(
                        submitError = "File is too large. Maximum receipt size is 10 MB."
                    )
                )
            }
            return
        }
        _uiState.update {
            it.copy(
                paymentForm = it.paymentForm.copy(
                    selectedFileName = fileName,
                    selectedMimeType = if (normalizedMime.isNotBlank()) normalizedMime else "image/jpeg",
                    selectedFileBytes = bytes,
                    submitError = null,
                    submitSuccess = null
                )
            )
        }
    }

    fun onEvidenceFileError(message: String) {
        _uiState.update {
            it.copy(paymentForm = it.paymentForm.copy(submitError = message))
        }
    }

    fun clearSelectedFile() {
        _uiState.update {
            it.copy(
                paymentForm = it.paymentForm.copy(
                    selectedFileName = "",
                    selectedMimeType = "",
                    selectedFileBytes = null
                )
            )
        }
    }

    fun onReceivedMessageChange(value: String) {
        val extractedRef = extractTransactionReference(value)
        _uiState.update { current ->
            val nextRef = if (current.paymentForm.bankReference.isBlank() && !extractedRef.isNullOrBlank()) {
                extractedRef
            } else {
                current.paymentForm.bankReference
            }
            current.copy(
                paymentForm = current.paymentForm.copy(
                    receivedMessage = value,
                    bankReference = nextRef,
                    submitError = null,
                    submitSuccess = null
                )
            )
        }
    }

    private fun extractTransactionReference(message: String): String? {
        val clean = message.trim()
        if (clean.length < 4) return null
        val patterns = listOf(
            Regex("""\b(FT[A-Z0-9]{6,20})\b""", RegexOption.IGNORE_CASE),
            Regex("""\b(TXN[A-Z0-9_-]{4,24})\b""", RegexOption.IGNORE_CASE),
            Regex("""(?:ref(?:erence)?|txn|transaction|id)\s*[:#no.\-]*\s*([A-Z0-9][A-Z0-9_-]{4,24})""", RegexOption.IGNORE_CASE)
        )
        for (regex in patterns) {
            val match = regex.find(clean)?.groupValues?.getOrNull(1)?.trim()
            if (!match.isNullOrBlank() && match.length >= 4) return match.uppercase()
        }
        return null
    }

    fun onBankReferenceChange(value: String) {
        _uiState.update {
            it.copy(
                paymentForm = it.paymentForm.copy(
                    bankReference = value,
                    submitError = null,
                    submitSuccess = null
                )
            )
        }
    }

    fun onAmountInputChange(value: String) {
        _uiState.update {
            it.copy(
                paymentForm = it.paymentForm.copy(
                    amountInput = value,
                    submitError = null,
                    submitSuccess = null
                )
            )
        }
    }

    fun onEthiopianMonthChange(month: Int) {
        if (month !in 1..13) return
        _uiState.update {
            it.copy(
                paymentForm = it.paymentForm.copy(
                    selectedEthiopianMonth = month,
                    paymentAttemptId = "",
                    paymentAttemptExpiresAtMs = 0L,
                    hasConfirmedBankTransfer = false,
                    submitError = null,
                    submitSuccess = null
                )
            )
        }
    }

    fun onEthiopianYearChange(year: String) {
        _uiState.update {
            it.copy(
                paymentForm = it.paymentForm.copy(
                    selectedEthiopianYear = year.filter { ch -> ch.isDigit() }.take(4),
                    paymentAttemptId = "",
                    paymentAttemptExpiresAtMs = 0L,
                    hasConfirmedBankTransfer = false,
                    submitError = null,
                    submitSuccess = null
                )
            )
        }
    }

    fun onNotesInputChange(notes: String) {
        _uiState.update {
            it.copy(paymentForm = it.paymentForm.copy(notesInput = notes))
        }
    }

    fun requestSubmitConfirmation() {
        val error = validateSubmissionForm()
        if (error != null) {
            _uiState.update {
                it.copy(paymentForm = it.paymentForm.copy(submitError = error, showConfirmationDialog = false))
            }
            return
        }
        _uiState.update {
            it.copy(paymentForm = it.paymentForm.copy(submitError = null, showConfirmationDialog = true))
        }
    }

    fun dismissSubmitConfirmation() {
        _uiState.update {
            it.copy(paymentForm = it.paymentForm.copy(showConfirmationDialog = false))
        }
    }

    fun submitPaymentEvidence() {
        val error = validateSubmissionForm()
        if (error != null) {
            _uiState.update {
                it.copy(paymentForm = it.paymentForm.copy(submitError = error, showConfirmationDialog = false))
            }
            return
        }
        val state = _uiState.value
        val form = state.paymentForm
        val trimmedMessage = form.receivedMessage.trim()
        val effectiveRef = form.bankReference.trim().ifBlank {
            extractTransactionReference(trimmedMessage).orEmpty()
        }
        val safeRefForName = effectiveRef.replace(Regex("[^A-Za-z0-9_-]"), "").take(24).ifBlank { "msg" }
        val imageBytes = form.selectedFileBytes
        val useImage = imageBytes != null && imageBytes.isNotEmpty()
        val uploadBytes = if (useImage) imageBytes else trimmedMessage.toByteArray(Charsets.UTF_8)
        val uploadFileName = if (useImage) {
            form.selectedFileName.ifBlank { "receipt.jpg" }
        } else {
            "payment_message_${safeRefForName}.txt"
        }
        val uploadMimeType = if (useImage) {
            form.selectedMimeType.ifBlank { "image/jpeg" }
        } else {
            "text/plain"
        }
        val combinedNotes = buildString {
            if (trimmedMessage.isNotBlank()) {
                append("SMS / Confirmation: ")
                append(trimmedMessage)
            }
            if (form.notesInput.isNotBlank()) {
                if (isNotEmpty()) append("\n")
                append(form.notesInput.trim())
            }
        }
        val yearInt = form.selectedEthiopianYear.trim().toInt()
        val parsedAmount = if (form.amountInput.isNotBlank()) {
            form.amountInput.trim().toDouble()
        } else {
            form.verifiedBeneficiary?.monthlyFee ?: state.portalData?.monthlyFee
        }
        val ownId = state.portalData?.student?.studentId?.takeIf { it.isNotBlank() }
            ?: sessionManager.currentSession()?.studentId.orEmpty()
        val rawThirdParty = form.recipientMode == PaymentRecipientMode.ANOTHER_STUDENT
        val benStudentId = if (rawThirdParty) form.verifiedBeneficiary?.studentId else ownId
        val benName = if (rawThirdParty) form.verifiedBeneficiary?.fullName else state.portalData?.student?.fullName
        val isThirdParty = rawThirdParty && !(ownId.isNotBlank() && benStudentId.equals(ownId, ignoreCase = true))

        viewModelScope.launch {
            _uiState.update {
                it.copy(
                    paymentForm = it.paymentForm.copy(
                        showConfirmationDialog = false,
                        isSubmitting = true,
                        submitError = null,
                        submitSuccess = null
                    )
                )
            }
            val request = PaymentEvidenceSubmissionRequest(
                fileBytes = uploadBytes,
                fileName = uploadFileName,
                mimeType = uploadMimeType,
                bankReference = effectiveRef,
                paymentAttemptId = form.paymentAttemptId,
                amount = parsedAmount,
                ethiopianMonth = form.selectedEthiopianMonth,
                ethiopianYear = yearInt,
                notes = combinedNotes,
                payerStudentId = ownId.takeIf { it.isNotBlank() },
                beneficiaryStudentId = benStudentId,
                beneficiaryName = benName,
                isThirdPartyPayment = isThirdParty
            )
            when (val res = repository.submitPaymentEvidence(request)) {
                is ApiResult.Success -> {
                    val created = res.data
                    val periodLabel = created.billingPeriodLabel.ifBlank {
                        "${PortalJsonParsers.ethiopianMonthName(form.selectedEthiopianMonth)} $yearInt E.C."
                    }
                    val targetDesc = if (isThirdParty && !benName.isNullOrBlank()) {
                        " for $benName (${benStudentId.orEmpty()})"
                    } else ""
                    _uiState.update { current ->
                        val prevPortal = current.portalData
                        val updatedPortal = prevPortal?.copy(
                            paymentSubmissions = listOf(created) + prevPortal.paymentSubmissions.filterNot {
                                it.id == created.id && it.id.isNotBlank()
                            }
                        )
                        current.copy(
                            portalData = updatedPortal,
                            paymentForm = PaymentEvidenceFormState(
                                selectedEthiopianMonth = form.selectedEthiopianMonth,
                                selectedEthiopianYear = form.selectedEthiopianYear,
                                amountInput = form.amountInput,
                                submitSuccess = "Receipt sent$targetDesc for $periodLabel. Status: PENDING review."
                            )
                        )
                    }
                    (repository.getStudentPortal() as? ApiResult.Success)?.data?.let { fresh ->
                        _uiState.update { it.copy(portalData = fresh) }
                    }
                }
                is ApiResult.Error -> {
                    val friendly = if (res.statusCode == 409) {
                        res.message.ifBlank {
                            "Already paid or pending for this month."
                        }
                    } else {
                        res.message
                    }
                    _uiState.update {
                        it.copy(
                            paymentForm = it.paymentForm.copy(
                                isSubmitting = false,
                                submitError = friendly
                            )
                        )
                    }
                    if (res.statusCode == 409) {
                        (repository.getStudentPortal() as? ApiResult.Success)?.data?.let { fresh ->
                            _uiState.update { it.copy(portalData = fresh) }
                        }
                    }
                }
            }
        }
    }

    private fun validateSubmissionForm(): String? {
        if (!permissions.canSubmitPaymentEvidence) {
            return "Only student accounts can submit payment evidence."
        }
        val state = _uiState.value
        state.accountRestrictedMessage?.let { return it }
        val form = state.paymentForm
        if (form.paymentAttemptId.isBlank() || form.paymentAttemptExpiresAtMs <= state.clockMillis) {
            return "Start the 30-minute payment window before transferring and submitting your receipt."
        }
        if (form.recipientMode == PaymentRecipientMode.ANOTHER_STUDENT) {
            val ben = form.verifiedBeneficiary
                ?: return "Verify the beneficiary Student ID before submitting payment."
            if (!ben.isActive || ben.status == StudentStatus.INACTIVE) {
                return "Student ${ben.fullName} (${ben.studentId}) is inactive and cannot receive fee payments."
            }
        }
        val lockReason = state.selectedPeriodLockReason()
        if (lockReason != null) {
            return lockReason
        }
        val bytes = form.selectedFileBytes
        val hasImage = bytes != null && bytes.isNotEmpty()
        val trimmedMessage = form.receivedMessage.trim()
        val hasMessage = trimmedMessage.length >= 6
        if (!hasImage && !hasMessage) {
            return "Enter your received payment message or attach a screenshot image."
        }
        val effectiveRef = form.bankReference.trim().ifBlank {
            extractTransactionReference(trimmedMessage).orEmpty()
        }
        if (effectiveRef.length < 3) {
            return "Enter a valid bank or transfer reference number."
        }
        val yearInt = form.selectedEthiopianYear.trim().toIntOrNull()
        if (yearInt == null || yearInt < 2010 || yearInt > 2100) {
            return "Enter a valid 4-digit Ethiopian year (e.g. 2019)."
        }
        if (form.amountInput.isNotBlank()) {
            val v = form.amountInput.trim().toDoubleOrNull()
            if (v == null || v <= 0.0) {
                return "Enter a valid payment amount in ETB."
            }
        }
        return null
    }

    fun selectNotification(notification: AcademyNotification?) {
        _uiState.update { it.copy(selectedNotification = notification, notificationActionError = null) }
        if (notification != null && !notification.isRead) {
            markNotificationRead(notification.id)
        }
    }

    fun markNotificationRead(notificationId: String) {
        viewModelScope.launch {
            _uiState.update { state ->
                val updatedExplicit = state.notifications.map {
                    if (it.id == notificationId) it.copy(isRead = true) else it
                }
                val updatedPortal = state.portalData?.let { p ->
                    p.copy(notifications = p.notifications.map { if (it.id == notificationId) it.copy(isRead = true) else it })
                }
                val updatedSelected = state.selectedNotification?.let {
                    if (it.id == notificationId) it.copy(isRead = true) else it
                }
                state.copy(
                    notifications = updatedExplicit,
                    portalData = updatedPortal,
                    selectedNotification = updatedSelected
                )
            }
            if (!notificationId.startsWith("pay_notif_")) {
                val res = repository.markNotificationRead(notificationId)
                if (res is ApiResult.Error && res.statusCode !in listOf(404, 501)) {
                    _uiState.update { it.copy(notificationActionError = res.message) }
                }
            }
        }
    }

    fun markAllNotificationsRead() {
        viewModelScope.launch {
            _uiState.update { state ->
                val updatedExplicit = state.notifications.map { it.copy(isRead = true) }
                val updatedPortal = state.portalData?.let { p ->
                    p.copy(notifications = p.notifications.map { it.copy(isRead = true) })
                }
                state.copy(
                    notifications = updatedExplicit,
                    portalData = updatedPortal,
                    notificationActionError = null
                )
            }
            val res = repository.markAllNotificationsRead()
            if (res is ApiResult.Error && res.statusCode !in listOf(404, 501)) {
                _uiState.update { it.copy(notificationActionError = res.message) }
            }
        }
    }

    val biometricUnlockEnabled: StateFlow<Boolean>
        get() = sessionManager.biometricUnlockEnabled

    fun toggleEthiopianCalendar(enabled: Boolean) {
        viewModelScope.launch {
            runCatching { sessionManager.setEthiopianCalendarEnabled(enabled) }
                .onFailure { _uiState.update { s -> s.copy(settingsSaveError = "Couldn't save. Try again.") } }
        }
    }

    fun toggleLanguage(code: String) {
        viewModelScope.launch {
            runCatching { sessionManager.setLanguageCode(code) }
                .onFailure { _uiState.update { s -> s.copy(settingsSaveError = "Couldn't save. Try again.") } }
        }
    }

    fun setThemeMode(mode: String) {
        viewModelScope.launch {
            runCatching { sessionManager.setThemeMode(mode) }
                .onFailure { _uiState.update { s -> s.copy(settingsSaveError = "Couldn't save. Try again.") } }
        }
    }

    fun updateNotificationPreferences(prefs: com.example.core.auth.NotificationPreferences) {
        viewModelScope.launch {
            runCatching { sessionManager.setNotificationPreferences(prefs) }
                .onFailure { _uiState.update { s -> s.copy(settingsSaveError = "Couldn't save. Try again.") } }
        }
    }

    fun setBiometricUnlockEnabled(enabled: Boolean) {
        viewModelScope.launch {
            runCatching { sessionManager.setBiometricUnlockEnabled(enabled) }
                .onFailure { _uiState.update { s -> s.copy(settingsSaveError = "Couldn't save. Try again.") } }
        }
    }

    fun clearSettingsSaveError() {
        _uiState.update { it.copy(settingsSaveError = null) }
    }

    fun clearProfileEditMessages() {
        _uiState.update { it.copy(profileEditError = null, profileEditSuccess = null) }
    }

    fun submitAuthorizedProfileEdit(
        phone: String,
        emergencyContact: String,
        emergencyPhone: String
    ) {
        if (!permissions.canViewOwnPortal) {
            _uiState.update {
                it.copy(profileEditError = "Profile editing is restricted to authenticated student accounts.")
            }
            return
        }
        val cleanPhone = phone.trim()
        val cleanEmergencyName = emergencyContact.trim()
        val cleanEmergencyPhone = emergencyPhone.trim()
        if (cleanPhone.length < 7) {
            _uiState.update {
                it.copy(profileEditError = "Enter a valid phone number before saving.")
            }
            return
        }
        if (cleanEmergencyName.isNotBlank() && cleanEmergencyPhone.length < 7) {
            _uiState.update {
                it.copy(profileEditError = "Enter a valid emergency phone number.")
            }
            return
        }
        viewModelScope.launch {
            _uiState.update {
                it.copy(profileEditIsSubmitting = true, profileEditError = null, profileEditSuccess = null)
            }
            when (val res = repository.updateOwnStudentProfile(cleanPhone, cleanEmergencyName, cleanEmergencyPhone)) {
                is ApiResult.Success -> {
                    _uiState.update { state ->
                        val updatedPortal = state.portalData?.copy(student = res.data)
                        state.copy(
                            portalData = updatedPortal,
                            profileEditIsSubmitting = false,
                            profileEditSuccess = "Authorized contact details updated."
                        )
                    }
                }
                is ApiResult.Error -> {
                    _uiState.update {
                        it.copy(
                            profileEditIsSubmitting = false,
                            profileEditError = res.message
                        )
                    }
                }
            }
        }
    }

    fun logout() {
        viewModelScope.launch {
            sessionManager.logout()
        }
    }

    class Factory(
        private val repository: AcademyRepository,
        private val sessionManager: SessionManager,
        private val permissions: RolePermissions = RolePermissions.forRole(AcademyRole.STUDENT)
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return StudentPortalViewModel(repository, sessionManager, permissions) as T
        }
    }
}
