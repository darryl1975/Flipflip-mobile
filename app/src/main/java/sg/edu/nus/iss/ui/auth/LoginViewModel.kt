package sg.edu.nus.iss.ui.auth

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import sg.edu.nus.iss.network.PinVerifyBody
import sg.edu.nus.iss.network.RetrofitClient

sealed interface LoginUiState {
    data object Idle : LoginUiState
    data object Loading : LoginUiState
    data class Success(val email: String) : LoginUiState
    data class Error(val message: String) : LoginUiState
}

class LoginViewModel : ViewModel() {

    private val _uiState = MutableStateFlow<LoginUiState>(LoginUiState.Idle)
    val uiState: StateFlow<LoginUiState> = _uiState.asStateFlow()

    fun verifyPin(email: String, pin: String) {
        if (pin.length != 6) {
            _uiState.value = LoginUiState.Error("Please enter all 6 digits.")
            return
        }

        viewModelScope.launch {
            _uiState.value = LoginUiState.Loading
            try {
                val response = RetrofitClient.apiService.verifyPin(PinVerifyBody(email, pin))
                when {
                    response.isSuccessful && response.body()?.verified == true ->
                        _uiState.value = LoginUiState.Success(email)
                    response.code() == 401 ->
                        _uiState.value = LoginUiState.Error("Invalid, expired, or already used PIN.")
                    else ->
                        _uiState.value = LoginUiState.Error("Verification failed. Please try again.")
                }
            } catch (e: Exception) {
                _uiState.value = LoginUiState.Error("Network error. Please check your connection.")
            }
        }
    }

    fun resetState() {
        _uiState.value = LoginUiState.Idle
    }
}
