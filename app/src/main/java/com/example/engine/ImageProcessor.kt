package com.example.engine

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Matrix
import android.graphics.Paint
import android.graphics.PorterDuff
import android.graphics.PorterDuffXfermode
import android.graphics.Rect
import android.graphics.RectF
import android.os.Build
import com.example.model.CropSpec
import com.example.model.OutputFormat
import com.example.model.PresetFitMode
import com.example.model.ProcessedImageResult
import com.example.model.ResampleAlgorithm
import java.io.ByteArrayOutputStream
import java.util.Locale
import kotlin.math.abs
import kotlin.math.ceil
import kotlin.math.floor
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt

object ImageProcessor {

  fun resizeBitmap(
    source: Bitmap,
    targetWidth: Int,
    targetHeight: Int,
    algorithm: ResampleAlgorithm,
  ): Bitmap {
    val safeW = targetWidth.coerceIn(1, 16384)
    val safeH = targetHeight.coerceIn(1, 16384)
    if (source.width == safeW && source.height == safeH) {
      return source.copy(source.config ?: Bitmap.Config.ARGB_8888, false)
    }

    return when (algorithm) {
      ResampleAlgorithm.NEAREST_NEIGHBOR -> {
        Bitmap.createScaledBitmap(source, safeW, safeH, false)
      }
      ResampleAlgorithm.BILINEAR -> {
        Bitmap.createScaledBitmap(source, safeW, safeH, true)
      }
      ResampleAlgorithm.BICUBIC -> {
        resizeBicubic(source, safeW, safeH)
      }
    }
  }

  /**
   * High-quality bicubic (Catmull-Rom) resampler. For extreme downscales (> 3x), progressively
   * halves dimensions first with anti-aliased bilinear filtering so high-frequency details are
   * properly pre-filtered before the Catmull-Rom pass, avoiding Moire aliasing and excessive CPU
   * time.
   */
  private fun resizeBicubic(source: Bitmap, targetW: Int, targetH: Int): Bitmap {
    var working =
      if (source.config != Bitmap.Config.ARGB_8888) {
        source.copy(Bitmap.Config.ARGB_8888, false)
      } else {
        source
      }
    var ownedWorking = working !== source

    while (working.width / 2 > targetW * 2 && working.height / 2 > targetH * 2) {
      val nextW = max(targetW, working.width / 2)
      val nextH = max(targetH, working.height / 2)
      val stepped = Bitmap.createScaledBitmap(working, nextW, nextH, true)
      if (ownedWorking) working.recycle()
      working = stepped
      ownedWorking = true
    }

    val srcW = working.width
    val srcH = working.height

    // Guard against multi-megapixel CPU loops by falling back to multi-pass high-precision Canvas
    // when output exceeds 8M pixels, while still using exact Catmull-Rom up to 8M pixels.
    if (targetW.toLong() * targetH.toLong() > 8_000_000L) {
      val result = Bitmap.createBitmap(targetW, targetH, Bitmap.Config.ARGB_8888)
      val canvas = Canvas(result)
      val paint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG or Paint.DITHER_FLAG)
      canvas.drawBitmap(working, null, Rect(0, 0, targetW, targetH), paint)
      if (ownedWorking) working.recycle()
      return result
    }

    val srcPixels = IntArray(srcW * srcH)
    working.getPixels(srcPixels, 0, srcW, 0, 0, srcW, srcH)
    val dstPixels = IntArray(targetW * targetH)

    val scaleX = srcW.toDouble() / targetW.toDouble()
    val scaleY = srcH.toDouble() / targetH.toDouble()

