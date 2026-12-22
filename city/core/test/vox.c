// Ray-marched view of a voxel volume written by TestRun (volume.bin + palette.bin). Day (sun + sky + shadows) or
// night (Minecraft-style block light, 15 levels, flood filled).
// gcc -O3 -march=native -ffast-math vox.c -o vox -lm -lpthread
// ./vox dir out.ppm W H  camx camy camz  lookx looky lookz  fov night(0/1) [ortho height]
#include <stdio.h>
#include <stdlib.h>
#include <string.h>
#include <math.h>
#include <stdint.h>
#include <fcntl.h>
#include <pthread.h>
#include <sys/mman.h>
#include <sys/stat.h>
typedef struct { float b[6], c[3]; int k; } Box;
typedef struct { int n, light; Box b[12]; int solid; } Pal;
static int VX, VZ, VW, VL, VH, VY, NP; static uint16_t *V; static Pal *P; static uint8_t *LT;
static inline size_t at(int x, int y, int z) { return ((size_t)z * VW + x) * VH + y; }
static inline int in(int x, int y, int z) { return x >= 0 && y >= 0 && z >= 0 && x < VW && y < VH && z < VL; }
static uint32_t hsh(int x, int y, int z) { uint32_t h = x * 374761393u + y * 668265263u + z * 2147483647u; h = (h ^ (h >> 13)) * 1274126177u; return h ^ (h >> 16); }
typedef struct { float t; int ax, sg, x, y, z; Box *b; } Hit;
static int boxhit(const Box *b, float ox, float oy, float oz, const float *id, float *t, int *ax) {
  float o[3] = {ox, oy, oz}, tn = -1e9, tf = 1e9; int a = 0;
  for (int i = 0; i < 3; i++) { float t1 = (b->b[i] - o[i]) * id[i], t2 = (b->b[i + 3] - o[i]) * id[i]; if (t1 > t2) { float q = t1; t1 = t2; t2 = q; } if (t1 > tn) { tn = t1; a = i; } if (t2 < tf) tf = t2; }
  if (tn > tf || tf < 1e-4) return 0; if (tn < -1e-4) return 0; *t = tn; *ax = a; return 1; }
// march; skip: material kinds to pass through. returns 1 on hit
static int march(const float *o, const float *d, float tmax, int shadow, float t0, Hit *h) {
  float id[3]; for (int i = 0; i < 3; i++) id[i] = fabsf(d[i]) < 1e-7f ? 1e7f : 1.f / d[i];
  float lo = t0, hi = tmax; float dim[3] = {VW, VH, VL};
  for (int i = 0; i < 3; i++) { float a = -o[i] * id[i], b = (dim[i] - o[i]) * id[i]; if (a > b) { float q = a; a = b; b = q; } if (a > lo) lo = a; if (b < hi) hi = b; }
  if (lo >= hi) return 0;
  float t = lo + 1e-4f; int c[3], st[3]; float nx[3], dl[3];
  for (int i = 0; i < 3; i++) { float p = o[i] + d[i] * t; c[i] = (int)floorf(p); if (c[i] < 0) c[i] = 0; if (c[i] >= dim[i]) c[i] = dim[i] - 1; st[i] = d[i] > 0 ? 1 : -1; nx[i] = (c[i] + (d[i] > 0) - o[i]) * id[i]; dl[i] = fabsf(id[i]); if (fabsf(d[i]) < 1e-7f) nx[i] = 1e9f; }
  while (t < hi && in(c[0], c[1], c[2])) {
    int v = V[at(c[0], c[1], c[2])];
    if (v) { Pal *p = P + v; float best = 1e9; int bi = -1, ba = 0;
      for (int i = 0; i < p->n; i++) { if (shadow && (p->b[i].k == 1 || p->b[i].k == 2)) continue; float q; int a;
        if (boxhit(p->b + i, o[0] - c[0], o[1] - c[1], o[2] - c[2], id, &q, &a) && q < best && q >= t0 && q < hi) { best = q; bi = i; ba = a; } }
      if (bi >= 0) { h->t = best; h->ax = ba; h->sg = d[ba] > 0 ? -1 : 1; h->x = c[0]; h->y = c[1]; h->z = c[2]; h->b = p->b + bi; return 1; } }
    int a = nx[0] < nx[1] ? (nx[0] < nx[2] ? 0 : 2) : (nx[1] < nx[2] ? 1 : 2);
    t = nx[a]; nx[a] += dl[a]; c[a] += st[a]; }
  return 0; }
