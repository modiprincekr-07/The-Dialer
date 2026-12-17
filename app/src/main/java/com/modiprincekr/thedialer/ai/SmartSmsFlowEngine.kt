package com.modiprincekr.thedialer.ai

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.net.Uri
import android.os.BatteryManager
import android.os.PowerManager
import android.os.SystemClock
import android.provider.CalendarContract
import android.widget.Toast
import com.modiprincekr.thedialer.modal.data.SmsConversation
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale
import java.util.concurrent.TimeUnit

enum class SmartCardType(val label: String) {
    BILL_DUE("Bill Due"),
    TRAIN_PNR("Train PNR"),
    FLIGHT_BOOKING("Flight"),
    COURIER_DELIVERY("Courier"),
    RECHARGE_EXPIRY("Recharge Expiry"),
    RECHARGE_PENDING("Recharge Pending"),
    RECHARGE_OFFER("Recharge Offer")
}

data class SmartActionCard(
    val id: String,
    val type: SmartCardType,
    val threadId: Long,
    val address: String,
    val title: String,
    val subtitle: String,
    val amount: String? = null,
    val dueDateMillis: Long? = null,
    val referenceCode: String? = null,
    val actionUrl: String? = null,
    val createdAt: Long = System.currentTimeMillis(),
    val dismissed: Boolean = false,
    val generatedByAi: Boolean = false
) {
    fun toJson(): JSONObject = JSONObject().apply {
        put("id", id)
        put("type", type.name)
        put("threadId", threadId)
        put("address", address)
        put("title", title)
        put("subtitle", subtitle)
        amount?.let { put("amount", it) }
        dueDateMillis?.let { put("dueDateMillis", it) }
        referenceCode?.let { put("referenceCode", it) }
        actionUrl?.let { put("actionUrl", it) }
        put("createdAt", createdAt)
        put("dismissed", dismissed)
        put("generatedByAi", generatedByAi)
    }

    companion object {
        fun fromJson(obj: JSONObject): SmartActionCard? = runCatching {
            val type = SmartCardType.valueOf(obj.getString("type"))
            SmartActionCard(
                id = obj.getString("id"),
                type = type,
                threadId = obj.optLong("threadId", 0L),
                address = obj.optString("address", ""),
                title = obj.getString("title"),
                subtitle = obj.optString("subtitle", ""),
                amount = obj.optString("amount", "").takeIf { it.isNotBlank() },
                dueDateMillis = if (obj.has("dueDateMillis") && !obj.isNull("dueDateMillis")) obj.optLong("dueDateMillis") else null,
                referenceCode = obj.optString("referenceCode", "").takeIf { it.isNotBlank() },
                actionUrl = obj.optString("actionUrl", "").takeIf { it.isNotBlank() },
                createdAt = obj.optLong("createdAt", System.currentTimeMillis()),
                dismissed = obj.optBoolean("dismissed", false),
                generatedByAi = obj.optBoolean("generatedByAi", false)
            )
        }.getOrNull()
    }
}

data class FlowStressTestReport(
    val passed: Boolean,
    val tierLabel: String,
    val cardsGenerated: Int,
    val extractMs: Long,
    val nativeTested: Boolean,
    val nativePassed: Boolean,
    val unloadVerified: Boolean,
    val summaryLine: String
)

/**
 * Phase 5: RAM-Adaptive Multi-Step SMS-to-Action Flow Engine.
 *
 * Execution strategy by RAM Tier:
 * - FLAGSHIP_12GB: Chained 3-step Cactus pipeline (Classify -> Structured JSON Extract -> Card Build)
 *   for top actionable messages when models are ready, keeping warm cache up to 180s.
 * - MID_8GB: Single-pass Cactus extraction when charging/idle, else deterministic <5ms regex.
 * - BUDGET_4GB: Zero-RAM deterministic regex extractors in background (<5ms, zero C++ loads);
 *   supports explicit on-demand "Extract Card" inside a chat thread with 25s auto-unload.
 */
object SmartSmsFlowEngine {

    private const val CACHE_FILE = "smart_sms_cards.json"
    private const val MAX_CARDS = 50
    private val EXPIRY_GRACE_MS = TimeUnit.DAYS.toMillis(7)
    private val MAX_CARD_AGE_MS = TimeUnit.DAYS.toMillis(30)

    private val storeMutex = Mutex()
    @Volatile
    private var loadedFromDisk = false
    private val cachedCards = ArrayList<SmartActionCard>()

    private val _activeCards = MutableStateFlow<List<SmartActionCard>>(emptyList())
    val activeCards: StateFlow<List<SmartActionCard>> = _activeCards.asStateFlow()

