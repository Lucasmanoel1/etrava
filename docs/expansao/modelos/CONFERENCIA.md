# Listas de conferência do orquestrador

## Código (`core-sim`)
- [ ] O diff só toca arquivos da lista "Toca".
- [ ] Nenhum `import com.badlogic` no `core-sim`.
- [ ] Nada lê o relógio do sistema; todo sorteio usa um fluxo nomeado (`ARQUITETURA.md` §1.3).
- [ ] Coleção percorrida pela simulação tem ordem estável (`TreeMap`, `LinkedHashMap`, lista).
- [ ] Estado novo está no `World` **e** no save, com migração e save de exemplo da versão anterior.
- [ ] Condição ou efeito novo está em `Rules`, no validador e no `CONTENT.md`.
- [ ] As crônicas de referência não mudaram — ou mudaram de propósito, e o diff delas está no commit.
- [ ] Cobertura do núcleo ≥ 70% (o build cobra).

## Código (cliente)
- [ ] O cliente só lê `WorldView` e manda `Command`.
- [ ] Tela nova: uma classe em `ui/telas/`, usa `Tema` e `Foco`, funciona só no teclado, passa no `LimitesUi` nas 8 resoluções.
- [ ] Texto vem de `content/i18n` ou de `textos.yaml`, nunca de literal no código.
- [ ] Captura aberta em 1280×720 e em 3840×2160.
- [ ] `--bench=10 --area=<área>`: FPS e chamadas por quadro anotados; sem queda de mais de 10% sem explicação.

## Conteúdo
- [ ] `gradlew validateContent` sem erro e sem aviso novo.
- [ ] `gradlew roteiro -Pnpc=<id>` lido de ponta a ponta (lista de `ORQUESTRACAO.md` §7).
- [ ] Todo nome próprio novo está no `glossario.yaml`, marcado provisório.
- [ ] Nenhum fato acima da camada do capítulo; nenhum V1 dito como certeza no Cap. I.
- [ ] O arco tem prazo em todo estágio, um desfecho sem o jogador e um que não é trágico (`gradlew desfechos`).
- [ ] Agenda de cada NPC cobre as 24 horas e aponta pontos que existem no mapa.
- [ ] Cada escolha `relevant` muda dois canais, e alguma coisa reage a cada um.

## Arte
- [ ] Prancha da família aberta, ao lado da fatia aprovada da cultura.
- [ ] Escala: uma pessoa ao lado de uma porta, de uma mesa, de uma árvore.
- [ ] `tools/revisao/prancha_geral.py`: saturação da família dentro de ±0,08 da média da cultura.
- [ ] VT-04 (paleta), VT-05 (animações do papel), VT-07 (pegada e porta), VT-15 (pé que não desliza): o validador passa.
- [ ] Orçamento de cor da cultura respeitado (`ARQUITETURA.md` §12).
- [ ] No jogo: de dia, ao entardecer e à noite; perto e na vista de longe.
- [ ] Nada editado à mão: a ficha e o script reproduzem o PNG (`renderArt -Pso=<id> -Pforce` dá os mesmos bytes).
- [ ] Créditos da Dreamina gastos, anotados.

## Mapa
- [ ] Gerado por código (`tools/.../maps/`); o `.tmj` abre no Tiled.
- [ ] Todo ponto usado em agenda, saída, contêiner e encontro existe.
- [ ] Nenhuma porta bloqueada; `gradlew :game-client:fumaca` passa por todas as saídas.
- [ ] Atravessar a área a pé: o tempo previsto no cartão.

## Antes de parar num marco
- [ ] `gradlew verificar` verde, com a saída colada no `PROGRESS.md`.
- [ ] Capturas do marco em `docs/capturas/<versão>/<marco>/`, abertas.
- [ ] `QUADRO.md` com todos os cartões do marco em "feito".
- [ ] `PROGRESS.md`: feito, como testar, o que aprovar, problemas conhecidos, **o que não foi testado**.
- [ ] `DECISIONS.md` com as decisões do marco.
- [ ] Commit.
