package com.modiprincekr.thedialer.ai.engines

import android.content.Context
import com.modiprincekr.thedialer.ai.VoiceLanguageMode
import com.modiprincekr.thedialer.ai.WhistleVoiceEngine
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
 * Deterministic Audio & Notes Engine wrapping [WhistleVoiceEngine] and [NoteManager]
 * (full VAD + ASR + Hinglish/Khortha correction pipeline arrives in Phase 5).
 */
object AudioEngine {

    fun isVoiceReady(context: Context): Boolean =
        WhistleVoiceEngine.canUseVoiceRecorder(context)

    fun activeVoiceBadge(context: Context): String =
        WhistleVoiceEngine.activeBadgeForCurrentSetup(context)

    fun activeLanguageMode(context: Context): VoiceLanguageMode =
        WhistleVoiceEngine.getLanguageMode(context)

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
