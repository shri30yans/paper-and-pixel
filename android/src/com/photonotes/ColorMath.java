package com.photonotes;

/** Android-free color helpers for the markup grid, ring, and opacity math. */
final class ColorMath {
 static final int COLS = 12;
 static final int ROWS = 10;
 static final float[] HUES = {180f, 210f, 240f, 270f, 300f, 0f, 24f, 38f, 54f, 78f, 120f, 150f};

 static int hsv(float h, float s, float v) {
  float hue = ((h % 360f) + 360f) % 360f;
  float sat = clamp01(s), val = clamp01(v);
  float c = val * sat;
  float x = c * (1f - Math.abs((hue / 60f) % 2f - 1f));
  float m = val - c;
  float r = 0, g = 0, b = 0;
  if (hue < 60) { r = c; g = x; }
  else if (hue < 120) { r = x; g = c; }
  else if (hue < 180) { g = c; b = x; }
  else if (hue < 240) { g = x; b = c; }
  else if (hue < 300) { r = x; b = c; }
  else { r = c; b = x; }
  return 0xFF000000 | (Math.round((r + m) * 255) << 16) | (Math.round((g + m) * 255) << 8) | Math.round((b + m) * 255);
 }

 static float[] rgbToHsv(int color) {
  float r = ((color >> 16) & 0xFF) / 255f;
  float g = ((color >> 8) & 0xFF) / 255f;
  float b = (color & 0xFF) / 255f;
  float max = Math.max(r, Math.max(g, b)), min = Math.min(r, Math.min(g, b));
  float d = max - min;
  float h = 0;
  if (d > 0.0001f) {
   if (max == r) h = 60f * (((g - b) / d) % 6f);
   else if (max == g) h = 60f * (((b - r) / d) + 2f);
   else h = 60f * (((r - g) / d) + 4f);
  }
  if (h < 0) h += 360f;
  float s = max <= 0.0001f ? 0f : d / max;
  return new float[]{h, s, max};
 }

 static int gridColor(int col, int row) {
  int c = Math.max(0, Math.min(COLS - 1, col));
  int r = Math.max(0, Math.min(ROWS - 1, row));
  if (r == 0) {
   int v = Math.round(255f * (1f - c / (float) (COLS - 1)));
   return 0xFF000000 | (v << 16) | (v << 8) | v;
  }
  float hue = HUES[c];
  float t = (r - 1) / 8f;
  float value, sat;
  if (t < 0.45f) {
   value = 0.42f + t * 1.15f;
   sat = 0.78f + t * 0.40f;
  } else {
   value = 1f;
   sat = 1f - (t - 0.45f) * 1.15f;
  }
  return hsv(hue, Math.max(0.22f, Math.min(1f, sat)), Math.max(0.38f, Math.min(1f, value)));
 }

 static int ringColor(float nx, float ny) {
  return ringPick(nx, ny, 0xFFFF0000);
 }

 static int ringPick(float nx, float ny, int current) {
  float dx = nx - 0.5f, dy = ny - 0.5f;
  float dist = (float) Math.hypot(dx, dy);
  float[] hsv = rgbToHsv(current == 0 ? 0xFFFF0000 : current);
  if (dist >= 0.30f && dist <= 0.50f) {
   float hue = (float) Math.toDegrees(Math.atan2(dy, dx));
   if (hue < 0) hue += 360f;
   float sat = Math.max(0.18f, Math.min(1f, (dist - 0.30f) / 0.20f));
   float value = hsv[2] < 0.12f ? 1f : hsv[2];
   return hsv(hue, sat, value);
  }
  if (dist < 0.28f) {
   float sat = clamp01((nx - 0.22f) / 0.56f);
   float value = clamp01(1f - (ny - 0.22f) / 0.56f);
   return hsv(hsv[0], sat, Math.max(0.08f, value));
  }
  return 0;
 }

 static int withAlpha(int color, int alpha) {
  return (Math.max(0, Math.min(255, alpha)) << 24) | (color & 0x00FFFFFF);
 }

 static int opacityPercent(int color) {
  return Math.round(((color >>> 24) & 0xFF) * 100f / 255f);
 }

 private static float clamp01(float v) { return Math.max(0f, Math.min(1f, v)); }
}
