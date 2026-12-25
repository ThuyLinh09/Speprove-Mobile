package com.example.speprove.data.error

object ErrorCodes {
    // SYSTEM
    const val INTERNAL_SERVER_ERROR = "SYS_001"
    const val MAINTENANCE_MODE = "SYS_002"
    const val TOO_MANY_REQUESTS = "SYS_003"

    // REQUEST
    const val VALIDATION_ERROR = "REQ_001"
    const val BAD_REQUEST = "REQ_002"
    const val PAYLOAD_TOO_LARGE = "REQ_003"
    const val UNSUPPORTED_MEDIA_TYPE = "REQ_004"

    // RESOURCE
    const val NOT_FOUND = "RES_001"
    const val DUPLICATE_ENTRY = "RES_002"
    const val CONFLICT = "RES_003"
    const val RESOURCE_GONE = "RES_004"

    // AUTH
    const val UNAUTHORIZED = "AUTH_001"
    const val FORBIDDEN = "AUTH_002"
    const val INVALID_TOKEN = "AUTH_003"
    const val TOKEN_EXPIRED = "AUTH_004"
    const val SESSION_EXPIRED = "AUTH_005"
    const val SESSION_REPLACED = "AUTH_006"
    const val TOKEN_MISSING = "AUTH_007"
    const val OAUTH_STATE_INVALID = "AUTH_008"
    const val GOOGLE_EMAIL_NOT_VERIFIED = "AUTH_009"
    const val GOOGLE_ACCOUNT_CONFLICT = "AUTH_010"
    const val GOOGLE_ACCOUNT_MISMATCH = "AUTH_011"
    const val GOOGLE_TOKEN_INVALID = "AUTH_012"
    const val TOKEN_REUSED = "AUTH_013"

    // PERMISSION
    const val PERMISSION_DENIED = "PERM_001"
    const val ROLE_NOT_ALLOWED = "PERM_002"

    // ACCOUNT
    const val ACCOUNT_NOT_VERIFIED = "ACC_001"
    const val ACCOUNT_LOCKED = "ACC_002"
    const val INVALID_CREDENTIALS = "ACC_003"
    const val OTP_INVALID = "ACC_004"
    const val OTP_EXPIRED =  "ACC_005"

    // BUSINESS
    const val BUSINESS_RULE_VIOLATION = "BUS_001"
    const val OPERATION_NOT_ALLOWED = "BUS_002"
    const val INSUFFICIENT_BALANCE = "BUS_003"
    const val NO_SPEECH_DETECTED = "BUS_004"
    const val UNREADABLE_AUDIO = "BUS_005"
    const val VOICE_ROOM_FULL = "BUS_006"
    const val VOICE_ROOM_REMOVED = "BUS_007"
    const val VOICE_ROOM_INVITE_INVALID = "BUS_008"

    // EXTERNAL
    const val EXTERNAL_SERVICE_ERROR = "EXT_001"
    const val SERVICE_TIMEOUT = "EXT_002"
}
