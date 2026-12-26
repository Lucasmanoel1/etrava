"""Móveis das casas de Brasa-Velha (D-246): cama de tijolo morno, caixão de mostruário, estante de tijolos com nome,
mesa e varal de mapas, e o risco de giz que divide um quarto em dois.

Mesmo contrato de `caldris/moveis_casas.py`: `f(el, fase)` monta o objeto centrado na origem, dentro da pegada de
content/props/brasa_casas.yaml (x = leste; Y do Blender = -y do jogo; o fundo fica ao norte, +Y). Sem texto legível.
Materiais dos móveis da cidade (`interiores.moveis._mf`) e os panos de `caldris.moveis_noite._mats`.
"""
import random

from mathutils import Vector

from caldris.interior import _horx
from caldris.moveis_noite import _mats
from caldris.pecas_caldris import cilindro
from construcoes.casa import _bm_caixa as cx, _diagonal as diag, _objeto_de as ob
from construcoes.objetos import _bola
from interiores.moveis import _caixa_redonda, _fiadas, _mf, _vela


def _todos():
    M = dict(_mats())
    M.update(_mf())
    return M


def cama_tijolo(el, fase):
    """Estrado de alvenaria com a boca onde se põe o tijolo quente do forno; colchão de palha, manta e travesseiro a
    oeste. 2 x 1, colchão a 0,5."""
    M = _todos()
    ob("ctj_base", lambda bm: _fiadas(bm, -0.98, 0.98, -0.46, 0.46, 0.0, 0.38, h=0.095), M["tijolo"])
    ob("ctj_cabeceira", lambda bm: _fiadas(bm, -0.99, -0.86, -0.47, 0.47, 0.38, 0.72, h=0.085), M["tijolo"])
    ob("ctj_boca", lambda bm: (cx(bm, 0.12, 0.62, -0.475, -0.44, 0.05, 0.27), cx(bm, 0.965, 0.995, -0.2, 0.2, 0.05, 0.27)),
       M["breu"])
    ob("ctj_quentes", lambda bm: (cx(bm, 0.18, 0.36, -0.485, -0.45, 0.05, 0.14), cx(bm, 0.39, 0.57, -0.485, -0.45, 0.05, 0.14)),
       M["brasa"])
    ob("ctj_verga", lambda bm: cx(bm, 0.06, 0.68, -0.485, -0.45, 0.27, 0.31), M["ferro"])
    ob("ctj_colchao", lambda bm: _caixa_redonda(bm, (0.05, 0.0, 0.44), (0.9, 0.42, 0.07), m=5.0, cortes=3), M["palha"],
       suave=True)
    ob("ctj_manta", lambda bm: _caixa_redonda(bm, (0.38, 0.0, 0.5), (0.58, 0.44, 0.035), m=6.0, cortes=3), M["pano"],
       suave=True)
    ob("ctj_travesseiro", lambda bm: _caixa_redonda(bm, (-0.64, 0.0, 0.53), (0.19, 0.3, 0.06), m=3.5, cortes=3),
       M["linho"], suave=True)
    return None


def caixao(el, fase):
    """Caixão aberto sobre dois cavaletes, forrado de vermelho, com travesseiro; a tampa encostada atrás e as alças de
    latão. 2 x 1, forro a 0,5."""
    M = _todos()

    def cavaletes(bm):
        for x in (-0.62, 0.62):
            cx(bm, x - 0.04, x + 0.04, -0.36, 0.3, 0.2, 0.26)
            for y in (-0.32, 0.26):
                cx(bm, x - 0.05, x + 0.05, y - 0.04, y + 0.04, 0.0, 0.22)
    ob("cxo_cavaletes", cavaletes, M["madeira"])

    def tabuas(bm):
        # o corpo mais largo nos ombros (oeste): três trechos
        for a, b, m in ((-0.96, -0.62, 0.3), (-0.62, 0.2, 0.38), (0.2, 0.96, 0.31)):
            cx(bm, a, b, -m, m, 0.26, 0.32)
            cx(bm, a, b, -m - 0.035, -m, 0.26, 0.64)
            cx(bm, a, b, m, m + 0.035, 0.26, 0.64)
        cx(bm, -0.99, -0.955, -0.33, 0.33, 0.26, 0.66)
        cx(bm, 0.955, 0.99, -0.34, 0.34, 0.26, 0.64)
    ob("cxo_tabuas", tabuas, M["esc"])
    ob("cxo_forro", lambda bm: _caixa_redonda(bm, (0.0, 0.0, 0.43), (0.93, 0.3, 0.09), m=6.0, cortes=3), M["veludo"],
       suave=True)
    ob("cxo_dobra", lambda bm: (cx(bm, -0.6, 0.18, -0.42, -0.36, 0.63, 0.665), cx(bm, 0.2, 0.94, -0.35, -0.29, 0.63, 0.665)),
       M["veludo"])
    ob("cxo_travesseiro", lambda bm: _caixa_redonda(bm, (-0.72, 0.0, 0.54), (0.17, 0.24, 0.06), m=3.5, cortes=3),
       M["linho"], suave=True)

    def alcas(bm):
        for x in (-0.36, 0.0, 0.56):
            y = -0.43 if x < 0.2 else -0.36
            _horx(bm, x - 0.09, x + 0.09, y, 0.45, 0.018, seg=8)
            cx(bm, x - 0.1, x - 0.075, y, y + 0.02, 0.44, 0.5)
            cx(bm, x + 0.075, x + 0.1, y, y + 0.02, 0.44, 0.5)
    ob("cxo_alcas", alcas, M["latao"])

    def tampa(bm):
        cx(bm, -0.88, 0.8, 0.43, 0.48, 0.02, 0.86)
        cx(bm, -0.8, 0.72, 0.41, 0.43, 0.7, 0.76)
    ob("cxo_tampa", tampa, M["esc"])
    ob("cxo_placa", lambda bm: cx(bm, -0.3, 0.06, 0.4, 0.43, 0.69, 0.8), M["latao"])
    return None


