"""Kit de construção de Caldris (F2-02): o Fundo de Fornal, a cidade vertical de tijolo frio e ferro pintado.

Modelado no `ferrugem_cidade/predio.py` (que este módulo só importa, nunca muda) e com as mesmas
convenções: a pegada fica centrada na origem, x para leste, y do jogo para o sul; no Blender, Y = -y.
Faces visíveis: sul (-Y, na luz) e leste (+X, na sombra). A pegada é a colisão do mapa: o corpo, a
escada, o varal e o cano ficam dentro dela (só a cornija e o peitoril passam do corpo, para dentro da
folga), e o construtor confere (`_conferir`).

Diferenças para Brasa-Velha: 3 a 4 andares marcados por cinta, janelas altas e estreitas de verga
reta com caixilho de ferro pintado, porta direto na rua, telhado quase plano atrás de platibanda
(nada de chapa de uma água), luz de janela em cor de gás (rampa `luz_gas`, nunca fogo).

Campos da ficha (além de largura, profundidade, quadro, âncora e variantes):
  altura         altura total até o topo da platibanda (m)
  andares        3 | 4
  corpo          [w, d, dx, dy] em metros do jogo: a caixa de tijolo dentro da pegada (as folgas
                 da frente, do leste e da escada)
  platibanda     altura da platibanda sobre o último andar (padrão 0,7)
  cobertura      chapa | lousa (o tapete do telhado, atrás da platibanda)
  fuligem        0..1: tijolo recozido e escorridos sob a cornija
  janelas        {S: [pos...], E: [pos...]}: uma janela por andar em cada posição (pos em metros
                 ao longo da face; S do canto oeste, E do canto sul); largura/altura em
                 `janela: [larg, alt]`
  porta          {pos, largura, altura}: porta de ferro e tábua na face S, no térreo
  acesas         número de janelas acesas (sorteadas, cor de gás) ou lista [[face, pos, andar]...]
  lampiao        {pos, z}: lampião de gás ao lado da porta (vira luz do mundo)
  escada_externa true + `escada: {de, ate, largura, patamar}`: escada de ferro em ziguezague na face E,
                 um patamar com porta de ferro por andar
  varal          {face, de, ate, andar}: corda entre duas mãos-francesas, com panos
  cano           {face, pos}: cano de vapor rente à parede, com válvula de latão
  chamine        {x, y, acima}: chaminé de tijolo (vira ponto de fumaça)
  caixa_dagua    {x, y}: caixa d'água de ferro no telhado, sobre pés
Campos do F2-03 (pecas_caldris.py; só acréscimos):
  vitrine        {pos, largura, z, altura}: vitrine iluminada no térreo da face S
  placa          {pos, largura, z, altura}: placa de ferro com um caneco de latão (sem letra legível)
  portao         {pos, largura, altura}: portão gradeado na face S com a boca da caldeira acesa (luz_gas)
  chamine_alta   {x, y, altura, base, topo, cintas}: chaminé de tijolo cônica, cintas de ferro (fumaça)
  respiros       [{x, y, acima}]: tubos de escape de vapor no telhado (pontos de fumaça)
  frontao        {pos, largura, altura, prof, letreiro}: frontão triangular sobre a face S, com letreiro em branco (F5-02)
  porta.dupla    true: folha dupla (tira de ferro ao meio e duas fileiras de rebites)
  forma          "escadaria": outra peça, a escadaria junto ao muro de arrimo (escadaria_caldris.py)
"""
import math
import random

import bmesh
from mathutils import Vector

from construcoes.casa import _bm_caixa, _diagonal, _objeto_de
from ferrugem_cidade.predio import _caixa_local, _poligono_local, _recozidos, _sistema
from nucleo import geo, materiais
from caldris import pecas_caldris

BASE = 0.32          # altura da base de laje (m)
PLAT_ESP = 0.28      # espessura da platibanda (m)


# ----------------------------------------------------------------------------- materiais

