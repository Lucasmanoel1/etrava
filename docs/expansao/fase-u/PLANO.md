# Fase U — Interface (entre a 0.3.0 e a 0.4)

> **2026-12-15: o U1 foi reprovado no olho. Leia `REVISAO-U1.md` (diagnóstico e plano novo) antes deste arquivo.**

Pedido do diretor (2026-12-15): "a estética da tela/menu, interfaces no geral, tô achando muito feio. E esse sistema de batalha também, só uma frase escrita dizendo as teclas para batalhar tá feio. Faça algo bonito de verdade." Entra **antes** de tudo o que vinha depois (0.4, Fase S). Versão de saída: **0.3.5**.

## 1. O que está feio hoje (olhado nas capturas `v7/telas`, `v8`, `f8`)
- **Tudo é a mesma caixa.** Botão, painel e placa do HUD são retângulos marrons ou bege com borda de 1 px. Não há canto, metal, relevo nem hierarquia: o botão "Sair" pesa igual ao "Novo jogo".
- **Bege chapado em tela inteira.** Mochila, novo jogo, conversa: um pergaminho claro gigante por cima de um jogo escuro. Briga com a arte do mundo, que é sombria e rica.
- **O menu é um formulário.** O nome ETRAVA é texto da fonte; os botões são caixas iguais; nada se mexe além das brasas.
- **O combate não tem interface.** As habilidades são uma frase ("Q golpe pesado: pronto  E empurrão: pronto  Shift esquiva  R render-se"); vida e fôlego são duas barrinhas finas e um texto "Vida 16/108"; a barra do inimigo é um traço sem nome; não se vê recarga, custo nem perigo.
- **HUD em placas soltas.** Relógio, dinheiro, avisos e barras são caixinhas sem família.

## 2. Direção: "ferro, couro e brasa"
Uma linguagem só, tirada do próprio mundo (oficina de Pedra-Mansa, caldeiraria de Fornal):
- **Materiais.** Ferro forjado escurecido (molduras, cantoneiras rebitadas, encaixes), couro tingido escuro (fundo dos painéis, com grão), osso/pergaminho velho **só** onde se lê texto longo (documento, caderno, carta). Brasa (laranja quente) é a única cor viva da interface: foco, seleção, "pronto".
- **Luz.** Toda peça renderizada no Blender com a mesma luz rasante do alto à esquerda: o relevo é de verdade (bisel, rebite, costura), não traço desenhado.
- **Texto.** Claro (osso) sobre escuro como regra; títulos em versalete com sombra e um fio de brasa embaixo; dicas de tecla viram **plaquinhas de tecla** gravadas (ícone), não texto entre pontos.
- **Movimento discreto.** Painéis entram com 120 ms de deslize e esmaecimento; foco pulsa como brasa; nada balança à toa.
- **Coerência com o pixel art.** Tudo sai pelo mesmo pixelizador e paleta do jogo, escala inteira (1×, 2×, 3×…) como hoje (`Escala`), acabamento no Pixelorama. Nada de gradiente liso de vetor.

## 3. As telas, como vão ficar
### Menu principal
- **Logotipo forjado:** "ETRAVA" modelado no Blender (letra de ferro com bisel, borda de brasa por dentro das rachaduras), pixelizado. Subtítulo do capítulo pequeno, em versalete.
- **Lista sem caixas:** os itens são texto sobre uma faixa escura translúcida em degradê para a esquerda; o item em foco ganha um losango de brasa ao lado e o texto acende. Divisória de ferro ornamentada entre o logo e a lista.
- **Fundo vivo:** a pintura atual com um leve paralaxe (céu, vila, primeiro plano em 2–3 camadas), névoa rasteira e as brasas (já existem em `MenuFx`), vinheta nas bordas.
- Novo jogo, carregar, opções: painéis de couro com moldura de ferro; a **escolha de origem vira cartas** (ilustração da origem, nome, duas linhas), não um parágrafo.

### HUD e combate (o centro do pedido)
- **Barra de ação embaixo, no centro:** à esquerda um **frasco de vida** (vidro com líquido vermelho que balança e baixa), à direita um **frasco de fôlego** (âmbar). Entre eles, encaixes de ferro com **ícone desenhado** de cada ação e a plaquinha da tecla:
  `[clique] Golpe · [Q] Golpe pesado · [E] Empurrão · [Shift] Esquiva` e, menor, `[R] Render-se`.
- **Cada encaixe mostra o estado:** recarga como sombra que gira e some (com os segundos), escurece quando falta fôlego (o custo aparece no encaixe), brilha uma vez quando volta a ficar pronto, treme ao recusar ("Ainda não dá").
- **Fora de luta** a barra encolhe: só os frascos, pequenos e meio transparentes. Quando "Tem alguém ali", ela sobe com os encaixes.
- **Inimigo:** placa com nome em cima da barra de vida, moldura de ferro; vira vermelha quando o golpe dele vem (o aviso que hoje é só a cor). Números de dano com contorno, pulinho e cor por tipo (golpe pesado maior).
- **Perigo:** vida abaixo de 25 % → vinheta vermelha pulsando nas bordas; sem fôlego → frasco âmbar rachado por um instante.
- **Relógio:** medalhão de ferro no alto à esquerda com um disco que gira (sol, lua), a data, o ícone do clima (sol, nuvem, chuva, fumaça) e o dinheiro ao lado com o ícone da moeda.
- **Avisos:** fitas de couro com ponta, entram deslizando da direita e saem esmaecendo; os de crônica com um lacre.

