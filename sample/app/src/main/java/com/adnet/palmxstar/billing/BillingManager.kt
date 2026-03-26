// ============================================================================
// BillingManager.kt - Google Play Billing integration (matches iOS StoreKitManager)
// ============================================================================
package com.example.palmistryshowcase.billing

import android.app.Activity
import android.content.Context
import android.util.Log
import com.android.billingclient.api.*
import com.example.palmistryshowcase.data.UserDataRepository
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import javax.inject.Inject
import javax.inject.Singleton

// ✅ FIX: Purchase result sealed class
sealed class PurchaseResult {
    data class Success(val transactionId: String) : PurchaseResult()
    data class Error(val message: String) : PurchaseResult()
    object Cancelled : PurchaseResult()
}

// ✅ FIX: Billing state sealed class
sealed class BillingState {
    object Disconnected : BillingState()
    object Connecting : BillingState()
    object Connected : BillingState()
    data class Error(val message: String) : BillingState()
}

@Singleton
class BillingManager @Inject constructor(
    @ApplicationContext private val context: Context,
    private val userDataRepository: UserDataRepository
) {
    companion object {
        private const val TAG = "BillingManager"
        // ✅ Product ID - must match Google Play Console "アイテム ID"
        // Make sure this EXACTLY matches the "アイテム ID" in Play Console
        private const val PRODUCT_ID = "palm_reading"  // Change this if your Play Console product ID is different
    }

    private val scope = CoroutineScope(Dispatchers.Main)

    // ✅ FIX: Billing client
    private lateinit var billingClient: BillingClient

    // ✅ FIX: Product details (price, etc.)
    private val _productDetails = MutableStateFlow<ProductDetails?>(null)
    val productDetails: StateFlow<ProductDetails?> = _productDetails.asStateFlow()

    // ✅ FIX: Billing connection state
    private val _billingState = MutableStateFlow<BillingState>(BillingState.Disconnected)
    val billingState: StateFlow<BillingState> = _billingState.asStateFlow()

    // ✅ FIX: Purchase result flow for UI observation
    private val _purchaseResult = MutableStateFlow<PurchaseResult?>(null)
    val purchaseResult: StateFlow<PurchaseResult?> = _purchaseResult.asStateFlow()

    init {
        initializeBillingClient()
    }

    // ✅ FIX: Initialize billing client (matches iOS StoreKitManager.init)
    private fun initializeBillingClient() {
        Log.d(TAG, "🏪 [Billing] Initializing Google Play Billing...")

        billingClient = BillingClient.newBuilder(context)
            .setListener { billingResult, purchases ->
                handlePurchasesUpdate(billingResult, purchases)
            }
            .enablePendingPurchases()
            .build()

        connectToBillingService()
    }

    // ✅ FIX: Connect to Google Play Billing service
    private fun connectToBillingService() {
        _billingState.value = BillingState.Connecting
        Log.d(TAG, "🔌 [Billing] Connecting to Google Play Billing service...")

        billingClient.startConnection(object : BillingClientStateListener {
            override fun onBillingSetupFinished(billingResult: BillingResult) {
                if (billingResult.responseCode == BillingClient.BillingResponseCode.OK) {
                    _billingState.value = BillingState.Connected
                    Log.d(TAG, "✅ [Billing] Connected to Google Play Billing")

                    // ✅ PHASE B: Recover any existing purchases (protect user purchases!)
                    recoverExistingPurchases()

                    // Query product details once connected
                    queryProductDetails()
                } else {
                    val errorMsg = "Billing setup failed: ${billingResult.debugMessage}"
                    _billingState.value = BillingState.Error(errorMsg)
                    Log.e(TAG, "❌ [Billing] $errorMsg")
                }
            }

            override fun onBillingServiceDisconnected() {
                _billingState.value = BillingState.Disconnected
                Log.w(TAG, "⚠️ [Billing] Disconnected from Google Play Billing - will retry")
                // Retry connection
                connectToBillingService()
            }
        })
    }

    // ✅ FIX: Query product details (price, description)
    private fun queryProductDetails() {
        Log.d(TAG, "🔍 [Billing] Querying product details for: $PRODUCT_ID")

        // First, let's query ALL available products to debug what Play Store has
        Log.d(TAG, "🔍 [DEBUG] Attempting to discover ALL available products...")

        // Try multiple common product IDs to see what exists
        val testProductIds = listOf(
            PRODUCT_ID,           // palm_reading
            "1-time-reading",     // The offer ID you mentioned
            "palm_unlock",        // Old potential ID
            "premium_reading",    // Common variant
            "unlock"              // Your tag name
        )

        val queryProductDetailsParams = QueryProductDetailsParams.newBuilder()
            .setProductList(
                testProductIds.map { productId ->
                    QueryProductDetailsParams.Product.newBuilder()
                        .setProductId(productId)
                        .setProductType(BillingClient.ProductType.INAPP)
                        .build()
                }
            )
            .build()

        billingClient.queryProductDetailsAsync(queryProductDetailsParams) { billingResult, productDetailsList ->
            Log.d(TAG, "📦 [DEBUG] Query response code: ${billingResult.responseCode}")
            Log.d(TAG, "📦 [DEBUG] Query debug message: ${billingResult.debugMessage}")
            Log.d(TAG, "📦 [DEBUG] Products found: ${productDetailsList.size}")

            // Log ALL products found
            productDetailsList.forEachIndexed { index, product ->
                Log.d(TAG, "📦 [DEBUG] Product #$index:")
                Log.d(TAG, "   - ID: ${product.productId}")
                Log.d(TAG, "   - Title: ${product.title}")
                Log.d(TAG, "   - Description: ${product.description}")
                Log.d(TAG, "   - Type: ${product.productType}")
                Log.d(TAG, "   - Price: ${product.oneTimePurchaseOfferDetails?.formattedPrice ?: "N/A"}")
            }

            if (billingResult.responseCode == BillingClient.BillingResponseCode.OK) {
                // Try to find our specific product
                val targetProduct = productDetailsList.find { it.productId == PRODUCT_ID }

                if (targetProduct != null) {
                    _productDetails.value = targetProduct
                    Log.d(TAG, "✅ [Billing] Product details loaded: ${targetProduct.title} - ${targetProduct.oneTimePurchaseOfferDetails?.formattedPrice}")
                } else if (productDetailsList.isNotEmpty()) {
                    // If we found ANY product, use the first one and warn
                    val firstProduct = productDetailsList[0]
                    _productDetails.value = firstProduct
                    Log.w(TAG, "⚠️ [Billing] Using fallback product: ${firstProduct.productId} instead of $PRODUCT_ID")
                    Log.w(TAG, "⚠️ [Billing] Please update PRODUCT_ID constant to: ${firstProduct.productId}")
                } else {
                    Log.e(TAG, "❌ [Billing] No products found at all!")
                    Log.e(TAG, "❌ [Billing] Tested IDs: ${testProductIds.joinToString()}")
                    Log.e(TAG, "❌ [Billing] Please check Play Console product setup")
                }
            } else {
                Log.e(TAG, "❌ [Billing] Failed to query products: ${billingResult.debugMessage}")
                Log.e(TAG, "❌ [Billing] Response code: ${billingResult.responseCode}")
            }
        }
    }

    // ✅ FIX: Launch purchase flow (called from PaywallScreen)
    fun launchPurchaseFlow(activity: Activity) {
        val product = _productDetails.value
        if (product == null) {
            Log.e(TAG, "❌ [Billing] Cannot launch purchase - product details not loaded")
            _purchaseResult.value = PurchaseResult.Error("商品情報を読み込めませんでした")
            return
        }

        if (_billingState.value != BillingState.Connected) {
            Log.e(TAG, "❌ [Billing] Cannot launch purchase - not connected")
            _purchaseResult.value = PurchaseResult.Error("購入サービスに接続できませんでした")
            return
        }

        Log.d(TAG, "🛒 [Billing] Launching purchase flow for: $PRODUCT_ID")

        val productDetailsParamsList = listOf(
            BillingFlowParams.ProductDetailsParams.newBuilder()
                .setProductDetails(product)
                .build()
        )

        val billingFlowParams = BillingFlowParams.newBuilder()
            .setProductDetailsParamsList(productDetailsParamsList)
            .build()

        val billingResult = billingClient.launchBillingFlow(activity, billingFlowParams)

        if (billingResult.responseCode != BillingClient.BillingResponseCode.OK) {
            Log.e(TAG, "❌ [Billing] Failed to launch purchase flow: ${billingResult.debugMessage}")
            _purchaseResult.value = PurchaseResult.Error("購入を開始できませんでした")
        }
    }

    // ✅ FIX: Handle purchase updates (callback from billing client)
    private fun handlePurchasesUpdate(billingResult: BillingResult, purchases: List<Purchase>?) {
        when (billingResult.responseCode) {
            BillingClient.BillingResponseCode.OK -> {
                if (purchases != null) {
                    Log.d(TAG, "💰 [Billing] Purchase successful - processing ${purchases.size} purchase(s)")
                    purchases.forEach { purchase ->
                        processPurchase(purchase)
                    }
                } else {
                    Log.w(TAG, "⚠️ [Billing] Purchase OK but no purchases returned")
                }
            }
            BillingClient.BillingResponseCode.USER_CANCELED -> {
                Log.d(TAG, "🚫 [Billing] Purchase cancelled by user")
                _purchaseResult.value = PurchaseResult.Cancelled
            }
            else -> {
                val errorMsg = "購入に失敗しました: ${billingResult.debugMessage}"
                Log.e(TAG, "❌ [Billing] $errorMsg")
                _purchaseResult.value = PurchaseResult.Error(errorMsg)
            }
        }
    }

    // ✅ FIX: Process successful purchase (verify, acknowledge, mark in UserData)
    private fun processPurchase(purchase: Purchase) {
        Log.d(TAG, "🔐 [Billing] Processing purchase: ${purchase.orderId}")
        Log.d(TAG, "   - Purchase state: ${purchase.purchaseState}")
        Log.d(TAG, "   - Products: ${purchase.products}")
        Log.d(TAG, "   - Transaction ID: ${purchase.orderId}")

        // ✅ FIX: Verify purchase is valid
        if (purchase.purchaseState != Purchase.PurchaseState.PURCHASED) {
            Log.w(TAG, "⚠️ [Billing] Purchase not in PURCHASED state - ignoring")
            return
        }

        // ✅ FIX: Verify purchase contains our product
        if (!purchase.products.contains(PRODUCT_ID)) {
            Log.w(TAG, "⚠️ [Billing] Purchase does not contain $PRODUCT_ID - ignoring")
            return
        }

        // ✅ FIX: Mark purchase in UserData (double-spend prevention handled there)
        val transactionId = purchase.orderId ?: "unknown_${System.currentTimeMillis()}"
        scope.launch {
            try {
                userDataRepository.markCurrentReadingAsPurchased(transactionId)
                Log.d(TAG, "✅ [Billing] Marked reading as purchased with transaction: $transactionId")
                _purchaseResult.value = PurchaseResult.Success(transactionId)

                // ✅ FIX: Acknowledge purchase (required by Google Play)
                if (!purchase.isAcknowledged) {
                    acknowledgePurchase(purchase)
                } else {
                    Log.d(TAG, "✅ [Billing] Purchase already acknowledged")
                }

            } catch (e: Exception) {
                Log.e(TAG, "❌ [Billing] Failed to process purchase: ${e.message}")
                _purchaseResult.value = PurchaseResult.Error("購入の処理に失敗しました")
            }
        }
    }

    // ✅ FIX: Acknowledge purchase (required by Google Play for non-consumable/subscription)
    // For consumables, we consume instead (done after reading is displayed)
    private fun acknowledgePurchase(purchase: Purchase) {
        Log.d(TAG, "✅ [Billing] Acknowledging purchase: ${purchase.orderId}")

        val acknowledgePurchaseParams = AcknowledgePurchaseParams.newBuilder()
            .setPurchaseToken(purchase.purchaseToken)
            .build()

        billingClient.acknowledgePurchase(acknowledgePurchaseParams) { billingResult ->
            if (billingResult.responseCode == BillingClient.BillingResponseCode.OK) {
                Log.d(TAG, "✅ [Billing] Purchase acknowledged successfully")
            } else {
                Log.e(TAG, "❌ [Billing] Failed to acknowledge purchase: ${billingResult.debugMessage}")
            }
        }
    }

    // ✅ FIX: Consume purchase (called after reading is displayed - matches iOS consumable model)
    fun consumePurchase(transactionId: String) {
        Log.d(TAG, "🔄 [Billing] Consuming purchase: $transactionId")

        scope.launch {
            try {
                // Query purchases to find the one to consume
                val purchasesResult = billingClient.queryPurchasesAsync(
                    QueryPurchasesParams.newBuilder()
                        .setProductType(BillingClient.ProductType.INAPP)
                        .build()
                )

                if (purchasesResult.billingResult.responseCode == BillingClient.BillingResponseCode.OK) {
                    val purchase = purchasesResult.purchasesList.find { it.orderId == transactionId }

                    if (purchase != null) {
                        val consumeParams = ConsumeParams.newBuilder()
                            .setPurchaseToken(purchase.purchaseToken)
                            .build()

                        val consumeResult = billingClient.consumePurchase(consumeParams)

                        if (consumeResult.billingResult.responseCode == BillingClient.BillingResponseCode.OK) {
                            Log.d(TAG, "✅ [Billing] Purchase consumed successfully")
                            // Mark as consumed in UserData
                            userDataRepository.consumeCurrentReadingPurchase()
                        } else {
                            Log.e(TAG, "❌ [Billing] Failed to consume purchase: ${consumeResult.billingResult.debugMessage}")
                        }
                    } else {
                        Log.w(TAG, "⚠️ [Billing] Purchase not found for transaction: $transactionId")
                        // Still mark as consumed in UserData to prevent blocking
                        userDataRepository.consumeCurrentReadingPurchase()
                    }
                } else {
                    Log.e(TAG, "❌ [Billing] Failed to query purchases: ${purchasesResult.billingResult.debugMessage}")
                }
            } catch (e: Exception) {
                Log.e(TAG, "❌ [Billing] Exception consuming purchase: ${e.message}")
            }
        }
    }

    // ✅ PHASE B: Recover existing purchases on app start (protect user purchases!)
    private fun recoverExistingPurchases() {
        scope.launch {
            try {
                Log.d(TAG, "🔍 [Recovery] Checking for existing purchases...")

                val purchasesResult = billingClient.queryPurchasesAsync(
                    QueryPurchasesParams.newBuilder()
                        .setProductType(BillingClient.ProductType.INAPP)
                        .build()
                )

                if (purchasesResult.billingResult.responseCode == BillingClient.BillingResponseCode.OK) {
                    val purchases = purchasesResult.purchasesList.filter {
                        it.products.contains(PRODUCT_ID) && it.purchaseState == Purchase.PurchaseState.PURCHASED
                    }

                    if (purchases.isNotEmpty()) {
                        val purchase = purchases.first()
                        val orderId = purchase.orderId ?: purchase.purchaseToken // Use token as fallback
                        val userData = userDataRepository.getUserData()

                        Log.d(TAG, "💰 [Recovery] Found existing purchase: $orderId")
                        Log.d(TAG, "📊 [Recovery] Current hands scanned: ${userData.handsScannedInCurrentReading}")

                        when {
                            userData.handsScannedInCurrentReading == 0 -> {
                                // User has a purchase but hasn't used it yet - honor it!
                                Log.d(TAG, "🎁 [Recovery] Honoring unused purchase - marking as purchased")
                                userDataRepository.markCurrentReadingAsPurchased(orderId)
                            }
                            userData.handsScannedInCurrentReading >= 2 -> {
                                // User completed reading - consume the purchase
                                Log.d(TAG, "🔄 [Recovery] Reading complete - consuming leftover purchase")
                                consumePurchase(orderId)
                            }
                            else -> {
                                // User is mid-reading (1 hand done) - keep purchase active
                                Log.d(TAG, "⏸️ [Recovery] Mid-reading (${userData.handsScannedInCurrentReading} hands) - keeping purchase active")
                                if (!userData.hasPurchasedCurrentReading) {
                                    userDataRepository.markCurrentReadingAsPurchased(orderId)
                                }
                            }
                        }
                    } else {
                        Log.d(TAG, "✅ [Recovery] No existing purchases found - clean state")
                    }
                } else {
                    Log.e(TAG, "❌ [Recovery] Failed to query purchases: ${purchasesResult.billingResult.debugMessage}")
                }
            } catch (e: Exception) {
                Log.e(TAG, "❌ [Recovery] Exception: ${e.message}")
            }
        }
    }

    // ✅ FIX: Reset purchase result (clear error/success state)
    fun resetPurchaseResult() {
        _purchaseResult.value = null
    }

    // ✅ FIX: Clean up billing client
    fun endConnection() {
        if (::billingClient.isInitialized) {
            billingClient.endConnection()
            Log.d(TAG, "🔌 [Billing] Disconnected from Google Play Billing")
        }
    }
}
