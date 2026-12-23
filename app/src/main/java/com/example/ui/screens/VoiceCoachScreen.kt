package com.example.ui.screens

import android.Manifest
import android.annotation.SuppressLint
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.provider.Settings
import android.util.Log
import android.webkit.JavascriptInterface
import android.webkit.PermissionRequest
import android.webkit.WebChromeClient
import android.webkit.WebResourceError
import android.webkit.WebResourceRequest
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.CallEnd
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.MicOff
import androidx.compose.material.icons.filled.Psychology
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.WarningAmber
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import com.example.R
import com.example.data.repository.NourishRepository
import com.example.ui.components.HairlineDivider
import com.example.ui.components.NourishAmbientBackdrop
import com.example.ui.theme.NourishCard
import com.example.ui.theme.NourishCardLight
import com.example.ui.theme.NourishDarkText
import com.example.ui.theme.NourishDeep
import com.example.ui.theme.NourishDeep2
import com.example.ui.theme.NourishEditorialEyebrow
import com.example.ui.theme.NourishElectricBlue
import com.example.ui.theme.NourishElectricTeal
import com.example.ui.theme.NourishForestSlab
import com.example.ui.theme.NourishGold
import com.example.ui.theme.NourishLavender
import com.example.ui.theme.NourishLine
import com.example.ui.theme.NourishMint
import com.example.ui.theme.NourishMonoMetric
import com.example.ui.theme.NourishMuted
import com.example.ui.theme.NourishNeonMint
import com.example.ui.theme.NourishOat
import com.example.ui.theme.NourishPapaya
import com.example.ui.theme.NourishViolet
import com.example.ui.theme.NourishWarmCoral
import com.example.ui.theme.PlayfairDisplayFamily
import com.example.ui.theme.nourishSharedBounds
import com.example.ui.theme.pressScale
import com.example.ui.theme.rememberReducedMotionEnabled
import com.example.util.AnalyticsLogger
import com.example.util.VapiSdkConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import org.json.JSONObject
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/**
 * Dedicated full-screen real-time Vapi AI Voice Coach page (`/voice-coach`).
 *
 * Completely independent from Nutri Chat (`CoachScreen`) and uses the installed
 * `@vapi-ai/web` SDK inside an isolated WebView WebRTC bridge paired with
 * Android runtime `RECORD_AUDIO` permissions and Google AI Studio Secrets (`VAPI_API_KEY`).
 */
