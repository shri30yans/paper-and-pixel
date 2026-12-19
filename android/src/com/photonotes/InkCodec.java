package com.photonotes;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/** Compact, Android-free ink serialization used by storage, preview, and tests. */
final class InkCodec {
 static final String PEN = "pen", PENCIL = "pencil", HIGHLIGHTER = "highlighter", MARKER = "marker";

 static final class Stroke {
  int color;
  float width;
  String style;
  final ArrayList<Float> points = new ArrayList<>();
  Stroke(int color, float width) { this(color, width, PEN); }
  Stroke(int color, float width, String style) {
   this.color = color;
   this.width = width;
   this.style = normalizeStyle(style);
  }
  Stroke copy() {
   Stroke s = new Stroke(color, width, style);
   s.points.addAll(points);
   return s;
  }
  boolean flatCap() { return HIGHLIGHTER.equals(style) || MARKER.equals(style); }
 }

 static String normalizeStyle(String style) {
  if (PENCIL.equals(style) || HIGHLIGHTER.equals(style) || MARKER.equals(style)) return style;
  return PEN;
 }

 static float defaultWidth(String style) {
  if (HIGHLIGHTER.equals(style)) return 0.038f;
  if (MARKER.equals(style)) return 0.022f;
  if (PENCIL.equals(style)) return 0.009f;
  return 0.012f;
 }

 static int defaultOpacity(String style) {
  return HIGHLIGHTER.equals(style) ? 102 : PENCIL.equals(style) ? 210 : 255;
 }

 static int withOpacity(int rgb, int opacity) {
  int a = Math.max(0, Math.min(255, opacity));
  return (a << 24) | (rgb & 0x00FFFFFF);
 }

 static int opacityOf(int color) { return (color >>> 24) & 0xFF; }

 static String encode(List<Stroke> strokes) {
  if (strokes == null || strokes.isEmpty()) return "";
  StringBuilder out = new StringBuilder();
  for (int i = 0; i < strokes.size(); i++) {
   Stroke s = strokes.get(i);
   if (s.points.size() < 4) continue;
   if (out.length() > 0) out.append('|');
   out.append(String.format(Locale.US, "c:%d;w:%.5f;s:%s;p:", s.color, s.width, normalizeStyle(s.style)));
   for (int p = 0; p < s.points.size(); p++) {
    if (p > 0) out.append(',');
    out.append(String.format(Locale.US, "%.5f", clamp(s.points.get(p))));
   }
  }
  return out.toString();
 }

 static ArrayList<Stroke> decode(String raw) {
  ArrayList<Stroke> strokes = new ArrayList<>();
  if (raw == null || raw.trim().isEmpty()) return strokes;
  String[] parts = raw.split("\\|");
  for (String part : parts) {
   Stroke stroke = parse(part);
   if (stroke != null) strokes.add(stroke);
  }
  return strokes;
 }

 static ArrayList<Stroke> rotate(List<Stroke> strokes, int degrees) {
  int turns = ((degrees % 360) + 360) % 360 / 90;
  ArrayList<Stroke> out = new ArrayList<>();
  for (Stroke stroke : strokes) {
   Stroke next = stroke.copy();
   for (int t = 0; t < turns; t++) {
    for (int i = 0; i + 1 < next.points.size(); i += 2) {
     float x = next.points.get(i), y = next.points.get(i + 1);
     next.points.set(i, 1f - y);
     next.points.set(i + 1, x);
    }
   }
   out.add(next);
  }
  return out;
 }

 static float[] rotatePoint(float x, float y, int degrees) {
  int turns = ((degrees % 360) + 360) % 360 / 90;
  for (int t = 0; t < turns; t++) {
   float nx = 1f - y;
   y = x;
   x = nx;
  }
  return new float[]{x, y};
 }

 static ArrayList<Stroke> eraseNear(List<Stroke> strokes, float x, float y, float radius) {
  ArrayList<Stroke> kept = new ArrayList<>();
  if (strokes == null) return kept;
  float r2 = radius * radius;
  for (Stroke stroke : strokes) {
   if (!hits(stroke, x, y, r2)) kept.add(stroke.copy());
  }
  return kept;
 }

 static boolean hits(Stroke stroke, float x, float y, float radiusSquared) {
  if (stroke == null || stroke.points.size() < 2) return false;
  for (int i = 0; i + 1 < stroke.points.size(); i += 2) {
   float dx = stroke.points.get(i) - x, dy = stroke.points.get(i + 1) - y;
   if (dx * dx + dy * dy <= radiusSquared) return true;
   if (i + 3 < stroke.points.size() && segmentHit(stroke.points.get(i), stroke.points.get(i + 1), stroke.points.get(i + 2), stroke.points.get(i + 3), x, y, radiusSquared)) return true;
  }
  return false;
 }

 private static boolean segmentHit(float x1, float y1, float x2, float y2, float x, float y, float radiusSquared) {
  float vx = x2 - x1, vy = y2 - y1;
  float len2 = vx * vx + vy * vy;
  float t = len2 <= 0.0000001f ? 0f : Math.max(0f, Math.min(1f, ((x - x1) * vx + (y - y1) * vy) / len2));
  float dx = x1 + t * vx - x, dy = y1 + t * vy - y;
  return dx * dx + dy * dy <= radiusSquared;
 }

 private static Stroke parse(String part) {
  try {
   int color = 0xff111111;
   float width = 0.012f;
   String style = PEN;
   String points = null;
   for (String field : part.split(";")) {
    if (field.startsWith("c:")) color = Integer.parseInt(field.substring(2));
    else if (field.startsWith("w:")) width = Float.parseFloat(field.substring(2));
    else if (field.startsWith("s:")) style = field.substring(2);
    else if (field.startsWith("p:")) points = field.substring(2);
   }
   if (points == null) return null;
   String[] nums = points.split(",");
   if (nums.length < 4 || nums.length % 2 != 0) return null;
   Stroke stroke = new Stroke(color, Math.max(0.002f, Math.min(0.08f, width)), style);
   for (String n : nums) stroke.points.add(clamp(Float.parseFloat(n)));
   return stroke;
  } catch (RuntimeException ignored) {
   return null;
  }
 }

 private static float clamp(float v) { return Math.max(0f, Math.min(1f, v)); }
}
