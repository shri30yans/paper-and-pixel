package com.photonotes;

import android.app.Activity;
import android.content.SharedPreferences;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.LinearGradient;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RectF;
import android.graphics.Shader;
import android.graphics.SweepGradient;
import android.view.Gravity;
import android.view.MotionEvent;
import android.view.View;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.TextView;

final class MarkupUi {
 interface Host {
  void onTool(String style);
  void onUndo();
  void onColor(int color);
  void onWidth(float width);
  void onOpacity(int opacity);
  void onResetTool();
  void onEyedropper();
  void onLasso();
  void onShapes();
  void onShapeType(String type);
  void onShapeDefault();
 }

 static final class State {
  String style = InkCodec.PEN;
  int color = 0xFFE53935;
  float width = InkCodec.defaultWidth(InkCodec.PEN);
  int opacity = 255;
  boolean eraser;
  boolean lasso;
  boolean shapes;
  String shapeType = ShapeCodec.LINE;
  int ink() { return InkCodec.withOpacity(color, opacity); }
 }

 static LinearLayout tray(Activity a, State state, Host host, Runnable openColor) {
  LinearLayout bar = Ui.row(a);
  bar.setGravity(Gravity.CENTER_VERTICAL);
  bar.setPadding(Ui.dp(a, 8), Ui.dp(a, 8), Ui.dp(a, 8), Ui.dp(a, 8));
  bar.setBackground(Ui.shape(a, 0xFF242426, 22));
  bar.setClipChildren(true);
  bar.setClipToPadding(true);

  android.widget.HorizontalScrollView scroll = new android.widget.HorizontalScrollView(a);
  scroll.setHorizontalScrollBarEnabled(false);
  scroll.setClipChildren(true);
  scroll.setClipToPadding(true);
  scroll.setTag("toolScroll");
  LinearLayout row = Ui.row(a);
  row.setGravity(Gravity.CENTER_VERTICAL);
  row.setTag("toolRow");
  String[] styles = {InkCodec.PEN, InkCodec.PENCIL, InkCodec.HIGHLIGHTER, InkCodec.MARKER, "eraser"};
  for (String style : styles) {
   PenView pen = new PenView(a, style, state);
   pen.setOnClickListener(v -> host.onTool(style));
   pen.setTag(style);
   LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(Ui.dp(a, 48), Ui.dp(a, 72));
   lp.setMargins(Ui.dp(a, 4), 0, Ui.dp(a, 4), 0);
   row.addView(pen, lp);
  }
  row.addView(toolDivider(a));
  ToolIcon lasso = new ToolIcon(a, Icons.LASSO, state, "lasso");
  lasso.setContentDescription("Lasso");
  lasso.setTag("lasso");
  lasso.setOnClickListener(v -> host.onLasso());
  LinearLayout.LayoutParams lassoLp = new LinearLayout.LayoutParams(Ui.dp(a, 48), Ui.dp(a, 48));
  lassoLp.setMargins(Ui.dp(a, 4), 0, Ui.dp(a, 4), 0);
  row.addView(lasso, lassoLp);
  ToolIcon shapes = new ToolIcon(a, Icons.SHAPES, state, "shapes");
  shapes.setContentDescription("Shapes");
  shapes.setTag("shapes");
  shapes.setOnClickListener(v -> host.onShapes());
  LinearLayout.LayoutParams shapeLp = new LinearLayout.LayoutParams(Ui.dp(a, 48), Ui.dp(a, 48));
  shapeLp.setMargins(Ui.dp(a, 4), 0, Ui.dp(a, 4), 0);
  row.addView(shapes, shapeLp);
  scroll.addView(row, new android.widget.HorizontalScrollView.LayoutParams(-2, -1));
  bar.addView(scroll, new LinearLayout.LayoutParams(0, Ui.dp(a, 72), 1));
  bar.addView(toolDivider(a));
  ColorChip chip = new ColorChip(a, state);
  chip.setContentDescription("Color picker");
  chip.setOnClickListener(v -> openColor.run());
  LinearLayout.LayoutParams chipLp = new LinearLayout.LayoutParams(Ui.dp(a, 44), Ui.dp(a, 44));
  chipLp.leftMargin = Ui.dp(a, 4);
  bar.addView(chip, chipLp);
  return bar;
 }

 static void revealActiveTool(LinearLayout tray, State state) {
  if (tray == null || state == null) return;
  View scrollView = tray.findViewWithTag("toolScroll");
  if (!(scrollView instanceof android.widget.HorizontalScrollView)) return;
  final android.widget.HorizontalScrollView scroll = (android.widget.HorizontalScrollView) scrollView;
  View target = null;
  if (state.lasso) target = tray.findViewWithTag("lasso");
  else if (state.shapes) target = tray.findViewWithTag("shapes");
  else if (state.eraser) target = tray.findViewWithTag("eraser");
  else if (state.style != null) target = tray.findViewWithTag(state.style);
  if (target == null) return;
  final View tool = target;
  Runnable scrollTo = () -> {
   int view = scroll.getWidth();
   if (view <= 0 || tool.getWidth() <= 0) return;
   int x = tool.getLeft() - Math.max(0, (view - tool.getWidth()) / 2);
   scroll.smoothScrollTo(Math.max(0, x), 0);
  };
  scrollTo.run();
  scroll.post(scrollTo);
 }

