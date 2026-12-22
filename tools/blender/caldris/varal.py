"""Varal com roupa ao vento (D-219): o pano é uma malha com barriga, presa na corda e solta embaixo. Fica fora de
moveis.py para a chave do cache dos outros móveis não mudar."""
import math

from caldris.objetos import _mat
from construcoes.casa import _bm_caixa as cx, _objeto_de as ob
from nucleo import materiais

CORDA = 1.95


def _pano(bm, dentro, x0, x1, z0, fase, desvio, forca=1.0, passo=0.05, esp=0.018):
    """Pano pendurado: `dentro(x, z)` recorta a peça; a onda corre pela largura e cresce para a barra."""
    nx, nz = round((x1 - x0) / passo), round((CORDA - z0) / passo)
    px, pz = (x1 - x0) / nx, (CORDA - z0) / nz
    f = 2 * math.pi * fase

    def onda(x, z):
        q = (CORDA - z) / 1.2                       # 0 na corda, 1 na barra do lençol
        return forca * q ** 1.3 * (0.09 * math.sin(f + desvio) + 0.10 * math.sin(f - 6.5 * x + desvio) + 0.05)

    def vert(i, j, lado):
        k = (i, j, lado)
        if k not in vs:
            x, z = x0 + i * px, z0 + j * pz
            vs[k] = bm.verts.new((x, onda(x, z) + lado * esp, z + 0.25 * abs(onda(x, z))))
        return vs[k]

    vs = {}
    cel = {(i, j) for i in range(nx) for j in range(nz) if dentro(x0 + (i + 0.5) * px, z0 + (j + 0.5) * pz)}
    for i, j in cel:
        c = [(i, j), (i + 1, j), (i + 1, j + 1), (i, j + 1)]
        bm.faces.new([vert(*p, -1) for p in c])
        bm.faces.new([vert(*p, 1) for p in reversed(c)])
        for (a, b), viz in zip(zip(c, c[1:] + c[:1]), [(i, j - 1), (i + 1, j), (i, j + 1), (i - 1, j)]):
            if viz not in cel:
                bm.faces.new([vert(*b, -1), vert(*a, -1), vert(*a, 1), vert(*b, 1)])


def varal(el, fase):
    """Dois postes, lençol, camisa e um par de meias. 3 x 0,6, altura 2.1."""
    M = _mat()
    linho = materiais.material("varal_linho", "linho", k=0.2, oa=0.8, luz_min=0.15)

    def postes(bm):
        for x in (-1.4, 1.4):
            cx(bm, x - 0.05, x + 0.05, -0.05, 0.05, 0.0, 2.05)
            cx(bm, x - 0.05, x + 0.05, -0.28, 0.28, 0.0, 0.07)
        cx(bm, -1.4, 1.4, -0.015, 0.015, 1.93, 1.96)
    ob("varal_postes", postes, M["madeira"])
    ob("varal_lencol", lambda bm: _pano(bm, lambda x, z: True, -1.25, -0.3, 0.78, fase, 0.0), linho, suave=True)

    def camisa(x, z):
        u = abs(x - 0.27)
        return u < 0.25 or (z > 1.45 and u < 0.45 and z > 1.45 + (u - 0.25) * 0.4)
    ob("varal_camisa", lambda bm: _pano(bm, camisa, -0.18, 0.72, 1.1, fase, 1.1), M["fumo"], suave=True)
    for n, (x, z) in enumerate(((0.90, 1.50), (1.12, 1.55))):
        ob("varal_meia_%d" % n, lambda bm, x=x, z=z: _pano(bm, lambda a, b: a < x + 0.10 or b < z + 0.12, x, x + 0.17, z,
                                                         fase, 2.0 + n, 1.6), linho, suave=True)
    return None


FORMAS = {"varal": varal}
