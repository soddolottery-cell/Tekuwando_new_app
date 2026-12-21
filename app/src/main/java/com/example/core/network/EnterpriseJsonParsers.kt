package com.example.core.network

import org.json.JSONArray
import org.json.JSONObject

object EnterpriseJsonParsers {

    fun parseBeneficiaryLookup(rawBody: String): BeneficiaryLookupResult {
        val root = JSONObject(rawBody.trim())
        val obj = root.optJSONObject("recipient")
            ?: root.optJSONObject("beneficiary")
            ?: root.optJSONObject("student")
            ?: root.optJSONObject("data")?.optJSONObject("recipient")
            ?: root.optJSONObject("data")?.optJSONObject("beneficiary")
            ?: root.optJSONObject("data")?.optJSONObject("student")
            ?: root.optJSONObject("data")
            ?: root

        val studentId = obj.firstNonBlank("studentId", "student_id", "code", "id") ?: ""
        val fullName = obj.firstNonBlank("fullName", "full_name", "name", "studentName") ?: "Verified Student"
        val belt = obj.firstNonBlank("belt", "beltLevel", "rank", "currentBelt") ?: "White Belt"
        val studentStatusRaw = obj.firstNonBlank("accountStatus", "membershipStatus", "studentStatus")
            ?: obj.firstNonBlank("status")?.takeIf {
                it.equals("active", ignoreCase = true) ||
                    it.equals("inactive", ignoreCase = true) ||
                    it.equals("terminated", ignoreCase = true) ||
                    it.equals("disabled", ignoreCase = true) ||
                    it.equals("suspended", ignoreCase = true)
            }
        val explicitIsActive = obj.optTruth("isActive", "is_active", "active")
        val resolvedStatus = StudentStatus.fromApi(studentStatusRaw, explicitIsActive)
        val isActive = resolvedStatus == StudentStatus.ACTIVE && explicitIsActive != false

        val ethMonth = obj.optIntOrNull("ethiopianMonth", "ethMonth", "month")
        val ethYear = obj.optIntOrNull("ethiopianYear", "ethYear", "year")
        val period = obj.firstNonBlank("currentBillingPeriod", "billingPeriod", "period")
            ?: if (ethMonth != null && ethYear != null) {
                "${PortalJsonParsers.ethiopianMonthName(ethMonth)} $ethYear E.C."
            } else {
                ""
            }
        val monthlyFee = obj.optDoubleOrNull("monthlyFee", "amount", "fee", "monthlyFeeETB")
        val currency = obj.firstNonBlank("currency") ?: "ETB"
        val statusRaw = obj.firstNonBlank("billingStatus", "paymentStatus")
            ?: obj.firstNonBlank("status")?.takeUnless {
                it.equals("active", ignoreCase = true) ||
                    it.equals("inactive", ignoreCase = true) ||
                    it.equals("terminated", ignoreCase = true)
            }
        val billingStatus = BillingCycleStatus.fromRaw(statusRaw) ?: BillingCycleStatus.UNPAID
        val rawEligible = if (obj.has("eligibleForPayment") && !obj.isNull("eligibleForPayment")) {
            obj.optBoolean("eligibleForPayment")
        } else {
            billingStatus == BillingCycleStatus.UNPAID
        }
        val eligible = isActive && rawEligible
        val lockReason = if (!isActive) {
            obj.firstNonBlank("lockReason", "reason", "message")
                ?: "Student $fullName ($studentId) is ${resolvedStatus.label.lowercase()} and cannot receive fee payments."
        } else {
            obj.firstNonBlank("lockReason", "reason", "message") ?: when (billingStatus) {
                BillingCycleStatus.PAID -> "$fullName has already PAID for $period."
                BillingCycleStatus.PENDING -> "$fullName already has a PENDING payment receipt for $period."
                BillingCycleStatus.UNPAID -> ""
            }
        }
        val existingSummary = obj.firstNonBlank("existingSubmissionSummary", "existingSummary") ?: ""

        return BeneficiaryLookupResult(
            studentId = studentId,
            fullName = fullName,
            belt = belt,
            status = if (isActive) StudentStatus.ACTIVE else resolvedStatus,
            isActive = isActive,
            currentBillingPeriod = period,
            ethiopianMonth = ethMonth,
            ethiopianYear = ethYear,
            monthlyFee = monthlyFee,
            currency = currency,
            billingStatus = billingStatus,
            eligibleForPayment = eligible,
            lockReason = lockReason,
            existingSubmissionSummary = existingSummary
        )
    }

