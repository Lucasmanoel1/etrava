# R0-03: rasterizador isométrico mínimo para a prancha de estilo de Brasa-Velha (blockout, não sprite).
#
# Mesma projeção do jogo (STYLE §3): 1 m de chão = losango 64×32 px de arte, 1 m de altura = 28 px.
#   X = 32 (x - y)      Y = 16 (x + y) - 28 z        (x desce para a direita, y desce para a esquerda)
# Luz do alto à esquerda: a face +y (esquerda na tela) é clara, a +x (direita) fica na sombra.
# Cada pixel sai de uma rampa da paleta (rampas.py): material → valor → tom em faixas; o tom mais escuro
# fica para o contorno, como no pixelizador do jogo. Nada aqui é pintado à mão.
import math
from PIL import Image

V = (1.0, 1.0, 32 / 28)            # direção da câmera (para quem olha); profundidade = x + y + 1,143 z
_n = math.sqrt(sum(c * c for c in (0.22, 0.78, 0.95)))
LUZ = (0.22 / _n, 0.78 / _n, 0.95 / _n)
SOMBRA_CHAO = (0.55, -0.40)        # deslocamento da sombra no chão por metro de altura (cai à direita)


def proj(p):
    x, y, z = p
    return 32 * (x - y), 16 * (x + y) - 28 * z


def prof(p):
    return p[0] + p[1] + V[2] * p[2]


def sub(a, b): return (a[0] - b[0], a[1] - b[1], a[2] - b[2])
def dot(a, b): return a[0] * b[0] + a[1] * b[1] + a[2] * b[2]
def cross(a, b): return (a[1] * b[2] - a[2] * b[1], a[2] * b[0] - a[0] * b[2], a[0] * b[1] - a[1] * b[0])


def norm(a):
    l = math.sqrt(dot(a, a)) or 1.0
    return (a[0] / l, a[1] / l, a[2] / l)


def h(*a):
    """Hash determinístico em [0, 1)."""
    n = 0x9E3779B1
    for v in a:
        n ^= (int(v) & 0xFFFFFFFF) + 0x7F4A7C15 + ((n << 6) & 0xFFFFFFFF) + (n >> 2)
        n &= 0xFFFFFFFF
    n ^= n >> 16; n = (n * 0x45D9F3B) & 0xFFFFFFFF; n ^= n >> 16; n = (n * 0x45D9F3B) & 0xFFFFFFFF; n ^= n >> 16
    return n / 4294967296.0


