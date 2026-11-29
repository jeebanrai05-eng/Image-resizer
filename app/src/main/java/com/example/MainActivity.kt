package com.example

import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.AspectRatio
import androidx.compose.material.icons.filled.Collections
import androidx.compose.material.icons.filled.Dashboard
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.outlined.AspectRatio
import androidx.compose.material.icons.outlined.Collections
import androidx.compose.material.icons.outlined.Dashboard
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavDestination.Companion.hierarchy
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.example.data.StringsLocalized
import com.example.ui.screens.BatchScreen
import com.example.ui.screens.DashboardScreen
import com.example.ui.screens.EditorScreen
import com.example.ui.screens.ImageInfoScreen
import com.example.ui.screens.PresetsScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.theme.ImageResizerProTheme
import com.example.viewmodel.MainViewModel

object Routes {
  const val STUDIO = "studio"
  const val EDITOR = "editor"
  const val BATCH = "batch"
  const val PRESETS = "presets"
  const val SETTINGS = "settings"
  const val IMAGE_INFO = "image_info"
}

private data class TopLevelNavItem(
  val route: String,
  val label: String,
  val selectedIcon: ImageVector,
  val unselectedIcon: ImageVector,
  val testTag: String,
)

class MainActivity : ComponentActivity() {
  private val viewModel: MainViewModel by viewModels()

  override fun onCreate(savedInstanceState: Bundle?) {
    super.onCreate(savedInstanceState)
    enableEdgeToEdge()
    handleIncomingIntent(intent)

    setContent {
      val settings by viewModel.settings.collectAsStateWithLifecycle()
      ImageResizerProTheme(themeMode = settings.themeMode) {
        ImageResizerProApp(viewModel = viewModel)
      }
    }
  }

  override fun onNewIntent(intent: Intent) {
    super.onNewIntent(intent)
    handleIncomingIntent(intent)
  }

