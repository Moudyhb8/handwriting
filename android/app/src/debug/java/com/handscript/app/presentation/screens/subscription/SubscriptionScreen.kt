package com.handscript.app.presentation.screens.subscription

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import com.handscript.app.billing.BillingConnectionState
import com.handscript.app.billing.ReceiptStatus
import com.handscript.app.presentation.studio.tr

@Composable
fun SubscriptionScreen(
    onBack: () -> Unit,
    viewModel: SubscriptionViewModel = hiltViewModel(),
) {
    val connection by viewModel.connectionState.collectAsState()
    val products by viewModel.products.collectAsState()
    val receipt by viewModel.receipt.collectAsState()
    LaunchedEffect(Unit) { viewModel.start() }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Text(tr("Abonnements","Subscriptions"),style=MaterialTheme.typography.headlineMedium)
        Text(tr("Käufe sind noch nicht verfügbar.","Purchases are not available yet."))
        if(connection==BillingConnectionState.ERROR) {
            Text(tr("Google Play ist nicht erreichbar.","Google Play is unavailable."))
        }
        products.forEach { product ->
            product.subscriptionOfferDetails.orEmpty().filter { it.offerId==null }.forEach { offer ->
                val phase=offer.pricingPhases.pricingPhaseList.lastOrNull()
                val period=when(phase?.billingPeriod) {
                    "P1M" -> tr("monatlich","monthly")
                    "P1Y" -> tr("jährlich","yearly")
                    else -> null
                }
                if(phase!=null && period!=null) Text("${product.name} · ${phase.formattedPrice} $period")
            }
        }
        Text(tr("Zur Prüfung werden passende Kaufbelege über Supabase bei Google Play abgefragt. Es wird nichts gekauft oder freigeschaltet.",
            "Matching receipts are checked with Google Play through Supabase. Nothing is purchased or unlocked."))
        val message = when (receipt) {
            ReceiptStatus.IDLE -> null
            ReceiptStatus.CHECKING -> tr("Käufe werden geprüft …", "Checking purchases…")
            ReceiptStatus.SIGN_IN -> tr("Bitte erneut mit deinem Konto anmelden.", "Sign in to your account again.")
            ReceiptStatus.UNAVAILABLE -> tr("Prüfung nicht verfügbar. Versuche es später erneut.", "Verification unavailable. Try again later.")
            ReceiptStatus.LIMITED -> tr("Bitte warte eine Minute und versuche es erneut.", "Wait a minute and try again.")
            ReceiptStatus.NOT_ELIGIBLE -> tr("Ein Beleg konnte nicht zugeordnet werden. Prüfe das verwendete Konto.",
                "A receipt could not be matched. Check which account you are using.")
            ReceiptStatus.EMPTY -> tr("Keine Abos gefunden.", "No subscriptions found.")
            ReceiptStatus.PENDING -> tr("Eine Zahlung steht noch aus.", "A payment is still pending.")
            ReceiptStatus.ACK_PENDING -> tr("Beleg geprüft. Kaufbestätigung steht aus.", "Receipt checked. Acknowledgement is pending.")
            ReceiptStatus.RECORDED -> tr("Belege geprüft und zugeordnet.", "Receipts checked and matched.")
        }
        if (message != null) Text(message)
        OutlinedButton(onClick = viewModel::restorePurchases, modifier = Modifier.fillMaxWidth(),
            enabled = connection == BillingConnectionState.CONNECTED && receipt != ReceiptStatus.CHECKING) {
            Text(tr("Käufe prüfen","Check purchases"))
        }
        OutlinedButton(onClick=onBack,modifier=Modifier.fillMaxWidth()) {
            Text(tr("Zurück","Back"))
        }
    }
}
