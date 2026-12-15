# Revisão do U1 — por que ficou feio, e o plano para refazer

**Veredito do diretor (2026-12-15):** "ainda tá muito feio e simples, desalinhado. O salto de antes do U0 para o U0 foi grande, mas o salto do U0 para o U1 foi quase nada, parece downgrade, horrível." Pediu para gravar os planos; na próxima sessão vai pedir para **planejar** e depois **executar**.

**Regra que sai disto:** a referência de qualidade são as maquetes do U0 (`docs/capturas/u0/prancha_u0.png`, `menu.png`, `luta_ferrugem.png`, `conversa_ferrugem.png`, `rua_caldris.png`, `conversa_caldris.png`). Nada de tela é "pronto" se a captura do jogo, lado a lado com a maquete, parecer pior. Reskin por ID não basta.

## 1. Diagnóstico (com causa)

### 1.1 Escala (a causa maior)
- As maquetes do U0 foram montadas com **1 px de arte = 2×2 px de tela em 1280×720** (tela virtual de **640×360**), o mesmo tamanho de pixel do mundo no zoom 2.
- O jogo desenha a interface em **1 px de arte = 1 px de tela em 720p**: `game-client/.../ui/Escala.java`, `k = max(1, ⌊altura/540⌋)`, `ALTURA_BASE = 540`. Em 720p, k = 1 (tela virtual 1280×720); em 1080p, k = 2 (960×540).
- Resultado: no jogo toda peça sai com **metade do tamanho** da maquete. Moldura fina, cantoneiras e rebites viram pontinhos, encaixes de 26 px parecem quadradinhos, e o pixel da interface é mais fino que o do mundo (destoa).

### 1.2 Layout (a causa que o diretor chamou de "simples e desalinhado")
O U1 trocou só as imagens. Os layouts são os do V7, pensados para pergaminho claro em tela de 1280×720 lógicos:
- **Títulos:** colados no canto da moldura, sem placa. Na maquete o nome fica numa placa sobre a borda.
- **Painéis internos:** encostam uns nos outros e na moldura, sem respiro, sem grade.
- **Mochila:** grade de 15 colunas de quadradinhos minúsculos; botões "usar/vestir" espremidos no canto; rodapé de teclas como frase cinza encostada na borda.
- **Conversa:** retrato pequeno solto fora do painel. Na maquete ele é grande, numa moldura que sobrepõe a borda, com o nome numa placa.
- **Opções:** caixas de marcar e botões `<` `>` minúsculos e desalinhados entre as linhas.
- **Rodapés:** frases ("Setas andam · Enter escolhe…") em vez das plaquinhas de tecla da maquete.
- **Avisos:** continuam sendo o bilhete de papel antigo e cobrem a borda de cima dos painéis.
- **Menu, novo jogo, HUD, combate:** ainda os antigos (eram do U2 e U3).

### 1.3 Acabamento que a maquete tinha e o jogo não tem
- Sombra/escurecimento do mundo atrás do painel aberto (vinheta).
- Divisória ornada com losango.
- Marcador de brasa (losango) e brilho no item em foco.
- Texto com sombra de 1–2 px.
- Couro com variação de luz (o ladrilho do U1 é plano e de pouco contraste).
- Cantoneiras grandes com rebite.

## 2. O que existe e serve (não refazer)
- **Peças no Blender por script:**
  - `tools/blender/ui/kit.py` e `kit_pixeliza.py` (kit oficial, `gradlew :tools:uiKit`, ~1m20s).
  - `u0_pecas.py`, `u0_pixeliza.py`, `u0_telas.py` (maquetes; `u0_telas.py` tem as funções de composição de cada tela: medalhão, aviso, barra de ação, frascos, barra de inimigo, painel de conversa, menu).
