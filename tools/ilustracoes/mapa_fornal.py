"""D-262: o mapa desenhado de Fornal (ilustracao.cidade_fornal), tirado dos próprios mapas do jogo.

Uso: python tools/ilustracoes/mapa_fornal.py
Lê a colisão e o terreno das três áreas de rua, apaga o que é miudeza (banca, barril, poste), desenha quarteirões,
canal e pontes sobre pergaminho e escreve assets/ilustracoes/cidade_fornal.png. Junto sai
assets/config/mapa_cidade.yaml: onde fica cada bairro e cada porta, em fração da imagem (x para a direita, y para
baixo). Rode de novo quando um dos mapas de rua mudar.
"""
import json
import os
import random

import yaml
from PIL import Image

RAIZ = os.path.dirname(os.path.dirname(os.path.dirname(os.path.abspath(__file__))))
W, H = 520, 360
# área -> canto de cima à esquerda no desenho, o recorte do mapa (tiles) e os pixels por tile: o Meio em cima, o Fundo embaixo,
# a Rua das Lanternas ao lado, mais ampliada porque é pequena e cheia de porta, sem o bairro que só se vê por cima do muro
BAIRROS = {"fornal_meio": ((14, 14), (0, 0, 96, 70), 2),
           "fornal_fundo": ((14, 178), (0, 0, 112, 84), 2),
           "fornal_lanternas": ((254, 150), (0, 18, 84, 33), 3)}
# passagens entre bairros: (área, ponto) a (área, ponto)
PASSAGENS = [(("fornal_fundo", "escada"), ("fornal_meio", "escada_fundo")),
             (("fornal_fundo", "rua_leste"), ("fornal_lanternas", "ladeira")),
             (("fornal_fundo", "beco_lanternas"), ("fornal_lanternas", "beco"))]
PAPEL, PAPEL_2 = (205, 183, 140), (196, 173, 130)
TINTA, CASA, CASA_2 = (58, 38, 28), (128, 90, 66), (112, 76, 56)
AGUA, AGUA_2 = (92, 116, 130), (112, 136, 146)
MENOR_QUE = 30                                 # blocos menores que isto (tiles) são miudeza de rua


def ler(area):
    with open(os.path.join(RAIZ, "content", "areas", area + ".tmj"), encoding="utf-8") as f:
        m = json.load(f)
    camadas = {c["name"]: c for c in m["layers"]}
    return m["width"], m["height"], camadas


def quarteiroes(larg, alt, bloqueado):
    """As manchas de colisão grandes o bastante para serem prédio ou muro."""
    visto, fica = set(), set()
    for ini in bloqueado:
        if ini in visto:
            continue
        pilha, mancha = [ini], []
        visto.add(ini)
        while pilha:
            x, y = pilha.pop()
            mancha.append((x, y))
            for p in ((x + 1, y), (x - 1, y), (x, y + 1), (x, y - 1)):
                if p in bloqueado and p not in visto:
                    visto.add(p)
                    pilha.append(p)
        if len(mancha) >= MENOR_QUE:
            fica.update(mancha)
    return fica


