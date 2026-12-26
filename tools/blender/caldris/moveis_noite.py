"""Móveis da Rua das Lanternas (D-238): o que faltava dentro da Casa de Dona Celeste, do Coreto, dos banhos,
do barbeiro e dos Penhores Azambuja.

Mesmo contrato de `caldris/moveis.py`: `f(el, fase)` monta o objeto centrado na origem, dentro da pegada de
content/props/lanternas.yaml (x = leste; Y do Blender = -y do jogo; o fundo fica ao norte, +Y; vê-se o sul e o
leste) e devolve, quando há luz, os pontos do mundo (`luz0`). Fica fora de moveis.py porque mexer lá refaria todos
os móveis prontos de Fornal. Sem texto legível; tudo já foi bom e está gasto.
"""
import math
import random

from mathutils import Vector

from caldris.interior import _horx, _pes
from caldris.moveis import _hory
from caldris.objetos import _mat
from caldris.pecas_caldris import cilindro
from construcoes.casa import _bm_caixa as cx, _diagonal as diag, _objeto_de as ob
from construcoes.objetos import _bola
from nucleo import materiais


def _mats():
    mt = materiais.material
    M = dict(_mat())
    M.update({
        "veludo": mt("mn_veludo", "tecido_vermelho", k=0.3, ruido=5.0, oa=0.7, tons=[1, 3], luz_min=0.1),
        "cortina": mt("mn_cortina", "tecido_vermelho", k=0.7, ruido=2.2, ruido_eixos=(6.0, 6.0, 0.3), oa=0.6,
                      ruido_contraste=0.25, tons=[1, 3], linhas=False, luz_min=0.1),
        "linho": mt("mn_linho", "linho", k=0.25, ruido=3.0, oa=0.7, tons=[1, 4], luz_min=0.12),
        "louca": mt("mn_louca", "la_crua", k=0.15, oa=0.7, tons=[1, 4], luz_min=0.1),
        "agua": mt("mn_agua", "agua", k=0.3, ruido=5.0, oa=0.5, tons=[1, 3], linhas=False),
        "espelho": mt("mn_espelho", "ardosia", k=0.45, ruido=1.6, ruido_eixos=(1.5, 1.5, 0.8), oa=0.3, tons=[2, 4],
                      linhas=False, luz_min=0.25),
        "azul": mt("mn_azul", "tecido_azul", k=0.35, textura="tabuas.png", escala=0.8, oa=0.8, tons=[1, 4]),
        "couro": mt("mn_couro", "couro", k=0.25, ruido=5.0, oa=0.7, tons=[1, 4]),
        "vidro_gasto": mt("mn_vidro", "vidro", k=0.15, oa=0.5, tons=[1, 3], linhas=False, luz_min=0.15),
        "corda": mt("mn_corda", "palha", k=0.3, oa=0.6, tons=[1, 4], luz_min=0.1),
        "cobre": mt("mn_cobre", "ferrugem", k=0.45, ruido=3.0, oa=0.8, tons=[0, 3]),
    })
    return M


