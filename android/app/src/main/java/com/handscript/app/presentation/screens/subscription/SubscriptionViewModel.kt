package com.handscript.app.presentation.screens.subscription

import android.app.Activity
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.android.billingclient.api.ProductDetails
import com.handscript.app.billing.SubscriptionManager
import com.handscript.app.billing.UsageSnapshot
import com.handscript.app.billing.UsageTracker
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class SubscriptionViewModel @Inject constructor(
    private val subscriptionManager: SubscriptionManager,
    private val usageTracker: UsageTracker,
) : ViewModel() {
    val connectionState = subscriptionManager.connectionState
    val products = subscriptionManager.productDetails
    val usage: StateFlow<UsageSnapshot> = usageTracker.snapshot
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), UsageSnapshot())

    fun start() {
        viewModelScope.launch { usageTracker.hydrate() }
        subscriptionManager.startConnection()
    }

    fun purchase(activity: Activity, details: ProductDetails) {
        // Real charges require Play Console products — still safe to open the billing sheet locally.
        subscriptionManager.launchPurchase(activity, details)
    }

    fun restorePurchases() {
        subscriptionManager.queryProducts()
        subscriptionManager.restorePurchases()
    }
}
