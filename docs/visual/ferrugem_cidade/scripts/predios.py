# R0-03: blockout das 6 construções da fatia de Brasa-Velha e da Velha, com as pegadas e alturas da
# tabela do R2.md. É matéria de prancha (silhueta e material), não sprite: o R2 refaz no Blender.
# Eixos: x desce para a direita na tela, y desce para a esquerda; a face +y (esquerda) é a da luz.
from iso import Cena

ESQ = lambda x0, x1, y: ((x0, y), (x1, y))          # face esquerda (y = cte), u cresce para a direita
DIR = lambda x, y0, y1: ((x, y1), (x, y0))          # face direita (x = cte), u cresce para a direita


def _paredes(c, x0, y0, x1, y1, z1, ab_esq=(), ab_dir=(), fuligem=0.5, semente=0, z1_esq=None, z1_esq_b=None):
    # as faces de trás também entram (a câmera não as vê, mas fecham a silhueta das ruínas e da sacada)
    c.parede((x0, y0), (x1, y0), 0, z1, 'tijolo', semente=semente + 1)
    c.parede((x0, y0), (x0, y1), 0, z1 if z1_esq is None else z1_esq, 'tijolo', semente=semente + 2)
    a, b = ESQ(x0, x1, y1)
    c.parede(a, b, 0, z1 if z1_esq is None else z1_esq, 'tijolo', z1b=z1_esq_b, ab=ab_esq, fuligem=fuligem,
             alto=z1, semente=semente + 3)
    a, b = DIR(x1, y0, y1)
    c.parede(a, b, 0, z1, 'tijolo', ab=ab_dir, fuligem=fuligem, alto=z1, semente=semente + 4)


def chamine(c, x, y, z0, z1, l=0.55, semente=0):
    c.caixa(x, y, x + l, y + l, z0, z1, 'tijolo', topo='escuro', semente=semente, fuligem=1.0, alto=z1)
    c.caixa(x - 0.06, y - 0.06, x + l + 0.06, y + l + 0.06, z1 - 0.12, z1, 'tijolo', semente=semente + 1)


def casa_tijolo():
    """bv_casa_tijolo (variante a): 5 × 6 m, 5 m. Caixa de tijolo, telhado de chapa de uma água
    descendo para a frente-direita, chaminé curta atrás, remendo de chapa enferrujada."""
    c = Cena()
    W, D = 5.0, 6.0
    zf, zt = 3.2, 4.7
    _paredes(c, 0, 0, W, D, zf, z1_esq=zt, z1_esq_b=zf,
             ab_esq=[('janela', 1.0, 1.7, 1.0, 2.1, 0.3), ('janela', 3.2, 3.9, 1.0, 2.1, 0.3)],
             ab_dir=[('porta', 2.2, 3.2, 0.0, 2.15, 0.35), ('janela', 4.1, 4.8, 1.0, 2.1, 0.3)], fuligem=0.6)
    c.parede((0, 0), (0, D), 0, zt, 'tijolo', semente=9)
    c.uma_agua(0, 0, W, D, zt, zf, 'chapa', desce='x', beiral=0.35, semente=4, oxid=0.45)
    chamine(c, 0.5, 1.0, 3.5, 5.0, semente=12)
    return c


def casa_pratico():
    """bv_casa_pratico: 5 × 5 m, 5 m. Tijolo, telhado de lousa de duas águas (empena à esquerda),
    uma bacia de cobre pendurada na mão-francesa de ferro: a placa do prático."""
    c = Cena()
    W = D = 5.0
    zf = 3.0
    _paredes(c, 0, 0, W, D, zf,
             ab_esq=[('porta', 1.9, 2.9, 0.0, 2.1, 0.35), ('janela', 3.6, 4.3, 1.0, 2.0, 0.3)],
             ab_dir=[('janela', 1.0, 1.7, 1.0, 2.0, 0.3), ('janela', 3.3, 4.0, 1.0, 2.0, 0.3)], fuligem=0.4, semente=20)
    c.empena((0, D), (W, D), zf, 5.0, 'tijolo', semente=25, ab=[('janela', 2.25, 2.75, 3.4, 4.1, 0.25)])
    c.empena((0, 0), (W, 0), zf, 5.0, 'tijolo', semente=26)
    c.duas_aguas(0, 0, W, D, zf, 5.0, 'lousa', eixo='y', beiral=0.3, semente=21)
    chamine(c, 3.6, 2.2, 3.6, 5.6 - 0.6, semente=27)
    # mão-francesa de ferro e a bacia de cobre
    c.caixa(1.0, D, 1.08, D + 0.75, 2.55, 2.63, 'ferro')
    c.cilindro(1.04, D + 0.62, 1.95, 2.25, 0.16, 0.3, 'cobre', n=16, tampa='cobre', semente=3)
    return c


