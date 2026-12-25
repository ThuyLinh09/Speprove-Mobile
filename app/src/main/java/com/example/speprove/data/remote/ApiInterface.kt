package com.example.speprove.data.remote

import com.example.speprove.data.remote.dto.ApiResponse
import com.example.speprove.data.remote.dto.account.AccountIdentityResponse
import com.example.speprove.data.remote.dto.account.AccountResponse
import com.example.speprove.data.remote.dto.account.IntroductionResponse
import com.example.speprove.data.remote.dto.credit.CreditLogResponse
import com.example.speprove.data.remote.dto.credit.PricingRuleResponse
import com.example.speprove.data.remote.dto.notification.NotificationResponse
import com.example.speprove.data.remote.dto.notification.RegisterNotificationDevice
import com.example.speprove.data.remote.dto.notification.RemoveNotificationDevice
import com.example.speprove.data.remote.dto.notification.UnreadCountResponse
import com.example.speprove.data.remote.dto.payment.CreditPackageResponse
import com.example.speprove.data.remote.dto.payment.CreatePaymentRequest
import com.example.speprove.data.remote.dto.payment.PaymentResponse
import com.example.speprove.data.remote.dto.attempt.AttemptResponse
import com.example.speprove.data.remote.dto.attempt.LeaderboardEntryResponse
import com.example.speprove.data.remote.dto.voiceRoom.InviteCodeResponse
import com.example.speprove.domain.params.auth.ForgotPasswordParams
import com.example.speprove.domain.params.auth.LoginParams
import com.example.speprove.data.remote.dto.auth.SocketTicketResponse
import com.example.speprove.data.remote.dto.auth.TokenResponse
import com.example.speprove.data.remote.dto.auth.RefreshTokenRequest
import com.example.speprove.domain.params.auth.GoogleLoginParams
import com.example.speprove.domain.params.auth.RegisterParams
import com.example.speprove.domain.params.auth.ResendOtpParams
import com.example.speprove.data.remote.dto.auth.OtpDeliveryResponse
import com.example.speprove.domain.params.auth.ResetPasswordParams
import com.example.speprove.data.remote.dto.auth.VerifyForgotPasswordResponse
import com.example.speprove.domain.params.auth.VerifyParams
import com.example.speprove.data.remote.dto.question.AudioUrlResponse
import com.example.speprove.domain.params.attempt.CreateAttemptParams
import com.example.speprove.domain.params.attempt.ShareAttemptParams
import com.example.speprove.domain.params.auth.ChangePasswordParams
import com.example.speprove.domain.params.auth.SetPasswordParams
import com.example.speprove.data.remote.dto.file.InitUploadRequest
import com.example.speprove.data.remote.dto.file.InitUploadResponse
import com.example.speprove.data.remote.dto.file.UploadFileResponse
import com.example.speprove.data.remote.dto.forecast.ForecastResponse
import com.example.speprove.data.remote.dto.forecast.ForecastTopicResponse
import com.example.speprove.domain.params.mockTest.CreateNewSessionParams
import com.example.speprove.data.remote.dto.mockTest.SpeakingSessionQuestionResponse
import com.example.speprove.data.remote.dto.question.QuestionResponse
import com.example.speprove.data.remote.dto.question.VocabularySuggestionResponse
import com.example.speprove.data.remote.dto.mockTest.SpeakingSessionResponse
import com.example.speprove.domain.params.voice.UpdateSelectedVoiceParams
import com.example.speprove.data.remote.dto.voice.VoiceResponse

import com.example.speprove.data.remote.dto.voiceRoom.CreateVoiceRoomResponse
import com.example.speprove.data.remote.dto.voiceRoom.JoinVoiceRoomResponse
import com.example.speprove.data.remote.dto.voiceRoom.PinnedQuestionResponse
import com.example.speprove.data.remote.dto.voiceRoom.VoiceRoomResponse
import com.example.speprove.domain.params.voiceRoom.CreateVoiceRoomParams
import com.example.speprove.domain.params.voiceRoom.JoinVoiceRoomParams
import com.example.speprove.domain.params.voiceRoom.PinVoiceRoomQuestionParams
import com.example.speprove.domain.params.voiceRoom.VoiceRoomParticipantParams
import com.example.speprove.domain.params.voiceRoom.UpdateVoiceRoomParams

import com.example.speprove.data.remote.dto.learningPath.LearningPathResponse
import com.example.speprove.data.remote.dto.learningPath.LearningProgressResponse
import com.example.speprove.data.remote.dto.learningPath.LevelTestResponse
import com.example.speprove.data.remote.dto.learningPath.PaceOptionResponse
import com.example.speprove.data.remote.dto.learningPath.PathHistoryWeekResponse

