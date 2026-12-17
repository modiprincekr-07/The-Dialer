package com.modiprincekr.thedialer.ai.engines

import android.content.Context
import android.net.Uri
import com.modiprincekr.thedialer.ai.VoiceLanguageMode
import com.modiprincekr.thedialer.ai.WhistleVoiceEngine
import com.modiprincekr.thedialer.ai.audio.AsrBackendManager
import com.modiprincekr.thedialer.ai.audio.AudioPipeline
import com.modiprincekr.thedialer.ai.audio.AudioSummaryResult
import com.modiprincekr.thedialer.ai.audio.LanguageSupportInfo
import com.modiprincekr.thedialer.ai.audio.TargetSpeechLanguage
import com.modiprincekr.thedialer.ai.audio.TextNormalizerAndCorrectionDict
import com.modiprincekr.thedialer.ai.audio.VocabularyCorrectionEntity
import com.modiprincekr.thedialer.ai.security.PromptSanitizer
import com.modiprincekr.thedialer.controller.util.NoteEntry
import com.modiprincekr.thedialer.controller.util.NoteManager

data class NoteSaveResult(
    val success: Boolean,
    val summary: String,
    val verificationNote: String,
    val undoPayload: String? = null
)

/**
 * Deterministic Audio & Notes Engine delegating speech capture/ASR/normalization/summarization
 * to the modular Phase 5 [AudioPipeline] and persisting notes via [NoteManager].
 */
object AudioEngine {

    fun isVoiceReady(context: Context): Boolean =
        WhistleVoiceEngine.canUseVoiceRecorder(context)

    fun activeVoiceBadge(context: Context): String =
        WhistleVoiceEngine.activeBadgeForCurrentSetup(context)

    fun activeLanguageMode(context: Context): VoiceLanguageMode =
        WhistleVoiceEngine.getLanguageMode(context)

    fun languageSupportMatrix(context: Context): List<LanguageSupportInfo> =
        AsrBackendManager.supportMatrix(context)

    suspend fun saveSpokenCorrection(
        context: Context,
        spokenPhrase: String,
        correctedPhrase: String,
        language: TargetSpeechLanguage = AudioPipeline.getTargetLanguage(context),
        phoneticHint: String = ""
    ): Result<VocabularyCorrectionEntity> =
        TextNormalizerAndCorrectionDict.saveCorrection(
            context = context,
            spokenPhrase = spokenPhrase,
            correctedPhrase = correctedPhrase,
            languageCode = language.code,
            phoneticHint = phoneticHint,
            category = when (language) {
                TargetSpeechLanguage.KHORTHA -> "KHORTHA"
                TargetSpeechLanguage.HINGLISH, TargetSpeechLanguage.AUTO_HINGLISH -> "HINGLISH"
                else -> "CUSTOM"
            }
        )

    suspend fun summarizeAudioUri(
        context: Context,
        uri: Uri,
        language: TargetSpeechLanguage = AudioPipeline.getTargetLanguage(context)
    ): Result<AudioSummaryResult> =
        AudioPipeline.summarizeAudioUri(context, uri, language)

    fun listNotes(context: Context): List<NoteEntry> =
        NoteManager.getAllNotes(context.applicationContext)

    fun saveNote(
        context: Context,
        body: String,
        titleName: String = "Oie Ai Note"
    ): NoteSaveResult {
        val appCtx = context.applicationContext
        val cleanBody = PromptSanitizer.sanitizeInline(body, 600)
        if (cleanBody.isBlank()) {
            return NoteSaveResult(false, "Note content cannot be empty.", "Blank input")
        }
        val key = (System.currentTimeMillis() / 1000L).toString()
        NoteManager.writeNote(appCtx, titleName, key, cleanBody)
        val readBack = NoteManager.readNote(appCtx, titleName, key)
        val verified = readBack.isNotBlank()
        return NoteSaveResult(
            success = verified,
            summary = "Saved note: \"$cleanBody\"",
            verificationNote = if (verified) "Verified written to Notes storage" else "Write verification failed",
            undoPayload = "NOTE_DEL:$titleName|$key"
        )
    }

    fun undoNoteMutation(context: Context, undoPayload: String): String? {
        if (!undoPayload.startsWith("NOTE_DEL:")) return null
        val parts = undoPayload.removePrefix("NOTE_DEL:").split("|", limit = 2)
        if (parts.size != 2) return null
        NoteManager.deleteNote(context.applicationContext, parts[0], parts[1])
        return "Deleted saved note"
    }
}
