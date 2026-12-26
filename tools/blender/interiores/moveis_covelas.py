"""Móveis rústicos das casas de Covelas (D-243): madeira, palha, barro e pano; quase nenhum ferro.

Mesmo contrato de `interiores/moveis.py`: `f(el, fase)` monta o móvel centrado na origem dentro da pegada de
content/props/vila_casas.yaml (x = leste; Y do Blender = -y do jogo; o fundo fica ao norte, +Y; vê-se o sul e o
leste). Fica fora de moveis.py para não refazer os móveis prontos da vila.
"""
import math

from mathutils import Vector

from construcoes.casa import _bm_caixa as cx, _diagonal as diag, _objeto_de as ob
from construcoes.objetos import _bola, _cil
from interiores.moveis import _caixa_redonda, _cil_deitado, lareira as lareira_da_vila
from nucleo import materiais


def _mats():
    mt = materiais.material
    # os mesmos materiais de madeira, barro e pano de moveis.py, declarados aqui sem chamar `_mm()`: ele cria também
    # os de fogo, e a borda entre dois materiais caía num deles e acendia pixels laranja na roca
    M = {
        "madeira": mt("obj_madeira", "madeira", k=0.5, textura="casca.png", escala=1.2, oa=0.8),
        "escura": mt("obj_madeira_escura", "madeira_escura", k=0.4, textura="casca.png", escala=1.2, oa=0.7),
        "clara": mt("obj_madeira_clara", "madeira_clara", k=0.4, textura="casca.png", escala=1.5, oa=0.7),
        "tampo": mt("mov_tampo", "madeira_clara", k=0.7, textura="tabuas.png", escala=0.9, oa=0.85, linhas=False),
        "linho": mt("obj_linho", "linho", k=0.35, textura="linho.png", escala=1.2, oa=0.6, luz_min=0.15, tons=[1, 5]),
        "palha": mt("obj_palha", "palha", k=1.1, textura="colmo.png", escala=0.8, oa=0.9, linhas=False),
        "barro": mt("obj_barro", "ferrugem", k=0.1, oa=0.6),
        "breu": mt("obj_breu", "quase_preto", k=0.0, oa=0.0, linhas=False, contorno=False),
    }
    M.update({
        "almofada": mt("vl_almofada", "tecido_vermelho", k=0.3, ruido=6.0, oa=0.7, tons=[2, 4], linhas=False,
                       luz_min=0.15),
        "pano": mt("vl_pano", "tecido_azul", k=0.3, ruido=4.0, oa=0.7, tons=[2, 4], linhas=False, luz_min=0.15),
        "la": mt("vl_la", "la_crua", k=0.3, ruido=18.0, oa=0.7, tons=[2, 4], linhas=False, luz_min=0.2),
        "vime": mt("vl_vime", "palha", k=0.5, ruido=20.0, oa=0.8, tons=[1, 3]),
        "vidro_pote": mt("vl_vidro", "agua", k=0.2, oa=0.5, tons=[1, 3], linhas=False, luz_min=0.2),
        "rotulo": mt("vl_rotulo", "linho", k=0.0, oa=0.2, luz_min=0.45, tons=[4, 5], linhas=False),
        "lamina": mt("vl_lamina", "ferro", k=0.2, oa=0.5, tons=[3, 4], luz_min=0.35),
        "corda": mt("vl_corda", "palha", k=0.2, oa=0.5, tons=[2, 4], luz_min=0.2, linhas=False),
    })
    return M


def _arco(bm, pontos, larg):
    for a, b in zip(pontos, pontos[1:]):
        diag(bm, Vector(a), Vector(b), larg)