import okhttp3.RequestBody
import retrofit2.Response
import retrofit2.http.Body
import retrofit2.http.DELETE
import retrofit2.http.PATCH
import retrofit2.http.GET
import retrofit2.http.HTTP
import retrofit2.http.Header
import retrofit2.http.POST
import retrofit2.http.PUT
import retrofit2.http.Path
import retrofit2.http.Query
import retrofit2.http.QueryMap
import retrofit2.http.Tag

interface ApiInterface {

    // Auth
    @POST(SOCKET_TICKET)
    suspend fun generateSocketTicket(): Response<ApiResponse<SocketTicketResponse>>

    @POST(LOGIN)
    suspend fun login(
        @Body params: LoginParams
    ): Response<ApiResponse<TokenResponse>>

    @POST(GOOGLE_MOBILE_LOGIN)
    suspend fun loginWithGoogle(
        @Body params: GoogleLoginParams
    ): Response<ApiResponse<TokenResponse>>

    @POST(LOGOUT)
    suspend fun logout(
        @Body request: RefreshTokenRequest
    ): Response<ApiResponse<Unit>>

    @POST(REGISTER)
    suspend fun register(
        @Body params: RegisterParams
    ): Response<ApiResponse<OtpDeliveryResponse>>

    @POST(RESEND_OTP)
    suspend fun resendOtp(
        @Body params: ResendOtpParams
    ): Response<ApiResponse<OtpDeliveryResponse>>

    @POST(VERIFY_REGISTER)
    suspend fun verifyRegister(
        @Body params: VerifyParams
    ): Response<ApiResponse<Unit>>

    @POST(FORGOT_PASSWORD)
    suspend fun forgotPassword(
        @Body params: ForgotPasswordParams
    ): Response<ApiResponse<OtpDeliveryResponse>>

    @POST(VERIFY_FORGOT_PASSWORD)
    suspend fun verifyForgotPassword(
        @Body params: VerifyParams
    ): Response<ApiResponse<VerifyForgotPasswordResponse>>

    @POST(RESET_PASSWORD)
    suspend fun resetPassword(
        @Body params: ResetPasswordParams
    ): Response<ApiResponse<Unit>>

    @PUT(CHANGE_PASSWORD)
    suspend fun changePassword(
        @Body params: ChangePasswordParams,
        @Tag auth: PasswordAuthAttempt
    ): Response<ApiResponse<Unit>>

    @PUT(SET_PASSWORD)
    suspend fun setPassword(
        @Body params: SetPasswordParams,
        @Tag auth: PasswordAuthAttempt
    ): Response<ApiResponse<Unit>>

    // Account
    @GET(GET_MY_ACCOUNT)
    suspend fun getMyAccount(
    ): Response<ApiResponse<AccountResponse>>

    @GET(GET_MY_ACCOUNT)
    suspend fun getMyAccountIdentity(): Response<ApiResponse<AccountIdentityResponse>>

    @PUT(UPDATE_PROFILE)
    suspend fun updateProfile(
        @Body body: RequestBody
    ): Response<ApiResponse<AccountResponse>>

    // Forecast
    @GET(FORECAST)
    suspend fun getListForecast(
        @QueryMap query: Map<String, String>
    ): Response<ApiResponse<List<ForecastResponse>>>

    @GET(FORECAST_TOPIC)
    suspend fun getListForecastTopic(
        @Query("forecastId") forecastId: String,
        @QueryMap query: Map<String, String>
    ): Response<ApiResponse<List<ForecastTopicResponse>>>

    @GET(FORECAST_QUESTION)
    suspend fun getForecastQuestions(
        @QueryMap query: Map<String, String>
    ): Response<ApiResponse<List<QuestionResponse>>>

    @GET("$FORECAST_QUESTION/{id}")
    suspend fun getPracticeQuestionDetail(
        @Path("id") id: String
    ): Response<ApiResponse<QuestionResponse>>

    @GET(AUDIO_URL)
    suspend fun getUrlAudio(
        @Path("questionId") questionId: String,
        @Query("voiceId") voiceId: String
    ): Response<ApiResponse<AudioUrlResponse>>

    @POST(ATTEMPT)
    suspend fun createAttempt(
        @Header("Idempotency-Key") idempotencyKey: String,
        @Body params: CreateAttemptParams
    ): Response<ApiResponse<AttemptResponse>>

    @GET(ATTEMPT)
    suspend fun getListAttempt(
        @Query("questionId") questionId: String,
        @Query("page") page: Int,
        @Query("limit") limit: Int,
    ): Response<ApiResponse<List<AttemptResponse>>>

    @GET(ATTEMPT_LEADERBOARD)
    suspend fun getLeaderboard(
        @Query("questionId") questionId: String,
        @Query("band") band: Int
    ): Response<ApiResponse<List<LeaderboardEntryResponse>>>