def _materiais(p):
    m = {}
    m["tijolo"] = materiais.material("cald_tijolo", "tijolo_caldris", k=0.7, textura="tijolo_caldris.png",
                                     escala=0.38, oa=0.85, linhas=False, escala2=0.07, peso2=0.25)
    m["cinta"] = materiais.material("cald_cinta", "tijolo_caldris", k=0.45, textura="tijolo_caldris.png",
                                    escala=0.5, oa=0.8, tons=[2, 4], linhas=False)
    m["recozido"] = materiais.material("cald_recozido", "tijolo_caldris", k=0.2, oa=0.6, tons=[0, 1],
                                       linhas=False, grupo="cald_tijolo")
    m["base"] = materiais.material("cald_laje", "escoria", k=0.5, textura="pedra.png", escala=0.6, oa=0.9,
                                   tons=[1, 3])
    m["ferro"] = materiais.material("cald_ferro", "ferro_pintado", k=0.35, textura="ferro_rebite.png",
                                    escala=0.5, oa=0.6, tons=[0, 3])
    m["caixilho"] = materiais.material("cald_caixilho", "ferro_pintado", k=0.1, oa=0.6, tons=[1, 4])
    m["porta"] = materiais.material("cald_porta", "madeira_escura", k=0.5, textura="tabuas.png", escala=0.8, oa=0.8)
    m["vidro"] = materiais.material("cald_vidro", "vidro", k=0.1, emissivo=True, contorno=False, linhas=False,
                                    rampa_brilho="luz_gas")
    m["vidro_apagado"] = materiais.material("cald_vidro_apagado", "vidro", k=0.1, contorno=False, linhas=False,
                                            oa=0.7)
    if p.get("cobertura", "chapa") == "lousa":
        m["teto"] = materiais.material("cald_lousa", "lousa", k=1.0, textura="lousa.png", escala=0.75, oa=1.0,
                                       linhas=False)
    else:
        m["teto"] = materiais.material("cald_chapa", "chapa", k=0.3, textura="chapa.png", escala=0.24, oa=0.9,
                                       tons=[0, 3])
    m["boca"] = materiais.material("cald_boca", "luz_gas", k=0.1, emissivo=True, contorno=False, linhas=False,
                                   rampa_brilho="luz_gas")
    m["vazio"] = materiais.material("cald_vazio", "quase_preto", k=0.0, oa=0.0, linhas=False, contorno=False)
    m["latao"] = materiais.material("cald_latao", "latao", k=0.2, oa=0.5)
    m["linho"] = materiais.material("cald_linho", "linho", k=0.2, oa=0.8, luz_min=0.15)
    m["pano"] = materiais.material("cald_pano", "tecido_cinza", k=0.2, oa=0.8, luz_min=0.1)
    m["pano2"] = materiais.material("cald_pano2", "tecido_marrom", k=0.2, oa=0.8, luz_min=0.1)
    return m


# ----------------------------------------------------------------------------- utilidades

def _ext(P, pts, z=0.0):
    """Retângulo (Blender) coberto por pontos (u, n) de um sistema de face."""
    vs = [P(u, n, z) for u, n in pts]
    return (min(v.x for v in vs), max(v.x for v in vs), min(v.y for v in vs), max(v.y for v in vs))


def _conferir(nome, ext, w, d):
    x0, x1, y0, y1 = ext
    e = 1e-3
    if x0 < -w / 2 - e or x1 > w / 2 + e or y0 < -d / 2 - e or y1 > d / 2 + e:
        raise RuntimeError("%s sai da pegada %.1f × %.1f m: x [%.2f, %.2f], y [%.2f, %.2f]"
                           % (nome, w, d, x0, x1, -y1, -y0))


def _lista(x):
    if not x:
        return []
    return x if isinstance(x, list) else [x]


# ----------------------------------------------------------------------------- janelas e portas

