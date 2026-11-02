package com.example.speprove.domain.models.account

data class Account(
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
