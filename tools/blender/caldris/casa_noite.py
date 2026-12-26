"""Fachadas próprias da Rua das Lanternas (D-235). Convenções de `predio_caldris.py`: pegada centrada na
origem, x para leste, y do jogo para o sul (no Blender Y = -y), faces visíveis S e E, `P(u, n, z)` por face.

Formas (campo `forma` da ficha):
  sobrado    a Casa de Dona Celeste: térreo de reboco gasto, tijolo em cima, mansarda de lousa com
             trapeiras, duas janelas salientes de dois andares, pórtico com sacada e lanterna rosada
  geminada   casa comum, estreita: três andares baixos, telhado de duas águas, chaminé de quatro bocas
             e o que a distingue das outras em `varal`, `colchao`, `tapadas`, `trapos`

Janela: modo "cortina" (pano fechado; acende rosado), "gas" (acende na cor do gás), "apagada",
"tapada" (tábuas) ou "trapo" (um vidro quebrado, com pano enfiado).
"""
import math
import random

import bmesh
from mathutils import Vector

from caldris.pecas_caldris import cilindro
from construcoes.casa import _bm_caixa, _diagonal, _objeto_de
from ferrugem_cidade.predio import _caixa_local, _poligono_local, _recozidos, _sistema
from nucleo import geo, materiais


def _materiais():
    mt = materiais.material
    return {
        "tijolo": mt("cn_tijolo", "tijolo_caldris", k=0.7, textura="tijolo_caldris.png", escala=0.38, oa=0.85,
                     linhas=False, escala2=0.07, peso2=0.25),
        "tijolo_q": mt("cn_tijolo_q", "tijolo", k=0.6, textura="tijolo_caldris.png", escala=0.38, oa=0.9,
                       tons=[0, 2], linhas=False, escala2=0.07, peso2=0.3),
        "recozido": mt("cn_recozido", "tijolo_caldris", k=0.2, oa=0.6, tons=[0, 1], linhas=False, grupo="cn_tijolo"),
        "reboco": mt("cn_reboco", "pedra", k=0.45, textura="reboco.png", escala=0.45, oa=1.0, tons=[1, 4],
                     linhas=False, escala2=0.09, peso2=0.4),
        "pedra": mt("cn_pedra", "pedra", k=0.35, textura="pedra.png", escala=0.5, oa=0.9, tons=[1, 4]),
        "base": mt("cn_base", "escoria", k=0.5, textura="pedra.png", escala=0.6, oa=0.9, tons=[1, 3]),
        "lousa": mt("cn_lousa", "lousa", k=0.8, textura="lousa.png", escala=0.75, oa=1.0, linhas=False),
        "chapa": mt("cn_chapa", "chapa", k=0.3, textura="chapa.png", escala=0.24, oa=0.9, tons=[0, 2]),
        "ferro": mt("cn_ferro", "ferro_pintado", k=0.25, oa=0.6, tons=[0, 3]),
        "pintura": mt("cn_pintura", "ferro_pintado", k=0.35, textura="tabuas.png", escala=0.7, oa=0.8, tons=[1, 4]),
        "porta": mt("cn_porta", "madeira_escura", k=0.5, textura="tabuas.png", escala=0.8, oa=0.8),
        "porta_vinho": mt("cn_porta_vinho", "tecido_vermelho", k=0.3, textura="tabuas.png", escala=0.8, oa=0.8,
                          tons=[0, 3]),
        "tabua": mt("cn_tabua", "madeira", k=0.5, textura="tabuas.png", escala=0.9, oa=0.8),
        "gas": mt("cn_vidro_gas", "vidro", k=0.1, emissivo=True, contorno=False, linhas=False, rampa_brilho="luz_gas"),
        "apagado": mt("cn_vidro", "vidro", k=0.1, contorno=False, linhas=False, oa=0.7),
        "cortina": mt("cn_cortina", "tecido_vermelho", k=0.7, ruido=2.2, ruido_eixos=(5.0, 5.0, 0.35), oa=0.5,
                      ruido_contraste=0.22, tons=[0, 2], emissivo=True, contorno=False, linhas=False, rampa_brilho="flor_rosa"),
        "lanterna": mt("cn_lanterna", "tecido_vermelho", k=0.1, emissivo=True, linhas=False, luz_min=0.5,
                       rampa_brilho="flor_rosa"),
        "latao": mt("cn_latao", "latao", k=0.2, oa=0.5),
        "barro": mt("cn_barro", "ferrugem", k=0.2, oa=0.8, tons=[0, 2]),
        "planta": mt("cn_planta", "folha_macieira", k=0.6, ruido=9.0, oa=0.8),
        "linho": mt("cn_linho", "linho", k=0.25, ruido=3.0, oa=0.8, luz_min=0.15),
        "azul": mt("cn_azul", "tecido_azul", k=0.2, oa=0.8, luz_min=0.15),
        "marrom": mt("cn_marrom", "tecido_marrom", k=0.2, oa=0.8, luz_min=0.15),
        "xale": mt("cn_xale", "flor_violeta", k=0.4, ruido=6.0, oa=0.8, tons=[0, 1]),
        "vazio": mt("cn_vazio", "quase_preto", k=0.0, oa=0.0, linhas=False, contorno=False),
    }