static float cam[3], look[3], fov, orthoH; static int W, H, night; static uint8_t *img; static float R[3], U[3], F[3]; static const float SUN[3] = {0.46f, 0.72f, 0.52f};
static void sky(const float *d, float *c) { float t = d[1] < 0 ? 0 : d[1]; t = powf(t, .5f);
  if (night) { c[0] = .05f + .03f * (1 - t); c[1] = .06f + .04f * (1 - t); c[2] = .13f + .08f * (1 - t); } else { c[0] = .80f - .42f * t; c[1] = .88f - .30f * t; c[2] = .95f - .08f * t; } }
static float occ(int x, int y, int z) { if (!in(x, y, z)) return 0; Pal *p = P + V[at(x, y, z)]; return p->solid; }
static void shade(const float *o, const float *d, float t0, int depth, float *out) {
  Hit h; float T = 1; out[0] = out[1] = out[2] = 0; float o2 = t0;
  for (int k = 0; k < 7; k++) {
    if (!march(o, d, 1e6, 0, o2, &h)) { float s[3]; sky(d, s); if (d[1] < -0.02f && !night) { s[0] = .42f; s[1] = .56f; s[2] = .30f; } else if (d[1] < -0.02f) { s[0] = .04f; s[1] = .06f; s[2] = .05f; } for (int i = 0; i < 3; i++) out[i] += T * s[i]; return; }
    float p[3]; for (int i = 0; i < 3; i++) p[i] = o[i] + d[i] * h.t; float n[3] = {0, 0, 0}; n[h.ax] = h.sg;
    int nx = h.x + (h.ax == 0 ? h.sg : 0), ny = h.y + (h.ax == 1 ? h.sg : 0), nz = h.z + (h.ax == 2 ? h.sg : 0);
    float q[3] = {p[0] + n[0] * .01f, p[1] + n[1] * .01f, p[2] + n[2] * .01f}; int em = P[V[at(h.x, h.y, h.z)]].light;
    // pixel grain (16 px per block) and block-to-block variation
    int a = (h.ax + 1) % 3, b = (h.ax + 2) % 3; float g = ((hsh((int)floorf(p[a] * 8), (int)floorf(p[b] * 8), h.ax * 7 + h.x + h.y * 3 + h.z) & 255) / 255.f - .5f) * .07f + ((hsh(h.x, h.y, h.z) & 255) / 255.f - .5f) * .05f;
    if (h.b->k == 3) g *= 2.6f;
    // corner darkening
    float ao = 0; { float fa = p[a] - floorf(p[a]), fb = p[b] - floorf(p[b]); int c0[3] = {nx, ny, nz}, c[3]; for (int s = 0; s < 4; s++) { memcpy(c, c0, 12); int w = s < 2 ? a : b, sg = s & 1 ? 1 : -1; c[w] += sg; float f = w == a ? fa : fb; f = sg > 0 ? f : 1 - f; if (occ(c[0], c[1], c[2])) ao += .30f * f * f; } if (ao > .5f) ao = .5f; }
    float ndl = n[0] * SUN[0] + n[1] * SUN[1] + n[2] * SUN[2], L[3];
    if (!night) { float sun = 0; if (ndl > 0) { Hit s; sun = march(q, SUN, 400, 1, 1e-3f, &s) ? 0 : ndl; } float amb = .46f + .12f * n[1]; amb *= 1 - ao; float in2 = (!in(nx, ny, nz) ? 0 : LT[at(nx, ny, nz)]) / 15.f; in2 = in2 * in2 * .35f;
      L[0] = amb * .92f + sun * .78f + in2; L[1] = amb * .97f + sun * .74f + in2 * .85f; L[2] = amb * 1.10f + sun * .62f + in2 * .55f; }
    else { float l = in(nx, ny, nz) ? LT[at(nx, ny, nz)] / 15.f : 0; l = l * l * 1.25f * (1 - ao * .6f); float moon = .10f * (1 - ao) * (.8f + .3f * n[1]); L[0] = l * 1.0f + moon * .7f; L[1] = l * .82f + moon * .85f; L[2] = l * .56f + moon * 1.35f; }
    if (em) { float e = em / 15.f * (night ? 1.25f : .75f); for (int i = 0; i < 3; i++) if (L[i] < e) L[i] = e; }
    float fog = h.t / 2600.f; if (orthoH > 0) fog = 0; fog = fog > 1 ? 1 : fog; float s[3]; sky(d, s);
    float col[3]; for (int i = 0; i < 3; i++) { col[i] = h.b->c[i] * (1 + g) * L[i]; }
    if (h.b->k == 1 || h.b->k == 2) { // glass / water: tint, reflect a little sky, go on
      float fr = 1 - fabsf(d[h.ax]); fr = fr * fr * fr; float al = h.b->k == 2 ? .72f : .30f + .25f * fr; float rf = (h.b->k == 2 ? .22f : .16f) + .55f * fr; float r[3] = {d[0], d[1], d[2]}; r[h.ax] = -r[h.ax]; float rc[3];
      if (depth < 1 && (h.b->k == 2 || fr > .02f) && k == 0) shade(q, r, 1e-3f, depth + 1, rc); else sky(r, rc);
      for (int i = 0; i < 3; i++) { float cc = col[i] * (1 - rf) + rc[i] * rf; out[i] += T * al * (cc * (1 - fog) + s[i] * fog); } T *= 1 - al; if (T < .04f) return; o2 = h.t + (h.b->k == 2 ? .9f : .02f);
      // leave runs of the same pane quickly
      continue; }
    for (int i = 0; i < 3; i++) out[i] += T * (col[i] * (1 - fog) + s[i] * fog); return; } }
