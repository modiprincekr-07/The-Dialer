package com.modiprincekr.thedialer.ai

import android.content.Context
import com.modiprincekr.thedialer.controller.util.FinanceSmsParser
import com.modiprincekr.thedialer.controller.util.GlobalSpamEngine
import com.modiprincekr.thedialer.modal.data.FinanceTransaction
import com.modiprincekr.thedialer.modal.data.SmsMessage
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.util.Locale
import java.util.concurrent.ConcurrentHashMap

data class PhishingWarning(
    val reason: String,
    val badgeLabel: String = "Suspected Scam / Phishing"
)

data class ThreadSummaryResult(
    val bullets: List<String>,
    val usedAi: Boolean
)

data class QuickReplyResult(
    val suggestions: List<String>,
    val usedAi: Boolean
)

/**
 * Phase 3 Hybrid Tier-0 Regex + Tier-1 Cactus On-Device Intelligence Processor for Smart SMS:
 * - Two-stage Finance Passbook extraction & spend categorization
 * - DLT header & promotional SMS classification (`-P` vs `-S`/`-T`/`-G`)
 * - 4–8 digit OTP extraction for 1-Tap Notification Copy
 * - Privacy-first SMS Scam & Phishing Guard combining GlobalSpamEngine + lure heuristics
 */
object SmartSmsAiProcessor {

    private const val FINANCE_CACHE_FILE = "finance_ai_enrichment_v1.json"
    private val aiScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    // In-memory cache keyed by "${smsId ?: timestamp}_${body.hashCode()}"
    private val txCache = ConcurrentHashMap<String, FinanceTransaction>()
    @Volatile
    private var cacheLoaded = false
    private val cacheLock = Any()

    // OTP extraction patterns
    private val OTP_KEYWORD_REGEX = Regex(
        """\b(otp|one[- ]time\s*(?:password|passcode|pin|code)|verification\s*code|auth(?:entication)?\s*code|security\s*code|login\s*code|passcode|\bpin\b)\b""",
        RegexOption.IGNORE_CASE
    )
    private val OTP_DIRECT_CODE_REGEX = Regex(
        """(?:otp|code|pin|passcode)\s*(?:is|:|=|-)?\s*(\d{4,8})\b""",
        RegexOption.IGNORE_CASE
    )
    private val OTP_LEADING_CODE_REGEX = Regex(
        """\b(\d{4,8})\s+is\s+your\b""",
        RegexOption.IGNORE_CASE
    )
    private val OTP_FALLBACK_DIGITS_REGEX = Regex("""(?<!\d)(\d{4,8})(?!\d)""")

    // DLT & Promotional detection patterns
    private val DLT_PROMO_SUFFIX_REGEX = Regex("""^[A-Z]{2}-[A-Z0-9]{3,12}-P$""", RegexOption.IGNORE_CASE)
    private val DLT_TRANSACTIONAL_SUFFIX_REGEX = Regex("""^[A-Z]{2}-[A-Z0-9]{3,12}-[STG]$""", RegexOption.IGNORE_CASE)
    private val PROMO_KEYWORD_REGEX = Regex(
        """\b(\d{1,3}\s*%\s*off|flat\s+\d+%?\s*off|cashback\s*(?:up\s*to|offer)|recharge\s+offer|coupon(?:\s+code)?|promo(?:\s*code)?|pre[- ]approved\s+loan|exclusive\s+(?:deal|offer)|limited\s+period\s+offer|shop\s+now|claim\s+now|win\s+(?:up\s*to|a|free|prizes?)|special\s+discount|sale\s+(?:is\s+)?live)\b""",
        RegexOption.IGNORE_CASE
    )

