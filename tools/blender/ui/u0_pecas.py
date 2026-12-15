"""Fase U — U0: peças da interface modeladas e renderizadas no Blender (prancha de direção).

Uso:
    blender -b --factory-startup -P tools/blender/ui/u0_pecas.py -- <pasta_saida> [pele ...]

Para cada pele (ferrugem: ferro escurecido e couro; caldris: latão e feltro de fuligem) renderiza as peças
vistas de frente (câmera ortográfica de cima, plano XY), com a mesma luz rasante do alto à esquerda, em 4x o
tamanho de arte e fundo transparente. Quem decide os pixels é o pixelizador (`u0_pixeliza.py`).
1 unidade do Blender = 1 pixel de arte.
"""
import math
import os
import sys

import bpy

ESCALA = 4  # render em 4x o tamanho de arte

FONTE = os.path.abspath(os.path.join(os.path.dirname(__file__), "..", "..", "..", "assets", "fontes", "AlegreyaSC-Bold.ttf"))

PELES = {
    "ferrugem": {
        "metal": (0.075, 0.072, 0.07), "metal_rug": 0.55, "metal_var": (0.16, 0.08, 0.04),  # ferro com ferrugem
        "rebite": (0.11, 0.10, 0.095),
        "fundo": (0.08, 0.036, 0.014), "fundo_rug": 0.8,  # couro escuro
        "vida": (0.32, 0.008, 0.01), "folego": (0.6, 0.3, 0.03),
        "brasa": (1.0, 0.38, 0.06),
    },
    "caldris": {
        "metal": (0.32, 0.2, 0.07), "metal_rug": 0.38, "metal_var": (0.06, 0.08, 0.05),  # latão com azinhavre
        "rebite": (0.4, 0.17, 0.08),  # cobre
        "fundo": (0.02, 0.03, 0.028), "fundo_rug": 0.95,  # feltro de fuligem
        "vida": (0.3, 0.01, 0.015), "folego": (0.6, 0.3, 0.03),
        "brasa": (1.0, 0.55, 0.18),
    },
}


# ------------------------------------------------------------------ cena

def limpar():
    bpy.ops.wm.read_factory_settings(use_empty=True)


def preparar_cena(w, h):
    sc = bpy.context.scene
    sc.render.engine = "CYCLES"
    sc.cycles.samples = 48
    sc.cycles.use_denoising = True
    sc.render.film_transparent = True
    sc.render.resolution_x = int(w * ESCALA)
    sc.render.resolution_y = int(h * ESCALA)
    sc.render.resolution_percentage = 100
    sc.render.image_settings.file_format = "PNG"
    sc.render.image_settings.color_mode = "RGBA"
    sc.view_settings.view_transform = "Standard"
    sc.view_settings.look = "None"
    mundo = bpy.data.worlds.new("mundo")
    mundo.use_nodes = True
    bg = mundo.node_tree.nodes["Background"]
    bg.inputs[0].default_value = (0.35, 0.33, 0.3, 1)
    bg.inputs[1].default_value = 0.35
    sc.world = mundo
    cam_d = bpy.data.cameras.new("cam")
    cam_d.type = "ORTHO"
    cam_d.ortho_scale = max(w, h)
    cam = bpy.data.objects.new("cam", cam_d)
    cam.location = (0, 0, 100)
    sc.collection.objects.link(cam)
    sc.camera = cam
    sol_d = bpy.data.lights.new("sol", "SUN")
    sol_d.energy = 4.2
    sol_d.angle = math.radians(8)
    sol = bpy.data.objects.new("sol", sol_d)
    sc.collection.objects.link(sol)
    # luz rasante do alto à esquerda: vem de (-1, +1, +1.1)
    d = (1, -1, -1.1)
    sol.rotation_euler = vetor_para_rot(d)
    return sc


def vetor_para_rot(d):
    from mathutils import Vector
    return Vector(d).to_track_quat("-Z", "Y").to_euler()


def render(caminho):
    bpy.context.scene.render.filepath = caminho
    bpy.ops.render.render(write_still=True)


# ------------------------------------------------------------------ materiais

