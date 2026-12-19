package com.photonotes;

/** Decides when a PDF preview drag should pan the page or flip to another page. */
final class PageSwipe {
 static boolean startsPageSwipe(boolean zoomed, boolean atLeftEdge, boolean atRightEdge, float dx) {
  if (!zoomed) return true;
  if (dx < 0) return atRightEdge;
  if (dx > 0) return atLeftEdge;
  return false;
 }

 static int pageDelta(float dx, float velocityX, float threshold, float minVelocity) {
  if (dx <= -threshold || velocityX <= -minVelocity) return 1;
  if (dx >= threshold || velocityX >= minVelocity) return -1;
  return 0;
 }
}
