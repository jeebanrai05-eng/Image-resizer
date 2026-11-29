package com.example.viewmodel

import android.app.Application
import android.graphics.Bitmap
import android.graphics.Color
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.BuildConfig
import com.example.data.AppDatabase
import com.example.data.CustomPresetEntity
import com.example.data.RecentProjectEntity
import com.example.data.SettingsRepository
import com.example.data.UserSettings
import com.example.engine.ImageProcessor
import com.example.engine.ImageStorageHelper
import com.example.engine.UpdateCheckState
import com.example.engine.UpdateChecker
import com.example.model.AppLanguage
import com.example.model.BatchItem
import com.example.model.BatchItemStatus
import com.example.model.CropAspectMode
import com.example.model.CropSpec
import com.example.model.EditorToolTab
import com.example.model.LoadedImage
import com.example.model.OutputFormat
import com.example.model.PresetFitMode
import com.example.model.ProcessedImageResult
import com.example.model.ResampleAlgorithm
import com.example.model.SocialPreset
import com.example.model.ThemeMode
import kotlin.math.roundToInt
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class MainViewModel(application: Application) : AndroidViewModel(application) {

  private val db = AppDatabase.getInstance(application)
  private val recentDao = db.recentProjectDao()
  private val customPresetDao = db.customPresetDao()
  private val settingsRepo = SettingsRepository(application)

  val settings: StateFlow<UserSettings> =
    settingsRepo.settingsFlow.stateIn(
      scope = viewModelScope,
      started = SharingStarted.Eagerly,
      initialValue = UserSettings(),
    )

  val recentProjects: StateFlow<List<RecentProjectEntity>> =
    recentDao.observeRecent().stateIn(
      scope = viewModelScope,
      started = SharingStarted.WhileSubscribed(5000),
      initialValue = emptyList(),
    )

  val customPresets: StateFlow<List<SocialPreset>> =
    customPresetDao
      .observePresets()
      .map { list ->
        list.map { entity ->
          SocialPreset(
            id = "custom_${entity.id}",
            platform = entity.platform,
            label = entity.name,
            width = entity.width,
            height = entity.height,
            isCustom = true,
          )
        }
      }
      .stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = emptyList(),
      )

  private val _events = MutableSharedFlow<String>(extraBufferCapacity = 8)
  val events = _events.asSharedFlow()

  // Active Image & Working Bitmap
  private val _activeImage = MutableStateFlow<LoadedImage?>(null)
  val activeImage: StateFlow<LoadedImage?> = _activeImage.asStateFlow()

  private val _workingBitmap = MutableStateFlow<Bitmap?>(null)
  val workingBitmap: StateFlow<Bitmap?> = _workingBitmap.asStateFlow()

  private val _isLoadingImage = MutableStateFlow(false)
  val isLoadingImage: StateFlow<Boolean> = _isLoadingImage.asStateFlow()

  private val _isProcessing = MutableStateFlow(false)
  val isProcessing: StateFlow<Boolean> = _isProcessing.asStateFlow()

  private val _activeToolTab = MutableStateFlow(EditorToolTab.RESIZE)
  val activeToolTab: StateFlow<EditorToolTab> = _activeToolTab.asStateFlow()

  // Resize Controls
  private val _resizeWidthText = MutableStateFlow("1080")
  val resizeWidthText: StateFlow<String> = _resizeWidthText.asStateFlow()

  private val _resizeHeightText = MutableStateFlow("1080")
  val resizeHeightText: StateFlow<String> = _resizeHeightText.asStateFlow()

  private val _resizePercent = MutableStateFlow(100f)
  val resizePercent: StateFlow<Float> = _resizePercent.asStateFlow()

  private val _resizeUsePercent = MutableStateFlow(false)
  val resizeUsePercent: StateFlow<Boolean> = _resizeUsePercent.asStateFlow()

  private val _lockAspectRatio = MutableStateFlow(true)
  val lockAspectRatio: StateFlow<Boolean> = _lockAspectRatio.asStateFlow()

  private val _resampleAlgorithm = MutableStateFlow(ResampleAlgorithm.BICUBIC)
  val resampleAlgorithm: StateFlow<ResampleAlgorithm> = _resampleAlgorithm.asStateFlow()

  // Compress Controls
  private val _compressUseTargetSize = MutableStateFlow(true)
  val compressUseTargetSize: StateFlow<Boolean> = _compressUseTargetSize.asStateFlow()

  private val _compressTargetValueText = MutableStateFlow("100")
  val compressTargetValueText: StateFlow<String> = _compressTargetValueText.asStateFlow()

  private val _compressTargetUnitIsMb = MutableStateFlow(false)
  val compressTargetUnitIsMb: StateFlow<Boolean> = _compressTargetUnitIsMb.asStateFlow()

  private val _compressQuality = MutableStateFlow(82)
  val compressQuality: StateFlow<Int> = _compressQuality.asStateFlow()

  private val _compressFormat = MutableStateFlow(OutputFormat.JPG)
  val compressFormat: StateFlow<OutputFormat> = _compressFormat.asStateFlow()

  // Crop Controls
  private val _cropSpec = MutableStateFlow(CropSpec())
  val cropSpec: StateFlow<CropSpec> = _cropSpec.asStateFlow()

  // Convert Controls
  private val _convertFormat = MutableStateFlow(OutputFormat.PNG)
  val convertFormat: StateFlow<OutputFormat> = _convertFormat.asStateFlow()

  private val _convertQuality = MutableStateFlow(90)
  val convertQuality: StateFlow<Int> = _convertQuality.asStateFlow()

  private val _convertBgColor = MutableStateFlow(Color.WHITE)
  val convertBgColor: StateFlow<Int> = _convertBgColor.asStateFlow()

  // Processed Preview Result
  private val _processedResult = MutableStateFlow<ProcessedImageResult?>(null)
  val processedResult: StateFlow<ProcessedImageResult?> = _processedResult.asStateFlow()

  private val _exportFileName = MutableStateFlow("resized_image")
  val exportFileName: StateFlow<String> = _exportFileName.asStateFlow()

  // Preset Fit Mode
  private val _presetFitMode = MutableStateFlow(PresetFitMode.COVER_CROP)
  val presetFitMode: StateFlow<PresetFitMode> = _presetFitMode.asStateFlow()

  // Batch State
  private val _batchItems = MutableStateFlow<List<BatchItem>>(emptyList())
  val batchItems: StateFlow<List<BatchItem>> = _batchItems.asStateFlow()

  private val _batchUsePercent = MutableStateFlow(true)
  val batchUsePercent: StateFlow<Boolean> = _batchUsePercent.asStateFlow()

  private val _batchScalePercent = MutableStateFlow(75f)
  val batchScalePercent: StateFlow<Float> = _batchScalePercent.asStateFlow()

  private val _batchWidthText = MutableStateFlow("1280")
  val batchWidthText: StateFlow<String> = _batchWidthText.asStateFlow()

  private val _batchHeightText = MutableStateFlow("720")
  val batchHeightText: StateFlow<String> = _batchHeightText.asStateFlow()

  private val _batchKeepAspect = MutableStateFlow(true)
  val batchKeepAspect: StateFlow<Boolean> = _batchKeepAspect.asStateFlow()

  private val _batchFormat = MutableStateFlow(OutputFormat.JPG)
  val batchFormat: StateFlow<OutputFormat> = _batchFormat.asStateFlow()

  private val _batchQuality = MutableStateFlow(85)
  val batchQuality: StateFlow<Int> = _batchQuality.asStateFlow()

  private val _batchUseTargetKb = MutableStateFlow(false)
  val batchUseTargetKb: StateFlow<Boolean> = _batchUseTargetKb.asStateFlow()

  private val _batchTargetKbText = MutableStateFlow("200")
  val batchTargetKbText: StateFlow<String> = _batchTargetKbText.asStateFlow()

  private val _isBatchProcessing = MutableStateFlow(false)
  val isBatchProcessing: StateFlow<Boolean> = _isBatchProcessing.asStateFlow()

  private val _batchProgress = MutableStateFlow(0 to 0)
  val batchProgress: StateFlow<Pair<Int, Int>> = _batchProgress.asStateFlow()

  private val _lastZipBytes = MutableStateFlow<ByteArray?>(null)
  val lastZipBytes: StateFlow<ByteArray?> = _lastZipBytes.asStateFlow()

  private val _updateCheckState = MutableStateFlow<UpdateCheckState>(UpdateCheckState.Idle)
  val updateCheckState: StateFlow<UpdateCheckState> = _updateCheckState.asStateFlow()

  init {
    viewModelScope.launch {
      val s = settingsRepo.settingsFlow.first()
      _resampleAlgorithm.value = s.defaultAlgorithm
      _compressQuality.value = s.defaultQuality
      _convertQuality.value = s.defaultQuality
      _batchQuality.value = s.defaultQuality
      _convertFormat.value = s.defaultFormat
      _batchFormat.value = s.defaultFormat
      _compressFormat.value =
        if (s.defaultFormat == OutputFormat.BMP || s.defaultFormat == OutputFormat.PNG)
          OutputFormat.JPG
        else s.defaultFormat
    }
  }

  fun selectToolTab(tab: EditorToolTab) {
    _activeToolTab.value = tab
  }

  fun loadSingleImage(uri: Uri) {
    viewModelScope.launch {
      _isLoadingImage.value = true
      val result =
        withContext(Dispatchers.IO) {
          ImageStorageHelper.loadFromUri(getApplication(), uri)
        }
      _isLoadingImage.value = false

      result.fold(
        onSuccess = { loaded ->
          setActiveLoadedImage(loaded)
          _events.tryEmit("Loaded ${loaded.fileName} (${loaded.width}×${loaded.height})")
        },
        onFailure = { err ->
          _events.tryEmit(err.message ?: "Unable to load selected image.")
        },
      )
    }
  }

  fun loadMultipleImages(uris: List<Uri>, alsoSetFirstAsActive: Boolean = false) {
    if (uris.isEmpty()) return
    viewModelScope.launch {
      _isLoadingImage.value = true
      val loadedList = mutableListOf<LoadedImage>()
      val failures = mutableListOf<String>()

      withContext(Dispatchers.IO) {
        for (uri in uris) {
          val res = ImageStorageHelper.loadFromUri(getApplication(), uri, maxDecodeSide = 3072)
          res.fold(
            onSuccess = { loadedList.add(it) },
            onFailure = { failures.add(it.message ?: "Unsupported file") },
          )
        }
      }
      _isLoadingImage.value = false

      if (loadedList.isNotEmpty()) {
        val currentSettings = settings.value
        val newItems =
          loadedList.map { img ->
            BatchItem(
              image = img,
              customWidth = img.width,
              customHeight = img.height,
              customFormat = currentSettings.defaultFormat,
              customQuality = currentSettings.defaultQuality,
            )
          }
        _batchItems.value = _batchItems.value + newItems
        if (alsoSetFirstAsActive || _activeImage.value == null) {
          setActiveLoadedImage(loadedList.first())
        }
        _events.tryEmit("Added ${loadedList.size} image(s) to batch queue")
      }
      if (failures.isNotEmpty()) {
        _events.tryEmit(failures.first())
      }
    }
  }

  private fun setActiveLoadedImage(loaded: LoadedImage) {
    _activeImage.value = loaded
    _workingBitmap.value = loaded.bitmap
    _processedResult.value = null
    _resizeWidthText.value = loaded.width.toString()
    _resizeHeightText.value = loaded.height.toString()
    _resizePercent.value = 100f
    _cropSpec.value = CropSpec()
    val prefix = settings.value.filenamePrefix
    val cleanName = ImageProcessor.sanitizeBaseFileName(loaded.fileName)
    _exportFileName.value = "${prefix}$cleanName"
  }

  fun removeActiveImage() {
    _activeImage.value = null
    _workingBitmap.value = null
    _processedResult.value = null
  }

  fun resetWorkingToOriginal() {
    val active = _activeImage.value ?: return
    _workingBitmap.value = active.bitmap
    _resizeWidthText.value = active.width.toString()
    _resizeHeightText.value = active.height.toString()
    _resizePercent.value = 100f
    _cropSpec.value = CropSpec()
    _processedResult.value = null
    _events.tryEmit("Reset image to original ${active.width}×${active.height}")
  }

  // --- Resize Controls ---

  fun setResizeWidth(input: String) {
    val digits = input.filter { it.isDigit() }.take(5)
    _resizeWidthText.value = digits
    val w = digits.toIntOrNull() ?: return
    val src = _workingBitmap.value ?: return
    if (_lockAspectRatio.value && src.width > 0 && w > 0) {
      val newH = ((w.toDouble() / src.width.toDouble()) * src.height.toDouble()).roundToInt()
        .coerceAtLeast(1)
      _resizeHeightText.value = newH.toString()
    }
    if (src.width > 0 && w > 0) {
      _resizePercent.value = ((w.toFloat() / src.width.toFloat()) * 100f).coerceIn(5f, 400f)
    }
  }

  fun setResizeHeight(input: String) {
    val digits = input.filter { it.isDigit() }.take(5)
    _resizeHeightText.value = digits
    val h = digits.toIntOrNull() ?: return
    val src = _workingBitmap.value ?: return
    if (_lockAspectRatio.value && src.height > 0 && h > 0) {
      val newW = ((h.toDouble() / src.height.toDouble()) * src.width.toDouble()).roundToInt()
        .coerceAtLeast(1)
      _resizeWidthText.value = newW.toString()
    }
    if (src.height > 0 && h > 0) {
      _resizePercent.value = ((h.toFloat() / src.height.toFloat()) * 100f).coerceIn(5f, 400f)
    }
  }

  fun setResizePercent(percent: Float) {
    val clamped = percent.coerceIn(5f, 400f)
    _resizePercent.value = clamped
    val src = _workingBitmap.value ?: return
    val newW = (src.width * (clamped / 100f)).roundToInt().coerceAtLeast(1)
    val newH = (src.height * (clamped / 100f)).roundToInt().coerceAtLeast(1)
    _resizeWidthText.value = newW.toString()
    _resizeHeightText.value = newH.toString()
  }

  fun setResizeUsePercent(usePercent: Boolean) {
    _resizeUsePercent.value = usePercent
  }

  fun toggleLockAspectRatio(locked: Boolean) {
    _lockAspectRatio.value = locked
    if (locked) {
      val src = _workingBitmap.value ?: return
      val w = _resizeWidthText.value.toIntOrNull() ?: src.width
      if (src.width > 0 && w > 0) {
        val newH = ((w.toDouble() / src.width.toDouble()) * src.height.toDouble()).roundToInt()
          .coerceAtLeast(1)
        _resizeHeightText.value = newH.toString()
      }
    }
  }

  fun setResampleAlgorithm(algorithm: ResampleAlgorithm) {
    _resampleAlgorithm.value = algorithm
  }

  fun applyResizeDimensionPreset(targetW: Int, targetH: Int) {
    _resizeUsePercent.value = false
    if (_lockAspectRatio.value) {
      val src = _workingBitmap.value
      if (src != null && src.width > 0) {
        val proportionalH =
          ((targetW.toDouble() / src.width.toDouble()) * src.height.toDouble()).roundToInt()
            .coerceAtLeast(1)
        _resizeWidthText.value = targetW.toString()
        _resizeHeightText.value = proportionalH.toString()
        return
      }
    }
    _resizeWidthText.value = targetW.toString()
    _resizeHeightText.value = targetH.toString()
  }

  fun executeResize() {
    val active = _activeImage.value ?: return
    val src = _workingBitmap.value ?: return
    val targetW = (_resizeWidthText.value.toIntOrNull() ?: src.width).coerceIn(1, 8192)
    val targetH = (_resizeHeightText.value.toIntOrNull() ?: src.height).coerceIn(1, 8192)
    val algo = _resampleAlgorithm.value
    val s = settings.value

    viewModelScope.launch {
      _isProcessing.value = true
      val result =
        withContext(Dispatchers.Default) {
          val resized = ImageProcessor.resizeBitmap(src, targetW, targetH, algo)
          val processed =
            ImageProcessor.processExport(
              source = resized,
              baseFileName = "${s.filenamePrefix}${active.fileName}",
              originalBytes = active.fileSizeBytes,
              originalWidth = active.width,
              originalHeight = active.height,
              format = s.defaultFormat,
              quality = s.defaultQuality,
              targetBytes = null,
              algorithm = algo,
            )
          resized to processed
        }
      _workingBitmap.value = result.first
      _processedResult.value = result.second
      _exportFileName.value = result.second.suggestedFileName.substringBeforeLast('.')
      _resizeWidthText.value = result.first.width.toString()
      _resizeHeightText.value = result.first.height.toString()
      _isProcessing.value = false
      logHistory(active, "Resize (${algo.label})", result.second, null)
    }
  }

  // --- Compress Controls ---

  fun setCompressUseTargetSize(useTarget: Boolean) {
    _compressUseTargetSize.value = useTarget
  }

  fun setCompressTargetValue(text: String) {
    _compressTargetValueText.value = text.filter { it.isDigit() || it == '.' }.take(8)
  }

  fun setCompressTargetUnitIsMb(isMb: Boolean) {
    _compressTargetUnitIsMb.value = isMb
  }

  fun selectCompressPresetKb(kb: Int) {
    _compressUseTargetSize.value = true
    if (kb >= 1024 && kb % 1024 == 0) {
      _compressTargetUnitIsMb.value = true
      _compressTargetValueText.value = (kb / 1024).toString()
    } else {
      _compressTargetUnitIsMb.value = false
      _compressTargetValueText.value = kb.toString()
    }
  }

  fun setCompressQuality(quality: Int) {
    _compressQuality.value = quality.coerceIn(1, 100)
  }

  fun setCompressFormat(format: OutputFormat) {
    _compressFormat.value = format
  }

  fun executeCompression() {
    val active = _activeImage.value ?: return
    val src = _workingBitmap.value ?: return
    val useTarget = _compressUseTargetSize.value
    val format = _compressFormat.value
    val quality = _compressQuality.value
    val targetValue = _compressTargetValueText.value.toDoubleOrNull() ?: 100.0
    val targetBytes =
      if (useTarget) {
        val multiplier = if (_compressTargetUnitIsMb.value) 1024.0 * 1024.0 else 1024.0
        (targetValue * multiplier).toLong().coerceAtLeast(1024L)
      } else null

    viewModelScope.launch {
      _isProcessing.value = true
      val res =
        withContext(Dispatchers.Default) {
          ImageProcessor.processExport(
            source = src,
            baseFileName = "compressed_${active.fileName}",
            originalBytes = active.fileSizeBytes,
            originalWidth = active.width,
            originalHeight = active.height,
            format = format,
            quality = quality,
            targetBytes = targetBytes,
            algorithm = _resampleAlgorithm.value,
          )
        }
      _processedResult.value = res
      _exportFileName.value = res.suggestedFileName.substringBeforeLast('.')
      _isProcessing.value = false
      logHistory(active, "Compress", res, null)
    }
  }

  // --- Crop & Transform Controls ---

  fun updateCropRect(left: Float, top: Float, right: Float, bottom: Float) {
    _cropSpec.value = _cropSpec.value.copy(left = left, top = top, right = right, bottom = bottom)
  }

  fun setCropAspectMode(mode: CropAspectMode) {
    val src = _workingBitmap.value
    val imgRatio = if (src != null && src.height > 0) src.width.toFloat() / src.height else 1f
    val targetRatio =
      when (mode) {
        CropAspectMode.CUSTOM -> {
          val cw = _cropSpec.value.customWidthRatio.coerceAtLeast(1)
          val ch = _cropSpec.value.customHeightRatio.coerceAtLeast(1)
          cw.toFloat() / ch.toFloat()
        }
        else -> mode.ratio
      }

    val (l, t, r, b) =
      if (targetRatio == null) {
        listOf(0.05f, 0.05f, 0.95f, 0.95f)
      } else {
        // Compute centered normalized crop box matching targetRatio in pixel space
        val normRatio = targetRatio / imgRatio
        if (normRatio >= 1f) {
          val boxW = 0.86f
          val boxH = (boxW / normRatio).coerceIn(0.15f, 0.90f)
          val adjW = (boxH * normRatio).coerceIn(0.15f, 0.90f)
          val cx = 0.5f
          val cy = 0.5f
          listOf(cx - adjW / 2f, cy - boxH / 2f, cx + adjW / 2f, cy + boxH / 2f)
        } else {
          val boxH = 0.86f
          val boxW = (boxH * normRatio).coerceIn(0.15f, 0.90f)
          val adjH = (boxW / normRatio).coerceIn(0.15f, 0.90f)
          val cx = 0.5f
          val cy = 0.5f
          listOf(cx - boxW / 2f, cy - adjH / 2f, cx + boxW / 2f, cy + adjH / 2f)
        }
      }

    _cropSpec.value =
      _cropSpec.value.copy(
        aspectMode = mode,
        isCircular = mode == CropAspectMode.CIRCLE,
        left = l,
        top = t,
        right = r,
        bottom = b,
      )
  }

  fun setCustomCropDimensions(wRatio: Int, hRatio: Int) {
    _cropSpec.value =
      _cropSpec.value.copy(
        customWidthRatio = wRatio.coerceIn(1, 9999),
        customHeightRatio = hRatio.coerceIn(1, 9999),
      )
    if (_cropSpec.value.aspectMode == CropAspectMode.CUSTOM) {
      setCropAspectMode(CropAspectMode.CUSTOM)
    }
  }

  fun rotateCrop90(clockwise: Boolean = true) {
    val delta = if (clockwise) 90 else -90
    val next = ((_cropSpec.value.rotationDegrees + delta) % 360 + 360) % 360
    _cropSpec.value = _cropSpec.value.copy(rotationDegrees = next)
  }

  fun setStraightenDegrees(deg: Float) {
    _cropSpec.value = _cropSpec.value.copy(straightenDegrees = deg.coerceIn(-45f, 45f))
  }

  fun toggleFlipHorizontal() {
    _cropSpec.value = _cropSpec.value.copy(flipHorizontal = !_cropSpec.value.flipHorizontal)
  }

  fun toggleFlipVertical() {
    _cropSpec.value = _cropSpec.value.copy(flipVertical = !_cropSpec.value.flipVertical)
  }

  fun setCropZoom(zoom: Float) {
    _cropSpec.value = _cropSpec.value.copy(zoom = zoom.coerceIn(1f, 4f))
  }

  fun resetCrop() {
    _cropSpec.value = CropSpec()
  }

  fun executeCropAndTransform() {
    val active = _activeImage.value ?: return
    val src = _workingBitmap.value ?: return
    val spec = _cropSpec.value
    val format =
      if (spec.isCircular && !settings.value.defaultFormat.supportsTransparency) OutputFormat.PNG
      else settings.value.defaultFormat
    val quality = settings.value.defaultQuality

    viewModelScope.launch {
      _isProcessing.value = true
      val (cropped, processed) =
        withContext(Dispatchers.Default) {
          val bmp = ImageProcessor.applyCropAndTransform(src, spec)
          val res =
            ImageProcessor.processExport(
              source = bmp,
              baseFileName = "cropped_${active.fileName}",
              originalBytes = active.fileSizeBytes,
              originalWidth = active.width,
              originalHeight = active.height,
              format = format,
              quality = quality,
            )
          bmp to res
        }
      _workingBitmap.value = cropped
      _cropSpec.value = CropSpec()
      _resizeWidthText.value = cropped.width.toString()
      _resizeHeightText.value = cropped.height.toString()
      _processedResult.value = processed
      _exportFileName.value = processed.suggestedFileName.substringBeforeLast('.')
      _isProcessing.value = false
      logHistory(active, if (spec.isCircular) "Circle Crop" else "Crop & Transform", processed, null)
    }
  }

  // --- Format Converter ---

  fun setConvertFormat(format: OutputFormat) {
    _convertFormat.value = format
  }

  fun setConvertQuality(quality: Int) {
    _convertQuality.value = quality.coerceIn(1, 100)
  }

  fun setConvertBgColor(color: Int) {
    _convertBgColor.value = color
  }

  fun executeFormatConversion() {
    val active = _activeImage.value ?: return
    val src = _workingBitmap.value ?: return
    val format = _convertFormat.value
    val quality = _convertQuality.value
    val bg = _convertBgColor.value

    viewModelScope.launch {
      _isProcessing.value = true
      val res =
        withContext(Dispatchers.Default) {
          ImageProcessor.processExport(
            source = src,
            baseFileName = "converted_${active.fileName}",
            originalBytes = active.fileSizeBytes,
            originalWidth = active.width,
            originalHeight = active.height,
            format = format,
            quality = quality,
            transparentBgFill = bg,
          )
        }
      _processedResult.value = res
      _exportFileName.value = res.suggestedFileName.substringBeforeLast('.')
      _isProcessing.value = false
      logHistory(active, "Convert → ${format.label}", res, null)
    }
  }

  // --- Social Media Presets ---

  fun setPresetFitMode(mode: PresetFitMode) {
    _presetFitMode.value = mode
  }

  fun applySocialPreset(preset: SocialPreset, onApplied: () -> Unit) {
    val active = _activeImage.value
    val src = _workingBitmap.value
    if (active == null || src == null) {
      _events.tryEmit("Select an image first to apply ${preset.platform} ${preset.label}")
      return
    }
    val fit = _presetFitMode.value
    val s = settings.value

    viewModelScope.launch {
      _isProcessing.value = true
      val (fitted, res) =
        withContext(Dispatchers.Default) {
          val bmp =
            ImageProcessor.applySocialPreset(
              source = src,
              presetWidth = preset.width,
              presetHeight = preset.height,
              fitMode = fit,
              algorithm = _resampleAlgorithm.value,
            )
          val exported =
            ImageProcessor.processExport(
              source = bmp,
              baseFileName = "${preset.platform.lowercase()}_${preset.width}x${preset.height}_${active.fileName}",
              originalBytes = active.fileSizeBytes,
              originalWidth = active.width,
              originalHeight = active.height,
              format = s.defaultFormat,
              quality = s.defaultQuality,
            )
          bmp to exported
        }
      _workingBitmap.value = fitted
      _resizeWidthText.value = fitted.width.toString()
      _resizeHeightText.value = fitted.height.toString()
      _processedResult.value = res
      _exportFileName.value = res.suggestedFileName.substringBeforeLast('.')
      _isProcessing.value = false
      logHistory(active, "${preset.platform} ${preset.label}", res, null)
      onApplied()
    }
  }

  fun addCustomPreset(name: String, width: Int, height: Int) {
    if (name.isBlank() || width <= 0 || height <= 0) return
    viewModelScope.launch {
      customPresetDao.insert(
        CustomPresetEntity(
          name = name.trim(),
          platform = "Custom",
          width = width.coerceIn(16, 16384),
          height = height.coerceIn(16, 16384),
        )
      )
      _events.tryEmit("Saved custom preset $name (${width}×${height})")
    }
  }

  fun deleteCustomPreset(preset: SocialPreset) {
    val numericId = preset.id.removePrefix("custom_").toLongOrNull() ?: return
    viewModelScope.launch { customPresetDao.deleteById(numericId) }
  }

  // --- Export / Save / Share ---

  fun setExportFileName(name: String) {
    _exportFileName.value = name
  }

  fun dismissProcessedPreview() {
    _processedResult.value = null
  }

  fun saveProcessedToGallery() {
    val res = _processedResult.value ?: return
    val finalName =
      "${ImageProcessor.sanitizeBaseFileName(_exportFileName.value)}.${res.format.extension}"
    viewModelScope.launch {
      val saved =
        withContext(Dispatchers.IO) {
          ImageStorageHelper.saveToGallery(getApplication(), res.outputBytes, finalName, res.format)
        }
      saved.fold(
        onSuccess = { uri ->
          _activeImage.value?.let { logHistory(it, "Saved ${res.format.label}", res, uri.toString()) }
          _events.tryEmit("Saved $finalName to Pictures/ImageResizerPro")
        },
        onFailure = { err ->
          _events.tryEmit("Save failed: ${err.localizedMessage}")
        },
      )
    }
  }

  fun saveProcessedToSafUri(uri: Uri) {
    val res = _processedResult.value ?: return
    viewModelScope.launch {
      val saved =
        withContext(Dispatchers.IO) {
          ImageStorageHelper.writeBytesToUri(getApplication(), uri, res.outputBytes)
        }
      saved.fold(
        onSuccess = {
          _events.tryEmit("Exported file successfully")
        },
        onFailure = { err ->
          _events.tryEmit("Export failed: ${err.localizedMessage}")
        },
      )
    }
  }

  fun buildShareUriForProcessed(): Uri? {
    val res = _processedResult.value ?: return null
    val finalName =
      "${ImageProcessor.sanitizeBaseFileName(_exportFileName.value)}.${res.format.extension}"
    return ImageStorageHelper.createShareableImageUri(getApplication(), res.outputBytes, finalName)
  }

  // --- Batch Processing ---

  fun removeBatchItem(id: String) {
    _batchItems.value = _batchItems.value.filterNot { it.id == id }
  }

  fun clearBatchQueue() {
    _batchItems.value = emptyList()
    _lastZipBytes.value = null
    _batchProgress.value = 0 to 0
  }

  fun setBatchUsePercent(usePercent: Boolean) {
    _batchUsePercent.value = usePercent
  }

  fun setBatchScalePercent(percent: Float) {
    _batchScalePercent.value = percent.coerceIn(10f, 300f)
  }

  fun setBatchWidth(text: String) {
    _batchWidthText.value = text.filter { it.isDigit() }.take(5)
  }

  fun setBatchHeight(text: String) {
    _batchHeightText.value = text.filter { it.isDigit() }.take(5)
  }

  fun setBatchKeepAspect(keep: Boolean) {
    _batchKeepAspect.value = keep
  }

  fun setBatchFormat(format: OutputFormat) {
    _batchFormat.value = format
  }

  fun setBatchQuality(quality: Int) {
    _batchQuality.value = quality.coerceIn(1, 100)
  }

  fun setBatchUseTargetKb(use: Boolean) {
    _batchUseTargetKb.value = use
  }

  fun setBatchTargetKb(text: String) {
    _batchTargetKbText.value = text.filter { it.isDigit() }.take(6)
  }

  fun updateBatchItemCustomSettings(
    itemId: String,
    useGlobal: Boolean,
    width: Int,
    height: Int,
    format: OutputFormat,
    quality: Int,
    targetKb: Int?,
  ) {
    _batchItems.value =
      _batchItems.value.map { item ->
        if (item.id == itemId) {
          item.copy(
            useGlobalSettings = useGlobal,
            customWidth = width.coerceIn(1, 8192),
            customHeight = height.coerceIn(1, 8192),
            customFormat = format,
            customQuality = quality.coerceIn(1, 100),
            customTargetKb = targetKb,
          )
        } else item
      }
  }

  fun runBatchProcessing() {
    val items = _batchItems.value
    if (items.isEmpty() || _isBatchProcessing.value) return

    viewModelScope.launch {
      _isBatchProcessing.value = true
      _batchProgress.value = 0 to items.size
      val updated = items.toMutableList()
      val zipEntries = mutableListOf<Pair<String, ByteArray>>()
      val prefix = settings.value.filenamePrefix
      val algo = _resampleAlgorithm.value

      for (index in updated.indices) {
        val item = updated[index]
        updated[index] = item.copy(status = BatchItemStatus.PROCESSING)
        _batchItems.value = updated.toList()

        val processedResult =
          withContext(Dispatchers.Default) {
            runCatching {
              val src = item.image.bitmap
              val (targetW, targetH) =
                if (item.useGlobalSettings) {
                  if (_batchUsePercent.value) {
                    val s = _batchScalePercent.value / 100f
                    (src.width * s).roundToInt().coerceAtLeast(1) to
                      (src.height * s).roundToInt().coerceAtLeast(1)
                  } else {
                    val reqW = (_batchWidthText.value.toIntOrNull() ?: src.width).coerceIn(1, 8192)
                    val reqH =
                      if (_batchKeepAspect.value && src.width > 0) {
                        ((reqW.toDouble() / src.width.toDouble()) * src.height.toDouble())
                          .roundToInt()
                          .coerceAtLeast(1)
                      } else {
                        (_batchHeightText.value.toIntOrNull() ?: src.height).coerceIn(1, 8192)
                      }
                    reqW to reqH
                  }
                } else {
                  item.customWidth to item.customHeight
                }

              val format = if (item.useGlobalSettings) _batchFormat.value else item.customFormat
              val quality = if (item.useGlobalSettings) _batchQuality.value else item.customQuality
              val targetBytes =
                if (item.useGlobalSettings) {
                  if (_batchUseTargetKb.value) {
                    (_batchTargetKbText.value.toLongOrNull() ?: 200L) * 1024L
                  } else null
                } else {
                  item.customTargetKb?.let { it.toLong() * 1024L }
                }

              val resized = ImageProcessor.resizeBitmap(src, targetW, targetH, algo)
              val res =
                ImageProcessor.processExport(
                  source = resized,
                  baseFileName = "${prefix}${item.image.fileName}",
                  originalBytes = item.image.fileSizeBytes,
                  originalWidth = item.image.width,
                  originalHeight = item.image.height,
                  format = format,
                  quality = quality,
                  targetBytes = targetBytes,
                  algorithm = algo,
                )
              if (resized !== src) resized.recycle()
              res
            }
          }

        processedResult.fold(
          onSuccess = { res ->
            updated[index] = item.copy(status = BatchItemStatus.DONE, result = res)
            zipEntries.add(res.suggestedFileName to res.outputBytes)
            logHistory(item.image, "Batch (${res.format.label})", res, null)
          },
          onFailure = { err ->
            updated[index] =
              item.copy(status = BatchItemStatus.ERROR, errorMessage = err.localizedMessage)
          },
        )
        _batchItems.value = updated.toList()
        _batchProgress.value = (index + 1) to updated.size
      }

      if (zipEntries.isNotEmpty()) {
        _lastZipBytes.value =
          withContext(Dispatchers.Default) { ImageStorageHelper.createZipBytes(zipEntries) }
      }
      _isBatchProcessing.value = false
      _events.tryEmit("Batch complete: ${zipEntries.size}/${updated.size} image(s) ready")
    }
  }

  fun saveBatchItemToGallery(item: BatchItem) {
    val res = item.result ?: return
    viewModelScope.launch {
      val saved =
        withContext(Dispatchers.IO) {
          ImageStorageHelper.saveToGallery(
            getApplication(),
            res.outputBytes,
            res.suggestedFileName,
            res.format,
          )
        }
      saved.fold(
        onSuccess = { _events.tryEmit("Saved ${res.suggestedFileName}") },
        onFailure = { _events.tryEmit("Save failed: ${it.localizedMessage}") },
      )
    }
  }

  fun saveZipToSafUri(uri: Uri) {
    val bytes = _lastZipBytes.value ?: return
    viewModelScope.launch {
      val res =
        withContext(Dispatchers.IO) {
          ImageStorageHelper.writeBytesToUri(getApplication(), uri, bytes)
        }
      res.fold(
        onSuccess = {
          _events.tryEmit("Saved ZIP archive (${ImageProcessor.formatBytes(bytes.size.toLong())})")
        },
        onFailure = { _events.tryEmit("ZIP export failed: ${it.localizedMessage}") },
      )
    }
  }

  fun buildBatchZipShareUri(): Uri? {
    val bytes = _lastZipBytes.value ?: return null
    return ImageStorageHelper.createShareableZipUri(getApplication(), bytes)
  }

  // --- Settings & History ---

  fun setThemeMode(mode: ThemeMode) {
    viewModelScope.launch { settingsRepo.setThemeMode(mode) }
  }

  fun setDefaultFormat(format: OutputFormat) {
    viewModelScope.launch {
      settingsRepo.setDefaultFormat(format)
      _convertFormat.value = format
      _batchFormat.value = format
    }
  }

  fun setDefaultQuality(quality: Int) {
    viewModelScope.launch {
      settingsRepo.setDefaultQuality(quality)
      _compressQuality.value = quality
      _convertQuality.value = quality
      _batchQuality.value = quality
    }
  }

  fun setDefaultAlgorithm(algorithm: ResampleAlgorithm) {
    viewModelScope.launch {
      settingsRepo.setDefaultAlgorithm(algorithm)
      _resampleAlgorithm.value = algorithm
    }
  }

  fun setFilenamePrefix(prefix: String) {
    viewModelScope.launch { settingsRepo.setFilenamePrefix(prefix) }
  }

  fun setLanguage(language: AppLanguage) {
    viewModelScope.launch { settingsRepo.setLanguage(language) }
  }

  fun setVersionJsonUrl(url: String) {
    viewModelScope.launch { settingsRepo.setVersionJsonUrl(url) }
  }

  fun checkForUpdates() {
    val url = settings.value.versionJsonUrl
    viewModelScope.launch {
      _updateCheckState.value = UpdateCheckState.Checking
      val result =
        withContext(Dispatchers.IO) {
          UpdateChecker.checkUpdate(
            versionJsonUrl = url,
            currentVersionCode = BuildConfig.VERSION_CODE,
            currentVersionName = BuildConfig.VERSION_NAME,
          )
        }
      _updateCheckState.value = result
    }
  }

  fun clearHistory() {
    viewModelScope.launch {
      recentDao.clearAll()
      _events.tryEmit("Processing history cleared")
    }
  }

  private fun logHistory(
    source: LoadedImage,
    operation: String,
    res: ProcessedImageResult,
    savedUri: String?,
  ) {
    viewModelScope.launch {
      recentDao.insert(
        RecentProjectEntity(
          fileName = res.suggestedFileName,
          operationType = operation,
          originalDimensions = "${source.width}×${source.height}",
          outputDimensions = "${res.outputWidth}×${res.outputHeight}",
          originalBytes = source.fileSizeBytes,
          outputBytes = res.outputBytes.size.toLong(),
          outputFormat = res.format.label,
          savedUriString = savedUri,
        )
      )
    }
  }
}
