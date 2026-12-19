package com.photonotes;
import java.nio.ByteBuffer;
public class YuvFramesTest {
 public static void main(String[] args) {
  ByteBuffer packed = ByteBuffer.wrap(new byte[]{1,2,3,4,5,6});
  byte[] luma = YuvFrames.luma(packed, 3, 2, 3, 1);
  if (luma == null || luma.length != 6 || luma[0] != 1 || luma[5] != 6) throw new AssertionError("packed");
  ByteBuffer padded = ByteBuffer.wrap(new byte[]{9,8,7,0, 6,5,4,0});
  byte[] strided = YuvFrames.luma(padded, 3, 2, 4, 1);
  if (strided[0] != 9 || strided[3] != 6 || strided[5] != 4) throw new AssertionError("stride");
  if (YuvFrames.luma(null, 3, 2, 3, 1) != null) throw new AssertionError("null");
  System.out.println("YUV frame checks passed");
 }
}
