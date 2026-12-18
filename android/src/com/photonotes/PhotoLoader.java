package com.photonotes;

import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Matrix;
import android.media.ExifInterface;
import android.util.Log;
import java.io.File;
import java.io.IOException;

final class PhotoLoader {
 static Bitmap load(File file, int max) {
  BitmapFactory.Options bounds = new BitmapFactory.Options();
  bounds.inJustDecodeBounds = true;
  BitmapFactory.decodeFile(file.getAbsolutePath(), bounds);
  if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return null;
  BitmapFactory.Options options = new BitmapFactory.Options();
  options.inSampleSize = 1;
  while (Math.max(bounds.outWidth / options.inSampleSize, bounds.outHeight / options.inSampleSize) > max * 2 && options.inSampleSize < 1024) options.inSampleSize *= 2;
  Bitmap bitmap = BitmapFactory.decodeFile(file.getAbsolutePath(), options);
  if (bitmap == null) return null;
  int orientation = ExifInterface.ORIENTATION_NORMAL;
  try { orientation = new ExifInterface(file.getAbsolutePath()).getAttributeInt(ExifInterface.TAG_ORIENTATION, ExifInterface.ORIENTATION_NORMAL); }
  catch (IOException | RuntimeException e) { Log.w("PhotoNotes", "Photo metadata unavailable", e); }
  Matrix transform = new Matrix();
  switch (orientation) {
   case ExifInterface.ORIENTATION_FLIP_HORIZONTAL: transform.setScale(-1, 1); break;
   case ExifInterface.ORIENTATION_ROTATE_180: transform.setRotate(180); break;
   case ExifInterface.ORIENTATION_FLIP_VERTICAL: transform.setScale(1, -1); break;
   case ExifInterface.ORIENTATION_TRANSPOSE: transform.setRotate(90); transform.postScale(-1, 1); break;
   case ExifInterface.ORIENTATION_ROTATE_90: transform.setRotate(90); break;
   case ExifInterface.ORIENTATION_TRANSVERSE: transform.setRotate(-90); transform.postScale(-1, 1); break;
   case ExifInterface.ORIENTATION_ROTATE_270: transform.setRotate(-90); break;
   default: return bitmap;
  }
  Bitmap result = Bitmap.createBitmap(bitmap, 0, 0, bitmap.getWidth(), bitmap.getHeight(), transform, true);
  if (result != bitmap) bitmap.recycle();
  return result;
 }
}
