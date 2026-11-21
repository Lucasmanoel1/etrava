# ARQUITETURA — os sistemas da expansão

Continuação de `docs/SPEC.md` (MVP) e `docs/visual/SPEC-visual.md` (arte). As três regras da SPEC valem inteiras: a simulação não sabe que existe tela; definição não é estado; um vocabulário único de condições e efeitos.

Cada seção diz: **o problema**, **o dado**, **o código**, **o save**, **o validador**, **o teste**. Os cartões citam a seção pelo número.

> **Antes de implementar uma seção, o cartão `R0-02` (ou o equivalente da versão) confere esta arquitetura contra o código do dia.** O que aqui estiver em desacordo com o código é corrigido aqui primeiro, com registro em `DECISIONS.md`.

Estado do código em 2026-11-16: `core-sim` 7.300 linhas (pacotes `api`, `combat`, `content`, `economy`, `nav`, `rng`, `rules`, `save`, `story`, `time`, `validation`, `world`); `game-client` 11.400 linhas; save no esquema 6.

**Atualização de 2026-11-21 (fim da Fase P):** save no esquema 7 (`rngStreams`, fluxos de sorteio em `rng/Fluxos`); `Simulation` partida em `api.AcoesDoJogador`, `api.MotorDaSimulacao`, `world.TrocaDeArea`, `time.Avanco`, `npc.Agendas`, `knowledge.Rumores`; cliente partido em `client.app` (`Contexto`, `ComandosDeConsole`, `Sessao`, `Entrada`, `Atores`, `Apresentador`, `Automatico`, `Som`); listas de conteúdo em arquivo ou pasta; `gradlew verificar`, `roteiro`, `relatorio`, `desfechos`.

---

## 1. Fundação (Fase P)

### 1.1 Partir `EtravaGame` (cliente)
**Problema:** 2.245 linhas num arquivo; qualquer cartão de cliente conflita com outro.

**Destino** (`etrava.client.app`), sem mudar comportamento:

| Classe | Recebe |
|---|---|
| `EtravaGame` | só o ciclo de vida do libGDX: `create`, `render`, `resize`, `dispose`, e a ordem das chamadas |
| `Sessao` | a `Simulation` atual, novo jogo, carregar, salvar, salvamento automático, o acumulador de ticks |
| `Apresentador` | o `switch` de `SimEvent` → avisos, balões, números de dano, partículas, sons |
| `Entrada` | mouse e teclado de jogo (clique para andar, alvos, atalhos), cursores |
| `Atores` | `buildDraws`, interpolação, vestimenta, corpos no chão |
| `Som` | `updateAudio`, passos, música por contexto |
| `ComandosDeConsole` | os `case` do console de depuração, um método por comando |
| `Automatico` | `--bot`, `--bench`, `--paineis` (o jogador automático e a medição) |

Regra de dependência: todas recebem um `Contexto` de jogo (sim, cena, assets, áudio, ui, opções) pelo construtor; nenhuma conhece a outra, fora `EtravaGame`.

**Teste:** `gradlew at16`, `vt01`, `vt03`, e o roteiro de capturas `v8` com as mesmas cenas. Estado: 5 sementes × `--bot=120 --vel=4` dão o **mesmo `stateHash` final** antes e depois (o jogador automático é determinístico pela semente).

### 1.2 Partir `Simulation` (núcleo)
`Simulation` continua sendo a fachada pública, com a mesma API. Sai de dentro dela:

| Classe (pacote) | Recebe |
|---|---|
| `api.AcoesDoJogador` | o tratamento de cada `Command` |
| `world.TrocaDeArea` | entrar e sair de área, saídas abertas, salvamento automático pedido |
| `time.Avanco` | `fastForward`, fronteiras de 10 min e de hora, interrupções |
| `npc.Agendas` | escolha do bloco de agenda, posição abstrata fora da área (cria o pacote `npc` que a SPEC previa) |
| `knowledge.Rumores`, `knowledge.Caderno` | troca de rumores por hora; conhecimento do jogador (cria o pacote `knowledge`) |

**Teste:** todos os 129 testes do núcleo sem mudar uma linha de teste; hash idêntico nas crônicas de referência (1.4).

### 1.3 Fluxos de sorteio separados
**Problema:** há um único `SplitMix64` em `World.rng`. Qualquer arco novo consome sorteios e muda o resultado de todos os outros para a mesma semente. Com isso não existe teste de regressão de história, e uma versão nova embaralha as partidas salvas.

**Solução:** um gerador por **fluxo**, derivado da semente e do nome.

```java
// rng/Fluxos.java
public final class Fluxos {
    public SplitMix64 de(String nome);   // cria na primeira vez: semente = mix(sementeDoMundo, hash64(nome))
}
```

| Fluxo | Quem usa |
|---|---|
| `arco:<id>` | prazos, `jitterHours` e sorteio de desfecho daquele arco |
| `rumores` | troca de rumores por hora |
| `agenda:<npc>` | blocos de agenda com `chance` |
| `economia` | reposição, variação de estoque |
| `encontros:<area>` | sorteio de encontros |
| `combate` | acerto, dano (só existe com o jogador presente) |
| `ambiente` | conversas ambientes |
| `caravana:<id>`, `viagem` | (0.2) |
| `dialogo` | condição `chance` em fala |