    // Phishing / Scam lure heuristics
    private val SUSPICIOUS_APK_REGEX = Regex(
        """(\.apk\b|download\s+(?:this\s+)?(?:app|file).*\.apk|install\s+.*\.apk)""",
        RegexOption.IGNORE_CASE
    )
    private val FAKE_KYC_REGEX = Regex(
        """\b(?:kyc|pan\s*card|aadhaar|bank\s*a/?c|account|sim\s*card|electricity|power\s*bill|meter)\b.{0,80}\b(?:suspend(?:ed)?|block(?:ed)?|deactivat(?:ed?|ion)|expir(?:e|ed|ing)|disconnect(?:ed)?|update\s+(?:now|today|immediately))\b""",
        RegexOption.IGNORE_CASE
    )
    private val LOTTERY_LOAN_LINK_REGEX = Regex(
        """\b(?:won\s+(?:lottery|rs|inr|\$|cash)|lottery\s+winner|kbc|lucky\s+draw|instant\s+loan|zero\s+cibil|claim\s+your\s+(?:reward|prize|refund))\b""",
        RegexOption.IGNORE_CASE
    )
    private val URL_REGEX = Regex("""https?://\S+|(?:bit\.ly|tinyurl\.com|cutt\.ly|rb\.gy|shorturl\.at)/\S+""", RegexOption.IGNORE_CASE)

    // Tier-1 Finance fallback trigger check
    private val FINANCIAL_HINT_REGEX = Regex(
        """\b(?:debited|credited|withdrawn|spent|paid|received|txn|transaction|upi|a/c|acct|account|avl\s*bal|rs\.?|inr|₹|\$)\b""",
        RegexOption.IGNORE_CASE
    )

    /**
     * Synchronous fast Tier-0 + cached Tier-1 parsing used on Ledger refresh.
     * Never blocks the caller for native inference; queues background Cactus enrichment if eligible.
     */
    fun parseFinancialSms(
        context: Context,
        sender: String,
        body: String,
        timestamp: Long = System.currentTimeMillis(),
        smsId: Long? = null
    ): FinanceTransaction? {
        if (body.isBlank()) return null
        ensureCacheLoaded(context)

        // Stage 1: Tier-0 deterministic regex always runs first
        val tier0 = FinanceSmsParser.parse(body, sender, timestamp, smsId)
        val cacheKey = cacheKey(smsId, timestamp, body)

        if (tier0 != null) {
            val cached = txCache[cacheKey]
            val category = cached?.spendCategory?.takeIf { it.isNotBlank() }
                ?: inferSpendCategory(tier0.merchantOrNote, body, tier0.isDebit)
            val enriched = tier0.copy(
                merchantOrNote = cached?.merchantOrNote?.takeIf { it.isNotBlank() } ?: tier0.merchantOrNote,
                spendCategory = category
            )
            // Optionally enrich vague merchant/category with Cactus in background
            if ((enriched.merchantOrNote.isBlank() || category == "Other") &&
                shouldTryTier1Cactus(context)
            ) {
                enqueueTier1Enrichment(context, cacheKey, sender, body, timestamp, smsId, enriched)
            }
            return enriched
        }

        // Stage 2: Check cached Tier-1 result first
        txCache[cacheKey]?.let { return it }

        // If message looks potentially financial & wasn't matched by regex (regional/non-standard),
        // queue asynchronous Cactus tiny extraction cleanly for next refresh
        if (FINANCIAL_HINT_REGEX.containsMatchIn(body) &&
            extractOtpCode(body) == null &&
            shouldTryTier1Cactus(context)
        ) {
            enqueueTier1Enrichment(context, cacheKey, sender, body, timestamp, smsId, null)
        }
        return null
    }

    /**
     * Explicit suspend two-stage pipeline (Tier-0 Regex -> Tier-1 Cactus Tiny Extraction).
     * Guarantees existing regex transactions and failures never drop data.
     */
    suspend fun parseFinancialSmsSuspend(
        context: Context,
        sender: String,
        body: String,
        timestamp: Long = System.currentTimeMillis(),
        smsId: Long? = null
    ): FinanceTransaction? {
        if (body.isBlank()) return null
        ensureCacheLoaded(context)

        val tier0 = FinanceSmsParser.parse(body, sender, timestamp, smsId)
        val cacheKey = cacheKey(smsId, timestamp, body)

        if (tier0 != null) {
            val quickCat = inferSpendCategory(tier0.merchantOrNote, body, tier0.isDebit)
            if (tier0.merchantOrNote.isNotBlank() && quickCat != "Other") {
                return tier0.copy(spendCategory = quickCat)
            }
            val aiResult = runTier1Extraction(context, sender, body, timestamp, smsId, tier0)
            val finalTx = aiResult ?: tier0.copy(spendCategory = quickCat)
            saveCacheEntry(context, cacheKey, finalTx)
            return finalTx
        }

        if (!FINANCIAL_HINT_REGEX.containsMatchIn(body) || extractOtpCode(body) != null) {
            return null
        }

        txCache[cacheKey]?.let { return it }
        val extracted = runTier1Extraction(context, sender, body, timestamp, smsId, null)
        if (extracted != null) {
            saveCacheEntry(context, cacheKey, extracted)
        }
        return extracted
    }