def armario(el, fase):
    """Armário baixo de tábua: duas portas (a da direita empenada), puxadores de corda; louça de barro em cima."""
    M = _mats()
    ob("arm_corpo", lambda bm: cx(bm, -0.66, 0.66, -0.22, 0.26, 0.1, 1.22), M["madeira"])
    ob("arm_pes", lambda bm: [cx(bm, x - 0.06, x + 0.06, y - 0.05, y + 0.05, 0.0, 0.1)
                              for x in (-0.6, 0.6) for y in (-0.18, 0.21)], M["escura"])
    ob("arm_tampo", lambda bm: cx(bm, -0.71, 0.71, -0.29, 0.29, 1.22, 1.3), M["tampo"])
    ob("arm_vao", lambda bm: cx(bm, -0.6, 0.6, -0.232, -0.22, 0.18, 1.14), M["breu"])

    def porta_reta(bm):
        for k in range(3):
            x = -0.59 + k * 0.19
            cx(bm, x + 0.006, x + 0.184, -0.27, -0.23, 0.2, 1.12)
    ob("arm_porta_e", porta_reta, M["clara"])

    def porta_torta(bm):                       # caiu da dobradiça: o canto de fora desceu e saiu para a frente
        for k in range(3):
            x = 0.04 + k * 0.19
            vs = cx(bm, x + 0.006, x + 0.184, -0.27, -0.23, 0.2, 1.12)
            for v in vs:
                u = (v.co.x - 0.04) / 0.57
                v.co.z -= 0.15 * u
                v.co.y -= 0.14 * u
    ob("arm_porta_d", porta_torta, M["clara"])

    def travessas(bm):
        for z in (0.32, 0.96):
            cx(bm, -0.57, -0.03, -0.29, -0.27, z, z + 0.07)
            diag(bm, Vector((0.07, -0.29, z + 0.03)), Vector((0.58, -0.43, z - 0.1)), 0.06)
    ob("arm_travessas", travessas, M["madeira"])

    def cordas(bm):                            # alça de corda em U: dois furos com nó e a barriga caída
        for x, y in ((-0.15, -0.3), (0.2, -0.36)):
            _arco(bm, [(x - 0.09, y, 0.8), (x - 0.075, y - 0.03, 0.68), (x - 0.03, y - 0.04, 0.62),
                       (x + 0.03, y - 0.04, 0.62), (x + 0.075, y - 0.03, 0.68), (x + 0.09, y, 0.8)], 0.036)
            for s_ in (-1, 1):
                _bola(bm, (x + s_ * 0.09, y, 0.81), 0.032, sub=1)
    ob("arm_corda", cordas, M["corda"])
    ob("arm_jarra", lambda bm: (_cil(bm, -0.38, 0.0, 1.3, 1.62, 0.13, 0.08, seg=12, bojo=0.45),
                                _cil(bm, -0.38, 0.0, 1.61, 1.69, 0.065, 0.09, seg=10)), M["barro"], suave=True)
    ob("arm_tigela", lambda bm: _cil(bm, 0.08, 0.02, 1.3, 1.4, 0.08, 0.16, seg=12), M["barro"], suave=True)
    ob("arm_dobrado", lambda bm: (cx(bm, 0.32, 0.64, -0.2, 0.16, 1.3, 1.36), cx(bm, 0.34, 0.62, -0.18, 0.14, 1.36, 1.41),
                                  cx(bm, 0.42, 0.56, -0.3, -0.2, 1.14, 1.32)), M["linho"])


