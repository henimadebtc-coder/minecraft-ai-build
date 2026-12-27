import com.henima.amancity.core.*;
import java.io.*; import java.nio.*; import java.nio.channels.FileChannel; import java.util.*;
/** Like Show, but removes everything above a height, to look into the rooms. Usage: java Cut <outdir> <name> <seed> <cut height above ground> */
public class Cut {
    public static void main(String[] a) throws Exception {
        Audit.run(a[1], Long.parseLong(a[2]), false); int c = 100 - Audit.Y0 + Integer.parseInt(a[3]);
        for (int i = 0; i < Audit.W * Audit.L; i++) for (int y = c; y < Audit.H; y++) Audit.v[i * Audit.H + y] = 0;
        try (FileChannel f = new RandomAccessFile(a[0] + "/volume.bin", "rw").getChannel()) { f.truncate(0); ByteBuffer b = f.map(FileChannel.MapMode.READ_WRITE, 0, 24L + 2L * Audit.v.length).order(ByteOrder.LITTLE_ENDIAN); for (int k : new int[]{0, Audit.Y0, 0, Audit.W, Audit.H, Audit.L}) b.putInt(k); b.asShortBuffer().put(Audit.v); }
        try (PrintWriter p = new PrintWriter(a[0] + "/palette.txt", "UTF-8")) { for (String s : Audit.pal) p.println(s); }
    }
}
