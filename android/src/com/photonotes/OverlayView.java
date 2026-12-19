package com.photonotes;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Path;
import android.view.View;

/** Live blue document border drawn over the camera preview. */
final class OverlayView extends View {
 private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
 private float[] quad;

 OverlayView(Context context) { super(context); setWillNotDraw(false); }

 void setQuad(float[] next) { quad = next == null ? null : next.clone(); invalidate(); }

 @Override protected void onDraw(Canvas c) {
  if (quad == null || quad.length != 8) return;
  Path path = new Path();
  for (int i = 0; i < 4; i++) {
   float x = quad[i * 2] * getWidth(), y = quad[i * 2 + 1] * getHeight();
   if (i == 0) path.moveTo(x, y); else path.lineTo(x, y);
  }
  path.close();
  paint.setStyle(Paint.Style.FILL);
  paint.setColor(0x330A84FF);
  c.drawPath(path, paint);
  paint.setStyle(Paint.Style.STROKE);
  paint.setStrokeWidth(6);
  paint.setColor(0xFF2F80FF);
  c.drawPath(path, paint);
 }
}
