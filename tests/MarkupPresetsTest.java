package com.photonotes;
public class MarkupPresetsTest {
 public static void main(String[] args) {
  int[] defaults = MarkupPresets.parse("");
  if (defaults.length != 9 || defaults[0] != 0xFFE53935) throw new AssertionError("defaults");
  int[] saved = MarkupPresets.insert(defaults, 0xFF123456);
  if (saved[0] != 0xFF123456) throw new AssertionError("insert front");
  if (saved[1] != 0xFFE53935) throw new AssertionError("shift previous");
  String encoded = MarkupPresets.encode(saved);
  int[] roundTrip = MarkupPresets.parse(encoded);
  if (roundTrip[0] != 0xFF123456) throw new AssertionError("persist custom swatch");
  int[] again = MarkupPresets.insert(roundTrip, 0xFF123456);
  if (again[0] != 0xFF123456 || again[1] == 0xFF123456) throw new AssertionError("duplicate custom swatch");
  System.out.println("Markup preset checks passed");
 }
}
