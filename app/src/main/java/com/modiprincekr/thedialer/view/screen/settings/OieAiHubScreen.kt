package com.modiprincekr.thedialer.view.screen.settings

import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.ChevronRight
import androidx.compose.material.icons.outlined.CleaningServices
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.Download
import androidx.compose.material.icons.outlined.FileOpen
import androidx.compose.material.icons.outlined.GraphicEq
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.outlined.Memory
import androidx.compose.material.icons.outlined.Psychology
import androidx.compose.material.icons.outlined.RadioButtonUnchecked
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material.icons.outlined.TouchApp
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.modiprincekr.thedialer.ai.AiModelCatalog
import com.modiprincekr.thedialer.ai.AiModelSpec
import com.modiprincekr.thedialer.ai.DeviceCapabilityDetector
import com.modiprincekr.thedialer.ai.OfflineModelManager
import com.modiprincekr.thedialer.ai.OfflineModelState
import com.modiprincekr.thedialer.ai.OieAiEngine
import com.modiprincekr.thedialer.ai.OieAiMemoryManager
import com.modiprincekr.thedialer.ai.core.ActionHistoryStore
import com.modiprincekr.thedialer.ai.core.ActionStatus
import com.modiprincekr.thedialer.ai.memory.MemoryRepository
import com.modiprincekr.thedialer.ai.scheduling.ScheduledTaskRepository
import com.modiprincekr.thedialer.ai.scheduling.ScheduledTaskStatus
import com.modiprincekr.thedialer.controller.util.PreferenceManager
import com.modiprincekr.thedialer.view.components.LearnedMemoryRow
import com.modiprincekr.thedialer.view.components.OieAiOrbAvatar
import com.modiprincekr.thedialer.view.components.TeachOieAiDialog
import com.modiprincekr.thedialer.view.components.RivoAnimatedSection
import com.modiprincekr.thedialer.view.components.RivoExpressiveCard
import com.modiprincekr.thedialer.view.components.RivoListItem
import com.modiprincekr.thedialer.view.components.RivoSectionHeader
import com.modiprincekr.thedialer.view.components.RivoSettingsScaffold
import com.modiprincekr.thedialer.view.components.RivoSwitchListItem
import com.modiprincekr.thedialer.view.components.SettingsPillTopAppBar
import com.modiprincekr.thedialer.view.components.settingsSearchHighlight
import com.modiprincekr.thedialer.view.theme.SettingsTransitionStyle
import com.modiprincekr.thedialer.view.theme.settingsMotionBlur
import com.ramcosta.composedestinations.annotation.Destination
import com.ramcosta.composedestinations.annotation.RootGraph
import com.ramcosta.composedestinations.generated.destinations.OfflineAiSettingsScreenDestination
import com.ramcosta.composedestinations.generated.destinations.OieAiActionHistoryScreenDestination
import com.ramcosta.composedestinations.generated.destinations.OieAiAudioLabScreenDestination
import com.ramcosta.composedestinations.generated.destinations.OieAiChatScreenDestination
import com.ramcosta.composedestinations.generated.destinations.OieAiMemoryScreenDestination
import com.ramcosta.composedestinations.generated.destinations.OieAiScheduledTasksScreenDestination
import com.ramcosta.composedestinations.navigation.DestinationsNavigator
import kotlinx.coroutines.launch
import org.koin.compose.koinInject

