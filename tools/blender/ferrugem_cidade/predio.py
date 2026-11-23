"""Kit de construção de Brasa-Velha (R2-02): a cidade que cresceu dentro da casca da fundição.

Mesmas convenções da `casa` (construcoes/casa.py, que este módulo só importa, nunca muda): a
pegada fica centrada na origem, x para leste, y do jogo para o sul; no Blender, Y = -y. Faces
visíveis: sul (-Y, na luz) e leste (+X, na sombra). A pegada é a colisão do mapa: o corpo, o
pedaço de fundição e os acréscimos ficam dentro dela (só o beiral passa da borda), e o
construtor confere isso (`_conferir_pegada`).

Campos da ficha (além de largura, profundidade, quadro, âncora, aberturas e variantes):
  corpo       [w, d, dx, dy] em metros do jogo: a caixa de tijolo dentro da pegada
  parede      altura da parede no lado baixo do telhado (m)
  telhado     quanto o telhado sobe do lado baixo ao alto (m)
  cobertura   chapa | lousa
  aguas       1 | 2
  alto        N | S | E | W: o lado alto do telhado de uma água (encostado na fundição)
  cumeeira    x | y: a direção da cumeeira no de duas águas
  beiral      quanto o telhado passa da parede (m); `beiral_alto` no lado alto (0 = encostado)
  remendos    0..1: placas de chapa remendada por cima do telhado e chapas pregadas na parede
  fuligem     0..1: tijolo recozido e fuligem (mais perto do alto das paredes e da chaminé)
  ferrugem    0..1: fração das placas de chapa enferrujadas (padrão 0,67: 2/3 ferrugem, 1/3 crua)
  chamine     {x, y, acima} em metros do jogo (chaminé curta de tijolo); `chamines` = lista
  aberturas   {face: S|E, pos, porta, largura, altura, peitoril, z}: janela de arco baixo (vidro
              aceso, arco de tijolo, peitoril) ou porta de tábua com ferragem e verga de ferro;
              `z` sobe a abertura (porta de cima, servida pela escada)
  fundicao    pedaço de parede velha da fundição em que a casa encosta (lista ou um só):
                {tipo: empena_quebrada, face: N|W, altura, base, quebra}: empena alta de tijolo
                    com o topo quebrado (um lado caído em degraus)
                {tipo: arco, face: N|W, altura, arcos, vao, arranque}: parede alta com arcos
                    vazados acima do telhado e o topo quebrado
                {tipo: contraforte, face: S|E, em: [pos...], altura, prof}: pilares de tijolo
                    escalonados da fundição, saindo da face, mais altos que o beiral
  acrescimos  peças fora da caixa (lista):
                {tipo: puxado, face: E|W, de, larg, prof, altura}: anexo de chapa de uma água
                {tipo: escada, face: S, de, ate, topo}: escada de ferro externa até a porta de cima
                {tipo: alpendre, face: S|E, de, ate, prof, altura}: cobertura de chapa em esteios de trilho
                {tipo: bacia, face: S|E, pos, altura}: a bacia de cobre na mão-francesa (placa do prático)
                {tipo: sacada, face: S, de, ate, prof, altura, vao}: sacada de tábua do segundo piso
                    (mãos-francesas na parede, sem esteio até o chão; guarda-corpo com `vao` livre)
                {tipo: cadinho, pos, altura}: placa da hospedaria, um cadinho na mão-francesa
                {tipo: lanterna, pos, altura}: lanterna de ferro com vidro aceso (vira luz do mundo)
                {tipo: sacos, de, ate, prof}: pilha de sacos de sal
                {tipo: painel, de, ate, z0, z1}: painel de tecido azul dos Cantões sobre a porta
                {tipo: bandeira, pos, altura, larg, comp}: pendão azul numa barra de ferro
  galpao      (R2-02b) troca o corpo de tijolo por um galpão aberto: a fundição velha ao norte e a
              oeste, esteios de trilho ao sul e a leste, telhado de chapa de uma água e o forno com
              a boca acesa virada para o sul. Ver `_galpao`.
  portao      (R5-02) troca o corpo por um portão de paliçada: dois pilares de tijolo, travessa de trilho,
              folha de chapa aberta, lampião no pilar. Sem corpo nem porta (`sem_porta: true`). Ver `_portao`.
  acrescimos (R5-02, além dos de cima):
                {tipo: balcao, de, ate, prof, altura, telheiro}: balcão de cobrança na face S, tampo de pedra,
                    cofre de ferro, telheiro de chapa em dois postes de trilho
                {tipo: tabua_contas, de, ate, z0, z1}: tábua de contas na parede (riscos de linho)
                {tipo: sino, pos, altura}: sino de ferro num braço na empena sul
  folhas      numa porta (aberturas): 2 = porta larga de armazém, duas folhas com ferragem em X
"""
import math
import random

import bmesh
from mathutils import Vector

from construcoes.casa import Telhado, _bm_caixa, _diagonal, _empenas, _objeto_de, _telhado
from nucleo import geo, materiais

PERIODO_ONDA = 0.22     # m entre cristas da chapa ondulada (~10 px de arte)
AMPL_ONDA = 0.06
CURSO = 0.075           # altura de uma fiada de tijolo (m), para o topo quebrado das ruínas


# ----------------------------------------------------------------------------- materiais

def _materiais(p):
    m = {}
    m["tijolo"] = materiais.material("tijolo", "tijolo", k=0.75, textura="tijolo.png", escala=0.38, oa=0.85,
                                     linhas=False, escala2=0.07, peso2=0.25)
    m["ruina"] = materiais.material("tijolo_ruina", "tijolo", k=0.8, textura="tijolo.png", escala=0.36, oa=0.9,
                                    linhas=False, tons=[0, 3], escala2=0.06, peso2=0.3)
    m["arco"] = materiais.material("tijolo_arco", "pele_escura", k=0.3, oa=0.7, tons=[0, 3], linhas=False)
    m["recozido"] = materiais.material("tijolo_recozido", "pele_escura", k=0.2, oa=0.6, tons=[0, 2], linhas=False,
                                       grupo="tijolo")
    m["base"] = materiais.material("base_escura", "pedra", k=0.6, textura="pedra.png", escala=0.6, oa=0.9,
                                   tons=[0, 3])
    m["ferro"] = materiais.material("ferro", "ferro", k=0.1, oa=0.6)
    m["trilho"] = materiais.material("trilho", "ferrugem", k=0.15, oa=0.6, tons=[0, 2])
    m["tabua"] = materiais.material("tabua", "madeira", k=0.5, textura="casca.png", escala=0.8, oa=0.8)
    m["caixilho"] = materiais.material("caixilho", "madeira_escura", k=0.2, oa=0.6)
    m["peitoril"] = materiais.material("peitoril", "pedra", k=0.4, oa=0.7, tons=[1, 4])
    m["vidro"] = materiais.material("vidro", "vidro", k=0.1, emissivo=True, contorno=False, linhas=False,
                                    rampa_brilho="fogo")
    m["cobre"] = materiais.material("cobre", "pele_media", k=0.2, oa=0.5, tons=[1, 4])
    # chapa ondulada: placas enferrujadas (duas idades) e cruas; o mesmo grupo para o contorno
    # ferrugem nos tons de baixo (a viva, C47A48, fica de fora: o telhado não acende) e a velha
    # em marrom de ferro podre; a crua só chega ao 9A9E9E na crista da onda (k baixo: a forma manda)
    m["ferr"] = materiais.material("chapa_ferrugem", "ferrugem", k=0.45, textura="chapa.png", escala=0.22, oa=0.9,
                                   tons=[0, 2], grupo="chapa", escala2=0.05, peso2=0.35)
    m["ferr2"] = materiais.material("chapa_ferrugem_velha", "pele_escura", k=0.45, textura="chapa.png", escala=0.19,
                                    oa=0.9, tons=[0, 3], grupo="chapa", escala2=0.045, peso2=0.35)
    m["crua"] = materiais.material("chapa_crua", "chapa", k=0.3, textura="chapa.png", escala=0.24, oa=0.9,
                                   tons=[0, 4], grupo="chapa", escala2=0.05, peso2=0.35)
    if p.get("cobertura", "chapa") == "lousa":
        m["lousa"] = materiais.material("lousa", "lousa", k=1.0, textura="lousa.png", escala=0.75, oa=1.0,
                                        linhas=False)
    return m


def _sorteio_chapa(M, rng, ferrugem, n):
    """n materiais de placa: round(n·(1 − ferrugem)) cruas, o resto enferrujado (duas idades)."""
    cruas = int(round(n * (1.0 - ferrugem)))
    lista = [M["crua"]] * cruas + [M["ferr"] if i % 2 == 0 else M["ferr2"] for i in range(n - cruas)]
    rng.shuffle(lista)
    return lista


def _chapa_material(M, rng, ferrugem):
    r = rng.random()
    if r < ferrugem * 0.6:
        return M["ferr"]
    if r < ferrugem:
        return M["ferr2"]
    return M["crua"]


# ----------------------------------------------------------------------------- utilidades

def _objeto_solto(nome, construir, material, rng, giro=0.0):
    """Objeto cuja textura (coordenadas do objeto) sai deslocada, girada e em outra escala:
    quebra a repetição da textura de placa em placa sem mexer na forma."""
    bm = bmesh.new()
    construir(bm)
    if not bm.verts:
        bm.free()
        return None
    c = Vector((0.0, 0.0, 0.0))
    for v in bm.verts:
        c += v.co
    c /= len(bm.verts)
    c += Vector((rng.uniform(-1.5, 1.5), rng.uniform(-1.5, 1.5), 0.0))
    a = giro + (math.pi if rng.random() < 0.5 else 0.0)
    s = rng.uniform(0.8, 1.25)
    ca, sa = math.cos(-a), math.sin(-a)
    for v in bm.verts:
        d = v.co - c
        v.co = Vector(((d.x * ca - d.y * sa) / s, (d.x * sa + d.y * ca) / s, d.z / s))
    ob = geo.objeto(nome, bm, material)
    ob.location = c
    ob.rotation_euler = (0.0, 0.0, a)
    ob.scale = (s, s, s)
    return ob


def _sistema(face, x0, x1, y0, y1):
    """Sistema local de uma face da caixa (no Blender): u ao longo dela, n para fora, z para cima.
    S: u para leste a partir do canto oeste; E: u para o norte a partir do canto sul."""
    if face == "S":
        return lambda u, n, z: Vector((x0 + u, y0 - n, z))
    if face == "E":
        return lambda u, n, z: Vector((x1 + n, y0 + u, z))
    if face == "N":
        return lambda u, n, z: Vector((x0 + u, y1 + n, z))
    return lambda u, n, z: Vector((x0 - n, y0 + u, z))   # W


def _caixa_local(bm, P, u0, u1, n0, n1, za, zb):
    res = bmesh.ops.create_cube(bm, size=1.0)
    for v in res["verts"]:
        u = u0 + (v.co.x + 0.5) * (u1 - u0)
        n = n0 + (v.co.y + 0.5) * (n1 - n0)
        z = za + (v.co.z + 0.5) * (zb - za)
        v.co = P(u, n, z)


def _poligono_local(bm, P, pts, n):
    """Polígono plano no plano da face, afastado `n` da parede (pts em (u, z))."""
    vs = [bm.verts.new(P(u, n, z)) for u, z in pts]
    bm.faces.new(vs)


def _arco_pts(u0, u1, z, flecha, passos=8):
    """Pontos de um arco abatido de u0 a u1 com o arranque em z."""
    pts = []
    for k in range(passos + 1):
        f = k / passos
        pts.append((u0 + (u1 - u0) * f, z + flecha * math.sin(math.pi * f)))
    return pts


# ----------------------------------------------------------------------------- chapa ondulada

def _placa(bm, s0, s1, u0, u1, para_xyz, lift, onda_fase):
    """Placa de chapa ondulada: as ondas correm ao longo do caimento (s); grade em (s, u) com
    espessura e borda. `para_xyz(s, u, dz)` leva ao mundo do Blender sobre o telhado."""
    nu = max(2, int(round((u1 - u0) / (PERIODO_ONDA / 4))))
    ns = max(2, int(round((s1 - s0) / 0.25)))
    cima, baixo = [], []
    for j in range(ns + 1):
        s = s0 + (s1 - s0) * j / ns
        lc, lb = [], []
        for i in range(nu + 1):
            u = u0 + (u1 - u0) * i / nu
            onda = AMPL_ONDA * (0.5 - 0.5 * math.cos(2 * math.pi * (u - onda_fase) / PERIODO_ONDA))
            lc.append(bm.verts.new(para_xyz(s, u, lift + onda + 0.012)))
            lb.append(bm.verts.new(para_xyz(s, u, lift + onda)))
        cima.append(lc)
        baixo.append(lb)
    for j in range(ns):
        for i in range(nu):
            bm.faces.new([cima[j][i], cima[j][i + 1], cima[j + 1][i + 1], cima[j + 1][i]])
    for i in range(nu):
        bm.faces.new([baixo[0][i], baixo[0][i + 1], cima[0][i + 1], cima[0][i]])
        bm.faces.new([cima[ns][i], cima[ns][i + 1], baixo[ns][i + 1], baixo[ns][i]])
    for j in range(ns):
        bm.faces.new([cima[j][0], cima[j + 1][0], baixo[j + 1][0], baixo[j][0]])
        bm.faces.new([baixo[j][nu], baixo[j + 1][nu], cima[j + 1][nu], cima[j][nu]])
    bmesh.ops.recalc_face_normals(bm, faces=bm.faces)


def _telhado_chapa(nome, t, beiral, beiral_alto, M, rng, ferrugem, remendos, base_lift=0.0):
    """Telhado de chapa de uma água em placas sobrepostas (a de cima cobre a de baixo), cada placa
    com o material sorteado (2/3 ferrugem) e a textura deslocada; remendos por cima."""
    lado = t.lado
    # s: do beiral baixo para o alto; u: atravessado
    if lado in ("N", "S"):
        ua, ub = t.x0 - beiral, t.x1 + beiral
        if lado == "N":
            ylo, yhi = t.y0 - beiral, t.y1 + beiral_alto
            to_xy = lambda s, u: (u, ylo + s)
        else:
            ylo, yhi = t.y1 + beiral, t.y0 - beiral_alto
            to_xy = lambda s, u: (u, ylo - s)
        comp = abs(yhi - ylo)
        giro = 0.0
    else:
        ua, ub = t.y0 - beiral, t.y1 + beiral
        if lado == "E":
            xlo, xhi = t.x0 - beiral, t.x1 + beiral_alto
            to_xy = lambda s, u: (xlo + s, u)
        else:
            xlo, xhi = t.x1 + beiral, t.x0 - beiral_alto
            to_xy = lambda s, u: (xlo - s, u)
        comp = abs(xhi - xlo)
        giro = math.pi / 2

    def para_xyz(s, u, dz):
        x, y = to_xy(s, u)
        return Vector((x, y, t.z(x, y) + dz + base_lift))

    linhas = max(1, int(round(comp / 1.9)))
    larg = ub - ua
    placas = []
    for r in range(linhas):
        s0 = comp * r / linhas - (0.12 if r else 0.0)
        s1 = comp * (r + 1) / linhas
        u = ua
        while u < ub - 0.05:
            w = rng.uniform(0.85, 1.25)
            u1 = min(ub, u + w)
            if ub - u1 < 0.4:
                u1 = ub
            lift = 0.02 * (linhas - r) + 0.008 * (len(placas) % 2) + rng.uniform(0.0, 0.004)
            placas.append((s0, s1, max(ua, u - 0.05), u1, lift))
            u = u1
    # a proporção é a da ficha (2/3 ferrugem), sorteada só na ordem: área crua perto de 1/3
    mats = _sorteio_chapa(M, rng, ferrugem, len(placas))
    for k, (s0, s1, ua_, u1, lift) in enumerate(placas):
        _objeto_solto("%s_placa%d" % (nome, k),
                      lambda bm, s0=s0, s1=s1, ua_=ua_, u1=u1, lift=lift:
                      _placa(bm, s0, s1, ua_, u1, para_xyz, lift, 0.0), mats[k], rng, giro)
    # remendos: placas menores pregadas por cima (de outra cor que a de baixo, quase sempre)
    n_rem = int(round(remendos * larg * comp / 4.0))
    for i in range(n_rem):
        s0 = rng.uniform(0.2, comp - 1.2)
        s1 = s0 + rng.uniform(0.6, 1.1)
        u0 = rng.uniform(ua + 0.2, ub - 1.0)
        u1 = u0 + rng.uniform(0.5, 0.9)
        mat = M["crua"] if rng.random() < 0.3 else M["ferr2"] if rng.random() < 0.5 else M["ferr"]
        _objeto_solto("%s_remendo%d" % (nome, i),
                      lambda bm, s0=s0, s1=s1, u0=u0, u1=u1: _placa(bm, s0, s1, u0, u1, para_xyz,
                                                                   0.02 * linhas + 0.05, 0.0),
                      mat, rng, giro)


