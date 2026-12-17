package com.modiprincekr.thedialer.ai.engines

import android.content.Context
import android.provider.Telephony
import com.modiprincekr.thedialer.ai.SmartSmsAiProcessor
import com.modiprincekr.thedialer.ai.core.PermissionManager
import com.modiprincekr.thedialer.controller.util.FinanceLedgerRepository
import com.modiprincekr.thedialer.controller.util.FinanceSmsParser
import com.modiprincekr.thedialer.modal.data.FinanceTransaction
import org.json.JSONObject
import java.io.File
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import java.util.concurrent.TimeUnit

data class MonthlyFinanceSummary(
    val recordedDebits: Double,
    val recordedCredits: Double,
    val transactionCount: Int,
    val appCalculatedBalance: Double?,
    val smsAvailableBalanceHint: Double?,
    val topTransactions: List<FinanceTransaction>
)

data class RechargeRecord(
    val operatorName: String,
    val amount: Double?,
    val currency: String,
    val timestamp: Long,
    val referenceId: String?,
    val explicitValidityDays: Int?,
    val explicitExpiryMillis: Long?,
    val validityStatusText: String,
    val benefitSummary: String?
)

/**
 * Shared financial & telecom regex helpers unifying extraction across FinanceEngine,
 * SmartSmsAiProcessor, and SmartSmsFlowEngine without touching `finance_ledger_prefs`.
 */
internal object FinanceParsingHelpers {
    val AMOUNT_REGEX = Regex(
        """(?:₹|Rs\.?|INR|\$)\s?([\d,]+(?:\.\d{1,2})?)""",
        RegexOption.IGNORE_CASE
    )
    val PLAN_VALIDITY_REGEX = Regex(
        """\b(\d{1,3})\s*(days?|months?|yrs?|years?)\b""",
        RegexOption.IGNORE_CASE
    )
    val PLAN_BENEFIT_REGEX = Regex(
        """\b(UL\s*5G\s*\+\s*\d+(?:\.\d+)?\s*(?:GB|MB)/day|\d+(?:\.\d+)?\s*(?:GB|MB)/day|unlimited\s*5G|unlimited\s*calls)\b""",
        RegexOption.IGNORE_CASE
    )
    val RECHARGE_CONFIRM_REGEX = Regex(
        """\b(recharge\s+(?:of|with|for|successful|done)|plan\s+(?:activated|recharged)|successful(?:ly)?\s+recharged|jio\s+number.*recharged|airtel.*recharge)\b""",
        RegexOption.IGNORE_CASE
    )
    val REVERSED_OR_FAILED_REGEX = Regex(
        """\b(failed|declined|unsuccessful|rejected|reversed|refund\s+initiated)\b""",
        RegexOption.IGNORE_CASE
    )

    fun extractAmount(body: String): Double? {
        val m = AMOUNT_REGEX.find(body) ?: return null
        return m.groupValues[1].replace(",", "").trim().toDoubleOrNull()?.takeIf { it > 0.0 }
    }

    fun extractNormalizedAmountLabel(body: String): String? =
        AMOUNT_REGEX.find(body)?.value
            ?.replace("Rs.", "₹", ignoreCase = true)
            ?.replace("Rs", "₹", ignoreCase = true)
            ?.replace("INR", "₹", ignoreCase = true)
            ?.replace(" ", "")

    fun detectOperator(sender: String, body: String): String {
        val combined = "$sender $body".uppercase(Locale.ROOT)
        return when {
            combined.contains("JIO") -> "Jio"
            combined.contains("AIRTEL") -> "Airtel"
            combined.contains("VI ") || combined.contains("VODAFONE") || combined.contains("-VI") -> "Vi"
            combined.contains("BSNL") -> "BSNL"
            combined.contains("TATASKY") || combined.contains("TATA PLAY") -> "Tata Play"
            else -> sender.trim().take(16).ifBlank { "Telecom" }
        }
    }