private val OieRoyalBlue = Color(0xFF2B32FF)
private val OieTeal = Color(0xFF00796B)
private val OiePurple = Color(0xFF6750A4)

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Destination<RootGraph>(style = SettingsTransitionStyle::class)
@Composable
fun OieAiHubScreen(
    navigator: DestinationsNavigator,
    highlightKey: String? = null
) {
    val context = LocalContext.current
    val prefs = koinInject<PreferenceManager>()
    val scope = rememberCoroutineScope()
    val settingsVer by prefs.settingsChanged.collectAsState()
    var highlightedKey by remember { mutableStateOf(highlightKey) }

    LaunchedEffect(Unit) {
        OfflineModelManager.initialize(context)
        OieAiMemoryManager.initialize(context)
        MemoryRepository.initializeAsync(context)
        ScheduledTaskRepository.initializeAsync(context)
        ActionHistoryStore.initialize(context)
    }

    val modelStates by OfflineModelManager.states.collectAsState()
    val customModels by OfflineModelManager.customModels.collectAsState()
    val learnedMemories by OieAiMemoryManager.memories.collectAsState()
    val roomMemories by MemoryRepository.memories.collectAsState()
    val fts5Active by MemoryRepository.isFts5Active.collectAsState()
    val scheduledTasks by ScheduledTaskRepository.tasks.collectAsState()
    val actionHistoryEntries by ActionHistoryStore.entries.collectAsState()
    var showTeachDialog by remember { mutableStateOf(false) }
    var heavyConfirmSpec by remember { mutableStateOf<AiModelSpec?>(null) }
    var customUrlSpec by remember { mutableStateOf<AiModelSpec?>(null) }
    val profile = remember(settingsVer, modelStates) { DeviceCapabilityDetector.detect(context) }

    val orbFabEnabled = remember(settingsVer) {
        prefs.getBoolean(PreferenceManager.KEY_OIE_AI_FAB_ENABLED, true)
    }
    val autoFreeRam = remember(settingsVer, profile.tier) {
        OieAiEngine.isAutoFreeRamEnabled(context)
    }
    val activeLlmId = remember(settingsVer, customModels) {
        OfflineModelManager.getActiveLlmId(context)
    }
    val resolvedLlm = remember(settingsVer, modelStates, customModels) {
        OfflineModelManager.resolvePreferredConversationalModel(context)?.first ?: "Grounded Fast Engine"
    }

    RivoSettingsScaffold(
        modifier = Modifier.settingsMotionBlur(),
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        topBar = {
            SettingsPillTopAppBar(
                title = "Oie Ai",
                onBackClick = { navigator.navigateUp() }
            )
        }
    ) { padding ->
        val navBarBottom = maxOf(
            WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding(),
            padding.calculateBottomPadding()
        )
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(top = padding.calculateTopPadding()),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 24.dp + navBarBottom),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // 1. Oie Ai Hero Card
            item {
                RivoAnimatedSection(delayMs = 0L) {
                    RivoExpressiveCard {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(18.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            OieAiOrbAvatar(size = 82.dp)
                            Text(
                                text = "Oie Ai Assistant",
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = "${profile.tierLabel} • Active: $resolvedLlm",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Button(
                                onClick = { navigator.navigate(OieAiChatScreenDestination()) },
                                colors = ButtonDefaults.buttonColors(containerColor = OieRoyalBlue),
                                shape = RoundedCornerShape(50),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Icon(Icons.Outlined.AutoAwesome, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(8.dp))
                                Text("Open Oie Ai Chat", fontWeight = FontWeight.SemiBold)
                            }
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterHorizontally),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                listOf(
                                    "Last call kiska tha?",
                                    "Iss mahine UPI se kitna kharch hua?",
                                    "Aaj ke missed calls dikhao"
                                ).forEach { prompt ->
                                    Surface(
                                        onClick = {
                                            navigator.navigate(OieAiChatScreenDestination(initialPrompt = prompt))
                                        },
                                        shape = RoundedCornerShape(50),
                                        color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.7f)
                                    ) {
                                        Text(
                                            text = prompt,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSecondaryContainer,
                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // 2. Oie Ai Placement & RAM Controls
            item {
                RivoAnimatedSection(delayMs = 40L) {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        RivoSectionHeader(title = "Orb & Memory Behavior")
                        RivoExpressiveCard {
                            RivoSwitchListItem(
                                headline = "Floating Oie Ai Orb Button",
                                supporting = "Show the glowing Oie Ai orb in bottom-right on the Home / Recents screen",
                                leadingIcon = Icons.Outlined.TouchApp,
                                iconContainerColor = OieRoyalBlue,
                                checked = orbFabEnabled,
                                modifier = Modifier.settingsSearchHighlight("oie_ai_fab", highlightedKey) {
                                    highlightedKey = null
                                },
                                onCheckedChange = {
                                    prefs.setBoolean(PreferenceManager.KEY_OIE_AI_FAB_ENABLED, it)
                                }
                            )
                            HorizontalDivider(
                                Modifier.padding(horizontal = 16.dp),
                                color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f)
                            )
                            RivoSwitchListItem(
                                headline = "Auto-Free RAM Immediately After Reply",
                                supporting = "Release all native LLM models right after reply finishes so background RAM returns to 0 MB (default on 4 GB / 8 GB)",
                                leadingIcon = Icons.Outlined.CleaningServices,
                                iconContainerColor = OieTeal,
                                checked = autoFreeRam,
                                modifier = Modifier.settingsSearchHighlight("oie_ai_auto_free_ram", highlightedKey) {
                                    highlightedKey = null
                                },
                                onCheckedChange = {
                                    OieAiEngine.setAutoFreeRamEnabled(context, it)
                                }
                            )
                            HorizontalDivider(
                                Modifier.padding(horizontal = 16.dp),
                                color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f)
                            )
                            val searchLabel = if (fts5Active) "FTS5" else "FTS4"
                            val memSupporting = remember(roomMemories.size, searchLabel) {
                                "${roomMemories.size} stored • $searchLabel search & privacy controls"
                            }
                            RivoListItem(
                                headline = "Long-Term Memory & Controls",
                                supporting = memSupporting,
                                leadingIcon = Icons.Outlined.Psychology,
                                iconContainerColor = OieRoyalBlue,
                                trailingIcon = Icons.Outlined.ChevronRight,
                                onClick = { navigator.navigate(OieAiMemoryScreenDestination) }
                            )
                            HorizontalDivider(
                                Modifier.padding(horizontal = 16.dp),
                                color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f)
                            )
                            val activeTaskCount = remember(scheduledTasks) {
                                scheduledTasks.count {
                                    it.statusEnum() in setOf(
                                        ScheduledTaskStatus.SCHEDULED,
                                        ScheduledTaskStatus.SNOOZED,
                                        ScheduledTaskStatus.MISSED
                                    )
                                }
                            }
                            RivoListItem(
                                headline = "Scheduled Tasks & Reminders",
                                supporting = if (activeTaskCount == 0) "Manage persistent alarms, recurring & follow-up reminders" else "$activeTaskCount active or due reminder${if (activeTaskCount == 1) "" else "s"}",
                                leadingIcon = Icons.Outlined.Schedule,
                                iconContainerColor = OieTeal,
                                trailingIcon = Icons.Outlined.ChevronRight,
                                onClick = { navigator.navigate(OieAiScheduledTasksScreenDestination) }
                            )
                            HorizontalDivider(
                                Modifier.padding(horizontal = 16.dp),
                                color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f)
                            )
                            val pendingHistoryCount = remember(actionHistoryEntries) {
                                actionHistoryEntries.count { it.status == ActionStatus.PENDING }
                            }
                            val historySupporting = remember(actionHistoryEntries.size, pendingHistoryCount) {
                                when {
                                    actionHistoryEntries.isEmpty() -> "View verified AI executions & 1-tap Undo"
                                    pendingHistoryCount > 0 -> "${actionHistoryEntries.size} recorded • $pendingHistoryCount pending confirmation"
                                    else -> "${actionHistoryEntries.size} recorded action${if (actionHistoryEntries.size == 1) "" else "s"} • 1-tap Undo"
                                }
                            }
                            RivoListItem(
                                headline = "Action History & Undo",
                                supporting = historySupporting,
                                leadingIcon = Icons.Outlined.History,
                                iconContainerColor = OieRoyalBlue,
                                trailingIcon = Icons.Outlined.ChevronRight,
                                onClick = { navigator.navigate(OieAiActionHistoryScreenDestination) }
                            )
                            HorizontalDivider(
                                Modifier.padding(horizontal = 16.dp),
                                color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f)
                            )
                            RivoListItem(
                                headline = "Diagnostics, Privacy & Benchmarks",
                                supporting = "Manage AI models, LLM benchmarks, security audit & ecosystem self-tests",
                                leadingIcon = Icons.Outlined.Memory,
                                iconContainerColor = OiePurple,
                                trailingIcon = Icons.Outlined.ChevronRight,
                                onClick = { navigator.navigate(OfflineAiSettingsScreenDestination()) }
                            )
                            HorizontalDivider(
                                Modifier.padding(horizontal = 16.dp),
                                color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f)
                            )
                            RivoListItem(
                                headline = "Speech, Languages & Khortha Lab",
                                supporting = "Whisper backend status, correction dictionary, WER/CER eval & summarizer",
                                leadingIcon = Icons.Outlined.GraphicEq,
                                iconContainerColor = OieTeal,
                                trailingIcon = Icons.Outlined.ChevronRight,
                                onClick = { navigator.navigate(OieAiAudioLabScreenDestination()) }
                            )
                        }
                    }
                }
            }

            // 3. Import Custom Local LLM (.gguf / .litertlm / .bin)
            item {
                RivoAnimatedSection(delayMs = 80L) {
                    CustomLlmImportSection(
                        modifier = Modifier.settingsSearchHighlight("oie_ai_import_llm", highlightedKey) {
                            highlightedKey = null
                        },
                        customModels = customModels,
                        activeLlmId = activeLlmId
                    )
                }
            }

            // 4. Recommended Conversational LLMs for this Device
            item {
                val llmSpecs = remember(profile.tier) {
                    val rec = AiModelCatalog.conversationalModelsForTier(profile.tier)
                    val rest = AiModelCatalog.conversationalModels().filterNot { it in rec }
                    rec + rest
                }
                RivoAnimatedSection(delayMs = 120L) {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        RivoSectionHeader(title = "Conversational LLMs (RAM Adaptive)")
                        RivoExpressiveCard {
                            llmSpecs.forEachIndexed { idx, spec ->
                                if (idx > 0) {
                                    HorizontalDivider(
                                        Modifier.padding(horizontal = 16.dp),
                                        color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f)
                                    )
                                }
                                ConversationalLlmRow(
                                    spec = spec,
                                    state = modelStates[spec.id] ?: OfflineModelState.NotDownloaded,
                                    isRecommended = !spec.isHeavyModel && spec.minRamTier == profile.tier,
                                    isActive = activeLlmId == spec.id,
                                    onDownload = {
                                        val isTightRam = spec.isHeavyModel && (profile.availableRamGb < 3.5 || profile.totalRamGb < 10.0)
                                        if (isTightRam) {
                                            heavyConfirmSpec = spec
                                        } else {
                                            OfflineModelManager.downloadModel(
                                                context = context,
                                                modelId = spec.id,
                                                overrideTierLimit = true
                                            )
                                        }
                                    },
                                    onCancel = {
                                        OfflineModelManager.cancelDownload(context, spec.id)
                                    },
                                    onSelect = {
                                        OfflineModelManager.setActiveLlmId(context, spec.id)
                                        Toast.makeText(context, "${spec.name} selected for Oie Ai", Toast.LENGTH_SHORT).show()
                                    },
                                    onDelete = {
                                        OfflineModelManager.deleteModel(context, spec.id)
                                    },
                                    onOpenBrowser = spec.browserUrl?.let { bUrl ->
                                        {
                                            runCatching {
                                                context.startActivity(
                                                    Intent(Intent.ACTION_VIEW, Uri.parse(bUrl))
                                                        .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                                                )
                                            }
                                        }
                                    },
                                    onOpenCustomUrl = if (spec.isHeavyModel) {
                                        { customUrlSpec = spec }
                                    } else null
                                )
                            }
                        }
                    }
                }
            }

            // 5. Continuous Learning — Learned Memory
            item {
                RivoAnimatedSection(delayMs = 150L) {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            RivoSectionHeader(title = "Learned Memory (${learnedMemories.size})")
                            FilledTonalButton(
                                onClick = { showTeachDialog = true },
                                shape = RoundedCornerShape(50),
                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)
                            ) {
                                Icon(Icons.Outlined.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("Teach Oie Ai", style = MaterialTheme.typography.labelMedium)
                            }
                        }
                        RivoExpressiveCard {
                            if (learnedMemories.isEmpty()) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(16.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Outlined.Psychology,
                                        contentDescription = null,
                                        tint = OieRoyalBlue
                                    )
                                    Text(
                                        text = "Oie Ai automatically learns birthdays, preferences, and facts as you chat — or tap + Teach Oie Ai above.",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            } else {
                                learnedMemories.forEachIndexed { idx, mem ->
                                    if (idx > 0) {
                                        HorizontalDivider(
                                            Modifier.padding(horizontal = 16.dp),
                                            color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f)
                                        )
                                    }
                                    LearnedMemoryRow(
                                        item = mem,
                                        onDelete = {
                                            OieAiMemoryManager.deleteMemory(context, mem.id)
                                        }
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showTeachDialog) {
        TeachOieAiDialog(
            onDismiss = { showTeachDialog = false },
            onSave = { cat, subj, value ->
                OieAiMemoryManager.addOrUpdateMemory(context, cat, subj, value)
                Toast.makeText(context, "Saved to Oie Ai memory", Toast.LENGTH_SHORT).show()
            }
        )
    }

    heavyConfirmSpec?.let { spec ->
        AlertDialog(
            onDismissRequest = { heavyConfirmSpec = null },
            title = { Text("Heavy Model Warning") },
            text = {
                Text(
                    "${spec.name} is ~${"%.2f".format(spec.sizeMb / 1024.0)} GB. Your device shows %.1f GB total / %.1f GB free RAM.\n\nIt uses mmap + compact 1024-token context and auto-unloads when idle, but may be tight or slow on 8 GB phones. Continue download?".format(
                        profile.totalRamGb,
                        profile.availableRamGb
                    )
                )
            },
            confirmButton = {
                FilledTonalButton(onClick = {
                    val id = spec.id
                    heavyConfirmSpec = null
                    OfflineModelManager.downloadModel(
                        context = context,
                        modelId = id,
                        overrideTierLimit = true
                    )
                }) { Text("Download") }
            },
            dismissButton = {
                TextButton(onClick = { heavyConfirmSpec = null }) { Text("Cancel") }
            }
        )
    }

    customUrlSpec?.let { spec ->
        var urlInput by remember { mutableStateOf(spec.downloadUrl) }
        var tokenInput by remember { mutableStateOf(prefs.getString(PreferenceManager.KEY_OIE_AI_HF_TOKEN, "").orEmpty()) }
        AlertDialog(
            onDismissRequest = { customUrlSpec = null },
            title = { Text("Custom URL / HF Token") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        "Optional: override the direct HTTPS .gguf download URL or add a Hugging Face token for gated mirrors.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    OutlinedTextField(
                        value = urlInput,
                        onValueChange = { urlInput = it },
                        label = { Text("Direct HTTPS URL") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = tokenInput,
                        onValueChange = { tokenInput = it },
                        label = { Text("HF Token (optional)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                FilledTonalButton(onClick = {
                    val trimmedUrl = urlInput.trim()
                    val trimmedToken = tokenInput.trim()
                    prefs.setString(PreferenceManager.KEY_OIE_AI_HF_TOKEN, trimmedToken)
                    customUrlSpec = null
                    OfflineModelManager.downloadModel(
                        context = context,
                        modelId = spec.id,
                        overrideTierLimit = true,
                        customUrlOverride = trimmedUrl.ifBlank { null },
                        hfTokenOverride = trimmedToken.ifBlank { null }
                    )
                }) { Text("Start Download") }
            },
            dismissButton = {
                TextButton(onClick = { customUrlSpec = null }) { Text("Cancel") }
            }
        )
    }
}

/**
 * Shared section used by both OieAiHubScreen & OfflineAiSettingsScreen for importing local
 * `.gguf` / `.litertlm` / `.bin` / `.cact` models cleanly via Android SAF OpenDocument.
 */
@Composable
fun CustomLlmImportSection(
    modifier: Modifier = Modifier,
    customModels: List<com.modiprincekr.thedialer.ai.CustomImportedModel>,
    activeLlmId: String?
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var isImporting by remember { mutableStateOf(false) }

    val importLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null && !isImporting) {
            isImporting = true
            scope.launch {
                val res = OfflineModelManager.importCustomModel(context, uri)
                isImporting = false
                res.onSuccess { model ->
                    Toast.makeText(context, "Imported ${model.name} (${OfflineModelManager.formatBytes(model.sizeBytes)})", Toast.LENGTH_SHORT).show()
                }.onFailure { err ->
                    Toast.makeText(context, err.message ?: "Import failed", Toast.LENGTH_LONG).show()
                }
            }
        }
    }

    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(8.dp)) {
        RivoSectionHeader(title = "Import Local Model (.gguf / .litertlm / .bin)")
        RivoExpressiveCard {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = "Load any local quantized `.gguf`, `.litertlm`, `.bin`, or `.cact` model directly from phone storage.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                OutlinedButton(
                    onClick = { importLauncher.launch(arrayOf("*/*")) },
                    enabled = !isImporting,
                    shape = RoundedCornerShape(50),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    if (isImporting) {
                        CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
                        Spacer(Modifier.width(8.dp))
                        Text("Copying model into private storage…")
                    } else {
                        Icon(Icons.Outlined.FileOpen, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text("Import Custom Model (.gguf / .litertlm / .bin)", fontWeight = FontWeight.SemiBold)
                    }
                }
                customModels.forEach { custom ->
                    val isSelected = activeLlmId == custom.id
                    Surface(
                        onClick = {
                            OfflineModelManager.setActiveLlmId(context, custom.id)
                            Toast.makeText(context, "${custom.name} activated", Toast.LENGTH_SHORT).show()
                        },
                        shape = RoundedCornerShape(14.dp),
                        color = if (isSelected) OieRoyalBlue.copy(alpha = 0.12f) else MaterialTheme.colorScheme.surfaceContainerHighest.copy(alpha = 0.55f),
                        border = BorderStroke(
                            0.75.dp,
                            if (isSelected) OieRoyalBlue.copy(alpha = 0.5f) else Color.Transparent
                        ),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(
                                    imageVector = if (isSelected) Icons.Outlined.CheckCircle else Icons.Outlined.RadioButtonUnchecked,
                                    contentDescription = null,
                                    tint = if (isSelected) OieRoyalBlue else MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(18.dp)
                                )
                                Column {
                                    Text(
                                        text = custom.name,
                                        style = MaterialTheme.typography.bodyMedium,
                                        fontWeight = FontWeight.SemiBold,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = ".${custom.extension} • ${OfflineModelManager.formatBytes(custom.sizeBytes)}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                            IconButton(
                                onClick = { OfflineModelManager.deleteCustomModel(context, custom.id) },
                                modifier = Modifier.size(32.dp)
                            ) {
                                Icon(
                                    Icons.Outlined.Delete,
                                    contentDescription = "Remove imported model",
                                    tint = MaterialTheme.colorScheme.error,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ConversationalLlmRow(
    spec: AiModelSpec,
    state: OfflineModelState,
    isRecommended: Boolean,
    isActive: Boolean,
    onDownload: () -> Unit,
    onCancel: () -> Unit,
    onSelect: () -> Unit,
    onDelete: () -> Unit,
    onOpenBrowser: (() -> Unit)? = null,
    onOpenCustomUrl: (() -> Unit)? = null
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = spec.name,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    if (spec.isHeavyModel) {
                        Surface(
                            shape = RoundedCornerShape(6.dp),
                            color = MaterialTheme.colorScheme.secondaryContainer
                        ) {
                            Text(
                                text = "Heavy • 8GB+ Tight",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSecondaryContainer,
                                fontWeight = FontWeight.SemiBold,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                            )
                        }
                    } else if (isRecommended) {
                        Surface(
                            shape = RoundedCornerShape(6.dp),
                            color = OieTeal.copy(alpha = 0.16f)
                        ) {
                            Text(
                                text = "RAM Match",
                                style = MaterialTheme.typography.labelSmall,
                                color = OieTeal,
                                fontWeight = FontWeight.SemiBold,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                            )
                        }
                    }
                }
                Text(
                    text = spec.taskSummary,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Spacer(Modifier.width(8.dp))
            when (state) {
                is OfflineModelState.NotDownloaded -> {
                    FilledTonalButton(
                        onClick = onDownload,
                        shape = RoundedCornerShape(50),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)
                    ) {
                        Icon(Icons.Outlined.Download, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Get", style = MaterialTheme.typography.labelMedium)
                    }
                }
                is OfflineModelState.Error -> {
                    FilledTonalButton(
                        onClick = onDownload,
                        shape = RoundedCornerShape(50),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)
                    ) {
                        Text("Retry", style = MaterialTheme.typography.labelMedium)
                    }
                }
                is OfflineModelState.Downloading, is OfflineModelState.Verifying -> {
                    OutlinedButton(
                        onClick = onCancel,
                        shape = RoundedCornerShape(50),
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp)
                    ) {
                        Text("Cancel", style = MaterialTheme.typography.labelSmall)
                    }
                }
                is OfflineModelState.Downloaded -> {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        FilledTonalButton(
                            onClick = onSelect,
                            shape = RoundedCornerShape(50),
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp)
                        ) {
                            Text(if (isActive) "Active" else "Use", style = MaterialTheme.typography.labelSmall)
                        }
                        IconButton(onClick = onDelete, modifier = Modifier.size(32.dp)) {
                            Icon(Icons.Outlined.Delete, contentDescription = "Delete", tint = MaterialTheme.colorScheme.error, modifier = Modifier.size(18.dp))
                        }
                    }
                }
            }
        }
        when (state) {
            is OfflineModelState.Downloading -> {
                if (state.totalBytes > 0L) {
                    LinearProgressIndicator(
                        progress = { (state.progressPercent / 100f).coerceIn(0f, 1f) },
                        modifier = Modifier.fillMaxWidth()
                    )
                    Text(
                        text = "${OfflineModelManager.formatBytes(state.downloadedBytes)} / ${OfflineModelManager.formatBytes(state.totalBytes)} (${state.progressPercent}%)",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                } else {
                    LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
                    Text(
                        text = "Connecting… (${OfflineModelManager.formatBytes(state.downloadedBytes)})",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
            is OfflineModelState.Verifying -> {
                LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
                Text("Verifying model…", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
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
        if (onOpenBrowser != null || onOpenCustomUrl != null) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.padding(top = 2.dp)
            ) {
                if (onOpenBrowser != null) {
                    TextButton(
                        onClick = onOpenBrowser,
                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp)
                    ) {
                        Text("Download in Browser", style = MaterialTheme.typography.labelSmall)
                    }
                }
                if (onOpenCustomUrl != null) {
                    TextButton(
                        onClick = onOpenCustomUrl,
                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp)
                    ) {
                        Text("HF Token / Custom URL", style = MaterialTheme.typography.labelSmall)
                    }
                }
            }
        }
    }
}
