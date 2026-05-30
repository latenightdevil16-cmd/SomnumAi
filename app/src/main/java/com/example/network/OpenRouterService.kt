package com.example.network

import com.squareup.moshi.JsonClass
import okhttp3.OkHttpClient
import okhttp3.logging.HttpLoggingInterceptor
import retrofit2.Retrofit
import retrofit2.converter.moshi.MoshiConverterFactory
import retrofit2.http.Body
import retrofit2.http.Header
import retrofit2.http.Headers
import retrofit2.http.POST
import java.util.concurrent.TimeUnit

@JsonClass(generateAdapter = true)
data class ChatRequestBody(
    val model: String,
    val max_tokens: Int,
    val messages: List<NetworkMessage>
)

@JsonClass(generateAdapter = true)
data class NetworkMessage(
    val role: String,
    val content: String
)

@JsonClass(generateAdapter = true)
data class ChatResponseBody(
    val choices: List<NetworkChoice>? = null,
    val error: NetworkError? = null
)

@JsonClass(generateAdapter = true)
data class NetworkChoice(
    val message: NetworkChoiceMessage
)

@JsonClass(generateAdapter = true)
data class NetworkChoiceMessage(
    val content: String?
)

@JsonClass(generateAdapter = true)
data class NetworkError(
    val message: String? = null
)

interface OpenRouterApi {
    @POST("chat/completions")
    @Headers(
        "Content-Type: application/json",
        "HTTP-Referer: vaelithar-lexicon-nova",
        "X-Title: Somnum · Vaelithar"
    )
    suspend fun getChatCompletions(
        @Header("Authorization") bearerToken: String,
        @Body body: ChatRequestBody
    ): ChatResponseBody
}

object OpenRouterClient {
    private const val BASE_URL = "https://openrouter.ai/api/v1/"

    private val okHttpClient by lazy {
        OkHttpClient.Builder()
            .connectTimeout(45, TimeUnit.SECONDS)
            .readTimeout(45, TimeUnit.SECONDS)
            .writeTimeout(45, TimeUnit.SECONDS)
            .addInterceptor(HttpLoggingInterceptor().apply {
                level = HttpLoggingInterceptor.Level.BODY
            })
            .build()
    }

    val api: OpenRouterApi by lazy {
        Retrofit.Builder()
            .baseUrl(BASE_URL)
            .client(okHttpClient)
            .addConverterFactory(MoshiConverterFactory.create())
            .build()
            .create(OpenRouterApi::class.java)
    }
}