class Cena:
    def __init__(self):
        self.tris = []

    def tri(self, a, b, c, mat, **info):
        n = norm(cross(sub(b, a), sub(c, a)))
        if dot(n, V) < 0: n = (-n[0], -n[1], -n[2])         # dupla face: vale o lado que olha a câmera
        info.setdefault('o', a)
        if 't' not in info:
            t = cross((0, 0, 1), n)
            info['t'] = norm(t) if dot(t, t) > 1e-6 else (1.0, 0.0, 0.0)
        info['b'] = norm(cross(n, info['t']))
        if info['b'][2] < 0: info['b'] = tuple(-c for c in info['b'])
        self.tris.append((a, b, c, mat, n, info))

    def quad(self, a, b, c, d, mat, **info):
        info.setdefault('o', a)
        self.tri(a, b, c, mat, **info)
        self.tri(a, c, d, mat, **dict(info))

    # ---------------------------------------------------------------- formas
    def parede(self, a, b, z0, z1, mat, z1b=None, **info):
        """Parede vertical de a=(x,y) a b=(x,y), de z0 a z1 (z1b: altura no fim, para empena de uma água)."""
        z1b = z1 if z1b is None else z1b
        t = norm((b[0] - a[0], b[1] - a[1], 0))
        self.quad((a[0], a[1], z0), (b[0], b[1], z0), (b[0], b[1], z1b), (a[0], a[1], z1), mat,
                  o=(a[0], a[1], 0.0), t=t, **info)

    def empena(self, a, b, zb, zt, mat, **info):
        t = norm((b[0] - a[0], b[1] - a[1], 0))
        m = ((a[0] + b[0]) / 2, (a[1] + b[1]) / 2)
        self.tri((a[0], a[1], zb), (b[0], b[1], zb), (m[0], m[1], zt), mat, o=(a[0], a[1], 0.0), t=t, **info)

    def caixa(self, x0, y0, x1, y1, z0, z1, mat, topo=None, **info):
        for a, b in (((x0, y1), (x1, y1)), ((x1, y0), (x1, y1)), ((x0, y0), (x1, y0)), ((x0, y0), (x0, y1))):
            self.parede(a, b, z0, z1, mat, **info)
        if topo:
            self.quad((x0, y0, z1), (x1, y0, z1), (x1, y1, z1), (x0, y1, z1), topo, t=(1, 0, 0), o=(x0, y0, z1))

    def duas_aguas(self, x0, y0, x1, y1, zb, zt, mat, eixo='x', beiral=0.3, **info):
        """Telhado de duas águas; `eixo` é a direção da cumeeira. Beiral desce na mesma inclinação."""
        if eixo == 'x':
            ym = (y0 + y1) / 2; meia = (y1 - y0) / 2; inc = (zt - zb) / meia
            zbb = zb - beiral * inc
            xa, xb = x0 - beiral, x1 + beiral
            for yb in (y0 - beiral, y1 + beiral):
                self.quad((xa, yb, zbb), (xb, yb, zbb), (xb, ym, zt), (xa, ym, zt), mat, t=(1, 0, 0),
                          o=(xa, yb, zbb), **info)
        else:
            xm = (x0 + x1) / 2; meia = (x1 - x0) / 2; inc = (zt - zb) / meia
            zbb = zb - beiral * inc
            ya, yb_ = y0 - beiral, y1 + beiral
            for xb in (x0 - beiral, x1 + beiral):
                self.quad((xb, ya, zbb), (xb, yb_, zbb), (xm, yb_, zt), (xm, ya, zt), mat, t=(0, 1, 0),
                          o=(xb, ya, zbb), **info)

    def uma_agua(self, x0, y0, x1, y1, z_alto, z_baixo, mat, desce='x', beiral=0.3, **info):
        """Telhado de uma água: alto em x0 (ou y0), baixo em x1 (ou y1)."""
        if desce == 'x':
            inc = (z_alto - z_baixo) / (x1 - x0)
            a, b = x0 - beiral, x1 + beiral
            za, zb = z_alto + beiral * inc, z_baixo - beiral * inc
            self.quad((a, y0 - beiral, za), (a, y1 + beiral, za), (b, y1 + beiral, zb), (b, y0 - beiral, zb), mat,
                      t=(0, 1, 0), o=(b, y0 - beiral, zb), **info)
        else:
            inc = (z_alto - z_baixo) / (y1 - y0)
            a, b = y0 - beiral, y1 + beiral
            za, zb = z_alto + beiral * inc, z_baixo - beiral * inc
            self.quad((x0 - beiral, a, za), (x1 + beiral, a, za), (x1 + beiral, b, zb), (x0 - beiral, b, zb), mat,
                      t=(1, 0, 0), o=(x0 - beiral, b, zb), **info)

    def cilindro(self, cx, cy, z0, z1, r0, r1, mat, n=24, tampa=None, topo_irregular=0.0, **info):
        """Fuste (afunilado de r0 a r1). Normal suave por pixel (info eixo). `topo_irregular`: borda quebrada."""
        pts = []
        for i in range(n + 1):
            a = 2 * math.pi * i / n
            dz = -topo_irregular * h(i % n, 77) if topo_irregular else 0.0
            pts.append((math.cos(a), math.sin(a), dz))
        for i in range(n):
            c0, s0, d0 = pts[i]; c1, s1, d1 = pts[i + 1]
            a0 = (cx + r0 * c0, cy + r0 * s0, z0); a1 = (cx + r0 * c1, cy + r0 * s1, z0)
            b1 = (cx + r1 * c1, cy + r1 * s1, z1 + d1); b0 = (cx + r1 * c0, cy + r1 * s0, z1 + d0)
            self.quad(a0, a1, b1, b0, mat, eixo=(cx, cy, z0, z1, r0, r1), o=(cx, cy, 0.0), t=(1, 0, 0), **info)
        if tampa:
            c = (cx, cy, z1 - 0.15)
            for i in range(n):
                c0, s0, _ = pts[i]; c1, s1, _ = pts[i + 1]
                self.tri(c, (cx + r1 * 0.85 * c0, cy + r1 * 0.85 * s0, z1 - 0.15),
                         (cx + r1 * 0.85 * c1, cy + r1 * 0.85 * s1, z1 - 0.15), tampa)

    def monte(self, cx, cy, rx, ry, alt, mat, passo=0.25, semente=1, **info):
        """Monte (escória) por campo de alturas, com ruído; a borda cai a zero."""
        nx, ny = int(2 * rx / passo) + 1, int(2 * ry / passo) + 1

        def z(i, j):
            x = -rx + i * passo; y = -ry + j * passo
            r = (x / rx) ** 2 + (y / ry) ** 2
            if r >= 1: return 0.0
            return alt * (1 - r) ** 0.8 * (0.85 + 0.3 * h(i, j, semente)) if r < 0.97 else 0.0

        for i in range(nx - 1):
            for j in range(ny - 1):
                P = [(cx - rx + (i + di) * passo, cy - ry + (j + dj) * passo, z(i + di, j + dj))
                     for di, dj in ((0, 0), (1, 0), (1, 1), (0, 1))]
                if all(p[2] == 0 for p in P): continue
                self.tri(P[0], P[1], P[2], mat, **dict(info))
                self.tri(P[0], P[2], P[3], mat, **dict(info))


