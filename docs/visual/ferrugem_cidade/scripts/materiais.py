# R0-03: materiais de Brasa-Velha para o rasterizador da prancha (iso.py).
# Cada material: f(P, n, u, v, info, luz) -> (rampa, valor 0..1). u = metros ao longo da face (horizontal),
# v = metros para cima (altura na parede; distância desde o beiral no telhado). Detalhe de 2–4 px (STYLE §4.1).
import math
from iso import h

PX_U = 1 / 32      # 1 px de arte ao longo de uma parede alinhada ao mundo
PX_Z = 1 / 28      # 1 px de arte na vertical


def _abertura(u, v, info):
    """Janela de arco baixo / porta de tábua / boca de forno: devolve (tipo, du, dv) ou None."""
    for ab in info.get('ab', ()):
        tipo, u0, u1, z0, z1 = ab[:5]
        arco = ab[5] if len(ab) > 5 else 0.25
        if not (u0 - 0.12 <= u <= u1 + 0.12 and z0 - 0.08 <= v <= z1 + 0.14): continue
        uc, meia = (u0 + u1) / 2, (u1 - u0) / 2
        t = min(1.0, abs(u - uc) / meia) if meia else 1
        topo = z1 - arco + arco * math.sqrt(max(0.0, 1 - t * t))
        if u0 <= u <= u1 and z0 <= v <= topo:
            return tipo, u - u0, v - z0
        # aro de tijolo em pé por cima do arco; peitoril de pedra embaixo da janela
        if u0 - 0.1 <= u <= u1 + 0.1 and topo < v <= topo + 0.13 and tipo != 'rombo':
            return 'aro', u, v
        if tipo == 'janela' and z0 - 0.08 <= v < z0 and u0 - 0.06 <= u <= u1 + 0.06:
            return 'peitoril', u, v
    return None


