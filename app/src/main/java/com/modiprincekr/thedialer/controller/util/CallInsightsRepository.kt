package com.modiprincekr.thedialer.controller.util

import android.Manifest
import android.annotation.SuppressLint
import android.content.Context
import android.content.pm.PackageManager
import android.provider.CallLog
import android.provider.ContactsContract
import android.provider.Telephony
import android.telephony.SubscriptionManager
import androidx.core.content.ContextCompat
import com.modiprincekr.thedialer.ai.security.HiddenContactGuard
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import kotlin.math.abs

enum class InsightsSource {
    SIM_1,
    SIM_2,
    WA_VOICE,
    WA_VIDEO
}

enum class InsightsSourceCapsule(val label: String) {
    WA_CALLS("WA Calls"),
    SIM_1("SIM 1"),
    SIM_2("SIM 2");

    fun matches(source: InsightsSource): Boolean = when (this) {
        WA_CALLS -> source == InsightsSource.WA_VOICE || source == InsightsSource.WA_VIDEO
        SIM_1 -> source == InsightsSource.SIM_1
        SIM_2 -> source == InsightsSource.SIM_2
    }
}

enum class InsightsPeriod(val label: String, val chartTitle: String) {
    WEEK("Week", "Weekly Activity"),
    MONTH("Month", "Monthly Activity"),
    DAY("Day", "Daily Activity")
}

enum class ContactUsageDateRange(val label: String) {
    TODAY("Today"),
    THIS_WEEK("This Week"),
    THIS_MONTH("This Month"),
    LAST_MONTH("Last Month"),
    ALL_90_DAYS("All 90 Days")
}

enum class ContactUsageSort(val label: String) {
    DURATION("Duration"),
    CALLS("Calls"),
    INCOMING("Incoming"),
    OUTGOING("Outgoing"),
    MISSED("Missed"),
    RECENT("Recent"),
    NAME("Name")
}

data class InsightsMonthOption(
    val year: Int,
    val monthZeroBased: Int,
    val label: String,
    val shortLabel: String,
    val isCurrentMonth: Boolean
)

data class InsightsBucket(
    val label: String,
    val fullLabel: String,
    val durationSec: Long,
    val callCount: Int,
    val isCurrentBucket: Boolean
)

data class ContactCallInsight(
    val contactKey: String,
    val displayName: String,
    val photoUri: String?,
    val phoneNumber: String?,
    val totalDurationSec: Long,
    val hasReliableDuration: Boolean,
    val totalCallCount: Int,
    val incomingCount: Int,
    val outgoingCount: Int,
    val missedCount: Int,
    val sim1DurationSec: Long,
    val sim1Count: Int,
    val sim2DurationSec: Long,
    val sim2Count: Int,
    val waVoiceCount: Int,
    val waVoiceDurationSec: Long,
    val waVideoCount: Int,
    val waVideoDurationSec: Long,
    val lastCallTimestamp: Long,
    val peakHourWindow: String?,
    val selectedPeriodInteractionSec: Long
)

data class InsightsFilterConfig(
    val includeMissedCalls: Boolean = true,
    val includeUnknownNumbers: Boolean = true,
    val showSmsCount: Boolean = true,
    val hideHiddenContacts: Boolean = true,
    val monthlyGoalHours: Int = 0
)

data class CallInsightsSnapshot(
    val periodLabel: String,
    val totalDurationSec: Long,
    val totalCallCount: Int,
    val waCallsWithoutDurationCount: Int,
    val smsCount: Int?,
    val hasSmsPermission: Boolean,
    val hasCallLogPermission: Boolean,
    val avgAnsweredDurationSec: Long,
    val monthlyGoalHours: Int,
    val monthlyGoalProgressSec: Long,
    val buckets: List<InsightsBucket>,
    val contacts: List<ContactCallInsight>,
    val sim1Label: String,
    val sim2Label: String,
    val availableMonths: List<InsightsMonthOption>
)

/**
 * Local-first, zero-duplicate Call Usage Analytics engine covering SIM 1, SIM 2,
 * WhatsApp Voice, and WhatsApp Video calls strictly from real device records.
 */
object CallInsightsRepository {

    private const val CACHE_TTL_MS = 60_000L
    private const val DEDUP_WINDOW_MS = 10_000L
    private const val DEDUP_DURATION_TOLERANCE_SEC = 5L
    private const val SUFFIX_BUCKET_LEN = 7
    private const val MAX_MONTHS_HISTORY = 12

    private enum class SourceFamily { SIM, WA }
    private enum class Direction { INCOMING, OUTGOING, MISSED }

    private data class ContactIndexEntry(
        val contactId: String,
        val lookupKey: String?,
        val displayName: String,
        val photoUri: String?,
        val savedDigits: String
    )

    private data class ContactIndex(
        val exactDigits: Map<String, ContactIndexEntry>,
        val suffixBuckets: Map<String, MutableList<ContactIndexEntry>>
    )

    private data class NormalizedCallEvent(
        val personKey: String,
        val displayName: String,
        val phoneNumber: String?,
        val contactId: String?,
        val photoUri: String?,
        val source: InsightsSource,
        val sourceFamily: SourceFamily,
        val direction: Direction,
        val timestamp: Long,
        val durationSec: Long,
        val isUnknownCaller: Boolean,
        val isHiddenContact: Boolean,
        val simSlotKnown: Boolean
    )

    private data class CacheBundle(
        val builtAtMs: Long,
        val events: List<NormalizedCallEvent>,
        val sim1Label: String,
        val sim2Label: String,
        val hasCallLogPermission: Boolean,
        val hasSmsPermission: Boolean,
        val availableMonths: List<InsightsMonthOption>
    )

    @Volatile
    private var cache: CacheBundle? = null

    fun invalidate() {
        cache = null
    }

