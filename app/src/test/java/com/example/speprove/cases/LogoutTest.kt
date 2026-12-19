package com.example.speprove.cases

import android.app.Application
import android.content.Context
import com.example.speprove.data.local.TokenStorage
import com.example.speprove.data.remote.ApiInterface
import com.example.speprove.data.remote.dto.auth.RefreshTokenRequest
import com.example.speprove.data.repositoryImpl.AuthRepositoryImpl
import com.example.speprove.domain.useCases.AuthUseCase
import java.io.IOException
import kotlinx.coroutines.runBlocking
import org.junit.Assert.*
import org.junit.Test
import org.junit.runner.RunWith
import org.mockito.kotlin.*
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], application = Application::class)
class LogoutTest {
    @Test
    fun `TC-AND-INT-002 offline logout clears the local session`() = runBlocking {
        val prefs = RuntimeEnvironment.getApplication().getSharedPreferences("session-test", Context.MODE_PRIVATE)
        val storage = TokenStorage(prefs)
        storage.startSession("access", "refresh", "2030-01-01T00:00:00Z")
        assertNotNull(storage.getAuthData())
        val api = mock<ApiInterface>()
        whenever(api.logout(any())).thenAnswer { throw IOException("Offline") }
        AuthUseCase(AuthRepositoryImpl(api, storage, mock())).logout()
        verify(api).logout(RefreshTokenRequest("refresh"))
        assertNull(storage.getAuthData())
        assertNull(storage.getRefreshToken())
        assertNull(storage.accountSessionGeneration())
    }
}
