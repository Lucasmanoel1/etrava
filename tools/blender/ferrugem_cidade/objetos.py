"""Objetos de fora de Brasa-Velha (R5-04): o forno, a escória e as peças do vau.

Mesmo contrato das formas de construcoes/objetos.py: `f(el, fase)` monta o objeto centrado na origem,
dentro da pegada do content/props/ferrugem_cidade.yaml (x = leste; Y do Blender = -y do jogo).
`FORMAS` é somado ao das formas de Pedra-Mansa em tarefas/objetos.py. Sem luz, sem ponto de mundo.
"""
import math
import random

import bmesh
from mathutils import Vector

from construcoes.casa import _bm_caixa as cx, _diagonal as diag, _objeto_de as ob
from construcoes.objetos import _bola, _cil, _m, _roda
from ferrugem_cidade import predio
from nucleo import materiais


def _mat():
    M = _m()
    M.update(predio._materiais({}))
    M["escoria"] = materiais.material("obj_escoria", "ardosia", k=0.55, textura="pedra.png", escala=1.4, oa=0.9,
                                      tons=[0, 3], var_objeto=0.12)
    M["carvao"] = materiais.material("obj_carvao", "ardosia", k=0.6, textura="pedra.png", escala=2.0, oa=0.9,
                                     tons=[0, 2], var_objeto=0.15)
    M["lingote"] = materiais.material("obj_lingote", "ferro", k=0.2, oa=0.6, tons=[2, 4], var_objeto=0.1)
    M["cesto"] = materiais.material("obj_cesto", "colmo", k=0.9, textura="colmo.png", escala=1.2, oa=0.8,
                                    linhas=False, tons=[1, 4])
    M["grama"] = materiais.material("obj_grama", "grama", k=0.2, oa=0.7, linhas=False, tons=[1, 5])
    M["flor_a"] = materiais.material("obj_flor_a", "flor_amarela", k=0.0, oa=0.5, linhas=False)
    M["flor_b"] = materiais.material("obj_flor_b", "flor_branca", k=0.0, oa=0.5, linhas=False)
    M["latao"] = materiais.material("obj_latao", "latao", k=0.15, oa=0.6, tons=[1, 4])
    M["lona"] = materiais.material("obj_lona", "linho", k=0.3, textura="linho.png", escala=1.0, oa=0.6,
                                   luz_min=0.15, tons=[2, 5])
    M["fita_v"] = materiais.material("obj_fita_v", "tecido_vermelho", k=0.1, oa=0.5, linhas=False, luz_min=0.1)
    M["fita_a"] = materiais.material("obj_fita_a", "tecido_azul", k=0.1, oa=0.5, linhas=False, luz_min=0.1)
    M["fita_y"] = materiais.material("obj_fita_y", "flor_amarela", k=0.1, oa=0.5, linhas=False, luz_min=0.1)
    return M


def _tronco(bm, x0, x1, y0, y1, z0, z1, enc):
    """Caixa que afina para cima: `enc` = quanto cada lado do topo entra (m)."""
    res = bmesh.ops.create_cube(bm, size=1.0)
    for v in res["verts"]:
        t = v.co.z + 0.5
        e = enc * t
        v.co = Vector((x0 + (v.co.x + 0.5) * (x1 - x0) + (e if v.co.x < 0 else -e),
                       y0 + (v.co.y + 0.5) * (y1 - y0) + (e if v.co.y < 0 else -e),
                       z0 + t * (z1 - z0)))


def _gira(verts, cx_, cy_, ang):
    c, s = math.cos(ang), math.sin(ang)
    for v in verts:
        x, y = v.co.x - cx_, v.co.y - cy_
        v.co.x, v.co.y = cx_ + x * c - y * s, cy_ + x * s + y * c


def _pedra(bm, c, r, s=(1, 1, 1), sem=0.0):
    _bola(bm, c, r, s, sub=1, ruido=0.25, sem=sem, chao=0.0)


