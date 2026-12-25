package com.example.speprove.data.error

import com.example.speprove.domain.exception.AppException

object NetworkExceptionMapper {
    fun map(errorCode: String?): AppException {
        return when (errorCode) {
            // SYSTEM
            ErrorCodes.INTERNAL_SERVER_ERROR -> AppException.InternalServer
            ErrorCodes.MAINTENANCE_MODE -> AppException.MaintenanceMode
            ErrorCodes.TOO_MANY_REQUESTS -> AppException.TooManyRequests()

            // REQUEST
            ErrorCodes.VALIDATION_ERROR -> AppException.Validation
            ErrorCodes.BAD_REQUEST -> AppException.BadRequest
            ErrorCodes.PAYLOAD_TOO_LARGE -> AppException.PayloadTooLarge
            ErrorCodes.UNSUPPORTED_MEDIA_TYPE -> AppException.UnsupportedMediaType

            // RESOURCE
            ErrorCodes.NOT_FOUND -> AppException.NotFound
            ErrorCodes.DUPLICATE_ENTRY -> AppException.DuplicateEntry
            ErrorCodes.CONFLICT -> AppException.Conflict
            ErrorCodes.RESOURCE_GONE -> AppException.ResourceGone

            // AUTH
            ErrorCodes.UNAUTHORIZED -> AppException.Unauthorized
            ErrorCodes.FORBIDDEN -> AppException.Forbidden
            ErrorCodes.INVALID_TOKEN -> AppException.InvalidToken
            ErrorCodes.TOKEN_EXPIRED -> AppException.TokenExpired
            ErrorCodes.SESSION_EXPIRED -> AppException.SessionExpired
            ErrorCodes.SESSION_REPLACED -> AppException.SessionReplaced
            ErrorCodes.TOKEN_MISSING -> AppException.TokenMissing
            ErrorCodes.OAUTH_STATE_INVALID -> AppException.OAuthStateInvalid
            ErrorCodes.GOOGLE_EMAIL_NOT_VERIFIED -> AppException.GoogleEmailNotVerified
            ErrorCodes.GOOGLE_ACCOUNT_CONFLICT -> AppException.GoogleAccountConflict
            ErrorCodes.GOOGLE_ACCOUNT_MISMATCH -> AppException.GoogleAccountMismatch
            ErrorCodes.GOOGLE_TOKEN_INVALID -> AppException.GoogleTokenInvalid
            ErrorCodes.TOKEN_REUSED -> AppException.TokenReused

            // PERMISSION
            ErrorCodes.PERMISSION_DENIED -> AppException.PermissionDenied
            ErrorCodes.ROLE_NOT_ALLOWED -> AppException.RoleNotAllowed

            // ACCOUNT
            ErrorCodes.ACCOUNT_NOT_VERIFIED -> AppException.AccountNotVerified
            ErrorCodes.ACCOUNT_LOCKED -> AppException.AccountLocked
            ErrorCodes.INVALID_CREDENTIALS -> AppException.InvalidCredentials
            ErrorCodes.OTP_INVALID -> AppException.OtpInvalid
            ErrorCodes.OTP_EXPIRED -> AppException.OtpExpired

            // BUSINESS
            ErrorCodes.BUSINESS_RULE_VIOLATION -> AppException.BusinessRuleViolation
            ErrorCodes.OPERATION_NOT_ALLOWED -> AppException.OperationNotAllowed
            ErrorCodes.INSUFFICIENT_BALANCE -> AppException.InsufficientBalance
            ErrorCodes.NO_SPEECH_DETECTED -> AppException.NoSpeechDetected
            ErrorCodes.UNREADABLE_AUDIO -> AppException.UnreadableAudio
            ErrorCodes.VOICE_ROOM_FULL -> AppException.VoiceRoomFull
            ErrorCodes.VOICE_ROOM_REMOVED -> AppException.VoiceRoomRemoved
            ErrorCodes.VOICE_ROOM_INVITE_INVALID -> AppException.VoiceRoomInviteInvalid

            // EXTERNAL
            ErrorCodes.EXTERNAL_SERVICE_ERROR -> AppException.ExternalService
            ErrorCodes.SERVICE_TIMEOUT -> AppException.ServiceTimeout

            else -> AppException.Unknow
        }
    }
}
