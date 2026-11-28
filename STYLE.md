# STYLE — guia visual do ETRAVA (v3)

Vale para toda arte do jogo. Direção: **pixel art dark fantasy** — o capricho e a leitura de um bom jogo 16-bit, com a luz e a sujeira dos isométricos clássicos (D-033). A v3 (Fase V, marco V1) troca a arte feita por código pela arte feita no **Blender + pixelizador** e dobra a densidade de pixels (D-086).

**Regra de ouro: nada pode ter cara de "feito por IA" nem de "3D reduzido".** Quem decide cada pixel é o pixelizador do projeto: cor só da paleta, sombreado em faixas de rampa, contorno seletivo, limpeza de pixel solto. O Blender entrega matéria-prima (qual material está em cada ponto, quanta luz, quanta oclusão, quanta textura); a IA entrega referência e textura, nunca sprite.

**Estado da arte hoje (V8):** tudo o que se vê no mundo e na interface sai do pipeline novo (`assets/arte/`, `assets/ui/`); a arte provisória do MVP e o gerador dela foram apagados (D-141). Retratos e ilustrações continuam os do M7 (Dreamina, convertidos para a paleta).

---

## 1. Regras gerais

1. **Leitura a distância.** Silhueta clara vale mais que detalhe. Gente adulta tem **~48 px** de altura; a cabeça é maior que a real (`cabeca: 1.2–1.25`, ~10 px) e sobe o queixo para a câmera (`rosto`, ~16°), para o rosto ler (D-101).
2. **Luz conta a história.** Âmbar de lamparina contra noite fria; dia suave e poeirento.
3. **Pixel limpo.** Sem degradê suave, sem borrão: cada pixel é uma cor da paleta, opaco ou transparente. A única exceção é a sombra projetada no chão (preto translúcido, uma cor só).
4. **Saturação controlada.** Tudo terroso e dessaturado; o único brilho é o fogo. Nenhuma cor mais saturada que a ferrugem mais viva (`#C47A48`).
5. **Escuridão é lugar, não regra.** Ruína e noite são escuras; vilarejo ao meio-dia é quente e vivo.
6. **A luz vem do alto, à esquerda.** A face sudoeste (à esquerda na tela) é clara, a sudeste (à direita) fica na sombra, e a sombra projetada cai para a direita.
7. **Contorno seletivo.** Por fora da silhueta, 1 px no tom mais escuro da rampa do próprio material; na base e no lado da sombra, quase preto. Linha interna só onde a profundidade salta (braço na frente do tronco). Folhagem, colmo e reboco não têm linha interna; chão e decoração miúda não têm contorno.
8. **O jogador se lê sobre o chão em qualquer hora** (VT-03, `gradlew vt03`): ele é o mais claro do quadro de gente — camisa de linho, valores altos no pixelizador.

## 2. Paleta v3 e rampas

Definida em **`tools/art/paleta.yaml`**: a paleta do M8 inteira (53 cores, `PixelArt.PALETTE`) mais rampas novas, ~70 cores ao todo. Uma **rampa** é a lista de tons de um material, do mais escuro ao mais claro; o tom mais escuro fica para contorno, dobras e linhas, e os outros recebem a luz em faixas iguais.

| Grupo | Rampas |
|---|---|
| Neutros e metal | `quase_preto` `pedra` `pedra_clara` `ardosia` `ferro` `latao` |
| Terra, palha, madeira | `terra` `terra_seca` `colmo` `palha` `madeira` `madeira_clara` `madeira_escura` `couro` |
| Reboco e tecido claro | `reboco` `linho` `la_crua` |
| Tecidos de cor | `tecido_marrom` `tecido_oliva` `tecido_azul` `tecido_vermelho` `tecido_cinza` `ferrugem` |
| Pele (7 tons, 5 por rampa) | `pele_clara` `pele_media` `pele_escura` |
| Cabelos | `cabelo_preto` `cabelo_castanho` `cabelo_ruivo` `cabelo_grisalho` `cabelo_loiro` |
| Vegetação | `folha_carvalho` `folha_betula` `folha_conifera` `grama` `grama_seca` `casca_carvalho` `casca_betula` |
| Flores (dessaturadas) | `flor_violeta` `flor_amarela` `flor_azul` `flor_rosa` `flor_branca` |
| Água, vidro, fogo, noite | `agua` `vidro` `fogo` `noite` |
| Decalques | `olho` |

