package com.gildongmu.dduru.data.auth

import android.util.Log
import com.gildongmu.dduru.data.local.TokenLocalDataSource
import com.gildongmu.dduru.data.remote.dto.request.RefreshTokenRequest
import com.gildongmu.dduru.data.remote.service.AuthService
import com.gildongmu.dduru.domain.repository.ChatRoomRepository
import com.gildongmu.dduru.domain.repository.FcmTokenRepository
import com.gildongmu.dduru.domain.repository.MyPageRepository
import javax.inject.Inject
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withContext
import timber.log.Timber

class TokenManager @Inject constructor(
    private val authService: AuthService,
    private val tokenLocalDataSource: TokenLocalDataSource,
    private val fcmTokenRepository: FcmTokenRepository,
    private val myPageRepository: MyPageRepository,
    private val chatRoomRepository: ChatRoomRepository
) {

    suspend fun refreshToken(): Boolean {
        return try {
            val refreshToken = tokenLocalDataSource.refreshToken.first() ?: return false
            val request = RefreshTokenRequest(refreshToken)

            val apiResponse = authService.refreshAccessToken(request)

            val responseData = apiResponse.data
                ?.takeIf {
                    apiResponse.status in HTTP_SUCCESS_STATUS_RANGE &&
                        it.accessToken.isNotBlank() &&
                        it.refreshToken.isNotBlank()
                }
                ?: run {
                    Log.e("TokenManager", "토큰 갱신 실패: 데이터 필드가 null입니다.")
                    return false
                }

            tokenLocalDataSource.saveTokens(responseData.accessToken, responseData.refreshToken)
            true
        } catch (e: Exception) {
            Log.e("TokenManager", "토큰 갱신 실패", e)
            false
        }
    }

    suspend fun logout(): Boolean {
        return try {
            fcmTokenRepository.deleteCurrentToken()
                .onFailure { throwable ->
                    Timber.e(throwable, "FCM 토큰 삭제 실패")
                }

            val response = authService.logout()
            if (response.isSuccessful) {
                tokenLocalDataSource.clearTokens()
                myPageRepository.clearOverviewCache()
                chatRoomRepository.clearChatRoomCache()
                true
            } else {
                Log.e("TokenManager", "로그아웃 실패 ${response.code()}")
                false
            }
        } catch (e: Exception) {
            Log.e("TokenManager", "로그아웃 실패 ${e.message}")
            false
        }
    }

    suspend fun withdraw(): Int = withContext(NonCancellable) {
        try {
            fcmTokenRepository.deleteCurrentToken()
                .onFailure { throwable -> Timber.e(throwable, "FCM 토큰 삭제 실패") }
            val response = authService.withdraw()
            if (response.code() == 204) {
                tokenLocalDataSource.clearTokens()
                myPageRepository.clearOverviewCache()
                chatRoomRepository.clearChatRoomCache()
            } else {
                fcmTokenRepository.registerCurrentToken()
                    .onFailure { throwable -> Timber.e(throwable, "FCM 토큰 재등록 실패") }
            }
            response.code()
        } catch (e: Exception) {
            Log.e("TokenManager", "회원탈퇴 실패", e)
            fcmTokenRepository.registerCurrentToken()
                .onFailure { throwable -> Timber.e(throwable, "FCM 토큰 재등록 실패") }
            -1
        }
    }

    private companion object {
        val HTTP_SUCCESS_STATUS_RANGE = 200..299
    }
}
