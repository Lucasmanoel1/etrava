# Portão final (VT-14): cada captura do M8 ao lado da mesma cena no V8.
#   python tools/revisao/lado_a_lado.py   → docs/capturas/v8/comparacao/<cena>.png e todas.png
import os, sys
from PIL import Image, ImageDraw

M8, V8 = 'docs/capturas/m8', 'docs/capturas/v8'
ROTULOS = ('M8', 'V8')
PARES = [('vila_dia', 'vila_dia'), ('vila_noite', 'vila_noite'), ('taverna', 'taverna'), ('posto', 'posto'),
         ('estrutura', 'estrutura'), ('menu', 'menu'), ('dialogo', 'conversa'), ('mochila', 'mochila')]
if len(sys.argv) > 1 and sys.argv[1] == 'r2':   # R2-07: Pedra-Mansa (vila) × Brasa-Velha, por hora
    M8 = V8 = 'docs/capturas/r2'
    ROTULOS = ('Pedra-Mansa', 'Brasa-Velha')
    PARES = [(f'vila_{h}', f'bv_{h}') for h in ('dia', 'entardecer', 'noite')]
os.makedirs(V8 + '/comparacao', exist_ok=True)
linhas = []
for antes, depois in PARES:
    a = Image.open(f'{M8}/{antes}.png').convert('RGB')
    b = Image.open(f'{V8}/{depois}.png').convert('RGB')
    if b.size != a.size: b = b.resize(a.size, Image.NEAREST)
    w, h = a.size
    out = Image.new('RGB', (2 * w + 12, h + 26), (24, 22, 28))
    out.paste(a, (0, 26)); out.paste(b, (w + 12, 26))
    d = ImageDraw.Draw(out)
    d.text((8, 7), f'{ROTULOS[0]} — {antes}', fill=(230, 220, 190)); d.text((w + 20, 7), f'{ROTULOS[1]} — {depois}', fill=(230, 220, 190))
    out.save(f'{V8}/comparacao/{depois}.png')
    linhas.append(out.resize((out.width // 2, out.height // 2), Image.LANCZOS))
todas = Image.new('RGB', (linhas[0].width, sum(l.height for l in linhas)), (24, 22, 28))
y = 0
for l in linhas:
    todas.paste(l, (0, y)); y += l.height
todas.save(f'{V8}/comparacao/todas.png')
print(len(PARES), 'pares em', V8 + '/comparacao')
