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
import android.widget.TextView;
import android.widget.Toast;
import java.io.File;
import java.io.FileOutputStream;
import java.util.UUID;

public class ScanActivity extends Activity {
 private Bitmap image;
 private QuadView quad;
 private float[] detected;
 private String file, sourceFile, mode, reportId;
 private boolean processing;
 private LinearLayout menu;
 private boolean menuOpen = true;
 private ReportStore store;
 private ReportStore.Report report;

 @Override public void onCreate(Bundle state) {
  super.onCreate(state);
  file = getIntent().getStringExtra("file");
  sourceFile = file;
  mode = getIntent().getStringExtra("mode");
  if (mode == null) mode = "scan";
  reportId = getIntent().getStringExtra("report");
  image = PhotoLoader.load(new File(getFilesDir(), file), 2200);
  if (image == null) { Toast.makeText(this, "Could not open this photo.", Toast.LENGTH_LONG).show(); finish(); return; }
  try { store = new ReportStore(this); report = store.find(reportId); } catch (Exception ignored) {}
  detected = Detect.fromBitmap(image);
  if (detected == null) detected = QuadMath.inset("card".equals(mode) ? 0.12f : 0.05f);
  if (state != null && state.getFloatArray("quad") != null) detected = state.getFloatArray("quad");
  build();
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

  View back = Icons.button(this, Icons.BACK, Color.WHITE, 44, this::cancel);
  FrameLayout.LayoutParams bp = new FrameLayout.LayoutParams(Ui.dp(this, 44), Ui.dp(this, 44), Gravity.TOP | Gravity.LEFT);
  bp.setMargins(Ui.dp(this, 8), Ui.dp(this, 8), 0, 0);
  root.addView(back, bp);
  back.setContentDescription("Back");

  menu = Ui.column(this);
  menu.setBackground(Ui.shape(this, Ui.RAIL, 18));
  menu.setPadding(Ui.dp(this, 4), Ui.dp(this, 6), Ui.dp(this, 4), Ui.dp(this, 6));
  menu.addView(Icons.railItem(this, Icons.ROTATE, "Rotate", this::rotate));
  menu.addView(Icons.railItem(this, Icons.RETAKE, "Retake", this::cancel));
  menu.addView(Icons.railItem(this, Icons.RESET, "Reset", this::reset));
  FrameLayout.LayoutParams mp = new FrameLayout.LayoutParams(Ui.dp(this, 148), -2, Gravity.RIGHT | Gravity.CENTER_VERTICAL);
  mp.rightMargin = Ui.dp(this, 12);
  root.addView(menu, mp);

  LinearLayout bottom = Ui.column(this);
  bottom.setPadding(Ui.dp(this, 16), Ui.dp(this, 8), Ui.dp(this, 16), Ui.dp(this, 16));
  FrameLayout.LayoutParams bot = new FrameLayout.LayoutParams(-1, -2, Gravity.BOTTOM);
  root.addView(bottom, bot);

  HorizontalScrollView strip = new HorizontalScrollView(this);
  strip.setHorizontalScrollBarEnabled(false);
  LinearLayout thumbs = Ui.row(this);
  thumbs.setGravity(Gravity.CENTER);
  strip.addView(thumbs);
  bottom.addView(strip, new LinearLayout.LayoutParams(-1, Ui.dp(this, 72)));
  if (report != null) {
   for (int i = 0; i < report.photos.size(); i++) {
    ImageView iv = thumb(PageRenderer.compose(this, report.photos.get(i), 140), false);
    thumbs.addView(iv, thumbLp());
   }
  }
  ImageView current = thumb(image, true);
  thumbs.addView(current, thumbLp());
  View add = new View(this) {
   private final android.graphics.Paint paint = new android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG);
   @Override protected void onDraw(android.graphics.Canvas c) {
    paint.setStyle(android.graphics.Paint.Style.STROKE);
    paint.setStrokeWidth(3);
    paint.setColor(0xCCFFFFFF);
    paint.setPathEffect(new android.graphics.DashPathEffect(new float[]{10, 8}, 0));
    c.drawRoundRect(8, 8, getWidth() - 8, getHeight() - 8, 12, 12, paint);
    Icons.drawIcon(c, Icons.CAMERA, paint);
   }
  };
  add.setContentDescription("Add another page");
  add.setOnClickListener(v -> process(false));
  thumbs.addView(add, thumbLp());

  View cta = Ui.cta(this, "Review and Edit  ›", () -> process(true));
  LinearLayout.LayoutParams ctaLp = new LinearLayout.LayoutParams(-1, Ui.dp(this, 52));
  ctaLp.topMargin = Ui.dp(this, 12);
  bottom.addView(cta, ctaLp);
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
  iv.setBackground(Ui.stroke(this, Color.BLACK, active ? Ui.ACCENT : 0x55FFFFFF, 8, active ? 2 : 1));
  iv.setPadding(Ui.dp(this, 2), Ui.dp(this, 2), Ui.dp(this, 2), Ui.dp(this, 2));
  return iv;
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
  } catch (Exception e) { Toast.makeText(this, "Could not rotate this photo.", Toast.LENGTH_SHORT).show(); }
  build();
 }

 private void reset() { quad.setSelection(detected); }

 private void cancel() {
  setResult(RESULT_CANCELED);
  finish();
 }

 private void process(boolean review) {
  if (processing) return;
  float[] points = quad.selection();
  if (!ScanProcessor.convex(points)) { Toast.makeText(this, "Move the corners so they outline the page without crossing.", Toast.LENGTH_LONG).show(); return; }
  processing = true;
  Toast.makeText(this, "Cleaning up scan…", Toast.LENGTH_SHORT).show();
  new Thread(() -> {
   String name = "scan_" + UUID.randomUUID() + ".jpg";
   try {
    Bitmap scanned = "photo".equals(mode) ? ScanProcessor.scan(image, points, "photo") : ScanProcessor.scan(image, points, mode);
    try (FileOutputStream out = openFileOutput(name, 0)) {
     if (!scanned.compress(Bitmap.CompressFormat.JPEG, 92, out)) throw new java.io.IOException("Image could not be saved");
    }
    scanned.recycle();
    runOnUiThread(() -> {
     Intent data = new Intent();
     data.putExtra("file", name);
     data.putExtra("source", sourceFile);
     data.putExtra("review", review);
     setResult(RESULT_OK, data);
     finish();
    });
   } catch (Exception e) {
    new File(getFilesDir(), name).delete();
    runOnUiThread(() -> { processing = false; Toast.makeText(this, "Couldn't create the scan. Check the corners and try again.", Toast.LENGTH_LONG).show(); });
   }
  }).start();
 }

 @Override protected void onSaveInstanceState(Bundle state) {
  if (quad != null) state.putFloatArray("quad", quad.selection());
  super.onSaveInstanceState(state);
 }

 @Override public void onBackPressed() { cancel(); }
}
