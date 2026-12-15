package com.example

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.example.audio.AudioExporter
import com.example.audio.WavAudioUtils
import java.io.File
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class ExampleRobolectricTest {

  @Test
  fun `read app name from context`() {
    val context = ApplicationProvider.getApplicationContext<Context>()
    val appName = context.getString(R.string.app_name)
    assertEquals("SautiPap", appName)
  }

  @Test
  fun `wav write and parse roundtrip preserves duration and format`() {
    val context = ApplicationProvider.getApplicationContext<Context>()
    val tempWav = File(context.cacheDir, "test_roundtrip.wav")
    try {
      // 1 second of 16kHz 16-bit mono PCM = 32,000 bytes
      val pcm = ByteArray(32_000) { (it % 127).toByte() }
      WavAudioUtils.writeWav(
        outputFile = tempWav,
        pcmData = pcm,
        sampleRate = 16000,
        channelCount = 1,
        bitsPerSample = 16,
      )
      val parsed = WavAudioUtils.parseWav(tempWav)
      assertEquals(16000, parsed.sampleRate)
      assertEquals(1, parsed.channelCount)
      assertEquals(16, parsed.bitsPerSample)
      assertEquals(1000L, parsed.durationMs)

      val bars = WavAudioUtils.extractWaveformBars(tempWav, barCount = 24)
      assertEquals(24, bars.size)
      assertTrue(bars.all { it in 0.14f..1.0f })
    } finally {
      tempWav.delete()
    }
  }

  @Test
  fun `audio exporter sanitizes filenames cleanly`() {
    val context = ApplicationProvider.getApplicationContext<Context>()
    val exporter = AudioExporter(context)
    assertEquals("Salamu_za_SautiPap", exporter.sanitizeFileName("Salamu za SautiPap!!"))
  }
}
