package com.example.speprove.domain.api.file

data class UploadAudioResponse(
    val id: String,
    val url: String,
    val fileName: String,
    val fileSize: Long?,
    val mimeType: String,
    val kind: String,
    val createdAt: String,
    val duration: Double?,
    val transcript: String?
)