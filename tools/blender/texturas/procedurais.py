"""Texturas procedurais do chão (V4): `plantio.png` (sulcos de lavoura) e `tabuas.png` (assoalho).

As outras texturas vêm da Dreamina pelo funil; estas duas são geometria pura (fileiras, tábuas),
que um gerador faz melhor e repetível. Saem em cinza 256×256, emendando nas quatro bordas, como
as do funil (o render usa só a luminância; a cor é da rampa).

Uso: python tools/blender/texturas/procedurais.py
"""
import math
import os
import random

from PIL import Image

N = 256
AQUI = os.path.dirname(os.path.abspath(__file__))


def _ruido(seed, cel):
    """Ruído de valor periódico (cel divide N), suave."""
    rng = random.Random(seed)
    g = [[rng.random() for _ in range(cel)] for _ in range(cel)]

    def f(x, y):
        fx, fy = x * cel / N, y * cel / N
        x0, y0 = int(fx) % cel, int(fy) % cel
        x1, y1 = (x0 + 1) % cel, (y0 + 1) % cel
        tx, ty = fx - int(fx), fy - int(fy)
        tx, ty = tx * tx * (3 - 2 * tx), ty * ty * (3 - 2 * ty)
        a = g[y0][x0] + (g[y0][x1] - g[y0][x0]) * tx
        b = g[y1][x0] + (g[y1][x1] - g[y1][x0]) * tx
        return a + (b - a) * ty
    return f


def plantio():
    """Oito sulcos por textura: crista clara, vale escuro, torrões e um pouco de palha."""
    n1, n2, n3 = _ruido(11, 8), _ruido(12, 32), _ruido(13, 64)
    im = Image.new("L", (N, N))
    px = im.load()
    for y in range(N):
        for x in range(N):
            ondula = 0.06 * math.sin(2 * math.pi * x / N * 2)
            fase = (y / N * 8 + ondula) % 1.0
            sulco = 0.5 + 0.5 * math.cos(2 * math.pi * fase)          # 1 na crista, 0 no vale
            v = 0.18 + 0.55 * sulco ** 1.4
            v += 0.22 * (n2(x, y) - 0.5) + 0.18 * (n3(x, y) - 0.5) * sulco + 0.10 * (n1(x, y) - 0.5)
            px[x, y] = max(0, min(255, int(v * 255)))
    im.save(os.path.join(AQUI, "plantio.png"))


