# Fase P — Fundação (versão 0.1.5)

Escrito em 2026-11-20 pelo orquestrador, a partir de `ROTEIRO.md` §2–§3 e `ARQUITETURA.md` §1, conferido contra o código do dia (commit `8191a6f`, `gradlew build` verde).

**A frase:** "O que existe fica fácil de mexer sem quebrar."
**O que o jogador vê:** só a tela de créditos. O resto é para quem trabalha no jogo.

## 1. Escopo

| Entra | Não entra |
|---|---|
| versão 0.1.5, tela de créditos, etiqueta `v0.1.5` no git | qualquer conteúdo, arte ou mecânica nova |
| pendências pequenas da Fase V (captura `campo_1200`, folga do VT-03, cópia de trabalho travada) | as pendências que pedem uma pessoa jogando (cursores, 3 h de sessão) |
| `EtravaGame` e `Simulation` partidos (sem mudar comportamento) | refatorar outras classes "já que estamos aqui" |
| crônicas de referência, fluxos de sorteio, save 7 | qualquer sistema da 0.2 (regiões, viagem, caravanas) |
| `gradlew verificar`, fumaça do cliente, conteúdo em pastas | |
| `gradlew roteiro`, `relatorio`, `desfechos` | |

## 2. Conferência da arquitetura contra o código

O que `ARQUITETURA.md` §1 diz e o código mostra outra coisa. Corrigido aqui; registrado em `DECISIONS.md` (D-143).

| # | Arquitetura | Código | Fica |
|---|---|---|---|
| 1 | P1 provado pelo "mesmo `stateHash` final" do jogador automático (`--bot=120 --vel=4`) em 5 sementes | o `Bot` usa `java.util.Random` e o passo de cada quadro (`dt`): o estado final depende da velocidade da máquina, não só da semente | **núcleo:** crônicas de referência (headless, determinísticas). **Cliente:** comparação pixel a pixel do roteiro de capturas `v8` antes e depois, mais `at16`, `vt01` e `vt03` |
| 2 | crônicas de referência (§1.4) são da P2 | a P1 precisa delas para provar que não mudou nada | as crônicas passam para o **P1-00**, com o gerador único de hoje; o P2 as regrava de propósito ao separar os fluxos, com o diff no commit |
| 3 | `knowledge.Rumores` sai de `Simulation` | a troca de rumores está em `Story.spreadRumors/tell` (`story/Story.java` 357–398) | `Rumores` sai de `Story`; `Caderno` (conhecimento do jogador) fica para quando a 0.2 precisar: hoje é `Story.learn`, 25 linhas |
| 4 | fluxo `combate` "só existe com o jogador presente" | `Combat.java` 202 sorteia encontros com o mesmo `rng` | encontros usam `encontros:<area>`; acerto e dano usam `combate` |
| 5 | fluxo `derrota` não listado | `Simulation.defeat` sorteia as horas desacordado (689) | fluxo `derrota` |
| 6 | fluxo `trabalho` não listado | `Economy.java` 487 sorteia fofoca do trabalho | fluxo `trabalho` |
| 7 | comando de console `visitar tudo` | não existe | criado no P2-04 |

## 3. Marcos

| Marco | Cartões | Pronto quando | Parada |
|---|---|---|---|
| **P0** Entrega da 0.1.5 | P0-01 a P0-05 | `gradlew build` verde; créditos no menu e depois do epílogo; captura `campo_1200` certa; etiqueta `v0.1.5` | sim |
| **P1** Monólitos | P1-00 a P1-12 | `EtravaGame` ≤ 800 linhas, `Simulation` ≤ 600; crônicas de referência idênticas; capturas `v8` idênticas; `at16`, `vt01`, `vt03` passam | sim |
| **P2** Rede de segurança | P2-01 a P2-06 | teste de independência passa (20 sementes); save 6 carrega; `gradlew verificar` verde | sim |
| **P3** Ferramentas de leitura | P3-01 a P3-03 | `build/roteiro/avel.md` legível; `build/relatorio/conteudo.md` sem nome fora do glossário; matriz de desfechos de 50 sementes | sim (fim da fase) |

Cartões: `P0.md`, `P1.md`, `P2.md`, `P3.md` nesta pasta. Estado: `../QUADRO.md`.

## 4. Ondas previstas

`EtravaGame.java` e `Simulation.java` são um arquivo cada: **dois cartões que partem o mesmo arquivo nunca andam juntos**. Por isso a P1 anda em fila dupla — um cartão de cliente e um de núcleo por onda.

