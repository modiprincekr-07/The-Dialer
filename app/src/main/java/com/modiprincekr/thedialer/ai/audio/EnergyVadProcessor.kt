package com.modiprincekr.thedialer.ai.audio

import kotlin.math.max
import kotlin.math.min
import kotlin.math.sqrt

/**
 * Clean abstraction for Voice Activity Detection so Silero/WebRTC VAD can be swapped in
 * later without altering [AsrBackendManager] or [AudioPipeline].
 */
interface VadBackend {
    val name: String
    fun segmentSpeech(pcm16k: FloatArray, minSpeechMs: Int = 220, silenceSplitMs: Int = 650): List<SpeechSegment>
    fun trimSilence(pcm16k: FloatArray): FloatArray
    fun hasSpeech(pcm16k: FloatArray): Boolean
}

/**
 * Lightweight pure-Kotlin energy + Zero-Crossing-Rate (ZCR) hysteresis VAD.
 *
 * Designed for 16 kHz mono float audio:
 * - Adaptive noise-floor calibration (15th percentile of frame RMS) so fan/road noise doesn't trigger endlessly.
 * - Rejects pure low-energy static and high-ZCR microphone hiss bursts.
 * - Splits multi-second recordings on sustained pauses (`silenceSplitMs`) while retaining `prePadMs`/`postPadMs` context.
 */
class EnergyVadProcessor(
    private val sampleRateHz: Int = 16_000,
    private val frameMs: Int = 25,
    private val prePadMs: Int = 180,
    private val postPadMs: Int = 220
) : VadBackend {

    override val name: String = "Energy+ZCR Hysteresis VAD"

    private val frameSamples: Int = (sampleRateHz * frameMs) / 1000

    override fun hasSpeech(pcm16k: FloatArray): Boolean {
        if (pcm16k.size < sampleRateHz / 5) return false
        return segmentSpeech(pcm16k, minSpeechMs = 180, silenceSplitMs = 800).isNotEmpty()
    }

    override fun trimSilence(pcm16k: FloatArray): FloatArray {
        val segments = segmentSpeech(pcm16k, minSpeechMs = 180, silenceSplitMs = 1_200)
        if (segments.isEmpty()) return FloatArray(0)
        if (segments.size == 1) return segments[0].samples
        val total = segments.sumOf { it.samples.size }
        val merged = FloatArray(total)
        var offset = 0
        for (seg in segments) {
            seg.samples.copyInto(merged, destinationOffset = offset)
            offset += seg.samples.size
        }
        return merged
    }

    override fun segmentSpeech(
        pcm16k: FloatArray,
        minSpeechMs: Int,
        silenceSplitMs: Int
    ): List<SpeechSegment> {
        if (pcm16k.size < frameSamples * 2) return emptyList()

        val numFrames = pcm16k.size / frameSamples
        val frameRms = FloatArray(numFrames)
        val frameZcr = FloatArray(numFrames)

        for (f in 0 until numFrames) {
            val base = f * frameSamples
            var sumSq = 0.0
            var crossings = 0
            var prev = pcm16k[base]
            for (i in 0 until frameSamples) {
                val v = pcm16k[base + i]
                sumSq += (v * v).toDouble()
                if (i > 0 && ((v >= 0f && prev < 0f) || (v < 0f && prev >= 0f))) {
                    crossings++
                }
                prev = v
            }
            frameRms[f] = sqrt(sumSq / frameSamples).toFloat()
            frameZcr[f] = crossings.toFloat() / frameSamples.toFloat()
        }

        // Estimate background noise floor from quietest 20% of frames.
        val sortedRms = frameRms.copyOf().also { it.sort() }
        val noiseFloor = sortedRms[(numFrames * 0.20f).toInt().coerceIn(0, numFrames - 1)]
        val peakRms = sortedRms[numFrames - 1]
        if (peakRms < 0.0045f) {
            // Completely quiet mic/track; reject immediately to eliminate Whisper hallucinations on silence.
            return emptyList()
        }

        val startThreshold = max(0.011f, noiseFloor * 3.1f).coerceAtMost(peakRms * 0.55f)
        val continueThreshold = max(0.0065f, startThreshold * 0.55f)

        val hangoverFrames = (silenceSplitMs / frameMs).coerceAtLeast(8)
        val minSpeechFrames = (minSpeechMs / frameMs).coerceAtLeast(4)
        val prePadFrames = (prePadMs / frameMs).coerceAtLeast(1)
        val postPadFrames = (postPadMs / frameMs).coerceAtLeast(1)

        val rawRanges = ArrayList<IntRange>()
        var inSpeech = false
        var speechStartFrame = 0
        var activeFramesCount = 0
        var trailingSilentFrames = 0

        for (f in 0 until numFrames) {
            val rms = frameRms[f]
            val zcr = frameZcr[f]
            // Voiced human speech typically has ZCR < 0.42; pure white noise/static is often > 0.50.
            val looksVoiced = zcr < 0.46f
            val isActive = if (!inSpeech) {
                rms >= startThreshold && looksVoiced
            } else {
                rms >= continueThreshold && (looksVoiced || rms >= startThreshold)
            }

            if (isActive) {
                if (!inSpeech) {
                    inSpeech = true
                    speechStartFrame = f
                    activeFramesCount = 0
                }
                activeFramesCount++
                trailingSilentFrames = 0
            } else if (inSpeech) {
                trailingSilentFrames++
                if (trailingSilentFrames >= hangoverFrames) {
                    val speechEndFrame = (f - trailingSilentFrames + 1).coerceAtLeast(speechStartFrame + 1)
                    if (activeFramesCount >= minSpeechFrames) {
                        rawRanges.add(speechStartFrame until speechEndFrame)
                    }
                    inSpeech = false
                    trailingSilentFrames = 0
                    activeFramesCount = 0
                }
            }
        }

        if (inSpeech && activeFramesCount >= minSpeechFrames) {
            val speechEndFrame = (numFrames - trailingSilentFrames).coerceAtLeast(speechStartFrame + 1)
            rawRanges.add(speechStartFrame until speechEndFrame)
        }

        if (rawRanges.isEmpty()) return emptyList()

        // Pad & merge touching ranges cleanly.
        val padded = ArrayList<IntRange>(rawRanges.size)
        for (range in rawRanges) {
            val s = max(0, range.first - prePadFrames)
            val e = min(numFrames, range.last + 1 + postPadFrames)
            if (padded.isNotEmpty() && s <= padded.last().last + 2) {
                val prevRange = padded.removeAt(padded.lastIndex)
                padded.add(prevRange.first..max(prevRange.last, e))
            } else {
                padded.add(s..e)
            }
        }

        return padded.mapIndexed { idx, frameRange ->
            val startSample = frameRange.first * frameSamples
            val endSample = min(pcm16k.size, frameRange.last * frameSamples)
            val slice = pcm16k.copyOfRange(startSample, endSample)
            var rmsAcc = 0f
            var zcrAcc = 0f
            val count = (frameRange.last - frameRange.first).coerceAtLeast(1)
            for (f in frameRange.first until min(numFrames, frameRange.last)) {
                rmsAcc += frameRms[f]
                zcrAcc += frameZcr[f]
            }
            SpeechSegment(
                index = idx,
                startMs = (startSample * 1000L) / sampleRateHz,
                endMs = (endSample * 1000L) / sampleRateHz,
                samples = slice,
                rmsEnergy = rmsAcc / count,
                zcr = zcrAcc / count
            )
        }
    }
}