# ---------------------------------------------------------------- escória

def carrinho_escoria(el, fase):
    M = _mat()

    def caixa(bm):
        _tronco(bm, -0.42, 0.46, -0.3, 0.3, 0.32, 0.64, 0.07)
    ob("carr_caixa", caixa, M["ferr2"])
    ob("carr_carga", lambda bm: (_bola(bm, (0.02, 0.0, 0.62), 0.3, (1.3, 0.9, 0.55), sub=1, ruido=0.3, sem=1.0),
                                 _bola(bm, (-0.12, 0.08, 0.7), 0.15, (1, 1, 0.8), sub=1, ruido=0.3, sem=5.0)),
       M["escoria"], suave=True)

    def cabos(bm):
        for s in (-1, 1):
            diag(bm, Vector((-0.3, s * 0.2, 0.42)), Vector((-0.68, s * 0.27, 0.6)), 0.045)
            diag(bm, Vector((-0.3, s * 0.2, 0.42)), Vector((-0.5, s * 0.22, 0.0)), 0.05)
        diag(bm, Vector((0.25, -0.24, 0.34)), Vector((0.5, 0.0, 0.2)), 0.04)
        diag(bm, Vector((0.25, 0.24, 0.34)), Vector((0.5, 0.0, 0.2)), 0.04)
    ob("carr_cabos", cabos, M["escura"])
    ob("carr_roda", lambda bm: _roda(bm, (0.5, 0.0, 0.2), 0.2, larg=0.06), M["ferro"], suave=True)


def monte_escoria(el, fase):
    M = _mat()
    rng = random.Random(el.get("semente", 5))
    ob("monte", lambda bm: (_bola(bm, (0.0, 0.0, 0.0), 0.8, (1.0, 0.85, 0.85), sub=3, ruido=0.25, sem=2.0, chao=0.0),
                            _bola(bm, (-0.45, 0.25, 0.0), 0.4, (1, 1, 0.7), sub=2, ruido=0.3, sem=7.0, chao=0.0),
                            _bola(bm, (0.5, -0.3, 0.0), 0.35, (1, 1, 0.7), sub=2, ruido=0.3, sem=9.0, chao=0.0)),
       M["escoria"], suave=True)
    ob("monte_cobre", lambda bm: _bola(bm, (0.2, 0.15, 0.55), 0.25, (1.2, 1, 0.5), sub=1, ruido=0.2, sem=3.0,
                                       chao=0.0), M["ferr"], suave=True)

    def capim(bm):
        for (x, y, z) in ((-0.1, 0.0, 0.62), (0.25, -0.2, 0.48), (-0.5, 0.2, 0.34), (0.45, 0.3, 0.3),
                          (-0.3, -0.35, 0.3), (0.05, 0.4, 0.38)):
            for k in range(5):
                a = k / 5 * math.tau + rng.uniform(-0.3, 0.3)
                h = rng.uniform(0.2, 0.34)
                diag(bm, Vector((x, y, z)), Vector((x + math.cos(a) * 0.12, y + math.sin(a) * 0.12, z + h)), 0.035)
    ob("monte_capim", capim, M["grama"])
    # a flor que nasce no cume: uma haste, duas florzinhas e uma branca mais baixa
    ob("monte_haste", lambda bm: (diag(bm, Vector((0.0, 0.0, 0.62)), Vector((0.03, 0.0, 1.0)), 0.03),
                                  diag(bm, Vector((0.3, -0.2, 0.46)), Vector((0.32, -0.2, 0.76)), 0.03)), M["grama"])
    ob("monte_flor_a", lambda bm: (_bola(bm, (0.03, 0.0, 1.04), 0.07, sub=1),
                                   _bola(bm, (-0.03, -0.02, 0.98), 0.05, sub=1)), M["flor_a"], suave=True)
    ob("monte_flor_b", lambda bm: _bola(bm, (0.32, -0.2, 0.8), 0.06, sub=1), M["flor_b"], suave=True)


