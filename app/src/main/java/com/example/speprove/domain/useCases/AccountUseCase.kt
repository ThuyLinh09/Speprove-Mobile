package com.example.speprove.domain.useCases

import com.example.speprove.domain.params.account.UpdateProfileParams
import com.example.speprove.domain.models.account.Account
import com.example.speprove.domain.repository.AccountRepository
import com.example.speprove.domain.repository.FileRepository
import java.io.File
import javax.inject.Inject

class AccountUseCase @Inject constructor(
    private val accountRepository: AccountRepository,
    private val fileRepository: FileRepository
) {
    suspend fun updateProfile(fullName: String, avatar: File?): Account {
        val avatarId = avatar?.let { fileRepository.uploadFile(it, purpose = "user/avatar") }
        return accountRepository.updateProfile(UpdateProfileParams(fullName = fullName, avatarId = avatarId))
    }

    suspend fun getProfile(): Account {
        return accountRepository.getProfile()
    }

    suspend fun getAccountId(): String = accountRepository.getAccountId()
}