def mat_metal(nome, cor, rug, var, metal=1.0):
    m = bpy.data.materials.new(nome)
    m.use_nodes = True
    nt = m.node_tree
    p = nt.nodes["Principled BSDF"]
    p.inputs["Metallic"].default_value = metal
    ruido = nt.nodes.new("ShaderNodeTexNoise")
    ruido.inputs["Scale"].default_value = 0.35
    ruido.inputs["Detail"].default_value = 8
    coord = nt.nodes.new("ShaderNodeTexCoord")
    nt.links.new(coord.outputs["Object"], ruido.inputs["Vector"])
    rampa = nt.nodes.new("ShaderNodeValToRGB")
    rampa.color_ramp.elements[0].position = 0.45
    rampa.color_ramp.elements[0].color = (*cor, 1)
    rampa.color_ramp.elements[1].position = 0.75
    rampa.color_ramp.elements[1].color = (*var, 1)
    nt.links.new(ruido.outputs["Fac"], rampa.inputs["Fac"])
    nt.links.new(rampa.outputs["Color"], p.inputs["Base Color"])
    r2 = nt.nodes.new("ShaderNodeMapRange")
    r2.inputs["To Min"].default_value = rug - 0.15
    r2.inputs["To Max"].default_value = rug + 0.3
    nt.links.new(ruido.outputs["Fac"], r2.inputs["Value"])
    nt.links.new(r2.outputs["Result"], p.inputs["Roughness"])
    # marteladas: bump suave
    bump = nt.nodes.new("ShaderNodeBump")
    bump.inputs["Strength"].default_value = 0.35
    vor = nt.nodes.new("ShaderNodeTexVoronoi")
    vor.inputs["Scale"].default_value = 0.6
    nt.links.new(coord.outputs["Object"], vor.inputs["Vector"])
    nt.links.new(vor.outputs["Distance"], bump.inputs["Height"])
    nt.links.new(bump.outputs["Normal"], p.inputs["Normal"])
    return m


def mat_fundo(nome, cor, rug):
    m = bpy.data.materials.new(nome)
    m.use_nodes = True
    nt = m.node_tree
    p = nt.nodes["Principled BSDF"]
    p.inputs["Roughness"].default_value = rug
    coord = nt.nodes.new("ShaderNodeTexCoord")
    ruido = nt.nodes.new("ShaderNodeTexNoise")
    ruido.inputs["Scale"].default_value = 0.9
    ruido.inputs["Detail"].default_value = 10
    nt.links.new(coord.outputs["Object"], ruido.inputs["Vector"])
    rampa = nt.nodes.new("ShaderNodeValToRGB")
    rampa.color_ramp.elements[0].color = (cor[0] * 0.6, cor[1] * 0.6, cor[2] * 0.6, 1)
    rampa.color_ramp.elements[1].color = (cor[0] * 1.6, cor[1] * 1.6, cor[2] * 1.6, 1)
    nt.links.new(ruido.outputs["Fac"], rampa.inputs["Fac"])
    nt.links.new(rampa.outputs["Color"], p.inputs["Base Color"])
    bump = nt.nodes.new("ShaderNodeBump")
    bump.inputs["Strength"].default_value = 0.5
    nt.links.new(ruido.outputs["Fac"], bump.inputs["Height"])
    nt.links.new(bump.outputs["Normal"], p.inputs["Normal"])
    return m


def mat_simples(nome, cor, rug=0.5, metal=0.0, emissao=0.0, transm=0.0):
    m = bpy.data.materials.new(nome)
    m.use_nodes = True
    p = m.node_tree.nodes["Principled BSDF"]
    p.inputs["Base Color"].default_value = (*cor, 1)
    p.inputs["Roughness"].default_value = rug
    p.inputs["Metallic"].default_value = metal
    if emissao > 0:
        p.inputs["Emission Color"].default_value = (*cor, 1)
        p.inputs["Emission Strength"].default_value = emissao
    if transm > 0:
        p.inputs["Transmission Weight"].default_value = transm
        p.inputs["IOR"].default_value = 1.3
    return m


# ------------------------------------------------------------------ geometria

def caixa(x, y, z, sx, sy, sz, mat, bisel=0.0, nome="caixa"):
    bpy.ops.mesh.primitive_cube_add(size=1, location=(x, y, z))
    o = bpy.context.object
    o.name = nome
    o.scale = (sx, sy, sz)
    bpy.ops.object.transform_apply(scale=True)
    if bisel > 0:
        b = o.modifiers.new("bisel", "BEVEL")
        b.width = bisel
        b.segments = 3
        b.limit_method = "ANGLE"
    o.data.materials.append(mat)
    bpy.ops.object.shade_smooth()
    return o


def rebite(x, y, z, r, mat):
    bpy.ops.mesh.primitive_uv_sphere_add(radius=r, location=(x, y, z), segments=16, ring_count=8)
    o = bpy.context.object
    o.scale = (1, 1, 0.55)
    o.data.materials.append(mat)
    bpy.ops.object.shade_smooth()
    return o


