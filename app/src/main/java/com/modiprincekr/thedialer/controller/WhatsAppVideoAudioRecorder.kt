package com.modiprincekr.thedialer.controller

import android.Manifest
import android.annotation.SuppressLint
import android.content.Context
import android.content.pm.PackageManager
import android.hardware.display.DisplayManager
import android.hardware.display.VirtualDisplay
import android.media.AudioFormat
import android.media.AudioRecord
import android.media.MediaCodec
import android.media.MediaCodecInfo
import android.media.MediaFormat
import android.media.MediaMuxer
import android.media.MediaRecorder
import android.media.projection.MediaProjection
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.os.Process
import android.view.Surface
import android.view.WindowManager
import androidx.core.content.ContextCompat
import java.io.BufferedInputStream
import java.io.DataInputStream
import java.io.EOFException
import java.io.FileInputStream
import java.io.IOException
import java.nio.ByteBuffer
import java.util.concurrent.atomic.AtomicBoolean
import kotlin.math.abs

/**
 * Records WhatsApp Video Call screen video via [MediaProjection] -> [VirtualDisplay] -> hardware
 * H.264 [MediaCodec] paired with two-way Shizuku [ShellService] PCM audio ("SPCM" pipe) encoded
 * to AAC-LC [MediaCodec] and muxed into a single `.mp4` file via [MediaMuxer].
 *
 * Falls back gracefully to single-stream `VOICE_RECOGNITION` or video-only if Shizuku is
 * unavailable or disconnects, without dual-mic contention or crashing.
 */
