package com.photonotes;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.Intent;
import android.graphics.Color;
import android.os.Bundle;
import android.view.Gravity;
import android.view.View;
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.HorizontalScrollView;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;
import java.io.File;

public class MainActivity extends Activity {
 static { System.loadLibrary("photo_notes"); }
 static native String writePdf(String path, byte[][] pages, boolean[] landscape);
 static native String unlockPdf(String input, String output, String password);
 private static final int CAMERA = 1, REVIEW = 3, UNLOCK = 5, IMPORT = 6, COMPRESS_PDF = 7;
 private ReportStore store;
 private ReportStore.Report report;
 private boolean generating;

 int dp(int n) { return Ui.dp(this, n); }

 @Override public void onCreate(Bundle state) {
  super.onCreate(state);
  try { clearOldDraft(); store = new ReportStore(this); }
  catch (Exception e) {
   new AlertDialog.Builder(this).setMessage("Could not open documents. Your data has not been changed.").setPositiveButton("Close", (d, w) -> finish()).show();
   return;
  }
  String id = state != null ? state.getString("report") : null;
  report = id == null ? null : store.find(id);
  if (report == null) {
   home();
   if (state == null && getPreferences(0).getBoolean("camera_first", false)) cameraFirst();
  } else openReport(report);
 }

 @Override protected void onResume() {
  super.onResume();
  if (store == null) return;
  try { store.reload(); } catch (Exception ignored) {}
  if (report != null) {
   report = store.find(report.id);
   if (report == null) home();
  } else home();
 }

 void clearOldDraft() throws Exception {
  android.content.SharedPreferences prefs = getPreferences(0);
  if (prefs.getBoolean("legacy_removed", false)) return;
  org.json.JSONArray old = new org.json.JSONArray(prefs.getString("photos", "[]"));
  for (int i = 0; i < old.length(); i++) {
   String file = new File(old.getJSONObject(i).optString("file")).getName();
   if (file.startsWith("photo_")) new File(getFilesDir(), file).delete();
  }
  String pending = prefs.getString("pending", "");
  if (pending.startsWith("photo_")) new File(getFilesDir(), new File(pending).getName()).delete();
  new File(getFilesDir(), "Photo-Notes.pdf").delete();
  if (!prefs.edit().remove("photos").remove("title").remove("pending").putBoolean("legacy_removed", true).commit()) throw new java.io.IOException("Could not clear old draft");
 }

 boolean persist() {
  try { store.save(); return true; }
  catch (Exception e) { message("Could not save document. Please try again."); return false; }
 }

