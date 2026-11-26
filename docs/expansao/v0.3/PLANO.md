# Versão 0.3 — Segunda origem (Fase F)

Escrito em 2026-11-26 pelo orquestrador, a partir de `ROTEIRO.md` §5, `NARRATIVA.md` §3 e §6, `ARQUITETURA.md` §7, §8, §11–§13, `TRILHAS.md` T1–T4, `GANCHOS.md` e `DECISOES-DO-DIRETOR.md` §3. Plano **enxuto de propósito** (D-172: tokens contados): sem conferência em três leituras contra o código; cada marco confere o seu pedaço ao abrir.

**A frase:** "Outra vida, o mesmo mundo, no mesmo mês."
**O que o jogador vê:** no novo jogo, escolhe entre o aprendiz de Pedra-Mansa e um operário de Fornal (Caldris). Fornal é cidade em níveis — o Fundo, o Meio, o Alto visto de longe —, com rua cheia, turno com cota, aluguel por semana e uma moeda própria. A ferrovia que em Pedra-Mansa é rumor aqui é assembleia e greve. O aprendiz continua existindo em Pedra-Mansa quando se joga o operário.

## 1. Escopo

| Entra | Não entra |
|---|---|
| pacote de origem (sprite, retrato, início, Cap. I próprio, `standIn`); tela de novo jogo com escolha | a terceira origem em diante |
| Fornal: o Fundo e o Meio jogáveis, o Alto só de longe; níveis ligados por escada (DD-34) | altura de verdade, elevador, câmera vertical |
| segunda cultura visual (Caldris: tijolo escuro, ferro, latão, gás), ≤ 22 cores novas | vapor animado em grande escala, trem andando |
| multidão: figurantes de fluxo (camada D), 40–60 na tela; folhas de personagem no atlas | multidão com memória ou testemunho detalhado |
| conjuntos de atlas por região (`comum` + região) | dois bytes por pixel |
| turno com cota e multa; aluguel e despejo (T3); moeda de Caldris e câmbio; reputação por grupo (turno, sindicato, companhia, guarda) | propriedade comprada, encomendas (0.5) |
| durabilidade, conserto e 12 receitas (T4) | árvore de ofício, mestres (0.4) |
| conversa de grupo e encenação simples (T2): a assembleia | cinemática, câmera de cena |
| clima por região e calendário com meses da cultura (T1) | estações com mudança de arte |
| correio: notícia entre regiões com atraso e portador | caravana direta Ferrugem ↔ Caldris |
| arcos C1 a prensa, C2 o irmão transferido, C3 o traçado; menores 10, 20, 25 e ≥ 2 leves novos; Mara Voss só como assinatura | Mara em pessoa; V2 confirmado |

## 2. Marcos

| Marco | Nome | Pronto quando | Paradas |
|---|---|---|---|
| **F0** | Abertura | DD-30 a DD-35 respondidas; prancha de estilo de Caldris; saves de exemplo do esquema 8 | **DD-32 [trava]: portão visual da prancha** |
| **F1** | Origens no motor | save 9 (`origin`, moedas, notícia em trânsito); `OriginDef` com sprite/retrato/início/capítulo/`standIn`; tela de novo jogo; moeda de Caldris e câmbio; correio (`world/news.yaml`); o aprendiz como NPC comum quando se joga outra origem. Pedra-Mansa joga igual (crônicas de referência com todo evento igual) | fim do marco |
| **F2** | A fatia de Fornal | rampas e `STYLE` de Caldris; kit de construção próprio; um quarteirão do Fundo com 4 pessoas; capturas lado a lado com Brasa-Velha | **portão visual (diretor)** antes de arte em massa |
| **F3** | Multidão e atlas | conjuntos de atlas (`comum` + região) com troca na tela de viagem; folhas de personagem no atlas `comum`; `content/crowds.yaml` e figurantes de fluxo; 60 figurantes + 20 NPCs ≥ 60 FPS em 1080p | fim do marco |
| **F4** | Sistemas da origem | turno com cota e multa; aluguel e despejo; reputação por grupo; durabilidade, conserto, receitas; conversa de grupo e encenação | fim do marco |
| **F5** | Fornal inteira | o Fundo e o Meio completos, interiores (quarto alugado, fábrica, assembleia, bar), o Alto como fundo; escadas entre níveis; NPCs com agenda de turno | fim do marco |
| **F6** | Conteúdo | Cap. I de Fornal; C1, C2, C3; menores e leves; falas, documentos, notícias; Mara como assinatura | fim do marco |
| **F7** | Clima, calendário e integração | clima por região; meses da cultura no HUD; a história de Nalia chega a Fornal torta; a agrimensora sai de Fornal e aparece em Pedra-Mansa; desfechos dos dois capítulos convivem | fim do marco |
| **F8** | Polimento e 0.3.0 | retratos próprios, capturas `f8`, `PLAYTEST` atualizado, `version = "0.3.0"`, `distWin` | **fim de versão** |

