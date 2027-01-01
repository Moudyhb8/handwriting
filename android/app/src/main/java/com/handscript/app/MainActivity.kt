package com.handscript.app

import android.content.Context
import android.content.Intent
import com.handscript.app.i18n.AppLanguage
import com.handscript.app.auth.StudioAccess
import androidx.compose.foundation.layout.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import android.os.Bundle
import android.net.ConnectivityManager
import android.net.Network
import android.os.SystemClock
import androidx.compose.ui.unit.dp
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.ui.text.style.TextAlign
import androidx.activity.*
import androidx.activity.compose.setContent
import androidx.compose.material3.*
import androidx.compose.runtime.*
import com.handscript.app.presentation.studio.*
import com.handscript.app.presentation.theme.HandScriptTheme
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.flow.MutableStateFlow
import androidx.lifecycle.*
import kotlinx.coroutines.*

@AndroidEntryPoint
class MainActivity : ComponentActivity() {
    override fun attachBaseContext(newBase: Context) {
        super.attachBaseContext(AppLanguage.forActivity(newBase))
    }

    override fun onResume() {
        super.onResume()
        // Android settings can change while the activity is stopped.
        if (AppLanguage.resolve(this) != AppLanguage.current) recreate()
    }

    private val account: AccountModel by viewModels()
    private data class Share(val access: StudioAccess?, val intent: Intent, val until: Long)
    private var received by mutableStateOf<Share?>(null)
    private val network by lazy { getSystemService(ConnectivityManager::class.java)!! }
    // The test AVD is deliberately in airplane mode. Its only route is adb reverse to
    // loopback. A verified user and the real RPC are still required before admission.
    private fun hasRoute() = network.activeNetwork != null || (BuildConfig.DEBUG &&
        BuildConfig.SUPABASE_URL == "https://localhost:56343" && packageName.endsWith(".authpreview"))
    private var monitoring = false
    private val changes = object : ConnectivityManager.NetworkCallback() {
        private fun refresh() = runOnUiThread {
            if (monitoring) account.networkChanged(hasRoute())
        }
        override fun onLost(network: Network) = refresh()
        override fun onAvailable(network: Network) = refresh()
    }

