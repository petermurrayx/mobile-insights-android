// ============================================================================
// PhotoPickerScreen.kt - Camera capture and palm reading
// ============================================================================
package com.example.palmistryshowcase.ui

import android.Manifest
import android.graphics.Bitmap
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.core.content.FileProvider
import androidx.core.content.ContextCompat
import android.content.pm.PackageManager
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavHostController
import com.example.palmistryshowcase.viewmodel.PalmFetcherViewModel
import java.io.File
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.ui.layout.ContentScale
import com.example.palmistryshowcase.R
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBackIos
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import com.example.palmistryshowcase.theme.KozGoPro
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.geometry.Offset
import com.example.palmistryshowcase.theme.Gradients
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.runtime.Composable
import androidx.compose.ui.tooling.preview.Preview
import androidx.navigation.compose.rememberNavController
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import android.graphics.Canvas
import androidx.compose.runtime.rememberCoroutineScope
import kotlinx.coroutines.launch
import com.example.palmistryshowcase.onnx.PalmLineDetector
import coil.compose.AsyncImage
import coil.request.ImageRequest
import com.example.palmistryshowcase.repository.FortuneManager
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import androidx.compose.animation.core.*
import androidx.compose.ui.draw.rotate


@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PhotoPickerScreen(
    hand: String,
    navController: NavHostController
) {
    val context = LocalContext.current
    val palmViewModel: PalmFetcherViewModel = viewModel()
    val scope = rememberCoroutineScope()

    // ✅ FIX: Initialize BillingManager and UserDataRepository for purchase logic
    val billingManager = remember { com.example.palmistryshowcase.billing.BillingManager(context, com.example.palmistryshowcase.data.UserDataRepository(context)) }
    val userDataRepository = remember { com.example.palmistryshowcase.data.UserDataRepository(context) }

    var selectedBitmap by remember { mutableStateOf<Bitmap?>(null) }
    var processedImageBitmap by remember { mutableStateOf<Bitmap?>(null) }
    var processedImageUrl by remember { mutableStateOf<String?>(null) }
    var showPalmistry by remember { mutableStateOf(false) }
    var imageUri by remember { mutableStateOf<Uri?>(null) }
    var showCamera by remember { mutableStateOf(false) }
    var isProcessing by remember { mutableStateOf(false) }
    var processingError by remember { mutableStateOf<String?>(null) }
    var isUploading by remember { mutableStateOf(false) }
    var showPermissionDeniedDialog by remember { mutableStateOf(false) }
    val rotationTransition = rememberInfiniteTransition(label = "photoPickerSpinner")
    val rotation by rotationTransition.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1200, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "spinnerRotation"
    )


    // ✅ Determine gradient and colors based on hand

    val gradientColors = if (hand == "左") Gradients.G2 else Gradients.G1
    val accentColor = if (hand == "左") Color(0xFF056FB8) else Color(0xFF7C3D9E)
    val circleRes = if (hand == "左") R.drawable.circle_blue else R.drawable.circle_pink
    val handRes = if (hand == "左") R.drawable.left else R.drawable.right

    val palmLineDetector = remember { PalmLineDetector.getInstance(context) }
    val fortuneManager = remember { FortuneManager() }

    // Show camera view if requested
    if (showCamera) {
        CameraView(
            hand = hand,
            onImageCaptured = { bitmap ->
                selectedBitmap = bitmap
                showCamera = false
                isProcessing = true
                isUploading = true
                processingError = null
                processedImageBitmap = null
                processedImageUrl = null

                // 🔍 MARKED: NEW FLOW - First send to API for hand detection validation
                scope.launch {
                    try {
                        android.util.Log.d("PhotoPicker", "📤 Sending image to API for validation (hand=$hand)")
                        // Step 1: Upload to API for hand detection validation
                        val apiResult = withContext(Dispatchers.IO) {
                            fortuneManager.processPalmImage(bitmap, hand)
                        }

                        android.util.Log.d("PhotoPicker", "📥 API Result received:")
                        android.util.Log.d("PhotoPicker", "  - success: ${apiResult.success}")
                        android.util.Log.d("PhotoPicker", "  - output_url: ${apiResult.output_url}")
                        android.util.Log.d("PhotoPicker", "  - validation_message: '${apiResult.validation_message}'")

                        // Check if API detected an error (no hand, wrong hand, etc.)
                        if (!apiResult.success) {
                            // Show error screen with the captured image
                            isProcessing = false
                            isUploading = false
                            // ✅ FIX: Consolidated error message to match iOS
                            // OLD MESSAGES (commented for reference, designer may want them back):
                            // - "手のひらが検出されませんでした"
                            // - apiResult.validation_message
                            processingError = "手の検出に失敗しました。もう一度撮影してください。"
                            android.util.Log.w("PhotoPicker", "❌ API validation failed - showing error screen")
                            android.util.Log.w("PhotoPicker", "   Error message: '$processingError'")
                            // 🔍 MARKED: Keep selectedBitmap to show in ImageProcessingErrorScreen
                            // selectedBitmap stays as is (not set to null)
                            processedImageBitmap = null
                            processedImageUrl = null
                            return@launch
                        }

                        android.util.Log.d("PhotoPicker", "✅ API validation successful - proceeding to ONNX")

                        // Step 2: Save the API URL for later use in analysis
                        processedImageUrl = apiResult.output_url
                        isUploading = false
                        android.util.Log.d("PhotoPicker", "💾 Saved output_url: $processedImageUrl")

                        // Step 3: Run ONNX locally to draw palm lines on the original image
                        android.util.Log.d("PhotoPicker", "🤖 Starting ONNX palm line detection...")
                        val detectionResult = withContext(Dispatchers.Default) {
                            palmLineDetector.detect(bitmap)
                        }
                        processedImageBitmap = detectionResult.annotatedBitmap
                        android.util.Log.d("PhotoPicker", "✅ ONNX detection complete - ${detectionResult.lines.size} lines detected")
                        isProcessing = false
                        android.util.Log.d("PhotoPicker", "🎉 Full processing pipeline complete!")

                    } catch (e: Exception) {
                        android.util.Log.e("PhotoPicker", "💥 Exception during processing: ${e.javaClass.simpleName}")
                        android.util.Log.e("PhotoPicker", "💥 Exception message: ${e.message}")
                        android.util.Log.e("PhotoPicker", "💥 Exception stacktrace:", e)
                        isProcessing = false
                        isUploading = false
                        // ✅ FIX: Consolidated error message to match iOS
                        // OLD MESSAGES (commented for reference):
                        // - "画像処理に失敗しました"
                        // - e.message
                        processingError = "手の検出に失敗しました。もう一度撮影してください。"
                        android.util.Log.w("PhotoPicker", "❌ Showing error screen with message: '$processingError'")
                        // 🔍 MARKED: Keep selectedBitmap to show in ImageProcessingErrorScreen
                        // selectedBitmap stays as is (not set to null)
                        processedImageBitmap = null
                        processedImageUrl = null
                    }
                }
            },
            onError = { exception ->
                // Handle error
                showCamera = false
            }
        )
        return
    }

    fun createImageUri(): Uri {
        val imageFile = File(context.cacheDir, "palm_${System.currentTimeMillis()}.jpg")
        return FileProvider.getUriForFile(
            context,
            "${context.packageName}.fileprovider",
            imageFile
        )
    }

    // Camera launcher
    val cameraLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.TakePicture()
    ) { success ->
        if (success && imageUri != null) {
            val bitmap = android.graphics.BitmapFactory.decodeStream(
                context.contentResolver.openInputStream(imageUri!!)
            )
            selectedBitmap = bitmap
        }
    }

    // Permission launcher for camera
    val cameraPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { isGranted ->
        if (isGranted) {
            showCamera = true
        } else {
            // Permission denied - show dialog
            showPermissionDeniedDialog = true
        }
    }

    // ✅ Main Box with conditional background
    Box(
        modifier = Modifier.fillMaxSize()
    ) {
        // Background: Gradient for pre-capture, White for post-capture
        if (selectedBitmap == null) {
            // Gradient background
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.linearGradient(
                            colors = gradientColors,
                            start = Offset.Zero,
                            end = Offset(Float.POSITIVE_INFINITY, 0f)
                        )
                    )
            )
        } else {
            // White background
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.White)
            )
        }

        // ✅ Banner on top
        AppBanner(modifier = Modifier.align(Alignment.TopCenter))

        // Main content
        val showDefaultTopBar = processingError == null || selectedBitmap == null

        Scaffold(
            containerColor = Color.Transparent,
            topBar = {
                if (showDefaultTopBar) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 105.dp, start = 8.dp)  // Increased from 75dp to 105dp to move below banner
                            .clickable { navController.popBackStack() }
                    ) {
                        Icon(
                            imageVector = Icons.Filled.ArrowBackIos,
                            contentDescription = "Back",
                            tint = if (selectedBitmap == null) Color.White else accentColor,
                            modifier = Modifier
                                .size(20.dp)
                                .padding(start = 4.dp)
                        )
                        Text(
                            text = "  戻る",
                            color = if (selectedBitmap == null) Color.White else accentColor,
                            fontFamily = KozGoPro,
                            fontWeight = FontWeight.Bold,
                            fontSize = 15.sp,
                        )
                    }
                } else {
                    Spacer(modifier = Modifier.height(56.dp))
                }
            }
        ) { paddingValues ->

            when {
                isProcessing -> {
                    // ========== PROCESSING STATE ==========
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(paddingValues),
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

                processingError != null -> {
                    // 🔍 MARKED: Show iOS-style error screen (always has bitmap now)
                    ImageProcessingErrorScreen(
                        hand = hand,
                        bitmap = selectedBitmap!!,
                        errorMessage = processingError ?: "エラーが発生しました",
                        onRetry = {
                            // Reset to pre-capture state (PhotoPicker screen)
                            processingError = null
                            processedImageBitmap = null
                            processedImageUrl = null
                            isProcessing = false
                            isUploading = false
                            selectedBitmap = null
                            // Don't set showCamera = true to avoid camera loop
                        }
                    )
                }

                selectedBitmap == null -> {
                // ========== PRE-CAPTURE STATE ==========
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(paddingValues)
                        .verticalScroll(rememberScrollState()),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Spacer(modifier = Modifier.height(20.dp))

                    // Title (iOS: size 20, Android: 20sp to match)
                    Text(
                        text = "${hand}手のひらをスキャンしてください",
                        color = Color.White,
                        fontFamily = KozGoPro,
                        fontWeight = FontWeight.Bold,
                        fontSize = 20.sp,
                        textAlign = TextAlign.Center,
                        letterSpacing = (-1).sp
                    )

                    Spacer(modifier = Modifier.height(5.dp))

                    // Hand icon with circle
                    Box(
                        modifier = Modifier.size(150.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Image(
                            painter = painterResource(id = circleRes),
                            contentDescription = null,
                            modifier = Modifier.size(125.dp),
                            contentScale = ContentScale.Crop
                        )

                        val handOffsetX = if (hand == "左") -3.dp else 3.dp

                        // 🔍 MARKED: Hand image with jiggle animation applied
                        Image(
                            painter = painterResource(id = handRes),
                            contentDescription = null,
                            modifier = Modifier
                                .size(90.dp)
                                .offset(x = handOffsetX, y = 1.dp)
                                .jiggleAnimation(),  // Apply jiggle animation
                            contentScale = ContentScale.Fit
                        )
                    }

                    Spacer(modifier = Modifier.height(20.dp))

                    // Camera button
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 45.dp)
                            .padding(top = 10.dp)
                            .padding(bottom = 10.dp)
                            .height(55.dp)
                            // ✅ 1. Add the border directly to the main Box modifier
                            .border(
                                width = 1.dp,                       // Set the thickness of the outline
                                color = Color.White,                // Set the color of the outline
                                shape = RoundedCornerShape(10.dp)   // Match the corner radius you want
                            )
                            .clickable {
                                // Check camera permission before showing camera
                                val hasPermission = ContextCompat.checkSelfPermission(
                                    context,
                                    Manifest.permission.CAMERA
                                ) == PackageManager.PERMISSION_GRANTED

                                if (hasPermission) {
                                    showCamera = true
                                } else {
                                    cameraPermissionLauncher.launch(Manifest.permission.CAMERA)
                                }
                            },
                        contentAlignment = Alignment.Center // This centers the content (the Row) inside the Box
                    ) {
                        // ✅ 2. The content of the button goes directly inside this Box
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.Center
                        ) {
                            // Use the Image composable for your colored icon
                            Image(
                                painter = painterResource(id = R.drawable.camera_white),
                                contentDescription = null,
                                modifier = Modifier.size(24.dp)
                            )
                            Spacer(modifier = Modifier.width(12.dp))
                            Text(
                                text = "カメラを起動する",
                                color = Color.White,
                                fontFamily = KozGoPro,
                                fontWeight = FontWeight.Bold,
                                fontSize = 18.sp
                            )
                        }
                    }

// ... (before Spacer(modifier = Modifier.height(40.dp)))


                    Spacer(modifier = Modifier.height(40.dp))

                    // Hand characteristics section (iOS: padding 35, title size 17)
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 35.dp),
                        horizontalAlignment = Alignment.Start
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                text = "🖐️",
                                fontSize = 18.sp
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = "${hand}手の特徴",
                                color = Color.White,
                                fontFamily = KozGoPro,
                                fontWeight = FontWeight.Bold,
                                fontSize = 17.sp
                            )
                        }

                        Spacer(modifier = Modifier.height(12.dp))

                        val characteristics = if (hand == "左") {
                            listOf(
                                "${hand}手は「生まれ持った傾向」を読み取りやすいとされます。",
                                "・先天的な気質や、もともと持つ強み・感じやすさの傾向が表れやすい。",
                                "・幼少期から青年期にかけてのベースとなる運勢の流れを掴みやすい。",
                                "・思考や感情のクセなど、土台になっているパターンを見つけやすい。"
                            )
                        } else {
                            listOf(
                                "${hand}手は「後天的な傾向」を読み取りやすいとされます。",
                                "・現在の状況や、社会的な活動の中で培われた性質が表れやすい。",
                                "・仕事や人間関係など、外的な環境による変化を捉えやすい。",
                                "・意識的な努力や経験によって形作られた面が読み取りやすい。"
                            )
                        }

                        characteristics.forEach { text ->
                            Text(
                                text = text,
                                color = Color.White,
                                fontFamily = KozGoPro,
                                fontSize = if (text.startsWith("・")) 13.sp else 10.sp,
                                fontWeight = if (text.startsWith("・")) FontWeight.Normal else FontWeight.Bold,
                                lineHeight = if (text.startsWith("・")) 20.sp else 16.sp
                            )
                            Spacer(modifier = Modifier.height(if (text.startsWith("・")) 11.5.dp else 8.dp))
                        }
                    }

                    Spacer(modifier = Modifier.height(24.dp))

                    // Photography tips section (iOS: title size 17, content size 13)
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 35.dp),
                        horizontalAlignment = Alignment.Start
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Image(
                                painter = painterResource(id = R.drawable.camera),
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = "撮影のコツ",
                                color = Color.White,
                                fontFamily = KozGoPro,
                                fontWeight = FontWeight.Bold,
                                fontSize = 17.sp
                            )
                        }

                        Spacer(modifier = Modifier.height(12.dp))

                        val tips = listOf(
                            "指先から手首の始まりまで、手のひら全体が入るように。",
                            "明るい場所で、影が少なくなるよう真上から撮影。",
                            "指は軽く伸ばし、シワや線が見える程度に。"
                        )

                        tips.forEach { tip ->
                            Text(
                                text = tip,
                                color = Color.White,
                                fontFamily = KozGoPro,
                                fontSize = 13.sp,
                                lineHeight = 20.sp
                            )
                            Spacer(modifier = Modifier.height(11.5.dp))
                        }
                    }

                    Spacer(modifier = Modifier.height(80.dp))  // Increased from 40dp to ensure content is above nav bar
                }
            } else -> {
                // ========== POST-CAPTURE STATE ==========
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(paddingValues)
                        .verticalScroll(rememberScrollState()),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Spacer(modifier = Modifier.height(15.dp))

                    // Title
                    Text(
                        text = "${hand}手のひら",
                        color = accentColor,
                        fontFamily = KozGoPro,
                        fontWeight = FontWeight.Bold,
                        fontSize = 18.sp
                    )

                    Spacer(modifier = Modifier.height(24.dp))

                    // Display processed image with palm lines or original if processing failed
                    if (processedImageBitmap != null) {
                        Image(
                            bitmap = processedImageBitmap!!.asImageBitmap(),
                            contentDescription = "Processed palm image with lines",
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 40.dp)
                                .aspectRatio(0.75f)
                                .clip(RoundedCornerShape(12.dp)),
                            contentScale = ContentScale.Crop
                        )
                    } else {
                        Image(
                            bitmap = selectedBitmap!!.asImageBitmap(),
                            contentDescription = "Palm image",
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 40.dp)
                                .aspectRatio(0.75f)
                                .clip(RoundedCornerShape(12.dp)),
                            contentScale = ContentScale.Crop
                        )
                    }

                    Spacer(modifier = Modifier.height(16.dp))

                    if (isUploading) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 40.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.Center
                        ) {
                            Image(
                                painter = painterResource(id = R.drawable.spin),
                                contentDescription = "Loading spinner",
                                modifier = Modifier
                                    .size(45.dp)
                                    .rotate(rotation)
                            )
                            Spacer(modifier = Modifier.width(10.dp))
                            Text(
                                text = "手相画像を最適化しています...",
                                color = Color(0xFF6B7280),
                                fontFamily = KozGoPro,
                                fontSize = 13.sp
                            )
                        }
                    //  Removed checkmark and text between photo
                    // } else if (processedImageBitmap != null) {
                    //     Row(
                    //         modifier = Modifier
                    //             .fillMaxWidth()
                    //             .padding(horizontal = 40.dp),
                    //         verticalAlignment = Alignment.CenterVertically,
                    //         horizontalArrangement = Arrangement.Center
                    //     ) {
                    //         Icon(
                    //             imageVector = Icons.Default.CheckCircle,
                    //             contentDescription = "Detection complete",
                    //             tint = Color(0xFF22C55E),
                    //             modifier = Modifier.size(18.dp)
                    //         )
                    //         Spacer(modifier = Modifier.width(6.dp))
                    //         Text(
                    //             text = "手相の線を検出しました",
                    //             color = Color(0xFF22C55E),
                    //             fontFamily = KozGoPro,
                    //             fontSize = 13.sp
                    //         )
                    //     }
                    // }
                    }

                    Spacer(modifier = Modifier.height(24.dp))

                    val primaryEnabled = processedImageBitmap != null && !isUploading && !isProcessing

                    // Primary button: 手相を鑑定する
                    // 🔍 MARKED: Updated to use pre-validated URL from initial API call
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 40.dp)
                            .height(55.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(
                                Brush.linearGradient(
                                    colors = gradientColors.reversed(),
                                    start = Offset.Zero,
                                    end = Offset(Float.POSITIVE_INFINITY, 0f)
                                )
                            )
                            .clickable(enabled = primaryEnabled) {
                                // URL already validated and saved from initial API call
                                // ONNX bitmap already generated for display
                                // Just proceed to palmistry analysis
                                if (processedImageUrl != null) {
                                    showPalmistry = true
                                }
                            },
                        contentAlignment = Alignment.Center
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.Center
                        ) {
                            Image(
                                painter = painterResource(id = R.drawable.sparkles),
                                contentDescription = "Sparkles icon",
                                modifier = Modifier.size(24.dp)
                            )
                            Spacer(modifier = Modifier.width(12.dp))
                            Text(
                                text = "手相を鑑定する",
                                color = if (primaryEnabled) Color.White else Color.White.copy(alpha = 0.5f),
                                fontFamily = KozGoPro,
                                fontWeight = FontWeight.Bold,
                                fontSize = 14.sp
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(16.dp))

                    // Secondary button: もう一度撮影する
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 40.dp)
                            .height(55.dp)
                            .border(
                                width = 2.dp,
                                color = accentColor,
                                shape = RoundedCornerShape(12.dp)
                            )
                            .clip(RoundedCornerShape(12.dp))
                            .background(Color.Transparent)
                            .clickable {
                                // Reset state to allow user to try again
                                processingError = null
                                selectedBitmap = null
                                processedImageBitmap = null
                                processedImageUrl = null
                                isProcessing = false
                                isUploading = false
                                showCamera = true
                            },
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "もう一度撮影する",
                            color = accentColor,
                            fontFamily = KozGoPro,
                            fontWeight = FontWeight.Bold,
                            fontSize = 14.sp
                        )
                    }

                    Spacer(modifier = Modifier.height(40.dp))
                }
            }
        }
    }

    // Navigate to palmistry view - now uses PalmistryScreen which handles the full flow
    // Processing is already done, so we skip directly to ad/paywall/results
    if (showPalmistry && selectedBitmap != null) {
        PalmistryScreen(
            hand = hand,
            bitmap = processedImageBitmap ?: selectedBitmap!!,
            viewModel = palmViewModel,
            billingManager = billingManager,  // ✅ FIX: Pass BillingManager
            userDataRepository = userDataRepository,  // ✅ FIX: Pass UserDataRepository
            onDismiss = { showPalmistry = false },
            onCaptureOppositeHand = { targetHand ->
                showPalmistry = false
                navController.navigate("photo_picker/$targetHand") {
                    popUpTo(Screen.PhotoPicker.route) { inclusive = true }
                    launchSingleTop = true
                }
            },
            preProcessedImageUrl = processedImageUrl
        )
    }

    // Camera Permission Denied Dialog (matching iOS design)
    if (showPermissionDeniedDialog) {
        androidx.compose.ui.window.Dialog(
            onDismissRequest = { showPermissionDeniedDialog = false }
        ) {
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 32.dp),
                shape = RoundedCornerShape(24.dp),
                color = Color.White.copy(alpha = 0.95f),
                shadowElevation = 8.dp
            ) {
                Column(
                    modifier = Modifier.padding(24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        text = "カメラへのアクセスが必要です",
                        fontFamily = KozGoPro,
                        fontWeight = FontWeight.Bold,
                        fontSize = 20.sp,
                        color = Color.Black,
                        textAlign = TextAlign.Center
                    )

                    Spacer(modifier = Modifier.height(16.dp))

                    Text(
                        text = "設定アプリでこのサンプルのカメラアクセスを許可してください。設定 > アプリ > このサンプル > 権限 から変更できます。",
                        fontFamily = KozGoPro,
                        fontWeight = FontWeight.Normal,
                        fontSize = 14.sp,
                        color = Color.Black.copy(alpha = 0.9f),
                        textAlign = TextAlign.Center,
                        lineHeight = 20.sp,
                        modifier = Modifier.padding(horizontal = 8.dp)
                    )

                    Spacer(modifier = Modifier.height(24.dp))

                    // Open Settings button
                    Button(
                        onClick = {
                            // Open app settings
                            val intent = android.content.Intent(
                                android.provider.Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                                Uri.fromParts("package", context.packageName, null)
                            )
                            context.startActivity(intent)
                            showPermissionDeniedDialog = false
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(50.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = Color.Gray
                        ),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Text(
                            text = "設定を開く",
                            fontFamily = KozGoPro,
                            fontWeight = FontWeight.Bold,
                            fontSize = 16.sp,
                            color = Color.White
                        )
                    }

                    Spacer(modifier = Modifier.height(12.dp))

                    // Return to menu button
                    TextButton(
                        onClick = {
                            showPermissionDeniedDialog = false
                            navController.popBackStack()
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(40.dp)
                    ) {
                        Text(
                            text = "メニューに戻る",
                            fontFamily = KozGoPro,
                            fontWeight = FontWeight.Bold,
                            fontSize = 15.sp,
                            color = Color.Black
                        )
                    }
                }
            }
        }
    }
}}
