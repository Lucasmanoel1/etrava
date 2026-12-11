"""O Meio e o Alto de Fornal (F5-02): peças de rua que não são prédio (formas de `tarefas/objetos_caldris.py`).

  escada_topo      o topo da escada que desce ao Fundo (`fn_escada_fundo`, 4 × 3 m): boca no chão, guarda de ferro
                   em volta, muro de arrimo de tijolo a oeste; par visual do `fn_escada_meio`
  parapeito        a mureta de ferro de 2 m (`fn_parapeito`, 2 × 0,5 m, ao longo de x)
  mercado          o telheiro de ferro sobre três bancas, aberto (`fn_mercado`, 10 × 6 m)
  alto_fundo       a silhueta do Alto (`fn_alto_fundo`, ~30 m, SEM pegada): prédios de escritório escuros, janelas
                   acesas em luz de gás e o relógio da torre

Mesmas convenções do kit (caldris/objetos.py): centrado na origem, x para leste, Y do Blender = -y do jogo;
brilho só na rampa `luz_gas`. As formas são acrescentadas a `objetos.FORMAS` (última linha de objetos.py).
"""
import math
import random

import bmesh
from mathutils import Vector

from caldris.pecas_caldris import cilindro
from construcoes.casa import _bm_caixa as cx, _diagonal as diag, _objeto_de as ob
from nucleo import materiais


def _mat():
    from caldris.objetos import _mat as base
    M = base()
    mt = materiais.material
    M["chapa"] = mt("meio_chapa", "chapa", k=0.3, textura="chapa.png", escala=0.24, oa=0.9, tons=[0, 3])
    M["cinta"] = mt("meio_cinta", "tijolo_caldris", k=0.45, textura="tijolo_caldris.png", escala=0.5, oa=0.8,
                    tons=[2, 4], linhas=False)
    M["vazio"] = mt("meio_vazio", "quase_preto", k=0.0, oa=0.0, linhas=False, contorno=False)
    # o Alto: tijolo no escuro (só os tons baixos da rampa) e janelas acesas
    M["alto"] = mt("alto_tijolo", "tijolo_caldris", k=0.5, textura="tijolo_caldris.png", escala=0.4, oa=0.9,
                   tons=[0, 2], linhas=False)
    M["alto_teto"] = mt("alto_teto", "tijolo_caldris", k=0.2, oa=0.8, tons=[0, 1], linhas=False)
    M["alto_pedra"] = mt("alto_pedra", "escoria", k=0.3, textura="pedra.png", escala=0.6, oa=0.9, tons=[1, 3])
    M["alto_janela"] = mt("alto_janela", "vidro", k=0.1, emissivo=True, contorno=False, linhas=False,
                          rampa_brilho="luz_gas")
    M["alto_apagada"] = mt("alto_apagada", "vidro", k=0.1, contorno=False, linhas=False, oa=0.7)
    return M


def _pt(bm, x, y, z):
    return bm.verts.new((x, y, z))


# ---------------------------------------------------------------- topo da escada

