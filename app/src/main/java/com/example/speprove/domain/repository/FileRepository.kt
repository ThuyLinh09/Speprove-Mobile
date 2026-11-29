package com.example.speprove.domain.repository

import java.io.File

interface FileRepository {
    suspend fun uploadAudio(
        audioFile: File,
        purpose: String
    ): String

    suspend fun uploadFile(
        file: File,
        purpose: String
    ): String
}
