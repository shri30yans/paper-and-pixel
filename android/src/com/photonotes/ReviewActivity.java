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
import android.widget.CheckBox;
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.SeekBar;
import android.widget.TextView;
import android.widget.Toast;
import java.io.File;
import java.util.ArrayList;

public class ReviewActivity extends Activity implements PageCanvas.Listener {
 private static final int SCAN = 7, REORDER = 8, CAMERA = 9, SIGN = 10, NEW_SIGN = 11;
 private ReportStore store;
 private ReportStore.Report report;
 private int index;
 private PageCanvas canvas;
 private TextView counter;
 private LinearLayout rail, inkBar, textBar, filterBar, markBar, stampBar;
 private boolean railOpen = true;
 private Bitmap shown;
 private int currentInkColor = 0xFFE53935;
 private boolean dateOnStamp;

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
  cp.bottomMargin = Ui.dp(this, 210);
  root.addView(canvas, cp);

  View back = Icons.chrome(this, Icons.BACK, this::leave);
  back.setContentDescription("Back");
  FrameLayout.LayoutParams bp = new FrameLayout.LayoutParams(Ui.dp(this, 44), Ui.dp(this, 44), Gravity.TOP | Gravity.LEFT);
  bp.setMargins(Ui.dp(this, 8), Ui.dp(this, 10), 0, 0);
  root.addView(back, bp);

  counter = Ui.pill(this, "1/1");
  FrameLayout.LayoutParams ctp = new FrameLayout.LayoutParams(-2, -2, Gravity.TOP | Gravity.CENTER_HORIZONTAL);
  ctp.topMargin = Ui.dp(this, 16);
  root.addView(counter, ctp);

  View settings = Icons.chrome(this, Icons.TUNE, this::documentOptions);
  settings.setContentDescription("Document options");
  FrameLayout.LayoutParams sp = new FrameLayout.LayoutParams(Ui.dp(this, 44), Ui.dp(this, 44), Gravity.TOP | Gravity.RIGHT);
  sp.setMargins(0, Ui.dp(this, 10), Ui.dp(this, 8), 0);
  root.addView(settings, sp);

  rail = Ui.column(this);
  rail.setBackground(Ui.glass(this, 18));
  rail.setPadding(Ui.dp(this, 2), Ui.dp(this, 6), Ui.dp(this, 2), Ui.dp(this, 6));
  FrameLayout.LayoutParams rp = new FrameLayout.LayoutParams(Ui.dp(this, 132), -2, Gravity.RIGHT | Gravity.CENTER_VERTICAL);
  rp.rightMargin = Ui.dp(this, 10);
  root.addView(rail, rp);
  fillRail();

  inkBar = toolColumn();
  LinearLayout inkColorsRow = Ui.row(this);
  inkColorsRow.setGravity(Gravity.CENTER);
  inkColorsRow.addView(swatch(0xFFE53935)); inkColorsRow.addView(swatch(0xFF1E88E5)); inkColorsRow.addView(swatch(0xFF111111)); inkColorsRow.addView(swatch(0xFFFDD835));
  refreshInkSwatches();
  LinearLayout inkActions = Ui.row(this);
  inkActions.setGravity(Gravity.CENTER);
  inkActions.addView(Icons.labeled(this, Icons.INK, "Thin", Color.WHITE, () -> canvas.setInkStyle(currentInkColor, 0.008f)), Ui.weight(1));
  inkActions.addView(Icons.labeled(this, Icons.INK, "Bold", Color.WHITE, () -> canvas.setInkStyle(currentInkColor, 0.022f)), Ui.weight(1));
  inkActions.addView(Icons.labeled(this, Icons.UNDO, "Undo", Color.WHITE, () -> canvas.undo()), Ui.weight(1));
  inkActions.addView(Icons.labeled(this, Icons.CLEAR, "Clear", Color.WHITE, () -> canvas.clearInk()), Ui.weight(1));
  inkActions.addView(Icons.labeled(this, Icons.CHECK, "Done", Color.WHITE, this::endInk), Ui.weight(1));
  inkBar.addView(inkColorsRow, new LinearLayout.LayoutParams(-1, -2));
  inkBar.addView(inkActions, new LinearLayout.LayoutParams(-1, -2));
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
  root.addView(stripHost(textBar), stripLp());

