# R0-03: rampas usadas na prancha de Brasa-Velha. Lê a paleta v3 (tools/art/paleta.yaml, sem mudá-la) e
# acrescenta as rampas PROPOSTAS (quem grava no paleta.yaml é o R2-01, se o diretor aprovar).
import re
from pathlib import Path

RAIZ = Path(__file__).resolve().parents[4]


def paleta_v3():
    """{rampa: [hex...]} e o conjunto de todas as cores da v3 (rampas + soltas)."""
    rampas, cores = {}, set()
    for linha in (RAIZ / 'tools/art/paleta.yaml').read_text(encoding='utf-8').splitlines():
        m = re.match(r'\s*([a-z_]+):\s*\[(.*)\]', linha)
        if not m: continue
        hs = re.findall(r'"([0-9A-Fa-f]{6})"', m.group(2))
        cores.update(x.upper() for x in hs)
        if m.group(1) != 'soltas': rampas[m.group(1)] = [x.upper() for x in hs]
    return rampas, cores


# Rampas propostas: (nome, tons do escuro ao claro, porquê). Cor já existente na v3 não conta no teto.
PROPOSTAS = [
    ('tijolo', ['2E1E1A', '4A2624', '663630', '82483A', '9C5E4A'],
     'Tijolo queimado é vermelho-marrom fosco. A ferrugem (laranja) e o tecido_vermelho (saturado) '
     'acendem demais numa parede inteira e se confundem com o ferro enferrujado do telhado ao lado; '
     'a pele tem o matiz mas é clara e rosada. A parede é o material de maior área da cidade.'),
    ('lousa', ['1E1A22', '2E2834', '413A4A', '575066', '736C80'],
     'Lousa arroxeada (a ardósia de fundição). A `ardosia` da v3 é idêntica à `ferro` (os mesmos '
     '4 tons cinza-azulados): telhado de lousa e telhado de chapa ficariam da mesma cor e só o '
     'desenho os separaria. O roxo frio também é o que mais afasta o telhado do colmo dourado de Pedra-Mansa.'),
    ('escoria', ['14101A', '24261F', '34372C', '3B4048', '565C66'],
     'Escória é preto vítreo com reflexo esverdeado. Só com `ardosia`/`ferro` o chão de escória fica '
     'igual ao telhado de chapa e à lousa; dois tons escuros oliva separam o chão (a rua toda) do que está em cima.'),
    ('chapa', ['1E1A22', '3B4048', '565C66', '7A808A', '9A9E9E'],
     'Chapa ondulada precisa de um brilho na crista de cada onda acima do 7A808A, senão a ondulação some '
     'na sombra; o cinza claro quente da v3 (A39A8A) é pedra, não metal. Um tom só.'),
]

# Rampas da v3 que a cidade usa como estão (nenhuma cor nova).
REUSO = [
    ('tijolo_queimado', ['1E1A22', '2E1E1A', '4A2E24', '5C3A2C'], 'tijolo recozido (preto-arroxeado) e fuligem: tons de `pele_escura`'),
    ('ferrugem', None, 'ferro enferrujado, remendo de chapa, cinta da Velha'),
    ('ferro', None, 'trilho, esteio, ferragem, escada da Velha'),
    ('cobre', ['2E1E1A', '5C3A2C', '7A4E3A', 'A06C50', 'C08A68', 'D8A884'], 'cobre: os tons de `pele_media` + `pele_clara` (é o matiz do cobre polido)'),
    ('azinhavre', ['2E4448', '4A6466', '6E8684'], 'azinhavre do cobre: tons de `agua`'),
    ('fogo', None, 'boca do forno de todos (brilho)'),
    ('madeira', None, 'portas, sacada, tábua'),
    ('pedra', None, 'argamassa, soleira'),
    ('tecido_azul', None, 'a marca dos Cantões no entreposto'),
    ('grama', None, 'o jardim em cima da escória'),
]


def todas():
    v3, cores = paleta_v3()
    r = dict(v3)
    for nome, tons, _ in PROPOSTAS: r[nome] = tons
    for nome, tons, _ in REUSO:
        if tons: r[nome] = tons
    return r


def cores_novas():
    """Lista ordenada das cores das propostas que não existem na v3 (é o que conta no teto de 14)."""
    _, cores = paleta_v3()
    novas = []
    for _, tons, _ in PROPOSTAS:
        for t in tons:
            if t not in cores and t not in novas: novas.append(t)
    return novas


if __name__ == '__main__':
    novas = cores_novas()
    print(f'cores novas: {len(novas)} (teto 14)')
    for nome, tons, _ in PROPOSTAS:
        print(f'  {nome:10s}', ' '.join(t + ('*' if t in novas else ' ') for t in tons))
    _, cores = paleta_v3()
    for nome, tons, _ in REUSO:
        if tons: assert all(t in cores for t in tons), nome
    print('reuso: todas as cores existem na v3')
