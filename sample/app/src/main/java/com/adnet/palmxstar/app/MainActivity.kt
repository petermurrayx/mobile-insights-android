package com.example.palmistryshowcase

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.palmistryshowcase.R
import com.example.palmistryshowcase.ui.MainScreen
import com.example.palmistryshowcase.ui.SplashScreen
import com.example.palmistryshowcase.theme.InsightsAppTheme
import com.example.palmistryshowcase.viewmodel.MainViewModel
import com.example.palmistryshowcase.util.AudioManager
import com.google.android.gms.ads.MobileAds
import android.util.Log


class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // Switch from splash theme to normal theme before setContent
        // This ensures smooth transition from splash window background to Compose UI
        setTheme(R.style.Theme_InsightsApp)

        // 🔍 MARKED: Initialize AdMob SDK and preload ad cache
        MobileAds.initialize(this) { initializationStatus ->
            Log.d("AdMob", "🚀 AdMob SDK initialized")
            // ✅ FIX: Prime ad cache on app start (matches iOS behavior)
            // Preload ad so it's ready when user reaches AdLoadingScreen
            val adManager = com.example.palmistryshowcase.util.AdMobManager.getInstance(this)
            adManager.ensureLoaded()
            Log.d("AdMob", "📺 Ad cache primed")
        }

        // Initialize AudioManager
        AudioManager.prepare(this)

        setContent {
            var showSplash by remember { mutableStateOf(true) }

            InsightsAppTheme {
                if (showSplash) {
                    // Show splash screen
                    SplashScreen(
                        onTimeout = {
                            showSplash = false
                            // Start playing background music when splash completes
                            AudioManager.play(fadeDuration = 1500)
                        }
                    )
                } else {
                    // Show main app content
                    Surface(
                        modifier = Modifier.fillMaxSize(),
                        color = MaterialTheme.colorScheme.background
                    ) {
                        val mainViewModel: MainViewModel = viewModel()
                        MainScreen(viewModel = mainViewModel)
                    }
                }
            }
        }
    }

    override fun onPause() {
        super.onPause()
        // Pause audio with fade-out when app goes to background
        AudioManager.pause()
    }

    override fun onResume() {
        super.onResume()
        // Resume audio with fade-in when app comes to foreground
        // Only if splash is already done (not on first launch)
        if (AudioManager.isPlaying().not()) {
            AudioManager.resume()
        }
    }

    override fun onDestroy() {
        super.onDestroy()
        // Clean up audio resources when activity is destroyed
        AudioManager.stop()
    }
}

