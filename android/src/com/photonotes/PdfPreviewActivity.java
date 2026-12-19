package com.photonotes;

import android.app.Activity;
import android.content.Intent;
import android.graphics.Bitmap;
import android.graphics.Color;
import android.graphics.pdf.PdfRenderer;
import android.net.Uri;
import android.os.Bundle;
import android.os.ParcelFileDescriptor;
import android.view.Gravity;
import android.view.View;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;
import java.io.File;
import java.io.FileInputStream;
import java.io.OutputStream;

public class PdfPreviewActivity extends Activity {
 private static final int SAVE = 4;
 private PdfRenderer renderer;
 private ParcelFileDescriptor fd;
 private ZoomImageView image;
 private TextView pageLabel;
 private int page;
 private Bitmap current;

 @Override public void onCreate(Bundle state) {
  super.onCreate(state);
  try {
   fd = ParcelFileDescriptor.open(new File(getFilesDir(), getIntent().getStringExtra("file")), ParcelFileDescriptor.MODE_READ_ONLY);
   renderer = new PdfRenderer(fd);
  } catch (Exception e) {
   Toast.makeText(this, "Could not open PDF preview", Toast.LENGTH_LONG).show();
   finish();
   return;
  }
  FrameLayout root = new FrameLayout(this);
  root.setBackgroundColor(Color.BLACK);
  setContentView(root);
  Ui.darkBars(this, root);

  image = new ZoomImageView(this);
  image.setPageSwipeListener(delta -> showPage(page + delta));
  FrameLayout.LayoutParams ip = new FrameLayout.LayoutParams(-1, -1);
  ip.topMargin = Ui.dp(this, 64);
  ip.bottomMargin = Ui.dp(this, 88);
  root.addView(image, ip);

  View back = Icons.chrome(this, Icons.BACK, this::finish);
  back.setContentDescription("Back");
  FrameLayout.LayoutParams bp = new FrameLayout.LayoutParams(Ui.dp(this, 44), Ui.dp(this, 44), Gravity.TOP | Gravity.LEFT);
  bp.setMargins(Ui.dp(this, 8), Ui.dp(this, 10), 0, 0);
  root.addView(back, bp);

  pageLabel = Ui.pill(this, "");
  FrameLayout.LayoutParams lp = new FrameLayout.LayoutParams(-2, -2, Gravity.TOP | Gravity.CENTER_HORIZONTAL);
  lp.topMargin = Ui.dp(this, 16);
  root.addView(pageLabel, lp);

  LinearLayout bar = Ui.row(this);
  bar.setPadding(Ui.dp(this, 12), 0, Ui.dp(this, 12), Ui.dp(this, 16));
  View save = actionPill("Save", Icons.SAVE, Ui.RAIL, Color.WHITE, this::savePdf);
  LinearLayout.LayoutParams saveLp = new LinearLayout.LayoutParams(0, Ui.dp(this, 52), 0.9f);
  saveLp.rightMargin = Ui.dp(this, 8);
  bar.addView(save, saveLp);
  View compress = actionPill("Compress", Icons.COMPRESS, Ui.RAIL, Color.WHITE, this::compressShare);
  compress.setContentDescription("Compress & Share");
  LinearLayout.LayoutParams compressLp = new LinearLayout.LayoutParams(0, Ui.dp(this, 52), 1.25f);
  compressLp.rightMargin = Ui.dp(this, 8);
  bar.addView(compress, compressLp);
  View share = actionPill("Share PDF", Icons.SHARE, Ui.ACCENT, Color.WHITE, this::share);
  bar.addView(share, new LinearLayout.LayoutParams(0, Ui.dp(this, 52), 1.3f));
  root.addView(bar, new FrameLayout.LayoutParams(-1, -2, Gravity.BOTTOM));

  showPage(state == null ? 0 : state.getInt("page", 0));
 }

 private View actionPill(String label, int icon, int bg, int fg, Runnable action) {
  LinearLayout box = Ui.row(this);
  box.setGravity(Gravity.CENTER);
  if (bg == Ui.ACCENT) box.setBackground(Ui.shape(this, bg, 14));
  else box.setBackground(Ui.glass(this, 14));
  box.setPadding(Ui.dp(this, 8), 0, Ui.dp(this, 8), 0);
  box.addView(new Icons.IconView(this, icon, fg), new LinearLayout.LayoutParams(Ui.dp(this, 18), Ui.dp(this, 18)));
  TextView t = Ui.light(this, label, 13, true);
  t.setSingleLine(true);
  t.setEllipsize(null);
  t.setTextColor(fg);
  t.setPadding(Ui.dp(this, 6), 0, 0, 0);
  box.addView(t);
  box.setOnClickListener(v -> action.run());
  box.setContentDescription(label);
  box.setClickable(true);
  box.setFocusable(true);
  return box;
 }

