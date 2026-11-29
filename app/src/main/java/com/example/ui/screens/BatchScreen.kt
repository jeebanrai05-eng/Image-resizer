package com.example.ui.screens

import android.content.Intent
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AddPhotoAlternate
import androidx.compose.material.icons.filled.Archive
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DeleteSweep
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.LocalizedLabels
import com.example.engine.ImageProcessor
import com.example.model.BatchItem
import com.example.model.BatchItemStatus
import com.example.model.OutputFormat
import com.example.ui.components.EmptyCanvasCard
import kotlin.math.roundToInt

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun BatchScreen(
  labels: LocalizedLabels,
  items: List<BatchItem>,
  usePercent: Boolean,
  scalePercent: Float,
  widthText: String,
  heightText: String,
  keepAspect: Boolean,
  format: OutputFormat,
  quality: Int,
  useTargetKb: Boolean,
  targetKbText: String,
  isProcessing: Boolean,
  progress: Pair<Int, Int>,
  lastZipBytes: ByteArray?,
  onPickMultiple: () -> Unit,
  onUsePercentChange: (Boolean) -> Unit,
  onScalePercentChange: (Float) -> Unit,
  onWidthChange: (String) -> Unit,
  onHeightChange: (String) -> Unit,
  onKeepAspectChange: (Boolean) -> Unit,
  onFormatChange: (OutputFormat) -> Unit,
  onQualityChange: (Int) -> Unit,
  onUseTargetKbChange: (Boolean) -> Unit,
  onTargetKbChange: (String) -> Unit,
  onUpdateItemSettings: (String, Boolean, Int, Int, OutputFormat, Int, Int?) -> Unit,
  onRemoveItem: (String) -> Unit,
  onClearQueue: () -> Unit,
  onRunBatch: () -> Unit,
  onSaveSingleItem: (BatchItem) -> Unit,
  onSaveZipSaf: (Uri) -> Unit,
  onBuildZipShareUri: () -> Uri?,
  modifier: Modifier = Modifier,
) {
  val context = LocalContext.current
  var editingItem by remember { mutableStateOf<BatchItem?>(null) }

  val zipSafLauncher =
    rememberLauncherForActivityResult(
      contract = ActivityResultContracts.CreateDocument("application/zip")
    ) { uri ->
      if (uri != null) onSaveZipSaf(uri)
    }

  editingItem?.let { item ->
    BatchItemSettingsDialog(
      item = item,
      onDismiss = { editingItem = null },
      onSave = { useGlobal, w, h, fmt, q, kb ->
        onUpdateItemSettings(item.id, useGlobal, w, h, fmt, q, kb)
        editingItem = null
      },
    )
  }

  LazyColumn(
    modifier = modifier.fillMaxSize(),
    contentPadding = PaddingValues(16.dp),
    verticalArrangement = Arrangement.spacedBy(14.dp),
  ) {
    // Header Actions
    item {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Column {
          Text(labels.batchProcessing, style = MaterialTheme.typography.headlineSmall)
          Text(
            "${items.size} image(s) queued",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
          FilledTonalButton(
            onClick = onPickMultiple,
            modifier = Modifier.testTag("batch_add_images_button"),
          ) {
            Icon(Icons.Default.AddPhotoAlternate, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(6.dp))
            Text("Add")
          }
          if (items.isNotEmpty()) {
            IconButton(onClick = onClearQueue, modifier = Modifier.testTag("batch_clear_button")) {
              Icon(Icons.Default.DeleteSweep, contentDescription = "Clear batch queue")
            }
          }
        }
      }
    }

    if (items.isEmpty()) {
      item {
        EmptyCanvasCard(
          title = "Batch Queue Empty",
          message = "Select multiple images at once to resize, compress, convert, and download together as a ZIP archive.",
          onPickImage = onPickMultiple,
        )
      }
      return@LazyColumn
    }

    // Global Batch Settings Card
    item {
      Card(
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
      ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
          Text("Global Batch Settings", style = MaterialTheme.typography.titleMedium)

          Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            FilterChip(
              selected = usePercent,
              onClick = { onUsePercentChange(true) },
              label = { Text("% Scale") },
            )
            FilterChip(
              selected = !usePercent,
              onClick = { onUsePercentChange(false) },
              label = { Text("Exact Width/Height") },
            )
          }

          if (usePercent) {
            Column {
              Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text("Scale Factor", style = MaterialTheme.typography.bodyMedium)
                Text("${scalePercent.roundToInt()}%", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
              }
              Slider(
                value = scalePercent,
                onValueChange = onScalePercentChange,
                valueRange = 10f..200f,
              )
            }
          } else {
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
              OutlinedTextField(
                value = widthText,
                onValueChange = onWidthChange,
                label = { Text("Width (px)") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                singleLine = true,
                modifier = Modifier.weight(1f),
              )
              OutlinedTextField(
                value = heightText,
                onValueChange = onHeightChange,
                label = { Text("Height (px)") },
                enabled = !keepAspect,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                singleLine = true,
                modifier = Modifier.weight(1f),
              )
            }
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.SpaceBetween,
              verticalAlignment = Alignment.CenterVertically,
            ) {
              Text("Maintain each image's aspect ratio", style = MaterialTheme.typography.bodySmall)
              Switch(checked = keepAspect, onCheckedChange = onKeepAspectChange)
            }
          }

          FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutputFormat.entries.forEach { fmt ->
              FilterChip(
                selected = format == fmt,
                onClick = { onFormatChange(fmt) },
                label = { Text(fmt.label) },
              )
            }
          }

          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Text("Compress to target KB per image", style = MaterialTheme.typography.bodySmall)
            Switch(checked = useTargetKb, onCheckedChange = onUseTargetKbChange)
          }

          if (useTargetKb) {
            OutlinedTextField(
              value = targetKbText,
              onValueChange = onTargetKbChange,
              label = { Text("Max Size (KB)") },
              keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
              singleLine = true,
              modifier = Modifier.fillMaxWidth(),
            )
          } else if (format.supportsLossyQuality) {
            Column {
              Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text("Quality", style = MaterialTheme.typography.bodyMedium)
                Text("$quality%", style = MaterialTheme.typography.labelMedium)
              }
              Slider(
                value = quality.toFloat(),
                onValueChange = { onQualityChange(it.roundToInt()) },
                valueRange = 10f..100f,
              )
            }
          }

          if (isProcessing) {
            val (done, total) = progress
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
              LinearProgressIndicator(
                progress = { if (total > 0) done.toFloat() / total.toFloat() else 0f },
                modifier = Modifier.fillMaxWidth(),
              )
              Text(
                "Processing $done of $total…",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.primary,
              )
            }
          }

          Button(
            onClick = onRunBatch,
            enabled = !isProcessing,
            modifier = Modifier.fillMaxWidth().testTag("batch_process_all_button"),
          ) {
            Icon(Icons.Default.PlayArrow, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(6.dp))
            Text("Process ${items.size} Image(s)")
          }

          if (lastZipBytes != null) {
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
              FilledTonalButton(
                onClick = { zipSafLauncher.launch("ImageResizerPro_Batch.zip") },
                modifier = Modifier.weight(1f).testTag("batch_download_zip_button"),
              ) {
                Icon(Icons.Default.Archive, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                Text("Save ZIP (${ImageProcessor.formatBytes(lastZipBytes.size.toLong())})")
              }
              OutlinedButton(
                onClick = {
                  val uri = onBuildZipShareUri() ?: return@OutlinedButton
                  val shareIntent =
                    Intent(Intent.ACTION_SEND).apply {
                      type = "application/zip"
                      putExtra(Intent.EXTRA_STREAM, uri)
                      addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                    }
                  context.startActivity(Intent.createChooser(shareIntent, "Share Batch ZIP"))
                },
                modifier = Modifier.testTag("batch_share_zip_button"),
              ) {
                Icon(Icons.Default.Share, contentDescription = "Share ZIP", modifier = Modifier.size(18.dp))
              }
            }
          }
        }
      }
    }

    // Queued Items
    items(items, key = { it.id }) { item ->
      BatchItemRow(
        item = item,
        onEditIndividual = { editingItem = item },
        onRemove = { onRemoveItem(item.id) },
        onSaveSingle = { onSaveSingleItem(item) },
      )
    }
  }
}

