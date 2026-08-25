package com.example.speprove.di

import android.app.Application
import android.content.Context
import android.content.SharedPreferences
import android.util.Log
import com.example.speprove.BuildConfig
import com.example.speprove.data.remote.ApiInterface
import com.example.speprove.data.remote.AuthInterceptor
import com.example.speprove.network.BASE_URL
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import okhttp3.OkHttpClient
import okhttp3.logging.HttpLoggingInterceptor
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory
import javax.inject.Named
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object NetworkModule {

    @Singleton
    @Provides
    @Named("base_url")
    fun getBaseUrl():String = BASE_URL

    @Singleton
    @Provides
    fun getRetrofitClient(
        @Named("base_url") baseUrl:String,
        client: OkHttpClient
    ): Retrofit = Retrofit.Builder()
        .baseUrl(BuildConfig.BASE_URL)
        .client(client)
        .addConverterFactory(GsonConverterFactory.create())
        .build()

    @Singleton
    @Provides
    fun getApiClient(
        retrofit: Retrofit
    ): ApiInterface = retrofit.create(ApiInterface::class.java)

    @Singleton
    @Provides
    fun getOkHttpClient(prefs: SharedPreferences): OkHttpClient{
        val logging = HttpLoggingInterceptor().apply {
            level = HttpLoggingInterceptor.Level.BODY
        }
        return OkHttpClient.Builder()
            .addInterceptor(AuthInterceptor(prefs))
            .addInterceptor(logging)
            .build()
    }

}