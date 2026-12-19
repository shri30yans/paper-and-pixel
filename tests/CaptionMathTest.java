package com.photonotes;
public class CaptionMathTest {
 public static void main(String[] args) {
  if (CaptionMath.clampSize(0.001f) != CaptionMath.MIN_SIZE) throw new AssertionError("min size");
  if (CaptionMath.clampSize(1f) != CaptionMath.MAX_SIZE) throw new AssertionError("max size");
  if (CaptionMath.clampX(-1) != 0.04f) throw new AssertionError("min x");
  if (CaptionMath.clampY(2) != 0.96f) throw new AssertionError("max y");
  float bigger = CaptionMath.nudgeSize(CaptionMath.DEFAULT_SIZE, 0.01f);
  if (bigger <= CaptionMath.DEFAULT_SIZE) throw new AssertionError("nudge");
  float[] rotated = CaptionMath.rotate(0.2f, 0.3f, 90);
  if (Math.abs(rotated[0] - 0.7f) > 0.0001f || Math.abs(rotated[1] - 0.2f) > 0.0001f) throw new AssertionError("caption rotate");
  System.out.println("Caption math checks passed");
 }
}
