"""Kit de interior de Caldris (F5-01): cama, baú, caixa de aluguel, mesa, banco, prensa, caldeira, bancada,
balcão, tribuna e cartaz.

Mesmo contrato de `caldris/objetos.py`: `f(el, fase)` monta o objeto centrado na origem, dentro da pegada de
content/props/caldris.yaml (x = leste; Y do Blender = -y do jogo) e devolve, quando há luz, os pontos do mundo
(`luz0`). Materiais reaproveitados de `objetos._mat` (ferro, madeira, latão, tijolo de Caldris, vidro de gás).
`FORMAS` é somado ao de objetos.py. Sem texto legível em nenhum quadro.
"""
from mathutils import Vector

from caldris.objetos import _mat
from caldris.pecas_caldris import cilindro, tronco_q
from construcoes.casa import _bm_caixa as cx, _diagonal as diag, _objeto_de as ob


def _horx(bm, x0, x1, y, z, r, seg=10):
    """Cilindro deitado ao longo de X."""
    import bmesh
    res = bmesh.ops.create_cone(bm, cap_ends=True, segments=seg, radius1=r, radius2=r, depth=x1 - x0)
    for v in res["verts"]:
        v.co = Vector(((x0 + x1) / 2 + v.co.z, y + v.co.x, z + v.co.y))


def _pes(bm, x0, x1, y0, y1, z1, e=0.05):
    """Quatro pés quadrados do chão até z1."""
    for xx in (x0 + e, x1 - e):
        for yy in (y0 + e, y1 - e):
            cx(bm, xx - e, xx + e, yy - e, yy + e, 0.0, z1)


# ---------------------------------------------------------------- cama de ferro (1 × 2)

def cama_ferro(el, fase):
    """Cama de ferro de operário: cabeceira alta e peseira baixa de barras, colchão de pano fino, um cobertor
    dobrado e um travesseiro chato. Pegada 1 × 2, cabeceira ao norte."""
    M = _mat()

    def armacao(bm):
        _pes(bm, -0.46, 0.46, -0.96, 0.96, 0.32, 0.03)
        cx(bm, -0.46, 0.46, -0.96, 0.96, 0.3, 0.34)                      # estrado
        for yy, alto in ((0.93, 1.12), (-0.93, 0.7)):                    # cabeceira e peseira
            cx(bm, -0.47, -0.41, yy - 0.03, yy + 0.03, 0.0, alto)
            cx(bm, 0.41, 0.47, yy - 0.03, yy + 0.03, 0.0, alto)
            cx(bm, -0.47, 0.47, yy - 0.03, yy + 0.03, alto - 0.07, alto)
            cx(bm, -0.47, 0.47, yy - 0.03, yy + 0.03, 0.36, 0.42)
            for k in range(-3, 4):
                cx(bm, k * 0.12 - 0.012, k * 0.12 + 0.012, yy - 0.015, yy + 0.015, 0.42, alto - 0.07)
    ob("cama_ferro", armacao, M["ferro"])
    ob("cama_colchao", lambda bm: cx(bm, -0.42, 0.42, -0.88, 0.88, 0.34, 0.46), M["pano"])
    ob("cama_cobertor", lambda bm: cx(bm, -0.44, 0.44, -0.8, 0.1, 0.46, 0.5), M["fumo"])
    ob("cama_travesseiro", lambda bm: cx(bm, -0.3, 0.3, 0.45, 0.82, 0.46, 0.55), M["clara"])
    return None


# ---------------------------------------------------------------- baú (1 × 1)

def bau(el, fase):
    """Baú de tábuas com cintas e cantoneiras de ferro e fecho de latão. Pegada 1 × 1, altura 0.65."""
    M = _mat()

    def corpo(bm):
        cx(bm, -0.45, 0.45, -0.28, 0.28, 0.0, 0.5)
        cx(bm, -0.46, 0.46, -0.29, 0.29, 0.5, 0.58)
        cx(bm, -0.44, 0.44, -0.27, 0.27, 0.58, 0.64)
    ob("bau_corpo", corpo, M["madeira"])

    def ferros(bm):
        for xx in (-0.3, 0.3):
            cx(bm, xx - 0.03, xx + 0.03, -0.3, 0.3, 0.0, 0.66)           # cintas
        for sx in (-1, 1):
            for sy in (-1, 1):
                cx(bm, sx * 0.46 - 0.025, sx * 0.46 + 0.025, sy * 0.29 - 0.025, sy * 0.29 + 0.025, 0.0, 0.64)
        cx(bm, -0.46, 0.46, -0.3, 0.3, 0.0, 0.04)
    ob("bau_ferro", ferros, M["ferro"])
    ob("bau_fecho", lambda bm: cx(bm, -0.06, 0.06, -0.31, -0.28, 0.46, 0.62), M["latao"])
    return None