    fun parseDuplicateAuditLogs(rawBody: String): List<DuplicatePaymentAuditEntry> {
        val trimmed = rawBody.trim()
        if (trimmed.isBlank()) return emptyList()
        val arr = if (trimmed.startsWith("[")) {
            JSONArray(trimmed)
        } else {
            val root = JSONObject(trimmed)
            val dataObj = root.optJSONObject("data")
            root.optJSONArray("logs")
                ?: root.optJSONArray("duplicates")
                ?: dataObj?.optJSONArray("logs")
                ?: dataObj?.optJSONArray("duplicates")
                ?: JSONArray()
        }
        return buildList {
            for (i in 0 until arr.length()) {
                val o = arr.optJSONObject(i) ?: continue
                add(
                    DuplicatePaymentAuditEntry(
                        id = o.firstNonBlank("id") ?: i.toString(),
                        attemptedAt = o.firstNonBlank("created_at", "createdAt", "attemptedAt") ?: "",
                        payerStudentId = o.firstNonBlank("payer_student_id", "payerStudentId") ?: "",
                        payerName = o.firstNonBlank("payer_name", "payerName") ?: "",
                        beneficiaryStudentId = o.firstNonBlank("beneficiary_student_id", "beneficiaryStudentId") ?: "",
                        beneficiaryName = o.firstNonBlank("beneficiary_name", "beneficiaryName") ?: "",
                        billingPeriodLabel = o.firstNonBlank("billing_period_label", "billingPeriodLabel") ?: "",
                        bankReference = o.firstNonBlank("bank_reference", "bankReference") ?: "",
                        reason = o.firstNonBlank("reason") ?: "Duplicate monthly fee attempt blocked"
                    )
                )
            }
        }
    }

    fun parseOnlineExamsList(rawBody: String): List<OnlineExam> {
        val trimmed = rawBody.trim()
        if (trimmed.isBlank()) return emptyList()
        val arr = if (trimmed.startsWith("[")) {
            JSONArray(trimmed)
        } else {
            val root = JSONObject(trimmed)
            val dataObj = root.optJSONObject("data")
            root.optJSONArray("exams")
                ?: root.optJSONArray("availableExams")
                ?: dataObj?.optJSONArray("exams")
                ?: dataObj?.optJSONArray("availableExams")
                ?: root.optJSONArray("data")
                ?: JSONArray()
        }
        return parseOnlineExamsArray(arr)
    }

    fun parseOnlineExamsArray(arr: JSONArray): List<OnlineExam> {
        return buildList {
            for (i in 0 until arr.length()) {
                val o = arr.optJSONObject(i) ?: continue
                add(parseOnlineExamObject(o))
            }
        }
    }

