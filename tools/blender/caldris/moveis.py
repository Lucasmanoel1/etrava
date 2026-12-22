"""Móveis e objetos de Fornal, segunda leva (D-211): o que faltava para as casas do Fundo e do Meio parecerem usadas.

Mesmo contrato de `caldris/interior.py`: `f(el, fase)` monta o objeto centrado na origem, dentro da pegada de
content/props/caldris.yaml (x = leste; Y do Blender = -y do jogo; a parede fica ao norte, +Y) e devolve, quando
há luz, os pontos do mundo (`luz0`). `FORMAS` é somado ao de objetos.py. Sem texto legível.
"""
import random

from mathutils import Vector

from caldris.interior import _horx, _pes
from caldris.objetos import _mat
from caldris.pecas_caldris import cilindro, tronco_q
from construcoes.casa import _bm_caixa as cx, _diagonal as diag, _objeto_de as ob
from construcoes.objetos import _bola


def _hory(bm, x, y0, y1, z, r, seg=10):
    """Cilindro deitado ao longo de Y."""
    import bmesh
    res = bmesh.ops.create_cone(bm, cap_ends=True, segments=seg, radius1=r, radius2=r, depth=y1 - y0)
    for v in res["verts"]:
        v.co = Vector((x + v.co.x, (y0 + y1) / 2 + v.co.z, z + v.co.y))


def armario(el, fase):
    """Armário de duas portas, uma entreaberta, com trouxa em cima. 1 x 1, altura 2."""
    M = _mat()

    def corpo(bm):
        cx(bm, -0.46, 0.46, -0.05, 0.45, 0.08, 1.75)
        cx(bm, -0.5, 0.5, -0.1, 0.48, 1.75, 1.84)
        cx(bm, -0.48, 0.48, -0.08, 0.46, 0.0, 0.1)
        cx(bm, 0.02, 0.43, -0.09, -0.05, 0.16, 1.7)
    ob("armario_corpo", corpo, M["madeira"])

    def porta(bm):
        cx(bm, -0.43, -0.02, -0.09, -0.05, 0.16, 1.7)
        for z in (0.24, 0.98):
            cx(bm, 0.08, 0.37, -0.105, -0.09, z, z + 0.6)
            cx(bm, -0.37, -0.08, -0.105, -0.09, z, z + 0.6)
    ob("armario_porta", porta, M["clara"])
    ob("armario_puxador", lambda bm: [cx(bm, x - 0.02, x + 0.02, -0.13, -0.09, 0.86, 0.96) for x in (-0.06, 0.06)],
       M["latao"])
    ob("armario_trouxa", lambda bm: cx(bm, -0.34, 0.1, 0.02, 0.38, 1.84, 2.0), M["pano"])
    return None


def fogao(el, fase):
    """Fogão de ferro com boca acesa (gás), chapa com panela e chaleira e o cano subindo. 1 x 1, altura 2.5."""
    M = _mat()

    def corpo(bm):
        _pes(bm, -0.42, 0.42, -0.3, 0.4, 0.2, 0.04)
        cx(bm, -0.44, 0.44, -0.32, 0.42, 0.18, 0.86)
        cx(bm, -0.48, 0.48, -0.36, 0.44, 0.86, 0.93)
        cilindro(bm, 0.22, 0.28, 0.93, 2.45, 0.08, 0.08, seg=10)
        cilindro(bm, 0.22, 0.28, 1.6, 1.68, 0.11, 0.11, seg=10)
    ob("fogao_ferro", corpo, M["ferro"])
    ob("fogao_boca", lambda bm: cx(bm, -0.24, 0.1, -0.335, -0.32, 0.36, 0.6), M["vidro"])

    def panela(bm):
        cilindro(bm, -0.2, 0.0, 0.93, 1.16, 0.17, 0.19, seg=12)
        cilindro(bm, 0.2, -0.12, 0.93, 1.08, 0.12, 0.09, seg=10)
        cx(bm, -0.46, 0.46, -0.4, -0.37, 0.76, 0.79)
    ob("fogao_panela", panela, M["ferro2"])
    ob("fogao_latao", lambda bm: (cx(bm, 0.18, 0.22, -0.13, -0.11, 1.08, 1.2), cx(bm, 0.2, 0.36, -0.35, -0.32, 0.4, 0.5)),
       M["latao"])
    return {"luz0": [0.0, 0.5, 0.5]}