# ---------------------------------------------------------------- caixa de aluguel (1 × 1)

def caixa_aluguel(el, fase):
    """Caixa de latão na parede (a caixa do aluguel): painel de tijolo de 1 m, caixa de latão com fenda e
    cadeado, plaquinha de ferro lisa e um gancho para o recibo. Pegada 1 × 1, parede ao norte."""
    M = _mat()
    ob("caixa_parede", lambda bm: cx(bm, -0.5, 0.5, 0.36, 0.5, 0.0, 2.0), M["tijolo"])

    def caixa(bm):
        cx(bm, -0.3, 0.3, 0.12, 0.36, 1.1, 1.6)
        cx(bm, -0.32, 0.32, 0.1, 0.2, 1.56, 1.64)                        # tampa saliente
        cx(bm, -0.14, 0.14, 0.095, 0.115, 1.5, 1.52)                     # fenda (relevo)
        cx(bm, -0.05, 0.05, 0.09, 0.12, 1.22, 1.36)                      # cadeado
    ob("caixa_latao", caixa, M["latao"])

    def ferro(bm):
        cx(bm, -0.22, 0.22, 0.34, 0.37, 1.7, 1.9)                        # plaquinha lisa
        cx(bm, 0.36, 0.40, 0.3, 0.4, 1.25, 1.5)                          # gancho do recibo
        cx(bm, 0.36, 0.40, 0.2, 0.3, 1.45, 1.5)
    ob("caixa_ferro", ferro, M["ferro"])
    return None


# ---------------------------------------------------------------- mesa de tábua (2 × 1)

def mesa_tabua(el, fase):
    """Mesa de tábuas grossas sobre cavaletes, com uma caneca e um prato de lata. Pegada 2 × 1, altura 0.9."""
    M = _mat()

    def mesa(bm):
        cx(bm, -0.95, 0.95, -0.42, 0.42, 0.78, 0.86)
        for k in range(1, 4):                                            # juntas das tábuas
            cx(bm, -0.95, 0.95, -0.42 + k * 0.21 - 0.006, -0.42 + k * 0.21 + 0.006, 0.855, 0.87)
        for sx in (-1, 1):
            cx(bm, sx * 0.7 - 0.05, sx * 0.7 + 0.05, -0.36, 0.36, 0.0, 0.78)
            cx(bm, sx * 0.7 - 0.05, sx * 0.7 + 0.05, -0.4, 0.4, 0.0, 0.07)
        cx(bm, -0.7, 0.7, -0.03, 0.03, 0.3, 0.37)                        # travessa
    ob("mesa_tabuas", mesa, M["madeira"])
    ob("mesa_caneca", lambda bm: cilindro(bm, 0.4, 0.1, 0.87, 1.01, 0.05, 0.05, seg=8), M["latao"])
    ob("mesa_prato", lambda bm: cilindro(bm, -0.3, -0.05, 0.87, 0.9, 0.13, 0.11, seg=10), M["ferro2"])
    return None


# ---------------------------------------------------------------- banco comprido (2 × 1)

def banco_comprido(el, fase):
    """Banco comprido de tábua com duas pernas de ripa e uma travessa. Pegada 2 × 1 (a tábua ocupa só a faixa
    central), altura 0.5."""
    M = _mat()

    def banco(bm):
        cx(bm, -0.95, 0.95, -0.2, 0.2, 0.42, 0.5)
        for sx in (-1, 1):
            cx(bm, sx * 0.75 - 0.04, sx * 0.75 + 0.04, -0.17, 0.17, 0.0, 0.42)
            diag(bm, Vector((sx * 0.75, -0.17, 0.05)), Vector((sx * 0.75, 0.0, 0.4)), 0.025)
        cx(bm, -0.75, 0.75, -0.015, 0.015, 0.14, 0.2)
    ob("banco_tabua", banco, M["clara"])
    return None


# ---------------------------------------------------------------- prensa (3 × 2)

