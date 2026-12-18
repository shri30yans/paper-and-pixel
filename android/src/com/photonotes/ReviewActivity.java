package com.photonotes;

import android.app.Activity;
import android.content.Intent;
import android.graphics.Bitmap;
import android.graphics.RectF;
import android.os.Bundle;
import android.view.Gravity;
import android.widget.*;
import java.io.File;

public class ReviewActivity extends Activity {
 private static final int SCAN=7;
 private CropView crop;private EditText caption;private LinearLayout imageArea;private String source,initial,current,temporary;private boolean completed;
 int dp(int n){return Ui.dp(this,n);}
 public void onCreate(Bundle state){super.onCreate(state);Intent in=getIntent();initial=in.getStringExtra("file");source=in.getStringExtra("source");if(source==null||source.isEmpty())source=initial;current=state==null?initial:state.getString("current",initial);temporary=state==null?null:state.getString("temporary");
  LinearLayout root=new LinearLayout(this);root.setOrientation(LinearLayout.HORIZONTAL);root.setBackgroundColor(Ui.PAPER);root.setFocusableInTouchMode(true);setContentView(root);Ui.insets(root);imageArea=new LinearLayout(this);root.addView(imageArea,new LinearLayout.LayoutParams(0,-1,3));
  LinearLayout side=new LinearLayout(this);side.setOrientation(1);side.setPadding(dp(20),dp(10),dp(20),dp(10));root.addView(side,new LinearLayout.LayoutParams(0,-1,2));
  LinearLayout header=new LinearLayout(this);header.setGravity(Gravity.CENTER_VERTICAL);side.addView(header);header.addView(Ui.text(this,"Review",22,true),new LinearLayout.LayoutParams(0,-2,1));TextView cancel=Ui.text(this,"Cancel",14,true);cancel.setTextColor(Ui.ACCENT);cancel.setPadding(dp(12),dp(8),0,dp(8));header.addView(cancel);cancel.setOnClickListener(v->finish());
  TextView help=Ui.text(this,"Crop the photo or clean up a document.",13,false);help.setSingleLine();side.addView(help);
  LinearLayout modes=new LinearLayout(this);side.addView(modes);Button scan=Ui.button(this,"Scan paper",true);modes.addView(scan,new LinearLayout.LayoutParams(0,dp(44),1));scan.setOnClickListener(v->{Intent i=new Intent(this,ScanActivity.class);i.putExtra("file",source);startActivityForResult(i,SCAN);});Button original=Ui.button(this,"Original",false);modes.addView(original,new LinearLayout.LayoutParams(0,dp(44),1));original.setOnClickListener(v->{if(temporary!=null){new File(getFilesDir(),temporary).delete();temporary=null;}current=source;showImage(new RectF(0,0,1,1));});
  caption=new EditText(this);caption.setGravity(Gravity.TOP);caption.setHint("Caption (optional)");caption.setText(state==null?in.getStringExtra("caption"):state.getString("caption"));caption.setTextSize(15);caption.setMinLines(1);side.addView(caption,new LinearLayout.LayoutParams(-1,dp(48)));side.addView(new Space(this),new LinearLayout.LayoutParams(1,0,1));
  boolean camera=in.getBooleanExtra("camera",false);if(camera){Button next=Ui.button(this,"Save & next photo",true);side.addView(next,new LinearLayout.LayoutParams(-1,dp(44)));next.setOnClickListener(v->done(true));}Button done=Ui.button(this,camera?"Save & finish":"Save photo",!camera);side.addView(done,new LinearLayout.LayoutParams(-1,dp(44)));done.setOnClickListener(v->done(false));

  RectF rect=state!=null?state.getParcelable("crop"):new RectF(in.getFloatExtra("left",0),in.getFloatExtra("top",0),in.getFloatExtra("right",1),in.getFloatExtra("bottom",1));showImage(rect);if(state==null&&in.getBooleanExtra("auto_scan",false)){Intent scanIntent=new Intent(this,ScanActivity.class);scanIntent.putExtra("file",source);startActivityForResult(scanIntent,SCAN);}
 }
 private void showImage(RectF rect){Bitmap bitmap=PhotoLoader.load(new File(getFilesDir(),current),2200);if(bitmap==null){Toast.makeText(this,"Could not open this photo",Toast.LENGTH_LONG).show();finish();return;}imageArea.removeAllViews();crop=new CropView(this,bitmap,rect);imageArea.addView(crop,new LinearLayout.LayoutParams(-1,-1));}
 protected void onActivityResult(int request,int result,Intent data){super.onActivityResult(request,result,data);if(request==SCAN&&result==RESULT_OK&&data!=null){String name=data.getStringExtra("file");if(name!=null){if(temporary!=null)new File(getFilesDir(),temporary).delete();temporary=name;current=name;showImage(new RectF(0,0,1,1));}}}
 void done(boolean next){RectF r=crop.selection();Intent result=new Intent();result.putExtra("caption",caption.getText().toString());result.putExtra("left",r.left);result.putExtra("top",r.top);result.putExtra("right",r.right);result.putExtra("bottom",r.bottom);result.putExtra("file",current);result.putExtra("source",source);result.putExtra("next",next);completed=true;setResult(RESULT_OK,result);finish();}
 protected void onSaveInstanceState(Bundle state){state.putString("current",current);state.putString("temporary",temporary);state.putString("caption",caption.getText().toString());state.putParcelable("crop",crop.selection());super.onSaveInstanceState(state);}
 protected void onDestroy(){if(isFinishing()&&!completed&&temporary!=null)new File(getFilesDir(),temporary).delete();super.onDestroy();}
}