def piano(el, fase):
    """Piano de armário com duas velas, teclado amarelado e uma tecla faltando; banqueta redonda. 2 x 1, alt. 1,4."""
    M = _mats()

    def corpo(bm):
        cx(bm, -0.9, 0.9, 0.02, 0.44, 0.0, 1.26)
        cx(bm, -0.95, 0.95, -0.02, 0.47, 1.26, 1.33)
        cx(bm, -0.9, 0.9, -0.24, 0.04, 0.62, 0.72)
        for x in (-0.86, 0.78):
            cx(bm, x, x + 0.08, -0.22, 0.04, 0.0, 0.84)
        cx(bm, -0.9, 0.9, -0.05, 0.05, 0.0, 0.12)
    ob("piano_corpo", corpo, M["madeira"])

    def paineis(bm):
        for x in (-0.74, 0.06):
            cx(bm, x, x + 0.68, -0.005, 0.03, 0.86, 1.2)
        cx(bm, -0.72, 0.72, -0.005, 0.03, 0.2, 0.56)
    ob("piano_paineis", paineis, M["clara"])
    ob("piano_teclas", lambda bm: [cx(bm, -0.76 + k * 0.076, -0.76 + k * 0.076 + 0.066, -0.23, -0.03, 0.72, 0.755)
                                   for k in range(20) if k != 13], M["linho"])
    ob("piano_pretas", lambda bm: [cx(bm, -0.71 + k * 0.076, -0.71 + k * 0.076 + 0.03, -0.14, -0.03, 0.755, 0.785)
                                   for k in range(19) if k % 7 not in (2, 6)], M["ferro"])

    def latao(bm):
        for x in (-0.8, 0.8):
            cx(bm, x - 0.02, x + 0.02, -0.14, 0.02, 1.0, 1.04)
            cilindro(bm, x, -0.13, 1.02, 1.08, 0.05, 0.04, seg=8)
        for x in (-0.08, 0.08):
            cx(bm, x - 0.03, x + 0.03, -0.14, 0.0, 0.05, 0.08)
    ob("piano_latao", latao, M["latao"])
    ob("piano_velas", lambda bm: [cilindro(bm, x, -0.13, 1.08, z, 0.025, 0.022, seg=8)
                                  for x, z in ((-0.8, 1.26), (0.8, 1.19))], M["linho"])
    ob("piano_copo", lambda bm: cilindro(bm, 0.5, 0.2, 1.33, 1.44, 0.05, 0.06, seg=8), M["vidro_gasto"])

    def banqueta(bm):
        cilindro(bm, 0.0, -0.36, 0.0, 0.06, 0.13, 0.11, seg=10)
        cilindro(bm, 0.0, -0.36, 0.06, 0.4, 0.035, 0.035, seg=8)
    ob("piano_pe", banqueta, M["ferro"])
    ob("piano_assento", lambda bm: cilindro(bm, 0.0, -0.36, 0.4, 0.5, 0.15, 0.14, seg=12), M["veludo"])
    return None


def sofa(el, fase):
    """Sofá de veludo com encosto de três corcovas, pés torneados, um remendo e a almofada afundada. 2 x 1, alt. 0,95."""
    M = _mats()

    def pes(bm):
        for x in (-0.82, 0.82):
            for y in (-0.34, 0.34):
                cilindro(bm, x, y, 0.0, 0.2, 0.035, 0.06, seg=8)
        cx(bm, -0.9, 0.9, -0.38, 0.4, 0.18, 0.27)
        for k in range(12):                              # friso do encosto, em arco
            a, b = -0.9 + k * 0.15, -0.9 + (k + 1) * 0.15
            z0 = 0.84 + 0.1 * abs(math.sin((a + 0.9) / 0.6 * math.pi))
            z1 = 0.84 + 0.1 * abs(math.sin((b + 0.9) / 0.6 * math.pi))
            diag(bm, Vector((a, 0.34, z0)), Vector((b, 0.34, z1)), 0.028)
    ob("sofa_madeira", pes, M["madeira"])

    def estofo(bm):
        cx(bm, -0.88, 0.88, -0.36, 0.3, 0.27, 0.4)
        for k in range(24):
            a = -0.88 + k * 0.0733
            z = 0.83 + 0.1 * abs(math.sin((a + 0.92) / 0.6 * math.pi))
            cx(bm, a, a + 0.0734, 0.2, 0.38, 0.38, z)
        for s in (-1, 1):
            cx(bm, s * 0.84 - 0.08, s * 0.84 + 0.08, -0.34, 0.24, 0.38, 0.58)
            _hory(bm, s * 0.85, -0.36, 0.24, 0.6, 0.1, seg=12)
    ob("sofa_veludo", estofo, M["veludo"])

    def almofadas(bm):
        for x, z in ((-0.5, 0.5), (0.0, 0.46), (0.5, 0.5)):
            cx(bm, x - 0.235, x + 0.235, -0.38, 0.18, 0.4, z)
    ob("sofa_almofadas", almofadas, M["veludo"], suave=False)
    ob("sofa_remendo", lambda bm: cx(bm, 0.42, 0.62, -0.39, -0.37, 0.42, 0.49), M["fumo"])
    ob("sofa_renda", lambda bm: (cx(bm, -0.7, -0.4, 0.17, 0.21, 0.64, 0.93), cx(bm, -0.7, -0.4, 0.18, 0.4, 0.93, 0.955)), M["linho"])
    ob("sofa_botoes", lambda bm: [cx(bm, x - 0.018, x + 0.018, 0.18, 0.21, z, z + 0.035)
                                  for x in (-0.15, 0.0, 0.15, 0.45, 0.6) for z in (0.62, 0.74)], M["latao"])
    return None