`hash64` é FNV-1a de 64 bits sobre o nome em UTF-8: estável entre versões do Java.

**Save:** `rngStreams: {nome: estado}` no lugar de `rngState`. Migração 6 → 7: o estado antigo vira o fluxo `legado`, usado por tudo o que não tiver fluxo próprio no save migrado, e cada fluxo novo nasce da semente. Uma partida migrada continua, mas não repete a crônica que teria na 0.1.x; novas partidas são estáveis daqui em diante. Registrar.

**Teste:** acrescentar um arco de teste que sorteia 100 vezes não muda o desfecho de `a1_nalia` em nenhuma de 20 sementes.

### 1.4 Crônicas de referência
`core-sim/src/test/resources/referencia/<política>_<semente>.txt`: para as sementes 1 a 5 e as políticas `parado` e `trabalhador`, o desfecho de cada arco, o dia de cada mudança de estágio e o `stateHash` do dia 30.

- `gradlew :core-sim:test` compara.
- `gradlew atualizarReferencia` regrava, e o diff do arquivo vai no commit: **mudança de história passa a ser visível na revisão.**
- Arco novo não mexe nas linhas dos antigos (por causa de 1.3). Se mexer, é defeito.

### 1.5 `gradlew verificar` e fumaça do cliente
`verificar` = `build` (testes, cobertura, validador) → `:game-client:fumaca` → `vt01` → `vt03` → `at16`.

`fumaca`: o jogo com janela oculta, `--bot=90 --vel=6`, em três sementes, passando por todas as áreas (comando de console `visitar tudo`); falha com qualquer `ERROR` no log ou sem a linha `BOT terminou`.

### 1.6 Conteúdo em pastas
Listas únicas viram pasta **ou** arquivo, à escolha: `content/facts.yaml` **e** `content/facts/*.yaml` são somados (idem `items`, `props`, `jobs`, `containers`, `encounters`, `enemies`, `merchants`, `deeds`). ID repetido é erro do validador, com os dois arquivos apontados. Um arco passa a poder ter os seus fatos em `content/facts/b1_rota.yaml`: cartões de conteúdo deixam de disputar o mesmo arquivo.

### 1.7 Ferramentas de leitura
| Comando | Saída |
|---|---|
| `gradlew roteiro [-Pnpc=avel]` | `build/roteiro/<npc>.md`: a fala inteira em texto corrido, com condição e efeito em nota, do jeito que o diretor lê |
| `gradlew relatorio` | `build/relatorio/conteudo.md`: contagens (contra as metas da versão), cada fato com as suas fontes, cada arco como grafo Mermaid, cobertura de agenda por NPC, nomes fora do glossário |
| `gradlew desfechos -Pdias=30 -Psementes=50` | matriz arco × desfecho × frequência, e o dia médio de cada desfecho |

---

## 2. Mundo em regiões, lugares e rotas (0.2)

> **Conferido contra o código em 2026-11-21: onde divergir, vale `v0.2/PLANO.md` §2.2 (e §2.1 para o save).**

### 2.1 O dado
A SPEC previa `content/world/`; ele não existe. Nasce agora.

```yaml
# content/world/regions.yaml
- id: ferrugem_interior
  name: Interior das Terras de Ferrugem
  civilization: terras_ferrugem
  art: ferrugem              # conjunto de arte (seção 11)
  map: ilustracao.mapa_ferrugem

# content/world/locations.yaml
- id: pedra_mansa
  name: Pedra-Mansa
  region: ferrugem_interior
  mapPos: [0.23, 0.43]
  comarca: pedra_mansa       # grupo de lugares vizinhos (o Posto é da mesma comarca)
  known: start               # start | lista de fatos: saber qualquer um revela o lugar
- id: posto_encruzilhada
  region: ferrugem_interior
  comarca: pedra_mansa
  known: start
- id: brasa_velha
  name: Brasa-Velha
  region: ferrugem_interior
  comarca: brasa_velha
  mapPos: [0.71, 0.62]
  known: [brasa_velha_existe, caravana_vai_a_brasa_velha]
```

`areas.yaml` ganha `location:` em cada área (hoje há `place`, só texto). `place` continua como o nome mostrado.

```yaml
# content/world/routes.yaml — uma rota é uma sequência de trechos entre áreas com saída de viagem
- id: estrada_do_cobre
  name: A estrada do cobre
  legs:
    - {from: estrada/saida_leste, to: pedagio/chegada_oeste, hours: 6, danger: estrada_cobre}
    - {from: pedagio/saida_leste, to: brasa_velha/portao,    hours: 7, danger: estrada_cobre}
  open: {not: {flag: ponte_do_vau_fechada}}
  backwards: true            # os trechos valem nos dois sentidos

# content/world/dangers.yaml
- id: estrada_cobre
  perHour: 0.035
  nightFactor: 2.5
  encounters: [saqueadores_estrada, lobos_estrada, desertores]
  protectedBy: {var: protecao_da_rota, factor: 0.25}   # com a rota protegida, o risco cai a um quarto
  place: trecho_estrada      # área onde o encontro acontece
```

