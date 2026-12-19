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
import java.util.ArrayList;

final class MarkupUi {
 interface Host {
  void onTool(String style);
  void onUndo();
  void onColor(int color);
  void onWidth(float width);
  void onOpacity(int opacity);
  void onResetTool();
 }

 static final class State {
  String style = InkCodec.PEN;
  int color = 0xFFE53935;
  float width = InkCodec.defaultWidth(InkCodec.PEN);
  int opacity = 255;
  boolean eraser;
  int ink() { return InkCodec.withOpacity(color, opacity); }
 }

 static LinearLayout tray(Activity a, State state, Host host, Runnable openColor) {
  LinearLayout bar = Ui.row(a);
  bar.setGravity(Gravity.BOTTOM | Gravity.CENTER_HORIZONTAL);
  bar.setPadding(Ui.dp(a, 10), Ui.dp(a, 8), Ui.dp(a, 10), Ui.dp(a, 6));
  bar.setBackground(Ui.stroke(a, 0xFF1E2025, 0xFF34373F, 28, 1));
  String[] styles = {InkCodec.PEN, InkCodec.PENCIL, InkCodec.HIGHLIGHTER, InkCodec.MARKER, "eraser"};
  for (String style : styles) {
   PenView pen = new PenView(a, style, state);
   pen.setOnClickListener(v -> host.onTool(style));
   LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(Ui.dp(a, 36), Ui.dp(a, 78));
   lp.setMargins(Ui.dp(a, 2), 0, Ui.dp(a, 2), 0);
   bar.addView(pen, lp);
  }
  View divider = new View(a);
  divider.setBackgroundColor(0x33FFFFFF);
  LinearLayout.LayoutParams dlp = new LinearLayout.LayoutParams(Ui.dp(a, 1), Ui.dp(a, 28));
  dlp.setMargins(Ui.dp(a, 8), 0, Ui.dp(a, 8), Ui.dp(a, 16));
  bar.addView(divider, dlp);
  View undo = Icons.button(a, Icons.UNDO, Color.WHITE, 40, 20, host::onUndo);
  undo.setContentDescription("Undo");
  bar.addView(undo, new LinearLayout.LayoutParams(Ui.dp(a, 40), Ui.dp(a, 40)));
  View divider2 = new View(a);
  divider2.setBackgroundColor(0x33FFFFFF);
  bar.addView(divider2, dlp);
  ColorChip chip = new ColorChip(a, state);
  chip.setContentDescription("Color picker");
  chip.setOnClickListener(v -> openColor.run());
  bar.addView(chip, new LinearLayout.LayoutParams(Ui.dp(a, 36), Ui.dp(a, 36)));
  return bar;
 }

