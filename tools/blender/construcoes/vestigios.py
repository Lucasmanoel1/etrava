"""Vestígios (D-227): coisas pequenas que alguém deixou no chão e que o jogador pode examinar.

Mesma convenção de `construcoes/objetos.py`: cada forma é `f(el, fase)`, centrada na origem, em metros do jogo
(x = leste; Y do Blender = -y do jogo). São baixas de propósito: enfeitam sem tampar gente nem porta.
"""
import math
import random

from mathutils import Vector

from construcoes.casa import _bm_caixa as cx, _diagonal as diag, _objeto_de as ob
from construcoes.objetos import _bola, _cil, _m
from nucleo import materiais


def _mat():
    M = _m()
    K = materiais.material

    def liso(nome, rampa, **k):
        return K("vest_" + nome, rampa, k=0.15, oa=0.6, linhas=False, **k)
    M.update(verm=liso("verm", "tecido_vermelho"), azul=liso("azul", "tecido_azul"), oliva=liso("oliva", "tecido_oliva"),
             cinza=liso("cinza", "tecido_cinza"), folha=liso("folha", "folha_macieira"), seca=liso("seca", "palha"),
             lousa=liso("lousa", "ardosia"), papel=liso("papel", "linho", luz_min=0.35), latao=liso("latao", "latao"),
             ferrug=liso("ferrug", "ferrugem"), osso=liso("osso", "pedra_clara", luz_min=0.2), flor=liso("flor", "flor_branca"),
             lilas=liso("lilas", "flor_violeta"), barro=liso("barro", "ferrugem"),
             giz=K("vest_giz", "linho", k=0.0, oa=0.0, linhas=False, contorno=False, luz_min=0.45),
             cinzas=K("vest_cinzas", "pedra", k=0.3, oa=0.5, linhas=False, contorno=False))
    return M


def _vela(bm, x, y, h):
    _cil(bm, x, y, 0.0, h, 0.035, 0.03, seg=7)


def _chama(nome, pts, M, fase):
    def f(bm):
        for i, (x, y, z) in enumerate(pts):
            s = 1.0 + 0.18 * math.sin(2 * math.pi * (fase + i * 0.37))
            _bola(bm, (x, y, z + 0.05 * s), 0.032, (0.8, 0.8, 1.7 * s), sub=1)
    ob(nome, f, M["fogo"])


def flores(el, fase):
    """Ramo de flores do campo deitado, amarrado com um pano."""
    M, r = _mat(), random.Random(3)
    pontas = [(0.28 + r.uniform(-.07, .1), r.uniform(-.17, .17), r.uniform(.05, .13)) for _ in range(9)]
    ob("caules", lambda bm: [diag(bm, Vector((-0.28, y * 0.2, 0.04)), Vector((x, y, z)), 0.02) for x, y, z in pontas], M["folha"])
    ob("flor_a", lambda bm: [_bola(bm, p, 0.05, (1, 1, .7), sub=1) for p in pontas[::2]], M["flor"])
    ob("flor_b", lambda bm: [_bola(bm, p, 0.045, (1, 1, .7), sub=1) for p in pontas[1::2]], M["lilas"])
    ob("laco", lambda bm: _bola(bm, (-0.1, 0, 0.05), 0.06, (.7, 1.1, .8), sub=1), M["verm"])


def cavalinho(el, fase):
    """Cavalo de madeira de criança, tombado de lado; falta uma roda."""
    M = _mat()

    def corpo(bm):
        cx(bm, -0.22, 0.2, -0.1, 0.1, 0.03, 0.15)
        diag(bm, Vector((0.17, 0.05, 0.09)), Vector((0.33, 0.24, 0.09)), 0.1)
        diag(bm, Vector((0.31, 0.24, 0.09)), Vector((0.44, 0.18, 0.09)), 0.08)
        for x in (-0.18, 0.15):
            diag(bm, Vector((x, -0.08, 0.05)), Vector((x + .02, -0.3, 0.05)), 0.05)
            diag(bm, Vector((x, -0.08, 0.13)), Vector((x - .02, -0.3, 0.14)), 0.05)
    ob("cavalo", corpo, M["clara"])
    ob("sela", lambda bm: cx(bm, -0.08, 0.07, -0.105, 0.11, 0.02, 0.16), M["verm"])
    ob("rodas", lambda bm: [_cil(bm, x, -0.31, 0.02, 0.06, 0.08, seg=10) for x in (-0.18, 0.17)], M["escura"])


