package com.henima.amancity.core;

/** Lot-local drawing: u runs along the street (left to right as seen from the street), v runs from the
 *  street into the lot, y is height above the lot's ground (y=0 is the ground block itself).
 *  Directions FRONT/BACK/LEFT/RIGHT are turned into world facings with dir(). */
public final class Frame {
    public final Out o; private final Lot lot;
    public final int W, D, y0;
    public final Dir in, right;
    private final int ox, oz;
    public Frame(Out o, Lot lot) {
        this.o = o; this.lot = lot; this.y0 = lot.y;
        in = lot.front.opp(); right = in.cw();
        if (in.alongX()) { D = lot.w(); W = lot.d(); } else { D = lot.d(); W = lot.w(); }
        int x, z;
        if (in == Dir.E) x = lot.x0; else if (in == Dir.W) x = lot.x1; else x = right.dx < 0 ? lot.x1 : lot.x0;
        if (in == Dir.S) z = lot.z0; else if (in == Dir.N) z = lot.z1; else z = right.dz < 0 ? lot.z1 : lot.z0;
        ox = x; oz = z;
    }
    /** the same lot seen from behind: u' = W-1-u, v' = D-1-v */
    public Frame flip() { return new Frame(o, new Lot(lot.x0, lot.z0, lot.x1, lot.z1, lot.y, lot.front.opp())); }
    public int x(int u, int v) { return ox + u * right.dx + v * in.dx; }
    public int z(int u, int v) { return oz + u * right.dz + v * in.dz; }
    /** world -> lot coordinates */
    public int u(int x, int z) { return (x - ox) * right.dx + (z - oz) * right.dz; }
    public int v(int x, int z) { return (x - ox) * in.dx + (z - oz) * in.dz; }
    public void set(int u, int y, int v, String s) { o.set(x(u, v), y0 + y, z(u, v), s); }
    public void box(int u0, int y0_, int v0, int u1, int y1, int v1, String s) {
        o.box(x(u0, v0), y0 + y0_, z(u0, v0), x(u1, v1), y0 + y1, z(u1, v1), s);
    }
    public void npc(int u, int y, int v, String role) { o.npc(x(u, v), y0 + y, z(u, v), role); }
    public void sign(int u, int y, int v, int facingLocal, String... lines) { o.sign(x(u, v), y0 + y, z(u, v), dir(facingLocal), lines); }
    /** a lot inside this one, given in local coordinates, whose street side is `front` (local); dy raises it */
    public Lot sub(int u0, int v0, int u1, int v1, int dy, int front) { return new Lot(x(u0, v0), z(u0, v0), x(u1, v1), z(u1, v1), y0 + dy, dir(front)); }
    public boolean touches(int u0, int v0, int u1, int v1) { return o.touches(x(u0, v0), z(u0, v0), x(u1, v1), z(u1, v1)); }
    public static final int FRONT = 0, RIGHT = 1, BACK = 2, LEFT = 3;
    /** local direction -> world direction */
    public Dir dir(int local) {
        switch (local) {
            case FRONT: return in.opp();
            case BACK: return in;
            case RIGHT: return right;
            default: return right.opp();
        }
    }
    public String f(int local) { return dir(local).id; }
    /** "east=true,west=true" style props for a fence/pane/bar line running along u (true) or v (false) */
    public String along(boolean alongU) {
        Dir a = alongU ? right : in;
        return a.alongX() ? "east=true,west=true" : "north=true,south=true";
    }
}
