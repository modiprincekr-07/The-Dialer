package com.modiprincekr.thedialer.view.screen

import android.Manifest
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.outlined.AccountBalanceWallet
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.Call
import androidx.compose.material.icons.outlined.Chat
import androidx.compose.material.icons.outlined.DeleteSweep
import androidx.compose.material.icons.outlined.Event
import androidx.compose.material.icons.outlined.Mic
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.modiprincekr.thedialer.ai.DeviceCapabilityDetector
import com.modiprincekr.thedialer.ai.OieActionType
import com.modiprincekr.thedialer.ai.OieAiActionEngine
import com.modiprincekr.thedialer.ai.OieAiEngine
import com.modiprincekr.thedialer.ai.OieChatMessage
import com.modiprincekr.thedialer.ai.OfflineModelManager
import com.modiprincekr.thedialer.ai.WhistleVoiceEngine
import com.modiprincekr.thedialer.controller.util.PreferenceManager
import com.modiprincekr.thedialer.controller.util.VoiceSearchHelper
import com.modiprincekr.thedialer.controller.util.rememberVoiceSearchLauncher
import com.modiprincekr.thedialer.view.components.OieAiOrbAvatar
import com.modiprincekr.thedialer.view.components.performAppHaptic
import com.modiprincekr.thedialer.view.theme.AppLook
import com.modiprincekr.thedialer.view.theme.EyeOsColors
import com.modiprincekr.thedialer.view.theme.LocalAppLook
import com.modiprincekr.thedialer.view.theme.OxygenOsColors
import com.modiprincekr.thedialer.view.theme.SettingsTransitionStyle
import com.modiprincekr.thedialer.view.theme.eyeOsIsDark
import com.modiprincekr.thedialer.view.theme.oxygenOsIsDark
import com.modiprincekr.thedialer.view.theme.settingsMotionBlur
import com.ramcosta.composedestinations.annotation.Destination
import com.ramcosta.composedestinations.annotation.RootGraph
import com.ramcosta.composedestinations.generated.destinations.OieAiHubScreenDestination
import com.ramcosta.composedestinations.generated.destinations.SmsChatScreenDestination
import com.ramcosta.composedestinations.generated.destinations.SmsScreenDestination
import com.ramcosta.composedestinations.navigation.DestinationsNavigator
import kotlinx.coroutines.launch
import org.koin.compose.koinInject

private val OIE_SUGGESTION_PROMPTS = listOf(
    "Last call kiska tha?",
    "Iss mahine UPI se kitna kharch hua?",
    "Aaj ke missed calls dikhao",
    "Summarize unread messages"
)

