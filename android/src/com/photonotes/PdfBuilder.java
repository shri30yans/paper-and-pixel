package com.photonotes;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.RectF;
import android.graphics.Typeface;
import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.IOException;
import java.util.ArrayList;

final class PdfBuilder {
 static File create(Context context, ReportStore.Report report) throws Exception {
  String preset = report.exportPreset == null ? ExportPreset.ORIGINAL : report.exportPreset;
  int quality = ExportPreset.startQuality(preset);
  int maxSide = ExportPreset.startMaxSide(preset);
  File file = new File(context.getFilesDir(), "report_" + report.id + ".pdf");
  for (int attempt = 0; attempt < 8; attempt++) {
   write(context, report, file, quality, maxSide);
   if (!ExportPreset.needsShrink(preset, file.length())) break;
   quality = ExportPreset.nextQuality(quality);
   maxSide = ExportPreset.nextMaxSide(maxSide);
  }
  return file;
 }

 private static void write(Context context, ReportStore.Report report, File file, int quality, int maxSide) throws Exception {
  ArrayList<byte[]> pages = new ArrayList<>();
  ArrayList<Boolean> orientations = new ArrayList<>();
  if (report.includeCover) addTextPage(coverLines(report), pages, orientations, quality);
  int photoIndex = 0;
  while (photoIndex < report.photos.size()) {
   addDividerIfNeeded(report, photoIndex, pages, orientations, quality);
   ReportStore.Photo photo = report.photos.get(photoIndex);
   if ("id_front".equals(photo.kind) && photoIndex + 1 < report.photos.size() && "id_back".equals(report.photos.get(photoIndex + 1).kind)) {
    renderIdCard(context, photo, report.photos.get(photoIndex + 1), report, pages, orientations, quality, maxSide);
    photoIndex += 2;
    continue;
   }
   if (report.layout == 2 || report.layout == 4) {
    int take = Math.min(report.layout, report.photos.size() - photoIndex);
    renderGrid(context, report, photoIndex, take, pages, orientations, quality, maxSide);
    photoIndex += take;
   } else {
    render(context, photo, report, pages, orientations, quality, maxSide, pages.size() + 1);
    photoIndex++;
   }
  }
  boolean[] landscape = new boolean[orientations.size()];
  for (int i = 0; i < landscape.length; i++) landscape[i] = orientations.get(i);
  String error = MainActivity.writePdf(file.getAbsolutePath(), pages.toArray(new byte[0][]), landscape);
  if (error != null) throw new IOException(error);
 }

 static void render(Context context, ReportStore.Photo p, ReportStore.Report report, ArrayList<byte[]> pages, ArrayList<Boolean> orientations, int quality, int maxSide, int pageNumber) throws Exception {
  Bitmap composed = PageRenderer.compose(context, p, maxSide, report.dateStamp);
  if (composed == null) throw new IOException("A photo could not be opened. Remove it and add it again.");
  boolean wide = composed.getWidth() > composed.getHeight();
  int pageWidth = wide ? 1684 : 1190, pageHeight = wide ? 1190 : 1684;
  Bitmap page = Bitmap.createBitmap(pageWidth, pageHeight, Bitmap.Config.ARGB_8888);
  Canvas canvas = new Canvas(page);
  canvas.drawColor(Color.WHITE);
  canvas.drawBitmap(composed, null, PageRenderer.fit(pageWidth, pageHeight, composed.getWidth(), composed.getHeight()), new Paint(Paint.ANTI_ALIAS_FLAG | Paint.FILTER_BITMAP_FLAG));
  if (report.pageNumbers) drawPageNumber(canvas, pageWidth, pageHeight, pageNumber);
  compress(page, quality, pages, orientations, wide);
  composed.recycle();
 }

