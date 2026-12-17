package com.modiprincekr.thedialer.view.screen

import android.Manifest
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Analytics
import androidx.compose.material.icons.outlined.AudioFile
import androidx.compose.material.icons.outlined.CleaningServices
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.DeleteSweep
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.GraphicEq
import androidx.compose.material.icons.outlined.Memory
import androidx.compose.material.icons.outlined.Mic
import androidx.compose.material.icons.outlined.Spellcheck
import androidx.compose.material.icons.outlined.Stop
import androidx.compose.material.icons.outlined.WarningAmber
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.modiprincekr.thedialer.ai.WhisperCppBridge
import com.modiprincekr.thedialer.ai.audio.AsrBackendManager
import com.modiprincekr.thedialer.ai.audio.AudioEvaluationTracker
import com.modiprincekr.thedialer.ai.audio.AudioPipeline
import com.modiprincekr.thedialer.ai.audio.AudioSummaryResult
import com.modiprincekr.thedialer.ai.audio.LanguageEvalAggregate
import com.modiprincekr.thedialer.ai.audio.TargetSpeechLanguage
import com.modiprincekr.thedialer.ai.audio.TextNormalizerAndCorrectionDict
import com.modiprincekr.thedialer.ai.audio.VocabularyCorrectionEntity
import com.modiprincekr.thedialer.view.components.RivoAnimatedSection
import com.modiprincekr.thedialer.view.components.RivoExpressiveCard
import com.modiprincekr.thedialer.view.components.RivoSectionHeader
import com.modiprincekr.thedialer.view.components.RivoSettingsScaffold
import com.modiprincekr.thedialer.view.components.SettingsPillTopAppBar
import com.modiprincekr.thedialer.view.components.performAppHaptic
import com.modiprincekr.thedialer.view.theme.SettingsTransitionStyle
import com.modiprincekr.thedialer.view.theme.settingsMotionBlur
import com.ramcosta.composedestinations.annotation.Destination
import com.ramcosta.composedestinations.annotation.RootGraph
import com.ramcosta.composedestinations.generated.destinations.OfflineAiSettingsScreenDestination
import com.ramcosta.composedestinations.navigation.DestinationsNavigator
import kotlinx.coroutines.launch
import java.util.Locale

