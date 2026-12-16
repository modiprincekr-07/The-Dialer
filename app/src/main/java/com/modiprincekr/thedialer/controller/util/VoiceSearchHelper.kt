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
            putExtra(RecognizerIntent.EXTRA_PROMPT, "Speak to search (${languageMode.chipLabel})...")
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
 * Shared voice search action used across TopBar SearchBarPill, SearchScreen, and Settings Search.
 * Uses Cactus Offline Whisper / Whistle or optional Bhashini ASR when ready; seamlessly falls back
 * to Android's native speech recognizer (with `hi-IN` / `en-IN` support) otherwise.
 */
@Composable
fun rememberAdaptiveVoiceSearchAction(
    onResult: (String) -> Unit
): () -> Unit {
    val context = LocalContext.current
    val nativeLauncher = rememberVoiceSearchLauncher(onResult)
    var showWhistleDialog by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        WhistleVoiceEngine.getLanguageMode(context)
    }

    val startWhistleSession = {
        showWhistleDialog = true
        WhistleVoiceEngine.startListening(
            context = context,
            onResult = { spoken ->
                showWhistleDialog = false
                if (spoken.isNotBlank()) {
                    onResult(spoken)
                }
            },
            onError = { message ->
                showWhistleDialog = false
                if (message.contains("initialize", ignoreCase = true) ||
                    message.contains("unavailable", ignoreCase = true) ||
                    message.contains("permission", ignoreCase = true)
                ) {
                    VoiceSearchHelper.launchVoiceSearch(context, nativeLauncher)
                } else {
                    Toast.makeText(context, message, Toast.LENGTH_SHORT).show()
                }
            }
        )
    }

    val micPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted && WhistleVoiceEngine.canUseOfflineWhistle(context)) {
            startWhistleSession()
        } else {
            VoiceSearchHelper.launchVoiceSearch(context, nativeLauncher)
        }
    }

    DisposableEffect(Unit) {
        onDispose {
            if (showWhistleDialog) {
                WhistleVoiceEngine.cancelListening()
            }
        }
    }

    if (showWhistleDialog) {
        val isListening by WhistleVoiceEngine.isListening.collectAsState()
        val isTranscribing by WhistleVoiceEngine.isTranscribing.collectAsState()
        val amplitude by WhistleVoiceEngine.amplitude.collectAsState()
        val langMode by WhistleVoiceEngine.languageMode.collectAsState()
        val engineLabel by WhistleVoiceEngine.activeEngineLabel.collectAsState()
        val animatedScale by animateFloatAsState(
            targetValue = if (isListening) 1f + (amplitude * 0.35f) else 1f,
            animationSpec = tween(durationMillis = 90),
            label = "whistleMicPulse"
        )

        Dialog(
            onDismissRequest = {
                showWhistleDialog = false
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
                            onClick = { WhistleVoiceEngine.cycleLanguageMode(context) },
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
                        text = if (isTranscribing) "Transcribing…" else "Speak (${langMode.displayLabel})…",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Medium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Spacer(Modifier.height(18.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(16.dp, Alignment.CenterHorizontally),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        FilledIconButton(
                            onClick = {
                                showWhistleDialog = false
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
            !WhistleVoiceEngine.canUseOfflineWhistle(context) -> {
                VoiceSearchHelper.launchVoiceSearch(context, nativeLauncher)
            }
            WhistleVoiceEngine.hasRecordAudioPermission(context) -> {
                startWhistleSession()
            }
            else -> {
                micPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
            }
        }
    }
}
