package com.example.speprove.domain.models.account

data class Account(
    val id: String,
    val email: String,
    val fullName: String,
    val avatarUrl: String,
    val status: String,
    val createdAt: String,
    val selectedVoiceId: String?,
    val balance: Int,
    val hasPassword: Boolean,
    val details: ProfileDetails = ProfileDetails(),
)
