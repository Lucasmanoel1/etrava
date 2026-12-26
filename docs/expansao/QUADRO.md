# QUADRO — estado do plano e do trabalho

Atualizado em 2026-12-25. **Demo: etapas 1 a 8 aprovadas; 9 e 10 esperam gente jogando e outro PC** (D-212, D-213); 24 achados de dois agentes estreantes corrigidos (D-231). **Nome novo: Dívida de Sal** (D-232). Planos a aprovar: `demo/FECHAMENTO.md`, `demo/FORNAL-GRANDE.md`, `v0.5/PLANO.md` (D-233). **0.3.5 etiquetada** (D-198); **0.4 aberta** (`v0.4/PLANO.md`); S0 feito; **S1 aprovado** (D-199); **S2 aprovado** (D-200); **plano da demo em 10 etapas** (`demo/PLANO.md`, D-201); **etapa 1 (S3) no portão visual** (D-202). **F6+F7 aprovados** (D-188). **F8 aberto** (2026-12-15, `v0.3/F8.md`); **F8 na parada de fim de versão** (0.3.0 pronta, falta o ok do diretor para a etiqueta). **R1 fechado** (D-153). **R2 fechado** (ET-09 aprovado, D-155). **R3 fechado** (D-156, aprovado D-157). **R4 fechado** (D-158, aprovado D-159). **R5 aberto** (2026-11-23, cartões em `v0.2/R5.md`); **R5 na parada** (2026-11-24), **aprovado** (D-163). **R6 aberto** (2026-11-24); **aprovado** (D-168). **R7 aberto** (2026-11-25, cartões em `v0.2/R7.md`); **R7 na parada** (2026-11-25), **aprovado** (D-170). **R8 aberto** (2026-11-25, cartões em `v0.2/R8.md`); **R8 na parada** (2026-11-26), **aprovado** (D-172): **0.2.0 fechada**. **0.3 aberta** (2026-11-26, `v0.3/PLANO.md`, a aprovar; D-173). **F1 na parada** (2026-11-27, D-175), **aprovado** (D-176). **F2 aberto** (2026-11-28, cartões em `v0.3/F2.md`); **F2 na parada** (2026-11-28, D-177), **aprovado** (D-178). **F3 aberto** (2026-11-28, `v0.3/F3.md`); **F3 na parada** (2026-11-28, D-179). Fase P concluída; R0 fechado (D-150, D-151).

## O que está escrito

| Documento | Estado |
|---|---|
| `README.md`, `ROTEIRO.md`, `ORQUESTRACAO.md` | prontos |
| `ARQUITETURA.md` (fundação, regiões, viagem, caravanas, capítulos, companheira, origens, multidão, sobrenatural, política, atlas, paleta, save) | pronto |
| `NARRATIVA.md` (0.2 inteira; 0.3 a 0.5 em esboço; calendário; glossário) | pronto, **a aprovar** |
| `DECISOES-DO-DIRETOR.md` | pronto |
| `modelos/CARTAO.md`, `modelos/CONFERENCIA.md` | prontos |

## O que já foi escrito para executar

| Item | Estado |
|---|---|
| `fase-p/PLANO.md` (escopo, conferência da arquitetura contra o código, ondas, PT-01 a PT-08, ordem de corte) | pronto (2026-11-20), **a aprovar** |
| `fase-p/P0.md` a `P3.md` (27 cartões) | prontos, **a aprovar** |
| Agentes em `.claude/agents/etrava-*.md` (código, conteúdo, arte, mapa, mecânico, verificador; o orquestrador é a sessão principal) | prontos |
| Cartões da Fase P | **aprovados** pelo diretor em 2026-11-20 |
| `LACUNAS.md`, `CRONOLOGIA.md`, `GANCHOS.md`, `TRILHAS.md`, `v0.6-a-v1.0.md` (o caminho inteiro, relido contra PS, lore e PRD) | prontos (2026-11-20), **a aprovar** (DD-60 a DD-67) |

## O que falta escrever

1. ~~`v0.2/PLANO.md` e os cartões de R0 a R4~~ — escritos em 2026-11-21 (D-149). Cartões de R5 a R8: ao abrir cada marco (contrato resumido em `v0.2/PLANO.md` §6).
2. `v0.3/PLANO.md`, `v0.4/PLANO.md`, `v0.5/PLANO.md` e os planos da 0.6 em diante: só ao abrir cada versão, a partir de `v0.6-a-v1.0.md`, `CRONOLOGIA.md` e `GANCHOS.md`.