## 3. Testes de aceitação (FT)

| ID | Critério |
|---|---|
| FT-01 | novo jogo como operário começa em Fornal com sprite, retrato, moeda e Cap. I próprios |
| FT-02 | jogando o operário, o aprendiz existe em Pedra-Mansa, trabalha na oficina e não age nos arcos (desfecho padrão) |
| FT-03 | as crônicas de referência do Cap. I de Pedra-Mansa não mudam |
| FT-04 | save 8 carrega no 9 e continua (saves de exemplo do F0) |
| FT-05 | notícia `spread: wide` chega à outra região depois do atraso, por portador, na versão da facção dele |
| FT-06 | 60 dias sem o jogador, 20 sementes (`gradlew desfechos`): C1–C3 chegam a desfecho; ≥ 2 leves; no máximo metade trágica |
| FT-07 | o operário que não paga o aluguel é despejado no dia certo, sem o jogador estar lá |
| FT-08 | 60 figurantes + 20 NPCs ≥ 60 FPS (bench 1080p, o que já existe) |
| FT-09 | validador: cores por cultura dentro do teto; origem completa; correio ligando regiões existentes |
| FT-10 | **portão visual de Caldris (diretor)** |
| FT-11 | nenhum arco exige vencer luta |
| FT-12 | a assembleia roda inteira sem o jogador e de novo com ele interrompendo |

**Fora, por decisão (D-172):** sessão automática de horas, robô novo ou ampliado, rodadas de teste repetidas. O portão de cada marco é o `gradlew verificar` que já existe, mais olhar as capturas. A sessão humana longa fica com o playtest.

## 4. Orçamento

- **Dreamina:** prancha de estilo ~150; retratos (operário + ~14 nomeados) ~450; ilustração da origem na tela de novo jogo ~60; mapa da região ~120. **Teto da versão: 900.**
- **Paleta:** ≤ 22 cores novas (`ARQUITETURA.md` §12); hoje 100 em uso.
- **Agentes:** cartões pequenos, um por agente, como na 0.2; o orquestrador confere com o `etrava-verificador` só os comandos de aceitação.

## 5. Ordem de corte (se faltar fôlego)
1. Receitas (T4) ficam em 6 em vez de 12; conserto fica.
2. O Alto sai (só o Fundo e o Meio).
3. Clima só em Fornal.
4. Encenação (T2) sem `olhar`; a assembleia segue como conversa de grupo.

Nunca se corta: escolha de origem, `standIn`, crônicas de Pedra-Mansa iguais, o portão visual.

## 6. Riscos
- **Caldris parecer Brasa-Velha pintada de outra cor** (RE3): prancha antes, kit próprio, portão no F2.
- **Atlas não caber:** o F3 vem antes da arte em massa do F5.
- **Multidão pesar no desenho:** folhas no atlas antes dos figurantes (mesmo marco, nessa ordem).
- **Capítulo I duplicado divergir do de Pedra-Mansa:** capítulos já são dado (R1-06); o F1 só aponta a origem para o seu.

## 7. Cartões do F0

### F0-01 — Decisões do diretor da 0.3
- **Quem:** orquestrador. Registrar em `DECISIONS.md` as respostas de DD-30 a DD-35 (padrões em `DECISOES-DO-DIRETOR.md` §3). DD-32 só depois da prancha.

### F0-02 — Saves de exemplo do esquema 8
- **Quem:** orquestrador. Da etiqueta `v0.2.0`: dia 3, dia 15 com Vessa no grupo e dia 35 fora da comarca, em `core-sim/src/test/resources/saves/`. Base do FT-04.

### F0-03 — Prancha de estilo de Caldris
- **Quem:** orquestrador (como o R0-03). Referências na Dreamina (teto 150 créditos): rua do Fundo, fachada de fábrica, interior de quarto alugado, operário e operária. Rampas propostas (≤ 22 cores) em `docs/visual/caldris/PRANCHA.md` e uma prancha isométrica de duas construções e uma rua, ao lado de Brasa-Velha e de Pedra-Mansa na mesma escala.
- **Aceitação:** a prancha mostra a diferença de Brasa-Velha a olho (material, escala, luz de gás); contagem de cores; créditos gastos.
- **Para:** DD-32, portão visual do diretor.

### F0-04 — Cartões do F1
- **Quem:** orquestrador, depois do ok deste plano: `v0.3/F1.md` no formato de `modelos/CARTAO.md`.
