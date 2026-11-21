# Versão 0.2 — Estrada (Fase R)

Escrito em 2026-11-21 pelo orquestrador, a partir de `ROTEIRO.md` §4, `ARQUITETURA.md` §2–§6 e §11–§14, `NARRATIVA.md` §2, `TRILHAS.md` T5/T7/L2/L3. Conferido contra o código do dia (commit `8086f5f`, `gradlew verificar` verde) por três leituras independentes (§2+§4, §3, §5+§6): 66 pontos, resumidos na §2 abaixo.

**A frase:** "Sair da vila custa um dia de estrada, e a vila segue sem você."
**O que o jogador vê:** Brasa-Velha (uma cidade dentro de uma fundição morta), a estrada do cobre com o vau e o pedágio, a caravana do sal, Vessa como companheira, o Capítulo II, e — voltando — uma Pedra-Mansa que mudou.

## 1. Escopo

| Entra | Não entra |
|---|---|
| regiões, lugares, rotas, perigos em dados; viagem trecho a trecho com o mundo andando | viagem por mapa desenhado (o mapa é estático na 0.2), barco, montaria |
| lugar conhecido por ouvir falar (ou por ter ido) | região inteira visível desde o início (DD-18) |
| capítulos em dados; o Capítulo II; a carta de Pedra-Mansa; o balanço da estação | Capítulo III, camada V2 confirmada |
| caravanas, estoque que depende de chegada, preço por lugar e por escassez, pedágio, notícia que viaja com gente | segunda moeda (0.3), facções que agem sozinhas (0.5) |
| uma companheira (Vessa) com salário, limites e morte possível em área letal | mais de um companheiro; árvore de lealdade |
| combate com lados (aliados), `gradlew lutas` | habilidades novas do jogador |
| Brasa-Velha: cidade, 5 interiores, vau, 2 variantes de trecho de estrada; 19 NPCs nomeados; arcos B1–B3, `p1_taxa`, `v1_vessa`, 5 histórias, 5 notícias | Torek em pessoa (DD-15), Avel alcançado (DD-14) |
| conjuntos de atlas por região; paleta da cidade (≤ 14 cores novas) | folhas de personagem no atlas (F5, 0.3) |
| ritmo Explorador (T5), `recarregar` (T7), playtest e máquina limpa (L2, L3) | gamepad, inglês |

## 2. Conferência da arquitetura contra o código

O que `ARQUITETURA.md` §2–§6 diz e o código mostra outra coisa. **Vale o que está aqui**; registrado em `DECISIONS.md` (D-149). `ARQUITETURA.md` ganha uma nota no topo de cada seção apontando para cá (cartão R0-04).

### 2.1 Gerais
| # | Arquitetura | Código | Fica |
|---|---|---|---|
| G1 | "Save 7" em §2.5, §3.6, §4.4, §5.5 | o esquema 7 já existe (P2: `rngStreams`) | **esquema 8 = 0.2 inteira.** Nasce no R1-01 com a migração 7→8; os marcos seguintes acrescentam campos ao 8 **sempre com valor padrão quando ausente** (nenhum save de desenvolvimento quebra). Nenhum salto de esquema dentro da versão. §13 desloca: 0.3 = 9, 0.4 = 10, 0.5 = 11 |
| G2 | "campo novo no YAML" | os records são lidos pelo Jackson, que **recusa campo desconhecido**: um `location:` no `areas.yaml` antes do record apaga todas as áreas (só vira "problema" no log) | regra de todo cartão: o campo entra no record **no mesmo commit** em que aparece no YAML; mudança de tipo (lista → texto) pede deserializador próprio. Teste de fumaça do conteúdo: `ContentDb.load(content/).problems()` vazio |
| G3 | §13: "a 0.1.5 guarda três saves do esquema 6 (dia 3, 15, 31 com epílogo)" | só existe `esquema6_dia12.json` (P2) | R0-01: o orquestrador grava, do `main` de hoje, saves do **esquema 7** no dia 3, dia 15 e dia 31 com epílogo visto; mais um do esquema 6 dia 31 com epílogo, da etiqueta `v0.1.5`. O ET-06 passa a ser "6→7→8 e 7→8 carregam e continuam" |
| G4 | fluxos novos (`viagem`, `caravana:<id>`, `economia`) | num save migrado do 6, todo fluxo ainda não criado devolve o `legado` (`Fluxos.de`) | aceito: é a regra do P2. Partida nova tem fluxos próprios |
| G5 | cabeçalho de `ARQUITETURA.md` ("esquema 6", pacotes antigos) | P1 partiu `Simulation` e `EtravaGame` | `Viagem` usa `time.Avanco` e `world.TrocaDeArea`; cliente em `client.app` |