static int nextrow; static pthread_mutex_t mu = PTHREAD_MUTEX_INITIALIZER;
static void *work(void *_) { for (;;) { pthread_mutex_lock(&mu); int y = nextrow++; pthread_mutex_unlock(&mu); if (y >= H) return 0;
  for (int x = 0; x < W; x++) { float acc[3] = {0, 0, 0}; for (int s = 0; s < 4; s++) { float px = (x + .25f + .5f * (s & 1)) / W * 2 - 1, py = 1 - (y + .25f + .5f * (s >> 1)) / H * 2, asp = (float)W / H, d[3], o[3], c[3];
      if (orthoH > 0) { for (int i = 0; i < 3; i++) { o[i] = cam[i] + R[i] * px * orthoH * asp * .5f + U[i] * py * orthoH * .5f; d[i] = F[i]; } }
      else { float k = tanf(fov * .00872665f); for (int i = 0; i < 3; i++) { o[i] = cam[i]; d[i] = F[i] + R[i] * px * k * asp + U[i] * py * k; } float l = sqrtf(d[0]*d[0]+d[1]*d[1]+d[2]*d[2]); for (int i = 0; i < 3; i++) d[i] /= l; }
      shade(o, d, 1e-3f, 0, c); for (int i = 0; i < 3; i++) acc[i] += c[i] > 1.3f ? 1.3f : c[i]; }
    for (int i = 0; i < 3; i++) { float v = acc[i] * .25f; v = v > 1 ? 1 : v < 0 ? 0 : v; img[(y * W + x) * 3 + i] = (uint8_t)(powf(v, .92f) * 255); } } } }
