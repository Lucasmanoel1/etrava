# CONTENT — como escrever conteúdo para o ETRAVA

Tudo o que é história mora em `content/`, em YAML. Adicionar NPC, fato, diálogo ou conversa não exige código. Depois de editar, rode `gradlew validateContent`: ele aponta arquivo e item de cada problema.

Regras que o validador cobra (PRD 20.3):
- Todo ID citado precisa existir.
- Fato que abre um caminho de diálogo precisa de **duas fontes** ao alcance do jogador.
- Nada de camada **V2/V3** chega ao jogador no Capítulo I; **V1** só como pista (nunca `verified`).
- Nenhum nó de diálogo inalcançável.
- Escolha marcada `relevant` declara pelo menos 2 canais.
- Agenda de NPC cobre as 24 horas (contando só os blocos sem condição).
- Todo estágio de arco que não é desfecho tem prazo, com uma saída sem condição; todo arco tem um desfecho não trágico.
- Todo arco maior (`major: true`) tem um espaço no epílogo com fragmento sem condição.

Tom: ver PRD 20.4 — falas curtas, subtexto, gente que fala de si e não do enredo.

---

## Fatos — `content/facts.yaml`

```yaml
- id: arvore_voltou
  layer: V0            # V0 superfície · V1 suspeita · V2/V3 proibidos no Capítulo I
  truth: true          # oculto do jogador: true | false | partial | unknown
  spread: local        # vira rumor entre NPCs? none | local | wide
  tags: [arvore, moinho]
  versions:            # a primeira é a padrão
    - {id: base, text: "A árvore velha do moinho brotou de novo."}
    - {id: exagero, text: "A filha do moleiro encostou na árvore morta e ela voltou."}
```

O texto vai para o caderno depois de "Fulano disse:" — escreva uma **afirmação**, nunca uma instrução ("Vá até…").

## NPCs — `content/npcs/<id>.yaml`

```yaml
id: moleiro
name: Moleiro
layer: B                       # A personagem · B morador · C figurante
sprite: personagem.moleiro     # folha de sprites
dialogue: moleiro              # opcional; sem isso o NPC só resmunga
opinion: 10                    # opinião inicial sobre o jogador (-100 a 100)
knows: [arvore_voltou, "sal_subiu:exagero"]   # o que já sabe: fato ou fato:versão
schedule:                      # precisa cobrir o dia inteiro
  - {from: "21:00", to: "05:00", do: dormir,    at: vila_ref/moinho_porta, hidden: true}
  - {from: "05:00", to: "11:00", do: trabalhar, at: vila_ref/moinho_porta}
```

`at` é `área/ponto` (pontos são os objetos da camada `spots` do mapa). `hidden: true` = dentro de uma construção sem interior jogável: o NPC vai até a porta e some. Para as casas com interior (oficina, taverna, moinho, curandeira), use os pontos da área de dentro (`taverna/balcao`): o NPC atravessa a porta a pé. O retrato é o asset `retrato.<id>`. `about:` é a linha que aparece na aba Pessoas do caderno depois que o jogador conversa com ele.

Campos opcionais:

```yaml
status: away                               # present (padrão) | away | departed | dead
relations: [{npc: moleiro, kind: familia}] # familia | amizade | rivalidade — muda a quem conta rumores
schedule:
  # bloco com `when` vem ANTES e sobrepõe a rotina enquanto a condição valer
  - {from: "21:00", to: "05:00", do: vigiar, at: vila_ref/quintal_moinho,
     when: {arc: {id: a1_nalia, stage: [insonia, vozes, impasse]}}}
  - {from: "21:00", to: "06:00", do: dormir, at: vila_ref/moinho_porta, hidden: true}
```

**Falas soltas** (D-239), para quem não tem `dialogue`: o NPC diz a primeira que ainda não disse e cuja condição vale; as de `when` vêm antes. A primeira conversa do dia conta como cumprimento (+1 de opinião, até 10).

```yaml
falas:
  - {when: {here: fornal_casa_varal}, text: "Se vai ficar em pé, segura esta ponta."}
  - {text: "Agora não, que esfria."}
```

## Casas de gente — `content/casas.yaml` (D-239)

Quem mora, quando recebe e até onde a visita vai. Os campos estão comentados no topo do arquivo; as situações de fala são `ninguem, dormindo, tarde, nao, fora, entra, quem, aviso, basta, hora`, e a que faltar usa `casa.<situação>` de `textos.yaml`. Sem `area`, a casa só responde pela porta e aparece no mapa sem saída em `areas.yaml`. Com `area`, o interior sai de `gradlew :tools:generateCasas` e precisa da saída `porta` para a rua. `effects` pode abrir uma casa com a flag `casa.convidado.<id>`. Projeto: `docs/expansao/demo/CASAS-ABERTAS.md`.

