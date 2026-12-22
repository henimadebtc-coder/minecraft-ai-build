import com.henima.amancity.core.*;
import java.io.*;
import java.nio.*;
import java.nio.channels.FileChannel;
import java.util.*;

/** Lines up buildings on a lawn and writes volume.bin + palette.txt for vox.c.
 *  Usage: java Show <outdir> <columns> <seed> <name>... */
public class Show {
    public static void main(String[] a) throws Exception {
        int cols = Integer.parseInt(a[1]); long seed = Long.parseLong(a[2]);
        List<String> names = Arrays.asList(a).subList(3, a.length);
        int cw = 0, cd = 0;
        for (String n : names) { cw = Math.max(cw, Registry.SIZE.get(n)[0] + 10); cd = Math.max(cd, Registry.SIZE.get(n)[1] + 10); }
        int rows = (names.size() + cols - 1) / cols, W = cw * cols + 20, L = cd * rows + 20, H = 230, Y0 = 50;
        short[] v = new short[W * L * H];
        List<String> pal = new ArrayList<>(List.of("minecraft:air")); Map<String, Short> idx = new HashMap<>(Map.of("minecraft:air", (short) 0));
        Out o = new Out(0, 0, W - 1, L - 1, Y0, Y0 + H) {
            protected void put(int x, int y, int z, String s) { v[(z * W + x) * H + y - Y0] = idx.computeIfAbsent(s, k -> { pal.add(k); return (short) (pal.size() - 1); }); }
            public int ground(int x, int z) { return 64; }
            public void clearAbove(int x, int z, int y, boolean all) {}
        };
        o.box(0, 60, 0, W - 1, 63, L - 1, "minecraft:dirt"); o.box(0, 64, 0, W - 1, 64, L - 1, "minecraft:grass_block");
        for (int i = 0; i < names.size(); i++) {
            int[] s = Registry.SIZE.get(names.get(i)); int x = 10 + (i % cols) * cw, z = 10 + (i / cols) * cd;
            Registry.draw(names.get(i), o, new Lot(x, z, x + s[0] - 1, z + s[1] - 1, 64, Dir.S), new Rand(seed + i * 31L));
        }
        try (FileChannel c = new RandomAccessFile(a[0] + "/volume.bin", "rw").getChannel()) {
            c.truncate(0);
            ByteBuffer b = c.map(FileChannel.MapMode.READ_WRITE, 0, 24L + 2L * v.length).order(ByteOrder.LITTLE_ENDIAN);
            for (int k : new int[]{0, Y0, 0, W, H, L}) b.putInt(k);
            b.asShortBuffer().put(v);
        }
        try (PrintWriter p = new PrintWriter(a[0] + "/palette.txt", "UTF-8")) { for (String s : pal) p.println(s); }
        System.out.println(W + " x " + L);
    }
}
