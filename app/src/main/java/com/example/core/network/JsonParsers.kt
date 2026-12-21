package com.example.core.network

import org.json.JSONArray
import org.json.JSONObject

object JsonParsers {

    fun extractErrorMessage(rawBody: String?, statusCode: Int): String {
        if (!rawBody.isNullOrBlank()) {
            val trimmed = rawBody.trim()
            val parsed = runCatching {
                val json = JSONObject(trimmed)
                val nestedErrObj = json.optJSONObject("error") ?: json.optJSONObject("details")
                val primary = nestedErrObj?.firstNonBlank(
                    "message", "error", "detail", "reason"
                ) ?: json.firstNonBlank(
                    "error", "message", "errorMessage", "detail", "details", "reason", "msg"
                )?.takeIf { !it.startsWith("{") }

                // Surface the sanitized Firebase diagnostic code returned by the Worker.
                val firebaseCode = nestedErrObj?.firstNonBlank(
                    "firebaseErrorCode", "firebase_error_code", "errorCode", "error_code", "code"
                ) ?: json.firstNonBlank(
                    "firebaseErrorCode", "firebase_error_code", "errorCode", "error_code"
                )
                val extra = firebaseCode
                    ?: nestedErrObj?.firstNonBlank("details", "hint")
                    ?: json.firstNonBlank("details", "detail", "reason", "hint", "code")
                        ?.takeIf { !it.startsWith("{") }
                if (!primary.isNullOrBlank()) {
                    return if (!extra.isNullOrBlank() && !primary.contains(extra, ignoreCase = true)) {
                        "$primary ($extra)"
                    } else {
                        primary
                    }
                }
                if (!firebaseCode.isNullOrBlank()) return "Firebase authentication failed: $firebaseCode"

                val errorsArr = json.optJSONArray("errors")
                if (errorsArr != null && errorsArr.length() > 0) {
                    val first = errorsArr.opt(0)
                    if (first is JSONObject) {
                        val nestedMsg = first.firstNonBlank("message", "error", "msg", "firebaseErrorCode", "code")
                        if (!nestedMsg.isNullOrBlank()) return nestedMsg
                    } else if (first is String && first.isNotBlank()) {
                        return first
                    }
                }
                val errorsObj = json.optJSONObject("errors")
                if (errorsObj != null) {
                    val keys = errorsObj.keys()
                    while (keys.hasNext()) {
                        val k = keys.next()
                        val v = errorsObj.opt(k)
                        when (v) {
                            is JSONArray -> {
                                val firstStr = v.optString(0).trim()
                                if (firstStr.isNotBlank()) return firstStr
                            }
                            is String -> if (v.isNotBlank()) return v.trim()
                        }
                    }
                }
                null
            }.getOrNull()
            if (!parsed.isNullOrBlank()) return parsed
            if (!trimmed.startsWith("{") && !trimmed.startsWith("[") && !trimmed.startsWith("<") && trimmed.length <= 240) {
                return trimmed
            }
        }
        return when (statusCode) {
            400 -> "Invalid request. Please check the fields and try again."
            401 -> "Invalid credentials or expired session. Please sign in again."
            403 -> "Access denied. Administrator privileges are required."
            404 -> "Requested record was not found."
            409 -> "A conflicting record already exists."
            410 -> "This code or resource has expired or was already used."
            422 -> "Please verify the submitted details and try again."
            in 500..599 -> "Server error ($statusCode). Please try again shortly."
            else -> "Request failed with status $statusCode."
        }
    }

