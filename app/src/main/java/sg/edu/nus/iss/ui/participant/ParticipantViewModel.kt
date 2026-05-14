package sg.edu.nus.iss.ui.participant

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import sg.edu.nus.iss.network.JoinSessionBody
import sg.edu.nus.iss.network.RetrofitClient
import sg.edu.nus.iss.network.SessionParticipantDto
import sg.edu.nus.iss.ui.common.SessionFilter
import java.time.LocalDateTime

sealed interface JoinedSessionsState {
    data object Loading : JoinedSessionsState
    data class Success(val sessions: List<SessionParticipantDto>) : JoinedSessionsState
    data class Error(val message: String) : JoinedSessionsState
}

sealed interface JoinSessionState {
    data object Idle : JoinSessionState
    data object Loading : JoinSessionState
    data object Success : JoinSessionState
    data class Error(val message: String) : JoinSessionState
}

class ParticipantViewModel : ViewModel() {

    private val _sessionsState = MutableStateFlow<JoinedSessionsState>(JoinedSessionsState.Loading)

    private val _joinState = MutableStateFlow<JoinSessionState>(JoinSessionState.Idle)
    val joinState: StateFlow<JoinSessionState> = _joinState.asStateFlow()

    private val _searchQuery = MutableStateFlow("")
    val searchQuery: StateFlow<String> = _searchQuery.asStateFlow()

    private val _statusFilter = MutableStateFlow(SessionFilter.ALL)
    val statusFilter: StateFlow<SessionFilter> = _statusFilter.asStateFlow()

    val isFiltering: StateFlow<Boolean> = combine(_searchQuery, _statusFilter) { query, filter ->
        query.isNotBlank() || filter != SessionFilter.ALL
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), false)

    val sessionsState: StateFlow<JoinedSessionsState> = combine(
        _sessionsState, _searchQuery, _statusFilter
    ) { state, query, filter ->
        if (state !is JoinedSessionsState.Success) return@combine state
        JoinedSessionsState.Success(state.sessions.filter { session ->
            matchesTitle(session.sessionTitle, query) &&
                matchesFilter(session.sessionStartDate, session.sessionEndDate, filter)
        })
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), JoinedSessionsState.Loading)

    private var resolvedParticipantId: Long? = null

    fun setSearchQuery(query: String) { _searchQuery.value = query }
    fun setStatusFilter(filter: SessionFilter) { _statusFilter.value = filter }

    fun loadJoinedSessions(email: String) {
        viewModelScope.launch {
            _sessionsState.value = JoinedSessionsState.Loading
            try {
                val participantId = resolveUserId(email) ?: return@launch
                val response = RetrofitClient.apiService.getSessionsJoinedByUser(participantId)
                if (response.isSuccessful) {
                    _sessionsState.value = JoinedSessionsState.Success(response.body() ?: emptyList())
                } else {
                    _sessionsState.value = JoinedSessionsState.Error("Failed to load sessions.")
                }
            } catch (e: Exception) {
                _sessionsState.value = JoinedSessionsState.Error("Network error. Please check your connection.")
            }
        }
    }

    fun joinSession(email: String, joinCode: String) {
        viewModelScope.launch {
            _joinState.value = JoinSessionState.Loading
            try {
                val participantId = resolveUserId(email) ?: run {
                    _joinState.value = JoinSessionState.Error("Could not resolve participant account.")
                    return@launch
                }
                val response = RetrofitClient.apiService.joinSession(
                    JoinSessionBody(joinCode = joinCode, userId = participantId)
                )
                if (response.isSuccessful) {
                    _joinState.value = JoinSessionState.Success
                } else {
                    val msg = when (response.code()) {
                        400 -> "Unable to join: invalid code, session ended, or already joined."
                        404 -> "Session or account not found."
                        else -> "Failed to join session."
                    }
                    _joinState.value = JoinSessionState.Error(msg)
                }
            } catch (e: Exception) {
                _joinState.value = JoinSessionState.Error("Network error. Please check your connection.")
            }
        }
    }

    fun resetJoinState() {
        _joinState.value = JoinSessionState.Idle
    }

    fun logout() {
        resolvedParticipantId = null
        _sessionsState.value = JoinedSessionsState.Loading
        _joinState.value = JoinSessionState.Idle
        _searchQuery.value = ""
        _statusFilter.value = SessionFilter.ALL
    }

    private suspend fun resolveUserId(email: String): Long? {
        resolvedParticipantId?.let { return it }
        val response = RetrofitClient.apiService.getUserByEmail(email)
        return if (response.isSuccessful) {
            val id = response.body()!!.id
            resolvedParticipantId = id
            id
        } else {
            _sessionsState.value = JoinedSessionsState.Error("Could not resolve participant account.")
            null
        }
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
