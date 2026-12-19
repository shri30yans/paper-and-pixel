package com.photonotes;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/** Markup shapes with bounds, rotation, color, and stroke width. */
final class ShapeCodec {
 static final String LINE = "line", RECT = "rect", OVAL = "oval", ARROW = "arrow";

 static final class Shape {
  String type;
  int color;
  float width;
  float x1, y1, x2, y2;
  float rotation;

  Shape(String type, int color, float width, float x1, float y1, float x2, float y2) {
   this(type, color, width, x1, y1, x2, y2, 0f);
  }

  Shape(String type, int color, float width, float x1, float y1, float x2, float y2, float rotation) {
   this.type = normalize(type);
   this.color = color;
   this.width = width;
   this.x1 = x1; this.y1 = y1; this.x2 = x2; this.y2 = y2;
   this.rotation = rotation;
  }

  Shape copy() { return new Shape(type, color, width, x1, y1, x2, y2, rotation); }

  float cx() { return (x1 + x2) / 2f; }
  float cy() { return (y1 + y2) / 2f; }

  float[] rotatePoint(float x, float y) {
   return rotateAround(x, y, cx(), cy(), rotation);
  }

  float[] unrotatePoint(float x, float y) {
   return rotateAround(x, y, cx(), cy(), -rotation);
  }

  float[] corners() {
   float[] raw = {
     Math.min(x1, x2), Math.min(y1, y2),
     Math.max(x1, x2), Math.min(y1, y2),
     Math.max(x1, x2), Math.max(y1, y2),
     Math.min(x1, x2), Math.max(y1, y2)
   };
   float[] out = new float[8];
   for (int i = 0; i < 4; i++) {
    float[] p = rotatePoint(raw[i * 2], raw[i * 2 + 1]);
    out[i * 2] = p[0];
    out[i * 2 + 1] = p[1];
   }
   return out;
  }

  float[] bounds() {
   float[] c = corners();
   float left = c[0], top = c[1], right = c[0], bottom = c[1];
   for (int i = 1; i < 4; i++) {
    left = Math.min(left, c[i * 2]);
    top = Math.min(top, c[i * 2 + 1]);
    right = Math.max(right, c[i * 2]);
    bottom = Math.max(bottom, c[i * 2 + 1]);
   }
   float pad = Math.max(0.012f, width);
   return new float[]{left - pad, top - pad, right + pad, bottom + pad};
  }

  boolean hit(float x, float y, float slop) {
   float[] local = unrotatePoint(x, y);
   float lx = local[0], ly = local[1];
   float radius = Math.max(slop, width * 0.8f);
   if (LINE.equals(type) || ARROW.equals(type)) return segmentDistance(x1, y1, x2, y2, lx, ly) <= radius;
   float left = Math.min(x1, x2), right = Math.max(x1, x2);
   float top = Math.min(y1, y2), bottom = Math.max(y1, y2);
   if (OVAL.equals(type)) {
    float rx = Math.max(0.004f, (right - left) / 2f), ry = Math.max(0.004f, (bottom - top) / 2f);
    float nx = (lx - (left + right) / 2f) / rx, ny = (ly - (top + bottom) / 2f) / ry;
    float d = (float) Math.hypot(nx, ny);
    return Math.abs(d - 1f) * Math.min(rx, ry) <= radius || d <= 1f && Math.min(rx, ry) * (1f - d) <= radius * 1.4f;
   }
   boolean inside = lx >= left - radius && lx <= right + radius && ly >= top - radius && ly <= bottom + radius;
   boolean nearEdge = Math.abs(lx - left) <= radius || Math.abs(lx - right) <= radius || Math.abs(ly - top) <= radius || Math.abs(ly - bottom) <= radius;
   return inside && (nearEdge || (lx >= left && lx <= right && ly >= top && ly <= bottom));
  }

  void move(float dx, float dy) {
   x1 += dx; y1 += dy; x2 += dx; y2 += dy;
  }