### 2.2 Lugar conhecido
Não há estado novo: **um lugar é conhecido se o jogador sabe um dos fatos de `known`** (ou `start`). Ouvir "a caravana vai até Brasa-Velha" põe o lugar no mapa. É o princípio P2 do PRD: informação é conteúdo. O mapa da região só desenha o que é conhecido; o resto é papel em branco.

### 2.3 Viagem
```java
record Travel(String legOrLocation, String mode) implements Command   // mode: "a_pe" | "caravana:<id>"
```
Pacote novo `etrava.sim.travel`, classe `Viagem`:

1. **Onde começa:** numa saída de área marcada `travel: true` em `areas.yaml`. Andar até ela abre a tela de viagem (evento `TravelOffered(saida, destinos)`).
2. **Trecho a trecho:** a viagem anda um trecho por vez. Duração = `hours` × fator de carga (1,25 se sobrecarregado) × fator de noite (1,2). Corre como avanço rápido em passos de 1 hora; **o mundo inteiro continua simulando** (arcos, agendas, rumores, caravanas).
3. **Risco:** a cada hora, sorteio no fluxo `viagem` com `perHour` do perigo. Saiu encontro → o avanço para, o jogador é posto na área `place` do perigo (um trecho de estrada genérico, com variantes de mapa), com os inimigos do encontro. Estado `journey = {route, leg, hoursDone, mode}`. As saídas dessa área são `seguir` e `voltar`: retomam a viagem.
4. **Chegada:** na área e no ponto `to` do trecho; salvamento automático; `PlaceDiscovered` se for a primeira vez.
5. **Fome e sono:** a viagem consome como tempo normal. Mais de 16 h acordado na estrada → chega "exausto" (fôlego máximo −30% até dormir). Dado em `content/world/travel.yaml`.
6. **Interrupção:** todo efeito `interrupts` (um arco, um encontro) para a viagem no ponto, como já para o sono.

**Paradas no caminho** são áreas de verdade (o pedágio): chega-se a pé, vê-se gente, paga-se ou não, e segue-se pela saída do outro lado. Não há tela de "evento de viagem" com texto: o que acontece na estrada acontece numa área.

### 2.4 Gente que muda de lugar
```yaml
# npcs/vessa.yaml
schedules:
  posto:   [ … a agenda de hoje … ]
  estrada: [ … ]
  brasa_velha: [ … ]
schedule: posto          # conjunto inicial
```
Efeito novo `npcSchedule: {npc: vessa, set: brasa_velha}`. `schedule:` como lista continua valendo (um conjunto só, chamado `padrao`). É assim que Avel, Oren, Vessa e os agrimensores aparecem em outro lugar sem código.

### 2.5 Save 7
`journey` (nulo fora de viagem), `npcScheduleSet{npc: conjunto}`. O lugar do jogador é derivado da área.

### 2.6 Validador
- toda área tem `location`; todo `location` tem região; toda rota liga pontos que existem e são saídas `travel`;
- o grafo de rotas é conexo entre lugares com área jogável;
- todo lugar não `start` tem **pelo menos 2 fontes distintas** para um dos fatos de `known` (a regra das 2 fontes, RF-123, aplicada a lugares);
- todo perigo aponta encontros e área existentes.

### 2.7 Cliente
- **Tela de viagem** (`ui/telas/TelaViagem`): o mapa da região com os lugares conhecidos, a rota, as horas, o risco em palavras ("estrada vazia à noite", nunca porcentagem), as caravanas que saem dali e quando, e os botões "ir a pé" / "esperar a caravana" / "ir com a caravana".
- **Durante a viagem:** a tela escurece, o relógio corre no canto, uma linha de crônica por coisa que aconteceu no caminho. Sem animação de mapa na 0.2.
- **Troca de conjunto de arte** (seção 11) acontece aqui, coberta pela tela.

---

## 3. Caravanas e economia de rota (0.2)

> **Conferido contra o código em 2026-11-21: onde divergir, vale `v0.2/PLANO.md` §2.4.**

### 3.1 O dado
```yaml
# content/world/caravans.yaml
- id: caravana_do_sal
  name: A caravana do sal
  owner: cantoes
  route: estrada_do_cobre
  ends: [posto_encruzilhada, brasa_velha]      # vai e volta
  cycle: {firstDay: 3, departHour: 6, stayHours: 22}
  members: [caravaneira, guarda_caravana_1, guarda_caravana_2, carroceiro]
  guards: 2
  cargo:
    - {to: brasa_velha,        merchant: entreposto_sal, tags: [sal, remedio, tecido]}
    - {to: posto_encruzilhada, merchant: comerciante_posto, tags: [ferro, ferramenta, carvao]}
  risk: {danger: estrada_cobre, perTrip: 0.12}
  join: {fare: 4, job: guarda_de_caravana}     # ir junto pagando, ou trabalhando
```

