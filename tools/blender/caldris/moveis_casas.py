"""Móveis das casas do Fundo e do Meio de Fornal (D-245): mesa de dormente, trouxas amarradas, prelo e esteiras.

Mesmo contrato de `caldris/moveis_noite.py`: `f(el, fase)` monta o objeto centrado na origem, dentro da pegada de
content/props/casas_fornal.yaml (x = leste; Y do Blender = -y do jogo; o fundo fica ao norte, +Y; vê-se o sul e o
leste). Módulo próprio para não refazer os móveis prontos. Sem texto legível.
"""
from mathutils import Vector

from caldris.interior import _horx
from caldris.moveis import _hory
from caldris.moveis_noite import _mats
from caldris.pecas_caldris import cilindro
from construcoes.casa import _bm_caixa as cx, _diagonal as diag, _objeto_de as ob
from construcoes.objetos import _bola


def mesa_dormente(el, fase):
    """Mesa feita de três dormentes de ferrovia sobre toras: grossa demais para a sala; furos de cravo no tampo,
    duas tigelas, a plaina e uma fita de apara. 2 x 1, alt. 0,85."""
    M = _mats()

    def toras(bm):
        for x in (-0.66, 0.66):
            cx(bm, x - 0.13, x + 0.13, -0.36, 0.36, 0.0, 0.2)
            cx(bm, x - 0.1, x + 0.1, -0.28, -0.08, 0.2, 0.62)
            cx(bm, x - 0.1, x + 0.1, 0.08, 0.28, 0.2, 0.62)
        cx(bm, -0.6, 0.6, -0.05, 0.05, 0.26, 0.36)
    ob("dorm_toras", toras, M["madeira"])

    def tampo(bm):                                    # cada dormente com um comprimento
        for y0, a, b in ((-0.45, -0.94, 0.9), (-0.15, -0.88, 0.95), (0.15, -0.95, 0.86)):
            cx(bm, a, b, y0 + 0.012, y0 + 0.288, 0.62, 0.82)
    ob("dorm_tampo", tampo, M["clara"])

    def ferros(bm):                                   # placas de assento e cabeças de cravo
        for x in (-0.6, 0.6):
            cx(bm, x - 0.09, x + 0.09, -0.1, 0.1, 0.82, 0.835)
            for dx in (-0.055, 0.055):
                cilindro(bm, x + dx, 0.05 if dx > 0 else -0.05, 0.835, 0.86, 0.025, 0.02, seg=6)
    ob("dorm_ferros", ferros, M["ferro"])
    ob("dorm_plaina", lambda bm: (cx(bm, 0.18, 0.52, 0.18, 0.28, 0.82, 0.91), cx(bm, 0.24, 0.28, 0.2, 0.26, 0.91, 1.0)),
       M["couro"])

    def aparas(bm):
        for k, (x, y) in enumerate(((0.05, 0.26), (0.1, 0.12), (0.62, 0.3), (0.42, 0.06))):
            _hory(bm, x, y - 0.035, y + 0.035, 0.855, 0.035, seg=8)
        for x, y in ((0.35, -0.47), (0.1, -0.48), (-0.2, -0.48)):
            _horx(bm, x - 0.05, x + 0.05, y, 0.035, 0.035, seg=8)
    ob("dorm_aparas", aparas, M["corda"])

    def tigelas(bm):
        for x, y in ((-0.3, -0.24), (0.14, -0.26)):
            cilindro(bm, x, y, 0.82, 0.9, 0.06, 0.12, seg=12)
    ob("dorm_tigelas", tigelas, M["louca"])
    return None


