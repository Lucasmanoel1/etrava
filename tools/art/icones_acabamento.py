"""Fase U — U5 (D-197): acabamento de pixel art dos ícones, por script.

Uso:
    python tools/art/icones_acabamento.py              # refaz os ícones a partir das bases guardadas
    python tools/art/icones_acabamento.py --de-novo    # depois de um renderArt dos itens: guarda o render novo como base

Os ícones de item saem do Blender (`renderArt`, tools/blender/itens) chapados: sem contorno, pouca luz, pouco
contraste. Este passe, sempre a partir da base guardada em `tools/art/acabamento/icones/base/` (nunca do próprio
resultado), dá a eles a mão da referência do diretor:
  1. contraste e saturação um pouco acima, puxando o tom para o quente;
  2. luz do alto à esquerda: a borda de dentro que olha para cima/esquerda clareia, a de baixo/direita escurece;
  3. contorno de 1 px por fora na cor do vizinho, bem escura (sel-out), em vez de preto chapado.
Também refaz os ícones de luta do HUD e as silhuetas dos encaixes de equipamento (tiradas de itens de verdade).
"""
import colorsys
import glob
import os
import shutil
import sys

from PIL import Image

RAIZ = os.path.abspath(os.path.join(os.path.dirname(__file__), "..", ".."))
ITENS = os.path.join(RAIZ, "assets", "arte", "itens")
BASE = os.path.join(RAIZ, "tools", "art", "acabamento", "icones", "base")
ORNADO = os.path.join(RAIZ, "assets", "ui", "ornado")
PELE = os.path.join(RAIZ, "assets", "ui", "peles", "ferrugem")
VIZ = ((-1, 0), (1, 0), (0, -1), (0, 1))


def ajustar(c, luz=1.0, sat=1.0):
    r, g, b = (v / 255 for v in c[:3])
    h, l, s = colorsys.rgb_to_hls(r, g, b)
    l = max(0.0, min(1.0, l * luz))
    s = max(0.0, min(1.0, s * sat))
    r, g, b = colorsys.hls_to_rgb(h, l, s)
    return (int(r * 255), int(g * 255), int(b * 255), c[3])


def contraste(c, k=1.14, meio=118):
    r, g, b = (max(0, min(255, int(meio + (v - meio) * k))) for v in c[:3])
    # quente: um pouco de vermelho e menos azul nos tons médios
    return (min(255, r + 4), g, max(0, b - 5), c[3])


def carregar_paleta():
    """Todas as cores da paleta v3 (tools/art/paleta.yaml): o acabamento devolve cada pixel à mais próxima (VT-04)."""
    import re
    texto = open(os.path.join(RAIZ, "tools", "art", "paleta.yaml"), encoding="utf-8").read()
    cores = {m for m in re.findall(r'"([0-9A-Fa-f]{6})"', texto)}
    return [tuple(int(c[i:i + 2], 16) for i in (0, 2, 4)) for c in sorted(cores)]


PALETA = None


def na_paleta(c):
    global PALETA
    if PALETA is None:
        PALETA = carregar_paleta()
    r, g, b = c[:3]
    # distância com peso de percepção (vermelho médio)
    melhor = min(PALETA, key=lambda p: 2 * (p[0] - r) ** 2 + 4 * (p[1] - g) ** 2 + 3 * (p[2] - b) ** 2)
    return melhor + (255,)


def acabar(im):
    im = im.convert("RGBA")
    w, h = im.size
    src = im.load()
    opaco = [[src[x, y][3] >= 110 for y in range(h)] for x in range(w)]
    out = Image.new("RGBA", (w, h), (0, 0, 0, 0))
    o = out.load()
    for x in range(w):
        for y in range(h):
            if not opaco[x][y]:
                continue
            c = contraste(src[x, y])
            c = ajustar(c, 1.0, 1.12)
            vazio = lambda dx, dy: not (0 <= x + dx < w and 0 <= y + dy < h and opaco[x + dx][y + dy])
            if vazio(0, -1) or vazio(-1, 0):
                c = ajustar(c, 1.22, 1.0)
            elif vazio(0, 1) or vazio(1, 0):
                c = ajustar(c, 0.72, 1.05)
            o[x, y] = na_paleta(c)
    # contorno por fora: a cor do vizinho opaco, bem escura
    for x in range(w):
        for y in range(h):
            if opaco[x][y]:
                continue
            viz = [src[x + dx, y + dy] for dx, dy in VIZ if 0 <= x + dx < w and 0 <= y + dy < h and opaco[x + dx][y + dy]]
            if viz:
                r = sum(v[0] for v in viz) // len(viz)
                g = sum(v[1] for v in viz) // len(viz)
                b = sum(v[2] for v in viz) // len(viz)
                c = ajustar((r, g, b, 255), 0.22, 0.8)
                o[x, y] = na_paleta(c)
    return out


def silhueta(item, lado=22):
    """A silhueta de um item, cabendo em lado x lado, em bronze escuro com a luz do alto: o encaixe vazio."""
    im = Image.open(os.path.join(BASE, item + ".png")).convert("RGBA")
    caixa = im.getchannel("A").point(lambda a: 255 if a >= 110 else 0).getbbox()
    im = im.crop(caixa)
    f = min(lado / im.width, lado / im.height, 1.0)
    if f < 1.0:
        im = im.resize((max(1, round(im.width * f)), max(1, round(im.height * f))), Image.NEAREST)
    out = Image.new("RGBA", (lado, lado), (0, 0, 0, 0))
    ox, oy = (lado - im.width) // 2, (lado - im.height) // 2
    a = im.load()
    for x in range(im.width):
        for y in range(im.height):
            if a[x, y][3] < 110:
                continue
            borda_cima = y == 0 or a[x, y - 1][3] < 110 or x == 0 or a[x - 1, y][3] < 110
            out.putpixel((ox + x, oy + y), (92, 64, 38, 150) if borda_cima else (58, 40, 26, 140))
    return out


def main():
    os.makedirs(BASE, exist_ok=True)
    os.makedirs(ORNADO, exist_ok=True)
    if "--de-novo" in sys.argv or not os.listdir(BASE):
        for f in glob.glob(os.path.join(ITENS, "*.png")):
            shutil.copy(f, BASE)
        for n in ("ic_golpe", "ic_pesado", "ic_empurrao", "ic_esquiva", "ic_render"):
            shutil.copy(os.path.join(PELE, n + ".png"), BASE)
        print("icones_acabamento: base refeita a partir dos renders")
    feitos = 0
    for f in sorted(glob.glob(os.path.join(BASE, "*.png"))):
        nome = os.path.basename(f)
        destino = os.path.join(ORNADO if nome.startswith("ic_") else ITENS, nome)
        acabar(Image.open(f)).save(destino)
        feitos += 1
    encaixes = {"encaixe_cabeca": "capuz_la", "encaixe_corpo": "camisa_linho", "encaixe_mao": "faca",
                "encaixe_mao2": "lamparina", "encaixe_acessorio": "bolsa_cinto"}
    for slot, item in encaixes.items():
        silhueta(item).save(os.path.join(ORNADO, slot + ".png"))
    print("icones_acabamento: %d ícones e %d silhuetas" % (feitos, len(encaixes)))


if __name__ == "__main__":
    main()
