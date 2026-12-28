import com.henima.amancity.core.*;
import java.io.*;
import java.nio.*;
import java.nio.channels.FileChannel;
import java.util.*;
import java.util.concurrent.*;
import java.util.stream.*;

/** Preview and timing of the megacity.
 *  java MegaRun time <seed> <chunkX> <chunkZ> <n>                      n x n chunks from there: ms per chunk, blocks, lamps, people
 *  java MegaRun view <dir> <seed> x0 z0 x1 z1 y0 y1 step               volume for vox.c, one voxel per step^3 blocks
 *  java MegaRun seam <seed> <chunkX> <chunkZ> <n>                      drawn whole and chunk by chunk, must be equal */
public class MegaRun {
    static class Col extends Out {
        final String[][] v; int people, lamps, chests; long puts; final int H = Mega.MAX_Y - Mega.MIN_Y;
        Col(int cx, int cz, int n) { super(cx * 16, cz * 16, cx * 16 + n * 16 - 1, cz * 16 + n * 16 - 1, Mega.MIN_Y, Mega.MAX_Y); v = new String[n * 16 * n * 16][H]; }
        int i(int x, int z) { return (z - minZ) * (maxX - minX + 1) + x - minX; }
        protected void put(int x, int y, int z, String s) { v[i(x, z)][y - minY] = s; puts++; }
        public int ground(int x, int z) { return Mega.G; }
        public void clearAbove(int x, int z, int y, boolean all) {}
        @Override protected void spawn(int x, int y, int z, String role) { people++; }
        @Override protected void loot(int x, int y, int z, String t) { chests++; }
    }
    static boolean air(String s) { return s == null || s.equals("minecraft:air"); }
    public static void main(String[] a) throws Exception {
        if (a[0].equals("time")) {
            Mega m = new Mega(Long.parseLong(a[1])); int cx = Integer.parseInt(a[2]), cz = Integer.parseInt(a[3]), n = Integer.parseInt(a[4]); long worst = 0, sum = 0, solid = 0, lamps = 0, people = 0, chests = 0, puts = 0; String wh = "";
            for (int w = 0; w < 6; w++) m.generate(new Col(cx + w, cz, 1));
            for (int i = 0; i < n; i++) for (int j = 0; j < n; j++) { Col c = new Col(cx + i, cz + j, 1); long t = System.nanoTime(); m.generate(c); t = System.nanoTime() - t; sum += t; if (t > worst) { worst = t; wh = (cx + i) + "," + (cz + j); } people += c.people; chests += c.chests; puts += c.puts; for (String[] q : c.v) for (String s : q) if (!air(s)) { solid++; if (s.contains("lantern") || s.contains("froglight") || s.contains("shroomlight") || s.contains("lava") || s.contains("magma")) lamps++; } }
            System.out.printf("%d chunks: %.1f ms average, worst %.1f ms at %s; per chunk %d blocks (%d puts), %d lamps, %.1f people, %.2f chests%n", n * n, sum / 1e6 / n / n, worst / 1e6, wh, solid / n / n, puts / n / n, lamps / n / n, people / (double) n / n, chests / (double) n / n); return;
        }
        if (a[0].equals("seam")) {
            Mega m = new Mega(Long.parseLong(a[1])); int cx = Integer.parseInt(a[2]), cz = Integer.parseInt(a[3]), n = Integer.parseInt(a[4]), bad = 0; Col w = new Col(cx, cz, n); m.generate(w); Map<String, Integer> what = new TreeMap<>();
            for (int i = 0; i < n; i++) for (int j = 0; j < n; j++) { Col c = new Col(cx + i, cz + j, 1); m.generate(c); for (int x = c.minX; x <= c.maxX; x++) for (int z = c.minZ; z <= c.maxZ; z++) { String[] p = c.v[c.i(x, z)], q = w.v[w.i(x, z)]; for (int y = 0; y < p.length; y++) if (!(air(p[y]) && air(q[y])) && !Objects.equals(p[y], q[y])) { bad++; if (bad <= 6) System.out.println("  at " + x + "," + (y + Mega.MIN_Y) + "," + z + ": chunk " + p[y] + " / whole " + q[y]); what.merge(Mega.stratum(y + Mega.MIN_Y), 1, Integer::sum); } } }
            System.out.println("seam " + cx + "," + cz + " " + n + ": " + (bad == 0 ? "ok" : bad + " different " + what)); return;
        }
        Mega m = new Mega(Long.parseLong(a[2])); int x0 = Integer.parseInt(a[3]), z0 = Integer.parseInt(a[4]), x1 = Integer.parseInt(a[5]), z1 = Integer.parseInt(a[6]), y0 = Integer.parseInt(a[7]), y1 = Integer.parseInt(a[8]), st = Integer.parseInt(a[9]);
        int W = (x1 - x0 + 1) / st, L = (z1 - z0 + 1) / st, H = (y1 - y0) / st; Map<String, Short> idx = new ConcurrentHashMap<>(); List<String> pal = Collections.synchronizedList(new ArrayList<>(List.of("minecraft:air"))); idx.put("minecraft:air", (short) 0);
        FileChannel ch = new RandomAccessFile(a[1] + "/volume.bin", "rw").getChannel(); ch.truncate(0); ByteBuffer hd = ch.map(FileChannel.MapMode.READ_WRITE, 0, 24).order(ByteOrder.LITTLE_ENDIAN); for (int k : new int[]{0, 0, 0, W, H, L}) hd.putInt(k);
        ByteBuffer[] rows = new ByteBuffer[L]; for (int k = 0; k < L; k++) rows[k] = ch.map(FileChannel.MapMode.READ_WRITE, 24L + 2L * k * W * H, 2L * W * H).order(ByteOrder.LITTLE_ENDIAN);
        List<int[]> cs = new ArrayList<>(); for (int cx = x0 >> 4; cx <= x1 >> 4; cx++) for (int cz = z0 >> 4; cz <= z1 >> 4; cz++) cs.add(new int[]{cx, cz});
        ForkJoinPool pool = new ForkJoinPool(2); pool.submit(() -> cs.parallelStream().forEach(q -> {
            Col c = new Col(q[0], q[1], 1); m.generate(c);
            for (int x = c.minX; x <= c.maxX; x++) for (int z = c.minZ; z <= c.maxZ; z++) { int u = Math.floorDiv(x - x0, st), w = Math.floorDiv(z - z0, st); if (u < 0 || w < 0 || u >= W || w >= L) continue; if (st > 2 && (Math.floorMod(x - x0, st) % 2 != 0 || Math.floorMod(z - z0, st) % 2 != 0)) continue; String[] col = c.v[c.i(x, z)];
                for (int y = y0; y < y0 + H * st; y++) { String s = col[y - Mega.MIN_Y]; if (air(s)) continue; Short id = idx.get(s); if (id == null) synchronized (idx) { id = idx.get(s); if (id == null) { pal.add(s); id = (short) (pal.size() - 1); idx.put(s, id); } } rows[w].putShort(2 * (u * H + (y - y0) / st), id); } }
        })).get();
        try (PrintWriter p = new PrintWriter(a[1] + "/palette.txt", "UTF-8")) { for (String s : pal) p.println(s); } System.out.println(W + " x " + H + " x " + L);
    }
}
