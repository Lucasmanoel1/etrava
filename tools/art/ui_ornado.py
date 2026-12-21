"""Fase U — U5 (D-197): peças ornadas da interface em bronze envelhecido, desenhadas pixel a pixel por script.

Uso:
    python tools/art/ui_ornado.py            # escreve assets/ui/ornado/*.png

A linguagem vem da imagem de referência do diretor (docs/fiz-com-IA.png): moldura de linha dupla em bronze com
cantos ornados e losangos no meio das bordas, placa com pontas de losango, retrato em moldura própria, opção
escolhida numa barra com contorno dourado e seta, número numa caixinha, tecla com aro de bronze.
Tudo em pixels de arte (a interface roda numa tela virtual de 640x360). Nada aqui é editado à mão: mude o script
e rode de novo. Os ícones de item têm o próprio acabamento em `icones_acabamento.py`.
"""
import os
from PIL import Image

from icones_acabamento import na_paleta

RAIZ = os.path.abspath(os.path.join(os.path.dirname(__file__), "..", ".."))
SAIDA = os.path.join(RAIZ, "assets", "ui", "ornado")

T = (0, 0, 0, 0)
O = (16, 10, 7, 255)        # contorno
B1 = (70, 44, 24, 255)      # bronze na sombra
B2 = (124, 84, 42, 255)     # bronze
B3 = (178, 132, 70, 255)    # bronze na luz
B4 = (232, 196, 122, 255)   # brilho
GEMA = (96, 30, 18, 255)    # brasa apagada no miolo dos losangos
GEMA_LUZ = (214, 110, 52, 255)
FUNDO_TECLA = (22, 14, 10, 235)


def nova(w, h):
    return Image.new("RGBA", (w, h), T)


def px(im, x, y, c):
    if 0 <= x < im.width and 0 <= y < im.height:
        im.putpixel((x, y), c)


def espelhar_cantos(im, canto):
    """Copia o canto de cima à esquerda (canto x canto) para os outros três, espelhado."""
    q = im.crop((0, 0, canto, canto))
    im.paste(q.transpose(Image.FLIP_LEFT_RIGHT), (im.width - canto, 0))
    im.paste(q.transpose(Image.FLIP_TOP_BOTTOM), (0, im.height - canto))
    im.paste(q.transpose(Image.ROTATE_180), (im.width - canto, im.height - canto))


def losango(im, cx, cy, rx, ry, gema=True):
    """Losango de bronze com luz do alto à esquerda, contorno escuro e gema de brasa no meio."""
    for y in range(cy - ry - 1, cy + ry + 2):
        for x in range(cx - rx - 1, cx + rx + 2):
            d = abs(x - cx) / (rx + 1) + abs(y - cy) / (ry + 1)
            if d <= 1.0:
                px(im, x, y, O)
    for y in range(cy - ry, cy + ry + 1):
        for x in range(cx - rx, cx + rx + 1):
            d = abs(x - cx) / max(rx, 0.5) + abs(y - cy) / max(ry, 0.5)
            if d <= 1.0:
                luz = (x - cx) + (y - cy)  # negativo = alto à esquerda
                px(im, x, y, B3 if luz < 0 else (B2 if luz == 0 else B1))
    if gema and rx >= 3 and ry >= 2:
        px(im, cx, cy, GEMA)
        px(im, cx - 1, cy, GEMA)
        px(im, cx + 1, cy, GEMA)
        px(im, cx, cy - 1, GEMA_LUZ)
        px(im, cx, cy + 1, GEMA)
    elif rx >= 2:
        px(im, cx - 1, cy - 1, B4) if ry >= 2 else px(im, cx - 1, cy, B4)


# ------------------------------------------------------------------ moldura grande (painéis)

