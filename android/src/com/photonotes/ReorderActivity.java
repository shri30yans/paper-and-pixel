package com.photonotes;

import android.app.Activity;
import android.content.ClipData;
import android.content.Intent;
import android.graphics.Bitmap;
import android.graphics.Color;
import android.os.Bundle;
import android.view.DragEvent;
import android.view.Gravity;
import android.view.View;
import android.widget.*;
import java.io.File;
import java.util.ArrayList;
import java.util.Collections;

/** An overview of the report; the order is committed only when the user taps Done. */
public class ReorderActivity extends Activity {
 private ReportStore.Report report;
 private final ArrayList<Integer> order=new ArrayList<>();
 private GridLayout grid;
 private int columns;

 @Override public void onCreate(Bundle state){
  super.onCreate(state);
  try{report=new ReportStore(this).find(getIntent().getStringExtra("report"));}catch(Exception ignored){report=null;}
  if(report==null){Toast.makeText(this,"Could not open report",Toast.LENGTH_LONG).show();finish();return;}
  int[] saved=state==null?null:state.getIntArray("order");
  if(saved!=null && saved.length==report.photos.size()){for(int n:saved)order.add(n);}else for(int i=0;i<report.photos.size();i++)order.add(i);
  build();
 }
 private void build(){
  LinearLayout root=new LinearLayout(this);root.setOrientation(LinearLayout.HORIZONTAL);root.setBackgroundColor(Ui.PAPER);setContentView(root);Ui.insets(root);
  LinearLayout side=new LinearLayout(this);side.setOrientation(LinearLayout.VERTICAL);side.setPadding(Ui.dp(this,22),Ui.dp(this,18),Ui.dp(this,16),Ui.dp(this,16));root.addView(side,new LinearLayout.LayoutParams(Ui.dp(this,215),-1));
  side.addView(Ui.text(this,"Reorder photos",22,true));TextView hint=Ui.text(this,"Press and hold a photo, then drag it to a new position.",14,false);hint.setPadding(0,Ui.dp(this,8),0,0);side.addView(hint);
  Space gap=new Space(this);side.addView(gap,new LinearLayout.LayoutParams(1,0,1));Button done=Ui.button(this,"Done",true);side.addView(done);done.setOnClickListener(v->finishOrder());Button cancel=Ui.button(this,"Cancel",false);side.addView(cancel);cancel.setOnClickListener(v->finish());
  ScrollView scroll=new ScrollView(this);scroll.setFillViewport(true);scroll.setPadding(0,Ui.dp(this,12),Ui.dp(this,16),Ui.dp(this,12));root.addView(scroll,new LinearLayout.LayoutParams(0,-1,1));
  grid=new GridLayout(this);grid.setAlignmentMode(GridLayout.ALIGN_BOUNDS);int width=getResources().getDisplayMetrics().widthPixels-Ui.dp(this,250);columns=Math.max(2,Math.min(5,width/Ui.dp(this,140)));grid.setColumnCount(columns);scroll.addView(grid);render();
 }
 private void render(){grid.removeAllViews();for(int position=0;position<order.size();position++)addTile(position);}
 private void addTile(int position){
  int original=order.get(position);ReportStore.Photo photo=report.photos.get(original);
  LinearLayout tile=new LinearLayout(this);tile.setOrientation(LinearLayout.VERTICAL);tile.setPadding(Ui.dp(this,7),Ui.dp(this,7),Ui.dp(this,7),Ui.dp(this,5));tile.setBackground(Ui.shape(this,Color.WHITE,12));
  GridLayout.LayoutParams lp=new GridLayout.LayoutParams();lp.width=Ui.dp(this,130);lp.height=GridLayout.LayoutParams.WRAP_CONTENT;lp.setMargins(Ui.dp(this,4),Ui.dp(this,4),Ui.dp(this,4),Ui.dp(this,4));grid.addView(tile,lp);
  ImageView image=new ImageView(this);image.setScaleType(ImageView.ScaleType.CENTER_CROP);image.setBackgroundColor(Color.LTGRAY);Bitmap bitmap=PhotoLoader.load(new File(getFilesDir(),photo.file),300);if(bitmap!=null){int x=Math.max(0,Math.min(bitmap.getWidth()-1,(int)(photo.left*bitmap.getWidth()))),y=Math.max(0,Math.min(bitmap.getHeight()-1,(int)(photo.top*bitmap.getHeight())));int right=Math.max(x+1,Math.min(bitmap.getWidth(),(int)(photo.right*bitmap.getWidth()))),bottom=Math.max(y+1,Math.min(bitmap.getHeight(),(int)(photo.bottom*bitmap.getHeight())));image.setImageBitmap(Bitmap.createBitmap(bitmap,x,y,right-x,bottom-y));}tile.addView(image,new LinearLayout.LayoutParams(-1,Ui.dp(this,78)));
  TextView label=Ui.text(this,(position+1)+"  "+(photo.caption.isEmpty()?"Photo":photo.caption),13,true);label.setMaxLines(1);label.setEllipsize(android.text.TextUtils.TruncateAt.END);label.setPadding(0,Ui.dp(this,5),0,0);tile.addView(label);

  image.setContentDescription("Photo "+(position+1)+". Press and hold to move.");image.setOnLongClickListener(v->{v.startDragAndDrop(ClipData.newPlainText("photo",""),new View.DragShadowBuilder(v),Integer.valueOf(position),0);return true;});
  tile.setOnDragListener((v,event)->{switch(event.getAction()){case DragEvent.ACTION_DRAG_STARTED:return event.getLocalState() instanceof Integer;case DragEvent.ACTION_DRAG_ENTERED:v.setAlpha(.65f);return true;case DragEvent.ACTION_DRAG_EXITED:v.setAlpha(1);return true;case DragEvent.ACTION_DROP:v.setAlpha(1);move((Integer)event.getLocalState(),position);return true;case DragEvent.ACTION_DRAG_ENDED:v.setAlpha(1);return true;default:return true;}});
 }
 private void move(int from,int to){if(from<0||to<0||from>=order.size()||to>=order.size()||from==to)return;Integer item=order.remove(from);order.add(to,item);render();}
 private int[] orderArray(){int[] result=new int[order.size()];for(int i=0;i<result.length;i++)result[i]=order.get(i);return result;}
 private void finishOrder(){Intent data=new Intent();data.putExtra("order",orderArray());setResult(RESULT_OK,data);finish();}
 @Override protected void onSaveInstanceState(Bundle state){state.putIntArray("order",orderArray());super.onSaveInstanceState(state);}
}
