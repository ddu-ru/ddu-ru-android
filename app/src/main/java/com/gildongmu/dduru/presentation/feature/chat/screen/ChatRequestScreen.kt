package com.gildongmu.dduru.presentation.feature.chat.screen

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.repeatOnLifecycle
import com.gildongmu.dduru.core.common.state.UiState
import com.gildongmu.dduru.core.designsystem.component.DduruLoadingScreen
import com.gildongmu.dduru.core.designsystem.theme.DduruTheme
import com.gildongmu.dduru.presentation.component.DduruPullToRefreshBox
import com.gildongmu.dduru.presentation.component.DduruServiceFailureScreen
import com.gildongmu.dduru.presentation.component.LocalDduruErrorToast
import com.gildongmu.dduru.presentation.feature.chat.component.ApplicationCard
import com.gildongmu.dduru.presentation.feature.chat.component.ApplicationCardAction
import com.gildongmu.dduru.presentation.feature.chat.component.ChatEmptyState
import com.gildongmu.dduru.presentation.feature.chat.component.ChatSectionHeader
import com.gildongmu.dduru.presentation.feature.chat.component.ParticipationCard
import com.gildongmu.dduru.presentation.feature.chat.component.ParticipationDialog
import com.gildongmu.dduru.presentation.feature.chat.component.ParticipationDialogType
import com.gildongmu.dduru.presentation.feature.chat.effect.ChatRequestSideEffect
import com.gildongmu.dduru.presentation.feature.chat.uistate.ChatRequestItemUiState
import com.gildongmu.dduru.presentation.feature.chat.uistate.ChatRequestSectionUiState
import com.gildongmu.dduru.presentation.feature.chat.uistate.ChatRequestUiState
import com.gildongmu.dduru.presentation.feature.chat.uistate.ReceivedApplicationStatus
import com.gildongmu.dduru.presentation.feature.chat.viewmodel.ChatRequestViewModel
import com.gildongmu.dduru.presentation.navigation.BottomNavBarHeight

@Composable
fun ChatRequestRoute(
    onNavigateToChatRoom: (Long) -> Unit = {},
    onCreatePostClick: () -> Unit = {},
    onMyPostsClick: () -> Unit = {},
    viewModel: ChatRequestViewModel = hiltViewModel()
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val isRefreshing by viewModel.isRefreshing.collectAsStateWithLifecycle()
    val errorToast = LocalDduruErrorToast.current

    LaunchedEffect(Unit) {
        viewModel.sideEffect.collect { effect ->
            when (effect) {
                is ChatRequestSideEffect.NavigateToChatRoom -> onNavigateToChatRoom(effect.chatRoomId)
                is ChatRequestSideEffect.ShowError -> errorToast.show(effect.toast)
            }
        }
    }

    val lifecycleOwner = LocalLifecycleOwner.current
    LaunchedEffect(lifecycleOwner) {
        lifecycleOwner.lifecycle.repeatOnLifecycle(Lifecycle.State.RESUMED) {
            viewModel.refreshMyPostState()
        }
    }

    when (val state = uiState) {
        is UiState.Loading -> DduruLoadingScreen()
        is UiState.Success -> ChatRequestScreen(
            uiState = state.data,
            onAcceptConfirm = viewModel::onAcceptConfirm,
            onRejectConfirm = viewModel::onRejectConfirm,
            onContactClick = viewModel::onContactClick,
            onConfirmedMoveClick = viewModel::onConfirmedMoveClick,
            onConfirmedDismiss = viewModel::onConfirmedDismiss,
            isRefreshing = isRefreshing,
            onRefresh = viewModel::onPullToRefresh,
            onCreatePostClick = onCreatePostClick,
            onMyPostsClick = onMyPostsClick
        )
        is UiState.Failure -> DduruServiceFailureScreen(onRetryClick = { viewModel.loadParticipations() })
        else -> Unit
    }
}

