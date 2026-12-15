package com.gildongmu.dduru.presentation.feature.matching.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.gildongmu.dduru.core.common.state.UiState
import com.gildongmu.dduru.data.remote.dto.response.post.PostSummaryResponse
import com.gildongmu.dduru.data.remote.service.PostService
import com.gildongmu.dduru.domain.createPost.entity.PopularDestination
import com.gildongmu.dduru.domain.createPost.repository.DestinationRepository
import com.gildongmu.dduru.domain.entity.post.PostLikeState
import com.gildongmu.dduru.domain.repository.PostLikeRepository
import com.gildongmu.dduru.presentation.feature.matching.effect.MatchingSideEffect
import com.gildongmu.dduru.presentation.feature.matching.model.MatchingCompanionType
import com.gildongmu.dduru.presentation.feature.matching.model.MatchingDestinationOption
import com.gildongmu.dduru.presentation.feature.matching.model.MatchingFilterOptions
import com.gildongmu.dduru.presentation.feature.matching.model.MatchingGender
import com.gildongmu.dduru.presentation.feature.matching.model.MatchingPostCardUiModel
import com.gildongmu.dduru.presentation.feature.matching.state.MatchingUiState
import dagger.hilt.android.lifecycle.HiltViewModel
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import javax.inject.Inject
import kotlinx.collections.immutable.toPersistentList
import kotlinx.coroutines.CancellationException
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
class MatchingViewModel @Inject constructor(
    private val postService: PostService,
    private val destinationRepository: DestinationRepository,
    private val postLikeRepository: PostLikeRepository
) : ViewModel() {
    private val _uiState = MutableStateFlow<UiState<MatchingUiState>>(UiState.Loading)
    val uiState: StateFlow<UiState<MatchingUiState>> = _uiState.asStateFlow()

    private val _sideEffect = MutableSharedFlow<MatchingSideEffect>()
    val sideEffect: SharedFlow<MatchingSideEffect> = _sideEffect.asSharedFlow()

    private val _isRefreshing = MutableStateFlow(false)
    val isRefreshing: StateFlow<Boolean> = _isRefreshing.asStateFlow()

    private var savedState = MatchingUiState()
    private var searchJob: Job? = null
    private var postLoadJob: Job? = null
    private var likeVersionAtLoad = 0L
    private var isInitialized = false
    private var destinationOptions = emptyList<MatchingDestinationOption>()

    init {
        observeLikeStates()
    }

    fun initialize(initialDestinationId: Long? = null) {
        if (isInitialized) return
        isInitialized = true
        val initialState = MatchingUiState(
            filters = MatchingFilterOptions(destinationId = initialDestinationId)
        )
        savedState = initialState
        _uiState.value = UiState.Success(initialState)
        loadDestinationOptions()
        loadPosts()
    }

    fun refresh() {
        if (_uiState.value !is UiState.Success || postLoadJob?.isActive == true) return
        loadPosts(showLoading = false)
    }

    fun onPullToRefresh() {
        if (_uiState.value !is UiState.Success) return
        searchJob?.cancel()
        _isRefreshing.value = true
        loadPosts(showLoading = false).invokeOnCompletion { _isRefreshing.value = false }
    }

    fun onNotificationClick() {
        emitSideEffect(MatchingSideEffect.NavigateToNotification)
    }

    fun onMenuClick() {
        emitSideEffect(MatchingSideEffect.NavigateToMenu)
    }

    fun onSearchQueryChange(query: String) {
        updateMatchingUiState {
            copy(searchQuery = query, completedSearchQuery = null)
        }
        searchJob?.cancel()
        postLoadJob?.cancel()
        searchJob = viewModelScope.launch {
            delay(SEARCH_DEBOUNCE_MILLIS)
            loadPosts(showLoading = false)
        }
    }

    fun onSortSelected(sort: String) {
        if ((_uiState.value as? UiState.Success)?.data?.selectedSort == sort) return

        updateMatchingUiState {
            copy(selectedSort = sort)
        }
        loadPosts()
    }

    fun onFiltersApplied(filters: MatchingFilterOptions) {
        updateMatchingUiState { copy(filters = filters) }
        loadPosts()
    }

    fun loadMorePosts() {
        val state = (_uiState.value as? UiState.Success)?.data ?: return
        if (!state.hasNext || state.isLoadingMore || postLoadJob?.isActive == true) return
        loadPosts(append = true)
    }

    fun refreshPosts() {
        loadPosts(showLoading = true)
    }

    fun onPostClick(id: Long) {
        emitSideEffect(MatchingSideEffect.NavigateToPostDetail(id))
    }

    fun onPostLikeClick(id: Long) {
        val post = (_uiState.value as? UiState.Success)?.data?.posts?.firstOrNull { it.id == id } ?: return
        postLikeRepository.toggleLike(id, !post.isLiked)
    }

    private fun observeLikeStates() {
        viewModelScope.launch {
            postLikeRepository.likeStates.collect { likeStates ->
                updateMatchingUiState { copy(posts = posts.applyLikeStates(likeStates)) }
            }
        }
    }

    private fun List<MatchingPostCardUiModel>.applyLikeStates(
        likeStates: Map<Long, PostLikeState>
    ) = map { post ->
        likeStates[post.id]
            ?.takeIf { it.version > likeVersionAtLoad }
            ?.let { post.copy(isLiked = it.isLiked) } ?: post
    }.toPersistentList()

    fun onWriteClick() {
        emitSideEffect(MatchingSideEffect.NavigateToCreatePost)
    }

    private fun emitSideEffect(sideEffect: MatchingSideEffect) {
        viewModelScope.launch {
            _sideEffect.emit(sideEffect)
        }
    }

    private fun updateMatchingUiState(reducer: MatchingUiState.() -> MatchingUiState) {
        savedState = savedState.reducer()
        if (_uiState.value is UiState.Success) {
            _uiState.value = UiState.Success(savedState)
        }
    }

    private fun loadPosts(append: Boolean = false, showLoading: Boolean = true): Job {
        postLoadJob?.cancel()
        if (!append) updateMatchingUiState { copy(isLoadingMore = false, completedSearchQuery = null) }
        val current = savedState
        return viewModelScope.launch {
            val likeVersionAtRequest = postLikeRepository.currentVersion
            if (append) {
                savedState = current.copy(isLoadingMore = true)
                _uiState.value = UiState.Success(savedState)
            } else if (showLoading) {
                _uiState.value = UiState.Loading
            }
            try {
                val response = postService.getPosts(
                    cursor = if (append) current.nextCursor else null,
                    cursorValue = if (append) current.nextCursorValue else null,
                    keyword = current.searchQuery.takeIf { it.isNotBlank() },
                    startDate = current.filters.startDate,
                    endDate = current.filters.endDate,
                    preferredGender = current.filters.preferredGender,
                    minAge = current.filters.minAge,
                    maxAge = current.filters.maxAge,
                    destinationId = current.filters.destinationId,
                    minRecruitCapacity = current.filters.minRecruitCapacity,
                    maxRecruitCapacity = current.filters.maxRecruitCapacity,
                    recruitmentStatus = current.filters.recruitmentStatus,
                    companionType = current.filters.companionType,
                    sort = current.selectedSort.toSortCode()
                )
                val data = response.data ?: error("게시글 목록 응답이 비어있어요.")
                val latest = savedState
                if (!append) likeVersionAtLoad = likeVersionAtRequest
                val responsePosts = data.posts.map { it.toUiModel() }
                savedState = latest.copy(
                    posts = (if (append) latest.posts + responsePosts else responsePosts)
                        .applyLikeStates(postLikeRepository.likeStates.value),
                    destinationOptions = destinationOptions,
                    nextCursor = data.nextCursor,
                    nextCursorValue = data.nextCursorValue,
                    hasNext = data.hasNext,
                    isLoadingMore = false,
                    completedSearchQuery = if (append) latest.completedSearchQuery else current.searchQuery
                )
                _uiState.value = UiState.Success(savedState)
            } catch (exception: CancellationException) {
                throw exception
            } catch (exception: Exception) {
                if (showLoading || append) _uiState.value = UiState.Failure
            }
        }.also { postLoadJob = it }
    }

    private fun String.toSortCode() = when (this) { "조회순" -> "VIEW"; "좋아요순" -> "LIKE"; else -> "LATEST" }

    private fun loadDestinationOptions() {
        viewModelScope.launch {
            destinationRepository.getPopularDestinations()
                .onSuccess { destinations ->
                    destinationOptions = destinations.map { it.toFilterOption() }
                    updateMatchingUiState {
                        copy(destinationOptions = destinationOptions)
                    }
                }
        }
    }

    private companion object {
        const val SEARCH_DEBOUNCE_MILLIS = 300L
    }

    private fun PopularDestination.toFilterOption() = MatchingDestinationOption(
        id = id,
        name = "$countryName $city"
    )

    private fun PostSummaryResponse.toUiModel() =
        MatchingPostCardUiModel(
            id = id,
            title = title,
            authorName = author.nickname,
            location = destination,
            dateRange = compactDateRange(startDate, endDate),
            currentMemberCount = recruitCount,
            maxMemberCount = recruitCapacity,
            gender = when (preferredGender) {
                "M" -> MatchingGender.MALE
                "F" -> MatchingGender.FEMALE
                else -> MatchingGender.ANY
            },
            companionType = when (companionType) {
                "PARTIAL" -> MatchingCompanionType.PARTIAL
                "MEAL" -> MatchingCompanionType.MEAL
                else -> MatchingCompanionType.FULL
            },
            isSuperHost = author.isSuperHost,
            isLiked = hasLiked,
            thumbnailImageUrl = photoUrl,
            thumbnailImageRes = com.gildongmu.dduru.R.drawable.fukuoka
        )

    private fun compactDateRange(startDate: String, endDate: String): String {
        val formatter = DateTimeFormatter.ofPattern("MM.dd")
        val start = startDate.toLocalDateOrNull()
        val end = endDate.toLocalDateOrNull()
        return when {
            start == null || end == null -> "$startDate - $endDate"
            start == end -> start.format(formatter)
            else -> "${start.format(formatter)} - ${end.format(formatter)}"
        }
    }

    private fun String.toLocalDateOrNull(): LocalDate? = runCatching { LocalDate.parse(this) }.getOrNull()
}