def pilha_carvao(el, fase):
    M = _mat()
    rng = random.Random(el.get("semente", 3))

    def pedacos(bm):
        for i in range(26):
            a = rng.uniform(0, math.tau)
            d = abs(rng.gauss(0, 0.28))
            x, y = math.cos(a) * d * 1.1, math.sin(a) * d * 0.85
            z = max(0.0, 0.55 - d * 1.5) * rng.uniform(0.6, 1.0)
            _bola(bm, (x, y, z + 0.07), rng.uniform(0.1, 0.17), (1.1, 1.0, 0.8), sub=1, ruido=0.35,
                  sem=i * 1.3, chao=0.0)
    ob("carvao", pedacos, M["carvao"], suave=True)
    # pá de ferro cravada na pilha
    ob("carvao_pa", lambda bm: (diag(bm, Vector((0.5, -0.1, 0.1)), Vector((0.25, -0.05, 0.45)), 0.05),
                                cx(bm, 0.43, 0.6, -0.17, 0.0, 0.0, 0.04)), M["escura"])


def cesto_carvao(el, fase):
    M = _mat()
    ob("cesto", lambda bm: _cil(bm, 0, 0, 0.0, 0.5, 0.28, 0.33, seg=10), M["cesto"], suave=True)
    ob("cesto_borda", lambda bm: _cil(bm, 0, 0, 0.48, 0.54, 0.35, seg=10), M["clara"])
    ob("cesto_carvao", lambda bm: (_bola(bm, (0, 0, 0.52), 0.27, (1, 1, 0.55), sub=2, ruido=0.35, sem=4.0)),
       M["carvao"], suave=True)

    def alca(bm):
        for s in (-1, 1):
            diag(bm, Vector((s * 0.33, 0, 0.48)), Vector((s * 0.2, 0, 0.78)), 0.04)
        cx(bm, -0.22, 0.22, -0.02, 0.02, 0.76, 0.8)
    ob("cesto_alca", alca, M["escura"])


# ---------------------------------------------------------------- forno

def lingoteira(el, fase):
    M = _mat()

    def forma(bm):
        cx(bm, -0.5, 0.5, -0.25, 0.25, 0.0, 0.05)
        cx(bm, -0.5, 0.5, -0.25, -0.2, 0.0, 0.14)
        cx(bm, -0.5, 0.5, 0.2, 0.25, 0.0, 0.14)
        for x in (-0.5, -0.17, 0.17, 0.45):
            cx(bm, x, x + 0.05, -0.25, 0.25, 0.0, 0.14)
    ob("lingoteira", forma, M["ferr2"])
    ob("lingoteira_fundo", lambda bm: [_tronco(bm, x0 + 0.01, x0 + 0.29, -0.2 + 0.02, 0.2 - 0.02, 0.05, 0.1, 0.03)
                                       for x0 in (-0.45, -0.12, 0.22)], M["lingote"])
    ob("lingoteira_oca", lambda bm: cx(bm, 0.2, 0.46, -0.18, 0.18, 0.04, 0.08), M["breu"])


def lingotes(el, fase):
    M = _mat()
    rng = random.Random(el.get("semente", 8))

    def pilha(bm):
        camadas = [([-0.33, 0.0, 0.33], [-0.1, 0.1]), ([-0.17, 0.17], [-0.1, 0.1]), ([0.0], [-0.1, 0.1])]
        for k, (xs, ys) in enumerate(camadas):
            for x in xs:
                for y in ys:
                    z0 = k * 0.1
                    _tronco(bm, x - 0.15 + rng.uniform(-0.01, 0.01), x + 0.15, y - 0.085, y + 0.085, z0, z0 + 0.1,
                            0.02)
    ob("lingotes", pilha, M["lingote"])
    ob("lingotes_um", lambda bm: _tronco(bm, 0.2, 0.5, 0.2, 0.37, 0.0, 0.1, 0.02), M["ferr"])


