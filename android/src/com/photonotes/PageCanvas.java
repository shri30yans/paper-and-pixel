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
  void onSelectionChanged();
  void onHistoryChanged();
 }

 static final int MODE_VIEW = 0, MODE_INK = 1, MODE_TEXT = 2, MODE_MARK = 3, MODE_STAMP = 4, MODE_EYEDROPPER = 5;

 private Bitmap page, sampleCache;
 private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG | Paint.FILTER_BITMAP_FLAG);
 private final MarkupHistory history = new MarkupHistory();
 private boolean sampling, eraseGesture, eraseChanged, gestureDirty;
 private String markupTool = "pen";
 private String shapeType = ShapeCodec.LINE;
 private ShapeCodec.Shape draftShape;
 private int selectedShape = -1;
 private int shapeGesture;
 private float gestureX, gestureY, gestureAngle, gestureRotation;
 private final ArrayList<Float> lasso = new ArrayList<>();
 private final ArrayList<Integer> selectedStrokes = new ArrayList<>();
 private final ArrayList<Integer> selectedShapes = new ArrayList<>();
 private final ArrayList<InkCodec.Stroke> clipStrokes = new ArrayList<>();
 private final ArrayList<ShapeCodec.Shape> clipShapes = new ArrayList<>();
 private int selectGesture;
 private float selectAngle;
 private float sampleX, sampleY;
 private int sampledColor = 0xFFE53935;
 private final RectF image = new RectF();
 private final ArrayList<InkCodec.Stroke> strokes = new ArrayList<>();
 private final ArrayList<MarkCodec.Mark> marks = new ArrayList<>();
 private final ArrayList<StampCodec.Stamp> stamps = new ArrayList<>();
 private final ArrayList<ShapeCodec.Shape> shapes = new ArrayList<>();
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
 void setEraser(boolean on) { eraser = on; if (on) markupTool = "eraser"; }
 void setMarkType(String type) { markType = type; }
 void setMarkupTool(String tool) {
  markupTool = tool == null ? "pen" : tool;
  eraser = "eraser".equals(markupTool);
  if (!"lasso".equals(markupTool)) { selectedStrokes.clear(); selectedShapes.clear(); }
  if (!"shapes".equals(markupTool)) selectedShape = -1;
  invalidate();
  notifySelection();
 }
 void setShapeType(String type) { shapeType = ShapeCodec.normalize(type); }
 String markupTool() { return markupTool; }
 boolean canUndo() { return history.canUndo(); }
 boolean canRedo() { return history.canRedo(); }
 boolean hasSelection() { return !selectedStrokes.isEmpty() || !selectedShapes.isEmpty(); }
 boolean hasClipboard() { return !clipStrokes.isEmpty() || !clipShapes.isEmpty(); }
 float[] selectionViewBounds() {
  float[] box = LassoMath.bounds(strokes, selectedStrokes, shapes, selectedShapes);
  if (box == null) return null;
  float[] a = toView(box[0], box[1]);
  float[] b = toView(box[2], box[3]);
  return new float[]{Math.min(a[0], b[0]), Math.min(a[1], b[1]), Math.max(a[0], b[0]), Math.max(a[1], b[1])};
 }

 void setStrokes(ArrayList<InkCodec.Stroke> next) {
  strokes.clear();
  history.clear();
  selectedStrokes.clear();
  if (next != null) for (InkCodec.Stroke s : next) strokes.add(s.copy());
  rebuildSample();
  invalidate();
  notifyHistory();
 }
 void setShapes(ArrayList<ShapeCodec.Shape> next) {
  shapes.clear();
  selectedShape = -1;
  selectedShapes.clear();
  if (next != null) for (ShapeCodec.Shape s : next) shapes.add(s.copy());
  invalidate();
 }
 ArrayList<ShapeCodec.Shape> shapes() { return ShapeCodec.copyAll(shapes); }
 void addShape(ShapeCodec.Shape shape) {
  if (shape == null) return;
  remember();
  shapes.add(shape.copy());
  selectedShape = shapes.size() - 1;
  invalidate();
  changed();
 }
 ArrayList<InkCodec.Stroke> strokes() {
  ArrayList<InkCodec.Stroke> copy = new ArrayList<>();
  for (InkCodec.Stroke s : strokes) copy.add(s.copy());
  return copy;
 }
 void undo() {
  if (mode == MODE_MARK && !marks.isEmpty()) { marks.remove(marks.size() - 1); invalidate(); if (listener != null) listener.onMarksChanged(); return; }
  MarkupHistory.Snapshot previous = history.undo(strokes, shapes);
  if (previous != null) restore(previous);
 }
 void redo() {
  MarkupHistory.Snapshot next = history.redo(strokes, shapes);
  if (next != null) restore(next);
 }
 void clearInk() { remember(); strokes.clear(); shapes.clear(); rebuildSample(); invalidate(); changed(); }

 private void remember() { history.push(strokes, shapes); notifyHistory(); }

 private void restore(MarkupHistory.Snapshot snapshot) {
  strokes.clear();
  shapes.clear();
  strokes.addAll(InkHistory.copy(snapshot.strokes));
  shapes.addAll(ShapeCodec.copyAll(snapshot.shapes));
  selectedShape = -1;
  selectedStrokes.clear();
  selectedShapes.clear();
  rebuildSample();
  invalidate();
  changed();
  notifySelection();
  notifyHistory();
 }

 private void changed() {
  if (listener != null) listener.onInkChanged();
  notifyHistory();
 }

 private void notifyHistory() { if (listener != null) listener.onHistoryChanged(); }
 private void notifySelection() { if (listener != null) listener.onSelectionChanged(); }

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
  drawLiveShapes(c);
  drawLiveMarks(c);
  drawLiveStamps(c);
  drawLiveCaption(c);
  c.restore();
  if (mode == MODE_INK) drawMarkupChrome(c);
  if (mode == MODE_EYEDROPPER && sampling) drawLoupe(c);
 }

 private void drawLiveShapes(Canvas c) {
  float min = Math.min(image.width(), image.height());
  for (ShapeCodec.Shape shape : shapes) PageRenderer.drawShape(c, shape, image.left, image.top, image.width(), image.height(), min);
  if (draftShape != null) PageRenderer.drawShape(c, draftShape, image.left, image.top, image.width(), image.height(), min);
 }

 private void drawMarkupChrome(Canvas c) {
  if ("shapes".equals(markupTool) && selectedShape >= 0 && selectedShape < shapes.size()) drawShapeHandles(c, shapes.get(selectedShape));
  if ("lasso".equals(markupTool)) {
   if (lasso.size() >= 4) {
    paint.setStyle(Paint.Style.STROKE);
    paint.setStrokeWidth(2.4f);
    paint.setColor(0xFFFFC107);
    paint.setPathEffect(new android.graphics.DashPathEffect(new float[]{12, 8}, 0));
    Path path = new Path();
    float[] first = toView(lasso.get(0), lasso.get(1));
    path.moveTo(first[0], first[1]);
    for (int i = 2; i + 1 < lasso.size(); i += 2) {
     float[] p = toView(lasso.get(i), lasso.get(i + 1));
     path.lineTo(p[0], p[1]);
    }
    c.drawPath(path, paint);
    paint.setPathEffect(null);
   }
   float[] box = selectionViewBounds();
   if (box != null) {
    paint.setStyle(Paint.Style.STROKE);
    paint.setStrokeWidth(3f);
    paint.setColor(0xFFFFC107);
    c.drawRect(box[0], box[1], box[2], box[3], paint);
    float mx = (box[0] + box[2]) / 2f;
    c.drawLine(mx, box[3], mx, box[3] + 28f, paint);
    paint.setStyle(Paint.Style.FILL);
    paint.setColor(Color.WHITE);
    c.drawCircle(mx, box[3] + 36f, 11f, paint);
    paint.setColor(0xFFFFC107);
    c.drawCircle(mx, box[3] + 36f, 7.5f, paint);
   }
  }
 }

 private void drawShapeHandles(Canvas c, ShapeCodec.Shape shape) {
  float[] box = shape.bounds();
  float[] tl = toView(box[0], box[1]);
  float[] tr = toView(box[2], box[1]);
  float[] br = toView(box[2], box[3]);
  float[] bl = toView(box[0], box[3]);
  paint.setStyle(Paint.Style.STROKE);
  paint.setStrokeWidth(2.4f);
  paint.setColor(0xFFE53935);
  Path path = new Path();
  path.moveTo(tl[0], tl[1]); path.lineTo(tr[0], tr[1]); path.lineTo(br[0], br[1]); path.lineTo(bl[0], bl[1]); path.close();
  c.drawPath(path, paint);
  float r = handleRadius();
  drawHandle(c, tl[0], tl[1], r, Icons.DELETE);
  drawHandle(c, tr[0], tr[1], r, Icons.ROTATE);
  drawHandle(c, br[0], br[1], r, Icons.RESIZE);
 }

 private void drawHandle(Canvas c, float x, float y, float r, int icon) {
  paint.setStyle(Paint.Style.FILL);
  paint.setColor(0x33000000);
  c.drawCircle(x, y + 1.5f, r, paint);
  paint.setColor(Color.WHITE);
  c.drawCircle(x, y, r, paint);
  paint.setStyle(Paint.Style.STROKE);
  paint.setStrokeWidth(2.2f);
  paint.setColor(0xFF2C2C2E);
  c.save();
  c.translate(x - r * 0.55f, y - r * 0.55f);
  c.scale((r * 1.1f) / 24f, (r * 1.1f) / 24f);
  Icons.drawIcon(c, icon, paint);
  c.restore();
  paint.setStyle(Paint.Style.FILL);
 }

 private float handleRadius() {
  return 15f * getResources().getDisplayMetrics().density;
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
  if (mode == MODE_INK) return markupTouch(e, nx, ny);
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

 private boolean markupTouch(MotionEvent e, float nx, float ny) {
  if ("lasso".equals(markupTool)) return lassoTouch(e, nx, ny);
  if ("shapes".equals(markupTool)) return shapeTouch(e, nx, ny);
  return inkTouch(e, nx, ny);
 }

 private boolean inkTouch(MotionEvent e, float nx, float ny) {
  if (eraser || "eraser".equals(markupTool)) return eraseTouch(e, nx, ny);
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
    remember();
    strokes.add(current);
    rebuildSample();
   }
   current = null; invalidate();
   changed();
   performClick();
   return true;
  }
  return true;
 }

 private boolean eraseTouch(MotionEvent e, float nx, float ny) {
  if (e.getAction() == MotionEvent.ACTION_DOWN) {
   remember();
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
    changed();
   }
   return true;
  }
  if (e.getAction() == MotionEvent.ACTION_UP || e.getAction() == MotionEvent.ACTION_CANCEL) {
   if (eraseGesture && !eraseChanged) history.dropLast();
   notifyHistory();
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
  if (sampleCache != null) {
   PageRenderer.drawInk(sampleCache, strokes);
   PageRenderer.drawShapes(sampleCache, shapes);
  }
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

 private boolean shapeTouch(MotionEvent e, float nx, float ny) {
  if (e.getAction() == MotionEvent.ACTION_DOWN) {
   gestureX = nx; gestureY = ny; gestureDirty = false;
   if (selectedShape >= 0 && selectedShape < shapes.size()) {
    int handle = hitShapeHandle(e.getX(), e.getY(), shapes.get(selectedShape));
    if (handle == 1) { deleteSelectedShape(); return true; }
    if (handle == 2) {
     remember(); shapeGesture = 2;
     ShapeCodec.Shape s = shapes.get(selectedShape);
     gestureAngle = (float) Math.toDegrees(Math.atan2(ny - s.cy(), nx - s.cx()));
     gestureRotation = s.rotation;
     return true;
    }
    if (handle == 3) { remember(); shapeGesture = 3; return true; }
    if (shapes.get(selectedShape).hit(nx, ny, 0.03f)) { remember(); shapeGesture = 1; return true; }
   }
   int hit = LassoMath.nearestShape(shapes, nx, ny, 0.03f);
   if (hit >= 0) {
    selectedShape = hit;
    remember();
    shapeGesture = 1;
    invalidate();
    return true;
   }
   selectedShape = -1;
   draftShape = new ShapeCodec.Shape(shapeType, inkColor, inkWidth, nx, ny, nx, ny);
   shapeGesture = 4;
   invalidate();
   return true;
  }
  if (e.getAction() == MotionEvent.ACTION_MOVE) {
   if (shapeGesture == 4 && draftShape != null) {
    draftShape.x2 = nx; draftShape.y2 = ny; invalidate(); return true;
   }
   if (selectedShape >= 0 && selectedShape < shapes.size()) {
    ShapeCodec.Shape s = shapes.get(selectedShape);
    if (shapeGesture == 1) { s.move(nx - gestureX, ny - gestureY); gestureX = nx; gestureY = ny; gestureDirty = true; }
    else if (shapeGesture == 2) {
     float angle = (float) Math.toDegrees(Math.atan2(ny - s.cy(), nx - s.cx()));
     s.rotateTo(gestureRotation + angle - gestureAngle);
     gestureDirty = true;
    } else if (shapeGesture == 3) { s.resizeTo(nx, ny); gestureDirty = true; }
    invalidate();
   }
   return true;
  }
  if (e.getAction() == MotionEvent.ACTION_UP || e.getAction() == MotionEvent.ACTION_CANCEL) {
   if (shapeGesture == 4 && draftShape != null) {
    draftShape.x1 = QuadMath.clamp(draftShape.x1); draftShape.y1 = QuadMath.clamp(draftShape.y1);
    draftShape.x2 = QuadMath.clamp(draftShape.x2); draftShape.y2 = QuadMath.clamp(draftShape.y2);
    if (Math.hypot(draftShape.x2 - draftShape.x1, draftShape.y2 - draftShape.y1) >= 0.02f) {
     remember();
     shapes.add(draftShape);
     selectedShape = shapes.size() - 1;
     rebuildSample();
     changed();
    }
    draftShape = null;
   } else if (gestureDirty) {
    rebuildSample();
    changed();
   } else if (shapeGesture == 1 || shapeGesture == 2 || shapeGesture == 3) {
    history.dropLast();
    notifyHistory();
   }
   shapeGesture = 0;
   gestureDirty = false;
   invalidate();
   performClick();
   return true;
  }
  return true;
 }

 private int hitShapeHandle(float x, float y, ShapeCodec.Shape shape) {
  float[] box = shape.bounds();
  float[] tl = toView(box[0], box[1]);
  float[] tr = toView(box[2], box[1]);
  float[] br = toView(box[2], box[3]);
  float r = handleRadius() + 8f;
  if (Math.hypot(x - tl[0], y - tl[1]) <= r) return 1;
  if (Math.hypot(x - tr[0], y - tr[1]) <= r) return 2;
  if (Math.hypot(x - br[0], y - br[1]) <= r) return 3;
  return 0;
 }

 void deleteSelectedShape() {
  if (selectedShape < 0 || selectedShape >= shapes.size()) return;
  remember();
  shapes.remove(selectedShape);
  selectedShape = -1;
  rebuildSample();
  invalidate();
  changed();
 }

 private boolean lassoTouch(MotionEvent e, float nx, float ny) {
  if (e.getAction() == MotionEvent.ACTION_DOWN) {
   gestureX = nx; gestureY = ny; gestureDirty = false;
   float[] box = selectionViewBounds();
   if (box != null) {
    float mx = (box[0] + box[2]) / 2f;
    if (Math.hypot(e.getX() - mx, e.getY() - (box[3] + 36f)) <= 22f) {
     remember();
     selectGesture = 2;
     float[] nb = LassoMath.bounds(strokes, selectedStrokes, shapes, selectedShapes);
     selectAngle = (float) Math.toDegrees(Math.atan2(ny - (nb[1] + nb[3]) / 2f, nx - (nb[0] + nb[2]) / 2f));
     return true;
    }
    float[] n1 = toNorm(box[0], box[1]);
    float[] n2 = toNorm(box[2], box[3]);
    if (nx >= Math.min(n1[0], n2[0]) && nx <= Math.max(n1[0], n2[0]) && ny >= Math.min(n1[1], n2[1]) && ny <= Math.max(n1[1], n2[1])) {
     remember();
     selectGesture = 1;
     return true;
    }
   }
   int shapeHit = LassoMath.nearestShape(shapes, nx, ny, 0.03f);
   int strokeHit = LassoMath.nearestStroke(strokes, nx, ny, 0.03f);
   if (shapeHit >= 0 || strokeHit >= 0) {
    selectedShapes.clear(); selectedStrokes.clear();
    if (shapeHit >= 0) selectedShapes.add(shapeHit);
    else selectedStrokes.add(strokeHit);
    lasso.clear();
    invalidate();
    notifySelection();
    selectGesture = 0;
    return true;
   }
   selectedShapes.clear(); selectedStrokes.clear();
   lasso.clear();
   lasso.add(nx); lasso.add(ny);
   selectGesture = 3;
   notifySelection();
   invalidate();
   return true;
  }
  if (e.getAction() == MotionEvent.ACTION_MOVE) {
   if (selectGesture == 3) { lasso.add(nx); lasso.add(ny); invalidate(); return true; }
   if (selectGesture == 1) {
    float dx = nx - gestureX, dy = ny - gestureY;
    for (int id : selectedStrokes) if (id >= 0 && id < strokes.size()) LassoMath.moveStroke(strokes.get(id), dx, dy);
    for (int id : selectedShapes) if (id >= 0 && id < shapes.size()) shapes.get(id).move(dx, dy);
    gestureX = nx; gestureY = ny; gestureDirty = true; invalidate(); return true;
   }
   if (selectGesture == 2) {
    float[] nb = LassoMath.bounds(strokes, selectedStrokes, shapes, selectedShapes);
    if (nb != null) {
     float cx = (nb[0] + nb[2]) / 2f, cy = (nb[1] + nb[3]) / 2f;
     float angle = (float) Math.toDegrees(Math.atan2(ny - cy, nx - cx));
     float delta = angle - selectAngle;
     for (int id : selectedStrokes) if (id >= 0 && id < strokes.size()) LassoMath.rotateStroke(strokes.get(id), cx, cy, delta);
     for (int id : selectedShapes) if (id >= 0 && id < shapes.size()) shapes.get(id).rotateTo(shapes.get(id).rotation + delta);
     selectAngle = angle;
     gestureDirty = true;
     invalidate();
    }
    return true;
   }
   return true;
  }
  if (e.getAction() == MotionEvent.ACTION_UP || e.getAction() == MotionEvent.ACTION_CANCEL) {
   if (selectGesture == 3) {
    selectedStrokes.clear(); selectedShapes.clear();
    for (int i = 0; i < strokes.size(); i++) if (LassoMath.strokeHits(strokes.get(i), lasso)) selectedStrokes.add(i);
    for (int i = 0; i < shapes.size(); i++) if (LassoMath.shapeHits(shapes.get(i), lasso)) selectedShapes.add(i);
    lasso.clear();
    notifySelection();
   } else if (gestureDirty) {
    rebuildSample();
    changed();
    notifySelection();
   } else if (selectGesture == 1 || selectGesture == 2) {
    history.dropLast();
    notifyHistory();
   }
   selectGesture = 0;
   gestureDirty = false;
   invalidate();
   performClick();
   return true;
  }
  return true;
 }

 void recolorSelection(int color) {
  if (!hasSelection()) return;
  remember();
  for (int id : selectedStrokes) if (id >= 0 && id < strokes.size()) LassoMath.recolorStroke(strokes.get(id), color);
  for (int id : selectedShapes) if (id >= 0 && id < shapes.size()) LassoMath.recolorShape(shapes.get(id), color);
  rebuildSample();
  invalidate();
  changed();
 }

 void copySelection() {
  if (!hasSelection()) {
   pasteClipboard();
   return;
  }
  clipStrokes.clear(); clipShapes.clear();
  clipStrokes.addAll(LassoMath.copyStrokes(strokes, selectedStrokes, 0f, 0f));
  clipShapes.addAll(LassoMath.copyShapes(shapes, selectedShapes, 0f, 0f));
  remember();
  selectedStrokes.clear(); selectedShapes.clear();
  for (InkCodec.Stroke s : LassoMath.copyStrokes(clipStrokes, ids(clipStrokes.size()), 0.04f, 0.04f)) {
   strokes.add(s); selectedStrokes.add(strokes.size() - 1);
  }
  for (ShapeCodec.Shape s : LassoMath.copyShapes(clipShapes, ids(clipShapes.size()), 0.04f, 0.04f)) {
   shapes.add(s); selectedShapes.add(shapes.size() - 1);
  }
  rebuildSample();
  invalidate();
  changed();
  notifySelection();
 }

 void cutSelection() {
  if (!hasSelection()) return;
  clipStrokes.clear(); clipShapes.clear();
  clipStrokes.addAll(LassoMath.copyStrokes(strokes, selectedStrokes, 0f, 0f));
  clipShapes.addAll(LassoMath.copyShapes(shapes, selectedShapes, 0f, 0f));
  deleteSelection();
 }

 void deleteSelection() {
  if (!hasSelection()) return;
  remember();
  java.util.Collections.sort(selectedStrokes);
  java.util.Collections.sort(selectedShapes);
  for (int i = selectedStrokes.size() - 1; i >= 0; i--) {
   int id = selectedStrokes.get(i);
   if (id >= 0 && id < strokes.size()) strokes.remove(id);
  }
  for (int i = selectedShapes.size() - 1; i >= 0; i--) {
   int id = selectedShapes.get(i);
   if (id >= 0 && id < shapes.size()) shapes.remove(id);
  }
  selectedStrokes.clear(); selectedShapes.clear(); selectedShape = -1;
  rebuildSample();
  invalidate();
  changed();
  notifySelection();
 }

 void pasteClipboard() {
  if (!hasClipboard()) return;
  remember();
  selectedStrokes.clear(); selectedShapes.clear();
  for (InkCodec.Stroke s : LassoMath.copyStrokes(clipStrokes, ids(clipStrokes.size()), 0.04f, 0.04f)) {
   strokes.add(s); selectedStrokes.add(strokes.size() - 1);
  }
  for (ShapeCodec.Shape s : LassoMath.copyShapes(clipShapes, ids(clipShapes.size()), 0.04f, 0.04f)) {
   shapes.add(s); selectedShapes.add(shapes.size() - 1);
  }
  markupTool = "lasso";
  rebuildSample();
  invalidate();
  changed();
  notifySelection();
 }

 private static ArrayList<Integer> ids(int n) {
  ArrayList<Integer> out = new ArrayList<>();
  for (int i = 0; i < n; i++) out.add(i);
  return out;
 }

 void selectShape(int index) {
  selectedShape = index;
  markupTool = "shapes";
  invalidate();
 }

 void selectAllMarkup() {
  selectedStrokes.clear(); selectedShapes.clear();
  for (int i = 0; i < strokes.size(); i++) selectedStrokes.add(i);
  for (int i = 0; i < shapes.size(); i++) selectedShapes.add(i);
  markupTool = "lasso";
  invalidate();
  notifySelection();
 }

 @Override public boolean performClick() { super.performClick(); return true; }
}
