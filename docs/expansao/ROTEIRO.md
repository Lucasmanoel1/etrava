# ROTEIRO — da 0.1.5 à 1.0

Critério de ordem, do PRD §14: **o que mais aumenta a sensação de mundo vivo por hora de trabalho.**

## 1. Visão de uma página

| Versão | Nome | A frase | Fase | Marcos |
|---|---|---|---|---|
| **0.1.5** | Fundação | "O que existe fica fácil de mexer sem quebrar." | P | P0–P3 |
| **0.2** | Estrada | "Dá para ir embora — e o lugar de onde você saiu continua sem você." | R | R0–R8 |
| **0.3** | Segunda origem | "Outra vida, o mesmo mundo, no mesmo mês." | F | F0–F8 |
| **0.4** | Sobrenatural | "Você pode fazer o impossível. Alguém paga." | S | S0–S6 |
| **0.5** | Política | "As potências se mexem e a sua rua sente." | G | G0–G7 |
| **0.6** | Os que voltam | "Quem morreu pode voltar. Ninguém perguntou se queria." (Orra, Origem IV, começa o Cap. III) | — | X0–X8 |
| **0.7** | O Arquivo | "Três versões oficiais do mesmo dia. Todas assinadas." (Selvar, Origem III) | — | X0–X8 |
| **0.8** | O Sal | "Tudo passa por aqui. Ninguém pergunta de onde veio." (Cantões, Origem V, começa o Cap. IV) | — | X0–X8 |
| **0.9** | Os Jardins | "O lugar mais horrível do mundo tem o melhor hospital." (Nácre, visitada) | — | X0–X8 |
| **1.0** | Quando a terra respondeu | Cinco origens, seis potências, cinco capítulos, sete finais combinatórios | — | X0–X8 |

O ano do mundo, dia a dia, está em `CRONOLOGIA.md`; cada gancho e história, com a sua versão, em `GANCHOS.md`; os sistemas que atravessam versões (clima, cenas em grupo, casa, ofício, ritmo, acesso, ferramentas, lançamento), em `TRILHAS.md`; o que a visão pede e o plano não tinha, em `LACUNAS.md`. Da 0.6 à 1.0: `v0.6-a-v1.0.md`.

Letras dos marcos: **P** preparação, **R** rota (a estrada), **F** Fornal, **S** sobrenatural, **G** governo. Um cartão se chama `R3-07` (marco R3, cartão 7).

## 2. Por que começar pela Fase P

O código cresceu em dois sprints longos e tem três pontos que travam o trabalho em paralelo:

| Ponto | Medida | Consequência |
|---|---|---|
| `EtravaGame.java` | 2.245 linhas | todo cartão de cliente mexe no mesmo arquivo; dois agentes em paralelo sempre conflitam |
| `Simulation.java` | 984 linhas | idem, no núcleo |
| Um único gerador aleatório | `World.rng` | acrescentar um arco muda o sorteio de todos os outros: o Capítulo I de uma semente deixa de ser o mesmo, e não há como ter teste de regressão da história |

E há três dívidas da Fase V que viram problema ao distribuir: falta tela de créditos (a música CC BY pede crédito visível), o VT-03 tem folga curta, e os testes de regressão da história não existem (o `ArcsTest` ficou vencido do V4 ao V8 sem ninguém ver).

A Fase P custa pouco (4 marcos curtos, quase tudo mecânico e bem coberto por teste) e paga em todas as versões seguintes. **Não acrescenta nada que o jogador veja**, fora os créditos.

## 3. Versão 0.1.5 — Fundação (Fase P)

| Marco | Nome | Entrega | Pronto quando |
|---|---|---|---|
| **P0** | Entrega da 0.1.5 | versão 0.1.5, tela de créditos, pendências pequenas da Fase V, etiqueta no git | `gradlew verificar` passa; `Etrava.exe` mostra os créditos |
| **P1** | Monólitos | `EtravaGame` e `Simulation` partidos em classes com uma responsabilidade | mesmo hash de estado antes e depois, nas 5 sementes de referência |
| **P2** | Rede de segurança | fluxos de sorteio separados por sistema e por arco; crônicas de referência; `gradlew verificar`; teste de fumaça do cliente | mexer num arco não muda o desfecho dos outros (teste) |
| **P3** | Ferramentas de leitura | `gradlew roteiro` (falas em texto corrido), `gradlew relatorio` (contagens, fontes de cada fato, grafo dos arcos), matriz de desfechos por semente | o diretor lê um NPC inteiro num arquivo; o orquestrador revê um arco sem abrir YAML |

Detalhe e cartões: `fase-p/`.

## 4. Versão 0.2 — Estrada (Fase R)

