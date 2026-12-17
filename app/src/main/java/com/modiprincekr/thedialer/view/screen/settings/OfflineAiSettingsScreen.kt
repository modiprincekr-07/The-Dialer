package com.modiprincekr.thedialer.view.screen.settings

import android.app.ActivityManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.provider.Settings
import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.modiprincekr.thedialer.ai.AiModality
import com.modiprincekr.thedialer.ai.AiModelCatalog
import com.modiprincekr.thedialer.ai.AiModelSpec
import com.modiprincekr.thedialer.ai.AiTaskType
import com.modiprincekr.thedialer.ai.CactusRuntimeBridge
import com.modiprincekr.thedialer.ai.DeviceCapabilityDetector
import com.modiprincekr.thedialer.ai.FlowStressTestReport
import com.modiprincekr.thedialer.ai.LlamaCppBridge
import com.modiprincekr.thedialer.ai.OfflineModelManager
import com.modiprincekr.thedialer.ai.OfflineModelState
import com.modiprincekr.thedialer.ai.OieAiEngine
import com.modiprincekr.thedialer.ai.RamTier
import com.modiprincekr.thedialer.ai.SmartSmsFlowEngine
import com.modiprincekr.thedialer.ai.VoiceLanguageMode
import com.modiprincekr.thedialer.ai.WhisperCppBridge
import com.modiprincekr.thedialer.ai.WhistleVoiceEngine
import com.modiprincekr.thedialer.ai.audio.AudioPipeline
import com.modiprincekr.thedialer.ai.inference.AiBenchmarkRunner
import com.modiprincekr.thedialer.ai.inference.OieAiRegressionRunner
import com.modiprincekr.thedialer.ai.inference.RegressionSuiteReport
import com.modiprincekr.thedialer.ai.security.PrivacyAuditInspector
import com.modiprincekr.thedialer.ai.security.PrivacyAuditReport
import com.modiprincekr.thedialer.controller.util.PreferenceManager
import com.modiprincekr.thedialer.view.components.*
import com.modiprincekr.thedialer.view.theme.SettingsTransitionStyle
import com.modiprincekr.thedialer.view.theme.settingsMotionBlur
import com.ramcosta.composedestinations.annotation.Destination
import com.ramcosta.composedestinations.annotation.RootGraph
import com.ramcosta.composedestinations.generated.destinations.OieAiAudioLabScreenDestination
import com.ramcosta.composedestinations.navigation.DestinationsNavigator
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import org.koin.compose.koinInject

