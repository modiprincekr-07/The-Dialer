package com.modiprincekr.thedialer.ai.audio

import android.content.Context
import com.modiprincekr.thedialer.ai.memory.AiDatabase
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.util.Locale
import java.util.UUID
import kotlin.math.min

/**
 * Pure-Kotlin WER / CER ASR benchmark tracker + consented local-only recording archive.
 *
 * Audio clips are NEVER written to disk unless the user explicitly enables local consent
 * (`consentSaveAudio == true`), and any saved `.wav` clip is stored inside private
 * `context.filesDir/asr_eval/` with single-click & bulk deletion controls.
 */
object AudioEvaluationTracker {

    private const val EVAL_AUDIO_DIR = "asr_eval"

    fun computeWerPercent(reference: String, hypothesis: String): Float {
        val refWords = tokenizeWords(reference)
        val hypWords = tokenizeWords(hypothesis)
        if (refWords.isEmpty()) return if (hypWords.isEmpty()) 0f else 100f
        val dist = levenshtein(refWords, hypWords)
        return ((dist.toFloat() / refWords.size.toFloat()) * 100f).coerceIn(0f, 999f)
    }

    fun computeCerPercent(reference: String, hypothesis: String): Float {
        val refChars = normalizeForChars(reference).toList()
        val hypChars = normalizeForChars(hypothesis).toList()
        if (refChars.isEmpty()) return if (hypChars.isEmpty()) 0f else 100f
        val dist = levenshtein(refChars, hypChars)
        return ((dist.toFloat() / refChars.size.toFloat()) * 100f).coerceIn(0f, 999f)
    }

    fun observeSamples(context: Context, limit: Int = 100): Flow<List<AsrEvalSampleEntity>> =
        AiDatabase.getInstance(context.applicationContext).asrEvalDao().observeRecent(limit)

    suspend fun getLanguageAggregates(context: Context): List<LanguageEvalAggregate> = withContext(Dispatchers.IO) {
        val samples = AiDatabase.getInstance(context.applicationContext).asrEvalDao().getAll()
        samples.groupBy { TargetSpeechLanguage.fromCode(it.languageCode) }
            .entries
            .sortedBy { it.key.ordinal }
            .map { (lang, list) ->
                LanguageEvalAggregate(
                    language = lang,
                    sampleCount = list.size,
                    avgWerPercent = list.map { it.werPercent }.average().toFloat(),
                    avgCerPercent = list.map { it.cerPercent }.average().toFloat(),
                    avgConfidence = list.map { it.confidence }.average().toFloat(),
                    avgLatencyMs = list.map { it.transcribeMs }.average().toLong()
                )
            }
    }

    suspend fun recordSample(
        context: Context,
        language: TargetSpeechLanguage,
        backendUsed: String,
        referenceText: String,
        hypothesisText: String,
        correctedText: String,
        confidence: Float,
        durationMs: Long,
        transcribeMs: Long,
        pcm16k: FloatArray? = null,
        consentSaveAudio: Boolean = false,
        notes: String = ""
    ): Result<AsrEvalSampleEntity> = withContext(Dispatchers.IO) {
        val appCtx = context.applicationContext
        val cleanRef = referenceText.trim()
        val cleanHyp = hypothesisText.trim()
        if (cleanRef.isBlank()) {
            return@withContext Result.failure(IllegalArgumentException("Reference ground-truth phrase cannot be empty"))
        }

        val sampleId = "eval_${UUID.randomUUID().toString().take(10)}"
        val evalTargetText = correctedText.ifBlank { cleanHyp }
        val wer = computeWerPercent(cleanRef, evalTargetText)
        val cer = computeCerPercent(cleanRef, evalTargetText)

        var savedWavPath: String? = null
        if (consentSaveAudio && pcm16k != null && pcm16k.isNotEmpty()) {
            savedWavPath = runCatching { writePrivateWav16k(appCtx, sampleId, pcm16k) }.getOrNull()
        }

        val entity = AsrEvalSampleEntity(
            sampleId = sampleId,
            languageCode = language.code,
            backendUsed = backendUsed,
            referenceText = cleanRef,
            hypothesisText = cleanHyp,
            correctedText = correctedText.trim(),
            werPercent = wer,
            cerPercent = cer,
            confidence = confidence.coerceIn(0f, 1f),
            durationMs = durationMs.coerceAtLeast(0L),
            transcribeMs = transcribeMs.coerceAtLeast(0L),
            audioFilePath = savedWavPath,
            consentSavedAudio = savedWavPath != null,
            notes = notes.trim(),
            createdAt = System.currentTimeMillis()
        )
        AiDatabase.getInstance(appCtx).asrEvalDao().insert(entity)
        Result.success(entity)
    }