### 2.2 Mundo e viagem (§2)
| # | Arquitetura | Código | Fica |
|---|---|---|---|
| M1 | `content/world/*.yaml` | não existe; `ContentDb.list(dir, nome)` soma `nome.yaml` e `nome/*.yaml` | listas `world/regions`, `world/locations`, `world/routes`, `world/dangers` pelo mesmo `list` (nome com subpasta); `world/travel.yaml` é arquivo único |
| M2 | `areas.yaml` em `content/` | é `content/areas/areas.yaml`; `AreaEntry` sem `location` | `location` no record `AreaEntry`; a área `estrutura` é do lugar `pedra_mansa` |
| M3 | `mapPos` no lugar | hoje `mapPos` é por **área**; `TelaMapa` desenha áreas visitadas (`visitou.<areaId>`) | os dois: `mapPos` de área = mapa local da comarca (como hoje); `mapPos` de lugar = mapa da região (tela nova) |
| M4 | "lugar conhecido: não há estado novo" | já há `visitou.lugar.<NomeTexto>` e `visitou.<areaId>` | conhecido = sabe um fato de `known` **ou** visitou uma área do lugar. A migração 7→8 troca `visitou.lugar.<nome>` pelo id do lugar |
| M5 | `PlaceDiscovered` na chegada | já existe, com `place` = texto, emitido em todo `loadArea` | o evento passa a levar o **id do lugar** e sai uma vez por lugar; o novo `PlaceKnown(lugar, porFato)` sai quando um fato revela o lugar |
| M6 | `Travel` em `Command`; saída `travel: true` | `Command` é selado; `Exit` sem `travel`; troca por proximidade em `TrocaDeArea.takeExit` | `Exit.travel`; `takeExit` numa saída de viagem emite `TravelOffered` em vez de trocar de área |
| M7 | "avanço rápido em passos de 1 hora" | `Avanco.skipTime` anda em 10 min e faz o bloco de hora em `advanceTo` | a viagem chama `skipTime` por hora; o sorteio de perigo vai no bloco de hora. Nada de laço novo |
| M8 | encontro de perigo "na área `place`" | encontros são presos a uma área e ao fluxo `encontros:<area>` | `Combat.forceEncounter(encontroId)` no trecho de estrada; os encontros de perigo têm `area: trecho_estrada` e chance 0 (só saem forçados) |
| M9 | "todo efeito `interrupts`" para a viagem | só `Effect.Schedule` tem `interrupts`; encontro interrompe por `checkEncounters` | o que interrompe `skipTime` hoje (agendado com `interrupts`, ou encontro) interrompe a viagem |
| M10 | salvamento automático na chegada | o cliente já salva a cada `AreaChanged` | a chegada emite `AreaChanged`; nada no núcleo |
| M11 | `schedules:` (mapa) + `schedule: posto` (texto) | `NpcDef.schedule` é lista | `schedule:` continua lista (o conjunto `padrao`); campo novo `schedules: {conjunto: [blocos]}` e `scheduleStart: <conjunto>`. Efeito `npcSchedule` |
| M12 | validador de áreas novo | já existe o laço de saídas e pontos (`NarrativeValidator` ~603) | estender esse laço; a regra das 2 fontes de fatos é reaproveitada para lugares |