def banheira(el, fase):
    """Banheira de zinco esmaltado ao longo de Y, água cinza de quem já usou, toalha na borda, balde. 1 x 2, alt. 0,8."""
    M = _mats()
    n = 20

    def anel(bm, rx, ry, z):
        return [bm.verts.new((rx * math.cos(2 * math.pi * k / n),
                              ry * math.sin(2 * math.pi * k / n) + 0.05, z)) for k in range(n)]

    def liga(bm, a, b):
        for k in range(n):
            bm.faces.new((a[k], a[(k + 1) % n], b[(k + 1) % n], b[k]))

    def cuba(bm):
        r = [anel(bm, 0.24, 0.55, 0.12), anel(bm, 0.36, 0.74, 0.35), anel(bm, 0.42, 0.84, 0.64), anel(bm, 0.36, 0.78, 0.64),
             anel(bm, 0.32, 0.72, 0.42)]
        bm.faces.new(list(reversed(r[0])))
        for a, b in zip(r, r[1:]):
            liga(bm, a, b)
        bm.normal_update()
    ob("banheira_cuba", cuba, M["louca"], suave=True)

    def borda(bm):
        for k in range(n):
            a, b = 2 * math.pi * k / n, 2 * math.pi * (k + 1) / n
            diag(bm, Vector((0.41 * math.cos(a), 0.83 * math.sin(a) + 0.05, 0.65)),
                 Vector((0.41 * math.cos(b), 0.83 * math.sin(b) + 0.05, 0.65)), 0.035)
        for x in (-0.24, 0.24):
            for y in (-0.42, 0.52):
                cilindro(bm, x, y, 0.0, 0.2, 0.05, 0.035, seg=8)
    ob("banheira_ferro", borda, M["ferro2"])

    def agua(bm):
        bm.faces.new(anel(bm, 0.345, 0.755, 0.53))
        bm.normal_update()
    ob("banheira_agua", agua, M["agua"])
    ob("banheira_espuma", lambda bm: [_bola(bm, (x, y, 0.535), 1.0, (r, r * 1.3, 0.025))
                                      for x, y, r in ((-0.1, 0.35, 0.11), (0.08, 0.46, 0.08), (0.12, -0.15, 0.07))], M["linho"])
    ob("banheira_toalha", lambda bm: (cx(bm, 0.4, 0.47, -0.3, 0.05, 0.24, 0.7), cx(bm, 0.3, 0.47, -0.3, 0.05, 0.68, 0.71)), M["linho"])
    ob("banheira_torneira", lambda bm: (cilindro(bm, 0.0, 0.92, 0.0, 0.8, 0.03, 0.03, seg=8), cx(bm, -0.025, 0.025, 0.72, 0.94, 0.77, 0.82),
                                        cx(bm, -0.1, 0.1, 0.9, 0.94, 0.82, 0.86)), M["latao"])
    ob("banheira_balde", lambda bm: cilindro(bm, 0.3, -0.86, 0.0, 0.26, 0.09, 0.12, seg=12), M["ferro2"])
    return None