def entreposto():
    """bv_entreposto: 7 × 6 m, 5,5 m. Armazém de tijolo, telhado de chapa de duas águas baixo,
    portão largo de tábua à esquerda, o pano azul dos Cantões, sacos de sal na porta."""
    c = Cena()
    W, D = 7.0, 6.0
    zf = 3.9
    _paredes(c, 0, 0, W, D, zf,
             ab_esq=[('portao', 2.0, 4.6, 0.0, 2.8, 0.45), ('janela', 5.4, 6.1, 1.6, 2.6, 0.3)],
             ab_dir=[('janela', 1.2, 1.9, 1.6, 2.6, 0.3), ('janela', 3.9, 4.6, 1.6, 2.6, 0.3)], fuligem=0.3, semente=40)
    c.empena((W, D), (W, 0), zf, 5.5, 'tijolo', semente=41)
    c.empena((0, D), (0, 0), zf, 5.5, 'tijolo', semente=42)
    c.duas_aguas(0, 0, W, D, zf, 5.5, 'chapa', eixo='x', beiral=0.35, semente=43, oxid=0.3)
    # pano dos Cantões pendurado de uma barra, ao lado do portão
    c.caixa(0.7, D, 0.76, D + 0.5, 3.45, 3.52, 'ferro')
    c.caixa(1.35, D, 1.41, D + 0.5, 3.45, 3.52, 'ferro')
    c.parede((0.6, D + 0.45), (1.5, D + 0.45), 1.6, 3.45, 'tecido_cantoes')
    # sacos de sal
    for i, (x, y, z) in enumerate(((4.9, 6.25, 0), (5.45, 6.3, 0), (5.15, 6.25, 0.38), (1.7, 6.3, 0))):
        c.caixa(x, y, x + 0.5, y + 0.42, z, z + 0.38, 'saco', topo='saco')
    return c


def cadinho():
    """bv_cadinho: 8 × 6 m, 7,5 m. Hospedaria de dois pisos: tijolo embaixo e em cima, sacada de tábua
    na frente esquerda sobre mãos-francesas de trilho, telhado de lousa, duas chaminés, o cadinho de cobre."""
    c = Cena()
    W, D = 8.0, 6.0
    zf = 5.4
    _paredes(c, 0, 0, W, D, zf,
             ab_esq=[('janela', 0.8, 1.5, 0.9, 2.0, 0.3), ('porta', 2.6, 3.7, 0.0, 2.2, 0.4),
                     ('janela', 4.8, 5.5, 0.9, 2.0, 0.3), ('janela', 6.4, 7.1, 0.9, 2.0, 0.3),
                     ('porta', 1.4, 2.3, 2.95, 4.9, 0.3), ('porta', 4.5, 5.4, 2.95, 4.9, 0.3),
                     ('janela', 6.5, 7.1, 3.6, 4.7, 0.3)],
             ab_dir=[('janela', 1.0, 1.7, 0.9, 2.0, 0.3), ('janela', 3.6, 4.3, 0.9, 2.0, 0.3),
                     ('janela', 1.0, 1.7, 3.6, 4.7, 0.3), ('janela', 3.6, 4.3, 3.6, 4.7, 0.3)], fuligem=0.5, semente=60)
    c.empena((W, D), (W, 0), zf, 7.5, 'tijolo', semente=61, ab=[('janela', 2.7, 3.3, 5.8, 6.6, 0.25)])
    c.empena((0, D), (0, 0), zf, 7.5, 'tijolo', semente=62)
    c.duas_aguas(0, 0, W, D, zf, 7.5, 'lousa', eixo='x', beiral=0.3, semente=63)
    chamine(c, 1.2, 1.6, 6.6, 8.1 - 0.6, semente=64)
    chamine(c, 6.3, 3.6, 6.4, 7.9 - 0.6, semente=65)
    # sacada: piso de tábua, mãos-francesas de trilho, guarda-corpo
    y0, y1 = D, D + 0.9
    c.caixa(1.0, y0, 5.8, y1, 2.78, 2.92, 'madeira', topo='madeira')
    for x in (1.15, 3.4, 5.6):
        c.caixa(x, y0, x + 0.09, y0 + 0.75, 2.4, 2.78, 'ferro', oxid=0.5)
    for i in range(13):
        x = 1.0 + i * 0.4
        c.caixa(x, y1 - 0.07, x + 0.07, y1, 2.92, 3.8, 'madeira_escura')
    c.caixa(1.0, y1 - 0.09, 5.87, y1, 3.8, 3.9, 'madeira')
    c.caixa(1.0, y0, 1.07, y1, 3.8, 3.9, 'madeira'); c.caixa(5.8, y0, 5.87, y1, 3.8, 3.9, 'madeira')
    # o cadinho de cobre pendurado (a placa da casa)
    c.caixa(7.3, D, 7.38, D + 0.8, 2.6, 2.68, 'ferro')
    c.cilindro(7.34, D + 0.65, 1.9, 2.4, 0.13, 0.24, 'cobre', n=16, tampa='escuro', semente=8)
    return c


