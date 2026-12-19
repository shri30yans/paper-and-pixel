package com.photonotes;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/** Callout shapes stored per page: arrow, circle, rectangle, numbered marker. */
final class MarkCodec {
 static final class Mark {
  String type;
  int color, number;
  float x1, y1, x2, y2;
  Mark(String type, int color, float x1, float y1, float x2, float y2, int number) {
   this.type = type; this.color = color; this.x1 = x1; this.y1 = y1; this.x2 = x2; this.y2 = y2; this.number = number;
  }
  Mark copy() { return new Mark(type, color, x1, y1, x2, y2, number); }
 }

 static String encode(List<Mark> marks) {
  if (marks == null || marks.isEmpty()) return "";
  StringBuilder out = new StringBuilder();
  for (Mark m : marks) {
   if (out.length() > 0) out.append('|');
   out.append(String.format(Locale.US, "t:%s;c:%d;n:%d;p:%.5f,%.5f,%.5f,%.5f", m.type, m.color, m.number, clamp(m.x1), clamp(m.y1), clamp(m.x2), clamp(m.y2)));
  }
  return out.toString();
 }

 static ArrayList<Mark> decode(String raw) {
  ArrayList<Mark> marks = new ArrayList<>();
  if (raw == null || raw.trim().isEmpty()) return marks;
  for (String part : raw.split("\\|")) {
   try {
    String type = "circle"; int color = 0xFFE53935, number = 1; float[] p = {0.2f, 0.2f, 0.4f, 0.4f};
    for (String field : part.split(";")) {
     if (field.startsWith("t:")) type = field.substring(2);
     else if (field.startsWith("c:")) color = Integer.parseInt(field.substring(2));
     else if (field.startsWith("n:")) number = Integer.parseInt(field.substring(2));
     else if (field.startsWith("p:")) {
      String[] n = field.substring(2).split(",");
      if (n.length == 4) for (int i = 0; i < 4; i++) p[i] = clamp(Float.parseFloat(n[i]));
     }
    }
    marks.add(new Mark(type, color, p[0], p[1], p[2], p[3], Math.max(1, number)));
   } catch (RuntimeException ignored) {}
  }
  return marks;
 }

 static ArrayList<Mark> rotate(List<Mark> marks, int degrees) {
  ArrayList<Mark> out = new ArrayList<>();
  for (Mark m : marks) {
   float[] a = InkCodec.rotatePoint(m.x1, m.y1, degrees);
   float[] b = InkCodec.rotatePoint(m.x2, m.y2, degrees);
   out.add(new Mark(m.type, m.color, a[0], a[1], b[0], b[1], m.number));
  }
  return out;
 }

 static int nextNumber(List<Mark> marks) {
  int max = 0;
  for (Mark m : marks) if ("marker".equals(m.type)) max = Math.max(max, m.number);
  return max + 1;
 }

 private static float clamp(float v) { return Math.max(0f, Math.min(1f, v)); }
}