def caldeira_banho(el, fase):
    """Caldeira de cobre em pé sobre fornalha de tijolo, com canos e torneira; a boca acesa a gás. 2 x 2, altura 2,4."""
    M = _mats()

    def forno(bm):
        cx(bm, -0.85, 0.85, -0.85, 0.85, 0.0, 0.62)
        cx(bm, -0.9, 0.9, -0.9, 0.9, 0.62, 0.7)
    ob("cb_tijolo", forno, M["tijolo"])

    def cobre(bm):
        cilindro(bm, 0, 0, 0.7, 1.9, 0.66, 0.66, seg=22)
        cilindro(bm, 0, 0, 1.9, 2.14, 0.66, 0.3, seg=22)
    ob("cb_cobre", cobre, M["cobre"], suave=False)

    def ferro(bm):
        for z in (0.78, 1.28, 1.8):
            cilindro(bm, 0, 0, z, z + 0.07, 0.7, 0.7, seg=22)
        cilindro(bm, 0, 0, 2.14, 2.4, 0.13, 0.13, seg=10)
        cx(bm, -0.36, 0.36, -0.93, -0.86, 0.1, 0.16)
        cx(bm, -0.36, 0.36, -0.93, -0.86, 0.48, 0.54)
        for x in (-0.36, 0.3):
            cx(bm, x, x + 0.06, -0.93, -0.86, 0.1, 0.54)
        cilindro(bm, 0.82, 0.3, 0.7, 2.2, 0.06, 0.06, seg=8)
        _horx(bm, 0.2, 0.86, 0.3, 2.18, 0.06, seg=8)
    ob("cb_ferro", ferro, M["ferro"])
    ob("cb_boca", lambda bm: cx(bm, -0.3, 0.3, -0.89, -0.84, 0.16, 0.48), M["vidro"])

    def latao(bm):
        _hory(bm, -0.05, -0.74, -0.64, 1.56, 0.14, seg=14)
        cx(bm, 0.3, 0.36, -0.86, -0.56, 0.96, 1.02)
        cx(bm, 0.3, 0.36, -0.86, -0.8, 0.86, 0.98)
        cx(bm, 0.24, 0.42, -0.72, -0.68, 1.02, 1.06)
    ob("cb_latao", latao, M["latao"])
    ob("cb_mostrador", lambda bm: _hory(bm, -0.05, -0.76, -0.735, 1.56, 0.1, seg=14), M["linho"])
    return {"luz0": [0.0, 1.0, 0.35]}


def palco(el, fase):
    """Palco do Coreto: estrado, cortina vermelha com sanefa presa por latão, conchas de gás na beira. 10 x 3, alt. 3,2."""
    M = _mats()

    def estrado(bm):
        cx(bm, -4.95, 4.95, -1.4, 1.45, 0.0, 0.86)
        cx(bm, -5.0, 5.0, -1.48, 1.48, 0.86, 0.94)
    ob("palco_estrado", estrado, M["clara"])

    def frente(bm):
        for k in range(10):
            x = -4.9 + k * 0.98
            cx(bm, x + 0.06, x + 0.92, -1.44, -1.4, 0.12, 0.78)
        for k in range(3):
            y = -1.2 + k * 0.92
            cx(bm, 4.95, 4.99, y, y + 0.8, 0.12, 0.78)
    ob("palco_frente", frente, M["azul"])

    def cortina(bm):
        r = random.Random(5)
        for lado in (-1, 1):
            x = 0.55
            while x < 4.7:
                larg = r.uniform(0.13, 0.2)
                fundo = r.uniform(0.0, 0.12)
                a, b = sorted((lado * x, lado * (x + larg)))
                cx(bm, a, b, 0.86 + fundo, 1.25, 0.94, 3.0)
                x += larg
        for k in range(28):                                # sanefa em ondas
            x = -4.7 + k * 0.336
            alt = 2.62 - 0.16 * abs(math.sin(k / 28 * math.pi * 7))
            cx(bm, x, x + 0.336, 0.74, 0.86, alt, 3.05)
    ob("palco_cortina", cortina, M["cortina"])
    ob("palco_vao", lambda bm: cx(bm, -0.6, 0.6, 1.2, 1.3, 0.94, 2.9), M["ferro"])

    def moldura(bm):
        for x in (-4.9, 4.7):
            cx(bm, x, x + 0.2, 0.7, 1.3, 0.94, 3.1)
        cx(bm, -4.95, 4.95, 0.68, 1.3, 3.05, 3.2)
    ob("palco_moldura", moldura, M["azul"])

    def latao(bm):
        for k in range(9):
            x = -4.4 + k * 1.1
            cx(bm, x - 0.14, x + 0.14, -1.44, -1.38, 0.94, 1.16)
        cx(bm, -4.7, 4.7, 0.7, 0.745, 2.98, 3.04)
        for lado in (-1, 1):
            cx(bm, lado * 1.0 - 0.45, lado * 1.0 + 0.45, 0.82, 0.86, 1.7, 1.76)
    ob("palco_latao", latao, M["latao"])
    ob("palco_luzes", lambda bm: [cx(bm, x - 0.08, x + 0.08, -1.37, -1.28, 0.94, 1.1)
                                  for x in [-4.4 + k * 1.1 for k in range(9)]], M["vidro"])
    return {"luz0": [0.0, 1.0, 1.3]}