  void resizeTo(float x, float y) {
   float[] local = unrotatePoint(x, y);
   float anchorX = x1, anchorY = y1;
   x2 = local[0];
   y2 = local[1];
   if (Math.abs(x2 - anchorX) < 0.02f) x2 = anchorX + (x2 >= anchorX ? 0.02f : -0.02f);
   if (Math.abs(y2 - anchorY) < 0.02f) y2 = anchorY + (y2 >= anchorY ? 0.02f : -0.02f);
  }

  void rotateTo(float degrees) { rotation = degrees; }
 }

 static String normalize(String type) {
  if (LINE.equals(type) || OVAL.equals(type) || ARROW.equals(type)) return type;
  return RECT;
 }

 static float defaultWidth() { return 0.012f; }

 static String encode(List<Shape> shapes) {
  if (shapes == null || shapes.isEmpty()) return "";
  StringBuilder out = new StringBuilder();
  for (Shape s : shapes) {
   if (s == null) continue;
   if (out.length() > 0) out.append('|');
   out.append(String.format(Locale.US, "t:%s;c:%d;w:%.5f;r:%.3f;p:%.5f,%.5f,%.5f,%.5f",
     normalize(s.type), s.color, s.width, s.rotation, s.x1, s.y1, s.x2, s.y2));
  }
  return out.toString();
 }

 static ArrayList<Shape> decode(String raw) {
  ArrayList<Shape> shapes = new ArrayList<>();
  if (raw == null || raw.trim().isEmpty()) return shapes;
  for (String part : raw.split("\\|")) {
   try {
    String type = RECT; int color = 0xFFE53935; float width = defaultWidth(), rotation = 0f;
    float[] p = {0.2f, 0.2f, 0.4f, 0.4f};
    for (String field : part.split(";")) {
     if (field.startsWith("t:")) type = field.substring(2);
     else if (field.startsWith("c:")) color = Integer.parseInt(field.substring(2));
     else if (field.startsWith("w:")) width = Float.parseFloat(field.substring(2));
     else if (field.startsWith("r:")) rotation = Float.parseFloat(field.substring(2));
     else if (field.startsWith("p:")) {
      String[] n = field.substring(2).split(",");
      if (n.length == 4) for (int i = 0; i < 4; i++) p[i] = Float.parseFloat(n[i]);
     }
    }
    shapes.add(new Shape(type, color, Math.max(0.002f, Math.min(0.08f, width)), p[0], p[1], p[2], p[3], rotation));
   } catch (RuntimeException ignored) {}
  }
  return shapes;
 }

 static ArrayList<Shape> copyAll(List<Shape> shapes) {
  ArrayList<Shape> out = new ArrayList<>();
  if (shapes == null) return out;
  for (Shape s : shapes) if (s != null) out.add(s.copy());
  return out;
 }

 static ArrayList<Shape> rotate(List<Shape> shapes, int degrees) {
  int turns = ((degrees % 360) + 360) % 360 / 90;
  ArrayList<Shape> out = new ArrayList<>();
  for (Shape shape : shapes) {
   Shape next = shape.copy();
   for (int t = 0; t < turns; t++) {
    float[] a = InkCodec.rotatePoint(next.x1, next.y1, 90);
    float[] b = InkCodec.rotatePoint(next.x2, next.y2, 90);
    next.x1 = a[0]; next.y1 = a[1]; next.x2 = b[0]; next.y2 = b[1];
    next.rotation = next.rotation + 90f;
   }
   out.add(next);
  }
  return out;
 }

 static float[] rotateAround(float x, float y, float cx, float cy, float degrees) {
  double rad = Math.toRadians(degrees);
  float dx = x - cx, dy = y - cy;
  float cos = (float) Math.cos(rad), sin = (float) Math.sin(rad);
  return new float[]{cx + dx * cos - dy * sin, cy + dx * sin + dy * cos};
 }

 static float segmentDistance(float x1, float y1, float x2, float y2, float x, float y) {
  float vx = x2 - x1, vy = y2 - y1;
  float len2 = vx * vx + vy * vy;
  float t = len2 <= 0.0000001f ? 0f : Math.max(0f, Math.min(1f, ((x - x1) * vx + (y - y1) * vy) / len2));
  return (float) Math.hypot(x1 + t * vx - x, y1 + t * vy - y);
 }
}