    for (dy in 0 until targetH) {
      val sy = (dy + 0.5) * scaleY - 0.5
      val iy = floor(sy).toInt()
      val fy = sy - iy

      val yIdx = IntArray(4)
      val wy = DoubleArray(4)
      for (m in -1..2) {
        yIdx[m + 1] = (iy + m).coerceIn(0, srcH - 1)
        wy[m + 1] = catmullRomWeight(m - fy)
      }

      val rowOffset = dy * targetW
      for (dx in 0 until targetW) {
        val sx = (dx + 0.5) * scaleX - 0.5
        val ix = floor(sx).toInt()
        val fx = sx - ix

        var aSum = 0.0
        var rSum = 0.0
        var gSum = 0.0
        var bSum = 0.0

        for (n in -1..2) {
          val wx = catmullRomWeight(n - fx)
          val xSample = (ix + n).coerceIn(0, srcW - 1)
          for (m in 0 until 4) {
            val weight = wx * wy[m]
            val pixel = srcPixels[yIdx[m] * srcW + xSample]
            aSum += ((pixel ushr 24) and 0xFF) * weight
            rSum += ((pixel ushr 16) and 0xFF) * weight
            gSum += ((pixel ushr 8) and 0xFF) * weight
            bSum += (pixel and 0xFF) * weight
          }
        }

        val a = aSum.roundToInt().coerceIn(0, 255)
        val r = rSum.roundToInt().coerceIn(0, 255)
        val g = gSum.roundToInt().coerceIn(0, 255)
        val b = bSum.roundToInt().coerceIn(0, 255)
        dstPixels[rowOffset + dx] = (a shl 24) or (r shl 16) or (g shl 8) or b
      }
    }

