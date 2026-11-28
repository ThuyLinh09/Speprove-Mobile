package com.example.speprove.data.remote.dto

data class ApiResponse<T>(
    val success: Boolean,
    val message: String,
    val data: T?,
    val meta: PaginationMeta?,
    val errorCode: String?,
    val errors: Map<String, String>?
)