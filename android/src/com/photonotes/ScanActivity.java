package com.photonotes;
import android.app.Activity;
import android.content.Intent;
import android.graphics.Bitmap;
import android.os.Bundle;
import android.view.Gravity;
import android.view.View;
import android.widget.*;
import java.io.File;
import java.io.FileOutputStream;
import java.util.UUID;

public class ScanActivity extends Activity {
 private Bitmap image;private QuadView quad;private Button use;private TextView status;
 public void onCreate(Bundle b){super.onCreate(b);image=PhotoLoader.load(new File(getFilesDir(),getIntent().getStringExtra("file")),2200);if(image==null){Toast.makeText(this,"Could not open this photo.",Toast.LENGTH_LONG).show();finish();return;}Bitmap sample=Bitmap.createScaledBitmap(image,Math.max(8,image.getWidth()*320/Math.max(image.getWidth(),image.getHeight())),Math.max(8,image.getHeight()*320/Math.max(image.getWidth(),image.getHeight())),true);int[] pixels=new int[sample.getWidth()*sample.getHeight()];sample.getPixels(pixels,0,sample.getWidth(),0,0,sample.getWidth(),sample.getHeight());float[] corners=PaperDetector.detect(pixels,sample.getWidth(),sample.getHeight());if(sample!=image)sample.recycle();boolean detected=corners!=null;if(!detected)corners=new float[]{.05f,.05f,.95f,.05f,.95f,.95f,.05f,.95f};
  LinearLayout root=new LinearLayout(this);root.setOrientation(LinearLayout.HORIZONTAL);root.setBackgroundColor(Ui.PAPER);setContentView(root);Ui.insets(root);quad=new QuadView(this,image,corners);root.addView(quad,new LinearLayout.LayoutParams(0,-1,3));LinearLayout side=new LinearLayout(this);side.setOrientation(1);side.setPadding(Ui.dp(this,20),Ui.dp(this,16),Ui.dp(this,20),Ui.dp(this,16));root.addView(side,new LinearLayout.LayoutParams(0,-1,2));side.addView(Ui.text(this,"Adjust paper edges",23,true));status=Ui.text(this,detected?"Check the detected edges. Drag the circles to adjust.":"Couldn't find the page automatically. Drag the circles to its corners.",14,false);status.setPadding(0,Ui.dp(this,8),0,0);side.addView(status);side.addView(new Space(this),new LinearLayout.LayoutParams(1,0,1));use=Ui.button(this,"Use scan",true);side.addView(use);use.setOnClickListener(v->process());Button back=Ui.button(this,"Back",false);side.addView(back);back.setOnClickListener(v->finish());
 }
 private void process(){float[] points=quad.selection();if(!ScanProcessor.convex(points)){status.setText("Move the corners so they outline the page without crossing.");return;}use.setEnabled(false);status.setText("Cleaning up your scan…");new Thread(()->{String name="scan_"+UUID.randomUUID()+".jpg";try{Bitmap scanned=ScanProcessor.scan(image,points);try(FileOutputStream out=openFileOutput(name,0)){if(!scanned.compress(Bitmap.CompressFormat.JPEG,92,out))throw new java.io.IOException("Image could not be saved");}scanned.recycle();runOnUiThread(()->{Intent data=new Intent();data.putExtra("file",name);setResult(RESULT_OK,data);finish();});}catch(Exception e){new File(getFilesDir(),name).delete();runOnUiThread(()->{status.setText("Couldn't create the scan. Check the corners and try again.");use.setEnabled(true);});}}).start();}
}
