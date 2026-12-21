package com.example.ui.screens.register

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.core.importexport.BulkImportRowStatus
import com.example.core.importexport.BulkRegistrationState
import com.example.core.importexport.BulkStudentImportRow
import com.example.core.importexport.BulkStudentSpreadsheet
import com.example.core.network.AcademyRole
import com.example.core.network.ApiResult
import com.example.core.network.RolePermissions
import com.example.core.network.Student
import com.example.data.AcademyRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

enum class BulkImportFilter(val label: String) {
    ALL("All"),
    READY("Ready"),
    ISSUES("Issues"),
    SUCCEEDED("Succeeded"),
    FAILED("Failed")
}

data class BulkImportUiState(
    val canRegisterStudents: Boolean = true,
    val isLoadingDirectory: Boolean = false,
    val directoryCount: Int = 0,
    val directoryError: String? = null,
    val fileName: String = "",
    val formatLabel: String = "",
    val parseError: String? = null,
    val rows: List<BulkStudentImportRow> = emptyList(),
    val selectedFilter: BulkImportFilter = BulkImportFilter.ALL,
    val editingRow: BulkStudentImportRow? = null,
    val showConfirmImportDialog: Boolean = false,
    val isImporting: Boolean = false,
    val importedProgressCount: Int = 0,
    val importedTargetCount: Int = 0,
    val importBannerMessage: String? = null,
    val importInterruptedByNetwork: Boolean = false
) {
    val totalCount: Int get() = rows.size
    val validCount: Int get() = rows.count { it.status == BulkImportRowStatus.VALID && it.registrationState != BulkRegistrationState.SUCCEEDED }
    val invalidCount: Int get() = rows.count { it.status == BulkImportRowStatus.INVALID }
    val duplicateCount: Int
        get() = rows.count {
            it.status == BulkImportRowStatus.DUPLICATE_IN_FILE || it.status == BulkImportRowStatus.ALREADY_REGISTERED
        }
    val succeededCount: Int get() = rows.count { it.registrationState == BulkRegistrationState.SUCCEEDED }
    val failedCount: Int get() = rows.count { it.registrationState == BulkRegistrationState.FAILED }
    val retryableCount: Int
        get() = rows.count {
            it.status == BulkImportRowStatus.VALID &&
                (it.registrationState == BulkRegistrationState.FAILED || it.registrationState == BulkRegistrationState.PENDING)
        }

    fun filteredRows(): List<BulkStudentImportRow> {
        return when (selectedFilter) {
            BulkImportFilter.ALL -> rows
            BulkImportFilter.READY -> rows.filter { it.isImportable }
            BulkImportFilter.ISSUES -> rows.filter { it.status != BulkImportRowStatus.VALID }
            BulkImportFilter.SUCCEEDED -> rows.filter { it.registrationState == BulkRegistrationState.SUCCEEDED }
            BulkImportFilter.FAILED -> rows.filter { it.registrationState == BulkRegistrationState.FAILED }
        }
    }
}

