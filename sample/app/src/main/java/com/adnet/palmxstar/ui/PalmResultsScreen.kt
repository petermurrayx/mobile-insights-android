// ============================================================================
// PalmResultsScreen.kt - Display parsed palm reading results with sections
// ============================================================================
package com.example.palmistryshowcase.ui


import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.palmistryshowcase.data.PalmSection
import com.example.palmistryshowcase.data.parsePalmReading
import com.example.palmistryshowcase.theme.KozGoPro
import com.example.palmistryshowcase.viewmodel.PalmistryState
import android.graphics.Bitmap
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Lightbulb
import androidx.compose.material.icons.filled.Psychology
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.TrendingUp
import androidx.compose.material.icons.filled.ArrowBackIos
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.painterResource
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.delay
import com.example.palmistryshowcase.R
import android.content.ContentValues
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.provider.MediaStore
import android.widget.Toast
import androidx.compose.ui.platform.LocalContext
import androidx.core.content.FileProvider
import java.io.File
import java.io.FileOutputStream
import android.graphics.Canvas
import androidx.compose.ui.platform.ComposeView
import android.app.Activity
import android.content.ContextWrapper
import android.view.ViewGroup
import android.widget.FrameLayout
import androidx.compose.animation.core.*
import androidx.compose.ui.draw.rotate
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.os.Build



@Composable
fun rememberSaveShareHandler(
    hand: String,
    bitmap: Bitmap,
    sections: List<PalmSection>,
    context: Context = LocalContext.current,
    onShareSheetClosed: () -> Unit = {}  // ✅ NEW: Callback when share sheet closes
): SaveShareHandler {
    return remember(hand, bitmap, sections, onShareSheetClosed) {
        SaveShareHandler(hand, bitmap, sections, context, onShareSheetClosed)
    }
}