### Telas de jogo
- **Conversa:** painel escuro largo, o retrato numa moldura de ferro que **sobrepõe** a borda do painel, nome numa placa; opções com marcador numerado em encaixe pequeno e realce de brasa.
- **Mochila:** fundo de couro; a grade vira encaixes de ferro escuro (não quadrados bege); boneco sobre um fundo de pano; carga como barra de ferro; botões "usar/vestir" no novo estilo.
- **Caderno e documentos:** continuam papel (é o lugar certo dele), mas papel velho com borda queimada, capa de couro em volta e abas de fita.
- **Comércio, bancada, mapa, viagem, epílogo, pausa, morte, rendição:** a mesma família de peças.

## 4. Como se faz (pipeline)
- **Peças no Blender por script** em `tools/blender/ui/` (molduras 9-patch, cantoneiras, encaixes, frascos, logotipo, ícones de ação, plaquinhas de tecla, medalhão), renderizadas pela mesma câmera ortográfica e luz, passadas no pixelizador e acabadas no Pixelorama quando valer. Saída nos **mesmos IDs** de `assets/manifest/ui.yaml` sempre que a peça já existe (o código atual já desenha por ID e 9-patch: reskin sem mexer em tela). Peças novas ganham ID novo.
- O `:tools:generateUi` atual fica para o que é traço simples (barras de rolagem, caixas de marcar) e como reserva; o que vem do Blender tem precedência.
- **Código:** `Tema` (cores e estilos novos), `MenuUi` (logo, lista, cartas de origem), `Hud` (barra de ação, frascos, medalhão, avisos), barra e número de inimigo, telas em `ui/telas/`. O `core-sim` não muda: o cliente já lê `cooldownLeft`, custos e fôlego de `Combat`.
- **Arte da ação:** ícones de golpe, golpe pesado, empurrão, esquiva, render-se e as plaquinhas de tecla (Q, E, R, Shift, clique) no Blender.

## 5. Marcos
| Marco | O quê | Parada |
|---|---|---|
| **U0** | Prancha de direção: **menu, HUD em combate e conversa** montados com peças reais do Blender, em duas variantes (A ferro e couro escuro; B madeira entalhada e bronze), em 1280×720 e 1920×1080 | **Portão visual: o diretor escolhe** antes de qualquer produção em massa |
| **U1** | Kit de peças da variante escolhida (molduras, botões, encaixes, frascos, medalhão, logo, ícones, plaquinhas) + cores e fonte no `Tema` | prancha do kit |
| **U2** | Menu principal, novo jogo com cartas de origem, carregar/salvar, opções, pausa | capturas |
| **U3** | HUD e combate (barra de ação, frascos, recarga, inimigo, números, vinheta, relógio, avisos) | capturas + jogar uma luta |
| **U4** | Conversa, mochila, caderno, documento, comércio, bancada, mapa, viagem, epílogo, morte, rendição; testes e versão **0.3.5** | parada de fim de fase |

## 6. Testes de aceitação
- **UT-01** Todas as telas da `v7/telas` regeradas nas três resoluções (720p, 1080p, 4K) sem texto cortado nem peça borrada (escala inteira); `LimitesUi` sem falha.
- **UT-02** Contraste do texto ≥ 4,5:1 em todo painel (medido nas capturas, como o VT-03).
- **UT-03** Em luta, sem ler texto nenhum, dá para saber: quais ações existem e suas teclas, qual está em recarga e por quanto tempo, se falta fôlego, quanto de vida tem o inimigo e quando o golpe dele vem.
- **UT-04** Fora de luta o HUD ocupa menos tela do que hoje.
- **UT-05** Peça de UI ausente continua virando placeholder com aviso (RF-421).
- **UT-06** FPS no bench igual ao de hoje (±3 %).
- `:core-sim:test` e crônicas de referência idênticas (o núcleo não muda).

## 7. Riscos
- **Ficar bonito no 1080p e ilegível no 720p.** As peças nascem para a escala 1× de 720p e sobem inteiras; cada marco olha as três resoluções.
- **Escuro demais.** Couro escuro sobre mundo escuro pode sumir: moldura com borda clara de 1 px e fundo com 88–92 % de opacidade; medido no UT-02.
- **Imitar Diablo.** Frascos e barra de ação são do gênero, não de um jogo: forma, material e ícones são nossos (ferro de oficina, vidro de boticário de Pedra-Mansa), sem caveira, sem dragão, sem globos de pedra demoníacos.
- **Tempo.** O reskin por ID cobre a maioria das telas de graça; o trabalho grande está no U0 (acertar a direção) e no U3 (HUD de combate, que é novo).