def camarote(el, fase):
    """Camarote: caixa de madeira azul sobre colunas, cortina curta, duas cadeiras e a grade de latão. 3 x 2, altura 3."""
    M = _mats()

    def corpo(bm):
        cx(bm, -1.45, 1.45, -0.9, 0.95, 1.0, 1.14)
        for x in (-1.4, 1.28):
            for y in (-0.88, 0.82):
                cx(bm, x, x + 0.12, y, y + 0.12, 0.0, 2.9)
        for y in (-0.95, 0.84):                            # sem teto: só o quadro, para se ver quem está sentado
            cx(bm, -1.5, 1.5, y, y + 0.14, 2.84, 3.0)
        for x in (-1.5, 1.36):
            cx(bm, x, x + 0.14, -0.95, 0.98, 2.84, 3.0)
        cx(bm, -1.45, 1.45, 0.9, 0.96, 1.14, 2.84)
        cx(bm, -1.45, 1.45, -0.92, -0.86, 1.14, 1.66)
        cx(bm, 1.38, 1.44, -0.9, 0.95, 1.14, 1.66)
        cx(bm, -1.42, 1.42, 0.3, 0.36, 0.0, 1.0)
    ob("cam_corpo", corpo, M["azul"])

    def latao(bm):
        cx(bm, -1.48, 1.48, -0.96, -0.82, 1.66, 1.72)
        cx(bm, 1.34, 1.48, -0.96, 0.96, 1.66, 1.72)
        for k in range(4):
            x = -1.3 + k * 0.68
            for z in (1.24, 1.54):
                cx(bm, x, x + 0.56, -0.94, -0.92, z, z + 0.03)
            for xx in (x, x + 0.53):
                cx(bm, xx, xx + 0.03, -0.94, -0.92, 1.24, 1.57)
    ob("cam_latao", latao, M["latao"])

    def pano(bm):
        for k in range(18):
            x = -1.28 + k * 0.142
            alt = 2.5 if 3 < k < 14 else 1.72
            cx(bm, x, x + 0.13, -0.84 + 0.05 * (k % 2), -0.74, alt + 0.05 * (k % 3), 2.84)
    ob("cam_cortina", pano, M["cortina"])

    def cadeiras(bm):
        for x in (-0.5, 0.45):
            cx(bm, x - 0.2, x + 0.2, -0.2, 0.2, 1.52, 1.6)
            cx(bm, x - 0.2, x + 0.2, 0.16, 0.22, 1.6, 2.15)
    ob("cam_cadeiras", cadeiras, M["veludo"])
    ob("cam_fundo", lambda bm: cx(bm, -1.3, 1.3, 0.84, 0.9, 1.2, 2.8), M["fumo"])
    return None