`gradlew validateContent` confere cada pixel da arte nova contra a paleta (VT-04) e aponta arquivo e posição. Um material pode usar só um trecho da rampa (`tons: [0, 3]`), por exemplo para um gorro de lã não acender como ferrugem viva.

## 3. Medidas (densidade dobrada, D-086)

Um pixel de arte vale **2×2 pixels de mundo** (`IsoProjection.ART_SCALE = 2`). As medidas de mundo não mudaram: mapas, colisões, portas e luzes ficam onde estavam. O zoom é inteiro (cada pixel de arte vira 1, 2, 3 ou 4 pixels da tela); a escala 1 da v3 mostra a mesma área que a escala 2 do M8. A arte antiga ainda em uso entra no manifesto sem `scale` (vale 4) e aparece ampliada 2×.

| Tipo | Medida em px de arte | Observações |
|---|---|---|
| Tile de chão | losango 64×32 | o chão novo é uma textura de 512×256 que se repete alinhada ao mundo; cada tile a mostra por uma máscara com sangria de borda irregular (§5.3) |
| 1 m de altura | 28 | a câmera do Blender corrige a altura real (39 px) para 28 |
| 1 m na horizontal da tela | 45,25 | diagonal do tile |
| Gente adulta | ~48 px de altura | quadro recortado à menor caixa comum (~52×62); âncora nos pés |
| Folha de personagem | linhas = 8 direções, colunas = animações em sequência | direção 0 = leste do mundo, crescendo para o sul; sem espelhar |
| Árvore | ~170–210 px de altura | duas alturas por espécie; laço de vento de 8 quadros; sombra projetada no próprio sprite |
| Construção | casa de 7×5 m ≈ 480×315 com a sombra | duas faces visíveis, telhado inteiro; janelas na imagem `_brilho` |
| Retrato de NPC | 96×128 | inalterado |
| Ícone de item | 20×20 (M8) | refeito no V6 |

## 4. Como a arte é feita (pipeline)

```
tools/blender/<pasta>/<id>.yaml      o que existe (medidas, roupa, cores = rampas)
tools/blender/**.py                  como se constrói, anima e fotografa
gradlew renderArt [-Pso=id] [-Pforce]  Blender 5.3 em segundo plano, em paralelo, com cache por hash
gradlew pixelize                     só o pixelizador, sobre build/render (itera no visual sem render)
gradlew sheets                       folhas de contato e GIFs em build/revisao
gradlew captures -Proteiro=v1        o jogo fotografado (tools/capturas/v1.yaml)
```

- **Câmera:** ortográfica, elevação 30°, azimute 45°, correção vertical 28/39,19; a origem do objeto cai no canto do pixel da âncora. Superamostragem 4×. Luz: um sol do alto à esquerda, oclusão ambiente, nada mais. Teste do cubo: `gradlew blenderTeste` (um cubo de 1 m cai exatamente num losango, 64×60 px).
- **Passes** (PNG de 16 bits): índice do material, profundidade, emissivo; luz direta com sombra, oclusão, detalhe (luminância da textura).
- **Pixelizador** (`tools/.../art/pixel/Pixelizador.java`): voto por material (nunca média de cor) → valor = ambiente + difusa × luz, vezes a oclusão, mais k × detalhe → tom da rampa em faixas (pontilhado ordenado só em material marcado, nunca em gente) → linhas internas → limpeza → contorno → decalques (olhos, óculos) → brilho. Determinístico: mesmo passe, mesmos bytes (VT-16).
- **Saída:** `assets/arte/<tipo>/<id>.png` + `.json` (quadros, âncora, animações, pontos por quadro: mãos, cabeça, olhos, fumaça) e a entrada em `assets/manifest/arte.yaml` (gerado; tem prioridade sobre `provisorio.yaml`, mesmo ID).