 static LinearLayout popover(Activity a, State state, Host host) {
  LinearLayout card = Ui.column(a);
  card.setBackground(Ui.stroke(a, 0xFF25272C, 0xFF34373F, 20, 1));
  card.setPadding(Ui.dp(a, 16), Ui.dp(a, 14), Ui.dp(a, 16), Ui.dp(a, 14));
  TextView title = Ui.light(a, titleFor(state), 16, true);
  title.setGravity(Gravity.CENTER);
  title.setTag("title");
  card.addView(title);
  StrokePreview preview = new StrokePreview(a, state);
  preview.setTag("preview");
  LinearLayout.LayoutParams pp = new LinearLayout.LayoutParams(-1, Ui.dp(a, 72));
  pp.topMargin = Ui.dp(a, 10);
  card.addView(preview, pp);

  LinearLayout widthHead = Ui.row(a);
  widthHead.setPadding(0, Ui.dp(a, 12), 0, Ui.dp(a, 6));
  widthHead.addView(Ui.light(a, "Width", 14, true), new LinearLayout.LayoutParams(0, -2, 1));
  TextView reset = Ui.light(a, "Reset", 13, true);
  reset.setTextColor(0xFFFFC107);
  reset.setOnClickListener(v -> host.onResetTool());
  reset.setContentDescription("Reset");
  widthHead.addView(reset);
  card.addView(widthHead);
  WidthDots dots = new WidthDots(a, state, host);
  dots.setTag("dots");
  card.addView(dots, new LinearLayout.LayoutParams(-1, Ui.dp(a, 28)));

  LinearLayout opacityHead = Ui.row(a);
  opacityHead.setPadding(0, Ui.dp(a, 12), 0, Ui.dp(a, 6));
  opacityHead.addView(Ui.light(a, "Opacity", 14, true), new LinearLayout.LayoutParams(0, -2, 1));
  TextView pct = Ui.light(a, ColorMath.opacityPercent(state.ink()) + "%", 13, true);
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
  sheet.setBackground(Ui.stroke(a, 0xFF25272C, 0xFF34373F, 22, 1));
  sheet.setPadding(Ui.dp(a, 14), Ui.dp(a, 12), Ui.dp(a, 14), Ui.dp(a, 14));

  FrameLayout top = new FrameLayout(a);
  LinearLayout toggle = Ui.row(a);
  toggle.setBackground(Ui.shape(a, 0xFF1A1C20, 16));
  toggle.setPadding(Ui.dp(a, 3), Ui.dp(a, 3), Ui.dp(a, 3), Ui.dp(a, 3));
  TextView grid = pillToggle(a, "Grid", true);
  TextView ring = pillToggle(a, "Ring", false);
  toggle.addView(grid);
  toggle.addView(ring);
  FrameLayout.LayoutParams tp = new FrameLayout.LayoutParams(-2, -2, Gravity.CENTER);
  top.addView(toggle, tp);
  View x = Icons.circle(a, Icons.CLOSE, 0xFF3A3D44, Color.WHITE, 32, close);
  x.setContentDescription("Close color picker");
  top.addView(x, new FrameLayout.LayoutParams(Ui.dp(a, 32), Ui.dp(a, 32), Gravity.RIGHT | Gravity.CENTER_VERTICAL));
  sheet.addView(top, new LinearLayout.LayoutParams(-1, Ui.dp(a, 40)));

  ColorGridView gridView = new ColorGridView(a, state, host);
  ColorRingView ringView = new ColorRingView(a, state, host);
  ringView.setVisibility(View.GONE);
  LinearLayout.LayoutParams gp = new LinearLayout.LayoutParams(-1, Ui.dp(a, 196));
  gp.topMargin = Ui.dp(a, 10);
  sheet.addView(gridView, gp);
  sheet.addView(ringView, gp);
  grid.setOnClickListener(v -> { gridView.setVisibility(View.VISIBLE); ringView.setVisibility(View.GONE); paintToggle(grid, ring, true); });
  ring.setOnClickListener(v -> { gridView.setVisibility(View.GONE); ringView.setVisibility(View.VISIBLE); paintToggle(grid, ring, false); });

  OpacityBar opacity = new OpacityBar(a, state, host);
  LinearLayout.LayoutParams op = new LinearLayout.LayoutParams(-1, Ui.dp(a, 22));
  op.topMargin = Ui.dp(a, 12);
  sheet.addView(opacity, op);

  LinearLayout bottom = Ui.row(a);
  bottom.setPadding(0, Ui.dp(a, 12), 0, 0);
  View preview = new View(a);
  preview.setBackground(Ui.shape(a, state.color | 0xFF000000, 16));
  preview.setTag("preview");
  bottom.addView(preview, new LinearLayout.LayoutParams(Ui.dp(a, 72), Ui.dp(a, 72)));
  LinearLayout presets = Ui.column(a);
  presets.setPadding(Ui.dp(a, 12), 0, 0, 0);
  int[] colors = loadPresets(a);
  presets.addView(presetRow(a, state, host, colors, 0, 5, preview, gridView, ringView, opacity));
  presets.addView(presetRow(a, state, host, colors, 5, 9, preview, gridView, ringView, opacity));
  bottom.addView(presets, new LinearLayout.LayoutParams(0, -2, 1));
  sheet.addView(bottom);
  sheet.setTag(new Object[]{gridView, ringView, opacity, preview});
  return sheet;
 }

 static void refreshColorSheet(LinearLayout sheet, State state) {
  Object tag = sheet.getTag();
  if (!(tag instanceof Object[])) return;
  Object[] parts = (Object[]) tag;
  for (Object part : parts) if (part instanceof View) ((View) part).invalidate();
  if (parts[3] instanceof View) ((View) parts[3]).setBackground(Ui.shape((Activity) sheet.getContext(), state.color | 0xFF000000, 16));
 }

