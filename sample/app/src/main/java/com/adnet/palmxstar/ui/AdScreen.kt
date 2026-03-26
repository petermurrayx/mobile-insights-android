// ============================================================================
// AdLoadingScreen.kt - iOS-style tall ad loading layout
// ============================================================================
package com.example.palmistryshowcase.ui

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import com.example.palmistryshowcase.theme.KozGoPro
import kotlinx.coroutines.delay
import com.example.palmistryshowcase.R
import com.example.palmistryshowcase.util.AdMobManager
import com.example.palmistryshowcase.util.AdLoadState
import com.google.android.gms.ads.nativead.NativeAdView
import android.widget.ImageView
import android.widget.TextView
import androidx.compose.ui.draw.shadow
import androidx.compose.foundation.layout.BoxWithConstraints
import kotlin.math.min
import androidx.compose.ui.draw.rotate
import androidx.compose.animation.core.*
// 🔍 MARKED: Updated AdLoadingScreen to use real AdMob native ads
@Composable
fun AdLoadingScreen(
    hand: String,
    onFinished: () -> Unit,
    // 🚀 TODO: Add these parameters when implementing in-app purchases
    // processedImageUrl: String? = null,
    // viewModel: PalmFetcherViewModel? = null,
    // onApiCallStarted: (() -> Unit)? = null
) {
    val context = LocalContext.current
    val adManager = remember { AdMobManager.getInstance(context) }
    val adState by adManager.adState.collectAsState()

    var progress by remember { mutableStateOf(0f) }
    var isLoading by remember { mutableStateOf(true) }

    // Rotation animation for spinner
    val infiniteTransition = rememberInfiniteTransition(label = "spinner")
    val rotation by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1200, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "spinnerRotation"
    )

    // 🚀 OPTIMIZATION TODO: When Google Play Billing is implemented, add purchase check here
    // This matches iOS behavior where purchased users get API results during the ad
    //
    // Example implementation:
    // LaunchedEffect(Unit) {
    //     // Check if user has purchased (requires Google Play Billing integration)
    //     if (hasPurchased() && processedImageUrl != null && viewModel != null) {
    //         android.util.Log.d("AdScreen", "User has purchased - calling API during ad")
    //         onApiCallStarted?.invoke()
    //         viewModel.analyzePalmWithUrl(processedImageUrl, hand)
    //     }
    // }
    //
    // Benefits:
    // - API call happens in parallel with ad display (5-6 second ad duration)
    // - Results are ready immediately when ad finishes
    // - Better UX for paying customers

    // Start loading ad on launch
    LaunchedEffect(Unit) {
        adManager.ensureLoaded()
    }
    // Simulate loading animation
    LaunchedEffect(Unit) {
        while (progress < 1f) {
            delay(100)
            progress += 0.02f
        }
        delay(500)
        isLoading = false
        delay(1000)
        onFinished()
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.White),
        contentAlignment = Alignment.TopCenter
    ) {
        // Add banner at the top (matches other screens)
        AppBanner(modifier = Modifier.align(Alignment.TopCenter))

        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier
                .padding(horizontal = 32.dp)
                .padding(top = 90.dp) // Increased to account for banner height
        ) {
            Spacer(modifier = Modifier.height(35.dp))

            // 🖐 Hand title
            Text(
                text = if (hand == "左") "左手のひら" else "右手のひら",
                color = Color(0xFF056FB8),
                fontFamily = KozGoPro,
                fontWeight = FontWeight.Bold,
                fontSize = 20.sp
            )

            Spacer(modifier = Modifier.height(18.dp))

            // 📺 Ad image/native ad (matches text width, height = min(100%, width * 1.25))
            BoxWithConstraints(
                modifier = Modifier.fillMaxWidth()
            ) {
                val availableWidth = maxWidth
                val availableHeight = maxHeight

                // Height = min(100% of height, width × 1.25)
                val adWidth = availableWidth
                val adHeight = min(
                    (availableHeight * 1.00f).value,
                    (adWidth * 1.25f).value
                ).dp

                Box(
                    modifier = Modifier
                        .width(adWidth)
                        .height(adHeight)
                        .align(Alignment.Center)
                        .shadow(
                            elevation = 8.dp, // Match iOS: radius 8
                            shape = RoundedCornerShape(12.dp), // Match iOS: cornerRadius 12
                            ambientColor = Color.Black.copy(alpha = 0.1f), // Match iOS: black opacity 0.1
                            spotColor = Color.Black.copy(alpha = 0.1f)
                        )
                        .border(
                            width = 1.dp,
                            color = Color.Red,
                            shape = RoundedCornerShape(12.dp)
                        )
                        .clip(RoundedCornerShape(12.dp)) // Match iOS: cornerRadius 12
                        .background(Color.White), // Match iOS: white background
                    contentAlignment = Alignment.Center
                ) {
                    // 🔍 MARKED: Display native ad when loaded, otherwise show dummy image
                    when (adState) {
                        is AdLoadState.Loaded -> {
                            val nativeAd = (adState as AdLoadState.Loaded).ad
                            AndroidView(
                                factory = { context ->
                                    val adView = android.view.LayoutInflater.from(context)
                                        .inflate(R.layout.native_ad_layout, null) as NativeAdView

                                    // Populate native ad
                                    adView.mediaView = adView.findViewById(R.id.ad_media)
                                    adView.headlineView = adView.findViewById(R.id.ad_headline)
                                    adView.bodyView = adView.findViewById(R.id.ad_body)
                                    adView.callToActionView =
                                        adView.findViewById(R.id.ad_call_to_action)
                                    adView.iconView = adView.findViewById(R.id.ad_icon)

                                    nativeAd.headline?.let {
                                        (adView.headlineView as? TextView)?.text = it
                                    }
                                    nativeAd.body?.let {
                                        (adView.bodyView as? TextView)?.text = it
                                    }
                                    nativeAd.callToAction?.let {
                                        (adView.callToActionView as? TextView)?.text = it
                                    }
                                    nativeAd.icon?.let {
                                        (adView.iconView as? ImageView)?.setImageDrawable(it.drawable)
                                    }

                                    adView.setNativeAd(nativeAd)
                                    adView
                                },
                                modifier = Modifier.matchParentSize()
                            )
                        }

                        else -> {
                            // Show a "Searching for ad..." message while loading or on failure
                            Box(
                                modifier = Modifier.matchParentSize(),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = "広告を検索中…",
                                    color = Color.Gray,
                                    fontFamily = KozGoPro,
                                    fontSize = 16.sp,
                                    textAlign = TextAlign.Center
                                )
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            BoxWithConstraints(
                modifier = Modifier.fillMaxWidth(),
                contentAlignment = Alignment.Center
            ) {
                val barWidth = if (maxWidth < 260.dp) maxWidth else 260.dp
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .width(barWidth)
                            .height(8.dp)
                            .clip(RoundedCornerShape(percent = 50))
                            .background(Color(0xFFECECF6))
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth(progress)
                                .height(8.dp)
                                .clip(RoundedCornerShape(percent = 50))
                                .background(Color(0xFFB5BAC9))
                        )
                    }
                    // Spinning wheel using spin.png
                    Image(
                        painter = painterResource(id = R.drawable.spin),
                        contentDescription = "Loading spinner",
                        modifier = Modifier
                            .size(45.dp)
                            .rotate(rotation)
                    )
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            // Text section
            Column(
                horizontalAlignment = Alignment.Start,
                verticalArrangement = Arrangement.spacedBy(7.dp)
            ) {
                Text(
                    text = "少々お待ちください。",
                    color = Color.Black,
                    fontFamily = KozGoPro,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = "AI があなたの手相に隠された真実を解析しています…",
                    color = Color.Black,
                    fontFamily = KozGoPro,
                    fontSize = 15.sp,
                    textAlign = TextAlign.Start,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = "(CM の後にあなたの手相結果が表示されます…)",
                    color = Color.Black,
                    fontFamily = KozGoPro,
                    fontSize = 15.sp,
                    textAlign = TextAlign.Start,
                    fontWeight = FontWeight.Bold


                )
            }

            Spacer(modifier = Modifier.height(24.dp))
        }
    }
}