class BulkImportViewModel(
    private val repository: AcademyRepository,
    private val permissions: RolePermissions = RolePermissions.forRole(AcademyRole.ADMIN)
) : ViewModel() {

    private val _uiState = MutableStateFlow(
        BulkImportUiState(canRegisterStudents = permissions.canRegisterStudents)
    )
    val uiState: StateFlow<BulkImportUiState> = _uiState.asStateFlow()

    private var existingStudentsCache: List<Student> = emptyList()

    init {
        if (permissions.canRegisterStudents) {
            refreshExistingDirectory()
        }
    }

    fun refreshExistingDirectory() {
        if (!permissions.canRegisterStudents) return
        viewModelScope.launch {
            _uiState.update { it.copy(isLoadingDirectory = true, directoryError = null) }
            val loaded = fetchAllExistingStudents()
            if (loaded != null) {
                existingStudentsCache = loaded
                _uiState.update { state ->
                    val revalidated = if (state.rows.isNotEmpty()) {
                        BulkStudentSpreadsheet.revalidateRows(state.rows, existingStudentsCache)
                    } else {
                        state.rows
                    }
                    state.copy(
                        isLoadingDirectory = false,
                        directoryCount = existingStudentsCache.size,
                        directoryError = null,
                        rows = revalidated
                    )
                }
            } else {
                _uiState.update {
                    it.copy(
                        isLoadingDirectory = false,
                        directoryError = "Could not load full student directory for duplicate checks. Retrying automatically on import."
                    )
                }
            }
        }
    }

    fun loadSpreadsheet(fileName: String, bytes: ByteArray) {
        if (!permissions.canRegisterStudents) {
            _uiState.update {
                it.copy(parseError = "Access denied. Only ADMIN or Registration Officer accounts can import students.")
            }
            return
        }
        viewModelScope.launch {
            if (existingStudentsCache.isEmpty()) {
                _uiState.update { it.copy(isLoadingDirectory = true) }
                fetchAllExistingStudents()?.let { existingStudentsCache = it }
            }
            val parsed = BulkStudentSpreadsheet.parseSpreadsheet(
                fileName = fileName,
                bytes = bytes,
                existingStudents = existingStudentsCache
            )
            _uiState.update {
                it.copy(
                    isLoadingDirectory = false,
                    directoryCount = existingStudentsCache.size,
                    fileName = parsed.fileName,
                    formatLabel = parsed.formatLabel,
                    parseError = parsed.parseError,
                    rows = parsed.rows,
                    selectedFilter = BulkImportFilter.ALL,
                    editingRow = null,
                    showConfirmImportDialog = false,
                    isImporting = false,
                    importedProgressCount = 0,
                    importedTargetCount = 0,
                    importBannerMessage = null,
                    importInterruptedByNetwork = false
                )
            }
        }
    }

    fun onFilterChange(filter: BulkImportFilter) {
        _uiState.update { it.copy(selectedFilter = filter) }
    }

    fun startEditingRow(row: BulkStudentImportRow) {
        if (_uiState.value.isImporting || row.registrationState == BulkRegistrationState.SUCCEEDED) return
        _uiState.update { it.copy(editingRow = row) }
    }

    fun dismissEditRow() {
        _uiState.update { it.copy(editingRow = null) }
    }

    fun saveEditedRow(
        rowNumber: Int,
        fullName: String,
        phone: String,
        dateOfBirth: String,
        gender: String,
        emergencyContact: String,
        emergencyPhone: String,
        notes: String
    ) {
        _uiState.update { current ->
            val updated = current.rows.map { row ->
                if (row.rowNumber == rowNumber) {
                    row.copy(
                        fullName = fullName.trim(),
                        phone = phone.trim(),
                        dateOfBirth = BulkStudentSpreadsheet.normalizeDobValue(dateOfBirth),
                        gender = gender.trim(),
                        emergencyContact = emergencyContact.trim(),
                        emergencyPhone = emergencyPhone.trim(),
                        notes = notes.trim(),
                        registrationState = if (row.registrationState == BulkRegistrationState.FAILED) {
                            BulkRegistrationState.PENDING
                        } else {
                            row.registrationState
                        },
                        registrationError = null
                    )
                } else {
                    row
                }
            }
            current.copy(
                rows = BulkStudentSpreadsheet.revalidateRows(updated, existingStudentsCache),
                editingRow = null
            )
        }
    }

    fun removeRow(rowNumber: Int) {
        if (_uiState.value.isImporting) return
        _uiState.update { current ->
            val remaining = current.rows.filterNot { it.rowNumber == rowNumber }
            current.copy(
                rows = BulkStudentSpreadsheet.revalidateRows(remaining, existingStudentsCache),
                editingRow = null
            )
        }
    }

    fun requestImportConfirmation() {
        val current = _uiState.value
        if (!permissions.canRegisterStudents || current.isImporting) return
        if (current.validCount == 0) {
            _uiState.update {
                it.copy(importBannerMessage = "No valid rows are ready to import. Fix invalid or duplicate rows first.")
            }
            return
        }
        _uiState.update { it.copy(showConfirmImportDialog = true, importBannerMessage = null) }
    }

    fun dismissImportConfirmation() {
        _uiState.update { it.copy(showConfirmImportDialog = false) }
    }

    fun confirmAndStartImport() {
        _uiState.update { it.copy(showConfirmImportDialog = false) }
        executeBatchImport(retryOnlyFailedAndPending = false)
    }

    fun retryRemaining() {
        executeBatchImport(retryOnlyFailedAndPending = true)
    }

    fun clearFile() {
        if (_uiState.value.isImporting) return
        _uiState.update {
            it.copy(
                fileName = "",
                formatLabel = "",
                parseError = null,
                rows = emptyList(),
                selectedFilter = BulkImportFilter.ALL,
                editingRow = null,
                showConfirmImportDialog = false,
                importedProgressCount = 0,
                importedTargetCount = 0,
                importBannerMessage = null,
                importInterruptedByNetwork = false
            )
        }
    }

    private fun executeBatchImport(retryOnlyFailedAndPending: Boolean) {
        if (_uiState.value.isImporting || !permissions.canRegisterStudents) return

        viewModelScope.launch {
            // Re-sync existing directory before submitting so duplicate detection stays fresh
            fetchAllExistingStudents()?.let { latest ->
                existingStudentsCache = latest
                _uiState.update { state ->
                    state.copy(
                        directoryCount = latest.size,
                        rows = BulkStudentSpreadsheet.revalidateRows(state.rows, latest)
                    )
                }
            }

            val targets = _uiState.value.rows.filter { row ->
                row.isImportable && (!retryOnlyFailedAndPending ||
                    row.registrationState == BulkRegistrationState.FAILED ||
                    row.registrationState == BulkRegistrationState.PENDING)
            }.map { it.rowNumber }

            if (targets.isEmpty()) {
                _uiState.update {
                    it.copy(importBannerMessage = "All valid rows have already been registered.")
                }
                return@launch
            }

            _uiState.update {
                it.copy(
                    isImporting = true,
                    importedProgressCount = 0,
                    importedTargetCount = targets.size,
                    importBannerMessage = null,
                    importInterruptedByNetwork = false
                )
            }

            var processed = 0
            var networkInterrupted = false

            for (rowNumber in targets) {
                val rowSnapshot = _uiState.value.rows.firstOrNull { it.rowNumber == rowNumber }
                if (rowSnapshot == null || !rowSnapshot.isImportable) {
                    continue
                }

                _uiState.update { state ->
                    state.copy(
                        rows = state.rows.map {
                            if (it.rowNumber == rowNumber) {
                                it.copy(
                                    registrationState = BulkRegistrationState.IMPORTING,
                                    registrationError = null
                                )
                            } else it
                        }
                    )
                }

                val request = BulkStudentSpreadsheet.toRegisterRequest(rowSnapshot)
                when (val result = repository.registerStudent(request)) {
                    is ApiResult.Success -> {
                        existingStudentsCache = existingStudentsCache + result.data
                        processed += 1
                        _uiState.update { state ->
                            state.copy(
                                importedProgressCount = processed,
                                directoryCount = existingStudentsCache.size,
                                rows = state.rows.map {
                                    if (it.rowNumber == rowNumber) {
                                        it.copy(
                                            registrationState = BulkRegistrationState.SUCCEEDED,
                                            createdStudentId = result.data.studentId,
                                            registrationError = null
                                        )
                                    } else it
                                }
                            )
                        }
                    }
                    is ApiResult.Error -> {
                        processed += 1
                        val isNetworkError = result.statusCode == null
                        _uiState.update { state ->
                            state.copy(
                                importedProgressCount = processed,
                                rows = state.rows.map {
                                    if (it.rowNumber == rowNumber) {
                                        it.copy(
                                            registrationState = BulkRegistrationState.FAILED,
                                            registrationError = result.message
                                        )
                                    } else it
                                }
                            )
                        }
                        if (isNetworkError || result.isUnauthorized) {
                            networkInterrupted = isNetworkError
                            break
                        }
                    }
                }
            }

            _uiState.update { state ->
                val msg = when {
                    networkInterrupted -> "Import paused after a network interruption. ${state.succeededCount} succeeded; tap Retry Remaining to register the remaining ${state.retryableCount} row(s) safely."
                    state.failedCount > 0 -> "Completed: ${state.succeededCount} registered, ${state.failedCount} failed."
                    else -> "Successfully registered ${state.succeededCount} student(s) with generated Student IDs."
                }
                state.copy(
                    isImporting = false,
                    importBannerMessage = msg,
                    importInterruptedByNetwork = networkInterrupted
                )
            }
        }
    }

    private suspend fun fetchAllExistingStudents(): List<Student>? {
        val collected = mutableListOf<Student>()
        var page = 1
        var totalPages = 1
        while (page <= totalPages && page <= 25) {
            when (val res = repository.getStudents(page = page, limit = 100)) {
                is ApiResult.Success -> {
                    collected += res.data.students
                    totalPages = res.data.totalPages.coerceAtLeast(1)
                    if (res.data.students.isEmpty()) break
                    page += 1
                }
                is ApiResult.Error -> {
                    return if (page == 1) null else collected
                }
            }
        }
        return collected
    }

    class Factory(
        private val repository: AcademyRepository,
        private val permissions: RolePermissions = RolePermissions.forRole(AcademyRole.ADMIN)
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return BulkImportViewModel(repository, permissions) as T
        }
    }
}
