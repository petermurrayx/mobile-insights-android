// ============================================================================
// AdMobManager.kt - Native ad loading and caching (matches iOS implementation)
// ============================================================================
package com.example.palmistryshowcase.util

import android.content.Context
import android.util.Log
import com.google.android.gms.ads.AdListener
import com.google.android.gms.ads.AdLoader
import com.google.android.gms.ads.AdRequest
import com.google.android.gms.ads.LoadAdError
import com.google.android.gms.ads.nativead.NativeAd
import com.google.android.gms.ads.nativead.NativeAdOptions
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

// 🔍 MARKED: AdMob identifiers (copied from iOS)
object AdMobIdentifiers {
    // Test ad unit ID for native advanced
    const val NATIVE_ADVANCED = "ca-app-pub-3940256099942544/2247696110"
}

sealed class AdLoadState {
    object Idle : AdLoadState()
    object Loading : AdLoadState()
    data class Loaded(val ad: NativeAd) : AdLoadState()
    data class Failed(val error: String) : AdLoadState()
}

class AdMobManager private constructor(
    private val context: Context,
    private val adUnitId: String
) {
    companion object {
        @Volatile
        private var instance: AdMobManager? = null

        fun getInstance(context: Context): AdMobManager {
            return instance ?: synchronized(this) {
                instance ?: AdMobManager(
                    context.applicationContext,
                    AdMobIdentifiers.NATIVE_ADVANCED
                ).also { instance = it }
            }
        }
    }

    private val _adState = MutableStateFlow<AdLoadState>(AdLoadState.Idle)
    val adState: StateFlow<AdLoadState> = _adState.asStateFlow()

    private var adLoader: AdLoader? = null
    private var loadedAd: NativeAd? = null

    init {
        Log.d("AdMobManager", "📡 [AdMob] Initialized with ad unit: $adUnitId")
    }

    // 🔍 MARKED: Ensure ad is loaded (matches iOS ensureLoaded)
    fun ensureLoaded() {
        Log.d("AdMobManager", "📡 [AdMob] ensureLoaded state=${_adState.value}")

        when (_adState.value) {
            is AdLoadState.Loaded -> {
                Log.d("AdMobManager", "✅ [AdMob] Ad already loaded")
            }
            is AdLoadState.Loading -> {
                Log.d("AdMobManager", "⏳ [AdMob] Ad already loading")
            }
            else -> {
                loadNativeAd()
            }
        }
    }

    private fun loadNativeAd() {
        Log.d("AdMobManager", "📡 [AdMob] Loading native ad ($adUnitId)")
        _adState.value = AdLoadState.Loading

        val nativeAdOptions = NativeAdOptions.Builder()
            .setRequestMultipleImages(true)
            .build()

        adLoader = AdLoader.Builder(context, adUnitId)
            .forNativeAd { nativeAd ->
                Log.d("AdMobManager", "✅ [AdMob] Native ad loaded")
                loadedAd = nativeAd
                _adState.value = AdLoadState.Loaded(nativeAd)
            }
            .withAdListener(object : AdListener() {
                override fun onAdFailedToLoad(error: LoadAdError) {
                    Log.e("AdMobManager", "⚠️ [AdMob] Native ad failed to load: ${error.message}")
                    _adState.value = AdLoadState.Failed(error.message)

                    // Retry after a delay (matches iOS behavior)
                    android.os.Handler(android.os.Looper.getMainLooper()).postDelayed({
                        Log.d("AdMobManager", "🔁 [AdMob] Retrying native ad load after failure")
                        loadNativeAd()
                    }, 2000)
                }
            })
            .withNativeAdOptions(nativeAdOptions)
            .build()

        adLoader?.loadAd(AdRequest.Builder().build())
    }

    // Clean up when no longer needed
    fun destroy() {
        loadedAd?.destroy()
        loadedAd = null
        _adState.value = AdLoadState.Idle
    }
}