### 4.1 Regras de modelagem
- **Gente** (`kit_humano/corpo.py`): esqueleto padrão de vazios com nomes fixos; corpo de peças rígidas arredondadas; proporção estilizada (pernas um pouco curtas, cabeça um pouco grande, membros grossos — a correção vertical achata, e membro fino some no voto). Roupa por peça (`camisa` com `barra` e `manga`, `calca`, `botas`, `cabelo`, `gorro`, `barba`, `avental`, `cinto`, `bolsa`…), cada uma com sua rampa. Detalhe menor que 2,5 cm não sobrevive: vira decalque.
  - **D-101 — corpo:**
    - tronco por seções (cintura, peito, ombros caídos) e deltoide redondo;
    - cabeça com queixo e orelhas pequenas;
    - cabelo em calota com **linha do cabelo** (alta na testa, na orelha dos lados, baixa na nuca); nunca capacete;
    - bota em cor diferente da calça.
  - **D-101 — animação:**
    - andar com contrarrotação (quadril para um lado, ombros para o outro), peso passando de um pé ao outro, cotovelo que dobra e balanço curto e mais para trás (na isométrica, o braço à frente "deita" nas direções de costas);
    - correr com braço a 90° colado ao corpo;
    - parado com respiração, troca de peso e cabeça que olha em volta.
  - **D-102, rig do diretor:**
    - camisa, calça, botas, alça e avental são uma pele contínua deformada por esqueleto (`kit_humano/pele.py`), sem "contas" no joelho;
    - coluna em dois segmentos (`tronco` + `peito`);
    - tronco sempre inclinado **para a frente** (Y positivo nas juntas que apontam para cima);
    - a corrida é a do diretor (`anim/correr_diretor.py`);
    - camisa longa (túnica) ajuda o jogador a ler sobre chão marrom.
  - **Retoque à mão:** na camada `retoque` de `tools/art/acabamento/personagens/<id>.pxo`, que tem uma tag por animação e direção (`andar_d3`) para tocar no Pixelorama.
- **Animação** (`anim/ciclos.py`): `parado` (respira, 1 px), `andar` e `correr` com o pé de apoio plantado por IK de dois ossos. O cliente avança o quadro pela **distância andada** (`stride` no manifesto), não pelo relógio: o pé não desliza em velocidade nenhuma.
- **Árvores** (`natureza/arvore.py` + pintor de folhagem, D-100):
  - **Forma (Blender):** galhos por colonização do espaço, tronco sinuoso com colo e raízes, e copa aberta com vãos onde o galho aparece. A copa se ilumina como um volume só (normal da copa) e os tufos são detalhe.
  - **Folha (acabamento):** cachos carimbados com os pincéis de `tools/art/pinceis/folhas.pxo`. Cada cacho tem um tom só, com luz no alto à esquerda e sombra embaixo; a silhueta é recortada em folhas e há um vão escuro sob o tufo da frente.
    - Proibido: ruído por pixel (dá cara de render) e esfera lisa (dá cara de "bolinhas"), as duas coisas reprovadas no portão V1.
  - **Cor:** rampa com sombra fria e luz quente. No carvalho, alguns tufos pardos.
  - **Caráter por variante:** idade, inclinação, forquilha, densidade, seca, frutos.
  - **Vento:** a copa balança junta, 1–2 px, e o desenho anda com o tufo.
  - **Retoque à mão:** só na camada `retoque` do `.pxo` em `tools/art/acabamento/` (abrir no Pixelorama).
