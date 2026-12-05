package com.handscript.app.presentation.navigation

import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Description
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.navigation.NavDestination.Companion.hierarchy
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.handscript.app.presentation.screens.auth.AuthViewModel
import com.handscript.app.presentation.screens.auth.LoginScreen
import com.handscript.app.presentation.screens.auth.RegisterScreen
import com.handscript.app.presentation.screens.camera.CameraScanScreen
import com.handscript.app.presentation.screens.documents.DocumentsScreen
import com.handscript.app.presentation.screens.editor.DocumentEditorScreen
import com.handscript.app.presentation.screens.export.ExportPreviewScreen
import com.handscript.app.presentation.screens.handwriting.CharacterCaptureScreen
import com.handscript.app.presentation.screens.handwriting.HandwritingHubScreen
import com.handscript.app.presentation.screens.handwriting.HandwritingPreviewScreen
import com.handscript.app.presentation.screens.handwriting.ProfileCreateScreen
import com.handscript.app.presentation.screens.home.HomeScreen
import com.handscript.app.presentation.screens.settings.SettingsScreen
import com.handscript.app.presentation.screens.subscription.SubscriptionScreen
import com.handscript.app.presentation.screens.welcome.WelcomeScreen

object Routes {
    const val Welcome = "welcome"
    const val Home = "home"
    const val Documents = "documents"
    const val Handwriting = "handwriting"
    const val Settings = "settings"
    const val ProfileCreate = "handwriting/create"
    const val Capture = "handwriting/capture/{char}"
    const val Preview = "handwriting/preview"
    const val Export = "export?documentId={documentId}"
    const val Login = "auth/login"
    const val Register = "auth/register"
    const val Camera = "camera"
    const val Editor = "editor/{documentId}"
    const val Subscription = "subscription"

    fun capture(char: Char) = "handwriting/capture/${char.code}"
    fun editor(documentId: String = "new") = "editor/$documentId"
    fun export(documentId: String? = null) =
        if (documentId.isNullOrBlank()) "export?documentId=" else "export?documentId=$documentId"
}

private data class TopDest(
    val route: String,
    val label: String,
    val icon: androidx.compose.ui.graphics.vector.ImageVector,
)

