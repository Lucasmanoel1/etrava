# ORQUESTRAÇÃO — como executar este plano com um orquestrador e agentes menores

Para o orquestrador (Opus). O diretor trabalha no Opus; os agentes são Sonnet e Haiku.
Este documento nasce do que deu certo e errado no V6 e no V7 (D-128, D-134).

## 1. Papéis

| Papel | Modelo | Faz | Não faz |
|---|---|---|---|
| **Orquestrador** | Opus | lê o plano, escolhe os cartões da onda, monta o pacote de cada agente, confere o resultado (inclusive **olhando as imagens**), integra, faz commit, atualiza `QUADRO.md` e `PROGRESS.md`, para nos portões | escrever em massa; aceitar "pronto" sem rodar a aceitação |
| **Agente de código** (`etrava-codigo`) | Sonnet | implementa um cartão de código com contrato fechado | mudar formato de dado, API pública ou esquema de save fora do contrato |
| **Agente de conteúdo** (`etrava-conteudo`) | Sonnet | escreve dados de jogo (NPC, falas, fatos, arcos) a partir de uma espinha pronta | inventar enredo, revelar camada, criar nome fora do glossário |
| **Agente de arte** (`etrava-arte`) | Sonnet | escreve fichas e scripts do Blender, roda `renderArt`, monta pranchas | editar PNG à mão; mudar pegada ou ID |
| **Agente de mapa** (`etrava-mapa`) | Sonnet | geradores de mapa, pontos, saídas, `areas.yaml` | mexer em colisão de mapa aprovado |
| **Agente mecânico** (`etrava-mecanico`) | Haiku | tarefa sem decisão: renomear, mover, preencher tabela, registrar no manifesto, gerar lista | qualquer coisa com escolha de projeto |
| **Verificador** (`etrava-verificador`) | Haiku | roda os comandos de aceitação de um cartão e devolve o relatório, sem corrigir nada | editar arquivo |

Regras de escolha:
- **Na dúvida entre Haiku e Sonnet, Sonnet.** Um cartão refeito custa mais que a diferença.
- **Nunca Haiku em texto que o jogador lê** nem em código do `core-sim`.
- **O que é do orquestrador e não se delega:** a espinha de cada arco (`NARRATIVA.md`), mudança de contrato, decisão que vira `DECISIONS.md`, juízo de imagem, revisão de fala de camada A, resolução de conflito de junção.

## 2. O custo real de um agente

Medido no V7: cada agente relê o código que precisa e gasta **170 a 220 mil tokens** antes de produzir. A janela de 5 horas derrubou dois no meio. Daí:

1. **Cartão pequeno e fechado.** Um agente, um cartão, de 1 a 3 arquivos novos ou até ~400 linhas mexidas. Maior que isso, parta.
2. **Pacote de contexto no pedido.** O orquestrador cola no pedido: o cartão inteiro, as seções citadas de `ARQUITETURA.md` ou `NARRATIVA.md` e os caminhos exatos. O agente **não** lê `PROGRESS.md`, `DECISIONS.md` nem o PRD inteiro.
3. **Retomável.** Todo cartão manda fazer commit a cada passo que compila. Agente que morre no meio é retomado pelo `git log` da cópia de trabalho, não do zero.
4. **Poucos de cada vez.** De 3 a 4 agentes por onda. Mais que isso o orquestrador não confere direito.
5. **Arte é barata em token e cara em relógio.** Um render completo leva de minutos a uma hora: o agente de arte dispara `renderArt` em segundo plano e devolve; quem olha a prancha é o orquestrador.

## 3. A onda

Uma onda é um conjunto de cartões **sem arquivo em comum**.

```
1. ESCOLHER   cartões "livre" do marco atual cujas dependências estão "feito"
2. SEPARAR    conferir a coluna "toca" de cada cartão: nenhum arquivo em dois cartões da onda
3. DESPACHAR  um agente por cartão, cada um na sua cópia de trabalho (isolation: worktree)
4. CONFERIR   para cada cartão devolvido: verificador roda a aceitação → orquestrador lê o relatório,
              lê o diff, olha as imagens que houver
5. JUNTAR     merge na principal, um cartão por vez; depois de cada um, `gradlew verificar`
6. REGISTRAR  QUADRO.md (estado do cartão), commit; ao fim do marco, PROGRESS.md e parada
```

