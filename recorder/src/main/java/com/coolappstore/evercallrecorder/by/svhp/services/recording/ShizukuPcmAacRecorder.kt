/*
 * ShizuCallRecorder: FOSS Call recording powered through ADB/Shizuku!
 *  Copyright (C) 2026-present kitsumed (Med)
 *  This software is licensed under the GNU General Public License v3 or later, with additional terms as permitted under Section 7.
 *  The full license text is available in the LICENSE file at the root of this project.
 *  This software is distributed WITHOUT ANY WARRANTY; without even the implied warranty of MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE.
 */

package com.coolappstore.evercallrecorder.by.svhp.services.recording

import android.annotation.SuppressLint
import android.media.AudioFormat
import android.media.AudioRecord
import android.media.MediaCodec
import android.media.MediaCodecInfo
import android.media.MediaFormat
import android.media.MediaMuxer
import android.media.MediaRecorder
import android.os.ParcelFileDescriptor
import android.os.Process
import com.coolappstore.evercallrecorder.by.svhp.utils.AppLogger
import java.io.BufferedInputStream
import java.io.Closeable
import java.io.DataInputStream
import java.io.EOFException
import java.io.FileDescriptor
import java.io.FileInputStream
import java.io.IOException
import java.nio.ByteBuffer
import java.util.concurrent.atomic.AtomicBoolean
import kotlin.math.abs

/**
 * Reads raw 16-bit mono PCM from Shizuku's [ShellService] pipe ("SPCM" stream) or a local
 * single-stream VOICE_RECOGNITION fallback, encodes to AAC-LC via [MediaCodec], and muxes
 * into a standards-compliant M4A container via [MediaMuxer].
 */