  markBar = toolStrip();
  markBar.addView(Icons.labeled(this, Icons.MARK, "Arrow", Color.WHITE, () -> canvas.setMarkType("arrow")));
  markBar.addView(Icons.labeled(this, Icons.MARK, "Circle", Color.WHITE, () -> canvas.setMarkType("circle")));
  markBar.addView(Icons.labeled(this, Icons.MARK, "Rect", Color.WHITE, () -> canvas.setMarkType("rect")));
  markBar.addView(Icons.labeled(this, Icons.MARK, "123", Color.WHITE, () -> canvas.setMarkType("marker")));
  markBar.addView(Icons.labeled(this, Icons.UNDO, "Undo", Color.WHITE, () -> canvas.undo()));
  markBar.addView(Icons.labeled(this, Icons.CHECK, "Done", Color.WHITE, this::endMark));
  root.addView(stripHost(markBar), stripLp());

  stampBar = toolStrip();
  stampBar.addView(Icons.labeled(this, Icons.SIGN, "Vault", Color.WHITE, this::pickSignature));
  stampBar.addView(Icons.labeled(this, Icons.PLUS, "New", Color.WHITE, () -> startActivityForResult(new Intent(this, SignatureActivity.class), NEW_SIGN)));
  stampBar.addView(Icons.labeled(this, Icons.CLEAR, "Smaller", Color.WHITE, () -> canvas.resizeSelectedStamp(-0.04f)));
  stampBar.addView(Icons.labeled(this, Icons.PLUS, "Larger", Color.WHITE, () -> canvas.resizeSelectedStamp(0.04f)));
  stampBar.addView(Icons.labeled(this, Icons.DOC, "Date", Color.WHITE, () -> dateOnStamp = !dateOnStamp));
  stampBar.addView(Icons.labeled(this, Icons.CHECK, "Done", Color.WHITE, this::endStamp));
  root.addView(stripHost(stampBar), stripLp());

  filterBar = toolStrip();
  filterBar.addView(filterChip("Original", "original"));
  filterBar.addView(filterChip("Document", "document"));
  filterBar.addView(filterChip("Gray", "gray"));
  filterBar.addView(filterChip("Bright", "bright"));
  filterBar.addView(Icons.labeled(this, Icons.CHECK, "Done", Color.WHITE, () -> { setStripVisible(filterBar, false); rail.setVisibility(View.VISIBLE); }));
  root.addView(stripHost(filterBar), stripLp());

  LinearLayout bottom = Ui.column(this);
  bottom.setPadding(Ui.dp(this, 16), Ui.dp(this, 4), Ui.dp(this, 16), Ui.dp(this, 14));
  root.addView(bottom, new FrameLayout.LayoutParams(-1, -2, Gravity.BOTTOM));
  LinearLayout tools = Ui.row(this);
  tools.setGravity(Gravity.CENTER);
  bottom.addView(tools, new LinearLayout.LayoutParams(-1, Ui.dp(this, 64)));
  tools.addView(Icons.labeled(this, Icons.FILTERS, "Filters", Color.WHITE, this::openFilters), Ui.weight(1));
  tools.addView(Icons.labeled(this, Icons.REORDER, "Reorder", Color.WHITE, this::reorder), Ui.weight(1));
  tools.addView(Icons.labeled(this, Icons.ADD, "Add", Color.WHITE, this::addPage), Ui.weight(1));
  bottom.addView(Ui.cta(this, "✓  Finish", this::finishDoc), new LinearLayout.LayoutParams(-1, Ui.dp(this, 52)));

