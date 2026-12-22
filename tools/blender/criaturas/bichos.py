"""Bichos de terreiro e de rua (D-215): aves (galinha, galo, pintinho, pombo, corvo) com esqueleto
próprio, e gato, ovelha e cão sobre o quadrúpede de criaturas/lobo.py. Só enfeitam a cena.

Mesmas convenções do lobo: olha para +X, medidas em metros, tudo um pouco maior e mais grosso que o
real, porque o detalhe fino some a 32 px por metro.
"""
import math

import bpy

from criaturas import lobo
from kit_humano.corpo import _bola, _tubo, ponto
from nucleo import camera, geo, materiais


class Ave:
    def __init__(self, p):
        self.k = p.get("tamanho", 1.0)
        self.p = p
        self.j = {}


def _j(c, nome, pai, local):
    v = geo.vazio(nome, pai=pai, local=tuple(x * c.k for x in local))
    v.rotation_mode = "XYZ"
    c.j[nome] = v
    return v


ALTURA = 0.27      # do chão ao meio do corpo


def montar_ave(p):
    c = Ave(p)
    k = c.k
    rp = p.get("rampas", {})
    mat = lambda nome, rampa, **kw: materiais.material(nome, rp.get(nome, rampa), **{"k": 0.3, "oa": 0.7, **kw})
    pena = mat("pena", "ferrugem", ruido=50.0, luz_min=0.12)
    asa = mat("asa", rp.get("pena", "ferrugem"), ruido=60.0)
    rabo = mat("rabo", "couro")
    gola = mat("gola", rp.get("pena", "ferrugem"), ruido=60.0, luz_min=0.12)
    bico = mat("bico", "latao", k=0.0)
    perna = mat("perna", "latao", k=0.0, oa=0.4)
    r = _j(c, "raiz", camera.raiz(), (0, 0, 0))
    corpo = _j(c, "corpo", r, (0, 0, ALTURA))
    pesc = _j(c, "pescoco", corpo, (0.12, 0, 0.05))
    cab = _j(c, "cabeca", pesc, (0.05, 0, p.get("pescoco", 0.15)))
    cauda = _j(c, "cauda", corpo, (-0.16, 0, 0.05))
    gordo = p.get("gordo", 1.0)
    lobo._lathe("tronco", [(-0.20 * k, 0.035 * k, 0.035 * k, 0.05 * k), (-0.11 * k, 0.095 * k * gordo, 0.095 * k * gordo, 0.015 * k),
                           (0.02 * k, 0.125 * k * gordo, 0.130 * k * gordo, -0.01 * k), (0.12 * k, 0.095 * k * gordo, 0.110 * k * gordo, 0.01 * k),
                           (0.18 * k, 0.045 * k, 0.055 * k, 0.03 * k)], pena, corpo, segs=12)
    alt = p.get("pescoco", 0.15)
    lobo_pesc = _tubo("pescoco", (alt + 0.05) * k, 0.048 * k, 0.085 * k, gola, pesc, z0=alt * k, sub=1)
    lobo_pesc.rotation_euler.y = 0.30
    _bola("cranio", 0.062 * k * p.get("cabeca", 1.0), gola, cab, centro=(0.01 * k, 0, 0.01 * k), sub=1)
    # o bico: um cone curto para a frente
    b = _tubo("bico", 0.075 * k * p.get("bico", 1.0), 0.030 * k, 0.006 * k, bico, cab, sub=0)
    b.location = (0.055 * k, 0, 0.005 * k)
    b.rotation_euler.y = -math.pi / 2 + 0.2
    if p.get("crista"):
        crista = mat("crista", "tecido_vermelho", k=0.0, luz_min=0.4)
        t = p["crista"]
        for i, (x, z) in enumerate(((0.045, 0.062), (0.01, 0.080), (-0.03, 0.068))):
            _bola("crista%d" % i, 0.030 * k * t, crista, cab, centro=(x * k, 0, z * k), escala=(0.9, 0.55, 1.2), sub=0, segs=8)
        _bola("barbela", 0.026 * k * t, crista, cab, centro=(0.055 * k, 0, -0.050 * k), escala=(0.8, 0.7, 1.3), sub=0, segs=8)
    for lado, s in (("e", 1), ("d", -1)):
        a = _j(c, "asa_" + lado, corpo, (0.05, s * 0.10 * gordo, 0.05))
        _bola("asa_fechada_" + lado, 0.11 * k, asa, a, centro=(-0.07 * k, s * 0.012 * k, -0.03 * k), escala=(1.25, 0.32, 0.72), sub=1)
        v = _j(c, "voo_" + lado, corpo, (0.04, s * 0.06, 0.07))
        _bola("asa_aberta_" + lado, 0.17 * k, asa, v, centro=(-0.03 * k, s * 0.17 * k, 0), escala=(0.62, 1.15, 0.12), sub=1)
        pe = _j(c, "perna_" + lado, corpo, (-0.005, s * 0.055, -0.07))
        comp = (ALTURA - 0.07) * k
        _tubo("canela_" + lado, comp, 0.022 * k, 0.016 * k, perna, pe, sub=0, segmentos=6)
        _bola("pe_" + lado, 0.034 * k, perna, pe, centro=(0.02 * k, 0, -comp + 0.012 * k), escala=(1.5, 1.0, 0.35), sub=0, segs=8)
        ponto("olho_" + lado, cab, (0.035 * k, s * 0.052 * k, 0.02 * k), frente=(1, s * 0.8, 0))
    if p.get("cauda") == "galo":      # foice: três penas em arco
        for i, (inc, t) in enumerate(((0.55, 1.0), (0.95, 1.15), (1.35, 0.95))):
            ob = _bola("foice%d" % i, 0.13 * k * t, rabo, cauda, centro=(-0.11 * k * t, 0, 0), escala=(1.0, 0.22, 0.30), sub=1)
            ob.rotation_euler.y = inc
    elif p.get("cauda") == "reta":    # pombo e corvo
        _bola("leque", 0.11 * k, rabo, cauda, centro=(-0.08 * k, 0, -0.03 * k), escala=(1.25, 0.60, 0.20), sub=1)
    elif p.get("cauda") != "nada":    # galinha: leque em pé
        ob = _bola("leque", 0.10 * k, rabo, cauda, centro=(-0.06 * k, 0, 0.02 * k), escala=(1.1, 0.35, 0.75), sub=1)
        ob.rotation_euler.y = 0.75
    return c