    // Actionable SMS detection regexes
    private val PNR_TRAIN_REGEX = Regex(
        """\b(?:irctc|pnr(?:\s*(?:no|number|#))?)\s*[:=-]?\s*([0-9]{10})\b""",
        RegexOption.IGNORE_CASE
    )
    private val TRAIN_NO_REGEX = Regex(
        """\b(?:train|trn)\s*(?:no\.?|#)?\s*[:=-]?\s*(\d{5})\b""",
        RegexOption.IGNORE_CASE
    )
    private val FLIGHT_CODE_REGEX = Regex(
        """\b(6E|AI|UK|SG|QP|IX|EK|QR|BA|LH|SQ|EY)[- ]?(\d{2,4})\b"""
    )
    private val FLIGHT_PNR_REGEX = Regex(
        """\b(?:pnr|booking\s*(?:ref|id|code)|ref)\s*[:=-]?\s*([A-Z0-9]{5,8})\b""",
        RegexOption.IGNORE_CASE
    )
    private val ROUTE_REGEX = Regex("""\b([A-Z]{3})\s*(?:-|to|->)\s*([A-Z]{3})\b""")
    private val COURIER_BRAND_REGEX = Regex(
        """\b(delhivery|bluedart|blue\s*dart|dtdc|ekart|xpressbees|india\s*post|amazon|flipkart|fedex|dhl|ecom\s*express|shadowfax)\b""",
        RegexOption.IGNORE_CASE
    )
    private val COURIER_AWB_REGEX = Regex(
        """\b(?:awb|tracking\s*(?:id|no\.?|number|#)?|waybill|shipment\s*(?:id|no\.?))\s*[:=-]?\s*([A-Z0-9]{8,22})\b""",
        RegexOption.IGNORE_CASE
    )
    private val BILL_DUE_KEYWORD_REGEX = Regex(
        """\b(?:due\s*(?:date|on|by)|bill\s*(?:amount|due|generated)|total\s*(?:amt|amount)?\s*due|min(?:imum)?\s*due|emi\s*(?:due|amount)|electricity\s*bill|broadband\s*bill|credit\s*card\s*(?:statement|bill))\b""",
        RegexOption.IGNORE_CASE
    )
    private val RECHARGE_EXPIRY_REGEX = Regex(
        """\b(?:expir(?:e|es|ed|ing)\s+(?:on|today|tomorrow|soon)|validity\s+ends|will\s+expire|last\s+day\s+to\s+renew)\b""",
        RegexOption.IGNORE_CASE
    )
    private val RECHARGE_PENDING_REGEX = Regex(
        """\b(?:recharge\s+is\s+pending|due\s+to\s+no\s+recharge|services\s+[^.]{0,40}\s+are\s+not\s+working|incoming\s+calls\s+are\s+not\s+working|outgoing\s+(?:calls|sms)\s+(?:are\s+)?(?:barred|stopped|not\s+working)|service\s+validity\s+has\s+expired)\b""",
        RegexOption.IGNORE_CASE
    )
    private val MOBILE_OR_MASKED_REGEX = Regex(
        """\b(?:\+?91[- ]?)?([6-9]\d{9}|[6-9]\d[xX*]{4,6}\d{2,4}|[xX*]{4,}\d{3,4})\b"""
    )
    private val PROMO_OFFER_PHRASE_REGEX = Regex(
        """\b(?:recharge\s+now\s+with|missing\s+out\s+on|special\s+offer|recommended\s+pack|enjoy\s+unlimited|exclusive\s+offer|upgrade\s+to)\b""",
        RegexOption.IGNORE_CASE
    )
    private val PLAN_VALIDITY_REGEX = com.modiprincekr.thedialer.ai.engines.FinanceParsingHelpers.PLAN_VALIDITY_REGEX
    private val PLAN_BENEFIT_REGEX = com.modiprincekr.thedialer.ai.engines.FinanceParsingHelpers.PLAN_BENEFIT_REGEX
    private val AMOUNT_REGEX = com.modiprincekr.thedialer.ai.engines.FinanceParsingHelpers.AMOUNT_REGEX
    private val URL_REGEX = Regex("""https?://[^\s<>"]+""", RegexOption.IGNORE_CASE)
    private val BLOCKED_URL_EXTENSIONS = listOf(".apk", ".exe", ".bat", ".sh")

    private val DATE_SLASH_REGEX = Regex("""\b(\d{1,2})[/-](\d{1,2})[/-](\d{2,4})\b""")
    private val DATE_TEXT_MONTH_REGEX = Regex(
        """\b(\d{1,2})[- ]?(Jan|Feb|Mar|Apr|May|Jun|Jul|Aug|Sep|Sept|Oct|Nov|Dec)[a-z]*[- ,]*(\d{2,4})?\b""",
        RegexOption.IGNORE_CASE
    )

    suspend fun initialize(context: Context) {
        val appCtx = context.applicationContext
        storeMutex.withLock {
            ensureLoadedLocked(appCtx)
            pruneAndPublishLocked(appCtx)
        }
    }