    @PUT(ATTEMPT_SHARE)
    suspend fun shareAttempt(
        @Path("id") id: String,
        @Body params: ShareAttemptParams
    ): Response<ApiResponse<AttemptResponse>>

    @GET("$ATTEMPT/{id}")
    suspend fun getAttemptDetail(
        @Path("id") id: String,
    ): Response<ApiResponse<AttemptResponse>>

    @GET(ATTEMPT_WORD_AUDIO)
    suspend fun getWordAudio(
        @Path("id") id: String,
        @Query("wordIndex") wordIndex: Int,
        @Query("voiceId") voiceId: String
    ): Response<ApiResponse<AudioUrlResponse>>



    // Suggestion
    @GET(SUGGESTION)
    suspend fun getVocabularySuggestion(
        @Query("questionId") questionId: String,
        @Query("page") page: Int,
        @Query("limit") limit: Int
    ): Response<ApiResponse<List<VocabularySuggestionResponse>>>

    @GET(SUGGESTION_AUDIO)
    suspend fun getSuggestionAudio(
        @Path("suggestionId") suggestionId: String,
        @Query("voiceId") voiceId: String
    ): Response<ApiResponse<AudioUrlResponse>>


    // File
    @POST(INIT_UPLOAD)
    suspend fun initUpload(@Body request: InitUploadRequest): Response<ApiResponse<InitUploadResponse>>

    @POST(COMPLETE_UPLOAD)
    suspend fun completeUpload(@Path("id") fileId: String): Response<ApiResponse<UploadFileResponse>>

    //Voice

    @GET(VOICE)
    suspend fun getListVoice(): Response<ApiResponse<List<VoiceResponse>>>

    @GET(DEFAULT_VOICE)
    suspend fun getDefaultVoice(): Response<ApiResponse<VoiceResponse>>

    @GET(VOICE_SAMPLE)
    suspend fun getVoiceSample(@Path("id") voiceId: String): Response<ApiResponse<AudioUrlResponse>>

    @PUT(SELECT_VOICE)
    suspend fun updateSelectedVoice(
        @Body params: UpdateSelectedVoiceParams
    ): Response<ApiResponse<Unit>>

    // Mock Test
    @POST(MOCK_TEST)
    suspend fun createNewSession(
        @Body params: CreateNewSessionParams
    ): Response<ApiResponse<SpeakingSessionResponse>>

    @GET(MOCK_TEST_ACTIVE)
    suspend fun getActiveSpeakingSession(): Response<ApiResponse<SpeakingSessionResponse>>

    @GET(MOCK_TEST_QUESTION)
    suspend fun getCurrentQuestion(
        @Path("id") id: String
    ): Response<ApiResponse<SpeakingSessionQuestionResponse>>

    @GET(MOCK_TEST)
    suspend fun getSpeakingSessions(
        @QueryMap pagination: Map<String, String>
    ): Response<ApiResponse<List<SpeakingSessionResponse>>>

    @GET(MOCK_TEST_DETAILS)
    suspend fun getSpeakingSession(
        @Path("id") id: String
    ): Response<ApiResponse<SpeakingSessionResponse>>

    // Learning path
    @GET(LEARNING_PATH)
    suspend fun getLearningPath(): Response<ApiResponse<LearningPathResponse>>

    @PUT(LEARNING_GOAL)
    suspend fun saveLearningGoal(@Body body: RequestBody): Response<ApiResponse<LearningPathResponse>>

    @GET(LEARNING_PACE_OPTIONS)
    suspend fun getPaceOptions(
        @Query("from") speakingBand: Double?,
        @Query("target") targetBand: Double
    ): Response<ApiResponse<List<PaceOptionResponse>>>

    @POST(LEARNING_LEVEL_TEST)
    suspend fun startLevelTest(): Response<ApiResponse<LevelTestResponse>>

    @PUT(LEARNING_TASK_COMPLETE)
    suspend fun completePathTask(@Path("id") taskId: String): Response<ApiResponse<LearningPathResponse>>

    @GET(LEARNING_PROGRESS)
    suspend fun getLearningProgress(): Response<ApiResponse<LearningProgressResponse>>

    @GET(LEARNING_WEEKS)
    suspend fun getLearningWeeks(
        @QueryMap pagination: Map<String, String>
    ): Response<ApiResponse<List<PathHistoryWeekResponse>>>

    @GET(NOTIFICATION)
    suspend fun getNotifications(
        @QueryMap pagination: Map<String, String>,
        @Query("unreadOnly") unreadOnly: Boolean?
    ): Response<ApiResponse<List<NotificationResponse>>>

    @GET(NOTIFICATION_UNREAD_COUNT)
    suspend fun getUnreadNotificationCount(): Response<ApiResponse<UnreadCountResponse>>

    @POST(NOTIFICATION_DEVICE)
    suspend fun registerNotificationDevice(
        @Body device: RegisterNotificationDevice,
        @Tag session: RequestSession
    ): Response<ApiResponse<Unit>>

