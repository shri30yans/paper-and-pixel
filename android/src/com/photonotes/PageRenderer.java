package com.photonotes;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Matrix;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.Rect;
import android.graphics.RectF;
import android.graphics.Typeface;
import java.io.File;
import java.util.ArrayList;

final class PageRenderer {
 static Bitmap compose(Context context, ReportStore.Photo photo, int max) {
  return compose(context, photo, max, false);
 }

 static Bitmap compose(Context context, ReportStore.Photo photo, int max, boolean dateStamp) {
  Bitmap original = PhotoLoader.load(new File(context.getFilesDir(), photo.file), Math.max(max, 64));
  if (original == null) return null;
  int x = Math.max(0, Math.min(original.getWidth() - 1, Math.round(photo.left * original.getWidth())));
  int y = Math.max(0, Math.min(original.getHeight() - 1, Math.round(photo.top * original.getHeight())));
  int right = Math.max(x + 1, Math.min(original.getWidth(), Math.round(photo.right * original.getWidth())));
  int bottom = Math.max(y + 1, Math.min(original.getHeight(), Math.round(photo.bottom * original.getHeight())));
  Bitmap cropped = Bitmap.createBitmap(original, x, y, right - x, bottom - y);
  if (cropped != original) original.recycle();
  Bitmap rotated = rotate(cropped, photo.rotation);
  if (rotated != cropped) cropped.recycle();
  Bitmap page = rotated.copy(Bitmap.Config.ARGB_8888, true);
  if (page != rotated) rotated.recycle();
  ScanProcessor.applyFilter(page, photo.filter);
  drawInk(page, InkCodec.decode(photo.ink));
  drawShapes(page, ShapeCodec.decode(photo.shapes));
  drawMarks(page, MarkCodec.decode(photo.marks));
  drawStamps(context, page, StampCodec.decode(photo.stamps));
  drawCaption(page, photo);
  if (dateStamp && photo.capturedAt != null && !photo.capturedAt.isEmpty()) drawDate(page, photo.capturedAt);
  if (Math.max(page.getWidth(), page.getHeight()) > max) {
   float scale = max / (float) Math.max(page.getWidth(), page.getHeight());
   Bitmap scaled = Bitmap.createScaledBitmap(page, Math.max(1, Math.round(page.getWidth() * scale)), Math.max(1, Math.round(page.getHeight() * scale)), true);
   if (scaled != page) page.recycle();
   return scaled;
  }
  return page;
 }

 static Bitmap rotate(Bitmap source, int degrees) {
  int turns = ((degrees % 360) + 360) % 360;
  if (turns == 0) return source;
  Matrix m = new Matrix();
  m.postRotate(turns);
  return Bitmap.createBitmap(source, 0, 0, source.getWidth(), source.getHeight(), m, true);
 }

 static void drawInk(Bitmap page, ArrayList<InkCodec.Stroke> strokes) {
  if (strokes == null || strokes.isEmpty()) return;
  Canvas canvas = new Canvas(page);
  float min = Math.min(page.getWidth(), page.getHeight());
  for (InkCodec.Stroke stroke : strokes) drawStroke(canvas, stroke, 0, 0, page.getWidth(), page.getHeight(), min);
 }

 static void drawStroke(Canvas canvas, InkCodec.Stroke stroke, float left, float top, float width, float height, float min) {
  if (stroke == null || stroke.points.size() < 4) return;
  Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
  paint.setStyle(Paint.Style.STROKE);
  paint.setStrokeJoin(Paint.Join.ROUND);
  paint.setStrokeCap(stroke.flatCap() ? Paint.Cap.SQUARE : Paint.Cap.ROUND);
  paint.setColor(stroke.color);
  float strokeWidth = Math.max(2f, stroke.width * min);
  if (InkCodec.PENCIL.equals(stroke.style)) strokeWidth *= 0.92f;
  if (InkCodec.MARKER.equals(stroke.style)) {
   drawTapered(canvas, paint, stroke, left, top, width, height, strokeWidth);
   return;
  }
  paint.setStrokeWidth(strokeWidth);
  Path path = strokePath(stroke, left, top, width, height, 0f, 0f);
  canvas.drawPath(path, paint);
  if (InkCodec.PENCIL.equals(stroke.style)) {
   int alpha = paint.getAlpha();
   paint.setAlpha(Math.max(36, alpha / 2));
   paint.setStrokeWidth(Math.max(1.4f, strokeWidth * 0.45f));
   canvas.drawPath(path, paint);
   paint.setAlpha(Math.max(28, alpha / 3));
   paint.setStrokeWidth(Math.max(1.1f, strokeWidth * 0.28f));
   canvas.drawPath(strokePath(stroke, left, top, width, height, strokeWidth * 0.18f, -strokeWidth * 0.12f), paint);
   canvas.drawPath(strokePath(stroke, left, top, width, height, -strokeWidth * 0.14f, strokeWidth * 0.16f), paint);
  }
 }

