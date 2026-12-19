package com.photonotes;

import android.Manifest;
import android.app.Activity;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.graphics.Bitmap;
import android.graphics.Color;
import android.graphics.ImageFormat;
import android.graphics.Matrix;
import android.graphics.SurfaceTexture;
import android.graphics.Typeface;
import android.hardware.camera2.CameraAccessException;
import android.hardware.camera2.CameraCaptureSession;
import android.hardware.camera2.CameraCharacteristics;
import android.hardware.camera2.CameraDevice;
import android.hardware.camera2.CameraManager;
import android.hardware.camera2.CaptureRequest;
import android.hardware.camera2.params.StreamConfigurationMap;
import android.media.Image;
import android.media.ImageReader;
import android.net.Uri;
import android.os.Bundle;
import android.os.Handler;
import android.os.HandlerThread;
import android.util.Size;
import android.view.Gravity;
import android.view.Surface;
import android.view.TextureView;
import android.view.View;
import android.widget.FrameLayout;
import android.widget.HorizontalScrollView;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;
import java.io.File;
import java.io.FileOutputStream;
import java.io.InputStream;
import java.io.OutputStream;
import java.nio.ByteBuffer;
import java.text.SimpleDateFormat;
import java.util.ArrayDeque;
import java.util.Arrays;
import java.util.Date;
import java.util.Locale;
import java.util.UUID;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class CameraActivity extends Activity {
 private static final int PERMISSION = 17, SCAN = 18, PICK = 19, REVIEW = 20;
 private static final String[] MODES = {"whiteboard", "scan", "card", "photo"};
 private static final String[] LABELS = {"WHITEBOARD", "SCAN", "BUSINESS CARD", "PHOTO"};

 private TextureView preview;
 private OverlayView overlay;
 private ImageView thumb;
 private TextView badge, flashLabel, batchLabel, processLabel;
 private View shutter, flashPulse;
 private HandlerThread thread;
 private Handler worker, ui;
 private CameraDevice camera;
 private CameraCaptureSession session;
 private ImageReader reader, analyzer;
 private CaptureRequest.Builder request;
 private String cameraId, reportId, mode = "scan";
 private Size previewSize, analysisSize;
 private int sensorOrientation, flashMode = 0;
 private boolean hasFlash, opening, batch = true, analyzing;
 private volatile boolean resumed;
 private ReportStore store;
 private ReportStore.Report report;
 private final QuadSmoother smoother = new QuadSmoother();
 private final ArrayDeque<String> pendingFiles = new ArrayDeque<>();
 private final ExecutorService processor = Executors.newSingleThreadExecutor();
 private float[] lastQuad;
 private int processing;
 private long lastAnalyzeAt;

 @Override public void onCreate(Bundle state) {
  super.onCreate(state);
  reportId = getIntent().getStringExtra("report");
  mode = getPreferences(0).getString("capture_mode", "scan");
  batch = getPreferences(0).getBoolean("batch_mode", true);
  ui = new Handler(getMainLooper());
  try { store = new ReportStore(this); report = store.find(reportId); } catch (Exception e) { report = null; }
  if (report == null) { Toast.makeText(this, "Could not open this document.", Toast.LENGTH_LONG).show(); finish(); return; }
  build();
 }

 private void build() {
  FrameLayout root = new FrameLayout(this);
  root.setBackgroundColor(Color.BLACK);
  setContentView(root);
  Ui.darkBars(this, root);

  preview = new TextureView(this);
  root.addView(preview, Ui.match());
  overlay = new OverlayView(this);
  root.addView(overlay, Ui.match());
  flashPulse = new View(this);
  flashPulse.setBackgroundColor(Color.WHITE);
  flashPulse.setAlpha(0f);
  root.addView(flashPulse, Ui.match());

  View close = Icons.circle(this, Icons.CLOSE, 0x66000000, Color.WHITE, 44, this::leave);
  FrameLayout.LayoutParams cp = new FrameLayout.LayoutParams(Ui.dp(this, 44), Ui.dp(this, 44), Gravity.TOP | Gravity.LEFT);
  cp.setMargins(Ui.dp(this, 16), Ui.dp(this, 12), 0, 0);
  root.addView(close, cp);

  batchLabel = Ui.pill(this, batch ? "Batch" : "Single");
  batchLabel.setOnClickListener(v -> {
   batch = !batch;
   getPreferences(0).edit().putBoolean("batch_mode", batch).apply();
   batchLabel.setText(batch ? "Batch" : "Single");
  });
  FrameLayout.LayoutParams bl = new FrameLayout.LayoutParams(-2, -2, Gravity.TOP | Gravity.CENTER_HORIZONTAL);
  bl.topMargin = Ui.dp(this, 16);
  root.addView(batchLabel, bl);

  LinearLayout flash = Ui.column(this);
  flash.setGravity(Gravity.CENTER);
  flash.setBackground(Ui.shape(this, 0x66000000, 22));
  flash.setPadding(Ui.dp(this, 10), Ui.dp(this, 8), Ui.dp(this, 10), Ui.dp(this, 8));
  flash.addView(new Icons.IconView(this, Icons.FLASH_AUTO, Color.WHITE), new LinearLayout.LayoutParams(Ui.dp(this, 22), Ui.dp(this, 22)));
  flashLabel = Ui.light(this, "Auto", 10, true);
  flash.addView(flashLabel);
  flash.setOnClickListener(v -> cycleFlash());
  FrameLayout.LayoutParams fp = new FrameLayout.LayoutParams(Ui.dp(this, 56), Ui.dp(this, 56), Gravity.TOP | Gravity.RIGHT);
  fp.setMargins(0, Ui.dp(this, 12), Ui.dp(this, 16), 0);
  root.addView(flash, fp);

  LinearLayout bottom = Ui.column(this);
  bottom.setBackgroundColor(0xE6000000);
  bottom.setPadding(0, Ui.dp(this, 10), 0, Ui.dp(this, 12));
  root.addView(bottom, new FrameLayout.LayoutParams(-1, -2, Gravity.BOTTOM));

  LinearLayout capture = Ui.row(this);
  capture.setGravity(Gravity.CENTER_VERTICAL);
  capture.setPadding(Ui.dp(this, 22), Ui.dp(this, 8), Ui.dp(this, 22), Ui.dp(this, 10));
  bottom.addView(capture, new LinearLayout.LayoutParams(-1, Ui.dp(this, 92)));

  View gallery = Icons.circle(this, Icons.GALLERY, 0x33FFFFFF, Color.WHITE, 48, this::pick);
  capture.addView(gallery, new LinearLayout.LayoutParams(Ui.dp(this, 48), Ui.dp(this, 48)));

  FrameLayout shutterWrap = new FrameLayout(this);
  capture.addView(shutterWrap, new LinearLayout.LayoutParams(0, -1, 1));
  shutter = new View(this) {
   private final android.graphics.Paint paint = new android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG);
   @Override protected void onDraw(android.graphics.Canvas c) {
    float cx = getWidth() / 2f, cy = getHeight() / 2f;
    paint.setStyle(android.graphics.Paint.Style.STROKE);
    paint.setStrokeWidth(Ui.dp(CameraActivity.this, 4));
    paint.setColor(Color.WHITE);
    c.drawCircle(cx, cy, Ui.dp(CameraActivity.this, 32), paint);
    paint.setStyle(android.graphics.Paint.Style.FILL);
    c.drawCircle(cx, cy, Ui.dp(CameraActivity.this, 26), paint);
   }
  };
  shutter.setOnClickListener(v -> capture());
  shutterWrap.addView(shutter, new FrameLayout.LayoutParams(Ui.dp(this, 76), Ui.dp(this, 76), Gravity.CENTER));

  FrameLayout stack = new FrameLayout(this);
  capture.addView(stack, new LinearLayout.LayoutParams(Ui.dp(this, 56), Ui.dp(this, 64)));
  thumb = new ImageView(this);
  thumb.setScaleType(ImageView.ScaleType.CENTER_CROP);
  thumb.setBackground(Ui.shape(this, 0xFF2C2C2E, 8));
  stack.addView(thumb, new FrameLayout.LayoutParams(Ui.dp(this, 48), Ui.dp(this, 56), Gravity.CENTER));
  badge = Ui.light(this, "", 11, true);
  badge.setGravity(Gravity.CENTER);
  badge.setBackground(Ui.shape(this, Ui.ACCENT, 10));
  stack.addView(badge, new FrameLayout.LayoutParams(Ui.dp(this, 20), Ui.dp(this, 20), Gravity.TOP | Gravity.RIGHT));
  processLabel = Ui.light(this, "", 10, true);
  processLabel.setGravity(Gravity.CENTER);
  stack.addView(processLabel, new FrameLayout.LayoutParams(-1, -2, Gravity.BOTTOM));
  stack.setOnClickListener(v -> openReview());

  HorizontalScrollView modes = new HorizontalScrollView(this);
  modes.setHorizontalScrollBarEnabled(false);
  LinearLayout row = Ui.row(this);
  row.setPadding(Ui.dp(this, 16), 0, Ui.dp(this, 16), 0);
  modes.addView(row);
  bottom.addView(modes, new LinearLayout.LayoutParams(-1, Ui.dp(this, 36)));
  for (int i = 0; i < MODES.length; i++) {
   final String value = MODES[i];
   TextView label = Ui.light(this, LABELS[i], 13, true);
   label.setPadding(Ui.dp(this, 12), Ui.dp(this, 6), Ui.dp(this, 12), Ui.dp(this, 6));
   label.setTag(value);
   label.setOnClickListener(v -> setMode(value));
   row.addView(label);
  }
  refreshChrome();

  preview.setSurfaceTextureListener(new TextureView.SurfaceTextureListener() {
   public void onSurfaceTextureAvailable(SurfaceTexture t, int w, int h) { open(); }
   public void onSurfaceTextureSizeChanged(SurfaceTexture t, int w, int h) { transform(); }
   public boolean onSurfaceTextureDestroyed(SurfaceTexture t) { return true; }
   public void onSurfaceTextureUpdated(SurfaceTexture t) {}
  });
 }

 private void setMode(String next) {
  mode = next;
  getPreferences(0).edit().putString("capture_mode", mode).apply();
  smoother.reset();
  refreshChrome();
 }

 private void refreshChrome() {
  View root = ((FrameLayout) findViewById(android.R.id.content)).getChildAt(0);
  HorizontalScrollView scroller = findScroller((FrameLayout) root);
  if (scroller != null) {
   LinearLayout row = (LinearLayout) scroller.getChildAt(0);
   for (int i = 0; i < row.getChildCount(); i++) {
    TextView label = (TextView) row.getChildAt(i);
    boolean on = mode.equals(label.getTag());
    label.setTextColor(on ? Color.WHITE : 0x88FFFFFF);
    label.setTypeface(Typeface.create("sans-serif-medium", on ? Typeface.BOLD : Typeface.NORMAL));
   }
  }
  try { store.reload(); report = store.find(reportId); } catch (Exception ignored) {}
  int count = report == null ? 0 : report.photos.size();
  badge.setText(count == 0 ? "" : String.valueOf(count));
  badge.setVisibility(count == 0 ? View.GONE : View.VISIBLE);
  thumb.setVisibility(count == 0 ? View.INVISIBLE : View.VISIBLE);
  processLabel.setText(processing > 0 ? "…" : "");
  if (count > 0) thumb.setImageBitmap(PageRenderer.compose(this, report.photos.get(count - 1), 160));
  else thumb.setImageDrawable(null);
  overlay.setVisibility("photo".equals(mode) ? View.GONE : View.VISIBLE);
 }

 private HorizontalScrollView findScroller(FrameLayout root) {
  for (int i = 0; i < root.getChildCount(); i++) {
   View child = root.getChildAt(i);
   if (child instanceof LinearLayout) {
    LinearLayout bottom = (LinearLayout) child;
    for (int j = 0; j < bottom.getChildCount(); j++) if (bottom.getChildAt(j) instanceof HorizontalScrollView) return (HorizontalScrollView) bottom.getChildAt(j);
   }
  }
  return null;
 }

 private void cycleFlash() {
  flashMode = (flashMode + 1) % 3;
  flashLabel.setText(flashMode == 0 ? "Auto" : flashMode == 1 ? "On" : "Off");
  applyFlash();
 }

 private void applyFlash() {
  if (session == null || request == null || !hasFlash) return;
  try {
   if (flashMode == 1) {
    request.set(CaptureRequest.CONTROL_AE_MODE, CaptureRequest.CONTROL_AE_MODE_ON);
    request.set(CaptureRequest.FLASH_MODE, CaptureRequest.FLASH_MODE_TORCH);
   } else {
    request.set(CaptureRequest.FLASH_MODE, CaptureRequest.FLASH_MODE_OFF);
    request.set(CaptureRequest.CONTROL_AE_MODE, flashMode == 0 ? CaptureRequest.CONTROL_AE_MODE_ON_AUTO_FLASH : CaptureRequest.CONTROL_AE_MODE_ON);
   }
   session.setRepeatingRequest(request.build(), null, worker);
  } catch (CameraAccessException ignored) {}
 }

 @Override protected void onResume() {
  super.onResume();
  resumed = true;
  thread = new HandlerThread("camera");
  thread.start();
  worker = new Handler(thread.getLooper());
  refreshChrome();
  if (checkSelfPermission(Manifest.permission.CAMERA) != PackageManager.PERMISSION_GRANTED) requestPermissions(new String[]{Manifest.permission.CAMERA}, PERMISSION);
  else if (preview.isAvailable()) open();
 }

 @Override public void onRequestPermissionsResult(int requestCode, String[] permissions, int[] results) {
  super.onRequestPermissionsResult(requestCode, permissions, results);
  if (requestCode == PERMISSION) {
   if (results.length > 0 && results[0] == PackageManager.PERMISSION_GRANTED) { if (preview.isAvailable()) open(); }
   else { Toast.makeText(this, "Camera access is needed to take a photo.", Toast.LENGTH_LONG).show(); finish(); }
  }
 }

 private void open() {
  if (worker == null || camera != null || opening || checkSelfPermission(Manifest.permission.CAMERA) != PackageManager.PERMISSION_GRANTED) return;
  opening = true;
  try {
   CameraManager manager = (CameraManager) getSystemService(CAMERA_SERVICE);
   for (String id : manager.getCameraIdList()) {
    CameraCharacteristics c = manager.getCameraCharacteristics(id);
    if (Integer.valueOf(CameraCharacteristics.LENS_FACING_BACK).equals(c.get(CameraCharacteristics.LENS_FACING))) {
     cameraId = id;
     sensorOrientation = c.get(CameraCharacteristics.SENSOR_ORIENTATION);
     hasFlash = Boolean.TRUE.equals(c.get(CameraCharacteristics.FLASH_INFO_AVAILABLE));
     StreamConfigurationMap map = c.get(CameraCharacteristics.SCALER_STREAM_CONFIGURATION_MAP);
     previewSize = choose(map.getOutputSizes(SurfaceTexture.class), 1920 * 1080);
     Size photo = choose(map.getOutputSizes(ImageFormat.JPEG), 12_000_000);
     reader = ImageReader.newInstance(photo.getWidth(), photo.getHeight(), ImageFormat.JPEG, 4);
     reader.setOnImageAvailableListener(this::imageReady, worker);
     Size[] yuv = map.getOutputSizes(ImageFormat.YUV_420_888);
     if (yuv != null && yuv.length > 0) {
      analysisSize = choose(yuv, 640 * 480);
      analyzer = ImageReader.newInstance(analysisSize.getWidth(), analysisSize.getHeight(), ImageFormat.YUV_420_888, 3);
      analyzer.setOnImageAvailableListener(this::analyze, worker);
     }
     break;
    }
   }
   if (cameraId == null) throw new IllegalStateException("No rear camera");
   manager.openCamera(cameraId, new CameraDevice.StateCallback() {
    public void onOpened(CameraDevice c) { opening = false; if (!resumed) { c.close(); return; } camera = c; startPreview(); }
    public void onDisconnected(CameraDevice c) { c.close(); camera = null; fail("Camera disconnected."); }
    public void onError(CameraDevice c, int error) { c.close(); camera = null; fail("Could not open camera."); }
   }, worker);
  } catch (Exception e) { opening = false; fail("Could not open camera. Check camera access and try again."); }
 }

 private Size choose(Size[] sizes, int maxPixels) {
  Size best = null; long score = Long.MAX_VALUE;
  for (Size s : sizes) {
   long pixels = (long) s.getWidth() * s.getHeight();
   if (pixels > maxPixels) continue;
   long aspect = Math.abs(s.getWidth() * 3L - s.getHeight() * 4L);
   long next = aspect * 10000 - Math.min(pixels, maxPixels);
   if (next < score) { score = next; best = s; }
  }
  return best != null ? best : sizes[0];
 }

 private void startPreview() {
  try {
   SurfaceTexture texture = preview.getSurfaceTexture();
   if (texture == null) return;
   texture.setDefaultBufferSize(previewSize.getWidth(), previewSize.getHeight());
   Surface surface = new Surface(texture);
   request = camera.createCaptureRequest(CameraDevice.TEMPLATE_PREVIEW);
   request.addTarget(surface);
   if (analyzer != null) request.addTarget(analyzer.getSurface());
   request.set(CaptureRequest.CONTROL_AF_MODE, CaptureRequest.CONTROL_AF_MODE_CONTINUOUS_PICTURE);
   java.util.ArrayList<Surface> surfaces = new java.util.ArrayList<>();
   surfaces.add(surface); surfaces.add(reader.getSurface());
   if (analyzer != null) surfaces.add(analyzer.getSurface());
   camera.createCaptureSession(surfaces, new CameraCaptureSession.StateCallback() {
    public void onConfigured(CameraCaptureSession s) {
     session = s;
     try { applyFlash(); session.setRepeatingRequest(request.build(), null, worker); runOnUiThread(() -> { transform(); shutter.setEnabled(true); }); }
     catch (CameraAccessException e) { fail("Could not start camera preview."); }
    }
    public void onConfigureFailed(CameraCaptureSession s) {
     if (analyzer != null) { analyzer.close(); analyzer = null; startPreview(); }
     else fail("Could not start camera preview.");
    }
   }, worker);
  } catch (Exception e) { fail("Could not start camera preview."); }
 }

 private void transform() {
  if (previewSize == null) return;
  int w = preview.getWidth(), h = preview.getHeight();
  if (w == 0 || h == 0) return;
  int rotation = getWindowManager().getDefaultDisplay().getRotation();
  int degrees = rotation == Surface.ROTATION_90 ? 90 : rotation == Surface.ROTATION_180 ? 180 : rotation == Surface.ROTATION_270 ? 270 : 0;
  int angle = (sensorOrientation - degrees + 360) % 360;
  float bw = (angle == 90 || angle == 270) ? previewSize.getHeight() : previewSize.getWidth();
  float bh = (angle == 90 || angle == 270) ? previewSize.getWidth() : previewSize.getHeight();
  Matrix m = new Matrix();
  float scale = Math.max(w / bw, h / bh);
  m.setScale(bw * scale / w, bh * scale / h, w / 2f, h / 2f);
  preview.setTransform(m);
 }

 private void analyze(ImageReader source) {
  Image image = source.acquireLatestImage();
  if (image == null) return;
  long now = System.currentTimeMillis();
  if (analyzing || now - lastAnalyzeAt < 90 || "photo".equals(mode)) { image.close(); return; }
  analyzing = true;
  lastAnalyzeAt = now;
  try {
   Image.Plane plane = image.getPlanes()[0];
   ByteBuffer buffer = plane.getBuffer();
   int width = image.getWidth(), height = image.getHeight();
   byte[] luma = new byte[width * height];
   int rowStride = plane.getRowStride();
   int pixelStride = plane.getPixelStride();
   byte[] row = new byte[rowStride];
   for (int y = 0; y < height; y++) {
    buffer.position(y * rowStride);
    int toRead = Math.min(rowStride, buffer.remaining());
    buffer.get(row, 0, toRead);
    for (int x = 0; x < width; x++) luma[y * width + x] = row[x * pixelStride];
   }
   float[] quad = Detect.fromLuma(luma, width, height);
   int rotation = getWindowManager().getDefaultDisplay().getRotation();
   int degrees = rotation == Surface.ROTATION_90 ? 90 : rotation == Surface.ROTATION_180 ? 180 : rotation == Surface.ROTATION_270 ? 270 : 0;
   int angle = (sensorOrientation - degrees + 360) % 360;
   quad = Detect.rotate(quad, angle);
   float[] smooth = smoother.update(quad);
   lastQuad = smooth;
   runOnUiThread(() -> { if (overlay != null) overlay.setQuad(smooth); });
  } catch (Exception ignored) {
  } finally {
   image.close();
   analyzing = false;
  }
 }

 private void capture() {
  if (camera == null || session == null) return;
  try {
   CaptureRequest.Builder still = camera.createCaptureRequest(CameraDevice.TEMPLATE_STILL_CAPTURE);
   still.addTarget(reader.getSurface());
   still.set(CaptureRequest.CONTROL_AF_MODE, CaptureRequest.CONTROL_AF_MODE_CONTINUOUS_PICTURE);
   if (hasFlash && flashMode == 1) still.set(CaptureRequest.FLASH_MODE, CaptureRequest.FLASH_MODE_SINGLE);
   else if (hasFlash && flashMode == 0) still.set(CaptureRequest.CONTROL_AE_MODE, CaptureRequest.CONTROL_AE_MODE_ON_AUTO_FLASH);
   else still.set(CaptureRequest.FLASH_MODE, CaptureRequest.FLASH_MODE_OFF);
   int rotation = getWindowManager().getDefaultDisplay().getRotation();
   int degrees = rotation == Surface.ROTATION_90 ? 90 : rotation == Surface.ROTATION_180 ? 180 : rotation == Surface.ROTATION_270 ? 270 : 0;
   still.set(CaptureRequest.JPEG_ORIENTATION, (sensorOrientation - degrees + 360) % 360);
   String name = "photo_" + UUID.randomUUID() + ".jpg";
   synchronized (pendingFiles) { pendingFiles.add(name); }
   session.capture(still.build(), null, worker);
   pulse();
  } catch (Exception e) {
   Toast.makeText(this, "Could not take photo. Try again.", Toast.LENGTH_LONG).show();
  }
 }

 private void pulse() {
  flashPulse.animate().cancel();
  flashPulse.setAlpha(0.55f);
  flashPulse.animate().alpha(0f).setDuration(140).start();
 }

 private void imageReady(ImageReader source) {
  String name;
  synchronized (pendingFiles) { name = pendingFiles.poll(); }
  try (Image image = source.acquireNextImage()) {
   if (image == null || name == null) return;
   ByteBuffer buffer = image.getPlanes()[0].getBuffer();
   byte[] bytes = new byte[buffer.remaining()];
   buffer.get(bytes);
   try (FileOutputStream out = openFileOutput(name, 0)) { out.write(bytes); }
   final float[] quad = lastQuad == null ? null : lastQuad.clone();
   if (batch && !"photo".equals(mode)) processBatch(name, quad);
   else runOnUiThread(() -> openScan(name));
  } catch (Exception e) {
   runOnUiThread(() -> Toast.makeText(this, "Could not save photo. Try again.", Toast.LENGTH_LONG).show());
  }
 }

 private void processBatch(String source, float[] quad) {
  processing++;
  runOnUiThread(this::refreshChrome);
  processor.execute(() -> {
   String scanned = "scan_" + UUID.randomUUID() + ".jpg";
   try {
    Bitmap image = PhotoLoader.load(new File(getFilesDir(), source), 2200);
    if (image == null) throw new java.io.IOException();
    float[] corners = quad != null ? quad : Detect.fromBitmap(image);
    if (corners == null) corners = QuadMath.inset("card".equals(mode) ? 0.12f : 0.05f);
    Bitmap page = ScanProcessor.scan(image, corners, mode);
    try (FileOutputStream out = openFileOutput(scanned, 0)) { page.compress(Bitmap.CompressFormat.JPEG, 92, out); }
    page.recycle(); image.recycle();
    runOnUiThread(() -> {
     addProcessed(scanned, source);
     processing = Math.max(0, processing - 1);
     flyThumb();
     refreshChrome();
    });
   } catch (Exception e) {
    new File(getFilesDir(), scanned).delete();
    runOnUiThread(() -> { processing = Math.max(0, processing - 1); refreshChrome(); Toast.makeText(this, "Could not process that page.", Toast.LENGTH_SHORT).show(); });
   }
  });
 }

 private void flyThumb() {
  thumb.setScaleX(0.7f); thumb.setScaleY(0.7f); thumb.setAlpha(0.4f);
  thumb.animate().scaleX(1f).scaleY(1f).alpha(1f).setDuration(180).start();
 }

 private void addProcessed(String file, String source) {
  try {
   store.reload();
   report = store.find(reportId);
   if (report == null) return;
   ReportStore.Photo photo = new ReportStore.Photo(file, "", 0, 0, 1, 1);
   photo.source = source;
   photo.capturedAt = new SimpleDateFormat("d MMM yyyy HH:mm", Locale.US).format(new Date());
   if ("scan".equals(mode) || "card".equals(mode)) photo.filter = "document";
   else if ("whiteboard".equals(mode)) photo.filter = "whiteboard";
   if ("card".equals(mode)) {
    boolean needBack = !report.photos.isEmpty() && "id_front".equals(report.photos.get(report.photos.size() - 1).kind);
    photo.kind = needBack ? "id_back" : "id_front";
   }
   report.photos.add(photo);
   store.save();
  } catch (Exception e) {
   Toast.makeText(this, "Could not save this page.", Toast.LENGTH_LONG).show();
  }
 }

 private void openScan(String file) {
  Intent i = new Intent(this, ScanActivity.class);
  i.putExtra("file", file);
  i.putExtra("report", reportId);
  i.putExtra("mode", mode);
  startActivityForResult(i, SCAN);
 }

 private void pick() {
  Intent i = new Intent(Intent.ACTION_OPEN_DOCUMENT);
  i.setType("image/*");
  i.addCategory(Intent.CATEGORY_OPENABLE);
  startActivityForResult(i, PICK);
 }

 private void openReview() {
  try { store.reload(); report = store.find(reportId); } catch (Exception ignored) {}
  if (report == null || report.photos.isEmpty()) { Toast.makeText(this, "Capture a page first.", Toast.LENGTH_SHORT).show(); return; }
  Intent i = new Intent(this, ReviewActivity.class);
  i.putExtra("report", reportId);
  i.putExtra("index", report.photos.size() - 1);
  startActivityForResult(i, REVIEW);
 }

 private void leave() {
  try { store.reload(); report = store.find(reportId); } catch (Exception ignored) {}
  if (report != null && !report.photos.isEmpty()) openReview();
  else finish();
 }

 @Override protected void onActivityResult(int request, int result, Intent data) {
  super.onActivityResult(request, result, data);
  if (request == SCAN) {
   if (result == RESULT_OK && data != null) {
    addPage(data);
    if (data.getBooleanExtra("review", false)) openReview();
   }
   refreshChrome();
  } else if (request == PICK && result == RESULT_OK && data != null && data.getData() != null) {
   copySelected(data.getData());
  } else if (request == REVIEW) {
   refreshChrome();
   if (result == RESULT_OK && data != null && data.getBooleanExtra("finished", false)) { setResult(RESULT_OK, data); finish(); }
  }
 }

 private void copySelected(Uri selected) {
  String file = "photo_" + UUID.randomUUID() + ".jpg";
  processor.execute(() -> {
   try (InputStream in = getContentResolver().openInputStream(selected); OutputStream out = openFileOutput(file, 0)) {
    if (in == null) throw new java.io.IOException();
    byte[] b = new byte[16384]; int n;
    while ((n = in.read(b)) != -1) out.write(b, 0, n);
    runOnUiThread(() -> openScan(file));
   } catch (Exception e) {
    new File(getFilesDir(), file).delete();
    runOnUiThread(() -> Toast.makeText(this, "Could not open that image.", Toast.LENGTH_LONG).show());
   }
  });
 }

 private void addPage(Intent data) {
  try {
   store.reload();
   report = store.find(reportId);
   if (report == null) return;
   String file = data.getStringExtra("file");
   String source = data.getStringExtra("source");
   ReportStore.Photo photo = new ReportStore.Photo(file, "", 0, 0, 1, 1);
   photo.source = source == null ? file : source;
   photo.capturedAt = new SimpleDateFormat("d MMM yyyy HH:mm", Locale.US).format(new Date());
   if ("scan".equals(mode) || "card".equals(mode)) photo.filter = "document";
   else if ("whiteboard".equals(mode)) photo.filter = "whiteboard";
   if ("card".equals(mode)) {
    boolean needBack = !report.photos.isEmpty() && "id_front".equals(report.photos.get(report.photos.size() - 1).kind);
    photo.kind = needBack ? "id_back" : "id_front";
   }
   report.photos.add(photo);
   store.save();
  } catch (Exception e) {
   Toast.makeText(this, "Could not save this page.", Toast.LENGTH_LONG).show();
  }
 }

 private void fail(String message) {
  runOnUiThread(() -> { if (!isFinishing()) { Toast.makeText(this, message, Toast.LENGTH_LONG).show(); finish(); } });
 }

 @Override protected void onPause() {
  resumed = false;
  opening = false;
  if (session != null) { session.close(); session = null; }
  if (camera != null) { camera.close(); camera = null; }
  if (reader != null) { reader.close(); reader = null; }
  if (analyzer != null) { analyzer.close(); analyzer = null; }
  if (thread != null) { thread.quitSafely(); thread = null; worker = null; }
  super.onPause();
 }

 @Override protected void onDestroy() {
  processor.shutdownNow();
  super.onDestroy();
 }
}
