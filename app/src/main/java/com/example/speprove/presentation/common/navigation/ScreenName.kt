package com.example.speprove.presentation.common.navigation

import android.net.Uri
import com.example.speprove.domain.models.speakingSession.SpeakingSessionType

object ScreenName {
    const val ACCOUNT_MOCK_TEST_HISTORY = "account/mock-test-history"
    const val ACCOUNT_BALANCE_HISTORY = "account/balance-history"
    const val PAYMENT = "account/payment_screen"
    const val FORECAST_SCREEN = "forecastScreen"
    const val PROFILE_SCREEN = "ProfileScreen"

    const val SPLASH_SCREEN = "splash_screen"
    const val LOGIN_SCREEN = "login_screen"
    const val REGISTER_SCREEN = "register_screen"
    const val VERIFY_REGISTER_SCREEN = "verify_register_screen/{email}?resendAvailableAt={resendAvailableAt}"
    const val FORGOT_PASSWORD_SCREEN = "forgot_password_screen"
    const val VERIFY_FORGOT_PASSWORD_SCREEN = "verify_forgot_password_screen/{email}?resendAvailableAt={resendAvailableAt}"
    const val RESET_PASSWORD_SCREEN = "reset_password_screen"
    const val PASSWORD_RECOVERY_GRAPH = "password_recovery"
    const val VOICE_ROOM_SCREEN = "voice-room/{roomId}"
    const val MAIN_SCREEN = "main_screen"
    const val FORECAST_TOPIC_SCREEN = "forecast_topics_screen/{forecastId}?name={name}"
    fun forecastTopics(forecastId: String, name: String): String =
        "forecast_topics_screen/${Uri.encode(forecastId)}?name=${Uri.encode(name)}"
    const val PRACTICE_SCREEN = "practice_screen/{forecastId}/{forecastTopicId}/{part}/{category}?question={question}&topicName={topicName}"

    fun practice(
        forecastId: String,
        topicId: String = "-",
        part: Int = 1,
        category: String = "-",
        questionId: String? = null,
        topicName: String? = null
    ): String {
        val path = "practice_screen/${Uri.encode(forecastId)}/${Uri.encode(topicId)}/$part/${Uri.encode(category)}"
        val query = listOfNotNull(
            questionId?.let { "question=${Uri.encode(it)}" },
            topicName?.let { "topicName=${Uri.encode(it)}" }
        )
        return if (query.isEmpty()) path else "$path?${query.joinToString("&")}"
    }
    const val ATTEMPT_SCREEN = "attempt_screen/{forecastQuestionId}"
    const val MOCK_TEST_SCREEN = "mock-test/{part}"
    const val MOCK_TEST_RESUME_SCREEN = "mock-test/resume/{sessionId}/{part}"
    const val MOCK_TEST_RESULT_SCREEN = "mock-test/{speakingSessionId}/result"

    fun resumeMockTest(id: String, mode: SpeakingSessionType) = "mock-test/resume/${Uri.encode(id)}/${mode.name}"
    fun mockTestResult(id: String) = "mock-test/${Uri.encode(id)}/result"

}
