package com.example.ui.screens

import android.graphics.Bitmap
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.unit.dp
import com.example.model.CropAspectMode
import com.example.model.CropSpec
import kotlin.math.abs
import kotlin.math.min
import kotlin.math.roundToInt

private enum class DragHandle {
  NONE,
  MOVE,
  TOP_LEFT,
  TOP_RIGHT,
  BOTTOM_LEFT,
  BOTTOM_RIGHT,
}

@Composable
fun InteractiveCropCanvas(
  bitmap: Bitmap,
  cropSpec: CropSpec,
  onCropRectChanged: (left: Float, top: Float, right: Float, bottom: Float) -> Unit,
  modifier: Modifier = Modifier,
) {
  val totalRotation = cropSpec.rotationDegrees.toFloat() + cropSpec.straightenDegrees
  val swappedAxes = (cropSpec.rotationDegrees % 180) != 0
  val effectiveWidth = if (swappedAxes) bitmap.height else bitmap.width
  val effectiveHeight = if (swappedAxes) bitmap.width else bitmap.height

  val outW = ((cropSpec.right - cropSpec.left) * effectiveWidth / cropSpec.zoom).roundToInt().coerceAtLeast(1)
  val outH = ((cropSpec.bottom - cropSpec.top) * effectiveHeight / cropSpec.zoom).roundToInt().coerceAtLeast(1)

  var activeHandle by remember { mutableStateOf(DragHandle.NONE) }

  BoxWithConstraints(
    modifier =
      modifier
        .clip(RoundedCornerShape(18.dp))
        .background(Color(0xFF0A0F1A))
  ) {
    Image(
      bitmap = bitmap.asImageBitmap(),
      contentDescription = "Interactive crop preview",
      contentScale = ContentScale.Fit,
      modifier =
        Modifier.fillMaxSize().graphicsLayer {
          rotationZ = totalRotation
          scaleX = (if (cropSpec.flipHorizontal) -1f else 1f) * cropSpec.zoom
          scaleY = (if (cropSpec.flipVertical) -1f else 1f) * cropSpec.zoom
        },
    )

    val primaryColor = MaterialTheme.colorScheme.primary

    Canvas(
      modifier =
        Modifier.fillMaxSize().pointerInput(cropSpec.aspectMode, cropSpec.customWidthRatio, cropSpec.customHeightRatio) {
          detectDragGestures(
            onDragStart = { start ->
              val w = size.width.toFloat().coerceAtLeast(1f)
              val h = size.height.toFloat().coerceAtLeast(1f)
              val l = cropSpec.left * w
              val t = cropSpec.top * h
              val r = cropSpec.right * w
              val b = cropSpec.bottom * h
              val hitRadius = 48f

              activeHandle =
                when {
                  abs(start.x - l) < hitRadius && abs(start.y - t) < hitRadius -> DragHandle.TOP_LEFT
                  abs(start.x - r) < hitRadius && abs(start.y - t) < hitRadius -> DragHandle.TOP_RIGHT
                  abs(start.x - l) < hitRadius && abs(start.y - b) < hitRadius -> DragHandle.BOTTOM_LEFT
                  abs(start.x - r) < hitRadius && abs(start.y - b) < hitRadius -> DragHandle.BOTTOM_RIGHT
                  start.x in l..r && start.y in t..b -> DragHandle.MOVE
                  else -> DragHandle.MOVE
                }
            },
            onDragEnd = { activeHandle = DragHandle.NONE },
            onDragCancel = { activeHandle = DragHandle.NONE },
            onDrag = { change, dragAmount ->
              change.consume()
              val w = size.width.toFloat().coerceAtLeast(1f)
              val h = size.height.toFloat().coerceAtLeast(1f)
              val dx = dragAmount.x / w
              val dy = dragAmount.y / h
              val minSize = 0.08f

              var l = cropSpec.left
              var t = cropSpec.top
              var r = cropSpec.right
              var b = cropSpec.bottom

              val lockedRatio =
                when (cropSpec.aspectMode) {
                  CropAspectMode.FREE -> null
                  CropAspectMode.CUSTOM -> {
                    val cw = cropSpec.customWidthRatio.coerceAtLeast(1).toFloat()
                    val ch = cropSpec.customHeightRatio.coerceAtLeast(1).toFloat()
                    (cw / ch) * (h / w)
                  }
                  else -> cropSpec.aspectMode.ratio?.let { it * (h / w) }
                }

              when (activeHandle) {
                DragHandle.MOVE -> {
                  val bw = r - l
                  val bh = b - t
                  val nl = (l + dx).coerceIn(0f, 1f - bw)
                  val nt = (t + dy).coerceIn(0f, 1f - bh)
                  l = nl
                  t = nt
                  r = nl + bw
                  b = nt + bh
                }
                DragHandle.TOP_LEFT -> {
                  l = (l + dx).coerceIn(0f, r - minSize)
                  t =
                    if (lockedRatio != null) (b - (r - l) / lockedRatio).coerceIn(0f, b - minSize)
                    else (t + dy).coerceIn(0f, b - minSize)
                }
                DragHandle.TOP_RIGHT -> {
                  r = (r + dx).coerceIn(l + minSize, 1f)
                  t =
                    if (lockedRatio != null) (b - (r - l) / lockedRatio).coerceIn(0f, b - minSize)
                    else (t + dy).coerceIn(0f, b - minSize)
                }
                DragHandle.BOTTOM_LEFT -> {
                  l = (l + dx).coerceIn(0f, r - minSize)
                  b =
                    if (lockedRatio != null) (t + (r - l) / lockedRatio).coerceIn(t + minSize, 1f)
                    else (b + dy).coerceIn(t + minSize, 1f)
                }
                DragHandle.BOTTOM_RIGHT -> {
                  r = (r + dx).coerceIn(l + minSize, 1f)
                  b =
                    if (lockedRatio != null) (t + (r - l) / lockedRatio).coerceIn(t + minSize, 1f)
                    else (b + dy).coerceIn(t + minSize, 1f)
                }
                DragHandle.NONE -> {}
              }

              onCropRectChanged(l, t, r, b)
            },
          )
        }
    ) {
      val leftPx = cropSpec.left * size.width
      val topPx = cropSpec.top * size.height
      val rightPx = cropSpec.right * size.width
      val bottomPx = cropSpec.bottom * size.height
      val rectW = (rightPx - leftPx).coerceAtLeast(4f)
      val rectH = (bottomPx - topPx).coerceAtLeast(4f)

      // Darken outer region
      val scrim = Color.Black.copy(alpha = 0.56f)
      drawRect(scrim, topLeft = Offset.Zero, size = Size(size.width, topPx))
      drawRect(scrim, topLeft = Offset(0f, bottomPx), size = Size(size.width, size.height - bottomPx))
      drawRect(scrim, topLeft = Offset(0f, topPx), size = Size(leftPx, rectH))
      drawRect(scrim, topLeft = Offset(rightPx, topPx), size = Size(size.width - rightPx, rectH))

      // Rule-of-thirds grid inside crop area
      val gridColor = Color.White.copy(alpha = 0.45f)
      for (i in 1..2) {
        val x = leftPx + rectW * (i / 3f)
        val y = topPx + rectH * (i / 3f)
        drawLine(gridColor, Offset(x, topPx), Offset(x, bottomPx), strokeWidth = 1.5f)
        drawLine(gridColor, Offset(leftPx, y), Offset(rightPx, y), strokeWidth = 1.5f)
      }

      // Outer border
      drawRect(
        color = primaryColor,
        topLeft = Offset(leftPx, topPx),
        size = Size(rectW, rectH),
        style = Stroke(width = 3f),
      )

      // Circular crop overlay guide when Circle mode is active
      if (cropSpec.isCircular) {
        val diam = min(rectW, rectH)
        val cx = leftPx + rectW / 2f
        val cy = topPx + rectH / 2f
        drawCircle(
          color = Color.White,
          radius = diam / 2f,
          center = Offset(cx, cy),
          style =
            Stroke(
              width = 3f,
              pathEffect = PathEffect.dashPathEffect(floatArrayOf(14f, 10f), 0f),
            ),
        )
      }

      // Corner handles
      val cornerLen = 24f
      val strokeW = 7f
      val corners =
        listOf(
          // Top-Left
          Path().apply {
            moveTo(leftPx, topPx + cornerLen)
            lineTo(leftPx, topPx)
            lineTo(leftPx + cornerLen, topPx)
          },
          // Top-Right
          Path().apply {
            moveTo(rightPx - cornerLen, topPx)
            lineTo(rightPx, topPx)
            lineTo(rightPx, topPx + cornerLen)
          },
          // Bottom-Left
          Path().apply {
            moveTo(leftPx, bottomPx - cornerLen)
            lineTo(leftPx, bottomPx)
            lineTo(leftPx + cornerLen, bottomPx)
          },
          // Bottom-Right
          Path().apply {
            moveTo(rightPx - cornerLen, bottomPx)
            lineTo(rightPx, bottomPx)
            lineTo(rightPx, bottomPx - cornerLen)
          },
        )
      corners.forEach { path -> drawPath(path, Color.White, style = Stroke(width = strokeW)) }
    }

    Surface(
      color = Color.Black.copy(alpha = 0.72f),
      shape = RoundedCornerShape(8.dp),
      modifier = Modifier.align(Alignment.BottomCenter).padding(10.dp),
    ) {
      Text(
        text =
          if (cropSpec.isCircular) "Circle Output: ${min(outW, outH)} × ${min(outW, outH)} px"
          else "Crop Output: $outW × $outH px",
        style = MaterialTheme.typography.labelSmall,
        color = Color(0xFF38BDF8),
        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
      )
    }
  }
}