**Cópias de trabalho:** código e mapas sempre em cópia isolada. Conteúdo (YAML de NPC, fala, fato) pode ir na árvore principal quando os arquivos são disjuntos. Arte vai na principal, um agente por pasta de `tools/blender/`.

**Arquivos de junção** são os que quase todo cartão quer tocar. Só o orquestrador mexe neles, na etapa JUNTAR:

| Arquivo | Por quê |
|---|---|
| `content/facts.yaml`, `content/items.yaml`, `content/props.yaml`, `content/glossario.yaml` | listas únicas |
| `content/areas/areas.yaml` | uma entrada por área |
| `assets/manifest/arte.yaml` | gerado: nunca à mão; roda-se `renderArt` |
| `core-sim/.../rules/Rules.java`, `Condition.java`, `Effect.java` | vocabulário único |
| `core-sim/.../save/SaveGame.java` | esquema do save |
| `PROGRESS.md`, `DECISIONS.md`, `QUADRO.md` | registro |

Um cartão de conteúdo que precisa de fatos novos entrega um arquivo `content/_entrada/<cartão>_facts.yaml` com as entradas; o orquestrador as cola na lista única ao juntar. (A Fase P cria o suporte: `facts.yaml` passa a aceitar a pasta `content/facts/*.yaml`, um arquivo por arco, e o problema some — cartão `P2-06`.)

## 4. O cartão

Modelo em `modelos/CARTAO.md`. Todo cartão tem:

| Campo | Regra |
|---|---|
| **ID e título** | `R3-07 — Preço por escassez` |
| **Agente** | um dos sete papéis |
| **Depende de** | IDs que precisam estar "feito" |
| **Lê** | arquivos e seções, com caminho. É o pacote de contexto |
| **Toca** | arquivos que pode criar ou mudar. **Fora da lista, não mexe** |
| **Contrato** | o que entra e o que sai: assinaturas, formato do dado, nomes exatos |
| **Passos** | de 3 a 8, na ordem, cada um terminando em algo que compila |
| **Aceitação** | comandos que provam que está pronto, com o resultado esperado |
| **Não fazer** | os erros previsíveis daquele cartão |
| **Devolve** | o que o relatório tem de dizer |

Um cartão **não** diz "melhore", "ajuste se precisar" nem "siga o padrão do projeto" sem apontar o arquivo que é o padrão.

## 5. Conferência

Ninguém confere o próprio trabalho.

1. **Verificador** (Haiku): roda a lista de aceitação do cartão e `gradlew verificar`, devolve saída literal. Não interpreta.
2. **Orquestrador**: lê o diff inteiro de cartões de código do `core-sim` e de qualquer cartão que toque contrato. Dos outros, lê por amostra (um arquivo em três) mais tudo o que o verificador marcou.
3. **Imagem**: toda arte e toda tela passam pelo olho do orquestrador (`gradlew captures`, pranchas). Lista do que olhar em `modelos/CONFERENCIA.md`.
4. **Texto**: seção 7.

`gradlew verificar` (criado no P2) = `build` + validador + `vt01` + `vt03` + `at16` + fumaça do cliente + crônicas de referência. É o portão de toda junção. Se falhar, a junção volta.

**Relatório de agente não é prova.** "Todos os testes passam" só vale com a saída do comando colada.

## 6. Quando um cartão volta

| O que aconteceu | O que fazer |
|---|---|
| Aceitação falha por defeito pequeno e localizado | devolver **ao mesmo agente** (mesma conversa) com a saída do erro |
| Agente mexeu fora de "Toca" | descartar a parte de fora; se o cartão pedia mesmo aquilo, o cartão está errado: corrigir o cartão |
| Agente mudou o contrato para o código compilar | recusar; o contrato muda só por decisão do orquestrador, registrada |
| Duas voltas sem passar | o cartão é grande ou ambíguo: partir ou reescrever. Não mandar a terceira vez |
| Agente morreu (janela de uso) | retomar da cópia de trabalho; o cartão manda commit por passo |
| Saída "funciona" mas está feia ou sem graça | isso é juízo: o orquestrador decide refazer, com a razão escrita no pedido |

## 7. Texto: o maior risco

