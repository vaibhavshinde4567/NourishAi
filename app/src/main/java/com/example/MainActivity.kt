package com.example

import android.os.Bundle
import android.util.Log
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.togetherWith
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.credentials.CredentialManager
import com.example.data.repository.AiCoachRepository
import com.example.data.repository.NourishRepository
import com.example.ui.MainAppNavigation
import com.example.ui.auth.AuthManager
import com.example.ui.auth.AuthScreen
import com.example.ui.screens.FirebaseConfigurationErrorScreen
import com.example.ui.screens.NourishStartupScreen
import com.example.ui.theme.MyApplicationTheme
import com.example.util.AnalyticsLogger
import com.example.util.FirebaseInitializer
import com.example.util.configureAppCheck
import com.example.widget.WidgetSnapshotStore
import com.google.firebase.analytics.FirebaseAnalytics
import com.google.firebase.auth.FirebaseAuth

class MainActivity : ComponentActivity() {
    private var deepLinkRouteState = mutableStateOf<String?>(null)
    private var firebaseAuthState = mutableStateOf<FirebaseAuth?>(null)
    private var firebaseStartupErrorState = mutableStateOf<String?>(null)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        val firebaseResult = FirebaseInitializer.initialize(applicationContext)
        val firebaseApp = firebaseResult.app
        if (firebaseApp == null) {
            firebaseStartupErrorState.value = firebaseResult.errorMessage
                ?: "Firebase could not be initialized for this APK."
        } else {
            configureAppCheck(this, intent)
            AnalyticsLogger.initialize(applicationContext)
            try {
                firebaseAuthState.value = FirebaseAuth.getInstance(firebaseApp)
            } catch (exception: Exception) {
                Log.e("MainActivity", "Unable to initialize Firebase Auth.", exception)
                firebaseStartupErrorState.value = "Firebase Authentication could not be initialized."
            }
            if (savedInstanceState == null && firebaseAuthState.value != null) {
                AnalyticsLogger.logAppOpen(applicationContext)
            }
        }
        deepLinkRouteState.value = intent?.getStringExtra(WidgetSnapshotStore.EXTRA_DEEP_LINK_ROUTE)

        enableEdgeToEdge()

        setContent {
            MyApplicationTheme {
                NourishAppRoot(
                    firebaseAuth = firebaseAuthState.value,
                    firebaseErrorMessage = firebaseStartupErrorState.value,
                    initialRoute = deepLinkRouteState.value,
                    onDeepLinkConsumed = { deepLinkRouteState.value = null }
                )
            }
        }
    }

    override fun onNewIntent(intent: android.content.Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        if (firebaseAuthState.value != null) {
            configureAppCheck(this, intent)
        }
        intent.getStringExtra(WidgetSnapshotStore.EXTRA_DEEP_LINK_ROUTE)?.let { route ->
            deepLinkRouteState.value = route
        }
    }
}

@Composable
fun NourishAppRoot(
    initialRoute: String? = null,
    onDeepLinkConsumed: () -> Unit = {},
    firebaseAuth: FirebaseAuth? = null,
    firebaseErrorMessage: String = "Firebase configuration is unavailable. This APK cannot sign in.",
    showStartupOnLaunch: Boolean = true,
    startupDurationMillis: Long = 1950L,
    attemptSilentAutoSignIn: Boolean = true,
    repositoryFactory: (android.content.Context, String) -> NourishRepository = { ctx, _ -> NourishRepository(ctx) }
) {
    if (firebaseAuth == null) {
        FirebaseConfigurationErrorScreen(firebaseErrorMessage)
        return
    }

    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var currentUser by remember(firebaseAuth) { mutableStateOf(firebaseAuth.currentUser) }
    var showStartup by rememberSaveable {
        mutableStateOf(showStartupOnLaunch && initialRoute.isNullOrBlank())
    }

    // Listen to Firebase Auth state changes concurrently with startup
    DisposableEffect(firebaseAuth) {
        val listener = FirebaseAuth.AuthStateListener { auth ->
            currentUser = auth.currentUser
            if (auth.currentUser == null) {
                WidgetSnapshotStore.clearForSignOut(context)
            }
        }
        firebaseAuth.addAuthStateListener(listener)
        onDispose {
            firebaseAuth.removeAuthStateListener(listener)
        }
    }

    // Attempt silent auto-sign-in on startup for previously authorized Google accounts concurrently
    if (attemptSilentAutoSignIn) {
        DisposableEffect(firebaseAuth) {
            val credentialManager = CredentialManager.create(context)
            AuthManager.attemptAutoSignIn(
                context = context,
                credentialManager = credentialManager,
                scope = scope,
                onAuthSuccess = {
                    currentUser = firebaseAuth.currentUser
                },
                onUnauthenticated = {
                    // User will sign in via interactive button
                }
            )
            onDispose { }
        }
    }

    AnimatedContent(
        targetState = showStartup,
        transitionSpec = {
            (fadeIn(tween(420, easing = FastOutSlowInEasing)) +
                scaleIn(initialScale = 0.96f, animationSpec = tween(420, easing = FastOutSlowInEasing))) togetherWith
                (fadeOut(tween(360, easing = FastOutSlowInEasing)) +
                    scaleOut(targetScale = 1.04f, animationSpec = tween(360, easing = FastOutSlowInEasing)))
        },
        label = "startup_to_app_transition"
    ) { isShowingStartup ->
        if (isShowingStartup) {
            NourishStartupScreen(
                durationMillis = startupDurationMillis,
                onStartupFinished = { showStartup = false }
            )
        } else {
            val user = currentUser
            if (user == null) {
                LaunchedEffect(Unit) {
                    AnalyticsLogger.logScreenView(
                        context = context,
                        screenName = "AuthSignIn",
                        screenClass = "AuthScreen"
                    )
                }
                AuthScreen(
                    onAuthSuccess = {
                        currentUser = firebaseAuth.currentUser
                        AnalyticsLogger.logEvent(context, FirebaseAnalytics.Event.LOGIN)
                    }
                )
            } else {
                val uid = user.uid
                val repository = remember(uid) { repositoryFactory(context, uid) }
                val aiRepository = remember { AiCoachRepository() }

                LaunchedEffect(initialRoute) {
                    if (!initialRoute.isNullOrBlank()) {
                        onDeepLinkConsumed()
                    }
                }

                // Key by uid so signing out or switching accounts immediately resets UI state
                key(uid) {
                    MainAppNavigation(
                        repository = repository,
                        aiRepository = aiRepository,
                        initialRoute = initialRoute
                    )
                }
            }
        }
    }
}
