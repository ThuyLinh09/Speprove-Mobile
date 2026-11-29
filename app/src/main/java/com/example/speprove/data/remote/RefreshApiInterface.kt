package com.example.speprove.data.remote

import com.example.speprove.data.remote.dto.ApiResponse
import com.example.speprove.data.remote.dto.auth.RefreshTokenRequest
import com.example.speprove.data.remote.dto.auth.RefreshTokenResponse
import retrofit2.Response
import retrofit2.http.Body
import retrofit2.http.POST

interface RefreshApiInterface {
    @POST(REFRESH_TOKEN)
    suspend fun refreshToken(
        @Body request: RefreshTokenRequest
    ): Response<ApiResponse<RefreshTokenResponse>>
}
