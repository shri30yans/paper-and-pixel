package com.photonotes;

import java.util.ArrayList;
import java.util.List;

/** Undo/redo snapshots covering ink strokes and markup shapes together. */
final class MarkupHistory {
 static final class Snapshot {
  final ArrayList<InkCodec.Stroke> strokes;
  final ArrayList<ShapeCodec.Shape> shapes;
  Snapshot(List<InkCodec.Stroke> strokes, List<ShapeCodec.Shape> shapes) {
   this.strokes = InkHistory.copy(strokes);
   this.shapes = ShapeCodec.copyAll(shapes);
  }
 }

 private final ArrayList<Snapshot> undo = new ArrayList<>();
 private final ArrayList<Snapshot> redo = new ArrayList<>();

 void clear() { undo.clear(); redo.clear(); }
 boolean canUndo() { return !undo.isEmpty(); }
 boolean canRedo() { return !redo.isEmpty(); }

 void push(List<InkCodec.Stroke> strokes, List<ShapeCodec.Shape> shapes) {
  undo.add(new Snapshot(strokes, shapes));
  redo.clear();
 }

 void dropLast() {
  if (!undo.isEmpty()) undo.remove(undo.size() - 1);
 }

 Snapshot undo(List<InkCodec.Stroke> strokes, List<ShapeCodec.Shape> shapes) {
  if (undo.isEmpty()) return null;
  redo.add(new Snapshot(strokes, shapes));
  return undo.remove(undo.size() - 1);
 }

 Snapshot redo(List<InkCodec.Stroke> strokes, List<ShapeCodec.Shape> shapes) {
  if (redo.isEmpty()) return null;
  undo.add(new Snapshot(strokes, shapes));
  return redo.remove(redo.size() - 1);
 }
}
