package sg.edu.nus.iss.ui.participant

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import sg.edu.nus.iss.network.JoinSessionBody
import sg.edu.nus.iss.network.RetrofitClient
import sg.edu.nus.iss.network.SessionParticipantDto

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
    val sessionsState: StateFlow<JoinedSessionsState> = _sessionsState.asStateFlow()

    private val _joinState = MutableStateFlow<JoinSessionState>(JoinSessionState.Idle)
    val joinState: StateFlow<JoinSessionState> = _joinState.asStateFlow()

    var resolvedParticipantId: Long? = null
        private set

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
}
