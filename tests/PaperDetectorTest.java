package com.photonotes;
import java.util.Arrays;
public class PaperDetectorTest {
 public static void main(String[] args){
  int w=180,h=140;int[] p=new int[w*h];Arrays.fill(p,0xff303030);
  for(int y=20;y<120;y++)for(int x=30;x<150;x++)p[y*w+x]=0xffeeeeee;
  for(int y=45;y<50;y++)for(int x=50;x<130;x++)p[y*w+x]=0xff202020;
  float[] r=PaperDetector.detect(p,w,h);if(r==null)throw new AssertionError("page not found");float[] expected={30f/179,20f/139,149f/179,20f/139,149f/179,119f/139,30f/179,119f/139};for(int i=0;i<8;i++)if(Math.abs(r[i]-expected[i])>.025)throw new AssertionError("corner "+i+": "+r[i]);
  Arrays.fill(p,0xff303030);
  for(int y=20;y<=119;y++){int left=30+(y-20)/10,right=149-(y-20)/10;for(int x=left;x<=right;x++)p[y*w+x]=0xffeeeeee;}
  float[] skew=PaperDetector.detect(p,w,h);if(skew==null)throw new AssertionError("skewed page not found");float[] expectedSkew={30f/179,20f/139,149f/179,20f/139,140f/179,119f/139,39f/179,119f/139};for(int i=0;i<8;i++)if(Math.abs(skew[i]-expectedSkew[i])>.04)throw new AssertionError("skewed corner "+i+": "+skew[i]);
  Arrays.fill(p,0xffeeeeee);if(PaperDetector.detect(p,w,h)!=null)throw new AssertionError("uniform image should require manual selection");
  System.out.println("Paper detection checks passed");
 }
}
