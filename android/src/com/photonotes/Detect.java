package com.photonotes;

import android.graphics.Bitmap;

final class Detect {
 static float[] fromBitmap(Bitmap source) {
  if (source == null) return null;
  int max = Math.max(source.getWidth(), source.getHeight());
  int w = Math.max(8, source.getWidth() * 320 / max);
  int h = Math.max(8, source.getHeight() * 320 / max);
  Bitmap sample = (w == source.getWidth() && h == source.getHeight()) ? source : Bitmap.createScaledBitmap(source, w, h, true);
  int[] pixels = new int[w * h];
  sample.getPixels(pixels, 0, w, 0, 0, w, h);
  if (sample != source) sample.recycle();
  return PaperDetector.detect(pixels, w, h);
 }
}
