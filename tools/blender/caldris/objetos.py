"""Objetos de rua do Fundo de Fornal (F2-03): poste de gás, cano de vapor, banca.

Mesmo contrato de `ferrugem_cidade/objetos.py`: `f(el, fase)` monta o objeto centrado na origem, dentro da
pegada de content/props/caldris.yaml (x = leste; Y do Blender = -y do jogo) e devolve, quando há luz, os
pontos do mundo (`luz0` em metros do jogo). `FORMAS` é lido por tarefas/objetos_caldris.py.
Brilho só na rampa `luz_gas` (amarelo-esverdeado); nunca fogo.
"""
import random

from mathutils import Vector

from caldris.pecas_caldris import cilindro, tronco_q
from construcoes.casa import _bm_caixa as cx, _diagonal as diag, _objeto_de as ob
from construcoes.objetos import _bola
from nucleo import materiais


def _mat():
    M = materiais.material
    return {
        "ferro": M("objc_ferro", "ferro_pintado", k=0.35, textura="ferro_rebite.png", escala=0.8, oa=0.6, tons=[0, 3]),
        "ferro2": M("objc_ferro2", "ferro_pintado", k=0.1, oa=0.6, tons=[1, 4]),
        "laje": M("objc_laje", "escoria", k=0.5, textura="pedra.png", escala=0.9, oa=0.9, tons=[1, 3]),
        "vidro": M("objc_vidro", "vidro", k=0.1, emissivo=True, contorno=False, linhas=False, rampa_brilho="luz_gas"),
        "latao": M("objc_latao", "latao", k=0.2, oa=0.5, tons=[1, 4]),
        "madeira": M("objc_madeira", "madeira_escura", k=0.5, textura="tabuas.png", escala=0.9, oa=0.8, linhas=False),
        "clara": M("objc_clara", "madeira_clara", k=0.4, textura="tabuas.png", escala=0.9, oa=0.8, linhas=False),
        "pano": M("objc_pano", "tecido_cinza", k=0.25, textura="linho.png", escala=1.0, oa=0.6, luz_min=0.12),
        "pao": M("objc_pao", "couro", k=0.1, oa=0.6, linhas=False, tons=[2, 4], var_objeto=0.1),
        "fumo": M("objc_fumo", "tecido_marrom", k=0.2, oa=0.7, luz_min=0.1),
        "tijolo": M("objc_tijolo", "tijolo_caldris", k=0.7, textura="tijolo_caldris.png", escala=0.38, oa=0.85,
                    linhas=False),
    }


# ---------------------------------------------------------------- poste de gás

def poste_gas(el, fase):
    """Poste de ferro pintado de 4 m: base de laje, pedestal, fuste canelado, cruzeta de acendedor e lanterna
    de vidro aceso (luz_gas) sob um chapéu de ferro. Pegada 1 × 1."""
    M = _mat()
    ob("poste_laje", lambda bm: cx(bm, -0.38, 0.38, -0.38, 0.38, 0.0, 0.16), M["laje"])

    def pedestal(bm):
        tronco_q(bm, 0, 0, 0.16, 0.95, 0.24, 0.14)
        tronco_q(bm, 0, 0, 0.95, 1.08, 0.2, 0.2)
        cilindro(bm, 0, 0, 1.08, 3.05, 0.1, 0.075, seg=10)           # fuste
        cilindro(bm, 0, 0, 2.2, 2.3, 0.14, 0.14, seg=10)              # anel
        cilindro(bm, 0, 0, 3.0, 3.12, 0.15, 0.12, seg=10)             # colar sob a lanterna
        cx(bm, -0.28, 0.28, -0.025, 0.025, 2.55, 2.6)                 # cruzeta do acendedor
        for s in (-1, 1):
            cx(bm, s * 0.28 - 0.03, s * 0.28 + 0.03, -0.03, 0.03, 2.5, 2.65)
    ob("poste_ferro", pedestal, M["ferro"])

    def lanterna(bm):
        tronco_q(bm, 0, 0, 3.12, 3.2, 0.2, 0.2)                       # fundo
        for sx in (-1, 1):
            for sy in (-1, 1):                                         # as quatro colunetas
                cx(bm, sx * 0.17 - 0.02, sx * 0.17 + 0.02, sy * 0.17 - 0.02, sy * 0.17 + 0.02, 3.2, 3.78)
        tronco_q(bm, 0, 0, 3.78, 3.98, 0.27, 0.05)                    # chapéu
        cilindro(bm, 0, 0, 3.98, 4.0, 0.05, 0.03, seg=6)
    ob("poste_lanterna", lanterna, M["ferro2"])
    ob("poste_vidro", lambda bm: cx(bm, -0.15, 0.15, -0.15, 0.15, 3.2, 3.78), M["vidro"])
    return {"luz0": [0.0, 0.0, 3.5]}


