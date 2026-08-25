package com.example.speprove.domain.useCases.auth

import com.example.speprove.domain.api.auth.VerifyRequest
import com.example.speprove.domain.repository.AuthRepository
import javax.inject.Inject

class VerifyRegisterUseCase @Inject constructor(
    private val repository: AuthRepository
) {
    suspend operator fun invoke(
        request: VerifyRequest
    ){
        return repository.verifyRegister(request)
    }
}