package com.photonotes;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Matrix;
import android.graphics.Paint;
import android.graphics.Rect;
import android.graphics.RectF;
import android.graphics.Typeface;
import java.io.File;
import java.util.ArrayList;

final class PageRenderer {
 static Bitmap compose(Context context, ReportStore.Photo photo, int max) {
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
  drawCaption(page, photo);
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
  Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
  paint.setStyle(Paint.Style.STROKE);
  paint.setStrokeCap(Paint.Cap.ROUND);
  paint.setStrokeJoin(Paint.Join.ROUND);
  float min = Math.min(page.getWidth(), page.getHeight());
  for (InkCodec.Stroke stroke : strokes) {
   if (stroke.points.size() < 4) continue;
   paint.setColor(stroke.color);
   paint.setStrokeWidth(Math.max(2f, stroke.width * min));
   android.graphics.Path path = new android.graphics.Path();
   path.moveTo(stroke.points.get(0) * page.getWidth(), stroke.points.get(1) * page.getHeight());
   for (int i = 2; i + 1 < stroke.points.size(); i += 2) path.lineTo(stroke.points.get(i) * page.getWidth(), stroke.points.get(i + 1) * page.getHeight());
   canvas.drawPath(path, paint);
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