 void home() {
  report = null;
  FrameLayout root = new FrameLayout(this);
  root.setBackgroundColor(Ui.PAPER);
  setContentView(root);
  Ui.lightBars(this, root);

  LinearLayout page = Ui.column(this);
  page.setPadding(0, dp(18), 0, dp(18));
  root.addView(page, Ui.match());

  LinearLayout header = Ui.row(this);
  header.setPadding(dp(20), 0, dp(20), 0);
  page.addView(header);
  LinearLayout titles = Ui.column(this);
  header.addView(titles, new LinearLayout.LayoutParams(0, -2, 1));
  titles.addView(Ui.text(this, "PDF Maker", 26, true));
  titles.addView(Ui.text(this, "Scan, edit, and share documents.", 13, false));
  View prefs = Icons.button(this, Icons.SETTINGS, Ui.INK, 44, this::launchOptions);
  prefs.setContentDescription("Settings");
  header.addView(prefs, new LinearLayout.LayoutParams(dp(44), dp(44)));

  HorizontalScrollView ops = new HorizontalScrollView(this);
  ops.setHorizontalScrollBarEnabled(false);
  ops.setClipToPadding(false);
  ops.setPadding(dp(20), 0, dp(20), 0);
  LinearLayout strip = Ui.row(this);
  strip.addView(opCard("Scan", Icons.CAMERA, 0xFFE8F1FF, Ui.ACCENT, this::createDoc));
  strip.addView(opCard("Import", Icons.IMPORT, 0xFFEFF8F1, 0xFF2E7D32, this::importPhotos));
  strip.addView(opCard("Unlock PDF", Icons.UNLOCK, 0xFFFFF4E5, 0xFFEF6C00, this::unlockPdf));
  strip.addView(opCard("Card Scan", Icons.DOC, 0xFFF3EEFF, 0xFF6A1B9A, this::cardScan));
  strip.addView(opCard("Compress PDF", Icons.COMPRESS, 0xFFFFEBEE, 0xFFC62828, this::compressPick));
  ops.addView(strip);
  LinearLayout.LayoutParams opsLp = new LinearLayout.LayoutParams(-1, -2);
  opsLp.topMargin = dp(16);
  page.addView(ops, opsLp);

  ScrollView sc = new ScrollView(this);
  LinearLayout.LayoutParams scLp = new LinearLayout.LayoutParams(-1, 0, 1);
  scLp.topMargin = dp(16);
  page.addView(sc, scLp);
  LinearLayout items = Ui.column(this);
  items.setPadding(dp(20), 0, dp(20), dp(88));
  sc.setClipToPadding(false);
  sc.addView(items);

  if (store.reports.isEmpty()) {
   LinearLayout empty = Ui.column(this);
   empty.setGravity(Gravity.CENTER);
   empty.setPadding(dp(20), dp(48), dp(20), dp(48));
   empty.addView(new Icons.IconView(this, Icons.DOC, Ui.MUTED, 28), new LinearLayout.LayoutParams(dp(40), dp(40)));
   TextView msg = Ui.text(this, "No documents yet.\nTap + to scan your first page.", 16, false);
   msg.setGravity(Gravity.CENTER);
   msg.setPadding(0, dp(12), 0, 0);
   empty.addView(msg);
   items.addView(empty);
  } else {
   for (ReportStore.Report item : store.reports) addReport(items, item);
  }

  View add = Icons.fab(this, this::createDoc);
  add.setContentDescription("New document");
  FrameLayout.LayoutParams fab = new FrameLayout.LayoutParams(dp(56), dp(56), Gravity.BOTTOM | Gravity.RIGHT);
  fab.setMargins(0, 0, dp(20), dp(20));
  root.addView(add, fab);
 }

 View opCard(String label, int icon, int tint, int accent, Runnable action) {
  LinearLayout card = Ui.column(this);
  card.setGravity(Gravity.CENTER_HORIZONTAL);
  card.setPadding(dp(10), dp(12), dp(10), dp(10));
  card.setBackground(Ui.stroke(this, Color.WHITE, Ui.LINE, 16, 1));
  View bubble = Icons.circle(this, icon, tint, accent, 40, action);
  card.addView(bubble, new LinearLayout.LayoutParams(dp(40), dp(40)));
  TextView t = Ui.text(this, label, 12, true);
  t.setGravity(Gravity.CENTER);
  t.setSingleLine(true);
  t.setPadding(0, dp(8), 0, 0);
  card.addView(t);
  card.setOnClickListener(v -> action.run());
  card.setContentDescription(label);
  card.setClickable(true);
  LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(dp(92), -2);
  lp.rightMargin = dp(10);
  card.setLayoutParams(lp);
  return card;
 }

 void importPhotos() {
  report = store.create();
  persist();
  Intent i = new Intent(Intent.ACTION_OPEN_DOCUMENT);
  i.setType("image/*");
  i.addCategory(Intent.CATEGORY_OPENABLE);
  i.putExtra(Intent.EXTRA_ALLOW_MULTIPLE, true);
  startActivityForResult(i, IMPORT);
 }

 void cardScan() {
  report = store.create();
  persist();
  Intent i = new Intent(this, CameraActivity.class);
  i.putExtra("report", report.id);
  i.putExtra("mode", "card");
  startActivityForResult(i, CAMERA);
 }

 void compressPick() {
  if (store.reports.isEmpty()) { pickPdfToCompress(); return; }
  String[] labels = new String[store.reports.size() + 1];
  for (int i = 0; i < store.reports.size(); i++) {
   ReportStore.Report item = store.reports.get(i);
   labels[i] = item.title.trim().isEmpty() ? "Untitled document" : item.title;
  }
  labels[labels.length - 1] = "Choose a PDF file";
  new AlertDialog.Builder(this).setTitle("Compress PDF").setItems(labels, (d, which) -> {
   if (which == labels.length - 1) pickPdfToCompress();
   else compressReport(store.reports.get(which));
  }).show();
 }

