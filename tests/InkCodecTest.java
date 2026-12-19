package com.photonotes;
import java.util.ArrayList;
public class InkCodecTest {
 public static void main(String[] args) {
  ArrayList<InkCodec.Stroke> strokes = new ArrayList<>();
  InkCodec.Stroke stroke = new InkCodec.Stroke(0xFFE53935, 0.014f);
  stroke.points.add(0.10f); stroke.points.add(0.20f);
  stroke.points.add(0.30f); stroke.points.add(0.40f);
  strokes.add(stroke);
  String encoded = InkCodec.encode(strokes);
  ArrayList<InkCodec.Stroke> decoded = InkCodec.decode(encoded);
  if (decoded.size() != 1) throw new AssertionError("expected one stroke");
  if (decoded.get(0).color != 0xFFE53935) throw new AssertionError("color");
  if (Math.abs(decoded.get(0).width - 0.014f) > 0.0002f) throw new AssertionError("width");
  if (decoded.get(0).points.size() != 4) throw new AssertionError("points");
  if (Math.abs(decoded.get(0).points.get(0) - 0.10f) > 0.0002f) throw new AssertionError("x");
  ArrayList<InkCodec.Stroke> rotated = InkCodec.rotate(decoded, 90);
  if (Math.abs(rotated.get(0).points.get(0) - 0.80f) > 0.0002f) throw new AssertionError("rotate x " + rotated.get(0).points.get(0));
  if (Math.abs(rotated.get(0).points.get(1) - 0.10f) > 0.0002f) throw new AssertionError("rotate y " + rotated.get(0).points.get(1));
  if (!InkCodec.decode("").isEmpty()) throw new AssertionError("empty");
  if (!InkCodec.decode("not-a-stroke").isEmpty()) throw new AssertionError("invalid");
  System.out.println("Ink codec checks passed");
 }
}
