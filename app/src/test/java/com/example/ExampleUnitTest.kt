package com.example

import com.example.data.BuiltInPresets
import com.example.data.StringsLocalized
import com.example.engine.ImageProcessor
import com.example.engine.ImageStorageHelper
import com.example.model.AppLanguage
import java.io.ByteArrayInputStream
import java.util.zip.ZipInputStream
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ExampleUnitTest {

  @Test
  fun `built-in social presets cover all required platforms and dimensions`() {
    val all = BuiltInPresets.all
    assertEquals(14, all.size)
    assertTrue(all.any { it.platform == "Instagram" && it.width == 1080 && it.height == 1080 })
    assertTrue(all.any { it.platform == "Instagram" && it.width == 1080 && it.height == 1350 })
    assertTrue(all.any { it.platform == "Instagram" && it.width == 1080 && it.height == 1920 })
    assertTrue(all.any { it.platform == "Instagram" && it.width == 320 && it.height == 320 })
    assertTrue(all.any { it.platform == "Facebook" && it.width == 1200 && it.height == 630 })
    assertTrue(all.any { it.platform == "Facebook" && it.width == 851 && it.height == 315 })
    assertTrue(all.any { it.platform == "TikTok" && it.width == 1080 && it.height == 1920 })
    assertTrue(all.any { it.platform == "TikTok" && it.width == 200 && it.height == 200 })
    assertTrue(all.any { it.platform == "YouTube" && it.width == 1280 && it.height == 720 })
    assertTrue(all.any { it.platform == "YouTube" && it.width == 2560 && it.height == 1440 })
    assertTrue(all.any { it.platform == "WhatsApp" && it.width == 500 && it.height == 500 })
    assertTrue(all.any { it.platform == "LinkedIn" && it.width == 400 && it.height == 400 })
    assertTrue(all.any { it.platform == "LinkedIn" && it.width == 1584 && it.height == 396 })
  }

  @Test
  fun `aspect ratio and byte formatting calculations are accurate`() {
    assertEquals("16:9 (1.78:1)", ImageProcessor.calculateAspectRatioLabel(1920, 1080))
    assertEquals("1:1 (1.00:1)", ImageProcessor.calculateAspectRatioLabel(1080, 1080))
    assertEquals("4:5 (0.80:1)", ImageProcessor.calculateAspectRatioLabel(1080, 1350))
    assertEquals("512 B", ImageProcessor.formatBytes(512L))
    assertEquals("10.0 KB", ImageProcessor.formatBytes(10_240L))
    assertEquals("1.00 MB", ImageProcessor.formatBytes(1024L * 1024L))
  }

  @Test
  fun `filename sanitization removes unsafe characters and preserves clean base`() {
    assertEquals("vacation_photo", ImageProcessor.sanitizeBaseFileName("vacation_photo.jpg"))
    assertEquals("my_image_1", ImageProcessor.sanitizeBaseFileName("my/image:1.png"))
    assertEquals("image_export", ImageProcessor.sanitizeBaseFileName("..."))
  }

  @Test
  fun `zip builder creates valid archive with deduplicated filenames`() {
    val payloadA = byteArrayOf(1, 2, 3, 4)
    val payloadB = byteArrayOf(5, 6, 7, 8, 9)
    val zipBytes =
      ImageStorageHelper.createZipBytes(
        listOf("photo.jpg" to payloadA, "photo.jpg" to payloadB, "banner.png" to payloadA)
      )

    val extracted = linkedMapOf<String, ByteArray>()
    ZipInputStream(ByteArrayInputStream(zipBytes)).use { zis ->
      while (true) {
        val entry = zis.nextEntry ?: break
        extracted[entry.name] = zis.readBytes()
      }
    }

    assertEquals(listOf("photo.jpg", "photo_2.jpg", "banner.png"), extracted.keys.toList())
    assertTrue(extracted["photo.jpg"].contentEquals(payloadA))
    assertTrue(extracted["photo_2.jpg"].contentEquals(payloadB))
  }

  @Test
  fun `all languages return non-blank localized labels`() {
    for (lang in AppLanguage.entries) {
      val labels = StringsLocalized.forLanguage(lang)
      assertTrue(labels.navStudio.isNotBlank())
      assertTrue(labels.resizeImage.isNotBlank())
      assertTrue(labels.downloadZip.isNotBlank())
    }
  }
}
