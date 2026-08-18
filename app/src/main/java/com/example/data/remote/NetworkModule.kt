package com.example.data.remote

import com.example.BuildConfig
import com.example.data.prefs.SessionStore
import com.squareup.moshi.Moshi
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory
import okhttp3.Interceptor
import okhttp3.OkHttpClient
import okhttp3.logging.HttpLoggingInterceptor
import retrofit2.Retrofit
import retrofit2.converter.moshi.MoshiConverterFactory
import java.util.concurrent.TimeUnit

/** Builds the Retrofit stack. One instance per process, owned by the Application. */
object NetworkModule {

    private const val TIMEOUT_SECONDS = 15L

    val moshi: Moshi = Moshi.Builder()
        // Reflection adapter is the fallback for DTOs without a generated adapter.
        .addLast(KotlinJsonAdapterFactory())
        .build()

    fun createApi(sessionStore: SessionStore, baseUrl: String = BuildConfig.API_BASE_URL): HeroVerseApi {
        val client = OkHttpClient.Builder()
            .connectTimeout(TIMEOUT_SECONDS, TimeUnit.SECONDS)
            .readTimeout(TIMEOUT_SECONDS, TimeUnit.SECONDS)
            .addInterceptor(authInterceptor(sessionStore))
            .apply {
                if (BuildConfig.DEBUG) {
                    addInterceptor(
                        HttpLoggingInterceptor().apply {
                            // BASIC only: BODY would print bearer tokens and password
                            // payloads into logcat.
                            level = HttpLoggingInterceptor.Level.BASIC
                        }
                    )
                }
            }
            .build()

        return Retrofit.Builder()
            .baseUrl(baseUrl.ensureTrailingSlash())
            .client(client)
            .addConverterFactory(MoshiConverterFactory.create(moshi))
            .build()
            .create(HeroVerseApi::class.java)
    }

    private fun authInterceptor(sessionStore: SessionStore) = Interceptor { chain ->
        val token = sessionStore.cachedToken
        val request = if (token.isNullOrEmpty()) {
            chain.request()
        } else {
            chain.request().newBuilder()
                .addHeader("Authorization", "Bearer $token")
                .build()
        }
        chain.proceed(request)
    }

    // Retrofit rejects a base URL that does not end in '/'.
    private fun String.ensureTrailingSlash() = if (endsWith("/")) this else "$this/"
}
