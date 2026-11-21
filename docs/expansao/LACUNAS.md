# LACUNAS — o que a visão pede e o que o plano ainda não tinha

Escrito em 2026-11-20, a pedido do diretor, relendo inteiros o Ponto Seguro v0.2 (PS), a bíblia narrativa "Os Nomes que Faltam" v0.1 (lore) e o PRD v0.1, contra o jogo do dia (0.1.0 + Fase V) e o plano da Fase E.

Cada linha diz de onde vem o pedido, como está hoje e para onde vai. "Para onde vai" aponta um documento desta pasta.

---

## 1. Desvios conscientes da visão

O que o projeto decidiu fazer diferente da visão original. Não é para refazer, é para não esquecer por que foi assim.

| # | A visão | Fonte | Hoje | Destino |
|---|---|---|---|---|
| X1 | 3D "relativamente realista", proporções tipo Kenshi | PS §4, §38 | 2D isométrico em pixel art, arte saída do Blender (D-018, D-084; Fase V aprovada) | fica. A beleza (PS §33, prioridade 1) foi atendida por outro caminho |
| X2 | Primeira pessoa, terceira pessoa e câmera livre | PS §5, PRD RF-026 | impossível em 2D | **sai de vez** (DD-60). No lugar, "olhar de perto": zoom (existe), inspeção com ilustração de cena (existe nos documentos, cresce por versão) e vista de longe (existe) |
| X3 | ~30 civilizações | PS §6.1 | 6 potências na lore; 2 com área até a 0.3 | as 6 jogáveis até a 1.0; ~12 sociedades menores **só como dado** (viajante, objeto, moeda, rumor, um lugar pequeno e isolado) até a 1.0 (DD-65); o resto, depois |
| X4 | Espécies não humanas | PS §12 | nenhuma | decidir na 0.9, com Nácre (DD-53) |
| X5 | "Bilhões de finais" | PS §25.1 | epílogo combinatório do Cap. I (cerca de 60 fragmentos em 20+ espaços) | 1.0: estado-base entre os 7 finais da lore × fragmentos por pessoa, lugar e potência (`v0.6-a-v1.0.md`) |
| X6 | Rotação da câmera em 90° | PRD RF-022 [MVP-O] | não se aplica ao 2D (a arte tem 8 direções, mas o cenário é desenhado de um lado só) | fechado |

## 2. Dívida do MVP

### 2.1 Pendências humanas do M8 (bloqueiam distribuir, não trabalhar)
| Item | Fonte | Destino |
|---|---|---|
| Sessão de 3 h jogada por uma pessoa | PRD §16 (definição de pronto) | trilha L, L2 |
| AT-18: `Etrava.exe` numa máquina sem Java | PRD AT-18 | trilha L, L3 |
| AT-17: GTX 1050 e Iris Xe | PRD AT-17, RNF-020 | trilha L, L3 |
| Termos comerciais da Dreamina (18 retratos, 4 ilustrações + o que vier) | RNF-050 | trilha L, L1 |
| Tela de créditos (CC BY) | RNF-050 | P0-02, P0-03 (aprovado) |

### 2.2 Requisitos do PRD nunca feitos
| RF | O quê | Prioridade no PRD | Destino |
|---|---|---|---|
| RF-045 | clima (limpo, nublado, chuva) | MVP-O | trilha T1, 0.3 |
| RF-109 | diálogo em grupo e cena encenada | PÓS | trilha T2, 0.3 |
| RF-205 | durabilidade, reparo, criação | PÓS | trilha T4, 0.3 |
| RF-185 | traços de origem, mestres, especializações | PÓS | mestres na 0.4 (as práticas se aprendem com alguém); traços de origem na 0.3 (o pacote de origem) |
| RF-243 | item sobrenatural com custo jogado em terceiros | MVP-O | 0.4, arco D1 "o nó de cobre" (`NARRATIVA.md` §4) |
| RF-300 | acompanhante temporário | MVP-O | coberto e superado pela companheira da 0.2 |
| RF-342 | sucessão | PÓS | 0.5 |
| RF-343 | ironman | PÓS | 1.0 |
| RF-386 | teclas remapeáveis, gamepad | PÓS | trilha T6, 0.5 |
| RF-427 | recarregar dados sem reiniciar | MVP-O | trilha T7 (ferramentas), 0.2 — os agentes de conteúdo ganham mais com isso que o jogador |
| RF-063 | política regional simulada | PÓS | 0.5 |
| RF-090, RF-146 | ambição de NPC gerando evento | PÓS | 0.5 (gerador de eventos, `ARQUITETURA.md` §10.2) |
| RF-265 | caravanas, rotas, moedas, propriedade, produto proibido | PÓS | caravanas 0.2; moedas 0.3; propriedade T3; produto proibido 0.8 |
| RF-321 | calendário com nome de mês e estação | PÓS | trilha T1, 0.3; o ano inteiro em `CRONOLOGIA.md` |