@Composable
private fun ChatRequestScreen(
    modifier: Modifier = Modifier,
    uiState: ChatRequestUiState = ChatRequestUiState(),
    onRejectConfirm: (String) -> Unit = {},
    onAcceptConfirm: (String) -> Unit = {},
    onContactClick: (String) -> Unit = {},
    onConfirmedMoveClick: () -> Unit = {},
    onConfirmedDismiss: () -> Unit = {},
    isRefreshing: Boolean = false,
    onRefresh: () -> Unit = {},
    onCreatePostClick: () -> Unit = {},
    onMyPostsClick: () -> Unit = {}
) {
    var dialogTargetId by rememberSaveable { mutableStateOf<String?>(null) }
    var dialogTypeName by rememberSaveable { mutableStateOf<String?>(null) }

    val dialogType = dialogTypeName?.let { ParticipationDialogType.valueOf(it) }

    if (dialogTargetId != null && dialogType != null) {
        val id = dialogTargetId!!
        val type = dialogType
        ParticipationDialog(
            type = type,
            onDismiss = {
                dialogTargetId = null
                dialogTypeName = null
            },
            onConfirm = {
                dialogTargetId = null
                dialogTypeName = null
                when (type) {
                    ParticipationDialogType.REJECT -> onRejectConfirm(id)
                    ParticipationDialogType.ACCEPT -> onAcceptConfirm(id)
                    ParticipationDialogType.CONFIRMED -> Unit
                }
            }
        )
    }

    if (uiState.isConfirmedDialogVisible) {
        ParticipationDialog(
            type = ParticipationDialogType.CONFIRMED,
            onDismiss = onConfirmedDismiss,
            onConfirm = onConfirmedMoveClick
        )
    }

    DduruPullToRefreshBox(
        isRefreshing = isRefreshing,
        onRefresh = onRefresh,
        modifier = modifier.fillMaxSize()
    ) {
        if (uiState.sections.isEmpty()) {
            when (uiState.hasMyPost) {
                false -> ChatEmptyState(
                    message = "받은 동행 요청이 없어요.\n여행을 등록하고 새로운 동행을 모집해 보세요!",
                    actionText = "동행 모집하기",
                    onActionClick = onCreatePostClick,
                    modifier = Modifier.padding(top = 139.dp)
                )
                true -> ChatEmptyState(
                    message = "받은 동행 요청이 없어요.\n새로운 요청은 이곳에서 확인할 수 있어요.",
                    actionText = "내 모집글 보기",
                    onActionClick = onMyPostsClick,
                    modifier = Modifier.padding(top = 139.dp)
                )
                null -> ChatEmptyState(
                    message = "받은 동행 요청이 없어요.\n새로운 요청은 이곳에서 확인할 수 있어요.",
                    modifier = Modifier.padding(top = 139.dp)
                )
            }
        } else {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(bottom = BottomNavBarHeight)
            ) {
                uiState.sections.forEach { section ->
                    item {
                        ChatSectionHeader(
                            title = section.sectionTitle,
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp).padding(top = 12.dp)
                        )
                    }
                    items(section.items, key = { it.id }) { item ->
                        when (item.status) {
                            ReceivedApplicationStatus.CONTACTING -> ParticipationCard(
                                username = item.username,
                                postTitle = item.postTitle,
                                time = item.time,
                                statusLabel = "연락중",
                                onReject = {
                                    dialogTargetId = item.id
                                    dialogTypeName = ParticipationDialogType.REJECT.name
                                },
                                onAccept = {
                                    dialogTargetId = item.id
                                    dialogTypeName = ParticipationDialogType.ACCEPT.name
                                }
                            )
                            ReceivedApplicationStatus.WAITING -> ParticipationCard(
                                username = item.username,
                                postTitle = item.postTitle,
                                time = item.time,
                                statusLabel = "연락 대기중",
                                badgeBackgroundColor = DduruTheme.colors.gray200,
                                badgeTextColor = DduruTheme.colors.gray500,
                                onReject = {
                                    dialogTargetId = item.id
                                    dialogTypeName = ParticipationDialogType.REJECT.name
                                },
                                onAccept = {
                                    dialogTargetId = item.id
                                    dialogTypeName = ParticipationDialogType.ACCEPT.name
                                }
                            )
                            ReceivedApplicationStatus.APPROVED -> ApplicationCard(
                                username = item.username,
                                postTitle = item.postTitle,
                                time = item.time,
                                statusLabel = "수락됨",
                                statusBgColor = DduruTheme.colors.acceptGreenBg,
                                statusTextColor = DduruTheme.colors.acceptGreen,
                                action = ApplicationCardAction.NONE,
                                onActionClick = {}
                            )
                            ReceivedApplicationStatus.REJECTED -> ApplicationCard(
                                username = item.username,
                                postTitle = item.postTitle,
                                time = item.time,
                                statusLabel = "거절됨",
                                statusBgColor = DduruTheme.colors.rejectRedBg,
                                statusTextColor = DduruTheme.colors.rejectRed,
                                action = ApplicationCardAction.NONE,
                                onActionClick = {}
                            )
                        }
                    }
                }
            }
        }
    }
}