## Diálogos — `content/dialogues/<id>.yaml`

```yaml
id: moleiro
start:                                   # vale a primeira entrada cuja condição passa
  - {when: {flag: moleiro_fechou}, goto: seco}
  - {goto: inicio}
nodes:
  inicio:
    text: "Se é farinha, só amanhã. A mó está parada."
    effects: [{learn: {who: player, fact: mo_parada, certainty: claim}}]
    choices:
      - {text: "Parada, com trigo esperando?", goto: mo}
      - text: "Ouvi falar da árvore."
        when: {knows: {who: player, fact: arvore_voltou}}   # só aparece para quem sabe
        goto: arvore
      - {text: "Volto amanhã, então."}                      # sem goto: encerra
  mo:
    text: "Pedra também cansa."
    goto: outro_no                       # sem escolhas: segue quando o jogador avança
    onLeave: [{opinion: {npc: npc, add: -4}}]   # se o jogador virar as costas aqui
```

Campos de uma escolha: `text`, `when`, `tag` (rótulo entre colchetes, ex.: `Lábia`), `effects`, `goto`, `relevant` + `channels`.

**Nó de desvio** — vai para outro nó conforme a sorte ou o mundo (os `effects` do nó acontecem antes):

```yaml
  rodada:
    effects: [{take: {money: 2}}]
    branch:
      - {when: {chance: 0.38}, goto: ganhou}   # ou {roll: ...}
      - {goto: perdeu}            # sem `when`: sempre
```

Com `text`, o nó só é mostrado se nenhum desvio valer.

**Nó de novidades** — o NPC conta o fato mais recente que ele sabe e o jogador não (é assim que as notícias de fora chegam):

```yaml
  novidades:
    gossip: nada                 # para onde ir quando ele não tem nada de novo
    text: "Na estrada, dizem:"   # introdução; o texto do fato vem em seguida
    choices:
      - {text: "Mais alguma coisa?", goto: novidades}
  nada:
    text: "Nada que valha a viagem."
```

## Aberturas de conversa — `content/openings/<npc>.yaml`

A primeira fala de cada contato. A fala do nó de início aparece inteira na primeira vez; quando o jogador volta e
cairia no mesmo nó, sai uma abertura no lugar dela, com as mesmas escolhas e os mesmos efeitos. Nenhuma abertura
volta antes de saírem todas as que valem (o save guarda o que já foi dito).

```yaml
npc: taberneira
# passing: true                  # quem só passa pela história: 8 por ato em vez de 20, e pode ter um ato só
act1:                            # Capítulo I: pelo menos 20 sem condição
  - {text: "Cebola. Não é choro, é cebola.", reply: "Não perguntei.", back: "Ia perguntar."}
act2:                            # Capítulo II em diante: pelo menos 20 sem condição
  - "Inventei um ensopado novo. É o velho com nome."
any:                             # dos dois atos; as do momento têm metade da chance de sair primeiro
  - {when: {weather: chuva}, text: "Chove, e de repente todo mundo gosta da minha sopa."}
  - {when: {arc: {id: a1_nalia, stage: nalia_piora}}, only: true, text: "Abre a janela. Só um dedo."}
```

- `only: true`: enquanto a condição passa, só valem as falas marcadas assim (gente de cama).
- `now: true` (com `when`): a reação a algo que o jogador fez ou examinou (D-228). Passa na frente de todas, uma vez só,
  a partir da segunda conversa com a pessoa. Se várias valem, sai uma por conversa, na ordem do arquivo.
- `weather`: `sol`, `nublado`, `chuva` na Ferrugem; `fumaca`, `nublado`, `chuva_fina` em Caldris.
- Pergunta de um nó de início que leva a uma resposta simples (sem escolhas, desvio nem efeito na escolha) some por 12 dias
  depois de respondida (D-231). Não precisa de marca. Se a resposta precisa voltar sempre, ponha `keep: true` nela.
- `first: true` numa escolha: ela só responde à fala do próprio nó, e some quando a conversa abre com outra fala.
- `keep: true` num nó de início do diálogo: ele repete sempre o próprio texto (informação de que o jogador precisa).
- `reply` (obrigatório): o que o jogador responde a **esta** fala; entra no lugar da despedida do nó. `back`
  (opcional): a réplica do NPC; com ela a conversa continua nas perguntas, sem ela a conversa acaba na resposta.
