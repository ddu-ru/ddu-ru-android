package com.gildongmu.dduru.domain.repository

import android.content.Context

interface AuthRepository {
    suspend fun loginWithKakao(idToken: String): Result<Boolean>
    suspend fun loginWithGoogle(context: Context): Result<Boolean>
    suspend fun logout(): Boolean
    suspend fun withdraw(): WithdrawOutcome
}

enum class WithdrawOutcome { SUCCESS, HOST_JOURNEY_EXISTS, FAILURE }