### 3.2 A máquina
Estado por caravana: `esperando(lugar, sai no tick T)` → `viajando(trecho, horas restantes, carga)` → `parada(lugar, até T)` → …

- **Roda no bloco de hora**, com ou sem o jogador. Fluxo `caravana:<id>`.
- **Na partida:** os membros ficam `away` na origem.
- **Na chegada:** os membros ficam `present` no destino, com o conjunto de agenda daquele lugar; a carga entra no estoque do comerciante. **Os membros trocam rumores** pela regra que já existe (proximidade, por hora). É assim que a notícia viaja: com gente, e não antes dela.
- **Assalto sem o jogador:** um sorteio por viagem (`perTrip` × fator de proteção × fator de guardas). Resultado: `intacta`, `roubada` (perde de 40 a 80% da carga) ou `perdida` (não chega; volta em 2 ciclos com gente nova). Vai para a crônica, e os membros que chegam sabem o fato `caravana_foi_roubada` (testemunhado).
- **Com o jogador junto:** o assalto vira encontro de verdade no trecho de estrada, com os guardas como aliados (seção 5.3).

Eventos: `CaravanDeparted`, `CaravanArrived(carga)`, `CaravanRobbed`.

### 3.3 Estoque que depende de chegada
Hoje a reposição "volta o estoque ao máximo" à meia-noite (D-048). Passa a haver dois tipos em `merchants.yaml`:

```yaml
supply: local                     # como hoje (horta, forja, forno)
supply: {caravan: caravana_do_sal}   # só repõe o que a carga traz
```

### 3.4 Preço por lugar e por escassez
`priceMods` deixa de ser por região e categoria e passa a ser por **lugar** e marca. E entra o fator de escassez por item:

```
preço = base × modLugar(marcas) × escassez × (1 − opinião/500) × (1 − Comércio/400)
escassez = clamp(1 + k × (1 − estoque/estoqueNormal), 0.85, 2.5)        # k por marca, em economy.yaml
```

Com `k = 1,2` para `sal`: duas caravanas roubadas seguidas e o sal medicinal dobra em Brasa-Velha. O E2 do MVP (o preço do sal sobe) passa a ser consequência, e não um multiplicador solto: o efeito `priceMod` continua existindo para o que é decisão política.

### 3.5 Pedágio e proteção
- `protecao_da_rota` (variável de 0 a 1) é mexida pelo arco B1 (`NARRATIVA.md`). Entra em `dangers.yaml` e em `caravans.yaml`.
- O pedágio é um **comerciante sem mercadoria**: a conversa do cobrador tem `{take: {money: 3}}` e uma flag com prazo `pedagio_pago_ate_dia`. Passar sem pagar é possível (de noite, pelo mato: saída alternativa com perigo maior) e é o ato `furou_pedagio`, que os cobradores contam.

### 3.6 Save 7
`caravans{id: estado}`, `priceMods` por lugar (migração: o que era da região vale para todos os lugares dela), `merchants[*].lastSupplyDay`.

### 3.7 Testes
- ET-04: forçar `roubada` duas vezes → estoque de `sal` no entreposto abaixo de 30% e preço ≥ 1,6× o normal; com `protecao_da_rota = 1`, em 200 viagens simuladas o assalto cai para perto de um quarto.
- ET-08: um fato plantado só num membro da caravana no lugar A não é sabido por ninguém do lugar B antes da hora de chegada, e é sabido por ≥ 3 moradores de B até 2 dias depois.

---

## 4. Capítulos (0.2)

> **Conferido contra o código em 2026-11-21: onde divergir, vale `v0.2/PLANO.md` §2.3.**

### 4.1 O dado
```yaml
# content/chapters.yaml
- id: cap1
  name: As coisas pequenas
  layers: {max: V1, v1: claim}          # até onde o caderno do jogador pode chegar
  world: {endsAfterDay: 30}             # o mundo vira a página no dia 30, com ou sem o jogador
  player: {endsWhen: {leftComarca: pedra_mansa}}
  epilogue: epilogues/cap1.yaml
- id: cap2
  name: As fronteiras dos homens
  layers: {max: V1, v1: verified, v2: hint}
  season: {everyDays: 30, file: epilogues/cap2_estacao.yaml}
```

`layers` é o que o validador usa por capítulo: `v1: claim` = um fato V1 nunca chega ao jogador com certeza acima de "alguém me afirmou"; `v2: hint` = fato V2 só pode aparecer como versão marcada `hint: true` (uma coisa vista ou dita que **não nomeia** o que é). `max` proíbe o resto.

