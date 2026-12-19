package com.photonotes;

/** Geometry helpers for document quads, including edge midpoint handles. */
final class QuadMath {
 static final int CORNERS = 4;
 static final int HANDLES = 8;

 static float[] copy(float[] quad) { return quad.clone(); }

 static float[] midpoints(float[] q) {
  float[] m = new float[8];
  for (int i = 0; i < 4; i++) {
   int n = (i + 1) % 4;
   m[i * 2] = (q[i * 2] + q[n * 2]) / 2f;
   m[i * 2 + 1] = (q[i * 2 + 1] + q[n * 2 + 1]) / 2f;
  }
  return m;
 }

 static float[] handlePoint(float[] q, int handle) {
  if (handle < 4) return new float[]{q[handle * 2], q[handle * 2 + 1]};
  float[] m = midpoints(q);
  int edge = handle - 4;
  return new float[]{m[edge * 2], m[edge * 2 + 1]};
 }

 static void moveHandle(float[] q, int handle, float x, float y) {
  x = clamp(x); y = clamp(y);
  if (handle < 4) {
   q[handle * 2] = x;
   q[handle * 2 + 1] = y;
   return;
  }
  int edge = handle - 4;
  int a = edge, b = (edge + 1) % 4;
  float mx = (q[a * 2] + q[b * 2]) / 2f, my = (q[a * 2 + 1] + q[b * 2 + 1]) / 2f;
  float dx = x - mx, dy = y - my;
  q[a * 2] = clamp(q[a * 2] + dx);
  q[a * 2 + 1] = clamp(q[a * 2 + 1] + dy);
  q[b * 2] = clamp(q[b * 2] + dx);
  q[b * 2 + 1] = clamp(q[b * 2 + 1] + dy);
 }

 static boolean convex(float[] p) {
  if (p == null || p.length != 8) return false;
  float sign = 0;
  for (int i = 0; i < 4; i++) {
   int a = i, b = (i + 1) % 4, c = (i + 2) % 4;
   float cross = (p[b * 2] - p[a * 2]) * (p[c * 2 + 1] - p[b * 2 + 1]) - (p[b * 2 + 1] - p[a * 2 + 1]) * (p[c * 2] - p[b * 2]);
   if (Math.abs(cross) < .0001f) return false;
   if (i == 0) sign = cross;
   else if (cross * sign <= 0) return false;
  }
  return sign > 0;
 }

 static float[] inset(float amount) {
  return new float[]{amount, amount, 1f - amount, amount, 1f - amount, 1f - amount, amount, 1f - amount};
 }

 static float[] rotate(float[] q, int degrees) {
  float[] out = new float[8];
  for (int i = 0; i < 4; i++) {
   float[] p = InkCodec.rotatePoint(q[i * 2], q[i * 2 + 1], degrees);
   out[i * 2] = p[0];
   out[i * 2 + 1] = p[1];
  }
  return order(out);
 }

 static float[] order(float[] q) {
  int tl = 0, tr = 0, br = 0, bl = 0;
  float minSum = Float.MAX_VALUE, maxSum = -Float.MAX_VALUE, minDiff = Float.MAX_VALUE, maxDiff = -Float.MAX_VALUE;
  for (int i = 0; i < 4; i++) {
   float s = q[i * 2] + q[i * 2 + 1], d = q[i * 2] - q[i * 2 + 1];
   if (s < minSum) { minSum = s; tl = i; }
   if (s > maxSum) { maxSum = s; br = i; }
   if (d > maxDiff) { maxDiff = d; tr = i; }
   if (d < minDiff) { minDiff = d; bl = i; }
  }
  return new float[]{q[tl * 2], q[tl * 2 + 1], q[tr * 2], q[tr * 2 + 1], q[br * 2], q[br * 2 + 1], q[bl * 2], q[bl * 2 + 1]};
 }

 static float clamp(float v) { return Math.max(0f, Math.min(1f, v)); }
}
