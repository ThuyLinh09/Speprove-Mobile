package com.example.speprove.data.repositoryImpl

import com.example.speprove.data.error.ApiRequest
import com.example.speprove.data.remote.ApiInterface
import com.example.speprove.data.remote.StorageUploadApi
import com.example.speprove.data.remote.dto.file.InitUploadRequest
import com.example.speprove.domain.exception.AppException
import com.example.speprove.domain.repository.FileRepository
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import okhttp3.HttpUrl.Companion.toHttpUrlOrNull
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.MultipartBody
import okhttp3.RequestBody.Companion.asRequestBody
import okhttp3.RequestBody.Companion.toRequestBody
import java.io.File
import java.io.IOException
import java.net.SocketTimeoutException
import javax.inject.Inject

class FileRepositoryImpl @Inject constructor(
    private val apiInterface: ApiInterface,
    private val storage: StorageUploadApi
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
        val upload = ApiRequest.requireData {
            apiInterface.initUpload(InitUploadRequest(file.name, mimeType, file.length(), purpose))
        }
        val target = upload.upload
        if (upload.fileId.isNullOrBlank() || target.method != "PUT" || target.url.toHttpUrlOrNull() == null) {
            throw AppException.InvalidServerResponse
        }
        val result = try {
            storage.upload(target.url, target.headers, file.asRequestBody(mimeType.toMediaType()))
        } catch (e: SocketTimeoutException) {
            currentCoroutineContext().ensureActive()
            throw AppException.ServiceTimeout
        } catch (e: IOException) {
            currentCoroutineContext().ensureActive()
            throw AppException.NetworkUnavailable
        }
        if (!result.isSuccessful) {
            result.errorBody()?.close()
            throw AppException.UploadFailed
        }
        val completed = ApiRequest.requireData { apiInterface.completeUpload(upload.fileId) }
        if (completed.fileId != upload.fileId || completed.purpose != purpose) {
            throw AppException.UploadFailed
        }
        return when (completed.status) {
            "READY" -> completed.fileId
            "REJECTED" -> throw AppException.UploadRejected
            else -> throw AppException.UploadFailed
        }
    }
}
