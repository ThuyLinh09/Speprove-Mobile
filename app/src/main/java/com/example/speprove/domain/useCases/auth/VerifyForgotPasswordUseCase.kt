package com.example.speprove.domain.useCases.auth

import com.example.speprove.domain.api.auth.VerifyForgotPasswordResponse
import com.example.speprove.domain.api.auth.VerifyRequest
import com.example.speprove.domain.repository.AuthRepository
import javax.inject.Inject

class VerifyForgotPasswordUseCase @Inject constructor(
    private val repository: AuthRepository
) {
    suspend operator fun invoke(
        request: VerifyRequest
    ): VerifyForgotPasswordResponse {
        return repository.verifyForgotPassword(request)
    }
}