 static LinearLayout shapesPopover(Activity a, State state, Host host) {
  LinearLayout card = Ui.column(a);
  card.setBackground(Ui.shape(a, 0xFF2C2C2E, 22));
  card.setPadding(Ui.dp(a, 18), Ui.dp(a, 16), Ui.dp(a, 18), Ui.dp(a, 16));
  TextView title = Ui.light(a, "Shapes", 18, true);
  title.setGravity(Gravity.CENTER);
  card.addView(title);
  LinearLayout row = Ui.row(a);
  row.setPadding(0, Ui.dp(a, 14), 0, Ui.dp(a, 8));
  String[] types = {ShapeCodec.LINE, ShapeCodec.RECT, ShapeCodec.OVAL, ShapeCodec.ARROW};
  int[] icons = {Icons.SHAPES, Icons.CROP, Icons.MARK, Icons.NEXT};
  for (int i = 0; i < types.length; i++) {
   final String type = types[i];
   ShapeChoice choice = new ShapeChoice(a, type, icons[i], state);
   choice.setContentDescription(type);
   choice.setOnClickListener(v -> host.onShapeType(type));
   LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0, Ui.dp(a, 52), 1);
   lp.setMargins(Ui.dp(a, 4), 0, Ui.dp(a, 4), 0);
   row.addView(choice, lp);
  }
  card.addView(row);
  LinearLayout widthHead = Ui.row(a);
  widthHead.setPadding(0, Ui.dp(a, 10), 0, Ui.dp(a, 8));
  widthHead.addView(Ui.light(a, "Width", 15, true), new LinearLayout.LayoutParams(0, -2, 1));
  TextView reset = Ui.light(a, "Default", 14, true);
  reset.setTextColor(0xFFE5A93B);
  reset.setContentDescription("Default");
  reset.setOnClickListener(v -> host.onShapeDefault());
  widthHead.addView(reset);
  card.addView(widthHead);
  WidthDots dots = new WidthDots(a, state, host);
  dots.setTag("dots");
  card.addView(dots, new LinearLayout.LayoutParams(-1, Ui.dp(a, 22)));
  LinearLayout opacityHead = Ui.row(a);
  opacityHead.setPadding(0, Ui.dp(a, 14), 0, Ui.dp(a, 8));
  opacityHead.addView(Ui.light(a, "Opacity", 15, true), new LinearLayout.LayoutParams(0, -2, 1));
  TextView pct = Ui.light(a, ColorMath.opacityPercent(state.ink()) + "%", 14, true);
  pct.setTag("opacity");
  opacityHead.addView(pct);
  card.addView(opacityHead);
  OpacityBar opacity = new OpacityBar(a, state, host);
  opacity.setTag("opacityBar");
  card.addView(opacity, new LinearLayout.LayoutParams(-1, Ui.dp(a, 22)));
  return card;
 }

 static void refreshShapesPopover(LinearLayout card, State state) {
  View dots = card.findViewWithTag("dots");
  if (dots != null) dots.invalidate();
  TextView pct = card.findViewWithTag("opacity");
  if (pct != null) pct.setText(ColorMath.opacityPercent(state.ink()) + "%");
  View bar = card.findViewWithTag("opacityBar");
  if (bar != null) bar.invalidate();
  for (int i = 0; i < card.getChildCount(); i++) card.getChildAt(i).invalidate();
  if (card.getChildCount() > 1 && card.getChildAt(1) instanceof LinearLayout) {
   LinearLayout row = (LinearLayout) card.getChildAt(1);
   for (int i = 0; i < row.getChildCount(); i++) row.getChildAt(i).invalidate();
  }
 }

 private static View divider(Activity a) {
  return toolDivider(a);
 }

 private static View toolDivider(Activity a) {
  View divider = new View(a);
  divider.setBackgroundColor(0xFF3A3A3C);
  LinearLayout.LayoutParams dlp = new LinearLayout.LayoutParams(Ui.dp(a, 1), Ui.dp(a, 28));
  dlp.setMargins(Ui.dp(a, 8), 0, Ui.dp(a, 8), 0);
  dlp.gravity = Gravity.CENTER_VERTICAL;
  divider.setLayoutParams(dlp);
  return divider;
 }

 static LinearLayout popover(Activity a, State state, Host host) {
  LinearLayout card = Ui.column(a);
  card.setBackground(Ui.shape(a, 0xFF2C2C2E, 22));
  card.setPadding(Ui.dp(a, 18), Ui.dp(a, 18), Ui.dp(a, 18), Ui.dp(a, 18));
  TextView title = Ui.light(a, titleFor(state), 18, true);
  title.setGravity(Gravity.CENTER);
  title.setTag("title");
  card.addView(title);
  StrokePreview preview = new StrokePreview(a, state);
  preview.setTag("preview");
  LinearLayout.LayoutParams pp = new LinearLayout.LayoutParams(-1, Ui.dp(a, 68));
  pp.topMargin = Ui.dp(a, 12);
  card.addView(preview, pp);

  LinearLayout widthHead = Ui.row(a);
  widthHead.setPadding(0, Ui.dp(a, 14), 0, Ui.dp(a, 8));
  widthHead.addView(Ui.light(a, "Width", 15, true), new LinearLayout.LayoutParams(0, -2, 1));
  TextView reset = Ui.light(a, "Reset", 14, true);
  reset.setTextColor(0xFFE5A93B);
  reset.setOnClickListener(v -> host.onResetTool());
  reset.setContentDescription("Reset");
  widthHead.addView(reset);
  card.addView(widthHead);
  WidthDots dots = new WidthDots(a, state, host);
  dots.setTag("dots");
  card.addView(dots, new LinearLayout.LayoutParams(-1, Ui.dp(a, 22)));

  LinearLayout opacityHead = Ui.row(a);
  opacityHead.setPadding(0, Ui.dp(a, 14), 0, Ui.dp(a, 8));
  opacityHead.addView(Ui.light(a, "Opacity", 15, true), new LinearLayout.LayoutParams(0, -2, 1));
  TextView pct = Ui.light(a, ColorMath.opacityPercent(state.ink()) + "%", 14, true);
  pct.setTag("opacity");
  opacityHead.addView(pct);
  card.addView(opacityHead);
  OpacityBar opacity = new OpacityBar(a, state, host);
  opacity.setTag("opacityBar");
  card.addView(opacity, new LinearLayout.LayoutParams(-1, Ui.dp(a, 22)));
  return card;
 }

 static void refreshPopover(LinearLayout card, State state) {
  TextView title = card.findViewWithTag("title");
  if (title != null) title.setText(titleFor(state));
  View preview = card.findViewWithTag("preview");
  if (preview != null) preview.invalidate();
  View dots = card.findViewWithTag("dots");
  if (dots != null) dots.invalidate();
  TextView pct = card.findViewWithTag("opacity");
  if (pct != null) pct.setText(ColorMath.opacityPercent(state.ink()) + "%");
  View bar = card.findViewWithTag("opacityBar");
  if (bar != null) bar.invalidate();
 }

 static LinearLayout colorSheet(Activity a, State state, Host host, Runnable close) {
  LinearLayout sheet = Ui.column(a);
  sheet.setBackground(Ui.shape(a, 0xFF2C2C2E, 22));
  sheet.setPadding(Ui.dp(a, 16), Ui.dp(a, 14), Ui.dp(a, 16), Ui.dp(a, 16));

  FrameLayout top = new FrameLayout(a);
  View dropper = Icons.circle(a, Icons.DROPPER, 0xFF3E3E40, Color.WHITE, 36, host::onEyedropper);
  dropper.setContentDescription("Eyedropper");
  top.addView(dropper, new FrameLayout.LayoutParams(Ui.dp(a, 36), Ui.dp(a, 36), Gravity.LEFT | Gravity.CENTER_VERTICAL));
  LinearLayout toggle = Ui.row(a);
  TextView grid = pillToggle(a, "Grid", true);
  TextView ring = pillToggle(a, "Ring", false);
  LinearLayout.LayoutParams ringLp = new LinearLayout.LayoutParams(-2, -2);
  ringLp.leftMargin = Ui.dp(a, 8);
  toggle.addView(grid);
  toggle.addView(ring, ringLp);
  top.addView(toggle, new FrameLayout.LayoutParams(-2, -2, Gravity.CENTER));
  View x = Icons.circle(a, Icons.CLOSE, 0xFF3E3E40, Color.WHITE, 36, close);
  x.setContentDescription("Close color picker");
  top.addView(x, new FrameLayout.LayoutParams(Ui.dp(a, 36), Ui.dp(a, 36), Gravity.RIGHT | Gravity.CENTER_VERTICAL));
  sheet.addView(top, new LinearLayout.LayoutParams(-1, Ui.dp(a, 40)));

  ColorGridView gridView = new ColorGridView(a, state, host);
  ColorRingView ringView = new ColorRingView(a, state, host);
  ringView.setVisibility(View.GONE);
  LinearLayout.LayoutParams gp = new LinearLayout.LayoutParams(-1, Ui.dp(a, 188));
  gp.topMargin = Ui.dp(a, 12);
  sheet.addView(gridView, gp);
  sheet.addView(ringView, gp);
  grid.setOnClickListener(v -> { gridView.setVisibility(View.VISIBLE); ringView.setVisibility(View.GONE); paintToggle(grid, ring, true); });
  ring.setOnClickListener(v -> { gridView.setVisibility(View.GONE); ringView.setVisibility(View.VISIBLE); paintToggle(grid, ring, false); });

  OpacityBar opacity = new OpacityBar(a, state, host);
  LinearLayout.LayoutParams op = new LinearLayout.LayoutParams(-1, Ui.dp(a, 22));
  op.topMargin = Ui.dp(a, 14);
  sheet.addView(opacity, op);

  View rule = new View(a);
  rule.setBackgroundColor(0xFF3E3E40);
  LinearLayout.LayoutParams ruleLp = new LinearLayout.LayoutParams(-1, Ui.dp(a, 1));
  ruleLp.topMargin = Ui.dp(a, 14);
  sheet.addView(rule, ruleLp);

  LinearLayout bottom = Ui.row(a);
  bottom.setPadding(0, Ui.dp(a, 14), 0, 0);
  View preview = new View(a);
  preview.setBackground(Ui.shape(a, state.color | 0xFF000000, 12));
  preview.setTag("preview");
  bottom.addView(preview, new LinearLayout.LayoutParams(Ui.dp(a, 64), Ui.dp(a, 64)));
  LinearLayout presets = Ui.column(a);
  presets.setPadding(Ui.dp(a, 14), 0, 0, 0);
  int[] colors = loadPresets(a);
  presets.addView(presetRow(a, state, host, colors, 0, 5, preview, gridView, ringView, opacity, sheet));
  presets.addView(presetRow(a, state, host, colors, 5, 9, preview, gridView, ringView, opacity, sheet));
  bottom.addView(presets, new LinearLayout.LayoutParams(0, -2, 1));
  sheet.addView(bottom);
  sheet.setTag(new Object[]{gridView, ringView, opacity, preview, presets});
  return sheet;
 }

 static void refreshColorSheet(LinearLayout sheet, State state) {
  Object tag = sheet.getTag();
  if (!(tag instanceof Object[])) return;
  Object[] parts = (Object[]) tag;
  for (Object part : parts) if (part instanceof View) ((View) part).invalidate();
  if (parts[3] instanceof View) ((View) parts[3]).setBackground(Ui.shape((Activity) sheet.getContext(), state.color | 0xFF000000, 12));
 }

 static void refreshPresets(LinearLayout sheet, State state, Host host) {
  Object tag = sheet.getTag();
  if (!(tag instanceof Object[]) || !(sheet.getContext() instanceof Activity)) return;
  Object[] parts = (Object[]) tag;
  if (parts.length < 5 || !(parts[4] instanceof LinearLayout)) return;
  Activity a = (Activity) sheet.getContext();
  LinearLayout presets = (LinearLayout) parts[4];
  View preview = (View) parts[3];
  View grid = (View) parts[0];
  View ring = (View) parts[1];
  View opacity = (View) parts[2];
  presets.removeAllViews();
  int[] colors = loadPresets(a);
  presets.addView(presetRow(a, state, host, colors, 0, 5, preview, grid, ring, opacity, sheet));
  presets.addView(presetRow(a, state, host, colors, 5, 9, preview, grid, ring, opacity, sheet));
 }

 private static LinearLayout presetRow(Activity a, State state, Host host, int[] colors, int from, int to, View preview, View grid, View ring, View opacity, LinearLayout sheet) {
  LinearLayout row = Ui.row(a);
  row.setPadding(0, Ui.dp(a, 5), 0, Ui.dp(a, 5));
  for (int i = from; i < to && i < colors.length; i++) {
   final int color = colors[i];
   View dot = new View(a);
   dot.setBackground(Ui.shape(a, color, 13));
   LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(Ui.dp(a, 26), Ui.dp(a, 26));
   lp.rightMargin = Ui.dp(a, 10);
   dot.setOnClickListener(v -> {
    state.color = color | 0xFF000000;
    host.onColor(state.ink());
    preview.setBackground(Ui.shape(a, state.color, 12));
    grid.invalidate(); ring.invalidate(); opacity.invalidate();
   });
   row.addView(dot, lp);
  }
  if (to >= 9) {
   TextView plus = Ui.light(a, "+", 18, true);
   plus.setGravity(Gravity.CENTER);
   plus.setTextColor(0xFF1C1C1E);
   plus.setBackground(Ui.shape(a, Color.WHITE, 13));
   plus.setContentDescription("Save color");
   plus.setOnClickListener(v -> { savePreset(a, state.color); refreshPresets(sheet, state, host); });
   row.addView(plus, new LinearLayout.LayoutParams(Ui.dp(a, 26), Ui.dp(a, 26)));
  }
  return row;
 }

 private static TextView pillToggle(Activity a, String label, boolean on) {
  TextView t = Ui.light(a, label, 13, true);
  t.setPadding(Ui.dp(a, 16), Ui.dp(a, 7), Ui.dp(a, 16), Ui.dp(a, 7));
  paintToggleOne(t, on);
  return t;
 }

 private static void paintToggle(TextView grid, TextView ring, boolean gridOn) {
  paintToggleOne(grid, gridOn);
  paintToggleOne(ring, !gridOn);
 }

 private static void paintToggleOne(TextView t, boolean on) {
  t.setBackground(Ui.shape((Activity) t.getContext(), on ? 0xFFE5E5EA : 0xFF48484A, 16));
  t.setTextColor(on ? 0xFF1C1C1E : Color.WHITE);
 }

 static String titleFor(State state) {
  if (state.eraser) return "Eraser";
  if (InkCodec.PENCIL.equals(state.style)) return "Pencil";
  if (InkCodec.HIGHLIGHTER.equals(state.style)) return "Highlighter";
  if (InkCodec.MARKER.equals(state.style)) return "Fountain pen";
  return "Ballpoint pen";
 }

 static int[] loadPresets(Activity a) {
  SharedPreferences prefs = a.getSharedPreferences("markup", 0);
  return MarkupPresets.parse(prefs.getString("presets", ""));
 }

 static void savePreset(Activity a, int color) {
  int[] next = MarkupPresets.insert(loadPresets(a), color);
  a.getSharedPreferences("markup", 0).edit().putString("presets", MarkupPresets.encode(next)).apply();
 }

 static final class PenView extends View {
  private final String style;
  private final State state;
  private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
  PenView(Activity a, String style, State state) { super(a); this.style = style; this.state = state; setContentDescription(label()); setClickable(true); }
  private String label() {
   if ("eraser".equals(style)) return "Eraser";
   if (InkCodec.PENCIL.equals(style)) return "Pencil";
   if (InkCodec.HIGHLIGHTER.equals(style)) return "Highlighter";
   if (InkCodec.MARKER.equals(style)) return "Fountain pen";
   return "Ballpoint pen";
  }
  private boolean active() {
   if (state.lasso || state.shapes) return false;
   return "eraser".equals(style) ? state.eraser : !state.eraser && style.equals(state.style);
  }
  @Override protected void onDraw(Canvas c) {
   float w = getWidth(), h = getHeight();
   float top = active() ? 0 : Ui.dp((Activity) getContext(), 14);
   c.save();
   c.translate(0, top);
   paint.setStyle(Paint.Style.FILL);
   paint.setShader(null);
   float drawH = h - top;
   if ("eraser".equals(style)) drawEraser(c, w, drawH);
   else if (InkCodec.HIGHLIGHTER.equals(style)) drawHighlighter(c, w, drawH);
   else if (InkCodec.PENCIL.equals(style)) drawPencil(c, w, drawH);
   else if (InkCodec.MARKER.equals(style)) drawFountain(c, w, drawH);
   else drawBallpoint(c, w, drawH);
   c.restore();
  }

  private void drawBallpoint(Canvas c, float w, float h) {
   paint.setShader(new LinearGradient(w * 0.34f, 0, w * 0.66f, 0, 0xFF5C616A, 0xFFB7BDC6, Shader.TileMode.CLAMP));
   c.drawRoundRect(new RectF(w * 0.34f, h * 0.28f, w * 0.66f, h), 7, 7, paint);
   paint.setShader(null);
   Path tip = new Path();
   tip.moveTo(w * 0.50f, h * 0.04f);
   tip.lineTo(w * 0.64f, h * 0.30f);
   tip.lineTo(w * 0.36f, h * 0.30f);
   tip.close();
   paint.setColor(0xFFD5DAE0);
   c.drawPath(tip, paint);
   paint.setColor(state.color | 0xFF000000);
   c.drawRoundRect(new RectF(w * 0.47f, h * 0.42f, w * 0.53f, h * 0.72f), 3, 3, paint);
  }

  private void drawPencil(Canvas c, float w, float h) {
   paint.setShader(new LinearGradient(w * 0.34f, 0, w * 0.66f, 0, 0xFF6A7078, 0xFFC2C7CE, Shader.TileMode.CLAMP));
   c.drawRect(w * 0.34f, h * 0.34f, w * 0.66f, h, paint);
   paint.setShader(null);
   Path wood = new Path();
   wood.moveTo(w * 0.50f, h * 0.12f);
   wood.lineTo(w * 0.66f, h * 0.36f);
   wood.lineTo(w * 0.34f, h * 0.36f);
   wood.close();
   paint.setColor(0xFFE0B56A);
   c.drawPath(wood, paint);
   Path lead = new Path();
   lead.moveTo(w * 0.50f, h * 0.12f);
   lead.lineTo(w * 0.545f, h * 0.20f);
   lead.lineTo(w * 0.455f, h * 0.20f);
   lead.close();
   paint.setColor(0xFF2A2A2C);
   c.drawPath(lead, paint);
  }

  private void drawHighlighter(Canvas c, float w, float h) {
   paint.setShader(new LinearGradient(w * 0.24f, 0, w * 0.76f, 0, 0xFF6F747C, 0xFFB4B9C0, Shader.TileMode.CLAMP));
   c.drawRoundRect(new RectF(w * 0.24f, h * 0.34f, w * 0.76f, h), 4, 4, paint);
   paint.setShader(null);
   paint.setColor(0xFF5C6168);
   c.drawRect(w * 0.30f, h * 0.26f, w * 0.70f, h * 0.36f, paint);
   Path tip = new Path();
   tip.moveTo(w * 0.28f, h * 0.28f);
   tip.lineTo(w * 0.74f, h * 0.08f);
   tip.lineTo(w * 0.74f, h * 0.22f);
   tip.lineTo(w * 0.28f, h * 0.34f);
   tip.close();
   paint.setColor(0xFF1A1A1C);
   c.drawPath(tip, paint);
  }

  private void drawFountain(Canvas c, float w, float h) {
   paint.setShader(new LinearGradient(w * 0.32f, 0, w * 0.68f, 0, 0xFF5A6068, 0xFFC5CAD1, Shader.TileMode.CLAMP));
   c.drawRoundRect(new RectF(w * 0.32f, h * 0.40f, w * 0.68f, h), 6, 6, paint);
   paint.setShader(null);
   paint.setColor(0xFF9AA1AA);
   c.drawRect(w * 0.36f, h * 0.32f, w * 0.64f, h * 0.42f, paint);
   Path nib = new Path();
   nib.moveTo(w * 0.50f, h * 0.05f);
   nib.lineTo(w * 0.64f, h * 0.34f);
   nib.lineTo(w * 0.36f, h * 0.34f);
   nib.close();
   paint.setColor(0xFFE6E9ED);
   c.drawPath(nib, paint);
   paint.setColor(0xFF3A3A3C);
   paint.setStrokeWidth(1.6f);
   paint.setStyle(Paint.Style.STROKE);
   c.drawLine(w * 0.50f, h * 0.10f, w * 0.50f, h * 0.30f, paint);
   paint.setStyle(Paint.Style.FILL);
   c.drawCircle(w * 0.50f, h * 0.24f, 2.2f, paint);
   paint.setColor(state.color | 0xFF000000);
   c.drawRoundRect(new RectF(w * 0.47f, h * 0.52f, w * 0.53f, h * 0.78f), 3, 3, paint);
  }

  private void drawEraser(Canvas c, float w, float h) {
   paint.setShader(new LinearGradient(w * 0.24f, 0, w * 0.76f, 0, 0xFF6A6F76, 0xFFA8ADB4, Shader.TileMode.CLAMP));
   Path body = new Path();
   body.moveTo(w * 0.26f, h * 0.38f);
   body.lineTo(w * 0.72f, h * 0.28f);
   body.lineTo(w * 0.76f, h);
   body.lineTo(w * 0.24f, h);
   body.close();
   c.drawPath(body, paint);
   paint.setShader(null);
   paint.setColor(0xFFF2F2F4);
   Path cap = new Path();
   cap.moveTo(w * 0.26f, h * 0.38f);
   cap.lineTo(w * 0.72f, h * 0.28f);
   cap.lineTo(w * 0.74f, h * 0.48f);
   cap.lineTo(w * 0.25f, h * 0.56f);
   cap.close();
   c.drawPath(cap, paint);
  }
 }

 static final class ColorChip extends View {
  private final State state;
  private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
  ColorChip(Activity a, State state) { super(a); this.state = state; setClickable(true); }
  @Override protected void onDraw(Canvas c) {
   float cx = getWidth() / 2f, cy = getHeight() / 2f, r = Math.min(cx, cy) - 1;
   paint.setShader(new SweepGradient(cx, cy, new int[]{0xFFFF3B30, 0xFFFFCC00, 0xFF34C759, 0xFF5AC8FA, 0xFF007AFF, 0xFFAF52DE, 0xFFFF3B30}, null));
   paint.setStyle(Paint.Style.STROKE);
   paint.setStrokeWidth(Ui.dp((Activity) getContext(), 3));
   c.drawCircle(cx, cy, r - 2, paint);
   paint.setShader(null);
   paint.setStyle(Paint.Style.FILL);
   paint.setColor(0xFF242426);
   c.drawCircle(cx, cy, r - Ui.dp((Activity) getContext(), 5), paint);
   paint.setColor(state.color | 0xFF000000);
   c.drawCircle(cx, cy, r - Ui.dp((Activity) getContext(), 7), paint);
  }
 }

 static final class StrokePreview extends View {
  private final State state;
  private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
  StrokePreview(Activity a, State state) { super(a); this.state = state; setBackground(Ui.shape(a, 0xFF3A3A3C, 14)); }
  @Override protected void onDraw(Canvas c) {
   Path path = new Path();
   float y = getHeight() * 0.55f;
   path.moveTo(getWidth() * 0.08f, y);
   for (int i = 1; i <= 40; i++) {
    float t = i / 40f;
    float x = getWidth() * (0.08f + 0.84f * t);
    float wave = (float) Math.sin(t * Math.PI * 2.0) * getHeight() * 0.22f;
    path.lineTo(x, y + wave);
   }
   paint.setStyle(Paint.Style.STROKE);
   paint.setStrokeCap(InkCodec.HIGHLIGHTER.equals(state.style) || InkCodec.MARKER.equals(state.style) ? Paint.Cap.SQUARE : Paint.Cap.ROUND);
   paint.setStrokeJoin(Paint.Join.ROUND);
   paint.setColor(state.ink());
   float width = Math.max(3f, state.width * Math.min(getWidth(), getHeight()) * 7f);
   if (InkCodec.PENCIL.equals(state.style)) width *= 0.86f;
   if (InkCodec.MARKER.equals(state.style)) width *= 1.18f;
   paint.setStrokeWidth(width);
   c.drawPath(path, paint);
   if (InkCodec.PENCIL.equals(state.style)) {
    paint.setAlpha(Math.max(40, paint.getAlpha() / 2));
    paint.setStrokeWidth(Math.max(1.6f, width * 0.42f));
    c.drawPath(path, paint);
   }
  }
 }

 static final class WidthDots extends View {
  private final State state;
  private final Host host;
  private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
  WidthDots(Activity a, State state, Host host) { super(a); this.state = state; this.host = host; }
  @Override protected void onDraw(Canvas c) {
   float h = getHeight(), r = h / 2f;
   paint.setColor(0xFF48484A);
   c.drawRoundRect(new RectF(0, 0, getWidth(), h), r, r, paint);
   float t = Math.max(0f, Math.min(1f, (state.width - 0.004f) / 0.036f));
   float thumb = r + t * (getWidth() - h);
   paint.setColor(0xFFC7C7CC);
   c.drawRoundRect(new RectF(0, 0, Math.max(h, thumb + r), h), r, r, paint);
   int n = 10;
   for (int i = 0; i < n; i++) {
    float x = r + i * (getWidth() - h) / (n - 1f);
    paint.setColor(0x66FFFFFF);
    c.drawCircle(x, r, Ui.dpf((Activity) getContext(), 2.5f), paint);
   }
   paint.setColor(Color.WHITE);
   c.drawCircle(thumb, r, Ui.dp((Activity) getContext(), 9), paint);
  }
  @Override public boolean onTouchEvent(MotionEvent e) {
   if (e.getAction() == MotionEvent.ACTION_DOWN || e.getAction() == MotionEvent.ACTION_MOVE) {
    float t = Math.max(0f, Math.min(1f, e.getX() / Math.max(1, getWidth())));
    host.onWidth(0.004f + t * 0.036f);
    invalidate();
    return true;
   }
   return true;
  }
 }

 static final class OpacityBar extends View {
  private final State state;
  private final Host host;
  private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
  OpacityBar(Activity a, State state, Host host) { super(a); this.state = state; this.host = host; }
  @Override protected void onDraw(Canvas c) {
   float h = getHeight(), r = h / 2f;
   Path clip = new Path();
   clip.addRoundRect(new RectF(0, 0, getWidth(), h), r, r, Path.Direction.CW);
   c.save();
   c.clipPath(clip);
   int cell = Math.max(5, Math.round(h / 3f));
   for (int y = 0; y < getHeight(); y += cell) for (int x = 0; x < getWidth(); x += cell) {
    paint.setColor(((x / cell) + (y / cell)) % 2 == 0 ? 0xFF8E8E93 : 0xFF48484A);
    c.drawRect(x, y, x + cell, y + cell, paint);
   }
   paint.setShader(new LinearGradient(0, 0, getWidth(), 0, 0x00FFFFFF & state.color, state.color | 0xFF000000, Shader.TileMode.CLAMP));
   c.drawRect(0, 0, getWidth(), h, paint);
   paint.setShader(null);
   c.restore();
   float x = r + (state.opacity / 255f) * (getWidth() - h);
   paint.setColor(Color.WHITE);
   c.drawCircle(x, r, Ui.dp((Activity) getContext(), 9), paint);
  }
  @Override public boolean onTouchEvent(MotionEvent e) {
   if (e.getAction() == MotionEvent.ACTION_DOWN || e.getAction() == MotionEvent.ACTION_MOVE) {
    host.onOpacity(Math.round(Math.max(0f, Math.min(1f, e.getX() / Math.max(1, getWidth()))) * 255));
    invalidate();
    return true;
   }
   return true;
  }
 }

 static final class ColorGridView extends View {
  private final State state;
  private final Host host;
  private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
  ColorGridView(Activity a, State state, Host host) { super(a); this.state = state; this.host = host; }
  @Override protected void onDraw(Canvas c) {
   float radius = Ui.dp((Activity) getContext(), 14);
   Path clip = new Path();
   clip.addRoundRect(new RectF(0, 0, getWidth(), getHeight()), radius, radius, Path.Direction.CW);
   c.save();
   c.clipPath(clip);
   float cw = getWidth() / (float) ColorMath.COLS, ch = getHeight() / (float) ColorMath.ROWS;
   paint.setStyle(Paint.Style.FILL);
   for (int r = 0; r < ColorMath.ROWS; r++) for (int col = 0; col < ColorMath.COLS; col++) {
    paint.setColor(ColorMath.gridColor(col, r));
    c.drawRect(col * cw, r * ch, (col + 1) * cw + 0.5f, (r + 1) * ch + 0.5f, paint);
   }
   c.restore();
  }
  @Override public boolean onTouchEvent(MotionEvent e) {
   if (e.getAction() == MotionEvent.ACTION_DOWN || e.getAction() == MotionEvent.ACTION_MOVE) {
    int col = Math.max(0, Math.min(ColorMath.COLS - 1, (int) (e.getX() / Math.max(1, getWidth()) * ColorMath.COLS)));
    int row = Math.max(0, Math.min(ColorMath.ROWS - 1, (int) (e.getY() / Math.max(1, getHeight()) * ColorMath.ROWS)));
    state.color = ColorMath.gridColor(col, row);
    host.onColor(state.ink());
    invalidate();
    return true;
   }
   return true;
  }
 }

 static final class ColorRingView extends View {
  private final State state;
  private final Host host;
  private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
  private int dragMode;
  ColorRingView(Activity a, State state, Host host) { super(a); this.state = state; this.host = host; }
  private float outerRadius() { return Math.max(1f, Math.min(getWidth(), getHeight()) / 2f - 4f); }
  private float gapPx() { return Ui.dpf((Activity) getContext(), 8f); }
  @Override protected void onDraw(Canvas c) {
   float cx = getWidth() / 2f, cy = getHeight() / 2f;
   float outer = outerRadius();
   float stroke = ColorMath.ringStroke(outer);
   float inner = ColorMath.ringInnerRadius(outer);
   float mid = ColorMath.ringMidRadius(outer);
   float half = ColorMath.inscribedHalfSide(inner, gapPx());
   paint.setShader(new SweepGradient(cx, cy, new int[]{0xFFFF0000, 0xFFFFFF00, 0xFF00FF00, 0xFF00FFFF, 0xFF0000FF, 0xFFFF00FF, 0xFFFF0000}, null));
   paint.setStyle(Paint.Style.STROKE);
   paint.setStrokeWidth(stroke);
   c.drawCircle(cx, cy, mid, paint);
   paint.setShader(null);
   paint.setStyle(Paint.Style.FILL);
   paint.setColor(0xFF2C2C2E);
   c.drawCircle(cx, cy, inner, paint);
   float[] hsv = ColorMath.rgbToHsv(state.color);
   float left = cx - half, top = cy - half, right = cx + half, bottom = cy + half;
   paint.setShader(new LinearGradient(left, cy, right, cy, 0xFFFFFFFF, ColorMath.hsv(hsv[0], 1f, 1f), Shader.TileMode.CLAMP));
   c.drawRoundRect(new RectF(left, top, right, bottom), 8, 8, paint);
   paint.setShader(new LinearGradient(cx, top, cx, bottom, 0x00000000, 0xFF000000, Shader.TileMode.CLAMP));
   c.drawRoundRect(new RectF(left, top, right, bottom), 8, 8, paint);
   paint.setShader(null);
   paint.setStyle(Paint.Style.STROKE);
   paint.setStrokeWidth(3f);
   paint.setColor(Color.WHITE);
   float sx = left + hsv[1] * (right - left);
   float sy = top + (1f - hsv[2]) * (bottom - top);
   c.drawCircle(sx, sy, 8f, paint);
   float[] thumb = ColorMath.hueThumbOffset(hsv[0], mid);
   paint.setStyle(Paint.Style.FILL);
   paint.setColor(0xFF1C1C1E);
   c.drawCircle(cx + thumb[0], cy + thumb[1], Ui.dpf((Activity) getContext(), 9f), paint);
   paint.setColor(Color.WHITE);
   c.drawCircle(cx + thumb[0], cy + thumb[1], Ui.dpf((Activity) getContext(), 7f), paint);
  }
  @Override public boolean onTouchEvent(MotionEvent e) {
   float cx = getWidth() / 2f, cy = getHeight() / 2f;
   float dx = e.getX() - cx, dy = e.getY() - cy;
   float dist = (float) Math.hypot(dx, dy);
   float outer = outerRadius();
   float inner = ColorMath.ringInnerRadius(outer);
   float half = ColorMath.inscribedHalfSide(inner, gapPx());
   if (e.getAction() == MotionEvent.ACTION_DOWN) {
    if (ColorMath.inInscribedSquare(dx, dy, half)) dragMode = 1;
    else if (ColorMath.onHueRing(dist, inner, outer)) dragMode = 2;
    else dragMode = 0;
   }
   if (e.getAction() == MotionEvent.ACTION_DOWN || e.getAction() == MotionEvent.ACTION_MOVE) {
    if (dragMode == 1) {
     float[] hsv = ColorMath.rgbToHsv(state.color);
     state.color = ColorMath.squareColor(dx, dy, half, hsv[0]);
     host.onColor(state.ink());
     invalidate();
    } else if (dragMode == 2) {
     state.color = ColorMath.hueColor(dx, dy, state.color);
     host.onColor(state.ink());
     invalidate();
    }
    return true;
   }
   if (e.getAction() == MotionEvent.ACTION_UP || e.getAction() == MotionEvent.ACTION_CANCEL) dragMode = 0;
   return true;
  }
 }

 static final class ToolIcon extends View {
  private final int icon;
  private final State state;
  private final String tool;
  private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
  ToolIcon(Activity a, int icon, State state, String tool) {
   super(a); this.icon = icon; this.state = state; this.tool = tool; setClickable(true);
  }
  private boolean active() { return "lasso".equals(tool) ? state.lasso : state.shapes; }
  @Override protected void onDraw(Canvas c) {
   if (active()) {
    paint.setStyle(Paint.Style.FILL);
    paint.setColor(0xFF4A3F2B);
    c.drawRoundRect(new RectF(0, 0, getWidth(), getHeight()), Ui.dp((Activity) getContext(), 10), Ui.dp((Activity) getContext(), 10), paint);
   }
   paint.setStyle(Paint.Style.STROKE);
   paint.setStrokeWidth(2.2f);
   paint.setStrokeCap(Paint.Cap.ROUND);
   paint.setStrokeJoin(Paint.Join.ROUND);
   paint.setColor(Color.WHITE);
   float glyph = Math.min(getWidth(), getHeight()) * 0.62f;
   c.save();
   c.translate((getWidth() - glyph) / 2f, (getHeight() - glyph) / 2f);
   c.scale(glyph / 24f, glyph / 24f);
   if ("shapes".equals(tool) && active()) drawActiveShape(c, paint, state.shapeType);
   else if ("shapes".equals(tool)) drawShapesGlyph(c, paint);
   else Icons.drawIcon(c, icon, paint);
   c.restore();
  }
  private void drawShapesGlyph(Canvas c, Paint paint) {
   Path tri = new Path();
   tri.moveTo(8.2f, 15.6f); tri.lineTo(12f, 7.2f); tri.lineTo(15.8f, 15.6f); tri.close();
   c.drawPath(tri, paint);
   c.drawRoundRect(new RectF(4.4f, 13.6f, 10.2f, 19.2f), 1.1f, 1.1f, paint);
   c.drawOval(new RectF(13.4f, 13.8f, 19.6f, 19.2f), paint);
  }
  private void drawActiveShape(Canvas c, Paint paint, String type) {
   if (ShapeCodec.RECT.equals(type)) c.drawRoundRect(new RectF(5, 7, 19, 17), 1.5f, 1.5f, paint);
   else if (ShapeCodec.OVAL.equals(type)) c.drawOval(new RectF(4.5f, 7, 19.5f, 17), paint);
   else if (ShapeCodec.ARROW.equals(type)) {
    c.drawLine(6, 17, 17, 7, paint); c.drawLine(17, 7, 12.5f, 7.4f, paint); c.drawLine(17, 7, 16.4f, 11.4f, paint);
   } else c.drawLine(6, 17, 18, 7, paint);
  }
 }

 static final class ShapeChoice extends View {
  private final String type;
  private final State state;
  private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
  ShapeChoice(Activity a, String type, int icon, State state) {
   super(a); this.type = type; this.state = state; setClickable(true);
  }
  @Override protected void onDraw(Canvas c) {
   boolean on = type.equals(state.shapeType);
   paint.setStyle(Paint.Style.FILL);
   paint.setColor(on ? 0xFF4A3F2B : 0xFF3A3A3C);
   c.drawRoundRect(new RectF(0, 0, getWidth(), getHeight()), Ui.dp((Activity) getContext(), 12), Ui.dp((Activity) getContext(), 12), paint);
   paint.setStyle(Paint.Style.STROKE);
   paint.setStrokeWidth(2.4f);
   paint.setStrokeCap(Paint.Cap.ROUND);
   paint.setColor(Color.WHITE);
   float cx = getWidth() / 2f, cy = getHeight() / 2f;
   if (ShapeCodec.RECT.equals(type)) c.drawRoundRect(new RectF(cx - 12, cy - 9, cx + 12, cy + 9), 2, 2, paint);
   else if (ShapeCodec.OVAL.equals(type)) c.drawOval(new RectF(cx - 13, cy - 9, cx + 13, cy + 9), paint);
   else if (ShapeCodec.ARROW.equals(type)) {
    c.drawLine(cx - 12, cy + 10, cx + 12, cy - 10, paint);
    c.drawLine(cx + 12, cy - 10, cx + 4, cy - 9, paint);
    c.drawLine(cx + 12, cy - 10, cx + 11, cy - 2, paint);
   } else c.drawLine(cx - 12, cy + 10, cx + 12, cy - 10, paint);
  }
 }
}
