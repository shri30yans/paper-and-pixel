package com.photonotes;

import android.app.Activity;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RectF;
import android.view.Gravity;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.TextView;

final class Icons {
 static final int CLOSE = 1, BACK = 2, NEXT = 27, FLASH = 3, FLASH_OFF = 4, FLASH_AUTO = 5, GALLERY = 6,
   CROP = 7, INK = 8, TEXT = 9, ROTATE = 10, DELETE = 11, CHEVRON_UP = 12, CHEVRON_DOWN = 13,
   FILTERS = 14, REORDER = 15, ADD = 16, CHECK = 17, CAMERA = 18, RETAKE = 19, RESET = 20,
   SHARE = 21, PLUS = 22, MORE = 23, UNDO = 24, CLEAR = 25, DOC = 26,
   UNLOCK = 28, SIGN = 29, MARK = 30, SETTINGS = 31, SAVE = 32, TUNE = 33, COMPRESS = 34, IMPORT = 35, DROPPER = 36,
   LASSO = 37, SHAPES = 38, REDO = 39, COPY = 40, CUT = 41, RESIZE = 42;

 static View button(Activity a, int icon, int color, int sizeDp, Runnable action) {
  return button(a, icon, color, sizeDp, 22, action);
 }

 static View button(Activity a, int icon, int color, int sizeDp, int glyphDp, Runnable action) {
  IconView v = new IconView(a, icon, color, glyphDp);
  int s = Ui.dp(a, sizeDp);
  v.setMinimumWidth(s);
  v.setMinimumHeight(s);
  v.setOnClickListener(x -> action.run());
  v.setClickable(true);
  v.setFocusable(true);
  return v;
 }

 static View chrome(Activity a, int icon, Runnable action) {
  IconView v = new IconView(a, icon, Color.WHITE, 22);
  v.setBackground(Ui.glass(a, 22));
  v.setOnClickListener(x -> action.run());
  v.setClickable(true);
  v.setFocusable(true);
  return v;
 }

 static View compact(Activity a, int icon, int color, Runnable action) {
  IconView v = new IconView(a, icon, color, 20);
  v.setBackground(Ui.shape(a, Ui.CHIP, 12));
  v.setOnClickListener(x -> action.run());
  v.setClickable(true);
  v.setFocusable(true);
  return v;
 }

 static View circle(Activity a, int icon, int bg, int fg, int sizeDp, Runnable action) {
  IconView v = new IconView(a, icon, fg, 22);
  v.setBackground(Ui.shape(a, bg, sizeDp / 2));
  v.setOnClickListener(x -> action.run());
  v.setClickable(true);
  return v;
 }

 static View fab(Activity a, Runnable action) {
  IconView v = new IconView(a, PLUS, Color.WHITE, 22);
  v.setBackground(Ui.shape(a, Ui.ACCENT, 16));
  v.setOnClickListener(x -> action.run());
  v.setClickable(true);
  v.setFocusable(true);
  v.setElevation(Ui.dp(a, 8));
  return v;
 }

 static LinearLayout labeled(Activity a, int icon, String label, int color, Runnable action) {
  LinearLayout box = Ui.column(a);
  box.setGravity(Gravity.CENTER);
  box.setPadding(Ui.dp(a, 6), Ui.dp(a, 6), Ui.dp(a, 6), Ui.dp(a, 6));
  IconView v = new IconView(a, icon, color, 22);
  box.addView(v, new LinearLayout.LayoutParams(Ui.dp(a, 22), Ui.dp(a, 22)));
  TextView t = Ui.light(a, label, 11, false);
  t.setTextColor(color);
  t.setGravity(Gravity.CENTER);
  t.setSingleLine(true);
  t.setPadding(0, Ui.dp(a, 4), 0, 0);
  box.addView(t);
  box.setOnClickListener(x -> action.run());
  box.setContentDescription(label);
  box.setClickable(true);
  return box;
 }