class ShizukuPcmAacRecorder(
    private val inputPfd: ParcelFileDescriptor?,
    private val outputFileDescriptor: FileDescriptor,
    private val outputDisplayPath: String,
    private val requestedBitRate: Int = 64_000,
    private val isPausedProvider: () -> Boolean = { false }
) : Closeable {

    companion object {
        private const val TAG = "SCR:ShizukuPcmAacRecorder"
        private const val PCM_STREAM_MAGIC = 0x5350434D // "SPCM"
        private const val AAC_SAMPLES_PER_FRAME = 1024
        private const val CODEC_TIMEOUT_US = 10_000L
        private const val DRAIN_JOIN_TIMEOUT_MS = 2_500L
    }

    private val running = AtomicBoolean(false)
    private val closed = AtomicBoolean(false)

    @Volatile
    private var localFallbackRecord: AudioRecord? = null

    @Volatile
    var hasWrittenSamples: Boolean = false
        private set

    @Volatile
    var sampleRateHz: Int = 48_000
        private set

    /**
     * Blocking loop that reads PCM, encodes AAC, and writes muxed M4A output until [stop]
     * is called or the pipe hits EOF. Must be invoked on an IO thread/coroutine.
     */
    fun run() {
        if (!running.compareAndSet(false, true)) return

        if (inputPfd != null) {
            runFromPipe(inputPfd)
        } else {
            runFromLocalMicFallback()
        }
    }

    private fun runFromPipe(pipePfd: ParcelFileDescriptor) {
        val dataIn = DataInputStream(BufferedInputStream(FileInputStream(pipePfd.fileDescriptor), 16 * 1024))
        try {
            val magic = dataIn.readInt()
            if (magic != PCM_STREAM_MAGIC) {
                throw IOException("Invalid PCM stream header magic: 0x${Integer.toHexString(magic)}")
            }
            val sampleRate = dataIn.readInt()
            val channelCount = dataIn.readInt()
            val audioSource = dataIn.readInt()

            if (sampleRate !in 8000..48000 || channelCount !in 1..2) {
                throw IOException("Unsupported PCM format: rate=$sampleRate channels=$channelCount")
            }

            sampleRateHz = sampleRate
            AppLogger.i(TAG, "Opened SPCM stream: rate=${sampleRate}Hz ch=$channelCount source=$audioSource -> '$outputDisplayPath'")

            encodeStreamLoop(
                sampleRate = sampleRate,
                channelCount = channelCount,
                readBlock = { buf, offset, len ->
                    val n = dataIn.read(buf, offset, len)
                    n
                }
            )
        } catch (_: EOFException) {
            AppLogger.d(TAG, "SPCM pipe reached EOF before/during header")
        } catch (e: Exception) {
            if (running.get()) {
                AppLogger.e(TAG, "Shizuku PCM pipe encoding failed: ${e.message}", e)
            } else {
                AppLogger.d(TAG, "Shizuku PCM pipe stopped: ${e.message}")
            }
        } finally {
            running.set(false)
            runCatching { dataIn.close() }
        }
    }

    @SuppressLint("MissingPermission")
    private fun runFromLocalMicFallback() {
        var record: AudioRecord? = null
        var chosenRate = 48_000
        try {
            Process.setThreadPriority(Process.THREAD_PRIORITY_URGENT_AUDIO)
        } catch (_: Throwable) {}

        try {
            for (rate in intArrayOf(48_000, 16_000)) {
                val minBuf = AudioRecord.getMinBufferSize(
                    rate,
                    AudioFormat.CHANNEL_IN_MONO,
                    AudioFormat.ENCODING_PCM_16BIT
                )
                if (minBuf <= 0) continue

                val bufferSize = maxOf(minBuf * 4, 8192).let {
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
                        .setBufferSizeInBytes(bufferSize)
                        .build()
                } catch (_: Throwable) {
                    null
                }
                if (candidate != null && candidate.state == AudioRecord.STATE_INITIALIZED) {
                    try {
                        candidate.startRecording()
                        if (candidate.recordingState == AudioRecord.RECORDSTATE_RECORDING) {
                            record = candidate
                            chosenRate = rate
                            break
                        }
                    } catch (_: Throwable) {}
                }
                runCatching { candidate?.stop() }
                runCatching { candidate?.release() }
            }

            val activeRecord = record ?: run {
                AppLogger.e(TAG, "Local VOICE_RECOGNITION fallback failed to initialize")
                return
            }
            localFallbackRecord = activeRecord
            sampleRateHz = chosenRate
            AppLogger.i(TAG, "Started local VOICE_RECOGNITION fallback at ${chosenRate}Hz -> '$outputDisplayPath'")

            encodeStreamLoop(
                sampleRate = chosenRate,
                channelCount = 1,
                readBlock = { buf, offset, len ->
                    if (!running.get()) -1
                    else {
                        val n = activeRecord.read(buf, offset, len, AudioRecord.READ_BLOCKING)
                        if (n < 0) -1 else n
                    }
                }
            )
        } catch (e: Exception) {
            AppLogger.e(TAG, "Local mic fallback failed: ${e.message}", e)
        } finally {
            running.set(false)
            runCatching { localFallbackRecord?.stop() }
            runCatching { localFallbackRecord?.release() }
            localFallbackRecord = null
        }
    }

    private fun encodeStreamLoop(
        sampleRate: Int,
        channelCount: Int,
        readBlock: (ByteArray, Int, Int) -> Int
    ) {
        val bytesPerSample = 2 * channelCount
        val frameBytes = AAC_SAMPLES_PER_FRAME * bytesPerSample
        val effectiveBitRate = maxOf(requestedBitRate, if (sampleRate >= 44_100) 64_000 else 32_000)

        var codec: MediaCodec? = null
        var muxer: MediaMuxer? = null
        var muxerStarted = false
        var audioTrackIndex = -1
        var drainThread: Thread? = null
        val eosSeen = AtomicBoolean(false)
        val eosNotQueuedAbort = AtomicBoolean(false)

        val muxerStateLock = Any()

        try {
            val aacFormat = MediaFormat.createAudioFormat(
                MediaFormat.MIMETYPE_AUDIO_AAC,
                sampleRate,
                channelCount
            ).apply {
                setInteger(MediaFormat.KEY_AAC_PROFILE, MediaCodecInfo.CodecProfileLevel.AACObjectLC)
                setInteger(MediaFormat.KEY_BIT_RATE, effectiveBitRate)
                setInteger(MediaFormat.KEY_MAX_INPUT_SIZE, maxOf(frameBytes * 4, 8192))
            }

            val encoder = MediaCodec.createEncoderByType(MediaFormat.MIMETYPE_AUDIO_AAC).apply {
                configure(aacFormat, null, null, MediaCodec.CONFIGURE_FLAG_ENCODE)
                start()
            }
            codec = encoder

            val outMuxer = MediaMuxer(outputFileDescriptor, MediaMuxer.OutputFormat.MUXER_OUTPUT_MPEG_4)
            muxer = outMuxer

            drainThread = Thread({
                val info = MediaCodec.BufferInfo()
                var lastMuxerPtsUs = -1L
                while (true) {
                    val outIdx = try {
                        encoder.dequeueOutputBuffer(info, CODEC_TIMEOUT_US)
                    } catch (_: Throwable) {
                        break
                    }
                    when {
                        outIdx == MediaCodec.INFO_TRY_AGAIN_LATER -> {
                            if (eosSeen.get() || eosNotQueuedAbort.get()) break
                        }
                        outIdx == MediaCodec.INFO_OUTPUT_FORMAT_CHANGED -> {
                            synchronized(muxerStateLock) {
                                if (audioTrackIndex == -1) {
                                    audioTrackIndex = outMuxer.addTrack(encoder.outputFormat)
                                    outMuxer.start()
                                    muxerStarted = true
                                }
                            }
                        }
                        outIdx >= 0 -> {
                            val encoded = try {
                                encoder.getOutputBuffer(outIdx)
                            } catch (_: Throwable) {
                                null
                            }
                            val isConfig = (info.flags and MediaCodec.BUFFER_FLAG_CODEC_CONFIG) != 0
                            if (encoded != null && !isConfig && info.size > 0) {
                                synchronized(muxerStateLock) {
                                    if (muxerStarted && audioTrackIndex >= 0) {
                                        if (info.presentationTimeUs <= lastMuxerPtsUs) {
                                            info.presentationTimeUs = lastMuxerPtsUs + 1L
                                        }
                                        lastMuxerPtsUs = info.presentationTimeUs
                                        encoded.position(info.offset)
                                        encoded.limit(info.offset + info.size)
                                        try {
                                            outMuxer.writeSampleData(audioTrackIndex, encoded, info)
                                            hasWrittenSamples = true
                                        } catch (e: Throwable) {
                                            AppLogger.w(TAG, "writeSampleData failed: ${e.message}")
                                        }
                                    }
                                }
                            }
                            try {
                                encoder.releaseOutputBuffer(outIdx, false)
                            } catch (_: Throwable) {}
                            if ((info.flags and MediaCodec.BUFFER_FLAG_END_OF_STREAM) != 0) {
                                eosSeen.set(true)
                                break
                            }
                        }
                    }
                }
            }, "PcmAacMuxerDrain").apply { start() }

            val frameBuf = ByteArray(frameBytes)
            var accumulated = 0
            val sessionStartUs = System.nanoTime() / 1000L
            var pausedStartUs = -1L
            var totalPausedUs = 0L
            var totalEncodedSamples = 0L
            var clockOffsetUs: Long? = null
            var lastInputPtsUs = -1L

            while (running.get() && !Thread.currentThread().isInterrupted) {
                val n = readBlock(frameBuf, accumulated, frameBytes - accumulated)
                if (n < 0) break
                if (n == 0) continue

                accumulated += n
                if (accumulated < frameBytes) continue

                val paused = isPausedProvider()
                val nowUs = System.nanoTime() / 1000L
                if (paused) {
                    if (pausedStartUs == -1L) pausedStartUs = nowUs
                    accumulated = 0
                    continue
                } else if (pausedStartUs != -1L) {
                    totalPausedUs += (nowUs - pausedStartUs).coerceAtLeast(0L)
                    pausedStartUs = -1L
                    clockOffsetUs = null // Re-anchor clock cleanly after unpausing
                }

                val wallRelUs = (nowUs - sessionStartUs - totalPausedUs).coerceAtLeast(0L)
                val sampleClockUs = (totalEncodedSamples * 1_000_000L) / sampleRate
                val currentOffset = clockOffsetUs
                val anchorOffset = if (currentOffset == null || abs(wallRelUs - (sampleClockUs + currentOffset)) > 40_000L) {
                    (wallRelUs - sampleClockUs).also { clockOffsetUs = it }
                } else {
                    currentOffset
                }
                val ptsUs = maxOf(sampleClockUs + anchorOffset, lastInputPtsUs + 1L)

                if (queuePcmFrame(encoder, frameBuf, frameBytes, ptsUs)) {
                    lastInputPtsUs = ptsUs
                    totalEncodedSamples += frameBytes / bytesPerSample
                }
                accumulated = 0
            }

            // Flush any partial final complete PCM sample(s) cleanly before EOS.
            val alignedTail = accumulated - (accumulated % bytesPerSample)
            if (alignedTail > 0 && !isPausedProvider()) {
                val ptsUs = maxOf((System.nanoTime() / 1000L) - sessionStartUs - totalPausedUs, lastInputPtsUs + 1L)
                if (queuePcmFrame(encoder, frameBuf, alignedTail, ptsUs)) {
                    lastInputPtsUs = ptsUs
                }
            }

            // Queue EOS cleanly so MediaCodec flushes its remaining AAC frames before MediaMuxer.stop().
            var eosQueued = false
            for (attempt in 0 until 10) {
                val eosIdx = runCatching { encoder.dequeueInputBuffer(50_000L) }.getOrDefault(-1)
                if (eosIdx >= 0) {
                    val eosPts = maxOf(lastInputPtsUs + 1L, 0L)
                    eosQueued = runCatching {
                        encoder.queueInputBuffer(eosIdx, 0, 0, eosPts, MediaCodec.BUFFER_FLAG_END_OF_STREAM)
                        true
                    }.getOrDefault(false)
                    if (eosQueued) break
                }
            }
            if (!eosQueued) {
                eosNotQueuedAbort.set(true)
            }

            runCatching { drainThread.join(DRAIN_JOIN_TIMEOUT_MS) }
            if (drainThread.isAlive) {
                eosSeen.set(true)
                runCatching { drainThread.join(300L) }
            }
        } finally {
            running.set(false)
            eosNotQueuedAbort.set(true)
            runCatching { drainThread?.join(500L) }
            runCatching { codec?.stop() }
            runCatching { codec?.release() }
            synchronized(muxerStateLock) {
                if (muxerStarted) {
                    runCatching { muxer?.stop() }.onFailure { e ->
                        AppLogger.w(TAG, "Muxer stop warning: ${e.message}")
                    }
                }
                runCatching { muxer?.release() }
            }
            AppLogger.d(TAG, "PcmAac encoder & muxer finalized (hasWrittenSamples=$hasWrittenSamples)")
        }
    }

    private fun queuePcmFrame(
        encoder: MediaCodec,
        pcmBytes: ByteArray,
        lengthBytes: Int,
        ptsUs: Long
    ): Boolean {
        val inIdx = try {
            encoder.dequeueInputBuffer(CODEC_TIMEOUT_US)
        } catch (_: Throwable) {
            return false
        }
        if (inIdx < 0) return false
        val inputBuffer: ByteBuffer = encoder.getInputBuffer(inIdx) ?: return false
        inputBuffer.clear()
        inputBuffer.put(pcmBytes, 0, lengthBytes)
        return try {
            encoder.queueInputBuffer(inIdx, 0, lengthBytes, ptsUs, 0)
            true
        } catch (_: Throwable) {
            false
        }
    }

    fun stop() {
        running.set(false)
        runCatching { localFallbackRecord?.stop() }
    }

    override fun close() {
        if (!closed.compareAndSet(false, true)) return
        stop()
        runCatching { inputPfd?.close() }
    }
}
