package com.example.ui.screens

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.DeleteForever
import androidx.compose.material.icons.filled.OpenInBrowser
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.SystemUpdate
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.BuildConfig
import com.example.data.LocalizedLabels
import com.example.data.UserSettings
import com.example.engine.UpdateCheckState
import com.example.model.AppLanguage
import com.example.model.OutputFormat
import com.example.model.ResampleAlgorithm
import com.example.model.ThemeMode
import kotlin.math.roundToInt

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SettingsScreen(
  labels: LocalizedLabels,
  settings: UserSettings,
  updateCheckState: UpdateCheckState,
  onThemeModeChange: (ThemeMode) -> Unit,
  onDefaultFormatChange: (OutputFormat) -> Unit,
  onDefaultQualityChange: (Int) -> Unit,
  onDefaultAlgorithmChange: (ResampleAlgorithm) -> Unit,
  onFilenamePrefixChange: (String) -> Unit,
  onLanguageChange: (AppLanguage) -> Unit,
  onVersionJsonUrlChange: (String) -> Unit,
  onCheckForUpdates: () -> Unit,
  onClearHistory: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val context = LocalContext.current
  var showClearConfirm by remember { mutableStateOf(false) }

  if (showClearConfirm) {
    AlertDialog(
      onDismissRequest = { showClearConfirm = false },
      title = { Text("Clear Processing History?") },
      text = {
        Text(
          "This removes your recent activity log inside the app. Your saved photos on device storage remain untouched."
        )
      },
      confirmButton = {
        Button(
          onClick = {
            onClearHistory()
            showClearConfirm = false
          },
          colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error),
        ) {
          Text("Clear History")
        }
      },
      dismissButton = { TextButton(onClick = { showClearConfirm = false }) { Text("Cancel") } },
    )
  }

  LazyColumn(
    modifier = modifier.fillMaxSize(),
    contentPadding = PaddingValues(16.dp),
    verticalArrangement = Arrangement.spacedBy(14.dp),
  ) {
    item { Text(labels.settings, style = MaterialTheme.typography.headlineSmall) }

    // Appearance & Theme
    item {
      Card(
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
      ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
          Text("Appearance & Theme", style = MaterialTheme.typography.titleMedium)
          FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
          ) {
            ThemeMode.entries.forEach { mode ->
              FilterChip(
                selected = settings.themeMode == mode,
                onClick = { onThemeModeChange(mode) },
                label = { Text(mode.label) },
                modifier = Modifier.testTag("theme_${mode.name.lowercase()}"),
              )
            }
          }
        }
      }
    }

    // Export Defaults
    item {
      Card(
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
      ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
          Text("Default Export Settings", style = MaterialTheme.typography.titleMedium)

          Text("Default Output Format", style = MaterialTheme.typography.labelLarge)
          FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutputFormat.entries.forEach { fmt ->
              FilterChip(
                selected = settings.defaultFormat == fmt,
                onClick = { onDefaultFormatChange(fmt) },
                label = { Text(fmt.label) },
              )
            }
          }

          Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text("Default Image Quality", style = MaterialTheme.typography.bodyMedium)
            Text(
              "${settings.defaultQuality}%",
              style = MaterialTheme.typography.labelMedium,
              color = MaterialTheme.colorScheme.primary,
            )
          }
          Slider(
            value = settings.defaultQuality.toFloat(),
            onValueChange = { onDefaultQualityChange(it.roundToInt()) },
            valueRange = 10f..100f,
          )

          Text("Default Resizing Algorithm", style = MaterialTheme.typography.labelLarge)
          FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            ResampleAlgorithm.entries.forEach { algo ->
              FilterChip(
                selected = settings.defaultAlgorithm == algo,
                onClick = { onDefaultAlgorithmChange(algo) },
                label = { Text(algo.label) },
              )
            }
          }

          OutlinedTextField(
            value = settings.filenamePrefix,
            onValueChange = onFilenamePrefixChange,
            label = { Text("Default Filename Prefix") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth(),
          )
        }
      }
    }

    // Language
    item {
      Card(
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
      ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
          Text("Language", style = MaterialTheme.typography.titleMedium)
          FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
          ) {
            AppLanguage.entries.forEach { lang ->
              FilterChip(
                selected = settings.language == lang,
                onClick = { onLanguageChange(lang) },
                label = { Text(lang.label) },
              )
            }
          }
        }
      }
    }

    // App Updates (GitHub version.json)
    item {
      Card(
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
      ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Row(
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
              Icon(
                Icons.Default.SystemUpdate,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
              )
              Text("App Updates (version.json)", style = MaterialTheme.typography.titleMedium)
            }
            Text(
              "v${BuildConfig.VERSION_NAME} (${BuildConfig.VERSION_CODE})",
              style = MaterialTheme.typography.labelMedium,
              color = MaterialTheme.colorScheme.primary,
            )
          }

          OutlinedTextField(
            value = settings.versionJsonUrl,
            onValueChange = onVersionJsonUrlChange,
            label = { Text("GitHub version.json Raw URL") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth().testTag("version_json_url_input"),
          )

          FilledTonalButton(
            onClick = onCheckForUpdates,
            enabled = updateCheckState !is UpdateCheckState.Checking,
            modifier = Modifier.fillMaxWidth().testTag("check_updates_button"),
          ) {
            if (updateCheckState is UpdateCheckState.Checking) {
              CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
              Spacer(Modifier.width(8.dp))
              Text("Checking version.json…")
            } else {
              Icon(Icons.Default.SystemUpdate, contentDescription = null, modifier = Modifier.size(18.dp))
              Spacer(Modifier.width(6.dp))
              Text("Check for Updates")
            }
          }

          when (updateCheckState) {
            is UpdateCheckState.UpToDate -> {
              Surface(
                shape = RoundedCornerShape(12.dp),
                color = MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.5f),
              ) {
                Row(
                  modifier = Modifier.fillMaxWidth().padding(10.dp),
                  verticalAlignment = Alignment.CenterVertically,
                  horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                  Icon(
                    Icons.Default.CheckCircle,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.tertiary,
                    modifier = Modifier.size(18.dp),
                  )
                  Text(
                    "You are up to date (v${updateCheckState.currentVersionName}).",
                    style = MaterialTheme.typography.bodySmall,
                  )
                }
              }
            }
            is UpdateCheckState.UpdateAvailable -> {
              Surface(
                shape = RoundedCornerShape(12.dp),
                color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f),
              ) {
                Column(
                  modifier = Modifier.fillMaxWidth().padding(12.dp),
                  verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                  Text(
                    "Update available: v${updateCheckState.remote.versionName} (Build ${updateCheckState.remote.versionCode})",
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.primary,
                  )
                  Text(
                    updateCheckState.remote.releaseNotes,
                    style = MaterialTheme.typography.bodySmall,
                  )
                  if (updateCheckState.remote.releaseUrl.startsWith("http")) {
                    Button(
                      onClick = {
                        val intent =
                          Intent(Intent.ACTION_VIEW, Uri.parse(updateCheckState.remote.releaseUrl))
                        context.startActivity(intent)
                      },
                      modifier = Modifier.fillMaxWidth(),
                    ) {
                      Icon(
                        Icons.Default.OpenInBrowser,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp),
                      )
                      Spacer(Modifier.width(6.dp))
                      Text("Open Release Page")
                    }
                  }
                }
              }
            }
            is UpdateCheckState.Error -> {
              Text(
                updateCheckState.message,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.error,
              )
            }
            UpdateCheckState.Idle,
            UpdateCheckState.Checking -> {}
          }
        }
      }
    }

    // History & Privacy
    item {
      Card(
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
      ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
          Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
          ) {
            Icon(Icons.Default.Security, contentDescription = null, tint = MaterialTheme.colorScheme.tertiary)
            Text("Privacy & Local Processing", style = MaterialTheme.typography.titleMedium)
          }
          Text(
            "All image resizing, compression, cropping, EXIF reading, format conversion, and ZIP archiving run 100% locally on your device. No images or metadata are ever uploaded to external servers.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
          OutlinedButton(
            onClick = { showClearConfirm = true },
            modifier = Modifier.fillMaxWidth().testTag("clear_history_button"),
          ) {
            Icon(Icons.Default.DeleteForever, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(6.dp))
            Text("Clear Processing History")
          }
        }
      }
    }
  }
}
