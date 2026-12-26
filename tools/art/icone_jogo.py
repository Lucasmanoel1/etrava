"""Ícone do jogo (etapa 10 da demo): o D do logotipo, em brasa, sobre couro escuro.

python tools/art/icone_jogo.py [pasta de saída]
Grava icone_16/32/48/128.png (janela, em game-client/src/main/resources/etrava) e etrava.ico
(executável, em game-client/pacote). Amplia só por vizinho mais próximo; 32 e 16 são reduções.
"""
import sys
from pathlib import Path
from PIL import Image, ImageDraw

RAIZ = Path(__file__).resolve().parents[2]
E_NO_LOGO = (198, 30, 232, 67)          # a letra D de "DE" em peles/ferrugem/logo.png (D-232)
FUNDO, BORDA, BRASA = (28, 22, 19, 255), (12, 9, 8, 255), (150, 84, 32, 255)


def base():
    """64 x 64 px de arte."""
    im = Image.new("RGBA", (64, 64), (0, 0, 0, 0))
    d = ImageDraw.Draw(im)
    d.rounded_rectangle((0, 0, 63, 63), 7, fill=BORDA)
    d.rounded_rectangle((2, 2, 61, 61), 5, fill=BRASA)
    d.rounded_rectangle((4, 4, 59, 59), 4, fill=FUNDO)
    letra = Image.open(RAIZ / "assets/ui/peles/ferrugem/logo.png").convert("RGBA").crop(E_NO_LOGO)
    im.alpha_composite(letra, ((64 - letra.width) // 2, (64 - letra.height) // 2))
    return im


def pequeno():
    """48 x 48, com a letra ocupando quase tudo: para 16, 32 e 48 px."""
    im = Image.new("RGBA", (48, 48), (0, 0, 0, 0))
    ImageDraw.Draw(im).rounded_rectangle((0, 0, 47, 47), 5, fill=FUNDO)
    letra = Image.open(RAIZ / "assets/ui/peles/ferrugem/logo.png").convert("RGBA").crop(E_NO_LOGO)
    im.alpha_composite(letra, ((48 - letra.width) // 2, (48 - letra.height) // 2))
    return im


def main():
    saida = Path(sys.argv[1]) if len(sys.argv) > 1 else None
    png = saida or RAIZ / "game-client/src/main/resources/etrava"
    ico = saida or RAIZ / "game-client/pacote"
    png.mkdir(parents=True, exist_ok=True)
    ico.mkdir(parents=True, exist_ok=True)
    grande, miudo = base(), pequeno()
    def em(n):
        b = miudo if n <= 48 else grande
        return b.resize((n, n), Image.NEAREST if n % b.width == 0 else Image.LANCZOS)
    for n in (16, 32, 48, 128):
        em(n).save(png / f"icone_{n}.png")
    tamanhos = (256, 128, 64, 48, 32, 16)
    em(256).save(ico / "etrava.ico", sizes=[(n, n) for n in tamanhos], append_images=[em(n) for n in tamanhos[1:]])


if __name__ == "__main__":
    main()
