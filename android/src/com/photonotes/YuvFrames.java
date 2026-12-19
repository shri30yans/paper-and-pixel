package com.photonotes;

import java.nio.ByteBuffer;

/** Copies the Y plane from a YUV_420_888 frame into a packed luma buffer. */
final class YuvFrames {
 static byte[] luma(ByteBuffer buffer, int width, int height, int rowStride, int pixelStride) {
  if (buffer == null || width <= 0 || height <= 0 || rowStride <= 0 || pixelStride <= 0) return null;
  byte[] luma = new byte[width * height];
  byte[] row = new byte[rowStride];
  for (int y = 0; y < height; y++) {
   int start = y * rowStride;
   if (start >= buffer.limit()) break;
   buffer.position(start);
   int toRead = Math.min(rowStride, buffer.remaining());
   buffer.get(row, 0, toRead);
   for (int x = 0; x < width; x++) {
    int at = x * pixelStride;
    luma[y * width + x] = at < toRead ? row[at] : 0;
   }
  }
  return luma;
 }
}