def prensa(el, fase):
    """A prensa do C1: base de laje, duas colunas de ferro rebitadas, travessão e cilindro de êmbolo; no meio
    uma bigorna com uma chapa por estampar, volante de latão no alto e alavanca de madeira de lado.
    Pegada 3 × 2, ~2.9 m."""
    M = _mat()
    ob("prensa_base", lambda bm: cx(bm, -1.4, 1.4, -0.9, 0.9, 0.0, 0.22), M["laje"])

    def estrutura(bm):
        cx(bm, -1.2, 1.2, -0.7, 0.7, 0.22, 0.4)                          # mesa-base de ferro
        for sx in (-1, 1):
            tronco_q(bm, sx * 1.0, 0.0, 0.4, 2.3, 0.22, 0.18)             # colunas
            for z in (0.8, 1.4, 2.0):
                cx(bm, sx * 1.0 - 0.24, sx * 1.0 + 0.24, -0.24, 0.24, z, z + 0.05)   # cintas rebitadas
        cx(bm, -1.25, 1.25, -0.32, 0.32, 2.3, 2.62)                       # travessão superior
        cx(bm, -0.5, 0.5, -0.4, 0.4, 0.4, 0.62)                           # bigorna
        cilindro(bm, 0, 0, 1.3, 2.3, 0.2, 0.2, seg=10)                    # cilindro do êmbolo
        cilindro(bm, 0, 0, 0.78, 1.3, 0.09, 0.09, seg=8)                  # haste
        cx(bm, -0.35, 0.35, -0.35, 0.35, 0.66, 0.78)                      # cabeçote do estampo
        cx(bm, 1.25, 1.34, -0.5, 0.5, 0.4, 1.0)                           # armação da alavanca
    ob("prensa_ferro", estrutura, M["ferro"])

    def latao(bm):
        _horx(bm, -0.34, 0.34, 0.0, 2.8, 0.03, seg=8)                     # barra do volante
        cilindro(bm, 0, 0, 2.62, 2.78, 0.07, 0.07, seg=8)
        for s in (-1, 1):
            cilindro(bm, s * 0.34, 0.0, 2.7, 2.9, 0.07, 0.07, seg=8)      # bolas das pontas
        for z in (1.45, 2.15):
            cilindro(bm, 0, 0, z, z + 0.05, 0.22, 0.22, seg=10)           # aros de latão no cilindro
    ob("prensa_latao", latao, M["latao"])
    ob("prensa_chapa", lambda bm: cx(bm, -0.4, 0.4, -0.3, 0.3, 0.62, 0.66), M["ferro2"])

    def alavanca(bm):
        diag(bm, Vector((1.3, 0.0, 0.9)), Vector((1.3, -0.95, 1.5)), 0.09)
        cilindro(bm, 1.3, -0.95, 1.5, 1.72, 0.07, 0.07, seg=8)
    ob("prensa_alavanca", alavanca, M["madeira"])
    return None


# ---------------------------------------------------------------- caldeira de interior (2 × 2)

def caldeira_int(el, fase):
    """Caldeira de fábrica por dentro: tambor horizontal de ferro sobre alvenaria de tijolo, boca com luz de
    gás (luz_gas, nunca brasa), manômetro de latão, cano que sobe e válvula. Pegada 2 × 2, ~2.4 m."""
    M = _mat()
    ob("cald_alvenaria", lambda bm: cx(bm, -0.95, 0.95, -0.7, 0.95, 0.0, 0.75), M["tijolo"])

    def tambor(bm):
        _horx(bm, -0.95, 0.95, 0.0, 1.35, 0.6, seg=14)
        for xx in (-0.55, 0.0, 0.55):                                      # cintas
            _horx(bm, xx - 0.04, xx + 0.04, 0.0, 1.35, 0.64, seg=14)
        for s in (-1, 1):
            _horx(bm, s * 0.95 - 0.03, s * 0.95 + 0.03, 0.0, 1.35, 0.68, seg=14)   # tampos
        cx(bm, -0.85, 0.85, -0.7, -0.5, 0.75, 1.0)                         # porta da fornalha
        cilindro(bm, 0.55, 0.3, 1.9, 2.4, 0.13, 0.12, seg=10)             # chaminé curta
        cilindro(bm, 0.55, 0.3, 1.3, 1.9, 0.08, 0.08, seg=8)              # cano que sobe do tambor
    ob("cald_ferro", tambor, M["ferro"])
    ob("cald_boca", lambda bm: cx(bm, -0.45, 0.45, -0.72, -0.5, 0.14, 0.52), M["vidro"])

    def moldura(bm):
        cx(bm, -0.52, 0.52, -0.74, -0.7, 0.1, 0.14)
        cx(bm, -0.52, 0.52, -0.74, -0.7, 0.52, 0.56)
        cx(bm, -0.52, -0.48, -0.74, -0.7, 0.14, 0.52)
        cx(bm, 0.48, 0.52, -0.74, -0.7, 0.14, 0.52)
    ob("cald_moldura", moldura, M["ferro2"])

    def latao(bm):
        _horx(bm, -1.0, -0.94, 0.0, 1.35, 0.16, seg=10)                    # manômetro no tampo esquerdo
        cilindro(bm, 0.55, 0.3, 1.6, 1.7, 0.13, 0.13, seg=10)              # válvula de latão
        cilindro(bm, 0.55, 0.3, 1.7, 1.78, 0.04, 0.04, seg=8)
    ob("cald_latao", latao, M["latao"])
    return {"luz0": [0.0, 0.7, 0.4]}


