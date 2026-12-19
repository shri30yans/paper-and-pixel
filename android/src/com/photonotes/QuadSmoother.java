package com.photonotes;

/** Exponential smoothing and miss hysteresis for the live camera border. */
final class QuadSmoother {
 private float[] current;
 private int misses;
 private final float alpha;
 private final int hideAfter;

 QuadSmoother() { this(0.35f, 4); }
 QuadSmoother(float alpha, int hideAfter) { this.alpha = alpha; this.hideAfter = hideAfter; }

 float[] update(float[] detected) {
  if (detected == null || detected.length != 8) {
   misses++;
   if (misses >= hideAfter) current = null;
   return current == null ? null : current.clone();
  }
  misses = 0;
  if (current == null) current = detected.clone();
  else for (int i = 0; i < 8; i++) current[i] = current[i] + (detected[i] - current[i]) * alpha;
  return current.clone();
 }

 void reset() { current = null; misses = 0; }
}