**O que o jogador ganha:** sair de Pedra-Mansa. Uma cidade pequena das Terras de Ferrugem (**Brasa-Velha**, nome provisório) a um dia de estrada, com outra cara e outra gente. Viagem que custa tempo e tem risco. Caravanas que levam mercadoria e notícia. Uma companheira de estrada. Torek Vann como presença (os cobradores dele, não ele). O Capítulo II começa. E, voltando, Pedra-Mansa mudou sem você.

| Marco | Nome | Entrega | Pronto quando |
|---|---|---|---|
| **R0** | Portões | decisões do diretor (`DECISOES-DO-DIRETOR.md` §2), arquitetura conferida contra o código, prancha de estilo de Brasa-Velha | diretor responde ou os padrões valem; orquestrador registra |
| **R1** | Mundo em regiões e viagem | regiões, locais e rotas em dados; lugares conhecidos por ouvir falar; comando e tela de viagem; trechos de estrada; capítulos em dados; save 7 | ET-01, ET-02, ET-06 |
| **R2** | Fatia de Brasa-Velha — **portão visual** | um quarteirão com 6 construções no kit novo, a chaminé morta, 4 pessoas, chão novo, luz de dia e de noite | **diretor aprova** (ET-09). Sem arte em massa antes |
| **R3** | Caravanas e economia de rota | caravanas em dados, estoque que depende de chegada, preço por lugar e por escassez, pedágio, notícia que viaja com gente | ET-04, ET-08 |
| **R4** | Companheira | grupo, aliada em combate, comentários, salário e limites, viagem em grupo, ir junto de caravana | ET-05 |
| **R5** | Arte em massa | cidade inteira, 5 interiores, 22 pessoas, objetos, ícones, trechos de estrada, retratos, mapa da região | VT-04 a VT-07 da cultura nova; nada provisório |
| **R6** | Conteúdo | arcos B1–B3, cinco histórias, eventos de fora, ~100 fatos, falas, conversas ambientes, documentos, trabalhos, o balanço da estação, as reações de Pedra-Mansa | ET-03, ET-07, ET-11, ET-14, ET-15 |
| **R7** | Integração e ritmo | 60 dias em 20 sementes, ritmo, consequências entre os dois lugares, jogador automático | ET-03 com distribuição, ET-10 pelo roteiro |
| **R8** | Polimento e 0.2.0 | desempenho, capturas, sessão de 3 h, pacote | ET-12, ET-13; `distWin` |

**Trilhas que entram na 0.2** (`TRILHAS.md`): T5, o ritmo Explorador (cartão do R1); T7, recarregar conteúdo sem reiniciar (cartão do R1); L2 e L3, playtest e máquina limpa (R8).

**Em paralelo:** R1 (código) e R2 (arte) não se tocam e andam juntos. R3 e R4 dependem de R1. R5 depende do portão de R2. R6 começa pelos esboços logo depois de R0 e fecha depois de R3 e R4.

Detalhe e cartões: `v0.2/`.

## 5. Versões 0.3, 0.4 e 0.5

### 0.3 — Segunda origem (Fase F)
Fornal, em Caldris: cidade industrial em níveis, vista por um operário. O mesmo calendário do mundo (a ferrovia que em Pedra-Mansa é rumor, aqui é assembleia e greve). Prova que origem é pacote de dados e que as cinco não são a mesma história. O aprendiz de Pedra-Mansa existe como um morador qualquer.

Exige: escolha de origem no novo jogo, segunda cultura visual (tijolo, ferro, vapor, gás), multidão (40–60 figurantes na tela), turnos de fábrica, aluguel, notícia que atravessa regiões com atraso. Trilhas que entram: T1 clima e calendário, T2 cenas em grupo (a assembleia), T3 aluguel, T4 ofício. Plano: `v0.3/PLANO.md`.

### 0.4 — Sobrenatural (Fase S)
As primeiras práticas do jogador, com custo. O custo pode ser carregado por quem faz, por quem pede ou **jogado em terceiros** — e aí alguém adoece, esquece, não dorme, e a história circula. É a mecânica central da lore (a troca é real, o custo é redirecionável). Exige: aflições em NPCs, práticas em dados, objetos de transferência, camadas de verdade avançando para V2 como suspeita forte. Plano: `v0.4/PLANO.md`.

### 0.5 — Política (Fase G)
As facções passam a agir sozinhas: recursos, intenções, eventos gerados por regra (não só roteirizados). A Crise do Sal como crise de verdade (rotas, estoques, preço), a morte do diplomata, guerras locais. Morte do protagonista com sucessão. Plano: `v0.5/PLANO.md`.

## 6. Dependências

```mermaid
flowchart LR
    P[0.1.5 Fundação] --> R[0.2 Estrada]
    R --> F[0.3 Segunda origem]
    R --> S[0.4 Sobrenatural]
    F --> G[0.5 Política]
    S --> G
    G --> O6[0.6 Orra]
    O6 --> S7[0.7 Selvar]
    S7 --> C8[0.8 Cantões]
    C8 --> N9[0.9 Nácre]
    N9 --> V1[1.0]
    R -. regiões, rotas, caravanas .-> G
    R -. companheira, aliados .-> S
    F -. origens, multidão, notícia entre regiões .-> O6
```