 private static LinearLayout presetRow(Activity a, State state, Host host, int[] colors, int from, int to, View preview, View grid, View ring, View opacity) {
  LinearLayout row = Ui.row(a);
  row.setPadding(0, Ui.dp(a, 4), 0, Ui.dp(a, 4));
  for (int i = from; i < to && i < colors.length; i++) {
   final int color = colors[i];
   View dot = new View(a);
   int border = color == 0xFF111111 || color == 0xFF000000 ? 0xFFC5CAD1 : color;
   dot.setBackground(Ui.stroke(a, color, border, 14, color == 0xFF111111 ? 1 : 0));
   LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(Ui.dp(a, 28), Ui.dp(a, 28));
   lp.rightMargin = Ui.dp(a, 8);
   dot.setOnClickListener(v -> {
    state.color = color | 0xFF000000;
    host.onColor(state.ink());
    preview.setBackground(Ui.shape(a, state.color, 16));
    grid.invalidate(); ring.invalidate(); opacity.invalidate();
   });
   row.addView(dot, lp);
  }
  if (to >= 9) {
   TextView plus = Ui.light(a, "+", 18, true);
   plus.setGravity(Gravity.CENTER);
   plus.setBackground(Ui.stroke(a, 0xFF3A3D44, 0xFF5A5E68, 14, 1));
   plus.setContentDescription("Save color");
   plus.setOnClickListener(v -> savePreset(a, state.color));
   row.addView(plus, new LinearLayout.LayoutParams(Ui.dp(a, 28), Ui.dp(a, 28)));
  }
  return row;
 }

 private static TextView pillToggle(Activity a, String label, boolean on) {
  TextView t = Ui.light(a, label, 13, true);
  t.setPadding(Ui.dp(a, 16), Ui.dp(a, 6), Ui.dp(a, 16), Ui.dp(a, 6));
  paintToggleOne(t, on);
  return t;
 }

 private static void paintToggle(TextView grid, TextView ring, boolean gridOn) {
  paintToggleOne(grid, gridOn);
  paintToggleOne(ring, !gridOn);
 }

 private static void paintToggleOne(TextView t, boolean on) {
  t.setBackground(on ? Ui.shape((Activity) t.getContext(), Color.WHITE, 14) : null);
  t.setTextColor(on ? Color.BLACK : Color.WHITE);
 }

 static String titleFor(State state) {
  if (state.eraser) return "Eraser";
  if (InkCodec.PENCIL.equals(state.style)) return "Pencil";
  if (InkCodec.HIGHLIGHTER.equals(state.style)) return "Highlighter";
  if (InkCodec.MARKER.equals(state.style)) return "Marker";
  return "Ballpoint pen";
 }

 static int[] loadPresets(Activity a) {
  SharedPreferences prefs = a.getSharedPreferences("markup", 0);
  String raw = prefs.getString("presets", "");
  int[] defaults = {0xFFE53935, 0xFFFF9800, 0xFFFDD835, 0xFF43A047, 0xFF1E88E5, 0xFF8E24AA, 0xFF111111, 0xFF9E9E9E, 0xFFFFFFFF};
  if (raw == null || raw.trim().isEmpty()) return defaults;
  String[] parts = raw.split(",");
  ArrayList<Integer> out = new ArrayList<>();
  for (String part : parts) try { out.add((int) Long.parseLong(part.trim())); } catch (Exception ignored) {}
  if (out.size() < 9) return defaults;
  int[] colors = new int[Math.min(9, out.size())];
  for (int i = 0; i < colors.length; i++) colors[i] = out.get(i);
  return colors;
 }

