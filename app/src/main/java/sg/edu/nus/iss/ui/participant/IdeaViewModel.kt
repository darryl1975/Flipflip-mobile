package sg.edu.nus.iss.ui.participant

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import sg.edu.nus.iss.network.IdeaBus
import sg.edu.nus.iss.network.IdeaDto
import sg.edu.nus.iss.network.RetrofitClient
import sg.edu.nus.iss.network.SubmitIdeaBody

sealed interface IdeasState {
    data object Loading : IdeasState
    data class Success(val ideas: List<IdeaDto>) : IdeasState
    data class Error(val message: String) : IdeasState
}

sealed interface SubmitIdeaState {
    data object Idle : SubmitIdeaState
    data object Loading : SubmitIdeaState
    data object Success : SubmitIdeaState
    data class Error(val message: String) : SubmitIdeaState
}

class IdeaViewModel : ViewModel() {

    private val _ideasState = MutableStateFlow<IdeasState>(IdeasState.Loading)
    val ideasState: StateFlow<IdeasState> = _ideasState.asStateFlow()

    private val _submitState = MutableStateFlow<SubmitIdeaState>(SubmitIdeaState.Idle)
    val submitState: StateFlow<SubmitIdeaState> = _submitState.asStateFlow()

    private var resolvedContributorId: Long? = null

    fun loadIdeas(sessionId: Long) {
        viewModelScope.launch {
            _ideasState.value = IdeasState.Loading
            try {
                val response = RetrofitClient.apiService.getIdeasForSession(sessionId)
                if (response.isSuccessful) {
                    _ideasState.value = IdeasState.Success(response.body() ?: emptyList())
                } else {
                    _ideasState.value = IdeasState.Error("Failed to load ideas.")
                }
            } catch (e: Exception) {
                _ideasState.value = IdeasState.Error("Network error. Please check your connection.")
            }
        }
    }

    fun submitIdea(email: String, sessionId: Long, content: String) {
        viewModelScope.launch {
            _submitState.value = SubmitIdeaState.Loading
            try {
                val contributorId = resolveContributorId(email) ?: return@launch
                val response = RetrofitClient.apiService.submitIdea(
                    sessionId,
                    SubmitIdeaBody(content = content, contributorId = contributorId)
                )
                if (response.isSuccessful) {
                    _submitState.value = SubmitIdeaState.Success
                    IdeaBus.notifyIdeaSubmitted(sessionId)
                } else {
                    val msg = when (response.code()) {
                        400 -> "Invalid idea or session is not active."
                        403 -> "You have not joined this session."
                        404 -> "Session or participant not found."
                        else -> "Failed to submit idea."
                    }
                    _submitState.value = SubmitIdeaState.Error(msg)
                }
            } catch (e: Exception) {
                _submitState.value = SubmitIdeaState.Error("Network error. Please check your connection.")
            }
        }
    }

    fun resetSubmitState() {
        _submitState.value = SubmitIdeaState.Idle
    }

    private suspend fun resolveContributorId(email: String): Long? {
        resolvedContributorId?.let { return it }
        return try {
            val response = RetrofitClient.apiService.getUserByEmail(email)
            if (response.isSuccessful) {
                val id = response.body()!!.id
                resolvedContributorId = id
                id
            } else {
                _submitState.value = SubmitIdeaState.Error("Could not resolve participant account.")
                null
            }
        } catch (e: Exception) {
            _submitState.value = SubmitIdeaState.Error("Network error. Please check your connection.")
            null
        }
    }
}