def tijolos(el, fase):
    """Estante de chapa com tijolos soltos em fila, cada um com uma tira de tinta, uma fita preta num deles, um tijolo
    cru e uma vela acesa. 2 x 0,6, alt. 1,7."""
    M = _todos()
    rng = random.Random(46)

    def estante(bm):
        for x in (-0.95, 0.95):
            for y in (-0.22, 0.22):
                cx(bm, x - 0.03, x + 0.03, y - 0.03, y + 0.03, 0.0, 1.62)
        for z in (0.24, 0.7, 1.16, 1.58):
            cx(bm, -0.97, 0.97, -0.25, 0.25, z, z + 0.035)
    ob("tij_estante", estante, M["ferro"])

    lugares = []
    for z in (0.275, 0.735, 1.195):
        x = -0.84
        while x < 0.8:
            if not (z > 1.1 and x > 0.3) and rng.random() > 0.12:
                lugares.append((x, z, rng.uniform(-0.03, 0.03), rng.uniform(0.17, 0.22)))
            x += 0.235
    ob("tij_tijolos", lambda bm: [cx(bm, x - 0.095, x + 0.095, -0.2 + d, 0.02 + d, z, z + h) for x, z, d, h in lugares],
       M["tijolo"])
    ob("tij_tinta", lambda bm: [cx(bm, x - 0.06, x + 0.05, -0.21 + d, -0.198 + d, z + 0.08, z + 0.115)
                                for x, z, d, h in lugares], M["linho"])
    x, z, d, h = lugares[3]
    ob("tij_fita", lambda bm: cx(bm, x - 0.1, x + 0.1, -0.215 + d, 0.03 + d, z + 0.13, z + 0.165), M["breu"])
    ob("tij_cru", lambda bm: cx(bm, 0.36, 0.57, -0.2, 0.02, 1.195, 1.32), M["saco"])
    return {"luz0": _vela("tij_vela", 0.7, -0.08, 1.615, fase, M, alta=0.13)}


def mesa_mapas(el, fase):
    """Mesa de desenhar: mapas abertos uns sobre os outros, bacia de chá para envelhecer papel, penas, tinteiros,
    um tubo e um mapa que escorre pela borda. 2 x 1, alt. 1."""
    M = _todos()

    def mesa(bm):
        for k in range(4):
            cx(bm, -0.95, 0.95, -0.44 + k * 0.22 + 0.006, -0.22 + k * 0.22 - 0.006, 0.7, 0.76)
        for x in (-0.86, 0.86):
            for y in (-0.36, 0.36):
                cx(bm, x - 0.045, x + 0.045, y - 0.045, y + 0.045, 0.0, 0.7)
        cx(bm, -0.86, 0.86, 0.32, 0.38, 0.2, 0.27)
    ob("map_mesa", mesa, M["esc"])
    ob("map_velhos", lambda bm: (cx(bm, -0.85, -0.2, -0.4, 0.1, 0.76, 0.772), cx(bm, 0.4, 0.8, -0.46, -0.1, 0.76, 0.772),
                                 cx(bm, 0.4, 0.8, -0.465, -0.45, 0.46, 0.77)), M["corda"])
    ob("map_novo", lambda bm: cx(bm, -0.62, 0.12, -0.32, 0.2, 0.772, 0.784), M["papel"])

    def tracos(bm):                                  # rio, estrada e cruz: riscos, nada que se leia
        pts = [(-0.55, -0.22), (-0.4, -0.05), (-0.22, -0.1), (-0.08, 0.1), (0.05, 0.12)]
        for (a, b), (c, d) in zip(pts, pts[1:]):
            diag(bm, Vector((a, b, 0.788)), Vector((c, d, 0.788)), 0.022)
        diag(bm, Vector((-0.12, -0.24, 0.788)), Vector((-0.02, -0.14, 0.788)), 0.024)
        diag(bm, Vector((-0.02, -0.24, 0.788)), Vector((-0.12, -0.14, 0.788)), 0.024)
    ob("map_tracos", tracos, M["veludo"])
    ob("map_bacia", lambda bm: cilindro(bm, 0.5, 0.18, 0.76, 0.87, 0.17, 0.23, seg=16), M["crua"])
    ob("map_cha", lambda bm: cilindro(bm, 0.5, 0.18, 0.85, 0.874, 0.2, 0.205, seg=16), M["bebida"])
    ob("map_molho", lambda bm: (cx(bm, 0.36, 0.58, 0.08, 0.26, 0.874, 0.884), cx(bm, 0.56, 0.6, 0.0, 0.14, 0.86, 0.96)),
       M["corda"])
    ob("map_tinteiros", lambda bm: (cilindro(bm, -0.78, 0.28, 0.76, 0.86, 0.05, 0.035, seg=10),
                                    cilindro(bm, -0.64, 0.32, 0.76, 0.84, 0.045, 0.03, seg=10)), M["breu"])
    ob("map_pena", lambda bm: diag(bm, Vector((-0.78, 0.28, 0.84)), Vector((-0.68, 0.36, 1.06)), 0.03), M["linho"])
    ob("map_rolos", lambda bm: (_horx(bm, -0.5, 0.15, 0.32, 0.805, 0.045, seg=10), _horx(bm, -0.42, 0.2, 0.4, 0.8, 0.04, seg=10)),
       M["papel"])
    return None


