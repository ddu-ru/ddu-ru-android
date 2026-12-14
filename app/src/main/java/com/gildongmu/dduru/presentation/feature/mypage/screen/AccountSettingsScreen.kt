package com.gildongmu.dduru.presentation.feature.mypage.screen

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.gildongmu.dduru.core.designsystem.component.DduruConfirmDialog
import com.gildongmu.dduru.core.designsystem.theme.DduruTheme
import com.gildongmu.dduru.presentation.component.FloatingBackTopBar
import com.gildongmu.dduru.presentation.component.DduruToastMessage
import com.gildongmu.dduru.presentation.component.LocalDduruErrorToast
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.gildongmu.dduru.data.auth.TokenManager
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.launch
import com.gildongmu.dduru.presentation.feature.mypage.component.SettingsMenuItem
import com.gildongmu.dduru.presentation.feature.mypage.component.SettingsMenuSection

@HiltViewModel
class AccountSettingsViewModel @Inject constructor(
    private val tokenManager: TokenManager
) : ViewModel() {
    fun logout(onSuccess: () -> Unit, onFailure: () -> Unit) {
        viewModelScope.launch {
            if (tokenManager.logout()) onSuccess() else onFailure()
        }
    }

    fun withdraw(onResult: (Int) -> Unit) {
        viewModelScope.launch { onResult(tokenManager.withdraw()) }
    }
}

@Composable
fun AccountSettingsRoute(
    onBackClick: () -> Unit,
    onWithdrawClick: () -> Unit,
    onLogoutSuccess: () -> Unit,
    viewModel: AccountSettingsViewModel = hiltViewModel()
) {
    var showLogoutDialog by remember { mutableStateOf(false) }
    val snackbar = LocalDduruErrorToast.current
    AccountSettingsScreen(
        onBackClick = onBackClick,
        onLogoutClick = { showLogoutDialog = true },
        onWithdrawClick = onWithdrawClick,
        showLogoutDialog = showLogoutDialog,
        onLogoutDialogDismiss = { showLogoutDialog = false },
        onLogoutConfirm = {
            showLogoutDialog = false
            viewModel.logout(
                onSuccess = onLogoutSuccess,
                onFailure = { snackbar.show(DduruToastMessage("로그아웃 실패", "잠시 후 다시 시도해 주세요")) }
            )
        }
    )
}

@Composable
fun AccountSettingsScreen(
    onBackClick: () -> Unit,
    onLogoutClick: () -> Unit,
    onWithdrawClick: () -> Unit,
    modifier: Modifier = Modifier,
    showLogoutDialog: Boolean = false,
    onLogoutDialogDismiss: () -> Unit = {},
    onLogoutConfirm: () -> Unit = {}
) {
    Column(
        modifier = modifier
            .fillMaxSize()
            .background(DduruTheme.colors.gray50)
    ) {
        FloatingBackTopBar(
            title = "계정관리",
            onBackClick = onBackClick
        )

        Spacer(modifier = Modifier.height(24.dp))

        SettingsMenuSection(
            items = listOf(
                SettingsMenuItem(title = "로그아웃", onClick = onLogoutClick),
                SettingsMenuItem(title = "회원탈퇴", onClick = onWithdrawClick)
            ),
            modifier = Modifier.padding(horizontal = 16.dp)
        )
    }

    if (showLogoutDialog) {
        DduruConfirmDialog(
            title = "로그아웃 하시겠습니까?",
            description = "나중에 다시 돌아올 수 있어요.\n정말로 로그아웃 하시겠습니까?",
            onDismiss = onLogoutDialogDismiss,
            onSecondButtonClick = onLogoutConfirm,
            firstButtonText = "취소",
            secondButtonText = "로그아웃",
            secondButtonBackgroundColor = DduruTheme.colors.gray900,
            secondButtonTextColor = DduruTheme.colors.gray0
        )
    }
}

@Preview(showBackground = true, heightDp = 844, name = "계정관리")
@Composable
private fun AccountSettingsScreenPreview() {
    DduruTheme {
        AccountSettingsScreen(
            onBackClick = {},
            onLogoutClick = {},
            onWithdrawClick = {}
        )
    }
}

@Preview(showBackground = true, heightDp = 844, name = "로그아웃 확인")
@Composable
private fun AccountSettingsScreenLogoutDialogPreview() {
    DduruTheme {
        AccountSettingsScreen(
            onBackClick = {},
            onLogoutClick = {},
            onWithdrawClick = {},
            showLogoutDialog = true
        )
    }
}
