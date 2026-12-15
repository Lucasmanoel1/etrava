"""Fase U — U1-01: gera o kit da interface (as duas peles) de ponta a ponta.

Uso (na raiz do projeto):
    python tools/blender/ui/gerar_kit.py            # ou: ./gradlew :tools:uiKit
Variáveis: BLENDER (caminho do blender.exe), ETRAVA_PYTHON não é preciso aqui (usa o python que roda este script).

Passos: Blender (`kit.py`, ~1,5 min, um processo só) renderiza em build/u1/render; `kit_pixeliza.py` reduz,
regulariza os 9-patches e escreve assets/ui/peles/<pele>/*.png, assets/config/ui_peles.yaml e
docs/capturas/u1/prancha_kit.png. Depois, para registrar os IDs novos no manifesto: `./gradlew :tools:generateUi`.
`--so-pixel` pula o Blender e repixeliza o que já foi renderizado.
"""
import os
import subprocess
import sys

RAIZ = os.path.abspath(os.path.join(os.path.dirname(__file__), "..", "..", ".."))
BLENDER = os.environ.get("BLENDER", "C:/Program Files/Blender Foundation/Blender 5.3/blender.exe")
REN = os.path.join(RAIZ, "build", "u1", "render")


def main():
    if "--so-pixel" not in sys.argv:
        os.makedirs(REN, exist_ok=True)
        subprocess.run([BLENDER, "-b", "--factory-startup", "-noaudio", "-P", os.path.join(RAIZ, "tools/blender/ui/kit.py"), "--", REN],
                       check=True, cwd=RAIZ)
    subprocess.run([sys.executable, "-I", os.path.join(RAIZ, "tools/blender/ui/kit_pixeliza.py"), RAIZ, REN], check=True, cwd=RAIZ)


if __name__ == "__main__":
    main()