    fun readFilterConfig(prefs: PreferenceManager): InsightsFilterConfig {
        return InsightsFilterConfig(
            includeMissedCalls = prefs.getBoolean(PreferenceManager.KEY_INSIGHTS_INCLUDE_MISSED, true),
            includeUnknownNumbers = prefs.getBoolean(PreferenceManager.KEY_INSIGHTS_INCLUDE_UNKNOWN, true),
            showSmsCount = prefs.getBoolean(PreferenceManager.KEY_INSIGHTS_SHOW_SMS, true),
            hideHiddenContacts = prefs.getBoolean(PreferenceManager.KEY_INSIGHTS_HIDE_HIDDEN, true),
            monthlyGoalHours = prefs.getInt(PreferenceManager.KEY_INSIGHTS_MONTHLY_GOAL_HOURS, 0).coerceIn(0, 500)
        )
    }

    suspend fun loadOverview(
        context: Context,
        prefs: PreferenceManager,
        period: InsightsPeriod,
        selectedMonth: InsightsMonthOption?,
        activeSources: Set<InsightsSourceCapsule>,
        forceRefresh: Boolean = false
    ): CallInsightsSnapshot = withContext(Dispatchers.IO) {
        val bundle = getOrBuildCache(context.applicationContext, prefs, forceRefresh)
        val filters = readFilterConfig(prefs)
        val now = Calendar.getInstance()
        val effectiveMonth = selectedMonth
            ?: bundle.availableMonths.firstOrNull { it.isCurrentMonth }
            ?: buildAvailableMonths(now, emptyList()).first()

        val (startMs, endMs, periodLabel) = when (period) {
            InsightsPeriod.WEEK -> {
                val (s, e) = weekBounds(now)
                Triple(s, e, "This Week")
            }
            InsightsPeriod.DAY -> {
                val (s, e) = dayBounds(now)
                Triple(s, e, "Today")
            }
            InsightsPeriod.MONTH -> {
                val (s, e) = monthBounds(effectiveMonth.year, effectiveMonth.monthZeroBased)
                Triple(s, e, effectiveMonth.label)
            }
        }

        val safeSources = if (activeSources.isEmpty()) InsightsSourceCapsule.entries.toSet() else activeSources
        val filteredEvents = bundle.events.filter { ev ->
            ev.timestamp in startMs..endMs &&
                safeSources.any { it.matches(ev.source) } &&
                (filters.includeMissedCalls || ev.direction != Direction.MISSED) &&
                (filters.includeUnknownNumbers || !ev.isUnknownCaller) &&
                (!filters.hideHiddenContacts || !ev.isHiddenContact)
        }

        val totalDurationSec = filteredEvents.sumOf { it.durationSec }
        val totalCallCount = filteredEvents.size
        val waMissingDuration = filteredEvents.count {
            it.sourceFamily == SourceFamily.WA && it.direction != Direction.MISSED && it.durationSec <= 0L
        }
        val answeredWithDuration = filteredEvents.filter { it.direction != Direction.MISSED && it.durationSec > 0L }
        val avgAnsweredDurationSec = if (answeredWithDuration.isNotEmpty()) {
            answeredWithDuration.sumOf { it.durationSec } / answeredWithDuration.size
        } else 0L

        val smsCount = if (filters.showSmsCount && bundle.hasSmsPermission) {
            querySmsCount(context.applicationContext, startMs, endMs)
        } else {
            null
        }

        // Monthly goal progress always tracks the active/selected month across the selected sources
        val (goalStart, goalEnd) = monthBounds(effectiveMonth.year, effectiveMonth.monthZeroBased)
        val monthlyGoalProgressSec = if (filters.monthlyGoalHours > 0) {
            bundle.events.filter { ev ->
                ev.timestamp in goalStart..goalEnd &&
                    safeSources.any { it.matches(ev.source) } &&
                    (filters.includeMissedCalls || ev.direction != Direction.MISSED) &&
                    (filters.includeUnknownNumbers || !ev.isUnknownCaller) &&
                    (!filters.hideHiddenContacts || !ev.isHiddenContact)
            }.sumOf { it.durationSec }
        } else 0L

        val buckets = buildBuckets(period, now, effectiveMonth, filteredEvents)
        val contacts = aggregateContacts(filteredEvents)

        CallInsightsSnapshot(
            periodLabel = periodLabel,
            totalDurationSec = totalDurationSec,
            totalCallCount = totalCallCount,
            waCallsWithoutDurationCount = waMissingDuration,
            smsCount = smsCount,
            hasSmsPermission = bundle.hasSmsPermission,
            hasCallLogPermission = bundle.hasCallLogPermission,
            avgAnsweredDurationSec = avgAnsweredDurationSec,
            monthlyGoalHours = filters.monthlyGoalHours,
            monthlyGoalProgressSec = monthlyGoalProgressSec,
            buckets = buckets,
            contacts = contacts,
            sim1Label = bundle.sim1Label,
            sim2Label = bundle.sim2Label,
            availableMonths = bundle.availableMonths
        )
    }

