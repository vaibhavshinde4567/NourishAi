package com.example.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.VolumeOff
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.Replay
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.theme.NourishCard
import com.example.ui.theme.NourishDarkText
import com.example.ui.theme.NourishDeep
import com.example.ui.theme.NourishDeep2
import com.example.ui.theme.NourishEditorialEyebrow
import com.example.ui.theme.NourishElectricTeal
import com.example.ui.theme.NourishForestSlab
import com.example.ui.theme.NourishLine
import com.example.ui.theme.NourishMint
import com.example.ui.theme.NourishMuted
import com.example.ui.theme.NourishNeonMint
import com.example.ui.theme.NourishOat
import com.example.ui.theme.NourishViolet
import com.example.ui.theme.NourishWarmCoral
import com.example.util.VoicePhase
import com.example.util.VoiceSessionState

enum class CoachVoiceMode {
    TURN_BASED_TTS,
    LIVE_WEBSOCKET,
    VAPI_WEB
}

@Composable
fun CoachVoiceHudCard(
    mode: CoachVoiceMode,
    onSelectMode: (CoachVoiceMode) -> Unit,
    turnState: VoiceSessionState,
    liveIsConnecting: Boolean,
    liveIsActive: Boolean,
    liveStatusMessage: String,
    liveErrorMessage: String?,
    liveUserTranscript: String,
    liveModelTranscript: String,
    vapiUserContext: String = "",
    vapiIsConnecting: Boolean = false,
    vapiIsActive: Boolean = false,
    vapiStatusMessage: String = "Tap Connect to start HD Voice",
    vapiErrorMessage: String? = null,
    vapiConnectAttemptId: Int = 0,
    vapiShowTurnVoiceFallback: Boolean = false,
    hasRecordPermission: Boolean = false,
    onVapiCallStarted: () -> Unit = {},
    onVapiCallEnded: () -> Unit = {},
    onVapiTranscript: (String, String) -> Unit = { _, _ -> },
    onVapiError: (String) -> Unit = {},
    onPrimaryAction: () -> Unit,
    onInterruptSpeaking: () -> Unit,
    onReplayLast: () -> Unit,
    onToggleMute: () -> Unit,
    onDismiss: () -> Unit
) {
    val isLiveMode = mode == CoachVoiceMode.LIVE_WEBSOCKET
    val isVapiMode = mode == CoachVoiceMode.VAPI_WEB
    val isBusyOrActive = when (mode) {
        CoachVoiceMode.LIVE_WEBSOCKET -> liveIsActive || liveIsConnecting
        CoachVoiceMode.VAPI_WEB -> vapiIsActive || vapiIsConnecting
        CoachVoiceMode.TURN_BASED_TTS -> turnState.phase == VoicePhase.LISTENING ||
            turnState.phase == VoicePhase.PROCESSING ||
            turnState.phase == VoicePhase.SPEAKING
    }
    val activeError = when (mode) {
        CoachVoiceMode.LIVE_WEBSOCKET -> liveErrorMessage
        CoachVoiceMode.VAPI_WEB -> vapiErrorMessage
        CoachVoiceMode.TURN_BASED_TTS -> turnState.errorMessage
    }
    val statusText = when (mode) {
        CoachVoiceMode.LIVE_WEBSOCKET -> liveStatusMessage
        CoachVoiceMode.VAPI_WEB -> vapiStatusMessage
        CoachVoiceMode.TURN_BASED_TTS -> turnState.statusMessage
    }
    val userTranscript = if (isLiveMode || isVapiMode) {
        liveUserTranscript
    } else {
        turnState.partialTranscript.ifBlank { turnState.finalTranscript }
    }
    val modelTranscript = if (isLiveMode || isVapiMode) liveModelTranscript else turnState.lastSpokenResponse

    val infiniteTransition = rememberInfiniteTransition(label = "voice_pulse")
    val pulseScale by infiniteTransition.animateFloat(
        initialValue = 0.95f,
        targetValue = 1.08f,
        animationSpec = infiniteRepeatable(animation = tween(900), repeatMode = RepeatMode.Reverse),
        label = "pulse"
    )

    val borderBrush = if (activeError != null) {
        Brush.linearGradient(listOf(NourishWarmCoral.copy(alpha = 0.55f), NourishWarmCoral.copy(alpha = 0.25f)))
    } else {
        Brush.linearGradient(listOf(NourishElectricTeal.copy(alpha = 0.42f), NourishViolet.copy(alpha = 0.30f), NourishLine))
    }

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("live_voice_card")
            .clip(RoundedCornerShape(22.dp))
            .background(
                Brush.verticalGradient(
                    listOf(NourishCard, NourishDeep2)
                )
            )
            .border(0.75.dp, borderBrush, RoundedCornerShape(22.dp))
            .padding(14.dp)
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            // Segmented studio mode selector bar
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .background(NourishDeep)
                    .border(0.75.dp, NourishLine, RoundedCornerShape(14.dp))
                    .padding(3.dp),
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                VoiceModePill(
                    label = "Turn Voice",
                    selected = mode == CoachVoiceMode.TURN_BASED_TTS,
                    onClick = { onSelectMode(CoachVoiceMode.TURN_BASED_TTS) },
                    modifier = Modifier.weight(1f).testTag("voice_mode_turn")
                )
                VoiceModePill(
                    label = "Live Stream",
                    selected = isLiveMode,
                    onClick = { onSelectMode(CoachVoiceMode.LIVE_WEBSOCKET) },
                    modifier = Modifier.weight(1f).testTag("voice_mode_live")
                )
                VoiceModePill(
                    label = "HD Voice",
                    selected = isVapiMode,
                    onClick = { onSelectMode(CoachVoiceMode.VAPI_WEB) },
                    modifier = Modifier.weight(1f).testTag("voice_mode_vapi")
                )
            }

            Spacer(modifier = Modifier.height(12.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                    Box(
                        modifier = Modifier
                            .size(40.dp)
                            .scale(if (isBusyOrActive) pulseScale else 1f)
                            .clip(CircleShape)
                            .background(
                                if (activeError != null) NourishWarmCoral.copy(alpha = 0.16f)
                                else NourishForestSlab
                            )
                            .border(
                                0.75.dp,
                                if (activeError != null) NourishWarmCoral.copy(alpha = 0.7f) else NourishNeonMint.copy(alpha = 0.55f),
                                CircleShape
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        val isConnectingNow = liveIsConnecting || vapiIsConnecting || (!isLiveMode && !isVapiMode && turnState.phase == VoicePhase.PROCESSING)
                        if (isBusyOrActive || isConnectingNow) {
                            InteractiveVoiceWaveform(
                                isActive = isBusyOrActive && !isConnectingNow,
                                isConnecting = isConnectingNow,
                                accentColor = if (activeError != null) NourishWarmCoral else NourishNeonMint,
                                secondaryColor = NourishElectricTeal,
                                barCount = 5,
                                modifier = Modifier.size(width = 24.dp, height = 18.dp)
                            )
                        } else {
                            Icon(
                                imageVector = Icons.Default.GraphicEq,
                                contentDescription = "Voice Status",
                                tint = if (activeError != null) NourishWarmCoral else NourishNeonMint,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }

                    Spacer(modifier = Modifier.width(10.dp))

                    Column {
                        Text(
                            text = when (mode) {
                                CoachVoiceMode.LIVE_WEBSOCKET -> "NUTRI LIVE STREAM VOICE"
                                CoachVoiceMode.VAPI_WEB -> "NUTRI HD VOICE"
                                CoachVoiceMode.TURN_BASED_TTS -> "NUTRI CONVERSATIONAL VOICE"
                            },
                            color = NourishElectricTeal,
                            style = NourishEditorialEyebrow,
                            fontSize = 9.sp
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = statusText,
                            color = NourishOat,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Medium,
                            modifier = Modifier.testTag("live_voice_status")
                        )
                    }
                }

                Spacer(modifier = Modifier.width(8.dp))

                Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                    val primaryLabel = when {
                        isLiveMode && (liveIsActive || liveIsConnecting) -> "End"
                        isLiveMode -> "Connect"
                        isVapiMode && (vapiIsActive || vapiIsConnecting) -> "End"
                        isVapiMode -> "Connect"
                        turnState.phase == VoicePhase.LISTENING -> "Stop"
                        turnState.phase == VoicePhase.SPEAKING -> "Mic"
                        turnState.phase == VoicePhase.ERROR -> "Retry"
                        else -> "Speak"
                    }
                    Box(
                        modifier = Modifier
                            .defaultMinSize(minWidth = 64.dp, minHeight = 48.dp)
                            .clip(CircleShape)
                            .background(
                                if (isBusyOrActive && primaryLabel in listOf("End", "Stop")) NourishWarmCoral
                                else NourishNeonMint
                            )
                            .clickable { onPrimaryAction() }
                            .padding(horizontal = 16.dp, vertical = 10.dp)
                            .testTag("stop_voice_button"),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = primaryLabel,
                            color = if (isBusyOrActive && primaryLabel in listOf("End", "Stop")) Color.White else NourishDarkText,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }

                    if ((!isLiveMode && !isVapiMode) || !isBusyOrActive) {
                        TextButton(
                            onClick = onDismiss,
                            modifier = Modifier.defaultMinSize(minHeight = 48.dp)
                        ) {
                            Text("Close", color = NourishMuted, fontSize = 11.sp)
                        }
                    }
                }
            }

            if (mode == CoachVoiceMode.TURN_BASED_TTS) {
                Spacer(modifier = Modifier.height(10.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    SmallVoiceControlChip(
                        icon = Icons.Default.Stop,
                        label = "Interrupt",
                        enabled = turnState.phase == VoicePhase.SPEAKING,
                        onClick = onInterruptSpeaking
                    )
                    SmallVoiceControlChip(
                        icon = Icons.Default.Replay,
                        label = "Replay",
                        enabled = turnState.lastSpokenResponse.isNotBlank(),
                        onClick = onReplayLast
                    )
                    SmallVoiceControlChip(
                        icon = if (turnState.isMuted) Icons.AutoMirrored.Filled.VolumeOff else Icons.AutoMirrored.Filled.VolumeUp,
                        label = if (turnState.isMuted) "Muted" else "Sound On",
                        enabled = true,
                        onClick = onToggleMute
                    )
                }
            } else if (isVapiMode) {
                Spacer(modifier = Modifier.height(10.dp))
                VapiWebVoicePanel(
                    userContextSummary = vapiUserContext,
                    isConnecting = vapiIsConnecting,
                    isActive = vapiIsActive,
                    statusMessage = vapiStatusMessage,
                    errorMessage = vapiErrorMessage,
                    hasRecordPermission = hasRecordPermission,
                    connectAttemptId = vapiConnectAttemptId,
                    showTurnVoiceFallback = vapiShowTurnVoiceFallback,
                    onSwitchToTurnVoice = { onSelectMode(CoachVoiceMode.TURN_BASED_TTS) },
                    onCallStarted = onVapiCallStarted,
                    onCallEnded = onVapiCallEnded,
                    onTranscript = onVapiTranscript,
                    onError = onVapiError
                )
            }

            if (activeError != null && !isVapiMode) {
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = activeError,
                    color = Color(0xFFFCA5A5),
                    fontSize = 11.sp,
                    lineHeight = 16.sp,
                    modifier = Modifier.testTag("live_voice_error")
                )
            }

            if (userTranscript.isNotBlank() || modelTranscript.isNotBlank()) {
                Spacer(modifier = Modifier.height(10.dp))
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .background(NourishDeep.copy(alpha = 0.7f))
                        .border(0.75.dp, NourishLine, RoundedCornerShape(14.dp))
                        .padding(10.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    if (userTranscript.isNotBlank()) {
                        Text(
                            text = "You: $userTranscript",
                            color = NourishMint,
                            fontSize = 11.sp,
                            lineHeight = 16.sp,
                            modifier = Modifier.testTag("live_voice_user_transcript")
                        )
                    }
                    if (modelTranscript.isNotBlank()) {
                        Text(
                            text = "Nutri: ${modelTranscript.take(220)}${if (modelTranscript.length > 220) "..." else ""}",
                            color = NourishOat,
                            fontSize = 12.sp,
                            lineHeight = 17.sp,
                            modifier = Modifier.testTag("live_voice_model_transcript")
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun VoiceModePill(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val borderColor by animateColorAsState(
        targetValue = if (selected) NourishElectricTeal.copy(alpha = 0.65f) else Color.Transparent,
        animationSpec = tween(220),
        label = "voice_mode_border"
    )
    val textColor by animateColorAsState(
        targetValue = if (selected) NourishOat else NourishMuted,
        animationSpec = tween(220),
        label = "voice_mode_text"
    )
    Box(
        modifier = modifier
            .heightIn(min = 48.dp)
            .clip(RoundedCornerShape(11.dp))
            .background(
                if (selected) Brush.horizontalGradient(listOf(NourishElectricTeal.copy(alpha = 0.20f), NourishViolet.copy(alpha = 0.20f)))
                else Brush.linearGradient(listOf(Color.Transparent, Color.Transparent))
            )
            .border(
                width = 0.75.dp,
                color = borderColor,
                shape = RoundedCornerShape(11.dp)
            )
            .clickable { onClick() }
            .padding(vertical = 7.dp, horizontal = 6.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = label,
            color = textColor,
            fontSize = 11.sp,
            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
            maxLines = 1
        )
    }
}

@Composable
private fun SmallVoiceControlChip(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    enabled: Boolean,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .heightIn(min = 48.dp)
            .clip(CircleShape)
            .background(if (enabled) NourishDeep else NourishDeep.copy(alpha = 0.45f))
            .border(0.75.dp, if (enabled) NourishElectricTeal.copy(alpha = 0.35f) else NourishLine, CircleShape)
            .clickable(enabled = enabled) { onClick() }
            .padding(horizontal = 12.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            imageVector = icon,
            contentDescription = label,
            tint = if (enabled) NourishOat else NourishMuted,
            modifier = Modifier.size(14.dp)
        )
        Spacer(modifier = Modifier.width(5.dp))
        Text(
            text = label,
            color = if (enabled) NourishOat else NourishMuted,
            fontSize = 11.sp,
            fontWeight = FontWeight.SemiBold,
            maxLines = 1
        )
    }
}
