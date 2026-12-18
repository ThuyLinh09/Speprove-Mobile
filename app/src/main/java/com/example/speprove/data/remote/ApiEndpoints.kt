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
const val ATTEMPT_WORD_AUDIO = "attempt/{id}/word-audio"
const val SUGGESTION = "vocabulary-suggestion/approved"
const val SUGGESTION_AUDIO = "vocabulary-suggestion/{suggestionId}/audio"


// file
const val UPLOAD_AUDIO = "file/upload-audio"
const val INIT_UPLOAD = "file/uploads"
const val COMPLETE_UPLOAD = "file/{id}/complete"


//voice
const val VOICE = "voice"
const val VOICE_SAMPLE = "voice/{id}/sample-audio"


// mock test
const val SPEAKING_SESSION = "speaking-session"
const val SPEAKING_SESSION_ACTIVE = "$SPEAKING_SESSION/active-session"
const val SPEAKING_SESSION_QUESTION = "speaking-session/{id}/current-question"
const val SPEAKING_SESSION_DETAILS = "mock-test/{id}"
const val SPEAKING_SESSION_RETRY = "speaking-session/{id}/retry"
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
const val VOICE_ROOM_PIN_QUESTION = "voice-room/{id}/pin-question"
const val VOICE_ROOM_TRANSFER_HOST = "voice-room/{id}/transfer-host"
const val VOICE_ROOM_MUTE_PARTICIPANT = "voice-room/{id}/mute-participant"
const val VOICE_ROOM_UNMUTE_PARTICIPANT = "voice-room/{id}/unmute-participant"
const val VOICE_ROOM_KICK_PARTICIPANT = "voice-room/{id}/kick-participant"