def cilindro(x, y, z, r, prof, mat, verts=32, rot=(0, 0, 0)):
    bpy.ops.mesh.primitive_cylinder_add(radius=r, depth=prof, location=(x, y, z), vertices=verts, rotation=rot)
    o = bpy.context.object
    o.data.materials.append(mat)
    b = o.modifiers.new("bisel", "BEVEL")
    b.width = min(r, prof) * 0.25
    b.segments = 2
    bpy.ops.object.shade_smooth()
    return o


def toro(x, y, z, r, r2, mat):
    bpy.ops.mesh.primitive_torus_add(major_radius=r, minor_radius=r2, location=(x, y, z), major_segments=48, minor_segments=12)
    o = bpy.context.object
    o.data.materials.append(mat)
    bpy.ops.object.shade_smooth()
    return o


def moldura(w, h, borda, mats, canto=None, rebites=True, fundo=True):
    """Moldura retangular centrada na origem: 4 barras de metal, cantoneiras com rebite, fundo rebaixado."""
    metal, reb, fun = mats
    if fundo:
        caixa(0, 0, -1, w - borda, h - borda, 1, fun, nome="fundo")
    t = borda
    caixa(0, h / 2 - t / 2, 0, w, t, t * 0.8, metal, bisel=t * 0.3)
    caixa(0, -h / 2 + t / 2, 0, w, t, t * 0.8, metal, bisel=t * 0.3)
    caixa(-w / 2 + t / 2, 0, 0, t, h, t * 0.8, metal, bisel=t * 0.3)
    caixa(w / 2 - t / 2, 0, 0, t, h, t * 0.8, metal, bisel=t * 0.3)
    # filete interno (degrau escuro entre moldura e fundo)
    caixa(0, h / 2 - t - 0.5, -0.3, w - 2 * t, 1.0, 0.6, metal, bisel=0.2)
    caixa(0, -h / 2 + t + 0.5, -0.3, w - 2 * t, 1.0, 0.6, metal, bisel=0.2)
    caixa(-w / 2 + t + 0.5, 0, -0.3, 1.0, h - 2 * t, 0.6, metal, bisel=0.2)
    caixa(w / 2 - t - 0.5, 0, -0.3, 1.0, h - 2 * t, 0.6, metal, bisel=0.2)
    if canto:
        c = canto
        for sx in (-1, 1):
            for sy in (-1, 1):
                cx, cy = sx * (w / 2 - c / 2), sy * (h / 2 - c / 2)
                caixa(cx, cy, t * 0.55, c, c, t * 0.5, metal, bisel=1.0)
                # aba em L da cantoneira
                caixa(cx - sx * c * 0.15, cy - sy * (c * 0.5 + 1.5), t * 0.5, c * 0.55, 3, t * 0.4, metal, bisel=0.8)
                caixa(cx - sx * (c * 0.5 + 1.5), cy - sy * c * 0.15, t * 0.5, 3, c * 0.55, t * 0.4, metal, bisel=0.8)
                if rebites:
                    rebite(cx, cy, t * 0.85, c * 0.17, reb)


def mats_da(pele, nome):
    p = PELES[pele]
    return (mat_metal("metal_" + nome, p["metal"], p["metal_rug"], p["metal_var"]),
            mat_metal("rebite_" + nome, p["rebite"], 0.3, p["rebite"]),
            mat_fundo("fundo_" + nome, p["fundo"], p["fundo_rug"]))


# ------------------------------------------------------------------ peças

def peca_painel(pele, saida):
    # grande: as bordas do 9-patch são recortadas daqui, sem repetir nem esticar
    limpar(); preparar_cena(640, 360)
    moldura(640, 360, 6, mats_da(pele, "p"), canto=13)
    render(os.path.join(saida, "painel.png"))


def peca_fundo(pele, saida):
    """Folha grande só do fundo (couro / feltro): o miolo dos painéis é recortado daqui, sem repetir."""
    limpar(); preparar_cena(640, 360)
    m, r, f = mats_da(pele, "fu")
    caixa(0, 0, 0, 660, 380, 1, f)
    render(os.path.join(saida, "fundo.png"))


