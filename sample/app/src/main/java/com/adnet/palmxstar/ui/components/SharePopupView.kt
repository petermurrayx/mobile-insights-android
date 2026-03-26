// ============================================================================
// SharePopupView.kt - Share popup offering free reading
// ============================================================================
package com.example.palmistryshowcase.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties

/**
 * Share popup shown after completing a paid reading
 * Offers user a free reading if they share the app
 *
 * @param onShare Called when user taps "シェアする" (Share) button
 * @param onDecline Called when user taps "後で" (Later) button or dismisses
 */
@Composable
fun SharePopupView(
    onShare: () -> Unit,
    onDecline: () -> Unit
) {
    Dialog(
        onDismissRequest = onDecline,
        properties = DialogProperties(
            dismissOnBackPress = true,
            dismissOnClickOutside = true
        )
    ) {
        // Semi-transparent background (already provided by Dialog)
        Box(
            modifier = Modifier
                .fillMaxSize()
                .clickable { onDecline() },
            contentAlignment = Alignment.Center
        ) {
            // Popup card
            Column(
                modifier = Modifier
                    .fillMaxWidth(0.85f)
                    .background(Color.White, RoundedCornerShape(12.dp))
                    .clickable(enabled = false) { /* Prevent background click from dismissing */ },
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                // Message
                Text(
                    text = "友だちに紹介するたびに、\n鑑定が無料になります！\nシェアしますか？",
                    fontSize = 18.sp,
                    fontWeight = FontWeight.SemiBold,
                    textAlign = TextAlign.Center,
                    color = Color.Black,
                    modifier = Modifier
                        .padding(vertical = 30.dp, horizontal = 20.dp)
                )

                // Buttons row
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(56.dp)
                ) {
                    // Decline button ("後で")
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                            .background(Color.Gray.copy(alpha = 0.1f))
                            .clickable { onDecline() },
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            "後で",
                            fontSize = 16.sp,
                            color = Color.Gray
                        )
                    }

                    // Divider
                    Divider(
                        modifier = Modifier
                            .width(1.dp)
                            .fillMaxHeight(),
                        color = Color.Gray.copy(alpha = 0.3f)
                    )

                    // Share button ("シェアする")
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                            .clickable { onShare() },
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            "シェアする",
                            fontSize = 16.sp,
                            fontWeight = FontWeight.Medium,
                            color = Color.Blue
                        )
                    }
                }
            }
        }
    }
}