    private fun shouldTryTier1Cactus(context: Context): Boolean {
        if (!CactusRuntimeBridge.isNativeAvailable) return false
        if (!CactusRuntimeBridge.isModelDownloaded(context, "needle3")) return false
        return DeviceCapabilityDetector.canRunAiInference(context)
    }

    private fun enqueueTier1Enrichment(
        context: Context,
        cacheKey: String,
        sender: String,
        body: String,
        timestamp: Long,
        smsId: Long?,
        existingTier0: FinanceTransaction?
    ) {
        if (txCache.containsKey(cacheKey)) return
        aiScope.launch {
            runCatching {
                val tx = runTier1Extraction(context, sender, body, timestamp, smsId, existingTier0)
                if (tx != null) {
                    saveCacheEntry(context, cacheKey, tx)
                }
            }
        }
    }

    private suspend fun runTier1Extraction(
        context: Context,
        sender: String,
        body: String,
        timestamp: Long,
        smsId: Long?,
        existingTier0: FinanceTransaction?
    ): FinanceTransaction? {
        if (!shouldTryTier1Cactus(context)) return null

        val prompt = buildString {
            append("Extract transaction fields from this SMS as compact JSON only: ")
            append("{\"type\":\"DEBIT|CREDIT\",\"amount\":0.0,\"merchant\":\"name\",\"category\":\"Food|Bills|Recharge|Shopping|Transfer|Other\"}. ")
            append("Sender: ").append(sender).append('\n')
            append("SMS: ").append(body)
        }

        val response = CactusRuntimeBridge.completeText(
            context = context,
            modelId = "needle3",
            systemPrompt = "You extract bank/UPI transaction JSON with keys type, amount, merchant, category. Output valid JSON only.",
            input = prompt,
            maxTokens = 96
        ).getOrNull() ?: return null

        val parsedJson = extractJsonObject(response) ?: return null
        val typeStr = parsedJson.optString("type", "").uppercase(Locale.ROOT)
        val parsedAmount = parsedJson.optDouble("amount", 0.0)
        val parsedMerchant = parsedJson.optString("merchant", "").trim().take(28)
        val parsedCategory = normalizeSpendCategory(parsedJson.optString("category", ""))

        if (existingTier0 != null) {
            return existingTier0.copy(
                merchantOrNote = existingTier0.merchantOrNote.ifBlank { parsedMerchant },
                spendCategory = if (parsedCategory != "Other") parsedCategory
                else inferSpendCategory(parsedMerchant, body, existingTier0.isDebit)
            )
        }

        if (parsedAmount <= 0.0) return null
        if (typeStr != "DEBIT" && typeStr != "CREDIT") return null

        val isDebit = typeStr == "DEBIT"
        val id = if (smsId != null) "sms_$smsId" else "tx_ai_${timestamp}_${(parsedAmount * 100).toLong()}"
        val accountLabel = sender.trim().take(18).ifBlank { "Bank A/c" }

        return FinanceTransaction(
            id = id,
            timestamp = timestamp,
            amount = parsedAmount,
            isDebit = isDebit,
            currency = detectCurrency(body),
            accountLabel = accountLabel,
            merchantOrNote = parsedMerchant,
            smsId = smsId,
            isManualCash = false,
            spendCategory = parsedCategory
        )
    }

