package com.photonotes;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.Intent;
import android.graphics.Bitmap;
import android.graphics.Color;
import android.os.Bundle;
import android.text.InputType;
import android.view.Gravity;
import android.view.View;
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.SeekBar;
import android.widget.TextView;
import android.widget.Toast;
import java.io.File;

public class ReviewActivity extends Activity implements PageCanvas.Listener {
 private static final int SCAN = 7, REORDER = 8, CAMERA = 9;
 private ReportStore store;
 private ReportStore.Report report;
 private int index;
 private PageCanvas canvas;
 private TextView counter;
 private LinearLayout rail, inkBar, textBar, filterBar;
 private boolean railOpen = true;
 private Bitmap shown;

 @Override public void onCreate(Bundle state) {
  super.onCreate(state);
  try { store = new ReportStore(this); report = store.find(getIntent().getStringExtra("report")); }
  catch (Exception e) { report = null; }
  if (report == null || report.photos.isEmpty()) { Toast.makeText(this, "Add a page first.", Toast.LENGTH_LONG).show(); finish(); return; }
  index = state == null ? getIntent().getIntExtra("index", 0) : state.getInt("index", 0);
  index = Math.max(0, Math.min(index, report.photos.size() - 1));
  build();
  showEditable();
 }

 private void build() {
  FrameLayout root = new FrameLayout(this);
  root.setBackgroundColor(Color.BLACK);
  setContentView(root);
  Ui.darkBars(this, root);

  canvas = new PageCanvas(this);
  canvas.setListener(this);
  FrameLayout.LayoutParams cp = new FrameLayout.LayoutParams(-1, -1);
  cp.topMargin = Ui.dp(this, 64);
  cp.bottomMargin = Ui.dp(this, 148);
  root.addView(canvas, cp);

  View back = Icons.button(this, Icons.BACK, Color.WHITE, 44, this::leave);
  FrameLayout.LayoutParams bp = new FrameLayout.LayoutParams(Ui.dp(this, 44), Ui.dp(this, 44), Gravity.TOP | Gravity.LEFT);
  bp.setMargins(Ui.dp(this, 8), Ui.dp(this, 10), 0, 0);
  root.addView(back, bp);

  counter = Ui.pill(this, "1/1");
  FrameLayout.LayoutParams ctp = new FrameLayout.LayoutParams(-2, -2, Gravity.TOP | Gravity.CENTER_HORIZONTAL);
  ctp.topMargin = Ui.dp(this, 16);
  root.addView(counter, ctp);

  rail = Ui.column(this);
  rail.setBackground(Ui.shape(this, Ui.RAIL, 18));
  rail.setPadding(Ui.dp(this, 2), Ui.dp(this, 6), Ui.dp(this, 2), Ui.dp(this, 6));
  FrameLayout.LayoutParams rp = new FrameLayout.LayoutParams(Ui.dp(this, 132), -2, Gravity.RIGHT | Gravity.CENTER_VERTICAL);
  rp.rightMargin = Ui.dp(this, 10);
  root.addView(rail, rp);
  fillRail();

  inkBar = toolStrip();
  inkBar.addView(swatch(0xFFE53935)); inkBar.addView(swatch(0xFF1E88E5)); inkBar.addView(swatch(0xFF111111)); inkBar.addView(swatch(0xFFFDD835));
  inkBar.addView(Icons.labeled(this, Icons.INK, "Thin", Color.WHITE, () -> canvas.setInkStyle(currentInkColor, 0.008f)));
  inkBar.addView(Icons.labeled(this, Icons.INK, "Bold", Color.WHITE, () -> canvas.setInkStyle(currentInkColor, 0.022f)));
  inkBar.addView(Icons.labeled(this, Icons.UNDO, "Undo", Color.WHITE, () -> canvas.undo()));
  inkBar.addView(Icons.labeled(this, Icons.CLEAR, "Clear", Color.WHITE, () -> canvas.clearInk()));
  inkBar.addView(Icons.labeled(this, Icons.CHECK, "Done", Color.WHITE, this::endInk));
  root.addView(inkBar, stripLp());

  textBar = toolStrip();
  textBar.addView(Icons.labeled(this, Icons.TEXT, "Edit", Color.WHITE, this::editCaption));
  textBar.addView(Icons.labeled(this, Icons.CLEAR, "A-", Color.WHITE, () -> { canvas.setCaptionSize(CaptionMath.nudgeSize(canvas.captionSize(), -0.008f)); persistCaption(); }));
  textBar.addView(Icons.labeled(this, Icons.PLUS, "A+", Color.WHITE, () -> { canvas.setCaptionSize(CaptionMath.nudgeSize(canvas.captionSize(), 0.008f)); persistCaption(); }));
  textBar.addView(swatchCaption(0xFF111111)); textBar.addView(swatchCaption(0xFFFFFFFF)); textBar.addView(swatchCaption(0xFFE53935));
  SeekBar size = new SeekBar(this);
  size.setMax(100);
  size.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
   public void onProgressChanged(SeekBar s, int p, boolean fromUser) { if (fromUser) { canvas.setCaptionSize(CaptionMath.MIN_SIZE + (CaptionMath.MAX_SIZE - CaptionMath.MIN_SIZE) * p / 100f); persistCaption(); } }
   public void onStartTrackingTouch(SeekBar s) {}
   public void onStopTrackingTouch(SeekBar s) {}
  });
  textBar.addView(size, new LinearLayout.LayoutParams(Ui.dp(this, 120), -2));
  textBar.addView(Icons.labeled(this, Icons.CHECK, "Done", Color.WHITE, this::endText));
  root.addView(textBar, stripLp());

  filterBar = toolStrip();
  filterBar.addView(filterChip("Original", "original"));
  filterBar.addView(filterChip("Document", "document"));
  filterBar.addView(filterChip("Gray", "gray"));
  filterBar.addView(filterChip("Bright", "bright"));
  filterBar.addView(Icons.labeled(this, Icons.CHECK, "Done", Color.WHITE, () -> { filterBar.setVisibility(View.GONE); rail.setVisibility(View.VISIBLE); }));
  root.addView(filterBar, stripLp());

  LinearLayout bottom = Ui.column(this);
  bottom.setPadding(Ui.dp(this, 16), Ui.dp(this, 4), Ui.dp(this, 16), Ui.dp(this, 14));
  FrameLayout.LayoutParams bot = new FrameLayout.LayoutParams(-1, -2, Gravity.BOTTOM);
  root.addView(bottom, bot);
  LinearLayout tools = Ui.row(this);
  tools.setGravity(Gravity.CENTER);
  bottom.addView(tools, new LinearLayout.LayoutParams(-1, Ui.dp(this, 64)));
  tools.addView(Icons.labeled(this, Icons.FILTERS, "Filters", Color.WHITE, this::openFilters), Ui.weight(1));
  tools.addView(Icons.labeled(this, Icons.REORDER, "Reorder", Color.WHITE, this::reorder), Ui.weight(1));
  tools.addView(Icons.labeled(this, Icons.ADD, "Add", Color.WHITE, this::addPage), Ui.weight(1));
  View finish = Ui.cta(this, "✓  Finish", this::finishDoc);
  bottom.addView(finish, new LinearLayout.LayoutParams(-1, Ui.dp(this, 52)));

  canvas.setOnTouchListener((v, e) -> {
   if (canvasMode() != PageCanvas.MODE_VIEW) return false;
   if (e.getAction() == android.view.MotionEvent.ACTION_UP) {
    if (e.getX() < canvas.getWidth() * 0.22f) move(-1);
    else if (e.getX() > canvas.getWidth() * 0.78f) move(1);
   }
   return false;
  });
 }

 private int canvasMode() {
  if (inkBar.getVisibility() == View.VISIBLE) return PageCanvas.MODE_INK;
  if (textBar.getVisibility() == View.VISIBLE) return PageCanvas.MODE_TEXT;
  return PageCanvas.MODE_VIEW;
 }

 private FrameLayout.LayoutParams stripLp() {
  FrameLayout.LayoutParams lp = new FrameLayout.LayoutParams(-1, -2, Gravity.BOTTOM);
  lp.bottomMargin = Ui.dp(this, 148);
  return lp;
 }

 private LinearLayout toolStrip() {
  LinearLayout bar = Ui.row(this);
  bar.setBackgroundColor(0xEE111113);
  bar.setPadding(Ui.dp(this, 8), Ui.dp(this, 6), Ui.dp(this, 8), Ui.dp(this, 6));
  bar.setVisibility(View.GONE);
  bar.setGravity(Gravity.CENTER_VERTICAL);
  return bar;
 }

 private int currentInkColor = 0xFFE53935;

 private View swatch(int color) {
  View v = new View(this);
  v.setBackground(Ui.shape(this, color, 14));
  LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(Ui.dp(this, 28), Ui.dp(this, 28));
  lp.setMargins(Ui.dp(this, 6), 0, Ui.dp(this, 6), 0);
  v.setLayoutParams(lp);
  v.setOnClickListener(x -> { currentInkColor = color; canvas.setInkStyle(color, 0.012f); });
  return v;
 }

 private View swatchCaption(int color) {
  View v = new View(this);
  v.setBackground(Ui.stroke(this, color, Color.WHITE, 14, 1));
  LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(Ui.dp(this, 28), Ui.dp(this, 28));
  lp.setMargins(Ui.dp(this, 6), 0, Ui.dp(this, 6), 0);
  v.setLayoutParams(lp);
  v.setOnClickListener(x -> { canvas.setCaptionColor(color); persistCaption(); });
  return v;
 }

 private View filterChip(String label, String value) {
  TextView t = Ui.light(this, label, 13, true);
  t.setPadding(Ui.dp(this, 12), Ui.dp(this, 8), Ui.dp(this, 12), Ui.dp(this, 8));
  t.setBackground(Ui.shape(this, 0x33FFFFFF, 14));
  t.setOnClickListener(v -> applyFilter(value));
  LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-2, -2);
  lp.setMargins(Ui.dp(this, 4), 0, Ui.dp(this, 4), 0);
  t.setLayoutParams(lp);
  return t;
 }

 private void fillRail() {
  rail.removeAllViews();
  if (railOpen) {
   rail.addView(Icons.railItem(this, Icons.CROP, "Crop", this::crop));
   rail.addView(Icons.railItem(this, Icons.INK, "Ink", this::startInk));
   rail.addView(Icons.railItem(this, Icons.TEXT, "Text", this::startText));
   rail.addView(Icons.railItem(this, Icons.ROTATE, "Rotate", this::rotate));
   rail.addView(Icons.railItem(this, Icons.DELETE, "Delete", this::deletePage));
  }
  rail.addView(Icons.railItem(this, railOpen ? Icons.CHEVRON_UP : Icons.CHEVRON_DOWN, railOpen ? "Close" : "Tools", () -> { railOpen = !railOpen; fillRail(); }));
 }

 private ReportStore.Photo photo() { return report.photos.get(index); }

 private void showPage() {
  if (report.photos.isEmpty()) { leave(); return; }
  index = Math.max(0, Math.min(index, report.photos.size() - 1));
  ReportStore.Photo p = photo();
  Bitmap next = PageRenderer.compose(this, p, 1600);
  canvas.setPage(next);
  if (shown != null && shown != next) shown.recycle();
  shown = next;
  canvas.setStrokes(new java.util.ArrayList<>()); // already burned into compose preview? Wait - compose draws ink. For editing we should show un-inked page.
  canvas.setCaption("", p.captionX, p.captionY, p.captionSize, p.captionColor);
  counter.setText((index + 1) + "/" + report.photos.size());
  canvas.setMode(PageCanvas.MODE_VIEW);
 }

 private void showEditable() {
  ReportStore.Photo p = photo();
  ReportStore.Photo bare = p.copy();
  bare.ink = "";
  bare.caption = "";
  Bitmap next = PageRenderer.compose(this, bare, 1600);
  canvas.setPage(next);
  if (shown != null && shown != next) shown.recycle();
  shown = next;
  canvas.setStrokes(InkCodec.decode(p.ink));
  canvas.setCaption(p.caption, p.captionX, p.captionY, p.captionSize, p.captionColor);
  counter.setText((index + 1) + "/" + report.photos.size());
 }

 private void move(int delta) {
  persistVisible();
  int next = index + delta;
  if (next < 0 || next >= report.photos.size()) return;
  index = next;
  showEditable();
 }

 private void persistVisible() {
  if (report == null || report.photos.isEmpty()) return;
  ReportStore.Photo p = photo();
  p.ink = InkCodec.encode(canvas.strokes());
  p.caption = canvas.caption();
  p.captionX = canvas.captionX();
  p.captionY = canvas.captionY();
  p.captionSize = canvas.captionSize();
  p.captionColor = canvas.captionColor();
  save();
 }

 private void save() {
  try { store.save(); } catch (Exception e) { Toast.makeText(this, "Could not save document.", Toast.LENGTH_SHORT).show(); }
 }

 private void crop() {
  persistVisible();
  ReportStore.Photo p = photo();
  Intent i = new Intent(this, ScanActivity.class);
  i.putExtra("file", p.source == null ? p.file : p.source);
  i.putExtra("report", report.id);
  i.putExtra("mode", "scan");
  startActivityForResult(i, SCAN);
 }

 private void startInk() {
  persistVisible();
  showEditable();
  canvas.setMode(PageCanvas.MODE_INK);
  canvas.setInkStyle(currentInkColor, 0.012f);
  inkBar.setVisibility(View.VISIBLE);
  rail.setVisibility(View.GONE);
 }

 private void endInk() {
  persistVisible();
  inkBar.setVisibility(View.GONE);
  rail.setVisibility(View.VISIBLE);
  canvas.setMode(PageCanvas.MODE_VIEW);
  showEditable();
 }

 private void startText() {
  persistVisible();
  showEditable();
  if (photo().caption.trim().isEmpty()) editCaption();
  canvas.setMode(PageCanvas.MODE_TEXT);
  textBar.setVisibility(View.VISIBLE);
  rail.setVisibility(View.GONE);
 }

 private void editCaption() {
  EditText input = new EditText(this);
  input.setText(canvas.caption());
  input.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_MULTI_LINE);
  new AlertDialog.Builder(this).setTitle("Caption").setView(input).setNegativeButton("Cancel", null).setPositiveButton("Save", (d, w) -> {
   canvas.setCaptionText(input.getText().toString());
   persistCaption();
  }).show();
 }

 private void persistCaption() {
  photo().caption = canvas.caption();
  photo().captionX = canvas.captionX();
  photo().captionY = canvas.captionY();
  photo().captionSize = canvas.captionSize();
  photo().captionColor = canvas.captionColor();
  save();
 }

 private void endText() {
  persistCaption();
  textBar.setVisibility(View.GONE);
  rail.setVisibility(View.VISIBLE);
  canvas.setMode(PageCanvas.MODE_VIEW);
  showEditable();
 }

 private void rotate() {
  persistVisible();
  ReportStore.Photo p = photo();
  p.ink = InkCodec.encode(InkCodec.rotate(InkCodec.decode(p.ink), 90));
  float[] cap = CaptionMath.rotate(p.captionX, p.captionY, 90);
  p.captionX = cap[0]; p.captionY = cap[1];
  p.rotation = (p.rotation + 90) % 360;
  save();
  showEditable();
 }

 private void deletePage() {
  new AlertDialog.Builder(this).setMessage("Delete this page?").setNegativeButton("Cancel", null).setPositiveButton("Delete", (d, w) -> {
   ReportStore.Photo p = photo();
   report.photos.remove(index);
   deleteFiles(p);
   save();
   if (report.photos.isEmpty()) { leave(); return; }
   index = Math.min(index, report.photos.size() - 1);
   showEditable();
  }).show();
 }

 private void deleteFiles(ReportStore.Photo p) {
  new File(getFilesDir(), p.file).delete();
  if (p.source != null && !p.source.equals(p.file)) new File(getFilesDir(), p.source).delete();
 }

 private void openFilters() {
  persistVisible();
  filterBar.setVisibility(View.VISIBLE);
  rail.setVisibility(View.GONE);
 }

 private void applyFilter(String filter) {
  photo().filter = filter;
  save();
  showEditable();
 }

 private void reorder() {
  persistVisible();
  if (report.photos.size() < 2) { Toast.makeText(this, "Add at least two pages to reorder.", Toast.LENGTH_SHORT).show(); return; }
  Intent i = new Intent(this, ReorderActivity.class);
  i.putExtra("report", report.id);
  startActivityForResult(i, REORDER);
 }

 private void addPage() {
  persistVisible();
  Intent i = new Intent(this, CameraActivity.class);
  i.putExtra("report", report.id);
  startActivityForResult(i, CAMERA);
 }

 private void finishDoc() {
  persistVisible();
  try {
   File pdf = PdfBuilder.create(this, report);
   Intent preview = new Intent(this, PdfPreviewActivity.class);
   preview.putExtra("file", pdf.getName());
   startActivity(preview);
   Intent data = new Intent();
   data.putExtra("finished", true);
   setResult(RESULT_OK, data);
  } catch (Exception e) {
   Toast.makeText(this, "Could not prepare PDF: " + e.getMessage(), Toast.LENGTH_LONG).show();
  }
 }

 private void leave() {
  persistVisible();
  setResult(RESULT_OK);
  finish();
 }

 @Override public void onInkChanged() { persistVisible(); }
 @Override public void onCaptionMoved() { persistCaption(); }

 @Override protected void onActivityResult(int request, int result, Intent data) {
  super.onActivityResult(request, result, data);
  try { store.reload(); report = store.find(report.id); } catch (Exception ignored) {}
  if (report == null) { finish(); return; }
  if (request == SCAN && result == RESULT_OK && data != null) {
   ReportStore.Photo p = photo();
   String previous = p.file;
   String updated = data.getStringExtra("file");
   if (updated != null) p.file = updated;
   String source = data.getStringExtra("source");
   if (source != null) p.source = source;
   p.left = 0; p.top = 0; p.right = 1; p.bottom = 1;
   p.ink = "";
   p.rotation = 0;
   save();
   if (previous != null && !previous.equals(p.file) && !previous.equals(p.source)) new File(getFilesDir(), previous).delete();
  } else if (request == REORDER && result == RESULT_OK && data != null) {
   int[] order = data.getIntArrayExtra("order");
   if (order != null && order.length == report.photos.size()) {
    java.util.ArrayList<ReportStore.Photo> sorted = new java.util.ArrayList<>();
    boolean[] used = new boolean[order.length];
    boolean ok = true;
    for (int n : order) { if (n < 0 || n >= order.length || used[n]) { ok = false; break; } used[n] = true; sorted.add(report.photos.get(n)); }
    if (ok) { report.photos.clear(); report.photos.addAll(sorted); save(); }
   }
  }
  if (report.photos.isEmpty()) { finish(); return; }
  index = Math.min(index, report.photos.size() - 1);
  showEditable();
 }

 @Override protected void onResume() {
  super.onResume();
  if (canvas != null) showEditable();
 }

 @Override protected void onSaveInstanceState(Bundle state) {
  persistVisible();
  state.putInt("index", index);
  super.onSaveInstanceState(state);
 }

 @Override public void onBackPressed() { leave(); }
}
