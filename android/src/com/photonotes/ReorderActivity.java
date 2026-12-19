package com.photonotes;

import android.app.Activity;
import android.content.ClipData;
import android.content.Intent;
import android.graphics.Bitmap;
import android.graphics.Color;
import android.os.Bundle;
import android.view.DragEvent;
import android.view.Gravity;
import android.view.View;
import android.widget.FrameLayout;
import android.widget.GridLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;
import java.util.ArrayList;

public class ReorderActivity extends Activity {
 private ReportStore.Report report;
 private final ArrayList<Integer> order = new ArrayList<>();
 private GridLayout grid;
 private int columns;

 @Override public void onCreate(Bundle state) {
  super.onCreate(state);
  try { report = new ReportStore(this).find(getIntent().getStringExtra("report")); } catch (Exception ignored) { report = null; }
  if (report == null) { Toast.makeText(this, "Could not open document", Toast.LENGTH_LONG).show(); finish(); return; }
  int[] saved = state == null ? null : state.getIntArray("order");
  if (saved != null && saved.length == report.photos.size()) { for (int n : saved) order.add(n); }
  else for (int i = 0; i < report.photos.size(); i++) order.add(i);
  build();
 }

 private void build() {
  FrameLayout root = new FrameLayout(this);
  root.setBackgroundColor(Color.BLACK);
  setContentView(root);
  Ui.darkBars(this, root);

  LinearLayout page = Ui.column(this);
  page.setPadding(Ui.dp(this, 16), Ui.dp(this, 10), Ui.dp(this, 16), Ui.dp(this, 16));
  root.addView(page, Ui.match());

  LinearLayout header = Ui.row(this);
  page.addView(header);
  View back = Icons.button(this, Icons.BACK, Color.WHITE, 44, this::finish);
  header.addView(back, new LinearLayout.LayoutParams(Ui.dp(this, 44), Ui.dp(this, 44)));
  TextView title = Ui.light(this, "Reorder", 18, true);
  title.setGravity(Gravity.CENTER);
  header.addView(title, new LinearLayout.LayoutParams(0, -2, 1));
  View done = Icons.button(this, Icons.CHECK, Color.WHITE, 44, this::finishOrder);
  header.addView(done, new LinearLayout.LayoutParams(Ui.dp(this, 44), Ui.dp(this, 44)));

  TextView hint = Ui.light(this, "Press and hold a page, then drag it to a new position.", 13, false);
  hint.setPadding(Ui.dp(this, 8), Ui.dp(this, 4), Ui.dp(this, 8), Ui.dp(this, 10));
  page.addView(hint);

  ScrollView scroll = new ScrollView(this);
  page.addView(scroll, new LinearLayout.LayoutParams(-1, 0, 1));
  grid = new GridLayout(this);
  grid.setAlignmentMode(GridLayout.ALIGN_BOUNDS);
  int width = getResources().getDisplayMetrics().widthPixels - Ui.dp(this, 32);
  columns = Math.max(2, Math.min(4, width / Ui.dp(this, 110)));
  grid.setColumnCount(columns);
  scroll.addView(grid);
  render();
 }

 private void render() {
  grid.removeAllViews();
  for (int position = 0; position < order.size(); position++) addTile(position);
 }

 private void addTile(int position) {
  int original = order.get(position);
  ReportStore.Photo photo = report.photos.get(original);
  LinearLayout tile = Ui.column(this);
  tile.setPadding(Ui.dp(this, 6), Ui.dp(this, 6), Ui.dp(this, 6), Ui.dp(this, 6));
  tile.setBackground(Ui.shape(this, 0xFF1C1C1E, 12));
  GridLayout.LayoutParams lp = new GridLayout.LayoutParams();
  lp.width = Ui.dp(this, 104);
  lp.height = GridLayout.LayoutParams.WRAP_CONTENT;
  lp.setMargins(Ui.dp(this, 4), Ui.dp(this, 4), Ui.dp(this, 4), Ui.dp(this, 4));
  grid.addView(tile, lp);

  ImageView image = new ImageView(this);
  image.setScaleType(ImageView.ScaleType.CENTER_CROP);
  image.setBackgroundColor(0xFF2C2C2E);
  Bitmap bitmap = PageRenderer.compose(this, photo, 280);
  if (bitmap != null) image.setImageBitmap(bitmap);
  tile.addView(image, new LinearLayout.LayoutParams(-1, Ui.dp(this, 120)));
  TextView label = Ui.light(this, String.valueOf(position + 1), 13, true);
  label.setGravity(Gravity.CENTER);
  label.setPadding(0, Ui.dp(this, 6), 0, 0);
  tile.addView(label);

  image.setContentDescription("Page " + (position + 1) + ". Press and hold to move.");
  image.setOnLongClickListener(v -> {
   v.startDragAndDrop(ClipData.newPlainText("page", ""), new View.DragShadowBuilder(v), Integer.valueOf(position), 0);
   return true;
  });
  tile.setOnDragListener((v, event) -> {
   switch (event.getAction()) {
    case DragEvent.ACTION_DRAG_STARTED: return event.getLocalState() instanceof Integer;
    case DragEvent.ACTION_DRAG_ENTERED: v.setAlpha(.65f); return true;
    case DragEvent.ACTION_DRAG_EXITED: v.setAlpha(1); return true;
    case DragEvent.ACTION_DROP: v.setAlpha(1); move((Integer) event.getLocalState(), position); return true;
    case DragEvent.ACTION_DRAG_ENDED: v.setAlpha(1); return true;
    default: return true;
   }
  });
 }

 private void move(int from, int to) {
  if (from < 0 || to < 0 || from >= order.size() || to >= order.size() || from == to) return;
  Integer item = order.remove(from);
  order.add(to, item);
  render();
 }

 private int[] orderArray() {
  int[] result = new int[order.size()];
  for (int i = 0; i < result.length; i++) result[i] = order.get(i);
  return result;
 }

 private void finishOrder() {
  Intent data = new Intent();
  data.putExtra("order", orderArray());
  setResult(RESULT_OK, data);
  finish();
 }

 @Override protected void onSaveInstanceState(Bundle state) {
  state.putIntArray("order", orderArray());
  super.onSaveInstanceState(state);
 }
}