 void pickPdfToCompress() {
  Intent i = new Intent(Intent.ACTION_OPEN_DOCUMENT);
  i.setType("application/pdf");
  i.addCategory(Intent.CATEGORY_OPENABLE);
  startActivityForResult(i, COMPRESS_PDF);
 }

 void compressReport(ReportStore.Report item) {
  ExportSheet.show(this, preset -> {
   item.exportPreset = preset;
   persist();
   message("Compressing " + ExportPreset.label(preset) + " PDF…");
   new Thread(() -> {
    try {
     File pdf = PdfBuilder.create(this, item);
     runOnUiThread(() -> sharePdf(pdf.getName()));
    } catch (Exception e) {
     runOnUiThread(() -> message("Could not compress that document."));
    }
   }).start();
  });
 }

 void sharePdf(String name) {
  Intent i = new Intent(Intent.ACTION_SEND);
  i.setType("application/pdf");
  i.putExtra(Intent.EXTRA_STREAM, android.net.Uri.parse("content://" + getPackageName() + ".files/" + name));
  i.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
  startActivity(Intent.createChooser(i, "Share PDF"));
 }

 void addReport(LinearLayout items, ReportStore.Report item) {
  LinearLayout row = Ui.row(this);
  row.setPadding(dp(12), dp(12), dp(10), dp(12));
  row.setBackground(Ui.stroke(this, Color.WHITE, Ui.LINE, 16, 1));
  LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(-1, -2);
  p.setMargins(0, 0, 0, dp(10));
  items.addView(row, p);

  ImageView thumb = new ImageView(this);
  thumb.setScaleType(ImageView.ScaleType.CENTER_CROP);
  thumb.setBackground(Ui.shape(this, Ui.LINE, 10));
  if (!item.photos.isEmpty()) thumb.setImageBitmap(PageRenderer.compose(this, item.photos.get(0), 180));
  row.addView(thumb, new LinearLayout.LayoutParams(dp(58), dp(74)));

  LinearLayout info = Ui.column(this);
  info.setPadding(dp(12), 0, 0, 0);
  row.addView(info, new LinearLayout.LayoutParams(0, -2, 1));
  info.addView(Ui.text(this, item.title.trim().isEmpty() ? "Untitled document" : item.title, 16, true));
  TextView meta = Ui.text(this, item.photos.size() + (item.photos.size() == 1 ? " page" : " pages"), 13, false);
  meta.setPadding(0, dp(2), 0, 0);
  info.addView(meta);
  row.setOnClickListener(v -> openReport(item));
  row.setOnLongClickListener(v -> { rename(item); return true; });

  View preview = Icons.compact(this, Icons.DOC, Ui.ACCENT, () -> { report = item; preview(); });
  preview.setContentDescription("Preview PDF");
  LinearLayout.LayoutParams previewLp = new LinearLayout.LayoutParams(dp(38), dp(38));
  previewLp.rightMargin = dp(6);
  row.addView(preview, previewLp);
  View del = Icons.compact(this, Icons.DELETE, Ui.MUTED, () -> confirmDelete(item));
  del.setContentDescription("Delete document");
  row.addView(del, new LinearLayout.LayoutParams(dp(38), dp(38)));
 }

 void confirmDelete(ReportStore.Report item) {
  new AlertDialog.Builder(this).setTitle("Delete document?").setMessage("This removes the document and its pages.").setNegativeButton("Cancel", null).setPositiveButton("Delete", (d, w) -> {
   for (ReportStore.Photo photo : item.photos) deletePhoto(photo);
   new File(getFilesDir(), "report_" + item.id + ".pdf").delete();
   store.reports.remove(item);
   persist();
   home();
  }).show();
 }

 void rename(ReportStore.Report item) {
  EditText input = new EditText(this);
  input.setSingleLine();
  input.setHint("Document title");
  input.setText(item.title);
  new AlertDialog.Builder(this).setTitle("Rename document").setView(input).setNegativeButton("Cancel", null).setPositiveButton("Save", (d, w) -> {
   item.title = input.getText().toString();
   persist();
   home();
  }).show();
 }

