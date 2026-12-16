package com.modiprincekr.thedialer.controller.util

import android.content.Context
import android.net.Uri
import android.provider.ContactsContract
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.net.HttpURLConnection
import java.net.URL
import java.util.Locale
import java.util.UUID
import java.util.concurrent.ConcurrentHashMap

data class SpamEvaluationResult(
    val isSpam: Boolean,
    val shouldBlock: Boolean = false,
    val reasonLabel: String = "",
    val source: String = ""
)

data class CustomBlocklistEntry(
    val id: String,
    val url: String,
    val label: String,
    val entryCount: Int,
    val lastUpdatedMillis: Long
)

/**
 * Thread-safe, privacy-first Global Spam Engine supporting:
 * 1. Contacts whitelist priority (saved contacts are never blocked/flagged)
 * 2. Layer 1 Offline Country Heuristics (SIM/network ISO, Wangiri <3s repeat guard, Foreign Caller guard)
 * 3. Layer 2 Weekly synced GitHub Release DB cached in filesDir
 * 4. Layer 3 Toggleable Country Presets + user-added Custom URL lists (.csv/.txt/.json)
 */
object GlobalSpamEngine {

    private const val COMMUNITY_DB_FILE = "global_spam_db.json"
    private const val CUSTOM_LISTS_DIR = "custom_spam_lists"
    private const val TAGS_CACHE_FILE = "spam_call_tags.json"
    private const val MAX_TAGS_CACHE = 400
    private const val HTTP_TIMEOUT_MS = 15_000

    private val _stateVersion = MutableStateFlow(0)
    val stateVersion: StateFlow<Int> = _stateVersion.asStateFlow()

    @Volatile
    private var initialized = false

    @Volatile
    private var communityNumbers: Set<String> = emptySet()

    @Volatile
    private var communityDigitsSuffixes: Set<String> = emptySet()

    @Volatile
    private var remoteCountryPrefixes: Map<String, List<String>> = emptyMap()

    @Volatile
    private var customExactOrSuffixRules: Set<String> = emptySet()

    @Volatile
    private var customPrefixRules: Set<String> = emptySet()

    private val activeTags = ConcurrentHashMap<String, String>()
    private val loadLock = Any()

    fun ensureLoaded(context: Context) {
        if (initialized) return
        synchronized(loadLock) {
            if (initialized) return
            loadCommunityDbFromDisk(context)
            reloadCustomListsFromDisk(context)
            loadTagsFromDisk(context)
            initialized = true
        }
    }

    private val TRANSACTIONAL_SMS_HEADERS = setOf(
        "HDFCBK", "SBIINB", "SBIPSG", "SBIUPI", "ICICIB", "AXISBK", "IPBMSG",
        "KOTAKB", "PAYTM", "PAYTMB", "PHONEPE", "GPAY", "GOOGLEPAY",
        "IDFCFB", "INDUSB", "PNBSMS", "BOBTXN", "CANBNK", "UNIONB", "YESBNK", "AIRBNK"
    )
    private val TRANSACTIONAL_DLT_SUFFIX_REGEX = Regex("""^[A-Z0-9]{2}-[A-Z0-9]{3,12}-(S|T|G)$""")

    /**
     * Whitelists Indian/Global transactional & service DLT sender headers (-S, -T, -G)
     * plus known bank/UPI headers so payment/OTP SMS are never dropped or blocked as spam.
     */
    fun isTransactionalSmsWhitelisted(sender: String, body: String = ""): Boolean {
        val raw = sender.trim().uppercase(Locale.ROOT)
        if (raw.isEmpty()) return false
        if (TRANSACTIONAL_DLT_SUFFIX_REGEX.matches(raw) ||
            raw.endsWith("-S") || raw.endsWith("-T") || raw.endsWith("-G")
        ) {
            return true
        }
        val stripped = raw
            .replace(Regex("""^[A-Z]{2}-"""), "")
            .replace(Regex("""-[PSTG]$"""), "")
            .filter { it.isLetterOrDigit() }
        if (TRANSACTIONAL_SMS_HEADERS.any { stripped == it || stripped.contains(it) }) {
            return true
        }
        if (body.isNotBlank() &&
            Regex("""\b(debited|credited|upi|avl\s*bal|a/c|account\s+xx|utr)\b""", RegexOption.IGNORE_CASE)
                .containsMatchIn(body) &&
            raw.any { it.isLetter() }
        ) {
            return true
        }
        return false
    }

