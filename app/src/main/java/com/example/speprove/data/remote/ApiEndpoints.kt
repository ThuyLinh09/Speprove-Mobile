package com.example.speprove.data.remote

// auth
const val LOGIN = "auth/login"
const val GOOGLE_MOBILE_LOGIN = "auth/google/mobile"
const val REFRESH_TOKEN = "auth/refresh"
const val LOGOUT = "auth/logout"
const val SOCKET_TICKET = "auth/socket-ticket"
const val REGISTER = "auth/register"
const val RESEND_OTP = "auth/resend-otp"
const val VERIFY_REGISTER = "auth/verify-register"
const val FORGOT_PASSWORD = "auth/forgot-password"
const val VERIFY_FORGOT_PASSWORD = "auth/verify-forgot-password"
const val RESET_PASSWORD = "auth/reset-password"
const val CHANGE_PASSWORD = "auth/change-password"
const val SET_PASSWORD = "auth/set-password"

// account
const val UPDATE_PROFILE = "account/update-profile"
const val GET_MY_ACCOUNT = "account/me"
const val SELECT_VOICE = "account/select-voice"


// forecast
const val FORECAST = "forecast"
const val FORECAST_TOPIC = "forecast-topic"
const val FORECAST_QUESTION = "forecast-question"
const val AUDIO_URL = "question/{questionId}/audio"
const val ATTEMPT = "attempt"
const val ATTEMPT_LEADERBOARD = "$ATTEMPT/leaderboard"
const val ATTEMPT_SHARE = "$ATTEMPT/{id}/share"
const val ATTEMPT_WORD_AUDIO = "attempt/{id}/word-audio"
const val SUGGESTION = "vocabulary"
const val SUGGESTION_AUDIO = "$SUGGESTION/{suggestionId}/audio"


// file
const val INIT_UPLOAD = "file/uploads"
const val COMPLETE_UPLOAD = "file/{id}/complete"


//voice
const val VOICE = "voice"
const val DEFAULT_VOICE = "$VOICE/default"
const val VOICE_SAMPLE = "voice/{id}/sample-audio"


// mock test
const val MOCK_TEST = "mock-test"
const val MOCK_TEST_ACTIVE = "$MOCK_TEST/active-session"
const val MOCK_TEST_QUESTION = "$MOCK_TEST/{id}/current-question"
const val MOCK_TEST_DETAILS = "$MOCK_TEST/{id}"

// learning path
const val LEARNING_PATH = "learning-path/me"
const val LEARNING_GOAL = "learning-path/goal"
const val LEARNING_PACE_OPTIONS = "learning-path/pace-options"
const val LEARNING_LEVEL_TEST = "learning-path/test"
const val LEARNING_TASK_COMPLETE = "learning-path/task/{id}/complete"
const val LEARNING_PROGRESS = "learning-path/progress"
const val LEARNING_WEEKS = "learning-path/week"

// Credit and payment
const val PRICING = "pricing"
const val CREDIT_LOG = "credit-log"
const val CREDIT_PACKAGE = "credit-package"
const val PAYMENT = "payment"

const val NOTIFICATION = "notification"
const val NOTIFICATION_DEVICE = "$NOTIFICATION/device-token"
const val NOTIFICATION_UNREAD_COUNT = "$NOTIFICATION/unread-count"
const val NOTIFICATION_READ = "$NOTIFICATION/{id}/read"
const val NOTIFICATION_READ_ALL = "$NOTIFICATION/read-all"

// Voice room
const val VOICE_ROOM = "voice-room"
const val VOICE_ROOM_DETAILS = "voice-room/{id}"
const val VOICE_ROOM_JOIN = "voice-room/{id}/join"
const val VOICE_ROOM_LEAVE = "voice-room/{id}/leave"
const val VOICE_ROOM_PARTICIPANT = "voice-room/{id}/participants/{userId}"
const val VOICE_ROOM_INVITE_CODE = "voice-room/{id}/invite-code"
const val VOICE_ROOM_PIN_QUESTION = "voice-room/{id}/pin-question"
const val VOICE_ROOM_TRANSFER_HOST = "voice-room/{id}/transfer-host"
const val VOICE_ROOM_MUTE_PARTICIPANT = "voice-room/{id}/mute-participant"
const val VOICE_ROOM_UNMUTE_PARTICIPANT = "voice-room/{id}/unmute-participant"
const val VOICE_ROOM_KICK_PARTICIPANT = "voice-room/{id}/kick-participant"
