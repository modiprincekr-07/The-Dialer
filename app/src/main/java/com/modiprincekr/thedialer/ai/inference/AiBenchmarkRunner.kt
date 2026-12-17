package com.modiprincekr.thedialer.ai.inference

import android.content.Context
import android.os.SystemClock
import com.modiprincekr.thedialer.ai.DeviceCapabilityDetector
import com.modiprincekr.thedialer.ai.LlamaCppBridge
import com.modiprincekr.thedialer.ai.OfflineModelManager
import com.modiprincekr.thedialer.ai.WhisperCppBridge
import com.modiprincekr.thedialer.ai.audio.AsrBackendManager
import com.modiprincekr.thedialer.ai.audio.TargetSpeechLanguage
import com.modiprincekr.thedialer.ai.memory.AiDatabase
import com.modiprincekr.thedialer.ai.memory.Fts5SearchHelper
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.withContext
import org.json.JSONObject

data class AiBenchmarkResult(
    val timestampMs: Long,
    val deviceTierLabel: String,
    val llmModelId: String,
    val llmExecuted: Boolean,
    val loadTimeMs: Long,
    val ttftMs: Long,
    val tokensPerSec: Float,
    val peakRamDeltaMb: Long,
    val availRamAfterUnloadMb: Long,
    val thermalBefore: String,
    val thermalAfter: String,
    val batteryDeltaPct: Int,
    val sttBackend: String,
    val sttLastRtf: Float,
    val sttLastMs: Long,
    val dbQueryMs: Long,
    val fts5Active: Boolean,
    val summaryMessage: String
)

/**
 * Real on-device runtime benchmark harness for 8 GB / 4 GB / 12 GB hardware validation.
 * Records real load latency, TTFT, TPS, RAM delta, thermal & battery delta, and Room/FTS speed.
 */
object AiBenchmarkRunner {

    private const val PREFS_NAME = "oie_ai_benchmark_prefs"
    private const val KEY_LAST_JSON = "last_benchmark_json"

    private val _lastResult = MutableStateFlow<AiBenchmarkResult?>(null)
    val lastResult: StateFlow<AiBenchmarkResult?> = _lastResult.asStateFlow()

    fun loadSavedResult(context: Context): AiBenchmarkResult? {
        _lastResult.value?.let { return it }
        val sp = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val raw = sp.getString(KEY_LAST_JSON, null) ?: return null
        val parsed = runCatching {
            val o = JSONObject(raw)
            AiBenchmarkResult(
                timestampMs = o.optLong("ts"),
                deviceTierLabel = o.optString("tier"),
                llmModelId = o.optString("llmModelId"),
                llmExecuted = o.optBoolean("llmExecuted"),
                loadTimeMs = o.optLong("loadTimeMs"),
                ttftMs = o.optLong("ttftMs"),
                tokensPerSec = o.optDouble("tps", 0.0).toFloat(),
                peakRamDeltaMb = o.optLong("peakRamDeltaMb"),
                availRamAfterUnloadMb = o.optLong("availAfterMb"),
                thermalBefore = o.optString("thermalBefore"),
                thermalAfter = o.optString("thermalAfter"),
                batteryDeltaPct = o.optInt("batDelta"),
                sttBackend = o.optString("sttBackend"),
                sttLastRtf = o.optDouble("sttRtf", 0.0).toFloat(),
                sttLastMs = o.optLong("sttMs"),
                dbQueryMs = o.optLong("dbMs"),
                fts5Active = o.optBoolean("fts5"),
                summaryMessage = o.optString("summary")
            )
        }.getOrNull()
        _lastResult.value = parsed
        return parsed
    }

