package com.gildongmu.dduru.presentation.feature.home.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.gildongmu.dduru.core.common.state.UiState
import com.gildongmu.dduru.domain.entity.post.PostLikeState
import com.gildongmu.dduru.domain.repository.PostLikeRepository
import com.gildongmu.dduru.domain.repository.home.HomeRepository
import com.gildongmu.dduru.presentation.feature.home.DAILY_AI_MATCHING_LIMIT
import com.gildongmu.dduru.presentation.feature.home.effect.HomeSideEffect
import com.gildongmu.dduru.presentation.feature.home.loader.HomeDataLoader
import com.gildongmu.dduru.presentation.feature.home.mapper.toUiModel
import com.gildongmu.dduru.presentation.feature.home.mapper.toUpdatedText
import com.gildongmu.dduru.presentation.feature.home.model.HomeSuperHostCardUiModel
import com.gildongmu.dduru.presentation.feature.home.state.HomeUiState
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.collections.immutable.toImmutableList
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

@HiltViewModel
class HomeViewModel @Inject constructor(
    private val homeRepository: HomeRepository,
    private val postLikeRepository: PostLikeRepository,
    private val homeDataLoader: HomeDataLoader
) : ViewModel() {
    private val _uiState = MutableStateFlow<UiState<HomeUiState>>(UiState.Loading)
    val uiState: StateFlow<UiState<HomeUiState>> = _uiState.asStateFlow()

    private val _sideEffect = MutableSharedFlow<HomeSideEffect>()
    val sideEffect: SharedFlow<HomeSideEffect> = _sideEffect.asSharedFlow()

    private val _isRefreshing = MutableStateFlow(false)
    val isRefreshing: StateFlow<Boolean> = _isRefreshing.asStateFlow()

    private var loadJob: Job? = null
    private var likeVersionAtLoad = 0L

    init {
        loadHome()
        startPopularDestinationTimestampUpdates()
        observeLikeStates()
    }

    fun refresh() {
        if (loadJob?.isActive == true || _uiState.value !is UiState.Success) return
        loadHome()
    }

    fun onPullToRefresh() {
        if (loadJob?.isActive == true) return
        _isRefreshing.value = true
        loadHome().invokeOnCompletion { _isRefreshing.value = false }
    }

    fun onNotificationClick() {
        emitSideEffect(HomeSideEffect.NavigateToNotification)
    }

    fun onMenuClick() {
        emitSideEffect(HomeSideEffect.NavigateToMenu)
    }

    fun onUpcomingTripTaskClick() {
        emitSideEffect(HomeSideEffect.NavigateToUpcomingTripTask)
    }

    fun onRefreshPopularDestinationClick() {
        val currentState = (_uiState.value as? UiState.Success)?.data ?: return
        if (currentState.isPopularDestinationsRefreshing) return

        updateHomeUiState {
            copy(
                isPopularDestinationsRefreshing = true,
                popularDestinationsRefreshFailed = false
            )
        }

        viewModelScope.launch {
            homeRepository.getHomePopularDestinations()
                .onSuccess { popularDestinations ->
                    updateHomeUiState {
                        copy(
                            popularDestinations = popularDestinations.items
                                .map { it.toUiModel() }
                                .toImmutableList(),
                            popularDestinationUpdatedAt = popularDestinations.updatedAt,
                            popularDestinationUpdatedText = popularDestinations.updatedAt.toUpdatedText(),
                            isPopularDestinationsRefreshing = false,
                            popularDestinationsRefreshFailed = false
                        )
                    }
                }
                .onFailure {
                    updateHomeUiState {
                        copy(
                            isPopularDestinationsRefreshing = false,
                            popularDestinationsRefreshFailed = true
                        )
                    }
                }
        }
    }

    fun onPopularDestinationClick(id: Long) {
        emitSideEffect(HomeSideEffect.NavigateToDestination(id))
    }

    fun onAiMatchingPassClick() {
        updateAiMatchingUsedCount()
    }

    fun onAiMatchingAcceptClick() {
        val postId = (_uiState.value as? UiState.Success)
            ?.data
            ?.aiMatchingCard
            ?.postId
            ?: return
        emitSideEffect(HomeSideEffect.NavigateToMatchingDetail(postId))
    }

    fun onSuperHostMoreClick() {
        emitSideEffect(HomeSideEffect.NavigateToMatching)
    }

    fun onSuperHostClick(id: Long) {
        emitSideEffect(HomeSideEffect.NavigateToMatchingDetail(id))
    }

    fun onSuperHostLikeClick(id: Long) {
        val superHost = (_uiState.value as? UiState.Success)?.data?.superHosts?.firstOrNull { it.id == id } ?: return
        postLikeRepository.toggleLike(id, !superHost.isLiked)
    }

    private fun observeLikeStates() {
        viewModelScope.launch {
            postLikeRepository.likeStates.collect { likeStates ->
                updateHomeUiState { copy(superHosts = superHosts.applyLikeStates(likeStates)) }
            }
        }
    }

    private fun List<HomeSuperHostCardUiModel>.applyLikeStates(
        likeStates: Map<Long, PostLikeState>
    ) = map { item ->
        likeStates[item.id]
            ?.takeIf { it.version > likeVersionAtLoad }
            ?.let { item.copy(isLiked = it.isLiked) } ?: item
    }

    fun onCompanionMoreClick() {
        emitSideEffect(HomeSideEffect.NavigateToMatching)
    }

    fun onCompanionClick(id: Long) {
        emitSideEffect(HomeSideEffect.NavigateToMatchingDetail(id))
    }

    fun onCreateTravelRoomClick() {
        emitSideEffect(HomeSideEffect.NavigateToCreateTravelRoom)
    }

    fun onTravelStyleSurveyClick() {
        emitSideEffect(HomeSideEffect.NavigateToTravelStyleSurvey)
    }

    fun onTravelPreferencesClick() {
        emitSideEffect(HomeSideEffect.NavigateToTravelPreferences)
    }

    fun onRetrySurveyStateClick() {
        val currentState = (_uiState.value as? UiState.Success)?.data ?: return
        if (currentState.isSurveyStateRefreshing) return

        updateHomeUiState { copy(isSurveyStateRefreshing = true) }
        viewModelScope.launch {
            val surveyState = homeDataLoader.loadSurveyState()
            updateHomeUiState {
                copy(
                    surveyState = surveyState,
                    isSurveyStateRefreshing = false
                )
            }
        }
    }

    fun onRetryAiMatchingClick() {
        val currentState = (_uiState.value as? UiState.Success)?.data ?: return
        if (!currentState.isAiMatchingEnabled || currentState.isAiMatchingRefreshing) return

        updateHomeUiState { copy(isAiMatchingRefreshing = true) }
        viewModelScope.launch {
            val result = homeDataLoader.loadMateRecommendations()
            updateHomeUiState {
                result.fold(
                    onSuccess = { recommendations ->
                        with(homeDataLoader) {
                            copy(
                                aiMatchingUsedCount = recommendations.usedCount(),
                                aiMatchingCard = recommendations.toCardOrNull(),
                                aiMatchingLoadFailed = false,
                                isAiMatchingRefreshing = false
                            )
                        }
                    },
                    onFailure = {
                        copy(aiMatchingLoadFailed = true, isAiMatchingRefreshing = false)
                    }
                )
            }
        }
    }

    fun onRetryDestinationPreferenceClick() {
        val currentState = (_uiState.value as? UiState.Success)?.data ?: return
        if (currentState.isDestinationPreferenceRefreshing) return

        updateHomeUiState { copy(isDestinationPreferenceRefreshing = true) }
        viewModelScope.launch {
            val preferenceState = homeDataLoader.loadDestinationPreferenceState()
            updateHomeUiState {
                copy(
                    destinationPreferenceState = preferenceState,
                    isDestinationPreferenceRefreshing = false
                )
            }
        }
    }

    private fun emitSideEffect(sideEffect: HomeSideEffect) {
        viewModelScope.launch {
            _sideEffect.emit(sideEffect)
        }
    }

    private fun loadHome(): Job {
        return viewModelScope.launch {
            val likeVersionAtRequest = postLikeRepository.currentVersion
            val currentState = (_uiState.value as? UiState.Success)?.data
            if (currentState == null) _uiState.value = UiState.Loading
            homeDataLoader()
                .onSuccess { loadedState ->
                    likeVersionAtLoad = likeVersionAtRequest
                    val superHosts = loadedState.superHosts.applyLikeStates(postLikeRepository.likeStates.value)
                    val latestState = (_uiState.value as? UiState.Success)?.data
                    _uiState.value = UiState.Success(
                        latestState?.copy(
                            upcomingTrip = loadedState.upcomingTrip,
                            popularDestinations = loadedState.popularDestinations,
                            popularDestinationUpdatedAt = loadedState.popularDestinationUpdatedAt,
                            popularDestinationUpdatedText = loadedState.popularDestinationUpdatedText,
                            surveyState = loadedState.surveyState,
                            destinationPreferenceState = loadedState.destinationPreferenceState,
                            superHosts = superHosts,
                            sameDestinationCompanions = loadedState.sameDestinationCompanions,
                            sameAgeCompanions = loadedState.sameAgeCompanions
                        ) ?: loadedState.copy(superHosts = superHosts)
                    )
                }
                .onFailure {
                    if (currentState == null) _uiState.value = UiState.Failure
                }
        }.also { loadJob = it }
    }

    private fun updateAiMatchingUsedCount() {
        updateHomeUiState {
            val nextUsedCount = aiMatchingUsedCount + 1

            copy(
                aiMatchingUsedCount = nextUsedCount,
                aiMatchingCard = aiMatchingCard.takeIf {
                    nextUsedCount < DAILY_AI_MATCHING_LIMIT
                }
            )
        }
    }

    private fun startPopularDestinationTimestampUpdates() {
        viewModelScope.launch {
            while (true) {
                delay(POPULAR_DESTINATION_TIMESTAMP_REFRESH_MILLIS)
                updateHomeUiState {
                    val updatedAt = popularDestinationUpdatedAt ?: return@updateHomeUiState this
                    copy(popularDestinationUpdatedText = updatedAt.toUpdatedText())
                }
            }
        }
    }

    private fun updateHomeUiState(reducer: HomeUiState.() -> HomeUiState) {
        val currentState = _uiState.value

        if (currentState is UiState.Success) {
            _uiState.value = UiState.Success(currentState.data.reducer())
        }
    }

    private companion object {
        const val POPULAR_DESTINATION_TIMESTAMP_REFRESH_MILLIS = 60_000L
    }
}
