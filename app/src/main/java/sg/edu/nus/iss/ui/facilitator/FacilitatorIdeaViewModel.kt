package sg.edu.nus.iss.ui.facilitator

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import sg.edu.nus.iss.network.IdeaBus
import sg.edu.nus.iss.network.IdeaDto
import sg.edu.nus.iss.network.RetrofitClient

sealed interface FacilitatorIdeasState {
    data object Loading : FacilitatorIdeasState
    data class Success(val ideas: List<IdeaDto>) : FacilitatorIdeasState
    data class Error(val message: String) : FacilitatorIdeasState
}

private const val POLL_INTERVAL_MS = 5_000L

class FacilitatorIdeaViewModel : ViewModel() {

    private val _ideasState = MutableStateFlow<FacilitatorIdeasState>(FacilitatorIdeasState.Loading)
    val ideasState: StateFlow<FacilitatorIdeasState> = _ideasState.asStateFlow()

    private var pollJob: Job? = null
    private var busJob: Job? = null
    private var currentSessionId: Long = -1L

    // Called when the screen opens.
    // Active sessions: periodic polling + IdeaBus subscription for live updates.
    // Inactive sessions: single fetch only — data is frozen, no need to poll.
    fun startObserving(sessionId: Long, isActive: Boolean) {
        if (currentSessionId == sessionId && pollJob?.isActive == true) return
        currentSessionId = sessionId
        stopObserving()

        if (isActive) {
            pollJob = viewModelScope.launch {
                while (true) {
                    fetchIdeas(sessionId)
                    delay(POLL_INTERVAL_MS)
                }
            }
            busJob = viewModelScope.launch {
                IdeaBus.ideaSubmitted.collect { submittedSessionId ->
                    if (submittedSessionId == sessionId) fetchIdeas(sessionId)
                }
            }
        } else {
            pollJob = viewModelScope.launch { fetchIdeas(sessionId) }
        }
    }

    fun stopObserving() {
        pollJob?.cancel()
        busJob?.cancel()
        pollJob = null
        busJob = null
    }

    private suspend fun fetchIdeas(sessionId: Long) {
        try {
            val response = RetrofitClient.apiService.getIdeasForSession(sessionId)
            if (response.isSuccessful) {
                _ideasState.value = FacilitatorIdeasState.Success(response.body() ?: emptyList())
            } else if (_ideasState.value !is FacilitatorIdeasState.Success) {
                _ideasState.value = FacilitatorIdeasState.Error("Failed to load ideas.")
            }
        } catch (e: Exception) {
            if (_ideasState.value !is FacilitatorIdeasState.Success) {
                _ideasState.value = FacilitatorIdeasState.Error("Network error. Please check your connection.")
            }
        }
    }

    override fun onCleared() {
        super.onCleared()
        stopObserving()
    }
}
