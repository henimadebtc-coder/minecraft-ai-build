import com.henima.amancity.core.*;
import java.io.*;
import java.util.*;

/** Offline preview: generates the home city (and nearby villages) over fake terrain, chunk by chunk,
 *  exactly like the game would, and writes a top-down map plus full voxels for chosen areas.
 *  Usage: java TestRun <outdir> <seed> [area x0 z0 x1 z1]... */
public class TestRun {
    static final int MINY = 40, H = 300 - MINY;
    static final List<String> pal = new ArrayList<>(List.of("minecraft:air"));
    static final Map<String, Short> idx = new HashMap<>(Map.of("minecraft:air", (short) 0));
    static short id(String s) { return idx.computeIfAbsent(s, k -> { pal.add(k); return (short) (pal.size() - 1); }); }
    static double vnoise(long seed, double x, double z) {
        int xi = (int) Math.floor(x), zi = (int) Math.floor(z);
        double fx = x - xi, fz = z - zi;
        fx = fx * fx * (3 - 2 * fx); fz = fz * fz * (3 - 2 * fz);
        double a = rnd(seed, xi, zi), b = rnd(seed, xi + 1, zi), c = rnd(seed, xi, zi + 1), d = rnd(seed, xi + 1, zi + 1);
        return (a * (1 - fx) + b * fx) * (1 - fz) + (c * (1 - fx) + d * fx) * fz;
    }
    static double rnd(long s, int x, int z) { return (Rand.hash(s, x, z) >>> 11) * 0x1.0p-53 * 2 - 1; }
    static long SEED;
    static final Map<String, Integer> NPC = new TreeMap<>();
    static double AMP = 1;
    static int natural(int x, int z) {
        return (int) (72 + AMP * (14 * vnoise(SEED, x / 260.0, z / 260.0) + 6 * vnoise(SEED + 1, x / 70.0, z / 70.0)) + 2 * vnoise(SEED + 2, x / 17.0, z / 17.0));
    }
    static boolean soft(String s) {
        return s.equals("minecraft:air") || s.contains("leaves") || s.contains("_log") || s.contains("water") || s.contains("grass[") || s.equals("minecraft:short_grass") || s.contains("flower") || s.contains("fern");
    }
    static class ChunkOut extends Out {
        final short[] v = new short[16 * 16 * H];
        ChunkOut(int cx, int cz) {
            super(cx * 16, cz * 16, cx * 16 + 15, cz * 16 + 15, MINY, MINY + H);
            for (int x = 0; x < 16; x++) for (int z = 0; z < 16; z++) {
                int h = natural(minX + x, minZ + z);
                for (int y = MINY; y <= Math.max(h, 62); y++)
                    v[i(x, y, z)] = id(y > h ? "minecraft:water" : y == h ? (h < 63 ? "minecraft:sand" : "minecraft:grass_block") : y > h - 4 ? "minecraft:dirt" : "minecraft:stone");
                // a natural tree now and then, to check that clearing works
                if (h >= 63 && Math.floorMod(Rand.hash(SEED, minX + x, minZ + z), 90) == 0 && x > 2 && x < 13 && z > 2 && z < 13) {
                    for (int dx = -2; dx <= 2; dx++) for (int dz = -2; dz <= 2; dz++) for (int dy = 4; dy <= 6; dy++) v[i(x + dx, h + dy, z + dz)] = id("minecraft:oak_leaves");
                    for (int y = h + 1; y <= h + 5; y++) v[i(x, y, z)] = id("minecraft:oak_log[axis=y]");
                }
            }
        }
        int i(int x, int y, int z) { return ((y - MINY) * 16 + z) * 16 + x; }
        protected void put(int x, int y, int z, String s) { v[i(x - minX, y, z - minZ)] = id(s); }
        @Override protected void spawn(int x, int y, int z, String role) { NPC.merge(role, 1, Integer::sum); }
        String get(int x, int y, int z) { return pal.get(v[i(x - minX, y, z - minZ)]); }
        public int ground(int x, int z) {
            for (int y = MINY + H - 1; y > MINY; y--) if (!soft(get(x, y, z))) return y;
            return MINY;
        }
        public void clearAbove(int x, int z, int y, boolean all) {
            for (int yy = y + 1; yy < MINY + H; yy++) {
                String s = get(x, yy, z);
                if (s.equals("minecraft:air")) continue;
                if (all || (soft(s) && !s.contains("water"))) put(x, yy, z, "minecraft:air");
            }
        }
        int top(int x, int z) { for (int y = MINY + H - 1; y > MINY; y--) if (v[i(x, y, z)] != 0) return y; return MINY; }
    }
    public static void main(String[] a) throws Exception {
        String out = a[0];
        SEED = Long.parseLong(a[1]);
        Sampler smp = new Sampler() { public int height(int x, int z) { return natural(x, z); } public int seaLevel() { return 63; } };
        int first = 2;
        City forced = null;
        if (a.length > 2 && a[2].equals("force")) {
            AMP = Double.parseDouble(a[6]);
            int R = Integer.parseInt(a[5]);
            forced = new City(0, 0, R, Math.max(65, natural(0, 0)), Rand.hash(SEED, 9), a[3], City.Layout.valueOf(a[4]), smp);
            first = 7;
        }
        final City fc = forced;
        WorldPlan plan = new WorldPlan(SEED, smp);
        City c = fc != null ? fc : plan.city(0, 0).orElseThrow(() -> new RuntimeException("no home city for this seed"));
        int ext = c.extent() + City.BLEND + 40, ccx = c.cx, ccz = c.cz;
        if (a.length > 2 && a[2].equals("at")) { ccx = Integer.parseInt(a[3]); ccz = Integer.parseInt(a[4]); ext = Integer.parseInt(a[5]); first = 6; }
        if (a.length > 2 && a[2].equals("site")) { Site t = plan.site(0, 0).orElseThrow(() -> new RuntimeException("no site")); System.out.println("site " + t.x0 + "," + t.z0 + " .. " + t.x1 + "," + t.z1 + " G=" + t.G + " front " + t.front + " gate " + t.gateX + "," + t.gateZ); ccx = (t.x0 + t.x1) / 2; ccz = (t.z0 + t.z1) / 2; ext = 300; first = 3; }
        int x0 = ccx - ext, z0 = ccz - ext, x1 = ccx + ext, z1 = ccz + ext;
        System.out.println("city " + c.cx + "," + c.cz + " R=" + c.R + " G=" + c.G + " " + c.label() + " " + c.features());
        for (int[] lm : c.landmarks()) System.out.println("landmark " + lm[4] + " " + lm[0] + "," + lm[1] + " .. " + lm[2] + "," + lm[3]);
        for (int[] v : plan.nearby(c.cx, c.cz, false, 6)) System.out.println("village " + v[0] + "," + v[1] + " R=" + v[2]);
        List<int[]> areas = new ArrayList<>();
        for (int k = first; k + 3 < a.length; k += 4) areas.add(new int[]{Integer.parseInt(a[k]), Integer.parseInt(a[k + 1]), Integer.parseInt(a[k + 2]), Integer.parseInt(a[k + 3])});
        int W = x1 - x0 + 1, L = z1 - z0 + 1;
        // whole volume for vox.c: header, then for every column (z, x) its blocks from the bottom up
        java.nio.channels.FileChannel fch = new RandomAccessFile(out + "/volume.bin", "rw").getChannel();
        fch.truncate(0);
        java.nio.ByteBuffer vb = fch.map(java.nio.channels.FileChannel.MapMode.READ_WRITE, 0, 24L + 2L * W * L * H).order(java.nio.ByteOrder.LITTLE_ENDIAN);
        for (int v : new int[]{x0, MINY, z0, W, H, L}) vb.putInt(v);
        short[] topId = new short[W * L], topY = new short[W * L];
        Map<Integer, DataOutputStream> vox = new HashMap<>();
        for (int k = 0; k < areas.size(); k++) vox.put(k, new DataOutputStream(new BufferedOutputStream(new FileOutputStream(out + "/area" + k + ".bin"))));
        long t0 = System.currentTimeMillis();
        int n = 0;
        for (int cx = Math.floorDiv(x0, 16); cx <= Math.floorDiv(x1, 16); cx++)
            for (int cz = Math.floorDiv(z0, 16); cz <= Math.floorDiv(z1, 16); cz++) {
                ChunkOut o = new ChunkOut(cx, cz);
                if (fc != null) { if (fc.covers(o.minX, o.minZ, o.maxX, o.maxZ)) fc.generate(o); } else plan.generate(o);
                n++;
                for (int x = o.minX; x <= o.maxX; x++) for (int z = o.minZ; z <= o.maxZ; z++) {
                    if (x < x0 || x > x1 || z < z0 || z > z1) continue;
                    int ty = o.top(x - o.minX, z - o.minZ);
                    int vo = 24 + 2 * (((z - z0) * W + (x - x0)) * H);
                    for (int y = MINY; y <= ty; y++) vb.putShort(vo + 2 * (y - MINY), o.v[o.i(x - o.minX, y, z - o.minZ)]);
                    topY[(z - z0) * W + (x - x0)] = (short) ty;
                    topId[(z - z0) * W + (x - x0)] = o.v[o.i(x - o.minX, ty, z - o.minZ)];
                }
                for (int k = 0; k < areas.size(); k++) {
                    int[] ar = areas.get(k);
                    if (!o.touches(ar[0], ar[1], ar[2], ar[3])) continue;
                    DataOutputStream d = vox.get(k);
                    for (int x = Math.max(ar[0], o.minX); x <= Math.min(ar[2], o.maxX); x++)
                        for (int z = Math.max(ar[1], o.minZ); z <= Math.min(ar[3], o.maxZ); z++)
                            for (int y = MINY; y < MINY + H; y++) {
                                short s = o.v[o.i(x - o.minX, y, z - o.minZ)];
                                if (s != 0) { d.writeInt(x); d.writeShort(y); d.writeInt(z); d.writeShort(s); }
                            }
                }
            }
        for (DataOutputStream d : vox.values()) d.close();
        System.out.println("npcs " + NPC);
        System.out.println("chunks " + n + " in " + (System.currentTimeMillis() - t0) + " ms");
        try (DataOutputStream d = new DataOutputStream(new BufferedOutputStream(new FileOutputStream(out + "/top.bin")))) {
            d.writeInt(x0); d.writeInt(z0); d.writeInt(W); d.writeInt(L);
            for (int i = 0; i < W * L; i++) { d.writeShort(topY[i]); d.writeShort(topId[i]); }
        }
        try (PrintWriter p = new PrintWriter(out + "/palette.txt", "UTF-8")) { for (String s : pal) p.println(s); }
        try (PrintWriter p = new PrintWriter(out + "/city.txt", "UTF-8")) { p.println(c.cx + " " + c.cz + " " + c.R + " " + c.G + " " + c.label()); }
    }
}