    fun parseOnlineExamObject(o: JSONObject): OnlineExam {
        val id = o.firstNonBlank("id", "examId", "exam_id") ?: ""
        val status = OnlineExamStatus.fromRaw(o.firstNonBlank("status", "attemptStatus", "attempt_status"))
        val hasSubmitted = o.optTruth("hasSubmittedAttempt", "has_submitted_attempt") ?: (status == OnlineExamStatus.SUBMITTED)
        val isPublished = o.optTruth("isPublished", "is_published", "published") ?: true
        val isClosed = o.optTruth("isClosed", "is_closed", "closed") ?: false
        val isArchived = o.optTruth("isArchived", "is_archived", "archived") ?: false
        val inlineQsArr = o.optJSONArray("questions")
        val inlineQuestions = if (inlineQsArr != null) parseQuestionsArray(inlineQsArr, includeCorrectAnswer = false) else emptyList()
        val parsedTotalQs = o.optIntOrNull("totalQuestions", "total_questions", "questionCount") ?: 0
        val serverEpoch = o.optLong("serverEpochMs", 0L).takeIf { it > 0L }
            ?: o.firstNonBlank("serverTime", "server_time")?.let { AnnouncementTimeUtils.parseTimestampEpochMs(it) }

        return OnlineExam(
            id = id,
            title = o.firstNonBlank("title", "examTitle") ?: "Academy Examination",
            category = o.firstNonBlank("category", "examCategory") ?: "Belt Theory",
            targetBelt = o.firstNonBlank("targetBelt", "target_belt", "belt") ?: "",
            instructions = o.firstNonBlank("instructions", "description") ?: "",
            startAt = o.firstNonBlank("startAt", "start_at") ?: "",
            closeAt = o.firstNonBlank("closeAt", "close_at") ?: "",
            durationMinutes = o.optIntOrNull("durationMinutes", "duration_minutes", "duration") ?: 30,
            totalQuestions = if (parsedTotalQs > 0) parsedTotalQs else inlineQuestions.size,
            totalMarks = o.optIntOrNull("totalMarks", "total_marks", "maxMarks") ?: 100,
            passingMarks = o.optIntOrNull("passingMarks", "passing_marks", "passScore") ?: 60,
            status = status,
            isPublished = isPublished,
            attemptId = o.firstNonBlank("attemptId", "attempt_id") ?: "",
            remainingSeconds = o.optLong("remainingSeconds", 0L),
            hasSubmittedAttempt = hasSubmitted,
            isClosed = isClosed,
            isArchived = isArchived,
            eligibleGroups = o.firstNonBlank("eligibleGroups", "eligible_groups", "targetGroup", "trainingGroup") ?: "",
            eligibleStudentIds = o.firstNonBlank("eligibleStudentIds", "eligible_student_ids", "studentIds") ?: "",
            attemptCount = o.optIntOrNull("attemptCount", "attempt_count") ?: 0,
            submittedCount = o.optIntOrNull("submittedCount", "submitted_count") ?: 0,
            inProgressCount = o.optIntOrNull("inProgressCount", "in_progress_count") ?: 0,
            eligibleCount = o.optIntOrNull("eligibleCount", "eligible_count") ?: 0,
            serverEpochMs = serverEpoch,
            inlineQuestions = inlineQuestions
        )
    }

    fun parseExamAttemptSession(rawBody: String): ExamAttemptSession {
        val root = JSONObject(rawBody.trim())
        val attemptObj = root.optJSONObject("attempt")
            ?: root.optJSONObject("data")?.optJSONObject("attempt")
            ?: root.optJSONObject("data")
            ?: root
        val examObj = attemptObj.optJSONObject("exam")
            ?: root.optJSONObject("exam")
            ?: JSONObject()

        val exam = if (examObj.length() > 0) parseOnlineExamObject(examObj) else parseOnlineExamObject(attemptObj)
        val questionsArr = attemptObj.optJSONArray("questions")
            ?: root.optJSONArray("questions")
            ?: JSONArray()
        val savedObj = attemptObj.optJSONObject("savedAnswers") ?: JSONObject()
        val savedMap = linkedMapOf<String, String>()
        val keys = savedObj.keys()
        while (keys.hasNext()) {
            val k = keys.next()
            savedMap[k] = savedObj.optString(k, "")
        }

        val questions = parseQuestionsArray(questionsArr, includeCorrectAnswer = false, savedMap = savedMap)

        val startedAtStr = attemptObj.firstNonBlank("startedAt", "started_at") ?: ""
        val expiresAtStr = attemptObj.firstNonBlank("expiresAt", "expires_at") ?: ""
        val serverEpoch = attemptObj.optLong("serverEpochMs", 0L).takeIf { it > 0L }
            ?: root.optLong("serverEpochMs", 0L).takeIf { it > 0L }
            ?: attemptObj.firstNonBlank("serverTime", "server_time")?.let { AnnouncementTimeUtils.parseTimestampEpochMs(it) }
            ?: root.firstNonBlank("serverTime", "server_time")?.let { AnnouncementTimeUtils.parseTimestampEpochMs(it) }

        val expiresMs = attemptObj.optLong("expiresAtEpochMs", 0L).takeIf { it > 0L }
            ?: AnnouncementTimeUtils.parseTimestampEpochMs(expiresAtStr)
            ?: 0L

        val explicitRemaining = when {
            attemptObj.has("remainingSeconds") && !attemptObj.isNull("remainingSeconds") ->
                attemptObj.optLong("remainingSeconds", -1L).takeIf { it >= 0L }
            root.has("remainingSeconds") && !root.isNull("remainingSeconds") ->
                root.optLong("remainingSeconds", -1L).takeIf { it >= 0L }
            else -> null
        }

        val effectiveServerNow = serverEpoch ?: System.currentTimeMillis()
        val remainingSec = when {
            explicitRemaining != null -> explicitRemaining
            expiresMs > 0L -> ((expiresMs - effectiveServerNow) / 1000L).coerceAtLeast(0L)
            else -> (exam.durationMinutes * 60L).coerceAtLeast(0L)
        }
        val finalExpiresMs = if (expiresMs > 0L) expiresMs else (effectiveServerNow + remainingSec * 1000L)

        return ExamAttemptSession(
            attemptId = attemptObj.firstNonBlank("attemptId", "id") ?: "",
            exam = exam.copy(totalQuestions = if (exam.totalQuestions > 0) exam.totalQuestions else questions.size),
            startedAt = startedAtStr,
            expiresAt = expiresAtStr,
            expiresAtEpochMs = finalExpiresMs,
            remainingSeconds = remainingSec,
            questions = questions,
            savedAnswers = savedMap,
            serverEpochMs = serverEpoch
        )
    }

