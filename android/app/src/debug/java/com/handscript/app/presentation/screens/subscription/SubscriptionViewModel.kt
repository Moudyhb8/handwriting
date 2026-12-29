package com.handscript.app.presentation.screens.subscription

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.handscript.app.auth.AuthRepository
import com.handscript.app.billing.SubscriptionManager
import com.handscript.app.billing.ReceiptStatus
import com.handscript.app.billing.UsageSnapshot
import com.handscript.app.billing.UsageTracker
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.drop
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class SubscriptionViewModel @Inject constructor(
    private val subscriptionManager: SubscriptionManager,
    private val usageTracker: UsageTracker,
    auth: AuthRepository,
) : ViewModel() {
    val connectionState = subscriptionManager.connectionState
    val products = subscriptionManager.productDetails
    private val _receipt = MutableStateFlow(ReceiptStatus.IDLE)
    private var checking: Job? = null
    val receipt = _receipt.asStateFlow()
    val usage: StateFlow<UsageSnapshot> = usageTracker.snapshot
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), UsageSnapshot())

    init {
        viewModelScope.launch { subscriptionManager.purchaseUpdates.collect { invalidateCheck() } }
        viewModelScope.launch { auth.session.drop(1).collect { invalidateCheck() } }
    }

    // A changed account or Play purchase invalidates the displayed result without resending the receipt.
    private fun invalidateCheck() {
        checking?.cancel()
        _receipt.value = ReceiptStatus.IDLE
    }

    fun start() {
        viewModelScope.launch { usageTracker.hydrate() }
        subscriptionManager.startConnection()
    }

    fun restorePurchases() {
        if (_receipt.value == ReceiptStatus.CHECKING) return
        _receipt.value = ReceiptStatus.CHECKING
        checking = viewModelScope.launch {
            val result = subscriptionManager.restorePurchases()
            _receipt.compareAndSet(ReceiptStatus.CHECKING, result)
        }
    }
}
