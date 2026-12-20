package com.modiprincekr.thedialer.ai

import android.content.Context
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.net.Uri
import android.os.StatFs
import android.os.SystemClock
import android.provider.OpenableColumns
import com.modiprincekr.thedialer.controller.util.PreferenceManager
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.io.FileOutputStream
import java.io.IOException
import java.net.HttpURLConnection
import java.net.SocketTimeoutException
import java.net.URL
import java.net.UnknownHostException
import java.security.MessageDigest
import java.util.Locale
import java.util.concurrent.ConcurrentHashMap
import kotlin.coroutines.coroutineContext

data class CustomImportedModel(
    val id: String,
    val name: String,
    val filePath: String,
    val sizeBytes: Long,
    val extension: String,
    val importedAt: Long
)

sealed interface OfflineModelState {
    data object NotDownloaded : OfflineModelState
    data class Downloading(
        val progressPercent: Int,
        val downloadedBytes: Long,
        val totalBytes: Long
    ) : OfflineModelState
    data object Verifying : OfflineModelState
    data class Downloaded(val filePath: String, val sizeBytes: Long) : OfflineModelState
    data class Error(val message: String) : OfflineModelState
}

/**
 * Thread-safe manager for downloading, verifying, caching, and deleting offline tiny AI models
 * inside `context.filesDir/ai_models/` with live StateFlow progress and RAM-tier enforcement.
 */
object OfflineModelManager {

    private const val CONNECT_TIMEOUT_MS = 20_000
    private const val READ_TIMEOUT_MS = 30_000
    private const val PROGRESS_INTERVAL_MS = 250L
    private const val USER_AGENT = "The-Dialer-Android"
    private const val BUFFER_BYTES = 128 * 1024
    private const val MAX_RETRIES = 3

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val activeJobs = ConcurrentHashMap<String, Job>()
    private val initLock = Any()

    @Volatile
    private var packJob: Job? = null

    @Volatile
    private var initialized = false

    private val _states = MutableStateFlow<Map<String, OfflineModelState>>(
        AiModelCatalog.all.associate { it.id to OfflineModelState.NotDownloaded }
    )
    val states: StateFlow<Map<String, OfflineModelState>> = _states.asStateFlow()

    private val _isPackDownloading = MutableStateFlow(false)
    val isPackDownloading: StateFlow<Boolean> = _isPackDownloading.asStateFlow()

    private val _customModels = MutableStateFlow<List<CustomImportedModel>>(emptyList())
    val customModels: StateFlow<List<CustomImportedModel>> = _customModels.asStateFlow()

    private val SUPPORTED_CUSTOM_EXTENSIONS = setOf("gguf", "litertlm", "bin", "cact")

    fun initialize(context: Context) {
        val appCtx = context.applicationContext
        synchronized(initLock) {
            scanDiskStates(appCtx)
            loadCustomModelsLocked(appCtx)
            initialized = true
        }
    }

    fun refresh(context: Context) {
        val appCtx = context.applicationContext
        scope.launch {
            scanDiskStates(appCtx)
        }
    }

    private fun scanDiskStates(context: Context) {
        runCatching {
            val modelsDir = CactusRuntimeBridge.modelsDir(context)
            val updated = LinkedHashMap<String, OfflineModelState>(AiModelCatalog.all.size)
            for (spec in AiModelCatalog.all) {
                if (activeJobs[spec.id]?.isActive == true) {
                    updated[spec.id] = _states.value[spec.id] ?: OfflineModelState.NotDownloaded
                    continue
                }
                val targetFile = CactusRuntimeBridge.modelFile(context, spec.id)
                updated[spec.id] = when {
                    spec.bundled -> OfflineModelState.Downloaded(
                        filePath = "bundled://${spec.id}",
                        sizeBytes = (spec.sizeMb * 1024.0 * 1024.0).toLong()
                    )
                    targetFile.exists() && targetFile.length() > 0L -> OfflineModelState.Downloaded(
                        filePath = targetFile.absolutePath,
                        sizeBytes = targetFile.length()
                    )
                    else -> OfflineModelState.NotDownloaded
                }
            }
            // Remove orphan temp files that do not belong to an active download
            modelsDir.listFiles { f -> f.isFile && f.name.endsWith(".part") }?.forEach { part ->
                val id = part.name.removeSuffix(".cact.part").removeSuffix(".part")
                if (activeJobs[id]?.isActive != true) {
                    runCatching { part.delete() }
                }
            }
            _states.value = updated
        }
    }