# ---------------------------------------------------------------- bancada de ferro (2 × 1)

def bancada_ferro(el, fase):
    """Bancada de oficina: tampo de tábua grossa chapeado de ferro, pés de ferro, uma morsa de latão numa
    ponta, gaveta e ferramentas deitadas. Pegada 2 × 1, altura 1.1."""
    M = _mat()

    def pes(bm):
        _pes(bm, -0.95, 0.95, -0.4, 0.4, 0.95, 0.05)
        cx(bm, -0.9, 0.9, -0.3, 0.3, 0.3, 0.35)                            # prateleira de baixo
        cx(bm, -0.95, 0.95, -0.42, 0.42, 0.95, 1.0)                        # chapa do tampo
        cx(bm, -0.3, 0.3, -0.34, 0.4, 0.5, 0.92)                           # gaveta
    ob("bancada_ferro", pes, M["ferro"])
    ob("bancada_tampo", lambda bm: cx(bm, -0.95, 0.95, -0.4, 0.4, 1.0, 1.1), M["madeira"])

    def morsa(bm):
        cx(bm, 0.62, 0.86, -0.15, 0.15, 1.1, 1.3)
        cx(bm, 0.62, 0.86, -0.15, -0.1, 1.3, 1.36)
        _horx(bm, 0.5, 0.95, 0.0, 1.2, 0.025, seg=6)
        cilindro(bm, 0.95, 0.0, 1.14, 1.26, 0.04, 0.04, seg=8)
    ob("bancada_morsa", morsa, M["latao"])

    def ferramentas(bm):
        cx(bm, -0.7, -0.1, -0.15, -0.1, 1.1, 1.14)                         # lima deitada
        cx(bm, -0.78, -0.62, -0.18, -0.07, 1.1, 1.22)                      # cabeça de martelo
        _horx(bm, -0.5, 0.2, 0.15, 1.13, 0.025, seg=6)
        cx(bm, 0.2, 0.3, 0.1, 0.2, 1.1, 1.18)
    ob("bancada_ferramentas", ferramentas, M["ferro2"])
    return None


# ---------------------------------------------------------------- balcão de bar (3 × 1)

def balcao_bar(el, fase):
    """Balcão de bar de 3 m: corpo de tábuas, tampo saliente, apoio de pé de ferro, prateleira de trás com
    garrafas e barris, canecas e uma torneira de latão. Pegada 3 × 1, altura 1.2 (prateleira 2.0)."""
    M = _mat()

    def corpo(bm):
        cx(bm, -1.45, 1.45, -0.32, 0.18, 0.0, 1.05)
        for k in range(-3, 4):                                             # ripas do frontal
            cx(bm, k * 0.4 - 0.012, k * 0.4 + 0.012, -0.34, -0.32, 0.08, 1.0)
        cx(bm, -1.5, 1.5, -0.38, 0.24, 1.05, 1.13)                         # tampo saliente
    ob("balcao_corpo", corpo, M["madeira"])
    ob("balcao_apoio", lambda bm: _horx(bm, -1.4, 1.4, -0.4, 0.2, 0.03, seg=8), M["ferro"])

    def prateleira(bm):
        for xx in (-1.4, 1.4):
            cx(bm, xx - 0.04, xx + 0.04, 0.3, 0.4, 0.0, 1.95)
        for z in (1.2, 1.65, 1.9):
            cx(bm, -1.45, 1.45, 0.26, 0.44, z, z + 0.05)
    ob("balcao_prateleira", prateleira, M["clara"])

    def garrafas(bm):
        for k in range(8):
            x = -1.2 + k * 0.34
            cilindro(bm, x, 0.35, 1.25, 1.55, 0.05, 0.05, seg=8)
            cilindro(bm, x, 0.35, 1.55, 1.68, 0.02, 0.02, seg=6)
    ob("balcao_garrafas", garrafas, M["ferro2"])

    def barris(bm):
        for xx in (-0.9, 0.3):
            cilindro(bm, xx, 0.34, 1.7, 1.9, 0.16, 0.16, seg=10)
    ob("balcao_barris", barris, M["madeira"])

    def latao(bm):
        for k in range(4):
            cilindro(bm, -0.9 + k * 0.28, -0.1, 1.13, 1.23, 0.05, 0.05, seg=8)   # canecas
        cilindro(bm, 1.0, -0.05, 1.13, 1.4, 0.04, 0.04, seg=8)             # torneira
        cx(bm, 0.95, 1.05, -0.2, -0.04, 1.34, 1.4)
    ob("balcao_latao", latao, M["latao"])
    return None