    if (ownedWorking) working.recycle()
    return Bitmap.createBitmap(dstPixels, targetW, targetH, Bitmap.Config.ARGB_8888)
  }

  private fun catmullRomWeight(xInput: Double): Double {
    val x = abs(xInput)
    return when {
      x <= 1.0 -> 1.5 * x * x * x - 2.5 * x * x + 1.0
      x < 2.0 -> -0.5 * x * x * x + 2.5 * x * x - 4.0 * x + 2.0
      else -> 0.0
    }
  }

  fun applyCropAndTransform(
    source: Bitmap,
    crop: CropSpec,
    backgroundColor: Int = Color.BLACK,
  ): Bitmap {
    // 1. Apply flip + 90-degree rotation + straighten rotation
    val matrix = Matrix()
    matrix.postScale(if (crop.flipHorizontal) -1f else 1f, if (crop.flipVertical) -1f else 1f)
    val totalRotation = crop.rotationDegrees.toFloat() + crop.straightenDegrees
    if (totalRotation != 0f) {
      matrix.postRotate(totalRotation)
    }

    val transformed =
      if (
        crop.flipHorizontal ||
          crop.flipVertical ||
          crop.rotationDegrees % 360 != 0 ||
          crop.straightenDegrees != 0f
      ) {
        Bitmap.createBitmap(source, 0, 0, source.width, source.height, matrix, true)
      } else {
        source
      }

    // 2. Apply zoom into center before normalized crop extraction
    val zoomedW = (transformed.width / crop.zoom.coerceIn(1f, 6f)).roundToInt().coerceAtLeast(1)
    val zoomedH = (transformed.height / crop.zoom.coerceIn(1f, 6f)).roundToInt().coerceAtLeast(1)
    val zoomLeft = ((transformed.width - zoomedW) / 2f).roundToInt().coerceAtLeast(0)
    val zoomTop = ((transformed.height - zoomedH) / 2f).roundToInt().coerceAtLeast(0)

    val normLeft = crop.left.coerceIn(0f, 0.98f)
    val normTop = crop.top.coerceIn(0f, 0.98f)
    val normRight = crop.right.coerceIn(normLeft + 0.02f, 1f)
    val normBottom = crop.bottom.coerceIn(normTop + 0.02f, 1f)

    val cropX = (zoomLeft + normLeft * zoomedW).roundToInt().coerceIn(0, transformed.width - 1)
    val cropY = (zoomTop + normTop * zoomedH).roundToInt().coerceIn(0, transformed.height - 1)
    val cropW =
      ((normRight - normLeft) * zoomedW)
        .roundToInt()
        .coerceIn(1, transformed.width - cropX)
    val cropH =
      ((normBottom - normTop) * zoomedH)
        .roundToInt()
        .coerceIn(1, transformed.height - cropY)

    val cropped = Bitmap.createBitmap(transformed, cropX, cropY, cropW, cropH)
    if (transformed !== source) {
      transformed.recycle()
    }

    if (!crop.isCircular) {
      return cropped
    }

    // 3. Apply anti-aliased circular mask
    val diameter = min(cropped.width, cropped.height)
    val startX = (cropped.width - diameter) / 2
    val startY = (cropped.height - diameter) / 2
    val pixels = IntArray(diameter * diameter)
    cropped.getPixels(pixels, 0, diameter, startX, startY, diameter, diameter)
    cropped.recycle()

    val radius = diameter / 2.0
    val outerLimit = radius + 0.5
    val innerLimit = radius - 0.5
    for (y in 0 until diameter) {
      val dy = (y + 0.5) - radius
      val rowOffset = y * diameter
      for (x in 0 until diameter) {
        val dx = (x + 0.5) - radius
        val dist = kotlin.math.sqrt(dx * dx + dy * dy)
        val idx = rowOffset + x
        if (dist >= outerLimit) {
          pixels[idx] = 0
        } else if (dist > innerLimit) {
          val factor = (outerLimit - dist).coerceIn(0.0, 1.0)
          val px = pixels[idx]
          val origA = (px ushr 24) and 0xFF
          val newA = (origA * factor).roundToInt().coerceIn(0, 255)
          pixels[idx] = (newA shl 24) or (px and 0x00FFFFFF)
        }
      }
    }

    return Bitmap.createBitmap(pixels, diameter, diameter, Bitmap.Config.ARGB_8888)
  }

  fun applySocialPreset(
    source: Bitmap,
    presetWidth: Int,
    presetHeight: Int,
    fitMode: PresetFitMode,
    algorithm: ResampleAlgorithm = ResampleAlgorithm.BICUBIC,
    backgroundColor: Int = Color.BLACK,
  ): Bitmap {
    val targetW = presetWidth.coerceIn(1, 16384)
    val targetH = presetHeight.coerceIn(1, 16384)
    return when (fitMode) {
      PresetFitMode.STRETCH -> resizeBitmap(source, targetW, targetH, algorithm)
      PresetFitMode.COVER_CROP -> {
        val scale = max(targetW.toFloat() / source.width, targetH.toFloat() / source.height)
        val scaledW = ceil(source.width * scale).toInt().coerceAtLeast(targetW)
        val scaledH = ceil(source.height * scale).toInt().coerceAtLeast(targetH)
        val scaled = resizeBitmap(source, scaledW, scaledH, algorithm)
        val x = ((scaledW - targetW) / 2).coerceAtLeast(0)
        val y = ((scaledH - targetH) / 2).coerceAtLeast(0)
        val cropped = Bitmap.createBitmap(scaled, x, y, targetW, targetH)
        if (scaled !== cropped) scaled.recycle()
        cropped
      }
      PresetFitMode.CONTAIN_PAD -> {
        val scale = min(targetW.toFloat() / source.width, targetH.toFloat() / source.height)
        val scaledW = (source.width * scale).roundToInt().coerceIn(1, targetW)
        val scaledH = (source.height * scale).roundToInt().coerceIn(1, targetH)
        val scaled = resizeBitmap(source, scaledW, scaledH, algorithm)
        val out = Bitmap.createBitmap(targetW, targetH, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(out)
        canvas.drawColor(backgroundColor)
        val left = (targetW - scaledW) / 2f
        val top = (targetH - scaledH) / 2f
        canvas.drawBitmap(scaled, left, top, Paint(Paint.FILTER_BITMAP_FLAG))
        scaled.recycle()
        out
      }
    }
  }

  fun encodeBitmap(
    bitmap: Bitmap,
    format: OutputFormat,
    quality: Int,
    transparentBgFill: Int = Color.WHITE,
  ): ByteArray {
    val clampedQuality = quality.coerceIn(1, 100)
    if (format == OutputFormat.BMP) {
      return BmpEncoder.encode(bitmap, transparentBgFill)
    }

    val workingBitmap =
      if (!format.supportsTransparency && bitmap.hasAlpha()) {
        val opaque = Bitmap.createBitmap(bitmap.width, bitmap.height, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(opaque)
        canvas.drawColor(transparentBgFill)
        canvas.drawBitmap(bitmap, 0f, 0f, null)
        opaque
      } else {
        bitmap
      }

    val stream = ByteArrayOutputStream()
    val compressFormat =
      when (format) {
        OutputFormat.JPG -> Bitmap.CompressFormat.JPEG
        OutputFormat.PNG -> Bitmap.CompressFormat.PNG
        OutputFormat.WEBP ->
          if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            if (clampedQuality >= 100) Bitmap.CompressFormat.WEBP_LOSSLESS
            else Bitmap.CompressFormat.WEBP_LOSSY
          } else {
            @Suppress("DEPRECATION") Bitmap.CompressFormat.WEBP
          }
        OutputFormat.BMP -> Bitmap.CompressFormat.PNG // unreachable
      }

    workingBitmap.compress(compressFormat, clampedQuality, stream)
    if (workingBitmap !== bitmap) {
      workingBitmap.recycle()
    }
    return stream.toByteArray()
  }

  fun processExport(
    source: Bitmap,
    baseFileName: String,
    originalBytes: Long,
    originalWidth: Int,
    originalHeight: Int,
    format: OutputFormat,
    quality: Int,
    targetBytes: Long? = null,
    transparentBgFill: Int = Color.WHITE,
    algorithm: ResampleAlgorithm = ResampleAlgorithm.BICUBIC,
  ): ProcessedImageResult {
    val cleanBase = sanitizeBaseFileName(baseFileName)
    val suggestedName = "$cleanBase.${format.extension}"

    if (targetBytes == null || targetBytes <= 0L) {
      val bytes = encodeBitmap(source, format, quality, transparentBgFill)
      val preview = decodeBytesForPreview(bytes, source)
      return ProcessedImageResult(
        outputBytes = bytes,
        outputWidth = source.width,
        outputHeight = source.height,
        format = format,
        qualityUsed = quality.coerceIn(1, 100),
        iterations = 1,
        targetBytes = null,
        achievedTarget = true,
        statusNote = "Encoded as ${format.label} at ${quality.coerceIn(1, 100)}% quality",
        previewBitmap = preview,
        suggestedFileName = suggestedName,
        originalBytes = originalBytes,
        originalWidth = originalWidth,
        originalHeight = originalHeight,
      )
    }

    // Target-size compression engine:
    // Step 1: Binary search quality [minFloor..100] at current dimensions for lossy formats.
    var iterations = 0
    var working = source
    var ownWorking = false
    val minQualityFloor = 12

    fun tryBinarySearchQuality(bmp: Bitmap): Pair<ByteArray, Int> {
      if (!format.supportsLossyQuality) {
        iterations++
        return encodeBitmap(bmp, format, 100, transparentBgFill) to 100
      }
      var low = minQualityFloor
      var high = 100
      var candidateBytes = encodeBitmap(bmp, format, low, transparentBgFill)
      var candidateQ = low
      iterations++
      if (candidateBytes.size <= targetBytes) {
        while (low <= high) {
          val mid = (low + high) / 2
          val attempt = encodeBitmap(bmp, format, mid, transparentBgFill)
          iterations++
          if (attempt.size <= targetBytes) {
            candidateBytes = attempt
            candidateQ = mid
            low = mid + 1
          } else {
            high = mid - 1
          }
        }
      }
      return candidateBytes to candidateQ
    }

    var (bestBytes, bestQuality) = tryBinarySearchQuality(working)

    // Step 2: If still above targetBytes, perform controlled progressive dimension reduction
    var scaleStep = 0
    while (
      bestBytes.size > targetBytes &&
        scaleStep < 10 &&
        working.width > 48 &&
        working.height > 48
    ) {
      scaleStep++
      val ratio =
        if (bestBytes.size > targetBytes * 3) 0.72f
        else if (bestBytes.size > targetBytes * 1.6) 0.82f
        else 0.90f
      val nextW = (working.width * ratio).roundToInt().coerceAtLeast(32)
      val nextH = (working.height * ratio).roundToInt().coerceAtLeast(32)
      if (nextW == working.width && nextH == working.height) break
      val resized = resizeBitmap(working, nextW, nextH, algorithm)
      if (ownWorking) working.recycle()
      working = resized
      ownWorking = true

      val (stepBytes, stepQ) = tryBinarySearchQuality(working)
      bestBytes = stepBytes
      bestQuality = stepQ
    }

    // Last-chance quality push down to 4% if still just above target for lossy
    if (bestBytes.size > targetBytes && format.supportsLossyQuality) {
      for (q in listOf(8, 4)) {
        val attempt = encodeBitmap(working, format, q, transparentBgFill)
        iterations++
        if (attempt.size < bestBytes.size) {
          bestBytes = attempt
          bestQuality = q
        }
        if (bestBytes.size <= targetBytes) break
      }
    }

    val achieved = bestBytes.size <= targetBytes
    val note =
      if (achieved) {
        if (scaleStep > 0) {
          "Reached ${formatBytes(bestBytes.size.toLong())} (≤ ${formatBytes(targetBytes)}) in $iterations passes with gentle resize to ${working.width}×${working.height}"
        } else {
          "Reached ${formatBytes(bestBytes.size.toLong())} (≤ ${formatBytes(targetBytes)}) in $iterations passes at ${bestQuality}% quality"
        }
      } else {
        "Closest achievable size: ${formatBytes(bestBytes.size.toLong())} (target ${formatBytes(targetBytes)}). Exact size cannot be guaranteed without severe loss."
      }

    val preview = decodeBytesForPreview(bestBytes, working)
    val finalW = working.width
    val finalH = working.height
    if (ownWorking) working.recycle()

    return ProcessedImageResult(
      outputBytes = bestBytes,
      outputWidth = finalW,
      outputHeight = finalH,
      format = format,
      qualityUsed = bestQuality,
      iterations = iterations,
      targetBytes = targetBytes,
      achievedTarget = achieved,
      statusNote = note,
      previewBitmap = preview,
      suggestedFileName = suggestedName,
      originalBytes = originalBytes,
      originalWidth = originalWidth,
      originalHeight = originalHeight,
    )
  }

  private fun decodeBytesForPreview(bytes: ByteArray, fallback: Bitmap): Bitmap {
    return try {
      val opts = android.graphics.BitmapFactory.Options().apply { inMutable = false }
      android.graphics.BitmapFactory.decodeByteArray(bytes, 0, bytes.size, opts)
        ?: fallback.copy(fallback.config ?: Bitmap.Config.ARGB_8888, false)
    } catch (_: Throwable) {
      fallback.copy(fallback.config ?: Bitmap.Config.ARGB_8888, false)
    }
  }

  fun sanitizeBaseFileName(name: String): String {
    val withoutExt = name.substringBeforeLast('.')
    val cleaned =
      withoutExt
        .replace(Regex("[^A-Za-z0-9_\\-. ]"), "_")
        .trim('.', ' ')
        .ifEmpty { "image_export" }
    return cleaned.take(64)
  }

  fun calculateAspectRatioLabel(width: Int, height: Int): String {
    if (width <= 0 || height <= 0) return "—"
    val g = gcd(width, height)
    val rw = width / g
    val rh = height / g
    val decimal = String.format(Locale.US, "%.2f:1", width.toFloat() / height.toFloat())
    return if (rw <= 32 && rh <= 32) "$rw:$rh ($decimal)" else decimal
  }

  private fun gcd(a: Int, b: Int): Int {
    var x = a
    var y = b
    while (y != 0) {
      val t = x % y
      x = y
      y = t
    }
    return max(1, x)
  }

  fun formatBytes(bytes: Long): String {
    if (bytes < 1024L) return "$bytes B"
    val kb = bytes / 1024.0
    if (kb < 1024.0) return String.format(Locale.US, "%.1f KB", kb)
    val mb = kb / 1024.0
    return String.format(Locale.US, "%.2f MB", mb)
  }
}
