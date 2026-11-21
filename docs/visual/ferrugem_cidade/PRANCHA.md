# R0-03 — Prancha de estilo de Brasa-Velha

Abra primeiro **`prancha.png`** (tudo numa folha). Os blocos também saem soltos: `silhuetas.png` (escala 2),
`materiais.png` (escala 3), `rampas.png`, `gente.png` (escala 4), `referencias/`.

Tudo sai de script, nada foi pintado à mão:

| Script (`scripts/`) | Faz |
|---|---|
| `referencias.sh` | as 4 referências da Dreamina (Seedream 5.5, 1,5K, `--credit-ceiling 35` em cada) |
| `fichas/turno.yaml` + `render_turno.py` | a pessoa de turno pelo **pipeline do jogo** (Blender + pixelizador), numa raiz falsa em `build/r0-03/raiz`: a ficha não entra no jogo nem no manifesto |
| `iso.py` | rasterizador isométrico da prancha: a projeção do jogo (64×32 por metro, 28 px por metro de altura), luz do alto à esquerda, tom por faixa de rampa, contorno seletivo (tom 0 da rampa em cima e à esquerda, quase preto na base e à direita), sombra no chão |
| `materiais.py` | os materiais (tijolo, chapa, lousa, escória, ferro, cobre…) como função de posição → rampa e valor |
| `predios.py` | blockout das 6 construções e da Velha, nas pegadas e alturas da tabela do `R2.md` |
| `rampas.py` | lê a paleta v3 sem mudá-la, define as rampas propostas e conta as cores novas |
| `prancha_brasa.py` | monta os PNGs |
| `medidas.py` | as medidas do `prancha_geral.py` (contorno, saturação) e a conferência de paleta |

Para refazer: `python docs/visual/ferrugem_cidade/scripts/render_turno.py` e depois
`python docs/visual/ferrugem_cidade/scripts/prancha_brasa.py`.

**Por que o blockout das construções não saiu do Blender:** o construtor de prédio (`predio.py`, tipo
`predio`) é o contrato do R2-02; escrevê-lo aqui seria fazer o cartão dele. O rasterizador da prancha usa
a mesma câmera e as mesmas medidas, então pegada, altura e silhueta valem para o R2; o acabamento
(textura do Blender, voto por material, limpeza) é o que o pipeline vai acrescentar. A pessoa de turno, ao
contrário, saiu do pipeline de verdade, porque o kit humano já existe.

---

## 1. Silhuetas na escala do jogo

Linha 1: casa pequena de Pedra-Mansa (sprite aprovado), aprendiz, pessoa de turno, `bv_casa_tijolo`,
`bv_casa_pratico`, `bv_entreposto`, `bv_cadinho`. Linha 2: `bv_forno_de_todos`, `bv_forno_morto`,
`bv_velha` e as duas pessoas de novo. Embaixo, as mesmas linhas **só em silhueta chapada**.
Base comum: pés das pessoas e canto da frente da pegada das construções.

| ID | Pegada | Altura | O que a silhueta diz |
|---|---|---|---|
| `bv_casa_tijolo` (a) | 5 × 6 | 5 m | caixa de tijolo, telhado de chapa de **uma água** descendo para a frente, chaminé curta atrás |
| `bv_casa_pratico` | 5 × 5 | 5 m | lousa de duas águas com empena de tijolo à esquerda; bacia de cobre na mão-francesa (a placa do prático) |
| `bv_entreposto` | 7 × 6 | 5,5 m | armazém baixo de chapa, portão largo de tábua, pano azul dos Cantões, sacos de sal |
| `bv_cadinho` | 8 × 6 | 7,5 m | dois pisos, lousa, sacada de tábua sobre mãos-francesas de trilho, duas chaminés, cadinho de cobre pendurado |
| `bv_forno_de_todos` | 10 × 8 | 7 m | galpão **aberto** em esteios de trilho, telhado de uma água alto do lado da rua; o forno com cinta rebitada e a boca em brasa à vista; o fuste do forno fura o telhado |
| `bv_forno_morto` | 6 × 5 | 4 m | ruína sem telhado, topo quebrado, boca entupida de escória (sem fundo, nada que desça), monte de escória com horta |
| `bv_velha` | 4 × 4 | 18 m | base quadrada, fuste redondo afunilado, 4 cintas de ferro, escada de ferro na face da luz, coroa quebrada, fuligem no alto; sem fumaça e sem luz |