 static LinearLayout labeledDark(Activity a, int icon, String label, Runnable action) {
  LinearLayout box = labeled(a, icon, label, Ui.INK, action);
  return box;
 }

 static LinearLayout railItem(Activity a, int icon, String label, Runnable action) {
  LinearLayout row = Ui.row(a);
  row.setPadding(Ui.dp(a, 14), Ui.dp(a, 10), Ui.dp(a, 12), Ui.dp(a, 10));
  TextView t = Ui.light(a, label, 15, false);
  t.setTextColor(Color.WHITE);
  row.addView(t, new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1));
  row.addView(new IconView(a, icon, Color.WHITE, 20), new LinearLayout.LayoutParams(Ui.dp(a, 20), Ui.dp(a, 20)));
  row.setOnClickListener(x -> action.run());
  row.setContentDescription(label);
  row.setClickable(true);
  return row;
 }

 static final class IconView extends View {
  private final int icon;
  private final int color;
  private final int glyphDp;
  private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);

  IconView(Activity a, int icon, int color) { this(a, icon, color, 22); }

  IconView(Activity a, int icon, int color, int glyphDp) {
   super(a);
   this.icon = icon;
   this.color = color;
   this.glyphDp = glyphDp;
  }

  void setIconColor(int c) { invalidate(); }

  @Override protected void onDraw(Canvas c) {
   float density = getResources().getDisplayMetrics().density;
   float view = Math.min(getWidth(), getHeight());
   float glyph = Math.min(view, glyphDp * density);
   c.save();
   c.translate((getWidth() - glyph) / 2f, (getHeight() - glyph) / 2f);
   c.scale(glyph / 24f, glyph / 24f);
   paint.setColor(color);
   paint.setStyle(Paint.Style.STROKE);
   paint.setStrokeWidth(1.85f * 24f / Math.max(1, glyphDp));
   paint.setStrokeCap(Paint.Cap.ROUND);
   paint.setStrokeJoin(Paint.Join.ROUND);
   drawIcon(c, icon, paint);
   c.restore();
  }
 }

 static void drawIcon(Canvas c, int icon, Paint paint) {
  Path p = new Path();
  switch (icon) {
   case CLOSE:
    c.drawLine(6, 6, 18, 18, paint); c.drawLine(18, 6, 6, 18, paint); break;
   case BACK:
    p.moveTo(14.5f, 5); p.lineTo(8, 12); p.lineTo(14.5f, 19); c.drawPath(p, paint); break;
   case NEXT:
    p.moveTo(9.5f, 5); p.lineTo(16, 12); p.lineTo(9.5f, 19); c.drawPath(p, paint); break;
   case FLASH:
    paint.setStyle(Paint.Style.FILL); p.moveTo(13, 2); p.lineTo(6, 13); p.lineTo(11, 13); p.lineTo(10, 22); p.lineTo(18, 10); p.lineTo(13, 10); p.close(); c.drawPath(p, paint); break;
   case FLASH_OFF:
    paint.setStyle(Paint.Style.STROKE); p.moveTo(13, 2); p.lineTo(6, 13); p.lineTo(11, 13); p.lineTo(10, 22); p.lineTo(18, 10); p.lineTo(13, 10); p.close(); c.drawPath(p, paint); c.drawLine(5, 4, 19, 20, paint); break;
   case FLASH_AUTO:
    paint.setStyle(Paint.Style.FILL); p.moveTo(12, 3); p.lineTo(7, 12); p.lineTo(11, 12); p.lineTo(10, 20); p.lineTo(16, 11); p.lineTo(12, 11); p.close(); c.drawPath(p, paint);
    paint.setStyle(Paint.Style.STROKE); paint.setTextSize(6); c.drawText("A", 16.2f, 21.5f, paint); break;
   case GALLERY:
    c.drawRoundRect(new RectF(3.5f, 5.5f, 20.5f, 18.5f), 2.2f, 2.2f, paint);
    c.drawCircle(9, 10, 1.5f, paint); p.moveTo(5, 16.5f); p.lineTo(10, 12); p.lineTo(13, 14.5f); p.lineTo(16, 11.5f); p.lineTo(19.5f, 16.5f); c.drawPath(p, paint); break;
   case CROP:
    c.drawLine(7, 3, 7, 17, paint); c.drawLine(7, 17, 21, 17, paint); c.drawLine(3, 7, 17, 7, paint); c.drawLine(17, 7, 17, 21, paint); break;
   case INK:
    p.moveTo(4, 16); p.cubicTo(8, 8, 10, 18, 14, 10); p.cubicTo(16, 6, 18, 12, 20, 8); c.drawPath(p, paint);
    c.drawLine(4, 20, 14, 20, paint); break;
   case TEXT:
    paint.setStyle(Paint.Style.FILL); paint.setTextSize(16); paint.setTypeface(android.graphics.Typeface.DEFAULT_BOLD); c.drawText("A", 6.2f, 18.5f, paint); break;
   case ROTATE:
    c.drawArc(new RectF(5, 5, 19, 19), 40, 250, false, paint); p.moveTo(16.5f, 4.5f); p.lineTo(19.5f, 8); p.lineTo(15, 8.8f); c.drawPath(p, paint); break;
   case DELETE:
    c.drawLine(5, 7, 19, 7, paint); c.drawLine(9, 7, 9.5f, 4.5f, paint); c.drawLine(15, 7, 14.5f, 4.5f, paint); c.drawLine(9.5f, 4.5f, 14.5f, 4.5f, paint);
    c.drawRoundRect(new RectF(7, 7, 17, 20), 1.5f, 1.5f, paint); c.drawLine(10.5f, 10, 10.5f, 17, paint); c.drawLine(13.5f, 10, 13.5f, 17, paint); break;
   case CHEVRON_UP:
    p.moveTo(6, 14); p.lineTo(12, 8); p.lineTo(18, 14); c.drawPath(p, paint); break;
   case CHEVRON_DOWN:
    p.moveTo(6, 10); p.lineTo(12, 16); p.lineTo(18, 10); c.drawPath(p, paint); break;
   case FILTERS:
    c.drawCircle(9.2f, 12, 5.4f, paint); c.drawCircle(14.8f, 12, 5.4f, paint); break;
   case REORDER:
    paint.setStyle(Paint.Style.FILL);
    for (int y = 0; y < 3; y++) for (int x = 0; x < 3; x++) c.drawCircle(6 + x * 6, 6 + y * 6, 1.35f, paint);
    break;
   case ADD:
    c.drawRoundRect(new RectF(4, 6, 16, 18), 2, 2, paint); c.drawCircle(17.5f, 16.5f, 4, paint); c.drawLine(17.5f, 14.4f, 17.5f, 18.6f, paint); c.drawLine(15.4f, 16.5f, 19.6f, 16.5f, paint); break;
   case CHECK:
    p.moveTo(5, 12.5f); p.lineTo(10, 17.5f); p.lineTo(19, 7); c.drawPath(p, paint); break;
   case CAMERA:
    c.drawRoundRect(new RectF(3.5f, 7, 20.5f, 18.5f), 2.4f, 2.4f, paint); c.drawCircle(12, 12.6f, 3.3f, paint); c.drawLine(8, 7, 9.5f, 4.8f, paint); c.drawLine(9.5f, 4.8f, 14.5f, 4.8f, paint); c.drawLine(14.5f, 4.8f, 16, 7, paint); break;
   case RETAKE:
    c.drawRoundRect(new RectF(3.5f, 8, 16.5f, 18.5f), 2, 2, paint); c.drawCircle(10, 13.2f, 2.6f, paint);
    c.drawArc(new RectF(13, 4, 21, 12), 200, 220, false, paint); break;
   case RESET:
    c.drawLine(5, 9, 5, 5, paint); c.drawLine(5, 5, 9, 5, paint); c.drawLine(19, 9, 19, 5, paint); c.drawLine(19, 5, 15, 5, paint);
    c.drawLine(5, 15, 5, 19, paint); c.drawLine(5, 19, 9, 19, paint); c.drawLine(19, 15, 19, 19, paint); c.drawLine(19, 19, 15, 19, paint); break;
   case SHARE:
    c.drawCircle(7, 12, 2.2f, paint); c.drawCircle(17, 6.5f, 2.2f, paint); c.drawCircle(17, 17.5f, 2.2f, paint);
    c.drawLine(9, 11, 15, 7.5f, paint); c.drawLine(9, 13, 15, 16.5f, paint); break;
   case PLUS:
    c.drawLine(12, 5, 12, 19, paint); c.drawLine(5, 12, 19, 12, paint); break;
   case MORE:
    paint.setStyle(Paint.Style.FILL); c.drawCircle(6, 12, 1.6f, paint); c.drawCircle(12, 12, 1.6f, paint); c.drawCircle(18, 12, 1.6f, paint); break;
   case UNDO:
    c.drawArc(new RectF(5, 6, 19, 20), 200, 230, false, paint); p.moveTo(5, 6); p.lineTo(5, 11); p.lineTo(10, 10); c.drawPath(p, paint); break;
   case CLEAR:
    c.drawLine(6, 6, 18, 18, paint); c.drawLine(18, 6, 6, 18, paint); break;
   case DOC:
    c.drawRoundRect(new RectF(6, 3.5f, 18, 20.5f), 1.8f, 1.8f, paint); c.drawLine(9, 8, 15, 8, paint); c.drawLine(9, 12, 15, 12, paint); c.drawLine(9, 16, 13, 16, paint); break;
   case UNLOCK:
    c.drawRoundRect(new RectF(6, 11, 18, 20), 2, 2, paint); c.drawArc(new RectF(8, 4, 16, 13), 200, 160, false, paint); break;
   case SIGN:
    p.moveTo(4, 16); p.cubicTo(8, 10, 10, 18, 14, 12); p.lineTo(20, 12); c.drawPath(p, paint); c.drawLine(5, 19, 19, 19, paint); break;
   case MARK:
    c.drawCircle(12, 12, 7, paint); paint.setStyle(Paint.Style.FILL); paint.setTextSize(9); c.drawText("1", 9.4f, 15.2f, paint); break;
   case SETTINGS:
    for (int i = 0; i < 8; i++) {
     double a = Math.toRadians(i * 45);
     c.drawLine(12 + (float) Math.cos(a) * 5.6f, 12 + (float) Math.sin(a) * 5.6f,
       12 + (float) Math.cos(a) * 8.5f, 12 + (float) Math.sin(a) * 8.5f, paint);
    }
    c.drawCircle(12, 12, 6.1f, paint);
    c.drawCircle(12, 12, 2.4f, paint);
    break;
   case SAVE:
    p.moveTo(5, 15.5f); p.lineTo(5, 19); p.lineTo(19, 19); p.lineTo(19, 15.5f); c.drawPath(p, paint);
    c.drawLine(12, 4.5f, 12, 14.5f, paint);
    p.reset(); p.moveTo(8, 11); p.lineTo(12, 15); p.lineTo(16, 11); c.drawPath(p, paint);
    break;
   case COMPRESS:
    c.drawRoundRect(new RectF(6, 4.5f, 18, 19.5f), 1.8f, 1.8f, paint);
    c.drawLine(9, 9, 15, 9, paint); c.drawLine(9, 12.5f, 15, 12.5f, paint); c.drawLine(9, 16, 13, 16, paint);
    break;
   case IMPORT:
    c.drawRoundRect(new RectF(4, 7, 20, 18.5f), 2, 2, paint);
    c.drawLine(12, 4.5f, 12, 13.5f, paint);
    p.moveTo(8.5f, 10); p.lineTo(12, 13.8f); p.lineTo(15.5f, 10); c.drawPath(p, paint);
    break;
   case LASSO:
    paint.setStyle(Paint.Style.STROKE);
    paint.setStrokeCap(Paint.Cap.ROUND);
    paint.setStrokeJoin(Paint.Join.ROUND);
    paint.setPathEffect(new android.graphics.DashPathEffect(new float[]{2.15f, 2.05f}, 0.4f));
    c.drawOval(new RectF(11.8f - 7.8f, 11f - 5.8f, 11.8f + 7.8f, 11f + 5.8f), paint);
    paint.setPathEffect(null);
    c.drawCircle(15.5f, 16.5f, 1.55f, paint);
    p.moveTo(15.1f, 17.9f);
    p.cubicTo(14.2f, 19.4f, 12.6f, 20.4f, 11.2f, 20.6f);
    c.drawPath(p, paint);
    break;
   case SHAPES:
    paint.setStyle(Paint.Style.STROKE);
    paint.setStrokeCap(Paint.Cap.ROUND);
    paint.setStrokeJoin(Paint.Join.ROUND);
    p.moveTo(12f, 3.2f);
    p.lineTo(15.6f, 9.6f);
    p.lineTo(8.4f, 9.6f);
    p.close();
    c.drawPath(p, paint);
    c.drawRoundRect(new RectF(3.8f, 12.6f, 10.2f, 19.0f), 1.2f, 1.2f, paint);
    c.drawCircle(16.8f, 15.8f, 3.3f, paint);
    break;
   case REDO:
    c.drawArc(new RectF(5, 6, 19, 20), 110, 230, false, paint); p.moveTo(19, 6); p.lineTo(19, 11); p.lineTo(14, 10); c.drawPath(p, paint); break;
   case COPY:
    c.drawRoundRect(new RectF(8, 7, 18.5f, 19), 1.6f, 1.6f, paint);
    c.drawRoundRect(new RectF(5.5f, 4.5f, 16, 16.5f), 1.6f, 1.6f, paint);
    break;
   case RESIZE:
    c.drawLine(7, 17, 17, 7, paint);
    p.moveTo(13.2f, 7); p.lineTo(17, 7); p.lineTo(17, 10.8f); c.drawPath(p, paint);
    p.reset(); p.moveTo(10.8f, 17); p.lineTo(7, 17); p.lineTo(7, 13.2f); c.drawPath(p, paint);
    break;
   case CUT:
    c.drawCircle(8, 16.5f, 2.3f, paint); c.drawCircle(16, 16.5f, 2.3f, paint);
    c.drawLine(9.6f, 14.8f, 16.8f, 5.4f, paint); c.drawLine(14.4f, 14.8f, 7.2f, 5.4f, paint);
    break;
   case DROPPER:
    p.moveTo(14.5f, 4.5f); p.lineTo(19.5f, 9.5f); p.lineTo(16.8f, 12.2f); p.lineTo(11.8f, 7.2f); p.close(); c.drawPath(p, paint);
    p.reset(); p.moveTo(11.2f, 7.8f); p.lineTo(6.2f, 16.8f); p.lineTo(5.2f, 19.2f); p.lineTo(7.6f, 18.2f); p.lineTo(16.2f, 12.8f); c.drawPath(p, paint);
    break;
   case TUNE:
    c.drawLine(4.5f, 7, 19.5f, 7, paint); c.drawLine(4.5f, 12, 19.5f, 12, paint); c.drawLine(4.5f, 17, 19.5f, 17, paint);
    paint.setStyle(Paint.Style.FILL);
    c.drawCircle(9, 7, 2.15f, paint); c.drawCircle(15.2f, 12, 2.15f, paint); c.drawCircle(11.2f, 17, 2.15f, paint);
    break;
   default:
    c.drawCircle(12, 12, 7, paint);
  }
 }
}