def forno_de_todos():
    """bv_forno_de_todos: 10 × 8 m, 7 m. Galpão aberto: esteios de trilho, telhado de chapa de duas
    águas, meia-parede de tijolo atrás; dentro, o forno de tijolo com cinta de ferro e a boca em brasa
    virada para a rua (esquerda); o fuste curto do forno fura o telhado; carvão e escória no chão."""
    c = Cena()
    W, D = 10.0, 8.0
    zb, za = 4.0, 6.3            # telhado de uma água: baixo atrás (y = 0), alto na frente da rua (y = D)
    z_em = lambda y: zb + (za - zb) * y / D
    # meia-parede de trás (fundo e lado esquerdo-de-trás)
    c.parede((0, 0), (W, 0), 0, 2.2, 'tijolo', semente=80)
    c.parede((0, 0), (0, D), 0, 2.2, 'tijolo', semente=81)
    # esteios de trilho e frechal
    for x in (0.1, 3.4, 6.6, 9.75):
        for y in (0.1, 3.9, 7.75):
            c.caixa(x, y, x + 0.16, y + 0.16, 0, z_em(y + 0.08), 'ferro', oxid=0.5, semente=int(x * 10 + y))
    c.caixa(0.1, 7.75, 9.91, 7.91, za - 0.25, za - 0.02, 'ferro', oxid=0.5)
    b = 0.45; inc = (za - zb) / D
    c.quad((-b, D + b, za + b * inc), (W + b, D + b, za + b * inc), (W + b, -b, zb - b * inc), (-b, -b, zb - b * inc),
           'chapa', t=(1, 0, 0), o=(-b, -b, zb - b * inc), semente=82, oxid=0.45)
    # o forno: corpo de tijolo, cintas de chapa rebitada, boca em brasa na face esquerda
    fx0, fy0, fx1, fy1, fz = 3.2, 2.2, 7.0, 5.6, 2.9
    _paredes(c, fx0, fy0, fx1, fy1, fz, ab_esq=[('brasa', 1.2, 2.6, 0.3, 1.6, 0.45)], fuligem=0.9, semente=85)
    c.caixa(fx0 - 0.05, fy0 - 0.05, fx1 + 0.05, fy1 + 0.05, 1.7, 2.0, 'chapa_rebitada', semente=2)
    c.quad((fx0, fy0, fz), (fx1, fy0, fz), (fx1, fy1, fz), (fx0, fy1, fz), 'tijolo', t=(1, 0, 0), o=(fx0, fy0, fz))
    c.caixa(4.5, 3.3, 5.7, 4.5, fz, 7.0, 'tijolo', topo='escuro', fuligem=1.0, alto=7.0, semente=86)
    c.caixa(4.42, 3.22, 5.78, 4.58, 6.8, 7.0, 'chapa_rebitada', semente=4)
    # carvão e escória ao pé do forno, a bigorna
    c.monte(2.0, 6.4, 1.1, 0.9, 0.8, 'escoria', semente=3)
    c.monte(8.2, 6.6, 0.9, 0.8, 0.55, 'escoria', semente=5)
    c.caixa(7.4, 6.9, 7.9, 7.15, 0, 0.55, 'ferro', topo='ferro', oxid=0.2)
    return c