### Testes de aceitação da 0.2 (resumo, para o `v0.2/PLANO.md`)
| ID | Critério |
|---|---|
| ET-01 | viajar processa tudo o que aconteceria no intervalo; o mundo anda durante a viagem |
| ET-02 | só se viaja para lugar conhecido; aprender o fato revela o lugar |
| ET-03 | 60 dias sem o jogador, 20 sementes: todo arco novo chega a um desfecho; as crônicas de referência do Cap. I não mudam |
| ET-04 | caravana roubada → estoque baixo → preço sobe; rota protegida reduz o assalto |
| ET-05 | companheira entra, segue por áreas e viagem, luta, vai embora; salvar e carregar dá o mesmo hash |
| ET-06 | save do esquema 6 carrega e continua |
| ET-07 | validador: camadas por capítulo, duas fontes por lugar, rotas conexas |
| ET-08 | notícia não chega antes de quem a leva |
| ET-09 | **portão visual de Brasa-Velha (diretor)** |
| ET-10 | sair no dia ~12, viver 20 dias fora, voltar: a vila mudou e comenta a ausência |
| ET-11 | tom: ≥ 2 desfechos padrão leves; no máximo metade trágica |
| ET-12 | ≥ 60 FPS; troca de região ≤ 3 s; textura medida |
| ET-13 | sessão de 3 h sem queda |
| ET-14 | contagens de `NARRATIVA.md` §2.9 |
| ET-15 | nenhum arco exige vencer luta |
| ET-16 | 200 lutas simuladas por configuração dentro das metas de `ARQUITETURA.md` §5.3 |

## Cartões

| Cartão | Título | Estado | Agente | Observação |
|---|---|---|---|---|
| P0-02 | Créditos: dado e regra VT-17 | feito | etrava-codigo | 24 títulos de Kevin MacLeod; VT-17 no validador |
| P0-03 | Tela de créditos | feito | etrava-codigo | o comando `creditos` e as capturas da tela aberta foram feitos pelo orquestrador na junção |
| P0-04 | `tp` que não falha calado | feito | etrava-codigo | voltou: o `irPerto` do contrato só olhava 2 células; busca em anéis feita pelo orquestrador |
| P0-05 | Folga do VT-03 na grama | feito | orquestrador | causa achada (sombra assada no sprite da árvore); correção vira P2-07 |
| P0-01 | Versão 0.1.5 | feito | orquestrador | uma linha; `Etrava-0.1.5-win.zip` |
| P1-00 | Crônicas de referência | feito | etrava-codigo | 10 crônicas (5 sementes × parado/trabalhador), 3,7 s; mutação de prazo reprova |
| P1-00b | Comparador de capturas e base "antes" | feito | etrava-codigo | 24 cenas idênticas entre duas rodadas; base em `build/p1/antes` |
| P1-01 | `Contexto` + `ComandosDeConsole` | feito | etrava-codigo | `EtravaGame` 2.292 → 1.782; 24 capturas idênticas |
| P1-02 | `Automatico` | feito | etrava-codigo | `EtravaGame` 1.782 → 1.534 |
| P1-03 | `Apresentador` | feito | etrava-codigo | `EtravaGame` 1.534 → 1.358 |
| P1-04 | `Som` | feito | etrava-codigo | `EtravaGame` 1.358 → 1.319 |
| P1-05 | `Atores` | feito | etrava-codigo | `EtravaGame` 1.319 → 1.194 |
| P1-06 | `Entrada` | feito | etrava-codigo | `EtravaGame` 1.194 → 959 |
| P1-07 | `AcoesDoJogador` | feito | etrava-codigo | `Simulation` 984 → 755 linhas; diff conferido: só movimento |
| P1-08 | `TrocaDeArea` | feito | etrava-codigo | `Simulation` 755 → 680 |
| P1-09 | `Avanco` | feito | etrava-codigo | `Simulation` 680 → 622; ordem das fronteiras conferida |
| P1-10 | `Agendas` | feito | etrava-codigo | `Simulation` 622 → 500 (alvo ≤ 600 cumprido); métodos renomeados para português ao mover (aceito; regra esclarecida) |
| P1-11 | `Rumores` | feito | etrava-codigo | o agente não mandou relatório; aceitação rodada pelo orquestrador. Ficou uma constante `SLEEPING` duplicada em `Rumores` e `Story` |
| P1-12 | `Sessao` | feito | etrava-codigo | `EtravaGame` 959 → 836 (meta 800 não atingida: sobra HUD e montagem da interface, sem dono nos cartões) |
| P2-01 | Fluxos de sorteio | feito | etrava-codigo | branch `3bc95ed`; 9 desfechos mudaram em 7 das 10 crônicas; deixa 4 testes de save vermelhos, por isso entra no `main` junto com o P2-02 |
| P2-02 | Save 7 | feito | etrava-codigo | passo 1 pelo orquestrador (`cadf03c`); modo legado = presença do fluxo `legado`; parou certo no `ReferenciaTest`: só a linha `hash:` mudou (formato do save), regravada na junção |
| P2-03 | Teste de independência | feito | etrava-codigo | branch `6bfbabc`; `zz_ruido` entra ≥ 228 vezes por semente; prova ao contrário falha na linha 82 |
| P2-04 | `visitar tudo` + fumaça | feito | etrava-codigo | 7 áreas por semente, 0 falhas; voltou uma vez: a semente 3 pegava o bot numa conversa (a visita agora fecha conversa e comércio) |
| P2-05 | `gradlew verificar` | feito | etrava-codigo | verde em 10 min 43 s (build 16 s, fumaça 5 min 40 s, vt01 2 min 39 s, vt03 56 s, at16 1 min 10 s) |
| P2-06 | Conteúdo em pastas | feito | etrava-codigo | regra de ID repetido ficou no `ContentDb` (o validador já repassa os problemas); cópia nasceu no V7 de novo, agente fez reset |
| P2-07 | Sombra projetada no passe do chão | feito | etrava-codigo + orquestrador | sombra separada (atlas v3, +1 chamada, FPS igual, 24 capturas v8 iguais); o VT-03 não subiu: a causa era a copa translúcida por cima do jogador. Orquestrador baixou `OCCLUDED_ALPHA` 0,42 → 0,28: menor 0,63 (meta 0,65 retirada, ver DECISIONS) |
| P3-01 | `gradlew roteiro` | feito | etrava-codigo | 23 roteiros + índice; voltou uma vez por português (contração, nome do NPC, chaves cruas) |
| P3-02 | `gradlew relatorio` | feito | etrava-codigo + orquestrador | refez a coleta de fontes (a do validador é estado privado); na junção: condições em português, 5 nomes no glossário, 4 exceções |
| P3-03 | `gradlew desfechos` | feito | etrava-codigo | 50 sementes em 2,5 s; saída idêntica em duas rodadas; 0 de 16 arcos trágicos em mais da metade |