 void cameraFirst() {
  if (!store.reports.isEmpty() && store.reports.get(0).photos.isEmpty()) report = store.reports.get(0);
  else { report = store.create(); persist(); }
  camera();
 }

 void launchOptions() {
  boolean on = getPreferences(0).getBoolean("camera_first", false);
  new AlertDialog.Builder(this).setTitle("Launch").setMessage(on ? "The app currently opens the camera first." : "Open the camera automatically when PDF Maker starts?").setNegativeButton(on ? "Use home" : "Not now", (d, w) -> getPreferences(0).edit().putBoolean("camera_first", false).apply()).setPositiveButton(on ? "Keep camera" : "Open camera first", (d, w) -> getPreferences(0).edit().putBoolean("camera_first", true).apply()).show();
 }

 void unlockPdf() {
  Intent i = new Intent(Intent.ACTION_OPEN_DOCUMENT);
  i.setType("application/pdf");
  i.addCategory(Intent.CATEGORY_OPENABLE);
  startActivityForResult(i, UNLOCK);
 }

 void handleUnlock(android.net.Uri uri) {
  String source = "unlock_src.pdf";
  try (java.io.InputStream in = getContentResolver().openInputStream(uri); java.io.OutputStream out = openFileOutput(source, 0)) {
   if (in == null) throw new java.io.IOException();
   byte[] b = new byte[16384]; int n;
   while ((n = in.read(b)) != -1) out.write(b, 0, n);
  } catch (Exception e) { message("Could not open that PDF."); return; }
  EditText input = new EditText(this);
  input.setHint("PDF password");
  input.setInputType(android.text.InputType.TYPE_CLASS_TEXT | android.text.InputType.TYPE_TEXT_VARIATION_PASSWORD);
  new AlertDialog.Builder(this).setTitle("Remove password").setView(input).setNegativeButton("Cancel", null).setPositiveButton("Unlock", (d, w) -> runUnlock(source, input.getText().toString())).show();
 }

 void runUnlock(String source, String password) {
  message("Unlocking PDF…");
  new Thread(() -> {
   String output = "unlocked.pdf";
   String result = unlockPdf(new File(getFilesDir(), source).getAbsolutePath(), new File(getFilesDir(), output).getAbsolutePath(), password);
   runOnUiThread(() -> {
    if (result == null || result.startsWith("error:")) {
     String err = result == null ? "Could not unlock that PDF." : result.substring(6);
     message("Wrong password".equals(err) ? "That password is not correct." : err);
     return;
    }
    if ("already".equals(result)) message("This PDF is already unlocked.");
    else message("Password removed.");
    Intent preview = new Intent(this, PdfPreviewActivity.class);
    preview.putExtra("file", output);
    preview.putExtra("name", "unlocked.pdf");
    startActivity(preview);
   });
  }).start();
 }

 static String pdfName(ReportStore.Report item) {
  String title = item == null || item.title == null ? "" : item.title.trim();
  if (title.isEmpty()) title = "document";
  title = title.replaceAll("[\\\\/:*?\"<>|]", " ").replaceAll("\\s+", " ").trim();
  if (title.isEmpty()) title = "document";
  return title.toLowerCase().endsWith(".pdf") ? title : title + ".pdf";
 }

 void createDoc() {
  report = store.create();
  persist();
  camera();
 }

 void openReport(ReportStore.Report item) {
  report = item;
  if (item.photos.isEmpty()) camera();
  else review(0);
 }

 void camera() {
  if (report == null) return;
  Intent i = new Intent(this, CameraActivity.class);
  i.putExtra("report", report.id);
  startActivityForResult(i, CAMERA);
 }

 void review(int index) {
  Intent i = new Intent(this, ReviewActivity.class);
  i.putExtra("report", report.id);
  i.putExtra("index", index);
  startActivityForResult(i, REVIEW);
 }

 void deletePhoto(ReportStore.Photo p) {
  new File(getFilesDir(), p.file).delete();
  if (p.source != null && !p.source.equals(p.file)) new File(getFilesDir(), p.source).delete();
 }