    suspend fun deleteSample(context: Context, sampleId: String) = withContext(Dispatchers.IO) {
        val appCtx = context.applicationContext
        val dao = AiDatabase.getInstance(appCtx).asrEvalDao()
        val existing = dao.getById(sampleId)
        existing?.audioFilePath?.let { path ->
            runCatching { File(path).delete() }
        }
        dao.deleteById(sampleId)
    }

    suspend fun clearAllSamples(context: Context) = withContext(Dispatchers.IO) {
        val appCtx = context.applicationContext
        val dao = AiDatabase.getInstance(appCtx).asrEvalDao()
        dao.deleteAll()
        val dir = File(appCtx.filesDir, EVAL_AUDIO_DIR)
        if (dir.exists()) {
            runCatching { dir.deleteRecursively() }
        }
    }

    private fun tokenizeWords(text: String): List<String> =
        text.trim()
            .lowercase(Locale.ROOT)
            .replace(Regex("""[.,!?;:'"`~।-]+"""), " ")
            .split(Regex("""\s+"""))
            .filter { it.isNotBlank() }

    private fun normalizeForChars(text: String): String =
        text.trim()
            .lowercase(Locale.ROOT)
            .replace(Regex("""\s+"""), " ")

    private fun <T> levenshtein(a: List<T>, b: List<T>): Int {
        if (a.isEmpty()) return b.size
        if (b.isEmpty()) return a.size
        var prev = IntArray(b.size + 1) { it }
        var curr = IntArray(b.size + 1)
        for (i in 1..a.size) {
            curr[0] = i
            val ai = a[i - 1]
            for (j in 1..b.size) {
                val cost = if (ai == b[j - 1]) 0 else 1
                curr[j] = min(
                    min(curr[j - 1] + 1, prev[j] + 1),
                    prev[j - 1] + cost
                )
            }
            val tmp = prev
            prev = curr
            curr = tmp
        }
        return prev[b.size]
    }

    private fun writePrivateWav16k(context: Context, sampleId: String, pcm16k: FloatArray): String {
        val dir = File(context.filesDir, EVAL_AUDIO_DIR)
        if (!dir.exists()) dir.mkdirs()
        val outFile = File(dir, "$sampleId.wav")
        val dataBytes = pcm16k.size * 2
        val header = ByteBuffer.allocate(44).order(ByteOrder.LITTLE_ENDIAN).apply {
            put("RIFF".toByteArray(Charsets.US_ASCII))
            putInt(36 + dataBytes)
            put("WAVE".toByteArray(Charsets.US_ASCII))
            put("fmt ".toByteArray(Charsets.US_ASCII))
            putInt(16) // PCM fmt chunk size
            putShort(1.toShort()) // Linear PCM
            putShort(1.toShort()) // Mono
            putInt(16_000)
            putInt(32_000) // ByteRate = 16000 * 1 * 2
            putShort(2.toShort()) // BlockAlign
            putShort(16.toShort()) // BitsPerSample
            put("data".toByteArray(Charsets.US_ASCII))
            putInt(dataBytes)
        }.array()

        FileOutputStream(outFile).use { fos ->
            fos.write(header)
            val pcmBytes = ByteArray(dataBytes)
            var idx = 0
            for (sample in pcm16k) {
                val s = (sample.coerceIn(-1f, 1f) * 32767f).toInt().toShort()
                pcmBytes[idx++] = (s.toInt() and 0xFF).toByte()
                pcmBytes[idx++] = ((s.toInt() ushr 8) and 0xFF).toByte()
            }
            fos.write(pcmBytes)
        }
        return outFile.absolutePath
    }
}
