package com.photonotes;
import java.util.ArrayList;
public class MarkupHistoryTest {
 public static void main(String[] args) {
  ArrayList<InkCodec.Stroke> strokes = new ArrayList<>();
  ArrayList<ShapeCodec.Shape> shapes = new ArrayList<>();
  MarkupHistory history = new MarkupHistory();
  if (history.canUndo() || history.canRedo()) throw new AssertionError("empty stacks");
  history.push(strokes, shapes);
  InkCodec.Stroke stroke = new InkCodec.Stroke(0xFFE53935, 0.012f);
  stroke.points.add(0.1f); stroke.points.add(0.1f); stroke.points.add(0.2f); stroke.points.add(0.2f);
  strokes.add(stroke);
  history.push(strokes, shapes);
  shapes.add(new ShapeCodec.Shape(ShapeCodec.RECT, 0xFFE53935, 0.012f, 0.3f, 0.3f, 0.5f, 0.5f));
  MarkupHistory.Snapshot undone = history.undo(strokes, shapes);
  if (undone == null || undone.shapes.size() != 0 || undone.strokes.size() != 1) throw new AssertionError("undo shape");
  if (!history.canRedo()) throw new AssertionError("redo available");
  strokes.clear(); strokes.addAll(undone.strokes);
  shapes.clear(); shapes.addAll(undone.shapes);
  MarkupHistory.Snapshot redone = history.redo(strokes, shapes);
  if (redone == null || redone.shapes.size() != 1) throw new AssertionError("redo shape");
  strokes.clear(); strokes.addAll(redone.strokes);
  shapes.clear(); shapes.addAll(redone.shapes);
  history.push(strokes, shapes);
  strokes.clear();
  MarkupHistory.Snapshot erased = history.undo(strokes, shapes);
  if (erased.strokes.size() != 1 || erased.shapes.size() != 1) throw new AssertionError("undo erase");
  System.out.println("Markup history checks passed");
 }
}
