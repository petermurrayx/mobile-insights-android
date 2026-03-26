// ============================================================================
// PalmistryScreen.kt - Orchestrates full palm reading flow with new screens
// ============================================================================
package com.example.palmistryshowcase.ui

import android.graphics.Bitmap
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.background
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.text.style.TextAlign
import com.example.palmistryshowcase.repository.FortuneManager
import com.example.palmistryshowcase.viewmodel.PalmFetcherViewModel
import com.example.palmistryshowcase.viewmodel.PalmistryState
import kotlinx.coroutines.launch
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.coroutines.flow.first
import com.example.palmistryshowcase.ui.AdLoadingScreen
import androidx.compose.animation.core.*
import androidx.compose.foundation.Image
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.res.painterResource
import com.example.palmistryshowcase.R


/**
 * Main palmistry flow orchestrator
 * Handles: Image Processing → Ad → Paywall → Analysis → Results
 * Note: Processing can be skipped if preProcessedImageUrl is provided
 */
@Composable
fun PalmistryScreen(
    hand: String,
    bitmap: Bitmap,
    viewModel: PalmFetcherViewModel,
    billingManager: com.example.palmistryshowcase.billing.BillingManager,
    userDataRepository: com.example.palmistryshowcase.data.UserDataRepository,
    onDismiss: () -> Unit,
    onCaptureOppositeHand: (String) -> Unit = {},
    preProcessedImageUrl: String? = null
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val fortuneManager = remember { FortuneManager() }

    // Flow state management - start at AD if already processed
    var currentStep by remember { mutableStateOf(if (preProcessedImageUrl != null) FlowStep.AD else FlowStep.PROCESSING) }
    var processingError by remember { mutableStateOf<String?>(null) }
    var processedImageUrl by remember { mutableStateOf(preProcessedImageUrl) }
    var processedImageBitmap by remember { mutableStateOf<Bitmap?>(null) }
    var isAnalyzing by remember { mutableStateOf(false) }

    // Step 1: Process image on first launch (only if not already processed)
    LaunchedEffect(Unit) {
        if (preProcessedImageUrl != null) {
            // Image already processed in PhotoPickerScreen
            processedImageBitmap = bitmap

            // But we still need to call the analyze API!
            android.util.Log.d("PalmistryScreen", "📤 [API] Using pre-processed image, calling analyze API")
            android.util.Log.d("PalmistryScreen", "   - imageUrl: '$preProcessedImageUrl'")
            android.util.Log.d("PalmistryScreen", "   - handSide: '$hand'")

            val fullUrl = if (preProcessedImageUrl.startsWith("http")) {
                preProcessedImageUrl
            } else {
                "https://api.example.com$preProcessedImageUrl"
            }

            // Start API call (non-blocking)
            viewModel.analyzePalmWithUrl(fullUrl, hand)

            // Wait for API to complete
            android.util.Log.d("PalmistryScreen", "⏳ [API] Waiting for analysis to complete...")
            val finalState = viewModel.state.first { state ->
                state is PalmistryState.Success || state is PalmistryState.Error
            }

            when (finalState) {
                is PalmistryState.Success -> {
                    android.util.Log.d("PalmistryScreen", "✅ [API] Palm reading completed successfully!")
                    // currentStep is already FlowStep.AD (set in initialization)
                }
                is PalmistryState.Error -> {
                    android.util.Log.e("PalmistryScreen", "❌ [API] Analysis failed: ${finalState.message}")
                    processingError = finalState.message
                    currentStep = FlowStep.ERROR
                }
                else -> {
                    processingError = "予期しないエラーが発生しました"
                    currentStep = FlowStep.ERROR
                }
            }
            return@LaunchedEffect
        }

        scope.launch {
            try {
                // Upload and process image
                val url = fortuneManager.processPalmImage(bitmap, hand, context.cacheDir)
                processedImageUrl = url

                // Download the processed image with lines drawn
                val fullUrl = if (url.startsWith("http")) {
                    url
                } else {
                    "https://api.example.com$url"
                }

                // Download processed image
                processedImageBitmap = downloadImageFromUrl(fullUrl)

                // ✅ NEW FLOW (matching iOS): Call analyze API IMMEDIATELY
                // API called before payment check - reading stored, payment controls visibility
                android.util.Log.d("PalmistryScreen", "📤 [API] Calling analyzePalmWithUrl BEFORE payment check (iOS flow)")
                android.util.Log.d("PalmistryScreen", "   - imageUrl: '$fullUrl'")
                android.util.Log.d("PalmistryScreen", "   - handSide: '$hand'")

                // Start API call (non-blocking - coroutine runs in background)
                viewModel.analyzePalmWithUrl(fullUrl, hand)

                // Wait for API to complete by observing state
                android.util.Log.d("PalmistryScreen", "⏳ [API] Waiting for analysis to complete...")

                // Wait until state is Success or Error (skip Loading and Idle states)
                val finalState = viewModel.state.first { state ->
                    state is PalmistryState.Success || state is PalmistryState.Error
                }

                when (finalState) {
                    is PalmistryState.Success -> {
                        android.util.Log.d("PalmistryScreen", "✅ [API] Palm reading completed successfully!")
                        android.util.Log.d("PalmistryScreen", "💡 [Flow] Reading ready - payment check will control visibility")
                        // Move to ad screen (reading now loaded)
                        currentStep = FlowStep.AD
                    }
                    is PalmistryState.Error -> {
                        android.util.Log.e("PalmistryScreen", "❌ [API] Analysis failed: ${finalState.message}")
                        processingError = finalState.message
                        currentStep = FlowStep.ERROR
                    }
                    else -> {
                        // Should never happen due to filter in first{}
                        processingError = "予期しないエラーが発生しました"
                        currentStep = FlowStep.ERROR
                    }
                }
            } catch (e: Exception) {
                processingError = e.message ?: "画像処理に失敗しました"
                currentStep = FlowStep.ERROR
            }
        }
    }

    // Render appropriate screen based on current step
    when (currentStep) {
        FlowStep.PROCESSING -> {
            ProcessingLoadingScreen(hand = hand)
        }

        FlowStep.ERROR -> {
            ImageProcessingErrorScreen(
                hand = hand,
                bitmap = bitmap,
                errorMessage = processingError ?: "エラーが発生しました",
                onRetry = { onDismiss() }
               // onDismiss = { onDismiss() }
            )
        }

        FlowStep.AD -> {
            AdLoadingScreen(
                hand = hand,
                onFinished = {
                    // ✅ NEW FLOW (iOS model): API already called, just check payment for visibility
                    scope.launch {
                        val userData = userDataRepository.getUserData()
                        android.util.Log.d("PalmistryScreen", "✅ [Ad Complete] Reading already loaded - checking payment status")
                        android.util.Log.d("PalmistryScreen", "🔍 [Free Reading Check] hasUsedFreeReading = ${userData.hasUsedFreeReading}")
                        android.util.Log.d("PalmistryScreen", "🔍 [Hand Count] handsScannedInCurrentReading = ${userData.handsScannedInCurrentReading}")
                        android.util.Log.d("PalmistryScreen", "🔍 [Share Credit] hasEarnedShareReading = ${userData.hasEarnedShareReading}")
                        android.util.Log.d("PalmistryScreen", "🔍 [Purchase Check] hasPurchasedCurrentReading = ${userData.hasPurchasedCurrentReading}")

                        // Check if user can see FULL results (free limit or share credit)
                        val isWithinFreeLimit = !userData.hasUsedFreeReading && userData.handsScannedInCurrentReading < 2
                        val hasShareCredit = userData.hasEarnedShareReading && userData.handsScannedInCurrentReading < 2

                        when {
                            isWithinFreeLimit || hasShareCredit -> {
                                // FREE READING (show full results)
                                if (isWithinFreeLimit) {
                                    android.util.Log.d("PalmistryScreen", "🆓 [FREE] Within free limit (hand ${userData.handsScannedInCurrentReading + 1}/2)")
                                } else {
                                    android.util.Log.d("PalmistryScreen", "🎁 [SHARE CREDIT] Using share credit (hand ${userData.handsScannedInCurrentReading + 1}/2)")
                                }

                                // Increment hand count and navigate to full results
                                val readingCompleted = userDataRepository.incrementHandCount(wasPaid = false)
                                android.util.Log.d("PalmistryScreen", "👋 [Hand Count] Incremented to ${userData.handsScannedInCurrentReading + 1}, readingCompleted=$readingCompleted")

                                currentStep = FlowStep.RESULTS
                            }
                            userData.hasPurchasedCurrentReading -> {
                                // PURCHASED READING (show full results)
                                android.util.Log.d("PalmistryScreen", "💰 [PURCHASED] Showing full results")

                                // Increment hand count and consume if reading complete
                                val readingCompleted = userDataRepository.incrementHandCount(wasPaid = true)
                                android.util.Log.d("PalmistryScreen", "👋 [Hand Count] Incremented, readingCompleted=$readingCompleted")

                                // Consume purchase after 2nd hand
                                if (readingCompleted && userData.currentPurchaseTransactionId != null) {
                                    android.util.Log.d("PalmistryScreen", "🔄 [Purchase] Reading complete - consuming purchase")
                                    billingManager.consumePurchase(userData.currentPurchaseTransactionId!!)
                                }

                                currentStep = FlowStep.RESULTS
                            }
                            else -> {
                                // Show PAYWALL with preview sections
                                android.util.Log.d("PalmistryScreen", "💳 [PAYWALL] Showing preview + purchase option")
                                currentStep = FlowStep.PAYWALL
                            }
                        }
                    }
                }
            )
        }


        FlowStep.PAYWALL -> {
            PaywallScreen(
                hand = hand,
                processedImageBitmap = processedImageBitmap ?: bitmap,
                imageUrl = processedImageUrl ?: "",
                isAnalyzing = isAnalyzing,
                billingManager = billingManager,
                onStartAnalysis = {
                    // ✅ NEW FLOW: API already called, just increment count and navigate
                    scope.launch {
                        android.util.Log.d("PalmistryScreen", "🔓 [Paywall] User purchased - unlocking full results")

                        val userData = userDataRepository.getUserData()

                        // Increment hand count after purchase
                        val readingCompleted = userDataRepository.incrementHandCount(wasPaid = true)
                        android.util.Log.d("PalmistryScreen", "👋 [Hand Count] Incremented (paywall purchase), readingCompleted=$readingCompleted")

                        // Consume purchase after 2nd hand
                        if (readingCompleted && userData.hasPurchasedCurrentReading && userData.currentPurchaseTransactionId != null) {
                            android.util.Log.d("PalmistryScreen", "🔄 [Purchase] Reading complete - consuming purchase")
                            billingManager.consumePurchase(userData.currentPurchaseTransactionId!!)
                        }

                        currentStep = FlowStep.RESULTS
                    }
                },
                onDismiss = { onDismiss() }
            )
        }

        FlowStep.RESULTS -> {
            PalmResultsScreen(
                hand = hand,
                bitmap = processedImageBitmap ?: bitmap,
                state = viewModel.state,
                billingManager = billingManager,  // ✅ FIX: Pass BillingManager
                userDataRepository = userDataRepository,  // ✅ FIX: Pass UserDataRepository
                onDismiss = { onDismiss() },
                onCaptureOppositeHand = onCaptureOppositeHand,
                onReturnToPaywall = {
                    // ✅ NEW: Return to paywall when user declines share
                    android.util.Log.d("PalmistryScreen", "🔙 [Share] Returning to paywall")
                    currentStep = FlowStep.PAYWALL
                }
            )
        }
    }
}