Tamanho do quadro (px de arte, com a sombra): casa_tijolo 504×353, prático 456×294, entreposto 587×357,
cadinho 657×427, forno de todos 764×453, forno morto 517×334, Velha 728×605 (a Velha tem ~530 px de
altura de arte; a sombra comprida é o que alarga o quadro).

## 2. Materiais

À esquerda, recortes de 64×64 px de `docs/capturas/v8/vila_dia.png` (zoom 1 = densidade do jogo): colmo,
enxaimel com reboco, madeira (o telhadinho do poço), lajota. À direita, as amostras de Brasa-Velha na mesma
densidade (64 px = 1 m de parede): tijolo queimado (com tijolo recozido e fuligem), ferro enferrujado
rebitado, chapa ondulada (placas, sobreposição, escorrido de ferrugem descendo da placa de cima), lousa
(fiadas desencontradas, uma peça velha azulada aqui e ali), escória (torrão de 2–3 px, brilho vítreo, mato)
e cobre batido com azinhavre. Embaixo de cada uma, as rampas que ela usa; na última linha, o material
num objeto pequeno (luz e sombra).

## 3. Rampas propostas (não gravadas: quem grava é o R2-01)

**11 cores novas, teto 14** (3 de folga para o R2). Antes de cada uma tentei as rampas da v3; a tabela de
reuso vem depois.

| Rampa | Tons (escuro → claro; **negrito** = cor nova) | Por quê |
|---|---|---|
| `tijolo` | 2E1E1A, **4A2624**, **663630**, **82483A**, **9C5E4A** | Tijolo queimado é vermelho-marrom fosco. A `ferrugem` (laranja) e o `tecido_vermelho` (saturado) acendem demais numa parede inteira e se confundem com o ferro enferrujado do telhado ao lado; a pele tem o matiz, mas é clara e rosada. É o material de maior área da cidade: merece rampa própria. |
| `lousa` | 1E1A22, **2E2834**, **413A4A**, **575066**, **736C80** | Lousa arroxeada. A `ardosia` da v3 é idêntica à `ferro` (os mesmos tons cinza-azulados): telhado de lousa e de chapa ficariam da mesma cor e só o desenho os separaria. O roxo frio é também o que mais afasta o telhado do colmo dourado de Pedra-Mansa. |
| `escoria` | 14101A, **24261F**, **34372C**, 3B4048, 565C66 | Escória é preto vítreo com reflexo esverdeado. Só com `ardosia`/`ferro`, o chão de escória (a rua inteira, `tile.escoria`) fica igual à chapa e à lousa; dois escuros oliva separam o chão do que está em cima. |
| `chapa` | 1E1A22, 3B4048, 565C66, 7A808A, **9A9E9E** | A chapa ondulada precisa de um brilho na crista de cada onda acima de 7A808A, senão a ondulação some; o claro quente da v3 (A39A8A) é pedra, não metal. Um tom só. |

Nenhuma cor nova é mais saturada que `C47A48` (a mais saturada das novas, 82483A, tem S ≈ 0,55; a
ferrugem viva, 0,63).

**Reaproveitadas da v3, sem cor nova:** `tijolo_queimado` (tijolo recozido e fuligem: 1E1A22, 2E1E1A,
4A2E24, 5C3A2C, tons de `pele_escura`); `ferrugem` (ferro enferrujado, remendo, cinta da Velha); `ferro`
(trilho, esteio, escada); `cobre` (2E1E1A, 5C3A2C, 7A4E3A, A06C50, C08A68, D8A884: os tons de pele, que
são o matiz do cobre); `azinhavre` (2E4448, 4A6466, 6E8684, da `agua`); `fogo` (a boca do forno);
`madeira`, `madeira_escura`, `madeira_clara` (portas, sacada); `pedra` (peitoril); `tecido_azul` e `linho`
(o pano dos Cantões, os sacos de sal); `grama` (o jardim na escória); `vidro` (janela).
`rampas.py` confere que todas essas cores existem na v3.

## 4. A pessoa de turno

Saiu do kit humano pelo pipeline do jogo (`fichas/turno.yaml`): avental de couro longo, bandana de
`tecido_vermelho`, lenço de linho no pescoço, luva de cano (`manga_baixo` em `terra_seca`), camisa de lã
crua, calça cinza, bota escura, cabelo preto curto. Ao lado: o aprendiz e o Doran (ferreiro de Pedra-Mansa).
A referência da Dreamina (`referencias/gente.jpg`) deu quase a mesma roupa, e a bandana vermelho-ferrugem
com camisa cinza é o que mais a diferencia do avental de couro que o Doran e o aprendiz já usam.
O aprendiz continua o mais claro do quadro de gente.