def bigorna_rua(el, fase):
    M = _mat()
    ob("bigrua_toco", lambda bm: _cil(bm, 0, 0, 0.0, 0.5, 0.33, 0.3, seg=10), M["madeira"], suave=True)
    ob("bigrua_aro", lambda bm: _cil(bm, 0, 0, 0.12, 0.17, 0.345, seg=10), M["ferro"])

    def ferro(bm):
        cx(bm, -0.2, 0.2, -0.13, 0.13, 0.5, 0.57)
        cx(bm, -0.12, 0.12, -0.08, 0.08, 0.57, 0.72)
        cx(bm, -0.3, 0.22, -0.14, 0.14, 0.72, 0.86)
        res = bmesh.ops.create_cone(bm, cap_ends=True, segments=6, radius1=0.12, radius2=0.015, depth=0.3)
        for v in res["verts"]:
            v.co = Vector((0.22 + v.co.z + 0.15, v.co.y, 0.79 + v.co.x * 0.55))
    ob("bigrua_ferro", ferro, M["ferro"])
    ob("bigrua_martelo", lambda bm: (diag(bm, Vector((-0.1, 0.22, 0.0)), Vector((0.1, 0.24, 0.0)), 0.04),
                                     cx(bm, 0.08, 0.2, 0.2, 0.28, 0.0, 0.08)), M["escura"])


def tina_tempera(el, fase):
    M = _mat()
    ob("tina", lambda bm: _cil(bm, 0, 0, 0.0, 0.62, 0.45, seg=14, bojo=0.12), M["tabuado"], suave=True)

    def aros(bm):
        for z in (0.1, 0.5):
            _cil(bm, 0, 0, z, z + 0.06, 0.5, seg=14)
    ob("tina_aros", aros, M["ferro"], suave=True)
    ob("tina_agua", lambda bm: _cil(bm, 0, 0, 0.5, 0.52, 0.42, seg=14), M["agua"])
    ob("tina_tenaz", lambda bm: (diag(bm, Vector((0.1, 0.2, 0.7)), Vector((0.42, 0.3, 0.52)), 0.035),
                                 diag(bm, Vector((0.1, 0.24, 0.72)), Vector((0.42, 0.34, 0.55)), 0.035)), M["ferro"])


def fole(el, fase):
    M = _mat()

    def cavalete(bm):
        for x in (-0.45, 0.2):
            for y in (-0.22, 0.22):
                cx(bm, x - 0.04, x + 0.04, y - 0.04, y + 0.04, 0.0, 0.34)
        cx(bm, -0.5, 0.25, -0.3, 0.3, 0.34, 0.4)
    ob("fole_cavalete", cavalete, M["madeira"])

    def tabua_alta(bm):
        res = cx(bm, -0.5, 0.25, -0.3, 0.3, 0.84, 0.9)
        for v in res:    # a tábua de cima levanta atrás
            if v.co.x < -0.2:
                v.co.z += 0.14
    ob("fole_tabua", tabua_alta, M["clara"])
    # o couro: três dobras que afinam de baixo para cima
    ob("fole_couro", lambda bm: [_tronco(bm, -0.46 + 0.0 * i, 0.21, -0.27, 0.27, 0.4 + i * 0.15, 0.4 + (i + 1) * 0.15 - 0.01,
                                         0.0) for i in range(3)], M["couro"])
    ob("fole_dobras", lambda bm: [cx(bm, -0.5, 0.26, -0.3, 0.3, 0.4 + i * 0.15 - 0.02, 0.4 + i * 0.15 + 0.02)
                                  for i in (1, 2)], M["escura"])
    ob("fole_bico", lambda bm: (diag(bm, Vector((0.22, 0.0, 0.4)), Vector((0.7, 0.0, 0.3)), 0.07)), M["ferro"])
    ob("fole_braco", lambda bm: (diag(bm, Vector((-0.5, 0.0, 0.95)), Vector((-0.78, 0.0, 1.0)), 0.05),
                                 diag(bm, Vector((-0.78, 0.0, 1.0)), Vector((-0.8, 0.0, 1.2)), 0.05)), M["escura"])


