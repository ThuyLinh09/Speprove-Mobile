package com.example.speprove.data.repositoryImpl

import com.example.speprove.data.error.ApiRequest
import com.example.speprove.data.remote.ApiInterface
import com.example.speprove.data.remote.StorageUploadApi
import com.example.speprove.data.remote.dto.file.InitUploadRequest
import com.example.speprove.domain.exception.AppException
import com.example.speprove.domain.models.file.FilePurpose
import com.example.speprove.domain.repository.FileRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withContext
import okhttp3.HttpUrl.Companion.toHttpUrlOrNull
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.RequestBody.Companion.asRequestBody
import java.io.File
import java.io.IOException
import java.net.SocketTimeoutException
import javax.inject.Inject

class FileRepositoryImpl @Inject constructor(
    private val apiInterface: ApiInterface,
    private val storage: StorageUploadApi
) : FileRepository {
    override suspend fun uploadFile(file: File, purpose: FilePurpose): String {
        val mimeType = purpose.mimeTypeFor(file.extension) ?: throw AppException.UnsupportedMediaType
        val isAudio = purpose == FilePurpose.SPEAKING_AUDIO
        val failed = if (isAudio) AppException.AudioUploadFailed else AppException.UploadFailed
        val size = withContext(Dispatchers.IO) {
            if (!file.isFile || !file.canRead()) throw failed
            file.length()
        }
        if (size <= 0) throw failed
        if (size > purpose.maxSizeBytes) throw AppException.PayloadTooLarge
        val upload = ApiRequest.requireData {
            apiInterface.initUpload(InitUploadRequest(file.name, mimeType, size, purpose))
        }
        val target = upload.upload ?: throw AppException.InvalidServerResponse
        if (upload.fileId.isNullOrBlank() || target.method != "PUT" ||
            target.url?.toHttpUrlOrNull() == null || target.headers == null
        ) throw AppException.InvalidServerResponse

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
            throw failed
        }
        val completed = ApiRequest.requireData { apiInterface.completeUpload(upload.fileId) }
        if (completed.fileId != upload.fileId || completed.purpose != purpose) {
            throw failed
        }
        return when (completed.status) {
            "READY" -> completed.fileId
            "REJECTED" -> throw if (isAudio) AppException.AudioUploadRejected else AppException.UploadRejected
            else -> throw failed
        }
    }
}