class SaveShareHandler(
    private val hand: String,
    private val bitmap: Bitmap,
    private val sections: List<PalmSection>,
    private val context: Context,
    private val onShareSheetClosed: () -> Unit = {}  // ✅ NEW: Callback when share sheet closes
) {
    private fun generateFullContentSnapshot(): Bitmap? {
        val activity = context.findActivity()
        if (activity == null) {
            android.util.Log.e("DownloadDebug", "Unable to locate Activity for screenshot capture")
            return null
        }

        val rootView = activity.findViewById<ViewGroup>(android.R.id.content)
        if (rootView == null) {
            android.util.Log.e("DownloadDebug", "Root content view is null; cannot capture screenshot")
            return null
        }

        val tempContainer = FrameLayout(context).apply {
            layoutParams = ViewGroup.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT
            )
            visibility = android.view.View.INVISIBLE
        }
        val composeView = ComposeView(context)
        tempContainer.addView(composeView)
        rootView.addView(tempContainer)

        return try {
            composeView.setContent {
                FullContentSnapshot(
                    hand = hand,
                    bitmap = bitmap,
                    sections = sections
                )
            }

            val availableWidth = rootView.width.takeIf { it > 0 }
                ?: context.resources.displayMetrics.widthPixels
            val widthSpec = android.view.View.MeasureSpec.makeMeasureSpec(
                availableWidth,
                android.view.View.MeasureSpec.EXACTLY
            )
            val heightSpec = android.view.View.MeasureSpec.makeMeasureSpec(
                0,
                android.view.View.MeasureSpec.UNSPECIFIED
            )

            tempContainer.measure(widthSpec, heightSpec)
            tempContainer.layout(0, 0, tempContainer.measuredWidth, tempContainer.measuredHeight)

            val width = composeView.measuredWidth
            val height = composeView.measuredHeight
            val screenshotBitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
            val canvas = Canvas(screenshotBitmap)
            composeView.draw(canvas)
            screenshotBitmap
        } catch (e: Exception) {
            android.util.Log.e("DownloadDebug", "Snapshot generation failed: ${e.message}", e)
            null
        } finally {
            rootView.removeView(tempContainer)
        }
    }

    // Download: Save full screenshot to gallery using MediaStore
    fun downloadFullScreenshot() {
        val fullScreenshot = generateFullContentSnapshot()

        if (fullScreenshot == null) {
            Toast.makeText(
                context,
                "スクリーンショットの生成に失敗しました",
                Toast.LENGTH_SHORT
            ).show()
            return
        }

        try {
            val fileName = "palm_reading_full_${System.currentTimeMillis()}.jpg"

            // Use MediaStore API for Android 10+ (no permission needed)
            val contentValues = ContentValues().apply {
                put(MediaStore.MediaColumns.DISPLAY_NAME, fileName)
                put(MediaStore.MediaColumns.MIME_TYPE, "image/jpeg")
                put(MediaStore.MediaColumns.RELATIVE_PATH, "Pictures/InsightsApp")
            }

            val resolver = context.contentResolver
            val imageUri = resolver.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, contentValues)

            if (imageUri == null) {
                Toast.makeText(
                    context,
                    "画像の保存に失敗しました",
                    Toast.LENGTH_SHORT
                ).show()
                return
            }

            android.util.Log.d("DownloadDebug", "💾 Saving to MediaStore: $imageUri")

            // Write the bitmap to the MediaStore URI
            resolver.openOutputStream(imageUri)?.use { outputStream ->
                fullScreenshot.compress(Bitmap.CompressFormat.JPEG, 95, outputStream)
                outputStream.flush()
            }

            android.util.Log.d("DownloadDebug", "✅ Saved successfully to gallery!")

            Toast.makeText(
                context,
                "鑑定結果を保存しました",
                Toast.LENGTH_SHORT
            ).show()

        } catch (e: Exception) {
            android.util.Log.e("DownloadDebug", "💥 Error: ${e.message}", e)
            Toast.makeText(
                context,
                "保存に失敗しました: ${e.message}",
                Toast.LENGTH_SHORT
            ).show()
        }
    }

    // Share: Original palm image + text + link
    // In your SaveShareHandler class

    // ✅ NEW: Prepare share intent with EXTRA_CHOSEN_COMPONENT tracking
    fun prepareShareIntent(): Intent? {
        return try {
            android.util.Log.d("ShareDebug", "🚀 Preparing share intent with choice tracking")

            // 1. Prepare the image URI
            val shareImage = android.graphics.BitmapFactory.decodeResource(
                context.resources,
                R.drawable.image_share
            )
            val cachePath = File(context.cacheDir, "images")
            cachePath.mkdirs()
            val file = File(cachePath, "share_${System.currentTimeMillis()}.jpg")
            val outputStream = FileOutputStream(file)
            shareImage.compress(Bitmap.CompressFormat.JPEG, 95, outputStream)
            outputStream.close()
            val imageUri: Uri = FileProvider.getUriForFile(
                context,
                "${context.packageName}.fileprovider",
                file
            )
            android.util.Log.d("ShareDebug", "🔗 Image URI: $imageUri")

            // 2. Prepare share text
            val adviceSection = sections.find { it.title == "まとめとアドバイス" }
            val adviceText = adviceSection?.content ?: """
手相占いの結果を一部シェアしますね。全体的に、元気を出す努力と地道な積み重ねで運気が安定していくタイプ。挫折しても諦めず、一歩ずつ進むことで力がつくよ。睡眠・休憩を大切にして、感情の波をうまく活かして周囲と良い関係を保つと、運気はさらに上昇します。笑顔を忘れずにね！
    """.trimIndent()

            val appUrl = "https://play.google.com/store/apps/details?id=com.example.palmistryshowcase"
            val shareText = """
みんなもショップからインストールしてAI手相をやってみてね♡

【まとめとアドバイス】
$adviceText

$appUrl
    """.trimIndent()
            android.util.Log.d("ShareDebug", "📝 Share text: $shareText")

            // 3. Create explicit broadcast receiver intent for tracking app selection
            // IMPORTANT: Use explicit component name, not action, to ensure delivery
            val receiverIntent = Intent(context, com.example.palmistryshowcase.receiver.ShareChoiceReceiver::class.java)

            // 4. Create PendingIntent (flags for Android 12+ compatibility)
            // MUST be MUTABLE so system can add EXTRA_CHOSEN_COMPONENT
            val flags = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_MUTABLE
            } else {
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_MUTABLE
            }
            val pendingIntent = PendingIntent.getBroadcast(
                context,
                0,
                receiverIntent,
                flags
            )

            android.util.Log.d("ShareDebug", "🔔 Created PendingIntent for choice tracking")

            // 5. Create the share intents
            val imageIntent = Intent().apply {
                action = Intent.ACTION_SEND
                putExtra(Intent.EXTRA_STREAM, imageUri)
                type = "image/jpeg"
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }

            val textIntent = Intent().apply {
                action = Intent.ACTION_SEND
                putExtra(Intent.EXTRA_TEXT, shareText)
                type = "text/plain"
            }

            // 6. Create chooser with EXTRA_CHOSEN_COMPONENT tracking
            Intent.createChooser(textIntent, "手相を共有").apply {
                putExtra(Intent.EXTRA_INITIAL_INTENTS, arrayOf(imageIntent))
                // Add PendingIntent to track when user selects an app (Android 22+)
                putExtra(Intent.EXTRA_CHOSEN_COMPONENT_INTENT_SENDER, pendingIntent.intentSender)
                android.util.Log.d("ShareDebug", "✅ Added EXTRA_CHOSEN_COMPONENT_INTENT_SENDER")
            }

        } catch (e: Exception) {
            android.util.Log.e("ShareDebug", "💥 Error preparing intent: ${e.message}", e)
            Toast.makeText(
                context,
                "共有に失敗しました: ${e.message}",
                Toast.LENGTH_LONG
            ).show()
            null
        }
    }

    // Share: Original palm image + text + link (legacy method for non-popup shares)
    fun shareWithText() {
        val shareIntent = prepareShareIntent()
        if (shareIntent != null) {
            android.util.Log.d("ShareDebug", "🎯 Launching share chooser...")
            context.startActivity(shareIntent)
        }
    }

}

