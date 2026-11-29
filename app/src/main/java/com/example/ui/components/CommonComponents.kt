package com.example.ui.components

import android.content.ClipData
import android.content.Intent
import android.graphics.Bitmap
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.draganddrop.dragAndDropTarget
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.CompareArrows
import androidx.compose.material.icons.filled.AddPhotoAlternate
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.CloudOff
import androidx.compose.material.icons.filled.Collections
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.FolderOpen
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.SwapHoriz
import androidx.compose.material.icons.filled.WarningAmber
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draganddrop.DragAndDropEvent
import androidx.compose.ui.draganddrop.DragAndDropTarget
import androidx.compose.ui.draganddrop.mimeTypes
import androidx.compose.ui.draganddrop.toAndroidDragEvent
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.engine.ImageProcessor
import com.example.model.LoadedImage
import com.example.model.ProcessedImageResult
import kotlin.math.roundToInt

@OptIn(ExperimentalLayoutApi::class, ExperimentalFoundationApi::class)
@Composable
fun StudioDropZoneCard(
  title: String,
  subtitle: String,
  activeImage: LoadedImage?,
  isLoading: Boolean,
  onPickSingle: () -> Unit,
  onPickMultiple: () -> Unit,
  onPickDocument: () -> Unit,
  onDropUris: (List<Uri>) -> Unit,
  onRemoveImage: () -> Unit,
  onInspectInfo: () -> Unit,
  modifier: Modifier = Modifier,
) {
  var isDragHovering by remember { mutableStateOf(false) }

  val dropTarget = remember {
    object : DragAndDropTarget {
      override fun onStarted(event: DragAndDropEvent) {
        isDragHovering = true
      }

      override fun onEnded(event: DragAndDropEvent) {
        isDragHovering = false
      }

      override fun onEntered(event: DragAndDropEvent) {
        isDragHovering = true
      }

      override fun onExited(event: DragAndDropEvent) {
        isDragHovering = false
      }

      override fun onDrop(event: DragAndDropEvent): Boolean {
        isDragHovering = false
        val androidEvent = event.toAndroidDragEvent()
        val clip: ClipData = androidEvent.clipData ?: return false
        val uris = buildList {
          for (i in 0 until clip.itemCount) {
            clip.getItemAt(i).uri?.let { add(it) }
          }
        }
        if (uris.isNotEmpty()) {
          onDropUris(uris)
          return true
        }
        return false
      }
    }
  }

  val borderColor =
    if (isDragHovering) MaterialTheme.colorScheme.primary
    else MaterialTheme.colorScheme.outline.copy(alpha = 0.7f)

  Card(
    modifier =
      modifier
        .fillMaxWidth()
        .dragAndDropTarget(
          shouldStartDragAndDrop = { event ->
            event.mimeTypes().any { it.startsWith("image/") } || event.mimeTypes().isEmpty()
          },
          target = dropTarget,
        ),
    shape = RoundedCornerShape(22.dp),
    colors =
      CardDefaults.cardColors(
        containerColor =
          if (isDragHovering) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.3f)
          else MaterialTheme.colorScheme.surface
      ),
    border = BorderStroke(if (isDragHovering) 2.dp else 1.dp, borderColor),
  ) {
    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
      if (isLoading) {
        Row(
          modifier = Modifier.fillMaxWidth().padding(vertical = 18.dp),
          horizontalArrangement = Arrangement.Center,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          CircularProgressIndicator(modifier = Modifier.size(28.dp), strokeWidth = 3.dp)
          Spacer(modifier = Modifier.width(12.dp))
          Text("Decoding image & reading EXIF metadata…", style = MaterialTheme.typography.bodyMedium)
        }
      } else if (activeImage != null) {
        Row(
          modifier = Modifier.fillMaxWidth(),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(14.dp),
        ) {
          Image(
            bitmap = activeImage.bitmap.asImageBitmap(),
            contentDescription = activeImage.fileName,
            contentScale = ContentScale.Crop,
            modifier =
              Modifier.size(84.dp)
                .clip(RoundedCornerShape(14.dp))
                .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(14.dp)),
          )
          Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(
              text = activeImage.fileName,
              style = MaterialTheme.typography.titleMedium,
              maxLines = 1,
              overflow = TextOverflow.Ellipsis,
            )
            Text(
              text =
                "${activeImage.width} × ${activeImage.height} px • ${ImageProcessor.formatBytes(activeImage.fileSizeBytes)}",
              style = MaterialTheme.typography.labelMedium,
              color = MaterialTheme.colorScheme.primary,
            )
            Text(
              text = "${activeImage.formatLabel} • Ratio ${activeImage.aspectRatioLabel}",
              style = MaterialTheme.typography.bodySmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
          }
          IconButton(
            onClick = onRemoveImage,
            modifier = Modifier.testTag("remove_active_image_button"),
          ) {
            Icon(
              imageVector = Icons.Default.DeleteOutline,
              contentDescription = "Remove image",
              tint = MaterialTheme.colorScheme.error,
            )
          }
        }

        FlowRow(
          horizontalArrangement = Arrangement.spacedBy(8.dp),
          verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          FilledTonalButton(
            onClick = onPickSingle,
            modifier = Modifier.testTag("replace_image_button"),
          ) {
            Icon(Icons.Default.SwapHoriz, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(6.dp))
            Text("Replace")
          }
          OutlinedButton(
            onClick = onPickMultiple,
            modifier = Modifier.testTag("add_batch_images_button"),
          ) {
            Icon(Icons.Default.Collections, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(6.dp))
            Text("Add to Batch")
          }
          OutlinedButton(onClick = onInspectInfo, modifier = Modifier.testTag("inspect_info_button")) {
            Text("EXIF & Info")
          }
        }
      } else {
        Column(
          modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp),
          horizontalAlignment = Alignment.CenterHorizontally,
          verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
          Surface(
            shape = CircleShape,
            color = MaterialTheme.colorScheme.primaryContainer,
            modifier = Modifier.size(56.dp),
          ) {
            Box(contentAlignment = Alignment.Center) {
              Icon(
                imageVector = Icons.Default.AddPhotoAlternate,
                contentDescription = "Upload image",
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(28.dp),
              )
            }
          }
          Text(text = title, style = MaterialTheme.typography.titleMedium)
          Text(
            text = subtitle,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
          FlowRow(
            horizontalArrangement = Arrangement.spacedBy(10.dp, Alignment.CenterHorizontally),
            verticalArrangement = Arrangement.spacedBy(8.dp),
          ) {
            Button(
              onClick = onPickSingle,
              modifier = Modifier.testTag("upload_single_button"),
            ) {
              Icon(Icons.Default.AddPhotoAlternate, contentDescription = null, modifier = Modifier.size(18.dp))
              Spacer(Modifier.width(8.dp))
              Text("Select Image")
            }
            FilledTonalButton(
              onClick = onPickMultiple,
              modifier = Modifier.testTag("upload_multiple_button"),
            ) {
              Icon(Icons.Default.Collections, contentDescription = null, modifier = Modifier.size(18.dp))
              Spacer(Modifier.width(8.dp))
              Text("Multi-Select")
            }
            OutlinedButton(
              onClick = onPickDocument,
              modifier = Modifier.testTag("upload_files_button"),
            ) {
              Icon(Icons.Default.FolderOpen, contentDescription = null, modifier = Modifier.size(18.dp))
              Spacer(Modifier.width(8.dp))
              Text("Browse Files")
            }
          }
        }
      }
    }
  }
}

