package com.example.speprove.domain.useCases.auth

import com.example.speprove.domain.api.auth.RegisterRequest
import com.example.speprove.domain.repository.AuthRepository
import javax.inject.Inject

class RegisterUseCase @Inject constructor(
    private val repository: AuthRepository
) {
    suspend operator fun invoke(
        request: RegisterRequest
    ) {
        return repository.register(request)
    }
}