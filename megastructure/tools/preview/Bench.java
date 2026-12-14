import com.henima.megastructure.gen.*;
/** java Bench seed chunkX0 chunkZ0 size step */
public class Bench { public static void main(String[] a){ Planet p=new Planet(Long.parseLong(a[0])); int x0=Integer.parseInt(a[1]), z0=Integer.parseInt(a[2]), n=Integer.parseInt(a[3]), st=Integer.parseInt(a[4]); long[] cnt={0};
 for(int w=0;w<2;w++){ long t=System.nanoTime(); int k=0; long worst=0; String wc=""; cnt[0]=0;
  for(int cx=x0;cx<x0+n;cx+=st)for(int cz=z0;cz<z0+n;cz+=st){ long t1=System.nanoTime(); p.fillChunk(cx,cz,-64,2031,(x,y,z,c)->cnt[0]++); long d=System.nanoTime()-t1; if(d>worst){worst=d;wc=cx+","+cz;} k++;}
  System.out.printf("avg %.2f ms/chunk, worst %.1f ms at %s, blocks/chunk %d%n",(System.nanoTime()-t)/1e6/k,worst/1e6,wc,cnt[0]/k); }}}