Estados: `livre` · `em andamento` · `em conferência` · `feito` · `voltou`.

### Versão 0.2 (Fase R)

| Cartão | Título | Estado | Agente | Observação |
|---|---|---|---|---|
| R0-01 | Saves de exemplo antes de mexer no save | feito | orquestrador | 5 saves (6: dia 12, dia 31 com epílogo; 7: dias 3, 15, 31) |
| R0-02 | Decisões do diretor da 0.2 | feito | orquestrador | D-150 (delegadas: DD-10 A, DD-13 A; resto padrão) |
| R0-03 | Prancha de estilo de Brasa-Velha | feito | orquestrador | D-151: aprovada com condições; 11 cores; 120 créditos |
| R0-04 | Notas da conferência na arquitetura | feito | orquestrador |  |
| R1-01 | Save 8 | feito | etrava-codigo | migração 7→8; `chapter` só muda no R1-06 |
| R1-02 | Vocabulário e dados do mundo | feito | etrava-codigo |  |
| R1-03 | Lugar conhecido | feito | etrava-codigo | crônicas: só `hash:` (flag renomeada) |
| R1-04 | Agendas por lugar | feito | etrava-codigo |  |
| R1-05 | Viagem | feito | etrava-codigo | na junção: ET-01 tira `playerChapter` da comparação (chegar fora da comarca abre o Cap. II); texto `viagem.desconhecido` |
| R1-06 | Capítulos | feito | etrava-codigo | carta congelada no dia 30 (D-152) |
| R1-07 | Tela de viagem | feito | etrava-codigo | pendências feitas no R1-09 |
| R1-08 | Mapa da região | feito | etrava-codigo | papel em branco até a ilustração do R5 |
| R1-09 | Rota de teste e fumaça com viagem | feito | etrava-mapa | fumaça 8 áreas + viagem ida e volta nas 3 sementes; HUD some na estrada; na junção: `known: debug`, perigo vazio removido (D-153) |
| R1-10 | Ritmo Explorador | feito | etrava-codigo | 0 de 10 arcos pessoais fecham parado em 20 sementes; console `arcos` corrigido na junção |
| R1-11 | `recarregar` (conteúdo sem reiniciar) | feito | etrava-codigo | telas guardam itens e textos antigos até reiniciar |
| R1-12 | Validador do mundo e dos capítulos | feito | etrava-codigo | 8 regras, 8 casos quebrados; conteúdo real 0 aviso |
| R2-01 | Rampas da cidade e o STYLE da cultura | feito | etrava-arte | 11 cores; 90 créditos; chapa.png repete a mancha escura (ver no R2-02) |
| R2-02 | O kit de construção da cidade (e duas casas) | feito | etrava-arte | voltou uma vez: contrafortes da `tijolo_c` tampavam a porta; render 18 s; Pedra-Mansa intacta |
| R2-02b | Quatro construções do quarteirão | feito | etrava-arte | 3 construções (o título dizia 4); forno com brilho e luz 7; na junção: conflito de posição no predio/props/manifesto, os dois lados mantidos |
| R2-03 | A Velha e o forno morto | feito | etrava-arte | voltou uma vez (forno morto); Velha 18 m, sombra curta; correção de quadro alto no predio.py |
| R2-04 | O chão da cidade | feito | etrava-arte | voltou uma vez (escória fria, tijolo sem fiada); procedural, 0 cor nova; contraste da escória a medir no VT-03 |
| R2-05 | Quatro pessoas da cidade | feito | etrava-arte | voltou uma vez (Juna, caderno de Garran); vara_ferro e caderno no kit |
| R2-06 | O mapa da fatia | feito | etrava-mapa | voltou duas vezes (espalhado); 44×32, pátio da escória; lugar debug (D-154) |
| R2-07 | Capturas da fatia e a parada | feito | etrava-arte | 22 cenas; VT-03 brasa_rua 32/32 nas 2 rodadas (pior razão 1,78); bench 1173 / 1% 491 FPS, 25 chamadas; comando de debug `figura` |
| R3-01 | Vocabulário das caravanas e a máquina | feito | etrava-codigo | crônicas iguais; assalto com proteção 0,20× (faixa 0,18–0,34, semente fixa); chamada depois dos arcos e dos rumores |
| R3-02 | Estoque que depende de chegada, preço por lugar e escassez | feito | etrava-codigo | 86 pares iguais ao Cap. I; sal 20 %, 1,9×; na junção: caixa de comerciante de caravana repõe como sempre. ET-04 depende da semente (perda 40–80 %): calibrar no R7 |
| R3-03 | A notícia viaja com gente | feito | etrava-codigo | membros chegam com posição no bloco ativo (E8); assaltada → `caravana_foi_roubada` (witnessed); `NoticiaTest` (ET-08) |
| R3-04 | Pedágio e furar o pedágio | feito | etrava-codigo | parou certo 1×: varDay/setVarDay pelo orquestrador; voltou 1×: furar por fala → efeitos de saída (Exit.effects, orquestrador) |
| R3-05 | Ir com a caravana | feito | etrava-codigo | `caravana:<id>` paga, `:trabalho` trabalha; parada que sai em ≤ 1 h conta como espera; perdida com o jogador = encontro (D-156); textos das recusas na junção |
| R3-06 | A carta de Pedra-Mansa chega com a caravana | feito | etrava-codigo + orquestrador | dia de emissão no mapa da carta (orquestrador); sem caravana em 10 dias chega por viajante; conflito em `Caravanas.chegar` resolvido na junção |
| R3-07 | Cliente: caravanas na tela | feito | etrava-codigo | painel "Caravanas que saem daqui", avisos; comando de debug `caravana teste`; passagem é do R3-05 |
| R4-01 | `gradlew lutas`: a linha de base do MVP | feito | etrava-codigo | `lutas_mvp.md`; empates = fugas que o critério de 25 m não fecha na estrada |
| R4-02 | Vocabulário do grupo | feito | etrava-codigo | limite = `World.MAX_GRUPO` (1); save só grava os campos novos quando não vazios (hash sem grupo igual); `presence` já existia (R1-01, campo `nome`); `diasSemPagar` em `World` |
| R4-03 | Seguir o jogador | feito | etrava-codigo + orquestrador | refaz o caminho quando o fim dele se afasta 0,5 m (sem relógio próprio); laço de passo do `Simulation` tocado (único gancho); na junção: quem entra no grupo `away` passa a `present` |
| R4-04a | Combate com lados: alvo por inimigo | feito | etrava-codigo | tabela do `lutas` idêntica (diff vazio); `distJogador` fica onde a distância é sempre do jogador (luz, rendição, fuga, alcance do golpe dele); `Combat` 763 → 786 linhas |
| R4-04b | Combate com lados: aliados | feito | etrava-codigo | sozinho idêntico; histerese pela fase do inimigo (sem estado salvo); aliado em luta = `activity luta_grupo` (1 linha em `Agendas`); aliada de teste forte demais (vitória ~100 %): R4-08 |
| R4-05 | Cair, morrer, arrastar | feito | etrava-codigo | CombatTest 23/23; `lutas` sozinho idêntico; também morre quem tem `downs: false`; `Combat` 1 linha (passa o `Story`) |
| R4-06 | Salário, limites, testemunha, comentários | feito | etrava-codigo | estado em `world.vars` (`<npc>_saida_pendente`, `_saindo`, `_ultimo_comentario`); `Story.abrirNo` e gancho em `close`; condição de var no YAML é `{var: {name, min}}` |
| R4-07 | Cliente: a companheira na tela | feito | etrava-codigo | 6 capturas r4 vistas; queda usa a folha do saqueador (reserva, D-158 §3: Vessa nasce com `papel: saqueador`); comando `grupo` de depuração |
| R4-08 | Calibragem | feito | orquestrador | 4 rodadas; média de vitória das lutas de gente 70,8 % (D-158 §5); `lutas` lê a ficha do conteúdo; testes de grupo acrescentam a ficha de teste |
| R5-01a | A escória mais calma | feito | etrava-arte | `escala` 0,125 → 0,25, `k` 1,1 → 0,7; VT-03 brasa_rua 32/32; antes × depois em `docs/capturas/r5/escoria_antes_depois.png` |
| R5-01b | Marco alto esmaece só até 0,6 | feito | etrava-codigo | altura pela âncora do manifesto (Z_PX); só a Velha passa de 12 m (pinheiro 11,6); cena nova em `r2_fatia.yaml` |
| R5-02 | Portão, casa da Rota, casa dos fornos (+ luz do forno) | feito | etrava-arte | VT-07 ok; portão `blocks: false` → colisão dos pilares no mapa (R5-13, centros a ±2,55 m, 0,9 × 1,2); luz do forno 7 → 10 quase não se nota: rever de perto no R5-17 (intensidade) |
| R5-05 | Gente I | feito | etrava-arte | voltou 1× (Mina igual à Dalva; bolsa do Belmiro); peças novas no kit: `tubo_mapas`, `bolsa_oficio`. **Para o R6:** Mina com `trabalho: nenhum` (a pá de forno não entra no `parado`; ela segura a vara de ferro) |
| R5-03 | Fornos mortos, casca, paliçada | feito | etrava-arte | variantes `_y` para o outro eixo; voltou 1× (paliçada vermelho-tijolo → ferro e chapa); âncora do `bv_forno_morto` a mudou (recorte das 3 variantes): conferir na fatia |
| R5-04 | Objetos de forno e de escória (+ 4 do vau) | feito | etrava-arte | 16 objetos; retomado na sessão seguinte (o agente morreu depois do último commit); a prancha cortou a ponte, conferida à parte; tenda de lona clara de Caldris destoa de propósito |
| R5-06 | Gente II | feito | etrava-arte | retomado; voltou 1× (Silvana repetia a silhueta da Ilda → roupa de ofício, magra e reta, fita preta no braço); na junção: `roupa.py` com as peças do R5-06 e do R5-08 |
| R5-07 | Gente III | feito | etrava-arte | guardas com `lanca` (a comprida da Vessa): `lanca_curta` não está no `SEMPRE_NA_MAO`; Nonô sem fuligem no rosto (não há peça) |
| R5-08 | Caolho e os desertores | feito | etrava-arte | Caolho em papel `camada` (some das folhas de revisão): papel `cao` no R5-17 ou R8; desertores com lança curta, machadinha, espada curta (peças novas: `capacete_velho`, `faixa_braco`, `espada_curta`); lobo idêntico |
| R5-09 | Vessa com golpe, dano e queda | feito | etrava-arte | voltou 1×: o cabelo sumia deitada; causa: pescoço do `_no_chao` (`anim/combate.py`) virava o rosto para a câmera; +22° → −18° (vale para quem for renderizado depois; jogador e saqueadores não re-renderizados). Cena `aliada_caida` movida (tp 55 20, zoom 3) |
| R5-10 | Móveis da cultura | feito | etrava-arte | 14 móveis, pegadas escolhidas pelo agente; fracos e aceitos: sacas pouco articuladas, frascos azul-escuro |
| R5-11 | Os cinco interiores | feito | etrava-mapa | saídas provisórias no spawn `chegada` (as portas da fatia são spots, não spawns): spawns nas portas no R5-13; paredes de enxaimel → R5-11b; escada do Cadinho sem prop → R5-11b |
| R5-11b | Casca de tijolo dos interiores e escada | feito | etrava-arte | voltou 1× (piso de tijolo vermelho demais); a folha `moveis_ferrugem` cresceu para a escada e re-renderizou os `bv_m_*` (mesma imagem) |
| R5-12 | Ícones de itens | feito | etrava-arte | 22 ícones `icone.*`; `sal_medicinal`, `avental_couro`, `lanca_curta` já existiam; estaca e pinça finas (aceitas) |
| R5-13 | Brasa-Velha inteira | feito | etrava-mapa | voltou 1× (grade, sul vazio, pátio chapado); portão ao sul (D-161); fumaça verde na 1ª versão; **bench e fumaça da versão final pendentes** (o sistema matou por memória) |
| R5-14 | Estrada do cobre e o vau | feito | etrava-mapa | retomado; rota real de 4 pernas de 3 h; fumaça reenvia a viagem depois de emboscada; `ChaosTest` salva a cada 1/60 (a semente 2 ficava sem salvar). Na conferência: feno espalhado como "mato" e rio de pedra → R5-14b e R5-14c |
| R5-14b | Estrada: mato de verdade e o rio | feito | etrava-mapa | voltou 2× (rio retângulo, árvore na água; rio até a borda); "furar" o pedágio só pela passagem rasa |
| R5-14c | O chão de água | feito | etrava-arte | prioridade de borda −1 (funda) e 0 (rasa): grama e terra comem a água; o render mexe em bytes dos terrenos antigos: reverter (o agente reverteu) |
| R5-15 | Retratos de camada A | feito | orquestrador | 150 créditos; aceitos de primeira (D-160) |
| R5-16 | Ilustração do mapa da região | feito | orquestrador | 2 gerações (120 créditos; a 1ª pôs o vau fora do caminho); `TelaMapa` desenha a `map` da região; mapPos dos 5 lugares no desenho; total Dreamina 0.2: 480 de 1.200 |
| R5-17 | Capturas r5, atlas, parada | feito | orquestrador | `verificar` verde 11 min 52 s; v8 contra a base de antes do R5: 24 iguais; atlas 7 páginas (D-162); bench Brasa-Velha noite zoom 0: 864 / 1 % 521 FPS |
| R6-01 | Camada por capítulo, ET-15, carta do Cap. I | feito | etrava-codigo | `FactDef.chapter`; ET-07/ET-15; item `carta_cap1` |
| R6-01b | Testes do Cap. I depois da junção | feito | etrava-codigo | contagens; retrato só com `dialogue`; referências regeradas com eventos do Cap. I iguais (D-165) |
| R6-02 | Balanço da estação | feito | etrava-codigo | `Balanco`, `season.everyDays`; `ChapterEnded` diz se é balanço |
| R6-03 | B1, a rota de Torek | feito | etrava-conteudo | junto; desertor colado em `enemies.yaml` |
| R6-04 | B2 e J5 | feito | etrava-conteudo | junto; rastro de A2 usa `averiguacao` |
| R6-05 | B3, o sal | feito | etrava-conteudo | junto; `de_cama` da Dalva e espaço no balanço postos na junção; `caravana_chega` só com o R6-06 |
| R6-06 | Mundo da estrada | feito | etrava-conteudo | junto (D-166); lugares revelados por 2 conversas no Posto (a fonte era de NPC, não do jogador); gancho `cargo.intact` pelo orquestrador |
| R6-07 | J1–J4 | feito | etrava-conteudo | junto; arcos levantam flags `j1_noite_da_despedida`, `j2_dia_de_mercado`, `j3_obra_no_vau` para as agendas |
| R6-08 | Vessa | feito | etrava-conteudo | junto; sai no 1º roubo (D-165) |
| R6-09 | Juna | feito | etrava-conteudo | junto; ramifica por flag de arco (RF-123) |
| R6-10 | Garran | feito | etrava-conteudo | junto; fato duplicado tirado |
| R6-11 | Mina | feito | etrava-conteudo | junto; comparar só com `eram_quatro` (RF-123) |
| R6-13 | Oren | feito | etrava-conteudo | junto; só nós `bv_*` |
| R6-12 | Belmiro e Rede | feito | etrava-conteudo | junto; denúncia agenda `tisa_voltou` (junção) |
| R6-14 | Ilda, Teodoro, Quirino | feito | etrava-conteudo | junto; retratos emprestados (D-166) |
| R6-15 | Dalva, Abdon, Silvana | feito | etrava-conteudo | junto; retratos emprestados (D-166) |
| R6-16 | Tisa, Vicente, Rui, Nonô | feito | etrava-conteudo | junto; retratos emprestados na junção (D-166) |
| R6-17 | Caravana, entreposto, trabalhos | feito | etrava-conteudo | |
| R6-18 | Pedra-Mansa reage | feito | etrava-conteudo | Avel diz "Caldris" (D-166) |
| R6-19 | Conversas da cidade | feito | etrava-conteudo | |
| R6-20 | Conversas da estrada | feito | etrava-conteudo | |
| R6-21 | Carta do Cap. I | feito | etrava-conteudo | |
| R6-22 | Balanço da estação | feito | etrava-conteudo | |
| R6-23 | Documentos e itens | feito | etrava-conteudo | |
| R7-01 | Comarca do cobre e "esteve fora" | feito | etrava-codigo | |
| R7-02 | Política `viajante` e desfechos por estágio | feito | etrava-codigo | |
| R7-03 | ET-05b: companheira na viagem | feito | etrava-codigo | |
| R7-04 | O acampamento do vau | feito | etrava-conteudo | |
| R7-05 | Junção, ET-10 e parada | feito | orquestrador | `v0_acampamento`, ausência primeiro, carta legível, caravana 22 h (D-169) |
| R8-01 | Retratos dos 14 emprestados | feito | etrava-arte + orquestrador | 14 na 1ª tentativa, 420 créditos; o agente parou antes do import; import, prancha e testes na junção |
| R8-02 | As estacas no vau | feito | etrava-mapa | 4 estacas, `bv_estacas_vau` |
| R8-03 | O cão de guarda | feito | etrava-arte | coleira com argola no rig do lobo |
| R8-04 | ET-13: o robô viaja, resistência | feito | etrava-codigo + orquestrador | código do agente; aceitação de 10 min rodada na junção (3 viagens, 5 lugares) |
| R8-05 | ET-12 desempenho | feito | orquestrador | pior cena vila à noite 385/252 FPS; quadro de troca ≤ 183 ms |
| R8-06 | Capturas r8 e viagem pelo cliente | feito em parte | orquestrador | 25 cenas; viagem à mão sem console fica para o diretor/playtest |
| R8-07 | L2 roteiro de playtest | feito | orquestrador | `docs/PLAYTEST.md` |
| R8-08 | 0.2.0, distWin, L3 | feito | orquestrador | zip 163 MB; abre sem Java em ~6 s |
| R8-09 | Junção e parada | feito | orquestrador | aprovado (D-172); ET-13 de 3 h retirado |

