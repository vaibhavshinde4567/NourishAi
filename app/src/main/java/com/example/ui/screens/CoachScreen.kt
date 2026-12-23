package com.example.ui.screens

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.util.Log
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CallEnd
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.PlayCircleFilled
import androidx.compose.material.icons.filled.Public
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import com.example.R
import com.example.data.model.ChatMessage
import com.example.data.repository.AiCoachRepository
import com.example.data.repository.ChatLatencyMetrics
import com.example.data.repository.GroundingLink
import com.example.data.repository.NourishRepository
import com.example.data.repository.NutriLiveHandle
import com.example.ui.components.CoachVoiceHudCard
import com.example.ui.components.CoachVoiceMode
import com.example.ui.components.HairlineDivider
import com.example.ui.components.HolographicAiBadgeOrb
import com.example.ui.components.NourishAmbientBackdrop
import com.example.ui.theme.NourishCard
import com.example.ui.theme.NourishDarkText
import com.example.ui.theme.NourishDeep
import com.example.ui.theme.NourishDeep2
import com.example.ui.theme.NourishEditorialEyebrow
import com.example.ui.theme.NourishElectricTeal
import com.example.ui.theme.NourishForest
import com.example.ui.theme.NourishForestSlab
import com.example.ui.theme.NourishLine
import com.example.ui.theme.NourishMint
import com.example.ui.theme.NourishMonoMetric
import com.example.ui.theme.NourishMotion
import com.example.ui.theme.NourishMotionSection
import com.example.ui.theme.NourishMuted
import com.example.ui.theme.NourishNeonMint
import com.example.ui.theme.NourishOat
import com.example.ui.theme.NourishPapaya
import com.example.ui.theme.NourishViolet
import com.example.ui.theme.NourishWarmCoral
import com.example.ui.theme.PlayfairDisplayFamily
import com.example.ui.theme.bouncyClickable
import com.example.ui.theme.pressScale
import com.example.ui.theme.rememberBreathingScale
import com.example.ui.theme.rememberGlowingAlpha
import com.example.ui.theme.rememberReducedMotionEnabled
import com.example.util.NutriVoiceManager
import com.example.util.VapiSdkConfig
import com.example.util.VoicePhase
import com.google.firebase.ai.type.PublicPreviewAPI
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.UUID

private const val TAG = "CoachScreen"

