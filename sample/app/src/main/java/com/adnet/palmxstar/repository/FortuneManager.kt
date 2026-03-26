// ============================================================================
// FortuneManager.kt - Business logic for API calls (Palm + Fortune + Zodiac)
// ============================================================================
package com.example.palmistryshowcase.repository

import android.graphics.Bitmap
import android.util.Log
import com.example.palmistryshowcase.network.*
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.MultipartBody
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody
import okhttp3.RequestBody.Companion.asRequestBody
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONObject
import java.io.File
import java.io.FileOutputStream
import java.text.SimpleDateFormat
import java.util.*
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlin.coroutines.suspendCoroutine
//import kotlin.coroutines.resumeWith
import java.io.IOException
// ----------------------------------------------------------------------------
// Palmistry API structures
// ----------------------------------------------------------------------------
private const val TAG = "FortuneManager"

// 🔍 MARKED: Updated to match FastAPI response model (uses validation_message)
data class ProcessPalmResponse(
    val success: Boolean,
    val output_url: String?,
    val validation_message: String?
)

data class DailyFortune(
    val zodiac: String,
    val date: String,
    val fortune: String,
    val ranking: Int,
    val luckyItem: String,
    val luckyColor: String
)

class FortuneManager(private val apiService: ApiService = RetrofitClient.apiService) {

    // 🔍 MARKED: NEW METHOD - Returns full response for hand detection validation
    // === STEP 1a: Upload palm image and return full response (for validation) ===
    suspend fun processPalmImage(
        bitmap: Bitmap,
        handSide: String
    ): ProcessPalmResponse {
        Log.d(TAG, "📤 [processPalmImage-Full] Begin upload → handSide=$handSide")

        val cacheDir = File(System.getProperty("java.io.tmpdir") ?: "/tmp")
        val file = File(cacheDir, "palm_${System.currentTimeMillis()}.jpg")
        FileOutputStream(file).use { out ->
            bitmap.compress(Bitmap.CompressFormat.JPEG, 85, out)
        }
        Log.d(TAG, "📸 [processPalmImage-Full] Temp file=${file.name} (${file.length()} bytes)")

        val requestFile = file.asRequestBody("image/jpeg".toMediaType())
        val imagePart = MultipartBody.Part.createFormData("image", file.name, requestFile)
        val handRequestBody: RequestBody = handSide.toRequestBody("text/plain".toMediaType())

        Log.d(TAG, "🌐 [processPalmImage-Full] Uploading to ${ApiConfig.BASE_URL}process-palm ...")

        return try {
            val response = apiService.processPalm(ApiConfig.API_KEY, imagePart, handRequestBody)
            Log.d(TAG, "✅ [processPalmImage-Full] API Response received:")
            Log.d(TAG, "  - success: ${response.success}")
            Log.d(TAG, "  - output_url: ${response.output_url}")
            Log.d(TAG, "  - validation_message: ${response.validation_message}")
            Log.d(TAG, "  - error: ${response.error}")
            Log.d(TAG, "  - hand_detected: ${response.hand_detected}")
            Log.d(TAG, "  - hand_side: ${response.hand_side}")
            Log.d(TAG, "  - matches_requested: ${response.matches_requested}")
            file.delete()

            val finalMessage = response.validation_message ?: response.error
            Log.d(TAG, "📝 [processPalmImage-Full] Final validation_message for client: '$finalMessage'")

            // Return the full response for validation
            ProcessPalmResponse(
                success = response.success,
                output_url = response.output_url,
                validation_message = finalMessage
            )
        } catch (e: Exception) {
            Log.e(TAG, "💥 [processPalmImage-Full] Exception during upload: ${e.javaClass.simpleName}")
            Log.e(TAG, "💥 [processPalmImage-Full] Exception message: ${e.message}")
            Log.e(TAG, "💥 [processPalmImage-Full] Exception stacktrace:", e)
            file.delete()
            ProcessPalmResponse(
                success = false,
                output_url = null,
                validation_message = e.message ?: "ネットワークエラーが発生しました"
            )
        }
    }

