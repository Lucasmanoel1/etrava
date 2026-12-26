"""Fase U — U1-01: kit de peças da interface (gerador oficial), parte do Blender.

Uso (quem roda tudo é `tools/blender/ui/gerar_kit.py` / `gradlew :tools:uiKit`):
    blender -b --factory-startup -P tools/blender/ui/kit.py -- <pasta_saida> [pele ...]

Renderiza em 4x (1 unidade do Blender = 1 px de arte), fundo transparente, câmera ortográfica de cima e a mesma
luz rasante do alto à esquerda, as peças das duas peles (ferrugem: ferro e couro; caldris: latão e feltro).
Reaproveita materiais e cena de `u0_pecas.py`. Peças de 9-patch são renderizadas com as bordas de perfil
constante (sem rebite no meio); o pixelizador (`kit_pixeliza.py`) ainda regulariza as faixas que esticam.
Determinístico: Cycles com semente padrão, sem aleatoriedade própria.
"""
import math
import os
import sys

sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))

import bpy  # noqa: E402

import u0_pecas as u  # noqa: E402
from u0_pecas import (PELES, caixa, cilindro, icones, limpar, mat_fundo, mat_metal, mat_simples,  # noqa: E402,F401
                      preparar_cena, rebite, render, toro)

POCO = (0.012, 0.01, 0.009)


def mats(pele, nome, fundo_fator=1.0, poco=False):
    p = PELES[pele]
    fundo = tuple(c * fundo_fator for c in p["fundo"])
    f = mat_simples("poco_" + nome, POCO, 0.9) if poco else mat_fundo("fundo_" + nome, fundo, p["fundo_rug"] * 1.0)
    return (mat_metal("metal_" + nome, p["metal"], p["metal_rug"], p["metal_var"]),
            mat_metal("rebite_" + nome, p["rebite"], 0.3, p["rebite"]), f)


def marco(w, h, t, ms, canto=None, filete=True, fundo=True, rebites=True):
    """Moldura retangular centrada: 4 barras de metal, filete interno opcional, cantoneiras opcionais, fundo."""
    metal, reb, fun = ms
    if fundo:
        caixa(0, 0, -1, w - t, h - t, 1, fun, nome="fundo")
    esp = t * 0.8
    caixa(0, h / 2 - t / 2, 0, w, t, esp, metal, bisel=t * 0.3)
    caixa(0, -h / 2 + t / 2, 0, w, t, esp, metal, bisel=t * 0.3)
    caixa(-w / 2 + t / 2, 0, 0, t, h, esp, metal, bisel=t * 0.3)
    caixa(w / 2 - t / 2, 0, 0, t, h, esp, metal, bisel=t * 0.3)
    if filete:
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
                caixa(cx - sx * c * 0.15, cy - sy * (c * 0.5 + 1.5), t * 0.5, c * 0.55, 3, t * 0.4, metal, bisel=0.8)
                caixa(cx - sx * (c * 0.5 + 1.5), cy - sy * c * 0.15, t * 0.5, 3, c * 0.55, t * 0.4, metal, bisel=0.8)
                if rebites:
                    rebite(cx, cy, t * 0.85, c * 0.17, reb)


def cena(w, h, ortho=None):
    limpar()
    preparar_cena(w, h)
    if ortho:
        bpy.context.scene.camera.data.ortho_scale = ortho


def salvar(saida, nome):
    render(os.path.join(saida, nome + ".png"))


# ------------------------------------------------------------------ 9-patch (bordas de perfil constante)

def painel(pele, d):
    cena(320, 200)
    marco(320, 200, 9, mats(pele, "pn"), canto=18)
    salvar(d, "painel")


def fundo(pele, d):
    """Folha só do fundo (couro / feltro): o miolo dos painéis é um ladrilho sem emenda tirado daqui."""
    cena(160, 160)
    caixa(0, 0, 0, 170, 170, 1, mats(pele, "fu")[2])
    salvar(d, "fundo")


def placa(pele, d):
    cena(160, 24)
    marco(160, 24, 3, mats(pele, "pl"))
    salvar(d, "placa")


def pergaminho(pele, d):
    cena(96, 64)
    marco(96, 64, 3, mats(pele, "pg", 1.5))
    salvar(d, "pergaminho")


def poco(pele, d):
    cena(48, 32)
    metal, reb, _ = mats(pele, "pc")
    marco(48, 32, 2, (metal, reb, mat_simples("poco", (0.006, 0.005, 0.005), 0.95)), filete=False)
    salvar(d, "poco")


def aba(pele, d):
    cena(48, 22)
    marco(48, 22, 3, mats(pele, "ab"))
    salvar(d, "aba")


def encaixe(pele, d, tam, nome, rebites=True):
    cena(tam, tam)
    metal, reb, _ = mats(pele, "e")
    marco(tam, tam, 3, (metal, reb, mat_simples("poco", POCO, 0.9)), filete=(tam > 22))
    if rebites:
        for sx in (-1, 1):
            for sy in (-1, 1):
                rebite(sx * (tam / 2 - 1.6), sy * (tam / 2 - 1.6), 1.4, 0.9, reb)
    salvar(d, nome)


