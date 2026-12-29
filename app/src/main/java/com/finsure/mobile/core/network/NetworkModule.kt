package com.finsure.mobile.core.network

import com.finsure.mobile.BuildConfig
import com.finsure.mobile.core.demo.DemoDataStore
import com.finsure.mobile.core.demo.DemoModeInterceptor
import com.finsure.mobile.core.session.SessionEventBus
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import kotlinx.serialization.json.Json
import okhttp3.Interceptor
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.logging.HttpLoggingInterceptor
import retrofit2.Retrofit
import retrofit2.converter.kotlinx.serialization.asConverterFactory
import java.io.IOException
import java.util.concurrent.TimeUnit
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object NetworkModule {

    private const val PLACEHOLDER_BASE_URL = "https://placeholder.invalid/"

    @Provides
    @Singleton
    fun provideJson(): Json = Json {
        ignoreUnknownKeys = true
        isLenient = true
        coerceInputValues = true
    }

    @Provides
    @Singleton
    fun provideDemoDataStore(): DemoDataStore = DemoDataStore()

    @Provides
    @Singleton
    fun provideOkHttpClient(
        cookieJar: PersistentCookieJar,
        prefs: SessionPreferences,
        sessionEventBus: SessionEventBus,
        demoDataStore: DemoDataStore,
    ): OkHttpClient {
        val serverUrlInterceptor = Interceptor { chain ->
            val original = chain.request()
            val serverUrl = prefs.serverUrlSnapshot()
            val rewritten = try {
                ServerUrlRewriter.rewrite(original.url, serverUrl)
            } catch (e: IllegalArgumentException) {
                throw IOException(e.message ?: "Invalid server URL", e)
            }
            chain.proceed(original.newBuilder().url(rewritten).build())
        }

        val unauthorizedInterceptor = Interceptor { chain ->
            val response = chain.proceed(chain.request())
            if (response.code == 401) {
                val path = chain.request().url.encodedPath
                val isAuthEndpoint = path.endsWith("/v1/auth/login") ||
                    path.endsWith("/v1/auth/me") ||
                    path.endsWith("/v1/auth/logout")
                val isApiKeyEndpoint = path.endsWith("/v1/ingest/sms") ||
                    path.endsWith("/v1/ingest/sms/senders")
                val isConnectorSyncEndpoint = path.contains("/v1/connectors/") &&
                    path.endsWith("/sync")
                if (!isAuthEndpoint && !isApiKeyEndpoint && !isConnectorSyncEndpoint) {
                    sessionEventBus.notifyUnauthorized()
                }
            }
            response
        }

        val builder = OkHttpClient.Builder()
            .cookieJar(cookieJar)
            .addInterceptor(DemoModeInterceptor(demoDataStore))
            .addInterceptor(serverUrlInterceptor)
            .addInterceptor(unauthorizedInterceptor)
            .connectTimeout(12, TimeUnit.SECONDS)
            .readTimeout(20, TimeUnit.SECONDS)
            .writeTimeout(15, TimeUnit.SECONDS)

        if (BuildConfig.DEBUG) {
            val logging = HttpLoggingInterceptor().apply {
                level = HttpLoggingInterceptor.Level.BASIC
            }
            builder.addInterceptor(logging)
        }

        return builder.build()
    }

    @Provides
    @Singleton
    fun provideRetrofit(
        okHttpClient: OkHttpClient,
        json: Json,
    ): Retrofit = Retrofit.Builder()
        .baseUrl(PLACEHOLDER_BASE_URL)
        .client(okHttpClient)
        .addConverterFactory(json.asConverterFactory("application/json".toMediaType()))
        .build()

    @Provides
    @Singleton
    fun provideFinosApiService(retrofit: Retrofit): FinosApiService =
        retrofit.create(FinosApiService::class.java)
}
