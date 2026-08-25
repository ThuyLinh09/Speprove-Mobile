package com.example.speprove.domain.useCases.auth

import com.example.speprove.domain.api.auth.LoginRequest
import com.example.speprove.domain.repository.AuthRepository
import javax.inject.Inject

class LoginUseCase @Inject constructor(
    private val repository: AuthRepository
) {

    suspend operator fun invoke(
        request: LoginRequest
    ){
        return repository.login(request)
    }

}