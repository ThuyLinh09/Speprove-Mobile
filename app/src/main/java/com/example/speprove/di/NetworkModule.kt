package com.example.speprove.di

import com.example.speprove.BuildConfig
import com.example.speprove.data.local.TokenStorage
import com.example.speprove.data.remote.ApiInterface
import com.example.speprove.data.remote.AuthInterceptor
import com.example.speprove.data.remote.RefreshApiInterface
import com.example.speprove.data.remote.StorageUploadApi
import com.example.speprove.data.remote.TokenAuthenticator
import com.example.speprove.data.remote.BASE_URL
import com.example.speprove.data.remote.CHANGE_PASSWORD
import com.example.speprove.data.remote.LOGOUT
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import okhttp3.OkHttpClient
import okhttp3.logging.HttpLoggingInterceptor
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory
import java.util.concurrent.TimeUnit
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
        @Named("main_client") client: OkHttpClient
    ): Retrofit = Retrofit.Builder()
        .baseUrl(BuildConfig.BASE_URL)
        .client(client)
        .addConverterFactory(GsonConverterFactory.create())
        .build()

    @Singleton
    @Provides
    @Named("refresh_retrofit")
    fun getRefreshRetrofit(
        @Named("base_url") baseUrl: String,
        @Named("refresh_client") client: OkHttpClient
    ): Retrofit {
        return Retrofit.Builder()
            .baseUrl(BuildConfig.BASE_URL)
            .client(client)
            .addConverterFactory(GsonConverterFactory.create())
            .build()
    }

    @Singleton
    @Provides
    fun getApiClient(
        retrofit: Retrofit
    ): ApiInterface = retrofit.create(ApiInterface::class.java)

    // Signed storage requests must not carry account credentials or use the API logger.
    @Singleton
    @Provides
    fun storageUploadApi(retrofit: Retrofit): StorageUploadApi {
        val client = OkHttpClient.Builder()
            .followRedirects(false)
            .callTimeout(120, TimeUnit.SECONDS)
            .writeTimeout(120, TimeUnit.SECONDS)
            .build()
        return retrofit.newBuilder().client(client).build().create(StorageUploadApi::class.java)
    }

    @Singleton
    @Provides
    fun getRefreshApi(
        @Named("refresh_retrofit") retrofit: Retrofit
    ): RefreshApiInterface = retrofit.create(RefreshApiInterface::class.java)

    @Singleton
    @Provides
    @Named("main_client")
    fun getOkHttpClient(
        tokenStorage: TokenStorage,
        tokenAuthenticator: TokenAuthenticator
    ): OkHttpClient{
        val logging = HttpLoggingInterceptor().apply {
            level = if (BuildConfig.DEBUG) HttpLoggingInterceptor.Level.BODY else HttpLoggingInterceptor.Level.NONE
            redactHeader("Authorization")
            redactHeader("Cookie")
            redactHeader("Set-Cookie")
        }
        return OkHttpClient.Builder()
            .addInterceptor(AuthInterceptor(tokenStorage))
            .addInterceptor { chain ->
                val request = chain.request()
                val path = request.url.encodedPath
                if (path.endsWith("/$LOGOUT") || path.endsWith("/$CHANGE_PASSWORD")) {
                    chain.proceed(request)
                } else {
                    logging.intercept(chain)
                }
            }
            .authenticator(tokenAuthenticator)
            .connectTimeout(30, TimeUnit.SECONDS)
            .writeTimeout(120, TimeUnit.SECONDS)
            .readTimeout(120, TimeUnit.SECONDS)
            .callTimeout(180, TimeUnit.SECONDS)
            .build()
    }

    @Singleton
    @Provides
    fun getTokenAuthenticator(
        tokenStorage: TokenStorage,
        apiInterface: RefreshApiInterface
    ): TokenAuthenticator {
        return TokenAuthenticator(
            tokenStorage,
            apiInterface
        )
    }

    @Singleton
    @Provides
    @Named("refresh_client")
    fun getRefreshClient(): OkHttpClient {
        val logging = HttpLoggingInterceptor().apply {
            level = if (BuildConfig.DEBUG) HttpLoggingInterceptor.Level.BODY else HttpLoggingInterceptor.Level.NONE
            redactHeader("Authorization")
            redactHeader("Cookie")
            redactHeader("Set-Cookie")
        }
        return OkHttpClient.Builder()
            .addInterceptor(logging)
            .addInterceptor { chain ->
                val request = chain.request()
                    .newBuilder()
                    .addHeader("x-client-type", "mobile")
                    .build()

                chain.proceed(request)
            }
            .build()
    }

}