def _repouso_ave(c, voando=False):
    for v in c.j.values():
        v.rotation_euler = (0.0, 0.0, 0.0)
    c.j["corpo"].location = (0.0, 0.0, ALTURA * c.k)
    c.j["pescoco"].location = (0.12 * c.k, 0.0, 0.05 * c.k)
    for lado in ("e", "d"):
        c.j["perna_" + lado].scale = (1, 1, 1)
        c.j["voo_" + lado].scale = (1, 1, 1) if voando else (0.001,) * 3
        c.j["asa_" + lado].scale = (0.001,) * 3 if voando else (1, 1, 1)


def ave_parado(c, t, p):
    _repouso_ave(c)
    # a cabeça vira aos trancos, como ave: três posições por ciclo
    c.j["pescoco"].rotation_euler.z = (0.0, 0.0, 0.55, 0.55, 0.0, -0.5, -0.5, 0.0)[int(t * 8) % 8]


def ave_ciscar(c, t, p):
    """Bica o chão três vezes e levanta a cabeça para olhar."""
    _repouso_ave(c)
    g = (0.0, 0.7, 1.0, 0.75, 1.0, 0.75, 1.0, 0.4)[int(t * 8) % 8]
    c.j["corpo"].rotation_euler.y = 0.42 * g
    c.j["pescoco"].rotation_euler.y = 1.25 * g
    c.j["cabeca"].rotation_euler.y = 0.25 * g
    for lado in ("e", "d"):
        c.j["perna_" + lado].rotation_euler.y = -0.42 * g


def ave_andar(c, t, p):
    _repouso_ave(c)
    A = math.asin(min(0.9, p.get("passada", 0.4) / 4 / 0.2))
    for lado, fase in (("e", 0.0), ("d", 0.5)):
        u = (t + fase) % 1.0
        giro = -A + 4 * A * u if u < 0.5 else A - 4 * A * (u - 0.5)
        c.j["perna_" + lado].rotation_euler.y = giro
        c.j["perna_" + lado].scale.z = 1.0 if u < 0.5 else 1.0 - 0.25 * math.sin(math.pi * (u - 0.5) * 2)
    f = 4 * math.pi * t
    c.j["corpo"].rotation_euler.x = 0.06 * math.sin(2 * math.pi * t)
    c.j["pescoco"].rotation_euler.y = 0.16 * math.sin(f)        # a cabeça vai e volta a cada passo