    fun extractExplicitValidityDays(body: String): Int? {
        val m = PLAN_VALIDITY_REGEX.find(body) ?: return null
        val n = m.groupValues[1].toIntOrNull() ?: return null
        val unit = m.groupValues[2].lowercase(Locale.ROOT)
        return when {
            unit.startsWith("day") -> n
            unit.startsWith("month") -> n * 30
            unit.startsWith("yr") || unit.startsWith("year") -> n * 365
            else -> null
        }?.takeIf { it in 1..1095 }
    }
}

/**
 * Single authoritative deterministic Finance & Recharge Engine wrapping [FinanceLedgerRepository]
 * and [FinanceSmsParser]. Preserves `finance_ledger_prefs` 100%, prevents duplicate counting,
 * handles reversed/failed messages, and NEVER invents unknown recharge expiry dates.
 */
object FinanceEngine {

    private const val CORRECTIONS_FILE = "finance_manual_corrections.json"
    private val correctionLock = Any()

    fun getMonthlySummary(context: Context): MonthlyFinanceSummary {
        val appCtx = context.applicationContext
        runCatching { FinanceLedgerRepository.initialize(appCtx) }

        val txs = getMonthlyTransactions(appCtx)
        val debits = txs.filter { it.isDebit }.sumOf { it.amount }
        val credits = txs.filter { !it.isDebit }.sumOf { it.amount }

        val ledger = FinanceLedgerRepository.dailyLedgerState.value
        val calcBal = ledger.closingBalance.takeIf { it != 0.0 || ledger.entries.isNotEmpty() }
        val smsBalHint = txs.firstOrNull { it.availableBalance != null }?.availableBalance
            ?: ledger.latestAvailableBalance

        return MonthlyFinanceSummary(
            recordedDebits = debits,
            recordedCredits = credits,
            transactionCount = txs.size,
            appCalculatedBalance = calcBal,
            smsAvailableBalanceHint = smsBalHint,
            topTransactions = txs.take(15)
        )
    }

    fun getMonthlyTransactions(context: Context, filterKeyword: String? = null): List<FinanceTransaction> {
        val appCtx = context.applicationContext
        if (!PermissionManager.hasSmsReadPermission(appCtx)) return emptyList()

        val monthStartMs = Calendar.getInstance().apply {
            set(Calendar.DAY_OF_MONTH, 1)
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }.timeInMillis

        val parsed = scanSmsTransactions(appCtx, sinceMs = monthStartMs, maxRows = 900)
        val corrections = loadCorrections(appCtx)
        val corrected = parsed.map { tx -> applyCorrectionIfPresent(tx, corrections) }
        val deduped = FinanceSmsParser.deduplicate(corrected).sortedByDescending { it.timestamp }

        val q = filterKeyword?.trim()?.lowercase(Locale.ROOT)
        return if (q.isNullOrBlank()) deduped else deduped.filter { tx ->
            tx.merchantOrNote.lowercase(Locale.ROOT).contains(q) ||
                tx.accountLabel.lowercase(Locale.ROOT).contains(q) ||
                (tx.spendCategory?.lowercase(Locale.ROOT)?.contains(q) == true)
        }
    }

