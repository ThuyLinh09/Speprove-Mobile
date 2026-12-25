package com.example.speprove.cases

import android.os.SystemClock
import androidx.compose.ui.test.*
import androidx.lifecycle.SavedStateHandle
import com.example.speprove.R
import com.example.speprove.domain.exception.AppException
import com.example.speprove.domain.params.auth.*
import com.example.speprove.domain.useCases.AuthUseCase
import com.example.speprove.presentation.screens.forgotPassword.ForgotPasswordScreen
import com.example.speprove.presentation.screens.forgotPassword.ForgotPasswordVM
import com.example.speprove.presentation.screens.register.RegisterScreen
import com.example.speprove.presentation.screens.register.RegisterVM
import com.example.speprove.presentation.screens.resetPassword.ResetPasswordScreen
import com.example.speprove.presentation.screens.resetPassword.ResetPasswordVM
import com.example.speprove.presentation.screens.splash.SplashScreen
import com.example.speprove.presentation.screens.splash.SplashVM
import com.example.speprove.presentation.screens.verify.VerifyScreen
import com.example.speprove.presentation.screens.verify.VerifyVM
import com.example.speprove.testing.*
import kotlinx.coroutines.runBlocking
import org.junit.Assert.*
import org.junit.Test
import org.mockito.kotlin.*
import org.robolectric.shadows.ShadowToast

class AuthScreensTest : ComposeCase() {
    private val auth = mock<AuthUseCase>()
    private val email = "an@example.com"
    private val code = "012345"
    private var continued = 0
    private var restarted = 0

    private fun fill(index: Int, value: String) = field(index).performScrollTo().performTextReplacement(value)

    private fun verification(type: OtpType = OtpType.REGISTER): VerifyVM {
        val vm = track(VerifyVM(auth, SavedStateHandle()))
        render { VerifyScreen(email, type, 0L, { continued++ }, { restarted++ }, vm) }
        settle()
        return vm
    }

    @Test
    fun `registration shows field errors then continues to the code screen`() {
        runBlocking {
            whenever(auth.register(any())).thenAnswer { throw AppException.DuplicateEntry }.thenReturn(60)
        }
        val vm = track(RegisterVM(auth, SavedStateHandle()))
        val sent = mutableListOf<String>()
        render { RegisterScreen(vm, { address, _ -> sent += address }, { fail("Unexpected Google sign in") }, {}) }
        fill(0, "Minh An")
        fill(1, "an@")
        fill(2, "Abcd1234")
        fill(3, "Abcd12345")
        settle()
        node(R.string.login_email_invalid).assertExists()
        fill(1, "used@example.com")
        settle()
        node(R.string.password_mismatch).assertExists()
        fill(3, "Abcd1234")
        action(R.string.register).performScrollTo().performClick()
        settle()
        node(R.string.register_email_exists).assertExists()
        assertTrue(sent.isEmpty())
        fill(1, email)
        node(R.string.register_email_exists).assertDoesNotExist()
        action(R.string.register).performScrollTo().performClick()
        settle()
        assertEquals(listOf(email), sent)
        runBlocking { verify(auth).register(RegisterParams(email, "Minh An", "Abcd1234", "Abcd1234")) }
    }

    @Test
    fun `a wrong code can be corrected on the same screen`() {
        runBlocking {
            whenever(auth.verifyRegister(VerifyParams(email, "999999"))).thenAnswer { throw AppException.OtpInvalid }
        }
        verification()
        text(email).assertExists()
        action(R.string.verify).assertIsNotEnabled()
        field().performTextInput("12a")
        settle()
        field().performTextReplacement("999999")
        action(R.string.verify).performClick()
        settle()
        node(R.string.error_otp_invalid).assertExists()
        assertEquals(0, continued)
        field().performTextReplacement(code)
        action(R.string.verify).performClick()
        settle()
        assertEquals(1, continued)
        assertEquals(label(R.string.register_success), ShadowToast.getTextOfLatestToast())
    }

    @Test
    fun `an expired registration starts again`() {
        runBlocking { whenever(auth.verifyRegister(any())).thenAnswer { throw AppException.NotFound } }
        verification()
        field().performTextInput(code)
        action(R.string.verify).performClick()
        settle()
        node(R.string.register_session_expired).assertExists()
        node(R.string.resend).assertDoesNotExist()
        click(R.string.register_again)
        assertEquals(1, restarted)
        assertEquals(0, continued)
    }