- **Casas** (`construcoes/casa.py`): medidas da pegada do mapa (VT-07); base de pedra baixa, enxaimel com montantes, frechais e mãos-francesas, reboco pontilhado; colmo grosso com fiadas (degraus que fazem linha de sombra), beiral arredondado e cumeeira amarrada; vidro emissivo vai para o `_brilho`.
- **Textura:** entra como variação de valor, nunca como cor. A escala tem de deixar o desenho da textura com 2–4 px de arte; mais fina que isso some na média dos subpixels.

### 4.2 Chão e decoração
- **Chão:** textura de mundo repetível, desenhada por uma máscara de losango com sangria irregular (GroundMasks); o terreno de prioridade maior cobre o vizinho, com um anel escuro de 1 px na divisa. Prioridades: plantio 8 > tábuas 6 > lajota 4 > grama 3 > terra 2 > pedra 1.
- **Decoração** (`assets/config/decoracao.yaml`): tufos (com vento), flores e pedrinhas por terreno, em manchas, longe dos objetos do mapa; determinística por área e tile; não bloqueia nem entra no save.

## 5. Arte por IA (Dreamina)

A IA faz **referência** e **textura** (D-087); o pixelizador faz o resto.

| Uso | Onde fica | Vai para o jogo? |
|---|---|---|
| Prancha frente/lado/costas de personagem | `arte-bruta/referencias/` | não: guia a modelagem |
| Referência de espécie e de arquitetura | `arte-bruta/referencias/` | não |
| Textura de material (casca, folha, colmo, reboco, pedra, grama, terra, lajota, linho, couro) | `arte-bruta/texturas/` → `gradlew importTextures` → `tools/blender/texturas/` (só luminância, repetível, 256 px) | sim, como variação de valor dentro do material |
| Retrato de NPC, ilustração | `arte-bruta/retratos`, `arte-bruta/ilustracoes` | sim, depois do funil de paleta (§7) |

Gerar pela CLI `dreamina-canvas` (canvas "ETRAVA arte"), um nó por imagem, **sempre com teto de créditos**; scripts em `tools/dreamina/` (`referencias_v1.sh`). Seedream 5.5 a 1,5K custa 30 créditos.

Trechos fixos: referência — *"plain flat light grey background, clean concept art, muted earthy desaturated palette, soft even lighting, late medieval rural village, dark fantasy, no modern items, no text"*; textura — *"seamless tileable texture, top-down orthographic view, flat even lighting, no shadows, no perspective, fills the whole frame"*.

**O que não pedir à IA:** sprite final, personagem animado, cenário isométrico.

## 6. Trocar uma arte

Cada asset é um ID no manifesto (`assets/manifest/*.yaml`). A arte nova é gerada (`arte.yaml`) a partir dos YAML de `tools/blender/`: para mudar, edite o YAML ou o script e rode `gradlew renderArt -Pso=<id>`. Arquivo ausente ou quebrado vira um xadrez magenta com aviso no log; o jogo não trava.

## 7. Luz e pós-processamento

- A hora do dia define a cor do céu que multiplica a cena, a saturação, o contraste e a vinheta (`assets/config/daynight.yaml`).
- À noite, janelas e lamparinas acendem: mancha de luz âmbar somada à cena, mais o brilho próprio da vidraça (`_brilho`).
- **Luz de presença** (D-090): personagens nunca recebem menos luz que o céu da hora reforçado; à noite o reforço é azulado.
- **Tom das sombras** (`lift`, D-138): cor somada só aos valores escuros, por hora. Noite azul e nunca preta; bruma leve na alvorada; sombra violeta sob a luz âmbar do entardecer. Dentro de casa e no subterrâneo não há: a sombra é a do lugar.
- **O dia em seis tempos:** alvorada fria (5h30), manhã rosada (6h30), dia terroso e claro, tarde dourada (17h30), entardecer âmbar com sombra violeta (18h30), crepúsculo violeta (19h30) e noite azul com poças âmbar.
- Mexeu na tabela? Rode `gradlew vt03` (o jogador tem de se destacar do chão) e `gradlew :game-client:captures -Proteiro=v8_luz`.
- No console: `luz off`, `pos-fx off` e `presenca off` desligam cada efeito.