    /**
     * Queries mobile/DTH recharge confirmations over the last [daysBack] days.
     * STRICT HONESTY RULE: Only computes expiry if plan validity/date is explicitly present in
     * the stored SMS; otherwise sets `validityStatusText = "Validity not found in the stored SMS/record"`.
     */
    fun getRechargeHistory(context: Context, daysBack: Int = 90): List<RechargeRecord> {
        val appCtx = context.applicationContext
        if (!PermissionManager.hasSmsReadPermission(appCtx)) return emptyList()

        val sinceMs = System.currentTimeMillis() - TimeUnit.DAYS.toMillis(daysBack.toLong())
        val records = mutableListOf<RechargeRecord>()

        runCatching {
            appCtx.contentResolver.query(
                Telephony.Sms.Inbox.CONTENT_URI,
                arrayOf(Telephony.Sms._ID, Telephony.Sms.ADDRESS, Telephony.Sms.BODY, Telephony.Sms.DATE),
                "${Telephony.Sms.DATE} >= ?",
                arrayOf(sinceMs.toString()),
                "${Telephony.Sms.DATE} DESC"
            )?.use { cursor ->
                val addrIdx = cursor.getColumnIndex(Telephony.Sms.ADDRESS)
                val bodyIdx = cursor.getColumnIndex(Telephony.Sms.BODY)
                val dateIdx = cursor.getColumnIndex(Telephony.Sms.DATE)
                var scanned = 0
                while (cursor.moveToNext() && scanned < 900) {
                    scanned++
                    val addr = cursor.getString(addrIdx) ?: ""
                    val body = cursor.getString(bodyIdx) ?: ""
                    val date = cursor.getLong(dateIdx)
                    if (body.isBlank()) continue
                    if (addr.trim().endsWith("-P", ignoreCase = true)) continue
                    if (FinanceParsingHelpers.REVERSED_OR_FAILED_REGEX.containsMatchIn(body)) continue
                    if (!FinanceParsingHelpers.RECHARGE_CONFIRM_REGEX.containsMatchIn(body)) continue

                    val op = FinanceParsingHelpers.detectOperator(addr, body)
                    val amt = FinanceParsingHelpers.extractAmount(body)
                    val explicitDays = FinanceParsingHelpers.extractExplicitValidityDays(body)
                    val explicitExpiry = explicitDays?.let { date + TimeUnit.DAYS.toMillis(it.toLong()) }
                    val benefits = FinanceParsingHelpers.PLAN_BENEFIT_REGEX.findAll(body)
                        .map { it.value.trim() }.distinct().take(2).joinToString(", ").takeIf { it.isNotBlank() }

                    val validityStatus = when {
                        explicitExpiry != null -> {
                            val daysRemaining = TimeUnit.MILLISECONDS.toDays(explicitExpiry - System.currentTimeMillis())
                            val dateFmt = SimpleDateFormat("dd MMM yyyy", Locale.getDefault()).format(Date(explicitExpiry))
                            when {
                                daysRemaining < 0 -> "Explicit validity ($explicitDays d) ended on $dateFmt"
                                daysRemaining == 0L -> "Explicit validity ($explicitDays d) expires today ($dateFmt)"
                                else -> "Explicit validity: $explicitDays days ($daysRemaining days remaining, till $dateFmt)"
                            }
                        }
                        else -> "Validity not found in the stored SMS/record"
                    }

                    records.add(
                        RechargeRecord(
                            operatorName = op,
                            amount = amt,
                            currency = "INR",
                            timestamp = date,
                            referenceId = null,
                            explicitValidityDays = explicitDays,
                            explicitExpiryMillis = explicitExpiry,
                            validityStatusText = validityStatus,
                            benefitSummary = benefits
                        )
                    )
                }
            }
        }
        return records.distinctBy { "${it.operatorName}_${it.amount}_${it.timestamp / 120_000L}" }
    }

    fun correctTransaction(
        context: Context,
        txId: String,
        newCategory: String? = null,
        newAmount: Double? = null
    ): Pair<Boolean, String?> {
        val appCtx = context.applicationContext
        if (txId.isBlank()) return false to null
        synchronized(correctionLock) {
            val all = loadCorrectionsJson(appCtx)
            val prev = all.optJSONObject(txId)?.toString()
            val entry = (all.optJSONObject(txId) ?: JSONObject()).apply {
                newCategory?.takeIf { it.isNotBlank() }?.let { put("spendCategory", it) }
                if (newAmount != null && newAmount > 0.0) put("amount", newAmount)
                put("updatedAt", System.currentTimeMillis())
            }
            all.put(txId, entry)
            saveCorrectionsJson(appCtx, all)
            runCatching { FinanceLedgerRepository.refresh(appCtx) }
            val undo = "FIN_CORR:$txId:${prev ?: "clear"}"
            return true to undo
        }
    }

