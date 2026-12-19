package com.photonotes;
public class QuadSmootherTest {
 public static void main(String[] args) {
  QuadSmoother smoother = new QuadSmoother(0.5f, 3);
  float[] a = {0.1f,0.1f,0.9f,0.1f,0.9f,0.9f,0.1f,0.9f};
  float[] first = smoother.update(a);
  if (Math.abs(first[0] - 0.1f) > 0.0001f) throw new AssertionError("first");
  float[] b = {0.2f,0.1f,0.9f,0.1f,0.9f,0.9f,0.1f,0.9f};
  float[] second = smoother.update(b);
  if (Math.abs(second[0] - 0.15f) > 0.0001f) throw new AssertionError("smooth " + second[0]);
  if (smoother.update(null) == null) throw new AssertionError("keep after one miss");
  smoother.update(null);
  if (smoother.update(null) != null) throw new AssertionError("hide after consecutive misses");
  System.out.println("Quad smoother checks passed");
 }
}