def trouxas(el, fase):
    """Mudança pronta: dois caixotes amarrados com corda, um baú de vime, uma trouxa de pano e a cadeira de pernas
    para cima no alto. 2 x 1, alt. 1,75."""
    M = _mats()

    def caixas(bm):
        cx(bm, -0.9, -0.08, -0.4, 0.38, 0.0, 0.62)
        cx(bm, -0.82, -0.2, -0.32, 0.3, 0.62, 1.08)
    ob("trx_caixas", caixas, M["clara"])

    def ripas(bm):
        for z in (0.03, 0.52):
            cx(bm, -0.92, -0.06, -0.425, -0.4, z, z + 0.08)
            cx(bm, -0.08, -0.055, -0.4, 0.38, z, z + 0.08)
    ob("trx_ripas", ripas, M["madeira"])

    def cordas(bm):
        cx(bm, -0.52, -0.475, -0.44, 0.4, 0.61, 0.64)
        cx(bm, -0.52, -0.475, -0.445, -0.42, 0.0, 0.63)
        cx(bm, -0.52, -0.475, -0.345, -0.32, 0.62, 1.1)
        cx(bm, -0.83, -0.18, -0.02, 0.02, 1.08, 1.1)
        cx(bm, -0.2, -0.175, -0.02, 0.02, 0.62, 1.1)
        cx(bm, 0.36, 0.41, -0.41, 0.35, 0.5, 0.525)
        cx(bm, 0.36, 0.41, -0.415, -0.39, 0.0, 0.51)
        cx(bm, 0.78, 0.8, -0.05, 0.0, 0.0, 0.51)
        _bola(bm, (-0.5, -0.45, 0.4), 0.045, sub=1)
        _bola(bm, (0.385, -0.42, 0.32), 0.045, sub=1)
    ob("trx_cordas", cordas, M["corda"])
    ob("trx_vime", lambda bm: (cx(bm, 0.0, 0.78, -0.39, 0.33, 0.0, 0.42), cx(bm, -0.015, 0.795, -0.405, 0.345, 0.42, 0.5)),
       M["couro"])
    ob("trx_trouxa", lambda bm: (_bola(bm, (0.38, -0.02, 0.72), 0.32, (1.05, 0.9, 0.75), sub=2, ruido=0.12, sem=3),
                                 _bola(bm, (0.38, -0.04, 0.99), 0.09, (1.3, 1.0, 0.8), sub=1)), M["azul"], suave=True)

    def orelhas(bm):
        for s in (-1, 1):
            diag(bm, Vector((0.38, -0.04, 0.99)), Vector((0.38 + s * 0.17, -0.06, 1.1)), 0.07)
    ob("trx_orelhas", orelhas, M["azul"])

    def cadeira(bm):                                  # de cabeça para baixo
        cx(bm, -0.72, -0.3, -0.24, 0.18, 1.1, 1.15)
        for x in (-0.69, -0.33):
            for y in (-0.21, 0.15):
                cx(bm, x - 0.025, x + 0.025, y - 0.025, y + 0.025, 1.15, 1.62)
        cx(bm, -0.69, -0.33, -0.22, -0.2, 1.36, 1.4)
        cx(bm, -0.34, -0.32, -0.21, 0.15, 1.3, 1.34)
    ob("trx_cadeira", cadeira, M["madeira"])

    def etiquetas(bm):
        cx(bm, -0.8, -0.62, -0.445, -0.425, 0.24, 0.38)
        cx(bm, -0.44, -0.3, -0.345, -0.32, 0.76, 0.88)
        cx(bm, 0.5, 0.64, -0.41, -0.39, 0.2, 0.32)
    ob("trx_etiquetas", etiquetas, M["linho"])
    return None


def prelo(el, fase):
    """Prelo de mesa: a armação de ferro com fuso e alavanca de latão, a bandeja puxada, o rolo de tinta e a
    pilha de folhas; por cima, meio jogado, o pano que o esconde. 2 x 1, alt. 1,65."""
    M = _mats()

    def mesa(bm):
        cx(bm, -0.92, 0.92, -0.42, 0.42, 0.66, 0.74)
        for x in (-0.85, 0.85):
            for y in (-0.35, 0.35):
                cx(bm, x - 0.05, x + 0.05, y - 0.05, y + 0.05, 0.0, 0.66)
        cx(bm, -0.85, 0.85, 0.31, 0.37, 0.18, 0.26)
        cx(bm, -0.85, 0.85, -0.37, -0.31, 0.18, 0.26)
        cx(bm, -0.85, 0.85, -0.33, 0.33, 0.24, 0.27)
    ob("prl_mesa", mesa, M["madeira"])

    def armacao(bm):
        for x in (-0.62, 0.02):
            cx(bm, x - 0.06, x + 0.06, -0.04, 0.22, 0.74, 1.42)
        cx(bm, -0.7, 0.1, -0.06, 0.24, 1.4, 1.54)
        cx(bm, -0.52, -0.08, -0.12, 0.26, 0.98, 1.05)          # a chapa que desce
        cilindro(bm, -0.3, 0.08, 1.05, 1.42, 0.05, 0.05, seg=8)
        cx(bm, -0.56, -0.04, -0.4, 0.32, 0.74, 0.79)           # a bandeja
    ob("prl_ferro", armacao, M["ferro"])

    def latao(bm):
        cilindro(bm, -0.3, 0.08, 1.54, 1.63, 0.075, 0.05, seg=10)
        diag(bm, Vector((-0.3, 0.05, 1.26)), Vector((0.3, -0.3, 1.32)), 0.045)
        _bola(bm, (0.31, -0.31, 1.32), 0.055, sub=1)
        cx(bm, -0.44, -0.16, -0.075, -0.06, 1.45, 1.49)
    ob("prl_latao", latao, M["latao"])
    ob("prl_papel", lambda bm: (cx(bm, -0.48, -0.12, -0.38, -0.08, 0.79, 0.805), cx(bm, 0.36, 0.7, -0.34, -0.06, 0.74, 0.88),
                                cx(bm, 0.4, 0.76, -0.31, -0.03, 0.88, 0.9), cx(bm, -0.5, -0.1, -0.26, 0.1, 0.27, 0.42)), M["linho"])
    ob("prl_tinta", lambda bm: cilindro(bm, 0.36, 0.18, 0.74, 0.86, 0.09, 0.08, seg=10), M["ferro2"])

    def rolo(bm):
        _horx(bm, 0.5, 0.78, 0.12, 0.79, 0.05, seg=10)
        diag(bm, Vector((0.64, 0.12, 0.79)), Vector((0.66, 0.3, 0.86)), 0.03)
    ob("prl_rolo", rolo, M["couro"])

    def pano(bm):                                              # escorregou para o lado oeste
        cx(bm, -0.8, -0.42, -0.1, 0.28, 1.54, 1.575)
        cx(bm, -0.82, -0.72, -0.1, 0.28, 0.86, 1.56)
        cx(bm, -0.78, -0.46, -0.125, -0.09, 1.18, 1.56)
        cx(bm, -0.8, -0.62, -0.13, -0.095, 0.98, 1.2)
    ob("prl_pano", pano, M["pano"])
    return None


