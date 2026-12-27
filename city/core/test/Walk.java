import java.io.*;
import java.nio.*;
import java.nio.channels.FileChannel;
import java.nio.file.*;
import java.util.*;

/** Walks through a generated volume like a player (walk, jump one block, drop three, swim, use lifts) starting on the
 *  street, and reports how many lift stops, metro platforms and expressway cells can be reached.
 *  Usage: java Walk <dir> <startX> <startZ> <G> */
public class Walk {
    static int X0, Y0, Z0, W, H, L; static ShortBuffer v; static byte[] cls; static boolean[] lift; static List<String> pal;
    static int id(int x, int y, int z) { return x < 0 || z < 0 || x >= W || z >= L || y < 0 || y >= H ? 0 : v.get((z * W + x) * H + y) & 0xffff; }
    static boolean free(int x, int y, int z) { return cls[id(x, y, z)] != 1 && cls[id(x, y, z)] != 2; }
    /** can stand with feet in cell y: something to stand on below (or a slab/stair in the cell itself), head free */
    static boolean stand(int x, int y, int z) { return y > 0 && (free(x, y, z) && !free(x, y - 1, z) || cls[id(x, y, z)] == 3 || cls[id(x, y - 1, z)] == 3) && free(x, y, z) && free(x, y + 1, z); }
    public static void main(String[] a) throws Exception {
        pal = Files.readAllLines(Paths.get(a[0], "palette.txt")); cls = new byte[pal.size()]; lift = new boolean[pal.size()];
        for (int i = 0; i < cls.length; i++) {
            String s = pal.get(i); String n = s.split("\\|")[0].split("\\[")[0]; n = n.substring(n.indexOf(':') + 1); String b = s.substring(s.lastIndexOf('|') + 1).split("\\[")[0].replace("minecraft:", "");
            lift[i] = n.equals("lift_door") && s.contains("half=lower");
            // 0 passable, 1 solid, 2 tall (fence), 3 water
            if (n.equals("lift_door") || n.equals("lift_shaft")) cls[i] = 1; else if (n.equals("lift_call")) cls[i] = 0; else if (n.equals("water")) cls[i] = 3;
            else if (n.endsWith("air") || b.endsWith("_door") || b.endsWith("carpet") || b.endsWith("rail") || b.endsWith("button") || b.endsWith("pressure_plate") || b.equals("lantern") || b.equals("chain") || n.startsWith("sign_") || n.startsWith("hanzi") || List.of("poppy", "allium", "dandelion", "cornflower", "oxeye_daisy", "fern", "wheat", "torch", "vine").contains(b)) cls[i] = 0;
            else if (b.endsWith("_fence") || b.endsWith("_wall") && !b.contains("terracotta")) cls[i] = 2;
            else cls[i] = 1;
        }
        FileChannel c = FileChannel.open(Paths.get(a[0], "volume.bin")); ByteBuffer bb = c.map(FileChannel.MapMode.READ_ONLY, 0, c.size()).order(ByteOrder.LITTLE_ENDIAN);
        X0 = bb.getInt(); Y0 = bb.getInt(); Z0 = bb.getInt(); W = bb.getInt(); H = bb.getInt(); L = bb.getInt(); v = bb.slice().order(ByteOrder.LITTLE_ENDIAN).asShortBuffer();
        int G = Integer.parseInt(a[3]); boolean lifts = !a[a.length - 1].equals("nolift"); BitSet seen = new BitSet(W * L * H); int[] q = new int[1 << 26]; int h = 0, t = 0;
        int sx = Integer.parseInt(a[1]) - X0, sz = Integer.parseInt(a[2]) - Z0, sy = G + 1 - Y0; int y0 = sy; out: for (; ; sx++) { for (int d = 0; d < 40; d++) for (int g = -1; g <= 1; g += 2) if (stand(sx, y0 + d * g, sz)) { sy = y0 + d * g; break out; } }
        q[t++] = (sz * W + sx) * H + sy; seen.set(q[0]);
        while (h < t) {
            int k = q[h++], y = k % H, xz = k / H, x = xz % W, z = xz / W; int[][] D = {{1, 0}, {-1, 0}, {0, 1}, {0, -1}};
            for (int[] d : D) { int nx = x + d[0], nz = z + d[1]; for (int dy = 1; dy >= -3; dy--) {
                int ny = y + dy; if (dy == 1 && (!free(x, y + 2, z) || cls[id(nx, y, nz)] == 2)) continue; if (dy < 0) { boolean ok = true; for (int j = ny; j <= y + 1; j++) ok &= free(nx, j, nz); if (!ok) break; }
                if (nx < 0 || nz < 0 || nx >= W || nz >= L || ny < 1 || ny + 1 >= H || !stand(nx, ny, nz)) continue;
                int m = (nz * W + nx) * H + ny; if (!seen.get(m)) { seen.set(m); q[t++] = m; } break; } }
            if (lifts) for (int[] d : D) if (lift[id(x + d[0], y, z + d[1])]) for (int s = -1; s <= 1; s += 2) for (int yy = y + s, n = 0; n < 64 && yy > 0 && yy < H - 2; yy += s, n++) if (lift[id(x + d[0], yy, z + d[1])]) { int m = (z * W + x) * H + yy; if (stand(x, yy, z) && !seen.get(m)) { seen.set(m); q[t++] = m; } break; }
        }
        int stops = 0, got = 0, plat = 0, pg = 0, deck = 0, dg = 0; Map<Integer, Integer> miss = new TreeMap<>(); List<String> ex = new ArrayList<>(); int red = 0;
        for (int z = 0; z < L; z++) for (int x = 0; x < W; x++) for (int y = 1; y < H - 2; y++) {
            int i = id(x, y, z); if (i == 0) continue; String n = pal.get(i); boolean s = seen.get((z * W + x) * H + y + 1);
            if (lift[i]) { stops++; s = false; for (int[] d : new int[][]{{1, 0}, {-1, 0}, {0, 1}, {0, -1}}) { int m = ((z + d[1]) * W + x + d[0]) * H + y; s |= m >= 0 && seen.get(m); } if (s) got++; else if (ex.size() < 400) ex.add((x + X0) + "," + (y + Y0) + "," + (z + Z0)); }
            if (y + Y0 < G - 5 && n.equals("minecraft:yellow_concrete")) { plat++; if (s) pg++; else miss.merge(((x + X0) / 40 * 40 + 5000) * 10000 + (z + Z0) / 40 * 40 + 5000, 1, Integer::sum); }
            if (y + Y0 == G + 9 && n.startsWith("yuushya:asphalt") && id(x, y + 1, z) == 0) { deck++; if (s) dg++; }
        }
        System.out.println("reached cells " + t + "; lift stops " + got + "/" + stops + "; platform edge " + pg + "/" + plat + "; expressway " + dg + "/" + deck);
        miss.forEach((k, n) -> System.out.println("  missed platform near " + (k / 10000 - 5000) + "," + (k % 10000 - 5000) + ": " + n));
        Collections.shuffle(ex, new Random(1)); if (!ex.isEmpty()) System.out.println("missed lifts e.g. " + ex.subList(0, Math.min(8, ex.size())));
        if (a.length > 4 && !a[4].equals("nolift")) try (DataOutputStream o = new DataOutputStream(new FileOutputStream(a[4]))) { for (int i = 0; i < t; i++) o.writeInt(q[i]); }
    }
}