- As perguntas fixas dos nós de início variam por `alts` na própria escolha do diálogo
  (`{text: "Cansada?", alts: ["Dia comprido?", "Muito serviço?"], goto: ...}`): a 1ª conversa usa `text`, as outras alternam.
- A abertura não ensina fato nem conta novidade de arco: é conversa de todo dia. As escolhas que já existem têm de
  continuar fazendo sentido depois dela.
- O validador recusa frase igual a outra (mesmo de outro personagem), mais de 3 frases e quantidade abaixo do mínimo.

## Frases de passante — `content/passantes.yaml` e `content/figuras.yaml` (D-207, D-240)

O que um figurante responde quando o jogador clica nele: um balão em cima da cabeça, sem tela. Blocos por área e, se
quiser, por hora, por tipo de pessoa (`quem`), por condição (`when`, sem sorteio) e pela insistência (`vez: 2`, `vez: 3`);
`plateia: true` é o comentário de quem está ao lado. O cliente sorteia sem repetir até acabarem, com preferência pelas
frases particulares. `figuras.yaml` diz quem é cada aparência. **`jovem` é menor de idade e só diz bloco de jovem**; o
validador recusa bloco misturado e aparência sem ficha. Sem bloco, saem as três genéricas de `figurante.fala.*`.

Gente com nome usa `recusas:` no próprio arquivo: o que diz quando não quer conversa. Com opinião até -15, a primeira
tentativa leva uma recusa e a segunda abre a conversa; com -40, só recusa. Conversa que abriria numa frase curta, sem
pergunta nem consequência, também sai em balão; `keep: true` no nó força a tela.

```yaml
- id: fundo_manha
  areas: [fornal_fundo]
  de: 5            # opcional, com ate; ate <= de atravessa a meia-noite
  ate: 7
  falas:
    - "O apito já tocou? Diz que não."
```

- No máximo 2 frases por fala; o validador recusa fala repetida e área inexistente.

## Conversas ambientes — `content/ambient/*.yaml`

NPCs falando entre si, sem pausar o jogo. Só tocam com os participantes juntos e o jogador a até 9 m.

```yaml
- id: arvore_na_praca
  participants: [aldea, taberneira]
  when: {time: {hourFrom: 14, hourTo: 15}}
  cooldownHours: 0                 # 0 = toca uma vez só
  lines:
    - {speaker: aldea, text: "Passou no moinho hoje?"}
    - {speaker: taberneira, text: "Passei longe. Por quê?"}
  facts: [arvore_voltou]           # quem ouvir até o fim anota como rumor
```

## Arcos de mundo — `content/arcs/*.yaml`

Uma história que anda sozinha. Um arquivo pode ter um arco ou uma lista deles.

```yaml
id: a1_nalia
name: Nalia e a árvore
major: true                      # arco maior: precisa de espaço garantido no epílogo
start: antes
stages:
  antes:
    chronicle: a árvore está morta há anos        # o que a crônica registra
    timeout: {after: {days: 1, jitterHours: 12}, to: restauracao}
  restauracao:
    onEnter:                                       # efeitos ao chegar (há também onExit)
      - {setProp: {key: arvore_nalia, state: viva}}
      - {learn: {who: moleiro, fact: arvore_voltou, certainty: witnessed}}
    timeout: {after: {days: 2}, to: impasse}
  impasse:
    transitions:                                   # alguém mudou o mundo: vale a primeira que passar
      - {when: {var: {name: voluntarios, min: 3}}, to: custo_dividido}
    timeout:                                       # ninguém fez nada
      after: {days: 7, jitterHours: 24}
      choose:
        - {when: {flag: estudioso_na_regiao}, to: estabilizada}   # com condição e sem peso: prioridade
        - {weight: 2, to: pai_corta_arvore}                        # o resto vai a sorteio
        - {weight: 1, to: nalia_piora}
  custo_dividido: {terminal: true, outcome: leve}
  nalia_piora:    {terminal: true, outcome: tragico}
```

- `outcome`: `leve`, `ambiguo`, `tragico` (ou `neutro`, para notícia de fora).
- Não use `chance` em `transitions` (seria sorteada a cada hora); sorteio é no `choose`.
- Evento externo é um arco curto que só deixa um fato com quem viaja (`arcs/mundo.yaml`).
- Para testar: no console, `arcos` lista tudo; `arco a1_nalia impasse` pula para um estágio.