    /**
     * Scans recent SMS conversations adaptively per Device RAM Tier and updates active Smart Action Cards.
     */
    suspend fun processConversationsBatch(
        context: Context,
        conversations: List<SmsConversation>
    ) = withContext(Dispatchers.IO) {
        if (conversations.isEmpty()) return@withContext
        val appCtx = context.applicationContext
        storeMutex.withLock { ensureLoadedLocked(appCtx) }

        val profile = DeviceCapabilityDetector.detect(appCtx)
        val hasNeedle = CactusRuntimeBridge.isNativeAvailable &&
            OfflineModelManager.isModelDownloaded(appCtx, "needle3") &&
            DeviceCapabilityDetector.canRunAiInference(appCtx)

        val existingIds = storeMutex.withLock { cachedCards.mapTo(HashSet()) { it.id } }
        val newCards = ArrayList<SmartActionCard>()
        var aiCallsRemaining = when (profile.tier) {
            RamTier.FLAGSHIP_12GB -> if (hasNeedle) 3 else 0
            RamTier.MID_8GB -> if (hasNeedle && isChargingOrInteractiveIdle(appCtx)) 2 else 0
            RamTier.BUDGET_4GB -> 0
        }

        for (conv in conversations.take(35)) {
            if (conv.snippet.isBlank()) continue
            val candidateId = buildCardId(conv.threadId, conv.address, conv.snippet)
            if (existingIds.contains(candidateId)) continue

            val regexCard = extractDeterministicCard(
                cardId = candidateId,
                threadId = conv.threadId,
                address = conv.address,
                body = conv.snippet,
                timestamp = conv.date,
                senderName = conv.contactName
            ) ?: continue

            val finalCard = if (aiCallsRemaining > 0) {
                aiCallsRemaining--
                enrichOrRunFlowWithAi(
                    context = appCtx,
                    profile = profile,
                    fallback = regexCard,
                    body = conv.snippet
                )
            } else {
                regexCard
            }
            newCards.add(finalCard)
        }

        if (newCards.isNotEmpty()) {
            storeMutex.withLock {
                ensureLoadedLocked(appCtx)
                upsertCardsLocked(appCtx, newCards)
            }
        }
    }

    /**
     * Explicit on-demand card extraction inside an open conversation (allowed on all tiers including 4GB,
     * with automatic 25s idle unload on BUDGET_4GB).
     */
    suspend fun extractCardOnDemand(
        context: Context,
        threadId: Long,
        address: String,
        body: String,
        timestamp: Long,
        senderName: String? = null
    ): SmartActionCard? = withContext(Dispatchers.IO) {
        if (body.isBlank()) return@withContext null
        val appCtx = context.applicationContext
        val cardId = buildCardId(threadId, address, body)
        val baseCard = extractDeterministicCard(
            cardId = cardId,
            threadId = threadId,
            address = address,
            body = body,
            timestamp = timestamp,
            senderName = senderName
        ) ?: return@withContext null

        val profile = DeviceCapabilityDetector.detect(appCtx)
        val canUseAi = CactusRuntimeBridge.isNativeAvailable &&
            OfflineModelManager.isModelDownloaded(appCtx, "needle3") &&
            DeviceCapabilityDetector.canRunAiInference(appCtx)

        val resolved = if (canUseAi) {
            val enriched = enrichOrRunFlowWithAi(appCtx, profile, baseCard, body)
            CactusRuntimeBridge.scheduleAutoUnload(profile.idleUnloadMs)
            enriched
        } else {
            baseCard
        }

        storeMutex.withLock {
            ensureLoadedLocked(appCtx)
            upsertCardsLocked(appCtx, listOf(resolved))
        }
        resolved
    }

    /**
     * Thread-aware on-demand card extraction inspecting the latest 4–5 messages and merging
     * split messages from the same sender within ±5 minutes (e.g. recharge confirmation + validity).
     */
    suspend fun extractThreadCardOnDemand(
        context: Context,
        threadId: Long,
        address: String,
        recentMessages: List<Pair<String, Long>>,
        senderName: String? = null
    ): SmartActionCard? = withContext(Dispatchers.IO) {
        val sorted = recentMessages
            .filter { it.first.isNotBlank() }
            .sortedByDescending { it.second }
            .take(5)
        if (sorted.isEmpty()) return@withContext null

        val appCtx = context.applicationContext
        val windowMs = TimeUnit.MINUTES.toMillis(5)
        val anchor = sorted.first()
        val sameWindow = sorted.filter { kotlin.math.abs(anchor.second - it.second) <= windowMs }
        val mergedBody = sameWindow
            .sortedBy { it.second }
            .joinToString("\n") { it.first.trim() }

        val candidatesToTry = buildList {
            if (sameWindow.size > 1) add(mergedBody to anchor.second)
            sorted.forEach { add(it) }
        }

        var chosenBase: SmartActionCard? = null
        var chosenBody = anchor.first
        for ((candBody, candTs) in candidatesToTry) {
            val cardId = buildCardId(threadId, address, candBody)
            val card = extractDeterministicCard(
                cardId = cardId,
                threadId = threadId,
                address = address,
                body = candBody,
                timestamp = candTs,
                senderName = senderName
            )
            if (card != null) {
                chosenBase = card
                chosenBody = candBody
                break
            }
        }
        val baseCard = chosenBase ?: return@withContext null

        val profile = DeviceCapabilityDetector.detect(appCtx)
        val canUseAi = CactusRuntimeBridge.isNativeAvailable &&
            OfflineModelManager.isModelDownloaded(appCtx, "needle3") &&
            DeviceCapabilityDetector.canRunAiInference(appCtx)

        val resolved = if (canUseAi) {
            val enriched = enrichOrRunFlowWithAi(appCtx, profile, baseCard, chosenBody)
            CactusRuntimeBridge.scheduleAutoUnload(profile.idleUnloadMs)
            enriched
        } else {
            baseCard
        }

        storeMutex.withLock {
            ensureLoadedLocked(appCtx)
            upsertCardsLocked(appCtx, listOf(resolved))
        }
        resolved
    }

