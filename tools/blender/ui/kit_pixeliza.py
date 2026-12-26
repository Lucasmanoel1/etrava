"""Fase U — U1-01: pixelizador do kit da interface.

Uso: python -I tools/blender/ui/kit_pixeliza.py <raiz do projeto> <pasta_render>

Lê as peças renderizadas em 4x por `kit.py`, reduz para o tamanho de arte (média em caixa 4x4, alfa 0/255,
paleta adaptativa por peça), regulariza as faixas que esticam nos 9-patches (perfil constante, miolo plano),
compacta, deriva as variantes (botão sobre/pressionado/desativado, aba ativa, encaixes de equipamento, caixa
marcada, foco, barras) e escreve:
  assets/ui/peles/<pele>/<nome>.png     todas as peças das duas peles
  assets/config/ui_peles.yaml           split/pad e cores por pele
  docs/capturas/u1/prancha_kit.png      cada peça em 1x e 3x sobre fundo claro e escuro
Determinístico: sem aleatoriedade.
"""
import os
import sys

import numpy as np
from PIL import Image, ImageDraw, ImageFont

sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
from u0_pixeliza import contorno, quantizar, reduzir  # noqa: E402

RAIZ = sys.argv[1] if len(sys.argv) > 1 else "."
REN = sys.argv[2] if len(sys.argv) > 2 else os.path.join(RAIZ, "build/u1/render")
SAI = os.path.join(RAIZ, "assets/ui/peles")
BANDA = 16  # comprimento mínimo da faixa que estica, no arquivo final

PELES = {
    "ferrugem": dict(
        brasa=(255, 120, 40), vida=((236, 112, 98), (178, 30, 34), (96, 12, 22)), folego=((255, 226, 140), (226, 150, 46), (140, 84, 24)),
        cores=dict(tinta="E8DCC4", tinta_suave="CEC0A6", ferrugem="F2B486", tinta_clara="EEE6D2", desativado="807462",
                   tinta_papel="241C18", tinta_papel_suave="5A4636", ferrugem_papel="6E2C22", brasa="FF7828")),
    "caldris": dict(
        brasa=(255, 178, 80), vida=((236, 112, 98), (178, 30, 34), (96, 12, 22)), folego=((255, 226, 140), (226, 150, 46), (140, 84, 24)),
        cores=dict(tinta="EADFC6", tinta_suave="C6BAA0", ferrugem="E6C478", tinta_clara="EEE6D2", desativado="807866",
                   tinta_papel="241C18", tinta_papel_suave="5A4636", ferrugem_papel="6E2C22", brasa="FFB250")),
}

# render -> (cores da paleta, split) das peças que são 9-patch e passam pela regularização
SPLIT = {
    "painel": (40, (20, 20, 20, 20)), "placa": (28, (6, 6, 6, 6)), "pergaminho": (28, (6, 6, 6, 6)),
    "poco": (20, (4, 4, 4, 4)), "aba": (24, (5, 5, 5, 5)), "encaixe": (24, (5, 5, 5, 5)),
    "retrato": (24, (10, 10, 10, 10)), "calha": (20, (4, 4, 4, 4)), "trilho_v": (14, (0, 0, 5, 5)),
    "pegador_v": (16, (0, 0, 5, 5)), "trilho_h": (12, (3, 3, 0, 0)), "caixa": (14, (4, 4, 4, 4)),
    "divisoria": (12, (6, 6, 0, 0)),
}
# peças de tamanho fixo (render -> cores)
FIXAS = {"encaixe32": 24, "encaixe_acao": 24, "encaixe_peq": 20, "suporte": 24, "tecla": 16, "tecla_larga": 16,
         "frasco_vida": 30, "frasco_folego": 30, "frasco_vazio": 30, "medalhao": 28, "logo": 32,
         "divisoria_ornada": 20, "losango": 8, "pino": 14}
ICONES = ["ic_golpe", "ic_pesado", "ic_empurrao", "ic_esquiva", "ic_render"]
SILHUETAS = ["cabeca", "corpo", "mao", "mao2", "acessorio"]

