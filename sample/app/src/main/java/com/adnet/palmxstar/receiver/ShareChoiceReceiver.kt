// ============================================================================
// ShareChoiceReceiver.kt - Tracks when user selects an app from share sheet
// ============================================================================
package com.example.palmistryshowcase.receiver

import android.content.BroadcastReceiver
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.util.Log
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

/**
 * BroadcastReceiver that gets called when user selects an app from the share sheet.
 *
 * This receiver is triggered by Intent.EXTRA_CHOSEN_COMPONENT when a user picks
 * an app to share with. We use this as a signal that the user intends to share,
 * even though we can't verify if they actually complete the share.
 *
 * When triggered, we grant a free reading credit to the user.
 */
class ShareChoiceReceiver : BroadcastReceiver() {

    companion object {
        const val ACTION_SHARE_CHOICE = "com.example.palmistryshowcase.SHARE_CHOICE"
        private const val TAG = "ShareChoiceReceiver"
    }

    override fun onReceive(context: Context, intent: Intent) {
        Log.d(TAG, "🔔 [Share Choice] Receiver triggered!")
        Log.d(TAG, "   Intent action: ${intent.action ?: "null"}")
        Log.d(TAG, "   Intent extras: ${intent.extras?.keySet()?.joinToString() ?: "none"}")

        // Get the component name of the app the user selected
        val chosenComponent = intent.getParcelableExtra<ComponentName>(Intent.EXTRA_CHOSEN_COMPONENT)

        if (chosenComponent != null) {
            Log.d(TAG, "✅ [Share Choice] User selected an app!")
            Log.d(TAG, "   Package: ${chosenComponent.packageName}")
            Log.d(TAG, "   Class: ${chosenComponent.className}")

            // Grant share credit using UserDataRepository
            val pendingResult = goAsync()
            CoroutineScope(Dispatchers.IO).launch {
                try {
                    val userDataRepository = com.example.palmistryshowcase.data.UserDataRepository(context)
                    userDataRepository.markShareReadingAsEarned()
                    Log.d(TAG, "💰 [Share Credit] Successfully granted free reading!")
                } catch (e: Exception) {
                    Log.e(TAG, "❌ [Share Credit] Failed to grant: ${e.message}", e)
                } finally {
                    pendingResult.finish()
                }
            }
        } else {
            Log.w(TAG, "⚠️ [Share Choice] No EXTRA_CHOSEN_COMPONENT in intent")
            Log.w(TAG, "   This means the receiver was called but without component info")
            Log.w(TAG, "   User may have canceled or Android version doesn't support this feature")
        }
    }
}
