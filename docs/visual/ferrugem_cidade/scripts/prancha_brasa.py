# R0-03: monta a prancha de estilo de Brasa-Velha (docs/visual/ferrugem_cidade/*.png). Tudo por script.
#   python docs/visual/ferrugem_cidade/scripts/prancha_brasa.py
# Antes: python docs/visual/ferrugem_cidade/scripts/render_turno.py (a pessoa de turno pelo pipeline do jogo).
import json, sys
from pathlib import Path
from PIL import Image, ImageDraw, ImageFont

AQUI = Path(__file__).resolve().parent
sys.path.insert(0, str(AQUI))
import iso, predios, rampas, materiais
from iso import Cena, hexrgb

RAIZ = AQUI.parents[3]
SAIDA = AQUI.parent
ARTE = RAIZ / 'assets/arte'
TURNO = RAIZ / 'build/r0-03/raiz/assets/arte/personagens/turno'
R = rampas.todas()
M = materiais.MATERIAIS
FUNDO = (58, 54, 52, 255)          # 3A3634, pedra escura: neutro, nem grama nem escória
TINTA = (216, 204, 176, 255)       # D8CCB0
TINTA2 = (163, 154, 138, 255)      # A39A8A


def fonte(t):
    for f in ('C:/Windows/Fonts/segoeui.ttf', 'C:/Windows/Fonts/arial.ttf', 'DejaVuSans.ttf'):
        try: return ImageFont.truetype(f, t)
        except OSError: pass
    return ImageFont.load_default()


F, FP, FG = fonte(15), fonte(12), fonte(22)


def escala(im, k): return im.resize((im.width * k, im.height * k), Image.NEAREST)


def quadro(nome, linha=1):
    im = Image.open(f'{nome}.png').convert('RGBA'); m = json.load(open(f'{nome}.json', encoding='utf-8'))
    fw, fh = m['frame']; y = fh * linha if im.height >= fh * (linha + 1) else 0
    return im.crop((0, y, fw, y + fh)), m['anchor']


# ------------------------------------------------------------------ silhuetas
def construcoes():
    """[(id, imagem, ponto do chão na imagem (X, Y): canto da frente da pegada)]"""
    out = []
    for nome, f, (W, D), alt in predios.CONSTRUCOES:
        im, (ox, oy) = iso.render(f(), M, R)
        out.append((nome, im, (int(ox + 32 * (W - D)), int(oy + 16 * (W + D))), f'{W}×{D} m, {alt:g} m'.replace('.', ',')))
    return out


def pessoa(nome, linha=1):
    im, a = quadro(nome, linha)
    return im, (int(a[0]), int(a[1]))


