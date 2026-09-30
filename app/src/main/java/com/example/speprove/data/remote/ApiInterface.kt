package com.example.speprove.data.remote

import com.example.speprove.domain.api.ApiResponse
import com.example.speprove.domain.api.attempt.AttemptResponse
import com.example.speprove.domain.api.auth.ForgotPasswordRequest
import com.example.speprove.domain.api.auth.LoginRequest
import com.example.speprove.domain.api.auth.LoginResponse
import com.example.speprove.domain.api.auth.RegisterRequest
import com.example.speprove.domain.api.auth.ResetPasswordRequest
import com.example.speprove.domain.api.auth.VerifyForgotPasswordResponse
import com.example.speprove.domain.api.auth.VerifyRequest
import com.example.speprove.domain.api.file.UploadAudioResponse
import com.example.speprove.domain.api.question.AudioUrlResponse
import com.example.speprove.domain.api.attempt.CreateAttemptRequest
import com.example.speprove.domain.api.forecast.ForecastResponse
import com.example.speprove.domain.api.forecast.ForecastTopicResponse
import com.example.speprove.domain.api.question.QuestionResponse
import com.example.speprove.domain.api.question.VocabularySuggestionResponse
import com.example.speprove.domain.models.AllQuotesDC
import com.example.speprove.domain.models.Quote
import com.example.speprove.network.ALL_QUOTES
import com.example.speprove.network.ATTEMPT
import com.example.speprove.network.ATTEMPT_WORD_AUDIO
import com.example.speprove.network.AUDIO_URL
import com.example.speprove.network.FORECAST
import com.example.speprove.network.FORECAST_TOPIC
import com.example.speprove.network.FORGOT_PASSWORD
import com.example.speprove.network.GET_SINGLE_QUOTE
import com.example.speprove.network.LOGIN
import com.example.speprove.network.FORECAST_QUESTION
import com.example.speprove.network.RANDOM_QUOTE
import com.example.speprove.network.REGISTER
import com.example.speprove.network.RESET_PASSWORD
import com.example.speprove.network.SUGGESTION
import com.example.speprove.network.SUGGESTION_AUDIO
import com.example.speprove.network.UPLOAD_AUDIO
import com.example.speprove.network.VERIFY_FORGOT_PASSWORD
import com.example.speprove.network.VERIFY_REGISTER
import okhttp3.MultipartBody
import okhttp3.RequestBody
import retrofit2.Response
import retrofit2.http.Body
import retrofit2.http.GET
import retrofit2.http.Multipart
import retrofit2.http.POST
import retrofit2.http.Part
import retrofit2.http.Path
import retrofit2.http.Query

interface ApiInterface {
    @GET(ALL_QUOTES)
    suspend fun getAllQuotes(): Response<AllQuotesDC>

    @GET(RANDOM_QUOTE)
    suspend fun getRandomQuote(): Response<Quote>

    @GET(GET_SINGLE_QUOTE)
    suspend fun getSingleQuotes(
        @Path("id") id: String
    ): Response<Quote>


    // Auth

    @POST(LOGIN)
    suspend fun login(
        @Body request: LoginRequest
    ): Response<ApiResponse<LoginResponse>>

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


    // Forecast
    @GET(FORECAST)
    suspend fun getListForecast(): Response<ApiResponse<List<ForecastResponse>>>

    @GET(FORECAST_TOPIC)
    suspend fun getListForecastTopic(
        @Query("forecastId") forecastId: String
    ): Response<ApiResponse<List<ForecastTopicResponse>>>

    @GET(FORECAST_QUESTION)
    suspend fun getListQuestion(
        @Query("forecastId") forecastId: String,
        @Query("forecastTopicId") forecastTopicId: String,
        @Query("part") part: Int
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
}