    fun inferSpendCategory(merchantOrNote: String, body: String, isDebit: Boolean): String {
        val text = "$merchantOrNote $body".lowercase(Locale.ROOT)
        return when {
            !isDebit && (text.contains("salary") || text.contains("refund") || text.contains("cashback")) -> "Transfer"
            text.contains("swiggy") || text.contains("zomato") || text.contains("dominos") ||
                text.contains("pizza") || text.contains("cafe") || text.contains("restaurant") ||
                text.contains("starbucks") || text.contains("food") || text.contains("blinkit") ||
                text.contains("zepto") || text.contains("bigbasket") -> "Food"
            text.contains("electricity") || text.contains("water bill") || text.contains("gas bill") ||
                text.contains("broadband") || text.contains("wifi") || text.contains("postpaid") ||
                text.contains("bescom") || text.contains("tata power") || text.contains("rent") ||
                text.contains("emi") || text.contains("bill") -> "Bills"
            text.contains("jio") || text.contains("airtel") || text.contains("vi ") ||
                text.contains("vodafone") || text.contains("bsnl") || text.contains("dth") ||
                text.contains("fastag") || text.contains("recharge") || text.contains("prepaid") -> "Recharge"
            text.contains("amazon") || text.contains("flipkart") || text.contains("myntra") ||
                text.contains("ajio") || text.contains("nykaa") || text.contains("store") ||
                text.contains("mart") || text.contains("mall") || text.contains("shopping") -> "Shopping"
            text.contains("upi") || text.contains("imps") || text.contains("neft") ||
                text.contains("rtgs") || text.contains("transfer") || text.contains("paid to") ||
                text.contains("sent to") -> "Transfer"
            else -> "Other"
        }
    }

    private fun normalizeSpendCategory(raw: String): String = when (raw.trim().lowercase(Locale.ROOT)) {
        "food", "dining", "groceries" -> "Food"
        "bills", "utilities", "bill" -> "Bills"
        "recharge", "telecom", "mobile" -> "Recharge"
        "shopping", "retail", "ecommerce" -> "Shopping"
        "transfer", "upi", "p2p" -> "Transfer"
        else -> "Other"
    }

    private fun detectCurrency(body: String): String {
        val lower = body.lowercase(Locale.ROOT)
        return when {
            lower.contains("₹") || lower.contains("rs") || lower.contains("inr") -> "INR"
            lower.contains("$") || lower.contains("usd") -> "USD"
            lower.contains("€") || lower.contains("eur") -> "EUR"
            lower.contains("£") || lower.contains("gbp") -> "GBP"
            else -> "INR"
        }
    }

    private fun extractJsonObject(raw: String): JSONObject? {
        val start = raw.indexOf('{')
        val end = raw.lastIndexOf('}')
        if (start < 0 || end <= start) return null
        return runCatching { JSONObject(raw.substring(start, end + 1)) }.getOrNull()
    }

    /**
     * Classifies promotional SMS via DLT headers (`*-P` vs `*-S`/`-T`/`-G`) and marketing signals.
     * Never classifies real OTPs or bank debit/credit alerts as Promotional.
     */
    fun isPromotionalSms(sender: String, body: String): Boolean {
        val cleanSender = sender.trim()
        val cleanBody = body.trim()
        if (cleanBody.isEmpty()) return false

        // Explicit DLT promotional header suffix (e.g. AD-MYNTRA-P, VM-SWIGGY-P)
        if (DLT_PROMO_SUFFIX_REGEX.matches(cleanSender)) {
            return true
        }

        // Strict safeguard: genuine transactional OTPs & debits/credits stay in their primary tabs
        if (extractOtpCode(cleanBody) != null) return false
        if (FinanceSmsParser.isFinancialSms(cleanBody, cleanSender)) return false

        // Transactional / Service / Govt DLT senders (`-S`, `-T`, `-G`) require stronger marketing match
        val isKeywordPromo = PROMO_KEYWORD_REGEX.containsMatchIn(cleanBody)
        if (DLT_TRANSACTIONAL_SUFFIX_REGEX.matches(cleanSender)) {
            return isKeywordPromo && !cleanBody.contains("debited", ignoreCase = true) && !cleanBody.contains("credited", ignoreCase = true)
        }

        return isKeywordPromo
    }

    /**
     * Extracts a 4–8 digit verification OTP code from an incoming SMS if present.
     */
    fun extractOtpCode(body: String): String? {
        if (body.isBlank() || !OTP_KEYWORD_REGEX.containsMatchIn(body)) return null

        OTP_DIRECT_CODE_REGEX.find(body)?.groupValues?.getOrNull(1)?.let { code ->
            if (isPlausibleOtp(code)) return code
        }
        OTP_LEADING_CODE_REGEX.find(body)?.groupValues?.getOrNull(1)?.let { code ->
            if (isPlausibleOtp(code)) return code
        }
        val candidates = OTP_FALLBACK_DIGITS_REGEX.findAll(body)
            .map { it.groupValues[1] }
            .filter { isPlausibleOtp(it) }
            .toList()
        return candidates.firstOrNull()
    }

