"""Fachadas próprias da Rua das Lanternas (D-235). Convenções de `predio_caldris.py`: pegada centrada na
origem, x para leste, y do jogo para o sul (no Blender Y = -y), faces visíveis S e E, `P(u, n, z)` por face.

Formas (campo `forma` da ficha):
  sobrado    a Casa de Dona Celeste: térreo de reboco gasto, tijolo em cima, mansarda de lousa com
             trapeiras, duas janelas salientes de dois andares, pórtico com sacada e lanterna rosada
  geminada   casa comum: andares baixos, telhado de duas águas, chaminé de quatro bocas e o que a distingue
             das outras: `varal`, `colchao`, `andaime`, `porao`, `loja`, `poste_barbeiro`, `bolas`, `placa_cama`,
             `caixa_dagua`; janelas uma a uma (`janelas`) ou por `grade: {S: [pos], E: [pos], modos: [...]}`
  banhos     os banhos públicos: térreo largo de azulejo, janelas em arco embaçadas, claraboia, chaminé alta
  teatro     o Coreto: fachada azul gasta com frontão, marquise de bicos de gás, cartazes, torre do palco

Janela: modo "cortina" (pano fechado; acende rosado), "gas" (acende na cor do gás), "apagada",
"tapada" (tábuas), "murada" (tijolo no vão), "manta" (cobertor no lugar da cortina) ou "trapo" (um vidro
quebrado, com pano enfiado).
"""
import math
import random

import bmesh
from mathutils import Matrix, Vector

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
        "murado": mt("cn_murado", "tijolo", k=0.6, textura="tijolo_caldris.png", escala=0.5, oa=0.9, tons=[0, 1], linhas=False),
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
                          tons=[0, 2]),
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
        "azulejo": mt("cn_azulejo", "agua", k=0.35, textura="lajota.png", escala=0.9, oa=0.9, tons=[1, 3], linhas=False),
        "azul_gasto": mt("cn_azul_gasto", "tecido_azul", k=0.5, textura="reboco.png", escala=0.45, oa=1.0,
                         tons=[1, 3], linhas=False, escala2=0.09, peso2=0.4),
        "embacado": mt("cn_embacado", "agua", k=0.5, ruido=2.0, emissivo=True, contorno=False, linhas=False,
                       rampa_brilho="luz_gas"),
        "manta": mt("cn_manta", "tecido_marrom", k=0.4, ruido=5.0, oa=0.6, linhas=False, tons=[1, 4]),
        "papel": mt("cn_papel", "linho", k=0.3, ruido=7.0, oa=0.7, tons=[0, 4]),
        "vermelho": mt("cn_vermelho", "tecido_vermelho", k=0.2, oa=0.7, tons=[1, 3]),
        "vazio": mt("cn_vazio", "quase_preto", k=0.0, oa=0.0, linhas=False, contorno=False),
        # D-256: paredes e telhado que quebram o roxo do tijolo (campos `tijolo`, `cinta` e `telhado` da ficha)
        "cal": mt("cn_cal", "reboco", k=0.45, textura="reboco.png", escala=0.45, oa=1.0, tons=[1, 3],
                  linhas=False, escala2=0.09, peso2=0.4),
        "ocre": mt("cn_ocre", "terra_seca", k=0.45, textura="reboco.png", escala=0.45, oa=1.0, tons=[1, 4],
                   linhas=False, escala2=0.09, peso2=0.4),
        "verde": mt("cn_verde", "tecido_oliva", k=0.45, textura="reboco.png", escala=0.45, oa=1.0, tons=[2, 4],
                    linhas=False, escala2=0.09, peso2=0.4, luz_min=0.1),
        "zinco": mt("cn_zinco", "ferrugem", k=0.5, textura="chapa.png", escala=0.3, oa=0.9, tons=[0, 2]),
        "telha": mt("cn_telha", "ferrugem", k=0.8, textura="lousa.png", escala=0.75, oa=1.0, tons=[0, 3], linhas=False),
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
    if modo == "murada":
        o.caixa("murado", P, pos - h, pos + h, -0.01, 0.012, z, z1)
        o.caixa(moldura or "pedra", P, pos - h - 0.1, pos + h + 0.1, -0.01, 0.07, z1, z1 + 0.15)
        o.caixa(moldura or "pedra", P, pos - h - 0.08, pos + h + 0.08, -0.01, 0.13, z - 0.09, z)
        return
    ret = [(pos - h, z), (pos + h, z), (pos + h, z1), (pos - h, z1)]
    o.plano({"cortina": "cortina", "gas": "gas"}.get(modo, "apagado"), P, ret, 0.018)
    if modo == "manta":          # acende só por cima e pelo lado
        o.plano("gas", P, ret, 0.019)
        o.plano("manta", P, [(pos - h, z), (pos + h - 0.1, z), (pos + h - 0.14, z1 - 0.2), (pos - h, z1 - 0.12)], 0.022)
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
    if luz and modo in ("cortina", "gas", "manta"):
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


