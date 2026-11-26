"""F0-03: rampas propostas de Caldris (conta as cores novas contra tools/art/paleta.yaml) e a prancha
lado a lado com Brasa-Velha. Uso: python docs/visual/caldris/scripts/prancha.py"""
import re, yaml
from PIL import Image, ImageDraw
R = "docs/visual/"
pal = yaml.safe_load(open("tools/art/paleta.yaml", encoding="utf-8"))
existentes = {c for r in pal["rampas"].values() for c in r} | set(pal.get("soltas", []))
PROPOSTA = {  # escuro -> claro
    "tijolo_caldris": ["14101A", "241C22", "342630", "463440", "5A4652"],   # tijolo frio, fuligem, quase roxo (menos saturado que a referência)
    "ferro_pintado":  ["14101A", "1A2220", "26302C", "38443E", "50605A"],   # ferro pintado de preto-esverdeado
    "luz_gas":        ["6A7440", "A6B070", "D0D898", "EEF0C8"],             # chama de gás amarelo-esverdeada
    "vapor":          ["857D70", "A4AAAC", "C4CACA", "E2E6E4"],             # vapor frio, branco acinzentado
    "cantaria":       ["524C46", "6B645A", "857D70", "A39A8A", "C4BBA8", "D8CCB0"],  # pedra clara do Alto (só v3)
    "latao":          pal["rampas"]["latao"],                                 # medalha de turno, corrimão (v3)
    "cupula":         ["1C2A2E", "2E4448", "4A6466", "6E8684"],             # cobre com azinhavre = agua (v3)
    "zinco":          pal["rampas"]["chapa"],                                  # telhado de folha (0.2)
}
novas = sorted({c for r in PROPOSTA.values() for c in r} - existentes)
print("cores novas:", len(novas), novas)
def rgb(h): return tuple(int(h[i:i+2], 16) for i in (0, 2, 4))
W, H = 1600, 1700
img = Image.new("RGB", (W, H), (24, 20, 18)); d = ImageDraw.Draw(img)
pares = [("ferrugem_cidade/referencias/cidade_iso.jpg", "caldris/referencias/cidade_iso.jpg"),
         ("ferrugem_cidade/referencias/rua.jpg", "caldris/referencias/rua.jpg")]
y = 10
for a, b in pares:
    for i, p in enumerate((a, b)):
        im = Image.open(R + p).convert("RGB").resize((780, 585))
        img.paste(im, (10 + i * 800, y + 18))
        d.text((10 + i * 800, y), ("Brasa-Velha (0.2)" if i == 0 else "Fornal (0.3)") + " - " + p.split("/")[-1], fill=(220, 200, 170))
    y += 610
d.text((10, y), f"Rampas propostas de Caldris: {len(novas)} cores novas (teto 22); contorno branco = cor nova", fill=(220, 200, 170))
y += 22
for nome, r in PROPOSTA.items():
    d.text((10, y + 14), nome, fill=(220, 200, 170))
    for i, c in enumerate(r):
        x = 170 + i * 70
        d.rectangle([x, y, x + 62, y + 40], fill=rgb(c), outline=(255, 255, 255) if c in novas else None, width=2)
    y += 50 if nome != "zinco" else 0
img = img.crop((0, 0, W, min(H, y + 60)))
img.save(R + "caldris/prancha.png"); print(img.size)
