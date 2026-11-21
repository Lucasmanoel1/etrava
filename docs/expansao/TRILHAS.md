# TRILHAS — trabalhos que atravessam as versões

Escrito em 2026-11-20. Uma trilha é um sistema ou um dever que não pertence a uma versão só. Entra numa versão como cartões do marco de sistemas dela, e cresce nas seguintes. Fonte de cada uma: `LACUNAS.md`.

Regra: uma trilha **nunca** entra numa versão "de carona". Entra como linha do `PLANO.md` da versão, com cartões, aceitação e lugar na ordem de corte.

---

## T1 — Clima e estações
**Por quê:** PS §34; RF-045 e RF-321; a campanha passa a durar um ano (`CRONOLOGIA.md`). Um ano sem estação é um ano sem passagem de tempo que se veja.

| Versão | Entrega | Pronto quando |
|---|---|---|
| 0.3 | **clima** como estado do mundo por região (limpo, nublado, chuva, névoa), sorteado pelo fluxo `clima:<regiao>`; chuva desenhada (partículas que já existem), som, chão molhado escurecido por pós; NPC com agenda "abrigar-se" na chuva | a chuva muda a agenda de 3 NPCs e o VT-03 passa com chuva |
| 0.3 | **calendário** com estação e nome de mês por cultura (provisórios, no glossário); o HUD mostra a data no jeito da cultura do lugar | a plaquinha do HUD mostra o mês de Caldris em Fornal e o de Pedra-Mansa lá |
| 0.5 | **estação muda o mundo**: luz (tabela do `DayNight` por estação), chão (folha seca no outono, geada no inverno), rotina (colheita, poda), preço de comida | quatro capturas da mesma praça, uma por estação, aprovadas |
| 0.6 | inverno de verdade (Orra começa no inverno, dia ~130): neve como chão e como clima | portão visual de Orra inclui neve |

**Arte:** as variantes de chão por estação saem do pipeline do Blender como as variantes de hoje (mesmo ID, sufixo de estação). Custo de textura medido a cada passo (RE4).

## T2 — Cenas em grupo
**Por quê:** PS §23 (Tarantino: tensão em conversa banal, silêncio, mentira); RF-109; a cena do jantar (lore §11). Hoje toda conversa é um NPC com o jogador.

| Versão | Entrega | Pronto quando |
|---|---|---|
| 0.3 | **conversa de grupo**: um diálogo com 3 a 5 falantes (`speaker` por fala, já existe nas conversas ambientes); o jogador escolhe quando e se fala; uma pausa é uma fala vazia com duração ("…") | a assembleia do turno em Fornal (C3) é uma cena de grupo com 4 falantes |
| 0.3 | **encenação simples**: efeitos `irPara(npc, ponto)`, `olhar(npc, alvo)`, `esperar(segundos)` durante a cena; sem câmera de cinema, sem tela cheia | a assembleia roda inteira sem o jogador tocar no teclado, e de novo com ele interrompendo |
| 0.7 | **cena que corre ao lado**: o jogador faz uma coisa (servir a mesa) enquanto a cena acontece; o que ele percebe depende de Observação (RF-184) | o jantar das Assembleias: dois jogadores com Observação diferente veem papéis diferentes |

**Texto:** cenas em grupo são camada A por definição. O diretor lê (`gradlew roteiro` mostra a cena como peça de teatro).

## T3 — Casa e propriedade
**Por quê:** PS §16.1 ("pode continuar sua vida"), §34; o Final VII da lore ("administrando uma propriedade"); Q-09.

| Versão | Entrega | Pronto quando |
|---|---|---|
| 0.3 | **aluguel** em Fornal: quarto pago por semana; atraso → aviso → despejo (o baú vai para a rua) | o operário que não paga é despejado no dia certo, sem o jogador estar lá |
| 0.5 | **casa própria**: comprar ou herdar (a bancada de Avel, se A2 = `partiu`) uma construção que já existe no mapa; baú que só o dono abre sem roubo; dormir em casa recupera mais | a oficina de Avel vira do jogador e os vizinhos comentam |
| 0.5 | **ofício próprio**: a oficina do jogador aceita encomendas de NPCs (trabalho que vem até ele) | um NPC faz encomenda por agenda e volta para buscar |
| 0.8 | **sociedade** numa caravana ou numa banca: parte do lucro, sem micro-gestão | renda semanal que depende da rota (B1, Crise do Sal) |