def main():
    sorte = random.Random(262)
    im = Image.new("RGB", (W, H), PAPEL)
    px = im.load()
    for y in range(H):
        for x in range(W):
            if sorte.random() < 0.12:
                px[x, y] = PAPEL_2
    portas, caixas, soltos = {}, {}, {}
    with open(os.path.join(RAIZ, "content", "areas", "areas.yaml"), encoding="utf-8") as f:
        areas = {a["id"]: a for a in yaml.safe_load(f)}
    for area, ((ox, oy), (rx, ry, rl, ra), e) in BAIRROS.items():
        larg, alt, camadas = ler(area)
        terreno, colisao = camadas["terrain"]["data"], camadas["collision"]["data"]
        agua = {(i % larg, i // larg) for i, t in enumerate(terreno) if t == 3 and area == "fornal_fundo"}
        cheio = quarteiroes(larg, alt, {(i % larg, i // larg) for i, c in enumerate(colisao) if c} - agua)

        def tinta_de(x, y, t):
            px[ox + (x - rx) * e + t[0], oy + (y - ry) * e + t[1]] = t[2]

        for y in range(ry, ry + ra):
            for x in range(rx, rx + rl):
                for dx in range(e):
                    for dy in range(e):
                        if (x, y) in cheio:      # telhado riscado na diagonal
                            tinta_de(x, y, (dx, dy, CASA_2 if (x * e + dx + y * e + dy) % 6 < 2 else CASA))
                        elif (x, y) in agua:
                            onda = (y * e + dy) % 4 == 0 and (x * e + dx) % 9 < 5
                            tinta_de(x, y, (dx, dy, AGUA_2 if onda else AGUA))
        # contorno a tinta: o pixel de rua colado num quarteirão ou na água
        x0, y0, x1, y1 = ox, oy, ox + rl * e, oy + ra * e
        escuros = {CASA, CASA_2, AGUA, AGUA_2}
        borda = [(x, y) for y in range(y0, y1) for x in range(x0, x1) if px[x, y] not in escuros and any(
            x0 <= a < x1 and y0 <= b < y1 and px[a, b] in escuros for a, b in ((x + 1, y), (x - 1, y), (x, y + 1), (x, y - 1)))]
        for p in borda:
            px[p] = TINTA
        for x in range(x0 - 2, x1 + 2):
            for y in (y0 - 2, y1 + 1):
                px[x, y] = TINTA
        for y in range(y0 - 2, y1 + 2):
            for x in (x0 - 2, x1 + 1):
                px[x, y] = TINTA

        def fracao(tx, ty):
            return [round((ox + (tx - rx) * e) / W, 4), round((oy + (ty - ry) * e) / H, 4)]

        caixas[area] = [round(x0 / W, 4), round(y0 / H, 4), round(x1 / W, 4), round(y1 / H, 4)]
        pontos = {o["name"]: (o["x"] / 64, o["y"] / 64) for o in camadas["spots"]["objects"]}
        for nome, (tx, ty) in pontos.items():
            soltos[(area, nome)] = (ox + (tx - rx) * e, oy + (ty - ry) * e)
        for saida in areas[area].get("exits", []):
            if saida["to"] not in BAIRROS and saida["spot"] in pontos:
                portas[saida["to"]] = {"bairro": area, "em": fracao(*pontos[saida["spot"]])}
    # dentro de um interior que só se alcança por outro, vale a porta de quem o contém
    for aid, a in areas.items():
        if aid.startswith("fornal_") and aid not in portas and aid not in BAIRROS:
            for saida in a.get("exits", []):
                if saida["to"] in portas:
                    portas[aid] = portas[saida["to"]]
                    break
    for par in PASSAGENS:                         # as duas pontas de cada passagem, com o mesmo losango vermelho
        for ponta in par:
            cx, cy = soltos[ponta]
            for dx in range(-4, 5):
                for dy in range(-4, 5):
                    d = abs(dx) + abs(dy)
                    if d <= 4 and 0 <= cx + dx < W and 0 <= cy + dy < H:
                        px[cx + dx, cy + dy] = TINTA if d == 4 else (150, 54, 34)
    im.save(os.path.join(RAIZ, "assets", "ilustracoes", "cidade_fornal.png"))
    with open(os.path.join(RAIZ, "assets", "config", "mapa_cidade.yaml"), "w", encoding="utf-8", newline="\n") as f:
        f.write("# Gerado por tools/ilustracoes/mapa_fornal.py (D-262). Não edite à mão.\n")
        yaml.safe_dump({"fornal": {"bairros": caixas, "portas": portas}}, f, sort_keys=True, allow_unicode=True)
    print("mapa de Fornal: %d portas" % len(portas))


if __name__ == "__main__":
    main()