 void showPage(int number) {
  if (renderer == null || number < 0 || number >= renderer.getPageCount()) return;
  page = number;
  try (PdfRenderer.Page p = renderer.openPage(page)) {
   float scale = 1684f / Math.max(p.getWidth(), p.getHeight());
   Bitmap b = Bitmap.createBitmap(Math.round(p.getWidth() * scale), Math.round(p.getHeight() * scale), Bitmap.Config.ARGB_8888);
   b.eraseColor(Color.WHITE);
   p.render(b, null, null, PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY);
   image.setImageBitmap(b);
   Bitmaps.replace(current, b);
   current = b;
  }
  pageLabel.setText((page + 1) + "/" + renderer.getPageCount());
 }

 void share() { shareFile(getIntent().getStringExtra("file")); }

 void shareFile(String name) {
  Intent i = new Intent(Intent.ACTION_SEND);
  i.setType("application/pdf");
  i.putExtra(Intent.EXTRA_STREAM, Uri.parse("content://" + getPackageName() + ".files/" + name));
  i.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
  startActivity(Intent.createChooser(i, "Share PDF"));
 }

 void compressShare() {
  ExportSheet.show(this, this::runCompress);
 }

 void runCompress(String preset) {
  Toast.makeText(this, "Compressing " + ExportPreset.label(preset) + " PDF…", Toast.LENGTH_SHORT).show();
  String reportId = getIntent().getStringExtra("report");
  String file = getIntent().getStringExtra("file");
  new Thread(() -> {
   try {
    File pdf;
    if (reportId != null) {
     ReportStore store = new ReportStore(this);
     ReportStore.Report report = store.find(reportId);
     if (report == null) throw new java.io.IOException("Document missing");
     report.exportPreset = preset;
     store.save();
     pdf = PdfBuilder.create(this, report);
    } else {
     pdf = PdfCompress.compress(this, new File(getFilesDir(), file), preset);
    }
    File ready = pdf;
    runOnUiThread(() -> { if (!isFinishing()) shareFile(ready.getName()); });
   } catch (Exception e) {
    runOnUiThread(() -> { if (!isFinishing()) Toast.makeText(this, "Could not compress PDF.", Toast.LENGTH_LONG).show(); });
   }
  }).start();
 }

 void savePdf() {
  Intent i = new Intent(Intent.ACTION_CREATE_DOCUMENT);
  i.addCategory(Intent.CATEGORY_OPENABLE);
  i.setType("application/pdf");
  i.putExtra(Intent.EXTRA_TITLE, suggestedName());
  startActivityForResult(i, SAVE);
 }

 String suggestedName() {
  String name = getIntent().getStringExtra("name");
  if (name == null || name.trim().isEmpty()) name = getIntent().getStringExtra("file");
  if (name == null || name.trim().isEmpty()) name = "document.pdf";
  name = name.replaceAll("[\\\\/:*?\"<>|]", " ").replaceAll("\\s+", " ").trim();
  if (name.isEmpty()) name = "document.pdf";
  return name.toLowerCase().endsWith(".pdf") ? name : name + ".pdf";
 }

 @Override protected void onActivityResult(int request, int result, Intent data) {
  super.onActivityResult(request, result, data);
  if (request != SAVE) return;
  if (result != RESULT_OK || data == null || data.getData() == null) return;
  Uri dest = data.getData();
  File src = new File(getFilesDir(), getIntent().getStringExtra("file"));
  try (FileInputStream in = new FileInputStream(src); OutputStream out = getContentResolver().openOutputStream(dest)) {
   if (out == null) throw new java.io.IOException("Could not open destination");
   byte[] buf = new byte[8192];
   int n;
   while ((n = in.read(buf)) > 0) out.write(buf, 0, n);
   out.flush();
   Toast.makeText(this, "PDF saved", Toast.LENGTH_SHORT).show();
  } catch (Exception e) {
   Toast.makeText(this, "Could not save PDF. Please try again.", Toast.LENGTH_LONG).show();
  }
 }

 @Override protected void onSaveInstanceState(Bundle b) { b.putInt("page", page); super.onSaveInstanceState(b); }

 @Override protected void onDestroy() {
  if (image != null) image.setImageBitmap(null);
  if (renderer != null) { renderer.close(); renderer = null; }
  try { if (fd != null) fd.close(); } catch (Exception ignored) {}
  fd = null;
  Bitmaps.recycle(current);
  current = null;
  super.onDestroy();
 }
}