    private fun isPlausibleOtp(code: String): Boolean {
        if (code.length !in 4..8) return false
        // Avoid treating calendar years like 2025/2026 as OTP unless 6 digits etc.
        if (code.length == 4 && (code == "2024" || code == "2025" || code == "2026" || code == "2027")) {
            return false
        }
        return true
    }

    /**
     * Evaluates unknown SMS messages for Phishing / Scam indicators or GlobalSpamEngine matches.
     */
    fun evaluateSmsPhishing(
        context: Context,
        sender: String,
        body: String,
        isSavedContact: Boolean
    ): PhishingWarning? {
        if (isSavedContact || body.isBlank()) return null

        val cleanBody = body.trim()
        val hasUrl = URL_REGEX.containsMatchIn(cleanBody)

        if (SUSPICIOUS_APK_REGEX.containsMatchIn(cleanBody)) {
            return PhishingWarning(reason = "Suspicious .apk download lure")
        }
        if (FAKE_KYC_REGEX.containsMatchIn(cleanBody) && (hasUrl || cleanBody.contains("call", ignoreCase = true))) {
            return PhishingWarning(reason = "Fake KYC / account suspension lure")
        }
        if (LOTTERY_LOAN_LINK_REGEX.containsMatchIn(cleanBody) && hasUrl) {
            return PhishingWarning(reason = "Lottery / instant loan link scam")
        }

        if (sender.isNotBlank()) {
            val spamEval = runCatching {
                GlobalSpamEngine.evaluate(context, sender, isSavedContactOverride = false)
            }.getOrNull()
            if (spamEval != null && spamEval.isSpam) {
                return PhishingWarning(
                    reason = spamEval.reasonLabel,
                    badgeLabel = "Suspected Scam / Spam • ${spamEval.reasonLabel}"
                )
            }
        }

        return null
    }

    private fun cacheKey(smsId: Long?, timestamp: Long, body: String): String =
        "${smsId ?: timestamp}_${body.hashCode()}"

    private fun ensureCacheLoaded(context: Context) {
        if (cacheLoaded) return
        synchronized(cacheLock) {
            if (cacheLoaded) return
            runCatching {
                val file = File(context.applicationContext.filesDir, FINANCE_CACHE_FILE)
                if (file.exists()) {
                    val json = JSONObject(file.readText(Charsets.UTF_8))
                    val keys = json.keys()
                    while (keys.hasNext()) {
                        val k = keys.next()
                        val obj = json.optJSONObject(k) ?: continue
                        val tx = FinanceTransaction.fromJson(obj) ?: continue
                        txCache[k] = tx
                    }
                }
            }
            cacheLoaded = true
        }
    }

    private fun saveCacheEntry(context: Context, key: String, tx: FinanceTransaction) {
        txCache[key] = tx
        synchronized(cacheLock) {
            runCatching {
                val file = File(context.applicationContext.filesDir, FINANCE_CACHE_FILE)
                val json = if (file.exists()) {
                    runCatching { JSONObject(file.readText(Charsets.UTF_8)) }.getOrElse { JSONObject() }
                } else {
                    JSONObject()
                }
                json.put(key, tx.toJson())
                file.writeText(json.toString(), Charsets.UTF_8)
            }
        }
    }

