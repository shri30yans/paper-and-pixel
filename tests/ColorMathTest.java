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
  float outer = 90f;
  float inner = ColorMath.ringInnerRadius(outer);
  float half = ColorMath.inscribedHalfSide(inner, 8f);
  float corner = ColorMath.ringCornerDistance(half);
  if (!(corner < inner)) throw new AssertionError("square corner overlaps ring " + corner + " >= " + inner);
  if (Math.abs(corner - (inner - 8f)) > 0.05f) throw new AssertionError("inscribed gap " + corner);
  if (!ColorMath.inInscribedSquare(half, half, half)) throw new AssertionError("square corner hit");
  if (ColorMath.inInscribedSquare(half + 1f, 0f, half)) throw new AssertionError("outside square");
  if (!ColorMath.onHueRing(ColorMath.ringMidRadius(outer), inner, outer)) throw new AssertionError("ring hit");
  int shade = ColorMath.squareColor(0f, half * 0.7f, half, 120f);
  float[] shadeHsv = ColorMath.rgbToHsv(shade);
  if (Math.abs(shadeHsv[0] - 120f) > 8f) throw new AssertionError("shade keeps hue " + shadeHsv[0]);
  if (shadeHsv[2] > 0.55f) throw new AssertionError("inner shade value " + shadeHsv[2]);
  int sat = ColorMath.squareColor(-half, 0f, half, 240f);
  float[] satHsv = ColorMath.rgbToHsv(sat);
  if (satHsv[1] > 0.08f) throw new AssertionError("inner saturation " + satHsv[1]);
  float[] thumb = ColorMath.hueThumbOffset(0f, ColorMath.ringMidRadius(outer));
  if (Math.abs(thumb[0] - ColorMath.ringMidRadius(outer)) > 0.05f || Math.abs(thumb[1]) > 0.05f) throw new AssertionError("hue thumb");
  if (ColorMath.opacityPercent(0x66FF0000) != 40) throw new AssertionError("opacity percent");
  if (ColorMath.withAlpha(0xFF112233, 102) != 0x66112233) throw new AssertionError("with alpha");
  System.out.println("Color math checks passed");
 }
}