    fun parseLoginResponse(rawBody: String, fallbackEmail: String): AdminSession? {
        val root = runCatching { JSONObject(rawBody.trim()) }.getOrNull() ?: return null
        val dataObj = root.optJSONObject("data")
            ?: root.optJSONObject("session")
            ?: root.optJSONObject("result")
            ?: root
        val userObj = dataObj.optJSONObject("user")
            ?: dataObj.optJSONObject("admin")
            ?: dataObj.optJSONObject("student")
            ?: root.optJSONObject("user")
            ?: root.optJSONObject("admin")
            ?: root.optJSONObject("student")

        val token = dataObj.firstNonBlank("idToken", "token", "accessToken", "access_token", "firebaseToken", "jwt", "sessionToken")
            ?: root.firstNonBlank("idToken", "token", "accessToken", "access_token", "firebaseToken", "jwt", "sessionToken")
            ?: userObj?.firstNonBlank("idToken", "token", "accessToken", "access_token", "jwt")
            ?: return null

        val email = userObj?.firstNonBlank("email")
            ?: dataObj.firstNonBlank("email")
            ?: root.firstNonBlank("email")
            ?: fallbackEmail

        val studentId = userObj?.firstNonBlank("studentId", "student_id")
            ?: dataObj.firstNonBlank("studentId", "student_id")
            ?: root.firstNonBlank("studentId", "student_id")
            ?: ""

        val explicitUserType = userObj?.firstNonBlank("userType", "user_type", "accountType")
            ?: dataObj.firstNonBlank("userType", "user_type", "accountType")
            ?: root.firstNonBlank("userType", "user_type", "accountType")
            ?: ""

        val role = userObj?.firstNonBlank("role")
            ?: dataObj.firstNonBlank("role")
            ?: root.firstNonBlank("role")
            ?: when {
                explicitUserType.equals("student", ignoreCase = true) && studentId.isNotBlank() -> "STUDENT"
                explicitUserType.equals("parent", ignoreCase = true) ||
                    explicitUserType.equals("guardian", ignoreCase = true) -> "PARENT"
                else -> ""
            }

        val userType = explicitUserType.ifBlank {
            when {
                role.equals("STUDENT", ignoreCase = true) -> "student"
                role.equals("PARENT", ignoreCase = true) || role.equals("GUARDIAN", ignoreCase = true) -> "parent"
                else -> "staff"
            }
        }

        val displayName = userObj?.firstNonBlank("displayName", "name", "fullName", "full_name")
            ?: dataObj.firstNonBlank("displayName", "name", "fullName", "full_name")
            ?: root.firstNonBlank("displayName", "name", "fullName")
            ?: studentId.takeIf { it.isNotBlank() }
            ?: email.substringBefore("@").replaceFirstChar { it.uppercase() }

        val rawStatus = userObj?.firstNonBlank("accountStatus", "account_status", "status")
            ?: dataObj.firstNonBlank("accountStatus", "account_status", "status")
            ?: root.firstNonBlank("accountStatus", "account_status", "status")
            ?: "active"

        val explicitActive = parseOptionalBooleanFlag(userObj, "isActive", "is_active", "active", "enabled")
            ?: parseOptionalBooleanFlag(dataObj, "isActive", "is_active", "active", "enabled")
            ?: parseOptionalBooleanFlag(root, "isActive", "is_active", "active", "enabled")
            ?: true

        val explicitDisabled = parseOptionalBooleanFlag(userObj, "disabled", "isDisabled", "suspended", "terminated")
            ?: parseOptionalBooleanFlag(dataObj, "disabled", "isDisabled", "suspended", "terminated")
            ?: parseOptionalBooleanFlag(root, "disabled", "isDisabled", "suspended", "terminated")
            ?: false

        val normalizedStatus = if (!explicitActive || explicitDisabled) {
            if (rawStatus.equals("active", ignoreCase = true)) "inactive" else rawStatus
        } else {
            rawStatus
        }
        val effectiveActive = explicitActive && !explicitDisabled &&
            normalizedStatus.trim().lowercase() !in setOf(
                "inactive", "disabled", "suspended", "terminated", "archived", "blocked", "locked", "revoked", "false", "0"
            )

        val expiresInSeconds = dataObj.optLong("expiresIn", 0L).takeIf { it > 0L }
            ?: root.optLong("expiresIn", 0L).takeIf { it > 0L }
        val expiresAtMillis = expiresInSeconds?.let { System.currentTimeMillis() + (it * 1000L) }

        return AdminSession(
            token = token,
            email = email,
            displayName = displayName,
            role = role,
            expiresAtMillis = expiresAtMillis,
            userType = userType,
            studentId = studentId,
            accountStatus = normalizedStatus,
            isAccountActive = effectiveActive
        )
    }

    private fun parseOptionalBooleanFlag(obj: JSONObject?, vararg keys: String): Boolean? {
        if (obj == null) return null
        for (key in keys) {
            if (!obj.has(key) || obj.isNull(key)) continue
            val raw = obj.opt(key)
            when (raw) {
                is Boolean -> return raw
                is Number -> return raw.toInt() != 0
                is String -> {
                    when (raw.trim().lowercase()) {
                        "true", "1", "yes" -> return true
                        "false", "0", "no" -> return false
                    }
                }
            }
        }
        return null
    }

    fun parseStudentsPage(rawBody: String, requestedPage: Int, requestedLimit: Int): StudentsPage {
        val trimmed = rawBody.trim()
        if (trimmed.startsWith("[")) {
            val arr = JSONArray(trimmed)
            val list = parseStudentArray(arr)
            val active = list.count { it.status == StudentStatus.ACTIVE }
            val inactive = list.size - active
            return StudentsPage(
                students = list,
                total = list.size,
                activeCount = active,
                inactiveCount = inactive,
                page = requestedPage,
                limit = requestedLimit,
                totalPages = 1
            )
        }

        val root = JSONObject(trimmed)
        val dataObj = root.optJSONObject("data")
        val arr = root.optJSONArray("students")
            ?: root.optJSONArray("items")
            ?: root.optJSONArray("results")
            ?: dataObj?.optJSONArray("students")
            ?: dataObj?.optJSONArray("items")
            ?: root.optJSONArray("data")
            ?: JSONArray()

        val list = parseStudentArray(arr)
        val meta = root.optJSONObject("pagination")
            ?: root.optJSONObject("meta")
            ?: dataObj?.optJSONObject("pagination")
            ?: dataObj
            ?: root

        val total = meta.optIntOrNull("total", "totalCount", "total_count", "count") ?: list.size
        val page = meta.optIntOrNull("page", "currentPage", "current_page") ?: requestedPage
        val limit = meta.optIntOrNull("limit", "pageSize", "page_size", "perPage") ?: requestedLimit
        val totalPages = meta.optIntOrNull("totalPages", "total_pages", "pages")
            ?: if (limit > 0) ((total + limit - 1) / limit).coerceAtLeast(1) else 1

        val activeFromMeta = meta.optIntOrNull("activeCount", "active_count", "active")
            ?: root.optIntOrNull("activeCount", "active_count")
        val inactiveFromMeta = meta.optIntOrNull("inactiveCount", "inactive_count", "inactive")
            ?: root.optIntOrNull("inactiveCount", "inactive_count")
        val terminatedFromMeta = meta.optIntOrNull("terminatedCount", "terminated_count", "terminated")
            ?: root.optIntOrNull("terminatedCount", "terminated_count")

        val activeCount = activeFromMeta ?: list.count { it.status == StudentStatus.ACTIVE }
        val inactiveCount = inactiveFromMeta ?: list.count { it.status == StudentStatus.INACTIVE }
        val terminatedCount = terminatedFromMeta ?: list.count { it.status == StudentStatus.TERMINATED }

        return StudentsPage(
            students = list,
            total = total,
            activeCount = activeCount,
            inactiveCount = inactiveCount,
            terminatedCount = terminatedCount,
            page = page,
            limit = limit,
            totalPages = totalPages.coerceAtLeast(1)
        )
    }

