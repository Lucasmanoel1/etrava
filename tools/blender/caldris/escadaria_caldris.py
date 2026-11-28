"""A escadaria de ferro pintado do Fundo que sobe ao Meio (F2-03, `fn_escada_meio`).

Dois voos de degraus de grade, com um patamar no meio, sobem para o norte colados a um muro de arrimo de
tijolo (no lado oeste, de modo que a face leste do muro, a que a câmera vê, fica atrás da escada). No alto,
um portão de ferro fechado: nesta fatia a subida é só cenário. Tudo cabe na pegada (4 × 8 m; x de -2 a 2,
y do jogo de -4 a 4; no Blender Y = -y) e na altura de 8 m do prop.

Campos da ficha: largura, profundidade, altura (conferidos), `semente`. O resto é fixo (é uma peça só).
"""
import random

import bmesh
from mathutils import Vector

from caldris import predio_caldris as K
from construcoes.casa import _bm_caixa, _diagonal, _objeto_de

DEGRAU = 0.3          # profundidade e altura do degrau (m)
PASSOS = 10           # degraus por voo
X_MURO = (-2.0, -1.2)   # o muro de arrimo
X_ESC = (-1.2, 1.5)     # a largura útil da escada
X_GUARDA = 1.58         # a guarda leste
Y_INI = -3.6            # pé da escada (Blender; é o sul do jogo)


def _z_escada(y):
    """Altura do piso da escada no ponto y (Blender), de -3,6 a 4,0."""
    y1, y2, y3 = Y_INI + PASSOS * DEGRAU, Y_INI + PASSOS * DEGRAU + 1.2, Y_INI + PASSOS * DEGRAU + 1.2 + PASSOS * DEGRAU
    if y <= y1:
        return max(0.0, (y - Y_INI) / DEGRAU * DEGRAU)
    if y <= y2:
        return PASSOS * DEGRAU
    if y <= y3:
        return PASSOS * DEGRAU + (y - y2)
    return 2 * PASSOS * DEGRAU


