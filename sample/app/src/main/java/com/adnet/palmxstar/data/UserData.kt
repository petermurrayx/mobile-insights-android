// ============================================================================
// UserData.kt - Shared data model with persistence
// ============================================================================
package com.example.palmistryshowcase.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.*
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import java.util.*

private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "user_data")

class UserDataRepository(private val context: Context) {
    companion object {
        private val DATE_OF_BIRTH = longPreferencesKey("date_of_birth")
        private val TODAY_FORTUNE = stringPreferencesKey("today_fortune")
        private val PALM_READING = stringPreferencesKey("palm_reading")
        private val FORTUNE_LAST_READ = longPreferencesKey("fortune_last_read")
        private val ZODIAC_SIGN = stringPreferencesKey("zodiac_sign")
        private val ZODIAC_NAME = stringPreferencesKey("zodiac_name")
        private val DAILY_RANKING = intPreferencesKey("daily_ranking")
        private val LUCKY_COLOR = stringPreferencesKey("lucky_color")
        private val LUCKY_ITEM = stringPreferencesKey("lucky_item")

        // ✅ FIX: Purchase tracking fields (matching iOS UserData)
        private val HAS_USED_FREE_READING = booleanPreferencesKey("has_used_free_reading")
        private val HAS_PURCHASED_CURRENT_READING = booleanPreferencesKey("has_purchased_current_reading")
        private val CURRENT_PURCHASE_TRANSACTION_ID = stringPreferencesKey("current_purchase_transaction_id")
        private val CONSUMED_TRANSACTION_IDS = stringSetPreferencesKey("consumed_transaction_ids")

        // ✅ NEW: Reading tracking fields (1 reading = 2 hands)
        private val HANDS_SCANNED_IN_CURRENT_READING = intPreferencesKey("hands_scanned_current_reading")
        private val HAS_EARNED_SHARE_READING = booleanPreferencesKey("has_earned_share_reading")
        private val LAST_READING_WAS_PAID = booleanPreferencesKey("last_reading_was_paid")

        // ✅ NEW: Share system flags
        private val HAS_EVER_MADE_PURCHASE = booleanPreferencesKey("has_ever_made_purchase")
        private val IS_COMING_FROM_SHARE_BUTTON = booleanPreferencesKey("is_coming_from_share_button")

        // ✅ NEW: Puzzle game tracking (matching iOS UserData)
        private val PUZZLES_COMPLETED = intPreferencesKey("puzzles_completed")
        private val COMPLETED_PUZZLE_INDICES = stringSetPreferencesKey("completed_puzzle_indices")
        private val LAST_PUZZLE_DATE = stringPreferencesKey("last_puzzle_date")
    }

    val userDataFlow: Flow<UserData> = context.dataStore.data.map { prefs ->
        UserData(
            dateOfBirth = prefs[DATE_OF_BIRTH]?.let { Date(it) }
                ?: Date(0), // Default to Date(0) so isDOBSet returns false on fresh install
            todayFortune = prefs[TODAY_FORTUNE] ?: "",
            palmReading = prefs[PALM_READING] ?: "",
            todaysFortuneLastRead = prefs[FORTUNE_LAST_READ]?.let { Date(it) }
                ?: Date(0),
            zodiacSign = prefs[ZODIAC_SIGN] ?: "",
            zodiacName = prefs[ZODIAC_NAME] ?: "",
            dailyRanking = prefs[DAILY_RANKING] ?: 0,
            luckyColor = prefs[LUCKY_COLOR] ?: "",
            luckyItem = prefs[LUCKY_ITEM] ?: "",
            // ✅ FIX: Purchase tracking fields
            hasUsedFreeReading = prefs[HAS_USED_FREE_READING] ?: false,
            hasPurchasedCurrentReading = prefs[HAS_PURCHASED_CURRENT_READING] ?: false,
            currentPurchaseTransactionId = prefs[CURRENT_PURCHASE_TRANSACTION_ID],
            consumedTransactionIds = prefs[CONSUMED_TRANSACTION_IDS] ?: emptySet(),
            // ✅ NEW: Reading tracking fields
            handsScannedInCurrentReading = prefs[HANDS_SCANNED_IN_CURRENT_READING] ?: 0,
            hasEarnedShareReading = prefs[HAS_EARNED_SHARE_READING] ?: false,
            lastReadingWasPaid = prefs[LAST_READING_WAS_PAID] ?: false,
            // ✅ NEW: Share system flags
            hasEverMadePurchase = prefs[HAS_EVER_MADE_PURCHASE] ?: false,
            isComingFromShareButton = prefs[IS_COMING_FROM_SHARE_BUTTON] ?: false,
            // ✅ NEW: Puzzle game tracking
            puzzlesCompleted = prefs[PUZZLES_COMPLETED] ?: 0,
            completedPuzzleIndices = prefs[COMPLETED_PUZZLE_INDICES]
                ?.mapNotNull { it.toIntOrNull() }
                ?.toSet() ?: emptySet(),
            lastPuzzleDate = prefs[LAST_PUZZLE_DATE] ?: ""
        )
    }

