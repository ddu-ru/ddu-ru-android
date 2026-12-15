package com.gildongmu.dduru.presentation.feature.mypage.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.gildongmu.dduru.domain.repository.AuthRepository
import com.gildongmu.dduru.domain.repository.WithdrawOutcome
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

@HiltViewModel
class AccountSettingsViewModel @Inject constructor(
    private val authRepository: AuthRepository
) : ViewModel() {
    fun logout(onSuccess: () -> Unit, onFailure: () -> Unit) {
        viewModelScope.launch {
            if (authRepository.logout()) onSuccess() else onFailure()
        }
    }

    fun withdraw(onResult: (WithdrawOutcome) -> Unit) {
        viewModelScope.launch {
            val outcome = authRepository.withdraw()
            if (isActive) onResult(outcome)
        }
    }
}
