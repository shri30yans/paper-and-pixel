package com.photonotes;

import android.app.Activity;
import android.content.Intent;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.Path;
import android.net.Uri;
import android.os.Bundle;
import android.view.Gravity;
import android.view.MotionEvent;
import android.view.View;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.Toast;
import java.io.File;
import java.io.FileOutputStream;
import java.io.InputStream;
import java.util.ArrayList;

public class SignatureActivity extends Activity {
 private static final int PICK = 4;
 private DrawPad pad;

 @Override public void onCreate(Bundle state) {
  super.onCreate(state);
  FrameLayout root = new FrameLayout(this);
  root.setBackgroundColor(Ui.PAPER);
  setContentView(root);
  Ui.lightBars(this, root);
  LinearLayout page = Ui.column(this);
  page.setPadding(Ui.dp(this, 16), Ui.dp(this, 12), Ui.dp(this, 16), Ui.dp(this, 16));
  root.addView(page, Ui.match());
  LinearLayout header = Ui.row(this);
  page.addView(header);
  header.addView(Icons.button(this, Icons.BACK, Ui.INK, 44, this::finish), new LinearLayout.LayoutParams(Ui.dp(this, 44), Ui.dp(this, 44)));
  header.addView(Ui.text(this, "New signature", 20, true), new LinearLayout.LayoutParams(0, -2, 1));
  pad = new DrawPad();
  pad.setBackground(Ui.shape(this, Color.WHITE, 16));
  LinearLayout.LayoutParams padLp = new LinearLayout.LayoutParams(-1, 0, 1);
  padLp.topMargin = Ui.dp(this, 12);
  page.addView(pad, padLp);
  LinearLayout actions = Ui.row(this);
  actions.setPadding(0, Ui.dp(this, 12), 0, 0);
  page.addView(actions);
  actions.addView(Icons.labeledDark(this, Icons.GALLERY, "Scan paper", this::pick), Ui.weight(1));
  actions.addView(Icons.labeledDark(this, Icons.CLEAR, "Clear", pad::clear), Ui.weight(1));
  View save = Ui.cta(this, "Save signature", this::saveDrawn);
  actions.addView(save, new LinearLayout.LayoutParams(0, Ui.dp(this, 48), 1.4f));
 }

 private void pick() {
  Intent i = new Intent(Intent.ACTION_OPEN_DOCUMENT);
  i.setType("image/*");
  i.addCategory(Intent.CATEGORY_OPENABLE);
  startActivityForResult(i, PICK);
 }

 private void saveDrawn() {
  Bitmap drawn = pad.export();
  if (drawn == null) { Toast.makeText(this, "Draw a signature first.", Toast.LENGTH_SHORT).show(); return; }
  saveBitmap(drawn);
 }

 private void saveBitmap(Bitmap bitmap) {
  try {
   String name = new SignatureStore(this).save(bitmap);
   Intent data = new Intent();
   data.putExtra("file", name);
   setResult(RESULT_OK, data);
   finish();
  } catch (Exception e) {
   Toast.makeText(this, "Could not save signature.", Toast.LENGTH_LONG).show();
  }
 }

 @Override protected void onActivityResult(int request, int result, Intent data) {
  super.onActivityResult(request, result, data);
  if (request != PICK || result != RESULT_OK || data == null || data.getData() == null) return;
  String file = "sig_src_" + System.currentTimeMillis() + ".jpg";
  try (InputStream in = getContentResolver().openInputStream(data.getData()); FileOutputStream out = openFileOutput(file, 0)) {
   if (in == null) throw new java.io.IOException();
   byte[] b = new byte[16384]; int n;
   while ((n = in.read(b)) != -1) out.write(b, 0, n);
   Bitmap loaded = PhotoLoader.load(new File(getFilesDir(), file), 1200);
   new File(getFilesDir(), file).delete();
   if (loaded == null) throw new java.io.IOException();
   Bitmap cleaned = SignatureStore.removePaper(loaded);
   loaded.recycle();
   saveBitmap(cleaned);
  } catch (Exception e) {
   new File(getFilesDir(), file).delete();
   Toast.makeText(this, "Could not read that signature photo.", Toast.LENGTH_LONG).show();
  }
 }

 private final class DrawPad extends View {
  private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
  private final ArrayList<Path> paths = new ArrayList<>();
  private Path current;
  DrawPad() {
   super(SignatureActivity.this);
   paint.setColor(0xFF111111);
   paint.setStyle(Paint.Style.STROKE);
   paint.setStrokeWidth(6);
   paint.setStrokeCap(Paint.Cap.ROUND);
   paint.setStrokeJoin(Paint.Join.ROUND);
  }
  void clear() { paths.clear(); invalidate(); }
  Bitmap export() {
   if (paths.isEmpty() || getWidth() == 0) return null;
   Bitmap b = Bitmap.createBitmap(getWidth(), getHeight(), Bitmap.Config.ARGB_8888);
   Canvas c = new Canvas(b);
   for (Path p : paths) c.drawPath(p, paint);
   return b;
  }
  @Override protected void onDraw(Canvas c) { for (Path p : paths) c.drawPath(p, paint); if (current != null) c.drawPath(current, paint); }
  @Override public boolean onTouchEvent(MotionEvent e) {
   if (e.getAction() == MotionEvent.ACTION_DOWN) { current = new Path(); current.moveTo(e.getX(), e.getY()); return true; }
   if (e.getAction() == MotionEvent.ACTION_MOVE && current != null) { current.lineTo(e.getX(), e.getY()); invalidate(); return true; }
   if (e.getAction() == MotionEvent.ACTION_UP && current != null) { paths.add(current); current = null; invalidate(); performClick(); return true; }
   return true;
  }
  @Override public boolean performClick() { super.performClick(); return true; }
 }
}