# pad por ID (esq, dir, cima, baixo); split vem da peça. Mantém os pads de assets/config/ui.yaml de hoje.
PAD = {
    "painel_madeira": (18, 18, 18, 18), "pergaminho": (10, 10, 10, 10), "pergaminho_escuro": (5, 5, 5, 5),
    "couro": (8, 8, 8, 8), "botao": (8, 8, 4, 5), "botao_sobre": (8, 8, 4, 5), "botao_press": (8, 8, 5, 4),
    "botao_desativado": (8, 8, 4, 5), "aba": (6, 15, 3, 3), "aba_ativa": (6, 15, 3, 3),
    "rolagem_trilho": (0, 0, 0, 0), "rolagem_pegador": (0, 0, 0, 0), "divisoria": (0, 0, 0, 0), "divisoria_v": (0, 0, 0, 0),
    "moldura_retrato": (8, 8, 8, 8), "moldura_icone": (4, 4, 4, 4), "moldura_icone_sel": (4, 4, 4, 4), "encaixe": (4, 4, 4, 4),
    "foco": (0, 0, 0, 0), "barra_fundo": (3, 3, 3, 3), "barra_vida": (0, 0, 0, 0), "barra_folego": (0, 0, 0, 0),
    "deslizante_trilho": (0, 0, 0, 0), "placa": (8, 8, 4, 5),
}
SPLIT_ID = {  # split por ID quando difere do da peça de origem
    "pergaminho_escuro": (4, 4, 4, 4), "couro": (6, 6, 6, 6), "painel_madeira": (20, 20, 20, 20),
    "foco": (3, 3, 3, 3), "barra_vida": (2, 2, 2, 2), "barra_folego": (2, 2, 2, 2), "caixa": None, "caixa_marcada": None,
    "divisoria_v": (0, 0, 6, 6),
}


# ------------------------------------------------------------------ operações em imagem

def arr(im):
    return np.asarray(im.convert("RGBA")).copy()


def img(a):
    return Image.fromarray(a.astype(np.uint8), "RGBA")


def mediana(bloco, eixo):
    """Mediana por canal ao longo do eixo (mantém a dimensão)."""
    return np.median(bloco, axis=eixo, keepdims=True).astype(np.uint8)


def regularizar(a, split):
    """Faixas que esticam ficam com perfil constante (uma linha/coluna replicada); o miolo, plano."""
    e, d, c, b = split
    H, W = a.shape[:2]
    a = a.copy()
    xs0, xs1 = e, W - d
    ys0, ys1 = c, H - b
    th = (xs1 - xs0) // 3
    tv = (ys1 - ys0) // 3
    h_estica = e + d > 0 or (c + b == 0)
    v_estica = c + b > 0 or (e + d == 0)

    def faixa_h(y0, y1):  # estica na horizontal: cada linha vira constante
        if y1 <= y0 or xs1 <= xs0:
            return
        meio = a[y0:y1, xs0 + th: max(xs0 + th + 1, xs1 - th)]
        a[y0:y1, xs0:xs1] = mediana(meio, 1)

    def faixa_v(x0, x1):
        if x1 <= x0 or ys1 <= ys0:
            return
        meio = a[ys0 + tv: max(ys0 + tv + 1, ys1 - tv), x0:x1]
        a[ys0:ys1, x0:x1] = mediana(meio, 0)

    if e + d > 0 and c + b == 0:
        faixa_h(0, H)
    elif c + b > 0 and e + d == 0:
        faixa_v(0, W)
    else:
        faixa_h(0, c)
        faixa_h(H - b, H)
        faixa_v(0, e)
        faixa_v(W - d, W)
        centro = a[ys0 + tv: max(ys0 + tv + 1, ys1 - tv), xs0 + th: max(xs0 + th + 1, xs1 - th)]
        if centro.size:
            cor = np.median(centro.reshape(-1, 4), axis=0).astype(np.uint8)
            a[ys0:ys1, xs0:xs1] = cor
    return a


def compactar(a, split, banda=BANDA):
    """Encurta as faixas que esticam (constantes) para `banda` px: o 9-patch estica igual, o arquivo é pequeno."""
    e, d, c, b = split
    H, W = a.shape[:2]
    if e + d > 0:
        n = min(banda, W - e - d)
        a = np.concatenate([a[:, :e], a[:, e:e + n], a[:, W - d:]], axis=1)
    H, W = a.shape[:2]
    if c + b > 0:
        n = min(banda, H - c - b)
        a = np.concatenate([a[:c], a[c:c + n], a[H - b:]], axis=0)
    return a


