package com.handscript.app

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import com.handscript.app.auth.AuthRepository
import com.handscript.app.billing.UsageTracker
import com.handscript.app.handwriting.storage.HandwritingProfileStore
import com.handscript.app.presentation.navigation.AppNavigation
import com.handscript.app.presentation.theme.HandScriptTheme
import dagger.hilt.android.AndroidEntryPoint
import javax.inject.Inject

@AndroidEntryPoint
class MainActivity : ComponentActivity() {

    @Inject
    lateinit var profileStore: HandwritingProfileStore

    @Inject
    lateinit var usageTracker: UsageTracker

    @Inject
    lateinit var authRepository: AuthRepository

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            HandScriptTheme {
                var ready by remember { mutableStateOf(false) }
                var startWelcome by remember { mutableStateOf(true) }

                LaunchedEffect(Unit) {
                    profileStore.loadAll()
                    usageTracker.hydrate()
                    authRepository.restoreSession()
                    startWelcome = profileStore.profiles.value.isEmpty()
                    ready = true
                }

                Surface(color = MaterialTheme.colorScheme.background) {
                    if (ready) {
                        AppNavigation(startAtWelcome = startWelcome)
                    } else {
                        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                            CircularProgressIndicator()
                        }
                    }
                }
            }
        }
    }
}
