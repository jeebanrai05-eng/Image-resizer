package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AspectRatio
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.data.BuiltInPresets
import com.example.data.LocalizedLabels
import com.example.model.LoadedImage
import com.example.model.PresetFitMode
import com.example.model.SocialPreset

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun PresetsScreen(
  labels: LocalizedLabels,
  activeImage: LoadedImage?,
  customPresets: List<SocialPreset>,
  selectedFitMode: PresetFitMode,
  onSelectFitMode: (PresetFitMode) -> Unit,
  onApplyPreset: (SocialPreset) -> Unit,
  onCreateCustomPreset: (String, Int, Int) -> Unit,
  onDeleteCustomPreset: (SocialPreset) -> Unit,
  onPickImageFirst: () -> Unit,
  modifier: Modifier = Modifier,
) {
  var selectedPlatform by remember { mutableStateOf("All") }
  var showCreateDialog by remember { mutableStateOf(false) }

  val combined =
    remember(customPresets, selectedPlatform) {
      val allList = customPresets + BuiltInPresets.all
      if (selectedPlatform == "All") allList
      else allList.filter { it.platform.equals(selectedPlatform, ignoreCase = true) }
    }

  if (showCreateDialog) {
    CreateCustomPresetDialog(
      onDismiss = { showCreateDialog = false },
      onCreate = { name, w, h ->
        onCreateCustomPreset(name, w, h)
        showCreateDialog = false
      },
    )
  }

  LazyColumn(
    modifier = modifier.fillMaxSize().testTag("presets_list"),
    contentPadding = PaddingValues(16.dp),
    verticalArrangement = Arrangement.spacedBy(14.dp),
  ) {
    item {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Column {
          Text(labels.socialPresets, style = MaterialTheme.typography.headlineSmall)
          Text(
            if (activeImage != null) "Tap any preset to fit ${activeImage.fileName}"
            else "Select an image to apply one-tap social sizing",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
        }
        FilledTonalButton(
          onClick = { showCreateDialog = true },
          modifier = Modifier.testTag("add_custom_preset_button"),
        ) {
          Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(18.dp))
          Spacer(Modifier.width(4.dp))
          Text("Custom")
        }
      }
    }

    if (activeImage == null) {
      item {
        Card(
          shape = RoundedCornerShape(16.dp),
          colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.35f)),
        ) {
          Row(
            modifier = Modifier.fillMaxWidth().padding(14.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Text("No active image loaded yet.", style = MaterialTheme.typography.bodyMedium)
            Button(onClick = onPickImageFirst) { Text("Pick Image") }
          }
        }
      }
    }

    // Fit Mode Selector
    item {
      Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text("Preset Fit Behavior", style = MaterialTheme.typography.labelLarge)
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
          PresetFitMode.entries.forEach { mode ->
            FilterChip(
              selected = selectedFitMode == mode,
              onClick = { onSelectFitMode(mode) },
              label = { Text(mode.label) },
            )
          }
        }
        Text(
          selectedFitMode.description,
          style = MaterialTheme.typography.bodySmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
      }
    }

    // Platform Filter Bar
    item {
      LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        items(BuiltInPresets.platforms) { platform ->
          FilterChip(
            selected = selectedPlatform == platform,
            onClick = { selectedPlatform = platform },
            label = { Text(platform) },
          )
        }
      }
    }

    items(combined, key = { it.id }) { preset ->
      Card(
        modifier =
          Modifier.fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .clickable { onApplyPreset(preset) }
            .testTag("preset_${preset.id}"),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
      ) {
        Row(
          modifier = Modifier.fillMaxWidth().padding(14.dp),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Row(
            modifier = Modifier.weight(1f),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
          ) {
            Surface(
              shape = RoundedCornerShape(12.dp),
              color = MaterialTheme.colorScheme.primaryContainer,
              modifier = Modifier.size(44.dp),
            ) {
              Icon(
                Icons.Default.AspectRatio,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.padding(10.dp),
              )
            }
            Column {
              Text("${preset.platform} • ${preset.label}", style = MaterialTheme.typography.titleSmall)
              Text(
                "${preset.width} × ${preset.height} px",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.primary,
              )
            }
          }
          if (preset.isCustom) {
            IconButton(onClick = { onDeleteCustomPreset(preset) }) {
              Icon(
                Icons.Default.DeleteOutline,
                contentDescription = "Delete custom preset",
                tint = MaterialTheme.colorScheme.error,
              )
            }
          }
        }
      }
    }
  }
}

@Composable
private fun CreateCustomPresetDialog(
  onDismiss: () -> Unit,
  onCreate: (String, Int, Int) -> Unit,
) {
  var name by remember { mutableStateOf("") }
  var widthText by remember { mutableStateOf("1080") }
  var heightText by remember { mutableStateOf("1080") }

  AlertDialog(
    onDismissRequest = onDismiss,
    title = { Text("New Custom Preset") },
    text = {
      Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        OutlinedTextField(
          value = name,
          onValueChange = { name = it },
          label = { Text("Preset Name") },
          placeholder = { Text("e.g. Portfolio Hero") },
          singleLine = true,
          modifier = Modifier.fillMaxWidth().testTag("custom_preset_name_input"),
        )
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
          OutlinedTextField(
            value = widthText,
            onValueChange = { widthText = it.filter { c -> c.isDigit() }.take(5) },
            label = { Text("Width (px)") },
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
            singleLine = true,
            modifier = Modifier.weight(1f),
          )
          OutlinedTextField(
            value = heightText,
            onValueChange = { heightText = it.filter { c -> c.isDigit() }.take(5) },
            label = { Text("Height (px)") },
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
            singleLine = true,
            modifier = Modifier.weight(1f),
          )
        }
      }
    },
    confirmButton = {
      Button(
        onClick = {
          onCreate(
            name.ifBlank { "Custom Size" },
            widthText.toIntOrNull() ?: 1080,
            heightText.toIntOrNull() ?: 1080,
          )
        },
        enabled = (widthText.toIntOrNull() ?: 0) > 0 && (heightText.toIntOrNull() ?: 0) > 0,
        modifier = Modifier.testTag("save_custom_preset_button"),
      ) { Text("Save Preset") }
    },
    dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } },
  )
}
