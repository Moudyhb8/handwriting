package com.handscript.app.billing

import android.content.Context
import com.android.billingclient.api.PendingPurchasesParams
import com.android.billingclient.api.BillingClient
import com.android.billingclient.api.BillingClientStateListener
import com.android.billingclient.api.BillingFlowParams
import com.android.billingclient.api.BillingResult
import com.android.billingclient.api.ProductDetails
import com.android.billingclient.api.Purchase
import com.android.billingclient.api.PurchasesUpdatedListener
import com.android.billingclient.api.QueryProductDetailsParams
import com.android.billingclient.api.QueryPurchasesParams
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withTimeoutOrNull
import kotlin.coroutines.resume
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Google Play Billing integration scaffold.
 * Product IDs and server-side entitlement checks require Play Console + backend config.
 * Do not trust client-side premium flags alone.
 */
@Singleton
class SubscriptionManager @Inject constructor(
    @ApplicationContext context: Context,
    private val verifier: PlayVerification,
) : PurchasesUpdatedListener {

    private val _connectionState = MutableStateFlow(BillingConnectionState.DISCONNECTED)
    val connectionState: StateFlow<BillingConnectionState> = _connectionState.asStateFlow()

    private val _productDetails = MutableStateFlow<List<ProductDetails>>(emptyList())
    val productDetails: StateFlow<List<ProductDetails>> = _productDetails.asStateFlow()

    private val updated = MutableSharedFlow<Unit>(extraBufferCapacity = 1)
    internal val purchaseUpdates = updated.asSharedFlow()
    private val verificationLock = Mutex()

    private val billingClient = BillingClient.newBuilder(context)
        .setListener(this)
        .enablePendingPurchases(PendingPurchasesParams.newBuilder().enableOneTimeProducts().build())
        .build()

    fun startConnection() {
        if (_connectionState.value == BillingConnectionState.CONNECTING) return
        if (billingClient.isReady) {
            _connectionState.value = BillingConnectionState.CONNECTED
            queryProducts()
            return
        }
        _connectionState.value = BillingConnectionState.CONNECTING
        billingClient.startConnection(object : BillingClientStateListener {
            override fun onBillingSetupFinished(result: BillingResult) {
                if (result.responseCode == BillingClient.BillingResponseCode.OK) {
                    _connectionState.value = BillingConnectionState.CONNECTED
                    queryProducts()
                } else {
                    _connectionState.value = BillingConnectionState.ERROR
                }
            }

            override fun onBillingServiceDisconnected() {
                _connectionState.value = BillingConnectionState.DISCONNECTED
            }
        })
    }

    fun queryProducts(productIds: List<String> = DEFAULT_PRODUCTS) {
        _productDetails.value = emptyList()
        if (!billingClient.isReady || productIds.isEmpty()) return
        val products = productIds.map {
            QueryProductDetailsParams.Product.newBuilder()
                .setProductId(it)
                .setProductType(BillingClient.ProductType.SUBS)
                .build()
        }
        val params = QueryProductDetailsParams.newBuilder().setProductList(products).build()
        billingClient.queryProductDetailsAsync(params) { result, productDetailsList ->
            if (result.responseCode == BillingClient.BillingResponseCode.OK) {
                _productDetails.value = productDetailsList.productDetailsList.filter { it.productId in productIds }
            }
        }
    }

    // Deliberately no launch or client acknowledgement. Only prepare an existing Play base plan.
    internal suspend fun prepareCheckout(product: ProductDetails, basePlanId: String): BillingFlowParams? {
        if (!billingClient.isReady || product !in productDetails.value ||
            product.packageName != PlayVerification.PACKAGE || product.productId !in DEFAULT_PRODUCTS ||
            product.productType != BillingClient.ProductType.SUBS) return null
        val offer = product.subscriptionOfferDetails.orEmpty().singleOrNull {
            it.basePlanId == basePlanId && it.offerId == null && it.offerToken.isNotBlank()
        } ?: return null
        return verifier.forCheckout { accountId ->
            val item = BillingFlowParams.ProductDetailsParams.newBuilder()
                .setProductDetails(product).setOfferToken(offer.offerToken).build()
            BillingFlowParams.newBuilder().setObfuscatedAccountId(accountId)
                .setProductDetailsParamsList(listOf(item)).build()
        }
    }

    internal suspend fun restorePurchases(): ReceiptStatus = verificationLock.withLock {
        verifier.restore {
            if (!billingClient.isReady) return@restore null
            withTimeoutOrNull(12_000) {
                suspendCancellableCoroutine<List<PlayReceipt>?> { task ->
                    val params = QueryPurchasesParams.newBuilder()
                        .setProductType(BillingClient.ProductType.SUBS).build()
                    billingClient.queryPurchasesAsync(params) { result, purchases ->
                        if (!task.isActive) return@queryPurchasesAsync
                        val receipts = if (result.responseCode == BillingClient.BillingResponseCode.OK) {
                            runCatching {
                                purchases.map { p ->
                                    PlayReceipt(p.packageName, p.productsList.map { it.productId },
                                        p.purchaseState, p.accountIdentifiers?.obfuscatedAccountId, p.purchaseToken)
                                }
                            }.getOrNull()
                        } else null
                        task.resume(receipts)
                    }
                }
            }
        }
    }

    // Never use callback data as a grant. A foreground observer can repeat the restore query.
    override fun onPurchasesUpdated(result: BillingResult, purchases: MutableList<Purchase>?) {
        if (result.responseCode == BillingClient.BillingResponseCode.OK) updated.tryEmit(Unit)
    }

    companion object {
        val DEFAULT_PRODUCTS = listOf(
            "handscript_premium_monthly",
            "handscript_premium_yearly",
        )
    }
}

enum class BillingConnectionState {
    DISCONNECTED, CONNECTING, CONNECTED, ERROR
}
