import com.henima.megastructure.gen.*;
public class Sites { public static void main(String[] a){ Planet p=new Planet(Long.parseLong(a[0])); for(int x=-3;x<=3;x++)for(int z=-3;z<=3;z++){double[] c=p.centre(x,z); if(c!=null) System.out.printf("%d,%d  %.0f %.0f  ground=%d  %s%n",x,z,c[0],c[1],p.surface((int)c[0],(int)c[1]),p.describe(x,z));}}}