## 8. Retratos e ilustrações

Retratos: Dreamina, `gradlew importPortraits` (96×128 na paleta). Ilustrações: `tools/dreamina/ilustracoes_m7.sh`, `gradlew importIllustrations` (640×360 na paleta). No V2 cada retrato é conferido com o sprite novo.

## 9. Som

Gravado, de licença livre (D-139), em `assets/audio/livre/`, OGG Vorbis; a síntese do M8 (D-071) fica de reserva em `assets/audio/` e vale para os sons de fenômeno e o da derrota.
- **Música:** instrumentos acústicos (alaúde, harpa, flauta, cordas), nada de sintetizador evidente. Cada lugar tem a sua lista; entre uma faixa e outra há um respiro só com o ambiente. A estrutura enterrada é ambiente escuro, quase sem melodia.
- **Ambiente:** sempre presente e baixo: pássaros e brisa de dia, grilos à noite, madeira que range dentro de casa, burburinho e lareira na taverna.
- **Efeitos:** curtos, secos, com variações (nunca o mesmo passo duas vezes seguidas).
- Tudo sai de `python tools/scripts/audio_livre.py`; origem e licença de cada arquivo em `ASSETS_LICENSES.md`.

## 10. Interface

Papel e tinta (PRD 10.1) até o V7: fundo `#D8CCB0`, tinta `#241C18`, destaques em ferrugem `#6E2C22`, borda de madeira escura. Fonte Alegreya (D-077). Sem brilho, sem neon, sem marcadores de objetivo.

## 11. Referências internas

Capturas da fatia nova: `docs/capturas/v1/` (antes × depois, dia, entardecer, noite, zoom 1 e 2; folhas de contato e GIFs). Linha de base: `docs/capturas/v0/`. Referências da Dreamina: `arte-bruta/referencias/` (fora do git).

## 12. Terras de Ferrugem — a cidade (0.2)

Brasa-Velha cresceu **dentro da casca de uma fundição morta**: vermelho-escuro embaixo (tijolo), frio em cima (chapa e lousa), chão preto (escória); o único quente vivo é a boca do forno aceso. Prancha aprovada: `docs/visual/ferrugem_cidade/` (D-151).

| Material | Rampa | Onde |
|---|---|---|
| tijolo queimado | `tijolo` (nova) | paredes, empenas, a Velha; recozido e fuligem em `tijolo_queimado` (tons de `pele_escura`) |
| chapa ondulada | `chapa` (nova) e `ferrugem` | telhados; ~2/3 ferrugem em placas remendadas, 1/3 chapa crua; `9A9E9E` só na crista das ondas |
| lousa | `lousa` (nova) | telhados das casas de mais posses (Cadinho, prático) |
| escória | `escoria` (nova) | chão da rua (`tile.escoria`), montes com horta |
| ferro, trilho | `ferro`, `ferrugem` | esteios, escadas, cintas, paliçada de trilho |
| cobre | tons de pele (`cobre` da prancha) e `azinhavre` (tons de `agua`) | só objeto pequeno (bacia, cadinho); área grande pede 2 cores próprias |
| tábua, pano, sal | `madeira*`, `tecido_azul` (Cantões), `linho`, `fogo` | portas, sacada, o pano do entreposto, a boca do forno |

**Silhueta.** Nenhuma casa é caixa com telhado: cada uma encosta num pedaço da fundição velha (arco de tijolo, empena alta quebrada, contraforte) e tem ao menos um acréscimo fora da caixa (puxado de chapa, escada de ferro externa, alpendre). Telhado de chapa **de uma água**, inclinado, com o caimento visível do ângulo do jogo; empena de tijolo; chaminés curtas. A **Velha** (18 m) fica acima de tudo, sem fumaça e sem luz, com saturação baixa (≤ 0,42): fuligem escorrendo do topo, tijolo nos tons baixos, uma ou duas cintas de ferro; não rouba o olho da brasa do forno de todos.

