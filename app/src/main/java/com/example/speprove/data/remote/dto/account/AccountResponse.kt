package com.example.speprove.data.remote.dto.account

data class AccountResponse(
    val id: String,
    val email: String,
    val fullName: String,
    val avatarUrl: String,
    val status: String,
    val createdAt: String,
    val selectedVoiceId: String?,
    val balance: Int,
    val hasPassword: Boolean,
    val phone: String? = null,
    val bio: String? = null,
    val occupation: String? = null,
    val interests: List<String>? = null,
)

data class AccountIdentityResponse(val id: String?)