def _porta_comum(o, face, c, dz):
    """Porta de tábuas com bandeira acesa; dz sobe a soleira (casa com porão) e ganha degraus."""
    def S(u, n, z):
        return face(u, n, z + dz - 0.2)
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
    n = max(1, round(dz / 0.24))
    for k in range(n):
        o.caixa("pedra", face, c - 0.6, c + 0.6, 0.0, 0.3 if n == 1 else 0.54 * (k + 1) / n, 0.0 if k == n - 1 else dz * (n - 1 - k - 1) / n, dz * (n - k) / n)
    o.luz(S(c, 0.6, 2.2))


def _loja(o, S, a):
    """Frente de loja: madeira pintada, vidro aceso, tabuleta sem letra. a: {pos, largura, alto, coisas, grade}."""
    c, h, z0, z1 = a["pos"], a["largura"] / 2, 0.62, a.get("alto", 2.35)
    m = a.get("madeira", "pintura")
    o.caixa(m, S, c - h - 0.1, c + h + 0.1, 0.0, 0.1, 0.05, z0)
    o.plano("gas", S, [(c - h, z0), (c + h, z0), (c + h, z1), (c - h, z1)], 0.018)
    o.caixa(m, S, c - h - 0.15, c + h + 0.15, 0.0, 0.16, z1, z1 + 0.5)
    o.caixa("latao", S, c - h * 0.75, c + h * 0.75, 0.16, 0.18, z1 + 0.22, z1 + 0.27)
    o.caixa("pedra", S, c - h - 0.2, c + h + 0.2, 0.0, 0.24, z1 + 0.5, z1 + 0.58)
    n = max(2, round(a["largura"] / 0.62))
    for k in range(n + 1):
        u = c - h + 2 * h * k / n
        e = 0.06 if k in (0, n) else 0.025
        o.caixa(m, S, u - e, u + e, 0.0, 0.08, z0, z1)
    r = random.Random(7)
    for z in ((z0 + 0.02, z0 + 0.85) if a.get("coisas") == "penhor" else (z0 + 0.02,)):     # silhuetas na vitrine
        if z > z0 + 0.1:
            o.caixa("vazio", S, c - h, c + h, 0.02, 0.024, z - 0.04, z)
        u = c - h + 0.12
        while u < c + h - 0.3:
            w, alt = r.uniform(0.1, 0.26), r.uniform(0.14, 0.42)
            o.caixa("vazio", S, u, u + w, 0.02, 0.024, z, z + alt)
            o.caixa("vazio", S, u + w * 0.3, u + w * 0.7, 0.02, 0.024, z + alt, z + alt + 0.09)
            u += w + r.uniform(0.08, 0.2)
    if a.get("grade"):
        for k in range(int(a["largura"] / 0.2)):
            u = c - h + 0.1 + k * 0.2
            o.caixa("ferro", S, u - 0.012, u + 0.012, 0.1, 0.125, z0, z1)
        for z in (z0 + 0.35, z1 - 0.3):
            o.caixa("ferro", S, c - h, c + h, 0.1, 0.13, z, z + 0.04)
    o.luz(S(c, 0.8, 1.5))


def _lampiao(o, S, u, z, m="gas"):
    o.caixa("ferro", S, u - 0.02, u + 0.02, 0.0, 0.34, z + 0.36, z + 0.4)
    o.caixa(m, S, u - 0.1, u + 0.1, 0.2, 0.4, z, z + 0.3)
    o.caixa("ferro", S, u - 0.13, u + 0.13, 0.17, 0.43, z + 0.3, z + 0.36)
    o.caixa("ferro", S, u - 0.11, u + 0.11, 0.19, 0.41, z - 0.05, z)
    o.luz(S(u, 0.7, z))