def _janelas(lista, P_de, M, larg, alt):
    """lista de (face, pos, za, acesa): vidro, caixilho de ferro pintado, verga reta e peitoril."""
    hl = larg / 2
    vidro_ac, vidro_ap, caix, pedra = [], [], [], []
    for face, pos, za, acesa in lista:
        P = P_de[face]
        (vidro_ac if acesa else vidro_ap).append((P, pos, za))
        caix.append((P, pos, za))
        pedra.append((P, pos, za))

    def f_vidro(itens):
        def construir(bm):
            for P, pos, za in itens:
                _poligono_local(bm, P, [(pos - hl, za), (pos + hl, za), (pos + hl, za + alt), (pos - hl, za + alt)], 0.008)
        return construir

    def f_caix(bm):
        for P, pos, za in caix:
            for u in (pos - hl, pos + hl - 0.05):          # montantes
                _caixa_local(bm, P, u, u + 0.05, 0.008, 0.045, za, za + alt)
            for z in (za, za + alt - 0.05):                # travessas de cima e de baixo
                _caixa_local(bm, P, pos - hl, pos + hl, 0.008, 0.045, z, z + 0.05)
            _caixa_local(bm, P, pos - 0.02, pos + 0.02, 0.008, 0.045, za, za + alt)      # montante central
            _caixa_local(bm, P, pos - hl, pos + hl, 0.008, 0.045, za + alt * 0.62, za + alt * 0.62 + 0.04)   # bandeira

    def f_pedra(bm):
        for P, pos, za in pedra:
            _caixa_local(bm, P, pos - hl - 0.1, pos + hl + 0.1, -0.01, 0.07, za + alt, za + alt + 0.16)   # verga reta
            _caixa_local(bm, P, pos - hl - 0.07, pos + hl + 0.07, -0.01, 0.12, za - 0.09, za)             # peitoril
    if vidro_ac:
        _objeto_de("vidro_aceso", f_vidro(vidro_ac), M["vidro"])
    if vidro_ap:
        _objeto_de("vidro_apagado", f_vidro(vidro_ap), M["vidro_apagado"])
    _objeto_de("caixilhos", f_caix, M["caixilho"])
    _objeto_de("vergas", f_pedra, M["cinta"])


def _porta(porta, P, M, z0=0.0, nome="porta", soleira=True):
    pos = porta["pos"]
    larg = porta.get("largura", 1.1)
    alt = porta.get("altura", 2.25)
    hl = larg / 2

    def folha(bm):
        _poligono_local(bm, P, [(pos - hl, z0), (pos + hl, z0), (pos + hl, z0 + alt), (pos - hl, z0 + alt)], 0.006)
    _objeto_de(nome + "_folha", folha, M["porta"])

    def ferro(bm):
        for u in (pos - hl - 0.05, pos + hl - 0.02):                       # ombreiras de ferro
            _caixa_local(bm, P, u, u + 0.07, -0.01, 0.05, z0, z0 + alt + 0.1)
        _caixa_local(bm, P, pos - hl - 0.12, pos + hl + 0.12, -0.01, 0.07, z0 + alt, z0 + alt + 0.16)   # verga
        for z in (0.4, alt - 0.5):                                         # dobradiças compridas
            _caixa_local(bm, P, pos - hl + 0.03, pos + hl - 0.14, 0.006, 0.03, z0 + z, z0 + z + 0.08)
        _caixa_local(bm, P, pos + hl - 0.24, pos + hl - 0.16, 0.006, 0.06, z0 + alt * 0.48, z0 + alt * 0.48 + 0.1)
        for z in (0.55, 0.95, 1.35, 1.75):                                 # fileira de rebites
            _caixa_local(bm, P, pos - 0.02, pos + 0.02, 0.006, 0.035, z0 + z, z0 + z + 0.04)
    _objeto_de(nome + "_ferro", ferro, M["ferro"])
    if porta.get("dupla"):
        def meio(bm):
            _caixa_local(bm, P, pos - 0.04, pos + 0.04, 0.006, 0.05, z0, z0 + alt)
            for dx in (-1, 1):
                for z in (0.9, 1.5, 2.1):
                    if z < alt - 0.2:
                        _caixa_local(bm, P, pos + dx * hl * 0.5 - 0.03, pos + dx * hl * 0.5 + 0.03, 0.006, 0.04,
                                     z0 + z, z0 + z + 0.06)
        _objeto_de(nome + "_meio", meio, M["ferro"])
    if soleira:
        _objeto_de(nome + "_soleira", lambda bm: _caixa_local(bm, P, pos - hl - 0.15, pos + hl + 0.15, -0.01, 0.2,
                                                            0.0, 0.09), M["base"])