private tailrec fun Context.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}


// Full content snapshot view (mirrors iOS SnapshotContent)
@Composable
private fun FullContentSnapshot(
    hand: String,
    bitmap: Bitmap,
    sections: List<PalmSection>
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(Color.White)
            .padding(vertical = 24.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            text = "🔮 ${hand}手のひらの鑑定結果 🔮",
            color = Color(0xFF8857A1),
            fontFamily = KozGoPro,
            fontWeight = FontWeight.Bold,
            fontSize = 22.sp,
            textAlign = TextAlign.Center,
            modifier = Modifier.padding(horizontal = 40.dp)
        )

        Spacer(modifier = Modifier.height(20.dp))

        Image(
            bitmap = bitmap.asImageBitmap(),
            contentDescription = "Palm image",
            modifier = Modifier
                .height(220.dp)
                .padding(horizontal = 50.dp)
                .clip(RoundedCornerShape(20.dp))
                .shadow(
                    elevation = 15.dp,
                    shape = RoundedCornerShape(20.dp),
                    spotColor = Color.Black.copy(alpha = 0.3f)
                ),
            contentScale = ContentScale.Fit
        )

        Spacer(modifier = Modifier.height(10.dp))

        sections.forEach { section ->
            PalmSectionCard(
                section = section,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 8.dp)
            )
        }

        Spacer(modifier = Modifier.height(40.dp))
    }
}


