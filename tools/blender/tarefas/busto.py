"""Busto para retrato de NPC (F4-09): monta o corpo pelo kit_humano, vira a cabeça em três-quartos,
enquadra cabeça e ombros com câmera quase ortográfica e fotografa os passes a e b (iguais aos do
sprite). Quem pixeliza e compõe o fundo é `etrava.tools.art.pixel.RetratoBlender`.

Não é um tipo de `renderArt` (a ficha em tools/blender/retratos/ não tem `tipo`). Uso:
    gradlew renderRetrato -Pnpc=fn_supervisor
O trabalho chega por entrada.py com tipo "busto" (o despacho é pelo nome do módulo).
"""
import math

import bpy
from mathutils import Vector

from kit_humano import corpo as cp
from kit_humano import roupa as rp
from nucleo import camera, materiais, render


def _mat(nome, rampa, **kw):
    return materiais.material(nome, rampa, k=kw.pop("k", 0.0), oa=kw.pop("oa", 0.9), **kw)


def _rosto(c, r):
    """Olhos, sobrancelhas, boca, nariz e bigode: o sprite não precisa deles, o retrato sim."""
    hc, k, cab = c.cabeca, c.k, c.j["cabeca"]
    cor_olho = r.get("olho", {})
    ab = cor_olho.get("abertura", 1.0)
    pele_m = bpy.data.materials["pele"]
    branco = _mat("olho_branco", "la_crua", tons=[3, 4], luz_min=0.5)
    iris = _mat("olho_iris", "quase_preto", luz_min=0.0, linhas=False)
    boca_m = _mat("boca", "pele_clara", tons=[0, 1], luz_min=0.0, linhas=False)
    sob = r.get("sobrancelha", {})
    sob_m = _mat("sobrancelha", sob.get("rampa", "cabelo_grisalho"), k=0.1, luz_min=0.0)
    for s in (1, -1):
        # cavidade (sombra funda) e o globo por cima
        cp._bola("orbita_%d" % s, hc * 0.105, boca_m, cab, centro=(hc * 0.375, s * hc * 0.165, hc * 0.535),
                 escala=(0.40, 1.15, 0.80 * ab), sub=0, segs=8)
        cp._bola("olho_br_%d" % s, hc * 0.078, branco, cab, centro=(hc * 0.395, s * hc * 0.165, hc * 0.535),
                 escala=(0.40, 1.15, 0.70 * ab), sub=0, segs=8)
        # a íris olha um pouco para dentro (para a câmera, que está à frente do rosto virado)
        dy = -s * hc * 0.012 + (-cor_olho.get("olhar", 0.3) * hc * 0.025)
        cp._bola("olho_iris_%d" % s, hc * 0.042, iris, cab, centro=(hc * 0.425, s * hc * 0.165 + dy, hc * 0.535),
                 escala=(0.30, 1.0, 0.95 * ab), sub=0, segs=8)
        # sobrancelha: barra pesada, mais alta na ponta de fora
        inc = sob.get("inclinacao", 0.1)
        ob = cp._bola("sobrancelha_%d" % s, hc * 0.062, sob_m, cab,
                      centro=(hc * 0.395, s * hc * 0.175, hc * 0.625), escala=(0.55, 2.0, 0.40), sub=0, segs=8)
        ob.rotation_euler = (s * inc * 1.0, 0.0, 0.0)
        # pálpebra superior: uma pele escura por cima do globo dá o olhar de quem examina
        cp._bola("palpebra_%d" % s, hc * 0.074, pele_m, cab, centro=(hc * 0.398, s * hc * 0.165, hc * 0.568),
                 escala=(0.42, 1.2, 0.30), sub=0, segs=8)
    # nariz de verdade: dorso + ponta + asas (o do kit é só uma bolinha)
    cp._bola("nariz_dorso", hc * 0.075, pele_m, cab, centro=(hc * 0.405, 0, hc * 0.47), escala=(0.80, 0.55, 1.5),
             sub=1, segs=8)
    cp._bola("nariz_ponta", hc * 0.062, pele_m, cab, centro=(hc * 0.47, 0, hc * 0.385), escala=(0.85, 0.85, 0.85),
             sub=1, segs=8)
    for s in (1, -1):
        cp._bola("nariz_asa_%d" % s, hc * 0.036, pele_m, cab, centro=(hc * 0.435, s * hc * 0.052, hc * 0.37),
                 escala=(0.8, 0.8, 0.8), sub=0, segs=6)
    # boca: fenda fina sob o bigode
    cp._bola("boca", hc * 0.075, boca_m, cab, centro=(hc * 0.405, 0, hc * 0.215), escala=(0.25, 1.9, 0.22), sub=0, segs=8)
    # queixo marcado e maçãs
    cp._bola("queixo", hc * 0.10, pele_m, cab, centro=(hc * 0.36, 0, hc * 0.10), escala=(0.85, 1.0, 0.8), sub=1, segs=8)
    for s in (1, -1):
        cp._bola("maca_%d" % s, hc * 0.10, pele_m, cab, centro=(hc * 0.30, s * hc * 0.25, hc * 0.40), escala=(0.7, 0.9, 0.9),
                 sub=1, segs=8)
    # bigode largo, caído nas pontas
    bg = r.get("bigode")
    if bg:
        bm = _mat("bigode", bg.get("rampa", "cabelo_grisalho"), k=0.15, luz_min=0.0)
        L = bg.get("largura", 1.0)
        for s in (1, -1):
            cp._bola("bigode_%d" % s, hc * 0.095, bm, cab, centro=(hc * 0.415, s * hc * 0.105 * L, hc * 0.285),
                     escala=(0.55, 1.35 * L, 0.55), sub=1, segs=8)
            cp._bola("bigode_ponta_%d" % s, hc * 0.055, bm, cab, centro=(hc * 0.39, s * hc * 0.20 * L, hc * 0.245),
                     escala=(0.6, 0.9, 1.4), sub=0, segs=6)
    if r.get("costeleta"):
        bm = bpy.data.materials.get("bigode") or _mat("bigode", "cabelo_grisalho", k=0.15, luz_min=0.0)
        for s in (1, -1):
            cp._bola("costeleta_%d" % s, hc * 0.10, bm, cab, centro=(hc * 0.12, s * hc * 0.385, hc * 0.50),
                     escala=(0.45, 0.35, 1.2), sub=0, segs=6)
    # corrente do relógio em arco no peito (a do sprite fica abaixo do enquadramento)
    co = r.get("corrente")
    if co:
        cm = _mat("corrente_busto", co.get("rampa", "latao"), k=0.1, luz_min=0.2)
        T = c.tronco
        n = 10
        for i in range(n + 1):
            f = i / n
            y = (co["y0"] + (co["y1"] - co["y0"]) * f) * k
            z = T * (co["z0"] + (co["z1"] - co["z0"]) * f - 0.10 * math.sin(math.pi * f))
            cp._bola("elo_%d" % i, 0.017 * k, cm, c.j["tronco"], centro=(0.1255 * k, y, z), sub=0, segs=6)
        cp._bola("botao_a", 0.014 * k, cm, c.j["tronco"], centro=(0.126 * k, co["y0"] * k, T * co["z0"] + 0.0),
                 sub=0, segs=6)
        cp._bola("botao_b", 0.012 * k, cm, c.j["tronco"], centro=(0.121 * k, 0.0, T * 0.84), sub=0, segs=6)
        # a faixa do chapéu
    # colarinho da camisa: fecha o pescoço fino do kit e dá a faixa clara sob o queixo
    cam_m = bpy.data.materials.get("camisa")
    if cam_m is not None:
        cp._tubo("colarinho", 0.055 * k, 0.062 * k, 0.074 * k, cam_m, c.j["pescoco"], z0=0.005 * k, sub=0, segmentos=14)
    # faixa do chapéu alto
    chapeu = [x for x in bpy.data.objects if x.name.startswith("chapeu_copa")]
    if chapeu:
        fm = _mat("faixa_chapeu", "ferro", tons=[1, 2], k=0.05, luz_min=0.1)
        cp._tubo("faixa_chapeu", 0.045 * k, hc * 0.452, hc * 0.452, fm, cab, z0=hc * 0.80 + 0.07 * k, sub=0, segmentos=20)


