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
  InkCodec.Stroke hi = new InkCodec.Stroke(0x66FDD835, 0.038f, InkCodec.HIGHLIGHTER);
  hi.points.add(0.2f); hi.points.add(0.2f); hi.points.add(0.4f); hi.points.add(0.4f);
  ArrayList<InkCodec.Stroke> styled = new ArrayList<>();
  styled.add(hi);
  InkCodec.Stroke roundTrip = InkCodec.decode(InkCodec.encode(styled)).get(0);
  if (!InkCodec.HIGHLIGHTER.equals(roundTrip.style) || !roundTrip.flatCap()) throw new AssertionError("highlighter style");
  if (InkCodec.opacityOf(roundTrip.color) != 0x66) throw new AssertionError("opacity");
  ArrayList<InkCodec.Stroke> erased = InkCodec.eraseNear(styled, 0.3f, 0.3f, 0.05f);
  if (!erased.isEmpty()) throw new AssertionError("eraser should remove touched stroke");
  if (InkCodec.eraseNear(styled, 0.9f, 0.9f, 0.02f).size() != 1) throw new AssertionError("eraser miss");
  if (InkCodec.defaultOpacity(InkCodec.HIGHLIGHTER) != 102) throw new AssertionError("highlighter default opacity");
  System.out.println("Ink codec checks passed");
 }
}