@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PalmResultsScreen(
    hand: String,
    bitmap: Bitmap,
    state: StateFlow<PalmistryState>, // ✅ only this, no ViewModel needed
    billingManager: com.example.palmistryshowcase.billing.BillingManager,
    userDataRepository: com.example.palmistryshowcase.data.UserDataRepository,
    onDismiss: () -> Unit,
    onCaptureOppositeHand: (String) -> Unit = {},
    onReturnToPaywall: () -> Unit = {}  // ✅ NEW: Navigate back to paywall from share popup
) {
    val currentState by state.collectAsState()
    val rotationTransition = rememberInfiniteTransition(label = "resultsSpinner")
    val rotation by rotationTransition.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1200, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "spinnerRotation"
    )

    // ✅ NOTE: Purchase consumption now handled in PalmistryScreen after incrementHandCount()
    // This ensures purchase is consumed only after 2nd hand, not after 1st hand

    // ✅ Share popup state
    var showSharePopup by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()

    // ✅ NEW: Check if user came from share button, show popup after 3 seconds
    LaunchedEffect(Unit) {
        val isFromShareButton = userDataRepository.isComingFromShareButton()
        android.util.Log.d("PalmResultsScreen", "🎁 [Share] isComingFromShareButton = $isFromShareButton")

        if (isFromShareButton) {
            android.util.Log.d("PalmResultsScreen", "⏳ [Share] Waiting 3 seconds before showing popup...")
            kotlinx.coroutines.delay(3000) // Wait 3 seconds
            android.util.Log.d("PalmResultsScreen", "✅ [Share] Showing popup now")
            showSharePopup = true

            // Clear the flag now that popup is shown
            userDataRepository.setComingFromShareButton(false)
            android.util.Log.d("PalmResultsScreen", "🔄 [Share] Cleared isComingFromShareButton flag")
        }
    }

    // ✅ Extract sections EARLY
    val sections = remember(currentState) {
        when (val s = currentState) {
            is PalmistryState.Success -> parsePalmReading(s.result)
            else -> emptyList()
        }
    }

    // ✅ NEW: ActivityResultLauncher to detect when share sheet closes
    // Credit granting is handled by ShareChoiceReceiver (triggered when user selects an app)
    // Check if credit was granted, and only return to paywall if not
    val shareLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult()
    ) { result ->
        android.util.Log.d("PalmResultsScreen", "🎁 [Share] Share sheet closed")
        android.util.Log.d("PalmResultsScreen", "   Result code: ${result.resultCode} (RESULT_OK=-1, RESULT_CANCELED=0)")

        // Check if user earned share credit
        scope.launch {
            val hasEarned = userDataRepository.hasEarnedShareReading()
            android.util.Log.d("PalmResultsScreen", "🔍 [Share] hasEarnedShareReading = $hasEarned")

            if (hasEarned) {
                // User selected an app and earned credit - STAY on results!
                android.util.Log.d("PalmResultsScreen", "✅ [Share] Credit earned - staying on results screen")
            } else {
                // User closed without selecting - return to paywall
                android.util.Log.d("PalmResultsScreen", "🔙 [Share] No credit earned - returning to paywall")
                onReturnToPaywall()
            }
        }
    }

    // ✅ Create handler HERE (now it has access to sections and launcher)
    val handler = rememberSaveShareHandler(
        hand = hand,
        bitmap = bitmap,
        sections = sections,
        onShareSheetClosed = {
            android.util.Log.d("PalmResultsScreen", "🎁 [Share] Sheet closed callback (not used with launcher)")
        }
    )


    val gradientColors = if (hand == "左") {
        listOf(Color(0xFF3ABEE3), Color(0xFF4169C8))
    } else {
        listOf(Color(0xFFC85BA2), Color(0xFF7C3D9E))
    }
    val accentColor = gradientColors.first()

    Box(modifier = Modifier.fillMaxSize()) {
        val oppositeHand = if (hand == "左") "右" else "左"
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.White)
        )

       // AppBanner(modifier = Modifier.align(Alignment.TopCenter))

        Scaffold(
            containerColor = Color.Transparent,
            topBar = {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 50.dp, start = 8.dp)  // ✅ FIX: Increased from 5.dp to 50.dp to avoid banner overlap
                        .clickable { onCaptureOppositeHand(oppositeHand) }
                ) {
                    Icon(
                        imageVector = Icons.Filled.ArrowBackIos,
                        contentDescription = "Back",
                        tint = Color(0xFF2D6FB7),
                        modifier = Modifier
                            .size(20.dp)
                            .padding(start = 4.dp)
                    )
                    Text(
                        text = "  " + if (hand == "左") "右手を撮影" else "左手を撮影",
                        color = Color(0xFF2D6FB7),
                        fontFamily = KozGoPro,
                        fontWeight = FontWeight.Bold,
                        fontSize = 15.sp,
                    )

                    Spacer(modifier = Modifier.weight(1f))

                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Image(
                            painter = painterResource(id = R.drawable.icon_download),
                            contentDescription = "Download",
                            modifier = Modifier
                                .size(30.dp)
                                .clickable { handler.downloadFullScreenshot() },
                            contentScale = ContentScale.Fit
                        )
//    Remove by request
//                        Image(
//                            painter = painterResource(id = R.drawable.icon_share),
//                            contentDescription = "Share",
//                            modifier = Modifier
//                                .size(30.dp)
//                                .clickable { handler.shareWithText() },
//                            contentScale = ContentScale.Fit
//                        )
                    }
                    Text("    ")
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
                Spacer(modifier = Modifier.height(40.dp))

