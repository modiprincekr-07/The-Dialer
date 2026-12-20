package com.modiprincekr.thedialer.thedrope

import android.nfc.NdefMessage
import android.nfc.NdefRecord
import android.nfc.cardemulation.HostApduService
import android.os.Bundle
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.launch

/**
 * Real NFC handshake events emitted by [TheDropeHceService] and [TheDropeNfcManager].
 */
sealed class TheDropeTransferEvent {
    data object Connecting : TheDropeTransferEvent()
    data class Dropping(val bytesTransferred: Int, val totalBytes: Int) : TheDropeTransferEvent()
    data class Sent(val totalBytes: Int) : TheDropeTransferEvent()
    data class Received(val card: ReceivedDropCard) : TheDropeTransferEvent()
    data class Failed(val message: String) : TheDropeTransferEvent()
}

/**
 * Standards-compliant NFC Forum Type 4 Tag Host Card Emulation (HCE) service for The-Drope.
 *
 * Uses AID `D2760000850101`, Capability Container `E103`, and NDEF file `E104` — matching
 * standard Android/iPhone NFC readers as well as `sameerasw/MeDrop` (MIT License).
 */
class TheDropeHceService : HostApduService() {

    companion object {
        private val SELECT_AID_PREFIX = byteArrayOf(0x00, 0xA4.toByte(), 0x04, 0x00)
        private val NDEF_AID = byteArrayOf(
            0xD2.toByte(), 0x76, 0x00, 0x00, 0x85.toByte(), 0x01, 0x01
        )
        private val SW_OK = byteArrayOf(0x90.toByte(), 0x00)
        private val SW_UNKNOWN_CMD = byteArrayOf(0x00, 0x00)
        private val SW_FILE_NOT_FOUND = byteArrayOf(0x6A.toByte(), 0x82.toByte())

        private val CC_FILE_ID = byteArrayOf(0xE1.toByte(), 0x03)
        private val NDEF_FILE_ID = byteArrayOf(0xE1.toByte(), 0x04)

        private val CC_CONTENT = byteArrayOf(
            0x00, 0x0F,
            0x20,
            0x00, 0xFF.toByte(),
            0x00, 0xFF.toByte(),
            0x04, 0x06,
            0xE1.toByte(), 0x04,
            0x7F, 0xFF.toByte(),
            0x00,
            0xFF.toByte()
        )

        private val NDEF_AID_FCI = byteArrayOf(
            0x6F.toByte(), 0x10,
            0x84.toByte(), 0x07,
            0xD2.toByte(), 0x76, 0x00, 0x00, 0x85.toByte(), 0x01, 0x01,
            0xA5.toByte(), 0x05,
            0x50.toByte(), 0x03,
            0x4E, 0x46, 0x43
        )

        @Volatile
        var pendingNdefFileBytes: ByteArray? = null

        val isTransferActive = MutableStateFlow(false)

        private val _transferEvents = MutableSharedFlow<TheDropeTransferEvent>(
            replay = 0,
            extraBufferCapacity = 16
        )
        val transferEvents: SharedFlow<TheDropeTransferEvent> = _transferEvents.asSharedFlow()

        fun emitTransferEvent(event: TheDropeTransferEvent) {
            _transferEvents.tryEmit(event)
        }

        fun prepareVCard(vcardString: String) {
            val vCardBytes = vcardString.toByteArray(Charsets.UTF_8)
            val record = NdefRecord.createMime("text/vcard", vCardBytes)
            val message = NdefMessage(arrayOf(record))
            val ndefBytes = message.toByteArray()
            val nlen = byteArrayOf(
                ((ndefBytes.size shr 8) and 0xFF).toByte(),
                (ndefBytes.size and 0xFF).toByte()
            )
            pendingNdefFileBytes = nlen + ndefBytes
        }

        fun clearVCard() {
            pendingNdefFileBytes = null
            isTransferActive.value = false
        }
    }

    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private var selectedFile: ByteArray? = null
    private var isServingNdefFile = false
    private var maxNdefOffsetServed = 0
    private var ndefTransferCompleted = false
    private var resetJob: Job? = null

    override fun onCreate() {
        super.onCreate()
        if (pendingNdefFileBytes == null) {
            val profile = TheDropeStore.loadProfile(this)
            if (profile.name.isNotBlank() || profile.phoneNumber.isNotBlank()) {
                prepareVCard(profile.toVCard(includePhoto = false))
            }
        }
    }