def ringue(el, fase):
    """Ringue de fim de noite: estrado, lona manchada, quatro postes, duas cordas, banquinho e balde. 4 x 4, alt. 1,6."""
    M = _mats()
    ob("ringue_estrado", lambda bm: cx(bm, -1.92, 1.92, -1.92, 1.92, 0.0, 0.5), M["madeira"])
    ob("ringue_lona", lambda bm: (cx(bm, -1.96, 1.96, -1.96, 1.96, 0.5, 0.56), cx(bm, -1.97, 1.97, -1.97, -1.94, 0.34, 0.56),
                                  cx(bm, 1.94, 1.97, -1.97, 1.97, 0.34, 0.56)), M["linho"])

    def manchas(bm):
        r = random.Random(9)
        for _ in range(9):
            x, y, s = r.uniform(-1.3, 1.3), r.uniform(-1.3, 1.3), r.uniform(0.05, 0.16)
            cilindro(bm, x, y, 0.56, 0.566, s, s, seg=9)
    ob("ringue_manchas", manchas, M["fumo"])
    ob("ringue_postes", lambda bm: [cilindro(bm, sx * 1.8, sy * 1.8, 0.5, 1.55, 0.06, 0.06, seg=10)
                                    for sx in (-1, 1) for sy in (-1, 1)], M["ferro"])
    ob("ringue_pontas", lambda bm: [cilindro(bm, sx * 1.8, sy * 1.8, 1.5, 1.62, 0.09, 0.07, seg=10)
                                    for sx in (-1, 1) for sy in (-1, 1)], M["latao"])

    def cordas(bm):
        for z in (1.0, 1.38):
            for s in (-1, 1):
                for a, b, za, zb in ((-1.8, 0.0, z, z - 0.05), (0.0, 1.8, z - 0.05, z)):
                    diag(bm, Vector((a, s * 1.8, za)), Vector((b, s * 1.8, zb)), 0.022)
                    diag(bm, Vector((s * 1.8, a, za)), Vector((s * 1.8, b, zb)), 0.022)
    ob("ringue_cordas", cordas, M["corda"])

    def banquinho(bm):
        cx(bm, 1.3, 1.62, 1.3, 1.62, 0.9, 0.96)
        for x in (1.34, 1.58):
            for y in (1.34, 1.58):
                cx(bm, x - 0.025, x + 0.025, y - 0.025, y + 0.025, 0.56, 0.9)
    ob("ringue_banco", banquinho, M["clara"])
    ob("ringue_balde", lambda bm: cilindro(bm, 1.0, 1.55, 0.56, 0.82, 0.1, 0.13, seg=12), M["ferro2"])
    return None


def cadeira_barbeiro(el, fase):
    """Cadeira de barbeiro: pé de ferro com roda, assento e encosto de couro reclinado, apoio de cabeça. 1 x 1, alt. 1,4."""
    M = _mats()

    def ferro(bm):
        cilindro(bm, 0, 0, 0.0, 0.08, 0.32, 0.28, seg=16)
        cilindro(bm, 0, 0, 0.08, 0.46, 0.08, 0.08, seg=10)
        _horx(bm, 0.2, 0.25, 0.02, 0.4, 0.12, seg=14)
        for x in (-0.12, 0.12):
            diag(bm, Vector((x, -0.2, 0.44)), Vector((x, -0.42, 0.16)), 0.025)
        cx(bm, -0.2, 0.2, -0.48, -0.34, 0.12, 0.16)
        for s in (-1, 1):
            cx(bm, s * 0.28 - 0.025, s * 0.28 + 0.025, -0.2, -0.15, 0.5, 0.76)
    ob("cadb_ferro", ferro, M["ferro"])

    def couro(bm):
        cx(bm, -0.27, 0.27, -0.26, 0.22, 0.46, 0.6)
        for k in range(6):
            y = 0.16 + k * 0.035
            cx(bm, -0.26, 0.26, y, y + 0.11, 0.58 + k * 0.1, 0.69 + k * 0.1)
        cx(bm, -0.13, 0.13, 0.36, 0.47, 1.22, 1.38)
        for s in (-1, 1):
            cx(bm, s * 0.3 - 0.05, s * 0.3 + 0.05, -0.24, 0.2, 0.75, 0.81)
    ob("cadb_couro", couro, M["couro"])
    ob("cadb_latao", lambda bm: (cx(bm, -0.02, 0.02, 0.38, 0.42, 1.12, 1.24), cx(bm, -0.28, 0.28, -0.275, -0.26, 0.5, 0.53),
                                 cilindro(bm, 0, 0, 0.42, 0.47, 0.14, 0.14, seg=12)), M["latao"])
    ob("cadb_toalha", lambda bm: (cx(bm, 0.25, 0.37, -0.1, 0.12, 0.81, 0.83), cx(bm, 0.35, 0.375, -0.1, 0.12, 0.5, 0.83)), M["linho"])
    return None