def ave_correr(c, t, p):
    ave_andar(c, t, p)
    c.j["corpo"].rotation_euler.y = 0.18
    c.j["pescoco"].rotation_euler.y = 0.45
    b = math.sin(4 * math.pi * t)
    for lado, s in (("e", 1), ("d", -1)):       # corre de asa meio aberta, batendo
        c.j["voo_" + lado].scale = (0.7,) * 3
        c.j["voo_" + lado].rotation_euler.x = s * (0.15 + 0.55 * b)


def ave_voar(c, t, p):
    _repouso_ave(c, voando=True)
    b = math.sin(2 * math.pi * t)
    c.j["corpo"].rotation_euler.y = -0.12
    for lado, s in (("e", 1), ("d", -1)):
        c.j["voo_" + lado].rotation_euler.x = s * (0.15 + 0.85 * b)
        c.j["perna_" + lado].rotation_euler.y = 1.2


def ave_deitado(c, t, p):
    """No ninho: corpo no chão, cabeça encolhida."""
    _repouso_ave(c)
    c.j["corpo"].location.z = (0.12 + 0.004 * math.sin(2 * math.pi * t)) * c.k
    c.j["pescoco"].location = (0.08 * c.k, 0, 0.0)
    for lado in ("e", "d"):
        c.j["perna_" + lado].rotation_euler.y = -1.45
    c.j["pescoco"].rotation_euler.y = -0.35


AVE = {"parado": ave_parado, "ciscar": ave_ciscar, "andar": ave_andar, "correr": ave_correr,
       "voar": ave_voar, "deitado": ave_deitado}


# ------------------------------------------------------------------ gato, ovelha e cão (rig do lobo)

def _escalar(prefixos, fator):
    for ob in bpy.data.objects:
        if ob.type == "MESH" and ob.name.startswith(tuple(prefixos)):
            ob.scale = fator if isinstance(fator, tuple) else (fator,) * 3


def montar_quadrupede(p):
    c = lobo.montar(p)
    c.especie = p["especie"]
    k = c.k
    if c.especie == "gato":
        _escalar(("focinho", "nariz", "mandibula"), (0.42, 0.9, 0.9))
        _escalar(("colar",), 0.45)
        _escalar(("orelha_",), (1.25, 1.25, 1.15))
        _escalar(("cauda1", "cauda2"), (1.35, 0.55, 0.55))
        # corpo curto, cabeça grande e baixa: é o que separa um gato de uma doninha a 20 px
        _escalar(("tronco", "sela", "barriga"), (0.74, 1.0, 0.95))
        c.j["peito"].location.x *= 0.74
        c.j["cabeca"].location = (0.13 * k, 0, 0.085 * k)
        c.j["cabeca"].scale = (1.55,) * 3
        c.j["pescoco"].scale = (0.9, 0.8, 0.8)
    elif c.especie == "cao":      # vira-lata: tronco curto, focinho curto, rabo fino para cima
        _escalar(("focinho", "nariz", "mandibula"), (0.68, 1.1, 1.1))
        _escalar(("tronco", "sela", "barriga"), (0.80, 1.0, 1.0))
        _escalar(("cauda1", "cauda2"), (0.85, 0.6, 0.6))
        c.j["peito"].location.x *= 0.80
        c.j["cabeca"].scale = (1.3,) * 3
        _escalar(("orelha_",), (1.2, 1.2, 1.0))
    elif c.especie == "ovelha":
        rp = p.get("rampas", {})
        la = materiais.material("la", rp.get("la", "linho"), k=0.45, ruido=26.0, oa=0.8, luz_min=0.10)
        for i, (x, y, z, r) in enumerate(((-0.02, 0, 0.04, 0.20), (0.16, 0, 0.05, 0.235), (0.36, 0, 0.03, 0.245), (0.54, 0, 0.04, 0.22),
                                          (0.05, 0.08, -0.03, 0.17), (0.05, -0.08, -0.03, 0.17), (0.28, 0.10, -0.05, 0.18),
                                          (0.28, -0.10, -0.05, 0.18), (0.50, 0.08, -0.04, 0.17), (0.50, -0.08, -0.04, 0.17))):
            _bola("la%d" % i, r * k, la, c.j["tronco"], centro=(x * k, y * k, z * k), sub=1)
        _bola("la_nuca", 0.078 * k, la, c.j["cabeca"], centro=(-0.02 * k, 0, 0.075 * k), sub=1)
        # de costas é só lã: as orelhas escuras para os lados e o rabo é que dizem que é ovelha
        escura = materiais.material("orelha_la", rp.get("pelo", "tecido_marrom"), k=0.2, oa=0.5)
        for s_ in (1, -1):
            ob = _bola("orelhao%d" % s_, 0.085 * k, escura, c.j["cabeca"], centro=(-0.01 * k, s_ * 0.135 * k, 0.045 * k),
                       escala=(0.55, 1.25, 0.42), sub=1)
            ob.rotation_euler.x = -0.25 * s_
        _bola("rabicho", 0.075 * k, la, c.j["tronco"], centro=(-0.215 * k, 0, -0.03 * k), escala=(0.8, 0.8, 1.5), sub=1)
        _escalar(("cranio", "bochecha"), 1.25)
        _bola("la_pesc", 0.150 * k, la, c.j["pescoco"], centro=(0.05 * k, 0, 0.03 * k), escala=(1.15, 1, 1), sub=1)
        _escalar(("colar",), 0.6)
        _escalar(("focinho", "nariz", "mandibula"), (0.78, 1.15, 1.15))
        _escalar(("cauda1",), 0.75)
        _escalar(("cauda2",), 0.001)
        _escalar(("orelha_e", "orelha_d"), 0.001)
    return c


