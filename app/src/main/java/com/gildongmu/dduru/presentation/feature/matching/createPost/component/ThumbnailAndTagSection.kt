package com.gildongmu.dduru.presentation.feature.matching.createPost.component

import androidx.compose.foundation.clickable
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.gildongmu.dduru.R
import com.gildongmu.dduru.core.designsystem.theme.DduruTheme
import com.gildongmu.dduru.presentation.feature.home.component.HomeHashtag
import com.gildongmu.dduru.presentation.feature.matching.createPost.uistate.MatchingCreatePostStep
import com.gildongmu.dduru.presentation.feature.matching.createPost.uistate.ThumbnailAndTagUiState

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ThumbnailAndTagSection(
    uiState: ThumbnailAndTagUiState,
    onTagInputChange: (String) -> Unit,
    onThumbnailImageChange: () -> Unit,
    onAddTag: () -> Unit,
    onAddPopularTag: (String) -> Unit,
    onRemoveTag: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val focusManager = LocalFocusManager.current

    Column(
        modifier = modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
    ) {
        CreatePostStepHeader(
            uiModel = MatchingCreatePostStep.THUMBNAIL_AND_TAG.headerUiModel
        )

        Spacer(modifier = Modifier.height(24.dp))

        Text(
            text = "대표사진",
            style = DduruTheme.typography.Title2,
            color = DduruTheme.colors.gray868
        )

        Spacer(modifier = Modifier.height(24.dp))

        ThumbnailImageCard(
            regionName = uiState.regionName,
            countryName = uiState.countryName,
            imageUrl = uiState.previewImageUrl,
            imageResId = uiState.imageResId,
            onChangeClick = onThumbnailImageChange
        )

        Spacer(modifier = Modifier.height(24.dp))

        Text(
            text = "해시태그",
            style = DduruTheme.typography.Title2,
            color = DduruTheme.colors.gray868
        )

        Spacer(modifier = Modifier.height(24.dp))

        RoundedMatchingTextField(
            value = uiState.tagInput,
            onValueChange = onTagInputChange,
            singleLine = true,
            leadingIcon = {
                Icon(
                    painter = painterResource(id = R.drawable.ic_hashtag),
                    contentDescription = null,
                    tint = DduruTheme.colors.gray400
                )
            },
            placeholder = {
                Text(
                    text = "해시태그 입력...",
                    style = DduruTheme.typography.Body1,
                    color = DduruTheme.colors.gray500
                )
            },
            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
            keyboardActions = KeyboardActions(
                onDone = {
                    onAddTag()
                    if (uiState.canAddTag) {
                        focusManager.clearFocus()
                    }
                }
            )
        )

        Spacer(modifier = Modifier.height(24.dp))

        Text(
            text = if (uiState.hasTagLimitError) {
                "한글은 4자 이하, 영문/숫자는 7자 이하로 입력해 주세요."
            } else {
                uiState.tagValidationMessage
                    ?: "한글은 4자 이하, 영문/숫자는 7자 이하로 입력해 주세요."
            },
            style = DduruTheme.typography.Caption2,
            color = if (uiState.tagValidationMessage == null || uiState.hasTagLimitError) {
                DduruTheme.colors.gray400
            } else {
                DduruTheme.colors.validationRed
            }
        )

        Spacer(modifier = Modifier.height(24.dp))

        Text(
            text = "추가된 태그",
            style = DduruTheme.typography.Body2,
            color = DduruTheme.colors.gray800
        )

        Spacer(modifier = Modifier.height(24.dp))

        FlowRow(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            uiState.addedTags.forEach { addedTag ->
                HomeHashtag(
                    text = addedTag,
                    textColor = DduruTheme.colors.gray700,
                    textStyle = DduruTheme.typography.Caption1,
                    backgroundColor = DduruTheme.colors.gray200,
                    contentPadding = PaddingValues(12.dp),
                    trailingIcon = {
                        Box(
                            modifier = Modifier
                                .size(5.dp)
                                .clickable {
                                    onRemoveTag(addedTag)
                                },
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                modifier = Modifier.fillMaxWidth(),
                                painter = painterResource(id = R.drawable.ic_close),
                                contentDescription = null,
                                tint = DduruTheme.colors.gray700
                            )
                        }
                    }
                )
            }
        }

        if (uiState.hasTagLimitError) {
            Spacer(modifier = Modifier.height(8.dp))

            Text(
                text = uiState.tagValidationMessage.orEmpty(),
                style = DduruTheme.typography.Caption2,
                color = DduruTheme.colors.validationRed
            )
        }

        Spacer(modifier = Modifier.height(24.dp))

        Text(
            text = "인기 태그",
            style = DduruTheme.typography.Body2,
            color = DduruTheme.colors.gray800
        )

        Spacer(modifier = Modifier.height(24.dp))

        FlowRow(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            uiState.popularTags.forEach { popularTag ->
                HomeHashtag(
                    text = popularTag,
                    textColor = DduruTheme.colors.gray700,
                    textStyle = DduruTheme.typography.Caption1,
                    backgroundColor = DduruTheme.colors.gray200,
                    contentPadding = PaddingValues(12.dp),
                    modifier = Modifier.clickable {
                        onAddPopularTag(popularTag)
                    }
                )
            }
        }

        Spacer(modifier = Modifier.height(24.dp))
    }
}

@Preview(showBackground = true)
@Composable
private fun ThumbnailAndTagSectionPreview() {
    DduruTheme {
        var uiState by remember {
            mutableStateOf(
                ThumbnailAndTagUiState(
                    addedTags = emptyList(),
                    popularTags = listOf("맛집", "힐링", "드라이브")
                )
            )
        }

        Surface(
            color = DduruTheme.colors.gray0,
            modifier = Modifier.fillMaxWidth()
        ) {
            ThumbnailAndTagSection(
                uiState = uiState,
                onTagInputChange = {
                    uiState = uiState.copy(
                        tagInput = it,
                        tagValidationMessage = null
                    )
                },
                onThumbnailImageChange = {},
                onAddTag = {},
                onAddPopularTag = {},
                onRemoveTag = {},
                modifier = Modifier.padding(24.dp)
            )
        }
    }
}
