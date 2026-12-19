package com.photonotes;

/** Markup session commit and cancel, using the encoded stroke snapshot. */
final class MarkupSession {
 static String snapshot(String ink) { return ink == null ? "" : ink; }

 static String cancel(String snapshot) { return snapshot(snapshot); }

 static String done(String current) { return snapshot(current); }

 static boolean changed(String snapshot, String current) {
  return !snapshot(snapshot).equals(snapshot(current));
 }
}