private val previewUiState = ChatRequestUiState(
    sections = listOf(
        ChatRequestSectionUiState(
            sectionTitle = "연락중",
            items = listOf(
                ChatRequestItemUiState(
                    id = "1",
                    username = "username",
                    postTitle = "제주 애월 2박 3일",
                    time = "방금",
                    status = ReceivedApplicationStatus.CONTACTING
                ),
                ChatRequestItemUiState(
                    id = "2",
                    username = "username",
                    postTitle = "제주 애월 2박 3일",
                    time = "방금",
                    status = ReceivedApplicationStatus.WAITING
                )
            )
        ),
        ChatRequestSectionUiState(
            sectionTitle = "완료",
            items = listOf(
                ChatRequestItemUiState(
                    id = "3",
                    username = "username",
                    postTitle = "제주 애월 2박 3일",
                    time = "방금",
                    status = ReceivedApplicationStatus.APPROVED
                ),
                ChatRequestItemUiState(
                    id = "4",
                    username = "username",
                    postTitle = "제주 애월 2박 3일",
                    time = "방금",
                    status = ReceivedApplicationStatus.REJECTED
                )
            )
        )
    )
)

@Preview(showBackground = true, widthDp = 375, heightDp = 812)
@Composable
private fun ChatRequestScreenPreview() {
    DduruTheme {
        ChatRequestScreen(uiState = previewUiState)
    }
}

@Preview(showBackground = true, widthDp = 375, heightDp = 812)
@Composable
private fun ChatRequestScreenDialogPreview() {
    DduruTheme {
        Box(modifier = Modifier.fillMaxSize()) {
            ChatRequestScreen(uiState = previewUiState)
            ParticipationDialog(
                type = ParticipationDialogType.REJECT,
                onDismiss = {},
                onConfirm = {}
            )
        }
    }
}

@Preview(showBackground = true, widthDp = 375, heightDp = 812)
@Composable
private fun ChatRequestScreenEmptyNoPostPreview() {
    DduruTheme {
        ChatRequestScreen(uiState = ChatRequestUiState(hasMyPost = false))
    }
}

@Preview(showBackground = true, widthDp = 375, heightDp = 812)
@Composable
private fun ChatRequestScreenEmptyHasPostPreview() {
    DduruTheme {
        ChatRequestScreen(uiState = ChatRequestUiState(hasMyPost = true))
    }
}

@Preview(showBackground = true, widthDp = 375, heightDp = 812)
@Composable
private fun ChatRequestScreenEmptyUnknownPreview() {
    DduruTheme {
        ChatRequestScreen(uiState = ChatRequestUiState(hasMyPost = null))
    }
}