def _lampiao(a, P, M):
    """Lampião de gás num braço de ferro; o vidro aceso vira luz do mundo. Devolve o ponto (Vector)."""
    pos, z = a["pos"], a.get("z", 2.5)

    def ferro(bm):
        _caixa_local(bm, P, pos - 0.02, pos + 0.02, 0.0, 0.13, z - 0.04, z)
        _caixa_local(bm, P, pos - 0.04, pos + 0.04, 0.08, 0.18, z - 0.03, z + 0.12)      # topo
        _caixa_local(bm, P, pos - 0.04, pos + 0.04, 0.08, 0.18, z - 0.31, z - 0.26)      # fundo
    _objeto_de("lampiao_ferro", ferro, M["ferro"])
    _objeto_de("lampiao_vidro", lambda bm: _caixa_local(bm, P, pos - 0.035, pos + 0.035, 0.09, 0.17, z - 0.26, z - 0.03),
               M["vidro"])
    return P(pos, 0.6, z - 0.15)


# ----------------------------------------------------------------------------- escada de ferro externa

def _escada_ziguezague(a, P, nand, nivel, M):
    """Escada de ferro externa encostada na face (E): um voo por andar, cada um de volta para o lado
    de onde o anterior saiu, com patamar de chapa no andar e porta de ferro ao fundo do patamar.
    Devolve (retângulo de pontos (u, n) para a pegada, lista de (u, andar) dos patamares)."""
    de, ate = a.get("de", 0.4), a.get("ate", 5.4)
    larg = a.get("largura", 0.8)
    pat = a.get("patamar", 1.0)
    u_dir, u_esq = ate - pat, de + pat     # pés dos voos
    patamares = []
    estr, degr, grade = [], [], []

    def f_estrutura(bm):
        for k in range(nand - 1):
            za, zb = (0.0 if k == 0 else nivel(k)), nivel(k + 1)
            ua, ub = (u_esq, u_dir) if k % 2 == 0 else (u_dir, u_esq)
            for n in (0.05, larg - 0.05):                     # banzos
                _diagonal(bm, P(ua, n, za), P(ub, n, zb), 0.08)
            passos = max(6, int((zb - za) / 0.2))
            for j in range(0, passos + 1, 3):                 # montantes da guarda
                f = j / passos
                u, z = ua + (ub - ua) * f, za + (zb - za) * f
                _caixa_local(bm, P, u - 0.02, u + 0.02, larg - 0.04, larg, z, z + 0.9)
            _diagonal(bm, P(ua, larg - 0.02, za + 0.9), P(ub, larg - 0.02, zb + 0.9), 0.04)
        for k in range(1, nand):                              # patamares
            z = nivel(k)
            ua, ub = (u_dir, ate) if k % 2 == 1 else (de, u_esq)
            patamares.append(((ua + ub) / 2, k))
            _caixa_local(bm, P, ua, ub, 0.0, larg, z - 0.07, z)
            for u in (ua + 0.05, ub - 0.05):                  # pés até o chão
                _caixa_local(bm, P, u - 0.04, u + 0.04, larg - 0.1, larg - 0.02, 0.0, z - 0.07)
            _caixa_local(bm, P, ua, ub, larg - 0.04, larg, z + 0.86, z + 0.9)       # corrimão
            for u in (ua, ub):
                _caixa_local(bm, P, u - 0.02, u + 0.02, larg - 0.04, larg, z, z + 0.9)
            u_lado = ub if k % 2 == 1 else ua                 # guarda lateral do lado sem voo
            _caixa_local(bm, P, u_lado - 0.02, u_lado + 0.02, 0.0, larg, z + 0.86, z + 0.9)
    _objeto_de("escada_ferro", f_estrutura, M["ferro"])

    def f_degraus(bm):
        for k in range(nand - 1):
            za, zb = (0.0 if k == 0 else nivel(k)), nivel(k + 1)
            ua, ub = (u_esq, u_dir) if k % 2 == 0 else (u_dir, u_esq)
            passos = max(6, int((zb - za) / 0.2))
            for j in range(1, passos):
                f = j / passos
                u, z = ua + (ub - ua) * f, za + (zb - za) * f
                _caixa_local(bm, P, u - 0.1, u + 0.1, 0.06, larg - 0.06, z - 0.03, z)
    _objeto_de("escada_degraus", f_degraus, M["caixilho"])
    for u, k in patamares:    # a porta do patamar
        _porta({"pos": u, "largura": 0.9, "altura": 2.05}, P, M, z0=nivel(k), nome="porta_alta%d" % k, soleira=False)
    return [(de, 0.0), (ate, larg)], patamares