private val AiColorPurple = Color(0xFF6750A4)
private val AiColorTeal = Color(0xFF00796B)
private val AiColorBlue = Color(0xFF1976D2)
private val AiColorAmber = Color(0xFFEF6C00)

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Destination<RootGraph>(style = SettingsTransitionStyle::class)
@Composable
fun OfflineAiSettingsScreen(navigator: DestinationsNavigator) {
    val context = LocalContext.current
    val prefs = koinInject<PreferenceManager>()
    val scope = rememberCoroutineScope()

    val settingsVer by prefs.settingsChanged.collectAsState()
    val modelStates by OfflineModelManager.states.collectAsState()
    val isPackDownloading by OfflineModelManager.isPackDownloading.collectAsState()

    LaunchedEffect(Unit) {
        OfflineModelManager.initialize(context)
    }

    val profile = remember(settingsVer, modelStates) {
        DeviceCapabilityDetector.detect(context)
    }
    val nativeReady = remember {
        LlamaCppBridge.isNativeAvailable || CactusRuntimeBridge.isNativeAvailable
    }
    val llamaNativeReady = remember { LlamaCppBridge.isNativeAvailable }
    val cactusNativeReady = remember { CactusRuntimeBridge.isNativeAvailable }
    val batteryGuardEnabled = remember(settingsVer) {
        prefs.getBoolean(PreferenceManager.KEY_OFFLINE_AI_BATTERY_GUARD, true)
    }
    val wifiOnlyEnabled = remember(settingsVer) {
        prefs.getBoolean(PreferenceManager.KEY_OFFLINE_AI_WIFI_ONLY, false)
    }
    val showQuickRepliesEnabled = remember(settingsVer) {
        prefs.getBoolean(PreferenceManager.KEY_SMS_SHOW_QUICK_REPLIES, true)
    }
    val showActionCardsEnabled = remember(settingsVer) {
        prefs.getBoolean(PreferenceManager.KEY_SMS_SHOW_ACTION_CARDS, true)
    }
    var selectedVoiceLang by remember(settingsVer) {
        mutableStateOf(WhistleVoiceEngine.getLanguageMode(context))
    }
    val customModels by OfflineModelManager.customModels.collectAsState()
    val autoFreeRam = remember(settingsVer, profile.tier) {
        OieAiEngine.isAutoFreeRamEnabled(context)
    }
    val activeLlmId = remember(settingsVer, customModels) {
        OfflineModelManager.getActiveLlmId(context)
    }
    val runtimeTelemetry by CactusRuntimeBridge.telemetry.collectAsState()
    val llamaTelemetry by LlamaCppBridge.telemetry.collectAsState()
    val whisperTelemetry by WhisperCppBridge.telemetry.collectAsState()
    var stressReport by remember { mutableStateOf<FlowStressTestReport?>(null) }
    var isRunningStressTest by remember { mutableStateOf(false) }
    var diagRefreshTick by remember { mutableIntStateOf(0) }
    val savedBenchmark by AiBenchmarkRunner.lastResult.collectAsState()
    var benchmarkJob by remember { mutableStateOf<Job?>(null) }
    var isRunningBenchmark by remember { mutableStateOf(false) }
    var privacyAudit by remember { mutableStateOf<PrivacyAuditReport?>(null) }
    var regressionReport by remember { mutableStateOf<RegressionSuiteReport?>(null) }
    var isRunningRegression by remember { mutableStateOf(false) }

    LaunchedEffect(diagRefreshTick) {
        AiBenchmarkRunner.loadSavedResult(context)
        privacyAudit = PrivacyAuditInspector.inspect(context)
    }
    val totalStorageBytes = remember(modelStates) {
        OfflineModelManager.totalStorageBytes(context)
    }
    val recommendedSpecs = remember(profile) {
        OfflineModelManager.recommendedDownloadableSpecs(profile)
    }
    val recommendedSizeMb = remember(recommendedSpecs) {
        recommendedSpecs.sumOf { it.sizeMb }
    }
    val allRecommendedReady = remember(recommendedSpecs, modelStates) {
        recommendedSpecs.isNotEmpty() && recommendedSpecs.all { spec ->
            modelStates[spec.id] is OfflineModelState.Downloaded
        }
    }

    var pendingOverrideSpec by remember { mutableStateOf<AiModelSpec?>(null) }
    var testingModelId by remember { mutableStateOf<String?>(null) }

    val tierHeadline = remember(profile.tier) {
        when (profile.tier) {
            RamTier.FLAGSHIP_12GB -> "Flagship 12GB+ • Chained Flows"
            RamTier.MID_8GB -> "Mid-Range 8GB • Dual Warm Cache"
            RamTier.BUDGET_4GB -> "Budget 4GB • On-Demand Single Load"
        }
    }

    val modelGroups = remember {
        listOf(
            "Oie Ai Conversational LLMs" to AiModelCatalog.all.filter { it.modality == AiModality.CONVERSATIONAL },
            "Voice & Multilingual STT" to AiModelCatalog.all.filter { it.modality == AiModality.SOUND },
            "Internal Background Helpers" to AiModelCatalog.all.filter { it.modality == AiModality.HELPER }
        ).filter { it.second.isNotEmpty() }
    }

    RivoSettingsScaffold(
        modifier = Modifier.settingsMotionBlur(),
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        topBar = {
            SettingsPillTopAppBar(
                title = "Offline AI & Models",
                onBackClick = { navigator.navigateUp() }
            )
        },
        containerColor = MaterialTheme.colorScheme.surface
    ) { paddingValues ->
        val navBarBottom = maxOf(
            WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding(),
            paddingValues.calculateBottomPadding()
        )

        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(top = paddingValues.calculateTopPadding()),
            contentPadding = PaddingValues(start = 16.dp, top = 16.dp, end = 16.dp, bottom = 36.dp + navBarBottom),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // 1. Device RAM & Runtime Status Card
            item {
                RivoAnimatedSection(delayMs = 0L) {
                    RivoExpressiveCard {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 16.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "%.1f GB RAM Detected".format(profile.totalRamGb),
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    Spacer(Modifier.height(2.dp))
                                    Text(
                                        text = tierHeadline,
                                        style = MaterialTheme.typography.bodySmall,
                                        fontWeight = FontWeight.Medium,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                }
                                Surface(
                                    shape = RoundedCornerShape(50),
                                    color = if (nativeReady) {
                                        MaterialTheme.colorScheme.primaryContainer
                                    } else {
                                        MaterialTheme.colorScheme.surfaceVariant
                                    }
                                ) {
                                    Text(
                                        text = when {
                                            llamaNativeReady && cactusNativeReady -> "Dual Engines Ready"
                                            llamaNativeReady -> "llama.cpp Ready"
                                            cactusNativeReady -> "Cactus Ready"
                                            else -> "Fallback Mode"
                                        },
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = if (nativeReady) {
                                            MaterialTheme.colorScheme.onPrimaryContainer
                                        } else {
                                            MaterialTheme.colorScheme.onSurfaceVariant
                                        },
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                                    )
                                }
                            }

                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                InfoPillChip("Max ${profile.maxConcurrentModels} concurrent")
                                InfoPillChip("Idle release: ${profile.idleUnloadMs / 1000L}s")
                                InfoPillChip("Storage: ${OfflineModelManager.formatBytes(totalStorageBytes)}")
                            }

                            profile.guardBlockReason?.let { reason ->
                                Surface(
                                    shape = RoundedCornerShape(12.dp),
                                    color = MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.7f),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Icon(
                                            Icons.Outlined.Info,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.onErrorContainer,
                                            modifier = Modifier.size(16.dp)
                                        )
                                        Text(
                                            text = "AI paused ($reason) · Using regex fallback",
                                            style = MaterialTheme.typography.labelMedium,
                                            color = MaterialTheme.colorScheme.onErrorContainer
                                        )
                                    }
                                }
                            }
                        }

                        CardDivider()
                        RivoSwitchListItem(
                            headline = "Battery & Thermal Guard",
                            supporting = "Pause AI below 15% battery or in Battery Saver mode",
                            leadingIcon = Icons.Outlined.BatterySaver,
                            iconContainerColor = AiColorTeal,
                            checked = batteryGuardEnabled,
                            onCheckedChange = {
                                prefs.setBoolean(PreferenceManager.KEY_OFFLINE_AI_BATTERY_GUARD, it)
                            }
                        )
                        CardDivider()
                        RivoSwitchListItem(
                            headline = "Wi-Fi Only Downloads",
                            supporting = "Avoid mobile data charges when fetching model weights",
                            leadingIcon = Icons.Outlined.Wifi,
                            iconContainerColor = AiColorBlue,
                            checked = wifiOnlyEnabled,
                            onCheckedChange = {
                                prefs.setBoolean(PreferenceManager.KEY_OFFLINE_AI_WIFI_ONLY, it)
                            }
                        )
                        CardDivider()
                        RivoSwitchListItem(
                            headline = "Show Smart Quick Replies",
                            supporting = "RAM-adaptive contextual SMS reply chips above composer",
                            leadingIcon = Icons.Outlined.AutoAwesome,
                            iconContainerColor = AiColorPurple,
                            checked = showQuickRepliesEnabled,
                            onCheckedChange = {
                                prefs.setBoolean(PreferenceManager.KEY_SMS_SHOW_QUICK_REPLIES, it)
                            }
                        )
                        CardDivider()
                        RivoSwitchListItem(
                            headline = "Show Smart Action Cards",
                            supporting = "Extract Bill Due, PNR, Flight & Courier reminder cards in Inbox",
                            leadingIcon = Icons.Outlined.ReceiptLong,
                            iconContainerColor = AiColorAmber,
                            checked = showActionCardsEnabled,
                            onCheckedChange = {
                                prefs.setBoolean(PreferenceManager.KEY_SMS_SHOW_ACTION_CARDS, it)
                            }
                        )
                        CardDivider()
                        RivoSwitchListItem(
                            headline = "Auto-Free RAM Immediately After Reply",
                            supporting = "Release native LLM models as soon as Oie Ai finishes typing (0 MB idle)",
                            leadingIcon = Icons.Outlined.CleaningServices,
                            iconContainerColor = AiColorTeal,
                            checked = autoFreeRam,
                            onCheckedChange = {
                                OieAiEngine.setAutoFreeRamEnabled(context, it)
                            }
                        )
                    }
                }
            }

            // 1b. Hindi, Hinglish & Bhashini Voice ASR Card
            item {
                RivoAnimatedSection(delayMs = 25L) {
                    RivoExpressiveCard {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 14.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Text(
                                text = "Voice Dictation Language",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                VoiceLanguageMode.entries.forEach { mode ->
                                    FilterChip(
                                        selected = selectedVoiceLang == mode,
                                        onClick = {
                                            selectedVoiceLang = mode
                                            WhistleVoiceEngine.setLanguageMode(context, mode)
                                        },
                                        label = {
                                            Text(
                                                text = mode.displayLabel,
                                                style = MaterialTheme.typography.labelMedium
                                            )
                                        }
                                    )
                                }
                            }
                            Text(
                                text = "Download Whisper Tiny Multilingual (~77.7 MB, 4GB safe) or Whisper Base Multilingual (~148 MB) below for 100% offline Hindi, Hinglish & experimental Khortha. Open Speech & Khortha Lab to add custom corrections and measure WER/CER.",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            TextButton(
                                onClick = { navigator.navigate(OieAiAudioLabScreenDestination()) },
                                contentPadding = PaddingValues(horizontal = 4.dp, vertical = 2.dp)
                            ) {
                                Text(
                                    text = "Open Speech, Languages & Khortha Lab →",
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                        }
                    }
                }
            }

            // 2. Recommended Pack Banner
            item {
                RivoAnimatedSection(delayMs = 40L) {
                    RivoExpressiveCard {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 16.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Recommended Starter Pack",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.SemiBold,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Spacer(Modifier.height(2.dp))
                                Text(
                                    text = "~%.1f MB total • Tuned for ${profile.tierLabel}".format(recommendedSizeMb),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Spacer(Modifier.width(12.dp))
                            FilledTonalButton(
                                enabled = !isPackDownloading && !allRecommendedReady && recommendedSpecs.isNotEmpty(),
                                onClick = {
                                    OfflineModelManager.downloadRecommendedPack(context)
                                },
                                shape = RoundedCornerShape(50)
                            ) {
                                if (isPackDownloading) {
                                    CircularProgressIndicator(
                                        modifier = Modifier.size(16.dp),
                                        strokeWidth = 2.dp
                                    )
                                    Spacer(Modifier.width(8.dp))
                                    Text("Downloading")
                                } else if (allRecommendedReady) {
                                    Icon(Icons.Outlined.CheckCircle, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text("Installed")
                                } else {
                                    Icon(Icons.Outlined.Download, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text("Download Pack", fontWeight = FontWeight.SemiBold)
                                }
                            }
                        }
                    }
                }
            }

            // 2b. Import Local Conversational Model (.gguf / .litertlm / .bin)
            item {
                RivoAnimatedSection(delayMs = 60L) {
                    CustomLlmImportSection(
                        customModels = customModels,
                        activeLlmId = activeLlmId
                    )
                }
            }

            // 3. Single-Task Models Grouped by Capability
            modelGroups.forEachIndexed { groupIdx, (groupTitle, models) ->
                item(key = "group_$groupTitle") {
                    RivoAnimatedSection(delayMs = (80L + groupIdx * 35L)) {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            SectionLabel(groupTitle)
                            RivoExpressiveCard {
                                models.forEachIndexed { idx, spec ->
                                    if (idx > 0) CardDivider()
                                    val state = modelStates[spec.id] ?: OfflineModelState.NotDownloaded
                                    val isRecommended = spec.id in profile.recommendedModelIds ||
                                        (spec.taskType == AiTaskType.CONVERSATIONAL_LLM && spec.minRamTier == profile.tier)
                                    val exceedsTier = OfflineModelManager.exceedsDeviceTier(spec, profile)

                                    ModelCatalogRow(
                                        spec = spec,
                                        state = state,
                                        isRecommended = isRecommended,
                                        exceedsTier = exceedsTier,
                                        isTesting = testingModelId == spec.id,
                                        onDownload = {
                                            if (exceedsTier) {
                                                pendingOverrideSpec = spec
                                            } else {
                                                OfflineModelManager.downloadModel(context, spec.id)
                                            }
                                        },
                                        onCancel = {
                                            OfflineModelManager.cancelDownload(context, spec.id)
                                        },
                                        onDelete = {
                                            OfflineModelManager.deleteModel(context, spec.id)
                                        },
                                        onSelfTest = {
                                            testingModelId = spec.id
                                            scope.launch {
                                                val res = OfflineModelManager.runQuickSelfTest(context, spec.id)
                                                testingModelId = null
                                                val msg = res.getOrElse { "Self-test error: ${it.message}" }
                                                Toast.makeText(context, msg, Toast.LENGTH_LONG).show()
                                            }
                                        }
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // 4. Live Memory & Flow Diagnostics Card
            item {
                val diagSnapshot = remember(diagRefreshTick, runtimeTelemetry, modelStates) {
                    val am = context.getSystemService(Context.ACTIVITY_SERVICE) as? ActivityManager
                    val memInfo = ActivityManager.MemoryInfo()
                    runCatching { am?.getMemoryInfo(memInfo) }
                    val rt = Runtime.getRuntime()
                    val jvmUsedMb = ((rt.totalMemory() - rt.freeMemory()) / (1024L * 1024L)).coerceAtLeast(0L)
                    val jvmMaxMb = (rt.maxMemory() / (1024L * 1024L)).coerceAtLeast(1L)
                    val availRamGb = memInfo.availMem / (1024.0 * 1024.0 * 1024.0)
                    Triple(availRamGb, jvmUsedMb, jvmMaxMb)
                }
                val (availRamGb, jvmUsedMb, jvmMaxMb) = diagSnapshot

                RivoAnimatedSection(delayMs = 160L) {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        RivoSectionHeader(title = "Runtime & Memory Diagnostics")
                        RivoExpressiveCard {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(16.dp),
                                verticalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                FlowRow(
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    InfoPillChip("llama.cpp (.gguf): ${if (llamaNativeReady) "Ready" else "Unavailable"}")
                                    InfoPillChip("whisper.cpp (.bin): ${if (whisperTelemetry.isNativeAvailable) "Ready" else "Unavailable"}")
                                    InfoPillChip("Cactus (.cact): ${if (cactusNativeReady) "Ready" else "Fallback"}")
                                    InfoPillChip("Free RAM: %.2f GB".format(availRamGb))
                                    InfoPillChip("JVM: ${jvmUsedMb}/${jvmMaxMb} MB")
                                    InfoPillChip("Tier: ${profile.tier.name}")
                                    InfoPillChip("GGUF Loaded: ${if (llamaTelemetry.isModelLoaded) llamaTelemetry.activeModelId ?: "Yes" else "0"}")
                                    InfoPillChip("Load: ${llamaTelemetry.loadTimeMs}ms")
                                    InfoPillChip("TTFT: ${llamaTelemetry.ttftMs}ms")
                                    InfoPillChip("Speed: %.1f tok/s".format(llamaTelemetry.tokensPerSec))
                                    InfoPillChip("Cactus Loaded: ${runtimeTelemetry.activeLoadedModelsCount}")
                                }

                                Text(
                                    text = "llama.cpp: ${llamaTelemetry.lastUnloadReason} (Loads ${llamaTelemetry.totalLoads}/Unloads ${llamaTelemetry.totalUnloads}) · Cactus: ${runtimeTelemetry.lastUnloadReason}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )

                                llamaTelemetry.lastError?.let { err ->
                                    Text(
                                        text = "Last llama.cpp note: $err",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.error
                                    )
                                }

                                stressReport?.let { report ->
                                    Surface(
                                        shape = RoundedCornerShape(12.dp),
                                        color = if (report.passed) {
                                            AiColorTeal.copy(alpha = 0.14f)
                                        } else {
                                            MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.7f)
                                        },
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Text(
                                            text = report.summaryLine,
                                            style = MaterialTheme.typography.labelMedium,
                                            fontWeight = FontWeight.Medium,
                                            color = if (report.passed) AiColorTeal else MaterialTheme.colorScheme.onErrorContainer,
                                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp)
                                        )
                                    }
                                }

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Button(
                                        onClick = {
                                            if (!isRunningStressTest) {
                                                isRunningStressTest = true
                                                scope.launch {
                                                    stressReport = SmartSmsFlowEngine.runStressTest(context)
                                                    diagRefreshTick++
                                                    isRunningStressTest = false
                                                }
                                            }
                                        },
                                        enabled = !isRunningStressTest,
                                        modifier = Modifier.weight(1f),
                                        shape = RoundedCornerShape(50)
                                    ) {
                                        if (isRunningStressTest) {
                                            CircularProgressIndicator(
                                                modifier = Modifier.size(16.dp),
                                                strokeWidth = 2.dp,
                                                color = MaterialTheme.colorScheme.onPrimary
                                            )
                                            Spacer(Modifier.width(6.dp))
                                        }
                                        Text(
                                            text = if (isRunningStressTest) "Testing..." else "Run AI & Memory Stress Test",
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                            style = MaterialTheme.typography.labelMedium,
                                            fontWeight = FontWeight.SemiBold
                                        )
                                    }
                                }

                                OutlinedButton(
                                    onClick = {
                                        scope.launch {
                                            LlamaCppBridge.unloadModel("Manual release from Settings")
                                            CactusRuntimeBridge.unloadNow("Manual release from Settings")
                                            AudioPipeline.releaseAll("Manual release from Settings")
                                            System.gc()
                                            diagRefreshTick++
                                            Toast.makeText(context, "Released AI model memory", Toast.LENGTH_SHORT).show()
                                        }
                                    },
                                    modifier = Modifier.fillMaxWidth(),
                                    shape = RoundedCornerShape(50)
                                ) {
                                    Icon(
                                        Icons.Outlined.CleaningServices,
                                        contentDescription = null,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Spacer(Modifier.width(6.dp))
                                    Text(
                                        text = "Force Release AI Memory",
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // 5. Real On-Device LLM / STT / Room Benchmark Card
            item {
                RivoAnimatedSection(delayMs = 190L) {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        RivoSectionHeader(title = "On-Device Performance Benchmark")
                        RivoExpressiveCard {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(16.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Text(
                                    text = "Measures cold model load, TTFT, tokens/sec, peak RAM delta, post-unload free RAM, thermal status, and Room FTS5/FTS4 query speed.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                savedBenchmark?.let { bm ->
                                    FlowRow(
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                        verticalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        InfoPillChip("Model: ${bm.llmModelId}")
                                        InfoPillChip("Load: ${bm.loadTimeMs}ms")
                                        InfoPillChip("TTFT: ${bm.ttftMs}ms")
                                        InfoPillChip("TPS: %.1f".format(bm.tokensPerSec))
                                        InfoPillChip("RAM Δ: ${bm.peakRamDeltaMb} MB")
                                        InfoPillChip("Unloaded Free: ${bm.availRamAfterUnloadMb} MB")
                                        InfoPillChip("Thermal: ${bm.thermalBefore} → ${bm.thermalAfter}")
                                        InfoPillChip("DB: ${bm.dbQueryMs}ms (${if (bm.fts5Active) "FTS5" else "FTS4"})")
                                    }
                                    Text(
                                        text = bm.summaryMessage,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                }
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Button(
                                        onClick = {
                                            if (isRunningBenchmark) {
                                                benchmarkJob?.cancel()
                                                benchmarkJob = null
                                                isRunningBenchmark = false
                                                Toast.makeText(context, "Benchmark cancelled", Toast.LENGTH_SHORT).show()
                                            } else {
                                                isRunningBenchmark = true
                                                benchmarkJob = scope.launch {
                                                    try {
                                                        val res = AiBenchmarkRunner.runBenchmark(context)
                                                        res.onFailure { err ->
                                                            Toast.makeText(
                                                                context,
                                                                err.message ?: "Benchmark failed",
                                                                Toast.LENGTH_SHORT
                                                            ).show()
                                                        }
                                                    } finally {
                                                        isRunningBenchmark = false
                                                        benchmarkJob = null
                                                        diagRefreshTick++
                                                    }
                                                }
                                            }
                                        },
                                        modifier = Modifier.fillMaxWidth(),
                                        shape = RoundedCornerShape(50)
                                    ) {
                                        if (isRunningBenchmark) {
                                            CircularProgressIndicator(
                                                modifier = Modifier.size(16.dp),
                                                strokeWidth = 2.dp,
                                                color = MaterialTheme.colorScheme.onPrimary
                                            )
                                            Spacer(Modifier.width(8.dp))
                                            Text("Running Benchmark (Tap to Cancel)")
                                        } else {
                                            Text(
                                                text = "Run LLM & Memory Benchmark",
                                                style = MaterialTheme.typography.labelMedium,
                                                fontWeight = FontWeight.SemiBold
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // 6. Privacy, Keystore & Permission Audit Card
            item {
                RivoAnimatedSection(delayMs = 220L) {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        RivoSectionHeader(title = "Privacy & Security Audit")
                        RivoExpressiveCard {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(16.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                val report = privacyAudit
                                if (report != null) {
                                    FlowRow(
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                        verticalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        InfoPillChip("Checks: ${report.passedCount}/${report.items.size}")
                                        InfoPillChip("Dialer Role: ${if (report.isDefaultDialer) "Active" else "Not Default"}")
                                        InfoPillChip("SMS Role: ${if (report.isDefaultSms) "Active" else "Not Default"}")
                                        InfoPillChip("Mic: ${if (report.hasMicrophone) "Granted" else "Denied"}")
                                        InfoPillChip("Notifs: ${if (report.hasNotifications) "Granted" else "Denied"}")
                                    }
                                    report.items.forEachIndexed { idx, item ->
                                        if (idx > 0) {
                                            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f))
                                        }
                                        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                            Row(
                                                modifier = Modifier.fillMaxWidth(),
                                                horizontalArrangement = Arrangement.SpaceBetween,
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                Text(
                                                    text = item.title,
                                                    style = MaterialTheme.typography.labelMedium,
                                                    fontWeight = FontWeight.SemiBold
                                                )
                                                Text(
                                                    text = item.status,
                                                    style = MaterialTheme.typography.labelSmall,
                                                    fontWeight = FontWeight.Bold,
                                                    color = if (item.passed) AiColorTeal else AiColorAmber
                                                )
                                            }
                                            Text(
                                                text = item.detail,
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                    }
                                    OutlinedButton(
                                        onClick = {
                                            runCatching {
                                                context.startActivity(
                                                    Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
                                                        data = Uri.fromParts("package", context.packageName, null)
                                                        flags = Intent.FLAG_ACTIVITY_NEW_TASK
                                                    }
                                                )
                                            }
                                        },
                                        modifier = Modifier.fillMaxWidth(),
                                        shape = RoundedCornerShape(50)
                                    ) {
                                        Text("Open System Permissions & Defaults")
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // 7. Non-Destructive Regression Self-Test Card
            item {
                RivoAnimatedSection(delayMs = 250L) {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        RivoSectionHeader(title = "Ecosystem Regression Self-Tests")
                        RivoExpressiveCard {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(16.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Text(
                                    text = "Runs safe local dry-run assertions (routing, prompt-injection stripping, SMS confirmation gate, Hidden Contact isolation, Finance anti-hallucination, Schedule ambiguity, Room v3, corrupt GGUF check) without sending any SMS or modifying user data.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                regressionReport?.let { suite ->
                                    Text(
                                        text = "Result: ${suite.passedCount}/${suite.checks.size} checks passed",
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = if (suite.allPassed) AiColorTeal else MaterialTheme.colorScheme.error
                                    )
                                    suite.checks.forEach { chk ->
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Column(modifier = Modifier.weight(1f)) {
                                                Text(
                                                    text = chk.name,
                                                    style = MaterialTheme.typography.labelMedium,
                                                    fontWeight = FontWeight.SemiBold
                                                )
                                                Text(
                                                    text = chk.detail,
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                                )
                                            }
                                            Text(
                                                text = if (chk.passed) "PASS" else "FAIL",
                                                style = MaterialTheme.typography.labelSmall,
                                                fontWeight = FontWeight.Bold,
                                                color = if (chk.passed) AiColorTeal else MaterialTheme.colorScheme.error
                                            )
                                        }
                                    }
                                }
                                FilledTonalButton(
                                    onClick = {
                                        if (!isRunningRegression) {
                                            isRunningRegression = true
                                            scope.launch {
                                                regressionReport = OieAiRegressionRunner.runSafeSuite(context)
                                                isRunningRegression = false
                                                diagRefreshTick++
                                            }
                                        }
                                    },
                                    enabled = !isRunningRegression,
                                    modifier = Modifier.fillMaxWidth(),
                                    shape = RoundedCornerShape(50)
                                ) {
                                    if (isRunningRegression) {
                                        CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
                                        Spacer(Modifier.width(8.dp))
                                        Text("Running Safe Self-Tests…")
                                    } else {
                                        Text(
                                            text = "Run Ecosystem Self-Tests",
                                            style = MaterialTheme.typography.labelMedium,
                                            fontWeight = FontWeight.SemiBold
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    pendingOverrideSpec?.let { spec ->
        AlertDialog(
            onDismissRequest = { pendingOverrideSpec = null },
            title = { Text("Exceeds Device RAM Tier", fontWeight = FontWeight.Bold) },
            text = {
                Text(
                    "${spec.name} recommends ${spec.minRamTier.label}, while your device is in ${profile.tierLabel}. Download anyway?"
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        OfflineModelManager.downloadModel(context, spec.id, overrideTierLimit = true)
                        pendingOverrideSpec = null
                    }
                ) {
                    Text("Download Anyway")
                }
            },
            dismissButton = {
                TextButton(onClick = { pendingOverrideSpec = null }) {
                    Text("Cancel")
                }
            }
        )
    }
}

@Composable
private fun InfoPillChip(text: String) {
    Surface(
        shape = RoundedCornerShape(8.dp),
        color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.7f)
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSecondaryContainer,
            fontWeight = FontWeight.Medium,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ModelCatalogRow(
    spec: AiModelSpec,
    state: OfflineModelState,
    isRecommended: Boolean,
    exceedsTier: Boolean,
    isTesting: Boolean,
    onDownload: () -> Unit,
    onCancel: () -> Unit,
    onDelete: () -> Unit,
    onSelfTest: () -> Unit
) {
    val tierTag = when (spec.minRamTier) {
        RamTier.BUDGET_4GB -> "4GB Safe"
        RamTier.MID_8GB -> "8GB+"
        RamTier.FLAGSHIP_12GB -> "12GB+"
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = spec.name,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(Modifier.height(2.dp))
                Text(
                    text = spec.taskSummary,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Spacer(Modifier.width(10.dp))
            when (state) {
                is OfflineModelState.NotDownloaded -> {
                    if (spec.downloadUrl != null) {
                        FilledTonalButton(
                            onClick = onDownload,
                            shape = RoundedCornerShape(50),
                            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 6.dp)
                        ) {
                            Icon(Icons.Outlined.Download, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Download", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.SemiBold)
                        }
                    } else {
                        Surface(
                            shape = RoundedCornerShape(50),
                            color = MaterialTheme.colorScheme.surfaceContainerHighest
                        ) {
                            Text(
                                text = "Catalog",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                            )
                        }
                    }
                }
                is OfflineModelState.Downloading, is OfflineModelState.Verifying -> {
                    IconButton(onClick = onCancel) {
                        Icon(
                            Icons.Outlined.Close,
                            contentDescription = "Cancel download",
                            tint = MaterialTheme.colorScheme.error
                        )
                    }
                }
                is OfflineModelState.Downloaded -> {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        if (spec.downloadUrl != null || spec.bundled) {
                            FilledTonalIconButton(
                                enabled = !isTesting,
                                onClick = onSelfTest,
                                modifier = Modifier.size(34.dp)
                            ) {
                                if (isTesting) {
                                    CircularProgressIndicator(
                                        modifier = Modifier.size(16.dp),
                                        strokeWidth = 2.dp
                                    )
                                } else {
                                    Icon(
                                        Icons.Outlined.PlayArrow,
                                        contentDescription = "Quick Self-Test",
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }
                        }
                        if (!spec.bundled) {
                            IconButton(
                                onClick = onDelete,
                                modifier = Modifier.size(34.dp)
                            ) {
                                Icon(
                                    Icons.Outlined.Delete,
                                    contentDescription = "Delete model",
                                    tint = MaterialTheme.colorScheme.error,
                                    modifier = Modifier.size(19.dp)
                                )
                            }
                        }
                    }
                }
                is OfflineModelState.Error -> {
                    FilledTonalButton(
                        onClick = onDownload,
                        shape = RoundedCornerShape(50),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)
                    ) {
                        Text("Retry", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.SemiBold)
                    }
                }
            }
        }

        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Surface(
                shape = RoundedCornerShape(6.dp),
                color = MaterialTheme.colorScheme.surfaceContainerHighest
            ) {
                Text(
                    text = "%.1f MB".format(spec.sizeMb),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                )
            }
            if (isRecommended) {
                Surface(
                    shape = RoundedCornerShape(6.dp),
                    color = AiColorTeal.copy(alpha = 0.16f)
                ) {
                    Text(
                        text = "Recommended",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = AiColorTeal,
                        modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                    )
                }
            }
            Surface(
                shape = RoundedCornerShape(6.dp),
                color = if (exceedsTier) {
                    AiColorAmber.copy(alpha = 0.16f)
                } else {
                    AiColorPurple.copy(alpha = 0.14f)
                }
            ) {
                Text(
                    text = tierTag,
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = if (exceedsTier) AiColorAmber else AiColorPurple,
                    modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                )
            }
            if (spec.bundled) {
                Surface(
                    shape = RoundedCornerShape(6.dp),
                    color = MaterialTheme.colorScheme.primaryContainer
                ) {
                    Text(
                        text = "Built-in",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                        modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                    )
                }
            }
            if (spec.taskType == AiTaskType.SPEECH_TO_TEXT && spec.downloadUrl.endsWith(".bin", ignoreCase = true)) {
                Surface(
                    shape = RoundedCornerShape(6.dp),
                    color = AiColorBlue.copy(alpha = 0.14f)
                ) {
                    Text(
                        text = "Native whisper.cpp in Phase 4",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Medium,
                        color = AiColorBlue,
                        modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                    )
                }
            }
        }

        when (state) {
            is OfflineModelState.Downloading -> {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    if (state.totalBytes > 0L) {
                        LinearProgressIndicator(
                            progress = { (state.progressPercent / 100f).coerceIn(0f, 1f) },
                            modifier = Modifier.fillMaxWidth()
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = "${OfflineModelManager.formatBytes(state.downloadedBytes)} / ${OfflineModelManager.formatBytes(state.totalBytes)}",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Text(
                                text = "${state.progressPercent}%",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                    } else {
                        LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
                        Text(
                            text = "Downloaded ${OfflineModelManager.formatBytes(state.downloadedBytes)}...",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
            is OfflineModelState.Verifying -> {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
                    Text(
                        text = "Verifying checksum...",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
            }
            is OfflineModelState.Error -> {
                Text(
                    text = state.message,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.error
                )
            }
            else -> Unit
        }
    }
}