    /**
     * Quick check if a conversation snippet or message looks actionable for on-demand "Extract Card".
     */
    fun looksActionable(body: String): Boolean {
        if (body.length < 12) return false
        return PNR_TRAIN_REGEX.containsMatchIn(body) ||
            FLIGHT_CODE_REGEX.containsMatchIn(body) ||
            COURIER_AWB_REGEX.containsMatchIn(body) ||
            (COURIER_BRAND_REGEX.containsMatchIn(body) &&
                (body.contains("deliver", ignoreCase = true) || body.contains("dispatch", ignoreCase = true) || body.contains("shipped", ignoreCase = true) || body.contains("out for", ignoreCase = true))) ||
            BILL_DUE_KEYWORD_REGEX.containsMatchIn(body) ||
            RECHARGE_PENDING_REGEX.containsMatchIn(body) ||
            RECHARGE_EXPIRY_REGEX.containsMatchIn(body) ||
            PROMO_OFFER_PHRASE_REGEX.containsMatchIn(body)
    }

    suspend fun dismissCard(context: Context, cardId: String) {
        val appCtx = context.applicationContext
        storeMutex.withLock {
            ensureLoadedLocked(appCtx)
            val idx = cachedCards.indexOfFirst { it.id == cardId }
            if (idx >= 0) {
                cachedCards[idx] = cachedCards[idx].copy(dismissed = true)
                pruneAndPublishLocked(appCtx)
            }
        }
    }

    /**
     * Live diagnostics stress-test invoked from OfflineAiSettingsScreen.
     * Exercises realistic bank/IRCTC SMS extraction + optional Cactus native load -> inference -> unload.
     */
    suspend fun runStressTest(context: Context): FlowStressTestReport = withContext(Dispatchers.IO) {
        val appCtx = context.applicationContext
        val profile = DeviceCapabilityDetector.detect(appCtx)
        val startMs = SystemClock.elapsedRealtime()

        val sampleIrctc =
            "IRCTC PNR: 4829104756 Train: 12952 Rajdhani Exp DOJ: 28-Dec-2026 Class 3A Confirmed. Total ₹2,485."
        val sampleBill =
            "HDFC Bank Credit Card statement generated. Total Amount Due: ₹18,450.00. Due Date: 30/12/2026. Pay via https://hdfcbank.com/pay"

        val c1 = extractDeterministicCard("stress_irctc", 101L, "AD-IRCTCS", sampleIrctc, System.currentTimeMillis(), "IRCTC")
        val c2 = extractDeterministicCard("stress_bill", 102L, "AD-HDFCBK", sampleBill, System.currentTimeMillis(), "HDFC Bank")
        val cards = listOfNotNull(c1, c2)
        val fieldsValid = c1?.referenceCode == "4829104756" &&
            c1.type == SmartCardType.TRAIN_PNR &&
            c2?.amount?.contains("18,450") == true &&
            c2.type == SmartCardType.BILL_DUE

        var nativeTested = false
        var nativePassed = true
        var unloadVerified = true

        val canRunNative = CactusRuntimeBridge.isNativeAvailable &&
            OfflineModelManager.isModelDownloaded(appCtx, "needle3") &&
            DeviceCapabilityDetector.canRunAiInference(appCtx)

        if (canRunNative) {
            nativeTested = true
            val aiRes = CactusRuntimeBridge.completeText(
                context = appCtx,
                modelId = "needle3",
                systemPrompt = "Classify SMS intent and output JSON {\"type\":\"BILL_DUE\",\"referenceCode\":\"...\"}.",
                input = sampleBill,
                maxTokens = 64
            )
            nativePassed = aiRes.isSuccess
            CactusRuntimeBridge.unloadNow("Diagnostics stress-test cleanup")
            unloadVerified = CactusRuntimeBridge.telemetry.value.activeLoadedModelsCount == 0
        }

        val elapsed = (SystemClock.elapsedRealtime() - startMs).coerceAtLeast(1L)
        val allPassed = fieldsValid && (!nativeTested || (nativePassed && unloadVerified))
        val modeNote = if (nativeTested) "Native load→infer→release verified" else "Regex pipeline verified (native idle/no model)"

        FlowStressTestReport(
            passed = allPassed,
            tierLabel = profile.tier.label,
            cardsGenerated = cards.size,
            extractMs = elapsed,
            nativeTested = nativeTested,
            nativePassed = nativePassed,
            unloadVerified = unloadVerified,
            summaryLine = if (allPassed) {
                "PASS (${elapsed}ms) • ${cards.size} cards parsed • $modeNote"
            } else {
                "WARN (${elapsed}ms) • nativeOk=$nativePassed unloadOk=$unloadVerified fieldsOk=$fieldsValid"
            }
        )
    }

    // ─────────────────────────────────────────────────────────────────────────────
    // 1-Tap Card Action Helpers (zero dangerous permissions required)
    // ─────────────────────────────────────────────────────────────────────────────

    fun copyReferenceCode(context: Context, code: String) {
        if (code.isBlank()) return
        runCatching {
            val cb = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
            cb?.setPrimaryClip(ClipData.newPlainText("Reference Code", code))
            Toast.makeText(context, "Copied: $code", Toast.LENGTH_SHORT).show()
        }
    }