## 5. Referências da Dreamina (só referência, nunca sprite)

| Arquivo | Pedido | Créditos |
|---|---|---|
| `referencias/cidade_iso.jpg` | a cidade vista do alto: fundição morta, um forno aceso, a chaminé, escória com jardim, paliçada de trilho | 30 |
| `referencias/rua.jpg` | uma esquina: hospedaria de dois pisos, entreposto com o pano azul, casa de chapa remendada, horta na escória | 30 |
| `referencias/materiais.jpg` | as 6 amostras de material | 30 |
| `referencias/gente.jpg` | trabalhador de forno, frente, lado e costas | 30 |
| **Total** | 4 imagens (teto 35 cada, teto do cartão 150) | **120** (estimado pela tabela: 30 por imagem; a CLI não devolve o débito; saldo depois da rodada: 6800) |

O que pegar delas: a Velha sozinha acima de tudo e a ruína de tijolo em arcos (`cidade_iso`); o telhado
de chapa remendado com placas de ferrugem inteira (`rua`, casa da direita); o tijolo com tijolos recozidos
quase pretos (`materiais`). O que **não** pegar: a hospedaria da `rua` puxou enxaimel e meia-madeira, que é
justamente Pedra-Mansa; e as torres com telhadinho de madeira da `cidade_iso`.

## 6. Números (`prancha_geral.py` e `medidas.py`)

`python tools/revisao/prancha_geral.py` (arte aprovada, para comparar):

```
gente                  contorno 0.155  saturação 0.387
criaturas e objetos    contorno 0.117  saturação 0.371
móveis                 contorno 0.084  saturação 0.399
natureza               contorno 0.072  saturação 0.357
construções            contorno 0.015  saturação 0.408
ícones                 contorno 0.209  saturação 0.361
```

`python docs/visual/ferrugem_cidade/scripts/medidas.py`:

```
    bv_casa_tijolo         contorno 0.012  saturação 0.323  cores  22  fora da paleta 0
    bv_casa_pratico        contorno 0.015  saturação 0.356  cores  30  fora da paleta 0
    bv_entreposto          contorno 0.011  saturação 0.324  cores  29  fora da paleta 0
    bv_cadinho             contorno 0.010  saturação 0.359  cores  29  fora da paleta 0
    bv_forno_de_todos      contorno 0.023  saturação 0.341  cores  24  fora da paleta 0
    bv_forno_morto         contorno 0.021  saturação 0.398  cores  18  fora da paleta 0
    bv_velha               contorno 0.018  saturação 0.513  cores  17  fora da paleta 0
construções Brasa-Velha  contorno 0.016  saturação 0.373
pessoa de turno (dir. 1) contorno 0.135  saturação 0.393
cores fora da paleta v3 + propostas: 0
```

Contorno igual ao das construções aprovadas (0,016 × 0,015). Saturação média abaixo das de Pedra-Mansa
(0,373 × 0,408, o colmo é mais saturado que a chapa), com uma exceção: **a Velha, 0,513**, toda de
tijolo. Ver o item "fraco" abaixo.

## 7. A pergunta: lado a lado com Pedra-Mansa, alguém reconhece que é outro lugar só pela silhueta e pelo material?

**Pelo material, sim, sem dúvida.** Não há nenhum par de material em comum com a vila: o colmo dourado
vira chapa cinza com ferrugem e lousa roxa; o enxaimel com reboco claro vira tijolo vermelho-escuro; a
lajota bege vira escória preta-esverdeada. A temperatura também muda: Pedra-Mansa é ocre e quente;
Brasa-Velha é vermelho-escuro embaixo e frio em cima (cinza e roxo), com o único quente vivo na boca
do forno. Uma captura em tons de cinza ainda separaria os dois: a vila tem telhado claro sobre parede
clara; a cidade tem telhado médio sobre parede escura.