**Não pode parecer Pedra-Mansa:** nada de colmo, enxaimel, meia-madeira nem reboco claro; nada de telhado claro sobre parede clara nem beiral grosso e arredondado.

**Por que cada rampa nova (11 cores, teto 14):**
- `tijolo` (4): é o material de maior área; `ferrugem` e `tecido_vermelho` acendem demais numa parede e se confundem com o telhado enferrujado; a pele é clara e rosada.
- `lousa` (4): a `ardosia` é igual à `ferro`, e lousa e chapa sairiam da mesma cor; o roxo frio também afasta o telhado do colmo dourado.
- `escoria` (2): só com cinzas, o chão de escória fica igual à chapa e à lousa; dois escuros oliva separam o chão do que está em cima.
- `chapa` (1): a crista da onda precisa de um claro metálico acima de `7A808A`; o `A39A8A` é pedra.
Nenhuma é mais saturada que `C47A48` (a maior, `82483A`, S ≈ 0,55). Texturas (Dreamina, só luminância): `tijolo.png`, `chapa.png`, `escoria.png` (`tools/dreamina/texturas_r2.sh`).

## 13. Caldris — Fornal (0.3)

Fornal é cidade viva e **vertical**: tijolo frio e fuligento, ferro pintado de preto-esverdeado, latão, gás amarelo-esverdeado e vapor branco. Prancha aprovada: `docs/visual/caldris/` (D-174).

| Material | Rampa | Onde |
|---|---|---|
| tijolo frio | `tijolo_caldris` (nova) | paredes de 3 a 4 andares, cintas, platibanda; fuligem escorrendo dos beirais |
| ferro pintado | `ferro_pintado` (nova) | caixilho, porta, grade, escada externa, cano, rebite, poste |
| luz de gás | `luz_gas` (nova) | lampião, janela acesa, poça sob o poste; **nunca laranja** |
| vapor | `vapor` (nova) | chaminé viva, válvula de cano; branco frio |
| latão, cobre | `latao`, `agua` (azinhavre) | ficha de turno, corrimão, válvula; cúpulas do Alto |
| chão | `escoria`/`lousa`, `tijolo_caldris` | paralelepípedo com poça; laje escura junto às fachadas |
| pedra, tábua, pano | `pedra_clara`, `madeira*`, `tecido_*`, `chapa` | o Alto (só fundo), portas, varal, telhado de folha |

**Silhueta do Fundo.** Vertical: 3 a 4 andares marcados por cinta, janelas altas e estreitas de verga reta, porta direto na rua, telhado quase plano atrás de platibanda. Escada de ferro externa em ziguezague, cano de vapor rente à parede, fiação e varal entre prédios, **chaminé viva com vapor**. Toda construção do Fundo tem ≥ 3 andares ou chaminé viva.

**Não pode parecer Brasa-Velha:** tijolo quente vermelho-marrom, chapa enferrujada de uma água, fogo laranja na rua, ruína reocupada baixa e espalhada. **Nem Pedra-Mansa:** colmo, enxaimel, reboco claro.

**Por que cada rampa nova (14 cores, teto 22):**
- `tijolo_caldris` (4): maior área; a referência exagera o roxo, então fica cinza-ameixa e puxa só um pouco ao vermelho; `tijolo` e `lousa` não servem (quente / arroxeada demais).
- `ferro_pintado` (4): o `ferro` é cinza-azulado e igualaria tudo à chapa; o verde-preto separa o metal vivo do enferrujado.
- `luz_gas` (3): a assinatura noturna; cresce a partir do oliva `6A7440` já existente, sem passar pelo `fogo`.
- `vapor` (3): branco frio acima de `857D70`, para não virar reboco ou linho.
Nenhuma é mais saturada que `C47A48`. Texturas (Dreamina, só luminância): `tijolo_caldris`, `paralelepipedo`, `ferro_rebite` (`tools/dreamina/texturas_f2.sh`, 90 créditos).
