package com.photonotes;
public class QuadMathTest {
 public static void main(String[] args) {
  float[] q = QuadMath.inset(0.1f);
  if (!QuadMath.convex(q)) throw new AssertionError("inset should be convex");
  float[] mid = QuadMath.midpoints(q);
  if (Math.abs(mid[0] - 0.5f) > 0.0001f || Math.abs(mid[1] - 0.1f) > 0.0001f) throw new AssertionError("top midpoint");
  QuadMath.moveHandle(q, 4, 0.5f, 0.2f);
  if (Math.abs(q[1] - 0.2f) > 0.0001f || Math.abs(q[3] - 0.2f) > 0.0001f) throw new AssertionError("edge drag should move both corners");
  QuadMath.moveHandle(q, 0, 0.05f, 0.05f);
  if (Math.abs(q[0] - 0.05f) > 0.0001f) throw new AssertionError("corner drag");
  float[] crossed = {0.1f,0.1f, 0.9f,0.9f, 0.9f,0.1f, 0.1f,0.9f};
  if (QuadMath.convex(crossed)) throw new AssertionError("crossed quad");
  float[] rotated = QuadMath.rotate(QuadMath.inset(0.1f), 90);
  if (!QuadMath.convex(rotated)) throw new AssertionError("rotated quad");
  System.out.println("Quad math checks passed");
 }
}