    fun parseSingleStudent(rawBody: String): Student {
        val root = JSONObject(rawBody.trim())
        val studentObj = root.optJSONObject("student")
            ?: root.optJSONObject("data")?.optJSONObject("student")
            ?: root.optJSONObject("data")
            ?: root
        return parseStudentObject(studentObj)
    }

    fun parseStudentArray(arr: JSONArray): List<Student> {
        val list = ArrayList<Student>(arr.length())
        for (i in 0 until arr.length()) {
            val obj = arr.optJSONObject(i) ?: continue
            list.add(parseStudentObject(obj))
        }
        return list
    }

    fun parseStudentObject(obj: JSONObject): Student {
        val studentId = obj.firstNonBlank("studentId", "student_id", "code", "id") ?: ""
        val fullName = obj.firstNonBlank("fullName", "full_name", "name", "studentName") ?: "Unnamed Student"
        val phone = obj.firstNonBlank("phone", "phoneNumber", "phone_number", "mobile") ?: ""
        val dob = obj.firstNonBlank("dateOfBirth", "date_of_birth", "dob", "birthDate") ?: ""
        val gender = obj.firstNonBlank("gender", "sex") ?: ""
        val belt = obj.firstNonBlank("belt", "beltLevel", "belt_level", "rank", "currentBelt") ?: "White"
        val statusRaw = obj.firstNonBlank("status", "membershipStatus", "accountStatus")
        val isActiveBool = when {
            obj.has("isActive") && !obj.isNull("isActive") -> obj.optBoolean("isActive")
            obj.has("active") && !obj.isNull("active") -> obj.optBoolean("active")
            else -> null
        }
        val status = StudentStatus.fromApi(statusRaw, isActiveBool)

        val emergencyObj = obj.optJSONObject("emergency")
        val emergencyContact = obj.firstNonBlank(
            "emergencyContact", "emergency_contact", "emergencyContactName", "emergencyName"
        ) ?: emergencyObj?.firstNonBlank("name", "contact", "fullName") ?: ""

        val emergencyPhone = obj.firstNonBlank(
            "emergencyPhone", "emergency_phone", "emergencyContactPhone", "emergencyNumber"
        ) ?: emergencyObj?.firstNonBlank("phone", "phoneNumber", "number") ?: ""

        val notes = obj.firstNonBlank("notes", "note", "remarks", "medicalNotes") ?: ""
        val registrationDate = obj.firstNonBlank(
            "registrationDate", "registration_date", "registeredAt", "createdAt", "created_at", "joinedAt"
        ) ?: ""

        val telegramObj = obj.optJSONObject("telegram")
        val telegramChatId = obj.firstNonBlank("telegramChatId", "telegram_chat_id", "chatId")
            ?: telegramObj?.firstNonBlank("chatId", "chat_id", "id") ?: ""
        val telegramUsername = obj.firstNonBlank("telegramUsername", "telegram_username")
            ?: telegramObj?.firstNonBlank("username", "handle") ?: ""
        val telegramStatusStr = obj.firstNonBlank("telegramStatus", "telegram_status")
            ?: telegramObj?.firstNonBlank("status") ?: ""
        val telegramLinked = when {
            obj.has("telegramLinked") && !obj.isNull("telegramLinked") -> obj.optBoolean("telegramLinked")
            obj.has("isTelegramLinked") && !obj.isNull("isTelegramLinked") -> obj.optBoolean("isTelegramLinked")
            telegramObj != null && telegramObj.has("linked") -> telegramObj.optBoolean("linked")
            telegramStatusStr.equals("linked", ignoreCase = true) -> true
            telegramStatusStr.equals("connected", ignoreCase = true) -> true
            telegramChatId.isNotBlank() || telegramUsername.isNotBlank() -> true
            else -> false
        }

        val updatedAt = obj.firstNonBlank("updatedAt", "updated_at") ?: ""
        val email = obj.firstNonBlank("email", "studentEmail", "student_email") ?: ""
        val trainingGroup = obj.firstNonBlank(
            "trainingGroup", "training_group", "groupName", "group", "classGroup"
        ) ?: ""
        val weightKg = obj.optDoubleOrNull("weightKg", "weight_kg", "weight")
        val rawPhotoUrl = obj.firstNonBlank("photoUrl", "photo_url", "profilePhotoUrl", "profilePhoto", "avatarUrl", "imageUrl") ?: ""
        val photoUrl = normalizePhotoUrl(rawPhotoUrl)
        val photoSource = obj.firstNonBlank("photoSource", "photo_source") ?: ""
        val assignedCoach = obj.firstNonBlank("assignedCoach", "assigned_coach", "coach", "coachName", "instructor") ?: ""
        val parentContact = obj.firstNonBlank("parentContact", "parentName", "guardianName", "guardian") ?: ""
        val parentPhone = obj.firstNonBlank("parentPhone", "guardianPhone", "guardian_phone") ?: ""
        val lastPromotionDate = obj.firstNonBlank("lastPromotionDate", "promotedAt", "beltPromotedAt", "promotionDate") ?: ""

        return Student(
            studentId = studentId,
            fullName = fullName,
            phone = phone,
            dateOfBirth = dob,
            gender = gender,
            belt = belt,
            status = status,
            emergencyContact = emergencyContact,
            emergencyPhone = emergencyPhone,
            notes = notes,
            registrationDate = registrationDate,
            telegramLinked = telegramLinked,
            telegramUsername = telegramUsername,
            telegramChatId = telegramChatId,
            updatedAt = updatedAt,
            email = email,
            trainingGroup = trainingGroup,
            weightKg = weightKg,
            photoUrl = photoUrl,
            assignedCoach = assignedCoach,
            parentContact = parentContact,
            parentPhone = parentPhone,
            lastPromotionDate = lastPromotionDate,
            photoSource = photoSource
        )
    }