def escurecer(a, f, dessat=0.0):
    a = a.astype(np.float64)
    lum = (a[..., 0] * 0.3 + a[..., 1] * 0.59 + a[..., 2] * 0.11)[..., None]
    rgb = a[..., :3] * (1 - dessat) + lum * dessat
    a[..., :3] = np.clip(rgb * f, 0, 255)
    return a.astype(np.uint8)


def misturar(a, x, y, cor, alfa):
    if 0 <= y < a.shape[0] and 0 <= x < a.shape[1] and a[y, x, 3] > 0:
        a[y, x, :3] = (a[y, x, :3] * (1 - alfa) + np.array(cor) * alfa).astype(np.uint8)


def fio(a, off, cor, alfa=1.0, brilho=0.35):
    """Fio de brasa em retângulo a `off` px da borda (sem os 4 cantos), com um halo fraco por dentro."""
    H, W = a.shape[:2]
    for k, al in ((off, alfa), (off + 1, brilho)):
        for x in range(off + 1, W - off - 1):
            misturar(a, x, k, cor, al)
            misturar(a, x, H - 1 - k, cor, al)
        for y in range(off + 1, H - off - 1):
            misturar(a, k, y, cor, al)
            misturar(a, W - 1 - k, y, cor, al)
    return a


def fio_baixo(a, off, cor):
    H, W = a.shape[:2]
    for x in range(off + 1, W - off - 1):
        misturar(a, x, H - 1 - off, cor, 1.0)
        misturar(a, x, H - 2 - off, cor, 0.35)
    return a


def pix(pele, nome, n, contornar=False, pasta=None):
    caminho = os.path.join(REN, pasta or pele, nome + ".png")
    im = quantizar(reduzir(Image.open(caminho)), n)
    return contorno(im) if contornar else im


def nove(im, split, w, h):
    """9-patch estilo libGDX (vizinho mais próximo) para a prancha e para conferir esticamento."""
    e, d, c, b = split
    W, H = im.size
    out = Image.new("RGBA", (w, h))
    xs = [(0, e, 0, e), (e, W - d, e, w - d), (W - d, W, w - d, w)]
    ys = [(0, c, 0, c), (c, H - b, c, h - b), (H - b, H, h - b, h)]
    for sx0, sx1, dx0, dx1 in xs:
        for sy0, sy1, dy0, dy1 in ys:
            if sx1 > sx0 and sy1 > sy0 and dx1 > dx0 and dy1 > dy0:
                p = im.crop((sx0, sy0, sx1, sy1)).resize((dx1 - dx0, dy1 - dy0), Image.NEAREST)
                out.paste(p, (dx0, dy0))
    return out


# ------------------------------------------------------------------ montagem de uma pele

MIOLO = {"painel_madeira": 0.78, "pergaminho": 0.8, "pergaminho_escuro": 0.5, "couro": 0.76}  # ID -> brilho do couro


