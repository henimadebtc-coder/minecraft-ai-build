import com.henima.megastructure.gen.*;
import java.awt.image.BufferedImage;
import java.io.File;
import javax.imageio.ImageIO;
/** Vertical slice: java Slice seed x z0 z1 y0 y1 scale out.png  (plane x = const) ; if x starts with 'z' slices plane z = const over x range */
public class Slice { public static void main(String[] a) throws Exception { Planet p=new Planet(Long.parseLong(a[0]));
 boolean alongX = a[1].startsWith("z"); int c=Integer.parseInt(a[1].replace("z","")); int s0=Integer.parseInt(a[2]), s1=Integer.parseInt(a[3]), y0=Integer.parseInt(a[4]), y1=Integer.parseInt(a[5]), k=Integer.parseInt(a[6]);
 int W=(s1-s0)*k, H=(y1-y0)*k; BufferedImage img=new BufferedImage(W,H,BufferedImage.TYPE_INT_RGB);
 for (int s=s0;s<s1;s++){ int x= alongX? s : c, z = alongX? c : s; java.util.List<Shape> sh=p.shapesIn(x,z,x,z); int h=p.surface(x,z);
  for(int y=y0;y<y1;y++){ int code = y<=h? Planet.T_DIRT : (y<=Planet.SEA? Planet.T_WATER:0);
   for(Shape q:sh){ if (q.erodeOnly && code<16) continue; int r=q.eval(x,y,z); if(r==0)continue; if(q.erodeOnly){code=0;continue;} code = r==Shape.CARVE?0: r>=16?r: q.pal*16+r; }
   int col = code==0?0xE8EEF0: Preview.color(code); if ((code&15)==Shape.LIGHT && code>16) col=0xFFD040; if ((code&15)==Shape.FLOOR&&code>16) col=0x7070A0; if ((code&15)>=12&&code>16) col=0xA0522D;
   for(int i=0;i<k;i++)for(int j=0;j<k;j++) img.setRGB((s-s0)*k+i,(y1-1-y)*k+j,col);}}
 ImageIO.write(img,"png",new File(a[7])); }}