    suspend fun loadContactUsage(
        context: Context,
        prefs: PreferenceManager,
        dateRange: ContactUsageDateRange,
        customYear: Int? = null,
        customMonthZeroBased: Int? = null,
        activeSources: Set<InsightsSourceCapsule>,
        sort: ContactUsageSort,
        forceRefresh: Boolean = false
    ): Pair<List<ContactCallInsight>, CallInsightsSnapshot> = withContext(Dispatchers.IO) {
        val bundle = getOrBuildCache(context.applicationContext, prefs, forceRefresh)
        val filters = readFilterConfig(prefs)
        val now = Calendar.getInstance()

        val (startMs, endMs, rangeLabel) = when {
            customYear != null && customMonthZeroBased != null && customYear > 0 && customMonthZeroBased in 0..11 -> {
                val (s, e) = monthBounds(customYear, customMonthZeroBased)
                val opt = bundle.availableMonths.firstOrNull { it.year == customYear && it.monthZeroBased == customMonthZeroBased }
                Triple(s, e, opt?.label ?: "Month")
            }
            dateRange == ContactUsageDateRange.TODAY -> {
                val (s, e) = dayBounds(now)
                Triple(s, e, "Today")
            }
            dateRange == ContactUsageDateRange.THIS_WEEK -> {
                val (s, e) = weekBounds(now)
                Triple(s, e, "This Week")
            }
            dateRange == ContactUsageDateRange.THIS_MONTH -> {
                val (s, e) = monthBounds(now.get(Calendar.YEAR), now.get(Calendar.MONTH))
                Triple(s, e, "This Month")
            }
            dateRange == ContactUsageDateRange.LAST_MONTH -> {
                val prev = (now.clone() as Calendar).apply { add(Calendar.MONTH, -1) }
                val (s, e) = monthBounds(prev.get(Calendar.YEAR), prev.get(Calendar.MONTH))
                Triple(s, e, "Last Month")
            }
            else -> {
                val end = now.timeInMillis
                val start = (now.clone() as Calendar).apply {
                    add(Calendar.DAY_OF_YEAR, -89)
                    setToStartOfDay()
                }.timeInMillis
                Triple(start, end, "All 90 Days")
            }
        }

        val safeSources = if (activeSources.isEmpty()) InsightsSourceCapsule.entries.toSet() else activeSources
        val filteredEvents = bundle.events.filter { ev ->
            ev.timestamp in startMs..endMs &&
                safeSources.any { it.matches(ev.source) } &&
                (filters.includeMissedCalls || ev.direction != Direction.MISSED) &&
                (filters.includeUnknownNumbers || !ev.isUnknownCaller) &&
                (!filters.hideHiddenContacts || !ev.isHiddenContact)
        }

        val aggregated = aggregateContacts(filteredEvents)
        val sorted = when (sort) {
            ContactUsageSort.DURATION -> aggregated.sortedWith(compareByDescending<ContactCallInsight> { it.totalDurationSec }.thenByDescending { it.totalCallCount })
            ContactUsageSort.CALLS -> aggregated.sortedWith(compareByDescending<ContactCallInsight> { it.totalCallCount }.thenByDescending { it.totalDurationSec })
            ContactUsageSort.INCOMING -> aggregated.sortedWith(compareByDescending<ContactCallInsight> { it.incomingCount }.thenByDescending { it.totalDurationSec })
            ContactUsageSort.OUTGOING -> aggregated.sortedWith(compareByDescending<ContactCallInsight> { it.outgoingCount }.thenByDescending { it.totalDurationSec })
            ContactUsageSort.MISSED -> aggregated.sortedWith(compareByDescending<ContactCallInsight> { it.missedCount }.thenByDescending { it.lastCallTimestamp })
            ContactUsageSort.RECENT -> aggregated.sortedByDescending { it.lastCallTimestamp }
            ContactUsageSort.NAME -> aggregated.sortedBy { it.displayName.lowercase(Locale.ROOT) }
        }

        val waMissing = filteredEvents.count {
            it.sourceFamily == SourceFamily.WA && it.direction != Direction.MISSED && it.durationSec <= 0L
        }
        val summary = CallInsightsSnapshot(
            periodLabel = rangeLabel,
            totalDurationSec = filteredEvents.sumOf { it.durationSec },
            totalCallCount = filteredEvents.size,
            waCallsWithoutDurationCount = waMissing,
            smsCount = null,
            hasSmsPermission = bundle.hasSmsPermission,
            hasCallLogPermission = bundle.hasCallLogPermission,
            avgAnsweredDurationSec = 0L,
            monthlyGoalHours = filters.monthlyGoalHours,
            monthlyGoalProgressSec = 0L,
            buckets = emptyList(),
            contacts = sorted,
            sim1Label = bundle.sim1Label,
            sim2Label = bundle.sim2Label,
            availableMonths = bundle.availableMonths
        )
        sorted to summary
    }