def escada_topo(el, fase):
    """Boca da escada que desce ao Fundo, 4 × 3 m. A boca (x de -1,2 a 1,5, Y do Blender de -1,3 a 1,3) é um vazio
    escuro com a ponta dos degraus de ferro descendo para o sul; guarda de ferro em volta; muro de arrimo de
    tijolo a oeste, com capa; lanterna de gás no pilar do canto sudeste."""
    M = _mat()
    ob("topo_laje", lambda bm: (cx(bm, -2.0, 2.0, -1.5, -1.3, 0.0, 0.12), cx(bm, -2.0, 2.0, 1.3, 1.5, 0.0, 0.12),
                                cx(bm, 1.5, 2.0, -1.3, 1.3, 0.0, 0.12), cx(bm, -2.0, -1.2, -1.3, 1.3, 0.0, 0.12)),
       M["laje"])
    ob("topo_vazio", lambda bm: cx(bm, -1.2, 1.5, -1.3, 1.3, 0.0, 0.03), M["vazio"])

    def degraus(bm):                                   # a ponta de cada degrau, descendo para o sul (-Y)
        for i in range(5):
            y = 1.15 - i * 0.5
            cx(bm, -1.15, 1.45, y - 0.05, y + 0.05, 0.05, 0.1 - 0.012 * i)
    ob("topo_degraus", degraus, M["ferro2"])
    # muro de arrimo (a oeste), mais alto ao norte
    ob("topo_muro", lambda bm: (cx(bm, -2.0, -1.2, -1.3, 0.3, 0.0, 1.5), cx(bm, -2.0, -1.2, 0.3, 1.5, 0.0, 1.9)),
       M["tijolo"])
    ob("topo_muro_capa", lambda bm: (cx(bm, -2.0, -1.2, -1.3, 0.3, 1.5, 1.62), cx(bm, -2.0, -1.2, 0.3, 1.5, 1.9, 2.02)),
       M["cinta"])

    def guarda(bm):
        n = 6
        for k in range(n + 1):                          # leste: montantes, corrimão e barra
            y = -1.3 + 2.6 * k / n
            cx(bm, 1.5 - 0.03, 1.5 + 0.03, y - 0.03, y + 0.03, 0.12, 1.1)
        cx(bm, 1.5 - 0.035, 1.5 + 0.035, -1.3, 1.3, 1.07, 1.13)
        cx(bm, 1.5 - 0.025, 1.5 + 0.025, -1.3, 1.3, 0.55, 0.6)
        for k in range(5):                              # norte: grade de fechamento
            x = -1.0 + 2.4 * k / 4
            cx(bm, x - 0.03, x + 0.03, 1.27, 1.33, 0.12, 1.1)
        cx(bm, -1.2, 1.5, 1.265, 1.335, 1.07, 1.13)
        for sx in (-1.2, 1.5):                          # pilares da boca, lado sul
            cx(bm, sx - 0.05, sx + 0.05, -1.4, -1.2, 0.12, 1.2)
    ob("topo_guarda", guarda, M["ferro"])
    ob("topo_lanterna", lambda bm: cx(bm, 1.43, 1.57, -1.38, -1.22, 1.2, 1.5), M["vidro"])
    return {"luz0": [1.5, 1.3, 1.35]}


# ---------------------------------------------------------------- parapeito

def parapeito(el, fase):
    """Mureta de ferro de 2 m: base de laje, capa de pedra, grade de balaústres, corrimão e dois pilaretes. 2 × 0,5 m."""
    M = _mat()
    ob("par_base", lambda bm: cx(bm, -1.0, 1.0, -0.25, 0.25, 0.0, 0.32), M["laje"])
    ob("par_capa", lambda bm: cx(bm, -1.0, 1.0, -0.25, 0.25, 0.32, 0.4), M["alto_pedra"])

    def grade(bm):
        for k in range(11):
            x = -0.86 + 1.72 * k / 10
            cx(bm, x - 0.025, x + 0.025, -0.04, 0.04, 0.4, 1.05)
        cx(bm, -0.95, 0.95, -0.05, 0.05, 0.98, 1.1)
        cx(bm, -0.95, 0.95, -0.04, 0.04, 0.55, 0.6)
        for sx in (-0.93, 0.93):
            cx(bm, sx - 0.07, sx + 0.07, -0.1, 0.1, 0.4, 1.18)
            cx(bm, sx - 0.09, sx + 0.09, -0.12, 0.12, 1.18, 1.24)
    ob("par_grade", grade, M["ferro"])
    return None


# ---------------------------------------------------------------- mercado

