package com.handscript.app.presentation.screens.home

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.handscript.app.handwriting.model.HandwritingProfile
import com.handscript.app.handwriting.storage.HandwritingProfileStore
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import javax.inject.Inject

@HiltViewModel
class HomeViewModel @Inject constructor(
    private val profileStore: HandwritingProfileStore,
) : ViewModel() {

    val activeProfile: StateFlow<HandwritingProfile?> =
        combine(profileStore.profiles, profileStore.activeProfileId) { profiles, activeId ->
            profiles.find { it.id == activeId } ?: profiles.firstOrNull()
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    val coveredCount: StateFlow<Int> =
        activeProfile.map { it?.coveredCharacterCount() ?: 0 }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), 0)
}
