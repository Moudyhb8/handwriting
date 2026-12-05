package com.handscript.app.presentation.screens.settings

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.handscript.app.auth.AuthRepository
import com.handscript.app.auth.AuthSession
import com.handscript.app.billing.UsageSnapshot
import com.handscript.app.billing.UsageTracker
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class SettingsViewModel @Inject constructor(
    private val authRepository: AuthRepository,
    private val usageTracker: UsageTracker,
) : ViewModel() {

    val session: StateFlow<AuthSession?> = authRepository.session
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    val usage: StateFlow<UsageSnapshot> = usageTracker.snapshot
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), UsageSnapshot())

    private val _status = MutableStateFlow<String?>(null)
    val status: StateFlow<String?> = _status.asStateFlow()

    init {
        viewModelScope.launch { usageTracker.hydrate() }
    }

    fun signOut() {
        viewModelScope.launch {
            authRepository.signOut()
            _status.value = "Signed out"
        }
    }

    fun deleteLocalData() {
        viewModelScope.launch {
            authRepository.deleteLocalAccountData()
            _status.value = "Local session cleared"
        }
    }
}
