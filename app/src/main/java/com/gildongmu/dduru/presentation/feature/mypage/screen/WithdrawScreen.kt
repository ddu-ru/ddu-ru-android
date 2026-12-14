package com.gildongmu.dduru.presentation.feature.mypage.screen

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.gildongmu.dduru.core.designsystem.component.DduruButton
import com.gildongmu.dduru.core.designsystem.component.DduruButtonDisabledColors
import com.gildongmu.dduru.core.designsystem.component.DduruButtonEnabledColors
import com.gildongmu.dduru.core.designsystem.component.DduruConfirmDialog
import com.gildongmu.dduru.core.designsystem.theme.DduruTheme
import com.gildongmu.dduru.presentation.component.FloatingBackTopBar
import com.gildongmu.dduru.presentation.feature.mypage.component.AgreementCheckRow
import com.gildongmu.dduru.presentation.feature.mypage.component.WithdrawNoticeSection
import com.gildongmu.dduru.presentation.feature.mypage.component.WithdrawWarningBox

private val CautionItems = listOf(
    "진행 중이거나 예정된 여정의 호스트라면 먼저 여정을 정리해야 합니다.",
    "작성한 콘텐츠와 운영 이력은 '탈퇴한 사용자'로 남습니다.",
    "탈퇴 후에는 데이터 복구가 불가합니다."
)

private val DataDeletionItems = listOf(
    "개인정보와 인증·알림 데이터가 제거되고 계정이 익명화됩니다."
)

@Composable
fun WithdrawScreen(
    isAgreed: Boolean,
    onAgreedChange: (Boolean) -> Unit,
    onBackClick: () -> Unit,
    onWithdrawClick: () -> Unit,
    modifier: Modifier = Modifier,
    showConfirmDialog: Boolean = false,
    onConfirmDialogDismiss: () -> Unit = {},
    onWithdrawConfirm: () -> Unit = {}
) {
    Column(
        modifier = modifier
            .fillMaxSize()
            .background(DduruTheme.colors.gray50)
    ) {
        FloatingBackTopBar(
            title = "회원탈퇴",
            onBackClick = onBackClick
        )

        Column(
            modifier = Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp)
        ) {
            Spacer(modifier = Modifier.height(25.dp))

            Column(verticalArrangement = Arrangement.spacedBy(64.dp)) {
                WithdrawWarningBox(
                    title = "탈퇴 전 꼭 확인해주세요",
                    description = "탈퇴 시 계정이 익명화되고 개인정보가 제거됩니다.\n탈퇴 전 아래 내용을 꼭 확인해주세요."
                )

                WithdrawNoticeSection(
                    title = "탈퇴 시 주의사항",
                    items = CautionItems
                )

                WithdrawNoticeSection(
                    title = "데이터 삭제 안내",
                    items = DataDeletionItems
                )
            }

            Spacer(modifier = Modifier.height(64.dp))
        }

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(start = 16.dp, end = 16.dp, bottom = 25.dp)
        ) {
            AgreementCheckRow(
                checked = isAgreed,
                text = "위 내용을 모두 확인했으며, 회원탈퇴에 동의합니다.",
                onCheckedChange = onAgreedChange
            )

            Spacer(modifier = Modifier.height(40.dp))

            DduruButton(
                text = "회원 탈퇴하기",
                onClick = onWithdrawClick,
                enabled = isAgreed,
                enabledColors = DduruButtonEnabledColors(
                    backgroundColor = DduruTheme.colors.gray958,
                    textColor = DduruTheme.colors.gray0,
                    borderColor = DduruTheme.colors.gray0.copy(alpha = 0.1f)
                ),
                disabledColors = DduruButtonDisabledColors(
                    backgroundColor = DduruTheme.colors.gray200,
                    textColor = DduruTheme.colors.gray400,
                    borderColor = DduruTheme.colors.gray300
                ),
                textStyle = DduruTheme.typography.H1,
                shape = RoundedCornerShape(12.dp),
                contentPadding = PaddingValues(horizontal = 18.dp, vertical = 3.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
            )
        }
    }

    if (showConfirmDialog) {
        DduruConfirmDialog(
            title = "정말로 탈퇴하시겠어요?",
            description = "이 선택은 되돌릴 수 없습니다.\n신중하게 결정해 주세요",
            onDismiss = onConfirmDialogDismiss,
            onSecondButtonClick = onWithdrawConfirm,
            firstButtonText = "취소",
            secondButtonText = "탈퇴",
            secondButtonBackgroundColor = DduruTheme.colors.rejectConfirmBg,
            secondButtonTextColor = DduruTheme.colors.journeyKickText,
            secondButtonBorderColor = DduruTheme.colors.gray0.copy(alpha = 0.3f),
            dimAmount = 0.5f
        )
    }
}

@Composable
private fun WithdrawScreenPreviewHost(
    initialAgreed: Boolean,
    showConfirmDialog: Boolean = false
) {
    var isAgreed by remember { mutableStateOf(initialAgreed) }

    WithdrawScreen(
        isAgreed = isAgreed,
        onAgreedChange = { isAgreed = it },
        onBackClick = {},
        onWithdrawClick = {},
        showConfirmDialog = showConfirmDialog
    )
}

@Preview(showBackground = true, heightDp = 844, name = "동의 전")
@Composable
private fun WithdrawScreenPreview() {
    DduruTheme { WithdrawScreenPreviewHost(initialAgreed = false) }
}

@Preview(showBackground = true, heightDp = 844, name = "동의 후")
@Composable
private fun WithdrawScreenAgreedPreview() {
    DduruTheme { WithdrawScreenPreviewHost(initialAgreed = true) }
}

@Preview(showBackground = true, heightDp = 844, name = "탈퇴 확인 박스")
@Composable
private fun WithdrawScreenConfirmDialogPreview() {
    DduruTheme { WithdrawScreenPreviewHost(initialAgreed = true, showConfirmDialog = true) }
}