    fun buildExamAnswersJson(answers: Map<String, String>): String {
        val ansObj = JSONObject().apply {
            answers.forEach { (qId, ans) -> put(qId, ans) }
        }
        return JSONObject().apply {
            put("answers", ansObj)
        }.toString()
    }

    fun parseExamSubmissionReceipt(rawBody: String, fallbackExamId: String, fallbackAttemptId: String): ExamSubmissionReceipt {
        val trimmed = rawBody.trim()
        if (trimmed.isEmpty()) {
            return ExamSubmissionReceipt(attemptId = fallbackAttemptId, examId = fallbackExamId)
        }
        val root = JSONObject(trimmed)
        val obj = root.optJSONObject("receipt")
            ?: root.optJSONObject("attempt")
            ?: root.optJSONObject("data")?.optJSONObject("receipt")
            ?: root.optJSONObject("data")
            ?: root
        return ExamSubmissionReceipt(
            attemptId = obj.firstNonBlank("attemptId", "id") ?: fallbackAttemptId,
            examId = obj.firstNonBlank("examId") ?: fallbackExamId,
            submittedAt = obj.firstNonBlank("submittedAt", "submitted_at") ?: "",
            status = obj.firstNonBlank("status") ?: "submitted",
            published = obj.optBoolean("published", false),
            scoreObtained = obj.optDoubleOrNull("scoreObtained", "finalScore", "autoScore"),
            totalMarks = obj.optDoubleOrNull("totalMarks"),
            passingMarks = obj.optDoubleOrNull("passingMarks"),
            percentage = obj.optDoubleOrNull("percentage"),
            passed = if (obj.has("passed") && !obj.isNull("passed")) obj.optBoolean("passed") else null,
            message = obj.firstNonBlank("message")
                ?: "Examination submitted. Official results will appear once published by the Administrator."
        )
    }

    fun parseDetailedExamResultsList(rawBody: String): List<StudentExamResult> {
        val trimmed = rawBody.trim()
        if (trimmed.isBlank()) return emptyList()
        val arr = if (trimmed.startsWith("[")) {
            JSONArray(trimmed)
        } else {
            val root = JSONObject(trimmed)
            val dataObj = root.optJSONObject("data")
            root.optJSONArray("examResults")
                ?: root.optJSONArray("results")
                ?: root.optJSONArray("exams")
                ?: dataObj?.optJSONArray("examResults")
                ?: dataObj?.optJSONArray("results")
                ?: JSONArray()
        }
        return PortalJsonParsers.parseExamResultsArray(arr)
    }

