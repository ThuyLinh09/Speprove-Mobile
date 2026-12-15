package com.example.speprove.domain.params.account

data class UpdateProfileParams(
    val avatarId: String?,
    val fullName: String?,
    val removeAvatar: Boolean
)
