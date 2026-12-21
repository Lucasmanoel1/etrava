# Espinhas da 0.4 — práticas e D1 (S0-03)

Camada: tudo V1 verificado ou V2 só indício (DD-43). Ninguém no jogo diz "transferência de custo" como sistema; dizem "passa pra outro", "sobra pra alguém".

## 1. Práticas

| ID | Nome | Com quem | Precisa | Faz | Custo (bearer) | Camada |
|---|---|---|---|---|---|---|
| `fechar_corte` | Fechar um corte | Belmiro (paga) ou Odila (troca por ovos/ajuda) | `sal_medicinal` ×1, Ofício ≥ 10 (não há habilidade "cura", D-199) | cura 40 em quem pede | sono 3 noites — `caster`; com nó: cai em quem estiver perto | V1 |
| `fazer_brotar` | Fazer brotar | Nalia, só se A1 terminou bem | semente + água, 1 h | planta cresce em 1 dia | calor 2 — `target` (a terra), volta como seca na horta ao lado | V1 |
| `achar_perdido` | Achar o que se perdeu | andarilho de Orra (aparece dias 20–40 na estrada) | 1 noite parado | revela onde está um objeto ou pessoa perdida do mundo (fato `witnessed`) | lembrança 1 — `caster`, **o jogo escolhe qual** (some uma fala de um NPC querido do diário) | V1 |
| `nao_queimar` | Não se queimar | só com o objeto do vendedor (nó de cobre) | `no_de_cobre` | imune a fogo/calor 1 h | calor 3 — sempre `redirected`: quem está perto | V1 (gancho 09) |
| `ouvir_embaixo` | Ouvir embaixo | na estrutura enterrada, sozinho | A3 aberto | ouve algo; não se entende | **nenhum custo visível** | V2 só indício; fica fora da aba (corte 1) |

Regras: nenhuma pesa em luta (ST-09). Cada uma gasta tempo (`time`: 1–8 h). O aviso de custo mostra **quanto** e **onde cai**, mas não **quem**, se redirecionado.

## 2. Aflições

| ID | Vem de | Estágios | Recupera |
|---|---|---|---|
| `insonia` | sono | 2 `cansado` (fala curta, mau humor) · 5 `exausto` (trabalho 0,5) · 9 `delirante` (acamado) | 1/dia |
| `febre` | calor | 2 `quente` · 5 `febril` (acamado) | 1/dia |
| `esquecimento` | lembrança | 1 `falha` (esquece um nome na fala) · 3 `vazio` (não reconhece o jogador por um dia) | não recupera sozinho |
| `fraqueza` | vigor | 2 · 5 (preço errado, vende errado) | 1/dia |
| `envelhecer` | anos | só em falas; **não entra na 0.4 como mecânica** (reservado) | — |

## 3. D1 — O nó de cobre (arco central, jogável, desfecho sem jogador)

**Pano:** um objeto de cobre torcido circula, o mesmo tipo que Berta comprou. Quem o segura "passa o peso" a quem está perto, sem saber a quem. Estágios: `rumor` → `em_uso` → `sintomas` → `suspeita` → desfecho.

| Estágio | Dias-alvo | O que acontece |
|---|---|---|
| `rumor` | 10–18 | o vendedor (ambulante) aparece na estrada de Pedra-Mansa; fala do que ele vende, nada diz do custo |
| `em_uso` | 18–26 | comprador (Aldea? — a definir no S4: alguém com dívida de saúde) usa; dorme bem pela primeira vez em anos |
| `sintomas` | +3 dias | dois vizinhos do comprador (nomeados) começam `insonia`; Belmiro nota |
| `suspeita` | +6 dias | versões por facção: castigo (velhas), doença (Belmiro), feitiço (Avel). Jogador que viu o uso sabe a verdade (`verified`) |
| desfecho padrão sem o jogador | dia ≤ 45 | **(a)** vizinhos recuperam quando o vendedor parte e o comprador devolve o nó — leve; **(b)** a vila expulsa o comprador — ambíguo; **(c)** o comprador carrega o custo de volta e adoece — triste. Sorteio com pesos, no máximo metade trágico (ST-08) |
| com o jogador | — | pode comprar o nó e usar; o custo cai em alguém **que ele conhece pelo nome** (a ordem de proximidade põe amigos antes de estranhos); pode devolver, vender, quebrar ou entregar a Belmiro |

Duas fontes para cada fato de ramificação (regra do projeto): o `verified` de "o custo foi para outro" vem do uso do jogador **ou** de Belmiro (ao juntar sintomas e o nó).

## 4. Histórias menores
- **Gancho 29** — Belmiro fecha um corte com a prática; o paciente sara e passa a dormir de dia. *Leve.*
- **Gancho 18 / última safra** — terra infértil que dá numa comunidade agrícola no caminho de Fornal; quem descobre, quem compra. *Ambíguo.* (Corte 2: pode fundir com 29.)
- **A viúva** — quer a voz do marido; `achar_perdido` a acha. *Triste, sem culpado.*

## 5. A1 reescrito
Nalia carrega `insonia` pelo que fez à árvore; os voluntários dividem a quantidade. Mesmos desfechos (ST-05).
