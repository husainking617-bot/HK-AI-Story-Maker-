package com.hk.storymaker

import java.io.File
import java.io.RandomAccessFile
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class WavSpeechEnvelopeTest {
    @Test
    fun silenceProducesClosedMouthEnvelope() {
        val wav = createPcmWav(shortArrayOf(*ShortArray(1600)), sampleRate = 8000)
        try {
            val levels = WavSpeechEnvelope.read(wav, frameDurationMs = 100)
            assertEquals(2, levels.size)
            assertTrue(levels.all { it == 0f })
        } finally {
            wav.delete()
        }
    }

    @Test
    fun louderSamplesProduceHigherMouthOpening() {
        val samples = ShortArray(1600) { index ->
            if (index < 800) 0 else if (index % 2 == 0) 12000 else -12000
        }
        val wav = createPcmWav(samples, sampleRate = 8000)
        try {
            val levels = WavSpeechEnvelope.read(wav, frameDurationMs = 100)
            assertEquals(2, levels.size)
            assertEquals(0f, levels[0], 0.0001f)
            assertTrue(levels[1] > 0.5f)
            assertTrue(levels[1] <= 1f)
        } finally {
            wav.delete()
        }
    }

    @Test
    fun stereoSamplesAreMixedToMono() {
        val wav = createPcmWav(shortArrayOf(10000, -10000, 10000, -10000), channels = 2, sampleRate = 10)
        try {
            val levels = WavSpeechEnvelope.read(wav, frameDurationMs = 100)
            assertEquals(1, levels.size)
            assertEquals(0f, levels[0], 0.0001f)
        } finally {
            wav.delete()
        }
    }

    private fun createPcmWav(
        samples: ShortArray,
        channels: Int = 1,
        sampleRate: Int
    ): File {
        val dataSize = samples.size * 2
        val file = File.createTempFile("speech-envelope-", ".wav")
        RandomAccessFile(file, "rw").use { out ->
            fun ascii(value: String) = out.write(value.toByteArray(Charsets.US_ASCII))
            fun u16(value: Int) {
                out.write(value and 0xff)
                out.write((value shr 8) and 0xff)
            }
            fun u32(value: Int) {
                u16(value and 0xffff)
                u16((value ushr 16) and 0xffff)
            }
            ascii("RIFF")
            u32(36 + dataSize)
            ascii("WAVE")
            ascii("fmt ")
            u32(16)
            u16(1)
            u16(channels)
            u32(sampleRate)
            u32(sampleRate * channels * 2)
            u16(channels * 2)
            u16(16)
            ascii("data")
            u32(dataSize)
            samples.forEach { u16(it.toInt() and 0xffff) }
        }
        return file
    }
}
