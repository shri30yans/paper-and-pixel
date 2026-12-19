package com.photonotes;

import java.util.ArrayList;

/** Persisted markup swatches, independent of Android SharedPreferences. */
final class MarkupPresets {
 static final int COUNT = 9;

 static int[] defaults() {
  return new int[]{0xFFE53935, 0xFFFF9800, 0xFFFDD835, 0xFF43A047, 0xFF1E88E5, 0xFF8E24AA, 0xFF111111, 0xFF636366, 0xFFFFFFFF};
 }

 static int[] parse(String raw) {
  int[] fallback = defaults();
  if (raw == null || raw.trim().isEmpty()) return fallback;
  String[] parts = raw.split(",");
  ArrayList<Integer> out = new ArrayList<>();
  for (String part : parts) {
   try { out.add((int) Long.parseLong(part.trim()) | 0xFF000000); }
   catch (Exception ignored) {}
  }
  if (out.size() < COUNT) return fallback;
  int[] colors = new int[COUNT];
  for (int i = 0; i < COUNT; i++) colors[i] = out.get(i);
  return colors;
 }

 static String encode(int[] colors) {
  int[] src = colors == null || colors.length == 0 ? defaults() : colors;
  StringBuilder out = new StringBuilder();
  int n = Math.min(COUNT, src.length);
  for (int i = 0; i < n; i++) {
   if (i > 0) out.append(',');
   out.append(src[i] | 0xFF000000);
  }
  return out.toString();
 }

 static int[] insert(int[] current, int color) {
  int[] src = current == null || current.length < COUNT ? defaults() : current;
  int saved = color | 0xFF000000;
  int[] next = new int[COUNT];
  next[0] = saved;
  int write = 1;
  for (int i = 0; i < src.length && write < COUNT; i++) {
   int value = src[i] | 0xFF000000;
   if (value == saved) continue;
   next[write++] = value;
  }
  int[] fallback = defaults();
  for (int i = 0; write < COUNT && i < fallback.length; i++) {
   int value = fallback[i] | 0xFF000000;
   boolean used = false;
   for (int j = 0; j < write; j++) if (next[j] == value) { used = true; break; }
   if (!used) next[write++] = value;
  }
  while (write < COUNT) next[write++] = 0xFF111111;
  return next;
 }
}