def _acerto(c):
    """O que muda em toda pose: o rabo de cada espécie."""
    if c.especie == "gato":
        c.j["cauda1"].rotation_euler.y = math.radians(38)
        c.j["cauda2"].rotation_euler.y = math.radians(32)
    elif c.especie == "cao":
        c.j["cauda1"].rotation_euler.y = math.radians(42)
        c.j["cauda1"].rotation_euler.z = 0.25
    elif c.especie == "ovelha":
        c.j["cauda1"].rotation_euler.y = math.radians(-70)


def _quad(ciclo):
    def f(c, t, p):
        ciclo(c, t, p)
        if ciclo is not lobo.deitado:
            _acerto(c)
            if c.especie == "gato" and ciclo is lobo.parado:
                c.j["cauda2"].rotation_euler.z = 0.5 * math.sin(2 * math.pi * t)
    return f


def quad_sentado(c, t, p):
    """Sentado nas patas de trás (gato e cão): anca no chão, peito em pé, o rabo se mexe."""
    lobo.pose_repouso(c)
    k = c.k
    ang = 0.72
    c.j["quadril"].location.z = 0.17 * k
    c.j["quadril"].location.x = -0.28 * k
    c.j["quadril"].rotation_euler.y = -ang
    c.j["pescoco"].rotation_euler.y = 0.45 * ang
    c.j["cabeca"].rotation_euler.y = 0.55 * ang
    c.j["cabeca"].rotation_euler.z = 0.35 * math.sin(2 * math.pi * t)
    for lado in ("e", "d"):
        lobo.perna_frente(c, lado, ang, 0.0)
        c.j["coxa_" + lado].rotation_euler.y = ang - 1.25
        c.j["canela_" + lado].rotation_euler.y = 2.25
        c.j["jarrete_" + lado].rotation_euler.y = -2.45
        c.j["pata_t_" + lado].rotation_euler.y = 1.40
    c.j["cauda1"].rotation_euler.y = ang - 0.15
    c.j["cauda1"].rotation_euler.z = 0.55 + 0.25 * math.sin(4 * math.pi * t)
    c.j["cauda2"].rotation_euler.z = 0.5


def quad_pastar(c, t, p):
    """Cabeça no chão, mastigando."""
    lobo.pose_repouso(c)
    _acerto(c)
    f = 2 * math.pi * t
    c.j["peito"].rotation_euler.y = 0.32
    c.j["pescoco"].rotation_euler.y = 1.50
    c.j["cabeca"].rotation_euler.y = -0.45 + 0.08 * math.sin(2 * f)
    c.j["cabeca"].rotation_euler.z = 0.12 * math.sin(f)
    for lado in ("e", "d"):
        lobo.perna_frente(c, lado, -0.22, 0.0)


QUAD = {"parado": _quad(lobo.parado), "andar": _quad(lobo.andar), "correr": _quad(lobo.correr),
        "deitado": _quad(lobo.deitado), "sentado": quad_sentado, "pastar": quad_pastar}