**Pela silhueta, em parte.** Três silhuetas não existem em Pedra-Mansa e se leem sozinhas, em chapado:
a **Velha** (vertical, quase 4× a altura da casa da vila e 2,4× a do Cadinho), o **forno de todos** (telhado sobre pernas, vão aberto
embaixo) e o **forno morto** (caixa sem telhado, topo serrilhado). As **casas** em chapado, porém, ainda
são "caixa com telhado" como as da vila; o que as separa é o beiral reto e fino da chapa contra o beiral
grosso e arredondado do colmo, e a chaminé de tijolo contra a de pedra. Isso se lê de perto, não de longe.
Na cidade inteira (muitas casas juntas, a Velha sempre no quadro, os montes de escória e a paliçada de
trilho), acho que passa; numa casa sozinha, não.

## 8. O que está mais fraco

1. **As casas, em silhueta.** A uma água da `bv_casa_tijolo` vista deste ângulo vira quase um losango e
   não se distingue de duas águas. Proposta para o R2-02: puxar a uma água para mais íngreme (o alto a
   5,5 m, o baixo a 3 m) e dar a cada casa um **acréscimo** fora da caixa (puxado de chapa, escada de ferro
   externa, chaminé alta encostada na empena) — é isso que a cidade crescida dentro da fundição teria.
2. **A Velha está saturada demais** (0,513): 18 m de tijolo vermelho puxam o olho mais que a brasa do forno
   de todos, que é quem deveria. Para o R2-03: a fuligem descendo mais (metade de cima quase em
   `tijolo_queimado`) e o tijolo do fuste nos tons 1–3 da rampa, não no 4.
3. **O blockout é limpo demais ao lado do sprite aprovado.** A casa de Pedra-Mansa tem a textura do
   Blender e o voto do pixelizador (borda irregular, colmo com volume); o meu blockout é geométrico e o
   ruído é por célula, o que dá um ar de "procedural". Vale para silhueta e cor; o acabamento é do R2.
4. **A chapa ondulada está clara e regular demais** (parece chapa nova com remendo). Na referência ela é
   mais escura e o escorrido é mais fino; no pipeline, a textura da Dreamina (R2-01) deve resolver.
5. **O cobre lê como pele.** Usei os tons de pele para não gastar cor; num objeto pequeno (a bacia, o
   cadinho) passa, mas uma área grande de cobre parece carne. Se o R2 quiser cobre em área grande
   (telhado de cobre, caldeira), precisa de 2 tons próprios mais alaranjados e escuros; cabe na folga de 3.
6. **A luva da pessoa de turno é só de cano** (`manga_baixo`): o kit humano não tem luva que cubra a mão.
   Para o R2-04/R2-05: uma peça `luva` no `kit_humano/roupa.py`.
7. A boca do forno de todos é pequena de longe (a brasa tem ~40×40 px de arte). À noite, com a luz e o
   brilho do jogo, deve ler; de dia, é pouco.

## Veredito do orquestrador (2026-11-21, por delegação do diretor — D-151)

**Aprovada com condições.** Material e paleta separam Brasa-Velha de Pedra-Mansa sem dúvida: tijolo, lousa arroxeada e chapa contra colmo, enxaimel e reboco. As 4 rampas (11 cores novas) ficam como propostas. A Velha, o forno de todos e o forno morto já se leem só pela silhueta.

O que o R2 tem de corrigir (vale como contrato dos cartões R2-02, R2-02b e R2-03):
1. **As casas não podem ser caixa com telhado.** A cidade cresceu **dentro da casca da fundição**: cada casa encosta ou se apoia num pedaço de parede velha da fundição (arco de tijolo, empena alta quebrada, contraforte), e tem pelo menos um acréscimo fora da caixa (puxado de chapa de uma água, escada externa, alpendre de chapa). Telhado de chapa **de uma água**, mais inclinado, com o caimento visível deste ângulo. Ver `referencias/cidade_iso.jpg` (só clima e silhueta).
2. **A chapa é sobretudo enferrujada**, não cinza clara: a proporção na cidade fica perto de 2/3 ferrugem e 1/3 chapa crua, em placas remendadas. A crista clara (`9A9E9E`) só na beirada das ondas.
3. **A Velha desce de saturação** (meta ≤ 0,42): fuligem escorrendo do topo, tons baixos do tijolo e uma ou duas cintas de ferro. Não pode roubar o olho da brasa do forno de todos.
4. **Cobre** fica nos tons de pele em objeto pequeno; se precisar em área grande, entram 2 cores próprias (cabem no teto).
5. **Luva** que cobre a mão: peça nova em `kit_humano/roupa.py` (cartão R2-05).
6. Chão da rua: escória escura com trilho velho e paliçada de trilho visíveis na fatia (R2-04/R2-06).