## Cenário que muda — `props.yaml` + mapa

```yaml
- id: arvore_velha
  footprint: [0.8, 0.8]
  blocks: true
  states: {morta: prop.arvore_morta, viva: prop.arvore, cortada: prop.toco}   # o primeiro é o inicial
```

No Tiled, o objeto ganha a propriedade `key` (ex.: `arvore_nalia`). Muda com `{setProp: {key: arvore_nalia, state: viva}}`.

`livreEm: [aberta]` lista os estados em que um prop com `blocks: true` deixa passar (a ponte do canal de Fornal, `fn_cordao`).

## Gente na rua — `crowds.yaml`

Uma faixa por área e hora (`area`, `de`, `ate`). `quantos` anda pelas `rotas` (2 ou mais pontos; nos do meio, às vezes para).
`paradas` é quem fica: `{ponto, quantos, jeito, faz, olhar, raio, aparencias}`.

- `jeito`: `roda` (em volta do ponto), `fileira` (lado a lado) ou `fila` (um atrás do outro); as duas últimas pedem `olhar`.
- `faz`: atividade de `assets/config/animacoes.yaml`. A animação só sai perto do objeto dela (sentar pede banco, `carregar` pede saco ou carvão).
- `saidas`: por onde quem fica entra e sai; sem isso, as pontas das rotas. Em interior, `[porta]`.

## Epílogo — `content/epilogues/cap1.yaml`

```yaml
endDay: 30
slots: [abertura, {id: a1_nalia, arc: a1_nalia}, fecho]   # a ordem do texto
fragments:
  - slot: a1_nalia
    priority: 10
    when: {arc: {id: a1_nalia, stage: custo_dividido}}
    text: "Nalia dorme. …"
  - slot: a1_nalia                # sem `when`: garante texto mesmo sem o jogador
    text: "No moinho, a história ainda não acabou."
```

Em cada espaço entra um fragmento: o de maior `priority` cuja condição passa. No console, `epilogo` mostra como sairia agora.

## Atos do jogador — `content/deeds.yaml`

```yaml
- {id: roubo, name: Roubo, fact: jogador_roubou, witness: -30, hearsay: -12}
```

Disparado por `{deed: roubo}`. Quem viu perde `witness` de opinião e passa a contar; quem ouve o rumor perde `hearsay`. Quem não soube não muda. O jogo dispara sozinho quatro atos: `roubo` (pegar de contêiner com dono), `agressao` (empurrar um NPC, Ctrl + clique), `execucao` (acabar com um inimigo rendido ou caído) e `puxou_arma` (acertar com arma sacada numa briga de mão, D-250).

## Itens — `content/items.yaml`

```yaml
- id: pao
  name: Pão de centeio
  description: "Duro por fora, quase duro por dentro."   # aparece na mochila
  category: consumivel     # arma | armadura | ferramenta | consumivel | material | mercadoria | documento | especial | improviso
  tags: [sal]              # marcas livres: eventos mexem no preço por elas (E2 sobe tudo com `sal`)
  weight: 0.4              # kg
  value: 2                 # preço-base, antes de opinião, Comércio e eventos
  food: 30                 # quanto a fome cai ao comer
  slot: mainHand           # mainHand | offHand | body | head | accessory — só para o que se veste ou empunha
  use: [{learn: {who: player, fact: x, certainty: read}}]   # efeitos ao usar (opcional)
  stats: {dano: 3, protecao: 1, luz: 6, carga: 6, cura: 20}
  # dano: da arma na mão · protecao: soma do que se veste · luz: raio no escuro (×0,75 m)
  # só de arma (D-251): alcance (m; padrão 1,6) · ritmo (s entre golpes; sem ele, sai do peso) · folego (custo; padrão 10)
  #   quebra: 1 = abre guarda · brecha: × dano em quem arma um golpe ou está tonto
  #   afasta: m que o golpe segura quem avança; em troca, dói a metade a menos de 1,15 m
  # carga: capacidade extra · cura: vida devolvida ao usar (unguento)
```

**Improviso (D-250).** Objeto que se agarra no chão de uma briga (`grab` do encontro): `category: improviso`, sem `slot`, `value: 0`, `stats: {dano: 6, golpes: 1, atordoa: 1.2}`. Vale `golpes` acertos e quebra; cada acerto atordoa por `atordoa` segundos. Não vai para a mochila.

## Comerciantes — `content/merchants.yaml`

