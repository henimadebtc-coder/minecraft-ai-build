import com.henima.megastructure.gen.*;
public class Big { public static void main(String[] a){ Planet p=new Planet(Long.parseLong(a[0])); int n=a.length>1?Integer.parseInt(a[1]):2;
 for(int x=-n;x<=n;x++)for(int z=-n;z<=n;z++) for (Colossi.Colossus c: p.colossi(x,z)) System.out.printf("%d,%d %s pal=%d centre=%.0f,%.0f rot=%.0f ground=%d front=%.0f bounds u[%.0f,%.0f] v[%.0f,%.0f] y[%d,%d]%n",x,z,c.kind,c.pal,c.xf.ox,c.xf.oz,Math.toDegrees(c.xf.a),c.g,c.front,c.uMin,c.uMax,c.vMin,c.vMax,c.yMin,c.yMax);}}