def trilho_solto(el, fase):
    M = _mat()

    def trilho(bm, x, y, comp, ang, z0=0.0):
        vs = []
        vs += cx(bm, x - comp / 2, x + comp / 2, y - 0.07, y + 0.07, z0, z0 + 0.03)
        vs += cx(bm, x - comp / 2, x + comp / 2, y - 0.02, y + 0.02, z0 + 0.03, z0 + 0.13)
        vs += cx(bm, x - comp / 2, x + comp / 2, y - 0.045, y + 0.045, z0 + 0.13, z0 + 0.18)
        _gira(vs, x, y, ang)

    def todos(bm):
        trilho(bm, -0.05, -0.14, 1.5, 0.0)
        trilho(bm, 0.25, 0.1, 1.1, 0.06)
        trilho(bm, -0.1, -0.02, 1.2, 0.5, z0=0.18)
    ob("trilhos", todos, M["trilho"])
    ob("trilho_tala", lambda bm: cx(bm, 0.6, 0.72, -0.3, -0.18, 0.0, 0.05), M["ferro"])


def quadro_turnos(el, fase):
    M = _mat()

    def estrutura(bm):
        for x in (-0.52, 0.52):
            cx(bm, x - 0.04, x + 0.04, -0.05, 0.05, 0.0, 1.9)
        cx(bm, -0.58, 0.58, -0.05, 0.05, 1.82, 1.9)
        cx(bm, -0.5, 0.5, -0.02, 0.02, 0.0, 0.0)
    ob("quadro_postes", estrutura, M["escura"])
    ob("quadro_tabua", lambda bm: cx(bm, -0.5, 0.5, -0.03, 0.03, 0.7, 1.75), M["tabuado"])

    def ganchos(bm):
        for r in range(3):
            z = 1.55 - r * 0.28
            cx(bm, -0.45, 0.45, -0.06, -0.03, z + 0.02, z + 0.045)   # varão
    ob("quadro_varoes", ganchos, M["ferro"])

    def fichas(bm):
        faltam = {(1, 2), (2, 0), (2, 3)}
        for r in range(3):
            for c in range(5):
                if (r, c) in faltam:
                    continue
                x = -0.36 + c * 0.18
                z = 1.55 - r * 0.28 - 0.01
                cx(bm, x - 0.05, x + 0.05, -0.1, -0.065, z - 0.16, z)
    ob("quadro_fichas", fichas, M["lingote"])
    ob("quadro_furos", lambda bm: [cx(bm, -0.36 + c * 0.18 - 0.015, -0.36 + c * 0.18 + 0.015, -0.103, -0.1,
                                       1.55 - r * 0.28 - 0.06, 1.55 - r * 0.28 - 0.03)
                                   for r in range(3) for c in range(5) if (r, c) not in {(1, 2), (2, 0), (2, 3)}],
       M["breu"])