private enum class VocabFilter(val label: String) {
    ALL("All"),
    KHORTHA("Khortha"),
    HINGLISH("Hinglish"),
    CUSTOM("Custom"),
    STARTERS("Starters")
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Destination<RootGraph>(style = SettingsTransitionStyle::class)
@Composable
fun OieAiAudioLabScreen(
    navigator: DestinationsNavigator,
    prefillSpoken: String? = null,
    prefillLangCode: String? = null
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    val whisperTelemetry by WhisperCppBridge.telemetry.collectAsState()
    val vocabFlow = remember { TextNormalizerAndCorrectionDict.observeVocabulary(context.applicationContext) }
    val vocabList by vocabFlow.collectAsState(initial = emptyList())
    val evalFlow = remember { AudioEvaluationTracker.observeSamples(context.applicationContext) }
    val evalSamples by evalFlow.collectAsState(initial = emptyList())

    var refreshTick by remember { mutableIntStateOf(0) }
    val supportMatrix = remember(refreshTick, whisperTelemetry) {
        AsrBackendManager.supportMatrix(context)
    }

    var evalAggregates by remember { mutableStateOf<List<LanguageEvalAggregate>>(emptyList()) }
    LaunchedEffect(evalSamples.size, refreshTick) {
        evalAggregates = AudioEvaluationTracker.getLanguageAggregates(context)
    }

    // Correction dictionary state
    var vocabFilter by remember { mutableStateOf(VocabFilter.ALL) }
    var vocabQuery by remember { mutableStateOf("") }
    var editingRule by remember { mutableStateOf<VocabularyCorrectionEntity?>(null) }
    var showAddRuleDialog by remember { mutableStateOf(!prefillSpoken.isNullOrBlank()) }
    var ruleSpokenInput by remember { mutableStateOf(prefillSpoken.orEmpty()) }
    var ruleCorrectedInput by remember { mutableStateOf("") }
    var ruleLangCodeInput by remember { mutableStateOf(prefillLangCode ?: TargetSpeechLanguage.KHORTHA.code) }
    var ruleHintInput by remember { mutableStateOf("") }

    // WER / CER Benchmark state
    var benchLanguage by remember { mutableStateOf(TargetSpeechLanguage.fromCode(prefillLangCode ?: "khortha")) }
    var benchReferenceInput by remember { mutableStateOf("") }
    var consentSaveLocalAudio by remember { mutableStateOf(false) }
    var isBenchCapturing by remember { mutableStateOf(false) }

    val pipeListening by AudioPipeline.isListening.collectAsState()
    val pipeTranscribing by AudioPipeline.isTranscribing.collectAsState()
    val pipeAmp by AudioPipeline.amplitude.collectAsState()
    val lastCapturedPcm by AudioPipeline.lastCapturedPcm.collectAsState()

    // Audio Recording Summarizer state
    var summaryLanguage by remember { mutableStateOf(TargetSpeechLanguage.AUTO_HINGLISH) }
    var isSummarizingFile by remember { mutableStateOf(false) }
    var audioSummaryResult by remember { mutableStateOf<AudioSummaryResult?>(null) }
    var showClearEvalDialog by remember { mutableStateOf(false) }

    val startBenchMic = {
        if (benchReferenceInput.isBlank()) {
            Toast.makeText(context, "Enter reference phrase first to measure WER/CER", Toast.LENGTH_SHORT).show()
        } else {
            isBenchCapturing = true
            AudioPipeline.startDictation(
                context = context,
                languageOverride = benchLanguage,
                retainPcmForEval = true,
                onResult = { res ->
                    isBenchCapturing = false
                    scope.launch {
                        AudioEvaluationTracker.recordSample(
                            context = context,
                            language = benchLanguage,
                            backendUsed = res.backendLabel,
                            referenceText = benchReferenceInput,
                            hypothesisText = res.rawText,
                            correctedText = res.normalizedText,
                            confidence = res.confidence,
                            durationMs = res.audioDurationMs,
                            transcribeMs = res.transcribeMs,
                            pcm16k = if (consentSaveLocalAudio) lastCapturedPcm else null,
                            consentSaveAudio = consentSaveLocalAudio,
                            notes = res.uncertaintyMessage.orEmpty()
                        )
                        refreshTick++
                    }
                },
                onError = { msg ->
                    isBenchCapturing = false
                    Toast.makeText(context, msg, Toast.LENGTH_SHORT).show()
                }
            )
        }
    }

    val benchMicPermLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) startBenchMic()
        else Toast.makeText(context, "Microphone permission is required", Toast.LENGTH_SHORT).show()
    }

    val audioPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            isSummarizingFile = true
            scope.launch {
                val res = AudioPipeline.summarizeAudioUri(context, uri, summaryLanguage)
                isSummarizingFile = false
                res.onSuccess { audioSummaryResult = it }
                    .onFailure {
                        Toast.makeText(context, it.message ?: "Failed to summarize audio", Toast.LENGTH_LONG).show()
                    }
            }
        }
    }

    DisposableEffect(Unit) {
        onDispose {
            if (isBenchCapturing) AudioPipeline.cancelDictation()
        }
    }

    val filteredVocab = remember(vocabList, vocabFilter, vocabQuery) {
        vocabList.filter { item ->
            val matchesTab = when (vocabFilter) {
                VocabFilter.ALL -> true
                VocabFilter.KHORTHA -> item.languageCode.equals("khortha", true) || item.category.equals("KHORTHA", true)
                VocabFilter.HINGLISH -> item.languageCode.equals("hinglish", true) || item.category.equals("HINGLISH", true)
                VocabFilter.CUSTOM -> !item.isStarter
                VocabFilter.STARTERS -> item.isStarter
            }
            val q = vocabQuery.trim().lowercase(Locale.ROOT)
            val matchesQuery = q.isBlank() ||
                item.spokenPhrase.lowercase(Locale.ROOT).contains(q) ||
                item.correctedPhrase.lowercase(Locale.ROOT).contains(q) ||
                item.phoneticHint.lowercase(Locale.ROOT).contains(q)
            matchesTab && matchesQuery
        }
    }

    if (showAddRuleDialog) {
        AlertDialog(
            onDismissRequest = {
                showAddRuleDialog = false
                editingRule = null
            },
            title = {
                Text(if (editingRule == null) "Add Speech Correction" else "Edit Speech Correction")
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = ruleSpokenInput,
                        onValueChange = { ruleSpokenInput = it },
                        label = { Text("Misrecognized spoken text") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = ruleCorrectedInput,
                        onValueChange = { ruleCorrectedInput = it },
                        label = { Text("Corrected spelling (e.g. Khortha/Name)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = ruleHintInput,
                        onValueChange = { ruleHintInput = it },
                        label = { Text("Phonetic note (optional)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        listOf("khortha" to "Khortha", "hinglish" to "Hinglish", "hi" to "Hindi", "en" to "EN", "all" to "All")
                            .forEach { (code, label) ->
                                FilterChip(
                                    selected = ruleLangCodeInput == code,
                                    onClick = { ruleLangCodeInput = code },
                                    label = { Text(label, style = MaterialTheme.typography.labelSmall) }
                                )
                            }
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        scope.launch {
                            val res = TextNormalizerAndCorrectionDict.saveCorrection(
                                context = context,
                                spokenPhrase = ruleSpokenInput,
                                correctedPhrase = ruleCorrectedInput,
                                languageCode = ruleLangCodeInput,
                                phoneticHint = ruleHintInput,
                                category = if (ruleLangCodeInput == "khortha") "KHORTHA" else "CUSTOM",
                                existingId = editingRule?.correctionId
                            )
                            res.onSuccess {
                                showAddRuleDialog = false
                                editingRule = null
                                ruleSpokenInput = ""
                                ruleCorrectedInput = ""
                                ruleHintInput = ""
                                Toast.makeText(context, "Correction saved", Toast.LENGTH_SHORT).show()
                            }.onFailure { err ->
                                Toast.makeText(context, err.message ?: "Invalid entry", Toast.LENGTH_SHORT).show()
                            }
                        }
                    }
                ) {
                    Text("Save")
                }
            },
            dismissButton = {
                TextButton(
                    onClick = {
                        showAddRuleDialog = false
                        editingRule = null
                    }
                ) {
                    Text("Cancel")
                }
            }
        )
    }

    if (showClearEvalDialog) {
        AlertDialog(
            onDismissRequest = { showClearEvalDialog = false },
            title = { Text("Clear Benchmark Samples") },
            text = { Text("Delete all recorded WER/CER evaluations and any consented private audio files in filesDir/asr_eval/?") },
            confirmButton = {
                TextButton(
                    onClick = {
                        showClearEvalDialog = false
                        scope.launch {
                            AudioEvaluationTracker.clearAllSamples(context)
                            refreshTick++
                            Toast.makeText(context, "Evaluation history deleted", Toast.LENGTH_SHORT).show()
                        }
                    }
                ) {
                    Text("Delete All", color = MaterialTheme.colorScheme.error)
                }
            },
            dismissButton = {
                TextButton(onClick = { showClearEvalDialog = false }) { Text("Cancel") }
            }
        )
    }

    RivoSettingsScaffold(
        modifier = Modifier.settingsMotionBlur(),
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        topBar = {
            SettingsPillTopAppBar(
                title = "Speech & Khortha Lab",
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
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 28.dp + navBarBottom),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // 1. Speech Backends & Honest Khortha Support Matrix
            item {
                RivoAnimatedSection(delayMs = 20L) {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        RivoSectionHeader(title = "Speech Backends & Language Matrix")
                        RivoExpressiveCard {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(16.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                FlowRow(
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    LabStatusPill(
                                        "whisper.cpp: ${if (whisperTelemetry.isNativeAvailable) "Ready" else "Not built"}"
                                    )
                                    LabStatusPill(
                                        "Whisper Loaded: ${if (whisperTelemetry.isModelLoaded) whisperTelemetry.activeModelId ?: "Yes" else "0"}"
                                    )
                                    LabStatusPill("Last RTF: %.2fx".format(whisperTelemetry.lastRtf))
                                    LabStatusPill("VAD: Energy+ZCR")
                                }

                                Surface(
                                    shape = RoundedCornerShape(14.dp),
                                    color = MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.55f)
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(12.dp),
                                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                                        verticalAlignment = Alignment.Top
                                    ) {
                                        Icon(
                                            imageVector = Icons.Outlined.WarningAmber,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.tertiary,
                                            modifier = Modifier.size(18.dp)
                                        )
                                        Text(
                                            text = "Honest Khortha Notice: Generic Whisper Tiny/Base and Android Hindi STT are NOT natively trained on Khortha phonology. In Khortha* mode the app uses Hindi phonetic fallback plus your custom local vocabulary below, and flags uncertain transcripts.",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurface
                                        )
                                    }
                                }

                                supportMatrix.forEachIndexed { idx, row ->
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
                                                text = row.language.displayLabel,
                                                style = MaterialTheme.typography.labelLarge,
                                                fontWeight = FontWeight.SemiBold,
                                                color = MaterialTheme.colorScheme.onSurface
                                            )
                                            Text(
                                                text = row.statusText,
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.primary
                                            )
                                        }
                                        row.honestLimitationNote?.let { note ->
                                            Text(
                                                text = note,
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                    }
                                }

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    FilledTonalButton(
                                        onClick = { navigator.navigate(OfflineAiSettingsScreenDestination()) },
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        Icon(Icons.Outlined.Memory, contentDescription = null, modifier = Modifier.size(16.dp))
                                        Spacer(Modifier.width(6.dp))
                                        Text("Whisper Models", maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    }
                                    OutlinedButton(
                                        onClick = {
                                            scope.launch {
                                                AudioPipeline.releaseAll("Released from Audio Lab")
                                                refreshTick++
                                                Toast.makeText(context, "Released Whisper memory", Toast.LENGTH_SHORT).show()
                                            }
                                        },
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        Icon(Icons.Outlined.CleaningServices, contentDescription = null, modifier = Modifier.size(16.dp))
                                        Spacer(Modifier.width(6.dp))
                                        Text("Free ASR RAM", maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // 2. Local Correction Vocabulary (Khortha / Hinglish / Custom Names)
            item {
                RivoAnimatedSection(delayMs = 50L) {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            RivoSectionHeader(title = "Correction Dictionary (${vocabList.size})")
                            FilledTonalButton(
                                onClick = {
                                    editingRule = null
                                    ruleSpokenInput = ""
                                    ruleCorrectedInput = ""
                                    ruleHintInput = ""
                                    ruleLangCodeInput = TargetSpeechLanguage.KHORTHA.code
                                    showAddRuleDialog = true
                                }
                            ) {
                                Icon(Icons.Outlined.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("Add Word")
                            }
                        }
                        RivoExpressiveCard {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(14.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                OutlinedTextField(
                                    value = vocabQuery,
                                    onValueChange = { vocabQuery = it },
                                    label = { Text("Search spoken or corrected word") },
                                    singleLine = true,
                                    modifier = Modifier.fillMaxWidth()
                                )
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .horizontalScroll(rememberScrollState()),
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    VocabFilter.entries.forEach { f ->
                                        FilterChip(
                                            selected = vocabFilter == f,
                                            onClick = { vocabFilter = f },
                                            label = { Text(f.label, style = MaterialTheme.typography.labelSmall) }
                                        )
                                    }
                                }
                                Text(
                                    text = "Starter rules are opt-in Hinglish/Khortha heuristics you can toggle or delete anytime. Custom corrections automatically rewrite matching ASR transcripts locally.",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
            }

            items(items = filteredVocab.take(40), key = { it.correctionId }) { rule ->
                RivoExpressiveCard {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text(
                                text = "\"${rule.spokenPhrase}\" → \"${rule.correctedPhrase}\"",
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            val tag = if (rule.isStarter) "Starter • ${rule.languageCode}" else "Custom • ${rule.languageCode} • used ${rule.usageCount}x"
                            Text(
                                text = if (rule.phoneticHint.isNotBlank()) "$tag • ${rule.phoneticHint}" else tag,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Switch(
                            checked = rule.isEnabled,
                            onCheckedChange = { enabled ->
                                scope.launch {
                                    TextNormalizerAndCorrectionDict.setEnabled(context, rule, enabled)
                                }
                            }
                        )
                        IconButton(
                            onClick = {
                                editingRule = rule
                                ruleSpokenInput = rule.spokenPhrase
                                ruleCorrectedInput = rule.correctedPhrase
                                ruleLangCodeInput = rule.languageCode
                                ruleHintInput = rule.phoneticHint
                                showAddRuleDialog = true
                            }
                        ) {
                            Icon(Icons.Outlined.Edit, contentDescription = "Edit rule", modifier = Modifier.size(18.dp))
                        }
                        IconButton(
                            onClick = {
                                scope.launch {
                                    TextNormalizerAndCorrectionDict.deleteCorrection(context, rule.correctionId)
                                }
                            }
                        ) {
                            Icon(
                                Icons.Outlined.DeleteOutline,
                                contentDescription = "Delete rule",
                                tint = MaterialTheme.colorScheme.error,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                }
            }

            // 3. Consented WER & CER Evaluation Benchmark
            item {
                RivoAnimatedSection(delayMs = 80L) {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            RivoSectionHeader(title = "WER & CER Evaluation Benchmark")
                            if (evalSamples.isNotEmpty()) {
                                IconButton(onClick = { showClearEvalDialog = true }) {
                                    Icon(Icons.Outlined.DeleteSweep, contentDescription = "Clear samples")
                                }
                            }
                        }
                        RivoExpressiveCard {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(16.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .horizontalScroll(rememberScrollState()),
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    listOf(
                                        TargetSpeechLanguage.KHORTHA,
                                        TargetSpeechLanguage.HINGLISH,
                                        TargetSpeechLanguage.HINDI,
                                        TargetSpeechLanguage.ENGLISH
                                    ).forEach { lang ->
                                        FilterChip(
                                            selected = benchLanguage == lang,
                                            onClick = { benchLanguage = lang },
                                            label = { Text(lang.chipLabel, style = MaterialTheme.typography.labelSmall) }
                                        )
                                    }
                                }

                                OutlinedTextField(
                                    value = benchReferenceInput,
                                    onValueChange = { benchReferenceInput = it },
                                    label = { Text("Expected phrase (ground truth)") },
                                    placeholder = { Text("e.g. Hamar naam Prince hai / Aaj baithak 5 baje") },
                                    modifier = Modifier.fillMaxWidth()
                                )

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = "Save WAV clip locally (opt-in)",
                                            style = MaterialTheme.typography.labelMedium,
                                            fontWeight = FontWeight.Medium
                                        )
                                        Text(
                                            text = "Stored only inside private filesDir/asr_eval/; OFF keeps metrics & text only.",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    Switch(
                                        checked = consentSaveLocalAudio,
                                        onCheckedChange = { consentSaveLocalAudio = it }
                                    )
                                }

                                Button(
                                    onClick = {
                                        performAppHaptic(context, "tick")
                                        if (isBenchCapturing && pipeListening) {
                                            AudioPipeline.stopAndFinalize()
                                        } else if (!AudioPipeline.hasRecordAudioPermission(context)) {
                                            benchMicPermLauncher.launch(Manifest.permission.RECORD_AUDIO)
                                        } else {
                                            startBenchMic()
                                        }
                                    },
                                    enabled = !pipeTranscribing,
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    if (pipeTranscribing) {
                                        CircularProgressIndicator(
                                            modifier = Modifier.size(16.dp),
                                            strokeWidth = 2.dp,
                                            color = MaterialTheme.colorScheme.onPrimary
                                        )
                                        Spacer(Modifier.width(8.dp))
                                        Text("Computing WER / CER…")
                                    } else if (isBenchCapturing && pipeListening) {
                                        Icon(Icons.Outlined.Stop, contentDescription = null, modifier = Modifier.size(18.dp))
                                        Spacer(Modifier.width(6.dp))
                                        Text("Stop & Evaluate (Amp %.0f%%)".format(pipeAmp * 100f))
                                    } else {
                                        Icon(Icons.Outlined.Mic, contentDescription = null, modifier = Modifier.size(18.dp))
                                        Spacer(Modifier.width(6.dp))
                                        Text("Record ${benchLanguage.chipLabel} Benchmark")
                                    }
                                }

                                if (evalAggregates.isNotEmpty()) {
                                    FlowRow(
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                        verticalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        evalAggregates.forEach { agg ->
                                            LabStatusPill(
                                                "${agg.language.chipLabel}: ${agg.sampleCount}x · WER %.1f%% · CER %.1f%%".format(
                                                    agg.avgWerPercent,
                                                    agg.avgCerPercent
                                                )
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            items(items = evalSamples.take(20), key = { it.sampleId }) { sample ->
                RivoExpressiveCard {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "${sample.languageCode.uppercase(Locale.ROOT)} • WER %.1f%% • CER %.1f%%".format(
                                    sample.werPercent,
                                    sample.cerPercent
                                ),
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.primary
                            )
                            IconButton(
                                onClick = {
                                    scope.launch {
                                        AudioEvaluationTracker.deleteSample(context, sample.sampleId)
                                        refreshTick++
                                    }
                                }
                            ) {
                                Icon(Icons.Outlined.DeleteOutline, contentDescription = "Delete sample", modifier = Modifier.size(18.dp))
                            }
                        }
                        Text("Ref: ${sample.referenceText}", style = MaterialTheme.typography.bodySmall)
                        Text(
                            text = "ASR: ${sample.correctedText.ifBlank { sample.hypothesisText }}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            text = "${sample.backendUsed} • ${sample.transcribeMs}ms • conf %.0f%%${if (sample.consentSavedAudio) " • local WAV saved" else ""}".format(
                                sample.confidence * 100f
                            ),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            // 4. Local Audio Recording Summarizer
            item {
                RivoAnimatedSection(delayMs = 110L) {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        RivoSectionHeader(title = "Offline Recording Summarizer")
                        RivoExpressiveCard {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(16.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Text(
                                    text = "Pick a voice note or audio file from device storage. Runs Energy+ZCR VAD, Whisper/Whistle transcription, unloads ASR RAM, then summarizes via Qwen (or extractive fallback).",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .horizontalScroll(rememberScrollState()),
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    listOf(
                                        TargetSpeechLanguage.AUTO_HINGLISH,
                                        TargetSpeechLanguage.ENGLISH,
                                        TargetSpeechLanguage.HINDI,
                                        TargetSpeechLanguage.KHORTHA
                                    ).forEach { lang ->
                                        FilterChip(
                                            selected = summaryLanguage == lang,
                                            onClick = { summaryLanguage = lang },
                                            label = { Text(lang.chipLabel, style = MaterialTheme.typography.labelSmall) }
                                        )
                                    }
                                }
                                FilledTonalButton(
                                    onClick = { audioPickerLauncher.launch(arrayOf("audio/*")) },
                                    enabled = !isSummarizingFile,
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    if (isSummarizingFile) {
                                        CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
                                        Spacer(Modifier.width(8.dp))
                                        Text("Transcribing & Summarizing…")
                                    } else {
                                        Icon(Icons.Outlined.AudioFile, contentDescription = null, modifier = Modifier.size(18.dp))
                                        Spacer(Modifier.width(6.dp))
                                        Text("Select Audio Recording")
                                    }
                                }

                                audioSummaryResult?.let { sum ->
                                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f))
                                    Text(
                                        text = "${sum.title} (${sum.backendLabel})",
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                    sum.warningMessage?.let { warn ->
                                        Text(
                                            text = warn,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.tertiary
                                        )
                                    }
                                    Text(
                                        text = sum.summaryText,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    if (sum.turns.isNotEmpty()) {
                                        Text(
                                            text = "Estimated Transcript (${sum.turns.size} pause/energy turns — heuristic, not biometric ID):",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                        Text(
                                            text = sum.fullTranscript,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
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
}

@Composable
private fun LabStatusPill(text: String) {
    Surface(
        shape = RoundedCornerShape(999.dp),
        color = MaterialTheme.colorScheme.surfaceContainerHighest.copy(alpha = 0.72f)
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
        )
    }
}
