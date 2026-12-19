package com.photonotes;

import java.util.ArrayList;
import java.util.List;

/** Freehand lasso hit-testing and selection transforms for strokes and shapes. */
final class LassoMath {
 static boolean pointInPolygon(float x, float y, List<Float> polygon) {
  if (polygon == null || polygon.size() < 6) return false;
  boolean inside = false;
  int n = polygon.size() / 2;
  for (int i = 0, j = n - 1; i < n; j = i++) {
   float xi = polygon.get(i * 2), yi = polygon.get(i * 2 + 1);
   float xj = polygon.get(j * 2), yj = polygon.get(j * 2 + 1);
   boolean crosses = ((yi > y) != (yj > y)) && (x < (xj - xi) * (y - yi) / ((yj - yi) == 0 ? 0.0000001f : (yj - yi)) + xi);
   if (crosses) inside = !inside;
  }
  return inside;
 }

 static boolean strokeHits(InkCodec.Stroke stroke, List<Float> polygon) {
  if (stroke == null || stroke.points.size() < 2) return false;
  for (int i = 0; i + 1 < stroke.points.size(); i += 2) {
   if (pointInPolygon(stroke.points.get(i), stroke.points.get(i + 1), polygon)) return true;
  }
  return false;
 }

 static boolean shapeHits(ShapeCodec.Shape shape, List<Float> polygon) {
  if (shape == null) return false;
  if (pointInPolygon(shape.cx(), shape.cy(), polygon)) return true;
  float[] corners = shape.corners();
  for (int i = 0; i < 4; i++) if (pointInPolygon(corners[i * 2], corners[i * 2 + 1], polygon)) return true;
  return false;
 }

 static int nearestStroke(List<InkCodec.Stroke> strokes, float x, float y, float radius) {
  int best = -1;
  float bestD = radius;
  if (strokes == null) return -1;
  for (int i = 0; i < strokes.size(); i++) {
   if (InkCodec.hits(strokes.get(i), x, y, radius * radius)) {
    best = i;
    bestD = 0f;
   }
  }
  return bestD == 0f ? best : -1;
 }

 static int nearestShape(List<ShapeCodec.Shape> shapes, float x, float y, float slop) {
  if (shapes == null) return -1;
  for (int i = shapes.size() - 1; i >= 0; i--) if (shapes.get(i).hit(x, y, slop)) return i;
  return -1;
 }

 static float[] bounds(List<InkCodec.Stroke> strokes, List<Integer> strokeIds, List<ShapeCodec.Shape> shapes, List<Integer> shapeIds) {
  float left = 1f, top = 1f, right = 0f, bottom = 0f;
  boolean any = false;
  if (strokes != null && strokeIds != null) for (int id : strokeIds) {
   if (id < 0 || id >= strokes.size()) continue;
   InkCodec.Stroke s = strokes.get(id);
   for (int i = 0; i + 1 < s.points.size(); i += 2) {
    left = Math.min(left, s.points.get(i)); right = Math.max(right, s.points.get(i));
    top = Math.min(top, s.points.get(i + 1)); bottom = Math.max(bottom, s.points.get(i + 1));
    any = true;
   }
  }
  if (shapes != null && shapeIds != null) for (int id : shapeIds) {
   if (id < 0 || id >= shapes.size()) continue;
   float[] b = shapes.get(id).bounds();
   left = Math.min(left, b[0]); top = Math.min(top, b[1]);
   right = Math.max(right, b[2]); bottom = Math.max(bottom, b[3]);
   any = true;
  }
  if (!any) return null;
  float pad = 0.018f;
  return new float[]{left - pad, top - pad, right + pad, bottom + pad};
 }

 static void moveStroke(InkCodec.Stroke stroke, float dx, float dy) {
  for (int i = 0; i + 1 < stroke.points.size(); i += 2) {
   stroke.points.set(i, stroke.points.get(i) + dx);
   stroke.points.set(i + 1, stroke.points.get(i + 1) + dy);
  }
 }

 static void rotateStroke(InkCodec.Stroke stroke, float cx, float cy, float degrees) {
  for (int i = 0; i + 1 < stroke.points.size(); i += 2) {
   float[] p = ShapeCodec.rotateAround(stroke.points.get(i), stroke.points.get(i + 1), cx, cy, degrees);
   stroke.points.set(i, p[0]);
   stroke.points.set(i + 1, p[1]);
  }
 }

 static void recolorStroke(InkCodec.Stroke stroke, int color) {
  int alpha = stroke.color & 0xFF000000;
  stroke.color = alpha | (color & 0x00FFFFFF);
 }

 static void recolorShape(ShapeCodec.Shape shape, int color) {
  int alpha = shape.color & 0xFF000000;
  shape.color = alpha | (color & 0x00FFFFFF);
 }

 static ArrayList<InkCodec.Stroke> copyStrokes(List<InkCodec.Stroke> strokes, List<Integer> ids, float dx, float dy) {
  ArrayList<InkCodec.Stroke> out = new ArrayList<>();
  if (strokes == null || ids == null) return out;
  for (int id : ids) {
   if (id < 0 || id >= strokes.size()) continue;
   InkCodec.Stroke copy = strokes.get(id).copy();
   moveStroke(copy, dx, dy);
   out.add(copy);
  }
  return out;
 }

 static ArrayList<ShapeCodec.Shape> copyShapes(List<ShapeCodec.Shape> shapes, List<Integer> ids, float dx, float dy) {
  ArrayList<ShapeCodec.Shape> out = new ArrayList<>();
  if (shapes == null || ids == null) return out;
  for (int id : ids) {
   if (id < 0 || id >= shapes.size()) continue;
   ShapeCodec.Shape copy = shapes.get(id).copy();
   copy.move(dx, dy);
   out.add(copy);
  }
  return out;
 }
}