class WhatsAppVideoAudioRecorder(
    private val context: Context,
    private val mediaProjection: MediaProjection,
    private val output: VideoRecordingOutput,
    private val shizukuStream: ShizukuPcmStream?,
    private val onStatusMessage: (String) -> Unit = {},
    private val onProjectionStopped: () -> Unit = {}
) {
    companion object {
        private const val PCM_STREAM_MAGIC = 0x5350434D // "SPCM"
        private const val AAC_SAMPLES_PER_FRAME = 1024
        private const val VIDEO_FPS = 30
        private const val VIDEO_IFRAME_INTERVAL_SEC = 1
        private const val VIDEO_BITRATE_1080P = 5_000_000
        private const val VIDEO_BITRATE_720P = 3_000_000
        private const val TIMEOUT_US = 10_000L
        private const val THREAD_JOIN_MS = 2_000L
    }

    private val isRunning = AtomicBoolean(false)
    private val isStopping = AtomicBoolean(false)
    private val muxerLock = Object()

    @Volatile private var videoCodec: MediaCodec? = null
    @Volatile private var audioCodec: MediaCodec? = null
    @Volatile private var inputSurface: Surface? = null
    @Volatile private var virtualDisplay: VirtualDisplay? = null
    @Volatile private var muxer: MediaMuxer? = null

    @Volatile private var activeShizukuStream: ShizukuPcmStream? = shizukuStream
    @Volatile private var fallbackMicRecord: AudioRecord? = null

    private var videoTrackIndex = -1
    private var audioTrackIndex = -1
    @Volatile private var expectAudioTrack = false
    @Volatile private var muxerStarted = false

    @Volatile private var videoEosSeen = false
    @Volatile private var audioEosSeen = false
    @Volatile private var videoStopAbort = false
    @Volatile private var audioStopAbort = false

    @Volatile
    var hasWrittenSamples: Boolean = false
        private set

    private var sessionBaseUs: Long = 0L

    private var videoDrainThread: Thread? = null
    private var audioFeedThread: Thread? = null
    private var audioDrainThread: Thread? = null

    private var projectionCallbackRegistered = false
    private val projectionCallback = object : MediaProjection.Callback() {
        override fun onStop() {
            if (isRunning.get() && !isStopping.get()) {
                onStatusMessage("Screen capture stopped by system")
                onProjectionStopped()
            }
        }
    }

    fun start(): Boolean {
        if (!isRunning.compareAndSet(false, true)) return false
        sessionBaseUs = System.nanoTime() / 1000L
        return try {
            val (rawW, rawH, dpi) = resolveDisplayMetrics()

            muxer = MediaMuxer(output.descriptor.fileDescriptor, MediaMuxer.OutputFormat.MUXER_OUTPUT_MPEG_4)

            // Android 14+ requires registering a MediaProjection.Callback before createVirtualDisplay().
            mediaProjection.registerCallback(projectionCallback, Handler(Looper.getMainLooper()))
            projectionCallbackRegistered = true

            val (vCodec, encWidth, encHeight) = configureVideoCodec(rawW, rawH)
            videoCodec = vCodec
            inputSurface = vCodec.createInputSurface()
            vCodec.start()

            virtualDisplay = mediaProjection.createVirtualDisplay(
                "WhatsAppScreenRecording",
                encWidth,
                encHeight,
                dpi,
                DisplayManager.VIRTUAL_DISPLAY_FLAG_AUTO_MIRROR,
                inputSurface,
                null,
                null
            )

            setupAudioTrack()

            videoDrainThread = Thread({
                drainVideoCodec(vCodec)
            }, "WaVideoDrain").apply { start() }

            audioCodec?.let { aCodec ->
                audioDrainThread = Thread({
                    drainAudioCodec(aCodec)
                }, "WaAudioDrain").apply { start() }
                audioFeedThread?.start()
            }
            true
        } catch (_: Throwable) {
            stop()
            false
        }
    }

    private fun resolveDisplayMetrics(): Triple<Int, Int, Int> {
        val dm = context.resources.displayMetrics
        val dpi = dm.densityDpi
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            val wm = context.getSystemService(Context.WINDOW_SERVICE) as? WindowManager
            val bounds = wm?.maximumWindowMetrics?.bounds
            if (bounds != null && bounds.width() > 0 && bounds.height() > 0) {
                return Triple(bounds.width(), bounds.height(), dpi)
            }
        }
        return Triple(dm.widthPixels, dm.heightPixels, dpi)
    }

    private fun computeScaledEvenSize(rawW: Int, rawH: Int, maxShort: Float, maxLong: Float): Pair<Int, Int> {
        val shortSide = minOf(rawW, rawH).toFloat().coerceAtLeast(1f)
        val longSide = maxOf(rawW, rawH).toFloat().coerceAtLeast(1f)
        val scale = minOf(1f, maxShort / shortSide, maxLong / longSide)
        val w = (((rawW * scale).toInt()) and 1.inv()).coerceAtLeast(320)
        val h = (((rawH * scale).toInt()) and 1.inv()).coerceAtLeast(320)
        return Pair(w, h)
    }

    private fun configureVideoCodec(rawW: Int, rawH: Int): Triple<MediaCodec, Int, Int> {
        val tiers = listOf(
            Triple(1080f, 1920f, VIDEO_BITRATE_1080P),
            Triple(720f, 1280f, VIDEO_BITRATE_720P)
        )
        var lastError: Throwable? = null
        for ((maxShort, maxLong, bitrate) in tiers) {
            val (w, h) = computeScaledEvenSize(rawW, rawH, maxShort, maxLong)
            var candidate: MediaCodec? = null
            try {
                val format = MediaFormat.createVideoFormat(MediaFormat.MIMETYPE_VIDEO_AVC, w, h).apply {
                    setInteger(MediaFormat.KEY_COLOR_FORMAT, MediaCodecInfo.CodecCapabilities.COLOR_FormatSurface)
                    setInteger(MediaFormat.KEY_BIT_RATE, bitrate)
                    setInteger(MediaFormat.KEY_FRAME_RATE, VIDEO_FPS)
                    setInteger(MediaFormat.KEY_I_FRAME_INTERVAL, VIDEO_IFRAME_INTERVAL_SEC)
                }
                candidate = MediaCodec.createEncoderByType(MediaFormat.MIMETYPE_VIDEO_AVC)
                candidate.configure(format, null, null, MediaCodec.CONFIGURE_FLAG_ENCODE)
                return Triple(candidate, w, h)
            } catch (t: Throwable) {
                lastError = t
                runCatching { candidate?.release() }
            }
        }
        throw lastError ?: IllegalStateException("Unable to configure AVC video encoder")
    }

    @SuppressLint("MissingPermission")
    private fun setupAudioTrack() {
        val stream = activeShizukuStream
        if (stream != null) {
            try {
                val dataIn = DataInputStream(
                    BufferedInputStream(FileInputStream(stream.readPipe.fileDescriptor), 16 * 1024)
                )
                val magic = dataIn.readInt()
                if (magic != PCM_STREAM_MAGIC) {
                    throw IOException("Unexpected SPCM magic 0x${Integer.toHexString(magic)}")
                }
                val sampleRate = dataIn.readInt()
                val channelCount = dataIn.readInt()
                dataIn.readInt() // audioSource diagnostic
                if (sampleRate !in 8000..48000 || channelCount !in 1..2) {
                    throw IOException("Unsupported SPCM stream params rate=$sampleRate ch=$channelCount")
                }

                val aCodec = createAacEncoder(sampleRate, channelCount)
                audioCodec = aCodec
                expectAudioTrack = true
                audioFeedThread = Thread({
                    try {
                        Process.setThreadPriority(Process.THREAD_PRIORITY_URGENT_AUDIO)
                    } catch (_: Throwable) {}
                    feedAacFromPipe(aCodec, dataIn, sampleRate, channelCount)
                }, "WaShizukuAudioFeed")
                return
            } catch (_: Throwable) {
                runCatching { stream.stop() }
                activeShizukuStream = null
                onStatusMessage("Shizuku audio unavailable — falling back to microphone")
            }
        } else {
            onStatusMessage("Shizuku disconnected — falling back to microphone")
        }

        // Graceful fallback: single-stream VOICE_RECOGNITION (avoids VOICE_COMMUNICATION contention).
        val hasMicPerm = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.RECORD_AUDIO
        ) == PackageManager.PERMISSION_GRANTED
        if (!hasMicPerm) {
            expectAudioTrack = false
            onStatusMessage("Microphone permission missing — recording video only")
            return
        }

        var micRecord: AudioRecord? = null
        var chosenRate = 48_000
        for (rate in intArrayOf(48_000, 16_000)) {
            val minBuf = AudioRecord.getMinBufferSize(
                rate,
                AudioFormat.CHANNEL_IN_MONO,
                AudioFormat.ENCODING_PCM_16BIT
            )
            if (minBuf <= 0) continue

            val ringBufferSize = maxOf(minBuf * 4, 8192).let {
                if ((it and 1) != 0) it + 1 else it
            }
            val candidate = try {
                AudioRecord.Builder()
                    .setAudioSource(MediaRecorder.AudioSource.VOICE_RECOGNITION)
                    .setAudioFormat(
                        AudioFormat.Builder()
                            .setSampleRate(rate)
                            .setChannelMask(AudioFormat.CHANNEL_IN_MONO)
                            .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                            .build()
                    )
                    .setBufferSizeInBytes(ringBufferSize)
                    .build()
            } catch (_: Throwable) {
                null
            }
            if (candidate != null && candidate.state == AudioRecord.STATE_INITIALIZED) {
                try {
                    candidate.startRecording()
                    if (candidate.recordingState == AudioRecord.RECORDSTATE_RECORDING) {
                        micRecord = candidate
                        chosenRate = rate
                        break
                    }
                } catch (_: Throwable) {}
            }
            runCatching { candidate?.stop() }
            runCatching { candidate?.release() }
        }

        if (micRecord == null) {
            expectAudioTrack = false
            onStatusMessage("Audio capture unavailable — recording video only")
            return
        }

        try {
            val aCodec = createAacEncoder(chosenRate, 1)
            fallbackMicRecord = micRecord
            audioCodec = aCodec
            expectAudioTrack = true
            audioFeedThread = Thread({
                try {
                    Process.setThreadPriority(Process.THREAD_PRIORITY_URGENT_AUDIO)
                } catch (_: Throwable) {}
                feedAacFromAudioRecord(aCodec, micRecord, chosenRate)
            }, "WaFallbackAudioFeed")
        } catch (_: Throwable) {
            expectAudioTrack = false
            runCatching { micRecord.stop() }
            runCatching { micRecord.release() }
            fallbackMicRecord = null
            onStatusMessage("Audio encoder unavailable — recording video only")
        }
    }

    private fun createAacEncoder(sampleRate: Int, channelCount: Int): MediaCodec {
        val frameBytes = AAC_SAMPLES_PER_FRAME * 2 * channelCount
        val bitRate = if (sampleRate >= 44_100) 96_000 else 48_000
        val aFormat = MediaFormat.createAudioFormat(MediaFormat.MIMETYPE_AUDIO_AAC, sampleRate, channelCount).apply {
            setInteger(MediaFormat.KEY_AAC_PROFILE, MediaCodecInfo.CodecProfileLevel.AACObjectLC)
            setInteger(MediaFormat.KEY_BIT_RATE, bitRate)
            setInteger(MediaFormat.KEY_MAX_INPUT_SIZE, maxOf(frameBytes * 4, 8192))
        }
        return MediaCodec.createEncoderByType(MediaFormat.MIMETYPE_AUDIO_AAC).apply {
            configure(aFormat, null, null, MediaCodec.CONFIGURE_FLAG_ENCODE)
            start()
        }
    }

    private fun feedAacFromPipe(
        aCodec: MediaCodec,
        dataIn: DataInputStream,
        sampleRate: Int,
        channelCount: Int
    ) {
        try {
            feedAacLoop(aCodec, sampleRate, channelCount) { buf, off, len ->
                if (!isRunning.get()) -1 else dataIn.read(buf, off, len)
            }
        } catch (_: EOFException) {
        } catch (_: Throwable) {
        } finally {
            runCatching { dataIn.close() }
        }
    }

    private fun feedAacFromAudioRecord(
        aCodec: MediaCodec,
        record: AudioRecord,
        sampleRate: Int
    ) {
        try {
            feedAacLoop(aCodec, sampleRate, 1) { buf, off, len ->
                if (!isRunning.get()) -1
                else {
                    val n = record.read(buf, off, len, AudioRecord.READ_BLOCKING)
                    if (n < 0) -1 else n
                }
            }
        } finally {
            runCatching { record.stop() }
            runCatching { record.release() }
            fallbackMicRecord = null
        }
    }

    private fun feedAacLoop(
        aCodec: MediaCodec,
        sampleRate: Int,
        channelCount: Int,
        readBlock: (ByteArray, Int, Int) -> Int
    ) {
        val bytesPerSample = 2 * channelCount
        val frameBytes = AAC_SAMPLES_PER_FRAME * bytesPerSample
        val frameBuf = ByteArray(frameBytes)
        var accumulated = 0
        var totalSamples = 0L
        var clockOffsetUs: Long? = null
        var lastInputPtsUs = -1L

        while (isRunning.get() && !Thread.currentThread().isInterrupted) {
            val n = try {
                readBlock(frameBuf, accumulated, frameBytes - accumulated)
            } catch (_: Throwable) {
                -1
            }
            if (n < 0) break
            if (n == 0) continue

            accumulated += n
            if (accumulated < frameBytes) continue

            val wallRelUs = ((System.nanoTime() / 1000L) - sessionBaseUs).coerceAtLeast(0L)
            val sampleClockUs = (totalSamples * 1_000_000L) / sampleRate
            val curOffset = clockOffsetUs
            val anchorOffset = if (curOffset == null || abs(wallRelUs - (sampleClockUs + curOffset)) > 40_000L) {
                (wallRelUs - sampleClockUs).also { clockOffsetUs = it }
            } else {
                curOffset
            }
            val ptsUs = maxOf(sampleClockUs + anchorOffset, lastInputPtsUs + 1L)

            if (queueAudioInput(aCodec, frameBuf, frameBytes, ptsUs)) {
                lastInputPtsUs = ptsUs
                totalSamples += frameBytes / bytesPerSample
            }
            accumulated = 0
        }

        val alignedTail = accumulated - (accumulated % bytesPerSample)
        if (alignedTail > 0) {
            val ptsUs = maxOf((System.nanoTime() / 1000L) - sessionBaseUs, lastInputPtsUs + 1L)
            if (queueAudioInput(aCodec, frameBuf, alignedTail, ptsUs)) {
                lastInputPtsUs = ptsUs
            }
        }

        var eosQueued = false
        for (attempt in 0 until 10) {
            val eosIdx = runCatching { aCodec.dequeueInputBuffer(50_000L) }.getOrDefault(-1)
            if (eosIdx >= 0) {
                val eosPts = maxOf((System.nanoTime() / 1000L) - sessionBaseUs, lastInputPtsUs + 1L)
                eosQueued = runCatching {
                    aCodec.queueInputBuffer(eosIdx, 0, 0, eosPts, MediaCodec.BUFFER_FLAG_END_OF_STREAM)
                    true
                }.getOrDefault(false)
                if (eosQueued) break
            }
        }
        if (!eosQueued) {
            audioStopAbort = true
            releaseAudioTrackWaitIfNeverAdded()
        }
    }

    private fun queueAudioInput(
        aCodec: MediaCodec,
        pcm: ByteArray,
        length: Int,
        ptsUs: Long
    ): Boolean {
        val idx = try {
            aCodec.dequeueInputBuffer(TIMEOUT_US)
        } catch (_: Throwable) {
            return false
        }
        if (idx < 0) return false
        val buf = aCodec.getInputBuffer(idx) ?: return false
        buf.clear()
        buf.put(pcm, 0, length)
        return try {
            aCodec.queueInputBuffer(idx, 0, length, ptsUs, 0)
            true
        } catch (_: Throwable) {
            false
        }
    }

    private fun releaseAudioTrackWaitIfNeverAdded() {
        synchronized(muxerLock) {
            if (audioTrackIndex == -1 && expectAudioTrack) {
                expectAudioTrack = false
                if (!muxerStarted && videoTrackIndex != -1) {
                    runCatching {
                        muxer?.start()
                        muxerStarted = true
                    }
                }
                muxerLock.notifyAll()
            }
        }
    }

    private fun drainVideoCodec(vCodec: MediaCodec) {
        val info = MediaCodec.BufferInfo()
        var videoOffsetUs: Long? = null
        var lastWrittenVideoPtsUs = -1L

        while (true) {
            val outIndex = try {
                vCodec.dequeueOutputBuffer(info, TIMEOUT_US)
            } catch (_: Throwable) {
                break
            }
            when {
                outIndex == MediaCodec.INFO_TRY_AGAIN_LATER -> {
                    if (videoEosSeen || videoStopAbort) break
                }
                outIndex == MediaCodec.INFO_OUTPUT_FORMAT_CHANGED -> {
                    onOutputFormatChanged(vCodec.outputFormat, isAudio = false)
                }
                outIndex >= 0 -> {
                    val encodedData = try {
                        vCodec.getOutputBuffer(outIndex)
                    } catch (_: Throwable) {
                        null
                    }
                    val isConfig = (info.flags and MediaCodec.BUFFER_FLAG_CODEC_CONFIG) != 0
                    if (encodedData != null && !isConfig && info.size > 0) {
                        val offset = videoOffsetUs ?: run {
                            val wallNowUs = System.nanoTime() / 1000L
                            val computed = if (abs(info.presentationTimeUs - wallNowUs) < 5_000_000L) {
                                sessionBaseUs
                            } else {
                                info.presentationTimeUs - (wallNowUs - sessionBaseUs).coerceAtLeast(0L)
                            }
                            videoOffsetUs = computed
                            computed
                        }
                        val normalizedPts = maxOf((info.presentationTimeUs - offset).coerceAtLeast(0L), lastWrittenVideoPtsUs + 1L)
                        lastWrittenVideoPtsUs = normalizedPts
                        info.presentationTimeUs = normalizedPts

                        writeSampleWhenMuxerReady(isAudio = false, encodedData, info)
                    }
                    runCatching { vCodec.releaseOutputBuffer(outIndex, false) }
                    if ((info.flags and MediaCodec.BUFFER_FLAG_END_OF_STREAM) != 0) {
                        videoEosSeen = true
                        break
                    }
                }
            }
        }
    }

    private fun drainAudioCodec(aCodec: MediaCodec) {
        val info = MediaCodec.BufferInfo()
        var lastWrittenAudioPtsUs = -1L

        try {
            while (true) {
                val outIndex = try {
                    aCodec.dequeueOutputBuffer(info, TIMEOUT_US)
                } catch (_: Throwable) {
                    break
                }
                when {
                    outIndex == MediaCodec.INFO_TRY_AGAIN_LATER -> {
                        if (audioEosSeen || audioStopAbort) break
                    }
                    outIndex == MediaCodec.INFO_OUTPUT_FORMAT_CHANGED -> {
                        onOutputFormatChanged(aCodec.outputFormat, isAudio = true)
                    }
                    outIndex >= 0 -> {
                        val encodedData = try {
                            aCodec.getOutputBuffer(outIndex)
                        } catch (_: Throwable) {
                            null
                        }
                        val isConfig = (info.flags and MediaCodec.BUFFER_FLAG_CODEC_CONFIG) != 0
                        if (encodedData != null && !isConfig && info.size > 0) {
                            val normalizedPts = maxOf(info.presentationTimeUs.coerceAtLeast(0L), lastWrittenAudioPtsUs + 1L)
                            lastWrittenAudioPtsUs = normalizedPts
                            info.presentationTimeUs = normalizedPts

                            writeSampleWhenMuxerReady(isAudio = true, encodedData, info)
                        }
                        runCatching { aCodec.releaseOutputBuffer(outIndex, false) }
                        if ((info.flags and MediaCodec.BUFFER_FLAG_END_OF_STREAM) != 0) {
                            audioEosSeen = true
                            break
                        }
                    }
                }
            }
        } finally {
            releaseAudioTrackWaitIfNeverAdded()
        }
    }

    private fun onOutputFormatChanged(newFormat: MediaFormat, isAudio: Boolean) {
        synchronized(muxerLock) {
            val m = muxer ?: return
            if (isAudio) {
                if (audioTrackIndex == -1) audioTrackIndex = m.addTrack(newFormat)
            } else {
                if (videoTrackIndex == -1) videoTrackIndex = m.addTrack(newFormat)
            }
            val readyForVideo = videoTrackIndex != -1
            val readyForAudio = !expectAudioTrack || audioTrackIndex != -1
            if (!muxerStarted && readyForVideo && readyForAudio) {
                runCatching {
                    m.start()
                    muxerStarted = true
                }
                muxerLock.notifyAll()
            }
        }
    }

    private fun writeSampleWhenMuxerReady(
        isAudio: Boolean,
        encodedData: ByteBuffer,
        info: MediaCodec.BufferInfo
    ) {
        synchronized(muxerLock) {
            val deadlineMs = System.currentTimeMillis() + 1500L
            while (!muxerStarted && (isRunning.get() || !videoStopAbort) && System.currentTimeMillis() < deadlineMs) {
                try {
                    muxerLock.wait(50)
                } catch (_: InterruptedException) {
                    break
                }
            }
            if (muxerStarted) {
                val track = if (isAudio) audioTrackIndex else videoTrackIndex
                if (track >= 0) {
                    encodedData.position(info.offset)
                    encodedData.limit(info.offset + info.size)
                    try {
                        muxer?.writeSampleData(track, encodedData, info)
                        hasWrittenSamples = true
                    } catch (_: Throwable) {}
                }
            }
        }
    }

    fun stop() {
        if (!isStopping.compareAndSet(false, true)) return
        val wasRunning = isRunning.getAndSet(false)

        if (wasRunning) {
            runCatching { videoCodec?.signalEndOfInputStream() }
            runCatching { activeShizukuStream?.stop() }
            runCatching { fallbackMicRecord?.stop() }

            runCatching { audioFeedThread?.join(THREAD_JOIN_MS) }
            runCatching { audioDrainThread?.join(THREAD_JOIN_MS) }
            runCatching { videoDrainThread?.join(THREAD_JOIN_MS) }
        }

        audioStopAbort = true
        videoStopAbort = true
        synchronized(muxerLock) { muxerLock.notifyAll() }

        if (audioFeedThread?.isAlive == true) {
            runCatching { audioFeedThread?.interrupt() }
            runCatching { audioFeedThread?.join(300L) }
        }
        if (audioDrainThread?.isAlive == true) {
            runCatching { audioDrainThread?.join(300L) }
        }
        if (videoDrainThread?.isAlive == true) {
            runCatching { videoDrainThread?.join(300L) }
        }

        runCatching { virtualDisplay?.release() }
        virtualDisplay = null

        runCatching { videoCodec?.stop() }
        runCatching { videoCodec?.release() }
        videoCodec = null

        runCatching { audioCodec?.stop() }
        runCatching { audioCodec?.release() }
        audioCodec = null

        runCatching { inputSurface?.release() }
        inputSurface = null

        runCatching { activeShizukuStream?.stop() }
        activeShizukuStream = null

        runCatching { fallbackMicRecord?.stop() }
        runCatching { fallbackMicRecord?.release() }
        fallbackMicRecord = null

        if (projectionCallbackRegistered) {
            runCatching { mediaProjection.unregisterCallback(projectionCallback) }
            projectionCallbackRegistered = false
        }

        synchronized(muxerLock) {
            if (muxerStarted) {
                runCatching { muxer?.stop() }
            }
            runCatching { muxer?.release() }
            muxer = null
            muxerStarted = false
            videoTrackIndex = -1
            audioTrackIndex = -1
        }
    }
}