# ------------------------------------------------------------------ rato

def montar_rato(p):
    """Pequeno demais para um esqueleto de verdade: corpo, cabeça, rabo comprido e quatro patinhas."""
    c = Ave(p)
    k = c.k
    rp = p.get("rampas", {})
    pelo = materiais.material("pelo_rato", rp.get("pelo", "tecido_marrom"), k=0.35, ruido=60.0, oa=0.7, luz_min=0.10)
    pele = materiais.material("pele_rato", rp.get("pele", "tijolo"), k=0.0, oa=0.4, luz_min=0.25)
    r = _j(c, "raiz", camera.raiz(), (0, 0, 0))
    corpo = _j(c, "corpo", r, (0, 0, 0.085))
    cab = _j(c, "cabeca", corpo, (0.13, 0, 0.015))
    r1 = _j(c, "rabo1", corpo, (-0.15, 0, -0.015))
    r2 = _j(c, "rabo2", r1, (-0.14, 0, 0))
    _bola("tronco", 0.105 * k, pelo, corpo, centro=(-0.03 * k, 0, 0), escala=(1.45, 0.86, 0.80), sub=1)
    _bola("cranio", 0.064 * k, pelo, cab, centro=(0.015 * k, 0, 0), escala=(1.25, 0.9, 0.9), sub=1)
    _bola("focinho", 0.034 * k, pele, cab, centro=(0.088 * k, 0, -0.012 * k), sub=0, segs=8)
    for lado, s_ in (("e", 1), ("d", -1)):
        _bola("orelha_" + lado, 0.036 * k, pele, cab, centro=(-0.015 * k, s_ * 0.048 * k, 0.050 * k), escala=(0.5, 1, 1), sub=0, segs=8)
        ponto("olho_" + lado, cab, (0.055 * k, s_ * 0.040 * k, 0.020 * k), frente=(1, s_ * 0.8, 0))
        for par, x in (("f", 0.075), ("t", -0.095)):
            pe = _j(c, "pata_%s_%s" % (par, lado), corpo, (x, s_ * 0.055, -0.035))
            _bola("pe_%s_%s" % (par, lado), 0.026 * k, pele, pe, centro=(0.012 * k, 0, -0.036 * k), escala=(1.4, 0.9, 0.7), sub=0, segs=8)
    for i_, j_ in enumerate((r1, r2)):
        ob = _tubo("rabo_%d" % i_, 0.15 * k, 0.020 * k - 0.006 * k * i_, 0.013 * k - 0.005 * k * i_, pele, j_, sub=0, segmentos=6)
        ob.rotation_euler.y = math.pi / 2
    return c


def _rato_base(c):
    for v in c.j.values():
        v.rotation_euler = (0.0, 0.0, 0.0)
    c.j["corpo"].location = (0.0, 0.0, 0.085 * c.k)


def rato_parado(c, t, p):
    """Fareja: a cabeça sobe e treme, o rabo desenha no chão."""
    _rato_base(c)
    f = 2 * math.pi * t
    c.j["cabeca"].rotation_euler.y = -0.25 - 0.15 * math.sin(2 * f)
    c.j["cabeca"].rotation_euler.z = 0.4 * math.sin(f)
    c.j["rabo1"].rotation_euler.z = 0.35 + 0.15 * math.sin(f)
    c.j["rabo2"].rotation_euler.z = 0.5 + 0.2 * math.sin(f)


def rato_andar(c, t, p):
    _rato_base(c)
    f = 2 * math.pi * t
    c.j["corpo"].location.z += 0.012 * c.k * abs(math.sin(f))
    for par, fase in (("f_e", 0), ("t_d", 0), ("f_d", 0.5), ("t_e", 0.5)):
        c.j["pata_" + par].rotation_euler.y = 0.75 * math.sin(f + 2 * math.pi * fase)
    c.j["rabo1"].rotation_euler.z = 0.30 * math.sin(f)
    c.j["rabo2"].rotation_euler.z = -0.40 * math.sin(f)


RATO = {"parado": rato_parado, "andar": rato_andar, "correr": rato_andar}


def montar(p):
    if p["especie"] == "rato":
        return montar_rato(p)
    return montar_ave(p) if p["especie"] == "ave" else montar_quadrupede(p)


def ciclos(p):
    return {"ave": AVE, "rato": RATO}.get(p["especie"], QUAD)