    private fun getOrBuildCache(context: Context, prefs: PreferenceManager, forceRefresh: Boolean): CacheBundle {
        val nowMs = System.currentTimeMillis()
        val existing = cache
        if (!forceRefresh && existing != null && (nowMs - existing.builtAtMs) < CACHE_TTL_MS) {
            return existing
        }

        val hasCallLogPermission = ContextCompat.checkSelfPermission(
            context, Manifest.permission.READ_CALL_LOG
        ) == PackageManager.PERMISSION_GRANTED
        val hasSmsPermission = ContextCompat.checkSelfPermission(
            context, Manifest.permission.READ_SMS
        ) == PackageManager.PERMISSION_GRANTED

        val (sim1Label, sim2Label) = resolveSimLabels(context)
        val contactIndex = buildContactIndex(context, prefs)
        val hiddenIds = HiddenContactGuard.hiddenContactIds(context)
        val hiddenPhones = HiddenContactGuard.hiddenPhoneNumbers(context)
        val hiddenNames = if (HiddenContactGuard.isHiddenAccessUnlocked()) {
            emptySet()
        } else {
            runCatching { ContactsHiderManager.getBackedUpContacts(prefs).values }
                .getOrDefault(emptyList())
                .mapNotNull { it.name.trim().lowercase(Locale.ROOT).takeIf { n -> n.isNotEmpty() } }
                .toSet()
        }
        val simSlotCache = HashMap<String, Int>()

        val rawEvents = ArrayList<NormalizedCallEvent>(256)

        // 1. Android CallLog.Calls (covers SIM 1, SIM 2, and any Telecom/self-managed WA mirrors)
        if (hasCallLogPermission) {
            val cutoffMs = Calendar.getInstance().apply {
                add(Calendar.MONTH, -(MAX_MONTHS_HISTORY - 1))
                set(Calendar.DAY_OF_MONTH, 1)
                setToStartOfDay()
            }.timeInMillis

            val projection = arrayOf(
                CallLog.Calls.NUMBER,
                CallLog.Calls.CACHED_NAME,
                CallLog.Calls.TYPE,
                CallLog.Calls.DATE,
                CallLog.Calls.DURATION,
                CallLog.Calls.PHONE_ACCOUNT_ID,
                CallLog.Calls.FEATURES
            )

            runCatching {
                context.contentResolver.query(
                    CallLog.Calls.CONTENT_URI,
                    projection,
                    "${CallLog.Calls.DATE} >= ?",
                    arrayOf(cutoffMs.toString()),
                    "${CallLog.Calls.DATE} DESC"
                )?.use { cursor ->
                    val numberIdx = cursor.getColumnIndex(CallLog.Calls.NUMBER)
                    val cachedNameIdx = cursor.getColumnIndex(CallLog.Calls.CACHED_NAME)
                    val typeIdx = cursor.getColumnIndex(CallLog.Calls.TYPE)
                    val dateIdx = cursor.getColumnIndex(CallLog.Calls.DATE)
                    val durationIdx = cursor.getColumnIndex(CallLog.Calls.DURATION)
                    val accountIdx = cursor.getColumnIndex(CallLog.Calls.PHONE_ACCOUNT_ID)
                    val featuresIdx = runCatching { cursor.getColumnIndex(CallLog.Calls.FEATURES) }.getOrDefault(-1)
                    val componentIdx = runCatching { cursor.getColumnIndex("phone_account_component_name") }.getOrDefault(-1)

                    while (cursor.moveToNext()) {
                        val rawNumber = if (numberIdx >= 0) cursor.getString(numberIdx).orEmpty() else ""
                        val cachedName = if (cachedNameIdx >= 0) cursor.getString(cachedNameIdx)?.takeIf { it.isNotBlank() } else null
                        val type = if (typeIdx >= 0) cursor.getInt(typeIdx) else CallLog.Calls.INCOMING_TYPE
                        val date = if (dateIdx >= 0) cursor.getLong(dateIdx) else continue
                        val duration = if (durationIdx >= 0) cursor.getLong(durationIdx).coerceAtLeast(0L) else 0L
                        val accountId = if (accountIdx >= 0) cursor.getString(accountIdx) else null
                        val componentName = if (componentIdx >= 0) cursor.getString(componentIdx) else null
                        val features = if (featuresIdx >= 0) cursor.getInt(featuresIdx) else 0

                        val isWaMirror = (accountId?.contains("whatsapp", ignoreCase = true) == true) ||
                            (componentName?.contains("whatsapp", ignoreCase = true) == true) ||
                            rawNumber.contains("@s.whatsapp.net") ||
                            rawNumber.contains("@g.us")
                        val isVideo = (features and CallLog.Calls.FEATURES_VIDEO) != 0

                        val cleanNumber = when {
                            rawNumber.contains("@s.whatsapp.net") -> rawNumber.substringBefore("@").trim()
                            rawNumber.contains("@g.us") -> ""
                            else -> rawNumber.trim()
                        }

                        val digitsOnly = normalizeNumberDigits(cleanNumber).filter { it.isDigit() }
                        val contact = resolveContact(digitsOnly, contactIndex)

                        val isUnknownNumber = cleanNumber.isBlank() ||
                            cleanNumber.equals("Unknown", ignoreCase = true) ||
                            cleanNumber.equals("-1") ||
                            cleanNumber.equals("-2") ||
                            cleanNumber.equals("-3")

                        val simSlot = if (!isWaMirror && !accountId.isNullOrBlank()) {
                            simSlotCache.getOrPut(accountId) { getSimSlotForPhoneAccountId(context, accountId) }
                        } else -1

                        val source = when {
                            isWaMirror && isVideo -> InsightsSource.WA_VIDEO
                            isWaMirror -> InsightsSource.WA_VOICE
                            simSlot == 1 -> InsightsSource.SIM_2
                            else -> InsightsSource.SIM_1
                        }
                        val sourceFamily = if (isWaMirror) SourceFamily.WA else SourceFamily.SIM
                        val direction = mapCallTypeToDirection(type)

                        val displayName = when {
                            contact != null && contact.displayName.isNotBlank() -> contact.displayName
                            !cachedName.isNullOrBlank() -> cachedName
                            !isUnknownNumber -> cleanNumber
                            else -> "Unknown"
                        }

                        val personKey = resolvePersonKey(
                            contactId = contact?.contactId,
                            lookupKey = contact?.lookupKey,
                            rawNumber = cleanNumber.takeIf { !isUnknownNumber },
                            fallbackName = displayName.takeIf { isWaMirror && !it.equals("Unknown", ignoreCase = true) }
                        )

                        val isHidden = isEntryHidden(
                            contactId = contact?.contactId,
                            phoneNumber = cleanNumber.takeIf { !isUnknownNumber },
                            displayName = displayName.takeIf { !it.equals("Unknown", ignoreCase = true) },
                            hiddenIds = hiddenIds,
                            hiddenPhones = hiddenPhones,
                            hiddenNames = hiddenNames
                        )

                        rawEvents.add(
                            NormalizedCallEvent(
                                personKey = personKey,
                                displayName = displayName,
                                phoneNumber = cleanNumber.takeIf { !isUnknownNumber },
                                contactId = contact?.contactId,
                                photoUri = contact?.photoUri,
                                source = source,
                                sourceFamily = sourceFamily,
                                direction = direction,
                                timestamp = date,
                                durationSec = duration,
                                isUnknownCaller = isUnknownNumber && contact == null,
                                isHiddenContact = isHidden,
                                simSlotKnown = isWaMirror || simSlot in 0..1
                            )
                        )
                    }
                }
            }
        }

        // 2. Local WhatsApp call store (NotificationListener / Accessibility capture)
        val waRecords = runCatching { WhatsAppCallRepository.getAllRecords(context) }.getOrDefault(emptyList())
        waRecords.forEach { rec ->
            val rawNum = rec.phoneNumber?.trim().orEmpty()
            val digitsOnly = normalizeNumberDigits(rawNum).filter { it.isDigit() }
            val contact = resolveContact(digitsOnly, contactIndex)

            val displayName = when {
                contact != null && contact.displayName.isNotBlank() -> contact.displayName
                rec.callerName.isNotBlank() -> rec.callerName.trim()
                rawNum.isNotBlank() -> rawNum
                else -> "WhatsApp Caller"
            }

            val personKey = resolvePersonKey(
                contactId = rec.contactId?.takeIf { it.isNotBlank() } ?: contact?.contactId,
                lookupKey = contact?.lookupKey,
                rawNumber = rawNum.takeIf { it.isNotBlank() },
                fallbackName = displayName
            )

            val isHidden = isEntryHidden(
                contactId = rec.contactId?.takeIf { it.isNotBlank() } ?: contact?.contactId,
                phoneNumber = rawNum.takeIf { it.isNotBlank() },
                displayName = displayName,
                hiddenIds = hiddenIds,
                hiddenPhones = hiddenPhones,
                hiddenNames = hiddenNames
            )

            rawEvents.add(
                NormalizedCallEvent(
                    personKey = personKey,
                    displayName = displayName,
                    phoneNumber = rawNum.takeIf { it.isNotBlank() },
                    contactId = rec.contactId?.takeIf { it.isNotBlank() } ?: contact?.contactId,
                    photoUri = rec.photoUri?.takeIf { it.isNotBlank() } ?: contact?.photoUri,
                    source = if (rec.isVideo) InsightsSource.WA_VIDEO else InsightsSource.WA_VOICE,
                    sourceFamily = SourceFamily.WA,
                    direction = mapCallTypeToDirection(rec.callType),
                    timestamp = rec.timestamp,
                    durationSec = rec.durationSeconds.coerceAtLeast(0L),
                    isUnknownCaller = contact == null && rawNum.isBlank() && displayName.equals("Unknown", ignoreCase = true),
                    isHiddenContact = isHidden,
                    simSlotKnown = true
                )
            )
        }

        val deduped = deduplicateEvents(rawEvents)
        val availableMonths = buildAvailableMonths(Calendar.getInstance(), deduped)

        val built = CacheBundle(
            builtAtMs = nowMs,
            events = deduped,
            sim1Label = sim1Label,
            sim2Label = sim2Label,
            hasCallLogPermission = hasCallLogPermission,
            hasSmsPermission = hasSmsPermission,
            availableMonths = availableMonths
        )
        cache = built
        return built
    }

