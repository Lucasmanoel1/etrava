"""Peças novas do kit de Caldris (F2-03): vitrine e placa do bar, portão com a boca da caldeira, chaminé alta
de tijolo com cintas de ferro, tubos de escape de vapor. Usadas por `predio_caldris.construir` (campos
`vitrine`, `placa`, `portao`, `chamine_alta`, `respiros` da ficha; veja o docstring daquele módulo).

Mesmas convenções do kit: sistema de face `P(u, n, z)` (S: u para leste a partir do canto oeste), no Blender
Y = -y do jogo. Brilho sempre na rampa `luz_gas` (amarelo-esverdeado), nunca fogo.
"""
import math
import random

import bmesh
from mathutils import Vector

from construcoes.casa import _bm_caixa, _objeto_de
from ferrugem_cidade.predio import _caixa_local, _poligono_local
from nucleo import geo


def cilindro(bm, x, y, z0, z1, r0, r1=None, seg=10):
    res = bmesh.ops.create_cone(bm, cap_ends=True, segments=seg, radius1=r0, radius2=r0 if r1 is None else r1,
                                depth=z1 - z0)
    h = (z1 - z0) / 2
    for v in res["verts"]:
        v.co = Vector((x + v.co.x, y + v.co.y, v.co.z + h + z0))


def tronco_q(bm, cx, cy, z0, z1, m0, m1):
    """Caixa quadrada que afina: meio lado m0 embaixo, m1 em cima (coordenadas do Blender)."""
    res = bmesh.ops.create_cube(bm, size=1.0)
    for v in res["verts"]:
        t = v.co.z + 0.5
        m = m0 + (m1 - m0) * t
        v.co = Vector((cx + v.co.x * 2 * m, cy + v.co.y * 2 * m, z0 + t * (z1 - z0)))


def vitrine(a, P, M):
    """Vitrine iluminada do térreo (face S), com garrafas em silhueta. Devolve o ponto da luz."""
    pos, larg = a["pos"], a["largura"]
    z0, alt = a.get("z", 0.6), a.get("altura", 1.6)
    hl = larg / 2
    _objeto_de("vitrine_vidro", lambda bm: _poligono_local(
        bm, P, [(pos - hl, z0), (pos + hl, z0), (pos + hl, z0 + alt), (pos - hl, z0 + alt)], 0.008), M["vidro"])

    def garrafas(bm):
        r = random.Random(5)
        for z in (z0 + alt * 0.34, z0 + alt * 0.7):
            u = pos - hl + 0.18
            while u < pos + hl - 0.25:
                g = r.uniform(0.07, 0.11)
                altura = r.uniform(0.2, 0.34)
                _caixa_local(bm, P, u, u + g, 0.010, 0.014, z, z + altura)
                _caixa_local(bm, P, u + g * 0.3, u + g * 0.7, 0.010, 0.014, z + altura, z + altura + 0.08)
                u += g + r.uniform(0.07, 0.14)
    _objeto_de("vitrine_garrafas", garrafas, M["vazio"])

    def caixilho(bm):
        for u in (pos - hl, pos + hl - 0.07):
            _caixa_local(bm, P, u, u + 0.07, 0.008, 0.06, z0 - 0.05, z0 + alt + 0.05)
        for z in (z0 - 0.07, z0 + alt - 0.02):
            _caixa_local(bm, P, pos - hl, pos + hl, 0.008, 0.06, z, z + 0.09)
        _caixa_local(bm, P, pos - hl, pos + hl, 0.008, 0.05, z0 + alt * 0.52, z0 + alt * 0.52 + 0.05)
        n = int(larg / 0.95) + 1
        for k in range(1, n):
            u = pos - hl + k * larg / n
            _caixa_local(bm, P, u - 0.025, u + 0.025, 0.008, 0.05, z0, z0 + alt)
    _objeto_de("vitrine_caixilho", caixilho, M["caixilho"])
    _objeto_de("vitrine_soleira", lambda bm: _caixa_local(bm, P, pos - hl - 0.08, pos + hl + 0.08, -0.01, 0.12,
                                                         0.0, z0 - 0.05), M["base"])
    return P(pos, 0.7, z0 + alt / 2)


def placa(a, P, M):
    """Placa de ferro do bar: moldura, fundo escuro e um caneco de latão de cada lado. Nenhuma letra."""
    pos, larg = a["pos"], a["largura"]
    z0, alt = a["z"], a["altura"]
    hl = larg / 2
    _objeto_de("placa_ferro", lambda bm: _caixa_local(bm, P, pos - hl, pos + hl, -0.01, 0.07, z0, z0 + alt),
               M["caixilho"])
    _objeto_de("placa_fundo", lambda bm: _caixa_local(bm, P, pos - hl + 0.08, pos + hl - 0.08, 0.06, 0.075,
                                                      z0 + 0.08, z0 + alt - 0.08), M["vazio"])

    def caneco(bm):
        zc = z0 + alt / 2
        for dx in (-0.55, 0.55):
            _caixa_local(bm, P, pos + dx - 0.11, pos + dx + 0.11, 0.07, 0.1, zc - 0.13, zc + 0.1)
            _caixa_local(bm, P, pos + dx + 0.11, pos + dx + 0.19, 0.07, 0.1, zc - 0.06, zc + 0.05)
            _caixa_local(bm, P, pos + dx - 0.11, pos + dx + 0.11, 0.07, 0.1, zc + 0.1, zc + 0.15)
        _caixa_local(bm, P, pos - 0.15, pos + 0.15, 0.07, 0.1, zc - 0.15, zc + 0.12)
        _caixa_local(bm, P, pos + 0.15, pos + 0.25, 0.07, 0.1, zc - 0.06, zc + 0.06)
    _objeto_de("placa_caneco", caneco, M["latao"])


