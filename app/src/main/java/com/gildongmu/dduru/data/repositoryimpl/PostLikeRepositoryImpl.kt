package com.gildongmu.dduru.data.repositoryimpl

import com.gildongmu.dduru.data.remote.service.PostService
import com.gildongmu.dduru.domain.entity.post.PostLikeState
import com.gildongmu.dduru.domain.repository.PostLikeRepository
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.atomic.AtomicLong
import javax.inject.Inject
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

class PostLikeRepositoryImpl @Inject constructor(
    private val postService: PostService
) : PostLikeRepository {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val version = AtomicLong(0L)
    private val requestsInFlight = ConcurrentHashMap.newKeySet<Long>()
    private val _likeStates = MutableStateFlow<Map<Long, PostLikeState>>(emptyMap())
    override val likeStates: StateFlow<Map<Long, PostLikeState>> = _likeStates.asStateFlow()

    override val currentVersion: Long
        get() = version.get()

    override fun toggleLike(postId: Long, isLiked: Boolean) {
        if (!requestsInFlight.add(postId)) return
        val previous = _likeStates.value[postId]
        _likeStates.update { it + (postId to PostLikeState(isLiked, version.incrementAndGet())) }
        scope.launch {
            try {
                val succeeded = try {
                    postService.toggleLike(postId).isSuccessful
                } catch (exception: CancellationException) {
                    throw exception
                } catch (exception: Exception) {
                    false
                }
                if (!succeeded) {
                    _likeStates.update { states ->
                        states + (postId to PostLikeState(previous?.isLiked ?: !isLiked, version.incrementAndGet()))
                    }
                }
            } finally {
                requestsInFlight.remove(postId)
            }
        }
    }
}