class Obra:
    """Junta a geometria por material e cria um objeto só para cada um."""

    def __init__(self, M):
        self.M, self.bms, self.mundo, self.nluz = M, {}, {}, 0

    def bm(self, m):
        return self.bms.setdefault(m, bmesh.new())

    def caixa(self, m, P, u0, u1, n0, n1, z0, z1):
        _caixa_local(self.bm(m), P, u0, u1, n0, n1, z0, z1)

    def plano(self, m, P, pts, n):
        _poligono_local(self.bm(m), P, pts, n)

    def solido(self, m, baixo, cima):
        """Prisma ou tronco entre dois polígonos (listas de Vector, mesma ordem)."""
        bm = self.bm(m)
        a, b = [bm.verts.new(v) for v in baixo], [bm.verts.new(v) for v in cima]
        fs = [bm.faces.new(a), bm.faces.new(b)]
        for i in range(len(a)):
            j = (i + 1) % len(a)
            fs.append(bm.faces.new([a[i], a[j], b[j], b[i]]))
        bmesh.ops.recalc_face_normals(bm, faces=fs)

    def linha(self, m, a, b, larg):
        _diagonal(self.bm(m), Vector(a), Vector(b), larg)

    def luz(self, v):
        self.mundo["luz%d" % self.nluz] = [round(v.x, 3), round(-v.y, 3), round(v.z, 3)]
        self.nluz += 1

    def fumaca(self, x, y, z):
        k = sum(1 for n in self.mundo if n.startswith("fumaca"))
        geo.vazio("ponto.fumaca%d" % k, local=(x, y, z))
        self.mundo["fumaca%d" % k] = [round(x, 3), round(-y, 3), round(z + 0.05, 3)]

    def fechar(self):
        for m, bm in self.bms.items():
            geo.objeto("cn_" + m, bm, self.M[m])
        return self.mundo


def _dentro(p, pts):
    """Tudo que sai do corpo (pontos do Blender) tem de caber na pegada, que é a colisão do mapa."""
    for v in pts:
        if abs(v.x) > p["largura"] / 2 + 1e-3 or abs(v.y) > p["profundidade"] / 2 + 1e-3:
            raise RuntimeError("%s: (%.2f, %.2f) sai da pegada" % (p["id"], v.x, -v.y))


def _janela(o, P, pos, z, larg, alt, modo, moldura="pedra", rng=None, luz=False):
    h, z1 = larg / 2, z + alt
    ret = [(pos - h, z), (pos + h, z), (pos + h, z1), (pos - h, z1)]
    o.plano({"cortina": "cortina", "gas": "gas"}.get(modo, "apagado"), P, ret, 0.018)
    if modo == "cortina":        # a fresta entre os panos deixa ver a luz da sala
        o.plano("gas", P, [(pos - 0.05, z), (pos + 0.09, z), (pos + 0.02, z1 - 0.12)], 0.022)
    for u in (pos - h, pos + h - 0.05):
        o.caixa("pintura", P, u, u + 0.05, 0.008, 0.05, z, z1)
    for zz in (z, z + alt * 0.5, z1 - 0.05):      # guilhotina: a travessa do meio
        o.caixa("pintura", P, pos - h, pos + h, 0.008, 0.05, zz, zz + 0.05)
    if modo != "cortina":
        o.caixa("pintura", P, pos - 0.018, pos + 0.018, 0.008, 0.04, z, z1)
    if moldura:
        o.caixa(moldura, P, pos - h - 0.1, pos + h + 0.1, -0.01, 0.07, z1, z1 + 0.15)
        o.caixa(moldura, P, pos - h - 0.08, pos + h + 0.08, -0.01, 0.13, z - 0.09, z)
    if modo == "tapada":
        for k in range(4):
            zz = z + 0.06 + k * (alt - 0.1) / 4
            d = rng.uniform(-0.06, 0.06)
            o.linha("tabua", P(pos - h - 0.07, 0.07, zz + 0.1 + d), P(pos + h + 0.07, 0.07, zz + 0.1 - d), 0.2)
    if modo == "trapo":
        o.plano("vazio", P, [(pos + 0.02, z + 0.05), (pos + h - 0.05, z + 0.05), (pos + h - 0.05, z + alt * 0.45),
                             (pos + 0.02, z + alt * 0.3)], 0.022)
        o.caixa("marrom", P, pos + 0.04, pos + h - 0.07, 0.01, 0.09, z + 0.06, z + 0.3)
    if luz and modo in ("cortina", "gas"):
        o.luz(P(pos, 0.6, z + alt / 2))