  canvas.setOnTouchListener((v, e) -> {
   if (canvasMode() != PageCanvas.MODE_VIEW) return false;
   if (e.getAction() == android.view.MotionEvent.ACTION_UP && e.getPointerCount() == 1) {
    if (e.getX() < canvas.getWidth() * 0.18f) move(-1);
    else if (e.getX() > canvas.getWidth() * 0.82f) move(1);
   }
   return false;
  });
 }

 private int canvasMode() {
  if (inkBar.getVisibility() == View.VISIBLE) return PageCanvas.MODE_INK;
  if (textBar.getVisibility() == View.VISIBLE) return PageCanvas.MODE_TEXT;
  if (markBar.getVisibility() == View.VISIBLE) return PageCanvas.MODE_MARK;
  if (stampBar.getVisibility() == View.VISIBLE) return PageCanvas.MODE_STAMP;
  return PageCanvas.MODE_VIEW;
 }

 private FrameLayout.LayoutParams stripLp() {
  FrameLayout.LayoutParams lp = new FrameLayout.LayoutParams(-1, -2, Gravity.BOTTOM);
  lp.bottomMargin = Ui.dp(this, 156);
  lp.leftMargin = Ui.dp(this, 12);
  lp.rightMargin = Ui.dp(this, 12);
  return lp;
 }

 private LinearLayout toolColumn() {
  LinearLayout bar = Ui.column(this);
  bar.setPadding(Ui.dp(this, 8), Ui.dp(this, 8), Ui.dp(this, 8), Ui.dp(this, 8));
  bar.setBackground(Ui.glass(this, 16));
  bar.setVisibility(View.GONE);
  return bar;
 }

 private LinearLayout toolStrip() {
  LinearLayout bar = new LinearLayout(this) {
   @Override protected void onMeasure(int widthMeasureSpec, int heightMeasureSpec) {
    super.onMeasure(MeasureSpec.makeMeasureSpec(0, MeasureSpec.UNSPECIFIED), heightMeasureSpec);
   }
  };
  bar.setOrientation(LinearLayout.HORIZONTAL);
  bar.setGravity(Gravity.CENTER_VERTICAL);
  bar.setPadding(Ui.dp(this, 8), Ui.dp(this, 6), Ui.dp(this, 8), Ui.dp(this, 6));
  bar.setVisibility(View.GONE);
  return bar;
 }

 private android.widget.HorizontalScrollView stripHost(LinearLayout bar) {
  android.widget.HorizontalScrollView scroll = new android.widget.HorizontalScrollView(this);
  scroll.setHorizontalScrollBarEnabled(false);
  scroll.setBackground(Ui.glass(this, 16));
  scroll.addView(bar, new android.widget.HorizontalScrollView.LayoutParams(-2, -2));
  scroll.setVisibility(View.GONE);
  bar.setTag(scroll);
  return scroll;
 }

 private void setStripVisible(LinearLayout bar, boolean visible) {
  bar.setVisibility(visible ? View.VISIBLE : View.GONE);
  if (bar.getTag() instanceof View) ((View) bar.getTag()).setVisibility(visible ? View.VISIBLE : View.GONE);
 }

 private final java.util.ArrayList<View> inkSwatches = new ArrayList<>();
 private final int[] inkColors = {0xFFE53935, 0xFF1E88E5, 0xFF111111, 0xFFFDD835};

 private View swatch(int color) {
  View v = new View(this);
  paintInkSwatch(v, color);
  LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(Ui.dp(this, 28), Ui.dp(this, 28));
  lp.setMargins(Ui.dp(this, 4), 0, Ui.dp(this, 4), 0);
  v.setLayoutParams(lp);
  v.setOnClickListener(x -> {
   currentInkColor = color;
   canvas.setInkStyle(color, 0.012f);
   refreshInkSwatches();
  });
  inkSwatches.add(v);
  return v;
 }

 private void paintInkSwatch(View v, int color) {
  boolean selected = color == currentInkColor;
  if (selected) v.setBackground(Ui.stroke(this, color, Color.WHITE, 14, 2));
  else if (color == 0xFF111111) v.setBackground(Ui.stroke(this, color, 0xFFC5CAD1, 14, 1));
  else v.setBackground(Ui.shape(this, color, 14));
 }

 private void refreshInkSwatches() {
  for (int i = 0; i < inkSwatches.size(); i++) paintInkSwatch(inkSwatches.get(i), inkColors[i]);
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
   rail.addView(Icons.railItem(this, Icons.MARK, "Mark", this::startMark));
   rail.addView(Icons.railItem(this, Icons.SIGN, "Sign", this::startStamp));
   rail.addView(Icons.railItem(this, Icons.ROTATE, "Rotate", this::rotate));
   rail.addView(Icons.railItem(this, Icons.DELETE, "Delete", this::deletePage));
  }
  rail.addView(Icons.railItem(this, railOpen ? Icons.CHEVRON_UP : Icons.CHEVRON_DOWN, railOpen ? "Close" : "Tools", () -> { railOpen = !railOpen; fillRail(); }));
 }

 private ReportStore.Photo photo() { return report.photos.get(index); }

 private void showEditable() {
  ReportStore.Photo p = photo();
  ReportStore.Photo bare = p.copy();
  bare.ink = ""; bare.caption = ""; bare.marks = ""; bare.stamps = "";
  Bitmap next = PageRenderer.compose(this, bare, 1600, report.dateStamp);
  canvas.setPage(next);
  shown = next;
  canvas.setStrokes(InkCodec.decode(p.ink));
  canvas.setMarks(MarkCodec.decode(p.marks));
  canvas.setStamps(StampCodec.decode(p.stamps));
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
  p.marks = MarkCodec.encode(canvas.marks());
  p.stamps = StampCodec.encode(canvas.stamps());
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
  i.putExtra("page", index);
  startActivityForResult(i, SCAN);
 }

 private void hideBars() {
  inkBar.setVisibility(View.GONE); setStripVisible(textBar, false); setStripVisible(markBar, false); setStripVisible(stampBar, false); setStripVisible(filterBar, false);
 }

 private void startInk() {
  persistVisible(); showEditable(); hideBars();
  canvas.setMode(PageCanvas.MODE_INK); canvas.setInkStyle(currentInkColor, 0.012f);
  inkBar.setVisibility(View.VISIBLE); rail.setVisibility(View.GONE);
 }
 private void endInk() { persistVisible(); hideBars(); rail.setVisibility(View.VISIBLE); canvas.setMode(PageCanvas.MODE_VIEW); showEditable(); }

 private void startText() {
  persistVisible(); showEditable(); hideBars();
  if (photo().caption.trim().isEmpty()) editCaption();
  canvas.setMode(PageCanvas.MODE_TEXT); setStripVisible(textBar, true); rail.setVisibility(View.GONE);
 }
 private void editCaption() {
  EditText input = new EditText(this);
  input.setText(canvas.caption());
  input.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_MULTI_LINE);
  new AlertDialog.Builder(this).setTitle("Caption").setView(input).setNegativeButton("Cancel", null).setPositiveButton("Save", (d, w) -> {
   canvas.setCaptionText(input.getText().toString()); persistCaption();
  }).show();
 }
 private void persistCaption() {
  photo().caption = canvas.caption(); photo().captionX = canvas.captionX(); photo().captionY = canvas.captionY();
  photo().captionSize = canvas.captionSize(); photo().captionColor = canvas.captionColor(); save();
 }
 private void endText() { persistCaption(); hideBars(); rail.setVisibility(View.VISIBLE); canvas.setMode(PageCanvas.MODE_VIEW); showEditable(); }

 private void startMark() {
  persistVisible(); showEditable(); hideBars();
  canvas.setMode(PageCanvas.MODE_MARK); canvas.setMarkType("arrow"); canvas.setInkStyle(currentInkColor, 0.012f);
  setStripVisible(markBar, true); rail.setVisibility(View.GONE);
 }
 private void endMark() { persistVisible(); hideBars(); rail.setVisibility(View.VISIBLE); canvas.setMode(PageCanvas.MODE_VIEW); showEditable(); }

 private void startStamp() {
  persistVisible(); showEditable(); hideBars();
  canvas.setMode(PageCanvas.MODE_STAMP); setStripVisible(stampBar, true); rail.setVisibility(View.GONE);
 }
 private void endStamp() { persistVisible(); hideBars(); rail.setVisibility(View.VISIBLE); canvas.setMode(PageCanvas.MODE_VIEW); showEditable(); }

 private void pickSignature() {
  ArrayList<String> files = new SignatureStore(this).list();
  if (files.isEmpty()) { startActivityForResult(new Intent(this, SignatureActivity.class), NEW_SIGN); return; }
  String[] labels = new String[files.size()];
  for (int i = 0; i < files.size(); i++) labels[i] = "Signature " + (i + 1);
  new AlertDialog.Builder(this).setTitle("Saved signatures").setItems(labels, (d, which) -> canvas.addStamp(files.get(which), dateOnStamp)).show();
 }

 private void rotate() {
  persistVisible();
  ReportStore.Photo p = photo();
  p.ink = InkCodec.encode(InkCodec.rotate(InkCodec.decode(p.ink), 90));
  p.marks = MarkCodec.encode(MarkCodec.rotate(MarkCodec.decode(p.marks), 90));
  p.stamps = StampCodec.encode(StampCodec.rotate(StampCodec.decode(p.stamps), 90));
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

 private void openFilters() { persistVisible(); hideBars(); setStripVisible(filterBar, true); rail.setVisibility(View.GONE); }
 private void applyFilter(String filter) { photo().filter = filter; save(); showEditable(); }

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

 private void documentOptions() {
  persistVisible();
  LinearLayout box = Ui.column(this);
  box.setPadding(Ui.dp(this, 20), Ui.dp(this, 8), Ui.dp(this, 20), Ui.dp(this, 8));
  CheckBox cover = new CheckBox(this); cover.setText("Cover page"); cover.setChecked(report.includeCover);
  EditText title = field("Cover title", report.coverTitle);
  EditText place = field("Project or address", report.coverPlace);
  EditText author = field("Author", report.coverAuthor);
  EditText date = field("Date", report.coverDate);
  CheckBox numbers = new CheckBox(this); numbers.setText("Page numbers"); numbers.setChecked(report.pageNumbers);
  CheckBox stamps = new CheckBox(this); stamps.setText("Date stamp on photos"); stamps.setChecked(report.dateStamp);
  TextView layout = Ui.text(this, "Layout: " + (report.layout == 1 ? "1-up" : report.layout + "-up") + "  (tap to change)", 14, true);
  layout.setOnClickListener(v -> { report.layout = report.layout == 1 ? 2 : report.layout == 2 ? 4 : 1; layout.setText("Layout: " + (report.layout == 1 ? "1-up" : report.layout + "-up") + "  (tap to change)"); });
  EditText divider = field("Section divider after this page", "");
  box.addView(cover); box.addView(title); box.addView(place); box.addView(author); box.addView(date);
  box.addView(numbers); box.addView(stamps); box.addView(layout); box.addView(divider);
  new AlertDialog.Builder(this).setTitle("Document options").setView(box).setNegativeButton("Cancel", null).setPositiveButton("Save", (d, w) -> {
   report.includeCover = cover.isChecked();
   report.coverTitle = title.getText().toString();
   report.coverPlace = place.getText().toString();
   report.coverAuthor = author.getText().toString();
   report.coverDate = date.getText().toString();
   report.pageNumbers = numbers.isChecked();
   report.dateStamp = stamps.isChecked();
   String section = divider.getText().toString().trim();
   if (!section.isEmpty()) report.dividers = (report.dividers == null || report.dividers.isEmpty() ? "" : report.dividers + "|") + (index + 1) + ":" + section.replace("|", " ").replace(":", " ");
   save();
   showEditable();
  }).show();
 }

 private EditText field(String hint, String value) {
  EditText e = new EditText(this); e.setHint(hint); e.setText(value == null ? "" : value); e.setSingleLine(); return e;
 }

 private void finishDoc() {
  persistVisible();
  android.app.Dialog dialog = new android.app.Dialog(this);
  dialog.requestWindowFeature(android.view.Window.FEATURE_NO_TITLE);
  LinearLayout sheet = Ui.column(this);
  sheet.setBackground(Ui.sheet(this));
  sheet.setPadding(Ui.dp(this, 18), Ui.dp(this, 10), Ui.dp(this, 18), Ui.dp(this, 18));

  View handle = new View(this);
  handle.setBackground(Ui.shape(this, 0x66FFFFFF, 2));
  LinearLayout.LayoutParams handleLp = new LinearLayout.LayoutParams(Ui.dp(this, 36), Ui.dp(this, 4));
  handleLp.gravity = Gravity.CENTER_HORIZONTAL;
  handleLp.bottomMargin = Ui.dp(this, 12);
  sheet.addView(handle, handleLp);

  LinearLayout header = Ui.row(this);
  TextView title = Ui.light(this, "Export size", 18, true);
  header.addView(title, new LinearLayout.LayoutParams(0, -2, 1));
  View close = Icons.button(this, Icons.CLOSE, Color.WHITE, 40, 20, dialog::dismiss);
  close.setContentDescription("Close");
  header.addView(close, new LinearLayout.LayoutParams(Ui.dp(this, 40), Ui.dp(this, 40)));
  sheet.addView(header);
  TextView hint = Ui.light(this, "Choose a size before the PDF is prepared.", 13, false);
  hint.setPadding(0, Ui.dp(this, 2), 0, Ui.dp(this, 12));
  sheet.addView(hint);

  addExportOption(sheet, dialog, ExportPreset.ORIGINAL);
  addExportOption(sheet, dialog, ExportPreset.EMAIL);
  addExportOption(sheet, dialog, ExportPreset.UNDER_2MB);
  addExportOption(sheet, dialog, ExportPreset.SMALLEST);

  dialog.setContentView(sheet);
  android.view.Window window = dialog.getWindow();
  if (window != null) {
   window.setBackgroundDrawable(new android.graphics.drawable.ColorDrawable(Color.TRANSPARENT));
   window.setLayout(-1, -2);
   window.setGravity(Gravity.BOTTOM);
   window.setDimAmount(0.55f);
  }
  dialog.show();
 }

 private void addExportOption(LinearLayout sheet, android.app.Dialog dialog, String preset) {
  LinearLayout row = Ui.column(this);
  row.setPadding(Ui.dp(this, 14), Ui.dp(this, 12), Ui.dp(this, 14), Ui.dp(this, 12));
  row.setBackground(Ui.stroke(this, 0xFF22242A, Ui.HAIRLINE, 14, 1));
  TextView name = Ui.light(this, ExportPreset.label(preset), 16, true);
  TextView detail = Ui.light(this, ExportPreset.subtitle(preset) + "  ·  " + ExportPreset.targetLabel(preset), 13, false);
  detail.setPadding(0, Ui.dp(this, 3), 0, 0);
  detail.setMaxLines(2);
  row.addView(name);
  row.addView(detail);
  row.setOnClickListener(v -> { dialog.dismiss(); exportWith(preset); });
  row.setClickable(true);
  row.setContentDescription(ExportPreset.label(preset));
  LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-1, -2);
  lp.bottomMargin = Ui.dp(this, 8);
  sheet.addView(row, lp);
 }

 private void exportWith(String preset) {
  report.exportPreset = preset;
  save();
  Toast.makeText(this, "Preparing " + ExportPreset.label(preset) + " PDF…", Toast.LENGTH_SHORT).show();
  new Thread(() -> {
   try {
    File pdf = PdfBuilder.create(this, report);
    runOnUiThread(() -> {
     if (isFinishing()) return;
     new AlertDialog.Builder(this).setTitle("PDF ready").setMessage(ExportPreset.label(preset) + " · " + ExportPreset.formatSize(pdf.length())).setNegativeButton("Share", (d, w) -> share(pdf)).setPositiveButton("Preview", (d, w) -> {
      Intent preview = new Intent(this, PdfPreviewActivity.class);
      preview.putExtra("file", pdf.getName());
      preview.putExtra("name", MainActivity.pdfName(report));
      startActivity(preview);
     }).show();
     Intent data = new Intent();
     data.putExtra("finished", true);
     setResult(RESULT_OK, data);
    });
   } catch (Exception e) {
    runOnUiThread(() -> { if (!isFinishing()) Toast.makeText(this, "Could not prepare PDF: " + e.getMessage(), Toast.LENGTH_LONG).show(); });
   }
  }).start();
 }

 private void share(File pdf) {
  Intent i = new Intent(Intent.ACTION_SEND);
  i.setType("application/pdf");
  i.putExtra(Intent.EXTRA_STREAM, android.net.Uri.parse("content://" + getPackageName() + ".files/" + pdf.getName()));
  i.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
  startActivity(Intent.createChooser(i, "Share PDF"));
 }

 private void leave() { persistVisible(); setResult(RESULT_OK); finish(); }

 @Override public void onInkChanged() { persistVisible(); }
 @Override public void onCaptionMoved() { persistCaption(); }
 @Override public void onMarksChanged() { persistVisible(); }
 @Override public void onStampsChanged() { persistVisible(); }

 @Override protected void onActivityResult(int request, int result, Intent data) {
  super.onActivityResult(request, result, data);
  try { store.reload(); report = store.find(report.id); } catch (Exception ignored) {}
  if (report == null) { finish(); return; }
  if (request == SCAN && result == RESULT_OK) {
   ReportStore.Photo p = photo();
   p.ink = ""; p.marks = ""; p.rotation = 0;
   save();
  } else if (request == REORDER && result == RESULT_OK && data != null) {
   int[] order = data.getIntArrayExtra("order");
   if (order != null && order.length == report.photos.size()) {
    java.util.ArrayList<ReportStore.Photo> sorted = new java.util.ArrayList<>();
    boolean[] used = new boolean[order.length];
    boolean ok = true;
    for (int n : order) { if (n < 0 || n >= order.length || used[n]) { ok = false; break; } used[n] = true; sorted.add(report.photos.get(n)); }
    if (ok) { report.photos.clear(); report.photos.addAll(sorted); save(); }
   }
  } else if ((request == NEW_SIGN || request == SIGN) && result == RESULT_OK && data != null && data.getStringExtra("file") != null) {
   canvas.addStamp(data.getStringExtra("file"), dateOnStamp);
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

 @Override protected void onDestroy() {
  if (canvas != null) canvas.setPage(null);
  Bitmaps.recycle(shown);
  shown = null;
  super.onDestroy();
 }
}