 private static Path strokePath(InkCodec.Stroke stroke, float left, float top, float width, float height, float ox, float oy) {
  Path path = new Path();
  path.moveTo(left + stroke.points.get(0) * width + ox, top + stroke.points.get(1) * height + oy);
  for (int i = 2; i + 1 < stroke.points.size(); i += 2) {
   path.lineTo(left + stroke.points.get(i) * width + ox, top + stroke.points.get(i + 1) * height + oy);
  }
  return path;
 }

 private static void drawTapered(Canvas canvas, Paint paint, InkCodec.Stroke stroke, float left, float top, float width, float height, float strokeWidth) {
  paint.setStrokeCap(Paint.Cap.SQUARE);
  int last = stroke.points.size() - 2;
  for (int i = 0; i + 3 < stroke.points.size(); i += 2) {
   float x1 = left + stroke.points.get(i) * width;
   float y1 = top + stroke.points.get(i + 1) * height;
   float x2 = left + stroke.points.get(i + 2) * width;
   float y2 = top + stroke.points.get(i + 3) * height;
   float angle = (float) Math.atan2(y2 - y1, x2 - x1);
   float chisel = 0.58f + 0.42f * Math.abs((float) Math.sin(angle));
   float t = last <= 0 ? 1f : i / (float) last;
   float taper = 0.72f + 0.28f * (float) Math.sin(Math.PI * Math.min(1f, t + 0.08f));
   paint.setStrokeWidth(Math.max(2f, strokeWidth * chisel * taper));
   canvas.drawLine(x1, y1, x2, y2, paint);
  }
 }

 static void drawShapes(Bitmap page, ArrayList<ShapeCodec.Shape> shapes) {
  if (shapes == null || shapes.isEmpty()) return;
  Canvas canvas = new Canvas(page);
  float min = Math.min(page.getWidth(), page.getHeight());
  for (ShapeCodec.Shape shape : shapes) drawShape(canvas, shape, 0, 0, page.getWidth(), page.getHeight(), min);
 }

 static void drawShape(Canvas canvas, ShapeCodec.Shape shape, float left, float top, float width, float height, float min) {
  if (shape == null) return;
  Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
  paint.setStyle(Paint.Style.STROKE);
  paint.setStrokeJoin(Paint.Join.ROUND);
  paint.setStrokeCap(Paint.Cap.ROUND);
  paint.setColor(shape.color);
  paint.setStrokeWidth(Math.max(2f, shape.width * min));
  float x1 = left + shape.x1 * width, y1 = top + shape.y1 * height;
  float x2 = left + shape.x2 * width, y2 = top + shape.y2 * height;
  float cx = (x1 + x2) / 2f, cy = (y1 + y2) / 2f;
  canvas.save();
  canvas.rotate(shape.rotation, cx, cy);
  if (ShapeCodec.LINE.equals(shape.type) || ShapeCodec.ARROW.equals(shape.type)) {
   canvas.drawLine(x1, y1, x2, y2, paint);
   if (ShapeCodec.ARROW.equals(shape.type)) {
    float angle = (float) Math.atan2(y2 - y1, x2 - x1);
    float len = Math.max(14f, paint.getStrokeWidth() * 4.2f);
    Path head = new Path();
    head.moveTo(x2, y2);
    head.lineTo(x2 - len * (float) Math.cos(angle - 0.42f), y2 - len * (float) Math.sin(angle - 0.42f));
    head.moveTo(x2, y2);
    head.lineTo(x2 - len * (float) Math.cos(angle + 0.42f), y2 - len * (float) Math.sin(angle + 0.42f));
    canvas.drawPath(head, paint);
   }
  } else if (ShapeCodec.OVAL.equals(shape.type)) {
   canvas.drawOval(new RectF(Math.min(x1, x2), Math.min(y1, y2), Math.max(x1, x2), Math.max(y1, y2)), paint);
  } else {
   canvas.drawRect(Math.min(x1, x2), Math.min(y1, y2), Math.max(x1, x2), Math.max(y1, y2), paint);
  }
  canvas.restore();
 }

 static void drawMarks(Bitmap page, ArrayList<MarkCodec.Mark> marks) {
  if (marks == null || marks.isEmpty()) return;
  Canvas canvas = new Canvas(page);
  Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
  paint.setStrokeWidth(Math.max(3f, Math.min(page.getWidth(), page.getHeight()) * 0.008f));
  paint.setStrokeCap(Paint.Cap.ROUND);
  for (MarkCodec.Mark m : marks) drawMark(canvas, paint, m, page.getWidth(), page.getHeight());
 }