    suspend fun getUserData(): UserData = userDataFlow.first()

    suspend fun updateDateOfBirth(date: Date) {
        context.dataStore.edit { prefs ->
            prefs[DATE_OF_BIRTH] = date.time
        }
    }

    suspend fun updateFortune(fortune: String, readDate: Date) {
        context.dataStore.edit { prefs ->
            prefs[TODAY_FORTUNE] = fortune
            prefs[FORTUNE_LAST_READ] = readDate.time
        }
    }

    suspend fun updateZodiacInfo(
        zodiacSign: String,
        zodiacName: String,
        ranking: Int,
        luckyColor: String,
        luckyItem: String
    ) {
        context.dataStore.edit { prefs ->
            prefs[ZODIAC_SIGN] = zodiacSign
            prefs[ZODIAC_NAME] = zodiacName
            prefs[DAILY_RANKING] = ranking
            prefs[LUCKY_COLOR] = luckyColor
            prefs[LUCKY_ITEM] = luckyItem
        }
    }

    suspend fun updatePalmReading(reading: String) {
        context.dataStore.edit { prefs ->
            prefs[PALM_READING] = reading
        }
    }

    suspend fun clearPalmReading() {
        context.dataStore.edit { prefs ->
            prefs.remove(PALM_READING)
        }
    }

    suspend fun clearDateOfBirth() {
        context.dataStore.edit { prefs ->
            prefs.remove(DATE_OF_BIRTH)
        }
    }

    suspend fun clearFortuneData() {
        context.dataStore.edit { prefs ->
            prefs.remove(TODAY_FORTUNE)
            prefs.remove(FORTUNE_LAST_READ)
            prefs.remove(ZODIAC_SIGN)
            prefs.remove(ZODIAC_NAME)
            prefs.remove(DAILY_RANKING)
            prefs.remove(LUCKY_COLOR)
            prefs.remove(LUCKY_ITEM)
        }
    }

    // ✅ FIX: Purchase management functions (matching iOS)
    suspend fun markFreeReadingAsUsed() {
        context.dataStore.edit { prefs ->
            prefs[HAS_USED_FREE_READING] = true
        }
    }

    suspend fun markCurrentReadingAsPurchased(transactionId: String) {
        context.dataStore.edit { prefs ->
            // Check if already consumed (double-spend prevention)
            val consumedIds = prefs[CONSUMED_TRANSACTION_IDS] ?: emptySet()
            if (consumedIds.contains(transactionId)) {
                android.util.Log.e("UserData", "🚨 [SECURITY] Transaction $transactionId already consumed!")
                return@edit
            }

            prefs[HAS_PURCHASED_CURRENT_READING] = true
            prefs[CURRENT_PURCHASE_TRANSACTION_ID] = transactionId
            // ✅ NEW: Mark that user has ever made a purchase (unlocks share button)
            prefs[HAS_EVER_MADE_PURCHASE] = true
            android.util.Log.d("UserData", "💰 [Purchase] Marked reading as purchased with transaction: $transactionId")
            android.util.Log.d("UserData", "🎁 [Share] Unlocked share button (hasEverMadePurchase = true)")
        }
    }