  private fun handleIncomingIntent(intent: Intent?) {
    if (intent == null) return
    when (intent.action) {
      Intent.ACTION_SEND -> {
        val uri: Uri? =
          if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            intent.getParcelableExtra(Intent.EXTRA_STREAM, Uri::class.java)
          } else {
            @Suppress("DEPRECATION") intent.getParcelableExtra(Intent.EXTRA_STREAM)
          }
        if (uri != null) {
          viewModel.loadSingleImage(uri)
        }
      }
      Intent.ACTION_SEND_MULTIPLE -> {
        val uris: ArrayList<Uri>? =
          if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            intent.getParcelableArrayListExtra(Intent.EXTRA_STREAM, Uri::class.java)
          } else {
            @Suppress("DEPRECATION") intent.getParcelableArrayListExtra(Intent.EXTRA_STREAM)
          }
        if (!uris.isNullOrEmpty()) {
          viewModel.loadMultipleImages(uris, alsoSetFirstAsActive = true)
        }
      }
    }
  }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ImageResizerProApp(viewModel: MainViewModel) {
  val navController = rememberNavController()
  val snackbarHostState = remember { SnackbarHostState() }

  val settings by viewModel.settings.collectAsStateWithLifecycle()
  val labels = remember(settings.language) { StringsLocalized.forLanguage(settings.language) }

  val activeImage by viewModel.activeImage.collectAsStateWithLifecycle()
  val workingBitmap by viewModel.workingBitmap.collectAsStateWithLifecycle()
  val isLoadingImage by viewModel.isLoadingImage.collectAsStateWithLifecycle()
  val isProcessing by viewModel.isProcessing.collectAsStateWithLifecycle()
  val activeToolTab by viewModel.activeToolTab.collectAsStateWithLifecycle()
  val recentProjects by viewModel.recentProjects.collectAsStateWithLifecycle()
  val customPresets by viewModel.customPresets.collectAsStateWithLifecycle()

  val resizeWidthText by viewModel.resizeWidthText.collectAsStateWithLifecycle()
  val resizeHeightText by viewModel.resizeHeightText.collectAsStateWithLifecycle()
  val resizePercent by viewModel.resizePercent.collectAsStateWithLifecycle()
  val resizeUsePercent by viewModel.resizeUsePercent.collectAsStateWithLifecycle()
  val lockAspectRatio by viewModel.lockAspectRatio.collectAsStateWithLifecycle()
  val resampleAlgorithm by viewModel.resampleAlgorithm.collectAsStateWithLifecycle()

  val compressUseTargetSize by viewModel.compressUseTargetSize.collectAsStateWithLifecycle()
  val compressTargetValueText by viewModel.compressTargetValueText.collectAsStateWithLifecycle()
  val compressTargetUnitIsMb by viewModel.compressTargetUnitIsMb.collectAsStateWithLifecycle()
  val compressQuality by viewModel.compressQuality.collectAsStateWithLifecycle()
  val compressFormat by viewModel.compressFormat.collectAsStateWithLifecycle()

  val cropSpec by viewModel.cropSpec.collectAsStateWithLifecycle()

  val convertFormat by viewModel.convertFormat.collectAsStateWithLifecycle()
  val convertQuality by viewModel.convertQuality.collectAsStateWithLifecycle()
  val convertBgColor by viewModel.convertBgColor.collectAsStateWithLifecycle()

  val processedResult by viewModel.processedResult.collectAsStateWithLifecycle()
  val exportFileName by viewModel.exportFileName.collectAsStateWithLifecycle()
  val presetFitMode by viewModel.presetFitMode.collectAsStateWithLifecycle()

  val batchItems by viewModel.batchItems.collectAsStateWithLifecycle()
  val batchUsePercent by viewModel.batchUsePercent.collectAsStateWithLifecycle()
  val batchScalePercent by viewModel.batchScalePercent.collectAsStateWithLifecycle()
  val batchWidthText by viewModel.batchWidthText.collectAsStateWithLifecycle()
  val batchHeightText by viewModel.batchHeightText.collectAsStateWithLifecycle()
  val batchKeepAspect by viewModel.batchKeepAspect.collectAsStateWithLifecycle()
  val batchFormat by viewModel.batchFormat.collectAsStateWithLifecycle()
  val batchQuality by viewModel.batchQuality.collectAsStateWithLifecycle()
  val batchUseTargetKb by viewModel.batchUseTargetKb.collectAsStateWithLifecycle()
  val batchTargetKbText by viewModel.batchTargetKbText.collectAsStateWithLifecycle()
  val isBatchProcessing by viewModel.isBatchProcessing.collectAsStateWithLifecycle()
  val batchProgress by viewModel.batchProgress.collectAsStateWithLifecycle()
  val lastZipBytes by viewModel.lastZipBytes.collectAsStateWithLifecycle()
  val updateCheckState by viewModel.updateCheckState.collectAsStateWithLifecycle()

  LaunchedEffect(Unit) {
    viewModel.events.collect { msg -> snackbarHostState.showSnackbar(msg) }
  }

  val singlePicker =
    rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
      if (uri != null) viewModel.loadSingleImage(uri)
    }

  val multiplePicker =
    rememberLauncherForActivityResult(ActivityResultContracts.PickMultipleVisualMedia(30)) { uris ->
      if (uris.isNotEmpty()) viewModel.loadMultipleImages(uris, alsoSetFirstAsActive = true)
    }

  val documentPicker =
    rememberLauncherForActivityResult(ActivityResultContracts.OpenMultipleDocuments()) { uris ->
      if (uris.isNotEmpty()) {
        if (uris.size == 1 && activeImage == null) {
          viewModel.loadSingleImage(uris.first())
        } else {
          viewModel.loadMultipleImages(uris, alsoSetFirstAsActive = true)
        }
      }
    }

  val launchSinglePick = {
    singlePicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
  }
  val launchMultiPick = {
    multiplePicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
  }
  val launchDocPick = {
    documentPicker.launch(
      arrayOf(
        "image/jpeg",
        "image/png",
        "image/webp",
        "image/bmp",
        "image/gif",
        "image/heic",
        "image/heif",
        "image/*",
      )
    )
  }

  val navItems =
    listOf(
      TopLevelNavItem(
        Routes.STUDIO,
        labels.navStudio,
        Icons.Filled.Dashboard,
        Icons.Outlined.Dashboard,
        "nav_studio",
      ),
      TopLevelNavItem(
        Routes.EDITOR,
        labels.navEditor,
        Icons.Filled.Edit,
        Icons.Outlined.Edit,
        "nav_editor",
      ),
      TopLevelNavItem(
        Routes.BATCH,
        labels.navBatch,
        Icons.Filled.Collections,
        Icons.Outlined.Collections,
        "nav_batch",
      ),
      TopLevelNavItem(
        Routes.PRESETS,
        labels.navPresets,
        Icons.Filled.AspectRatio,
        Icons.Outlined.AspectRatio,
        "nav_presets",
      ),
      TopLevelNavItem(
        Routes.SETTINGS,
        labels.navSettings,
        Icons.Filled.Settings,
        Icons.Outlined.Settings,
        "nav_settings",
      ),
    )

  val navBackStackEntry by navController.currentBackStackEntryAsState()
  val currentDestination = navBackStackEntry?.destination
  val isDetailRoute = currentDestination?.route == Routes.IMAGE_INFO

  fun navigateTab(route: String) {
    navController.navigate(route) {
      popUpTo(navController.graph.findStartDestination().id) { saveState = true }
      launchSingleTop = true
      restoreState = true
    }
  }

  BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
    val useRail = maxWidth >= 600.dp
    val isExpandedWidth = maxWidth >= 840.dp

    Row(modifier = Modifier.fillMaxSize()) {
      if (useRail && !isDetailRoute) {
        NavigationRail(containerColor = MaterialTheme.colorScheme.surface) {
          navItems.forEach { item ->
            val selected = currentDestination?.hierarchy?.any { it.route == item.route } == true
            NavigationRailItem(
              selected = selected,
              onClick = { navigateTab(item.route) },
              icon = {
                Icon(
                  if (selected) item.selectedIcon else item.unselectedIcon,
                  contentDescription = item.label,
                )
              },
              label = { Text(item.label) },
              modifier = Modifier.testTag(item.testTag),
            )
          }
        }
      }

      Scaffold(
        modifier = Modifier.weight(1f),
        contentWindowInsets = WindowInsets.safeDrawing,
        snackbarHost = { SnackbarHost(snackbarHostState) },
        topBar = {
          if (isDetailRoute) {
            TopAppBar(
              title = { Text(labels.imageInfo) },
              navigationIcon = {
                IconButton(onClick = { navController.popBackStack() }) {
                  Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                }
              },
              colors =
                TopAppBarDefaults.topAppBarColors(
                  containerColor = MaterialTheme.colorScheme.background
                ),
            )
          }
        },
        bottomBar = {
          if (!useRail && !isDetailRoute) {
            NavigationBar(containerColor = MaterialTheme.colorScheme.surface) {
              navItems.forEach { item ->
                val selected = currentDestination?.hierarchy?.any { it.route == item.route } == true
                NavigationBarItem(
                  selected = selected,
                  onClick = { navigateTab(item.route) },
                  icon = {
                    Icon(
                      if (selected) item.selectedIcon else item.unselectedIcon,
                      contentDescription = item.label,
                    )
                  },
                  label = { Text(item.label, maxLines = 1) },
                  modifier = Modifier.testTag(item.testTag),
                )
              }
            }
          }
        },
      ) { innerPadding ->
        NavHost(
          navController = navController,
          startDestination = Routes.STUDIO,
          modifier = Modifier.fillMaxSize().padding(innerPadding),
        ) {
          composable(Routes.STUDIO) {
            DashboardScreen(
              labels = labels,
              activeImage = activeImage,
              isLoadingImage = isLoadingImage,
              recentProjects = recentProjects,
              onPickSingle = launchSinglePick,
              onPickMultiple = launchMultiPick,
              onPickDocument = launchDocPick,
              onDropUris = { uris ->
                if (uris.size == 1) viewModel.loadSingleImage(uris.first())
                else viewModel.loadMultipleImages(uris, alsoSetFirstAsActive = true)
              },
              onRemoveImage = viewModel::removeActiveImage,
              onOpenEditorTool = { tab ->
                viewModel.selectToolTab(tab)
                navigateTab(Routes.EDITOR)
              },
              onOpenBatch = { navigateTab(Routes.BATCH) },
              onOpenPresets = { navigateTab(Routes.PRESETS) },
              onOpenImageInfo = { navController.navigate(Routes.IMAGE_INFO) },
              onOpenSettings = { navigateTab(Routes.SETTINGS) },
              onClearHistory = viewModel::clearHistory,
            )
          }

          composable(Routes.EDITOR) {
            EditorScreen(
              activeImage = activeImage,
              workingBitmap = workingBitmap,
              activeToolTab = activeToolTab,
              isProcessing = isProcessing,
              processedResult = processedResult,
              exportFileName = exportFileName,
              isExpandedWidth = isExpandedWidth,
              resizeWidthText = resizeWidthText,
              resizeHeightText = resizeHeightText,
              resizePercent = resizePercent,
              resizeUsePercent = resizeUsePercent,
              lockAspectRatio = lockAspectRatio,
              resampleAlgorithm = resampleAlgorithm,
              compressUseTargetSize = compressUseTargetSize,
              compressTargetValueText = compressTargetValueText,
              compressTargetUnitIsMb = compressTargetUnitIsMb,
              compressQuality = compressQuality,
              compressFormat = compressFormat,
              cropSpec = cropSpec,
              convertFormat = convertFormat,
              convertQuality = convertQuality,
              convertBgColor = convertBgColor,
              onPickSingle = launchSinglePick,
              onSelectTab = viewModel::selectToolTab,
              onResetToOriginal = viewModel::resetWorkingToOriginal,
              onOpenImageInfo = { navController.navigate(Routes.IMAGE_INFO) },
              onResizeWidthChange = viewModel::setResizeWidth,
              onResizeHeightChange = viewModel::setResizeHeight,
              onResizePercentChange = viewModel::setResizePercent,
              onResizeUsePercentChange = viewModel::setResizeUsePercent,
              onToggleAspectLock = viewModel::toggleLockAspectRatio,
              onSelectAlgorithm = viewModel::setResampleAlgorithm,
              onApplyResizePreset = viewModel::applyResizeDimensionPreset,
              onExecuteResize = viewModel::executeResize,
              onCompressUseTargetChange = viewModel::setCompressUseTargetSize,
              onCompressTargetValueChange = viewModel::setCompressTargetValue,
              onCompressUnitIsMbChange = viewModel::setCompressTargetUnitIsMb,
              onSelectCompressPresetKb = viewModel::selectCompressPresetKb,
              onCompressQualityChange = viewModel::setCompressQuality,
              onSelectCompressFormat = viewModel::setCompressFormat,
              onExecuteCompression = viewModel::executeCompression,
              onCropRectChange = viewModel::updateCropRect,
              onSelectCropAspectMode = viewModel::setCropAspectMode,
              onCustomCropDimensions = viewModel::setCustomCropDimensions,
              onRotateCrop90 = viewModel::rotateCrop90,
              onStraightenChange = viewModel::setStraightenDegrees,
              onFlipHorizontal = viewModel::toggleFlipHorizontal,
              onFlipVertical = viewModel::toggleFlipVertical,
              onCropZoomChange = viewModel::setCropZoom,
              onResetCrop = viewModel::resetCrop,
              onExecuteCrop = viewModel::executeCropAndTransform,
              onSelectConvertFormat = viewModel::setConvertFormat,
              onConvertQualityChange = viewModel::setConvertQuality,
              onConvertBgColorChange = viewModel::setConvertBgColor,
              onExecuteConvert = viewModel::executeFormatConversion,
              onExportFileNameChange = viewModel::setExportFileName,
              onSaveGallery = viewModel::saveProcessedToGallery,
              onSaveSaf = viewModel::saveProcessedToSafUri,
              onShareProcessed = viewModel::buildShareUriForProcessed,
            )
          }

          composable(Routes.BATCH) {
            BatchScreen(
              labels = labels,
              items = batchItems,
              usePercent = batchUsePercent,
              scalePercent = batchScalePercent,
              widthText = batchWidthText,
              heightText = batchHeightText,
              keepAspect = batchKeepAspect,
              format = batchFormat,
              quality = batchQuality,
              useTargetKb = batchUseTargetKb,
              targetKbText = batchTargetKbText,
              isProcessing = isBatchProcessing,
              progress = batchProgress,
              lastZipBytes = lastZipBytes,
              onPickMultiple = launchMultiPick,
              onUsePercentChange = viewModel::setBatchUsePercent,
              onScalePercentChange = viewModel::setBatchScalePercent,
              onWidthChange = viewModel::setBatchWidth,
              onHeightChange = viewModel::setBatchHeight,
              onKeepAspectChange = viewModel::setBatchKeepAspect,
              onFormatChange = viewModel::setBatchFormat,
              onQualityChange = viewModel::setBatchQuality,
              onUseTargetKbChange = viewModel::setBatchUseTargetKb,
              onTargetKbChange = viewModel::setBatchTargetKb,
              onUpdateItemSettings = viewModel::updateBatchItemCustomSettings,
              onRemoveItem = viewModel::removeBatchItem,
              onClearQueue = viewModel::clearBatchQueue,
              onRunBatch = viewModel::runBatchProcessing,
              onSaveSingleItem = viewModel::saveBatchItemToGallery,
              onSaveZipSaf = viewModel::saveZipToSafUri,
              onBuildZipShareUri = viewModel::buildBatchZipShareUri,
            )
          }

          composable(Routes.PRESETS) {
            PresetsScreen(
              labels = labels,
              activeImage = activeImage,
              customPresets = customPresets,
              selectedFitMode = presetFitMode,
              onSelectFitMode = viewModel::setPresetFitMode,
              onApplyPreset = { preset ->
                viewModel.applySocialPreset(preset) { navigateTab(Routes.EDITOR) }
              },
              onCreateCustomPreset = viewModel::addCustomPreset,
              onDeleteCustomPreset = viewModel::deleteCustomPreset,
              onPickImageFirst = launchSinglePick,
            )
          }

          composable(Routes.SETTINGS) {
            SettingsScreen(
              labels = labels,
              settings = settings,
              updateCheckState = updateCheckState,
              onThemeModeChange = viewModel::setThemeMode,
              onDefaultFormatChange = viewModel::setDefaultFormat,
              onDefaultQualityChange = viewModel::setDefaultQuality,
              onDefaultAlgorithmChange = viewModel::setDefaultAlgorithm,
              onFilenamePrefixChange = viewModel::setFilenamePrefix,
              onLanguageChange = viewModel::setLanguage,
              onVersionJsonUrlChange = viewModel::setVersionJsonUrl,
              onCheckForUpdates = viewModel::checkForUpdates,
              onClearHistory = viewModel::clearHistory,
            )
          }

          composable(Routes.IMAGE_INFO) {
            ImageInfoScreen(
              activeImage = activeImage,
              onPickSingle = launchSinglePick,
            )
          }
        }
      }
    }
  }
}