    fun isNumberInContacts(context: Context, number: String): Boolean {
        if (number.isBlank()) return false
        return try {
            val lookupUri = Uri.withAppendedPath(
                ContactsContract.PhoneLookup.CONTENT_FILTER_URI,
                Uri.encode(number)
            )
            context.contentResolver.query(
                lookupUri,
                arrayOf(ContactsContract.PhoneLookup._ID),
                null,
                null,
                null
            )?.use { cursor ->
                cursor.moveToFirst()
            } ?: false
        } catch (_: SecurityException) {
            false
        } catch (_: Throwable) {
            false
        }
    }

    fun evaluate(
        context: Context,
        rawNumber: String,
        isSavedContactOverride: Boolean? = null
    ): SpamEvaluationResult {
        if (rawNumber.isBlank()) return SpamEvaluationResult(isSpam = false)
        ensureLoaded(context)

        val prefs = PreferenceManager(context.applicationContext)
        if (!prefs.getBoolean(PreferenceManager.KEY_GLOBAL_SPAM_ENABLED, true)) {
            return SpamEvaluationResult(isSpam = false)
        }

        // Contacts Whitelist Priority: never flag or block a saved contact.
        val isContact = isSavedContactOverride ?: isNumberInContacts(context, rawNumber)
        if (isContact) {
            return SpamEvaluationResult(isSpam = false)
        }

        val normalized = CountrySpamHeuristics.normalizePhone(rawNumber)
        if (normalized.isBlank()) return SpamEvaluationResult(isSpam = false)

        val actionMode = prefs.getString(
            PreferenceManager.KEY_GLOBAL_SPAM_ACTION_MODE,
            PreferenceManager.SPAM_ACTION_WARN
        ) ?: PreferenceManager.SPAM_ACTION_WARN
        val shouldBlock = actionMode == PreferenceManager.SPAM_ACTION_BLOCK

        val activeCountry = CountrySpamHeuristics.resolveActiveCountry(context, prefs)
        val enabledPresets = CountrySpamHeuristics.getEnabledPresets(prefs, activeCountry.iso)

        // 1. Layer 1: Wangiri 1-Ring Scam Guard (short repeat missed call < 3s)
        if (prefs.getBoolean(PreferenceManager.KEY_SPAM_WANGIRI_ENABLED, true) &&
            CountrySpamHeuristics.isWangiriRepeat(context, normalized)
        ) {
            val reason = "Suspected Wangiri / 1-Ring Scam"
            rememberSpamTag(context, normalized, reason)
            return SpamEvaluationResult(
                isSpam = true,
                shouldBlock = shouldBlock,
                reasonLabel = reason,
                source = "wangiri"
            )
        }

        // 2. Layer 1 & Layer 3: Active Country + Enabled Country Presets + synced prefix rules
        val candidateIsos = (listOf(activeCountry.iso) + enabledPresets.sorted()).distinct()
        for (iso in candidateIsos) {
            val extra = remoteCountryPrefixes[iso].orEmpty()
            val matchReason = CountrySpamHeuristics.matchCountryPrefixes(normalized, iso, extra)
            if (matchReason != null) {
                rememberSpamTag(context, normalized, matchReason)
                return SpamEvaluationResult(
                    isSpam = true,
                    shouldBlock = shouldBlock,
                    reasonLabel = matchReason,
                    source = "country_prefix:$iso"
                )
            }
        }

        // 3. Layer 1: Foreign Unknown Callers Guard
        if (prefs.getBoolean(PreferenceManager.KEY_SPAM_FOREIGN_CALLERS_ENABLED, false)) {
            val foreignReason = CountrySpamHeuristics.matchForeignCaller(normalized, activeCountry)
            if (foreignReason != null) {
                rememberSpamTag(context, normalized, foreignReason)
                return SpamEvaluationResult(
                    isSpam = true,
                    shouldBlock = shouldBlock,
                    reasonLabel = foreignReason,
                    source = "foreign_caller"
                )
            }
        }

        // 4. Layer 2: Weekly Community Spam Database
        if (matchesNumberSet(normalized, communityNumbers, communityDigitsSuffixes)) {
            val reason = "Community Spam DB"
            rememberSpamTag(context, normalized, reason)
            return SpamEvaluationResult(
                isSpam = true,
                shouldBlock = shouldBlock,
                reasonLabel = reason,
                source = "community_db"
            )
        }

        // 5. Layer 3: User-added Custom Blocklist URLs
        val digits = normalized.filter { it.isDigit() }
        if (customExactOrSuffixRules.contains(normalized) ||
            (digits.length >= 10 && customExactOrSuffixRules.contains(digits.takeLast(10))) ||
            customPrefixRules.any { p ->
                val cleanP = p.removeSuffix("*")
                cleanP.isNotBlank() && (normalized.startsWith(cleanP) || digits.startsWith(cleanP.trimStart('+')))
            }
        ) {
            val reason = "Custom Blocklist"
            rememberSpamTag(context, normalized, reason)
            return SpamEvaluationResult(
                isSpam = true,
                shouldBlock = shouldBlock,
                reasonLabel = reason,
                source = "custom_url"
            )
        }

        return SpamEvaluationResult(isSpam = false)
    }

