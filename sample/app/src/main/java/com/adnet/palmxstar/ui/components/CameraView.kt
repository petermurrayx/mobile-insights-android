// ============================================================================
// CameraView.kt - Custom camera with hand outline overlay
// ============================================================================
package com.example.palmistryshowcase.ui

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Matrix
import androidx.camera.core.*
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.view.PreviewView
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLifecycleOwner
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import com.example.palmistryshowcase.R
import java.util.concurrent.Executor
import kotlin.coroutines.resume
import kotlin.coroutines.suspendCoroutine

@Composable
fun CameraView(
    hand: String,
    onImageCaptured: (Bitmap) -> Unit,
    onError: (Exception) -> Unit
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    
    // Determine which overlays to use based on hand
    val subBannerRes = if (hand == "左") R.drawable.camera_sub_banner_left_2 else R.drawable.camera_sub_banner_right_2
    val outlineRes = if (hand == "左") R.drawable.outline_left else R.drawable.outline_right
    
    var imageCapture by remember { mutableStateOf<ImageCapture?>(null) }
    var cameraProvider by remember { mutableStateOf<ProcessCameraProvider?>(null) }

    DisposableEffect(lifecycleOwner) {
        onDispose {
            // ✅ FIX: Properly unbind camera when leaving the screen
            android.util.Log.d("CameraView", "🔴 [Camera] onDispose called - unbinding camera")
            cameraProvider?.unbindAll()
            cameraProvider = null
            imageCapture = null
        }
    }

    Box(modifier = Modifier.fillMaxSize()) {
        // Camera Preview
        AndroidView(
            factory = { ctx ->
                val previewView = PreviewView(ctx)
                val cameraProviderFuture = ProcessCameraProvider.getInstance(ctx)

                cameraProviderFuture.addListener({
                    // ✅ FIX: Store cameraProvider in state so it can be cleaned up in onDispose
                    val provider = cameraProviderFuture.get()
                    cameraProvider = provider

                    android.util.Log.d("CameraView", "🟢 [Camera] Initializing camera for $hand hand")

                    // Preview use case
                    val preview = Preview.Builder()
                        .build()
                        .also {
                            it.setSurfaceProvider(previewView.surfaceProvider)
                        }

                    // ImageCapture use case
                    val imageCaptureUseCase = ImageCapture.Builder()
                        .setCaptureMode(ImageCapture.CAPTURE_MODE_MAXIMIZE_QUALITY)
                        .build()

                    imageCapture = imageCaptureUseCase

                    // Select back camera
                    val cameraSelector = CameraSelector.DEFAULT_BACK_CAMERA

                    try {
                        // Unbind all use cases before rebinding
                        provider.unbindAll()

                        // Bind use cases to camera
                        provider.bindToLifecycle(
                            lifecycleOwner,
                            cameraSelector,
                            preview,
                            imageCaptureUseCase
                        )
                        android.util.Log.d("CameraView", "✅ [Camera] Camera bound successfully")
                    } catch (exc: Exception) {
                        android.util.Log.e("CameraView", "❌ [Camera] Failed to bind: ${exc.message}", exc)
                        onError(exc)
                    }
                }, ContextCompat.getMainExecutor(ctx))

                previewView
            },
            update = { previewView ->
                // Update block intentionally empty to prevent reinitialization
            },
            modifier = Modifier.fillMaxSize()
        )
        
        // Overlay UI Elements
        Column(
            modifier = Modifier.fillMaxSize()
        ) {
            // Top: Banner
            AppBanner(modifier = Modifier.fillMaxWidth())
            
            // Sub-banner with gradient and text
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(100.dp)
            ) {
                Image(
                    painter = painterResource(id = subBannerRes),
                    contentDescription = "sub banner",
                    modifier = Modifier.fillMaxSize(),
                    contentScale = ContentScale.FillBounds
                )
                Text(
                    text = "${hand}「手のひら」をスキャンしてください",
                    color = Color.White,
                    fontSize = 18.sp,
                    fontFamily = com.example.palmistryshowcase.theme.KozGoPro,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = (-0.075).sp
                )
            }
            
            // Middle: Camera preview area with hand outline overlay
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
                contentAlignment = Alignment.Center
            ) {
                // ✅ FIX: Hand outline overlay - scaled from 85% to 76.5% (90% of original)
                Image(
                    painter = painterResource(id = outlineRes),
                    contentDescription = "Hand guide",
                    modifier = Modifier
                        .fillMaxWidth(0.765f) // Was 0.85f, now 0.85 * 0.9 = 0.765
                        .aspectRatio(0.75f),
                    contentScale = ContentScale.Fit
                )
            }

            // ✅ FIX: Bottom: Black bar with shutter button - added bottom padding for nav bar
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(120.dp)
                    .background(Color.Black)
                    .padding(bottom = 48.dp)
                    .padding(top = 10.dp ),

                contentAlignment = Alignment.Center
            ) {
                // Shutter button
                Image(
                    painter = painterResource(id = R.drawable.shutter),
                    contentDescription = "Take photo",
                    modifier = Modifier
                        .size(80.dp)
                        .clickable {
                            imageCapture?.let { capture ->
                                takePicture(
                                    imageCapture = capture,
                                    executor = ContextCompat.getMainExecutor(context),
                                    onImageCaptured = onImageCaptured,
                                    onError = onError
                                )
                            }
                        },
                    contentScale = ContentScale.Fit
                )
            }
        }
    }
}

private fun takePicture(
    imageCapture: ImageCapture,
    executor: Executor,
    onImageCaptured: (Bitmap) -> Unit,
    onError: (Exception) -> Unit
) {
    imageCapture.takePicture(
        executor,
        object : ImageCapture.OnImageCapturedCallback() {
            override fun onCaptureSuccess(imageProxy: ImageProxy) {
                val bitmap = imageProxy.toBitmap()
                val rotatedBitmap = rotateBitmap(bitmap, imageProxy.imageInfo.rotationDegrees.toFloat())
                onImageCaptured(rotatedBitmap)
                imageProxy.close()
            }
            
            override fun onError(exception: ImageCaptureException) {
                onError(exception)
            }
        }
    )
}

private fun ImageProxy.toBitmap(): Bitmap {
    val buffer = planes[0].buffer
    val bytes = ByteArray(buffer.remaining())
    buffer.get(bytes)
    return BitmapFactory.decodeByteArray(bytes, 0, bytes.size)
}

private fun rotateBitmap(bitmap: Bitmap, degrees: Float): Bitmap {
    val matrix = Matrix()
    matrix.postRotate(degrees)
    return Bitmap.createBitmap(bitmap, 0, 0, bitmap.width, bitmap.height, matrix, true)
}
