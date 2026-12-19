package com.example.mybazar.ui

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.scale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import com.example.mybazar.util.LocalAppStrings
import com.example.mybazar.voice.RecorderResult
import com.example.mybazar.voice.VoiceRecorderSession
import kotlinx.coroutines.flow.collectLatest
import java.io.File

@Composable
fun VoiceRecordDialog(
    onStopRecording: (file: File) -> Unit,
    onRecorderError: () -> Unit,
    onNoSpeech: () -> Unit,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val strings = LocalAppStrings.current
    val recorderSession = remember { VoiceRecorderSession(context) }
    var liveRms by remember { mutableFloatStateOf(0f) }
    var isSpeech by remember { mutableStateOf(false) }

    val currentOnStopRecording by rememberUpdatedState(onStopRecording)
    val currentOnRecorderError by rememberUpdatedState(onRecorderError)
    val currentOnNoSpeech by rememberUpdatedState(onNoSpeech)

    LaunchedEffect(Unit) {
        recorderSession.start()

        recorderSession.levelFlow.collect { level ->
            liveRms = level
        }
    }

    LaunchedEffect(Unit) {
        recorderSession.isSpeechFlow.collect { speech ->
            isSpeech = speech
        }
    }

    LaunchedEffect(Unit) {
        recorderSession.resultFlow.collectLatest { result ->
            when (result) {
                is RecorderResult.Speech -> {
                    currentOnStopRecording(result.wavFile)
                }
                is RecorderResult.NoSpeech,
                is RecorderResult.TooShort -> {
                    currentOnNoSpeech()
                }
                is RecorderResult.Error -> {
                    currentOnRecorderError()
                }
                null -> {}
            }
        }
    }

    DisposableEffect(Unit) {
        onDispose {
            recorderSession.stop()
        }
    }

    val infiniteTransition = rememberInfiniteTransition(label = "google_pulse")
    val pulseScale by infiniteTransition.animateFloat(
        initialValue = 1.0f,
        targetValue = 1.30f,
        animationSpec = infiniteRepeatable(
            animation = tween(1000, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "pulse_scale"
    )

    Dialog(onDismissRequest = onDismiss) {
        Card(
            shape = RoundedCornerShape(28.dp),
            colors = CardDefaults.cardColors(
                containerColor = MaterialTheme.colorScheme.surfaceContainerHigh
            ),
            elevation = CardDefaults.cardElevation(defaultElevation = 8.dp),
            modifier = Modifier
                .fillMaxWidth()
                .padding(24.dp)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(28.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                Text(
                    text = if (isSpeech) strings.listening else strings.speakNow,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary
                )

                Spacer(modifier = Modifier.height(28.dp))

                // Glowing Mic Orb
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier.size(110.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(92.dp)
                            .scale(pulseScale)
                            .background(
                                color = MaterialTheme.colorScheme.primary.copy(alpha = 0.25f),
                                shape = CircleShape
                            )
                    )
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .size(72.dp)
                            .background(
                                color = MaterialTheme.colorScheme.primary,
                                shape = CircleShape
                            )
                    ) {
                        Icon(
                            imageVector = Icons.Default.Mic,
                            contentDescription = strings.listening,
                            tint = MaterialTheme.colorScheme.onPrimary,
                            modifier = Modifier.size(38.dp)
                        )
                    }
                }

                Spacer(modifier = Modifier.height(24.dp))

                // Real-Time PCM Wave Visualizer
                Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.height(52.dp)
                ) {
                    val factors = listOf(0.6f, 1.0f, 1.4f, 1.0f, 0.6f)
                    factors.forEach { factor ->
                        val activeAmp = if (isSpeech) liveRms else 0f
                        val dynamicHeight = (4f + activeAmp * factor * 44f).coerceIn(4f, 48f)
                        Surface(
                            shape = RoundedCornerShape(4.dp),
                            color = MaterialTheme.colorScheme.primary,
                            modifier = Modifier
                                .width(5.dp)
                                .height(dynamicHeight.dp)
                        ) {}
                    }
                }

                Spacer(modifier = Modifier.height(20.dp))

                Text(
                    text = strings.voicePrompt,
                    textAlign = TextAlign.Center,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                Spacer(modifier = Modifier.height(20.dp))

                TextButton(
                    onClick = {
                        recorderSession.stop()
                        onDismiss()
                    }
                ) {
                    Text(
                        text = strings.cancel,
                        color = MaterialTheme.colorScheme.error,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }
        }
    }
}