def esteiras(el, fase):
    """Quatro esteiras enroladas e em pé, um tapete dos Cantões dobrado, a mesinha baixa com o prato de sal e o
    bule. 2 x 1, alt. 1,25."""
    M = _mats()
    rolos = ((-0.78, 0.26, 1.2, 0.12), (-0.5, 0.28, 1.08, 0.13), (-0.2, 0.27, 1.22, 0.11), (0.06, 0.3, 1.02, 0.12))
    ob("est_rolos", lambda bm: [cilindro(bm, x, y, 0.0, h, r, r, seg=12) for x, y, h, r in rolos], M["corda"])
    ob("est_miolo", lambda bm: [cilindro(bm, x, y, h, h + 0.012, r * 0.55, r * 0.55, seg=10) for x, y, h, r in rolos],
       M["fumo"])
    ob("est_cintas", lambda bm: [cilindro(bm, x, y, h * f, h * f + 0.05, r + 0.012, r + 0.012, seg=12)
                                 for x, y, h, r in rolos for f in (0.25, 0.72)], M["azul"])

    def tapete(bm):
        for k in range(3):
            cx(bm, 0.36 + 0.02 * k, 0.9 - 0.02 * k, 0.08, 0.42, k * 0.1, k * 0.1 + 0.085)
    ob("est_tapete", tapete, M["veludo"])
    ob("est_franja", lambda bm: [cx(bm, 0.36 + 0.02 * k, 0.9 - 0.02 * k, 0.05, 0.08, k * 0.1 + 0.02, k * 0.1 + 0.06)
                                 for k in range(3)], M["linho"])

    def mesinha(bm):
        cx(bm, -0.62, 0.42, -0.44, -0.02, 0.26, 0.32)
        for x in (-0.55, 0.35):
            for y in (-0.38, -0.08):
                cx(bm, x - 0.04, x + 0.04, y - 0.04, y + 0.04, 0.0, 0.26)
    ob("est_mesinha", mesinha, M["madeira"])
    ob("est_prato", lambda bm: cilindro(bm, -0.36, -0.24, 0.32, 0.35, 0.1, 0.15, seg=14), M["cobre"])
    ob("est_sal", lambda bm: _bola(bm, (-0.36, -0.24, 0.35), 0.1, (1.0, 1.0, 0.7), sub=2, ruido=0.08, sem=2), M["louca"],
       suave=True)

    def bule(bm):
        cilindro(bm, 0.12, -0.2, 0.32, 0.5, 0.1, 0.065, seg=12)
        cilindro(bm, 0.12, -0.2, 0.5, 0.56, 0.05, 0.015, seg=8)
        diag(bm, Vector((0.19, -0.22, 0.38)), Vector((0.31, -0.26, 0.52)), 0.035)
    ob("est_bule", bule, M["cobre"])
    ob("est_copos", lambda bm: [cilindro(bm, x, y, 0.32, 0.4, 0.035, 0.045, seg=8)
                                for x, y in ((-0.12, -0.34), (-0.1, -0.14))], M["louca"])
    return None


FORMAS = {"mesa_dormente": mesa_dormente, "trouxas": trouxas, "prelo": prelo, "esteiras": esteiras}