def retrato(pele, d):
    cena(64, 64)
    metal, reb, _ = mats(pele, "rt")
    marco(64, 64, 4, (metal, reb, None), fundo=False)
    for sx in (-1, 1):
        for sy in (-1, 1):
            rebite(sx * 29.6, sy * 29.6, 2.0, 1.2, reb)
    salvar(d, "retrato")


def calha(pele, d):
    cena(48, 10)
    metal, reb, _ = mats(pele, "ca")
    marco(48, 10, 3, (metal, reb, mat_simples("poco", POCO, 0.9)), filete=False)
    salvar(d, "calha")


def trilho_v(pele, d):
    cena(10, 24)
    metal, reb, _ = mats(pele, "tv")
    marco(10, 24, 2.5, (metal, reb, mat_simples("poco", POCO, 0.9)), filete=False)
    salvar(d, "trilho_v")


def pegador_v(pele, d):
    cena(10, 24)
    metal, reb, _ = mats(pele, "pv")
    caixa(0, 0, 0, 9, 23, 3, metal, bisel=1.4)
    for dy in (-2.2, 0, 2.2):
        caixa(0, dy, 1.6, 5.5, 0.8, 0.5, mat_simples("sulco", POCO, 0.9), bisel=0.15)
    salvar(d, "pegador_v")


def trilho_h(pele, d):
    cena(24, 6)
    metal, reb, _ = mats(pele, "th")
    marco(24, 6, 1.6, (metal, reb, mat_simples("poco", POCO, 0.9)), filete=False)
    salvar(d, "trilho_h")


def pino(pele, d):
    cena(12, 14)
    metal, reb, _ = mats(pele, "pi")
    caixa(0, 0, 0, 10, 13, 3.4, metal, bisel=2.0)
    rebite(0, 0, 1.9, 2.0, reb)
    salvar(d, "pino")


def caixa_p(pele, d):
    cena(14, 14)
    metal, reb, _ = mats(pele, "cx")
    marco(14, 14, 2, (metal, reb, mat_simples("poco", POCO, 0.9)), filete=False)
    salvar(d, "caixa")


def barra_div(pele, d):
    cena(48, 5)
    metal, reb, _ = mats(pele, "bd")
    caixa(0, 0, 0, 48, 2.8, 2.0, metal, bisel=0.9)
    for sx in (-1, 1):
        rebite(sx * 3.4, 0, 1.2, 1.2, reb)
    salvar(d, "divisoria")


# ------------------------------------------------------------------ tamanho fixo

def suporte(pele, d):
    cena(64, 14)
    m, r, f = mats(pele, "su")
    caixa(0, 0, 0, 62, 9, 4, m, bisel=1.2)
    caixa(0, 0, 2.2, 54, 3, 0.8, f, bisel=0.3)
    for sx in (-1, 1):
        rebite(sx * 28, 0, 2.4, 1.4, r)
    salvar(d, "suporte")


def tecla(pele, d, w, nome):
    cena(w, 12)
    m, r, f = mats(pele, "t")
    caixa(0, 0, 0, w - 1, 11, 3, m, bisel=1.6)
    caixa(0, 0.4, 1.55, w - 4, 7.5, 0.4, mat_simples("face", (0.02, 0.018, 0.016), 0.7), bisel=0.3)
    salvar(d, nome)


def frasco(pele, d, cor, nome, cheio):
    cena(44, 48)
    m, r, f = mats(pele, "fr")
    cy = -2
    liq = mat_simples("liquido", cor, 0.12, emissao=0.25) if cheio else mat_simples("escuro", (0.012, 0.01, 0.01), 0.15)
    liq.node_tree.nodes["Principled BSDF"].inputs["Coat Weight"].default_value = 1.0
    liq.node_tree.nodes["Principled BSDF"].inputs["Coat Roughness"].default_value = 0.05
    bpy.ops.mesh.primitive_uv_sphere_add(radius=17, location=(0, cy, 0), segments=48, ring_count=24)
    o = bpy.context.object
    o.data.materials.append(liq)
    bpy.ops.object.shade_smooth()
    toro(0, cy, 2, 17.6, 1.5, m)
    for ang in (0, 90, 180, 270):
        a = math.radians(ang)
        g = caixa(math.cos(a) * 16.5, cy + math.sin(a) * 16.5, 4, 3.2, 5, 2, m, bisel=0.8)
        g.rotation_euler = (0, 0, a + math.pi / 2)
    caixa(0, cy + 18.5, 1, 9, 5, 7, m, bisel=1.2)
    caixa(0, cy + 21.5, 1, 6, 2.5, 5, m, bisel=0.8)
    for sx in (-1, 1):
        rebite(sx * 3, cy + 18.5, 4.8, 1.0, r)
    bpy.ops.mesh.primitive_uv_sphere_add(radius=2.2, location=(-7, cy + 7, 16), segments=16, ring_count=8)
    o = bpy.context.object
    o.scale = (0.8, 1.7, 0.3)
    o.rotation_euler = (0, 0, math.radians(-35))
    o.data.materials.append(mat_simples("brilho", (1, 0.95, 0.85), 0.1, emissao=0.5))
    salvar(d, nome)