# ---------------------------------------------------------------- cano de vapor

def cano_vapor(el, fase):
    """Cano de vapor de 4 m rente à parede (a parede é do prédio ao lado): corre ao longo de Y, sobe do chão
    numa ponta e entra na parede na outra, com flanges, braçadeiras e uma válvula de latão. Pegada 1 × 4."""
    M = _mat()
    x, z, r = 0.2, 0.9, 0.11
    c0, c1 = -1.8, 1.8

    def cano(bm):
        _horizontal(bm, x, c0, c1, z, r)
        cilindro(bm, x, c0, 0.0, z, r, r, seg=10)                       # a descida ao chão, ao sul
        cilindro(bm, x, c1, z, 1.95, r, r, seg=10)                      # a subida, ao norte
        for yy in (-1.0, 0.9):                                          # flanges
            _horizontal(bm, x, yy - 0.05, yy + 0.05, z, r + 0.05)
        cilindro(bm, x, c0, 0.0, 0.1, r + 0.07, r + 0.07, seg=10)       # flange do pé
        cilindro(bm, x, c1, 1.85, 1.95, r + 0.07, r + 0.07, seg=10)
        for yy in (-1.4, 0.2, 1.4):                                     # braçadeiras presas à parede
            cx(bm, x - 0.04, x + 0.04, yy - 0.04, yy + 0.04, z - r - 0.02, z - r + 0.0)
            cx(bm, -0.04, x + r + 0.02, yy - 0.04, yy + 0.04, z + r - 0.01, z + r + 0.02)
            cx(bm, -0.4, -0.3, yy - 0.06, yy + 0.06, z - 0.2, z + 0.25)
    ob("cano", cano, M["ferro"])

    def valvula(bm):
        yv = -0.1
        cilindro(bm, x, yv, z + r - 0.02, z + r + 0.2, 0.05, 0.05, seg=8)       # haste
        cilindro(bm, x, yv, z + r + 0.2, z + r + 0.25, 0.17, 0.17, seg=10)      # volante
        cilindro(bm, x, yv, z + r + 0.25, z + r + 0.3, 0.05, 0.05, seg=8)
        _horizontal(bm, x, yv - 0.1, yv + 0.1, z, r + 0.045)                    # corpo da válvula
    ob("cano_valvula", valvula, M["latao"])
    ob("cano_parede", lambda bm: cx(bm, -0.5, -0.4, -1.95, 1.95, 0.0, 1.95), M["tijolo"])
    return None


def _horizontal(bm, x, y0, y1, z, r, seg=10):
    """Cilindro deitado ao longo de Y."""
    import bmesh
    res = bmesh.ops.create_cone(bm, cap_ends=True, segments=seg, radius1=r, radius2=r, depth=y1 - y0)
    for v in res["verts"]:
        v.co = Vector((x + v.co.x, (y0 + y1) / 2 + v.co.z, z + v.co.y))


# ---------------------------------------------------------------- banca

