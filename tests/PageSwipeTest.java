package com.photonotes;
public class PageSwipeTest {
 public static void main(String[] args) {
  if (!PageSwipe.startsPageSwipe(false, false, false, -20)) throw new AssertionError("1x swipe");
  if (PageSwipe.startsPageSwipe(true, false, false, -20)) throw new AssertionError("zoomed pan");
  if (!PageSwipe.startsPageSwipe(true, false, true, -20)) throw new AssertionError("right edge next");
  if (!PageSwipe.startsPageSwipe(true, true, false, 20)) throw new AssertionError("left edge previous");
  if (PageSwipe.pageDelta(-120, 0, 80, 800) != 1) throw new AssertionError("next");
  if (PageSwipe.pageDelta(120, 0, 80, 800) != -1) throw new AssertionError("previous");
  if (PageSwipe.pageDelta(-20, 0, 80, 800) != 0) throw new AssertionError("snap back");
  System.out.println("Page swipe checks passed");
 }
}
