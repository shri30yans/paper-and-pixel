package com.photonotes;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/** Compact, Android-free ink serialization used by storage, preview, and tests. */
final class InkCodec {
 static final class Stroke {
  int color;
  float width;
  final ArrayList<Float> points = new ArrayList<>();
  Stroke(int color, float width) { this.color = color; this.width = width; }
  Stroke copy() {
   Stroke s = new Stroke(color, width);
   s.points.addAll(points);
   return s;
  }
 }

 static String encode(List<Stroke> strokes) {
  if (strokes == null || strokes.isEmpty()) return "";
  StringBuilder out = new StringBuilder();
  for (int i = 0; i < strokes.size(); i++) {
   Stroke s = strokes.get(i);
   if (s.points.size() < 4) continue;
   if (out.length() > 0) out.append('|');
   out.append(String.format(Locale.US, "c:%d;w:%.5f;p:", s.color, s.width));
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

 private static Stroke parse(String part) {
  try {
   int color = 0xff111111;
   float width = 0.012f;
   String points = null;
   for (String field : part.split(";")) {
    if (field.startsWith("c:")) color = Integer.parseInt(field.substring(2));
    else if (field.startsWith("w:")) width = Float.parseFloat(field.substring(2));
    else if (field.startsWith("p:")) points = field.substring(2);
   }
   if (points == null) return null;
   String[] nums = points.split(",");
   if (nums.length < 4 || nums.length % 2 != 0) return null;
   Stroke stroke = new Stroke(color, Math.max(0.002f, Math.min(0.08f, width)));
   for (String n : nums) stroke.points.add(clamp(Float.parseFloat(n)));
   return stroke;
  } catch (RuntimeException ignored) {
   return null;
  }
 }

 private static float clamp(float v) { return Math.max(0f, Math.min(1f, v)); }
}
