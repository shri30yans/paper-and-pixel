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
 private LinearLayout toolStripBar, textBar, filterBar, markBar, stampBar, markupTray, markupBar, markupPopover, shapesPopover, colorSheet, dateChip, selectionBar;
 private View finishBar, toolsHost, undoBtn, redoBtn;
 private Bitmap shown;
 private boolean dateOnStamp, eyedropper;
 private final MarkupUi.State markup = new MarkupUi.State();
 private String inkSnapshot = "", shapesSnapshot = "";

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
  root.setClipChildren(false);
  setContentView(root);
  Ui.darkBars(this, root);

  canvas = new PageCanvas(this);
  canvas.setListener(this);
  FrameLayout.LayoutParams cp = new FrameLayout.LayoutParams(-1, -1);
  cp.topMargin = Ui.dp(this, 64);
  cp.bottomMargin = Ui.dp(this, 188);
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
  dateChip = Icons.labeled(this, Icons.DOC, "Date", Color.WHITE, this::toggleStampDate);
  stampBar.addView(dateChip);
  stampBar.addView(Icons.labeled(this, Icons.CHECK, "Done", Color.WHITE, this::endStamp));
  root.addView(stripHost(stampBar), stripLp());

  filterBar = toolStrip();
  filterBar.addView(filterChip("Original", "original"));
  filterBar.addView(filterChip("Document", "document"));
  filterBar.addView(filterChip("Gray", "gray"));
  filterBar.addView(filterChip("Bright", "bright"));
  filterBar.addView(Icons.labeled(this, Icons.CHECK, "Done", Color.WHITE, () -> { setStripVisible(filterBar, false); showEditorChrome(true); }));
  root.addView(stripHost(filterBar), stripLp());

  android.widget.HorizontalScrollView toolsScroll = new android.widget.HorizontalScrollView(this);
  toolsScroll.setHorizontalScrollBarEnabled(false);
  toolsScroll.setClipToPadding(false);
  toolsScroll.setPadding(Ui.dp(this, 12), 0, Ui.dp(this, 28), 0);
  toolStripBar = Ui.row(this);
  toolStripBar.addView(circleTool(Icons.CROP, "Crop", this::crop));
  toolStripBar.addView(circleTool(Icons.FILTERS, "Filters", this::openFilters));
  toolStripBar.addView(circleTool(Icons.INK, "Markup", this::startInk));
  toolStripBar.addView(circleTool(Icons.TEXT, "Text", this::startText));
  toolStripBar.addView(circleTool(Icons.MARK, "Mark", this::startMark));
  toolStripBar.addView(circleTool(Icons.SIGN, "Sign", this::startStamp));
  toolStripBar.addView(circleTool(Icons.ROTATE, "Rotate", this::rotate));
  toolStripBar.addView(circleTool(Icons.REORDER, "Reorder", this::reorder));
  toolStripBar.addView(circleTool(Icons.ADD, "Add", this::addPage));
  toolStripBar.addView(circleTool(Icons.DELETE, "Delete", this::deletePage));
  toolsScroll.addView(toolStripBar);
  toolsHost = toolsScroll;
  FrameLayout.LayoutParams toolsLp = new FrameLayout.LayoutParams(-1, Ui.dp(this, 92), Gravity.BOTTOM);
  toolsLp.bottomMargin = Ui.dp(this, 72);
  root.addView(toolsScroll, toolsLp);

  LinearLayout bottomBar = Ui.row(this);
  bottomBar.setPadding(Ui.dp(this, 16), 0, Ui.dp(this, 16), Ui.dp(this, 16));
  TextView cancelEdit = Ui.light(this, "Cancel", 15, true);
  cancelEdit.setGravity(Gravity.CENTER);
  cancelEdit.setBackground(Ui.shape(this, 0xFF242426, 18));
  cancelEdit.setPadding(Ui.dp(this, 18), Ui.dp(this, 10), Ui.dp(this, 18), Ui.dp(this, 10));
  cancelEdit.setOnClickListener(v -> leave());
  cancelEdit.setContentDescription("Cancel");
  TextView finishEdit = Ui.light(this, "Finish", 15, true);
  finishEdit.setGravity(Gravity.CENTER);
  finishEdit.setTextColor(0xFF1C1C1E);
  finishEdit.setBackground(Ui.shape(this, 0xFFE5A93B, 18));
  finishEdit.setPadding(Ui.dp(this, 20), Ui.dp(this, 10), Ui.dp(this, 20), Ui.dp(this, 10));
  finishEdit.setOnClickListener(v -> finishDoc());
  finishEdit.setContentDescription("Finish");
  bottomBar.addView(cancelEdit);
  View spacer = new View(this);
  bottomBar.addView(spacer, new LinearLayout.LayoutParams(0, 1, 1));
  bottomBar.addView(finishEdit);
  finishBar = bottomBar;
  root.addView(bottomBar, new FrameLayout.LayoutParams(-1, -2, Gravity.BOTTOM));

  MarkupUi.Host host = markupHost();
  markupPopover = MarkupUi.popover(this, markup, host);
  markupPopover.setVisibility(View.GONE);
  FrameLayout.LayoutParams popLp = new FrameLayout.LayoutParams(Ui.dp(this, 252), -2, Gravity.BOTTOM | Gravity.LEFT);
  popLp.setMargins(Ui.dp(this, 16), 0, 0, Ui.dp(this, 168));
  root.addView(markupPopover, popLp);

  shapesPopover = MarkupUi.shapesPopover(this, markup, host);
  shapesPopover.setVisibility(View.GONE);
  FrameLayout.LayoutParams shapePopLp = new FrameLayout.LayoutParams(Ui.dp(this, 280), -2, Gravity.BOTTOM | Gravity.CENTER_HORIZONTAL);
  shapePopLp.setMargins(0, 0, 0, Ui.dp(this, 168));
  root.addView(shapesPopover, shapePopLp);

  selectionBar = selectionActions();
  selectionBar.setVisibility(View.GONE);
  root.addView(selectionBar, new FrameLayout.LayoutParams(-2, -2, Gravity.TOP | Gravity.LEFT));

  colorSheet = MarkupUi.colorSheet(this, markup, host, () -> colorSheet.setVisibility(View.GONE));
  colorSheet.setVisibility(View.GONE);
  FrameLayout.LayoutParams colorLp = new FrameLayout.LayoutParams(-1, -2, Gravity.BOTTOM);
  colorLp.setMargins(Ui.dp(this, 16), 0, Ui.dp(this, 16), Ui.dp(this, 168));
  root.addView(colorSheet, colorLp);

  markupTray = MarkupUi.tray(this, markup, host, this::toggleColorSheet);
  markupTray.setVisibility(View.GONE);
  FrameLayout.LayoutParams trayLp = new FrameLayout.LayoutParams(-1, -2, Gravity.BOTTOM | Gravity.CENTER_HORIZONTAL);
  trayLp.setMargins(Ui.dp(this, 12), 0, Ui.dp(this, 12), Ui.dp(this, 64));
  root.addView(markupTray, trayLp);

  markupBar = Ui.row(this);
  markupBar.setPadding(Ui.dp(this, 20), Ui.dp(this, 8), Ui.dp(this, 20), Ui.dp(this, 14));
  TextView cancel = Ui.light(this, "Cancel", 16, true);
  cancel.setTextColor(0xFFFFC107);
  cancel.setOnClickListener(v -> cancelInk());
  cancel.setContentDescription("Cancel");
  LinearLayout history = Ui.row(this);
  history.setGravity(Gravity.CENTER);
  undoBtn = Icons.button(this, Icons.UNDO, Color.WHITE, 40, 20, this::undoMarkup);
  undoBtn.setContentDescription("Undo");
  redoBtn = Icons.button(this, Icons.REDO, Color.WHITE, 40, 20, this::redoMarkup);
  redoBtn.setContentDescription("Redo");
  history.addView(undoBtn, new LinearLayout.LayoutParams(Ui.dp(this, 40), Ui.dp(this, 40)));
  history.addView(redoBtn, new LinearLayout.LayoutParams(Ui.dp(this, 40), Ui.dp(this, 40)));
  TextView done = Ui.light(this, "Done", 16, true);
  done.setTextColor(0xFFFFC107);
  done.setGravity(Gravity.RIGHT);
  done.setOnClickListener(v -> endInk());
  done.setContentDescription("Done");
  markupBar.addView(cancel, new LinearLayout.LayoutParams(0, -2, 1));
  markupBar.addView(history, new LinearLayout.LayoutParams(0, -2, 1));
  markupBar.addView(done, new LinearLayout.LayoutParams(0, -2, 1));
  markupBar.setVisibility(View.GONE);
  root.addView(markupBar, new FrameLayout.LayoutParams(-1, -2, Gravity.BOTTOM));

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
  if (eyedropper) return PageCanvas.MODE_EYEDROPPER;
  if (markupTray != null && markupTray.getVisibility() == View.VISIBLE) return PageCanvas.MODE_INK;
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

 private View circleTool(int icon, String label, Runnable action) {
  LinearLayout box = Ui.column(this);
  box.setGravity(Gravity.CENTER);
  box.setPadding(Ui.dp(this, 5), 0, Ui.dp(this, 5), 0);
  View circle = Icons.circle(this, icon, 0xFF1E1E20, Color.WHITE, 56, action);
  circle.setBackground(Ui.shape(this, 0xFF1E1E20, 28));
  box.addView(circle, new LinearLayout.LayoutParams(Ui.dp(this, 56), Ui.dp(this, 56)));
  TextView t = Ui.light(this, label, 12, false);
  t.setTextColor(0xCCFFFFFF);
  t.setGravity(Gravity.CENTER);
  t.setPadding(0, Ui.dp(this, 6), 0, 0);
  box.addView(t);
  box.setOnClickListener(v -> action.run());
  box.setContentDescription(label);
  box.setClickable(true);
  return box;
 }

 private void showEditorChrome(boolean show) {
  if (toolsHost != null) toolsHost.setVisibility(show ? View.VISIBLE : View.GONE);
  if (finishBar != null) finishBar.setVisibility(show ? View.VISIBLE : View.GONE);
 }

 private MarkupUi.Host markupHost() {
  return new MarkupUi.Host() {
   public void onTool(String style) { selectMarkupTool(style); }
   public void onUndo() { undoMarkup(); }
   public void onColor(int color) {
    if (canvas.hasSelection()) canvas.recolorSelection(markup.ink());
    applyMarkupStyle();
   }
   public void onWidth(float width) { markup.width = width; applyMarkupStyle(); }
   public void onOpacity(int opacity) { markup.opacity = opacity; applyMarkupStyle(); if (canvas.hasSelection()) canvas.recolorSelection(markup.ink()); }
   public void onResetTool() {
    markup.width = InkCodec.defaultWidth(markup.style);
    markup.opacity = InkCodec.defaultOpacity(markup.style);
    applyMarkupStyle();
   }
   public void onEyedropper() { startEyedropper(); }
   public void onLasso() { selectLasso(); }
   public void onShapes() { selectShapes(); }
   public void onShapeType(String type) {
    markup.shapeType = ShapeCodec.normalize(type);
    canvas.setShapeType(markup.shapeType);
    MarkupUi.refreshShapesPopover(shapesPopover, markup);
    refreshTray();
   }
   public void onShapeDefault() {
    markup.width = ShapeCodec.defaultWidth();
    markup.opacity = 255;
    applyMarkupStyle();
    MarkupUi.refreshShapesPopover(shapesPopover, markup);
   }
  };
 }

 private void refreshTray() {
  if (markupTray == null) return;
  markupTray.invalidate();
  invalidateTree(markupTray);
  MarkupUi.revealActiveTool(markupTray, markup);
 }

 private void invalidateTree(View view) {
  view.invalidate();
  if (view instanceof android.view.ViewGroup) {
   android.view.ViewGroup group = (android.view.ViewGroup) view;
   for (int i = 0; i < group.getChildCount(); i++) invalidateTree(group.getChildAt(i));
  }
 }

 private void undoMarkup() { canvas.undo(); refreshHistoryButtons(); }
 private void redoMarkup() { canvas.redo(); refreshHistoryButtons(); }

 private void refreshHistoryButtons() {
  paintHistory(undoBtn, canvas != null && canvas.canUndo());
  paintHistory(redoBtn, canvas != null && canvas.canRedo());
 }

 private void paintHistory(View button, boolean enabled) {
  if (!(button instanceof Icons.IconView)) return;
  button.setEnabled(enabled);
  button.setAlpha(enabled ? 1f : 0.35f);
 }

 private LinearLayout selectionActions() {
  LinearLayout bar = Ui.row(this);
  bar.setPadding(Ui.dp(this, 10), Ui.dp(this, 8), Ui.dp(this, 10), Ui.dp(this, 8));
  bar.setBackground(Ui.shape(this, 0xFF2C2C2E, 16));
  bar.addView(selectionAction("Colour", Icons.MARK, () -> { colorSheet.setVisibility(View.VISIBLE); MarkupUi.refreshColorSheet(colorSheet, markup); }));
  bar.addView(selectionAction("Copy", Icons.COPY, () -> canvas.copySelection()));
  bar.addView(selectionAction("Cut", Icons.CUT, () -> canvas.cutSelection()));
  bar.addView(selectionAction("Delete", Icons.DELETE, () -> canvas.deleteSelection()));
  return bar;
 }

 private View selectionAction(String label, int icon, Runnable action) {
  LinearLayout box = Ui.column(this);
  box.setGravity(Gravity.CENTER);
  box.setPadding(Ui.dp(this, 8), Ui.dp(this, 4), Ui.dp(this, 8), Ui.dp(this, 4));
  box.setMinimumWidth(Ui.dp(this, 58));
  View glyph;
  if ("Colour".equals(label)) {
   View dot = new View(this);
   dot.setBackground(Ui.shape(this, markup.color | 0xFF000000, 12));
   dot.setTag("colourDot");
   glyph = dot;
  } else glyph = new Icons.IconView(this, icon, Color.WHITE, 20);
  box.addView(glyph, new LinearLayout.LayoutParams(Ui.dp(this, 22), Ui.dp(this, 22)));
  TextView t = Ui.light(this, label, 11, false);
  t.setGravity(Gravity.CENTER);
  t.setSingleLine(true);
  t.setPadding(0, Ui.dp(this, 4), 0, 0);
  box.addView(t, new LinearLayout.LayoutParams(Ui.dp(this, 54), -2));
  box.setOnClickListener(v -> action.run());
  box.setContentDescription(label);
  box.setClickable(true);
  return box;
 }

 private void placeSelectionBar() {
  if (selectionBar == null || canvas == null) return;
  float[] box = canvas.hasSelection() && "lasso".equals(canvas.markupTool()) ? canvas.selectionViewBounds() : null;
  if (box == null) { selectionBar.setVisibility(View.GONE); return; }
  selectionBar.setVisibility(View.VISIBLE);
  selectionBar.bringToFront();
  selectionBar.measure(View.MeasureSpec.UNSPECIFIED, View.MeasureSpec.UNSPECIFIED);
  int w = selectionBar.getMeasuredWidth(), h = selectionBar.getMeasuredHeight();
  FrameLayout.LayoutParams lp = (FrameLayout.LayoutParams) selectionBar.getLayoutParams();
  lp.leftMargin = Math.max(Ui.dp(this, 12), Math.min(canvas.getWidth() - w - Ui.dp(this, 12), Math.round((box[0] + box[2]) / 2f - w / 2f)));
  lp.topMargin = Math.max(Ui.dp(this, 72), Math.round(box[1] - h - Ui.dp(this, 12)) + canvas.getTop());
  selectionBar.setLayoutParams(lp);
  View dot = selectionBar.findViewWithTag("colourDot");
  if (dot == null) {
   for (int i = 0; i < selectionBar.getChildCount(); i++) {
    View child = selectionBar.getChildAt(i);
    if (child instanceof LinearLayout && ((LinearLayout) child).getChildCount() > 0) {
     View maybe = ((LinearLayout) child).getChildAt(0);
     if ("colourDot".equals(maybe.getTag())) maybe.setBackground(Ui.shape(this, markup.color | 0xFF000000, 12));
    }
   }
  }
 }

 private void selectLasso() {
  markup.lasso = true; markup.shapes = false; markup.eraser = false;
  markupPopover.setVisibility(View.GONE);
  shapesPopover.setVisibility(View.GONE);
  colorSheet.setVisibility(View.GONE);
  canvas.setMarkupTool("lasso");
  if (canvas.hasClipboard() && !canvas.hasSelection()) canvas.pasteClipboard();
  refreshTray();
  placeSelectionBar();
 }

 private void selectShapes() {
  boolean same = markup.shapes;
  markup.shapes = true; markup.lasso = false; markup.eraser = false;
  markupPopover.setVisibility(View.GONE);
  colorSheet.setVisibility(View.GONE);
  canvas.setMarkupTool("shapes");
  canvas.setShapeType(markup.shapeType);
  shapesPopover.setVisibility(same && shapesPopover.getVisibility() == View.VISIBLE ? View.GONE : View.VISIBLE);
  if (shapesPopover.getVisibility() == View.VISIBLE) shapesPopover.bringToFront();
  MarkupUi.refreshShapesPopover(shapesPopover, markup);
  refreshTray();
  placeSelectionBar();
 }

 private void selectMarkupTool(String style) {
  boolean same = ("eraser".equals(style) && markup.eraser) || (!markup.eraser && style.equals(markup.style) && !"eraser".equals(style));
  markup.lasso = false;
  markup.shapes = false;
  shapesPopover.setVisibility(View.GONE);
  canvas.setMarkupTool("eraser".equals(style) ? "eraser" : "pen");
  if ("eraser".equals(style)) {
   markup.eraser = true;
   canvas.setEraser(true);
   markupPopover.setVisibility(View.GONE);
  } else {
   if (same) {
    markupPopover.setVisibility(markupPopover.getVisibility() == View.VISIBLE ? View.GONE : View.VISIBLE);
    markupPopover.bringToFront();
   }
   else markupPopover.setVisibility(View.GONE);
   markup.eraser = false;
   markup.style = style;
   if (!same) {
    markup.width = InkCodec.defaultWidth(style);
    markup.opacity = InkCodec.defaultOpacity(style);
   }
   applyMarkupStyle();
  }
  colorSheet.setVisibility(View.GONE);
  MarkupUi.refreshPopover(markupPopover, markup);
  refreshTray();
  placeSelectionBar();
 }

 private void applyMarkupStyle() {
  canvas.setInkStyle(markup.ink(), markup.width, markup.style);
  if (markup.shapes) canvas.setMarkupTool("shapes");
  else if (markup.lasso) canvas.setMarkupTool("lasso");
  MarkupUi.refreshPopover(markupPopover, markup);
  MarkupUi.refreshShapesPopover(shapesPopover, markup);
  MarkupUi.refreshColorSheet(colorSheet, markup);
  refreshTray();
 }

 private void toggleColorSheet() {
  boolean show = colorSheet.getVisibility() != View.VISIBLE;
  colorSheet.setVisibility(show ? View.VISIBLE : View.GONE);
  if (show) markupPopover.setVisibility(View.GONE);
  MarkupUi.refreshColorSheet(colorSheet, markup);
  MarkupUi.refreshPresets(colorSheet, markup, markupHost());
 }

 private void startEyedropper() {
  eyedropper = true;
  colorSheet.setVisibility(View.GONE);
  markupPopover.setVisibility(View.GONE);
  markupTray.setVisibility(View.GONE);
  canvas.setMode(PageCanvas.MODE_EYEDROPPER);
 }

 private void finishEyedropper(int color) {
  eyedropper = false;
  markup.color = color | 0xFF000000;
  markup.eraser = false;
  canvas.setMode(PageCanvas.MODE_INK);
  applyMarkupStyle();
  markupTray.setVisibility(View.VISIBLE);
  colorSheet.setVisibility(View.VISIBLE);
  MarkupUi.refreshColorSheet(colorSheet, markup);
  MarkupUi.refreshPresets(colorSheet, markup, markupHost());
 }

 private void cancelInk() {
  eyedropper = false;
  photo().ink = MarkupSession.cancel(inkSnapshot);
  photo().shapes = MarkupSession.cancel(shapesSnapshot);
  save();
  hideBars();
  showEditorChrome(true);
  canvas.setMode(PageCanvas.MODE_VIEW);
  showEditable();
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

 private ReportStore.Photo photo() { return report.photos.get(index); }

 private void showEditable() {
  ReportStore.Photo p = photo();
  ReportStore.Photo bare = p.copy();
  bare.ink = ""; bare.caption = ""; bare.marks = ""; bare.stamps = ""; bare.shapes = "";
  Bitmap next = PageRenderer.compose(this, bare, 1600, report.dateStamp);
  canvas.setPage(next);
  shown = next;
  canvas.setStrokes(InkCodec.decode(p.ink));
  canvas.setShapes(ShapeCodec.decode(p.shapes));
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
  p.shapes = ShapeCodec.encode(canvas.shapes());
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
  eyedropper = false;
  setStripVisible(textBar, false); setStripVisible(markBar, false); setStripVisible(stampBar, false); setStripVisible(filterBar, false);
  if (markupTray != null) markupTray.setVisibility(View.GONE);
  if (markupBar != null) markupBar.setVisibility(View.GONE);
  if (markupPopover != null) markupPopover.setVisibility(View.GONE);
  if (shapesPopover != null) shapesPopover.setVisibility(View.GONE);
  if (selectionBar != null) selectionBar.setVisibility(View.GONE);
  if (colorSheet != null) colorSheet.setVisibility(View.GONE);
 }

 private void startInk() {
  persistVisible(); showEditable(); hideBars();
  inkSnapshot = MarkupSession.snapshot(photo().ink);
  shapesSnapshot = MarkupSession.snapshot(photo().shapes);
  eyedropper = false;
  markup.eraser = false;
  markup.lasso = false;
  markup.shapes = false;
  markup.style = InkCodec.PEN;
  markup.width = InkCodec.defaultWidth(InkCodec.PEN);
  markup.opacity = 255;
  canvas.setMode(PageCanvas.MODE_INK);
  canvas.setMarkupTool("pen");
  applyMarkupStyle();
  showEditorChrome(false);
  markupTray.setVisibility(View.VISIBLE);
  markupBar.setVisibility(View.VISIBLE);
  refreshHistoryButtons();
 }
 private void endInk() { persistVisible(); photo().ink = MarkupSession.done(photo().ink); save(); hideBars(); showEditorChrome(true); canvas.setMode(PageCanvas.MODE_VIEW); showEditable(); }

 private void startText() {
  persistVisible(); showEditable(); hideBars();
  if (photo().caption.trim().isEmpty()) editCaption();
  canvas.setMode(PageCanvas.MODE_TEXT); setStripVisible(textBar, true); showEditorChrome(false);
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
 private void endText() { persistCaption(); hideBars(); showEditorChrome(true); canvas.setMode(PageCanvas.MODE_VIEW); showEditable(); }

 private void startMark() {
  persistVisible(); showEditable(); hideBars();
  canvas.setMode(PageCanvas.MODE_MARK); canvas.setMarkType("arrow"); canvas.setInkStyle(markup.ink(), 0.012f);
  setStripVisible(markBar, true); showEditorChrome(false);
 }
 private void endMark() { persistVisible(); hideBars(); showEditorChrome(true); canvas.setMode(PageCanvas.MODE_VIEW); showEditable(); }

 private void startStamp() {
  persistVisible(); showEditable(); hideBars();
  canvas.setMode(PageCanvas.MODE_STAMP); setStripVisible(stampBar, true); showEditorChrome(false);
  paintDateChip();
 }
 private void toggleStampDate() { dateOnStamp = !dateOnStamp; paintDateChip(); }
 private void paintDateChip() {
  if (dateChip == null) return;
  dateChip.setBackground(dateOnStamp ? Ui.shape(this, 0x33E5A93B, 12) : null);
  if (dateChip.getChildCount() > 1 && dateChip.getChildAt(1) instanceof TextView) {
   ((TextView) dateChip.getChildAt(1)).setText(dateOnStamp ? "Date on" : "Date");
  }
 }
 private void endStamp() { persistVisible(); hideBars(); showEditorChrome(true); canvas.setMode(PageCanvas.MODE_VIEW); showEditable(); }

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
  p.shapes = ShapeCodec.encode(ShapeCodec.rotate(ShapeCodec.decode(p.shapes), 90));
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

 private void openFilters() { persistVisible(); hideBars(); setStripVisible(filterBar, true); showEditorChrome(false); }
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
  report.exportPreset = ExportPreset.ORIGINAL;
  save();
  Toast.makeText(this, "Preparing PDF…", Toast.LENGTH_SHORT).show();
  new Thread(() -> {
   try {
    File pdf = PdfBuilder.create(this, report);
    runOnUiThread(() -> {
     if (isFinishing()) return;
     Intent preview = new Intent(this, PdfPreviewActivity.class);
     preview.putExtra("file", pdf.getName());
     preview.putExtra("name", MainActivity.pdfName(report));
     preview.putExtra("report", report.id);
     startActivity(preview);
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
 @Override public void onColorSampled(int color) { finishEyedropper(color); }
 @Override public void onSelectionChanged() { placeSelectionBar(); refreshHistoryButtons(); }
 @Override public void onHistoryChanged() { refreshHistoryButtons(); }

 @Override protected void onActivityResult(int request, int result, Intent data) {
  super.onActivityResult(request, result, data);
  try { store.reload(); report = store.find(report.id); } catch (Exception ignored) {}
  if (report == null) { finish(); return; }
  if (request == SCAN && result == RESULT_OK) {
   ReportStore.Photo p = photo();
   p.ink = ""; p.marks = ""; p.shapes = ""; p.rotation = 0;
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