    /**
     * Lightweight display lookup for CallLogTile / CallActivity without hitting ContactsProvider
     * synchronously on every Compose frame (callers pass known `isContact`).
     */
    fun getSpamReasonForDisplay(
        context: Context,
        rawNumber: String,
        isSavedContact: Boolean
    ): String? {
        if (rawNumber.isBlank() || isSavedContact) return null
        val prefs = PreferenceManager(context.applicationContext)
        if (!prefs.getBoolean(PreferenceManager.KEY_GLOBAL_SPAM_ENABLED, true)) return null
        ensureLoaded(context)

        val normalized = CountrySpamHeuristics.normalizePhone(rawNumber)
        if (normalized.isBlank()) return null

        val cacheKey = tagKey(normalized)
        activeTags[cacheKey]?.let { return it }

        val eval = evaluate(context, rawNumber, isSavedContactOverride = false)
        return if (eval.isSpam) eval.reasonLabel else null
    }

    fun getActiveCallSpamReason(context: Context, number: String): String? {
        if (number.isBlank()) return null
        ensureLoaded(context)
        val normalized = CountrySpamHeuristics.normalizePhone(number)
        activeTags[tagKey(normalized)]?.let { return it }
        val res = evaluate(context, number)
        return if (res.isSpam) res.reasonLabel else null
    }

    fun getTotalActiveRuleCount(context: Context, prefs: PreferenceManager): Int {
        ensureLoaded(context)
        val builtInCount = CountrySpamHeuristics.COUNTRY_SPECS.sumOf { it.nationalPrefixes.size }
        val communityCount = prefs.getInt(PreferenceManager.KEY_SPAM_RULE_COUNT, 0)
            .coerceAtLeast(communityNumbers.size)
        val customCount = getCustomBlocklists(prefs).sumOf { it.entryCount }
        return builtInCount + communityCount + customCount
    }

    internal fun applyDownloadedCommunityJson(context: Context, jsonText: String): Int {
        val root = JSONObject(jsonText)
        val outFile = File(context.filesDir, COMMUNITY_DB_FILE)
        val tmpFile = File(context.filesDir, "$COMMUNITY_DB_FILE.tmp")
        tmpFile.writeText(jsonText, Charsets.UTF_8)
        if (!tmpFile.renameTo(outFile)) {
            outFile.writeText(jsonText, Charsets.UTF_8)
            tmpFile.delete()
        }

        synchronized(loadLock) {
            parseCommunityJsonObject(root)
            initialized = true
        }

        val total = root.optInt(
            "totalEntries",
            communityNumbers.size + remoteCountryPrefixes.values.sumOf { it.size }
        )
        val prefs = PreferenceManager(context.applicationContext)
        prefs.setLong(PreferenceManager.KEY_SPAM_LAST_SYNC_TIME, System.currentTimeMillis())
        prefs.setInt(PreferenceManager.KEY_SPAM_RULE_COUNT, total)
        notifyStateChanged()
        return total
    }