def _vao(tipo, du, dv, luz, info):
    if tipo == 'janela':
        # vidro escuro com cruzeta de madeira
        if int(du / PX_U) % 9 == 4 or abs(dv - 0.45) < PX_Z:
            return 'madeira_escura', 0.45
        return 'vidro', 0.15 + 0.25 * (dv > 0.5)
    if tipo == 'porta':
        if int(du / PX_U) % 6 == 0: return 'madeira_escura', 0.1          # junta de tábua
        if abs(dv - 0.4) < PX_Z * 1.5 or abs(dv - 1.6) < PX_Z * 1.5: return 'ferro', 0.35  # ferragem
        return 'madeira', luz * 0.8 + 0.08 * (h(int(du / PX_U) // 6, 3) - 0.5)
    if tipo == 'portao':
        if int(du / PX_U) % 7 == 0: return 'madeira_escura', 0.1
        if abs(dv - 0.5) < PX_Z * 1.5 or abs(dv - 2.0) < PX_Z * 1.5 or abs(dv - du * 0.6 - 0.5) < PX_Z * 1.2:
            return 'madeira_escura', 0.5
        return 'madeira_clara', luz * 0.85 + 0.08 * (h(int(du / PX_U) // 7, 5) - 0.5)
    if tipo == 'brasa':
        q = dv / 1.0
        return 'fogo', max(0.0, 0.95 - q * 0.55 + 0.25 * (h(int(du * 20), int(dv * 20)) - 0.5))
    if tipo == 'boca_morta':
        # boca entupida: escória e entulho escuro, nada de fundo
        return ('escoria', 0.12 + 0.3 * h(int(du * 12), int(dv * 14), 9)) if dv < 0.7 + 0.2 * h(int(du * 6), 1) \
            else ('quase_preto', 0.2)
    if tipo == 'rombo':
        return 'quase_preto', 0.0
    return 'quase_preto', 0.2


def tijolo(P, n, u, v, info, luz):
    ab = _abertura(u, v, info)
    if ab and ab[0] != 'emparedado':
        tipo, du, dv = ab
        if tipo == 'aro':
            if int(u / PX_U) % 3 == 0: return 'tijolo', luz - 0.3
            return 'tijolo', luz + 0.05
        if tipo == 'peitoril': return 'pedra', luz
        return _vao(tipo, du, dv, luz, info)
    hc = 3 * PX_Z                                   # fiada: 2 px de tijolo + 1 de junta
    fila = math.floor(v / hc); fv = v - fila * hc
    L = 0.25
    off = (fila % 2) * L / 2
    col = math.floor((u + off) / L); fu = (u + off) - col * L
    junta = fv < PX_Z * 0.999 or fu < PX_U * 0.999
    s = info.get('semente', 0)
    r1, r2 = h(fila, col, s), h(col, fila, s + 7)
    rampa = 'tijolo_queimado' if r1 < 0.14 else 'tijolo'
    val = luz + (r2 - 0.5) * 0.14
    if junta: val -= 0.24
    # base mais escura (respingo, umidade) e fuligem: no alto e por cima das aberturas
    if v < 0.45: val -= 0.12
    fu_ = info.get('fuligem', 0.0)
    if fu_:
        alto = info.get('alto', 3.5); fx = info.get('faixa_fuligem', 0.9)
        if v > alto - fx: val -= fu_ * (v - (alto - fx)) / fx * 0.4 + 0.12 * fu_ * (h(int(u / PX_U) // 2, fila // 3) - 0.5)
        for ab_ in info.get('ab', ()):
            if ab_[1] - 0.1 < u < ab_[2] + 0.1 and ab_[4] < v < ab_[4] + 0.9 and ab_[0] in ('janela', 'brasa'):
                val -= fu_ * 0.25 * (1 - (v - ab_[4]) / 0.9) + 0.1 * (h(int(u / PX_U), 1) - 0.5) * fu_
    if ab and ab[0] == 'emparedado': val += 0.1; rampa = 'tijolo' if r1 > 0.3 else 'tijolo_queimado'
    # remendo de tijolo novo (mais claro) em parede velha
    for (ru0, ru1, rv0, rv1) in info.get('remendo_tijolo', ()):
        if ru0 <= u <= ru1 and rv0 <= v <= rv1: val += 0.12; rampa = 'tijolo'
    return rampa, val


def chapa(P, n, u, v, info, luz):
    """Chapa ondulada: ondas ao longo da descida (crista clara, vale escuro), placas de 0,75 × 1,6 m,
    algumas inteiras de ferrugem (remendo), escorrido de ferrugem na borda de baixo de cada placa."""
    pu, pv = 0.75, 1.6
    cu = math.floor(u / pu); cv = math.floor((v + (cu % 2) * 0.3) / pv)
    fu = u - cu * pu; fv = (v + (cu % 2) * 0.3) - cv * pv
    s = info.get('semente', 0)
    onda = (int(u / PX_U) % 4)
    dv_onda = (0.16, 0.06, -0.12, -0.04)[onda]
    rh = h(cu, cv, s)
    oxid = info.get('oxid', 0.35)
    ferr = False
    if rh < oxid * 0.3:
        ferr = True                                # placa inteira enferrujada (remendo)
    else:
        coluna = int(u / PX_U) // 2
        esc = h(coluna, cv, s + 3)
        comp = 0.15 + 1.1 * h(coluna, cv, s + 4) ** 2
        if esc < oxid * 0.45 and fv > pv - comp: ferr = True   # escorrido descendo da sobreposição de cima
        elif fv > pv - 0.07 and h(cu, cv, s + 6) < oxid * 1.5: ferr = True
    val = luz - 0.08 + dv_onda + (h(cu, cv, s + 1) - 0.5) * 0.12
    rampa = 'ferrugem' if ferr else 'chapa'
    if ferr: val -= 0.22
    if fv > pv - PX_Z * 1.2: val -= 0.3              # sobreposição da placa de cima: linha de sombra
    if fu < PX_U: val -= 0.15
    return rampa, val


def lousa(P, n, u, v, info, luz):
    """Telhas de lousa: fiadas de 0,16 m ao longo da descida, peças de 0,22 m desencontradas;
    a borda de baixo de cada fiada faz linha de sombra; uma peça ou outra mais velha (ardósia azulada)."""
    fh = 0.16
    fila = math.floor(v / fh); fv = v - fila * fh
    L = 0.22; off = (fila % 2) * L / 2
    col = math.floor((u + off) / L); fu = (u + off) - col * L
    s = info.get('semente', 0)
    r = h(fila, col, s + 11)
    rampa = 'ardosia' if r < 0.06 else 'lousa'
    val = luz + (h(col, fila, s) - 0.5) * 0.16 - (0.15 if rampa == 'ardosia' else 0)
    if fv < 0.045: val -= 0.3                      # sombra da fiada de cima
    elif fu < PX_U * 1.2: val -= 0.14
    if info.get('musgo') and h(col, fila, 99) < info['musgo'] and fv < 0.09: return 'grama', luz - 0.2
    return rampa, val


def escoria(P, n, u, v, info, luz):
    """Escória: torrões de 2–3 px com brilho vítreo; no alto do monte, horta e mato (o jardim)."""
    s = info.get('semente', 0)
    gx, gy = math.floor(P[0] * 14), math.floor(P[1] * 14)
    r = h(gx, gy, s)
    jardim = info.get('jardim', 0.0)
    if jardim and n[2] > 0.82 and P[2] > info.get('jardim_z', 0.4) and h(gx // 2, gy // 2, s + 5) < jardim:
        return 'grama', luz * 0.8 + (r - 0.5) * 0.3
    val = luz * 0.6 + (r - 0.5) * 0.45
    if r > 0.96: val = 0.95                         # brilho de vidro
    return 'escoria', val


def ferro(P, n, u, v, info, luz):
    s = info.get('semente', 0)
    r = h(math.floor(P[0] * 8), math.floor(P[1] * 8), math.floor(P[2] * 8) + s)
    if r < info.get('oxid', 0.45): return 'ferrugem', luz * 0.85 + (r - 0.2) * 0.3
    return 'ferro', luz + (r - 0.5) * 0.2


def chapa_rebitada(P, n, u, v, info, luz):
    """Ferro enferrujado de caldeira: placas de 0,6 m com rebites (1 px claro + 1 escuro)."""
    pu, pv = 0.6, 0.5
    cu, cv = math.floor(u / pu), math.floor(v / pv)
    fu, fv = u - cu * pu, v - cv * pv
    s = info.get('semente', 0)
    if fu < PX_U or fv < PX_Z: return 'ferrugem', luz - 0.35
    if (abs(fu - 0.06) < PX_U or abs(fu - pu + 0.06) < PX_U) and int(fv / PX_Z) % 4 == 2:
        return 'ferrugem', luz + 0.3
    r = h(cu, cv, s)
    m = h(math.floor(u * 6), math.floor(v * 5), s + 2) * 0.6 + h(math.floor(u * 16), math.floor(v * 14), s) * 0.4
    if m > 0.72 - r * 0.15: return 'ferro', luz * 0.85 + (r - 0.5) * 0.2     # ferro aparecendo onde a crosta caiu
    return 'ferrugem', luz * 0.8 - 0.05 + (m - 0.4) * 0.3


def cobre(P, n, u, v, info, luz):
    """Cobre batido: martelado em células de 3 px (valor alterna), reflexo forte; azinhavre em manchas."""
    s = info.get('semente', 0)
    gu, gv = math.floor(u / (3 * PX_U)), math.floor(v / (3 * PX_Z))
    mancha = h(math.floor(u * 2.5), math.floor(v * 2.5), s) * 0.6 + h(gu, gv, s + 1) * 0.4
    if mancha < info.get('azinhavre', 0.22) * 1.2: return 'azinhavre', luz * 0.85 + (h(gu, gv, 5) - 0.5) * 0.3
    val = luz ** 1.4 - 0.12 + (h(gu, gv, s + 2) - 0.5) * 0.35
    if 0.6 < luz < 0.72: val += 0.2                  # faixa de reflexo
    return 'cobre', val


def madeira(P, n, u, v, info, luz):
    if int(u / PX_U) % 6 == 0: return 'madeira', 0.05
    return 'madeira', luz * 0.9 + (h(int(u / PX_U) // 6, int(v * 3), 2) - 0.5) * 0.15


def simples(rampa, k=1.0, d=0.0):
    return lambda P, n, u, v, info, luz: (rampa, luz * k + d)


def tecido_cantoes(P, n, u, v, info, luz):
    """Pano azul dos Cantões com a faixa clara (o sal) no meio."""
    if 0.30 < v < 0.42: return 'linho', luz * 0.85
    if v < 0.06: return 'tecido_azul', 0.1
    return 'tecido_azul', luz * 0.95 + 0.06 * math.sin(u * 30)


def saco(P, n, u, v, info, luz):
    return 'linho', luz * 0.85 + (h(int(u * 20), int(v * 20)) - 0.5) * 0.12


MATERIAIS = {
    'tijolo': tijolo, 'chapa': chapa, 'lousa': lousa, 'escoria': escoria, 'ferro': ferro,
    'chapa_rebitada': chapa_rebitada, 'cobre': cobre, 'madeira': madeira, 'tecido_cantoes': tecido_cantoes,
    'saco': saco, 'escuro': simples('quase_preto', 0.3), 'madeira_escura': simples('madeira_escura'),
    'pedra': simples('pedra'), 'brasa': lambda P, n, u, v, info, luz: ('fogo', 0.6 + 0.4 * h(int(u * 30), int(v * 30))),
}