```yaml
- id: taverna
  npc: taberneira          # quem atende: só negocia acordado, à vista e na área do jogador
  cash: 40                 # caixa; volta a esse valor na reposição
  restockDays: 1
  when: {reputation: {faction: pedra_mansa, min: -25}}   # quem tem má fama não compra
  stock:
    - {item: pao, min: 3, max: 10}   # na reposição, fora de [min, max] volta ao máximo
  buys: [horta, moinho]    # categorias ou marcas que ele compra do jogador
```

Abre-se o comércio pela conversa: uma escolha com `effects: [{startTrade: taverna}]` (sem `goto`: a conversa fecha e o balcão abre).

- `at: [taverna, estrada/posto_banca]`: onde ele vende — a área toda ou a até 5 m de um ponto. Fora daí conversa, mas a
  escolha com `startTrade` some. A condição `{selling: <comerciante>}` serve para trocar o nó de início fora do balcão.

## Trabalhos — `content/jobs.yaml`

```yaml
- id: oficina
  name: Serviço na oficina
  giver: ferreiro          # quem dá: presente, acordado e na área do jogador
  at: vila_ref/oficina_fora
  from: "06:00"            # janela em que dá para COMEÇAR
  to: "11:00"
  hours: 4
  pay: 9
  paySkill: oficio         # até +50% com 100
  train: {oficio: 0.8, vigor: 0.2}   # ganho-base por hora
  when: {opinion: {npc: npc, min: -20}}   # "npc" = quem dá o trabalho
  onFinish: [{opinion: {npc: ferreiro, add: 1}}]
  gossip: 0.5              # chance de ele contar uma novidade durante o trabalho
```

Na conversa: escolha com `when: {job: oficina}` (só aparece se o trabalho pode começar agora) e `effects: [{startJob: oficina}]`.

## Imprevistos do trabalho — `content/incidents.yaml` + `content/dialogues/inc_*.yaml`

```yaml
- {id: inc_galho, jobs: [colheita], when: {...}}   # `id` é o do diálogo; `when` é opcional
```

No meio do serviço o tempo para e abre o diálogo; ao fechar, o serviço segue. Cada um acontece uma vez por partida. Nó sem `speaker` é do narrador (a placa mostra o nome do trabalho). O que o imprevisto muda no serviço: `{setVar: {name: trabalho.paga, value: 1.5}}` multiplica a paga; `{setFlag: trabalho.largou}` acaba o serviço ali. **A última escolha de cada nó é a sem risco.** Ver um na hora: console, `imprevisto inc_galho`.

Teste de habilidade: um nó de desvio cujo primeiro ramo é `roll`. A escolha que leva a ele ganha sozinha o rótulo do risco.

```yaml
  subir:
    branch: [{when: {roll: {skill: vigor, base: 0.4}}, goto: pegou}, {goto: caiu}]
```

Chance = `base` + habilidade × 0,007, entre 5 % e 95 %.

## Quem joga Mentira — `content/games.yaml`

Os campos estão explicados no topo do arquivo. O convite entra sozinho no primeiro nó da conversa quando `when` passa. Todo momento de `lines` precisa de ao menos uma fala. Variáveis que as falas podem ler: `jogo.saldo.<npc>` (quanto o jogador já levou dele). Console: `mentira lauro 2`.

## Contêineres — `content/containers.yaml`

```yaml
- id: sacos_moinho
  name: Sacos de farinha
  at: vila_ref/feno        # ponto do mapa; o jogador clica perto para abrir
  owner: moleiro           # pegar do que tem dono é roubo — se alguém vir
  restockDays: 2
  items: [{item: farinha, qty: 3}]
```

Peça (nem comida, nem papel, nem item especial) tirada de quem tem dono fica marcada (D-244): comerciante da mesma `faction` do dono não a compra, e o penhor só a leva sem etiqueta, de quem ele confia.

## Inimigos — `content/enemies.yaml`