### 4.2 Dois relógios
- **O do mundo:** o epílogo do Capítulo I é montado no fim do dia 30, sempre, como hoje.
- **O do jogador:** se ele está na comarca, vê a tela do epílogo, como hoje. Se está fora, o texto vira o documento **"carta de Pedra-Mansa"**, escrito na voz de quem gosta dele o bastante para escrever (a taberneira, por padrão; Avel, se a relação e o arco permitirem; ninguém, se ele saiu brigado com todos — e aí o que chega é só rumor). A carta sai com a primeira caravana depois do dia 30 e é entregue por um membro dela (efeito `approach`).
- Sair da comarca antes do dia 30 **não** encerra nada: marca `cap2` para o jogador (libera as camadas dele) e o mundo segue.

O epílogo ganha, por fragmento, um texto alternativo `letter:` (a mesma coisa contada por carta). Sem `letter`, usa `text`.

### 4.3 O balanço da estação
A partir do Capítulo II não há epílogo de fim: a cada 30 dias o mundo fecha um **balanço**, com o mesmo motor de fragmentos, sobre o que mudou nos lugares que o jogador conhece. Aparece como uma página do caderno ("O que ficou da estação"), e não como tela que interrompe.

### 4.4 Save e teste
`chapter` (do mundo), `playerChapter`, `epilogues{cap1: […]}`, `pendingLetters`. ET-06 confere que um save 6 com o epílogo já visto carrega com ele guardado.

---

## 5. Grupo e companheira (0.2)

> **Conferido contra o código em 2026-11-21: onde divergir, vale `v0.2/PLANO.md` §2.5.**

### 5.1 O dado
```yaml
# npcs/vessa.yaml — bloco novo
companion:
  wage: {perDay: 2, graceDays: 2}         # cobra; dois dias sem pagar e vai embora
  combat: aliada_lanca                     # ficha em content/allies.yaml
  follows: {distance: 1.6}
  leaves:
    - {when: {opinion: {npc: vessa, max: -15}}, node: vai_embora_zangada}
    - {when: {var: vessa_dias_sem_pagar, min: 3}, node: vai_embora_sem_paga}
    - {when: {arc: {id: v1_vessa, stage: precisa_ir}}, node: vai_embora_dever}
  remarks: ambient/vessa_estrada.yaml      # o que ela comenta, por lugar, hora e fato
  witnesses: true                          # tudo o que o jogador faz, ela vê
```
```yaml
# content/allies.yaml
- id: aliada_lanca
  health: 90
  damage: [6, 11]
  reach: 2.2
  windup: 0.55
  cooldown: 1.3
  fleeBelow: 0.25
  downs: true                              # cai e levanta depois; só morre em contexto letal
```

Efeitos novos: `party: {add: vessa}` e `party: {remove: vessa}`. Condição nova: `{companion: vessa}`.

### 5.2 Comportamento
- **Máximo de um companheiro na 0.2.** O dado é lista; o limite é configuração.
- **Segue:** na área carregada anda atrás do jogador pela navegação que existe; a mais de 12 m ou ao trocar de área, aparece junto. Agenda suspensa enquanto está no grupo.
- **Dorme e espera** com o jogador. **Come** do próprio bolso (não é mais uma boca para gerir).
- **Fala:** a conversa dela abre a qualquer hora (o arquivo de fala usa `{companion: vessa}`); os comentários saem como conversa ambiente de uma pessoa só, com intervalo mínimo de 90 s.
- **Julga:** como `witnesses: true`, todo ato do jogador é visto por ela, e a opinião dela muda pela tabela de `deeds.yaml`. É o limite moral sem medidor na tela.
- **Tem para onde ir:** o arco `v1_vessa` tem prazo. A companheira não é propriedade do jogador (princípio P1).

### 5.3 Aliados no combate
`combat.Combat` hoje é o jogador contra inimigos. Passa a ter **lados**:

```java
enum Lado { JOGADOR, INIMIGO }
// EnemyState vira Combatente (com `lado`); o jogador continua sendo um caso especial
```
- Inimigo escolhe o alvo hostil mais perto (jogador ou aliado), com histerese de 2 s para não ficar trocando.
- Aliado ataca o alvo do jogador; sem alvo, o inimigo mais perto do jogador; recua se a vida cair abaixo de `fleeBelow`.
- Aliado a zero: **cai** (animação `cair`/`caido`) e levanta com 30% quando a luta acaba. Em área `lethal` ou contra inimigo `lethal`, **morre**: ato, memória, rumor, e um fragmento de balanço.
- Guardas de caravana usam a mesma ficha, sem o bloco `companion`.
- O jogador derrotado com aliada de pé: ela o arrasta. Acorda no mesmo lugar em 1 a 2 h, sem ser roubado.

**Calibragem:** `gradlew lutas -Pconfig=…` simula 200 lutas por configuração (jogador com Luta 5, 30 e 60; sozinho e com aliada; contra 2 lobos, 3 saqueadores, 4 desertores) e imprime vitória, fuga e derrota. Meta: com aliada, os encontros de estrada ficam "perigosos, mas sobrevividos" para Luta 30 (60 a 75% de vitória ou fuga bem-sucedida); sozinho, continuam do jeito do MVP.

