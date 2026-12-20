package com.henima.amancity.core;

/** A rectangle of land (inclusive world coords) at ground height y, with the street on side `front`. */
public final class Lot {
    public final int x0, z0, x1, z1, y;
    public final Dir front;
    public Lot(int x0, int z0, int x1, int z1, int y, Dir front) {
        this.x0 = Math.min(x0, x1); this.x1 = Math.max(x0, x1); this.z0 = Math.min(z0, z1); this.z1 = Math.max(z0, z1);
        this.y = y; this.front = front;
    }
    public int w() { return x1 - x0 + 1; }
    public int d() { return z1 - z0 + 1; }
    public int cx() { return (x0 + x1) / 2; }
    public int cz() { return (z0 + z1) / 2; }
    public Lot inset(int m) { return new Lot(x0 + m, z0 + m, x1 - m, z1 - m, y, front); }
}