A 0.3 e a 0.4 não dependem uma da outra. Se o diretor quiser o sobrenatural antes da segunda origem, troca-se a ordem sem retrabalho; só a 0.5 precisa das duas.

## 7. Onde este plano muda o PRD

| # | PRD | Este plano | Motivo |
|---|---|---|---|
| 1 | A revisão visual sugeria marcar a 0.2.0 (`docs/visual/V8.md`) | A versão com a arte nova e o áudio novo é a **0.1.5**; a 0.2 continua sendo "Estrada", como no PRD §14 | não renumerar o roteiro do PRD |
| 2 | Cap. I termina no dia 30 ou ao deixar a região | O epílogo é montado no dia 30 sempre. Quem estiver longe o recebe **como carta**, na caravana seguinte (`ARQUITETURA.md` §4) | sair no dia 5 deixaria os arcos sem desfecho para contar; a carta é o próprio tema do jogo |
| 3 | v0.2: "cidade pequena das Terras de Ferrugem ou entreposto dos Cantões" | Cidade das Terras de Ferrugem com um entreposto dos Cantões **dentro** | as duas coisas num lugar só: menos arte, mais atrito |
| 4 | v0.2: "primeiro companheiro" | Uma companheira com salário, limites e um lugar para estar; sem árvore de lealdade | o PRD pede simples primeiro; agenda própria completa é [PÓS] |
| 5 | DP-11: múltiplas moedas na v0.2 | Continua uma moeda até a 0.3 (Caldris tem a sua) | na mesma região não há por quê |
| 6 | Preço por região | Preço por **lugar**, com escassez pelo estoque | sem isso a caravana não muda nada |

## 8. O que nunca entra sem o diretor mandar

- Revelação confirmada de camada V2 antes do Capítulo III; V3 antes do IV (PRD 8.2).
- Qualquer nome novo como definitivo: tudo entra no `glossario.yaml` como provisório.
- Arte em massa de uma cultura sem o portão visual dela.
- Texto de personagem de camada A sem o diretor ler (`gradlew roteiro` existe para isso).
- Mudança no que já foi aprovado de Pedra-Mansa, fora as reações previstas em `NARRATIVA.md`.

## 9. Riscos da fase

| # | Risco | Mitigação |
|---|---|---|
| RE1 | **Escrita medíocre em volume** (o R3 do PRD, agora com o dobro de texto e agentes menores escrevendo) | o orquestrador escreve a espinha de cada arco; agente escreve fala por NPC com a espinha na mão; revisão por lista (`ORQUESTRACAO.md` §7); o diretor lê a camada A |
| RE2 | Conteúdo novo quebra o Capítulo I | fluxos de sorteio separados (P2) e crônicas de referência; ET-03 |
| RE3 | Segunda cultura com cara de "Pedra-Mansa pintada de outra cor" | portão visual por cultura (R2, F2); prancha de estilo antes; kit de construção próprio |
| RE4 | Memória de textura e tempo de abertura crescem com cada região | atlas por conjunto (comum + região), carregado na viagem; medido em todo marco |
| RE5 | Agentes menores divergem do padrão do projeto | cartões com arquivos e contratos exatos; agente verificador separado; `gradlew verificar` como portão único |
| RE6 | Paleta estoura 255 cores (o atlas indexado usa 1 byte por pixel) | orçamento de cor por cultura (`ARQUITETURA.md` §12); o validador conta |
| RE7 | Escopo: "já que estamos na estrada, vamos pôr Selvar" | o escopo de cada versão é o da seção dela neste arquivo; o resto é decisão registrada do diretor |
| RE8 | Combate com aliados desequilibra tudo | números em dados, simulação de 200 lutas por configuração antes de fechar R4 |
| RE9 | O jogador sai cedo e perde o Capítulo I inteiro sem saber | a carta de Pedra-Mansa; rumores que chegam com as caravanas; nada disso é marcador |
| RE10 | Um ano de calendário (`CRONOLOGIA.md`) é conteúdo demais: cada versão quer preencher todos os dias | lugar fora de alcance recebe o seu trecho do ano como **notícia**, nunca como cena; o calendário diz o que acontece, não obriga a mostrar |
| RE11 | Nácre (biomecânica) e Selvar (claridade) não cabem no pixel art escuro e na paleta indexada | prancha de estilo de Nácre feita cedo (pode ser na 0.7, em paralelo); a versão pode atrasar pelo portão, nunca baixar o portão |
| RE12 | Tom: quatro versões seguidas (0.6–0.9) com tema de morte e memória | `GANCHOS.md` §6 cobra duas histórias leves por versão; ET-11 estendido mede o mundo inteiro |
| RE13 | Ninguém além do diretor jogou o jogo | trilha L2: playtest a partir da 0.2 |
