# Compara duas pastas de capturas, PNG a PNG, pixel a pixel.
#   python tools/revisao/comparar_capturas.py PASTA_A PASTA_B [--ignorar nome1,nome2]
# Sai com código 1 se houver diferentes ou faltando.
import os
import sys
from PIL import Image, ImageChops

# Cenas que variam sem nada ter mudado (nome sem .png, com o motivo):
IGNORAR = [
    'contato',  # folha de contato: só reúne as outras capturas
]


def main():
    args = sys.argv[1:]
    extra = []
    if '--ignorar' in args:
        i = args.index('--ignorar')
        extra = [n for n in args[i + 1].split(',') if n]
        del args[i:i + 2]
    if len(args) != 2:
        print('uso: comparar_capturas.py PASTA_A PASTA_B [--ignorar nome1,nome2]')
        return 2
    a_dir, b_dir = args
    ign = {n.removesuffix('.png') for n in IGNORAR + extra}

    def nomes(d):
        return {f[:-4] for f in os.listdir(d) if f.lower().endswith('.png')} - ign

    na, nb = nomes(a_dir), nomes(b_dir)
    iguais = difer = falta = 0
    for n in sorted(na | nb):
        if n not in na or n not in nb:
            print(f'{n}: faltando em {"A" if n not in na else "B"}')
            falta += 1
            continue
        a = Image.open(f'{a_dir}/{n}.png').convert('RGBA')
        b = Image.open(f'{b_dir}/{n}.png').convert('RGBA')
        if a.size != b.size:
            print(f'{n}: tamanhos diferentes {a.size} x {b.size}')
            difer += 1
            continue
        diff = ImageChops.difference(a, b)
        caixa = diff.getbbox()
        if caixa is None:
            iguais += 1
            continue
        # conta pixels com qualquer canal diferente
        r, g, bl, al = diff.split()
        m = ImageChops.lighter(ImageChops.lighter(r, g), ImageChops.lighter(bl, al)).point(lambda v: 255 if v else 0)
        pixels = m.histogram()[255]
        x0, y0, x1, y1 = caixa
        print(f'{n}: {pixels} pixels, caixa {x0},{y0}–{x1 - 1},{y1 - 1}')
        difer += 1
    print(f'{iguais} iguais, {difer} diferentes, {falta} faltando')
    return 1 if difer + falta else 0


sys.exit(main())
