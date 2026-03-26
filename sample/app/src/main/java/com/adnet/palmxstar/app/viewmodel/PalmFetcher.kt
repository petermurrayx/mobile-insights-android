// ============================================================================
// PalmFetcher.kt - Network layer using Retrofit
// ===========================================================================

package com.example.palmistryshowcase.viewmodel

import android.app.Application
import android.graphics.Bitmap
import android.util.Log
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.palmistryshowcase.data.UserDataRepository
import com.example.palmistryshowcase.repository.FortuneManager
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

// -------------------------
// STATE DEFINITIONS
// -------------------------
sealed class PalmistryState {
    object Idle : PalmistryState()
    object Loading : PalmistryState()
    data class Success(val result: String) : PalmistryState()
    data class Error(val message: String) : PalmistryState()
    // ✅ FIX: New state for paywall requirement
    object PaywallRequired : PalmistryState()
}

// -------------------------
// VIEWMODEL
// -------------------------
private const val TAG = "PalmFetcherVM"

class PalmFetcherViewModel(application: Application) : AndroidViewModel(application) {
    private val userDataRepository = UserDataRepository(application)
    private val fortuneManager = FortuneManager()

    private val _state = MutableStateFlow<PalmistryState>(PalmistryState.Idle)
    val state = _state.asStateFlow()

    // ✅ FIX: Check if reading is allowed (matches iOS payment logic)
    suspend fun canReadPalm(): Boolean {
        val userData = userDataRepository.getUserData()

        // First reading is free
        if (!userData.hasUsedFreeReading) {
            Log.d(TAG, "✅ [canReadPalm] Free reading available")
            return true
        }

        // Subsequent readings require purchase
        if (userData.hasPurchasedCurrentReading) {
            Log.d(TAG, "✅ [canReadPalm] Current reading purchased (transaction: ${userData.currentPurchaseTransactionId})")
            return true
        }

        Log.d(TAG, "🚫 [canReadPalm] Payment required - free reading used, no active purchase")
        return false
    }

    fun fetchPalmReading(bitmap: Bitmap, hand: String) {
        viewModelScope.launch {
            Log.d(TAG, "🖐 [fetchPalmReading] Called for hand=$hand")

            // ✅ FIX: Check if reading is allowed (matches iOS)
            if (!canReadPalm()) {
                Log.d(TAG, "💰 [fetchPalmReading] Paywall required - redirecting to payment")
                _state.value = PalmistryState.PaywallRequired
                return@launch
            }

            _state.value = PalmistryState.Loading
            try {
                val cacheDir = getApplication<Application>().cacheDir
                Log.d(TAG, "📁 [fetchPalmReading] cacheDir=${cacheDir.absolutePath}")

                // ✅ Two-stage flow: process palm → analyze via GPT
                Log.d(TAG, "🚀 [fetchPalmReading] Starting fullPalmFlow()")
                val readingText = fortuneManager.fullPalmFlow(bitmap, hand, cacheDir)
                Log.d(TAG, "✅ [fetchPalmReading] Full palm flow success, text length=${readingText.length}")

                userDataRepository.updatePalmReading(readingText)
                Log.d(TAG, "💾 [fetchPalmReading] Saved reading to UserDataRepository")

                // ✅ FIX: Mark free reading as used if this was the first time
                val userData = userDataRepository.getUserData()
                if (!userData.hasUsedFreeReading) {
                    userDataRepository.markFreeReadingAsUsed()
                    Log.d(TAG, "🎁 [fetchPalmReading] Marked free reading as used")
                }

                _state.value = PalmistryState.Success(readingText)
                Log.d(TAG, "🎉 [fetchPalmReading] State set to Success")
            } catch (e: Exception) {
                Log.e(TAG, "❌ [fetchPalmReading] Exception during palm reading", e)
                _state.value = PalmistryState.Error("手相の分析に失敗しました (${e.message})")
            }
        }
    }

    fun clear() {
        viewModelScope.launch {
            Log.d(TAG, "🧹 [clear] Clearing palm reading data and resetting state")
            userDataRepository.clearPalmReading()
            _state.value = PalmistryState.Idle
        }
    }

    fun analyzePalmWithUrl(imageUrl: String, hand: String) {
        viewModelScope.launch {
            Log.d(TAG, "🔮 [analyzePalmWithUrl] Called for hand=$hand, url=$imageUrl")
            _state.value = PalmistryState.Loading
            try {
                Log.d(TAG, "🚀 [analyzePalmWithUrl] Calling analyzePalmWithUrl()")
                val readingText = fortuneManager.analyzePalmWithUrl(imageUrl, hand)
                Log.d(TAG, "✅ [analyzePalmWithUrl] Success, text length=${readingText.length}")

                userDataRepository.updatePalmReading(readingText)
                Log.d(TAG, "💾 [analyzePalmWithUrl] Saved reading to UserDataRepository")

                _state.value = PalmistryState.Success(readingText)
                Log.d(TAG, "🎉 [analyzePalmWithUrl] State set to Success")
            } catch (e: Exception) {
                Log.e(TAG, "❌ [analyzePalmWithUrl] Exception during palm reading", e)
                _state.value = PalmistryState.Error("手相の分析に失敗しました (${e.message})")
            }
        }
    }
}