### 2.3 Capítulos (§4)
| # | Arquitetura | Código | Fica |
|---|---|---|---|
| C1 | `content/chapters.yaml`, `epilogue:` por capítulo | `ContentDb.EPILOGUE_FILE` fixo, um `EpilogueDef` | `ContentDb.chapters()` e `epilogue(capId)`; a constante sai |
| C2 | `world.endsAfterDay: 30` | o fim vem de `endDay` no `cap1.yaml` **× ritmo** (contemplativo fecha no dia 60) | **uma fonte só:** `chapters.yaml` (`endsAfterDay`), × ritmo como hoje; `endDay` sai do epílogo (com o validador recusando os dois) |
| C3 | `layers {max, v1: claim, v2: hint}` | regra fixa: camada ≤ V1 e V1 nunca `verified` | `chapters.yaml` substitui a constante. Cap. I mantém a regra de hoje (`v1: notVerified`); `claim` (mais duro) **não** entra no Cap. I — mudaria conteúdo aprovado. `hint` entra em `FactDef.Version` |
| C4 | a carta entregue por um membro da caravana com `approach` | não há efeito `approach` | a carta é um **documento** entregue na chegada da caravana ao lugar onde o jogador está ("Rede trouxe uma carta"); sem `approach` na 0.2 |
| C5 | `leftComarca` | não há comarca | `comarca` no lugar; condição `location {comarca: …}`; o jogador passa ao Cap. II ao entrar numa área de outra comarca |
| C6 | save `epilogues{cap1}`, `chapter`, `playerChapter`, `pendingLetters` | hoje `epilogue` (lista) + flag `capitulo1_encerrado` | migração 7→8: `epilogue` → `epilogues.cap1`; a flag → `chapter: cap2` |

### 2.4 Caravanas e economia (§3)
| # | Arquitetura | Código | Fica |
|---|---|---|---|
| E1 | reposição "volta ao máximo à meia-noite" | a cada `restockDays`, o que está abaixo de `min` ou acima de `max` volta a `max`; sem sorteio | `supply: local` = isso, sem mudança |
| E2 | `cargo.merchant: comerciante_posto` | o comerciante é `posto` (`comerciante_posto` é o NPC); `entreposto_sal` não existe | `merchant: posto`; o validador recusa id de NPC onde se espera comerciante |
| E3 | carga por marca | estoque por item (`Entry(item, min, max)`) | a carga repõe os `Entry` do comerciante cujo item tem a marca, até `max` × fração da carga que chegou |
| E4 | `priceMods` "por região" | é **global** (marca/categoria → fator) | duas camadas: a global continua (o efeito `priceMod`, decisão política) × a do lugar (nova). Migração: a global fica como está |
| E5 | escassez com `estoqueNormal` | não existe | `estoqueNormal = Entry.max`; `k` por marca em `content/economy.yaml` (padrão 0). **A escassez vale para compra e venda**, senão abre lucro de ida e volta |
| E6 | `lastSupplyDay` | o campo é `lastRestockDay` | `lastRestockDay` serve aos dois tipos |
| E7 | pedágio com "flag com prazo" | `setFlag` é booleano | `setVar pedagio_pago_ate_dia` + condição `var` (já existem) |
| E8 | rumor na chegada "pela regra que já existe" | a troca exige mesma área e distância < `GROUP_RANGE` | na chegada, cada membro entra na agenda do lugar **com posição** (snap no ponto do bloco), senão o ET-08 não acontece |
| E9 | trabalho `guarda_de_caravana` | trabalhos têm horas fixas | `JobDef.hours: trecho` (as horas vêm da viagem) |
| E10 | eventos `Caravan*`, fato `caravana_foi_roubada` | não existem | entram no `SimEvent` selado e no conteúdo (`spreads: true`) |