    private fun receive(incoming: Intent) {
        when (incoming.action) {
            Intent.ACTION_VIEW -> incoming.data?.takeIf(account.auth::accepts)?.let(account::callback)
            Intent.ACTION_SEND, Intent.ACTION_SEND_MULTIPLE -> {
                // No file read, upload or persistent permission while signed out.
                received = Share(account.auth.access.value, incoming, SystemClock.elapsedRealtime()+600_000L)
                if (account.auth.access.value == null) account.showLogin(false)
            }
        }
        // Preserve the launch component for ActivityScenario, recreation and task matching.
        // Never keep a shared URI or PKCE link as the activity's restart intent.
        if (incoming === intent && incoming.action in setOf(Intent.ACTION_VIEW,Intent.ACTION_SEND,Intent.ACTION_SEND_MULTIPLE)) {
            setIntent(Intent(this, MainActivity::class.java).setAction(Intent.ACTION_MAIN))
        }
    }
    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        receive(intent)
    }
    override fun onStart() {
        super.onStart()
        monitoring = true
        network.registerDefaultNetworkCallback(changes)
        if (!hasRoute()) account.networkChanged(false) else {
            account.networkChanged(true)
            if (account.connection == Reachability.READY) account.checkSession()
        }
    }
    override fun onStop() {
        monitoring = false
        network.unregisterNetworkCallback(changes)
        account.flushStudio()
        super.onStop()
    }
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.addFlags(android.view.WindowManager.LayoutParams.FLAG_SECURE)
        lifecycleScope.launch {
            repeatOnLifecycle(Lifecycle.State.STARTED) {
                while (isActive) {
                    delay(30_000)
                    account.refreshIfNeeded()
                }
            }
        }
        enableEdgeToEdge()
        if (savedInstanceState==null) receive(intent)
        setContent {
            HandScriptTheme {
                val retained = androidx.compose.runtime.saveable.rememberSaveableStateHolder()
                val granted by account.auth.access.collectAsState()
                DisposableEffect(granted) {
                    val previous = granted
                    onDispose { previous?.let { retained.removeState(it.key) } }
                }
                val access = granted?.takeIf { it === account.auth.currentAccess() }
                val waiting by account.auth.waiting.collectAsState()
                val session by account.auth.session.collectAsState()
                val retry by account.auth.canRetryRestore.collectAsState()
                LaunchedEffect(waiting, session?.recovery, retry, access) {
                    if (access == null && (waiting != null || session?.recovery == true || retry)) account.open = true
                    if (received?.access != null && received?.access !== granted) received = null
                    if (account.signedOut) received = null
                }
                LaunchedEffect(received) {
                    val share = received ?: return@LaunchedEffect
                    delay((share.until - SystemClock.elapsedRealtime()).coerceAtLeast(0))
                    if (received === share) received = null
                }
                val state = account.connection
                if (state != Reachability.READY || (granted != null && account.manifest?.owner != session?.userId)) {
                    ConnectionScreen(account, session != null || retry) { account.networkChanged(hasRoute()) }
                    return@HandScriptTheme
                }
                Surface(color=MaterialTheme.colorScheme.background) {
                    if (access == null) {
                        if (!account.open || !account.auth.isConfigured()) Welcome(if (account.auth.isConfigured()) ({ account.showLogin(false) }) else null,
                            { account.showLogin(true) })
                    } else key(access.key) {
                        val vm = remember(access) { account.studio(this@MainActivity, access) }
                        var ready by remember { mutableStateOf(false) }
                        var failed by remember { mutableStateOf(false) }
                        val shares = remember { MutableStateFlow<Intent?>(null) }
                        LaunchedEffect(received) {
                            val item = received ?: return@LaunchedEffect
                            if ((item.access == null || item.access === access) && account.auth.currentAccess() === access &&
                                SystemClock.elapsedRealtime() < item.until) shares.value = item.intent
                            received = null
                        }
                        LaunchedEffect(vm, account.manifest?.cursor) {
                            if (vm == null) return@LaunchedEffect
                            try {
                                vm.initialize()
                                vm.refresh(requireNotNull(account.manifest))
                                ready = vm.authorized()
                                failed = false
                            }
                            catch (e: CancellationException) { throw e }
                            catch (_: Exception) { failed = true }
                        }
                        when {
                            failed -> Column(Modifier.fillMaxSize().safeDrawingPadding().padding(28.dp),
                                verticalArrangement=Arrangement.Center) {
                                Text(tr("Deine Bibliothek konnte nicht geladen werden.","Could not load your library."))
                                Button({ account.checkSession() }) { Text(tr("Erneut versuchen","Try again")) }
                                TextButton({ account.run { signOut() } }) { Text(tr("Hier abmelden","Sign out here")) }
                            }
                            ready && vm != null && vm.authorized() ->
                                retained.SaveableStateProvider(access.key) {
                                    CompositionLocalProvider(LocalLibraryContext provides vm.app) { Studio(vm, shares, account) }
                                }
                            else -> Box(Modifier.fillMaxSize(),contentAlignment=Alignment.Center) { CircularProgressIndicator() }
                        }
                    }
                }
                if (account.open && account.auth.isConfigured()) Account(account) { account.open = false }
            }
        }
    }
}

@Composable
private fun ConnectionScreen(account: AccountModel, canExit: Boolean, retry: () -> Unit) {
    Surface(Modifier.fillMaxSize()) {
        Box(Modifier.safeDrawingPadding(),contentAlignment=Alignment.Center) {
            Column(Modifier.widthIn(max=480.dp).verticalScroll(rememberScrollState()).padding(28.dp),
                horizontalAlignment=Alignment.CenterHorizontally,verticalArrangement=Arrangement.spacedBy(16.dp)) {
                if (account.connection == Reachability.CHECKING || account.connection == Reachability.READY) {
                    CircularProgressIndicator()
                    Text(tr("Dein Konto wird geladen …", "Loading your account…"))
                } else {
                    Text(if (account.connection == Reachability.OFFLINE)
                        tr("Du brauchst eine Internetverbindung, um HANDWRITING zu nutzen.",
                            "You need an internet connection to use HANDWRITING.")
                    else tr("Der Kontodienst ist gerade nicht erreichbar.", "The account service is currently unavailable."),
                        textAlign=TextAlign.Center, style=MaterialTheme.typography.titleLarge)
                    Button(onClick=retry, enabled=!account.busy) { Text(tr("Erneut versuchen","Try again")) }
                    if (canExit) TextButton(onClick={
                        account.run(done={ account.signedOut=true; account.open=false }) { signOut() }
                    }, enabled=!account.busy) { Text(tr("Hier abmelden","Sign out here")) }
                    AccountPolicies()
                }
            }
        }
    }
}
