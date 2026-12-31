package com.hk.storymaker

import java.io.File
import java.io.RandomAccessFile
import kotlin.math.sqrt

/**
 * Reads PCM WAV audio and returns one normalized RMS speech-energy value per video frame.
 * This drives jaw opening from the actual synthesized voice waveform (amplitude lip-sync).
 */
internal object WavSpeechEnvelope {
    fun read(file: File, frameDurationMs: Int = 100): List<Float> {
        require(frameDurationMs > 0)
        RandomAccessFile(file, "r").use { raf ->
            require(readAscii(raf, 4) == "RIFF") { "Narration is not a RIFF WAV file." }
            raf.skipBytes(4)
            require(readAscii(raf, 4) == "WAVE") { "Narration is not a WAV file." }
            var channels = 1
            var sampleRate = 0
            var bitsPerSample = 16
            var audioFormat = 1
            var dataOffset = -1L
            var dataSize = 0L
            while (raf.filePointer + 8 <= raf.length()) {
                val chunkId = readAscii(raf, 4)
                val chunkSize = readUInt32(raf)
                val chunkStart = raf.filePointer
                when (chunkId) {
                    "fmt " -> {
                        require(chunkSize >= 16) { "WAV format chunk is incomplete." }
                        audioFormat = readUInt16(raf)
                        channels = readUInt16(raf).coerceAtLeast(1)
                        sampleRate = readUInt32(raf).toInt()
                        raf.skipBytes(6)
                        bitsPerSample = readUInt16(raf)
                    }
                    "data" -> {
                        dataOffset = chunkStart
                        dataSize = chunkSize.coerceAtMost(raf.length() - chunkStart)
                    }
                }
                if (dataOffset >= 0 && sampleRate > 0) break
                raf.seek(chunkStart + chunkSize + (chunkSize and 1L))
            }
            require(dataOffset >= 0 && sampleRate > 0) { "WAV audio data chunk missing." }
            require(audioFormat == 1 && bitsPerSample == 16) {
                "Only 16-bit PCM WAV narration is supported for mouth animation."
            }
            val bytesPerFrame = channels * 2
            val samplesPerFrame = (sampleRate.toLong() * frameDurationMs / 1000L).toInt().coerceAtLeast(1)
            val totalSamples = (dataSize / bytesPerFrame).toInt()
            val frameCount = ((totalSamples + samplesPerFrame - 1) / samplesPerFrame).coerceAtLeast(1)
            val result = ArrayList<Float>(frameCount)
            raf.seek(dataOffset)
            repeat(frameCount) { frameIndex ->
                val count = minOf(samplesPerFrame, totalSamples - frameIndex * samplesPerFrame)
                var sumSquares = 0.0
                repeat(count.coerceAtLeast(0)) {
                    var mono = 0.0
                    for (channel in 0 until channels) {
                        val lo = raf.read()
                        val hi = raf.read()
                        require(lo >= 0 && hi >= 0) { "WAV audio data ended unexpectedly." }
                        val sample = ((hi shl 8) or lo).toShort().toInt()
                        mono += sample / 32768.0
                    }
                    val value = mono / channels
                    sumSquares += value * value
                }
                val rms = if (count > 0) sqrt(sumSquares / count) else 0.0
                result.add((rms / 0.16).toFloat().coerceIn(0f, 1f))
            }
            return result
        }
    }

    private fun readAscii(raf: RandomAccessFile, count: Int): String =
        ByteArray(count).also { raf.readFully(it) }.toString(Charsets.US_ASCII)

    private fun readUInt16(raf: RandomAccessFile): Int {
        val a = raf.read()
        val b = raf.read()
        require(a >= 0 && b >= 0)
        return a or (b shl 8)
    }

    private fun readUInt32(raf: RandomAccessFile): Long {
        val a = readUInt16(raf).toLong()
        val b = readUInt16(raf).toLong()
        return a or (b shl 16)
    }
}
