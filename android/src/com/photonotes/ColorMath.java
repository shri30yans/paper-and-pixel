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

 static float ringStroke(float outerRadius) {
  return Math.max(0.01f, outerRadius * 0.22f);
 }

 static float ringInnerRadius(float outerRadius) {
  return Math.max(0.01f, outerRadius - ringStroke(outerRadius));
 }

 static float ringMidRadius(float outerRadius) {
  return ringInnerRadius(outerRadius) + ringStroke(outerRadius) / 2f;
 }

 static float inscribedHalfSide(float innerRadius, float gapPx) {
  float usable = Math.max(0.01f, innerRadius - Math.max(0f, gapPx));
  return usable / (float) Math.sqrt(2.0);
 }

 static float ringCornerDistance(float halfSide) {
  return halfSide * (float) Math.sqrt(2.0);
 }

 static boolean inInscribedSquare(float dx, float dy, float halfSide) {
  return Math.abs(dx) <= halfSide && Math.abs(dy) <= halfSide;
 }

 static boolean onHueRing(float dist, float innerRadius, float outerRadius) {
  float slop = Math.max(outerRadius * 0.04f, (outerRadius - innerRadius) * 0.35f);
  return dist >= innerRadius - slop && dist <= outerRadius + slop;
 }

 static int squareColor(float dx, float dy, float halfSide, float hue) {
  float side = Math.max(0.01f, halfSide);
  float sat = clamp01((dx + side) / (2f * side));
  float value = clamp01(1f - (dy + side) / (2f * side));
  return hsv(hue, sat, Math.max(0.08f, value));
 }

 static int hueColor(float dx, float dy, int current) {
  float hue = (float) Math.toDegrees(Math.atan2(dy, dx));
  if (hue < 0) hue += 360f;
  float[] hsv = rgbToHsv(current == 0 ? 0xFFFF0000 : current);
  float sat = hsv[1] < 0.12f ? 1f : hsv[1];
  float value = hsv[2] < 0.12f ? 1f : hsv[2];
  return hsv(hue, sat, value);
 }

 static float[] hueThumbOffset(float hue, float midRadius) {
  float rad = (float) Math.toRadians(hue);
  return new float[]{(float) Math.cos(rad) * midRadius, (float) Math.sin(rad) * midRadius};
 }

 static int ringPick(float nx, float ny, int current) {
  float dx = nx - 0.5f, dy = ny - 0.5f;
  float dist = (float) Math.hypot(dx, dy);
  float outer = 0.50f;
  float inner = ringInnerRadius(outer);
  float half = inscribedHalfSide(inner, 0.02f);
  float[] hsv = rgbToHsv(current == 0 ? 0xFFFF0000 : current);
  if (inInscribedSquare(dx, dy, half)) return squareColor(dx, dy, half, hsv[0]);
  if (onHueRing(dist, inner, outer)) return hueColor(dx, dy, current);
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
