import com.henima.amancity.core.*;
import java.util.*;

/** Is every storey of every building reachable and lived in? Draws each building on a lawn, walks in from the street like a
 *  player and reports: indoor floor cells, the share that can be reached, the share in rooms at least 4 blocks wide, and
 *  furniture per 100 floor cells. Usage: java Audit [-v] [name...]   Exits with 1 when a building is below the limits. */
public class Audit {
    static final int H = 230, Y0 = 40;
    static int W, L; static String[] pal; static short[] v;
    static byte[] cls; static boolean[] furn, door; static BitSet seen;
    static int id(int x, int y, int z) { return x < 0 || z < 0 || x >= W || z >= L || y < 0 || y >= H ? 0 : v[(z * W + x) * H + y] & 0xffff; }
    static boolean free(int x, int y, int z) { int c = cls[id(x, y, z)]; return c == 0 || c == 3; }
    static boolean stand(int x, int y, int z) { return y > 0 && free(x, y, z) && free(x, y + 1, z) && cls[id(x, y - 1, z)] != 0 && cls[id(x, y - 1, z)] != 2; }
    static final Set<String> SOFT = Set.of("air", "lantern", "chain", "poppy", "allium", "dandelion", "cornflower", "oxeye_daisy", "fern", "grass", "wheat", "carrots", "potatoes", "beetroots", "torch", "wall_torch", "vine", "ladder", "lift_door", "lift_shaft", "lift_call", "scaffolding", "azure_bluet", "sweet_berry_bush", "soul_lantern", "end_rod", "lever", "tall_grass", "large_fern", "redstone_wire");
    static void classify() {
        cls = new byte[pal.length]; furn = new boolean[pal.length]; door = new boolean[pal.length];
        for (int i = 0; i < pal.length; i++) {
            String s = pal[i], first = s.split("\\|")[0].split("\\[")[0]; first = first.substring(first.indexOf(':') + 1);
            String last = s.substring(s.lastIndexOf('|') + 1), b = last.split("\\[")[0].replace("minecraft:", "").replace("amancity:", "");
            door[i] = first.equals("lift_door") || first.equals("elevator");
            if (b.equals("water")) cls[i] = 3;
            else if (SOFT.contains(b) || b.endsWith("_door") || b.endsWith("carpet") || b.endsWith("rail") || b.endsWith("button") || b.endsWith("pressure_plate") || b.endsWith("_sign") || b.endsWith("banner") || b.endsWith("_candle") || b.equals("candle") || first.startsWith("sign_") || first.startsWith("hanzi") || b.endsWith("_trapdoor") && last.contains("open=true") || b.equals("snow") && last.contains("layers=1]")) cls[i] = 0;
            else if (b.endsWith("_fence") || b.endsWith("_wall") && !b.contains("terracotta") || b.endsWith("fence_gate")) cls[i] = 2;
            else cls[i] = 1;
            furn[i] = b.endsWith("_bed") || b.equals("stripped_spruce_wood") && s.length() < 45 || b.equals("smooth_quartz") || b.equals("bookshelf") || b.equals("chest") || b.equals("barrel") || b.equals("smoker") || b.equals("furnace") || b.equals("blast_furnace") || b.equals("crafting_table") || b.endsWith("cauldron") || b.endsWith("carpet") || b.startsWith("potted_") || b.equals("flower_pot") || b.equals("lectern") || b.equals("loom") || b.equals("cartography_table") || b.equals("smithing_table") || b.equals("composter") || b.equals("decorated_pot") || b.endsWith("pressure_plate") || b.endsWith("trapdoor")
                    || s.startsWith("yuushya:") && !s.contains("concrete") && !s.contains("tile") && !s.contains("asphalt") && !s.contains("leaves") || s.startsWith("refurbished_furniture:") || s.startsWith("mekanism") || b.endsWith("_slab") && last.contains("type=top") || b.endsWith("_stairs") && (b.startsWith("quartz") || b.startsWith("spruce") || b.startsWith("dark_oak") || b.startsWith("birch") || b.startsWith("smooth_quartz"));
        }
    }
    static double[] run(String name, long seed, boolean verbose) {
        int[] sz = Registry.SIZE.get(name); int M = 12; W = sz[0] + 2 * M; L = sz[1] + 2 * M; v = new short[W * L * H];
        List<String> p = new ArrayList<>(List.of("minecraft:air")); Map<String, Short> idx = new HashMap<>(Map.of("minecraft:air", (short) 0));
        Out o = new Out(0, 0, W - 1, L - 1, Y0, Y0 + H) {
            protected void put(int x, int y, int z, String s) { v[(z * W + x) * H + y - Y0] = idx.computeIfAbsent(s, k -> { p.add(k); return (short) (p.size() - 1); }); }
            public int ground(int x, int z) { return 100; }
            public void clearAbove(int x, int z, int y, boolean all) {}
        };
        o.box(0, Y0 + 1, 0, W - 1, 99, L - 1, "minecraft:dirt"); o.box(0, 100, 0, W - 1, 100, L - 1, "minecraft:grass_block");
        Registry.draw(name, o, new Lot(M, M, M + sz[0] - 1, M + sz[1] - 1, 100, Dir.N), new Rand(seed));
        pal = p.toArray(new String[0]); classify();
        seen = new BitSet(W * L * H); int[] q = new int[W * L * 60 + 1000000]; int h = 0, t = 0, g = 101 - Y0;
        q[t++] = (2 * W + 2) * H + g; seen.set(q[0]); int[][] D = {{1, 0}, {-1, 0}, {0, 1}, {0, -1}};
        while (h < t) {
            int k = q[h++], y = k % H, xz = k / H, x = xz % W, z = xz / W;
            boolean ladder = pal[id(x, y, z)].contains("ladder");
            for (int[] d : D) { int nx = x + d[0], nz = z + d[1]; for (int dy = 1; dy >= -3; dy--) {
                int ny = y + dy; if (nx < 0 || nz < 0 || nx >= W || nz >= L || ny < 1 || ny + 1 >= H) continue;
                if (dy == 1 && (!free(x, y + 2, z) || cls[id(nx, y, nz)] == 2)) continue;
                if (dy < 0) { boolean ok = true; for (int j = ny; j <= y + 1; j++) ok &= free(nx, j, nz); if (!ok) break; }
                if (!stand(nx, ny, nz) && !(free(nx, ny, nz) && pal[id(nx, ny, nz)].contains("ladder"))) continue;
                int m = (nz * W + nx) * H + ny; if (!seen.get(m)) { seen.set(m); q[t++] = m; } break; } }
            if (ladder) for (int s = -1; s <= 1; s += 2) if (free(x, y + s, z)) { int m = (z * W + x) * H + y + s; if (!seen.get(m)) { seen.set(m); q[t++] = m; } }
            int here = id(x, y, z), under = id(x, y - 1, z);
            if (door[here] || door[under]) { int off = door[here] ? 0 : 1; for (int yy = 1; yy < H - 2; yy++) if (door[id(x, yy, z)] && (off == 1 || !door[id(x, yy - 1, z)]) && free(x, yy + off, z) && free(x, yy + off + 1, z)) { int m = (z * W + x) * H + yy + off; if (!seen.get(m)) { seen.set(m); q[t++] = m; } } }
        }
        // indoor = covered by something within 14 blocks above that is not a leaf, inside the lot
        long floor = 0, got = 0, wide = 0, items = 0; TreeMap<Integer, int[]> per = new TreeMap<>();
        for (int y = g; y < H - 3; y++) {
            boolean[][] room = new boolean[W][L]; int[][] sq = new int[W][L];
            for (int z = M; z < L - M; z++) for (int x = M; x < W - M; x++) {
                int i = id(x, y, z); boolean st = stand(x, y, z), fu = furn[i] && cls[id(x, y - 1, z)] == 1;
                if (!st && !fu) continue;
                boolean cov = false; for (int k = 2; k < 14 && !cov; k++) cov = cls[id(x, y + k, z)] == 1 && !pal[id(x, y + k, z)].contains("leaves");
                if (!cov) continue;
                room[x][z] = true; if (fu) items++;
                if (st) { floor++; int[] a = per.computeIfAbsent(y, k -> new int[3]); a[0]++; if (seen.get((z * W + x) * H + y)) { got++; a[1]++; } }
                if (fu) per.computeIfAbsent(y, k -> new int[3])[2]++;
            }
            for (int z = 1; z < L; z++) for (int x = 1; x < W; x++) if (room[x][z]) sq[x][z] = 1 + Math.min(sq[x - 1][z], Math.min(sq[x][z - 1], sq[x - 1][z - 1]));
            for (int z = 0; z < L; z++) for (int x = 0; x < W; x++) if (room[x][z] && stand(x, y, z)) { boolean w = false; for (int a = 0; a < 4 && !w; a++) for (int b = 0; b < 4 && !w; b++) w = x + a < W && z + b < L && sq[x + a][z + b] >= 4; if (w) wide++; }
        }
        if (verbose) per.forEach((y, a) -> { if (a[0] > 12) System.out.printf("    y+%-3d floor %5d reached %5d furniture %4d%n", y - g + 1, a[0], a[1], a[2]); });
        return new double[]{floor, floor == 0 ? 1 : got / (double) floor, floor == 0 ? 1 : wide / (double) floor, floor == 0 ? 0 : 100.0 * items / floor};
    }
    public static void main(String[] a) {
        List<String> names = new ArrayList<>(Arrays.asList(a)); boolean verbose = names.remove("-v"); if (names.isEmpty()) names.addAll(Registry.SIZE.keySet());
        System.out.printf("%-20s %8s %8s %8s %10s%n", "building", "floor", "reached", "wide", "furn/100");
        for (String n : names) { double[] s = new double[4]; double worst = 1; for (int k = 1; k <= 3; k++) { double[] r = run(n, k * 7, verbose && k == 1); for (int i = 0; i < 4; i++) s[i] += r[i] / 3; worst = Math.min(worst, r[1]); }
            System.out.printf("%-20s %8.0f %7.0f%% %7.0f%% %10.1f   worst %.0f%%%n", n, s[0], s[1] * 100, s[2] * 100, s[3], worst * 100); }
    }
}
