package com.example

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Color
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollToNode
import androidx.test.core.app.ApplicationProvider
import com.example.engine.BmpEncoder
import com.example.engine.ImageProcessor
import com.example.engine.ImageStorageHelper
import com.example.engine.UpdateChecker
import com.example.model.CropAspectMode
import com.example.model.CropSpec
import com.example.model.OutputFormat
import com.example.model.PresetFitMode
import com.example.model.ResampleAlgorithm
import com.example.model.ThemeMode
import com.example.ui.theme.ImageResizerProTheme
import com.example.viewmodel.MainViewModel
import java.io.ByteArrayInputStream
import java.util.zip.ZipInputStream
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class ExampleRobolectricTest {

  @get:Rule val composeTestRule = createComposeRule()

  private fun createSampleBitmap(width: Int = 240, height: Int = 160, hasAlpha: Boolean = false): Bitmap {
    val bmp = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
    for (y in 0 until height) {
      for (x in 0 until width) {
        val alpha = if (hasAlpha && x < width / 4) 0 else 255
        val r = (x * 255) / width
        val g = (y * 255) / height
        val b = ((x + y) * 127) / (width + height)
        bmp.setPixel(x, y, Color.argb(alpha, r, g, b))
      }
    }
    return bmp
  }

  @Test
  fun `app name matches Image Resizer Pro`() {
    val context = ApplicationProvider.getApplicationContext<Context>()
    val appName = context.getString(R.string.app_name)
    assertEquals("Image Resizer Pro", appName)
  }

  @Test
  fun `resize algorithms produce exact dimensions`() {
    val src = createSampleBitmap(200, 100)
    for (algo in ResampleAlgorithm.entries) {
      val resized = ImageProcessor.resizeBitmap(src, 100, 50, algo)
      assertEquals(100, resized.width)
      assertEquals(50, resized.height)
    }
  }

  @Test
  fun `compress to target KB approaches requested budget`() {
    val src = createSampleBitmap(640, 480)
    val result =
      ImageProcessor.processExport(
        source = src,
        baseFileName = "photo.jpg",
        originalBytes = 250_000L,
        originalWidth = 640,
        originalHeight = 480,
        format = OutputFormat.JPG,
        quality = 90,
        targetBytes = 15L * 1024L,
      )
    assertTrue("Expected compressed output under or near 15KB", result.outputBytes.size <= 15 * 1024)
    assertEquals(OutputFormat.JPG, result.format)
    assertEquals("photo.jpg", result.suggestedFileName)
  }

  @Test
  fun `format conversion produces valid JPG PNG WEBP and BMP headers`() {
    val srcWithAlpha = createSampleBitmap(120, 80, hasAlpha = true)

    val pngBytes = ImageProcessor.encodeBitmap(srcWithAlpha, OutputFormat.PNG, 100)
    assertEquals(0x89.toByte(), pngBytes[0])
    assertEquals('P'.code.toByte(), pngBytes[1])
    assertEquals('N'.code.toByte(), pngBytes[2])
    assertEquals('G'.code.toByte(), pngBytes[3])

    val jpgBytes = ImageProcessor.encodeBitmap(srcWithAlpha, OutputFormat.JPG, 85, Color.WHITE)
    assertEquals(0xFF.toByte(), jpgBytes[0])
    assertEquals(0xD8.toByte(), jpgBytes[1])

    val webpBytes = ImageProcessor.encodeBitmap(srcWithAlpha, OutputFormat.WEBP, 85)
    assertTrue("WebP encoding should produce output bytes", webpBytes.isNotEmpty())

    val bmpBytes = BmpEncoder.encode(srcWithAlpha, Color.WHITE)
    assertEquals('B'.code.toByte(), bmpBytes[0])
    assertEquals('M'.code.toByte(), bmpBytes[1])
    assertTrue(bmpBytes.size > 54)
  }

  @Test
  fun `crop rotate flip and circular mask produce expected dimensions`() {
    val src = createSampleBitmap(300, 200)
    val rotated =
      ImageProcessor.applyCropAndTransform(
        src,
        CropSpec(
          left = 0.1f,
          top = 0.1f,
          right = 0.9f,
          bottom = 0.9f,
          rotationDegrees = 90,
          flipHorizontal = true,
        ),
      )
    // After 90 deg rotation, 200w x 300h, 80% crop => ~160 x 240
    assertTrue(rotated.width in 155..165)
    assertTrue(rotated.height in 235..245)

    val circular =
      ImageProcessor.applyCropAndTransform(
        src,
        CropSpec(
          left = 0f,
          top = 0f,
          right = 1f,
          bottom = 1f,
          aspectMode = CropAspectMode.CIRCLE,
          isCircular = true,
        ),
      )
    assertEquals(circular.width, circular.height)
    assertEquals(0, Color.alpha(circular.getPixel(0, 0)))
  }

  @Test
  fun `social preset fit modes produce exact preset dimensions`() {
    val src = createSampleBitmap(400, 200)
    for (fit in PresetFitMode.entries) {
      val fitted = ImageProcessor.applySocialPreset(src, 320, 320, fit)
      assertEquals(320, fitted.width)
      assertEquals(320, fitted.height)
    }
  }

  @Test
  fun `batch zip archive contains unique valid entries`() {
    val src = createSampleBitmap(80, 80)
    val png = ImageProcessor.encodeBitmap(src, OutputFormat.PNG, 100)
    val jpg = ImageProcessor.encodeBitmap(src, OutputFormat.JPG, 80)
    val zipBytes = ImageStorageHelper.createZipBytes(listOf("photo.png" to png, "photo.png" to jpg))

    val entries = mutableListOf<String>()
    ZipInputStream(ByteArrayInputStream(zipBytes)).use { zis ->
      while (true) {
        val entry = zis.nextEntry ?: break
        entries.add(entry.name)
      }
    }
    assertEquals(listOf("photo.png", "photo_2.png"), entries)
  }

  @Test
  fun `navigation and theme controls render and respond`() {
    val app = ApplicationProvider.getApplicationContext<android.app.Application>()
    val vm = MainViewModel(app)

    assertEquals(ThemeMode.LIGHT, vm.settings.value.themeMode)
    composeTestRule.setContent {
      ImageResizerProTheme(themeMode = ThemeMode.LIGHT) {
        ImageResizerProApp(viewModel = vm)
      }
    }
    composeTestRule.waitForIdle()

    composeTestRule.onNodeWithText("IMAGE RESIZER PRO").assertIsDisplayed()
    composeTestRule.onNodeWithTag("nav_presets").performClick()
    composeTestRule.waitForIdle()
    composeTestRule.onNodeWithTag("presets_list").performScrollToNode(hasTestTag("preset_ig_post"))
    composeTestRule.onNodeWithTag("preset_ig_post").assertIsDisplayed()

    composeTestRule.onNodeWithTag("nav_batch").performClick()
    composeTestRule.waitForIdle()
    composeTestRule.onNodeWithText("Batch Queue Empty").assertIsDisplayed()

    composeTestRule.onNodeWithTag("nav_editor").performClick()
    composeTestRule.waitForIdle()
    composeTestRule.onNodeWithText("Studio Canvas Ready").assertIsDisplayed()

    composeTestRule.onNodeWithTag("nav_settings").performClick()
    composeTestRule.waitForIdle()
    composeTestRule.onNodeWithTag("theme_amoled").assertIsDisplayed().performClick()
    composeTestRule.waitForIdle()
  }

  @Test
  fun `version json parser extracts release metadata accurately`() {
    val json =
      """
      {
        "versionCode": 2,
        "versionName": "1.1.0",
        "releaseNotes": "Faster batch ZIP export",
        "releaseUrl": "https://github.com/example/repo/releases/tag/v1.1.0",
        "mandatory": false
      }
      """.trimIndent()
    val parsed = UpdateChecker.parseVersionJson(json).getOrThrow()
    assertEquals(2, parsed.versionCode)
    assertEquals("1.1.0", parsed.versionName)
    assertEquals("Faster batch ZIP export", parsed.releaseNotes)
    assertEquals("https://github.com/example/repo/releases/tag/v1.1.0", parsed.releaseUrl)
  }
}
