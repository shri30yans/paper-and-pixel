package com.photonotes;
import android.content.Context;
import android.graphics.*;
import android.view.MotionEvent;
import android.view.View;

/** Four independent corners in clockwise order, represented in image coordinates. */
final class QuadView extends View {
 private final Bitmap bitmap;private final Paint paint=new Paint(3);private final RectF image=new RectF();private final float[] points;private int selected=-1;
 QuadView(Context c,Bitmap b,float[] corners){super(c);bitmap=b;points=corners.clone();setContentDescription("Drag the four circles to the paper corners");}
 protected void onSizeChanged(int w,int h,int ow,int oh){float s=Math.min((w-40f)/bitmap.getWidth(),(h-40f)/bitmap.getHeight());float bw=bitmap.getWidth()*s,bh=bitmap.getHeight()*s;image.set((w-bw)/2,(h-bh)/2,(w+bw)/2,(h+bh)/2);}
 protected void onDraw(Canvas c){c.drawColor(Color.rgb(30,41,44));paint.setColor(Color.WHITE);paint.setStyle(Paint.Style.FILL);c.drawBitmap(bitmap,null,image,paint);Path path=new Path();for(int i=0;i<4;i++){float x=image.left+points[i*2]*image.width(),y=image.top+points[i*2+1]*image.height();if(i==0)path.moveTo(x,y);else path.lineTo(x,y);}path.close();paint.setColor(0x5521b5a6);c.drawPath(path,paint);paint.setStyle(Paint.Style.STROKE);paint.setStrokeWidth(4);paint.setColor(Color.WHITE);c.drawPath(path,paint);paint.setStyle(Paint.Style.FILL);for(int i=0;i<4;i++){float x=image.left+points[i*2]*image.width(),y=image.top+points[i*2+1]*image.height();c.drawCircle(x,y,14,paint);}}
 public boolean onTouchEvent(MotionEvent e){if(e.getAction()==MotionEvent.ACTION_DOWN){float best=Float.MAX_VALUE;for(int i=0;i<4;i++){float dx=e.getX()-(image.left+points[i*2]*image.width()),dy=e.getY()-(image.top+points[i*2+1]*image.height());float d=dx*dx+dy*dy;if(d<best){best=d;selected=i;}}return true;}if(e.getAction()==MotionEvent.ACTION_MOVE&&selected>=0){points[2*selected]=Math.max(0,Math.min(1,(e.getX()-image.left)/image.width()));points[2*selected+1]=Math.max(0,Math.min(1,(e.getY()-image.top)/image.height()));invalidate();return true;}if(e.getAction()==MotionEvent.ACTION_UP){selected=-1;performClick();return true;}return true;}
 public boolean performClick(){super.performClick();return true;}
 float[] selection(){return points.clone();}
}