@Composable
private fun BatchItemRow(
  item: BatchItem,
  onEditIndividual: () -> Unit,
  onRemove: () -> Unit,
  onSaveSingle: () -> Unit,
) {
  Card(
    shape = RoundedCornerShape(16.dp),
    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
  ) {
    Row(
      modifier = Modifier.fillMaxWidth().padding(12.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
      Image(
        bitmap = item.image.bitmap.asImageBitmap(),
        contentDescription = item.image.fileName,
        contentScale = ContentScale.Crop,
        modifier =
          Modifier.size(58.dp)
            .clip(RoundedCornerShape(10.dp))
            .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(10.dp)),
      )
      Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
        Text(
          item.image.fileName,
          style = MaterialTheme.typography.titleSmall,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
        )
        Text(
          "${item.image.width}×${item.image.height} • ${ImageProcessor.formatBytes(item.image.fileSizeBytes)}",
          style = MaterialTheme.typography.labelSmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        val res = item.result
        if (res != null) {
          Text(
            "Done: ${res.outputWidth}×${res.outputHeight} • ${ImageProcessor.formatBytes(res.outputBytes.size.toLong())} (${res.format.label})",
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.tertiary,
          )
        } else {
          Surface(
            shape = RoundedCornerShape(6.dp),
            color = MaterialTheme.colorScheme.surfaceVariant,
          ) {
            Text(
              if (item.useGlobalSettings) "Global settings"
              else "Custom: ${item.customWidth}×${item.customHeight} ${item.customFormat.label}",
              style = MaterialTheme.typography.labelSmall,
              modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
            )
          }
        }
      }

      when (item.status) {
        BatchItemStatus.PROCESSING ->
          CircularProgressIndicator(modifier = Modifier.size(20.dp), strokeWidth = 2.dp)
        BatchItemStatus.DONE ->
          IconButton(onClick = onSaveSingle) {
            Icon(
              Icons.Default.Download,
              contentDescription = "Save processed image",
              tint = MaterialTheme.colorScheme.tertiary,
            )
          }
        BatchItemStatus.ERROR ->
          Icon(
            Icons.Default.ErrorOutline,
            contentDescription = item.errorMessage ?: "Error",
            tint = MaterialTheme.colorScheme.error,
          )
        BatchItemStatus.PENDING -> {}
      }

      IconButton(onClick = onEditIndividual) {
        Icon(Icons.Default.Tune, contentDescription = "Individual image settings")
      }
      IconButton(onClick = onRemove) {
        Icon(Icons.Default.Close, contentDescription = "Remove from queue")
      }
    }
  }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun BatchItemSettingsDialog(
  item: BatchItem,
  onDismiss: () -> Unit,
  onSave: (Boolean, Int, Int, OutputFormat, Int, Int?) -> Unit,
) {
  var useGlobal by remember { mutableStateOf(item.useGlobalSettings) }
  var wText by remember { mutableStateOf(item.customWidth.toString()) }
  var hText by remember { mutableStateOf(item.customHeight.toString()) }
  var format by remember { mutableStateOf(item.customFormat) }
  var quality by remember { mutableIntStateOf(item.customQuality) }
  var targetKbText by remember { mutableStateOf(item.customTargetKb?.toString() ?: "") }

  AlertDialog(
    onDismissRequest = onDismiss,
    title = { Text("Settings: ${item.image.fileName}", maxLines = 1, overflow = TextOverflow.Ellipsis) },
    text = {
      Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Text("Use Global Settings", style = MaterialTheme.typography.bodyMedium)
          Switch(checked = useGlobal, onCheckedChange = { useGlobal = it })
        }

        if (!useGlobal) {
          Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedTextField(
              value = wText,
              onValueChange = { wText = it.filter { c -> c.isDigit() }.take(5) },
              label = { Text("Width") },
              keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
              singleLine = true,
              modifier = Modifier.weight(1f),
            )
            OutlinedTextField(
              value = hText,
              onValueChange = { hText = it.filter { c -> c.isDigit() }.take(5) },
              label = { Text("Height") },
              keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
              singleLine = true,
              modifier = Modifier.weight(1f),
            )
          }
          FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            OutputFormat.entries.forEach { fmt ->
              FilterChip(
                selected = format == fmt,
                onClick = { format = fmt },
                label = { Text(fmt.label) },
              )
            }
          }
          if (format.supportsLossyQuality) {
            Text("Quality: $quality%", style = MaterialTheme.typography.labelMedium)
            Slider(
              value = quality.toFloat(),
              onValueChange = { quality = it.roundToInt() },
              valueRange = 10f..100f,
            )
          }
          OutlinedTextField(
            value = targetKbText,
            onValueChange = { targetKbText = it.filter { c -> c.isDigit() }.take(6) },
            label = { Text("Optional Target KB") },
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
            singleLine = true,
            modifier = Modifier.fillMaxWidth(),
          )
        }
      }
    },
    confirmButton = {
      Button(
        onClick = {
          onSave(
            useGlobal,
            wText.toIntOrNull() ?: item.image.width,
            hText.toIntOrNull() ?: item.image.height,
            format,
            quality,
            targetKbText.toIntOrNull(),
          )
        }
      ) { Text("Save") }
    },
    dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } },
  )
}