 static void savePreset(Activity a, int color) {
  int[] current = loadPresets(a);
  StringBuilder out = new StringBuilder();
  out.append(color | 0xFF000000);
  for (int i = 0; i < current.length - 1; i++) out.append(',').append(current[i]);
  a.getSharedPreferences("markup", 0).edit().putString("presets", out.toString()).apply();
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
   if (InkCodec.MARKER.equals(style)) return "Marker";
   return "Ballpoint pen";
  }
  private boolean active() { return "eraser".equals(style) ? state.eraser : !state.eraser && style.equals(state.style); }
  @Override protected void onDraw(Canvas c) {
   float lift = active() ? -Ui.dp((Activity) getContext(), 10) : 0;
   c.save();
   c.translate(0, lift);
   float w = getWidth(), h = getHeight();
   paint.setStyle(Paint.Style.FILL);
   if ("eraser".equals(style)) {
    paint.setColor(0xFFF2C9C0);
    c.drawRoundRect(new RectF(w * 0.28f, h * 0.18f, w * 0.72f, h * 0.92f), 8, 8, paint);
    paint.setColor(0xFFE8A598);
    c.drawRect(w * 0.28f, h * 0.18f, w * 0.72f, h * 0.42f, paint);
   } else if (InkCodec.HIGHLIGHTER.equals(style)) {
    paint.setColor(0xFFF6D34A);
    c.drawRoundRect(new RectF(w * 0.30f, h * 0.12f, w * 0.70f, h * 0.92f), 6, 6, paint);
    paint.setColor(0xFFE0B000);
    c.drawRect(w * 0.30f, h * 0.72f, w * 0.70f, h * 0.92f, paint);
   } else if (InkCodec.PENCIL.equals(style)) {
    paint.setColor(0xFFE8C27A);
    Path p = new Path();
    p.moveTo(w * 0.50f, h * 0.08f); p.lineTo(w * 0.68f, h * 0.28f); p.lineTo(w * 0.68f, h * 0.92f); p.lineTo(w * 0.32f, h * 0.92f); p.lineTo(w * 0.32f, h * 0.28f); p.close();
    c.drawPath(p, paint);
    paint.setColor(0xFF333333);
    Path tip = new Path(); tip.moveTo(w * 0.50f, h * 0.08f); tip.lineTo(w * 0.58f, h * 0.20f); tip.lineTo(w * 0.42f, h * 0.20f); tip.close();
    c.drawPath(tip, paint);
   } else if (InkCodec.MARKER.equals(style)) {
    paint.setColor(0xFF4A4E57);
    c.drawRoundRect(new RectF(w * 0.28f, h * 0.16f, w * 0.72f, h * 0.92f), 7, 7, paint);
    paint.setColor(state.color | 0xFF000000);
    c.drawRect(w * 0.28f, h * 0.16f, w * 0.72f, h * 0.34f, paint);
   } else {
    paint.setColor(0xFFB0B6C0);
    c.drawRoundRect(new RectF(w * 0.38f, h * 0.10f, w * 0.62f, h * 0.92f), 8, 8, paint);
    paint.setColor(state.color | 0xFF000000);
    c.drawCircle(w * 0.50f, h * 0.16f, w * 0.10f, paint);
   }
   c.restore();
  }
 }

 static final class ColorChip extends View {
  private final State state;
  private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
  ColorChip(Activity a, State state) { super(a); this.state = state; setClickable(true); }
  @Override protected void onDraw(Canvas c) {
   float cx = getWidth() / 2f, cy = getHeight() / 2f, r = Math.min(cx, cy) - 2;
   paint.setShader(new SweepGradient(cx, cy, new int[]{0xFFFF0000, 0xFFFFFF00, 0xFF00FF00, 0xFF00FFFF, 0xFF0000FF, 0xFFFF00FF, 0xFFFF0000}, null));
   paint.setStyle(Paint.Style.STROKE);
   paint.setStrokeWidth(Ui.dp((Activity) getContext(), 3));
   c.drawCircle(cx, cy, r - 2, paint);
   paint.setShader(null);
   paint.setStyle(Paint.Style.FILL);
   paint.setColor(state.color | 0xFF000000);
   c.drawCircle(cx, cy, r - Ui.dp((Activity) getContext(), 6), paint);
  }
 }

 static final class StrokePreview extends View {
  private final State state;
  private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
  StrokePreview(Activity a, State state) { super(a); this.state = state; setBackground(Ui.shape(a, 0xFF32353B, 14)); }
  @Override protected void onDraw(Canvas c) {
   Path path = new Path();
   path.moveTo(getWidth() * 0.08f, getHeight() * 0.62f);
   path.cubicTo(getWidth() * 0.28f, getHeight() * 0.18f, getWidth() * 0.62f, getHeight() * 0.86f, getWidth() * 0.92f, getHeight() * 0.38f);
   paint.setStyle(Paint.Style.STROKE);
   paint.setStrokeCap(InkCodec.HIGHLIGHTER.equals(state.style) ? Paint.Cap.SQUARE : Paint.Cap.ROUND);
   paint.setColor(state.ink());
   paint.setStrokeWidth(Math.max(4f, state.width * Math.min(getWidth(), getHeight()) * 8f));
   c.drawPath(path, paint);
  }
 }

 static final class WidthDots extends View {
  private final State state;
  private final Host host;
  private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
  WidthDots(Activity a, State state, Host host) { super(a); this.state = state; this.host = host; }
  @Override protected void onDraw(Canvas c) {
   int n = 10;
   float y = getHeight() / 2f;
   int selected = Math.max(0, Math.min(n - 1, Math.round((state.width - 0.004f) / 0.004f)));
   paint.setColor(0xFF3A3D44);
   c.drawRoundRect(new RectF(0, y - 8, getWidth(), y + 8), 8, 8, paint);
   for (int i = 0; i < n; i++) {
    float x = 16 + i * (getWidth() - 32) / (n - 1f);
    paint.setColor(i <= selected ? Color.WHITE : 0xFF6B707A);
    c.drawCircle(x, y, i == selected ? 8 : 3.4f, paint);
   }
  }
  @Override public boolean onTouchEvent(MotionEvent e) {
   if (e.getAction() == MotionEvent.ACTION_DOWN || e.getAction() == MotionEvent.ACTION_MOVE) {
    float t = Math.max(0f, Math.min(1f, (e.getX() - 16) / Math.max(1, getWidth() - 32)));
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
   float h = getHeight();
   int cell = Math.max(6, Math.round(h / 2f));
   for (int y = 0; y < getHeight(); y += cell) for (int x = 0; x < getWidth(); x += cell) {
    paint.setColor(((x / cell) + (y / cell)) % 2 == 0 ? 0xFFBDBDBD : 0xFFEEEEEE);
    c.drawRect(x, y, x + cell, y + cell, paint);
   }
   paint.setShader(new LinearGradient(0, 0, getWidth(), 0, 0x00FFFFFF & state.color, state.color | 0xFF000000, Shader.TileMode.CLAMP));
   c.drawRoundRect(new RectF(0, 0, getWidth(), getHeight()), h / 2f, h / 2f, paint);
   paint.setShader(null);
   float x = state.opacity / 255f * getWidth();
   paint.setColor(Color.WHITE);
   c.drawCircle(Math.max(h / 2f, Math.min(getWidth() - h / 2f, x)), h / 2f, h / 2f - 1, paint);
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
   float cw = getWidth() / (float) ColorMath.COLS, ch = getHeight() / (float) ColorMath.ROWS;
   for (int r = 0; r < ColorMath.ROWS; r++) for (int col = 0; col < ColorMath.COLS; col++) {
    paint.setColor(ColorMath.gridColor(col, r));
    float inset = r == 0 ? 1f : 0.6f;
    c.drawRoundRect(new RectF(col * cw + inset, r * ch + inset, (col + 1) * cw - inset, (r + 1) * ch - inset), 3, 3, paint);
   }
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
  ColorRingView(Activity a, State state, Host host) { super(a); this.state = state; this.host = host; }
  @Override protected void onDraw(Canvas c) {
   float cx = getWidth() / 2f, cy = getHeight() / 2f, r = Math.min(cx, cy) - 4;
   paint.setShader(new SweepGradient(cx, cy, new int[]{0xFFFF0000, 0xFFFFFF00, 0xFF00FF00, 0xFF00FFFF, 0xFF0000FF, 0xFFFF00FF, 0xFFFF0000}, null));
   paint.setStyle(Paint.Style.STROKE);
   paint.setStrokeWidth(r * 0.28f);
   c.drawCircle(cx, cy, r * 0.72f, paint);
   paint.setShader(null);
   paint.setStyle(Paint.Style.FILL);
   paint.setColor(state.color | 0xFF000000);
   c.drawCircle(cx, cy, r * 0.28f, paint);
  }
  @Override public boolean onTouchEvent(MotionEvent e) {
   if (e.getAction() == MotionEvent.ACTION_DOWN || e.getAction() == MotionEvent.ACTION_MOVE) {
    int color = ColorMath.ringColor(e.getX() / Math.max(1, getWidth()), e.getY() / Math.max(1, getHeight()));
    if (color != 0) { state.color = color; host.onColor(state.ink()); invalidate(); }
    return true;
   }
   return true;
  }
 }
}