| Onda | Cliente (`game-client`) | Núcleo (`core-sim`) | Outro |
|---|---|---|---|
| P0-a | P0-03 créditos (tela) | — | P0-02 créditos (dado + validador), P0-04 `tp` da captura |
| P0-b | — | — | P0-01 versão, P0-05 VT-03 (orquestrador) |
| P1-a | P1-01 `Contexto` + `ComandosDeConsole` | P1-00 crônicas de referência | P1-00b comparador de capturas |
| P1-b | P1-02 `Automatico` | P1-07 `AcoesDoJogador` | |
| P1-c | P1-03 `Apresentador` | P1-08 `TrocaDeArea` | |
| P1-d | P1-04 `Som` + P1-05 `Atores`¹ | P1-09 `Avanco` | |
| P1-e | P1-06 `Entrada` | P1-10 `Agendas` | |
| P1-f | P1-12 `Sessao` (o que sobrou) | P1-11 `Rumores` (sai de `Story`) | |
| P2-a | — | P2-01 fluxos | P2-06 conteúdo em pastas² |
| P2-b | P2-04 `visitar tudo` + fumaça | P2-02 save 7 | |
| P2-c | — | P2-03 teste de independência | P2-05 `verificar` |
| P3-a | — | — | P3-01, P3-02, P3-03 |

¹ Na mesma onda só se o P1-04 voltar antes de o P1-05 começar; senão, em ondas seguidas.
² O P2-06 mexe em `ContentDb` e no validador; o P2-01 não: andam juntos.

## 5. Testes de aceitação da fase

| ID | Critério | Comando |
|---|---|---|
| PT-01 | build, testes, cobertura ≥ 70% e validador | `gradlew build` |
| PT-02 | crônicas de referência idênticas depois de cada cartão da P1 | `gradlew :core-sim:test --tests "*ReferenciaTest*"` |
| PT-03 | capturas do roteiro `v8` idênticas pixel a pixel depois de cada cartão de cliente da P1 | `python tools/revisao/comparar_capturas.py build/p1/antes build/p1/depois` |
| PT-04 | um arco de teste que sorteia 100 vezes não muda o desfecho de `a1_nalia` em 20 sementes | `gradlew :core-sim:test --tests "*FluxosTest*"` |
| PT-05 | save de exemplo do esquema 6 carrega e continua 3 dias sem erro | `gradlew :core-sim:test --tests "*MigracaoTest*"` |
| PT-06 | `gradlew verificar` verde | `gradlew verificar` |
| PT-07 | créditos visíveis no menu e depois do epílogo; todo autor CC BY do manifesto está nos créditos | captura `p0_creditos` aberta; validador |
| PT-08 | o diretor lê um NPC inteiro num arquivo | `gradlew roteiro -Pnpc=avel` |

## 6. Orçamento

| Medida | Antes (V8) | Teto na 0.1.5 |
|---|---|---|
| Festa à noite, 1280×720 | 428 FPS | sem queda acima de 5% (a fase não mexe em desenho) |
| Abertura do `Etrava.exe` | ~2,5 s | igual |
| ZIP | 155 MB | +1 MB |

## 7. Ordem de corte

Se a fase atrasar, sai primeiro: P3-03 (`desfechos`), depois P2-06 (pastas, adiável até o primeiro cartão de conteúdo da 0.2), depois P1-11 (`Rumores`). Não saem nunca: P1-00 (crônicas), P2-01 a P2-03 (fluxos e save) e P2-05 (`verificar`) — são a razão da fase.

## 8. Riscos

| # | Risco | Mitigação |
|---|---|---|
| PR1 | as capturas `v8` não serem determinísticas (partícula, vento, brasas do menu) | o P1-00b roda o roteiro duas vezes sem mudar nada; o que variar entra numa lista de cenas ignoradas, escrita no próprio script com o motivo |
| PR2 | partir `EtravaGame` muda a ordem de chamadas em `render()` e o desenho sai diferente | o contrato de cada cartão de cliente manda manter `render()` chamando na mesma ordem; PT-03 pega |
| PR3 | o agente "melhora" a lógica ao mover | Não fazer: "mover, não reescrever"; diff de mover revisado com `git diff --color-moved` |
| PR4 | separar fluxos muda a crônica de todas as sementes | esperado e registrado: P2-01 regrava a referência e o diff vai no commit; daí em diante PT-02 vale para tudo |
| PR5 | migração 6 → 7 perde estado | save de exemplo do esquema 6 em `core-sim/src/test/resources/saves/` gravado **antes** do P2-02 (passo 1 do cartão) |