def peca_suporte(pele, saida):
    """Barra de ferro curta onde os dois frascos se apoiam fora de luta."""
    limpar(); preparar_cena(64, 14)
    m, r, f = mats_da(pele, "su")
    caixa(0, 0, 0, 62, 9, 4, m, bisel=1.2)
    caixa(0, 0, 2.2, 54, 3, 0.8, f, bisel=0.3)
    for sx in (-1, 1):
        rebite(sx * 28, 0, 2.4, 1.4, r)
    render(os.path.join(saida, "suporte.png"))


def peca_placa(pele, saida):
    """Placa fina (botão, fita, barra de ação): 9-patch 40x24, borda 3."""
    limpar(); preparar_cena(320, 24)
    bpy.context.scene.camera.data.ortho_scale = 320
    moldura(320, 24, 3, mats_da(pele, "pl"), canto=None)
    render(os.path.join(saida, "placa.png"))


def peca_encaixe(pele, saida, tam=28, nome="encaixe"):
    limpar(); preparar_cena(tam, tam)
    m, r, f = mats_da(pele, "e")
    moldura(tam, tam, 3, (m, r, mat_simples("poco", (0.012, 0.01, 0.009), 0.9)), canto=None)
    for sx in (-1, 1):
        for sy in (-1, 1):
            rebite(sx * (tam / 2 - 1.6), sy * (tam / 2 - 1.6), 1.4, 0.9, r)
    render(os.path.join(saida, nome + ".png"))


def peca_tecla(pele, saida, w=12, nome="tecla"):
    limpar(); preparar_cena(w, 12)
    m, r, f = mats_da(pele, "t")
    caixa(0, 0, 0, w - 1, 11, 3, m, bisel=1.6)
    caixa(0, 0.4, 1.55, w - 4, 7.5, 0.4, mat_simples("face", (0.02, 0.018, 0.016), 0.7), bisel=0.3)
    render(os.path.join(saida, nome + ".png"))


def peca_frasco(pele, saida, cor, nome, cheio):
    limpar(); preparar_cena(44, 48)
    m, r, f = mats_da(pele, "fr")
    cy = -2
    # o líquido é a própria esfera, com verniz de vidro por cima (vidro de verdade lavava a cor)
    liq = mat_simples("liquido", cor, 0.12, emissao=0.25) if cheio else mat_simples("escuro", (0.012, 0.01, 0.01), 0.15)
    liq.node_tree.nodes["Principled BSDF"].inputs["Coat Weight"].default_value = 1.0
    liq.node_tree.nodes["Principled BSDF"].inputs["Coat Roughness"].default_value = 0.05
    bpy.ops.mesh.primitive_uv_sphere_add(radius=17, location=(0, cy, 0), segments=48, ring_count=24)
    o = bpy.context.object; o.data.materials.append(liq); bpy.ops.object.shade_smooth()
    # gaiola de metal: aro e dois arcos
    toro(0, cy, 2, 17.6, 1.5, m)
    # garras que seguram o vidro (alto, baixo, lados)
    for ang in (0, 90, 180, 270):
        a = math.radians(ang)
        g = caixa(math.cos(a) * 16.5, cy + math.sin(a) * 16.5, 4, 3.2, 5, 2, m, bisel=0.8)
        g.rotation_euler = (0, 0, a + math.pi / 2)
    # gargalo e tampa
    caixa(0, cy + 18.5, 1, 9, 5, 7, m, bisel=1.2)
    caixa(0, cy + 21.5, 1, 6, 2.5, 5, m, bisel=0.8)
    for sx in (-1, 1):
        rebite(sx * 3, cy + 18.5, 4.8, 1.0, r)
    # brilho do vidro
    bpy.ops.mesh.primitive_uv_sphere_add(radius=2.2, location=(-7, cy + 7, 16), segments=16, ring_count=8)
    o = bpy.context.object; o.scale = (0.8, 1.7, 0.3); o.rotation_euler = (0, 0, math.radians(-35))
    o.data.materials.append(mat_simples("brilho", (1, 0.95, 0.85), 0.1, emissao=0.5))
    render(os.path.join(saida, nome + ".png"))


def peca_medalhao(pele, saida):
    limpar(); preparar_cena(46, 46)
    m, r, f = mats_da(pele, "md")
    cilindro(0, 0, -1, 19, 1.5, mat_simples("disco", (0.02, 0.025, 0.05), 0.8))
    toro(0, 0, 0.5, 20, 2.6, m)
    for i in range(8):
        a = i * math.pi / 4
        rebite(math.cos(a) * 20, math.sin(a) * 20, 2.8, 1.2, r)
    # ponteiro / pino central
    rebite(0, 0, 0.5, 1.6, r)
    render(os.path.join(saida, "medalhao.png"))