# -------------------------------------------------------------------- render
def render(cena, materiais, rampas, borda=6, sombra=True):
    """Desenha a cena; devolve (imagem RGBA, origem (X, Y) do ponto 0,0,0 na imagem)."""
    xs, ys = [], []
    for a, b, c, *_ in cena.tris:
        for p in (a, b, c):
            X, Y = proj(p); xs.append(X); ys.append(Y)
            if sombra:
                X, Y = proj((p[0] + SOMBRA_CHAO[0] * p[2], p[1] + SOMBRA_CHAO[1] * p[2], 0)); xs.append(X); ys.append(Y)
    ox, oy = -math.floor(min(xs)) + borda, -math.floor(min(ys)) + borda
    W, H = math.ceil(max(xs)) + ox + borda, math.ceil(max(ys)) + oy + borda
    zbuf = [[-1e9] * W for _ in range(H)]
    tid = [[-1] * W for _ in range(H)]
    bar = [[None] * W for _ in range(H)]
    somb = [[False] * W for _ in range(H)]

    def rasterizar(pts2, cb):
        (x0, y0), (x1, y1), (x2, y2) = pts2
        den = (y1 - y2) * (x0 - x2) + (x2 - x1) * (y0 - y2)
        if abs(den) < 1e-9: return
        for py in range(max(0, int(math.floor(min(y0, y1, y2)))), min(H, int(math.ceil(max(y0, y1, y2))) + 1)):
            for px in range(max(0, int(math.floor(min(x0, x1, x2)))), min(W, int(math.ceil(max(x0, x1, x2))) + 1)):
                cx, cy = px + 0.5, py + 0.5
                l0 = ((y1 - y2) * (cx - x2) + (x2 - x1) * (cy - y2)) / den
                l1 = ((y2 - y0) * (cx - x2) + (x0 - x2) * (cy - y2)) / den
                l2 = 1 - l0 - l1
                if l0 >= -1e-6 and l1 >= -1e-6 and l2 >= -1e-6: cb(px, py, l0, l1, l2)

    if sombra:
        for a, b, c, *_ in cena.tris:
            pts = [proj((p[0] + SOMBRA_CHAO[0] * p[2], p[1] + SOMBRA_CHAO[1] * p[2], 0)) for p in (a, b, c)]
            def marca(px, py, *_): somb[py][px] = True
            rasterizar([(X + ox, Y + oy) for X, Y in pts], marca)

    for k, (a, b, c, mat, n, info) in enumerate(cena.tris):
        da, db, dc = prof(a), prof(b), prof(c)
        pts = [(X + ox, Y + oy) for X, Y in (proj(a), proj(b), proj(c))]
        def pinta(px, py, l0, l1, l2, k=k):
            d = l0 * da + l1 * db + l2 * dc
            if d > zbuf[py][px] + 1e-7:
                zbuf[py][px] = d; tid[py][px] = k; bar[py][px] = (l0, l1, l2)
        rasterizar(pts, pinta)

    img = Image.new('RGBA', (W, H), (0, 0, 0, 0))
    px_ = img.load()
    rampa_px = [[None] * W for _ in range(H)]
    for y in range(H):
        for x in range(W):
            k = tid[y][x]
            if k < 0:
                if somb[y][x]: px_[x, y] = (0, 0, 0, 90)
                continue
            a, b, c, mat, n, info = cena.tris[k]
            l0, l1, l2 = bar[y][x]
            P = tuple(l0 * a[i] + l1 * b[i] + l2 * c[i] for i in range(3))
            if 'eixo' in info:                      # cilindro: normal suave
                ex, ey, z0, z1, r0, r1 = info['eixo']
                rad = norm((P[0] - ex, P[1] - ey, 0))
                n = norm((rad[0], rad[1], (r0 - r1) / max(1e-6, z1 - z0)))
                u = (math.atan2(P[1] - ey, P[0] - ex) % (2 * math.pi)) * (r0 + r1) / 2
                v = P[2]
            else:
                d = sub(P, info['o'])
                u = dot(d, info['t']) + info.get('du', 0.0); v = dot(d, info['b'])
            luz = 0.22 + 0.62 * max(0.0, dot(n, LUZ))
            r, val = materiais[mat](P, n, u, v, info, luz)
            ramp = rampas[r]
            if r == 'fogo':
                i = min(len(ramp) - 1, max(0, int(val * len(ramp))))
            else:
                i = min(len(ramp) - 1, max(1, 1 + int(val * (len(ramp) - 1))))
            px_[x, y] = hexrgb(ramp[i]) + (255,)
            rampa_px[y][x] = r

    # contorno seletivo: fora da silhueta, tom 0 da rampa (alto/esquerda) ou quase preto (base/direita);
    # linha interna onde a profundidade salta (> 1,2 m)
    saida = img.copy(); po = saida.load()
    for y in range(H):
        for x in range(W):
            if tid[y][x] < 0: continue
            r = rampa_px[y][x]
            if r == 'fogo': continue
            viz = [(x + 1, y), (x, y + 1), (x - 1, y), (x, y - 1)]
            fora = [(i, j) for i, j in viz if not (0 <= i < W and 0 <= j < H) or tid[j][i] < 0]
            if fora:
                baixo_dir = any(i > x or j > y for i, j in fora)
                po[x, y] = hexrgb('14101A' if baixo_dir else rampas[r][0]) + (255,)
                continue
            for i, j in viz:
                if zbuf[j][i] > zbuf[y][x] + 1.2:
                    po[x, y] = hexrgb(rampas[r][0]) + (255,)
                    break
    return saida, (ox, oy)


def hexrgb(s):
    return int(s[0:2], 16), int(s[2:4], 16), int(s[4:6], 16)