```yaml
- id: saqueador
  name: Saqueador
  kind: humano             # animal | humano | estranho — só humano se rende
  sprite: personagem.saqueador
  health: 40               # vida
  damage: 8                # dano-base do golpe (a proteção do jogador desconta)
  protection: 1            # desconta de cada golpe recebido
  skill: 20                # "Luta" dele (0–100): mexe nas chances dos dois lados
  speed: 3.6               # m/s correndo
  reach: 1.5               # alcance do golpe
  attackTime: 1.6          # segundos entre golpes
  windup: 0.5              # o golpe é anunciado e sai depois disto: é a janela da esquiva
  recoil: 1                # quanto o corpo cede (golpe pesado empurra 0,9 m × isto): 1 = gente; mais = leve; menos = pesado
  guard: 0.25              # chance de erguer a guarda depois de um golpe comum (padrão 0; D-251)
  aggro: 8                 # a que distância percebe o jogador
  leash: 20                # quanto se afasta de onde apareceu antes de desistir
  flee: 0.35               # com 35% da vida, foge…
  surrender: 0.6           # …ou se rende, com esta chance (só humano)
  lethal: false            # true = vencer o jogador é matá-lo (RF-341)
  robs: true               # vencendo (ou se o jogador se render), leva dinheiro e coisas
  fearsLight: false        # hesita na luz da lamparina: mais lento, golpeia menos, apanha mais
  loot: [{item: faca}]     # o que leva: fica com o jogador se ele o abater ou saquear
  money: 5
  lines: {ataque: "…", rende: "…", foge: "…", vence: "…", poupado: "…", saqueado: "…", cai: "…", arma: "…"}
  # cai: o que resmunga ao cair · arma: quando o jogador puxa arma numa briga de mão
```

Gente (`humano`) com a vida em zero cai desacordada, não morre (D-250); matar é o ato separado `execucao`. Para quem luta em `brawl`, `health` é o quanto aguenta de soco (o punho tira cerca de 2 por golpe).

Abater um inimigo soma 1 na variável `abatidos.<id>`. **Nenhum desfecho de arco pode depender disso** (RF-225): o validador exige, para cada desfecho, um caminho cujas condições não peçam `abatidos.*` nem flags `combate*`. Lutar pode ser um caminho, nunca o único.

## Encontros — `content/encounters.yaml`

```yaml
- id: lobos_estrada
  area: area_teste
  at: [bosque_norte, bosque_oeste]   # pontos do mapa (spots ou spawns); um é sorteado
  enemies: [{enemy: lobo, qty: 2}]
  when: {time: {hourFrom: 20, hourTo: 5}}
  chance: 0.3              # sorteado ao chegar à área e a cada hora nela — dormindo também
  cooldown: 20             # horas até poder acontecer de novo
  once: false              # true = no máximo uma vez por partida
  onWin: [{setFlag: x}]    # efeitos quando o último cai, foge ou se rende (opcional)
  onLose: [{setFlag: y}]   # efeitos quando o jogador cai ou pede para parar (opcional, D-250)
  brawl: false             # true = briga de mão (D-250)
  onFlee: []               # efeitos quando o jogador larga a briga no meio (opcional, só em brawl; D-259)
  grab: [{item: garrafa, at: balcao}]   # só em briga: itens `improviso` no chão enquanto ela dura
```

**Briga (`brawl: true`, D-250).** O jogador luta de punho até sacar a arma; o primeiro acerto com ela é o ato `puxou_arma`. Perder não tira itens, só dinheiro se o inimigo tem `robs`. Exemplos em `content/encounters/fornal_brigas.yaml`; contrato em `docs/expansao/demo/BRIGA.md`.

Um ataque durante o sono ou a espera interrompe o descanso (RF-323). Para forçar um encontro (H4 no M7, por exemplo): efeito `{encounter: lobos_estrada}` — só funciona com o jogador na área do encontro.

## Documentos — itens que se leem

```yaml
- id: carta_iria
  name: Carta curta
  category: documento
  text: "A., não volte por mim. ..."     # aparece numa folha ao usar; o papel fica na mochila
  use: [{learn: {who: player, fact: carta_assinada_iria, certainty: read}}]
```

## Áreas — `content/areas/areas.yaml`

```yaml
- id: estrutura
  map: estrutura.tmj
  dark: true               # escura a qualquer hora: só se vê o raio de luz do personagem
  lethal: true             # perder aqui é morrer (o padrão é acordar horas depois)
  exits: [{spot: escada, to: area_teste, spawn: estrutura}]   # andar até o ponto leva à outra área
  wakeAt: area_teste/beira_estrada   # onde se acorda depois de perder aqui
  finder: comerciante_posto          # quem acha o jogador desacordado: fica sabendo e lembra (`socorreu`)
```

O ponto de chegada (`spawn`) precisa ficar a mais de 1 m do ponto de saída da outra área, senão o jogador volta na hora.

Outros campos: `name` e `place` (o lugar nomeado: entrar a primeira vez anota no caderno, RF-007), `mapPos: [x, y]` (de 0 a 1, onde o lugar fica no mapa ilustrado), `interior: true` (luz de dentro de casa), `music` e `ambience` (IDs de asset; o ambiente procura `.dia`/`.noite` primeiro). Uma saída pode ter `when` (só leva enquanto a condição valer). Os mapas saem de `gradlew generateRegion` (`tools/.../GenerateRegion.java`) e podem ser editados no Tiled depois; vários props podem dividir a mesma `key` (uma fileira de estacas muda junto).