def _parede_chapa(nome, P, u0, u1, z0, z1, M, rng, topo=None, material=None):
    """Parede de chapa ondulada em pé (ondas na vertical), numa face do sistema P. `topo(u)` dá a
    altura do alto quando a parede acompanha um telhado inclinado."""
    def construir(bm):
        nu = max(2, int(round((u1 - u0) / (PERIODO_ONDA / 4))))
        cima, baixo = [], []
        for i in range(nu + 1):
            u = u0 + (u1 - u0) * i / nu
            onda = AMPL_ONDA * (0.5 - 0.5 * math.cos(2 * math.pi * u / PERIODO_ONDA))
            zt = topo(u) if topo else z1
            cima.append((bm.verts.new(P(u, onda + 0.012, zt)), bm.verts.new(P(u, onda + 0.012, z0))))
            baixo.append((bm.verts.new(P(u, onda, zt)), bm.verts.new(P(u, onda, z0))))
        for i in range(nu):
            a, b = cima[i], cima[i + 1]
            bm.faces.new([a[1], b[1], b[0], a[0]])
            a2, b2 = baixo[i], baixo[i + 1]
            bm.faces.new([a2[0], b2[0], b2[1], a2[1]])
        bmesh.ops.recalc_face_normals(bm, faces=bm.faces)
    _objeto_solto(nome, construir, material or _chapa_material(M, rng, 0.75), rng, giro=0.0)


# ----------------------------------------------------------------------------- tijolo

def _recozidos(nome, faces, n, M, rng, fuligem):
    """Tijolos recozidos quase pretos e fuligem: tijolos soltos um pouco salientes, mais para o
    alto das paredes quanto mais fuligem. faces: lista de (P, u0, u1, z0, ztopo(u))."""
    def construir(bm):
        for P, u0, u1, z0, ztopo in faces:
            area = (u1 - u0)
            for _ in range(int(n * area / 4.0)):
                u = rng.uniform(u0 + 0.1, u1 - 0.35)
                zt = ztopo(u)
                f = rng.random() ** (1.0 / (1.0 + 2.5 * fuligem))   # fuligem puxa para cima
                z = z0 + 0.1 + (zt - z0 - 0.25) * f
                z = round(z / CURSO) * CURSO
                comp = 0.24 if rng.random() < 0.7 else 0.12
                _caixa_local(bm, P, u, u + comp, -0.01, 0.014, z, z + CURSO * 0.85)
    _objeto_de(nome, construir, M["recozido"])


def _faces_visiveis(bx0, bx1, by0, by1, t):
    S = _sistema("S", bx0, bx1, by0, by1)
    E = _sistema("E", bx0, bx1, by0, by1)
    return [(S, 0.0, bx1 - bx0, 0.0, lambda u: t.z(bx0 + u, by0)),
            (E, 0.0, by1 - by0, 0.0, lambda u: t.z(bx1, by0 + u))]


# ----------------------------------------------------------------------------- aberturas

def _abertura(a, bx0, bx1, by0, by1, M, idx):
    face, pos = a["face"], a["pos"]
    porta = a.get("porta", False)
    larg = a.get("largura", 1.0 if porta else 0.68)
    alt = a.get("altura", 1.9 if porta else 0.78)
    z0 = a.get("z", 0.0) if porta else a.get("peitoril", 1.15) + a.get("z", 0.0)
    P = _sistema(face, bx0, bx1, by0, by1)
    hl = larg / 2
    flecha = 0.11 if not porta else 0.14

    def anel(bm):   # arco abatido de tijolo (aduelas) e as ombreiras de tijolo escuro
        pts = _arco_pts(pos - hl - 0.03, pos + hl + 0.03, z0 + alt, flecha, passos=max(5, int(larg / 0.13)))
        for (ua, za), (ub, zb) in zip(pts, pts[1:]):
            um, zm = (ua + ub) / 2, (za + zb) / 2
            _caixa_local(bm, P, um - 0.06, um + 0.06, -0.01, 0.035, zm - 0.02, zm + 0.17)
        for s in (-1, 1):
            uo = pos + s * (hl + 0.05)
            _caixa_local(bm, P, uo - 0.06, uo + 0.06, -0.01, 0.02, z0 if porta else z0 - 0.02, z0 + alt)
    _objeto_de("arco_%d" % idx, anel, M["arco"])

    if porta:
        def folha(bm):
            pts = [(pos - hl, z0), (pos + hl, z0)] + list(reversed(_arco_pts(pos - hl, pos + hl, z0 + alt, flecha * 0.9)))
            _poligono_local(bm, P, pts, 0.006)
        _objeto_de("porta_%d" % idx, folha, M["tabua"])

        def ferragem(bm):
            for z in (0.35, alt - 0.45):
                _caixa_local(bm, P, pos - hl + 0.04, pos + hl - 0.12, 0.006, 0.03, z0 + z, z0 + z + 0.07)
            _caixa_local(bm, P, pos + hl - 0.2, pos + hl - 0.14, 0.006, 0.05, z0 + alt * 0.5, z0 + alt * 0.5 + 0.06)
            _caixa_local(bm, P, pos - hl - 0.1, pos + hl + 0.1, -0.01, 0.045, z0 + alt - 0.02, z0 + alt + 0.04)
        _objeto_de("ferragem_%d" % idx, ferragem, M["ferro"])
        if a.get("folhas", 1) == 2:   # porta larga de armazém: junta no meio e contraventos em X
            def folhas(bm):
                _caixa_local(bm, P, pos - 0.03, pos + 0.03, 0.006, 0.05, z0, z0 + alt + 0.05)
                for s in (-1, 1):
                    uc = pos + s * hl / 2
                    _diagonal(bm, P(uc - hl / 2 + 0.06, 0.03, z0 + 0.25), P(uc + hl / 2 - 0.06, 0.03, z0 + alt - 0.3), 0.07)
                    _diagonal(bm, P(uc - hl / 2 + 0.06, 0.03, z0 + alt - 0.3), P(uc + hl / 2 - 0.06, 0.03, z0 + 0.25), 0.07)
                for z in (0.25, alt * 0.5, alt - 0.3):
                    _caixa_local(bm, P, pos - hl + 0.03, pos + hl - 0.03, 0.006, 0.035, z0 + z, z0 + z + 0.09)
            _objeto_de("folhas_%d" % idx, folhas, M["ferro"])
        if z0 < 0.1:   # soleira de pedra escura na frente
            _objeto_de("soleira_%d" % idx, lambda bm: _caixa_local(bm, P, pos - hl - 0.15, pos + hl + 0.15, -0.01, 0.38,
                                                                   0.0, 0.09), M["base"])
        return None

    def vidro(bm):
        pts = [(pos - hl, z0), (pos + hl, z0)] + list(reversed(_arco_pts(pos - hl, pos + hl, z0 + alt, flecha)))
        _poligono_local(bm, P, pts, 0.008)
    _objeto_de("vidro_%d" % idx, vidro, M["vidro"])

    def caixilho(bm):
        _caixa_local(bm, P, pos - 0.025, pos + 0.025, 0.008, 0.035, z0, z0 + alt + flecha)
        _caixa_local(bm, P, pos - hl, pos + hl, 0.008, 0.035, z0 + alt * 0.5 - 0.025, z0 + alt * 0.5 + 0.025)
    _objeto_de("caixilho_%d" % idx, caixilho, M["caixilho"])
    _objeto_de("peitoril_%d" % idx, lambda bm: _caixa_local(bm, P, pos - hl - 0.12, pos + hl + 0.12, -0.01, 0.09,
                                                            z0 - 0.08, z0), M["peitoril"])
    v = P(pos, 0.6, z0 + alt / 2)
    return v


# ----------------------------------------------------------------------------- fundição

def _faixa_fundicao(f, w, d):
    """Retângulo (Blender) da parede velha encostada na borda `face` da pegada e o sistema P cuja
    face visível (para dentro da pegada) olha a câmera."""
    esp = f.get("espessura", 0.5)
    face = f.get("face", "N")
    de, ate = f.get("de", 0.0), f.get("ate", w if face in ("N", "S") else d)
    if face == "N":   # a parede corre em x; a face sul dela (dentro da pegada) é a visível
        x0, x1, y0, y1 = -w / 2 + de, -w / 2 + ate, d / 2 - esp, d / 2
        P = lambda u, n, z: Vector((x0 + u, y0 - n, z))
    else:            # W: corre em y (do sul para o norte); a face leste é a visível
        x0, x1, y0, y1 = -w / 2, -w / 2 + esp, -d / 2 + de, -d / 2 + ate
        P = lambda u, n, z: Vector((x1 + n, y0 + u, z))
    return x0, x1, y0, y1, P, (ate - de), esp


def _fundicao(f, w, d, M, rng, idx):
    tipo = f["tipo"]
    if tipo == "contraforte":
        return None
    x0, x1, y0, y1, P, comp, esp = _faixa_fundicao(f, w, d)
    alt = f.get("altura", 7.0)
    base = f.get("base", alt - 2.4)
    quebra = f.get("quebra", 0.45)
    lado_caido = f.get("caido", 1)          # 1: o lado do fim (u alto) caiu; -1: o do começo
    col = 0.24
    n = max(2, int(math.ceil(comp / col)))

    # perfil do topo: empena (sobe até o meio) ou reta; um lado quebrado em degraus
    def perfil(u):
        if tipo == "empena_quebrada":
            h = base + (alt - base) * max(0.0, 1.0 - abs(u - comp / 2) / (comp / 2))
        else:
            h = alt
        g = u / comp if lado_caido > 0 else 1.0 - u / comp
        if g > 1.0 - quebra:   # a parte que caiu: desce em degraus irregulares
            q = (g - (1.0 - quebra)) / quebra
            h -= (h - f.get("resto", base * 0.55)) * min(1.0, q * 1.3)
        return h

    arcos = []
    if tipo == "arco":
        na = f.get("arcos", 2)
        vao = f.get("vao", 0.95)
        arr = f.get("arranque", alt - 1.5)
        peit = f.get("peitoril", arr - 1.0)
        for i in range(na):
            c = comp * (i + 0.5) / na * f.get("espaco", 0.8) + comp * (1 - f.get("espaco", 0.8)) * (0.5 if lado_caido > 0 else 0.5)
            arcos.append((c - vao / 2, c + vao / 2, peit, arr, vao / 2))

    pedacos = []   # (u0, u1, za, zb) em coordenadas da face

    def coluna(u0, u1, ztopo):
        vazios = []
        for a0, a1, pz, az, r in arcos:
            um = (u0 + u1) / 2
            if a0 < um < a1:
                dx = um - (a0 + a1) / 2
                vazios.append((pz, az + math.sqrt(max(0.0, r * r - dx * dx)) * 0.9))
        z = 0.0
        for va, vb in sorted(vazios):
            if va > z:
                pedacos.append((u0, u1, z, min(va, ztopo)))
            z = max(z, vb)
        if ztopo > z + 0.05:
            pedacos.append((u0, u1, z, ztopo))

    for i in range(n):
        u0, u1 = comp * i / n, comp * (i + 1) / n
        h = perfil((u0 + u1) / 2)
        h += rng.choice((-1, 0, 0, 1)) * CURSO * (2 if rng.random() < 0.3 else 1)
        h = round(h / CURSO) * CURSO
        coluna(u0, u1, h)

    def parede(bm):
        for u0, u1, za, zb in pedacos:
            _caixa_local(bm, P, u0, u1, 0.0, esp, za, zb)
    _objeto_de("fundicao%d" % idx, parede, M["ruina"])

    # aduelas salientes nos arcos e um friso de tijolo escuro (o que sobrou da cornija)
    def detalhes(bm):
        for a0, a1, pz, az, r in arcos:
            pts = _arco_pts(a0 - 0.05, a1 + 0.05, az, r * 0.9 + 0.05, passos=9)
            for (ua, za), (ub, zb) in zip(pts, pts[1:]):
                um, zm = (ua + ub) / 2, (za + zb) / 2
                _caixa_local(bm, P, um - 0.07, um + 0.07, -0.04, 0.02, zm - 0.02, zm + 0.2)
            _caixa_local(bm, P, a0 - 0.1, a1 + 0.1, -0.06, 0.02, pz - 0.1, pz)
        zf = f.get("friso", base - 0.6 if tipo == "empena_quebrada" else alt - 2.2)
        for i in range(n):
            u0, u1 = comp * i / n, comp * (i + 1) / n
            if perfil((u0 + u1) / 2) > zf + 0.3:
                _caixa_local(bm, P, u0, u1, -0.05, 0.02, zf, zf + CURSO * 1.6)
    _objeto_de("fundicao%d_aduelas" % idx, detalhes, M["arco"])

    # tijolos recozidos na face da ruína e entulho no pé
    _recozidos("fundicao%d_recozidos" % idx, [(P, 0.0, comp - 0.1, 0.0, perfil)], 30 + 40 * f.get("fuligem", 0.6),
               M, rng, f.get("fuligem", 0.6))

    def entulho(bm):
        for _ in range(int(comp * 3)):
            u = rng.uniform(0.1, comp - 0.3)
            g = u / comp if lado_caido > 0 else 1.0 - u / comp
            if g < 1.0 - quebra * 1.1 and rng.random() < 0.7:
                continue
            nn = rng.uniform(0.0, 0.35)
            hgt = rng.choice((1, 1, 2)) * CURSO
            _caixa_local(bm, P, u, u + rng.choice((0.12, 0.24)), nn, nn + 0.12, 0.0, hgt)
    _objeto_de("fundicao%d_entulho" % idx, entulho, M["ruina"])
    return (x0, x1, y0, y1)


def _contrafortes(f, bx0, bx1, by0, by1, M, rng, parede):
    """Pilares escalonados da fundição velha saindo da face S ou E do corpo, mais altos que o beiral."""
    face = f.get("face", "S")
    P = _sistema(face, bx0, bx1, by0, by1)
    alt = f.get("altura", parede + 1.6)
    prof = f.get("prof", 0.75)
    larg = f.get("largura", 0.55)
    caixas = []
    for i, pos in enumerate(f.get("em", [0.0])):
        h = alt + rng.uniform(-0.25, 0.15)
        degraus = [(prof, h * 0.45), (prof * 0.62, h * 0.78), (prof * 0.36, h)]
        z = 0.0
        for k, (pr, zt) in enumerate(degraus):
            # o último degrau do pilar do meio quebrou (topo serrilhado, sem a capa inclinada)
            caixas.append((pos, pos + larg, pr, z, zt, k == 2 and i % 2 == 1))
            z = zt + pr * 0.45

    def cunha(bm, u0, u1, pr, za, zb):
        """Degrau do contraforte: caixa até zb e capa inclinada caindo para fora (talude)."""
        topo_parede = zb + pr * 0.45
        vs = []
        for u in (u0, u1):
            vs.append([bm.verts.new(P(u, -0.01, za)), bm.verts.new(P(u, pr, za)),
                       bm.verts.new(P(u, pr, zb)), bm.verts.new(P(u, -0.01, topo_parede))])
        a, b = vs
        for i in range(4):
            j = (i + 1) % 4
            bm.faces.new([a[i], a[j], b[j], b[i]])
        bm.faces.new(list(reversed(a)))
        bm.faces.new(b)

    def pilares(bm):
        for u0, u1, pr, za, zb, quebrado in caixas:
            if quebrado:
                m = (u0 + u1) / 2
                for k in range(4):
                    ua, ub = u0 + (u1 - u0) * k / 4, u0 + (u1 - u0) * (k + 1) / 4
                    zt = zb + (0.35 - 0.12 * k) - (CURSO if k % 2 else 0)
                    _caixa_local(bm, P, ua, ub, -0.01, pr, za, zt)
            else:
                cunha(bm, u0, u1, pr, za, zb)
        bmesh.ops.recalc_face_normals(bm, faces=bm.faces)
    _objeto_de("contrafortes", pilares, M["ruina"])

    def capas(bm):   # a fiada de tijolo escuro em cutelo na quina de cada talude
        for u0, u1, pr, za, zb, quebrado in caixas:
            if not quebrado:
                _caixa_local(bm, P, u0 - 0.02, u1 + 0.02, pr - 0.08, pr + 0.03, zb - 0.07, zb + 0.01)
    _objeto_de("contrafortes_capas", capas, M["arco"])
    faces = []
    for i, pos in enumerate(f.get("em", [0.0])):
        Pf = (lambda pos: (lambda u, n, z: P(pos + u, prof + n, z)))(pos)
        faces.append((Pf, 0.0, larg, 0.0, lambda u, h=alt: h * 0.4))
    _recozidos("contrafortes_recozidos", faces, 40, M, rng, 0.6)
    # extensão na pegada (Blender)
    xs, ys = [], []
    for pos in f.get("em", [0.0]):
        for u in (pos, pos + larg):
            for n in (0.0, prof):
                v = P(u, n, 0.0)
                xs.append(v.x)
                ys.append(v.y)
    return (min(xs), max(xs), min(ys), max(ys))


# ----------------------------------------------------------------------------- acréscimos