 static void drawMark(Canvas canvas, Paint paint, MarkCodec.Mark m, int w, int h) {
  float x1 = m.x1 * w, y1 = m.y1 * h, x2 = m.x2 * w, y2 = m.y2 * h;
  paint.setColor(m.color);
  if ("arrow".equals(m.type)) {
   paint.setStyle(Paint.Style.STROKE);
   canvas.drawLine(x1, y1, x2, y2, paint);
   float angle = (float) Math.atan2(y2 - y1, x2 - x1);
   float len = Math.max(16f, paint.getStrokeWidth() * 4);
   Path head = new Path();
   head.moveTo(x2, y2);
   head.lineTo(x2 - len * (float) Math.cos(angle - 0.4f), y2 - len * (float) Math.sin(angle - 0.4f));
   head.moveTo(x2, y2);
   head.lineTo(x2 - len * (float) Math.cos(angle + 0.4f), y2 - len * (float) Math.sin(angle + 0.4f));
   canvas.drawPath(head, paint);
  } else if ("rect".equals(m.type)) {
   paint.setStyle(Paint.Style.STROKE);
   canvas.drawRect(Math.min(x1, x2), Math.min(y1, y2), Math.max(x1, x2), Math.max(y1, y2), paint);
  } else if ("marker".equals(m.type)) {
   paint.setStyle(Paint.Style.FILL);
   float r = Math.max(16f, Math.min(w, h) * 0.035f);
   canvas.drawCircle(x1, y1, r, paint);
   paint.setColor(Color.WHITE);
   paint.setTextAlign(Paint.Align.CENTER);
   paint.setTextSize(r * 1.15f);
   paint.setTypeface(Typeface.DEFAULT_BOLD);
   canvas.drawText(String.valueOf(m.number), x1, y1 + r * 0.38f, paint);
  } else {
   paint.setStyle(Paint.Style.STROKE);
   canvas.drawOval(new RectF(Math.min(x1, x2), Math.min(y1, y2), Math.max(x1, x2), Math.max(y1, y2)), paint);
  }
 }

 static void drawStamps(Context context, Bitmap page, ArrayList<StampCodec.Stamp> stamps) {
  if (stamps == null || stamps.isEmpty()) return;
  Canvas canvas = new Canvas(page);
  Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG | Paint.FILTER_BITMAP_FLAG);
  for (StampCodec.Stamp stamp : stamps) {
   Bitmap sig = new SignatureStore(context).load(stamp.file);
   if (sig == null) continue;
   float w = page.getWidth() * stamp.scale;
   float h = w * sig.getHeight() / Math.max(1, sig.getWidth());
   float left = stamp.x * page.getWidth() - w / 2f;
   float top = stamp.y * page.getHeight() - h / 2f;
   canvas.drawBitmap(sig, null, new RectF(left, top, left + w, top + h), paint);
   if (stamp.date != null && !stamp.date.isEmpty()) {
    paint.setColor(0xFF222222);
    paint.setTextSize(Math.max(12f, h * 0.22f));
    paint.setTextAlign(Paint.Align.CENTER);
    canvas.drawText(stamp.date, stamp.x * page.getWidth(), top + h + paint.getTextSize(), paint);
   }
   sig.recycle();
  }
 }

 static void drawCaption(Bitmap page, ReportStore.Photo photo) {
  if (photo.caption == null || photo.caption.trim().isEmpty()) return;
  Canvas canvas = new Canvas(page);
  Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
  paint.setColor(photo.captionColor);
  paint.setTextAlign(Paint.Align.CENTER);
  paint.setTypeface(Typeface.create("sans-serif-medium", Typeface.NORMAL));
  paint.setTextSize(Math.max(12f, photo.captionSize * page.getWidth()));
  paint.setShadowLayer(Math.max(2f, paint.getTextSize() / 8f), 0, 1, 0x88000000);
  float x = photo.captionX * page.getWidth();
  float y = photo.captionY * page.getHeight() - (paint.ascent() + paint.descent()) / 2f;
  String[] lines = photo.caption.split("\n");
  float line = paint.getTextSize() * 1.2f;
  float start = y - (lines.length - 1) * line / 2f;
  for (int i = 0; i < lines.length; i++) canvas.drawText(lines[i], x, start + i * line, paint);
 }

 static void drawDate(Bitmap page, String stamp) {
  Canvas canvas = new Canvas(page);
  Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
  paint.setColor(0xCC111111);
  paint.setTextSize(Math.max(14f, page.getWidth() * 0.028f));
  paint.setTextAlign(Paint.Align.RIGHT);
  canvas.drawText(stamp, page.getWidth() - 16, page.getHeight() - 16, paint);
 }

 static Rect cropRect(Bitmap original, ReportStore.Photo photo) {
  int x = Math.max(0, Math.min(original.getWidth() - 1, Math.round(photo.left * original.getWidth())));
  int y = Math.max(0, Math.min(original.getHeight() - 1, Math.round(photo.top * original.getHeight())));
  int right = Math.max(x + 1, Math.min(original.getWidth(), Math.round(photo.right * original.getWidth())));
  int bottom = Math.max(y + 1, Math.min(original.getHeight(), Math.round(photo.bottom * original.getHeight())));
  return new Rect(x, y, right, bottom);
 }

 static RectF fit(int pageW, int pageH, int imgW, int imgH) {
  float scale = Math.min((float) pageW / imgW, (float) pageH / imgH);
  float w = imgW * scale, h = imgH * scale;
  return new RectF((pageW - w) / 2f, (pageH - h) / 2f, (pageW + w) / 2f, (pageH + h) / 2f);
 }
}
