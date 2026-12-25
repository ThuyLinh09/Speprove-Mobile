package com.example.speprove.cases

import android.app.Application
import android.content.Context
import com.example.speprove.data.local.PendingMockTestAnswers
import com.example.speprove.data.local.TokenStorage
import com.example.speprove.data.remote.AuthInterceptor
import com.example.speprove.data.remote.RefreshApiInterface
import com.example.speprove.data.remote.TokenAuthenticator
import com.example.speprove.data.remote.dto.ApiResponse
import com.example.speprove.data.remote.dto.auth.RefreshTokenRequest
import com.example.speprove.data.remote.dto.auth.TokenResponse
import com.example.speprove.domain.exception.AppException
import java.io.File
import java.io.IOException
import kotlinx.coroutines.runBlocking
import okhttp3.*
import okhttp3.HttpUrl.Companion.toHttpUrl
import okhttp3.ResponseBody.Companion.toResponseBody
import org.junit.Assert.*
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.mockito.kotlin.*
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], application = Application::class)
class SessionStorageTest {
    private val app = RuntimeEnvironment.getApplication()
    private val storage = TokenStorage(app.getSharedPreferences("session-storage", Context.MODE_PRIVATE))
    private val refreshApi = mock<RefreshApiInterface>()
    private val authorizations = mutableListOf<String?>()

    @Before
    fun signIn() {
        storage.startSession("old", "refresh", "2030-01-01T00:00:00Z")
        storage.saveAccountId("me", storage.accountSessionGeneration())
    }

    private fun recording(content: String = "audio") =
        File.createTempFile("recording_", ".wav", app.cacheDir).apply { writeText(content) }

    private fun call(path: String = "users/me"): Int {
        val authenticator = TokenAuthenticator(storage, refreshApi)
        val client = OkHttpClient.Builder().addInterceptor(AuthInterceptor(storage)).addInterceptor { chain ->
            var response = respond(chain.request())
            if (response.code == 401) {
                authenticator.authenticate(null, response)?.let { response = respond(it) }
            }
            response
        }.build()
        val request = Request.Builder().url("https://api.test/api/v1/$path".toHttpUrl()).build()
        return client.newCall(request).execute().use { it.code }
    }

    private fun respond(request: Request): Response {
        val authorization = request.header("Authorization")
        authorizations += authorization
        val code = if (authorization == null || authorization == "Bearer new") 200 else 401
        return Response.Builder().request(request).protocol(Protocol.HTTP_1_1).code(code).message("test")
            .body("".toResponseBody()).build()
    }

    @Test
    fun `an expired token is refreshed and the request is sent again`() = runBlocking {
        whenever(refreshApi.refreshToken(any())).thenReturn(
            retrofit2.Response.success(
                ApiResponse(true, "", TokenResponse("new", "next", "2031-01-01T00:00:00Z"), null, null, null)
            )
        )
        assertEquals(200, call())
        assertEquals(listOf<String?>("Bearer old", "Bearer new"), authorizations)
        verify(refreshApi).refreshToken(RefreshTokenRequest("refresh"))
        assertEquals("new", storage.getAccessToken())
        assertEquals("next", storage.getRefreshToken())
    }

    @Test
    fun `a rejected refresh ends the session`() = runBlocking {
        whenever(refreshApi.refreshToken(any())).thenReturn(
            retrofit2.Response.error(404, """{"success":false,"message":"User not found"}""".toResponseBody())
        )
        assertEquals(401, call())
        assertNull(storage.getAccessToken())
        assertEquals(AppException.SessionExpired, storage.sessionFailure.value)
    }

    @Test
    fun `losing the network during refresh keeps the session`() {
        runBlocking { whenever(refreshApi.refreshToken(any())).thenAnswer { throw IOException("Offline") } }
        assertThrows(IOException::class.java) { call() }
        assertEquals("old", storage.getAccessToken())
        assertNull(storage.sessionFailure.value)
    }

    @Test
    fun `an unsent exam answer survives reopening the app`() {
        val saved = PendingMockTestAnswers(app, storage).save("session/1", "question 1", recording())
        val reopened = PendingMockTestAnswers(app, storage)
        assertEquals(listOf("session/1"), reopened.pendingSessionIds())
        val pending = checkNotNull(reopened.load("session/1"))
        assertEquals("question 1", pending.questionId)
        assertEquals(saved, pending.audioFile)
        assertNull(pending.uploadedAudioFileId)
        assertTrue(reopened.isStored("session/1", saved))
        reopened.saveUploadedId("session/1", "question 1", saved, "file-1")
        assertEquals("file-1", reopened.load("session/1")?.uploadedAudioFileId)
        reopened.discard("session/1", saved)
        assertNull(reopened.load("session/1"))
        assertTrue(reopened.pendingSessionIds().isEmpty())
    }

    @Test
    fun `only submitted answers of the same account are removed`() {
        val answers = PendingMockTestAnswers(app, storage)
        answers.save("s1", "q1", recording("first"))
        val latest = answers.save("s1", "q1", recording("second"))
        assertEquals("second", answers.load("s1")?.audioFile?.readText())
        answers.discardSubmitted("s1", "someone-else", setOf("q1"))
        answers.discardSubmitted("s1", "me", setOf("q2"))
        assertTrue(latest.exists())
        answers.discardSubmitted("s1", "me", setOf("q1"))
        assertNull(answers.load("s1"))
        val temporary = recording()
        answers.discard(null, temporary)
        assertFalse(temporary.exists())
    }

    @Test
    fun `a replayed question stays marked until the next one`() {
        val answers = PendingMockTestAnswers(app, storage)
        answers.saveReplay("s1", "q1")
        assertTrue(PendingMockTestAnswers(app, storage).wasReplayed("s1", "q1"))
        assertFalse(answers.wasReplayed("s1", "q2"))
        answers.saveReplay("s1", null)
        assertFalse(answers.wasReplayed("s1", "q1"))
        storage.clear()
        assertFalse(answers.wasReplayed("s1", "q1"))
        assertThrows(IOException::class.java) { answers.save("s1", "q1", recording()) }
    }
}
