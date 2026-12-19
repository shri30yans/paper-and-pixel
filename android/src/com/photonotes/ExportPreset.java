package com.photonotes;

/** Target-size export presets and the iterative JPEG quality/resolution plan. */
final class ExportPreset {
 static final String ORIGINAL = "original", EMAIL = "email", UNDER_2MB = "under2mb", SMALLEST = "smallest";

 static int startQuality(String preset) {
  if (EMAIL.equals(preset)) return 78;
  if (UNDER_2MB.equals(preset)) return 82;
  if (SMALLEST.equals(preset)) return 62;
  return 90;
 }

 static int startMaxSide(String preset) {
  if (EMAIL.equals(preset)) return 1400;
  if (UNDER_2MB.equals(preset)) return 1600;
  if (SMALLEST.equals(preset)) return 1100;
  return 1800;
 }

 static long targetBytes(String preset) {
  if (UNDER_2MB.equals(preset)) return 2L * 1024 * 1024;
  if (EMAIL.equals(preset)) return 5L * 1024 * 1024;
  if (SMALLEST.equals(preset)) return 800L * 1024;
  return Long.MAX_VALUE;
 }

 static boolean needsShrink(String preset, long bytes) {
  return bytes > targetBytes(preset);
 }

 static int nextQuality(int quality) { return Math.max(42, quality - 8); }

 static int nextMaxSide(int maxSide) { return Math.max(720, Math.round(maxSide * 0.85f)); }

 static String label(String preset) {
  if (EMAIL.equals(preset)) return "Email";
  if (UNDER_2MB.equals(preset)) return "Under 2 MB";
  if (SMALLEST.equals(preset)) return "Smallest";
  return "Original";
 }

 static String subtitle(String preset) {
  if (EMAIL.equals(preset)) return "Smaller pages for sending";
  if (UNDER_2MB.equals(preset)) return "Keeps the file under 2 MB";
  if (SMALLEST.equals(preset)) return "Lowest size for slow connections";
  return "Best quality, original resolution";
 }

 static String targetLabel(String preset) {
  if (EMAIL.equals(preset) || UNDER_2MB.equals(preset) || SMALLEST.equals(preset)) return "Target " + formatSize(targetBytes(preset));
  return "No size cap";
 }

 static String formatSize(long bytes) {
  if (bytes < 1024) return bytes + " B";
  if (bytes < 1024 * 1024) {
   float kb = bytes / 1024f;
   if (Math.abs(kb - Math.round(kb)) < 0.05f) return Math.round(kb) + " KB";
   return String.format(java.util.Locale.US, "%.1f KB", kb);
  }
  return String.format(java.util.Locale.US, "%.2f MB", bytes / (1024f * 1024f));
 }
}