def estante(el, fase):
    """Estante de tábua com latas, caixas e potes desiguais. 2 x 0,6, altura 1,95."""
    M = _mat()
    niveis = (0.12, 0.62, 1.12, 1.6)

    def tabuas(bm):
        for x in (-0.96, 0.92):
            cx(bm, x, x + 0.05, -0.2, 0.28, 0.0, 1.9)
        for z in niveis:
            cx(bm, -0.95, 0.95, -0.2, 0.28, z - 0.04, z)
        cx(bm, -0.95, 0.95, 0.25, 0.28, 0.1, 1.9)
    ob("estante_tabuas", tabuas, M["madeira"])
    r = random.Random(11)
    itens = {"latao": [], "pano": [], "clara": [], "ferro2": []}
    for z in niveis:
        x = -0.84
        while x < 0.76:
            m = r.choice(list(itens))
            larg = r.uniform(0.12, 0.3)
            if r.random() < 0.82:
                itens[m].append((x, larg, z, r.uniform(0.16, 0.36), r.random() < 0.5))
            x += larg + r.uniform(0.03, 0.1)
    for m, lista in itens.items():
        def monta(bm, lista=lista):
            for x, larg, z, alt, redondo in lista:
                if redondo:
                    cilindro(bm, x + larg / 2, 0.03, z, z + alt, larg / 2, larg / 2.3, seg=10)
                else:
                    cx(bm, x, x + larg, -0.13, 0.18, z, z + alt)
        if lista:
            ob("estante_" + m, monta, M[m])
    return None


def torno(el, fase):
    """Torno de oficina: barramento de ferro, volante grande com correia, peça de latão entre as pontas. 2 x 1, alt. 1.7."""
    M = _mat()

    def corpo(bm):
        for x in (-0.75, 0.75):
            tronco_q(bm, x, 0.0, 0.0, 0.8, 0.2, 0.13)
        cx(bm, -0.95, 0.95, -0.2, 0.2, 0.8, 0.95)
        cx(bm, -0.85, -0.4, -0.2, 0.2, 0.95, 1.35)
        cx(bm, 0.6, 0.85, -0.14, 0.14, 0.95, 1.28)
        cx(bm, -0.1, 0.15, -0.26, 0.24, 0.95, 1.08)
    ob("torno_corpo", corpo, M["ferro"])

    def volante(bm):
        _horx(bm, -0.98, -0.9, 0.0, 1.17, 0.46, seg=20)
        _horx(bm, -0.38, -0.3, 0.0, 1.17, 0.13, seg=14)
        _hory(bm, 0.03, -0.42, -0.26, 1.02, 0.07, seg=10)
    ob("torno_volante", volante, M["ferro2"])

    def peca(bm):
        _horx(bm, -0.3, 0.6, 0.0, 1.17, 0.045, seg=10)
        _horx(bm, -0.02, 0.18, 0.0, 1.17, 0.08, seg=10)
        cx(bm, 0.0, 0.05, -0.3, -0.05, 1.08, 1.14)
    ob("torno_latao", peca, M["latao"])
    ob("torno_aparas", lambda bm: [cx(bm, x, x + 0.1, -0.36, -0.27, 0.0, 0.03) for x in (-0.3, 0.05, 0.3)], M["latao"])
    return None