def cadeira_balanco(el, fase):
    """Cadeira de balanço: dois arcos, assento, braços, espaldar de ripas e a almofada gasta, remendada."""
    M = _mats()

    def arcos(bm):
        for x in (-0.29, 0.29):
            pts = [(x, y, 0.035 + 0.17 * (y / 0.5) ** 2) for y in [-0.5 + k * 0.1 for k in range(11)]]
            _arco(bm, pts, 0.075)
    ob("cad_arcos", arcos, M["madeira"])

    def estrutura(bm):
        for x in (-0.29, 0.29):
            cx(bm, x - 0.035, x + 0.035, -0.27, -0.2, 0.05, 0.72)          # perna da frente até o braço
            diag(bm, Vector((x, 0.2, 0.06)), Vector((x, 0.22, 0.48)), 0.065)
            diag(bm, Vector((x, 0.22, 0.46)), Vector((x, 0.42, 1.14)), 0.07)   # montante do espaldar
            cx(bm, x - 0.05, x + 0.05, -0.33, 0.28, 0.72, 0.77)             # braço
        cx(bm, -0.29, 0.29, -0.25, -0.21, 0.2, 0.25)
    ob("cad_estrutura", estrutura, M["madeira"])
    ob("cad_assento", lambda bm: cx(bm, -0.3, 0.3, -0.28, 0.25, 0.42, 0.48), M["tampo"])

    def ripas(bm):
        for x in (-0.15, 0.0, 0.15):
            diag(bm, Vector((x, 0.24, 0.5)), Vector((x, 0.4, 1.05)), 0.07)
        cx(bm, -0.32, 0.32, 0.38, 0.45, 1.05, 1.18)
    ob("cad_ripas", ripas, M["clara"])
    ob("cad_almofada", lambda bm: _caixa_redonda(bm, (0.0, -0.04, 0.54), (0.26, 0.24, 0.07), m=4.0), M["almofada"],
       suave=True)
    ob("cad_remendo", lambda bm: cx(bm, 0.03, 0.17, -0.2, -0.05, 0.605, 0.62), M["linho"])


def roca(el, fase):
    """Roca de fiar: banco inclinado, roda grande de raios, fuso com a lã e o cesto de meadas na frente."""
    M = _mats()
    cxr, czr, r = -0.2, 0.8, 0.43

    def aro(bm):
        _arco(bm, [(cxr + r * math.cos(a), 0.06, czr + r * math.sin(a))
                   for a in [2 * math.pi * k / 24 for k in range(25)]], 0.08)
    ob("roca_aro", aro, M["tampo"])

    def raios(bm):
        for k in range(6):
            a = 2 * math.pi * k / 6 + 0.25
            diag(bm, Vector((cxr, 0.07, czr)), Vector((cxr + r * math.cos(a), 0.07, czr + r * math.sin(a))), 0.038)
    ob("roca_raios", raios, M["clara"])
    ob("roca_cubo", lambda bm: _cil_deitado(bm, (cxr, 0.08, czr), 0.08, 0.2, eixo="y", seg=10), M["escura"], suave=True)

    def banco(bm):
        for y in (0.17,):                                                  # o montante da roda, atrás dela
            cx(bm, cxr - 0.035, cxr + 0.035, y - 0.02, y + 0.02, 0.3, czr + 0.05)
        diag(bm, Vector((-0.55, 0.1, 0.3)), Vector((0.55, 0.1, 0.46)), 0.16)
        for x, z in ((-0.45, 0.3), (0.42, 0.43)):
            for y in (-0.04, 0.24):
                diag(bm, Vector((x + (0.09 if x > 0 else -0.09), y + (y - 0.1) * 0.6, 0.0)), Vector((x, y, z)), 0.055)
    ob("roca_banco", banco, M["madeira"])

    def fuso(bm):
        cx(bm, 0.4, 0.46, 0.07, 0.13, 0.44, 1.02)
        diag(bm, Vector((0.43, 0.1, 0.86)), Vector((0.43, -0.2, 0.86)), 0.035)
    ob("roca_fuso", fuso, M["madeira"])
    ob("roca_meada", lambda bm: _bola(bm, (0.43, 0.08, 1.12), 0.11, (1.0, 1.0, 1.45), ruido=0.2, sem=4), M["la"],
       suave=True)
    ob("roca_fio", lambda bm: (diag(bm, Vector((cxr, 0.06, czr + r)), Vector((0.43, -0.1, 0.87)), 0.014),
                               diag(bm, Vector((cxr, 0.06, czr - r)), Vector((0.43, -0.1, 0.84)), 0.014)), M["linho"])
    ob("roca_cesto", lambda bm: _cil(bm, 0.45, -0.26, 0.0, 0.22, 0.13, 0.19, seg=14), M["vime"], suave=True)
    ob("roca_cesto_aro", lambda bm: _cil(bm, 0.45, -0.26, 0.2, 0.25, 0.205, seg=14), M["palha"], suave=True)
    ob("roca_novelos", lambda bm: [_bola(bm, (x, y, z), 0.085, sub=2, ruido=0.12, sem=k) for k, (x, y, z) in
                                   enumerate(((0.38, -0.29, 0.29), (0.53, -0.26, 0.29), (0.45, -0.17, 0.33)))],
       M["la"], suave=True)