def banca_escoria(el, fase):
    M = _mat()

    def mesa(bm):
        cx(bm, -1.12, 1.12, -0.5, 0.42, 0.82, 0.9)
        for x in (-1.05, 1.05):
            cx(bm, x - 0.05, x + 0.05, -0.45, 0.4, 0.0, 0.82)
        cx(bm, -1.1, 1.1, -0.47, -0.43, 0.3, 0.82)
    ob("bancae_mesa", mesa, M["tabuado"])

    def postes(bm):
        for x in (-1.12, 1.12):
            cx(bm, x - 0.045, x + 0.045, -0.52, -0.43, 0.0, 2.0)
            cx(bm, x - 0.045, x + 0.045, 0.43, 0.52, 0.0, 2.25)
    ob("bancae_postes", postes, M["escura"])

    # a cobertura: chapas de materiais diferentes, inclinadas para trás, sobrepostas
    for i, mat in enumerate((M["ferr"], M["crua"], M["ferr2"], M["ferr"])):
        x0 = -1.25 + i * 0.63

        def chapa(bm, x0=x0):
            vs = [bm.verts.new((x0, -0.62, 2.0)), bm.verts.new((x0 + 0.66, -0.62, 2.0 + 0.01)),
                  bm.verts.new((x0 + 0.66, 0.55, 2.27)), bm.verts.new((x0, 0.55, 2.27))]
            bm.faces.new(vs)
            bmesh.ops.solidify(bm, geom=bm.faces[:], thickness=0.03)
        ob("bancae_chapa%d" % i, chapa, mat)
    # mercadoria: escória em cestos e lascas, lingotes, um prato de balança
    ob("bancae_escorias", lambda bm: [_pedra(bm, (x, y, 0.9), r, (1, 1, 0.7), sem=x * 7)
                                      for x, y, r in ((-0.9, 0.0, 0.14), (-0.65, 0.12, 0.1), (-0.72, -0.15, 0.09),
                                                      (-0.5, -0.05, 0.08))], M["escoria"], suave=True)
    ob("bancae_lingotes", lambda bm: [_tronco(bm, 0.2, 0.5, -0.3 + j * 0.18, -0.14 + j * 0.18, 0.9 + k * 0.08,
                                              0.98 + k * 0.08, 0.01) for j in range(2) for k in range(2)],
       M["lingote"])
    ob("bancae_balanca", lambda bm: (cx(bm, 0.85, 0.89, -0.05, 0.0, 0.9, 1.35), cx(bm, 0.65, 1.09, -0.06, 0.0, 1.33, 1.37),
                                     _cil(bm, 0.68, -0.03, 1.12, 1.16, 0.09, seg=8),
                                     _cil(bm, 1.06, -0.03, 1.12, 1.16, 0.09, seg=8)), M["ferro"], suave=True)
    ob("bancae_cesto", lambda bm: _cil(bm, -0.2, -0.05, 0.9, 1.1, 0.14, 0.17, seg=8), M["cesto"], suave=True)


# ---------------------------------------------------------------- o vau

def _arco_pedra(bm, x0, x1, y0, y1, z0, z1):
    cx(bm, x0, x1, y0, y1, z0, z1)


