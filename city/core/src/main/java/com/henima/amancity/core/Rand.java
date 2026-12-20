package com.henima.amancity.core;

/** Small deterministic random generator (SplitMix64). The same seed always gives the same numbers,
 *  so every chunk that draws part of a building draws the same building. */
public final class Rand {
    private long s;
    public Rand(long seed) { s = seed; }
    public static long mix(long z) {
        z = (z ^ (z >>> 30)) * 0xBF58476D1CE4E5B9L;
        z = (z ^ (z >>> 27)) * 0x94D049BB133111EBL;
        return z ^ (z >>> 31);
    }
    public static long hash(long... v) {
        long h = 0x51A7C0DEL;
        for (long x : v) h = mix(h ^ (x + 0x9E3779B97F4A7C15L + (h << 6) + (h >>> 2)));
        return h;
    }
    public long next() { return mix(s += 0x9E3779B97F4A7C15L); }
    public int nextInt(int n) { return (int) Math.floorMod(next(), (long) n); }
    /** inclusive range */
    public int range(int a, int b) { return a + nextInt(b - a + 1); }
    public double d() { return (next() >>> 11) * 0x1.0p-53; }
    public boolean chance(double p) { return d() < p; }
    @SafeVarargs public final <T> T pick(T... a) { return a[nextInt(a.length)]; }
}
