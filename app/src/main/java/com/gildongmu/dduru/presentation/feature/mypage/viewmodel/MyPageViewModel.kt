package com.gildongmu.dduru.presentation.feature.mypage.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.gildongmu.dduru.core.common.state.UiState
import com.gildongmu.dduru.domain.entity.mypage.AvailableDate
import com.gildongmu.dduru.domain.entity.mypage.DestinationPreference
import com.gildongmu.dduru.domain.entity.mypage.TravelStyleSummary
import com.gildongmu.dduru.domain.repository.MyPageRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

data class MyPageUiState(
    val nickname: String = "",
    val bio: String? = null,
    val profileImageUrl: String? = null,
    val destinations: List<DestinationPreference> = emptyList(),
    val dateRanges: List<AvailableDate> = emptyList(),
    val travelStyle: TravelStyleSummary? = null
)

@HiltViewModel
class MyPageViewModel @Inject constructor(
    private val myPageRepository: MyPageRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow<UiState<MyPageUiState>>(
        myPageRepository.cachedOverview?.let { UiState.Success(it.toUiState()) } ?: UiState.Loading
    )
    val uiState: StateFlow<UiState<MyPageUiState>> = _uiState.asStateFlow()

    fun loadMyPage() {
        viewModelScope.launch {
            if (_uiState.value !is UiState.Success) _uiState.value = UiState.Loading

            myPageRepository.getOverview()
                .onSuccess { overview ->
                    _uiState.value = UiState.Success(
                        overview.toUiState()
                    )
                }
                .onFailure {
                    if (_uiState.value !is UiState.Success) _uiState.value = UiState.Failure
                }
        }
    }
}

private fun com.gildongmu.dduru.domain.entity.mypage.MyPageOverview.toUiState() = MyPageUiState(
    nickname = nickname,
    bio = bio,
    profileImageUrl = profileImageUrl,
    destinations = destinations,
    dateRanges = availableDates,
    travelStyle = travelStyleSummary
)
