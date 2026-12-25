package com.example.speprove.cases

import com.example.speprove.data.local.TokenStorage
import com.example.speprove.data.remote.ApiInterface
import com.example.speprove.data.remote.createApiGson
import com.example.speprove.data.repositoryImpl.AuthRepositoryImpl
import com.example.speprove.domain.exception.AppException
import com.example.speprove.domain.params.auth.*
import com.google.gson.JsonParser
import java.util.concurrent.TimeUnit
import kotlinx.coroutines.runBlocking
import mockwebserver3.MockResponse
import mockwebserver3.MockWebServer
import org.junit.After
import org.junit.Assert.*
import org.junit.Test
import org.mockito.kotlin.*
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory

class AuthApiTest {
    private val server = MockWebServer().apply { start() }
    private val api = Retrofit.Builder()
        .baseUrl(server.url("/api/v1/"))
        .addConverterFactory(GsonConverterFactory.create(createApiGson()))
        .build().create(ApiInterface::class.java)
    private val storage = mock<TokenStorage>()
    private val repository = AuthRepositoryImpl(api, storage, mock())
    private val email = "an@example.com"

    @After
    fun closeServer() = server.close()

    private fun respond(data: String) =
        server.enqueue(MockResponse.Builder().code(200).body("""{"success":true,"message":"","data":$data}""").build())

    private fun reject(status: Int, message: String) =
        server.enqueue(MockResponse.Builder().code(status).body("""{"success":false,"message":"$message"}""").build())

    private fun sent() = JsonParser.parseString(
        requireNotNull(requireNotNull(server.takeRequest(2, TimeUnit.SECONDS)).body).utf8()
    ).asJsonObject

    @Test
    fun `logging in starts a session with the returned tokens`() = runBlocking {
        respond("""{"accessToken":"a","refreshToken":"r","refreshTokenExpiresAt":"2030-01-01T00:00:00Z"}""")
        repository.login(LoginParams(email, "Abcd1234"))
        assertEquals(email, sent()["email"].asString)
        verify(storage).startSession("a", "r", "2030-01-01T00:00:00Z")
    }

    @Test
    fun `registration returns the wait before another code`() = runBlocking {
        respond("""{"cooldownSeconds":60}""")
        respond("null")
        respond("""{"cooldownSeconds":45}""")
        respond("null")
        val account = RegisterParams(email, "Minh An", "Abcd1234", "Abcd1234")
        assertEquals(60, repository.register(account))
        assertEquals("Minh An", sent()["fullName"].asString)
        assertEquals(0, repository.register(account))
        sent()
        assertEquals(45, repository.resendOtp(ResendOtpParams(email, OtpType.REGISTER)))
        assertEquals("REGISTER", sent()["type"].asString)
        repository.verifyRegister(VerifyParams(email, "012345"))
        assertEquals("012345", sent()["otp"].asString)
    }

    @Test
    fun `password recovery needs a reset token that is still valid`() = runBlocking {
        respond("""{"cooldownSeconds":60}""")
        respond("""{"resetToken":""}""")
        respond("""{"resetToken":"token"}""")
        reject(400, "Reset token is invalid or has expired")
        respond("null")
        assertEquals(60, repository.forgotPassword(ForgotPasswordParams(email)))
        val code = VerifyParams(email, "012345")
        val blank = runCatching { repository.verifyForgotPassword(code) }
        assertSame(AppException.InvalidServerResponse, blank.exceptionOrNull())
        assertEquals("token", repository.verifyForgotPassword(code))
        val password = ResetPasswordParams("Updated123", "Updated123", "token")
        val expired = runCatching { repository.resetPassword(password) }
        assertSame(AppException.InvalidToken, expired.exceptionOrNull())
        repository.resetPassword(password)
        assertEquals(5, server.requestCount)
    }

    @Test
    fun `a Google account sets its first password only once`() = runBlocking {
        respond("null")
        reject(400, "Account already has password")
        val password = SetPasswordParams("Abcd1234", "Abcd1234")
        repository.setPassword(password)
        assertEquals("Abcd1234", sent()["password"].asString)
        val repeated = runCatching { repository.setPassword(password) }
        assertSame(AppException.PasswordAlreadySet, repeated.exceptionOrNull())
    }
}
