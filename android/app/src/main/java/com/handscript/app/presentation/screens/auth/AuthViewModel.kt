package com.handscript.app.presentation.screens.auth

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.handscript.app.auth.AuthRepository
import com.handscript.app.auth.AuthResult
import com.handscript.app.auth.AuthSession
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class AuthViewModel @Inject constructor(
    private val authRepository: AuthRepository,
) : ViewModel() {

    val session: StateFlow<AuthSession?> = authRepository.session
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    private val _message = MutableStateFlow<String?>(null)
    val message: StateFlow<String?> = _message.asStateFlow()

    val configured: Boolean get() = authRepository.isConfigured()

    init {
        viewModelScope.launch { authRepository.restoreSession() }
    }

    fun signIn(email: String, password: String) {
        viewModelScope.launch {
            when (val result = authRepository.signIn(email, password)) {
                is AuthResult.Success -> _message.value = "Signed in as ${result.session.email}"
                is AuthResult.Notice -> _message.value = result.message
                is AuthResult.Error -> _message.value = result.message
            }
        }
    }

    fun register(email: String, password: String, displayName: String) {
        viewModelScope.launch {
            when (val result = authRepository.register(email, password, displayName)) {
                is AuthResult.Success -> _message.value = "Account created for ${result.session.email}"
                is AuthResult.Notice -> _message.value = result.message
                is AuthResult.Error -> _message.value = result.message
            }
        }
    }

    fun resetPassword(email: String) {
        viewModelScope.launch {
            when (val result = authRepository.requestPasswordReset(email)) {
                is AuthResult.Success -> _message.value = "Signed in"
                is AuthResult.Notice -> _message.value = result.message
                is AuthResult.Error -> _message.value = result.message
            }
        }
    }

    fun signOut() {
        viewModelScope.launch { authRepository.signOut() }
    }
}