@SuppressLint("SetJavaScriptEnabled")
@Composable
fun VoiceCoachScreen(
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    repository: NourishRepository? = null
) {
    val context = LocalContext.current
    val persistedTranscriptIds = remember { mutableSetOf<String>() }
    val publicApiKey = remember { VapiSdkConfig.resolvePublicApiKey() }
    val isSecretConfigured = publicApiKey != null

    var hasMicPermission by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) ==
                PackageManager.PERMISSION_GRANTED
        )
    }

    var uiState by remember {
        mutableStateOf(
            VoiceCoachUiState(
                phase = if (!isSecretConfigured) VoiceCoachPhase.ERROR else VoiceCoachPhase.IDLE,
                errorMessage = if (!isSecretConfigured) {
                    "Live voice service is temporarily unavailable."
                } else {
                    null
                },
                reconnectionGuidance = if (!isSecretConfigured) {
                    VoiceCoachEventReducer.buildReconnectionGuidance(
                        rawError = "missing key",
                        hasMicPermission = hasMicPermission,
                        isSecretConfigured = false
                    )
                } else {
                    null
                }
            )
        )
    }

    var webViewRef by remember { mutableStateOf<WebView?>(null) }
    var isPageReady by remember { mutableStateOf(false) }
    var pendingStartRequested by remember { mutableStateOf(false) }

    fun releaseVoiceResources() {
        pendingStartRequested = false
        runCatching {
            webViewRef?.evaluateJavascript(
                "window.destroyNourishVoiceCoach && window.destroyNourishVoiceCoach();",
                null
            )
            webViewRef?.stopLoading()
            webViewRef?.destroy()
        }
        webViewRef = null
    }

    fun navigateBackCleanly() {
        releaseVoiceResources()
        onBack()
    }

    BackHandler {
        navigateBackCleanly()
    }

    DisposableEffect(Unit) {
        onDispose {
            releaseVoiceResources()
        }
    }

    val micPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        hasMicPermission = granted
        if (granted) {
            AnalyticsLogger.logEvent(context, "voice_coach_started")
            uiState = uiState.copy(
                phase = VoiceCoachPhase.CONNECTING,
                errorMessage = null,
                reconnectionGuidance = null
            )
            pendingStartRequested = true
        } else {
            pendingStartRequested = false
            uiState = uiState.copy(
                phase = VoiceCoachPhase.PERMISSION_REQUIRED,
                isCallActive = false,
                errorMessage = "Microphone permission is required for live voice coaching.",
                reconnectionGuidance = VoiceCoachEventReducer.buildReconnectionGuidance(
                    rawError = "permission",
                    hasMicPermission = false,
                    isSecretConfigured = isSecretConfigured
                )
            )
        }
    }

    fun triggerStartConversation() {
        if (!isSecretConfigured) {
            uiState = uiState.copy(
                phase = VoiceCoachPhase.ERROR,
                errorMessage = "Live voice service is temporarily unavailable.",
                reconnectionGuidance = VoiceCoachEventReducer.buildReconnectionGuidance(
                    rawError = "missing key",
                    hasMicPermission = hasMicPermission,
                    isSecretConfigured = false
                )
            )
            return
        }

        val currentGranted = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.RECORD_AUDIO
        ) == PackageManager.PERMISSION_GRANTED
        hasMicPermission = currentGranted

        if (!currentGranted) {
            uiState = uiState.copy(
                phase = VoiceCoachPhase.PERMISSION_REQUIRED,
                errorMessage = "Requesting microphone access...",
                reconnectionGuidance = "Tap Allow on the Android microphone prompt to start talking."
            )
            micPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
            return
        }

        AnalyticsLogger.logEvent(context, "voice_coach_started")
        uiState = uiState.copy(
            phase = VoiceCoachPhase.CONNECTING,
            errorMessage = null,
            reconnectionGuidance = null
        )
        pendingStartRequested = true
    }

    fun triggerEndConversation() {
        pendingStartRequested = false
        runCatching {
            webViewRef?.evaluateJavascript(
                "window.stopNourishVoiceCoach && window.stopNourishVoiceCoach();",
                null
            )
        }
        uiState = VoiceCoachEventReducer.applySdkEvent(
            current = uiState,
            eventType = "call-end",
            payload = "",
            hasMicPermission = hasMicPermission,
            isSecretConfigured = isSecretConfigured
        )
    }

    fun toggleMicrophoneMute() {
        val nextMuted = !uiState.isMuted
        uiState = uiState.copy(isMuted = nextMuted)
        runCatching {
            webViewRef?.evaluateJavascript(
                "window.setNourishVoiceCoachMuted && window.setNourishVoiceCoachMuted($nextMuted);",
                null
            )
        }
    }

    // Trigger @vapi-ai/web session cleanly once WebView + permission + key are ready
    LaunchedEffect(pendingStartRequested, isPageReady, hasMicPermission, publicApiKey) {
        if (pendingStartRequested && isPageReady && hasMicPermission && publicApiKey != null) {
            val wv = webViewRef ?: return@LaunchedEffect
            pendingStartRequested = false
            val quotedKey = JSONObject.quote(publicApiKey)
            val quotedAssistant = JSONObject.quote(VapiSdkConfig.ASSISTANT_ID)
            wv.evaluateJavascript(
                "window.startNourishVoiceCoach($quotedKey, $quotedAssistant);",
                null
            )
        }
    }

    // Connection watchdog so stalled network/CDN handshakes don't spin endlessly
    LaunchedEffect(uiState.phase) {
        if (uiState.phase == VoiceCoachPhase.CONNECTING) {
            delay(18_000L)
            if (uiState.phase == VoiceCoachPhase.CONNECTING) {
                uiState = VoiceCoachEventReducer.applySdkEvent(
                    current = uiState,
                    eventType = "error",
                    payload = "Connection timeout while initializing live voice channel.",
                    hasMicPermission = hasMicPermission,
                    isSecretConfigured = isSecretConfigured
                )
            }
        }
    }

    // Conversation duration timer (ticks only during active connected call)
    LaunchedEffect(uiState.isCallActive) {
        if (uiState.isCallActive) {
            while (uiState.isCallActive) {
                delay(1_000L)
                uiState = uiState.copy(durationSeconds = uiState.durationSeconds + 1L)
            }
        }
    }

    LaunchedEffect(uiState.transcripts, repository) {
        val repo = repository ?: return@LaunchedEffect
        val pendingFinalized = uiState.transcripts.filter { entry ->
            !entry.isPartial && entry.text.isNotBlank() && entry.id !in persistedTranscriptIds
        }
        for (entry in pendingFinalized) {
            persistedTranscriptIds.add(entry.id)
            runCatching {
                withContext(NonCancellable) {
                    repo.addChatMessage(
                        role = if (entry.role == "user") "user" else "model",
                        content = if (entry.role == "user") "🎙️ ${entry.text}" else entry.text
                    )
                }
            }.onFailure { err ->
                if (err is CancellationException) throw err
                persistedTranscriptIds.remove(entry.id)
                Log.w("VoiceCoachScreen", "Failed saving voice transcript to Firebase: ${err.message}")
            }
        }
    }

    val listState = rememberLazyListState()
    LaunchedEffect(uiState.transcripts.size, uiState.transcripts.lastOrNull()?.text) {
        if (uiState.transcripts.isNotEmpty()) {
            listState.animateScrollToItem(uiState.transcripts.lastIndex)
        }
    }

    // Isolated 1dp WebView running official @vapi-ai/web SDK over WebRTC
    if (isSecretConfigured) {
        AndroidView(
            modifier = Modifier.size(1.dp),
            factory = { ctx ->
                WebView(ctx).apply {
                    webViewRef = this
                    settings.javaScriptEnabled = true
                    settings.domStorageEnabled = true
                    settings.mediaPlaybackRequiresUserGesture = false
                    settings.cacheMode = WebSettings.LOAD_DEFAULT

                    val jsBridge = object {
                        @JavascriptInterface
                        fun onEvent(type: String, payload: String) {
                            post {
                                uiState = VoiceCoachEventReducer.applySdkEvent(
                                    current = uiState,
                                    eventType = type,
                                    payload = payload,
                                    hasMicPermission = hasMicPermission,
                                    isSecretConfigured = isSecretConfigured
                                )
                            }
                        }
                    }
                    addJavascriptInterface(jsBridge, "NourishVoiceCoachBridge")

                    webChromeClient = object : WebChromeClient() {
                        override fun onPermissionRequest(request: PermissionRequest?) {
                            val req = request ?: return
                            val audioWanted = req.resources.contains(PermissionRequest.RESOURCE_AUDIO_CAPTURE)
                            val grantedNow = ContextCompat.checkSelfPermission(
                                ctx,
                                Manifest.permission.RECORD_AUDIO
                            ) == PackageManager.PERMISSION_GRANTED
                            if (audioWanted && grantedNow) {
                                req.grant(arrayOf(PermissionRequest.RESOURCE_AUDIO_CAPTURE))
                            } else {
                                req.deny()
                                post {
                                    uiState = VoiceCoachEventReducer.applySdkEvent(
                                        current = uiState,
                                        eventType = "error",
                                        payload = "Browser WebView microphone permission denied.",
                                        hasMicPermission = false,
                                        isSecretConfigured = isSecretConfigured
                                    )
                                }
                            }
                        }
                    }

                    webViewClient = object : WebViewClient() {
                        override fun onPageFinished(view: WebView?, url: String?) {
                            isPageReady = true
                        }

                        override fun onReceivedError(
                            view: WebView?,
                            request: WebResourceRequest?,
                            error: WebResourceError?
                        ) {
                            if (request?.isForMainFrame == false &&
                                uiState.phase == VoiceCoachPhase.CONNECTING
                            ) {
                                val desc = error?.description?.toString().orEmpty()
                                uiState = VoiceCoachEventReducer.applySdkEvent(
                                    current = uiState,
                                    eventType = "error",
                                    payload = "Network error connecting live voice: $desc",
                                    hasMicPermission = hasMicPermission,
                                    isSecretConfigured = isSecretConfigured
                                )
                            }
                        }
                    }

                    loadDataWithBaseURL(
                        "https://localhost",
                        VAPI_VOICE_COACH_HTML,
                        "text/html",
                        "UTF-8",
                        null
                    )
                }
            }
        )
    }

    NourishAmbientBackdrop(
        modifier = modifier
            .fillMaxSize()
            .testTag("voice_coach_screen"),
        primaryGlow = NourishViolet,
        secondaryGlow = NourishElectricTeal,
        showParticles = true
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.statusBars)
                .windowInsetsPadding(WindowInsets.navigationBars)
                .imePadding()
                .padding(horizontal = 18.dp, vertical = 12.dp)
        ) {
            // ---------------- TOP BAR: Back, Title, Status Pill, Duration ----------------
            VoiceCoachTopHeader(
                uiState = uiState,
                onBack = ::navigateBackCleanly
            )

            Spacer(modifier = Modifier.height(14.dp))

            // ---------------- RESPONSIVE BODY (Phone Vertical / Tablet-Desktop Two-Pane) ----------------
            BoxWithConstraints(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
            ) {
                val isWideLayout = maxWidth >= 720.dp
                val isVeryCompactHeight = maxHeight < 520.dp
                val compactOrbSize = when {
                    maxHeight < 460.dp -> 104.dp
                    maxHeight < 560.dp -> 140.dp
                    else -> 200.dp
                }

                if (isWideLayout) {
                    Row(
                        modifier = Modifier.fillMaxSize(),
                        horizontalArrangement = Arrangement.spacedBy(20.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxHeight(),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Center
                        ) {
                            VoiceOrbStage(
                                uiState = uiState,
                                isSecretConfigured = isSecretConfigured,
                                orbSize = 250.dp,
                                onPrimaryAction = {
                                    if (uiState.isCallActive || uiState.phase == VoiceCoachPhase.CONNECTING) {
                                        triggerEndConversation()
                                    } else {
                                        triggerStartConversation()
                                    }
                                },
                                onToggleMute = ::toggleMicrophoneMute,
                                onOpenAppSettings = {
                                    val intent = Intent(
                                        Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                                        Uri.fromParts("package", context.packageName, null)
                                    )
                                    context.startActivity(intent)
                                }
                            )
                        }

                        VoiceTranscriptPanel(
                            transcripts = uiState.transcripts,
                            phase = uiState.phase,
                            listState = listState,
                            compact = false,
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxHeight()
                        )
                    }
                } else {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .widthIn(max = 600.dp)
                            .align(Alignment.Center),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        VoiceOrbStage(
                            uiState = uiState,
                            isSecretConfigured = isSecretConfigured,
                            compact = isVeryCompactHeight,
                            orbSize = compactOrbSize,
                            onPrimaryAction = {
                                if (uiState.isCallActive || uiState.phase == VoiceCoachPhase.CONNECTING) {
                                    triggerEndConversation()
                                } else {
                                    triggerStartConversation()
                                }
                            },
                            onToggleMute = ::toggleMicrophoneMute,
                            onOpenAppSettings = {
                                val intent = Intent(
                                    Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                                    Uri.fromParts("package", context.packageName, null)
                                )
                                context.startActivity(intent)
                            }
                        )

                        Spacer(modifier = Modifier.height(if (isVeryCompactHeight) 8.dp else 14.dp))

                        VoiceTranscriptPanel(
                            transcripts = uiState.transcripts,
                            phase = uiState.phase,
                            listState = listState,
                            compact = isVeryCompactHeight,
                            modifier = Modifier
                                .fillMaxWidth()
                                .weight(1f)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun VoiceCoachTopHeader(
    uiState: VoiceCoachUiState,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    val statusColor by animateColorAsState(
        targetValue = when (uiState.phase) {
            VoiceCoachPhase.IDLE -> NourishMint
            VoiceCoachPhase.CONNECTING, VoiceCoachPhase.THINKING -> NourishGold
            VoiceCoachPhase.LISTENING -> NourishNeonMint
            VoiceCoachPhase.SPEAKING -> NourishElectricTeal
            VoiceCoachPhase.PERMISSION_REQUIRED -> NourishPapaya
            VoiceCoachPhase.ERROR -> NourishWarmCoral
        },
        label = "voice_status_color"
    )

    Row(
        modifier = modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.weight(1f)
        ) {
            IconButton(
                onClick = onBack,
                modifier = Modifier
                    .size(48.dp)
                    .clip(CircleShape)
                    .background(NourishDeep2)
                    .border(0.75.dp, NourishLine, CircleShape)
                    .testTag("voice_coach_back_button")
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                    contentDescription = stringResource(R.string.voice_coach_back_to_dashboard),
                    tint = NourishOat
                )
            }

            Spacer(modifier = Modifier.width(12.dp))

            Column {
                Text(
                    text = stringResource(R.string.voice_coach_screen_title),
                    color = NourishOat,
                    fontFamily = PlayfairDisplayFamily,
                    fontSize = 20.sp,
                    fontWeight = FontWeight.SemiBold
                )
                Text(
                    text = stringResource(R.string.voice_coach_screen_subtitle),
                    color = NourishMuted,
                    fontSize = 11.sp
                )
            }
        }

        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            // Connection Status Pill
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .testTag("voice_coach_status_pill")
                    .semantics(mergeDescendants = true) {}
                    .clip(CircleShape)
                    .background(NourishDeep2)
                    .border(0.75.dp, statusColor.copy(alpha = 0.50f), CircleShape)
                    .padding(horizontal = 10.dp, vertical = 6.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(7.dp)
                        .clip(CircleShape)
                        .background(statusColor)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = uiState.phase.statusLabel,
                    color = statusColor,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    softWrap = false
                )
            }

            // Conversation Duration Timer
            Box(
                modifier = Modifier
                    .testTag("voice_coach_duration")
                    .semantics(mergeDescendants = true) {}
                    .clip(CircleShape)
                    .background(NourishCard)
                    .border(0.75.dp, NourishLine, CircleShape)
                    .padding(horizontal = 10.dp, vertical = 6.dp)
            ) {
                Text(
                    text = VoiceCoachEventReducer.formatDuration(uiState.durationSeconds),
                    color = NourishOat,
                    style = NourishMonoMetric.copy(fontSize = 12.sp),
                    maxLines = 1,
                    softWrap = false
                )
            }
        }
    }
}