def beliche(el, fase):
    """Beliche de ferro com dois colchões, cobertor caído e escadinha. 1 x 2, altura 1.9."""
    M = _mat()

    def armacao(bm):
        for x in (-0.44, 0.44):
            for y in (-0.93, 0.93):
                cx(bm, x - 0.035, x + 0.035, y - 0.035, y + 0.035, 0.0, 1.85)
        for z in (0.32, 1.22):
            cx(bm, -0.46, 0.46, -0.95, 0.95, z, z + 0.05)
        for z in (0.7, 1.6, 1.82):
            for y in (-0.93, 0.93):
                cx(bm, -0.44, 0.44, y - 0.02, y + 0.02, z, z + 0.04)
        for k in range(5):
            cx(bm, 0.45, 0.5, -0.85, -0.5, 0.3 + k * 0.24, 0.33 + k * 0.24)
        for y in (-0.86, -0.5):
            cx(bm, 0.45, 0.5, y - 0.02, y + 0.02, 0.0, 1.5)
    ob("beliche_ferro", armacao, M["ferro"])
    ob("beliche_colchao", lambda bm: [cx(bm, -0.42, 0.42, -0.9, 0.9, z, z + 0.12) for z in (0.37, 1.27)], M["pano"])

    def coberta(bm):
        cx(bm, -0.44, 0.44, -0.85, 0.25, 0.49, 0.53)
        cx(bm, 0.42, 0.455, -0.6, 0.1, 0.24, 0.53)
        cx(bm, -0.44, 0.44, -0.85, 0.0, 1.39, 1.44)
        cx(bm, 0.42, 0.455, -0.3, 0.0, 1.05, 1.44)
    ob("beliche_coberta", coberta, M["fumo"])
    ob("beliche_travesseiro", lambda bm: [cx(bm, -0.28, 0.28, 0.5, 0.84, z, z + 0.09) for z in (0.49, 1.39)], M["clara"])
    return None


def varal(el, fase):
    """Varal de dois postes com lençol, camisa e meias. 3 x 0,6, altura 2.1."""
    M = _mat()

    def postes(bm):
        for x in (-1.4, 1.4):
            cx(bm, x - 0.05, x + 0.05, -0.05, 0.05, 0.0, 2.05)
            cx(bm, x - 0.05, x + 0.05, -0.28, 0.28, 0.0, 0.07)
        cx(bm, -1.4, 1.4, -0.015, 0.015, 1.93, 1.96)
    ob("varal_postes", postes, M["madeira"])

    def claro(bm):
        cx(bm, -1.25, -0.3, -0.03, 0.03, 0.75, 1.95)
        cx(bm, 1.0, 1.1, -0.03, 0.03, 1.5, 1.95)
        cx(bm, 1.15, 1.25, -0.03, 0.03, 1.55, 1.95)
    ob("varal_lencol", claro, M["pano"])

    def camisa(bm):
        cx(bm, -0.05, 0.5, -0.04, 0.04, 1.1, 1.95)
        cx(bm, -0.22, -0.05, -0.04, 0.04, 1.4, 1.95)
        cx(bm, 0.5, 0.67, -0.04, 0.04, 1.4, 1.95)
    ob("varal_camisa", camisa, M["fumo"])
    return None


def relogio_ponto(el, fase):
    """Relógio de ponto: caixa alta de madeira, mostrador claro, alavanca de latão e o quadro das fichas. 1 x 0,5, 2.2."""
    M = _mat()

    def caixa(bm):
        cx(bm, -0.42, 0.06, -0.02, 0.24, 0.0, 1.95)
        cx(bm, -0.46, 0.1, -0.06, 0.25, 1.95, 2.05)
        cx(bm, -0.32, -0.04, -0.04, 0.25, 2.05, 2.15)
        cx(bm, 0.12, 0.48, 0.14, 0.24, 0.75, 1.75)
    ob("ponto_caixa", caixa, M["madeira"])

    def rosto(bm):
        _hory(bm, -0.18, -0.05, -0.02, 1.62, 0.18, seg=18)
    ob("ponto_mostrador", rosto, M["pano"])

    def ponteiros(bm):
        cx(bm, -0.19, -0.17, -0.06, -0.05, 1.62, 1.76)
        cx(bm, -0.18, -0.08, -0.06, -0.05, 1.61, 1.63)
        cx(bm, -0.34, -0.02, -0.04, -0.02, 0.98, 1.08)
    ob("ponto_ferro", ponteiros, M["ferro2"])

    def latao(bm):
        cx(bm, 0.02, 0.06, -0.12, -0.02, 1.0, 1.05)
        for i in range(4):
            for j in range(3):
                cx(bm, 0.16 + j * 0.1, 0.22 + j * 0.1, 0.11, 0.14, 0.84 + i * 0.22, 0.94 + i * 0.22)
        cx(bm, -0.24, -0.12, -0.03, -0.02, 0.4, 0.8)
    ob("ponto_latao", latao, M["latao"])
    return None