def banca_rua(el, fase):
    """Banca de rua de 2 × 1 m: mesa de tábuas, quadro de chapa atrás, toldo de lona cinza caído, latas em
    pilha, pães, rolos de fumo e uma caixa de lata embaixo. Sem letra."""
    M = _mat()
    r = random.Random(7)

    def mesa(bm):
        cx(bm, -0.95, 0.95, -0.3, 0.3, 0.82, 0.9)
        for sx in (-1, 1):
            for sy in (-1, 1):
                cx(bm, sx * 0.88 - 0.045, sx * 0.88 + 0.045, sy * 0.24 - 0.045, sy * 0.24 + 0.045, 0.0, 0.82)
        cx(bm, -0.9, 0.9, 0.2, 0.26, 0.3, 0.42)
    ob("banca_mesa", mesa, M["madeira"])
    ob("banca_fundo", lambda bm: cx(bm, -0.98, 0.98, 0.34, 0.4, 0.05, 1.75), M["ferro"])

    def postes(bm):
        for sx in (-1, 1):
            cx(bm, sx * 0.98 - 0.03, sx * 0.98 + 0.03, 0.34, 0.4, 1.7, 2.0)
            cx(bm, sx * 0.98 - 0.035, sx * 0.98 + 0.035, -0.46, -0.4, 0.0, 1.78)
        diag(bm, Vector((-0.98, 0.37, 1.98)), Vector((-0.98, -0.43, 1.78)), 0.05)
        diag(bm, Vector((0.98, 0.37, 1.98)), Vector((0.98, -0.43, 1.78)), 0.05)
    ob("banca_postes", postes, M["ferro2"])

    def toldo(bm):
        n = 8
        for i in range(n):
            x0, x1 = -1.05 + 2.1 * i / n, -1.05 + 2.1 * (i + 1) / n
            za, zb = 2.0 + 0.04 * ((i % 2) - 0.5), 1.76
            vs = [bm.verts.new((x0, 0.4, 2.0)), bm.verts.new((x1, 0.4, 2.0)),
                  bm.verts.new((x1, -0.46, zb)), bm.verts.new((x0, -0.46, zb))]
            bm.faces.new(vs)
            bm.faces.new([bm.verts.new((x0, -0.46, zb)), bm.verts.new((x1, -0.46, zb)),
                          bm.verts.new(((x0 + x1) / 2, -0.47, zb - (0.12 if i % 2 else 0.05)))])
        import bmesh
        bmesh.ops.remove_doubles(bm, verts=bm.verts[:], dist=0.001)
        bmesh.ops.solidify(bm, geom=bm.faces[:], thickness=0.03)
    ob("banca_toldo", toldo, M["pano"])

    def latas(bm):                          # pilha de latas à esquerda: 3, 2, 1
        for fila, qtd in enumerate((3, 2, 1)):
            for k in range(qtd):
                x = -0.78 + (k - (qtd - 1) / 2) * 0.2
                cilindro(bm, x, -0.05, 0.9 + fila * 0.17, 1.07 + fila * 0.17, 0.085, 0.085, seg=8)
    ob("banca_latas", latas, M["latao"])

    def paes(bm):
        for k in range(5):
            _bola(bm, (-0.2 + k * 0.17, -0.05 + 0.08 * (k % 2), 0.97), 0.1, (1.5, 0.75, 0.62), sub=1,
                  ruido=0.12, sem=k * 3.0, chao=0.9)
    ob("banca_paes", paes, M["pao"], suave=True)

    def fumo(bm):                           # rolos de fumo amarrados, à direita
        for k in range(3):
            _bola(bm, (0.62 + 0.05 * k, -0.15 + 0.12 * k, 0.99), 0.07, (2.2, 0.8, 0.8), sub=1, ruido=0.05,
                  sem=k * 2.0, chao=0.9)
        cx(bm, 0.5, 0.95, 0.1, 0.22, 0.9, 1.1)                           # um maço grande ao fundo
    ob("banca_fumo", fumo, M["fumo"], suave=True)
    ob("banca_caixote", lambda bm: cx(bm, -0.7, -0.15, -0.2, 0.18, 0.0, 0.3), M["clara"])
    return None


FORMAS = {f.__name__: f for f in (poste_gas, cano_vapor, banca_rua)}


from caldris import meio as _meio  # noqa: E402  (F5-02: o Meio e o Alto)
FORMAS.update(_meio.FORMAS)
