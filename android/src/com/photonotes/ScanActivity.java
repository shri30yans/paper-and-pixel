package com.photonotes;

import android.app.Activity;
import android.content.Intent;
import android.graphics.Bitmap;
import android.graphics.Color;
import android.os.Bundle;
import android.view.Gravity;
import android.view.View;
import android.widget.FrameLayout;
import android.widget.HorizontalScrollView;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.Toast;
import java.io.File;
import java.io.FileOutputStream;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;
import java.util.UUID;

public class ScanActivity extends Activity {
 private Bitmap image;
 private QuadView quad;
 private float[] detected;
 private String file, sourceFile, mode, reportId;
 private int pageIndex = -1;
 private boolean processing, dirty = true;
 private ReportStore store;
 private ReportStore.Report report;

 @Override public void onCreate(Bundle state) {
  super.onCreate(state);
  file = getIntent().getStringExtra("file");
  sourceFile = file;
  mode = getIntent().getStringExtra("mode");
  if (mode == null) mode = "scan";
  reportId = getIntent().getStringExtra("report");
  pageIndex = state == null ? getIntent().getIntExtra("page", -1) : state.getInt("page", getIntent().getIntExtra("page", -1));
  if (state != null && state.getString("file") != null) file = state.getString("file");
  if (state != null && state.getString("source") != null) sourceFile = state.getString("source");
  try { store = new ReportStore(this); report = store.find(reportId); } catch (Exception ignored) {}
  if (!loadPage(file, getIntent().getFloatArrayExtra("quad"), state == null ? null : state.getFloatArray("quad"))) {
   Toast.makeText(this, "Could not open this photo.", Toast.LENGTH_LONG).show();
   finish();
   return;
  }
  build();
 }

 private boolean loadPage(String name, float[] live, float[] restored) {
  Bitmap next = PhotoLoader.load(new File(getFilesDir(), name), 2200);
  if (next == null) return false;
  if (image != null && image != next) image.recycle();
  image = next;
  file = name;
  sourceFile = name;
  if (restored != null) detected = restored;
  else if (live != null && live.length == 8) detected = live.clone();
  else {
   detected = Detect.fromBitmap(image);
   if (detected == null) detected = QuadMath.inset("card".equals(mode) ? 0.12f : 0.05f);
  }
  return true;
 }