def berco(el, fase):
    """Berço de tábua sobre dois balanços, vazio: cabeceira alta a oeste, grades e um pano dobrado na beira."""
    M = _mats()

    def balancos(bm):
        for x in (-0.4, 0.4):
            _arco(bm, [(x, y, 0.04 + 0.14 * (y / 0.36) ** 2) for y in [-0.36 + k * 0.09 for k in range(9)]], 0.085)
            cx(bm, x - 0.04, x + 0.04, -0.07, 0.07, 0.06, 0.26)
    ob("berco_balancos", balancos, M["madeira"])
    ob("berco_fundo", lambda bm: cx(bm, -0.5, 0.5, -0.27, 0.27, 0.24, 0.31), M["madeira"])
    ob("berco_palha", lambda bm: cx(bm, -0.45, 0.45, -0.23, 0.23, 0.31, 0.36), M["linho"])

    def cabeceiras(bm):
        cx(bm, -0.54, -0.47, -0.3, 0.3, 0.24, 0.74)
        cx(bm, -0.54, -0.47, -0.19, 0.19, 0.74, 0.86)
        cx(bm, 0.47, 0.54, -0.3, 0.3, 0.24, 0.62)
    ob("berco_cabeceiras", cabeceiras, M["tampo"])

    def grades(bm):
        for y in (-0.28, 0.28):
            cx(bm, -0.5, 0.5, y - 0.025, y + 0.025, 0.55, 0.61)
            cx(bm, -0.5, 0.5, y - 0.025, y + 0.025, 0.3, 0.36)
            for k in range(6):
                x = -0.37 + k * 0.148
                cx(bm, x - 0.028, x + 0.028, y - 0.018, y + 0.018, 0.36, 0.56)
    ob("berco_grades", grades, M["clara"])
    ob("berco_pano", lambda bm: (cx(bm, 0.02, 0.36, -0.32, 0.3, 0.6, 0.66), cx(bm, 0.02, 0.36, -0.335, -0.31, 0.36, 0.63),
                                 cx(bm, 0.06, 0.32, -0.2, 0.22, 0.66, 0.7)), M["pano"])


def ferramentas(el, fase):
    """Régua de madeira em dois esteios, com enxada, ancinho e foice pendurados e uma enxada encostada."""
    M = _mats()

    def regua(bm):
        for x in (-0.76, 0.76):
            cx(bm, x - 0.04, x + 0.04, 0.09, 0.17, 0.0, 1.66)
        cx(bm, -0.8, 0.8, 0.05, 0.13, 1.4, 1.54)
    ob("fer_regua", regua, M["escura"])
    ob("fer_pinos", lambda bm: [cx(bm, x - 0.025, x + 0.025, -0.02, 0.06, 1.49, 1.54)
                                for x in (-0.6, -0.18, 0.2)], M["madeira"])

    def cabos(bm):
        diag(bm, Vector((-0.56, -0.01, 0.3)), Vector((-0.56, 0.01, 1.68)), 0.06)   # enxada pendurada
        diag(bm, Vector((-0.14, -0.01, 0.3)), Vector((-0.14, 0.01, 1.68)), 0.06)   # ancinho
        diag(bm, Vector((0.2, -0.02, 1.14)), Vector((0.2, 0.01, 1.62)), 0.085)     # cabo da foice
        diag(bm, Vector((0.67, -0.17, 0.08)), Vector((0.52, 0.04, 1.72)), 0.06)    # enxada encostada
    ob("fer_cabos", cabos, M["clara"])

    def ancinho(bm):
        cx(bm, -0.38, 0.1, -0.07, 0.01, 0.28, 0.35)
        for k in range(5):
            x = -0.37 + k * 0.11
            cx(bm, x, x + 0.04, -0.07, -0.02, 0.12, 0.28)
    ob("fer_ancinho", ancinho, M["tampo"])

    def laminas(bm):
        for x, y, z in ((-0.56, -0.01, 0.3), (0.67, -0.17, 0.08)):   # enxadas: chapa dobrada para a frente
            cx(bm, x - 0.05, x + 0.05, y - 0.05, y + 0.04, z - 0.04, z + 0.06)
            vs = cx(bm, x - 0.12, x + 0.12, y - 0.2, y - 0.03, z - 0.02, z + 0.02)
            for v in vs:
                v.co.z -= (y - 0.03 - v.co.y) * 0.45
        # foice: meia-lua larga que sai do cabo e termina em ponta
        pts = [(0.2 + 0.22 * math.sin(a), -0.05, 0.9 + 0.25 * math.cos(a))
               for a in [k / 10 * math.pi * 1.4 for k in range(11)]]
        for i, (a, b) in enumerate(zip(pts, pts[1:])):
            diag(bm, Vector(a), Vector(b), 0.12 - 0.009 * i)
    ob("fer_laminas", laminas, M["lamina"])