def _mansarda(o, x0, x1, y0, y1, z0, z1, rec, material="lousa"):
    def ret(r, z):
        return [Vector((x0 + r, y0 + r, z)), Vector((x1 - r, y0 + r, z)), Vector((x1 - r, y1 - r, z)), Vector((x0 + r, y1 - r, z))]
    o.solido(material, ret(0, z0), ret(rec, z1))
    o.solido("pedra", ret(rec - 0.1, z1 - 0.02), ret(rec - 0.1, z1 + 0.12))
    o.solido("chapa", ret(rec + 0.1, z1 + 0.1), ret(rec + 0.1, z1 + 0.15))


def _trapeira(o, P, u, z, larg, alt, fundo, modo, luz=False):
    """Janela de mansarda: caixa com telhadinho de duas águas; a frente fica em n = -0,12."""
    h, f = larg / 2, -0.12
    o.caixa("pintura", P, u - h, u + h, -fundo, f, z, z + alt)
    cume = z + alt + h * 0.75
    b = h + 0.12
    for s in (-1, 1):            # as duas águas
        o.solido("lousa", [P(u + s * b, f + 0.12, z + alt - 0.08), P(u, f + 0.12, cume), P(u, f + 0.12, cume + 0.1), P(u + s * b, f + 0.12, z + alt + 0.02)],
                 [P(u + s * b, -fundo, z + alt - 0.08), P(u, -fundo, cume), P(u, -fundo, cume + 0.1), P(u + s * b, -fundo, z + alt + 0.02)])
    o.plano("pintura", P, [(u - h, z + alt), (u + h, z + alt), (u, cume)], f)

    def F(a, n, zz):
        return P(a, f + n, zz)
    _janela(o, F, u, z + 0.12, larg - 0.24, alt - 0.18, modo, moldura=None, luz=luz)


def _manchas(o, m, P, lista):
    """Reboco caído: polígonos irregulares do material de baixo. lista: (u, z, raio u, raio z, semente)."""
    for u, z, ru, rz, s in lista:
        r = random.Random(s)
        pts = [(u + ru * r.uniform(0.6, 1.1) * math.cos(a), z + rz * r.uniform(0.6, 1.1) * math.sin(a))
               for a in (2 * math.pi * k / 11 for k in range(11))]
        o.plano(m, P, pts, 0.006)


