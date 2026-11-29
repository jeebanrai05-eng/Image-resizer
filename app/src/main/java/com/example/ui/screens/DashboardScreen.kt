package com.example.ui.screens

import android.net.Uri
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AspectRatio
import androidx.compose.material.icons.filled.Collections
import androidx.compose.material.icons.filled.Compress
import androidx.compose.material.icons.filled.Crop
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.PhotoSizeSelectLarge
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Transform
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.LocalizedLabels
import com.example.data.RecentProjectEntity
import com.example.engine.ImageProcessor
import com.example.model.EditorToolTab
import com.example.model.LoadedImage
import com.example.ui.components.StudioDropZoneCard
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private data class QuickToolAction(
  val title: String,
  val subtitle: String,
  val icon: ImageVector,
  val accent: Color,
  val testTag: String,
  val onClick: () -> Unit,
)

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun DashboardScreen(
  labels: LocalizedLabels,
  activeImage: LoadedImage?,
  isLoadingImage: Boolean,
  recentProjects: List<RecentProjectEntity>,
  onPickSingle: () -> Unit,
  onPickMultiple: () -> Unit,
  onPickDocument: () -> Unit,
  onDropUris: (List<Uri>) -> Unit,
  onRemoveImage: () -> Unit,
  onOpenEditorTool: (EditorToolTab) -> Unit,
  onOpenBatch: () -> Unit,
  onOpenPresets: () -> Unit,
  onOpenImageInfo: () -> Unit,
  onOpenSettings: () -> Unit,
  onClearHistory: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val quickTools =
    listOf(
      QuickToolAction(
        labels.resizeImage,
        "Pixels, % & Bicubic",
        Icons.Default.PhotoSizeSelectLarge,
        MaterialTheme.colorScheme.primary,
        "tool_resize_card",
      ) { onOpenEditorTool(EditorToolTab.RESIZE) },
      QuickToolAction(
        labels.compressImage,
        "Target KB / MB",
        Icons.Default.Compress,
        MaterialTheme.colorScheme.tertiary,
        "tool_compress_card",
      ) { onOpenEditorTool(EditorToolTab.COMPRESS) },
      QuickToolAction(
        labels.cropImage,
        "Ratios, Circle & Rotate",
        Icons.Default.Crop,
        MaterialTheme.colorScheme.secondary,
        "tool_crop_card",
      ) { onOpenEditorTool(EditorToolTab.CROP) },
      QuickToolAction(
        labels.convertFormat,
        "JPG, PNG, WEBP, BMP",
        Icons.Default.Transform,
        Color(0xFF8B5CF6),
        "tool_convert_card",
      ) { onOpenEditorTool(EditorToolTab.CONVERT) },
      QuickToolAction(
        labels.batchProcessing,
        "Multi-image & ZIP",
        Icons.Default.Collections,
        Color(0xFFEC4899),
        "tool_batch_card",
        onOpenBatch,
      ),
      QuickToolAction(
        labels.socialPresets,
        "IG, YT, TikTok, LinkedIn",
        Icons.Default.AspectRatio,
        Color(0xFF06B6D4),
        "tool_presets_card",
        onOpenPresets,
      ),
      QuickToolAction(
        labels.imageInfo,
        "EXIF, DPI & Color",
        Icons.Default.Info,
        Color(0xFF14B8A6),
        "tool_info_card",
        onOpenImageInfo,
      ),
      QuickToolAction(
        labels.settings,
        "Themes & Defaults",
        Icons.Default.Settings,
        MaterialTheme.colorScheme.onSurfaceVariant,
        "tool_settings_card",
        onOpenSettings,
      ),
    )

  LazyColumn(
    modifier = modifier.fillMaxSize(),
    contentPadding = PaddingValues(16.dp),
    verticalArrangement = Arrangement.spacedBy(16.dp),
  ) {
    // Studio Hero Banner
    item {
      Box(
        modifier =
          Modifier.fillMaxWidth()
            .height(148.dp)
            .clip(RoundedCornerShape(24.dp))
      ) {
        Image(
          painter = painterResource(id = R.drawable.img_hero_studio),
          contentDescription = "Image Resizer Pro Studio Banner",
          contentScale = ContentScale.Crop,
          modifier = Modifier.fillMaxSize(),
        )
        Box(
          modifier =
            Modifier.fillMaxSize()
              .background(
                Brush.horizontalGradient(
                  listOf(
                    Color(0xEE090E1A),
                    Color(0xB30B1120),
                    Color(0x4D0B1120),
                  )
                )
              )
        )
        Column(
          modifier = Modifier.fillMaxSize().padding(20.dp),
          verticalArrangement = Arrangement.SpaceBetween,
        ) {
          Surface(
            color = Color(0x3338BDF8),
            shape = RoundedCornerShape(8.dp),
          ) {
            Text(
              "ALL-IN-ONE IMAGE TOOLKIT",
              style = MaterialTheme.typography.labelSmall,
              color = Color(0xFF7DD3FC),
              modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
            )
          }
          Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(
              "IMAGE RESIZER PRO",
              style = MaterialTheme.typography.headlineMedium,
              color = Color.White,
            )
            Text(
              "Resize, compress to exact KB, crop, convert & batch export privately on-device.",
              style = MaterialTheme.typography.bodySmall,
              color = Color(0xFFCBD5E1),
              maxLines = 2,
            )
          }
        }
      }
    }

    // Upload & Drag-and-Drop Card
    item {
      StudioDropZoneCard(
        title = labels.uploadTitle,
        subtitle = labels.uploadSubtitle,
        activeImage = activeImage,
        isLoading = isLoadingImage,
        onPickSingle = onPickSingle,
        onPickMultiple = onPickMultiple,
        onPickDocument = onPickDocument,
        onDropUris = onDropUris,
        onRemoveImage = onRemoveImage,
        onInspectInfo = onOpenImageInfo,
      )
    }

    // Quick Action Grid
    item {
      Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Text(labels.quickActions, style = MaterialTheme.typography.titleLarge)
        FlowRow(
          modifier = Modifier.fillMaxWidth(),
          maxItemsInEachRow = 2,
          horizontalArrangement = Arrangement.spacedBy(10.dp),
          verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
          quickTools.forEach { tool ->
            Card(
              modifier =
                Modifier.weight(1f)
                  .clip(RoundedCornerShape(18.dp))
                  .clickable(onClick = tool.onClick)
                  .testTag(tool.testTag),
              shape = RoundedCornerShape(18.dp),
              colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
              border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
            ) {
              Row(
                modifier = Modifier.padding(14.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
              ) {
                Surface(
                  shape = RoundedCornerShape(12.dp),
                  color = tool.accent.copy(alpha = 0.14f),
                  modifier = Modifier.size(42.dp),
                ) {
                  Box(contentAlignment = Alignment.Center) {
                    Icon(
                      imageVector = tool.icon,
                      contentDescription = tool.title,
                      tint = tool.accent,
                      modifier = Modifier.size(22.dp),
                    )
                  }
                }
                Column(modifier = Modifier.weight(1f)) {
                  Text(
                    tool.title,
                    style = MaterialTheme.typography.titleSmall,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                  )
                  Text(
                    tool.subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                  )
                }
              }
            }
          }
        }
      }
    }

    // Recent Projects Header
    item {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
          Icon(
            Icons.Default.History,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.primary,
            modifier = Modifier.size(20.dp),
          )
          Text(labels.recentProjects, style = MaterialTheme.typography.titleLarge)
        }
        if (recentProjects.isNotEmpty()) {
          TextButton(onClick = onClearHistory) { Text("Clear") }
        }
      }
    }

    if (recentProjects.isEmpty()) {
      item {
        Card(
          shape = RoundedCornerShape(18.dp),
          colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
          border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        ) {
          Row(
            modifier = Modifier.fillMaxWidth().padding(18.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
          ) {
            Icon(
              Icons.Default.History,
              contentDescription = null,
              tint = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Text(
              "No recent processing activity yet. Pick an image above to resize, compress, crop, or convert.",
              style = MaterialTheme.typography.bodyMedium,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
          }
        }
      }
    } else {
      items(recentProjects.take(10), key = { it.id }) { item ->
        RecentProjectRow(item)
      }
    }
  }
}

@Composable
private fun RecentProjectRow(project: RecentProjectEntity) {
  val dateLabel =
    SimpleDateFormat("MMM d, HH:mm", Locale.getDefault()).format(Date(project.timestamp))
  val savings =
    if (project.originalBytes > 0)
      ((project.originalBytes - project.outputBytes).toFloat() / project.originalBytes) * 100f
    else 0f

  Card(
    modifier = Modifier.fillMaxWidth(),
    shape = RoundedCornerShape(16.dp),
    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
  ) {
    Row(
      modifier = Modifier.fillMaxWidth().padding(14.dp),
      horizontalArrangement = Arrangement.SpaceBetween,
      verticalAlignment = Alignment.CenterVertically,
    ) {
      Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
        Text(
          project.fileName,
          style = MaterialTheme.typography.titleSmall,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
        )
        Text(
          "${project.operationType} • ${project.originalDimensions} → ${project.outputDimensions}",
          style = MaterialTheme.typography.bodySmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Text(
          "$dateLabel • ${ImageProcessor.formatBytes(project.outputBytes)} (${project.outputFormat})",
          style = MaterialTheme.typography.labelSmall,
          color = MaterialTheme.colorScheme.primary,
        )
      }
      if (savings > 0.5f) {
        Surface(
          shape = RoundedCornerShape(8.dp),
          color = MaterialTheme.colorScheme.tertiaryContainer,
        ) {
          Text(
            String.format(Locale.US, "-%.0f%%", savings),
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onTertiaryContainer,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
          )
        }
      }
    }
  }
}
