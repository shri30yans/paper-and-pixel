package com.photonotes;

import android.app.Activity;
import android.app.Dialog;
import android.graphics.Color;
import android.graphics.drawable.ColorDrawable;
import android.view.Gravity;
import android.view.View;
import android.view.Window;
import android.widget.LinearLayout;
import android.widget.TextView;

final class ExportSheet {
 interface Pick { void onPreset(String preset); }

 static void show(Activity activity, Pick pick) {
  Dialog dialog = new Dialog(activity);
  dialog.requestWindowFeature(Window.FEATURE_NO_TITLE);
  LinearLayout sheet = Ui.column(activity);
  sheet.setBackground(Ui.sheet(activity));
  sheet.setPadding(Ui.dp(activity, 18), Ui.dp(activity, 10), Ui.dp(activity, 18), Ui.dp(activity, 18));

  View handle = new View(activity);
  handle.setBackground(Ui.shape(activity, 0x66FFFFFF, 2));
  LinearLayout.LayoutParams handleLp = new LinearLayout.LayoutParams(Ui.dp(activity, 36), Ui.dp(activity, 4));
  handleLp.gravity = Gravity.CENTER_HORIZONTAL;
  handleLp.bottomMargin = Ui.dp(activity, 12);
  sheet.addView(handle, handleLp);

  LinearLayout header = Ui.row(activity);
  TextView title = Ui.light(activity, "Export size", 18, true);
  header.addView(title, new LinearLayout.LayoutParams(0, -2, 1));
  View close = Icons.button(activity, Icons.CLOSE, Color.WHITE, 40, 20, dialog::dismiss);
  close.setContentDescription("Close");
  header.addView(close, new LinearLayout.LayoutParams(Ui.dp(activity, 40), Ui.dp(activity, 40)));
  sheet.addView(header);
  TextView hint = Ui.light(activity, "Choose a size, then share the PDF.", 13, false);
  hint.setPadding(0, Ui.dp(activity, 2), 0, Ui.dp(activity, 12));
  sheet.addView(hint);

  add(activity, sheet, dialog, pick, ExportPreset.ORIGINAL);
  add(activity, sheet, dialog, pick, ExportPreset.EMAIL);
  add(activity, sheet, dialog, pick, ExportPreset.UNDER_2MB);
  add(activity, sheet, dialog, pick, ExportPreset.SMALLEST);

  dialog.setContentView(sheet);
  Window window = dialog.getWindow();
  if (window != null) {
   window.setBackgroundDrawable(new ColorDrawable(Color.TRANSPARENT));
   window.setLayout(-1, -2);
   window.setGravity(Gravity.BOTTOM);
   window.setDimAmount(0.55f);
  }
  dialog.show();
 }

 private static void add(Activity activity, LinearLayout sheet, Dialog dialog, Pick pick, String preset) {
  LinearLayout row = Ui.column(activity);
  row.setPadding(Ui.dp(activity, 14), Ui.dp(activity, 12), Ui.dp(activity, 14), Ui.dp(activity, 12));
  row.setBackground(Ui.stroke(activity, 0xFF22242A, Ui.HAIRLINE, 14, 1));
  row.addView(Ui.light(activity, ExportPreset.label(preset), 16, true));
  TextView detail = Ui.light(activity, ExportPreset.subtitle(preset) + "  ·  " + ExportPreset.targetLabel(preset), 13, false);
  detail.setPadding(0, Ui.dp(activity, 3), 0, 0);
  row.addView(detail);
  row.setOnClickListener(v -> { dialog.dismiss(); pick.onPreset(preset); });
  row.setClickable(true);
  row.setContentDescription(ExportPreset.label(preset));
  LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-1, -2);
  lp.bottomMargin = Ui.dp(activity, 8);
  sheet.addView(row, lp);
 }
}