    /**
     * Zero-duplicate merge across CallLog.Calls mirrors and local WhatsApp call store:
     * two entries with the same (personKey, sourceFamily, direction), timestamps within 10s,
     * and durations either unknown (0) or within 5s are collapsed into the richer record.
     */
    private fun deduplicateEvents(events: List<NormalizedCallEvent>): List<NormalizedCallEvent> {
        if (events.size <= 1) return events
        val sorted = events.sortedByDescending { it.timestamp }
        val result = ArrayList<NormalizedCallEvent>(sorted.size)

        for (candidate in sorted) {
            var mergedIdx = -1
            for (i in result.lastIndex downTo 0) {
                val existing = result[i]
                if (existing.timestamp - candidate.timestamp > DEDUP_WINDOW_MS) {
                    break
                }
                val sameGroup = existing.personKey == candidate.personKey &&
                    existing.sourceFamily == candidate.sourceFamily &&
                    existing.direction == candidate.direction
                if (!sameGroup) continue

                val durationCompatible = existing.durationSec == 0L ||
                    candidate.durationSec == 0L ||
                    abs(existing.durationSec - candidate.durationSec) <= DEDUP_DURATION_TOLERANCE_SEC
                if (durationCompatible) {
                    mergedIdx = i
                    break
                }
            }

            if (mergedIdx >= 0) {
                val existing = result[mergedIdx]
                val preferredSource = when {
                    existing.source == InsightsSource.WA_VIDEO || candidate.source == InsightsSource.WA_VIDEO -> InsightsSource.WA_VIDEO
                    existing.sourceFamily == SourceFamily.WA -> InsightsSource.WA_VOICE
                    existing.simSlotKnown -> existing.source
                    candidate.simSlotKnown -> candidate.source
                    else -> existing.source
                }
                result[mergedIdx] = existing.copy(
                    displayName = if (existing.displayName.length >= candidate.displayName.length && !existing.displayName.equals("Unknown", ignoreCase = true)) {
                        existing.displayName
                    } else candidate.displayName,
                    phoneNumber = existing.phoneNumber ?: candidate.phoneNumber,
                    contactId = existing.contactId ?: candidate.contactId,
                    photoUri = existing.photoUri ?: candidate.photoUri,
                    source = preferredSource,
                    durationSec = maxOf(existing.durationSec, candidate.durationSec),
                    isUnknownCaller = existing.isUnknownCaller && candidate.isUnknownCaller,
                    isHiddenContact = existing.isHiddenContact || candidate.isHiddenContact,
                    simSlotKnown = existing.simSlotKnown || candidate.simSlotKnown
                )
            } else {
                result.add(candidate)
            }
        }
        return result
    }

    private fun aggregateContacts(events: List<NormalizedCallEvent>): List<ContactCallInsight> {
        if (events.isEmpty()) return emptyList()
        val grouped = events.groupBy { it.personKey }
        return grouped.map { (personKey, group) ->
            val richest = group.firstOrNull { !it.photoUri.isNullOrBlank() && !it.displayName.equals("Unknown", ignoreCase = true) }
                ?: group.firstOrNull { !it.displayName.equals("Unknown", ignoreCase = true) }
                ?: group.first()

            var incoming = 0
            var outgoing = 0
            var missed = 0
            var sim1Dur = 0L
            var sim1Cnt = 0
            var sim2Dur = 0L
            var sim2Cnt = 0
            var waVoiceDur = 0L
            var waVoiceCnt = 0
            var waVideoDur = 0L
            var waVideoCnt = 0
            var missingWaDur = 0
            val hourBuckets = IntArray(12)

            val cal = Calendar.getInstance()
            for (ev in group) {
                when (ev.direction) {
                    Direction.INCOMING -> incoming++
                    Direction.OUTGOING -> outgoing++
                    Direction.MISSED -> missed++
                }
                when (ev.source) {
                    InsightsSource.SIM_1 -> {
                        sim1Cnt++
                        sim1Dur += ev.durationSec
                    }
                    InsightsSource.SIM_2 -> {
                        sim2Cnt++
                        sim2Dur += ev.durationSec
                    }
                    InsightsSource.WA_VOICE -> {
                        waVoiceCnt++
                        waVoiceDur += ev.durationSec
                        if (ev.direction != Direction.MISSED && ev.durationSec <= 0L) missingWaDur++
                    }
                    InsightsSource.WA_VIDEO -> {
                        waVideoCnt++
                        waVideoDur += ev.durationSec
                        if (ev.direction != Direction.MISSED && ev.durationSec <= 0L) missingWaDur++
                    }
                }
                cal.timeInMillis = ev.timestamp
                hourBuckets[cal.get(Calendar.HOUR_OF_DAY) / 2]++
            }

            val totalDur = sim1Dur + sim2Dur + waVoiceDur + waVideoDur
            val hasReliableDuration = if (totalDur == 0L && missingWaDur > 0) false else true
            val peakIdx = hourBuckets.indices.maxByOrNull { hourBuckets[it] } ?: -1
            val peakLabel = if (peakIdx >= 0 && hourBuckets[peakIdx] > 0) formatTwoHourWindow(peakIdx) else null

            ContactCallInsight(
                contactKey = personKey,
                displayName = richest.displayName,
                photoUri = group.firstNotNullOfOrNull { it.photoUri?.takeIf { u -> u.isNotBlank() } },
                phoneNumber = group.firstNotNullOfOrNull { it.phoneNumber?.takeIf { p -> p.isNotBlank() } },
                totalDurationSec = totalDur,
                hasReliableDuration = hasReliableDuration,
                totalCallCount = group.size,
                incomingCount = incoming,
                outgoingCount = outgoing,
                missedCount = missed,
                sim1DurationSec = sim1Dur,
                sim1Count = sim1Cnt,
                sim2DurationSec = sim2Dur,
                sim2Count = sim2Cnt,
                waVoiceCount = waVoiceCnt,
                waVoiceDurationSec = waVoiceDur,
                waVideoCount = waVideoCnt,
                waVideoDurationSec = waVideoDur,
                lastCallTimestamp = group.maxOf { it.timestamp },
                peakHourWindow = peakLabel,
                selectedPeriodInteractionSec = totalDur
            )
        }.sortedWith(compareByDescending<ContactCallInsight> { it.totalDurationSec }.thenByDescending { it.totalCallCount })
    }

