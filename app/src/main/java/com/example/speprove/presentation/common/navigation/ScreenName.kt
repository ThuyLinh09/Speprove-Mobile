package com.example.speprove.presentation.common.navigation

object ScreenName {
    const val ACCOUNT_MOCK_TEST_HISTORY = "account/mock-test-history"
    const val ACCOUNT_BALANCE_HISTORY = "account/balance-history"
    const val PAYMENT = "account/payment_screen"
    const val HOME_SCREEN = "homeScreen"
    const val FORECAST_SCREEN = "forecastScreen"
    const val PROFILE_SCREEN = "ProfileScreen"

    const val DETAIL_SCREEN = "detailScreen"
    const val SPLASH_SCREEN = "splash_screen"
    const val LOGIN_SCREEN = "login_screen"
    const val REGISTER_SCREEN = "register_screen"
    const val VERIFY_REGISTER_SCREEN = "verify_register_screen/{email}"
    const val FORGOT_PASSWORD_SCREEN = "forgot_password_screen"
    const val VERIFY_FORGOT_PASSWORD_SCREEN = "verify_forgot_password_screen/{email}"
    const val RESET_PASSWORD_SCREEN = "reset_password_screen/{resetToken}"
    const val MAIN_SCREEN = "main_screen"
    const val FORECAST_TOPIC_SCREEN = "forecast_topics_screen/{forecastId}"
    const val PRACTICE_SCREEN = "practice_screen/{forecastId}/{forecastTopicId}/{part}/{category}"
    const val ATTEMPT_SCREEN = "attempt_screen/{forecastQuestionId}"
    const val MOCK_TEST_SCREEN = "mock-test/{part}"
    const val MOCK_TEST_RESUME_SCREEN = "mock-test/resume/{sessionId}/{part}"
    const val MOCK_TEST_RESULT_SCREEN = "mock-test/{speakingSessionId}/result"

}
