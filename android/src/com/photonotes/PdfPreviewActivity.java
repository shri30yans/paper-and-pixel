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
import android.widget.*;
import java.io.File;

public class PdfPreviewActivity extends Activity {
 private PdfRenderer renderer;private ParcelFileDescriptor fd;private ImageView image;private TextView pageLabel;private Button prev,next;private int page;private Bitmap current;
 public void onCreate(Bundle state){super.onCreate(state);try{fd=ParcelFileDescriptor.open(new File(getFilesDir(),getIntent().getStringExtra("file")),ParcelFileDescriptor.MODE_READ_ONLY);renderer=new PdfRenderer(fd);}catch(Exception e){Toast.makeText(this,"Could not open PDF preview",Toast.LENGTH_LONG).show();finish();return;}
  LinearLayout root=new LinearLayout(this);root.setOrientation(LinearLayout.HORIZONTAL);root.setBackgroundColor(Color.rgb(224,230,229));setContentView(root);Ui.insets(root);image=new ImageView(this);image.setScaleType(ImageView.ScaleType.FIT_CENTER);root.addView(image,new LinearLayout.LayoutParams(0,-1,3));LinearLayout side=new LinearLayout(this);side.setOrientation(1);side.setPadding(Ui.dp(this,20),Ui.dp(this,20),Ui.dp(this,20),Ui.dp(this,20));side.setGravity(Gravity.CENTER_VERTICAL);root.addView(side,new LinearLayout.LayoutParams(0,-1,2));side.addView(Ui.text(this,"PDF preview",23,true));pageLabel=Ui.text(this,"",15,false);side.addView(pageLabel);prev=Ui.button(this,"Previous page",false);side.addView(prev);prev.setOnClickListener(v->showPage(page-1));next=Ui.button(this,"Next page",false);side.addView(next);next.setOnClickListener(v->showPage(page+1));Button share=Ui.button(this,"Share PDF",true);side.addView(share);share.setOnClickListener(v->share());Button back=Ui.button(this,"Back to report",false);side.addView(back);back.setOnClickListener(v->finish());showPage(state==null?0:state.getInt("page",0));}
 void showPage(int number){if(number<0||number>=renderer.getPageCount())return;page=number;try(PdfRenderer.Page p=renderer.openPage(page)){float scale=1684f/Math.max(p.getWidth(),p.getHeight());Bitmap b=Bitmap.createBitmap(Math.round(p.getWidth()*scale),Math.round(p.getHeight()*scale),Bitmap.Config.ARGB_8888);b.eraseColor(Color.WHITE);p.render(b,null,null,PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY);image.setImageBitmap(b);if(current!=null)current.recycle();current=b;}pageLabel.setText("Page "+(page+1)+" of "+renderer.getPageCount());prev.setEnabled(page>0);next.setEnabled(page+1<renderer.getPageCount());}
 void share(){Intent i=new Intent(Intent.ACTION_SEND);i.setType("application/pdf");i.putExtra(Intent.EXTRA_STREAM,Uri.parse("content://"+getPackageName()+".files/"+getIntent().getStringExtra("file")));i.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);startActivity(Intent.createChooser(i,"Share report"));}
 protected void onSaveInstanceState(Bundle b){b.putInt("page",page);super.onSaveInstanceState(b);}
 protected void onDestroy(){if(renderer!=null)renderer.close();try{if(fd!=null)fd.close();}catch(Exception ignored){}super.onDestroy();}
}