    fun getCustomBlocklists(prefs: PreferenceManager): List<CustomBlocklistEntry> {
        val raw = prefs.getString(PreferenceManager.KEY_SPAM_CUSTOM_URLS_JSON, null)
        if (raw.isNullOrBlank()) return emptyList()
        return try {
            val arr = JSONArray(raw)
            buildList {
                for (i in 0 until arr.length()) {
                    val obj = arr.optJSONObject(i) ?: continue
                    val id = obj.optString("id").takeIf { it.isNotBlank() } ?: continue
                    val url = obj.optString("url").takeIf { it.isNotBlank() } ?: continue
                    add(
                        CustomBlocklistEntry(
                            id = id,
                            url = url,
                            label = obj.optString("label").ifBlank { deriveLabelFromUrl(url) },
                            entryCount = obj.optInt("entryCount", 0),
                            lastUpdatedMillis = obj.optLong("lastUpdatedMillis", 0L)
                        )
                    )
                }
            }
        } catch (_: Throwable) {
            emptyList()
        }
    }

    private fun saveCustomBlocklists(prefs: PreferenceManager, list: List<CustomBlocklistEntry>) {
        val arr = JSONArray()
        for (item in list) {
            arr.put(
                JSONObject().apply {
                    put("id", item.id)
                    put("url", item.url)
                    put("label", item.label)
                    put("entryCount", item.entryCount)
                    put("lastUpdatedMillis", item.lastUpdatedMillis)
                }
            )
        }
        prefs.setString(PreferenceManager.KEY_SPAM_CUSTOM_URLS_JSON, arr.toString())
    }

    /**
     * Downloads, parses (.csv, .txt, .json), and caches a custom blocklist URL into filesDir.
     * Must be called from Dispatchers.IO.
     */
    fun addOrRefreshCustomUrl(
        context: Context,
        prefs: PreferenceManager,
        rawUrl: String,
        existingId: String? = null
    ): Result<CustomBlocklistEntry> {
        val trimmedUrl = rawUrl.trim()
        if (!trimmedUrl.startsWith("https://") && !trimmedUrl.startsWith("http://")) {
            return Result.failure(IllegalArgumentException("URL must start with https:// or http://"))
        }
        return try {
            val text = downloadText(trimmedUrl)
            val entries = parseCustomListContent(text, trimmedUrl)
            val id = existingId ?: UUID.randomUUID().toString()
            val dir = File(context.filesDir, CUSTOM_LISTS_DIR).apply { mkdirs() }
            val cacheFile = File(dir, "$id.json")
            cacheFile.writeText(JSONArray(entries).toString(), Charsets.UTF_8)

            val entry = CustomBlocklistEntry(
                id = id,
                url = trimmedUrl,
                label = deriveLabelFromUrl(trimmedUrl),
                entryCount = entries.size,
                lastUpdatedMillis = System.currentTimeMillis()
            )
            val current = getCustomBlocklists(prefs).toMutableList()
            val idx = current.indexOfFirst { it.id == id || it.url == trimmedUrl }
            if (idx >= 0) current[idx] = entry else current.add(entry)
            saveCustomBlocklists(prefs, current)

            synchronized(loadLock) {
                reloadCustomListsFromDisk(context)
            }
            notifyStateChanged()
            Result.success(entry)
        } catch (t: Throwable) {
            Result.failure(t)
        }
    }

    fun deleteCustomUrl(context: Context, prefs: PreferenceManager, id: String) {
        val current = getCustomBlocklists(prefs).filterNot { it.id == id }
        saveCustomBlocklists(prefs, current)
        try {
            File(File(context.filesDir, CUSTOM_LISTS_DIR), "$id.json").delete()
        } catch (_: Throwable) {}
        synchronized(loadLock) {
            reloadCustomListsFromDisk(context)
        }
        notifyStateChanged()
    }

