package com.modiprincekr.thedialer.controller.util

import android.Manifest
import android.app.Activity
import android.content.Context
import android.content.Intent
import android.speech.RecognizerIntent
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.core.animateFloatAsState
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.modiprincekr.thedialer.ai.VoiceLanguageMode
import com.modiprincekr.thedialer.ai.WhistleVoiceEngine

object VoiceSearchHelper {
    fun createSpeechIntent(
        languageMode: VoiceLanguageMode = VoiceLanguageMode.AUTO_HINGLISH
    ): Intent {
        return Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
            putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
            putExtra(RecognizerIntent.EXTRA_LANGUAGE, languageMode.androidLocaleTag)
            putExtra(RecognizerIntent.EXTRA_LANGUAGE_PREFERENCE, languageMode.androidLocaleTag)
            putExtra(RecognizerIntent.EXTRA_PREFER_OFFLINE, true)
            putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, true)
        }
    }

    fun launchVoiceSearch(
        context: Context,
        launcher: androidx.activity.result.ActivityResultLauncher<Intent>,
        languageMode: VoiceLanguageMode = WhistleVoiceEngine.getLanguageMode(context)
    ) {
        try {
            launcher.launch(createSpeechIntent(languageMode))
        } catch (_: Exception) {
            Toast.makeText(context, "Voice search not available on this device", Toast.LENGTH_SHORT).show()
        }
    }
}

@Composable
fun rememberVoiceSearchLauncher(
    onResult: (String) -> Unit
): androidx.activity.result.ActivityResultLauncher<Intent> {
    return rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult()
    ) { result ->
        if (result.resultCode == Activity.RESULT_OK) {
            val spokenText = result.data?.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS)?.firstOrNull()
            if (!spokenText.isNullOrBlank()) {
                onResult(spokenText.trim())
            }
        }
    }
}

/**
 * Shared in-app voice search action used across TopBar SearchBarPill, SearchScreen, and Settings Search.
 * Uses `WhistleVoiceEngine` (Offline Whisper/Whistle or headless in-app `SpeechRecognizer`) with
 * zero external Google popup Activity dialogs.
 */