# ----------------------------------------------------------------------------- varal e cano

def _varal(a, P, nivel, M, rng):
    de, ate = a["de"], a["ate"]
    z = nivel(a.get("andar", 1)) + a.get("z", 2.3)
    n = 0.34
    queda = a.get("queda", 0.18)

    def f_ferro(bm):
        for u in (de, ate):    # mão-francesa
            _caixa_local(bm, P, u - 0.02, u + 0.02, 0.0, n + 0.02, z - 0.02, z + 0.02)
            _diagonal(bm, P(u, 0.0, z - 0.3), P(u, n, z - 0.02), 0.04)
        _diagonal(bm, P(de, n, z), P(ate, n, z - queda), 0.025)
    _objeto_de("varal_corda", f_ferro, M["ferro"])
    panos = {"linho": [], "pano": [], "pano2": []}
    u = de + rng.uniform(0.25, 0.45)
    while u < ate - 0.5:
        larg = rng.uniform(0.35, 0.65)
        alt = rng.uniform(0.45, 0.8)
        f = (u - de) / (ate - de)
        zt = z - queda * f
        panos[rng.choice(["linho", "linho", "pano", "pano2"])].append((u, u + larg, zt - alt, zt))
        u += larg + rng.uniform(0.15, 0.3)
    for nome, itens in panos.items():
        if itens:
            _objeto_de("varal_" + nome, lambda bm, itens=itens: [
                _caixa_local(bm, P, u0, u1, n - 0.02, n + 0.02, z0, z1) for u0, u1, z0, z1 in itens], M[nome])
    return [(de, 0.0), (ate, n + 0.03)]


def _cano(a, P, alto, nivel, nand, M):
    pos = a["pos"]

    def f_cano(bm):
        _caixa_local(bm, P, pos - 0.08, pos + 0.08, 0.0, 0.14, 0.0, alto - 0.2)
        for k in range(nand + 1):                                   # braçadeiras
            z = 0.7 if k == 0 else nivel(k) - 0.3
            if z < alto - 0.4:
                _caixa_local(bm, P, pos - 0.11, pos + 0.11, 0.0, 0.17, z, z + 0.1)
        _caixa_local(bm, P, pos - 0.11, pos + 0.11, 0.0, 0.17, alto - 0.3, alto - 0.2)   # cotovelo no alto
    _objeto_de("cano", f_cano, M["ferro"])

    def f_valvula(bm):
        _caixa_local(bm, P, pos - 0.05, pos + 0.05, 0.14, 0.2, 1.05, 1.17)                       # corpo
        _caixa_local(bm, P, pos - 0.1, pos + 0.1, 0.18, 0.2, 1.08, 1.14)                         # volante
    _objeto_de("cano_valvula", f_valvula, M["latao"])
    return [(pos - 0.11, 0.0), (pos + 0.11, 0.2)]


