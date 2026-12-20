package com.modiprincekr.thedialer.thedrope

import android.app.Activity
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.Color
import android.nfc.NdefMessage
import android.nfc.NfcAdapter
import android.nfc.cardemulation.CardEmulation
import android.nfc.tech.IsoDep
import android.nfc.tech.Ndef
import android.os.Build
import android.os.SystemClock
import android.provider.Settings
import com.google.zxing.BarcodeFormat
import com.google.zxing.EncodeHintType
import com.google.zxing.MultiFormatWriter
import com.google.zxing.qrcode.QRCodeWriter
import com.google.zxing.qrcode.decoder.ErrorCorrectionLevel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import rikka.shizuku.Shizuku
import java.io.ByteArrayOutputStream

enum class NfcHardwareState {
    UNAVAILABLE,
    DISABLED,
    ENABLED
}

object TheDropeNfcManager {

    @Volatile
    private var lastFailureEmitMs: Long = 0L

    private fun emitFailureDebounced(message: String) {
        val now = SystemClock.elapsedRealtime()
        if (now - lastFailureEmitMs > 850L) {
            lastFailureEmitMs = now
            TheDropeHceService.emitTransferEvent(TheDropeTransferEvent.Failed(message))
        }
    }

    fun checkNfcState(context: Context): NfcHardwareState {
        val adapter = runCatching { NfcAdapter.getDefaultAdapter(context) }.getOrNull()
            ?: return NfcHardwareState.UNAVAILABLE
        return if (runCatching { adapter.isEnabled }.getOrDefault(false)) {
            NfcHardwareState.ENABLED
        } else {
            NfcHardwareState.DISABLED
        }
    }

    /**
     * Attempts to enable NFC automatically ONLY if Shizuku is already installed, running,
     * and granted permission to this app. Never prompts or forces Shizuku.
     */
    suspend fun tryEnableNfcViaShizuku(): Boolean = withContext(Dispatchers.IO) {
        runCatching {
            if (!Shizuku.pingBinder()) return@runCatching false
            if (Shizuku.isPreV11()) return@runCatching false
            if (Shizuku.checkSelfPermission() != PackageManager.PERMISSION_GRANTED) return@runCatching false
            val res = com.modiprincekr.thedialer.ghost.shell.ShizukuDirectProcess.run("svc nfc enable")
            res.isSuccess
        }.getOrDefault(false)
    }

    /**
     * Opens the Android NFC quick panel (Android 10+) or falls back to NFC Settings.
     */
    fun openNfcTogglePanel(context: Context) {
        val panelIntent = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            Intent(Settings.Panel.ACTION_NFC)
        } else {
            Intent(Settings.ACTION_NFC_SETTINGS)
        }.apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        val launched = runCatching {
            context.startActivity(panelIntent)
            true
        }.getOrDefault(false)
        if (!launched) {
            runCatching {
                context.startActivity(
                    Intent(Settings.ACTION_NFC_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                )
            }
        }
    }