@Composable
private fun VoiceOrbStage(
    uiState: VoiceCoachUiState,
    isSecretConfigured: Boolean,
    compact: Boolean = false,
    orbSize: androidx.compose.ui.unit.Dp = if (compact) 140.dp else 240.dp,
    modifier: Modifier = Modifier,
    onPrimaryAction: () -> Unit,
    onToggleMute: () -> Unit,
    onOpenAppSettings: () -> Unit
) {
    Column(
        modifier = modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        AnimatedVoiceOrb(
            phase = uiState.phase,
            volumeLevel = uiState.volumeLevel,
            isMuted = uiState.isMuted,
            modifier = Modifier
                .size(orbSize)
                .testTag("voice_coach_orb")
        )

        Spacer(modifier = Modifier.height(if (compact) 6.dp else 10.dp))

        AnimatedContent(
            targetState = uiState.phase,
            label = "phase_caption"
        ) { phase ->
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    text = when {
                        uiState.isMuted && uiState.isCallActive -> "Microphone Muted"
                        else -> phase.statusLabel
                    },
                    color = NourishOat,
                    fontFamily = PlayfairDisplayFamily,
                    fontSize = if (compact) 18.sp else 23.sp,
                    fontWeight = FontWeight.SemiBold
                )
                Spacer(modifier = Modifier.height(if (compact) 2.dp else 4.dp))
                Text(
                    text = when {
                        uiState.isMuted && uiState.isCallActive ->
                            "Your mic is muted. Tap Unmute when you want to speak."
                        else -> phase.helperSubtitle
                    },
                    color = NourishMuted,
                    fontSize = if (compact) 11.sp else 12.sp,
                    lineHeight = if (compact) 14.sp else 17.sp,
                    maxLines = if (compact) 2 else 3,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.padding(horizontal = 16.dp)
                )
            }
        }

        // Error / Permission / Secret Configuration Guidance Banner
        AnimatedVisibility(
            visible = !uiState.errorMessage.isNullOrBlank() || !isSecretConfigured
        ) {
            val isKeyIssue = !isSecretConfigured
            val accent = when {
                uiState.phase == VoiceCoachPhase.PERMISSION_REQUIRED -> NourishPapaya
                isKeyIssue -> NourishGold
                else -> NourishWarmCoral
            }

            Column(
                modifier = Modifier
                    .padding(top = if (compact) 6.dp else 10.dp)
                    .fillMaxWidth()
                    .testTag("voice_coach_error_banner")
                    .clip(RoundedCornerShape(16.dp))
                    .background(NourishDeep2)
                    .border(0.75.dp, accent.copy(alpha = 0.50f), RoundedCornerShape(16.dp))
                    .padding(if (compact) 8.dp else 12.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = if (isKeyIssue) Icons.Default.Lock else Icons.Default.WarningAmber,
                        contentDescription = null,
                        tint = accent,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = uiState.errorMessage ?: "Voice Service Unavailable",
                        color = NourishOat,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
                uiState.reconnectionGuidance?.let { guidance ->
                    Spacer(modifier = Modifier.height(if (compact) 2.dp else 4.dp))
                    Text(
                        text = guidance,
                        color = NourishMuted,
                        fontSize = 11.sp,
                        lineHeight = 14.sp,
                        maxLines = if (compact) 2 else 4
                    )
                }
                if (uiState.phase == VoiceCoachPhase.PERMISSION_REQUIRED) {
                    Spacer(modifier = Modifier.height(6.dp))
                    val openSettingsInteraction = remember { MutableInteractionSource() }
                    OutlinedButton(
                        onClick = onOpenAppSettings,
                        interactionSource = openSettingsInteraction,
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                        shape = CircleShape,
                        modifier = Modifier
                            .height(48.dp)
                            .pressScale(openSettingsInteraction)
                            .testTag("voice_coach_open_settings_button")
                    ) {
                        Icon(
                            imageVector = Icons.Default.Settings,
                            contentDescription = null,
                            tint = NourishOat,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Open App Settings", color = NourishOat, fontSize = 12.sp)
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(if (compact) 8.dp else 14.dp))

        // Control Bar: Start / End Call + Microphone Mute Toggle
        Row(
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (uiState.isCallActive) {
                IconButton(
                    onClick = onToggleMute,
                    modifier = Modifier
                        .size(54.dp)
                        .clip(CircleShape)
                        .background(
                            if (uiState.isMuted) NourishPapaya.copy(alpha = 0.20f) else NourishCardLight
                        )
                        .border(
                            width = 0.75.dp,
                            color = if (uiState.isMuted) NourishPapaya else NourishMint.copy(alpha = 0.45f),
                            shape = CircleShape
                        )
                        .testTag("voice_coach_mute_button")
                ) {
                    Icon(
                        imageVector = if (uiState.isMuted) Icons.Default.MicOff else Icons.Default.Mic,
                        contentDescription = if (uiState.isMuted) "Unmute microphone" else "Mute microphone",
                        tint = if (uiState.isMuted) NourishPapaya else NourishOat,
                        modifier = Modifier.size(24.dp)
                    )
                }
            }

            val isRunning = uiState.isCallActive || uiState.phase == VoiceCoachPhase.CONNECTING
            val isError = uiState.phase == VoiceCoachPhase.ERROR
            val primaryActionInteraction = remember { MutableInteractionSource() }

            Button(
                onClick = onPrimaryAction,
                interactionSource = primaryActionInteraction,
                shape = CircleShape,
                colors = ButtonDefaults.buttonColors(
                    containerColor = when {
                        isRunning -> NourishWarmCoral
                        else -> NourishNeonMint
                    },
                    contentColor = when {
                        isRunning -> Color.White
                        else -> NourishDarkText
                    }
                ),
                contentPadding = PaddingValues(horizontal = 26.dp, vertical = 14.dp),
                modifier = Modifier
                    .height(54.dp)
                    .pressScale(primaryActionInteraction)
                    .testTag("voice_coach_primary_action_button")
            ) {
                Icon(
                    imageVector = when {
                        isRunning -> Icons.Default.CallEnd
                        isError -> Icons.Default.Refresh
                        else -> Icons.Default.Mic
                    },
                    contentDescription = null,
                    modifier = Modifier.size(20.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = when {
                        uiState.phase == VoiceCoachPhase.CONNECTING -> "Cancel"
                        uiState.isCallActive -> "End Conversation"
                        isError -> "Reconnect Voice Coach"
                        uiState.phase == VoiceCoachPhase.PERMISSION_REQUIRED -> "Allow Microphone"
                        else -> stringResource(R.string.voice_coach_start_conversation)
                    },
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Bold
                )
            }
        }
    }
}

@Composable
private fun AnimatedVoiceOrb(
    phase: VoiceCoachPhase,
    volumeLevel: Float,
    isMuted: Boolean,
    modifier: Modifier = Modifier
) {
    val reducedMotion = rememberReducedMotionEnabled()
    val infiniteTransition = rememberInfiniteTransition(label = "orb_motion")
    val rawRotationDeg by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(
                durationMillis = when (phase) {
                    VoiceCoachPhase.CONNECTING, VoiceCoachPhase.THINKING -> 2000
                    VoiceCoachPhase.SPEAKING -> 2800
                    VoiceCoachPhase.LISTENING -> 4200
                    else -> 8500
                },
                easing = LinearEasing
            ),
            repeatMode = RepeatMode.Restart
        ),
        label = "orb_orbit"
    )
    val rawBreath by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(
                durationMillis = when (phase) {
                    VoiceCoachPhase.SPEAKING -> 680
                    VoiceCoachPhase.LISTENING -> 1300
                    VoiceCoachPhase.THINKING, VoiceCoachPhase.CONNECTING -> 900
                    else -> 2600
                },
                easing = FastOutSlowInEasing
            ),
            repeatMode = RepeatMode.Reverse
        ),
        label = "orb_breath"
    )
    val rotationDeg = if (reducedMotion) 0f else rawRotationDeg
    val breath = if (reducedMotion) 0.4f else rawBreath

    val smoothVol by animateFloatAsState(
        targetValue = if (isMuted) 0f else volumeLevel,
        animationSpec = spring(stiffness = 380f),
        label = "smooth_volume"
    )

    val primaryGlow by animateColorAsState(
        targetValue = when {
            isMuted && (phase == VoiceCoachPhase.LISTENING || phase == VoiceCoachPhase.THINKING) -> NourishMuted
            phase == VoiceCoachPhase.SPEAKING -> NourishElectricTeal
            phase == VoiceCoachPhase.LISTENING -> NourishNeonMint
            phase == VoiceCoachPhase.THINKING || phase == VoiceCoachPhase.CONNECTING -> NourishLavender
            phase == VoiceCoachPhase.PERMISSION_REQUIRED -> NourishPapaya
            phase == VoiceCoachPhase.ERROR -> NourishWarmCoral
            else -> NourishNeonMint
        },
        label = "orb_primary_glow"
    )
    val secondaryGlow by animateColorAsState(
        targetValue = when (phase) {
            VoiceCoachPhase.SPEAKING -> NourishViolet
            VoiceCoachPhase.THINKING, VoiceCoachPhase.CONNECTING -> NourishElectricTeal
            VoiceCoachPhase.LISTENING -> NourishElectricTeal
            VoiceCoachPhase.ERROR -> NourishPapaya
            else -> NourishViolet
        },
        label = "orb_secondary_glow"
    )

    Box(modifier = modifier, contentAlignment = Alignment.Center) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val center = Offset(size.width / 2f, size.height / 2f)
            val maxRadius = size.minDimension / 2f
            val baseRadius = maxRadius * 0.42f
            val dynamicBoost = when (phase) {
                VoiceCoachPhase.SPEAKING -> (0.06f + smoothVol * 0.16f + breath * 0.05f)
                VoiceCoachPhase.LISTENING -> (0.04f + smoothVol * 0.12f + breath * 0.04f)
                VoiceCoachPhase.THINKING, VoiceCoachPhase.CONNECTING -> (0.05f + breath * 0.06f)
                else -> breath * 0.03f
            }
            val activeRadius = baseRadius * (1f + dynamicBoost)

            // Outer holographic nebula halo
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        primaryGlow.copy(alpha = 0.24f),
                        secondaryGlow.copy(alpha = 0.12f),
                        Color.Transparent
                    ),
                    center = center,
                    radius = maxRadius
                ),
                radius = maxRadius,
                center = center
            )

            // Precision architectural outer degree ring & cardinal ticks
            val instrumentRadius = activeRadius * 1.46f
            drawCircle(
                color = Color.White.copy(alpha = 0.08f),
                radius = instrumentRadius,
                center = center,
                style = Stroke(width = 0.75.dp.toPx())
            )
            for (deg in 0 until 360 step 30) {
                val rad = ((deg + rotationDeg * 0.15f) * PI / 180.0).toFloat()
                val inner = instrumentRadius - 3.dp.toPx()
                val outer = instrumentRadius + (if (deg % 90 == 0) 4.dp.toPx() else 1.5.dp.toPx())
                drawLine(
                    color = primaryGlow.copy(alpha = if (deg % 90 == 0) 0.45f else 0.18f),
                    start = Offset(center.x + inner * cos(rad), center.y + inner * sin(rad)),
                    end = Offset(center.x + outer * cos(rad), center.y + outer * sin(rad)),
                    strokeWidth = 1.dp.toPx()
                )
            }

            // Concentric pulse ring
            drawCircle(
                color = primaryGlow.copy(alpha = 0.16f + breath * 0.14f),
                radius = activeRadius * (1.34f + smoothVol * 0.18f),
                center = center,
                style = Stroke(width = 1.2.dp.toPx())
            )

            // Rotating holographic orbital arc + orbiting particle nodes
            val arcRadius = activeRadius * 1.22f
            drawArc(
                brush = Brush.sweepGradient(
                    colors = listOf(
                        Color.Transparent,
                        primaryGlow.copy(alpha = 0.88f),
                        secondaryGlow.copy(alpha = 0.92f),
                        Color.Transparent
                    ),
                    center = center
                ),
                startAngle = rotationDeg,
                sweepAngle = when (phase) {
                    VoiceCoachPhase.CONNECTING, VoiceCoachPhase.THINKING -> 230f
                    VoiceCoachPhase.SPEAKING -> 300f
                    else -> 150f
                },
                useCenter = false,
                topLeft = Offset(center.x - arcRadius, center.y - arcRadius),
                size = Size(arcRadius * 2f, arcRadius * 2f),
                style = Stroke(width = 3.dp.toPx(), cap = StrokeCap.Round)
            )

            val satRad1 = (rotationDeg * PI / 180.0).toFloat()
            val satRad2 = ((rotationDeg + 180f) * PI / 180.0).toFloat()
            drawCircle(
                color = NourishElectricTeal,
                radius = 3.5.dp.toPx(),
                center = Offset(
                    center.x + arcRadius * cos(satRad1),
                    center.y + arcRadius * sin(satRad1)
                )
            )
            drawCircle(
                color = NourishLavender,
                radius = 2.8.dp.toPx(),
                center = Offset(
                    center.x + arcRadius * cos(satRad2),
                    center.y + arcRadius * sin(satRad2)
                )
            )

            // Reactive acoustic harmonic contour when listening or speaking
            if (phase == VoiceCoachPhase.SPEAKING || phase == VoiceCoachPhase.LISTENING) {
                val wavePath = Path()
                val segments = 64
                val waveAmp = baseRadius * (0.04f + smoothVol * 0.15f + breath * 0.03f)
                val phaseRad = rotationDeg * PI / 180.0
                for (i in 0..segments) {
                    val theta = (i.toDouble() / segments) * 2.0 * PI
                    val harmonic = sin(theta * 5.0 + phaseRad * 2.0) + 0.5 * cos(theta * 3.0 - phaseRad)
                    val r = activeRadius + (waveAmp * harmonic).toFloat()
                    val x = center.x + (r * cos(theta)).toFloat()
                    val y = center.y + (r * sin(theta)).toFloat()
                    if (i == 0) wavePath.moveTo(x, y) else wavePath.lineTo(x, y)
                }
                wavePath.close()
                drawPath(
                    path = wavePath,
                    color = secondaryGlow.copy(alpha = 0.60f),
                    style = Stroke(width = 2.dp.toPx())
                )
            }

            // 3D Volumetric Illuminated Core Sphere
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        Color.White.copy(alpha = 0.94f),
                        primaryGlow.copy(alpha = 0.90f),
                        secondaryGlow.copy(alpha = 0.72f),
                        NourishDeep2.copy(alpha = 0.96f)
                    ),
                    center = Offset(center.x - activeRadius * 0.28f, center.y - activeRadius * 0.28f),
                    radius = activeRadius * 1.25f
                ),
                radius = activeRadius,
                center = center
            )
        }

        Icon(
            imageVector = when {
                isMuted && phase != VoiceCoachPhase.IDLE -> Icons.Default.MicOff
                phase == VoiceCoachPhase.THINKING || phase == VoiceCoachPhase.CONNECTING -> Icons.Default.Psychology
                phase == VoiceCoachPhase.SPEAKING -> Icons.Default.GraphicEq
                phase == VoiceCoachPhase.ERROR || phase == VoiceCoachPhase.PERMISSION_REQUIRED -> Icons.Default.WarningAmber
                else -> Icons.Default.Mic
            },
            contentDescription = "Voice orb state: ${phase.statusLabel}",
            tint = NourishDarkText.copy(alpha = 0.92f),
            modifier = Modifier.size(32.dp)
        )
    }
}

