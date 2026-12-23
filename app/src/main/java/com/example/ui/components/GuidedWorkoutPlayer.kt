package com.example.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.VolumeOff
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.SkipNext
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.ExerciseItem
import com.example.data.model.WorkoutDifficulty
import com.example.data.model.WorkoutRoutine
import com.example.data.model.YogaPose
import com.example.data.model.YogaSequence
import com.example.ui.theme.NourishCard
import com.example.ui.theme.NourishDarkText
import com.example.ui.theme.NourishDeep
import com.example.ui.theme.NourishDeep2
import com.example.ui.theme.NourishEditorialEyebrow
import com.example.ui.theme.NourishElectricTeal
import com.example.ui.theme.NourishForestSlab
import com.example.ui.theme.NourishGold
import com.example.ui.theme.NourishLine
import com.example.ui.theme.NourishMint
import com.example.ui.theme.NourishMonoMetric
import com.example.ui.theme.NourishMuted
import com.example.ui.theme.NourishNeonMint
import com.example.ui.theme.NourishOat
import com.example.ui.theme.NourishPapaya
import com.example.util.AudioCoachFrequency
import com.example.util.WorkoutAudioCoach
import kotlinx.coroutines.delay
import java.util.Locale

sealed interface ActiveGuidedSession {
    data class Workout(val routine: WorkoutRoutine) : ActiveGuidedSession
    data class Yoga(val sequence: YogaSequence) : ActiveGuidedSession
}

private enum class SessionPhase { READY, COUNTDOWN, ACTIVE, REST, COMPLETED }

data class GuidedSessionSummary(
    val title: String,
    val category: String,
    val difficulty: String,
    val durationSeconds: Long,
    val completedExercises: Int,
    val totalExercises: Int,
    val estimatedCaloriesKcal: Int,
    val notes: String
)

private data class GuidedStepSpec(
    val title: String,
    val subtitle: String,
    val durationSec: Int,
    val restSec: Int,
    val instructions: String,
    val breathingOrRepsCue: String,
    val alignmentOrFormCue: String,
    val modification: String?,
    val safetyPrecaution: String,
    val metValue: Double,
    val isYoga: Boolean
)

private fun ActiveGuidedSession.toSpecs(): List<GuidedStepSpec> = when (this) {
    is ActiveGuidedSession.Workout -> routine.exercises.map { ex: ExerciseItem ->
        GuidedStepSpec(
            title = ex.name,
            subtitle = "${ex.targetMuscles} • ${ex.equipment}",
            durationSec = ex.durationSec,
            restSec = ex.restSec,
            instructions = ex.instructions,
            breathingOrRepsCue = "Target: ${ex.repsHint}",
            alignmentOrFormCue = ex.targetMuscles,
            modification = null,
            safetyPrecaution = ex.safetyGuidance,
            metValue = ex.metValue,
            isYoga = false
        )
    }
    is ActiveGuidedSession.Yoga -> sequence.poses.map { pose: YogaPose ->
        GuidedStepSpec(
            title = "${pose.englishName} (${pose.sanskritName})",
            subtitle = "${pose.category} • ${pose.difficulty.label}",
            durationSec = pose.durationSec,
            restSec = pose.restSec,
            instructions = pose.steps.joinToString(" "),
            breathingOrRepsCue = pose.breathingCue,
            alignmentOrFormCue = pose.alignmentCue,
            modification = pose.beginnerModification,
            safetyPrecaution = pose.precautions,
            metValue = pose.metValue,
            isYoga = true
        )
    }
}