@Composable
fun EmptyCanvasCard(
  title: String,
  message: String,
  onPickImage: () -> Unit,
  modifier: Modifier = Modifier,
) {
  Card(
    modifier = modifier.fillMaxWidth(),
    shape = RoundedCornerShape(22.dp),
    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
  ) {
    Column(
      modifier = Modifier.fillMaxWidth().padding(20.dp),
      horizontalAlignment = Alignment.CenterHorizontally,
      verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
      Image(
        painter = painterResource(id = R.drawable.img_empty_canvas),
        contentDescription = "No active image",
        contentScale = ContentScale.Crop,
        modifier =
          Modifier.fillMaxWidth().height(160.dp).clip(RoundedCornerShape(16.dp)),
      )
      Text(title, style = MaterialTheme.typography.titleLarge)
      Text(
        message,
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
      )
      Button(onClick = onPickImage, modifier = Modifier.testTag("empty_state_pick_button")) {
        Icon(Icons.Default.AddPhotoAlternate, contentDescription = null, modifier = Modifier.size(18.dp))
        Spacer(Modifier.width(8.dp))
        Text("Choose Image")
      }
    }
  }
}

@Composable
fun BeforeAfterComparisonCard(
  originalBitmap: Bitmap,
  originalBytes: Long,
  result: ProcessedImageResult,
  modifier: Modifier = Modifier,
) {
  var splitFraction by remember(result) { mutableFloatStateOf(0.5f) }
  val density = LocalDensity.current

  Card(
    modifier = modifier.fillMaxWidth(),
    shape = RoundedCornerShape(20.dp),
    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
  ) {
    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
          Icon(
            Icons.AutoMirrored.Filled.CompareArrows,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.primary,
            modifier = Modifier.size(18.dp),
          )
          Text("Before / After Split", style = MaterialTheme.typography.titleSmall)
        }
        val pct = result.reductionPercent
        val savedLabel =
          if (pct >= 0f) String.format("-%.1f%%", pct)
          else String.format("+%.1f%%", -pct)
        Surface(
          shape = RoundedCornerShape(8.dp),
          color =
            if (pct >= 0f) MaterialTheme.colorScheme.tertiaryContainer
            else MaterialTheme.colorScheme.secondaryContainer,
        ) {
          Text(
            text = savedLabel,
            style = MaterialTheme.typography.labelMedium,
            color =
              if (pct >= 0f) MaterialTheme.colorScheme.onTertiaryContainer
              else MaterialTheme.colorScheme.onSecondaryContainer,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
          )
        }
      }

      val aspect =
        if (result.outputHeight > 0) (result.outputWidth.toFloat() / result.outputHeight).coerceIn(0.6f, 2.2f)
        else 1.33f

      BoxWithConstraints(
        modifier =
          Modifier.fillMaxWidth()
            .aspectRatio(aspect)
            .clip(RoundedCornerShape(14.dp))
            .background(Color(0xFF0A0F1A))
            .pointerInput(result) {
              detectHorizontalDragGestures { change, _ ->
                change.consume()
                if (size.width > 0) {
                  splitFraction = (change.position.x / size.width.toFloat()).coerceIn(0.05f, 0.95f)
                }
              }
            }
      ) {
        val totalPx = with(density) { maxWidth.toPx() }
        val splitWidthDp = with(density) { (totalPx * splitFraction).toDp() }

        // After (Right / Full background)
        Image(
          bitmap = result.previewBitmap.asImageBitmap(),
          contentDescription = "Processed image",
          contentScale = ContentScale.Fit,
          modifier = Modifier.fillMaxSize(),
        )

        // Before (Clipped left portion)
        Box(modifier = Modifier.width(splitWidthDp).fillMaxHeight().clipToBounds()) {
          Image(
            bitmap = originalBitmap.asImageBitmap(),
            contentDescription = "Original image",
            contentScale = ContentScale.Fit,
            modifier = Modifier.width(this@BoxWithConstraints.maxWidth).fillMaxHeight(),
          )
        }

        // Divider Line + Handle
        Box(
          modifier =
            Modifier.offset { IntOffset((totalPx * splitFraction).roundToInt() - 2, 0) }
              .width(3.dp)
              .fillMaxHeight()
              .background(MaterialTheme.colorScheme.primary)
        )
        Surface(
          shape = CircleShape,
          color = MaterialTheme.colorScheme.primary,
          shadowElevation = 4.dp,
          modifier =
            Modifier.offset {
                IntOffset(
                  (totalPx * splitFraction).roundToInt() - with(density) { 14.dp.roundToPx() },
                  0,
                )
              }
              .align(Alignment.CenterStart)
              .size(28.dp),
        ) {
          Box(contentAlignment = Alignment.Center) {
            Icon(
              Icons.AutoMirrored.Filled.CompareArrows,
              contentDescription = "Drag comparison divider",
              tint = MaterialTheme.colorScheme.onPrimary,
              modifier = Modifier.size(16.dp),
            )
          }
        }

        // Corner labels
        Surface(
          color = Color.Black.copy(alpha = 0.65f),
          shape = RoundedCornerShape(6.dp),
          modifier = Modifier.align(Alignment.TopStart).padding(8.dp),
        ) {
          Text(
            "BEFORE • ${ImageProcessor.formatBytes(originalBytes)}",
            style = MaterialTheme.typography.labelSmall,
            color = Color.White,
            modifier = Modifier.padding(horizontal = 6.dp, vertical = 3.dp),
          )
        }
        Surface(
          color = Color.Black.copy(alpha = 0.65f),
          shape = RoundedCornerShape(6.dp),
          modifier = Modifier.align(Alignment.TopEnd).padding(8.dp),
        ) {
          Text(
            "AFTER • ${ImageProcessor.formatBytes(result.outputBytes.size.toLong())}",
            style = MaterialTheme.typography.labelSmall,
            color = Color(0xFF38BDF8),
            modifier = Modifier.padding(horizontal = 6.dp, vertical = 3.dp),
          )
        }
      }

      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
      ) {
        Text(
          "Original: ${result.originalWidth}×${result.originalHeight}",
          style = MaterialTheme.typography.labelSmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Text(
          "Output: ${result.outputWidth}×${result.outputHeight} (${result.format.label})",
          style = MaterialTheme.typography.labelSmall,
          color = MaterialTheme.colorScheme.primary,
        )
      }
    }
  }
}