def _acrescimos(o, p, S, L, h, b0, beiral):
    """O que distingue uma casa comum da outra."""
    if p.get("loja"):
        for a in p["loja"] if isinstance(p["loja"], list) else [p["loja"]]:
            _loja(o, S, a)
    if p.get("lampiao"):
        _lampiao(o, S, *p["lampiao"])
    if p.get("andaime"):
        a = p["andaime"]
        _dentro(p, [S(a["de"], 0.5, 0), S(a["ate"], 0.5, 0)])
        o.caixa("tijolo_q", S, a["de"] + 0.3, a["ate"] - 0.7, 0.0, 0.008, b0 + h + 0.3, beiral - 0.5)     # o pano de parede novo
        n = 4
        for k in range(n):
            u = a["de"] + (a["ate"] - a["de"]) * k / (n - 1)
            o.linha("tabua", S(u, 0.47, 0.0), S(u + 0.04, 0.47, beiral + 0.5), 0.09)
        for z in a["pisos"]:
            o.caixa("tabua", S, a["de"] - 0.1, a["ate"] + 0.1, 0.1, 0.52, z, z + 0.06)
            o.linha("tabua", S(a["de"] - 0.1, 0.49, z + 0.8), S(a["ate"] + 0.1, 0.49, z + 0.8), 0.06)
            for k in range(3):
                o.caixa("tijolo_q", S, a["de"] + 0.5 + k * 0.02, a["de"] + 0.95 - k * 0.05, 0.2, 0.42, z + 0.06 + k * 0.09, z + 0.14 + k * 0.09)
        o.linha("tabua", S(a["de"], 0.5, a["pisos"][0]), S(a["ate"], 0.5, a["pisos"][-1]), 0.06)
        u0, u1, zt = a["ate"] - 0.95, a["ate"] - 0.55, a["pisos"][0] + 0.7                                  # a escada de mão
        for du in (0.0, 0.32):
            o.linha("tabua", S(u0 + du, 0.53, 0.0), S(u0 + du + 0.1, 0.5, zt), 0.06)
        for k in range(1, int(zt / 0.3)):
            o.caixa("tabua", S, u0 + 0.03 * k * 0.3, u0 + 0.34 + 0.03 * k * 0.3, 0.49, 0.53, k * 0.3, k * 0.3 + 0.05)
    for u in p.get("porao", []):         # janelinha do porão, no nível da rua, com grade
        o.plano("gas", S, [(u - 0.42, 0.16), (u + 0.42, 0.16), (u + 0.42, 0.62), (u - 0.42, 0.62)], 0.055)
        for k in range(6):
            o.caixa("ferro", S, u - 0.4 + k * 0.16 - 0.015, u - 0.4 + k * 0.16 + 0.015, 0.05, 0.08, 0.14, 0.64)
        o.caixa("pedra", S, u - 0.52, u + 0.52, 0.0, 0.1, 0.64, 0.74)
        o.luz(S(u, 0.7, 0.3))
    if p.get("aviso"):                   # papel de interdição pregado
        u, z = p["aviso"]
        o.caixa("papel", S, u, u + 0.34, 0.0, 0.05, z, z + 0.46)
        for k in range(3):
            o.caixa("vazio", S, u + 0.06, u + 0.28, 0.05, 0.054, z + 0.1 + k * 0.1, z + 0.13 + k * 0.1)
    if p.get("poste_barbeiro"):
        u, z = p["poste_barbeiro"]
        o.caixa("ferro", S, u - 0.02, u + 0.02, 0.0, 0.3, z + 1.18, z + 1.22)
        q = S(u, 0.3, 0)
        for k in range(9):               # listras: linho e vermelho
            cilindro(o.bm(("linho", "vermelho", "linho", "azul")[k % 4]), q.x, q.y, z + k * 0.12, z + (k + 1) * 0.12, 0.1, 0.1, seg=10)
        for a, b in ((-0.12, 0.0), (1.08, 1.2)):
            cilindro(o.bm("latao"), q.x, q.y, z + a, z + b, 0.13, 0.13, seg=10)
    if p.get("bolas"):                   # as três bolas da casa de penhores
        u, z = p["bolas"]
        o.linha("ferro", S(u, 0.0, z + 0.5), S(u, 0.52, z + 0.42), 0.06)
        o.linha("ferro", S(u, 0.0, z + 0.85), S(u, 0.4, z + 0.46), 0.04)
        for du, n, dz in ((-0.24, 0.4, 0.16), (0.24, 0.4, 0.16), (0.0, 0.4, -0.16)):
            c = S(u + du, n, z + dz)
            bmesh.ops.create_icosphere(o.bm("latao"), subdivisions=2, radius=0.17, matrix=Matrix.Translation(c))
            o.linha("ferro", c, S(u + du * 0.4, n, z + 0.45), 0.03)
    if p.get("placa_cama"):              # a tabuleta da pensão: uma cama de ferro pintada
        u, z = p["placa_cama"]
        o.caixa("tabua", S, u - 0.95, u + 0.95, 0.0, 0.08, z, z + 0.85)
        for a, b, c, d in ((-0.7, -0.62, 0.14, 0.7), (0.62, 0.7, 0.14, 0.52), (-0.7, 0.7, 0.26, 0.4), (-0.56, -0.24, 0.4, 0.52)):
            o.caixa("linho", S, u + a, u + b, 0.08, 0.095, z + c, z + d)
    for u, k in p.get("botas", []):      # botas secando no peitoril
        z = b0 + k * h + (h - p.get("janela", [0.85, 1.3])[1]) * 0.62
        for du in (-0.2, 0.02):
            o.caixa("porta", S, u + du, u + du + 0.12, 0.02, 0.13, z, z + 0.26)
            o.caixa("porta", S, u + du, u + du + 0.12, 0.02, 0.2, z, z + 0.09)
    if p.get("caixa_dagua"):
        x, y, z = p["caixa_dagua"]
        for a in (-0.4, 0.4):
            for b in (-0.4, 0.4):
                _bm_caixa(o.bm("ferro"), x + a - 0.04, x + a + 0.04, -y + b - 0.04, -y + b + 0.04, z - 1.4, z)
        cilindro(o.bm("tabua"), x, -y, z, z + 1.1, 0.62, 0.58, seg=12)
        cilindro(o.bm("ferro"), x, -y, z + 0.3, z + 0.36, 0.63, 0.63, seg=12)
        cilindro(o.bm("chapa"), x, -y, z + 1.1, z + 1.4, 0.66, 0.05, seg=12)


