package com.modiprincekr.thedialer.controller

import android.net.Uri
import android.os.ParcelFileDescriptor
import java.io.File

/**
 * Handle to a live Shizuku UserService PCM capture pipe ("SPCM" stream).
 */
class ShizukuPcmStream(
    val readPipe: ParcelFileDescriptor,
    private val onStop: () -> Unit
) {
    fun stop() {
        runCatching { onStop() }
        runCatching { readPipe.close() }
    }
}

/**
 * Output target for WhatsApp Video Call MP4 recordings inside the app's Call Recordings storage.
 */
data class VideoRecordingOutput(
    val uri: Uri,
    val descriptor: ParcelFileDescriptor,
    val displayName: String,
    val directFile: File?
)