    fun parseNotificationsResponse(rawBody: String): List<AcademyNotification> {
        val trimmed = rawBody.trim()
        if (trimmed.isBlank()) return emptyList()
        val arr = if (trimmed.startsWith("[")) {
            JSONArray(trimmed)
        } else {
            val root = JSONObject(trimmed)
            val dataObj = root.optJSONObject("data")
            root.optJSONArray("notifications")
                ?: dataObj?.optJSONArray("notifications")
                ?: root.optJSONArray("items")
                ?: JSONArray()
        }
        return PortalJsonParsers.parseNotificationsArray(arr)
    }

    fun buildAdminExamDraftJson(draft: AdminExamDraft): String {
        return JSONObject().apply {
            put("title", draft.title.trim())
            put("category", draft.category.trim())
            put("targetBelt", draft.targetBelt.trim())
            put("instructions", draft.instructions.trim())
            put("startAt", draft.startAt.trim())
            put("closeAt", draft.closeAt.trim())
            put("durationMinutes", draft.durationMinutes)
            put("totalMarks", draft.totalMarks)
            put("passingMarks", draft.passingMarks)
            put("isPublished", draft.isPublished)
            if (draft.eligibleGroups.isNotBlank()) {
                put("eligibleGroups", draft.eligibleGroups.trim())
            }
            if (draft.eligibleStudentIds.isNotBlank()) {
                put("eligibleStudentIds", draft.eligibleStudentIds.trim())
            }
            put("isClosed", draft.isClosed)
        }.toString()
    }

    fun buildAdminQuestionDraftJson(draft: AdminQuestionDraft): String {
        return JSONObject().apply {
            put("questionText", draft.questionText.trim())
            put("type", draft.type.apiValue)
            put("options", JSONArray(draft.options))
            put("correctAnswer", draft.correctAnswer.trim())
            put("marks", draft.marks)
            put("orderIndex", draft.orderIndex)
        }.toString()
    }

    fun parseAdminExamQuestions(rawBody: String): List<ExamQuestion> {
        val trimmed = rawBody.trim()
        if (trimmed.isBlank()) return emptyList()
        val arr = if (trimmed.startsWith("[")) {
            JSONArray(trimmed)
        } else {
            val root = JSONObject(trimmed)
            val dataObj = root.optJSONObject("data")
            root.optJSONArray("questions")
                ?: dataObj?.optJSONArray("questions")
                ?: root.optJSONObject("exam")?.optJSONArray("questions")
                ?: JSONArray()
        }
        return parseQuestionsArray(arr, includeCorrectAnswer = true)
    }

    private fun parseQuestionsArray(
        arr: JSONArray,
        includeCorrectAnswer: Boolean,
        savedMap: MutableMap<String, String>? = null
    ): List<ExamQuestion> {
        return buildList {
            for (i in 0 until arr.length()) {
                val q = arr.optJSONObject(i) ?: continue
                val qId = q.firstNonBlank("id", "questionId", "question_id") ?: i.toString()
                val type = QuestionType.fromRaw(q.firstNonBlank("type", "questionType", "question_type"))
                val optionsArr = q.optJSONArray("options") ?: runCatching {
                    JSONArray(q.optString("options_json", "[]"))
                }.getOrNull() ?: JSONArray()
                val options = buildList {
                    for (j in 0 until optionsArr.length()) {
                        optionsArr.optString(j).takeIf { it.isNotBlank() }?.let { add(it) }
                    }
                    if (isEmpty() && type == QuestionType.TRUE_FALSE) {
                        add("True")
                        add("False")
                    }
                }
                val answerValue = if (includeCorrectAnswer) {
                    q.firstNonBlank("correctAnswer", "correct_answer") ?: ""
                } else {
                    val sel = q.firstNonBlank("selectedAnswer", "savedAnswer") ?: savedMap?.get(qId).orEmpty()
                    if (sel.isNotBlank() && savedMap != null) savedMap[qId] = sel
                    sel
                }
                add(
                    ExamQuestion(
                        id = qId,
                        orderIndex = q.optIntOrNull("orderIndex", "order_index") ?: (i + 1),
                        questionText = q.firstNonBlank("questionText", "question_text", "prompt") ?: "",
                        type = type,
                        options = options,
                        marks = q.optIntOrNull("marks", "points") ?: 1,
                        selectedAnswer = answerValue
                    )
                )
            }
        }
    }