int main(int c, char **v) { char f[512]; snprintf(f, 512, "%s/palette.bin", v[1]); FILE *p = fopen(f, "rb"); if (fread(&NP, 4, 1, p) != 1) return 1; P = calloc(NP, sizeof(Pal));
  for (int i = 0; i < NP; i++) { int q[2]; if (fread(q, 4, 2, p) != 2) return 1; P[i].n = q[0]; P[i].light = q[1]; for (int j = 0; j < q[0]; j++) { if (fread(&P[i].b[j], sizeof(Box), 1, p) != 1) return 1; Box *b = &P[i].b[j]; if (q[0] == 1 && b->k == 0 && b->b[0] == 0 && b->b[1] == 0 && b->b[2] == 0 && b->b[3] == 1 && b->b[4] == 1 && b->b[5] == 1) P[i].solid = 1; } } fclose(p);
  snprintf(f, 512, "%s/volume.bin", v[1]); int fd = open(f, O_RDONLY); struct stat st; fstat(fd, &st); int32_t *hd = mmap(0, st.st_size, PROT_READ, MAP_PRIVATE | MAP_POPULATE, fd, 0); VX = hd[0]; VY = hd[1]; VZ = hd[2]; VW = hd[3]; VH = hd[4]; VL = hd[5]; V = (uint16_t *)(hd + 6);
  W = atoi(v[3]); H = atoi(v[4]); cam[0] = atof(v[5]) - VX; cam[1] = atof(v[6]) - VY; cam[2] = atof(v[7]) - VZ; look[0] = atof(v[8]) - VX; look[1] = atof(v[9]) - VY; look[2] = atof(v[10]) - VZ; fov = atof(v[11]); night = atoi(v[12]); if (c > 13) orthoH = atof(v[13]);
  // block light (cached next to the volume)
  size_t N = (size_t)VW * VL * VH; snprintf(f, 512, "%s/light.bin", v[1]); struct stat sl; if (stat(f, &sl) == 0 && sl.st_mtime >= st.st_mtime && (size_t)sl.st_size == N) { int lf = open(f, O_RDONLY); LT = mmap(0, N, PROT_READ, MAP_PRIVATE | MAP_POPULATE, lf, 0); }
  else { LT = calloc(N, 1); size_t cap = 1 << 24, n = 0, n2; uint32_t (*Q)[3] = malloc(cap * 12), (*Q2)[3] = malloc(cap * 12);
    for (int lv = 15; lv > 1; lv--) { // sources of this level join the front
      if (lv >= 7) for (int z = 0; z < VL; z++) for (int x = 0; x < VW; x++) for (int y = 0; y < VH; y++) { size_t i = at(x, y, z); if (V[i] && P[V[i]].light == lv && LT[i] < lv) { LT[i] = lv; if (n == cap) { cap *= 2; Q = realloc(Q, cap * 12); Q2 = realloc(Q2, cap * 12); } Q[n][0] = x; Q[n][1] = y; Q[n++][2] = z; } }
      n2 = 0; for (size_t i = 0; i < n; i++) for (int s = 0; s < 6; s++) { int x = Q[i][0] + (s == 0) - (s == 1), y = Q[i][1] + (s == 2) - (s == 3), z = Q[i][2] + (s == 4) - (s == 5); if (!in(x, y, z)) continue; size_t k = at(x, y, z); if (LT[k] >= lv - 1 || P[V[k]].solid) continue; LT[k] = lv - 1; if (n2 == cap) { cap *= 2; Q = realloc(Q, cap * 12); Q2 = realloc(Q2, cap * 12); } Q2[n2][0] = x; Q2[n2][1] = y; Q2[n2++][2] = z; }
      void *t = Q; Q = Q2; Q2 = t; n = n2; }
    FILE *o = fopen(f, "wb"); fwrite(LT, 1, N, o); fclose(o); free(Q); free(Q2); }
  float l = 0; for (int i = 0; i < 3; i++) { F[i] = look[i] - cam[i]; l += F[i] * F[i]; } l = sqrtf(l); for (int i = 0; i < 3; i++) F[i] /= l; float up[3] = {0, 1, 0}; if (fabsf(F[1]) > .999f) { up[1] = 0; up[2] = -1; }
  R[0] = F[1] * up[2] - F[2] * up[1]; R[1] = F[2] * up[0] - F[0] * up[2]; R[2] = F[0] * up[1] - F[1] * up[0]; l = sqrtf(R[0]*R[0]+R[1]*R[1]+R[2]*R[2]); for (int i = 0; i < 3; i++) R[i] /= l; U[0] = R[1] * F[2] - R[2] * F[1]; U[1] = R[2] * F[0] - R[0] * F[2]; U[2] = R[0] * F[1] - R[1] * F[0];
  img = malloc(W * H * 3); pthread_t th[2]; for (int i = 0; i < 2; i++) pthread_create(th + i, 0, work, 0); for (int i = 0; i < 2; i++) pthread_join(th[i], 0);
  FILE *o = fopen(v[2], "wb"); fprintf(o, "P6\n%d %d\n255\n", W, H); fwrite(img, 1, W * H * 3, o); fclose(o); return 0; }
