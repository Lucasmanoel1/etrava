# R0-03: as medidas do prancha_geral.py (fração de contorno e saturação média) para o blockout de
# Brasa-Velha e a pessoa de turno, e a conferência de que todo pixel opaco é cor da v3 ou de rampa proposta.
#   python docs/visual/ferrugem_cidade/scripts/medidas.py
import ast, sys
from pathlib import Path
from PIL import Image

AQUI = Path(__file__).resolve().parent
sys.path.insert(0, str(AQUI))
import iso, predios, rampas, materiais

RAIZ = AQUI.parents[3]
fonte = (RAIZ / 'tools/revisao/prancha_geral.py').read_text(encoding='utf-8')
mod = ast.parse(fonte)
ns = {}
exec('import colorsys\n' + ast.unparse([n for n in mod.body if isinstance(n, ast.FunctionDef) and n.name == 'medidas'][0]), ns)
medidas = ns['medidas']

_, v3 = rampas.paleta_v3()
permitidas = v3 | set(rampas.cores_novas())
R = rampas.todas()
fora = 0
ms = []
for nome, f, _, _ in predios.CONSTRUCOES:
    im, _ = iso.render(f(), materiais.MATERIAIS, R)
    m = medidas(im); ms.append(m)
    cores = {'%02X%02X%02X' % p[:3] for p in im.get_flattened_data() if p[3] == 255}
    ruins = cores - permitidas; fora += len(ruins)
    print(f'    {nome:22s} contorno {m[0]:.3f}  saturação {m[1]:.3f}  cores {len(cores):3d}  fora da paleta {len(ruins)}')
print(f'construções Brasa-Velha  contorno {sum(m[0] for m in ms) / len(ms):.3f}  saturação {sum(m[1] for m in ms) / len(ms):.3f}')
t = Image.open(RAIZ / 'build/r0-03/raiz/assets/arte/personagens/turno.png').convert('RGBA').crop((0, 57, 24, 114))
m = medidas(t)
print(f'pessoa de turno (dir. 1) contorno {m[0]:.3f}  saturação {m[1]:.3f}')
print(f'cores fora da paleta v3 + propostas: {fora}')
