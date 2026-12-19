package com.photonotes;
import java.util.ArrayList;
public class StampCodecTest {
 public static void main(String[] args) {
  ArrayList<StampCodec.Stamp> stamps = new ArrayList<>();
  stamps.add(new StampCodec.Stamp("sig_1.png", 0.4f, 0.7f, 0.3f, "19 Dec 2026"));
  ArrayList<StampCodec.Stamp> decoded = StampCodec.decode(StampCodec.encode(stamps));
  if (decoded.size() != 1) throw new AssertionError("count");
  if (!"sig_1.png".equals(decoded.get(0).file)) throw new AssertionError("file");
  if (Math.abs(decoded.get(0).scale - 0.3f) > 0.0002f) throw new AssertionError("scale");
  if (!"19 Dec 2026".equals(decoded.get(0).date)) throw new AssertionError("date");
  System.out.println("Stamp codec checks passed");
 }
}