    fun undoTransactionCorrection(context: Context, undoPayload: String): String? {
        if (!undoPayload.startsWith("FIN_CORR:")) return null
        val rest = undoPayload.removePrefix("FIN_CORR:")
        val sep = rest.indexOf(':')
        if (sep <= 0) return null
        val txId = rest.substring(0, sep)
        val prev = rest.substring(sep + 1)
        synchronized(correctionLock) {
            val all = loadCorrectionsJson(context.applicationContext)
            if (prev == "clear") {
                all.remove(txId)
            } else {
                runCatching { JSONObject(prev) }.getOrNull()?.let { all.put(txId, it) }
            }
            saveCorrectionsJson(context.applicationContext, all)
            runCatching { FinanceLedgerRepository.refresh(context.applicationContext) }
        }
        return "Reverted transaction correction"
    }

    private fun scanSmsTransactions(
        context: Context,
        sinceMs: Long,
        maxRows: Int
    ): List<FinanceTransaction> {
        val out = mutableListOf<FinanceTransaction>()
        runCatching {
            context.contentResolver.query(
                Telephony.Sms.CONTENT_URI,
                arrayOf(Telephony.Sms._ID, Telephony.Sms.ADDRESS, Telephony.Sms.BODY, Telephony.Sms.DATE),
                "${Telephony.Sms.DATE} >= ?",
                arrayOf(sinceMs.toString()),
                "${Telephony.Sms.DATE} DESC"
            )?.use { cursor ->
                val idCol = cursor.getColumnIndex(Telephony.Sms._ID)
                val addrCol = cursor.getColumnIndex(Telephony.Sms.ADDRESS)
                val bodyCol = cursor.getColumnIndex(Telephony.Sms.BODY)
                val dateCol = cursor.getColumnIndex(Telephony.Sms.DATE)
                var count = 0
                while (cursor.moveToNext() && count < maxRows) {
                    count++
                    val id = cursor.getLong(idCol)
                    val addr = cursor.getString(addrCol) ?: ""
                    val body = cursor.getString(bodyCol) ?: ""
                    val date = cursor.getLong(dateCol)
                    if (FinanceParsingHelpers.REVERSED_OR_FAILED_REGEX.containsMatchIn(body)) continue
                    SmartSmsAiProcessor.parseFinancialSms(context, addr, body, date, id)?.let {
                        out.add(it)
                    }
                }
            }
        }
        return out
    }

    private fun applyCorrectionIfPresent(
        tx: FinanceTransaction,
        corrections: Map<String, JSONObject>
    ): FinanceTransaction {
        val corr = corrections[tx.id] ?: return tx
        val cat = corr.optString("spendCategory", "").takeIf { it.isNotBlank() } ?: tx.spendCategory
        val amt = if (corr.has("amount")) corr.optDouble("amount", tx.amount).takeIf { it > 0.0 } ?: tx.amount else tx.amount
        return tx.copy(spendCategory = cat, amount = amt)
    }

    private fun loadCorrections(context: Context): Map<String, JSONObject> {
        val obj = loadCorrectionsJson(context)
        val map = LinkedHashMap<String, JSONObject>()
        val keys = obj.keys()
        while (keys.hasNext()) {
            val k = keys.next()
            obj.optJSONObject(k)?.let { map[k] = it }
        }
        return map
    }

    private fun loadCorrectionsJson(context: Context): JSONObject {
        val file = File(context.filesDir, CORRECTIONS_FILE)
        if (!file.exists()) return JSONObject()
        return runCatching { JSONObject(file.readText(Charsets.UTF_8)) }.getOrElse { JSONObject() }
    }

    private fun saveCorrectionsJson(context: Context, obj: JSONObject) {
        runCatching {
            val file = File(context.filesDir, CORRECTIONS_FILE)
            val tmp = File(context.filesDir, "$CORRECTIONS_FILE.tmp")
            tmp.writeText(obj.toString(), Charsets.UTF_8)
            if (!tmp.renameTo(file)) {
                file.writeText(obj.toString(), Charsets.UTF_8)
                tmp.delete()
            }
        }
    }
}