- **Peles por região:** `assets/ui/peles/{ferrugem,caldris}/`, `assets/config/ui_peles.yaml`.
- **`Tema`:**
  - troca a pele sem recriar widgets;
  - desenha o miolo em ladrilho (`ComMiolo`, arquivos `<id>_miolo.png`);
  - tem estilos de papel (`tintaPapel` etc.);
  - responde ao comando `pele`;
  - lê `ui_pele` em `regions.yaml`.
- **Peças novas já geradas** (ainda sem uso no jogo): medalhão, frascos, encaixe de ação, teclas, losango, suporte, logo, divisória ornada, ícones de ação.
- **Contraste:** cores ajustadas e medidas (D-192).

## 3. Plano proposto (para a sessão de planejamento confirmar ou mudar)

### U1b — Escala da interface e base de layout (antes de qualquer tela)
1. **Tela virtual de 640×360.** `ALTURA_BASE = 360`, então k = 2 em 720p, 3 em 1080p e 6 em 4K. A fonte continua gerada em k × tamanho lógico (nítida na resolução real, como nas maquetes). Medir o efeito em todas as telas: hoje elas assumem ≥ 960×540 lógicos e vão estourar. Alternativa a avaliar: só as peças em 2x, com layout em 1280×720. Mais barato, mas o texto e o espaçamento não acompanham. Decidir medindo.
2. **Grade e componentes comuns** (em `ui/`, usados por todas as telas):
   - grade de 4 px de arte, recuos padrão;
   - `PainelTitulado`: moldura, placa do título sobre a borda e divisória ornada;
   - `BarraDeTeclas`: rodapé com plaquinhas de tecla e texto;
   - `ItemDeLista`: losango de brasa e brilho no foco;
   - botão-placa com fio de brasa no hover;
   - abas como placas;
   - fundo escurecido atrás de painel modal;
   - texto com sombra.
3. **Couro com luz:** o ladrilho do miolo com mais contraste de grão e uma vinheta suave por painel (escurece as bordas internas), para o couro não parecer chapado.

### Método por tela (o que funcionou no U0)
Para cada tela:
1. **Maquete primeiro** em `u0_telas.py` (ou sucessor), no tamanho certo (640×360 × 2).
2. **Implementar.**
3. **Captura do jogo lado a lado com a maquete** (`comparar_<tela>.png`), alinhamento conferido na grade.
4. A tela só passa se a captura não for pior que a maquete. O diretor vê as duplas, não só o jogo.

Ordem sugerida, pelo que o diretor mais vê:
1. **HUD e combate** (barra de ação, frascos, medalhão, avisos-fita, barra de inimigo, vinheta de perigo; antes o U3).
2. **Menu, novo jogo (cartas de origem), pausa, opções** (antes o U2).
3. **Conversa** (retrato grande sobrepondo a borda, placa do nome, opções com tecla e losango).
4. **Mochila** (grade menor de encaixes maiores, boneco sobre pano, botões-placa, rodapé de teclas).
5. **Comércio, contêiner, ficha, mapa, bancada, viagem, epílogo, morte e rendição.**
6. **Caderno e documento** (papel envelhecido com capa de couro).

### Testes
- UT-01 a UT-06 do `PLANO.md`. Mais: **toda tela com par maquete/captura aprovado pelo olho** e sem sobreposição (`LimitesUi`).
- Capturas em 720p e 1080p.

## 4. Riscos conhecidos
- **640×360 é pouco espaço:** mochila, comércio, caderno e opções precisam de layout novo, não de encolher o atual. Isso é trabalho de desenho, tela por tela.
- **Texto:** em 640×360 lógicos, fonte de 9–10 px lógicos (18–20 px reais em 720p) cabe menos texto por linha. Diálogos e documentos longos precisam de rolagem ou de painel mais largo.
- **Testes do V7** (`LimitesUi`, VT-08, VT-09) foram calibrados para a escala antiga. Recalibrar sem afrouxar.
- **Agentes:** o U1 em paralelo produziu peças certas e layout nenhum. Layout de tela é trabalho de olho. Fica com o orquestrador (ou com um agente por tela, mas com a maquete aprovada como contrato e a captura lado a lado como aceitação).