//                Text(
//                    text = "${hand}手のひら",
//                    color = accentColor,
//                    fontFamily = KozGoPro,
//                    fontWeight = FontWeight.Bold,
//                    fontSize = 24.sp
//                )
//
//                Spacer(modifier = Modifier.height(24.dp))

//                Image(
//                    bitmap = bitmap.asImageBitmap(),
//                    contentDescription = "Palm image",
//                    modifier = Modifier
//                        .fillMaxWidth()
//                        .padding(horizontal = 40.dp)
//                        .aspectRatio(0.75f)
//                        .clip(RoundedCornerShape(12.dp)),
//                    contentScale = ContentScale.Crop
//                )

               // ✅ FIX: Removed palm photo from results screen to match iOS
               // Image(
               //     bitmap = bitmap.asImageBitmap(),
               //     contentDescription = "Palm image",
               //     modifier = Modifier
               //         .height(220.dp)
               //         .padding(horizontal = 50.dp)
               //         .clip(RoundedCornerShape(20.dp))
               //         .shadow(
               //             elevation = 15.dp,
               //             shape = RoundedCornerShape(20.dp),
               //             spotColor = Color.Black.copy(alpha = 0.3f)
               //         ),
               //     contentScale = ContentScale.Fit
               // )

                Spacer(modifier = Modifier.height(20.dp)) // Reduced from 32dp since no image

                when (val s = currentState) {
                    // ✅ FIX: Handle Idle state
                    is PalmistryState.Idle -> {
                        Text(
                            text = "準備中...",
                            color = accentColor,
                            fontFamily = KozGoPro,
                            fontSize = 16.sp
                        )
                    }

                    // ✅ FIX: Handle PaywallRequired state
                    is PalmistryState.PaywallRequired -> {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(16.dp)
                        ) {
                            Text(
                                text = "購入が必要です",
                                color = accentColor,
                                fontFamily = KozGoPro,
                                fontWeight = FontWeight.Bold,
                                fontSize = 18.sp,
                                textAlign = TextAlign.Center
                            )
                            Button(
                                onClick = { onDismiss() },
                                colors = ButtonDefaults.buttonColors(containerColor = accentColor)
                            ) {
                                Text("戻る")
                            }
                        }
                    }

                    is PalmistryState.Loading -> {
                        // Match PhotoPicker loading screen exactly
                        Column(
                            modifier = Modifier.fillMaxSize(),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Center
                        ) {
                            Image(
                                painter = painterResource(id = R.drawable.spin),
                                contentDescription = "Loading spinner",
                                modifier = Modifier
                                    .size(45.dp)
                                    .rotate(rotation)
                            )
                            Spacer(modifier = Modifier.height(24.dp))
                            Text(
                                text = "${hand}手のひらを解析中...",
                                color = accentColor,
                                fontFamily = KozGoPro,
                                fontWeight = FontWeight.Bold,
                                fontSize = 18.sp,
                                textAlign = TextAlign.Center
                            )
                            Spacer(modifier = Modifier.height(16.dp))
                            Text(
                                text = "AIがあなたの手のひらを分析しています...\n少々お待ちください。",
                                color = Color(0xFF6B7280),
                                fontFamily = KozGoPro,
                                fontSize = 14.sp,
                                textAlign = TextAlign.Center,
                                lineHeight = 20.sp,
                                modifier = Modifier.padding(horizontal = 40.dp)
                            )
                        }
                    }

                    is PalmistryState.Error -> {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(16.dp),
                            modifier = Modifier.padding(horizontal = 40.dp)
                        ) {
                            Text(text = "⚠️", fontSize = 60.sp)
                            Text(
                                text = "エラー: 手相分析に失敗しました",
                                color = MaterialTheme.colorScheme.error,
                                fontFamily = KozGoPro,
                                fontWeight = FontWeight.Bold,
                                fontSize = 18.sp,
                                textAlign = TextAlign.Center
                            )
                            Text(
                                text = s.message,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                fontFamily = KozGoPro,
                                fontSize = 14.sp,
                                textAlign = TextAlign.Center
                            )
                            Button(
                                onClick = { onDismiss() },
                                colors = ButtonDefaults.buttonColors(containerColor = accentColor)
                            ) {
                                Text("もう一度撮影する")
                            }
                        }
                    }

                    is PalmistryState.Success -> {
                        val sections = remember(s.result) { parsePalmReading(s.result) }

                        // ✅ Filter to match iOS: only show specific sections
                        val allowedSections = setOf(
                            "生命線",      // Life line
                            "知能線",      // Head line
                            "感情線",      // Heart line
                            "運命線",      // Fate line
                            "特徴的なサイン", // Distinctive signs
                            "まとめとアドバイス" // Summary and advice
                        )
                        val filteredSections = sections.filter { it.title in allowedSections }

                        Text(
                            text = "🔮 ${hand}手の鑑定結果 🔮",
                            color = Color(0xFF8857A1),
                            fontFamily = KozGoPro,
                            fontWeight = FontWeight.Bold,
                            fontSize = 22.sp,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.padding(horizontal = 40.dp)
                        )

                        Spacer(modifier = Modifier.height(24.dp))

                        filteredSections.forEach { section ->
                            PalmSectionCard(
                                section = section,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 20.dp, vertical = 8.dp)
                            )
                        }

                    }

                    PalmistryState.Idle -> {
                        Text(
                            text = "分析待機中...",
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            fontFamily = KozGoPro,
                            textAlign = TextAlign.Center
                        )
                    }
                }

                Spacer(modifier = Modifier.height(40.dp))
            }
        }

        // ✅ NEW: Share popup overlay (shown after 3 seconds if from share button)
        if (showSharePopup) {
            com.example.palmistryshowcase.ui.components.SharePopupView(
                onShare = {
                    android.util.Log.d("PalmResultsScreen", "🎁 [Share] User tapped share button")
                    showSharePopup = false

                    // ✅ USING EXTRA_CHOSEN_COMPONENT TRACKING (Android 22+)
                    // When user selects an app from share sheet, ShareChoiceReceiver will be triggered
                    // and will grant the free reading credit. This shows intent to share, even if
                    // we can't verify final completion.
                    //
                    // Flow:
                    // 1. User taps "シェアする" → Share sheet opens
                    // 2a. User selects an app → ShareChoiceReceiver grants credit
                    // 2b. User closes without selecting → No credit granted
                    // 3. Either way → Return to paywall when sheet closes
                    android.util.Log.d("PalmResultsScreen", "🎯 [Share] Opening share sheet with choice tracking")
                    android.util.Log.d("PalmResultsScreen", "   Credit will be granted if user selects an app")

                    // Prepare and launch share intent
                    val shareIntent = handler.prepareShareIntent()
                    if (shareIntent != null) {
                        shareLauncher.launch(shareIntent)
                    } else {
                        // Failed to prepare intent, return to paywall
                        onReturnToPaywall()
                    }
                },
                onDecline = {
                    android.util.Log.d("PalmResultsScreen", "🎁 [Share] User declined - returning to paywall")
                    showSharePopup = false

                    // Return to paywall (matching iOS behavior)
                    onReturnToPaywall()
                }
            )
        }
    }
}




