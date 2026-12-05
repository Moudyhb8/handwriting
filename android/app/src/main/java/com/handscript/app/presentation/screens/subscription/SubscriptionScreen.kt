package com.handscript.app.presentation.screens.subscription

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import com.handscript.app.billing.UsageTracker

@Composable
fun SubscriptionScreen(
    onBack: () -> Unit,
    viewModel: SubscriptionViewModel = hiltViewModel(),
) {
    val connection by viewModel.connectionState.collectAsState()
    val products by viewModel.products.collectAsState()
    val usage by viewModel.usage.collectAsState()
    val context = LocalContext.current

    LaunchedEffect(Unit) { viewModel.start() }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Text("Subscription", style = MaterialTheme.typography.headlineMedium)
        Text(
            "Premium is planned at €${UsageTracker.PREMIUM_PRICE_EUR}/month with ${UsageTracker.PREMIUM_MONTHLY_PAGES} generated pages. Play Billing products and server entitlement validation are required before real purchases.",
            style = MaterialTheme.typography.bodyLarge,
        )
        Text("Billing connection: $connection")
        Text(
            "Local entitlement: ${usage.entitlement} · ${usage.pagesRemaining}/${usage.monthlyAllowance} pages remaining this period",
            style = MaterialTheme.typography.titleMedium,
        )

        if (usage.history.isNotEmpty()) {
            Text("Recent usage", style = MaterialTheme.typography.titleLarge)
            usage.history.take(8).forEach { event ->
                Text(
                    "${event.eventType} · Δ${event.pagesDelta} · ${event.detail}",
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }

        if (products.isEmpty()) {
            Text(
                "No Play products available yet. Configure product IDs in Play Console (see REQUIRED_CONFIGURATION.md). Purchases are not initiated in development without your approval.",
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        } else {
            products.forEach { product ->
                val price = product.subscriptionOfferDetails
                    ?.firstOrNull()
                    ?.pricingPhases
                    ?.pricingPhaseList
                    ?.firstOrNull()
                    ?.formattedPrice
                    ?: "Price unavailable"
                Button(
                    onClick = {
                        (context as? android.app.Activity)?.let { viewModel.purchase(it, product) }
                    },
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text("${product.name} · $price")
                }
            }
        }

        OutlinedButton(
            onClick = { viewModel.restorePurchases() },
            modifier = Modifier.fillMaxWidth(),
        ) { Text("Restore purchases (local query)") }

        OutlinedButton(onClick = onBack, modifier = Modifier.fillMaxWidth()) {
            Text("Back")
        }
    }
}
