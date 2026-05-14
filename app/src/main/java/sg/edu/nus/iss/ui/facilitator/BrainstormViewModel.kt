package sg.edu.nus.iss.ui.facilitator

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import sg.edu.nus.iss.network.BrainstormingSessionDto
import sg.edu.nus.iss.network.CreateSessionBody
import sg.edu.nus.iss.network.RetrofitClient
import sg.edu.nus.iss.ui.common.SessionFilter
import java.time.LocalDateTime

sealed interface SessionsUiState {
    data object Loading : SessionsUiState
    data class Success(val sessions: List<BrainstormingSessionDto>) : SessionsUiState
    data class Error(val message: String) : SessionsUiState
}

sealed interface CreateSessionState {
    data object Idle : CreateSessionState
    data object Loading : CreateSessionState
    data object Success : CreateSessionState
    data class Error(val message: String) : CreateSessionState
}

class BrainstormViewModel : ViewModel() {

    private val _sessionsState = MutableStateFlow<SessionsUiState>(SessionsUiState.Loading)

    private val _createState = MutableStateFlow<CreateSessionState>(CreateSessionState.Idle)
    val createState: StateFlow<CreateSessionState> = _createState.asStateFlow()

    private val _searchQuery = MutableStateFlow("")
    val searchQuery: StateFlow<String> = _searchQuery.asStateFlow()

    private val _statusFilter = MutableStateFlow(SessionFilter.ALL)
    val statusFilter: StateFlow<SessionFilter> = _statusFilter.asStateFlow()

    val isFiltering: StateFlow<Boolean> = combine(_searchQuery, _statusFilter) { query, filter ->
        query.isNotBlank() || filter != SessionFilter.ALL
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), false)

    val sessionsState: StateFlow<SessionsUiState> = combine(
        _sessionsState, _searchQuery, _statusFilter
    ) { state, query, filter ->
        if (state !is SessionsUiState.Success) return@combine state
        SessionsUiState.Success(state.sessions.filter { session ->
            matchesTitle(session.title, query) && matchesFilter(session.startDate, session.endDate, filter)
        })
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), SessionsUiState.Loading)

    private var resolvedFacilitatorId: Long? = null

    fun setSearchQuery(query: String) { _searchQuery.value = query }
    fun setStatusFilter(filter: SessionFilter) { _statusFilter.value = filter }

    fun loadSessions(email: String) {
        viewModelScope.launch {
            _sessionsState.value = SessionsUiState.Loading
            try {
                val facilitatorId = resolvedFacilitatorId ?: run {
                    val userResponse = RetrofitClient.apiService.getUserByEmail(email)
                    if (!userResponse.isSuccessful) {
                        _sessionsState.value = SessionsUiState.Error("Could not resolve facilitator account.")
                        return@launch
                    }
                    val id = userResponse.body()!!.id
                    resolvedFacilitatorId = id
                    id
                }

                val response = RetrofitClient.apiService.getSessionsByFacilitator(facilitatorId)
                if (response.isSuccessful) {
                    _sessionsState.value = SessionsUiState.Success(response.body() ?: emptyList())
                } else {
                    _sessionsState.value = SessionsUiState.Error("Failed to load sessions.")
                }
            } catch (e: Exception) {
                _sessionsState.value = SessionsUiState.Error("Network error. Please check your connection.")
            }
        }
    }

    fun createSession(email: String, title: String, startDate: String, endDate: String) {
        viewModelScope.launch {
            _createState.value = CreateSessionState.Loading
            try {
                val facilitatorId = resolvedFacilitatorId ?: run {
                    val userResponse = RetrofitClient.apiService.getUserByEmail(email)
                    if (!userResponse.isSuccessful) {
                        _createState.value = CreateSessionState.Error("Could not resolve facilitator account.")
                        return@launch
                    }
                    val id = userResponse.body()!!.id
                    resolvedFacilitatorId = id
                    id
                }

                val response = RetrofitClient.apiService.createSession(
                    CreateSessionBody(
                        title = title,
                        startDate = startDate,
                        endDate = endDate,
                        facilitatorId = facilitatorId
                    )
                )
                if (response.isSuccessful) {
                    _createState.value = CreateSessionState.Success
                } else {
                    val msg = when (response.code()) {
                        400 -> "Invalid session details. Check dates and title."
                        404 -> "Facilitator account not found."
                        else -> "Failed to create session."
                    }
                    _createState.value = CreateSessionState.Error(msg)
                }
            } catch (e: Exception) {
                _createState.value = CreateSessionState.Error("Network error. Please check your connection.")
            }
        }
    }

    fun resetCreateState() {
        _createState.value = CreateSessionState.Idle
    }

    fun logout() {
        resolvedFacilitatorId = null
        _sessionsState.value = SessionsUiState.Loading
        _createState.value = CreateSessionState.Idle
        _searchQuery.value = ""
        _statusFilter.value = SessionFilter.ALL
    }

    private fun matchesTitle(title: String, query: String) =
        query.isBlank() || title.contains(query, ignoreCase = true)

    private fun matchesFilter(startDate: String, endDate: String, filter: SessionFilter): Boolean {
        if (filter == SessionFilter.ALL) return true
        val start = runCatching { LocalDateTime.parse(startDate) }.getOrNull() ?: return false
        val end = runCatching { LocalDateTime.parse(endDate) }.getOrNull() ?: return false
        val now = LocalDateTime.now()
        return when (filter) {
            SessionFilter.ACTIVE -> !now.isBefore(start) && !now.isAfter(end)
            SessionFilter.UPCOMING -> now.isBefore(start)
            SessionFilter.PAST -> now.isAfter(end)
            SessionFilter.ALL -> true
        }
    }
}