    // === STEP 1b: Upload palm image to preprocessing endpoint (legacy - returns URL only) ===
    suspend fun processPalmImage(
        bitmap: Bitmap,
        handSide: String,
        cacheDir: File
    ): String {
        Log.d(TAG, "📤 [processPalmImage] Begin upload → handSide=$handSide")

        val file = File(cacheDir, "palm_${System.currentTimeMillis()}.jpg")
        FileOutputStream(file).use { out ->
            bitmap.compress(Bitmap.CompressFormat.JPEG, 85, out)
        }
        Log.d(TAG, "📸 [processPalmImage] Temp file=${file.name} (${file.length()} bytes)")

        // ✅ Correct field names per FastAPI: image + hand_side
        val requestFile = file.asRequestBody("image/jpeg".toMediaType())
        val imagePart = MultipartBody.Part.createFormData("image", file.name, requestFile)
        val handRequestBody: RequestBody = handSide.toRequestBody("text/plain".toMediaType())

        Log.d(TAG, "🌐 [processPalmImage] Uploading to ${ApiConfig.BASE_URL}process-palm ...")
        Log.d(TAG, "🧾 [processPalmImage] Fields → image=${file.name}, hand_side=$handSide, size=${file.length()} bytes")

        return try {
            val response = apiService.processPalm(ApiConfig.API_KEY, imagePart, handRequestBody)
            Log.d(TAG, "✅ [processPalmImage] Response: success=${response.success}, url=${response.output_url}")

            file.delete()
            if (response.success && !response.output_url.isNullOrEmpty()) {
                response.output_url
            } else {
                Log.e(TAG, "❌ [processPalmImage] Server returned error → ${response.validation_message}")
                throw FortuneError.ServerError(400)
            }
        } catch (e: Exception) {
            Log.e(TAG, "💥 [processPalmImage] Exception during upload", e)
            throw FortuneError.NetworkError(e)
        }
    }

    // === STEP 2: Analyze palm by URL ===
    suspend fun analyzePalmWithUrl(imageUrl: String, handSide: String): String {
        Log.d(TAG, "🔮 [analyzePalmWithUrl] Begin → imageUrl=$imageUrl, handSide=$handSide")

        try {
            // ✅ Ensure we send a relative path for /analyze2
            val finalUrl = if (imageUrl.startsWith("http")) {
                imageUrl.substringAfter("https://api.example.com")
            } else {
                imageUrl
            }

            val handSideBody = handSide.toRequestBody("text/plain".toMediaType())
            val imageUrlBody = finalUrl.toRequestBody("text/plain".toMediaType())

            Log.d(TAG, "📤 [analyzePalmWithUrl] Sending multipart → image_url=$finalUrl, hand_side=$handSide")

            val response = apiService.analyzePalmByUrl(ApiConfig.API_KEY, handSideBody, imageUrlBody)
            Log.d(TAG, "✅ [analyzePalmWithUrl] Got result, length=${response.result.length}")
            return response.result
        } catch (e: Exception) {
            Log.e(TAG, "💥 [analyzePalmWithUrl] Exception", e)
            throw FortuneError.NetworkError(e)
        }
    }



    // === STEP 3: Combined palm flow ===
    suspend fun fullPalmFlow(bitmap: Bitmap, handSide: String, cacheDir: File): String {
        Log.d(TAG, "🧩 [fullPalmFlow] Starting full flow for $handSide hand")
        val url = processPalmImage(bitmap, handSide, cacheDir)
        Log.d(TAG, "🧩 [fullPalmFlow] Got processed URL=$url")
        val result = analyzePalmWithUrl(url, handSide)
        Log.d(TAG, "🧩 [fullPalmFlow] Analysis finished, length=${result.length}")
        return result
    }