    fun parseFeeSettings(rawBody: String): FeeSettings {
        val root = JSONObject(rawBody.trim())
        val dataObj = root.optJSONObject("data")
        val obj = root.optJSONObject("settings")
            ?: root.optJSONObject("feeSettings")
            ?: dataObj?.optJSONObject("settings")
            ?: dataObj?.optJSONObject("feeSettings")
            ?: root.optJSONObject("fee")
            ?: dataObj?.optJSONObject("fee")
            ?: dataObj
            ?: root

        val feeKeys = arrayOf(
            "currentMonthlyFee",
            "monthlyFee",
            "currentFee",
            "fee",
            "amount",
            "monthly_fee",
            "current_fee",
            "currentMonthlyFeeEtb",
            "monthlyFeeEtb",
            "monthlyFeeETB",
            "feeAmount",
            "trainingFee",
            "activeFee"
        )
        val currentFee = obj.optDoubleOrNull(*feeKeys)
            ?: root.optDoubleOrNull(*feeKeys)
            ?: 0.0
        val currency = obj.firstNonBlank("currency") ?: "ETB"
        val updatedAt = obj.firstNonBlank("updatedAt", "updated_at", "effectiveFrom") ?: ""
        val updatedByObj = obj.optJSONObject("updatedBy") ?: obj.optJSONObject("admin")
        val updatedBy = updatedByObj?.firstNonBlank("email", "displayName", "name")
            ?: obj.firstNonBlank("updatedBy", "updated_by", "updatedByEmail", "adminEmail")
            ?: ""

        val pendingObj = obj.optJSONObject("pendingChange")
            ?: obj.optJSONObject("pendingFeeChange")
            ?: obj.optJSONObject("pending_change")
            ?: obj.optJSONObject("pendingFee")
            ?: obj.optJSONObject("scheduledChange")

        val pendingChange = if (pendingObj != null) {
            val newFee = pendingObj.optDoubleOrNull(
                "monthlyFeeETB",
                "newMonthlyFeeETB",
                "monthlyFeeEtb",
                "newFee",
                "amount",
                "monthlyFee",
                "fee",
                "newAmount",
                "pendingMonthlyFeeETB"
            )
            val effectiveDate = pendingObj.firstNonBlank("effectiveDate", "effective_date", "scheduledDate", "effectiveFrom", "date") ?: ""
            val status = pendingObj.firstNonBlank("status") ?: "pending"
            if (newFee != null && newFee > 0 && !status.equals("cancelled", ignoreCase = true)) {
                PendingFeeChange(
                    newFee = newFee,
                    effectiveDate = effectiveDate,
                    scheduledAt = pendingObj.firstNonBlank("scheduledAt", "scheduled_at", "createdAt", "created_at") ?: "",
                    reason = pendingObj.firstNonBlank("reason", "note", "notes") ?: "",
                    status = status
                )
            } else null
        } else {
            val pendingAmount = obj.optDoubleOrNull(
                "pendingMonthlyFeeETB",
                "pendingFeeETB",
                "nextMonthlyFeeETB",
                "scheduledMonthlyFeeETB",
                "pendingMonthlyFee",
                "pendingFee",
                "pendingAmount",
                "nextMonthlyFee"
            )
            val pendingDate = obj.firstNonBlank("pendingEffectiveDate", "nextFeeEffectiveDate", "effectiveDate", "effectiveFrom") ?: ""
            if (pendingAmount != null && pendingAmount > 0.0) {
                PendingFeeChange(
                    newFee = pendingAmount,
                    effectiveDate = pendingDate,
                    reason = obj.firstNonBlank("pendingReason", "reason") ?: ""
                )
            } else null
        }

        val bankObj = obj.optJSONObject("bankAccount")
            ?: obj.optJSONObject("academyBank")
            ?: obj.optJSONObject("paymentAccount")
            ?: obj.optJSONObject("bankDetails")
            ?: obj.optJSONObject("bankInfo")
            ?: obj.optJSONObject("bank")
            ?: obj.optJSONObject("paymentSettings")
            ?: dataObj?.optJSONObject("bankAccount")
            ?: dataObj?.optJSONObject("academyBank")
            ?: dataObj?.optJSONObject("paymentAccount")
            ?: dataObj?.optJSONObject("bankDetails")
            ?: dataObj?.optJSONObject("bankInfo")
            ?: dataObj?.optJSONObject("bank")
            ?: root.optJSONObject("bankAccount")
            ?: root.optJSONObject("academyBank")
            ?: root.optJSONObject("paymentAccount")
            ?: root.optJSONObject("bankDetails")
            ?: root.optJSONObject("bankInfo")

        val bankNameKeys = arrayOf(
            "bankName", "bank_name", "academyBankName", "academy_bank_name",
            "paymentBankName", "payment_bank_name", "bankTitle"
        )
        val bankAccNumKeys = arrayOf(
            "bankAccountNumber",
            "bank_account_number",
            "accountNumber",
            "account_number",
            "academyAccountNumber",
            "academy_account_number",
            "academyBankNumber",
            "academy_bank_number",
            "accountNo",
            "account_no",
            "bankNumber",
            "bank_number",
            "bankAccount",
            "bank_account",
            "iban"
        )
        val bankHolderKeys = arrayOf(
            "bankAccountHolder",
            "bank_account_holder",
            "accountHolder",
            "account_holder",
            "accountName",
            "account_name",
            "beneficiaryAccountName",
            "holderName"
        )

        val bankName = bankObj?.firstNonBlank(*bankNameKeys)
            ?: obj.firstNonBlank(*bankNameKeys)
            ?: dataObj?.firstNonBlank(*bankNameKeys)
            ?: root.firstNonBlank(*bankNameKeys)
            ?: ""
        val bankAccountNumber = bankObj?.firstNonBlank(*bankAccNumKeys)
            ?: obj.firstNonBlank(*bankAccNumKeys)
            ?: dataObj?.firstNonBlank(*bankAccNumKeys)
            ?: root.firstNonBlank(*bankAccNumKeys)
            ?: ""
        val bankAccountHolder = bankObj?.firstNonBlank(*bankHolderKeys)
            ?: obj.firstNonBlank(*bankHolderKeys)
            ?: dataObj?.firstNonBlank(*bankHolderKeys)
            ?: root.firstNonBlank(*bankHolderKeys)
            ?: ""

        val parsedAccounts = parseBankAccountsFromJson(root, dataObj, obj)
            .filter { it.isActive }
        val resolvedAccounts = if (parsedAccounts.isNotEmpty()) {
            parsedAccounts
        } else if (bankName.isNotBlank() || bankAccountNumber.isNotBlank()) {
            listOf(
                BankAccountItem(
                    id = "primary",
                    bankName = bankName,
                    accountNumber = bankAccountNumber,
                    accountHolder = bankAccountHolder,
                    isActive = true
                )
            )
        } else {
            emptyList()
        }
        val firstActive = resolvedAccounts.firstOrNull()

        return FeeSettings(
            currentFee = currentFee,
            currency = currency,
            updatedAt = updatedAt,
            updatedBy = updatedBy,
            pendingChange = pendingChange,
            bankName = bankName.ifBlank { firstActive?.bankName.orEmpty() },
            bankAccountNumber = bankAccountNumber.ifBlank { firstActive?.accountNumber.orEmpty() },
            bankAccountHolder = bankAccountHolder.ifBlank { firstActive?.accountHolder.orEmpty() },
            activeBankAccounts = resolvedAccounts
        )
    }