def _saliente(o, p, P, c, larg, prof, rec, z0, pisos, topo):
    """Janela saliente facetada. pisos: [(z do peitoril, altura do vidro), ...]."""
    h = larg / 2
    base = [(c - h, 0.0), (c - h + rec, prof), (c + h - rec, prof), (c + h, 0.0)]

    def anel(z, e=0.0):
        d = [(-e, 0), (-e * 0.5, e), (e * 0.5, e), (e, 0)]
        return [P(u + a, n + b, z) for (u, n), (a, b) in zip(base, d)]
    _dentro(p, anel(0, 0.1))
    o.solido("base", anel(0.0, 0.04), anel(z0, 0.04))
    o.solido("pintura", anel(z0), anel(topo))
    for z, alt in pisos:
        o.solido("pedra", anel(z - 0.16, 0.07), anel(z - 0.06, 0.07))
        o.solido("pedra", anel(z + alt + 0.08, 0.05), anel(z + alt + 0.17, 0.05))
    o.solido("pedra", anel(topo - 0.12, 0.1), anel(topo + 0.05, 0.1))
    o.solido("chapa", anel(topo + 0.05, 0.06), [P(c + (u - c) * 0.75, n * 0.2, topo + 0.5) for u, n in base])
    for k, ((ua, na), (ub, nb)) in enumerate(zip(base, base[1:])):
        comp = math.hypot(ub - ua, nb - na)
        tu, tn = (ub - ua) / comp, (nb - na) / comp

        def F(u, n, z, ua=ua, na=na, tu=tu, tn=tn):
            return P(ua + tu * u - tn * n, na + tn * u + tu * n, z)
        for i, (z, alt) in enumerate(pisos):
            if k == 1:
                for lado in (0.27, 0.73):
                    _janela(o, F, comp * lado, z, comp * 0.4, alt, "cortina", moldura=None)
            else:
                _janela(o, F, comp / 2, z, comp * 0.72, alt, "cortina", moldura=None)
            if i == 0:           # almofadas sob o peitoril
                for lado in ((0.27, 0.73) if k == 1 else (0.5,)):
                    w = comp * (0.18 if k == 1 else 0.3)
                    o.caixa("ferro", F, comp * lado - w, comp * lado + w, 0, 0.03, z0 + 0.1, z - 0.26)
            if k == 1:
                o.luz(P(c, prof + 0.5, z + alt / 2))


def _chamine(o, x0, x1, y0, y1, z0, z1, bocas, m="tijolo"):
    _bm_caixa(o.bm(m), x0, x1, y0, y1, z0, z1)
    _bm_caixa(o.bm("pedra"), x0 - 0.06, x1 + 0.06, y0 - 0.06, y1 + 0.06, z1 - 0.12, z1)
    for k in range(bocas):
        f = (k + 0.5) / bocas
        x, y = (x0 + (x1 - x0) * f, (y0 + y1) / 2) if x1 - x0 > y1 - y0 else ((x0 + x1) / 2, y0 + (y1 - y0) * f)
        cilindro(o.bm("barro"), x, y, z1, z1 + 0.34, 0.12, 0.09, seg=8)
        cilindro(o.bm("vazio"), x, y, z1 + 0.33, z1 + 0.35, 0.06, 0.06, seg=8)
    o.fumaca((x0 + x1) / 2, (y0 + y1) / 2, z1 + 0.45)


def _corpo(p):
    w, d, dx, dy = p["corpo"]
    x0, x1, y0, y1 = dx - w / 2, dx + w / 2, -dy - d / 2, -dy + d / 2
    _dentro(p, [Vector((x0, y0, 0)), Vector((x1, y1, 0))])
    return x0, x1, y0, y1


def _grade(o, P, pts, z, alt):
    """Guarda-corpo de ferro ao longo de pts (u, n)."""
    for (ua, na), (ub, nb) in zip(pts, pts[1:]):
        for zz in (z + 0.08, z + alt):
            o.linha("ferro", P(ua, na, zz), P(ub, nb, zz), 0.05)
        k = max(2, int(math.hypot(ub - ua, nb - na) / 0.17))
        for i in range(k + 1):
            u, n = ua + (ub - ua) * i / k, na + (nb - na) * i / k
            e = 0.035 if i in (0, k) else 0.014
            o.caixa("ferro", P, u - e, u + e, n - e, n + e, z, z + alt + (0.1 if e > 0.03 else 0))


# ----------------------------------------------------------------------------- a Casa de Dona Celeste