    fun parseAdminExamAttempts(rawBody: String, fallbackExamId: String): List<AdminExamAttemptSummary> {
        val trimmed = rawBody.trim()
        if (trimmed.isBlank()) return emptyList()
        val arr = if (trimmed.startsWith("[")) {
            JSONArray(trimmed)
        } else {
            val root = JSONObject(trimmed)
            val dataObj = root.optJSONObject("data")
            root.optJSONArray("attempts") ?: dataObj?.optJSONArray("attempts") ?: JSONArray()
        }
        return buildList {
            for (i in 0 until arr.length()) {
                val o = arr.optJSONObject(i) ?: continue
                add(
                    AdminExamAttemptSummary(
                        attemptId = o.firstNonBlank("attemptId", "id") ?: i.toString(),
                        examId = o.firstNonBlank("examId", "exam_id") ?: fallbackExamId,
                        studentId = o.firstNonBlank("studentId", "student_id") ?: "",
                        studentName = o.firstNonBlank("studentName", "student_name", "fullName") ?: "Student",
                        status = o.firstNonBlank("status") ?: "submitted",
                        submittedAt = o.firstNonBlank("submittedAt", "submitted_at") ?: "",
                        autoScore = o.optDoubleOrNull("autoScore", "auto_score"),
                        finalScore = o.optDoubleOrNull("finalScore", "final_score", "scoreObtained"),
                        totalMarks = o.optDoubleOrNull("totalMarks", "total_marks") ?: 100.0,
                        passingMarks = o.optDoubleOrNull("passingMarks", "passing_marks") ?: 60.0,
                        percentage = o.optDoubleOrNull("percentage"),
                        passed = o.optTruth("passed"),
                        examinerComments = o.firstNonBlank("examinerComments", "examiner_comments") ?: "",
                        published = o.optTruth("published", "isPublished", "is_published") ?: false,
                        publishedAt = o.firstNonBlank("publishedAt", "published_at") ?: "",
                        startedAt = o.firstNonBlank("startedAt", "started_at") ?: "",
                        expiresAt = o.firstNonBlank("expiresAt", "expires_at") ?: ""
                    )
                )
            }
        }
    }