def varal_mapas(el, fase):
    """Corda entre dois paus com mapas pendurados a secar, cada um de um tom, e um cesto de rolos embaixo.
    2 x 0,5, alt. 1,8."""
    M = _todos()

    def paus(bm):
        for x in (-0.95, 0.95):
            cx(bm, x - 0.035, x + 0.035, -0.035, 0.035, 0.0, 1.76)
            cx(bm, x - 0.05, x + 0.05, -0.23, 0.23, 0.0, 0.07)
    ob("vma_paus", paus, M["madeira"])
    ob("vma_corda", lambda bm: (diag(bm, Vector((-0.95, 0, 1.68)), Vector((0.0, 0, 1.6)), 0.022),
                                diag(bm, Vector((0.0, 0, 1.6)), Vector((0.95, 0, 1.68)), 0.022)), M["corda"])
    folhas = (("vma_a", -0.84, -0.34, 0.92, 1.63, "papel"), ("vma_b", -0.26, 0.2, 1.04, 1.59, "corda"),
              ("vma_c", 0.3, 0.84, 0.86, 1.62, "saco"))
    for nome, a, b, z0, z1, mat in folhas:
        ob(nome, lambda bm, a=a, b=b, z0=z0, z1=z1: (cx(bm, a, b, -0.02, 0.0, z0, z1),
                                                    cx(bm, a, b, -0.045, -0.015, z0, z0 + 0.05)), M[mat])

    def tracos(bm):
        for x0, z0, s in ((-0.76, 1.1, 1), (-0.18, 1.2, -1), (0.38, 1.04, 1)):
            p = Vector((x0, -0.028, z0 + (0.0 if s > 0 else 0.2)))
            for dx, dz in ((0.11, 0.14), (0.1, -0.04), (0.11, 0.13)):
                q = p + Vector((dx, 0, dz * s))
                diag(bm, p, q, 0.022)
                p = q
    ob("vma_tracos", tracos, M["veludo"])
    ob("vma_pregadores", lambda bm: [cx(bm, x - 0.018, x + 0.018, -0.04, 0.03, z, z + 0.09)
                                     for x, z in ((-0.78, 1.6), (-0.4, 1.57), (-0.2, 1.55), (0.14, 1.55), (0.36, 1.57), (0.78, 1.6))],
       M["madeira"])
    ob("vma_cesto", lambda bm: cilindro(bm, -0.45, 0.02, 0.0, 0.34, 0.15, 0.2, seg=12), M["couro"])
    ob("vma_rolos", lambda bm: [cilindro(bm, -0.45 + dx, 0.02 + dy, 0.1, h, 0.04, 0.04, seg=8)
                                for dx, dy, h in ((-0.08, 0.03, 0.62), (0.05, 0.06, 0.7), (0.07, -0.06, 0.55), (-0.04, -0.07, 0.5))],
       M["papel"])
    return None


def risco(el, fase):
    """Risco de giz no chão, refeito muitas vezes, ao comprido do eixo y. 0,3 x 4, rente ao chão."""
    M = _todos()
    rng = random.Random(10)

    def giz(bm):
        y = -1.95
        while y < 1.9:
            c = rng.uniform(0.22, 0.5)
            x = rng.uniform(-0.02, 0.02)
            cx(bm, x - 0.035, x + 0.035, y, min(1.95, y + c), 0.004, 0.01)
            if rng.random() > 0.5:
                cx(bm, x + 0.05, x + 0.08, y + 0.05, min(1.95, y + c * 0.7), 0.004, 0.009)
            y += c + rng.uniform(0.02, 0.09)
    ob("rsc_giz", giz, M["papel"])
    return None


FORMAS = {"cama_tijolo": cama_tijolo, "caixao": caixao, "tijolos": tijolos, "mesa_mapas": mesa_mapas,
          "varal_mapas": varal_mapas, "risco": risco}
