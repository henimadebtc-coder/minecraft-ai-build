import com.henima.megastructure.gen.*;
import java.awt.image.BufferedImage;
import java.io.File;
import java.util.List;
import javax.imageio.ImageIO;

/** Offline isometric preview of the planet generator: java Preview <seed> <centreX> <centreZ> <size> <out.png> */
public class Preview {
	// body, rib, trim, light, dark, glass, metal, weathered, floor, panel, panel2, pave — per palette 1..8
	static final int[][] PAL = {
		{},
		{0xB9B9B4, 0xA4A49F, 0xCFCFCA, 0xF2E6B0, 0x55585A, 0x9FB4BF, 0x8A6A4A, 0x8E8E88, 0x8C8E8C, 0xA8A8A2, 0x8E8E8A, 0xA4A49F}, // pale concrete
		{0xD8C49A, 0xC3AD80, 0xE6D6B0, 0xFFD27A, 0x7A5E3E, 0xE0A060, 0x8A7050, 0xC8B488, 0xC3AD80, 0xCCB78C, 0xBCA67A, 0xD8C49A}, // sandstone
		{0x4C4F55, 0x3C3F45, 0x62666C, 0x9FE0A0, 0x222428, 0x50565C, 0x303236, 0x45474C, 0x4C4F55, 0x44474D, 0x3A3C40, 0x2C2C30}, // deepslate
		{0xE8E6E0, 0xD8D6CF, 0xF5F4EF, 0xF7E0F0, 0x9A9A96, 0xDDE6EA, 0xC8C8C8, 0xD0CEC8, 0xEDEDE8, 0xF2F2F2, 0xC9C9C4, 0xEDEDE8}, // calcite
		{0x6E7268, 0x5E6258, 0x84887E, 0xFFE08A, 0x3A3E34, 0x7A8A6A, 0x50544A, 0x5A6A50, 0x6E7268, 0x666A60, 0x5E6258, 0x6E7268}, // tuff
		{0x8E8A84, 0x7A766F, 0xA6A29B, 0x9AD8FF, 0x403C38, 0x8AA0B0, 0x605C58, 0x6A7060, 0x9C9C98, 0x86827C, 0x7A7670, 0x9C9C98}, // weathered grey
		{0x4A4D50, 0x151618, 0x2A2A2E, 0xDDEEF2, 0x151618, 0x22262A, 0xC8C8C8, 0x3A3A3E, 0x888A88, 0x8C8C8C, 0x707070, 0x4A4D50}, // dark city
		{0xB9B9B4, 0xEDEDED, 0xD8D8D8, 0xF7E0F0, 0x55585A, 0xA0C8E0, 0xD8D8D8, 0x8E8E88, 0x8C8E8C, 0xEDEDED, 0xA4A49F, 0xA4A49F}, // silver shell
	};
	static int color(int code) {
		switch (code) {
			case Planet.T_GRASS: return 0x7FA65A;
			case Planet.T_DIRT: return 0x7A5A3A;
			case Planet.T_STONE: return 0x777777;
			case Planet.T_WATER: return 0x3A6E9A;
			case Planet.T_SAND: return 0xD6CB9A;
			case Planet.T_GRAVEL: return 0x8A8480;
		}
		int p = code >> 4, r = code & 15;
		if (r >= 12) return 0x9A7A4A; // ladder
		if (p >= 1 && p < PAL.length && r >= 1 && r <= 11) return PAL[p][r == 8 ? 8 : r - 1 + (r > 8 ? 1 : 0)];
		return 0xFF00FF;
	}
	static int shade(int c, double f) {
		int r = (int) Math.min(255, ((c >> 16) & 255) * f), g = (int) Math.min(255, ((c >> 8) & 255) * f), b = (int) Math.min(255, (c & 255) * f);
		return (r << 16) | (g << 8) | b;
	}
	static int mix(int a, int b, double t) {
		int r = (int) (((a >> 16) & 255) * (1 - t) + ((b >> 16) & 255) * t);
		int g = (int) (((a >> 8) & 255) * (1 - t) + ((b >> 8) & 255) * t);
		int bb = (int) ((a & 255) * (1 - t) + (b & 255) * t);
		return (r << 16) | (g << 8) | bb;
	}
	public static void main(String[] a) throws Exception {
		long seed = Long.parseLong(a[0]);
		int cx = Integer.parseInt(a[1]), cz = Integer.parseInt(a[2]), size = Integer.parseInt(a[3]);
		Planet pl = new Planet(seed);
		int step = size / 640; if (step < 1) step = 1;
		double k = 640.0 / size; // px per block horizontally
		int W = 1400, H = 1500;
		BufferedImage img = new BufferedImage(W, H, BufferedImage.TYPE_INT_RGB);
		int sky = 0xC9D3D6;
		for (int y = 0; y < H; y++) for (int x = 0; x < W; x++) img.setRGB(x, y, mix(0xA9BCC6, 0xE4E2D8, y / (double) H));
		int x0 = cx - size / 2, z0 = cz - size / 2;
		int n = size / step;
		// per-tile shape lists
		int tile = 64;
		int tiles = size / tile + 1;
		@SuppressWarnings("unchecked") List<Shape>[][] tl = new List[tiles][tiles];
		for (int i = 0; i < tiles; i++) for (int j = 0; j < tiles; j++)
			tl[i][j] = pl.shapesIn(x0 + i * tile, z0 + j * tile, x0 + i * tile + tile - 1, z0 + j * tile + tile - 1);
		double ky = k * 0.55;
		int ox = W / 2, oy = (int) (H - 40 - n * step * k);
		for (int sum = 0; sum <= 2 * (n - 1); sum++) {
			double fog = 0.55 * (1 - sum / (2.0 * n)); // far = foggy
			for (int i = Math.max(0, sum - n + 1); i <= Math.min(n - 1, sum); i++) {
				int j = sum - i;
				int x = x0 + i * step, z = z0 + j * step;
				int h = pl.surface(x, z);
				int top = Math.max(h, Planet.SEA);
				List<Shape> sh = tl[(i * step) / tile][(j * step) / tile];
				int ystep = step;
				int ymax = top;
				for (Shape s : sh) if (x >= s.wx0 && x <= s.wx1 && z >= s.wz0 && z <= s.wz1) ymax = Math.max(ymax, s.yMax);
				double sx = ox + (i - j) * step * k * 0.87;
				double sy = oy + (i + j) * step * k * 0.5;
				for (int y = top - 12; y <= ymax; y += ystep) {
					int code = 0;
					if (y <= top) code = y == top ? (h < Planet.SEA ? Planet.T_WATER : (h <= Planet.SEA + 1 ? Planet.T_SAND : Planet.T_GRASS)) : Planet.T_DIRT;
					for (Shape s : sh) {
						if (x < s.wx0 || x > s.wx1 || z < s.wz0 || z > s.wz1) continue;
						if (s.erodeOnly && code < 16) continue;
						int r = s.eval(x, y, z);
						if (r == 0) continue;
						if (s.erodeOnly) { code = 0; continue; }
						code = r == Shape.CARVE ? -1 : r >= 16 ? r : s.pal * 16 + r;
					}
					if (code <= 0) continue;
					int c = color(code);
					// crude light: higher = brighter, plus speckle
					double lit = 0.82 + 0.18 * Math.min(1, (y - 40) / 900.0);
					if ((code & 15) == Shape.LIGHT) lit = 1.15;
					c = mix(shade(c, lit), sky, fog);
					int px = (int) sx, py = (int) (sy - (y - 64) * ky);
					int w = Math.max(2, (int) Math.ceil(step * k * 1.8)), hh = Math.max(2, (int) Math.ceil(ystep * ky) + 1);
					for (int yy = py; yy < py + hh; yy++) for (int xx = px - w / 2; xx < px + w / 2 + 1; xx++)
						if (xx >= 0 && xx < W && yy >= 0 && yy < H) img.setRGB(xx, yy, c);
				}
			}
		}
		ImageIO.write(img, "png", new File(a[4]));
	}
}