### Versão 0.3 (Fase F)

| Cartão | Título | Estado | Agente | Observação |
|---|---|---|---|---|
| F0-01 | Decisões do diretor da 0.3 | feito | orquestrador | D-173 (delegadas, padrão) |
| F0-02 | Saves de exemplo do esquema 8 | feito | orquestrador | dia 3, 15 e 25 fora (sem Vessa no grupo: nenhuma política a contrata) |
| F0-03 | Prancha de estilo de Caldris | feito | orquestrador | D-174; 120 créditos; 14 cores propostas |
| F0-04 | Cartões do F1 | feito | orquestrador | `v0.3/F1.md` |
| F1-01 | Várias origens e o save 9 | feito | etrava-codigo | crônicas: só `hash:` (save 9 grava `origin`); saves do 8 em teste próprio |
| F1-02 | `standIn` | feito | etrava-codigo | aprendiz com 3 conversas curtas com o Avel; crônicas iguais |
| F1-03 | Duas moedas e câmbio | feito | etrava-codigo | `cobre` e `ficha`; volta do câmbio paga 80 %; crônicas: só `hash:` |
| F1-04 | Fornal provisória e a origem do operário | feito | etrava-mapa | corrigiu o dinheiro inicial (caía em cobre); linha do correio fica para quando houver portador (mudaria as crônicas) |
| F1-05 | Tela de novo jogo e a moeda no cliente | feito | etrava-codigo | `origem ID`, `cambista`, `dinheiro MOEDA`; o aviso "Lugar anotado: Pedra-Mansa" do jogo anterior sobra na tela depois de `origem fornal` |
| F1-06 | O correio entre regiões | feito | etrava-codigo | `news.yaml` vazio até existir `caldris` (F1-04) |
| F1-07 | Junção e parada | feito | orquestrador | `verificar` verde 11 min 53 s; crônicas: só `hash:`; saves do esquema 8 ok; D-175 |
| F2-01 | Rampas e o STYLE de Caldris | feito | etrava-arte | 14 cores (teto 22); 90 créditos (0.3: 210 de 900) |
| F2-02 | Kit de Caldris e dois prédios | feito | etrava-arte | cortiço 4 andares, casa de turno 3; tocou `ValidaConstrucoes` (tipo novo); luzes de janela faltaram → F2-03 |
| F2-03 | Caldeiraria, bar, escada, objetos de rua | feito | etrava-arte | luzes de gás de todos os props; vapor pelos pontos `fumaca*` da folha |
| F2-04 | O chão do Fundo | feito | etrava-arte | voltou 1× (verde liso, laje roxa); laje ainda repete mancha: julgar no jogo (F2-07) |
| F2-05 | Quatro pessoas de Fornal | feito | etrava-arte | voltou 1× (claro demais); operário sem camadas de mão por enquanto |
| F2-06 | Mapa: um quarteirão do Fundo | feito | etrava-mapa | 54 × 36; porta da oficina na casa de turno do meio; terreno provisório `pedra`/`lajota` (trocar no F2-07); `caldris.yaml` e `pendentes.yaml` provisórios (vale a versão da arte na junção); fumaça só sementes 1–2 |
| F2-07 | Capturas e parada | feito em parte | orquestrador | 23 cenas; vapor branco-frio; lado sul baixo (fachada de 10 m cobria a rua); `verificar` morto por memória depois da fumaça (3 sementes ok): VT-01/VT-03/AT-16 e bench pendentes |
| F3-01 | Conjuntos de atlas | feito | etrava-codigo | v8 24 iguais; comum 1 + ferrugem 7 + caldris 1 páginas; tarefa `:tools:conjuntos`; conflito do manifesto resolvido na junção; `atlasPronto` do pacote só monta a vila |
| F3-02 | Folhas de personagem no atlas | feito | etrava-codigo | parou certo (9 páginas > 8); lote 12 (D-179); chamadas Fundo 174 → 12; v8 e f3 iguais |
| F3-03 | Figurantes na simulação | feito | etrava-codigo | fluxo `multidao` efêmero (fora do save/hash); crônicas idênticas com a mesma `hash:` |
| F3-04 | Figurantes no cliente | feito | etrava-codigo | falas em `ui_pt_BR.properties`; bench 720p com 60+20: 711 / 1 % 117 FPS, 122 chamadas (folhas soltas → F3-02); clique não testado à mão |
| F3-05 | Oito aparências de Fornal | feito | etrava-arte | `papel: camada` (o validador não tem `figurante`); peças `saco_costas`, `trouxa_costas` |
| F3-06 | Junção e parada | feito em parte | orquestrador | `verificar` morto 2× por memória (fumaça sementes 1–2 ok); VT-01/VT-03/AT-16 e bench 1080p pendentes |
| F4-01 | Reputação por grupo | feito | etrava-codigo | `group` efeito e condição; save só grava o que saiu do `start` (hash igual); tocou `LeituraDeRegras` (switch exaustivo) |
| F4-02 | Turno com cota e multa | feito | etrava-codigo | `turno_caldeiraria` de prova (giver `ferreiro`: não havia `fn_supervisor` NPC); falta vira dívida na companhia; tolerância = janela `to` do job |
| F4-03 | Aluguel e despejo | feito | etrava-codigo | `prova_quarto` na oficina de Fornal (pontos `cama`, `bau`); na junção o `AluguelTest` passou a descontar as faltas ao turno |
| F4-04 | Desgaste e conserto | feito | etrava-codigo | faca 40, machadinha 60, cajado 50, gibão 90; martelo e camisa de linho (início do aprendiz e do operário) sem desgaste para não mexer nas crônicas; bancada = prop com `bancada` no id; save só grava se não vazio |
| F4-05 | Receitas | feito | etrava-codigo | 12 receitas, 10 itens novos (ícone placeholder); teste de preço usa o comerciante do posto (Fornal não tem) |
| F4-06 | Cena de grupo e encenação | feito | etrava-codigo | 4 NPCs de prova em Fornal (`fn_oradora`, `fn_capataz`, `fn_operario`, `fn_fiscal`): crônicas com todo evento igual, só `hash:` regravada |
| F4-07 | Cliente: turno, aluguel e grupos | feito | etrava-codigo | HUD com turno/aluguel/despejo, aba Grupos (palavra, sem número), caixa `caixa_aluguel` (arte do caixote) na oficina; consoles `grupo ID N`, `aluguel atrasar N`, `turno faltar` (`Simulation.faltarAoTurnoHoje`) |
| F4-08 | Cliente: bancada e cena de grupo | feito | etrava-codigo | tela Bancada (Consertar/Fazer, motivo em cinza), barrinha de desgaste, cena no mundo **não modal**; consoles `cena`, `gastar`, `bancada`, `habilidade`; ícones das receitas novas em placeholder |
| F4-09 | Conteúdo de prova de Fornal | feito | orquestrador | `fn_supervisor` + 3 falas; turno na caldeiraria do Fundo; turno 10, guarda −5; retrato pelo Blender (Dreamina sem crédito, D-181) |
| F4-10 | Junção e parada | feito | orquestrador | testes verdes, 0 aviso, capturas olhadas; `verificar` não rodou (memória); parada com D-181 |
| F5-01 | Kit de interior de Caldris | feito | etrava-arte | 11 props; prancha `kit_interior.png` |
| F5-02 | O Meio e o Alto | feito | etrava-arte | 6 peças; `fn_alto_fundo` sem pegada, `ss: 2`; tijolo ainda arroxeado |
| F5-03 | Oito moradores | feito | etrava-arte | 3 peças novas no kit humano (pasta, cassetete, chaveiro); bengala/caneca só no trabalho |
| F5-04 | O Fundo completo | feito | etrava-mapa | saídas comentadas até a junção; mureta ao sul |
| F5-05 | O Meio | feito | etrava-mapa | na junção: spawn `assembleia_porta`; vão sem chão ao norte; praça mais cheia (F5-10) |
| F5-06 | Quatro interiores | feito | etrava-mapa | tocou `Entrada.java` (caixa de aluguel por `contains`); paredes de Caldris na junção (F5-10) |
| F5-07 | Moradores com agenda | feito | etrava-conteudo | sem dia da semana (D-184); `falar`/`rondar` trocados por `conversar`/`vigiar` na junção; crônicas: só `hash:` |
| F5-08 | Som de Fornal | feito | orquestrador | 3 faixas + 2 ambientes |
| F5-09 | Prompts dos retratos | feito | orquestrador | 11 seções |
| F5-10 | Capturas e parada | feito | orquestrador | `paredes_caldris` novo; `verificar` não rodou |

