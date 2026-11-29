package com.example.speprove.data.error

import com.example.speprove.data.remote.dto.ApiResponse
import com.example.speprove.domain.exception.AppException
import com.google.gson.Gson
import com.google.gson.JsonParseException
import com.google.gson.stream.MalformedJsonException
import java.io.EOFException
import java.io.IOException
import java.net.SocketTimeoutException
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import retrofit2.Response

internal object ApiRequest {
    private val gson = Gson()

    suspend fun <T : Any> requireBody(
        request: suspend () -> Response<ApiResponse<T>>
    ): ApiResponse<T> {
        return execute(request) ?: throw AppException.InvalidServerResponse
    }

    suspend fun <T : Any> requireData(
        request: suspend () -> Response<ApiResponse<T>>
    ): T {
        return requireBody(request).data ?: throw AppException.InvalidServerResponse
    }

    suspend fun requireSuccess(request: suspend () -> Response<ApiResponse<Unit>>) {
        execute(request, allowNoContent = true)
    }

    private suspend fun <T> execute(
        request: suspend () -> Response<ApiResponse<T>>,
        allowNoContent: Boolean = false
    ): ApiResponse<T>? {
        val response = try {
            request()
        } catch (e: SocketTimeoutException) {
            currentCoroutineContext().ensureActive()
            throw AppException.ServiceTimeout
        } catch (e: MalformedJsonException) {
            throw AppException.InvalidServerResponse
        } catch (e: EOFException) {
            currentCoroutineContext().ensureActive()
            throw AppException.InvalidServerResponse
        } catch (e: JsonParseException) {
            throw AppException.InvalidServerResponse
        } catch (e: IOException) {
            currentCoroutineContext().ensureActive()
            throw AppException.NetworkUnavailable
        }

        if (!response.isSuccessful) throw httpError(response)
        if (allowNoContent && response.code() == 204) return null

        val body = response.body() ?: throw AppException.InvalidServerResponse
        if (!body.success) throw NetworkExceptionMapper.map(body.errorCode)
        return body
    }

    private fun httpError(response: Response<*>): AppException {
        val errorCode = try {
            response.errorBody()?.use { body ->
                gson.fromJson(body.charStream(), ApiError::class.java)?.errorCode
            }
        } catch (e: JsonParseException) {
            null
        } catch (e: IOException) {
            null
        }

        val mapped = NetworkExceptionMapper.map(errorCode)
        if (mapped != AppException.Unknow) return mapped

        return when (response.code()) {
            400 -> AppException.BadRequest
            401 -> AppException.Unauthorized
            403 -> AppException.Forbidden
            404 -> AppException.NotFound
            408, 504 -> AppException.ServiceTimeout
            409 -> AppException.Conflict
            410 -> AppException.ResourceGone
            413 -> AppException.PayloadTooLarge
            415 -> AppException.UnsupportedMediaType
            429 -> AppException.TooManyRequests
            in 500..599 -> AppException.InternalServer
            else -> AppException.Unknow
        }
    }

    private data class ApiError(val errorCode: String?)
}
