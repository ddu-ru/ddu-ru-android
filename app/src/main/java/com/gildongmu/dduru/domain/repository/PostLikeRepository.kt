package com.gildongmu.dduru.domain.repository

import com.gildongmu.dduru.domain.entity.post.PostLikeState
import kotlinx.coroutines.flow.StateFlow

interface PostLikeRepository {
    val likeStates: StateFlow<Map<Long, PostLikeState>>
    val currentVersion: Long
    fun toggleLike(postId: Long, isLiked: Boolean)
}
