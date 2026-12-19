package com.photonotes;

import java.util.ArrayList;
import java.util.List;

/** Snapshot stack so markup undo restores both new strokes and eraser removals. */
final class InkHistory {
 private final ArrayList<ArrayList<InkCodec.Stroke>> stack = new ArrayList<>();

 void clear() { stack.clear(); }

 boolean isEmpty() { return stack.isEmpty(); }

 void push(List<InkCodec.Stroke> strokes) { stack.add(copy(strokes)); }

 void dropLast() {
  if (!stack.isEmpty()) stack.remove(stack.size() - 1);
 }

 ArrayList<InkCodec.Stroke> undo() {
  if (stack.isEmpty()) return null;
  return stack.remove(stack.size() - 1);
 }

 static ArrayList<InkCodec.Stroke> copy(List<InkCodec.Stroke> strokes) {
  ArrayList<InkCodec.Stroke> out = new ArrayList<>();
  if (strokes == null) return out;
  for (InkCodec.Stroke stroke : strokes) if (stroke != null) out.add(stroke.copy());
  return out;
 }

 static boolean same(List<InkCodec.Stroke> a, List<InkCodec.Stroke> b) {
  if (a == b) return true;
  if (a == null || b == null || a.size() != b.size()) return false;
  for (int i = 0; i < a.size(); i++) {
   InkCodec.Stroke left = a.get(i), right = b.get(i);
   if (left.color != right.color || Math.abs(left.width - right.width) > 0.00001f) return false;
   if (!InkCodec.normalizeStyle(left.style).equals(InkCodec.normalizeStyle(right.style))) return false;
   if (left.points.size() != right.points.size()) return false;
   for (int p = 0; p < left.points.size(); p++) if (Math.abs(left.points.get(p) - right.points.get(p)) > 0.00001f) return false;
  }
  return true;
 }
}