/**
 * Flow steps enum
 */
private enum class FlowStep {
    PROCESSING,  // Processing image
    ERROR,       // Error screen
    AD,          // Ad screen
    PAYWALL,     // Paywall screen
    RESULTS      // Final results
}

/**
 * Processing loading screen matching iOS design
 */
@Composable
private fun ProcessingLoadingScreen(hand: String) {
    val rotationTransition = rememberInfiniteTransition(label = "palmistrySpinner")
    val rotation by rotationTransition.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1200, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "spinnerRotation"
    )

    Box(
        modifier = Modifier.fillMaxSize()
    ) {
        // White background
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(androidx.compose.ui.graphics.Color.White)
        )

        // Banner on top
        AppBanner(modifier = Modifier.align(Alignment.TopCenter))

        // Main content centered - iOS uses Spacer() for vertical centering
        Column(
            modifier = Modifier.fillMaxSize(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            // iOS: Text in title2, bold, blue
            Text(
                text = "${hand}手のひらを解析中...",
                style = MaterialTheme.typography.titleLarge.copy(
                    color = androidx.compose.ui.graphics.Color(0xFF007AFF), // iOS blue
                    fontWeight = androidx.compose.ui.text.font.FontWeight.Bold,
                    fontFamily = com.example.palmistryshowcase.theme.KozGoPro
                )
            )

            Spacer(modifier = Modifier.height(20.dp)) // iOS VStack spacing: 20

            // iOS: ProgressView with label and gray tint
            Image(
                painter = painterResource(id = R.drawable.spin),
                contentDescription = "Loading spinner",
                modifier = Modifier
                    .size(50.dp)
                    .rotate(rotation)
            )

            Spacer(modifier = Modifier.height(20.dp))

            // iOS: ProgressView label text
            Text(
                text = "AI があなたの手のひらを分析しています…",
                style = MaterialTheme.typography.bodyMedium.copy(
                    color = androidx.compose.ui.graphics.Color.Gray,
                    fontFamily = com.example.palmistryshowcase.theme.KozGoPro
                ),
                textAlign = TextAlign.Center
            )
        }
    }
}

/**
 * Helper function to download image from URL
 */
private suspend fun downloadImageFromUrl(url: String): Bitmap = withContext(Dispatchers.IO) {
    val connection = java.net.URL(url).openConnection() as java.net.HttpURLConnection
    connection.doInput = true
    connection.connect()
    val input = connection.inputStream
    android.graphics.BitmapFactory.decodeStream(input)
}
