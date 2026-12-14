import com.henima.megastructure.gen.*;
import java.awt.image.BufferedImage;
import java.io.File;
import java.util.List;
import java.util.stream.IntStream;
import javax.imageio.ImageIO;

/** Eye-level raymarched preview: java Eye <seed> <camX> <camZ> <yawDeg> <pitchDeg> <out.png> [camYOffset] */
public class Eye {
	static Planet pl;
	static int R0x, R0z, N = 5120, T = 32;
	static float[] hmap;
	static List<Shape>[] tiles;
	static int[] tileTop;

	static float h(int x, int z) {
		int i = x - R0x, j = z - R0z;
		if (i < 0 || j < 0 || i >= N || j >= N) return -999;
		return hmap[i + j * N];
	}
	@SuppressWarnings("unchecked")
	static List<Shape> tile(int x, int z) {
		int i = Math.floorDiv(x - R0x, T), j = Math.floorDiv(z - R0z, T);
		int n = N / T;
		if (i < 0 || j < 0 || i >= n || j >= n) return null;
		int k = i + j * n;
		List<Shape> l = tiles[k];
		if (l == null) {
			synchronized (Eye.class) {
				l = tiles[k];
				if (l == null) {
					l = pl.shapesIn(R0x + i * T, R0z + j * T, R0x + i * T + T - 1, R0z + j * T + T - 1);
					int top = -999; for (Shape s : l) top = Math.max(top, s.yMax);
					tileTop[k] = top; tiles[k] = l;
				}
			}
		}
		return l;
	}
	/** 0 empty, else colour code */
	static int sample(int x, int y, int z) {
		float hh = h(x, z);
		int code = 0;
		if (y <= Math.floor(hh)) code = y == (int) Math.floor(hh) ? (hh < Planet.SEA ? Planet.T_GRAVEL : hh <= Planet.SEA + 1 ? Planet.T_SAND : Planet.T_GRASS) : Planet.T_DIRT;
		else if (y <= Planet.SEA) code = Planet.T_WATER;
		List<Shape> l = tile(x, z);
		if (l != null) for (Shape s : l) {
			if (x < s.wx0 || x > s.wx1 || z < s.wz0 || z > s.wz1) continue;
			if (s.erodeOnly && code < 16) continue;
			int r = s.eval(x, y, z);
			if (r == 0) continue;
			if (s.erodeOnly) { code = 0; continue; }
			code = r == Shape.CARVE ? 0 : r >= 16 ? r : s.pal * 16 + r;
		}
		return code;
	}
	public static void main(String[] a) throws Exception {
		long seed = Long.parseLong(a[0]);
		double cx = Double.parseDouble(a[1]), cz = Double.parseDouble(a[2]);
		double yaw = Math.toRadians(Double.parseDouble(a[3])), pitch = Math.toRadians(Double.parseDouble(a[4]));
		double up = a.length > 6 ? Double.parseDouble(a[6]) : 2;
		pl = new Planet(seed);
		R0x = (int) cx - N / 2; R0z = (int) cz - N / 2;
		hmap = new float[N * N];
		IntStream.range(0, N).parallel().forEach(j -> { for (int i = 0; i < N; i++) hmap[i + j * N] = (float) pl.height(R0x + i, R0z + j); });
		tiles = new List[(N / T) * (N / T)]; tileTop = new int[tiles.length];
		double cy = Math.max(h((int) cx, (int) cz), Planet.SEA) + up;
		int W = 960, H = 540;
		BufferedImage img = new BufferedImage(W, H, BufferedImage.TYPE_INT_RGB);
		double fov = Math.toRadians(75), f = 1 / Math.tan(fov / 2);
		double[] sun = norm(new double[] {-0.5, 0.75, 0.35});
		IntStream.range(0, H).parallel().forEach(py -> {
			for (int px = 0; px < W; px++) {
				double sx = (2 * (px + 0.5) / W - 1) * W / H, sy = 1 - 2 * (py + 0.5) / H;
				// camera basis
				double[] fw = {Math.cos(pitch) * Math.sin(yaw), Math.sin(pitch), Math.cos(pitch) * Math.cos(yaw)};
				double[] rt = norm(new double[] {fw[2], 0, -fw[0]});
				double[] upv = cross(fw, rt);
				double[] d = norm(new double[] {fw[0] * f + rt[0] * sx + upv[0] * sy, fw[1] * f + rt[1] * sx + upv[1] * sy, fw[2] * f + rt[2] * sx + upv[2] * sy});
				int col = sky(d);
				double t = 0.5;
				double maxT = 4200;
				while (t < maxT) {
					double x = cx + d[0] * t, y = cy + d[1] * t, z = cz + d[2] * t;
					if (y > 2000 && d[1] > 0) break;
					if (y < -64) break;
					int bx = (int) Math.floor(x), by = (int) Math.floor(y), bz = (int) Math.floor(z);
					List<Shape> l = tile(bx, bz);
					if (l == null) break;
					boolean maybe = y <= h(bx, bz) + 1 || y <= Planet.SEA + 1;
					if (!maybe) { int k = Math.floorDiv(bx - R0x, T) + Math.floorDiv(bz - R0z, T) * (N / T); maybe = by <= tileTop[k]; }
					if (maybe) {
						int c = sample(bx, by, bz);
						if (c != 0) {
							int base = Preview.color(c);
							// normal from occupancy
							double nx = occ(bx - 1, by, bz) - occ(bx + 1, by, bz), ny = occ(bx, by - 1, bz) - occ(bx, by + 1, bz), nz = occ(bx, by, bz - 1) - occ(bx, by, bz + 1);
							double nl = Math.sqrt(nx * nx + ny * ny + nz * nz);
							double lam = nl == 0 ? 0.6 : Math.max(0, (nx * sun[0] + ny * sun[1] + nz * sun[2]) / nl);
							double lit = 0.45 + 0.65 * lam;
							if ((c & 15) == Shape.LIGHT && c > 16) lit = 1.3;
							if (c < 16 && c == Planet.T_GRASS) base = Preview.shade(0x9DB86A, 0.92);
							int cc = Preview.shade(base, lit);
							double fog = 1 - Math.exp(-t / 1400.0);
							col = Preview.mix(cc, sky(d), Math.min(0.92, fog));
							break;
						}
					}
					t += t < 150 ? 0.5 : t < 600 ? 1.0 : 2.0;
				}
				img.setRGB(px, py, col);
			}
		});
		ImageIO.write(img, "png", new File(a[5]));
	}
	static double occ(int x, int y, int z) { return sample(x, y, z) != 0 ? 1 : 0; }
	static int sky(double[] d) {
		double t = Math.max(0, d[1]);
		return Preview.mix(0xDCDCD2, 0x8FA8B8, Math.pow(t, 0.6));
	}
	static double[] norm(double[] v) { double l = Math.sqrt(v[0] * v[0] + v[1] * v[1] + v[2] * v[2]); return new double[] {v[0] / l, v[1] / l, v[2] / l}; }
	static double[] cross(double[] a, double[] b) { return new double[] {a[1] * b[2] - a[2] * b[1], a[2] * b[0] - a[0] * b[2], a[0] * b[1] - a[1] * b[0]}; }
}
