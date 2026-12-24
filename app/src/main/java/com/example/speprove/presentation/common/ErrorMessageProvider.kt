package com.example.speprove.presentation.common

import com.example.speprove.R
import com.example.speprove.domain.exception.AppException
import com.example.speprove.domain.validation.ConfirmPasswordError
import com.example.speprove.domain.validation.ConfirmPasswordValidator
import com.example.speprove.domain.validation.EmailValidator
import com.example.speprove.domain.validation.PasswordError
import com.example.speprove.domain.validation.PasswordValidator

object ErrorMessageProvider {
    fun assessmentFailure(code: String?): Int = when (code) {
        "PROVIDER_TIMEOUT" -> R.string.assessment_failure_timeout
        "PROVIDER_RATE_LIMITED" -> R.string.assessment_failure_rate_limit
        "PROVIDER_UNAVAILABLE", "PROVIDER_AUTH_OR_QUOTA" -> R.string.assessment_failure_unavailable
        "PROVIDER_REJECTED" -> R.string.assessment_failure_rejected
        "OUTPUT_INVALID" -> R.string.assessment_failure_invalid
        "STAGE_TIMEOUT" -> R.string.assessment_failure_stage_timeout
        "JOB_LOST" -> R.string.assessment_failure_lost
        "INTERNAL" -> R.string.assessment_failure_internal
        else -> R.string.assessment_failure_unknown
    }

    fun emailError(normalizedEmail: String): Int? = when {
        normalizedEmail.isEmpty() -> R.string.login_email_required
        !EmailValidator.isValid(normalizedEmail) -> R.string.login_email_invalid
        else -> null
    }

    fun passwordError(value: String): Int? = when (PasswordValidator.validate(value)) {
        PasswordError.REQUIRED -> R.string.login_password_required
        PasswordError.INVALID_FORMAT -> R.string.account_password_rule
        PasswordError.TOO_MANY_BYTES -> R.string.account_password_bytes
        null -> null
    }

    fun confirmPasswordError(password: String, confirmPassword: String): Int? =
        when (ConfirmPasswordValidator.validate(password, confirmPassword)) {
            ConfirmPasswordError.REQUIRED -> R.string.confirm_password_required
            ConfirmPasswordError.MISMATCH -> R.string.password_mismatch
            null -> null
        }

    fun get(exception: AppException): Int {
        return when (exception) {
            // SYSTEM
            AppException.InternalServer -> R.string.error_internal_server
            AppException.MaintenanceMode -> R.string.error_maintenance_mode
            is AppException.TooManyRequests -> R.string.error_too_many_requests

            // REQUEST
            AppException.Validation -> R.string.error_validation
            AppException.BadRequest -> R.string.error_bad_request
            AppException.PayloadTooLarge -> R.string.error_payload_too_large
            AppException.UnsupportedMediaType -> R.string.error_unsupported_media_type

            // RESOURCE
            AppException.NotFound -> R.string.error_not_found
            AppException.DuplicateEntry -> R.string.error_duplicate_entry
            AppException.Conflict -> R.string.error_conflict
            AppException.ResourceGone -> R.string.error_resource_gone

            // AUTH
            AppException.Unauthorized -> R.string.error_unauthorized
            AppException.Forbidden -> R.string.error_forbidden
            AppException.InvalidToken -> R.string.error_invalid_token
            AppException.TokenExpired -> R.string.error_token_expired
            is AppException.RefreshFailed -> get(exception.reason)
            AppException.SessionExpired -> R.string.error_session_expired
            AppException.SessionRevoked -> R.string.error_session_revoked
            AppException.PasswordChanged -> R.string.account_password_sign_in
            AppException.SessionReplaced -> R.string.error_session_replaced
            AppException.TokenMissing -> R.string.error_token_missing
            AppException.OAuthStateInvalid -> R.string.error_oauth_state_invalid
            AppException.GoogleEmailNotVerified -> R.string.error_google_email_not_verified
            AppException.GoogleAccountConflict -> R.string.error_google_account_conflict
            AppException.GoogleAccountMismatch -> R.string.error_google_account_mismatch
            AppException.GoogleTokenInvalid -> R.string.error_google_token_invalid
            AppException.TokenReused -> R.string.error_token_reused

            // PERMISSION
            AppException.PermissionDenied -> R.string.error_permission_denied
            AppException.RoleNotAllowed -> R.string.error_role_not_allowed

            // ACCOUNT
            AppException.AccountNotVerified -> R.string.error_account_not_verified
            AppException.AccountLocked -> R.string.error_account_locked
            AppException.InvalidCredentials -> R.string.error_invalid_credentials
            AppException.InvalidCurrentPassword -> R.string.error_invalid_current_password
            AppException.PasswordAlreadySet -> R.string.account_password_already_set
            AppException.OtpInvalid -> R.string.error_otp_invalid
            AppException.OtpExpired -> R.string.error_otp_expired

            // BUSINESS
            AppException.BusinessRuleViolation -> R.string.error_business_rule_violation
            AppException.OperationNotAllowed -> R.string.error_operation_not_allowed
            AppException.InsufficientBalance -> R.string.error_insufficient_balance
            AppException.NoSpeechDetected -> R.string.error_no_speech_detected
            AppException.UnreadableAudio -> R.string.error_unreadable_audio
            AppException.VoiceRoomAlreadyActive -> R.string.voice_room_existing_title
            AppException.VoiceRoomFull -> R.string.voice_room_full
            AppException.VoiceRoomInviteInvalid -> R.string.voice_room_invite_invalid
            AppException.VoiceRoomRemoved -> R.string.voice_room_removed

            // EXTERNAL
            AppException.ExternalService -> R.string.error_external_service
            AppException.ServiceTimeout -> R.string.error_service_timeout
            AppException.NetworkUnavailable -> R.string.error_network_unavailable
            AppException.InvalidServerResponse -> R.string.error_invalid_server_response
            AppException.UploadFailed -> R.string.profile_upload_failed
            AppException.UploadRejected -> R.string.profile_image_rejected
            AppException.AudioUploadFailed -> R.string.audio_upload_failed
            AppException.AudioUploadRejected -> R.string.audio_upload_rejected

            // COMMON
            AppException.Unknow -> R.string.error_unknown
        }
    }
}
