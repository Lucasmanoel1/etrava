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


def _parede_chapa(nome, P, u0, u1, z0, z1, M, rng, topo=None):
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
    _objeto_solto(nome, construir, _chapa_material(M, rng, 0.75), rng, giro=0.0)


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
    R0, esp = 2.2, 0.42          # raio do tambor e espessura da parede
    zp, zc, hc = 0.25, 1.5, 2.1   # laje, topo do tambor, altura da cúpula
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
    _objeto_de("forno_trilho", lambda bm: _diagonal(bm, pol(bocas[1][0] + 0.2, R0 + 0.5, 0.3),
                                                    pol(bocas[1][0] + 0.55, R0 + 0.15, 1.1), 0.08), M["trilho"])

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
    _conferir_pegada("o forno morto", (-2.9, 2.9, -2.4, 2.4), w, d)
    return {}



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
    if p.get("forno"):      # R2-03: o forno morto
        return _forno_morto(p)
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
    mundo = {}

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
        else:
            raise RuntimeError("acréscimo desconhecido: " + tipo)
        _conferir_pegada("o acréscimo (%s)" % tipo, ext, w, d)
    return mundo
