package com.photonotes;
import java.util.ArrayList;
public class ShapeCodecTest {
 public static void main(String[] args) {
  ShapeCodec.Shape rect = new ShapeCodec.Shape(ShapeCodec.RECT, 0x66E53935, 0.014f, 0.20f, 0.20f, 0.50f, 0.46f);
  String encoded = ShapeCodec.encode(list(rect));
  ShapeCodec.Shape decoded = ShapeCodec.decode(encoded).get(0);
  if (!ShapeCodec.RECT.equals(decoded.type) || decoded.color != 0x66E53935) throw new AssertionError("serialize");
  if (Math.abs(decoded.width - 0.014f) > 0.0002f) throw new AssertionError("width");
  decoded.rotateTo(90f);
  float[] corner = decoded.rotatePoint(decoded.x2, decoded.y1);
  if (Math.abs(corner[0] - decoded.cx()) < 0.001f && Math.abs(corner[1] - decoded.cy()) < 0.001f) throw new AssertionError("rotate moved corner");
  float[] back = decoded.unrotatePoint(corner[0], corner[1]);
  if (Math.abs(back[0] - decoded.x2) > 0.001f || Math.abs(back[1] - decoded.y1) > 0.001f) throw new AssertionError("unrotate");
  decoded.resizeTo(decoded.cx() + 0.22f, decoded.cy() + 0.18f);
  if (Math.abs(decoded.x2 - decoded.x1) < 0.05f || Math.abs(decoded.y2 - decoded.y1) < 0.05f) throw new AssertionError("resize");
  decoded.move(0.05f, -0.03f);
  if (!decoded.hit(decoded.cx(), decoded.cy(), 0.02f)) throw new AssertionError("hit after move");
  ArrayList<ShapeCodec.Shape> rotated = ShapeCodec.rotate(list(rect), 90);
  if (Math.abs(rotated.get(0).rotation - 90f) > 0.01f) throw new AssertionError("page rotate");
  if (!ShapeCodec.decode("").isEmpty()) throw new AssertionError("empty");
  System.out.println("Shape codec checks passed");
 }
 static ArrayList<ShapeCodec.Shape> list(ShapeCodec.Shape shape) {
  ArrayList<ShapeCodec.Shape> out = new ArrayList<>();
  out.add(shape);
  return out;
 }
}
