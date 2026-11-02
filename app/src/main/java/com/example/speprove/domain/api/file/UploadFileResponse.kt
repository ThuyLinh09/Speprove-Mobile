package com.example.speprove.domain.api.file

data class UploadFileResponse(
    val id: String,
    val url: String,
    val fileName: String,
    val fileSize: Long?,
    val mimeType: String,
    val kind: String,
    val createdAt: String
)