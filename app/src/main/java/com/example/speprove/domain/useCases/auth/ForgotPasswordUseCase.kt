package com.example.speprove.domain.useCases.auth

import com.example.speprove.domain.api.auth.ForgotPasswordRequest
import com.example.speprove.domain.repository.AuthRepository
import javax.inject.Inject

class ForgotPasswordUseCase @Inject constructor(
    private val repository: AuthRepository
) {
    suspend operator fun invoke(
        request: ForgotPasswordRequest
    ){
        return repository.forgotPassword(request)
    }
}