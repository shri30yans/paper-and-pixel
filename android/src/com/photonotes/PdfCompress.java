package com.photonotes;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.pdf.PdfRenderer;
import android.os.ParcelFileDescriptor;
import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.IOException;
import java.util.ArrayList;

/** Rebuilds a PDF from rendered pages so an existing file can be compressed offline. */
final class PdfCompress {
 static File compress(Context context, File source, String preset) throws Exception {
  ParcelFileDescriptor fd = ParcelFileDescriptor.open(source, ParcelFileDescriptor.MODE_READ_ONLY);
  try (PdfRenderer renderer = new PdfRenderer(fd)) {
   if (renderer.getPageCount() <= 0) throw new IOException("That PDF has no pages.");
   int quality = ExportPreset.startQuality(preset);
   int maxSide = ExportPreset.startMaxSide(preset);
   File out = new File(context.getFilesDir(), "compressed.pdf");
   for (int attempt = 0; attempt < 8; attempt++) {
    write(renderer, out, quality, maxSide);
    if (!ExportPreset.needsShrink(preset, out.length())) break;
    quality = ExportPreset.nextQuality(quality);
    maxSide = ExportPreset.nextMaxSide(maxSide);
   }
   return out;
  } finally {
   fd.close();
  }
 }

 private static void write(PdfRenderer renderer, File out, int quality, int maxSide) throws Exception {
  ArrayList<byte[]> pages = new ArrayList<>();
  ArrayList<Boolean> orientations = new ArrayList<>();
  for (int i = 0; i < renderer.getPageCount(); i++) {
   try (PdfRenderer.Page page = renderer.openPage(i)) {
    float scale = maxSide / (float) Math.max(page.getWidth(), page.getHeight());
    int w = Math.max(1, Math.round(page.getWidth() * scale));
    int h = Math.max(1, Math.round(page.getHeight() * scale));
    Bitmap bitmap = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888);
    bitmap.eraseColor(0xFFFFFFFF);
    page.render(bitmap, null, null, PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY);
    ByteArrayOutputStream bytes = new ByteArrayOutputStream();
    bitmap.compress(Bitmap.CompressFormat.JPEG, quality, bytes);
    pages.add(bytes.toByteArray());
    orientations.add(w > h);
    bitmap.recycle();
   }
  }
  boolean[] landscape = new boolean[orientations.size()];
  for (int i = 0; i < landscape.length; i++) landscape[i] = orientations.get(i);
  String error = MainActivity.writePdf(out.getAbsolutePath(), pages.toArray(new byte[0][]), landscape);
  if (error != null) throw new IOException(error);
 }
}
