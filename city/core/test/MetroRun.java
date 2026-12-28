import com.henima.amancity.core.*;
import java.io.*;
import java.nio.file.*;
import java.util.*;

/** The metropolis on real terrain (files heights-<seed>.bin from the branch amancity-heights, unzipped to /tmp/ht/<seed>.bin).
 *  plan <seed> <out.ppm>            the whole plan as a picture
 *  spots <seed>                     where the big places are, relative to the centre
 *  time <seed> <chunk> <chunk> <n> [step]   n x n chunks (from the centre)
 *  seam <seed> <chunk> <chunk> <n>  drawn whole and chunk by chunk
 *  view <seed> <dir> x0 z0 x1 z1 y0 y1 step   volume for vox.c, relative to the centre; also for Walk (step 1) */
public class MetroRun {
    static short[] H; static final int N = 1280;
    static void load(int s) throws IOException { byte[] b = Files.readAllBytes(Path.of("/tmp/ht/" + s + ".bin")); H = new short[N * N]; java.nio.ByteBuffer.wrap(b).asShortBuffer().get(H); }
    static int h(int x, int z) { double u = x / 16.0 + N / 2.0, v = z / 16.0 + N / 2.0; int i = Math.max(0, Math.min(N - 2, (int) Math.floor(u))), j = Math.max(0, Math.min(N - 2, (int) Math.floor(v))); u = Math.max(0, Math.min(1, u - i)); v = Math.max(0, Math.min(1, v - j)); return (int) Math.floor((H[j * N + i] * (1 - u) + H[j * N + i + 1] * u) * (1 - v) + (H[(j + 1) * N + i] * (1 - u) + H[(j + 1) * N + i + 1] * u) * v); }
    static final Sampler S = new Sampler() { public int height(int x, int z) { return h(x, z); } public int seaLevel() { return 63; } };
    static Metropolis make(int seed) throws IOException { load(seed); long t = System.nanoTime(); int[] p = Metropolis.find(S, seed, 0, 0, 5000, 6400); long t1 = System.nanoTime(); Metropolis m = new Metropolis(p[0], p[1], seed, S, -64); System.out.println("seed " + seed + ": centre " + p[0] + "," + p[1] + " score " + p[2] + ", G=" + m.G + ", found in " + (t1 - t) / 1000000 + " ms, planned in " + (System.nanoTime() - t1) / 1000000 + " ms"); return m; }
    static final String AIR = "minecraft:air"; static final int LO = -64, HI = 320; static final Map<String, Integer> NPC = new TreeMap<>();
    static class Col extends Out {
        final String[][] v; int people, chests; long puts;
        Col(int cx, int cz, int n) { super(cx * 16, cz * 16, cx * 16 + n * 16 - 1, cz * 16 + n * 16 - 1, LO, HI); v = new String[n * 16 * n * 16][HI - LO];
            for (int x = minX; x <= maxX; x++) for (int z = minZ; z <= maxZ; z++) { String[] q = v[i(x, z)]; int g = h(x, z) + (int) Math.floorMod(Rand.hash(x >> 1, z >> 1), 2); for (int y = LO; y <= Math.max(g, 62); y++) q[y - LO] = y > g ? "minecraft:water" : y == g ? g < 62 ? "minecraft:sand" : "minecraft:grass_block" : y > g - 4 ? "minecraft:dirt" : "minecraft:stone"; if (g > 63 && Math.floorMod(Rand.hash(x, z, 4), 70) == 0) { for (int y = g + 1; y < g + 6; y++) q[y - LO] = "minecraft:oak_log[axis=y]"; q[g + 6 - LO] = "minecraft:oak_leaves[persistent=true]"; } } }
        int i(int x, int z) { return (z - minZ) * (maxX - minX + 1) + x - minX; }
        protected void put(int x, int y, int z, String s) { v[i(x, z)][y - minY] = s; puts++; }
        static boolean soft(String s) { return s == null || s.equals(AIR) || s.contains("leaves") || s.contains("_log") || s.contains("water") || s.contains("grass") && !s.contains("block"); }
        public int ground(int x, int z) { String[] q = v[i(x, z)]; for (int y = HI - 1; y > LO; y--) if (!soft(q[y - LO])) return y; return LO; }
        public void clearAbove(int x, int z, int y, boolean all) { String[] q = v[i(x, z)]; for (int k = y + 1; k < HI; k++) { String s = q[k - LO]; if (s != null && (all || soft(s) && !s.contains("water"))) q[k - LO] = null; } }
        @Override protected void spawn(int x, int y, int z, String role) { people++; synchronized (NPC) { NPC.merge(role, 1, Integer::sum); } }
        @Override protected void loot(int x, int y, int z, String t) { chests++; }
    }
    static boolean air(String s) { return s == null || s.equals(AIR); }
    static void more(String[] a, Metropolis m) throws Exception {
        if (a[0].equals("spots")) { for (Metropolis.Spot s : m.spots) System.out.println(s.name() + " " + (s.x() - m.cx) + "," + (s.z() - m.cz)); return; }
        int kx = m.cx >> 4, kz = m.cz >> 4;
        if (a[0].equals("time")) {
            int cx = kx + Integer.parseInt(a[2]), cz = kz + Integer.parseInt(a[3]), n = Integer.parseInt(a[4]), st = a.length > 5 ? Integer.parseInt(a[5]) : 1; long sum = 0, worst = 0, puts = 0, people = 0, chests = 0; String wh = ""; for (int w = 0; w < 30; w++) m.generate(new Col(cx + w, cz, 1));
            for (int i = 0; i < n; i++) for (int j = 0; j < n; j++) { Col c = new Col(cx + i * st, cz + j * st, 1); long t = System.nanoTime(); m.generate(c); t = System.nanoTime() - t; sum += t; if (t > worst) { worst = t; wh = (i * st + cx - kx) + "," + (j * st + cz - kz); } puts += c.puts; people += c.people; chests += c.chests; }
            System.out.printf("%d chunks: %.1f ms average, worst %.1f at %s; %d puts, %.2f people, %.2f chests per chunk%n%s%n", n * n, sum / 1e6 / n / n, worst / 1e6, wh, puts / n / n, people / (double) n / n, chests / (double) n / n, NPC); return;
        }
        if (a[0].equals("seam")) {
            int cx = kx + Integer.parseInt(a[2]), cz = kz + Integer.parseInt(a[3]), n = Integer.parseInt(a[4]), bad = 0; Col w = new Col(cx, cz, n); m.generate(w);
            for (int i = 0; i < n; i++) for (int j = 0; j < n; j++) { Col c = new Col(cx + i, cz + j, 1); m.generate(c); for (int x = c.minX; x <= c.maxX; x++) for (int z = c.minZ; z <= c.maxZ; z++) { String[] p = c.v[c.i(x, z)], q = w.v[w.i(x, z)]; for (int y = 0; y < p.length; y++) if (!(air(p[y]) && air(q[y])) && !Objects.equals(p[y], q[y])) { if (bad++ < 6) { int k = m.column(x, z); System.out.println("  at " + (x - m.cx) + "," + (y + LO) + "," + (z - m.cz) + " " + (k >= 0 ? MetroPeek.kind(m, k) : "" + k) + ": chunk " + p[y] + " / whole " + q[y]); } } } }
            System.out.println("seam " + a[2] + "," + a[3] + " " + n + ": " + (bad == 0 ? "ok" : bad + " different")); return;
        }
        int x0 = m.cx + Integer.parseInt(a[3]), z0 = m.cz + Integer.parseInt(a[4]), x1 = m.cx + Integer.parseInt(a[5]), z1 = m.cz + Integer.parseInt(a[6]), y0 = Integer.parseInt(a[7]), y1 = Integer.parseInt(a[8]), st = Integer.parseInt(a[9]), W = (x1 - x0 + 1) / st, L = (z1 - z0 + 1) / st, Y = (y1 - y0) / st;
        Map<String, Short> idx = new java.util.concurrent.ConcurrentHashMap<>(); List<String> pal = Collections.synchronizedList(new ArrayList<>(List.of(AIR))); idx.put(AIR, (short) 0); new File(a[2]).mkdirs();
        java.nio.channels.FileChannel ch = new RandomAccessFile(a[2] + "/volume.bin", "rw").getChannel(); ch.truncate(0); java.nio.channels.FileChannel.MapMode rw = java.nio.channels.FileChannel.MapMode.READ_WRITE; java.nio.ByteOrder le = java.nio.ByteOrder.LITTLE_ENDIAN; java.nio.ByteBuffer hd = ch.map(rw, 0, 24).order(le); for (int k : new int[]{0, 0, 0, W, Y, L}) hd.putInt(k); java.nio.ByteBuffer[] rows = new java.nio.ByteBuffer[L]; for (int k = 0; k < L; k++) rows[k] = ch.map(rw, 24L + 2L * k * W * Y, 2L * W * Y).order(le);
        List<int[]> cs = new ArrayList<>(); for (int cx = x0 >> 4; cx <= x1 >> 4; cx++) for (int cz = z0 >> 4; cz <= z1 >> 4; cz++) cs.add(new int[]{cx, cz});
        cs.parallelStream().forEach(q -> { Col c = new Col(q[0], q[1], 1); m.generate(c); for (int x = c.minX; x <= c.maxX; x++) for (int z = c.minZ; z <= c.maxZ; z++) { int u = Math.floorDiv(x - x0, st), w = Math.floorDiv(z - z0, st); if (u < 0 || w < 0 || u >= W || w >= L) continue; if (st > 2 && (Math.floorMod(x - x0, st) % 2 != 0 || Math.floorMod(z - z0, st) % 2 != 0)) continue; String[] col = c.v[c.i(x, z)]; for (int y = y0; y < y0 + Y * st; y++) { String s = col[y - LO]; if (air(s)) continue; Short id = idx.get(s); if (id == null) synchronized (idx) { id = idx.get(s); if (id == null) { pal.add(s); id = (short) (pal.size() - 1); idx.put(s, id); } } rows[w].putShort(2 * (u * Y + (y - y0) / st), id); } } });
        try (PrintWriter p = new PrintWriter(a[2] + "/palette.txt", "UTF-8")) { for (String s : pal) p.println(s); } System.out.println(W + " x " + Y + " x " + L);
    }
    public static void main(String[] a) throws Exception {
        int seed = Integer.parseInt(a[1]); Metropolis m = make(seed);
        switch (a[0]) { case "plan": MetroPeek.plan(m, a[2]); break; default: more(a, m); }
    }
}
