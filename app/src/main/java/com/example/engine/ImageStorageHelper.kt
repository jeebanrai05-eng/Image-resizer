package com.example.engine

import android.content.ContentResolver
import android.content.ContentValues
import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.ImageDecoder
import android.graphics.Matrix
import android.media.ExifInterface
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import android.provider.OpenableColumns
import androidx.core.content.FileProvider
import com.example.model.ExifInfo
import com.example.model.LoadedImage
import com.example.model.OutputFormat
import java.io.File
import java.io.FileOutputStream
import java.io.InputStream
import java.util.Locale
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream

object ImageStorageHelper {

  private val supportedExtensions =
    setOf("jpg", "jpeg", "png", "webp", "bmp", "gif", "heic", "heif")

  private val supportedMimePrefixes =
    setOf(
      "image/jpeg",
      "image/jpg",
      "image/png",
      "image/webp",
      "image/bmp",
      "image/x-ms-bmp",
      "image/gif",
      "image/heic",
      "image/heif",
    )

  fun loadFromUri(context: Context, uri: Uri, maxDecodeSide: Int = 4096): Result<LoadedImage> {
    return try {
      val resolver = context.contentResolver
      val (fileName, reportedSize) = queryDisplayNameAndSize(resolver, uri)
      val detectedMime = resolver.getType(uri)?.lowercase(Locale.US) ?: ""
      val ext = fileName.substringAfterLast('.', "").lowercase(Locale.US)

      if (
        detectedMime.isNotEmpty() &&
          detectedMime !in supportedMimePrefixes &&
          !detectedMime.startsWith("image/") &&
          ext !in supportedExtensions
      ) {
        return Result.failure(
          IllegalArgumentException(
            "Unsupported file \"$fileName\" ($detectedMime). Supported formats: JPG, JPEG, PNG, WEBP, BMP, GIF, HEIC."
          )
        )
      }

      if (ext.isNotEmpty() && ext !in supportedExtensions && !detectedMime.startsWith("image/")) {
        return Result.failure(
          IllegalArgumentException(
            "Unsupported format \".$ext\". Supported formats: JPG, JPEG, PNG, WEBP, BMP, GIF, HEIC."
          )
        )
      }

      // Measure byte length if OpenableColumns.SIZE was unavailable
      val actualBytes =
        if (reportedSize > 0L) {
          reportedSize
        } else {
          resolver.openInputStream(uri)?.use { stream ->
            val buf = ByteArray(8192)
            var total = 0L
            while (true) {
              val read = stream.read(buf)
              if (read <= 0) break
              total += read
            }
            total
          } ?: 0L
        }

      // Extract EXIF first (fails gracefully for PNG/BMP/GIF)
      val exifRaw = extractExif(resolver, uri)

      // Decode bitmap safely
      val decodedBitmap = decodeSafeBitmap(resolver, uri, maxDecodeSide, exifRaw.orientationCode)
        ?: return Result.failure(
          IllegalStateException(
            "Unable to decode \"$fileName\". The file may be corrupted or unsupported on this device."
          )
        )

      val formatLabel =
        when {
          detectedMime.contains("jpeg") || ext == "jpg" || ext == "jpeg" -> "JPEG"
          detectedMime.contains("png") || ext == "png" -> "PNG"
          detectedMime.contains("webp") || ext == "webp" -> "WEBP"
          detectedMime.contains("bmp") || ext == "bmp" -> "BMP"
          detectedMime.contains("gif") || ext == "gif" -> "GIF"
          detectedMime.contains("heic") || ext == "heic" || ext == "heif" -> "HEIC"
          else -> ext.uppercase(Locale.US).ifEmpty { "IMAGE" }
        }

      val colorSpaceName =
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
          decodedBitmap.colorSpace?.name ?: exifRaw.exifInfo.colorSpace
        } else {
          exifRaw.exifInfo.colorSpace
        }

      val enrichedExif =
        exifRaw.exifInfo.copy(
          colorSpace = colorSpaceName,
          hasAlpha = decodedBitmap.hasAlpha(),
          bitmapConfig = decodedBitmap.config?.name ?: "ARGB_8888",
        )

      val loaded =
        LoadedImage(
          uriString = uri.toString(),
          fileName = fileName,
          mimeType = detectedMime.ifEmpty { "image/${formatLabel.lowercase(Locale.US)}" },
          formatLabel = formatLabel,
          fileSizeBytes = actualBytes,
          width = decodedBitmap.width,
          height = decodedBitmap.height,
          aspectRatioLabel =
            ImageProcessor.calculateAspectRatioLabel(decodedBitmap.width, decodedBitmap.height),
          exifInfo = enrichedExif,
          bitmap = decodedBitmap,
        )
      Result.success(loaded)
    } catch (e: SecurityException) {
      Result.failure(
        IllegalStateException("Permission denied reading selected image: ${e.localizedMessage}")
      )
    } catch (t: Throwable) {
      Result.failure(
        IllegalStateException(t.localizedMessage ?: "Failed to load image from device storage.")
      )
    }
  }

  private fun queryDisplayNameAndSize(resolver: ContentResolver, uri: Uri): Pair<String, Long> {
    var name = uri.lastPathSegment?.substringAfterLast('/') ?: "image"
    var size = -1L
    try {
      resolver
        .query(uri, arrayOf(OpenableColumns.DISPLAY_NAME, OpenableColumns.SIZE), null, null, null)
        ?.use { cursor ->
          if (cursor.moveToFirst()) {
            val nameIdx = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
            val sizeIdx = cursor.getColumnIndex(OpenableColumns.SIZE)
            if (nameIdx >= 0) {
              cursor.getString(nameIdx)?.let { if (it.isNotBlank()) name = it }
            }
            if (sizeIdx >= 0 && !cursor.isNull(sizeIdx)) {
              size = cursor.getLong(sizeIdx)
            }
          }
        }
    } catch (_: Throwable) {}
    return name to size
  }

  private data class ExifExtractionResult(val exifInfo: ExifInfo, val orientationCode: Int)

  private fun extractExif(resolver: ContentResolver, uri: Uri): ExifExtractionResult {
    return try {
      resolver.openInputStream(uri)?.use { stream ->
        val exif = ExifInterface(stream)
        val orientation =
          exif.getAttributeInt(
            ExifInterface.TAG_ORIENTATION,
            ExifInterface.ORIENTATION_NORMAL,
          )
        val orientationLabel =
          when (orientation) {
            ExifInterface.ORIENTATION_ROTATE_90 -> "Rotate 90° CW"
            ExifInterface.ORIENTATION_ROTATE_180 -> "Rotate 180°"
            ExifInterface.ORIENTATION_ROTATE_270 -> "Rotate 270° CW"
            ExifInterface.ORIENTATION_FLIP_HORIZONTAL -> "Flip Horizontal"
            ExifInterface.ORIENTATION_FLIP_VERTICAL -> "Flip Vertical"
            else -> "Normal (0°)"
          }

        val resolutionUnit =
          when (exif.getAttributeInt(ExifInterface.TAG_RESOLUTION_UNIT, 2)) {
            3 -> "dpcm"
            else -> "DPI"
          }
        val xRes = formatExifRational(exif.getAttribute(ExifInterface.TAG_X_RESOLUTION))
        val yRes = formatExifRational(exif.getAttribute(ExifInterface.TAG_Y_RESOLUTION))

        val tags = linkedMapOf<String, String>()
        exif.getAttribute(ExifInterface.TAG_SOFTWARE)?.let { tags["Software"] = it }
        exif.getAttribute(ExifInterface.TAG_WHITE_BALANCE)?.let {
          tags["White Balance"] = if (it == "0") "Auto" else "Manual"
        }
        exif.getAttribute(ExifInterface.TAG_FLASH)?.let { tags["Flash"] = it }
        exif.getAttribute(ExifInterface.TAG_COLOR_SPACE)?.let {
          tags["EXIF Color Space"] = if (it == "1") "sRGB" else "Uncalibrated ($it)"
        }

        val info =
          ExifInfo(
            cameraMake = exif.getAttribute(ExifInterface.TAG_MAKE),
            cameraModel = exif.getAttribute(ExifInterface.TAG_MODEL),
            dateTime =
              exif.getAttribute(ExifInterface.TAG_DATETIME_ORIGINAL)
                ?: exif.getAttribute(ExifInterface.TAG_DATETIME),
            focalLength =
              formatExifRational(exif.getAttribute(ExifInterface.TAG_FOCAL_LENGTH))?.let {
                "$it mm"
              },
            iso = exif.getAttribute(ExifInterface.TAG_ISO_SPEED_RATINGS),
            exposureTime =
              exif.getAttribute(ExifInterface.TAG_EXPOSURE_TIME)?.let { exp ->
                val v = exp.toDoubleOrNull()
                if (v != null && v > 0 && v < 1.0) "1/${(1.0 / v).toInt()} s" else "$exp s"
              },
            fNumber = exif.getAttribute(ExifInterface.TAG_F_NUMBER)?.let { "f/$it" },
            dpiX = xRes?.let { "$it $resolutionUnit" },
            dpiY = yRes?.let { "$it $resolutionUnit" },
            orientationLabel = orientationLabel,
            extraTags = tags,
          )
        ExifExtractionResult(info, orientation)
      } ?: ExifExtractionResult(ExifInfo(), ExifInterface.ORIENTATION_NORMAL)
    } catch (_: Throwable) {
      ExifExtractionResult(ExifInfo(), ExifInterface.ORIENTATION_NORMAL)
    }
  }

  private fun formatExifRational(raw: String?): String? {
    if (raw.isNullOrBlank()) return null
    if (!raw.contains('/')) return raw
    val parts = raw.split('/')
    if (parts.size != 2) return raw
    val num = parts[0].toDoubleOrNull() ?: return raw
    val den = parts[1].toDoubleOrNull() ?: return raw
    if (den == 0.0) return raw
    val value = num / den
    return if (value % 1.0 == 0.0) value.toInt().toString()
    else String.format(Locale.US, "%.1f", value)
  }

  private fun decodeSafeBitmap(
    resolver: ContentResolver,
    uri: Uri,
    maxSide: Int,
    orientationCode: Int,
  ): Bitmap? {
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
      try {
        val source = ImageDecoder.createSource(resolver, uri)
        return ImageDecoder.decodeBitmap(source) { decoder, info, _ ->
          decoder.allocator = ImageDecoder.ALLOCATOR_SOFTWARE
          decoder.isMutableRequired = true
          val w = info.size.width
          val h = info.size.height
          if (w > maxSide || h > maxSide) {
            val ratio = maxSide.toFloat() / maxOf(w, h).toFloat()
            decoder.setTargetSize(
              (w * ratio).toInt().coerceAtLeast(1),
              (h * ratio).toInt().coerceAtLeast(1),
            )
          }
        }
      } catch (_: Throwable) {
        // Fallback to BitmapFactory below
      }
    }

    val boundsOpts = BitmapFactory.Options().apply { inJustDecodeBounds = true }
    resolver.openInputStream(uri)?.use { stream: InputStream ->
      BitmapFactory.decodeStream(stream, null, boundsOpts)
    }
    if (boundsOpts.outWidth <= 0 || boundsOpts.outHeight <= 0) return null

    var sampleSize = 1
    while (
      (boundsOpts.outWidth / sampleSize) > maxSide ||
        (boundsOpts.outHeight / sampleSize) > maxSide
    ) {
      sampleSize *= 2
    }

    val decodeOpts =
      BitmapFactory.Options().apply {
        inSampleSize = sampleSize
        inPreferredConfig = Bitmap.Config.ARGB_8888
      }
    val rawBitmap =
      resolver.openInputStream(uri)?.use { stream ->
        BitmapFactory.decodeStream(stream, null, decodeOpts)
      } ?: return null

    return applyExifOrientation(rawBitmap, orientationCode)
  }

  private fun applyExifOrientation(bitmap: Bitmap, orientation: Int): Bitmap {
    val matrix = Matrix()
    when (orientation) {
      ExifInterface.ORIENTATION_ROTATE_90 -> matrix.postRotate(90f)
      ExifInterface.ORIENTATION_ROTATE_180 -> matrix.postRotate(180f)
      ExifInterface.ORIENTATION_ROTATE_270 -> matrix.postRotate(270f)
      ExifInterface.ORIENTATION_FLIP_HORIZONTAL -> matrix.postScale(-1f, 1f)
      ExifInterface.ORIENTATION_FLIP_VERTICAL -> matrix.postScale(1f, -1f)
      else -> return bitmap
    }
    val rotated = Bitmap.createBitmap(bitmap, 0, 0, bitmap.width, bitmap.height, matrix, true)
    if (rotated !== bitmap) bitmap.recycle()
    return rotated
  }

  fun saveToGallery(
    context: Context,
    bytes: ByteArray,
    fileName: String,
    format: OutputFormat,
  ): Result<Uri> {
    return try {
      val resolver = context.contentResolver
      if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
        val values =
          ContentValues().apply {
            put(MediaStore.MediaColumns.DISPLAY_NAME, fileName)
            put(MediaStore.MediaColumns.MIME_TYPE, format.mimeType)
            put(
              MediaStore.MediaColumns.RELATIVE_PATH,
              "${Environment.DIRECTORY_PICTURES}/ImageResizerPro",
            )
            put(MediaStore.MediaColumns.IS_PENDING, 1)
          }
        val uri =
          resolver.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, values)
            ?: return Result.failure(IllegalStateException("Could not create MediaStore entry."))
        resolver.openOutputStream(uri)?.use { out -> out.write(bytes) }
          ?: return Result.failure(IllegalStateException("Could not open output stream."))
        values.clear()
        values.put(MediaStore.MediaColumns.IS_PENDING, 0)
        resolver.update(uri, values, null, null)
        Result.success(uri)
      } else {
        // Fallback into app's external files directory on API 24-28 without broad storage
        // permissions
        val dir =
          File(context.getExternalFilesDir(Environment.DIRECTORY_PICTURES), "ImageResizerPro")
        if (!dir.exists()) dir.mkdirs()
        val file = uniqueFile(dir, fileName)
        FileOutputStream(file).use { it.write(bytes) }
        val uri =
          FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
        Result.success(uri)
      }
    } catch (t: Throwable) {
      Result.failure(t)
    }
  }

  fun writeBytesToUri(context: Context, uri: Uri, bytes: ByteArray): Result<Uri> {
    return try {
      context.contentResolver.openOutputStream(uri)?.use { it.write(bytes) }
        ?: return Result.failure(IllegalStateException("Failed to open destination file."))
      Result.success(uri)
    } catch (t: Throwable) {
      Result.failure(t)
    }
  }

  fun createShareableImageUri(context: Context, bytes: ByteArray, fileName: String): Uri {
    val exportDir = File(context.cacheDir, "exports").apply { mkdirs() }
    val outFile = File(exportDir, fileName)
    FileOutputStream(outFile).use { it.write(bytes) }
    return FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", outFile)
  }

  fun createZipBytes(entries: List<Pair<String, ByteArray>>): ByteArray {
    val bos = java.io.ByteArrayOutputStream()
    val usedNames = mutableSetOf<String>()
    ZipOutputStream(bos).use { zos ->
      for ((rawName, data) in entries) {
        var entryName = rawName
        if (!usedNames.add(entryName)) {
          val base = rawName.substringBeforeLast('.')
          val ext = rawName.substringAfterLast('.', "")
          var counter = 2
          while (true) {
            val candidate = if (ext.isEmpty()) "${base}_$counter" else "${base}_$counter.$ext"
            if (usedNames.add(candidate)) {
              entryName = candidate
              break
            }
            counter++
          }
        }
        zos.putNextEntry(ZipEntry(entryName))
        zos.write(data)
        zos.closeEntry()
      }
    }
    return bos.toByteArray()
  }

  fun createShareableZipUri(
    context: Context,
    zipBytes: ByteArray,
    zipName: String = "ImageResizerPro_Batch.zip",
  ): Uri {
    val zipDir = File(context.cacheDir, "zips").apply { mkdirs() }
    val outFile = File(zipDir, zipName)
    FileOutputStream(outFile).use { it.write(zipBytes) }
    return FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", outFile)
  }

  private fun uniqueFile(dir: File, fileName: String): File {
    var candidate = File(dir, fileName)
    if (!candidate.exists()) return candidate
    val base = fileName.substringBeforeLast('.')
    val ext = fileName.substringAfterLast('.', "")
    var idx = 2
    while (candidate.exists()) {
      val name = if (ext.isEmpty()) "${base}_$idx" else "${base}_$idx.$ext"
      candidate = File(dir, name)
      idx++
    }
    return candidate
  }
}
