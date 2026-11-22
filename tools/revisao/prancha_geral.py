# Prancha geral do V8 (passe de consistência): um exemplar de cada categoria, lado a lado, na mesma
# escala (1 px de arte = ESCALA px), com os pés na mesma linha, metade sobre grama e metade sobre pedra.
#   python tools/revisao/prancha_geral.py SAIDA [ESCALA=2]
# Também imprime, por categoria, a fração de pixels de contorno (os mais escuros na borda da
# silhueta) e a saturação média: serve para achar quem destoa (contorno grosso, rampa saturada).
import sys, json, colorsys
from PIL import Image, ImageDraw

saida = sys.argv[1]
E = int(sys.argv[2]) if len(sys.argv) > 2 else 2
ARTE = 'assets/arte/'
DIR = int(sys.argv[3]) if len(sys.argv) > 3 else 1  # linha da folha de personagem

LINHAS = [
    ('gente', ['personagens/' + n for n in ('aprendiz', 'avel', 'nalia', 'curandeira', 'ferreiro', 'registrador',
                                           'agrimensora', 'estranho', 'pipo', 'taberneira', 'saqueador')]),
    ('criaturas e objetos', ['personagens/lobo', 'personagens/vulto', 'objetos/poco', 'objetos/carroca', 'objetos/barril',
                             'objetos/lampiao', 'objetos/banca_a', 'objetos/forja', 'objetos/lapide_a', 'objetos/feno_a']),
    ('móveis', ['moveis/' + n for n in ('mesa_a', 'mesa_longa', 'balcao', 'lareira', 'bancada', 'mo', 'cama_a', 'bau', 'ervas')]),
    ('natureza', ['natureza/' + n for n in ('carvalho_adulto', 'pinheiro_alto', 'salgueiro_a', 'betula_adulta', 'macieira_a',
                                            'nalia_morta', 'sabugueiro_a', 'zimbro_a')]),
    ('Brasa-Velha', ['construcoes/' + n for n in ('bv_cadinho', 'bv_casa_pratico', 'bv_casa_tijolo_a', 'bv_entreposto',
                                                  'bv_forno_de_todos', 'bv_forno_morto', 'bv_velha')]
                    + ['personagens/' + n for n in ('juna_calder', 'garran', 'ilda', 'dalva')]),
    ('construções', ['construcoes/' + n for n in ('casa_oficina', 'casa_pequena_a', 'casa_moinho')]),
]
ICONES = ['faca', 'martelo', 'lamparina', 'pao', 'queijo', 'cerveja', 'ervas', 'gibao_couro', 'chapeu_feltro',
          'papeis_avel', 'pele_lobo', 'lasca_fibra', 'corda', 'pregos']
UI = ['painel_madeira', 'pergaminho', 'couro', 'botao', 'botao_sobre', 'aba_ativa', 'moldura_icone', 'moldura_retrato',
      'barra_vida', 'sol', 'lua', 'bolsa', 'cursor_apontar', 'cursor_falar', 'cursor_atacar']


def quadro(nome):
    im = Image.open(ARTE + nome + '.png').convert('RGBA')
    m = json.load(open(ARTE + nome + '.json', encoding='utf-8'))
    fw, fh = m['frame']
    y = fh * DIR if nome.startswith('personagens/') and im.height >= fh * (DIR + 1) else 0
    return im.crop((0, y, fw, y + fh))


def medidas(im):
    """Fração de contorno (pixel opaco de valor < 0,22 vizinho do vazio) e saturação média dos opacos."""
    px = im.load(); w, h = im.size
    op = borda = 0; sat = 0.0
    for y in range(h):
        for x in range(w):
            r, g, b, a = px[x, y]
            if a < 200: continue
            op += 1
            sat += colorsys.rgb_to_hsv(r / 255, g / 255, b / 255)[1]
            if max(r, g, b) < 56 and any(not (0 <= x + dx < w and 0 <= y + dy < h) or px[x + dx, y + dy][3] < 200
                                         for dx, dy in ((1, 0), (-1, 0), (0, 1), (0, -1))):
                borda += 1
    return (borda / op, sat / op) if op else (0, 0)


def media(ms, i):
    return sum(m[i] for m in ms) / len(ms)


blocos = []
for titulo, nomes in LINHAS:
    qs = [quadro(n) for n in nomes]
    ms = [medidas(q) for q in qs]
    print(f'{titulo:22s} contorno {media(ms, 0):.3f}  saturação {media(ms, 1):.3f}')
    for n, m in zip(nomes, ms): print(f'    {n:34s} {m[0]:.3f} {m[1]:.3f}')
    blocos.append((titulo, qs))
ics = [Image.open(f'{ARTE}itens/{n}.png').convert('RGBA') for n in ICONES]
ms = [medidas(i) for i in ics]
print(f'{"ícones":22s} contorno {media(ms, 0):.3f}  saturação {media(ms, 1):.3f}')
uis = [Image.open(f'assets/ui/{n}.png').convert('RGBA') for n in UI]
uis = [i.crop((0, 0, min(i.width, 96), min(i.height, 64))) for i in uis]

M = 12
larg = max(max(sum(q.width for q in qs) * E + M * (len(qs) + 1) for _, qs in blocos),
           sum(i.width for i in ics) * E + M * (len(ics) + 1), sum(i.width for i in uis) * E + M * (len(uis) + 1))
alt = sum(max(q.height for q in qs) * E + 30 for _, qs in blocos) + 2 * (64 * E + 30) + M
out = Image.new('RGBA', (larg, alt), (62, 74, 46, 255))
d = ImageDraw.Draw(out)
d.rectangle([larg // 2, 0, larg, alt], fill=(110, 108, 104, 255))   # metade sobre pedra
y = M
for titulo, qs in blocos + [('ícones', ics), ('interface', uis)]:
    h = max(q.height for q in qs) * E
    d.text((M, y), titulo, fill=(236, 226, 200, 255))
    x = M
    for im in qs:
        im2 = im.resize((im.width * E, im.height * E), Image.NEAREST)
        out.alpha_composite(im2, (x, y + 16 + h - im2.height))
        x += im2.width + M
    y += h + 30
out.crop((0, 0, larg, y)).save(saida)
print(larg, y)