def _arco(c, h, z0, za, n=10):
    """Vão em arco pleno: base em z0, arranque em za."""
    return [(c - h, z0), (c + h, z0)] + [(c + h * math.cos(math.pi * k / n), za + h * math.sin(math.pi * k / n)) for k in range(n + 1)]


def _vao_arco(o, P, c, h, z0, za, m, moldura="pedra", raios=4, luz=False):
    o.plano(moldura, P, _arco(c, h + 0.16, z0 - 0.02, za), 0.02)
    o.plano(m, P, _arco(c, h, z0, za), 0.035)
    for k in range(1, raios):
        a = math.pi * k / raios
        o.linha("pintura", P(c, 0.05, za), P(c + h * math.cos(a), 0.05, za + h * math.sin(a)), 0.045)
    o.caixa("pintura", P, c - h, c + h, 0.03, 0.07, za - 0.03, za + 0.03)
    for u in (c - h / 3, c + h / 3):
        o.caixa("pintura", P, u - 0.02, u + 0.02, 0.03, 0.06, z0, za)
    o.caixa(moldura, P, c - h - 0.2, c + h + 0.2, 0.0, 0.14, z0 - 0.12, z0)
    if luz:
        o.luz(P(c, 0.7, za))


def _banhos(p):
    M = _materiais()
    o = Obra(M)
    x0, x1, y0, y1 = _corpo(p)
    S, E = _sistema("S", x0, x1, y0, y1), _sistema("E", x0, x1, y0, y1)
    L, D, c = x1 - x0, y1 - y0, p["porta"]["pos"]
    top = 4.9
    cx = lambda m, e, a, b: _bm_caixa(o.bm(m), x0 - e, x1 + e, y0 - e, y1 + e, a, b)
    cx("base", 0.05, 0.0, 0.35)
    cx("azulejo", 0.0, 0.35, 2.0)
    cx("linho", 0.02, 2.0, 2.14)
    cx("tijolo", 0.0, 2.14, top)
    cx("pedra", 0.12, top - 0.1, top + 0.16)
    # telhado de quatro águas com claraboia
    def ret(r, z):
        return [Vector((x0 + r, y0 + r, z)), Vector((x1 - r, y0 + r, z)), Vector((x1 - r, y1 - r, z)), Vector((x0 + r, y1 - r, z))]
    o.solido("lousa", ret(0.05, top + 0.16), ret(2.3, 6.35))
    a, b, e, f = x0 + 2.35, x1 - 2.35, y0 + 2.4, y1 - 2.4
    _bm_caixa(o.bm("pintura"), a, b, e, f, 6.1, 6.55)
    _bm_caixa(o.bm("embacado"), a + 0.06, b - 0.06, e + 0.06, f - 0.06, 6.55, 7.0)
    ym = (e + f) / 2
    o.solido("chapa", [Vector((a - 0.1, e - 0.12, 7.0)), Vector((a - 0.1, f + 0.12, 7.0)), Vector((a - 0.1, ym, 7.42))],
             [Vector((b + 0.1, e - 0.12, 7.0)), Vector((b + 0.1, f + 0.12, 7.0)), Vector((b + 0.1, ym, 7.42))])
    n = 9
    for k in range(n + 1):
        u = a + (b - a) * k / n
        _bm_caixa(o.bm("pintura"), u - 0.03, u + 0.03, e, f, 6.55, 7.0)
    o.fumaca((a + b) / 2, ym, 7.5)
    # entrada: arco, frontãozinho, degraus, dois lampiões
    o.caixa("pedra", S, c - 1.25, c + 1.25, 0.0, 0.2, 0.0, 4.35)
    P = lambda u, n, z: S(u, n + 0.2, z)
    o.solido("pedra", [P(c - 1.45, -0.2, 4.35), P(c + 1.45, -0.2, 4.35), P(c, -0.2, 5.35)], [P(c - 1.45, 0.12, 4.35), P(c + 1.45, 0.12, 4.35), P(c, 0.12, 5.35)])
    o.plano("azulejo", P, [(c - 0.95, 4.47), (c + 0.95, 4.47), (c, 5.1)], 0.13)
    o.plano("embacado", P, _arco(c, 0.85, 2.6, 2.75), 0.015)
    for k in range(1, 5):
        q = math.pi * k / 5
        o.linha("pintura", P(c, 0.03, 2.75), P(c + 0.85 * math.cos(q), 0.03, 2.75 + 0.85 * math.sin(q)), 0.05)
    o.plano("porta", P, [(c - 0.85, 0.35), (c + 0.85, 0.35), (c + 0.85, 2.6), (c - 0.85, 2.6)], 0.012)
    o.caixa("pintura", P, c - 0.95, c + 0.95, 0.0, 0.08, 2.58, 2.72)
    o.caixa("vazio", P, c - 0.02, c + 0.02, 0.0, 0.03, 0.35, 2.58)
    for s in (-1, 1):
        o.caixa("latao", P, c + s * 0.12 - 0.03, c + s * 0.12 + 0.03, 0.0, 0.1, 1.2, 1.55)
        for za, zb in ((0.5, 1.15), (1.65, 2.45)):
            o.caixa("pintura", P, c + s * 0.45 - 0.26, c + s * 0.45 + 0.26, 0.0, 0.04, za, zb)
        _lampiao(o, S, c + s * 1.55, 2.3)
    for k in range(2):
        o.caixa("pedra", S, c - 1.3 + k * 0.1, c + 1.3 - k * 0.1, 0.0, 0.66 - k * 0.22, k * 0.17, (k + 1) * 0.17)
    for u in p["arcos"]:
        _vao_arco(o, S, u, 0.72, 2.3, 3.45, "embacado", luz=True)
        o.caixa("latao", S, u - 0.3, u + 0.3, 0.0, 0.03, 1.2, 1.5)     # respiro de latão no azulejo
    for u in (1.4, 3.5, 5.6):
        _vao_arco(o, E, u, 0.7, 2.3, 3.45, "embacado")
    # os canos de vapor na parede e a chaminé da caldeira
    for z, e in ((1.0, 0.08), (1.35, 0.06)):
        o.caixa("latao", E, 0.3, D - 0.3, 0.02, 0.02 + e * 2, z, z + e * 2)
    q = (x1 - 1.0, y1 - 1.0)
    for z0, z1, r0, r1, m in ((4.6, 9.2, 0.58, 0.42, "tijolo"), (9.2, 9.45, 0.52, 0.52, "pedra"), (6.6, 6.72, 0.55, 0.55, "ferro"), (8.0, 8.12, 0.5, 0.5, "ferro")):
        cilindro(o.bm(m), q[0], q[1], z0, z1, r0, r1, seg=12)
    cilindro(o.bm("vazio"), q[0], q[1], 9.44, 9.47, 0.34, 0.34, seg=12)
    o.fumaca(q[0], q[1], 9.5)
    return o.fechar()


