# PROGRESS — Dívida de Sal (nome interno: ETRAVA)

Última atualização: 2026-12-27

## Estado atual
- **Fase atual:** **E — expansão** (D-142). Documentos em `docs/expansao/` (ler `README.md` e `QUADRO.md`).
- **Marco atual:** **0.2.0 fechada** (R8 aprovado, D-172; etiqueta `v0.2.0`). **0.3 aberta** (D-173, plano aprovado). **F0 feito** (saves do esquema 8, prancha de Caldris aprovada por delegação, D-174). F1 aprovado (D-176). F2 — a fatia de Fornal aprovada (D-178). F3 aprovado (D-180). F4 aprovado (D-183). F5 aprovado (D-185). F6+F7 aprovados (D-188). F8 aprovado: **0.3.0 fechada** (etiqueta `v0.3.0`, D-190). **Fase U — interface** aberta antes da 0.4 (`docs/expansao/fase-u/PLANO.md`): **U0 feito, no portão visual** (D-191: uma estrutura, pele por região — Ferrugem ferro e couro, Caldris latão e feltro). Prancha em `docs/capturas/u0/prancha_u0.png`; comparações `comparar_*.png`. Direção aprovada pelo diretor ("ficou muito bom"); acabamento feito. U1 feito tecnicamente (D-192: peles no jogo, troca por região, tinta de papel, couro em ladrilho, contraste), mas **reprovado pelo diretor**: "feio, simples, desalinhado; do U0 para o U1 parece downgrade". Causa: a interface do jogo desenha 1 px de arte por px de tela em 720p (as maquetes usaram 2) e os layouts são os antigos. **Leia `docs/expansao/fase-u/REVISAO-U1.md` antes de tudo.** U1b feito e aprovado "por hora" (D-193; o diretor não gosta do ferro antigo). U3 feito (D-194). U2 feito e aprovado (D-195: folha de couro sem ferro). **U4 feito** (D-196, `docs/expansao/fase-u/U4.md`); **U5 feito, na parada** (D-197: conversa e telas pela referência `docs/fiz-com-IA.png`, ícones com acabamento): a folha em todas as telas pelo tema, os UT-01 a UT-06 medidos e a versão **0.3.5**. Etiqueta `v0.3.5` criada (D-198). **0.4 — Sobrenatural (Fase S) aberta:** plano em `docs/expansao/v0.4/PLANO.md` (S0–S6, ST-01 a ST-11). **S0 feito:** conferência em `v0.4/S0.md`, espinhas das práticas e de D1 em `v0.4/ESPINHAS.md`, saves `esquema9_*` em `core-sim/src/test/resources/saves/`, cartões do S1 em `v0.4/S1.md`. **S1 aprovado** (D-199). **S2 aprovado** (D-200). **O caminho agora é `docs/expansao/demo/PLANO.md`: 10 etapas até a demo** (D-201). **Etapa 1 (S3) aprovada** (D-202). **Etapa 2 (aberturas de conversa) aprovada** (D-203). Medalhão do relógio refeito a pedido do diretor (D-204, `docs/capturas/medalhao/comparar.png`, roteiro `medalhao`). **Etapa 3 (história do nó de cobre, S4) aprovada** (D-205; "o sol ficou perfeito"). **Etapas 4, 5 e 6 (aberturas de todo mundo e frases de passante) aprovadas** (D-206, D-207). **Etapa 7 (fim da demo no dia 60) aprovada** (D-208). **Etapa 8 (começo e acabamento) e os pedidos seguintes aprovados** (D-209 a D-211). **Etapa 9 (teste geral): parte automática feita, falta gente jogando** (D-212). **Etapa 10 (entrega): pacote 0.4.0 pronto, na parada; falta testar noutro PC** (D-213).
- **Moinho** (D-163): pás afastadas do beiral, não entram mais no telhado (`e722dde`).
- Etiqueta `v0.1.5` criada no fim do P0.

## Polimento (D-262) — PARADA
**Feito (2026-12-27):** item 4 de `demo/FECHAMENTO.md`.
- 22 itens com ícone próprio.
- Planta desenhada de Fornal no mapa (M).
- Manhã cheia na praça de Covelas: feira, fila no poço, saída para o campo.
- Bilhete da paga diz por que veio menos.
- Ícones de sono, calor, memória, mão e anos, que apareciam como quadrado.
- Lista de músicas e sons: `docs/expansao/demo/OUVIR.md` (64 sons, 3 ainda provisórios).

**Como ver:** Covelas às 7 h (`gradlew captures -Proteiro=praca`); com a origem de Fornal, tecla M (`-Proteiro=mapa_fornal`); ícones: console (F1) `dar sucata`, `dar caderno_garran`; bilhete: `-Proteiro=mao`.

**Testes:** `gradlew test` verde; `validateContent` 0 aviso; `testeDaDemo` 120 partidas, 0 falha; fumaça 57 áreas, semente 1, 0 falha, 0 ERROR. VT-01, VT-03, AT-16 e as sementes 2 e 3 não foram repetidos.

**Problemas conhecidos:**
- Atlas em 11 páginas de um lote de 12 (aviso no log): antes de mais arte grande, dividir o conjunto.
- Na planta de Fornal, lugar sem espaço para o nome fica só com o ponto.
- O pacote 0.4.0 é anterior ao combate, à Fornal nova e a este polimento.

**Para o diretor:** ouvir e marcar `OUVIR.md`; ler os textos de exame (parte humana do item 4); julgar as falas de Covelas.

**Próximo passo:** com o sim, item 5 de `demo/FECHAMENTO.md` (gente jogando): refazer o pacote antes.

## Largar a briga (D-259) — PARADA
**Feito (2026-12-27):** sair no meio de uma briga (pela porta ou correndo até desistirem) custa opinião de quem viu, nome no turno e sete dias de boca do povo: passantes falam sem ser clicados, há conversas de rua e Ruhl, Emil, Davi, Aurélio e Cosme comentam.

**Como ver:** puxe uma briga no bar do Fundo (sex ou sáb, 20–23 h; ou console F1 `encontro briga_bar`), deixe virem e saia pela porta. Captura: `gradlew captures -Proteiro=fuga` (`docs/capturas/fuga/aviso.png`).

**Testes:** `gradlew test` verde; `validateContent` 0 aviso; `testeDaDemo` 120 partidas, 0 falha. Fumaça, VT e AT-16 não repetidos.

**Para o diretor julgar:** as falas novas; se o preço e os sete dias pesam na medida (só jogando).

**GitHub:** `origin/main` em dia; daqui em diante todo commit sobe (D-260).

**Próximo passo:** `demo/FECHAMENTO.md`, item 3 (Fornal, polimento).

## Revisão por agentes (D-258) — aprovada por "continua"
**Feito (2026-12-27):** três agentes, a pedido do diretor.
- **Exames:** 190 objetos e 381 textos lidos, 24 trechos corrigidos.
- **Falas:** 27 trocas em frases repetidas entre pessoas.
- **Bugs:** save de antes da D-255 prendia gente em parede (esquema 11); corpo caído roubava o clique; o vão da saída pegava passos comuns.

**Testes:** `gradlew test` verde (10 crônicas regravadas: só o hash); `validateContent` 0 aviso; `testeDaDemo` 120 partidas, 0 falha; fumaça 57 áreas, semente 1, 0 falha, 0 ERROR. O clique e o vão só se conferem jogando.

**Para o diretor decidir:**
- ~~Sair andando no meio de uma briga de bar não tem consequência.~~ Resolvido na D-259.
- ~~Mão machucada por virada de dia.~~ Decidido: fica (2 a 3 dias bastam).
- ~~Feno do Posto entregava nome e segredo.~~ Decidido: só as pistas.
- ~~"Alguém..." abrindo exames.~~ São 6 em 190, espalhados: ficam.
- ~~"Até mais." 19 vezes.~~ Trocadas por despedidas de cada conversa.

## Fornal cheio (D-257) — aprovado por "continua"
**Feito (2026-12-27):** soleiras com vasos, baldes e lenha; quintais com varais, carvão, sacaria e tanques; montes de carga nas ruas largas; vizinhas paradas à porta (figurantes, de dia e no fim de turno); canto preto do canal fechado.

**Como ver:** jogar com a origem de Fornal; imagens em `docs/capturas/fornal_cheio/` (`contato.png`).

**Testes:** `gradlew test` verde; `validateContent` 0 aviso; `testeDaDemo` 120 partidas, 0 falha; fumaça 57 áreas, semente 1, 0 falha, 0 ERROR. VT-01, VT-03, AT-16 e as sementes 2 e 3 não foram repetidos.

**Não resolvido:** as peças miúdas são as dos vestígios e não se examinam aqui; o pátio das fábricas e a Rua de Baixo ainda têm trechos largos; roteiros de captura antigos de Fornal com coordenadas velhas.

**Próximo passo:** o diretor anda por Fornal e julga; depois, item seguinte de `demo/FECHAMENTO.md` (polimento).

## Fornal com cor (D-256) — aprovado por "continua"
**Feito (2026-12-27):** dez fachadas novas no Fundo e no Meio: cal, ocre, verde, tijolo vermelho e chapa, de 2 a 4 andares, com telhado de duas águas. Mesmas pegadas; o "continua" valeu como sim ao tamanho (D-255).

**Como ver:** jogar com a origem de Fornal; imagens em `docs/capturas/fornal_cores/` (`contato.png`). Refazer: `gradlew captures -Proteiro=fornal_cinza`.

**Testes:** `gradlew test` verde; `validateContent` 0 aviso; `testeDaDemo` 120 partidas, 0 falha; fumaça 57 áreas, semente 1, 0 falha, 0 ERROR. VT-01, VT-03, AT-16 e as sementes 2 e 3 não foram repetidos.

**Não resolvido:** as cores pedem o olho do diretor (o verde e a telha são as mais fortes); quintais e ruas largas ainda vazios; canto preto no canal, na ponta leste do Fundo (já existia); roteiros de captura antigos de Fornal com coordenadas velhas.

**Próximo passo:** com o sim, encher quintais e ruas largas de Fornal (varais, caixas, gente à porta) e fechar o canto do canal.

## Fornal replanejada (D-255) — tamanho aprovado por "continua"
**Feito (2026-12-27):** o Fundo (112 × 84 m) e o Meio (96 × 70 m) redesenhados em quarteirões, com as fachadas que já existiam. Sem arte nova.

**Como ver:** jogar com a origem de Fornal; `gradlew captures -Proteiro=fornal_cinza`; imagens em `docs/capturas/fornal_novo/`.

**Testes:** `gradlew test` verde; `validateContent` 0 aviso; `testeDaDemo` 120 partidas, 0 falha; fumaça 57 áreas, semente 1, 0 falha, 0 ERROR; VT-03 192/0; Fundo a 1439 quadros em média (1920×1080). Crônicas de referência regravadas: só o hash mudou. VT-01, AT-16 e as sementes 2 e 3 não foram repetidos.

**Não resolvido:** fachadas repetidas; quintais e algumas ruas largas ainda vazios; os roteiros de captura antigos de Fornal apontam para coordenadas do mapa velho.

**Próximo passo:** o diretor anda e aprova o tamanho; depois, fachadas novas e variadas.

## Mata funda e passagens (D-254) — aprovada por "continua"
**Feito (2026-12-27):** etapa 1 do acabamento visual (amostra em Covelas).

**Como ver:** `gradlew captures -Proteiro=bordas`; antes e depois em `docs/capturas/bordas/`. No jogo: borda oeste de Covelas e a saída para o Posto.

**Não resolvido:** o cursor e o vão clicável não aparecem em captura; só jogando.

**Próximo passo:** com o sim, etapa 2: Fornal replanejada em mapa cinza (ruas com quarteirões, sem parede invisível, o Meio refeito). Depois: estrada e trechos, Brasa-Velha.

## A ferida que fica (D-253) — PARADA
**Feito (2026-12-27):** etapa 5, a última do combate de `demo/FECHAMENTO.md`.
- Quem fica com menos de um terço da vida sai com a mão machucada: o trabalho paga 60 % por três dias.
- Os 13 que dão serviço e o Belmiro reparam, e o aviso da paga diz o motivo.

**Como ver:** console (F1): `aflicao player mao_machucada 3`, depois converse duas vezes com quem dá serviço. Capturas: `docs/capturas/mao/` (`-Proteiro=mao`).

**Testes:** `gradlew test` verde; `validateContent` 0 aviso; `testeDaDemo` 120 partidas, 0 falha; fumaça 57 áreas, semente 1, 0 falha, 0 ERROR. VT-01, VT-03, AT-16 e as sementes 2 e 3 não foram repetidos desde a D-251.

**Não resolvido:**
- As 14 falas novas pedem leitura do diretor.
- Se três dias e 60 % pesam na medida certa só se sabe jogando.
- O pacote 0.4.0 é anterior às cinco etapas do combate.

**Próximo passo:** com o sim, item 3 de `demo/FECHAMENTO.md`: Fornal grande, ondas 2 a 4 (antes, refazer o pacote se alguém for testar).

## Gente com medo (D-252)
**Feito (2026-12-27):** etapa 4 do combate de `demo/FECHAMENTO.md`.
- **Coragem:** ver um companheiro cair assusta. Quem aguenta, vacila; quem não aguenta, rende-se ou foge. Só gente.
- **Quem puxa o bando:** Cabeça do bando (estrada, Posto), Cabo sem baixa (portão de Brasa-Velha) e o brigão nas brigas. Derrubá-lo espanta os outros.

**Como ver:** na estrada, console (F1): `encontro saqueadores_posto`, `puxar 1.4`; `derrubar saqueador` faz os outros vacilarem, `derrubar cabeca_bando` faz largarem. Capturas: `docs/capturas/medo/` (`-Proteiro=medo`). Medida: `gradlew :tools:lutas -Pconfig=medo`.

**Testes:** `gradlew test` verde; `validateContent` 0 aviso; `testeDaDemo` 120 partidas, 0 falha; fumaça 57 áreas, semente 1, 0 falha, 0 ERROR. VT-01, VT-03, AT-16 e as sementes 2 e 3 não foram repetidos.

**Não resolvido:**
- Se o susto se percebe jogando, e se as falas soam bem, só o diretor julga.
- Com Luta 5 e 30, mirar o chefe não é melhor que bater no mais perto; a vantagem só aparece com Luta alta.
- Lutas de três contra um estreante sozinho continuam sem vitória no robô (já era assim).
- O pacote 0.4.0 é anterior às etapas 1 a 4 do combate.

**Próximo passo:** com o sim, etapa 5 do combate (ferida que fica: mão machucada rende menos no trabalho, e alguém repara).

## Armas que se jogam diferente (D-251)
**Feito (2026-12-26):** etapa 3 do combate de `demo/FECHAMENTO.md`.
- **Faca** curta e rápida, melhor em quem ergueu o braço; **martelo** lento, abre a guarda; **lança curta** alcança longe e segura quem avança, ruim de perto. Cajado ganhou alcance; machadinha ficou igual.
- **Guarda:** saqueador e desertor às vezes erguem os braços depois de apanhar. A placa ganha contorno de aço; o golpe comum mostra "aparou". Martelo, Q, E ou objeto de briga abrem.
- **Onde achar a lança:** banca do Posto e penhores de Azambuja (16 fichas). Antes não se conseguia.

**Como ver:** na estrada, console (F1): `dar lanca_curta`, `equipar lanca_curta`, `encontro saqueadores_estrada`; `guarda` faz todos erguerem os braços. Capturas: `docs/capturas/armas/` (`-Proteiro=armas`). Medida: `gradlew :tools:lutas -Pconfig=armas`.

**Testes:** 637 verdes; `validateContent` 0 aviso; `testeDaDemo` 120 partidas, 0 falha; fumaça 57 áreas × 3 sementes, 0 falha, 0 ERROR; VT-01 433/0; VT-03 192/0; AT-16 ok. A bateria do jogo oculto rodou com o martelo em dano 7; o valor final é 6, e os testes, as partidas e as capturas foram repetidos com ele.

**Bateria mais rápida:** as etapas do jogo oculto têm pastas próprias e rodam em até três processos `gradlew` ao mesmo tempo (`fumacaSemente1` + `vt03` + `at16`; `fumacaSemente2` + `vt01`; `fumacaSemente3`): 7 min em vez de 17.

**Não resolvido:**
- Se as três armas parecem diferentes na mão só se julga jogando.
- A pose de guarda some atrás da placa quando o inimigo está logo abaixo do jogador; o contorno de aço é o aviso principal.
- O robô não sabe manter distância: a lança rende mais na mão de gente do que na medida.
- O pacote 0.4.0 é anterior às etapas 1 a 3 do combate.

**Próximo passo:** com o sim, etapa 4 do combate (gente com medo: cada adversário tem coragem; derrubar o valentão espanta os outros).

## Briga não é guerra (D-250)
**Feito (2026-12-26):** etapa 2 do combate de `demo/FECHAMENTO.md`; contrato e espinha em `demo/BRIGA.md`.
- **Gente cai, não morre:** fica desacordada 45 s, pode ser revistada uma vez e vai embora. Matar é um ato à parte, com confirmação. Bicho e vulto morrem como antes.
- **Briga de mão:** punho por padrão, X saca a arma, R pede para parar. Garrafa e banquinho se agarram no chão, atordoam e quebram. Perder custa 1 h; dinheiro, só com quem rouba.
- **Três brigas:** bar de Fornal (sexta e sábado, 20–23 h), Coreto (20–23 h) e o cobrador da Rua das Lanternas.
- **Arte:** `golpe_soco` nas folhas do jogador, brigão, bêbado, garrafa e banquinho.
- **Placas:** com quatro ou mais inimigos à vista, só os que importam mostram o nome; os outros, uma barra fina.

**Como ver:** no bar de Fornal, console (F1): `encontro briga_bar`. Capturas: `docs/capturas/briga/` (`gradlew captures -Proteiro=briga`).

**Testes:** 629 verdes; `validateContent` 0 aviso; `testeDaDemo` 120 partidas, 0 falha; fumaça 57 áreas × 3 sementes, 0 falha, 0 ERROR; VT-01 414/0; VT-03 192/0; AT-16 ok (os 3 avisos de asset ausente são do próprio teste).

**Não resolvido:**
- Se a briga é divertida e se a dificuldade está certa (robô de punho: 49,5 % no bar) só se julga jogando.
- As falas da briga pedem leitura do diretor.
- O pacote 0.4.0 é anterior às etapas 1 e 2 do combate; refazer antes de entregar a quem vai testar.

**Próximo passo:** com o sim, etapa 3 do combate (armas que se jogam diferente: faca, martelo e lança curta).

## O golpe tem peso (D-249)
**Feito (2026-12-26):** etapa 1 do combate de `demo/FECHAMENTO.md`.
- **Aviso no chão:** uma cunha sai do inimigo para quem ele vai acertar e termina de encher quando o golpe sai. Lobo e cão avisam por mais tempo, e a voz do bicho agora vem no começo do golpe.
- **Impacto:** a tela para por um instante (0,05 a 0,11 s). Golpe comum sacode o corpo; golpe pesado (Q) joga o inimigo 0,9 m para trás e corta o golpe que ele armava. Lobo cede mais, vulto cede menos (`recoil` em `enemies.yaml`).
- **Som por material:** punho, corte, pancada e terra (no corpo do vulto).

**Como ver:** na estrada, console: `encontro saqueadores_estrada`, `puxar 1.2`; com arma: `dar machadinha`, `equipar machadinha`. Capturas: `docs/capturas/peso/` (`-Proteiro=peso`).

**Testes:** 609 verdes; `validateContent` 0 aviso; `testeDaDemo` 120 partidas, 0 falha; fumaça 57 áreas × 3 sementes, 0 falha, 0 ERROR; VT-01 414/0; VT-03 192/0; AT-16 ok.

**Não resolvido:**
- O tempo da pausa, o recuo e os sons só se julgam jogando e ouvindo: faltam os olhos e os ouvidos do diretor.
- Com muitos inimigos juntos, as placas de nome se amontoam e cobrem os corpos.
- O pacote 0.4.0 é anterior a esta etapa; refazer antes de entregar a quem vai testar.

**Próximo passo:** com o sim, etapa 2 do combate (briga não é guerra: punho, garrafa e banco; quem apanha foge ou pede para parar).

## O pacote da demo com as casas (D-247)
**Feito (2026-12-26):**
- **Pacote 0.4.0 refeito** com as três ondas de casas, a Rua das Lanternas e os serviços da noite: `game-client/build/package/DividaDeSal-0.4.0-win.zip`, 187 MB.
- **`bench` sem ocupar a tela (D-248):** mede em 1920×1080 com a janela oculta; `-Ptela` volta à tela cheia. Medida com janela 0x0 sai marcada como INVÁLIDO.
- **Desempenho medido** (RX 6650 XT, 5 s por cena, média / 1 % pior em FPS; antes: 22/12, em tela cheia):

| Cena | Agora | Antes |
|---|---|---|
| Vila, meio-dia, zoom 1 | 446 / 229 | 378 / 244 |
| Vila, meio-dia, vista mais aberta | 236 / 140 | sem medida |
| Brasa-Velha, 22 h | 1237 / 634 | 1318 / 664 |
| Fornal, o Meio, meio-dia | 1649 / 683 | 1741 / 855 |
| Fornal, o Fundo, 22 h | 1190 / 649 | 1223 / 659 |
| Rua das Lanternas, 22 h, vista mais aberta | 952 / 531 | sem medida |
| Casa de Silvana, 20 h | 2391 / 872 | sem medida |

- `OUTRO-PC.md` citava o executável e a pasta de logs com o nome antigo.

**Testes:** 607 verdes; `validateContent` 0 aviso; `testePacote` ok (40 s, 4 áreas, 0 ERROR, janela oculta). Fumaça, VT-01, VT-03, AT-16 e `testeDaDemo` não foram repetidos: valem os da D-246, e o código mudou só no `--bench`.

**Não resolvido:**
- O desempenho foi medido com o PC em uso e só nesta placa; falta uma máquina fraca.
- As falas das casas pedem leitura do diretor.

**Próximo passo:** duas pessoas jogarem (`docs/expansao/demo/TESTE.md`); abrir o pacote noutro PC (`OUTRO-PC.md`); só então a etiqueta `v0.4.0`.

## As catorze portas de Brasa-Velha (D-246)
**Feito (2026-12-26):** onda 3 de `CASAS-ABERTAS.md`; espinha em `docs/expansao/demo/BRASA-CASAS.md`. Com ela, toda porta do censo responde.
- **Cinco casas se abrem:** Mina, Mestra Silvana, Teodoro, Quirino e a dos cobradores Rui e Vicente. As outras nove respondem pela porta.
- **Rotinas novas:** os seis moradores passam a noite em casa e dormem na cama, à vista. Antes sumiam na porta.
- **Seis móveis:** cama de tijolo morno, caixão, estante de tijolos com nome, mesa e varal de mapas, risco de giz.
- No Cadinho, quem bebe pode se sentar no banco de tijolo.
- **Dois defeitos antigos corrigidos** nos interiores da cidade: móvel ficava translúcido sem cobrir o jogador, e o fogareiro aceso não iluminava.

**Como ver:** ir a Brasa-Velha (console: `area brasa_velha`). Teodoro recebe das 17 às 19 h, Silvana das 19 às 21, os cobradores das 19 às 22, Quirino das 22 à meia-noite. Mina, das 18 às 21, só abre a conhecidos: `opiniao mina 12`. Capturas: `docs/capturas/casas_brasa/` (`-Proteiro=casas_brasa`).

**Testes:** 607 verdes (`CasasTest` tem 22); `validateContent` 0 aviso; `testeDaDemo` 120 partidas, 0 falha; fumaça 57 áreas × 3 sementes, 0 falha, 0 ERROR; VT-01 416/0; VT-03 192/0; AT-16 ok; 12 capturas, 0 problema de limites. Crônicas de referência regravadas: só o hash mudou.

**Não resolvido:**
- As falas das catorze portas e as aberturas novas pedem leitura do diretor.
- Juna, Dalva, Abdon, Tisa e Nonô ainda dormem fora de cena.
- `local.properties` ainda pede 5 Blender ao mesmo tempo; o limite combinado é 3. Usar `-Pprocessos=3`.
- Desempenho não medido; pacote 0.4.0 não refeito.

**Próximo passo:** com o sim, medir o desempenho e refazer o pacote da demo com as três ondas de casas dentro.

## As oito portas do Fundo e do Meio de Fornal (D-245)
**Feito (2026-12-26):** onda 2 de `CASAS-ABERTAS.md`; espinha em `docs/expansao/demo/FORNAL-CASAS.md`.
- **Cinco casas se abrem:** Brill, Olga Pruss, Rassen, Hask e Rosa Trenk. Dois cortiços só respondem pela porta. Hask ganhou casa: a porta dele era um ponto solto no meio da rua.
- **Seis moradores novos**, com corpo próprio, rotina, falas e recusas. Hask e Trenk jantam, trabalham e dormem em casa.
- **O traçado se vê:** em qualquer desfecho de `c3_tracado`, as duas casas do lado leste se esvaziam. Os Brill vão para o cortiço; Olga vai morar com os Rassen, de quem falava mal.
- **Quatro móveis:** mesa de dormente, mudança amarrada, prelo e esteiras.

**Como ver:** novo jogo com **O operário de Fornal**; de dia, bater nas portas do lado leste do Fundo e no cortiço do outro lado do canal. Hask e Trenk só abrem a conhecidos. Console: `area fornal_casa_brill`, `opiniao fn_trenk 6`, `arco c3_tracado sem_greve` e depois `area fornal_casa_rassen`. Capturas: `docs/capturas/casas_fornal/` (`-Proteiro=casas_fornal`).

