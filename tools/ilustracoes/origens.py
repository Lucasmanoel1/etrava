"""U2: ilustrações dos cartões de origem (ilustracao.origem_<id>), tiradas das capturas do próprio jogo.

Uso: python tools/ilustracoes/origens.py build/u2/u2
Lê fonte_<id>.png (1280x720, zoom 2: um pixel de arte = 2x2 de tela), recorta 512x160 de tela, reduz a
256x80 pixels de arte (o mesmo pixel da interface) e escurece as bordas em degraus, como a vinheta das folhas.
"""
import os
import sys

from PIL import Image

RAIZ = os.path.dirname(os.path.dirname(os.path.dirname(os.path.abspath(__file__))))
# id -> canto de cima à esquerda do recorte, em pixels de tela da captura
RECORTES = {
    "pedra_mansa": (566, 236),
    "fornal": (762, 210),
}
W, H = 512, 160
DEGRAUS = [0.42, 0.28, 0.16, 0.07]


def vinheta(im):
    px = im.load()
    for i, a in enumerate(DEGRAUS):
        for x in range(i * 2, im.width - i * 2):
            for y in (range(i * 2, i * 2 + 2)):
                for yy in (y, im.height - 1 - y):
                    r, g, b = px[x, yy][:3]
                    px[x, yy] = (round(r * (1 - a)), round(g * (1 - a)), round(b * (1 - a)), 255)
        for y in range(i * 2 + 2, im.height - i * 2 - 2):
            for x in range(i * 2, i * 2 + 2):
                for xx in (x, im.width - 1 - x):
                    r, g, b = px[xx, y][:3]
                    px[xx, y] = (round(r * (1 - a)), round(g * (1 - a)), round(b * (1 - a)), 255)


def main(pasta):
    for oid, (x, y) in RECORTES.items():
        fonte = Image.open(os.path.join(pasta, f"fonte_{oid}.png")).convert("RGBA")
        im = fonte.crop((x, y, x + W, y + H)).resize((W // 2, H // 2), Image.NEAREST)
        vinheta(im)
        saida = os.path.join(RAIZ, "assets", "ilustracoes", f"origem_{oid}.png")
        im.save(saida)
        print("gravado", saida, im.size)


if __name__ == "__main__":
    main(sys.argv[1] if len(sys.argv) > 1 else os.path.join(RAIZ, "build", "u2", "u2"))
