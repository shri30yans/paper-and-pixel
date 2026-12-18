package com.photonotes;

import android.app.Activity;
import android.content.Intent;
import android.graphics.Bitmap;
import android.graphics.Color;
import android.graphics.RectF;
import android.os.Bundle;
import android.view.Gravity;
import android.view.View;
import android.widget.*;
import java.io.File;

public class ReviewActivity extends Activity {
 private CropView crop; private EditText caption;
 int dp(int n){return (int)(n*getResources().getDisplayMetrics().density+.5f);}
 public void onCreate(Bundle state){super.onCreate(state);Intent in=getIntent();Bitmap bitmap=PhotoLoader.load(new File(getFilesDir(),in.getStringExtra("file")),2200);if(bitmap==null){Toast.makeText(this,"Could not open this photo",Toast.LENGTH_LONG).show();finish();return;}
  LinearLayout root=new LinearLayout(this);root.setOrientation(LinearLayout.HORIZONTAL);root.setBackgroundColor(Color.rgb(244,247,246));root.setFocusableInTouchMode(true);setContentView(root);Ui.insets(root);
  crop=new CropView(this,bitmap,new RectF(in.getFloatExtra("left",0),in.getFloatExtra("top",0),in.getFloatExtra("right",1),in.getFloatExtra("bottom",1)));root.addView(crop,new LinearLayout.LayoutParams(0,-1,3));
  LinearLayout side=new LinearLayout(this);side.setOrientation(1);side.setPadding(dp(20),dp(16),dp(20),dp(16));root.addView(side,new LinearLayout.LayoutParams(0,-1,2));side.addView(Ui.text(this,"Review photo",23,true));TextView help=Ui.text(this,"Drag a corner to crop. Add a caption below.",13,false);side.addView(help);caption=new EditText(this);caption.setGravity(Gravity.TOP);caption.setHint("What should this photo show?");caption.setText(in.getStringExtra("caption"));caption.setTextSize(16);caption.setMinLines(2);side.addView(caption,new LinearLayout.LayoutParams(-1,0,1));
  boolean camera=in.getBooleanExtra("camera",false);if(camera){Button next=Ui.button(this,"Save & next photo",true);side.addView(next);next.setOnClickListener(v->done(true));}Button done=Ui.button(this,camera?"Save & finish":"Save photo",!camera);side.addView(done);done.setOnClickListener(v->done(false));Button cancel=Ui.button(this,"Cancel",false);side.addView(cancel);cancel.setOnClickListener(v->finish());
 }
 void done(boolean next){RectF r=crop.selection();Intent result=new Intent();result.putExtra("caption",caption.getText().toString());result.putExtra("left",r.left);result.putExtra("top",r.top);result.putExtra("right",r.right);result.putExtra("bottom",r.bottom);result.putExtra("next",next);setResult(RESULT_OK,result);finish();}
}