### 5.4 Cliente
Ela é um ator como os outros (sprite, camadas, animações de luta do papel `saqueador` do V3, que já tem golpe, dano e queda). HUD: retrato pequeno e barra de vida ao lado das do jogador, só com grupo. Cursor de falar sobre ela.

### 5.5 Save e testes
`party[]`, `allies{id: vida, estado}`. ET-05: entra, atravessa três áreas e uma viagem, luta, é paga, deixa de ser paga, vai embora; salvar e carregar em cada passo dá o mesmo hash.

---

## 6. Presenças: gente grande que o jogador não vê (0.2 em diante)

> **Conferido contra o código em 2026-11-21: onde divergir, vale `v0.2/PLANO.md` §2.5 (A8, A9).**

Torek Vann, Ramil Dorsa, Mara Voss e os outros motores do mundo **não são NPCs** enquanto o jogador não puder estar na sala deles. São **arcos de mundo** (o motor que já roda E1 a E5) com três saídas visíveis:

1. **Fatos** que chegam por rumor, em versões por facção (`interpretations`).
2. **Agentes**: NPCs comuns que agem em nome deles (os cobradores de Torek, um carregador de Ramil).
3. **Variáveis de mundo** que outros sistemas leem (`protecao_da_rota`, `aperto_do_sal`).

O validador ganha a regra: um arco marcado `presence: <nome>` não pode ter fala em que o próprio fale, nem fato com certeza `witnessed` pelo jogador sobre a pessoa. "Tudo isso pode acontecer sem que o protagonista conheça seu nome" (lore, Terras de Ferrugem).

---

## 7. Origens (0.3)

### 7.1 Pacote de origem
`content/origins/<id>.yaml` já existe para Pedra-Mansa. Acrescenta:

```yaml
sprite: personagem.operario          # hoje é constante em World.PLAYER_SPRITE
portrait: retrato.origem_fornal
start: fornal_oficina/jogador
chapter: cap1_fornal                 # cada origem tem o seu Capítulo I; do II em diante são comuns
standIn: aprendiz_de_avel            # NPC que ocupa o lugar do protagonista desta origem quando se joga outra
```

### 7.2 O protagonista das outras origens existe
Jogando como operário de Fornal, o aprendiz de Avel está em Pedra-Mansa: um NPC de camada B, com agenda de oficina, que **não age** nos arcos (eles seguem para o desfecho padrão). E o contrário. É o Final VII da lore em miniatura, e custa um arquivo de NPC por origem.

### 7.3 Um calendário, todos os lugares
Todos os arcos de mundo rodam em toda partida, de qualquer origem. Os arcos **pessoais** de uma origem (A2 em Pedra-Mansa) rodam também, sem o jogador. Custo medido no MVP: 30 dias sem janela em ~2 s; com três regiões cabe em 10 s. Não é preciso desligar nada.

### 7.4 Notícia entre regiões
Região distante não tem caravana direta na 0.3. Entra o **correio**: `content/world/news.yaml` liga pares de regiões com atraso e portador.

```yaml
- {from: ferrugem_interior, to: caldris_fornal, days: [9, 14], carriers: [jornaleiro_fornal, viajante_fornal], spread: wide}
```
Um fato `spread: wide` aprendido por qualquer NPC da região de origem é entregue, depois do atraso sorteado (fluxo `correio`), a um dos portadores do destino, na versão da facção dele. O que aconteceu com Nalia chega a Fornal duas semanas depois, torto.

### 7.5 Tela de novo jogo
Escolha de origem em cartões (ilustração, três linhas de texto, região). Origem sem conteúdo aparece apagada com "ainda não".

---

## 8. Multidão (0.3)

Fornal precisa de rua cheia. NPC com agenda, memória e rumor custa demais para 60 na tela.

- **Figurante de fluxo** (camada D, nova): não tem arquivo, memória nem conhecimento. Nasce de um `content/crowds.yaml` (por área e hora: quantos, que aparência, de que ponto a que ponto), anda de A a B e some. Não conversa (um clique dá uma fala genérica do grupo), não testemunha em detalhe: conta como "havia gente" para atos (roubo na rua cheia é sempre visto).
- **Na simulação:** só posição e destino, no passo detalhado, só na área carregada; fora dela não existem.
- **No desenho:** folhas de sprite compartilhadas (8 a 10 aparências por cultura), só `parado` e `andar`.
- **Orçamento:** 60 figurantes + 20 NPCs ≥ 60 FPS no hardware de referência.

---

## 9. Sobrenatural (0.4)

### 9.1 A regra do mundo, em dados
`content/phenomena.yaml` (MVP) descreve fenômenos que o jogador só observa. Entra `content/practices.yaml`:

```yaml
- id: remendar_carne
  name: Fechar um corte
  culture: terras_ferrugem
  layer: V1
  needs: {item: sal_medicinal, qty: 1, skill: {name: cura, min: 10}}
  does: [{heal: {target: chosen, amount: 40}}]
  cost:
    kind: sono            # sono | calor | memoria | vigor | anos
    amount: 3             # unidades do tipo (noites, graus, lembranças…)
    bearer: caster        # caster | target | bystanders | redirected
  redirect:               # só com um objeto de transferência
    with: {item: no_de_cobre}
    to: nearest           # nearest | chosen | location:<id> — "comunidades sem poder"
    leak: 0.2             # parte que volta para quem fez
```

