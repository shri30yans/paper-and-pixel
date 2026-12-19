package com.photonotes;

import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Matrix;
import android.graphics.Paint;
import java.io.IOException;

final class ScanProcessor {
 static Bitmap scan(Bitmap source, float[] p) throws IOException { return scan(source, p, "scan"); }

 static Bitmap scan(Bitmap source, float[] p, String mode) throws IOException {
  if (p == null || p.length != 8 || !convex(p)) throw new IOException("Move the corners so they outline the page.");
  float[] input = new float[8];
  for (int i = 0; i < 4; i++) { input[2 * i] = p[2 * i] * source.getWidth(); input[2 * i + 1] = p[2 * i + 1] * source.getHeight(); }
  int w = (int) ((distance(input, 0, 1) + distance(input, 3, 2)) / 2), h = (int) ((distance(input, 0, 3) + distance(input, 1, 2)) / 2);
  if (w < 32 || h < 32) throw new IOException("The selected page is too small.");
  float scale = Math.min(1, 2200f / Math.max(w, h));
  w = Math.max(1, (int) (w * scale)); h = Math.max(1, (int) (h * scale));
  Matrix matrix = new Matrix();
  if (!matrix.setPolyToPoly(input, 0, new float[]{0, 0, w, 0, w, h, 0, h}, 0, 4)) throw new IOException("Could not straighten this page.");
  Bitmap page = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888);
  Canvas canvas = new Canvas(page);
  canvas.drawColor(Color.WHITE);
  canvas.drawBitmap(source, matrix, new Paint(Paint.ANTI_ALIAS_FLAG | Paint.FILTER_BITMAP_FLAG));
  if ("photo".equals(mode)) return page;
  if ("whiteboard".equals(mode) || "card".equals(mode)) enhanceColor(page);
  else enhance(page);
  return page;
 }

 static boolean convex(float[] p) { return QuadMath.convex(p); }

 static void applyFilter(Bitmap page, String filter) {
  if (page == null || filter == null || "original".equals(filter)) return;
  if ("document".equals(filter)) enhance(page);
  else if ("gray".equals(filter)) grayscale(page);
  else if ("bright".equals(filter)) brighten(page);
  else if ("whiteboard".equals(filter)) enhanceColor(page);
 }

 private static float distance(float[] p, int a, int b) { return (float) Math.hypot(p[a * 2] - p[b * 2], p[a * 2 + 1] - p[b * 2 + 1]); }

 private static void enhance(Bitmap page) {
  int w = page.getWidth(), h = page.getHeight(), sw = (w + 3) / 4, sh = (h + 3) / 4;
  int[] pixels = new int[w * h];
  page.getPixels(pixels, 0, w, 0, 0, w, h);
  long[] integral = integral(pixels, w, h, sw, sh);
  int radius = Math.max(6, Math.min(sw, sh) / 12);
  for (int y = 0; y < h; y++) for (int x = 0; x < w; x++) {
   int mean = mean(integral, sw, sh, x / 4, y / 4, radius);
   int v = gray(pixels[y * w + x]);
   int corrected = Math.min(255, v * 235 / Math.max(45, mean));
   int ink = Math.max(0, Math.min(255, (corrected - 40) * 255 / 190));
   pixels[y * w + x] = Color.rgb(ink, ink, ink);
  }
  page.setPixels(pixels, 0, w, 0, 0, w, h);
 }

 private static void enhanceColor(Bitmap page) {
  int w = page.getWidth(), h = page.getHeight(), sw = (w + 3) / 4, sh = (h + 3) / 4;
  int[] pixels = new int[w * h];
  page.getPixels(pixels, 0, w, 0, 0, w, h);
  long[] integral = integral(pixels, w, h, sw, sh);
  int radius = Math.max(6, Math.min(sw, sh) / 12);
  for (int y = 0; y < h; y++) for (int x = 0; x < w; x++) {
   int mean = Math.max(45, mean(integral, sw, sh, x / 4, y / 4, radius));
   int c = pixels[y * w + x];
   int r = Math.min(255, ((c >> 16) & 255) * 235 / mean);
   int g = Math.min(255, ((c >> 8) & 255) * 235 / mean);
   int b = Math.min(255, (c & 255) * 235 / mean);
   pixels[y * w + x] = Color.rgb(r, g, b);
  }
  page.setPixels(pixels, 0, w, 0, 0, w, h);
 }

 private static void grayscale(Bitmap page) {
  int w = page.getWidth(), h = page.getHeight();
  int[] pixels = new int[w * h];
  page.getPixels(pixels, 0, w, 0, 0, w, h);
  for (int i = 0; i < pixels.length; i++) { int v = gray(pixels[i]); pixels[i] = Color.rgb(v, v, v); }
  page.setPixels(pixels, 0, w, 0, 0, w, h);
 }

 private static void brighten(Bitmap page) {
  int w = page.getWidth(), h = page.getHeight();
  int[] pixels = new int[w * h];
  page.getPixels(pixels, 0, w, 0, 0, w, h);
  for (int i = 0; i < pixels.length; i++) {
   int c = pixels[i];
   int r = Math.min(255, ((c >> 16) & 255) * 118 / 100 + 8);
   int g = Math.min(255, ((c >> 8) & 255) * 118 / 100 + 8);
   int b = Math.min(255, (c & 255) * 118 / 100 + 8);
   pixels[i] = Color.rgb(r, g, b);
  }
  page.setPixels(pixels, 0, w, 0, 0, w, h);
 }

 private static long[] integral(int[] pixels, int w, int h, int sw, int sh) {
  long[] integral = new long[(sw + 1) * (sh + 1)];
  for (int y = 0; y < sh; y++) {
   long row = 0;
   for (int x = 0; x < sw; x++) {
    int c = pixels[Math.min(y * 4, h - 1) * w + Math.min(x * 4, w - 1)];
    row += gray(c);
    integral[(y + 1) * (sw + 1) + x + 1] = integral[y * (sw + 1) + x + 1] + row;
   }
  }
  return integral;
 }

 private static int mean(long[] integral, int sw, int sh, int sx, int sy, int radius) {
  int x0 = Math.max(0, sx - radius), x1 = Math.min(sw, sx + radius + 1), y0 = Math.max(0, sy - radius), y1 = Math.min(sh, sy + radius + 1);
  long total = integral[y1 * (sw + 1) + x1] - integral[y0 * (sw + 1) + x1] - integral[y1 * (sw + 1) + x0] + integral[y0 * (sw + 1) + x0];
  return (int) (total / ((x1 - x0) * (y1 - y0)));
 }

 private static int gray(int c) { return (77 * ((c >> 16) & 255) + 150 * ((c >> 8) & 255) + 29 * (c & 255)) >> 8; }
}