# ---------------------------------------------------------------- tribuna (3 × 2)

def tribuna(el, fase):
    """Tribuna da assembleia: estrado de tábua de 0.4 m com degrau na frente, mesa de tábua com toalha de
    pano, um púlpito baixo e uma faixa de pano lisa (sem letra) atrás, em dois mastros. Pegada 3 × 2,
    altura 1.75."""
    M = _mat()

    def estrado(bm):
        cx(bm, -1.45, 1.45, -0.95, 0.95, 0.0, 0.4)
        cx(bm, -0.7, 0.7, -0.98, -0.78, 0.0, 0.2)                          # degrau
        for k in range(-3, 4):
            cx(bm, k * 0.4 - 0.01, k * 0.4 + 0.01, -0.96, -0.95, 0.04, 0.38)
    ob("tribuna_estrado", estrado, M["madeira"])

    def mesa(bm):
        cx(bm, -1.0, 1.0, -0.2, 0.3, 0.98, 1.04)
        for sx in (-1, 1):
            cx(bm, sx * 0.9 - 0.05, sx * 0.9 + 0.05, -0.15, 0.25, 0.4, 0.98)
        cx(bm, -0.15, 0.15, -0.55, -0.4, 0.4, 1.1)                         # púlpito
    ob("tribuna_mesa", mesa, M["clara"])
    ob("tribuna_toalha", lambda bm: cx(bm, -1.05, 1.05, -0.24, 0.34, 0.92, 0.98), M["pano"])
    ob("tribuna_faixa", lambda bm: cx(bm, -1.3, 1.3, 0.78, 0.82, 1.3, 1.65), M["fumo"])

    def mastros(bm):
        for xx in (-1.3, 1.3):
            cx(bm, xx - 0.05, xx + 0.05, 0.76, 0.88, 0.4, 1.74)
        cx(bm, -1.3, 1.3, 0.76, 0.88, 1.65, 1.7)
    ob("tribuna_mastros", mastros, M["ferro"])
    return None


# ---------------------------------------------------------------- cartaz / edital (1 × 1)

def cartaz(el, fase):
    """Edital pregado numa tábua em dois postes: papel chapado com faixas escuras no lugar das letras (sem
    texto legível), selo de latão e pregos. Pegada 1 × 1, altura 2.0."""
    M = _mat()

    def postes(bm):
        for xx in (-0.42, 0.42):
            cx(bm, xx - 0.04, xx + 0.04, -0.05, 0.05, 0.0, 2.0)
        cx(bm, -0.46, 0.46, -0.04, 0.04, 1.05, 1.1)
        cx(bm, -0.46, 0.46, -0.04, 0.04, 1.85, 1.9)
    ob("cartaz_postes", postes, M["madeira"])
    ob("cartaz_tabua", lambda bm: cx(bm, -0.4, 0.4, -0.06, -0.03, 1.08, 1.88), M["clara"])
    ob("cartaz_papel", lambda bm: cx(bm, -0.32, 0.32, -0.075, -0.06, 1.2, 1.8), M["pano"])

    def tarjas(bm):
        cx(bm, -0.24, 0.24, -0.09, -0.075, 1.66, 1.74)                     # título
        for k in range(4):
            cx(bm, -0.24, 0.24 - 0.06 * (k % 2), -0.085, -0.075, 1.52 - k * 0.09, 1.56 - k * 0.09)
    ob("cartaz_tarjas", tarjas, M["ferro2"])

    def selo(bm):
        cilindro(bm, 0.16, -0.095, 1.24, 1.3, 0.05, 0.05, seg=8)
        for sx in (-1, 1):
            for z in (1.2, 1.78):
                cx(bm, sx * 0.3 - 0.01, sx * 0.3 + 0.01, -0.09, -0.07, z, z + 0.02)
    ob("cartaz_selo", selo, M["latao"])
    return None


FORMAS = {f.__name__: f for f in (cama_ferro, bau, caixa_aluguel, mesa_tabua, banco_comprido, prensa,
                                  caldeira_int, bancada_ferro, balcao_bar, tribuna, cartaz)}