 private static void renderGrid(Context context, ReportStore.Report report, int start, int count, ArrayList<byte[]> pages, ArrayList<Boolean> orientations, int quality, int maxSide) throws Exception {
  int pageWidth = 1190, pageHeight = 1684;
  Bitmap page = Bitmap.createBitmap(pageWidth, pageHeight, Bitmap.Config.ARGB_8888);
  Canvas canvas = new Canvas(page);
  canvas.drawColor(Color.WHITE);
  int cols = report.layout == 4 ? 2 : 1;
  int rows = report.layout == 4 ? 2 : 2;
  float cellW = pageWidth / (float) cols, cellH = (pageHeight - 40) / (float) rows;
  Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG | Paint.FILTER_BITMAP_FLAG);
  for (int i = 0; i < count; i++) {
   Bitmap composed = PageRenderer.compose(context, report.photos.get(start + i), maxSide, report.dateStamp);
   if (composed == null) continue;
   int col = i % cols, row = i / cols;
   RectF cell = new RectF(col * cellW + 16, row * cellH + 16, (col + 1) * cellW - 16, (row + 1) * cellH - 16);
   canvas.drawBitmap(composed, null, fitInside(cell, composed.getWidth(), composed.getHeight()), paint);
   composed.recycle();
  }
  if (report.pageNumbers) drawPageNumber(canvas, pageWidth, pageHeight, pages.size() + 1);
  compress(page, quality, pages, orientations, false);
 }

 private static void renderIdCard(Context context, ReportStore.Photo front, ReportStore.Photo back, ReportStore.Report report, ArrayList<byte[]> pages, ArrayList<Boolean> orientations, int quality, int maxSide) throws Exception {
  Bitmap a = PageRenderer.compose(context, front, maxSide, report.dateStamp);
  Bitmap b = PageRenderer.compose(context, back, maxSide, report.dateStamp);
  if (a == null || b == null) {
   Bitmaps.recycle(a); Bitmaps.recycle(b);
   throw new IOException("An ID card photo could not be opened.");
  }
  int pageWidth = 1190, pageHeight = 1684;
  Bitmap page = Bitmap.createBitmap(pageWidth, pageHeight, Bitmap.Config.ARGB_8888);
  Canvas canvas = new Canvas(page);
  canvas.drawColor(Color.WHITE);
  Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG | Paint.FILTER_BITMAP_FLAG);
  canvas.drawBitmap(a, null, fitInside(new RectF(80, 80, 1110, 800), a.getWidth(), a.getHeight()), paint);
  canvas.drawBitmap(b, null, fitInside(new RectF(80, 860, 1110, 1580), b.getWidth(), b.getHeight()), paint);
  if (report.pageNumbers) drawPageNumber(canvas, pageWidth, pageHeight, pages.size() + 1);
  compress(page, quality, pages, orientations, false);
  a.recycle(); b.recycle();
 }

 private static void addDividerIfNeeded(ReportStore.Report report, int photoIndex, ArrayList<byte[]> pages, ArrayList<Boolean> orientations, int quality) {
  if (report.dividers == null || report.dividers.isEmpty()) return;
  for (String part : report.dividers.split("\\|")) {
   String[] bits = part.split(":", 2);
   if (bits.length == 2) {
    try {
     if (Integer.parseInt(bits[0]) == photoIndex) addTextPage(new String[]{bits[1]}, pages, orientations, quality);
    } catch (NumberFormatException ignored) {}
   }
  }
 }

 private static String[] coverLines(ReportStore.Report report) {
  return new String[]{
    report.coverTitle.trim().isEmpty() ? (report.title.trim().isEmpty() ? "Document" : report.title) : report.coverTitle,
    report.coverPlace, report.coverAuthor, report.coverDate
  };
 }

 private static void addTextPage(String[] lines, ArrayList<byte[]> pages, ArrayList<Boolean> orientations, int quality) {
  Bitmap page = Bitmap.createBitmap(1190, 1684, Bitmap.Config.ARGB_8888);
  Canvas canvas = new Canvas(page);
  canvas.drawColor(Color.WHITE);
  Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
  paint.setColor(Color.rgb(22, 36, 47));
  paint.setTextAlign(Paint.Align.CENTER);
  paint.setTypeface(Typeface.create("sans-serif-medium", Typeface.NORMAL));
  float y = 620;
  for (int i = 0; i < lines.length; i++) {
   if (lines[i] == null || lines[i].trim().isEmpty()) continue;
   paint.setTextSize(i == 0 ? 54 : 32);
   canvas.drawText(lines[i], 595, y, paint);
   y += i == 0 ? 80 : 52;
  }
  compress(page, quality, pages, orientations, false);
 }

 private static void drawPageNumber(Canvas canvas, int w, int h, int number) {
  Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
  paint.setColor(0xFF555555);
  paint.setTextAlign(Paint.Align.CENTER);
  paint.setTextSize(28);
  canvas.drawText(String.valueOf(number), w / 2f, h - 28, paint);
 }

 private static RectF fitInside(RectF box, int imgW, int imgH) {
  float scale = Math.min(box.width() / imgW, box.height() / imgH);
  float w = imgW * scale, h = imgH * scale;
  return new RectF(box.centerX() - w / 2f, box.centerY() - h / 2f, box.centerX() + w / 2f, box.centerY() + h / 2f);
 }

 private static void compress(Bitmap page, int quality, ArrayList<byte[]> pages, ArrayList<Boolean> orientations, boolean wide) {
  ByteArrayOutputStream bytes = new ByteArrayOutputStream();
  page.compress(Bitmap.CompressFormat.JPEG, quality, bytes);
  pages.add(bytes.toByteArray());
  orientations.add(wide);
  page.recycle();
 }
}
