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
import androidx.compose.foundation.layout.heightIn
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
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Call
import androidx.compose.material.icons.outlined.Chat
import androidx.compose.material.icons.outlined.DeleteSweep
import androidx.compose.material.icons.outlined.Description
import androidx.compose.material.icons.outlined.Download
import androidx.compose.material.icons.outlined.Event
import androidx.compose.material.icons.outlined.Mic
import androidx.compose.material.icons.outlined.OpenInNew
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.PhoneCallback
import androidx.compose.material.icons.outlined.Psychology
import androidx.compose.material.icons.outlined.Security
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material.icons.automirrored.outlined.Undo
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.BottomSheetDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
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
import com.modiprincekr.thedialer.ai.AiModelCatalog
import com.modiprincekr.thedialer.ai.CactusRuntimeBridge
import com.modiprincekr.thedialer.ai.DeviceCapabilityDetector
import com.modiprincekr.thedialer.ai.OfflineModelManager
import com.modiprincekr.thedialer.ai.OfflineModelState
import com.modiprincekr.thedialer.ai.OieActionType
import com.modiprincekr.thedialer.ai.OieAiActionEngine
import com.modiprincekr.thedialer.ai.core.DisambiguationOption
import com.modiprincekr.thedialer.view.components.rememberBottomSheetGlassState
import com.modiprincekr.thedialer.view.components.rivoGlassSheetSurface
import com.modiprincekr.thedialer.ai.core.RiskLevel
import com.modiprincekr.thedialer.ai.OieAiAgentExecutor
import com.modiprincekr.thedialer.ai.OieAiEngine
import com.modiprincekr.thedialer.ai.OieAiMemoryManager
import com.modiprincekr.thedialer.ai.OieChatMessage
import com.modiprincekr.thedialer.ai.OieLanguageChoice
import com.modiprincekr.thedialer.ai.OieNavigationEvent
import com.modiprincekr.thedialer.ai.WhistleVoiceEngine
import com.modiprincekr.thedialer.ai.audio.AsrResult
import com.modiprincekr.thedialer.controller.util.PreferenceManager
import com.modiprincekr.thedialer.view.components.LearnedMemoryRow
import com.modiprincekr.thedialer.view.components.OieAiOrbAvatar
import com.modiprincekr.thedialer.view.components.TeachOieAiDialog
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
import com.ramcosta.composedestinations.generated.destinations.BlockedNumbersScreenDestination
import com.ramcosta.composedestinations.generated.destinations.ContactScreenDestination
import com.ramcosta.composedestinations.generated.destinations.FakeCallScreenDestination
import com.ramcosta.composedestinations.generated.destinations.FavoritesScreenDestination
import com.ramcosta.composedestinations.generated.destinations.GhostModeScreenDestination
import com.ramcosta.composedestinations.generated.destinations.GlobalSpamProtectionScreenDestination
import com.ramcosta.composedestinations.generated.destinations.NotesScreenDestination
import com.ramcosta.composedestinations.generated.destinations.OfflineAiSettingsScreenDestination
import com.ramcosta.composedestinations.generated.destinations.OieAiAudioLabScreenDestination
import com.ramcosta.composedestinations.generated.destinations.OieAiHubScreenDestination
import com.ramcosta.composedestinations.generated.destinations.OieAiMemoryScreenDestination
import com.ramcosta.composedestinations.generated.destinations.OieAiScheduledTasksScreenDestination
import com.ramcosta.composedestinations.generated.destinations.RecentScreenDestination
import com.ramcosta.composedestinations.generated.destinations.SettingsScreenDestination
import com.ramcosta.composedestinations.generated.destinations.SmsChatScreenDestination
import com.ramcosta.composedestinations.generated.destinations.SmsScreenDestination
import com.ramcosta.composedestinations.navigation.DestinationsNavigator
import kotlinx.coroutines.launch
import org.koin.compose.koinInject