def espelho(el, fase):
    """Espelho manchado em moldura de latão sobre a prateleira das navalhas, com bacia e frascos. 2 x 0,5, altura 2."""
    M = _mats()

    def movel(bm):
        cx(bm, -0.95, 0.95, -0.2, 0.22, 0.84, 0.9)
        for x in (-0.9, 0.82):
            cx(bm, x, x + 0.08, -0.16, 0.2, 0.0, 0.84)
        cx(bm, -0.9, 0.9, -0.14, 0.2, 0.55, 0.84)
        cx(bm, -0.86, 0.86, 0.18, 0.24, 0.9, 1.98)
    ob("esp_movel", movel, M["madeira"])

    def moldura(bm):
        for z in (0.98, 1.88):
            cx(bm, -0.8, 0.8, 0.13, 0.19, z, z + 0.07)
        for x in (-0.8, 0.73):
            cx(bm, x, x + 0.07, 0.13, 0.19, 0.98, 1.95)
        for x in (-0.45, 0.45):
            cx(bm, x - 0.05, x + 0.05, -0.17, -0.14, 0.68, 0.71)
    ob("esp_latao", moldura, M["latao"])
    ob("esp_vidro", lambda bm: cx(bm, -0.73, 0.73, 0.15, 0.18, 1.05, 1.88), M["espelho"])
    ob("esp_racha", lambda bm: (diag(bm, Vector((0.3, 0.145, 1.86)), Vector((0.52, 0.145, 1.5)), 0.008),
                                diag(bm, Vector((0.52, 0.145, 1.5)), Vector((0.72, 0.145, 1.42)), 0.008)), M["ferro"])
    ob("esp_bacia", lambda bm: cilindro(bm, -0.5, 0.0, 0.9, 1.0, 0.1, 0.17, seg=14), M["louca"])
    ob("esp_frascos", lambda bm: [cilindro(bm, x, 0.05, 0.9, 0.9 + h, 0.04, 0.03, seg=8)
                                  for x, h in ((0.1, 0.18), (0.22, 0.13), (0.34, 0.2), (0.62, 0.15))], M["vidro_gasto"])
    ob("esp_navalhas", lambda bm: [cx(bm, x, x + 0.03, -0.15, 0.0, 0.9, 0.92) for x in (-0.18, -0.1, -0.02)], M["ferro2"])
    return None


