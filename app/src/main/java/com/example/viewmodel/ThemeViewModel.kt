package com.example.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.theme.ThemePreferencesRepository
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class ThemeViewModel(
  private val themePreferencesRepository: ThemePreferencesRepository,
) : ViewModel() {

  val isDarkMode: StateFlow<Boolean> =
    themePreferencesRepository.isDarkModeFlow.stateIn(
      scope = viewModelScope,
      started = SharingStarted.WhileSubscribed(5000L),
      initialValue = false,
    )

  fun setDarkMode(enabled: Boolean) {
    viewModelScope.launch { themePreferencesRepository.setDarkMode(enabled) }
  }

  fun toggleDarkMode() {
    setDarkMode(!isDarkMode.value)
  }
}
