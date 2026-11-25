# R8-03: prancha do cão de guarda ao lado do lobo, 8 direções, parado e atacando (bote, quadro do golpe).
#   python tools/revisao/prancha_cao.py SAIDA [ESCALA=3]
import sys, json
from PIL import Image
saida = sys.argv[1]; E = int(sys.argv[2]) if len(sys.argv) > 2 else 3
def folha(n):
    return Image.open(f'assets/arte/personagens/{n}.png').convert('RGBA'), json.load(open(f'assets/arte/personagens/{n}.json'))
linhas = []
for anim, f in (('parado', 0), ('bote', 3)):
    for n in ('lobo', 'cao'):
        im, m = folha(n); fw, fh = m['frame']; col = m['animations'][anim]['start'] + f
        linhas.append([im.crop((col * fw, d * fh, (col + 1) * fw, (d + 1) * fh)).resize((fw * E, fh * E), Image.NEAREST) for d in range(8)])
cw = max(i.width for l in linhas for i in l) + 8; ch = max(i.height for l in linhas for i in l) + 8
out = Image.new('RGBA', (cw * 8, ch * len(linhas)), (70, 78, 52, 255))
for r, l in enumerate(linhas):
    for c, i in enumerate(l):
        out.alpha_composite(i, (c * cw + (cw - i.width) // 2, r * ch + ch - 4 - i.height))
out.save(saida); print(out.size)