    fun getDownloadedModelPath(modelId: String): String? {
        val downloaded = _states.value[modelId] as? OfflineModelState.Downloaded ?: return null
        return if (downloaded.filePath.startsWith("bundled://") || File(downloaded.filePath).let { it.exists() && it.length() > 0L }) {
            downloaded.filePath
        } else {
            null
        }
    }

    fun isModelDownloaded(modelId: String): Boolean =
        getDownloadedModelPath(modelId) != null

    fun isModelDownloaded(context: Context, modelId: String): Boolean {
        val appCtx = context.applicationContext
        if (!initialized) {
            initialize(appCtx)
        }
        return isModelDownloaded(modelId) || CactusRuntimeBridge.isModelDownloaded(appCtx, modelId)
    }

    fun exceedsDeviceTier(spec: AiModelSpec, profile: DeviceAiProfile): Boolean =
        spec.minRamTier.ordinal > profile.tier.ordinal

    fun isOnUnmeteredWifi(context: Context): Boolean = runCatching {
        val cm = context.applicationContext.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager
            ?: return@runCatching true
        val net = cm.activeNetwork ?: return@runCatching false
        val caps = cm.getNetworkCapabilities(net) ?: return@runCatching false
        caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_NOT_METERED) ||
            caps.hasTransport(NetworkCapabilities.TRANSPORT_WIFI)
    }.getOrDefault(false)

    fun totalStorageBytes(context: Context): Long = runCatching {
        val dir = CactusRuntimeBridge.modelsDir(context)
        val topBytes = dir.listFiles { f -> f.isFile && !f.name.endsWith(".part") }?.sumOf { it.length() } ?: 0L
        val customBytes = File(dir, "custom").listFiles { f -> f.isFile }?.sumOf { it.length() } ?: 0L
        topBytes + customBytes
    }.getOrDefault(0L)

    fun getActiveLlmId(context: Context): String? {
        val prefs = PreferenceManager(context.applicationContext)
        return prefs.getString(PreferenceManager.KEY_OIE_AI_ACTIVE_LLM_ID, null)?.takeIf { it.isNotBlank() }
    }

    fun setActiveLlmId(context: Context, id: String?) {
        PreferenceManager(context.applicationContext)
            .setString(PreferenceManager.KEY_OIE_AI_ACTIVE_LLM_ID, id.orEmpty())
    }

    /**
     * Resolves the active conversational LLM File (imported custom `.gguf`/`.litertlm`/`.bin`/`.cact`
     * or catalog conversational LLM tuned for the device's RAM tier), returning `Pair(label, file)`.
     */
    fun resolvePreferredConversationalModel(context: Context): Pair<String, File>? {
        val appCtx = context.applicationContext
        if (!initialized) initialize(appCtx)

        val preferredId = getActiveLlmId(appCtx)
        if (preferredId != null) {
            _customModels.value.firstOrNull { it.id == preferredId }?.let { custom ->
                val f = File(custom.filePath)
                if (f.exists() && f.length() > 0L) return custom.name to f
            }
            AiModelCatalog.find(preferredId)?.let { spec ->
                val f = CactusRuntimeBridge.modelFile(appCtx, spec.id)
                if (f.exists() && f.length() > 0L) return spec.name to f
            }
        }

        _customModels.value.firstOrNull { File(it.filePath).let { f -> f.exists() && f.length() > 0L } }?.let { custom ->
            return custom.name to File(custom.filePath)
        }

        // Prefer Gemma E4B when downloaded, while preserving fallback selection of the other 4 models
        AiModelCatalog.find("gemma-3n-e4b-it")?.let { gemma ->
            val f = CactusRuntimeBridge.modelFile(appCtx, gemma.id)
            if (f.exists() && f.length() > 0L) return gemma.name to f
        }

        val profile = DeviceCapabilityDetector.detect(appCtx)
        val tierSpecs = AiModelCatalog.conversationalModelsForTier(profile.tier)
        for (spec in tierSpecs + AiModelCatalog.conversationalModels()) {
            val f = CactusRuntimeBridge.modelFile(appCtx, spec.id)
            if (f.exists() && f.length() > 0L) return spec.name to f
        }

        // Never fall back to internal tool-call helper Needle 3 for conversational Oie Ai chat
        return null
    }

    suspend fun importCustomModel(context: Context, uri: Uri): Result<CustomImportedModel> =
        withContext(Dispatchers.IO) {
            runCatching {
                val appCtx = context.applicationContext
                if (!initialized) initialize(appCtx)

                val (displayName, reportedSizeBytes) = resolveDocumentMeta(appCtx, uri)
                val safeDisplayName = displayName ?: "custom_model_${System.currentTimeMillis()}.gguf"
                val ext = safeDisplayName.substringAfterLast('.', "").lowercase(Locale.ROOT)
                require(ext in SUPPORTED_CUSTOM_EXTENSIONS) {
                    "Unsupported model format '.$ext'. Supported: .gguf, .litertlm, .bin, .cact"
                }

                val profile = DeviceCapabilityDetector.detect(appCtx)
                val safeRamCeilingBytes = (profile.totalRamGb * 0.85 * 1024.0 * 1024.0 * 1024.0).toLong()
                if (reportedSizeBytes > 0L && reportedSizeBytes > safeRamCeilingBytes) {
                    throw IllegalStateException(
                        "Model (${formatBytes(reportedSizeBytes)}) exceeds safe RAM envelope for ${profile.tierLabel}"
                    )
                }

                val customDir = File(CactusRuntimeBridge.modelsDir(appCtx), "custom").apply { mkdirs() }
                if (reportedSizeBytes > 0L && !hasEnoughFreeStorage(customDir, reportedSizeBytes)) {
                    throw IOException("Insufficient free storage to import ${formatBytes(reportedSizeBytes)}")
                }

                val safeBase = safeDisplayName.substringBeforeLast('.')
                    .replace(Regex("[^a-zA-Z0-9._-]"), "_")
                    .take(40)
                    .ifBlank { "custom_llm" }
                val modelId = "custom_${safeBase}_${System.currentTimeMillis()}"
                val destFile = File(customDir, "$modelId.$ext")

                appCtx.contentResolver.openInputStream(uri)?.use { input ->
                    FileOutputStream(destFile).use { output ->
                        val buf = ByteArray(128 * 1024)
                        while (true) {
                            coroutineContext.ensureActive()
                            val n = input.read(buf)
                            if (n < 0) break
                            output.write(buf, 0, n)
                        }
                        output.flush()
                    }
                } ?: throw IOException("Unable to read selected file")

                if (!destFile.exists() || destFile.length() <= 4096L) {
                    runCatching { destFile.delete() }
                    throw IOException("Imported model file is empty or truncated")
                }

                if (destFile.length() > safeRamCeilingBytes) {
                    runCatching { destFile.delete() }
                    throw IllegalStateException(
                        "Imported model (${formatBytes(destFile.length())}) exceeds safe RAM envelope for ${profile.tierLabel}"
                    )
                }

                if (!verifyModelFormatIntegrity(destFile, ext)) {
                    runCatching { destFile.delete() }
                    throw IllegalArgumentException(
                        "Invalid or corrupted .$ext file header (expected valid ${ext.uppercase(Locale.ROOT)} binary)"
                    )
                }

                val imported = CustomImportedModel(
                    id = modelId,
                    name = safeDisplayName.substringBeforeLast('.'),
                    filePath = destFile.absolutePath,
                    sizeBytes = destFile.length(),
                    extension = ext,
                    importedAt = System.currentTimeMillis()
                )
                synchronized(initLock) {
                    val updated = listOf(imported) + _customModels.value.filterNot { it.id == imported.id }
                    _customModels.value = updated
                    saveCustomModelsLocked(appCtx, updated)
                    setActiveLlmId(appCtx, imported.id)
                }
                imported
            }
        }

    fun deleteCustomModel(context: Context, modelId: String) {
        val appCtx = context.applicationContext
        scope.launch {
            runCatching { CactusRuntimeBridge.releaseAllModels("Custom model removed") }
            synchronized(initLock) {
                val target = _customModels.value.firstOrNull { it.id == modelId }
                if (target != null) {
                    runCatching { File(target.filePath).delete() }
                }
                val updated = _customModels.value.filterNot { it.id == modelId }
                _customModels.value = updated
                saveCustomModelsLocked(appCtx, updated)
                if (getActiveLlmId(appCtx) == modelId) {
                    setActiveLlmId(appCtx, updated.firstOrNull()?.id)
                }
            }
        }
    }

    private fun resolveDocumentMeta(context: Context, uri: Uri): Pair<String?, Long> = runCatching {
        context.contentResolver.query(
            uri,
            arrayOf(OpenableColumns.DISPLAY_NAME, OpenableColumns.SIZE),
            null,
            null,
            null
        )?.use { c ->
            if (c.moveToFirst()) {
                val name = c.getString(0)
                val size = if (!c.isNull(1)) c.getLong(1) else -1L
                name to size
            } else {
                null to -1L
            }
        } ?: (uri.lastPathSegment?.substringAfterLast('/') to -1L)
    }.getOrDefault(null to -1L)

    fun hasEnoughFreeStorage(dir: File, requiredBytes: Long, marginFactor: Double = 1.2): Boolean {
        val needed = (requiredBytes * marginFactor).toLong().coerceAtLeast(requiredBytes)
        val avail = runCatching { StatFs(dir.absolutePath).availableBytes }.getOrDefault(0L)
        return avail >= needed
    }

    fun verifyModelFormatIntegrity(file: File, ext: String = file.extension): Boolean {
        if (!file.exists() || !file.isFile) return false
        return when (ext.lowercase(Locale.ROOT)) {
            "gguf" -> LlamaCppBridge.isValidGgufFile(file)
            "bin" -> WhisperCppBridge.isValidGgmlFile(file)
            "cact" -> file.length() >= 64L * 1024L
            else -> file.length() >= 4096L
        }
    }

    private fun loadCustomModelsLocked(context: Context) {
        runCatching {
            val raw = PreferenceManager(context).getString(PreferenceManager.KEY_OIE_AI_CUSTOM_MODELS_JSON, "") ?: ""
            if (raw.isBlank()) {
                _customModels.value = emptyList()
                return
            }
            val arr = JSONArray(raw)
            val list = ArrayList<CustomImportedModel>(arr.length())
            for (i in 0 until arr.length()) {
                val obj = arr.optJSONObject(i) ?: continue
                val filePath = obj.optString("filePath", "")
                if (filePath.isBlank() || !File(filePath).exists()) continue
                list.add(
                    CustomImportedModel(
                        id = obj.getString("id"),
                        name = obj.getString("name"),
                        filePath = filePath,
                        sizeBytes = File(filePath).length(),
                        extension = obj.optString("extension", "gguf"),
                        importedAt = obj.optLong("importedAt", System.currentTimeMillis())
                    )
                )
            }
            _customModels.value = list
        }
    }

    private fun saveCustomModelsLocked(context: Context, list: List<CustomImportedModel>) {
        val arr = JSONArray()
        list.forEach { m ->
            arr.put(JSONObject().apply {
                put("id", m.id)
                put("name", m.name)
                put("filePath", m.filePath)
                put("sizeBytes", m.sizeBytes)
                put("extension", m.extension)
                put("importedAt", m.importedAt)
            })
        }
        PreferenceManager(context).setString(PreferenceManager.KEY_OIE_AI_CUSTOM_MODELS_JSON, arr.toString())
    }

    fun downloadedDownloadableCount(context: Context): Pair<Int, Int> {
        val downloadable = AiModelCatalog.all.filter { it.downloadUrl != null || it.bundled }
        val readyCount = downloadable.count { spec ->
            spec.bundled || CactusRuntimeBridge.isModelDownloaded(context, spec.id)
        }
        return readyCount to downloadable.size
    }

    fun recommendedDownloadableSpecs(profile: DeviceAiProfile): List<AiModelSpec> =
        profile.recommendedModelIds
            .mapNotNull { AiModelCatalog.find(it) }
            .filter { it.downloadUrl != null }

    private class NonRetryableHttpException(message: String) : IOException(message)

    fun downloadModel(
        context: Context,
        modelId: String,
        overrideTierLimit: Boolean = false,
        customUrlOverride: String? = null,
        hfTokenOverride: String? = null
    ): Job? {
        if (!initialized) initialize(context)
        val appCtx = context.applicationContext
        val existing = activeJobs[modelId]
        if (existing != null && existing.isActive) return existing

        val existingBytes = runCatching { partFile(appCtx, modelId).takeIf { it.exists() }?.length() ?: 0L }.getOrDefault(0L)
        updateState(modelId, OfflineModelState.Downloading(0, existingBytes, 0L))

        val job = scope.launch {
            runDownloadInternal(appCtx, modelId, overrideTierLimit, customUrlOverride, hfTokenOverride)
        }
        activeJobs[modelId] = job
        job.invokeOnCompletion { activeJobs.remove(modelId, job) }
        return job
    }

    suspend fun downloadModelSuspending(
        context: Context,
        modelId: String,
        overrideTierLimit: Boolean = false
    ) {
        val job = downloadModel(context, modelId, overrideTierLimit) ?: return
        job.join()
    }

    fun downloadRecommendedPack(context: Context, overrideTierLimit: Boolean = false) {
        if (!initialized) initialize(context)
        if (packJob?.isActive == true) return
        val appCtx = context.applicationContext
        packJob = scope.launch {
            _isPackDownloading.value = true
            try {
                val profile = DeviceCapabilityDetector.detect(appCtx)
                val targets = recommendedDownloadableSpecs(profile)
                for (spec in targets) {
                    coroutineContext.ensureActive()
                    if (CactusRuntimeBridge.isModelDownloaded(appCtx, spec.id)) continue
                    runDownloadInternal(appCtx, spec.id, overrideTierLimit)
                }
            } finally {
                _isPackDownloading.value = false
            }
        }
    }

    fun cancelDownload(context: Context, modelId: String) {
        activeJobs.remove(modelId)?.cancel()
        runCatching {
            partFile(context.applicationContext, modelId).delete()
        }
        val spec = AiModelCatalog.find(modelId)
        val resetState = if (spec != null && spec.bundled) {
            OfflineModelState.Downloaded("bundled://$modelId", (spec.sizeMb * 1024.0 * 1024.0).toLong())
        } else {
            OfflineModelState.NotDownloaded
        }
        updateState(modelId, resetState)
    }

    fun cancelDownload(modelId: String) {
        activeJobs.remove(modelId)?.cancel()
        updateState(modelId, OfflineModelState.NotDownloaded)
    }

    fun deleteModel(context: Context, modelId: String) {
        val appCtx = context.applicationContext
        activeJobs.remove(modelId)?.cancel()
        scope.launch {
            runCatching { CactusRuntimeBridge.unloadNow() }
            runCatching {
                CactusRuntimeBridge.modelFile(appCtx, modelId).delete()
                partFile(appCtx, modelId).delete()
            }
            val spec = AiModelCatalog.find(modelId)
            if (spec?.bundled == true) {
                updateState(
                    modelId,
                    OfflineModelState.Downloaded("bundled://$modelId", (spec.sizeMb * 1024.0 * 1024.0).toLong())
                )
            } else {
                updateState(modelId, OfflineModelState.NotDownloaded)
            }
        }
    }

    fun deleteAllModels(context: Context) {
        val appCtx = context.applicationContext
        packJob?.cancel()
        activeJobs.values.forEach { it.cancel() }
        activeJobs.clear()
        scope.launch {
            runCatching { CactusRuntimeBridge.unloadNow() }
            runCatching {
                CactusRuntimeBridge.modelsDir(appCtx).listFiles()?.forEach { f ->
                    if (f.isFile) f.delete()
                }
                File(CactusRuntimeBridge.modelsDir(appCtx), "custom").deleteRecursively()
                _customModels.value = emptyList()
                PreferenceManager(appCtx).setString(PreferenceManager.KEY_OIE_AI_CUSTOM_MODELS_JSON, "")
                setActiveLlmId(appCtx, null)
            }
            scanDiskStates(appCtx)
        }
    }

    suspend fun runQuickSelfTest(context: Context, modelId: String): Result<String> = withContext(Dispatchers.IO) {
        val appCtx = context.applicationContext
        val spec = AiModelCatalog.find(modelId)
            ?: return@withContext Result.failure(IllegalArgumentException("Unknown model: $modelId"))
        if (!spec.bundled && !CactusRuntimeBridge.isModelDownloaded(appCtx, modelId)) {
            return@withContext Result.failure(IllegalStateException("Download ${spec.name} first"))
        }
        if (spec.bundled) {
            return@withContext Result.success("${spec.name} bundled descriptor ready (${spec.sizeMb} MB)")
        }
        val file = CactusRuntimeBridge.modelFile(appCtx, modelId)
        val isGguf = file.extension.equals("gguf", ignoreCase = true)
        if (!isGguf && !CactusRuntimeBridge.isNativeAvailable) {
            return@withContext Result.success(
                "Model verified on disk (${formatBytes(file.length())}) · Native runtime fallback active on this ABI"
            )
        }
        when (spec.taskType) {
            AiTaskType.ACTION_ROUTER, AiTaskType.CONVERSATIONAL_LLM -> {
                if (isGguf) {
                    LlamaCppBridge.runSelfTest(appCtx, modelId, file)
                } else {
                    CactusRuntimeBridge.completeText(
                        context = appCtx,
                        modelId = modelId,
                        systemPrompt = "Reply with OK.",
                        input = "Ping",
                        maxTokens = 16
                    ).map { output ->
                        "Cactus test passed: ${output.trim().ifBlank { "Engine responsive" }}"
                    }
                }
            }
            AiTaskType.SPEECH_TO_TEXT -> {
                if (file.extension.equals("bin", ignoreCase = true)) {
                    if (!WhisperCppBridge.isValidGgmlFile(file)) {
                        return@withContext Result.failure(IllegalStateException("Corrupted GGML Whisper file"))
                    }
                    if (!WhisperCppBridge.isNativeAvailable) {
                        return@withContext Result.success(
                            "GGML Whisper verified (${formatBytes(file.length())}) · Build release APK via CI for native whisper.cpp"
                        )
                    }
                    val silencePcm = FloatArray(16_000)
                    return@withContext WhisperCppBridge.transcribePcm(
                        context = appCtx,
                        modelFile = file,
                        modelId = modelId,
                        pcm16k = silencePcm,
                        languageHint = "auto"
                    ).map { out ->
                        "whisper.cpp passed (${out.transcribeMs}ms, RTF %.2fx)".format(out.rtf)
                    }
                }
                val silencePcm = FloatArray(1600) // 100ms 16kHz silence frame
                CactusRuntimeBridge.transcribePcm(
                    context = appCtx,
                    modelId = modelId,
                    pcm16k = silencePcm,
                    language = "en",
                    wordTimestamps = false
                ).map {
                    "Whistle runtime loaded & decoded audio frame cleanly"
                }
            }
            else -> {
                Result.success("${spec.name} verified (${formatBytes(file.length())})")
            }
        }
    }

    private suspend fun runDownloadInternal(
        context: Context,
        modelId: String,
        overrideTierLimit: Boolean,
        customUrlOverride: String? = null,
        hfTokenOverride: String? = null
    ) {
        val spec = AiModelCatalog.find(modelId)
        if (spec == null) {
            updateState(modelId, OfflineModelState.Error("Unknown model ID"))
            return
        }
        if (spec.bundled) {
            updateState(
                modelId,
                OfflineModelState.Downloaded("bundled://${spec.id}", (spec.sizeMb * 1024.0 * 1024.0).toLong())
            )
            return
        }
        val url = customUrlOverride?.trim()?.takeIf { it.isNotBlank() } ?: spec.downloadUrl
        if (url.isBlank()) {
            updateState(modelId, OfflineModelState.Error("No download URL configured yet"))
            return
        }
        if (!url.startsWith("https://", ignoreCase = true)) {
            updateState(modelId, OfflineModelState.Error("Blocked non-HTTPS download URL"))
            return
        }

        val modelsRoot = CactusRuntimeBridge.modelsDir(context)
        val expectedBytes = (spec.sizeMb * 1024.0 * 1024.0).toLong().coerceAtLeast(1024L * 1024L)
        if (!hasEnoughFreeStorage(modelsRoot, expectedBytes, marginFactor = 1.15)) {
            val availMb = runCatching { StatFs(modelsRoot.absolutePath).availableBytes / (1024L * 1024L) }.getOrDefault(0L)
            updateState(
                modelId,
                OfflineModelState.Error("Insufficient storage: need ~${(spec.sizeMb * 1.15).toInt()} MB, ${availMb} MB free")
            )
            return
        }

        val prefs = PreferenceManager(context)
        val wifiOnly = prefs.getBoolean(PreferenceManager.KEY_OFFLINE_AI_WIFI_ONLY, false)
        if (wifiOnly && !isOnUnmeteredWifi(context)) {
            updateState(
                modelId,
                OfflineModelState.Error("Wi-Fi Only mode enabled — connect to Wi-Fi or disable Wi-Fi Only")
            )
            return
        }

        val profile = DeviceCapabilityDetector.detect(context)
        val allowOverride = overrideTierLimit ||
            prefs.getBoolean(PreferenceManager.KEY_OFFLINE_AI_TIER_OVERRIDE, false)
        if (exceedsDeviceTier(spec, profile) && !allowOverride) {
            updateState(
                modelId,
                OfflineModelState.Error("Requires ${spec.minRamTier.label} (exceeds ${profile.tierLabel})")
            )
            return
        }

        val effectiveToken = hfTokenOverride?.trim()?.takeIf { it.isNotBlank() }
            ?: prefs.getString(PreferenceManager.KEY_OIE_AI_HF_TOKEN, null)?.trim()?.takeIf { it.isNotBlank() }

        val targetFile = CactusRuntimeBridge.modelFile(context, spec.id)
        val tempFile = partFile(context, spec.id)
        tempFile.parentFile?.mkdirs()

        try {
            val initialBytes = if (tempFile.exists()) tempFile.length() else 0L
            updateState(modelId, OfflineModelState.Downloading(0, initialBytes, 0L))

            var attempt = 0
            while (true) {
                coroutineContext.ensureActive()
                try {
                    streamDownloadWithResume(modelId, url, tempFile, effectiveToken)
                    break
                } catch (ce: CancellationException) {
                    throw ce
                } catch (nre: NonRetryableHttpException) {
                    throw nre
                } catch (ioe: IOException) {
                    attempt++
                    if (attempt >= MAX_RETRIES) {
                        throw ioe
                    }
                    delay(1_200L * attempt)
                }
            }

            coroutineContext.ensureActive()
            updateState(modelId, OfflineModelState.Verifying)

            if (!tempFile.exists() || tempFile.length() < 4096L) {
                runCatching { tempFile.delete() }
                throw IOException("Downloaded model file is incomplete or invalid")
            }

            val expectedSha = spec.sha256
            if (!expectedSha.isNullOrBlank()) {
                val actualSha = computeSha256(tempFile)
                if (!actualSha.equals(expectedSha, ignoreCase = true)) {
                    tempFile.delete()
                    throw SecurityException("SHA-256 checksum mismatch")
                }
            }

            if (!verifyModelFormatIntegrity(tempFile, targetFile.extension)) {
                runCatching { tempFile.delete() }
                throw IOException("Downloaded file failed ${targetFile.extension.uppercase(Locale.ROOT)} format validation")
            }

            if (targetFile.exists()) {
                targetFile.delete()
            }
            if (!tempFile.renameTo(targetFile)) {
                tempFile.copyTo(targetFile, overwrite = true)
                tempFile.delete()
            }

            updateState(
                modelId,
                OfflineModelState.Downloaded(
                    filePath = targetFile.absolutePath,
                    sizeBytes = targetFile.length()
                )
            )
        } catch (ce: CancellationException) {
            runCatching { tempFile.delete() }
            updateState(modelId, OfflineModelState.NotDownloaded)
            throw ce
        } catch (t: Throwable) {
            val friendlyMsg = when (t) {
                is UnknownHostException -> "No internet connection or DNS lookup failed"
                is SocketTimeoutException -> "Connection timed out — tap Retry to resume"
                else -> t.message?.takeIf { it.isNotBlank() } ?: "Download failed"
            }
            updateState(modelId, OfflineModelState.Error(friendlyMsg))
        }
    }

    private suspend fun streamDownloadWithResume(
        modelId: String,
        urlString: String,
        tempFile: File,
        hfToken: String? = null
    ) {
        var existingBytes = if (tempFile.exists()) tempFile.length() else 0L
        val (conn, effectiveRangeAccepted) = openConnectionFollowingRedirects(urlString, existingBytes, hfToken = hfToken)

        try {
            val code = conn.responseCode
            if (code == 416) {
                return
            }
            if (code == 401 || code == 403) {
                runCatching { tempFile.delete() }
                throw NonRetryableHttpException("Access denied (HTTP $code). This model may require a Hugging Face token.")
            }
            if (code == 404 || code == 410) {
                runCatching { tempFile.delete() }
                throw NonRetryableHttpException("Model file not found on server (HTTP $code).")
            }
            if (code >= 400) {
                val errSnippet = runCatching {
                    conn.errorStream?.bufferedReader(Charsets.UTF_8)?.use { it.readText().take(120) }
                }.getOrNull().orEmpty()
                throw IOException(
                    if (errSnippet.isNotBlank()) "HTTP $code: $errSnippet"
                    else "HTTP $code: ${conn.responseMessage ?: "Server error"}"
                )
            }
            if (code !in 200..299) {
                throw IOException("HTTP $code")
            }
            val contentType = conn.getHeaderField("Content-Type")?.lowercase(Locale.ROOT).orEmpty()
            if (contentType.contains("text/html")) {
                runCatching { tempFile.delete() }
                throw NonRetryableHttpException("Server returned an HTML page instead of a model binary (check URL or HF token).")
            }
            if (code == 200 || !effectiveRangeAccepted) {
                existingBytes = 0L
            }

            val contentLen = conn.contentLengthLong.coerceAtLeast(0L)
            val totalBytes = if (contentLen > 0L) existingBytes + contentLen else 0L
            var downloaded = existingBytes
            var lastEmitMs = 0L

            conn.inputStream.use { input ->
                FileOutputStream(tempFile, existingBytes > 0L).use { output ->
                    val buffer = ByteArray(BUFFER_BYTES)
                    while (true) {
                        coroutineContext.ensureActive()
                        val read = input.read(buffer)
                        if (read < 0) break
                        output.write(buffer, 0, read)
                        downloaded += read

                        val now = SystemClock.elapsedRealtime()
                        if (now - lastEmitMs >= PROGRESS_INTERVAL_MS) {
                            lastEmitMs = now
                            val pct = if (totalBytes > 0L) {
                                ((downloaded * 100L) / totalBytes).toInt().coerceIn(0, 99)
                            } else {
                                0
                            }
                            updateState(
                                modelId,
                                OfflineModelState.Downloading(
                                    progressPercent = pct,
                                    downloadedBytes = downloaded,
                                    totalBytes = totalBytes
                                )
                            )
                        }
                    }
                    output.flush()
                    if (totalBytes > 0L && downloaded < totalBytes) {
                        throw IOException("Connection closed early ($downloaded / $totalBytes bytes)")
                    }
                }
            }

            updateState(
                modelId,
                OfflineModelState.Downloading(
                    progressPercent = 100,
                    downloadedBytes = downloaded,
                    totalBytes = if (totalBytes > 0L) totalBytes else downloaded
                )
            )
        } finally {
            conn.disconnect()
        }
    }

    /**
     * Manually follows up to 8 cross-host HTTP redirects (301/302/303/307/308) because HuggingFace
     * `resolve/main/` redirects across hosts (`huggingface.co` -> `cas-bridge.xethub.hf.co` / `cdn-lfs`),
     * where Java's built-in `instanceFollowRedirects` drops redirects or strips headers.
     */
    private fun openConnectionFollowingRedirects(
        initialUrl: String,
        existingBytes: Long,
        maxRedirects: Int = 8,
        hfToken: String? = null
    ): Pair<HttpURLConnection, Boolean> {
        var currentUrl = URL(initialUrl)
        var hops = 0
        while (true) {
            if (!currentUrl.protocol.equals("https", ignoreCase = true)) {
                throw SecurityException("Refused non-HTTPS redirect target: ${currentUrl.host}")
            }
            val conn = (currentUrl.openConnection() as HttpURLConnection).apply {
                requestMethod = "GET"
                instanceFollowRedirects = false
                connectTimeout = CONNECT_TIMEOUT_MS
                readTimeout = READ_TIMEOUT_MS
                setRequestProperty("User-Agent", USER_AGENT)
                setRequestProperty("Accept", "*/*")
                setRequestProperty("Accept-Encoding", "identity")
                if (!hfToken.isNullOrBlank() && currentUrl.host.endsWith("huggingface.co", ignoreCase = true)) {
                    setRequestProperty("Authorization", "Bearer $hfToken")
                }
                if (existingBytes > 0L) {
                    setRequestProperty("Range", "bytes=$existingBytes-")
                }
            }
            val code = conn.responseCode
            val isRedirect = code == 301 || code == 302 || code == 303 || code == 307 || code == 308
            if (!isRedirect) {
                return conn to (code == 206 && existingBytes > 0L)
            }
            val location = conn.getHeaderField("Location")?.trim()
            conn.disconnect()
            if (location.isNullOrBlank()) {
                throw IOException("HTTP $code redirect missing Location header")
            }
            if (++hops > maxRedirects) {
                throw IOException("Too many redirects (>$maxRedirects)")
            }
            currentUrl = URL(currentUrl, location)
        }
    }

    private fun partFile(context: Context, modelId: String): File =
        File(CactusRuntimeBridge.modelsDir(context), "$modelId.part")

    private fun updateState(modelId: String, state: OfflineModelState) {
        _states.update { current ->
            current + (modelId to state)
        }
    }

    private fun computeSha256(file: File): String {
        val digest = MessageDigest.getInstance("SHA-256")
        file.inputStream().use { input ->
            val buf = ByteArray(64 * 1024)
            while (true) {
                val n = input.read(buf)
                if (n <= 0) break
                digest.update(buf, 0, n)
            }
        }
        return digest.digest().joinToString("") { "%02x".format(it) }
    }

    fun formatBytes(bytes: Long): String = when {
        bytes <= 0L -> "0 MB"
        bytes < 1024L * 1024L -> "${(bytes / 1024L).coerceAtLeast(1L)} KB"
        bytes < 1024L * 1024L * 1024L -> "%.1f MB".format(bytes / (1024.0 * 1024.0))
        else -> "%.2f GB".format(bytes / (1024.0 * 1024.0 * 1024.0))
    }
}
