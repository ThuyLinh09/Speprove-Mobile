package com.example.speprove.presentation.common.navigation

import android.net.Uri
import com.example.speprove.domain.models.speakingSession.SpeakingSessionType
import com.example.speprove.domain.params.auth.OtpType

object ScreenName {
    const val ACCOUNT_MOCK_TEST_HISTORY = "account/mock-test-history"
    const val ACCOUNT_BALANCE_HISTORY = "account/balance-history"
    const val PAYMENT = "account/payment_screen"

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
    const val ONBOARDING = "onboarding"
    const val PROGRESS = "learning-progress"
    const val NOTIFICATIONS = "notifications"
    const val FORECAST_TOPIC_SCREEN = "forecast_topics_screen/{forecastId}?name={name}"
    const val PRACTICE_SCREEN = "practice_screen/{forecastId}/{forecastTopicId}/{part}/{category}?question={question}&topicName={topicName}&words={words}&fromPath={fromPath}"
    const val ATTEMPT_SCREEN = "attempt_screen/{questionId}"
    const val LEADERBOARD = "leaderboard/{questionId}"
    const val MOCK_TEST_SCREEN = "mock-test/{part}"
    const val MOCK_TEST_RESUME_SCREEN = "mock-test/resume/{sessionId}/{part}"
    const val MOCK_TEST_RESULT_SCREEN = "mock-test/{speakingSessionId}/result"

    fun verifyOtp(type: OtpType, email: String, resendAvailableAt: Long): String {
        val route = when (type) {
            OtpType.REGISTER -> VERIFY_REGISTER_SCREEN
            OtpType.FORGOT_PASSWORD -> VERIFY_FORGOT_PASSWORD_SCREEN
        }
        return route.replace("{email}", Uri.encode(email))
            .replace("{resendAvailableAt}", resendAvailableAt.toString())
    }

    fun voiceRoom(id: String) = VOICE_ROOM_SCREEN.replace("{roomId}", Uri.encode(id))

    fun forecastTopics(forecastId: String, name: String) =
        FORECAST_TOPIC_SCREEN.replace("{forecastId}", Uri.encode(forecastId))
            .replace("{name}", Uri.encode(name))

    fun practice(
        forecastId: String,
        topicId: String = "-",
        part: Int = 1,
        category: String = "-",
        questionId: String? = null,
        topicName: String? = null
    ): String {
        val path = PRACTICE_SCREEN.substringBefore('?')
            .replace("{forecastId}", Uri.encode(forecastId))
            .replace("{forecastTopicId}", Uri.encode(topicId))
            .replace("{part}", part.toString())
            .replace("{category}", Uri.encode(category))
        val query = listOfNotNull(
            questionId?.let { "question=${Uri.encode(it)}" },
            topicName?.let { "topicName=${Uri.encode(it)}" }
        )
        return if (query.isEmpty()) path else "$path?${query.joinToString("&")}"
    }

    fun pathPractice(forecastId: String, part: Int, questionId: String, showWords: Boolean): String =
        practice(forecastId, part = part, questionId = questionId) + "&words=$showWords&fromPath=true"

    fun leaderboard(questionId: String) =
        LEADERBOARD.replace("{questionId}", Uri.encode(questionId))

    fun practiceHistory(questionId: String) =
        ATTEMPT_SCREEN.replace("{questionId}", Uri.encode(questionId))

    fun mockTest(mode: SpeakingSessionType) = MOCK_TEST_SCREEN.replace("{part}", mode.name)

    fun resumeMockTest(id: String, mode: SpeakingSessionType) =
        MOCK_TEST_RESUME_SCREEN.replace("{sessionId}", Uri.encode(id)).replace("{part}", mode.name)

    fun mockTestResult(id: String) =
        MOCK_TEST_RESULT_SCREEN.replace("{speakingSessionId}", Uri.encode(id))
}
