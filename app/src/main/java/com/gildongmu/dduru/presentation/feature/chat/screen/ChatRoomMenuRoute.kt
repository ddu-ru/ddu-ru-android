package com.gildongmu.dduru.presentation.feature.chat.screen

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.gildongmu.dduru.presentation.component.DduruToastMessage
import com.gildongmu.dduru.presentation.component.LocalDduruErrorToast
import com.gildongmu.dduru.presentation.feature.chat.viewmodel.ChatRoomMenuViewModel

@Composable
fun ChatRoomMenuRoute(
    chatRoomId: Long,
    onBackClick: () -> Unit,
    viewModel: ChatRoomMenuViewModel = hiltViewModel()
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val snackbar = LocalDduruErrorToast.current

    LaunchedEffect(chatRoomId) {
        viewModel.load(chatRoomId)
    }

    LaunchedEffect(Unit) {
        viewModel.message.collect { message ->
            snackbar.show(DduruToastMessage("알림", message))
        }
    }

    ChatRoomMenuScreen(
        uiState = uiState,
        onBackClick = onBackClick,
        onJourneyClick = viewModel::showNotReady,
        onNotificationsChange = { viewModel.showNotReady() },
        onContentTabSelected = viewModel::onContentTabSelected,
        onViewAllContentClick = viewModel::showNotReady,
        onReportClick = viewModel::showNotReady,
        onLeaveClick = viewModel::onLeaveClick,
        onLeaveDismiss = viewModel::onLeaveDismiss,
        onLeaveConfirm = viewModel::onLeaveConfirm
    )
}