def _puxado(a, bx0, bx1, by0, by1, M, rng, ferrugem, remendos):
    """Anexo de chapa de uma água encostado na face E ou W do corpo: paredes de chapa em pé, base de
    tijolo, telhado de chapa caindo para fora."""
    face = a.get("face", "E")
    prof, h = a.get("prof", 1.1), a.get("altura", 2.4)
    larg = a.get("larg", (by1 - by0) * 0.55)
    y0 = by0 + a.get("de", (by1 - by0 - larg) / 2)
    y1 = y0 + larg
    x0, x1 = (bx1, bx1 + prof) if face == "E" else (bx0 - prof, bx0)
    lado = "W" if face == "E" else "E"
    queda = a.get("queda", 0.55)
    t = Telhado("meia_agua", None, x0, x1, y0, y1, h - queda, queda, lado)
    _objeto_de("puxado_base", lambda bm: _bm_caixa(bm, x0, x1, y0, y1, 0.0, 0.3), M["base"])
    _objeto_de("puxado_miolo", lambda bm: _bm_caixa(bm, x0 + 0.03, x1 - 0.03, y0 + 0.03, y1 - 0.03, 0.3, h - queda),
               M["caixilho"])
    _objeto_de("puxado_empenas", lambda bm: _empenas(bm, t, x0 + 0.03, x1 - 0.03, y0 + 0.03, y1 - 0.03, h - queda),
               M["caixilho"])
    # chapa em pé nas faces visíveis (sul e a de fora)
    PS = _sistema("S", x0, x1, y0, y1)
    _parede_chapa("puxado_chapa_s", PS, 0.0, x1 - x0, 0.25, h, M, rng, topo=lambda u: t.z(x0 + u, y0) - 0.02)
    if face == "E":
        PE = _sistema("E", x0, x1, y0, y1)
        _parede_chapa("puxado_chapa_e", PE, 0.0, y1 - y0, 0.25, h - queda, M, rng)
    _telhado_chapa("puxado_telhado", t, 0.18, 0.0, M, rng, ferrugem, remendos * 0.5, base_lift=0.0)

    def porta(bm):   # portinha de tábua na face sul do puxado
        cx = (x0 + x1) / 2
        _bm_caixa(bm, cx - 0.33, cx + 0.33, y0 - 0.03, y0 + 0.005, 0.3, min(h - queda - 0.15, 1.75))
    if a.get("porta", True):
        _objeto_de("puxado_porta", porta, M["tabua"])
    return (x0, x1, y0, y1)


def _escada(a, bx0, bx1, by0, by1, M):
    """Escada de ferro externa encostada na face S: banzos de trilho, degraus de chapa, patamar no
    alto e guarda-corpo; sobe de `de` (embaixo) até `ate` (o patamar), posições ao longo da face."""
    P = _sistema(a.get("face", "S"), bx0, bx1, by0, by1)
    de, ate, topo = a["de"], a["ate"], a["topo"]
    larg = a.get("largura", 0.7)
    pat = a.get("patamar", 0.9)
    sentido = -1 if ate < de else 1
    u_pat0, u_pat1 = (ate - pat, ate) if sentido > 0 else (ate, ate + pat)
    u_ini = de
    u_fim = u_pat0 if sentido > 0 else u_pat1
    corrida = abs(u_fim - u_ini)
    passos = max(4, int(topo / 0.22))

    def estrutura(bm):
        for n in (0.05, larg - 0.05):   # banzos
            _diagonal(bm, P(u_ini, n, 0.0), P(u_fim, n, topo), 0.08)
        # patamar sobre dois pés
        _caixa_local(bm, P, u_pat0, u_pat1, 0.0, larg, topo - 0.06, topo)
        for u in (u_pat0 + 0.05, u_pat1 - 0.05):
            _caixa_local(bm, P, u - 0.04, u + 0.04, larg - 0.1, larg - 0.02, 0.0, topo)
        # guarda-corpo: montantes e corrimão ao longo da escada e do patamar
        for k in range(0, passos + 1, 3):
            f = k / passos
            u = u_ini + (u_fim - u_ini) * f
            _caixa_local(bm, P, u - 0.02, u + 0.02, larg - 0.04, larg, f * topo, f * topo + 0.9)
        _diagonal(bm, P(u_ini, larg - 0.02, 0.9), P(u_fim, larg - 0.02, topo + 0.9), 0.04)
        for u in (u_pat0, u_pat1):
            _caixa_local(bm, P, u - 0.02, u + 0.02, larg - 0.04, larg, topo, topo + 0.9)
        _caixa_local(bm, P, u_pat0, u_pat1, larg - 0.04, larg, topo + 0.86, topo + 0.9)
    _objeto_de("escada_ferro", estrutura, M["ferro"])

    def degraus(bm):
        for k in range(1, passos):
            f = k / passos
            u = u_ini + (u_fim - u_ini) * f
            _caixa_local(bm, P, u - 0.11, u + 0.11, 0.06, larg - 0.06, f * topo - 0.03, f * topo)
    _objeto_de("escada_degraus", degraus, M["trilho"])
    xs, ys = [], []
    for u in (u_ini, u_pat0, u_pat1):
        for n in (0.0, larg):
            v = P(u, n, 0)
            xs.append(v.x)
            ys.append(v.y)
    return (min(xs), max(xs), min(ys), max(ys))


def _alpendre(a, bx0, bx1, by0, by1, M, rng, ferrugem, remendos):
    """Alpendre de chapa de uma água sobre esteios de trilho, encostado na face S ou E."""
    face = a.get("face", "S")
    prof = a.get("prof", 1.0)
    h = a.get("altura", 2.4)
    queda = a.get("queda", 0.5)
    if face == "S":
        x0, x1 = bx0 + a.get("de", 0.0), bx0 + a.get("ate", bx1 - bx0)
        y0, y1 = by0 - prof, by0
        t = Telhado("meia_agua", None, x0, x1, y0, y1, h - queda, queda, "N")
        esteios = [(x0 + 0.1, y0 + 0.1), (x1 - 0.1, y0 + 0.1)]
    else:
        y0, y1 = by0 + a.get("de", 0.0), by0 + a.get("ate", by1 - by0)
        x0, x1 = bx1, bx1 + prof
        t = Telhado("meia_agua", None, x0, x1, y0, y1, h - queda, queda, "W")
        esteios = [(x1 - 0.1, y0 + 0.1), (x1 - 0.1, y1 - 0.1)]
    _telhado_chapa("alpendre_telhado", t, 0.15, 0.0, M, rng, ferrugem, remendos * 0.3)

    def postes(bm):
        for x, y in esteios:   # trilho velho em pé: alma fina e patins
            _bm_caixa(bm, x - 0.03, x + 0.03, y - 0.07, y + 0.07, 0.0, t.z(x, y))
            _bm_caixa(bm, x - 0.07, x + 0.07, y - 0.025, y + 0.025, 0.0, t.z(x, y))
        if face == "S":
            _bm_caixa(bm, x0, x1, y0 + 0.04, y0 + 0.16, t.z(x0, y0 + 0.1) - 0.14, t.z(x0, y0 + 0.1))
        else:
            _bm_caixa(bm, x1 - 0.16, x1 - 0.04, y0, y1, t.z(x1 - 0.1, y0) - 0.14, t.z(x1 - 0.1, y0))
        # mãos-francesas de ferro até a parede
        for x, y in esteios:
            if face == "S":
                _diagonal(bm, Vector((x, y1, h - queda - 0.7)), Vector((x, y0 + 0.2, h - 0.25 - queda * 0.8)), 0.04)
            else:
                _diagonal(bm, Vector((x0, y, h - queda - 0.7)), Vector((x1 - 0.2, y, h - 0.25 - queda * 0.8)), 0.04)
    _objeto_de("alpendre_esteios", postes, M["trilho"])
    return (x0, x1, y0, y1)


def _bacia(a, bx0, bx1, by0, by1, M):
    """A placa do prático: bacia de cobre pendurada numa mão-francesa de ferro."""
    face, pos, z = a.get("face", "S"), a.get("pos", 0.5), a.get("altura", 2.3)
    if face == "S":
        o, dvec = Vector((bx0 + pos, by0, z)), Vector((0, -1, 0))
    else:
        o, dvec = Vector((bx1, by0 + pos, z)), Vector((1, 0, 0))
    comp = a.get("braco", 0.75)

    def braco(bm):
        _diagonal(bm, o, o + dvec * comp, 0.05)
        _diagonal(bm, o - Vector((0, 0, 0.42)), o + dvec * comp * 0.65, 0.04)
        _diagonal(bm, o + dvec * comp * 0.8, o + dvec * comp * 0.8 - Vector((0, 0, 0.18)), 0.02)
    _objeto_de("bacia_braco", braco, M["ferro"])
    c = o + dvec * comp * 0.8 - Vector((0, 0, 0.36))

    def bacia(bm):
        res = bmesh.ops.create_cone(bm, cap_ends=True, segments=14, radius1=0.12, radius2=0.26, depth=0.16)
        for v in res["verts"]:
            v.co = c + Vector((v.co.x, v.co.y, v.co.z))
    _objeto_de("bacia", bacia, M["cobre"], suave=True)


# ----------------------------------------------------------------------------- a Velha e o forno morto (R2-03)

def _raio_fuste(p, z):
    """Raio do fuste afunilado na altura z (m): do pé ao topo, com uma barriga leve (entasis)."""
    z0, z1 = p.get("fuste_pe", 1.2), p.get("altura", 18.0)
    f = max(0.0, min(1.0, (z - z0) / (z1 - z0)))
    return p["raio_pe"] + (p["raio_topo"] - p["raio_pe"]) * f - 0.05 * math.sin(math.pi * f)


def _ponto_polar(p, ang, z, fora=0.0):
    r = _raio_fuste(p, z) + fora
    return Vector((r * math.cos(ang), r * math.sin(ang), z))


def _anel_conico(bm, p, a0, a1, za, zb, esp):
    """Fatia do fuste entre os ângulos a0..a1 e as alturas za..zb, saliente `esp` da parede."""
    def v(a, z, fora):
        return bm.verts.new(_ponto_polar(p, a, z, fora))
    ai0, ai1, ao0, ao1 = v(a0, za, 0.0), v(a1, za, 0.0), v(a0, za, esp), v(a1, za, esp)
    bi0, bi1, bo0, bo1 = v(a0, zb, 0.0), v(a1, zb, 0.0), v(a0, zb, esp), v(a1, zb, esp)
    for q in ([ao0, ao1, bo1, bo0], [ai1, ai0, bi0, bi1], [ai0, ao0, bo0, bi0],
              [ao1, ai1, bi1, bo1], [ai0, ai1, ao1, ao0], [bo0, bo1, bi1, bi0]):
        bm.faces.new(q)


def _indice_ang(a, n):
    return int((a % (2 * math.pi)) / (2 * math.pi) * n) % n