def _sobrado(p):
    M = _materiais()
    o = Obra(M)
    rng = random.Random(p.get("semente", 1))
    x0, x1, y0, y1 = _corpo(p)
    S, E = _sistema("S", x0, x1, y0, y1), _sistema("E", x0, x1, y0, y1)
    L, D = x1 - x0, y1 - y0
    c = p["porta"]["pos"]
    z1, z2, z3 = 3.75, 7.0, 9.7           # sacada, cornija, alto da mansarda
    caixa = lambda m, e, a, b: _bm_caixa(o.bm(m), x0 - e, x1 + e, y0 - e, y1 + e, a, b)
    caixa("base", 0.05, 0.0, 0.32)
    caixa("reboco", 0.0, 0.32, z1)
    caixa("tijolo_q", 0.0, z1, z2)
    caixa("pedra", 0.09, z1 - 0.12, z1 + 0.1)
    caixa("pedra", 0.1, z2 - 0.34, z2 - 0.24)
    caixa("pedra", 0.24, z2 - 0.06, z2 + 0.14)
    for P, comp in ((S, L), (E, D)):
        for k in range(int(comp / 0.36)):                              # dentículos da cornija
            u = 0.12 + k * 0.36
            o.caixa("pedra", P, u, u + 0.17, 0.0, 0.18, z2 - 0.22, z2 - 0.06)
        for z in (0.95, 1.6, 2.25, 2.9):                               # juntas do térreo
            o.caixa("vazio", P, 0.0, comp, 0.0, 0.004, z, z + 0.03)
        for k in range(8):                                             # cunhais
            w = 0.42 if k % 2 else 0.27
            z = z1 + 0.14 + k * 0.345
            for a, b in ((0.0, w), (comp - w, comp)):
                o.caixa("pedra", P, a - 0.03, b + 0.03, 0.0, 0.05, z, z + 0.3)
    _manchas(o, "tijolo_q", S, [(0.5, 1.25, 0.32, 0.5, 3), (3.75, 2.75, 0.28, 0.32, 8), (6.8, 0.8, 0.36, 0.3, 5), (9.9, 2.4, 0.3, 0.6, 9)])
    _manchas(o, "tijolo_q", E, [(1.2, 1.1, 0.6, 0.5, 4), (4.9, 2.4, 0.7, 0.4, 6)])
    _recozidos("recozidos", [(S, 0.0, L, z1 + 0.2, lambda u: z2 - 0.4), (E, 0.0, D, z1 + 0.2, lambda u: z2 - 0.4)], 22, M, rng, 0.4)

    # as janelas salientes, uma de cada lado
    for u in p["salientes"]:
        _saliente(o, p, S, u, 2.5, 0.72, 0.5, 0.32, [(1.15, 1.95), (4.55, 1.75)], 6.62)

    # pórtico: degraus, porta dupla cor de vinho com bandeira acesa, colunas de ferro, sacada
    o.caixa("base", S, c - 1.35, c + 1.35, 0.0, 0.92, 0.0, 0.16)
    o.caixa("pedra", S, c - 1.2, c + 1.2, 0.0, 0.62, 0.16, 0.32)
    for s in (-1, 1):
        o.caixa("pedra", S, c + s * 0.98 - 0.14, c + s * 0.98 + 0.14, 0.0, 0.1, 0.32, 3.25)
        q = S(c + s * 1.12, 0.74, 0)
        for a, b, r in ((0.16, 0.5, 0.16), (0.5, 3.4, 0.075), (3.2, 3.42, 0.14), (1.5, 1.6, 0.11)):
            cilindro(o.bm("ferro"), q.x, q.y, a, b, r, r)
        for k in range(2):                                             # almofadas das folhas
            za, zb = ((0.5, 1.3), (1.45, 2.65))[k]
            o.caixa("porta_vinho", S, c + s * 0.42 - 0.27, c + s * 0.42 + 0.27, 0.0, 0.045, za, zb)
        o.caixa("latao", S, c + s * 0.1 - 0.035, c + s * 0.1 + 0.035, 0.03, 0.1, 1.32, 1.42)
    o.plano("porta", S, [(c - 0.84, 0.32), (c + 0.84, 0.32), (c + 0.84, 2.78), (c - 0.84, 2.78)], 0.008)
    o.caixa("vazio", S, c - 0.015, c + 0.015, 0.0, 0.05, 0.32, 2.78)
    o.caixa("pedra", S, c - 0.9, c + 0.9, 0.0, 0.08, 2.78, 2.88)
    o.plano("gas", S, [(c - 0.84, 2.88), (c + 0.84, 2.88), (c + 0.84, 3.25), (c - 0.84, 3.25)], 0.01)
    for k in range(1, 5):
        u = c - 0.84 + k * 0.336
        o.caixa("pintura", S, u - 0.02, u + 0.02, 0.0, 0.04, 2.88, 3.25)
    o.caixa("latao", S, c + 1.2, c + 1.5, 0.0, 0.04, 1.75, 1.97)       # a placa: sem nome nenhum
    sac = [(c - 1.4, 0.0), (c - 1.4, 0.88), (c + 1.4, 0.88), (c + 1.4, 0.0)]
    _dentro(p, [S(u, n + 0.06, 0) for u, n in sac])
    o.caixa("pedra", S, c - 1.45, c + 1.45, 0.0, 0.93, 3.42, 3.62)
    _grade(o, S, [(u, n if n == 0 else 0.86) for u, n in sac], 3.62, 0.92)
    # a lanterna, pendurada na frente da sacada
    o.caixa("ferro", S, c - 0.02, c + 0.02, 0.84, 0.88, 3.2, 3.42)
    o.caixa("lanterna", S, c - 0.16, c + 0.16, 0.70, 0.98, 2.72, 3.14)
    for du, n in ((-0.16, 0.98), (0.16, 0.98), (0.16, 0.70)):          # só os cantos: o vidro fica livre
        o.caixa("ferro", S, c + du - 0.018, c + du + 0.018, n - 0.018, n + 0.018, 2.72, 3.14)
    for a, b, e in ((3.14, 3.22, 0.2), (2.66, 2.72, 0.18)):
        o.caixa("ferro", S, c - e, c + e, 0.84 - min(e, 0.15), 0.84 + min(e, 0.15), a, b)
    o.luz(S(c, 1.0, 2.8))
    # porta-janela da sacada e o que se deixa nela
    _janela(o, S, c, 3.72, 1.35, 2.35, "cortina", luz=True)
    o.caixa("xale", S, c - 1.05, c - 0.35, 0.84, 0.93, 3.85, 4.58)
    o.caixa("xale", S, c - 1.05, c - 0.35, 0.70, 0.93, 4.54, 4.6)
    for u in (0.35, 0.52):                                             # meias secando
        o.caixa("linho", S, c + u, c + u + 0.1, 0.88, 0.92, 3.92, 4.57)
        o.caixa("linho", S, c + u, c + u + 0.17, 0.88, 0.92, 3.86, 3.95)
    for u in (-1.2, 1.15):
        q = S(c + u, 0.3, 0)
        cilindro(o.bm("barro"), q.x, q.y, 3.62, 3.9, 0.12, 0.16, seg=8)
        cilindro(o.bm("planta"), q.x, q.y, 3.88, 4.3, 0.2, 0.1, seg=7)

    # face leste
    for pos, z, modo in ((1.4, 1.2, "tapada"), (4.6, 1.2, "tapada"), (1.4, 4.5, "cortina"), (3.4, 4.5, "apagada"), (5.4, 4.5, "cortina")):
        _janela(o, E, pos, z, 0.95, 1.75, modo, rng=rng, luz=z > 4 and modo == "cortina")

    # mansarda, trapeiras, cresta de ferro e chaminés
    _mansarda(o, x0 + 0.1, x1 - 0.1, y0 + 0.1, y1 - 0.1, z2 + 0.14, z3, 0.95)
    for u, modo in ((p["salientes"][0], "cortina"), (c, "apagada"), (p["salientes"][1], "cortina")):
        _trapeira(o, S, u, z2 + 0.5, 1.15, 1.35, 1.0, modo, luz=modo == "cortina")
    for u, modo in ((1.9, "apagada"), (5.0, "cortina")):
        _trapeira(o, E, u, z2 + 0.5, 1.05, 1.35, 1.0, modo)
    r = 0.98
    for P, comp in ((S, L), (E, D)):
        _grade(o, P, [(r, -r), (comp - r, -r)], z3 + 0.12, 0.34)
    _chamine(o, x0 + 1.3, x0 + 1.95, y1 - 3.2, y1 - 1.6, z3 - 0.4, 11.0, 3)
    _chamine(o, x1 - 2.1, x1 - 1.45, y1 - 3.2, y1 - 1.6, z3 - 0.4, 11.0, 3)
    # condutor de água
    o.caixa("ferro", E, 0.3, 0.42, 0.0, 0.12, 0.0, z2 - 0.1)
    return o.fechar()


