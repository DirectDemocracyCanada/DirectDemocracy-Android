package ca.directdemocracycanada.android.core.network

import ca.directdemocracycanada.android.core.datastore.SecureTokenStore
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import kotlinx.serialization.json.Json
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.logging.HttpLoggingInterceptor
import retrofit2.Retrofit
import retrofit2.converter.kotlinx.serialization.asConverterFactory
import java.util.concurrent.TimeUnit
import javax.inject.Named
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object NetworkModule {

    const val DEFAULT_BASE_URL = "https://api.directdemocracycanada.ca/"

    @Provides
    @Singleton
    fun provideJson(): Json = Json {
        ignoreUnknownKeys = true
        isLenient = true
        coerceInputValues = true
        explicitNulls = false
        // Send default values (e.g. RegisterRequest.agreedToPolicies = true). Without this
        // they were silently dropped and the server rejected every sign-up. Nulls are
        // still left out (explicitNulls = false).
        encodeDefaults = true
    }

    @Provides
    @Singleton
    fun provideOkHttpClient(
        tokenStore: SecureTokenStore,
        sessionExpiryBus: SessionExpiryBus,
        @Named("isDebugBuild") isDebugBuild: Boolean,
    ): OkHttpClient {
        val builder = OkHttpClient.Builder()
            // The API answers in well under a second; 15s is long enough for a slow phone
            // network and short enough that a stalled server doesn't leave a 30s spinner.
            .connectTimeout(10, TimeUnit.SECONDS)
            .readTimeout(15, TimeUnit.SECONDS)
            .writeTimeout(15, TimeUnit.SECONDS)
            .addInterceptor(JwtAuthInterceptor(tokenStore, sessionExpiryBus))
            .addInterceptor(SafeRetryInterceptor())
        if (isDebugBuild) {
            builder.addInterceptor(
                HttpLoggingInterceptor().apply {
                    level = HttpLoggingInterceptor.Level.BASIC
                },
            )
        }
        return builder.build()
    }

    @Provides
    @Singleton
    fun provideRetrofit(
        okHttpClient: OkHttpClient,
        json: Json,
        @Named("apiBaseUrl") baseUrl: String,
    ): Retrofit {
        val normalized = if (baseUrl.endsWith("/")) baseUrl else "$baseUrl/"
        return Retrofit.Builder()
            .baseUrl(normalized)
            .client(okHttpClient)
            .addConverterFactory(json.asConverterFactory("application/json".toMediaType()))
            .build()
    }

    @Provides @Singleton fun provideAuthApi(retrofit: Retrofit): AuthApi = retrofit.create(AuthApi::class.java)
    @Provides @Singleton fun provideBillsApi(retrofit: Retrofit): BillsApi = retrofit.create(BillsApi::class.java)
    @Provides @Singleton fun provideVotesApi(retrofit: Retrofit): VotesApi = retrofit.create(VotesApi::class.java)
    @Provides @Singleton fun provideUserCivicApi(retrofit: Retrofit): UserCivicApi = retrofit.create(UserCivicApi::class.java)
    @Provides @Singleton fun providePollsApi(retrofit: Retrofit): PollsApi = retrofit.create(PollsApi::class.java)
    @Provides @Singleton fun provideBriefingApi(retrofit: Retrofit): BriefingApi = retrofit.create(BriefingApi::class.java)
    @Provides @Singleton fun provideMpApi(retrofit: Retrofit): MpApi = retrofit.create(MpApi::class.java)
    @Provides @Singleton fun provideAnalyticsApi(retrofit: Retrofit): AnalyticsApi = retrofit.create(AnalyticsApi::class.java)
}