def construir(p):
    M = K._materiais({"cobertura": "chapa"})
    rng = random.Random(p.get("semente", 91))
    w, d, alt = p["largura"], p["profundidade"], p["altura"]
    y1 = Y_INI + PASSOS * DEGRAU                 # fim do voo 1
    y2 = y1 + 1.2                                # fim do patamar
    y3 = y2 + PASSOS * DEGRAU                    # fim do voo 2
    z_pat, z_topo = PASSOS * DEGRAU, 2 * PASSOS * DEGRAU
    y_fim = d / 2                                # o topo vai até a borda norte da pegada (Blender +)

    # --- base de laje no pé e no topo
    _objeto_de("base_pe", lambda bm: _bm_caixa(bm, -2.0, 1.75, Y_INI - 0.35, Y_INI + 0.05, 0.0, 0.1), M["base"])

    # --- o muro de arrimo: degraus de tijolo que acompanham a subida, sempre 1,5 m acima do piso
    fatias = []
    ya = -d / 2
    passo = 0.8
    while ya < y_fim - 1e-6:
        yb = min(ya + passo, y_fim)
        zt = min(alt - 0.4, _z_escada(yb) + 1.5)
        fatias.append((ya, yb, zt))
        ya = yb
    _objeto_de("muro", lambda bm: [_bm_caixa(bm, X_MURO[0], X_MURO[1], a, b, 0.0, zt) for a, b, zt in fatias],
               M["tijolo"])
    _objeto_de("muro_capa", lambda bm: [_bm_caixa(bm, X_MURO[0] - 0.05, X_MURO[1] + 0.06, a, b, zt, zt + 0.12)
                                        for a, b, zt in fatias], M["cinta"])

    def cintas(bm):
        for a, b, zt in fatias:                  # a cinta de tijolo claro, a meia altura de cada fatia
            _bm_caixa(bm, X_MURO[1], X_MURO[1] + 0.06, a, b, zt - 0.62, zt - 0.5)
        for k in range(0, 4):                    # pilastras de reforço
            yk = -d / 2 + 0.9 + k * 2.3
            _bm_caixa(bm, X_MURO[1], X_MURO[1] + 0.22, yk, yk + 0.4, 0.0, min(alt - 0.4, _z_escada(yk) + 1.38))
    _objeto_de("muro_reforcos", cintas, M["cinta"])

    # fuligem e escorridos no muro
    def escorridos(bm):
        for a, b, zt in fatias:
            for _ in range(2):
                y = rng.uniform(a + 0.1, b - 0.1)
                comp = rng.uniform(0.6, 1.8)
                _bm_caixa(bm, X_MURO[1], X_MURO[1] + 0.012, y, y + rng.choice([0.08, 0.12, 0.18]), zt - 0.1 - comp,
                          zt - 0.1)
    _objeto_de("muro_escorridos", escorridos, M["recozido"])

    # --- degraus de grade (ferro mais claro que a estrutura) e patamar
    x0, x1 = X_ESC
    def degraus(bm):
        for i in range(PASSOS):
            ya_ = Y_INI + i * DEGRAU
            z = (i + 1) * DEGRAU
            _bm_caixa(bm, x0, x1, ya_, ya_ + DEGRAU, z - 0.05, z)
            _bm_caixa(bm, x0, x1, ya_ + DEGRAU - 0.03, ya_ + DEGRAU, z - DEGRAU, z - 0.05)      # espelho fino
        _bm_caixa(bm, x0, x1, y1, y2, z_pat - 0.07, z_pat)
        for i in range(PASSOS):
            ya_ = y2 + i * DEGRAU
            z = z_pat + (i + 1) * DEGRAU
            _bm_caixa(bm, x0, x1, ya_, ya_ + DEGRAU, z - 0.05, z)
            _bm_caixa(bm, x0, x1, ya_ + DEGRAU - 0.03, ya_ + DEGRAU, z - DEGRAU, z - 0.05)
        _bm_caixa(bm, x0, x1, y3, y_fim, z_topo - 0.07, z_topo)
    _objeto_de("degraus", degraus, M["caixilho"])

    # --- estrutura: banzos, pilares, contraventos, guardas
    def estrutura(bm):
        for xs in (x0 + 0.08, x1 - 0.08):
            _diagonal(bm, Vector((xs, Y_INI, 0.0)), Vector((xs, y1, z_pat - 0.16)), 0.1)           # banzo do voo 1
            _diagonal(bm, Vector((xs, y2, z_pat - 0.16)), Vector((xs, y3, z_topo - 0.16)), 0.1)    # banzo do voo 2
            _bm_caixa(bm, xs - 0.05, xs + 0.05, y1, y2, z_pat - 0.17, z_pat - 0.07)               # viga do patamar
            _bm_caixa(bm, xs - 0.05, xs + 0.05, y3, y_fim, z_topo - 0.17, z_topo - 0.07)
        # pilares até o chão, sob o patamar, o voo 2 e o topo
        for yp in (y1 + 0.05, y2 - 0.05, y2 + 1.0, y2 + 2.0, y3 - 0.05, y_fim - 0.1):
            zp = max(0.0, _z_escada(yp) - 0.16)
            for xs in (x0 + 0.08, x1 - 0.08):
                _bm_caixa(bm, xs - 0.06, xs + 0.06, yp - 0.06, yp + 0.06, 0.0, zp)
        for ya_, yb_ in ((y1 + 0.05, y2 - 0.05), (y2 - 0.05, y2 + 1.0), (y2 + 1.0, y2 + 2.0), (y2 + 2.0, y3 - 0.05)):
            za_, zb_ = _z_escada(ya_) - 0.2, _z_escada(yb_) - 0.2
            if za_ < 0.4:
                continue
            _diagonal(bm, Vector((x0 + 0.1, ya_, 0.05)), Vector((x1 - 0.1, yb_, min(za_, zb_))), 0.06)  # contravento em X
            _diagonal(bm, Vector((x1 - 0.1, ya_, 0.05)), Vector((x0 + 0.1, yb_, min(za_, zb_))), 0.06)
        # guarda leste: montantes e corrimão que acompanham o voo
        for (ya_, za_, yb_, zb_) in ((Y_INI, 0.0, y1, z_pat), (y2, z_pat, y3, z_topo)):
            n = PASSOS
            for i in range(n + 1):
                f = i / n
                y, z = ya_ + (yb_ - ya_) * f, za_ + (zb_ - za_) * f
                _bm_caixa(bm, X_GUARDA - 0.025, X_GUARDA + 0.025, y - 0.025, y + 0.025, z, z + 0.95)
            _diagonal(bm, Vector((X_GUARDA, ya_, za_ + 0.95)), Vector((X_GUARDA, yb_, zb_ + 0.95)), 0.05)
            _diagonal(bm, Vector((X_GUARDA, ya_, za_ + 0.5)), Vector((X_GUARDA, yb_, zb_ + 0.5)), 0.03)
            _diagonal(bm, Vector((x0 + 0.04, ya_, za_ + 0.9)), Vector((x0 + 0.04, yb_, zb_ + 0.9)), 0.04)  # corrimão no muro
        for (ya_, yb_, z) in ((y1, y2, z_pat), (y3, y_fim, z_topo)):                  # guarda dos patamares
            _bm_caixa(bm, X_GUARDA - 0.025, X_GUARDA + 0.025, ya_, yb_, z + 0.92, z + 0.97)
            for yp in (ya_ + 0.05, (ya_ + yb_) / 2, yb_ - 0.05):
                _bm_caixa(bm, X_GUARDA - 0.025, X_GUARDA + 0.025, yp - 0.025, yp + 0.025, z, z + 0.95)
        # o portão fechado no alto (sem saída nesta fatia)
        yg = y_fim - 0.12
        _bm_caixa(bm, x0, x1 + 0.08, yg - 0.04, yg + 0.04, z_topo + 1.18, z_topo + 1.26)
        for k in range(10):
            xg = x0 + 0.1 + k * (x1 - x0 - 0.1) / 9
            _bm_caixa(bm, xg - 0.02, xg + 0.02, yg - 0.03, yg + 0.03, z_topo, z_topo + 1.26)
        _bm_caixa(bm, x0, x1 + 0.08, yg - 0.04, yg + 0.04, z_topo + 0.5, z_topo + 0.56)
    _objeto_de("estrutura", estrutura, M["ferro"])

    # --- o cano de vapor que sai do muro e cruza o voo 2 (cor do ferro; dá escala e quebra a parede lisa)
    def cano(bm):
        yc = y2 + 1.0
        _bm_caixa(bm, X_MURO[1], X_MURO[1] + 0.16, yc - 0.07, yc + 0.07, 0.0, _z_escada(yc) + 1.1)
        _bm_caixa(bm, X_MURO[1], X_MURO[1] + 0.2, yc - 0.1, yc + 0.1, _z_escada(yc) + 1.1, _z_escada(yc) + 1.2)
    _objeto_de("cano_muro", cano, M["ferro"])
    _objeto_de("cano_valvula", lambda bm: _bm_caixa(bm, X_MURO[1] + 0.16, X_MURO[1] + 0.26, y2 + 0.94, y2 + 1.06,
                                                    _z_escada(y2 + 1.0) + 0.35, _z_escada(y2 + 1.0) + 0.47),
               M["latao"])
    return {}
