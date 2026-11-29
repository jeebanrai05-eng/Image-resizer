package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.unit.dp
import com.example.engine.ImageProcessor
import com.example.model.LoadedImage
import com.example.ui.components.EmptyCanvasCard
import java.util.Locale

@Composable
fun ImageInfoScreen(
  activeImage: LoadedImage?,
  onPickSingle: () -> Unit,
  modifier: Modifier = Modifier,
) {
  if (activeImage == null) {
    Box(modifier = modifier.fillMaxSize().padding(16.dp), contentAlignment = Alignment.Center) {
      EmptyCanvasCard(
        title = "No Image Selected",
        message = "Pick an image to inspect dimensions, aspect ratio, color space, DPI, and EXIF camera metadata.",
        onPickImage = onPickSingle,
      )
    }
    return
  }

  val megapixels =
    String.format(Locale.US, "%.2f MP", (activeImage.width.toLong() * activeImage.height) / 1_000_000.0)
  val exif = activeImage.exifInfo

  LazyColumn(
    modifier = modifier.fillMaxSize(),
    contentPadding = PaddingValues(16.dp),
    verticalArrangement = Arrangement.spacedBy(14.dp),
  ) {
    item {
      Image(
        bitmap = activeImage.bitmap.asImageBitmap(),
        contentDescription = activeImage.fileName,
        contentScale = ContentScale.Fit,
        modifier =
          Modifier.fillMaxWidth()
            .height(200.dp)
            .clip(RoundedCornerShape(18.dp))
            .background(Color(0xFF0A0F1A)),
      )
    }

    item {
      InfoSectionCard(
        title = "File & Dimensions",
        rows =
          listOf(
            "File Name" to activeImage.fileName,
            "Format" to "${activeImage.formatLabel} (${activeImage.mimeType})",
            "File Size" to
              "${ImageProcessor.formatBytes(activeImage.fileSizeBytes)} (${activeImage.fileSizeBytes} bytes)",
            "Dimensions" to "${activeImage.width} × ${activeImage.height} px ($megapixels)",
            "Aspect Ratio" to activeImage.aspectRatioLabel,
          ),
      )
    }

    item {
      InfoSectionCard(
        title = "Color & Pixel Format",
        rows =
          listOf(
            "Color Space" to exif.colorSpace,
            "Pixel Config" to exif.bitmapConfig,
            "Transparency (Alpha)" to if (exif.hasAlpha) "Supported / Present" else "Opaque",
            "Orientation" to exif.orientationLabel,
            "Horizontal DPI" to (exif.dpiX ?: "Not embedded"),
            "Vertical DPI" to (exif.dpiY ?: "Not embedded"),
          ),
      )
    }

    item {
      val cameraRows = buildList {
        add("Camera Make" to (exif.cameraMake ?: "Not available"))
        add("Camera Model" to (exif.cameraModel ?: "Not available"))
        add("Date Captured" to (exif.dateTime ?: "Not available"))
        add("Focal Length" to (exif.focalLength ?: "Not available"))
        add("Aperture" to (exif.fNumber ?: "Not available"))
        add("Exposure Time" to (exif.exposureTime ?: "Not available"))
        add("ISO Speed" to (exif.iso ?: "Not available"))
        exif.extraTags.forEach { (k, v) -> add(k to v) }
      }
      InfoSectionCard(title = "EXIF Metadata", rows = cameraRows)
    }
  }
}

@Composable
private fun InfoSectionCard(title: String, rows: List<Pair<String, String>>) {
  Card(
    shape = RoundedCornerShape(18.dp),
    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
  ) {
    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
      Text(title, style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.primary)
      rows.forEachIndexed { idx, (label, value) ->
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
        ) {
          Text(
            label,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.weight(0.42f),
          )
          Text(
            value,
            style = MaterialTheme.typography.labelMedium,
            modifier = Modifier.weight(0.58f),
          )
        }
        if (idx < rows.lastIndex) {
          HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
        }
      }
    }
  }
}
