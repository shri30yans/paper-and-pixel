package com.photonotes;

import android.content.Context;
import android.graphics.*;
import android.view.MotionEvent;
import android.view.View;

/** Draggable corners edit an inclusive crop rectangle in normalized image coordinates. */
final class CropView extends View {
 private final Bitmap bitmap;
 private final Paint paint=new Paint(Paint.ANTI_ALIAS_FLAG);
 private final RectF image=new RectF(), crop=new RectF();
 private final RectF normalized;
 private int corner=-1;
 CropView(Context context,Bitmap b,RectF initial){super(context);bitmap=b;normalized=new RectF(initial);setContentDescription("Crop photo by dragging the corners");}
 protected void onSizeChanged(int w,int h,int oldw,int oldh){float scale=Math.min((w-32f)/bitmap.getWidth(),(h-32f)/bitmap.getHeight());float bw=bitmap.getWidth()*scale,bh=bitmap.getHeight()*scale;image.set((w-bw)/2,(h-bh)/2,(w+bw)/2,(h+bh)/2);sync();}
 private void sync(){crop.set(image.left+normalized.left*image.width(),image.top+normalized.top*image.height(),image.left+normalized.right*image.width(),image.top+normalized.bottom*image.height());}
 protected void onDraw(Canvas c){c.drawColor(Color.rgb(30,41,44));paint.setColor(Color.WHITE);paint.setStyle(Paint.Style.FILL);c.drawBitmap(bitmap,null,image,paint);paint.setColor(0x99000000);c.drawRect(image.left,image.top,image.right,crop.top,paint);c.drawRect(image.left,crop.bottom,image.right,image.bottom,paint);c.drawRect(image.left,crop.top,crop.left,crop.bottom,paint);c.drawRect(crop.right,crop.top,image.right,crop.bottom,paint);paint.setStyle(Paint.Style.STROKE);paint.setStrokeWidth(3);paint.setColor(Color.WHITE);c.drawRect(crop,paint);paint.setStyle(Paint.Style.FILL);c.drawCircle(crop.left,crop.top,10,paint);c.drawCircle(crop.right,crop.top,10,paint);c.drawCircle(crop.left,crop.bottom,10,paint);c.drawCircle(crop.right,crop.bottom,10,paint);}
 public boolean onTouchEvent(MotionEvent e){if(e.getAction()==MotionEvent.ACTION_DOWN){float x=e.getX(),y=e.getY();float best=Float.MAX_VALUE;float[] xs={crop.left,crop.right,crop.left,crop.right},ys={crop.top,crop.top,crop.bottom,crop.bottom};for(int i=0;i<4;i++){float d=(x-xs[i])*(x-xs[i])+(y-ys[i])*(y-ys[i]);if(d<best){best=d;corner=i;}}return true;}if(e.getAction()==MotionEvent.ACTION_MOVE&&corner>=0){float x=Math.max(image.left,Math.min(image.right,e.getX())),y=Math.max(image.top,Math.min(image.bottom,e.getY()));float min=Math.min(image.width(),image.height())*.05f;if((corner&1)==0)crop.left=Math.min(x,crop.right-min);else crop.right=Math.max(x,crop.left+min);if(corner<2)crop.top=Math.min(y,crop.bottom-min);else crop.bottom=Math.max(y,crop.top+min);normalized.set((crop.left-image.left)/image.width(),(crop.top-image.top)/image.height(),(crop.right-image.left)/image.width(),(crop.bottom-image.top)/image.height());invalidate();return true;}if(e.getAction()==MotionEvent.ACTION_UP){corner=-1;performClick();return true;}return true;}
 public boolean performClick(){super.performClick();return true;}
 RectF selection(){return new RectF(normalized);}
}