    fun parseBankAccountsList(rawBody: String): List<BankAccountItem> {
        val trimmed = rawBody.trim()
        if (trimmed.isBlank()) return emptyList()
        if (trimmed.startsWith("[")) {
            return parseBankAccountArray(JSONArray(trimmed))
        }
        val root = runCatching { JSONObject(trimmed) }.getOrNull() ?: return emptyList()
        val dataObj = root.optJSONObject("data")
        val settingsObj = root.optJSONObject("settings") ?: dataObj?.optJSONObject("settings")
        val direct = parseBankAccountsFromJson(root, dataObj, settingsObj)
        if (direct.isNotEmpty()) return direct
        val legacy = parseFeeSettings(trimmed)
        return if (legacy.bankName.isNotBlank() || legacy.bankAccountNumber.isNotBlank()) {
            listOf(
                BankAccountItem(
                    id = "default",
                    bankName = legacy.bankName,
                    accountNumber = legacy.bankAccountNumber,
                    accountHolder = legacy.bankAccountHolder,
                    isActive = true,
                    updatedAt = legacy.updatedAt,
                    updatedBy = legacy.updatedBy
                )
            )
        } else {
            emptyList()
        }
    }

    fun parseSingleBankAccount(rawBody: String): BankAccountItem? {
        val trimmed = rawBody.trim()
        if (trimmed.isBlank()) return null
        val root = runCatching { JSONObject(trimmed) }.getOrNull() ?: return null
        val dataObj = root.optJSONObject("data")
        val obj = root.optJSONObject("account")
            ?: root.optJSONObject("paymentAccount")
            ?: root.optJSONObject("bankAccount")
            ?: dataObj?.optJSONObject("account")
            ?: dataObj?.optJSONObject("paymentAccount")
            ?: dataObj
            ?: root
        return parseBankAccountObject(obj)
    }

    private fun parseBankAccountsFromJson(
        root: JSONObject,
        dataObj: JSONObject?,
        settingsObj: JSONObject?
    ): List<BankAccountItem> {
        val arr = root.optJSONArray("activeAccounts")
            ?: root.optJSONArray("accounts")
            ?: root.optJSONArray("paymentAccounts")
            ?: root.optJSONArray("bankAccounts")
            ?: dataObj?.optJSONArray("activeAccounts")
            ?: dataObj?.optJSONArray("accounts")
            ?: dataObj?.optJSONArray("paymentAccounts")
            ?: dataObj?.optJSONArray("bankAccounts")
            ?: settingsObj?.optJSONArray("activeAccounts")
            ?: settingsObj?.optJSONArray("accounts")
            ?: settingsObj?.optJSONArray("paymentAccounts")
            ?: settingsObj?.optJSONArray("bankAccounts")
            ?: root.optJSONArray("items")
            ?: dataObj?.optJSONArray("items")
            ?: return emptyList()
        return parseBankAccountArray(arr)
    }

    private fun parseBankAccountArray(arr: JSONArray): List<BankAccountItem> {
        val list = ArrayList<BankAccountItem>(arr.length())
        for (i in 0 until arr.length()) {
            val obj = arr.optJSONObject(i) ?: continue
            parseBankAccountObject(obj, fallbackId = "acc_${i + 1}")?.let { list.add(it) }
        }
        return list
    }