def moldura():
    """9-patch 48x48, cantos de 16: linha de bronze, fio escuro, linha fina de dentro; canto com losango e volta."""
    s, c = 48, 16
    im = nova(s, s)
    for i in range(s):
        # linha de fora (1 px de contorno + 1 px de bronze) e linha de dentro (fina, mais escura)
        for (x, y) in ((i, 0), (0, i), (i, s - 1), (s - 1, i)):
            px(im, x, y, O)
        for (x, y, cor) in ((i, 1, B3), (1, i, B3), (i, s - 2, B1), (s - 2, i, B1)):
            if 1 <= i <= s - 2:
                px(im, x, y, cor)
        for (x, y) in ((i, 2), (2, i), (i, s - 3), (s - 3, i)):
            if 2 <= i <= s - 3:
                px(im, x, y, O)
        for (x, y, cor) in ((i, 4, B2), (4, i, B2), (i, s - 5, B1), (s - 5, i, B1)):
            if 4 <= i <= s - 5:
                px(im, x, y, cor)
    # canto de cima à esquerda: placa em L de bronze com losango e uma volta para dentro
    for y in range(0, 9):
        for x in range(0, 9):
            if x + y <= 10:
                px(im, x, y, O)
    for y in range(1, 8):
        for x in range(1, 8):
            if x + y <= 9:
                px(im, x, y, B3 if x + y <= 5 else B2)
    losango(im, 5, 5, 4, 4)
    # duas tachas ao longo das linhas, saindo do canto
    for x, y in ((12, 3), (3, 12)):
        losango(im, x, y, 1, 1, gema=False)
    espelhar_cantos(im, c)
    return im


def losango_borda():
    """O losango no meio da borda de cima e de baixo (11x9)."""
    im = nova(13, 9)
    losango(im, 6, 4, 5, 3)
    return im


def losango_ponta():
    """A ponta de losango das placas (9x9)."""
    im = nova(9, 9)
    losango(im, 4, 4, 3, 3)
    return im


# ------------------------------------------------------------------ retrato

def moldura_retrato():
    """9-patch 40x40, cantos de 12: aro grosso de bronze (5 px) com quadrados de canto e gema."""
    s, c = 40, 12
    im = nova(s, s)
    faixas = [O, B3, B2, B1, O]  # de fora para dentro
    for k, cor in enumerate(faixas):
        for i in range(k, s - k):
            px(im, i, k, cor if cor == O else (B3 if cor == B3 else cor))
            px(im, k, i, cor)
            px(im, i, s - 1 - k, O if cor == O else (B1 if cor == B3 else cor))
            px(im, s - 1 - k, i, O if cor == O else (B1 if cor == B3 else cor))
    # quadrado de canto 10x10 com losango
    for y in range(0, 10):
        for x in range(0, 10):
            borda = x in (0, 9) or y in (0, 9)
            px(im, x, y, O if borda else (B3 if x + y < 9 else B2))
    losango(im, 4, 4, 3, 3)
    # rebite discreto no meio do quadrado não: a gema basta
    espelhar_cantos(im, c)
    return im


# ------------------------------------------------------------------ placa (nome, HUD, títulos)

def placa():
    """9-patch 24x16, split 6/6/5/5: fundo escuro de couro, linha de bronze dupla. As pontas de losango vêm à parte."""
    w, h = 24, 16
    im = nova(w, h)
    for y in range(h):
        for x in range(w):
            borda = x in (0, w - 1) or y in (0, h - 1)
            if borda:
                px(im, x, y, O)
            elif x in (1, w - 2) or y in (1, h - 2):
                px(im, x, y, B3 if (y == 1 or x == 1) else B1)
            elif x in (2, w - 3) or y in (2, h - 3):
                px(im, x, y, O)
            elif x in (3, w - 4) or y in (3, h - 4):
                px(im, x, y, (58, 38, 24, 255))
            else:
                v = 30 + (h - y) // 3  # luz de cima, bem de leve
                px(im, x, y, (v, int(v * 0.66), int(v * 0.48), 245))
    return im


# ------------------------------------------------------------------ opções

