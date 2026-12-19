package com.photonotes;
import java.util.ArrayList;
public class InkHistoryTest {
 public static void main(String[] args) {
  ArrayList<InkCodec.Stroke> strokes = new ArrayList<>();
  strokes.add(stroke(0.1f, 0.1f, 0.2f, 0.2f));
  strokes.add(stroke(0.4f, 0.4f, 0.6f, 0.6f));
  InkHistory history = new InkHistory();
  history.push(strokes);
  ArrayList<InkCodec.Stroke> erased = InkCodec.eraseNear(strokes, 0.5f, 0.5f, 0.08f);
  if (erased.size() != 1) throw new AssertionError("eraser should remove the hit stroke");
  ArrayList<InkCodec.Stroke> restored = history.undo();
  if (restored == null || restored.size() != 2) throw new AssertionError("undo should restore erased strokes");
  if (!InkHistory.same(strokes, restored)) throw new AssertionError("restored snapshot");
  history.push(restored);
  restored.add(stroke(0.8f, 0.8f, 0.9f, 0.9f));
  ArrayList<InkCodec.Stroke> afterAdd = history.undo();
  if (afterAdd.size() != 2) throw new AssertionError("undo should remove the added stroke");
  history.push(afterAdd);
  history.dropLast();
  if (!history.isEmpty()) throw new AssertionError("unused erase snapshot");
  System.out.println("Ink history checks passed");
 }

 static InkCodec.Stroke stroke(float x1, float y1, float x2, float y2) {
  InkCodec.Stroke s = new InkCodec.Stroke(0xFFE53935, 0.012f, InkCodec.PEN);
  s.points.add(x1); s.points.add(y1); s.points.add(x2); s.points.add(y2);
  return s;
 }
}