    suspend fun consumeCurrentReadingPurchase() {
        context.dataStore.edit { prefs ->
            val transactionId = prefs[CURRENT_PURCHASE_TRANSACTION_ID]
            if (transactionId != null) {
                // Add to consumed IDs
                val consumedIds = (prefs[CONSUMED_TRANSACTION_IDS] ?: emptySet()).toMutableSet()
                consumedIds.add(transactionId)

                // Keep only last 100 to prevent unbounded growth
                if (consumedIds.size > 100) {
                    val sorted = consumedIds.toList().takeLast(100)
                    consumedIds.clear()
                    consumedIds.addAll(sorted)
                }

                prefs[CONSUMED_TRANSACTION_IDS] = consumedIds
                android.util.Log.d("UserData", "💳 [Double-Spend Prevention] Marked transaction $transactionId as consumed")
            }

            prefs[HAS_PURCHASED_CURRENT_READING] = false
            prefs.remove(CURRENT_PURCHASE_TRANSACTION_ID)
            android.util.Log.d("UserData", "🔄 [Consumable Purchase] Purchase consumed - next reading requires new purchase")
        }
    }

    // ============================================================================
    // ✅ NEW: Reading tracking business logic (Phase A - methods defined, not yet called)
    // ============================================================================

    /**
     * Check if user can proceed with reading without payment
     * Returns true if: within free limit OR has share credit
     */
    suspend fun canProceedWithReading(): Boolean {
        val data = getUserData()
        val isWithinFreeLimit = !data.hasUsedFreeReading && data.handsScannedInCurrentReading < 2
        val hasShareCredit = data.hasEarnedShareReading && data.handsScannedInCurrentReading < 2

        android.util.Log.d("UserData", "👋 [Reading Check] Can proceed?")
        android.util.Log.d("UserData", "   - Within free limit: $isWithinFreeLimit (hasUsedFree: ${data.hasUsedFreeReading}, count: ${data.handsScannedInCurrentReading})")
        android.util.Log.d("UserData", "   - Has share credit: $hasShareCredit (hasEarned: ${data.hasEarnedShareReading}, count: ${data.handsScannedInCurrentReading})")

        return isWithinFreeLimit || hasShareCredit
    }

    /**
     * Increment hand count after successful API analysis
     * @param wasPaid true if this hand required payment, false if free/share credit
     * @return true if this completed the reading (2nd hand), false if first hand
     */
    suspend fun incrementHandCount(wasPaid: Boolean): Boolean {
        var readingCompleted = false

        context.dataStore.edit { prefs ->
            val current = prefs[HANDS_SCANNED_IN_CURRENT_READING] ?: 0
            prefs[HANDS_SCANNED_IN_CURRENT_READING] = current + 1

            // Track if ANY hand in current reading was paid (cumulative OR)
            val wasAnyHandPaid = prefs[LAST_READING_WAS_PAID] ?: false
            prefs[LAST_READING_WAS_PAID] = wasAnyHandPaid || wasPaid

            android.util.Log.d("UserData", "👋 [Hand Tracking] Hand count incremented to ${current + 1}, wasPaid=$wasPaid, cumulative=${wasAnyHandPaid || wasPaid}")

            // After 2nd hand
            if (current + 1 >= 2) {
                readingCompleted = true
                val hasUsedFree = prefs[HAS_USED_FREE_READING] ?: false
                val hasEarnedShare = prefs[HAS_EARNED_SHARE_READING] ?: false

                // Mark free reading as used if this was the first free reading
                if (!hasUsedFree && !wasPaid) {
                    prefs[HAS_USED_FREE_READING] = true
                    android.util.Log.d("UserData", "🎁 [First Free] Marked first free reading as used")
                }

                // Consume share credit if used
                if (hasEarnedShare && !wasPaid) {
                    prefs[HAS_EARNED_SHARE_READING] = false
                    android.util.Log.d("UserData", "🎁 [Share Credit] Share credit consumed")
                }

                // Auto-reset hand count for next reading
                prefs[HANDS_SCANNED_IN_CURRENT_READING] = 0
                android.util.Log.d("UserData", "🔄 [Auto-Reset] Hand count reset to 0 for next reading")
                // NOTE: LAST_READING_WAS_PAID is NOT reset here - needed for share popup check
            }
        }

        return readingCompleted
    }

