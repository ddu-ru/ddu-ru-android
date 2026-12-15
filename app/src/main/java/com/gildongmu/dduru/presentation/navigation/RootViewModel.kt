package com.gildongmu.dduru.presentation.navigation

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.gildongmu.dduru.data.local.TokenLocalDataSource
import com.gildongmu.dduru.data.remote.interceptor.TokenAuthenticator
import com.gildongmu.dduru.domain.repository.ChatRoomRepository
import com.gildongmu.dduru.domain.repository.MyPageRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlin.coroutines.cancellation.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

@HiltViewModel
class RootViewModel @Inject constructor(
    private val tokenLocalDataSource: TokenLocalDataSource,
    private val tokenAuthenticator: TokenAuthenticator,
    private val chatRoomRepository: ChatRoomRepository,
    private val myPageRepository: MyPageRepository
) : ViewModel() {

    private val _startDestination = MutableStateFlow<RootNavRoute?>(null)
    val startDestination: StateFlow<RootNavRoute?> = _startDestination.asStateFlow()
    private val _isAuthenticated = MutableStateFlow<Boolean?>(null)
    val isAuthenticated: StateFlow<Boolean?> = _isAuthenticated.asStateFlow()

    fun onSessionStarted() { _isAuthenticated.value = true }

    fun onSessionEnded() { _isAuthenticated.value = false }
    init {
        checkLoginStatus()
    }

    private fun checkLoginStatus() {
        viewModelScope.launch {
            val destination = try {
                val accessToken = tokenLocalDataSource.accessToken.first()

                when {
                    accessToken.isNullOrBlank() -> RootNavRoute.Login
                    !tokenAuthenticator.shouldRefresh(accessToken) -> RootNavRoute.Main
                    else -> {
                        val refreshToken = tokenLocalDataSource.refreshToken.first()
                        val refreshedTokens = refreshToken
                            ?.takeIf { it.isNotBlank() }
                            ?.let {
                                tokenAuthenticator.refreshAndSaveTokens(
                                    refreshToken = it,
                                    staleAccessToken = accessToken
                                )
                            }

                        if (refreshedTokens == null) RootNavRoute.Login else RootNavRoute.Main
                    }
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e("RootViewModel", "Failed to resolve start destination", e)

                RootNavRoute.Login
            }
            _isAuthenticated.value = destination != RootNavRoute.Login
            _startDestination.value = destination
            if (destination == RootNavRoute.Login) {
                chatRoomRepository.clearChatRoomCache()
                myPageRepository.clearOverviewCache()
            }
        }
    }
}
