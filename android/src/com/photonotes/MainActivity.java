package com.photonotes;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.Intent;
import android.graphics.Bitmap;
import android.graphics.Color;
import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.Gravity;
import android.view.View;
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;
import java.io.File;

public class MainActivity extends Activity {
 static { System.loadLibrary("photo_notes"); }
 static native String writePdf(String path, byte[][] pages, boolean[] landscape);
 private static final int CAMERA = 1, REVIEW = 3;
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
  if (report == null) home(); else openReport(report);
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
  page.setPadding(dp(20), dp(18), dp(20), dp(18));
  root.addView(page, Ui.match());

  LinearLayout header = Ui.row(this);
  page.addView(header);
  LinearLayout titles = Ui.column(this);
  header.addView(titles, new LinearLayout.LayoutParams(0, -2, 1));
  titles.addView(Ui.text(this, "PDF Maker", 28, true));
  titles.addView(Ui.text(this, "Scan, edit, and share documents.", 14, false));
  View add = Icons.circle(this, Icons.PLUS, Ui.ACCENT, Color.WHITE, 48, this::createDoc);
  header.addView(add, new LinearLayout.LayoutParams(dp(48), dp(48)));
  add.setContentDescription("New document");

  ScrollView sc = new ScrollView(this);
  LinearLayout.LayoutParams scLp = new LinearLayout.LayoutParams(-1, 0, 1);
  scLp.topMargin = dp(16);
  page.addView(sc, scLp);
  LinearLayout items = Ui.column(this);
  sc.addView(items);

  if (store.reports.isEmpty()) {
   LinearLayout empty = Ui.column(this);
   empty.setGravity(Gravity.CENTER);
   empty.setPadding(dp(20), dp(48), dp(20), dp(48));
   empty.addView(new Icons.IconView(this, Icons.DOC, Ui.MUTED), new LinearLayout.LayoutParams(dp(48), dp(48)));
   TextView msg = Ui.text(this, "No documents yet.\nTap + to scan your first page.", 16, false);
   msg.setGravity(Gravity.CENTER);
   msg.setPadding(0, dp(12), 0, 0);
   empty.addView(msg);
   items.addView(empty);
   return;
  }
  for (ReportStore.Report item : store.reports) addReport(items, item);
 }

 void addReport(LinearLayout items, ReportStore.Report item) {
  LinearLayout row = Ui.row(this);
  row.setPadding(dp(12), dp(12), dp(8), dp(12));
  row.setBackground(Ui.shape(this, Color.WHITE, 16));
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
  info.addView(Ui.text(this, item.photos.size() + (item.photos.size() == 1 ? " page" : " pages"), 13, false));
  row.setOnClickListener(v -> openReport(item));
  row.setOnLongClickListener(v -> { rename(item); return true; });

  View preview = Icons.button(this, Icons.DOC, Ui.ACCENT, 44, () -> { report = item; preview(); });
  preview.setContentDescription("Preview PDF");
  row.addView(preview, new LinearLayout.LayoutParams(dp(44), dp(44)));
  View del = Icons.button(this, Icons.DELETE, Ui.MUTED, 44, () -> confirmDelete(item));
  del.setContentDescription("Delete document");
  row.addView(del, new LinearLayout.LayoutParams(dp(44), dp(44)));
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
     Intent i = new Intent(this, PdfPreviewActivity.class);
     i.putExtra("file", f.getName());
     startActivity(i);
    });
   } catch (Exception e) {
    runOnUiThread(() -> { generating = false; message("Could not prepare PDF: " + e.getMessage()); });
   }
  }).start();
 }

 @Override protected void onActivityResult(int request, int result, Intent data) {
  super.onActivityResult(request, result, data);
  try { store.reload(); } catch (Exception ignored) {}
  if (report != null) report = store.find(report.id);
  home();
 }

 @Override protected void onSaveInstanceState(Bundle state) {
  if (report != null) state.putString("report", report.id);
  super.onSaveInstanceState(state);
 }

 void message(String text) { Toast.makeText(this, text, Toast.LENGTH_LONG).show(); }
}