def _teatro(p):
    M = _materiais()
    o = Obra(M)
    rng = random.Random(p.get("semente", 1))
    x0, x1, y0, y1 = _corpo(p)
    S, E = _sistema("S", x0, x1, y0, y1), _sistema("E", x0, x1, y0, y1)
    L, D, c = x1 - x0, y1 - y0, p["porta"]["pos"]
    beiral, frente = 7.6, 8.3
    _bm_caixa(o.bm("base"), x0 - 0.05, x1 + 0.05, y0 - 0.05, y1 + 0.05, 0.0, 0.35)
    _bm_caixa(o.bm("tijolo"), x0, x1, y0 + 0.5, y1, 0.35, beiral)
    _bm_caixa(o.bm("reboco"), x0, x1, y0, y0 + 0.5, 0.35, 3.7)
    _bm_caixa(o.bm("azul_gasto"), x0, x1, y0, y0 + 0.5, 3.7, frente)
    # telhado de duas águas (cumeeira norte-sul) e a torre do palco ao fundo
    xm = (x0 + x1) / 2
    tri = lambda y: [Vector((x0 - 0.1, y, beiral)), Vector((x1 + 0.1, y, beiral)), Vector((xm, y, 10.1))]
    o.solido("lousa", tri(y0 + 0.5), tri(y1 - 2.4))
    _bm_caixa(o.bm("tijolo"), x0 + 1.6, x1 - 1.6, y1 - 2.9, y1, beiral, 11.7)
    _bm_caixa(o.bm("pedra"), x0 + 1.5, x1 - 1.5, y1 - 3.0, y1 + 0.02, 11.7, 11.9)
    _bm_caixa(o.bm("chapa"), x0 + 1.8, x1 - 1.8, y1 - 2.7, y1 - 0.2, 11.86, 11.94)
    for z in (0.95, 1.7, 2.45, 3.2):
        o.caixa("vazio", S, 0.0, L, 0.0, 0.004, z, z + 0.03)
    o.caixa("pedra", S, 0.0, L, 0.0, 0.14, 3.62, 3.82)
    o.caixa("pedra", S, -0.1, L + 0.1, 0.0, 0.26, frente - 0.16, frente + 0.08)
    for k in range(int(L / 0.4)):
        o.caixa("pedra", S, 0.12 + k * 0.4, 0.32 + k * 0.4, 0.0, 0.2, frente - 0.34, frente - 0.16)
    # frontão em curva, com a rosácea acesa
    pts = [(c - 3.4, frente)] + [(c + 3.4 * math.cos(a), frente + 0.5 + 2.35 * math.sin(a)) for a in (math.pi * (1 - k / 16) for k in range(17))] + [(c + 3.4, frente)]
    o.solido("azul_gasto", [S(u, 0.0, z) for u, z in pts], [S(u, -0.45, z) for u, z in pts])
    for (ua, za), (ub, zb) in zip(pts[1:-1], pts[2:-1]):
        o.linha("pedra", S(ua, -0.12, za), S(ub, -0.12, zb), 0.26)
    disco = lambda r, n=18: [(c + r * math.cos(2 * math.pi * k / n), frente + 1.35 + r * math.sin(2 * math.pi * k / n)) for k in range(n)]
    o.plano("latao", S, disco(0.86), 0.015)
    o.plano("gas", S, disco(0.7), 0.03)
    for k in range(4):
        a = math.pi * k / 4
        o.linha("pintura", S(c - 0.7 * math.cos(a), 0.045, frente + 1.35 - 0.7 * math.sin(a)), S(c + 0.7 * math.cos(a), 0.045, frente + 1.35 + 0.7 * math.sin(a)), 0.05)
    o.luz(S(c, 0.8, frente + 1.3))
    for s in (-1, 1):                                                  # duas máscaras de latão: uma ri, outra não
        u, z = c + s * 1.85, frente + 1.0
        o.plano("latao", S, [(u - 0.34, z + 0.4), (u - 0.28, z - 0.1), (u, z - 0.42), (u + 0.28, z - 0.1), (u + 0.34, z + 0.4)][::-1], 0.03)
        for du in (-0.14, 0.14):
            o.caixa("vazio", S, u + du - 0.07, u + du + 0.07, 0.03, 0.04, z + 0.1, z + 0.2)
        for du in (-0.13, 0.0, 0.13):
            dz = (0.05 if du else 0.0) * -s
            o.caixa("vazio", S, u + du - 0.07, u + du + 0.07, 0.03, 0.04, z - 0.16 + dz, z - 0.1 + dz)
    # andar nobre: pilastras e três janelas em arco com cortina
    for u in (0.3, 2.6, c - 2.05, c + 2.05, L - 2.6, L - 0.3):
        o.caixa("pedra", S, u - 0.2, u + 0.2, 0.0, 0.12, 3.82, frente - 0.34)
        o.caixa("latao", S, u - 0.24, u + 0.24, 0.0, 0.16, frente - 0.72, frente - 0.5)
    for du in (-1.3, 0.0, 1.3):
        _vao_arco(o, S, c + du, 0.5, 4.75, 6.3, "gas", raios=3, luz=du == 0)
        o.plano("vermelho", S, [(c + du - 0.5, 4.75), (c + du - 0.2, 4.75), (c + du - 0.36, 6.3), (c + du - 0.5, 6.3)], 0.042)
        o.plano("vermelho", S, [(c + du + 0.2, 4.75), (c + du + 0.5, 4.75), (c + du + 0.5, 6.3), (c + du + 0.36, 6.3)], 0.042)
    for u in (1.45, L - 1.45):
        _janela(o, S, u, 4.8, 1.0, 1.9, "gas" if u < c else "apagada")
    # térreo: três portas duplas, marquise com bicos de gás, cartazes, guichê
    for du in (-1.75, 0.0, 1.75):
        u = c + du
        o.caixa("pedra", S, u - 0.78, u + 0.78, 0.0, 0.06, 0.35, 2.95)
        o.plano("porta_vinho", S, [(u - 0.65, 0.35), (u + 0.65, 0.35), (u + 0.65, 2.3), (u - 0.65, 2.3)], 0.07)
        o.plano("gas", S, [(u - 0.65, 2.38), (u + 0.65, 2.38), (u + 0.65, 2.8), (u - 0.65, 2.8)], 0.07)
        o.caixa("vazio", S, u - 0.02, u + 0.02, 0.06, 0.09, 0.35, 2.3)
        for s in (-1, 1):
            o.caixa("gas", S, u + s * 0.34 - 0.18, u + s * 0.34 + 0.18, 0.06, 0.085, 1.35, 2.1)
            o.caixa("latao", S, u + s * 0.09 - 0.03, u + s * 0.09 + 0.03, 0.06, 0.13, 0.95, 1.3)
    for k in range(2):
        o.caixa("pedra", S, c - 2.9, c + 2.9, 0.0, 0.95 - k * 0.35, k * 0.17, (k + 1) * 0.17)
    _dentro(p, [S(c, 1.08, 0)])
    o.caixa("pintura", S, c - 3.0, c + 3.0, 0.0, 1.0, 3.08, 3.42)
    o.caixa("chapa", S, c - 2.95, c + 2.95, 0.0, 0.96, 3.42, 3.47)
    o.caixa("latao", S, c - 3.05, c + 3.05, 0.96, 1.04, 3.42, 3.5)
    for u in (c - 3.05, c + 2.97):
        o.caixa("latao", S, u, u + 0.08, 0.0, 1.04, 3.42, 3.5)
    for k in range(20):                                                # os bicos de gás na borda
        u = c - 2.85 + k * 0.3
        o.caixa("gas", S, u - 0.06, u + 0.06, 1.0, 1.07, 3.17, 3.31)
    for k in range(3):
        o.caixa("gas", S, c + 3.0, c + 3.06, 0.18 + k * 0.3, 0.3 + k * 0.3, 3.17, 3.31)
    for u in (c - 2.7, c + 2.7):
        o.linha("ferro", S(u, 0.95, 3.45), S(u, 0.05, 4.5), 0.05)
    o.luz(S(c - 1.6, 1.5, 2.7))
    o.luz(S(c + 1.6, 1.5, 2.7))
    for u, cor in ((1.0, "vermelho"), (2.25, "papel"), (L - 2.25, "azul")):
        o.caixa("latao", S, u - 0.46, u + 0.46, 0.0, 0.05, 1.0, 2.65)
        o.caixa(cor, S, u - 0.38, u + 0.38, 0.05, 0.06, 1.08, 2.57)
        m2 = "papel" if cor != "papel" else "vermelho"
        o.plano(m2, S, [(u + 0.2 * math.cos(2 * math.pi * k / 10), 2.1 + 0.22 * math.sin(2 * math.pi * k / 10)) for k in range(10)], 0.066)
        o.plano(m2, S, [(u - 0.28, 1.35), (u + 0.28, 1.35), (u + 0.12, 1.85), (u - 0.12, 1.85)], 0.066)
        o.caixa(m2, S, u - 0.28, u + 0.28, 0.06, 0.066, 1.17, 1.25)
    u = L - 1.0                                                        # guichê
    o.caixa("pintura", S, u - 0.5, u + 0.5, 0.0, 0.1, 0.9, 2.5)
    o.plano("gas", S, [(u - 0.34, 1.3), (u + 0.34, 1.3), (u + 0.34, 2.2), (u - 0.34, 2.2)], 0.11)
    for k in range(5):
        o.caixa("latao", S, u - 0.28 + k * 0.14 - 0.012, u - 0.28 + k * 0.14 + 0.012, 0.11, 0.13, 1.3, 2.2)
    o.caixa("pedra", S, u - 0.55, u + 0.55, 0.0, 0.28, 1.18, 1.28)
    _manchas(o, "tijolo_q", S, [(0.7, 6.4, 0.35, 0.5, 3), (L - 0.9, 4.4, 0.4, 0.3, 5), (c + 2.5, frente + 0.7, 0.3, 0.25, 8)])
    # face leste: tijolo, janelas altas e porta dos artistas
    _recozidos("recozidos", [(E, 0.5, D, 0.5, lambda u: beiral - 0.3)], 26, M, rng, 0.5)
    for u in (2.0, 4.0, 6.0):
        _janela(o, E, u, 5.0, 0.9, 1.5, rng.choice(["apagada", "tapada", "gas"]), rng=rng)
    for u in (1.4, 3.2, 5.0, 6.8):
        o.caixa("tijolo", E, u - 0.2, u + 0.2, 0.0, 0.16, 0.35, beiral - 0.4)
    o.plano("porta", E, [(3.7, 0.35), (4.6, 0.35), (4.6, 2.4), (3.7, 2.4)], 0.012)
    o.caixa("pedra", E, 3.6, 4.7, 0.0, 0.08, 2.4, 2.54)
    return o.fechar()


