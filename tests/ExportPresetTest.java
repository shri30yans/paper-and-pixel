package com.photonotes;
public class ExportPresetTest {
 public static void main(String[] args) {
  if (ExportPreset.startQuality(ExportPreset.ORIGINAL) != 90) throw new AssertionError("original quality");
  if (ExportPreset.startMaxSide(ExportPreset.SMALLEST) >= ExportPreset.startMaxSide(ExportPreset.ORIGINAL)) throw new AssertionError("smallest side");
  if (!ExportPreset.needsShrink(ExportPreset.UNDER_2MB, 3L * 1024 * 1024)) throw new AssertionError("under 2mb");
  if (ExportPreset.needsShrink(ExportPreset.ORIGINAL, 9L * 1024 * 1024)) throw new AssertionError("original unlimited");
  if (ExportPreset.nextQuality(50) != 42) throw new AssertionError("quality floor");
  if (!ExportPreset.formatSize(1536).contains("KB")) throw new AssertionError("size label");
  System.out.println("Export preset checks passed");
 }
}