@Composable
private fun PalmSectionCard(
    section: PalmSection,
    modifier: Modifier = Modifier
) {
    // Function to determine gradient colors based on section title
    // ✅ Updated to match iOS system colors exactly
    // iOS system color hex values from UIColor documentation
    fun getGradientColors(title: String): List<Color> {
        // iOS system colors
        val systemPurple = Color(0xFFAF52DE)
        val systemPink = Color(0xFFFF2D55)
        val systemBlue = Color(0xFF007AFF)
        val systemCyan = Color(0xFF32ADE6)
        val systemRed = Color(0xFFFF3B30)
        val systemIndigo = Color(0xFF5856D6)
        val systemOrange = Color(0xFFFF9500)
        val systemYellow = Color(0xFFFFCC00)
        val systemGreen = Color(0xFF34C759)
        val systemTeal = Color(0xFF5AC8FA)

        return when (title) {
            "生命線" -> listOf(systemPurple, systemPink) // iOS: purple, pink
            "知能線" -> listOf(systemBlue, systemCyan) // iOS: blue, cyan
            "感情線" -> listOf(systemPink, systemRed) // iOS: pink, red
            "運命線" -> listOf(systemIndigo, systemPurple) // iOS: indigo, purple
            "太陽線" -> listOf(systemOrange, systemYellow) // iOS: orange, yellow
            "財運線" -> listOf(systemGreen, systemTeal) // iOS: green, teal
            "結婚線" -> listOf(systemRed, systemPink) // iOS: red, pink
            "特徴的なサイン" -> listOf(systemOrange, systemYellow) // iOS: orange, yellow
            "まとめとアドバイス" -> listOf(systemPurple, systemBlue) // iOS: purple, blue
            else -> listOf(systemPurple, systemBlue)
        }
    }

    // Function to select an icon based on section title
    fun getPalmLineIcon(title: String): ImageVector {
        return when (title) {
            "生命線" -> Icons.Filled.Favorite // Heart for life line
            "知能線" -> Icons.Filled.Psychology // Brain for intelligence line
            "感情線" -> Icons.Filled.FavoriteBorder // Heart outline for emotion line
            "運命線" -> Icons.Filled.TrendingUp // Trending for destiny line
            // 🔍 MARKED: Commented out lines not detected by best.pt YOLO model
            // "太陽線" -> Icons.Filled.WbSunny // Sun icon
            // "財運線" -> Icons.Filled.AttachMoney // Money for fortune line
            // "結婚線" -> Icons.Filled.Favorite // Heart for marriage line
            "特徴的なサイン" -> Icons.Filled.Star // Star for special signs
            "まとめとアドバイス" -> Icons.Filled.Lightbulb // Lightbulb for summary/advice
            else -> Icons.Filled.Info
        }
    }

    Card(
        modifier = modifier,
        shape = RoundedCornerShape(20.dp),
        elevation = CardDefaults.cardElevation(defaultElevation = 8.dp)
    ) {
        Column(
            modifier = Modifier
                .background(
                    brush = Brush.linearGradient(
                        colors = getGradientColors(
                            section.title
                        )
                    )
                )
                .padding(16.dp)
        ) {
            Row(
                verticalAlignment = Alignment.Top,
                modifier = Modifier.fillMaxWidth()
            ) {
                // Circular Icon
                Box(
                    modifier = Modifier
                        .size(48.dp)
                        .clip(CircleShape)
                        .background(Color.White.copy(alpha = 0.3f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = getPalmLineIcon(section.title),
                        contentDescription = section.title,
                        tint = Color.White,
                        modifier = Modifier.size(24.dp)
                    )
                }

                Spacer(modifier = Modifier.width(16.dp))

                // Text content
                Column(modifier = Modifier.weight(1f)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        // Section Title
                        Text(
                            text = section.title,
                            fontFamily = KozGoPro,
                            fontWeight = FontWeight.Bold,
                            fontSize = 18.sp, // Equivalent to .title3
                            color = Color.White
                        )
                        // Section Rating (Stars)
                        if (section.rating.isNotEmpty()) {
                            Text(
                                text = section.rating,
                                fontSize = 16.sp, // Equivalent to .headline
                                color = Color.Yellow,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(8.dp))

                    // Section Content
                    Text(
                        text = section.content,
                        fontFamily = KozGoPro,
                        fontSize = 14.sp, // font size 16
                        lineHeight = 24.sp, // line spacing of ~5
                        color = Color.White.copy(alpha = 0.95f)
                    )
                }
            }
        }
    }
}


@Preview(showBackground = true, widthDp = 400, heightDp = 800)
@Composable
fun PreviewPalmResultsScreen() {
    val sampleResult = """
        ### 生命線
        ★★★☆☆
        左手の生命線は長く緩やかな弧を描き、生命力やスタミナの安定感が感じられます。日常のリズムを整えると長期的に強さを保てそうです。

        ### 知能線
        ★★★☆☆
        知能線は比較的まっすぐで読み取りやすい形。現実的な思考と着実な判断力があり、計画を地道に進めるタイプです。

        ### 感情線
        ★★★☆☆
        感情線ははっきりとしたカーブを描き、感受性が豊かで人間関係に温かな対応が得意です。感情のコントロールを意識するとバランス良くいきます。

        ### 運命線
        ★★★☆☆
        運命線は途中まで読み取れ、環境の変化を受けやすい傾向。ただし、自分の選択次第で道を切り拓く力はあります。

        ### 太陽線
        ★★★☆☆
        太陽線ははっきり見えません。名声や大きな成功の兆しは今は控えめですが、努力次第で現れてくる可能性はあります。

        ### 財運線
        ★★★☆☆
        財運線は読み取りが難しいため判断が難しいです。金運は日々の行動と計画次第で変動が出やすいでしょう。

        ### 結婚線
        ★★★☆☆
        結婚線の形成は控えめで、家庭を大切にするタイプ。パートナーシップは安定志向が強いです。

        ### 特徴的なサイン
        ★★★☆☆
        特になし。

        ### まとめとアドバイス
        ★★★☆☆
        現状のリズムを守りつつ、地道な努力を積み重ねると good。今日からは小さな目標を一つずつ達成することを心がけてください。
    """.trimIndent()

    // 🧠 Create a dummy bitmap just for the preview
    val dummyBitmap = Bitmap.createBitmap(400, 600, Bitmap.Config.ARGB_8888)

    // 🧩 Create mock state flow containing the success result
    val fakeState = MutableStateFlow<PalmistryState>(PalmistryState.Success(sampleResult))

    // ✅ FIX: Preview commented out - requires BillingManager and UserDataRepository which can't be mocked
    // PalmResultsScreen(
    //     hand = "左",
    //     bitmap = dummyBitmap,
    //     state = fakeState,
    //     billingManager = ???,
    //     userDataRepository = ???,
    //     onDismiss = {},
    //     onCaptureOppositeHand = {}
    // )
    Text("Preview disabled - requires BillingManager")
}




 // ✅ Simple mock object (no inheritance)
class PalmFetcherViewModelMock(sampleResult: String) {
    val state: StateFlow<PalmistryState> =
        MutableStateFlow(PalmistryState.Success(sampleResult))
}