    // === STEP 4: Fetch daily fortune by Western zodiac ===
    suspend fun fetchAndSaveFortune(dateOfBirth: String): DailyFortune {
        Log.d(TAG, "🌟 [fetchAndSaveFortune] Start → DOB=$dateOfBirth")

        val zodiac = calculateWesternZodiac(dateOfBirth)
        Log.d(TAG, "🌟 [fetchAndSaveFortune] Zodiac=$zodiac")

        try {
            val request = FortuneRequest(zodiac_sign = zodiac)
            val response = apiService.getFortune(ApiConfig.API_KEY, request)
            Log.d(
                TAG,
                "✅ [fetchAndSaveFortune] Response OK → sign=${response.sign}, date=${response.date}, ranking=${response.ranking}, preview=${response.fortune.take(100)}..."
            )

            // Parse lucky item and color from the fortune string
            val regex = "ラッキーカラーは (.+?)、ラッキーアイテムは (.+?) だよ!".toRegex()
            val matchResult = regex.find(response.fortune)
            val luckyColor = matchResult?.groups?.get(1)?.value ?: "不明"
            val luckyItem = matchResult?.groups?.get(2)?.value ?: "不明"

            val fortune = DailyFortune(
                zodiac = zodiac, // Use the zodiac from the function parameter
                date = SimpleDateFormat("yyyy-MM-dd", Locale.JAPAN).format(Date()), // Use current date
                fortune = response.fortune,
                ranking = response.ranking,
                luckyItem = luckyItem,
                luckyColor = luckyColor
            )
            Log.d(TAG, "🔮 [fetchAndSaveFortune] Parsed → ${fortune.zodiac}, ${fortune.date}, ranking=${fortune.ranking}")
            return fortune
        } catch (e: Exception) {
            Log.e(TAG, "💥 [fetchAndSaveFortune] Exception during fortune fetch", e)
            throw FortuneError.NetworkError(e)
        }
    }

    // === Utility: calculate zodiac from date ===
    private fun calculateWesternZodiac(dateOfBirth: String): String {
        Log.d(TAG, "🔢 [calculateWesternZodiac] Calculating for $dateOfBirth")
        val parts = dateOfBirth.split("-")
        if (parts.size != 3) return "牡羊座"
        val month = parts[1].toInt()
        val day = parts[2].toInt()

        val zodiac = when {
            (month == 3 && day >= 21) || (month == 4 && day <= 19) -> "牡羊座"  // Aries
            (month == 4 && day >= 20) || (month == 5 && day <= 20) -> "牡牛座"  // Taurus
            (month == 5 && day >= 21) || (month == 6 && day <= 21) -> "双子座"  // Gemini
            (month == 6 && day >= 22) || (month == 7 && day <= 22) -> "蟹座"    // Cancer
            (month == 7 && day >= 23) || (month == 8 && day <= 22) -> "獅子座"  // Leo
            (month == 8 && day >= 23) || (month == 9 && day <= 22) -> "乙女座"  // Virgo
            (month == 9 && day >= 23) || (month == 10 && day <= 23) -> "天秤座" // Libra (fixed: was day <= 22)
            (month == 10 && day >= 24) || (month == 11 && day <= 21) -> "蠍座"  // Scorpio (fixed: was day >= 23)
            (month == 11 && day >= 22) || (month == 12 && day <= 21) -> "射手座" // Sagittarius
            (month == 12 && day >= 22) || (month == 1 && day <= 19) -> "山羊座"  // Capricorn
            (month == 1 && day >= 20) || (month == 2 && day <= 18) -> "水瓶座"   // Aquarius
            (month == 2 && day >= 19) || (month == 3 && day <= 20) -> "魚座"     // Pisces
            else -> "牡羊座"  // Default fallback
        }

        Log.d(TAG, "🔢 [calculateWesternZodiac] Result=$zodiac")
        return zodiac
    }
}