    fun startBroadcastAndReader(
        activity: Activity,
        profile: TheDropeProfile,
        onCardReceived: (ReceivedDropCard) -> Unit
    ) {
        val adapter = runCatching { NfcAdapter.getDefaultAdapter(activity) }.getOrNull() ?: return
        if (!runCatching { adapter.isEnabled }.getOrDefault(false)) return

        TheDropeHceService.prepareVCard(profile.toVCard(includePhoto = false))

        runCatching {
            val component = ComponentName(activity.applicationContext, TheDropeHceService::class.java)
            CardEmulation.getInstance(adapter).setPreferredService(activity, component)
        }

        val flags = NfcAdapter.FLAG_READER_NFC_A or
            NfcAdapter.FLAG_READER_NFC_B or
            NfcAdapter.FLAG_READER_NFC_F or
            NfcAdapter.FLAG_READER_NFC_V or
            NfcAdapter.FLAG_READER_NO_PLATFORM_SOUNDS

        runCatching {
            adapter.enableReaderMode(activity, { tag ->
                var attemptedRead = false
                try {
                    // 1. Standard NDEF tag / phone read
                    val ndef = Ndef.get(tag)
                    if (ndef != null) {
                        attemptedRead = true
                        TheDropeHceService.emitTransferEvent(TheDropeTransferEvent.Connecting)
                        val msg = try {
                            ndef.connect()
                            ndef.ndefMessage
                        } finally {
                            runCatching { ndef.close() }
                        }
                        val parsed = extractCardFromNdef(msg)
                        if (parsed != null) {
                            TheDropeHceService.emitTransferEvent(TheDropeTransferEvent.Received(parsed))
                            activity.runOnUiThread { onCardReceived(parsed) }
                            return@enableReaderMode
                        }
                    }

                    // 2. ISO-DEP APDU handshake for MeDrop / The-Drope HCE transmitters
                    val isoDep = IsoDep.get(tag)
                    if (isoDep != null) {
                        attemptedRead = true
                        if (ndef == null) {
                            TheDropeHceService.emitTransferEvent(TheDropeTransferEvent.Connecting)
                        }
                        try {
                            isoDep.timeout = 2500
                            isoDep.connect()
                            val selectAid = byteArrayOf(
                                0x00, 0xA4.toByte(), 0x04, 0x00, 0x07,
                                0xD2.toByte(), 0x76, 0x00, 0x00, 0x85.toByte(), 0x01, 0x01
                            )
                            val respAid = isoDep.transceive(selectAid)
                            if (!isStatusOk(respAid)) {
                                emitFailureDebounced("Hold phones closer and try again")
                                return@enableReaderMode
                            }
                            val selectFile = byteArrayOf(
                                0x00, 0xA4.toByte(), 0x00, 0x0C, 0x02,
                                0xE1.toByte(), 0x04
                            )
                            val respFile = isoDep.transceive(selectFile)
                            if (!isStatusOk(respFile)) {
                                emitFailureDebounced("Other device has no card ready")
                                return@enableReaderMode
                            }
                            val readNlen = byteArrayOf(0x00, 0xB0.toByte(), 0x00, 0x00, 0x02)
                            val nlenResp = isoDep.transceive(readNlen)
                            if (nlenResp.size < 4 || !isStatusOk(nlenResp)) {
                                emitFailureDebounced("Hold phones closer and try again")
                                return@enableReaderMode
                            }
                            val nlen = ((nlenResp[0].toInt() and 0xFF) shl 8) or (nlenResp[1].toInt() and 0xFF)
                            if (nlen !in 1..65535) {
                                emitFailureDebounced("Could not read card data")
                                return@enableReaderMode
                            }

                            var offset = 2
                            var remaining = nlen
                            val buf = ByteArrayOutputStream()
                            var aborted = false
                            while (remaining > 0) {
                                val chunk = minOf(remaining, 240)
                                val readChunk = byteArrayOf(
                                    0x00, 0xB0.toByte(),
                                    ((offset shr 8) and 0xFF).toByte(),
                                    (offset and 0xFF).toByte(),
                                    (chunk and 0xFF).toByte()
                                )
                                val resp = isoDep.transceive(readChunk)
                                if (resp.size >= 2 && isStatusOk(resp)) {
                                    val dataLen = resp.size - 2
                                    if (dataLen <= 0) {
                                        aborted = true
                                        break
                                    }
                                    buf.write(resp, 0, dataLen)
                                    offset += dataLen
                                    remaining -= dataLen
                                    TheDropeHceService.emitTransferEvent(
                                        TheDropeTransferEvent.Dropping(buf.size(), nlen)
                                    )
                                } else {
                                    aborted = true
                                    break
                                }
                            }

                            if (aborted || remaining > 0) {
                                emitFailureDebounced("Hold phones closer and try again")
                                return@enableReaderMode
                            }

                            val rawBytes = buf.toByteArray()
                            val parsed = runCatching {
                                extractCardFromNdef(NdefMessage(rawBytes))
                            }.getOrNull() ?: TheDropeStore.parseIncomingPayload(String(rawBytes, Charsets.UTF_8))
                            if (parsed != null) {
                                TheDropeHceService.emitTransferEvent(TheDropeTransferEvent.Received(parsed))
                                activity.runOnUiThread { onCardReceived(parsed) }
                            } else {
                                emitFailureDebounced("Unrecognized NFC card format")
                            }
                        } finally {
                            runCatching { isoDep.close() }
                        }
                    } else if (attemptedRead) {
                        emitFailureDebounced("No The-Drope card found on tag")
                    }
                } catch (_: Exception) {
                    if (attemptedRead) {
                        emitFailureDebounced("Hold phones closer and try again")
                    }
                }
            }, flags, null)
        }
    }

    private fun isStatusOk(response: ByteArray): Boolean =
        response.size >= 2 && response[response.size - 2] == 0x90.toByte()

    fun stopBroadcastAndReader(activity: Activity) {
        val adapter = runCatching { NfcAdapter.getDefaultAdapter(activity) }.getOrNull()
        if (adapter != null) {
            runCatching { adapter.disableReaderMode(activity) }
            runCatching { CardEmulation.getInstance(adapter).unsetPreferredService(activity) }
        }
        TheDropeHceService.clearVCard()
    }

    private fun extractCardFromNdef(msg: NdefMessage?): ReceivedDropCard? {
        if (msg == null) return null
        for (rec in msg.records) {
            val payload = rec.payload ?: continue
            val text = String(payload, Charsets.UTF_8)
            val cleaned = when {
                text.contains("BEGIN:VCARD", ignoreCase = true) ->
                    text.substring(text.indexOf("BEGIN:VCARD", ignoreCase = true))
                text.contains("#v=") -> text
                else -> text
            }
            val parsed = TheDropeStore.parseIncomingPayload(cleaned)
            if (parsed != null) return parsed
        }
        return null
    }

    fun generateQrBitmap(content: String, sizePx: Int = 512): Bitmap? = runCatching {
        if (content.isBlank()) return@runCatching null
        val hints = mapOf(
            EncodeHintType.ERROR_CORRECTION to ErrorCorrectionLevel.M,
            EncodeHintType.MARGIN to 1
        )
        val matrix = QRCodeWriter().encode(content, BarcodeFormat.QR_CODE, sizePx, sizePx, hints)
        val bmp = Bitmap.createBitmap(sizePx, sizePx, Bitmap.Config.ARGB_8888)
        for (x in 0 until sizePx) {
            for (y in 0 until sizePx) {
                bmp.setPixel(x, y, if (matrix.get(x, y)) Color.BLACK else Color.WHITE)
            }
        }
        bmp
    }.getOrNull()

    fun generateBarcodeBitmap(content: String, widthPx: Int = 600, heightPx: Int = 110): Bitmap? = runCatching {
        val safe = content.filter { it.code in 32..126 }.take(32).ifBlank { "THE-DROPE" }
        val matrix = MultiFormatWriter().encode(safe, BarcodeFormat.CODE_128, widthPx, heightPx)
        val bmp = Bitmap.createBitmap(widthPx, heightPx, Bitmap.Config.ARGB_8888)
        for (x in 0 until widthPx) {
            val col = if (matrix.get(x, 0)) Color.BLACK else Color.WHITE
            for (y in 0 until heightPx) {
                bmp.setPixel(x, y, col)
            }
        }
        bmp
    }.getOrNull()
}