 void preview() {
  if (report == null || report.photos.isEmpty()) { message("Add a page before previewing the PDF."); return; }
  if (generating) return;
  generating = true;
  message("Preparing preview…");
  ReportStore.Report current = report;
  new Thread(() -> {
   try {
    File f = PdfBuilder.create(this, current);
    runOnUiThread(() -> {
     generating = false;
     if (isFinishing()) return;
     Intent i = new Intent(this, PdfPreviewActivity.class);
     i.putExtra("file", f.getName());
     i.putExtra("name", pdfName(current));
     i.putExtra("report", current.id);
     startActivity(i);
    });
   } catch (Exception e) {
    runOnUiThread(() -> { generating = false; if (!isFinishing()) message("Could not prepare PDF: " + e.getMessage()); });
   }
  }).start();
 }

 @Override protected void onActivityResult(int request, int result, Intent data) {
  super.onActivityResult(request, result, data);
  try { store.reload(); } catch (Exception ignored) {}
  if (request == UNLOCK) {
   if (result == RESULT_OK && data != null && data.getData() != null) handleUnlock(data.getData());
   else home();
   return;
  }
  if (request == IMPORT) {
   if (result == RESULT_OK && data != null) importSelected(data);
   else { discardEmptyReport(); home(); }
   return;
  }
  if (request == COMPRESS_PDF) {
   if (result == RESULT_OK && data != null && data.getData() != null) compressPickedPdf(data.getData());
   else home();
   return;
  }
  if (report != null) report = store.find(report.id);
  discardEmptyReport();
  home();
 }

 void discardEmptyReport() {
  if (report == null || !report.photos.isEmpty()) return;
  store.reports.remove(report);
  persist();
  report = null;
 }

 @Override protected void onSaveInstanceState(Bundle state) {
  if (report != null) state.putString("report", report.id);
  super.onSaveInstanceState(state);
 }

 void importSelected(Intent data) {
  if (report == null) { home(); return; }
  java.util.ArrayList<android.net.Uri> uris = new java.util.ArrayList<>();
  if (data.getClipData() != null) {
   for (int i = 0; i < data.getClipData().getItemCount(); i++) uris.add(data.getClipData().getItemAt(i).getUri());
  } else if (data.getData() != null) uris.add(data.getData());
  if (uris.isEmpty()) { home(); return; }
  message("Importing photos…");
  ReportStore.Report current = report;
  new Thread(() -> {
   try {
    for (android.net.Uri uri : uris) {
     String file = "photo_" + java.util.UUID.randomUUID() + ".jpg";
     try (java.io.InputStream in = getContentResolver().openInputStream(uri); java.io.OutputStream out = openFileOutput(file, 0)) {
      if (in == null) throw new java.io.IOException();
      byte[] b = new byte[16384]; int n;
      while ((n = in.read(b)) != -1) out.write(b, 0, n);
     }
     ReportStore.Photo photo = new ReportStore.Photo(file, "", 0, 0, 1, 1);
     photo.source = file;
     current.photos.add(photo);
    }
    store.save();
    runOnUiThread(() -> review(0));
   } catch (Exception e) {
    runOnUiThread(() -> { message("Could not import those photos."); home(); });
   }
  }).start();
 }

 void compressPickedPdf(android.net.Uri uri) {
  String source = "compress_src.pdf";
  try (java.io.InputStream in = getContentResolver().openInputStream(uri); java.io.OutputStream out = openFileOutput(source, 0)) {
   if (in == null) throw new java.io.IOException();
   byte[] b = new byte[16384]; int n;
   while ((n = in.read(b)) != -1) out.write(b, 0, n);
  } catch (Exception e) { message("Could not open that PDF."); home(); return; }
  ExportSheet.show(this, preset -> {
   message("Compressing " + ExportPreset.label(preset) + " PDF…");
   new Thread(() -> {
    try {
     File pdf = PdfCompress.compress(this, new File(getFilesDir(), source), preset);
     runOnUiThread(() -> sharePdf(pdf.getName()));
    } catch (Exception e) {
     runOnUiThread(() -> message("Could not compress that PDF."));
    }
   }).start();
  });
 }

 void message(String text) { Toast.makeText(this, text, Toast.LENGTH_LONG).show(); }
}
