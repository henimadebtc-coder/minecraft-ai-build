import java.io.*; import java.nio.*; import java.nio.channels.*; import java.nio.file.*; import java.util.*;
/** java Dump dir x z y0 y1 r : horizontal slices around a point */
public class Dump { public static void main(String[] a) throws Exception {
  List<String> pal = Files.readAllLines(Paths.get(a[0], "palette.txt")); FileChannel c = FileChannel.open(Paths.get(a[0], "volume.bin")); ByteBuffer b = c.map(FileChannel.MapMode.READ_ONLY, 0, c.size()).order(ByteOrder.LITTLE_ENDIAN);
  int X0=b.getInt(),Y0=b.getInt(),Z0=b.getInt(),W=b.getInt(),H=b.getInt(),L=b.getInt(); ShortBuffer v=b.slice().order(ByteOrder.LITTLE_ENDIAN).asShortBuffer();
  int x=Integer.parseInt(a[1]),z=Integer.parseInt(a[2]),r=Integer.parseInt(a[5]); Map<String,Character> k=new LinkedHashMap<>(); String cs="ABCDEFGHIJKLMNOPQRSTUVWXYZabcdefghijklmnopqrstuvwxyz0123456789";
  for(int y=Integer.parseInt(a[3]);y<=Integer.parseInt(a[4]);y++){ System.out.println("y="+y); for(int zz=z-r;zz<=z+r;zz++){ StringBuilder s=new StringBuilder(); for(int xx=x-r;xx<=x+r;xx++){ int i=v.get(((zz-Z0)*W+(xx-X0))*H+(y-Y0))&0xffff; String n=pal.get(i); n=n.split("\\|")[0].replace("minecraft:","").replace("yuushya:","y:"); s.append(i==0||n.equals("air")?'.':n.equals("amancity:elevator")?'^':k.computeIfAbsent(n,q->cs.charAt(k.size()%cs.length()))); } System.out.println(s);} }
  k.forEach((n,ch)->System.out.println(ch+" "+n)); } }
