package com.photonotes;
public class ColorMathTest {
 public static void main(String[] args) {
  int red = ColorMath.hsv(0, 1, 1);
  if ((red & 0x00FFFFFF) != 0x00FF0000) throw new AssertionError("hsv red " + Integer.toHexString(red));
  int white = ColorMath.gridColor(0, 0);
  if ((white & 0x00FFFFFF) != 0x00FFFFFF) throw new AssertionError("grid white");
  int black = ColorMath.gridColor(11, 0);
  if ((black & 0x00FFFFFF) != 0) throw new AssertionError("grid black");
  if (ColorMath.ROWS != 10) throw new AssertionError("grid rows");
  int cyan = ColorMath.gridColor(0, 5);
  if (((cyan >> 8) & 0xFF) < 140 || (cyan & 0xFF) < 140) throw new AssertionError("grid cyan");
  int pastel = ColorMath.gridColor(5, 9);
  if (((pastel >> 16) & 0xFF) < 180) throw new AssertionError("bottom pastel");
  int deep = ColorMath.gridColor(5, 1);
  if (((deep >> 16) & 0xFF) > 180) throw new AssertionError("top shade");
  float[] hsv = ColorMath.rgbToHsv(0xFF00FF00);
  if (Math.abs(hsv[0] - 120f) > 1f) throw new AssertionError("green hue " + hsv[0]);
  if (ColorMath.ringColor(0.5f, 0.5f) != 0) throw new AssertionError("ring hole");
  if (ColorMath.ringColor(0.98f, 0.5f) == 0) throw new AssertionError("ring edge");
  if (ColorMath.opacityPercent(0x66FF0000) != 40) throw new AssertionError("opacity percent");
  if (ColorMath.withAlpha(0xFF112233, 102) != 0x66112233) throw new AssertionError("with alpha");
  System.out.println("Color math checks passed");
 }
}
