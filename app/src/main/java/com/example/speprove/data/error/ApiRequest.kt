package com.example.speprove.data.error

import com.example.speprove.data.mapper.BaseMapper
import com.example.speprove.data.mapper.pagination.PaginationMapper
import com.example.speprove.data.remote.dto.ApiResponse
import com.example.speprove.data.remote.dto.auth.TokenResponse
import com.example.speprove.data.remote.dto.question.AudioUrlResponse
import com.example.speprove.domain.exception.AppException
import com.example.speprove.domain.models.pagination.Page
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
    private val otpCooldownMessage = Regex("""Please wait (\d+)s before requesting another OTP""")
    private val loginCooldownMessage = Regex("""Too many failed login attempts\. Please try again in (\d+)s""")

    suspend fun <T : Any> requireBody(
        request: suspend () -> Response<ApiResponse<T>>
    ): ApiResponse<T> {
        return execute(request) ?: throw AppException.InvalidServerResponse
    }

    suspend fun <T : Any> requireData(
        mapHttpError: ((statusCode: Int, message: String?) -> AppException?)? = null,
        request: suspend () -> Response<ApiResponse<T>>
    ): T {
        return execute(request, mapHttpError = mapHttpError)?.data ?: throw AppException.InvalidServerResponse
    }

    suspend fun requireTokens(
        mapHttpError: ((statusCode: Int, message: String?) -> AppException?)? = null,
        request: suspend () -> Response<ApiResponse<TokenResponse>>
    ): TokenResponse {
        val tokens = requireData(mapHttpError, request)
        if (tokens.accessToken.isNullOrBlank() ||
            tokens.refreshToken.isNullOrBlank() ||
            tokens.refreshTokenExpiresAt.isNullOrBlank()
        ) throw AppException.InvalidServerResponse
        return tokens
    }

    suspend fun requireAudioUrl(
        request: suspend () -> Response<ApiResponse<AudioUrlResponse>>
    ): String {
        val url = requireData(request = request).audioUrl
        if (url.isNullOrBlank()) throw AppException.InvalidServerResponse
        return url
    }

    suspend fun <T, R> requirePage(
        mapper: BaseMapper<T, R>,
        request: suspend () -> Response<ApiResponse<List<T>>>
    ): Page<R> {
        val body = requireBody(request)
        val items = body.data ?: throw AppException.InvalidServerResponse
        val meta = body.meta ?: throw AppException.InvalidServerResponse
        return Page(mapper.mapList(items), PaginationMapper.toDomain(meta))
    }

    suspend fun requireSuccess(
        mapHttpError: ((statusCode: Int, message: String?) -> AppException?)? = null,
        request: suspend () -> Response<ApiResponse<Unit>>
    ) {
        execute(request, allowNoContent = true, mapHttpError = mapHttpError)
    }

    private suspend fun <T> execute(
        request: suspend () -> Response<ApiResponse<T>>,
        allowNoContent: Boolean = false,
        mapHttpError: ((statusCode: Int, message: String?) -> AppException?)? = null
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

        if (!response.isSuccessful) throw httpError(response, mapHttpError)
        if (allowNoContent && response.code() == 204) return null

        val body = response.body() ?: throw AppException.InvalidServerResponse
        if (!body.success) throw NetworkExceptionMapper.map(body.errorCode)
        return body
    }

    private fun httpError(
        response: Response<*>,
        mapHttpError: ((statusCode: Int, message: String?) -> AppException?)?
    ): AppException {
        val error = try {
            response.errorBody()?.use { body ->
                gson.fromJson(body.charStream(), ApiError::class.java)
            }
        } catch (e: JsonParseException) {
            null
        } catch (e: IOException) {
            null
        }

        mapHttpError?.invoke(response.code(), error?.message)?.let { return it }

        if (response.code() == 429) {
            val retryAfterSeconds = response.headers()["Retry-After"]?.trim()
                ?.toIntOrNull()?.takeIf { it > 0 }
                ?: error?.message?.let { otpCooldownMessage.matchEntire(it) ?: loginCooldownMessage.matchEntire(it) }
                    ?.groupValues?.get(1)?.toIntOrNull()?.takeIf { it > 0 }
            return AppException.TooManyRequests(retryAfterSeconds)
        }

        val mapped = NetworkExceptionMapper.map(error?.errorCode)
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
            in 500..599 -> AppException.InternalServer
            else -> AppException.Unknow
        }
    }

    private data class ApiError(val errorCode: String?, val message: String?)
}
