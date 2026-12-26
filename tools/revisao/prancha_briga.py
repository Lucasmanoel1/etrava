# BRIGA-04: pranchas da briga. python tools/revisao/prancha_briga.py SAIDA.png ESCALA LINHA...
# LINHA = folha:anim[:quadros[:dirs]] (listas com vírgula, ou * = todos), ex.: brigao:golpe_soco:*:0,2
# Mais folhas somadas com + desenham camadas por cima, casadas pela âncora: aprendiz+aprendiz_c_faca_faca:golpe_soco:*:0
# Cada LINHA vira uma linha; entre direções fica um vão. sub/nome (ex.: itens/garrafa) desenha o sprite inteiro.
import json
import sys

from PIL import Image, ImageDraw

saida, esc = sys.argv[1], int(sys.argv[2])


def folha(nome):
    p = "assets/arte/" + (nome if "/" in nome else "personagens/" + nome)
    return Image.open(p + ".png").convert("RGBA"), json.load(open(p + ".json", encoding="utf-8"))


def celulas(linha):
    if "/" in linha:
        return [folha(n)[0] for n in linha.split(",")]
    p = (linha.split(":") + ["*", "*"])[:4]
    camadas = [folha(n) for n in p[0].split("+")]
    an = camadas[0][1]["animations"][p[1]]
    qs = range(an["frames"]) if p[2] == "*" else [int(x) for x in p[2].split(",")]
    ds = range(camadas[0][1]["directions"]) if p[3] == "*" else [int(x) for x in p[3].split(",")]
    out = []
    for d in ds:
        for q in qs:
            cel = Image.new("RGBA", (104, 112), (0, 0, 0, 0))
            for img, m in camadas:
                fw, fh = m["frame"]
                x, y = (m["animations"][p[1]]["start"] + q) * fw, d * fh
                tmp = Image.new("RGBA", cel.size, (0, 0, 0, 0))
                tmp.paste(img.crop((x, y, x + fw, y + fh)), (int(52 - m["anchor"][0]), int(86 - m["anchor"][1])))
                cel.alpha_composite(tmp)
            out.append(cel)
        out.append(None)
    return out[:-1]


linhas = [(l, celulas(l)) for l in sys.argv[3:]]
prontas = []
for nome, cs in linhas:
    # corte comum da linha, para não sobrar vazio
    ims = [c for c in cs if c is not None]
    if "/" not in nome:
        cx = [c.getbbox() for c in ims if c.getbbox()]
        cx = (min(b[0] for b in cx) - 1, min(b[1] for b in cx) - 1, max(b[2] for b in cx) + 1, max(b[3] for b in cx) + 1)
        cs = [None if c is None else c.crop(cx) for c in cs]
    prontas.append((nome, [None if c is None else c.resize((c.width * esc, c.height * esc), Image.NEAREST) for c in cs]))
W = max(sum(10 if c is None else c.width + 2 for c in cs) for _, cs in prontas) + 8
H = sum(max(c.height for c in cs if c is not None) + 18 for _, cs in prontas)
out = Image.new("RGBA", (max(W, 260), H), (74, 70, 66, 255))
dr, y = ImageDraw.Draw(out), 0
for nome, cs in prontas:
    dr.text((4, y + 2), nome, fill=(220, 210, 190, 255))
    h, x = max(c.height for c in cs if c is not None), 4
    for c in cs:
        if c is None:
            x += 10
            continue
        out.alpha_composite(c, (x, y + 16 + h - c.height))
        x += c.width + 2
    y += h + 18
out.save(saida)
print(saida, out.size)
