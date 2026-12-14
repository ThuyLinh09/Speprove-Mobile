package com.example.speprove.data.remote.dto.account

data class AccountResponse(
    val id: String,
    val username: String,
    val email: String,
    val fullName: String,
    val avatarUrl: String,
    val kind: Int,
    val status: Int,
    val createdAt: String,
    val selectedVoiceId: String?,
    val balance: Int,
    val hasPassword: Boolean,
)

data class AccountIdentityResponse(val id: String?)
