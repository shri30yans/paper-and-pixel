package com.photonotes;
public class EyedropperMathTest {
 public static void main(String[] args) {
  int[] pixels = {
   0xFFFF0000, 0xFF00FF00, 0xFF0000FF,
   0xFFFFFF00, 0xFF00FFFF, 0xFFFF00FF
  };
  if (EyedropperMath.sample(pixels, 3, 2, 0f, 0f) != 0xFFFF0000) throw new AssertionError("top left");
  if (EyedropperMath.sample(pixels, 3, 2, 1f, 0f) != 0xFF0000FF) throw new AssertionError("top right");
  if (EyedropperMath.sample(pixels, 3, 2, 0.5f, 1f) != 0xFF00FFFF) throw new AssertionError("bottom mid");
  if (EyedropperMath.sample(pixels, 3, 2, -0.4f, 2f) != 0xFFFFFF00) throw new AssertionError("clamp");
  if (EyedropperMath.clampIndex(0.49f, 3) != 1) throw new AssertionError("mid index");
  if (EyedropperMath.sampleArgb(0x00112233) != 0xFF112233) throw new AssertionError("opaque");
  System.out.println("Eyedropper math checks passed");
 }
}
