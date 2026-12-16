package com.handscript.app

import android.content.Intent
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

@AndroidEntryPoint
class MainActivity : ComponentActivity() {
    private val account: AccountModel by viewModels()
    private val vm: StudioModel by viewModels()
    private val received = MutableStateFlow<Intent?>(null)
    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        received.value=intent
    }
    override fun onStart() {
        super.onStart()
        account.checkSession()
    }
    override fun onStop() {
        vm.flush()
        super.onStop()
    }
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        if (savedInstanceState==null) received.value=intent
        setContent {
            HandScriptTheme {
                var ready by remember { mutableStateOf(false) }
                var failed by remember { mutableStateOf(false) }
                LaunchedEffect(Unit) {
                    try { vm.store.loadAll(); ready=true } catch (_: Exception) { failed=true }
                }
                Surface(color=MaterialTheme.colorScheme.background) {
                    when {
                        failed -> Text(tr("Speicher prüfen und neu starten.","Check storage and restart."))
                        ready -> Studio(vm,received,account)
                        else -> Box(Modifier.fillMaxSize(),contentAlignment=Alignment.Center) { CircularProgressIndicator() }
                    }
                }
            }
        }
    }
}
