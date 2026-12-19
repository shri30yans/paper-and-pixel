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
  if (ColorMath.ringPick(0.02f, 0.02f, 0xFFFF0000) != 0) throw new AssertionError("ring outside");
  if (ColorMath.ringColor(0.98f, 0.5f) == 0) throw new AssertionError("ring edge");
  int huePick = ColorMath.ringPick(0.98f, 0.5f, 0xFFFF0000);
  float[] hueHsv = ColorMath.rgbToHsv(huePick);
  if (hueHsv[0] < 300f && hueHsv[0] > 20f) throw new AssertionError("ring hue " + hueHsv[0]);
  int shade = ColorMath.ringPick(0.5f, 0.72f, 0xFF00FF00);
  float[] shadeHsv = ColorMath.rgbToHsv(shade);
  if (Math.abs(shadeHsv[0] - 120f) > 8f) throw new AssertionError("shade keeps hue " + shadeHsv[0]);
  if (shadeHsv[2] > 0.55f) throw new AssertionError("inner shade value " + shadeHsv[2]);
  int sat = ColorMath.ringPick(0.28f, 0.5f, 0xFF0000FF);
  float[] satHsv = ColorMath.rgbToHsv(sat);
  if (satHsv[1] > 0.35f) throw new AssertionError("inner saturation " + satHsv[1]);
  if (ColorMath.opacityPercent(0x66FF0000) != 40) throw new AssertionError("opacity percent");
  if (ColorMath.withAlpha(0xFF112233, 102) != 0x66112233) throw new AssertionError("with alpha");
  System.out.println("Color math checks passed");
 }
}
