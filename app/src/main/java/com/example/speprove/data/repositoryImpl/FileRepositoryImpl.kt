package com.example.speprove.data.repositoryImpl

import com.example.speprove.data.error.NetworkExceptionMapper
import com.example.speprove.data.remote.ApiInterface
import com.example.speprove.data.remote.dto.ApiResponse
import com.example.speprove.data.remote.dto.file.UploadAudioResponse
import com.example.speprove.domain.models.file.AudioPurpose
import com.example.speprove.domain.repository.FileRepository
import com.google.gson.Gson
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.MultipartBody
import okhttp3.RequestBody.Companion.asRequestBody
import okhttp3.RequestBody.Companion.toRequestBody
import retrofit2.Response
import java.io.File
import javax.inject.Inject

class FileRepositoryImpl @Inject constructor(
    private val apiInterface: ApiInterface
): FileRepository {
    private fun handleError(response: Response<*>): Nothing {
        val errorBody = response.errorBody()?.string()

        if (errorBody.isNullOrBlank()) {
            throw Exception("Unknown error")
        }

        val apiError = try {
            Gson().fromJson(
                errorBody,
                ApiResponse::class.java
            )
        } catch (e: Exception) {
            throw Exception("Server error")
        }

        throw NetworkExceptionMapper.map(apiError.errorCode)
    }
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

        val response = apiInterface.uploadAudio(
            audio = audioPart,
            purpose = purposePart
        )

        if(response.isSuccessful){

            val body = response.body()
                ?: throw Exception("Empty response")
            val uploadAudioData = body.data
                ?: throw Exception("Empty file data")
            return uploadAudioData.id
        }
        handleError(response)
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
        val response = apiInterface.uploadImage(
            image = imagePart,
            purpose = purpose.toRequestBody("text/plain".toMediaType())
        )
        if (response.isSuccessful) {
            val data = response.body()?.data ?: throw Exception("Empty file data")
            return data.id
        }
        handleError(response)
    }
}
