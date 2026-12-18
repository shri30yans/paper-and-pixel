package com.photonotes;

import android.Manifest;
import android.app.Activity;
import android.content.pm.PackageManager;
import android.graphics.Color;
import android.graphics.ImageFormat;
import android.graphics.Matrix;
import android.graphics.SurfaceTexture;
import android.hardware.camera2.*;
import android.hardware.camera2.params.StreamConfigurationMap;
import android.media.Image;
import android.media.ImageReader;
import android.os.*;
import android.util.Size;
import android.view.*;
import android.widget.*;
import java.io.FileOutputStream;
import java.nio.ByteBuffer;
import java.util.Arrays;
import java.util.Collections;

/** Small Camera2 viewfinder; captured JPEGs remain private to the app. */
public class CameraActivity extends Activity {
 private static final int PERMISSION=17;
 private TextureView preview; private Button shutter,flash;
 private HandlerThread thread; private Handler worker;
 private CameraDevice camera; private CameraCaptureSession session; private ImageReader reader;
 private CaptureRequest.Builder request; private String cameraId; private Size previewSize; private int sensorOrientation; private boolean hasFlash,torch,capturing,document,opening; private volatile boolean resumed;
 @Override public void onCreate(Bundle state){super.onCreate(state);document=getIntent().getBooleanExtra("document",false);build();}
 private void build(){
  FrameLayout root=new FrameLayout(this);root.setBackgroundColor(Color.BLACK);setContentView(root);Ui.insets(root);
  preview=new TextureView(this);root.addView(preview,new FrameLayout.LayoutParams(-1,-1));
  LinearLayout bar=new LinearLayout(this);bar.setOrientation(LinearLayout.VERTICAL);bar.setGravity(Gravity.CENTER);bar.setPadding(Ui.dp(this,12),0,Ui.dp(this,12),0);bar.setBackgroundColor(0x99000000);FrameLayout.LayoutParams bp=new FrameLayout.LayoutParams(Ui.dp(this,150),-1,Gravity.RIGHT);root.addView(bar,bp);
  TextView hint=Ui.text(this,"Frame your photo",16,true);hint.setTextColor(Color.WHITE);hint.setGravity(Gravity.CENTER);bar.addView(hint);Button mode=Ui.button(this,document?"Mode: Document":"Mode: Photo",false);bar.addView(mode,new LinearLayout.LayoutParams(-1,Ui.dp(this,44)));mode.setContentDescription("Capture mode");mode.setOnClickListener(v->{document=!document;mode.setText(document?"Mode: Document":"Mode: Photo");});
  shutter=Ui.button(this,"Capture",true);LinearLayout.LayoutParams p=new LinearLayout.LayoutParams(-1,Ui.dp(this,62));p.setMargins(0,Ui.dp(this,20),0,Ui.dp(this,16));bar.addView(shutter,p);shutter.setEnabled(false);shutter.setOnClickListener(v->capture());
  flash=Ui.button(this,"Light off",false);flash.setEnabled(false);bar.addView(flash);flash.setOnClickListener(v->toggleLight());Button close=Ui.button(this,"Done",false);bar.addView(close);close.setOnClickListener(v->finish());
  preview.setSurfaceTextureListener(new TextureView.SurfaceTextureListener(){public void onSurfaceTextureAvailable(SurfaceTexture t,int w,int h){open();}public void onSurfaceTextureSizeChanged(SurfaceTexture t,int w,int h){transform();}public boolean onSurfaceTextureDestroyed(SurfaceTexture t){return true;}public void onSurfaceTextureUpdated(SurfaceTexture t){}});
 }
 @Override protected void onResume(){super.onResume();resumed=true;thread=new HandlerThread("camera");thread.start();worker=new Handler(thread.getLooper());if(checkSelfPermission(Manifest.permission.CAMERA)!=PackageManager.PERMISSION_GRANTED)requestPermissions(new String[]{Manifest.permission.CAMERA},PERMISSION);else if(preview.isAvailable())open();}
 @Override public void onRequestPermissionsResult(int requestCode,String[] permissions,int[] results){super.onRequestPermissionsResult(requestCode,permissions,results);if(requestCode==PERMISSION){if(results.length>0&&results[0]==PackageManager.PERMISSION_GRANTED){if(preview.isAvailable())open();}else{Toast.makeText(this,"Camera access is needed to take a photo.",Toast.LENGTH_LONG).show();finish();}}}
 private void open(){if(worker==null||camera!=null||opening||checkSelfPermission(Manifest.permission.CAMERA)!=PackageManager.PERMISSION_GRANTED)return;opening=true;try{
  CameraManager manager=(CameraManager)getSystemService(CAMERA_SERVICE);for(String id:manager.getCameraIdList()){CameraCharacteristics c=manager.getCameraCharacteristics(id);if(Integer.valueOf(CameraCharacteristics.LENS_FACING_BACK).equals(c.get(CameraCharacteristics.LENS_FACING))){cameraId=id;sensorOrientation=c.get(CameraCharacteristics.SENSOR_ORIENTATION);hasFlash=Boolean.TRUE.equals(c.get(CameraCharacteristics.FLASH_INFO_AVAILABLE));StreamConfigurationMap map=c.get(CameraCharacteristics.SCALER_STREAM_CONFIGURATION_MAP);previewSize=choose(map.getOutputSizes(SurfaceTexture.class),1920*1080);Size photo=choose(map.getOutputSizes(ImageFormat.JPEG),12_000_000);reader=ImageReader.newInstance(photo.getWidth(),photo.getHeight(),ImageFormat.JPEG,2);reader.setOnImageAvailableListener(this::imageReady,worker);break;}}
  if(cameraId==null)throw new IllegalStateException("No rear camera");manager.openCamera(cameraId,new CameraDevice.StateCallback(){public void onOpened(CameraDevice c){opening=false;if(!resumed){c.close();return;}camera=c;startPreview();}public void onDisconnected(CameraDevice c){c.close();camera=null;fail("Camera disconnected.");}public void onError(CameraDevice c,int error){c.close();camera=null;fail("Could not open camera.");}},worker);
 }catch(Exception e){opening=false;fail("Could not open camera. Check camera access and try again.");}}
 private Size choose(Size[] sizes,int maxPixels){Size best=null;long score=Long.MAX_VALUE;for(Size s:sizes){long pixels=(long)s.getWidth()*s.getHeight();if(pixels>maxPixels)continue;long aspect=Math.abs(s.getWidth()*3L-s.getHeight()*4L);long next=aspect*10000-Math.min(pixels,maxPixels);if(next<score){score=next;best=s;}}return best!=null?best:sizes[0];}
 private void startPreview(){try{SurfaceTexture texture=preview.getSurfaceTexture();if(texture==null)return;texture.setDefaultBufferSize(previewSize.getWidth(),previewSize.getHeight());Surface surface=new Surface(texture);request=camera.createCaptureRequest(CameraDevice.TEMPLATE_PREVIEW);request.addTarget(surface);request.set(CaptureRequest.CONTROL_AF_MODE,CaptureRequest.CONTROL_AF_MODE_CONTINUOUS_PICTURE);camera.createCaptureSession(Arrays.asList(surface,reader.getSurface()),new CameraCaptureSession.StateCallback(){public void onConfigured(CameraCaptureSession s){session=s;try{session.setRepeatingRequest(request.build(),null,worker);runOnUiThread(()->{transform();shutter.setEnabled(true);flash.setEnabled(hasFlash);});}catch(CameraAccessException e){fail("Could not start camera preview.");}}public void onConfigureFailed(CameraCaptureSession s){fail("Could not start camera preview.");}},worker);}catch(Exception e){fail("Could not start camera preview.");}}
 private void transform(){if(previewSize==null)return;int w=preview.getWidth(),h=preview.getHeight();if(w==0||h==0)return;int rotation=getWindowManager().getDefaultDisplay().getRotation();int degrees=rotation==Surface.ROTATION_90?90:rotation==Surface.ROTATION_180?180:rotation==Surface.ROTATION_270?270:0;int angle=(sensorOrientation-degrees+360)%360;float bw=(angle==90||angle==270)?previewSize.getHeight():previewSize.getWidth();float bh=(angle==90||angle==270)?previewSize.getWidth():previewSize.getHeight();Matrix m=new Matrix();float scale=Math.max(w/bw,h/bh);m.setScale(bw*scale/w,bh*scale/h,w/2f,h/2f);preview.setTransform(m);}
 private void toggleLight(){if(session==null||!hasFlash)return;try{torch=!torch;request.set(CaptureRequest.FLASH_MODE,torch?CaptureRequest.FLASH_MODE_TORCH:CaptureRequest.FLASH_MODE_OFF);session.setRepeatingRequest(request.build(),null,worker);flash.setText(torch?"Light on":"Light off");}catch(CameraAccessException e){Toast.makeText(this,"Could not change light.",Toast.LENGTH_SHORT).show();}}
 private void capture(){if(capturing||camera==null||session==null)return;capturing=true;shutter.setEnabled(false);try{CaptureRequest.Builder still=camera.createCaptureRequest(CameraDevice.TEMPLATE_STILL_CAPTURE);still.addTarget(reader.getSurface());still.set(CaptureRequest.CONTROL_AF_MODE,CaptureRequest.CONTROL_AF_MODE_CONTINUOUS_PICTURE);if(torch)still.set(CaptureRequest.FLASH_MODE,CaptureRequest.FLASH_MODE_TORCH);int rotation=getWindowManager().getDefaultDisplay().getRotation();int degrees=rotation==Surface.ROTATION_90?90:rotation==Surface.ROTATION_180?180:rotation==Surface.ROTATION_270?270:0;still.set(CaptureRequest.JPEG_ORIENTATION,(sensorOrientation-degrees+360)%360);session.capture(still.build(),null,worker);}catch(Exception e){capturing=false;shutter.setEnabled(true);Toast.makeText(this,"Could not take photo. Try again.",Toast.LENGTH_LONG).show();}}
 private void imageReady(ImageReader source){try(Image image=source.acquireNextImage()){if(image==null)return;ByteBuffer buffer=image.getPlanes()[0].getBuffer();byte[] bytes=new byte[buffer.remaining()];buffer.get(bytes);try(FileOutputStream out=openFileOutput(getIntent().getStringExtra("file"),0)){out.write(bytes);}runOnUiThread(()->{android.content.Intent data=new android.content.Intent();data.putExtra("document",document);setResult(RESULT_OK,data);finish();});}catch(Exception e){fail("Could not save photo. Try again.");}}
 private void fail(String message){runOnUiThread(()->{if(!isFinishing()){Toast.makeText(this,message,Toast.LENGTH_LONG).show();finish();}});}
 @Override protected void onPause(){resumed=false;opening=false;if(session!=null){session.close();session=null;}if(camera!=null){camera.close();camera=null;}if(reader!=null){reader.close();reader=null;}if(thread!=null){thread.quitSafely();thread=null;worker=null;}super.onPause();}
}