def botas(el, fase):
    M = _mat()

    def par(bm):
        for x, inc in ((-0.13, 0.0), (0.13, 0.05)):
            _cil(bm, x + inc, 0.05, 0.05, 0.36, 0.075, 0.085, seg=9)
            _bola(bm, (x + inc, -0.08, 0.06), 0.09, (.85, 1.5, .7), sub=1, chao=0.0)
    ob("botas", par, M["couro"])
    ob("solas", lambda bm: [cx(bm, x - .07, x + .08, -0.2, 0.12, 0.0, 0.03) for x in (-0.13, 0.17)], M["escura"])


def balde(el, fase):
    M = _mat()

    def b(bm):
        _cil(bm, 0, 0, 0.0, 0.34, 0.15, 0.2, seg=12)
    ob("balde", b, M["tabuado"], suave=True)
    ob("aros", lambda bm: (_cil(bm, 0, 0, 0.05, 0.08, 0.165, seg=12), _cil(bm, 0, 0, 0.27, 0.3, 0.203, seg=12)), M["ferro"])
    ob("agua", lambda bm: _cil(bm, 0, 0, 0.335, 0.345, 0.17, seg=12), M["agua"])
    ob("alca", lambda bm: [diag(bm, Vector((.2 * math.cos(a), 0, .34 + .17 * math.sin(a))), Vector((.2 * math.cos(b_), 0, .34 + .17 * math.sin(b_))), .018)
                          for a, b_ in ((i * math.pi / 6, (i + 1) * math.pi / 6) for i in range(6))], M["ferro"])


def velas(el, fase):
    """Tocos de vela derretidos sobre uma pedra chata. Ardem."""
    M = _mat()
    pts = [(-0.13, 0.03, 0.2), (0.02, -0.08, 0.13), (0.14, 0.05, 0.25), (0.0, 0.13, 0.1)]
    ob("base", lambda bm: _bola(bm, (0, 0, 0.0), 0.28, (1.1, .85, .22), sub=2, ruido=.25, chao=0.0), M["pedra"])
    ob("velas", lambda bm: [_cil(bm, x, y, 0.03, z, 0.04, 0.032, seg=7) for x, y, z in pts], M["papel"])
    _chama("chamas", pts[:3], M, fase)
    return {"luz0": [0, 0, 0.3]}


def roda(el, fase):
    """Roda de carroça deitada, com um raio partido."""
    M = _mat()

    def aro(bm):
        n = 16
        for i in range(n):
            a, b = 2 * math.pi * i / n, 2 * math.pi * (i + 1) / n
            if i == 5:
                continue
            diag(bm, Vector((.42 * math.cos(a), .42 * math.sin(a), .06)), Vector((.42 * math.cos(b), .42 * math.sin(b), .06)), .075)
        for i in range(7):
            a = 2 * math.pi * i / 7
            L = .2 if i == 3 else .41
            diag(bm, Vector((0, 0, .06)), Vector((L * math.cos(a), L * math.sin(a), .06)), .05)
        _cil(bm, 0, 0, 0.0, .15, .09, seg=9)
    ob("roda", aro, M["escura"])


def fogueira_fria(el, fase):
    M, r = _mat(), random.Random(9)
    ob("cinza", lambda bm: _bola(bm, (0, 0, 0), .3, (1, 1, .16), sub=2, ruido=.3, chao=0.0), M["cinzas"])
    ob("pedras", lambda bm: [_bola(bm, (.38 * math.cos(a), .38 * math.sin(a), .05), r.uniform(.08, .12), (1.1, 1, .8), sub=1, ruido=.4, sem=a, chao=0.0)
                            for a in (i * math.pi / 4.5 for i in range(9))], M["pedra"])
    ob("ticao", lambda bm: (diag(bm, Vector((-.22, -.06, .06)), Vector((.16, .1, .1)), .07), diag(bm, Vector((.05, -.2, .06)), Vector((-.05, .15, .12)), .06)), M["breu"])


def pilha_pedras(el, fase):
    """Pedras empilhadas uma a uma, por quem passa."""
    M = _mat()
    ob("pilha", lambda bm: [_bola(bm, (dx, dy, z), rr, (1.25, 1, .55), sub=1, ruido=.35, sem=z * 9, chao=0.0) for dx, dy, z, rr in
                           ((-.16, .05, .06, .2), (.17, -.03, .06, .19), (0, .12, .08, .19), (.02, 0, .22, .19), (-.02, .02, .35, .15), (.02, 0, .46, .11), (0, 0, .54, .07))], M["pedra"])