def peca_logo(pele, saida):
    limpar(); preparar_cena(380, 96)
    p = PELES[pele]
    m = mat_metal("logo_metal", tuple(c * 2.2 for c in p["metal"]), 0.28, tuple(c * 1.4 for c in p["metal_var"]))
    brasa = mat_simples("brasa", p["brasa"], 0.5, emissao=9.0)
    fonte = bpy.data.fonts.load(FONTE)

    def texto(off, ext, mat, z):
        cu = bpy.data.curves.new("t", "FONT")
        cu.body = "ETRAVA"
        cu.font = fonte
        cu.size = 84
        cu.space_character = 1.08
        cu.align_x = "CENTER"
        cu.align_y = "CENTER"
        cu.offset = off
        cu.extrude = ext
        cu.bevel_depth = 1.6 if off == 0 else 0
        cu.bevel_resolution = 3
        o = bpy.data.objects.new("t", cu)
        bpy.context.scene.collection.objects.link(o)
        o.location = (0, 0, z)
        o.data.materials.append(mat)
        return o

    texto(0, 3.5, m, 4)
    texto(1.6, 0.5, brasa, -1)  # brasa saindo por trás, contorno quente
    render(os.path.join(saida, "logo.png"))


def peca_divisoria(pele, saida):
    limpar(); preparar_cena(120, 12)
    m, r, f = mats_da(pele, "dv")
    caixa(0, 0, 0, 104, 2.6, 2.0, m, bisel=0.8)
    bpy.ops.mesh.primitive_cube_add(size=7, location=(0, 0, 1))
    o = bpy.context.object; o.rotation_euler = (0, 0, math.radians(45)); o.data.materials.append(m)
    b = o.modifiers.new("b", "BEVEL"); b.width = 1; b.segments = 2
    rebite(0, 0, 4.5, 1.5, r)
    for sx in (-1, 1):
        rebite(sx * 53, 0, 1, 2.2, r)
        rebite(sx * 26, 0, 1, 1.1, r)
    render(os.path.join(saida, "divisoria.png"))


def peca_losango(pele, saida):
    limpar(); preparar_cena(10, 10)
    p = PELES[pele]
    bpy.ops.mesh.primitive_cube_add(size=5.4, location=(0, 0, 0))
    o = bpy.context.object; o.rotation_euler = (0, 0, math.radians(45))
    o.data.materials.append(mat_simples("brasa", p["brasa"], 0.4, emissao=6))
    render(os.path.join(saida, "losango.png"))


# ------------------------------------------------------------------ ícones de ação (20x20, objetos deitados no plano)

def _icone(saida, nome, montar):
    limpar(); preparar_cena(24, 24)
    M.clear()
    M.update(aco=mat_simples("aco", (0.6, 0.62, 0.64), 0.2, metal=1.0), madeira=mat_simples("madeira", (0.22, 0.11, 0.05), 0.7),
             couro=mat_simples("couro", (0.12, 0.05, 0.02), 0.8), pano=mat_simples("pano", (0.78, 0.74, 0.64), 0.9),
             ferro=mat_simples("ferro", (0.12, 0.12, 0.13), 0.5, metal=1.0))
    montar()
    render(os.path.join(saida, nome + ".png"))


M = {}


