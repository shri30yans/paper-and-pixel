package com.photonotes;

/** Detects a bright, connected page against a darker surface; null means adjust manually. */
final class PaperDetector {
 static float[] detect(int[] pixels,int width,int height){
  if(width<8||height<8||pixels.length!=width*height)return null;
  int[] gray=new int[pixels.length],hist=new int[256];long sum=0;
  for(int i=0;i<pixels.length;i++){int c=pixels[i];int v=(77*((c>>16)&255)+150*((c>>8)&255)+29*(c&255))>>8;gray[i]=v;hist[v]++;sum+=v;}
  long below=0,belowSum=0;double best=0;int threshold=0;
  for(int t=0;t<255;t++){below+=hist[t];belowSum+=(long)t*hist[t];long above=pixels.length-below;if(below==0||above==0)continue;double delta=(double)belowSum/below-(double)(sum-belowSum)/above;double score=(double)below*above*delta*delta;if(score>best){best=score;threshold=t;}}
  if(best==0)return null;
  int[] queue=new int[pixels.length];boolean[] seen=new boolean[pixels.length];int bestCount=0;float[] result=null;long darkSum=0,lightSum=0;int darkN=0,lightN=0;
  for(int i=0;i<gray.length;i++){if(gray[i]<=threshold){darkSum+=gray[i];darkN++;}else{lightSum+=gray[i];lightN++;}}
  if(darkN==0||lightN==0||(double)lightSum/lightN-(double)darkSum/darkN<25)return null;
  for(int start=0;start<gray.length;start++){
   if(seen[start]||gray[start]<=threshold)continue;int head=0,tail=0;queue[tail++]=start;seen[start]=true;
   int tl=-1,tr=-1,br=-1,bl=-1,minSum=Integer.MAX_VALUE,maxSum=Integer.MIN_VALUE,minDiff=Integer.MAX_VALUE,maxDiff=Integer.MIN_VALUE;
   while(head<tail){int at=queue[head++],x=at%width,y=at/width;int s=x+y,d=x-y;if(s<minSum){minSum=s;tl=at;}if(s>maxSum){maxSum=s;br=at;}if(d>maxDiff){maxDiff=d;tr=at;}if(d<minDiff){minDiff=d;bl=at;}
    if(x>0)tail=add(at-1,gray,threshold,seen,queue,tail);if(x+1<width)tail=add(at+1,gray,threshold,seen,queue,tail);if(y>0)tail=add(at-width,gray,threshold,seen,queue,tail);if(y+1<height)tail=add(at+width,gray,threshold,seen,queue,tail);
   }
   if(tail>bestCount){bestCount=tail;result=new float[]{(float)(tl%width)/(width-1),(float)(tl/width)/(height-1),(float)(tr%width)/(width-1),(float)(tr/width)/(height-1),(float)(br%width)/(width-1),(float)(br/width)/(height-1),(float)(bl%width)/(width-1),(float)(bl/width)/(height-1)};}
  }
  if(bestCount<pixels.length/10||bestCount>pixels.length*9/10||result==null)return null;
  float area=0;for(int i=0;i<4;i++){int n=(i+1)%4;area+=result[2*i]*result[2*n+1]-result[2*n]*result[2*i+1];}return area>.15f?result:null;
 }
 private static int add(int i,int[] gray,int threshold,boolean[] seen,int[] queue,int tail){if(!seen[i]&&gray[i]>threshold){seen[i]=true;queue[tail++]=i;}return tail;}
}
