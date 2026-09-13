package com.example.speprove.data.repositoryImpl

import com.example.speprove.data.error.NetworkExceptionMapper
import com.example.speprove.data.remote.ApiInterface
import com.example.speprove.domain.api.ApiResponse
import com.example.speprove.domain.api.file.UploadAudioResponse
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
        purpose: AudioPurpose
    ): String {
        val audioRequestBody = audioFile.asRequestBody(
            "audio/mp4".toMediaType()
        )

        val audioPart = MultipartBody.Part.createFormData(
            name = "audio",
            filename = audioFile.name,
            body = audioRequestBody
        )

        val purposePart = purpose.value.toRequestBody(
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
}