def vitrine(el, fase):
    """Vitrine de penhor: balcão com tampo de vidro e, dentro, relógio, colher, caixinha, anel; em cima, um violino. 3 x 1."""
    M = _mats()

    def corpo(bm):
        cx(bm, -1.45, 1.45, -0.38, 0.38, 0.0, 0.7)
        for x in (-1.45, -0.03, 1.39):
            for y in (-0.38, 0.32):
                cx(bm, x, x + 0.06, y, y + 0.06, 0.7, 1.06)
        cx(bm, -1.48, 1.48, -0.41, -0.35, 1.04, 1.1)
        cx(bm, -1.48, 1.48, 0.35, 0.41, 1.04, 1.1)
        for x in (-1.48, -0.03, 1.42):
            cx(bm, x, x + 0.06, -0.41, 0.41, 1.04, 1.1)
    ob("vit_corpo", corpo, M["madeira"])
    ob("vit_paineis", lambda bm: [cx(bm, x, x + 0.8, -0.4, -0.37, 0.12, 0.6) for x in (-1.35, -0.4, 0.55)], M["clara"])
    ob("vit_forro", lambda bm: cx(bm, -1.38, 1.38, -0.32, 0.32, 0.7, 0.74), M["veludo"])
    ob("vit_vidro", lambda bm: (cx(bm, -1.4, -0.75, -0.34, 0.34, 1.05, 1.07), cx(bm, 0.9, 1.4, -0.34, 0.34, 1.05, 1.07)), M["vidro_gasto"])

    def ouro(bm):
        for x, y, r in ((-0.6, -0.1, 0.09), (-0.35, 0.12, 0.07), (0.25, -0.14, 0.08), (0.5, 0.1, 0.06), (0.72, -0.12, 0.07)):
            cilindro(bm, x, y, 0.74, 0.79, r, r * 0.9, seg=12)
        for x in (-0.18, -0.1):
            cx(bm, x, x + 0.03, -0.2, 0.1, 0.74, 0.77)
        cx(bm, 0.05, 0.16, 0.05, 0.2, 0.74, 0.84)
        cx(bm, -0.2, 0.2, -0.43, -0.4, 0.84, 0.87)
    ob("vit_latao", ouro, M["latao"])

    def violino(bm):
        _bola(bm, (-1.12, 0.0, 1.13), 1.0, (0.17, 0.12, 0.05))
        _bola(bm, (-0.92, 0.0, 1.13), 1.0, (0.13, 0.1, 0.05))
        cx(bm, -0.85, -0.5, -0.02, 0.02, 1.12, 1.16)
    ob("vit_violino", violino, M["pao"])
    ob("vit_bolsa", lambda bm: cx(bm, 1.0, 1.3, -0.1, 0.14, 1.07, 1.24), M["couro"])
    return None


def biombo(el, fase):
    """Biombo de três folhas em zigue-zague, pano esticado em moldura; uma peça de roupa jogada por cima. 2 x 0,5, alt. 1,8."""
    M = _mats()
    pts = [(-0.95, 0.18), (-0.32, -0.18), (0.32, 0.18), (0.95, -0.18)]

    def quadros(bm):
        for (xa, ya), (xb, yb) in zip(pts, pts[1:]):
            for z in (0.12, 0.62, 1.74):
                diag(bm, Vector((xa, ya, z)), Vector((xb, yb, z)), 0.03)
        for x, y in pts:
            cx(bm, x - 0.035, x + 0.035, y - 0.035, y + 0.035, 0.0, 1.8)
    ob("bio_moldura", quadros, M["madeira"])

    def folhas(z0, z1, desloc):
        def f(bm):
            for (xa, ya), (xb, yb) in zip(pts, pts[1:]):
                v = [bm.verts.new((x, y + desloc, z)) for x, y, z in ((xa, ya, z0), (xb, yb, z0), (xb, yb, z1), (xa, ya, z1))]
                w = [bm.verts.new((p.co.x, p.co.y + 0.015, p.co.z)) for p in v]
                bm.faces.new(v)
                bm.faces.new(list(reversed(w)))
            bm.normal_update()
        return f
    ob("bio_pano", folhas(0.65, 1.72, 0.0), M["cortina"])
    ob("bio_baixo", folhas(0.14, 0.6, 0.0), M["fumo"])

    def roupa(bm):
        cx(bm, -0.78, -0.5, -0.1, -0.02, 1.2, 1.8)
        cx(bm, -0.78, -0.5, -0.1, 0.14, 1.8, 1.83)
    ob("bio_roupa", roupa, M["linho"])
    return None


FORMAS = {f.__name__: f for f in (piano, sofa, banheira, caldeira_banho, palco, camarote, ringue, cadeira_barbeiro,
                                  espelho, vitrine, biombo)}