## 3. O que a visão pede e não tinha versão

| # | Pedido | Fonte | Destino |
|---|---|---|---|
| G1 | Linha do tempo do mundo que corre sem o jogador por toda a campanha | PS §26, lore §6 e §9 | `CRONOLOGIA.md` |
| G2 | Lugar para cada um dos 30 ganchos e das 6 histórias menores da lore | PS §20, lore §10 | `GANCHOS.md` |
| G3 | Tensão em conversa banal, mais de duas pessoas, silêncio que pesa (o jantar das Assembleias) | PS §23, lore §11 cena 2 | trilha T2 |
| G4 | Clima, estações, calendário por cultura | PS §34, RF-045, RF-321 | trilha T1 |
| G5 | Casa, propriedade, viver anos num lugar ("administrando uma propriedade" é final legítimo) | PS §16.1, §34; lore final VII | trilha T3 |
| G6 | Ofício como progressão de vida comum | PS §29 | trilha T4 |
| G7 | Desligar os eventos temporizados para quem só quer explorar | PS §26.1 | trilha T5, 0.2 |
| G8 | Exceções misteriosas: o fenômeno que contraria a própria regra | PS §13.1 | uma por versão a partir da 0.4 (`GANCHOS.md` §3) |
| G9 | Necromancia e os direitos de quem volta | PS §14; lore Cap. III | 0.6 |
| G10 | Religião que não é só opressão; instituição que acolhe | PS §15 | 0.6 (Orra: casa de acolhimento, a Prelada Edda) |
| G11 | Lugar bonito que esconde atrocidade; lugar horrível que é pacífico | PS §4.1 | Selvar (0.7) e Nácre (0.9), lado a lado no roteiro |
| G12 | Sociedades que não sabem umas das outras | PS §6.2 | sociedades menores como dado (DD-65); a notícia entre regiões com atraso (0.3) |
| G13 | A morte do protagonista não é o fim do mundo | PS §30 | sucessão 0.5; ironman 1.0 |
| G14 | O jogador começa com pouco e entende aos poucos o sobrenatural | PS §13.2 | camadas por capítulo (`NARRATIVA.md` §1), estendidas até o Cap. V em `CRONOLOGIA.md` |
| G15 | Gente de fora jogando antes de cada versão fechar | (nenhum documento pede; o projeto precisa) | trilha L, L2 |
| G16 | Lançamento público, idioma, página | PRD §3, DP-05 | trilha L; DD-61 |
| G17 | Nomes definitivos (subtítulo "Os Nomes que Faltam", nome do mundo) | DP-05, PS §34 | antes do lançamento público (L4) |

## 4. O que a lore deixa em aberto de propósito

Não se decide nada disto antes da hora. Ficam listados para que nenhuma versão feche uma porta por acidente.

| Lacuna | Fonte | Quando decidir |
|---|---|---|
| A origem do fenômeno natural ao qual a Sutura foi ligada | lore §14.1 | nunca necessariamente; no máximo indício no Cap. V |
| A natureza e as divisões internas da Testemunha | lore §14.2 | 0.9 (para escrever a 1.0) |
| A escala da grande reviravolta | lore §14.3 | 0.9 |
| O que é o vulto da estrutura enterrada | PRD Q-07; `NARRATIVA.md` §2.8 | 0.4 só como indício; 0.9 |
| O que há sob o forno sete de Brasa-Velha | `NARRATIVA.md` §2.8 | 0.4 ou depois |
| Para onde foram a terceira e a quarta crianças de Mir | `NARRATIVA.md` §2.3 (B2) | 0.5–0.8: candidatas a protagonistas de sucessão (DD-50) e a gente das outras origens |
| Iria viva, morta ou guardada na Sutura | lore §9 | 0.8 |
| Idiomas e escrita das culturas | PRD Q-03 | inscrição decorativa por cultura no portão visual de cada uma |
