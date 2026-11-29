package com.example.ui.screens

import android.graphics.Bitmap
import android.graphics.Color as AndroidColor
import android.net.Uri
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.CompareArrows
import androidx.compose.material.icons.automirrored.filled.RotateLeft
import androidx.compose.material.icons.automirrored.filled.RotateRight
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Flip
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.LockOpen
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.RestartAlt
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.engine.ImageProcessor
import com.example.model.CropAspectMode
import com.example.model.CropSpec
import com.example.model.EditorToolTab
import com.example.model.LoadedImage
import com.example.model.OutputFormat
import com.example.model.ProcessedImageResult
import com.example.model.ResampleAlgorithm
import com.example.ui.components.BeforeAfterComparisonCard
import com.example.ui.components.EmptyCanvasCard
import com.example.ui.components.ExportPreviewDialog
import kotlin.math.roundToInt

@Composable
fun EditorScreen(
  activeImage: LoadedImage?,
  workingBitmap: Bitmap?,
  activeToolTab: EditorToolTab,
  isProcessing: Boolean,
  processedResult: ProcessedImageResult?,
  exportFileName: String,
  isExpandedWidth: Boolean,
  // Resize
  resizeWidthText: String,
  resizeHeightText: String,
  resizePercent: Float,
  resizeUsePercent: Boolean,
  lockAspectRatio: Boolean,
  resampleAlgorithm: ResampleAlgorithm,
  // Compress
  compressUseTargetSize: Boolean,
  compressTargetValueText: String,
  compressTargetUnitIsMb: Boolean,
  compressQuality: Int,
  compressFormat: OutputFormat,
  // Crop
  cropSpec: CropSpec,
  // Convert
  convertFormat: OutputFormat,
  convertQuality: Int,
  convertBgColor: Int,
  // Callbacks
  onPickSingle: () -> Unit,
  onSelectTab: (EditorToolTab) -> Unit,
  onResetToOriginal: () -> Unit,
  onOpenImageInfo: () -> Unit,
  onResizeWidthChange: (String) -> Unit,
  onResizeHeightChange: (String) -> Unit,
  onResizePercentChange: (Float) -> Unit,
  onResizeUsePercentChange: (Boolean) -> Unit,
  onToggleAspectLock: (Boolean) -> Unit,
  onSelectAlgorithm: (ResampleAlgorithm) -> Unit,
  onApplyResizePreset: (Int, Int) -> Unit,
  onExecuteResize: () -> Unit,
  onCompressUseTargetChange: (Boolean) -> Unit,
  onCompressTargetValueChange: (String) -> Unit,
  onCompressUnitIsMbChange: (Boolean) -> Unit,
  onSelectCompressPresetKb: (Int) -> Unit,
  onCompressQualityChange: (Int) -> Unit,
  onSelectCompressFormat: (OutputFormat) -> Unit,
  onExecuteCompression: () -> Unit,
  onCropRectChange: (Float, Float, Float, Float) -> Unit,
  onSelectCropAspectMode: (CropAspectMode) -> Unit,
  onCustomCropDimensions: (Int, Int) -> Unit,
  onRotateCrop90: (Boolean) -> Unit,
  onStraightenChange: (Float) -> Unit,
  onFlipHorizontal: () -> Unit,
  onFlipVertical: () -> Unit,
  onCropZoomChange: (Float) -> Unit,
  onResetCrop: () -> Unit,
  onExecuteCrop: () -> Unit,
  onSelectConvertFormat: (OutputFormat) -> Unit,
  onConvertQualityChange: (Int) -> Unit,
  onConvertBgColorChange: (Int) -> Unit,
  onExecuteConvert: () -> Unit,
  onExportFileNameChange: (String) -> Unit,
  onSaveGallery: () -> Unit,
  onSaveSaf: (Uri) -> Unit,
  onShareProcessed: () -> Uri?,
  modifier: Modifier = Modifier,
) {
  if (activeImage == null || workingBitmap == null) {
    Box(modifier = modifier.fillMaxSize().padding(16.dp), contentAlignment = Alignment.Center) {
      EmptyCanvasCard(
        title = "Studio Canvas Ready",
        message = "Pick a JPG, PNG, WEBP, BMP, GIF, or HEIC image to resize, compress, crop, or convert.",
        onPickImage = onPickSingle,
      )
    }
    return
  }

  var showExportDialog by remember { mutableStateOf(false) }
  var showCompareMode by remember(processedResult) { mutableStateOf(processedResult != null) }

  if (showExportDialog && processedResult != null) {
    ExportPreviewDialog(
      result = processedResult,
      fileName = exportFileName,
      onFileNameChange = onExportFileNameChange,
      onDismiss = { showExportDialog = false },
      onSaveGallery = onSaveGallery,
      onSaveSaf = onSaveSaf,
      onShare = onShareProcessed,
    )
  }

  val previewSection: @Composable () -> Unit = {
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
      // Canvas Header Bar
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Column(modifier = Modifier.weight(1f)) {
          Text(
            "${workingBitmap.width} × ${workingBitmap.height} px",
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.primary,
          )
          Text(
            "Orig: ${activeImage.width}×${activeImage.height} • ${ImageProcessor.formatBytes(activeImage.fileSizeBytes)}",
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
        }
        Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
          if (processedResult != null) {
            IconButton(
              onClick = { showCompareMode = !showCompareMode },
              modifier = Modifier.testTag("toggle_compare_button"),
            ) {
              Icon(
                Icons.AutoMirrored.Filled.CompareArrows,
                contentDescription = "Toggle comparison",
                tint =
                  if (showCompareMode) MaterialTheme.colorScheme.primary
                  else MaterialTheme.colorScheme.onSurfaceVariant,
              )
            }
          }
          IconButton(onClick = onOpenImageInfo) {
            Icon(Icons.Default.Info, contentDescription = "Image EXIF Info")
          }
          IconButton(onClick = onResetToOriginal, modifier = Modifier.testTag("reset_original_button")) {
            Icon(Icons.Default.RestartAlt, contentDescription = "Reset to original")
          }
        }
      }

      if (activeToolTab == EditorToolTab.CROP) {
        InteractiveCropCanvas(
          bitmap = workingBitmap,
          cropSpec = cropSpec,
          onCropRectChanged = onCropRectChange,
          modifier = Modifier.fillMaxWidth().height(290.dp),
        )
      } else if (showCompareMode && processedResult != null) {
        BeforeAfterComparisonCard(
          originalBitmap = activeImage.bitmap,
          originalBytes = activeImage.fileSizeBytes,
          result = processedResult,
        )
      } else {
        Box(
          modifier =
            Modifier.fillMaxWidth()
              .height(250.dp)
              .clip(RoundedCornerShape(18.dp))
              .background(Color(0xFF0A0F1A))
              .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(18.dp)),
          contentAlignment = Alignment.Center,
        ) {
          Image(
            bitmap = (processedResult?.previewBitmap ?: workingBitmap).asImageBitmap(),
            contentDescription = "Active canvas preview",
            contentScale = ContentScale.Fit,
            modifier = Modifier.fillMaxSize().padding(8.dp),
          )
          if (isProcessing) {
            Surface(
              color = Color.Black.copy(alpha = 0.72f),
              shape = RoundedCornerShape(14.dp),
            ) {
              Row(
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
              ) {
                CircularProgressIndicator(modifier = Modifier.size(22.dp), strokeWidth = 2.5.dp)
                Text("Processing…", color = Color.White, style = MaterialTheme.typography.bodyMedium)
              }
            }
          }
        }
      }

      AnimatedVisibility(visible = processedResult != null) {
        processedResult?.let { res ->
          Card(
            shape = RoundedCornerShape(16.dp),
            colors =
              CardDefaults.cardColors(
                containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.35f)
              ),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.4f)),
          ) {
            Row(
              modifier = Modifier.fillMaxWidth().padding(12.dp),
              horizontalArrangement = Arrangement.SpaceBetween,
              verticalAlignment = Alignment.CenterVertically,
            ) {
              Column(modifier = Modifier.weight(1f)) {
                Text(
                  "Ready: ${res.outputWidth}×${res.outputHeight} • ${ImageProcessor.formatBytes(res.outputBytes.size.toLong())}",
                  style = MaterialTheme.typography.titleSmall,
                )
                Text(
                  res.statusNote,
                  style = MaterialTheme.typography.bodySmall,
                  color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
              }
              Spacer(Modifier.width(8.dp))
              Button(
                onClick = { showExportDialog = true },
                modifier = Modifier.testTag("open_export_dialog_button"),
              ) {
                Icon(Icons.Default.Download, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                Text("Export")
              }
            }
          }
        }
      }
    }
  }

  val controlsSection: @Composable () -> Unit = {
    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
      SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
        EditorToolTab.entries.forEachIndexed { idx, tab ->
          SegmentedButton(
            selected = activeToolTab == tab,
            onClick = { onSelectTab(tab) },
            shape = SegmentedButtonDefaults.itemShape(idx, EditorToolTab.entries.size),
            modifier = Modifier.testTag("editor_tab_${tab.name.lowercase()}"),
          ) {
            Text(tab.label, maxLines = 1)
          }
        }
      }

      when (activeToolTab) {
        EditorToolTab.RESIZE ->
          ResizeToolPanel(
            sourceWidth = workingBitmap.width,
            sourceHeight = workingBitmap.height,
            widthText = resizeWidthText,
            heightText = resizeHeightText,
            percent = resizePercent,
            usePercent = resizeUsePercent,
            lockAspectRatio = lockAspectRatio,
            algorithm = resampleAlgorithm,
            isProcessing = isProcessing,
            onWidthChange = onResizeWidthChange,
            onHeightChange = onResizeHeightChange,
            onPercentChange = onResizePercentChange,
            onUsePercentChange = onResizeUsePercentChange,
            onToggleAspectLock = onToggleAspectLock,
            onSelectAlgorithm = onSelectAlgorithm,
            onApplyPreset = onApplyResizePreset,
            onExecute = onExecuteResize,
          )

        EditorToolTab.COMPRESS ->
          CompressToolPanel(
            originalBytes = activeImage.fileSizeBytes,
            useTargetSize = compressUseTargetSize,
            targetValueText = compressTargetValueText,
            unitIsMb = compressTargetUnitIsMb,
            quality = compressQuality,
            format = compressFormat,
            isProcessing = isProcessing,
            onUseTargetChange = onCompressUseTargetChange,
            onTargetValueChange = onCompressTargetValueChange,
            onUnitChange = onCompressUnitIsMbChange,
            onSelectPresetKb = onSelectCompressPresetKb,
            onQualityChange = onCompressQualityChange,
            onSelectFormat = onSelectCompressFormat,
            onExecute = onExecuteCompression,
          )

        EditorToolTab.CROP ->
          CropToolPanel(
            cropSpec = cropSpec,
            isProcessing = isProcessing,
            onSelectAspectMode = onSelectCropAspectMode,
            onCustomRatio = onCustomCropDimensions,
            onRotate90 = onRotateCrop90,
            onStraightenChange = onStraightenChange,
            onFlipH = onFlipHorizontal,
            onFlipV = onFlipVertical,
            onZoomChange = onCropZoomChange,
            onReset = onResetCrop,
            onExecute = onExecuteCrop,
          )

        EditorToolTab.CONVERT ->
          ConvertToolPanel(
            sourceFormat = activeImage.formatLabel,
            hasAlpha = workingBitmap.hasAlpha(),
            selectedFormat = convertFormat,
            quality = convertQuality,
            bgColor = convertBgColor,
            isProcessing = isProcessing,
            onSelectFormat = onSelectConvertFormat,
            onQualityChange = onConvertQualityChange,
            onBgColorChange = onConvertBgColorChange,
            onExecute = onExecuteConvert,
          )
      }
    }
  }

  if (isExpandedWidth) {
    Row(
      modifier = modifier.fillMaxSize().padding(16.dp),
      horizontalArrangement = Arrangement.spacedBy(16.dp),
    ) {
      LazyColumn(modifier = Modifier.weight(1f), contentPadding = PaddingValues(bottom = 24.dp)) {
        item { previewSection() }
      }
      LazyColumn(modifier = Modifier.weight(1f), contentPadding = PaddingValues(bottom = 24.dp)) {
        item { controlsSection() }
      }
    }
  } else {
    LazyColumn(
      modifier = modifier.fillMaxSize(),
      contentPadding = PaddingValues(16.dp),
      verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
      item { previewSection() }
      item { controlsSection() }
    }
  }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ResizeToolPanel(
  sourceWidth: Int,
  sourceHeight: Int,
  widthText: String,
  heightText: String,
  percent: Float,
  usePercent: Boolean,
  lockAspectRatio: Boolean,
  algorithm: ResampleAlgorithm,
  isProcessing: Boolean,
  onWidthChange: (String) -> Unit,
  onHeightChange: (String) -> Unit,
  onPercentChange: (Float) -> Unit,
  onUsePercentChange: (Boolean) -> Unit,
  onToggleAspectLock: (Boolean) -> Unit,
  onSelectAlgorithm: (ResampleAlgorithm) -> Unit,
  onApplyPreset: (Int, Int) -> Unit,
  onExecute: () -> Unit,
) {
  Card(
    shape = RoundedCornerShape(20.dp),
    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
  ) {
    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Text("Resize Dimensions", style = MaterialTheme.typography.titleMedium)
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
          FilterChip(
            selected = !usePercent,
            onClick = { onUsePercentChange(false) },
            label = { Text("Pixels") },
          )
          FilterChip(
            selected = usePercent,
            onClick = { onUsePercentChange(true) },
            label = { Text("% Scale") },
          )
        }
      }

      if (usePercent) {
        Column {
          Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text("Scale Percentage", style = MaterialTheme.typography.bodyMedium)
            Text("${percent.roundToInt()}% (${widthText}×${heightText})", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
          }
          Slider(
            value = percent,
            onValueChange = onPercentChange,
            valueRange = 10f..300f,
            modifier = Modifier.testTag("resize_percent_slider"),
          )
          FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            listOf(25, 50, 75, 100, 150, 200).forEach { p ->
              FilterChip(
                selected = percent.roundToInt() == p,
                onClick = { onPercentChange(p.toFloat()) },
                label = { Text("$p%") },
              )
            }
          }
        }
      } else {
        Row(
          modifier = Modifier.fillMaxWidth(),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          OutlinedTextField(
            value = widthText,
            onValueChange = onWidthChange,
            label = { Text("Width (px)") },
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
            singleLine = true,
            modifier = Modifier.weight(1f).testTag("resize_width_input"),
          )
          IconButton(
            onClick = { onToggleAspectLock(!lockAspectRatio) },
            modifier = Modifier.testTag("aspect_lock_toggle"),
          ) {
            Icon(
              imageVector = if (lockAspectRatio) Icons.Default.Lock else Icons.Default.LockOpen,
              contentDescription = if (lockAspectRatio) "Aspect ratio locked" else "Aspect ratio unlocked",
              tint =
                if (lockAspectRatio) MaterialTheme.colorScheme.primary
                else MaterialTheme.colorScheme.onSurfaceVariant,
            )
          }
          OutlinedTextField(
            value = heightText,
            onValueChange = onHeightChange,
            label = { Text("Height (px)") },
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
            singleLine = true,
            modifier = Modifier.weight(1f).testTag("resize_height_input"),
          )
        }
      }

      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Text(
          if (lockAspectRatio) "Aspect ratio locked (prevents distortion)"
          else "Aspect ratio unlocked (free stretch)",
          style = MaterialTheme.typography.bodySmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Switch(checked = lockAspectRatio, onCheckedChange = onToggleAspectLock)
      }

      Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text("Quick Dimension Presets", style = MaterialTheme.typography.labelLarge)
        FlowRow(
          horizontalArrangement = Arrangement.spacedBy(8.dp),
          verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
          listOf(
            "640×480" to (640 to 480),
            "800×600" to (800 to 600),
            "1280×720" to (1280 to 720),
            "1920×1080" to (1920 to 1080),
            "1080×1080" to (1080 to 1080),
          ).forEach { (label, dims) ->
            FilterChip(
              selected = widthText == dims.first.toString() && heightText == dims.second.toString(),
              onClick = { onApplyPreset(dims.first, dims.second) },
              label = { Text(label) },
            )
          }
        }
      }

      Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text("Resampling Algorithm", style = MaterialTheme.typography.labelLarge)
        FlowRow(
          horizontalArrangement = Arrangement.spacedBy(8.dp),
          verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
          ResampleAlgorithm.entries.forEach { algo ->
            FilterChip(
              selected = algorithm == algo,
              onClick = { onSelectAlgorithm(algo) },
              label = { Text(algo.label) },
              modifier = Modifier.testTag("algo_${algo.name.lowercase()}"),
            )
          }
        }
        Text(
          algorithm.description,
          style = MaterialTheme.typography.bodySmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
      }

      Surface(
        shape = RoundedCornerShape(12.dp),
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
      ) {
        Row(
          modifier = Modifier.fillMaxWidth().padding(12.dp),
          horizontalArrangement = Arrangement.SpaceBetween,
        ) {
          Text("Original: $sourceWidth × $sourceHeight", style = MaterialTheme.typography.labelMedium)
          Text(
            "New: ${widthText.ifEmpty { "?" }} × ${heightText.ifEmpty { "?" }}",
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.primary,
          )
        }
      }

      Button(
        onClick = onExecute,
        enabled = !isProcessing && (widthText.toIntOrNull() ?: 0) > 0 && (heightText.toIntOrNull() ?: 0) > 0,
        modifier = Modifier.fillMaxWidth().testTag("apply_resize_button"),
      ) {
        Text("Apply Resize & Preview")
      }
    }
  }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun CompressToolPanel(
  originalBytes: Long,
  useTargetSize: Boolean,
  targetValueText: String,
  unitIsMb: Boolean,
  quality: Int,
  format: OutputFormat,
  isProcessing: Boolean,
  onUseTargetChange: (Boolean) -> Unit,
  onTargetValueChange: (String) -> Unit,
  onUnitChange: (Boolean) -> Unit,
  onSelectPresetKb: (Int) -> Unit,
  onQualityChange: (Int) -> Unit,
  onSelectFormat: (OutputFormat) -> Unit,
  onExecute: () -> Unit,
) {
  Card(
    shape = RoundedCornerShape(20.dp),
    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
  ) {
    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Text("Compression Engine", style = MaterialTheme.typography.titleMedium)
        Text(
          "Orig: ${ImageProcessor.formatBytes(originalBytes)}",
          style = MaterialTheme.typography.labelMedium,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
      }

      Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        FilterChip(
          selected = useTargetSize,
          onClick = { onUseTargetChange(true) },
          label = { Text("Target Size (KB/MB)") },
          modifier = Modifier.testTag("compress_mode_target"),
        )
        FilterChip(
          selected = !useTargetSize,
          onClick = { onUseTargetChange(false) },
          label = { Text("Manual Quality %") },
          modifier = Modifier.testTag("compress_mode_quality"),
        )
      }

      if (useTargetSize) {
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(8.dp),
          verticalAlignment = Alignment.CenterVertically,
        ) {
          OutlinedTextField(
            value = targetValueText,
            onValueChange = onTargetValueChange,
            label = { Text("Target Size") },
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
            singleLine = true,
            modifier = Modifier.weight(1f).testTag("compress_target_input"),
          )
          FilterChip(
            selected = !unitIsMb,
            onClick = { onUnitChange(false) },
            label = { Text("KB") },
          )
          FilterChip(
            selected = unitIsMb,
            onClick = { onUnitChange(true) },
            label = { Text("MB") },
          )
        }

        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
          Text("Quick Target Presets", style = MaterialTheme.typography.labelLarge)
          FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
          ) {
            listOf(10, 20, 50, 100, 200, 500, 1024).forEach { kb ->
              val label = if (kb >= 1024) "1 MB" else "$kb KB"
              FilterChip(
                selected =
                  (!unitIsMb && targetValueText == kb.toString()) ||
                    (unitIsMb && kb == 1024 && targetValueText == "1"),
                onClick = { onSelectPresetKb(kb) },
                label = { Text(label) },
                modifier = Modifier.testTag("compress_preset_${kb}kb"),
              )
            }
          }
        }

        Text(
          "Uses iterative quality binary search and gentle dimension scaling when needed to approach your target size while preserving maximum detail.",
          style = MaterialTheme.typography.bodySmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
      } else {
        Column {
          Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text("Compression Quality", style = MaterialTheme.typography.bodyMedium)
            Text("$quality%", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
          }
          Slider(
            value = quality.toFloat(),
            onValueChange = { onQualityChange(it.roundToInt()) },
            valueRange = 1f..100f,
            modifier = Modifier.testTag("compress_quality_slider"),
          )
        }
      }

      Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text("Output Format", style = MaterialTheme.typography.labelLarge)
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
          listOf(OutputFormat.JPG, OutputFormat.WEBP, OutputFormat.PNG).forEach { fmt ->
            FilterChip(
              selected = format == fmt,
              onClick = { onSelectFormat(fmt) },
              label = { Text(fmt.label) },
            )
          }
        }
      }

      Button(
        onClick = onExecute,
        enabled = !isProcessing,
        modifier = Modifier.fillMaxWidth().testTag("apply_compress_button"),
      ) {
        Text("Compress & Compare")
      }
    }
  }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun CropToolPanel(
  cropSpec: CropSpec,
  isProcessing: Boolean,
  onSelectAspectMode: (CropAspectMode) -> Unit,
  onCustomRatio: (Int, Int) -> Unit,
  onRotate90: (Boolean) -> Unit,
  onStraightenChange: (Float) -> Unit,
  onFlipH: () -> Unit,
  onFlipV: () -> Unit,
  onZoomChange: (Float) -> Unit,
  onReset: () -> Unit,
  onExecute: () -> Unit,
) {
  Card(
    shape = RoundedCornerShape(20.dp),
    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
  ) {
    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Text("Crop & Transform", style = MaterialTheme.typography.titleMedium)
        OutlinedButton(onClick = onReset, modifier = Modifier.testTag("reset_crop_button")) {
          Icon(Icons.Default.Refresh, contentDescription = null, modifier = Modifier.size(16.dp))
          Spacer(Modifier.width(4.dp))
          Text("Reset")
        }
      }

      FlowRow(
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp),
      ) {
        CropAspectMode.entries.forEach { mode ->
          FilterChip(
            selected = cropSpec.aspectMode == mode,
            onClick = { onSelectAspectMode(mode) },
            label = { Text(mode.label) },
            modifier = Modifier.testTag("crop_aspect_${mode.name.lowercase()}"),
          )
        }
      }

      if (cropSpec.aspectMode == CropAspectMode.CUSTOM) {
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
          OutlinedTextField(
            value = cropSpec.customWidthRatio.toString(),
            onValueChange = {
              val v = it.filter { c -> c.isDigit() }.toIntOrNull() ?: 1
              onCustomRatio(v, cropSpec.customHeightRatio)
            },
            label = { Text("Custom W") },
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
            singleLine = true,
            modifier = Modifier.weight(1f),
          )
          OutlinedTextField(
            value = cropSpec.customHeightRatio.toString(),
            onValueChange = {
              val v = it.filter { c -> c.isDigit() }.toIntOrNull() ?: 1
              onCustomRatio(cropSpec.customWidthRatio, v)
            },
            label = { Text("Custom H") },
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
            singleLine = true,
            modifier = Modifier.weight(1f),
          )
        }
      }

      FlowRow(
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        FilledTonalButton(onClick = { onRotate90(false) }, modifier = Modifier.testTag("rotate_left_button")) {
          Icon(Icons.AutoMirrored.Filled.RotateLeft, contentDescription = null, modifier = Modifier.size(18.dp))
          Spacer(Modifier.width(4.dp))
          Text("-90°")
        }
        FilledTonalButton(onClick = { onRotate90(true) }, modifier = Modifier.testTag("rotate_right_button")) {
          Icon(Icons.AutoMirrored.Filled.RotateRight, contentDescription = null, modifier = Modifier.size(18.dp))
          Spacer(Modifier.width(4.dp))
          Text("+90°")
        }
        FilledTonalButton(onClick = onFlipH, modifier = Modifier.testTag("flip_h_button")) {
          Icon(Icons.Default.Flip, contentDescription = null, modifier = Modifier.size(18.dp))
          Spacer(Modifier.width(4.dp))
          Text("Flip H")
        }
        FilledTonalButton(onClick = onFlipV, modifier = Modifier.testTag("flip_v_button")) {
          Icon(Icons.Default.Flip, contentDescription = null, modifier = Modifier.size(18.dp))
          Spacer(Modifier.width(4.dp))
          Text("Flip V")
        }
      }

      Column {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
          Text("Zoom", style = MaterialTheme.typography.bodyMedium)
          Text(String.format("%.2fx", cropSpec.zoom), style = MaterialTheme.typography.labelMedium)
        }
        Slider(value = cropSpec.zoom, onValueChange = onZoomChange, valueRange = 1f..4f)
      }

      Column {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
          Text("Straighten", style = MaterialTheme.typography.bodyMedium)
          Text("${cropSpec.straightenDegrees.roundToInt()}°", style = MaterialTheme.typography.labelMedium)
        }
        Slider(value = cropSpec.straightenDegrees, onValueChange = onStraightenChange, valueRange = -45f..45f)
      }

      Button(
        onClick = onExecute,
        enabled = !isProcessing,
        modifier = Modifier.fillMaxWidth().testTag("apply_crop_button"),
      ) {
        Text("Apply Crop & Preview")
      }
    }
  }
}