@Composable
private fun VoiceTranscriptPanel(
    transcripts: List<VoiceTranscriptEntry>,
    phase: VoiceCoachPhase,
    listState: androidx.compose.foundation.lazy.LazyListState,
    compact: Boolean = false,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .testTag("voice_coach_transcript_panel")
            .clip(RoundedCornerShape(22.dp))
            .background(NourishDeep2.copy(alpha = 0.85f))
            .border(0.75.dp, NourishLine, RoundedCornerShape(22.dp))
            .padding(if (compact) 12.dp else 16.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "LIVE CONVERSATION TRANSCRIPT",
                color = NourishMint,
                style = NourishEditorialEyebrow,
                fontSize = if (compact) 9.sp else 10.sp
            )
            Text(
                text = if (transcripts.isEmpty()) "0 messages" else "${transcripts.size} turns",
                color = NourishMuted,
                style = NourishMonoMetric.copy(fontSize = 11.sp)
            )
        }

        Spacer(modifier = Modifier.height(if (compact) 6.dp else 8.dp))
        HairlineDivider()
        Spacer(modifier = Modifier.height(if (compact) 6.dp else 10.dp))

        if (transcripts.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
                contentAlignment = Alignment.Center
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    if (!compact) {
                        Icon(
                            imageVector = Icons.Default.GraphicEq,
                            contentDescription = null,
                            tint = NourishMint.copy(alpha = 0.45f),
                            modifier = Modifier.size(26.dp)
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                    }
                    Text(
                        text = when (phase) {
                            VoiceCoachPhase.CONNECTING ->
                                "Connecting to your AI Voice Coach..."
                            VoiceCoachPhase.LISTENING ->
                                "Connected — start speaking and your live transcript will appear here."
                            else ->
                                "Start a conversation to view real-time captions from both you and your AI Voice Coach."
                        },
                        color = NourishMuted,
                        fontSize = if (compact) 11.sp else 12.sp,
                        lineHeight = if (compact) 15.sp else 17.sp,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.padding(horizontal = 12.dp)
                    )
                }
            }
        } else {
            LazyColumn(
                state = listState,
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
                contentPadding = PaddingValues(bottom = 12.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(transcripts, key = { it.id }) { entry ->
                    val isUser = entry.role == "user"
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = if (isUser) Arrangement.End else Arrangement.Start
                    ) {
                        Column(
                            modifier = Modifier
                                .widthIn(max = 460.dp)
                                .clip(RoundedCornerShape(16.dp))
                                .background(
                                    if (isUser) NourishForestSlab
                                    else NourishCard
                                )
                                .border(
                                    width = 0.75.dp,
                                    color = if (isUser) NourishNeonMint.copy(alpha = 0.35f)
                                    else NourishLine,
                                    shape = RoundedCornerShape(16.dp)
                                )
                                .padding(horizontal = 12.dp, vertical = 8.dp)
                        ) {
                            Text(
                                text = if (isUser) "You" else "AI Voice Coach",
                                color = if (isUser) NourishMint else NourishElectricTeal,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold
                            )
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                text = if (entry.isPartial) "${entry.text}..." else entry.text,
                                color = NourishOat,
                                fontSize = 13.sp,
                                lineHeight = 18.sp
                            )
                        }
                    }
                }
            }
        }
    }
}