def lousa(el, fase):
    """Lousa de escala sobre cavalete, riscada de giz sem letra. 2 x 0,5, altura 1.9."""
    M = _mat()

    def moldura(bm):
        for x in (-0.85, 0.85):
            cx(bm, x - 0.04, x + 0.04, -0.04, 0.04, 0.0, 1.85)
            cx(bm, x - 0.04, x + 0.04, -0.22, 0.22, 0.0, 0.06)
        for z in (0.68, 1.8):
            cx(bm, -0.9, 0.9, -0.06, 0.04, z, z + 0.07)
    ob("lousa_moldura", moldura, M["clara"])
    ob("lousa_pedra", lambda bm: cx(bm, -0.82, 0.82, -0.03, 0.02, 0.74, 1.8), M["ferro"])

    def giz(bm):
        r = random.Random(4)
        for k in range(6):
            z = 1.68 - k * 0.15
            cx(bm, -0.72, -0.72 + r.uniform(0.3, 0.6), -0.045, -0.03, z, z + 0.035)
            for j in range(r.randint(1, 5)):
                cx(bm, 0.12 + j * 0.11, 0.14 + j * 0.11, -0.045, -0.03, z - 0.02, z + 0.06)
    ob("lousa_giz", giz, M["pano"])
    return None


def tanque(el, fase):
    """Tanque de lavar: cuba de laje com água de sabão, tábua de esfregar, balde e pilha de roupa. 2 x 1, altura 1.1."""
    M = _mat()

    def cuba(bm):
        cx(bm, -0.95, 0.95, -0.42, -0.32, 0.0, 0.82)
        cx(bm, -0.95, 0.95, 0.32, 0.42, 0.0, 0.82)
        for x in (-0.95, -0.05, 0.85):
            cx(bm, x, x + 0.1, -0.42, 0.42, 0.0, 0.82)
        cx(bm, -0.9, 0.9, -0.36, 0.36, 0.0, 0.5)
    ob("tanque_cuba", cuba, M["laje"])
    ob("tanque_agua", lambda bm: cx(bm, -0.86, -0.04, -0.32, 0.32, 0.5, 0.7), M["pano"])
    ob("tanque_roupa", lambda bm: (cx(bm, 0.1, 0.8, -0.28, 0.28, 0.5, 0.92), cx(bm, 0.2, 0.62, -0.2, 0.2, 0.92, 1.05)),
       M["fumo"])
    ob("tanque_tabua", lambda bm: diag(bm, Vector((-0.45, -0.3, 0.7)), Vector((-0.45, 0.32, 1.1)), 0.09), M["clara"])
    ob("tanque_torneira", lambda bm: (cilindro(bm, -0.7, 0.37, 0.82, 1.1, 0.03, 0.03, seg=8),
                                      cx(bm, -0.72, -0.68, 0.18, 0.38, 1.06, 1.1)), M["latao"])
    return None


def carvao(el, fase):
    """Monte de carvão contido por tábuas, com pá fincada. 3 x 2, altura 1.1."""
    M = _mat()

    def monte(bm):
        r = random.Random(23)
        for _ in range(150):
            x, y = r.uniform(-1.25, 1.25), r.uniform(-0.75, 0.75)
            topo = 0.95 * max(0.12, 1 - (x / 1.45) ** 2 - (y / 1.0) ** 2)
            s = r.uniform(0.09, 0.2)
            z = r.uniform(0.35, 1.0) * topo
            cx(bm, x - s, x + s, y - s * 0.8, y + s * 0.8, max(0.0, z - s * 0.7), z + s * 0.6)
        tronco_q(bm, 0, 0, 0.0, 0.6, 0.75, 0.3)
    ob("carvao_monte", monte, M["ferro"])

    def tabuas(bm):
        cx(bm, -1.45, 1.45, 0.88, 0.95, 0.0, 0.6)
        cx(bm, -1.47, -1.4, -0.7, 0.95, 0.0, 0.5)
        cx(bm, 1.4, 1.47, -0.4, 0.95, 0.0, 0.5)
        for x in (-1.3, 0.0, 1.3):
            cx(bm, x - 0.05, x + 0.05, 0.93, 0.99, 0.0, 0.75)
    ob("carvao_tabuas", tabuas, M["madeira"])
    ob("carvao_pa", lambda bm: diag(bm, Vector((0.55, -0.5, 0.45)), Vector((0.85, -0.75, 1.35)), 0.03), M["clara"])
    return None


