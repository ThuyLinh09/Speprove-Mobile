package com.example.speprove.data.repositoryImpl

import com.example.speprove.data.error.ApiRequest
import com.example.speprove.data.remote.ApiInterface
import com.example.speprove.domain.exception.AppException
import com.example.speprove.domain.repository.FileRepository
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.MultipartBody
import okhttp3.RequestBody.Companion.asRequestBody
import okhttp3.RequestBody.Companion.toRequestBody
import java.io.File
import javax.inject.Inject

class FileRepositoryImpl @Inject constructor(
    private val apiInterface: ApiInterface
) : FileRepository {
    override suspend fun uploadAudio(
        audioFile: File,
        purpose: String
    ): String {
        val audioRequestBody = audioFile.asRequestBody(
            "audio/mp4".toMediaType()
        )

        val audioPart = MultipartBody.Part.createFormData(
            name = "audio",
            filename = audioFile.name,
            body = audioRequestBody
        )

        val purposePart = purpose.toRequestBody(
            "text/plain".toMediaType()
        )

        val data = ApiRequest.requireData {
            apiInterface.uploadAudio(
                audio = audioPart,
                purpose = purposePart
            )
        }
        if (data.id.isNullOrBlank()) throw AppException.InvalidServerResponse
        return data.id
    }

    override suspend fun uploadFile(
        file: File,
        purpose: String
    ): String {
        val mimeType = android.webkit.MimeTypeMap.getSingleton().getMimeTypeFromExtension(file.extension.lowercase())
            ?: "application/octet-stream"
        val imagePart = MultipartBody.Part.createFormData(
            name = "image",
            filename = file.name,
            body = file.asRequestBody(mimeType.toMediaType())
        )
        val data = ApiRequest.requireData {
            apiInterface.uploadImage(
                image = imagePart,
                purpose = purpose.toRequestBody("text/plain".toMediaType())
            )
        }
        if (data.id.isNullOrBlank()) throw AppException.InvalidServerResponse
        return data.id
    }
}