    /**
     * Ultra-fast (< 300ms) Structured Thread Analyzer + optional warm conversational LLM insight.
     * NEVER runs Needle 3 (tool-call helper) or blocks for 30s on summaries.
     * Always evaluates messages chronologically (`sortedBy { it.date }`) so the latest price/OTP/status wins.
     */
    suspend fun summarizeThread(
        context: Context,
        messages: List<SmsMessage>,
        contactName: String? = null
    ): ThreadSummaryResult = withContext(Dispatchers.IO) {
        if (messages.isEmpty()) {
            return@withContext ThreadSummaryResult(
                bullets = listOf("No messages to summarize in this conversation."),
                usedAi = false
            )
        }

        val sorted = messages.sortedBy { it.date }
        val recent = sorted.takeLast(15)
        val senderAddress = recent.lastOrNull()?.address.orEmpty()
        val senderLabel = contactName?.takeIf { it.isNotBlank() }
            ?: senderAddress.takeIf { it.isNotBlank() }
            ?: "Contact"

        val structuredBullets = buildStructuredThreadSummary(recent, senderAddress, senderLabel)

        // Optionally refine only if a conversational LLM (Qwen/Llama) is ALREADY warm in RAM
        val appCtx = context.applicationContext
        val preferredLlm = OfflineModelManager.resolvePreferredConversationalModel(appCtx)
        val isModelWarm = CactusRuntimeBridge.isNativeAvailable &&
            (CactusRuntimeBridge.loadedCapabilityMask() and CactusNative.TEXT) != 0 &&
            DeviceCapabilityDetector.canRunAiInference(appCtx)

        if (preferredLlm != null && isModelWarm) {
            val transcript = buildConversationTranscript(recent.takeLast(8), senderLabel, maxChars = 1100)
            val llmBullets = withTimeoutOrNull(4_000L) {
                val aiRaw = CactusRuntimeBridge.completeTextWithFile(
                    context = appCtx,
                    modelFile = preferredLlm.second,
                    systemPrompt = "Summarize this SMS thread in 3 concise bullet points capturing latest offer/amount, sender category, and action needed. Plain text bullets only.",
                    input = transcript,
                    maxTokens = 96,
                    releaseAfterReply = OieAiEngine.isAutoFreeRamEnabled(appCtx)
                ).getOrNull().orEmpty()
                parseBulletsOutput(aiRaw)
            }.orEmpty()

            if (llmBullets.isNotEmpty()) {
                return@withContext ThreadSummaryResult(
                    bullets = llmBullets.take(3),
                    usedAi = true
                )
            }
        }

        ThreadSummaryResult(
            bullets = structuredBullets,
            usedAi = false
        )
    }

    /**
     * Generates 3 concise Hinglish / English contextual quick reply chips.
     * Uses downloaded conversational LLM only if warm, with instant Hinglish/English fallback.
     */
    suspend fun generateQuickReplies(
        context: Context,
        messages: List<SmsMessage>
    ): QuickReplyResult = withContext(Dispatchers.IO) {
        if (messages.isEmpty()) {
            return@withContext QuickReplyResult(
                suggestions = listOf("Haan okay", "Abhi call karta hu", "Got it, thanks!"),
                usedAi = false
            )
        }

        val recent = messages.sortedBy { it.date }.takeLast(4)
        QuickReplyResult(
            suggestions = buildHeuristicQuickReplies(recent),
            usedAi = false
        )
    }

    private fun buildConversationTranscript(
        messages: List<SmsMessage>,
        senderLabel: String,
        maxChars: Int
    ): String {
        val sb = StringBuilder()
        for (msg in messages) {
            val body = msg.body.replace(Regex("\\s+"), " ").trim()
            if (body.isBlank()) continue
            val prefix = if (msg.isOutgoing) "Me" else senderLabel
            val line = "$prefix: $body\n"
            if (sb.length + line.length > maxChars) break
            sb.append(line)
        }
        return sb.toString().trim()
    }

    private fun parseBulletsOutput(raw: String): List<String> {
        if (raw.isBlank() || raw.startsWith("!ERR")) return emptyList()
        val jsonBullets = extractJsonObject(raw)?.optJSONArray("bullets")?.let { arr ->
            extractNonBlankJsonStrings(arr)
        }.orEmpty()
        if (jsonBullets.isNotEmpty()) return jsonBullets.take(3)

        return raw.lines()
            .map { it.trim().removePrefix("-").removePrefix("*").removePrefix("•").trim() }
            .filter { it.length in 8..160 && !it.startsWith("{") && !it.startsWith("}") }
            .distinct()
            .take(3)
    }

    private fun parseRepliesOutput(raw: String): List<String> {
        if (raw.isBlank() || raw.startsWith("!ERR")) return emptyList()
        val jsonReplies = extractJsonObject(raw)?.optJSONArray("replies")?.let { arr ->
            extractNonBlankJsonStrings(arr)
        }.orEmpty()
        if (jsonReplies.isNotEmpty()) {
            return jsonReplies.map { it.take(36).trim() }.filter { it.isNotBlank() }.distinct().take(3)
        }

        return raw.lines()
            .map {
                it.trim()
                    .removePrefix("-")
                    .removePrefix("•")
                    .replace(Regex("^\\d+[.)]\\s*"), "")
                    .trim('"', '\'', ' ')
            }
            .filter { it.length in 2..36 && !it.startsWith("{") && !it.startsWith("}") }
            .distinct()
            .take(3)
    }