def mercado(el, fase):
    """Telheiro de ferro de 10 × 6 m (aberto): seis pilares de ferro, tesouras, telhado de chapa de uma água (alto
    ao sul, para a câmera ver por baixo da beirada) e, sob ele, três bancas de frente para o sul (mesa de tábuas,
    pano ao fundo, caixotes, latas) com lampiões de gás."""
    M = _mat()
    xs, ys = (-3.4, 0.0, 3.4), (-2.6, 2.6)
    z_s, z_n = 5.0, 3.7                       # altura da beirada sul e da norte

    def zt(y):                                # altura do telhado em y (Blender)
        return z_s + (z_n - z_s) * (y + 3.0) / 6.0

    def pilares(bm):
        for x in xs:
            for y in ys:
                cx(bm, x - 0.07, x + 0.07, y - 0.07, y + 0.07, 0.0, zt(y) - 0.15)
                cx(bm, x - 0.12, x + 0.12, y - 0.12, y + 0.12, 0.0, 0.14)
        for y in ys:                                      # vigas longas
            cx(bm, -4.85, 4.85, y - 0.06, y + 0.06, zt(y) - 0.3, zt(y) - 0.12)
        for x in xs:                                      # tesouras
            diag(bm, Vector((x, -2.6, zt(-2.6) - 0.2)), Vector((x, 2.6, zt(2.6) - 0.2)), 0.09)
            diag(bm, Vector((x, -2.6, zt(-2.6) - 0.9)), Vector((x, 0.0, zt(0.0) - 0.2)), 0.07)
    ob("mercado_ferro", pilares, M["ferro"])

    def aguas(bm):
        vs = [_pt(bm, -4.95, -3.0, zt(-3.0)), _pt(bm, 4.95, -3.0, zt(-3.0)),
              _pt(bm, 4.95, 3.0, zt(3.0)), _pt(bm, -4.95, 3.0, zt(3.0))]
        bm.faces.new(vs)
        bmesh.ops.recalc_face_normals(bm, faces=bm.faces[:])
        bmesh.ops.solidify(bm, geom=bm.faces[:], thickness=0.08)
    ob("mercado_telhado", aguas, M["chapa"])
    ob("mercado_beirada", lambda bm: cx(bm, -5.0, 5.0, -3.05, -2.95, zt(-3.0) - 0.12, zt(-3.0) + 0.05), M["ferro2"])

    luzes = {}
    for i, x in enumerate(xs):                            # uma banca sob cada vão, de frente para o sul
        def mesa(bm, x=x):
            cx(bm, x - 1.5, x + 1.5, -1.95, -1.25, 0.85, 0.93)
            for sx in (-1, 1):
                for sy in (-1.88, -1.32):
                    cx(bm, x + sx * 1.42 - 0.045, x + sx * 1.42 + 0.045, sy - 0.045, sy + 0.045, 0.0, 0.85)
            cx(bm, x - 1.4, x + 1.4, -1.85, -1.35, 0.3, 0.36)
        ob("mercado_mesa%d" % i, mesa, M["madeira"])

        def pano(bm, x=x):                                # o pano pendurado atrás da mesa
            for k in range(6):
                x0, x1 = x - 1.5 + 3.0 * k / 6, x - 1.5 + 3.0 * (k + 1) / 6
                f = 0.05 * ((k % 2) - 0.5)
                bm.faces.new([_pt(bm, x0, -0.9 + f, 3.1), _pt(bm, x1, -0.9 + f, 3.1), _pt(bm, x1, -0.9 - f, 1.1),
                              _pt(bm, x0, -0.9 - f, 1.1)])
            bmesh.ops.recalc_face_normals(bm, faces=bm.faces[:])
            bmesh.ops.solidify(bm, geom=bm.faces[:], thickness=0.03)
        ob("mercado_pano%d" % i, pano, M["pano"])
        ob("mercado_varao%d" % i, lambda bm, x=x: cx(bm, x - 1.55, x + 1.55, -0.95, -0.85, 3.1, 3.18), M["ferro2"])

        def carga(bm, x=x, i=i):
            for k in range(4 + i):
                cx(bm, x - 1.2 + 0.5 * k, x - 0.8 + 0.5 * k, -1.8 + 0.1 * (k % 2), -1.4, 0.93, 1.13 + 0.06 * (k % 3))
        ob("mercado_caixas%d" % i, carga, M["clara"])

        def latas(bm, x=x):
            for a in range(3):
                for b in range(3 - a):
                    cilindro(bm, x + 0.9 + 0.2 * a, -1.6, 0.93 + 0.17 * b, 1.1 + 0.17 * b, 0.085, 0.085, seg=8)
        ob("mercado_latas%d" % i, latas, M["latao"])
        ob("mercado_lampiao%d" % i, lambda bm, x=x: cx(bm, x - 0.08, x + 0.08, -1.6, -1.44, 3.4, 3.7), M["vidro"])
        ob("mercado_lampiao_ferro%d" % i, lambda bm, x=x: cx(bm, x - 0.012, x + 0.012, -1.53, -1.51, 3.7, zt(-1.5) - 0.1),
           M["ferro2"])
        luzes["luz%d" % i] = [round(x, 3), 1.52, 3.55]
    # caixotes soltos na passagem
    ob("mercado_caixotes", lambda bm: (cx(bm, -2.0, -1.4, 0.5, 1.0, 0.0, 0.5), cx(bm, -1.95, -1.5, 0.55, 0.95, 0.5, 0.9),
                                       cx(bm, 1.7, 2.4, 0.6, 1.2, 0.0, 0.45)), M["clara"])
    return luzes