    @Test
    fun `an already verified account goes to login`() {
        runBlocking { whenever(auth.verifyRegister(any())).thenAnswer { throw AppException.Conflict } }
        verification()
        field().performTextInput(code)
        action(R.string.verify).performClick()
        settle()
        node(R.string.register_already_verified).assertExists()
        action(R.string.login).performClick()
        assertEquals(1, continued)
    }

    @Test
    fun `a resent code clears the old one and waits before the next request`() {
        runBlocking { whenever(auth.resendOtp(any())).thenReturn(60) }
        val vm = verification()
        field().performTextInput("123")
        click(R.string.resend)
        settle()
        node(R.string.otp_resent).assertExists()
        node(R.string.resend).assertDoesNotExist()
        assertEquals("", vm.uiState.value.otpText)
        assertFalse(vm.uiState.value.canResend)
        runBlocking { verify(auth).resendOtp(ResendOtpParams(email, OtpType.REGISTER)) }
    }

    @Test
    fun `an unknown email can be corrected before the recovery code is sent`() {
        runBlocking {
            whenever(auth.forgotPassword(ForgotPasswordParams("no@example.com"))).thenAnswer { throw AppException.NotFound }
            whenever(auth.forgotPassword(ForgotPasswordParams(email))).thenReturn(60)
        }
        val vm = track(ForgotPasswordVM(auth, SavedStateHandle()))
        val sent = mutableListOf<String>()
        var logins = 0
        render { ForgotPasswordScreen({ address, _ -> sent += address }, vm, { logins++ }) }
        field().performTextInput("no@example.com")
        click(R.string.send_otp)
        settle()
        node(R.string.forgot_password_email_not_found).assertExists()
        field().performTextReplacement(email)
        click(R.string.send_otp)
        settle()
        assertEquals(listOf(email), sent)
        assertFalse(vm.uiState.value.canSend)
        click(R.string.return_login_page)
        assertEquals(1, logins)
    }

    @Test
    fun `a new password is saved with the recovery token`() {
        val reset = track(ResetPasswordVM(auth, SavedStateHandle()))
        openReset(reset)
        fill(0, "short")
        fill(1, "Updated123")
        settle()
        node(R.string.account_password_rule).assertExists()
        fill(0, "Updated123")
        action(R.string.confirm).performScrollTo().performClick()
        settle()
        runBlocking { verify(auth).resetPassword(ResetPasswordParams("Updated123", "Updated123", "reset-token")) }
        assertEquals(1, continued)
    }

    @Test
    fun `a rejected recovery token asks for a new code`() {
        runBlocking { whenever(auth.resetPassword(any())).thenAnswer { throw AppException.InvalidToken } }
        openReset(track(ResetPasswordVM(auth, SavedStateHandle())))
        fill(0, "Updated123")
        fill(1, "Updated123")
        action(R.string.confirm).performScrollTo().performClick()
        settle()
        node(R.string.reset_password_expired).assertExists()
        ui.onAllNodes(hasSetTextAction()).assertCountEquals(0)
        click(R.string.reset_password_restart)
        assertEquals(1, restarted)
        assertEquals(0, continued)
    }

    private fun openReset(reset: ResetPasswordVM) {
        runBlocking { whenever(auth.verifyForgotPassword(any())).thenReturn("reset-token") }
        val recovery = track(VerifyVM(auth, SavedStateHandle())).apply {
            initialize(email, OtpType.FORGOT_PASSWORD, 0L)
            onOtpChange(code)
            verify()
        }
        ui.waitForIdle()
        assertTrue(recovery.resetTokenExpiresAt > SystemClock.elapsedRealtime())
        render { ResetPasswordScreen(recovery, reset, { restarted++ }, { continued++ }) }
        settle()
    }

    @Test
    fun `opening the reset screen without a token returns to recovery`() {
        val recovery = track(VerifyVM(auth, SavedStateHandle()))
        val reset = track(ResetPasswordVM(auth, SavedStateHandle()))
        render { ResetPasswordScreen(recovery, reset, { restarted++ }, { continued++ }) }
        settle()
        assertEquals(1, restarted)
        assertEquals(label(R.string.reset_password_expired), ShadowToast.getTextOfLatestToast())
    }

    @Test
    fun `the start screen retries a failed session check`() {
        runBlocking { whenever(auth.checkAuth()).thenAnswer { throw AppException.NetworkUnavailable }.thenReturn(true) }
        var opened = 0
        val vm = track(SplashVM(auth))
        render { SplashScreen({ opened++ }, { fail("Unexpected login") }, vm) }
        settle()
        node(R.string.splash_auth_error).assertExists()
        node(R.string.error_network_unavailable).assertExists()
        click(R.string.retry)
        settle()
        assertEquals(1, opened)
    }
}
