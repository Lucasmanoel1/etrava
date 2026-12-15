"""Fase U — U0: pixeliza as peças renderizadas em 4x (`u0_pecas.py`) para o tamanho de arte.

Uso: python -I tools/blender/ui/u0_pixeliza.py <pasta_render> <pasta_saida>

Média em caixa 4x4 com alfa pré-multiplicado, alfa cortado em 0/255, cores reduzidas por peça (paleta
adaptativa) e, nos ícones, contorno escuro de 1 px. Prancha de conferência em <saida>/prancha_pecas.png.
"""
import os
import sys

import numpy as np
from PIL import Image

ESCALA = 4
CONTORNO = (18, 12, 10, 255)


def reduzir(im):
    a = np.asarray(im.convert("RGBA"), dtype=np.float64) / 255.0
    h, w = a.shape[0] // ESCALA, a.shape[1] // ESCALA
    a = a[: h * ESCALA, : w * ESCALA]
    rgb, al = a[..., :3] * a[..., 3:4], a[..., 3:4]
    rgb = rgb.reshape(h, ESCALA, w, ESCALA, 3).mean(axis=(1, 3))
    al = al.reshape(h, ESCALA, w, ESCALA, 1).mean(axis=(1, 3))
    cor = np.where(al > 1e-4, rgb / np.maximum(al, 1e-4), 0)
    saida = np.concatenate([cor, (al > 0.5).astype(np.float64)], axis=2)
    return Image.fromarray((np.clip(saida, 0, 1) * 255).astype(np.uint8), "RGBA")


def quantizar(im, n):
    alfa = im.getchannel("A")
    q = im.convert("RGB").quantize(colors=n, method=Image.Quantize.MEDIANCUT, dither=Image.Dither.NONE).convert("RGB")
    q.putalpha(alfa)
    return q


def contorno(im):
    a = np.asarray(im).copy()
    op = a[..., 3] > 0
    viz = np.zeros_like(op)
    viz[1:] |= op[:-1]; viz[:-1] |= op[1:]; viz[:, 1:] |= op[:, :-1]; viz[:, :-1] |= op[:, 1:]
    borda = viz & ~op
    a[borda] = CONTORNO
    return Image.fromarray(a, "RGBA")


def main():
    ent, sai = sys.argv[1], sys.argv[2]
    feitos = []
    for raiz, _, arqs in os.walk(ent):
        for f in sorted(arqs):
            if not f.endswith(".png"):
                continue
            rel = os.path.relpath(os.path.join(raiz, f), ent)
            im = reduzir(Image.open(os.path.join(raiz, f)))
            icone = rel.startswith("icones")
            im = quantizar(im, 14 if icone else 28)
            if icone:
                # ícone: recorta 1 px para dar lugar ao contorno
                im = contorno(im)
            dest = os.path.join(sai, rel)
            os.makedirs(os.path.dirname(dest), exist_ok=True)
            im.save(dest)
            feitos.append((rel, im))
    # prancha: cada peça em 3x sobre cinza médio
    z = 3
    larg = 1500
    x = y = 10
    linha = 0
    pos = []
    for rel, im in feitos:
        w, h = im.width * z, im.height * z
        if x + w > larg:
            x, y = 10, y + linha + 24
            linha = 0
        pos.append((x, y, rel, im))
        x += w + 16
        linha = max(linha, h)
    pr = Image.new("RGB", (larg, y + linha + 20), (58, 56, 54))
    for x, y, rel, im in pos:
        g = im.resize((im.width * z, im.height * z), Image.NEAREST)
        pr.paste(g, (x, y), g)
    pr.save(os.path.join(sai, "prancha_pecas.png"))
    print("pixelizadas:", len(feitos))


if __name__ == "__main__":
    main()