 private void build() {
  FrameLayout root = new FrameLayout(this);
  root.setBackgroundColor(Color.BLACK);
  setContentView(root);
  Ui.darkBars(this, root);

  quad = new QuadView(this, image, detected);
  FrameLayout.LayoutParams qp = new FrameLayout.LayoutParams(-1, -1);
  qp.bottomMargin = Ui.dp(this, 168);
  qp.topMargin = Ui.dp(this, 56);
  root.addView(quad, qp);

  View back = Icons.chrome(this, Icons.BACK, this::cancel);
  FrameLayout.LayoutParams bp = new FrameLayout.LayoutParams(Ui.dp(this, 44), Ui.dp(this, 44), Gravity.TOP | Gravity.LEFT);
  bp.setMargins(Ui.dp(this, 8), Ui.dp(this, 8), 0, 0);
  root.addView(back, bp);
  back.setContentDescription("Back");

  LinearLayout menu = Ui.column(this);
  menu.setBackground(Ui.glass(this, 22));
  menu.setPadding(Ui.dp(this, 8), Ui.dp(this, 10), Ui.dp(this, 8), Ui.dp(this, 10));
  menu.addView(railIcon(Icons.ROTATE, "Rotate", this::rotate));
  menu.addView(railIcon(Icons.RETAKE, "Retake", this::cancel));
  menu.addView(railIcon(Icons.RESET, "Reset", this::reset));
  FrameLayout.LayoutParams mp = new FrameLayout.LayoutParams(Ui.dp(this, 52), -2, Gravity.RIGHT | Gravity.CENTER_VERTICAL);
  mp.rightMargin = Ui.dp(this, 10);
  root.addView(menu, mp);

  LinearLayout bottom = Ui.column(this);
  bottom.setPadding(Ui.dp(this, 16), Ui.dp(this, 8), Ui.dp(this, 16), Ui.dp(this, 16));
  root.addView(bottom, new FrameLayout.LayoutParams(-1, -2, Gravity.BOTTOM));

  HorizontalScrollView strip = new HorizontalScrollView(this);
  strip.setHorizontalScrollBarEnabled(false);
  LinearLayout thumbs = Ui.row(this);
  thumbs.setGravity(Gravity.CENTER);
  strip.addView(thumbs);
  bottom.addView(strip, new LinearLayout.LayoutParams(-1, Ui.dp(this, 72)));
  try { store.reload(); report = store.find(reportId); } catch (Exception ignored) {}
  if (report != null) {
   for (int i = 0; i < report.photos.size(); i++) {
    final int index = i;
    boolean active = pageIndex == i;
    ImageView iv = thumb(PageRenderer.compose(this, report.photos.get(i), 140), active);
    iv.setOnClickListener(v -> switchPage(index));
    thumbs.addView(iv, thumbLp());
   }
  }
  if (pageIndex < 0) {
   ImageView current = thumb(image, true);
   thumbs.addView(current, thumbLp());
  }
  View add = new View(this) {
   private final android.graphics.Paint paint = new android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG);
   @Override protected void onDraw(android.graphics.Canvas c) {
    paint.setStyle(android.graphics.Paint.Style.STROKE);
    paint.setStrokeWidth(3);
    paint.setColor(0xCCFFFFFF);
    paint.setPathEffect(new android.graphics.DashPathEffect(new float[]{10, 8}, 0));
    float inset = 6;
    c.drawRoundRect(inset, inset, getWidth() - inset, getHeight() - inset, 14, 14, paint);
    paint.setPathEffect(null);
    paint.setStrokeCap(android.graphics.Paint.Cap.ROUND);
    paint.setStrokeJoin(android.graphics.Paint.Join.ROUND);
    paint.setColor(Color.WHITE);
    float icon = Ui.dp(ScanActivity.this, 23);
    c.save();
    c.translate((getWidth() - icon) / 2f, (getHeight() - icon) / 2f);
    c.scale(icon / 24f, icon / 24f);
    paint.setStrokeWidth(1.85f * 24f / 23f);
    Icons.drawIcon(c, Icons.CAMERA, paint);
    c.restore();
   }
  };
  add.setContentDescription("Capture next page");
  add.setOnClickListener(v -> process(false));
  thumbs.addView(add, thumbLp());