**Testes:** 603 verdes (`CasasTest` tem 18); `validateContent` 0 aviso; `testeDaDemo` 120 partidas, 0 falha; fumaça 52 áreas × 3 sementes, 0 falha, 0 ERROR; VT-01 417/0; VT-03 192/0; AT-16 ok; 13 capturas, 0 problema de limites. Crônicas de referência regravadas: nenhum arco mudou.

**Não resolvido:**
- As falas dos seis moradores e das oito portas pedem leitura do diretor.
- O robô curioso nunca falou com nenhum dos seis em 120 partidas: as falas foram provadas em teste, não em jogo corrido.
- O corpo adormecido continua com o braço erguido e sem coberta.
- `local.properties` ainda pede 5 Blender ao mesmo tempo; o limite combinado é 3. Usar `-Pprocessos=3`.
- Desempenho não medido; pacote 0.4.0 não refeito.

**Próximo passo:** com o sim, a onda 3 de `CASAS-ABERTAS.md`, Brasa-Velha: quatro ou cinco cômodos, o resto só a voz.

## A conta de Lídia e o balcão sem etiqueta (D-244)
**Feito (2026-12-26):** a onda 1 de Fornal está completa.
- **História de Lídia:** anda sozinha, do dia 3 ao 25, com quatro fins. O jogador pode emprestar dinheiro, cobrar a aliança que Celeste vendeu, ou entregar Lídia. Quem sai da Casa muda de casa e de trabalho.
- **Penhores:** Azambuja reconhece peça roubada e só a compra de quem já voltou para buscar o que deixou.
- Coisa roubada não se vende mais a comerciante da mesma cidade do dono.

**Como ver:** novo jogo com **O operário de Fornal**; do dia 4 em diante, na Casa, depois das 18 h, sentar com Lídia. O livro da Casa fica aberto das 5 às 13 h. Console: `arco l1_lidia conta` (ou `homem`, `acerto`), `conversa lidia_reck`, `opiniao baltasar_azambuja 6`. Capturas: `docs/capturas/lidia/` (`-Proteiro=lidia`).

**Testes:** 599 verdes (novo: `LidiaTest`); `validateContent` 0 aviso; `testeDaDemo` 120 partidas, 0 falha; fumaça 47 áreas × 3 sementes, 0 falha, 0 ERROR; VT-01 416/0; VT-03 192/0; AT-16 ok; 7 capturas, 0 problema de limites. Crônicas de referência regravadas: entrou só o arco de Lídia.

**Não resolvido:**
- As falas de Lídia, Celeste e Azambuja pedem leitura do diretor. O retrato dela é provisório.
- Nas partidas do robô, a conta riscada por Celeste nunca aconteceu; só foi provada em teste próprio.
- Desempenho não medido; pacote 0.4.0 não refeito.

**Próximo passo:** com o sim, as casas do Fundo e do Meio de Fornal (onda 2 de `CASAS-ABERTAS.md`).

## O bairro de baixo e as nove casas de Covelas (D-243)
**Feito (2026-12-26):**
- **Bairro de baixo:** além do muro da Rua das Lanternas há telhados, com janelas acesas à noite. Acabou o muro sobre o escuro.
- **Nove casas de Covelas** se abrem: Doran, Anselmo, Lauro, Ciro, Firmino, Gil, Celi, Bento e Pipo, e a vazia. Cada uma tem regra de porta, falas próprias, detalhes para examinar e uma coisa que o dono não conta.
- **Gente dorme na cama:** nove moradores e sete corpos de Fornal; todos deitam no meio do colchão.
- **Sete móveis** da vila, e a enxada de Bento e a pá de Firmino sem corte no alto do golpe.

**Como ver:** novo jogo em Covelas. Ao meio-dia quase todo dono almoça em casa; às 13 h, a casa vazia. Console: `hora 12`, `area vila_casa_ciro`, `hora 2`. Capturas: `docs/capturas/casas_covelas/`, `docs/capturas/dormir_covelas/`, `docs/capturas/telhados/`.

**Testes:** 593 verdes (novos em `CasasTest`, que tem 14); `validateContent` 0 aviso; `testeDaDemo` 120 partidas, 0 falha; fumaça 47 áreas × 3 sementes, 0 falha, 0 ERROR (rodada antes do último ajuste de desenho, o do corpo no meio da cama); VT-01 427/0; VT-03 192/0; AT-16 ok; 26 capturas, 0 problema de limites. Crônicas de referência regravadas: nenhum arco mudou.

**Não resolvido:**
- As falas e os textos das nove casas pedem leitura do diretor.
- O corpo adormecido fica com o braço erguido e sem coberta por cima.
- Desempenho não medido; pacote 0.4.0 não refeito.
- Só abre um jogo por vez nas verificações: montar o atlas gasta memória demais para dois ou três juntos.

**Próximo passo:** com o sim, a história de Lídia e a venda de coisa roubada nos Penhores; depois as casas do Fundo e do Meio de Fornal.

## Fornal grande, onda 1: o que se faz nos lugares da noite (D-242)
**Feito (2026-12-26):** os seis lugares da Rua das Lanternas têm serviço.
- **Penhores:** deixar uma peça e buscar em sete dias; vencida, vai para a vitrine pelo dobro.
- **Barbeiro:** corte de dia; das 19 h em diante, dados valendo até 20 e dez fichas emprestadas. Quem não paga encontra um cobrador na rua, à noite.
- **Pensão:** cama a uma ficha, furto de bolsa e cinco bilhetes do homem do outro turno.
- **Banhos, Coreto e Casa:** três águas; espetáculo, aposta e luta com Davi; conhaque e a mesa de escuta.
- Sete conversas novas com retrato. Na tela de conversa, com três ou mais opções as falas anteriores saem, para a escolha caber.

**Como ver:** novo jogo com **O operário de Fornal**, beco depois do bar, das 19 às 23 h. Console: `dinheiro 30`, `conversa davi_roth`. Capturas: `docs/capturas/servicos/` (`-Proteiro=servicos`).

**Testes:** 589 verdes (novo: `ServicosDaNoiteTest`, 9); `validateContent` 0 aviso; `testeDaDemo` 120 partidas, 0 falha; fumaça 38 áreas × 3 sementes, 0 falha, 0 ERROR; VT-01 410/0; VT-03 192/0; AT-16 ok; 11 capturas, 0 problema de limites.

**Não resolvido:**
- Os sete retratos são bustos do Blender, provisórios: a Dreamina está sem créditos. Pedidos prontos em `tools/dreamina/retratos_lanternas.sh`.
- Conversas novas pedem leitura do diretor. O equilíbrio de preços só foi medido no ringue (operário novato vence 21 de 60).
- A luta com Davi é por escolhas, não em tempo real. O cobrador usa o corpo do saqueador.
- Faltam a história de Lídia e a venda de coisa roubada nos Penhores. Desempenho não medido; pacote 0.4.0 não refeito.

**Próximo passo:** o fundo ao sul da rua; depois as casas de Covelas.

## Fornal grande, onda 1: falas curtas sem filtro e gente nos lugares da noite (D-240, D-241)
**Feito (2026-12-26):**
- **Conversa curta em cima da cabeça**, sem tela nem retrato, no jogo inteiro: 258 frases de passante e recusas próprias para toda gente com nome. Mudam com quem fala, lugar, hora, origem do jogador e insistência.
- **Dez moradores** nos seis lugares da noite, com rotina e falas; fregueses na Casa, no Coreto e nos banhos.

**Como ver:** clicar em qualquer pessoa da rua; clicar três vezes na mesma. Console: `cutucar 3`, `opiniao bento -30`. Capturas: `docs/capturas/falas_curtas/` (`-Proteiro=falas_curtas`).

**Testes:** 580 verdes (novo: `FalasCurtasTest`); `validateContent` 0 aviso; fumaça 38 áreas × 3 sementes, 0 falha, 0 ERROR; VT-01 413/0; VT-03 192/0; AT-16 ok; 13 capturas, 0 problema de limites. Seis testes antigos foram ajustados porque a conversa de uma frase agora é balão.

**Não resolvido:**
- Nos lugares da noite ainda não se bebe, penhora, aposta nem dorme: só se fala.
- Os dez usam corpo de figurante. O fundo ao sul da rua continua escuro.
- Falas e nomes pedem leitura do diretor. Desempenho não medido; pacote 0.4.0 não refeito.

**Próximo passo:** serviços dos lugares da noite (penhor, mesa do barbeiro, cama, banho, luta), o fundo ao sul, depois as casas de Covelas.

## Fornal grande, onda 1: móveis e piloto das casas abertas (D-238, D-239)
**Feito (2026-12-25):**
- **Os onze móveis:** não há mais bloco cinza na Rua das Lanternas nem nos seis interiores.
- **Casas abertas:** as cinco casas comuns da rua respondem à porta. Em quatro se entra; seis moradores novos, com rotina e falas soltas. Eles recusam, ignoram, avisam e põem para fora.
- **Projeto do objetivo longo** (toda porta responde): `docs/expansao/demo/CASAS-ABERTAS.md`.

**Como ver:** novo jogo com **O operário de Fornal**, beco depois do bar, Rua das Lanternas. Bater na casa do varal de dia e passar dos lençóis; bater na casa das janelas tapadas; descer ao porão antes das 18 h. Capturas: `docs/capturas/casas/` (`-Proteiro=casas`).

**A decidir:** o tom está certo (seis segundos de aviso, um a três dias de porta fechada)? A próxima onda é Covelas?

**Testes:** 573 verdes (novo: `CasasTest`, 10); `validateContent` 0 aviso; fumaça 38 áreas × 3 sementes, 0 falha, 0 ERROR; VT-01 414/0; VT-03 192/0; AT-16 ok; 14 capturas, 0 problema de limites. Crônicas de referência regravadas: só o hash mudou.

**Não resolvido:**
- Nomes e falas dos seis moradores pedem leitura do diretor.
- Os moradores usam o corpo de figurantes que já existiam: o mesmo rosto pode passar na rua.
- Os seis lugares da noite (Casa de Dona Celeste, pensão e os outros) ainda não têm gente com nome.
- Ao sul a rua acaba num muro sobre o escuro. A roupa da corda não balança.
- Desempenho não medido; pacote 0.4.0 não refeito.

**Próximo passo:** com o sim, o fundo ao sul e a gente da Casa de Dona Celeste e da pensão; depois as casas de Covelas.

## Fornal grande, onda 1: a rua inteira com arte e o dia de sol (D-236, D-237)
**Feito (2026-12-25):**
- **Dia de sol em Fornal:** o domingo costuma abrir, com luz própria, gente à toa na rua e falas de quem mora lá.
- **As dez fachadas que faltavam:** Coreto, banhos, barbeiro, penhores, pensão, três casas comuns e dois corpos de fundos. Não há mais bloco cinza na rua; nos interiores ainda há 11 móveis.

**Como ver:** novo jogo com **O operário de Fornal**; o primeiro domingo é o dia 7. Capturas: `docs/capturas/dia_de_sol/` e `docs/capturas/lanternas_fachadas/`. Console: `clima sol` mostra só a luz; `avancar 144` leva ao domingo.

**Testes:** 563 verdes (novo: `DiaDeSolTest`); `validateContent` 0 aviso; fumaça 34 áreas × 3 sementes, 0 falha, 0 ERROR; VT-01 409/0; VT-03 192/0; AT-16 ok; 14 capturas, 0 problema de limites.

**Não resolvido:**
- Ninguém com nome mora na rua: sem fala, serviço nem horário de porta.
- Os interiores ainda têm móveis em bloco cinza.
- Ao sul a rua acaba num muro sobre o escuro, e isso aparece mais no dia de sol.
- As 22 falas novas precisam da leitura do diretor.
- A roupa da corda não balança, e as janelas acendem todas juntas.
- **Desempenho não medido:** o `bench` rodou com a janela minimizada (0x0) e os quadros por segundo não valem. Chamadas de desenho: 18 na rua à noite, contra 33 no Fundo. Repetir com a tela livre: `gradlew :game-client:bench -Parea=fornal_lanternas -Pcmds="hora 22;tp 62 24;zoom 0"`.

**Próximo passo:** os 11 móveis, o fundo ao sul da rua, depois a gente da Casa de Dona Celeste e da pensão. O pacote 0.4.0 não foi refeito.

## Fornal grande, onda 1: as duas primeiras fachadas (D-235) — aprovadas
**Feito (2026-12-25):** a Casa de Dona Celeste e a casa do varal, vizinhas, com arte do Blender no lugar dos blocos cinza. O resto da rua continua cinza até a aprovação.

**Como ver:** novo jogo com **O operário de Fornal**, beco depois do bar, subir a rua; melhor depois das 20 h. Capturas: `docs/capturas/lanternas_fachadas/` (`-Proteiro=lanternas_fachadas`).

**A decidir:** este visual serve de medida para o resto da rua?

**Testes:** 561 verdes; `validateContent` 0 aviso; fumaça 34 áreas × 3 sementes, 0 falha, 0 ERROR; VT-01 411/0; VT-03 192/0; AT-16 ok; 8 capturas, 0 problema de limites. Verificação em paralelo: fumaça das três sementes com VT-01 + AT-16, depois testes e VT-03.

**Não resolvido:**
- A roupa da corda não balança com o vento; a do quintal balança.
- As janelas acendem todas juntas ao anoitecer, como no resto de Fornal; a casa não muda com a hora em que estaria aberta.
- Quase toda a face leste fica atrás do vizinho; ela é mais simples de propósito.
- O desempenho da rua só será medido com a arte toda.

**Próximo passo:** com o sim, as outras três casas comuns, os fundos e as cinco fachadas de lugar (pensão, barbeiro, penhores, banhos, Coreto); depois móveis, gente e falas.

## Fornal grande, onda 1: a Rua das Lanternas em mapa cinza (D-234) — aprovada
**Feito (2026-12-25):** os três planos da D-233 aprovados ("gostei do que você planejou sobre a política"). Rua nova de 84 × 50 m, em três degraus (rua pobre, rua das casas da noite, largo do teatro), com quintal, seis interiores nos quais já se entra (pensão, barbeiro, penhores, Casa de Dona Celeste, banhos, Coreto) e movimento que cresce às 17 e às 20 h. O que não tem arte aparece como bloco cinza com nome, no tamanho real.

**Como ver:** novo jogo com **O operário de Fornal**; sair da oficina, ir para leste até o beco logo depois do bar e clicar na entrada. A outra ponta sai no extremo leste do Fundo. Melhor depois das 20 h. Capturas: `docs/capturas/lanternas/contato.png` (`-Proteiro=lanternas_cinza`).

**A decidir:** o tamanho (rua, largo e cômodos) está bom, grande ou pequeno?

**Testes:** 561 verdes (novo: `LanternasTest` anda a rua inteira e entra e sai das seis portas); `validateContent` 0 aviso; fumaça 34 áreas × 3 sementes, 0 falha; VT-01 406/0; VT-03 192/0; AT-16 ok. Depois disso só uma casa dos fundos andou 1 m; aí rodaram de novo o validador, `LanternasTest`, `MultidaoTest` e as capturas.

**Não resolvido:**
- Ninguém com nome mora ali ainda: não há fala, serviço nem horário de porta.
- Ao sul a rua acaba num muro sobre o escuro; falta o desenho dos telhados do Fundo lá embaixo.
- A entrada do beco só se percebe passando o mouse; na arte ganha uma lanterna.
- O desempenho não foi medido: com blocos cinza a medida não vale.

**Próximo passo:** com o tamanho aprovado, a arte de duas fachadas (Casa de Dona Celeste e uma casa comum), e parar de novo. O pacote 0.4.0 não foi refeito; não refazer enquanto houver bloco cinza.

## Nome novo, executável e planos (D-232, D-233) — aprovados
**Feito (2026-12-25):** o jogo virou **Dívida de Sal** e a vila, **Covelas**; logotipo e ícone novos; "Dívida de Sal.exe" na área de trabalho, que sempre abre a versão atual do `main`.

**A aprovar:** `docs/expansao/demo/FECHAMENTO.md`, `docs/expansao/demo/FORNAL-GRANDE.md`, `docs/expansao/v0.5/PLANO.md`.

**Próximo passo:** com o sim do diretor, onda 1 de Fornal (Rua das Lanternas), só o mapa cinza, e parar para ele andar.

## Etapa 9: os primeiros estreantes (D-229 a D-231) — PARADA, para o diretor jogar
**Feito (2026-12-25):** quatro agentes revisaram a demo: dois jogaram os primeiros dias (um por origem), um leu o código e um leu 666 textos. Tudo o que acharam foi corrigido, menos o que está em "Não resolvido".
- **Dormir** pela cama, das 19 às 5 h, nas duas origens; no Cadinho, Ilda aluga cama.
- **Pergunta já respondida** some por 12 dias, com qualquer redação.
- **Assembleia de Fornal** aparece para quem pede para ver; **prensa** resolve no dia certo; **falta e multa** têm aviso e desconto.
- **Dinheiro com destino:** rodada, barril da festa, sal adiantado, caixa da greve, coleta.
- Mapa de Fornal, caderno, ícones, calendário (o ano começa em Colheita), Celi, Pipo, Lina, Ibbo, Oren, Hask.

**Como ver:** novo jogo; depois das 19 h, clicar na sua cama na oficina. Perguntar algo a Lina e voltar no dia seguinte. Capturas: `gradlew :game-client:captures -Proteiro=estreantes`.

**Testes:** 560 verdes; `validateContent` 0 aviso; `testeDaDemo` 120 partidas, 0 falha; fumaça 3 sementes, 0 ERROR (a semente 1 repetida no código final); VT-01 411/0; VT-03 e AT-16 ok; cama e portas conferidas com clique real; pacote 0.4.0 refeito e aberto (183 MB). VT-01, AT-16 e as sementes 2 e 3 rodaram antes do último ajuste, que só alargou o clique da cama.

**Não resolvido:**
- 22 itens usam ícone emprestado; Fornal não tem mapa desenhado, só a lista dos lugares.
- Os estreantes eram agentes: não ouvem o som nem dizem se é divertido. Não jogaram a festa, a comitiva, viagem nem combate.
- Quem vira a noite sem jantar amanhece com fome 100 e ganha metade, e o bilhete da paga não diz o motivo.
- De manhã a praça fica quase vazia, e a abertura promete "gente que fala demais".

**Próximo passo:** o diretor e mais uma pessoa jogarem (`docs/expansao/demo/TESTE.md`), abrir o pacote em outro PC (`OUTRO-PC.md`) e só então criar a etiqueta `v0.4.0`.

## O mapa se examina (D-227)
**Feito (pedido de 2026-12-22):**
- **124 coisas para examinar** nas áreas do jogo, com 211 textos que mudam com a hora, o tempo e a história. Clique para ler; **Alt** mostra o nome das que estão por perto.
- **25 objetos novos** no cenário, em 46 lugares: altar de bonés, amarelinha, quadros de avisos, velas no forno sete, botas na beira do canal.
- Vinte têm uma segunda camada para quem tem Observação. Algumas se ligam entre si, sem aviso.

**Depois (D-228):** 46 reações de 37 pessoas ao que o jogador examinou ou mexeu, a partir da segunda conversa. Exemplo: ler ou levar a carta da praça e falar com Lina duas vezes.

**Como ver:** andar pela praça de Pedra-Mansa e segurar Alt. Console: `examinar poco_vila`, `nomes`. Capturas em `docs/capturas/detalhes/` (`-Proteiro=detalhes`). Formato em `CONTENT.md`, "Detalhes".

**Testes (com a D-228):** 545 verdes; `validateContent` 0 aviso; fumaça 27 áreas × 3 sementes, 0 falha, 0 ERROR; VT-01 408/0; VT-03 176/0; AT-16 ok; `testeDaDemo` 120 partidas, 0 falha. Tempo: 6 min 32 s, com `fumacaSemente1`, `2`, `3` e VT-01 + AT-16 em quatro processos, e depois testes e VT-03 em dois.

**Não resolvido:** os robôs não julgam texto; as 211 descrições precisam da leitura do diretor. As trocas de texto por etapa de história foram validadas, mas não vistas uma a uma no jogo.

## Mais jogo, sem infantilizar (D-226)
**Feito (pedido de 2026-12-22):**
- **Mentira**, jogo de dados de blefe, com seis pessoas: Lauro e Ciro na taverna, Ilka e Emil no bar de Fornal, Quirino e Teodoro no Cadinho. Vale dinheiro; cada um tem um gesto quando blefa; dá para trapacear e ser pego.
- **28 imprevistos** no meio dos trabalhos, com risco em palavras e consequência. O primeiro serviço da partida sempre tem um.

**Como ver:** novo jogo, trabalhar para Avel de manhã; depois das 19 h, taverna, falar com Ciro ou Lauro, "Joga uma de Mentira?". Console: `mentira ciro 2`, `imprevisto inc_barril`. Capturas em `docs/capturas/jogo/` (`-Proteiro=jogo`).

**Testes:** 537 verdes; `validateContent` 0 aviso; fumaça 27 áreas × 3 sementes, 0 falha, 0 ERROR; VT-01 365/0; VT-03 176/0; AT-16 ok; `testeDaDemo` 120 partidas, 0 falha. Um jogador sensato que não lê gestos ganha 45 % de Lauro e 58 a 68 % dos outros.

**De ouvido:** `assets/audio/livre/efeitos/dados_1.ogg` a `dados_3.ogg` e `copo_1.ogg`.

**Não resolvido:** se ficou divertido, só jogando. O combate não mudou, e o dinheiro ainda sobra no fim (trabalhador: ~985 cobres no dia 60).

**Tempo da verificação:** em três processos ao mesmo tempo (fumaça; VT-01 + AT-16; testes + `testeDaDemo`) e VT-03 sozinho no fim: 10 min, contra 13 e meio em série.

## Vida no mapa (D-215) — para o diretor olhar
**Feito (pedido de 2026-12-22, enquanto não dá para testar com gente):**
- Dez bichos em dez áreas (`assets/config/fauna.yaml`): galinhas ciscam e correm do jogador, a choca anda com quatro pintinhos no moinho, pombos e corvos levantam voo e voltam, ovelhas pastam, gatos sentam e dormem. À noite dormem ou vão embora.
- O cachorro do pomar (`h1_frutas`) e o gato do telhado da caldeira (`m_gato`) aparecem onde a história os deixou.
- Brasa-Velha com moradores de passagem (cinco aparências, quatro faixas do dia) e 24 falas novas.

**Como ver:** `gradlew :game-client:captures -Proteiro=vida` ou jogar; os bichos somem com a opção de detalhes do ambiente desligada.

**Testes:** 508 testes verdes (6 novos, `FaunaTest`); `validateContent` 0 aviso; fumaça 27 áreas × 3 sementes, 0 falha, 0 ERROR; VT-01 388/0; VT-03 176/0; AT-16 ok; capturas em `docs/capturas/vida/`, 0 problema de limites. A ordem de desenho de cada ator agora fica guardada enquanto ele não se move: a vila com bichos deu ~400 FPS contra ~340 sem eles antes da mudança (medidas fora de tela cheia, só comparáveis entre si).

**Depois (D-216):** voz dos bichos (galinha, galo de manhã cedo, ovelha, gato, cachorro, corvo, asas do bando); clicar no gato ou no cachorro de Celi faz carinho; o cachorro manca; viajantes na estrada de dia; corrigido um NPC que podia aparecer com o desenho de um bicho.

**Depois (D-217, D-218):** árvores e mato balançam com o vento (`docs/capturas/vida/vento.gif`); o trabalho se ouve (martelo em séries, enxada, fardo, água, louça, papel).

**Fornal (D-219):** a roupa do varal balança (`docs/capturas/vida/varal.gif`) e há ratos à noite perto dos postes.

**Gente e chuva (D-220):** quem está à toa vira para quem chega; a chuva bate no chão em anéis e tem som, abafado dentro de casa (D-221; ouvir `assets/audio/livre/ambiente/chuva*.ogg`).

**Bichos na chuva e sons de lugar (D-222, D-223):** pombos vão embora e galinhas se encolhem na chuva forte; forja e lareiras crepitam, o moinho range (ouvir `ambiente/lugar_*.ogg`).

**Corrigido (D-224):** gente e bicho que saíam pretos ou translúcidos perto da borda escura do mapa; cursor do tema em escala 3.

**Corrigido (D-225):** a chuva e os sons da forja e do moinho não seguem mais para o menu principal.

**Pacote refeito em 2026-12-22, 19h50, com a D-226** (`testePacote` ok, 183 MB). Antes: 18h47, com tudo até a D-225 (o anterior era das 16h48, sem D-216 a D-224): `gradlew verificar` verde em 13 min 28 s (fumaça 27 áreas × 3 sementes, 0 falha, 0 ERROR; VT-01 433/0; VT-03 176/0; AT-16 ok; `validateContent` 0 aviso) e `testePacote` ok, 183 MB. O silêncio no menu não tem teste próprio: conferir de ouvido.

**Para conferir de ouvido** (não escuto): `assets/audio/livre/efeitos/bicho_*.ogg` (17) e `oficio_*.ogg` (20). Volumes em `assets/config/fauna.yaml` e `oficios.yaml`.

## Parada da etapa 10 da demo (entrega) — aprovação
**Feito (D-213):**
- Versão **0.4.0**; `game-client/build/package/Etrava-0.4.0-win.zip` (~180 MB), com ícone, `LEIA-ME.txt` e `LICENCAS.md`.
- `gradlew :game-client:testePacote`: extrai o zip numa pasta com espaço e acento, sem Java no ambiente e com perfil vazio, e joga 40 s. Passou.
- Menu: "Demo · Os primeiros sessenta dias" (dizia "Capítulo I").
- Texto em `docs/expansao/demo/APRESENTACAO.md`; capturas em `docs/capturas/demo10/`; roteiro do outro PC em `docs/expansao/demo/OUTRO-PC.md`.

