package com.gildongmu.dduru.presentation.feature.mypage.component

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.gildongmu.dduru.core.designsystem.component.DduruButton
import com.gildongmu.dduru.core.designsystem.component.DduruButtonEnabledColors
import com.gildongmu.dduru.core.designsystem.theme.DduruTheme

@Composable
fun LoadMoreRetryButton(
    onRetryClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    DduruButton(
        text = "다시 불러오기",
        onClick = onRetryClick,
        enabledColors = DduruButtonEnabledColors(
            backgroundColor = DduruTheme.colors.gray0,
            textColor = DduruTheme.colors.gray500,
            borderColor = DduruTheme.colors.gray200
        ),
        textStyle = DduruTheme.typography.Title2,
        modifier = modifier
            .fillMaxWidth()
            .padding(top = 16.dp)
            .height(48.dp)
    )
}

@Preview(showBackground = true)
@Composable
private fun LoadMoreRetryButtonPreview() {
    DduruTheme {
        LoadMoreRetryButton(onRetryClick = {})
    }
}