def trouxa(el, fase):
    M = _mat()
    ob("trouxa", lambda bm: _bola(bm, (0, 0, .17), .26, (1.15, .95, .8), sub=2, ruido=.2, chao=0.0), M["azul"], suave=True)
    ob("no", lambda bm: (diag(bm, Vector((0, 0, .34)), Vector((.13, .05, .46)), .06), diag(bm, Vector((0, 0, .34)), Vector((-.12, .03, .45)), .055)), M["azul"])
    ob("cabo", lambda bm: diag(bm, Vector((-.5, -.17, .03)), Vector((.42, .2, .3)), .035), M["clara"])


def ferramentas(el, fase):
    """Enxada e pá largadas em cruz."""
    M = _mat()
    ob("cabos", lambda bm: (diag(bm, Vector((-.55, -.12, .04)), Vector((.45, .15, .05)), .04), diag(bm, Vector((-.4, .28, .05)), Vector((.42, -.22, .09)), .04)), M["clara"])
    ob("laminas", lambda bm: (cx(bm, .42, .56, .03, .28, .02, .06), _bola(bm, (.5, -.27, .05), .13, (1.2, .9, .25), sub=1, chao=0.0)), M["ferro"])


def cesto_macas(el, fase):
    M, r = _mat(), random.Random(5)
    ob("cesto", lambda bm: _cil(bm, 0, 0, 0, .24, .2, .27, seg=12), M["palha"], suave=True)
    ob("macas", lambda bm: [_bola(bm, (r.uniform(-.17, .17), r.uniform(-.17, .17), .26 + r.uniform(-.01, .05)), .065, sub=1) for _ in range(11)], M["verm"])
    ob("caida", lambda bm: _bola(bm, (.38, -.14, .06), .065, sub=1), M["verm"])


def cacos(el, fase):
    """Um pote de barro quebrado; metade ainda de pé."""
    M, r = _mat(), random.Random(21)
    ob("fundo", lambda bm: _cil(bm, 0, 0, 0, .14, .13, .17, seg=9), M["barro"])
    ob("dentro", lambda bm: _cil(bm, 0, 0, .13, .145, .14, seg=9), M["breu"])
    ob("cacos", lambda bm: [diag(bm, Vector((x, y, .02)), Vector((x + r.uniform(-.09, .09), y + r.uniform(-.09, .09), .03)), .07)
                           for x, y in ((.28, .1), (-.26, -.12), (.15, -.26), (-.2, .22), (.36, -.1))], M["barro"])


def mural(el, fase):
    """Quadro de avisos com papéis pregados uns por cima dos outros."""
    M, r = _mat(), random.Random(8)

    def pau(bm):
        for x in (-.62, .62):
            cx(bm, x - .05, x + .05, -.05, .05, 0, 1.6)
        cx(bm, -.72, .72, -.04, .04, 1.52, 1.62)
    ob("postes", pau, M["escura"])
    ob("quadro", lambda bm: cx(bm, -.62, .62, -.03, .03, .62, 1.5), M["tabuado"])

    def papeis(bm, lista):
        for x, z, w, h in lista:
            cx(bm, x, x + w, -.055, -.035, z, z + h)
    ob("papeis", lambda bm: papeis(bm, ((-.56, .98, .3, .42), (-.2, 1.1, .26, .3), (.12, .92, .34, .5), (-.24, .7, .26, .32), (.2, .67, .22, .2))), M["papel"])
    ob("velho", lambda bm: papeis(bm, ((-.52, .7, .22, .24), (.42, 1.2, .16, .22))), M["seca"])
    ob("linhas", lambda bm: [cx(bm, x, x + w, -.062, -.054, z, z + .018) for x, z, w in
                             [(-.52, 1.32 - i * .06, .2 - .05 * (i % 2)) for i in range(5)] + [(.16, 1.33 - i * .065, .25 - .07 * (i % 3 == 2)) for i in range(6)]
                             + [(-.2, .94 - i * .06, .17) for i in range(3)]], M["breu"])


def altar(el, fase):
    """Caixote com três bonés de turno, uma lamparina e fichas: quem não voltou da fábrica."""
    M = _mat()
    ob("caixote", lambda bm: cx(bm, -.42, .42, -.26, .26, 0, .36), M["tabuado"])
    ob("ripas", lambda bm: [cx(bm, -.44, .44, -.28, -.26, z, z + .07) for z in (.03, .25)], M["escura"])

    def bone(bm, x, y):
        _bola(bm, (x, y, .38), .12, (1, 1, .62), sub=2, chao=.36)
        cx(bm, x - .09, x + .09, y - .2, y - .08, .36, .385)
    ob("bone_a", lambda bm: bone(bm, -.25, .06), M["cinza"])
    ob("bone_b", lambda bm: bone(bm, .03, .1), M["azul"])
    ob("bone_c", lambda bm: bone(bm, .28, .04), M["cinza"])
    ob("toco", lambda bm: (_cil(bm, -.05, -.18, .36, .47, .03, seg=7), _cil(bm, .12, -.19, .36, .43, .03, seg=7)), M["papel"])
    _chama("chama", [(-.05, -.18, .47), (.12, -.19, .43)], M, fase)
    return {"luz0": [0, .15, .6]}


