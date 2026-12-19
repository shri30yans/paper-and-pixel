package com.photonotes;

import android.graphics.Bitmap;

final class Bitmaps {
 static void recycle(Bitmap bitmap) {
  if (bitmap != null && !bitmap.isRecycled()) bitmap.recycle();
 }

 static void replace(Bitmap previous, Bitmap next) {
  if (previous != null && previous != next) recycle(previous);
 }
}