def icones(saida):

    def faca():
        # lâmina deitada na diagonal: cunha afinando para a ponta (cima-direita)
        bpy.ops.mesh.primitive_cone_add(vertices=4, radius1=2.4, radius2=0.15, depth=15, location=(0, 0, 0))
        o = bpy.context.object
        o.scale = (1, 0.35, 1); bpy.ops.object.transform_apply(scale=True)
        o.rotation_euler = (math.radians(-90), 0, math.radians(-45))
        o.location = (2.6, 2.6, 0)
        o.data.materials.append(M["aco"])
        caixa(-3.2, -3.2, 0, 8, 1.8, 1.8, M["ferro"], bisel=0.4).rotation_euler = (0, 0, math.radians(-45))
        cilindro(-6.4, -6.4, 0, 1.6, 7.5, M["couro"], rot=(math.radians(90), 0, math.radians(45)))

    def martelo():
        cilindro(-3, -3, 0, 1.7, 19, mat_simples("cabo", (0.42, 0.24, 0.1), 0.6), rot=(math.radians(90), 0, math.radians(-45)))
        cab = caixa(4.5, 4.5, 1, 15, 8, 7, mat_simples("cabeca", (0.42, 0.42, 0.44), 0.3, metal=1.0), bisel=1.4)
        cab.rotation_euler = (0, 0, math.radians(45))
        caixa(4.5, 4.5, 4.6, 15.4, 2, 0.6, mat_simples("aro", (0.2, 0.2, 0.21), 0.4, metal=1.0), bisel=0.3).rotation_euler = (0, 0, math.radians(45))

    def escudo():
        cilindro(0, 0, 0, 10, 2.5, M["madeira"], verts=40)
        toro(0, 0, 1.2, 9.6, 1.0, M["ferro"])
        rebite(0, 0, 1.5, 3.2, M["ferro"])
        for i in range(6):
            a = i * math.pi / 3
            rebite(math.cos(a) * 6.5, math.sin(a) * 6.5, 1.6, 0.8, M["ferro"])

    def esquiva():
        # seta curva: arco de toro + ponta
        bpy.ops.mesh.primitive_torus_add(major_radius=7, minor_radius=1.4, location=(0, -2, 0), major_segments=48)
        o = bpy.context.object
        o.data.materials.append(M["pano"])
        # corta a metade de baixo com um booleano
        bpy.ops.mesh.primitive_cube_add(size=30, location=(0, -17, 0))
        corte = bpy.context.object
        bo = o.modifiers.new("corte", "BOOLEAN"); bo.object = corte; bo.operation = "DIFFERENCE"
        corte.hide_render = True
        bpy.ops.mesh.primitive_cone_add(vertices=3, radius1=4, radius2=0, depth=2, location=(7, -3, 0),
                                        rotation=(0, 0, math.radians(-90)))
        p = bpy.context.object; p.data.materials.append(M["pano"])
        p.scale = (1, 1, 1)
        # três traços de vento
        for i, dx in enumerate((-9, -7, -5)):
            caixa(dx, -5 - i * 2.4, 0, 5, 1.0, 1, M["pano"], bisel=0.3)

    def bandeira():
        cilindro(-4, 0, 0, 0.9, 22, M["madeira"], rot=(math.radians(90), 0, 0))
        bpy.ops.mesh.primitive_plane_add(size=1, location=(2.5, 5, 1))
        o = bpy.context.object; o.scale = (12, 9, 1); bpy.ops.object.transform_apply(scale=True)
        sub = o.modifiers.new("s", "SUBSURF"); sub.levels = 3; sub.subdivision_type = "SIMPLE"
        tex = bpy.data.textures.new("onda", "WOOD"); tex.wood_type = "BANDNOISE"; tex.noise_scale = 6
        dsp = o.modifiers.new("d", "DISPLACE"); dsp.texture = tex; dsp.strength = 1.6
        sol = o.modifiers.new("e", "SOLIDIFY"); sol.thickness = 0.5
        o.data.materials.append(M["pano"])

    def punho_pesado():
        martelo()

    _icone(saida, "ic_golpe", faca)
    _icone(saida, "ic_pesado", martelo)
    _icone(saida, "ic_empurrao", escudo)
    _icone(saida, "ic_esquiva", esquiva)
    _icone(saida, "ic_render", bandeira)


def main():
    argv = sys.argv[sys.argv.index("--") + 1:] if "--" in sys.argv else []
    saida = os.path.abspath(argv[0] if argv else "build/u0/pecas")
    peles = argv[1:] or list(PELES)
    for pele in peles:
        d = os.path.join(saida, pele)
        os.makedirs(d, exist_ok=True)
        p = PELES[pele]
        peca_painel(pele, d)
        peca_placa(pele, d)
        peca_fundo(pele, d)
        peca_suporte(pele, d)
        peca_encaixe(pele, d, 28, "encaixe")
        peca_encaixe(pele, d, 20, "encaixe_peq")
        peca_tecla(pele, d, 12, "tecla")
        peca_tecla(pele, d, 24, "tecla_larga")
        peca_frasco(pele, d, p["vida"], "frasco_vida", True)
        peca_frasco(pele, d, p["folego"], "frasco_folego", True)
        peca_frasco(pele, d, p["vida"], "frasco_vazio", False)
        peca_medalhao(pele, d)
        peca_logo(pele, d)
        peca_divisoria(pele, d)
        peca_losango(pele, d)
    icones(os.path.join(saida, "icones"))
    os.makedirs(os.path.join(saida, "icones"), exist_ok=True)
    print("ETRAVA: U0 pecas ok")


if __name__ == "__main__":
    try:
        main()
    except Exception:
        import traceback
        traceback.print_exc()
        sys.exit(1)
