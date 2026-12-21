package com.example.ui.screens.students

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.core.network.AcademyRole
import com.example.core.network.ApiResult
import com.example.core.network.RolePermissions
import com.example.core.network.Student
import com.example.core.network.StudentStatus
import com.example.data.AcademyRepository
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.text.Normalizer
import java.util.Locale

enum class StudentStatusFilter(val label: String, val status: StudentStatus?) {
    ALL("All", null),
    ACTIVE("Active", StudentStatus.ACTIVE),
    INACTIVE("Inactive", StudentStatus.INACTIVE),
    TERMINATED("Terminated", StudentStatus.TERMINATED)
}

data class StudentsUiState(
    val isLoading: Boolean = true,
    val isRefreshing: Boolean = false,
    val canRegisterStudents: Boolean = true,
    val searchQuery: String = "",
    val statusFilter: StudentStatusFilter = StudentStatusFilter.ALL,
    val visibleStudents: List<Student> = emptyList(),
    val currentPage: Int = 1,
    val totalPages: Int = 1,
    val totalMatching: Int = 0,
    val errorMessage: String? = null
)

class StudentsViewModel(
    private val repository: AcademyRepository,
    private val permissions: RolePermissions = RolePermissions.forRole(AcademyRole.ADMIN),
    initialFilter: StudentStatusFilter = StudentStatusFilter.ALL
) : ViewModel() {

    private companion object {
        const val PAGE_SIZE = 10
        const val SERVER_FETCH_LIMIT = 20
    }

    private val _uiState = MutableStateFlow(
        StudentsUiState(
            canRegisterStudents = permissions.canRegisterStudents,
            statusFilter = initialFilter
        )
    )
    val uiState: StateFlow<StudentsUiState> = _uiState.asStateFlow()

    private var serverAllRecordsCache: List<Student>? = null
    private var serverTotalPages: Int = 1
    private var searchJob: Job? = null
    private var loadJob: Job? = null

    init {
        loadStudents(page = 1, isRefresh = false)
    }

    fun onSearchQueryChange(query: String) {
        _uiState.update { it.copy(searchQuery = query, currentPage = 1) }
        val cached = serverAllRecordsCache
        if (cached != null) {
            applyLocalFilterAndPagination(cached, page = 1)
            return
        }
        searchJob?.cancel()
        searchJob = viewModelScope.launch {
            delay(320)
            loadStudents(page = 1, isRefresh = true)
        }
    }

    fun onStatusFilterChange(filter: StudentStatusFilter) {
        if (_uiState.value.statusFilter == filter) return
        _uiState.update { it.copy(statusFilter = filter, currentPage = 1) }
        val cached = serverAllRecordsCache
        if (cached != null) {
            applyLocalFilterAndPagination(cached, page = 1)
        } else {
            loadStudents(page = 1, isRefresh = true)
        }
    }

    fun goToPage(page: Int) {
        val target = page.coerceIn(1, _uiState.value.totalPages)
        if (target == _uiState.value.currentPage) return
        val cached = serverAllRecordsCache
        if (cached != null) {
            applyLocalFilterAndPagination(cached, page = target)
        } else {
            loadStudents(page = target, isRefresh = true)
        }
    }

    fun refresh() {
        serverAllRecordsCache = null
        loadStudents(page = 1, isRefresh = true)
    }

    fun loadStudents(page: Int = _uiState.value.currentPage, isRefresh: Boolean = true) {
        if (!permissions.canViewStudents) {
            _uiState.update {
                it.copy(
                    isLoading = false,
                    isRefreshing = false,
                    errorMessage = "Access denied. Your role cannot access the student roster."
                )
            }
            return
        }
        loadJob?.cancel()
        loadJob = viewModelScope.launch {
            val current = _uiState.value
            _uiState.update {
                if (isRefresh && it.visibleStudents.isNotEmpty()) {
                    it.copy(isRefreshing = true, errorMessage = null)
                } else {
                    it.copy(isLoading = true, errorMessage = null)
                }
            }

            val result = repository.getStudents(
                page = page,
                limit = SERVER_FETCH_LIMIT,
                search = current.searchQuery.trim().ifBlank { null },
                status = current.statusFilter.status
            )

            when (result) {
                is ApiResult.Success -> {
                    val data = result.data
                    val isUnpaginatedFromServer =
                        data.totalPages <= 1 && (data.total <= data.students.size || data.students.size > SERVER_FETCH_LIMIT)

                    if (isUnpaginatedFromServer && current.searchQuery.isBlank() && current.statusFilter == StudentStatusFilter.ALL) {
                        serverAllRecordsCache = data.students
                        applyLocalFilterAndPagination(data.students, page = page)
                    } else if (isUnpaginatedFromServer) {
                        // Server returned full filtered/unfiltered list on single page
                        serverTotalPages = 1
                        applyLocalFilterAndPagination(data.students, page = page)
                    } else {
                        serverAllRecordsCache = null
                        serverTotalPages = data.totalPages
                        _uiState.update {
                            it.copy(
                                isLoading = false,
                                isRefreshing = false,
                                visibleStudents = data.students,
                                currentPage = data.page,
                                totalPages = data.totalPages,
                                totalMatching = data.total,
                                errorMessage = null
                            )
                        }
                    }
                }
                is ApiResult.Error -> {
                    _uiState.update {
                        it.copy(
                            isLoading = false,
                            isRefreshing = false,
                            errorMessage = result.message
                        )
                    }
                }
            }
        }
    }

    private fun applyLocalFilterAndPagination(source: List<Student>, page: Int) {
        val state = _uiState.value
        val q = normalizeStudentSearchText(state.searchQuery)
        val phoneQuery = state.searchQuery.filter(Char::isDigit)
        val filtered = source.filter { student ->
            val matchesStatus = state.statusFilter.status == null || student.status == state.statusFilter.status
            val matchesPhone = phoneQuery.isNotBlank() &&
                student.phone.filter(Char::isDigit).contains(phoneQuery)
            val matchesQuery = q.isBlank() ||
                normalizeStudentSearchText(student.fullName).contains(q) ||
                normalizeStudentSearchText(student.studentId).contains(q) ||
                matchesPhone
            matchesStatus && matchesQuery
        }.let { matches ->
            if (q.isBlank()) matches else matches.sortedBy { student ->
                val name = normalizeStudentSearchText(student.fullName)
                val id = normalizeStudentSearchText(student.studentId)
                val phone = student.phone.filter(Char::isDigit)
                when {
                    id == q -> 0
                    phoneQuery.isNotBlank() && phone == phoneQuery -> 1
                    name == q -> 2
                    name.startsWith(q) -> 3
                    else -> 4
                }
            }
        }

        val totalPages = ((filtered.size + PAGE_SIZE - 1) / PAGE_SIZE).coerceAtLeast(1)
        val safePage = page.coerceIn(1, totalPages)
        val fromIndex = (safePage - 1) * PAGE_SIZE
        val toIndex = (fromIndex + PAGE_SIZE).coerceAtMost(filtered.size)
        val slice = if (fromIndex < filtered.size) filtered.subList(fromIndex, toIndex) else emptyList()

        _uiState.update {
            it.copy(
                isLoading = false,
                isRefreshing = false,
                visibleStudents = slice,
                currentPage = safePage,
                totalPages = totalPages,
                totalMatching = filtered.size,
                errorMessage = null
            )
        }
    }

    private fun normalizeStudentSearchText(value: String): String =
        Normalizer.normalize(value, Normalizer.Form.NFKC)
            .lowercase(Locale.ROOT)
            .filterNot(Char::isWhitespace)

    class Factory(
        private val repository: AcademyRepository,
        private val permissions: RolePermissions = RolePermissions.forRole(AcademyRole.ADMIN),
        private val initialFilter: StudentStatusFilter = StudentStatusFilter.ALL
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return StudentsViewModel(repository, permissions, initialFilter) as T
        }
    }
}