    @HTTP(method = "DELETE", path = NOTIFICATION_DEVICE, hasBody = true)
    suspend fun removeNotificationDevice(
        @Body device: RemoveNotificationDevice,
        @Tag session: RequestSession
    ): Response<ApiResponse<Unit>>

    @PATCH(NOTIFICATION_READ)
    suspend fun markNotificationRead(@Path("id") id: String): Response<ApiResponse<NotificationResponse>>

    @PATCH(NOTIFICATION_READ_ALL)
    suspend fun markAllNotificationsRead(): Response<ApiResponse<Unit>>

    // Credit
    @GET(PRICING)
    suspend fun getPricing(): Response<ApiResponse<List<PricingRuleResponse>>>

    @GET(CREDIT_LOG)
    suspend fun getCreditLogs(
        @QueryMap pagination: Map<String, String>,
        @Query("refType") refType: String? = null
    ): Response<ApiResponse<List<CreditLogResponse>>>

    @GET(CREDIT_PACKAGE)
    suspend fun getCreditPackages(): Response<ApiResponse<List<CreditPackageResponse>>>

    @POST(PAYMENT)
    suspend fun createPayment(@Body request: CreatePaymentRequest): Response<ApiResponse<PaymentResponse>>

    @GET("$PAYMENT/{id}")
    suspend fun getPayment(@Path("id") id: String): Response<ApiResponse<PaymentResponse>>

    // Voice room
    @GET(VOICE_ROOM)
    suspend fun getActiveVoiceRooms(
        @QueryMap query: Map<String, String>
    ): Response<ApiResponse<List<VoiceRoomResponse>>>

    @GET(VOICE_ROOM_DETAILS)
    suspend fun getVoiceRoom(@Path("id") id: String): Response<ApiResponse<VoiceRoomResponse>>

    @POST(VOICE_ROOM)
    suspend fun createVoiceRoom(
        @Body params: CreateVoiceRoomParams
    ): Response<ApiResponse<CreateVoiceRoomResponse>>

    @PATCH(VOICE_ROOM_DETAILS)
    suspend fun updateVoiceRoom(
        @Path("id") id: String,
        @Body params: UpdateVoiceRoomParams
    ): Response<ApiResponse<VoiceRoomResponse>>

    @POST(VOICE_ROOM_JOIN)
    suspend fun joinVoiceRoom(
        @Path("id") id: String,
        @Body params: JoinVoiceRoomParams
    ): Response<ApiResponse<JoinVoiceRoomResponse>>

    @GET(VOICE_ROOM_PARTICIPANT)
    suspend fun getVoiceRoomIntroduction(
        @Path("id") id: String,
        @Path("userId") userId: String
    ): Response<ApiResponse<IntroductionResponse>>

    @POST(VOICE_ROOM_INVITE_CODE)
    suspend fun renewVoiceRoomInvite(@Path("id") id: String): Response<ApiResponse<InviteCodeResponse>>

    @POST(VOICE_ROOM_LEAVE)
    suspend fun leaveVoiceRoom(@Path("id") id: String): Response<ApiResponse<Unit>>

    @DELETE(VOICE_ROOM_DETAILS)
    suspend fun closeVoiceRoom(@Path("id") id: String): Response<ApiResponse<Unit>>

    @POST(VOICE_ROOM_TRANSFER_HOST)
    suspend fun transferVoiceRoomHost(@Path("id") id: String,
        @Body params: VoiceRoomParticipantParams): Response<ApiResponse<VoiceRoomResponse>>

    @POST(VOICE_ROOM_MUTE_PARTICIPANT)
    suspend fun muteVoiceRoomParticipant(@Path("id") id: String,
        @Body params: VoiceRoomParticipantParams): Response<ApiResponse<Unit>>

    @POST(VOICE_ROOM_UNMUTE_PARTICIPANT)
    suspend fun unmuteVoiceRoomParticipant(@Path("id") id: String,
        @Body params: VoiceRoomParticipantParams): Response<ApiResponse<Unit>>

    @POST(VOICE_ROOM_KICK_PARTICIPANT)
    suspend fun kickVoiceRoomParticipant(@Path("id") id: String,
        @Body params: VoiceRoomParticipantParams): Response<ApiResponse<Unit>>

    @PUT(VOICE_ROOM_PIN_QUESTION)
    suspend fun pinVoiceRoomQuestion(
        @Path("id") id: String,
        @Body params: PinVoiceRoomQuestionParams
    ): Response<ApiResponse<PinnedQuestionResponse>>

    @DELETE(VOICE_ROOM_PIN_QUESTION)
    suspend fun unpinVoiceRoomQuestion(@Path("id") id: String): Response<ApiResponse<Unit>>
}