    private fun parseBankAccountObject(
        obj: JSONObject,
        fallbackId: String = ""
    ): BankAccountItem? {
        val bankName = obj.firstNonBlank(
            "bankName", "bank_name", "academyBankName", "academy_bank_name", "bankTitle"
        ) ?: ""
        val accountNumber = obj.firstNonBlank(
            "accountNumber", "account_number", "bankAccountNumber", "bank_account_number",
            "academyAccountNumber", "accountNo", "account_no", "iban"
        ) ?: ""
        if (bankName.isBlank() && accountNumber.isBlank()) return null
        val holder = obj.firstNonBlank(
            "accountHolder", "account_holder", "bankAccountHolder", "bank_account_holder",
            "accountName", "account_name", "holderName"
        ) ?: ""
        val statusRaw = obj.firstNonBlank("status", "accountStatus")
        val isActive = when {
            obj.has("isActive") && !obj.isNull("isActive") -> obj.optBoolean("isActive", true)
            obj.has("active") && !obj.isNull("active") -> obj.optBoolean("active", true)
            statusRaw != null -> !statusRaw.equals("inactive", ignoreCase = true) && !statusRaw.equals("disabled", ignoreCase = true)
            else -> true
        }
        return BankAccountItem(
            id = obj.firstNonBlank("id", "accountId", "account_id", "documentId") ?: fallbackId,
            bankName = bankName,
            accountNumber = accountNumber,
            accountHolder = holder,
            isActive = isActive,
            updatedAt = obj.firstNonBlank("updatedAt", "updated_at", "createdAt") ?: "",
            updatedBy = obj.firstNonBlank("updatedBy", "updatedByEmail", "adminEmail") ?: ""
        )
    }

    fun parseFeeAuditEntries(rawBody: String): List<FeeAuditEntry> {
        val root = runCatching { JSONObject(rawBody.trim()) }.getOrNull() ?: return emptyList()
        val obj = root.optJSONObject("settings")
            ?: root.optJSONObject("feeSettings")
            ?: root.optJSONObject("data")?.optJSONObject("settings")
            ?: root.optJSONObject("data")
            ?: root

        val arr = root.optJSONArray("history")
            ?: root.optJSONArray("feeHistory")
            ?: root.optJSONArray("auditTrail")
            ?: obj.optJSONArray("history")
            ?: obj.optJSONArray("feeHistory")
            ?: obj.optJSONArray("auditTrail")
            ?: obj.optJSONArray("auditLog")
            ?: return emptyList()

        val entries = ArrayList<FeeAuditEntry>(arr.length())
        for (i in 0 until arr.length()) {
            val item = arr.optJSONObject(i) ?: continue
            val newFee = item.optDoubleOrNull(
                "monthlyFeeETB", "newMonthlyFeeETB", "monthlyFeeEtb", "newFee", "amount", "monthlyFee", "fee"
            ) ?: continue
            val adminObj = item.optJSONObject("admin") ?: item.optJSONObject("updatedBy")
            val adminEmail = adminObj?.firstNonBlank("email")
                ?: item.firstNonBlank("adminEmail", "updatedByEmail", "updatedBy", "actorEmail")
                ?: ""
            val adminName = adminObj?.firstNonBlank("displayName", "name")
                ?: item.firstNonBlank("adminName", "updatedByName", "actorName")
                ?: ""

            entries.add(
                FeeAuditEntry(
                    id = item.firstNonBlank("id", "entryId", "auditId") ?: i.toString(),
                    previousFee = item.optDoubleOrNull(
                        "previousMonthlyFeeETB", "oldMonthlyFeeETB", "previousFee", "oldFee", "previous_fee"
                    ),
                    newFee = newFee,
                    effectiveDate = item.firstNonBlank("effectiveDate", "effective_date") ?: "",
                    scheduledAt = item.firstNonBlank("scheduledAt", "scheduled_at", "createdAt") ?: "",
                    actionAt = item.firstNonBlank("activatedAt", "cancelledAt", "updatedAt", "timestamp", "createdAt") ?: "",
                    status = item.firstNonBlank("status", "action") ?: "recorded",
                    reason = item.firstNonBlank("reason", "note", "notes") ?: "",
                    adminEmail = adminEmail,
                    adminName = adminName
                )
            )
        }
        return entries
    }

    private val ethiopianMonthNames = mapOf(
        1 to "Meskerem",
        2 to "Tikimt",
        3 to "Hidar",
        4 to "Tahsas",
        5 to "Tir",
        6 to "Yekatit",
        7 to "Megabit",
        8 to "Miazia",
        9 to "Ginbot",
        10 to "Sene",
        11 to "Hamle",
        12 to "Nehase",
        13 to "Pagume"
    )

    fun parseEthiopianCalendar(rawBody: String): EthiopianCalendarInfo {
        val root = JSONObject(rawBody.trim())
        val obj = root.optJSONObject("ethiopianDate")
            ?: root.optJSONObject("ethiopian")
            ?: root.optJSONObject("calendar")
            ?: root.optJSONObject("data")
            ?: root

        val day = obj.optIntOrNull("day", "ethiopianDay", "date")
        val month = obj.optIntOrNull("month", "ethiopianMonth")
        val monthName = obj.firstNonBlank("monthName", "month_name", "ethiopianMonthName", "monthAmharic")
            ?: month?.let { ethiopianMonthNames[it] }
            ?: ""
        val year = obj.optIntOrNull("year", "ethiopianYear")
        val dayOfWeek = obj.firstNonBlank("dayOfWeek", "weekday", "dayName", "day_name") ?: ""
        val gregorianDate = obj.firstNonBlank("gregorianDate", "gregorian", "isoDate") ?: ""
        val isHoliday = obj.optBoolean("isHoliday", false)
        val holidayName = obj.firstNonBlank("holidayName", "holiday") ?: ""

        val explicitFormatted = obj.firstNonBlank(
            "formatted", "formattedDate", "ethiopianDate", "dateString", "display", "fullDate"
        )
        val formattedDate = explicitFormatted ?: buildString {
            if (monthName.isNotBlank() && day != null && year != null) {
                append("$monthName $day, $year E.C.")
            } else if (year != null && month != null && day != null) {
                append("$year-${month.toString().padStart(2, '0')}-${day.toString().padStart(2, '0')} E.C.")
            } else {
                append("Ethiopian Calendar Active")
            }
        }

        return EthiopianCalendarInfo(
            formattedDate = formattedDate,
            day = day,
            month = month,
            monthName = monthName,
            year = year,
            dayOfWeek = dayOfWeek,
            gregorianDate = gregorianDate,
            isHoliday = isHoliday,
            holidayName = holidayName
        )
    }