### 2.5 Grupo e combate (§5, §6)
| # | Arquitetura | Código | Fica |
|---|---|---|---|
| A1 | ficha de aliado nova (`damage: [6, 11]`, `cooldown`) | `EnemyDef` usa `damage` escalar, `attackTime`, `flee`, `skill` | **uma fórmula só:** a ficha de aliado é o mesmo formato de `EnemyDef` (com `skill`) + `downs` |
| A2 | `graceDays: 2` e `leaves` com `min: 3` | — | um número só: vai embora no 3º dia sem pagar |
| A3 | "segue pela navegação" | NPC só anda por agenda; troca de área, `skipTime`, derrota e a atualização de 10 min **devolvem todo NPC à agenda** | um predicado único `world.noGrupo(npc)` respeitado em `Agendas`, `TrocaDeArea`, `Avanco` e na derrota; seguir anda na velocidade do jogador |
| A4 | `witnesses: true` | `Story.deed` exige mesma área e < 10 m | quem está no grupo vê sem o filtro de distância (se acordado) |
| A5 | combate com lados | ~15 pontos de `Combat` assumem que o alvo é o jogador; vida e fôlego só do jogador | `EnemyState.alvo` (salvo); `dist(e, alvo(e))`; o que é de aliado mora em `combat/Aliados.java`; `Combat` não passa de ~900 linhas |
| A6 | `gradlew lutas` | não existe; não há linha de base do MVP | **antes** de mexer no combate: `tools/Lutas.java` mede o MVP (R4-01). Toda mudança de combate compara com essa linha |
| A7 | ET-05 com viagem | a viagem é do R1; a caravana do R3 | ET-05a (áreas, luta, salário, ir embora) fecha o R4; ET-05b (viagem e caravana com ela) fecha no R7 |
| A8 | presença: validador | `ArcDef` sem `presence` | `presence: {nome, ids: [...]}`: os ids não podem falar nem ser sujeito de `learn` com certeza `witnessed` |
| A9 | `interpretations` por facção | o campo existe e ninguém lê | fica para quando o conteúdo do R6 pedir (PRD 20.2); se pedir, é cartão do R6 |

## 3. Marcos

| Marco | Cartões | Pronto quando | Parada |
|---|---|---|---|
| **R0** Portões | R0-01 a R0-04 | DD-10 a DD-21 respondidos ou no padrão; saves de exemplo gravados; prancha de estilo de Brasa-Velha aprovada; `ARQUITETURA.md` com as notas | **sim** ([trava] DD-10, DD-13) |
| **R1** Mundo em regiões e viagem | R1-01 a R1-12 | ET-01, ET-02, ET-06, ET-07 (parte do mundo); `verificar` verde; crônicas de referência sem mudança | sim |
| **R2** Fatia de Brasa-Velha | R2-01 a R2-07 (R2-08 condicional) | **ET-09: o diretor aprova** a fatia (dia e noite) | **sim** ([trava]) |
| **R3** Caravanas e economia | R3-01 a R3-07 | ET-04, ET-08 | sim |
| **R4** Companheira | R4-01 a R4-08 (R4-04 em a/b) | ET-05a, ET-16 | sim |
| **R5** Arte em massa | escritos ao abrir | VT-04 a VT-07 da cultura; nada provisório | sim |
| **R6** Conteúdo | escritos ao abrir (espinhas por NPC) | ET-03, ET-07, ET-11, ET-14, ET-15; **o diretor lê a camada A** | **sim** ([trava]) |
| **R7** Integração e ritmo | escritos ao abrir | ET-03 com distribuição, ET-05b, ET-10 | sim |
| **R8** Polimento e 0.2.0 | escritos ao abrir | ET-12, ET-13, L2, L3, `distWin` | sim (fim da versão) |