    /**
     * Reset reading state after share popup is shown/dismissed
     * Clears LAST_READING_WAS_PAID flag to prepare for next reading
     */
    suspend fun resetReadingState() {
        context.dataStore.edit { prefs ->
            prefs[LAST_READING_WAS_PAID] = false
            android.util.Log.d("UserData", "🔄 [Reset] Reading state reset - ready for next reading")
        }
    }

    /**
     * Mark that user earned a free reading via sharing
     */
    suspend fun markShareReadingAsEarned() {
        context.dataStore.edit { prefs ->
            prefs[HAS_EARNED_SHARE_READING] = true
            android.util.Log.d("UserData", "🎁 [Share] Earned free reading via share!")
        }
    }

    /**
     * Check if user has earned share credit (without checking hand count)
     */
    suspend fun hasEarnedShareReading(): Boolean {
        return getUserData().hasEarnedShareReading
    }

    /**
     * Check if should show share popup
     * Show popup if:
     * - Last reading was paid
     * - User hasn't already earned share credit
     *
     * NOTE: We don't check handsScannedInCurrentReading >= 2 because
     * the hand count is reset to 0 BEFORE the results screen shows!
     * The lastReadingWasPaid flag is kept specifically for this check.
     */
    suspend fun shouldShowSharePopup(): Boolean {
        val data = getUserData()
        val shouldShow = data.lastReadingWasPaid &&
                        !data.hasEarnedShareReading

        android.util.Log.d("UserData", "🎁 [Share Popup] Should show? $shouldShow")
        android.util.Log.d("UserData", "   - Was paid: ${data.lastReadingWasPaid}")
        android.util.Log.d("UserData", "   - Has earned share: ${data.hasEarnedShareReading}")
        android.util.Log.d("UserData", "   - Hands scanned: ${data.handsScannedInCurrentReading} (reset to 0 after reading completes)")

        return shouldShow
    }

    /**
     * Check if current reading is complete (2 hands scanned)
     */
    suspend fun isReadingComplete(): Boolean {
        return getUserData().handsScannedInCurrentReading >= 2
    }

    /**
     * ✅ NEW: Set flag when user taps share button on paywall
     * This flag triggers the share popup to show after results load
     */
    suspend fun setComingFromShareButton(value: Boolean) {
        context.dataStore.edit { prefs ->
            prefs[IS_COMING_FROM_SHARE_BUTTON] = value
        }
        android.util.Log.d("UserData", "🎁 [Share] isComingFromShareButton = $value")
    }

    /**
     * ✅ NEW: Check if user is coming from share button
     */
    suspend fun isComingFromShareButton(): Boolean {
        return getUserData().isComingFromShareButton
    }

    // ============================================================================
    // ✅ NEW: Puzzle Game Tracking Methods (matching iOS UserData)
    // ============================================================================

    /**
     * Increment total lifetime completed puzzles counter
     */
    suspend fun incrementPuzzlesCompleted() {
        context.dataStore.edit { prefs ->
            val current = prefs[PUZZLES_COMPLETED] ?: 0
            prefs[PUZZLES_COMPLETED] = current + 1
            android.util.Log.d("UserData", "🎨 [Puzzle] Total puzzles completed: ${current + 1}")
        }
    }

