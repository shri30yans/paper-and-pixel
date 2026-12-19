package com.photonotes;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/** Placed signature stamps with optional date labels. */
final class StampCodec {
 static final class Stamp {
  String file, date;
  float x, y, scale;
  Stamp(String file, float x, float y, float scale, String date) {
   this.file = file; this.x = x; this.y = y; this.scale = scale; this.date = date == null ? "" : date;
  }
  Stamp copy() { return new Stamp(file, x, y, scale, date); }
 }

 static String encode(List<Stamp> stamps) {
  if (stamps == null || stamps.isEmpty()) return "";
  StringBuilder out = new StringBuilder();
  for (Stamp s : stamps) {
   if (s.file == null || s.file.isEmpty()) continue;
   if (out.length() > 0) out.append('|');
   out.append(String.format(Locale.US, "f:%s;x:%.5f;y:%.5f;s:%.5f;d:%s", s.file, clamp(s.x), clamp(s.y), Math.max(0.08f, Math.min(0.8f, s.scale)), s.date.replace("|", " ").replace(";", " ")));
  }
  return out.toString();
 }

 static ArrayList<Stamp> decode(String raw) {
  ArrayList<Stamp> stamps = new ArrayList<>();
  if (raw == null || raw.trim().isEmpty()) return stamps;
  for (String part : raw.split("\\|")) {
   try {
    String file = "", date = ""; float x = 0.5f, y = 0.8f, scale = 0.28f;
    for (String field : part.split(";")) {
     if (field.startsWith("f:")) file = field.substring(2);
     else if (field.startsWith("x:")) x = Float.parseFloat(field.substring(2));
     else if (field.startsWith("y:")) y = Float.parseFloat(field.substring(2));
     else if (field.startsWith("s:")) scale = Float.parseFloat(field.substring(2));
     else if (field.startsWith("d:")) date = field.substring(2);
    }
    if (!file.isEmpty()) stamps.add(new Stamp(file, clamp(x), clamp(y), Math.max(0.08f, Math.min(0.8f, scale)), date));
   } catch (RuntimeException ignored) {}
  }
  return stamps;
 }

 static ArrayList<Stamp> rotate(List<Stamp> stamps, int degrees) {
  ArrayList<Stamp> out = new ArrayList<>();
  for (Stamp s : stamps) {
   float[] p = InkCodec.rotatePoint(s.x, s.y, degrees);
   out.add(new Stamp(s.file, p[0], p[1], s.scale, s.date));
  }
  return out;
 }

 private static float clamp(float v) { return Math.max(0f, Math.min(1f, v)); }
}