def executar(t):
    materiais.pasta_texturas(t["texturas"])
    b = t["busto"]
    ss = b.get("render", {}).get("ss", 6)
    L, A = 96, 128
    s = bpy.context.scene
    s.render.resolution_x, s.render.resolution_y = L * ss, A * ss
    cam_c = b.get("camera", {})
    dist = cam_c.get("distancia", 6.0)
    camera.DISTANCIA = dist                       # o passe de profundidade se mede em torno da câmera
    camera.raiz().scale = (1.0, 1.0, 1.0)         # sem a correção vertical do isométrico
    ficha = t["ficha"]
    ficha.setdefault("corpo", {}).update(b.get("corpo_extra", {}))   # o rosto grande pode pedir cabeça maior
    c = cp.montar(ficha)
    c.curvatura = 0.0
    pose = b.get("pose", {})
    c.j["raiz"].rotation_euler = (0.0, 0.0, math.radians(pose.get("giro", 30)))
    c.j["cabeca"].rotation_euler = (0.0, math.radians(-pose.get("queixo", 0)), math.radians(pose.get("cabeca_giro", 0)))
    c.j["pescoco"].rotation_euler = (math.radians(pose.get("cabeca_inclina", 0)), 0.0, 0.0)
    # a pele do sprite pisa a luz mínima em 0,45 (some o volume a 48 px); no retrato o rosto precisa de sombra
    pl = b.get("pele", {})
    materiais.ajustar("pele", luz_min=pl.get("luz_min", 0.08), oa=pl.get("oa", 1.0), k=pl.get("k", 0.0))
    _rosto(c, b.get("rosto", {}))
    from kit_humano import pele
    pele.atualizar(c)

    # câmera: quase ortográfica (lente longa), um pouco acima, olhando o centro do busto
    alt = cam_c.get("altura_visivel", 0.95)
    zc = cam_c.get("centro_z", 1.5)
    sub = math.radians(cam_c.get("subida", 6))
    cd = bpy.data.cameras.new("camera")
    cd.type = "PERSP"
    cd.sensor_fit = "VERTICAL"
    cd.sensor_height = 36.0
    cd.lens = dist * 36.0 / alt
    cd.clip_start, cd.clip_end = 1.0, dist * 4
    cam = bpy.data.objects.new("camera", cd)
    s.collection.objects.link(cam)
    cam.location = (dist * math.cos(sub), 0.0, zc + dist * math.sin(sub))
    alvo = Vector((0.0, 0.0, zc))
    cam.rotation_euler = (alvo - cam.location).to_track_quat("-Z", "Y").to_euler()
    s.camera = cam

    # luz fixa: do alto à esquerda da tela (esquerda da tela = -Y quando a câmera olha de +X para -X)
    d = Vector(b.get("luz", {}).get("direcao", [0.30, -0.80, 0.52])).normalized()
    render.DIRECAO_LUZ = d
    luz = bpy.data.lights.new("sol", "SUN")
    luz.energy = 1.0 / 0.3654
    luz.angle = 0.0
    ob = bpy.data.objects.new("sol", luz)
    s.collection.objects.link(ob)
    ob.rotation_euler = (-d).to_track_quat("-Z", "Y").to_euler()

    r = b.get("render", {})
    pontos = render.quadro(t["saida"], t["id"], L, A, distancia_oa=r.get("distancia_oa", 0.10),
                           amostras_oa=r.get("amostras_oa", 24))
    render.escrever_json(t["saida"], {"largura": L, "altura": A, "ss": ss, "arquivo": t["id"], "pontos": pontos})
