package com.photonotes;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.RectF;
import android.view.MotionEvent;
import android.view.ScaleGestureDetector;
import android.view.View;
import java.util.ArrayList;

/** Page preview that also hosts ink drawing and movable captions. */
final class PageCanvas extends View {
 interface Listener {
  void onInkChanged();
  void onCaptionMoved();
 }

 static final int MODE_VIEW = 0, MODE_INK = 1, MODE_TEXT = 2;

 private Bitmap page;
 private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG | Paint.FILTER_BITMAP_FLAG);
 private final RectF image = new RectF();
 private final ArrayList<InkCodec.Stroke> strokes = new ArrayList<>();
 private InkCodec.Stroke current;
 private int mode = MODE_VIEW;
 private int inkColor = 0xFFE53935;
 private float inkWidth = 0.012f;
 private String caption = "";
 private float captionX = CaptionMath.DEFAULT_X, captionY = CaptionMath.DEFAULT_Y, captionSize = CaptionMath.DEFAULT_SIZE;
 private int captionColor = CaptionMath.DEFAULT_COLOR;
 private boolean draggingCaption;
 private Listener listener;
 private final ScaleGestureDetector scaler;

 PageCanvas(Context context) {
  super(context);
  scaler = new ScaleGestureDetector(context, new ScaleGestureDetector.SimpleOnScaleGestureListener() {
   @Override public boolean onScale(ScaleGestureDetector detector) {
    if (mode != MODE_TEXT) return false;
    captionSize = CaptionMath.clampSize(captionSize * detector.getScaleFactor());
    invalidate();
    if (listener != null) listener.onCaptionMoved();
    return true;
   }
  });
 }

 void setListener(Listener listener) { this.listener = listener; }

 void setPage(Bitmap bitmap) { page = bitmap; requestLayout(); invalidate(); }

 void setMode(int mode) { this.mode = mode; invalidate(); }

 void setInkStyle(int color, float width) { inkColor = color; inkWidth = width; }

 void setStrokes(ArrayList<InkCodec.Stroke> next) {
  strokes.clear();
  if (next != null) for (InkCodec.Stroke s : next) strokes.add(s.copy());
  invalidate();
 }

 ArrayList<InkCodec.Stroke> strokes() {
  ArrayList<InkCodec.Stroke> copy = new ArrayList<>();
  for (InkCodec.Stroke s : strokes) copy.add(s.copy());
  return copy;
 }

 void undo() { if (!strokes.isEmpty()) { strokes.remove(strokes.size() - 1); invalidate(); if (listener != null) listener.onInkChanged(); } }

 void clearInk() { strokes.clear(); invalidate(); if (listener != null) listener.onInkChanged(); }

 void setCaption(String text, float x, float y, float size, int color) {
  caption = text == null ? "" : text;
  captionX = CaptionMath.clampX(x); captionY = CaptionMath.clampY(y);
  captionSize = CaptionMath.clampSize(size); captionColor = color;
  invalidate();
 }

 String caption() { return caption; }
 float captionX() { return captionX; }
 float captionY() { return captionY; }
 float captionSize() { return captionSize; }
 int captionColor() { return captionColor; }

 void setCaptionSize(float size) { captionSize = CaptionMath.clampSize(size); invalidate(); }
 void setCaptionColor(int color) { captionColor = color; invalidate(); }
 void setCaptionText(String text) { caption = text == null ? "" : text; invalidate(); }

 @Override protected void onSizeChanged(int w, int h, int ow, int oh) { layoutImage(); }

 private void layoutImage() {
  if (page == null || getWidth() == 0 || getHeight() == 0) return;
  float s = Math.min((getWidth() - 24f) / page.getWidth(), (getHeight() - 24f) / page.getHeight());
  float bw = page.getWidth() * s, bh = page.getHeight() * s;
  image.set((getWidth() - bw) / 2f, (getHeight() - bh) / 2f, (getWidth() + bw) / 2f, (getHeight() + bh) / 2f);
 }

 @Override protected void onDraw(Canvas c) {
  c.drawColor(Color.BLACK);
  if (page == null) return;
  if (image.isEmpty()) layoutImage();
  c.drawBitmap(page, null, image, paint);
  drawLiveInk(c);
  drawLiveCaption(c);
 }

 private void drawLiveInk(Canvas c) {
  Paint stroke = new Paint(Paint.ANTI_ALIAS_FLAG);
  stroke.setStyle(Paint.Style.STROKE);
  stroke.setStrokeCap(Paint.Cap.ROUND);
  stroke.setStrokeJoin(Paint.Join.ROUND);
  float min = Math.min(image.width(), image.height());
  ArrayList<InkCodec.Stroke> all = new ArrayList<>(strokes);
  if (current != null) all.add(current);
  for (InkCodec.Stroke s : all) {
   if (s.points.size() < 4) continue;
   stroke.setColor(s.color);
   stroke.setStrokeWidth(Math.max(2f, s.width * min));
   android.graphics.Path path = new android.graphics.Path();
   path.moveTo(image.left + s.points.get(0) * image.width(), image.top + s.points.get(1) * image.height());
   for (int i = 2; i + 1 < s.points.size(); i += 2) path.lineTo(image.left + s.points.get(i) * image.width(), image.top + s.points.get(i + 1) * image.height());
   c.drawPath(path, stroke);
  }
 }

 private void drawLiveCaption(Canvas c) {
  if (caption == null || caption.trim().isEmpty()) return;
  Paint text = new Paint(Paint.ANTI_ALIAS_FLAG);
  text.setColor(captionColor);
  text.setTextAlign(Paint.Align.CENTER);
  text.setTypeface(android.graphics.Typeface.create("sans-serif-medium", 0));
  text.setTextSize(Math.max(12f, captionSize * image.width()));
  text.setShadowLayer(Math.max(2f, text.getTextSize() / 8f), 0, 1, 0x88000000);
  float x = image.left + captionX * image.width();
  float y = image.top + captionY * image.height() - (text.ascent() + text.descent()) / 2f;
  String[] lines = caption.split("\n");
  float line = text.getTextSize() * 1.2f;
  float start = y - (lines.length - 1) * line / 2f;
  for (int i = 0; i < lines.length; i++) c.drawText(lines[i], x, start + i * line, text);
  if (mode == MODE_TEXT) {
   paint.setStyle(Paint.Style.STROKE);
   paint.setStrokeWidth(2);
   paint.setColor(0xAAFFFFFF);
   float boxW = Math.min(image.width() * 0.9f, Math.max(80, text.measureText(caption) + 24));
   float boxH = line * lines.length + 16;
   c.drawRoundRect(new RectF(x - boxW / 2f, image.top + captionY * image.height() - boxH / 2f, x + boxW / 2f, image.top + captionY * image.height() + boxH / 2f), 10, 10, paint);
   paint.setStyle(Paint.Style.FILL);
  }
 }

 @Override public boolean onTouchEvent(MotionEvent e) {
  scaler.onTouchEvent(e);
  if (page == null || image.isEmpty()) return true;
  float nx = (e.getX() - image.left) / image.width();
  float ny = (e.getY() - image.top) / image.height();
  if (mode == MODE_INK) {
   if (e.getAction() == MotionEvent.ACTION_DOWN) {
    current = new InkCodec.Stroke(inkColor, inkWidth);
    current.points.add(QuadMath.clamp(nx)); current.points.add(QuadMath.clamp(ny));
    return true;
   }
   if (e.getAction() == MotionEvent.ACTION_MOVE && current != null) {
    current.points.add(QuadMath.clamp(nx)); current.points.add(QuadMath.clamp(ny));
    invalidate();
    return true;
   }
   if ((e.getAction() == MotionEvent.ACTION_UP || e.getAction() == MotionEvent.ACTION_CANCEL) && current != null) {
    if (current.points.size() >= 4) strokes.add(current);
    current = null;
    invalidate();
    if (listener != null) listener.onInkChanged();
    performClick();
    return true;
   }
  } else if (mode == MODE_TEXT) {
   if (e.getPointerCount() > 1) return true;
   if (e.getAction() == MotionEvent.ACTION_DOWN) { draggingCaption = true; return true; }
   if (e.getAction() == MotionEvent.ACTION_MOVE && draggingCaption) {
    captionX = CaptionMath.clampX(nx); captionY = CaptionMath.clampY(ny);
    invalidate();
    return true;
   }
   if (e.getAction() == MotionEvent.ACTION_UP || e.getAction() == MotionEvent.ACTION_CANCEL) {
    draggingCaption = false;
    if (listener != null) listener.onCaptionMoved();
    performClick();
    return true;
   }
  }
  return true;
 }

 @Override public boolean performClick() { super.performClick(); return true; }
}