    /**
     * Mark a puzzle as completed for today
     * @param index Puzzle index (0-4)
     */
    suspend fun markPuzzleCompleted(index: Int) {
        checkAndResetDailyPuzzles()

        val today = getCurrentDate()
        context.dataStore.edit { prefs ->
            prefs[LAST_PUZZLE_DATE] = today

            val currentIndices = prefs[COMPLETED_PUZZLE_INDICES]
                ?.mapNotNull { it.toIntOrNull() }
                ?.toSet() ?: emptySet()

            val updated = currentIndices + index
            prefs[COMPLETED_PUZZLE_INDICES] = updated.map { it.toString() }.toSet()

            android.util.Log.d("UserData", "🎨 [Puzzle] Marked puzzle $index as completed. Total today: ${updated.size}/5")
        }
    }

    /**
     * Check if a specific puzzle is completed today
     * @param index Puzzle index (0-4)
     * @return true if puzzle is completed, false otherwise
     */
    suspend fun isPuzzleCompleted(index: Int): Boolean {
        checkAndResetDailyPuzzles()

        return context.dataStore.data.first().let { prefs ->
            prefs[COMPLETED_PUZZLE_INDICES]
                ?.mapNotNull { it.toIntOrNull() }
                ?.contains(index) == true
        }
    }

    /**
     * Get all completed puzzle indices for today
     * @return Set of completed puzzle indices (0-4)
     */
    suspend fun getCompletedPuzzleIndices(): Set<Int> {
        checkAndResetDailyPuzzles()

        return context.dataStore.data.first().let { prefs ->
            prefs[COMPLETED_PUZZLE_INDICES]
                ?.mapNotNull { it.toIntOrNull() }
                ?.toSet() ?: emptySet()
        }
    }

    /**
     * Check if it's a new day and reset daily puzzle completion if needed
     * Called automatically before any puzzle completion check
     */
    private suspend fun checkAndResetDailyPuzzles() {
        val today = getCurrentDate()
        context.dataStore.edit { prefs ->
            val lastDate = prefs[LAST_PUZZLE_DATE] ?: ""
            if (lastDate != today) {
                // New day - reset completed indices
                prefs[COMPLETED_PUZZLE_INDICES] = emptySet()
                prefs[LAST_PUZZLE_DATE] = today
                android.util.Log.d("UserData", "🎨 [Puzzle] New day detected - reset daily puzzles")
            }
        }
    }

    /**
     * Get current date in yyyy-MM-dd format
     * @return Current date string
     */
    private fun getCurrentDate(): String {
        return java.text.SimpleDateFormat("yyyy-MM-dd", java.util.Locale.US)
            .format(java.util.Date())
    }
}

data class UserData(
    val dateOfBirth: Date,
    val todayFortune: String,
    val palmReading: String,
    val todaysFortuneLastRead: Date,
    val zodiacSign: String = "",
    val zodiacName: String = "",
    val dailyRanking: Int = 0,
    val luckyColor: String = "",
    val luckyItem: String = "",
    // ✅ FIX: Purchase tracking (matching iOS)
    val hasUsedFreeReading: Boolean = false,
    val hasPurchasedCurrentReading: Boolean = false,
    val currentPurchaseTransactionId: String? = null,
    val consumedTransactionIds: Set<String> = emptySet(),
    // ✅ NEW: Reading tracking (1 reading = 2 hands)
    val handsScannedInCurrentReading: Int = 0,
    val hasEarnedShareReading: Boolean = false,
    val lastReadingWasPaid: Boolean = false,
    // ✅ NEW: Share system flags
    val hasEverMadePurchase: Boolean = false,
    val isComingFromShareButton: Boolean = false,
    // ✅ NEW: Puzzle game tracking (matching iOS)
    val puzzlesCompleted: Int = 0,  // Total lifetime completed puzzles
    val completedPuzzleIndices: Set<Int> = emptySet(),  // Which of today's 5 puzzles are done (0-4)
    val lastPuzzleDate: String = ""  // Date of last puzzle completion (yyyy-MM-dd format)
)