@Composable
fun rememberAdaptiveVoiceSearchAction(
    onResult: (String) -> Unit
): () -> Unit {
    val context = LocalContext.current
    var showVoiceDialog by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        WhistleVoiceEngine.getLanguageMode(context)
    }

    val startInAppVoiceSession = {
        showVoiceDialog = true
        WhistleVoiceEngine.startListening(
            context = context,
            onResult = { spoken ->
                showVoiceDialog = false
                if (spoken.isNotBlank()) {
                    onResult(spoken)
                }
            },
            onError = { message ->
                showVoiceDialog = false
                Toast.makeText(context, message, Toast.LENGTH_SHORT).show()
            }
        )
    }

    val micPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted && WhistleVoiceEngine.canUseVoiceRecorder(context)) {
            startInAppVoiceSession()
        } else {
            Toast.makeText(
                context,
                if (!granted) "Microphone permission is required for voice typing"
                else "Download a Whisper model in Offline AI settings",
                Toast.LENGTH_SHORT
            ).show()
        }
    }

    DisposableEffect(Unit) {
        onDispose {
            if (showVoiceDialog) {
                WhistleVoiceEngine.cancelListening()
            }
        }
    }

    if (showVoiceDialog) {
        val isListening by WhistleVoiceEngine.isListening.collectAsState()
        val isTranscribing by WhistleVoiceEngine.isTranscribing.collectAsState()
        val amplitude by WhistleVoiceEngine.amplitude.collectAsState()
        val langMode by WhistleVoiceEngine.languageMode.collectAsState()
        val engineLabel by WhistleVoiceEngine.activeEngineLabel.collectAsState()
        val partialText by WhistleVoiceEngine.partialOrFinalText.collectAsState()
        val animatedScale by animateFloatAsState(
            targetValue = if (isListening) 1f + (amplitude * 0.35f) else 1f,
            animationSpec = tween(durationMillis = 90),
            label = "whistleMicPulse"
        )

        Dialog(
            onDismissRequest = {
                showVoiceDialog = false
                WhistleVoiceEngine.cancelListening()
            },
            properties = DialogProperties(dismissOnBackPress = true, dismissOnClickOutside = true)
        ) {
            Surface(
                shape = RoundedCornerShape(28.dp),
                color = MaterialTheme.colorScheme.surfaceContainerHigh,
                tonalElevation = 6.dp
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 24.dp, vertical = 22.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Surface(
                            shape = RoundedCornerShape(50),
                            color = MaterialTheme.colorScheme.primaryContainer
                        ) {
                            Text(
                                text = engineLabel ?: WhistleVoiceEngine.activeBadgeForCurrentSetup(context),
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.onPrimaryContainer,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp)
                            )
                        }
                        Surface(
                            onClick = {
                                val next = WhistleVoiceEngine.cycleLanguageMode(context)
                                if (isListening) {
                                    WhistleVoiceEngine.cancelListening()
                                    startInAppVoiceSession()
                                } else {
                                    Toast.makeText(context, "Voice: ${next.displayLabel}", Toast.LENGTH_SHORT).show()
                                }
                            },
                            shape = RoundedCornerShape(50),
                            color = MaterialTheme.colorScheme.secondaryContainer
                        ) {
                            Text(
                                text = langMode.chipLabel,
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.onSecondaryContainer,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                            )
                        }
                    }
                    Spacer(Modifier.height(20.dp))
                    Box(contentAlignment = Alignment.Center) {
                        Box(
                            modifier = Modifier
                                .size(76.dp)
                                .scale(animatedScale)
                                .clip(CircleShape)
                                .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.16f))
                        )
                        Box(
                            modifier = Modifier
                                .size(56.dp)
                                .clip(CircleShape)
                                .background(MaterialTheme.colorScheme.primary),
                            contentAlignment = Alignment.Center
                        ) {
                            if (isTranscribing) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(24.dp),
                                    color = MaterialTheme.colorScheme.onPrimary,
                                    strokeWidth = 2.5.dp
                                )
                            } else {
                                Icon(
                                    imageVector = Icons.Default.Mic,
                                    contentDescription = "Listening",
                                    tint = MaterialTheme.colorScheme.onPrimary,
                                    modifier = Modifier.size(26.dp)
                                )
                            }
                        }
                    }
                    Spacer(Modifier.height(16.dp))
                    Text(
                        text = when {
                            partialText.isNotBlank() -> partialText
                            isTranscribing -> "Transcribing…"
                            else -> "Speak (${langMode.displayLabel})…"
                        },
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Medium,
                        color = MaterialTheme.colorScheme.onSurface,
                        textAlign = TextAlign.Center,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                    Spacer(Modifier.height(18.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(16.dp, Alignment.CenterHorizontally),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        FilledIconButton(
                            onClick = {
                                showVoiceDialog = false
                                WhistleVoiceEngine.cancelListening()
                            },
                            colors = IconButtonDefaults.filledIconButtonColors(
                                containerColor = MaterialTheme.colorScheme.errorContainer,
                                contentColor = MaterialTheme.colorScheme.onErrorContainer
                            ),
                            shape = CircleShape,
                            modifier = Modifier.size(44.dp)
                        ) {
                            Icon(Icons.Rounded.Close, contentDescription = "Cancel")
                        }
                        if (isListening) {
                            FilledIconButton(
                                onClick = { WhistleVoiceEngine.stopAndTranscribe() },
                                colors = IconButtonDefaults.filledIconButtonColors(
                                    containerColor = MaterialTheme.colorScheme.primary,
                                    contentColor = MaterialTheme.colorScheme.onPrimary
                                ),
                                shape = CircleShape,
                                modifier = Modifier.size(44.dp)
                            ) {
                                Icon(Icons.Rounded.Check, contentDescription = "Confirm")
                            }
                        }
                    }
                }
            }
        }
    }

    return {
        when {
            !WhistleVoiceEngine.hasRecordAudioPermission(context) -> {
                micPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
            }
            WhistleVoiceEngine.canUseVoiceRecorder(context) -> {
                startInAppVoiceSession()
            }
            else -> {
                Toast.makeText(
                    context,
                    "Download Whisper Tiny/Base in Offline AI settings for voice typing",
                    Toast.LENGTH_SHORT
                ).show()
            }
        }
    }
}
