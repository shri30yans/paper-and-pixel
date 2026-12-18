package com.photonotes;

import android.app.Activity;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.Path;
import android.view.Gravity;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.TextView;

final class CaptureAction extends LinearLayout {
 CaptureAction(Activity activity,String label,boolean camera,Runnable action){super(activity);setGravity(Gravity.CENTER);setOrientation(HORIZONTAL);setPadding(Ui.dp(activity,6),Ui.dp(activity,4),Ui.dp(activity,6),Ui.dp(activity,4));View icon=new Icon(activity,camera);icon.setBackground(Ui.shape(activity,Ui.ACCENT,28));addView(icon,new LayoutParams(Ui.dp(activity,44),Ui.dp(activity,44)));TextView name=Ui.text(activity,"  "+label,14,true);addView(name);setContentDescription(label);setOnClickListener(v->action.run());}
 private static final class Icon extends View {
  private final boolean camera;private final Paint paint=new Paint(Paint.ANTI_ALIAS_FLAG);
  Icon(Activity a,boolean isCamera){super(a);camera=isCamera;}
  protected void onDraw(Canvas c){super.onDraw(c);c.save();c.scale(getWidth()/44f,getHeight()/44f);paint.setColor(Color.WHITE);paint.setStyle(Paint.Style.STROKE);paint.setStrokeWidth(1.8f);paint.setStrokeJoin(Paint.Join.ROUND);if(camera){c.drawRoundRect(10,15,34,32,3,3,paint);c.drawCircle(22,23.5f,5,paint);c.drawLine(14,15,17,12,paint);c.drawLine(17,12,26,12,paint);c.drawLine(26,12,29,15,paint);}else{c.drawRoundRect(11,11,33,33,3,3,paint);c.drawCircle(18,18,2,paint);Path p=new Path();p.moveTo(12,29);p.lineTo(19,22);p.lineTo(23,26);p.lineTo(27,22);p.lineTo(33,28);c.drawPath(p,paint);}c.restore();}
 }
}