    fun parseAdminExamMonitoring(
        rawBody: String,
        fallbackExamId: String,
        attempts: List<AdminExamAttemptSummary>
    ): AdminExamMonitoringReport {
        val trimmed = rawBody.trim()
        val submittedFromAttempts = attempts.count {
            it.status.equals("submitted", ignoreCase = true) || it.status.equals("graded", ignoreCase = true)
        }
        val inProgressFromAttempts = attempts.count { it.status.equals("in_progress", ignoreCase = true) }
        val publishedFromAttempts = attempts.count { it.published }
        val passedFromAttempts = attempts.count { it.passed == true }
        val failedFromAttempts = attempts.count { it.passed == false }

        if (trimmed.isBlank() || trimmed.startsWith("[")) {
            return AdminExamMonitoringReport(
                examId = fallbackExamId,
                eligibleCount = attempts.size,
                startedCount = attempts.size,
                inProgressCount = inProgressFromAttempts,
                submittedCount = submittedFromAttempts,
                notParticipatedCount = 0,
                publishedCount = publishedFromAttempts,
                passedCount = passedFromAttempts,
                failedCount = failedFromAttempts
            )
        }

        val root = JSONObject(trimmed)
        val mon = root.optJSONObject("monitoring")
            ?: root.optJSONObject("data")?.optJSONObject("monitoring")
            ?: root.optJSONObject("stats")

        if (mon == null) {
            return AdminExamMonitoringReport(
                examId = fallbackExamId,
                eligibleCount = attempts.size,
                startedCount = attempts.size,
                inProgressCount = inProgressFromAttempts,
                submittedCount = submittedFromAttempts,
                notParticipatedCount = 0,
                publishedCount = publishedFromAttempts,
                passedCount = passedFromAttempts,
                failedCount = failedFromAttempts
            )
        }

        val nonPartArr = mon.optJSONArray("nonParticipants")
            ?: mon.optJSONArray("didNotParticipate")
            ?: JSONArray()
        val nonParticipants = buildList {
            for (i in 0 until nonPartArr.length()) {
                val s = nonPartArr.optJSONObject(i) ?: continue
                add(
                    AdminNonParticipantStudent(
                        studentId = s.firstNonBlank("studentId", "student_id") ?: "",
                        fullName = s.firstNonBlank("fullName", "full_name", "studentName") ?: "Student",
                        belt = s.firstNonBlank("belt") ?: "",
                        trainingGroup = s.firstNonBlank("trainingGroup", "training_group") ?: ""
                    )
                )
            }
        }

        return AdminExamMonitoringReport(
            examId = mon.firstNonBlank("examId") ?: fallbackExamId,
            totalRegistered = mon.optIntOrNull("totalRegistered", "total_registered") ?: 0,
            eligibleCount = mon.optIntOrNull("eligibleCount", "eligible_count") ?: (attempts.size + nonParticipants.size),
            startedCount = mon.optIntOrNull("startedCount", "started_count") ?: attempts.size,
            inProgressCount = mon.optIntOrNull("inProgressCount", "in_progress_count") ?: inProgressFromAttempts,
            submittedCount = mon.optIntOrNull("submittedCount", "submitted_count") ?: submittedFromAttempts,
            notParticipatedCount = mon.optIntOrNull("notParticipatedCount", "not_participated_count") ?: nonParticipants.size,
            publishedCount = mon.optIntOrNull("publishedCount", "published_count") ?: publishedFromAttempts,
            passedCount = mon.optIntOrNull("passedCount", "passed_count") ?: passedFromAttempts,
            failedCount = mon.optIntOrNull("failedCount", "failed_count") ?: failedFromAttempts,
            nonParticipants = nonParticipants
        )
    }

    fun buildGradePublishJson(scoreObtained: Double?, examinerComments: String, publish: Boolean): String {
        return JSONObject().apply {
            if (scoreObtained != null) {
                put("scoreObtained", scoreObtained)
            }
            put("examinerComments", examinerComments.trim())
            put("publish", publish)
        }.toString()
    }

    fun buildAdminNotificationJson(req: AdminCreateNotificationRequest): String {
        return JSONObject().apply {
            put("category", req.category.apiValue)
            put("title", req.title.trim())
            put("message", req.message.trim())
            if (!req.recipientStudentId.isNullOrBlank()) {
                put("recipientStudentId", req.recipientStudentId.trim())
            }
        }.toString()
    }

    private fun JSONObject.firstNonBlank(vararg keys: String): String? {
        for (key in keys) {
            if (has(key) && !isNull(key)) {
                val value = opt(key)?.toString()?.trim()
                if (!value.isNullOrBlank() && value != "null") return value
            }
        }
        return null
    }

    private fun JSONObject.optTruth(vararg keys: String): Boolean? {
        for (key in keys) {
            if (has(key) && !isNull(key)) {
                val raw = opt(key)
                return when (raw) {
                    is Boolean -> raw
                    is Number -> raw.toInt() == 1
                    is String -> raw.equals("true", ignoreCase = true) || raw == "1"
                    else -> null
                }
            }
        }
        return null
    }

    private fun JSONObject.optIntOrNull(vararg keys: String): Int? {
        for (key in keys) {
            if (has(key) && !isNull(key)) {
                val raw = opt(key)
                when (raw) {
                    is Number -> return raw.toInt()
                    is String -> raw.toIntOrNull()?.let { return it }
                }
            }
        }
        return null
    }

    private fun JSONObject.optDoubleOrNull(vararg keys: String): Double? {
        for (key in keys) {
            if (has(key) && !isNull(key)) {
                val raw = opt(key)
                when (raw) {
                    is Number -> return raw.toDouble()
                    is String -> raw.toDoubleOrNull()?.let { return it }
                }
            }
        }
        return null
    }
}