    private fun buildBuckets(
        period: InsightsPeriod,
        now: Calendar,
        selectedMonth: InsightsMonthOption,
        events: List<NormalizedCallEvent>
    ): List<InsightsBucket> {
        return when (period) {
            InsightsPeriod.WEEK -> {
                val weekStart = weekStartCalendar(now)
                val todayDayOfYear = now.get(Calendar.DAY_OF_YEAR)
                val todayYear = now.get(Calendar.YEAR)
                val labels = arrayOf("Mon", "Tue", "Wed", "Thu", "Fri", "Sat", "Sun")
                val fullFmt = SimpleDateFormat("EEE, d MMM", Locale.getDefault())
                (0..6).map { offset ->
                    val dayCal = (weekStart.clone() as Calendar).apply { add(Calendar.DAY_OF_YEAR, offset) }
                    val dStart = dayCal.timeInMillis
                    val dEnd = (dayCal.clone() as Calendar).apply { setToEndOfDay() }.timeInMillis
                    val bucketEvents = events.filter { it.timestamp in dStart..dEnd }
                    val isToday = dayCal.get(Calendar.YEAR) == todayYear && dayCal.get(Calendar.DAY_OF_YEAR) == todayDayOfYear
                    InsightsBucket(
                        label = if (isToday) "Today" else labels[offset],
                        fullLabel = if (isToday) "Today" else fullFmt.format(Date(dStart)),
                        durationSec = bucketEvents.sumOf { it.durationSec },
                        callCount = bucketEvents.size,
                        isCurrentBucket = isToday
                    )
                }
            }
            InsightsPeriod.MONTH -> {
                val monthCal = Calendar.getInstance().apply {
                    set(Calendar.YEAR, selectedMonth.year)
                    set(Calendar.MONTH, selectedMonth.monthZeroBased)
                    set(Calendar.DAY_OF_MONTH, 1)
                    setToStartOfDay()
                }
                val daysInMonth = monthCal.getActualMaximum(Calendar.DAY_OF_MONTH)
                val monthShort = SimpleDateFormat("MMM", Locale.getDefault()).format(monthCal.time)
                val isCurrentMonth = selectedMonth.isCurrentMonth
                val todayDom = now.get(Calendar.DAY_OF_MONTH)

                val ranges = listOf(1..7, 8..14, 15..21, 22..28, 29..daysInMonth).filter { it.first <= it.last }
                ranges.mapIndexed { idx, range ->
                    val sCal = (monthCal.clone() as Calendar).apply {
                        set(Calendar.DAY_OF_MONTH, range.first)
                        setToStartOfDay()
                    }
                    val eCal = (monthCal.clone() as Calendar).apply {
                        set(Calendar.DAY_OF_MONTH, range.last)
                        setToEndOfDay()
                    }
                    val bucketEvents = events.filter { it.timestamp in sCal.timeInMillis..eCal.timeInMillis }
                    val isCurr = isCurrentMonth && todayDom in range
                    InsightsBucket(
                        label = "W${idx + 1}",
                        fullLabel = "${range.first}–${range.last} $monthShort",
                        durationSec = bucketEvents.sumOf { it.durationSec },
                        callCount = bucketEvents.size,
                        isCurrentBucket = isCurr
                    )
                }
            }
            InsightsPeriod.DAY -> {
                val dayStart = (now.clone() as Calendar).apply { setToStartOfDay() }
                val currentHour = now.get(Calendar.HOUR_OF_DAY)
                val labels = listOf("12a", "4a", "8a", "12p", "4p", "8p")
                val fullLabels = listOf("12–4 AM", "4–8 AM", "8a–12 PM", "12–4 PM", "4–8 PM", "8p–12 AM")
                (0..5).map { slot ->
                    val startHour = slot * 4
                    val sCal = (dayStart.clone() as Calendar).apply { set(Calendar.HOUR_OF_DAY, startHour) }
                    val eMs = sCal.timeInMillis + 4L * 3_600_000L - 1L
                    val bucketEvents = events.filter { it.timestamp in sCal.timeInMillis..eMs }
                    InsightsBucket(
                        label = labels[slot],
                        fullLabel = fullLabels[slot],
                        durationSec = bucketEvents.sumOf { it.durationSec },
                        callCount = bucketEvents.size,
                        isCurrentBucket = currentHour in startHour until (startHour + 4)
                    )
                }
            }
        }
    }