**Testes:** 502 testes verdes; `validateContent` ok; fumaça 27 áreas × 3 sementes, 0 falha, 0 ERROR; VT-01 343/0; VT-03 176/0; AT-16 ok. Tempo: a fumaça pode rodar junto com VT-01 + AT-16 (sobraram 5 GB de memória); o VT-03 roda sozinho.

**Depois da parada (D-214):** retratos reimportados com tons de pele iluminada (a mancha da Marta sumiu); pacote e capturas refeitos, 502 testes verdes e `testePacote` ok.

**Antes de publicar para qualquer um:** 62 entradas do manifesto (retratos e ilustrações da Dreamina) dizem "conferir termos de uso comercial"; é a pendência L1. Lido em 2026-12-22 (termos de 22/01/2026, https://dreamina.capcut.com/clause/dreamina-terms-of-service?lang=en): a seção 8 diz que as imagens geradas são de quem as gerou, mas as seções 1 e 7 falam em uso não comercial do serviço e do conteúdo dele. Fica ambíguo para vender; a parte do Brasil não foi lida na íntegra. Decisão do diretor.

**Falta (só com gente):** as duas pessoas jogando (`TESTE.md`), o pacote noutro PC (`OUTRO-PC.md`), as correções do que aparecer e, por último, a etiqueta `v0.4.0`.

## Etapa 9 da demo (teste geral) — esperando as duas pessoas jogarem
**Feito (D-212):**
- `gradlew :tools:testeDaDemo`: 120 partidas de 60 dias (duas origens, 20 sementes, três jeitos de jogar), **0 falhas**. Relatório em `build/relatorio/demo.md`.
- 502 testes dos três módulos verdes; `validateContent` 0 aviso.
- Roteiro para as duas pessoas que vão jogar: `docs/expansao/demo/TESTE.md`.

- **Jogo com janela oculta:** fumaça 27 áreas × 3 sementes, 0 falha, 0 ERROR; VT-01 434/0; VT-03 176/0; AT-16 ok.
- **Desempenho** (1920×1080, RX 6650 XT, média / 1 % pior em FPS): vila de dia 378 / 244; Brasa-Velha à noite 1318 / 664; Meio de dia 1741 / 855; Fundo à noite 1223 / 659; Fundo de dia com 60 figurantes ~1500 / ~800 (três medidas). Um quadro isolado de 41 ms no Fundo não se repetiu.

**Falta:** as duas pessoas jogando (`docs/expansao/demo/TESTE.md`) e as correções do que aparecer. O jogo não foi medido numa máquina fraca.

**Observado:**
- O dinheiro sobra para quem só trabalha: ~990 cobres (Pedra-Mansa) ou ~300 fichas (Fornal) no dia 60.
- A prensa de Fornal termina mal em 61 % das partidas (peso desenhado no F6); conversar com o turno reduz.
- O arco `achados` fica em espera quando o jogador não aprende a prática; não é problema.
- De Fornal não sai rota de viagem: o operário passa a demo inteira lá.

## Parada dos pedidos antes da etapa 9 (D-210, D-211) — aprovada
**Feito:**
- **Venda só no ponto** (D-210): Marta só vende na taverna, e assim com cada comerciante (`at` em `merchants`).
- **Respostas do jogador mudam** (D-210): cada abertura tem a resposta própria (2.722), metade com réplica; as perguntas que se repetem têm três redações.
- **Retratos de Fornal** (D-210): os 10 bustos do Blender trocados por retratos da Dreamina.
- **Fornal maior** (D-211): Fundo 96×59 (canal, duas pontes, cais, pátio, armazém), Meio 84×40, quatro interiores novos (dormitório, lavanderia, armazém, tornearia) e os antigos mobiliados (13 móveis novos).
- **Gente fazendo coisa:** figurantes conversam em roda, fazem fila, sentam, trabalham, param nas bancas e entram por portas. Esperar ou dormir refaz a rua na hora nova.
- **O que fazer:** a prensa para no primeiro turno; três anotações no caderno desde o começo; trabalhos com Emil (Meio, 7h–13h45), Lom (cortiço, 9h–17h) e Trenk (Meio, 8h–14h45, Ofício 20). A ponte de ferro fecha de verdade por volta do dia 12.

**Testes:** `:core-sim:test`, `:tools:test`, `:game-client:test` verdes; `validateContent` 0 aviso; fumaça 27 áreas × 3 sementes, 0 falha, 0 ERROR; VT-01 passou; VT-03 176/0; AT-16 ok. (Rodados em separado, não pelo `gradlew verificar`: a máquina ficou sem memória com dois ao mesmo tempo.)

**Como ver:** novo jogo, operário de Fornal; caderno (J), turno na caldeiraria, depois a escada para o Meio e a ponte para a outra margem. Capturas em `docs/capturas/d211/` (roteiro `fornal_d211`).

**Problemas conhecidos:**
- Saves feitos em Fornal antes desta mudança continuam abrindo; o arco da prensa neles segue o prazo antigo.
- Os interiores novos não têm personagem com nome nem conversa própria: são lugares com figurantes. Os trabalhos ficam com Emil, Lom e Trenk.

## Parada da etapa 8 da demo (começo e acabamento) — aprovação
**Feito (D-209):**
- **Começo mais claro:** no novo jogo, uma página com o nome da origem, três parágrafos que apontam o primeiro passo pelo mundo (o aprendiz: Avel e o eixo torto, a praça; o operário: o apito das seis, a caldeiraria, a multa das seis e meia), como andar e conversar e as teclas no rodapé. Texto em `content/origins/*.yaml` (`opening`). "Anotado no caderno (J)" e "Lugar anotado no caderno (J)".
- **Retratos de Fornal:** os 12 que faltavam agora existem. Dreamina: o operário e Hedda Lom (acabaram os créditos no terceiro). Blender (busto): supervisor, Ilka, Gerst, Jonas, Emil, Ruhl, Varn, Adal, Trenk e a ambulante. Prancha: `docs/capturas/demo8/retratos_fornal.png`.
- **VT-03 estável:** 176 medidas, 0 falha, mínimo 0,62 (antes, 1 a 4 falhas que mudavam a cada rodada). Causas e correções na D-209: figurante na frente ("coberto"), marco translúcido em Brasa (ponto 1 m a oeste), piso de presença de dia (personagens um pouco mais destacados do chão claro; `docs/capturas/demo8/luz_dia_antes_depois.png`).
- **Fim da demo:** "Menu principal" no lugar de "Sair do jogo".
- Console `abertura`; roteiros `demo8` (aberturas) e `demo8_luz` (antes × depois da luz).

**Testes:** `:core-sim:test`, `:tools:test`, `:game-client:test` verdes; `validateContent` 0 aviso; `vt03` 0 falha em 3 rodadas seguidas. `gradlew verificar` verde em 14 min 54 s (fumaça 23 áreas × 3 sementes, 0 falha, 0 ERROR; VT-01 444/0; VT-03 176/0; AT-16 ok, com os mesmos avisos de asset ausente de antes).

**Como ver:** novo jogo nas duas origens (a página aparece antes do primeiro passo); console `abertura`. Capturas em `docs/capturas/demo8/`. Retratos: converse com Ilka ou o supervisor em Fornal.

**Problemas conhecidos:**
- (Resolvido na D-210) Os 10 retratos do Blender foram trocados.
- O epílogo e o fim da demo do operário seguem sem ilustração própria (precisa da Dreamina).
- O retrato da conversa continua menor que o da maquete (U5).

## Parada da etapa 7 da demo (fim da demo) — aprovada
**Feito (D-208):**
- **No fim do dia 60** (× ritmo) sai o epílogo do Ato II, em tela, onde o jogador estiver, e no lugar do balanço daquele dia (o seguinte vem no dia 90). Sai uma vez só; o mundo continua.
- **`content/epilogues/fim_demo.yaml`:** 11 espaços, ~60 fragmentos. Abertura e casa conforme a origem (Avel e Nalia para o aprendiz; o traçado, Emil Kell e a prensa para o operário), os arcos do Ato II (Rota, sal, carroça, taxa, Vessa, nó de cobre — também se você ainda leva o nó ou já o passou adiante) e as práticas que você aprendeu. Todo espaço de arco tem texto para quando o jogador não fez nada.
- **Página "Fim da demo · Ato II":** Seguir jogando, Créditos (volta à página) e Sair do jogo; autosave ao abrir. O aprendiz vê as duas ilustrações do epílogo; o operário, só o texto (como no fim do Cap. I).
- `chapters.yaml` (`demoEnd` no cap2), `ChapterDef`, `ContentDb`, `Balanco`, `SimEvent.DemoEnded`, `Simulation.previewFimDaDemo`, `GameUi.showFimDaDemo`, comando `fimdemo`; o validador cobra o arquivo como cobra o balanço.

**Testes:** `:core-sim:test`, `:tools:test` e `:game-client:test` verdes; `validateContent` com 0 avisos. `FimDaDemoTest`: sai no dia 61 de manhã (fim do 60), não no 60; uma vez só; conta como balanço; o operário tem abertura própria. O `BalancoTest` tira o `demoEnd` da cópia do conteúdo para seguir testando só o balanço.

**Como ver:** no jogo, console `fimdemo` (prévia com o mundo de agora) ou `avancar` até o dia 61. Capturas: `gradlew :game-client:captures -Proteiro=fim_demo -Psaida=docs/capturas/fim_demo` (`fim_aprendiz.png`, `fim_operario.png`, `fim_sem_nada_1920x1080.png`).

**Problemas conhecidos:**
- Nas capturas com `origem fornal` estando na área `vila`, o fundo atrás da página sai preto (artefato do roteiro; o mesmo acontece no `epilogo_fornal` do F8).
- Não há "Voltar ao menu principal" na página (nem no menu de pausa); "Sair do jogo" fecha depois do autosave.

## Parada das etapas 4, 5 e 6 da demo (falas que não se repetem) — aprovada
**Feito (D-206, D-207):**
- **Todo personagem que conversa tem aberturas** (o teste não tem mais pendentes): cerca de 2.500 falas novas em 50 arquivos de `content/openings/`. Etapa 4: Pedra-Mansa, Posto e forasteiros (21, ~1.050 falas). Etapa 5: Brasa-Velha, Rota e caravanas (19, ~940). Etapa 6: Fornal (10, ~520).
- Quem fica nos dois atos tem 20+ por ato; quem só passa (Oren, Halden, o registrador, Abdon, Silvana, os guardas da caravana, Jonas) tem 8–14. As falas sem condição servem às duas origens; as de uma origem só vão com a bandeira.
- **Escolhas que dependiam do texto trocado:** reescritas para se sustentarem sozinhas (~40 escolhas em 20 diálogos, sem mudar destino nem efeito) ou `keep: true` onde a fala é cobrança, recado ou cena de uma noite (Garran no portão, Doran com o machado, Juna com o recado de Avel, Teodoro na despedida etc.).
- **Conversas que prendiam:** o agradecimento de Belmiro pelo sal escondia para sempre a aula de fechar corte; as novidades de Nena (rifa, gato) escondiam as perguntas de rua. Agora saem uma vez.
- **Frases de passante** (`content/passantes.yaml`, 56 por área e hora no Fundo e no Meio): o figurante clicado responde uma delas, sem repetir até acabarem; o validador confere área, tamanho e repetição.
- Pequenos: o Caolho volta a ser do Nonô na fala da Juna; "Boa tarde, seu Gerst" virou "Como vai, seu Gerst?" (saía de manhã).

**Testes:** `:core-sim:test`, `:tools:test` e `:game-client:test` verdes (em paralelo); `validateContent` com 0 avisos. `AberturasTest` conversa com cada um dos 55 personagens o baralho inteiro, nos dois capítulos, sem repetir.

**Como ver:** `gradlew roteiro -Pnpc=<id>` (ex.: `nono`, `garran`, `fn_supervisor`, `pipo`) e abra `build/roteiro/<id>.md`, seção Aberturas. No jogo, fale duas vezes com a mesma pessoa; em Fornal, clique nos passantes do Fundo e do Meio.

**Problemas conhecidos:**
- A primeira fala de Celi ("Você é o da oficina") só serve à origem de Pedra-Mansa (anterior à etapa).
- Teodoro chama o jogador de "o senhor" (anterior; vale para o personagem todo).
- Nos estágios finais de Varn e Ruhl a abertura toma o lugar da fala, e o fato (já sabido) é reensinado sem efeito.

## Parada da etapa 3 da demo (o nó de cobre, S4) — aprovada
**Feito (D-205):**
- **Quatro práticas para aprender:** fechar um corte (Belmiro por 20 moedas, ou Odila por 3 maços de erva), fazer brotar (Nalia, se a história dela terminou bem), achar o que se perdeu (o andarilho, por um pão) e não se queimar (o vendedor, mostrando no lampião).
- **Dois personagens novos:** Evaristo, das miudezas (vende o nó, dias ~11–26) e o andarilho de Orra (dias ~18–40). Sprites pelo Blender; retratos pela Dreamina, que voltou a responder (2 imagens, teto de 35 créditos cada).
- **D1, o nó de cobre:** Celi compra o nó e dorme; Anselmo e Lina deixam de dormir. Sem o jogador termina até o dia ~42: devolve o nó (leve), vai embora (ambíguo) ou fica de cama com o peso todo (trágico). Com o jogador: entregar a gaita de Damião, convencê-la a quebrar o nó ou a entregá-lo; depois, guardar, usar, vender de volta ou dar a Odila ou Belmiro.
- **O proveito errado:** com o nó, Doran paga 14 moedas para o aprendiz tirar a peça do fogo com a mão, e quem sua é ele.
- **Achar custa uma lembrança:** some do caderno uma coisa que alguém querido contou; só volta se contarem de novo. Acha duas coisas na vida: a gaita de Damião e uma chave sem porta.
- **Gancho 29:** Belmiro fecha a mão de Rui, e Rui cochila no balcão da Rota (dia ~33).
- Conversas ambientes, falas de Marta sobre a Lina, fragmentos do epílogo e do balanço da estação, ícones do nó, sementes, gaita e chave. As frases de custo de 1 saem no singular.

**Testes:**
- `:core-sim:test`, `:tools:test` e `:game-client:test` verdes; `validateContent` com 0 avisos. Crônicas de referência regravadas: só entram as linhas do D1, do andarilho e dos fatos de gente adoecendo; nenhum arco antigo mudou.
- `NoDeCobreTest`: D1 acaba sozinho até o dia 45; a gaita faz Celi devolver; o custo do nó cai em Doran; achar custa lembrança e acaba na segunda vez.
- `gradlew :tools:desfechos -Pdias=60 -Psementes=20`: D1 com 7 leves, 6 ambíguos e 7 trágicos (35%, teto 50%).
- Fumaça (sementes 1 a 3: 23 áreas, viagens sem falha), VT-01 (419 verificações, 0 falhas) e AT-16 passam. VT-03 não foi rodado (etapa 8).
- Roteiro `demo3`: 9 capturas, 0 problema de limites, olhadas.

**Como ver:** `docs/capturas/demo3/` (prancha e elenco). No jogo, console: `arco d1_no em_uso`, vá ao banco da praça às 16h e fale com a Celi; `arco d1_no rumor` e vá ao Posto para o vendedor; `arco andarilho_passa na_estrada` para o andarilho. Para ler as falas: `gradlew roteiro -Pnpc=aldea` (ou `vendedor_no`, `andarilho`).

**Problemas conhecidos:**
- ~~Celi, Anselmo, Lina, Odila, Belmiro e Doran ainda repetem a abertura~~ (resolvido na etapa 4).
- O teste de rolagem do comércio agora aceita item mais alto que a lista (nome em duas linhas no teste de 1280×720); na tela real a lista tem folga.

## Parada da etapa 2 da demo (aberturas de conversa) — aprovação do tom
**Feito (D-203):**
- **Motor:** a fala de história sai inteira na primeira vez; quando o jogador volta, uma abertura nova com as mesmas escolhas e efeitos. Nenhuma volta antes de saírem todas; o save guarda o que já foi dito.
- **Falas do momento:** hora, clima (condição nova `weather`), doença, opinião e estágio de arco. `only` separa as de quem está de cama.
- **Amostra:** Marta 55, Nalia 69 e Hedda Lom 51 aberturas em `content/openings/`.
- **Validador:** cobra 20 por ato (8 para quem só passa), acusa frase igual entre personagens e mais de 3 frases.
- **Nalia de cama** ganhou fala própria: antes dizia "farinha, só amanhã" e falava da árvore seca com a árvore viva.

**Testes:**
- `:core-sim:test`, `:tools:test` e `:game-client:test` verdes, crônicas de referência sem regravar; `validateContent` com 0 avisos.
- Fumaça (sementes 1 a 3), VT-01 e AT-16 passam. VT-03 não foi rodado.
- Roteiro `aberturas`: 7 capturas, 0 problema de limites.

**Como ler e testar:** `gradlew roteiro -Pnpc=taberneira` (ou `nalia`, `fn_lom`) gera `build/roteiro/<npc>.md`; prancha em `docs/capturas/demo2/prancha_aberturas.png`. No jogo, fale várias vezes com Marta.

**Problemas conhecidos:**
- Os outros 50 personagens ainda repetem a abertura (etapas 3 a 6; a lista está em `AberturasTest`).
- Hedda Lom ainda sem retrato (etapa 8).

## Parada da etapa 1 da demo (S3: práticas na tela) — portão visual
**Feito (D-202):**
- **Caderno, aba Práticas:** o que pede, o tempo, o custo e com quem fica; confirmação antes de fazer; com o nó de cobre, o botão "Passar adiante".
- **Sinais de aflição:** cor no corpo e no retrato, frase ao lado do nome e na conversa, ícone e frase no HUD do jogador, avisos quando muda de estágio.
- **Ícones** dos cinco tipos de custo (`tools/art/ui_ornado.py`).
- **Console:** `ensinar ID`, `caderno 6`.

**Testes:**
- `:core-sim:test`, `:tools:test` e `:game-client:test` verdes; `validateContent` com 0 avisos; fumaça (semente 1) e AT-16 passam. Sementes 2 e 3 da fumaça, VT-01 e VT-03 não foram rodados nesta etapa.
- Roteiro `s3`: 10 capturas em 720p e 1080p, 0 problema de limites, olhadas.

**Como ver:** `docs/capturas/s3/`. No jogo, console: `ensinar fechar_corte`, `habilidade oficio 20`, `dar sal_medicinal 2`, `dar no_de_cobre`; feche o console, abra o caderno (J) e vá a Práticas. Para ver alguém doente: `aflicao taberneira insonia 6`.

**Problemas conhecidos:**
- As frases de custo estão no plural ("1 noites"): acertar na etapa 3, quando houver custo de 1.
- VT-03 instável (etapa 8).

## Parada do S2 (rumor e consequência, 0.4)
**Feito (D-200):**
- **Gente adoecendo junto:** com 2 ou mais NPCs afligidos no mesmo lugar, quem está perto percebe e o rumor corre, com versões por facção (castigo, doença, feitiço). Uma conversa ambiente em Pedra-Mansa e uma em Brasa-Velha.
- **Ser visto praticando:** ato `pratica_vista`; quem viu ou ouviu falar gosta menos do jogador.
- **A1 sobre aflições:** a árvore cobra insônia de Nalia todo dia; no desfecho leve cobra dos voluntários (inclusive do jogador) e a vila repara.
- **Vocabulário:** `onDay` em estágio de arco e efeito `sustain`, conferidos pelo validador e lidos no roteiro.

**Testes:**
- `:core-sim:test` (376), `:tools:test`, `:game-client:test` verdes; `validateContent` com 0 avisos; `desfechos` (60 dias, 20 sementes): todo A1 fecha, 3 de 20 trágicos.
- Fumaça (sementes 1 a 3), VT-01 e AT-16 passam. VT-03 não foi rodado: nada visual mudou.
- ST-05: as 10 crônicas de referência têm os mesmos arcos, datas e desfechos; 4 foram regravadas só na linha `hash`.

**Como testar:** `gradlew run`, console: `aflicao aldea insonia 9`, `aflicao ferreiro insonia 9`; espere até o dia seguinte e, na taverna, pergunte a Marta "O que andam dizendo?".

**Problemas conhecidos:**
- VT-03 instável desde a 0.3.5 (ver parada do S1).
- Save antigo com Nalia já de cama: ela só volta para a cama na virada do dia seguinte.
- Aflição ainda só aparece no console e nas falas: sinais visíveis são do S3. Ela ainda não mexe em preço.

## Parada do S1 (motor das práticas, 0.4)
**Feito (D-199):**
- **Práticas:** comando `Practice` e efeito `practice` (começa quando a conversa fecha): exige item e habilidade, gasta horas, faz o efeito e cobra o custo de quem faz, do alvo, de quem está perto ou, com o nó de cobre, de outra pessoa (com `leak`). A vítima não fica sabendo.
- **Aflições:** estágios, recuperação por dia, agenda `acamado` (a anterior volta ao sarar), pagamento do trabalho e humor na conversa.
- **Vocabulário:** `afflict`, `heal`, `practice`, `learnPractice`, `afflicted`, `knowsPractice`, conferidos pelo validador e lidos em português no roteiro.
- **Save 10:** carrega o 9.
- **Console:** `praticar ID [NPC|player] [no]`, `aflicao NPC|player ID N`.
- Jogando como hoje nada muda: ninguém ensina prática nem vende o nó ainda (S4).

**Testes:**
- `:core-sim:test`, `:tools:test` e `:game-client:test` verdes; crônicas de referência sem regravar; `validateContent` com 0 avisos.
- Fumaça (sementes 1 a 3), VT-01 e AT-16 passam.
- **VT-03 falha:** 2 medidas de 176 rodando sozinho (4 junto com a fumaça). A `v0.3.5` também falha (1), e as cenas mudam a cada rodada.

**Como testar:** `gradlew run`, console: `habilidade oficio 20`, `dar sal_medicinal`, `dar no_de_cobre`, `praticar fechar_corte player no`; depois `aflicao belmiro insonia 9` e visite Belmiro em Brasa-Velha.

**Problemas conhecidos:**
- VT-03 instável em `brasa_rua` às 9 h e `fundo_rua` às 18h30: falta ver o que cobre o jogador.
- Custo e aflição só aparecem no console: a tela é do S3.
- Aflição ainda não mexe em preço.

## Parada do U5 (pedido do diretor antes de fechar a Fase U)
**Feito (D-197):**
- **Referência:** a imagem `docs/fiz-com-IA.png` virou o padrão: bronze envelhecido em linha dupla, losangos nos cantos e no meio das bordas, placas com pontas de losango.
- **Conversa refeita:**
  - o retrato numa moldura própria, da altura do painel;
  - o nome numa placa ornada;
  - a primeira opção já acesa numa barra dourada com seta, e o mouse leva o destaque;
  - o número numa caixinha;
  - no rodapé, "↑↓ escolhem" (as teclas 1 a 9 continuam).
- **Letras:** acabou o espaçamento torto ("DATAVERNA", "a notado") em todas as telas.
- **Outras telas pelo tema:** mochila, comércio, ficha, opções, menu e HUD. Entram a moldura ornada, as placas, as divisórias e o deslizante de bronze, o medalhão com tachas, os encaixes de ação, o sinal de aviso e as teclas.
- **Ícones:** os 65 itens e os 5 de luta com contorno, luz e contraste, na paleta v3. Os encaixes de equipamento mostram a silhueta de itens de verdade.
- O `core-sim` não mudou.

**Testes:**
- `:game-client:test` verde.
- `validateContent` sem avisos.
- Roteiro `u4`: 42 capturas, 0 problema de limites, olhadas (conversa, mochila, comércio, ficha, opções, menu, luta).

**Como ver:**
- `gradlew :game-client:captures -Proteiro=u4 -Psaida=build/u5/u5`.
- Para regerar a arte: `python tools/art/ui_ornado.py` e `python tools/art/icones_acabamento.py`. Depois de um `renderArt` dos itens, use `--de-novo`.

**Problemas conhecidos:**
- Os frascos de vida e de fôlego ainda têm a tampa de ferro.
- Presos à paleta v3, alguns ícones perderam parte do brilho.

## Parada do U4 (fim da Fase U, 0.3.5)
**Feito:**
- **Material:** o ferro saiu de todas as telas. Numa pele, o tema entrega como folha de couro com fio de brasa (D-196): a moldura, os poços, os botões, as abas, as molduras de retrato e de ícone, os encaixes (os de equipamento ficam com a silhueta), as placas do HUD e dos avisos, as plaquinhas de tecla, a barra de carga e a rolagem.
- **Títulos:** os de painel viraram etiqueta de couro. As folhas de fim, derrota, rendição e epílogo usam a folha.
- **Papel:** caderno, documento e carta continuam papel. Medalhão e frascos ficam como estavam.
- **Menu:** mostra a versão (0.3.5) no canto.
- **Contraste:** a cor `desativado` subiu para passar o 4,5:1.
- O `core-sim` não mudou.

**Testes:**
- `:game-client:test` verde e `validateContent` sem avisos.
- **UT-01:** 42 capturas em 720p e 1080p e 4 em 4K, com 0 problema de limites, todas olhadas.
- **UT-02:** contraste de 6,6 a 12,8 no texto e 5,1 no apagado.
- **UT-06:** o bench na vila deu 488 e 502 FPS contra 351 e 444 FPS do U2, na mesma máquina e no mesmo dia.
- UT-03 e UT-04 ficaram fechados no U3.

**Como ver:**
- `docs/capturas/u4/comparar_*.png` (antes e depois): mochila, conversa, comércio, mapa, ficha, epílogo e luta.
- Para regerar: `gradlew :game-client:captures -Proteiro=u4 -Psaida=build/u4/u4`.
- No IntelliJ: `gradlew run`; abrir mochila (I), caderno (J), ficha (C), mapa (M), conversar e lutar.

**Problemas conhecidos (pequenos, sem marco):**
- O lacre nos avisos de crônica, o frasco de fôlego rachado e o líquido balançando não entraram.
- Com dois inimigos perto, o número de dano pode cair sobre o nome do segundo.

## Parada do U2 (menu, novo jogo, carregar/salvar, opções, pausa)
**Feito:**
- **Menu principal pela maquete do U0:**
  - logotipo forjado com halo de brasa que respira;
  - subtítulo em versalete e divisória ornada;
  - lista sem caixas em versalete maior, com o primeiro item aceso;
  - faixa escura e vinheta sobre a ilustração.
- **Folha nova** (D-195): couro escuro com fio de brasa apagada, **sem moldura de ferro**, usada em novo jogo, salvar, carregar, opções e pausa.
- **Novo jogo:**
  - cartões de origem com ilustração tirada do próprio jogo (Pedra-Mansa e Fornal), nome, região e descrição;
  - o cartão escolhido acende em brasa;
  - ao lado do ritmo, o que cada ritmo quer dizer.
- **Opções:**
  - em seções (Som e Leitura | Vídeo);
  - escolhas `< sim >` alinhadas, sem caixinhas.
- **Salvar e carregar:** cartões com miniatura.
- **Pausa:** lista em versalete numa folha estreita.
- O `core-sim` não mudou.

**Testes:**
- `:game-client:test` verde.
- `validateContent` sem avisos.
- Roteiro `u2`: 15 capturas em 720p, 1080p e 5:4 com texto 1,5. O `LimitesUi` deu 0 problemas. Olhei todas as capturas e corrigi em cinco rodadas.

**Como ver:**
- `docs/capturas/u2/comparar_menu.png` (antes, maquete e jogo), `comparar_novo.png`, `comparar_opcoes.png` e `comparar_pausa.png`.
- Para regerar: `gradlew :game-client:captures -Proteiro=u2 -Psaida=build/u2/u2`.
- No IntelliJ: `gradlew run`. O menu abre direto. Teste também Esc no jogo (pausa) e Opções.

**Problemas conhecidos:**
- As telas de jogo (mochila, caderno, comércio…) ainda têm a moldura de ferro do U1b. O material fica misturado até o U4.
- Os créditos continuam no painel antigo.
- O número da versão da maquete não aparece no menu.

## Parada do U3 (HUD e combate)
**Feito:**
- **Relógio:** medalhão com sol ou lua; placa de dia, clima e hora; placa da bolsa.
- **Barra de ação no pé da tela:**
  - frascos de vida e fôlego, com número em cima;
  - em luta sobem os encaixes de golpe (mouse), pesado (Q), empurrão (E) e esquiva (Shift), mais render-se (R) à parte;
  - recarga em setor que gira, com os segundos;
  - sem fôlego, o ícone apaga e mostra o custo;
  - brasa quando está pronto e quando volta a ficar;
  - tremida na tecla recusada;
  - fora de luta, só os frascos sobre o suporte.
- **Inimigo:** placa com nome e barra; no golpe a caminho, brilho vermelho.
- **Números de dano:** com contorno e pulinho; o golpe pesado sai maior e dourado.
- **Perigo:** vinheta vermelha pulsando com a vida abaixo de 25 %.
- **Avisos:** em fita com losango.
- **Grupo:** no canto de baixo à esquerda.
- **Console:** `puxar [M]`, `usar golpe_pesado|empurrao`, `folego N`.
- O `core-sim` não mudou.

**Testes:**
- `:game-client:test` verde.
- Roteiro `u3`: 8 capturas (rua de dia e de noite, avisos, luta em 720p e 1080p, sem fôlego, texto 1,5 em 5:4), limites com 0 problema, olhadas, cinco rodadas de correção:
  - vinheta fraca;
  - mouse ilegível;
  - número em cima da placa;
  - frascos longe demais fora de luta;
  - avisos de uma cena vazando para a seguinte.
- `validateContent` e `:core-sim:test` não rodaram (nada de núcleo ou conteúdo mudou).

**Como ver:**
- `docs/capturas/u3/comparar_luta.png` (antes, maquete, jogo) e `comparar_rua.png`.
- As demais capturas estão em `docs/capturas/u3/`.
- Para regerar: `gradlew :game-client:captures -Proteiro=u3 -Psaida=build/u3/u3`.
- No IntelliJ: `gradlew run`, sair pela estrada até os lobos (ou F1: `encontro lobos_estrada`, `puxar`) e lutar com clique, Q, E, Shift e R.

**Problemas conhecidos:**
- A estética de ferro antigo não agrada ao diretor; a troca de pele fica para um marco próprio.
- Fora do U3: lacre nos avisos de crônica, frasco rachado sem fôlego, líquido balançando.
- Um balão de fala no alto à direita pode passar por cima de um aviso (já era assim).

## Parada do U1b (escala da interface e base de layout)
**Feito:**
- **Escala:** a tela virtual da interface passou de 960×540 para **640×360** (`Escala.ALTURA_BASE = 360`; k = 2 em 720p, 3 em 1080p, 6 em 4K). Decidido medindo (D-193): o texto continua do mesmo tamanho físico, as peças dobram e ficam do tamanho das maquetes, e o `LimitesUi` não acusou nenhum problema.
- **Placa de título:** `Ui.painel(titulo)` põe o nome numa placa de metal sobre a borda de cima (`PainelTitulado`). Vale para as 12 telas que usam painel, e a conversa também.
- **Plaquinhas de tecla:** `Ui.teclas(dica)` lê as dicas de hoje ("Setas andam · Enter escolhe · I fecha") e põe cada tecla numa placa (`ui.tecla_larga`, agora 9-patch no kit). Entrou nos rodapés de todas as telas (`Teclas` reconhece Setas, Enter, Esc, Espaço, Tab, letras e "1 a 9").
- **Véu:** o mundo escurece com uma vinheta em degraus atrás dos painéis modais (mochila, ficha, caderno, comércio, mapa, bancada, página, pausa, opções). A conversa não escurece.
- **Sombra:** o texto claro sobre metal e couro tem sombra de 1 px de arte. O texto de papel fica limpo.
- **Couro com luz:** vinheta interna em degraus no miolo dos painéis.
- **Item de lista** (`ItemDeLista`, losango de brasa e texto aceso no foco ou hover): a pausa virou lista sem caixas. Na conversa, cada opção tem o número numa plaquinha e o losango, e o retrato entra por cima da borda do painel.
- `DivisoriaOrnada` pronta para as telas novas.

**Testes:**
- `:game-client:test` verde. O `EscalaTest` foi recalibrado para as 8 resoluções. Um teste do `LimitesUi` montava um rótulo de 720 de altura e foi ajustado para a tela de 360, checando o mesmo.
- Roteiro `u1b`: 32 capturas (16 telas × 720p/1080p), limites com 0 problema, olhadas, três rodadas de correção (escala da fonte da plaquinha, título menor, placa fora da cantoneira, opções que cortavam).
- `validateContent` não rodou (nenhum dado de conteúdo mudou).

**Como ver:**
- Capturas em `docs/capturas/u1b/`.
- Lado a lado: `comparar_conversa.png` (U1, maquete, U1b) e `comparar_mochila.png` (U1 e U1b).
- Para regerar: `gradlew :game-client:captures -Proteiro=u1b -Psaida=build/u1b/u1b`.
- No IntelliJ: `gradlew run` e abrir I, C, J, M, Esc e uma conversa.

**Problemas conhecidos:**
- HUD, avisos (bilhete de papel por cima dos painéis), menu principal, novo jogo e telas de página (epílogo, documento) continuam no layout antigo, cada um no seu marco.
- O retrato da conversa ainda é menor que o da maquete.
- Janela com menos de 720 px de altura volta a k = 1, com peças pequenas.

## Parada do F8 (polimento e 0.3.0) — fim de versão
**Feito:**
- **Fornal escolhível no novo jogo** (`available: true`; o aprendiz vem primeiro na lista).
- **Clima na tela** (F8-02, agente): o HUD mostra o tempo ("dia 1 de Primeiro · chuva fina · 10:02"); em área de fora, nublado, chuva e fumaça baixam e tingem a luz ambiente (somem de noite; D-189), chuva e chuva fina caem em traços; nada em interior; `detalhesAmbiente` desliga os traços; troca de tempo em 30 min de jogo; comando `clima <id>`.
- **Remates do F6+F7:** C3 no epílogo de Fornal (`major: true`, 4 desfechos + padrão); Tavo Gerst → Otmar Gerst; meses de Caldris Primeiro … Duodécimo; o comando `origem` limpa os avisos.
- **Epílogo e carta por origem:** a tela de fim do Cap. I do operário fica sem as ilustrações de Pedra-Mansa e com rodapé próprio; longe de Fornal, ele recebe a **Carta de Fornal** (item próprio, crônica "Chegou uma carta de Fornal."), escrita por Ilka Morn ou, se não, por Hedda Lom (`letterFrom` na origem). O aprendiz não muda.
- `avancar` do console aplica antes os comandos pedidos (a captura "ir para X e avançar" avança em X).
- Descrição da origem do operário atualizada (o quarto no Fundo, o turno da caldeiraria).
- `PLAYTEST.md` da 0.3 (metade aprendiz, metade operário; onde olhar); versão **0.3.0**.
- Fora do marco, a pedido do diretor: `renderArt` espera memória livre antes de abrir outro Blender e refaz sozinho quem falhou (D-187); Sculta testado e descartado (D-186).

**Testes:** `validateContent` 0 aviso; `:core-sim:test`, `:game-client:test` verdes (teste novo: o operário fora de Fornal recebe a carta de Ilka, sem tela); referência das crônicas intacta; capturas `f8` (6) olhadas, três rodadas de correção (epílogo/carta, faixas da fumaça, ordem das origens; o véu do clima reprovava o VT-03 em 57 medidas e virou luz, D-189).

**Como ver:** `docs/capturas/f8/`; regerar com `gradlew :game-client:captures -Proteiro=f8 -Psaida=build/f8/f8`. No IntelliJ: `gradlew run`, Novo jogo → O operário de Fornal.

**Problemas conhecidos:** retratos de Fornal e do operário vazios até as imagens do diretor (D-183; `gradlew importPortraits`); bench de FPS com chuva não medido à parte (o efeito é ~150 quads por quadro); o epílogo de Fornal não tem ilustração própria.

## Parada do F6+F7 (conteúdo de Fornal, calendário, integração)
**Feito (F6-01 a F6-06, agentes em paralelo):**
- **Motor:** condição `{weekday: [qua]}` e `days:` nas agendas (assembleia só na quarta, domingo sem turno); meses por cultura (`content/world/calendars.yaml`) e HUD "dia N de <mês>"; clima por região (`regions.yaml`, `world/Clima`, ainda sem efeito na tela); `gradlew desfechos` com 20 sementes × 60 dias e a conta de trágicos por lugar (FT-06). Epílogo por capítulo da origem (`Story.composeEpilogue`); o correio não devolve notícia à região de onde veio.
- **C1 a prensa** (`c1_prensa`): para no d~2, d~9, d~16; Hask, Ilka, Gerst; consertar direito (ofício 30 + peça boa de Gerst), denunciar, calar.
- **C2 o irmão** (`c2_irmao`): Jonas some no d~15–18; o papel de transferência com o carimbo redondo sem letra (no caixote dele); carta de Jonas se o papel chega à assembleia.
- **C3 o traçado** (`c3_tracado`): edital assinado por Mara Voss (d~3), voto (d~9), greve (d~13), desfecho no d~25; duas cenas de assembleia com interrupção; lê as flags do C1 e do C2.
- **Menores** (`c_fornal_menores`): escória (10), carvão (20), ponte (25), rifa, gato, banda; falas de Lom, Ruhl, Nena, Varn; conversas de rua.
- **Integração:** notícias Ferrugem ↔ Caldris com portadores; a história de Nalia chega torta a Nena (d~46); a agrimensora em Fornal nos dias 1–6; epílogo `cap1_fornal` (C1 e C2 com fragmentos).

**Testes:** `:core-sim:test`, `:game-client:test`, `:tools:test` verdes; `validateContent` 0 aviso; referência regravada (das linhas antigas só o `hash:` mudou; 436 linhas novas); `desfechos`: Fornal com 1,4 trágico de 9 arcos em média, nenhuma semente passa da metade; capturas `f6` (8) olhadas. `gradlew verificar` não rodou.

**Como ver:** `docs/capturas/f6/`; regerar com `gradlew :game-client:captures -Proteiro=f6 -Psaida=build/f6/f6`. No IntelliJ: `gradlew run --args="--debug"`, F1 → `origem fornal`; `avancar 48` e ir à assembleia às 19 h (quarta); `arco c1_prensa para_um`; `documento edital_tracado`.

**Problemas conhecidos:** o C3 está `major: false` (sem fragmento no epílogo; entra no F8); o clima existe no motor mas não aparece na tela; nomes dos meses e do clima provisórios; Tavo Gerst repete o nome do fundidor Tavo de Brasa-Velha; a carta de fim de capítulo do operário usa remetente de Pedra-Mansa; o toast "Lugar anotado: Pedra-Mansa" nas capturas de Fornal (antigo); as cenas e escolhas novas não foram jogadas à mão.

**A aprovar:** D-185 já registrada; decidir no F8 se Gerst muda de nome.

## Parada do F5 (Fornal inteira)
**Feito (F5-01 a F5-10):**
- **O Fundo completo:** portas do cortiço (quarto), da caldeiraria e do bar; a escada sobe ao Meio; mureta ao sul (D-177), rua mais cheia.
- **O Meio** (56 × 40): rua das oficinas, praça com o mercado e bancas, a casa da assembleia, mureta ao sul. **O Alto** ao norte, do outro lado de um vão escuro (sem chão), com o relógio e janelas acesas à noite; não se entra.
- **Quatro interiores** com paredes de tijolo de Caldris (conjunto novo `paredes_caldris`): o **quarto alugado** (onde o operário acorda; cama, baú, caixa de aluguel), a **caldeiraria** (2 caldeiras, a prensa do C1, o turno), a **casa da assembleia** (tribuna, bancos, editais), o **bar**. A oficina ganhou a bancada.
- **11 moradores nomeados** com sprite e agenda (casa → turno → bar/assembleia): Brenn Hask (supervisor), Ilka Morn, Tavo Gerst, Jonas e Emil Kell, Rosa Trenk, Wern Adal, Hedda Lom, Gaspar Ruhl, Nena, Cabo Varn. Saíram os 4 NPCs de prova; a cena `prova_assembleia` usa gente de verdade.
- **Retratos vazios** para os 11 e o operário (D-183); prompts prontos em `docs/arte/retratos-prompts.md`.
- **Som de Fornal:** `musica.fornal` ("Industrial Revolution", "Long Note Four", "Dark Walk", de Kevin MacLeod), `amb.fornal_rua`, `amb.fabrica` (caldeiraria).

**Testes:** `:core-sim:test`, `:game-client:test` verdes; `validateContent` 0 aviso; crônicas do Cap. I com todo evento igual (só `hash:` regravada, NPCs novos); fumaça com as 22 áreas (sementes 1–3, 0 falha, nos cartões); capturas `f5` (12) olhadas. `gradlew verificar` não rodou.

**Como ver:** capturas `docs/capturas/f5/` (`fundo.png`, `interiores.png`, `meio_alto_noite.png`, `elenco.png`, `kit_*.png`); regerar com `gradlew :game-client:captures -Proteiro=f5 -Psaida=build/f5/f5`. No IntelliJ: `gradlew run --args="--debug"`, F1 → `origem fornal` (acorda no quarto); sair pela porta, a escada fica no leste do Fundo.

**Problemas conhecidos:** **sem dia da semana nas agendas** (D-184): a assembleia não é só na quarta e os moradores trabalham no domingo; o toast "Lugar anotado: Pedra-Mansa" aparece em Fornal (antigo); interiores da caldeiraria e da assembleia ainda vazios de objeto; a escada e as portas não foram andadas à mão; Gerst e Ruhl só mostram bengala/caneca quando trabalham; ícones das receitas em placeholder.

**A aprovar:** D-184 (condição de dia da semana entra no F6, junto com a assembleia e a greve).

## Parada do F4 (sistemas da origem)
**Feito (F4-01 a F4-09):**
- **Grupos** (`turno`, `sindicato`, `companhia`, `guarda`): valor guardado de −100 a 100, efeito e condição `group`, crônica ao cruzar ±25/±50. No caderno, aba **Grupos** com uma palavra (hostil, desconfiado, neutro, confia, dos seus), sem número. Começos: turno 10, guarda −5.
- **Turno com cota e multa** (`content/shifts.yaml`): seg a sáb, 06:00, na caldeiraria do Fundo, dado pelo **supervisor** (`fn_supervisor`, NPC novo, 3 falas: a cota, a cota baixa, a falta). Falta roda no passo de dia sem o jogador: multa vira dívida na Companhia. HUD mostra "Turno 06:00".
- **Aluguel e despejo** (`content/rents.yaml`): quarto provisório na oficina de Fornal, 6 fichas a cada 7 dias, despejo 3 dias depois do vencimento (baú vai para a rua, cama recusa). HUD avisa a partir de 2 dias antes. Paga-se na **caixa de aluguel** (arte do caixote, provisória).
- **Desgaste e conserto** + **12 receitas**: tela **Bancada** (abas Consertar e Fazer, o que falta em cinza com o motivo); barrinha de desgaste na mochila.
- **Cena de grupo** (`prova_assembleia`): roda inteira sem o jogador; com ele na área, balão sobre quem fala, caixa só quando há escolha, com prazo; **não é modal** (anda-se durante a cena).
- **Retrato do supervisor pelo Blender** (`gradlew :tools:renderRetrato -Pnpc=ID`): a Dreamina recusou (Seedream 5.5 pede VIP; sem créditos). Funciona, mas fica bem abaixo dos retratos da Dreamina (parece boneco 3D). Ver `build/retrato_f4/prancha.png`.

**Testes:** `:core-sim:test`, `:game-client:test` verdes; `validateContent` 0 aviso; crônicas do Cap. I com todo evento igual (só `hash:` regravada, NPC novo); capturas `f4` (7) e `f4_bancada` (7) olhadas. `gradlew verificar` não rodou (máquina com pouca memória, D-179).

**Como ver:** capturas `gradlew :game-client:captures -Proteiro=f4 -Psaida=build/f4/f4` e `-Proteiro=f4_bancada -Psaida=build/f4/f4b`. No IntelliJ: `gradlew run --args="--debug"`, F1 → `origem fornal`; consoles `grupo ID N`, `aluguel atrasar N`, `turno faltar`, `bancada`, `gastar ITEM N`, `cena prova_assembleia fornal_fundo`, `habilidade oficio N`.

**Problemas conhecidos:** o clique na caixa de aluguel e na bancada não foi testado à mão; pagar o aluguel não dá aviso (só o HUD muda); o ramo "interrompida" da cena não tem captura (o teste `CenaTest` cobre); ícones das receitas novas em placeholder magenta; Fornal não tem bancada (a captura usa a oficina de Avel); console `npcs` dá erro na origem padrão (antigo); o toast "Lugar anotado: Pedra-Mansa" aparece em Fornal nas capturas.

**A aprovar:** D-181 — principalmente **o caminho dos retratos de Caldris** (F5/F6 terão vários): (a) Blender como está, (b) recarregar a Dreamina, (c) outro caminho.

## Parada do F3 (multidão e atlas)
**Feito (F3-01 a F3-05):**
- **Conjuntos de atlas:** `comum` (gente, itens, interiores) + o da região (`ferrugem` ou `caldris`), trocados ao entrar numa área de outra região (ida a Caldris ~0,1 s, volta ~0,5 s). Tarefa `gradlew :tools:conjuntos` regrava o `set` do manifesto.
- **Folhas de personagem no atlas** e lote de 12 páginas (D-179): chamadas por quadro na vila 64 → 16; no Fundo cheio 174 → 12.
- **Figurantes de fluxo:** `content/crowds.yaml` (Fundo: 40 às 5–7 h, 25 de dia, 60 às 17–19 h, 10 à noite), fluxo de sorteio próprio, fora do save e do hash; clique dá "Licença." / "Tô no turno." / "Hoje não."; console `multidao N`.
- **8 aparências de Fornal** (só parado e andar): operário, operária, carregador, lavadeira, velho de bengala, rapaz de recados, mulher de xale, guarda.

**Testes:** crônicas do Cap. I com todo evento igual **e a mesma linha `hash:`**; `MultidaoTest`, `ConjuntosTest` verdes; `v8` 24 iguais (antes × depois de F3-01 e de F3-02); `f3` 10 iguais no F3-02. Bench 720p no Fundo, 60 figurantes + 20 figuras: média ~950 FPS, 1 % pior ~105, 12 chamadas. **`gradlew verificar` incompleto**: morto pelo sistema por memória baixa (2× hoje); fumaça sementes 1 e 2 ok (18 áreas, 0 falha, 0 ERROR). Faltam VT-01, VT-03 (com a grade `fundo_rua` do F2), AT-16 e o bench 1080p do FT-08 (`gradlew :game-client:bench -Parea=fornal_fundo -Pcmds="tp 25.5 28.5;hora 18;multidao 60"`).

**Como ver:** capturas `gradlew :game-client:captures -Proteiro=f3 -Psaida=build/f3/f3` (`multidao60_z1.png` é a rua cheia). No IntelliJ: `gradlew run --args="--debug"`, F1 → `origem fornal`, sair da oficina às 6 h ou às 18 h; `multidao 60` no console.

**Problemas conhecidos:** figurantes podem se sobrepor no mesmo ponto; o clique no figurante não foi testado à mão; o pacote (`atlasPronto`) só monta o atlas da vila (Caldris monta na primeira ida, ~0,4 s).

**A aprovar:** D-179. **Falta rodar:** `gradlew verificar` e o bench 1080p com a máquina livre.

## Parada do F2 (a fatia de Fornal) — portão visual
**Feito (F2-01 a F2-07):**
- **Cores de Caldris** (14, teto 22): `tijolo_caldris`, `ferro_pintado`, `luz_gas`, `vapor`; `STYLE.md` §13; 3 texturas (90 créditos; 0.3: 210 de 900).
- **Kit próprio** `tools/blender/caldris/` (tipo `predio_caldris`): cortiço de 4 andares, sobrado de turno, caldeiraria com chaminé de 18 m e boca de caldeira em gás, o bar com vitrine, a escada ao Meio; poste de gás, cano, banca. Nada de Brasa-Velha nem Pedra-Mansa mudou.
- **Chão:** `tile.paralelepipedo` e `tile.laje_caldris`.
- **Gente:** o operário (sprite do jogador da origem Fornal), a colega, o supervisor e a ambulante. Roupa escura, ficha de latão no peito.
- **Mapa** `fornal_fundo` (54 × 36), ligado à oficina provisória pela porta do sobrado do meio. O vapor das chaminés de Fornal sai branco-frio.

**Testes:** `validateContent` 0 aviso. `gradlew verificar` **incompleto**: o sistema matou por memória baixa depois da fumaça (3 sementes: 18 áreas, 0 falha, 0 ERROR); VT-01, VT-03 (grade nova `fundo_rua`), AT-16 e o bench em Fornal não rodaram.

**Como ver:**
- Capturas: `docs/capturas/f2/` — `lado_a_lado.png` (vila × Brasa-Velha × Fornal, dia e noite), `rua_*`, `fundo_longe_*`, `caldeiraria_*`, `bar_noite`, `pessoas_*`, `operario_jogador*`. Regerar: `gradlew :game-client:captures -Proteiro=f2_fatia -Psaida=docs/capturas/f2`.
- No IntelliJ: `gradlew run --args="--debug"`, F1 → `origem fornal`, sair pela porta da oficina.

**Problemas conhecidos:** a rua do Fundo tem muito chão vazio no quadro e o lado sul é parapeito aberto (D-177); a laje repete uma mancha; o operário não mostra arma/ferramenta na mão (sem camadas próprias); na cena `operario_jogador*` ele aparece na porta da oficina, atrás da parede transparente.

**A aprovar:** FT-10, o portão visual de Caldris (`lado_a_lado.png` primeiro); D-177. **Falta rodar:** `gradlew verificar` com a máquina livre.

## Parada do F1 (origens no motor)
**Feito (F1-01 a F1-07):**
- **Save 9** com `origin`, moedas e cartas em trânsito; os saves do esquema 8 (dia 3, 15, 25 fora) carregam (`MigracaoTest`).
- **Várias origens** (`content/origins/`): o aprendiz de Pedra-Mansa e o operário de Fornal (provisório, `available: false`, só com `--debug`). Quem joga outra origem encontra o aprendiz em Pedra-Mansa como morador comum (`standIn`: 3 conversas curtas com o Avel).
- **Duas moedas** (`cobre` em Ferrugem, `ficha` em Caldris) e **câmbio** (a volta paga 80 %). O HUD, o comércio e a mochila mostram a moeda do lugar e a de fora, se você tiver.
- **Fornal provisória:** região `caldris`, lugar `fornal`, sala `fornal_oficina` (14 × 10, placeholders), capítulo `cap1_fornal`.
- **Correio entre regiões** (`world/news.yaml`): a notícia viaja com atraso e só chega com um portador; sem portador, espera. Fica vazio até existirem portadores de verdade (F5/F6).
- **Tela de novo jogo** com cartões de origem. No console: `origem ID`, `cambista LUGAR`, `dinheiro MOEDA N`.

**Testes:** `gradlew verificar` verde em 11 min 53 s (fumaça 17 áreas × 3 sementes + viagem, 0 falha; VT-01 428/0; VT-03 144 cenas; AT-16 ok). `validateContent` 0 aviso. `ReferenciaTest` (crônicas do Cap. I): todo evento igual; só a linha `hash:` mudou com o save 9. `MigracaoTest` com os 3 saves `esquema8_*` verde. Os 4 avisos de asset ausente do AT-16 (`prop.bigorna`, `prop.bv_trilho_solto`, `estrutura.parede_x`, `sfx.combate.dano` 4) vêm de antes da 0.3.

**Como ver:**
- Capturas: `docs/capturas/f1/contato.png` (tela de origem em 720p e 1080p; começo em Fornal; mochila em fichas; comércio com duas moedas e com cambista; HUD com duas moedas). Para gerar de novo: `gradlew :game-client:captures -Proteiro=f1 -Psaida=docs/capturas/f1`.
- No IntelliJ: `gradlew run` → Novo jogo mostra as duas origens (Fornal apagada, "ainda não"). Com `--debug`, F1 → `origem fornal`.
- A prancha de Caldris (aprovada por delegação, D-174): `docs/visual/caldris/prancha.png` e `PRANCHA.md`.

**Problemas conhecidos:** depois de `origem fornal` pelo console, o aviso "Lugar anotado: Pedra-Mansa" do jogo anterior continua na tela (só pela depuração; num jogo novo pelo menu não acontece). Fornal é uma sala vazia com o sprite do aprendiz até o F2. O correio não tem portador de verdade.

**A aprovar (D-175):** a volta do câmbio paga 80 %; o aprendiz como morador comum com 3 conversas curtas; Fornal fica `available: false` até o F5/F6.

## Parada do R8 (polimento e 0.2.0) — fim da versão
**Feito (R8-01 a R8-09):**
- **Retratos próprios** para os 14 que usavam retrato emprestado (Ilda, Teodoro, Quirino, Dalva, Abdon, Silvana, Tisa, Vicente, Rui, Nono, caravaneira, carroceiro, os dois guardas). Todos na primeira tentativa: **420 créditos** (total da 0.2: 900 de 1.200). Prancha: `docs/capturas/r8/retratos_r8.png`.
- **Estacas no vau** quando a notícia da ferrovia (F2) sai; **cão de guarda** com folha própria (`docs/capturas/r8/cao.png`).
- **O robô viaja** (1 ação em 60, a pé, sem console) e registra o heap depois do GC; tarefa `gradlew :game-client:resistencia`.
- **Versão 0.2.0**, `Etrava-0.2.0-win.zip` (163 MB), `docs/PLAYTEST.md` (roteiro para 3 a 5 pessoas).
- No log, a linha `ÁREA a -> b: quadro da troca N ms`; no console, `viajar LUGAR seguir` (segue nas paradas, para capturas).

**Testes:**
- `gradlew verificar` verde em 12 min 51 s (fumaça 16 áreas × 3 sementes + viagem; VT-01 442/0; VT-03 144/0; AT-16). `ReferenciaTest` passa **sem regenerar**. `validateContent` 0 aviso.
- **ET-12** (1920 × 1080, RX 6650 XT; média / 1 % pior / chamadas): vila de dia 571 / 373 / 35; vila à noite 385 / 252 / 37; Brasa-Velha de dia 1.543 / 486 / 30; à noite zoom 1 1.085 / 250 / 37; de longe à noite 929 / 537 / 48; vau de dia 966 / 245 / 25; Cadinho à noite 2.542 / 1.134 / 43. Troca de área: quadro de 15 a 71 ms (183 ms na primeira, JIT frio); chegada da viagem a Brasa-Velha 18 ms no quadro, ~1,5 s do comando à área desenhada (viagem a vel. 6). Atlas igual ao do R5: 266 sprites, 7 páginas indexadas de 8192² + 1 RGBA, 24 MB em cache.
- **ET-13** (robô, 3 h, semente 101): **incompleto**: a rodada foi interrompida aos ~15 min pelo Claude Code, por memória baixa no sistema (não pelo jogo). Até ali: 0 ERROR, heap depois do GC 21 MB (6 min) → 20 MB (13 min). A rodada de 10 min do R8-04 passou (3 viagens, 5 lugares). **Rodar de novo** com a máquina livre: `gradlew :game-client:resistencia` (3 h).
- **L3:** zip aberto numa pasta limpa, `Etrava.exe` com `PATH` sem Java e sem `JAVA_HOME`: abre com o Java 21 embutido, menu em ~6 s.

**Como ver:**
- Capturas: `docs/capturas/r8/parada/` (`contato.png` tem as 25: Brasa-Velha em 3 pontos de dia e à noite, os 5 interiores, os trechos, o vau com e sem estacas, mapa, viagem no meio, chegada, volta, Ilda e Dalva em conversa, o cão). Regerar: `gradlew :game-client:captures -Proteiro=r8 -Psaida=docs/capturas/r8/parada`.
- O jogo pelo zip: `game-client/build/package/Etrava-0.2.0-win.zip`. No IntelliJ: `gradlew run` como sempre.

**Falta / a decidir:**
1. **A viagem inteira à mão, sem console** (R8-06): eu não tenho como jogar com mouse; o robô viaja pelo mesmo comando da tela de viagem, mas ninguém fez o caminho do menu ao Cadinho e de volta clicando. Peço que você faça uma vez antes de mandar o zip, ou que entre no playtest.
2. **A sessão humana de 3 h** e máquina fraca/sem Java de outra pessoa: no playtest (`docs/PLAYTEST.md`).
3. **ET-13 de 3 h** do robô: rodar de novo (acima).
4. **Aprovar D-171** (retratos aceitos como saíram; robô pode sortear Pedra-Mansa e é recusado; `viajar … seguir`).
5. **Etiqueta `v0.2.0`** e mandar o zip para o playtest.

## Parada do R7 (integração e ritmo)
**Feito (R7-01 a R7-05):**
- **Comarca do cobre** (R7-01): Brasa-Velha, o vau e a estrada saíram da comarca de Pedra-Mansa. Chegar lá abre o Cap. II do jogador, e o motor marca `esteve_fora` (e o dia em que saiu).
- **A vila comenta a ausência** (ET-10): na volta, Marta, Gil e Ibbo falam da ausência na primeira conversa. A carta do Cap. I chega a quem está fora, e **ler a carta agora mostra a carta** (antes mostrava só "Lacrada com cera comum…", defeito desde o R3).
- **Jogador automático `viajante`** (R7-02): trabalha na vila até o dia 12; ouve falar de Brasa-Velha no fogo do Posto; viaja a pé; vive de trabalho lá (dorme no Cadinho); volta no dia 32. `desfechos -Ppolitica=viajante` e a tabela nova **por estágio**.
- **ET-05b** (R7-03): a Vessa viaja junto a pé e com a caravana (passagem e trabalho), no meio da jornada interrompida, e vai embora se ficar sem salário na estrada; mesmo hash ao salvar e carregar em cada passo.
- **O acampamento do vau** (R7-04 + arco `v0_acampamento`): Sena no vau a partir do dia 31; com A2 em `averiguacao`, Aurel e Avel sob guarda lá, com falas novas e 8 conversas.
- **Caravana:** os guardas andam com ela; fica 22 h parada (chegava a cada 20 h); textos "A caravana A caravana" e "a a caravana" corrigidos.

**Testes:** `gradlew verificar` verde em 12 min 16 s (fumaça 16 áreas × 3 sementes + viagem, 0 falha; VT-01 0 falha; VT-03 144 medidas, 0 falha). Testes novos: `ComarcaTest`, `ViajanteTest` (20 sementes, 0 derrota, fome < 100), `AusenciaTest` (ET-10), `AcampamentoTest`, 5 de ET-05b no `GrupoTest`. Crônicas de referência do Cap. I: todo evento igual. **Desfechos 60 d × 20, por estágio** (iguais em `parado` e `viajante`: os arcos não dependem do jogador que só trabalha): B1 pacto 95 %, recusa 5 %; B2 oren_leva_resposta 55 %, mina_some 45 %; B3 caravana_chega 35 %, sal_de_fora 20 %, racionado 40 %, braco_perdido 5 %; p1_taxa grão 30 %, resmungando 50 %, manda embora 20 %. Só com o jogador: B1 guarda_propria/tomada, B2 reconhecem_se/averiguada, v1 fica_na_guarda/segue_com_jogador.

**Como ver:**
- Capturas: `docs/capturas/r7/` (a carta chegando em Brasa-Velha; a Marta na volta). Regerar: `gradlew :game-client:captures -Proteiro=r7 -Psaida=docs/capturas/r7`.
- A crônica do viajante (5 sementes, 45 dias): `gradlew :core-sim:test --tests "*AusenciaTest"` → `core-sim/build/et10/`.
- No jogo (IntelliJ): começar, ir ao Posto ao meio-dia (Ibbo e o viajante falam de Brasa-Velha), `viajar` pelo mapa; voltar depois do dia 31 e falar com a Marta.

**A aprovar (D-168, D-169):** comarca do cobre; ausência comentada antes da taxa; caravana 22 h; `v0_acampamento` em vez de mexer no A2.

**Pendências para o R8:** retratos de 14 NPCs (empréstimo); prop das estacas no vau; ninguém jogou a viagem inteira à mão; desempenho com as duas regiões (ET-12) e a sessão de 3 h (ET-13).

## Parada do R6 (conteúdo)
**Feito (R6-01 a R6-23, mais R6-01b e as junções):**
- **Arcos:** B1 a rota de Torek, B2 os quatro da carroça (e J5 o Caolho), B3 o sal que falta, J1–J4, F0–F5 (notícias de fora), `p1_taxa` (a ajuda da estrada em Pedra-Mansa), `v1_vessa`. O Cap. II anda em paralelo desde o dia 1 (D-165).
- **Gente:** 20 NPCs novos com agenda e fala (7 de camada A contando Vessa e Oren; 10 de B; 4 de C), a caravana do sal com caravaneira, carroceiro e dois guardas.
- **Mundo:** caravana do sal andando desde o dia 3 (chegada inteira sobe `sal_chegou_inteiro`); entreposto abastecido pela caravana; Cadinho e pátio; trabalhos `fole_forno`, `carregar_entreposto`, `guarda_caravana`, `ponte_vau`; inimigos desertor e cão de guarda; os três lugares da estrada revelados por conversa no Posto.
- **Texto:** 105 conversas ambientes, a carta do Cap. I (60 `letter:`), o balanço da estação (38 fragmentos), 23 documentos, Pedra-Mansa reagindo (Marta, Gil, Ibbo, Avel).
- **Fora do conteúdo:** NPCs não ficam mais um em cima do outro (D-167, o bug que você relatou).

**Testes:** `gradlew verificar` verde (fumaça 16 áreas × 3 sementes + viagem, 0 falha; VT-01 0 falha; VT-03 144 medidas, 0 falha, pior 0,63). `validateContent` 0 aviso. Crônicas de referência do Cap. I: **todo evento igual**, só linhas novas dos arcos e da caravana. ET-14 (`relatorio`): todas as metas da §2.9 batidas (NPCs 43, fatos 191, documentos 23, conversas 105, itens 72). ET-03/ET-11 (`desfechos` 60 d × 20): todo arco chega a desfecho; 0 de 32 trágico em mais da metade; leves por padrão: J1, J2, J3, J5. B3: 35 % leve, 55 % ambíguo, 10 % trágico. ET-15 pelo validador.

**Como ver:**
- **A leitura da parada:** `docs/expansao/v0.2/roteiro_r6/` (Juna, Garran, Mina, Belmiro, Rede, Vessa, Oren). Todos os NPCs: `gradlew :tools:roteiro` → `build/roteiro/`.
- Capturas: `docs/capturas/r6/` (assembleia no pátio e a fala da Juna, pátio em dia de mercado, a obra no vau, o Cadinho à noite, o balanço do dia 60). Regerar: `gradlew :game-client:captures -Proteiro=r6 -Psaida=docs/capturas/r6`.
- No jogo (IntelliJ, `--debug`): F1 → `area brasa_velha`; `arco b1_rota assembleia` e `avancar 49` para a assembleia; `falar juna`.

**A aprovar (D-165, D-166, D-167):**
1. Cap. II em paralelo ao Cap. I desde o dia 1.
2. B3: a chegada do sal sorteada no prazo, com peso por proteção e por guarda.
3. Retratos emprestados para 14 NPCs de camada B e C até o cartão de arte do R8 (~420 créditos).
4. Avel diz "Caldris".
5. NPCs empilhados se afastam (roda de vagas).

**Não testado / pendências:** os guardas não andam com a caravana; no vau só Rui e Vicente conversam; prop das estacas no vau; Brasa-Velha com `comarca: pedra_mansa` (provisório); "esteve fora" em Pedra-Mansa usa `knowsPlace`; ninguém jogou a cidade à mão com o conteúdo.

## Parada do R5 (arte em massa)
**Feito (R5-01a a R5-17, mais R5-11b, R5-14b, R5-14c criados na conferência):**
- **Os quatro pontos do ET-09:** escória mais calma (R5-01a); a Velha esmaece só até 0,6 (R5-01b); casca de tijolo em ruína no lugar do enxaimel (R5-03); luz do forno de todos mais forte (R5-02).
- **Brasa-Velha inteira** (R5-13): 96 × 72 m, a fatia no mesmo lugar; 12 fornos (o sete entre eles, sem destaque), 14 casas, casa dos fornos, casa da Rota, portão, paliçada e casca, um bairro abandonado ao sul; pontos das agendas do R6 (`casa_N_porta`, `forno_turno_1..3`, `patio_banca_1..4`, `portao_guarda`, `rota_balcao`, `velha_pe`); portas que levam aos **cinco interiores** (R5-11, R5-11b: Cadinho com escada, prático, entreposto, casa dos fornos, Rota; parede e piso de tijolo).
- **Estrada do cobre** (R5-14, 14b, 14c): a rota de teste saiu; Posto → descampado → **o vau** (rio de borda a borda, água funda e rasa, ponte caída, pedágio, acampamento dos agrimensores) → subida com trilho velho → Brasa-Velha, 4 pernas de 3 h. Terreno de água novo no jogo.
- **Gente** (R5-05 a R5-09): 19 pessoas novas, mais Caolho e três desertores; Vessa com golpe, dano e queda; guardas da caravana lutam.
- **Objetos, móveis, ícones** (R5-04, R5-10, R5-12): 16 objetos (12 de forno e escória, 4 do vau), 15 móveis, 22 ícones.
- **Retratos** de Juna, Garran, Mina, Belmiro e Rede Saran (R5-15) e **a ilustração do mapa da região** na aba Região (R5-16).

**Testes:** `gradlew verificar` verde no `main` final em 11 min 52 s (fumaça 16 áreas × 3 sementes + viagem de ida e volta, 0 falha). `validateContent` 0 aviso (VT-04 a VT-07). Pedra-Mansa: capturas `v8` contra a base de antes do R5 (`cc0e557`) **24 iguais, 0 diferentes**. VT-03 `brasa_rua` 32/32. Bench 1920 × 1080 (RX 6650 XT): Brasa-Velha à noite em zoom 1, 1.237 FPS / 1 % pior 652, 25 chamadas; vista de longe à noite, 864 / 521, 37 chamadas; de dia no centro, 1.603 / 836. Atlas: 266 sprites, 7 páginas (D-162). Dreamina no R5: 270 créditos (retratos 150, mapa 120); total da 0.2: 480 de 1.200.

**Como ver:**
- `docs/capturas/r5/parada/contato.png` (as 20 cenas), `gente_r5.png` (a gente toda), `docs/capturas/r5/retratos_r5.png`; a cidade inteira em `docs/capturas/r5/cidade/cidade_dia_z0.png` (regerar com `gradlew :game-client:captures -Proteiro=r5_cidade`).
- Regerar: `gradlew :game-client:captures -Proteiro=r5 -Psaida=docs/capturas/r5/parada`; `-Proteiro=r5_regiao` (mapa da região e o vau); `-Proteiro=r5_interiores`.
- No jogo (IntelliJ, `--debug`): F1 → `area brasa_velha` e entrar pelas portas; `area cobre_vau`; `mapa regiao`. Medir: `gradlew :game-client:bench -Parea=brasa_velha -Pcmds="tp 62 20;hora 22;zoom 1"`.

**A aprovar:**
1. **A cidade e a estrada como direção visual** para o conteúdo do R6 (NPCs, agendas, falas em cima destes mapas).
2. **Portão ao sul, não a oeste** (D-161 §1): não existe variante do portão para o outro eixo. Se quiser a oeste, é um cartão de arte (`bv_portao_y`) e um ajuste no mapa.
3. **Guardas da caravana com a lança comprida** e **Nonô sem fuligem no rosto** (D-161 §2).
4. **Atlas em 7 páginas**, conjuntos por região só na 0.3 (D-162).

**A ver (gosto, não defeito):** o pátio e as casas ficam bem vermelhos ao lado do chão de escória; o bairro sul é de propósito mais vazio que o norte; a tenda clara dos agrimensores destoa de propósito (lona de Caldris).

**Não testado:** andar à mão pela cidade e pelo vau; a cidade com NPCs (R6); a caravana real indo e voltando (R7).

## Parada do R4 (companheira)
**Feito (R4-01 a R4-08):**
- **Grupo:** uma companheira por vez (`World.MAX_GRUPO`). Ela segue o jogador de área em área, refazendo o caminho quando ele se afasta.
- **Combate com lados:** cada inimigo escolhe o alvo hostil mais perto (jogador ou aliada), com histerese para não ficar trocando; ela ataca o alvo do jogador e recua quando a vida baixa.
- **Cair, morrer, arrastar (R4-05):** a zero ela cai e levanta com 30 % da vida quando a luta acaba. Em área letal, contra inimigo letal ou com ficha sem `downs`, morre: sai do grupo, ato `companheira_morreu`, memória em quem a conhecia, crônica de morte. Jogador derrotado com ela de pé: ela o arrasta. Sem roubo, no mesmo lugar, 1 a 2 h depois. Sem ela, a derrota é a de antes.
- **Salário, saídas, testemunha, comentários (R4-06):** paga por dia; sem pagamento, ela vai embora pela conversa certa; vê os atos do jogador a qualquer distância; comenta de vez em quando (90 s de intervalo); conversa até 4 m.
- **Tela (R4-07):** golpe, dano e queda; retrato e barra de vida acima das do jogador (cinza quando caída); avisos "vai com você", "seguiu o próprio caminho", "caiu", "morreu".
- **Calibragem (R4-08):** ficha `aliada_lanca` em `content/allies.yaml` (vida 62, dano 6,5, perícia 24, foge abaixo de 30 %). Na Luta 30 com ela: 3 saqueadores 96,5 % de vitória, 4 desertores 45 % (sozinho: 15,5 % e 0 %). Sozinho, a tabela é idêntica à do MVP.
- Nenhuma companheira real no `content/` ainda: a Vessa é do R6.

**Testes:** `gradlew verificar` verde no `main` depois do R4-05 + R4-07 (11 min 24 s); e de novo no fim do R4-08 (11 min 10 s). Na primeira rodada depois do R4-08 o portão reprovou: os testes de grupo copiavam a ficha de teste por cima da `allies.yaml` nova; agora a acrescentam. `CombatTest` 23/23; `GrupoTest` (ET-05a: entra, 3 áreas, luta, paga 2 dias, 3 sem pagar, vai embora; mesmo hash a cada passo) verde; `gradlew :tools:lutas`: coluna "sozinho" idêntica à `lutas_mvp.md` (ET-16).

**Como ver:**
- `gradlew :game-client:captures -Proteiro=r4` → `game-client/build/capturas/r4/` (`aliada_seguindo`, `aliada_luta`, `aliada_caida`).
- No jogo (IntelliJ, `--debug`): F1 → `grupo teste avel` põe Avel no grupo como aliada de mentira; `encontro saqueadores_posto` na estrada para lutar ao lado dela; `grupo cair` / `grupo levantar`.
- Calibragem: `docs/expansao/v0.2/lutas_r4.md` (as 4 rodadas e a tabela).

**A aprovar (D-158):**
1. **A meta da calibragem mudou.** A arquitetura pedia 60–75 % "de vitória ou fuga" com aliada na Luta 30; ao pé da letra, a aliada deixaria o jogador pior do que sozinho. E nenhuma ficha põe 3 saqueadores e 4 desertores na faixa ao mesmo tempo (o salto de 3 para 4 inimigos é grande demais). Fiquei com: média de vitória das duas lutas de gente em 60–75 % (deu 70,8 %), 4 desertores ≥ 40 %. Consequência: com ela, 3 saqueadores viram luta quase ganha (96,5 %). Se quiser que 3 saqueadores continue perigoso com ela junto, o ajuste é nos inimigos, não nela (fora do R4).
2. **Quem morre:** também a aliada com ficha `downs: false`, além do critério do jogador.
3. **Queda de NPC sem animação de luta** usa a folha do saqueador (o corpo caído fica com cara de bandido). Só acontece com NPC de teste: a Vessa nasce no R5 com `papel: saqueador` na ficha do Blender e tem golpe, dano e queda próprios.

**Não testado:** ET-05b (ela junto numa viagem a pé e de caravana) é do R7; jogar à mão com ela pela tela; a morte dela vista na tela (só por teste).

## Parada do R3 (caravanas e economia de rota)
**Feito (R3-01 a R3-07):**
- **Caravanas** andam sozinhas de hora em hora: esperam, viajam pela rota, param no outro extremo e voltam. Um sorteio de assalto por viagem (fluxo próprio): intacta, roubada (perde 40–80 % da carga) ou perdida (some 2 ciclos). Proteção da rota e guardas reduzem o risco: com a rota protegida, o assalto cai a 0,20× (meta: perto de um quarto).
- **Economia:** comerciante abastecido por caravana só repõe estoque quando ela chega; preço por lugar e por escassez (vale para compra e venda, sem lucro de ida e volta). Sem dado novo, nenhum preço do Cap. I mudou.
- **A notícia viaja com gente (ET-08):** quem chegou numa caravana assaltada conta; ninguém do destino sabe antes da chegada.
- **Pedágio** feito só com dado: pagar libera a passagem até um dia; furar pelo mato dá um ato que os cobradores contam (condição `varDay`, efeito `setVarDay` e efeitos de saída, pelo orquestrador).
- **Carta de Pedra-Mansa** chega com a caravana ao lugar onde o jogador está, ou por viajante em 10 dias.
- **Ir com a caravana:** pagando a passagem ou trabalhando de guarda (pago na chegada); sem sorteio de perigo a pé; se ela for assaltada com o jogador junto, ele cai no encontro na estrada.
- **Tela:** "Caravanas que saem daqui" na tela de viagem, com "sai amanhã cedo" etc.; avisos de chegada e de chegada roubada.
- Nenhuma caravana real no `content/` ainda: a do sal é do R6.

**Testes:** `gradlew verificar` verde no `main` em 11 min 42 s (build 42 s, fumaça 5 min 54 s, vt01 2 min 39 s, vt03 1 min 16 s, at16 1 min 10 s). Crônicas de referência do Cap. I sem mudança. `CaravanaTest`, `EconomyTest` (ET-04), `NoticiaTest` (ET-08), `PedagioTest`, `CartaTest` verdes.

**Como ver:** `docs/capturas/r3/` (`caravana_pronta`, `caravana_espera`, `caravana_aviso_chegou`, `caravana_aviso_roubada`). No jogo (IntelliJ, `--debug`): F1 → `caravana teste` põe uma caravana de teste na vila.

**A aprovar (decisões em D-156):**
1. Caravana perdida com o jogador junto = emboscada na estrada (ele não some com ela).
2. A tela só oferece ir pagando; quem não tem dinheiro vai trabalhando automaticamente. Escolher trabalhar com dinheiro no bolso fica para quando a tela for mexida.
3. ET-04 passa com semente fixa; em algumas sementes duas chegadas roubadas deixam o sal pouco acima de 30 %. Calibrar no R7 com a caravana real.

**Não testado:** viajar com a caravana pela tela à mão; nenhuma caravana real ainda (R6).

## Parada do R2 (fatia de Brasa-Velha — portão visual ET-09)
**Feito (R2-01 a R2-07):** as rampas da cidade (11 cores); o kit `predio` e as 6 construções (duas casas de tijolo e a do prático, o forno de todos com a boca acesa, o Cadinho de dois pisos, o entreposto com o azul dos Cantões); a Velha (18 m) e o forno morto; o chão de escória e de tijolo; Juna, Garran, Ilda e Dalva; o quarteirão de 44 × 32 m (rua torta, vielas, pátio da escória com as bancas); 22 capturas e o lado a lado com a vila.

**Testes:** `gradlew verificar` verde (11 min 10 s no branch do R2-07; 10 min 52 s no `main` antes dele). VT-03 na rua nova (`brasa_rua`, 8 horas × 4 zooms): 32/32 nas duas rodadas; pior razão 1,78 às 5h30 no zoom 1 (regra ≥ 1,6). Bench em 1920 × 1080: média 1173 FPS, 1 % pior 491, 25 chamadas por quadro. Pedra-Mansa sem um pixel mudado. Dreamina no R2 depois do R2-01: 0 créditos (total da 0.2: 210 de 1.200).

**Como ver:** `docs/capturas/r2/` — comece por `comparacao/todas.png` (vila × Brasa-Velha de dia, entardecer e noite), depois `velha_longe_dia.png`, `rua_noite_z1.png`, `forno_noite.png`, `pessoas_dia.png`, `prancha_geral.png`. No jogo (IntelliJ, `--debug`): F1 → `area brasa_velha`; `figura personagem.juna_calder 36 17` põe uma pessoa na rua.

**A aprovar (ET-09, [trava]):** a fatia como direção para a arte em massa do R5. Os quatro pontos que vi e sugiro corrigir no R5 (diga se concorda ou se algum deve voltar já):
1. **O chão de escória** forma manchas grandes de "camuflagem" que repetem e dominam a imagem no zoom 0 e 1 (o VT-03 passa; é gosto, não leitura). Sugestão: manchas menores e menos contraste, mais perto da calma do chão de Pedra-Mansa.
2. **A Velha some inteira** quando o jogador passa atrás dela (o esmaecer de 0,28 vale para os 18 m). Sugestão: marco alto esmaece só até ~0,6, ou só a parte de baixo.
3. **A casca da fundição** usa as paredes de enxaimel de Pedra-Mansa como marcador: destoam. O R5 faz a parede de tijolo em ruína.
4. **A luz do forno de todos** à noite: a boca brilha, mas pouco chão em volta acende. Sugestão: luz mais larga ou mais forte no R5.

**Também a ver:** Juna continua estreita (a vara de ferro é que a separa); Dalva, de roupa escura, é a que menos destaca do chão.

**Não testado:** andar à mão pela cidade; as quatro pessoas como NPCs (só existem como figura de console até o R6).

## Parada do R1 (mundo em regiões e viagem)
**Feito (R1-01 a R1-12, mais R2-01 e R2-02 da arte e R4-01):**
- **Save 8** com migração dos esquemas 6 e 7 (ET-06: `MigracaoTest` 13/13).
- **Lugares, regiões, rotas e perigos** em `content/world/`; um lugar só aparece depois de o jogador ouvir falar dele (ET-02: `LugarConhecidoTest`).
- **Viagem:** sair por uma saída de estrada abre "Para onde seguir"; a viagem anda o mundo de hora em hora, pode ter emboscada e retomar, cansa depois de 16 h. 12 h de viagem = 12 h parado, mais a chegada (ET-01: `ViagemTest`).
- **Capítulos:** o Cap. I fecha no dia 30 por `chapters.yaml`; quem está fora da comarca recebe carta (texto congelado no dia 30).
- **Ritmo Explorador** no novo jogo: um arco pessoal só começa a correr quando você ouve falar dele; os de mundo correm normal. Em 20 sementes paradas, nenhum dos 10 arcos pessoais fecha.
- **Mapa da região** (aba nova do mapa; papel em branco até a ilustração do R5) e **agendas por lugar**.
- **Validador do mundo** (ET-07, parte do mundo): 8 regras novas — área com lugar, rotas ligando saídas de viagem, mundo conexo, 2 fontes por lugar, perigos, agendas, camada por capítulo, presença — cada uma com um caso quebrado no teste.
- **`recarregar`** (F1): relê `content/` sem reiniciar.
- **Rota de teste provisória** (some no R5) e fumaça com viagem de ida e volta.
- **Brasa-Velha (arte):** rampas de cor e STYLE §12 (R2-01); o kit de prédio e as duas primeiras casas (R2-02): `bv_casa_pratico` e `bv_casa_tijolo` a/b/c. Pedra-Mansa intacta.

**Testes no `main`:** `gradlew verificar` verde em 10 min 33 s (build 16 s, fumaça 8 áreas + viagem nas 3 sementes, VT-01 429 verificações 0 falhas, VT-03 ok, AT-16 passa). Crônicas de referência: nesta sessão, nenhuma mudança; no R1 inteiro, só a linha `hash:` duas vezes (D-152).

**Como ver:**
- Prancha das casas: `.claude/worktrees/agent-af43bef23510759fb/build/r2/r2-02.png` (ou `gradlew :tools:renderArt -Pso=bv_casa_tijolo,bv_casa_pratico` e a prancha do R2-02).
- Tela de viagem: `gradlew :game-client:captures -Proteiro=r1` → `game-client/build/capturas/r1/contato.png`.
- No jogo (IntelliJ, com `--debug`): vá à estrada, F1 → `viajar estrada_do_cobre_teste`; ou ande até a saída leste da estrada. Novo jogo → ritmo "Explorador"; F1 → `arcos` mostra quem "espera o jogador ouvir falar".

**A aprovar:**
1. As casas de Brasa-Velha (prancha do R2-02): tijolo, chapa remendada, empena de fundição quebrada; a `tijolo_c` refeita com dois contrafortes baixos.
2. `known: debug` para lugar de teste e as outras decisões de junção (D-153).
3. Explorador: o menu não lembra a escolha entre jogos (fica para quando o HUD/menu for mexido).

**Não testado:** jogar à mão uma viagem pela tela (a fumaça viaja pelo console; o bot não anda até a saída); o Explorador numa partida longa à mão.

## Parada do R0 (0.2 planejada)
**Feito:**
- **Plano da 0.2** (`docs/expansao/v0.2/PLANO.md`): escopo, conferência da arquitetura contra o código (66 pontos, os que mudam o plano na §2), 9 marcos, ondas, 17 testes de aceitação, orçamento, ordem de corte, riscos.
- **41 cartões** prontos para despachar: R0 (4), R1 mundo e viagem (12), R2 fatia de Brasa-Velha (9), R3 caravanas (7), R4 companheira (9, com o combate partido em dois). R5 a R8 com contrato resumido.
- **R0-01:** saves de exemplo do esquema 6 (dia 12; dia 31 com epílogo, da `v0.1.5`) e do 7 (dias 3, 15, 31), para provar a migração ao save 8.
- **R0-04:** `ARQUITETURA.md` com notas apontando a conferência; save renumerado (0.2 = esquema 8).

**Como ver:** `docs/expansao/v0.2/PLANO.md` (comece pela §1 e §3), depois os cartões. D-149.

**A responder ([trava], sem padrão):**
1. **DD-10:** o lugar novo é uma cidade das Terras de Ferrugem crescida dentro de uma fundição morta (12 fornos, um aceso e de todos; a chaminé morta "a Velha"), com um entreposto dos Cantões dentro (`NARRATIVA.md` §2.1). A: aprovado · B: outro lugar.
2. **DD-13:** no arco B2, havia **quatro** crianças na carroça de Avel, e uma delas é **Mina**, fundidora em Brasa-Velha. A: aprovado · B: outro número ou outra pessoa · C: adiar o B2.

**Com padrão (vale se não responder):** DD-11 a DD-21 (`DECISOES-DO-DIRETOR.md` §2): nome Brasa-Velha provisório; Vessa como companheira; Avel não alcançado; Torek só pelos cobradores; epílogo por carta para quem saiu; pode sair antes do dia 30; lugar só no mapa depois de ouvir falar; a companheira pode morrer em área letal; Dreamina até 1.200 créditos; música nova livre.

**Depois das respostas:** R0-03 (prancha de estilo de Brasa-Velha, Dreamina ≤ 150 créditos) → parada para você aprovar a prancha → R1 (código) e R2 (arte) andam juntos.

## Parada do P3 (fim da Fase P)
**Feito:**
- **`gradlew :tools:roteiro [-Pnpc=avel]`** → `build/roteiro/<npc>.md`: a conversa inteira de cada NPC em texto corrido, as escolhas numeradas, condição e efeito em português ("só se: …", "faz: …"), fatos pelo texto, `goto` como link. 23 NPCs + `indice.md`.
- **`gradlew :tools:relatorio`** → `build/relatorio/conteudo.md`: contagens (23 NPCs, 204 falas, 89 fatos, 16 arcos, 68 estágios, 10 documentos, 50 conversas ambientes, 6 trabalhos, 43 itens), cada fato com as suas fontes, cada arco como diagrama Mermaid com o desfecho padrão marcado, agendas (todas cobrem 24 h) e nomes fora do glossário (0). A coluna "meta" lê `content/metas.yaml` quando existir.
- **`gradlew :tools:desfechos [-Pdias=30] [-Psementes=50] [-Ppolitica=parado]`** → `build/relatorio/desfechos.md`: por arco, cada desfecho com frequência e dia; 50 sementes em 2,5 s.
- Glossário: Rusk, Tarso, Tobiel, Ivo e Trovão (já estavam no jogo, faltavam no glossário).

**Testes:** `gradlew verificar` verde em 10 min 28 s (build 21 s, fumaça 7/7 áreas nas 3 sementes, VT-01 431 verificações 0 falhas, VT-03 112/112, AT-16 passa).

**Como ver:** abra `build/roteiro/avel.md` (depois de `gradlew :tools:roteiro`; IntelliJ: Gradle → ETRAVA → tools → Tasks → verification → roteiro). O relatório e os desfechos ficam em `build/relatorio/`. Os diagramas Mermaid aparecem desenhados na pré-visualização de Markdown do IntelliJ.

**A aprovar:**
1. Os 5 nomes novos no glossário (provisórios).
2. O jeito de ler o roteiro: leia o Avel e diga se falta ou sobra algo (ex.: o título de cada seção é o ID do nó).
3. **Achado para a 0.2:** sem o jogador, quase todo arco cai sempre no mesmo desfecho; só Nalia e a divisa variam, e só a divisa chega a "leve". D-148.
4. Os itens ainda abertos das paradas P0–P2 (DD-60 a DD-67, meta do VT-03, oclusão 0,28).

## Parada do P2
**Feito:**
- **Sorteios separados** (P2-01): cada arco sorteia no próprio fluxo (`arco:<id>`); os outros são `rumores`, `dialogo`, `trabalho`, `encontros:<area>`, `combate`, `derrota`. Um arco novo não muda mais a história dos outros. As crônicas de referência mudaram de história uma vez (9 desfechos em 7 das 10).
- **Save 7** (P2-02): o save guarda cada fluxo (`meta.rngStreams`). Save antigo (esquema 6) carrega: o sorteio antigo vira o fluxo `legado`. Save de exemplo em `core-sim/src/test/resources/saves/esquema6_dia12.json`.
- **Teste de independência** (P2-03): um arco de teste que sorteia mais de 200 vezes não muda nenhum outro arco, em 20 sementes. Com um gerador só, o teste falha (provado).
- **Fumaça** (P2-04): comando de console `visitar tudo` / `visitar <area>`; `gradlew :game-client:fumaca` roda o jogo sozinho em 3 sementes passando pelas 7 áreas.
- **`gradlew verificar`** (P2-05): build → fumaça → VT-01 → VT-03 → AT-16, com tabela de tempos. É o portão de toda junção daqui em diante.
- **Conteúdo em pastas** (P2-06): `content/facts/*.yaml` (e `items`, `props`, `jobs`, `containers`, `encounters`, `enemies`, `merchants`, `deeds`) somam com o arquivo único; ID repetido aponta os dois arquivos.
- **Sombra e oclusão** (P2-07): a sombra pintada nos objetos vai para o chão, antes das pessoas; e quem cobre o jogador ficou mais transparente (0,42 → 0,28).

**Testes no `main`:** `gradlew verificar` verde em 10 min 43 s (build 16 s, fumaça 5 min 40 s com 7/7 áreas nas 3 sementes, VT-01 422 verificações 0 falhas, VT-03 112/112, AT-16 passa). PT-04, PT-05 e PT-06 passam. Bench (medido pelo agente no P2-07, nesta máquina): 333 FPS antes, ≈ 332 depois, 74 → 75 chamadas por quadro.

**Como ver:** `gradlew verificar` (IntelliJ: Gradle → ETRAVA → Tasks → other → verificar). No jogo: F1 → `visitar tudo` (o log mostra `VISITAR <area> ok`). A oclusão mais leve: ande atrás das árvores a oeste da casa perto do ponto 24,42 da vila.

**A aprovar:**
1. **Meta do VT-03 de 0,65 retirada.** Menor medida 0,63 (era 0,60). A causa na grama era a copa translúcida por cima do jogador, não a sombra (o P0-05 errou); o piso agora é a roupa contra o chão — a oficina às 21h, sem árvore nenhuma, dá o mesmo 0,63. Subir mais pede arte.
2. **Oclusão 0,28:** objetos na frente do jogador ficam bem mais transparentes. Veja se gosta da copa "fantasma" mais leve.
3. **Crônicas regravadas duas vezes** (a segunda só na linha `hash:`, porque o formato do save mudou). D-147.

**Não testado:** abrir um save antigo da 0.1.5 à mão no jogo (o teste automático cobre um save de exemplo); jogar à mão depois da P1 e da P2.

## Parada do P1
**Feito:** `EtravaGame` 2.292 → **836** linhas e `Simulation` 984 → **501**, sem mudar o que o jogo faz (D-146). Cliente em `etrava.client.app` (9 classes, de 51 a 531 linhas); núcleo em `api.AcoesDoJogador`, `world.TrocaDeArea`, `time.Avanco`, `npc.Agendas`, `knowledge.Rumores`. Rede de prova criada no começo: crônicas de referência (`gradlew :core-sim:atualizarReferencia` regrava; `ReferenciaTest` compara) e `tools/revisao/comparar_capturas.py`.

**Testes no `main` depois do último cartão:** `gradlew build` verde (validador sem avisos); `ReferenciaTest` 10/10; `ChaosTest` verde; capturas `v8` **24 iguais, 0 diferentes** contra a base de antes da P1; AT-16 passa; VT-01 427 verificações, 0 falhas; VT-03 112/112; `--bench=10 --area=vila` em 1920×1080: 365 FPS de média, 1 % pior 197, 74 chamadas por quadro (antes da P1, na mesma condição: 325 / 92 / 74).

**Como ver:** não há nada novo para o jogador. Para conferir: `gradlew build`; `gradlew :core-sim:test --tests "*ReferenciaTest*"`; o código em `game-client/src/main/java/etrava/client/app/` e `core-sim/src/main/java/etrava/sim/{api,world,time,npc,knowledge}/`.

**A aprovar:** a meta de 800 linhas do `EtravaGame` ficou em 836 (o que sobra é desenho de HUD e montagem de telas; vira cartão quando a 0.2 mexer no HUD).

**Não testado:** jogar à mão depois da P1 (tudo foi provado por crônica, captura e jogador automático). Sugestão: abrir o jogo e dar uma volta de 5 minutos — salvar, carregar, conversar, lutar.

## Parada do P0
**Feito:**
- **Créditos** (P0-02, P0-03): `content/creditos.yaml` (criação, os 24 títulos de Kevin MacLeod com a licença, sons CC0 e domínio público, fontes, ferramentas); regra **VT-17** no validador (todo título CC BY do manifesto tem de estar nos créditos); botão "Créditos" no menu principal e opção "Créditos" no epílogo (Voltar devolve ao epílogo); comando de console `creditos` / `creditos epilogo`.
- **`tp`** (P0-04): ponto bloqueado vai ao chão livre mais perto (até 12 células) e diz; a captura `campo_1200` volta a mostrar o campo.
- **VT-03** (P0-05): a folga curta (0,61) é a sombra da árvore assada no sprite cobrindo o jogador; correção no P2-07.
- **Versão 0.1.5** (P0-01): `Etrava-0.1.5-win.zip`, 155 MB.
- Cópias de trabalho antigas apagadas (inclusive a travada do V7).

**Testes:** `gradlew build` verde (validador sem avisos); `distWin` ok; AT-16 passa; VT-01 433 verificações, 0 falhas; `captures -Proteiro=p0`: 6 cenas, 0 problemas de limite; `captures -Proteiro=v8_luz`: 16 cenas. VT-03 medido: 112/112, menor 0,61.

**Como ver:** `docs/capturas/p0/` (menu, créditos em 720p/1080p/4K, epílogo, créditos sobre o epílogo). No jogo: `gradlew run` (IntelliJ: Gradle → ETRAVA → Tasks → application → run) → "Créditos" no menu; F1 → `creditos epilogo`.

**A aprovar:**
1. A tela de créditos e o texto dela ("ETRAVA — um jogo de Lucas": complete se quiser).
2. A etiqueta `v0.1.5` no git (feita depois do seu ok).
3. DD-60 a DD-67 (o caminho até a 1.0, `docs/expansao/`).

**Não testado:** a tela de créditos rolada até o fim só no teclado (a captura mostra o começo); o `Etrava.exe` aberto à mão.

- **Caminho inteiro até a 1.0** relido contra Ponto Seguro, lore e PRD (D-144): `docs/expansao/LACUNAS.md`, `CRONOLOGIA.md`, `GANCHOS.md`, `TRILHAS.md`, `v0.6-a-v1.0.md`. A aprovar: DD-60 a DD-67.
- Fase V aprovada em 2026-11-16. MVP: M0 a M7 concluídos; M8 com aprovação humana pendente (seção "Fechamento do M8").
- `gradlew build` verde em 2026-11-20 (commit `8191a6f`), validador sem avisos.

## Fase P — o que foi planejado (2026-11-20)
- `fase-p/PLANO.md`: escopo, **conferência da arquitetura contra o código** (7 diferenças, corrigidas no plano), 4 marcos, ondas, testes PT-01 a PT-08, orçamento, ordem de corte, riscos.
- Cartões: `P0.md` (5: créditos com regra VT-17 no validador, tela de créditos, `tp` da captura, folga do VT-03, versão), `P1.md` (13: crônicas de referência, comparador de capturas, 6 extrações do `EtravaGame`, 5 da `Simulation`/`Story`), `P2.md` (6: fluxos, save 7, independência, fumaça, `verificar`, conteúdo em pastas), `P3.md` (3: `roteiro`, `relatorio`, `desfechos`).
- Agentes: `.claude/agents/etrava-{codigo,conteudo,arte,mapa,mecanico,verificador}.md`.
- DD-01 a DD-04 seguem o padrão do plano (D-143).

**A aprovar:**
1. Os cartões da Fase P (sobretudo a troca de prova da P1: crônicas de referência + capturas idênticas, no lugar do hash do jogador automático — D-143 item 1).
2. DD-01 a DD-04 (padrões: 0.1.5; créditos no menu e no fim do epílogo; propostas do M7 aprovadas; nenhuma faixa trocada). O crédito de criação diz só "Lucas": complete se quiser.

**Não testado:** nada foi implementado; os números de linha dos cartões são do commit `8191a6f`.

## Fase V — visão rápida
| Marco | Nome | Situação |
|---|---|---|
| V0 | Correções e ferramentas (zoom, rolagem, modo de depuração, visibilidade, `gradlew captures`) | **concluído** |
| V1 | Pipeline Blender + pixelizador, densidade dobrada, fatia — **portão visual** | **concluído** (aprovado, D-104) |
| V2 | Gente (25 humanos, animações de vida comum) | **concluído** (aprovado) |
| V3 | Criaturas e combate | **concluído** (aprovado) |
| V4 | Natureza e terreno | **concluído** (aprovado) |
| V5 | Arquitetura e exteriores | **concluído** (aprovado) |
| V6 | Interiores, objetos e itens | **concluído** (aprovado) |
| V7 | Interfaces | **concluído** (aprovado) |
| V8 | Acabamento e entrega — **portão final** | **concluído** (aprovado) |

## Feito no V1
- **Pipeline de ponta a ponta** (`tools/blender/`, `tools/.../art/pixel/`): YAML do objeto → Blender 5.3 em segundo plano (6 processos, cache por hash) → passes PNG 16 bits → pixelizador → folha PNG + JSON em `assets/arte/` → `assets/manifest/arte.yaml` (gerado). Tarefas: `renderArt`, `pixelize`, `sheets`, `importTextures`, `blenderTeste`. Teste do cubo: 1 m cai exatamente num losango, 64×60 px.
- **Pixelizador:** voto por material, valor por luz × oclusão + textura, rampas da paleta em faixas, linhas internas por salto de profundidade, limpeza, contorno seletivo, decalques (olhos, óculos), brilho noturno, montagem com recorte comum. 7 testes unitários com passes sintéticos (mesmo passe = mesmos bytes, nada fora da paleta, contorno fechado, voto sem mistura, sombra, brilho).
- **Paleta v3** (`tools/art/paleta.yaml`): as 53 cores do M8 + rampas novas (~70 cores, 47 rampas). Validador: **VT-04** (cada pixel da arte nova na paleta, com arquivo e posição) e parte do **VT-05** (8 direções, animações do papel, âncora).
- **Densidade dobrada (D-086):** `ART_SCALE = 2`; escala por entrada do manifesto (arte do M8 ampliada 2×, sem quebrar nada); câmera começa na escala 1 (720p) ou 2 (1080p).
- **A fatia:**
  - **aprendiz** e **Avel**: kit humano próprio (D-091), `parado`, `andar`, `correr` em 8 direções, 8 quadros cada; pé de apoio plantado por IK; o cliente avança o andar pela distância (D-095). Avel com gorro de lã, óculos na testa, barba grisalha, avental de couro e mangas de baixo; o aprendiz com camisa de linho, cinto, bolsa a tiracolo.
  - **carvalho** e **bétula**, duas alturas cada, laço de vento de 8 quadros com fase por posição, sombra projetada (substituem `prop.arvore` e `prop.arvore_b` no mapa inteiro, inclusive na mata além da borda).
  - **casa da oficina**: pegada 7×5 do mapa, base de pedra, enxaimel com reboco, colmo com fiadas, beiral, cumeeira amarrada, chaminé, porta, três janelas que acendem à noite.
  - **chão** (grama, terra, lajota) em textura de mundo com transição por máscara irregular (D-094) e **decoração** (tufos com vento, flores, pedrinhas) por `assets/config/decoracao.yaml`.
- **Dreamina:** 5 referências (aprendiz, Avel, carvalho, bétula, casa) e 10 texturas, **450 créditos** (saldo 7.850). Originais em `arte-bruta/`; texturas pelo funil em `tools/blender/texturas/`.
- **`STYLE.md` v3**, decisões D-091 a D-097, D-086 atualizada.
- **Testes:** `gradlew build` com **152 testes** (145 + 7 do pixelizador), validador sem erros; `gradlew vt03` **112/112**; **VT-16**: refazer a fatia inteira do zero (`renderArt -Pforce`) dá os mesmos bytes.

## V8 — Acabamento e entrega (2026-11-16)
**Feito:**
- **Luz e pós** (D-138): tabela dia/noite refeita e `lift`, o tom das sombras por hora. Noite azul com poças âmbar (estava quase preta), alvorada em dois passos, tarde dourada, entardecer menos laranja, crepúsculo violeta.
- **Passe de consistência:** prancha geral (`docs/capturas/v8/prancha_geral.png`, `tools/revisao/prancha_geral.py`) com gente, criaturas, objetos, móveis, natureza, construções, ícones e interface na mesma escala. A saturação média por categoria fica entre 0,36 e 0,41; nenhuma categoria destoa e nada foi refeito.
- **Limpeza** (D-141): gerador antigo de arte, `provisorio.yaml` e as pastas da arte do M8 apagados. **VT-06** no validador.
- **Desempenho** (D-140): atlas pronto em disco e páginas do atlas no mesmo lote.
- **Áudio** (D-139, pedido do diretor no meio do marco): 24 músicas (Kevin MacLeod, CC BY 4.0), 7 ambientes e 18 efeitos com variações (CC0 e domínio público), no lugar da síntese. O tocador sorteia a faixa do lugar, respira e toca outra.
- **Documentos:** `STYLE.md` (luz, som), `ASSETS_LICENSES.md` refeito, `DECISIONS.md` (D-138 a D-141), `docs/TESTES_MANUAIS.md` (VT-14).

**Números (RX 6650 XT, 1280×720):**
| Medida | M8 | V7 | V8 |
|---|---|---|---|
| Festa à noite, 15 NPCs, luz e pós | 503 FPS | 373 | **428** (1 % pior 231) |
| Chamadas de desenho por quadro | — | 161 | **77** |
| Montar o atlas na abertura | — | 5,3 s | **0,4 s** (lido do disco) |
| Do início ao jogo (`Etrava.exe`) | ~1,7 s | ~8 s | **~2,5 s** |
| "Detalhes do ambiente: baixo" | — | 372 | 433 (não é o gargalo) |
| ZIP | 51 MB | — | **155 MB** (66 de áudio, 21 do atlas pronto) |
| Textura do atlas | — | ~700 MB | ~510 MB (7 páginas indexadas de 64 MB + 1 RGBA de 64 MB) |

**Testes de aceitação da fase:**
| Teste | Situação |
|---|---|
| VT-01 zoom | **passa**: 432 verificações, 0 falhas |
| VT-02 depuração | passa (teste do cliente, no build) |
| VT-03 visibilidade | **passa** 112/112, duas rodadas; folga curta na grama (0,60–0,62) |
| VT-04, VT-05, VT-06, VT-07 | **passam** (validador, no build) |
| VT-08, VT-09 | passaram no V7; o roteiro v8 deu 24 cenas, 0 problemas de limite |
| VT-10 desempenho | **passa**: queda de 15 % contra o M8 (o teto é 40 %); abre em ~2,5 s |
| VT-11 (AT-16) | **passa** com duas sementes |
| VT-12 regressão | 197 testes verdes (129 + 52 + 16); o formato do save não mudou na fase (o `core-sim` só mudou no manifesto de assets) |
| VT-13 | aprovado no V1 |
| **VT-14 portão final** | **com o diretor** |
| VT-15 | passa (validador) |
| VT-16 | não refeito no V8: nenhuma arte foi renderizada neste marco |
| Jogador automático, 40 min a 8× | **sem erro nem aviso**: 2.497 ações, chegou ao dia 32 |
| `gradlew build` e `gradlew distWin` | **passam** |

- **Dreamina:** nenhum crédito no V8. Na fase inteira: 1.200 (450 + 660 + 90).

## Parada do V8 — portão final (VT-14)
- **Comparação M8 × V8:** `docs/capturas/v8/comparacao/todas.png` e uma imagem por cena na mesma pasta (vila de dia e à noite, taverna, Posto, estrutura, menu, conversa, mochila).
- **O resto do portão:** `docs/capturas/v8/` — `vila_alvorada`, `vila_entardecer`, `vila_longe_*`, `festa_noite`, `posto_noite`, `estrada_entardecer`, `estrutura_camara`, `oficina`, `curandeira`, `taverna_dia`, `comercio`, `caderno`, `vila_*_1080`.
- **A luz em dez horas do dia:** `gradlew :game-client:captures -Proteiro=v8_luz -Psaida=docs/capturas/v8/luz`.
- **No jogo:** `gradlew run` (IntelliJ: Gradle → ETRAVA → Tasks → application → run). F1 → `hora 5.7`, `hora 18.6`, `hora 19.4`, `hora 22`. **Ouça:** a música muda entre vila, noite, casa, taverna, estrada e estrutura; `encontro lobos_estrada` na estrada para o uivo e o rosnado.
- **O pacote:** `gradlew distWin` → `game-client/build/package/Etrava-0.1.0-win.zip`.
- Roteiro manual: `docs/TESTES_MANUAIS.md`, seção "Fase V — V8 (portão final, VT-14)".

**A aprovar:**
1. **A fase inteira** (VT-14).
2. **A luz** (D-138): a noite azul e o entardecer.
3. **O som** (D-139). Eu não escuto: escolhi as faixas por título, gênero e medida. Se alguma destoar do lugar, diga qual; trocar é uma linha em `tools/scripts/audio_livre.py`. A música pede crédito a Kevin MacLeod (já está no `ASSETS_LICENSES.md`; falta uma tela de créditos no jogo antes de distribuir).
4. D-138 a D-141.

**Problemas conhecidos do V8:**
- **Som nunca ouvido por quem o montou.** Volume nivelado por número; o caráter de cada faixa é palpite informado. Os passos por tipo de chão (terra, pedra, madeira) foram separados por medida de brilho, não de ouvido.
- A troca de faixa da lista (fim de uma, respiro, começo da outra) não foi exercitada em teste: as faixas têm de 1,5 a 5,5 min. Os sons de luta do lobo e do vulto também não foram disparados em teste automático.
- Falta uma tela de créditos no jogo (a licença CC BY pede o crédito visível a quem recebe o jogo).
- O ZIP passou de 51 para 155 MB (o orçamento do plano falava em 150; D-107 tirou o teto).
- VT-03 com folga curta na grama; uma rodada azarada pode dar 0,59.
- A primeira abertura sem atlas pronto (placa que não aceita textura de 8192, ou arte mudada) ainda leva ~5 s a mais.
- A captura `campo_1200` do roteiro `v8_luz` sai igual à da praça (o `tp 57 47` não pega).
- O executável ignora `--cmd` sem `--debug`: a festa foi medida pelo `gradlew run`.
- Sem medida no hardware de referência (GTX 1050) nem no mínimo (Iris Xe), como no M8.
- Ficou uma cópia de trabalho travada do V7 em `.claude/worktrees/agent-aa355f027c076cabc` (fora do git do projeto); pode apagar com `git worktree remove --force`.
- As pendências de cada marco (V2 a V7) continuam listadas nas seções deles.

## V7 — Interfaces (2026-11-16)
**Feito:**
- **Tema** (D-135): peças em `assets/ui/` por `gradlew :tools:generateUi`, pixel a pixel na paleta (madeira com cantoneiras de ferro, pergaminho, couro, botões nos 4 estados, abas-fita, rolagem, molduras, barras, livro, documento, bilhete, balões, ícones, 6 cursores). Prancha: `docs/capturas/v7/prancha_tema.png`.
- **Base** (D-136), em `game-client/.../ui/`: `Escala` (inteira por resolução), `Tema` (um só, criado no `EtravaGame`), `Ui`, `Foco` (teclado), `Hud`; como montar uma tela: `package-info.java`. Letra de título própria nos painéis.
- **Telas**, todas no tema novo, uma classe por tela em `ui/telas/` (o tema antigo saiu do código):
  - menu principal com névoa, brasas e fumaça; novo jogo; opções; salvar/carregar em cartões; pausa;
  - HUD: plaquinha de couro com sol/lua, dia, hora e bolsa; vida e fôlego em barras com ícone; avisos como bilhetes; balões; barras dos inimigos e números de dano;
  - conversa com retrato emoldurado e opções numeradas; comércio e contêiner com abas por categoria e dica do item; mochila em grade, com o **boneco vestido** e os encaixes de equipamento; ficha;
  - caderno em livro aberto (lista à esquerda, detalhe à direita, abas-fita); documento; mapa emoldurado; epílogo, derrota, morte, "resolver";
  - console de depuração no tema.
- **Teclado** em toda tela (setas, Tab, Enter, Esc; foco visível). **Cursores** ligados aos alvos do mundo (D-137).
- **Verificação:**
  - `gradlew build` verde, validador sem avisos (VT-04 inclui `assets/ui/`);
  - **VT-08:** teste automático com 80 itens no comércio, 60 fatos no caderno e 12 opções na conversa (roda, teclado, último item visível);
  - **VT-09:** `v7_vt09 -Pestrito`, 18 telas × 8 resoluções × 3 tamanhos de texto = 432 cenas, **0 problemas** de limite; capturas olhadas por amostra (o que não foi aberto está em "Problemas conhecidos");
  - `--bench=10 --area=vila`: 369 FPS de média, 1 % pior 224, 159 chamadas (antes do passe final, na mesma condição: 363 / 220 / 159).
- **Dreamina:** nenhum crédito.

## Parada do V7 — o que olhar
- `docs/capturas/v7/prancha_tema.png` (as peças), `docs/capturas/v7/menu.gif`.
- `docs/capturas/v7/telas/`: cada tela em 1280×720, 1920×1080 e 3840×2160 (`menu`, `novo`, `opcoes`, `salvar`, `carregar`, `pausa`, `conversa`, `comercio`, `conteiner`, `mochila`, `ficha`, `caderno*`, `documento`, `mapa`, `epilogo`, `derrota`, `morte`, `rendido`, `vt08_*`).
- `docs/capturas/v7/hud/`: dia, noite, avisos, balões nos três zooms, luta, console.
- No jogo: `gradlew run` (IntelliJ: Gradle → ETRAVA → Tasks → application → run). I mochila, C ficha, J caderno, M mapa; fale com alguém; F1 → `comercio posto`, `vt08 tudo`.
- Roteiros: `gradlew :game-client:captures -Proteiro=v7_telas -Pso=mochila` (uma tela), `-Proteiro=v7_vt09 -Pestrito` (tudo, ~9 min), `-Proteiro=v7_hud`. GIF: `-Pso=menu_gif` e depois `gradlew :tools:menuGif`.
- Roteiro manual: `docs/TESTES_MANUAIS.md`, seção "Fase V — V7 (interface)".

**A aprovar:**
1. **O tema** (é o que o jogador vê em toda tela): madeira, pergaminho com trama, couro, letra de título.
2. O caderno em livro aberto: um clique escolhe a anotação, o segundo (ou Enter, ou o botão) marca. Antes um clique já marcava.
3. O HUD sem número permanente de vida (aparece com o mouse em cima e quando a vida muda).
4. D-134 a D-137.

**Problemas conhecidos do V7:**
- **O critério "eu joguei uma conversa, uma troca longa, a mochila e o caderno em 720p e em 4K" não foi cumprido por jogo de verdade:** foi por captura e por teste automático. Precisa de alguém jogando.
- **Cursores nunca vistos:** captura de tela não mostra o cursor do sistema. Conferir jogando.
- **Miniatura dos saves** não vista com imagem real (os saves das capturas não têm miniatura).
- **Balão com cauda à direita** (`ui.balao_dir`) só conferido pelo código: nenhuma captura tem alguém falando junto à borda direita.
- Capturas não abertas uma a uma: menu em 4K, console, documento, epílogo, derrota, morte, "rendido"; a aba Pessoas do caderno só foi vista vazia.
- O bilhete de aviso cobre o canto de cima à direita dos painéis grandes.
- A trama do pergaminho aparece como manchas pontilhadas nos painéis grandes; discreta, mas visível.
- No comércio, esquerda/direita andam em linha, sem pular de uma coluna para a outra; com poucos itens, uma coluna fica vazia.
- Na mochila os encaixes em volta do boneco ficam soltos no quadro; a quantidade do item é pequena em 720p.
- Em 720p (escala 1) a moldura de madeira fica fina; em 1080p fica no ponto.
- Não há comando de largar item no núcleo, então a mochila não tem "largar". Não existe aba "diário": o caderno mantém as 5 abas do jogo.
- A janela de captura sem moldura (para 4K verdadeiro) só foi testada nesta máquina. A checagem de reticências do `LimitesUi` lê um campo privado do `Label`.
- O GIF do menu tem 6 MB.

## V6 — Interiores, objetos e itens (2026-11-16)
**Feito:**
- **Casca dos cômodos** (D-129): paredes por casa (oficina, taverna, moinho, curandeira), pisos de interior, parede da frente cortada a 0,4 m e borda reta do piso (`CascaInterior.java`, `assets/config/interiores.yaml`). Fim da pendência do M8.
- **Móveis** (D-130): mesa (3), mesa longa, balcão, lareira com fogo em laço, bancada, mó, cama (3), baú, ervas; velas nas mesas e no balcão.
- **Estrutura enterrada** (D-131): ardósia em junta corrida, paredes pela colisão (`ParedesEstrutura.java`), luz do buraco, fibra, entulho, laje.
- **Itens** (D-132): 43 modelos e ícones de 32×32; nenhum ícone do M8 em uso.
- **Luz viva** (D-133): fogo que tremula e feixe de sol com poeira (`LuzViva.java`, `FeixeJanela.java`, `assets/config/luz_viva.yaml`).
- **Verificação:**
  - `gradlew build` verde: 175 testes, validador sem avisos (VT-04, VT-07);
  - capturas v6 refeitas e olhadas: paredes 12, luz 13, estrutura 10, itens 6; capturas v5 refeitas (exteriores sem mudança);
  - `--bench=10 --area=vila`: **417 FPS** de média, 1 % pior 301, 159 chamadas (V5: 398 e 158).
- **Dreamina:** nenhum crédito.

## Parada do V6 — o que olhar
- `docs/capturas/v6/`:
  - `prancha_icones.png`, `prancha_moveis.png`;
  - `paredes/*_frente.png`, `*_dia.png`, `*_noite.png` (os 4 interiores);
  - `luz/` (feixe de manhã, meio-dia e tarde; lareira à noite);
  - `estrutura/entrada_sem.png`, `camara_com.png`, `corredor_*`, `nicho_com.png`, `camara_longe.png`;
  - `itens/mochila_*.png`, `comercio_*.png`.
- No jogo: `gradlew run` (IntelliJ: Gradle → ETRAVA → Tasks → application → run). F1 → `area oficina` (ou `taverna`, `moinho`, `curandeira`), `hora 12` para o feixe, `hora 22` para o fogo; `area estrutura`, `dar lamparina`, `equipar lamparina`.
- Roteiros: `gradlew :game-client:captures -Proteiro=v6_paredes` (ou `v6_luz`, `v6_estrutura`, `v6_itens`) `-Psaida=docs/capturas/v6/<nome>`.

**A aprovar:**
1. **A estrutura enterrada** (D-131): a ardósia em junta corrida, o feixe pontilhado, a laje e os sulcos, as fibras.
2. D-128 a D-133.

**Problemas conhecidos do V6:**
- Com a lamparina, a luz quente deixa a ardósia da estrutura acastanhada; o frio só aparece sem ela ou perto do feixe.
- O feixe de sol passa por cima de móveis e paredes; no piso de pedra do moinho a mancha puxa para o esverdeado.
- No interior a lareira ilumina também de dia (escuridão do cômodo fixa, já era assim).
- Na curandeira, o suporte de ervas fica na frente da boca da lareira (posição do mapa).
- A brasa da forja, do lado de fora, continua uma mancha clara chapada (pendência do V5).
- Itens pequenos em cima das mesas (dados, moedas) somem a 1×. Pares de ícone parecidos: cajado × lança curta, gibão × avental, carta × bilhete × lista.
- `piso_terra_batida` existe e nenhum cômodo usa. Tear/fiandeira, e barril próprio de taverna, não entraram (D-130).
- Sem teste unitário de `ParedesEstrutura` e de `CascaInterior`.
- Entrar e sair de cada cômodo jogando, e a oclusão caso a caso, não foram testados por uma pessoa.

## V5 — Arquitetura e exteriores (2026-11-15)
**Feito:**
- **Kit de construção** (D-124, `construcoes/casa.py`): enxaimel, pedra ou tábua; duas águas, quatro águas ou meia-água; colmo, tabuinha ou lousa; chaminés, alpendre, puxado, tabuleta, ervas, peças soltas, pás do moinho.
- **As 9 construções** refeitas, com a mesma pegada e a porta no mesmo lugar (D-125):
  - taverna, oficina, moinho (pás que giram), Posto, curandeira, celeiro;
  - `casa_pequena` (3 variantes), `casa_media` (3) e `casa_estreita` (2), escolhidas pela posição.
- **22 objetos de fora** (D-127, `construcoes/objetos.py`): cercas, poço, lampião, banca, tenda, carroça, barril, caixote, feno, sacos, espantalho, lápides, marco, placa, estaca, bigorna, forja com brasa, entulho, buraco, terra remexida, laje, banco.
- **Cliente** (D-126): a luz das janelas e a fumaça saem dos pontos do JSON da arte; fumaça nas chaminés e na forja.
- **VT-07** (`ValidaConstrucoes.java`, dentro do `validateContent`): pegada da ficha igual à do mapa, corpo dentro da pegada, porta desenhada perto do ponto de porta em cada lugar do mapa.
- **Verificação:**
  - `gradlew build` verde: 168 testes, validador sem erros (VT-04 e VT-07 passam);
  - capturas v5: 16/16, olhadas (dia, entardecer, noite);
  - nenhum exterior da vila ou da estrada usa mais a arte antiga;
  - `--bench=10 --area=vila`: **398 FPS** de média, 1 % pior 289, 158 chamadas por quadro.
- **Dreamina:** nenhum crédito.

## Parada do V5 — o que olhar
- `docs/capturas/v5/`:
  - `prancha_construcoes.png` e `prancha_variantes.png`;
  - `prancha_objetos_pequenos.png` e `prancha_objetos_grandes.png`;
  - `vila_dia`, `vila_entardecer`, `vila_noite` (vista de longe, todas as casas);
  - `praca_*`, `oficina_forja*`, `taverna*`, `moinho`, `celeiro_campo`, `curandeira`, `norte`, `cemiterio`, `posto*`.
- No jogo: `gradlew run` (IntelliJ: Gradle → ETRAVA → Tasks → application → run).
  - `hora 22` para as janelas acesas; perto do moinho, as pás giram; fumaça nas chaminés.
  - F1 → `area estrada`, `tp 63 20` para o Posto.

**A aprovar:**
1. **A identidade da taverna, da oficina, do moinho e do Posto** (D-125).
2. O moinho de vento, sem roda de água.
3. D-124 a D-127.

**Problemas conhecidos do V5:**
- **Desempenho:** 398 FPS e 158 chamadas por quadro na vila. No V4 eu tinha anotado 708 FPS e 65 chamadas, mas não sei se com a mesma posição e hora, então a queda real não está medida. Está dentro do VT-10 (M8: 503 FPS; queda de 21 %). As casas novas dividem páginas do atlas com as árvores; rever no V8.
- **O roteiro manual de entrar em cada porta clicando (D-072) não foi feito**: precisa de alguém jogando. O VT-07 só confere a posição.
- A oclusão com as casas novas (telhado alto sobre o jogador) não foi conferida caso a caso; a regra de translucidez é a mesma de antes.
- Cada construção isolada nas 4 horas do dia (tarefa 8) não foi capturada: há a prancha de dia e as cenas de dia, entardecer e noite.
- O puxado da `casa_pequena_c` fica na face oeste e não aparece.
- O monte de feno está redondo demais; a brasa da forja é uma mancha chapada.
- A fumaça é discreta; se pedir mais, aumento a taxa.
- Água-furtada, escada externa e varal não entraram (D-124, D-127). `fibra` e `luz_buraco` ficam para o V6.

## V4 — Natureza e terreno (2026-11-15)
**Feito:**
- **Árvores novas** (gerador próprio, sem Sapling — D-118), cada uma com laço de vento de 192 quadros:
  - castanheiro (3), freixo (3), pinheiro-silvestre (3, copa "guarda-chuva") e salgueiro (2, folha em cortina);
  - pincéis de folha novos no `folhas.pxo`; rampas novas só com cores que já estavam na paleta.
- **Espécie por área e região** (D-119, `Especies.java`, seção `especies` da `decoracao.yaml`):
  - vila: carvalho, castanheiro e freixo, com salgueiro junto ao moinho;
  - estrada: mais pinheiro;
  - as árvores além da borda seguem a mesma regra.
- **A árvore de Nalia** (D-120): peça única, `prop.arvore_nalia_morta/_viva/_cortada`, com o mesmo esqueleto nos três estados; o `props.yaml` aponta para ela.
- **Arbustos e miúdos** (D-121):
  - sabugueiro, zimbro, arbusto de folha larga e amora;
  - capim alto com espiga, capim seco, juncos, samambaia e cinco flores do campo;
  - cogumelos, folhas no chão, pedregulhos e troncos caídos (só além da borda);
  - `prop.pedras` refeito com a mesma pegada.
- **Decoração** na vila e na estrada, nada a 1 m de porta; sub-bosque além da borda (`alem_da_borda`).
- **Chão** (D-122): `pedra`, `plantio` e `tabuas` novos (sulcos e assoalho por textura procedural, `texturas/procedurais.py`). Nenhum terreno de mapa usa mais a arte antiga.
- **Vida ambiente** (D-123, `Ambiente.java`):
  - folhas que caem com as rajadas;
  - pássaros e borboletas de dia;
  - vaga-lumes (com luz própria) e mariposas nos lampiões à noite;
  - opção **Detalhes do ambiente: Alto/Baixo**.
- **Verificação:**
  - `gradlew build` verde, validador sem avisos;
  - capturas v4: 11/11;
  - `--bench=10` na vila: **708 FPS** de média, 1 % pior 138, 65 chamadas por quadro, com decoração, vento e vida ambiente (era 1.106 no V1; queda de 36 %, dentro do VT-10).
- **Dreamina:** nenhum crédito.

## Parada do V4 — o que olhar
- `docs/capturas/v4/`:
  - `especies.png`: as espécies lado a lado;
  - `nalia_estados.png`: morta, viva e cortada;
  - `miudos.png`;
  - `vila_manha_longe`, `vila_entardecer`, `vila_noite`;
  - `moinho_nalia_*` (os três estados no lugar);
  - `pomar`, `borda_vila`, `estrada`, `estrada_perto`, `posto`.
- No jogo: `gradlew run`.
  - F1 → `area estrada` para os pinheiros;
  - `tp 46 47` na vila e `prop arvore_nalia viva` (ou `cortada`) para a árvore de Nalia;
  - à noite (`hora 22`), vaga-lumes e mariposas.
- Prancha nova: `python tools/revisao/prancha.py SAIDA ESCALA POR_LINHA natureza/nome …`.

**A aprovar:**
1. **Os três estados da árvore de Nalia** (D-120).
2. As espécies e onde cada uma aparece (D-119).
3. Grama em três tons fora do V4 (D-122).
4. D-118 a D-123.

**Problemas conhecidos do V4:**
- Os avisos "encosta na borda" do castanheiro, do pinheiro e da árvore de Nalia são a ponta da sombra projetada, cortada no quadro. Nas capturas não aparece.
- O capim alto tem espigas que, num quadro ou outro, parecem soltas da haste.
- O assoalho (`tabuas`) é dos interiores e será revisto no V6.
- Os GIFs de vento não foram gerados para a parada. Para vê-los: `gradlew sheets` (vão para `build/revisao/`).

## V3 — Criaturas e combate (2026-11-15)
**Feito:**
- **Combate humano** (`anim/combate.py`):
  - os golpes `golpe_corte`, `golpe_estocada` e `golpe_pesado`, de 6 quadros: a primeira metade é o preparo (o aviso do inimigo) e o impacto cai no meio;
  - `dano` (3 quadros), `cair` (6), `caido` (1) e `levantar` (5).
- **Jogador:**
  - as 3 roupas com as 16 animações;
  - 8 camadas, cada uma numa ficha que roda em paralelo (`aprendiz_c_*.yaml`, `so_camadas`): chapéu, capuz, faca, martelo, cajado, lança curta, machadinha e lamparina (com brilho).
- **Saqueador:** golpe (machadinha), dano, cair e caído; 3 variações de roupa e cor (`saqueador_b`, `saqueador_c`).
- **Lobo** (`criaturas/lobo.py`, `tarefas/lobo.py`):
  - quadrúpede próprio, cinzento, com colar de pelo e dorso escuro;
  - trote em pares diagonais, galope com a coluna que dobra;
  - bote: agacha no aviso e salta no impacto, com a boca aberta;
  - dano, morrer, morto e deitado.
- **Vulto** (`criaturas/vulto.py`):
  - sobre o esqueleto humano, com braços até o joelho e curvatura máxima;
  - massa de terra encaroçada, sem cabeça nem rosto, membros de raiz com veios claros, trapos e fumaça em pontilhado;
  - golpe com o tempo do pesado; ao morrer, afunda e se desfaz.
  - Não confirma nada da camada V2/V3.
- **Cliente** (D-117):
  - golpe pela arma da mão principal;
  - recuo ao levar golpe;
  - corpo que fica no chão; o jogador se levanta depois da derrota;
  - camadas de cabeça e das duas mãos;
  - luz da lamparina na mão;
  - variações do saqueador;
  - efeitos: impacto, gotas com parcimônia, terra do vulto, poeira, aviso do golpe.
- **Ferramentas:**
  - transparência por pontilhado (D-115) e nada de pixel solto em quem anda;
  - despacho genérico de tarefas e `-Prebase` (D-116);
  - aviso de desenho cortado na borda do quadro;
  - `puxar` no console;
  - roteiro `tools/capturas/v3.yaml`.
- **Verificação:**
  - `gradlew build`: 168 testes, validador sem erros (VT-04, VT-05 com os papéis de lobo, vulto, saqueador e jogador, VT-15);
  - capturas v3: 6/6.
- **Dreamina:** 3 referências, 90 créditos.

## Parada do V3 — o que olhar
- `docs/capturas/v3/`:
  - `posto_saqueadores.png`: o bando, cada um com uma roupa;
  - `estrada_lobos.png`: entardecer;
  - `estrutura_vulto.png`: no escuro, com a lamparina;
  - `derrota_acordar.png`;
  - as versões `_longe`.
- `docs/capturas/v3/lobo_contato.png` e `vulto_contato.png`: todas as animações nas 8 direções.
- `docs/capturas/v3/gifs/`: os três golpes do jogador, dano, cair e levantar; o golpe do saqueador; cada animação do lobo e do vulto.
- No jogo: `gradlew run`.
  - F1 → `area estrada`, `dar faca`, `equipar faca`, `encontro saqueadores_posto`, `puxar`;
  - ou `encontro lobos_estrada`, `puxar`;
  - para o vulto: `area estrutura`, `dar lamparina`, `equipar lamparina`, `encontro vulto_camara`, `puxar`.

**A aprovar:**
1. **A aparência do vulto.** É a única criatura sobrenatural do Capítulo I.
2. O lobo.
3. Os golpes por arma.
4. D-115 a D-117.

**Problemas conhecidos do V3:**
- Visto de frente e de costas, o lobo continua estreito (é o ângulo).
- A arma do jogador é pequena a zoom 1. A faca quase não aparece; a lança e o cajado, sim.
- Os golpes de 6 quadros são curtos a 48 px. Se pedir mais força, aumento o arco do braço.
- O roteiro manual de combate do `TESTES_MANUAIS.md` precisa de alguém jogando.

## V2 — Gente (em andamento)
**Feito:**
- **Fichas:** 24 em `tools/blender/personagens/` (23 NPCs + saqueador). Cada uma tem idade, ofício, um traço que identifica a pessoa de longe, jeito de andar (`jeito`), trabalho e `dorme` (só quem dorme à vista).
  - Ficam com `rascunho: true` até o kit cobrir as peças: o `renderArt` só as faz com `-Pso`.
- **Pranchas na Dreamina:** 22, a partir dos retratos (i2i), em `arte-bruta/referencias/v2/` (fora do git). Gasto: 660 créditos.
- **Kit humano V2:**
  - `kit_humano/roupa.py`: saia, corpete, colete, gibão, casaco, capa, capuz, chapéus, bandana, lenços, cachecol, xale/manta, corda e ervas;
  - cabelos: preso, trança, longo, calvo, careca e penteado;
  - barbas: cheia, curta, longa, bigode e por fazer;
  - 15 ferramentas de ofício;
  - corpo feminino, barriga e braços grossos;
  - saias e abas com peso no quadril.
- **Animações** (`anim/vida.py`): sentar, sentado, trabalhar (bancada, martelo, chão), conversar e dormir (deitado de lado, encolhido).
- **Cliente:**
  - a animação de quem está parado sai da atividade da agenda (`assets/config/animacoes.yaml`), com fase própria por NPC;
  - quem está sentado é desenhado no banco mais próximo, e quem dorme, na cama;
  - página do atlas de 8192² (D-107).
- **Ferramentas:**
  - cache de render por objeto (D-105);
  - Blender na GPU, no máximo 3 de cada vez (D-106, `local.properties`);
  - VT-05 completo (animações e quadros por papel) e VT-15 (pixel isolado). Valem quando todos os humanos estiverem na folha nova;
  - roteiro de capturas `tools/capturas/v2.yaml`.
- **Lotes renderizados:**
  - 1: ferreiro, Celi, Anselmo, Bento, Ciro;
  - 2: comerciante, curandeira, estranho, estudioso, Firmino.

- **Lotes 3 a 5 e passada final (2026-11-14):** os 27 humanos com o kit final: 23 NPCs, saqueador, o jogador e as roupas dele (gibão e avental) mais as camadas de chapéu e capuz.
- **Kit (D-109):**
  - remendos no gibão do saqueador;
  - cartola do registrador com copa reta;
  - hastes e cabos sem subdivisão: a lança da Vessa e o cajado do viajante não somem mais na ponta.
- **VT-15 (D-108):**
  - o validador mede o pé de apoio pelos pontos `pe_e`/`pe_d` contra o chão que o cliente anda;
  - a medida achou três defeitos, todos corrigidos:
    - o pé ia junto com o balanço do quadril (`_planta`);
    - a passada no JSON estava sem a escala do corpo;
    - a perna esticava demais no toque do calcanhar (`_alcanca`);
  - todos abaixo de 1 px: o pior era 2,2 e caiu para ~0,8.
- **Camadas do jogador (§6.4):**
  - o corpo muda pela roupa (`assets/config/jogador.yaml` + `Vestimenta`);
  - chapéu e capuz são desenhados por cima, no mesmo quadro.
- **Pixelização em paralelo (D-110):** 3 objetos de cada vez; os 36 em 14 min.
- **Prancha "quem é quem"** (`gradlew sheets` → `build/revisao/quem_e_quem.png`): os 27 lado a lado, com os pés na mesma linha, de frente e de perfil, no tamanho do jogo e a 4×.
- **Verificação:**
  - `gradlew build`: 167 testes, validador sem erros (VT-04, VT-05 e VT-15 passam para humanos);
  - capturas v2: 9/9, visibilidade 8/8.
- **Animação no lugar certo (D-111):** trabalho, assento e cama só perto do objeto ou do terreno que pedem (`lugares` em `animacoes.yaml`); fora disso, parado. 168 testes.

## Parada do V2 — o que olhar
- `docs/capturas/v2/quem_e_quem.png`: todos lado a lado. A faixa de baixo está a 4×.
- `docs/capturas/v2/taverna_noite.png`, `praca_manha_perto.png`, `forja.png`, `campo.png`, `posto.png`, `praca_almoco.png`, `vila_manha_longe.png`.
- `docs/capturas/v2/gifs/`: andar (aprendiz, Avel, ferreiro, Vessa, registrador, Pipo, Tobias), martelo, bancada, chão, sentado, dormir.
- No jogo: `gradlew run`. F1 → `hora 20`, `area taverna`; ou `tp 31 37`, `hora 8` para a praça.

**A aprovar:**
1. A aparência de cada NPC de camada A: Avel, Nália, curandeira, ferreiro, estranho, registrador, agrimensora.
2. As decisões D-108 a D-114.
3. A skin nova do aprendiz: `docs/capturas/v2/gifs/aprendiz_*.gif`.

**Pedidos do diretor depois da 1ª parada (2026-11-15), feitos:**
- **Animação no lugar certo (D-111):** trabalho, assento e cama só perto do objeto ou do terreno; fora disso, parado.
- **Ferramenta só trabalhando (D-113):** ficam sempre na mão só a bengala, o cajado do viajante, a lança da Vessa e a machadinha do saqueador.
- **Pernas com anatomia em todos (D-113):** coxa que afina, joelho, panturrilha, tornozelo fino, calça franzida na bota, dobra do cano, V entre as pernas no parado.
- **O aprendiz:** calça de lã escura, separada da bota de couro.
- **Retratos conferidos (D-114):** nenhum refeito, 0 créditos.
- **Render (D-112):** 5 Blender (3 GPU + 2 CPU). Pixelização com 2 de cada vez (`pixel.threads=2`): com 3, as árvores apertaram a memória e o Claude Code derrubou a tarefa.
- **Verificação:** 168 testes, validador sem erros (VT-04, VT-05, VT-15), vt03 112/112, capturas 9/9.

**Problemas conhecidos do V2:**
- O cache de render das árvores está em dia, mas a pixelização delas leva ~2 GB cada. Com pouca memória livre, rode `pixelize -Pso=<personagens>`.

## Portão V1 — vento a 60 qps e atlas indexado (D-103)
Pedido: árvores com mais fluidez, 96 quadros a 60 qps, e o mesmo no resto que balança; paleta liberada.

Feito:
- **Vento:**
  - carvalho, bétula, macieira, pereira e os tufos de grama passaram a ter 96 quadros a 60 qps (laço de 1,6 s);
  - o vento ganhou um segundo harmônico e um balanço de lado.
- **Atlas indexado:**
  - cada pixel guarda 1 byte (o índice da cor), e a cor sai do shader `paleta.frag`;
  - ocupa ~144 MB de textura. Só as árvores, em RGBA, dariam ~307 MB.
- **Desempenho:** `--bench` na vila dá 1.253 FPS, com 103 chamadas por quadro.
- **Verificação:**
  - 156 testes e validador sem erros;
  - vt03 112/112 e capturas 13/13, com as cores conferidas a olho de dia, de noite e na vista de longe.

O que olhar:
- `docs/capturas/v1/folhas/*_vento.gif` (12 árvores + `tufo_1_vento.gif`);
- no jogo: `gradlew run`, perto de árvores.

## Portão V1 — versão do diretor aplicada (D-102)
O diretor fez a própria corrida do aprendiz (rig orgânico no Blender) e pediu para pô-la no jogo e aplicar ao Avel e às outras animações; depois, seguir os trabalhos.

Feito:
- **Pele contínua** (`kit_humano/pele.py`): camisa, calça, botas, alça e avental deformados por esqueleto, sem "contas" no joelho.
- **Junta `peito`.**
- **Animações:**
  - a corrida dele, em tabela (`anim/correr_diretor.py`);
  - andar e parado no mesmo estilo;
  - sinal da inclinação do tronco corrigido.
- **Avel:** avental preso à coluna.
- **Aprendiz:** túnica mais longa, por causa do VT-03.
- **Verificação:** 156 testes, validador, vt03 112/112 (mínimo 0,62), capturas 13/13.
- A pasta `docs/capturas/minha versao de andar/` foi apagada, como pedido.

O que olhar:
- `docs/capturas/v1/folhas/aprendiz_direcoes.png`, `avel_direcoes.png` e os GIFs.

## Portão V1, 3ª rodada (cont.) — gente melhorada (D-101)
Pedido: melhorar o personagem e as animações com Blender e Pixelorama.

Feito:
- **Corpo:**
  - cabeça maior, com queixo e orelhas, e queixo erguido para a câmera: o rosto agora lê, com olhos, testa e queixo;
  - cabelo com linha do cabelo, em vez de capacete;
  - tronco com cintura, peito e ombros;
  - pernas mais finas e bota separada da calça.
- **Animações:**
  - andar com contrarrotação, troca de peso e braço natural;
  - correr com braço dobrado a 90°;
  - parado com respiração, troca de peso e olhar;
  - passada mais curta.
- **Pixelorama:** aprendiz e Avel viram `.pxo` de 192 quadros (`tools/art/acabamento/personagens/`), com tag por animação e direção e camada `retoque` preservada. A folha final é exportada pelo Pixelorama.
- **Verificação:** 156 testes, validador, vt03 112/112, capturas 13/13.

O que olhar:
- `docs/capturas/v1/folhas/aprendiz_direcoes.png` e `avel_direcoes.png` (linhas: parado, andar, correr; colunas: as 8 direções);
- os GIFs `aprendiz_*.gif` e `avel_*.gif`;
- no jogo, `docs/capturas/v1/oficina_dia_perto.png`.

## Portão V1, 3ª rodada (2026-11-13) — árvores v2 (D-100)
Pedido: árvores com cara de pixel art artesanal (espécies, idades, caráter), Blender para a forma e Pixelorama para o acabamento; o Pixelorama fica liberado para toda a arte.

Feito:
- **Forma no Blender:**
  - galhos por colonização do espaço;
  - tronco sinuoso com colo e raízes;
  - copa aberta com vãos;
  - normal da copa: a copa se ilumina como um volume só.
- **Pintor de folhagem** (`Folhagem.java`):
  - cachos carimbados com pincéis desenhados em pixel;
  - silhueta recortada em folhas e vão escuro sob o tufo da frente;
  - o desenho anda com o vento.
- **Pixelorama no pipeline:**
  - pincéis em `tools/art/pinceis/folhas.pxo`;
  - cada folha de árvore vira um `.pxo` em camadas (`tools/art/acabamento/`), com a camada `retoque` preservada;
  - a folha final é exportada pelo Pixelorama.
  - Guia: `tools/art/LEIA-pixelorama.md`.
- **14 variantes** sorteadas pela posição, com o mapa intacto:
  - carvalho: jovem, adulto, antigo, torto;
  - bétula: jovem, adulta, dupla, alta;
  - macieira e pereira: 2 cada, com frutos;
  - árvore seca: 3, incluindo a da Nália;
  - toco.
- **Paleta:** 92 → 99 cores (verdes do carvalho com sombra fria e luz quente).
- **Atlas:** página de 4096² (uma textura só): 1.091 FPS no zoom 1 e 758 na vista de longe.
- **Verificação:**
  - `gradlew build`: 156 testes (4 novos: `.pxo`, pincéis, folhagem determinística e na paleta, desenho que acompanha o tufo);
  - validador sem erros;
  - vt03 112/112;
  - capturas 13/13;
  - mesma entrada → mesmos bytes, passando pelo Pixelorama.
- **Dreamina:** 0 créditos (usei a referência de carvalho que já existia).

O que olhar:
- no jogo: `docs/capturas/v1/vila_longe_dia.png`, `vila_longe_noite.png`, `vila_dia.png`, `mata_perto.png`, `oficina_*`;
- todas as árvores: `docs/capturas/v1/folhas/arvores_carvalhos.png` e `arvores_demais.png`;
- vento: `docs/capturas/v1/folhas/*_vento.gif`;
- camadas no Pixelorama: `docs/capturas/v1/folhas/arvores_camadas_pixelorama.png`;
- pincéis: `docs/capturas/v1/folhas/pinceis_carvalho.png`.

## Portão V1, 2ª rodada (2026-11-12)
Resposta do diretor à 1ª rodada: 48 px ok (perguntou por que não mais — resposta em D-086); sombreamento e contorno ok; zoom ok, mas afasta pouco; **árvores reprovadas** ("forçadas, sem cara de pixel arte, como se renderizassem toda folha"; parecia mais pesado); telhado da oficina aprovado; liberou o MPFB2; tirar as árvores do meio da praça; o resto, eu decido.

Feito:
- **Árvores refeitas** (D-098): copa de 9 massas com borda recortada em cachos, folha lisa (sem textura nem ruído), luz em faixas; tronco num tubo só, aceso mesmo sob a copa; vento da copa inteira, 1–2 px. VT-16 das árvores: refeitas do zero, mesmos bytes.
- **Desempenho** (D-099): o peso era real — 2.190 chamadas de desenho por quadro (cada sprite uma textura). Atlas dos sprites no carregamento: **51 chamadas, 1.106 FPS** no zoom 1 (eram 223); vista de longe 735 FPS (eram 90). `--bench` agora mostra as chamadas por quadro.
- **Vista de longe** (D-098): zoom 0 (roda para trás depois do 1), o dobro da área; reduz com média, não pisca.
- **Praça:** as duas árvores do meio saíram (clareira no gerador do mapa; nenhuma outra mudou de lugar).
- **Spike do MPFB2** (D-091): instalado em `build/blender-ext`; o corpo realista perde o rosto a 48 px e o rig deforma o braço já parado. Fica o kit próprio. Comparação em `docs/capturas/v1/spike_mpfb.png`.
- Decisões aprovadas no portão: D-086 (densidade), D-093 (sombra), D-094 (chão), D-097 → D-098 (zoom).

O que olhar agora: `docs/capturas/v1/mata_perto.png`, `oficina_*`, `vila_*`, `vila_longe_dia/noite.png`, `praca_poco.png`, e os GIFs `docs/capturas/v1/folhas/carvalho_*`, `betula_*`.

## Portão visual (VT-13), 1ª rodada — o que olhar
- `docs/capturas/v1/`: `antes_depois_*.png` (V0 × V1 na mesma cena), `vila_dia/entardecer/noite`, `oficina_*` (zoom 1 e 2, dia, entardecer, noite), `praca_perto` (zoom 3), `contato.png`.
- Folhas e GIFs: `docs/capturas/v1/folhas/` (`aprendiz_*.gif`, `avel_*.gif`, folhas de contato).
- **Perguntas ao diretor:**
  1. A densidade dobrada (gente com ~48 px) é o nível de detalhe certo?
  2. O jeito de sombrear e contornar (rampas, contorno seletivo) é o ETRAVA?
  3. Zoom inteiro ou com passos intermediários (D-097)?
  4. As duas árvores e o telhado resolvem o que incomodava?
- Decisões que pedem aprovação: **D-086** (densidade), **D-091** (corpo: kit próprio; o spike do MPFB2 ficou pendente — ver abaixo), **D-094** (chão por máscara), **D-093** (sombra projetada à direita, dentro do sprite).

## Como ver o V1 (IntelliJ: Gradle → ETRAVA → Tasks)
| Comando | Faz |
|---|---|
| `gradlew run` | o jogo; a fatia está no canto da oficina (F1 → `tp 25 29`, `hora 21` para a noite); roda do mouse para trás até a vista de longe (`zoom 0`) |
| `gradlew captures -Proteiro=v1` | refaz as capturas do portão (em `game-client/build/capturas/v1`) |
| `gradlew sheets` | folhas de contato e GIFs em `build/revisao` |
| `gradlew renderArt` | refaz a arte que mudou (precisa do Blender 5.3; `-Pso=avel` limita, `-Pforce` refaz tudo) |
| `gradlew blenderTeste` | o teste do cubo |

## Problemas conhecidos (Fase V)
- VT-16 nos personagens: com a pele contínua, raramente um pixel muda de tom entre renders (D-102); investigar no V2.
- Árvores: o carvalho torto e algumas massas ainda lembram "almofadas" (topo aceso, base escura); o retoque à mão pode resolver caso a caso pelo `.pxo`. Precisa do Pixelorama para exportar as folhas (sem ele, compõe em Java e avisa).
- O spike do MPFB2 roda só com a extensão em `build/blender-ext` (instalar: `BLENDER_USER_RESOURCES=build/blender-ext blender -b --online-mode -c extension install mpfb --enable`).
- Folhas de personagem e o chão ainda não estão no atlas (cada um é uma textura); hoje custam pouco, revisar no V2 quando houver 25 pessoas.
- Arte nova e antiga lado a lado: a nova tem mais detalhe e sombra projetada; as casas antigas continuam com o telhado de face única até o V5.
- Avel só aparece de dia dentro da oficina (interior ainda antigo); no portão, vê-se nas folhas e nos GIFs.
- A interface não acompanha a resolução (VT-09, V7); barras de rolagem lisas (V7).

## Próximo passo
Fase E (`docs/expansao/`). O plano está escrito até a arquitetura e a narrativa; **faltam os cartões** da Fase P e da 0.2 e os agentes (lista em `docs/expansao/QUADRO.md`). Ordem: o diretor responde `DECISOES-DO-DIRETOR.md` §1 e §2 → o orquestrador escreve os cartões da Fase P → executa P0 a P3 → para. **Nenhum código da Fase E começa sem o diretor mandar.**

---

## Feito no V0 (resumo)
Zoom que travava (D-088), modo de depuração (D-089), rolagem em todas as listas, personagens visíveis (D-090), `gradlew captures`. Capturas em `docs/capturas/v0/`.

# Fechamento do M8 (histórico)

- **Marco em fechamento:** M8 — Polimento e release do MVP.
- **Status:** **PARADO no fim do M8.** Tudo o que dá para fazer sem uma pessoa jogando está feito e testado; o que falta para a "definição de pronto" do PRD 16 depende do diretor (lista em "O que só você pode fechar").
- Marcos concluídos: M0 a M7. M8: trabalho de máquina concluído; aprovação humana pendente.

## Feito no M8

**Aparência e leitura**
- **Fonte própria** (D-077): Alegreya (OFL), gerada no tamanho exato — o texto "Grande" e "Maior" não borra mais. Mudar o tamanho nas opções vale na hora.
- **Ícones dos 43 itens** (por código, na paleta), na mochila, no comércio e nos contêineres.
- **Golpes animados** (D-078): gente ergue o braço e bate; o inimigo ergue enquanto anuncia o golpe (dá para ler e esquivar). O lobo tem bote, cabeça, orelhas e olhos, e não vaza mais para o quadro vizinho.
- **Borda do mapa** (D-079): o chão continua além do mapa, escurece e vira mato. Acabou o vazio preto perto do Posto e nos cantos da vila.
- **HUD:** as teclas de luta só aparecem com inimigo por perto; as barras somem na conversa e no comércio e acompanham o tamanho do texto; balões não se sobrepõem; num bando, só o primeiro fala.
- Posto: árvores afastadas das bancas.

**Jogo**
- **Ritmo** (D-081): prazos dos arcos redistribuídos. Sem o jogador, o último acontecimento caía no dia 18–22 e sobravam dez dias vazios; agora cai entre os dias 24 e 29, e os desfechos que se amontoavam nos dias 9–12 ficam espalhados.
- **Defeito corrigido:** no ritmo Contemplativo o capítulo acabava no dia 30 com metade das histórias em aberto. Agora dura 60 dias.
- **Tempo jogado** nos saves (cabeçalho do save; aparece na lista).
- Inimigos não ficam mais um dentro do outro.

**Som**
- Áudio em **OGG Vorbis** (D-080): 37 MB → 5 MB. O ZIP do jogo tem 51 MB.

**Ferramentas de verificação** (D-082)
- `--bench=S` (mede FPS), `--bot=S` (jogador automático), `--hidden`, `--vel=N`; `ETRAVA_USERDIR` isola saves e opções nos testes.
- `gradlew at16`: AT-16 automático.
- `ChaosTest`: comandos ao acaso no núcleo, 31 dias, 6 sementes, com save e load no meio.
- Os testes agora rodam de novo quando um dado de `content/` muda (antes o Gradle os dava por atualizados).

**Documentos:** `WRITING.md` (guia de escrita), `docs/TESTES_MANUAIS.md` (roteiro dos AT manuais e da sessão de 3 h), D-077 a D-083, `STYLE.md` atualizado, capturas em `docs/capturas/m8/`.

## Definição de pronto (PRD 16) — onde cada critério está

| Critério | Situação |
|---|---|
| AT-01 a AT-09 | **passam** (automáticos, `gradlew build`) |
| AT-10, AT-11, AT-12 | os mecanismos têm teste automático (desfechos do A1 e voluntários em `ArcsTest`; canais das escolhas no validador); **falta alguém jogar** o roteiro |
| AT-13, AT-14 | **passam** no automático (`CombatTest`); roteiro manual escrito |
| AT-15 portão visual | capturas prontas em `docs/capturas/m8/`; **falta a sua aprovação** |
| AT-16 | **passa** (`gradlew at16`, duas sementes: 10 assets a menos, jogo roda, log avisa) |
| AT-17 | medido só nesta máquina (RX 6650 XT, 1280×720): **503 FPS** de média, 286 no 1 % pior, festa à noite com 15 NPCs, luz e pós ligados. **Sem medida no hardware de referência (GTX 1050) nem no mínimo (Iris Xe)** |
| AT-18 | o `Etrava.exe` roda com o `PATH` sem Java e sem `JAVA_HOME`. **Falta uma máquina de fato limpa** |
| AT-19, AT-20, AT-21 | **passam** (`ContentM7Test`) |
| Zero erros no validador | **ok** |
| Sessão de 3 h sem queda | jogador automático: ver "Teste de resistência" abaixo. **A sessão humana de 3 h falta** |
| RNF de tempo | início até o jogo ≈ 1,7 s; salvar 3–19 ms; carregar 4–9 ms; 30 dias headless ≈ 2 s (com a partida do Gradle) — todos com folga |

`gradlew build`: **129 testes passando**, cobertura do núcleo 92 %, validador sem erros.

## Teste de resistência
Dois jogadores automáticos no executável de release, janela oculta, som mudo, pasta de usuário isolada:
- **3 horas em tempo real** (`--bot=10800 --seed=101`): iniciado às 08:27 de 12/11. *Resultado: preencher ao terminar.*
- **40 minutos a 8×** (`--bot=2400 --vel=8 --seed=202`): iniciado às 08:27. *Resultado: preencher ao terminar.*

Antes desses: três rodadas curtas (40 a 150 s) e as duas do AT-16, todas sem erro.

## Como rodar e testar
| Comando | Faz |
|---|---|
| `gradlew run` | abre o jogo no menu principal |
| `gradlew build` | compila, testa, confere cobertura e valida conteúdo e assets |
| `gradlew distWin` | gera `game-client/build/package/Etrava-0.1.0-win.zip` (51 MB, Java embutido) |
| `gradlew at16` | AT-16 automático |
| `gradlew simulate --args="--dias 30 --semente 42"` | 30 dias sem o jogador: crônica e epílogo |
| `gradlew generateRegion` / `generateAudio` | regeneram mapas e o som sintetizado de reserva (`generateArt` saiu no V8; o som gravado vem de `python tools/scripts/audio_livre.py --baixar`) |

No IntelliJ: janela Gradle → `ETRAVA > Tasks > application > run` (ou `verification > at16`, `distribution > distWin`).

Para ver o M8 em dez minutos:
1. `gradlew run`. Repare no nome do jogo e nos menus com a fonte nova. Opções → Tamanho do texto → Maior: as telas mudam na hora e continuam nítidas.
2. Novo jogo. **I** abre a mochila: ícones. Fale com Avel: as barras de vida saem da frente do retrato.
3. Saia para a vila e ande até um canto do mapa: o chão segue e some no mato.
4. F1 → `area estrada`, `tp 57 24`, `encontro saqueadores_posto`: eles se espalham em volta, um fala, erguem o braço antes de bater; clique para bater de volta. `saude 500` se quiser durar.
5. Esc → Salvar → Jogo 1; depois Esc → Carregar: o slot mostra o tempo de jogo (depois do primeiro minuto).
6. O roteiro completo dos testes manuais está em `docs/TESTES_MANUAIS.md`.

## O que só você pode fechar
1. **Ouvir o som** (D-071). É sintetizado e eu não escuto: conferi níveis e emendas por número. Serve de base, ou trocamos por trilha de verdade?
2. **AT-15:** aprovar (ou não) as capturas de `docs/capturas/m8/`.
3. **Sessão de 3 horas** jogando o `Etrava.exe` (checklist no fim de `docs/TESTES_MANUAIS.md`).
4. **AT-18** numa máquina sem Java, e **AT-17** numa GTX 1050 e numa Iris Xe, se houver como.
5. **Termos de uso comercial da Dreamina** para os 18 retratos e as 4 ilustrações, antes de qualquer distribuição pública.

## Decisões que pedem aprovação
- Do M7, ainda abertas: **D-069** (quem é Oren), **D-073** (como A2 termina e o que Avel confessa), **D-074** (A3 sem desfecho trágico), **D-067** (elenco e nomes), texto de todas as conversas, ilustrações do menu e do mapa.
- Do M8: **D-077** (Alegreya como fonte do jogo — impacto visual), **D-079** (mato além da borda), **D-081** (ritmo novo: veja se os dias 13–17 não ficaram parados para quem não investiga).

## Problemas conhecidos / pendências
- Som nunca ouvido por quem o gerou (acima).
- Sem medida de desempenho no hardware de referência e no mínimo.
- Personagens sem arma na mão; o golpe é o mesmo para faca, cajado e punho.
- De frente e de costas o lobo melhorou, mas continua estreito (é o ângulo; pede sprite desenhado à mão).
- Interiores: a borda da frente do cômodo fica aberta (corte) e o piso se esfuma um pouco além dela.
- O mapa ilustrado é de IA; as marcas das áreas são aproximadas.
- O epílogo usa dois painéis (o terceiro, `epilogo_estrada`, nunca veio da Dreamina).
- Furto só pesa para quem vê; NPCs não têm vida nem revidam (D-065).
- `gradlew generateAudio` depende de Python + `soundfile` para a etapa OGG (D-080).

## Próximo passo
O MVP (M0–M8) está entregue do lado da máquina. Depois da sua rodada (itens de "O que só você pode fechar"), o caminho é: corrigir o que a sessão de 3 h apontar → marcar a versão 0.1.0 → só então abrir os itens [PÓS] do PRD 14. **Nada de [PÓS] começa sem o diretor mandar.**

Para quem retomar (qualquer modelo): leia este arquivo, depois `CLAUDE.md`, a seção do PRD em questão e a `docs/SPEC.md`. Vocabulário de condições e efeitos: `CONTENT.md`. Tom do texto: `WRITING.md`.