# ---------------------------------------------------------------- o Alto

# (x0, x1, altura, y_frente, y_fundo) no Blender (Y = -y do jogo); a frente é o lado sul (visível)
_BLOCOS = [
    (-15.0, -10.4, 11.0, -1.0, 1.5),
    (-10.4, -6.2, 15.5, -1.4, 1.5),
    (-6.2, -2.0, 12.5, -0.8, 1.5),
    (-2.0, 2.0, 19.0, -1.2, 1.5),      # a torre do relógio
    (2.0, 7.0, 16.0, -1.5, 1.5),
    (7.0, 11.0, 10.5, -0.6, 1.5),
    (11.0, 15.0, 14.0, -1.2, 1.5),
]


def alto_fundo(el, fase):
    """A silhueta do Alto: sete corpos de escritório em tijolo escuro lado a lado (~30 m), cornijas, platibandas,
    janelas acesas em luz de gás (muitas, pequenas) e o relógio na torre. Sem pegada: a origem é o centro do
    conjunto, no chão; no mapa o prop vai ao norte do Meio, desenhado atrás de tudo."""
    M = _mat()
    r = random.Random(808)
    lit, dark = [], []

    for n, (x0, x1, h, yf, yb) in enumerate(_BLOCOS):
        ob("alto_corpo%d" % n, lambda bm, a=(x0, x1, yf, yb, h): cx(bm, a[0], a[1], a[2], a[3], 0.0, a[4]), M["alto"])
        ob("alto_cornija%d" % n, lambda bm, a=(x0, x1, yf, yb, h): (
            cx(bm, a[0] - 0.12, a[1] + 0.12, a[2] - 0.14, a[3] + 0.1, a[4] - 0.35, a[4]),
            cx(bm, a[0] - 0.05, a[1] + 0.05, a[2] - 0.05, a[3], 0.0, 0.9)), M["alto_pedra"])
        if n != 3:
            ob("alto_plat%d" % n, lambda bm, a=(x0, x1, yf, yb, h): (
                cx(bm, a[0], a[1], a[2], a[2] + 0.25, a[4], a[4] + 0.6),
                cx(bm, a[0], a[0] + 0.25, a[2], a[3], a[4], a[4] + 0.6),
                cx(bm, a[1] - 0.25, a[1], a[2], a[3], a[4], a[4] + 0.6)), M["alto_teto"])
        colunas = max(2, int((x1 - x0) / 1.25))
        passo = (x1 - x0 - 0.9) / colunas
        z = 2.4
        while z + 1.4 < h - 0.9:
            for c in range(colunas):
                xc = x0 + 0.45 + passo * (c + 0.5)
                if n == 3 and abs(xc) < 1.7 and 12.0 < z < 17.5:
                    continue                             # o mostrador do relógio
                acesa = r.random() < (0.62 if n != 3 else 0.55)
                (lit if acesa else dark).append((xc - 0.33, xc + 0.33, yf, z, z + 1.25))
            z += 2.8
        yy = yf + 0.9                                    # a face leste do bloco (na sombra)
        while yy < yb - 0.8:
            z = 2.4
            while z + 1.4 < h - 0.9:
                (lit if r.random() < 0.5 else dark).append(("L", x1, yy, z, z + 1.25))
                z += 2.8
            yy += 1.6

    def janelas(bm, lista):
        for t in lista:
            if t[0] == "L":
                _, x, y, za, zb = t
                cx(bm, x - 0.02, x + 0.03, y - 0.3, y + 0.3, za, zb)
            else:
                xa, xb, y, za, zb = t
                cx(bm, xa, xb, y - 0.03, y + 0.02, za, zb)
    ob("alto_janelas", lambda bm: janelas(bm, lit), M["alto_janela"])
    ob("alto_apagadas", lambda bm: janelas(bm, dark), M["alto_apagada"])
    # uma réstia de pedra entre os andares, para a face não ficar lisa
    ob("alto_cintas", lambda bm: [cx(bm, x0 + 0.1, x1 - 0.1, yf - 0.06, yf, z - 0.12, z - 0.02)
                                  for (x0, x1, h, yf, yb) in _BLOCOS for z in [2.2 + 2.8 * k for k in range(1, 6)]
                                  if z < h - 0.9], M["alto_pedra"])

    # a torre do relógio: coroa, lanterna e telhado em pirâmide
    ob("alto_torre_topo", lambda bm: (cx(bm, -2.2, 2.2, -1.4, 1.7, 18.6, 19.0),
                                      cx(bm, -1.5, 1.5, -0.7, 0.8, 19.0, 21.0)), M["alto_pedra"])

    def piramide(bm):
        b = [_pt(bm, -1.7, -0.9, 21.0), _pt(bm, 1.7, -0.9, 21.0), _pt(bm, 1.7, 1.0, 21.0), _pt(bm, -1.7, 1.0, 21.0)]
        ap = _pt(bm, 0.0, 0.05, 23.0)
        bm.faces.new(b[::-1])
        for i in range(4):
            bm.faces.new([b[i], b[(i + 1) % 4], ap])
        bmesh.ops.recalc_face_normals(bm, faces=bm.faces[:])
    ob("alto_torre_telhado", piramide, M["alto_teto"])
    ob("alto_torre_haste", lambda bm: cx(bm, -0.03, 0.03, 0.02, 0.08, 22.9, 23.8), M["ferro2"])

    # o relógio, na face sul da torre (Y = -1,2): aro de pedra, mostrador aceso, marcas e ponteiros
    zc, yr, R = 15.0, -1.2, 1.55

    def disco(bm, raio, y0, y1, seg=28):
        res = bmesh.ops.create_cone(bm, cap_ends=True, segments=seg, radius1=raio, radius2=raio, depth=y1 - y0)
        for v in res["verts"]:          # o eixo do cone (z) vira o Y do Blender
            v.co = Vector((v.co.x, (y0 + y1) / 2 + v.co.z, zc + v.co.y))
    ob("relogio_aro", lambda bm: disco(bm, R + 0.2, yr - 0.15, yr), M["alto_pedra"])
    ob("relogio_face", lambda bm: disco(bm, R, yr - 0.2, yr - 0.14), M["alto_janela"])

    def marcas(bm):
        for k in range(12):
            a = k * math.pi / 6
            ca, sa = math.sin(a), math.cos(a)
            rr0, rr1 = R * 0.78, R * 0.95
            diag(bm, Vector((rr0 * ca, yr - 0.24, zc + rr0 * sa)), Vector((rr1 * ca, yr - 0.24, zc + rr1 * sa)),
                 0.1 if k % 3 == 0 else 0.06)
        a1, a2 = math.radians(205), math.radians(70)     # as seis e vinte
        diag(bm, Vector((0, yr - 0.27, zc)), Vector((R * 0.5 * math.sin(a1), yr - 0.27, zc + R * 0.5 * math.cos(a1))), 0.14)
        diag(bm, Vector((0, yr - 0.3, zc)), Vector((R * 0.78 * math.sin(a2), yr - 0.3, zc + R * 0.78 * math.cos(a2))), 0.09)
    ob("relogio_ponteiros", marcas, M["ferro2"])
    return None


FORMAS = {f.__name__: f for f in (escada_topo, parapeito, mercado, alto_fundo)}