  View cta = Ui.cta(this, "Review and Edit  ›", () -> process(true));
  LinearLayout.LayoutParams ctaLp = new LinearLayout.LayoutParams(-1, Ui.dp(this, 52));
  ctaLp.topMargin = Ui.dp(this, 12);
  bottom.addView(cta, ctaLp);
 }

 private View railIcon(int icon, String label, Runnable action) {
  View button = Icons.button(this, icon, Color.WHITE, 40, 20, action);
  button.setContentDescription(label);
  LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(Ui.dp(this, 36), Ui.dp(this, 40));
  button.setLayoutParams(lp);
  return button;
 }

 private LinearLayout.LayoutParams thumbLp() {
  LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(Ui.dp(this, 52), Ui.dp(this, 64));
  lp.setMargins(Ui.dp(this, 6), 0, Ui.dp(this, 6), 0);
  return lp;
 }

 private ImageView thumb(Bitmap bm, boolean active) {
  ImageView iv = new ImageView(this);
  iv.setScaleType(ImageView.ScaleType.CENTER_CROP);
  iv.setImageBitmap(bm);
  iv.setBackground(Ui.stroke(this, Color.BLACK, active ? Ui.ACCENT : 0x55FFFFFF, 10, active ? 2 : 1));
  iv.setPadding(Ui.dp(this, 3), Ui.dp(this, 3), Ui.dp(this, 3), Ui.dp(this, 3));
  return iv;
 }

 private void switchPage(int index) {
  if (processing || report == null || index < 0 || index >= report.photos.size() || index == pageIndex) return;
  processThen(() -> {
   ReportStore.Photo photo = report.photos.get(index);
   String source = photo.source == null ? photo.file : photo.source;
   pageIndex = index;
   dirty = false;
   if (!loadPage(source, null, null)) {
    Toast.makeText(this, "Could not open that page.", Toast.LENGTH_SHORT).show();
    return;
   }
   build();
  });
 }

 private void rotate() {
  Bitmap next = PageRenderer.rotate(image, 90);
  if (next != image) image.recycle();
  image = next;
  detected = Detect.fromBitmap(image);
  if (detected == null) detected = QuadMath.inset(0.05f);
  String name = "photo_" + UUID.randomUUID() + ".jpg";
  try (FileOutputStream out = openFileOutput(name, 0)) {
   image.compress(Bitmap.CompressFormat.JPEG, 92, out);
   if (!sourceFile.equals(file)) new File(getFilesDir(), sourceFile).delete();
   sourceFile = name;
   dirty = true;
  } catch (Exception e) { Toast.makeText(this, "Could not rotate this photo.", Toast.LENGTH_SHORT).show(); }
  build();
 }

 private void reset() { quad.setSelection(detected); }

 private void cancel() {
  setResult(RESULT_CANCELED);
  finish();
 }

 private void process(boolean review) { processThen(() -> finishWith(review)); }

 private void finishWith(boolean review) {
  Intent data = new Intent();
  data.putExtra("review", review);
  setResult(RESULT_OK, data);
  finish();
 }

 private void processThen(Runnable after) {
  if (processing) return;
  if (!dirty && pageIndex >= 0) { after.run(); return; }
  float[] points = quad.selection();
  if (!ScanProcessor.convex(points)) { Toast.makeText(this, "Move the corners so they outline the page without crossing.", Toast.LENGTH_LONG).show(); return; }
  processing = true;
  new Thread(() -> {
   String name = "scan_" + UUID.randomUUID() + ".jpg";
   try {
    Bitmap scanned = "photo".equals(mode) ? ScanProcessor.scan(image, points, "photo") : ScanProcessor.scan(image, points, mode);
    try (FileOutputStream out = openFileOutput(name, 0)) {
     if (!scanned.compress(Bitmap.CompressFormat.JPEG, 92, out)) throw new java.io.IOException("Image could not be saved");
    }
    scanned.recycle();
    runOnUiThread(() -> {
     if (isFinishing()) { processing = false; return; }
     savePage(name);
     processing = false;
     dirty = false;
     after.run();
    });
   } catch (Exception e) {
    new File(getFilesDir(), name).delete();
    runOnUiThread(() -> { processing = false; if (!isFinishing()) Toast.makeText(this, "Couldn't create the scan. Check the corners and try again.", Toast.LENGTH_LONG).show(); });
   }
  }).start();
 }

 private void savePage(String scanned) {
  try {
   store.reload();
   report = store.find(reportId);
   if (report == null) return;
   if (pageIndex >= 0 && pageIndex < report.photos.size()) {
    ReportStore.Photo photo = report.photos.get(pageIndex);
    String previous = photo.file;
    photo.file = scanned;
    photo.source = sourceFile;
    photo.left = 0; photo.top = 0; photo.right = 1; photo.bottom = 1;
    photo.rotation = 0;
    if (previous != null && !previous.equals(scanned) && !previous.equals(photo.source)) new File(getFilesDir(), previous).delete();
   } else {
    ReportStore.Photo photo = new ReportStore.Photo(scanned, "", 0, 0, 1, 1);
    photo.source = sourceFile;
    photo.capturedAt = new SimpleDateFormat("d MMM yyyy HH:mm", Locale.US).format(new Date());
    if ("scan".equals(mode) || "card".equals(mode)) photo.filter = "document";
    else if ("whiteboard".equals(mode)) photo.filter = "whiteboard";
    if ("card".equals(mode)) {
     boolean needBack = !report.photos.isEmpty() && "id_front".equals(report.photos.get(report.photos.size() - 1).kind);
     photo.kind = needBack ? "id_back" : "id_front";
    }
    report.photos.add(photo);
    pageIndex = report.photos.size() - 1;
   }
   store.save();
  } catch (Exception e) {
   Toast.makeText(this, "Could not save this page.", Toast.LENGTH_LONG).show();
  }
 }

 @Override protected void onSaveInstanceState(Bundle state) {
  if (quad != null) state.putFloatArray("quad", quad.selection());
  state.putInt("page", pageIndex);
  state.putString("file", file);
  state.putString("source", sourceFile);
  super.onSaveInstanceState(state);
 }

 @Override protected void onDestroy() {
  Bitmaps.recycle(image);
  image = null;
  super.onDestroy();
 }

 @Override public void onBackPressed() { cancel(); }
}
