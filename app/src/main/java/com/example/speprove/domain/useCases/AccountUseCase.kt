package com.example.speprove.domain.useCases

import com.example.speprove.domain.params.account.UpdateProfileParams
import com.example.speprove.domain.models.account.Account
import com.example.speprove.domain.models.account.ProfileDetails
import com.example.speprove.domain.models.file.FilePurpose
import com.example.speprove.domain.repository.AccountRepository
import com.example.speprove.domain.repository.FileRepository
import java.io.File
import javax.inject.Inject

class AccountUseCase @Inject constructor(
    private val accountRepository: AccountRepository,
    private val fileRepository: FileRepository
) {
    suspend fun uploadAvatar(avatar: File): String =
        fileRepository.uploadFile(avatar, FilePurpose.AVATAR)

    suspend fun updateProfile(
        fullName: String?,
        avatarId: String?,
        removeAvatar: Boolean,
        details: ProfileDetails? = null
    ): Account {
        require(!removeAvatar || avatarId == null)
        return accountRepository.updateProfile(
            UpdateProfileParams(
                fullName = fullName,
                avatarId = avatarId,
                removeAvatar = removeAvatar,
                details = details
            )
        )
    }

    suspend fun getProfile(): Account = accountRepository.getProfile()

    suspend fun getAccountId(): String = accountRepository.getAccountId()
}
