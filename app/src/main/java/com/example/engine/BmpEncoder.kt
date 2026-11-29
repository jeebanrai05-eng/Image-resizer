package com.example.engine

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import java.io.ByteArrayOutputStream
import java.nio.ByteBuffer
import java.nio.ByteOrder

/**
 * Pure Kotlin uncompressed 24-bit Windows BMP encoder.
 * Writes BITMAPFILEHEADER (14 bytes) + BITMAPINFOHEADER (40 bytes) + bottom-up BGR pixel rows
 * padded to 4-byte boundaries so exported .bmp files open reliably on Android, Windows, macOS,
 * and Linux.
 */
object BmpEncoder {

  fun encode(bitmap: Bitmap, transparentBackgroundColor: Int = Color.WHITE): ByteArray {
    val composited =
      if (bitmap.hasAlpha()) {
        val copy = Bitmap.createBitmap(bitmap.width, bitmap.height, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(copy)
        canvas.drawColor(transparentBackgroundColor)
        canvas.drawBitmap(bitmap, 0f, 0f, null)
        copy
      } else if (bitmap.config != Bitmap.Config.ARGB_8888) {
        bitmap.copy(Bitmap.Config.ARGB_8888, false)
      } else {
        bitmap
      }

    val width = composited.width
    val height = composited.height
    val rowBytesUnpadded = width * 3
    val rowPadding = (4 - (rowBytesUnpadded % 4)) % 4
    val rowStride = rowBytesUnpadded + rowPadding
    val pixelDataSize = rowStride * height
    val headerSize = 14 + 40
    val totalFileSize = headerSize + pixelDataSize

    val out = ByteArrayOutputStream(totalFileSize)
    val headerBuffer = ByteBuffer.allocate(headerSize).order(ByteOrder.LITTLE_ENDIAN)

    // BITMAPFILEHEADER (14 bytes)
    headerBuffer.put('B'.code.toByte())
    headerBuffer.put('M'.code.toByte())
    headerBuffer.putInt(totalFileSize)
    headerBuffer.putShort(0) // bfReserved1
    headerBuffer.putShort(0) // bfReserved2
    headerBuffer.putInt(headerSize) // bfOffBits

    // BITMAPINFOHEADER (40 bytes)
    headerBuffer.putInt(40) // biSize
    headerBuffer.putInt(width) // biWidth
    headerBuffer.putInt(height) // biHeight (positive => bottom-up)
    headerBuffer.putShort(1) // biPlanes
    headerBuffer.putShort(24) // biBitCount (24-bit RGB)
    headerBuffer.putInt(0) // biCompression (BI_RGB)
    headerBuffer.putInt(pixelDataSize) // biSizeImage
    headerBuffer.putInt(2835) // biXPelsPerMeter (~72 DPI)
    headerBuffer.putInt(2835) // biYPelsPerMeter (~72 DPI)
    headerBuffer.putInt(0) // biClrUsed
    headerBuffer.putInt(0) // biClrImportant

    out.write(headerBuffer.array())

    val rowPixels = IntArray(width)
    val rowBytes = ByteArray(rowStride)
    // Bottom-up row order
    for (y in height - 1 downTo 0) {
      composited.getPixels(rowPixels, 0, width, 0, y, width, 1)
      var byteIdx = 0
      for (x in 0 until width) {
        val argb = rowPixels[x]
        rowBytes[byteIdx++] = (argb and 0xFF).toByte() // B
        rowBytes[byteIdx++] = ((argb shr 8) and 0xFF).toByte() // G
        rowBytes[byteIdx++] = ((argb shr 16) and 0xFF).toByte() // R
      }
      for (p in 0 until rowPadding) {
        rowBytes[byteIdx++] = 0
      }
      out.write(rowBytes)
    }

    if (composited !== bitmap) {
      composited.recycle()
    }
    return out.toByteArray()
  }
}