Cartões: `R0.md`, `R1.md`, `R2.md`, `R3.md`, `R4.md` nesta pasta. R5 a R8 aqui, na §6, com contrato resumido: o que se aprende no R1–R4 muda os cartões deles ("detalhe decrescente", `README.md`).

## 4. Ondas previstas

Arquivos de junção desta versão (só o orquestrador mexe, na junção): `content/props.yaml`, `SaveGame.java`, `Rules.java`, `Condition.java`, `Effect.java`, `Command.java`, `SimEvent.java`, `ContentDb.java`, `content/areas/areas.yaml`, `content/facts.yaml` (até virar pasta). **Quem precisa de um tipo novo nesses arquivos entrega o tipo no cartão "vocabulário" da onda** (R1-02, R3-01, R4-02), que anda antes dos outros.

| Onda | Núcleo | Cliente / ferramentas | Arte |
|---|---|---|---|
| R0 | — | — | R0-03 prancha (orquestrador + Dreamina) |
| R1-a | R1-01 save 8 | R1-11 `recarregar` · R4-01 `lutas` (linha de base; não depende de nada) | R2-01 rampas e STYLE (depois do ok da prancha) |
| R1-b | R1-02 vocabulário e dados do mundo | — | R2-02 kit de construção |
| R1-c | R1-03 lugar conhecido · R1-04 agendas por lugar | — | R2-02b quatro construções · R2-03 a Velha · R2-04 chão |
| R1-d | R1-05 viagem | R1-07 tela de viagem (contra o evento do R1-02) | R2-05 quatro pessoas |
| R1-e | R1-06 capítulos · R1-10 ritmo Explorador | R1-08 mapa da região | R2-06 mapa da fatia |
| R1-f | R1-12 validador por capítulo | R1-09 rota de teste e fumaça com viagem | R2-07 capturas → **parada R2** |
| R3-a | R3-01 vocabulário e máquina | — | (R5 só depois do ok do R2) |
| R3-b | R3-02 preço e estoque · R3-04 pedágio | R3-07 cliente das caravanas | |
| R3-c | R3-03 notícia que viaja · R3-06 carta | — | |
| R3-d | R3-05 ir com a caravana | — | |
| R4-a | R4-02 vocabulário do grupo | — | |
| R4-b | R4-03 seguir | R4-07 cliente | |
| R4-c | R4-04a alvo por inimigo (sem mudar resultado) · R4-06 salário e limites | — | |
| R4-d | R4-04b aliados | — | |
| R4-e | R4-05 queda, morte, arrastar · R4-08 calibragem | — | |

**R2-08 (conjuntos de atlas) é condicional:** na 0.2 só há uma região de arte (`ferrugem`: Pedra-Mansa e Brasa-Velha), então nada troca de conjunto e o ET-12 "troca de região" não tem o que medir. O R2 só **mede** as páginas; se `comum` + `ferrugem` passar de 8 depois do R5, o R2-08 entra no R5; senão vai para a 0.3 (Caldris, o segundo conjunto). O R2-08 mexe em `core-sim/.../content/AssetManifest` (o campo `set`): é infraestrutura de asset, não simulação — exceção aceita à regra "o `core-sim` não muda por arte".

**Props novos** vão em `content/props/ferrugem_cidade.yaml` (a pasta do P2-06); `content/props.yaml` entra na lista de arquivos de junção. **Gente** fica no conjunto `comum` (`tools/blender/personagens/`), não em `ferrugem_cidade/`. **Mina** fica fora do R2-05 até o DD-13.

R1 (código) e R2 (arte) andam juntos: não tocam o mesmo arquivo, exceto o manifesto (gerado) e `areas.yaml` (R2-06 entrega a área como `content/_entrada/R2-06_areas.yaml`; o orquestrador cola na junção).

## 5. Testes de aceitação

