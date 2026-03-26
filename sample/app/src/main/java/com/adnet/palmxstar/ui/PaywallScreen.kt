// ============================================================================
// PaywallScreen.kt - Paywall with image and analysis trigger
// ============================================================================
package com.example.palmistryshowcase.ui

import android.graphics.Bitmap
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBackIos
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.tooling.preview.Preview
import com.example.palmistryshowcase.theme.KozGoPro
import com.example.palmistryshowcase.R
import androidx.compose.ui.draw.shadow
import com.example.palmistryshowcase.billing.BillingManager
import com.example.palmistryshowcase.billing.PurchaseResult
import androidx.compose.ui.platform.LocalContext
import androidx.activity.ComponentActivity
import androidx.compose.runtime.collectAsState
import androidx.compose.animation.core.*
import androidx.compose.ui.draw.rotate


@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PaywallScreen(
    hand: String,
    processedImageBitmap: Bitmap,
    imageUrl: String,
    isAnalyzing: Boolean,
    billingManager: BillingManager,
    onStartAnalysis: () -> Unit,
    onDismiss: () -> Unit
) {
    // ✅ FIX: Context and purchase state
    val context = LocalContext.current
    val activity = context as? ComponentActivity
    val purchaseResult by billingManager.purchaseResult.collectAsState()
    val productDetails by billingManager.productDetails.collectAsState()
    val rotationTransition = rememberInfiniteTransition(label = "paywallSpinner")
    val rotation by rotationTransition.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1200, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "spinnerRotation"
    )

    // ✅ FIX: Error/success messages
    var errorMessage by remember { mutableStateOf<String?>(null) }

    // ✅ FIX: Handle purchase results
    LaunchedEffect(purchaseResult) {
        when (val result = purchaseResult) {
            is PurchaseResult.Success -> {
                android.util.Log.d("PaywallScreen", "✅ Purchase successful, starting analysis")
                billingManager.resetPurchaseResult()
                onStartAnalysis()
            }
            is PurchaseResult.Error -> {
                android.util.Log.e("PaywallScreen", "❌ Purchase error: ${result.message}")
                errorMessage = result.message
                billingManager.resetPurchaseResult()
            }
            PurchaseResult.Cancelled -> {
                android.util.Log.d("PaywallScreen", "🚫 Purchase cancelled")
                billingManager.resetPurchaseResult()
            }
            null -> { /* No action */ }
        }
    }

    // ✅ Unified color scheme
    val gradientColors = listOf(Color(0xFF7C3D9E), Color(0xFFC85BA2))
    val accentColor = Color.White


    Box(modifier = Modifier.fillMaxSize()) {
        // ✅ Background image
        Image(
            painter = painterResource(id = R.drawable.background_paywall),
            contentDescription = "Paywall Background",
            modifier = Modifier.fillMaxSize(),
            contentScale = ContentScale.Crop
        )

        Scaffold(
            containerColor = Color.Transparent,
            topBar = {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 60.dp, start = 8.dp)
                        .clickable { onDismiss() }
                ) {
//                    Icon(
//                        imageVector = Icons.Default.ArrowBackIos,
//                        contentDescription = "Back",
//                        tint = accentColor,
//                        modifier = Modifier.size(30.dp)
//                    )
//                    Text(
//                        text = "戻る",
//                        color = accentColor,
//                        fontFamily = KozGoPro,
//                        fontWeight = FontWeight.Bold,
//                        fontSize = 15.sp,
//                    )
                }
            }
        ) { paddingValues ->
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(paddingValues)
                    .verticalScroll(rememberScrollState()),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                // ✅ FIX: Increased spacing to prevent title overlapping banner
                Spacer(modifier = Modifier.height(100.dp)) // Was 20.dp

                // Title
                Text(
                    text = "${hand}手のひら",
                    color = accentColor,
                    fontFamily = KozGoPro,
                    fontWeight = FontWeight.Bold,
                    fontSize = 18.sp
                )

                Spacer(modifier = Modifier.height(10.dp))

                // ✅ FIX: Removed white box, matched iOS dimensions (height: 260, scaledToFit)
                // OLD CODE (commented for reference):
                // - White background box with shadow and padding
                // - .fillMaxWidth(0.95f).height(210.dp) with Crop
                Image(
                    bitmap = processedImageBitmap.asImageBitmap(),
                    contentDescription = "Processed palm",
                    modifier = Modifier
                        .height(260.dp) // Match iOS: 260
                        .fillMaxWidth()
                        .padding(horizontal = 50.dp) // Match iOS horizontal padding
                        .clip(RoundedCornerShape(16.dp)), // Match iOS: 16dp corner radius
                    contentScale = ContentScale.Crop // Match iOS: scaledToFit
                )

                Spacer(modifier = Modifier.height(20.dp))

                if (isAnalyzing) {
                    // ✅ FIX: Loading state - matched to iOS design
                    // iOS: White background, blue text, gray spinner, simpler message
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(20.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 40.dp)
                    ) {
                        Text(
                            text = "${hand}手のひらを解析中...",
                            color = Color(0xFF056FB8), // Match iOS blue
                            fontFamily = KozGoPro,
                            fontWeight = FontWeight.Bold,
                            fontSize = 22.sp,
                            textAlign = TextAlign.Center
                        )
                        Image(
                            painter = painterResource(id = R.drawable.spin),
                            contentDescription = "Loading spinner",
                            modifier = Modifier
                                .size(45.dp)
                                .rotate(rotation)
                        )
                        Text(
                            text = "AI があなたの手のひらを分析しています…",
                            color = Color.Gray,
                            fontFamily = KozGoPro,
                            fontSize = 14.sp,
                            textAlign = TextAlign.Center
                        )
                    }
                } else {
                    // Paywall content
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(13.dp),
                        modifier = Modifier.padding(horizontal = 40.dp)
                    ) {
                        Text(
                            text = "AIがあなたの手相を解析しました",
                            color = Color.White,
                            fontFamily = KozGoPro,
                            fontWeight = FontWeight.Bold,
                            fontSize = 16.sp,
                            textAlign = TextAlign.Center
                        )

                        Text(
                            text = "この写真ではM字や丘の特大ふくらみなどの強いサインは目立たない印象。全体としては穏やかで、地に足ついた性格と、協調性が持ち味のタイプかも。",
                            color = Color.White,
                            fontFamily = KozGoPro,
                            fontSize = 12.sp,
                            textAlign = TextAlign.Justify,
                            lineHeight = 22.sp
                        )

                        Spacer(modifier = Modifier.height(1.dp))
                        Text(
                            text = "もしよろしければ生命線・知能線・感情線・運命線を詳しく解析しますがいかがですか？",
                            color = Color.White,
                            fontFamily = KozGoPro,
                            fontSize = 12.sp,
                            textAlign = TextAlign.Justify,
                            lineHeight = 22.sp
                        )


                        // ✅ FIX: Start analysis button with Google Play Billing
                        Image(
                            painter = painterResource(id = R.drawable.button_buy),
                            contentDescription = "buy button",
                            modifier = Modifier
                                .fillMaxWidth()
                                .aspectRatio(4.3f) // Adjust ratio based on image dimensions
                                .clickable {
                                    if (activity != null) {
                                        android.util.Log.d("PaywallScreen", "🛒 Launching purchase flow")
                                        billingManager.launchPurchaseFlow(activity)
                                    } else {
                                        android.util.Log.e("PaywallScreen", "❌ Activity is null, cannot launch purchase")
                                        errorMessage = "購入を開始できませんでした"
                                    }
                                },
                            contentScale = ContentScale.Fit
                        )

                        // ✅ FIX: Display error message if purchase fails
                        errorMessage?.let { error ->
                            Text(
                                text = error,
                                color = Color(0xFFFF6B6B),
                                fontFamily = KozGoPro,
                                fontSize = 12.sp,
                                textAlign = TextAlign.Center,
                                modifier = Modifier.padding(top = 8.dp)
                            )
                        }

                        // ✅ FIX: Removed price text to match iOS
                        // OLD CODE (commented for reference):
                        // productDetails?.let { product ->
                        //     product.oneTimePurchaseOfferDetails?.let { offer ->
                        //         Text(
                        //             text = "価格: ${offer.formattedPrice}",
                        //             color = Color.White,
                        //             fontFamily = KozGoPro,
                        //             fontSize = 11.sp,
                        //             textAlign = TextAlign.Center
                        //         )
                        //     }
                        // }

                        Spacer(modifier = Modifier.height(5.dp))

                        Text(
                            text = "TOPへ戻る",
                            color = Color(0xFFB38C37),
                            fontFamily = KozGoPro,
                            fontWeight = FontWeight.Bold,
                            fontSize = 13.sp,
                            modifier = Modifier.clickable { onDismiss() }
                        )

                    }
                }

                Spacer(modifier = Modifier.height(40.dp))
            }
        }
        // Banner on top
        AppBanner(modifier = Modifier.align(Alignment.TopCenter))
    }
}

@Composable
private fun FeatureItem(text: String) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Start
    ) {
        Text(
            text = text,
            fontFamily = KozGoPro,
            fontSize = 14.sp,
            fontWeight = FontWeight.Medium
        )
    }
}

// ============================================================================
// Preview - PaywallScreen.kt
// ============================================================================
// ✅ FIX: Preview commented out - requires BillingManager which can't be mocked in preview
// @Preview(
//     name = "Paywall Screen",
//     showBackground = true,
//     backgroundColor = 0xFFFFFFFF
// )
// @Composable
// fun PreviewPaywallScreen() {
//     val dummyBitmap = Bitmap.createBitmap(400, 600, Bitmap.Config.ARGB_8888)
//     PaywallScreen(
//         hand = "左",
//         processedImageBitmap = dummyBitmap,
//         imageUrl = "",
//         isAnalyzing = false,
//         billingManager = ???, // Can't instantiate in preview
//         onStartAnalysis = {},
//         onDismiss = {}
//     )
// }
