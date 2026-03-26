// ============================================================================
// ApiService.kt - Network layer using Retrofit
// ============================================================================
package com.example.palmistryshowcase.network

import okhttp3.MultipartBody
import okhttp3.OkHttpClient
import okhttp3.RequestBody
import okhttp3.logging.HttpLoggingInterceptor
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory
import retrofit2.http.*
import java.util.concurrent.TimeUnit

object ApiConfig {
    const val API_KEY = "demo-api-key"
    const val BASE_URL = "https://api.example.com/"
    const val FORTUNE_ENDPOINT = "fortune"
    const val ANALYZE_ENDPOINT = "analyze2"
}

data class FortuneRequest(
    val zodiac_sign: String
)

data class FortuneResponse(
    val fortune: String
)

data class PalmAnalysisResponse(
    val result: String
)

// 🔍 MARKED: Fixed to match FastAPI response model exactly (validation_message, not message)
data class ProcessPalmResponse(
    val success: Boolean,
    val output_url: String?,
    val validation_message: String?,  // FastAPI returns validation_message
    val hand_detected: Boolean? = null,
    val hand_side: String? = null,
    val hand_confidence: Float? = null,
    val matches_requested: Boolean? = null,
    val lines_detected: Int? = null,
    val error: String? = null
)

data class DailyFortuneResponse(
    val sign: String?,
    val date: String?,
    val ranking: Int,
    val fortune: String,
    val lucky_item: String?,
    val lucky_color: String?
)


data class AnalyzePalmUrlRequest(
    val image_url: String,
    val hand_side: String
)

interface ApiService {

    // ✅ NEW: Puzzle API endpoint
    @GET("puzzle/daily")
    suspend fun getDailyPuzzles(
        @Header("X-API-KEY") apiKey: String = ApiConfig.API_KEY
    ): com.example.palmistryshowcase.data.PuzzleDailyResponse

    @Multipart
    @POST("analyze2")
    suspend fun analyzePalmByUrl(
        @Header("X-API-KEY") apiKey: String,
        @Part("hand_side") handSide: RequestBody,
        @Part("image_url") imageUrl: RequestBody
    ): PalmAnalysisResponse


    @POST(ApiConfig.FORTUNE_ENDPOINT)
    @Headers("Content-Type: application/json")
    suspend fun getFortune(
        @Header("X-API-KEY") apiKey: String,
        @Body request: FortuneRequest
    ): DailyFortuneResponse

    @GET("fortune/{zodiac}")
    suspend fun getDailyFortune(
        @Header("X-API-KEY") apiKey: String,
        @Path("zodiac") zodiac: String
    ): DailyFortuneResponse

    @Multipart
    @POST("process-palm")
    suspend fun processPalm(
        @Header("X-API-KEY") apiKey: String,
        @Part image: MultipartBody.Part,           // the image file
        @Part("hand_side") hand_side: RequestBody  // the text field
    ): ProcessPalmResponse

    @Multipart
    @POST(ApiConfig.ANALYZE_ENDPOINT)
    suspend fun analyzePalm(
        @Header("X-API-KEY") apiKey: String,
        @Part palmPhoto: MultipartBody.Part,
        @Part("hand_side") handSide: RequestBody
    ): PalmAnalysisResponse
}


object RetrofitClient {
    private val loggingInterceptor = HttpLoggingInterceptor().apply {
        level = HttpLoggingInterceptor.Level.BODY
    }

    private val client = OkHttpClient.Builder()
        .addInterceptor(loggingInterceptor)
        .connectTimeout(30, TimeUnit.SECONDS)
        .readTimeout(30, TimeUnit.SECONDS)
        .writeTimeout(30, TimeUnit.SECONDS)
        .build()

    val apiService: ApiService by lazy {
        Retrofit.Builder()
            .baseUrl(ApiConfig.BASE_URL)
            .client(client)
            .addConverterFactory(GsonConverterFactory.create())
            .build()
            .create(ApiService::class.java)
    }
}

sealed class FortuneError(message: String) : Exception(message) {
    object InvalidURL : FortuneError("無効なURLが設定されました。")
    class NetworkError(error: Throwable) : FortuneError("ネットワーク接続エラーが発生しました: ${error.message}")
    object InvalidAPIResponse : FortuneError("サーバーからの応答データ形式が不正です。")
    class ServerError(code: Int) : FortuneError("サーバーエラーが発生しました (HTTPコード: $code)。")
    object DataNotInitialized : FortuneError("ユーザーデータが初期化されていません。")
    class PersistenceError(msg: String) : FortuneError("データ保存中にエラーが発生しました: $msg")
    object ImageConversionFailed : FortuneError("画像の処理に失敗しました。")
}