A escrita é o que mais pesa e o que agente menor faz pior. O fluxo é em três mãos:

1. **Espinha** (orquestrador): para cada arco, a tabela de estágios, quem sabe o quê, o que cada NPC quer, o que **não** pode ser dito e de dois a três exemplos de fala no tom. Está em `NARRATIVA.md`; ao abrir o marco de conteúdo, o orquestrador a detalha por NPC.
2. **Falas** (agente de conteúdo): um cartão por NPC de camada A, um por grupo de 3 a 4 NPCs de camada B. Recebe a espinha, `WRITING.md` inteiro e o arquivo de fala de um NPC já aprovado como exemplo (`content/dialogues/taberneira.yaml` é o melhor).
3. **Revisão** (orquestrador, sobre a saída de `gradlew roteiro`):

| Pergunta | Se falhar |
|---|---|
| O personagem fala de si, ou explica o enredo? | reescrever a fala |
| Alguma fala passa de 3 frases? | cortar |
| Alguém "tem um problema e precisa de alguém"? | reescrever: ele tem o problema e toca a vida |
| Há fato de camada acima da permitida, ou dito como certeza? | cortar; o validador pega parte |
| Duas pessoas falam do mesmo jeito? | diferenciar pela tabela de vozes |
| O caderno tem frase no imperativo? | o teste `at20` reprova |
| Há palavra moderna, de escritório ou de manual de RPG ("missão", "nível", "objetivo")? | trocar |
| A história tem um desfecho sem o jogador e um que não é trágico? | o validador reprova |

Depois disso, **o diretor lê a camada A**. É parada de marco.

## 8. Arte: o fluxo

1. **Prancha de estilo** da cultura (orquestrador + Dreamina para referência): materiais, rampas novas, silhuetas. Vai ao diretor.
2. **Fatia** (um quarteirão): portão visual. Sem aprovação, nada em massa.
3. **Em massa**, por família, um agente por pasta: construções, gente, objetos, interiores, itens. Cada cartão entrega as fichas, roda `renderArt -Pso=…` e monta a prancha da família com `tools/revisao/prancha.py`.
4. **Conferência** do orquestrador: prancha contra a fatia aprovada (escala, contorno, saturação: `tools/revisao/prancha_geral.py` dá os números), depois no jogo (`gradlew captures`).
5. Regras que continuam: mesmo ID e mesma pegada; cor só da paleta; nada de PNG editado à mão; Dreamina só para referência e textura, com o gasto relatado.

## 9. Paradas

O orquestrador **para e mostra ao diretor**:
- no fim de cada marco (o que foi feito, como rodar, o que aprovar);
- em todo portão visual e narrativo;
- antes de mudar qualquer coisa de `ROTEIRO.md` §8;
- quando um marco passar de três ondas além do previsto (o plano está errado: dizer onde).

Entre paradas, decide e registra em `DECISIONS.md` (data, decisão, motivo, alternativa descartada).

## 10. Receita de um pedido a um agente

```
Você vai executar UM cartão do projeto ETRAVA. Faça só o que o cartão pede.

[cartão inteiro, colado]

Contexto que você precisa (não leia outros documentos do projeto):
[seções de ARQUITETURA.md / NARRATIVA.md citadas no cartão, coladas]

Regras:
- Mexa só nos arquivos da lista "Toca".
- Faça commit a cada passo que compila, com mensagem "<ID>: <o que fez>".
- Se o contrato parecer errado ou impossível, PARE e diga o porquê. Não o mude.
- Ao terminar, rode os comandos de "Aceitação" e cole a saída literal.
- Seu relatório: o que fez, a saída da aceitação, o que ficou de fora e por quê.
```

## 11. O que não fazer (lições do V6 e do V7)

- Despachar um marco inteiro para um agente só.
- Dois agentes no mesmo arquivo "porque são partes diferentes".
- Aceitar captura sem abrir. No V7 ficaram telas nunca vistas.
- Deixar o agente escolher nome de lugar ou de gente.
- Pedir "refatore e aproveite para…". Refatoração e funcionalidade são cartões separados.
- Corrigir no braço o que o agente errou sem dizer ao agente: o próximo cartão dele repete o erro.
- Confiar em teste que não roda de novo. Os testes agora têm `content/` e `assets/config` como entrada (D-141); mantenha assim.
