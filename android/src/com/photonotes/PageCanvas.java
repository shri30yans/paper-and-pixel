package com.photonotes;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RectF;
import android.view.GestureDetector;
import android.view.MotionEvent;
import android.view.ScaleGestureDetector;
import android.view.View;
import java.util.ArrayList;
import java.util.HashMap;

/** Page preview with zoom, ink, captions, callouts, and signature stamps. */
final class PageCanvas extends View {
 interface Listener {
  void onInkChanged();
  void onCaptionMoved();
  void onMarksChanged();
  void onStampsChanged();
  void onColorSampled(int color);
 }

 static final int MODE_VIEW = 0, MODE_INK = 1, MODE_TEXT = 2, MODE_MARK = 3, MODE_STAMP = 4, MODE_EYEDROPPER = 5;

 private Bitmap page, sampleCache;
 private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG | Paint.FILTER_BITMAP_FLAG);
 private final InkHistory history = new InkHistory();
 private boolean sampling, eraseGesture, eraseChanged;
 private float sampleX, sampleY;
 private int sampledColor = 0xFFE53935;
 private final RectF image = new RectF();
 private final ArrayList<InkCodec.Stroke> strokes = new ArrayList<>();
 private final ArrayList<MarkCodec.Mark> marks = new ArrayList<>();
 private final ArrayList<StampCodec.Stamp> stamps = new ArrayList<>();
 private InkCodec.Stroke current;
 private MarkCodec.Mark drafting;
 private int mode = MODE_VIEW;
 private int inkColor = 0xFFE53935;
 private float inkWidth = 0.012f;
 private String inkStyle = InkCodec.PEN;
 private boolean eraser;
 private String markType = "arrow";
 private String caption = "";
 private float captionX = CaptionMath.DEFAULT_X, captionY = CaptionMath.DEFAULT_Y, captionSize = CaptionMath.DEFAULT_SIZE;
 private int captionColor = CaptionMath.DEFAULT_COLOR;
 private boolean draggingCaption, draggingStamp, panning;
 private int selectedStamp = -1;
 private Listener listener;
 private Context context;
 private float zoom = 1f, panX, panY, lastX, lastY, downX, downY;
 private final ScaleGestureDetector scaler;
 private final GestureDetector gestures;
 private final HashMap<String, Bitmap> stampCache = new HashMap<>();

 PageCanvas(Context context) {
  super(context);
  this.context = context;
  scaler = new ScaleGestureDetector(context, new ScaleGestureDetector.SimpleOnScaleGestureListener() {
   @Override public boolean onScale(ScaleGestureDetector detector) {
    if (mode == MODE_TEXT && detector.getCurrentSpan() > 0 && selectedForCaptionPinch()) {
     captionSize = CaptionMath.clampSize(captionSize * detector.getScaleFactor());
     invalidate();
     if (listener != null) listener.onCaptionMoved();
     return true;
    }
    zoom = Math.max(1f, Math.min(6f, zoom * detector.getScaleFactor()));
    invalidate();
    return true;
   }
  });
  gestures = new GestureDetector(context, new GestureDetector.SimpleOnGestureListener() {
   @Override public boolean onDoubleTap(MotionEvent e) {
    zoom = zoom > 1.2f ? 1f : 2.5f;
    if (zoom == 1f) { panX = panY = 0; }
    invalidate();
    return true;
   }
  });
 }

 private boolean selectedForCaptionPinch() { return mode == MODE_TEXT && zoom <= 1.05f; }

 void setListener(Listener listener) { this.listener = listener; }
 void setPage(Bitmap bitmap) {
  Bitmaps.replace(page, bitmap);
  page = bitmap;
  rebuildSample();
  requestLayout();
  invalidate();
 }
 void setMode(int mode) { this.mode = mode; invalidate(); }
 void setInkStyle(int color, float width) { setInkStyle(color, width, inkStyle); }
 void setInkStyle(int color, float width, String style) { inkColor = color; inkWidth = width; inkStyle = InkCodec.normalizeStyle(style); eraser = false; }
 void setEraser(boolean on) { eraser = on; }
 void setMarkType(String type) { markType = type; }

 void setStrokes(ArrayList<InkCodec.Stroke> next) {
  strokes.clear();
  history.clear();
  if (next != null) for (InkCodec.Stroke s : next) strokes.add(s.copy());
  rebuildSample();
  invalidate();
 }
 ArrayList<InkCodec.Stroke> strokes() {
  ArrayList<InkCodec.Stroke> copy = new ArrayList<>();
  for (InkCodec.Stroke s : strokes) copy.add(s.copy());
  return copy;
 }
 void undo() {
  if (mode == MODE_MARK && !marks.isEmpty()) { marks.remove(marks.size() - 1); invalidate(); if (listener != null) listener.onMarksChanged(); return; }
  ArrayList<InkCodec.Stroke> previous = history.undo();
  if (previous != null) {
   strokes.clear();
   strokes.addAll(previous);
   rebuildSample();
   invalidate();
   if (listener != null) listener.onInkChanged();
   return;
  }
  if (!strokes.isEmpty()) {
   strokes.remove(strokes.size() - 1);
   rebuildSample();
   invalidate();
   if (listener != null) listener.onInkChanged();
  }
 }
 void clearInk() { history.push(strokes); strokes.clear(); rebuildSample(); invalidate(); if (listener != null) listener.onInkChanged(); }

 void setMarks(ArrayList<MarkCodec.Mark> next) {
  marks.clear();
  if (next != null) for (MarkCodec.Mark m : next) marks.add(m.copy());
  invalidate();
 }
 ArrayList<MarkCodec.Mark> marks() {
  ArrayList<MarkCodec.Mark> copy = new ArrayList<>();
  for (MarkCodec.Mark m : marks) copy.add(m.copy());
  return copy;
 }

 void setStamps(ArrayList<StampCodec.Stamp> next) {
  stamps.clear();
  if (next != null) for (StampCodec.Stamp s : next) stamps.add(s.copy());
  invalidate();
 }
 ArrayList<StampCodec.Stamp> stamps() {
  ArrayList<StampCodec.Stamp> copy = new ArrayList<>();
  for (StampCodec.Stamp s : stamps) copy.add(s.copy());
  return copy;
 }
 void addStamp(String file, boolean date) {
  String stampDate = date ? new java.text.SimpleDateFormat("d MMM yyyy", java.util.Locale.US).format(new java.util.Date()) : "";
  stamps.add(new StampCodec.Stamp(file, 0.5f, 0.78f, 0.28f, stampDate));
  selectedStamp = stamps.size() - 1;
  invalidate();
  if (listener != null) listener.onStampsChanged();
 }
 void resizeSelectedStamp(float delta) {
  if (selectedStamp < 0 || selectedStamp >= stamps.size()) return;
  StampCodec.Stamp s = stamps.get(selectedStamp);
  s.scale = Math.max(0.08f, Math.min(0.8f, s.scale + delta));
  invalidate();
  if (listener != null) listener.onStampsChanged();
 }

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

 private float[] toView(float nx, float ny) {
  float x = image.left + nx * image.width();
  float y = image.top + ny * image.height();
  float cx = getWidth() / 2f, cy = getHeight() / 2f;
  return new float[]{(x - cx) * zoom + cx + panX, (y - cy) * zoom + cy + panY};
 }

 private float[] toNorm(float x, float y) {
  float cx = getWidth() / 2f, cy = getHeight() / 2f;
  float ix = (x - panX - cx) / zoom + cx;
  float iy = (y - panY - cy) / zoom + cy;
  return new float[]{(ix - image.left) / image.width(), (iy - image.top) / image.height()};
 }

 @Override protected void onDraw(Canvas c) {
  c.drawColor(Color.BLACK);
  if (page == null) return;
  if (image.isEmpty()) layoutImage();
  c.save();
  c.translate(panX, panY);
  c.scale(zoom, zoom, getWidth() / 2f, getHeight() / 2f);
  c.drawBitmap(page, null, image, paint);
  drawLiveInk(c);
  drawLiveMarks(c);
  drawLiveStamps(c);
  drawLiveCaption(c);
  c.restore();
  if (mode == MODE_EYEDROPPER && sampling) drawLoupe(c);
 }

 private void drawLiveInk(Canvas c) {
  float min = Math.min(image.width(), image.height());
  ArrayList<InkCodec.Stroke> all = new ArrayList<>(strokes);
  if (current != null) all.add(current);
  for (InkCodec.Stroke s : all) PageRenderer.drawStroke(c, s, image.left, image.top, image.width(), image.height(), min);
 }

 private void drawLiveMarks(Canvas c) {
  Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
  p.setStrokeWidth(Math.max(3f, Math.min(image.width(), image.height()) * 0.008f));
  ArrayList<MarkCodec.Mark> all = new ArrayList<>(marks);
  if (drafting != null) all.add(drafting);
  for (MarkCodec.Mark m : all) {
   MarkCodec.Mark view = m.copy();
   view.x1 = image.left + m.x1 * image.width(); view.y1 = image.top + m.y1 * image.height();
   view.x2 = image.left + m.x2 * image.width(); view.y2 = image.top + m.y2 * image.height();
   PageRenderer.drawMark(c, p, view, 1, 1);
  }
 }

 private void drawLiveStamps(Canvas c) {
  Paint p = new Paint(Paint.ANTI_ALIAS_FLAG | Paint.FILTER_BITMAP_FLAG);
  for (int i = 0; i < stamps.size(); i++) {
   StampCodec.Stamp s = stamps.get(i);
   Bitmap sig = stampCache.get(s.file);
   if (sig == null) {
    sig = new SignatureStore(context).load(s.file);
    if (sig != null) stampCache.put(s.file, sig);
   }
   if (sig == null) continue;
   float w = image.width() * s.scale;
   float h = w * sig.getHeight() / Math.max(1, sig.getWidth());
   float left = image.left + s.x * image.width() - w / 2f;
   float top = image.top + s.y * image.height() - h / 2f;
   c.drawBitmap(sig, null, new RectF(left, top, left + w, top + h), p);
   if (s.date != null && !s.date.isEmpty()) {
    p.setColor(0xFF222222); p.setTextAlign(Paint.Align.CENTER); p.setTextSize(Math.max(12f, h * 0.22f));
    c.drawText(s.date, image.left + s.x * image.width(), top + h + p.getTextSize(), p);
   }
   if (mode == MODE_STAMP && i == selectedStamp) {
    p.setStyle(Paint.Style.STROKE); p.setColor(0xAAFFFFFF); p.setStrokeWidth(2);
    c.drawRect(left, top, left + w, top + h, p);
    p.setStyle(Paint.Style.FILL);
   }
  }
 }

 @Override protected void onDetachedFromWindow() {
  for (Bitmap bitmap : stampCache.values()) Bitmaps.recycle(bitmap);
  stampCache.clear();
  Bitmaps.recycle(sampleCache);
  sampleCache = null;
  super.onDetachedFromWindow();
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
   paint.setStyle(Paint.Style.STROKE); paint.setStrokeWidth(2); paint.setColor(0xAAFFFFFF);
   float boxW = Math.min(image.width() * 0.9f, Math.max(80, text.measureText(caption) + 24));
   float boxH = line * lines.length + 16;
   c.drawRoundRect(new RectF(x - boxW / 2f, image.top + captionY * image.height() - boxH / 2f, x + boxW / 2f, image.top + captionY * image.height() + boxH / 2f), 10, 10, paint);
   paint.setStyle(Paint.Style.FILL);
  }
 }

 @Override public boolean onTouchEvent(MotionEvent e) {
  gestures.onTouchEvent(e);
  scaler.onTouchEvent(e);
  if (page == null || image.isEmpty()) return true;
  if (e.getPointerCount() > 1) { current = null; drafting = null; panning = false; return true; }
  float[] n = toNorm(e.getX(), e.getY());
  float nx = n[0], ny = n[1];
  if (mode == MODE_INK) return inkTouch(e, nx, ny);
  if (mode == MODE_EYEDROPPER) return eyedropperTouch(e, nx, ny);
  if (mode == MODE_TEXT) return textTouch(e, nx, ny);
  if (mode == MODE_MARK) return markTouch(e, nx, ny);
  if (mode == MODE_STAMP) return stampTouch(e, nx, ny);
  if (e.getAction() == MotionEvent.ACTION_DOWN) { lastX = e.getX(); lastY = e.getY(); downX = lastX; downY = lastY; panning = zoom > 1.05f; return true; }
  if (e.getAction() == MotionEvent.ACTION_MOVE && panning) {
   panX += e.getX() - lastX; panY += e.getY() - lastY; lastX = e.getX(); lastY = e.getY(); invalidate(); return true;
  }
  if (e.getAction() == MotionEvent.ACTION_UP) { panning = false; performClick(); }
  return true;
 }

 private boolean inkTouch(MotionEvent e, float nx, float ny) {
  if (eraser) return eraseTouch(e, nx, ny);
  if (e.getAction() == MotionEvent.ACTION_DOWN) {
   current = new InkCodec.Stroke(inkColor, inkWidth, inkStyle);
   current.points.add(QuadMath.clamp(nx)); current.points.add(QuadMath.clamp(ny));
   return true;
  }
  if (e.getAction() == MotionEvent.ACTION_MOVE && current != null) {
   current.points.add(QuadMath.clamp(nx)); current.points.add(QuadMath.clamp(ny));
   invalidate();
   return true;
  }
  if ((e.getAction() == MotionEvent.ACTION_UP || e.getAction() == MotionEvent.ACTION_CANCEL) && current != null) {
   if (current.points.size() >= 4) {
    history.push(strokes);
    strokes.add(current);
    rebuildSample();
   }
   current = null; invalidate();
   if (listener != null) listener.onInkChanged();
   performClick();
   return true;
  }
  return true;
 }

 private boolean eraseTouch(MotionEvent e, float nx, float ny) {
  if (e.getAction() == MotionEvent.ACTION_DOWN) {
   history.push(strokes);
   eraseGesture = true;
   eraseChanged = false;
  }
  if (e.getAction() == MotionEvent.ACTION_DOWN || e.getAction() == MotionEvent.ACTION_MOVE) {
   ArrayList<InkCodec.Stroke> next = InkCodec.eraseNear(strokes, QuadMath.clamp(nx), QuadMath.clamp(ny), Math.max(0.018f, inkWidth * 1.6f));
   if (next.size() != strokes.size()) {
    strokes.clear();
    strokes.addAll(next);
    eraseChanged = true;
    rebuildSample();
    invalidate();
    if (listener != null) listener.onInkChanged();
   }
   return true;
  }
  if (e.getAction() == MotionEvent.ACTION_UP || e.getAction() == MotionEvent.ACTION_CANCEL) {
   if (eraseGesture && !eraseChanged) history.dropLast();
   eraseGesture = false;
   performClick();
  }
  return true;
 }

 private boolean eyedropperTouch(MotionEvent e, float nx, float ny) {
  if (e.getAction() == MotionEvent.ACTION_DOWN || e.getAction() == MotionEvent.ACTION_MOVE) {
   sampling = true;
   sampleX = e.getX();
   sampleY = e.getY();
   sampledColor = sampleAt(nx, ny);
   invalidate();
   return true;
  }
  if (e.getAction() == MotionEvent.ACTION_UP || e.getAction() == MotionEvent.ACTION_CANCEL) {
   sampledColor = sampleAt(nx, ny);
   sampling = false;
   invalidate();
   if (listener != null) listener.onColorSampled(sampledColor);
   performClick();
   return true;
  }
  return true;
 }

 private int sampleAt(float nx, float ny) {
  Bitmap src = sampleCache != null ? sampleCache : page;
  if (src == null || src.isRecycled()) return sampledColor;
  int x = EyedropperMath.clampIndex(nx, src.getWidth());
  int y = EyedropperMath.clampIndex(ny, src.getHeight());
  return EyedropperMath.sampleArgb(src.getPixel(x, y));
 }

 private void rebuildSample() {
  Bitmaps.recycle(sampleCache);
  sampleCache = null;
  if (page == null || page.isRecycled()) return;
  sampleCache = page.copy(Bitmap.Config.ARGB_8888, true);
  if (sampleCache != null) PageRenderer.drawInk(sampleCache, strokes);
 }

 private void drawLoupe(Canvas c) {
  float radius = Math.max(48f, Math.min(getWidth(), getHeight()) * 0.09f);
  float cx = sampleX;
  float cy = sampleY - radius - 28f;
  if (cy - radius < 8f) cy = sampleY + radius + 28f;
  cx = Math.max(radius + 8f, Math.min(getWidth() - radius - 8f, cx));
  Path clip = new Path();
  clip.addCircle(cx, cy, radius - 6f, Path.Direction.CW);
  c.save();
  c.clipPath(clip);
  c.drawColor(Color.BLACK);
  Bitmap src = sampleCache != null ? sampleCache : page;
  if (src != null && !src.isRecycled()) {
   float[] n = toNorm(sampleX, sampleY);
   float px = EyedropperMath.clampIndex(n[0], src.getWidth());
   float py = EyedropperMath.clampIndex(n[1], src.getHeight());
   float zoom = 3.2f;
   float srcR = radius / zoom;
   android.graphics.Rect srcRect = new android.graphics.Rect(
     Math.max(0, Math.round(px - srcR)), Math.max(0, Math.round(py - srcR)),
     Math.min(src.getWidth(), Math.round(px + srcR)), Math.min(src.getHeight(), Math.round(py + srcR)));
   c.drawBitmap(src, srcRect, new RectF(cx - radius, cy - radius, cx + radius, cy + radius), paint);
  }
  c.restore();
  paint.setStyle(Paint.Style.STROKE);
  paint.setStrokeWidth(8f);
  paint.setColor(sampledColor);
  c.drawCircle(cx, cy, radius - 2f, paint);
  paint.setStrokeWidth(2f);
  paint.setColor(Color.WHITE);
  c.drawCircle(cx, cy, radius - 6f, paint);
  c.drawLine(cx - 10f, cy, cx + 10f, cy, paint);
  c.drawLine(cx, cy - 10f, cx, cy + 10f, paint);
  paint.setStyle(Paint.Style.FILL);
 }

 private boolean textTouch(MotionEvent e, float nx, float ny) {
  if (e.getAction() == MotionEvent.ACTION_DOWN) { draggingCaption = true; return true; }
  if (e.getAction() == MotionEvent.ACTION_MOVE && draggingCaption) {
   captionX = CaptionMath.clampX(nx); captionY = CaptionMath.clampY(ny); invalidate(); return true;
  }
  if (e.getAction() == MotionEvent.ACTION_UP || e.getAction() == MotionEvent.ACTION_CANCEL) {
   draggingCaption = false;
   if (listener != null) listener.onCaptionMoved();
   performClick();
   return true;
  }
  return true;
 }

 private boolean markTouch(MotionEvent e, float nx, float ny) {
  if (e.getAction() == MotionEvent.ACTION_DOWN) {
   if ("marker".equals(markType)) {
    marks.add(new MarkCodec.Mark("marker", inkColor, QuadMath.clamp(nx), QuadMath.clamp(ny), QuadMath.clamp(nx), QuadMath.clamp(ny), MarkCodec.nextNumber(marks)));
    invalidate();
    if (listener != null) listener.onMarksChanged();
   } else drafting = new MarkCodec.Mark(markType, inkColor, nx, ny, nx, ny, 1);
   return true;
  }
  if (e.getAction() == MotionEvent.ACTION_MOVE && drafting != null) {
   drafting.x2 = nx; drafting.y2 = ny; invalidate(); return true;
  }
  if ((e.getAction() == MotionEvent.ACTION_UP || e.getAction() == MotionEvent.ACTION_CANCEL) && drafting != null) {
   drafting.x1 = QuadMath.clamp(drafting.x1); drafting.y1 = QuadMath.clamp(drafting.y1);
   drafting.x2 = QuadMath.clamp(drafting.x2); drafting.y2 = QuadMath.clamp(drafting.y2);
   marks.add(drafting); drafting = null; invalidate();
   if (listener != null) listener.onMarksChanged();
   performClick();
   return true;
  }
  return true;
 }

 private boolean stampTouch(MotionEvent e, float nx, float ny) {
  if (e.getAction() == MotionEvent.ACTION_DOWN) {
   selectedStamp = nearestStamp(nx, ny);
   draggingStamp = selectedStamp >= 0;
   return true;
  }
  if (e.getAction() == MotionEvent.ACTION_MOVE && draggingStamp) {
   stamps.get(selectedStamp).x = QuadMath.clamp(nx);
   stamps.get(selectedStamp).y = QuadMath.clamp(ny);
   invalidate();
   return true;
  }
  if (e.getAction() == MotionEvent.ACTION_UP || e.getAction() == MotionEvent.ACTION_CANCEL) {
   draggingStamp = false;
   if (listener != null) listener.onStampsChanged();
   performClick();
   return true;
  }
  return true;
 }

 private int nearestStamp(float nx, float ny) {
  int best = -1; float bestD = 0.12f;
  for (int i = 0; i < stamps.size(); i++) {
   float dx = stamps.get(i).x - nx, dy = stamps.get(i).y - ny;
   float d = (float) Math.hypot(dx, dy);
   if (d < bestD) { bestD = d; best = i; }
  }
  return best;
 }

 @Override public boolean performClick() { super.performClick(); return true; }
}
