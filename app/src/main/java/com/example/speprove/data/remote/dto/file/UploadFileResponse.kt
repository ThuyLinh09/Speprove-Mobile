package com.example.speprove.data.remote.dto.file

data class InitUploadRequest(
    val fileName: String,
    val contentType: String,
    val sizeBytes: Long,
    val purpose: String
)

data class InitUploadResponse(val fileId: String, val upload: UploadTarget)

data class UploadTarget(val method: String, val url: String, val headers: Map<String, String>)

data class UploadFileResponse(val fileId: String, val status: String, val purpose: String)