    internal fun parseCustomListContent(body: String, url: String): List<String> {
        val trimmed = body.trim()
        val parsed = LinkedHashSet<String>()
        val lowerUrl = url.lowercase(Locale.ROOT)
        if (lowerUrl.endsWith(".json") || trimmed.startsWith("[") || trimmed.startsWith("{")) {
            try {
                if (trimmed.startsWith("[")) {
                    extractStringsFromJsonArray(JSONArray(trimmed), parsed)
                } else {
                    val obj = JSONObject(trimmed)
                    for (k in listOf("blockedNumbers", "numbers", "spam", "entries", "data")) {
                        val arr = obj.optJSONArray(k)
                        if (arr != null) {
                            extractStringsFromJsonArray(arr, parsed)
                            break
                        }
                    }
                }
                if (parsed.isNotEmpty()) return parsed.toList()
            } catch (_: Throwable) {}
        }

        // Handle .csv and .txt line-by-line
        for (line in body.lineSequence()) {
            val cleanLine = line.substringBefore("#").substringBefore("//").trim()
            if (cleanLine.isEmpty()) continue
            val cells = if (cleanLine.contains(",")) cleanLine.split(",") else listOf(cleanLine)
            for (cell in cells) {
                val token = normalizeCustomRuleToken(cell)
                if (token != null) {
                    parsed.add(token)
                    break
                }
            }
        }
        return parsed.toList()
    }

    private fun extractStringsFromJsonArray(arr: JSONArray, out: MutableSet<String>) {
        for (i in 0 until arr.length()) {
            val item = arr.opt(i)
            when (item) {
                is String -> normalizeCustomRuleToken(item)?.let(out::add)
                is JSONObject -> {
                    for (key in listOf("number", "phone", "phoneNumber", "e164", "pattern")) {
                        val v = item.optString(key)
                        if (v.isNotBlank()) {
                            normalizeCustomRuleToken(v)?.let {
                                out.add(it)
                                break
                            }
                        }
                    }
                }
            }
        }
    }

    private fun normalizeCustomRuleToken(raw: String): String? {
        val token = raw.trim().trim('"', '\'')
        if (token.isEmpty()) return null
        val wildcard = token.endsWith("*")
        val norm = CountrySpamHeuristics.normalizePhone(token.removeSuffix("*"))
        val digits = norm.filter { it.isDigit() }
        if (digits.length < 3 || digits.length > 17) return null
        if (!norm.all { it.isDigit() || it == '+' }) return null
        return if (wildcard) "$norm*" else norm
    }

    private fun loadCommunityDbFromDisk(context: Context) {
        val file = File(context.filesDir, COMMUNITY_DB_FILE)
        if (!file.exists()) return
        try {
            val root = JSONObject(file.readText(Charsets.UTF_8))
            parseCommunityJsonObject(root)
        } catch (_: Throwable) {}
    }

    private fun parseCommunityJsonObject(root: JSONObject) {
        val numbers = HashSet<String>()
        val suffixes = HashSet<String>()
        val blockedArr = root.optJSONArray("blockedNumbers")
        if (blockedArr != null) {
            for (i in 0 until blockedArr.length()) {
                val n = CountrySpamHeuristics.normalizePhone(blockedArr.optString(i))
                if (n.length >= 5) {
                    numbers.add(n)
                    val d = n.filter { it.isDigit() }
                    if (d.length >= 10) suffixes.add(d.takeLast(10))
                }
            }
        }

        val prefixesMap = HashMap<String, List<String>>()
        val cpObj = root.optJSONObject("countryPrefixes")
        if (cpObj != null) {
            val keys = cpObj.keys()
            while (keys.hasNext()) {
                val iso = keys.next().uppercase(Locale.ROOT)
                val entry = cpObj.optJSONObject(iso) ?: continue
                val arr = entry.optJSONArray("prefixes") ?: continue
                val list = ArrayList<String>(arr.length())
                for (j in 0 until arr.length()) {
                    val p = arr.optString(j).trim()
                    if (p.isNotEmpty()) list.add(p)
                }
                if (list.isNotEmpty()) prefixesMap[iso] = list
            }
        }

        communityNumbers = numbers
        communityDigitsSuffixes = suffixes
        remoteCountryPrefixes = prefixesMap
    }