def potes(el, fase):
    """Prateleira em pé com potes de barro e de vidro de vários tamanhos, cada um com a sua etiqueta clara."""
    M = _mats()

    def movel(bm):
        for x in (-0.68, 0.63):
            cx(bm, x, x + 0.05, -0.18, 0.18, 0.0, 1.62)
        for z in (0.12, 0.62, 1.1, 1.58):
            cx(bm, -0.7, 0.7, -0.19, 0.19, z, z + 0.055)
    ob("pot_movel", movel, M["madeira"])
    ob("pot_fundo", lambda bm: cx(bm, -0.66, 0.66, 0.15, 0.19, 0.1, 1.6), M["escura"])
    # (x, raio, altura, material) por prateleira
    fileiras = (
        (0.175, ((-0.42, 0.17, 0.34, "barro"), (0.02, 0.15, 0.3, "barro"), (0.42, 0.13, 0.36, "vidro_pote"))),
        (0.675, ((-0.47, 0.11, 0.33, "vidro_pote"), (-0.19, 0.12, 0.22, "barro"), (0.11, 0.1, 0.29, "vidro_pote"),
                 (0.43, 0.15, 0.27, "barro"))),
        (1.155, ((-0.44, 0.14, 0.27, "barro"), (-0.12, 0.09, 0.2, "vidro_pote"), (0.15, 0.11, 0.33, "barro"),
                 (0.45, 0.1, 0.23, "vidro_pote"))),
    )
    k = 0
    for z, fila in fileiras:
        for x, r, h, mat in fila:
            bojo = 0.22 if mat == "barro" else 0.0
            ob("pot_%d" % k, lambda bm: _cil(bm, x, -0.03, z, z + h, r * 0.9, r * 0.82, seg=12, bojo=bojo), M[mat],
               suave=True)
            ob("pot_%d_boca" % k, lambda bm: _cil(bm, x, -0.03, z + h, z + h + 0.045, r * 0.66, r * 0.7, seg=10),
               M["palha" if k % 3 == 0 else "linho" if k % 3 == 1 else "clara"], suave=True)
            fy = -0.03 - r * (0.9 * (1 + bojo) if bojo else 0.92) - 0.012
            ob("pot_%d_rotulo" % k, lambda bm: cx(bm, x - r * 0.55, x + r * 0.55, fy, fy + 0.03, z + h * 0.32,
                                                    z + h * 0.66), M["rotulo"])
            k += 1


FORMAS = {f.__name__: f for f in (armario, cadeira_balanco, roca, berco, ferramentas, potes)}
FORMAS["lareira"] = lambda el, fase=0.0: lareira_da_vila(el, fase)   # a apagada, da casa vazia
