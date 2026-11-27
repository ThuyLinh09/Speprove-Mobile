package com.example.speprove.data.remote

import com.example.speprove.domain.api.ApiResponse
import com.example.speprove.domain.api.account.AccountResponse
import com.example.speprove.domain.api.credit.CreditLogPageResponse
import com.example.speprove.domain.api.payment.CreditPackageResponse
import com.example.speprove.domain.api.payment.CreatePaymentRequest
import com.example.speprove.domain.api.payment.PaymentResponse
import com.example.speprove.domain.api.account.UpdateProfileRequest
import com.example.speprove.domain.api.attempt.AttemptResponse
import com.example.speprove.domain.api.auth.ForgotPasswordRequest
import com.example.speprove.domain.api.auth.LoginRequest
import com.example.speprove.domain.api.auth.LoginResponse
import com.example.speprove.domain.api.auth.GoogleLoginRequest
import com.example.speprove.domain.api.auth.RegisterRequest
import com.example.speprove.domain.api.auth.ResetPasswordRequest
import com.example.speprove.domain.api.auth.VerifyForgotPasswordResponse
import com.example.speprove.domain.api.auth.VerifyRequest
import com.example.speprove.domain.api.file.UploadAudioResponse
import com.example.speprove.domain.api.question.AudioUrlResponse
import com.example.speprove.domain.api.attempt.CreateAttemptRequest
import com.example.speprove.domain.api.auth.ChangePasswordRequest
import com.example.speprove.domain.api.auth.SetPasswordRequest
import com.example.speprove.domain.api.file.UploadFileResponse
import com.example.speprove.domain.api.forecast.ForecastResponse
import com.example.speprove.domain.api.forecast.ForecastTopicResponse
import com.example.speprove.domain.api.mockTest.CreateNewSessionRequest
import com.example.speprove.domain.api.mockTest.SpeakingSessionQuestionResponse
import com.example.speprove.domain.api.question.QuestionResponse
import com.example.speprove.domain.api.question.VocabularySuggestionResponse
import com.example.speprove.network.ATTEMPT
import com.example.speprove.network.ATTEMPT_WORD_AUDIO
import com.example.speprove.network.AUDIO_URL
import com.example.speprove.network.FORECAST
import com.example.speprove.network.FORECAST_TOPIC
import com.example.speprove.network.FORGOT_PASSWORD
import com.example.speprove.network.LOGIN
import com.example.speprove.network.FORECAST_QUESTION
import com.example.speprove.network.REGISTER
import com.example.speprove.network.RESET_PASSWORD
import com.example.speprove.network.SUGGESTION
import com.example.speprove.network.SUGGESTION_AUDIO
import com.example.speprove.network.UPLOAD_AUDIO
import com.example.speprove.network.VERIFY_FORGOT_PASSWORD
import com.example.speprove.network.VERIFY_REGISTER
import com.example.speprove.domain.api.mockTest.SpeakingSessionResponse
import com.example.speprove.domain.api.voice.UpdateSelectedVoiceRequest
import com.example.speprove.domain.api.voice.VoiceResponse
import com.example.speprove.network.CHANGE_PASSWORD
import com.example.speprove.network.CREDIT_LOG
import com.example.speprove.network.CREDIT_PACKAGE
import com.example.speprove.network.PAYMENT
import com.example.speprove.network.GET_MY_ACCOUNT
import com.example.speprove.network.LOGOUT
import com.example.speprove.network.SELECT_VOICE
import com.example.speprove.network.SET_PASSWORD
import com.example.speprove.network.SPEAKING_SESSION
import com.example.speprove.network.SPEAKING_SESSION_QUESTION
import com.example.speprove.network.SPEAKING_SESSION_DETAILS
import com.example.speprove.network.SPEAKING_SESSION_RETRY
import com.example.speprove.network.UPDATE_PROFILE
import com.example.speprove.network.UPLOAD_FILE
import com.example.speprove.network.VOICE

import okhttp3.MultipartBody
import okhttp3.RequestBody
import retrofit2.Response
import retrofit2.http.Body
import com.example.speprove.network.GOOGLE_MOBILE_LOGIN
import retrofit2.http.GET
import retrofit2.http.Multipart
import retrofit2.http.POST
import retrofit2.http.PUT
import retrofit2.http.Part
import retrofit2.http.Path
import retrofit2.http.Query
import retrofit2.http.QueryMap

interface ApiInterface {

    // Auth
    @POST(LOGIN)
    suspend fun login(
        @Body request: LoginRequest
    ): Response<ApiResponse<LoginResponse>>

    @POST(GOOGLE_MOBILE_LOGIN)
    suspend fun loginWithGoogle(
        @Body request: GoogleLoginRequest
    ): Response<ApiResponse<LoginResponse>>

    @POST(LOGOUT)
    suspend fun logout(
    ): Response<ApiResponse<Unit>>

    @POST(REGISTER)
    suspend fun register(
        @Body request: RegisterRequest
    ): Response<ApiResponse<Unit>>

    @POST(VERIFY_REGISTER)
    suspend fun verifyRegister(
        @Body request: VerifyRequest
    ): Response<ApiResponse<Unit>>

    @POST(FORGOT_PASSWORD)
    suspend fun forgotPassword(
        @Body request: ForgotPasswordRequest
    ): Response<ApiResponse<Unit>>

