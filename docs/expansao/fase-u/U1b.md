# U1b — Escala da interface e base de layout

Sai da `REVISAO-U1.md` (o U1 reprovado no olho). Planejado e aberto em 2026-12-15 (D-193). Executa o orquestrador; layout de tela é trabalho de olho e não vai para agente.

## Decisão medida: tela virtual de 640×360
- **Experimento:** `Escala.ALTURA_BASE` de 540 para 360 e o roteiro `u1` (16 telas, 720p) regerado em `build/u1b/exp/`.
- **O que se viu:**
  - **Texto:** a fonte já tinha tamanho físico fixo (19 × altura/720, gerada em k e reduzida a 1/k), então continua igual.
  - **Peças:** dobram e ficam do tamanho das maquetes do U0.
  - **Layouts:** eram em linhas de fonte e frações da tela, então se acomodam sozinhos (a mochila cai de 15 para 6 colunas).
  - **Limites:** `LimitesUi` com 0 problemas nas 16 telas.
- **Fica:** `k = max(1, ⌊altura/360⌋)`, ou seja, 2 em 720p, 3 em 1080p e 6 em 4K.
- **Alternativa descartada:** só as peças em 2x, com layout em 1280×720. Seria uma segunda escala para manter, e o espaçamento e as medidas fixas (células, ícones) não acompanhariam.

## Cartões (todos do orquestrador)
| # | O quê | Aceitação |
|---|---|---|
| U1b-01 | Escala 360: `Escala`, comentários do `Hud`, `EscalaTest`; recalibrar testes que assumem 540 sem afrouxar | `:game-client:test` verde |
| U1b-02 | **Painel titulado:** `Ui.painel(titulo)` põe o título numa **placa sobre a borda de cima** (`ui.placa`), à esquerda, e uma **divisória ornada** sob o cabeçalho quando há conteúdo. Vale para as 12 telas que usam `painel` | capturas: placa sobre a borda, sem cobrir texto |
| U1b-03 | **Barra de teclas:** `Ui.teclas(String)` lê a dica de hoje ("Setas andam · Enter escolhe · I fecha") e monta **plaquinhas de tecla** (`ui.tecla`, `ui.tecla_larga`) com o texto ao lado. Troca as dicas de rodapé de todas as telas | nenhuma dica de rodapé em frase; teclas reconhecidas viram placa |
| U1b-04 | **Fundo escurecido:** véu escuro com vinheta em degraus atrás de painel modal aberto (mochila, ficha, caderno, comércio, contêiner, mapa, bancada, página, pausa, opções, salvar/carregar). A conversa não escurece (o mundo continua vivo atrás) | captura: painel destacado do mundo |
| U1b-05 | **Texto com sombra:** os estilos de tinta clara sobre couro ganham sombra de 1 px de arte; os de papel continuam limpos | captura: texto em couro com sombra; contraste ≥ 4,5 |
| U1b-06 | **Item de lista:** `Ui.itemDeLista` com losango de brasa à esquerda e texto aceso no foco/hover (para menu, pausa e opções de conversa). Entra já na pausa e nas opções da conversa | captura: losango no item em foco |
| U1b-07 | **Couro com luz:** vinheta interna por painel (escurece as bordas do miolo, em degraus de pixel) para o couro não ficar chapado | comparação com a maquete |
| U1b-08 | Capturas `u1` em 720p e 1080p; `comparar_conversa.png` (maquete × jogo); parada | o diretor vê as duplas |

## Grade
- Medidas novas em múltiplos de 4 px de arte (recuos 4/8/12).
- O cabeçalho do painel tem a altura da placa. O corpo começa 4 px abaixo da divisória.

## Fora do U1b
O layout próprio de cada tela fica para os marcos seguintes, nesta ordem, cada um com maquete, captura lado a lado e parada:
1. **U3 HUD e combate**
2. **U2 menu, novo jogo e pausa**
3. **U4a conversa e mochila**
4. **U4b o resto**

O U1b entrega a base comum, com todas as telas ganhando a escala, a placa, as teclas, o véu e a sombra de uma vez.