def _velha(p):
    """A Velha: chaminé morta de tijolo afunilada, de 18 m, sem luz e sem fumaça. Fuste cônico com a
    boca quebrada em cima (um dente alto atrás, a falha funda na frente), cintas de ferro, fuligem
    escorrendo do topo e uma escada de ferro presa à parede que não chega ao chão."""
    rng = random.Random(p.get("semente", 7))
    w, d = p["largura"], p["profundidade"]
    M = _materiais(p)
    M["velha"] = materiais.material("tijolo_velha", "tijolo", k=0.75, textura="tijolo.png", escala=0.36, oa=0.9,
                                    linhas=False, tons=[0, 2], escala2=0.06, peso2=0.3)
    z0 = p.get("fuste_pe", 1.2)
    alt = p.get("altura", 18.0)
    N = p.get("lados", 28)
    parede = p.get("parede", 0.34)        # espessura da boca
    fundo = p.get("fundo_boca", 15.9)     # altura do fundo entupido dentro da boca
    ang_dente = math.radians(135.0)       # o dente alto fica a noroeste, a falha a sudeste (câmera)
    falha = p.get("falha", 1.55)
    alturas = []
    for i in range(N):
        a = 2 * math.pi * (i + 0.5) / N
        c = math.cos(a - ang_dente)
        h = alt - falha * (0.5 - 0.5 * c) ** 1.4 + rng.choice((-1, 0, 0, 1)) * CURSO * rng.choice((1, 2))
        alturas.append(min(alt, round(h / CURSO) * CURSO))
    alturas[max(range(N), key=lambda i: math.cos(2 * math.pi * (i + 0.5) / N - ang_dente))] = alt

    # --- degraus de pedra e base de tijolo (dentro da pegada)
    _objeto_de("velha_soco", lambda bm: _bm_caixa(bm, -1.9, 1.9, -1.9, 1.9, 0.0, 0.55), M["base"])
    _objeto_de("velha_soco2", lambda bm: _bm_caixa(bm, -1.62, 1.62, -1.62, 1.62, 0.55, z0), M["ruina"])
    _objeto_de("velha_soco_cinta", lambda bm: _bm_caixa(bm, -1.66, 1.66, -1.66, 1.66, z0 - 0.1, z0 + 0.02),
               M["peitoril"])

    raio_in = lambda z: _raio_fuste(p, z) - parede

    # --- o fuste: colunas em cunha com a boca oca (alturas diferentes por coluna)
    def fuste(bm):
        for i in range(N):
            a0, a1 = 2 * math.pi * i / N, 2 * math.pi * (i + 1) / N
            h = alturas[i]
            perfil = [(_raio_fuste(p, z0), z0), (_raio_fuste(p, h), h), (raio_in(h), h), (raio_in(fundo), fundo),
                      (0.05, fundo), (0.05, z0)]
            va = [bm.verts.new(Vector((r * math.cos(a0), r * math.sin(a0), z))) for r, z in perfil]
            vb = [bm.verts.new(Vector((r * math.cos(a1), r * math.sin(a1), z))) for r, z in perfil]
            n = len(perfil)
            for k in range(n):
                j = (k + 1) % n
                bm.faces.new([va[k], vb[k], vb[j], va[j]])
            bm.faces.new(list(reversed(va)))
            bm.faces.new(vb)
        bmesh.ops.recalc_face_normals(bm, faces=bm.faces)
    _objeto_de("velha_fuste", fuste, M["velha"])

    # --- o forro escuro da boca (fuligem) e o fundo entupido
    def forro(bm):
        for i in range(N):
            a0, a1 = 2 * math.pi * i / N, 2 * math.pi * (i + 1) / N
            h = alturas[i] - 0.03
            r0, rf = raio_in(h) * 0.985, raio_in(fundo) * 0.985
            q = [bm.verts.new(Vector((rf * math.cos(a0), rf * math.sin(a0), fundo + 0.02))),
                 bm.verts.new(Vector((rf * math.cos(a1), rf * math.sin(a1), fundo + 0.02))),
                 bm.verts.new(Vector((r0 * math.cos(a1), r0 * math.sin(a1), h))),
                 bm.verts.new(Vector((r0 * math.cos(a0), r0 * math.sin(a0), h)))]
            bm.faces.new(list(reversed(q)))
            c = [bm.verts.new(Vector((0.05 * math.cos(a), 0.05 * math.sin(a), fundo + 0.02))) for a in (a0, a1)]
            bm.faces.new([c[0], c[1], q[1], q[0]])
        bmesh.ops.recalc_face_normals(bm, faces=bm.faces)
    _objeto_de("velha_forro", forro, M["recozido"])

    # --- cintas de ferro (duas) com as orelhas dos parafusos, e a fita partida perto da boca
    cintas = p.get("cintas", [6.4, 12.2])

    def cinta(bm):
        for zc in cintas:
            for i in range(N):
                a0, a1 = 2 * math.pi * i / N, 2 * math.pi * (i + 1) / N
                _anel_conico(bm, p, a0, a1, zc, zc + 0.17, 0.07)
            for i in range(0, N, 4):
                a = 2 * math.pi * (i + 0.5) / N
                _anel_conico(bm, p, a - 0.05, a + 0.05, zc - 0.05, zc + 0.22, 0.12)
        zq = p.get("fita_quebrada", 16.1)   # fita meio solta: só meio círculo
        for i in range(N // 2):
            a0, a1 = 2 * math.pi * (i + N * 0.55) / N, 2 * math.pi * (i + N * 0.55 + 1) / N
            _anel_conico(bm, p, a0, a1, zq, zq + 0.12, 0.05)
    _objeto_de("velha_cintas", cinta, M["ferro"])

    # --- fuligem escorrendo do topo (na metade visível) e a rachadura na frente
    def fuligem(bm):
        for k in range(p.get("fuligem_n", 34)):
            a = math.radians(rng.uniform(-150.0, 35.0))
            hh = alturas[_indice_ang(a, N)]
            comp = rng.choice((0.8, 1.4, 2.2, 3.4, 4.8)) * rng.uniform(0.7, 1.15)
            larg = rng.uniform(0.05, 0.16)
            zb = hh - 0.2 - rng.uniform(0.0, 1.2)
            _anel_conico(bm, p, a - larg / 2, a + larg / 2, zb - comp, zb, 0.025)
        a = math.radians(-58.0)
        zb = alturas[_indice_ang(a, N)]
        for k in range(14):
            aa = a + math.radians(rng.uniform(-0.9, 0.9)) * (1 + k % 3)
            za = zb - 0.6 - 0.55 * k
            _anel_conico(bm, p, aa - 0.012, aa + 0.012, za, za + 0.6, 0.02)
    _objeto_de("velha_fuligem", fuligem, M["recozido"])

    # --- a escada de ferro presa à parede: sobe de 2,9 m ao topo e falta um trecho
    ang = math.radians(p.get("escada_ang", -72.0))
    tang = Vector((-math.sin(ang), math.cos(ang), 0.0))
    zi, zf = p.get("escada_de", 2.9), p.get("escada_ate", 16.4)
    meia = 0.21
    furo = p.get("escada_furo", [9.5, 10.6])

    def trilho(z, lado):
        r = math.sqrt(max(0.01, _raio_fuste(p, z) ** 2 - meia ** 2)) + 0.1
        return Vector((r * math.cos(ang), r * math.sin(ang), z)) + tang * (lado * meia)

    def escada(bm):
        for lado in (-1, 1):
            trechos = [(zi, zf)] if lado == -1 else [(zi, furo[0]), (furo[1], zf)]
            for a, b in trechos:
                z = a
                while z < b - 0.01:
                    zn = min(b, z + 1.7)
                    _diagonal(bm, trilho(z, lado), trilho(zn, lado), 0.07)
                    z = zn
        z = zi + 0.2
        while z < zf - 0.1:
            if not (furo[0] < z < furo[1]):
                _diagonal(bm, trilho(z, -1), trilho(z, 1), 0.05)
            z += 0.34
        z = zi + 0.9    # grampos até a parede
        while z < zf - 0.2:
            for lado in (-1, 1):
                _diagonal(bm, _ponto_polar(p, ang, z, -0.02) + tang * (lado * meia), trilho(z, lado), 0.05)
            z += 1.85
    _objeto_de("velha_escada", escada, M["trilho"])
    _conferir_pegada("a Velha", (-1.9, 1.9, -1.9, 1.9), w, d)
    return {}


def _fatia(bm, raio, a0, a1, za, zb, esp):
    """Como `_anel_conico`, mas para um raio qualquer `raio(z)` (a cúpula do forno)."""
    def v(a, z, fora):
        r = raio(z) + fora
        return bm.verts.new(Vector((r * math.cos(a), r * math.sin(a), z)))
    ai0, ai1, ao0, ao1 = v(a0, za, 0.0), v(a1, za, 0.0), v(a0, za, esp), v(a1, za, esp)
    bi0, bi1, bo0, bo1 = v(a0, zb, 0.0), v(a1, zb, 0.0), v(a0, zb, esp), v(a1, zb, esp)
    for q in ([ao0, ao1, bo1, bo0], [ai1, ai0, bi0, bi1], [ai0, ao0, bo0, bi0],
              [ao1, ai1, bi1, bo1], [ai0, ai1, ao1, ao0], [bo0, bo1, bi1, bi0]):
        bm.faces.new(q)


def _forno_morto(p):
    """O forno morto: forno-garrafa baixo de tijolo (corpo redondo com cúpula) desabado de um lado,
    cintas de ferro soltas, duas bocas de fogo em arco voltadas para a câmera, escuras e entupidas
    (entulho e uma chapa torta), toco de chaminé atrás e tijolo solto ao pé. Até 3,9 m. Sem porta,
    alçapão nem degrau, sem brilho: nada sugere passagem para baixo."""
    rng = random.Random(p.get("semente", 9))
    w, d = p["largura"], p["profundidade"]
    M = _materiais(p)
    R0, esp = p.get("raio", 2.2), 0.42          # raio do tambor e espessura da parede (R5-03: `raio` muda o tambor)
    zp, zc, hc = 0.25, p.get("tambor", 1.5), p.get("cupula", 2.1)   # laje, topo do tambor, altura da cúpula
    cx, cy = -0.2, -0.1
    _objeto_de("forno_laje", lambda bm: _bm_caixa(bm, -2.9, 2.9, -2.4, 2.4, 0.0, zp), M["base"])

    def R(z):
        if z <= zc:
            return R0
        t = (z - zc) / hc
        return max(0.5, R0 * math.sqrt(max(0.0, 1.0 - t * t)))

    def Rin(z):
        return max(0.12, R(z) - esp)

    topo = zc + hc * math.sqrt(1.0 - (0.55 / R0) ** 2)       # ~3,5 m, o óculo da cúpula
    N = 48
    MW_BOCA = 17.0
    bocas = [(math.radians(a), math.radians(MW_BOCA)) for a in p.get("bocas", [-122.0, -52.0])]   # (centro, meia largura)
    desaba = math.radians(p.get("desaba", -10.0))   # o lado caído (leste, voltado para a câmera)
    lintel = lambda d_: 1.05 + 0.5 * math.sqrt(max(0.0, 1.0 - (d_ / math.radians(MW_BOCA)) ** 2))

    def dif(a, b):
        return (a - b + math.pi) % (2 * math.pi) - math.pi

    def altura(a):
        dd = abs(dif(a, desaba))
        f = max(0.0, 1.0 - dd / math.radians(100.0))
        f = f * f * (3 - 2 * f)
        h = topo - (topo - 1.7) * min(1.0, f * 1.35)
        h += rng.choice((-2, -1, 0, 1, 2)) * 0.075 * (2 if 0.1 < f < 0.9 else 1)
        return max(1.6, min(topo, round(h / 0.075) * 0.075))

    def corpo(bm):
        for i in range(N):
            a0, a1 = 2 * math.pi * i / N, 2 * math.pi * (i + 1) / N
            am = (a0 + a1) / 2
            h = altura(am)
            zlow = zp
            for ab, mw in bocas:
                if abs(dif(am, ab)) < mw:
                    zlow = max(zlow, lintel(abs(dif(am, ab))))
            zs = [zlow] + [z for z in (zc, zc + 0.3, zc + 0.6, zc + 0.9, zc + 1.2, zc + 1.5, zc + 1.8, zc + 2.0)
                           if zlow < z < h] + [h]
            ext = [(R(z), z) for z in zs]
            interior = [(Rin(z), z) for z in reversed(zs)]
            perfil = ext + interior
            va = [bm.verts.new(Vector((cx + r * math.cos(a0), cy + r * math.sin(a0), z))) for r, z in perfil]
            vb = [bm.verts.new(Vector((cx + r * math.cos(a1), cy + r * math.sin(a1), z))) for r, z in perfil]
            n = len(perfil)
            for k in range(n):
                j = (k + 1) % n
                bm.faces.new([va[k], vb[k], vb[j], va[j]])
            bm.faces.new(list(reversed(va)))
            bm.faces.new(vb)
        bmesh.ops.recalc_face_normals(bm, faces=bm.faces)
    _objeto_de("forno_corpo", corpo, M["ruina"])

    Rc = lambda z: R0   # raio do tambor (para as peças coladas na parede)

    def deslocado(f):
        return lambda bm: f(bm)

    def pol(a, r, z):
        return Vector((cx + r * math.cos(a), cy + r * math.sin(a), z))

    # o fundo escuro das bocas (fuligem) e o arco de tijolo escuro na verga
    def escuro(bm):
        for ab, mw in bocas:
            for k in range(7):
                a0 = ab - mw + 2 * mw * k / 7
                a1 = ab - mw + 2 * mw * (k + 1) / 7
                ak = (a0 + a1) / 2
                zt = lintel(abs(dif(ak, ab)))
                q = [bm.verts.new(pol(a, R0 - esp + 0.01 + dr, z)) for a, dr, z in
                     ((a0, 0, zp), (a1, 0, zp), (a1, 0, zt), (a0, 0, zt))]
                bm.faces.new(q)
    _objeto_de("forno_bocas", escuro, M["recozido"])

    def aduelas(bm):
        for ab, mw in bocas:
            for k in range(11):
                a0 = ab - mw - 0.03 + (2 * mw + 0.06) * k / 11
                a1 = ab - mw - 0.03 + (2 * mw + 0.06) * (k + 1) / 11
                ak = (a0 + a1) / 2
                zt = lintel(min(mw, abs(dif(ak, ab))))
                _fatia(bm, lambda z: R0, a0, a1, zt - 0.02, zt + 0.2, 0.07)
            for s in (-1, 1):
                a = ab + s * (mw + 0.03)
                _fatia(bm, lambda z: R0, a - 0.035, a + 0.035, zp, lintel(mw * 0.98), 0.06)
    # as aduelas e a fatia saem em coordenadas do centro (0, 0): deslocadas abaixo
    def aduelas_c(bm):
        aduelas(bm)
        for v in bm.verts:
            v.co.x += cx
            v.co.y += cy
    _objeto_de("forno_aduelas", aduelas_c, M["arco"])

    # cintas de ferro: arcos soltos no tambor, com vãos; uma ponta caída no chão
    def cintas(bm):
        for zb, falta in ((0.6, (-10.0, 40.0)), (1.3, (-70.0, -45.0))):
            for i in range(N):
                a0, a1 = 2 * math.pi * i / N, 2 * math.pi * (i + 1) / N
                am = math.degrees(dif((a0 + a1) / 2, 0.0))
                if falta[0] < am < falta[1]:
                    continue
                if any(abs(dif((a0 + a1) / 2, ab)) < mw + 0.1 and zb < lintel(0) + 0.1 for ab, mw in bocas):
                    continue
                _fatia(bm, lambda z: R0, a0, a1, zb, zb + 0.14, 0.07)
        for k in range(4):   # a ponta de cinta caída ao pé, voltada para a câmera
            a0 = math.radians(-160) + k * 0.14
            _fatia(bm, lambda z: R0 + 0.55, a0, a0 + 0.14, zp, zp + 0.1, 0.06)
        for v in bm.verts:
            v.co.x += cx
            v.co.y += cy
    _objeto_de("forno_cintas", cintas, M["ferro"])

    # entulho nas bocas e ao pé, e a chapa torta atravessada na primeira boca
    def entulho(bm):
        for ab, mw in bocas:
            for _ in range(22):
                a = ab + rng.uniform(-mw * 0.95, mw * 0.95)
                r = rng.uniform(R0 - esp, R0 + 0.7)
                z = zp
                alto = rng.choice((1, 2, 3, 4)) * 0.11 * (1.5 if r < R0 + 0.1 else 1.0)
                c = pol(a, r, z)
                tam = rng.choice((0.12, 0.24))
                _bm_caixa(bm, c.x, c.x + tam, c.y, c.y + 0.12, z, z + min(0.8, alto))
        for _ in range(34):   # tijolo solto ao pé, no lado que a câmera vê
            a = math.radians(rng.uniform(-170.0, 30.0))
            r = rng.uniform(R0 + 0.15, R0 + 0.65)
            c = pol(a, r, zp)
            if abs(c.x) > 2.75 or abs(c.y) > 2.3:
                continue
            tam = rng.choice((0.12, 0.24))
            _bm_caixa(bm, c.x, c.x + tam, c.y, c.y + 0.12, zp, zp + rng.choice((1, 1, 2)) * 0.075)
        for _ in range(10):   # monte de entulho dentro do lado caído
            a = desaba + math.radians(rng.uniform(-50.0, 50.0))
            r = rng.uniform(0.9, R0 - esp - 0.1)
            c = pol(a, r, zp)
            _bm_caixa(bm, c.x, c.x + 0.24, c.y, c.y + 0.12, zp, zp + rng.choice((2, 3, 4)) * 0.075)
    _objeto_de("forno_entulho", entulho, M["ruina"])
    ab = bocas[0][0]
    _objeto_de("forno_chapa", lambda bm: _diagonal(bm, pol(ab - 0.12, R0 + 0.3, 0.3), pol(ab + 0.1, R0 + 0.02, 1.35), 0.55),
               M["ferr2"])
    _objeto_de("forno_trilho", lambda bm: _diagonal(bm, pol(bocas[-1][0] + 0.2, R0 + 0.5, 0.3),
                                                    pol(bocas[-1][0] + 0.55, R0 + 0.15, 1.1), 0.08), M["trilho"])

    # o toco de chaminé atrás, encostado no tambor, com a boca quebrada
    def toco(bm):
        for k, h in enumerate([3.9, 3.7, 3.45, 3.25]):
            xa = -2.0 + (k % 2) * 0.5
            ya = 1.1 + (k // 2) * 0.5
            _bm_caixa(bm, xa, xa + 0.5, ya, ya + 0.5, zp, h)
    _objeto_de("forno_toco", toco, M["ruina"])
    # fuligem acima das bocas e tijolo recozido
    def fuligem(bm):
        for ab, mw in bocas:
            for k in range(9):
                a = ab + rng.uniform(-mw, mw)
                za = lintel(abs(dif(a, ab))) + 0.25
                _fatia(bm, R, a - 0.04, a + 0.04, za, za + rng.uniform(0.4, 1.1), 0.025)
        for v in bm.verts:
            v.co.x += cx
            v.co.y += cy
    _objeto_de("forno_fuligem", fuligem, M["recozido"])
    if p.get("irmao"):
        _forno_irmao(p, M, rng, zp)
    if p.get("numero"):
        _numero_pintado(p["numero"], pol, R0, p.get("numero_angulo", -87.0), p.get("numero_z", 0.82), M)
    _conferir_pegada("o forno morto", (-2.9, 2.9, -2.4, 2.4), w, d)
    return {}


# ----------------------------------------------------------------------------- R5-03: fornos mortos, casca, paliçada

def _forno_irmao(p, M, rng, zp):
    """Um forno menor, quase todo caído, encostado no forno morto (lado da câmera): anel baixo de tijolo
    de topo irregular e entulho dentro. Fica dentro da laje (x até 2,8; y até -2,35)."""
    cxi, cyi, r0, esp = 1.8, -1.35, 0.7, 0.3
    n = 18

    def anel(bm):
        for i in range(n):
            a0, a1 = 2 * math.pi * i / n, 2 * math.pi * (i + 1) / n
            h = round(rng.choice((0.9, 1.05, 1.2, 1.35, 1.5, 0.8)) / CURSO) * CURSO
            _fatia(bm, lambda z: r0, a0, a1, zp, h, esp)
        for v in bm.verts:
            v.co.x += cxi
            v.co.y += cyi
    _objeto_de("forno_irmao", anel, M["ruina"])

    def entulho(bm):
        for _ in range(14):
            a = rng.uniform(0, 2 * math.pi)
            r = rng.uniform(0.0, r0 - 0.1)
            x, y = cxi + r * math.cos(a), cyi + r * math.sin(a)
            _bm_caixa(bm, x, x + rng.choice((0.12, 0.24)), y, y + 0.12, zp, zp + rng.choice((1, 2, 3)) * CURSO)
    _objeto_de("forno_irmao_entulho", entulho, M["ruina"])


def _numero_pintado(numero, pol, R0, ang, z0, M):
    """O número pintado (só o 7) na parede do tambor, a giz sujo: uma barra em cima e a diagonal.
    Fica entre as bocas, virado para a câmera, entre a cinta de baixo e a de cima."""
    if numero != 7:
        raise RuntimeError("só o número 7 foi desenhado")
    M["numero"] = materiais.material("numero_pintado", "reboco", k=0.0, oa=0.7, tons=[2, 3], contorno=False,
                                     linhas=False)
    a = math.radians(ang)
    tx, ty = -math.sin(a), math.cos(a)           # tangente (para a direita da tela)
    c0 = pol(a, R0 + 0.03, 0.0)
    meia, alt = 0.17, 0.46

    def P(u, z):
        return Vector((c0.x + u * tx, c0.y + u * ty, z))

    def traco(bm):
        _caixa_local(bm, lambda u, n, z: P(u, z) + Vector((math.cos(a) * n, math.sin(a) * n, 0.0)),
                     -meia, meia, 0.0, 0.03, z0 + alt - 0.07, z0 + alt)
        _diagonal(bm, P(meia - 0.035, z0 + alt - 0.03), P(-meia * 0.35, z0 + 0.0), 0.07)
    _objeto_de("forno_numero", traco, M["numero"])


def _colunas(P, comp, n0, n1, perfil, vazios=None, passo=0.2, ruido=None, rng=None, recuo=0.0):
    """Construtor (bm) de uma parede de tijolo em colunas de `passo` m, no sistema P (u ao longo, n para a
    câmera); `perfil(u)` dá o topo; `vazios(u)` lista (za, zb) de vãos. Topo arredondado à fiada."""
    def construir(bm):
        n = max(1, int(round(comp / passo)))
        for i in range(n):
            u0, u1 = comp * i / n, comp * (i + 1) / n
            um = (u0 + u1) / 2
            h = perfil(um)
            if rng is not None and ruido:
                h += rng.choice((-1, 0, 0, 1)) * CURSO * ruido
            h = max(0.3, round(h / CURSO) * CURSO)
            z = 0.0
            nf = n1 - (recuo if 0.3 < um < comp - 0.3 else 0.0)   # o miolo recua; as pilastras das pontas, não
            for va, vb in sorted(vazios(um) if vazios else []):
                if va > z:
                    _caixa_local(bm, P, u0, u1, n0, nf, z, min(va, h))
                z = max(z, vb)
            if h > z + 0.05:
                _caixa_local(bm, P, u0, u1, n0, nf, z, h)
    return construir


def _mato(nome, P, comp, n0, n1, M, rng, qtd, alt, u_ini=0.0):
    """Tufos de mato na base: feixes de lâminas finas inclinadas."""
    def construir(bm):
        for _ in range(qtd):
            u = u_ini + rng.uniform(0.08, comp - 0.08)
            n = rng.uniform(n0, n1)
            for _k in range(rng.choice((3, 4, 5))):
                h = rng.uniform(alt * 0.5, alt)
                du, dn = rng.uniform(-0.12, 0.12), rng.uniform(-0.05, 0.0)
                _diagonal(bm, P(u + rng.uniform(-0.05, 0.05), n, 0.02), P(u + du, n + dn, h), 0.1)
    _objeto_de(nome, construir, M["mato"])


def _casca(p, M, rng):
    """Trecho de parede de tijolo em ruína da fundição morta (R5-03): 4 m ao longo do eixo `eixo`
    (x ou y do mapa), 0,8 m de espessura, topo quebrado em degraus, fuligem e mato na base. Formas:
    a (inteira, ~7 m, com uma janela de arco alto), b (com um vão grande de arco) e c (quebrada, baixa).
    As pontas têm altura `ponta` (pilastras de 0,3 m)."""
    M["mato"] = materiais.material("mato", "grama", k=0.5, oa=0.8, tons=[0, 4])
    eixo = p.get("eixo", "x")
    comp, esp = (p["largura"], p["profundidade"]) if eixo == "x" else (p["profundidade"], p["largura"])
    if eixo == "x":
        P = lambda u, n, z: Vector((-comp / 2 + u, -esp / 2 - n, z))   # face S (a que a câmera vê)
        ext = (-comp / 2, comp / 2, -esp / 2, esp / 2)
    else:
        P = lambda u, n, z: Vector((esp / 2 + n, -comp / 2 + u, z))    # face E
        ext = (-esp / 2, esp / 2, -comp / 2, comp / 2)
    forma = p.get("forma", "a")
    ponta = p.get("ponta", 7.0)
    meio = p.get("meio", 5.8)
    f = p.get("falha", [1.2, 3.0])           # trecho do meio mais baixo (forma c)
    arco = p.get("arco")                      # {pos, meia, peitoril, arranque}

    def perfil(u):
        if u < 0.3 or u > comp - 0.3:
            return ponta
        t = min(u - 0.3, comp - 0.3 - u) / (comp / 2 - 0.3)
        h = meio + (ponta - meio) * (1.0 - min(1.0, t * 1.15)) ** 1.5
        if forma == "c" and f[0] < u < f[1]:
            q = 1.0 - abs((u - f[0]) / (f[1] - f[0]) - 0.5) * 2
            fundo = p.get("fundo", 1.1)
            h = fundo + (meio - fundo) * (1 - min(1.0, q * 1.6)) * 0.6
        return h

    def vazios(u):
        v = []
        if arco:
            dx = u - arco["pos"]
            if abs(dx) < arco["meia"]:
                topo = arco["arranque"] + math.sqrt(max(0.0, arco["meia"] ** 2 - dx * dx)) * 0.95
                v.append((arco["peitoril"], topo))
        return v
    _objeto_de("casca_tijolo", _colunas(P, comp, -esp, 0.0, perfil, vazios, 0.2, 1.0, rng, recuo=0.14), M["ruina"])
    _objeto_de("casca_base", lambda bm: _caixa_local(bm, P, 0.0, comp, -esp, 0.0, 0.0, 0.3), M["base"])

    def detalhes(bm):
        zf = p.get("friso", 3.4)
        for i in range(int(round(comp / 0.2))):
            u0, u1 = 0.2 * i, 0.2 * (i + 1)
            um = (u0 + u1) / 2
            if perfil(um) > zf + 0.4 and not any(a <= zf + 0.1 <= b for a, b in vazios(um)):
                _caixa_local(bm, P, u0, u1, -0.03, 0.0, zf, zf + CURSO * 1.6)
        if arco:
            pts = _arco_pts(arco["pos"] - arco["meia"] - 0.04, arco["pos"] + arco["meia"] + 0.04, arco["arranque"],
                            arco["meia"] * 0.95 + 0.05, passos=10)
            for (ua, za), (ub, zb) in zip(pts, pts[1:]):
                um, zm = (ua + ub) / 2, (za + zb) / 2
                _caixa_local(bm, P, um - 0.08, um + 0.08, -0.03, 0.0, zm - 0.02, zm + 0.2)
            _caixa_local(bm, P, arco["pos"] - arco["meia"] - 0.15, arco["pos"] + arco["meia"] + 0.15, -0.05, 0.0,
                         arco["peitoril"] - 0.1, arco["peitoril"])
    _objeto_de("casca_aduelas", detalhes, M["arco"])
    fu = p.get("fuligem", 0.7)
    _recozidos("casca_recozidos", [(P, 0.0, comp - 0.1, 0.0, perfil)], 40 + 50 * fu, M, rng, fu)

    def entulho(bm):
        for _ in range(int(comp * 4)):
            u = rng.uniform(0.1, comp - 0.3)
            nn = rng.uniform(-esp, -esp + 0.0)
            _caixa_local(bm, P, u, u + rng.choice((0.12, 0.24)), nn, nn + 0.12, 0.0, rng.choice((1, 1, 2, 3)) * CURSO)
    _objeto_de("casca_entulho", entulho, M["ruina"])
    _mato("casca_mato", P, comp - 0.6, -0.12, -0.03, M, rng, p.get("mato", 9), 0.8, 0.3)
    _conferir_pegada("a casca", ext, p["largura"], p["profundidade"])
    return {}


def _materiais_palicada(M):
    """Paliçada de ferro e chapa (R5-03): trilho em ferro escuro (a ferrugem só em manchas) e chapa cinza."""
    M["trilho_p"] = materiais.material("trilho_palicada", "ferro", k=0.35, ruido=11.0, oa=0.7, tons=[1, 3])
    M["mancha_p"] = materiais.material("mancha_palicada", "ferrugem", k=0.3, ruido=14.0, oa=0.7, tons=[0, 2])


def _chapa_palicada(M, rng):
    """Chapa cinza na maior parte; de vez em quando uma placa enferrujada."""
    return M["ferr2"] if rng.random() < 0.2 else M["crua"]


def _palicada(p, M, rng):
    """Trecho de paliçada de trilho remendada (R5-03): trilhos fincados de pé a cada ~0,54 m, chapas
    onduladas pregadas atrás deles em duas fiadas, remendos por cima e duas travessas de trilho que
    correm de ponta a ponta (é o que encaixa com o trecho seguinte, o canto e o portão). `eixo` x ou y."""
    eixo = p.get("eixo", "x")
    comp, esp = (p["largura"], p["profundidade"]) if eixo == "x" else (p["profundidade"], p["largura"])
    if eixo == "x":
        P = lambda u, n, z: Vector((-comp / 2 + u, -esp / 2 - n, z))
        ext = (-comp / 2, comp / 2, -esp / 2, esp / 2)
    else:
        P = lambda u, n, z: Vector((esp / 2 + n, -comp / 2 + u, z))
        ext = (-esp / 2, esp / 2, -comp / 2, comp / 2)
    # n = 0 é a borda da pegada voltada para a câmera; o corpo da paliçada fica em n de -esp a 0
    _materiais_palicada(M)
    alt = p.get("altura", 3.0)
    npostes = p.get("postes", 8)
    us = [0.09 + (comp - 0.18) * i / (npostes - 1) for i in range(npostes)]
    hs = [alt if i in (0, npostes - 1) else alt - rng.choice((0.0, 0.1, 0.2, 0.3)) for i in range(npostes)]

    def postes(bm):
        for u, h in zip(us, hs):
            _caixa_local(bm, P, u - 0.07, u + 0.07, -0.5, -0.12, 0.0, h)          # alma e patim, de pé
            _caixa_local(bm, P, u - 0.12, u + 0.12, -0.14, -0.04, h - 0.22, h)     # o boleto do trilho no alto
    _objeto_de("palicada_postes", postes, M["trilho_p"])
    for fi, (za, zb) in enumerate(((0.0, 1.55), (1.45, alt))):
        u = 0.0
        while u < comp - 0.05:
            larg = min(comp - u, rng.choice((0.5, 0.6, 0.7)))
            if comp - u - larg < 0.3:
                larg = comp - u
            ha = za if fi == 0 else za + rng.choice((-0.05, 0.0, 0.1))
            hb = zb if fi == 0 else zb - rng.choice((0.0, 0.1, 0.25, 0.4)) * (0 if u < 0.2 or u > comp - 0.7 else 1)
            Pc = lambda uu, n, z: P(uu, n - 0.2, z)
            _parede_chapa("palicada_chapa_%d_%d" % (fi, int(u * 100)), Pc, u + 0.02, u + larg - 0.02, ha, hb, M, rng,
                          material=_chapa_palicada(M, rng))
            u += larg
    for i in range(p.get("remendos", 6)):
        uu = rng.uniform(0.3, comp - 0.9)
        zz = rng.uniform(0.3, alt - 1.2)
        ww, hh = rng.choice((0.4, 0.5, 0.6)), rng.choice((0.4, 0.5, 0.7))
        Pc = lambda u_, n, z: P(u_, n - 0.13, z)
        _parede_chapa("palicada_remendo_%d" % i, Pc, uu, uu + ww, zz, zz + hh, M, rng,
                      material=M["ferr"] if rng.random() < 0.6 else M["ferr2"])

    def travessas(bm):
        for z in (0.78, alt - 0.55):
            _caixa_local(bm, P, 0.0, comp, -0.22, -0.02, z, z + 0.06)
            _caixa_local(bm, P, 0.0, comp, -0.14, -0.06, z + 0.06, z + 0.26)
            _caixa_local(bm, P, 0.0, comp, -0.2, -0.02, z + 0.26, z + 0.32)
    _objeto_de("palicada_travessas", travessas, M["trilho_p"])

    def ferragem(bm):   # braçadeiras de ferro onde a travessa pega o poste
        for u in us[::2]:
            for z in (0.78, alt - 0.55):
                _caixa_local(bm, P, u - 0.12, u + 0.12, -0.24, 0.0, z - 0.02, z + 0.34)
    _objeto_de("palicada_bracadeiras", ferragem, M["ferro"])
    fu = p.get("fuligem", 0.5)
    _recozidos("palicada_fuligem", [(lambda u, n, z: P(u, n - 0.2, z), 0.0, comp, 0.0, lambda u: alt - 0.3)],
               10, M, rng, fu)
    _conferir_pegada("a paliçada", ext, p["largura"], p["profundidade"])
    return {}


def _palicada_canto(p, M, rng):
    """Canto da paliçada (R5-03), 1 × 1 m: um bastião de quatro trilhos de canto e chapas nas faces S e E
    (as que a câmera vê). Serve de canto em qualquer orientação: o trecho vizinho entra por uma das
    faces escondidas ou cobre a face visível com o seu próprio desenho."""
    w, d = p["largura"], p["profundidade"]
    alt = p.get("altura", 3.0)
    _materiais_palicada(M)
    hx, hy = w / 2, d / 2
    S = lambda u, n, z: Vector((-hx + u, -hy - n, z))
    E = lambda u, n, z: Vector((hx + n, -hy + u, z))

    def postes(bm):
        for x, y in ((-hx + 0.16, -hy + 0.16), (hx - 0.16, -hy + 0.16), (hx - 0.16, hy - 0.16), (-hx + 0.16, hy - 0.16)):
            _bm_caixa(bm, x - 0.16, x + 0.16, y - 0.16, y + 0.16, 0.0, alt)
            _bm_caixa(bm, x - 0.19, x + 0.19, y - 0.19, y + 0.19, alt - 0.2, alt)
        _caixa_local(bm, S, 0.41, 0.59, -0.3, -0.06, 0.0, alt - 0.15)
        _caixa_local(bm, E, 0.41, 0.59, -0.3, -0.06, 0.0, alt - 0.15)
    _objeto_de("canto_postes", postes, M["trilho_p"])
    for nome, P in (("s", S), ("e", E)):
        for fi, (za, zb) in enumerate(((0.0, 1.6), (1.5, alt - 0.15))):
            Pc = lambda uu, n, z, P=P: P(uu, n - 0.1, z)
            _parede_chapa("canto_chapa_%s_%d" % (nome, fi), Pc, 0.3, 0.7, za, zb, M, rng,
                          material=M["crua"] if fi == 0 else M["ferr2"])

    def travessas(bm):
        for P in (S, E):
            for z in (0.78, alt - 0.55):
                _caixa_local(bm, P, 0.0, 1.0, -0.2, -0.02, z, z + 0.06)
                _caixa_local(bm, P, 0.0, 1.0, -0.14, -0.06, z + 0.06, z + 0.26)
                _caixa_local(bm, P, 0.0, 1.0, -0.2, -0.02, z + 0.26, z + 0.32)
    _objeto_de("canto_travessas", travessas, M["trilho_p"])
    _conferir_pegada("o canto da paliçada", (-hx, hx, -hy, hy), w, d)
    return {}


def _forno_camara(p, M, rng):
    """Forno de câmara em ruína (R5-03, `bv_forno_morto` b): caixa retangular de tijolo (5,4 × 3,8 m) com a
    abóbada quase toda caída (restam três nervuras do lado oeste), duas bocas em arco entupidas na face
    sul, o canto leste desabado e um toco de chaminé atrás. Até 3,9 m. Sem porta, alçapão, degrau nem brilho."""
    w, d = p["largura"], p["profundidade"]
    zp = 0.25
    X0, X1, Y0, Y1, e = -2.7, 2.7, -1.9, 1.9, 0.45
    _objeto_de("camara_laje", lambda bm: _bm_caixa(bm, -2.9, 2.9, -2.4, 2.4, 0.0, zp), M["base"])
    PS = lambda u, n, z: Vector((X0 + u, Y0 - n, z))        # face sul (n para a câmera)
    PE = lambda u, n, z: Vector((X1 + n, Y0 + u, z))        # face leste
    PN = lambda u, n, z: Vector((X0 + u, Y1 - n, z))        # parede norte (n negativo = para dentro)
    PW = lambda u, n, z: Vector((X0 + n, Y0 + u, z))
    cs, ce = X1 - X0, Y1 - Y0
    bocas_u = [1.15, 3.15]
    meia = 0.5

    def perfil_s(u):    # a parede sul desce para o leste
        return 2.5 - 1.2 * (u / cs) ** 1.5

    def vz_s(u):
        v = []
        for b in bocas_u:
            dx = u - b
            if abs(dx) < meia:
                v.append((zp, 1.1 + 0.4 * math.sqrt(max(0.0, 1.0 - (dx / meia) ** 2))))
        return v

    def perfil_e(u):    # a parede leste, a mais caída
        return 1.7 - 0.9 * math.sin(math.pi * min(1.0, u / ce)) + 0.5 * (u / ce)

    def perfil_n(u):
        return 3.1 - 0.5 * abs(u / cs - 0.35)

    def perfil_w(u):
        return 2.8 - 0.4 * (u / ce)
    _objeto_de("camara_sul", _colunas(PS, cs, -e, 0.0, perfil_s, vz_s, 0.2, 1.0, rng), M["ruina"])
    _objeto_de("camara_leste", _colunas(PE, ce, -e, 0.0, perfil_e, None, 0.2, 1.0, rng), M["ruina"])
    _objeto_de("camara_norte", _colunas(PN, cs, -e, 0.0, perfil_n, None, 0.2, 1.0, rng), M["ruina"])
    _objeto_de("camara_oeste", _colunas(PW, ce, 0.0, e, perfil_w, None, 0.2, 1.0, rng), M["ruina"])

    def fundo(bm):   # o fundo escuro e entupido das bocas
        for b in bocas_u:
            _caixa_local(bm, PS, b - meia, b + meia, -e - 0.02, -e + 0.02, zp, 1.5)
    _objeto_de("camara_bocas", fundo, M["recozido"])

    def aduelas(bm):   # o arco de tijolo escuro nas bocas
        for b in bocas_u:
            pts = _arco_pts(b - meia - 0.04, b + meia + 0.04, 1.1, 0.4, passos=9)
            for (ua, za), (ub, zb) in zip(pts, pts[1:]):
                um, zm = (ua + ub) / 2, (za + zb) / 2
                _caixa_local(bm, PS, um - 0.07, um + 0.07, -0.04, 0.0, zm - 0.02, zm + 0.2)
            for s in (-1, 1):
                _caixa_local(bm, PS, b + s * (meia + 0.05) - 0.06, b + s * (meia + 0.05) + 0.06, -0.04, 0.0, zp, 1.15)
    _objeto_de("camara_aduelas", aduelas, M["arco"])

    def nervuras(bm):   # três nervuras da abóbada, do lado oeste, de uma parede à outra
        for xr in (-2.3, -1.45, -0.6):
            n = 10
            for k in range(n):
                t = (k + 0.5) / n
                y = Y0 + e + (Y1 - Y0 - 2 * e) * t
                z = 2.35 + 1.15 * math.sin(math.pi * t)
                _bm_caixa(bm, xr - 0.2, xr + 0.2, y - 0.2, y + 0.2, z - 0.14, z + 0.14)
    _objeto_de("camara_nervuras", nervuras, M["ruina"])

    def ferro(bm):   # tirantes de ferro e uma cinta que se solta no leste
        for u in (0.15, 2.15, 4.15, 5.25):
            h = min(perfil_s(u), 2.4) - 0.05
            if any(abs(u - b) < meia + 0.15 for b in bocas_u):
                continue
            _caixa_local(bm, PS, u - 0.04, u + 0.04, 0.0, 0.05, 0.3, h)
            _caixa_local(bm, PS, u - 0.12, u + 0.12, 0.0, 0.06, 0.55, 0.65)
        for u0, u1 in ((0.0, 0.6), (3.7, 5.3)):
            _caixa_local(bm, PS, u0, u1, 0.0, 0.05, 1.75, 1.87)
        for u in (0.2, 1.4, 2.8):
            _caixa_local(bm, PE, u - 0.04, u + 0.04, 0.0, 0.05, 0.3, 0.9 + 0.2 * (u / ce))
    _objeto_de("camara_ferro", ferro, M["ferro"])
    _objeto_de("camara_chapa", lambda bm: _diagonal(bm, PS(bocas_u[1] - 0.2, 0.55, 0.3), PS(bocas_u[1] + 0.25, 0.08, 1.25), 0.6),
               M["ferr2"])
    _objeto_de("camara_trilho", lambda bm: _diagonal(bm, PS(bocas_u[0] + 0.65, 0.45, 0.3), PS(bocas_u[0] + 0.95, 0.12, 1.45), 0.09),
               M["trilho"])

    def entulho(bm):   # nas bocas, ao pé, no canto leste caído e dentro
        for b in bocas_u:
            for _ in range(18):
                u = b + rng.uniform(-meia * 0.95, meia * 0.95)
                n = rng.uniform(-0.1, 0.45)
                _caixa_local(bm, PS, u, u + rng.choice((0.12, 0.24)), n, n + 0.12, zp, zp + rng.choice((1, 2, 3, 4)) * 0.09)
        for _ in range(34):
            u = rng.uniform(0.2, cs - 0.2)
            n = rng.uniform(0.1, 0.45)
            _caixa_local(bm, PS, u, u + rng.choice((0.12, 0.24)), n, n + 0.12, zp, zp + rng.choice((1, 1, 2)) * CURSO)
        for _ in range(26):
            y = rng.uniform(Y0 + 0.1, Y1 - 1.2)
            x = rng.uniform(X1 - 0.3, 2.75)
            _bm_caixa(bm, x, x + rng.choice((0.12, 0.24)), y, y + 0.12, zp, zp + rng.choice((1, 2, 3, 4)) * CURSO)
        for _ in range(16):
            x, y = rng.uniform(X0 + 0.6, X1 - 0.6), rng.uniform(Y0 + 0.6, Y1 - 0.6)
            _bm_caixa(bm, x, x + 0.24, y, y + 0.12, zp, zp + rng.choice((2, 3, 5)) * CURSO)
    _objeto_de("camara_entulho", entulho, M["ruina"])

    def toco(bm):
        for k, h in enumerate([3.9, 3.6, 3.4, 3.2]):
            xa = -2.5 + (k % 2) * 0.5
            ya = 1.3 + (k // 2) * 0.5
            _bm_caixa(bm, xa, xa + 0.5, ya, ya + 0.5, zp, h)
    _objeto_de("camara_toco", toco, M["ruina"])
    _recozidos("camara_fuligem_s", [(PS, 0.0, cs - 0.1, 0.0, perfil_s)], 40, M, rng, 0.7)
    _recozidos("camara_fuligem_e", [(PE, 0.0, ce - 0.1, 0.0, perfil_e)], 18, M, rng, 0.7)
    _conferir_pegada("o forno de câmara", (-2.9, 2.9, -2.4, 2.4), w, d)
    return {}


# ----------------------------------------------------------------------------- R2-02b: extras

def _usa_extras(p):
    tipos = {a.get("tipo") for a in _lista(p.get("acrescimos"))}
    return bool(p.get("galpao") or tipos & {"sacada", "cadinho", "lanterna", "sacos", "painel", "bandeira",
                                            "balcao", "tabua_contas", "sino"})


def _materiais_extra(M):
    """Materiais só dos prédios novos: registrados depois dos do kit (as casas do R2-02 não mudam)."""
    M["boca"] = materiais.material("forno_boca", "fogo", k=0.0, emissivo=True, contorno=False, linhas=False,
                                   luz_min=0.45, oa=0.0, rampa_brilho="fogo")
    M["brasa"] = materiais.material("forno_brasa", "ferrugem", k=0.5, ruido=18.0, emissivo=True, contorno=False,
                                    linhas=False, luz_min=0.4, oa=0.0, rampa_brilho="ferrugem")
    M["carvao"] = materiais.material("carvao", "quase_preto", k=0.4, ruido=14.0, oa=0.5, linhas=False)
    M["azul"] = materiais.material("tecido_azul", "tecido_azul", k=0.3, oa=0.8, luz_min=0.15, tons=[1, 4],
                                   linhas=False)
    M["marca"] = materiais.material("marca_cantoes", "linho", k=0.15, oa=0.6, luz_min=0.2, tons=[3, 5],
                                    linhas=False)
    M["saco"] = materiais.material("saco_sal", "linho", k=0.35, oa=0.7, luz_min=0.15, tons=[2, 4], linhas=False)
    M["agua"] = materiais.material("agua_tina", "agua", k=0.0, oa=0.3, linhas=False)


def _bloco(nome, x0, x1, y0, y1, z0, z1, mat):
    _objeto_de(nome, lambda bm: _bm_caixa(bm, x0, x1, y0, y1, z0, z1), mat)


def _forno_aceso(g, M):
    """O forno de todos: massa de tijolo com a boca de arco virada para o sul, o capelo escalonado e a
    chaminé que sobe acima do telhado. `g` em metros do jogo: x, y do centro, w, d, altura, topo."""
    ox, oy = g.get("x", 1.4), -g.get("y", 0.8)
    ow, od, oh = g.get("w", 3.2), g.get("d", 2.4), g.get("altura", 2.3)
    topo = g.get("topo", 6.9)
    x0, x1, y0, y1 = ox - ow / 2, ox + ow / 2, oy - od / 2, oy + od / 2
    _bloco("forno_plinto", x0 - 0.12, x1 + 0.12, y0 - 0.12, y1 + 0.12, 0.0, 0.3, M["base"])
    _bloco("forno_corpo", x0, x1, y0, y1, 0.3, oh, M["tijolo"])
    _bloco("forno_cornija", x0 - 0.08, x1 + 0.08, y0 - 0.08, y1 + 0.08, oh - 0.14, oh + 0.04, M["arco"])
    # capelo: dois degraus e a chaminé até o topo
    _bloco("forno_capelo1", x0 + 0.35, x1 - 0.35, y0 + 0.3, y1 - 0.3, oh + 0.04, oh + 0.95, M["tijolo"])
    cx = ox
    _bloco("forno_capelo2", cx - 0.6, cx + 0.6, oy - 0.5, oy + 0.5, oh + 0.95, oh + 1.6, M["tijolo"])
    _bloco("forno_chamine", cx - 0.45, cx + 0.45, oy - 0.4, oy + 0.4, oh + 1.6, topo, M["tijolo"])
    _bloco("forno_chamine_capa", cx - 0.55, cx + 0.55, oy - 0.5, oy + 0.5, topo - 0.18, topo - 0.04, M["arco"])
    _bloco("forno_chamine_boca", cx - 0.32, cx + 0.32, oy - 0.27, oy + 0.27, topo - 0.04, topo + 0.01, M["recozido"])
    geo.vazio("ponto.fumaca0", local=(cx, oy, topo + 0.1))
    S = _sistema("S", x0, x1, y0, y1)
    E = _sistema("E", x0, x1, y0, y1)

    def cintas(bm):   # o forno é amarrado com cintas de ferro
        for z in (0.75, oh - 0.5):
            _caixa_local(bm, S, 0.0, ow, -0.02, 0.05, z, z + 0.09)
            _caixa_local(bm, E, 0.0, od, -0.02, 0.05, z, z + 0.09)
    _objeto_de("forno_cintas", cintas, M["ferro"])
    # a boca: arco abatido aceso, aduelas de tijolo escuro, verga de ferro, soleira e brasa na frente
    c = ow / 2 + g.get("boca_u", 0.0)
    bl, bz, ba = g.get("boca_larg", 1.15), g.get("boca_z", 0.55), g.get("boca_alt", 0.85)
    hl = bl / 2
    fl = 0.34

    def anel(bm):
        pts = _arco_pts(c - hl - 0.05, c + hl + 0.05, bz + ba, fl + 0.02, passos=10)
        for (ua, za), (ub, zb) in zip(pts, pts[1:]):
            um, zm = (ua + ub) / 2, (za + zb) / 2
            _caixa_local(bm, S, um - 0.08, um + 0.08, -0.02, 0.07, zm - 0.02, zm + 0.2)
        for s in (-1, 1):
            uo = c + s * (hl + 0.09)
            _caixa_local(bm, S, uo - 0.1, uo + 0.1, -0.02, 0.06, bz - 0.12, bz + ba)
    _objeto_de("forno_boca_anel", anel, M["arco"])

    def fundo(bm):   # a cavidade escura em volta do fogo
        pts = [(c - hl - 0.02, bz - 0.06), (c + hl + 0.02, bz - 0.06)] + list(
            reversed(_arco_pts(c - hl - 0.02, c + hl + 0.02, bz + ba + 0.02, fl + 0.02)))
        _poligono_local(bm, S, pts, 0.004)
    _objeto_de("forno_boca_fundo", fundo, M["recozido"])

    def fogo(bm):
        pts = [(c - hl * 0.84, bz), (c + hl * 0.84, bz)] + list(
            reversed(_arco_pts(c - hl * 0.84, c + hl * 0.84, bz + ba * 0.9, fl * 0.85)))
        _poligono_local(bm, S, pts, 0.012)
    _objeto_de("forno_boca_fogo", fogo, M["boca"])
    _objeto_de("forno_verga", lambda bm: _caixa_local(bm, S, c - hl - 0.34, c + hl + 0.34, -0.02, 0.11,
                                                      bz + ba + fl + 0.2, bz + ba + fl + 0.32), M["ferro"])
    _objeto_de("forno_soleira", lambda bm: _caixa_local(bm, S, c - hl - 0.25, c + hl + 0.25, 0.0, 0.62, 0.0, bz - 0.2),
               M["base"])

    def brasas(bm):
        for k in range(3):
            u = c - hl * 0.7 + k * 0.4
            _caixa_local(bm, S, u, u + 0.3, 0.12 + 0.08 * (k % 2), 0.4 + 0.1 * (k % 2), bz - 0.2, bz - 0.1)
    _objeto_de("forno_brasa", brasas, M["brasa"])
    # respiro aceso no capelo
    _objeto_de("forno_respiro", lambda bm: _poligono_local(
        bm, S, [(c - 0.25, oh - 0.55), (c + 0.25, oh - 0.55), (c + 0.25, oh - 0.44), (c - 0.25, oh - 0.44)], 0.012),
        M["boca"])
    luz = S(c, 0.9, bz + 0.5)
    return [round(luz.x, 3), round(-luz.y, 3), round(luz.z, 3)], (x0 - 0.12, x1 + 0.12, y0 - 0.12, y1 + 0.12)


def _galpao(g, w, d, p, M, rng, ferrugem, remendos):
    """Galpão aberto da fundição: a parede velha ao norte e a oeste, o telhado de chapa de uma água
    (alto ao norte) sobre esteios de trilho ao sul e a leste, o forno aceso dentro. Nada em frente da
    boca do forno: os esteios ficam fora da linha de visão (a câmera olha de sudeste)."""
    parede, alto = p.get("parede", 4.6), p.get("telhado", 1.3)
    hx, hy = w / 2, d / 2
    sul = g.get("telhado_ate", hy - 0.2)   # y do jogo onde o beiral sul termina: o resto da pegada é pátio aberto
    t = Telhado("meia_agua", None, -hx + 0.2, hx - 0.2, -(sul - 0.2), hy - 0.2, parede, alto, "N")
    _telhado_chapa("telhado", t, 0.2, 0.0, M, rng, ferrugem, remendos)
    # a fundição velha: parede norte alta de tijolo com o topo quebrado e a parede oeste em empena caída
    for i, f in enumerate(_lista(g.get("paredes"))):
        ext = _fundicao(f, w, d, M, rng, i)
        _conferir_pegada("a fundição do galpão", ext, w, d)
    # esteios de trilho (em pé: alma fina e patins) e as vigas de trilho sob o beiral
    pos = [(x, -y) for x, y in g.get("esteios", [])]

    def postes(bm):
        for x, y in pos:
            top = t.z(x, y) - 0.04
            _bm_caixa(bm, x - 0.04, x + 0.04, y - 0.1, y + 0.1, 0.0, top)
            _bm_caixa(bm, x - 0.11, x + 0.11, y - 0.035, y + 0.035, 0.0, top)
            _bm_caixa(bm, x - 0.2, x + 0.2, y - 0.2, y + 0.2, 0.0, 0.12)
    _objeto_de("esteios", postes, M["trilho"])

    def vigas(bm):
        # sul: um tramo por vão entre esteios; leste: acompanha a inclinação do telhado
        ys = sorted(set(round(y, 3) for _x, y in pos))
        ysul = ys[0]
        xs = sorted(x for x, y in pos if abs(y - ysul) < 0.05)
        for xa, xb in zip(xs, xs[1:]):
            zs = t.z((xa + xb) / 2, ysul) - 0.04
            _bm_caixa(bm, xa, xb, ysul - 0.07, ysul + 0.07, zs - 0.24, zs)
        xe = max(x for x, _y in pos)
        yl = sorted(y for x, y in pos if abs(x - xe) < 0.05)
        for ya, yb in zip(yl, yl[1:]):
            za, zb = t.z(xe, ya) - 0.04, t.z(xe, yb) - 0.04
            _diagonal(bm, Vector((xe, ya, za - 0.12)), Vector((xe, yb, zb - 0.12)), 0.14)
    _objeto_de("vigas", vigas, M["trilho"])
    # o forno
    luz, ext = _forno_aceso(g["forno"], M)
    _conferir_pegada("o forno", ext, w, d)
    # o resto do trabalho, todo ao lado ou atrás da linha de visão da boca
    for e in _lista(g.get("extras")):
        k = e["tipo"]
        x, y = e["x"], -e["y"]
        if k == "bancada":
            _bloco("bancada_tampo", x - 0.9, x + 0.9, y - 0.35, y + 0.35, 0.78, 0.9, M["tabua"])
            _bloco("bancada_pes", x - 0.82, x - 0.7, y - 0.28, y + 0.28, 0.0, 0.78, M["caixilho"])
            _bloco("bancada_pes2", x + 0.7, x + 0.82, y - 0.28, y + 0.28, 0.0, 0.78, M["caixilho"])
            _objeto_de("bancada_barras", lambda bm, x=x, y=y: [
                _bm_caixa(bm, x - 0.7 + 0.35 * i, x - 0.7 + 0.35 * i + 0.28, y - 0.1, y + 0.1, 0.9, 0.96)
                for i in range(3)], M["ferro"])
        elif k == "bigorna":
            _bloco("bigorna_toco", x - 0.28, x + 0.28, y - 0.28, y + 0.28, 0.0, 0.55, M["tabua"])
            _objeto_de("bigorna", lambda bm, x=x, y=y: (
                _bm_caixa(bm, x - 0.2, x + 0.2, y - 0.12, y + 0.12, 0.55, 0.7),
                _bm_caixa(bm, x - 0.34, x + 0.34, y - 0.1, y + 0.1, 0.7, 0.8)), M["ferro"])
        elif k == "tina":
            _bloco("tina", x - 0.6, x + 0.6, y - 0.4, y + 0.4, 0.0, 0.62, M["tabua"])
            _bloco("tina_agua", x - 0.52, x + 0.52, y - 0.32, y + 0.32, 0.6, 0.64, M["agua"])
            _objeto_de("tina_cintas", lambda bm, x=x, y=y: [
                _bm_caixa(bm, x - 0.62 + 0.52 * i, x - 0.62 + 0.52 * i + 0.07, y - 0.42, y + 0.42, 0.1, 0.5)
                for i in range(3)], M["ferro"])
        elif k == "carvao":
            def monte(bm, x=x, y=y):
                for _ in range(26):
                    px, py = x + rng.uniform(-0.8, 0.8), y + rng.uniform(-0.6, 0.6)
                    h = max(0.1, 0.75 - 0.85 * math.hypot((px - x) / 1.0, (py - y) / 0.8)) * rng.uniform(0.6, 1.0)
                    s = rng.uniform(0.16, 0.3)
                    _bm_caixa(bm, px - s, px + s, py - s, py + s, 0.0, h)
            _objeto_de("carvao", monte, M["carvao"])
        elif k == "barras":
            _objeto_de("barras", lambda bm, x=x, y=y: [
                _bm_caixa(bm, x - 0.7, x + 0.7, y - 0.2 + 0.14 * (i % 3), y - 0.12 + 0.14 * (i % 3),
                          0.05 + 0.08 * (i // 3), 0.12 + 0.08 * (i // 3)) for i in range(6)], M["ferro"])
    return {"luz0": luz}


def _sacada(a, bx0, bx1, by0, by1, M):
    """Sacada de tábua do segundo piso, só em mãos-francesas presas na parede (nenhum esteio desce
    ao chão: a porta de baixo fica livre). `vao` [u0, u1]: trecho do guarda-corpo aberto, em frente
    da porta de cima."""
    P = _sistema("S", bx0, bx1, by0, by1)
    de, ate = a["de"], a["ate"]
    prof, z, esp = a.get("prof", 0.9), a.get("altura", 3.0), 0.1
    vao = a.get("vao", [0.0, 0.0])

    def piso(bm):
        n = int(round((ate - de) / 0.22))
        for i in range(n):
            u = de + (ate - de) * i / n
            _caixa_local(bm, P, u + 0.012, u + (ate - de) / n - 0.012, 0.0, prof, z - esp, z)
    _objeto_de("sacada_piso", piso, M["tabua"])

    def estrutura(bm):
        _caixa_local(bm, P, de - 0.04, ate + 0.04, prof - 0.1, prof + 0.02, z - esp - 0.16, z - esp)   # viga de frente
        for u in (de + 0.15, (de + ate) / 2, ate - 0.15):
            _diagonal(bm, P(u, 0.02, z - 0.95), P(u, prof - 0.05, z - esp - 0.14), 0.07)
    _objeto_de("sacada_vigas", estrutura, M["caixilho"])

    def guarda(bm):
        m = 0.96
        u = de + 0.05
        while u <= ate - 0.05 + 1e-6:
            if not (vao[0] - 0.03 < u < vao[1] + 0.03):
                _caixa_local(bm, P, u - 0.025, u + 0.025, prof - 0.07, prof - 0.02, z, z + m)
            u += 0.34
        trechos = [(de, ate)] if vao[1] <= vao[0] else [(de, vao[0]), (vao[1], ate)]
        for u0, u1 in trechos:   # corrimão da frente, em dois lances quando há vão
            if u1 - u0 > 0.2:
                _caixa_local(bm, P, u0, u1, prof - 0.09, prof, z + m - 0.05, z + m)
        for u in (de + 0.025, ate - 0.025):    # laterais: dois montantes e corrimão
            for nn in (0.3, prof - 0.04):
                _caixa_local(bm, P, u - 0.025, u + 0.025, nn - 0.025, nn + 0.025, z, z + m)
            _caixa_local(bm, P, u - 0.03, u + 0.03, 0.0, prof, z + m - 0.05, z + m)
    _objeto_de("sacada_guarda", guarda, M["caixilho"])
    x0 = P(de, 0, 0).x
    x1 = P(ate, 0, 0).x
    return (min(x0, x1), max(x0, x1), by0 - prof, by0)


def _cadinho_placa(a, bx0, bx1, by0, by1, M):
    """A placa da hospedaria: um cadinho de ferro, com o metal aceso na boca, pendurado numa mão-francesa."""
    pos, z = a.get("pos", 0.5), a.get("altura", 2.6)
    o = Vector((bx0 + pos, by0, z))
    dv = Vector((0, -1, 0))
    comp = a.get("braco", 0.8)

    def braco(bm):
        _diagonal(bm, o, o + dv * comp, 0.05)
        _diagonal(bm, o - Vector((0, 0, 0.4)), o + dv * comp * 0.6, 0.04)
        for k in range(3):   # corrente
            _diagonal(bm, o + dv * comp * 0.85 - Vector((0, 0, 0.1 * k)),
                      o + dv * comp * 0.85 - Vector((0, 0, 0.1 * k + 0.07)), 0.025)
    _objeto_de("cadinho_braco", braco, M["ferro"])
    c = o + dv * comp * 0.85 - Vector((0, 0, 0.5))

    def vaso(bm):
        res = bmesh.ops.create_cone(bm, cap_ends=True, segments=10, radius1=0.12, radius2=0.22, depth=0.3)
        for v in res["verts"]:
            v.co = c + v.co
    _objeto_de("cadinho_vaso", vaso, M["ferro"], suave=True)

    def metal(bm):
        res = bmesh.ops.create_cone(bm, cap_ends=True, segments=10, radius1=0.17, radius2=0.17, depth=0.03)
        for v in res["verts"]:
            v.co = c + v.co + Vector((0, 0, 0.145))
    _objeto_de("cadinho_metal", metal, M["boca"])


def _lanterna(a, bx0, bx1, by0, by1, M):
    P = _sistema(a.get("face", "S"), bx0, bx1, by0, by1)
    pos, z = a["pos"], a.get("altura", 2.2)
    _objeto_de("lanterna_braco", lambda bm: (
        _diagonal(bm, P(pos, 0.0, z + 0.25), P(pos, 0.5, z + 0.25), 0.04),
        _diagonal(bm, P(pos, 0.0, z - 0.1), P(pos, 0.4, z + 0.22), 0.03),
        _caixa_local(bm, P, pos - 0.1, pos + 0.1, 0.44, 0.56, z + 0.19, z + 0.24),
        _caixa_local(bm, P, pos - 0.1, pos + 0.1, 0.44, 0.56, z - 0.17, z - 0.12)), M["ferro"])
    _objeto_de("lanterna_vidro", lambda bm: _caixa_local(bm, P, pos - 0.075, pos + 0.075, 0.465, 0.535, z - 0.12,
                                                         z + 0.19), M["vidro"])
    return P(pos, 0.5, z)


def _sacos(a, bx0, bx1, by0, by1, M, rng):
    """Pilha de sacos de sal ao lado da porta do entreposto: fiadas que encolhem para cima."""
    P = _sistema("S", bx0, bx1, by0, by1)
    de, ate, prof = a["de"], a["ate"], a.get("prof", 0.5)
    sw, sh = 0.62, 0.28

    def pilha(bm):
        for f in range(int(a.get("fiadas", 3))):
            u = de + 0.04 * f + rng.uniform(0.0, 0.06)
            while u + sw < ate - 0.04 * f + 0.02:
                nn = 0.03 + rng.uniform(0.0, 0.05) + 0.03 * f
                _caixa_local(bm, P, u, u + sw, nn, min(prof, nn + 0.4), f * sh, f * sh + sh * 0.92)
                u += sw + 0.03
    _objeto_de("sacos", pilha, M["saco"])


def _painel(a, bx0, bx1, by0, by1, M):
    """Painel de tecido azul dos Cantões sobre a porta, com a marca (um cristal de sal: losango e traços)."""
    P = _sistema(a.get("face", "S"), bx0, bx1, by0, by1)
    de, ate, z0, z1 = a["de"], a["ate"], a["z0"], a["z1"]
    um, zm = (de + ate) / 2, (z0 + z1) / 2
    _objeto_de("painel_azul", lambda bm: _caixa_local(bm, P, de, ate, 0.0, 0.05, z0, z1), M["azul"])
    _objeto_de("painel_ferro", lambda bm: (
        _caixa_local(bm, P, de - 0.04, ate + 0.04, -0.01, 0.075, z1, z1 + 0.05),
        _caixa_local(bm, P, de - 0.04, ate + 0.04, -0.01, 0.075, z0 - 0.05, z0)), M["ferro"])
    h = (z1 - z0) * 0.4
    _objeto_de("painel_marca", lambda bm: (
        _poligono_local(bm, P, [(um - h, zm), (um, zm + h), (um + h, zm), (um, zm - h)], 0.058),
        _caixa_local(bm, P, um - h * 2.4, um - h * 1.35, 0.05, 0.065, zm - 0.03, zm + 0.03),
        _caixa_local(bm, P, um + h * 1.35, um + h * 2.4, 0.05, 0.065, zm - 0.03, zm + 0.03)), M["marca"])


def _bandeira(a, bx0, bx1, by0, by1, M):
    """Pendão azul dos Cantões: barra de ferro na parede e o pano caído, com a marca no meio."""
    P = _sistema(a.get("face", "S"), bx0, bx1, by0, by1)
    pos, z = a["pos"], a.get("altura", 3.1)
    larg, comp = a.get("larg", 0.85), a.get("comp", 1.7)
    nn = 0.5
    _objeto_de("bandeira_barra", lambda bm: (
        _diagonal(bm, P(pos - larg / 2 - 0.1, 0.0, z + 0.1), P(pos - larg / 2 - 0.1, nn, z + 0.1), 0.04),
        _diagonal(bm, P(pos + larg / 2 + 0.1, 0.0, z + 0.1), P(pos + larg / 2 + 0.1, nn, z + 0.1), 0.04),
        _caixa_local(bm, P, pos - larg / 2 - 0.12, pos + larg / 2 + 0.12, nn - 0.03, nn + 0.03, z + 0.07, z + 0.13)),
        M["ferro"])
    z1 = z + 0.05
    z0 = z1 - comp

    def pano(bm):
        pts = [(pos - larg / 2, z1), (pos + larg / 2, z1), (pos + larg / 2, z0 + 0.3), (pos, z0),
               (pos - larg / 2, z0 + 0.3)]
        vs = [bm.verts.new(P(u, nn, zz)) for u, zz in pts]
        vs2 = [bm.verts.new(P(u, nn + 0.03, zz)) for u, zz in pts]
        bm.faces.new(vs)
        bm.faces.new(list(reversed(vs2)))
        for i in range(len(pts)):
            j = (i + 1) % len(pts)
            bm.faces.new([vs[i], vs[j], vs2[j], vs2[i]])
        bmesh.ops.recalc_face_normals(bm, faces=bm.faces)
    _objeto_de("bandeira_pano", pano, M["azul"])
    zm = z1 - comp * 0.42
    h = larg * 0.27
    _objeto_de("bandeira_marca", lambda bm: _poligono_local(
        bm, P, [(pos - h, zm), (pos, zm + h * 1.2), (pos + h, zm), (pos, zm - h * 1.2)], nn + 0.04), M["marca"])


# ----------------------------------------------------------------------------- R5-02: portão, balcão, sino

def _pilar_portao(nome, x0, x1, y0, y1, alto, M):
    """Pilar de tijolo do portão: base de pedra, fuste, cornija escura e capa. Devolve as faces (S e E)
    para as fiadas recozidas."""
    _objeto_de(nome + "_base", lambda bm: _bm_caixa(bm, x0 - 0.05, x1 + 0.05, y0 - 0.05, y1 + 0.05, 0.0, 0.32),
               M["base"])
    _objeto_de(nome, lambda bm: _bm_caixa(bm, x0, x1, y0, y1, 0.32, alto), M["tijolo"])
    _objeto_de(nome + "_cornija", lambda bm: _bm_caixa(bm, x0 - 0.07, x1 + 0.07, y0 - 0.07, y1 + 0.07, alto - 0.22,
                                                       alto - 0.04), M["arco"])
    _objeto_de(nome + "_capa", lambda bm: _bm_caixa(bm, x0 - 0.12, x1 + 0.12, y0 - 0.12, y1 + 0.12, alto - 0.04,
                                                    alto + 0.2), M["peitoril"])
    S = _sistema("S", x0, x1, y0, y1)
    E = _sistema("E", x0, x1, y0, y1)
    return [(S, 0.0, x1 - x0, 0.0, lambda u: alto - 0.2), (E, 0.0, y1 - y0, 0.0, lambda u: alto - 0.2)]


def _portao(p, M, rng):
    """O portão da paliçada (R5-02): pilares de tijolo dos dois lados do vão, travessa de trilho
    atravessando os dois, folha de chapa aberta numa dobradiça do pilar oeste (girada para o norte,
    de frente para a câmera) e um lampião no mesmo pilar, para dentro do vão. A colisão do jogo fica só nos pilares (o mapa); o vão passa gente e carroça."""
    g = p["portao"]
    w, d = p["largura"], p["profundidade"]
    pw, pd, alto = g.get("pilar", 0.9), g.get("pilar_prof", 1.2), g.get("pilar_alto", 4.75)
    hx = w / 2
    fuligem = p.get("fuligem", 0.5)
    faces = []
    pil = {}
    for lado, (x0, x1) in (("o", (-hx, -hx + pw)), ("l", (hx - pw, hx))):
        faces += _pilar_portao("pilar_" + lado, x0, x1, -pd / 2, pd / 2, alto, M)
        pil[lado] = (x0, x1)
    _recozidos("pilares_recozidos", faces, 16 + 36 * fuligem, M, rng, fuligem)
    # travessa de trilho: patim, alma e boleto, entrando nos pilares; braçadeiras de ferro nas pontas
    zt = g.get("travessa", 4.05)
    xa, xb = -hx - 0.08, hx + 0.08

    def trilho(bm):
        _bm_caixa(bm, xa, xb, -0.15, 0.15, zt, zt + 0.07)
        _bm_caixa(bm, xa, xb, -0.05, 0.05, zt + 0.07, zt + 0.36)
        _bm_caixa(bm, xa, xb, -0.1, 0.1, zt + 0.36, zt + 0.46)
    _objeto_de("travessa_trilho", trilho, M["trilho"])

    def bracadeiras(bm):
        for xi in (-hx + 0.12, -hx + pw - 0.12, hx - pw + 0.12, hx - 0.12):
            _bm_caixa(bm, xi - 0.05, xi + 0.05, -0.2, 0.2, zt - 0.05, zt + 0.5)
    _objeto_de("travessa_bracadeiras", bracadeiras, M["ferro"])
    # a folha aberta: dobradiça no pilar oeste, girada `abertura` graus para o sul a partir do vão
    ang = math.radians(g.get("abertura", 40.0))
    larg = g.get("folha", 1.6)
    hx0, hy0 = pil["o"][1], g.get("dobradica_y", -0.35)
    ca, sa = math.cos(ang), math.sin(ang)

    def F(u, n, z):
        return Vector((hx0 + u * ca - n * sa, hy0 + u * sa + n * ca, z))
    za, zb = 0.14, g.get("folha_alto", 3.3)
    for nome, z0, z1 in (("folha_chapa_a", za + 0.12, 1.2), ("folha_chapa_b", 1.2, 2.25),
                         ("folha_chapa_c", 2.25, zb - 0.12)):
        _objeto_de(nome, lambda bm, z0=z0, z1=z1: _caixa_local(bm, F, 0.1, larg - 0.1, -0.025, 0.025, z0 + 0.01,
                                                               z1 - 0.01), _chapa_material(M, rng, 0.8))

    def quadro(bm):
        for u0, u1 in ((0.0, 0.1), (larg - 0.1, larg)):
            _caixa_local(bm, F, u0, u1, -0.05, 0.05, za, zb)
        for z in (za, 1.15, 2.2, zb - 0.12):
            _caixa_local(bm, F, 0.0, larg, -0.05, 0.05, z, z + 0.12)
        _diagonal(bm, F(0.1, 0.06, za + 0.12), F(larg - 0.1, 0.06, zb - 0.12), 0.08)
    _objeto_de("folha_quadro", quadro, M["trilho"])
    _objeto_de("folha_dobradicas", lambda bm: [_caixa_local(bm, F, -0.1, 0.22, -0.045, 0.045, z, z + 0.1)
                                               for z in (0.5, 1.7, 2.9)], M["ferro"])
    exs = [F(u, n, 0).x for u in (0.0, larg) for n in (-0.05, 0.05)]
    eys = [F(u, n, 0).y for u in (0.0, larg) for n in (-0.05, 0.05)]
    _conferir_pegada("a folha do portão", (min(exs), max(exs), min(eys), max(eys)), w, d)
    # lampião no pilar oeste, na face voltada para o vão (leste), acima da folha, dentro da pegada
    x0, x1 = pil["o"]
    v = _lanterna({"face": "E", "pos": pd - 0.25, "altura": g.get("lampiao", 3.6)}, x0, x1, -pd / 2, pd / 2, M)
    _conferir_pegada("o lampião do portão", (v.x, v.x, v.y, v.y), w, d)
    return {"luz0": [round(v.x, 3), round(-v.y, 3), round(v.z, 3)]}


def _cunha(bm, P, u0, u1, n0, n1, z_n0, z_n1, esp):
    """Laje inclinada: o topo vai de z_n0 (em n0) a z_n1 (em n1), com espessura `esp`."""
    pts = ((u0, n0, z_n0), (u1, n0, z_n0), (u1, n1, z_n1), (u0, n1, z_n1))
    topo = [bm.verts.new(P(u, n, z)) for u, n, z in pts]
    base = [bm.verts.new(P(u, n, z - esp)) for u, n, z in pts]
    bm.faces.new(topo)
    bm.faces.new(list(reversed(base)))
    for i in range(4):
        j = (i + 1) % 4
        bm.faces.new([topo[i], topo[j], base[j], base[i]])
    bmesh.ops.recalc_face_normals(bm, faces=bm.faces)


def _balcao(a, bx0, bx1, by0, by1, M, rng, ferrugem):
    """Balcão de cobrança na face sul: massa de tábuas com ripas, tampo de pedra que sobra para a rua,
    o cofre de ferro em cima e o telheiro de chapa (placas de idades diferentes) em dois postes de trilho."""
    P = _sistema("S", bx0, bx1, by0, by1)
    de, ate, prof = a["de"], a["ate"], a.get("prof", 0.8)
    h = a.get("altura", 1.05)
    _objeto_de("balcao_massa", lambda bm: _caixa_local(bm, P, de, ate, 0.0, prof - 0.06, 0.0, h - 0.1), M["tabua"])

    def ripas(bm):
        n = int(round((ate - de) / 0.5))
        for i in range(n + 1):
            u = de + (ate - de - 0.08) * i / n
            _caixa_local(bm, P, u, u + 0.08, prof - 0.08, prof, 0.05, h - 0.1)
        _caixa_local(bm, P, de, ate, prof - 0.08, prof, 0.05, 0.14)
    _objeto_de("balcao_ripas", ripas, M["caixilho"])
    _objeto_de("balcao_tampo", lambda bm: _caixa_local(bm, P, de - 0.05, ate + 0.05, 0.0, prof + 0.1, h - 0.1, h),
               M["peitoril"])
    uc = de + (ate - de) * 0.72
    _objeto_de("balcao_cofre", lambda bm: (
        _caixa_local(bm, P, uc, uc + 0.46, 0.18, 0.5, h, h + 0.3),
        _caixa_local(bm, P, uc - 0.02, uc + 0.48, 0.16, 0.52, h + 0.3, h + 0.35)), M["ferro"])
    tel = a.get("telheiro", {})
    zb, zf = tel.get("alto", 2.95), tel.get("baixo", 2.5)
    nf = prof + tel.get("avanco", 0.2)
    up = (de - 0.08, ate + 0.08)

    def postes(bm):   # trilho em pé: alma, patim fino e base
        for u in (de + 0.05, ate - 0.05):
            _caixa_local(bm, P, u - 0.04, u + 0.04, nf - 0.1, nf + 0.1, 0.0, zf - 0.04)
            _caixa_local(bm, P, u - 0.11, u + 0.11, nf - 0.035, nf + 0.035, 0.0, zf - 0.04)
            _caixa_local(bm, P, u - 0.19, u + 0.19, nf - 0.19, nf + 0.19, 0.0, 0.1)
    _objeto_de("telheiro_postes", postes, M["trilho"])

    def viga(bm):
        _caixa_local(bm, P, up[0] - 0.05, up[1] + 0.05, nf - 0.07, nf + 0.07, zf - 0.28, zf - 0.04)
        for u in (de + 0.05, ate - 0.05):   # escoras diagonais até a parede
            _diagonal(bm, P(u, nf, zf - 0.28), P(u, 0.02, zb - 0.35), 0.07)
    _objeto_de("telheiro_viga", viga, M["ferro"])
    n = max(2, int(round((up[1] - up[0]) / 0.9)))
    for i in range(n):
        u0 = up[0] + (up[1] - up[0]) * i / n
        u1 = up[0] + (up[1] - up[0]) * (i + 1) / n
        _objeto_de("telheiro_chapa%d" % i, lambda bm, u0=u0, u1=u1: _cunha(bm, P, u0 + 0.01, u1 - 0.01, -0.02, nf + 0.1,
                                                                            zb, zf - 0.02, 0.07),
                   _chapa_material(M, rng, ferrugem))
    xs = (P(de - 0.1, 0, 0).x, P(ate + 0.1, 0, 0).x)
    return (min(xs), max(xs), by0 - nf - 0.1, by0)


def _tabua_contas(a, bx0, bx1, by0, by1, M):
    """A tábua de contas na parede: moldura de madeira escura, tábuas e fileiras de riscos de linho
    (cinco em cinco, o quinto corta os quatro)."""
    P = _sistema("S", bx0, bx1, by0, by1)
    de, ate, z0, z1 = a["de"], a["ate"], a["z0"], a["z1"]
    _objeto_de("contas_moldura", lambda bm: (
        _caixa_local(bm, P, de - 0.07, ate + 0.07, 0.0, 0.07, z1, z1 + 0.07),
        _caixa_local(bm, P, de - 0.07, ate + 0.07, 0.0, 0.07, z0 - 0.07, z0),
        _caixa_local(bm, P, de - 0.07, de, 0.0, 0.07, z0, z1),
        _caixa_local(bm, P, ate, ate + 0.07, 0.0, 0.07, z0, z1)), M["caixilho"])
    _objeto_de("contas_tabuas", lambda bm: _caixa_local(bm, P, de, ate, 0.0, 0.05, z0, z1), M["tabua"])
    linhas = 4
    pas = (z1 - z0) / (linhas + 0.6)

    def riscos(bm):
        for r in range(linhas):
            zc = z1 - pas * (r + 0.8)
            _caixa_local(bm, P, de + 0.1, ate - 0.1, 0.05, 0.062, zc - pas * 0.36, zc - pas * 0.36 + 0.025)
            u = de + 0.14
            k = 0
            while u < ate - 0.2:
                if k % 5 == 4:
                    _caixa_local(bm, P, u - 0.26, u + 0.02, 0.05, 0.065, zc - 0.015, zc + 0.015)
                else:
                    _caixa_local(bm, P, u, u + 0.025, 0.05, 0.065, zc - pas * 0.3, zc + pas * 0.3)
                u += 0.07 if k % 5 != 4 else 0.12
                k += 1
    _objeto_de("contas_riscos", riscos, M["marca"])


def _sino(a, bx0, bx1, by0, by1, M):
    """Sino de ferro na empena sul: mísula de tijolo, braço de ferro com escora e o sino pendurado."""
    P = _sistema("S", bx0, bx1, by0, by1)
    pos, z = a["pos"], a.get("altura", 6.5)
    nb = 0.55
    _objeto_de("sino_misula", lambda bm: (
        _caixa_local(bm, P, pos - 0.25, pos + 0.25, 0.0, 0.2, z - 0.55, z - 0.35),
        _caixa_local(bm, P, pos - 0.18, pos + 0.18, 0.0, 0.14, z - 0.35, z - 0.2)), M["arco"])
    _objeto_de("sino_braco", lambda bm: (
        _caixa_local(bm, P, pos - 0.06, pos + 0.06, 0.0, nb + 0.12, z, z + 0.1),
        _diagonal(bm, P(pos, 0.02, z - 0.22), P(pos, nb, z + 0.02), 0.07),
        _caixa_local(bm, P, pos - 0.1, pos + 0.1, nb - 0.05, nb + 0.12, z - 0.02, z + 0.12)), M["ferro"])

    def corpo(bm):
        res = bmesh.ops.create_cone(bm, cap_ends=True, segments=12, radius1=0.36, radius2=0.14, depth=0.55)
        c = P(pos, nb, z - 0.42)
        for v in res["verts"]:
            v.co = c + v.co
    _objeto_de("sino_corpo", corpo, M["ferro"], suave=True)
    _objeto_de("sino_badalo", lambda bm: _caixa_local(bm, P, pos - 0.04, pos + 0.04, nb - 0.04, nb + 0.04,
                                                       z - 0.82, z - 0.55), M["ferro"])
    xs = (P(pos - 0.4, 0, 0).x, P(pos + 0.4, 0, 0).x)
    return (min(xs), max(xs), by0 - nb - 0.4, by0)


# ----------------------------------------------------------------------------- construção

def _lista(x):
    if not x:
        return []
    return x if isinstance(x, list) else [x]


def _conferir_pegada(nome, ext, w, d):
    x0, x1, y0, y1 = ext
    e = 1e-3
    if x0 < -w / 2 - e or x1 > w / 2 + e or y0 < -d / 2 - e or y1 > d / 2 + e:
        raise RuntimeError("%s sai da pegada %.1f × %.1f m: x [%.2f, %.2f], y [%.2f, %.2f]"
                           % (nome, w, d, x0, x1, -y1, -y0))


def construir(p):
    """Monta o prédio e devolve os pontos em metros do jogo: {"luzN": [x, y, z], "fumacaN": …}."""
    if p.get("fuste"):      # R2-03: a Velha (chaminé morta); as casas não passam por aqui
        return _velha(p)
    if p.get("forno") == "camara":   # R5-03: forno de câmara em ruína
        return _forno_camara(p, _materiais(p), random.Random(p.get("semente", 3)))
    if p.get("forno"):      # R2-03: o forno morto
        return _forno_morto(p)
    if p.get("casca") or p.get("palicada") or p.get("palicada_canto"):   # R5-03
        rng = random.Random(p.get("semente", 3))
        M = _materiais(p)
        if p.get("casca"):
            return _casca(p, M, rng)
        return _palicada(p, M, rng) if p.get("palicada") else _palicada_canto(p, M, rng)
    rng = random.Random(p.get("semente", 3))
    w, d = p["largura"], p["profundidade"]
    corpo = p.get("corpo", [w, d, 0.0, 0.0])
    cw, cd = corpo[0], corpo[1]
    cdx, cdy = (corpo[2] if len(corpo) > 2 else 0.0), (corpo[3] if len(corpo) > 3 else 0.0)
    bx0, bx1 = cdx - cw / 2, cdx + cw / 2
    by0, by1 = -cdy - cd / 2, -cdy + cd / 2
    _conferir_pegada("o corpo", (bx0, bx1, by0, by1), w, d)
    parede, alto = p.get("parede", 2.7), p.get("telhado", 2.6)
    beiral = p.get("beiral", 0.3)
    cob = p.get("cobertura", "chapa")
    aguas = p.get("aguas", 1)
    fuligem = p.get("fuligem", 0.5)
    remendos = p.get("remendos", 0.5)
    ferrugem = p.get("ferrugem", 0.67)
    M = _materiais(p)
    if _usa_extras(p):
        _materiais_extra(M)
    mundo = {}

    if p.get("portao"):   # R5-02: o portão da paliçada (sem corpo)
        return _portao(p, M, rng)

    if p.get("galpao"):   # R2-02b: o forno de todos, galpão aberto (sem corpo de tijolo)
        g = p["galpao"]
        mundo.update(_galpao(g, w, d, p, M, rng, ferrugem, remendos))
        f = g["forno"]
        mundo["fumaca0"] = [round(f.get("x", 1.4), 3), round(f.get("y", 0.8), 3), round(f.get("topo", 6.9) + 0.15, 3)]
        return mundo

    if aguas == 1:
        t = Telhado("meia_agua", None, bx0, bx1, by0, by1, parede, alto, p.get("alto", "N"))
    else:
        t = Telhado("duas_aguas", p.get("cumeeira", "x"), bx0, bx1, by0, by1, parede, alto)

    # --- paredes de tijolo, base escura e empenas (o tijolo fecha até o telhado)
    r = 0.04
    _objeto_de("base", lambda bm: _bm_caixa(bm, bx0 - 0.03, bx1 + 0.03, by0 - 0.03, by1 + 0.03, 0.0, 0.32), M["base"])
    _objeto_de("paredes", lambda bm: _bm_caixa(bm, bx0, bx1, by0, by1, 0.32, parede), M["tijolo"])
    _objeto_de("empenas", lambda bm: _empenas(bm, t, bx0 + r, bx1 - r, by0 + r, by1 - r, parede, recuo=0.2),
               M["tijolo"])
    # empena de tijolo saliente: o oitão fecha rente à parede (sem recuo) nas faces visíveis
    _objeto_de("empenas_face", lambda bm: _empenas(bm, t, bx0, bx1, by0, by1, parede, recuo=0.05), M["tijolo"])
    _recozidos("recozidos", _faces_visiveis(bx0, bx1, by0, by1, t), 16 + 36 * fuligem, M, rng, fuligem)

    if p.get("friso_z"):   # R2-02b: cornija de tijolo escuro entre os andares (faces visíveis)
        fz = p["friso_z"]
        for face, comp in (("S", bx1 - bx0), ("E", by1 - by0)):
            Pf = _sistema(face, bx0, bx1, by0, by1)
            _objeto_de("friso_" + face, lambda bm, Pf=Pf, comp=comp: _caixa_local(bm, Pf, -0.02, comp + 0.02, -0.01, 0.07,
                                                                                  fz - 0.08, fz + 0.1), M["arco"])

    # --- aberturas
    k = 0
    for i, a in enumerate(p.get("aberturas", [])):
        v = _abertura(a, bx0, bx1, by0, by1, M, i)
        if v is not None and not a.get("apagada"):
            mundo["luz%d" % k] = [round(v.x, 3), round(-v.y, 3), round(v.z, 3)]
            k += 1

    # --- telhado
    if cob == "lousa":
        _telhado("telhado", t, beiral, 0.08, rng, M["lousa"], ondula=0.006, fiadas=0.03,
                 cursos=int(alto / 0.2), n=(60, 48), suave=False)
        if aguas == 2:   # cumeeira de chapa dobrada (ferrugem)
            z = t.parede + t.alto + 0.06
            if t.cum == "x":
                fn = lambda bm: _bm_caixa(bm, bx0 - beiral, bx1 + beiral, t.cy - 0.14, t.cy + 0.14, z - 0.05, z + 0.05)
            else:
                fn = lambda bm: _bm_caixa(bm, t.cx - 0.14, t.cx + 0.14, by0 - beiral, by1 + beiral, z - 0.05, z + 0.05)
            _objeto_de("cumeeira", fn, M["ferr"])
    else:
        _telhado_chapa("telhado", t, beiral, p.get("beiral_alto", 0.05), M, rng, ferrugem, remendos)

    # --- chaminés curtas de tijolo
    chs = list(p.get("chamines", []))
    if p.get("chamine"):
        chs.append(p["chamine"])
    for i, ch in enumerate(chs):
        cx, cy = ch.get("x", 0.0), -ch.get("y", 0.0)
        topo = t.z(cx, cy) + ch.get("acima", 0.8)
        _objeto_de("chamine%d" % i, lambda bm, cx=cx, cy=cy, topo=topo: (
            _bm_caixa(bm, cx - 0.3, cx + 0.3, cy - 0.3, cy + 0.3, parede - 0.5, topo),
            _bm_caixa(bm, cx - 0.36, cx + 0.36, cy - 0.36, cy + 0.36, topo - 0.15, topo - 0.04)), M["tijolo"])
        _objeto_de("chamine%d_boca" % i, lambda bm, cx=cx, cy=cy, topo=topo:
                   _bm_caixa(bm, cx - 0.2, cx + 0.2, cy - 0.2, cy + 0.2, topo - 0.04, topo + 0.01), M["recozido"])
        geo.vazio("ponto.fumaca%d" % i, local=(cx, cy, topo + 0.1))
        mundo["fumaca%d" % i] = [round(cx, 3), round(-cy, 3), round(topo + 0.15, 3)]

    # --- chapa pregada na parede (remendo)
    if remendos > 0:
        S = _sistema("S", bx0, bx1, by0, by1)
        E = _sistema("E", bx0, bx1, by0, by1)
        for i in range(int(round(remendos * 2))):
            P, comp = (S, bx1 - bx0) if i % 2 == 0 else (E, by1 - by0)
            ocup = [(a["pos"] - 0.8, a["pos"] + 0.8) for a in p.get("aberturas", [])
                    if a["face"] == ("S" if i % 2 == 0 else "E")]
            for _ in range(12):
                u0 = rng.uniform(0.2, comp - 1.1)
                if all(u0 + 0.8 < a or u0 > b for a, b in ocup):
                    break
            z0 = rng.uniform(0.45, 0.9)
            _parede_chapa("remendo_parede%d" % i, P, u0, u0 + rng.uniform(0.6, 0.9), z0, z0 + rng.uniform(0.7, 1.1),
                          M, rng)

    # --- a fundição velha e os acréscimos (tudo dentro da pegada)
    for i, f in enumerate(_lista(p.get("fundicao"))):
        if f["tipo"] == "contraforte":
            ext = _contrafortes(f, bx0, bx1, by0, by1, M, rng, parede)
        else:
            ext = _fundicao(f, w, d, M, rng, i)
        _conferir_pegada("a fundição (%s)" % f["tipo"], ext, w, d)
    for a in _lista(p.get("acrescimos")):
        tipo = a["tipo"]
        if tipo == "puxado":
            ext = _puxado(a, bx0, bx1, by0, by1, M, rng, ferrugem, remendos)
        elif tipo == "escada":
            ext = _escada(a, bx0, bx1, by0, by1, M)
        elif tipo == "alpendre":
            ext = _alpendre(a, bx0, bx1, by0, by1, M, rng, ferrugem, remendos)
        elif tipo == "bacia":
            _bacia(a, bx0, bx1, by0, by1, M)
            continue
        elif tipo == "sacada":
            ext = _sacada(a, bx0, bx1, by0, by1, M)
        elif tipo == "cadinho":
            _cadinho_placa(a, bx0, bx1, by0, by1, M)
            continue
        elif tipo == "lanterna":
            v = _lanterna(a, bx0, bx1, by0, by1, M)
            mundo["luz%d" % k] = [round(v.x, 3), round(-v.y, 3), round(v.z, 3)]
            k += 1
            continue
        elif tipo == "sacos":
            _sacos(a, bx0, bx1, by0, by1, M, rng)
            continue
        elif tipo == "painel":
            _painel(a, bx0, bx1, by0, by1, M)
            continue
        elif tipo == "bandeira":
            _bandeira(a, bx0, bx1, by0, by1, M)
            continue
        elif tipo == "balcao":
            ext = _balcao(a, bx0, bx1, by0, by1, M, rng, ferrugem)
        elif tipo == "tabua_contas":
            _tabua_contas(a, bx0, bx1, by0, by1, M)
            continue
        elif tipo == "sino":
            ext = _sino(a, bx0, bx1, by0, by1, M)
        else:
            raise RuntimeError("acréscimo desconhecido: " + tipo)
        _conferir_pegada("o acréscimo (%s)" % tipo, ext, w, d)
    return mundo