def faixa(itens, k, alt_rotulo=34, margem=22, chapado=False):
    """Itens [(rotulo, img, (gx, gy), sub)] com o ponto do chão numa linha de base comum."""
    acima = max(g[1] for _, im, g, _ in itens); abaixo = max(im.height - g[1] for _, im, g, _ in itens)
    W = sum(max(im.width * k, 120) for _, im, _, _ in itens) + margem * (len(itens) + 1)
    H = (acima + abaixo) * k + alt_rotulo + margem
    out = Image.new('RGBA', (W, H), FUNDO if not chapado else (196, 187, 168, 255))
    d = ImageDraw.Draw(out); x = margem
    for rot, im, g, sub in itens:
        if chapado:
            a = im.getchannel('A').point(lambda v: 255 if v > 200 else 0)
            im = Image.composite(Image.new('RGBA', im.size, (20, 16, 26, 255)), Image.new('RGBA', im.size, (0, 0, 0, 0)), a)
        out.alpha_composite(escala(im, k), (x, margem // 2 + (acima - g[1]) * k))
        d.text((x, H - alt_rotulo + 2), rot, font=F, fill=TINTA if not chapado else (20, 16, 26, 255))
        if sub: d.text((x, H - alt_rotulo + 18), sub, font=FP, fill=TINTA2 if not chapado else (58, 54, 52, 255))
        x += max(im.width * k, 120) + margem
    return out


def bloco_silhuetas(k=2):
    cs = construcoes()
    casa, ac = quadro(str(ARTE / 'construcoes/casa_pequena_a'), 0)
    pm = ("Pedra-Mansa: casa_pequena", casa, (int(ac[0]), int(ac[1]) + 80), '5×5 m, 4,7 m (sprite aprovado)')
    ap, aa = pessoa(str(ARTE / 'personagens/aprendiz'))
    tu, ta = pessoa(str(TURNO))
    gente = [('aprendiz', ap, aa, 'o jogador'), ('turno', tu, ta, 'roupa de forno')]
    bv = [(n, im, g, s) for n, im, g, s in cs]
    l1 = [pm] + gente + bv[:4]
    l2 = bv[4:] + gente
    return [faixa(l1, k), faixa(l2, k)], [faixa(l1, k, chapado=True), faixa(l2, k, chapado=True)], cs


# ------------------------------------------------------------------ materiais
def amostra_brasa(mat, tipo):
    c = Cena()
    if tipo == 'parede':
        c.parede((0, 6), (6, 6), 0, 6, mat, ab=[], fuligem=0.0, semente=5)
    elif tipo == 'telhado':
        c.duas_aguas(0, 0, 6, 6, 3, 6, mat, eixo='x', beiral=0, semente=7, oxid=0.4)
    elif tipo == 'chao':
        c.quad((0, 0, 0), (6, 0, 0), (6, 6, 0), (0, 6, 0), mat, t=(1, 0, 0), o=(0, 0, 0), semente=3)
    elif tipo == 'cilindro':
        c.parede((0, 6), (6, 6), 0, 6, mat, semente=2, azinhavre=0.3)
    im, _ = iso.render(c, M, R, borda=2, sombra=False)
    cx, cy = im.width // 2, im.height // 2
    return im.crop((cx - 32, cy - 32, cx + 32, cy + 32))


def bloco_peca(mat, tipo):
    """O material num objeto pequeno (luz e sombra): cubo, telhadinho, monte ou bacia."""
    c = Cena()
    if tipo == 'parede': c.caixa(0, 0, 1.6, 1.6, 0, 1.6, mat, topo=mat, semente=4)
    elif tipo == 'telhado':
        c.caixa(0, 0, 1.6, 1.6, 0, 0.9, 'tijolo', semente=4); c.empena((0, 1.6), (1.6, 1.6), 0.9, 1.9, 'tijolo')
        c.duas_aguas(0, 0, 1.6, 1.6, 0.9, 1.9, mat, eixo='y', beiral=0.2, semente=6, oxid=0.45)
    elif tipo == 'chao': c.monte(0.9, 0.9, 0.9, 0.8, 0.9, mat, passo=0.15, semente=4, jardim=0.5, jardim_z=0.5)
    elif tipo == 'cilindro': c.cilindro(0.8, 0.8, 0, 0.7, 0.45, 0.8, mat, n=24, tampa='cobre', semente=2, azinhavre=0.3)
    im, _ = iso.render(c, M, R, borda=2, sombra=False)
    return im


def bloco_materiais(k=3):
    vila = Image.open(RAIZ / 'docs/capturas/v8/vila_dia.png').convert('RGBA')
    pm = [('colmo', (150, 250)), ('enxaimel + reboco', (730, 100)), ('madeira', (720, 380)), ('pedra (lajota)', (820, 320))]
    bv = [('tijolo queimado', 'tijolo', 'parede', ['tijolo', 'tijolo_queimado', 'pedra']),
          ('ferro enferrujado', 'chapa_rebitada', 'parede', ['ferro', 'ferrugem']),
          ('chapa ondulada', 'chapa', 'telhado', ['chapa', 'ferrugem']),
          ('lousa', 'lousa', 'telhado', ['lousa', 'ardosia']),
          ('escória', 'escoria', 'chao', ['escoria', 'grama']),
          ('cobre', 'cobre', 'cilindro', ['cobre', 'azinhavre'])]
    cel = 64 * k; mg = 18
    W = mg + (len(pm) + len(bv)) * (cel + mg) + 40
    H = 60 + cel + mg + 130 + 170
    out = Image.new('RGBA', (W, H), FUNDO); d = ImageDraw.Draw(out)
    d.text((mg, 8), 'Pedra-Mansa (recorte de docs/capturas/v8/vila_dia.png, zoom 1)', font=F, fill=TINTA)
    x0b = mg + len(pm) * (cel + mg) + 40
    d.text((x0b, 8), 'Brasa-Velha (amostra pelo rasterizador da prancha, mesma densidade: 64 px = 1 m de parede)', font=F, fill=TINTA)
    x = mg
    for rot, (cx, cy) in pm:
        out.alpha_composite(escala(vila.crop((cx, cy, cx + 64, cy + 64)), k), (x, 36))
        d.text((x, 40 + cel), rot, font=F, fill=TINTA); x += cel + mg
    d.line([(x0b - 22, 30), (x0b - 22, H - 10)], fill=TINTA2, width=2)
    x = x0b
    for rot, mat, tipo, rs in bv:
        out.alpha_composite(escala(amostra_brasa(mat, tipo), k), (x, 36))
        d.text((x, 40 + cel), rot, font=F, fill=TINTA)
        yy = 64 + cel
        for r in rs:
            tons = R[r]; w = cel // max(len(tons), 1)
            for i, t in enumerate(tons):
                d.rectangle([x + i * w, yy, x + (i + 1) * w - 2, yy + 14], fill=hexrgb(t) + (255,))
            d.text((x, yy + 15), r, font=FP, fill=TINTA2); yy += 34
        pc = bloco_peca(mat, tipo)
        out.alpha_composite(escala(pc, 2), (x + (cel - pc.width * 2) // 2, H - 10 - pc.height * 2))
        x += cel + mg
    return out


# ------------------------------------------------------------------ rampas
def bloco_rampas():
    _, cores = rampas.paleta_v3(); novas = set(rampas.cores_novas())
    sw = 64; mg = 18
    linhas = rampas.PROPOSTAS
    H = 50 + len(linhas) * 118 + 40 + 28 * len(rampas.REUSO) + 20
    W = 1500
    out = Image.new('RGBA', (W, H), FUNDO); d = ImageDraw.Draw(out)
    d.text((mg, 10), f'Rampas propostas: {len(novas)} cores novas (teto 14). Moldura clara = cor nova; sem moldura = já está na v3.',
           font=F, fill=TINTA)
    y = 44
    import textwrap
    for nome, tons, porque in linhas:
        d.text((mg, y), nome, font=FG, fill=TINTA)
        for i, t in enumerate(tons):
            x = 170 + i * (sw + 8)
            d.rectangle([x, y, x + sw, y + sw], fill=hexrgb(t) + (255,))
            if t in novas: d.rectangle([x - 3, y - 3, x + sw + 3, y + sw + 3], outline=TINTA, width=2)
            d.text((x, y + sw + 4), t, font=FP, fill=TINTA if t in novas else TINTA2)
        for j, l in enumerate(textwrap.wrap(porque, 95)[:5]):
            d.text((170 + 5 * (sw + 8) + 20, y + j * 18), l, font=FP, fill=TINTA2)
        y += 118
    d.text((mg, y), 'Reaproveitadas da v3 (nenhuma cor nova):', font=F, fill=TINTA); y += 26
    for nome, tons, uso in rampas.REUSO:
        tons = tons or R[nome]
        for i, t in enumerate(tons): d.rectangle([170 + i * 26, y, 170 + i * 26 + 22, y + 20], fill=hexrgb(t) + (255,))
        d.text((mg, y + 2), nome, font=FP, fill=TINTA)
        d.text((170 + 7 * 26 + 10, y + 2), uso, font=FP, fill=TINTA2); y += 28
    return out


# ------------------------------------------------------------------ gente
def bloco_gente(k=4):
    ap, _ = quadro(str(ARTE / 'personagens/aprendiz'), 1)
    fe, _ = quadro(str(ARTE / 'personagens/ferreiro'), 1)
    ts = [quadro(str(TURNO), l)[0] for l in (1, 0, 3, 5)]
    itens = [('aprendiz (jogador)', ap), ('Doran, ferreiro de Pedra-Mansa', fe)] + \
            [(f'turno, direção {l}', t) for l, t in zip((1, 0, 3, 5), ts)]
    mg = 24; hmax = max(i.height for _, i in itens) * k
    W = sum(i.width * k for _, i in itens) + mg * (len(itens) + 1) + 60
    out = Image.new('RGBA', (W, hmax + 70), FUNDO); d = ImageDraw.Draw(out); x = mg
    for rot, im in itens:
        out.alpha_composite(escala(im, k), (x, 10 + hmax - im.height * k))
        d.text((x, hmax + 22), rot, font=FP, fill=TINTA); x += im.width * k + mg
        if rot.startswith('Doran'): x += 60
    return out


def bloco_referencias(w=420):
    ims = []
    for n in ('cidade_iso', 'rua', 'materiais', 'gente'):
        im = Image.open(SAIDA / f'referencias/{n}.jpg').convert('RGBA')
        ims.append((n, im.resize((w, int(im.height * w / im.width)), Image.LANCZOS)))
    mg = 16; out = Image.new('RGBA', (mg + len(ims) * (w + mg), ims[0][1].height + 50), FUNDO)
    d = ImageDraw.Draw(out)
    for i, (n, im) in enumerate(ims):
        out.alpha_composite(im, (mg + i * (w + mg), 8)); d.text((mg + i * (w + mg), im.height + 14), f'Dreamina: {n} (só referência)', font=FP, fill=TINTA2)
    return out


def empilhar(blocos, titulo):
    mg = 20
    W = max(b.width for _, b in blocos) + 2 * mg
    H = 60 + sum(b.height + 44 for _, b in blocos)
    out = Image.new('RGBA', (W, H), (30, 26, 34, 255)); d = ImageDraw.Draw(out)
    d.text((mg, 14), titulo, font=FG, fill=TINTA); y = 60
    for rot, b in blocos:
        d.text((mg, y), rot, font=F, fill=TINTA2); out.alpha_composite(b, (mg, y + 22)); y += b.height + 44
    return out


if __name__ == '__main__':
    cores, chapados, cs = bloco_silhuetas()
    sil = empilhar([('Na escala do jogo (1 px de arte = 2 px), pés e canto da frente da pegada na mesma linha', cores[0]),
                    ('', cores[1]), ('Só a silhueta', chapados[0]), ('', chapados[1])],
                   'Brasa-Velha: as 6 construções da fatia e a Velha, ao lado de Pedra-Mansa')
    sil.save(SAIDA / 'silhuetas.png')
    mat = bloco_materiais(); mat.save(SAIDA / 'materiais.png')
    ram = bloco_rampas(); ram.save(SAIDA / 'rampas.png')
    gen = bloco_gente(); gen.save(SAIDA / 'gente.png')
    ref = bloco_referencias()
    # a prancha geral: silhuetas em escala 1 (cabe na folha), o resto como nos arquivos
    c1, ch1, _ = bloco_silhuetas(k=1)
    pr = empilhar([('1. Silhuetas na escala do jogo (escala 1: 1 px = 1 px de arte; silhuetas.png tem a escala 2)', c1[0]),
                   ('', c1[1]), ('   só a silhueta', ch1[0]), ('', ch1[1]),
                   ('2. Materiais: Pedra-Mansa × Brasa-Velha (escala 3)', mat),
                   ('3. Rampas propostas', ram),
                   ('4. Pessoa de turno ao lado do aprendiz (pipeline do jogo, escala 4)', gen),
                   ('5. Referências da Dreamina (clima, material, silhueta; não são sprite)', ref)],
                  'R0-03 · Prancha de estilo de Brasa-Velha')
    pr.save(SAIDA / 'prancha.png')
    for n, im, g, s in cs: print(f'{n:20s} {im.width}×{im.height} px de arte  ({s})')
    print('prancha', pr.size, 'silhuetas', sil.size)
