package com.photonotes;

import android.app.Activity;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.os.Build;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.TextView;

final class Ui {
 static final int INK = Color.rgb(18, 22, 28);
 static final int MUTED = Color.rgb(108, 118, 128);
 static final int ACCENT = Color.rgb(10, 132, 255);
 static final int PAPER = 0xFFF5F6F8;
 static final int CARD = Color.WHITE;
 static final int DARK = Color.rgb(8, 8, 10);
 static final int RAIL = 0xD916181D;
 static final int LINE = 0xFFE8EBF0;
 static final int HAIRLINE = 0x26FFFFFF;
 static final int CHIP = 0xFFF0F2F5;

 static int dp(Activity a, int v) { return Math.round(v * a.getResources().getDisplayMetrics().density); }
 static float dpf(Activity a, float v) { return v * a.getResources().getDisplayMetrics().density; }

 static GradientDrawable shape(Activity a, int color, int radius) {
  GradientDrawable d = new GradientDrawable();
  d.setColor(color);
  d.setCornerRadius(dp(a, radius));
  return d;
 }

 static GradientDrawable stroke(Activity a, int fill, int border, int radius, int width) {
  GradientDrawable d = shape(a, fill, radius);
  d.setStroke(dp(a, width), border);
  return d;
 }

 static TextView text(Activity a, String text, int size, boolean bold) {
  TextView v = new TextView(a);
  v.setText(text);
  v.setTextSize(size);
  v.setTextColor(bold ? INK : MUTED);
  if (bold) v.setTypeface(Typeface.create("sans-serif-medium", Typeface.NORMAL));
  return v;
 }

 static TextView light(Activity a, String text, int size, boolean bold) {
  TextView v = text(a, text, size, bold);
  v.setTextColor(bold ? Color.WHITE : 0xCCFFFFFF);
  return v;
 }

 static TextView pill(Activity a, String label) {
  TextView v = light(a, label, 13, true);
  v.setGravity(Gravity.CENTER);
  v.setPadding(dp(a, 12), dp(a, 6), dp(a, 12), dp(a, 6));
  v.setBackground(stroke(a, RAIL, HAIRLINE, 16, 1));
  return v;
 }

 static android.graphics.drawable.GradientDrawable glass(Activity a, int radius) {
  return stroke(a, RAIL, HAIRLINE, radius, 1);
 }

 static android.graphics.drawable.GradientDrawable sheet(Activity a) {
  GradientDrawable d = new GradientDrawable();
  d.setColor(0xFF16181D);
  float r = dp(a, 24);
  d.setCornerRadii(new float[]{r, r, r, r, 0, 0, 0, 0});
  d.setStroke(dp(a, 1), HAIRLINE);
  return d;
 }

 static View cta(Activity a, String label, Runnable action) {
  TextView b = light(a, label, 16, true);
  b.setGravity(Gravity.CENTER);
  b.setBackground(shape(a, ACCENT, 14));
  b.setMinHeight(dp(a, 52));
  b.setOnClickListener(v -> action.run());
  b.setContentDescription(label);
  return b;
 }

 static LinearLayout column(Activity a) {
  LinearLayout l = new LinearLayout(a);
  l.setOrientation(LinearLayout.VERTICAL);
  return l;
 }

 static LinearLayout row(Activity a) {
  LinearLayout l = new LinearLayout(a);
  l.setOrientation(LinearLayout.HORIZONTAL);
  l.setGravity(Gravity.CENTER_VERTICAL);
  return l;
 }

 static void lightBars(Activity a, View root) {
  a.getWindow().setStatusBarColor(PAPER);
  a.getWindow().setNavigationBarColor(PAPER);
  root.setSystemUiVisibility(View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR | View.SYSTEM_UI_FLAG_LIGHT_NAVIGATION_BAR);
  insets(root);
 }

 static void darkBars(Activity a, View root) {
  a.getWindow().setStatusBarColor(Color.BLACK);
  a.getWindow().setNavigationBarColor(Color.BLACK);
  root.setSystemUiVisibility(View.SYSTEM_UI_FLAG_LAYOUT_STABLE);
  insets(root);
 }

 static void insets(View root) {
  if (Build.VERSION.SDK_INT >= 35) {
   root.setOnApplyWindowInsetsListener((v, i) -> {
    android.graphics.Insets x = i.getInsets(android.view.WindowInsets.Type.systemBars() | android.view.WindowInsets.Type.displayCutout() | android.view.WindowInsets.Type.ime());
    v.setPadding(x.left, x.top, x.right, x.bottom);
    return i;
   });
  }
 }

 static FrameLayout.LayoutParams match() { return new FrameLayout.LayoutParams(-1, -1); }

 static LinearLayout.LayoutParams weight(float w) { return new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, w); }
}