    fun parseTelegramPairCode(rawBody: String): TelegramPairCode? {
        val root = runCatching { JSONObject(rawBody.trim()) }.getOrNull() ?: return null
        val dataObj = root.optJSONObject("data")
            ?: root.optJSONObject("pairing")
            ?: root.optJSONObject("pairCode")
            ?: root

        val code = dataObj.firstNonBlank("code", "pairCode", "pairingCode", "pair_code", "token")
            ?: root.firstNonBlank("code", "pairCode", "pairingCode", "pair_code")
            ?: return null

        val expiresAt = dataObj.firstNonBlank("expiresAt", "expires_at", "validUntil", "expiry")
            ?: root.firstNonBlank("expiresAt", "expires_at", "validUntil", "expiry")
            ?: ""

        val expiresInSeconds = dataObj.optLong("expiresInSeconds", 0L).takeIf { it > 0L }
            ?: dataObj.optLong("expiresIn", 0L).takeIf { it > 0L }
            ?: dataObj.optLong("ttlSeconds", 0L).takeIf { it > 0L }
            ?: dataObj.optLong("ttl", 0L).takeIf { it > 0L }
            ?: root.optLong("expiresInSeconds", 0L).takeIf { it > 0L }
            ?: root.optLong("expiresIn", 0L).takeIf { it > 0L }

        val expiresInMinutes = dataObj.optLong("expiresInMinutes", 0L).takeIf { it > 0L }
            ?: root.optLong("expiresInMinutes", 0L).takeIf { it > 0L }
        val resolvedSeconds = expiresInSeconds ?: expiresInMinutes?.times(60L)

        val botUsername = dataObj.firstNonBlank("botUsername", "bot_username", "bot")
            ?: root.firstNonBlank("botUsername", "bot_username", "bot")
            ?: "@BirukTaekwondoAcademyBot"

        val instruction = dataObj.firstNonBlank("instruction", "instructions", "message", "command")
            ?: root.firstNonBlank("instruction", "instructions", "command")
            ?: "Send ADMIN $code to $botUsername"

        return TelegramPairCode(
            code = code,
            expiresAt = expiresAt,
            expiresInSeconds = resolvedSeconds,
            botUsername = botUsername,
            instruction = instruction
        )
    }

    fun parseHealthStatus(rawBody: String, httpCode: Int): HealthStatus {
        val root = runCatching { JSONObject(rawBody.trim()) }.getOrNull()
        val okFlag = root?.optBoolean("ok", true) ?: (httpCode in 200..299)
        val status = root?.firstNonBlank("status", "state") ?: if (httpCode in 200..299) "ok" else "error"
        val healthy = okFlag && !status.equals("error", ignoreCase = true) && !status.equals("down", ignoreCase = true)
        return HealthStatus(
            isHealthy = healthy,
            status = status,
            service = root?.firstNonBlank("service", "name", "app") ?: "Biruk Taekwondo API",
            timestamp = root?.firstNonBlank("timestamp", "time", "serverTime") ?: "",
            version = root?.firstNonBlank("version", "env") ?: ""
        )
    }

    fun buildLoginJson(email: String, password: String): String {
        return JSONObject().apply {
            put("email", email.trim())
            put("password", password)
        }.toString()
    }

    fun normalizeGenderForApi(raw: String): String {
        return when (raw.trim().lowercase()) {
            "female", "f" -> "FEMALE"
            "male", "m" -> "MALE"
            else -> raw.trim().uppercase()
        }
    }

    fun buildRegisterStudentJson(req: RegisterStudentRequest): String {
        val cleanName = req.fullName.trim()
        val cleanEmergencyContact = req.emergencyContact.trim()
        val cleanEmergencyPhone = req.emergencyPhone.trim()
        return JSONObject().apply {
            put("name", cleanName)
            put("fullName", cleanName)
            put("phone", req.phone.trim())
            put("dateOfBirth", req.dateOfBirth.trim())
            put("gender", normalizeGenderForApi(req.gender))
            put("emergencyContact", cleanEmergencyContact)
            put("emergencyContactName", cleanEmergencyContact)
            put("emergencyPhone", cleanEmergencyPhone)
            put("emergencyContactPhone", cleanEmergencyPhone)
            put("notes", req.notes.trim())
            if (req.weightKg != null && req.weightKg > 0.0) {
                put("weightKg", req.weightKg)
            }
        }.toString()
    }

    fun buildUpdateStudentJson(req: UpdateStudentRequest, includeStatus: Boolean = false): String {
        val cleanName = req.fullName.trim()
        val cleanEmergencyContact = req.emergencyContact.trim()
        val cleanEmergencyPhone = req.emergencyPhone.trim()
        return JSONObject().apply {
            put("name", cleanName)
            put("phone", req.phone.trim())
            put("dateOfBirth", req.dateOfBirth.trim())
            put("gender", normalizeGenderForApi(req.gender))
            put("emergencyContact", cleanEmergencyContact)
            put("emergencyPhone", cleanEmergencyPhone)
            put("notes", req.notes.trim())
            put("currentBelt", req.belt.trim())
            if (req.weightKg != null && req.weightKg > 0.0) {
                put("weightKg", req.weightKg)
            }
            if (includeStatus) {
                put(
                    "status",
                    when (req.status) {
                        StudentStatus.ACTIVE -> "ACTIVE"
                        StudentStatus.INACTIVE -> "INACTIVE"
                        StudentStatus.TERMINATED -> "TERMINATED"
                    }
                )
            }
        }.toString()
    }