O custo nunca some: `bearer` diz onde cai. Com um objeto de transferência, cai em **terceiros** — que não sabem. Essa é a mecânica central da lore, e aqui ela é uma linha de dado.

### 9.2 Aflições
O que o custo faz em quem o carrega:

```yaml
# content/afflictions.yaml
- id: insonia
  from: sono
  stages:
    - {min: 2, tag: cansado,  schedule: {skip: [taverna]}, lines: ambient/aflicao_cansado.yaml}
    - {min: 5, tag: exausto,  work: 0.5, mood: -10}
    - {min: 9, tag: delirante, status: bedridden}
  recovers: {perDay: 1}
```
- NPC e jogador têm `afflictions{id: quantidade}`.
- Aflição mexe em agenda (pula blocos, fica de cama), em fala (`{afflicted: {npc, tag}}` é condição nova), em trabalho e em preço (quem vende exausto erra o troco).
- **A1 é reescrito em cima disso** (Nalia carrega `sono` pelo que fez à árvore; os voluntários dividem a quantidade) sem mudar um desfecho: é o teste de que o sistema é geral.

### 9.3 Consequência e rumor
Quem recebe custo de outro não sabe de quem. Mas adoece, e gente adoecendo junto vira assunto: fato gerado `gente_adoecendo_em_<lugar>` com versões por facção (castigo, doença, feitiço). Se o jogador é visto fazendo a prática perto, vira o ato `pratica_vista`, e aí as duas histórias se encontram.

### 9.4 Camadas
O Capítulo II passa a permitir: práticas V1 aprendidas e usadas; "o custo vai para outro lugar" como **verificado** (o jogador vê acontecer); V2 ("alguém faz isso de propósito, em escala") só como `hint`. O validador cobra por capítulo (4.1).

### 9.5 O que a 0.4 não tem
Árvore de feitiços, mana, combate mágico. Práticas são poucas (6 a 8), caras, lentas e sociais. Regra de projeto: **nenhuma prática resolve um combate melhor do que fugir.**

---

## 10. Política (0.5)

### 10.1 Facções que agem
Hoje `factions` é uma tabela de relações. Cada facção ganha recursos e vontades:

```yaml
# content/world/factions.yaml
- id: rota_de_torek
  resources: {homens: 40, caixa: 300, legitimidade: 20}
  wants:
    - {goal: controlar_rota, weight: 3}
    - {goal: ser_reconhecido, weight: 1}
```

### 10.2 Gerador de eventos
`content/events/*.yaml`: modelos de evento com condição, peso, custo e efeito.

```yaml
- id: cobrar_comunidade
  actor: rota_de_torek
  when: {all: [{resource: {homens: {min: 10}}}, {var: {name: protecao_da_rota, min: 0.3}}]}
  targets: {locations: {region: ferrugem_interior, not: {flag: paga_a_rota}}}
  weight: {base: 2, wants: controlar_rota}
  costs: {homens: -3}
  effects:
    - {arc: {start: cobranca_em, with: {lugar: "$target"}}}
```
Uma vez por dia, cada facção escolhe (fluxo `politica:<id>`) no máximo um evento entre os que pode pagar. **Evento gerado sempre inicia um arco** — um arco-modelo com parâmetro (`with`), novidade do motor — e arco tem prazo e desfecho padrão. Assim o gerador não cria nada que trave nem nada sem fim: a garantia do motor de arcos vale para o que é gerado.

### 10.3 Crises
A Crise do Sal e a morte do diplomata são **roteirizadas no gatilho e sistêmicas no resto**: o anúncio é um evento de data; o que acontece depois sai de estoques, rotas, facções e sorteio. O teste é a matriz de desfechos em 50 sementes: têm de aparecer ao menos três finais diferentes para a crise.

### 10.4 Morte e sucessão
(Q-01 do PRD, decisão do diretor na abertura da 0.5.) Proposta: ao morrer de verdade, o jogador escolhe continuar como alguém ligado ao morto — a companheira, uma das outras crianças de Mir, um parente. O mundo é o mesmo; conhecimento e relações são os do sucessor; o caderno do morto pode ser **achado**.

---

## 11. Arte por região: conjuntos de atlas

**Problema:** o atlas indexado tem 7 páginas de 8192², quase todas de árvores (370 milhões de pixels). O shader desenha 8 páginas no mesmo lote (D-140). Uma segunda região não cabe no mesmo conjunto, e 510 MB de textura já é o teto prático.

**Solução:** conjuntos.

| Conjunto | Tem | Quando carrega |
|---|---|---|
| `comum` | gente (folhas de personagem), itens, objetos pequenos que existem em toda parte | na abertura |
| `<região>` | natureza, construções, chão e objetos próprios daquela `art:` (2.1) | na abertura, se for a região inicial; na tela de viagem, ao mudar de região |