@OptIn(ExperimentalLayoutApi::class, ExperimentalMaterial3Api::class)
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
    val telemetry by CactusRuntimeBridge.telemetry.collectAsState()
    val modelStates by OfflineModelManager.states.collectAsState()
    val customModels by OfflineModelManager.customModels.collectAsState()

    val aiProfile = remember(settingsVer) { DeviceCapabilityDetector.detect(context) }
    val activeLlmPair = remember(settingsVer, modelStates, customModels) {
        OfflineModelManager.initialize(context)
        OfflineModelManager.resolvePreferredConversationalModel(context)
    }
    val activeLlmLabel = activeLlmPair?.first ?: "Grounded Engine"
    val recommendedLlm = remember(aiProfile.tier) {
        AiModelCatalog.conversationalModelsForTier(aiProfile.tier).firstOrNull()
    }

    var oieLangChoice by remember(settingsVer) {
        mutableStateOf(OieAiActionEngine.getLanguageChoice(context))
    }
    val effectiveLangTag = remember(settingsVer, oieLangChoice) {
        OieAiActionEngine.resolveEffectiveLanguageTag(context)
    }
    val (heroTitle, heroSubtitle, suggestionPrompts) = remember(effectiveLangTag) {
        OieAiActionEngine.localizedGreetingAndPrompts(effectiveLangTag)
    }

    var inputText by remember { mutableStateOf("") }
    var isVoiceCapturing by remember { mutableStateOf(false) }
    var lowConfAsrHint by remember { mutableStateOf<AsrResult?>(null) }
    val learnedMemories by OieAiMemoryManager.memories.collectAsState()
    var showMemorySheet by remember { mutableStateOf(false) }
    var showTeachDialog by remember { mutableStateOf(false) }

    val whistleListening by WhistleVoiceEngine.isListening.collectAsState()
    val whistleTranscribing by WhistleVoiceEngine.isTranscribing.collectAsState()
    val whistleAmp by WhistleVoiceEngine.amplitude.collectAsState()
    val voiceLangMode by WhistleVoiceEngine.languageMode.collectAsState()
    val voiceEngineLabel by WhistleVoiceEngine.activeEngineLabel.collectAsState()
    val voicePartialText by WhistleVoiceEngine.partialOrFinalText.collectAsState()

    LaunchedEffect(Unit) {
        WhistleVoiceEngine.getLanguageMode(context)
        OieAiMemoryManager.initialize(context)
        OieAiEngine.loadPersistedHistory(context)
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

    fun navigateAgentScreen(routeKey: String) {
        when (routeKey) {
            OieAiAgentExecutor.ROUTE_FINANCE_PASSBOOK -> {
                prefs.setString(PreferenceManager.KEY_SMS_SELECTED_FILTER, "finance")
                navigator.navigate(SmsScreenDestination())
            }
            OieAiAgentExecutor.ROUTE_OFFLINE_AI -> navigator.navigate(OfflineAiSettingsScreenDestination())
            OieAiAgentExecutor.ROUTE_FAVOURITES -> navigator.navigate(FavoritesScreenDestination)
            OieAiAgentExecutor.ROUTE_BLOCKED_NUMBERS -> navigator.navigate(BlockedNumbersScreenDestination())
            OieAiAgentExecutor.ROUTE_GHOST_MODE -> navigator.navigate(GhostModeScreenDestination)
            OieAiAgentExecutor.ROUTE_GLOBAL_SPAM -> navigator.navigate(GlobalSpamProtectionScreenDestination())
            OieAiAgentExecutor.ROUTE_NOTES -> navigator.navigate(NotesScreenDestination())
            OieAiAgentExecutor.ROUTE_FAKE_CALL -> navigator.navigate(FakeCallScreenDestination)
            OieAiAgentExecutor.ROUTE_RECENTS -> navigator.navigate(RecentScreenDestination)
            OieAiAgentExecutor.ROUTE_CONTACTS -> navigator.navigate(ContactScreenDestination)
            OieAiAgentExecutor.ROUTE_MESSAGES -> navigator.navigate(SmsScreenDestination())
            OieAiAgentExecutor.ROUTE_SETTINGS -> navigator.navigate(SettingsScreenDestination())
            "oie_scheduled_tasks" -> navigator.navigate(OieAiScheduledTasksScreenDestination)
        }
    }

    LaunchedEffect(Unit) {
        OieAiEngine.navigationEvents.collect { ev ->
            when (ev) {
                is OieNavigationEvent.OpenScreen -> navigateAgentScreen(ev.routeKey)
                is OieNavigationEvent.OpenSmsThread -> navigator.navigate(
                    SmsChatScreenDestination(
                        threadId = ev.threadId,
                        address = ev.address,
                        contactName = ev.title
                    )
                )
            }
        }
    }

    val startVoiceCapture = {
        isVoiceCapturing = true
        WhistleVoiceEngine.startListening(
            context = context,
            onResult = { spoken ->
                isVoiceCapturing = false
                val resMeta = WhistleVoiceEngine.lastAsrResult.value
                lowConfAsrHint = if (resMeta != null && (resMeta.isLowConfidence || resMeta.uncertaintyMessage != null)) {
                    resMeta
                } else {
                    null
                }
                if (spoken.isNotBlank()) {
                    inputText = if (inputText.isBlank()) spoken else "$inputText $spoken"
                }
            },
            onError = { errMsg ->
                isVoiceCapturing = false
                Toast.makeText(context, errMsg, Toast.LENGTH_SHORT).show()
            }
        )
    }

    val micPermLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted && WhistleVoiceEngine.canUseVoiceRecorder(context)) {
            startVoiceCapture()
        } else {
            Toast.makeText(
                context,
                if (!granted) "Microphone permission is required"
                else "Download Whisper model in Offline AI settings",
                Toast.LENGTH_SHORT
            ).show()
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
            !WhistleVoiceEngine.hasRecordAudioPermission(context) -> {
                micPermLauncher.launch(Manifest.permission.RECORD_AUDIO)
            }
            WhistleVoiceEngine.canUseVoiceRecorder(context) -> {
                startVoiceCapture()
            }
            else -> {
                Toast.makeText(
                    context,
                    "Download Whisper Tiny/Base in Offline AI settings",
                    Toast.LENGTH_SHORT
                ).show()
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
            // Top Bar with Glowing Orb Header + Subtle App-Language Selector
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

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Surface(
                            onClick = {
                                val nextIdx = (oieLangChoice.ordinal + 1) % OieLanguageChoice.entries.size
                                val next = OieLanguageChoice.entries[nextIdx]
                                oieLangChoice = next
                                OieAiActionEngine.setLanguageChoice(context, next)
                                Toast.makeText(context, "Oie Ai: ${next.displayLabel}", Toast.LENGTH_SHORT).show()
                            },
                            shape = RoundedCornerShape(50),
                            color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.78f)
                        ) {
                            Text(
                                text = oieLangChoice.chipLabel,
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.onSecondaryContainer,
                                modifier = Modifier.padding(horizontal = 9.dp, vertical = 5.dp)
                            )
                        }
                        IconButton(
                            onClick = { showMemorySheet = true },
                            modifier = Modifier.size(36.dp)
                        ) {
                            Icon(
                                Icons.Outlined.Psychology,
                                contentDescription = "Learned Memory",
                                tint = if (learnedMemories.isNotEmpty()) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        if (messages.isNotEmpty()) {
                            IconButton(
                                onClick = {
                                    OieAiEngine.clearConversation(context)
                                    Toast.makeText(context, "Chat cleared (long-term memories kept)", Toast.LENGTH_SHORT).show()
                                },
                                modifier = Modifier.size(36.dp)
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
                            modifier = Modifier.size(36.dp)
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
                            isListening = whistleListening,
                            mood = when {
                                whistleListening -> com.modiprincekr.thedialer.view.components.OieMood.LISTENING
                                isGenerating -> com.modiprincekr.thedialer.view.components.OieMood.THINKING
                                aiProfile.availableRamGb in 0.01..1.1 -> com.modiprincekr.thedialer.view.components.OieMood.LOW_RAM
                                else -> com.modiprincekr.thedialer.view.components.OieMood.IDLE
                            }
                        )
                        Spacer(Modifier.height(14.dp))
                        Text(
                            text = heroTitle,
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface,
                            textAlign = TextAlign.Center
                        )
                        Spacer(Modifier.height(6.dp))
                        Text(
                            text = heroSubtitle,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Center
                        )
                        if (activeLlmPair == null && recommendedLlm != null) {
                            val recState = modelStates[recommendedLlm.id]
                            Spacer(Modifier.height(12.dp))
                            Surface(
                                onClick = {
                                    if (recState !is OfflineModelState.Downloading) {
                                        OfflineModelManager.downloadModel(
                                            context = context,
                                            modelId = recommendedLlm.id,
                                            overrideTierLimit = true
                                        )
                                    }
                                },
                                shape = RoundedCornerShape(50),
                                color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.65f)
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    if (recState is OfflineModelState.Downloading) {
                                        CircularProgressIndicator(modifier = Modifier.size(13.dp), strokeWidth = 2.dp)
                                        Text(
                                            text = "Downloading ${recommendedLlm.name} (${recState.progressPercent}%)…",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSecondaryContainer
                                        )
                                    } else {
                                        Icon(
                                            Icons.Outlined.Download,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.primary,
                                            modifier = Modifier.size(15.dp)
                                        )
                                        Text(
                                            text = "Optional: Get ${recommendedLlm.name} (${recommendedLlm.sizeMb.toInt()} MB)",
                                            style = MaterialTheme.typography.labelSmall,
                                            fontWeight = FontWeight.Medium,
                                            color = MaterialTheme.colorScheme.onSecondaryContainer
                                        )
                                    }
                                }
                            }
                        }
                        Spacer(Modifier.height(20.dp))
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            suggestionPrompts.forEach { prompt ->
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
                                onConfirmAction = { confId ->
                                    performAppHaptic(context, "tick")
                                    scope.launch {
                                        OieAiEngine.confirmPendingAction(context, msg.id, confId)
                                    }
                                },
                                onCancelAction = { confId ->
                                    performAppHaptic(context, "tick")
                                    scope.launch {
                                        OieAiEngine.cancelPendingAction(context, msg.id, confId)
                                    }
                                },
                                onSelectDisambiguation = { option ->
                                    performAppHaptic(context, "tick")
                                    scope.launch {
                                        OieAiEngine.selectDisambiguationOption(context, msg.id, option)
                                    }
                                },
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
                                        },
                                        onNavigateScreen = { routeKey ->
                                            navigateAgentScreen(routeKey)
                                        },
                                        onOpenNotes = {
                                            navigator.navigate(NotesScreenDestination())
                                        },
                                        onOpenFakeCall = {
                                            navigator.navigate(FakeCallScreenDestination)
                                        },
                                        onUndoResult = { token ->
                                            if (token.isNotBlank()) {
                                                scope.launch {
                                                    val undoMsg = OieAiEngine.undoAction(context, token)
                                                    Toast.makeText(context, undoMsg, Toast.LENGTH_SHORT).show()
                                                }
                                            }
                                        }
                                    )
                                }
                            )
                        }

                        if (isGenerating && messages.lastOrNull()?.modelUsedLabel != "Streaming…") {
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

            // Bottom Quick Prompts (above) + In-App Voice Pill (below) + Composer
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
                        suggestionPrompts.forEach { prompt ->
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

                // In-App Voice Recording Pill directly above Composer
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
                                    Text(
                                        text = "Transcribing…",
                                        style = MaterialTheme.typography.labelMedium,
                                        maxLines = 1
                                    )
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
                                    Text(
                                        text = voicePartialText.ifBlank { "Listening…" },
                                        style = MaterialTheme.typography.labelMedium,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Surface(
                                    onClick = {
                                        WhistleVoiceEngine.cycleLanguageMode(context)
                                        if (whistleListening) {
                                            WhistleVoiceEngine.cancelListening()
                                            startVoiceCapture()
                                        }
                                    },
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

                // Subtle low-confidence / Khortha correction hint right below Voice Pill
                AnimatedVisibility(
                    visible = !isVoiceCapturing && lowConfAsrHint != null,
                    enter = fadeIn() + expandVertically(),
                    exit = fadeOut() + shrinkVertically()
                ) {
                    lowConfAsrHint?.let { hint ->
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.85f),
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp, vertical = 3.dp)
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 10.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Text(
                                    text = hint.uncertaintyMessage ?: "Low speech confidence — save correction?",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onTertiaryContainer,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f)
                                )
                                Surface(
                                    onClick = {
                                        val targetSpoken = hint.rawText.ifBlank { inputText }
                                        lowConfAsrHint = null
                                        navigator.navigate(
                                            OieAiAudioLabScreenDestination(
                                                prefillSpoken = targetSpoken,
                                                prefillLangCode = hint.language.code
                                            )
                                        )
                                    },
                                    shape = RoundedCornerShape(50),
                                    color = MaterialTheme.colorScheme.tertiary
                                ) {
                                    Text(
                                        text = "Save Correction",
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.SemiBold,
                                        color = MaterialTheme.colorScheme.onTertiary,
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                    )
                                }
                                IconButton(
                                    onClick = { lowConfAsrHint = null },
                                    modifier = Modifier.size(24.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Close,
                                        contentDescription = "Dismiss hint",
                                        modifier = Modifier.size(14.dp),
                                        tint = MaterialTheme.colorScheme.onTertiaryContainer
                                    )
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

        if (showMemorySheet) {
            val sheetGlass = rememberBottomSheetGlassState()
            ModalBottomSheet(
                onDismissRequest = { showMemorySheet = false },
                containerColor = if (sheetGlass.isFeatureToggledOn) Color.Transparent else BottomSheetDefaults.ContainerColor
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .rivoGlassSheetSurface(sheetGlass)
                        .padding(horizontal = 20.dp)
                        .padding(bottom = 24.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Learned Memory (${learnedMemories.size})",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = "Facts, birthdays & preferences Oie Ai remembers",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            OutlinedButton(
                                onClick = {
                                    showMemorySheet = false
                                    navigator.navigate(OieAiMemoryScreenDestination)
                                },
                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp)
                            ) {
                                Text("Manage", style = MaterialTheme.typography.labelMedium)
                            }
                            FilledTonalButton(onClick = { showTeachDialog = true }) {
                                Icon(Icons.Outlined.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Teach")
                            }
                        }
                    }

                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f))

                    if (learnedMemories.isEmpty()) {
                        Text(
                            text = "No memories saved yet. Chat naturally (e.g. \"Maa's birthday is 15 August\") or tap + Teach Oie Ai.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(vertical = 12.dp)
                        )
                    } else {
                        LazyColumn(
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(max = 320.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            items(learnedMemories, key = { it.id }) { mem ->
                                LearnedMemoryRow(
                                    item = mem,
                                    onDelete = {
                                        performAppHaptic(context, "tick")
                                        OieAiMemoryManager.deleteMemory(context, mem.id)
                                    }
                                )
                            }
                        }
                    }
                }
            }
        }

        if (showTeachDialog) {
            TeachOieAiDialog(
                onDismiss = { showTeachDialog = false },
                onSave = { cat, subject, value ->
                    performAppHaptic(context, "tick")
                    OieAiMemoryManager.addOrUpdateMemory(context, cat, subject, value)
                    showTeachDialog = false
                    Toast.makeText(context, "Saved to Oie Ai memory", Toast.LENGTH_SHORT).show()
                }
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun OieChatBubble(
    msg: OieChatMessage,
    cardBg: Color,
    onConfirmAction: (String) -> Unit,
    onCancelAction: (String) -> Unit,
    onSelectDisambiguation: (DisambiguationOption) -> Unit,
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
                        if (!msg.resolvedConfirmationState.isNullOrBlank()) {
                            Surface(
                                shape = RoundedCornerShape(50),
                                color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.7f)
                            ) {
                                Text(
                                    text = msg.resolvedConfirmationState,
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.SemiBold,
                                    color = MaterialTheme.colorScheme.onSecondaryContainer,
                                    modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                                )
                            }
                        }
                    }
                }
            }
        }

        val pendingConf = msg.pendingConfirmation
        if (!msg.isUser && pendingConf != null && msg.resolvedConfirmationState == null) {
            Spacer(Modifier.height(6.dp))
            val isHighRisk = pendingConf.riskLevel == RiskLevel.CONFIRM_HIGH
            val borderColor = if (isHighRisk) {
                MaterialTheme.colorScheme.error.copy(alpha = 0.45f)
            } else {
                Color(0xFF2B32FF).copy(alpha = 0.35f)
            }
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = cardBg,
                border = BorderStroke(0.9.dp, borderColor),
                modifier = Modifier.widthIn(max = 310.dp)
            ) {
                Column(
                    modifier = Modifier.padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Security,
                            contentDescription = null,
                            tint = if (isHighRisk) MaterialTheme.colorScheme.error else Color(0xFF2B32FF),
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = pendingConf.title,
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                    if (pendingConf.targetDisplay.isNotBlank()) {
                        Text(
                            text = pendingConf.targetDisplay,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        OutlinedButton(
                            onClick = { onCancelAction(pendingConf.id) },
                            modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(50)
                        ) {
                            Text("Cancel")
                        }
                        FilledTonalButton(
                            onClick = { onConfirmAction(pendingConf.id) },
                            modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(50),
                            colors = ButtonDefaults.filledTonalButtonColors(
                                containerColor = if (isHighRisk) MaterialTheme.colorScheme.errorContainer else Color(0xFF2B32FF),
                                contentColor = if (isHighRisk) MaterialTheme.colorScheme.onErrorContainer else Color.White
                            )
                        ) {
                            Text("Confirm")
                        }
                    }
                }
            }
        }

        if (!msg.isUser && msg.disambiguationOptions.isNotEmpty()) {
            Spacer(Modifier.height(6.dp))
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                msg.disambiguationOptions.forEach { opt ->
                    Surface(
                        onClick = { onSelectDisambiguation(opt) },
                        shape = RoundedCornerShape(50),
                        color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.75f),
                        border = BorderStroke(0.7.dp, Color(0xFF2B32FF).copy(alpha = 0.35f))
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 11.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Person,
                                contentDescription = null,
                                tint = Color(0xFF2B32FF),
                                modifier = Modifier.size(14.dp)
                            )
                            Text(
                                text = "${opt.displayTitle} • ${opt.subtitle}",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.onSecondaryContainer
                            )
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
                        OieActionType.NAVIGATE_SCREEN -> Icons.Outlined.OpenInNew
                        OieActionType.UNDO_AGENT_ACTION -> Icons.AutoMirrored.Outlined.Undo
                        OieActionType.OPEN_NOTES -> Icons.Outlined.Description
                        OieActionType.OPEN_FAKE_CALL -> Icons.Outlined.PhoneCallback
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
