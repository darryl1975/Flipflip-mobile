package sg.edu.nus.iss.ui.auth

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import sg.edu.nus.iss.network.PinRequestBody
import sg.edu.nus.iss.network.RetrofitClient

sealed interface RequestUiState {
    data object Idle : RequestUiState
    data object Loading : RequestUiState
    data class Success(val email: String) : RequestUiState
    data class Error(val message: String) : RequestUiState
}

class RequestViewModel : ViewModel() {

    private val _uiState = MutableStateFlow<RequestUiState>(RequestUiState.Idle)
    val uiState: StateFlow<RequestUiState> = _uiState.asStateFlow()

    fun requestPin(email: String) {
        if (email.isBlank() || !android.util.Patterns.EMAIL_ADDRESS.matcher(email).matches()) {
            _uiState.value = RequestUiState.Error("Please enter a valid email address.")
            return
        }

        viewModelScope.launch {
            _uiState.value = RequestUiState.Loading
            try {
                val response = RetrofitClient.apiService.requestPin(PinRequestBody(email))
                if (response.isSuccessful) {
                    _uiState.value = RequestUiState.Success(email)
                } else {
                    _uiState.value = RequestUiState.Error("Failed to send PIN. Please try again.")
                }
            } catch (e: Exception) {
                _uiState.value = RequestUiState.Error("Network error. Please check your connection.")
            }
        }
    }

    fun resetState() {
        _uiState.value = RequestUiState.Idle
    }
}
