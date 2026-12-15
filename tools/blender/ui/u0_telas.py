"""Fase U — U0: monta as telas de direção (maquetes) com as peças pixelizadas sobre capturas do jogo.

Uso: python -I tools/blender/ui/u0_telas.py <raiz do projeto>

Entra: build/u0/pix/<pele>/*.png (u0_pixeliza.py), build/u0/u0/*.png (capturas sem HUD, roteiro u0),
assets/ilustracoes/menu.png, assets/retratos, assets/fontes. Sai: docs/capturas/u0/*.png.
As peças vão em escala 2 (um pixel de arte = 2 px em 1280x720), o texto na resolução da tela.
Maquete: serve para escolher a direção; no jogo quem desenha é o cliente (U2–U4).
"""
import os
import sys

from PIL import Image, ImageDraw, ImageFilter, ImageFont

R = sys.argv[1] if len(sys.argv) > 1 else "."
PIX = os.path.join(R, "build/u0/pix")
CAP = os.path.join(R, "build/u0/u0")
SAI = os.path.join(R, "docs/capturas/u0")
K = 2
OSSO = (232, 220, 196)
OSSO_SUAVE = (176, 162, 138)
CINZA = (128, 118, 104)


def fonte(n, sc=False):
    return ImageFont.truetype(os.path.join(R, "assets/fontes", "AlegreyaSC-Bold.ttf" if sc else "Alegreya.ttf"), n)


