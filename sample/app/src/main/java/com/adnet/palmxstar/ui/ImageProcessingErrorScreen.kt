// ============================================================================
// ImageProcessingErrorScreen.kt - Matches iOS PalmistryView ErrorView exactly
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
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBackIos
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.palmistryshowcase.R
import com.example.palmistryshowcase.theme.KozGoPro

// 🔍 MARKED: Helper function to determine dynamic error message based on error type (matches iOS)
private fun getErrorMessage(hand: String, errorMessage: String): String {
    val message = errorMessage.lowercase()

    // 🔍 MARKED: Debug logging to see what error message we're receiving
    android.util.Log.d("ImageProcessingError", "═══════════════════════════════════════════════════")
    android.util.Log.d("ImageProcessingError", "Error Message Analysis:")
    android.util.Log.d("ImageProcessingError", "  Raw error message: '$errorMessage'")
    android.util.Log.d("ImageProcessingError", "  Lowercase message: '$message'")
    android.util.Log.d("ImageProcessingError", "  Expected hand: '$hand'")
    android.util.Log.d("ImageProcessingError", "  Message length: ${errorMessage.length} chars")
    android.util.Log.d("ImageProcessingError", "Pattern checks:")
    android.util.Log.d("ImageProcessingError", "  - Contains '親指': ${message.contains("親指")}")
    android.util.Log.d("ImageProcessingError", "  - Contains '小指': ${message.contains("小指")}")
    android.util.Log.d("ImageProcessingError", "  - Contains '${hand}手が検出されませんでした': ${message.contains("${hand}手が検出されませんでした")}")
    android.util.Log.d("ImageProcessingError", "  - Contains '右手が検出されました': ${message.contains("右手が検出されました")}")
    android.util.Log.d("ImageProcessingError", "  - Contains '左手が検出されました': ${message.contains("左手が検出されました")}")
    android.util.Log.d("ImageProcessingError", "  - Contains '手が検出されませんでした': ${message.contains("手が検出されませんでした")}")

    // Check for specific error patterns from server
    // FastAPI returns: "{expected}手が検出されませんでした。{detected}手が検出されました。"
    return when {
        // Check for thumb/pinky missing
        message.contains("親指") || message.contains("小指") || message.contains("thumb") || message.contains("pinky") -> {
            android.util.Log.d("ImageProcessingError", "Matched: thumb/pinky missing")
            "あれれ？読み取りに失敗しました。今度は親指と小指が画面内に収まるように手全体を撮影してください。"
        }
        // 🔍 MARKED: Check for wrong hand - FastAPI sends "{hand}手が検出されませんでした。{opposite}手が検出されました。"
        message.contains("${hand}手が検出されませんでした") &&
        (message.contains("右手が検出されました") || message.contains("左手が検出されました")) -> {
            android.util.Log.d("ImageProcessingError", "Matched: wrong hand detected (Japanese pattern)")
            "あれれ？${hand}手ですか？${hand}手が検出されませんでした。今度は親指と小指が画面内に収まるように${hand}手の手全体を撮影してください。"
        }
        // Check for no hand detected
        message.contains("手が検出されませんでした") &&
        !message.contains("${hand}手が検出されませんでした") -> {
            android.util.Log.d("ImageProcessingError", "Matched: no hand detected")
            "あれれ？手のひらですか？手のひらが検出されませんでした。今度は親指と小指が画面内に収まるように手全体を撮影してください。"
        }
        else -> {
            android.util.Log.d("ImageProcessingError", "Matched: default error")
            // Default generic error
            "あれれ？読み取りに失敗しました。今度は親指と小指が画面内に収まるように手全体を撮影してください。"
        }
    }
}

// 🔍 MARKED: Matches iOS PalmistryView ErrorView exactly - PalmistryView.swift:256-328
@Composable
fun ImageProcessingErrorScreen(
    hand: String,
    bitmap: Bitmap,
    errorMessage: String,
    onRetry: () -> Unit
) {
    // iOS: Color.white.ignoresSafeArea()
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.White)
    ) {
        // iOS: ScrollView { VStack(spacing: 0) { ... } }
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
        ) {
            // iOS: Spacer().frame(height: 20)
            Spacer(modifier = Modifier.height(20.dp))

            // iOS: Back/Retake button at the top
            // Button(action: onRetake) { HStack(spacing: 6) { ... } }
            // .frame(maxWidth: .infinity, alignment: .leading)
            // .padding(.leading, 20).padding(.bottom, 20)
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { onRetry() }
                    .padding(start = 20.dp, bottom = 20.dp, top = 50.dp)  // ✅ FIX: Added top padding to avoid banner overlap
            ) {
                Icon(
                    imageVector = Icons.Filled.ArrowBackIos,
                    contentDescription = "Back",
                    tint = Color(0xFF007AFF),
                    modifier = Modifier
                        .size(20.dp)
                        .padding(start = 4.dp)
                )

                Spacer(modifier = Modifier.width(6.dp))  // iOS: spacing: 6

                // iOS: Text("もう一度撮影する").font(.custom("HiraKakuProN-W6", size: 14))
                Text(
                    text = "もう一度撮影する",
                    color = Color(0xFF007AFF),  // iOS .blue
                    fontFamily = KozGoPro,
                    fontWeight = FontWeight.Bold,  // W6 equivalent
                    fontSize = 14.sp
                )
            }

            // iOS: Spacer(minLength: 20)
            Spacer(modifier = Modifier.height(20.dp))

            // iOS: Show the captured image
            // Image(uiImage: image).resizable().scaledToFit()
            // .frame(maxWidth: .infinity)
            // .clipShape(RoundedRectangle(cornerRadius: 12))
            // .padding(.horizontal, 30).padding(.bottom, 30)
            Image(
                bitmap = bitmap.asImageBitmap(),
                contentDescription = "Captured palm image",
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 30.dp)
                    .padding(top = 10.dp, bottom = 40.dp)
                    .clip(RoundedCornerShape(12.dp)),
                contentScale = ContentScale.Fit
            )

             Spacer(modifier = Modifier.height(30.dp))


            Row(
                horizontalArrangement = Arrangement.Start,
                verticalAlignment = Alignment.Top,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 25.dp)
                    .padding(bottom = 20.dp)
            ) {

                Image(
                    painter = painterResource(id = R.drawable.exclamation),
                    contentDescription = "Warning",
                    modifier = Modifier
                        .size(50.dp)
                        .offset(y = (-14).dp)
                )

                Spacer(modifier = Modifier.width(7.dp))  // iOS: spacing: 10


                Column(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth(),
                    verticalArrangement = Arrangement.Top,
                    horizontalAlignment = Alignment.Start
                ) {
                    Text(
//                        text = getErrorMessage(hand, errorMessage),
                        text = "　あれれ？読み取りに失敗しました。\n　ちょっと時間を置いて、もう一回お試しください。\n",
                        color = Color.Red,
                        fontFamily = KozGoPro,
                        fontWeight = FontWeight.Bold,  // W6 equivalent
                        fontSize = 9.5.sp,
                        lineHeight = 12.sp
                    )
                    Text(
                        text = "　※通信状況や画像の状態が原因の可能性があります。\n　　数分後に再度アップロードしてください。",
                        color = Color.Black,
                        fontFamily = KozGoPro,
                        fontWeight = FontWeight.Bold,  // W6 equivalent
                        fontSize = 9.5.sp,
                        lineHeight = 12.sp
                    )

                }
            }

             Spacer(modifier = Modifier.weight(1f))
        }
    }
}
