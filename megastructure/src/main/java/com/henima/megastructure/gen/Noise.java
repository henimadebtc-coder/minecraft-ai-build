package com.henima.megastructure.gen;

/** Small, dependency-free hashing and gradient noise used by the planet generator. */
public final class Noise {
	private Noise() {}

	public static long mix(long z) {
		z = (z ^ (z >>> 30)) * 0xbf58476d1ce4e5b9L;
		z = (z ^ (z >>> 27)) * 0x94d049bb133111ebL;
		return z ^ (z >>> 31);
	}

	public static long hash(long seed, long a, long b) {
		return mix(seed ^ mix(a * 0x9E3779B97F4A7C15L + mix(b + 0x632BE59BD9B4E019L)));
	}

	public static long hash(long seed, long a, long b, long c) {
		return mix(hash(seed, a, b) ^ mix(c * 0xD1B54A32D192ED03L));
	}

	/** Uniform in [0,1). */
	public static double unit(long h) {
		return (h >>> 11) * 0x1.0p-53;
	}

	private static double grad(long seed, int ix, int iz, double dx, double dz) {
		long h = hash(seed, ix, iz);
		double a = unit(h) * Math.PI * 2;
		return Math.cos(a) * dx + Math.sin(a) * dz;
	}

	private static double fade(double t) {
		return t * t * t * (t * (t * 6 - 15) + 10);
	}

	/** 2D Perlin noise, roughly in [-0.7, 0.7]. */
	public static double perlin(long seed, double x, double z) {
		int ix = (int) Math.floor(x), iz = (int) Math.floor(z);
		double fx = x - ix, fz = z - iz;
		double u = fade(fx), v = fade(fz);
		double a = grad(seed, ix, iz, fx, fz);
		double b = grad(seed, ix + 1, iz, fx - 1, fz);
		double c = grad(seed, ix, iz + 1, fx, fz - 1);
		double d = grad(seed, ix + 1, iz + 1, fx - 1, fz - 1);
		double ab = a + (b - a) * u;
		double cd = c + (d - c) * u;
		return ab + (cd - ab) * v;
	}

	public static double fbm(long seed, double x, double z, int octaves) {
		double sum = 0, amp = 1, norm = 0;
		for (int i = 0; i < octaves; i++) {
			sum += perlin(seed + i * 1013, x, z) * amp;
			norm += amp;
			amp *= 0.5;
			x *= 2.03;
			z *= 2.03;
		}
		return sum / norm;
	}

	/** 3D value noise in [0,1). */
	public static double value3(long seed, double x, double y, double z) {
		int ix = (int) Math.floor(x), iy = (int) Math.floor(y), iz = (int) Math.floor(z);
		double fx = fade(x - ix), fy = fade(y - iy), fz = fade(z - iz);
		double c000 = unit(hash(seed, ix, iy, iz)), c100 = unit(hash(seed, ix + 1, iy, iz));
		double c010 = unit(hash(seed, ix, iy + 1, iz)), c110 = unit(hash(seed, ix + 1, iy + 1, iz));
		double c001 = unit(hash(seed, ix, iy, iz + 1)), c101 = unit(hash(seed, ix + 1, iy, iz + 1));
		double c011 = unit(hash(seed, ix, iy + 1, iz + 1)), c111 = unit(hash(seed, ix + 1, iy + 1, iz + 1));
		double x00 = c000 + (c100 - c000) * fx, x10 = c010 + (c110 - c010) * fx;
		double x01 = c001 + (c101 - c001) * fx, x11 = c011 + (c111 - c011) * fx;
		double y0 = x00 + (x10 - x00) * fy, y1 = x01 + (x11 - x01) * fy;
		return y0 + (y1 - y0) * fz;
	}

	/** Cheap per-block hash in [0,1) for weathering speckle. */
	public static double speckle(long seed, int x, int y, int z) {
		return unit(hash(seed, x, y, z));
	}
}
