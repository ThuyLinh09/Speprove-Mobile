package com.example.speprove.domain.exception

sealed class AppException: Exception(){
    fun endsSession(): Boolean = this == SessionExpired || this == SessionReplaced ||
        this == SessionRevoked || this == PasswordChanged || this == TokenReused

    // System
    object InternalServer: AppException()
    object MaintenanceMode: AppException()
    class TooManyRequests(val retryAfterSeconds: Int? = null) : AppException()

    // Requests
    object Validation: AppException()
    object BadRequest: AppException()
    object PayloadTooLarge: AppException()
    object UploadFailed: AppException()
    object UploadRejected: AppException()
    object AudioUploadFailed: AppException()
    object AudioUploadRejected: AppException()
    object UnsupportedMediaType: AppException()

    // Resource
    object NotFound: AppException()
    object DuplicateEntry: AppException()
    object Conflict: AppException()
    object ResourceGone: AppException()

    // Auth
    object Unauthorized: AppException()
    object Forbidden: AppException()
    object InvalidToken: AppException()
    object TokenExpired: AppException()
    class RefreshFailed(val reason: AppException) : AppException()
    object SessionExpired: AppException()
    object SessionReplaced: AppException()
    object SessionRevoked: AppException()
    object PasswordChanged: AppException()
    object TokenMissing: AppException()
    object OAuthStateInvalid: AppException()
    object GoogleEmailNotVerified: AppException()
    object GoogleAccountConflict: AppException()
    object GoogleAccountMismatch: AppException()
    object GoogleTokenInvalid: AppException()
    object TokenReused: AppException()

    // Permission
    object PermissionDenied: AppException()
    object RoleNotAllowed: AppException()

    // Account
    object AccountNotVerified: AppException()
    object AccountLocked: AppException()
    object InvalidCredentials: AppException()
    object InvalidCurrentPassword: AppException()
    object PasswordAlreadySet: AppException()
    object OtpInvalid: AppException()
    object OtpExpired: AppException()

    // Business
    object BusinessRuleViolation: AppException()
    object OperationNotAllowed: AppException()
    object InsufficientBalance: AppException()
    sealed class RecordingRejected : AppException()
    object NoSpeechDetected : RecordingRejected()
    object UnreadableAudio : RecordingRejected()
    object VoiceRoomAlreadyActive: AppException()
    object VoiceRoomFull: AppException()
    object VoiceRoomInviteInvalid: AppException()
    object VoiceRoomRemoved: AppException()

    // External
    object ExternalService: AppException()
    object ServiceTimeout: AppException()
    object NetworkUnavailable: AppException()
    object InvalidServerResponse: AppException()

    // Common
    object Unknow: AppException()

}