def pesca(el, fase):
    """Vara de pesca encostada num balde virado, lata de isca."""
    M = _mat()
    ob("balde", lambda bm: _cil(bm, 0, 0, 0, .28, .19, .15, seg=12), M["tabuado"], suave=True)
    ob("vara", lambda bm: diag(bm, Vector((-.12, .1, .02)), Vector((.5, -.18, 1.05)), .03), M["clara"])
    ob("lata", lambda bm: _cil(bm, .3, .18, 0, .1, .06, seg=9), M["ferrug"])


def engrenagem(el, fase):
    M = _mat()

    def eng(bm):
        _cil(bm, 0, 0, .02, .1, .3, seg=18)
        for i in range(12):
            if i == 4:
                continue
            a = 2 * math.pi * i / 12
            diag(bm, Vector((.27 * math.cos(a), .27 * math.sin(a), .06)), Vector((.39 * math.cos(a), .39 * math.sin(a), .06)), .085)
    ob("engrenagem", eng, M["ferrug"])
    ob("furo", lambda bm: _cil(bm, 0, 0, .1, .108, .08, seg=10), M["breu"])


def ossada(el, fase):
    """Costelas e crânio de um animal de carga, meio enterrados."""
    M = _mat()

    def costelas(bm):
        for i in range(5):
            x = -.32 + i * .13
            h = .3 - .03 * abs(i - 1)
            for s in (-1, 1):
                diag(bm, Vector((x, s * .2, 0)), Vector((x + .02, s * .17, h * .7)), .035)
                diag(bm, Vector((x + .02, s * .17, h * .7)), Vector((x + .03, 0, h)), .035)
        diag(bm, Vector((-.38, 0, .28)), Vector((.3, 0, .27)), .05)
    ob("costelas", costelas, M["osso"])
    ob("cranio", lambda bm: (_bola(bm, (.5, -.05, .1), .12, (1, .85, .8), sub=1), diag(bm, Vector((.55, -.05, .09)), Vector((.76, -.1, .05)), .1)), M["osso"])


def tigela(el, fase):
    M = _mat()
    ob("tigela", lambda bm: _cil(bm, 0, 0, 0, .09, .1, .16, seg=12), M["barro"], suave=True)
    ob("resto", lambda bm: _cil(bm, 0, 0, .085, .094, .13, seg=12), M["seca"])
    ob("osso", lambda bm: diag(bm, Vector((.2, .06, .02)), Vector((.37, .13, .02)), .035), M["osso"])


def amarelinha(el, fase):
    """Amarelinha riscada a giz, oito casas; a última está apagada pela metade."""
    M = _mat()
    e = .018

    def ret(bm, x0, x1, y0, y1):
        for a, b, c, d in ((x0, x1, y0, y0 + e * 2), (x0, x1, y1 - e * 2, y1), (x0, x0 + e * 2, y0, y1), (x1 - e * 2, x1, y0, y1)):
            cx(bm, a, b, c, d, .004, .012)

    def riscos(bm):
        x = -1.55
        for casas in (1, 1, 2, 1, 2):
            if casas == 1:
                ret(bm, x, x + .5, -.25, .25)
            else:
                ret(bm, x, x + .5, -.5, 0.02)
                ret(bm, x, x + .5, -.02, .5)
            x += .5
        for i in range(8):
            if i in (5, 6):
                continue
            a, b = -math.pi / 2 + i * math.pi / 8, -math.pi / 2 + (i + 1) * math.pi / 8
            diag(bm, Vector((x + .45 * math.cos(a), .45 * math.sin(a), .008)), Vector((x + .45 * math.cos(b), .45 * math.sin(b), .008)), .035)
    ob("giz", riscos, M["giz"])
    ob("pedrinha", lambda bm: _bola(bm, (-.3, .24, .03), .05, (1.2, 1, .6), sub=1, chao=0.0), M["pedra"])