def _geminada(p):
    M = _materiais()
    o = Obra(M)
    rng = random.Random(p.get("semente", 1))
    x0, x1, y0, y1 = _corpo(p)
    S, E = _sistema("S", x0, x1, y0, y1), _sistema("E", x0, x1, y0, y1)
    L, D = x1 - x0, y1 - y0
    m = p.get("tijolo", "tijolo")
    cinta, telhado = p.get("cinta", "tijolo"), p.get("telhado", "lousa")
    beiral, cume = p["beiral"], p["altura"]
    b0, nand = p.get("base", 0.25), p.get("andares", 3)
    h = (beiral - b0) / nand
    ym = (y0 + y1) / 2
    _bm_caixa(o.bm("base"), x0 - 0.04, x1 + 0.04, y0 - 0.04, y1 + 0.04, 0.0, b0)
    _bm_caixa(o.bm(m), x0, x1, y0, y1, b0, beiral)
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
        o.solido(telhado, [Vector((xa, ya, zt(ya))), Vector((xa, yb, zt(yb))), Vector((xa, yb, zt(yb) - 0.12)), Vector((xa, ya, zt(ya) - 0.12))],
                 [Vector((xb, ya, zt(ya))), Vector((xb, yb, zt(yb))), Vector((xb, yb, zt(yb) - 0.12)), Vector((xb, ya, zt(ya) - 0.12))])
    _bm_caixa(o.bm("pedra"), xa, xb, ym - 0.1, ym + 0.1, cume - 0.05, cume + 0.07)

    def remendo(mat, u, v, lu, lv, e):
        q = [(x0 + u, y0 + v), (x0 + u + lu, y0 + v), (x0 + u + lu, y0 + v + lv), (x0 + u, y0 + v + lv)]
        o.solido(mat, [Vector((x, y, zt(y))) for x, y in q], [Vector((x, y, zt(y) + e)) for x, y in q])
    rt = random.Random(p.get("semente", 1) * 13 + 5)       # cada telhado com as suas falhas
    vm = ym - y0
    for _ in range(rt.choice([0, 1, 1, 2])):
        lu, lv = rt.uniform(0.6, 1.3), rt.uniform(0.5, 0.95)
        remendo("chapa", rt.uniform(0.4, L - 1.3 - lu), rt.uniform(0.2, vm - lv - 0.3), lu, lv, 0.04)
    for _ in range(rt.randint(1, 3)):
        u, v = rt.uniform(0.4, L - 1.4), rt.uniform(0.15, vm - 0.6)
        for k in range(rt.randint(1, 3)):
            remendo("vazio", u + 0.24 * k, v + 0.2 * (k % 2), rt.uniform(0.24, 0.42), 0.19, 0.012)
    # beiral: calha e condutor
    o.caixa("ferro", S, 0.0, L, 0.14, 0.28, beiral - 0.2, beiral - 0.08)
    o.caixa("ferro", S, 0.1, 0.2, 0.0, 0.1, 0.0, beiral - 0.12)
    for z in (1.2, 3.4, 5.6):
        o.caixa("ferro", S, 0.06, 0.24, 0.0, 0.12, z, z + 0.08)
    for k in range(1, nand):
        for P, comp in ((S, L), (E, D)):
            o.caixa(cinta, P, 0.0, comp, 0.0, 0.05, b0 + k * h - 0.07, b0 + k * h + 0.07)
    if p.get("descascado"):      # reboco caído, com o tijolo por baixo
        for P, comp, nome in ((S, L, "S"), (E, D, "E")):
            _manchas(o, "tijolo_q", P, [tuple(q[1:]) for q in p["descascado"] if q[0] == nome])
    else:
        _recozidos("recozidos", [(S, 0.0, L, b0 + 0.15, lambda u: beiral - 0.3), (E, 0.0, D, b0 + 0.15, lambda u: beiral - 0.1)], 34, M, rng, p.get("fuligem", 0.5))

    # porta: três tábuas, bandeira de vidro, degrau gasto e bem esfregado
    if p.get("porta"):
        _porta_comum(o, S, p["porta"]["pos"], b0 - 0.05)

    lj, aj = p.get("janela", [0.85, 1.3])
    lista = [tuple(j) for j in p.get("janelas", [])]
    g = p.get("grade", {})
    for face in ("S", "E"):
        for k in range(nand):
            for pos in g.get(face, []):
                if face == "S" and k == 0 and (p.get("loja") or (p.get("porta") and abs(pos - p["porta"]["pos"]) < 1.05)):
                    continue
                lista.append((face, pos, k, rng.choice(g["modos"])))
    for face, pos, k, modo in lista:
        _janela(o, S if face == "S" else E, pos, b0 + k * h + (h - aj) * 0.62, lj, aj, modo, rng=rng,
                luz=face == "S" and modo in ("gas", "cortina", "manta"))
    _acrescimos(o, p, S, L, h, b0, beiral)
    if p.get("colchao"):         # o colchão tomando ar no peitoril
        pos, k = p["colchao"]
        z = b0 + k * h + (h - aj) * 0.62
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
    if L > 5.5:
        _chamine(o, x0 + 0.02, x0 + 0.62, ym - 0.2, ym + 1.35, cume - 1.2, cume + 0.8, 4, m)
    return o.fechar()


def construir(p):
    return {"sobrado": _sobrado, "geminada": _geminada, "banhos": _banhos, "teatro": _teatro}[p["forma"]](p)
