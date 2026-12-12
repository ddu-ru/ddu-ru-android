package com.gildongmu.dduru.presentation.feature.chat.component

import androidx.compose.foundation.Image
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.gildongmu.dduru.R
import com.gildongmu.dduru.core.designsystem.theme.DduruTheme

@Composable
fun ChatEmptyState(
    message: String,
    modifier: Modifier = Modifier,
    actionText: String? = null,
    onActionClick: () -> Unit = {}
) {
    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState()),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Image(
            painter = painterResource(id = R.drawable.img_home_empty_penguin),
            contentDescription = null,
            modifier = Modifier
                .width(55.dp)
                .height(58.dp)
        )

        Spacer(modifier = Modifier.height(16.dp))

        Text(
            text = message,
            style = DduruTheme.typography.Body1,
            color = DduruTheme.colors.gray600,
            textAlign = TextAlign.Center
        )

        if (actionText != null) {
            Spacer(modifier = Modifier.height(24.dp))

            Row(
                modifier = Modifier.clickable(onClick = onActionClick),
                horizontalArrangement = Arrangement.spacedBy(4.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = actionText,
                    style = DduruTheme.typography.Body1,
                    color = DduruTheme.colors.primary
                )
                Icon(
                    painter = painterResource(id = R.drawable.ic_chevron_right),
                    contentDescription = null,
                    tint = DduruTheme.colors.primary,
                    modifier = Modifier.size(16.dp)
                )
            }
        }
    }
}

@Preview(showBackground = true, backgroundColor = 0xFFF8F9FA)
@Composable
private fun ChatEmptyStatePreview() {
    DduruTheme {
        ChatEmptyState(
            message = "아직 시작한 대화가 없어요\n새로운 여행 동행을 만나보세요!",
            actionText = "여행 둘러보기"
        )
    }
}

@Preview(showBackground = true, backgroundColor = 0xFFF8F9FA)
@Composable
private fun ChatEmptyStateNoActionPreview() {
    DduruTheme {
        ChatEmptyState(
            message = "받은 동행 요청이 없어요.\n새로운 요청은 이곳에서 확인할 수 있어요."
        )
    }
}
