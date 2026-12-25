package com.example.speprove.domain.params.account
import com.example.speprove.domain.models.account.ProfileDetails

data class UpdateProfileParams(
    val avatarId: String?,
    val fullName: String?,
    val removeAvatar: Boolean,
    val details: ProfileDetails? = null
)
