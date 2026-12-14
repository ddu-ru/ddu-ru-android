package com.gildongmu.dduru.presentation.feature.matching.createPost.uistate

import android.net.Uri
import com.gildongmu.dduru.R
import com.gildongmu.dduru.presentation.feature.matching.createPost.util.TagValidator

data class ThumbnailAndTagUiState(
    val regionName: String = "후쿠오카",
    val countryName: String = "일본",
    val imageResId: Int = R.drawable.fukuoka,
    val previewImageUrl: String? = null,
    val photoUrl: String? = null,
    val selectedImageUri: Uri? = null,
    val tagInput: String = "",
    val addedTags: List<String> = emptyList(),
    val popularTags: List<String> = emptyList(),
    val tagValidationMessage: String? = null
) {
    val isNextEnabled: Boolean
        get() = true

    val canAddTag: Boolean
        get() = tagInput.trim().isNotBlank() && tagValidationMessage == null && addedTags.size < MAX_TAG_COUNT

    val hasTagLimitError: Boolean
        get() = tagValidationMessage == TAG_LIMIT_ERROR_MESSAGE

    fun validateTagInput(input: String = tagInput): String? {
        val tag = input.trim()

        if (tag.isBlank()) return null
        if (addedTags.size >= MAX_TAG_COUNT) return TAG_LIMIT_ERROR_MESSAGE
        return TagValidator.validate(tag)
    }

    fun addTag(): ThumbnailAndTagUiState {
        val tag = tagInput.trim()
        val validationMessage = validateTagInput()

        if (tag.isBlank() || validationMessage != null) {
            return copy(tagValidationMessage = validationMessage)
        }

        return copy(
            tagInput = "",
            tagValidationMessage = null,
            addedTags = addedTags + tag
        )
    }

    fun removeTag(tag: String): ThumbnailAndTagUiState {
        val updatedTags = addedTags.filterNot { it == tag }
        val updatedState = copy(addedTags = updatedTags)

        return updatedState.copy(
            tagValidationMessage = updatedState.validateTagInput()
        )
    }

    private companion object {
        const val MAX_TAG_COUNT = 4
        const val TAG_LIMIT_ERROR_MESSAGE = "태그는 최대 4개까지 추가할 수 있어요."
    }
}