def ladrilho(pele, fator, n=48):
    """Ladrilho sem emenda do fundo: o recorte misturado com ele mesmo deslocado meio ladrilho nas bordas."""
    f = arr(pix(pele, "fundo", 32)).astype(np.float64)
    t = f[24:24 + n, 24:24 + n, :3]
    s = np.roll(np.roll(t, n // 2, 0), n // 2, 1)
    y, x = np.mgrid[0:n, 0:n]
    w = np.minimum(np.minimum(x, n - 1 - x), np.minimum(y, n - 1 - y)) / (n / 2)
    w = np.clip(w * 1.8, 0, 1)[..., None]
    rgb = np.clip((t * w + s * (1 - w)) * fator, 0, 255)
    out = np.concatenate([rgb, np.full((n, n, 1), 255.0)], axis=2)
    return img(out)


def montar(pele):
    cfg = PELES[pele]
    brasa = cfg["brasa"]
    pecas = {}  # nome -> (Image, split|None, pad|None)

    base = {}
    for r in SPLIT:
        n, sp = SPLIT[r]
        a = regularizar(arr(pix(pele, r, n)), sp)
        if r == "retrato":
            e, d, c, b = sp
            a[c:a.shape[0] - b, e:a.shape[1] - d] = 0  # miolo transparente
        base[r] = compactar(a, sp)

    def p9(nome_id, a, split):
        pecas[nome_id] = (img(a), split, PAD.get(nome_id, (0, 0, 0, 0)))

    p9("painel_madeira", base["painel"], (20, 20, 20, 20))
    p9("pergaminho", base["pergaminho"], (6, 6, 6, 6))
    p9("pergaminho_escuro", base["poco"], (4, 4, 4, 4))
    p9("couro", base["placa"], (6, 6, 6, 6))
    p9("placa", base["placa"], (6, 6, 6, 6))
    p9("botao", base["placa"], (6, 6, 6, 6))
    p9("botao_sobre", fio(base["placa"].copy(), 3, brasa), (6, 6, 6, 6))
    pressionado = escurecer(base["placa"][::-1].copy(), 0.8)
    p9("botao_press", pressionado, (6, 6, 6, 6))
    p9("botao_desativado", escurecer(base["placa"], 0.7, 0.75), (6, 6, 6, 6))
    p9("aba", base["aba"], (5, 5, 5, 5))
    p9("aba_ativa", fio_baixo(escurecer(base["aba"], 1.18).copy(), 3, brasa), (5, 5, 5, 5))
    p9("encaixe", base["encaixe"], (5, 5, 5, 5))
    p9("moldura_icone", base["encaixe"], (5, 5, 5, 5))
    p9("moldura_icone_sel", fio(base["encaixe"].copy(), 3, brasa, 1.0, 0.45), (5, 5, 5, 5))
    p9("moldura_retrato", base["retrato"], (10, 10, 10, 10))
    p9("barra_fundo", base["calha"], (4, 4, 4, 4))
    p9("rolagem_trilho", base["trilho_v"], (0, 0, 5, 5))
    p9("rolagem_pegador", base["pegador_v"], (0, 0, 5, 5))
    p9("deslizante_trilho", base["trilho_h"], (3, 3, 0, 0))
    p9("divisoria", base["divisoria"], (6, 6, 0, 0))
    p9("divisoria_v", np.ascontiguousarray(base["divisoria"].transpose(1, 0, 2)), (0, 0, 6, 6))
    p9("caixa", base["caixa"], None)

    # caixa marcada: losango de brasa no meio
    cm = base["caixa"].copy()
    H, W = cm.shape[:2]
    for y in range(H):
        for x in range(W):
            dx, dy = abs(x - (W - 1) / 2), abs(y - (H - 1) / 2)
            if dx + dy <= 3.0:
                cm[y, x] = (*brasa, 255)
            if dx + dy <= 1.1:
                cm[y, x] = (255, 238, 200, 255)
    pecas["caixa_marcada"] = (img(cm), None, None)
    pecas["caixa"] = (img(base["caixa"]), None, None)

    # foco: aro de brasa (24x24) com halo fraco
    fc = np.zeros((24, 24, 4), np.uint8)
    for k, al in ((0, 255), (1, 100)):
        for i in range(1 + k, 23 - k):
            for (x, y) in ((i, k), (i, 23 - k), (k, i), (23 - k, i)):
                fc[y, x] = (*brasa, al)
    pecas["foco"] = (img(fc), (3, 3, 3, 3), (0, 0, 0, 0))

    # barras: enchimento 10x6 com brilho em cima
    for nome, chave in (("barra_vida", "vida"), ("barra_folego", "folego")):
        claro, meio, escuro = cfg[chave]
        b = np.zeros((6, 10, 4), np.uint8)
        linhas = [claro, tuple(int(c * 0.5 + m * 0.5) for c, m in zip(claro, meio)), meio, meio, escuro, tuple(int(c * 0.6) for c in escuro)]
        for y, cor in enumerate(linhas):
            b[y, :] = (*cor, 255)
        b[:, 0] = (*(int(c * 0.6) for c in escuro), 255)
        b[:, 9] = b[:, 0]
        for y in (0, 5):
            b[y, 0] = b[y, 9] = (0, 0, 0, 0)
        pecas[nome] = (img(b), (2, 2, 2, 2), (0, 0, 0, 0))

    # peças de tamanho fixo
    for r, n in FIXAS.items():
        if r == "encaixe32":
            continue
        pecas[r if r != "pino" else "deslizante_pino"] = (pix(pele, r, n), None, None)
    # peças que a interface chama pelo ID do kit
    pecas["encaixe_acao"] = (pecas["encaixe_acao"][0], None, None)
    # U1b: a tecla larga estica com o nome da tecla dentro (Esc, Enter, Espaço…)
    pecas["tecla_larga"] = (pecas["tecla_larga"][0], (4, 4, 4, 4), (4, 4, 1, 2))
    for i in ICONES:
        pecas[i] = (pix(pele, i, 14, True, "icones"), None, None)

    # encaixes de equipamento: encaixe 32x32 + a silhueta de hoje, clara e fraca, por cima
    enc = pix(pele, "encaixe32", FIXAS["encaixe32"]).convert("RGBA")
    for s in SILHUETAS:
        caminho = os.path.join(RAIZ, "assets/ui", "encaixe_%s.png" % s)
        base_img = enc.copy()
        if os.path.exists(caminho):
            sil = arr(Image.open(caminho))
            lum = sil[..., :3].astype(np.float64)
            clara = np.clip(lum * 0.35 + np.array([236, 224, 198]) * 0.65, 0, 255)
            sil[..., :3] = clara.astype(np.uint8)
            sil[..., 3] = (sil[..., 3] * 0.72).astype(np.uint8)
            base_img.alpha_composite(img(sil))
        pecas["encaixe_" + s] = (base_img, None, None)
    # moldura de ícone vai POR CIMA do conteúdo (TelaMochila): só o aro, miolo vazado
    for nome_id in ("moldura_icone", "moldura_icone_sel"):
        im, sp, pad = pecas[nome_id]
        a = arr(im)
        e, d, c, b = sp
        a[c:a.shape[0] - b, e:a.shape[1] - d, 3] = 0
        pecas[nome_id] = (img(a), sp, pad)
    for nome_id, fator in MIOLO.items():
        im, sp, pad = pecas[nome_id]
        a = arr(im)
        e, d, c, b = sp
        a[c:a.shape[0] - b, e:a.shape[1] - d, 3] = 0  # o Tema desenha o ladrilho por baixo
        pecas[nome_id] = (img(a), sp, pad)
        pecas[nome_id + "_miolo"] = (ladrilho(pele, fator), None, None)
    return pecas


def escrever(pele, pecas):
    d = os.path.join(SAI, pele)
    os.makedirs(d, exist_ok=True)
    for nome, (im, _, _) in sorted(pecas.items()):
        im.save(os.path.join(d, nome + ".png"))


# ------------------------------------------------------------------ yaml

def yaml(todas):
    L = ["# GERADO por `gradlew :tools:uiKit` (tools/blender/ui/kit.py + kit_pixeliza.py) — não edite à mão.",
         "# Peles da interface (Fase U). split/pad em px de arte (esq, dir, cima, baixo), como em ui.yaml;",
         "# peça sem split é imagem simples. Peça que a pele não tem vale a de assets/ui/<nome>.png.",
         "peles:"]
    for pele, pecas in todas.items():
        L.append("  %s:" % pele)
        L.append("    pecas:")
        for nome in sorted(pecas):
            _, sp, pad = pecas[nome]
            if sp is None:
                L.append("      ui.%s: {}" % nome)
            else:
                L.append("      ui.%s: {split: %s, pad: %s}" % (nome, list(sp), list(pad)))
        L.append("    cores:")
        for k, v in PELES[pele]["cores"].items():
            L.append('      %s: "%s"' % (k, v))
    return "\n".join(L) + "\n"


# ------------------------------------------------------------------ prancha

def prancha(todas, caminho):
    """Cada peça das duas peles: 1x e 3x sobre fundo claro e escuro (nessa ordem) e, nos 9-patches, duas
    versões esticadas (2x) para ver se o perfil das faixas fica constante."""
    claro, escuro = (206, 194, 170), (28, 24, 22)
    fonte = ImageFont.truetype(os.path.join(RAIZ, "assets/fontes/Alegreya.ttf"), 14)
    titulo = ImageFont.truetype(os.path.join(RAIZ, "assets/fontes/AlegreyaSC-Bold.ttf"), 28)
    LARG, PAD_C = 2400, 6
    blocos = []  # (pele, nome, [(x, y, imagem, bg)], w, h)
    for pele, pecas in todas.items():
        for nome in sorted(pecas):
            im, sp, _ = pecas[nome]
            cels = []
            for z in (1, 3):
                for bg in (claro, escuro):
                    cels.append((im.resize((im.width * z, im.height * z), Image.NEAREST), bg))
            if sp and sum(sp) > 0:
                e, d, c, b = sp
                for fw, fh in ((1, 1), (3, 3)):
                    w = im.width if e + d == 0 else max(e + d + 2, min(260, (e + d) * (fw + 1) + 4 * fw * 4))
                    h = im.height if c + b == 0 else max(c + b + 2, min(150, (c + b) * (fh + 1) + 4 * fh * 4))
                    cels.append((nove(im, sp, w, h).resize((w * 2, h * 2), Image.NEAREST), escuro))
            x = y = 0
            linha = 0
            pos = []
            for g, bg in cels:
                cw, ch = g.width + 2 * PAD_C, g.height + 2 * PAD_C
                if x and x + cw > LARG - 40:
                    x, y, linha = 0, y + linha + 4, 0
                pos.append((x, y + 20, g, bg))
                x += cw + 4
                linha = max(linha, ch)
            blocos.append((pele, nome, pos, min(LARG - 20, max(p[0] + p[2].width + 2 * PAD_C for p in pos)), y + linha + 20))
    ops, y, x, linha, atual = [], 10, 10, 0, None
    for pele, nome, pos, bw, bh in blocos:
        if pele != atual:
            y += linha + (20 if atual else 0)
            atual, x, linha = pele, 10, 0
            ops.append(("t", 10, y, pele.upper() + "   (1x claro | 1x escuro | 3x claro | 3x escuro | 9-patch esticado 2x)"))
            y += 44
        if x + bw > LARG - 10:
            x, y, linha = 10, y + linha + 14, 0
        ops.append(("n", x, y, nome))
        for cx, cy, g, bg in pos:
            ops.append(("c", x + cx, y + cy, g, bg))
        x += bw + 18
        linha = max(linha, bh)
    H = y + linha + 20
    pr = Image.new("RGB", (LARG, H), (62, 60, 58))
    dr = ImageDraw.Draw(pr)
    for o in ops:
        if o[0] == "t":
            dr.text((o[1], o[2]), o[3], font=titulo, fill=(232, 220, 196))
        elif o[0] == "n":
            dr.text((o[1], o[2]), o[3], font=fonte, fill=(214, 202, 176))
        else:
            _, x0, y0, g, bg = o
            dr.rectangle((x0, y0, x0 + g.width + 2 * PAD_C - 1, y0 + g.height + 2 * PAD_C - 1), fill=bg)
            pr.paste(g, (x0 + PAD_C, y0 + PAD_C), g)
    os.makedirs(os.path.dirname(caminho), exist_ok=True)
    pr.save(caminho)


def main():
    if os.environ.get("KIT_SO") == "logo":  # só o nome do jogo (D-232)
        for pele in PELES:
            pix(pele, "logo", FIXAS["logo"]).save(os.path.join(RAIZ, "assets/ui/peles", pele, "logo.png"))
        return
    todas = {}
    for pele in PELES:
        pecas = montar(pele)
        escrever(pele, pecas)
        todas[pele] = pecas
    cfg = os.path.join(RAIZ, "assets/config/ui_peles.yaml")
    with open(cfg, "w", encoding="utf-8", newline="\n") as f:
        f.write(yaml(todas))
    prancha(todas, os.path.join(RAIZ, "docs/capturas/u1/prancha_kit.png"))
    print("kit pixelizado: %d peças por pele" % len(todas["ferrugem"]))


if __name__ == "__main__":
    main()