# ----------------------------------------------------------------------------- construção

def construir(p):
    """Monta o prédio e devolve os pontos em metros do jogo: {"luzN": [x, y, z], "fumacaN": …}."""
    if p.get("forma") == "escadaria":
        from caldris import escadaria_caldris
        return escadaria_caldris.construir(p)
    rng = random.Random(p.get("semente", 3))
    w, d = p["largura"], p["profundidade"]
    corpo = p.get("corpo", [w, d, 0.0, 0.0])
    cw, cd = corpo[0], corpo[1]
    cdx, cdy = (corpo[2] if len(corpo) > 2 else 0.0), (corpo[3] if len(corpo) > 3 else 0.0)
    bx0, bx1 = cdx - cw / 2, cdx + cw / 2
    by0, by1 = -cdy - cd / 2, -cdy + cd / 2
    _conferir("o corpo", (bx0, bx1, by0, by1), w, d)
    nand = int(p.get("andares", 3))
    plat = p.get("platibanda", 0.7)
    parede = p["altura"] - plat
    h = (parede - BASE) / nand
    fuligem = p.get("fuligem", 0.5)
    M = _materiais(p)
    S = _sistema("S", bx0, bx1, by0, by1)
    E = _sistema("E", bx0, bx1, by0, by1)
    P_de = {"S": S, "E": E}
    comp = {"S": bx1 - bx0, "E": by1 - by0}
    mundo = {}

    def nivel(k):
        return BASE + k * h

    # --- corpo: base de laje, paredes de tijolo, cintas por andar, cornija, platibanda
    _objeto_de("base", lambda bm: _bm_caixa(bm, bx0 - 0.03, bx1 + 0.03, by0 - 0.03, by1 + 0.03, 0.0, BASE), M["base"])
    _objeto_de("paredes", lambda bm: _bm_caixa(bm, bx0, bx1, by0, by1, BASE, parede), M["tijolo"])

    def f_cintas(bm):
        for face in ("S", "E"):
            P, c = P_de[face], comp[face]
            for k in range(1, nand):                      # cinta de tijolo claro entre os andares
                _caixa_local(bm, P, 0.0, c, -0.01, 0.08, nivel(k) - 0.1, nivel(k) + 0.1)
            _caixa_local(bm, P, 0.0, c, -0.01, 0.16, parede - 0.2, parede + 0.02)     # cornija
            _caixa_local(bm, P, 0.0, c, -0.01, 0.05, BASE, BASE + 0.12)               # friso do rodapé
    _objeto_de("cintas", f_cintas, M["cinta"])
    ext_cornija = _ext(S, [(0.0, 0.0), (comp["S"], 0.16)])
    _conferir("a cornija S", ext_cornija, w, d)
    _conferir("a cornija E", _ext(E, [(0.0, 0.0), (comp["E"], 0.16)]), w, d)

    def f_plat(bm):
        z1 = parede + plat
        _bm_caixa(bm, bx0, bx1, by0, by0 + PLAT_ESP, parede, z1)
        _bm_caixa(bm, bx0, bx1, by1 - PLAT_ESP, by1, parede, z1)
        _bm_caixa(bm, bx0, bx0 + PLAT_ESP, by0 + PLAT_ESP, by1 - PLAT_ESP, parede, z1)
        _bm_caixa(bm, bx1 - PLAT_ESP, bx1, by0 + PLAT_ESP, by1 - PLAT_ESP, parede, z1)
    _objeto_de("platibanda", f_plat, M["tijolo"])

    def f_capa(bm):
        z1 = parede + plat
        _bm_caixa(bm, bx0, bx1, by0, by0 + PLAT_ESP, z1, z1 + 0.06)
        _bm_caixa(bm, bx0, bx1, by1 - PLAT_ESP, by1, z1, z1 + 0.06)
        _bm_caixa(bm, bx0, bx0 + PLAT_ESP, by0 + PLAT_ESP, by1 - PLAT_ESP, z1, z1 + 0.06)
        _bm_caixa(bm, bx1 - PLAT_ESP, bx1, by0 + PLAT_ESP, by1 - PLAT_ESP, z1, z1 + 0.06)
    _objeto_de("platibanda_capa", f_capa, M["cinta"])
    # o tapete do telhado (quase plano, com uma queda mínima para o fundo da platibanda)
    _objeto_de("telhado", lambda bm: _bm_caixa(bm, bx0 + PLAT_ESP, bx1 - PLAT_ESP, by0 + PLAT_ESP, by1 - PLAT_ESP,
                                               parede, parede + 0.14), M["teto"])

    if p.get("frontao"):
        pecas_caldris.frontao(p["frontao"], S, M, parede + plat + 0.06)

    # --- fuligem: tijolos recozidos e escorridos sob a cornija
    _recozidos("recozidos", [(S, 0.0, comp["S"], 0.0, lambda u: parede), (E, 0.0, comp["E"], 0.0, lambda u: parede)],
               (16 + 36 * fuligem) * parede / 2.7, M, rng, fuligem)

    def f_escorrido(bm):
        for face in ("S", "E"):
            P, c = P_de[face], comp[face]
            for _ in range(int(2 + 6 * fuligem)):
                u = rng.uniform(0.3, c - 0.4)
                comprimento = rng.uniform(0.7, 2.6) * (0.5 + fuligem)
                _caixa_local(bm, P, u, u + rng.choice([0.08, 0.12, 0.2]), -0.01, 0.012, parede - 0.2 - comprimento, parede - 0.2)
    _objeto_de("escorridos", f_escorrido, M["recozido"])

    # --- porta e lampião
    porta = p.get("porta")
    if porta:
        _porta(porta, S, M)
    lamp = p.get("lampiao")
    k_luz = 0
    if lamp:
        v = _lampiao(lamp, S, M)
        mundo["luz%d" % k_luz] = [round(v.x, 3), round(-v.y, 3), round(v.z, 3)]
        k_luz += 1

    if p.get("vitrine"):
        v = pecas_caldris.vitrine(p["vitrine"], S, M)
        mundo["luz%d" % k_luz] = [round(v.x, 3), round(-v.y, 3), round(v.z, 3)]
        k_luz += 1
    if p.get("placa"):
        pecas_caldris.placa(p["placa"], S, M)
    if p.get("portao"):
        v = pecas_caldris.portao(p["portao"], S, M)
        mundo["luz%d" % k_luz] = [round(v.x, 3), round(-v.y, 3), round(v.z, 3)]
        k_luz += 1

    # --- escada externa, depois as janelas (que fogem dos patamares)
    patamares = []
    if p.get("escada_externa"):
        e = p.get("escada", {})
        pts, patamares = _escada_ziguezague(e, E, nand, nivel, M)
        _conferir("a escada externa", _ext(E, pts), w, d)

    jl, ja = p.get("janela", [0.7, 1.7])
    cand = []
    for face in ("S", "E"):
        for pos in p.get("janelas", {}).get(face, []):
            for k in range(nand):
                if face == "S" and k == 0 and porta and abs(pos - porta["pos"]) < porta.get("largura", 1.1) / 2 + 0.55:
                    continue
                if face == "S" and k == 0 and lamp and abs(pos - lamp["pos"]) < 0.5:
                    continue
                if face == "E" and any(kk == k and abs(pos - u) < 0.95 for u, kk in patamares):
                    continue
                vt, pg = p.get("vitrine"), p.get("portao")
                if face == "S" and k == 0 and vt and abs(pos - vt["pos"]) < vt["largura"] / 2 + 0.55:
                    continue
                if face == "S" and k == 0 and pg and abs(pos - pg["pos"]) < pg.get("largura", 3.2) / 2 + 0.55:
                    continue
                cand.append((face, pos, k))
    acesas = p.get("acesas", 4)
    if isinstance(acesas, int):
        altas = [c for c in cand if c[2] >= 1] or cand
        escolha = {tuple(c) for c in rng.sample(altas, min(acesas, len(altas)))}
    else:
        escolha = {(f, pos, k) for f, pos, k in acesas}
    lista = []
    for face, pos, k in cand:
        za = nivel(k) + 0.85
        acesa = (face, pos, k) in escolha
        lista.append((face, pos, za, acesa))
        if acesa:
            v = P_de[face](pos, 0.6, za + ja / 2)
            mundo["luz%d" % k_luz] = [round(v.x, 3), round(-v.y, 3), round(v.z, 3)]
            k_luz += 1
    _janelas(lista, P_de, M, jl, ja)

    # --- varal, cano
    if p.get("varal"):
        v = p["varal"]
        _conferir("o varal", _ext(P_de[v.get("face", "S")], _varal(v, P_de[v.get("face", "S")], nivel, M, rng)), w, d)
    if p.get("cano"):
        c = p["cano"]
        P = P_de[c.get("face", "S")]
        _conferir("o cano", _ext(P, _cano(c, P, parede, nivel, nand, M)), w, d)

    # --- no telhado: chaminé de tijolo e caixa d'água
    if p.get("chamine"):
        ch = p["chamine"]
        cx, cy = ch["x"], -ch["y"]
        topo = parede + ch.get("acima", 1.6)
        _objeto_de("chamine", lambda bm: (
            _bm_caixa(bm, cx - 0.3, cx + 0.3, cy - 0.3, cy + 0.3, parede, topo),
            _bm_caixa(bm, cx - 0.36, cx + 0.36, cy - 0.36, cy + 0.36, topo - 0.14, topo - 0.03)), M["tijolo"])
        _objeto_de("chamine_boca", lambda bm: _bm_caixa(bm, cx - 0.2, cx + 0.2, cy - 0.2, cy + 0.2, topo - 0.03, topo + 0.01),
                   M["recozido"])
        geo.vazio("ponto.fumaca0", local=(cx, cy, topo + 0.1))
        mundo["fumaca0"] = [round(cx, 3), round(-cy, 3), round(topo + 0.15, 3)]
    k_fum = 1 if p.get("chamine") else 0
    if p.get("chamine_alta"):
        mundo["fumaca%d" % k_fum] = pecas_caldris.chamine_alta(p["chamine_alta"], parede, M)
        k_fum += 1
    for pt in (pecas_caldris.respiros(p["respiros"], parede, M) if p.get("respiros") else []):
        mundo["fumaca%d" % k_fum] = pt
        k_fum += 1
    if p.get("caixa_dagua"):
        c = p["caixa_dagua"]
        cx, cy = c["x"], -c["y"]
        base = parede + 0.14

        def f_caixa(bm):
            for dx in (-0.45, 0.45):
                for dy in (-0.35, 0.35):
                    _bm_caixa(bm, cx + dx - 0.05, cx + dx + 0.05, cy + dy - 0.05, cy + dy + 0.05, base, base + 0.7)
            _bm_caixa(bm, cx - 0.6, cx + 0.6, cy - 0.48, cy + 0.48, base + 0.7, base + 1.7)
            _bm_caixa(bm, cx - 0.64, cx + 0.64, cy - 0.52, cy + 0.52, base + 1.7, base + 1.76)
        _objeto_de("caixa_dagua", f_caixa, M["ferro"])
    return mundo
