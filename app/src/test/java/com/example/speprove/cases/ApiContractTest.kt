package com.example.speprove.cases

import com.example.speprove.data.local.TokenStorage
import com.example.speprove.data.remote.ApiInterface
import com.example.speprove.data.remote.createApiGson
import com.example.speprove.data.repositoryImpl.AttemptRepositoryImpl
import com.example.speprove.data.repositoryImpl.AuthRepositoryImpl
import com.example.speprove.data.repositoryImpl.CreditRepositoryImpl
import com.example.speprove.data.repositoryImpl.FileRepositoryImpl
import com.example.speprove.data.repositoryImpl.NotificationRepositoryImpl
import com.example.speprove.domain.exception.AppException
import com.example.speprove.domain.models.credit.CreditLogFilter
import com.example.speprove.data.remote.StorageUploadApi
import com.example.speprove.domain.params.attempt.CreateAttemptParams
import com.example.speprove.domain.params.auth.ChangePasswordParams
import com.example.speprove.domain.params.auth.GoogleLoginParams
import com.example.speprove.domain.useCases.AttemptUseCase
import com.example.speprove.domain.useCases.AuthUseCase
import com.example.speprove.testing.notices
import com.google.gson.JsonParser
import java.util.concurrent.TimeUnit
import kotlinx.coroutines.runBlocking
import mockwebserver3.MockResponse
import mockwebserver3.MockWebServer
import org.junit.After
import org.junit.Assert.*
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import org.mockito.kotlin.*
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory

class ApiContractTest {
    @get:Rule val files = TemporaryFolder()
    private val server = MockWebServer().apply { start() }
    private val retrofit = Retrofit.Builder()
        .baseUrl(server.url("/api/v1/"))
        .addConverterFactory(GsonConverterFactory.create(createApiGson()))
        .build()
    private val api = retrofit.create(ApiInterface::class.java)
    private val storage = mock<TokenStorage>()
    private val auth = AuthUseCase(AuthRepositoryImpl(api, storage, mock()))

    @After
    fun closeServer() = server.close()

    private fun respond(body: String, status: Int = 200) {
        server.enqueue(MockResponse.Builder().code(status).body(body).build())
    }

    private fun request(method: String, path: String) =
        requireNotNull(server.takeRequest(2, TimeUnit.SECONDS)).also {
            assertEquals(method, it.method)
            assertEquals("/api/v1/$path", it.url.encodedPath)
        }

    private fun body(method: String, path: String) =
        JsonParser.parseString(requireNotNull(request(method, path).body).utf8()).asJsonObject

    @Test
    fun `TC-AND-API-001 Google login rejects a blank refresh token`() = runBlocking {
        respond("""{"success":true,"data":{"accessToken":"a","refreshToken":"","refreshTokenExpiresAt":"2030-01-01T00:00:00Z"}}""")
        val result = runCatching { auth.loginWithGoogle(GoogleLoginParams("test-token")) }
        assertSame(AppException.InvalidServerResponse, result.exceptionOrNull())
        assertEquals("test-token", body("POST", "auth/google/mobile")["idToken"].asString)
        verifyNoInteractions(storage)
    }

    @Test
    fun `TC-AND-API-002 incorrect current password preserves the session`() = runBlocking {
        respond("""{"success":false,"message":"Current password is wrong"}""", 400)
        val change = ChangePasswordParams("Sai12345", "Abcd1234", "Abcd1234")
        val result = runCatching { auth.changePassword(change) }
        assertSame(AppException.InvalidCurrentPassword, result.exceptionOrNull())
        val sent = body("PUT", "auth/change-password")
        assertEquals("Sai12345", sent["currentPassword"].asString)
        assertEquals("Abcd1234", sent["newPassword"].asString)
        assertEquals("Abcd1234", sent["confirmPassword"].asString)
        verifyNoInteractions(storage)
    }

    @Test
    fun `TC-AND-API-003 practice request uses the uploaded file and second question`() = runBlocking {
        val url = server.url("/api/v1/storage/audio")
        respond("""{"success":true,"data":{"fileId":"upload-15","upload":{"method":"PUT","url":"$url","headers":{}}}}""")
        respond("", 204)
        respond("""{"success":true,"data":{"fileId":"upload-15","purpose":"SPEAKING_AUDIO","status":"READY"}}""")
        respond("""{"success":true,"data":{"id":"attempt-1","questionId":"q2","audioFileId":"upload-15"}}""")
        val filesApi = retrofit.create(StorageUploadApi::class.java)
        val attempts = AttemptUseCase(FileRepositoryImpl(api, filesApi), AttemptRepositoryImpl(api), mock())
        val file = files.newFile("speech.m4a").apply { writeText("audio-fixture") }
        val uploaded = attempts.uploadAudio(file)
        val params = CreateAttemptParams(questionId = "q2", audioFileId = uploaded)
        assertEquals("attempt-1", attempts.createAttempt(params))
        val init = body("POST", "file/uploads")
        assertEquals("SPEAKING_AUDIO", init["purpose"].asString)
        assertEquals("audio/mp4", init["contentType"].asString)
        assertEquals("audio-fixture", requireNotNull(request("PUT", "storage/audio").body).utf8())
        request("POST", "file/upload-15/complete")
        val submission = request("POST", "attempt")
        assertEquals(uploaded, submission.headers["Idempotency-Key"])
        val sent = JsonParser.parseString(requireNotNull(submission.body).utf8()).asJsonObject
        assertEquals("upload-15", sent["audioFileId"].asString)
        assertEquals("q2", sent["questionId"].asString)
        assertFalse(sent.has("mode"))
        assertFalse(sent.has("mockTestId"))
    }

    @Test
    fun `TC-AND-API-004 clearing search preserves the usage filter`() = runBlocking {
        val credits = CreditRepositoryImpl(api)
        for (search in listOf("Travel", "")) {
            respond("""{"success":true,"data":[],"meta":{"page":1,"limit":10,"total":0,"totalPages":1}}""")
            credits.getListCreditLog(1, 10, CreditLogFilter.USAGE, search)
            val url = request("GET", "credit-log").url
            assertEquals("usage", url.queryParameter("refType"))
            assertEquals(search.ifEmpty { null }, url.queryParameter("search"))
        }
    }

    @Test
    fun `TC-AND-API-005 mark only the selected notification as read`() = runBlocking {
        val selected = notices()[1]
        respond("""{"success":true,"data":{"id":"credit","title":"Payment received","readAt":"2026-01-01"}}""")
        val updated = NotificationRepositoryImpl(api, mock()).markRead(selected.id)
        request("PATCH", "notification/credit/read")
        assertEquals(selected.id, updated.id)
        assertFalse(updated.unread)
        assertEquals(1, server.requestCount)
    }
}
