package com.gildongmu.dduru.presentation.feature.mypage.screen

import androidx.activity.compose.BackHandler
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.hilt.navigation.compose.hiltViewModel
import com.gildongmu.dduru.domain.repository.WithdrawOutcome
import com.gildongmu.dduru.presentation.component.DduruToastMessage
import com.gildongmu.dduru.presentation.component.LocalDduruErrorToast
import com.gildongmu.dduru.presentation.feature.mypage.viewmodel.AccountSettingsViewModel

@Composable
fun WithdrawRoute(
    onBackClick: () -> Unit,
    onWithdrawSuccess: () -> Unit,
    viewModel: AccountSettingsViewModel = hiltViewModel()
) {
    var isAgreed by rememberSaveable { mutableStateOf(false) }
    var showConfirm by rememberSaveable { mutableStateOf(false) }
    var isWithdrawing by rememberSaveable { mutableStateOf(false) }
    val snackbar = LocalDduruErrorToast.current

    BackHandler(isWithdrawing) { }

    WithdrawScreen(
        isAgreed = isAgreed,
        onAgreedChange = { isAgreed = it },
        onBackClick = { if (!isWithdrawing) onBackClick() },
        onWithdrawClick = { if (isAgreed && !isWithdrawing) showConfirm = true },
        showConfirmDialog = showConfirm,
        onConfirmDialogDismiss = { showConfirm = false },
        onWithdrawConfirm = {
            showConfirm = false
            isWithdrawing = true
            viewModel.withdraw { outcome ->
                isWithdrawing = false
                when (outcome) {
                    WithdrawOutcome.SUCCESS -> onWithdrawSuccess()
                    WithdrawOutcome.HOST_JOURNEY_EXISTS ->
                        snackbar.show(DduruToastMessage("회원탈퇴 불가", "호스트인 여정을 먼저 정리해 주세요"))
                    WithdrawOutcome.FAILURE ->
                        snackbar.show(DduruToastMessage("회원탈퇴 실패", "잠시 후 다시 시도해 주세요"))
                }
            }
        }
    )
}
