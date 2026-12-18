package com.example.speprove.domain.repository

import com.example.speprove.domain.models.file.FilePurpose
import java.io.File

interface FileRepository {
    suspend fun uploadFile(file: File, purpose: FilePurpose): String
}