    fun openCalendarReminder(context: Context, card: SmartActionCard) {
        runCatching {
            val startMillis = card.dueDateMillis
                ?: (System.currentTimeMillis() + TimeUnit.HOURS.toMillis(24))
            val endMillis = startMillis + TimeUnit.MINUTES.toMillis(30)
            val description = buildString {
                append(card.subtitle)
                card.amount?.let { append("\nAmount: $it") }
                card.referenceCode?.let { append("\nRef/PNR: $it") }
                append("\nSender: ${card.address}")
            }
            val intent = Intent(Intent.ACTION_INSERT).apply {
                data = CalendarContract.Events.CONTENT_URI
                putExtra(CalendarContract.Events.TITLE, card.title)
                putExtra(CalendarContract.Events.DESCRIPTION, description)
                putExtra(CalendarContract.EXTRA_EVENT_BEGIN_TIME, startMillis)
                putExtra(CalendarContract.EXTRA_EVENT_END_TIME, endMillis)
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(intent)
        }.onFailure {
            Toast.makeText(context, "No calendar app available", Toast.LENGTH_SHORT).show()
        }
    }

    fun openSafeActionUrl(context: Context, rawUrl: String) {
        val safeUrl = sanitizeSafeUrl(rawUrl)
        if (safeUrl == null) {
            Toast.makeText(context, "Blocked unsafe or APK link", Toast.LENGTH_SHORT).show()
            return
        }
        runCatching {
            val intent = Intent(Intent.ACTION_VIEW, Uri.parse(safeUrl)).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(intent)
        }.onFailure {
            Toast.makeText(context, "Could not open link", Toast.LENGTH_SHORT).show()
        }
    }

    fun sanitizeSafeUrl(rawUrl: String?): String? {
        val url = rawUrl?.trim()?.trimEnd('.', ',', ')', ']') ?: return null
        val lower = url.lowercase(Locale.ROOT)
        if (!lower.startsWith("https://") && !lower.startsWith("http://")) return null
        if (BLOCKED_URL_EXTENSIONS.any { lower.contains(it) }) return null
        val uri = runCatching { Uri.parse(url) }.getOrNull() ?: return null
        val host = uri.host?.lowercase(Locale.ROOT) ?: return null
        if (host.isBlank() || !host.contains('.')) return null
        return url
    }

    // ─────────────────────────────────────────────────────────────────────────────
    // RAM-Adaptive AI Multi-Step Chained Pipeline
    // ─────────────────────────────────────────────────────────────────────────────

    private suspend fun enrichOrRunFlowWithAi(
        context: Context,
        profile: DeviceAiProfile,
        fallback: SmartActionCard,
        body: String
    ): SmartActionCard {
        return runCatching {
            if (profile.allowChainedFlows) {
                // Step 1: Classify Intent
                val intentRes = CactusRuntimeBridge.completeText(
                    context = context,
                    modelId = "needle3",
                    systemPrompt = "Classify SMS into one token: BILL_DUE, TRAIN_PNR, FLIGHT_BOOKING, COURIER_DELIVERY, RECHARGE_EXPIRY.",
                    input = body.take(480),
                    maxTokens = 24
                ).getOrNull().orEmpty().trim().uppercase(Locale.ROOT)
                val resolvedType = SmartCardType.entries.firstOrNull { intentRes.contains(it.name) }
                    ?: fallback.type

                // Step 2: Structured JSON Field Extraction
                val extractRes = CactusRuntimeBridge.completeText(
                    context = context,
                    modelId = "needle3",
                    systemPrompt = "Extract SMS action fields as strict JSON {\"title\":\"short title\",\"subtitle\":\"key detail\",\"amount\":\"optional\",\"referenceCode\":\"optional\",\"actionUrl\":\"optional\"}.",
                    input = body.take(640),
                    maxTokens = 160
                ).getOrNull().orEmpty()

                // Step 3: Build merged SmartActionCard
                mergeAiJsonIntoCard(fallback.copy(type = resolvedType), extractRes)
            } else {
                // MID_8GB single-pass structured extraction
                val extractRes = CactusRuntimeBridge.completeText(
                    context = context,
                    modelId = "needle3",
                    systemPrompt = "Extract SMS action fields as JSON {\"title\":\"...\",\"subtitle\":\"...\",\"amount\":\"...\",\"referenceCode\":\"...\"}.",
                    input = body.take(520),
                    maxTokens = 128
                ).getOrNull().orEmpty()
                mergeAiJsonIntoCard(fallback, extractRes)
            }
        }.getOrDefault(fallback)
    }

    private fun mergeAiJsonIntoCard(base: SmartActionCard, rawAi: String): SmartActionCard {
        val start = rawAi.indexOf('{')
        val end = rawAi.lastIndexOf('}')
        if (start < 0 || end <= start) return base
        val obj = runCatching { JSONObject(rawAi.substring(start, end + 1)) }.getOrNull() ?: return base
        val aiTitle = obj.optString("title", "").trim().take(48).takeIf { it.isNotBlank() }
        val aiSub = obj.optString("subtitle", "").trim().take(96).takeIf { it.isNotBlank() }
        val aiAmt = obj.optString("amount", "").trim().take(24).takeIf { it.isNotBlank() }
        val aiRef = obj.optString("referenceCode", "").trim().take(24).takeIf { it.isNotBlank() }
        val aiUrl = sanitizeSafeUrl(obj.optString("actionUrl", ""))
        return base.copy(
            title = aiTitle ?: base.title,
            subtitle = aiSub ?: base.subtitle,
            amount = aiAmt ?: base.amount,
            referenceCode = aiRef ?: base.referenceCode,
            actionUrl = aiUrl ?: base.actionUrl,
            generatedByAi = true
        )
    }

    // ─────────────────────────────────────────────────────────────────────────────
    // Deterministic <5ms Zero-RAM Regex Extractors
    // ─────────────────────────────────────────────────────────────────────────────

    internal fun extractDeterministicCard(
        cardId: String,
        threadId: Long,
        address: String,
        body: String,
        timestamp: Long,
        senderName: String? = null
    ): SmartActionCard? {
        val cleanBody = body.replace(Regex("\\s+"), " ").trim()
        if (cleanBody.length < 12) return null

        val amount = AMOUNT_REGEX.find(cleanBody)?.value?.trim()
        val dueMillis = parseDueDateMillis(cleanBody)
        val safeUrl = URL_REGEX.findAll(cleanBody).firstNotNullOfOrNull { sanitizeSafeUrl(it.value) }
        val senderLabel = senderName?.takeIf { it.isNotBlank() } ?: address.ifBlank { "SMS" }

        // 1. Train PNR (IRCTC)
        val pnrMatch = PNR_TRAIN_REGEX.find(cleanBody)
        if (pnrMatch != null) {
            val pnr = pnrMatch.groupValues[1]
            val trainNo = TRAIN_NO_REGEX.find(cleanBody)?.groupValues?.getOrNull(1)
            val subtitle = buildString {
                append("PNR $pnr")
                trainNo?.let { append(" · Train $it") }
                dueMillis?.let { append(" · ${formatShortDate(it)}") }
            }
            return SmartActionCard(
                id = cardId,
                type = SmartCardType.TRAIN_PNR,
                threadId = threadId,
                address = address,
                title = trainNo?.let { "Train $it Journey" } ?: "Train Journey • $senderLabel",
                subtitle = subtitle,
                amount = amount,
                dueDateMillis = dueMillis,
                referenceCode = pnr,
                actionUrl = safeUrl,
                createdAt = timestamp
            )
        }

        // 2. Flight Booking
        val flightMatch = FLIGHT_CODE_REGEX.find(cleanBody)
        if (flightMatch != null && (cleanBody.contains("flight", ignoreCase = true) ||
                cleanBody.contains("boarding", ignoreCase = true) ||
                cleanBody.contains("pnr", ignoreCase = true) ||
                ROUTE_REGEX.containsMatchIn(cleanBody))
        ) {
            val flightCode = "${flightMatch.groupValues[1]}-${flightMatch.groupValues[2]}"
            val flightPnr = FLIGHT_PNR_REGEX.find(cleanBody)?.groupValues?.getOrNull(1)
            val route = ROUTE_REGEX.find(cleanBody)?.let { "${it.groupValues[1]} → ${it.groupValues[2]}" }
            val subtitle = listOfNotNull(flightPnr?.let { "Ref $it" }, route, dueMillis?.let { formatShortDate(it) })
                .joinToString(" · ")
                .ifBlank { "Flight $flightCode" }
            return SmartActionCard(
                id = cardId,
                type = SmartCardType.FLIGHT_BOOKING,
                threadId = threadId,
                address = address,
                title = "Flight $flightCode",
                subtitle = subtitle,
                amount = amount,
                dueDateMillis = dueMillis,
                referenceCode = flightPnr ?: flightCode,
                actionUrl = safeUrl,
                createdAt = timestamp
            )
        }

        // 3. Courier Tracking / Delivery
        val awbMatch = COURIER_AWB_REGEX.find(cleanBody)
        val courierBrand = COURIER_BRAND_REGEX.find(cleanBody)?.groupValues?.getOrNull(1)
        val isCourierCue = courierBrand != null && (
            awbMatch != null ||
                cleanBody.contains("out for delivery", ignoreCase = true) ||
                cleanBody.contains("dispatched", ignoreCase = true) ||
                cleanBody.contains("arriving", ignoreCase = true) ||
                cleanBody.contains("track", ignoreCase = true)
            )
        if (awbMatch != null || isCourierCue) {
            val code = awbMatch?.groupValues?.getOrNull(1)
            val carrier = courierBrand?.replaceFirstChar { it.uppercaseChar() } ?: senderLabel
            val subtitle = buildString {
                if (cleanBody.contains("out for delivery", ignoreCase = true)) append("Out for delivery")
                else if (cleanBody.contains("dispatched", ignoreCase = true)) append("Dispatched")
                else append("Shipment update")
                code?.let { append(" · #$it") }
            }
            return SmartActionCard(
                id = cardId,
                type = SmartCardType.COURIER_DELIVERY,
                threadId = threadId,
                address = address,
                title = "$carrier Delivery",
                subtitle = subtitle,
                amount = null,
                dueDateMillis = dueMillis,
                referenceCode = code,
                actionUrl = safeUrl,
                createdAt = timestamp
            )
        }

        val isRechargePending = RECHARGE_PENDING_REGEX.containsMatchIn(cleanBody)

        // 4. Recharge Pending / Disconnected Alert (check BEFORE Recharge Offer so empty-amount notices aren't mislabeled!)
        if (isRechargePending) {
            val phoneHint = MOBILE_OR_MASKED_REGEX.find(cleanBody)?.groupValues?.getOrNull(1)
            val subtitle = buildString {
                append("Services paused • Recharge needed")
                phoneHint?.let { append(" • $it") }
            }
            return SmartActionCard(
                id = cardId,
                type = SmartCardType.RECHARGE_PENDING,
                threadId = threadId,
                address = address,
                title = "$senderLabel Recharge Pending",
                subtitle = subtitle,
                amount = null,
                dueDateMillis = null,
                referenceCode = phoneHint,
                actionUrl = safeUrl,
                createdAt = timestamp
            )
        }

        val isPromoSender = address.trim().endsWith("-P", ignoreCase = true)
        val hasPromoOfferPhrase = PROMO_OFFER_PHRASE_REGEX.containsMatchIn(cleanBody) ||
            (cleanBody.contains("offer", ignoreCase = true) && cleanBody.contains("recharge", ignoreCase = true))
        val isPromoOffer = !isRechargePending && (isPromoSender || hasPromoOfferPhrase)

        // 5. Promotional Recharge Offer (never misclassified as Plan Expiry or Recharge Pending!)
        if (isPromoOffer && (amount != null || cleanBody.contains("offer", ignoreCase = true))) {
            val normalizedAmt = amount?.replace("Rs.", "₹")?.replace("Rs", "₹")?.replace("INR", "₹")?.replace(" ", "")
            val validity = PLAN_VALIDITY_REGEX.find(cleanBody)?.groupValues?.getOrNull(1)
            val benefits = PLAN_BENEFIT_REGEX.findAll(cleanBody).map { it.value.trim() }.distinct().take(2).joinToString(", ")
            val detailParts = listOfNotNull(
                normalizedAmt?.let { "Latest Offer: $it" } ?: "Latest Offer",
                validity,
                benefits.takeIf { it.isNotBlank() }?.let { "($it)" }
            )
            return SmartActionCard(
                id = cardId,
                type = SmartCardType.RECHARGE_OFFER,
                threadId = threadId,
                address = address,
                title = "$senderLabel Recharge Offer",
                subtitle = detailParts.joinToString(" • "),
                amount = normalizedAmt ?: amount,
                dueDateMillis = null,
                referenceCode = null,
                actionUrl = safeUrl,
                createdAt = timestamp
            )
        }

        // 5. Bill Due Date (Transactional Credit Card / Utility / EMI only)
        if (!isPromoSender && BILL_DUE_KEYWORD_REGEX.containsMatchIn(cleanBody) && (amount != null || dueMillis != null)) {
            val dueText = dueMillis?.let { "Due ${formatShortDate(it)}" } ?: "Payment due"
            val subtitle = listOfNotNull(amount, dueText).joinToString(" · ")
            return SmartActionCard(
                id = cardId,
                type = SmartCardType.BILL_DUE,
                threadId = threadId,
                address = address,
                title = "$senderLabel Bill Due",
                subtitle = subtitle,
                amount = amount,
                dueDateMillis = dueMillis,
                referenceCode = null,
                actionUrl = safeUrl,
                createdAt = timestamp
            )
        }

        // 6. Mobile / DTH Plan Recharge Expiry (Transactional -S/-T or explicit expiry without promo blast phrasing)
        if (!isPromoOffer && RECHARGE_EXPIRY_REGEX.containsMatchIn(cleanBody)) {
            val expText = dueMillis?.let { "Expires ${formatShortDate(it)}" } ?: "Plan expiring soon"
            val subtitle = listOfNotNull(amount, expText).joinToString(" · ")
            return SmartActionCard(
                id = cardId,
                type = SmartCardType.RECHARGE_EXPIRY,
                threadId = threadId,
                address = address,
                title = "$senderLabel Plan Expiry",
                subtitle = subtitle,
                amount = amount,
                dueDateMillis = dueMillis,
                referenceCode = null,
                actionUrl = safeUrl,
                createdAt = timestamp
            )
        }

        return null
    }

    private fun parseDueDateMillis(body: String): Long? {
        DATE_TEXT_MONTH_REGEX.find(body)?.let { match ->
            val day = match.groupValues[1].toIntOrNull() ?: return@let null
            val monStr = match.groupValues[2].take(3).lowercase(Locale.ROOT)
            val yearRaw = match.groupValues[3].toIntOrNull()
            val month = when (monStr) {
                "jan" -> Calendar.JANUARY
                "feb" -> Calendar.FEBRUARY
                "mar" -> Calendar.MARCH
                "apr" -> Calendar.APRIL
                "may" -> Calendar.MAY
                "jun" -> Calendar.JUNE
                "jul" -> Calendar.JULY
                "aug" -> Calendar.AUGUST
                "sep" -> Calendar.SEPTEMBER
                "oct" -> Calendar.OCTOBER
                "nov" -> Calendar.NOVEMBER
                "dec" -> Calendar.DECEMBER
                else -> return@let null
            }
            val nowCal = Calendar.getInstance()
            val year = when {
                yearRaw == null -> nowCal.get(Calendar.YEAR)
                yearRaw < 100 -> 2000 + yearRaw
                else -> yearRaw
            }
            if (day in 1..31) {
                return Calendar.getInstance().apply {
                    set(Calendar.YEAR, year)
                    set(Calendar.MONTH, month)
                    set(Calendar.DAY_OF_MONTH, day)
                    set(Calendar.HOUR_OF_DAY, 10)
                    set(Calendar.MINUTE, 0)
                    set(Calendar.SECOND, 0)
                    set(Calendar.MILLISECOND, 0)
                }.timeInMillis
            }
        }

        DATE_SLASH_REGEX.find(body)?.let { match ->
            val d = match.groupValues[1].toIntOrNull() ?: return@let null
            val m = match.groupValues[2].toIntOrNull() ?: return@let null
            val yRaw = match.groupValues[3].toIntOrNull() ?: return@let null
            val y = if (yRaw < 100) 2000 + yRaw else yRaw
            if (d in 1..31 && m in 1..12) {
                return Calendar.getInstance().apply {
                    set(Calendar.YEAR, y)
                    set(Calendar.MONTH, m - 1)
                    set(Calendar.DAY_OF_MONTH, d)
                    set(Calendar.HOUR_OF_DAY, 10)
                    set(Calendar.MINUTE, 0)
                    set(Calendar.SECOND, 0)
                    set(Calendar.MILLISECOND, 0)
                }.timeInMillis
            }
        }
        return null
    }

    private fun formatShortDate(millis: Long): String =
        SimpleDateFormat("dd MMM", Locale.getDefault()).format(millis)

    private fun buildCardId(threadId: Long, address: String, body: String): String =
        "${threadId}_${address.hashCode()}_${body.take(120).hashCode()}"

    private fun isChargingOrInteractiveIdle(context: Context): Boolean {
        val pm = runCatching { context.getSystemService(Context.POWER_SERVICE) as? PowerManager }.getOrNull()
        if (pm?.isPowerSaveMode == true) return false
        val battery = runCatching {
            context.registerReceiver(null, IntentFilter(Intent.ACTION_BATTERY_CHANGED))
        }.getOrNull() ?: return true
        val status = battery.getIntExtra(BatteryManager.EXTRA_STATUS, -1)
        val isCharging = status == BatteryManager.BATTERY_STATUS_CHARGING ||
            status == BatteryManager.BATTERY_STATUS_FULL
        val level = battery.getIntExtra(BatteryManager.EXTRA_LEVEL, -1)
        val scale = battery.getIntExtra(BatteryManager.EXTRA_SCALE, -1)
        val pct = if (level >= 0 && scale > 0) (level * 100) / scale else 50
        return isCharging || pct >= 35
    }

    // ─────────────────────────────────────────────────────────────────────────────
    // Thread-Safe JSON Disk Cache (context.filesDir/smart_sms_cards.json)
    // ─────────────────────────────────────────────────────────────────────────────

    private fun ensureLoadedLocked(context: Context) {
        if (loadedFromDisk) return
        runCatching {
            val file = File(context.filesDir, CACHE_FILE)
            if (file.exists()) {
                val arr = JSONArray(file.readText(Charsets.UTF_8))
                cachedCards.clear()
                for (i in 0 until arr.length()) {
                    val obj = arr.optJSONObject(i) ?: continue
                    SmartActionCard.fromJson(obj)?.let { cachedCards.add(it) }
                }
            }
        }
        loadedFromDisk = true
    }

    private fun upsertCardsLocked(context: Context, additions: List<SmartActionCard>) {
        for (card in additions) {
            val byIdIdx = cachedCards.indexOfFirst { it.id == card.id }
            if (byIdIdx >= 0) {
                if (!cachedCards[byIdIdx].dismissed) {
                    cachedCards[byIdIdx] = card
                }
                continue
            }
            // Supersede any older non-dismissed card for the same thread so latest message wins
            val sameThreadIdx = cachedCards.indexOfFirst {
                it.threadId == card.threadId && card.threadId > 0L && !it.dismissed
            }
            if (sameThreadIdx >= 0) {
                if (card.createdAt >= cachedCards[sameThreadIdx].createdAt) {
                    cachedCards[sameThreadIdx] = card
                }
            } else {
                cachedCards.add(card)
            }
        }
        pruneAndPublishLocked(context)
    }

    private fun pruneAndPublishLocked(context: Context) {
        val now = System.currentTimeMillis()
        val pruned = cachedCards
            .filter { card ->
                val due = card.dueDateMillis
                val notExpired = if (due != null) {
                    now - due <= EXPIRY_GRACE_MS
                } else {
                    now - card.createdAt <= MAX_CARD_AGE_MS
                }
                notExpired
            }
            .sortedWith(
                compareBy<SmartActionCard> { it.dismissed }
                    .thenByDescending { it.createdAt }
            )
            .take(MAX_CARDS)

        cachedCards.clear()
        cachedCards.addAll(pruned)

        runCatching {
            val file = File(context.filesDir, CACHE_FILE)
            val arr = JSONArray()
            cachedCards.forEach { arr.put(it.toJson()) }
            file.writeText(arr.toString(), Charsets.UTF_8)
        }

        _activeCards.value = cachedCards.filter { !it.dismissed }
    }
}