### F6+F7 — Conteúdo, calendário e integração (D-185)
| Cartão | O quê | Estado | Agente | Nota |
|---|---|---|---|---|
| F6-01 | Dia da semana, meses, clima, `desfechos` | feito | etrava-codigo | agente parou antes da aceitação; orquestrador rodou e fez o commit |
| F6-02 | C1 a prensa | feito | etrava-conteudo | `major` no F6-06 |
| F6-03 | C2 o irmão | feito | etrava-conteudo | carimbo em V1 (o Cap. I não aceita V2) |
| F6-04 | Menores e falas da rua | feito | etrava-conteudo | 6 arcos, 3 leves |
| F6-05 | C3 o traçado | feito | etrava-conteudo | `major: false` até o F8; `days:` nas 11 agendas |
| F6-06 | Integração (F7) | feito | etrava-conteudo | tocou `Story`, `NarrativeValidator`, `Correio` |
| junção | referência, contagem, capturas `f6` | feito | orquestrador | só `hash:` nas linhas antigas |

### Fase U — Interface (D-190)
| Cartão | O quê | Estado | Agente | Nota |
|---|---|---|---|---|
| U-plano | Plano da fase | feito | orquestrador | `fase-u/PLANO.md`; parada para aprovação |
| U0 | Prancha de direção (portão visual) | feito | orquestrador | D-191: pele por região; `capturas/u0/`; peças do Blender em 25 s; maquete, não o jogo |
| U1-01 | Kit de peças pelo Blender, duas peles | feito | etrava-arte | `gradlew :tools:uiKit`; isenção do VT-04 para `ui/peles` |
| U1-02 | Tema com peles, tinta de papel, troca por região | feito | etrava-codigo | comando `pele` |
| U1-03 | Junção, capturas, contraste | feito | orquestrador | D-192; **reprovado no olho pelo diretor** → `fase-u/REVISAO-U1.md` |
| U1b | Escala 640×360, componentes, telas por maquete | feito | orquestrador | D-193; aprovado "por hora" (ferro antigo não agrada) |
| U2 | Menu, novo jogo, carregar, opções, pausa | feito | orquestrador | D-195; folha sem ferro aprovada; `fase-u/U2.md` |
| U3 | HUD e combate | feito | orquestrador | D-194; `fase-u/U3.md` |
| U4 | Demais telas, testes, 0.3.5 | feito, na parada | orquestrador | D-196; folha em todas as telas pelo tema; `fase-u/U4.md` |

### Fase S — Sobrenatural (0.4, D-198)
| Cartão | O quê | Estado | Agente | Nota |
|---|---|---|---|---|
| S0 | Conferência, espinhas, saves 9, cartões do S1 | feito | orquestrador | `v0.4/S0.md` |
| S1-01 | Modelos e leitura | feito | orquestrador | habilidade `cura` não existia; corrigida no fecho |
| S1-02 | Estado e save 10 | feito | orquestrador | |
| S1-03 a S1-05 | Vocabulário, práticas, aflições | feito | orquestrador | D-199; `PraticasTest` |
| S1-06 | Fecho | feito, aprovado | orquestrador | VT-03 instável, já falhava na `v0.3.5` |
| S2-01 a S2-06 | Rumor, prática vista, A1 sobre aflições | feito, aprovado | orquestrador | `v0.4/S2.md`; crônicas iguais (só `hash:` em 4) |
| Etapa 1 (S3) | Aba de práticas, aviso de custo, sinais de aflição | feito, portão visual | orquestrador | D-202; `PraticasNaTelaTest`; roteiro `s3` |