def ponte_caida(el, fase):
    M = _mat()
    rng = random.Random(el.get("semente", 17))
    for lado, s in (("o", -1), ("l", 1)):
        def cabeceira(bm, s=s):
            a, b = (3.0, 5.0) if s > 0 else (-5.0, -3.0)
            # a cabeceira: massa de pedra, um bloco mais alto na ponta do vão
            cx(bm, a, b, -1.6, 1.6, 0.0, 1.0)
            ponta = (a, a + 1.0) if s > 0 else (b - 1.0, b)
            cx(bm, ponta[0], ponta[1], -1.6, 1.6, 1.0, 1.15)
            # parapeitos de blocos, quebrados perto do vão
            for y in (-1.45, 1.45):
                for i in range(6):
                    xx = (a + 0.1 + i * 0.32) if s > 0 else (b - 0.1 - (i + 1) * 0.32)
                    alto = 1.0 + 0.35 * (1 if (i + (1 if s > 0 else 0)) % 3 else 0.2)
                    alto = alto if (s > 0 and i > 1 or s < 0 and i < 4) else alto * 0.55 + 0.45
                    cx(bm, xx, xx + 0.3, y - 0.17, y + 0.17, 1.15, 1.15 + (alto - 1.0) * 1.3)
        ob("ponte_cab_" + lado, cabeceira, M["pedra"])
        # a estrada de terra e pedra por cima
        ob("ponte_piso_" + lado, lambda bm, s=s: cx(bm, *( (3.2, 5.0) if s > 0 else (-5.0, -3.2)), -1.2, 1.2, 1.15, 1.2),
           M["base"])

    # o tabuado que sobrou, pendurado nas cabeceiras e caído no rio
    def tabuas(bm):
        for s in (-1, 1):
            for j in range(5):
                y = -1.1 + j * 0.55
                comp = rng.uniform(1.2, 2.2)
                a = Vector((s * 3.0, y, 1.2))
                b = Vector((s * (3.0 - comp), y + rng.uniform(-0.1, 0.1), rng.uniform(0.15, 0.9)))
                diag(bm, a, b, 0.26)
    ob("ponte_tabuas", tabuas, M["madeira"])

    def vigas(bm):
        for y in (-0.9, 0.9):
            diag(bm, Vector((-3.1, y, 0.95)), Vector((-0.9, y + 0.1, 0.25)), 0.22)
            diag(bm, Vector((3.1, y, 0.95)), Vector((1.2, y - 0.15, 0.1)), 0.22)
        diag(bm, Vector((-1.0, 0.3, 0.6)), Vector((1.4, -0.6, 0.22)), 0.2)   # uma viga atravessada no vão
    ob("ponte_vigas", vigas, M["escura"])
    # o pilar do meio, quebrado, e o entulho de pedra
    ob("ponte_pilar", lambda bm: (cx(bm, -0.55, 0.55, -0.8, 0.8, 0.0, 0.55), cx(bm, -0.4, 0.3, -0.7, 0.4, 0.55, 0.85)),
       M["pedra"])
    ob("ponte_entulho", lambda bm: [_pedra(bm, (x, y, 0.0), r, (1, 1, 0.65), sem=x + y)
                                    for x, y, r in ((-1.7, 0.9, 0.3), (1.9, -0.7, 0.35), (-0.5, -1.0, 0.25),
                                                    (0.9, 1.1, 0.28), (2.4, 0.5, 0.2), (-2.3, -0.6, 0.22),
                                                    (0.0, 0.9, 0.18))], M["pedra"], suave=True)


def tenda_agrimensor(el, fase):
    M = _mat()
    H, B, ALT = 0.95, 1.25, 2.4    # parede, meia-largura e cume

    def pano(bm):
        c = [(-B, -B), (B, -B), (B, B), (-B, B)]
        for i in range(4):
            (x0, y0), (x1, y1) = c[i], c[(i + 1) % 4]
            f = bm.faces.new([bm.verts.new((x0, y0, 0)), bm.verts.new((x1, y1, 0)),
                              bm.verts.new((x1, y1, H)), bm.verts.new((x0, y0, H))])
            g = bm.faces.new([bm.verts.new((x0, y0, H)), bm.verts.new((x1, y1, H)), bm.verts.new((0, 0, ALT - 0.1))])
        bmesh.ops.remove_doubles(bm, verts=bm.verts[:], dist=0.001)
        bmesh.ops.recalc_face_normals(bm, faces=bm.faces[:])
    ob("tenda_lona", pano, M["lona"])
    ob("tenda_porta", lambda bm: bm.faces.new([bm.verts.new((B + 0.01, -0.35, 0)), bm.verts.new((B + 0.01, 0.35, 0)),
                                              bm.verts.new((B + 0.01, 0.3, 0.8)), bm.verts.new((B + 0.01, -0.3, 0.8))]),
       M["breu"])
    ob("tenda_mastro", lambda bm: cx(bm, -0.04, 0.04, -0.04, 0.04, ALT - 0.15, ALT + 0.5), M["escura"])
    ob("tenda_bandeirola", lambda bm: cx(bm, 0.04, 0.4, -0.012, 0.012, ALT + 0.3, ALT + 0.46), M["fita_v"])

    def cordas(bm):
        for sx in (-1, 1):
            for sy in (-1, 1):
                diag(bm, Vector((sx * B, sy * B, H)), Vector((sx * 1.45, sy * 1.45, 0.0)), 0.025)
                cx(bm, sx * 1.45 - 0.035, sx * 1.45 + 0.035, sy * 1.45 - 0.035, sy * 1.45 + 0.035, 0.0, 0.2)
    ob("tenda_cordas", cordas, M["clara"])
    # trena e uma caixa de instrumentos na porta
    ob("tenda_caixa", lambda bm: cx(bm, 1.3, 1.62, -0.85, -0.5, 0.0, 0.26), M["clara"])