def opcao_sel():
    """9-patch 16x14, split 5: barra da opção escolhida, contorno dourado de cantos cortados e brilho por dentro."""
    w, h = 16, 14
    im = nova(w, h)
    for y in range(h):
        for x in range(w):
            canto = (x in (0, w - 1)) and (y in (0, h - 1))
            if canto:
                continue
            if x in (0, w - 1) or y in (0, h - 1):
                px(im, x, y, O)
            elif x in (1, w - 2) or y in (1, h - 2):
                px(im, x, y, B4 if y == 1 else B3)
            elif x in (2, w - 3) or y in (2, h - 3):
                px(im, x, y, (90, 58, 26, 255))
            else:
                a = 92 - y * 6
                px(im, x, y, (120, 76, 32, max(30, a)))
    return im


def opcao_sobre():
    """A mesma barra apagada, para o mouse por cima de outra opção."""
    im = opcao_sel()
    out = nova(im.width, im.height)
    for y in range(im.height):
        for x in range(im.width):
            r, g, b, a = im.getpixel((x, y))
            out.putpixel((x, y), (r, g, b, a // 3))
    return out


def seta():
    """A seta da opção escolhida (9x11): losango vazado com bico para a direita."""
    im = nova(10, 11)
    pts_o = []
    for y in range(11):
        for x in range(10):
            d = abs(x - 4) / 5 + abs(y - 5) / 5.5
            if 0.62 <= d <= 1.0:
                px(im, x, y, O)
    for y in range(11):
        for x in range(10):
            d = abs(x - 4) / 4 + abs(y - 5) / 4.5
            if 0.7 <= d <= 1.0:
                px(im, x, y, B4 if x <= 4 else B3)
    for x, y in ((3, 5), (4, 5), (5, 5), (4, 4), (4, 6), (6, 5)):
        px(im, x, y, B4)
    px(im, 9, 5, B3)
    return im


def caixa_numero():
    """9-patch 13x13, split 4: a caixinha do número das opções (aro fino de bronze, fundo escuro)."""
    s = 13
    im = nova(s, s)
    for y in range(s):
        for x in range(s):
            if x in (0, s - 1) or y in (0, s - 1):
                if not ((x in (0, s - 1)) and (y in (0, s - 1))):
                    px(im, x, y, O)
            elif x in (1, s - 2) or y in (1, s - 2):
                px(im, x, y, B3 if (x == 1 or y == 1) else B1)
            else:
                px(im, x, y, FUNDO_TECLA)
    return im


def tecla():
    """9-patch 14x14, split 4: a plaquinha de tecla do rodapé (aro de bronze, borda de baixo mais grossa)."""
    w, h = 14, 14
    im = nova(w, h)
    for y in range(h):
        for x in range(w):
            if (x in (0, w - 1)) and (y in (0, h - 1)):
                continue
            if x in (0, w - 1) or y in (0, h - 1):
                px(im, x, y, O)
            elif y == h - 2:
                px(im, x, y, B1)
            elif x in (1, w - 2) or y == 1:
                px(im, x, y, B3 if (y == 1 or x == 1) else B2)
            else:
                px(im, x, y, FUNDO_TECLA)
    return im


def setas():
    """Seta para cima e seta para baixo (11x9), o desenho da tecla "Setas" no rodapé."""
    im = nova(11, 9)
    c = (238, 230, 210, 255)
    for i in range(3):  # pontas: para cima à esquerda, para baixo à direita
        for x in range(2 - i, 3 + i):
            px(im, x, 1 + i, c)
        for x in range(8 - i, 9 + i):
            px(im, x, 7 - i, c)
    for y in range(4, 8):
        px(im, 2, y, c)
    for y in range(1, 5):
        px(im, 8, y, c)
    return im


def aviso():
    """O sinal das placas de aviso (11x11): losango de aro de bronze, miolo escuro e um "!" claro."""
    im = nova(11, 11)
    for y in range(11):
        for x in range(11):
            d = abs(x - 5) + abs(y - 5)
            if d == 5:
                px(im, x, y, O)
            elif d == 4:
                px(im, x, y, B3 if (x < 5 or y < 5) and not (x > 5 or y > 5) else (B3 if x + y < 10 else B1))
            elif d < 4:
                px(im, x, y, (44, 26, 14, 255))
    for y in (2, 3, 4, 5, 6):
        px(im, 5, y, B4)
    px(im, 5, 8, B4)
    return im


def encaixe(lado):
    """Encaixe de ação do HUD (lado x lado): aro chanfrado de bronze, fio escuro e poço."""
    im = nova(lado, lado)
    n = lado - 1
    for y in range(lado):
        for x in range(lado):
            canto = (x in (0, n)) and (y in (0, n))
            if canto:
                continue
            if x in (0, n) or y in (0, n):
                px(im, x, y, O)
            elif x in (1, n - 1) or y in (1, n - 1):
                px(im, x, y, B3 if (x == 1 or y == 1) and x != n - 1 and y != n - 1 else B1)
            elif x in (2, n - 2) or y in (2, n - 2):
                px(im, x, y, O)
            else:
                v = 16 + (lado - y) // 4
                px(im, x, y, (v, int(v * 0.7), int(v * 0.5), 240))
    for (x, y) in ((1, 1), (n - 1, 1), (1, n - 1), (n - 1, n - 1)):
        px(im, x, y, B4 if (x, y) == (1, 1) else B2)
    return im


def divisoria():
    """9-patch horizontal 16x3 (corte 6): fio de bronze com sombra embaixo."""
    im = nova(16, 3)
    for x in range(16):
        px(im, x, 0, B3 if 2 <= x <= 13 else B2)
        px(im, x, 1, B1)
        px(im, x, 2, O)
    for x in (0, 15):
        px(im, x, 0, B1)
        px(im, x, 1, O)
    return im


def divisoria_v():
    im = divisoria().transpose(Image.ROTATE_90)
    return im


def divisoria_ornada():
    """120x11: pontas de 6, fio que estica, ornamento de 20 no meio (losango com dois braços)."""
    w, h = 120, 11
    im = nova(w, h)
    cy = 5
    for x in range(w):
        px(im, x, cy - 1, O)
        px(im, x, cy, B3)
        px(im, x, cy + 1, B1)
        px(im, x, cy + 2, O)
    for x0 in (0, w - 6):  # pontas: losango pequeno
        losango(im, x0 + 3, cy, 2, 2, gema=False)
    c = w // 2
    for dx in range(-9, 10):  # braços que engrossam perto do meio
        if abs(dx) >= 5:
            px(im, c + dx, cy - 2, O)
            px(im, c + dx, cy + 3, O)
    losango(im, c, cy, 5, 4)
    return im


def deslizante_trilho():
    """9-patch horizontal 22x6 (corte 3): canaleta escura com aro de bronze."""
    w, h = 22, 6
    im = nova(w, h)
    for y in range(h):
        for x in range(w):
            if y in (0, h - 1) or x in (0, w - 1):
                px(im, x, y, O)
            elif y == 1:
                px(im, x, y, B1)
            elif y == h - 2:
                px(im, x, y, B2)
            else:
                px(im, x, y, (14, 9, 6, 255))
    return im


def deslizante_pino():
    """12x14: pino de bronze em losango alongado, com gema."""
    im = nova(12, 14)
    losango(im, 5, 6, 4, 5)
    return im


def medalhao():
    """46x46: medalhão do relógio, aro de bronze com oito tachas e disco de céu noturno."""
    import math
    s = 46
    im = nova(s, s)
    c = (s - 1) / 2
    for y in range(s):
        for x in range(s):
            d = math.hypot(x - c, y - c)
            ang = math.atan2(y - c, x - c)
            luz = -math.cos(ang + math.pi / 4)  # 1 no alto à esquerda
            if d <= 22.6:
                if d > 21.6 or 17.4 < d <= 18.4:
                    cor = O
                elif d > 18.4:
                    cor = B3 if luz > 0.35 else (B2 if luz > -0.35 else B1)
                    if d > 20.6 and luz > 0.6:
                        cor = B4
                else:
                    t = d / 17.4
                    v = (int(48 - 22 * t), int(58 - 26 * t), int(78 - 32 * t))
                    if luz < -0.2 and d > 15:
                        v = tuple(int(q * 0.8) for q in v)
                    cor = v + (255,)
                px(im, x, y, cor)
    for k in range(8):  # tachas no aro
        a = k * math.pi / 4
        x, y = round(c + 20 * math.cos(a)), round(c + 20 * math.sin(a))
        losango(im, x, y, 1, 1, gema=False)
        px(im, x, y, B4 if math.sin(a) < 0 else B3)
    return im


# S3: um ícone 16x16 por tipo de custo. o = contorno, 1 a 4 = bronze da sombra ao brilho, f/g = frio, r/b = brasa
CORES = {"o": O, "1": B1, "2": B2, "3": B3, "4": B4, "f": (74, 88, 104, 255), "g": (152, 170, 184, 255),
         "r": GEMA, "b": GEMA_LUZ}
CUSTOS = {
    "sono": ["", "", "", "    oooooooo", "  oo33333333oo", " o334444444433o", "o34oogggggoo43o", "o4oggfoofggggo4o",
             " oggffoo4ofggo", "  oggfoooofgo", "   ooggggggo", " 1  oooooooo  1", "  11        11", "    11111111", "", ""],
    "calor": ["       o", "      oro", "      orro", "     orrbo", "    orrbbo o", "   orrbbbooro", "   orbb4bbrro",
              "  orrb44bbbro", "  orbb444bbro", "  orbb4444bro", "  orrb4444bro", "   orbb44bro", "    orrbbro", "     ooooo", "", ""],
    "memoria": ["", "   oooooooooo", "  o4444444443o", "  o4444444443o", "  o4111111443o", "  o4444444443o", "  o411111444oo",
                "  o44444444o", "  o4111144o  o", "  o444444o", "  o411144o o", "  o444444oo", "  o3333333o  o", "   ooooooo", "", ""],
    "vigor": ["", "", "    oo oo oo", "   o44o44o43o", "   o34o34o33oo", "  oo33o33o33o3o", " o3o33333333o3o", " o33333333333o",
              "  o3333333332o", "   o222222222o", "   o22222222o", "    o111111o", "    o222222o", "    oooooooo", "", ""],
    "anos": ["", "   oooooooooo", "   o44444433o", "    oggggggo", "    o4444g4o", "     o4444o", "      o44o", "       oo",
             "      oggo", "     og4ggo", "    ogg4gggo", "    o444444o", "   o33333322o", "   oooooooooo", "", ""],
}


def desenho(linhas):
    im = nova(16, 16)
    for y, linha in enumerate(linhas):
        for x, c in enumerate(linha):
            if c in CORES:
                px(im, x, y, na_paleta(CORES[c]))
    return im


def main():
    os.makedirs(SAIDA, exist_ok=True)
    pecas = {
        "moldura": moldura(),
        "losango_borda": losango_borda(),
        "losango_ponta": losango_ponta(),
        "moldura_retrato": moldura_retrato(),
        "placa": placa(),
        "opcao_sel": opcao_sel(),
        "opcao_sobre": opcao_sobre(),
        "seta": seta(),
        "caixa_numero": caixa_numero(),
        "tecla": tecla(),
        "setas": setas(),
        "aviso": aviso(),
        "divisoria": divisoria(),
        "divisoria_v": divisoria_v(),
        "divisoria_ornada": divisoria_ornada(),
        "deslizante_trilho": deslizante_trilho(),
        "deslizante_pino": deslizante_pino(),
        "medalhao": medalhao(),
        "encaixe_acao": encaixe(28),
        "encaixe_peq": encaixe(20),
        **{"custo_" + k: desenho(v) for k, v in CUSTOS.items()},
    }
    for nome, im in pecas.items():
        im.save(os.path.join(SAIDA, nome + ".png"))
    print("ui_ornado: %d peças em %s" % (len(pecas), SAIDA))


if __name__ == "__main__":
    main()
