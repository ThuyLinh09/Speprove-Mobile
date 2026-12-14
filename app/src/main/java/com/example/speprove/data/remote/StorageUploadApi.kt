package com.example.speprove.data.remote

import okhttp3.RequestBody
import retrofit2.Response
import retrofit2.http.Body
import retrofit2.http.HeaderMap
import retrofit2.http.PUT
import retrofit2.http.Url

interface StorageUploadApi {
    @PUT
    suspend fun upload(
        @Url url: String,
        @HeaderMap headers: Map<String, String>,
        @Body file: RequestBody
    ): Response<Unit>
}
