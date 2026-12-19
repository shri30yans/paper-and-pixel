package com.photonotes;
import java.util.ArrayList;
public class MarkCodecTest {
 public static void main(String[] args) {
  ArrayList<MarkCodec.Mark> marks = new ArrayList<>();
  marks.add(new MarkCodec.Mark("arrow", 0xFFE53935, 0.1f, 0.2f, 0.4f, 0.5f, 1));
  marks.add(new MarkCodec.Mark("marker", 0xFF1E88E5, 0.6f, 0.6f, 0.6f, 0.6f, 2));
  ArrayList<MarkCodec.Mark> decoded = MarkCodec.decode(MarkCodec.encode(marks));
  if (decoded.size() != 2) throw new AssertionError("count");
  if (!"arrow".equals(decoded.get(0).type)) throw new AssertionError("type");
  if (decoded.get(1).number != 2) throw new AssertionError("number");
  if (MarkCodec.nextNumber(decoded) != 3) throw new AssertionError("next");
  ArrayList<MarkCodec.Mark> rotated = MarkCodec.rotate(decoded, 90);
  if (Math.abs(rotated.get(0).x1 - 0.8f) > 0.0002f) throw new AssertionError("rotate");
  System.out.println("Mark codec checks passed");
 }
}