def medalhao(pele, d):
    cena(46, 46)
    m, r, f = mats(pele, "md")
    cilindro(0, 0, -1, 19, 1.5, mat_simples("disco", (0.02, 0.025, 0.05), 0.8))
    toro(0, 0, 0.5, 20, 2.6, m)
    for i in range(8):
        a = i * math.pi / 4
        rebite(math.cos(a) * 20, math.sin(a) * 20, 2.8, 1.2, r)
    rebite(0, 0, 0.5, 1.6, r)
    salvar(d, "medalhao")


def logo(pele, d):
    """O nome do jogo em ferro, com contorno de brasa (o contorno é a mesma palavra, maior, mais fundo e emissiva)."""
    cena(380, 96)
    p = PELES[pele]
    m = mat_metal("logo_metal", tuple(c * 2.2 for c in p["metal"]), 0.28, tuple(c * 1.4 for c in p["metal_var"]))
    brasa = mat_simples("brasa", p["brasa"], 0.5, emissao=1.2)
    fonte = bpy.data.fonts.load(u.FONTE)

    def texto(off, ext, mat, z, bisel):
        cu = bpy.data.curves.new("t", "FONT")
        cu.body = "DÍVIDA DE SAL"
        cu.font = fonte
        cu.size = 60
        cu.space_character = 1.08
        cu.align_x = "CENTER"
        cu.align_y = "CENTER"
        cu.offset = off
        cu.extrude = ext
        cu.bevel_depth = bisel
        cu.bevel_resolution = 3
        o = bpy.data.objects.new("t", cu)
        bpy.context.scene.collection.objects.link(o)
        o.location = (0, 0, z)
        o.data.materials.append(mat)

    texto(0, 3.5, m, 4, 1.6)
    texto(2.8, 0.5, brasa, -1, 0)
    salvar(d, "logo")


def divisoria_ornada(pele, d):
    cena(120, 12)
    m, r, f = mats(pele, "dv")
    caixa(0, 0, 0, 104, 2.6, 2.0, m, bisel=0.8)
    bpy.ops.mesh.primitive_cube_add(size=7, location=(0, 0, 1))
    o = bpy.context.object
    o.rotation_euler = (0, 0, math.radians(45))
    o.data.materials.append(m)
    b = o.modifiers.new("b", "BEVEL")
    b.width = 1
    b.segments = 2
    rebite(0, 0, 4.5, 1.5, r)
    for sx in (-1, 1):
        rebite(sx * 53, 0, 1, 2.2, r)
        rebite(sx * 26, 0, 1, 1.1, r)
    salvar(d, "divisoria_ornada")


def losango(pele, d):
    u.peca_losango(pele, d)


def main():
    argv = sys.argv[sys.argv.index("--") + 1:] if "--" in sys.argv else []
    saida = os.path.abspath(argv[0] if argv else "build/u1/render")
    peles = argv[1:] or list(PELES)
    if os.environ.get("KIT_SO") == "logo":  # só o nome do jogo (D-232)
        for pele in peles:
            d = os.path.join(saida, pele)
            os.makedirs(d, exist_ok=True)
            logo(pele, d)
        return
    for pele in peles:
        d = os.path.join(saida, pele)
        os.makedirs(d, exist_ok=True)
        p = PELES[pele]
        painel(pele, d)
        fundo(pele, d)
        placa(pele, d)
        pergaminho(pele, d)
        poco(pele, d)
        aba(pele, d)
        encaixe(pele, d, 40, "encaixe")
        encaixe(pele, d, 32, "encaixe32")
        encaixe(pele, d, 28, "encaixe_acao")
        encaixe(pele, d, 20, "encaixe_peq", rebites=False)
        retrato(pele, d)
        calha(pele, d)
        trilho_v(pele, d)
        pegador_v(pele, d)
        trilho_h(pele, d)
        pino(pele, d)
        caixa_p(pele, d)
        barra_div(pele, d)
        suporte(pele, d)
        tecla(pele, d, 12, "tecla")
        tecla(pele, d, 24, "tecla_larga")
        frasco(pele, d, p["vida"], "frasco_vida", True)
        frasco(pele, d, p["folego"], "frasco_folego", True)
        frasco(pele, d, p["vida"], "frasco_vazio", False)
        medalhao(pele, d)
        logo(pele, d)
        divisoria_ornada(pele, d)
        losango(pele, d)
    # ícones de ação não dependem da pele (renderizados uma vez)
    ic = os.path.join(saida, "icones")
    os.makedirs(ic, exist_ok=True)
    icones(ic)
    print("ETRAVA: kit de peças ok")


if __name__ == "__main__":
    try:
        main()
    except Exception:
        import traceback
        traceback.print_exc()
        sys.exit(1)