    private fun buildAvailableMonths(now: Calendar, events: List<NormalizedCallEvent>): List<InsightsMonthOption> {
        val currentYear = now.get(Calendar.YEAR)
        val currentMonth = now.get(Calendar.MONTH)
        val fmt = SimpleDateFormat("MMMM yyyy", Locale.getDefault())
        val shortFmt = SimpleDateFormat("MMM", Locale.getDefault())

        val seen = LinkedHashSet<Pair<Int, Int>>()
        seen.add(currentYear to currentMonth)
        val cal = Calendar.getInstance()
        events.forEach { ev ->
            cal.timeInMillis = ev.timestamp
            seen.add(cal.get(Calendar.YEAR) to cal.get(Calendar.MONTH))
        }
        // Always offer the current month + at least the previous 2 months for quick switching
        for (i in 1..2) {
            val prev = (now.clone() as Calendar).apply { add(Calendar.MONTH, -i) }
            seen.add(prev.get(Calendar.YEAR) to prev.get(Calendar.MONTH))
        }

        return seen
            .sortedWith(compareByDescending<Pair<Int, Int>> { it.first }.thenByDescending { it.second })
            .take(MAX_MONTHS_HISTORY)
            .map { (yr, mo) ->
                val isCurr = yr == currentYear && mo == currentMonth
                val mCal = Calendar.getInstance().apply {
                    set(Calendar.YEAR, yr)
                    set(Calendar.MONTH, mo)
                    set(Calendar.DAY_OF_MONTH, 1)
                }
                InsightsMonthOption(
                    year = yr,
                    monthZeroBased = mo,
                    label = if (isCurr) "This Month" else fmt.format(mCal.time),
                    shortLabel = shortFmt.format(mCal.time),
                    isCurrentMonth = isCurr
                )
            }
    }

    private fun resolvePersonKey(
        contactId: String?,
        lookupKey: String?,
        rawNumber: String?,
        fallbackName: String?
    ): String {
        if (!lookupKey.isNullOrBlank()) return "lk:$lookupKey"
        if (!contactId.isNullOrBlank() && contactId != "0") return "cid:$contactId"
        if (!rawNumber.isNullOrBlank()) {
            val digits = normalizeNumberDigits(rawNumber).filter { it.isDigit() }
            if (digits.length >= 10) return "num:${digits.takeLast(10)}"
            if (digits.isNotEmpty()) return "num:$digits"
        }
        if (!fallbackName.isNullOrBlank()) return "name:${fallbackName.trim().lowercase(Locale.ROOT)}"
        return "unknown"
    }

    private fun mapCallTypeToDirection(type: Int): Direction = when (type) {
        CallLog.Calls.OUTGOING_TYPE -> Direction.OUTGOING
        CallLog.Calls.MISSED_TYPE,
        CallLog.Calls.REJECTED_TYPE,
        CallLog.Calls.BLOCKED_TYPE -> Direction.MISSED
        else -> Direction.INCOMING
    }

    private fun isEntryHidden(
        contactId: String?,
        phoneNumber: String?,
        displayName: String?,
        hiddenIds: Set<String>,
        hiddenPhones: Set<String>,
        hiddenNames: Set<String>
    ): Boolean {
        if (hiddenIds.isEmpty() && hiddenPhones.isEmpty() && hiddenNames.isEmpty()) return false
        if (!contactId.isNullOrBlank() && contactId in hiddenIds) return true
        if (!phoneNumber.isNullOrBlank() && hiddenPhones.any { numbersLikelyMatch(phoneNumber, it) }) return true
        if (!displayName.isNullOrBlank() && displayName.trim().lowercase(Locale.ROOT) in hiddenNames) return true
        return false
    }

    private fun querySmsCount(context: Context, startMs: Long, endMs: Long): Int? {
        return runCatching {
            context.contentResolver.query(
                Telephony.Sms.CONTENT_URI,
                arrayOf(Telephony.Sms._ID),
                "${Telephony.Sms.DATE} >= ? AND ${Telephony.Sms.DATE} <= ?",
                arrayOf(startMs.toString(), endMs.toString()),
                null
            )?.use { cursor -> cursor.count }
        }.getOrNull()
    }

    @SuppressLint("MissingPermission")
    private fun resolveSimLabels(context: Context): Pair<String, String> {
        return runCatching {
            val hasPhoneState = ContextCompat.checkSelfPermission(
                context, Manifest.permission.READ_PHONE_STATE
            ) == PackageManager.PERMISSION_GRANTED
            if (!hasPhoneState) return@runCatching "SIM 1" to "SIM 2"
            val sm = context.getSystemService(Context.TELEPHONY_SUBSCRIPTION_SERVICE) as? SubscriptionManager
            val subs = sm?.activeSubscriptionInfoList.orEmpty()
            val slot1 = subs.firstOrNull { it.simSlotIndex == 0 }?.displayName?.toString()?.trim().orEmpty()
            val slot2 = subs.firstOrNull { it.simSlotIndex == 1 }?.displayName?.toString()?.trim().orEmpty()
            val label1 = if (slot1.isNotEmpty() && slot1.length <= 14) slot1 else "SIM 1"
            val label2 = if (slot2.isNotEmpty() && slot2.length <= 14) slot2 else "SIM 2"
            label1 to label2
        }.getOrDefault("SIM 1" to "SIM 2")
    }