    private fun reloadCustomListsFromDisk(context: Context) {
        val dir = File(context.filesDir, CUSTOM_LISTS_DIR)
        if (!dir.exists() || !dir.isDirectory) {
            customExactOrSuffixRules = emptySet()
            customPrefixRules = emptySet()
            return
        }
        val exacts = HashSet<String>()
        val prefixes = HashSet<String>()
        val files = dir.listFiles { f -> f.isFile && f.name.endsWith(".json") }.orEmpty()
        for (file in files) {
            try {
                val arr = JSONArray(file.readText(Charsets.UTF_8))
                for (i in 0 until arr.length()) {
                    val rule = arr.optString(i).trim()
                    if (rule.isEmpty()) continue
                    if (rule.endsWith("*")) {
                        prefixes.add(rule)
                    } else {
                        exacts.add(rule)
                        val digits = rule.filter { it.isDigit() }
                        if (digits.length in 3..5) {
                            prefixes.add(rule)
                        } else if (digits.length >= 10) {
                            exacts.add(digits.takeLast(10))
                        }
                    }
                }
            } catch (_: Throwable) {}
        }
        customExactOrSuffixRules = exacts
        customPrefixRules = prefixes
    }

    private fun matchesNumberSet(
        normalized: String,
        numbers: Set<String>,
        suffixes: Set<String>
    ): Boolean {
        if (numbers.isEmpty()) return false
        if (numbers.contains(normalized)) return true
        val digits = normalized.filter { it.isDigit() }
        return digits.length >= 10 && suffixes.contains(digits.takeLast(10))
    }

    private fun rememberSpamTag(context: Context, normalized: String, reason: String) {
        val key = tagKey(normalized)
        if (key.isBlank()) return
        val prev = activeTags.put(key, reason)
        if (prev == reason) return
        try {
            val file = File(context.filesDir, TAGS_CACHE_FILE)
            val json = if (file.exists()) {
                try { JSONObject(file.readText(Charsets.UTF_8)) } catch (_: Throwable) { JSONObject() }
            } else {
                JSONObject()
            }
            json.put(key, reason)
            while (json.length() > MAX_TAGS_CACHE) {
                val firstKey = json.keys().next()
                json.remove(firstKey)
            }
            file.writeText(json.toString(), Charsets.UTF_8)
        } catch (_: Throwable) {}
    }

    private fun loadTagsFromDisk(context: Context) {
        val file = File(context.filesDir, TAGS_CACHE_FILE)
        if (!file.exists()) return
        try {
            val json = JSONObject(file.readText(Charsets.UTF_8))
            val keys = json.keys()
            while (keys.hasNext()) {
                val k = keys.next()
                val v = json.optString(k)
                if (k.isNotBlank() && v.isNotBlank()) {
                    activeTags[k] = v
                }
            }
        } catch (_: Throwable) {}
    }

    private fun tagKey(normalized: String): String {
        val digits = normalized.filter { it.isDigit() }
        return if (digits.length >= 10) digits.takeLast(10) else normalized
    }

    private fun deriveLabelFromUrl(url: String): String {
        val clean = url.substringBefore("?").trimEnd('/')
        val segment = clean.substringAfterLast('/')
        return segment.ifBlank { Uri.parse(url).host ?: "Custom List" }
    }

    private fun downloadText(urlString: String): String {
        val conn = (URL(urlString).openConnection() as HttpURLConnection).apply {
            requestMethod = "GET"
            connectTimeout = HTTP_TIMEOUT_MS
            readTimeout = HTTP_TIMEOUT_MS
            instanceFollowRedirects = true
            setRequestProperty("User-Agent", "The-Dialer-Android/1.0")
        }
        return try {
            val code = conn.responseCode
            if (code !in 200..299) {
                throw IllegalStateException("HTTP $code")
            }
            conn.inputStream.bufferedReader(Charsets.UTF_8).use { it.readText() }
        } finally {
            conn.disconnect()
        }
    }

    private fun notifyStateChanged() {
        _stateVersion.value += 1
    }
}