| ID | Critério | Comando | Marco |
|---|---|---|---|
| ET-01 | viajar processa tudo o que aconteceria no intervalo; o mundo anda durante a viagem | `ViagemTest`: a crônica de 12 h de viagem = a de 12 h de `fastForward` (mesma semente, sem encontro) | R1 |
| ET-02 | só se viaja para lugar conhecido; aprender o fato revela o lugar | `LugarConhecidoTest` | R1 |
| ET-03 | 60 dias sem o jogador, 20 sementes: todo arco novo chega a um desfecho; as crônicas de referência do Cap. I não mudam | `gradlew :tools:desfechos -Pdias=60 -Psementes=20` + `ReferenciaTest` | R6, R7 |
| ET-04 | caravana roubada duas vezes → sal < 30 % e preço ≥ 1,6×; rota protegida → assalto perto de um quarto em 200 viagens | `CaravanaTest` | R3 |
| ET-05a | Vessa entra, segue por 3 áreas, luta, é paga, deixa de ser paga, vai embora; salvar e carregar em cada passo dá o mesmo hash | `GrupoTest` | R4 |
| ET-05b | o mesmo com uma viagem a pé e uma com a caravana | `GrupoTest` | R7 |
| ET-06 | saves 6 (dia 12; dia 31 com epílogo) e 7 (dias 3, 15, 31) carregam no 8 e continuam 3 dias | `MigracaoTest` | R1 |
| ET-07 | validador: toda área tem lugar, rotas ligam saídas de viagem, grafo conexo, 2 fontes por lugar, camadas por capítulo, presença | `ContentValidatorTest` com conteúdo quebrado por regra | R1, R6 |
| ET-08 | notícia não chega antes de quem a leva; ≥ 3 moradores sabem até 2 dias depois | `NoticiaTest` | R3 |
| ET-09 | **portão visual de Brasa-Velha (diretor)** | capturas `r2_fatia` (dia, entardecer, noite; zoom 1 e 3) | R2 |
| ET-10 | sair no dia ~12, viver 20 dias fora, voltar: a vila mudou e comenta a ausência | roteiro do jogador automático + leitura do orquestrador | R7 |
| ET-11 | tom: ≥ 2 desfechos padrão leves; no máximo metade trágica | `desfechos` (seção Tom) | R6 |
| ET-12 | ≥ 60 FPS; textura medida; troca de região ≤ 3 s **só se o R2-08 entrar na 0.2** | `--bench`, log da troca de conjunto | R8 |
| ET-13 | sessão de 3 h sem queda | jogador automático 3 h + uma pessoa | R8 |
| ET-14 | contagens de `NARRATIVA.md` §2.9 | `gradlew :tools:relatorio` com `content/metas.yaml` | R6 |
| ET-15 | nenhum arco exige vencer luta | validador (arco com saída só por `enemyDefeated` é erro) | R6 |
| ET-16 | 200 lutas por configuração dentro das metas (`ARQUITETURA.md` §5.3) | `gradlew :tools:lutas` | R4 |

**Portão de toda junção:** `gradlew verificar`. As crônicas de referência do Capítulo I **não mudam em nenhum cartão do R1 ao R4** (o conteúdo novo entra no R6 e usa fluxos próprios). Mudou → defeito, a não ser que o cartão diga por quê.

## 6. R5 a R8 (contrato resumido)

**R5 — Arte em massa** (depois do ok do R2). Por família, um agente por pasta de `tools/blender/ferrugem_cidade/`: construções restantes da cidade (fornos 1–12, casa da Rota, casa dos fornos, Cadinho, entreposto, casa do prático, paliçada de trilho), 5 interiores, 19 pessoas (as 4 da fatia já existem), objetos de forno e de escória, itens novos (~25 ícones), as 2 variantes do trecho de estrada e o vau com a ponte caída, retratos dos 7 de camada A (Dreamina, teto DD-20), o mapa da região (ilustração). Aceitação por família: prancha conferida contra a fatia (`prancha_geral.py`) + capturas no jogo; VT-04 a VT-07. Conjunto `ferrugem` ≤ 6 páginas com o `comum`.