## Habilidades e origem

- `content/skills.yaml`: as seis habilidades, com nome, descrição e a `curve` do ganho decrescente.
- `content/origins/pedra_mansa.yaml`: dinheiro, itens, equipamento, habilidades, `start` (área/ponto onde se acorda), `knows` (o que já sabe), `opinions` (somadas às dos NPCs), `flags` e a `description` que aparece no novo jogo.
- Uma escolha de diálogo com condição `skill` mostra o rótulo (`tag: Lábia`) e treina a habilidade quando escolhida.
- NPC ganha `faction: pedra_mansa` para contar na reputação da comunidade.

## Condições (`when`)

| Condição | Exemplo |
|---|---|
| flag | `{flag: festa}` · `{flag: {name: festa, value: false}}` |
| variável | `{var: {name: voluntarios, min: 3}}` |
| alguém sabe | `{knows: {who: player, fact: arvore_voltou}}` (`who`: `player`, `npc` = o da conversa, ou um ID) |
| opinião | `{opinion: {npc: moleiro, min: 10}}` |
| tempo | `{time: {dayMin: 2, hourFrom: 18, hourTo: 20}}` |
| NPC numa área | `{npc: {id: viajante, area: vila_ref}}` |
| situação de NPC | `{npc: {id: estudioso, status: departed}}` |
| arco | `{arc: {id: a1_nalia, stage: impasse}}` · `stage: [insonia, vozes]` · `{arc: {id: a1_nalia, outcome: tragico}}` |
| cenário | `{prop: {key: arvore_nalia, state: viva}}` |
| lembrança | `{remembers: {npc: nalia, type: ajuda, subject: player}}` |
| sorte | `{chance: 0.3}` |
| teste de habilidade (treina) | `{roll: {skill: vigor, base: 0.4}}` |
| jogador tem | `{has: {item: pao, qty: 2}}` · `{has: {money: 20}}` |
| habilidade | `{skill: {name: labia, min: 30}}` |
| reputação | `{reputation: {faction: pedra_mansa, min: -25}}` |
| trabalho disponível agora | `{job: oficina}` |
| o jogador está na área | `{here: estrada}` |
| combinar | `{all: [...]}` · `{any: [...]}` · `{not: {...}}` |

## Efeitos (`effects`)

| Efeito | Exemplo |
|---|---|
| flag / variável | `{setFlag: festa}` · `{setVar: {name: x, value: 2}}` · `{addVar: {name: x, value: 1}}` |
| ensinar um fato | `{learn: {who: player, fact: arvore_voltou, version: exagero, certainty: claim}}` |
| opinião | `{opinion: {npc: npc, add: -5}}` |
| crônica | `{chronicle: {type: nota, text: "…"}}` |
| mais tarde | `{schedule: {hours: 48, effects: [...]}}` |
| cenário | `{setProp: {key: arvore_nalia, state: cortada}}` |
| arco | `{arc: {id: a1_nalia, to: impasse}}` |
| situação de NPC | `{npcStatus: {id: estudioso, status: present}}` |
| lembrança | `{remember: {npc: npc, type: ajuda, subject: player}}` |
| ato | `{deed: roubo}` |
| dar / tirar | `{give: {item: pao, qty: 2}}` · `{give: {money: 5}}` · `{take: {item: pao}}` |
| preço | `{priceMod: {tag: sal, factor: 1.5}}` (multiplica o atual) |
| treinar | `{train: {skill: vigor, amount: 2}}` |
| dormir | `{sleep: true}`: dorme até de manhã quando a conversa ou o exame fechar (D-231) |
| passar horas | `{pass: 1}`: passam essas horas quando a conversa fechar: banho, espetáculo, corte (D-242) |
| penhor | `{pawn: true}`: a conversa vira balcão de penhores com este NPC; só em escolha (D-242) |
| trabalho / comércio | `{startJob: oficina}` · `{startTrade: taverna}` (começam quando a conversa acabar) |
| combate | `{encounter: saqueadores_estrada}` (inimigos aparecem, se o jogador estiver na área do encontro) |

Graus de certeza: `rumor` (ouvi dizer), `claim` (me afirmaram), `witnessed` (vi), `read` (li), `verified` (conferi).

## Outros arquivos