    private fun buildContactIndex(context: Context, prefs: PreferenceManager): ContactIndex {
        val exact = HashMap<String, ContactIndexEntry>()
        val suffix = HashMap<String, MutableList<ContactIndexEntry>>()

        val hasContacts = ContextCompat.checkSelfPermission(
            context, Manifest.permission.READ_CONTACTS
        ) == PackageManager.PERMISSION_GRANTED

        if (hasContacts) {
            val projection = arrayOf(
                ContactsContract.CommonDataKinds.Phone.CONTACT_ID,
                ContactsContract.CommonDataKinds.Phone.LOOKUP_KEY,
                ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME_PRIMARY,
                ContactsContract.CommonDataKinds.Phone.PHOTO_THUMBNAIL_URI,
                ContactsContract.CommonDataKinds.Phone.NUMBER
            )
            runCatching {
                context.contentResolver.query(
                    ContactsContract.CommonDataKinds.Phone.CONTENT_URI,
                    projection,
                    null,
                    null,
                    null
                )?.use { cursor ->
                    val idIdx = cursor.getColumnIndex(ContactsContract.CommonDataKinds.Phone.CONTACT_ID)
                    val lkIdx = cursor.getColumnIndex(ContactsContract.CommonDataKinds.Phone.LOOKUP_KEY)
                    val nameIdx = cursor.getColumnIndex(ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME_PRIMARY)
                    val photoIdx = cursor.getColumnIndex(ContactsContract.CommonDataKinds.Phone.PHOTO_THUMBNAIL_URI)
                    val numIdx = cursor.getColumnIndex(ContactsContract.CommonDataKinds.Phone.NUMBER)
                    while (cursor.moveToNext()) {
                        val rawNum = if (numIdx >= 0) cursor.getString(numIdx) else null
                        if (rawNum.isNullOrBlank()) continue
                        val digits = normalizeNumberDigits(rawNum).filter { it.isDigit() }
                        if (digits.isEmpty()) continue
                        val entry = ContactIndexEntry(
                            contactId = if (idIdx >= 0) cursor.getLong(idIdx).toString() else "",
                            lookupKey = if (lkIdx >= 0) cursor.getString(lkIdx) else null,
                            displayName = if (nameIdx >= 0) cursor.getString(nameIdx).orEmpty() else "",
                            photoUri = if (photoIdx >= 0) cursor.getString(photoIdx) else null,
                            savedDigits = digits
                        )
                        exact.putIfAbsent(digits, entry)
                        if (digits.length >= SUFFIX_BUCKET_LEN) {
                            suffix.getOrPut(digits.takeLast(SUFFIX_BUCKET_LEN)) { mutableListOf() }.add(entry)
                        }
                    }
                }
            }
        }

        // Include Contacts Hider backed-up contacts so hidden-contact filtering works reliably
        val backedUp = runCatching { ContactsHiderManager.getBackedUpContacts(prefs) }.getOrDefault(emptyMap())
        for ((idStr, contact) in backedUp) {
            for (num in contact.phoneNumbers) {
                val digits = normalizeNumberDigits(num).filter { it.isDigit() }
                if (digits.isEmpty()) continue
                val entry = ContactIndexEntry(
                    contactId = idStr,
                    lookupKey = null,
                    displayName = contact.name,
                    photoUri = contact.photoUri,
                    savedDigits = digits
                )
                exact.putIfAbsent(digits, entry)
                if (digits.length >= SUFFIX_BUCKET_LEN) {
                    suffix.getOrPut(digits.takeLast(SUFFIX_BUCKET_LEN)) { mutableListOf() }.add(entry)
                }
            }
        }

        return ContactIndex(exact, suffix)
    }

    private fun resolveContact(digits: String, index: ContactIndex): ContactIndexEntry? {
        if (digits.isEmpty()) return null
        index.exactDigits[digits]?.let { return it }
        if (digits.length < SUFFIX_BUCKET_LEN) return null
        val bucket = index.suffixBuckets[digits.takeLast(SUFFIX_BUCKET_LEN)] ?: return null
        for (candidate in bucket) {
            if (numbersLikelyMatch(digits, candidate.savedDigits)) return candidate
        }
        return null
    }

    private fun formatTwoHourWindow(bucketIdx: Int): String {
        val start = bucketIdx * 2
        val end = start + 2
        val startAmPm = if ((start % 24) < 12) "AM" else "PM"
        val endAmPm = if ((end % 24) < 12) "AM" else "PM"
        val s12 = (start % 12).let { if (it == 0) 12 else it }
        val e12 = (end % 12).let { if (it == 0) 12 else it }
        return if (startAmPm == endAmPm) "$s12–$e12 $endAmPm" else "$s12 $startAmPm–$e12 $endAmPm"
    }

    private fun weekStartCalendar(now: Calendar): Calendar {
        return (now.clone() as Calendar).apply {
            firstDayOfWeek = Calendar.MONDAY
            val dow = get(Calendar.DAY_OF_WEEK)
            val diff = if (dow == Calendar.SUNDAY) -6 else Calendar.MONDAY - dow
            add(Calendar.DAY_OF_YEAR, diff)
            setToStartOfDay()
        }
    }

    private fun weekBounds(now: Calendar): Pair<Long, Long> {
        val start = weekStartCalendar(now)
        val end = (start.clone() as Calendar).apply {
            add(Calendar.DAY_OF_YEAR, 6)
            setToEndOfDay()
        }
        return start.timeInMillis to end.timeInMillis
    }

    private fun dayBounds(now: Calendar): Pair<Long, Long> {
        val start = (now.clone() as Calendar).apply { setToStartOfDay() }
        val end = (now.clone() as Calendar).apply { setToEndOfDay() }
        return start.timeInMillis to end.timeInMillis
    }

    private fun monthBounds(year: Int, monthZeroBased: Int): Pair<Long, Long> {
        val start = Calendar.getInstance().apply {
            set(Calendar.YEAR, year)
            set(Calendar.MONTH, monthZeroBased)
            set(Calendar.DAY_OF_MONTH, 1)
            setToStartOfDay()
        }
        val end = (start.clone() as Calendar).apply {
            set(Calendar.DAY_OF_MONTH, getActualMaximum(Calendar.DAY_OF_MONTH))
            setToEndOfDay()
        }
        return start.timeInMillis to end.timeInMillis
    }

    private fun Calendar.setToStartOfDay() {
        set(Calendar.HOUR_OF_DAY, 0)
        set(Calendar.MINUTE, 0)
        set(Calendar.SECOND, 0)
        set(Calendar.MILLISECOND, 0)
    }

    private fun Calendar.setToEndOfDay() {
        set(Calendar.HOUR_OF_DAY, 23)
        set(Calendar.MINUTE, 59)
        set(Calendar.SECOND, 59)
        set(Calendar.MILLISECOND, 999)
    }
}
