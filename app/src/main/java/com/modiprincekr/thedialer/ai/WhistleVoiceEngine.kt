package com.modiprincekr.thedialer.ai

import android.content.Context
import com.modiprincekr.thedialer.ai.audio.AsrBackendManager
import com.modiprincekr.thedialer.ai.audio.AsrBackendType
import com.modiprincekr.thedialer.ai.audio.AsrResult
import com.modiprincekr.thedialer.ai.audio.AudioPipeline
import com.modiprincekr.thedialer.ai.audio.TargetSpeechLanguage
import com.modiprincekr.thedialer.controller.util.PreferenceManager
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

enum class VoiceLanguageMode(
    val id: String,
    val chipLabel: String,
    val displayLabel: String,
    val cactusLangCode: String,
    val androidLocaleTag: String
) {
    AUTO_HINGLISH(
        id = "auto_hinglish",
        chipLabel = "Auto/Hinglish",
        displayLabel = "Auto / Hinglish (IN)",
        cactusLangCode = "auto",
        androidLocaleTag = "hi-IN"
    ),
    HINDI(
        id = "hindi",
        chipLabel = "हिन्दी",
        displayLabel = "Hindi (हिन्दी)",
        cactusLangCode = "hi",
        androidLocaleTag = "hi-IN"
    ),
    ENGLISH(
        id = "english",
        chipLabel = "English",
        displayLabel = "English (India)",
        cactusLangCode = "en",
        androidLocaleTag = "en-IN"
    ),
    KHORTHA(
        id = "khortha",
        chipLabel = "Khortha*",
        displayLabel = "Khortha (Experimental)",
        cactusLangCode = "hi",
        androidLocaleTag = "hi-IN"
    );

    fun toTargetSpeechLanguage(): TargetSpeechLanguage = when (this) {
        AUTO_HINGLISH -> TargetSpeechLanguage.AUTO_HINGLISH
        HINDI -> TargetSpeechLanguage.HINDI
        ENGLISH -> TargetSpeechLanguage.ENGLISH
        KHORTHA -> TargetSpeechLanguage.KHORTHA
    }

    companion object {
        fun fromId(id: String?): VoiceLanguageMode =
            entries.firstOrNull { it.id.equals(id, ignoreCase = true) } ?: AUTO_HINGLISH
    }
}

/**
 * Facade over [AudioPipeline] keeping existing UI/controller signatures intact while executing
 * Phase 5's modular VAD + `whisper.cpp` GGML / `Whistle` `.cact` / headless Android STT pipeline
 * with Hinglish/Khortha correction dictionary & uncertainty surfacing.
 */
object WhistleVoiceEngine {

    val isListening: StateFlow<Boolean> = AudioPipeline.isListening
    val isTranscribing: StateFlow<Boolean> = AudioPipeline.isTranscribing
    val amplitude: StateFlow<Float> = AudioPipeline.amplitude
    val partialOrFinalText: StateFlow<String> = AudioPipeline.partialOrFinalText
    val activeEngineLabel: StateFlow<String?> = AudioPipeline.activeBackendLabel
    val lastAsrResult: StateFlow<AsrResult?> = AudioPipeline.lastResult

    private val _languageMode = MutableStateFlow(VoiceLanguageMode.AUTO_HINGLISH)
    val languageMode: StateFlow<VoiceLanguageMode> = _languageMode.asStateFlow()

    fun getLanguageMode(context: Context): VoiceLanguageMode {
        val prefs = PreferenceManager(context.applicationContext)
        val raw = prefs.getString(PreferenceManager.KEY_VOICE_LANGUAGE_MODE, VoiceLanguageMode.AUTO_HINGLISH.id)
        val resolved = VoiceLanguageMode.fromId(raw)
        _languageMode.value = resolved
        AudioPipeline.getTargetLanguage(context)
        return resolved
    }

    fun setLanguageMode(context: Context, mode: VoiceLanguageMode) {
        PreferenceManager(context.applicationContext)
            .setString(PreferenceManager.KEY_VOICE_LANGUAGE_MODE, mode.id)
        _languageMode.value = mode
        AudioPipeline.setTargetLanguage(context, mode.toTargetSpeechLanguage())
    }

    fun cycleLanguageMode(context: Context): VoiceLanguageMode {
        val current = getLanguageMode(context)
        val nextIdx = (current.ordinal + 1) % VoiceLanguageMode.entries.size
        val next = VoiceLanguageMode.entries[nextIdx]
        setLanguageMode(context, next)
        return next
    }

    fun hasRecordAudioPermission(context: Context): Boolean =
        AudioPipeline.hasRecordAudioPermission(context)

    fun resolveOfflineSpeechModelId(
        context: Context,
        mode: VoiceLanguageMode = getLanguageMode(context)
    ): String? =
        AsrBackendManager.selectBestBackend(context.applicationContext, mode.toTargetSpeechLanguage())
            .takeIf { it.backendType == AsrBackendType.WHISPER_CPP || it.backendType == AsrBackendType.WHISTLE_CACTUS }
            ?.modelId

    fun isOfflineModelReady(context: Context): Boolean =
        resolveOfflineSpeechModelId(context) != null &&
            DeviceCapabilityDetector.canRunAiInference(context.applicationContext)

    fun canUseVoiceRecorder(context: Context): Boolean =
        AudioPipeline.canUseRecorder(context)

    fun canUseOfflineWhistle(context: Context): Boolean = canUseVoiceRecorder(context)

    fun activeBadgeForCurrentSetup(context: Context): String {
        val mode = getLanguageMode(context)
        return AsrBackendManager.selectBestBackend(context.applicationContext, mode.toTargetSpeechLanguage()).badgeLabel
    }

    fun startListening(
        context: Context,
        onResult: (String) -> Unit,
        onError: (String) -> Unit
    ) {
        val mode = getLanguageMode(context)
        AudioPipeline.startDictation(
            context = context,
            languageOverride = mode.toTargetSpeechLanguage(),
            retainPcmForEval = false,
            onResult = { res -> onResult(res.normalizedText) },
            onError = onError
        )
    }

    fun stopAndTranscribe() {
        AudioPipeline.stopAndFinalize()
    }

    fun cancelListening() {
        AudioPipeline.cancelDictation()
    }
}
