package com.henima.amancity.core;

import java.io.*;
import java.util.*;

/** Pictures and statistics of a metropolis plan, for the offline tools. */
public final class MetroPeek {
    private MetroPeek() {}
    public static String kind(Metropolis m, int n) { return m.plots.get(n).kind; }
    static final int[] COL = {0xb0b8c8, 0x5a7fd6, 0xc89a4a, 0xd65ac8, 0x4a6a80, 0xe8c070, 0x90c878, 0x9a7fd0, 0xb07858, 0xe8dcb8, 0x5ac8c8, 0x808080, 0xb8d070, 0xf0f0f0, 0xf08050, 0xd8e8b0, 0x606870, 0x708048};
    public static void plan(Metropolis m, String out) throws IOException {
        int n = Metropolis.N * 8; byte[] b = new byte[n * n * 3];
        for (int v = 0; v < n; v++) for (int u = 0; u < n; u++) {
            int x = m.K0 * 56 + u * 7 + 3, z = m.L0 * 56 + v * 7 + 3, c = m.column(x, z), i = u / 8, j = v / 8, col; byte s = m.st[j * Metropolis.N + i]; int h = m.mean[j * Metropolis.N + i];
            if (m.river(x, z) < 0 && m.contains(x, z, 60)) col = 0x3c78c8; else if (c >= 0) { Metropolis.Plot p = m.plots.get(c); col = p.kind.startsWith("park") || p.kind.startsWith("green") ? 0x50a050 : COL[p.ward]; if (p.i1 > p.i0 && !p.kind.startsWith("green")) col = (col >> 1) & 0x7f7f7f; } else if (c == Metropolis.STREET) col = 0x404040; else if (c == Metropolis.LANE) col = 0x8a7a50; else col = s == Metropolis.SEA ? 0x24407c : s == Metropolis.BANK ? 0x70b860 : h > m.G + 60 ? 0x6b4a38 : h > m.G + 26 ? 0x7a7a48 : 0x5c8c48;
            b[(v * n + u) * 3] = (byte) (col >> 16); b[(v * n + u) * 3 + 1] = (byte) (col >> 8); b[(v * n + u) * 3 + 2] = (byte) col;
        }
        for (int t = 0; t < 3; t++) for (int[] l : t == 0 ? m.tubes : t == 1 ? m.links : m.decks) for (int q = l[2]; q <= l[3]; q += 3) { int x = l[0] == 0 ? l[1] * 56 : q, z = l[0] == 0 ? q : l[1] * 56, u = (x - m.K0 * 56) / 7, v = (z - m.L0 * 56) / 7; if (u < 0 || v < 0 || u >= n || v >= n || t == 0 && Math.floorMod(q, 60) > 20) continue; int col = t == 0 ? 0xff4040 : t == 1 ? 0xffffff : 0xffb000; b[(v * n + u) * 3] = (byte) (col >> 16); b[(v * n + u) * 3 + 1] = (byte) (col >> 8); b[(v * n + u) * 3 + 2] = (byte) col; }
        try (OutputStream o = new BufferedOutputStream(new FileOutputStream(out))) { o.write(("P6 " + n + " " + n + " 255\n").getBytes()); o.write(b); }
        int[] c = new int[6]; for (byte s : m.st) c[s]++; int x0 = 999, x1 = 0, z0 = 999, z1 = 0; for (int j = 0; j < Metropolis.N; j++) for (int i = 0; i < Metropolis.N; i++) if (m.st[j * Metropolis.N + i] == Metropolis.BUILT) { x0 = Math.min(x0, i); x1 = Math.max(x1, i); z0 = Math.min(z0, j); z1 = Math.max(z1, j); }
        System.out.println("built blocks " + c[3] + ", farmland " + c[4] + ", river banks " + c[5] + "; extent " + (x1 - x0 + 1) * 56 + " x " + (z1 - z0 + 1) * 56 + "; links " + m.links.size() + ", expressways " + m.decks.size() + ", underground lines " + m.tubes.size() + ", plots " + m.plots.size());
        StringBuilder q = new StringBuilder(); for (Metropolis.Spot s : m.spots) q.append(s.name()).append(' '); System.out.println(m.spots.size() + " places: " + q); Map<String, Integer> k = new TreeMap<>(); for (Metropolis.Plot p : m.plots) k.merge(p.kind.split(":")[0], 1, Integer::sum); System.out.println(k);
    }
}