def carta(el, fase):
    """Papéis presos embaixo de uma pedra."""
    M = _mat()
    ob("papeis", lambda bm: (diag(bm, Vector((-.2, -.02, .012)), Vector((.18, .05, .012)), .02), cx(bm, -.2, .16, -.16, .12, .004, .016), cx(bm, -.08, .26, -.08, .2, .016, .026)), M["papel"])
    ob("pedra", lambda bm: _bola(bm, (.03, .02, .06), .1, (1.2, 1, .7), sub=1, ruido=.4, chao=0.02), M["pedra"])


def fitas(el, fase):
    """Vara fincada com tiras de pano amarradas, uma por pedido."""
    M = _mat()
    ob("vara", lambda bm: diag(bm, Vector((0, 0, 0)), Vector((.05, .02, 1.35)), .05), M["escura"])

    def tira(bm, z, lado, L):
        diag(bm, Vector((.03, 0, z)), Vector((.03 + lado * L, -.05, z - .1)), .05)
        diag(bm, Vector((.03 + lado * L, -.05, z - .1)), Vector((.03 + lado * (L + .04), -.06, z - .3)), .045)
    for i, (z, lado, L, c) in enumerate(((1.26, 1, .16, "verm"), (1.14, -1, .14, "papel"), (1.0, 1, .12, "azul"), (.86, -1, .15, "oliva"), (.72, 1, .13, "papel"))):
        ob("tira%d" % i, lambda bm, z=z, lado=lado, L=L: tira(bm, z, lado, L), M[c])


def garrafas(el, fase):
    M = _mat()
    ob("de_pe", lambda bm: [(_cil(bm, x, y, 0, .2, .055, seg=8), _cil(bm, x, y, .2, .31, .025, .02, seg=6)) for x, y in ((-.15, .05), (.02, .14))], M["oliva"])
    ob("deitada", lambda bm: (diag(bm, Vector((.08, -.12, .055)), Vector((.28, -.05, .055)), .1), diag(bm, Vector((.28, -.05, .055)), Vector((.39, -.01, .055)), .04)), M["oliva"])


def cavalete(el, fase):
    """Cavalete com uma tábua serrada até a metade."""
    M = _mat()

    def pes(bm):
        for x in (-.4, .4):
            diag(bm, Vector((x, -.22, 0)), Vector((x, 0, .55)), .055)
            diag(bm, Vector((x, .22, 0)), Vector((x, 0, .55)), .055)
        cx(bm, -.48, .48, -.04, .04, .5, .57)
    ob("cavalete", pes, M["escura"])
    ob("tabua", lambda bm: (cx(bm, -.7, .08, -.13, .13, .57, .62), cx(bm, .1, .55, -.13, .13, .57, .62), cx(bm, .08, .1, -.13, .02, .57, .62)), M["clara"])
    ob("po", lambda bm: _bola(bm, (.1, -.1, 0), .2, (1.2, .9, .16), sub=1, chao=0.0), M["seca"])


def vasos(el, fase):
    M, r = _mat(), random.Random(12)
    for i, (x, y, k) in enumerate(((-.25, .02, 1.0), (.05, .1, 1.2), (.28, -.04, .85))):
        ob("vaso%d" % i, lambda bm, x=x, y=y, k=k: _cil(bm, x, y, 0, .2 * k, .09 * k, .13 * k, seg=9), M["barro"])
        ob("planta%d" % i, lambda bm, x=x, y=y, k=k: [_bola(bm, (x + r.uniform(-.08, .08), y + r.uniform(-.08, .08), .24 * k + r.uniform(0, .12)), .075, (1, 1, .9), sub=1) for _ in range(5)], M["folha"])
    ob("flor", lambda bm: [_bola(bm, (.05 + dx, .06 + dy, .42), .035, sub=1) for dx, dy in ((-.05, 0), (.06, .03), (0, -.05))], M["verm"])


def lenha(el, fase):
    M = _mat()

    def pilha(bm):
        for fileira, n in enumerate((4, 3, 2)):
            for i in range(n):
                y = (i - (n - 1) / 2) * .17
                diag(bm, Vector((-.38, y, .08 + fileira * .14)), Vector((.38, y + .01, .08 + fileira * .14)), .14)
    ob("lenha", pilha, M["madeira"])


FORMAS = {f.__name__: f for f in (flores, cavalinho, botas, balde, velas, roda, fogueira_fria, pilha_pedras, trouxa, ferramentas,
                                  cesto_macas, cacos, mural, altar, pesca, engrenagem, ossada, tigela, amarelinha, carta, fitas,
                                  garrafas, cavalete, vasos, lenha)}