@Composable
fun AppNavigation(startAtWelcome: Boolean) {
    val navController = rememberNavController()
    val backStack by navController.currentBackStackEntryAsState()
    val current = backStack?.destination
    val topDestinations = listOf(
        TopDest(Routes.Home, "Home", Icons.Outlined.Home),
        TopDest(Routes.Documents, "Documents", Icons.Outlined.Description),
        TopDest(Routes.Handwriting, "Handwriting", Icons.Outlined.Edit),
        TopDest(Routes.Settings, "Settings", Icons.Outlined.Settings),
    )
    val showBottomBar = topDestinations.any { dest ->
        current?.hierarchy?.any { it.route == dest.route } == true
    }

    Scaffold(
        bottomBar = {
            if (showBottomBar) {
                NavigationBar {
                    topDestinations.forEach { dest ->
                        NavigationBarItem(
                            selected = current?.hierarchy?.any { it.route == dest.route } == true,
                            onClick = {
                                navController.navigate(dest.route) {
                                    popUpTo(navController.graph.findStartDestination().id) {
                                        saveState = true
                                    }
                                    launchSingleTop = true
                                    restoreState = true
                                }
                            },
                            icon = { Icon(dest.icon, contentDescription = dest.label) },
                            label = { Text(dest.label) },
                        )
                    }
                }
            }
        }
    ) { padding ->
        NavHost(
            navController = navController,
            startDestination = if (startAtWelcome) Routes.Welcome else Routes.Home,
            modifier = Modifier.padding(padding),
        ) {
            composable(Routes.Welcome) {
                WelcomeScreen(
                    onContinue = {
                        navController.navigate(Routes.Home) {
                            popUpTo(Routes.Welcome) { inclusive = true }
                        }
                    },
                    onCreateHandwriting = { navController.navigate(Routes.ProfileCreate) },
                )
            }
            composable(Routes.Home) {
                HomeScreen(
                    onCreateHandwriting = { navController.navigate(Routes.ProfileCreate) },
                    onOpenHandwriting = { navController.navigate(Routes.Handwriting) },
                    onPreview = { navController.navigate(Routes.Preview) },
                    onExport = { navController.navigate(Routes.export()) },
                    onDocuments = { navController.navigate(Routes.Documents) },
                    onScan = { navController.navigate(Routes.Camera) },
                    onEditor = { navController.navigate(Routes.editor()) },
                    onLogin = { navController.navigate(Routes.Login) },
                    onSubscription = { navController.navigate(Routes.Subscription) },
                )
            }
            composable(Routes.Documents) {
                DocumentsScreen(
                    onExportDocument = { id -> navController.navigate(Routes.export(id)) },
                    onOpenEditor = { id -> navController.navigate(Routes.editor(id ?: "new")) },
                    onScan = { navController.navigate(Routes.Camera) },
                )
            }
            composable(Routes.Handwriting) {
                HandwritingHubScreen(
                    onCreateProfile = { navController.navigate(Routes.ProfileCreate) },
                    onCapture = { ch -> navController.navigate(Routes.capture(ch)) },
                    onPreview = { navController.navigate(Routes.Preview) },
                )
            }
            composable(Routes.Settings) {
                SettingsScreen(
                    onLogin = { navController.navigate(Routes.Login) },
                    onSubscription = { navController.navigate(Routes.Subscription) },
                )
            }
            composable(Routes.ProfileCreate) {
                ProfileCreateScreen(
                    onDone = {
                        navController.navigate(Routes.Handwriting) {
                            popUpTo(Routes.Home)
                        }
                    },
                    onCapture = { ch ->
                        navController.navigate(Routes.capture(ch)) {
                            // Keep create screen under capture so back returns to hub via done.
                            popUpTo(Routes.ProfileCreate) { inclusive = true }
                        }
                    },
                )
            }
            composable(
                route = Routes.Capture,
                arguments = listOf(navArgument("char") { type = NavType.IntType }),
            ) { entry ->
                val code = entry.arguments?.getInt("char") ?: 'A'.code
                CharacterCaptureScreen(
                    character = code.toChar(),
                    onDone = { navController.popBackStack() },
                    onContinueNext = { next ->
                        navController.navigate(Routes.capture(next)) {
                            popUpTo(Routes.Capture) { inclusive = true }
                        }
                    },
                )
            }
            composable(Routes.Preview) {
                HandwritingPreviewScreen(
                    onExport = { navController.navigate(Routes.export()) },
                    onBack = { navController.popBackStack() },
                )
            }
            composable(
                route = Routes.Export,
                arguments = listOf(
                    navArgument("documentId") {
                        type = NavType.StringType
                        nullable = true
                        defaultValue = ""
                    }
                ),
            ) { entry ->
                val documentId = entry.arguments?.getString("documentId").orEmpty()
                ExportPreviewScreen(
                    documentId = documentId.ifBlank { null },
                    onBack = { navController.popBackStack() },
                )
            }
            composable(Routes.Login) {
                val authVm: AuthViewModel = hiltViewModel()
                val message by authVm.message.collectAsState()
                val session by authVm.session.collectAsState()
                LoginScreen(
                    onLogin = { email, password -> authVm.signIn(email, password) },
                    onRegister = { navController.navigate(Routes.Register) },
                    onSkip = { navController.popBackStack() },
                    onForgotPassword = { email -> authVm.resetPassword(email) },
                    statusMessage = when {
                        session != null -> "Signed in as ${session!!.email}"
                        !authVm.configured -> "Supabase not configured. Offline mode active."
                        else -> message
                    },
                )
            }
            composable(Routes.Register) {
                val authVm: AuthViewModel = hiltViewModel()
                val message by authVm.message.collectAsState()
                RegisterScreen(
                    onRegister = { email, password, name -> authVm.register(email, password, name) },
                    onBack = { navController.popBackStack() },
                    statusMessage = when {
                        !authVm.configured -> "Registration requires SUPABASE_URL / anon key."
                        else -> message
                    },
                )
            }
            composable(Routes.Camera) {
                CameraScanScreen(
                    onImported = { id ->
                        navController.navigate(Routes.editor(id)) {
                            popUpTo(Routes.Camera) { inclusive = true }
                        }
                    },
                    onBack = { navController.popBackStack() },
                )
            }
            composable(
                route = Routes.Editor,
                arguments = listOf(
                    navArgument("documentId") {
                        type = NavType.StringType
                        defaultValue = "new"
                    }
                ),
            ) {
                DocumentEditorScreen(
                    onExport = { docId -> navController.navigate(Routes.export(docId)) },
                    onBack = { navController.popBackStack() },
                )
            }
            composable(Routes.Subscription) {
                SubscriptionScreen(onBack = { navController.popBackStack() })
            }
        }
    }
}