@Composable
fun ExportPreviewDialog(
  result: ProcessedImageResult,
  fileName: String,
  onFileNameChange: (String) -> Unit,
  onDismiss: () -> Unit,
  onSaveGallery: () -> Unit,
  onSaveSaf: (Uri) -> Unit,
  onShare: () -> Uri?,
) {
  val context = LocalContext.current
  val fullName =
    "${ImageProcessor.sanitizeBaseFileName(fileName)}.${result.format.extension}"

  val safLauncher =
    rememberLauncherForActivityResult(
      contract = ActivityResultContracts.CreateDocument(result.format.mimeType)
    ) { uri ->
      if (uri != null) onSaveSaf(uri)
    }

  AlertDialog(
    onDismissRequest = onDismiss,
    title = {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Text("Export Preview", style = MaterialTheme.typography.titleLarge)
        IconButton(onClick = onDismiss) {
          Icon(Icons.Default.Close, contentDescription = "Close export dialog")
        }
      }
    },
    text = {
      Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Image(
          bitmap = result.previewBitmap.asImageBitmap(),
          contentDescription = "Export preview",
          contentScale = ContentScale.Fit,
          modifier =
            Modifier.fillMaxWidth()
              .height(180.dp)
              .clip(RoundedCornerShape(14.dp))
              .background(Color(0xFF0A0F1A)),
        )

        Surface(
          shape = RoundedCornerShape(12.dp),
          color =
            if (result.achievedTarget) MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.5f)
            else MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.6f),
        ) {
          Row(
            modifier = Modifier.fillMaxWidth().padding(10.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Icon(
              imageVector =
                if (result.achievedTarget) Icons.Default.CheckCircle
                else Icons.Default.WarningAmber,
              contentDescription = null,
              tint =
                if (result.achievedTarget) MaterialTheme.colorScheme.tertiary
                else MaterialTheme.colorScheme.secondary,
              modifier = Modifier.size(18.dp),
            )
            Text(result.statusNote, style = MaterialTheme.typography.bodySmall)
          }
        }

        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
        ) {
          Column {
            Text("Dimensions", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Text("${result.outputWidth} × ${result.outputHeight} px", style = MaterialTheme.typography.labelMedium)
          }
          Column(horizontalAlignment = Alignment.End) {
            Text("Output Size", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Text(
              "${ImageProcessor.formatBytes(result.outputBytes.size.toLong())} • ${result.format.label}",
              style = MaterialTheme.typography.labelMedium,
              color = MaterialTheme.colorScheme.primary,
            )
          }
        }

        OutlinedTextField(
          value = fileName,
          onValueChange = onFileNameChange,
          label = { Text("Output Filename") },
          suffix = { Text(".${result.format.extension}") },
          singleLine = true,
          modifier = Modifier.fillMaxWidth().testTag("export_filename_input"),
        )
      }
    },
    confirmButton = {
      Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          Button(
            onClick = onSaveGallery,
            modifier = Modifier.weight(1f).testTag("export_save_gallery_button"),
          ) {
            Icon(Icons.Default.Download, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(6.dp))
            Text("Save")
          }
          FilledTonalButton(
            onClick = { safLauncher.launch(fullName) },
            modifier = Modifier.weight(1f).testTag("export_save_as_button"),
          ) {
            Icon(Icons.Default.FolderOpen, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(6.dp))
            Text("Save As")
          }
        }
        OutlinedButton(
          onClick = {
            val uri = onShare() ?: return@OutlinedButton
            val sendIntent =
              Intent(Intent.ACTION_SEND).apply {
                type = result.format.mimeType
                putExtra(Intent.EXTRA_STREAM, uri)
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
              }
            context.startActivity(Intent.createChooser(sendIntent, "Share $fullName"))
          },
          modifier = Modifier.fillMaxWidth().testTag("export_share_button"),
        ) {
          Icon(Icons.Default.Share, contentDescription = null, modifier = Modifier.size(18.dp))
          Spacer(Modifier.width(6.dp))
          Text("Share Image")
        }
      }
    },
  )
}
