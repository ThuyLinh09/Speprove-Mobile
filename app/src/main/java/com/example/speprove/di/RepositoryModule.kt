package com.example.speprove.di

import com.example.speprove.data.local.TokenStorage
import com.example.speprove.data.remote.socket.VoiceRoomSocketClient
import com.example.speprove.data.remote.ApiInterface
import com.example.speprove.data.remote.StorageUploadApi
import com.example.speprove.data.remote.TokenAuthenticator
import com.example.speprove.data.repositoryImpl.AccountRepositoryImpl
import com.example.speprove.data.repositoryImpl.AttemptRepositoryImpl
import com.example.speprove.data.repositoryImpl.AuthRepositoryImpl
import com.example.speprove.data.repositoryImpl.CreditRepositoryImpl
import com.example.speprove.data.repositoryImpl.PaymentRepositoryImpl
import com.example.speprove.data.repositoryImpl.FileRepositoryImpl
import com.example.speprove.data.repositoryImpl.ForecastRepositoryImpl
import com.example.speprove.data.repositoryImpl.MockTestRepositoryImpl
import com.example.speprove.data.repositoryImpl.QuestionRepositoryImpl
import com.example.speprove.data.repositoryImpl.VoiceRepositoryImpl
import com.example.speprove.data.repositoryImpl.VoiceRoomRepositoryImpl
import com.example.speprove.domain.repository.AccountRepository
import com.example.speprove.domain.repository.AttemptRepository
import com.example.speprove.domain.repository.AuthRepository
import com.example.speprove.domain.repository.CreditRepository
import com.example.speprove.domain.repository.PaymentRepository
import com.example.speprove.domain.repository.FileRepository
import com.example.speprove.domain.repository.ForecastRepository
import com.example.speprove.domain.repository.MockTestRepository
import com.example.speprove.domain.repository.QuestionRepository
import com.example.speprove.domain.repository.VoiceRepository
import com.example.speprove.domain.repository.VoiceRoomRepository
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object RepositoryModule {

    @Singleton
    @Provides
    fun authRepository(
        apiInterface: ApiInterface,
        tokenStorage: TokenStorage,
        tokenAuthenticator: TokenAuthenticator
    ): AuthRepository = AuthRepositoryImpl(apiInterface, tokenStorage, tokenAuthenticator)

    @Singleton
    @Provides
    fun accountRepository(
        apiInterface: ApiInterface,
        tokenStorage: TokenStorage,
    ): AccountRepository =
        AccountRepositoryImpl(apiInterface = apiInterface, tokenStorage = tokenStorage)

    @Singleton
    @Provides
    fun forecastRepository(
        apiInterface: ApiInterface
    ): ForecastRepository = ForecastRepositoryImpl(apiInterface)

    @Singleton
    @Provides
    fun fileRepository(
        apiInterface: ApiInterface,
        storage: StorageUploadApi
    ): FileRepository = FileRepositoryImpl(apiInterface, storage)

    @Singleton
    @Provides
    fun voiceRepository(
        apiInterface: ApiInterface,
        tokenStorage: TokenStorage,
        accountRepository: AccountRepository
    ): VoiceRepository = VoiceRepositoryImpl(apiInterface, tokenStorage, accountRepository)

    @Singleton
    @Provides
    fun attemptRepository(
        apiInterface: ApiInterface
    ): AttemptRepository = AttemptRepositoryImpl(apiInterface)

    @Singleton
    @Provides
    fun questionRepository(
        apiInterface: ApiInterface
    ): QuestionRepository = QuestionRepositoryImpl(apiInterface)

    @Singleton
    @Provides
    fun mockTestRepository(
        apiInterface: ApiInterface
    ): MockTestRepository = MockTestRepositoryImpl(apiInterface)

    @Singleton
    @Provides
    fun creditLogRepository(apiInterface: ApiInterface): CreditRepository =
        CreditRepositoryImpl(apiInterface)

    @Singleton
    @Provides
    fun paymentRepository(apiInterface: ApiInterface): PaymentRepository = PaymentRepositoryImpl(apiInterface)


    @Singleton
    @Provides
    fun voiceRoomRepository(apiInterface: ApiInterface, socketClient: VoiceRoomSocketClient): VoiceRoomRepository =
        VoiceRoomRepositoryImpl(apiInterface, socketClient)
}
