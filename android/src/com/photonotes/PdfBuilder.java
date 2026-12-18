package com.photonotes;

import android.content.Context;
import android.graphics.*;
import android.text.*;
import java.io.*;
import java.util.ArrayList;

final class PdfBuilder {
 static File create(Context context,ReportStore.Report report)throws Exception{ArrayList<byte[]> pages=new ArrayList<>();ArrayList<Boolean> orientations=new ArrayList<>();for(ReportStore.Photo p:report.photos)render(context,p,report.title,pages,orientations);boolean[] landscape=new boolean[orientations.size()];for(int i=0;i<landscape.length;i++)landscape[i]=orientations.get(i);File file=new File(context.getFilesDir(),"report_"+report.id+".pdf");String error=MainActivity.writePdf(file.getAbsolutePath(),pages.toArray(new byte[0][]),landscape);if(error!=null)throw new IOException(error);return file;}
 static void render(Context context,ReportStore.Photo p,String title,ArrayList<byte[]> pages,ArrayList<Boolean> orientations)throws Exception{
  Bitmap original=PhotoLoader.load(new File(context.getFilesDir(),p.file),1800);if(original==null)throw new IOException("A photo could not be opened. Remove it and add it again.");
  int x=Math.max(0,Math.min(original.getWidth()-1,Math.round(p.left*original.getWidth()))),y=Math.max(0,Math.min(original.getHeight()-1,Math.round(p.top*original.getHeight())));int right=Math.max(x+1,Math.min(original.getWidth(),Math.round(p.right*original.getWidth()))),bottom=Math.max(y+1,Math.min(original.getHeight(),Math.round(p.bottom*original.getHeight())));Rect source=new Rect(x,y,right,bottom);
  if(p.caption.trim().isEmpty()){
   boolean wide=source.width()>source.height();int pageWidth=wide?1684:1190,pageHeight=wide?1190:1684;Bitmap page=Bitmap.createBitmap(pageWidth,pageHeight,Bitmap.Config.ARGB_8888);Canvas canvas=new Canvas(page);canvas.drawColor(Color.WHITE);float scale=Math.min((float)pageWidth/source.width(),(float)pageHeight/source.height());float width=source.width()*scale,height=source.height()*scale;canvas.drawBitmap(original,source,new RectF((pageWidth-width)/2,(pageHeight-height)/2,(pageWidth+width)/2,(pageHeight+height)/2),new Paint(Paint.ANTI_ALIAS_FLAG|Paint.FILTER_BITMAP_FLAG));ByteArrayOutputStream bytes=new ByteArrayOutputStream();page.compress(Bitmap.CompressFormat.JPEG,90,bytes);pages.add(bytes.toByteArray());orientations.add(wide);page.recycle();original.recycle();return;
  }
  TextPaint paint=new TextPaint(3);paint.setColor(Color.rgb(33,42,52));paint.setTextSize(30);StaticLayout layout=StaticLayout.Builder.obtain(p.caption,0,p.caption.length(),paint,1070).setLineSpacing(5,1).build();int line=0;boolean first=true;
  do{Bitmap page=Bitmap.createBitmap(1190,1684,Bitmap.Config.ARGB_8888);Canvas c=new Canvas(page);c.drawColor(Color.WHITE);Paint h=new Paint(3);h.setColor(Color.rgb(22,36,47));h.setTextSize(38);h.setTypeface(Typeface.create("sans-serif-medium",0));c.drawText(TextUtils.ellipsize(title.trim().isEmpty()?"Photo report":title,new TextPaint(h),1070,TextUtils.TruncateAt.END).toString(),60,80,h);int top=120;if(first){float scale=Math.min(1070f/source.width(),1020f/source.height());float w=source.width()*scale,ht=source.height()*scale;c.drawBitmap(original,source,new RectF((1190-w)/2,top,(1190+w)/2,top+ht),new Paint(3));top+=(int)ht+35;}
   int start=line;while(line<layout.getLineCount()&&layout.getLineBottom(line)-layout.getLineTop(start)<=1600-top)line++;if(line==start&&line<layout.getLineCount())throw new IOException("Caption cannot fit on the page");if(line>start){c.save();c.clipRect(60,top,1130,1600);c.translate(60,top-layout.getLineTop(start));layout.draw(c);c.restore();}ByteArrayOutputStream bytes=new ByteArrayOutputStream();page.compress(Bitmap.CompressFormat.JPEG,85,bytes);pages.add(bytes.toByteArray());orientations.add(false);page.recycle();first=false;
  }while(line<layout.getLineCount());original.recycle();
 }
}
