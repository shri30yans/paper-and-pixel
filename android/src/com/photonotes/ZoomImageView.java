package com.photonotes;

import android.animation.ValueAnimator;
import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Matrix;
import android.graphics.Paint;
import android.view.GestureDetector;
import android.view.MotionEvent;
import android.view.ScaleGestureDetector;
import android.view.VelocityTracker;
import android.view.View;

/** Pinch, pan, double-tap zoom, and edge-aware page swipes for PDF preview. */
final class ZoomImageView extends View {
 interface PageSwipeListener { void onPageSwipe(int delta); }

 private Bitmap bitmap;
 private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG | Paint.FILTER_BITMAP_FLAG);
 private final Matrix matrix = new Matrix();
 private final float[] values = new float[9];
 private float minScale = 1f, scale = 1f;
 private final ScaleGestureDetector scaler;
 private final GestureDetector gestures;
 private float lastX, lastY, downX, swipeDx;
 private boolean panning, swiping, moved;
 private VelocityTracker velocity;
 private PageSwipeListener listener;
 private ValueAnimator settle;

 ZoomImageView(Context context) {
  super(context);
  scaler = new ScaleGestureDetector(context, new ScaleGestureDetector.SimpleOnScaleGestureListener() {
   @Override public boolean onScale(ScaleGestureDetector detector) {
    float next = Math.max(minScale, Math.min(minScale * 6f, scale * detector.getScaleFactor()));
    float factor = scale == 0 ? 1f : next / scale;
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

 void setPageSwipeListener(PageSwipeListener listener) { this.listener = listener; }

 void setImageBitmap(Bitmap bitmap) {
  this.bitmap = bitmap;
  swipeDx = 0;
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
  swipeDx = 0;
  invalidate();
 }

 @Override protected void onSizeChanged(int w, int h, int ow, int oh) { fit(); }

 @Override protected void onDraw(Canvas c) {
  c.drawColor(0xFF000000);
  if (bitmap == null) return;
  c.save();
  c.translate(swipeDx, 0);
  c.drawBitmap(bitmap, matrix, paint);
  c.restore();
 }

 @Override public boolean onTouchEvent(MotionEvent e) {
  gestures.onTouchEvent(e);
  scaler.onTouchEvent(e);
  if (e.getPointerCount() > 1) {
   swiping = false;
   panning = false;
   return true;
  }
  if (velocity == null) velocity = VelocityTracker.obtain();
  velocity.addMovement(e);
  if (e.getAction() == MotionEvent.ACTION_DOWN) {
   if (settle != null) settle.cancel();
   lastX = downX = e.getX();
   lastY = e.getY();
   swipeDx = 0;
   moved = false;
   swiping = false;
   panning = scale > minScale * 1.02f;
   return true;
  }
  if (e.getAction() == MotionEvent.ACTION_MOVE) {
   float dx = e.getX() - lastX, dy = e.getY() - lastY;
   if (Math.hypot(e.getX() - downX, e.getY() - lastY) > 8 || Math.abs(e.getX() - downX) > 8) moved = true;
   if (!swiping && PageSwipe.startsPageSwipe(scale > minScale * 1.02f, atLeftEdge(), atRightEdge(), e.getX() - downX) && Math.abs(e.getX() - downX) > Math.abs(e.getY() - lastY)) {
    swiping = true;
    panning = false;
   }
   if (swiping) {
    swipeDx += dx;
    invalidate();
   } else if (panning) {
    matrix.postTranslate(dx, dy);
    constrain();
    invalidate();
   }
   lastX = e.getX();
   lastY = e.getY();
   return true;
  }
  if (e.getAction() == MotionEvent.ACTION_UP || e.getAction() == MotionEvent.ACTION_CANCEL) {
   velocity.computeCurrentVelocity(1000);
   float vx = velocity.getXVelocity();
   velocity.recycle();
   velocity = null;
   if (swiping) finishSwipe(vx);
   swiping = false;
   panning = false;
   if (!moved) performClick();
   return true;
  }
  return true;
 }

 private void finishSwipe(float velocityX) {
  float threshold = Math.max(80f, getWidth() * 0.18f);
  int delta = PageSwipe.pageDelta(swipeDx, velocityX, threshold, 900f);
  float target = delta == 0 ? 0 : (delta > 0 ? -getWidth() : getWidth());
  float start = swipeDx;
  settle = ValueAnimator.ofFloat(start, target);
  settle.setDuration(delta == 0 ? 160 : 180);
  settle.addUpdateListener(a -> { swipeDx = (Float) a.getAnimatedValue(); invalidate(); });
  settle.addListener(new android.animation.AnimatorListenerAdapter() {
   @Override public void onAnimationEnd(android.animation.Animator animation) {
    swipeDx = 0;
    if (delta != 0 && listener != null) listener.onPageSwipe(delta);
    else invalidate();
   }
  });
  settle.start();
 }

 private boolean atLeftEdge() {
  if (bitmap == null) return true;
  matrix.getValues(values);
  return values[Matrix.MTRANS_X] >= -1f;
 }

 private boolean atRightEdge() {
  if (bitmap == null) return true;
  matrix.getValues(values);
  float scaledW = bitmap.getWidth() * values[Matrix.MSCALE_X];
  return values[Matrix.MTRANS_X] + scaledW <= getWidth() + 1f;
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

 @Override protected void onDetachedFromWindow() {
  if (settle != null) settle.cancel();
  if (velocity != null) { velocity.recycle(); velocity = null; }
  super.onDetachedFromWindow();
 }
}
