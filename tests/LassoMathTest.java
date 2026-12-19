package com.photonotes;
import java.util.ArrayList;
public class LassoMathTest {
 public static void main(String[] args) {
  ArrayList<Float> loop = new ArrayList<>();
  add(loop, 0.10f, 0.10f); add(loop, 0.60f, 0.10f); add(loop, 0.60f, 0.60f); add(loop, 0.10f, 0.60f);
  if (!LassoMath.pointInPolygon(0.30f, 0.30f, loop)) throw new AssertionError("inside");
  if (LassoMath.pointInPolygon(0.90f, 0.90f, loop)) throw new AssertionError("outside");
  InkCodec.Stroke stroke = new InkCodec.Stroke(0xFFE53935, 0.012f);
  stroke.points.add(0.20f); stroke.points.add(0.20f); stroke.points.add(0.40f); stroke.points.add(0.40f);
  if (!LassoMath.strokeHits(stroke, loop)) throw new AssertionError("stroke hit");
  ShapeCodec.Shape shape = new ShapeCodec.Shape(ShapeCodec.RECT, 0xFFE53935, 0.012f, 0.22f, 0.22f, 0.48f, 0.50f);
  if (!LassoMath.shapeHits(shape, loop)) throw new AssertionError("shape hit");
  ArrayList<InkCodec.Stroke> strokes = new ArrayList<>(); strokes.add(stroke);
  ArrayList<ShapeCodec.Shape> shapes = new ArrayList<>(); shapes.add(shape);
  ArrayList<Integer> strokeIds = new ArrayList<>(); strokeIds.add(0);
  ArrayList<Integer> shapeIds = new ArrayList<>(); shapeIds.add(0);
  float[] box = LassoMath.bounds(strokes, strokeIds, shapes, shapeIds);
  if (box == null || box[2] <= box[0]) throw new AssertionError("bounds");
  LassoMath.moveStroke(stroke, 0.05f, 0.05f);
  if (Math.abs(stroke.points.get(0) - 0.25f) > 0.0002f) throw new AssertionError("move");
  LassoMath.rotateStroke(stroke, 0.30f, 0.30f, 90f);
  LassoMath.recolorStroke(stroke, 0xFF1E88E5);
  if ((stroke.color & 0x00FFFFFF) != 0x001E88E5) throw new AssertionError("recolor stroke");
  LassoMath.recolorShape(shape, 0xFF43A047);
  if ((shape.color & 0x00FFFFFF) != 0x0043A047) throw new AssertionError("recolor shape");
  ArrayList<InkCodec.Stroke> copied = LassoMath.copyStrokes(strokes, strokeIds, 0.04f, 0.04f);
  ArrayList<ShapeCodec.Shape> copiedShapes = LassoMath.copyShapes(shapes, shapeIds, 0.04f, 0.04f);
  if (copied.size() != 1 || copiedShapes.size() != 1) throw new AssertionError("copy");
  if (Math.abs(copiedShapes.get(0).x1 - (shape.x1 + 0.04f)) > 0.0002f) throw new AssertionError("copy offset");
  System.out.println("Lasso math checks passed");
 }
 static void add(ArrayList<Float> loop, float x, float y) { loop.add(x); loop.add(y); }
}
