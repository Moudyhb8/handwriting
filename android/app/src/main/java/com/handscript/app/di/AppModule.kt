package com.handscript.app.di

import android.content.Context
import androidx.room.Room
import com.handscript.app.BuildConfig
import com.handscript.app.ai.AiSolver
import com.handscript.app.ai.mock.MockAiSolver
import com.handscript.app.ai.remote.RemoteAiSolver
import com.handscript.app.auth.AuthRepository
import com.handscript.app.data.local.HandScriptDatabase
import com.handscript.app.data.local.dao.DocumentDao
import com.handscript.app.data.prefs.AppPreferences
import com.handscript.app.document.pdf.PdfExporter
import com.handscript.app.handwriting.normalize.GlyphNormalizer
import com.handscript.app.handwriting.render.HandwritingEngine
import com.handscript.app.handwriting.storage.HandwritingProfileStore
import com.handscript.app.math.layout.MathLayoutEngine
import com.handscript.app.math.parser.LatexMathParser
import com.handscript.app.math.verify.MathVerifier
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import okhttp3.OkHttpClient
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object AppModule {

    @Provides
    @Singleton
    fun provideOkHttpClient(): OkHttpClient = RemoteAiSolver.defaultHttpClient()

    @Provides
    @Singleton
    fun provideGlyphNormalizer(): GlyphNormalizer = GlyphNormalizer()

    @Provides
    @Singleton
    fun provideHandwritingEngine(): HandwritingEngine = HandwritingEngine()

    @Provides
    @Singleton
    fun provideLatexParser(): LatexMathParser = LatexMathParser()

    @Provides
    @Singleton
    fun provideMathLayoutEngine(engine: HandwritingEngine): MathLayoutEngine =
        MathLayoutEngine(engine)

    @Provides
    @Singleton
    fun provideMathVerifier(): MathVerifier = MathVerifier()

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

    @Provides
    @Singleton
    fun provideProfileStore(
        @ApplicationContext context: Context,
        preferences: AppPreferences,
    ): HandwritingProfileStore = HandwritingProfileStore(context, preferences)

    @Provides
    @Singleton
    fun providePdfExporter(
        @ApplicationContext context: Context,
    ): PdfExporter = PdfExporter(context)

    @Provides
    @Singleton
    fun provideDatabase(
        @ApplicationContext context: Context,
    ): HandScriptDatabase =
        Room.databaseBuilder(context, HandScriptDatabase::class.java, "handscript.db")
            .fallbackToDestructiveMigration()
            .build()

    @Provides
    fun provideDocumentDao(db: HandScriptDatabase): DocumentDao = db.documentDao()
}
