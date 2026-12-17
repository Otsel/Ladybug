package com.ellellsee.ladybug.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.ellellsee.ladybug.data.healthconnect.HealthConnectManager
import com.ellellsee.ladybug.data.repository.NutritionRepository
import com.ellellsee.ladybug.domain.model.ThemeMode
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

sealed interface AppEntryState {
    data object Loading : AppEntryState
    data object Onboarding : AppEntryState
    data object Main : AppEntryState
}

@HiltViewModel
class MainViewModel @Inject constructor(
    repository: NutritionRepository,
    private val healthConnectManager: HealthConnectManager
) : ViewModel() {

    val entryState: StateFlow<AppEntryState> = repository.observeOnboardingCompleted()
        .map { completed ->
            if (completed) AppEntryState.Main else AppEntryState.Onboarding
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = AppEntryState.Loading
        )

    val themeMode: StateFlow<ThemeMode> = repository.observeThemeMode()
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = ThemeMode.SYSTEM
        )

    fun onAppForegrounded() {
        viewModelScope.launch {
            healthConnectManager.syncIfConnected()
        }
    }
}
