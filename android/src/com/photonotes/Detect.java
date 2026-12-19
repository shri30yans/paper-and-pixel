package com.photonotes;

import android.graphics.Bitmap;

final class Detect {
 static float[] fromBitmap(Bitmap source) {
  if (source == null) return null;
  int max = Math.max(source.getWidth(), source.getHeight());
  int w = Math.max(8, source.getWidth() * 320 / max);
  int h = Math.max(8, source.getHeight() * 320 / max);
  Bitmap sample = (w == source.getWidth() && h == source.getHeight()) ? source : Bitmap.createScaledBitmap(source, w, h, true);
  int[] pixels = new int[w * h];
  sample.getPixels(pixels, 0, w, 0, 0, w, h);
  if (sample != source) sample.recycle();
  return PaperDetector.detect(pixels, w, h);
 }

 static float[] fromLuma(byte[] luma, int width, int height) {
  if (luma == null || width < 8 || height < 8 || luma.length < width * height) return null;
  int max = Math.max(width, height);
  int w = Math.max(8, width * 320 / max);
  int h = Math.max(8, height * 320 / max);
  int[] pixels = new int[w * h];
  for (int y = 0; y < h; y++) {
   int sy = y * height / h;
   for (int x = 0; x < w; x++) {
    int sx = x * width / w;
    int v = luma[sy * width + sx] & 255;
    pixels[y * w + x] = 0xff000000 | (v << 16) | (v << 8) | v;
   }
  }
  return PaperDetector.detect(pixels, w, h);
 }

 static float[] rotate(float[] quad, int degrees) {
  if (quad == null) return null;
  return QuadMath.rotate(quad, degrees);
 }
}
