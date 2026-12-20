import com.henima.megastructure.gen.*;
public class Shafts { public static void main(String[] a) throws Exception { Planet p=new Planet(Long.parseLong(a[0])); var c=p.colossi(0,0)[0]; System.out.println(c.kind+" g="+c.g+" xf="+c.xf.ox+","+c.xf.oz);
 if (c instanceof Colossi.Dam d) { var f=Colossi.Dam.class.getDeclaredField("sx"); f.setAccessible(true); int[] sx=(int[])f.get(d); var g=Colossi.Dam.class.getDeclaredField("sz"); g.setAccessible(true); int[] sz=(int[])g.get(d); for(int i=0;i<sx.length;i++) System.out.print(sx[i]+","+sz[i]+"  "); System.out.println(); } }}