def tabuas():
    """Oito tábuas por textura, emendas desencontradas, veio comprido e um nó de vez em quando."""
    rng = random.Random(21)
    veio = _ruido(22, 64)
    larga = _ruido(23, 4)
    im = Image.new("L", (N, N))
    px = im.load()
    faixas = 8
    h = N // faixas
    emendas = [rng.randrange(N) for _ in range(faixas)]
    tons = [rng.uniform(-0.08, 0.08) for _ in range(faixas * 2)]
    nos = [(rng.randrange(N), rng.randrange(N), rng.uniform(3, 6)) for _ in range(5)]
    for y in range(N):
        f = y // h
        dy = y % h
        for x in range(N):
            parte = 0 if (x - emendas[f]) % N < N // 2 else 1
            v = 0.55 + tons[f * 2 + parte]
            # veio esticado ao longo da tábua
            v += 0.10 * (veio((x // 4) % N, (y * 6) % N) - 0.5) + 0.06 * (larga(x, y) - 0.5)
            for nx, ny, r in nos:
                d = math.hypot(((x - nx + N / 2) % N) - N / 2, (((y - ny) * 1.6 + N / 2) % N) - N / 2)
                if d < r:
                    v -= 0.25 * (1 - d / r)
            if dy == 0 or dy == h - 1:
                v = 0.10                       # fresta entre tábuas
            if (x - emendas[f]) % (N // 2) == 0:
                v = 0.12                       # emenda
            px[x, y] = max(0, min(255, int(v * 255)))
    im.save(os.path.join(AQUI, "tabuas.png"))


def _telhas(nome, fiadas, por_fiada, semente, fresta=0.10, arred=0.0):
    """Peças em fiadas desencontradas (tabuinha de madeira, lousa): cada peça com o seu tom, a
    borda de baixo mais clara (o fio) e a sombra da fiada de cima."""
    rng = random.Random(semente)
    grao = _ruido(semente + 1, 64)
    im = Image.new("L", (N, N))
    px = im.load()
    h = N // fiadas
    tons = [[rng.uniform(-0.13, 0.13) for _ in range(por_fiada)] for _ in range(fiadas)]
    desl = [rng.randrange(N) if f % 2 else 0 for f in range(fiadas)]
    larg = N // por_fiada
    for y in range(N):
        f = (y // h) % fiadas
        dy = (y % h) / h                      # 0 no alto da fiada, 1 na borda de baixo
        for x in range(N):
            xx = (x + desl[f] + (larg // 2 if f % 2 else 0)) % N
            k = (xx // larg) % por_fiada
            dx = (xx % larg) / larg
            v = 0.52 + tons[f][k] + 0.12 * (grao(x, (y * 3) % N) - 0.5)
            v += 0.16 * (dy - 0.5)            # clareia para a borda de baixo
            if dy < 0.16:
                v -= 0.22 * (1 - dy / 0.16)   # sombra da fiada de cima
            if dx < 0.06 or dx > 0.97:
                v = fresta
            if arred and dy > 1 - arred * abs(dx - 0.5) * 2:
                v = fresta
            px[x, y] = max(0, min(255, int(v * 255)))
    im.save(os.path.join(AQUI, nome))


def tabuinha():
    _telhas("tabuinha.png", 8, 6, 31)


def lousa():
    _telhas("lousa.png", 8, 5, 41, fresta=0.14, arred=0.22)


def piso_tijolo():
    """0.2 (R2-04): calçada de tijolo assentado. 16 fiadas de 8 tijolos (a 0,625 rep/m: tijolo de
    0,2 x 0,1 m), fiadas desencontradas, junta escura, tijolos gastos e alguns faltando."""
    rng = random.Random(51)
    grao = _ruido(52, 64)
    mancha = _ruido(53, 8)
    fiadas, por = 16, 8
    h, larg = N // fiadas, N // por
    tons = [[rng.uniform(-0.15, 0.15) for _ in range(por)] for _ in range(fiadas)]
    for f in range(fiadas):
        for k in range(por):
            r = rng.random()
            if r < 0.10:
                tons[f][k] = -0.26          # gasto, escuro
            elif r < 0.14:
                tons[f][k] = None           # faltando: vala de terra batida
    im = Image.new("L", (N, N))
    px = im.load()
    junta = 5
    for y in range(N):
        f = y // h
        dy = y % h
        for x in range(N):
            xx = (x + (larg // 2 if f % 2 else 0)) % N
            k = xx // larg
            dx = xx % larg
            t = tons[f][k]
            v = 0.60 + 0.16 * (mancha(x, y) - 0.5) + 0.10 * (grao(x, y) - 0.5)
            if t is None:
                v = 0.20 + 0.10 * (grao(x, y) - 0.5)
            else:
                v += t
                if dy >= h - 3:
                    v -= 0.10               # base do tijolo, na sombra
                elif dy < 4:
                    v += 0.08               # aresta de cima, na luz
            if (t is not None) and (dy < junta // 2 or dy >= h - junta // 2 or dx < junta // 2 or dx >= larg - junta // 2):
                v = 0.02                    # junta
            px[x, y] = max(0, min(255, int(v * 255)))
    im.save(os.path.join(AQUI, "piso_tijolo.png"))


def piso_escoria():
    """0.2 (R2-04): escória batida. Manchas de baixa frequência (mais clara onde se pisa), grão de
    carvão e cinza, torrões vidrados (claro com aro escuro) e pontos de ferrugem."""
    rng = random.Random(61)
    baixo, medio, fino = _ruido(62, 8), _ruido(63, 32), _ruido(64, 64)
    im = Image.new("L", (N, N))
    px = im.load()
    torroes = [(rng.randrange(N), rng.randrange(N), rng.uniform(1.8, 4.5), rng.uniform(0.7, 1.0)) for _ in range(160)]
    ocres = [(rng.randrange(N), rng.randrange(N), rng.uniform(1.2, 2.4)) for _ in range(140)]
    for y in range(N):
        for x in range(N):
            v = 0.36 + 0.16 * (baixo(x, y) - 0.5) + 0.26 * (medio(x, y) - 0.5) + 0.22 * (fino(x, y) - 0.5)
            for cx, cy, r, forca in torroes:
                dx = ((x - cx + N / 2) % N) - N / 2
                dy = ((y - cy + N / 2) % N) - N / 2
                d = math.hypot(dx, dy * 1.3)
                if d < r:
                    v = max(v, 0.55 + 0.22 * forca * (1 - d / r))
                elif d < r + 1.2:
                    v = min(v, 0.14)         # aro escuro do torrão
            for cx, cy, r in ocres:
                d = math.hypot(((x - cx + N / 2) % N) - N / 2, ((y - cy + N / 2) % N) - N / 2)
                if d < r:
                    v = 0.92                 # ponto de ferrugem/ocre (tom alto da rampa quente)
            px[x, y] = max(0, min(255, int(v * 255)))
    im.save(os.path.join(AQUI, "piso_escoria.png"))


def _ruido_aniso(seed, cx, cy):
    """Ruído de valor periódico com células cx × cy (cx pequeno = listra comprida em x)."""
    rng = random.Random(seed)
    g = [[rng.random() for _ in range(cx)] for _ in range(cy)]

    def f(x, y):
        fx, fy = x * cx / N, y * cy / N
        x0, y0 = int(fx) % cx, int(fy) % cy
        x1, y1 = (x0 + 1) % cx, (y0 + 1) % cy
        tx, ty = fx - int(fx), fy - int(fy)
        tx, ty = tx * tx * (3 - 2 * tx), ty * ty * (3 - 2 * ty)
        a = g[y0][x0] + (g[y0][x1] - g[y0][x0]) * tx
        b = g[y1][x0] + (g[y1][x1] - g[y1][x0]) * tx
        return a + (b - a) * ty
    return f


def agua():
    """R5-14c: rio fundo. Água turva, quase parada: tom baixo e liso, com poucas listras frias
    compridas no sentido da correnteza (x) e um leve ondular. Sem pontos nem azul vivo."""
    base, listra, fina = _ruido(71, 4), _ruido_aniso(72, 4, 32), _ruido_aniso(73, 8, 64)
    im = Image.new("L", (N, N))
    px = im.load()
    for y in range(N):
        for x in range(N):
            ond = 2.5 * math.sin(2 * math.pi * (x / N * 2 + y / N * 1))
            v = 0.26 + 0.10 * (base(x, y) - 0.5)
            l = listra(x, (y + ond) % N)
            v += 0.46 * max(0.0, l - 0.62) / 0.38          # só as cristas viram reflexo
            v += 0.06 * (fina(x, y) - 0.5)
            px[x, y] = max(0, min(255, int(v * 255)))
    im.save(os.path.join(AQUI, "agua.png"))


def agua_rasa():
    """R5-14c: a passagem rasa do vau. A mesma água, mais clara e agitada, com cascalho e pedras
    do leito aparecendo (claro com aro escuro) para ler como "dá pé"."""
    rng = random.Random(81)
    base, listra, fina = _ruido(82, 4), _ruido_aniso(83, 4, 32), _ruido(84, 64)
    im = Image.new("L", (N, N))
    px = im.load()
    pedras = [(rng.randrange(N), rng.randrange(N), rng.uniform(3.5, 9.0), rng.uniform(0.6, 1.0)) for _ in range(95)]
    grao = [(rng.randrange(N), rng.randrange(N), rng.uniform(1.2, 2.2)) for _ in range(180)]
    for y in range(N):
        for x in range(N):
            ond = 2.0 * math.sin(2 * math.pi * (x / N * 2 + y / N * 1))
            v = 0.40 + 0.10 * (base(x, y) - 0.5) + 0.08 * (fina(x, y) - 0.5)
            l = listra(x, (y + ond) % N)
            v += 0.20 * max(0.0, l - 0.65) / 0.35
            for cx, cy, r, forca in pedras:
                dx = ((x - cx + N / 2) % N) - N / 2
                dy = ((y - cy + N / 2) % N) - N / 2
                d = math.hypot(dx / 1.3, dy)               # pedra achatada no sentido da água
                if d < r:
                    v = 0.62 + 0.34 * forca * (1 - d / r)
                elif d < r + 1.1:
                    v = min(v, 0.10)                       # sombra em volta da pedra
            for cx, cy, r in grao:
                d = math.hypot(((x - cx + N / 2) % N) - N / 2, ((y - cy + N / 2) % N) - N / 2)
                if d < r:
                    v = 0.78
            px[x, y] = max(0, min(255, int(v * 255)))
    im.save(os.path.join(AQUI, "agua_rasa.png"))


if __name__ == "__main__":
    plantio()
    tabuas()
    tabuinha()
    lousa()
    agua()
    agua_rasa()
    print("plantio, tabuas, tabuinha e lousa gerados")
