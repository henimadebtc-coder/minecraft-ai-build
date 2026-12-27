import com.henima.amancity.core.*;
import java.util.*;

/** Every building must look the same whether it is drawn at once or chunk by chunk (as the game does).
 *  Exits with 1 when any building has a seam. */
public class SeamTest {
    static class Mem extends Out {
        final Map<Long, String> m;
        Mem(Map<Long, String> m, int a, int b, int c, int d) { super(a, b, c, d, -64, 320); this.m = m; }
        protected void put(int x, int y, int z, String s) { m.put(((long) (x + 5000) << 40) | ((long) (y + 100) << 20) | (z + 5000), s); }
        public int ground(int x, int z) { return 64; }
        public void clearAbove(int x, int z, int y, boolean all) {}
    }
    public static void main(String[] a) {
        int bad = 0;
        if (a.length == 0 || !a[0].equals("site") && !a[0].equals("cities")) for (Map.Entry<String, int[]> e : Registry.SIZE.entrySet()) if (a.length == 0 || Arrays.asList(a).contains(e.getKey())) for (int seed = 1; seed <= 4; seed++) {
            int w = e.getValue()[0], d = e.getValue()[1];
            Dir front = Dir.values()[seed % 4];
            Lot lot = front.alongX() ? new Lot(5, 7, 5 + d - 1, 7 + w - 1, 64, front) : new Lot(5, 7, 5 + w - 1, 7 + d - 1, 64, front);
            Map<Long, String> whole = new HashMap<>(), parts = new HashMap<>();
            Registry.draw(e.getKey(), new Mem(whole, -48, -48, 239, 239), lot, new Rand(seed));
            for (int cx = -3; cx < 15; cx++) for (int cz = -3; cz < 15; cz++)
                Registry.draw(e.getKey(), new Mem(parts, cx * 16, cz * 16, cx * 16 + 15, cz * 16 + 15), lot, new Rand(seed));
            int diff = 0;
            for (Map.Entry<Long, String> b : whole.entrySet()) if (!b.getValue().equals(parts.get(b.getKey()))) diff++;
            for (Long k : parts.keySet()) if (!whole.containsKey(k)) diff++;
            if (diff > 0) { bad++; System.out.println("SEAM " + e.getKey() + " seed " + seed + ": " + diff + " of " + whole.size() + " blocks differ"); }
        }
        // whole neighbourhoods of real cities, streets and metro included
        Sampler hills = new Sampler() { public int height(int x, int z) { return 72 + (int) (9 * Math.sin(x / 80.0) * Math.cos(z / 95.0)); } public int seaLevel() { return 63; } };
        if (a.length == 0 || a[0].equals("cities")) for (String c : new String[]{"jp", "nordic", "hk", "cn"}) for (City.Layout l : City.Layout.values()) {
            City city = new City(0, 0, 340, 72, 7 + l.ordinal(), c, l, hills); int diff = 0, n = 0;
            for (int[] w : new int[][]{{-224, -96}, {80, 128}}) {
                Map<Long, String> whole = new HashMap<>(), parts = new HashMap<>();
                city.generate(new Mem(whole, w[0], w[1], w[0] + 111, w[1] + 111));
                for (int i = 0; i < 7; i++) for (int j = 0; j < 7; j++) city.generate(new Mem(parts, w[0] + i * 16, w[1] + j * 16, w[0] + i * 16 + 15, w[1] + j * 16 + 15));
                n += whole.size(); for (Map.Entry<Long, String> b : whole.entrySet()) if (!b.getValue().equals(parts.get(b.getKey()))) { if (diff++ < 3) System.out.println("  " + ((b.getKey() >> 40) - 5000) + "," + ((b.getKey() >> 20 & 0xfffff) - 100) + "," + ((b.getKey() & 0xfffff) - 5000) + " " + b.getValue() + " / " + parts.get(b.getKey())); }
                for (Long k : parts.keySet()) if (!whole.containsKey(k)) diff++;
            }
            if (diff > 0) { bad++; System.out.println("SEAM city " + c + " " + l + ": " + diff + " of " + n + " blocks differ"); }
        }
        // industrial sites with their roads, on hills and by the sea
        if (a.length == 0 || a[0].equals("site")) for (int seed = 1; seed <= 3; seed++) {
            WorldPlan plan = new WorldPlan(seed, hills); City c = plan.city(0, 0).orElseThrow(); Site t = plan.site(0, 0).orElseThrow(); int diff = 0, n = 0;
            for (int[] w : new int[][]{{t.x0 - 48, t.z0 - 48}, {t.gateX - 64, t.gateZ - 64}, {(t.gateX + c.cx) / 2 - 64, (t.gateZ + c.cz) / 2 - 64}, {(t.x0 + t.x1) / 2 - 64, (t.z0 + t.z1) / 2 - 64}}) {
                int x = w[0] & ~15, z = w[1] & ~15; Map<Long, String> whole = new HashMap<>(), parts = new HashMap<>(); t.generate(new Mem(whole, x, z, x + 127, z + 127));
                for (int i = 0; i < 8; i++) for (int j = 0; j < 8; j++) t.generate(new Mem(parts, x + i * 16, z + j * 16, x + i * 16 + 15, z + j * 16 + 15));
                n += whole.size(); for (Map.Entry<Long, String> b : whole.entrySet()) if (!b.getValue().equals(parts.get(b.getKey()))) diff++; for (Long k : parts.keySet()) if (!whole.containsKey(k)) diff++;
            }
            if (diff > 0) { bad++; System.out.println("SEAM site " + seed + ": " + diff + " of " + n); }
        }
        System.out.println(bad == 0 ? "no seams" : bad + " cases with seams");
        if (bad > 0) System.exit(1);
    }
}
