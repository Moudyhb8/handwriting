package com.handscript.app.di

import com.handscript.app.BuildConfig
import com.handscript.app.ai.AiSolver
import com.handscript.app.ai.mock.MockAiSolver
import com.handscript.app.ai.remote.RemoteAiSolver
import com.handscript.app.auth.AuthRepository
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import okhttp3.OkHttpClient
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object DebugSolverModule {
    @Provides
    @Singleton
    fun provideAiSolver(
        mockAiSolver: MockAiSolver,
        authRepository: AuthRepository,
        httpClient: OkHttpClient,
    ): AiSolver {
        val supabaseReady = BuildConfig.SUPABASE_URL.isNotBlank() &&
            BuildConfig.SUPABASE_ANON_KEY.isNotBlank()
        return if (BuildConfig.USE_MOCK_AI || !supabaseReady) {
            mockAiSolver
        } else {
            RemoteAiSolver(authRepository, httpClient)
        }
    }
}
