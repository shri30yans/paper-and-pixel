package com.photonotes;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Matrix;
import android.graphics.Paint;
import android.view.GestureDetector;
import android.view.MotionEvent;
import android.view.ScaleGestureDetector;
import android.view.View;

/** Pinch, pan, and double-tap zoom for PDF preview pages. */
final class ZoomImageView extends View {
 private Bitmap bitmap;
 private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG | Paint.FILTER_BITMAP_FLAG);
 private final Matrix matrix = new Matrix();
 private final float[] values = new float[9];
 private float minScale = 1f, scale = 1f;
 private final ScaleGestureDetector scaler;
 private final GestureDetector gestures;
 private float lastX, lastY;
 private boolean panning;

 ZoomImageView(Context context) {
  super(context);
  scaler = new ScaleGestureDetector(context, new ScaleGestureDetector.SimpleOnScaleGestureListener() {
   @Override public boolean onScale(ScaleGestureDetector detector) {
    float next = Math.max(minScale, Math.min(minScale * 6f, scale * detector.getScaleFactor()));
    float factor = next / scale;
    matrix.postScale(factor, factor, detector.getFocusX(), detector.getFocusY());
    scale = next;
    constrain();
    invalidate();
    return true;
   }
  });
  gestures = new GestureDetector(context, new GestureDetector.SimpleOnGestureListener() {
   @Override public boolean onDoubleTap(MotionEvent e) {
    if (scale > minScale * 1.2f) fit();
    else {
     matrix.postScale(2.5f, 2.5f, e.getX(), e.getY());
     scale = minScale * 2.5f;
     constrain();
     invalidate();
    }
    return true;
   }
  });
 }

 void setImageBitmap(Bitmap bitmap) {
  this.bitmap = bitmap;
  post(this::fit);
 }

 private void fit() {
  if (bitmap == null || getWidth() == 0 || getHeight() == 0) return;
  matrix.reset();
  float s = Math.min((float) getWidth() / bitmap.getWidth(), (float) getHeight() / bitmap.getHeight());
  minScale = scale = s;
  float dx = (getWidth() - bitmap.getWidth() * s) / 2f;
  float dy = (getHeight() - bitmap.getHeight() * s) / 2f;
  matrix.postScale(s, s);
  matrix.postTranslate(dx, dy);
  invalidate();
 }

 @Override protected void onSizeChanged(int w, int h, int ow, int oh) { fit(); }

 @Override protected void onDraw(Canvas c) {
  c.drawColor(0xFF000000);
  if (bitmap != null) c.drawBitmap(bitmap, matrix, paint);
 }

 @Override public boolean onTouchEvent(MotionEvent e) {
  gestures.onTouchEvent(e);
  scaler.onTouchEvent(e);
  if (e.getPointerCount() == 1) {
   if (e.getAction() == MotionEvent.ACTION_DOWN) { lastX = e.getX(); lastY = e.getY(); panning = scale > minScale * 1.02f; }
   else if (e.getAction() == MotionEvent.ACTION_MOVE && panning) {
    matrix.postTranslate(e.getX() - lastX, e.getY() - lastY);
    lastX = e.getX(); lastY = e.getY();
    constrain();
    invalidate();
   } else if (e.getAction() == MotionEvent.ACTION_UP) { panning = false; performClick(); }
  }
  return true;
 }

 private void constrain() {
  if (bitmap == null) return;
  matrix.getValues(values);
  float scaledW = bitmap.getWidth() * values[Matrix.MSCALE_X];
  float scaledH = bitmap.getHeight() * values[Matrix.MSCALE_Y];
  float tx = values[Matrix.MTRANS_X], ty = values[Matrix.MTRANS_Y];
  float dx = 0, dy = 0;
  if (scaledW <= getWidth()) dx = (getWidth() - scaledW) / 2f - tx;
  else if (tx > 0) dx = -tx;
  else if (tx + scaledW < getWidth()) dx = getWidth() - scaledW - tx;
  if (scaledH <= getHeight()) dy = (getHeight() - scaledH) / 2f - ty;
  else if (ty > 0) dy = -ty;
  else if (ty + scaledH < getHeight()) dy = getHeight() - scaledH - ty;
  matrix.postTranslate(dx, dy);
 }

 @Override public boolean performClick() { super.performClick(); return true; }
}
