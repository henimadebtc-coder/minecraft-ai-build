package com.henima.amancity.core;

/** The irregular edge of a city: it spreads along the main roads and over flat land, stops at the sea and at steep hills
 *  (hills inside town stay as wooded parks), and is otherwise ragged like a real one. Stored as the distance to the edge
 *  on a coarse grid, positive inside. */
final class Outline {
    static final int S = 8, T = 48;
    final int n, reach; final float[][] sd; final int x0, z0, x1, z1;       // bounding box of the built-up area, local coordinates

    /** force: half size of a square that has to be built up whatever the terrain (expressway ring, town wall); 0 = none */
    Outline(long seed, int R, int G, boolean hilly, int force, Sampler smp, int cx, int cz) {
        reach = Math.max(force + 24, (int) Math.min(R * 1.28, 486)); n = reach / S + 3; int N = 2 * n + 1, m = n * S / T + 2, sea = smp.seaLevel();
        float[][] h = new float[2 * m + 1][2 * m + 1];
        for (int i = -m; i <= m; i++) for (int j = -m; j <= m; j++) h[i + m][j + m] = smp.height(cx + i * T, cz + j * T);
        double[] ray = new double[4]; Rand r = new Rand(Rand.hash(seed, 501)); for (int i = 0; i < 4; i++) ray[i] = (i * 90 + (r.chance(.5) ? 0 : r.range(-20, 20))) * Math.PI / 180;     // roads out of town
        boolean[][] in = new boolean[N][N];
        for (int i = 0; i < N; i++) for (int j = 0; j < N; j++) {
            double x = (i - n) * S, z = (j - n) * S, d = Math.hypot(x, z), f;
            f = R * (.84 + .46 * noise(seed, x / 210, z / 210) + .20 * noise(seed + 1, x / 80, z / 80) + .07 * noise(seed + 2, x / 34, z / 34)) - d;
            for (double a : ray) { double al = x * Math.cos(a) + z * Math.sin(a), ac = -x * Math.sin(a) + z * Math.cos(a); if (al > 0) f += R * .20 * Math.exp(-ac * ac / 2600); }
            double u = x / T + m, v = z / T + m; int a = (int) u, b = (int) v; u -= a; v -= b;
            double hh = (h[a][b] * (1 - u) + h[a + 1][b] * u) * (1 - v) + (h[a][b + 1] * (1 - u) + h[a + 1][b + 1] * u) * v, up = hh - G, lim = hilly ? 46 : 13;
            double w = Math.max(0, Math.min(1, (d / R - .36) / .14)), no = Math.max(up > 0 ? up - lim : -up - (hilly ? 40 : 15), hh < sea - 1 ? 4 + sea - hh : -99);
            if (w > 0 && no > -4) f = Math.min(f, f * (1 - w) + w * (-no * 9 - 1));
            f = Math.min(f, reach - d); f = Math.max(f, R * .42 - d); if (force > 0) f = Math.max(f, force - Math.max(Math.abs(x), Math.abs(z)));
            in[i][j] = f > 0 && i > 1 && j > 1 && i < N - 2 && j < N - 2;
        }
        keep(in, N, n * N + n, true); keep(in, N, 0, false);
        // exact distance to the nearest cell of the other kind, then a little smoothing
        java.util.List<int[]> edge = new java.util.ArrayList<>();
        for (int i = 1; i < N - 1; i++) for (int j = 1; j < N - 1; j++) { if (in[i][j] != in[i + 1][j]) edge.add(new int[]{2 * i + 1, 2 * j}); if (in[i][j] != in[i][j + 1]) edge.add(new int[]{2 * i, 2 * j + 1}); }
        float[][] s = new float[N][N]; int a0 = N, a1 = 0, b0 = N, b1 = 0;
        for (int i = 0; i < N; i++) for (int j = 0; j < N; j++) { int best = Integer.MAX_VALUE; for (int[] e : edge) { int p = e[0] - 2 * i, q = e[1] - 2 * j, k = p * p + q * q; if (k < best) best = k; } s[i][j] = (float) (Math.sqrt(best) * S / 2 * (in[i][j] ? 1 : -1)); if (in[i][j]) { a0 = Math.min(a0, i); a1 = Math.max(a1, i); b0 = Math.min(b0, j); b1 = Math.max(b1, j); } }
        for (int k = 0; k < 3; k++) { float[][] t = new float[N][N]; for (int i = 0; i < N; i++) for (int j = 0; j < N; j++) { float q = 0; int c = 0; for (int p = -1; p <= 1; p++) for (int o = -1; o <= 1; o++) if (i + p >= 0 && j + o >= 0 && i + p < N && j + o < N) { q += s[i + p][j + o]; c++; } t[i][j] = q / c; } s = t; }
        sd = s; x0 = (a0 - n) * S - S; x1 = (a1 - n) * S + S; z0 = (b0 - n) * S - S; z1 = (b1 - n) * S + S;
    }
    /** town = true: keep only the area connected to the centre; false: turn small holes into town */
    private static void keep(boolean[][] in, int N, int start, boolean town) {
        int[][] id = new int[N][N]; int next = 0; int[] q = new int[N * N];
        for (int s = 0; s < N * N; s++) {
            int k = (s + start) % (N * N), i = k / N, j = k % N; if (id[i][j] != 0 || in[i][j] != town) continue; next++; int h = 0, t = 0; q[t++] = k; id[i][j] = next;
            while (h < t) { int c = q[h++], a = c / N, b = c % N; for (int e = 0; e < 4; e++) { int x = a + (e == 0 ? 1 : e == 1 ? -1 : 0), z = b + (e == 2 ? 1 : e == 3 ? -1 : 0); if (x < 0 || z < 0 || x >= N || z >= N || id[x][z] != 0 || in[x][z] != town) continue; id[x][z] = next; q[t++] = x * N + z; } }
            if (town ? next > 1 : t < 120) for (int e = 0; e < t; e++) in[q[e] / N][q[e] % N] = !town;
        }
    }
    private static double noise(long s, double x, double z) {
        int a = (int) Math.floor(x), b = (int) Math.floor(z); double u = x - a, v = z - b; u = u * u * (3 - 2 * u); v = v * v * (3 - 2 * v);
        return (g(s, a, b) * (1 - u) + g(s, a + 1, b) * u) * (1 - v) + (g(s, a, b + 1) * (1 - u) + g(s, a + 1, b + 1) * u) * v;
    }
    private static double g(long s, int a, int b) { return (Rand.hash(s, a, b) >>> 11) * 0x1.0p-53 * 2 - 1; }
    /** blocks to the edge of town, positive inside */
    double at(double x, double z) {
        double u = x / S + n, v = z / S + n, far = 0, m = 2 * n - .001;
        if (u < 0) { far += -u; u = 0; } else if (u > m) { far += u - m; u = m; } if (v < 0) { far += -v; v = 0; } else if (v > m) { far += v - m; v = m; }
        int a = (int) u, b = (int) v; u -= a; v -= b;
        return (sd[a][b] * (1 - u) + sd[a + 1][b] * u) * (1 - v) + (sd[a][b + 1] * (1 - u) + sd[a + 1][b + 1] * u) * v - far * S;
    }
}