def estacas(el, fase):
    M = _mat()
    pos = [(-0.3, 0.1, 1.15, 0.05, "fita_v"), (0.25, -0.15, 1.0, -0.06, "fita_a"), (0.0, 0.3, 0.85, 0.03, "fita_y")]
    for i, (x, y, h, incl, fita) in enumerate(pos):
        ob("estaca%d" % i, lambda bm, x=x, y=y, h=h, incl=incl: diag(bm, Vector((x, y, 0.0)),
                                                                     Vector((x + incl, y, h)), 0.07), M["clara"])

        def fitas(bm, x=x, y=y, h=h, incl=incl):
            cx(bm, x - 0.05 + incl * 0.85, x + 0.05 + incl * 0.85, y - 0.045, y + 0.045, h - 0.2, h - 0.12)
            cx(bm, x + 0.04 + incl, x + 0.3 + incl, y - 0.01, y + 0.01, h - 0.28, h - 0.1)
        ob("estaca_fita%d" % i, fitas, M[fita])


def barreira_pedagio(el, fase):
    M = _mat()

    def cavalete(bm):
        for x in (-1.1, 1.1):
            for s in (-1, 1):
                diag(bm, Vector((x, s * 0.26, 0.0)), Vector((x, s * 0.03, 1.15)), 0.09)
        cx(bm, -1.5, 1.5, -0.05, 0.05, 1.0, 1.1)
        cx(bm, -1.2, 1.2, -0.04, 0.04, 0.45, 0.52)
    ob("pedagio_cavalete", cavalete, M["madeira"])
    # a corrente: sai do alto do travessão e afunda no meio, presa no outro lado
    ob("pedagio_corrente", lambda bm: [_bola(bm, (-1.1 + i * 2.2 / 11, -0.1, 0.98 - 0.28 * math.sin(math.pi * i / 11)),
                                             0.035, sub=1) for i in range(12)], M["ferro"], suave=True)
    # a caixa de moedas, com a tampa aberta e o latão aparecendo
    ob("pedagio_caixa", lambda bm: (cx(bm, 0.35, 0.8, -0.18, 0.18, 0.0, 0.26), cx(bm, 0.34, 0.81, 0.18, 0.2, 0.26, 0.48)),
       M["escura"])
    ob("pedagio_ferragem", lambda bm: cx(bm, 0.34, 0.81, -0.19, -0.17, 0.12, 0.2), M["ferro"])
    ob("pedagio_moedas", lambda bm: (_bola(bm, (0.58, 0.0, 0.25), 0.19, (1.1, 0.8, 0.28), sub=1, ruido=0.2, sem=2.0),
                                     _bola(bm, (0.5, -0.05, 0.31), 0.06, (1, 1, 0.5), sub=1)), M["latao"], suave=True)


FORMAS = {f.__name__: f for f in (carrinho_escoria, monte_escoria, pilha_carvao, cesto_carvao, lingoteira, lingotes,
                                  bigorna_rua, tina_tempera, fole, trilho_solto, quadro_turnos, banca_escoria,
                                  ponte_caida, tenda_agrimensor, estacas, barreira_pedagio)}