- A entrada do manifesto ganha `set:` (gerado pelo `renderArt` a partir da pasta da ficha: `tools/blender/<cultura>/…` → `set: <cultura>`).
- **Dentro de uma região os lugares compartilham o conjunto.** Pedra-Mansa e Brasa-Velha são `ferrugem`: as árvores, que são o grosso, não dobram.
- Limite: `comum` + um conjunto de região ≤ 8 páginas. O `renderArt` avisa quando um conjunto passa de 6.
- Um arquivo de atlas pronto por conjunto (`cache/atlas-<conjunto>-<chave>.bin`); o pacote leva todos.
- Trocar de região: soltar as texturas do conjunto antigo, ler o novo (~0,4 s), refazer as regiões de sprite.

**Folhas de personagem** hoje são uma textura por pessoa, fora do atlas: cada pessoa na tela são duas trocas de shader. Com rua cheia isso pesa. No F5 (0.3) entram no atlas indexado do `comum`, e as chamadas por quadro deixam de crescer com gente.

## 12. Orçamento de paleta

O atlas indexado guarda 1 byte por pixel: **no máximo 255 cores no jogo inteiro**. Hoje são 83 em uso (a paleta v3 tem ~99).

| Cultura | Cores novas (teto) |
|---|---|
| Terras de Ferrugem — cidade (ferrugem, tijolo, escória, cobre) | 14 |
| Caldris (tijolo escuro, ferro, latão, gás) | 22 |
| Cantões do Sal | 16 |
| Selvar | 20 |
| Orra | 20 |
| Nácre | 24 |
| Reserva | ~40 |

Regra: cor nova entra por **rampa** em `tools/art/paleta.yaml`, com a justificativa no `STYLE.md` da cultura. O validador conta e falha acima do teto da cultura. Antes de criar uma rampa, tentar as existentes: o V4 e o V6 fizeram tudo sem cor nova.

Se um dia faltar cor: dois bytes por pixel só para os conjuntos de região (o `comum` fica em um). Não fazer antes de precisar.

## 13. Save: caminho das versões

> **Renumerado em 2026-11-21:** o esquema 7 foi usado pela Fase P; a 0.2 é o 8.

| Esquema | Versão | Entra |
|---|---|---|
| 6 | 0.1.0–0.1.5 | (o que foi distribuído) |
| 7 | Fase P (P2) | `rngStreams` |
| 8 | 0.2 | `journey`, `caravans`, `party`, `allies`, `chapter`/`playerChapter`, `epilogues`, `pendingLetters`, `priceMods` por lugar, `npcScheduleSet`, alvo de inimigo (um esquema só para a versão inteira; campos com padrão quando ausentes — `v0.2/PLANO.md` G1) |
| 9 | 0.3 | `origin` por partida, `crowds` (nada: não se salva), `news` em trânsito, moedas |
| 10 | 0.4 | `afflictions`, práticas conhecidas |
| 11 | 0.5 | recursos de facção, arcos gerados com parâmetro, sucessão |

Regras de sempre: migração em cadeia, uma por versão; save de versão mais nova é recusado com mensagem; **todo marco que mexe no save entrega um save de exemplo da versão anterior em `core-sim/src/test/resources/saves/` e o teste que o carrega.** A 0.1.5 guarda três saves do esquema 6 (dia 3, dia 15, dia 31 com epílogo) para servirem de teste para sempre.

## 14. Condições, efeitos, comandos e eventos novos (índice)

| Versão | Condições | Efeitos | Comandos | Eventos |
|---|---|---|---|---|
| 0.2 | `location`, `knowsPlace`, `companion`, `caravan` (estado/lugar), `journey`, `chapter` | `npcSchedule`, `party`, `travel` (força uma viagem: Avel leva o aprendiz), `letter` | `Travel`, `PayToll`, `DismissCompanion` | `TravelOffered`, `TravelProgress`, `Caravan*`, `PartyChanged`, `LetterArrived`, `SeasonClosed` |
| 0.3 | `origin`, `currency` | `news` | `ChooseOrigin` (no novo jogo) | `NewsArrived` |
| 0.4 | `afflicted`, `knowsPractice` | `afflict`, `practice`, `heal` | `Practice` | `CostLanded`, `AfflictionChanged` |
| 0.5 | `resource`, `factionWants` | `resource`, `arc.start … with` | — | `FactionActed` |

Tipo novo só entra quando o conteúdo de verdade pedir (PRD 20.2). A tabela é o teto, não a meta.

## 15. O que **não** muda

- `core-sim` sem dependência de tela; o cliente só lê estado e manda comando.
- Conteúdo em dados; uma história nova não pede código.
- Um prazo e um desfecho padrão em todo arco, inclusive os gerados.
- Mapas do Tiled gerados por código (`tools/.../maps/`), terreno plano. Fornal "em níveis" são áreas separadas ligadas por escada (uma saída de área), não altura.
- 2D isométrico, pixel art, uma paleta, Blender fora do build.
- Sem rede, sem ECS, sem linguagem de script.
