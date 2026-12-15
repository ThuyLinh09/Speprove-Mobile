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
    suspend fun uploadAvatar(avatar: File): String =
        fileRepository.uploadFile(avatar, purpose = "AVATAR")

    suspend fun updateProfile(fullName: String?, avatarId: String?, removeAvatar: Boolean): Account {
        require(!removeAvatar || avatarId == null)
        return accountRepository.updateProfile(
            UpdateProfileParams(fullName = fullName, avatarId = avatarId, removeAvatar = removeAvatar)
        )
    }

    suspend fun getProfile(): Account {
        return accountRepository.getProfile()
    }

    suspend fun getAccountId(): String = accountRepository.getAccountId()
}
