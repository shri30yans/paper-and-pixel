package com.photonotes;

import android.content.Context;
import android.content.SharedPreferences;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import java.io.File;
import java.io.FileOutputStream;
import java.util.ArrayList;
import org.json.JSONArray;

final class SignatureStore {
 private final Context context;
 private final SharedPreferences prefs;

 SignatureStore(Context context) {
  this.context = context;
  prefs = context.getSharedPreferences("signatures_v1", Context.MODE_PRIVATE);
 }

 ArrayList<String> list() {
  ArrayList<String> names = new ArrayList<>();
  try {
   JSONArray a = new JSONArray(prefs.getString("files", "[]"));
   for (int i = 0; i < a.length(); i++) {
    String name = a.getString(i);
    if (new File(context.getFilesDir(), name).exists()) names.add(name);
   }
  } catch (Exception ignored) {}
  return names;
 }

 String save(Bitmap bitmap) throws Exception {
  String name = "sig_" + System.currentTimeMillis() + ".png";
  try (FileOutputStream out = context.openFileOutput(name, 0)) {
   if (!bitmap.compress(Bitmap.CompressFormat.PNG, 100, out)) throw new java.io.IOException("Could not save signature");
  }
  ArrayList<String> names = list();
  names.add(0, name);
  JSONArray a = new JSONArray();
  for (String n : names) a.put(n);
  prefs.edit().putString("files", a.toString()).apply();
  return name;
 }

 Bitmap load(String name) {
  return BitmapFactory.decodeFile(new File(context.getFilesDir(), name).getAbsolutePath());
 }

 static Bitmap removePaper(Bitmap source) {
  Bitmap out = source.copy(Bitmap.Config.ARGB_8888, true);
  int w = out.getWidth(), h = out.getHeight();
  int[] px = new int[w * h];
  out.getPixels(px, 0, w, 0, 0, w, h);
  for (int i = 0; i < px.length; i++) {
   int c = px[i];
   int v = (77 * ((c >> 16) & 255) + 150 * ((c >> 8) & 255) + 29 * (c & 255)) >> 8;
   if (v > 210) px[i] = 0x00000000;
   else {
    int ink = Math.max(0, Math.min(255, (210 - v) * 255 / 180));
    px[i] = (ink << 24) | 0x00111111;
   }
  }
  out.setPixels(px, 0, w, 0, 0, w, h);
  return out;
 }
}