def sacaria(el, fase):
    """Sacos empilhados em duas fiadas. 2 x 1, altura 1."""
    M = _mat()

    def sacos(bm):
        r = random.Random(8)
        for z, xs in ((0.0, (-0.66, 0.0, 0.66)), (0.36, (-0.36, 0.34)), (0.68, (0.0,))):
            for x in xs:
                for y in ((-0.22, 0.22) if z < 0.6 else (0.0,)):
                    dx = r.uniform(-0.04, 0.04)
                    _bola(bm, (x + dx, y, z + 0.19), 1.0, (0.34, 0.24, 0.2))
    ob("sacaria_sacos", sacos, M["clara"])
    return None


def guarda_ponte(el, fase):
    """Guarda da ponte do canal, ao longo de Y: viga, balaústres e corrimão de ferro. 0,5 x 2, altura 1.2."""
    M = _mat()
    ob("guarda_viga", lambda bm: cx(bm, -0.2, 0.2, -1.0, 1.0, 0.0, 0.2), M["madeira"])

    def grade(bm):
        for k in range(11):
            y = -0.86 + 1.72 * k / 10
            cx(bm, -0.04, 0.04, y - 0.025, y + 0.025, 0.2, 1.0)
        cx(bm, -0.05, 0.05, -1.0, 1.0, 0.98, 1.1)
        for y in (-0.93, 0.93):
            cx(bm, -0.1, 0.1, y - 0.07, y + 0.07, 0.0, 1.2)
    ob("guarda_grade", grade, M["ferro"])
    return None


def cordao(el, fase):
    """Cavalete da guarda fechando a ponte, ao longo de X: dois pés, travessa, tábuas em xis e o aviso. 3 x 0,5, altura 1.1."""
    M = _mat()

    def pau(bm):
        for x in (-1.35, 0.0, 1.35):
            cx(bm, x - 0.06, x + 0.06, -0.06, 0.06, 0.0, 1.1)
            cx(bm, x - 0.05, x + 0.05, -0.25, 0.25, 0.0, 0.1)
        cx(bm, -1.45, 1.45, 0.05, 0.12, 0.82, 1.0)
        cx(bm, -1.45, 1.45, 0.05, 0.12, 0.36, 0.52)
    ob("cordao_pau", pau, M["madeira"])
    ob("cordao_aviso", lambda bm: cx(bm, -0.34, 0.34, 0.12, 0.17, 0.5, 0.98), M["clara"])
    return None


def mesinha(el, fase):
    """Mesa pequena com lampião de gás, prato e caneca; um banquinho enfiado embaixo. 1 x 1, altura 1.2."""
    M = _mat()

    def mesa(bm):
        _pes(bm, -0.4, 0.4, -0.32, 0.36, 0.72, 0.035)
        cx(bm, -0.44, 0.44, -0.36, 0.4, 0.72, 0.78)
        _pes(bm, -0.18, 0.18, -0.48, -0.14, 0.42, 0.025)
        cx(bm, -0.2, 0.2, -0.5, -0.12, 0.42, 0.47)
    ob("mesinha_madeira", mesa, M["madeira"])
    ob("mesinha_lampiao", lambda bm: (cilindro(bm, 0.2, 0.15, 0.78, 0.88, 0.1, 0.06, seg=10),
                                      cilindro(bm, 0.2, 0.15, 1.1, 1.18, 0.08, 0.03, seg=10)), M["latao"])
    ob("mesinha_vidro", lambda bm: cilindro(bm, 0.2, 0.15, 0.88, 1.1, 0.06, 0.05, seg=10), M["vidro"])
    ob("mesinha_louca", lambda bm: (cilindro(bm, -0.16, -0.06, 0.78, 0.81, 0.13, 0.12, seg=12),
                                    cilindro(bm, -0.24, 0.22, 0.78, 0.9, 0.05, 0.05, seg=8)), M["ferro2"])
    return {"luz0": [0.2, -0.15, 1.0]}


FORMAS = {f.__name__: f for f in (armario, fogao, estante, torno, beliche, varal, relogio_ponto, lousa, tanque, carvao,
                                 sacaria, guarda_ponte, cordao, mesinha)}
