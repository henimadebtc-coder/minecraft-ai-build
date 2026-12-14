import com.henima.megastructure.gen.*;
public class Bench { public static void main(String[] a){ Planet p=new Planet(777); long[] cnt={0};
 for(int w=0;w<2;w++){ long t=System.nanoTime(); int n=0; long worst=0; String wc="";
  for(int cx=-40;cx<40;cx+=2)for(int cz=-40;cz<40;cz+=2){ long t1=System.nanoTime(); p.fillChunk(cx,cz,-64,2031,(x,y,z,c)->cnt[0]++); long d=System.nanoTime()-t1; if(d>worst){worst=d;wc=cx+","+cz;} n++;}
  System.out.printf("avg %.2f ms/chunk, worst %.1f ms at %s, blocks/chunk %d%n",(System.nanoTime()-t)/1e6/n,worst/1e6,wc,cnt[0]/n/(w+1)); }}}
