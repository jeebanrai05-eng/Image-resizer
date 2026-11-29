package com.example.model

import android.graphics.Bitmap
import java.util.UUID

enum class OutputFormat(
  val label: String,
  val extension: String,
  val mimeType: String,
  val supportsTransparency: Boolean,
  val supportsLossyQuality: Boolean,
) {
  JPG("JPG", "jpg", "image/jpeg", supportsTransparency = false, supportsLossyQuality = true),
  PNG("PNG", "png", "image/png", supportsTransparency = true, supportsLossyQuality = false),
  WEBP("WEBP", "webp", "image/webp", supportsTransparency = true, supportsLossyQuality = true),
  BMP("BMP", "bmp", "image/bmp", supportsTransparency = false, supportsLossyQuality = false),
}

enum class ResampleAlgorithm(val label: String, val description: String) {
  BICUBIC("Bicubic", "Catmull-Rom high-precision resampling"),
  BILINEAR("Bilinear", "Smooth fast linear interpolation"),
  NEAREST_NEIGHBOR("Nearest Neighbor", "Crisp pixel-exact edges"),
}

enum class ThemeMode(val label: String) {
  SYSTEM("System Default"),
  LIGHT("Studio Light"),
  DARK("Dark Slate"),
  AMOLED("AMOLED Black"),
}

enum class AppLanguage(val code: String, val label: String) {
  ENGLISH("en", "English"),
  SPANISH("es", "Español"),
  FRENCH("fr", "Français"),
  GERMAN("de", "Deutsch"),
  HINDI("hi", "हिन्दी"),
  JAPANESE("ja", "日本語"),
}

enum class PresetFitMode(val label: String, val description: String) {
  COVER_CROP("Cover (Crop)", "Fill exact dimensions without distortion"),
  CONTAIN_PAD("Contain (Fit)", "Fit whole image inside with background"),
  STRETCH("Stretch", "Scale directly to target width & height"),
}

enum class CropAspectMode(val label: String, val ratio: Float?) {
  FREE("Free", null),
  SQUARE_1_1("1:1", 1f),
  PORTRAIT_4_5("4:5", 4f / 5f),
  LANDSCAPE_16_9("16:9", 16f / 9f),
  STORY_9_16("9:16", 9f / 16f),
  PHOTO_3_2("3:2", 3f / 2f),
  CIRCLE("Circle", 1f),
  CUSTOM("Custom", null),
}

enum class EditorToolTab(val label: String) {
  RESIZE("Resize"),
  COMPRESS("Compress"),
  CROP("Crop"),
  CONVERT("Convert"),
}

data class CropSpec(
  val left: Float = 0f,
  val top: Float = 0f,
  val right: Float = 1f,
  val bottom: Float = 1f,
  val aspectMode: CropAspectMode = CropAspectMode.FREE,
  val customWidthRatio: Int = 16,
  val customHeightRatio: Int = 9,
  val rotationDegrees: Int = 0,
  val straightenDegrees: Float = 0f,
  val flipHorizontal: Boolean = false,
  val flipVertical: Boolean = false,
  val zoom: Float = 1f,
  val isCircular: Boolean = false,
)

data class ExifInfo(
  val cameraMake: String? = null,
  val cameraModel: String? = null,
  val dateTime: String? = null,
  val focalLength: String? = null,
  val iso: String? = null,
  val exposureTime: String? = null,
  val fNumber: String? = null,
  val dpiX: String? = null,
  val dpiY: String? = null,
  val colorSpace: String = "sRGB",
  val orientationLabel: String = "Normal (1)",
  val hasAlpha: Boolean = false,
  val bitmapConfig: String = "ARGB_8888",
  val extraTags: Map<String, String> = emptyMap(),
)

data class LoadedImage(
  val id: String = UUID.randomUUID().toString(),
  val uriString: String,
  val fileName: String,
  val mimeType: String,
  val formatLabel: String,
  val fileSizeBytes: Long,
  val width: Int,
  val height: Int,
  val aspectRatioLabel: String,
  val exifInfo: ExifInfo,
  val bitmap: Bitmap,
)

data class ProcessedImageResult(
  val outputBytes: ByteArray,
  val outputWidth: Int,
  val outputHeight: Int,
  val format: OutputFormat,
  val qualityUsed: Int,
  val iterations: Int,
  val targetBytes: Long?,
  val achievedTarget: Boolean,
  val statusNote: String,
  val previewBitmap: Bitmap,
  val suggestedFileName: String,
  val originalBytes: Long,
  val originalWidth: Int,
  val originalHeight: Int,
) {
  val reductionPercent: Float
    get() =
      if (originalBytes <= 0L) 0f
      else ((originalBytes - outputBytes.size).toFloat() / originalBytes.toFloat()) * 100f
}

data class SocialPreset(
  val id: String,
  val platform: String,
  val label: String,
  val width: Int,
  val height: Int,
  val isCustom: Boolean = false,
)

enum class BatchItemStatus {
  PENDING,
  PROCESSING,
  DONE,
  ERROR,
}

data class BatchItem(
  val id: String = UUID.randomUUID().toString(),
  val image: LoadedImage,
  val useGlobalSettings: Boolean = true,
  val customWidth: Int = image.width,
  val customHeight: Int = image.height,
  val customFormat: OutputFormat = OutputFormat.JPG,
  val customQuality: Int = 85,
  val customTargetKb: Int? = null,
  val status: BatchItemStatus = BatchItemStatus.PENDING,
  val result: ProcessedImageResult? = null,
  val errorMessage: String? = null,
)
