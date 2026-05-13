package sg.edu.nus.iss.ui.facilitator

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import sg.edu.nus.iss.network.IdeaDto
import sg.edu.nus.iss.network.RetrofitClient

sealed interface FacilitatorIdeasState {
    data object Loading : FacilitatorIdeasState
    data class Success(val ideas: List<IdeaDto>) : FacilitatorIdeasState
    data class Error(val message: String) : FacilitatorIdeasState
}

class FacilitatorIdeaViewModel : ViewModel() {

    private val _ideasState = MutableStateFlow<FacilitatorIdeasState>(FacilitatorIdeasState.Loading)
    val ideasState: StateFlow<FacilitatorIdeasState> = _ideasState.asStateFlow()

    fun loadIdeas(sessionId: Long) {
        viewModelScope.launch {
            _ideasState.value = FacilitatorIdeasState.Loading
            try {
                val response = RetrofitClient.apiService.getIdeasForSession(sessionId)
                if (response.isSuccessful) {
                    _ideasState.value = FacilitatorIdeasState.Success(response.body() ?: emptyList())
                } else {
                    _ideasState.value = FacilitatorIdeasState.Error("Failed to load ideas.")
                }
            } catch (e: Exception) {
                _ideasState.value = FacilitatorIdeasState.Error("Network error. Please check your connection.")
            }
        }
    }
}
