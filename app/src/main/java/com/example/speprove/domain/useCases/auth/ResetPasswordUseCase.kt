package com.example.speprove.domain.useCases.auth

import com.example.speprove.domain.api.auth.ResetPasswordRequest
import com.example.speprove.domain.repository.AuthRepository
import javax.inject.Inject

class ResetPasswordUseCase @Inject constructor(
    private val repository: AuthRepository
) {
    suspend operator fun invoke(
        request: ResetPasswordRequest
    ){
        return repository.resetPassword(request)
    }
}