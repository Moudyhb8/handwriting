package com.handscript.app

import android.content.Context
import android.content.Intent
import com.handscript.app.i18n.AppLanguage
import com.handscript.app.auth.StudioAccess
import androidx.compose.foundation.layout.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import android.os.Bundle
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
    private var received by mutableStateOf<Pair<StudioAccess, Intent>?>(null)

    private fun receive(incoming: Intent) {
        when (incoming.action) {
            Intent.ACTION_VIEW -> incoming.data?.takeIf(account.auth::accepts)?.let(account::callback)
            Intent.ACTION_SEND, Intent.ACTION_SEND_MULTIPLE -> {
                // A share sent before authentication must never open for a later user.
                val access = account.auth.currentAccess()
                if (access != null) received = access to incoming
                else {
                    received = null
                    account.open = true
                    account.message = tr("Bitte melde dich an und teile die Datei anschließend erneut.",
                        "Please sign in, then share the file again.")
                }
            }
        }
    }
    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        receive(intent)
    }
    override fun onStart() {
        super.onStart()
        account.checkSession()
    }
    override fun onStop() {
        account.flushStudio()
        super.onStop()
    }
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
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
                val granted by account.auth.access.collectAsState()
                val access = granted?.takeIf { it === account.auth.currentAccess() }
                val waiting by account.auth.waiting.collectAsState()
                val session by account.auth.session.collectAsState()
                val retry by account.auth.canRetryRestore.collectAsState()
                LaunchedEffect(waiting, session?.recovery, retry, access) {
                    if (access == null && (waiting != null || session?.recovery == true || retry)) account.open = true
                    if (received?.first !== access) received = null
                }
                Surface(color=MaterialTheme.colorScheme.background) {
                    if (access == null) {
                        Welcome(if (account.auth.isConfigured()) ({ account.open = true }) else null)
                    } else key(access.key) {
                        val vm = remember(access) { account.studio(this@MainActivity, access) }
                        var ready by remember { mutableStateOf(false) }
                        var failed by remember { mutableStateOf(false) }
                        val shares = remember { MutableStateFlow<Intent?>(null) }
                        LaunchedEffect(received) {
                            val item = received ?: return@LaunchedEffect
                            if (item.first === access && account.auth.currentAccess() === access) shares.value = item.second
                            received = null
                        }
                        LaunchedEffect(vm) {
                            if (vm == null) return@LaunchedEffect
                            try { vm.initialize(); ready = vm.authorized() }
                            catch (e: CancellationException) { throw e }
                            catch (_: Exception) { failed = true }
                        }
                        when {
                            failed -> Text(tr("Speicher prüfen und neu starten.","Check storage and restart."))
                            ready && vm != null && vm.authorized() -> Studio(vm, shares, account)
                            else -> Box(Modifier.fillMaxSize(),contentAlignment=Alignment.Center) { CircularProgressIndicator() }
                        }
                    }
                }
                if (account.open && account.auth.isConfigured()) Account(account) { account.open = false }
            }
        }
    }
}