@Composable
private fun ConvertToolPanel(
  sourceFormat: String,
  hasAlpha: Boolean,
  selectedFormat: OutputFormat,
  quality: Int,
  bgColor: Int,
  isProcessing: Boolean,
  onSelectFormat: (OutputFormat) -> Unit,
  onQualityChange: (Int) -> Unit,
  onBgColorChange: (Int) -> Unit,
  onExecute: () -> Unit,
) {
  Card(
    shape = RoundedCornerShape(20.dp),
    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
  ) {
    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Text("Format Converter", style = MaterialTheme.typography.titleMedium)
        Text("Source: $sourceFormat", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
      }

      Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        OutputFormat.entries.forEach { fmt ->
          val selected = fmt == selectedFormat
          Card(
            modifier =
              Modifier.weight(1f)
                .clip(RoundedCornerShape(14.dp))
                .clickable { onSelectFormat(fmt) }
                .testTag("convert_format_${fmt.name.lowercase()}"),
            shape = RoundedCornerShape(14.dp),
            colors =
              CardDefaults.cardColors(
                containerColor =
                  if (selected) MaterialTheme.colorScheme.primaryContainer
                  else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f)
              ),
            border =
              BorderStroke(
                if (selected) 1.5.dp else 1.dp,
                if (selected) MaterialTheme.colorScheme.primary
                else MaterialTheme.colorScheme.outlineVariant,
              ),
          ) {
            Column(
              modifier = Modifier.padding(vertical = 12.dp, horizontal = 6.dp),
              horizontalAlignment = Alignment.CenterHorizontally,
            ) {
              Text(fmt.label, style = MaterialTheme.typography.titleSmall)
              Text(
                if (fmt.supportsTransparency) "Alpha" else "Opaque",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
              )
            }
          }
        }
      }

      if (selectedFormat.supportsLossyQuality) {
        Column {
          Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text("Encoding Quality", style = MaterialTheme.typography.bodyMedium)
            Text("$quality%", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
          }
          Slider(
            value = quality.toFloat(),
            onValueChange = { onQualityChange(it.roundToInt()) },
            valueRange = 1f..100f,
          )
        }
      }

      if (!selectedFormat.supportsTransparency && hasAlpha) {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
          Text(
            "${selectedFormat.label} does not support transparency. Background fill color:",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
          Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            listOf(
              "White" to AndroidColor.WHITE,
              "Black" to AndroidColor.BLACK,
              "Slate" to AndroidColor.parseColor("#1E293B"),
            ).forEach { (label, colorInt) ->
              FilterChip(
                selected = bgColor == colorInt,
                onClick = { onBgColorChange(colorInt) },
                leadingIcon = {
                  Box(
                    modifier =
                      Modifier.size(14.dp)
                        .clip(CircleShape)
                        .background(Color(colorInt))
                        .border(1.dp, MaterialTheme.colorScheme.outline, CircleShape)
                  )
                },
                label = { Text(label) },
              )
            }
          }
        }
      } else if (selectedFormat.supportsTransparency) {
        Text(
          "Alpha transparency channel is preserved in ${selectedFormat.label} output.",
          style = MaterialTheme.typography.bodySmall,
          color = MaterialTheme.colorScheme.tertiary,
        )
      }

      Button(
        onClick = onExecute,
        enabled = !isProcessing,
        modifier = Modifier.fillMaxWidth().testTag("apply_convert_button"),
      ) {
        Text("Convert to ${selectedFormat.label}")
      }
    }
  }
}
