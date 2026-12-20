package com.henima.amancity.core;

public enum Dir {
    N(0, -1, "north"), E(1, 0, "east"), S(0, 1, "south"), W(-1, 0, "west");
    public final int dx, dz;
    public final String id;
    Dir(int dx, int dz, String id) { this.dx = dx; this.dz = dz; this.id = id; }
    public Dir opp() { return values()[(ordinal() + 2) & 3]; }
    public Dir cw() { return values()[(ordinal() + 1) & 3]; }
    public Dir ccw() { return values()[(ordinal() + 3) & 3]; }
    public boolean alongX() { return dx != 0; }
}
