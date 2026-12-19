package com.photonotes;

/** Android-free pixel sampling for the markup eyedropper. */
final class EyedropperMath {
 static int clampIndex(float normalized, int size) {
  if (size <= 1) return 0;
  int index = Math.round(normalized * (size - 1));
  return Math.max(0, Math.min(size - 1, index));
 }

 static int sample(int[] pixels, int width, int height, float nx, float ny) {
  if (pixels == null || width <= 0 || height <= 0 || pixels.length < width * height) return 0;
  int x = clampIndex(nx, width);
  int y = clampIndex(ny, height);
  return pixels[y * width + x] | 0xFF000000;
 }

 static int sampleArgb(int color) { return color | 0xFF000000; }
}
