import com.henima.amancity.core.*;
import java.util.*;
/** Prints one storey of a building as text: # solid, . free and reachable, x free but unreachable, f furniture, D door, L lift, s stairs. Usage: java Slice name seed heightAboveGround */
public class Slice {
    public static void main(String[] a) {
        Audit.run(a[0], Long.parseLong(a[1]), false);
        for (int i = 2; i < a.length; i++) { int y = Integer.parseInt(a[i]) + 100 - Audit.Y0; System.out.println("y+" + a[i]);
            for (int z = 8; z < Audit.L - 8; z++) { StringBuilder b = new StringBuilder(); for (int x = 8; x < Audit.W - 8; x++) { int id = Audit.id(x, y, z); String s = Audit.pal[id];
                b.append(id == 0 ? Audit.stand(x, y, z) ? Audit.seen.get((z * Audit.W + x) * Audit.H + y) ? '.' : 'x' : ' ' : s.contains("lift") ? 'L' : s.contains("_door") ? 'D' : s.contains("brick_stairs") || s.contains("spruce_stairs") || s.contains("oak_stairs") ? 's' : s.contains("glass") ? '=' : Audit.furn[id] ? 'f' : Audit.cls[id] == 0 ? Audit.seen.get((z * Audit.W + x) * Audit.H + y) ? ',' : 'x' : '#'); }
                System.out.println(b); } }
    }
}