    @POST(VERIFY_FORGOT_PASSWORD)
    suspend fun verifyForgotPassword(
        @Body request: VerifyRequest
    ): Response<ApiResponse<VerifyForgotPasswordResponse>>

    @POST(RESET_PASSWORD)
    suspend fun resetPassword(
        @Body resetPasswordRequest: ResetPasswordRequest
    ): Response<ApiResponse<Unit>>

    @PUT(CHANGE_PASSWORD)
    suspend fun changePassword(
        @Body changePasswordRequest: ChangePasswordRequest
    ): Response<ApiResponse<Unit>>

    @PUT(SET_PASSWORD)
    suspend fun setPassword(
        @Body setPasswordRequest: SetPasswordRequest
    ): Response<ApiResponse<Unit>>

    // Account
    @GET(GET_MY_ACCOUNT)
    suspend fun getMyAccount(
    ): Response<ApiResponse<AccountResponse>>
    @PUT(UPDATE_PROFILE)
    suspend fun updateProfile(
        @Body updateProfileRequest: UpdateProfileRequest
    ): Response<ApiResponse<AccountResponse>>

    // Forecast
    @GET(FORECAST)
    suspend fun getListForecast(): Response<ApiResponse<List<ForecastResponse>>>

    @GET(FORECAST_TOPIC)
    suspend fun getListForecastTopic(
        @Query("forecastId") forecastId: String
    ): Response<ApiResponse<List<ForecastTopicResponse>>>

    @GET(FORECAST_QUESTION)
    suspend fun getListPart1Question(
        @Query("forecastId") forecastId: String,
        @Query("forecastTopicId") part1TopicId: String,
        @Query("part") part: Int
    ): Response<ApiResponse<List<QuestionResponse>>>

    @GET(FORECAST_QUESTION)
    suspend fun getListPart2Question(
        @Query("forecastId") forecastId: String,
        @Query("category") part2Category: String,
        @Query("part") part: String
    ): Response<ApiResponse<List<QuestionResponse>>>

    @GET(AUDIO_URL)
    suspend fun getUrlAudio(
        @Path("questionId") questionId: String,
        @Query("voiceId") voiceId: String
    ): Response<ApiResponse<AudioUrlResponse>>

    @POST(ATTEMPT)
    suspend fun createAttempt(
        @Body createAttemptRequest: CreateAttemptRequest
    ): Response<ApiResponse<AttemptResponse>>

    @GET(ATTEMPT)
    suspend fun getListAttempt(
        @Query("forecastQuestionId") forecastQuestionId: String,
    ): Response<ApiResponse<List<AttemptResponse>>>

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
        @Query("questionId") questionId: String
    ): Response<ApiResponse<List<VocabularySuggestionResponse>>>

    @GET(SUGGESTION_AUDIO)
    suspend fun getSuggestionAudio(
        @Path("suggestionId") suggestionId: String,
        @Query("voiceId") voiceId: String
    ): Response<ApiResponse<AudioUrlResponse>>


    // File
    @Multipart
    @POST(UPLOAD_AUDIO)
    suspend fun uploadAudio(
        @Part audio: MultipartBody.Part,
        @Part("purpose") purpose: RequestBody
    ): Response<ApiResponse<UploadAudioResponse>>

    @Multipart
    @POST(UPLOAD_FILE)
    suspend fun uploadImage(
        @Part image: MultipartBody.Part,
        @Part("purpose") purpose: RequestBody
    ): Response<ApiResponse<UploadFileResponse>>

    //Voice

    @GET(VOICE)
    suspend fun getListVoice(): Response<ApiResponse<List<VoiceResponse>>>

    @PUT(SELECT_VOICE)
    suspend fun updateSelectedVoice(
        @Body request: UpdateSelectedVoiceRequest
    ): Response<ApiResponse<Unit>>

    // Mock Test
    @POST(SPEAKING_SESSION)
    suspend fun createNewSession(
        @Body createNewSessionRequest: CreateNewSessionRequest
    ): Response<ApiResponse<SpeakingSessionResponse>>

    @GET(SPEAKING_SESSION_QUESTION)
    suspend fun getCurrentQuestion(
        @Path("id") id: String
    ): Response<ApiResponse<SpeakingSessionQuestionResponse>>

    @GET(SPEAKING_SESSION)
    suspend fun getSpeakingSessions(
        @QueryMap pagination: Map<String, String>
    ): Response<ApiResponse<List<SpeakingSessionResponse>>>

    @GET(SPEAKING_SESSION_DETAILS)
    suspend fun getSpeakingSession(
        @Path("id") id: String
    ): Response<ApiResponse<SpeakingSessionResponse>>

    @POST(SPEAKING_SESSION_RETRY)
    suspend fun retrySpeakingSession(
        @Path("id") id: String
    ): Response<ApiResponse<SpeakingSessionResponse>>

    // Credit
    @GET(CREDIT_LOG)
    suspend fun getCreditLogs(
        @QueryMap pagination: Map<String, String>,
        @Query("refType") refType: String? = null
    ): Response<ApiResponse<CreditLogPageResponse>>

    @GET(CREDIT_PACKAGE)
    suspend fun getCreditPackages(): Response<ApiResponse<List<CreditPackageResponse>>>

    @POST(PAYMENT)
    suspend fun createPayment(@Body request: CreatePaymentRequest): Response<ApiResponse<PaymentResponse>>

    @GET("$PAYMENT/{id}")
    suspend fun getPayment(@Path("id") id: String): Response<ApiResponse<PaymentResponse>>
}