@Composable
fun GuidedWorkoutPlayerCard(
    session: ActiveGuidedSession,
    audioCoach: WorkoutAudioCoach,
    userWeightKg: Double,
    onDismiss: () -> Unit,
    onFinishSession: (GuidedSessionSummary) -> Unit
) {
    val specs = remember(session) { session.toSpecs() }
    val sessionTitle = when (session) {
        is ActiveGuidedSession.Workout -> session.routine.title
        is ActiveGuidedSession.Yoga -> session.sequence.title
    }
    val sessionCategory = when (session) {
        is ActiveGuidedSession.Workout -> session.routine.category
        is ActiveGuidedSession.Yoga -> "Yoga • ${session.sequence.category}"
    }
    val sessionDifficulty: WorkoutDifficulty = when (session) {
        is ActiveGuidedSession.Workout -> session.routine.difficulty
        is ActiveGuidedSession.Yoga -> session.sequence.difficulty
    }

    var currentIndex by remember(session) { mutableIntStateOf(0) }
    var phase by remember(session) { mutableStateOf(SessionPhase.READY) }
    var secondsRemaining by remember(session) { mutableIntStateOf(specs.firstOrNull()?.durationSec ?: 30) }
    var isPaused by remember(session) { mutableStateOf(false) }
    var totalElapsedSeconds by remember(session) { mutableLongStateOf(0L) }
    var completedSteps by remember(session) { mutableIntStateOf(0) }
    var showAudioControls by remember(session) { mutableStateOf(false) }

    val audioState by audioCoach.state.collectAsState()
    val currentSpec = specs.getOrNull(currentIndex) ?: return

    LaunchedEffect(session) {
        audioCoach.speakTransition(
            "Welcome to $sessionTitle. Tap Start when ready. Move safely and stop if you feel pain or dizziness."
        )
    }

    LaunchedEffect(phase, currentIndex, isPaused) {
        if (isPaused || phase == SessionPhase.READY || phase == SessionPhase.COMPLETED) return@LaunchedEffect

        while (secondsRemaining > 0 && !isPaused) {
            delay(1000L)
            secondsRemaining -= 1
            if (phase == SessionPhase.ACTIVE || phase == SessionPhase.REST) {
                totalElapsedSeconds += 1L
            }
            if (phase == SessionPhase.ACTIVE && secondsRemaining == (currentSpec.durationSec / 2)) {
                audioCoach.speakFormOrBreathCue(
                    if (currentSpec.isYoga) currentSpec.breathingOrRepsCue else currentSpec.safetyPrecaution
                )
            }
        }

        if (!isPaused && secondsRemaining <= 0) {
            when (phase) {
                SessionPhase.COUNTDOWN -> {
                    phase = SessionPhase.ACTIVE
                    secondsRemaining = currentSpec.durationSec
                    audioCoach.speakTransition("Begin ${currentSpec.title} for ${currentSpec.durationSec} seconds. ${currentSpec.alignmentOrFormCue}")
                }
                SessionPhase.ACTIVE -> {
                    completedSteps = (completedSteps + 1).coerceAtMost(specs.size)
                    if (currentIndex + 1 < specs.size) {
                        phase = SessionPhase.REST
                        secondsRemaining = currentSpec.restSec
                        val nextName = specs[currentIndex + 1].title
                        audioCoach.speakTransition("Great work. Rest ${currentSpec.restSec} seconds. Next up: $nextName.")
                    } else {
                        phase = SessionPhase.COMPLETED
                        audioCoach.speakTransition("Session complete! Well done. Remember to hydrate.")
                    }
                }
                SessionPhase.REST -> {
                    currentIndex += 1
                    phase = SessionPhase.ACTIVE
                    val nextSpec = specs[currentIndex]
                    secondsRemaining = nextSpec.durationSec
                    audioCoach.speakTransition("Next: ${nextSpec.title}. ${nextSpec.alignmentOrFormCue}")
                }
                else -> Unit
            }
        }
    }

    val estimatedCaloriesBurned = remember(totalElapsedSeconds, currentIndex, specs, userWeightKg) {
        val avgMet = specs.take((completedSteps + 1).coerceAtMost(specs.size)).map { it.metValue }.average().takeIf { !it.isNaN() } ?: 3.0
        (avgMet * userWeightKg * (totalElapsedSeconds / 3600.0)).toInt().coerceAtLeast(if (completedSteps > 0) 5 else 0)
    }

    fun startOrRestart(fromBeginning: Boolean) {
        if (fromBeginning) {
            currentIndex = 0
            totalElapsedSeconds = 0L
            completedSteps = 0
        }
        isPaused = false
        phase = SessionPhase.COUNTDOWN
        secondsRemaining = 3
        audioCoach.setPaused(false)
        audioCoach.speakTransition("Starting in 3, 2, 1. Get ready for ${specs[currentIndex].title}.")
    }

    fun finishAndSave() {
        audioCoach.stopSpeaking()
        onFinishSession(
            GuidedSessionSummary(
                title = sessionTitle,
                category = sessionCategory,
                difficulty = sessionDifficulty.label,
                durationSeconds = totalElapsedSeconds.coerceAtLeast(if (completedSteps > 0) 15L else 0L),
                completedExercises = completedSteps,
                totalExercises = specs.size,
                estimatedCaloriesKcal = estimatedCaloriesBurned,
                notes = if (completedSteps >= specs.size) "Full sequence completed" else "Partial session ($completedSteps/${specs.size} completed)"
            )
        )
    }

    TonalBentoTile(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp)
            .testTag("guided_player_card"),
        surfaceColor = NourishForestSlab,
        borderColor = NourishNeonMint.copy(alpha = 0.35f),
        cornerRadius = 22.dp,
        contentPadding = PaddingValues(18.dp)
    ) {
        Column {
            // Header Row
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "${sessionCategory.uppercase()} • ${sessionDifficulty.label.uppercase()}",
                        color = NourishNeonMint,
                        style = NourishEditorialEyebrow
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(sessionTitle, color = NourishOat, fontSize = 17.sp, fontWeight = FontWeight.Bold)
                    Text(
                        text = "Completed $completedSteps of ${specs.size} • Est. ~$estimatedCaloriesBurned kcal",
                        color = NourishMuted,
                        style = NourishMonoMetric.copy(fontSize = 11.sp)
                    )
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(
                        onClick = { audioCoach.toggleMute() },
                        modifier = Modifier.size(48.dp)
                    ) {
                        Icon(
                            imageVector = if (audioState.isMuted || !audioState.voiceEnabled) {
                                Icons.AutoMirrored.Filled.VolumeOff
                            } else {
                                Icons.AutoMirrored.Filled.VolumeUp
                            },
                            contentDescription = if (audioState.isMuted) "Unmute Coach" else "Mute Coach",
                            tint = if (audioState.isMuted || !audioState.voiceEnabled) NourishMuted else NourishNeonMint
                        )
                    }
                    IconButton(
                        onClick = {
                            audioCoach.stopSpeaking()
                            onDismiss()
                        },
                        modifier = Modifier.size(48.dp)
                    ) {
                        Icon(imageVector = Icons.Default.Close, contentDescription = "Close Player", tint = NourishMuted)
                    }
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            // Session Overall Progress
            val overallProgress = ((completedSteps.toFloat()) / specs.size.coerceAtLeast(1)).coerceIn(0f, 1f)
            LinearProgressIndicator(
                progress = { overallProgress },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(6.dp)
                    .clip(RoundedCornerShape(99.dp)),
                color = NourishNeonMint,
                trackColor = NourishDeep,
                strokeCap = StrokeCap.Round
            )

            Spacer(modifier = Modifier.height(12.dp))

            // Step Timer & Details Ledger
            HairlineLedgerContainer(
                backgroundColor = NourishDeep2.copy(alpha = 0.9f),
                cornerRadius = 16.dp
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = when (phase) {
                                SessionPhase.READY -> "READY • STEP ${currentIndex + 1}/${specs.size}"
                                SessionPhase.COUNTDOWN -> "GET READY"
                                SessionPhase.ACTIVE -> if (currentSpec.isYoga) "HOLD & BREATHE" else "ACTIVE EXERCISE"
                                SessionPhase.REST -> "REST & RECOVER"
                                SessionPhase.COMPLETED -> "SESSION COMPLETE"
                            },
                            color = when (phase) {
                                SessionPhase.REST -> NourishGold
                                SessionPhase.COMPLETED -> NourishNeonMint
                                else -> NourishMint
                            },
                            style = NourishEditorialEyebrow
                        )
                        Text(
                            text = String.format(Locale.getDefault(), "%02d:%02d", secondsRemaining / 60, secondsRemaining % 60),
                            color = NourishOat,
                            style = NourishMonoMetric.copy(fontSize = 26.sp, fontWeight = FontWeight.Bold),
                            modifier = Modifier.testTag("guided_timer_text")
                        )
                    }

                    HairlineDivider()

                    if (phase == SessionPhase.COMPLETED) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(imageVector = Icons.Default.CheckCircle, contentDescription = null, tint = NourishNeonMint)
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = "Completed $completedSteps/${specs.size} steps in ${totalElapsedSeconds}s. Save this workout to your history!",
                                color = NourishOat,
                                fontSize = 12.sp
                            )
                        }
                    } else {
                        Text(currentSpec.title, color = NourishOat, fontSize = 15.sp, fontWeight = FontWeight.Bold)
                        Text(currentSpec.subtitle, color = NourishMuted, fontSize = 11.sp)
                        Text(currentSpec.instructions, color = NourishOat, fontSize = 12.sp, lineHeight = 17.sp)
                        Text("Alignment / Form: ${currentSpec.alignmentOrFormCue}", color = NourishMint, fontSize = 11.sp)
                        Text("Breathing / Tempo: ${currentSpec.breathingOrRepsCue}", color = NourishElectricTeal, fontSize = 11.sp)
                        currentSpec.modification?.let { mod ->
                            Text("Beginner Modification: $mod", color = NourishGold, fontSize = 11.sp)
                        }
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(imageVector = Icons.Default.Warning, contentDescription = null, tint = NourishPapaya, modifier = Modifier.size(14.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = "Safety: ${currentSpec.safetyPrecaution} Stop on pain or dizziness.",
                                color = NourishPapaya,
                                fontSize = 10.sp
                            )
                        }
                    }
                }
            }

            if (audioState.lastSpokenCue.isNotBlank()) {
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = "Coach Cue: \"${audioState.lastSpokenCue}\"",
                    color = NourishMuted,
                    fontSize = 11.sp
                )
            }

            Spacer(modifier = Modifier.height(12.dp))

            // Playback Controls
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                when (phase) {
                    SessionPhase.READY -> {
                        Button(
                            onClick = { startOrRestart(fromBeginning = true) },
                            colors = ButtonDefaults.buttonColors(containerColor = NourishNeonMint, contentColor = NourishDarkText),
                            modifier = Modifier.weight(1f).heightIn(min = 48.dp).testTag("guided_start_button")
                        ) {
                            Icon(imageVector = Icons.Default.PlayArrow, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Start Session", fontWeight = FontWeight.Bold)
                        }
                    }
                    SessionPhase.COMPLETED -> {
                        Button(
                            onClick = { finishAndSave() },
                            colors = ButtonDefaults.buttonColors(containerColor = NourishNeonMint, contentColor = NourishDarkText),
                            modifier = Modifier.weight(1f).heightIn(min = 48.dp).testTag("guided_save_button")
                        ) {
                            Text("Save Workout", fontWeight = FontWeight.Bold)
                        }
                    }
                    else -> {
                        Button(
                            onClick = {
                                isPaused = !isPaused
                                audioCoach.setPaused(isPaused)
                            },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = if (isPaused) NourishNeonMint else NourishGold,
                                contentColor = NourishDarkText
                            ),
                            modifier = Modifier.weight(1f).heightIn(min = 48.dp).testTag("guided_pause_resume_button")
                        ) {
                            Icon(
                                imageVector = if (isPaused) Icons.Default.PlayArrow else Icons.Default.Pause,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(if (isPaused) "Resume" else "Pause", fontWeight = FontWeight.Bold, fontSize = 12.sp)
                        }
                        Button(
                            onClick = {
                                if (currentIndex + 1 < specs.size) {
                                    currentIndex += 1
                                    phase = SessionPhase.ACTIVE
                                    secondsRemaining = specs[currentIndex].durationSec
                                    audioCoach.speakTransition("Skipping to ${specs[currentIndex].title}.")
                                } else {
                                    phase = SessionPhase.COMPLETED
                                }
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = NourishCard, contentColor = NourishOat),
                            modifier = Modifier.heightIn(min = 48.dp).testTag("guided_skip_button")
                        ) {
                            Icon(imageVector = Icons.Default.SkipNext, contentDescription = "Skip step", modifier = Modifier.size(18.dp))
                        }
                        Button(
                            onClick = { finishAndSave() },
                            enabled = completedSteps > 0 || totalElapsedSeconds >= 10L,
                            colors = ButtonDefaults.buttonColors(containerColor = NourishNeonMint, contentColor = NourishDarkText),
                            modifier = Modifier.heightIn(min = 48.dp).testTag("guided_finish_button")
                        ) {
                            Text("Finish", fontWeight = FontWeight.Bold, fontSize = 12.sp)
                        }
                    }
                }

                IconButton(
                    onClick = { startOrRestart(fromBeginning = true) },
                    modifier = Modifier
                        .size(48.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(NourishCard)
                        .border(0.75.dp, NourishLine, RoundedCornerShape(12.dp))
                ) {
                    Icon(imageVector = Icons.Default.Refresh, contentDescription = "Restart Session", tint = NourishOat)
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            // Collapsible Audio Coach Preferences Bar
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .clickable { showAudioControls = !showAudioControls }
                    .padding(vertical = 4.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Voice Coach: ${if (audioState.voiceEnabled) audioState.frequency.label else "Text-Only"} • ${audioState.selectedLanguage.displayLanguage}",
                    color = NourishMint,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.SemiBold
                )
                Text(
                    text = if (showAudioControls) "Hide Audio Settings" else "Audio Settings",
                    color = NourishMuted,
                    fontSize = 11.sp
                )
            }

            if (showAudioControls) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .background(NourishCard)
                        .border(0.75.dp, NourishLine, RoundedCornerShape(14.dp))
                        .padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Voice Guidance ON/OFF", color = NourishOat, fontSize = 12.sp)
                        Switch(
                            checked = audioState.voiceEnabled,
                            onCheckedChange = { audioCoach.setVoiceEnabled(it) },
                            colors = SwitchDefaults.colors(checkedThumbColor = NourishDarkText, checkedTrackColor = NourishNeonMint)
                        )
                    }

                    Text("Speaking Frequency", color = NourishMuted, fontSize = 11.sp)
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        AudioCoachFrequency.entries.forEach { freq ->
                            val active = audioState.frequency == freq
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(99.dp))
                                    .background(if (active) NourishNeonMint else NourishDeep2)
                                    .clickable { audioCoach.setFrequency(freq) }
                                    .padding(horizontal = 10.dp, vertical = 6.dp)
                            ) {
                                Text(
                                    text = freq.label,
                                    color = if (active) NourishDarkText else NourishOat,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Volume", color = NourishMuted, fontSize = 11.sp, modifier = Modifier.width(52.dp))
                        Slider(
                            value = audioState.volume,
                            onValueChange = { audioCoach.setVolume(it) },
                            valueRange = 0f..1f,
                            colors = SliderDefaults.colors(thumbColor = NourishNeonMint, activeTrackColor = NourishNeonMint),
                            modifier = Modifier.weight(1f)
                        )
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        val usLocale = Locale.US
                        val inLocale = Locale.forLanguageTag("en-IN")
                        listOf("English (US)" to usLocale, "English (IN)" to inLocale).forEach { (label, loc) ->
                            val active = audioState.selectedLanguage == loc
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(99.dp))
                                    .background(if (active) NourishMint.copy(alpha = 0.25f) else NourishDeep2)
                                    .clickable { audioCoach.setLanguage(loc) }
                                    .padding(horizontal = 10.dp, vertical = 6.dp)
                            ) {
                                Text(label, color = if (active) NourishNeonMint else NourishMuted, fontSize = 11.sp)
                            }
                        }
                    }
                }
            }
        }
    }
}