**Não entra:** construir prédio do zero, decorar, gestão de empregados. PS §3.2: sem sistema grande que não paga o que custa.

## T4 — Ofício
**Por quê:** RF-205; PS §29 (progresso não é só poder); o protagonista da Origem I é aprendiz de oficina.

| Versão | Entrega | Pronto quando |
|---|---|---|
| 0.3 | **durabilidade** em arma, ferramenta e roupa; **consertar** na bancada com Ofício | uma faca usada 40 golpes perde corte; consertada, volta |
| 0.3 | **fazer** itens simples em receitas de dados (`content/receitas.yaml`): material + tempo + Ofício mínimo | 12 receitas; a peça feita vai para o comércio com o preço do lugar |
| 0.5 | encomendas (T3) e peças de qualidade que dependem do Ofício | — |

## T5 — Ritmo
**Por quê:** PS §26.1 (configurar ou desligar os eventos temporizados para quem quer explorar).

| Versão | Entrega | Pronto quando |
|---|---|---|
| 0.2 | **ritmo Explorador** no novo jogo, ao lado de Normal e Contemplativo: os arcos pessoais esperam o jogador entrar neles; os arcos de mundo andam, mas o fecho de capítulo espera o fim da estação | `desfechos -Pritmo=explorador`: nenhum arco pessoal fecha sem o jogador ter ouvido falar dele |

## T6 — Acesso
**Por quê:** RF-386, RF-382, RNF-040–042.

| Versão | Entrega |
|---|---|
| 0.5 | teclas remapeáveis (tela de opções); **gamepad** (Controllers do libGDX): andar no analógico, alvo mais próximo, telas no direcional — o `Foco` do V7 já resolve as telas |
| 0.7 | **inglês**: `content/i18n` e um arquivo de texto paralelo por arquivo de fala; o `gradlew roteiro` gera as duas colunas para a revisão |
| 0.9 | modo de alto contraste no HUD; legenda maior além dos 3 tamanhos |

## T7 — Ferramentas de quem faz o jogo
**Por quê:** a Fase E escreve com agentes; cada minuto de reinício multiplica.

| Versão | Entrega |
|---|---|
| 0.1.5 | `verificar`, `roteiro`, `relatorio`, `desfechos` (Fase P) |
| 0.2 | **recarregar conteúdo sem reiniciar** (RF-427): F1 → `recarregar` lê `content/` de novo e reconstrói a área atual mantendo o save |
| 0.3 | gerador de mapa por cultura (o de Pedra-Mansa vira biblioteca de peças) |
| 0.6 | `gradlew ano -Psementes=20`: o ano inteiro com política `parado`; matriz de desfechos de todos os arcos de mundo (é o teste do Final VII adiantado) |

## L — Lançamento
**Por quê:** pendências do M8 que bloqueiam distribuir; nenhum documento previa gente de fora jogando.

| # | Item | Quando | Quem |
|---|---|---|---|
| L1 | termos comerciais da Dreamina para retratos e ilustrações; se não servirem, refazer pelo pipeline do Blender | antes de qualquer build pública | diretor lê os termos; o orquestrador lista o que teria de refazer |
| L2 | **playtest**: roteiro curto de teste (o que fazer, o que anotar), 3 a 5 pessoas por versão, a partir da 0.2; o relatório vira cartões | fim de cada versão | diretor escolhe as pessoas |
| L3 | AT-18 numa máquina sem Java; AT-17 numa GTX 1050 e numa Iris Xe | na 0.2 | diretor, se houver máquina; senão alguém do playtest |
| L4 | nome e subtítulo definitivos (DP-05), página, capturas, trailer em GIF | quando DD-61 decidir | diretor |
| L5 | distribuição: itch.io primeiro (sem exclusividade, aceita build privada com senha); Steam depois | DD-61 | diretor |
| L6 | créditos completos (música, sons, fontes, ferramentas, Dreamina), atualizados pelo validador | 0.1.5 (P0-02) | feito no P0 |