@OptIn(ExperimentalLayoutApi::class)
@Destination<RootGraph>(style = SettingsTransitionStyle::class)
@Composable
fun OieAiChatScreen(
    navigator: DestinationsNavigator,
    initialPrompt: String? = null
) {
    val context = LocalContext.current
    val prefs = koinInject<PreferenceManager>()
    val scope = rememberCoroutineScope()
    val listState = rememberLazyListState()

    val messages by OieAiEngine.messages.collectAsState()
    val isGenerating by OieAiEngine.isGenerating.collectAsState()
    val settingsVer by prefs.settingsChanged.collectAsState()
    val telemetry by com.modiprincekr.thedialer.ai.CactusRuntimeBridge.telemetry.collectAsState()

    val aiProfile = remember(settingsVer) { DeviceCapabilityDetector.detect(context) }
    val activeLlmLabel = remember(settingsVer) {
        OfflineModelManager.initialize(context)
        OfflineModelManager.resolvePreferredConversationalModel(context)?.first ?: "Grounded Fast Engine"
    }

    var inputText by remember { mutableStateOf("") }
    var isVoiceCapturing by remember { mutableStateOf(false) }

    val whistleListening by WhistleVoiceEngine.isListening.collectAsState()
    val whistleTranscribing by WhistleVoiceEngine.isTranscribing.collectAsState()
    val whistleAmp by WhistleVoiceEngine.amplitude.collectAsState()
    val voiceLangMode by WhistleVoiceEngine.languageMode.collectAsState()
    val voiceEngineLabel by WhistleVoiceEngine.activeEngineLabel.collectAsState()

    LaunchedEffect(Unit) {
        WhistleVoiceEngine.getLanguageMode(context)
    }

    LaunchedEffect(initialPrompt) {
        if (!initialPrompt.isNullOrBlank()) {
            OieAiEngine.ask(context, initialPrompt)
        }
    }

    LaunchedEffect(messages.size, isGenerating) {
        if (messages.isNotEmpty()) {
            listState.animateScrollToItem(messages.size - 1)
        }
    }

    val nativeSpeechLauncher = rememberVoiceSearchLauncher { spoken ->
        if (spoken.isNotBlank()) {
            inputText = if (inputText.isBlank()) spoken else "$inputText $spoken"
        }
    }

    val startVoiceCapture = {
        isVoiceCapturing = true
        WhistleVoiceEngine.startListening(
            context = context,
            onResult = { spoken ->
                isVoiceCapturing = false
                if (spoken.isNotBlank()) {
                    inputText = if (inputText.isBlank()) spoken else "$inputText $spoken"
                }
            },
            onError = { errMsg ->
                isVoiceCapturing = false
                if (errMsg.contains("initialize", ignoreCase = true) ||
                    errMsg.contains("unavailable", ignoreCase = true) ||
                    errMsg.contains("permission", ignoreCase = true)
                ) {
                    VoiceSearchHelper.launchVoiceSearch(context, nativeSpeechLauncher)
                } else {
                    Toast.makeText(context, errMsg, Toast.LENGTH_SHORT).show()
                }
            }
        )
    }

    val micPermLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted && WhistleVoiceEngine.canUseOfflineWhistle(context)) {
            startVoiceCapture()
        } else {
            VoiceSearchHelper.launchVoiceSearch(context, nativeSpeechLauncher)
        }
    }

    DisposableEffect(Unit) {
        onDispose {
            if (isVoiceCapturing) {
                WhistleVoiceEngine.cancelListening()
            }
        }
    }

    fun triggerVoiceMic() {
        performAppHaptic(context, "tick")
        if (isVoiceCapturing && WhistleVoiceEngine.isListening.value) {
            WhistleVoiceEngine.stopAndTranscribe()
            return
        }
        when {
            !WhistleVoiceEngine.canUseOfflineWhistle(context) -> {
                VoiceSearchHelper.launchVoiceSearch(context, nativeSpeechLauncher)
            }
            WhistleVoiceEngine.hasRecordAudioPermission(context) -> {
                startVoiceCapture()
            }
            else -> {
                micPermLauncher.launch(Manifest.permission.RECORD_AUDIO)
            }
        }
    }

    fun sendCurrentQuery(query: String = inputText) {
        val trimmed = query.trim()
        if (trimmed.isBlank() || isGenerating) return
        performAppHaptic(context, "tick")
        inputText = ""
        scope.launch {
            OieAiEngine.ask(context, trimmed)
        }
    }

    val appLook = LocalAppLook.current
    val isEyeOs = appLook == AppLook.FROSTED_EYEOS_GLASS
    val isOxygen = appLook == AppLook.OXYGEN_OS
    val isEyeOsDark = eyeOsIsDark()
    val isOxygenDark = oxygenOsIsDark()

    val screenBg = when {
        isEyeOs -> EyeOsColors.canvasColor(isEyeOsDark)
        isOxygen -> if (isOxygenDark) OxygenOsColors.DarkCanvas else OxygenOsColors.LightCanvas
        else -> MaterialTheme.colorScheme.surface
    }
    val cardBg = when {
        isEyeOs -> EyeOsColors.cardColor(isEyeOsDark)
        isOxygen -> if (isOxygenDark) OxygenOsColors.DarkCard else OxygenOsColors.LightCard
        else -> MaterialTheme.colorScheme.surfaceContainerHigh
    }

    Scaffold(
        modifier = Modifier
            .fillMaxSize()
            .settingsMotionBlur()
            .imePadding(),
        containerColor = screenBg,
        contentWindowInsets = WindowInsets(0, 0, 0, 0)
    ) { _ ->
        Column(modifier = Modifier.fillMaxSize()) {
            // Top Bar with Glowing Orb Header
            Surface(
                color = screenBg.copy(alpha = 0.96f),
                tonalElevation = 1.dp,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .statusBarsPadding()
                        .padding(horizontal = 10.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        IconButton(
                            onClick = { navigator.navigateUp() },
                            modifier = Modifier.size(38.dp)
                        ) {
                            Icon(
                                Icons.AutoMirrored.Filled.ArrowBack,
                                contentDescription = "Back",
                                tint = MaterialTheme.colorScheme.onSurface
                            )
                        }
                        OieAiOrbAvatar(
                            size = 38.dp,
                            isThinking = isGenerating,
                            isListening = whistleListening
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Oie Ai",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = when {
                                    isGenerating -> "Thinking…"
                                    telemetry.activeLoadedModelsCount == 0 && messages.any { it.ramReleasedImmediately } ->
                                        "$activeLlmLabel • 0 MB RAM idle"
                                    else -> "${aiProfile.tier.label} • $activeLlmLabel"
                                },
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }

                    Row(verticalAlignment = Alignment.CenterVertically) {
                        if (messages.isNotEmpty()) {
                            IconButton(
                                onClick = { OieAiEngine.clearConversation() },
                                modifier = Modifier.size(38.dp)
                            ) {
                                Icon(
                                    Icons.Outlined.DeleteSweep,
                                    contentDescription = "Clear chat",
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                        IconButton(
                            onClick = { navigator.navigate(OieAiHubScreenDestination()) },
                            modifier = Modifier.size(38.dp)
                        ) {
                            Icon(
                                Icons.Outlined.Tune,
                                contentDescription = "Oie Ai Settings & Hub",
                                tint = MaterialTheme.colorScheme.primary
                            )
                        }
                    }
                }
            }

            // Messages or Empty Welcome Hero
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
            ) {
                if (messages.isEmpty()) {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(horizontal = 20.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center
                    ) {
                        OieAiOrbAvatar(
                            size = 92.dp,
                            isThinking = isGenerating,
                            isListening = whistleListening
                        )
                        Spacer(Modifier.height(14.dp))
                        Text(
                            text = "Namaste! Main Oie Ai hoon",
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface,
                            textAlign = TextAlign.Center
                        )
                        Spacer(Modifier.height(6.dp))
                        Text(
                            text = "Ask about your calls, contacts, unread SMS, or monthly UPI spends in Hinglish, Hindi, or English.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Center
                        )
                        Spacer(Modifier.height(20.dp))
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            OIE_SUGGESTION_PROMPTS.forEach { prompt ->
                                Surface(
                                    onClick = { sendCurrentQuery(prompt) },
                                    shape = RoundedCornerShape(50),
                                    color = cardBg,
                                    border = BorderStroke(0.75.dp, Color(0xFF2B32FF).copy(alpha = 0.30f))
                                ) {
                                    Text(
                                        text = prompt,
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = FontWeight.Medium,
                                        color = MaterialTheme.colorScheme.onSurface,
                                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 9.dp)
                                    )
                                }
                            }
                        }
                    }
                } else {
                    LazyColumn(
                        state = listState,
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 12.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        items(items = messages, key = { it.id }) { msg ->
                            OieChatBubble(
                                msg = msg,
                                cardBg = cardBg,
                                onActionClick = { action ->
                                    OieAiActionEngine.executeAction(
                                        context = context,
                                        action = action,
                                        onNavigateToSmsThread = { tid, addr, title ->
                                            navigator.navigate(
                                                SmsChatScreenDestination(
                                                    threadId = tid,
                                                    address = addr,
                                                    contactName = title
                                                )
                                            )
                                        },
                                        onOpenFinance = {
                                            prefs.setString(PreferenceManager.KEY_SMS_SELECTED_FILTER, "finance")
                                            navigator.navigate(SmsScreenDestination())
                                        }
                                    )
                                }
                            )
                        }

                        if (isGenerating) {
                            item(key = "oie_typing_indicator") {
                                Row(
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier.padding(start = 4.dp, top = 4.dp)
                                ) {
                                    OieAiOrbAvatar(size = 24.dp, isThinking = true)
                                    Text(
                                        text = "Searching device data…",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Bottom Quick Prompts + Live Voice Pill + Composer
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding() + 8.dp)
            ) {
                if (messages.isNotEmpty() && !isGenerating) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState())
                            .padding(horizontal = 14.dp, vertical = 4.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OIE_SUGGESTION_PROMPTS.forEach { prompt ->
                            Surface(
                                onClick = { sendCurrentQuery(prompt) },
                                shape = RoundedCornerShape(50),
                                color = cardBg,
                                border = BorderStroke(0.6.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
                            ) {
                                Text(
                                    text = prompt,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                                )
                            }
                        }
                    }
                }

                // Voice Recording Pill cleanly sitting directly above the composer
                AnimatedVisibility(
                    visible = isVoiceCapturing && (whistleListening || whistleTranscribing),
                    enter = fadeIn() + expandVertically(),
                    exit = fadeOut() + shrinkVertically()
                ) {
                    Surface(
                        shape = RoundedCornerShape(22.dp),
                        color = MaterialTheme.colorScheme.primaryContainer,
                        tonalElevation = 3.dp,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 4.dp)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                modifier = Modifier.weight(1f),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Surface(
                                    shape = RoundedCornerShape(50),
                                    color = Color(0xFF2B32FF)
                                ) {
                                    Text(
                                        text = voiceEngineLabel ?: WhistleVoiceEngine.activeBadgeForCurrentSetup(context),
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = Color.White,
                                        maxLines = 1,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                    )
                                }
                                if (whistleTranscribing) {
                                    CircularProgressIndicator(
                                        modifier = Modifier.size(16.dp),
                                        strokeWidth = 2.dp
                                    )
                                    Text("Transcribing…", style = MaterialTheme.typography.labelMedium)
                                } else {
                                    Row(
                                        horizontalArrangement = Arrangement.spacedBy(3.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        listOf(0.55f, 0.9f, 1.0f, 0.75f).forEach { factor ->
                                            Box(
                                                modifier = Modifier
                                                    .width(3.dp)
                                                    .height((6f + (whistleAmp * 16f * factor)).dp)
                                                    .clip(RoundedCornerShape(50))
                                                    .background(Color(0xFF2B32FF))
                                            )
                                        }
                                    }
                                    Text("Listening…", style = MaterialTheme.typography.labelMedium)
                                }
                            }
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Surface(
                                    onClick = { WhistleVoiceEngine.cycleLanguageMode(context) },
                                    shape = RoundedCornerShape(50),
                                    color = MaterialTheme.colorScheme.secondaryContainer
                                ) {
                                    Text(
                                        text = voiceLangMode.chipLabel,
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.SemiBold,
                                        color = MaterialTheme.colorScheme.onSecondaryContainer,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp)
                                    )
                                }
                                FilledIconButton(
                                    onClick = {
                                        isVoiceCapturing = false
                                        WhistleVoiceEngine.cancelListening()
                                    },
                                    colors = IconButtonDefaults.filledIconButtonColors(
                                        containerColor = MaterialTheme.colorScheme.errorContainer,
                                        contentColor = MaterialTheme.colorScheme.onErrorContainer
                                    ),
                                    shape = CircleShape,
                                    modifier = Modifier.size(34.dp)
                                ) {
                                    Icon(Icons.Rounded.Close, contentDescription = "Cancel", modifier = Modifier.size(18.dp))
                                }
                                if (whistleListening) {
                                    FilledIconButton(
                                        onClick = { WhistleVoiceEngine.stopAndTranscribe() },
                                        colors = IconButtonDefaults.filledIconButtonColors(
                                            containerColor = Color(0xFF2B32FF),
                                            contentColor = Color.White
                                        ),
                                        shape = CircleShape,
                                        modifier = Modifier.size(34.dp)
                                    ) {
                                        Icon(Icons.Rounded.Check, contentDescription = "Confirm", modifier = Modifier.size(18.dp))
                                    }
                                }
                            }
                        }
                    }
                }

                // Composer Input Pill
                Surface(
                    shape = RoundedCornerShape(28.dp),
                    color = cardBg,
                    border = BorderStroke(0.75.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f)),
                    tonalElevation = 2.dp,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 4.dp)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(start = 16.dp, end = 6.dp, top = 6.dp, bottom = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        BasicTextField(
                            value = inputText,
                            onValueChange = { inputText = it },
                            modifier = Modifier.weight(1f),
                            textStyle = MaterialTheme.typography.bodyLarge.copy(
                                color = MaterialTheme.colorScheme.onSurface
                            ),
                            cursorBrush = SolidColor(Color(0xFF2B32FF)),
                            maxLines = 4,
                            decorationBox = { inner ->
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(vertical = 8.dp),
                                    contentAlignment = Alignment.CenterStart
                                ) {
                                    if (inputText.isEmpty()) {
                                        Text(
                                            text = "Ask Oie Ai anything…",
                                            style = MaterialTheme.typography.bodyLarge,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    inner()
                                }
                            }
                        )
                        IconButton(
                            onClick = { triggerVoiceMic() },
                            modifier = Modifier.size(38.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Mic,
                                contentDescription = "Voice input",
                                tint = if (isVoiceCapturing) Color(0xFF2B32FF) else MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        FilledIconButton(
                            onClick = { sendCurrentQuery() },
                            enabled = inputText.isNotBlank() && !isGenerating,
                            colors = IconButtonDefaults.filledIconButtonColors(
                                containerColor = Color(0xFF2B32FF),
                                contentColor = Color.White
                            ),
                            shape = CircleShape,
                            modifier = Modifier.size(40.dp)
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.Send,
                                contentDescription = "Send",
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun OieChatBubble(
    msg: OieChatMessage,
    cardBg: Color,
    onActionClick: (com.modiprincekr.thedialer.ai.OieSuggestedAction) -> Unit
) {
    Column(
        modifier = Modifier.fillMaxWidth(),
        horizontalAlignment = if (msg.isUser) Alignment.End else Alignment.Start
    ) {
        Surface(
            shape = RoundedCornerShape(
                topStart = 18.dp,
                topEnd = 18.dp,
                bottomStart = if (msg.isUser) 18.dp else 4.dp,
                bottomEnd = if (msg.isUser) 4.dp else 18.dp
            ),
            color = if (msg.isUser) Color(0xFF2B32FF) else cardBg,
            modifier = Modifier.widthIn(max = 310.dp)
        ) {
            Column(
                modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Text(
                    text = msg.text.replace("**", ""),
                    style = MaterialTheme.typography.bodyMedium,
                    color = if (msg.isUser) Color.White else MaterialTheme.colorScheme.onSurface
                )
                if (!msg.isUser && (!msg.modelUsedLabel.isNullOrBlank() || msg.ramReleasedImmediately)) {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        msg.modelUsedLabel?.let { label ->
                            Text(
                                text = label,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        if (msg.ramReleasedImmediately) {
                            Surface(
                                shape = RoundedCornerShape(50),
                                color = Color(0xFF00897B).copy(alpha = 0.16f)
                            ) {
                                Text(
                                    text = "RAM freed (0 MB)",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.SemiBold,
                                    color = Color(0xFF00897B),
                                    modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                                )
                            }
                        }
                    }
                }
            }
        }

        if (!msg.isUser && msg.actions.isNotEmpty()) {
            Spacer(Modifier.height(6.dp))
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                msg.actions.forEach { action ->
                    val icon = when (action.type) {
                        OieActionType.CALL_CONTACT -> Icons.Outlined.Call
                        OieActionType.OPEN_SMS_THREAD -> Icons.Outlined.Chat
                        OieActionType.OPEN_FINANCE -> Icons.Outlined.AccountBalanceWallet
                        OieActionType.SET_REMINDER -> Icons.Outlined.Event
                    }
                    Surface(
                        onClick = { onActionClick(action) },
                        shape = RoundedCornerShape(50),
                        color = Color(0xFF2B32FF).copy(alpha = 0.12f),
                        border = BorderStroke(0.6.dp, Color(0xFF2B32FF).copy(alpha = 0.30f))
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            Icon(
                                imageVector = icon,
                                contentDescription = null,
                                tint = Color(0xFF2B32FF),
                                modifier = Modifier.size(14.dp)
                            )
                            Text(
                                text = action.label,
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.SemiBold,
                                color = Color(0xFF2B32FF)
                            )
                        }
                    }
                }
            }
        }
    }
}
