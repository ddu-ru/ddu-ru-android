package com.gildongmu.dduru.presentation.feature.chat.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.gildongmu.dduru.core.common.extension.parseDateTime
import com.gildongmu.dduru.core.common.extension.toRelativeTime
import com.gildongmu.dduru.core.common.state.UiState
import com.gildongmu.dduru.domain.entity.ParticipationException
import com.gildongmu.dduru.domain.entity.mypage.MyPagePostFilter
import com.gildongmu.dduru.domain.repository.MyPageRepository
import com.gildongmu.dduru.domain.repository.ParticipationRepository
import com.gildongmu.dduru.presentation.component.DduruErrorToasts
import com.gildongmu.dduru.presentation.feature.chat.effect.ChatRequestSideEffect
import com.gildongmu.dduru.presentation.feature.chat.uistate.ChatRequestItemUiState
import com.gildongmu.dduru.presentation.feature.chat.uistate.ChatRequestSectionUiState
import com.gildongmu.dduru.presentation.feature.chat.uistate.ChatRequestUiState
import com.gildongmu.dduru.presentation.feature.chat.uistate.ReceivedApplicationStatus
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

@HiltViewModel
class ChatRequestViewModel @Inject constructor(
    private val participationRepository: ParticipationRepository,
    private val myPageRepository: MyPageRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow<UiState<ChatRequestUiState>>(UiState.Loading)
    val uiState: StateFlow<UiState<ChatRequestUiState>> = _uiState.asStateFlow()

    private val _sideEffect = MutableSharedFlow<ChatRequestSideEffect>()
    val sideEffect: SharedFlow<ChatRequestSideEffect> = _sideEffect.asSharedFlow()

    private val _isRefreshing = MutableStateFlow(false)
    val isRefreshing: StateFlow<Boolean> = _isRefreshing.asStateFlow()

    private var loadJob: Job? = null

    init {
        loadParticipations()
    }

    fun onPullToRefresh() {
        if (_isRefreshing.value) return
        _isRefreshing.value = true
        loadParticipations(showLoading = false).invokeOnCompletion { _isRefreshing.value = false }
    }

    fun onContactClick(participationId: String) {
        viewModelScope.launch {
            participationRepository.contactParticipation(participationId.toLong())
                .onSuccess { privateRoomId ->
                    _sideEffect.emit(ChatRequestSideEffect.NavigateToChatRoom(privateRoomId))
                    loadParticipations()
                }
                .onFailure { showError(it) }
        }
    }

    fun onAcceptConfirm(participationId: String) {
        viewModelScope.launch {
            participationRepository.approveParticipation(participationId.toLong())
                .onSuccess { groupRoomId ->
                    loadParticipations(showConfirmedDialog = true, confirmedGroupRoomId = groupRoomId)
                }
                .onFailure {
                    showError(it)
                    loadParticipations()
                }
        }
    }

    fun onRejectConfirm(participationId: String) {
        viewModelScope.launch {
            participationRepository.rejectParticipation(participationId.toLong())
                .onSuccess { loadParticipations() }
                .onFailure {
                    showError(it)
                    loadParticipations()
                }
        }
    }

    private suspend fun showError(throwable: Throwable) {
        val toast = when ((throwable as? ParticipationException)?.errorCode) {
            "PARTICIPATION_NOT_FOUND",
            "DUPLICATE_PARTICIPATION",
            "PARTICIPATION_CONTACT_NOT_ALLOWED",
            "PARTICIPATION_APPROVAL_NOT_ALLOWED",
            "PARTICIPATION_REJECTION_NOT_ALLOWED" -> DduruErrorToasts.RequestProcessed
            "RECRUITMENT_CLOSED", "RECRUITMENT_FULL" -> DduruErrorToasts.ClosedMeetup
            "ACCESS_DENIED", "POST_ACCESS_DENIED" -> DduruErrorToasts.PermissionDenied
            "POST_NOT_FOUND" -> DduruErrorToasts.PostUnavailable
            null -> DduruErrorToasts.ServiceFailed
            else -> DduruErrorToasts.ServerFailed
        }
        _sideEffect.emit(ChatRequestSideEffect.ShowError(toast))
    }

    fun onConfirmedMoveClick() {
        val current = (_uiState.value as? UiState.Success)?.data ?: return
        val groupRoomId = current.confirmedGroupRoomId
        _uiState.value = UiState.Success(
            current.copy(isConfirmedDialogVisible = false, confirmedGroupRoomId = null)
        )
        if (groupRoomId != null) {
            viewModelScope.launch {
                _sideEffect.emit(ChatRequestSideEffect.NavigateToChatRoom(groupRoomId))
            }
        }
    }

    fun onConfirmedDismiss() {
        val current = (_uiState.value as? UiState.Success)?.data ?: return
        _uiState.value = UiState.Success(
            current.copy(isConfirmedDialogVisible = false, confirmedGroupRoomId = null)
        )
    }

    fun refreshMyPostState() {
        val current = (_uiState.value as? UiState.Success)?.data ?: return
        if (current.sections.isNotEmpty()) return
        viewModelScope.launch {
            val hasMyPost = fetchHasMyPost()
            val latest = (_uiState.value as? UiState.Success)?.data ?: return@launch
            if (latest.sections.isNotEmpty()) return@launch
            _uiState.value = UiState.Success(latest.copy(hasMyPost = hasMyPost))
        }
    }

    private suspend fun fetchHasMyPost(): Boolean? =
        myPageRepository.getMyPosts(cursor = null, filter = MyPagePostFilter.ALL)
            .getOrNull()
            ?.posts
            ?.isNotEmpty()

    fun loadParticipations(
        showConfirmedDialog: Boolean = false,
        confirmedGroupRoomId: Long? = null,
        showLoading: Boolean = true
    ): Job {
        loadJob?.cancel()
        return viewModelScope.launch {
            if (showLoading) _uiState.value = UiState.Loading
            participationRepository.getParticipations()
                .onSuccess { list ->
                    val items = list.map { item ->
                        ChatRequestItemUiState(
                            id = item.participationId.toString(),
                            username = item.userName,
                            postTitle = item.postTitle,
                            time = item.appliedAt.parseDateTime().toRelativeTime(),
                            status = when (item.status) {
                                "CONTACTING" -> ReceivedApplicationStatus.CONTACTING
                                "APPROVED" -> ReceivedApplicationStatus.APPROVED
                                "REJECTED" -> ReceivedApplicationStatus.REJECTED
                                else -> ReceivedApplicationStatus.WAITING
                            }
                        )
                    }
                    val sections = buildList {
                        val contacting = items.filter { it.status == ReceivedApplicationStatus.CONTACTING }
                        val waiting = items.filter { it.status == ReceivedApplicationStatus.WAITING }
                        val done = items.filter {
                            it.status == ReceivedApplicationStatus.APPROVED ||
                                it.status == ReceivedApplicationStatus.REJECTED
                        }

                        if (contacting.isNotEmpty()) add(ChatRequestSectionUiState("연락중", contacting))
                        if (waiting.isNotEmpty()) add(ChatRequestSectionUiState("대기중", waiting))
                        if (done.isNotEmpty()) add(ChatRequestSectionUiState("완료", done))
                    }
                    val hasMyPost = if (sections.isEmpty()) fetchHasMyPost() else null
                    _uiState.value = UiState.Success(
                        ChatRequestUiState(
                            sections = sections,
                            hasMyPost = hasMyPost,
                            isConfirmedDialogVisible = showConfirmedDialog,
                            confirmedGroupRoomId = confirmedGroupRoomId
                        )
                    )
                }
                .onFailure {
                    if (showLoading) _uiState.value = UiState.Failure
                }
        }.also { loadJob = it }
    }
}
