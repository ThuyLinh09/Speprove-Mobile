package com.example.speprove.di

import com.example.speprove.data.repositoryImpl.AccountRepositoryImpl
import com.example.speprove.data.repositoryImpl.AttemptRepositoryImpl
import com.example.speprove.data.repositoryImpl.AuthRepositoryImpl
import com.example.speprove.data.repositoryImpl.CreditRepositoryImpl
import com.example.speprove.data.repositoryImpl.FileRepositoryImpl
import com.example.speprove.data.repositoryImpl.ForecastRepositoryImpl
import com.example.speprove.data.repositoryImpl.LearningPathRepositoryImpl
import com.example.speprove.data.repositoryImpl.MockTestRepositoryImpl
import com.example.speprove.data.repositoryImpl.NotificationRepositoryImpl
import com.example.speprove.data.repositoryImpl.PaymentRepositoryImpl
import com.example.speprove.data.repositoryImpl.QuestionRepositoryImpl
import com.example.speprove.data.repositoryImpl.VoiceRepositoryImpl
import com.example.speprove.data.repositoryImpl.VoiceRoomRepositoryImpl
import com.example.speprove.domain.repository.AccountRepository
import com.example.speprove.domain.repository.AttemptRepository
import com.example.speprove.domain.repository.AuthRepository
import com.example.speprove.domain.repository.CreditRepository
import com.example.speprove.domain.repository.FileRepository
import com.example.speprove.domain.repository.ForecastRepository
import com.example.speprove.domain.repository.LearningPathRepository
import com.example.speprove.domain.repository.MockTestRepository
import com.example.speprove.domain.repository.NotificationRepository
import com.example.speprove.domain.repository.PaymentRepository
import com.example.speprove.domain.repository.QuestionRepository
import com.example.speprove.domain.repository.VoiceRepository
import com.example.speprove.domain.repository.VoiceRoomRepository
import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
interface RepositoryModule {

    @Binds
    @Singleton
    fun bindAccountRepository(impl: AccountRepositoryImpl): AccountRepository

    @Binds
    @Singleton
    fun bindAttemptRepository(impl: AttemptRepositoryImpl): AttemptRepository

    @Binds
    @Singleton
    fun bindAuthRepository(impl: AuthRepositoryImpl): AuthRepository

    @Binds
    @Singleton
    fun bindCreditRepository(impl: CreditRepositoryImpl): CreditRepository

    @Binds
    @Singleton
    fun bindFileRepository(impl: FileRepositoryImpl): FileRepository

    @Binds
    @Singleton
    fun bindForecastRepository(impl: ForecastRepositoryImpl): ForecastRepository

    @Binds
    @Singleton
    fun bindLearningPathRepository(impl: LearningPathRepositoryImpl): LearningPathRepository

    @Binds
    @Singleton
    fun bindMockTestRepository(impl: MockTestRepositoryImpl): MockTestRepository

    @Binds
    @Singleton
    fun bindNotificationRepository(impl: NotificationRepositoryImpl): NotificationRepository

    @Binds
    @Singleton
    fun bindPaymentRepository(impl: PaymentRepositoryImpl): PaymentRepository

    @Binds
    @Singleton
    fun bindQuestionRepository(impl: QuestionRepositoryImpl): QuestionRepository

    @Binds
    @Singleton
    fun bindVoiceRepository(impl: VoiceRepositoryImpl): VoiceRepository

    @Binds
    @Singleton
    fun bindVoiceRoomRepository(impl: VoiceRoomRepositoryImpl): VoiceRoomRepository
}