    private fun extractNonBlankJsonStrings(arr: JSONArray): List<String> {
        val list = ArrayList<String>(arr.length())
        for (i in 0 until arr.length()) {
            val s = arr.optString(i, "").trim()
            if (s.isNotBlank()) list.add(s)
        }
        return list
    }

    private fun buildStructuredThreadSummary(
        recentChronological: List<SmsMessage>,
        senderAddress: String,
        senderLabel: String
    ): List<String> {
        val bullets = ArrayList<String>(4)
        val amountRegex = Regex("""(?:₹|Rs\.?|INR|\$)\s?([\d,]+(?:\.\d{1,2})?)""", RegexOption.IGNORE_CASE)
        val validityRegex = Regex("""\b(\d{1,3}\s*(?:days?|months?|yrs?|years?))\b""", RegexOption.IGNORE_CASE)
        val benefitRegex = Regex(
            """\b(UL\s*5G\s*\+\s*\d+(?:\.\d+)?\s*(?:GB|MB)/day|\d+(?:\.\d+)?\s*(?:GB|MB)/day|unlimited\s*5G|unlimited\s*calls)\b""",
            RegexOption.IGNORE_CASE
        )

        val promoMessages = recentChronological.filter { msg ->
            !msg.isOutgoing && isPromotionalSms(msg.address.ifBlank { senderAddress }, msg.body)
        }
        val latestMsg = recentChronological.last()
        val latestClean = latestMsg.body.replace(Regex("\\s+"), " ").trim()
        val isPromoThread = promoMessages.size >= (recentChronological.size + 1) / 2 ||
            senderAddress.trim().endsWith("-P", ignoreCase = true)
        val hasFinanceAlert = recentChronological.any { msg ->
            !msg.isOutgoing && FinanceSmsParser.parse(msg.body, msg.address, msg.date, msg.id) != null
        }
        val latestOtp = recentChronological.asReversed().firstNotNullOfOrNull { extractOtpCode(it.body) }

        val categoryLabel = when {
            isPromoThread -> "Promotional Ad ($senderLabel)"
            hasFinanceAlert -> "Bank / UPI Alert ($senderLabel)"
            latestOtp != null -> "OTP / Verification ($senderLabel)"
            else -> "Conversation with $senderLabel"
        }

        // Group repeated promotional blasts cleanly using the latest message's values
        if (isPromoThread && promoMessages.isNotEmpty()) {
            val latestPromo = promoMessages.last()
            val promoAmt = amountRegex.find(latestPromo.body)?.value
                ?.replace("Rs.", "₹")?.replace("Rs", "₹")?.replace("INR", "₹")?.replace(" ", "")
            val validity = validityRegex.find(latestPromo.body)?.groupValues?.getOrNull(1)
            val benefits = benefitRegex.findAll(latestPromo.body).map { it.value.trim() }.distinct().take(2).joinToString(", ")

            val groupedCount = promoMessages.size
            val offerDesc = listOfNotNull(promoAmt, validity, benefits.takeIf { it.isNotBlank() }).joinToString(" · ")
            if (groupedCount >= 2 && offerDesc.isNotBlank()) {
                bullets.add("Promotional Ad: $groupedCount repeated $senderLabel offers ($offerDesc)")
            } else {
                bullets.add("$categoryLabel: \"${trimSentence(latestPromo.body, 95)}\"")
            }

            if (offerDesc.isNotBlank()) {
                bullets.add("Latest offer details: $offerDesc")
            }
            bullets.add(
                if (latestPromo.body.contains("ignore", ignoreCase = true)) {
                    "Action: No dues required — ignore if already recharged"
                } else {
                    "Action: Promotional offer only (auto-cleanup ready)"
                }
            )
            return bullets.distinct().take(3)
        }

        // Bank / OTP / Personal Chat structured summary (strictly using chronological latest)
        bullets.add("Type: $categoryLabel (${recentChronological.size} recent msg${if (recentChronological.size == 1) "" else "s"})")

        val latestAmounts = recentChronological.asReversed()
            .mapNotNull { amountRegex.find(it.body)?.value?.trim() }
            .distinct()
            .take(2)
        if (latestOtp != null) {
            bullets.add("Latest OTP / Code: $latestOtp")
        } else if (latestAmounts.isNotEmpty()) {
            bullets.add("Latest amounts mentioned: ${latestAmounts.joinToString(", ")}")
        }

        val timeOrDate = recentChronological.asReversed().firstNotNullOfOrNull { msg ->
            Regex(
                """\b(?:today|tomorrow|tonight|\d{1,2}[:.]\d{2}\s?(?:am|pm)?|\d{1,2}[/-]\d{1,2}(?:[/-]\d{2,4})?)\b""",
                RegexOption.IGNORE_CASE
            ).find(msg.body)?.value
        }
        val latestIncoming = recentChronological.lastOrNull { !it.isOutgoing && it.body.isNotBlank() }
        if (latestIncoming != null) {
            bullets.add("Latest: \"${trimSentence(latestIncoming.body, 92)}\"")
        } else if (latestClean.isNotBlank()) {
            bullets.add("Latest: \"${trimSentence(latestClean, 92)}\"")
        }
        if (bullets.size < 3 && timeOrDate != null) {
            bullets.add("Referenced time/date: $timeOrDate")
        }

        return bullets.distinct().take(3)
    }