def portao(a, P, M):
    """Portão de ferro gradeado, com a boca da caldeira acesa (luz_gas) no fundo. Devolve o ponto da luz."""
    pos = a["pos"]
    larg, alt = a.get("largura", 3.2), a.get("altura", 3.6)
    hl = larg / 2
    _objeto_de("portao_vao", lambda bm: _poligono_local(
        bm, P, [(pos - hl, 0.0), (pos + hl, 0.0), (pos + hl, alt), (pos - hl, alt)], 0.006), M["vazio"])
    bl = larg * 0.28
    pts = [(pos - bl, 0.5), (pos + bl, 0.5)] + [(pos + bl - 2 * bl * k / 8, 1.55 + 0.5 * math.sin(math.pi * k / 8))
                                                for k in range(0, 9)]
    _objeto_de("portao_boca", lambda bm: _poligono_local(bm, P, pts, 0.01), M["boca"])

    def grade(bm):
        for u in (pos - hl - 0.1, pos + hl - 0.05):
            _caixa_local(bm, P, u, u + 0.15, -0.01, 0.1, 0.0, alt + 0.15)
        _caixa_local(bm, P, pos - hl - 0.15, pos + hl + 0.15, -0.01, 0.12, alt, alt + 0.22)
        for z in (0.45, alt * 0.5, alt - 0.35):
            _caixa_local(bm, P, pos - hl, pos + hl, 0.02, 0.07, z, z + 0.08)
        n = int(larg / 0.32)
        for k in range(1, n):
            u = pos - hl + k * larg / n
            _caixa_local(bm, P, u - 0.025, u + 0.025, 0.03, 0.07, 0.0, alt)
        _caixa_local(bm, P, pos - 0.03, pos + 0.03, 0.02, 0.09, 0.0, alt)
    _objeto_de("portao_grade", grade, M["ferro"])
    _objeto_de("portao_soleira", lambda bm: _caixa_local(bm, P, pos - hl - 0.25, pos + hl + 0.25, -0.01, 0.35,
                                                        0.0, 0.1), M["base"])
    return P(pos, 0.8, 1.4)


def chamine_alta(c, parede, M):
    """Chaminé cônica de tijolo com plinto, cintas de ferro e boca. Devolve o ponto da fumaça (jogo)."""
    cx, cy = c["x"], -c["y"]
    h = c["altura"]
    m0, m1 = c.get("base", 0.9), c.get("topo", 0.58)
    z0 = parede - 0.5

    def m_em(z):
        return m0 + (m1 - m0) * (z - z0) / (h - z0)
    _objeto_de("chamine_alta", lambda bm: (
        _bm_caixa(bm, cx - m0 - 0.28, cx + m0 + 0.28, cy - m0 - 0.28, cy + m0 + 0.28, parede, parede + 1.1),
        tronco_q(bm, cx, cy, z0, h - 0.55, m0, m_em(h - 0.55)),
        _bm_caixa(bm, cx - m1 - 0.2, cx + m1 + 0.2, cy - m1 - 0.2, cy + m1 + 0.2, h - 0.55, h - 0.18)), M["tijolo"])

    def cintas(bm):
        for z in c.get("cintas", [11.5, 14.5, 17.0]):
            m = m_em(z) + 0.07
            tronco_q(bm, cx, cy, z - 0.14, z + 0.14, m, m)
    _objeto_de("chamine_cintas", cintas, M["ferro"])
    _objeto_de("chamine_boca", lambda bm: _bm_caixa(bm, cx - m1 + 0.05, cx + m1 - 0.05, cy - m1 + 0.05, cy + m1 - 0.05,
                                                    h - 0.18, h - 0.1), M["recozido"])
    geo.vazio("ponto.fumaca_alta", local=(cx, cy, h + 0.2))
    return [round(cx, 3), round(-cy, 3), round(h + 0.3, 3)]


def respiros(lista, parede, M):
    """Tubos de escape de vapor no telhado. Devolve os pontos da fumaça (jogo)."""
    def f(bm):
        for r in lista:
            x, y, a = r["x"], -r["y"], r.get("acima", 1.8)
            z0 = parede + 0.14
            cilindro(bm, x, y, z0, z0 + 0.25, 0.3, 0.3)
            cilindro(bm, x, y, z0 + 0.25, z0 + a, 0.17, 0.17)
            cilindro(bm, x, y, z0 + a - 0.05, z0 + a + 0.1, 0.27, 0.22)
            cilindro(bm, x, y, z0 + a * 0.5, z0 + a * 0.5 + 0.1, 0.23, 0.23)
    _objeto_de("respiros", f, M["ferro"])
    pontos = []
    for r in lista:
        z = parede + 0.14 + r.get("acima", 1.8) + 0.2
        geo.vazio("ponto.fumaca_respiro", local=(r["x"], -r["y"], z))
        pontos.append([round(r["x"], 3), round(r["y"], 3), round(z + 0.05, 3)])
    return pontos