@OptIn(PublicPreviewAPI::class)
@Composable
fun CoachScreen(
    repository: NourishRepository,
    aiRepository: AiCoachRepository,
    onNavigate: (String) -> Unit = {}
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val firestoreMessages by repository.observeChatMessages().collectAsState(initial = emptyList())
    val userProfile by repository.observeUserProfile().collectAsState(initial = null)

    val localMessages = remember { mutableStateListOf<ChatMessage>() }
    val errorByMessageId = remember { mutableStateMapOf<String, String>() }
    val retryPromptByMessageId = remember { mutableStateMapOf<String, String>() }
    val latencyByMessageId = remember { mutableStateMapOf<String, ChatLatencyMetrics>() }

    val userContext = "Goal: ${userProfile?.primaryGoal ?: "Healthy"}, Diet: ${userProfile?.dietaryPreference ?: "General"}, Allergies: ${userProfile?.allergies ?: "None"}"

    LaunchedEffect(firestoreMessages) {
        if (localMessages.isEmpty() && firestoreMessages.isNotEmpty()) {
            localMessages.addAll(firestoreMessages.filter { it.content.isNotBlank() || it.role == "user" })
        }
    }

    var inputMessage by remember { mutableStateOf("") }
    var isStreaming by remember { mutableStateOf(false) }
    var currentStepStatus by remember { mutableStateOf("Streaming Nutri AI response...") }
    var cloudSyncWarning by remember { mutableStateOf<String?>(null) }

    // Voice HUD state (supports both Turn Voice STT+TTS and Live Stream WebSocket)
    var isVoicePanelVisible by remember { mutableStateOf(false) }
    var voiceMode by remember { mutableStateOf(CoachVoiceMode.TURN_BASED_TTS) }
    var isVoiceConnecting by remember { mutableStateOf(false) }
    var isVoiceActive by remember { mutableStateOf(false) }
    var voiceStatusMessage by remember { mutableStateOf("Tap Connect to start Live Stream Audio") }
    var voiceErrorMessage by remember { mutableStateOf<String?>(null) }
    var liveUserTranscript by remember { mutableStateOf("") }
    var liveModelTranscript by remember { mutableStateOf("") }
    var activeLiveSession by remember { mutableStateOf<NutriLiveHandle?>(null) }
    var voiceSessionJob by remember { mutableStateOf<Job?>(null) }
    var isVapiConnecting by remember { mutableStateOf(false) }
    var isVapiActive by remember { mutableStateOf(false) }
    var vapiStatusMessage by remember { mutableStateOf("Tap Connect to start HD Voice") }
    var vapiErrorMessage by remember { mutableStateOf<String?>(null) }
    var vapiConnectAttemptId by remember { mutableStateOf(0) }
    var vapiRetryCount by remember { mutableStateOf(0) }
    var vapiShowTurnVoiceFallback by remember { mutableStateOf(false) }

    lateinit var sendUserMessageFn: (String, Boolean) -> Unit

    val voiceManager = remember {
        NutriVoiceManager(context) { recognizedText ->
            scope.launch(Dispatchers.Main.immediate) {
                sendUserMessageFn(recognizedText, true)
            }
        }
    }
    val turnVoiceState by voiceManager.state.collectAsState()

    fun sendUserMessage(text: String, speakReplyAfter: Boolean = false) {
        val trimmed = text.trim()
        if (trimmed.isBlank() || isStreaming) return

        inputMessage = ""
        isStreaming = true
        currentStepStatus = "Streaming Nutri AI response..."

        val userMsgId = UUID.randomUUID().toString()
        val modelMsgId = UUID.randomUUID().toString()

        localMessages.add(ChatMessage(id = userMsgId, role = "user", content = trimmed))
        localMessages.add(ChatMessage(id = modelMsgId, role = "model", content = ""))

        fun updateModelBubble(transform: (ChatMessage) -> ChatMessage) {
            val idx = localMessages.indexOfFirst { it.id == modelMsgId }
            if (idx >= 0) {
                localMessages[idx] = transform(localMessages[idx])
            }
        }

        scope.launch {
            var failedErrorMsg: String? = null

            launch {
                runCatching {
                    withContext(NonCancellable) {
                        repository.addChatMessage(role = "user", content = trimmed)
                    }
                }.onSuccess {
                    cloudSyncWarning = null
                }.onFailure { err ->
                    if (err is CancellationException) throw err
                    Log.e(TAG, "Failed persisting user chat message", err)
                    cloudSyncWarning = "Cloud sync paused (${err.localizedMessage ?: "check connection"})."
                }
            }

            val historyPairs = localMessages
                .filter { it.id != userMsgId && it.id != modelMsgId && it.content.isNotBlank() && !errorByMessageId.containsKey(it.id) }
                .takeLast(6)
                .map { Pair(it.role, it.content) }

            val accumulated = StringBuilder()
            val accumulatedLinks = mutableListOf<GroundingLink>()

            try {
                aiRepository.streamNutriChatWithGrounding(
                    history = historyPairs,
                    userMessage = trimmed,
                    userContextSummary = userContext
                ).collect { event ->
                    if (!event.stepStatus.isNullOrBlank()) {
                        currentStepStatus = event.stepStatus
                    }
                    if (event.latencyMetrics != null) {
                        latencyByMessageId[modelMsgId] = event.latencyMetrics
                    }
                    if (event.textChunk.isNotEmpty()) {
                        accumulated.append(event.textChunk)
                        val currentText = accumulated.toString()
                        updateModelBubble { it.copy(content = currentText) }
                    }
                    if (event.groundingLinks.isNotEmpty()) {
                        accumulatedLinks.clear()
                        accumulatedLinks.addAll(event.groundingLinks)
                        updateModelBubble { it.copy(sources = event.groundingLinks.map { l -> l.toMap() }) }
                    }
                    if (event.isError) {
                        failedErrorMsg = event.errorMessage
                            ?: AiCoachRepository.AI_UNAVAILABLE_MESSAGE
                    }
                }
            } catch (e: CancellationException) {
                throw e
            } catch (t: Throwable) {
                Log.w(TAG, "Nutri stream exception", t)
                failedErrorMsg = t.localizedMessage ?: AiCoachRepository.AI_UNAVAILABLE_MESSAGE
            } finally {
                if (accumulated.isBlank() || failedErrorMsg != null) {
                    val errText = failedErrorMsg ?: AiCoachRepository.AI_UNAVAILABLE_MESSAGE
                    errorByMessageId[modelMsgId] = errText
                    retryPromptByMessageId[modelMsgId] = trimmed
                    if (accumulated.isBlank()) {
                        updateModelBubble { it.copy(content = errText) }
                    }
                    if (speakReplyAfter) {
                        voiceManager.notifyProcessingError(errText)
                    }
                } else if (speakReplyAfter) {
                    voiceManager.speakResponse(accumulated.toString())
                }
                isStreaming = false
            }

            if (accumulated.isNotBlank() && failedErrorMsg == null) {
                launch {
                    runCatching {
                        withContext(NonCancellable) {
                            repository.addChatMessage(
                                role = "model",
                                content = accumulated.toString(),
                                sources = accumulatedLinks.map { it.toMap() }
                            )
                        }
                    }.onSuccess {
                        cloudSyncWarning = null
                    }.onFailure { err ->
                        if (err is CancellationException) throw err
                        Log.e(TAG, "Failed persisting Nutri reply", err)
                        cloudSyncWarning = "Cloud sync paused (${err.localizedMessage ?: "check connection"})."
                    }
                }
            }
        }
    }
    sendUserMessageFn = ::sendUserMessage

    fun stopLiveVoiceSession(saveTranscripts: Boolean = true) {
        val capturedUser = liveUserTranscript.trim()
        val capturedModel = liveModelTranscript.trim()
        val session = activeLiveSession
        activeLiveSession = null
        voiceSessionJob?.cancel()
        voiceSessionJob = null
        isVoiceConnecting = false
        isVoiceActive = false

        CoroutineScope(Dispatchers.IO).launch {
            runCatching {
                session?.stopAudioConversation()
                session?.close()
            }
        }

        if (saveTranscripts) {
            if (capturedUser.isNotBlank()) {
                localMessages.add(ChatMessage(id = UUID.randomUUID().toString(), role = "user", content = "🎙️ $capturedUser"))
                scope.launch {
                    runCatching {
                        withContext(NonCancellable) {
                            repository.addChatMessage(role = "user", content = "🎙️ $capturedUser")
                        }
                    }.onFailure { err ->
                        if (err is CancellationException) throw err
                        Log.e(TAG, "Failed persisting live voice user transcript", err)
                    }
                }
            }
            if (capturedModel.isNotBlank()) {
                localMessages.add(ChatMessage(id = UUID.randomUUID().toString(), role = "model", content = capturedModel))
                scope.launch {
                    runCatching {
                        withContext(NonCancellable) {
                            repository.addChatMessage(role = "model", content = capturedModel)
                        }
                    }.onFailure { err ->
                        if (err is CancellationException) throw err
                        Log.e(TAG, "Failed persisting live voice model transcript", err)
                    }
                }
            }
        }
        liveUserTranscript = ""
        liveModelTranscript = ""
        voiceStatusMessage = "Voice conversation ended."
    }

    fun startLiveVoiceSession() {
        if (isVoiceConnecting || isVoiceActive) return

        val hasAudioPermission = try {
            ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED
        } catch (_: Throwable) {
            false
        }
        if (!hasAudioPermission) {
            isVoicePanelVisible = true
            voiceErrorMessage = "Microphone permission is required for voice conversations."
            voiceStatusMessage = "Microphone permission required"
            return
        }

        isVoicePanelVisible = true
        isVoiceConnecting = true
        voiceErrorMessage = null
        liveUserTranscript = ""
        liveModelTranscript = ""
        voiceStatusMessage = "Connecting to Nutri Live Stream..."

        voiceSessionJob = scope.launch {
            var createdSession: NutriLiveHandle? = null
            try {
                val session = aiRepository.connectNutriLiveVoice(userContext)
                createdSession = session
                activeLiveSession = session
                isVoiceConnecting = false
                isVoiceActive = true
                voiceStatusMessage = "Listening & Speaking Live · Speak about food or health"

                session.startAudioConversation(
                    onTranscript = { inText, outText ->
                        scope.launch(Dispatchers.Main.immediate) {
                            if (inText.isNotBlank()) {
                                val current = liveUserTranscript
                                liveUserTranscript = if (current.isEmpty() || inText.startsWith(current)) inText else "$current $inText".replace("  ", " ")
                            }
                            if (outText.isNotBlank()) {
                                val current = liveModelTranscript
                                liveModelTranscript = if (current.isEmpty() || outText.startsWith(current)) outText else "$current $outText".replace("  ", " ")
                            }
                        }
                    },
                    onGoAway = {
                        scope.launch(Dispatchers.Main.immediate) {
                            voiceStatusMessage = "Session ended — tap Connect to restart or switch to Turn Voice."
                            stopLiveVoiceSession(saveTranscripts = true)
                        }
                    }
                )
                if (isVoiceActive) {
                    stopLiveVoiceSession(saveTranscripts = true)
                }
            } catch (e: CancellationException) {
                throw e
            } catch (t: Throwable) {
                Log.e(TAG, "Live voice conversation failed", t)
                activeLiveSession = null
                isVoiceConnecting = false
                isVoiceActive = false
                createdSession?.let { dangling ->
                    CoroutineScope(Dispatchers.IO + NonCancellable).launch {
                        runCatching { dangling.stopAudioConversation() }
                        runCatching { dangling.close() }
                    }
                }
                voiceErrorMessage = t.localizedMessage
                    ?: "Live stream audio is temporarily unavailable. Try Turn Voice mode or retry."
                voiceStatusMessage = "Live voice unavailable"
            }
        }
    }

    val recordAudioPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            isVoicePanelVisible = true
            when (voiceMode) {
                CoachVoiceMode.LIVE_WEBSOCKET -> startLiveVoiceSession()
                CoachVoiceMode.VAPI_WEB -> {
                    val vapiKey = VapiSdkConfig.resolvePublicApiKey()
                    if (vapiKey == null) {
                        isVapiConnecting = false
                        isVapiActive = false
                        vapiErrorMessage = "HD Voice is unavailable in this build. Please use Turn Voice or Live Stream."
                        vapiStatusMessage = "HD Voice unavailable"
                    } else {
                        vapiErrorMessage = null
                        vapiRetryCount = 0
                        vapiShowTurnVoiceFallback = false
                        vapiConnectAttemptId += 1
                        isVapiConnecting = true
                        vapiStatusMessage = "Connecting HD Voice..."
                    }
                }
                CoachVoiceMode.TURN_BASED_TTS -> voiceManager.startListening()
            }
        } else {
            isVoicePanelVisible = true
            voiceErrorMessage = "Microphone permission is required for voice conversations with Nutri."
            voiceStatusMessage = "Microphone permission denied"
            vapiErrorMessage = "Microphone permission is required for HD voice conversations."
            vapiStatusMessage = "Microphone permission denied"
        }
    }

    fun startSelectedVoiceMode() {
        val granted = try {
            ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED
        } catch (_: Throwable) {
            false
        }

        if (voiceMode == CoachVoiceMode.VAPI_WEB) {
            isVoicePanelVisible = true
            if (isVapiActive || isVapiConnecting) {
                isVapiActive = false
                isVapiConnecting = false
                vapiStatusMessage = "Voice call ended"
                return
            }
            val vapiKey = VapiSdkConfig.resolvePublicApiKey()
            if (vapiKey == null) {
                vapiErrorMessage = "HD Voice is unavailable in this build. Please use Turn Voice or Live Stream."
                vapiStatusMessage = "HD Voice unavailable"
                return
            }
            if (!granted) {
                runCatching { recordAudioPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO) }
                return
            }
            vapiErrorMessage = null
            vapiRetryCount = 0
            vapiShowTurnVoiceFallback = false
            vapiConnectAttemptId += 1
            isVapiConnecting = true
            vapiStatusMessage = "Connecting HD Voice..."
            return
        }

        if (!granted) {
            isVoicePanelVisible = true
            runCatching { recordAudioPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO) }
            return
        }

        if (voiceMode == CoachVoiceMode.LIVE_WEBSOCKET) {
            if (isVoiceActive || isVoiceConnecting) {
                stopLiveVoiceSession(saveTranscripts = true)
            } else {
                startLiveVoiceSession()
            }
        } else {
            isVoicePanelVisible = true
            when (turnVoiceState.phase) {
                VoicePhase.LISTENING -> voiceManager.stopListening()
                VoicePhase.SPEAKING -> {
                    voiceManager.interruptSpeaking()
                    voiceManager.startListening()
                }
                else -> voiceManager.startListening()
            }
        }
    }

    fun onVoiceButtonClicked() {
        if (voiceMode == CoachVoiceMode.LIVE_WEBSOCKET && (isVoiceActive || isVoiceConnecting)) {
            stopLiveVoiceSession(saveTranscripts = true)
            isVoicePanelVisible = false
            return
        }
        if (voiceMode == CoachVoiceMode.VAPI_WEB && (isVapiActive || isVapiConnecting)) {
            isVapiActive = false
            isVapiConnecting = false
            vapiStatusMessage = "Voice call ended"
            isVoicePanelVisible = false
            return
        }
        if (voiceMode == CoachVoiceMode.TURN_BASED_TTS && turnVoiceState.phase == VoicePhase.LISTENING) {
            voiceManager.stopListening()
            return
        }
        startSelectedVoiceMode()
    }

    BackHandler(enabled = isVoicePanelVisible) {
        stopLiveVoiceSession(saveTranscripts = true)
        voiceManager.stopListening()
        voiceManager.interruptSpeaking()
        isVapiActive = false
        isVapiConnecting = false
        isVoicePanelVisible = false
    }

    DisposableEffect(Unit) {
        onDispose {
            voiceManager.release()
            val session = activeLiveSession
            activeLiveSession = null
            voiceSessionJob?.cancel()
            voiceSessionJob = null
            if (session != null) {
                CoroutineScope(Dispatchers.IO + NonCancellable).launch {
                    runCatching {
                        session.stopAudioConversation()
                        session.close()
                    }
                }
            }
        }
    }

    val density = LocalDensity.current
    val imeBottomPx = WindowInsets.ime.getBottom(density)
    val navBottomPx = WindowInsets.navigationBars.getBottom(density)
    val isImeVisible = imeBottomPx > navBottomPx + 24
    val bottomDockClearance by animateDpAsState(
        targetValue = if (isImeVisible) 4.dp else 86.dp,
        animationSpec = tween(durationMillis = 150, easing = FastOutSlowInEasing),
        label = "coach_bottom_dock_clearance"
    )

    val listState = rememberLazyListState()
    LaunchedEffect(localMessages.size, localMessages.lastOrNull()?.content?.length, isVoicePanelVisible, isImeVisible) {
        if (localMessages.isNotEmpty()) {
            listState.scrollToItem(index = localMessages.size)
        }
    }

    val suggestionChips = listOf(
        "Calories & carbs in 2 millet dosas?",
        "How can I curb sugar spikes after meals?",
        "Hospital BP diet: low-sodium dinner ideas",
        "High-protein meals that protect kidneys",
        "Best foods for hemoglobin & iron levels"
    )

    Box(
        modifier = Modifier
            .fillMaxSize()
    ) {
        BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
            val topPanelsMaxHeight = (maxHeight * 0.65f).coerceAtLeast(280.dp)
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .windowInsetsPadding(WindowInsets.navigationBars.union(WindowInsets.ime))
                    .padding(bottom = bottomDockClearance)
                    .padding(horizontal = 16.dp, vertical = 8.dp)
            ) {
                // Studio Header
                NourishMotionSection {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                        Box(contentAlignment = Alignment.BottomEnd) {
                            Box(
                                modifier = Modifier
                                    .size(48.dp)
                                    .clip(CircleShape)
                                    .background(NourishCard)
                                    .border(
                                        width = 0.75.dp,
                                        brush = Brush.linearGradient(listOf(NourishElectricTeal.copy(alpha = 0.75f), NourishViolet.copy(alpha = 0.75f), NourishNeonMint.copy(alpha = 0.75f))),
                                        shape = CircleShape
                                    ),
                                contentAlignment = Alignment.Center
                            ) {
                                Image(
                                    painter = painterResource(id = R.drawable.img_nutri_robot_chef),
                                    contentDescription = "Nutri Robot Chef",
                                    modifier = Modifier.fillMaxSize(),
                                    contentScale = ContentScale.Crop
                                )
                            }
                            HolographicAiBadgeOrb(size = 16.dp, isAnimated = true)
                        }
                        Spacer(modifier = Modifier.width(12.dp))
                        Column {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(
                                    text = "NUTRI · CLINICAL SEARCH AI",
                                    color = NourishElectricTeal,
                                    style = NourishEditorialEyebrow,
                                    fontSize = 9.sp
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                CoachLiveStatusDot(isActive = isStreaming || isVoiceActive || isVapiActive)
                            }
                            Text(
                                text = "Ask Nutri AI",
                                color = NourishOat,
                                fontFamily = PlayfairDisplayFamily,
                                fontSize = 23.sp,
                                fontWeight = FontWeight.SemiBold
                            )
                            Text(
                                text = "Real-Time Clinical Search · Live Voice",
                                color = NourishMuted,
                                fontSize = 11.sp
                            )
                        }
                    }

                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        val voiceActiveNow = isVoiceActive || isVoiceConnecting || isVapiActive || isVapiConnecting ||
                            turnVoiceState.phase == VoicePhase.LISTENING || turnVoiceState.phase == VoicePhase.SPEAKING
                        val headerVoiceBg by animateColorAsState(
                            targetValue = if (voiceActiveNow) NourishWarmCoral.copy(alpha = 0.90f) else NourishDeep2,
                            animationSpec = NourishMotion.standardTween(NourishMotion.FastMs),
                            label = "coach_header_voice_bg"
                        )
                        val headerVoiceBorder by animateColorAsState(
                            targetValue = if (voiceActiveNow) NourishWarmCoral else NourishElectricTeal.copy(alpha = 0.45f),
                            animationSpec = NourishMotion.standardTween(NourishMotion.FastMs),
                            label = "coach_header_voice_border"
                        )
                        Box(
                            modifier = Modifier
                                .defaultMinSize(minHeight = 48.dp)
                                .clip(CircleShape)
                                .background(headerVoiceBg)
                                .border(
                                    width = 0.75.dp,
                                    color = headerVoiceBorder,
                                    shape = CircleShape
                                )
                                .bouncyClickable { onVoiceButtonClicked() }
                                .padding(horizontal = 14.dp, vertical = 8.dp)
                                .testTag("voice_chat_header_button"),
                            contentAlignment = Alignment.Center
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    imageVector = if (voiceActiveNow) Icons.Default.CallEnd else Icons.Default.GraphicEq,
                                    contentDescription = if (voiceActiveNow) "End Voice" else "Start Voice",
                                    tint = if (voiceActiveNow) Color.White else NourishElectricTeal,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(modifier = Modifier.width(5.dp))
                                Text(
                                    text = if (voiceActiveNow) "Active" else "Voice",
                                    color = if (voiceActiveNow) Color.White else NourishElectricTeal,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }

                        if (localMessages.isNotEmpty()) {
                            IconButton(
                                onClick = {
                                    localMessages.clear()
                                    errorByMessageId.clear()
                                    retryPromptByMessageId.clear()
                                    latencyByMessageId.clear()
                                    cloudSyncWarning = null
                                    scope.launch {
                                        runCatching {
                                            withContext(NonCancellable) { repository.clearChatMessages() }
                                        }.onFailure { err ->
                                            if (err is CancellationException) throw err
                                            Log.e(TAG, "Failed clearing cloud chat history", err)
                                            cloudSyncWarning = "Unable to clear cloud chat backup right now."
                                        }
                                    }
                                },
                                modifier = Modifier
                                    .size(48.dp)
                                    .clip(CircleShape)
                                    .background(NourishDeep2)
                                    .border(0.75.dp, NourishLine, CircleShape)
                            ) {
                                Icon(imageVector = Icons.Default.DeleteOutline, contentDescription = "Clear Chat", tint = NourishMuted, modifier = Modifier.size(18.dp))
                            }
                        }
                    }
                }
                }

                Spacer(modifier = Modifier.height(10.dp))

                val topScrollModifier = if (isVoicePanelVisible) {
                    Modifier.fillMaxWidth().heightIn(max = topPanelsMaxHeight).verticalScroll(rememberScrollState())
                } else {
                    Modifier.fillMaxWidth()
                }

                Column(modifier = topScrollModifier) {
                    AnimatedVisibility(visible = isVoicePanelVisible) {
                        Column(modifier = Modifier.fillMaxWidth()) {
                            val hasAudioPerm = remember(voiceMode, isVoicePanelVisible, isVapiConnecting) {
                                runCatching {
                                    ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED
                                }.getOrDefault(false)
                            }
                            CoachVoiceHudCard(
                                mode = voiceMode,
                                onSelectMode = { selected ->
                                    if (selected != voiceMode) {
                                        stopLiveVoiceSession(saveTranscripts = true)
                                        voiceManager.stopListening()
                                        voiceManager.interruptSpeaking()
                                        isVapiActive = false
                                        isVapiConnecting = false
                                        vapiRetryCount = 0
                                        vapiShowTurnVoiceFallback = false
                                        voiceMode = selected
                                        voiceErrorMessage = null
                                        vapiErrorMessage = null
                                    }
                                },
                                turnState = turnVoiceState,
                                liveIsConnecting = isVoiceConnecting,
                                liveIsActive = isVoiceActive,
                                liveStatusMessage = voiceStatusMessage,
                                liveErrorMessage = voiceErrorMessage,
                                liveUserTranscript = liveUserTranscript,
                                liveModelTranscript = liveModelTranscript,
                                vapiUserContext = userContext,
                                vapiIsConnecting = isVapiConnecting,
                                vapiIsActive = isVapiActive,
                                vapiStatusMessage = vapiStatusMessage,
                                vapiErrorMessage = vapiErrorMessage,
                                vapiConnectAttemptId = vapiConnectAttemptId,
                                vapiShowTurnVoiceFallback = vapiShowTurnVoiceFallback,
                                hasRecordPermission = hasAudioPerm,
                                onVapiCallStarted = {
                                    isVapiConnecting = false
                                    isVapiActive = true
                                    vapiRetryCount = 0
                                    vapiShowTurnVoiceFallback = false
                                    vapiErrorMessage = null
                                    vapiStatusMessage = "HD live voice active"
                                },
                                onVapiCallEnded = {
                                    isVapiConnecting = false
                                    isVapiActive = false
                                    vapiStatusMessage = "Voice call ended"
                                },
                                onVapiTranscript = { role, text ->
                                    if (role.equals("user", ignoreCase = true)) {
                                        liveUserTranscript = text
                                    } else {
                                        liveModelTranscript = text
                                    }
                                },
                                onVapiError = { msg ->
                                    val cleanMsg = VoiceCoachEventReducer.sanitizeVoiceErrorMessage(msg)
                                    val isPermissionIssue = cleanMsg.contains("permission", ignoreCase = true) ||
                                        cleanMsg.contains("microphone", ignoreCase = true)
                                    if (vapiRetryCount < 1 && !isPermissionIssue) {
                                        vapiRetryCount += 1
                                        isVapiConnecting = false
                                        isVapiActive = false
                                        vapiErrorMessage = null
                                        vapiStatusMessage = "Retrying HD Voice connection..."
                                        scope.launch {
                                            kotlinx.coroutines.delay(900L)
                                            if (voiceMode == CoachVoiceMode.VAPI_WEB && isVoicePanelVisible) {
                                                vapiConnectAttemptId += 1
                                                isVapiConnecting = true
                                            }
                                        }
                                    } else {
                                        isVapiConnecting = false
                                        isVapiActive = false
                                        vapiShowTurnVoiceFallback = true
                                        vapiStatusMessage = "Unable to connect HD Voice"
                                        vapiErrorMessage = "$cleanMsg Try switching to Turn Voice for reliable voice chat."
                                    }
                                },
                                onPrimaryAction = { startSelectedVoiceMode() },
                                onInterruptSpeaking = { voiceManager.interruptSpeaking() },
                                onReplayLast = { voiceManager.replayLastResponse() },
                                onToggleMute = { voiceManager.toggleMute() },
                                onDismiss = {
                                    stopLiveVoiceSession(saveTranscripts = true)
                                    voiceManager.stopListening()
                                    voiceManager.interruptSpeaking()
                                    isVapiActive = false
                                    isVapiConnecting = false
                                    isVoicePanelVisible = false
                                }
                            )
                            Spacer(modifier = Modifier.height(8.dp))
                        }
                    }

                }

                Spacer(modifier = Modifier.height(10.dp))
                HairlineDivider()

                // Open Architectural Conversation Canvas (no heavy outer box)
                LazyColumn(
                    state = listState,
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f)
                        .testTag("coach_chat_list"),
                    contentPadding = PaddingValues(top = 14.dp, bottom = 18.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    item {
                        NutriMessageBubble(
                            content = "Hi! I'm Nutri, your clinical health and nutrition coach. Ask about meals, macros, clinical diets, lab biomarkers, or tap Voice to speak hands-free."
                        )
                    }

                    itemsIndexed(localMessages, key = { _, msg -> msg.id }) { _, msg ->
                        Box {
                            if (msg.role == "user") {
                                UserMessageBubble(content = msg.content)
                            } else {
                                val isLastItem = localMessages.lastOrNull()?.id == msg.id
                                if (msg.content.isBlank() && isStreaming && isLastItem) {
                                    NutriThinkingBubble(statusText = currentStepStatus)
                                } else {
                                    val links = remember(msg.sources) { msg.sources.mapNotNull { GroundingLink.fromMap(it) } }
                                    val errorMsg = errorByMessageId[msg.id]
                                    val retryQuery = retryPromptByMessageId[msg.id]
                                    val latency = latencyByMessageId[msg.id]
                                    NutriMessageBubble(
                                        content = msg.content.ifBlank { errorMsg ?: "No response received." },
                                        groundingLinks = links,
                                        isError = errorMsg != null,
                                        latencyMetrics = latency,
                                        onRetry = if (errorMsg != null && !retryQuery.isNullOrBlank() && !isStreaming) {
                                            { sendUserMessage(retryQuery, false) }
                                        } else null,
                                        onOpenLink = { url ->
                                            runCatching {
                                                context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)))
                                            }.onFailure {
                                                Toast.makeText(context, "Unable to open external link.", Toast.LENGTH_SHORT).show()
                                            }
                                        }
                                    )
                                }
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(6.dp))

                AnimatedVisibility(visible = !cloudSyncWarning.isNullOrBlank()) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(bottom = 6.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(NourishWarmCoral.copy(alpha = 0.14f))
                            .border(0.75.dp, NourishWarmCoral.copy(alpha = 0.45f), RoundedCornerShape(12.dp))
                            .padding(horizontal = 12.dp, vertical = 8.dp)
                            .testTag("coach_cloud_sync_warning"),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = cloudSyncWarning.orEmpty(),
                            color = NourishOat,
                            fontSize = 11.sp,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }

                AnimatedVisibility(
                    visible = !isVoicePanelVisible && !isImeVisible,
                    enter = fadeIn() + expandVertically(),
                    exit = fadeOut() + shrinkVertically()
                ) {
                    Column {
                        LazyRow(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            items(suggestionChips) { suggestion ->
                                Row(
                                    modifier = Modifier
                                        .defaultMinSize(minHeight = 48.dp)
                                        .clip(CircleShape)
                                        .background(NourishDeep2)
                                        .border(0.75.dp, NourishMint.copy(alpha = 0.28f), CircleShape)
                                        .bouncyClickable(enabled = !isStreaming) { sendUserMessage(suggestion, false) }
                                        .padding(horizontal = 14.dp, vertical = 8.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.AutoAwesome,
                                        contentDescription = null,
                                        tint = NourishNeonMint,
                                        modifier = Modifier.size(13.dp)
                                    )
                                    Text(
                                        text = suggestion,
                                        color = NourishOat,
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Medium,
                                        maxLines = 1
                                    )
                                }
                            }
                        }
                        Spacer(modifier = Modifier.height(8.dp))
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth().padding(bottom = 6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    OutlinedTextField(
                        value = inputMessage,
                        onValueChange = { inputMessage = it },
                        placeholder = {
                            Text(
                                "Ask about nutrition, calories, or health...",
                                color = NourishMuted,
                                fontSize = 12.sp,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        },
                        maxLines = 4,
                        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Send),
                        keyboardActions = KeyboardActions(
                            onSend = {
                                if (inputMessage.isNotBlank() && !isStreaming) {
                                    sendUserMessage(inputMessage, false)
                                }
                            }
                        ),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedTextColor = NourishOat,
                            unfocusedTextColor = NourishOat,
                            cursorColor = NourishElectricTeal,
                            focusedBorderColor = NourishElectricTeal,
                            unfocusedBorderColor = NourishLine,
                            focusedContainerColor = NourishCard,
                            unfocusedContainerColor = NourishDeep2
                        ),
                        shape = RoundedCornerShape(26.dp),
                        modifier = Modifier.weight(1f).testTag("coach_input_field")
                    )

                    Spacer(modifier = Modifier.width(8.dp))

                    val voiceActiveNow = isVoiceActive || isVoiceConnecting ||
                        turnVoiceState.phase == VoicePhase.LISTENING || turnVoiceState.phase == VoicePhase.SPEAKING
                    Box(
                        modifier = Modifier
                            .size(48.dp)
                            .clip(CircleShape)
                            .background(if (voiceActiveNow) NourishWarmCoral else NourishCard)
                            .border(
                                width = 0.75.dp,
                                color = if (voiceActiveNow) NourishWarmCoral else NourishElectricTeal.copy(alpha = 0.50f),
                                shape = CircleShape
                            )
                            .bouncyClickable { onVoiceButtonClicked() }
                            .testTag("coach_voice_button"),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = if (voiceActiveNow) Icons.Default.CallEnd else Icons.Default.Mic,
                            contentDescription = if (voiceActiveNow) "Stop Voice Chat" else "Voice Conversation with Nutri",
                            tint = if (voiceActiveNow) Color.White else NourishElectricTeal,
                            modifier = Modifier.size(20.dp)
                        )
                    }

                    Spacer(modifier = Modifier.width(8.dp))

                    val sendEnabled = inputMessage.isNotBlank() && !isStreaming
                    Box(
                        modifier = Modifier
                            .size(48.dp)
                            .clip(CircleShape)
                            .background(
                                if (sendEnabled) Brush.linearGradient(listOf(NourishMint, NourishNeonMint))
                                else Brush.linearGradient(listOf(NourishCard, NourishCard))
                            )
                            .border(
                                width = 0.75.dp,
                                color = if (sendEnabled) NourishNeonMint else NourishLine,
                                shape = CircleShape
                            )
                            .bouncyClickable(enabled = sendEnabled) { sendUserMessage(inputMessage, false) }
                            .testTag("coach_send_button"),
                        contentAlignment = Alignment.Center
                    ) {
                        if (isStreaming) {
                            CircularProgressIndicator(modifier = Modifier.size(20.dp), color = NourishNeonMint, strokeWidth = 2.dp)
                        } else {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.Send,
                                contentDescription = "Send",
                                tint = if (sendEnabled) NourishDarkText else NourishMuted,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun NutriThinkingBubble(statusText: String = "Streaming Nutri AI response...") {
    val infiniteTransition = rememberInfiniteTransition(label = "dots")
    val dot1Alpha by infiniteTransition.animateFloat(
        initialValue = 0.2f, targetValue = 1f,
        animationSpec = infiniteRepeatable(animation = tween(600), repeatMode = RepeatMode.Reverse), label = "d1"
    )
    val dot2Alpha by infiniteTransition.animateFloat(
        initialValue = 0.2f, targetValue = 1f,
        animationSpec = infiniteRepeatable(animation = tween(600, delayMillis = 200), repeatMode = RepeatMode.Reverse), label = "d2"
    )
    val dot3Alpha by infiniteTransition.animateFloat(
        initialValue = 0.2f, targetValue = 1f,
        animationSpec = infiniteRepeatable(animation = tween(600, delayMillis = 400), repeatMode = RepeatMode.Reverse), label = "d3"
    )

    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.Start, verticalAlignment = Alignment.CenterVertically) {
        Box(
            modifier = Modifier.size(30.dp).clip(CircleShape).background(NourishCard).border(0.75.dp, NourishNeonMint.copy(alpha = 0.45f), CircleShape),
            contentAlignment = Alignment.Center
        ) {
            Image(painter = painterResource(id = R.drawable.img_nutri_robot_chef), contentDescription = null, modifier = Modifier.fillMaxSize(), contentScale = ContentScale.Crop)
        }
        Spacer(modifier = Modifier.width(8.dp))
        Box(
            modifier = Modifier
                .clip(RoundedCornerShape(18.dp))
                .background(NourishCard)
                .border(0.75.dp, NourishNeonMint.copy(alpha = 0.30f), RoundedCornerShape(18.dp))
                .padding(horizontal = 14.dp, vertical = 10.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(text = statusText, color = NourishMint, fontSize = 11.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(1f, fill = false))
                Spacer(modifier = Modifier.width(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    Box(modifier = Modifier.size(6.dp).clip(CircleShape).background(NourishNeonMint.copy(alpha = dot1Alpha)))
                    Box(modifier = Modifier.size(6.dp).clip(CircleShape).background(NourishNeonMint.copy(alpha = dot2Alpha)))
                    Box(modifier = Modifier.size(6.dp).clip(CircleShape).background(NourishNeonMint.copy(alpha = dot3Alpha)))
                }
            }
        }
    }
}

@Composable
fun NutriMessageBubble(
    content: String,
    groundingLinks: List<GroundingLink> = emptyList(),
    isError: Boolean = false,
    latencyMetrics: ChatLatencyMetrics? = null,
    onRetry: (() -> Unit)? = null,
    onOpenLink: (String) -> Unit = {}
) {
    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.Start) {
        Box(
            modifier = Modifier.size(30.dp).clip(CircleShape).background(NourishCard).border(0.75.dp, NourishNeonMint.copy(alpha = 0.4f), CircleShape),
            contentAlignment = Alignment.Center
        ) {
            Image(painter = painterResource(id = R.drawable.img_nutri_robot_chef), contentDescription = null, modifier = Modifier.fillMaxSize(), contentScale = ContentScale.Crop)
        }
        Spacer(modifier = Modifier.width(10.dp))
        Box(
            modifier = Modifier
                .fillMaxWidth(0.92f)
                .clip(RoundedCornerShape(topStart = 4.dp, topEnd = 20.dp, bottomStart = 20.dp, bottomEnd = 20.dp))
                .background(NourishCard.copy(alpha = 0.92f))
                .border(
                    width = 0.75.dp,
                    color = if (isError) NourishWarmCoral.copy(alpha = 0.55f) else NourishLine,
                    shape = RoundedCornerShape(topStart = 4.dp, topEnd = 20.dp, bottomStart = 20.dp, bottomEnd = 20.dp)
                )
                .padding(15.dp)
        ) {
            Column(modifier = Modifier.fillMaxWidth()) {
                Text(
                    text = content,
                    color = if (isError) Color(0xFFFCA5A5) else NourishOat,
                    fontSize = 14.sp,
                    lineHeight = 22.sp
                )

                val clipboardManager = LocalClipboardManager.current
                val context = LocalContext.current
                var copied by remember(content) { mutableStateOf(false) }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (latencyMetrics?.ttftMs != null) {
                        val timing = buildString {
                            append("TTFT ${latencyMetrics.ttftMs}ms")
                            latencyMetrics.totalMs?.let { append(" · Total ${it}ms") }
                        }
                        Text(
                            text = timing,
                            color = NourishMuted,
                            style = NourishMonoMetric.copy(fontSize = 10.sp),
                            modifier = Modifier.testTag("coach_latency_badge")
                        )
                    } else {
                        Spacer(modifier = Modifier.width(1.dp))
                    }

                    if (!isError && content.isNotBlank()) {
                        IconButton(
                            onClick = {
                                clipboardManager.setText(AnnotatedString(content))
                                copied = true
                                Toast.makeText(context, "Copied response", Toast.LENGTH_SHORT).show()
                            },
                            modifier = Modifier.size(48.dp)
                        ) {
                            Icon(
                                imageVector = if (copied) Icons.Default.Check else Icons.Default.ContentCopy,
                                contentDescription = "Copy response",
                                tint = if (copied) NourishNeonMint else NourishMuted,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }
                }

                if (onRetry != null) {
                    Spacer(modifier = Modifier.height(10.dp))
                    val retryInteraction = remember { MutableInteractionSource() }
                    Button(
                        onClick = onRetry,
                        interactionSource = retryInteraction,
                        shape = CircleShape,
                        colors = ButtonDefaults.buttonColors(containerColor = NourishNeonMint, contentColor = NourishDarkText),
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .pressScale(retryInteraction)
                            .testTag("coach_retry_button")
                    ) {
                        Icon(imageVector = Icons.Default.Refresh, contentDescription = null, modifier = Modifier.size(14.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Retry", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                    }
                }

                if (groundingLinks.isNotEmpty()) {
                    Spacer(modifier = Modifier.height(12.dp))
                    HairlineDivider()
                    Spacer(modifier = Modifier.height(10.dp))
                    Text(
                        text = "GOOGLE HEALTH & YOUTUBE SOURCES",
                        color = NourishNeonMint,
                        style = NourishEditorialEyebrow,
                        fontSize = 9.sp,
                        modifier = Modifier.testTag("grounding_sources_header")
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    groundingLinks.forEachIndexed { idx, link ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 3.dp)
                                .defaultMinSize(minHeight = 48.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(NourishDeep.copy(alpha = 0.85f))
                                .border(
                                    width = 0.75.dp,
                                    color = if (link.isYoutube) Color(0xFFFF4B4B).copy(alpha = 0.35f) else NourishLine,
                                    shape = RoundedCornerShape(12.dp)
                                )
                                .bouncyClickable { onOpenLink(link.uri) }
                                .padding(horizontal = 10.dp, vertical = 8.dp)
                                .testTag("grounding_link_$idx"),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = if (link.isYoutube) Icons.Default.PlayCircleFilled else Icons.Default.Public,
                                contentDescription = if (link.isYoutube) "YouTube Health Video" else "Health Website",
                                tint = if (link.isYoutube) Color(0xFFFF4B4B) else NourishNeonMint,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(text = link.title, color = NourishOat, fontSize = 11.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                Text(text = link.domain.ifBlank { if (link.isYoutube) "YouTube" else "Verified Health Source" }, color = NourishMuted, fontSize = 9.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            }
                            Spacer(modifier = Modifier.width(6.dp))
                            Icon(imageVector = Icons.AutoMirrored.Filled.OpenInNew, contentDescription = "Open link", tint = NourishMuted, modifier = Modifier.size(15.dp))
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun UserMessageBubble(content: String) {
    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
        Box(
            modifier = Modifier
                .fillMaxWidth(0.84f)
                .clip(RoundedCornerShape(topStart = 20.dp, topEnd = 4.dp, bottomStart = 20.dp, bottomEnd = 20.dp))
                .background(Brush.linearGradient(listOf(NourishForestSlab, NourishForest)))
                .border(0.75.dp, NourishNeonMint.copy(alpha = 0.38f), RoundedCornerShape(topStart = 20.dp, topEnd = 4.dp, bottomStart = 20.dp, bottomEnd = 20.dp))
                .padding(14.dp)
        ) {
            Text(text = content, color = NourishOat, fontSize = 14.sp, fontWeight = FontWeight.Medium, lineHeight = 20.sp)
        }
    }
}

@Composable
private fun CoachLiveStatusDot(isActive: Boolean) {
    val reducedMotion = rememberReducedMotionEnabled()
    val alpha = if (isActive && !reducedMotion) {
        val infiniteTransition = rememberInfiniteTransition(label = "coach_live_dot")
        val anim by infiniteTransition.animateFloat(
            initialValue = 0.35f,
            targetValue = 1.0f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 900, easing = FastOutSlowInEasing),
                repeatMode = RepeatMode.Reverse
            ),
            label = "dot_alpha"
        )
        anim
    } else {
        0.75f
    }
    Box(
        modifier = Modifier
            .size(6.dp)
            .clip(CircleShape)
            .background(NourishNeonMint.copy(alpha = alpha))
    )
}