def forno_morto():
    """bv_forno_morto: 6 × 5 m, ≤ 4 m. Ruína de um forno apagado: paredes de tijolo de topo quebrado,
    boca entupida de escória (nada que sugira descida), monte de escória com mato e uma horta."""
    c = Cena()
    W, D = 6.0, 5.0
    import math
    from iso import h
    # paredes em fatias de 0,25 m com topo irregular
    def ruina(a, b, base, var, semente, ab=()):
        n = int(max(abs(b[0] - a[0]), abs(b[1] - a[1])) / 0.25)
        for i in range(n):
            t0, t1 = i / n, (i + 1) / n
            p0 = (a[0] + (b[0] - a[0]) * t0, a[1] + (b[1] - a[1]) * t0)
            p1 = (a[0] + (b[0] - a[0]) * t1, a[1] + (b[1] - a[1]) * t1)
            # topo quebrado: ruído suave (média de vizinhos) + uma falha ou outra, sem ameia regular
            ruido = sum(h(i + k, semente) for k in (-1, 0, 1)) / 3
            zt = base(t0) - var * 1.6 * ruido - (0.5 if h(i // 3, semente + 9) < 0.18 else 0) - 0.04 * (i % 2)
            c.parede(p0, p1, 0, zt, 'tijolo', semente=semente, ab=list(ab), du=i * 0.25 * (n * 0.25 and
                     (abs(b[0] - a[0]) + abs(b[1] - a[1])) / (n * 0.25)), fuligem=0.8, alto=4.0)
    ruina((0, 0), (W, 0), lambda t: 3.9, 0.5, 1)
    ruina((0, 0), (0, D), lambda t: 3.9 - 0.4 * t, 0.6, 2)
    ruina((0, D), (W, D), lambda t: 3.6 - 2.3 * t, 0.5, 3, ab=[('boca_morta', 1.6, 3.0, 0.0, 1.55, 0.55)])
    ruina((W, D), (W, 0), lambda t: 1.3 + 1.6 * t, 0.6, 4)
    # chão de dentro: escória
    c.quad((0, 0, 0.05), (W, 0, 0.05), (W, D, 0.05), (0, D, 0.05), 'escoria', t=(1, 0, 0), o=(0, 0, 0))
    c.monte(4.4, 3.4, 1.6, 1.4, 1.2, 'escoria', semente=7, jardim=0.0)
    # o monte de escória de fora, virando jardim (horta em cima)
    c.monte(5.2, 6.3, 1.5, 1.1, 1.1, 'escoria', semente=11, jardim=0.75, jardim_z=0.55)
    c.monte(1.0, 6.0, 0.9, 0.7, 0.5, 'escoria', semente=12)
    return c


def velha():
    """bv_velha: 4 × 4 m, 18 m. Base quadrada de tijolo, fuste redondo afunilado, cintas de ferro,
    escada de ferro presa na face da luz, coroa quebrada, fuligem no alto. Sem fumaça, sem luz."""
    c = Cena()
    cx = cy = 2.0
    c.caixa(0.2, 0.2, 3.8, 3.8, 0, 2.4, 'tijolo', topo='tijolo', semente=100, fuligem=0.3, alto=2.4,
            ab=[('emparedado', 1.3, 2.3, 0.0, 1.3, 0.45)])
    c.caixa(0.1, 0.1, 3.9, 3.9, 2.4, 2.7, 'tijolo', topo='tijolo', semente=101)
    c.cilindro(cx, cy, 2.7, 17.5, 1.62, 1.02, 'tijolo', n=28, semente=102, fuligem=1.0, alto=17.6, faixa_fuligem=5.0)
    c.cilindro(cx, cy, 17.1, 18.0, 1.12, 1.1, 'tijolo', n=28, semente=103, tampa='escuro', topo_irregular=0.55, fuligem=1.2, alto=18.0, faixa_fuligem=1.0)
    for z in (4.6, 7.8, 11.0, 14.2):
        k = (z - 2.7) / (17.5 - 2.7)
        r = 1.62 + (1.02 - 1.62) * k + 0.05
        c.cilindro(cx, cy, z, z + 0.22, r, r - 0.01, 'chapa_rebitada', n=28, semente=int(z))
    # escada de ferro na face da luz (lado +y): dois montantes e degraus
    import math
    for z in [3.0 + i * 0.45 for i in range(27)]:
        k = (z - 2.7) / (17.5 - 2.7); r = 1.62 + (1.02 - 1.62) * k + 0.18
        c.caixa(cx - 0.25, cy + r - 0.03, cx + 0.25, cy + r + 0.03, z, z + 0.05, 'ferro', oxid=0.7)
    for dx in (-0.27, 0.22):
        for i in range(14):
            z0 = 2.9 + i * 0.9
            k0 = (z0 - 2.7) / 14.8; k1 = (z0 + 0.9 - 2.7) / 14.8
            r0 = 1.62 - 0.6 * k0 + 0.2; r1 = 1.62 - 0.6 * k1 + 0.2
            c.quad((cx + dx, cy + r0, z0), (cx + dx + 0.06, cy + r0, z0), (cx + dx + 0.06, cy + r1, z0 + 0.9),
                   (cx + dx, cy + r1, z0 + 0.9), 'ferro', oxid=0.7)
    return c


CONSTRUCOES = [
    ('bv_casa_tijolo', casa_tijolo, (5, 6), 5.0),
    ('bv_casa_pratico', casa_pratico, (5, 5), 5.0),
    ('bv_entreposto', entreposto, (7, 6), 5.5),
    ('bv_cadinho', cadinho, (8, 6), 7.5),
    ('bv_forno_de_todos', forno_de_todos, (10, 8), 7.0),
    ('bv_forno_morto', forno_morto, (6, 5), 4.0),
    ('bv_velha', velha, (4, 4), 18.0),
]
