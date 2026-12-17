"""Reads a Minecraft Java world's region files (.mca) and produces:
  surface.npz  - per-column top block name index, surface height, for a top-down map
  blocks.json  - total counts of every block state name in the world (all heights)
Usage: python3 scan_world.py <world_dir> <out_dir>"""
import sys, os, zlib, struct, json, io
from collections import Counter
from multiprocessing import Pool
import numpy as np
import nbtlib

def unpack(longs, bits, n):
    """unpack Minecraft's packed long array (no entries spanning longs, 1.16+)"""
    a = np.array(longs, dtype=np.int64).view(np.uint64)
    per = 64 // bits
    shifts = (np.arange(per, dtype=np.uint64) * np.uint64(bits))
    vals = (a[:, None] >> shifts[None, :]) & np.uint64((1 << bits) - 1)
    return vals.reshape(-1)[:n].astype(np.int32)

def chunks(path):
    with open(path, "rb") as f:
        data = f.read()
    if len(data) < 8192:
        return
    for i in range(1024):
        off = int.from_bytes(data[i * 4:i * 4 + 3], "big")
        if off == 0:
            continue
        o = off * 4096
        length = struct.unpack(">I", data[o:o + 4])[0]
        comp = data[o + 4]
        raw = data[o + 5:o + 4 + length]
        if comp == 2:
            raw = zlib.decompress(raw)
        elif comp == 1:
            import gzip; raw = gzip.decompress(raw)
        elif comp == 3:
            pass
        else:
            continue
        try:
            yield nbtlib.File.parse(io.BytesIO(raw))
        except Exception:
            continue

def scan_region(path):
    counts = Counter()
    cols = {}   # (cx, cz) -> (top_name_idx[16,16] as names list, height[16,16])
    names = {}
    def nid(n):
        if n not in names:
            names[n] = len(names)
        return names[n]
    for ch in chunks(path):
        root = ch.get("Level", ch)
        cx, cz = int(root["xPos"]), int(root["zPos"])
        secs = root.get("sections") or root.get("Sections") or []
        top_name = np.full((16, 16), -1, np.int32)
        top_y = np.full((16, 16), -999, np.int32)
        for s in sorted(secs, key=lambda s: int(s["Y"])):
            bs = s.get("block_states")
            if bs is None:
                continue
            pal = [str(p["Name"]).replace("minecraft:", "") for p in bs["palette"]]
            if len(pal) == 1:
                idx = np.zeros(4096, np.int32)
            else:
                bits = max(4, (len(pal) - 1).bit_length())
                idx = unpack(bs["data"], bits, 4096)
            bc = np.bincount(idx, minlength=len(pal))
            for k, c in enumerate(bc):
                if c:
                    counts[pal[k]] += int(c)
            air = np.array([p.endswith("air") for p in pal])
            vol = idx.reshape(16, 16, 16)              # y, z, x
            solid = ~air[vol]
            if solid.any():
                sy = int(s["Y"]) * 16
                anys = solid.any(axis=0)
                hi = 15 - np.argmax(solid[::-1], axis=0)    # highest solid y in this section, per (z,x)
                for z, x in zip(*np.nonzero(anys)):
                    y = sy + hi[z, x]
                    if y > top_y[z, x]:
                        top_y[z, x] = y
                        top_name[z, x] = nid(pal[vol[hi[z, x], z, x]])
        cols[(cx, cz)] = (top_name, top_y)
    return counts, cols, {v: k for k, v in names.items()}

if __name__ == "__main__":
    world, out = sys.argv[1], sys.argv[2]
    os.makedirs(out, exist_ok=True)
    regs = sorted(os.path.join(world, "region", f) for f in os.listdir(os.path.join(world, "region")) if f.endswith(".mca"))
    with Pool(2) as pool:
        res = pool.map(scan_region, regs)
    total = Counter()
    allnames = {}
    cols = {}
    for counts, c, names in res:
        total.update(counts)
        for k, (tn, ty) in c.items():
            g = np.vectorize(lambda i: allnames.setdefault(names[i], len(allnames)) if i >= 0 else -1, otypes=[np.int32])(tn) if (tn >= 0).any() else tn
            cols[k] = (g, ty)
    xs = [k[0] for k in cols]; zs = [k[1] for k in cols]
    x0, z0 = min(xs), min(zs)
    W, L = (max(xs) - x0 + 1) * 16, (max(zs) - z0 + 1) * 16
    top = np.full((L, W), -1, np.int32); hgt = np.full((L, W), -999, np.int32)
    for (cx, cz), (tn, ty) in cols.items():
        top[(cz - z0) * 16:(cz - z0 + 1) * 16, (cx - x0) * 16:(cx - x0 + 1) * 16] = tn
        hgt[(cz - z0) * 16:(cz - z0 + 1) * 16, (cx - x0) * 16:(cx - x0 + 1) * 16] = ty
    np.savez_compressed(os.path.join(out, "surface.npz"), top=top, height=hgt, origin=np.array([x0 * 16, z0 * 16]))
    json.dump({"names": {v: k for k, v in allnames.items()}, "counts": dict(total.most_common())},
              open(os.path.join(out, "blocks.json"), "w"), ensure_ascii=False, indent=0)
    print("chunks", len(cols), "area", W, "x", L, "distinct blocks", len(total))