    private fun trimSentence(raw: String, maxLen: Int): String {
        val clean = raw.replace(Regex("\\s+"), " ").trim()
        return if (clean.length <= maxLen) clean else clean.take(maxLen - 1).trimEnd() + "…"
    }

    private fun buildHeuristicQuickReplies(recent: List<SmsMessage>): List<String> {
        val lastIncoming = recent.lastOrNull { !it.isOutgoing && it.body.isNotBlank() } ?: recent.last()
        val text = lastIncoming.body.lowercase(Locale.ROOT)
        val hasHinglishCue = Regex("""\b(haan|kya|kab|kahan|kaha|bhai|yaar|kal|abhi|theek|thik|karo|batao|aao|bhej)\b""").containsMatchIn(text)

        return when {
            extractOtpCode(lastIncoming.body) != null ->
                listOf("Received OTP", "Sharing shortly", "Okay thanks")
            text.contains("where") || text.contains("kahan") || text.contains("kaha") || text.contains("reached") ->
                if (hasHinglishCue) listOf("Bas nikal raha hu", "5 min mein pahuncha", "On the way!")
                else listOf("On my way!", "Reaching in 5 mins", "Just left home")
            text.contains("call") || text.contains("baat") || text.contains("ring") ->
                listOf("Abhi call karta hu", "Call me in 5 mins", "Busy right now, text me")
            text.contains("upi") || text.contains("pay") || text.contains("rs") || text.contains("₹") || text.contains("send") || text.contains("bhej") ->
                listOf("Bhej raha hu", "Payment done", "Share UPI ID")
            text.contains("order") || text.contains("deliver") || text.contains("parcel") ->
                listOf("Gate pe rakh do", "Calling you back", "Coming down now")
            text.contains("kab") || text.contains("time") || text.contains("today") || text.contains("kal") || text.contains("tomorrow") || text.contains("meeting") ->
                if (hasHinglishCue) listOf("Haan aaj done", "Kal milte hain", "Time confirm karo")
                else listOf("Works for me", "What time today?", "Let's do tomorrow")
            text.contains("?") ->
                if (hasHinglishCue) listOf("Haan theek hai", "Abhi check karta hu", "Thodi der mein batata hu")
                else listOf("Yes, sounds good", "Checking right now", "Let you know soon")
            text.contains("thank") || text.contains("shukriya") || text.contains("tx") ->
                listOf("You're welcome!", "Koi baat nahi", "Anytime!")
            text.startsWith("hi") || text.startsWith("hello") || text.startsWith("hey") ->
                listOf("Hey! All good?", "Haan bolo", "Busy now, ttyl")
            else ->
                if (hasHinglishCue) listOf("Haan theek hai", "Abhi call karta hu", "Got it!")
                else listOf("Haan okay", "Abhi call karta hu", "Got it, thanks!")
        }
    }
}