    override fun processCommandApdu(commandApdu: ByteArray, extras: Bundle?): ByteArray {
        if (commandApdu.size < 4) return SW_UNKNOWN_CMD
        return when {
            isSelectAid(commandApdu) -> {
                resetSessionFlags()
                NDEF_AID_FCI + SW_OK
            }
            isSelectFile(commandApdu) -> {
                if (commandApdu.size < 7) return SW_FILE_NOT_FOUND
                val fileId = commandApdu.copyOfRange(5, 7)
                when {
                    fileId.contentEquals(CC_FILE_ID) -> {
                        selectedFile = CC_CONTENT
                        isServingNdefFile = false
                        SW_OK
                    }
                    fileId.contentEquals(NDEF_FILE_ID) -> {
                        val payload = pendingNdefFileBytes
                        selectedFile = payload
                        if (payload != null && payload.size > 2) {
                            isServingNdefFile = true
                            maxNdefOffsetServed = 0
                            ndefTransferCompleted = false
                            isTransferActive.value = true
                            emitTransferEvent(TheDropeTransferEvent.Connecting)
                            SW_OK
                        } else {
                            isServingNdefFile = false
                            SW_FILE_NOT_FOUND
                        }
                    }
                    else -> SW_FILE_NOT_FOUND
                }
            }
            isReadBinary(commandApdu) -> {
                val data = selectedFile ?: return SW_FILE_NOT_FOUND
                val offset = ((commandApdu[2].toInt() and 0xFF) shl 8) or (commandApdu[3].toInt() and 0xFF)
                val length = when {
                    commandApdu.size == 5 -> (commandApdu[4].toInt() and 0xFF).let { if (it == 0) 256 else it }
                    commandApdu.size >= 7 && commandApdu[4] == 0x00.toByte() -> {
                        (((commandApdu[5].toInt() and 0xFF) shl 8) or (commandApdu[6].toInt() and 0xFF))
                            .let { if (it == 0) 65536 else it }
                    }
                    commandApdu.size >= 5 -> (commandApdu[4].toInt() and 0xFF).let { if (it == 0) 256 else it }
                    else -> return SW_UNKNOWN_CMD
                }

                if (offset >= data.size) return SW_FILE_NOT_FOUND
                val end = minOf(offset + length, data.size)

                if (isServingNdefFile && data === pendingNdefFileBytes) {
                    isTransferActive.value = true
                    maxNdefOffsetServed = maxOf(maxNdefOffsetServed, end)

                    if (data.size > 2 && end >= data.size) {
                        if (!ndefTransferCompleted) {
                            ndefTransferCompleted = true
                            emitTransferEvent(TheDropeTransferEvent.Sent(data.size - 2))
                        }
                        scheduleTransferIdleReset(1600L)
                    } else if (data.size > 2) {
                        val sentSoFar = (maxNdefOffsetServed - 2).coerceAtLeast(0)
                        emitTransferEvent(TheDropeTransferEvent.Dropping(sentSoFar, data.size - 2))
                        scheduleTransferIdleReset(1400L)
                    }
                }

                data.copyOfRange(offset, end) + SW_OK
            }
            else -> SW_UNKNOWN_CMD
        }
    }

    override fun onDeactivated(reason: Int) {
        val abortedMidRead = isServingNdefFile && !ndefTransferCompleted && maxNdefOffsetServed > 0
        resetSessionFlags()
        if (abortedMidRead) {
            emitTransferEvent(TheDropeTransferEvent.Failed("Hold phones closer and try again"))
        }
        scheduleTransferIdleReset(if (abortedMidRead) 500L else 350L)
    }

    override fun onDestroy() {
        resetJob?.cancel()
        serviceScope.cancel()
        super.onDestroy()
    }

    private fun resetSessionFlags() {
        selectedFile = null
        isServingNdefFile = false
        maxNdefOffsetServed = 0
        ndefTransferCompleted = false
    }

    private fun scheduleTransferIdleReset(delayMs: Long) {
        resetJob?.cancel()
        resetJob = serviceScope.launch {
            delay(delayMs)
            isTransferActive.value = false
        }
    }

    private fun isSelectAid(apdu: ByteArray): Boolean {
        if (apdu.size < SELECT_AID_PREFIX.size + NDEF_AID.size + 1) return false
        for (i in SELECT_AID_PREFIX.indices) {
            if (apdu[i] != SELECT_AID_PREFIX[i]) return false
        }
        val aidLen = apdu[4].toInt() and 0xFF
        if (aidLen != NDEF_AID.size) return false
        for (i in NDEF_AID.indices) {
            if (apdu[5 + i] != NDEF_AID[i]) return false
        }
        return true
    }

    private fun isSelectFile(apdu: ByteArray): Boolean =
        apdu.size >= 7 &&
            apdu[0] == 0x00.toByte() &&
            apdu[1] == 0xA4.toByte() &&
            apdu[2] == 0x00.toByte() &&
            (apdu[3] == 0x0C.toByte() || apdu[3] == 0x00.toByte()) &&
            apdu[4] == 0x02.toByte()

    private fun isReadBinary(apdu: ByteArray): Boolean =
        apdu.size >= 5 && apdu[0] == 0x00.toByte() && apdu[1] == 0xB0.toByte()
}
