package com.photonotes;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.IOException;
import java.util.ArrayList;

final class PdfBuilder {
 static File create(Context context, ReportStore.Report report) throws Exception {
  ArrayList<byte[]> pages = new ArrayList<>();
  ArrayList<Boolean> orientations = new ArrayList<>();
  for (ReportStore.Photo p : report.photos) render(context, p, pages, orientations);
  boolean[] landscape = new boolean[orientations.size()];
  for (int i = 0; i < landscape.length; i++) landscape[i] = orientations.get(i);
  File file = new File(context.getFilesDir(), "report_" + report.id + ".pdf");
  String error = MainActivity.writePdf(file.getAbsolutePath(), pages.toArray(new byte[0][]), landscape);
  if (error != null) throw new IOException(error);
  return file;
 }

 static void render(Context context, ReportStore.Photo p, ArrayList<byte[]> pages, ArrayList<Boolean> orientations) throws Exception {
  Bitmap composed = PageRenderer.compose(context, p, 1800);
  if (composed == null) throw new IOException("A photo could not be opened. Remove it and add it again.");
  boolean wide = composed.getWidth() > composed.getHeight();
  int pageWidth = wide ? 1684 : 1190, pageHeight = wide ? 1190 : 1684;
  Bitmap page = Bitmap.createBitmap(pageWidth, pageHeight, Bitmap.Config.ARGB_8888);
  Canvas canvas = new Canvas(page);
  canvas.drawColor(Color.WHITE);
  canvas.drawBitmap(composed, null, PageRenderer.fit(pageWidth, pageHeight, composed.getWidth(), composed.getHeight()), new Paint(Paint.ANTI_ALIAS_FLAG | Paint.FILTER_BITMAP_FLAG));
  ByteArrayOutputStream bytes = new ByteArrayOutputStream();
  page.compress(Bitmap.CompressFormat.JPEG, 90, bytes);
  pages.add(bytes.toByteArray());
  orientations.add(wide);
  page.recycle();
  composed.recycle();
 }
}