- `content/textos.yaml` — falas genéricas da simulação. `content/i18n/ui_pt_BR.properties` — textos da interface.
- `content/glossario.yaml` — todo nome próprio novo entra aqui, como provisório.
- `content/props.yaml` e `content/areas/` — objetos e mapas (ver `STYLE.md` e SPEC 4.7).

- **Listas em arquivo ou pasta.** Cada lista única (`facts`, `items`, `props`, `jobs`, `containers`, `encounters`, `enemies`, `merchants`, `deeds`) pode morar em `content/<lista>.yaml`, em `content/<lista>/*.yaml` ou nos dois: o jogo lê o arquivo (se existir) e depois os arquivos da pasta em ordem de nome, e soma. ID repetido, mesmo entre arquivos, é erro do validador e aponta os dois arquivos. Assim um arco pode ter os seus fatos em `content/facts/b1_rota.yaml` sem disputar o `facts.yaml`.

## Pedágio — só dado, sem código

Pedágio e furar o pedágio usam o que já existe; o modelo completo (testado) está em `core-sim/src/test/resources/pedagio/`. A conversa do cobrador cobra e grava até que dia o pedágio vale: `{take: {money: 5}}` e `{setVarDay: {name: pedagio_pago_ate_dia, plusDays: 3}}` (grava o dia de hoje + 3). A saída de viagem confere com `when: {varDay: {name: pedagio_pago_ate_dia}}`, verdadeira enquanto a variável for ≥ dia de hoje (`offset` opcional soma ao dia; variável ausente nunca passa): pago no dia N, passa de N a N+3 e no N+4 a cancela recusa. Furar é uma segunda saída de viagem, ao lado da carga e perto dos cobradores, aberta só de noite (`when: {time: {hourFrom: 20, hourTo: 5}}`), que leva ao mesmo destino por uma rota com `danger` em cada trecho, e traz `effects: [{deed: furou_pedagio}]`. Os `effects` de uma saída valem quando o jogador a usa (numa saída de viagem, ao partir, não ao só oferecer nem ao retomar): quem estiver por perto e acordado vê, muda de opinião e conta; sem ninguém perto, o ato não deixa opinião nem fato. `deeds.yaml` liga o ato a um fato `spread: local`, e os cobradores que viram contam aos outros como rumor. O validador confere os `effects` das saídas como os de qualquer outro efeito (ato, fato ou ID inexistente é erro). O pedágio de verdade entra no R6.

## Detalhes: o mapa que se examina (`content/details/*.yaml`, D-227)

Coisas que o jogador examina com um clique (Alt mostra o nome das que estão por perto). Cada uma vira um diálogo narrado `det_<id>`.

```yaml
- id: poco_vila
  area: vila
  at: [34.5, 33.5]        # metros, ou o nome de um ponto do mapa
  name: O poço
  prop: vest_balde        # opcional: põe um objeto ali (content/props/vestigios.yaml); sem ele, descreve o que o mapa já tem
  reach: 2.2              # opcional: de quão perto se examina (padrão 1,7 m)
  see:                    # vale o primeiro cujo `when` passa; o último não tem `when`
    - {when: {time: {hourFrom: 21, hourTo: 5}}, text: "..."}
    - {text: "...", effects: [...]}   # efeitos só na primeira vez; aceita também `choices` e `goto`
  deep: {min: 22, text: "...", effects: [...]}   # segunda camada, para Observação >= min (RF-184)
  nodes: {ler: {text: "..."}}         # nós extras, no formato dos diálogos
```

- Quem não tem Observação bastante lê uma pista de que há mais. Olhar pela primeira vez treina Observação.
- Um `see` com `choices` ou `goto` não mostra a segunda camada. Marcas: `visto.<id>`, `visto.<id>.<n>`, `visto.<id>.fundo`.
- Sem `see`, é só enfeite. Texto curto (duas ou três frases), concreto, sem explicar o mistério e sem apontar missão.

## Outros campos (D-230, D-231)
- Encontro, `onWin`: efeitos quando o último inimigo cai, foge ou se rende.
- NPC, `quiet: [fato]`: fatos que a pessoa conhece e nunca conta como novidade.
- Efeito `scene` no meio de uma conversa: a cena abre quando a conversa fechar, se o jogador ainda estiver na área.
- Detalhe, `wide: 1.2`: coisa grande; o clique vale até essa distância do ponto, em metros.
- Item, `icon: icone.<outro>`: empresta o ícone de outro item. A marca `bebida` em `tags` troca "comer" por "beber".
