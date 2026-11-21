# R0-03: renderiza a pessoa de turno (fichas/turno.yaml) pelo pipeline do jogo (Blender + pixelizador),
# numa raiz falsa em build/r0-03/raiz, para a ficha não entrar no jogo nem no manifesto.
#   python docs/visual/ferrugem_cidade/scripts/render_turno.py
# Saída: build/r0-03/raiz/assets/arte/personagens/turno.png (+ .json). Um processo do Blender só.
import os, shutil, subprocess, sys
from pathlib import Path

RAIZ_JOGO = Path(__file__).resolve().parents[4]
RAIZ = RAIZ_JOGO / 'build/r0-03/raiz'
AQUI = Path(__file__).resolve().parent

if RAIZ.exists():
    shutil.rmtree(RAIZ / 'tools', ignore_errors=True)
(RAIZ / 'tools').mkdir(parents=True, exist_ok=True)
(RAIZ / 'assets/manifest').mkdir(parents=True, exist_ok=True)
shutil.copytree(RAIZ_JOGO / 'tools/art', RAIZ / 'tools/art')
shutil.copytree(RAIZ_JOGO / 'tools/blender', RAIZ / 'tools/blender',
                ignore=shutil.ignore_patterns('*.yaml'))  # só o código e as texturas; nenhuma ficha do jogo
for f in (RAIZ_JOGO / 'tools/blender').rglob('*.yaml'):
    # fichas auxiliares que o código lê (não as de objeto): copiar as que não têm `tipo:`
    if 'tipo:' not in f.read_text(encoding='utf-8'):
        d = RAIZ / 'tools/blender' / f.relative_to(RAIZ_JOGO / 'tools/blender')
        d.parent.mkdir(parents=True, exist_ok=True)
        shutil.copy(f, d)
(RAIZ / 'tools/blender/personagens').mkdir(parents=True, exist_ok=True)
shutil.copy(AQUI / 'fichas/turno.yaml', RAIZ / 'tools/blender/personagens/turno.yaml')
if (RAIZ_JOGO / 'local.properties').exists():
    shutil.copy(RAIZ_JOGO / 'local.properties', RAIZ / 'local.properties')

# classpath do :tools pelo Gradle (init script que só imprime o caminho)
init = RAIZ / 'cp.init.gradle'
init.write_text('''allprojects { p -> if (p.path == ':tools') { p.afterEvaluate {
  p.tasks.register('imprimirCp') { dependsOn 'classes'; doLast { println 'CP=' + p.sourceSets.main.runtimeClasspath.asPath } } } } }
''', encoding='utf-8')
gw = str(RAIZ_JOGO / ('gradlew.bat' if os.name == 'nt' else 'gradlew'))
out = subprocess.run([gw, '-q', '-I', str(init), ':tools:imprimirCp'], cwd=RAIZ_JOGO, capture_output=True, text=True,
                     encoding='utf-8', errors='replace')
cp = next((l[3:] for l in out.stdout.splitlines() if l.startswith('CP=')), None)
if not cp:
    print(out.stdout, out.stderr); sys.exit(1)
r = subprocess.run(['java', '-Dstdout.encoding=UTF-8', '-Djava.awt.headless=true', '-Xmx6g', '-cp', cp,
                    'etrava.tools.art.pixel.RenderArt', str(RAIZ), 'render', '--so=turno', '--processos=1'], cwd=RAIZ_JOGO)
sys.exit(r.returncode)
