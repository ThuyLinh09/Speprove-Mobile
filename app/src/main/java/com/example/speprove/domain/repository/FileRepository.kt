package com.example.speprove.domain.repository

import com.example.speprove.data.remote.dto.file.UploadAudioResponse
import com.example.speprove.domain.models.file.AudioPurpose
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