package pl.pum.topspot.ui.auth

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import pl.pum.topspot.data.model.GradeScale
import pl.pum.topspot.data.repository.AuthRepository
import pl.pum.topspot.data.repository.AuthResult

data class LoginUiState(
    val username: String = "",
    val password: String = "",
    val rememberMe: Boolean = true,
    val isLoading: Boolean = false,
    val errorMessage: String? = null
)

data class RegisterUiState(
    val username: String = "",
    val password: String = "",
    val confirmPassword: String = "",
    val preferredScale: GradeScale = GradeScale.V_SCALE,
    val isLoading: Boolean = false,
    val errorMessage: String? = null
)

class AuthViewModel(
    private val authRepository: AuthRepository
) : ViewModel() {

    private val _loginState = MutableStateFlow(LoginUiState())
    val loginState: StateFlow<LoginUiState> = _loginState.asStateFlow()

    private val _registerState = MutableStateFlow(RegisterUiState())
    val registerState: StateFlow<RegisterUiState> = _registerState.asStateFlow()

    fun onLoginUsernameChange(value: String) {
        _loginState.update { it.copy(username = value, errorMessage = null) }
    }

    fun onLoginPasswordChange(value: String) {
        _loginState.update { it.copy(password = value, errorMessage = null) }
    }

    fun onRememberMeChange(checked: Boolean) {
        _loginState.update { it.copy(rememberMe = checked) }
    }

    fun submitLogin() {
        val state = _loginState.value
        if (state.isLoading) return

        viewModelScope.launch {
            _loginState.update { it.copy(isLoading = true, errorMessage = null) }
            when (val result = authRepository.login(state.username, state.password, state.rememberMe)) {
                is AuthResult.Success -> {
                    _loginState.value = LoginUiState()
                }
                is AuthResult.Error -> {
                    _loginState.update { it.copy(isLoading = false, errorMessage = result.message) }
                }
            }
        }
    }

    fun onRegisterUsernameChange(value: String) {
        _registerState.update { it.copy(username = value, errorMessage = null) }
    }

    fun onRegisterPasswordChange(value: String) {
        _registerState.update { it.copy(password = value, errorMessage = null) }
    }

    fun onRegisterConfirmPasswordChange(value: String) {
        _registerState.update { it.copy(confirmPassword = value, errorMessage = null) }
    }

    fun onRegisterScaleChange(scale: GradeScale) {
        _registerState.update { it.copy(preferredScale = scale) }
    }

    fun submitRegister() {
        val state = _registerState.value
        if (state.isLoading) return

        viewModelScope.launch {
            _registerState.update { it.copy(isLoading = true, errorMessage = null) }
            val result = authRepository.register(
                username = state.username,
                password = state.password,
                confirmPassword = state.confirmPassword,
                preferredScale = state.preferredScale
            )
            when (result) {
                is AuthResult.Success -> {
                    _registerState.value = RegisterUiState()
                }
                is AuthResult.Error -> {
                    _registerState.update { it.copy(isLoading = false, errorMessage = result.message) }
                }
            }
        }
    }

    fun clearLoginError() {
        _loginState.update { it.copy(errorMessage = null) }
    }

    fun clearRegisterError() {
        _registerState.update { it.copy(errorMessage = null) }
    }

    class Factory(private val authRepository: AuthRepository) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return AuthViewModel(authRepository) as T
        }
    }
}