**R6 — Conteúdo.** O orquestrador escreve a espinha por NPC (`ORQUESTRACAO.md` §7) a partir de `NARRATIVA.md` §2.3–§2.7; agentes de conteúdo escrevem fala por NPC (A) ou grupo de 3–4 (B). Fatos em `content/facts/<arco>.yaml` (P2-06). Arcos B1–B3, `p1_taxa`, `v1_vessa`, 5 histórias, 5 notícias de fora, ~110 fatos, ~45 conversas ambientes, 10 documentos, 4 trabalhos, 2 inimigos, 3 comerciantes, 20 fragmentos de balanço, a versão `letter:` de cada fragmento do Cap. I, e as reações de Pedra-Mansa. `content/metas.yaml` com a §2.9. **Parada: o diretor lê os 7 de camada A** pelo `gradlew roteiro`.

**R7 — Integração e ritmo.** 60 dias em 20 sementes (ET-03 com a distribuição de desfechos); o jogador automático aprende a viajar (política `viajante`); ET-05b; ET-10 por roteiro; consequências entre os dois lugares conferidas pela crônica.

**R8 — Polimento e 0.2.0.** Bench com as duas regiões (ET-12); sessão de 3 h (ET-13); capturas `r8` de todas as áreas novas; L2 (roteiro de playtest para 3–5 pessoas) e L3 (máquina sem Java; GTX 1050/Iris Xe se houver); `version = "0.2.0"`; `distWin`.

## 7. Orçamento

| Item | Teto |
|---|---|
| Cartões de código R1–R4 | 35, cada um ≤ ~400 linhas |
| Agentes por onda | 3 a 4 |
| Dreamina na versão | 1.200 créditos (DD-20); prancha do R0 ≤ 150 |
| Cores novas | 14 (`ARQUITETURA.md` §12) |
| Páginas de atlas | `comum` + `ferrugem` ≤ 8 (aviso acima de 6) |
| Desempenho | ≥ 60 FPS em 1080p na vila e em Brasa-Velha; troca de região ≤ 3 s |

## 8. Ordem de corte

Se a versão atrasar, sai primeiro: o balanço da estação (fica só o do Cap. I), depois `p1_taxa`, depois uma das cinco histórias, depois a segunda variante do trecho de estrada, depois o ritmo Explorador (vira 0.3). **Não saem nunca:** a viagem com o mundo andando, a carta de Pedra-Mansa, a caravana que leva notícia, Vessa, o portão visual.

## 9. Riscos desta versão

| # | Risco | Mitigação |
|---|---|---|
| RR1 | campo novo no YAML apaga o arquivo inteiro sem erro visível (G2) | regra de cartão + teste que exige `problems()` vazio no conteúdo real |
| RR2 | seguir a companheira brigando com as agendas (A3): ela "teletransporta para casa" | predicado único `noGrupo`; teste que atravessa troca de área, sono, espera e derrota |
| RR3 | combate com lados desequilibra o MVP | linha de base do `lutas` antes; sozinho, os números não podem mudar mais de 5 pontos |
| RR4 | conteúdo novo muda o Capítulo I | fluxos por arco (P2); `ReferenciaTest` em toda junção |
| RR5 | Brasa-Velha "Pedra-Mansa de outra cor" | prancha (R0-03) e fatia (R2) antes de qualquer massa |
| RR6 | a notícia chega antes de quem a leva | ET-08; troca de rumor exige posição na chegada (E8) |
| RR7 | atlas estoura 8 páginas | conjuntos por região (R2-08) antes da arte em massa |
| RR8 | texto em volume, agentes menores | espinha do orquestrador; `roteiro`; o diretor lê a camada A |
