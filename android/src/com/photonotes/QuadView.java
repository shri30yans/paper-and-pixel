package com.photonotes;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RectF;
import android.view.MotionEvent;
import android.view.View;

/** Perspective border editor with corner circles and edge midpoint pills. */
final class QuadView extends View {
 private final Bitmap bitmap;
 private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
 private final RectF image = new RectF();
 private final float[] points;
 private int selected = -1;

 QuadView(Context c, Bitmap b, float[] corners) {
  super(c);
  bitmap = b;
  points = corners.clone();
  setContentDescription("Drag corners and edge handles to adjust the page border");
 }

 @Override protected void onSizeChanged(int w, int h, int ow, int oh) {
  float s = Math.min((w - 48f) / bitmap.getWidth(), (h - 48f) / bitmap.getHeight());
  float bw = bitmap.getWidth() * s, bh = bitmap.getHeight() * s;
  image.set((w - bw) / 2, (h - bh) / 2, (w + bw) / 2, (h + bh) / 2);
 }

 @Override protected void onDraw(Canvas c) {
  c.drawColor(Color.BLACK);
  paint.setStyle(Paint.Style.FILL);
  paint.setColor(Color.WHITE);
  c.drawBitmap(bitmap, null, image, paint);
  Path path = path();
  paint.setColor(0x330A84FF);
  c.drawPath(path, paint);
  paint.setStyle(Paint.Style.STROKE);
  paint.setStrokeWidth(4);
  paint.setColor(Color.WHITE);
  c.drawPath(path, paint);
  paint.setStyle(Paint.Style.FILL);
  for (int i = 0; i < 4; i++) {
   float[] p = viewPoint(i);
   c.drawCircle(p[0], p[1], 16, paint);
  }
  paint.setColor(Color.WHITE);
  for (int i = 4; i < 8; i++) drawPill(c, i);
 }

 private void drawPill(Canvas c, int handle) {
  int edge = handle - 4;
  float[] a = viewPoint(edge), b = viewPoint((edge + 1) % 4);
  float mx = (a[0] + b[0]) / 2f, my = (a[1] + b[1]) / 2f;
  float dx = b[0] - a[0], dy = b[1] - a[1];
  float len = (float) Math.hypot(dx, dy);
  float ux = len == 0 ? 1 : dx / len, uy = len == 0 ? 0 : dy / len;
  paint.setStrokeWidth(10);
  paint.setStyle(Paint.Style.STROKE);
  paint.setStrokeCap(Paint.Cap.ROUND);
  c.drawLine(mx - ux * 16, my - uy * 16, mx + ux * 16, my + uy * 16, paint);
  paint.setStyle(Paint.Style.FILL);
 }

 private Path path() {
  Path path = new Path();
  for (int i = 0; i < 4; i++) {
   float[] p = viewPoint(i);
   if (i == 0) path.moveTo(p[0], p[1]); else path.lineTo(p[0], p[1]);
  }
  path.close();
  return path;
 }

 private float[] viewPoint(int corner) {
  return new float[]{image.left + points[corner * 2] * image.width(), image.top + points[corner * 2 + 1] * image.height()};
 }

 private float[] viewHandle(int handle) {
  float[] n = QuadMath.handlePoint(points, handle);
  return new float[]{image.left + n[0] * image.width(), image.top + n[1] * image.height()};
 }

 @Override public boolean onTouchEvent(MotionEvent e) {
  if (e.getAction() == MotionEvent.ACTION_DOWN) {
   float best = Float.MAX_VALUE;
   selected = -1;
   for (int i = 0; i < 8; i++) {
    float[] p = viewHandle(i);
    float dx = e.getX() - p[0], dy = e.getY() - p[1];
    float d = dx * dx + dy * dy;
    float limit = i < 4 ? 56 * 56 : 48 * 48;
    if (d < best && d <= limit * 2) { best = d; selected = i; }
   }
   return true;
  }
  if (e.getAction() == MotionEvent.ACTION_MOVE && selected >= 0) {
   float x = (e.getX() - image.left) / image.width();
   float y = (e.getY() - image.top) / image.height();
   QuadMath.moveHandle(points, selected, x, y);
   invalidate();
   return true;
  }
  if (e.getAction() == MotionEvent.ACTION_UP || e.getAction() == MotionEvent.ACTION_CANCEL) {
   selected = -1;
   performClick();
   return true;
  }
  return true;
 }

 @Override public boolean performClick() { super.performClick(); return true; }

 float[] selection() { return points.clone(); }

 void setSelection(float[] next) { System.arraycopy(next, 0, points, 0, 8); invalidate(); }
}