    suspend fun runBenchmark(context: Context): Result<AiBenchmarkResult> = withContext(Dispatchers.IO) {
        val appCtx = context.applicationContext
        try {
            currentCoroutineContext().ensureActive()
            ModelSelector.unloadAllAiEngines("Clean baseline before benchmark")
            System.gc()

            val preProfile = DeviceCapabilityDetector.detect(appCtx)
            val preAvailMb = DeviceCapabilityDetector.availableRamMb(appCtx)

            // 1. Database & FTS5/FTS4 latency benchmark
            val dbStart = SystemClock.elapsedRealtime()
            val db = AiDatabase.getInstance(appCtx)
            val memCount = db.memoryDao().getAllMemories().size
            val dbLatencyMs = (SystemClock.elapsedRealtime() - dbStart).coerceAtLeast(1L)
            val fts5 = Fts5SearchHelper.isFts5Active.value

            currentCoroutineContext().ensureActive()

            // 2. STT readiness snapshot
            val sttSelection = AsrBackendManager.selectBestBackend(appCtx, TargetSpeechLanguage.AUTO_HINGLISH)
            val whisperTel = WhisperCppBridge.telemetry.value

            // 3. LLM cold-load -> TTFT -> TPS -> unload benchmark (if GGUF ready & allowed by guards)
            var llmExecuted = false
            var llmModelLabel = "None downloaded"
            var loadMs = 0L
            var ttftMs = 0L
            var tps = 0f
            var peakRamDeltaMb = 0L

            val candidate = ModelSelector.selectConversationalModel(appCtx)
            if (candidate != null) {
                llmModelLabel = candidate.modelId
                if (candidate.backend == InferenceBackend.LLAMA_CPP_GGUF && ModelSelector.canRunNativeInference(appCtx, candidate)) {
                    val prompt = PromptBuilder.buildFormattedTurnPrompt(
                        systemPrompt = "Answer in one short sentence.",
                        userQuery = "Say ready and list two local capabilities.",
                        isLlama3Format = candidate.isLlama3Format
                    )
                    val res = LlamaCppBridge.runWarmTurnStep(
                        context = appCtx,
                        modelFile = candidate.file,
                        modelId = candidate.modelId,
                        formattedPrompt = prompt,
                        maxTokens = 32,
                        temperature = 0.2f,
                        timeoutMs = 15_000L,
                        releaseAfterStep = false
                    )
                    currentCoroutineContext().ensureActive()
                    val duringAvailMb = DeviceCapabilityDetector.availableRamMb(appCtx)
                    peakRamDeltaMb = (preAvailMb - duringAvailMb).coerceAtLeast(0L)

                    val llamaTel = LlamaCppBridge.telemetry.value
                    loadMs = llamaTel.loadTimeMs
                    ttftMs = llamaTel.ttftMs
                    tps = llamaTel.tokensPerSec
                    llmExecuted = res.isSuccess
                }
            }

            ModelSelector.unloadAllAiEngines("Benchmark completed")
            System.gc()
            val postAvailMb = DeviceCapabilityDetector.availableRamMb(appCtx)
            val postProfile = DeviceCapabilityDetector.detect(appCtx)
            val batDelta = postProfile.batteryPercent - preProfile.batteryPercent

            val summary = buildString {
                append("DB=$dbLatencyMs ms (${if (fts5) "FTS5" else "FTS4"}, $memCount memories)")
                if (llmExecuted) {
                    append(" • $llmModelLabel: load=${loadMs}ms, TTFT=${ttftMs}ms, %.1f tok/s, ΔRAM=${peakRamDeltaMb}MB".format(tps))
                } else {
                    append(" • LLM skipped (${preProfile.guardBlockReason ?: "no GGUF ready"})")
                }
            }

            val result = AiBenchmarkResult(
                timestampMs = System.currentTimeMillis(),
                deviceTierLabel = preProfile.tierLabel,
                llmModelId = llmModelLabel,
                llmExecuted = llmExecuted,
                loadTimeMs = loadMs,
                ttftMs = ttftMs,
                tokensPerSec = tps,
                peakRamDeltaMb = peakRamDeltaMb,
                availRamAfterUnloadMb = postAvailMb,
                thermalBefore = preProfile.thermalLabel,
                thermalAfter = postProfile.thermalLabel,
                batteryDeltaPct = batDelta,
                sttBackend = sttSelection.badgeLabel,
                sttLastRtf = whisperTel.lastRtf,
                sttLastMs = whisperTel.lastTranscribeMs,
                dbQueryMs = dbLatencyMs,
                fts5Active = fts5,
                summaryMessage = summary
            )
            persistResult(appCtx, result)
            _lastResult.value = result
            Result.success(result)
        } catch (ce: CancellationException) {
            ModelSelector.unloadAllAiEngines("Benchmark cancelled")
            throw ce
        } catch (t: Throwable) {
            ModelSelector.unloadAllAiEngines("Benchmark error cleanup")
            Result.failure(t)
        }
    }

    private fun persistResult(context: Context, r: AiBenchmarkResult) {
        val obj = JSONObject().apply {
            put("ts", r.timestampMs)
            put("tier", r.deviceTierLabel)
            put("llmModelId", r.llmModelId)
            put("llmExecuted", r.llmExecuted)
            put("loadTimeMs", r.loadTimeMs)
            put("ttftMs", r.ttftMs)
            put("tps", r.tokensPerSec.toDouble())
            put("peakRamDeltaMb", r.peakRamDeltaMb)
            put("availAfterMb", r.availRamAfterUnloadMb)
            put("thermalBefore", r.thermalBefore)
            put("thermalAfter", r.thermalAfter)
            put("batDelta", r.batteryDeltaPct)
            put("sttBackend", r.sttBackend)
            put("sttRtf", r.sttLastRtf.toDouble())
            put("sttMs", r.sttLastMs)
            put("dbMs", r.dbQueryMs)
            put("fts5", r.fts5Active)
            put("summary", r.summaryMessage)
        }
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putString(KEY_LAST_JSON, obj.toString())
            .apply()
    }
}
