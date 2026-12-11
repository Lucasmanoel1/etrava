# F5-03: prancha do elenco de Fornal (frame parado de cada um, mesma escala, fundo de pedra da rua do Fundo).
# Uso: python tools/revisao/prancha_elenco.py SAIDA ESCALA [FUNDO.png]
import sys, json
from PIL import Image
IDS = ["fn_supervisor", "fn_colega", "fn_gerst", "fn_jonas", "fn_emil", "fn_trenk",
       "fn_adal", "fn_lom", "fn_ruhl", "fn_ambulante", "fn_varn"]
saida, esc = sys.argv[1], int(sys.argv[2])
fundo = Image.open(sys.argv[3]).convert("RGBA") if len(sys.argv) > 3 else None
ims = []
for n in IDS:
    im = Image.open(f"assets/arte/personagens/{n}.png").convert("RGBA")
    fw, fh = json.load(open(f"assets/arte/personagens/{n}.json"))["frame"]
    ims.append(im.crop((0, 0, fw, fh)).resize((fw * esc, fh * esc), Image.NEAREST))
cel = max(i.width for i in ims) + 24
alt = max(i.height for i in ims) + 40
W, H = cel * 6, alt * 2
out = Image.new("RGBA", (W, H), (60, 58, 56, 255))
if fundo:
    for x in range(0, W, fundo.width):
        for y in range(0, H, fundo.height):
            out.paste(fundo, (x, y))
for k, i in enumerate(ims):
    cx = (k % 6) * cel + (cel - i.width) // 2
    base = (k // 6 + 1) * alt - 14
    out.alpha_composite(i, (cx, base - i.height))
out.save(saida)
print(out.size)
