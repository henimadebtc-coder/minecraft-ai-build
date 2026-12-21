import com.henima.amancity.core.*;
import java.io.*;
import java.util.*;
import java.util.function.*;

/** Draws one building on a flat lot and dumps its blocks, for quick design previews.
 *  Usage: java Gallery <out.txt> <name> <width> <depth> <seed> [front N|S|E|W] */
public class Gallery {
    static final Map<String, BiConsumer<Out, Object[]>> B = new LinkedHashMap<>();
    public static void main(String[] a) throws Exception {
        String name = a[1];
        int W = Integer.parseInt(a[2]), D = Integer.parseInt(a[3]);
        long seed = Long.parseLong(a[4]);
        Dir front = a.length > 5 ? Dir.valueOf(a[5]) : Dir.S;
        Map<Long, String> blocks = new HashMap<>();
        int y = 64;
        Out o = new Out(-200, -200, W + 200, D + 200, 0, 400) {
            protected void put(int x, int yy, int z, String s) { blocks.put(((long) (x + 1000) << 40) | ((long) yy << 20) | (z + 1000), s); }
            public int ground(int x, int z) { return y; }
            public void clearAbove(int x, int z, int yy, boolean all) {}
        };
        for (int x = -2; x < W + 2; x++) for (int z = -2; z < D + 2; z++) { o.set(x, y, z, "minecraft:grass_block"); o.set(x, y - 1, z, "minecraft:dirt"); }
        Lot lot = new Lot(0, 0, W - 1, D - 1, y, front);
        Rand r = new Rand(seed);
        Registry.draw(name, o, lot, r);
        try (PrintWriter p = new PrintWriter(a[0], "UTF-8")) {
            for (Map.Entry<Long, String> e : blocks.entrySet()) {
                long k = e.getKey();
                int x = (int) (k >>> 40) - 1000, yy = (int) ((k >>> 20) & 0xFFFFF), z = (int) (k & 0xFFFFF) - 1000;
                if (!e.getValue().equals("minecraft:air")) p.println(x + " " + yy + " " + z + " " + e.getValue());
            }
        }
        System.out.println(name + ": " + blocks.size() + " blocks");
    }
}
