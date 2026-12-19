package com.photonotes;

import android.app.Activity;
import android.content.Intent;
import android.graphics.Bitmap;
import android.graphics.Color;
import android.graphics.pdf.PdfRenderer;
import android.net.Uri;
import android.os.Bundle;
import android.os.ParcelFileDescriptor;
import android.view.Gravity;
import android.view.View;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;
import java.io.File;

public class PdfPreviewActivity extends Activity {
 private PdfRenderer renderer;
 private ParcelFileDescriptor fd;
 private ImageView image;
 private TextView pageLabel;
 private int page;
 private Bitmap current;

 @Override public void onCreate(Bundle state) {
  super.onCreate(state);
  try {
   fd = ParcelFileDescriptor.open(new File(getFilesDir(), getIntent().getStringExtra("file")), ParcelFileDescriptor.MODE_READ_ONLY);
   renderer = new PdfRenderer(fd);
  } catch (Exception e) {
   Toast.makeText(this, "Could not open PDF preview", Toast.LENGTH_LONG).show();
   finish();
   return;
  }
  FrameLayout root = new FrameLayout(this);
  root.setBackgroundColor(Color.BLACK);
  setContentView(root);
  Ui.darkBars(this, root);

  image = new ImageView(this);
  image.setScaleType(ImageView.ScaleType.FIT_CENTER);
  FrameLayout.LayoutParams ip = new FrameLayout.LayoutParams(-1, -1);
  ip.topMargin = Ui.dp(this, 64);
  ip.bottomMargin = Ui.dp(this, 96);
  root.addView(image, ip);

  View back = Icons.button(this, Icons.BACK, Color.WHITE, 44, this::finish);
  FrameLayout.LayoutParams bp = new FrameLayout.LayoutParams(Ui.dp(this, 44), Ui.dp(this, 44), Gravity.TOP | Gravity.LEFT);
  bp.setMargins(Ui.dp(this, 8), Ui.dp(this, 10), 0, 0);
  root.addView(back, bp);

  pageLabel = Ui.pill(this, "");
  FrameLayout.LayoutParams lp = new FrameLayout.LayoutParams(-2, -2, Gravity.TOP | Gravity.CENTER_HORIZONTAL);
  lp.topMargin = Ui.dp(this, 16);
  root.addView(pageLabel, lp);

  View share = Icons.button(this, Icons.SHARE, Color.WHITE, 44, this::share);
  FrameLayout.LayoutParams sp = new FrameLayout.LayoutParams(Ui.dp(this, 44), Ui.dp(this, 44), Gravity.TOP | Gravity.RIGHT);
  sp.setMargins(0, Ui.dp(this, 10), Ui.dp(this, 8), 0);
  root.addView(share, sp);
  share.setContentDescription("Share PDF");

  LinearLayout nav = Ui.row(this);
  nav.setGravity(Gravity.CENTER);
  nav.setPadding(Ui.dp(this, 16), Ui.dp(this, 8), Ui.dp(this, 16), Ui.dp(this, 16));
  FrameLayout.LayoutParams np = new FrameLayout.LayoutParams(-1, -2, Gravity.BOTTOM);
  root.addView(nav, np);
  nav.addView(Icons.labeled(this, Icons.BACK, "Previous", Color.WHITE, () -> showPage(page - 1)), Ui.weight(1));
  View shareCta = Ui.cta(this, "Share PDF", this::share);
  nav.addView(shareCta, new LinearLayout.LayoutParams(0, Ui.dp(this, 52), 1.4f));
  nav.addView(Icons.labeled(this, Icons.NEXT, "Next", Color.WHITE, () -> showPage(page + 1)), Ui.weight(1));

  showPage(state == null ? 0 : state.getInt("page", 0));
 }

 void showPage(int number) {
  if (number < 0 || number >= renderer.getPageCount()) return;
  page = number;
  try (PdfRenderer.Page p = renderer.openPage(page)) {
   float scale = 1684f / Math.max(p.getWidth(), p.getHeight());
   Bitmap b = Bitmap.createBitmap(Math.round(p.getWidth() * scale), Math.round(p.getHeight() * scale), Bitmap.Config.ARGB_8888);
   b.eraseColor(Color.WHITE);
   p.render(b, null, null, PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY);
   image.setImageBitmap(b);
   if (current != null) current.recycle();
   current = b;
  }
  pageLabel.setText((page + 1) + "/" + renderer.getPageCount());
 }

 void share() {
  Intent i = new Intent(Intent.ACTION_SEND);
  i.setType("application/pdf");
  i.putExtra(Intent.EXTRA_STREAM, Uri.parse("content://" + getPackageName() + ".files/" + getIntent().getStringExtra("file")));
  i.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
  startActivity(Intent.createChooser(i, "Share PDF"));
 }

 @Override protected void onSaveInstanceState(Bundle b) { b.putInt("page", page); super.onSaveInstanceState(b); }

 @Override protected void onDestroy() {
  if (renderer != null) renderer.close();
  try { if (fd != null) fd.close(); } catch (Exception ignored) {}
  super.onDestroy();
 }
}