# ----------------------------------------------------------------------------- a casa comum

def _roupa(o, P, n, peca, u, z, m):
    """Uma peça pendurada em z (corda), a partir de u. Devolve a largura."""
    b = lambda a0, a1, za, zb: o.caixa(m, P, u + a0, u + a1, n - 0.02, n + 0.02, z - zb, z - za)
    if peca == "camisa":
        b(0.16, 0.62, 0.0, 0.8), b(0.0, 0.17, 0.04, 0.5), b(0.61, 0.78, 0.04, 0.42)
        return 0.78
    if peca == "calca":
        b(0.0, 0.46, 0.0, 0.3), b(0.0, 0.2, 0.3, 0.98), b(0.26, 0.46, 0.3, 0.92)
        return 0.46
    if peca == "meia":
        b(0.0, 0.11, 0.0, 0.42), b(0.0, 0.18, 0.36, 0.46)
        return 0.18
    b(0.0, 0.95, 0.0, 0.88)      # lençol
    return 0.95


def _geminada(p):
    M = _materiais()
    o = Obra(M)
    rng = random.Random(p.get("semente", 1))
    x0, x1, y0, y1 = _corpo(p)
    S, E = _sistema("S", x0, x1, y0, y1), _sistema("E", x0, x1, y0, y1)
    L, D = x1 - x0, y1 - y0
    m = p.get("tijolo", "tijolo")
    beiral, cume = p["beiral"], p["altura"]
    h = (beiral - 0.25) / 3
    ym = (y0 + y1) / 2
    _bm_caixa(o.bm("base"), x0 - 0.04, x1 + 0.04, y0 - 0.04, y1 + 0.04, 0.0, 0.25)
    _bm_caixa(o.bm(m), x0, x1, y0, y1, 0.25, beiral)
    # empenas e muros corta-fogo, mais altos que o telhado
    for a, b in ((x0, x0 + 0.24), (x1 - 0.24, x1)):
        perfil = [(y0 - 0.05, beiral - 0.15), (y0 - 0.05, beiral + 0.22), (ym, cume + 0.12), (y1, beiral + 0.22), (y1, beiral - 0.15)]
        o.solido(m, [Vector((a, y, z)) for y, z in perfil], [Vector((b, y, z)) for y, z in perfil])
        for (ya, za), (yb, zb) in ((perfil[1], perfil[2]), (perfil[2], perfil[3])):
            o.solido("pedra", [Vector((a - 0.03, ya, za)), Vector((a - 0.03, yb, zb)), Vector((a - 0.03, yb, zb + 0.08)), Vector((a - 0.03, ya, za + 0.08))],
                     [Vector((b + 0.03, ya, za)), Vector((b + 0.03, yb, zb)), Vector((b + 0.03, yb, zb + 0.08)), Vector((b + 0.03, ya, za + 0.08))])
    # as duas águas de lousa, com remendo de chapa e falhas
    inc = (cume - beiral) / (ym - y0)
    zt = lambda y: beiral + inc * ((y - y0) if y <= ym else (y1 - y))
    xa, xb = x0 + 0.24, x1 - 0.24
    for ya, yb in ((y0 - 0.2, ym), (y1 + 0.1, ym)):
        o.solido("lousa", [Vector((xa, ya, zt(ya))), Vector((xa, yb, zt(yb))), Vector((xa, yb, zt(yb) - 0.12)), Vector((xa, ya, zt(ya) - 0.12))],
                 [Vector((xb, ya, zt(ya))), Vector((xb, yb, zt(yb))), Vector((xb, yb, zt(yb) - 0.12)), Vector((xb, ya, zt(ya) - 0.12))])
    _bm_caixa(o.bm("pedra"), xa, xb, ym - 0.1, ym + 0.1, cume - 0.05, cume + 0.07)

    def remendo(mat, u, v, lu, lv, e):
        q = [(x0 + u, y0 + v), (x0 + u + lu, y0 + v), (x0 + u + lu, y0 + v + lv), (x0 + u, y0 + v + lv)]
        o.solido(mat, [Vector((x, y, zt(y))) for x, y in q], [Vector((x, y, zt(y) + e)) for x, y in q])
    remendo("chapa", 2.7, 0.55, 1.15, 0.95, 0.04)
    for u, v, lu, lv in ((0.8, 1.5, 0.42, 0.2), (1.05, 1.3, 0.3, 0.2), (2.0, 0.35, 0.25, 0.2), (1.7, 2.1, 0.3, 0.17)):
        remendo("vazio", u, v, lu, lv, 0.012)
    # beiral: calha e condutor
    o.caixa("ferro", S, 0.0, L, 0.14, 0.28, beiral - 0.2, beiral - 0.08)
    o.caixa("ferro", S, 0.1, 0.2, 0.0, 0.1, 0.0, beiral - 0.12)
    for z in (1.2, 3.4, 5.6):
        o.caixa("ferro", S, 0.06, 0.24, 0.0, 0.12, z, z + 0.08)
    for k in (1, 2):
        for P, comp in ((S, L), (E, D)):
            o.caixa("tijolo", P, 0.0, comp, 0.0, 0.05, 0.25 + k * h - 0.07, 0.25 + k * h + 0.07)
    _recozidos("recozidos", [(S, 0.0, L, 0.4, lambda u: beiral - 0.3), (E, 0.0, D, 0.4, lambda u: beiral - 0.1)], 34, M, rng, p.get("fuligem", 0.5))

    # porta: três tábuas, bandeira de vidro, degrau gasto e bem esfregado
    c = p["porta"]["pos"]
    o.plano("porta", S, [(c - 0.45, 0.2), (c + 0.45, 0.2), (c + 0.45, 2.1), (c - 0.45, 2.1)], 0.008)
    o.plano("gas", S, [(c - 0.45, 2.16), (c + 0.45, 2.16), (c + 0.45, 2.42), (c - 0.45, 2.42)], 0.018)
    for u in (-0.52, 0.45):
        o.caixa("pintura", S, c + u, c + u + 0.07, 0.0, 0.06, 0.1, 2.45)
    for z in (2.1, 2.42):
        o.caixa("pintura", S, c - 0.52, c + 0.52, 0.0, 0.06, z, z + 0.07)
    o.caixa("pedra", S, c - 0.62, c + 0.62, -0.01, 0.07, 2.49, 2.63)
    for z in (0.55, 1.55):
        o.caixa("ferro", S, c - 0.42, c + 0.2, 0.0, 0.03, z, z + 0.07)
    o.caixa("latao", S, c + 0.28, c + 0.34, 0.0, 0.07, 1.08, 1.16)
    o.caixa("pedra", S, c - 0.6, c + 0.6, 0.0, 0.32, 0.0, 0.2)
    o.luz(S(c, 0.6, 2.2))

    lj, aj = p.get("janela", [0.85, 1.3])
    for face, pos, k, modo in p["janelas"]:
        _janela(o, S if face == "S" else E, pos, 0.25 + k * h + 0.72, lj, aj, modo, rng=rng, luz=modo in ("gas", "cortina"))

    if p.get("colchao"):         # o colchão tomando ar no peitoril
        pos, k = p["colchao"]
        z = 0.25 + k * h + 0.72
        o.caixa("linho", S, pos - 0.36, pos + 0.36, 0.0, 0.24, z, z + 0.16)
        o.caixa("linho", S, pos - 0.36, pos + 0.36, 0.13, 0.26, z - 0.62, z + 0.14)
        for u in (-0.24, -0.04, 0.16):
            o.caixa("azul", S, pos + u, pos + u + 0.05, 0.255, 0.268, z - 0.61, z + 0.13)
    for v in p.get("varal", []):
        de, ate, z, n = v["de"], v["ate"], v["z"], v.get("n", 0.42)
        _dentro(p, [S(de, n + 0.03, 0), S(ate, n + 0.03, 0)])
        for u in (de, ate):
            o.caixa("ferro", S, u - 0.025, u + 0.025, 0.0, n + 0.04, z - 0.02, z + 0.03)
            o.linha("ferro", S(u, 0.0, z - 0.4), S(u, n, z), 0.045)
        q = v.get("queda", 0.16)
        zc = lambda u: z - q * 4 * ((u - de) / (ate - de)) * (1 - (u - de) / (ate - de))
        for k in range(10):
            a, b = de + (ate - de) * k / 10, de + (ate - de) * (k + 1) / 10
            o.linha("linho", S(a, n, zc(a)), S(b, n, zc(b)), 0.025)
        u = de + 0.14
        for peca, mat in v["pecas"]:
            u += _roupa(o, S, n, peca, u, zc(u + 0.25), mat) + 0.07
        if u > ate:
            raise RuntimeError("%s: roupa demais no varal (%.2f > %.2f)" % (p["id"], u, ate))
    # ao pé da parede: balde e escova de esfregar o degrau
    for u in p.get("baldes", []):
        q = S(u, 0.3, 0)
        cilindro(o.bm("chapa"), q.x, q.y, 0.0, 0.34, 0.13, 0.18)
        cilindro(o.bm("apagado"), q.x, q.y, 0.3, 0.345, 0.15, 0.15)
    _chamine(o, x1 - 0.62, x1 - 0.02, ym - 0.2, ym + 1.35, cume - 1.2, cume + 0.95, 4, m)
    return o.fechar()


def construir(p):
    return {"sobrado": _sobrado, "geminada": _geminada}[p["forma"]](p)
