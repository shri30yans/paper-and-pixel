package com.photonotes;

/** Normalized caption placement and size helpers. */
final class CaptionMath {
 static final float MIN_SIZE = 0.024f;
 static final float MAX_SIZE = 0.14f;
 static final float DEFAULT_SIZE = 0.048f;
 static final float DEFAULT_X = 0.5f;
 static final float DEFAULT_Y = 0.88f;
 static final int DEFAULT_COLOR = 0xff111111;

 static float clampSize(float size) { return Math.max(MIN_SIZE, Math.min(MAX_SIZE, size)); }

 static float clampX(float x) { return Math.max(0.04f, Math.min(0.96f, x)); }

 static float clampY(float y) { return Math.max(0.04f, Math.min(0.96f, y)); }

 static float nudgeSize(float size, float delta) { return clampSize(size + delta); }

 static float[] rotate(float x, float y, int degrees) { return InkCodec.rotatePoint(x, y, degrees); }
}