class Pele:
    def __init__(self, nome, brasa, tinta_titulo):
        self.nome, self.brasa, self.titulo = nome, brasa, tinta_titulo

    def p(self, peca, k=K):
        im = Image.open(os.path.join(PIX, self.nome, peca + ".png")).convert("RGBA")
        return im.resize((im.width * k, im.height * k), Image.NEAREST) if k != 1 else im

    def nove(self, peca, w, h, corte, k=K, oco=False):
        """9-patch sem repetir nem esticar: cantos dos cantos da peça, bordas recortadas do meio das bordas
        (a peça é renderizada grande), miolo recortado da folha de fundo. corte em px de arte; w, h em px de tela.
        oco: miolo transparente (moldura de retrato). Peça pequena demais: as bordas repetem."""
        im = Image.open(os.path.join(PIX, self.nome, peca + ".png")).convert("RGBA")
        c = corte
        W, H = im.size
        aw, ah = w // k, h // k
        out = Image.new("RGBA", (aw, ah))
        cx = [(0, c, 0, c), (c, W - c, c, aw - c), (W - c, W, aw - c, aw)]
        cy = [(0, c, 0, c), (c, H - c, c, ah - c), (H - c, H, ah - c, ah)]
        for i, (sx0, sx1, dx0, dx1) in enumerate(cx):
            for j, (sy0, sy1, dy0, dy1) in enumerate(cy):
                if dx1 <= dx0 or dy1 <= dy0:
                    continue
                if i == 1 and j == 1:
                    if oco:
                        continue
                    fu = Image.open(os.path.join(PIX, self.nome, "fundo.png")).convert("RGBA")
                    ox, oy = (fu.width - (dx1 - dx0)) // 3, (fu.height - (dy1 - dy0)) // 3
                    out.paste(fu.crop((ox, oy, ox + dx1 - dx0, oy + dy1 - dy0)), (dx0, dy0))
                    continue
                pw, ph = dx1 - dx0, dy1 - dy0
                # recorte centrado na faixa da fonte; se a fonte for curta, repete
                x0 = sx0 + max(0, (sx1 - sx0 - pw) // 2)
                y0 = sy0 + max(0, (sy1 - sy0 - ph) // 2)
                pedaco = im.crop((x0, y0, min(sx1, x0 + pw), min(sy1, y0 + ph)))
                for ty in range(dy0, dy1, pedaco.height):
                    for tx in range(dx0, dx1, pedaco.width):
                        out.paste(pedaco.crop((0, 0, min(pedaco.width, dx1 - tx), min(pedaco.height, dy1 - ty))), (tx, ty))
        if not oco and (aw - 2 * c) > 0 and (ah - 2 * c) > 0:
            sombra = Image.new("RGBA", (aw, ah))
            ds = ImageDraw.Draw(sombra)
            for i in range(3):
                ds.line((c, c + i, aw - c - 1, c + i), fill=(0, 0, 0, 120 - 35 * i))
                ds.line((c + i, c, c + i, ah - c - 1), fill=(0, 0, 0, 120 - 35 * i))
            out.alpha_composite(sombra)
        return out.resize((aw * k, ah * k), Image.NEAREST)


FERRUGEM = Pele("ferrugem", (255, 120, 40), (226, 150, 92))
CALDRIS = Pele("caldris", (255, 178, 80), (230, 196, 120))


def icone(nome, k=K):
    im = Image.open(os.path.join(PIX, "icones", nome + ".png")).convert("RGBA")
    return im.resize((im.width * k, im.height * k), Image.NEAREST)


def colar(base, im, x, y, alfa=1.0):
    if alfa < 1:
        im = im.copy()
        im.putalpha(im.getchannel("A").point(lambda a: int(a * alfa)))
    base.alpha_composite(im, (int(x), int(y)))


def texto(base, x, y, s, f, cor=OSSO, sombra=True, ancora="la", brilho=None):
    d = ImageDraw.Draw(base)
    if brilho:
        camada = Image.new("RGBA", base.size)
        ImageDraw.Draw(camada).text((x, y), s, font=f, fill=(*brilho, 200), anchor=ancora)
        base.alpha_composite(camada.filter(ImageFilter.GaussianBlur(6)))
    if sombra:
        d.text((x + 2, y + 2), s, font=f, fill=(8, 5, 4, 220), anchor=ancora)
    d.text((x, y), s, font=f, fill=cor, anchor=ancora)


def fundo_escuro(base, caixa, alfa=150, raio=0):
    camada = Image.new("RGBA", base.size)
    ImageDraw.Draw(camada).rectangle(caixa, fill=(10, 7, 6, alfa))
    base.alpha_composite(camada)


def vinheta(base, forca=0.55, cor=(0, 0, 0)):
    w, h = base.size
    m = Image.new("L", (w, h), 0)
    ImageDraw.Draw(m).ellipse((-w * 0.15, -h * 0.25, w * 1.15, h * 1.25), fill=255)
    m = m.filter(ImageFilter.GaussianBlur(120))
    camada = Image.new("RGBA", (w, h), (*cor, 0))
    camada.putalpha(m.point(lambda v: int((255 - v) * forca)))
    base.alpha_composite(camada)


def tecla(pl, base, x, y, letra, larga=False):
    t = pl.p("tecla_larga" if larga else "tecla")
    colar(base, t, x, y)
    texto(base, x + t.width // 2, y + t.height // 2 - 1, letra, fonte(13, True), OSSO, sombra=False, ancora="mm")
    return t.width


def frasco(pl, base, x, y, peca_cheia, frac):
    cheio, vazio = pl.p(peca_cheia), pl.p("frasco_vazio")
    h = cheio.height
    # o líquido ocupa a esfera (linhas 9..43 de 48 em arte): corta por altura
    topo, fundo = 9 * K, 43 * K
    nivel = int(fundo - (fundo - topo) * frac)
    out = vazio.copy()
    out.paste(cheio.crop((0, nivel, cheio.width, h)), (0, nivel))
    colar(base, out, x, y)
    return out


def recarga(base, caixa, frac, n):
    x0, y0, x1, y1 = caixa
    camada = Image.new("RGBA", base.size)
    d = ImageDraw.Draw(camada)
    cx, cy = (x0 + x1) / 2, (y0 + y1) / 2
    r = (x1 - x0)
    d.pieslice((cx - r, cy - r, cx + r, cy + r), -90, -90 + 360 * frac, fill=(0, 0, 0, 165))
    mask = Image.new("L", base.size, 0)
    ImageDraw.Draw(mask).rectangle(caixa, fill=255)
    camada.putalpha(Image.composite(camada.getchannel("A"), Image.new("L", base.size, 0), mask))
    base.alpha_composite(camada)
    texto(base, cx, cy, str(n), fonte(22, True), OSSO, ancora="mm")


def brilho_borda(base, caixa, cor, raio=6):
    camada = Image.new("RGBA", base.size)
    ImageDraw.Draw(camada).rectangle(caixa, outline=(*cor, 255), width=3)
    base.alpha_composite(camada.filter(ImageFilter.GaussianBlur(raio)))
    base.alpha_composite(camada.filter(ImageFilter.GaussianBlur(1.5)))


# ------------------------------------------------------------------ peças compostas

def medalhao(pl, base, linha, dinheiro, noite=False):
    md = pl.p("medalhao")
    lw = int(ImageDraw.Draw(base).textlength(linha, font=fonte(17))) + 56
    faixa = pl.nove("placa", lw + lw % 2, 40, 4)
    colar(base, faixa, 70, 26)
    colar(base, md, 10, 6)
    # disco do dia: sol (ou lua) pintado sobre o fundo azul do medalhão
    sol = Image.open(os.path.join(R, "assets/ui", "lua.png" if noite else "sol.png")).convert("RGBA")
    sol = sol.resize((sol.width * K, sol.height * K), Image.NEAREST)
    colar(base, sol, 10 + md.width // 2 - sol.width // 2 - 8, 6 + md.height // 2 - sol.height // 2 - 8)
    texto(base, 102, 46, linha, fonte(17), OSSO, ancora="lm")
    bolsa = Image.open(os.path.join(R, "assets/ui", "bolsa.png")).convert("RGBA")
    bolsa = bolsa.resize((bolsa.width * K, bolsa.height * K), Image.NEAREST)
    x = 70 + faixa.width + 10
    f2 = pl.nove("placa", 72 + 10 * len(dinheiro), 40, 4)
    colar(base, f2, x, 26)
    colar(base, bolsa, x + 12, 46 - bolsa.height // 2)
    texto(base, x + 18 + bolsa.width, 46, dinheiro, fonte(17), OSSO, ancora="lm")


def aviso(pl, base, s, y, lacre=False):
    f = fonte(17)
    w = int(ImageDraw.Draw(base).textlength(s, font=f)) + 44
    w += w % 2
    fita = pl.nove("placa", w, 36, 4)
    x = base.width - w - 14
    colar(base, fita, x, y)
    los = pl.p("losango")
    colar(base, los, x + 10, y + 18 - los.height // 2)
    texto(base, x + 30, y + 18, s, f, OSSO, ancora="lm")


def barra_de_acao(pl, base, vida, folego, recargas, sem_folego=(), com_luta=True):
    """Barra no pé da tela, centrada. recargas: {indice: (frac, segundos)}."""
    W, H = base.size
    acoes = [("ic_golpe", "clique"), ("ic_pesado", "Q"), ("ic_empurrao", "E"), ("ic_esquiva", "Shift")]
    enc = pl.p("encaixe")
    gap = 10
    largura_slots = len(acoes) * enc.width + (len(acoes) - 1) * gap
    fr = pl.p("frasco_vida")
    w_barra = largura_slots + 2 * fr.width + 40 if com_luta else 2 * fr.width + 24
    x0 = (W - w_barra) // 2
    yb = H - 76
    if com_luta:
        placa = pl.nove("placa", largura_slots + 64, 76, 4)
        colar(base, placa, (W - placa.width) // 2, yb - 4)
    if not com_luta:
        su = pl.p("suporte")
        colar(base, su, (W - su.width) // 2, H - su.height - 20)
    frasco(pl, base, x0, H - fr.height - 6, "frasco_vida", vida)
    frasco(pl, base, x0 + w_barra - fr.width, H - fr.height - 6, "frasco_folego", folego)
    f_num = fonte(15)
    texto(base, x0 + fr.width // 2, H - fr.height - 14, "%d/108" % round(vida * 108), f_num, OSSO_SUAVE, ancora="mm")
    texto(base, x0 + w_barra - fr.width // 2, H - fr.height - 14, "%d/108" % round(folego * 108), f_num, OSSO_SUAVE, ancora="mm")
    if not com_luta:
        return
    x = (W - largura_slots) // 2
    y = yb + 4
    for i, (ic, tec) in enumerate(acoes):
        colar(base, enc, x, y)
        im = icone(ic)
        colar(base, im, x + (enc.width - im.width) // 2, y + (enc.height - im.height) // 2, 0.45 if i in sem_folego else 1)
        if i in recargas:
            frac, n = recargas[i]
            recarga(base, (x + 6, y + 6, x + enc.width - 6, y + enc.height - 6), frac, n)
        elif i not in sem_folego and i > 0:
            brilho_borda(base, (x + 4, y + 4, x + enc.width - 4, y + enc.height - 4), pl.brasa, 5)
        # tecla no canto de baixo
        if tec == "clique":
            # botão esquerdo do mouse desenhado
            t = pl.p("tecla")
            ty = y + enc.height - t.height + 6
            colar(base, t, x - 6, ty)
            d = ImageDraw.Draw(base)
            mx, my = x - 6 + t.width // 2, ty + t.height // 2 - 1
            d.rounded_rectangle((mx - 5, my - 7, mx + 5, my + 7), 4, fill=(30, 24, 20), outline=OSSO, width=1)
            d.rectangle((mx - 4, my - 6, mx, my - 1), fill=pl.brasa)
            d.line((mx, my - 6, mx, my - 1), fill=OSSO)
        else:
            larga = len(tec) > 1
            t = pl.p("tecla_larga" if larga else "tecla")
            tecla(pl, base, x - 6, y + enc.height - t.height + 6, tec, larga)
        if i in sem_folego:
            texto(base, x + enc.width - 4, y + 10, "30", fonte(13, True), (220, 120, 90), ancora="rm")
        x += enc.width + gap
    # render-se, menor, separado à direita
    ep = pl.p("encaixe_peq")
    xr = x0 + w_barra + 4
    yr = H - ep.height - 18
    colar(base, ep, xr, yr)
    ic = icone("ic_render", 1)
    ic = ic.resize((ic.width * 2 - 8, ic.height * 2 - 8), Image.NEAREST)
    colar(base, ic, xr + (ep.width - ic.width) // 2, yr + (ep.height - ic.height) // 2)
    tecla(pl, base, xr + ep.width - 16, yr + ep.height - 16, "R")


def barra_inimigo(pl, base, cx, y, nome, frac, perigo=False):
    w = 132
    placa = pl.nove("placa", w, 40, 4)
    x = cx - w // 2
    colar(base, placa, x, y)
    texto(base, cx, y + 13, nome, fonte(14, True), (240, 180, 160) if perigo else OSSO, ancora="mm")
    d = ImageDraw.Draw(base)
    bx0, by0, bx1, by1 = x + 10, y + 23, x + w - 10, y + 31
    d.rectangle((bx0, by0, bx1, by1), fill=(14, 8, 7))
    d.rectangle((bx0, by0, bx0 + int((bx1 - bx0) * frac), by1), fill=(150, 26, 22))
    d.rectangle((bx0, by0, bx0 + int((bx1 - bx0) * frac), by0 + 1), fill=(210, 70, 52))
    if perigo:
        brilho_borda(base, (x + 2, y + 2, x + w - 2, y + 38), (230, 40, 30), 7)


def numero_dano(base, x, y, s, grande=False):
    f = fonte(30 if grande else 22, True)
    d = ImageDraw.Draw(base)
    for dx in (-2, 0, 2):
        for dy in (-2, 0, 2):
            d.text((x + dx, y + dy), s, font=f, fill=(20, 6, 4), anchor="mm")
    d.text((x, y), s, font=f, fill=(255, 214, 160) if grande else (240, 200, 180), anchor="mm")


def painel_conversa(pl, base, retrato, nome, fala, opcoes, foco):
    W, H = base.size
    pw, ph = 1060, 244
    px, py = 190, H - ph - 12
    painel = pl.nove("painel", pw, ph, 16)
    colar(base, painel, px, py, 0.97)
    # retrato saindo pela borda de cima à esquerda, em moldura de encaixe
    rt = Image.open(os.path.join(R, "assets/retratos", retrato + ".png")).convert("RGBA")
    rt = rt.resize((rt.width * K, rt.height * K), Image.NEAREST)
    mw, mh = rt.width + 20, rt.height + 20
    mol = pl.nove("encaixe", mw, mh, 6, oco=True)
    mx, my = 26, H - mh - 30
    colar(base, rt, mx + 10, my + 10)
    colar(base, mol, mx, my)
    # placa do nome
    f = fonte(20, True)
    tw = int(ImageDraw.Draw(base).textlength(nome, font=f)) + 50
    tw += tw % 2
    pn = pl.nove("placa", tw, 40, 4)
    colar(base, pn, px + 70, py - 18)
    texto(base, px + 70 + tw // 2, py + 2, nome, f, pl.titulo, ancora="mm")
    texto(base, px + 74, py + 50, fala, fonte(20), OSSO)
    yo = py + 92
    for i, op in enumerate(opcoes):
        cor = (255, 226, 190) if i == foco else OSSO_SUAVE
        tecla(pl, base, px + 74, yo, str(i + 1))
        if i == foco:
            los = pl.p("losango")
            colar(base, los, px + 104, yo + 12 - los.height // 2 + 1)
            texto(base, px + 124, yo + 12, op, fonte(20), cor, ancora="lm", brilho=pl.brasa)
        else:
            texto(base, px + 110, yo + 12, op, fonte(20), cor, ancora="lm")
        yo += 34
    # rodapé com teclas
    fx = px + pw - 380
    fy = py + ph - 44
    f3 = fonte(16)
    w = tecla(pl, base, fx, fy, "1-9", True); texto(base, fx + w + 6, fy + 12, "escolhe", f3, OSSO_SUAVE, ancora="lm")
    fx += 112
    w = tecla(pl, base, fx, fy, "Espaço", True); texto(base, fx + w + 6, fy + 12, "continua", f3, OSSO_SUAVE, ancora="lm")
    fx += 120
    w = tecla(pl, base, fx, fy, "Esc", True); texto(base, fx + w + 6, fy + 12, "sai", f3, OSSO_SUAVE, ancora="lm")


# ------------------------------------------------------------------ telas

def cobrir(im, w, h):
    s = max(w / im.width, h / im.height)
    im = im.resize((round(im.width * s), round(im.height * s)), Image.NEAREST)
    x, y = (im.width - w) // 2, (im.height - h) // 2
    return im.crop((x, y, x + w, y + h))


def tela_menu(pl, nome):
    base = cobrir(Image.open(os.path.join(R, "assets/ilustracoes/menu.png")).convert("RGBA"), 1280, 720)
    vinheta(base, 0.7)
    # faixa escura em degradê à esquerda
    g = Image.new("L", (1280, 1))
    g.putdata([int(max(0, 215 - x * 0.42)) for x in range(1280)])
    camada = Image.new("RGBA", (1280, 720), (8, 5, 4, 0))
    camada.putalpha(g.resize((1280, 720)))
    base.alpha_composite(camada)
    logo = pl.p("logo")
    logo = logo.crop(logo.getbbox())
    lx, ly = 70, 150
    # brasa por trás do logo
    halo = Image.new("RGBA", base.size)
    a = logo.getchannel("A")
    bl = Image.new("RGBA", logo.size, (*pl.brasa, 0))
    bl.putalpha(a)
    halo.alpha_composite(bl, (lx, ly + 4))
    base.alpha_composite(halo.filter(ImageFilter.GaussianBlur(10)))
    base.alpha_composite(halo.filter(ImageFilter.GaussianBlur(3)))
    colar(base, logo, lx, ly)
    cx = lx + logo.width // 2
    texto(base, cx, ly + logo.height + 30, "CAPÍTULO I  ·  AS COISAS PEQUENAS", fonte(17, True), OSSO_SUAVE, ancora="mm")
    dv = pl.p("divisoria")
    colar(base, dv, cx - dv.width // 2, ly + logo.height + 52)
    itens = ["Continuar", "Novo jogo", "Carregar", "Opções", "Sair"]
    y = ly + logo.height + 108
    for i, it in enumerate(itens):
        if i == 1:
            los = pl.p("losango")
            colar(base, los, cx - 92, y - los.height // 2 + 1)
            colar(base, los, cx + 92 - los.width, y - los.height // 2 + 1)
            texto(base, cx, y, it, fonte(26, True), (255, 228, 190), ancora="mm", brilho=pl.brasa)
        else:
            texto(base, cx, y, it, fonte(24, True), OSSO_SUAVE if i < 4 else CINZA, ancora="mm")
        y += 46
    texto(base, 1262, 704, "0.3.5", fonte(14), CINZA, ancora="rs")
    base.convert("RGB").save(os.path.join(SAI, nome))


def tela_luta(pl, nome, cap, inimigo_xy, linha, dinheiro):
    base = Image.open(os.path.join(CAP, cap)).convert("RGBA")
    vinheta(base, 0.3)
    vinheta(base, 0.75, (150, 8, 4))  # vida baixa: borda avermelhada (pulsa no jogo)
    medalhao(pl, base, linha, dinheiro)
    aviso(pl, base, "Tem alguém ali.", 22)
    ix, iy = inimigo_xy
    barra_inimigo(pl, base, ix, iy - 120, "Lobo", 0.55, perigo=True)
    numero_dano(base, ix + 46, iy - 140, "12", grande=True)
    barra_de_acao(pl, base, 0.3, 0.62, {1: (0.6, 4)}, sem_folego=())
    base.convert("RGB").save(os.path.join(SAI, nome))


def tela_rua(pl, nome, cap, linha, dinheiro):
    base = Image.open(os.path.join(CAP, cap)).convert("RGBA")
    vinheta(base, 0.35)
    medalhao(pl, base, linha, dinheiro)
    aviso(pl, base, "Chegou uma carta de Fornal.", 22, lacre=True)
    barra_de_acao(pl, base, 1.0, 0.85, {}, com_luta=False)
    base.convert("RGB").save(os.path.join(SAI, nome))


def tela_conversa(pl, nome, cap, retrato, quem, fala, opcoes, linha, dinheiro):
    base = Image.open(os.path.join(CAP, cap)).convert("RGBA")
    vinheta(base, 0.4)
    medalhao(pl, base, linha, dinheiro)
    painel_conversa(pl, base, retrato, quem, fala, opcoes, 0)
    base.convert("RGB").save(os.path.join(SAI, nome))


def antes_depois(antes, depois, nome):
    a = Image.open(antes).convert("RGB").resize((640, 360), Image.LANCZOS)
    b = Image.open(os.path.join(SAI, depois)).convert("RGB").resize((640, 360), Image.LANCZOS)
    c = Image.new("RGB", (1290, 400), (20, 16, 14))
    c.paste(a, (0, 40)); c.paste(b, (650, 40))
    d = ImageDraw.Draw(c)
    d.text((10, 10), "hoje", font=fonte(20, True), fill=OSSO)
    d.text((660, 10), "proposta", font=fonte(20, True), fill=OSSO)
    c.save(os.path.join(SAI, nome))


def main():
    os.makedirs(SAI, exist_ok=True)
    tela_menu(FERRUGEM, "menu.png")
    tela_luta(FERRUGEM, "luta_ferrugem.png", "luta_ferrugem.png", (657, 470), "Dia 1 · 17:30", "8")
    tela_conversa(FERRUGEM, "conversa_ferrugem.png", "taverna.png", "taberneira", "Marta, da taverna",
                  "Senta, pede ou sai da frente da porta. Uma das três.",
                  ["O que tem no caldeirão?", "O que andam dizendo?", "Nada, obrigado."], "Dia 1 · 12:00", "8")
    tela_rua(CALDRIS, "rua_caldris.png", "rua_caldris.png", "dia 1 de Primeiro · nublado · 10:02", "4 fichas")
    tela_conversa(CALDRIS, "conversa_caldris.png", "bar_fornal.png", "agrimensora", "A agrimensora",
                  "Me pagam para medir. O que fazem com a medida não é comigo.",
                  ["Medir o quê, aqui no Fundo?", "Quem paga?", "Boa noite."], "dia 1 de Primeiro · 20:03", "4 fichas")
    v = os.path.join(R, "docs/capturas")
    antes_depois(os.path.join(v, "v8/menu.png"), "menu.png", "comparar_menu.png")
    antes_depois(os.path.join(v, "v7/hud/hud_luta_1280x720.png"), "luta_ferrugem.png", "comparar_luta.png")
    antes_depois(os.path.join(v, "v8/conversa.png"), "conversa_ferrugem.png", "comparar_conversa.png")
    print("telas em", SAI)


if __name__ == "__main__":
    main()