    fun buildUpdateStudentStatusJson(status: StudentStatus): String {
        return JSONObject().apply {
            put(
                "status",
                when (status) {
                    StudentStatus.ACTIVE -> "ACTIVE"
                    StudentStatus.INACTIVE -> "INACTIVE"
                    StudentStatus.TERMINATED -> "TERMINATED"
                }
            )
        }.toString()
    }

    fun buildScheduleFeeJson(req: ScheduleFeeRequest): String {
        val feeValue: Any = if (req.newFee % 1.0 == 0.0) req.newFee.toLong() else req.newFee
        val cleanDate = req.effectiveDate.trim()
        val cleanReason = req.reason.trim()
        return JSONObject().apply {
            put("monthlyFeeETB", feeValue)
            put("newMonthlyFeeETB", feeValue)
            put("monthlyFeeEtb", feeValue)
            put("newFee", feeValue)
            put("monthlyFee", feeValue)
            put("newMonthlyFee", feeValue)
            put("fee", feeValue)
            put("amount", feeValue)
            put("effectiveDate", cleanDate)
            put("effectiveFrom", cleanDate)
            put("reason", cleanReason)
            if (cleanReason.isNotBlank()) {
                put("note", cleanReason)
            }
        }.toString()
    }

    fun buildCancelPendingFeeJson(): String {
        return JSONObject().apply {
            put("action", "cancel")
            put("cancelPending", true)
        }.toString()
    }

    fun buildUpdateBankAccountJson(req: AcademyBankAccountRequest): String {
        val cleanBank = req.bankName.trim()
        val cleanNumber = req.bankAccountNumber.trim()
        val cleanHolder = req.bankAccountHolder.trim()
        return JSONObject().apply {
            put("bankName", cleanBank)
            put("bank_name", cleanBank)
            put("academyBankName", cleanBank)
            put("bankAccountNumber", cleanNumber)
            put("bank_account_number", cleanNumber)
            put("accountNumber", cleanNumber)
            put("account_number", cleanNumber)
            if (cleanHolder.isNotBlank()) {
                put("bankAccountHolder", cleanHolder)
                put("bank_account_holder", cleanHolder)
                put("accountHolder", cleanHolder)
                put("accountName", cleanHolder)
            }
        }.toString()
    }

    fun buildBankAccountJson(req: BankAccountRequest): String {
        val cleanBank = req.bankName.trim()
        val cleanNumber = req.accountNumber.trim()
        val cleanHolder = req.accountHolder.trim()
        return JSONObject().apply {
            put("bankName", cleanBank)
            put("bank_name", cleanBank)
            put("accountNumber", cleanNumber)
            put("account_number", cleanNumber)
            put("bankAccountNumber", cleanNumber)
            put("bank_account_number", cleanNumber)
            put("accountHolder", cleanHolder)
            put("bankAccountHolder", cleanHolder)
            put("accountName", cleanHolder)
            put("isActive", req.isActive)
            put("active", req.isActive)
            put("status", if (req.isActive) "active" else "inactive")
        }.toString()
    }

    fun normalizePhotoUrl(raw: String?): String {
        val clean = raw?.trim().orEmpty()
        if (clean.isBlank()) return ""
        val lower = clean.lowercase()
        if (lower.startsWith("https://") || lower.startsWith("http://") || lower.startsWith("data:image/")) {
            return clean
        }
        val base = ApiConfig.BASE_URL.trimEnd('/')
        return if (clean.startsWith("/")) "$base$clean" else "$base/$clean"
    }

    fun buildStudentPhotoJson(
        fileBytes: ByteArray,
        fileName: String,
        mimeType: String
    ): String {
        val b64 = android.util.Base64.encodeToString(fileBytes, android.util.Base64.NO_WRAP)
        return JSONObject().apply {
            put("photoBase64", b64)
            put("imageBase64", b64)
            put("fileName", fileName)
            put("mimeType", mimeType)
            put("dataUrl", "data:$mimeType;base64,$b64")
        }.toString()
    }

    fun parseStudentPhotoUrl(rawBody: String, fallbackStudentId: String): String {
        val trimmed = rawBody.trim()
        if (trimmed.isBlank()) {
            return normalizePhotoUrl("/students/$fallbackStudentId/photo?v=${System.currentTimeMillis()}")
        }
        val root = JSONObject(trimmed)
        val data = root.optJSONObject("data")
        val student = root.optJSONObject("student") ?: data?.optJSONObject("student")
        val rawUrl = root.firstNonBlank("photoUrl", "photo_url", "profilePhotoUrl", "imageUrl")
            ?: data?.firstNonBlank("photoUrl", "photo_url", "profilePhotoUrl", "imageUrl")
            ?: student?.firstNonBlank("photoUrl", "photo_url", "profilePhotoUrl", "imageUrl")
        if (!rawUrl.isNullOrBlank()) {
            return normalizePhotoUrl(rawUrl)
        }
        return normalizePhotoUrl("/students/$fallbackStudentId/photo?v=${System.currentTimeMillis()}")
    }

    private fun JSONObject.firstNonBlank(vararg keys: String): String? {
        for (key in keys) {
            if (has(key) && !isNull(key)) {
                val raw = opt(key)
                if (raw is JSONObject || raw is org.json.JSONArray) continue
                val value = raw?.toString()?.trim()
                if (!value.isNullOrBlank() && value != "null") {
                    return value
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
