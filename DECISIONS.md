# DECISIONS — ETRAVA

Registro de decisões. Formato: data, decisão, motivo, alternativa descartada.
Decisões marcadas **[A APROVAR]** ainda dependem do usuário.

---

## D-001 — Java 21 (LTS) via Gradle toolchain
- **Data:** 2026-11-09
- **Decisão:** o projeto compila e roda em **Java 21**, fixado por *toolchain* do Gradle (`java.toolchain.languageVersion = 21`). O JDK 25 pode continuar como padrão da máquina (`JAVA_HOME`); o Gradle localiza sozinho o JDK 21 instalado em `C:\Program Files\Java\jdk-21.0.12`.
- **Motivo:** o `CLAUDE.md` pede "Java 21+"; 21 é o alvo mais testado com libGDX/LWJGL3 e com as ferramentas de build. Nada no projeto precisa de recurso exclusivo do 25. Fixar por toolchain torna o build independente de qual JDK está "com prioridade" na máquina.
- **Alternativa descartada:** Java 25 — funciona em princípio, mas traz risco de incompatibilidade de ferramentas sem nenhum ganho para o MVP. Subir para 25 depois é trocar um número.
- **A verificar no M0:** que o Gradle wrapper escolhido roda com o JDK 25 como `JAVA_HOME` e compila com o toolchain 21 (se não rodar, apontar `org.gradle.java.home` para o JDK 21).

## D-002 — SPEC não será escrita sem o PRD
- **Data:** 2026-11-09
- **Decisão:** a escrita de `docs/SPEC.md` fica suspensa até `docs/PRD.md` existir no projeto.
- **Motivo:** o PRD é a fonte principal (escopo do MVP, marcos M0–M8, testes de aceitação, seção 20.1 que define o conteúdo da SPEC, camadas de fato V1/V2/V3). Ele não está em `docs/` nem em pastas próximas. Os dois documentos disponíveis não bastam e em parte se contradizem com o `CLAUDE.md` (Ponto Seguro fala em 3D com três câmeras; `CLAUDE.md` fala em isométrico) — só o PRD resolve isso.
- **Alternativa descartada:** inferir o PRD a partir do `CLAUDE.md`, do Ponto Seguro e da lore — produziria uma SPEC baseada em suposições sobre escopo e marcos, com retrabalho quase certo.
- **Situação:** resolvida em 2026-11-09 — o usuário adicionou `docs/PRD.md` e a SPEC foi escrita.

## D-003 — Documentos de `docs/` renomeados para `.md`
- **Data:** 2026-11-09
- **Decisão:** `ponto-seguro.txt` e `lore-etrava.txt` viraram `.md`. Conteúdo intocado.
- **Motivo:** o `CLAUDE.md` e o PRD os citam como `.md`, e o texto já é Markdown.
- **Alternativa descartada:** manter `.txt` e ajustar as referências.

## D-004 — Três módulos Gradle + duas pastas de dados
- **Data:** 2026-11-09
- **Decisão:** `core-sim` (Java puro), `game-client` (libGDX), `tools` (CLI); `content/` e `assets/` são pastas de dados. O validador e o carregador de conteúdo moram no `core-sim`.
- **Motivo:** é o mínimo que garante a separação simulação/apresentação (RNF-010) e deixa cliente e ferramentas usarem o mesmo validador.
- **Alternativa descartada:** módulo `content` separado com código próprio — fronteira a mais sem ganho.

## D-005 — Conteúdo em YAML, save em JSON, ambos via Jackson
- **Data:** 2026-11-09
- **Decisão:** arquivos de conteúdo em YAML; save em JSON; uma biblioteca só (Jackson).
- **Motivo:** YAML aceita comentários e texto de várias linhas (importa para escrever diálogo); JSON é mais rígido e previsível para o save e para o hash de estado.
- **Alternativa descartada:** JSON para tudo (ruim de escrever diálogo à mão); formato binário para o save (dificulta depuração e migração).

## D-006 — Formato próprio de diálogo, com condições e efeitos estruturados
- **Data:** 2026-11-09
- **Decisão:** diálogos e arcos em YAML próprio; condições/efeitos são dados estruturados de um vocabulário único, não uma linguagem de script.
- **Motivo:** o validador precisa analisar o conteúdo sem executá-lo (2 fontes por fato, camadas V2/V3, nós inalcançáveis, desfecho padrão). Isso é simples com dados estruturados e difícil com script.
- **Alternativa descartada:** Ink ou Yarn Spinner (runtime Java pouco maduro ou inexistente, e análise estática difícil); scripting embarcado (RNF-014).

## D-007 — Tempo em ticks fixos; avanço rápido por blocos
- **Data:** 2026-11-09
- **Decisão:** simulação a 30 ticks por segundo real; 1 dia = 36.000 ticks (20 min reais), configurável e gravado no save. Esperar/dormir/headless pulam de hora em hora e de evento em evento, sem rodar ticks detalhados.
- **Motivo:** passo fixo é a base do determinismo (RF-144); o avanço por blocos cumpre os limites de desempenho (RNF-024/025) e a ordem correta dos gatilhos (AT-07).
- **Alternativa descartada:** passo variável (não determinístico); rodar todos os ticks detalhados no avanço rápido (lento sem necessidade).

## D-008 — RNG próprio (SplitMix64)
- **Data:** 2026-11-09
- **Decisão:** gerador único da simulação com estado de um `long`, gravado no save.
- **Motivo:** os geradores do JDK não expõem o estado para salvar e restaurar de forma simples. São poucas linhas.
- **Alternativa descartada:** `java.util.Random` / `SplittableRandom`.

## D-009 — Eventos externos (E1–E5) usam o motor de arcos
- **Data:** 2026-11-09
- **Decisão:** não há sistema separado de "eventos de calendário"; são arcos que acontecem fora de tela e emitem fatos.
- **Motivo:** um sistema a menos; E4 (Berta) já é uma história com estágios.
- **Alternativa descartada:** agendador de eventos externos dedicado.

## D-010 — Mapas no Tiled (`.tmj`), terreno plano no MVP
- **Data:** 2026-11-09
- **Decisão:** áreas são plantas ortogonais do Tiled (1 tile = 1 m), exportadas em JSON e lidas direto pelo `core-sim` (colisão, pontos) e pelo cliente (cena 3D). Sem relevo no MVP.
- **Motivo:** DP-03 do PRD; arquivo versionável, editável por humano e por IA; um parser só. Relevo complica navegação e autoria sem ser exigido.
- **Alternativa descartada:** editor interno (mais código); carregador TMX do libGDX (prenderia o `core-sim` ao libGDX).
- **Revisar:** portão visual do M1, se o plano ficar pobre.

## D-011 — Pathfinding A* próprio em grade
- **Data:** 2026-11-09
- **Decisão:** A* sobre grade de 0,5 m, dentro do `core-sim`.
- **Motivo:** a navegação precisa estar na simulação (headless), e as bibliotecas de pathfinding do ecossistema libGDX trazem dependência do framework. A* em grade é pequeno e bem conhecido.
- **Alternativa descartada:** gdx-ai; navmesh.

## D-012 — Save em arquivo único `.etrava` (ZIP) em `%APPDATA%\Etrava`
- **Data:** 2026-11-09
- **Decisão:** cada save é um ZIP com `meta.json`, `state.json` e `thumb.png`; escrita em arquivo temporário + renomear.
- **Motivo:** um arquivo só torna a escrita atômica trivial (RF-365). `%APPDATA%` evita problemas de pastas "Documentos" redirecionadas para nuvem.
- **Alternativa descartada:** pasta por save (renomear pasta não é atômico no Windows); `Documentos\Etrava`.

## D-013 — UI e console de depuração em scene2d
- **Data:** 2026-11-09
- **Decisão:** toda a interface, inclusive o console de depuração, usa o scene2d do libGDX.
- **Motivo:** já vem no framework; nenhuma dependência nativa extra.
- **Alternativa descartada:** Dear ImGui para depuração.

## D-014 — Distribuição por `jpackage` app-image, sem instalador
- **Data:** 2026-11-09
- **Decisão:** o release do MVP é uma pasta com `Etrava.exe` + runtime, entregue em ZIP.
- **Motivo:** cumpre "rodar sem Java instalado" (RNF-004) sem exigir ferramenta externa; instalador `.msi`/`.exe` pelo `jpackage` exige WiX (RNF-006).
- **Alternativa descartada:** instalador no MVP.

## D-015 — Código e chaves de esquema em inglês; IDs e textos em português
- **Data:** 2026-11-09
- **Decisão:** identificadores Java e chaves dos arquivos de dados em inglês; IDs de conteúdo, nomes e textos em pt-BR (IDs sem acento). Documentos e commits em pt-BR.
- **Motivo:** chaves espelham o código (mapeamento direto); o conteúdo fica legível para quem escreve a história.
- **Alternativa descartada:** tudo em português (mistura com APIs em inglês); tudo em inglês (conteúdo menos legível).

## D-016 — Reputação derivada das opiniões
- **Data:** 2026-11-09
- **Decisão:** reputação numa facção = média das opiniões dos membros sobre o jogador; atos só mudam a opinião de quem viu ou ouviu falar.
- **Motivo:** cumpre "não onisciente" (RF-280/281) sem um segundo número para manter em sincronia.
- **Alternativa descartada:** valor de reputação independente por facção.

## D-017 — Pós-processamento com passe próprio
- **Data:** 2026-11-09
- **Decisão:** um passe de tela cheia próprio para gradação de cor e vinheta; névoa na cena; bloom opcional avaliado no M1.
- **Motivo:** são poucos efeitos e simples; evita depender de biblioteca de efeitos cuja compatibilidade ainda não foi testada.
- **Alternativa descartada:** adotar de saída uma biblioteca de pós-processamento.

## D-018 — Visual 2D isométrico com sprites (substitui a DP-01 do PRD)
- **Data:** 2026-11-09
- **Decisão:** o jogo é **2D isométrico** (projeção 2:1, tile de 128×64 px), com cenário pintado e personagens em sprites de 8 direções. A DP-01 do PRD recomendava 3D estilizado com câmera isométrica.
- **Motivo:** o diretor delegou a escolha e declarou preferência por um 2D bonito, no espírito dos isométricos de 1996 (instrução do usuário > PRD). Concordo com a troca por três razões: (1) cenário 2D pintado é onde a IA generativa de imagem rende mais, enquanto props 3D dependeriam de pacotes prontos — o risco R2, "cara de asset pack"; (2) variantes de estado (árvore viva/morta) viram troca de sprite; (3) o cliente fica mais simples (sem shaders PBR, sombras, importação de modelos em tempo de execução).
- **O que se perde:** câmera livre, 3ª e 1ª pessoa (RF-026, [LP]) deixam de ser evolução natural; rotação de câmera em 90° (RF-022, opcional) sai; a luz dinâmica vira mapa de luz 2D, menos rica que luz 3D.
- **Reversibilidade:** a simulação não conhece a apresentação (RNF-010); trocar o visual de novo não toca na lógica.
- **Alternativa descartada:** 3D estilizado (DP-01).
- **Revisar:** portão visual do M1.

## D-019 — Sprites de personagem por pré-renderização de modelos 3D (hipótese, a confirmar no M1)
- **Data:** 2026-11-09
- **Decisão:** o caminho principal para personagens é renderizar modelos 3D já animados em folhas de sprites de 8 direções, com uma ferramenta própria em `tools`. Os modelos são matéria-prima; não vão para o jogo.
- **Motivo:** o ponto fraco do 2D apontado pelo PRD (5.1) é manter o mesmo personagem consistente em 8 direções × várias animações com IA de imagem. A pré-renderização resolve isso e é o método histórico do gênero.
- **Alternativa a testar no mesmo portão:** sprites gerados por IA e retocados.
- **Situação:** hipótese de trabalho; a decisão final sai do portão visual, com imagem na tela.

## D-020 — Versões fixadas no M0
- **Data:** 2026-11-09
- **Decisão:** Gradle 9.9.0 (wrapper), libGDX 1.14.2, Jackson 2.23.0, SLF4J 2.0.20, Logback 1.5.38, JUnit 5.14.4.
- **Motivo:** versões estáveis atuais, testadas juntas no M0: build com o JDK 25 como padrão da máquina e toolchain 21, testes, execução e empacotamento.
- **Observação:** o gdx-gltf saiu do cliente com a D-018; só volta, dentro de `tools`, se a D-019 for confirmada.

## D-021 — Mapas do Tiled em orientação isométrica
- **Data:** 2026-11-09
- **Decisão:** os `.tmj` usam orientação isométrica (ajuste da D-010), com tileset embutido e camadas em CSV sem compressão.
- **Motivo:** com o jogo em 2D isométrico, o Tiled mostra o mapa como ele aparece no jogo. A grade lógica continua a mesma (1 tile = 1 m).
- **Alternativa descartada:** planta ortogonal (exigiria imaginar o resultado).

## D-022 — Mapa de teste gerado por script
- **Data:** 2026-11-09
- **Decisão:** `content/areas/area_teste.tmj` foi gerado por script, não desenhado à mão; o formato é o do Tiled, mas ainda não foi aberto no Tiled para conferir.
- **Motivo:** rapidez no M0; é uma área descartável, só para provar movimento, colisão e câmera.

## D-023 — Construções são um sprite só por fora; o interior é outra área
- **Data:** 2026-11-10
- **Decisão:** no exterior, cada construção é um prop grande, com um único sprite e base que bloqueia a passagem. Entrar pela porta carrega o interior como área separada (RF-005).
- **Motivo:** é o jeito simples e bonito de fazer prédios em 2D isométrico; evita montar paredes e telhados em peças que precisam sumir. O PRD 6.3 já lista os interiores como áreas próprias. O "telhado some ao entrar" (RF-006) fica atendido pela troca de área.
- **Alternativa descartada:** interiores na mesma área, com telhado e paredes da frente recortados.
- **Consequência:** quem está na rua não vê quem está dentro. Aceito para o MVP.

## D-024 — Arte provisória gerada por código
- **Data:** 2026-11-10
- **Decisão:** toda a arte da cena de referência (tiles, objetos, casas, personagens) é desenhada por código Java em `tools` (`gradlew generateArt`), com manifesto próprio (`provisorio.yaml`). Qualquer outro manifesto que repita um ID tem prioridade.
- **Motivo:** eu não gero imagens por IA; a arte definitiva depende do usuário. Com arte provisória coerente dá para validar luz, escala, ordem de desenho e clima agora, e trocar arquivo por arquivo depois. Sem ferramenta externa: é Java puro, roda pelo Gradle.
- **Alternativa descartada:** seguir só com caixas coloridas até a arte chegar (não permitiria avaliar o visual); baixar pacotes de arte de terceiros (licenças e estilo misturado — risco R2).

## D-025 — Personagens: boneco articulado desenhado por código (forma atual da D-019)
- **Data:** 2026-11-10
- **Decisão:** as folhas de sprites dos personagens saem de um boneco 3D simples (segmentos articulados) projetado nas 8 direções e em cada quadro, dentro do `generateArt`. Não há modelo 3D externo nem gdx-gltf no projeto.
- **Motivo:** dá a consistência entre direções e quadros que a D-019 buscava, sem depender de modelos de terceiros. O visual é de manequim — serve como provisório.
- **Situação:** a qualidade final dos personagens continua em aberto e é o ponto mais fraco do visual. Opções para depois do portão: melhorar o boneco (roupas, volumes, mais animações) ou pré-renderizar modelos 3D licenciados.

## D-026 — Luz 2D: buffer de luz multiplicado + buffer de brilho
- **Data:** 2026-11-10
- **Decisão:** a cena é desenhada num buffer; outro buffer recebe a cor do céu e as manchas de luz e é multiplicado sobre ela; um terceiro recebe só o que brilha (janelas, chamas), com os demais sprites em preto para tapar o que está atrás, e é somado no fim. Depois vem um passe de saturação, contraste e vinheta.
- **Motivo:** dá noite com luz quente localizada usando só sprites e três buffers, sem normal maps.
- **Limite conhecido:** a luz não respeita paredes (atravessa objetos) e não projeta sombras.

## D-027 — Figurantes de ronda, provisórios
- **Data:** 2026-11-10
- **Decisão:** mapas podem ter, na camada `spawns`, objetos de classe `figurante` que andam entre pontos sorteados pelo RNG da simulação.
- **Motivo:** o M1 pede dois personagens animados na cena; agendas de NPC só existem no M2.
- **Situação:** substituído pelas agendas no M2.

## D-028 — Portão visual do vilarejo aprovado com arte provisória
- **Data:** 2026-11-10
- **Decisão:** o diretor aprovou o clima (luz, paleta, noite) e aceitou seguir com a arte provisória. O M1 fica concluído quanto ao vilarejo; as capturas de taverna por dentro, estrutura enterrada e Posto (AT-15) serão avaliadas quando essas áreas existirem.
- **Pendência registrada:** o MCP da Dreamina não está disponível para o Claude Code nesta máquina (não há servidor MCP configurado além de Claude Docs e Google Drive). A arte definitiva segue dependendo disso ou de outra fonte.
- **Regra mantida:** nada de produção de arte em massa enquanto a arte definitiva não tiver uma amostra aprovada.

## D-029 — Agendas conferidas a cada 10 minutos de jogo; todo o estado mora no `World`
- **Data:** 2026-11-10
- **Decisão:** as agendas dos NPCs são avaliadas a cada 10 minutos de jogo (250 ticks), para o mundo inteiro. Caminhos em andamento, direção do teclado e fila de eventos ficam no `World` e vão para o save; a `Simulation` só guarda o que dá para recalcular.
- **Motivo:** 10 minutos é fino o bastante para blocos que começam em horas quebradas e barato o bastante (30 dias headless em centésimos de segundo). Guardar tudo no `World` é o que faz "salvar, carregar e continuar" dar exatamente o mesmo resultado (AT-05).
- **Alternativa descartada:** avaliar por hora cheia (a SPEC original; perderia blocos às :30); recalcular caminhos ao carregar (quebraria a igualdade de estado).

## D-030 — NPC "dentro de casa" fica oculto; entra e sai da área pelo ponto `entrada`
- **Data:** 2026-11-10
- **Decisão:** um bloco de agenda pode ter `hidden: true`: o NPC vai até a porta e deixa de aparecer (está dentro de uma construção sem interior jogável). Para trocar de área, o NPC anda até o ponto `entrada` do mapa, se houver, e some; ao chegar, aparece nele.
- **Motivo:** consequência da D-023 (interiores são outras áreas). Mantém o vilarejo coerente antes de os interiores existirem.
- **Revisar:** M7, quando os interiores existirem — o NPC passará a estar de fato na área interna.

## D-031 — Troca de área por comando; gatilhos de porta ficam para depois
- **Data:** 2026-11-10
- **Decisão:** existe o comando `EnterArea` na simulação (usado pelo console `area ID`), mas ainda não há gatilhos no mapa (portas, fim da estrada).
- **Motivo:** o M2 só precisava de duas áreas para provar a simulação fora da área carregada e o salvamento automático na troca. Os gatilhos entram com os interiores.

## D-032 — Save sem miniatura por enquanto
- **Data:** 2026-11-10
- **Decisão:** o `.etrava` tem `meta.json` e `state.json`; a `thumb.png` prevista na SPEC entra junto com a tela de salvar/carregar (M7).
- **Motivo:** sem tela de saves, a miniatura não teria uso.

## D-033 — Direção visual: pixel art dark fantasy, paleta única
- **Data:** 2026-11-11
- **Decisão:** a arte do jogo é pixel art. Um pixel de arte vale 4×4 pixels de mundo (tile isométrico de 32×16, personagem de ~24 px). Toda imagem — de código, IA ou mão — é reduzida para essa grade e tem as cores trocadas pelas de uma paleta única de 53 cores (`PixelArt`). A câmera só usa zoom inteiro (1× a 4×) e os sprites são alinhados à grade.
- **Motivo:** pedido do diretor ("pixel art, bonito, nível Stardew Valley e Diablo, bem dark fantasy", sem cara de feito por IA). A paleta compartilhada unifica origens diferentes e elimina o risco R2; na escala pequena os personagens deixam de parecer manequins.
- **Alternativa descartada:** o estilo pintado em alta resolução do M1 (capturas em `docs/capturas/m1`).
- **Consequência:** a mistura suave entre terrenos virou borda irregular de pixels; o projeto continua isométrico (D-018).

## D-034 — Dreamina pela CLI, para retratos; cenário e personagens seguem por código
- **Data:** 2026-11-11
- **Decisão:** retratos de NPC são gerados na Dreamina (CLI `dreamina-canvas`, modelo Seedream 5.5, 30 créditos cada) e convertidos por `gradlew importPortraits`. Os originais ficam em `arte-bruta/` (fora do git). Cenário isométrico e personagens animados continuam saindo do gerador por código.
- **Motivo:** retrato é onde a IA rende mais e onde consistência de ângulo não importa; já cenário isométrico e animação em 8 direções são onde ela falha. O diretor liberou os créditos da conta.
- **Regra de uso:** sempre com teto de créditos por imagem; informar o gasto.
- **Pendência:** conferir os termos de uso comercial da Dreamina antes de um release (registrado no manifesto de cada retrato).

## D-035 — Formato do save subiu para a versão 2, sem migração da 1
- **Data:** 2026-11-11
- **Decisão:** o M3 mudou o formato dos efeitos agendados e acrescentou conhecimento, opiniões e conversas ao save. `SCHEMA_VERSION` = 2; saves da versão 1 são recusados com mensagem clara.
- **Motivo:** ainda não existe jogo publicado nem save que valha migrar; escrever a migração seria trabalho sem usuário. O mecanismo de migração existe e é testado.

## D-036 — Rumores por proximidade, uma vez por hora
- **Data:** 2026-11-11
- **Decisão:** a cada hora de jogo, NPCs acordados a até 6 m um do outro têm 50% de chance de contar um fato que o outro não sabe; em 15% das vezes ele passa noutra versão. Um NPC fica com a primeira versão que ouviu.
- **Motivo:** é a regra simples que o PRD pede (RF-122, MVP-S) e passa no AT-08 em 10 sementes. Proximidade funciona melhor que "mesmo ponto da agenda": quem está dentro da taverna e quem está à porta conversam.
- **Ajustável:** as três constantes ficam em `Story`.

## D-037 — Conversa ambiente só acontece com o jogador por perto
- **Data:** 2026-11-11
- **Decisão:** uma conversa ambiente só começa se o jogador estiver a até 9 m; se ele se afastar antes do fim, não anota nada. Conversas com `cooldownHours: 0` tocam uma única vez.
- **Motivo:** é o que torna "perder a conversa" possível (P3) sem gastar o conteúdo fora de cena. Como todo fato de ramificação tem duas fontes, perder uma não tranca o caminho.

## D-038 — "Perguntar sobre" usa os fatos marcados no caderno
- **Data:** 2026-11-11
- **Decisão:** numa conversa, até 3 fatos que o jogador marcou no caderno aparecem como opções de pergunta. O NPC responde com a versão que conhece (o jogador anota como afirmação dele) ou diz que não sabe.
- **Motivo:** cumpre o RF-126 na forma simples, sem tela extra, e dá uso à marcação do caderno.

## D-039 — A árvore começa morta; o conteúdo do M3 passou a depender do arco
- **Data:** 2026-11-11
- **Decisão:** o jogo começa com a árvore do moinho morta e o arco A1 em `antes`. O que os NPCs sabem sobre a árvore deixou de vir do arquivo deles: é o arco que ensina, estágio a estágio. Diálogos e conversas ambientes do M3 só oferecem esses assuntos quando o NPC já sabe.
- **Motivo:** o PRD põe a restauração por volta do dia 2, e ver a árvore mudar é a prova mais clara de "o mundo mudou sem mim" (AT-10). Com o conteúdo antigo, todo mundo já comentava a árvore às 6 h do dia 1.
- **Alternativa descartada:** começar com a árvore já viva (menos trabalho, mas o jogador nunca veria a mudança).

## D-040 — Arco sobrepõe agenda por bloco com condição, não por efeito `override`
- **Data:** 2026-11-11
- **Decisão:** um bloco de agenda pode ter `when`; vale o primeiro bloco da lista que contém a hora e cuja condição passa. O efeito `override` da SPEC não foi implementado.
- **Motivo:** cumpre o RF-083 sem estado novo no save: "Nalia passa a noite na árvore enquanto o arco está em insônia" é uma linha no arquivo dela, e some sozinha quando o estágio muda.
- **Alternativa descartada:** efeito `override` com prazo (precisa guardar sobreposições por NPC e não expressa bem "toda noite, enquanto durar").

## D-041 — Desfecho de A1 sem o jogador depende de um viajante e de um rumor
- **Data:** 2026-11-11
- **Decisão:** um arco à parte sorteia se um estudioso passa pelo Posto (2 chances em 5). Ele só estabiliza a árvore se, além disso, o viajante tiver ouvido que a menina escuta vozes — isto é, se o rumor saiu do vilarejo. Senão, sorteio: o pai corta a árvore (peso 2) ou Nalia piora (peso 1). Em 20 sementes: 7 estabilizada, 7 cortada, 6 piora.
- **Motivo:** o PRD pede desfecho "decidido pelo estado do mundo" e ao menos um não trágico sem o jogador. Amarrar o final à rede de rumores faz os sistemas do M3 e do M4 conversarem.
- **Ajustável:** pesos e prazos estão em `content/arcs/`.
- **[A APROVAR] (narrativo):** os dois caminhos exclusivos do jogador (dividir o custo entre 3 voluntários; convencer Nalia a soltar a árvore) e o texto de todos os desfechos são proposta minha.

## D-042 — Reação a atos: efeito `deed` pronto; os gatilhos de jogo vêm depois
- **Data:** 2026-11-11
- **Decisão:** o M4 entrega o mecanismo (testemunhas, opinião, memória, rumor do ato, recusa de conversa com opinião ≤ −40), acionado por efeito de conteúdo ou pelo console (`ato roubo`). Furto, invasão e agressão como ações do jogador entram com inventário (M5) e combate (M6). Confronto e expulsão ficam para o M6.
- **Motivo:** hoje o jogador não tem como roubar nem bater; inventar um gatilho provisório seria trabalho jogado fora. O RF-089 é MVP-S.

## D-043 — Notícias chegam ao jogador por um nó de "novidades"
- **Data:** 2026-11-11
- **Decisão:** um nó de diálogo com `gossip` conta o fato mais recente que o NPC sabe e o jogador não. O viajante e a taberneira têm esse nó. Os eventos externos E1–E5 só ensinam o fato ao viajante; o resto é a rede de rumores.
- **Motivo:** cumpre o RF-125 sem escrever um diálogo por notícia, e a versão que o jogador ouve depende de quem conta.
- **Limite:** o validador não conta essa fonte na regra das 2 fontes (ele não sabe o que cada NPC vai saber), então fato que destrava caminho continua precisando de 2 fontes escritas.

## D-044 — Save na versão 3, sem migração da 2
- **Data:** 2026-11-11
- **Decisão:** o M4 acrescentou arcos, variantes de props, memórias, situação dos NPCs, ritmo e epílogo ao save. `SCHEMA_VERSION` = 3; saves da versão 2 são recusados com mensagem clara.
- **Motivo:** o mesmo da D-035 — ainda não há save que valha migrar. Além disso, um save antigo começaria os arcos no meio do mês.

## D-045 — Epílogo ao fim do dia 30; ritmo Contemplativo sem tela ainda
- **Data:** 2026-11-11
- **Decisão:** o Capítulo I termina quando o dia 30 acaba (meia-noite): o epílogo é montado uma vez, aparece numa tela de papel e o jogo continua. A outra saída do PRD (deixar a região com intenção declarada) entra no M7, com a estrada. O ritmo Contemplativo (prazos ×2) já funciona na simulação e no `simulate --ritmo contemplativo`; a escolha no início do jogo entra com o menu (M7).
- **Motivo:** sem a área da estrada e sem menu, as duas coisas não teriam onde aparecer.
- **Observação:** em Contemplativo, A1 pode não ter terminado no dia 30; o epílogo usa então o fragmento "ainda não acabou".

## D-046 — Fome é a única necessidade do personagem
- **Data:** 2026-11-11
- **Decisão:** a fome vai de 0 a 100 em um dia sem comer. A partir de 60 o HUD diz "com fome"; a partir de 90 o personagem está faminto e rende e aprende pela metade (pagamento e ganho de habilidade). Ninguém morre de fome. Comer não gasta tempo.
- **Motivo:** o marco pede "viver 10 dias só trabalhando e comerciando", e a SPEC já previa a política `trabalhador` (trabalha, come, dorme). Sem um custo de vida, trabalhar seria só juntar dinheiro. Fome é o custo mais simples e mais legível.
- **Alternativa descartada:** sono, frio ou aluguel como necessidades — mais telas e regras sem mudar o que o marco prova. O fôlego do combate entra no M6 e pode passar a sentir a fome.

## D-047 — Fórmula do preço e "sem lucro garantido"
- **Data:** 2026-11-11
- **Decisão:** preço de compra = valor × modificador regional × (1 − opinião/500) × (1 − Comércio/400); o comerciante paga 40% disso, com os fatores invertidos, arredondando para baixo. Opinião ±100 mexe ±20%; Comércio 100 tira até 25%. Coisa barata demais vale 0 e o comerciante não compra. O modificador regional é por categoria ou marca e vale para o mundo todo (o MVP tem uma região); o efeito `priceMod` multiplica o atual. E2 multiplica a marca `sal` por 1,5.
- **Motivo:** cumpre o RF-262 com números que se leem; mesmo no melhor caso o jogador não lucra comprando e revendendo no mesmo balcão.
- **Ajustável:** constantes em `Economy`; valores e estoques em `content/`.

## D-048 — Reposição volta o estoque ao máximo
- **Data:** 2026-11-11
- **Decisão:** à meia-noite, a cada `restockDays`, todo item abaixo do mínimo ou acima do máximo volta ao máximo, e o caixa volta ao valor inicial se tiver caído abaixo. Contêineres com reposição voltam ao conteúdo inicial (sem tirar o que o jogador pôs).
- **Motivo:** é a leitura direta do AT-09 ("o estoque volta aos limites") e é determinística, sem sorteio.

## D-049 — Trabalho é um salto de tempo oferecido na conversa
- **Data:** 2026-11-11
- **Decisão:** trabalho (`jobs.yaml`) é uma espera que paga: o tempo salta como no `esperar` (o mundo segue e um evento pode interromper; interrompido, paga proporcional), o personagem termina no posto de trabalho, as habilidades sobem por hora, e quem deu o trabalho pode contar uma novidade. Cada trabalho uma vez por dia, numa janela de horário, com quem o dá presente e acordado. É oferecido na conversa: escolha com `{when: {job: id}}` e efeito `{startJob: id}`. Três trabalhos: oficina (ferreiro), colheita (aldeã) e carga no Posto.
- **Motivo:** PRD 7.2 pede ação temporizada sem minijogo, que também seja lugar de ouvir coisas. Oferecer pela conversa evita botão de "trabalhar" sem contexto e deixa quem detesta o jogador não oferecer (RF-282).
- **Provisório:** até Avel existir (M7), quem dá o trabalho da oficina é o ferreiro.

## D-050 — Onde ficam os dois comerciantes até o M7
- **Data:** 2026-11-11
- **Decisão:** o comércio do vilarejo é a taverna; para dar para negociar, a taberneira passa a servir do lado de fora das 15 h às 23 h. O comerciante do Posto (NPC novo, sem nome próprio) atende na área de teste, que já fazia as vezes da estrada para o viajante, até o Posto ganhar mapa no M7. Até lá, chegar ao Posto é pelo console (`area area_teste`).
- **Motivo:** o MVP pede 2 comerciantes (vilarejo e Posto) e o AT-09 fala do Posto; interiores e o mapa do Posto são do M7.

## D-051 — Contêiner com dono: pegar é roubo, se alguém vir
- **Data:** 2026-11-11
- **Decisão:** contêineres (`containers.yaml`) ficam num ponto do mapa; clicar perto abre a lista. Pegar de um contêiner com dono dispara o ato `roubo` — que, como todo ato (D-042), só pesa para quem estiver a até 10 m, acordado e à vista. O dono não descobre depois sozinho.
- **Motivo:** RF-204 diz "se testemunhado"; descoberta posterior seria regra nova sem pedido.

## D-052 — Reputação é a média das opiniões de quem é da comunidade
- **Data:** 2026-11-11
- **Decisão:** NPC ganha o campo `faction` (hoje `pedra_mansa` e `posto`). A reputação numa comunidade é a média das opiniões dos membros presentes; condição `{reputation: {faction, min, max}}`. A taverna não vende para quem tem reputação abaixo de −25 em Pedra-Mansa; os trabalhos não são oferecidos por quem tem opinião abaixo de −20.
- **Motivo:** RF-280 pede reputação derivada, não onisciente; como cada opinião só muda pelo que o NPC viu ou ouviu (RF-281), a média herda isso sem estado novo.

## D-053 — Mochila e ficha param o relógio; o comércio também
- **Data:** 2026-11-11
- **Decisão:** com o comércio ou um contêiner aberto, a simulação não avança (como no diálogo). Com a mochila (I) ou a ficha (C) abertas, o cliente aplica os comandos por `Simulation.stepPaused()`, que não avança o relógio. Comer e trocar de roupa valem a qualquer hora.
- **Motivo:** RF-324 (o relógio pausa em menus e no inventário). Os comandos continuam no registro, então a partida segue reexecutável.

## D-054 — Habilidades: curva 1,6 e o que treina cada uma
- **Data:** 2026-11-11
- **Decisão:** ganho = base × (1 − valor/100)^1,6. Ofício e Vigor sobem nos trabalhos (por hora), Comércio a cada compra e venda, Observação ao escutar uma conversa alheia até o fim (e cada ponto aumenta a distância de escuta em 6 cm, RF-184), Lábia ao usar uma fala com condição `skill` (que aparece com o rótulo da habilidade). Luta fica para o M6. Valores iniciais vêm da origem.
- **Motivo:** RF-180–182; habilidade sobe pelo que se faz, sem pontos para distribuir. Em 10 dias de trabalho, Ofício vai de 20 a ~39.

## D-055 — Origem já é um arquivo de dados
- **Data:** 2026-11-11
- **Decisão:** `content/origins/pedra_mansa.yaml` existe desde o M5, com dinheiro (8), itens, equipamento e habilidades iniciais. Local inicial, relações e conhecimentos entram no M7.
- **Motivo:** o personagem precisava começar com alguma coisa, e pôr isso em código seria trabalho jogado fora (PRD 8.4: origem é pacote de dados).

## D-056 — Save na versão 4, sem migração da 3
- **Data:** 2026-11-11
- **Decisão:** o M5 acrescentou dinheiro, mochila, equipamento, habilidades, fome, trabalhos do dia, modificadores de preço, comerciantes e contêineres. `SCHEMA_VERSION` = 4; saves da versão 3 são recusados com mensagem clara.
- **Motivo:** o mesmo da D-035/D-044. Um save antigo começaria sem nada no bolso e sem habilidades.

## D-057 — Combate: números, golpe anunciado e esquiva
- **Data:** 2026-11-11
- **Decisão:** combate em tempo real na `core-sim` (classe `Combat`), só na área carregada. Vida = 100 + 0,5 × Vigor; fôlego idem. Golpe custa 10 de fôlego, esquiva 22 (2,6 m em 0,3 s, sem levar dano), golpe pesado 30 (× 2,2, recarga 6 s), empurrão 20 (2,5 m para trás e 1,4 s atordoado, recarga 8 s). O fôlego volta 24/s depois de 0,7 s sem esforço; faminto, pela metade. Chance de acertar = 0,72 + (Luta − Luta do alvo)/200; dano = arma × (1 + Luta/100) − proteção. O inimigo **anuncia** o golpe (`windup`, a barra dele acende) e só acerta se o jogador ainda estiver ao alcance e não estiver esquivando. Luta sobe a cada golpe que acerta e a cada inimigo abatido. A vida volta 3 a cada 10 minutos de jogo fora de combate; o unguento cura 20 (stat `cura`).
- **Motivo:** PRD 7.3 pede "preparação importa, reflexo não". O aviso do golpe dá tempo de sobra para esquivar; o que decide é chegar descansado, armado, vestido e com luz.
- **Controles:** clique no inimigo ataca, segurar continua (RF-220); Q golpe pesado, E empurrão, Shift esquiva (na direção do WASD, ou para trás), R render-se. Espaço já pausava o jogo (RF-226).
- **Ajustável:** constantes no topo de `Combat`; inimigos em `content/enemies.yaml`.

## D-058 — Inimigos só existem na área carregada
- **Data:** 2026-11-11
- **Decisão:** inimigos vivem em `World.enemies` enquanto o jogador está na área; ao sair, somem. Encontros (`encounters.yaml`) são sorteados ao chegar à área e a cada hora nela, inclusive dormindo ou esperando — e aí o ataque interrompe o descanso (RF-323). Cada encontro tem condição, chance e intervalo mínimo. Efeito `{encounter: id}` força um (RF-102, "iniciar combate").
- **Motivo:** SPEC 3.2 já põe o combate na escala detalhada. Simular lobos fora de cena não muda nada que o jogador possa perceber no MVP.
- **Alternativa descartada:** inimigos persistentes por área — estado e regras novas sem ganho visível.

## D-059 — Derrota não letal: 4 a 8 horas, roubado, achado por alguém
- **Data:** 2026-11-11
- **Decisão:** vida zero fora de área ou inimigo letal = desmaio. Se havia saqueador na luta, levam 60% do dinheiro e até 2 itens da mochila (os mais valiosos, nunca o que está no corpo). O personagem acorda 4 a 8 horas depois (sorteado), no ponto `wakeAt` da área, com 30% da vida; o mundo andou nesse meio-tempo, como num sono. O NPC `finder` da área (se presente) fica sabendo (fato `jogador_achado_desacordado`) e lembra (`socorreu`) — o comerciante do Posto comenta. Sem saqueador (lobo), ninguém rouba.
- **Motivo:** RF-340 e AT-14 ("acordar horas depois, roubado, com o mundo avançado"). O "achado por alguém" dá consequência social sem punir mais.

## D-060 — Morte: área letal inteira, tela com o mundo e carregar
- **Data:** 2026-11-11
- **Decisão:** a estrutura enterrada é uma área `lethal`; o vulto também é `lethal`. Morrendo, o mundo para (a simulação não aceita mais nada), e a tela de morte mostra o epílogo como estaria agora ("o que aconteceu com o mundo", RF-341) e os saves que existem (rápido e automáticos) para carregar. Morto não salva.
- **Motivo:** o PRD quer a morte rara e explícita. Uma área letal inteira é a regra mais legível: o jogador sabe que desce por conta própria.
- **Alternativa descartada:** só o fundo da câmara letal — exigiria zonas dentro da área, que o MVP não tem.

## D-061 — Fuga e rendição valem para os dois lados
- **Data:** 2026-11-11
- **Decisão:** inimigo com pouca vida (`flee`) foge; se for humano, pode se render (`surrender`). Rendido, o jogador decide numa folha: poupar, tomar o que ele leva, ou acabar com ele (ato `execucao`: −50 para quem viu, −20 para quem ouviu). O jogador também pode se render (R): saqueadores levam 60% do dinheiro e vão embora; lobo e vulto não aceitam. Fugir é correr: longe de casa (`leash`) ou do jogador, o inimigo desiste e volta.
- **Motivo:** RF-224 e PRD 7.3 (poupar, roubar, ameaçar). Render-se e fugir são o "caminho pacífico" de um combate.

## D-062 — Escuridão e luz também valem na simulação
- **Data:** 2026-11-11
- **Decisão:** área `dark` (a estrutura) tem raio de luz de 1,5 m; à noite (20 h–5 h), 4,5 m; cada ponto de `luz` equipado soma 0,75 m (lamparina: +4,5). No escuro sem luz, o jogador acerta 20% menos. O vulto teme a lamparina: dentro do raio dela fica mais lento, golpeia 2,5× menos, apanha 50% mais e causa 30% menos dano. O cliente desenha o mesmo raio, e só se mira em inimigo dentro dele.
- **Motivo:** RF-008 e "preparação importa": descer sem lamparina é possível, mas é mais perigoso. A luz deixa de ser só enfeite.

## D-063 — Q-07: o que há na estrutura enterrada (proposta, a aprovar)
- **Data:** 2026-11-11
- **Decisão provisória:** uma sala sob o buraco, um corredor com fibras petrificadas saindo das paredes (parecem raiz, são pedra), um nicho e uma câmara com uma laje riscada. No nicho: lascas de fibra mornas e uma placa com marcas que se repetem em grupos de nove. Na câmara mora o **vulto**: fibra escura e terra que se move no escuro, sem rosto, que recua da lamparina; ao perceber alguém, ouve-se "um som de voz, longe, chamando alguém por um nome que não é o seu" (o "eco"). Nada se explica; ninguém no Capítulo I sabe o que é. Camada V1: só "há algo sob a terra".
- **Motivo:** PRD 6 e A3 pedem área curta, luz limitada, algum perigo, objetos, fragmentos e um eco inexplicável, coerentes com a Sutura (lore: rede de fibras orgânico-minerais) sem confirmá-la. Os nove remetem de longe à Concordata dos Nove — pista, não fato.
- **Pendente:** aprovação do diretor (Q-07). Tudo está em dados (`enemies.yaml`, `items.yaml`, `containers.yaml`, mapa gerado), troca-se sem código. A aparição durante um trabalho e a reação de Avel são A3, no M7.

## D-064 — Saídas de área por ponto; a estrutura se alcança pela área de teste até o M7
- **Data:** 2026-11-11
- **Decisão:** `areas.yaml` ganha `exits`: andar até o ponto leva à outra área (sem clique extra, como uma porta). A área de teste tem a boca do buraco (`buraco`) e a estrutura tem a escada de volta. A área de teste segue fazendo as vezes da estrada (encontros com lobos de noite e saqueadores no fim da tarde) até o mapa da estrada no M7.
- **Motivo:** SPEC 4.7 previa `triggers` de transição; um ponto com raio dá o mesmo resultado com o que já existe no mapa.

## D-065 — Agressão a morador é um empurrão, não uma luta
- **Data:** 2026-11-11
- **Decisão:** Ctrl + clique num NPC = empurrão (ato `agressao`, −45 para quem viu, inclusive o empurrado). NPCs não têm vida nem revidam no MVP.
- **Motivo:** o PROGRESS do M5 prometia agressão no M6; matar moradores mexeria em arcos e agendas de um jeito que o MVP não precisa (P10). Fica a consequência social, que é o que o PRD pede (RF-224, RF-281).

## D-066 — Save na versão 5, com a primeira migração
- **Data:** 2026-11-11
- **Decisão:** o M6 acrescenta o bloco `combat` (vida, fôlego, inimigos, recargas, encontros, morte). `SCHEMA_VERSION` = 5. Saves da versão 4 **são migrados**: entram com vida e fôlego cheios e ninguém por perto. Versões anteriores à 4 continuam recusadas.
- **Motivo:** RF-363 pede migração ou recusa; aqui a migração é trivial e preserva os saves de quem testou o M5.

## D-067 — Elenco do Capítulo I e mapa da região (M7)
- **Data:** 2026-11-12
- **Decisão:** 22 NPCs nomeados (8 de camada A: Avel, Nalia, Tomé, Odila, Oren, Aurel Dask, Sena Brask, Ibbo) e 2 figurantes. Doran, o ferreiro, continua separado de Avel: Avel tem a oficina de ferramentas e mecanismos (lore), Doran tem a forja e é quem propõe cortar a árvore no A1. Região gerada por código (`gradlew generateRegion`): Pedra-Mansa com 15 construções, cemitério, pomar, lavouras com divisa; a estrada com o Posto da Encruzilhada numa área só; 4 interiores. Nomes novos no glossário, todos provisórios.
- **Motivo:** PRD 6.3, 9.1 e 13.2. Gerar os mapas por código mantém tudo editável no Tiled e reproduzível.
- **Alternativa descartada:** fundir Doran em Avel — perderia o terceiro morador do A1 e um amigo de Avel que conta o que sabe.

## D-068 — Interiores em corte, com luz própria
- **Data:** 2026-11-12
- **Decisão:** cada interior é uma área à parte (D-023), vista em corte: só as paredes de fundo (norte e oeste) são desenhadas, como props de 1 m. `interior: true` em `areas.yaml` dá penumbra quente fixa e lareira acesa a qualquer hora. Porta da casa → ponto de saída; NPCs entram e saem pelas mesmas portas.
- **Motivo:** RF-006 (telhado oculto ao entrar) resolvido pela troca de área; corte é o padrão dos isométricos clássicos e não esconde o jogador.

## D-069 — Q-08: quem é o homem de fora (proposta, a aprovar)
- **Data:** 2026-11-12
- **Decisão provisória:** Oren, que trabalhou perto de Mir e perdeu um filho de quatro anos na evacuação. Disseram que o menino morreu na estrada; ele não acredita e procura "o técnico que saiu na noite do acidente com umas crianças". Carrega uma lista de nomes (um "A." riscado). Nada confirma V2: Mir é "o acidente", o técnico é suspeita, e o próprio protagonista não é o filho dele (a mancha atrás da orelha fica sem resposta).
- **Motivo:** PRD 8.5 (A2) e 8.3 (L2: Avel levou "algumas crianças"). Dá ao estranho um motivo humano, sem vilania, e abre gancho para as outras crianças de Mir (Q-01).
- **Pendente:** aprovação do diretor (alto impacto narrativo).

## D-070 — Save na versão 6, com migração da 5
- **Data:** 2026-11-12
- **Decisão:** as áreas mudaram de nome (`vila_ref` → `vila`, `area_teste` → `estrada`). A migração 5→6 troca os nomes em todo o estado; ao carregar, quem estiver dentro de uma parede (mapa novo) volta ao ponto de chegada. O mundo guarda também o nome do personagem.
- **Motivo:** RF-363; não jogar fora os saves de quem testou o M6.

## D-071 — Áudio provisório por síntese, em WAV
- **Data:** 2026-11-12
- **Decisão:** `gradlew generateAudio` gera música (8 faixas: vila, noite, casa, taverna, estrada, ruína, combate, menu), ambientes por área × período e 26 efeitos por síntese própria (cordas dedilhadas, sinos, flauta, tambor, ruídos filtrados, reverb), em WAV mono 22 kHz (38 MB). O cliente toca por ID do manifesto, com 5 canais e transições.
- **Motivo:** a Dreamina desta conta só faz voz (TTS), não música; não há ffmpeg nem codificador OGG maduro em Java no projeto. Síntese própria não tem problema de licença e é reproduzível.
- **Alternativa descartada:** música CC0 baixada da internet — licença a conferir item por item; fica como opção para o M8 (troca-se o arquivo mantendo o ID). PRD RF-422 pede OGG: a conversão é só trocar os arquivos.

## D-072 — Portas: clique só entra se o destino era a porta
- **Data:** 2026-11-12
- **Decisão:** seguindo um caminho de clique, a saída só leva para outra área se o destino do clique estava na porta; andando pelo teclado, encostar basta. Portas e passagens aparecem sob o cursor ("Entrar: A taverna"). Saídas podem ter condição (o buraco do campo só existe depois que a terra cede).
- **Motivo:** caminhos que passavam rente a uma porta faziam o jogador entrar sem querer.

## D-073 — A2: desfechos e limites (proposta, a aprovar)
- **Data:** 2026-11-12
- **Decisão:** desfechos `confessa` (leve: Avel conta que trabalhou em Mir e saiu de lá com a criança, e diz o nome Iria; exige opinião ≥ 40, papéis lidos e a pergunta na fase da comitiva ou da carta), `encontrado` (o homem de fora acha Avel; padrão sorteado), `partiu` (Avel vai embora e deixa um bilhete; padrão sorteado; a oficina passa ao aprendiz) e `averiguacao` (trágico: só se o jogador contar ao registrador de onde Avel veio — ato `delatou`). Papéis no baú de Avel (registro com nome raspado, carta assinada por Iria, desenho com as marcas em grupos de nove).
- **Motivo:** PRD 8.5 e o limite de revelação: Avel nunca diz "não sou seu tio" (L3 fica como suspeita); Iria é um nome.

## D-074 — A3: a vala, o buraco e quem o tapa
- **Data:** 2026-11-12
- **Decisão:** a terra cede no campo de Bento na segunda vala aberta (trabalho `vala_campo`) ou por volta do dia 7. Avel vai olhar e diz que não reconhece as marcas ("rápido demais"). Desfechos, nenhum trágico: `tapado` (padrão), `registrado` (se a comitiva estiver no vilarejo) e `mostrado` (leve: o jogador desceu e mostrou o que achou a alguém). O eco da estrutura vira fato para quem desce.
- **Motivo:** PRD 8.5 (A3): surge durante um trabalho, Avel reconhece e evita explicar, não explica nada.

## D-075 — Menus, opções e saves com miniatura
- **Data:** 2026-11-12
- **Decisão:** o jogo abre no menu principal (ilustração da vila); `--area`, `--seed`, `--cmd` ou `--screenshot` pulam o menu (desenvolvimento). Novo jogo: origem (só a I), nome, ritmo. Três slots manuais, o rápido e três automáticos, cada um com miniatura. Opções gravadas em `%APPDATA%\Etrava\opcoes.json`. Esc no jogo abre a pausa (antes fechava o jogo).
- **Motivo:** PRD 10.2 e RF-383. "Tempo jogado" no slot ainda não existe (fica para o M8).

## D-076 — Documentos não se gastam; contêineres com condição
- **Data:** 2026-11-12
- **Decisão:** item de categoria `documento` (ou com `text`) abre uma folha para ler e continua na mochila; o caderno ganhou a aba Documentos. Contêineres podem ter `when` (as cinzas da lareira só têm o canto da carta depois que ela chega) e `restockDays: 0` (nunca repõe).
- **Motivo:** RF-124; documentos precisavam ser relidos e aparecer na hora certa.

## D-077 — Fonte própria: Alegreya, gerada no tamanho exato
- **Data:** 2026-11-12
- **Decisão:** a interface usa a Alegreya (texto) e a Alegreya SC Bold (nome do jogo), SIL Open Font License 1.1, em `assets/fontes/` e no manifesto (`fonte.texto`, `fonte.titulo`). O `gdx-freetype` gera a fonte em 19 px × o tamanho de texto das opções; ao mudar o tamanho, as telas são refeitas com a fonte nova. Texto solto sobre o cenário (relógio, avisos, balões) leva uma sombra de 1 px. Se o arquivo faltar, entra a fonte embutida do libGDX (RF-421).
- **Motivo:** a fonte embutida esticada borrava no texto grande (RNF-040) e tinha cara de protótipo; uma serifada de livro combina com "papel e tinta" (PRD 10.1) e lê bem em português.
- **Alternativa descartada:** fonte em pixel — combina com o cenário, mas cansa em texto corrido e acentua mal em 16 px; fonte única em tamanho máximo, reduzida — fica mole no tamanho normal.

## D-078 — Golpes animados e lobo redesenhado
- **Data:** 2026-11-12
- **Decisão:** as folhas de personagem ganham a animação `attack` (4 quadros: recua, ergue, desce, termina). O inimigo usa os dois primeiros enquanto anuncia o golpe (dá para ler e esquivar) e os dois últimos quando ele sai; o do jogador passa inteiro depois do clique. O lobo tem um bote no lugar, quadro mais largo (44 px de arte; de lado ele vazava para o quadro vizinho), cabeça baixa, orelhas, focinho claro e olhos âmbar. Sem arma desenhada na mão.
- **Motivo:** pendência do M6 (combate sem animação; lobo de frente era uma mancha). A animação é só apresentação: o núcleo não mudou.

## D-079 — Além da borda do mapa: chão que escurece e mato
- **Data:** 2026-11-12
- **Decisão:** nas áreas abertas o cliente desenha 14 tiles além da borda, repetindo o terreno da borda (a estrada segue), escurecendo até sumir, com árvores cada vez mais juntas. Não se anda ali. Interiores e a estrutura enterrada continuam acabando onde acabam.
- **Motivo:** perto da borda (o Posto fica a 8 m dela) a câmera mostrava o vazio preto. É desenho, não mapa: nada muda em `content/areas`.
- **Alternativa descartada:** prender a câmera dentro do mapa — em isométrico a área visível é um losango, e o jogador deixaria de ficar no centro justamente no Posto.

## D-080 — Áudio em OGG Vorbis
- **Data:** 2026-11-12
- **Decisão:** `gradlew generateAudio` continua sintetizando em WAV e, em seguida, `encodeAudio` chama `tools/scripts/wav2ogg.py` (Python + módulo `soundfile`), que grava OGG mono 22 kHz e apaga os WAV: 37 MB → 5 MB. O manifesto aponta para `.ogg`; se o `.ogg` faltar e houver o `.wav` de mesmo nome, o cliente toca o WAV. O repositório guarda os OGG — Python só é preciso para regenerar o som.
- **Motivo:** RF-422 pede OGG; o ZIP do jogo fica em 51 MB. Não há codificador Vorbis consolidado em Java puro.
- **Ressalva:** é a única ferramenta fora do Gradle no projeto (RNF-006). Não entra em compilar, testar nem rodar.

## D-081 — Ritmo do capítulo: prazos redistribuídos; o contemplativo estica o capítulo
- **Data:** 2026-11-12
- **Decisão:** medido em 20 sementes sem o jogador, tudo fechava até o dia 18–22 e os dias 22–30 ficavam vazios, com seis desfechos entre os dias 9 e 12. Prazos novos (só dados): comitiva chega no dia ~8–9 (antes 7), a terra cede no dia ~10–12 (antes 8), a briga da taverna fecha no dia ~18 (13), o ataque ao Posto no dia ~19 (11), A3 no dia ~19 (14), A2 no dia ~21 (16), A1 no dia ~23 (18); as notícias de fora se espalham até o dia ~27. Sal, pomar, ferrovia e festa ficam onde estavam, para o começo não esvaziar. No ritmo Contemplativo o capítulo passa a durar 60 dias: antes acabava no dia 30 com metade dos arcos em aberto (defeito).
- **Motivo:** R4/R5 do PRD (mundo independente que vira tédio; jogador que perde tudo e acha o jogo vazio). Agora o último acontecimento cai entre os dias 24 e 29.
- **A conferir pelo diretor:** se o meio do capítulo (dias 13–17) não ficou parado demais para quem não investiga.

## D-082 — Medição, jogador automático e pasta de usuário isolada
- **Data:** 2026-11-12
- **Decisão:** `--bench=S` mede o desempenho sem V-Sync e grava o resultado no log (AT-17); `--bot=S` põe um jogador automático a fazer de tudo por S segundos (resistência); `--hidden` esconde a janela; `--vel=N` acelera o tempo de jogo. A variável `ETRAVA_USERDIR` (ou `-Detrava.userdir`) manda saves, opções e logs para outra pasta — é como os testes rodam sem tocar nos saves de quem joga. `gradlew at16` automatiza o AT-16. `ChaosTest` faz o equivalente sem janela, no núcleo.
- **Motivo:** PRD 16 (definição de pronto) e R6. O jogador automático não substitui a sessão humana de 3 h: ele acha queda e travamento, não acha jogo chato.

## D-083 — Miúdos do polimento
- **Data:** 2026-11-12
- **Decisão:** (a) tempo de jogo real contado pelo cliente e gravado só no cabeçalho do save (`playedSeconds`), fora do estado — a simulação continua sem relógio de parede (RNF-013); saves antigos mostram zero. (b) Inimigos se afastam quando encostam (0,75 m), sem entrar em parede. (c) Ícones de item de 20 px de arte, por código, na mochila, no comércio e nos contêineres. (d) As teclas de luta só aparecem no HUD com inimigo na área; as barras somem na conversa e no comércio. (e) Documento na mochila diz "[ler]". (f) Os testes do Gradle declaram `content/` como entrada: antes, mudar um dado não fazia os testes rodarem de novo.
- **Motivo:** pendências listadas no fim do M5–M7.

## D-084 — Fase V: revisão visual, com marcos V0–V8
- **Data:** 2026-11-12
- **Decisão:** a pedido do diretor, abre-se a Fase V (revisão visual do jogo inteiro, sem mudar a identidade): V0 correções e ferramentas, V1 pipeline e portão visual, V2 gente, V3 criaturas e combate, V4 natureza e terreno, V5 arquitetura e exteriores, V6 interiores, objetos e itens, V7 interfaces, V8 acabamento. Plano, especificação e um documento por marco em `docs/visual/`. Mesmas paradas do MVP: fim de cada marco e portão visual no V1 antes de produção em massa. A simulação, o conteúdo e os IDs de asset não mudam.
- **Motivo:** pedido do diretor de 12/11 ("isso tudo de uma vez não; planeja os passos e escreva os documentos para cada etapa").
- **Observação:** as pendências humanas do M8 (som, sessão de 3 h, AT-15/17/18, termos da Dreamina) continuam abertas e não bloqueiam a Fase V. O AT-15 passa a ser coberto pelo VT-14.

## D-085 — Blender 5.3 como ferramenta principal de arte, fora do build
- **Data:** 2026-11-12
- **Decisão:** a arte passa a ser produzida no Blender 5.3 em linha de comando (`blender -b --factory-startup -P tools/blender/entrada.py`), com modelos, animações e câmera descritos em scripts Python e fichas YAML versionados em `tools/blender/`. Um pixelizador próprio (Java, em `tools`) transforma os passes do render em pixel art na paleta. Os PNG e JSON gerados ficam no repositório. Compilar e rodar o jogo continua sem Blender (RNF-006, como o Python do D-080). O MCP do Blender serve só para exploração interativa; nunca é fonte de verdade. Revoga a frase "Sem Blender (RNF-006)" da `SPEC.md` §7.3.
- **Motivo:** o gerador por código (D-025) chegou ao limite (bonecos de cilindro, árvores de elipses, telhado de uma face). Pré-renderizar 3D é o caminho previsto desde o D-019 e garante consistência entre direções e quadros; o diretor liberou o Blender explicitamente.
- **Alternativa descartada:** continuar desenhando por código em Java (teto baixo de qualidade); sprites direto da IA (não mantém a mesma pessoa em 8 direções); filtro de pixel sobre render (cara de 3D reduzido — por isso o pixelizador por material e rampa).

## D-086 — Densidade de pixel dobrada (aprovada no portão V1)
- **Data:** 2026-11-12
- **Decisão provisória:** um pixel de arte passa a valer 2×2 pixels de mundo (era 4×4): tile de 64×32 px de arte, 28 px por metro de altura, gente adulta com ~48 px, quadro de 64×80. As medidas de mundo não mudam (mapas, colisões, cliques, luzes no mesmo lugar). Zoom inteiro de 1 a 4; a 1280×720 a escala 1 mostra a mesma área que a escala 2 de hoje. Durante a transição, a arte antiga é desenhada ampliada 2×.
- **Motivo:** com 24 px de altura não há rosto, roupa nem arma legíveis; 48 px é o nível dos isométricos de referência e ainda é pixel art (72 px já começaria a parecer render reduzido e multiplicaria memória e quadros).
- **Pendente:** aprovação do diretor no portão V1 (VT-13).
- **V1 (2026-11-12):** implementada. `ART_SCALE = 2`; cada entrada do manifesto diz quantos px de mundo vale o seu pixel (`scale`; sem o campo, 4 — a arte do M8 aparece ampliada 2×). Câmera: escala 1 a 720p e 2 a 1080p ou mais. Gente nova: ~48 px de altura (quadro recortado de 52×62). Continua pendente do portão.
- **Portão V1 (2026-11-12):** aprovada ("com 48 px está bom"). O diretor perguntou por que não mais. Resposta registrada: o mundo tem 128 px de mundo por tile e a arte precisa de um número inteiro de px de mundo por pixel de arte, então os próximos passos possíveis são 4 px (M8, 24 px de gente), 2 px (hoje, ~48 px) e 1 px (~96 px de gente). 96 px custaria 4× a memória e o tempo de render de toda folha, pediria mais quadros por animação para não parecer travado e já é o território do render reduzido (Diablo II), não de pixel art; e cada passo de densidade fecha a vista (a 720p, 96 px mostrariam um quarto da área de hoje no zoom 1), o contrário da vista mais aberta que o diretor pediu na mesma resposta. Fica 2.

## D-087 — Papel da Dreamina na Fase V
- **Data:** 2026-11-12
- **Decisão:** a Dreamina gera referências (pranchas de personagem, espécies, arquitetura), texturas de material e materiais de interface. Nunca o sprite final. Toda textura passa por um funil (repetível, reduzida, dessaturada) e entra no render só como variação de valor; a cor final sai da rampa da paleta. Teto de créditos por pedido; gasto relatado em cada parada; aviso antes de lote acima de 500 créditos. Estimativa da fase: ~3.500.
- **Motivo:** STYLE §4 ("nada pode ter cara de feito por IA") e o limite já conhecido: a IA não mantém ângulo nem identidade entre imagens.

## D-088 — Zoom que travava: a roda vai para a lista sob o cursor
- **Data:** 2026-11-12
- **Causa confirmada:** o `ScrollPane` do libGDX 1.14.2 chama `event.cancel()` no início do seu `scrolled` — consome toda roda que recebe, mesmo invisível e mesmo sem ter o que rolar (conferido no bytecode). O `Stage` entrega a roda ao "foco de rolagem"; a mochila, o caderno e o epílogo davam esse foco à sua lista ao abrir e, ao fechar, só se escondiam (`setVisible(false)`). A lista invisível seguia engolindo a roda, e o `GameInput` (último no `InputMultiplexer`) nunca recebia o zoom — até o painel ser reconstruído por outro motivo, o que explica o "às vezes". Reproduzido em `UiStageTest` (teste do `Stage` comum) e de ponta a ponta: com o código antigo, `gradlew vt01` falha no primeiro minuto.
- **Decisão:** `UiStage` (subclasse de `Stage`) para a interface, o menu e o console: a roda vai para o `ScrollPane` mais interno **sob o cursor** que tenha o que rolar; se não houver, o Stage não consome e a roda segue para a câmera. Ninguém mais chama `setScrollFocus`. A câmera acumula roda fracionária (touchpad) até um passo. O jogador automático ganhou `--paineis` e a tarefa `gradlew vt01` (411 verificações, 0 falhas).
- **Alternativa descartada:** limpar o foco em cada lugar que esconde painel — conserta os casos de hoje e deixa a armadilha armada para o próximo painel.

## D-089 — Modo de depuração: painel técnico só com F3
- **Data:** 2026-11-12
- **Decisão:** o modo de depuração liga com `--debug`, `ETRAVA_DEBUG=1` ou `-Detrava.dev=true` (o `gradlew run` liga; o pacote de release não). Mesmo ligado, o painel técnico (FPS, posição, semente, velocidade, zoom) começa escondido: F3 mostra e esconde. F1 abre o console só no modo de depuração; fora dele, F1 e F3 não fazem nada. Classe `DebugMode`, testada em `DebugModeTest` (VT-02).
- **Motivo:** o diretor joga pelo IntelliJ (`gradlew run`), que liga o modo dev; por isso via FPS e semente o tempo todo.

## D-090 — Personagens visíveis: luz de presença, camisa de linho e o VT-03 revisto
- **Data:** 2026-11-12
- **Causa (medida):** na grade do VT-03 (vila, Posto, oficina, taverna × 8 horas × 4 zooms, 112 medidas), 50 falhavam. O buffer de luz multiplica o personagem como chão: ao amanhecer, ao entardecer, à noite e dentro de casa ele afunda junto com o piso. E de dia o jogador vestia túnica `#7B6A45`, quase o tom da grama e da terra. O buffer de luz acompanha o zoom (não era defeito de câmera).
- **Decisão:** (a) **luz de presença**: um passe de máscara (silhuetas dos personagens, com o que está na frente deles em preto) entra no buffer de luz por `max(luz, ambiente × actor)`, teto 0,88. `actor` por hora em `daynight.yaml`: 1 de dia, 1,2 às 18h30, 1,3 às 6h, 1,6 às 19h30, 1,5 à noite; 1,25 nos interiores; nada na área escura (lá enxergar é a lamparina, RF-008). O reforço tem a cor do céu: à noite é azulado, e a noite continua noite. (b) O jogador passa a vestir linho claro (`#B9A888`) — o item inicial dele já é a "Camisa de linho". (c) **Critério do VT-03 revisto:** a razão de luminâncias médias reprovava o jogador de camisa clara e contorno escuro (claro e escuro se anulam na média) e aprovava a figura toda escura no chão escuro. Novo critério: pelo menos 60 % dos pixels do jogador diferem da média do chão em volta por 0,12 ou mais. Antes: mínimo 0,42 e 50 falhas; depois: mínimo 0,66, 0 falhas.
- **Alternativa descartada:** clarear a noite inteira (perde a atmosfera que funciona); contorno claro em volta do personagem (efeito de interface, não de luz); o critério antigo do PLANO (media o que não se vê).
- **A conferir pelo diretor:** se a camisa clara à noite ficou "acesa" demais (`actor` noturno é um número só em `daynight.yaml`).

## D-091 — Corpo humano: kit próprio (confirmado pelo spike do MPFB2)
- **Data:** 2026-11-12
- **Decisão:** o corpo de gente sai de um kit próprio em `tools/blender/kit_humano/`: esqueleto padrão de vazios com nomes fixos (`raiz`, `quadril`, `tronco`, `cabeca`, `braco_e`… `pe_d`) e peças rígidas arredondadas (tubos e esferas subdivididos), roupa por peça, cada peça com a sua rampa. Proporção estilizada: cabeça ~1/6 da altura, pernas um pouco curtas, membros grossos.
- **Motivo:** a 48 px de altura, com a correção vertical da câmera (28/39), o que lê é silhueta e massa; peças rígidas não têm surpresa de peso e qualquer ciclo serve em qualquer corpo. O resultado passou no VT-03 e lê rosto, roupa e ofício (folhas em `docs/capturas/v1/`).
- **Spike do MPFB2 não feito:** a instalação da extensão (download de extensions.blender.org, numa pasta isolada) foi bloqueada pela permissão do ambiente desta sessão. Se o diretor liberar, o spike roda no começo do V2, com o mesmo pixelizador e a mesma pose, e esta decisão é revista.
- **Alternativa descartada (por ora):** malha única com pesos (skin modifier ou MPFB2): mais orgânica, mas a 48 px a diferença some e o custo de pesos e roupas é alto.
- **Spike do MPFB2 (2026-11-12, liberado pelo diretor):** extensão MPFB instalada em `build/blender-ext` (fora das preferências do usuário; `RenderArt` passa `BLENDER_USER_RESOURCES` só para trabalhos com `spike: true`). Tarefa `tarefas/spike_mpfb.py`, YAML `tools/blender/spike/mpfb_teste.yaml` (só roda com `-Pso=mpfb_teste`, não entra no manifesto). Corpo padrão do MPFB, mesma câmera, luz, pixelizador e rampas do aprendiz, roupa pintada por faixa. Resultado em `docs/capturas/v1/spike_mpfb.png`: a proporção realista deixa a cabeça pequena e o rosto some a 48 px; o rig (mais de 160 ossos, rolagens próprias) deforma ombro e braço já na pose parada, então cada ciclo pediria acerto de pesos; roupa de verdade exige pacotes de assets à parte. O kit próprio lê melhor e anima sem surpresa. **Decisão: kit próprio.** O MPFB fica instalado para servir de referência de proporção, se preciso.

## D-092 — Onde mora a arte nova
- **Data:** 2026-11-12
- **Decisão:** PNG e JSON gerados em `assets/arte/<personagens|natureza|construcoes|chao|decoracao>/`, manifesto gerado em `assets/manifest/arte.yaml` (prioridade sobre `provisorio.yaml`, mesmo ID — RF-423). Campos novos no manifesto: `scale`, `variants`, `meta`, `role`, `frames`, `fps` e `stride` nas animações.
- **Motivo:** `gradlew generateArt` reescreve os arquivos de `assets/personagens`, `assets/props`… — se a arte nova morasse lá, uma regeneração da arte provisória a apagaria. Pastas separadas também deixam claro o que já foi refeito (VT-06 no V8).

## D-093 — Passes por troca de material, sol calibrado e sombra no sprite
- **Data:** 2026-11-12
- **Decisão:** cada quadro é renderizado duas vezes no Cycles (CPU, semente fixa, filtro de 0,01 px — sem antisserrilhado), trocando os nós de todos os materiais: passe "a" só de emissão (índice, profundidade, emissivo) e passe "b" (luz direta com sombra no vermelho, oclusão no verde, detalhe da textura no azul). Sem compositor nem AOV. O sol foi calibrado (energia 1/0,3654) para o passe de luz valer exatamente N·L. Direção do sol: horizontal (-0,55, -0,85), elevação 58° — face sudoeste clara, sudeste na sombra, sombra projetada à direita, como no M8. Objetos parados (árvores, casas) fotografam junto um chão que só recebe sombra; a sombra vira preto translúcido no próprio sprite.
- **Motivo:** a API de compositor e de saída de arquivo mudou no Blender 5; a troca de material usa só o básico e é determinística. Índice misturado numa aresta (amostra caindo exatamente sobre ela) conta como vazio no voto.
- **Tempo:** personagem de 192 quadros ≈ 50–90 s; árvore com 2 variantes × 8 quadros ≈ 4 min; casa ≈ 15 s; tudo em paralelo (6 processos). A fatia inteira do zero: ~7 min.

## D-094 — Chão: textura de mundo e máscara de sangria
- **Data:** 2026-11-12
- **Decisão:** cada terreno novo é uma textura de 512×256 px de arte, periódica, renderizada de um plano com a textura do material (escala que divide o período de 8 m) e desenhada **alinhada ao mundo** por um shader; cada tile a mostra através de uma máscara (losango + sangria irregular em blocos de 2 px, 8 variantes). O terreno de prioridade maior é desenhado depois e cobre o vizinho; um anel de 1 px mais escuro marca a divisa. Duas passadas por terreno (anel, depois miolo) para o anel não aparecer entre tiles do mesmo terreno.
- **Motivo:** dá a borda irregular sem os 16 casos por par de terrenos da SPEC §7.2 (que multiplicam arte e código) e acaba com a costura entre tiles.
- **Alternativa descartada:** 16 máscaras por par de terrenos (mais arte, mesmo resultado visual); tiles com variação por tile (costura visível).

## D-095 — Andar pela distância
- **Data:** 2026-11-12
- **Decisão:** nas folhas novas, o quadro de `andar` e `correr` sai da distância percorrida dividida pela passada (`stride`) e não do relógio; acima de 2,4 m/s o personagem corre. O jogador anda a 3,5 m/s (`Simulation.WALK_SPEED`), então usa `correr`; os NPCs passeiam a 1,5 m/s e usam `andar`. `parado` segue o relógio.
- **Motivo:** o pé de apoio fica parado no chão em qualquer velocidade (VT-15), inclusive com carga demais (60 %).

## D-096 — Âncora no canto do pixel
- **Data:** 2026-11-12
- **Decisão:** a origem do objeto cai no canto superior esquerdo do pixel da âncora, não no centro (a SPEC dizia centro).
- **Motivo:** é o ponto que o cliente já usa (`left = sx − anchorX × px`); com o centro, tudo sairia meio pixel deslocado. Conferido pelo teste do cubo (`gradlew blenderTeste`: 64×60 px exatos).

## D-097 — Zoom fracionário fica para depois do portão
- **Data:** 2026-11-12
- **Decisão:** a tarefa 8 do V1 (buffer na escala de arte + sharp-bilinear, passos 1,5 e 2,5) não foi feita. O zoom continua inteiro (1 a 4).
- **Motivo:** é opcional e depende da resposta do diretor à pergunta 3 do portão ("zoom inteiro ou com passos intermediários?"). Se ele quiser, entra no começo do V2.
- **Portão V1:** o diretor aprovou o zoom como está e pediu para afastar mais. Zoom fracionário descartado; entra a vista de longe (D-098).

## D-098 — Árvores refeitas como pixel art e vista de longe (portão V1)
- **Data:** 2026-11-12
- **Pedido do diretor:** as árvores do V1 "pareciam forçadas, sem cara de pixel arte, como se renderizassem toda folha"; o zoom afasta pouco; tirar as árvores do meio da praça (escondiam o poço).
- **Decisão (árvores):** a copa deixa de ser ~40 tufos texturizados com ruído e passa a ser 9 massas grandes, cada uma com a borda recortada em cachos (esferas de 4 a 6 px na tela), **sem textura e sem ruído** na folha — a luz em faixas dá a cada cacho o seu realce, como o pixel artista desenha. Tronco num tubo só que afina (sem as raízes em "pata" e sem subdivisão, que arredondava as pontas), com luz sem a sombra da copa (`sem_sombra` no material: o lado do sol fica claro mesmo debaixo da copa). Galhos nunca furam a copa. Vento: a copa balança junta, cada massa com atraso pequeno, amplitude de 1–2 px (antes cada tufo tinha fase própria e cintilava). Quadro menor (264×214 em vez de 400×320).
- **Decisão (praça):** o gerador do mapa ganhou clareiras (raio 6,5 tiles em volta do poço): as árvores continuam sorteadas, só não são plantadas ali, então nenhuma outra árvore muda de lugar. Saíram exatamente as duas do meio da praça.
- **Decisão (zoom):** passo 0 = vista de longe, meio pixel de tela por pixel de arte (o dobro da área do zoom 1). As texturas reduzem com filtro linear (média 2×2) e ampliam sem filtro, então os outros passos não mudam e a vista de longe não pisca.
- **Alternativa descartada:** zoom fracionário (1,5, 2,5) — o diretor achou o zoom bom; o que faltava era afastar.

## D-099 — Atlas dos sprites do mundo
- **Data:** 2026-11-12
- **Causa medida:** cada sprite (árvore, decoração, objeto) era uma textura própria; na ordem de profundidade elas se intercalam e o lote quebra a cada troca: **2.190 chamadas de desenho por quadro** no zoom 1 e 5.566 na vista de longe (`--bench` agora mostra a contagem). Era o "peso" que o diretor sentiu: 223 FPS no zoom 1 (eram 503 no M8) e 90 na vista de longe, na RX 6650 XT; numa GTX 1050 ficaria perto do limite.
- **Decisão:** no início, `Assets.preloadSprites()` empacota cada quadro de cada sprite do manifesto (`PixmapPacker`, páginas de 2048², 2 px de margem) — hoje 65 sprites numa página só. Folhas de personagem e chão continuam como estão.
- **Resultado:** 51 chamadas por quadro e **1.106 FPS** no zoom 1; 178 chamadas e 735 FPS na vista de longe. Capturas iguais às de antes (VT-03 112/112).



## D-100 — Árvores v2: estrutura no Blender, acabamento em pixel e Pixelorama no pipeline
- **Data:** 2026-11-13
- **Pedido do diretor:** as árvores da 2ª rodada melhoraram, mas "ainda parecem várias bolinhas sobrepostas"; quer árvores com cara de pixel art feita à mão, com espécies, idades e caráter, usando o Blender para a forma e o **Pixelorama** para o acabamento. Liberou o Pixelorama para qualquer arte do jogo.
- **Decisão (forma, Blender — `natureza/arvore.py`):**
  - galhos por **colonização do espaço**: pontos espalhados no volume da copa, com a silhueta da espécie e lobos irregulares, puxam os galhos, e a ramificação sai sozinha;
  - raio dos galhos pelo modelo do cano, que também afina com o comprimento;
  - tronco sinuoso com colo e raízes de apoio, tudo em curvas com bisel;
  - tufos de folha só nas pontas: massas deformadas por ruído, com espaçamento que deixa vãos e galho à mostra;
  - a normal da folha mistura a do tufo com a do elipsoide da copa, então a copa acende e escurece como um volume só e os tufos ficam como detalhe.
- **Decisão (acabamento):**
  - o pixelizador ganhou o **pintor de folhagem** (`Folhagem.java`), que carimba cachos de folha desenhados em pixel, de cima para baixo;
  - cada cacho tem um tom só (o da luz onde cai), com luz no alto à esquerda e sombra embaixo; a borda da silhueta sai recortada em folhas, e há um vão escuro sob o tufo da frente;
  - a grade de carimbos fica presa ao tufo (âncora por quadro), então o desenho anda com o vento em vez de cintilar.
- **Decisão (Pixelorama):**
  - os pincéis são um projeto do Pixelorama (`tools/art/pinceis/folhas.pxo`), uma camada por espécie, em cinza por nível;
  - cada folha de árvore sai como projeto em camadas (`tools/art/acabamento/natureza/*.pxo`: sombra, tronco, folhagem, contorno, **retoque**), e a folha final é exportada pelo próprio Pixelorama pela linha de comando;
  - a camada `retoque` é a única que o pipeline preserva: o retoque à mão fica versionado no `.pxo`, que é a fonte, e continua reproduzível (VT-16);
  - sem o Pixelorama instalado, as camadas são compostas em Java (mesmo resultado, conferido pixel a pixel) e o pipeline avisa.
- **Variedade:** 14 variantes, sorteadas pelo hash da posição; mapas, pegadas e colisões não mudaram.

  | Asset | Variantes |
  |---|---|
  | carvalho | jovem, adulto, antigo, torto (com tufos pardos misturados) |
  | bétula | jovem, adulta, dupla, alta (tronco branco com marcas pretas) |
  | macieira | 2, com maçãs na copa e no chão |
  | pereira | 2, copa em ogiva e peras |
  | árvore seca | carvalho seco, partido, bétula seca (sem vento) |
  | toco | 1 |

- **Paleta:** rampas de folha com deslocamento de matiz (sombra fria, luz quente). Só o carvalho trouxe cores novas; a paleta foi de 92 para 99 cores.
- **Desempenho:** o atlas passa a usar página de 4096² quando a placa aceita (todo sprite numa textura só); com 2048² eram 3 páginas e 633 chamadas por quadro. Resultado: 1.091 FPS no zoom 1 (147 chamadas) e 758 FPS na vista de longe (RX 6650 XT, 1280×720).
- **Limite honesto:** a linha de comando do Pixelorama não roda as ferramentas de edição. A limpeza automática (cachos, pixel solto, contorno, paleta) roda no Java; o Pixelorama é onde ficam os pincéis e as camadas e onde se faz o retoque à mão, e é ele que exporta a folha final.
- **Alternativas descartadas:**
  - folha com ruído ou textura: reprovada no portão;
  - mais esferas: dava o efeito "bolinhas";
  - cartões de folha 3D: viram ruído a 48 px;
  - editar o PNG final à mão: se perderia na próxima geração.

## D-101 — Gente melhorada: corpo, animações e acabamento no Pixelorama
- **Data:** 2026-11-13
- **Pedido do diretor:** melhorar o personagem e as animações, usando o Blender e o Pixelorama.
- **Problemas medidos nas folhas do V1:**
  - o rosto tinha 3 px: cabeça de 8 px, e o cabelo, uma bola que cobria até os olhos;
  - o tronco era um caixote;
  - na corrida, os braços ficavam esticados para a frente;
  - no andar, o braço da frente parecia apontar, porque na isométrica ele "deita" nas direções de costas;
  - a passada era larga demais;
  - bota e calça no mesmo marrom.
- **Decisão (Blender, `kit_humano/corpo.py`):**
  - tronco por seções (cintura, peito, ombros) com deltoide;
  - cabeça com queixo e orelhas, maior que a real (`cabeca: 1.25` no aprendiz, `1.2` no Avel);
  - cabelo em calota com linha do cabelo, mais uma franja;
  - pernas mais finas, mãos e pés menores;
  - as botas do aprendiz passaram a couro.
- **Decisão (animações, `anim/ciclos.py`):**
  - truque do pixel artista: a cabeça sobe o queixo para a câmera (`rosto`, 16°; 10° no Avel, que é curvado);
  - **andar:** contrarrotação quadril × ombros, peso de um pé para o outro, cabeça que olha para onde vai, balanço curto e mais para trás, cotovelo que dobra;
  - **correr:** braço a 90° colado ao corpo, mais para trás que para a frente, contrarrotação forte;
  - **parado:** respiração, troca de peso, cabeça que olha em volta, pés um pouco abertos;
  - passada menor (aprendiz 1,15 m, Avel 1,05 m). O jogo avança o quadro por essa mesma passada, então o pé continua plantado.
- **Decisão (Pixelorama):**
  - o acabamento em camadas vale para qualquer folha com `pixelorama: true` no YAML, inclusive com 8 direções;
  - o personagem vira um `.pxo` de 192 quadros (camadas `corpo`, `contorno`, `retoque`), com uma tag por animação e direção;
  - a folha final é exportada pelo Pixelorama e confere pixel a pixel com a composição de referência.
- **Verificação:** 156 testes, validador, vt03 112/112 (o jogador continua o mais claro sobre o chão) e capturas 13/13.
- **Alternativas descartadas:**
  - cabeça do tamanho real: o rosto não lê a 48 px;
  - cabelo como bola deslocada: vira capacete;
  - redesenhar os quadros à mão no Pixelorama: seriam 192 quadros por personagem, que se perderiam a cada nova geração; o caminho é a camada `retoque`.

## D-102 — O rig do diretor vira o kit humano: pele contínua, peito e a corrida dele
- **Data:** 2026-11-13
- **Pedido do diretor:** ele fez a própria versão do aprendiz no Blender (rig orgânico, corrida "V2 com joelhos um pouco mais baixos", pixelizada pelo pipeline) e pediu para pôr no jogo, aplicar ao Avel e aos outros sprites e animações, e apagar a pasta depois.
- **O que o rig dele tinha, medido no `.blend`:**
  - camisa, calça, botas e alça contínuas, deformadas por um esqueleto (as juntas vazias mandam na pose);
  - uma junta `peito` entre o tronco e os ombros;
  - tronco inclinado **para a frente** (+4,5° a +7,5°). No V1, por erro de sinal, eu inclinava para trás;
  - quadril baixo na corrida (−9 a −12 cm);
  - cotovelo dobrado de 34° a 47°;
  - braço que vai mais para trás do que para a frente;
  - nenhum pixel retocado: o ganho veio todo do modelo e da animação.
- **Decisão (forma, `kit_humano/pele.py`):**
  - as peças rígidas de camisa (com barra), calça, botas, alça e avental viram, em repouso, uma malha por grupo;
  - antes de unir, entram esferas de ponte no quadril, no joelho e no tornozelo (sem elas a perna esticada virava "contas");
  - a malha é refeita em voxels (1,1 cm), suavizada, e ganha pesos por distância aos ossos (os dois mais perto), sem nunca cruzar de uma perna para a outra;
  - o avental só segue quadril e coluna, para não se rasgar no passo;
  - os ossos não têm hierarquia: a cada quadro, cada osso copia o movimento da sua junta (`pele.atualizar`);
  - braços, mãos e cabeça continuam rígidos, como no rig dele.
- **Decisão (animação, `anim/ciclos.py`):**
  - junta `peito` no esqueleto;
  - **correr:** são as 8 poses dele, extraídas do `.blend` para `anim/correr_diretor.py` e interpoladas se o número de quadros mudar. Passada 1,9 m e 12,5 qps no aprendiz (no Avel, 1,8 m e 11,5 qps, um pouco mais curvado);
  - **andar e parado:** refeitos no mesmo estilo (tronco à frente com o sinal certo, contrarrotação no peito, quadril baixo, braço para trás com cotovelo moderado);
  - a convenção de sinal ficou anotada no código.
- **Ajuste por VT-03:** a calça contínua ocupa mais do sprite e tem o marrom do chão de madeira da oficina. Às 21h, no zoom 4, o destaque caía para 0,60, no limite. A camisa do aprendiz virou túnica até o meio da coxa (`barra: 0.20`, coerente com a época), e o destaque mínimo foi para 0,62 (vt03 112/112).
- **Problema conhecido (VT-16):** com a malha deformada, o passe de luz varia de 1 em 65.535 entre renders (e às vezes um degrau na oclusão), provavelmente pelas normais calculadas em paralelo. Raramente isso troca um pixel de tom na folha: em 3 tentativas, 2 deram bytes iguais. Renderizar com 1 núcleo não resolveu. Fica para investigar no V2.
- **Fonte:** a pasta `docs/capturas/minha versao de andar/` foi apagada a pedido do diretor; as poses estão em `anim/correr_diretor.py`.

## D-103 — Vento a 60 qps (96 quadros) e atlas indexado pela paleta
- **Data:** 2026-11-13
- **Pedido do diretor:** as árvores estão boas; falta fluidez. Ele pediu 96 quadros a 60 qps e, se fizer sentido, o mesmo para o resto, "para não ficar desproporcional". Também liberou a paleta para crescer à vontade.
- **Decisão (vento):**
  - árvores vivas (carvalho, bétula, macieira, pereira) e tufos de grama passam a ter 96 quadros a 60 qps (laço de 1,6 s), em vez de 8 a 5 qps (e 4 a 3 nos tufos);
  - o vento ganhou um segundo harmônico e um leve balanço de lado, para não parecer seno perfeito;
  - como antes, o desenho da folha anda preso a cada tufo, e cada tufo cruza o pixel no seu próprio instante — é isso que dá a fluidez.
- **Custo medido:** em RGBA, 96 quadros das 12 árvores vivas dariam ~77 milhões de pixels de textura (~307 MB), mais da metade do teto de 512 MB do VT-10.
- **Decisão (memória): atlas indexado.**
  - a arte nova é de paleta única, então cada pixel guarda só o índice da cor: 1 byte (textura de alfa) em vez de 4;
  - a cor sai de uma textura de paleta 256×1, montada na carga com as cores que aparecem, no shader `paleta.frag`;
  - na vista de longe, a média 2×2 é feita no shader, já em cor (filtro linear misturaria índices), e fica igual à de antes;
  - a máscara de silhueta (luz de presença, VT-03) também lê pela paleta;
  - entram só os sprites do mundo na escala da arte nova (não os ícones, que a interface desenha com o shader padrão);
  - um sprite cujas cores não caibam (mais de 255 no total) fica no atlas RGBA, com aviso no log.
- **Paleta:** liberada pelo diretor. O teto passa a ser o do atlas indexado, 255 cores (o teste agora confere isso).
- **Alternativas descartadas:**
  - menos quadros: o diretor pediu 96;
  - interpolar quadros no cliente: pixel art não se mistura;
  - recorte por variante: só reduziria a ~227 MB;
  - montar a copa em tempo real com um sprite por tufo: as partes escondidas de cada tufo não existem no render.
- **Resultado medido (2026-11-13):**
  - atlas: 65 sprites em 5 páginas indexadas + 1 RGBA de 4096² (~144 MB de textura, antes eram ~307 MB só das árvores em RGBA); a paleta usada em jogo tem 57 cores;
  - `--bench` na vila, 1280×720: 1.253 FPS de média, 103 chamadas por quadro (eram 51: cada troca entre página indexada e RGBA esvazia o lote);
  - 156 testes, validador, vt03 112/112 e capturas 13/13; render do vento novo: 44 min (Blender, sem cache).
- **Nota:** o GIF de revisão não toca exatamente a 60 qps (o formato só guarda atrasos em centésimos de segundo); no jogo é 60.

## D-104 — Vento das árvores na metade da velocidade, ainda a 60 qps; V1 aprovado
- **Data:** 2026-11-13
- **Pedido do diretor:** o vento a 60 qps ficou "perfeito", mas as folhas se mexem demais; reduzir a velocidade pela metade **sem baixar os 60 qps**.
- **Decisão:**
  - árvores vivas passam a ter 192 quadros a 60 qps (laço de 3,2 s, antes 1,6 s). A amplitude é a mesma, então o movimento fica com a metade da velocidade;
  - os tufos de grama ficam como estão (96 quadros a 60 qps): o pedido foi sobre as árvores.
- **Custo:** o dobro de quadros das árvores, no atlas indexado (1 byte por pixel). Fica medido na entrega.
- **Alternativas descartadas:**
  - 96 quadros a 30 qps: mesma velocidade, mas o diretor quer os 60 qps;
  - reduzir a amplitude pela metade: deixaria o balanço menor, e não mais lento.
- **Portão do V1:** aprovado pelo diretor ("tá perfeito, pode continuar"). O V2 começa.

## D-105 — Chave do cache de render por objeto
- **Data:** 2026-11-14
- **Problema:** a chave do cache (`RenderArt.hash`) incluía todos os `.py` de `tools/blender`. Qualquer mudança no kit humano refazia também as árvores (~1 h 30 de Blender), e o V2 mexe no kit o tempo todo.
- **Decisão:**
  - a chave passa a ser: o YAML do objeto, `entrada.py`, a tarefa do tipo (`tarefas/<tipo>.py`) e os módulos locais que ela importa, seguidos transitivamente pelos `import`/`from … import`, mais as texturas e o caminho do Blender;
  - na primeira rodada, a marca gravada no esquema antigo é aceita e regravada no novo, sem render;
  - teste: a árvore não depende de `kit_humano/` nem de `anim/`, e o personagem depende dos dois.
- **Alternativas descartadas:**
  - lista manual de dependências por tipo: esquece um módulo e o cache fica velho sem aviso;
  - hash só do YAML: mudança de script não refaria nada.
- **Fichas em rascunho:** `rascunho: true` no YAML faz o `renderArt` pular o objeto (só sai com `-Pso=id`). As 24 fichas do V2 entram assim até o kit ter as peças delas.

## D-106 — Blender na GPU, com a CPU como apoio, e no máximo 3 de cada vez
- **Data:** 2026-11-14
- **Pedido do diretor:** com 6 Blender a máquina ficou sem memória e o render foi interrompido. Ele pediu no máximo 3 de cada vez e, depois, usar a GPU e a CPU juntas, para não pesar num só.
- **Medido** (um carvalho, 12 quadros, RX 6650 XT):

  | Dispositivo | Tempo |
  |---|---|
  | CPU | 109 a 112 s |
  | GPU (HIP) | 64 a 66 s |
  | GPU + CPU no mesmo Blender (`HIP+CPU`) | 112 s |

  No mesmo Blender, a CPU segura a GPU, porque os quadros são pequenos.
- **Decisão:**
  - `renderArt` aceita `-Pprocessos=N` e `-Pdispositivo=…`, com padrões no `local.properties` (fora do git), que vale também pelo IntelliJ;
  - o dispositivo pode ser uma lista de vagas: `HIP,HIP,CPU` = três Blender, dois na GPU e um na CPU;
  - o dispositivo vai na linha de comando (`--cycles-device`, depois do `--`) e não entra na chave do cache.
- **Determinismo (VT-16):**
  - GPU contra GPU: diferença de no máximo 1/65535, o mesmo ruído que a CPU já tinha (D-102);
  - GPU contra CPU: o ruído da oclusão muda;
  - por isso cada objeto vai sempre para o mesmo dispositivo, escolhido pelo id, e refazer do zero na mesma máquina dá o mesmo resultado.
- **Alternativas descartadas:**
  - `HIP+CPU` no mesmo processo: sem ganho;
  - fila livre (cada objeto na primeira vaga livre): o dispositivo variaria de uma rodada para outra.
- **Escolha para esta máquina:** o diretor deixou a escolha comigo ("se GPU mais CPU ficou mais lento, pode usar apenas GPU"). Ficam os 3 Blender só na GPU (`blender.dispositivo=HIP`): é o mais rápido medido e deixa a CPU livre. A lista de vagas (`HIP,HIP,CPU`) continua disponível.
- **Resultado (D-104, 2026-11-14):**
  - árvores com 192 quadros: 10 páginas indexadas + 1 RGBA, ~224 MB de textura (teto do VT-10: 512 MB);
  - vt03 112/112;
  - o `--bench` caiu para 438 FPS e 344 chamadas por quadro, medido com o Blender usando a GPU ao mesmo tempo; as árvores se espalham por mais páginas e cada troca esvazia o lote. Medir de novo com a GPU livre; se preciso, agrupar os quadros de cada espécie na mesma página;
  - a pixelização estourou os 2 GB do Java ao ler o `.pxo`: o heap de `renderArt`/`pixelize` subiu para 4 GB e o leitor solta os bytes brutos de cada quadro ao decodificar.

## D-107 — Sem teto de memória de textura nem de disco: o que importa é rodar leve
- **Data:** 2026-11-14
- **Pedido do diretor:** "não precisa ter um teto de textura, pode literalmente não ter limite": melhor um jogo pesado em disco e memória, bonito e leve para rodar, do que leve no disco, com a arte limitada e pesado para rodar.
- **Decisão:**
  - o VT-10 perde os tetos de memória de textura (512 MB) e de ZIP (150 MB). Os dois continuam medidos e relatados;
  - o que fica com teto é o que se sente jogando: ≥ 60 FPS no hardware de referência e o tempo de abertura;
  - quando houver troca, vence a fluidez. Primeira aplicação: a página do atlas passa de 4096² para 8192² quando a placa suporta. Uma espécie de árvore inteira cabe numa página e o desenho troca menos de textura, com menos chamadas por quadro;
  - o atlas indexado (D-103) continua: não custa em tempo de execução (uma leitura de textura a mais no shader) e deixa caber mais arte por página, o que também corta chamadas.
- **Alternativas descartadas:**
  - voltar ao RGBA: 4× mais memória por página, sem ganho de velocidade, e mais páginas, logo mais chamadas;
  - manter o teto: limitaria o vento a 60 qps e os quadros dos personagens sem ganho para quem joga.

## D-108 — VT-15: como medir o pé que desliza
- **Data:** 2026-11-14
- **Decisão:**
  - o kit humano marca o meio da sola de cada pé (`pe_e`, `pe_d`), que sai no JSON da folha como os outros pontos;
  - o validador compara, entre dois quadros seguidos de `parado` e `andar`, o deslocamento de cada pé com o do chão. No parado, o chão não anda. No andar, o cliente avança o quadro pela distância (D-095): entre dois quadros, o chão corre `stride/n` m para trás, projetado como no `IsoProjection`;
  - o pé de apoio é o que fica mais perto desse deslocamento, e a diferença não pode passar de 1 px de arte;
  - folha sem os pontos dos pés fica de fora: vale para a arte antiga e para criaturas, até o V3.
- **O que a medida achou e foi corrigido:**
  - o andar plantava o pé só no plano da passada, a partir do centro do quadril. Quando o quadril desliza de lado (±1,4 cm), gira (6°) e rola (2°), o pé de apoio ia junto, deslizando até 2 px, mais de frente para a câmera. Agora `_planta` (`anim/ciclos.py`) leva o alvo para o espaço do quadril e a coxa abre para o lado e anula o giro. O parado também usa;
  - o JSON gravava a passada da ficha, mas o ciclo a escala pelo corpo (`passada × k`). Com o Pipo (k = 0,72), o cliente o levava 40 % mais longe que o pé empurrava o chão. Agora o JSON grava `passada × k`;
  - no toque do calcanhar, a perna da frente vai esticada e o quadril está no auge do balanço lateral. O alvo do tornozelo passava do comprimento da perna, o IK encurtava, e o pé pousava ~4 cm fora do lugar: 1,1 a 1,4 px nas direções 3 e 7, em quem tem passada longa. Agora `_alcanca` baixa o quadril o mínimo para o alvo caber, com folga de 1,5 %;
  - resultado:
    - Gil: o andar caiu de 1,9 para 0,36 px e o parado, de 1,0 para 0,10 px;
    - agrimensora: o andar caiu de 1,9 para 0,13 px.
- **Alternativa descartada:** achar o pé pelos pixels mais baixos do quadro. No isométrico, o pé mais baixo na tela nem sempre é o que pisa, e os dois pés se confundem de frente e de costas.

## D-109 — Lote final do V2: peças que faltavam no kit
- **Data:** 2026-11-14
- **Decisão:**
  - **gibão com `remendos`:** três retalhos chatos de outra cor (um no peito, dois nas costas), para o saqueador ler "roupa de várias origens";
  - **cartola do registrador:** copa sem subdivisão e mais alta. Com a subdivisão, o cilindro arredondava e virava um chapéu-coco, e a silhueta da cidade se perdia;
  - **hastes (lança, cajado, bastão, pá, enxada) e cabos (martelo, foice, machadinha) sem subdivisão:** cilindro longo e tampado, sem anéis no meio, vira charuto no subsurf. A lança da Vessa perdia a metade de cima, a ponta flutuava, e a trouxa do viajante ficava solta no ar;
  - **criança (Pipo):** sem esqueleto próprio. É o corpo comum com 1,22 m e a cabeça 1,45×, que já lê como criança a 48 px.
- **Alternativa descartada:** um esqueleto infantil com outras proporções de perna. Daria mais trabalho, e a diferença não aparece no tamanho do jogo.

## D-110 — Pixelização em paralelo
- **Data:** 2026-11-14
- **Pedido do diretor:** a máquina ficava parada depois do render ("pode colocar no máximo").
- **Decisão:**
  - o pixelizador roda vários objetos ao mesmo tempo, `pixel.threads` de cada vez (`local.properties`; padrão 3), com o heap do `renderArt` e do `pixelize` em 8 GB;
  - cada objeto monta as próprias entradas do manifesto, e elas entram na ordem da lista. A saída não depende de quem termina primeiro (VT-16);
  - cada Pixelorama escreve no próprio arquivo (`build/acabamento/<nome>.png`).
- **Resultado:** os 36 objetos, árvores incluídas, em 14 min.
- **Por que não 12 de cada vez:** uma árvore de 192 quadros passa de 2 GB de heap, e a máquina tem 16 GB. Com 12 de cada vez faltaria memória, como já aconteceu com 6 Blender (D-106).

## D-111 — Animação de trabalho, assento e cama só no lugar certo
- **Data:** 2026-11-15
- **Pedido do diretor:** havia NPC fazendo a animação de trabalho no meio da praça e dentro da taverna. Sugestão dele: só ativar quando o NPC estiver no lugar exato do trabalho; fora disso, andar ou parado.
- **Causa:** a animação saía só da atividade da agenda (`trabalhar`, `servir`, `varrer`...), sem olhar onde o NPC estava. Sentado e dormir procuravam banco e cama, mas, sem achar, sentavam no ar.
- **Decisão:**
  - `assets/config/animacoes.yaml` ganha `lugares`: cada animação que depende de um lugar diz de que props (até `alcance` m) ou de que terreno precisa:
    - martelo: bigorna ou forja;
    - bancada: bancada, balcão, banca ou mesa;
    - trabalho no chão: plantio, feno, sacos, mó, ervas, árvores de fruto...;
    - sentado: banco;
    - dormir: cama;
  - sem o lugar, o NPC fica em `parado`;
  - no lugar, ele se vira para o objeto;
  - parado e conversar valem em qualquer lugar;
  - `varrer` deixou de usar a animação de cavar e fica parado até ter animação própria.
- **Alternativa descartada:** mudar as agendas na simulação para o lugar exato. Mexeria no `core-sim` por causa de arte, o que a Fase V proíbe, e não resolveria quem chega ao lugar por outro caminho.

## D-112 — Render com GPU e CPU juntas: 5 Blender
- **Data:** 2026-11-15
- **Pedido do diretor:** "pode usar 100% do meu PC".
- **Medido** (personagens, 5 Blender: 3 na GPU e 2 na CPU):

  | Dispositivo | Por personagem | Por personagem, na prática |
  |---|---|---|
  | GPU, dividida entre 3 processos | 372 s | ~124 s |
  | CPU | 182 s | ~91 s |

  Nos personagens (quadros pequenos), a CPU rende mais que a GPU, ao contrário da árvore medida no D-106.
- **Decisão:** o padrão desta máquina passa a ser `blender.dispositivo=HIP,HIP,HIP,CPU,CPU` e `blender.processos=5`, no `local.properties`, fora do git.
- **Resultado:** os 19 personagens refeitos em 26 min.
- **Memória:** 5 Blender de personagem cabem nos 16 GB. Se faltar memória nas árvores, baixar para 4.

## D-113 — Ferramenta só no trabalho; pernas com anatomia
- **Data:** 2026-11-15
- **Pedido do diretor:**
  - os trabalhadores andavam com a ferramenta na mão (o ferreiro bebia na taverna de martelo na mão). Exceção: o cajado de quem precisa dele para andar;
  - reformular a skin do personagem principal, cujas pernas ainda pareciam cilindros da arte provisória.
- **Decisão:**
  - **ferramentas:**
    - o kit marca cada objeto de ferramenta com o tipo, e a tarefa do personagem o esconde fora das animações `trabalhar_*`;
    - ficam sempre na mão (`SEMPRE_NA_MAO`) a bengala do Anselmo, o cajado com trouxa do viajante, a lança da Vessa e a machadinha do saqueador. A lança é o papel da Vessa (guarda, a única armada) e a machadinha é a arma dele para o V3;
    - pasta, livro, carta, cesto, bandeja e caneca seguem a regra das ferramentas: só aparecem trabalhando;
  - **pernas (kit inteiro, todos os humanos):**
    - por seções, como o tronco: nádega, coxa que afina, joelho que marca na frente, panturrilha atrás, tornozelo fino, a calça folgando em cima da bota e a dobra no cano da bota;
    - no parado, os pés ficam um pouco mais abertos que o quadril, e de frente abre-se um V entre as pernas. Antes, as duas pernas encostavam e viravam uma coluna só;
  - **o jogador:** calça de lã escura (`tecido_cinza`), como no retrato. A calça e a bota marrons usavam os mesmos tons escuros e se fundiam.
- **Alternativa descartada:** mudar só a perna do jogador. Todos tinham as mesmas pernas de tubo, e a passada de render é a mesma.

## D-114 — Conferência dos retratos (V2, tarefa 8): nenhum refeito
- **Data:** 2026-11-15
- **Método:** os 24 retratos numa folha, lado a lado com a prancha "quem é quem".
- **Resultado:** todos batem no que identifica a pessoa de longe: cabelo, chapéu ou capuz, cor principal da roupa e o traço da ficha. Duas diferenças pequenas, mantidas:
  - **registrador:** sem cartola no retrato e com cartola no sprite. O retrato é de dentro, e na rua a cartola é a silhueta dele;
  - **Bento:** camisa marrom com lenço verde no retrato e camisa verde no sprite. Não atrapalha reconhecer.
- **Decisão:** nenhum retrato refeito; 0 créditos da Dreamina.

## D-115 — Transparência por pontilhado e nada de pixel solto em quem anda
- **Data:** 2026-11-15
- **Decisão:**
  - o material pode ter `opacidade` < 1. O pixelizador apaga parte dos pixels numa matriz de Bayer 4×4, fixa no quadro: pixel art de verdade, sem alfa parcial (VT-04);
  - no vulto, isso vale só para a fumaça. Os trapos pontilhados liam como rede e ficaram sólidos;
  - a opacidade entra pelo registro de materiais da própria tarefa (`criaturas/vulto.py`), sem mexer em `nucleo/materiais.py`. Mexer lá invalidaria o cache de render de todo objeto, árvores inclusive;
  - nas folhas de quem anda (gente, lobo, vulto), a montagem apaga o pixel sem nenhum vizinho: sobra do pontilhado e ponta de alça que a mão encobre (VT-15).
- **Alternativa descartada:** alfa parcial no PNG. Sai da paleta e borra.

## D-116 — Despacho genérico de tarefas e `renderArt -Prebase`
- **Data:** 2026-11-15
- **Problema:** o lobo e o vulto são tipos novos (`tipo: lobo`, `tipo: vulto`). O `entrada.py` tinha uma lista fixa de tipos e entra na chave do cache de todo objeto: acrescentar um tipo refaria o render de tudo.
- **Decisão:**
  - o `entrada.py` passa a carregar `tarefas/<tipo>.py` pelo nome. É a última vez que ele muda por causa de um tipo novo;
  - `renderArt -Prebase` regrava a chave dos renders que já existem, sem renderizar e sem pixelizar. Serve só para mudanças que não alteram imagem nenhuma, como esta. Usado uma vez: 43 objetos;
  - a montagem trata `lobo` e `vulto` como folha de personagem (`personagens/`, `spritesheet`), e não como sprite parado;
  - aviso novo na montagem: o desenho que encosta na borda do quadro de render pode estar cortado. Com ele, o quadro do lobo e o do vulto foram aumentados.

## D-117 — Combate no cliente (V3)
- **Data:** 2026-11-15
- **Decisão:** tudo é apresentação; o núcleo não muda.
  - **Golpe do jogador pela arma da mão principal** (`animacoes.yaml`, `golpes`):
    - faca e lança curta: estocada;
    - machadinha e punho: corte;
    - martelo e cajado: pesado;
    - o golpe forte é sempre o pesado.
  - **Inimigos:** usam o golpe da folha (corte do saqueador, bote do lobo, golpe do vulto). O preparo é o aviso, com um brilho curto quando começa a armar.
  - **Dano:** recuo de 3 quadros enquanto dura o lampejo.
  - **Inimigo abatido:** fica caído 25 s (`cair` → `caido`, `morrer` → `morto`). O vulto se desfaz e some.
  - **Depois da derrota:** quando a página fecha, o jogador se levanta (`levantar`).
  - **Camadas do jogador:** cabeça, mão principal e mão secundária, cada camada numa ficha própria (`aprendiz_c_*.yaml`, `so_camadas`), que renderiza em paralelo.
  - **A luz da lamparina:** sai 30 cm ao lado do corpo, do lado da mão esquerda. A luz é larga, e ler o ponto da mão em cada quadro não mudaria nada visível.
  - **Saqueador:** 3 variações de roupa e cor (`variantes`), uma por id: o bando não sai clonado.
  - **Efeitos** (`Particulas`, só na paleta): lampejo de impacto; gotas `#9C2A2A` (2 a 4 por golpe que acerta, no chão por 0,7 s), ou terra no caso do vulto; poeira de corrida e de queda; brilho do aviso.
  - **Console de depuração:** `puxar` traz os inimigos da área para 4 m do jogador. Serve para as capturas: o encontro forçado nasce nos pontos da área, longe demais para o inimigo perceber o jogador.
- **Dreamina:** 3 referências (lobo, poses do lobo, vulto), 90 créditos.

## D-118 — Árvores do V4: gerador próprio, sem Sapling
- **Data:** 2026-11-15
- **Decisão:** o spike da tarefa 1 do V4 fica com o gerador próprio (`natureza/arvore.py`, colonização do espaço, D-100).
  - Cada espécie nova é só um conjunto de parâmetros: castanheiro, freixo, pinheiro-silvestre e salgueiro.
  - Dois recursos novos:
    - o perfil `guarda`: copa que só existe no alto e termina chata (pinheiro);
    - `pendente`: o tufo desce em cortina mais estreita (salgueiro).
  - Os arbustos (zimbro, sabugueiro, amora) saem do mesmo gerador, com `rente`: um anel de tufos junto ao chão, senão a moita flutua sobre a sombra.
  - Pincéis novos no `folhas.pxo`: uma camada por espécie, acrescentada sem tocar nas que já existem.
- **Motivo:** o pintor de folhagem precisa saber onde está cada tufo (âncora por quadro, D-100), e o Sapling não dá isso. Instalar a extensão também traria uma dependência a mais para um resultado que o gerador próprio já alcança.
- **Descartado:** Sapling Tree Gen.
- **Dreamina:** nenhum crédito no V4. A casca sai do ruído por eixo, e a cor de cada espécie sai de rampas montadas só com cores que já estavam na paleta.

## D-119 — Espécie de árvore por área e por região
- **Data:** 2026-11-15
- **Decisão:** cada espécie nova tem o seu ID no manifesto (`natureza.castanheiro`, `natureza.freixo`, `natureza.pinheiro`, `natureza.salgueiro`).
  - O mapa continua dizendo só `prop.arvore` e `prop.arvore_b`.
  - A seção `especies` da `decoracao.yaml` troca o sprite por área (lista sorteada pelo hash da posição; repetir pesa mais) e por vizinhança (`perto: {de: casa_moinho, raio: 9}` → salgueiro). Quem faz a troca é o `Especies.java`.
  - Vila: carvalho, castanheiro e freixo, e salgueiro junto ao moinho. Estrada: mais pinheiro.
  - As árvores além da borda seguem a mesma regra.
- **Motivo:** dá variedade sem mexer nos mapas nem na simulação. Pegada e colisão são as do prop (regra da Fase V).
- **Descartado:** pôr todas as espécies como variantes de `prop.arvore`. Assim não haveria como fazer pinheiro só na estrada e salgueiro só no moinho.

## D-120 — A árvore de Nalia é peça única
- **Data:** 2026-11-15
- **Decisão:** `natureza/arvore_nalia.yaml`, com três IDs (`prop.arvore_nalia_morta`, `_viva`, `_cortada`) que o `props.yaml` usa nos estados de `arvore_velha`. Antes, os estados apontavam para a árvore genérica, e a "árvore velha" saía igual a qualquer outra.
  - É o mesmo esqueleto nos três estados (mesma semente): tronco grosso, torto e inclinado, maior que todas as outras árvores (8 m, copa de 6,8 m).
  - **Morta:** galho nu e cinza. **Viva:** a mesma árvore com folha rala (densidade 0,72). **Cortada:** o toco largo com o corte claro.
  - Nada brilha, nada é estranho na imagem. O arco revela o resto; a arte não adianta nada.
- **A aprovar pelo diretor:** os três estados.

## D-121 — Miúdos, arbustos e o sub-bosque além da borda
- **Data:** 2026-11-15
- **Decisão:**
  - **Decoração nova** (`decoracao/miudos.yaml`, `decoracao/pedras.yaml`, `natureza/arbustos.yaml`): capim alto com espiga, capim seco, juncos, samambaia, cinco flores do campo, cogumelos, folhas no chão (decalque), pedregulhos, arbustos e amora.
  - **`prop.pedras`** foi refeito com a mesma pegada.
  - **Troncos caídos:** só além da borda. Decoração não bloqueia, e um tronco que se atravessa andando fica errado.
  - **Distribuição:** vila e estrada, por terreno, em manchas, com distância mínima dos objetos. Nada a 1 m de porta (os pontos `*porta*` da área entram como obstáculo).
  - **Além da borda:** sub-bosque (`alem_da_borda`), cada vez mais fechado à medida que se afasta do mapa.

## D-122 — Terrenos pedra, plantio e tábuas; os três tons de grama ficam de fora
- **Data:** 2026-11-15
- **Decisão:**
  - `pedra` usa a textura de pedra do funil.
  - `plantio` (sulcos) e `tabuas` (assoalho) usam texturas feitas por script (`texturas/procedurais.py`), periódicas, em cinza. São geometria pura, e o gerador faz melhor que a Dreamina.
  - Com isso, nenhum terreno usado nos mapas tem arte do gerador antigo.
  - **Grama em três tons** (pisada, comum, alta) não entra: os mapas não têm terreno para isso, e criar um mudaria o mapa. A variação fica com a textura, com a decoração (o capim alto em manchas) e com o terreno de terra dos caminhos.

## D-123 — Vida ambiente e "Detalhes do ambiente"
- **Data:** 2026-11-15
- **Decisão:**
  - **Emissores** (`Ambiente.java`), sempre só na parte visível, com teto de 160:
    - folhas caem das árvores, mais nas rajadas do vento global;
    - de dia, bandos de 3 a 6 pássaros bem alto e borboletas em volta das flores;
    - à noite, vaga-lumes (cada um é um pontinho de luz na passada de luz) e mariposas em volta dos lampiões.
  - Cores só da paleta.
  - Opção nova: "Detalhes do ambiente: Alto/Baixo". Baixo desliga tudo isto.
  - A fumaça de chaminé fica para o V5, junto com as chaminés novas.

## D-124 — Kit de construção por parâmetros; a pegada é a colisão, o corpo pode ser menor
- **Data:** 2026-11-15
- **Decisão:**
  - Um kit só (`tools/blender/construcoes/casa.py`) faz as 9 construções a partir da ficha YAML: paredes de enxaimel, pedra ou tábua; telhado de duas águas, quatro águas ou meia-água, de colmo, tabuinha ou lousa; chaminés, alpendre, puxado, tabuleta, ervas, peças soltas e as pás do moinho.
  - **A pegada da ficha é a do `props.yaml`.** Quando a casa tem alpendre ou puxado, o corpo (`corpo`) encolhe dentro da pegada; nenhum mapa e nenhuma colisão mudaram.
  - Peças soltas pequenas (barril, lenha, vasos, ferramentas) podem sair até ~0,5 m da pegada: são desenho, não colidem.
  - Tabuinha e lousa são texturas por script (`texturas/procedurais.py`), como plantio e tábuas (D-122). Nenhum crédito da Dreamina.
- **Motivo:** uma ficha por construção, variedade por parâmetro, e a regra da Fase V (a arte não muda o `core-sim`).
- **Alternativa descartada:** modelar cada casa à mão (lento, sem variantes). Água-furtada e escada externa não entraram; ficam para o V8, se fizerem falta.

## D-125 — Variantes de casa pela posição; identidade das construções principais
- **Data:** 2026-11-15
- **Decisão:**
  - `casa_pequena` (3 variantes), `casa_media` (3) e `casa_estreita` (2) mudam telhado, reboco, desgaste, direção da cumeeira e puxado. O cliente escolhe pela posição (o mesmo mecanismo das árvores).
  - **Taverna:** a maior, colmo velho e escuro, corpo recuado com alpendre na frente, duas chaminés, tabuleta, barris.
  - **Oficina:** como no V1, mais ferramentas, lenha e barril do lado de fora.
  - **Moinho:** torre de pedra com empena para o sul, tabuinha, **pás de vento** que giram (16 quadros, um quarto de volta). Não tem roda de água: o mapa não tem água ali.
  - **Posto:** lousa de quatro águas, duas chaminés, tabuleta, alpendre de carga a leste. É a única construção "de fora".
  - **Curandeira:** baixa, colmo grosso, ervas sob o beiral e vasos. **Celeiro:** tábua, portão duplo, sem luz.
- **A aprovar pelo diretor:** a identidade da taverna, da oficina, do moinho e do Posto.

## D-126 — Luz das janelas e fumaça vêm do JSON da arte
- **Data:** 2026-11-15
- **Decisão:**
  - O Blender grava, por folha, os pontos em metros do jogo (`world`: `luzN` diante de cada janela, `fumacaN` na boca da chaminé e na forja).
  - O cliente usa esses pontos para a variante daquele lugar; o `props.yaml` continua dizendo raio e cor (a primeira luz do prop). Sem pontos, valem os do `props.yaml`.
  - A fumaça é da vida ambiente (`Ambiente.java`), desliga com "Detalhes do ambiente: Baixo" e não disputa o teto com folhas e bichos. Ao entrar na área, o ar já começa com 6 s simulados.
- **Motivo:** cada variante tem janelas e chaminé em lugares diferentes; pontos fixos no `props.yaml` ficariam errados.

## D-127 — Objetos de fora; atlas do menor para o maior
- **Data:** 2026-11-15
- **Decisão:**
  - 22 objetos por script (`construcoes/objetos.py`, fichas em `tools/blender/objetos/`): cercas, poço, lampião, banca, tenda, carroça, barril, caixote, feno, sacos, espantalho, lápides, marco, placa, estaca, bigorna, forja (brasa em laço), entulho, buraco, terra remexida, laje e o banco da praça. Mesmo ID e mesma pegada.
  - **Varal** não entra: não existe prop nem lugar no mapa para ele.
  - A laje tem sulcos que não se leem (anel, riscos, pontos): não confirma nada.
  - O atlas passa a empacotar do menor arquivo para o maior: casas, objetos e decoração ficam na primeira página e só as árvores ocupam as outras (276 → 158 chamadas por quadro).
- **Pendência:** `fibra` e `luz_buraco` (dentro da estrutura) ficam para o V6.

## D-128 — V6 feito por subagentes em paralelo
- **Data:** 2026-11-16
- **Decisão:** a pedido do diretor, o V6 foi dividido em 5 subagentes (móveis, paredes/pisos/corte, estrutura enterrada, itens, luz viva), cada um em arquivos próprios, com o orquestrador integrando, conferindo as imagens e fechando o marco. Ninguém além do orquestrador faz commit ou edita `PROGRESS.md`/`DECISIONS.md`.
- **Motivo:** tempo e atenção a cada parte. **Custo:** o limite de uso da conta acaba mais rápido (os cinco caíram juntos uma vez).

## D-129 — Casca dos cômodos: paredes por casa, frente cortada e piso pelo cliente
- **Data:** 2026-11-16
- **Decisão:**
  - Um conjunto de paredes por casa (`interiores/paredes.py`): oficina em enxaimel, taverna com lambril, moinho em pedra, curandeira caiada. O mapa mantém os IDs; o cliente troca o sprite pelo sufixo `_<casa>` (`assets/config/interiores.yaml`, `CascaInterior.java`).
  - Paredes da frente (sul e leste), pontas e canto são geradas no cliente a partir do retângulo do piso, cortadas a 0,4 m, na faixa de colisão da borda. Mapas e `core-sim` não mudam.
  - O piso do cômodo troca por dado, só no desenho (o som dos passos segue o terreno do mapa), com losango exato: borda reta, fim da pendência do M8.
  - Pisos feitos de geometria, sem PNG de textura novo (um PNG novo invalidaria o cache de render de tudo).
  - Paredes sem sombra projetada. A variante "reboco caído" saiu: de perto parecia símbolo gravado.
- **Alternativa descartada:** pôr as paredes da frente no mapa (mudaria colisão e conteúdo).

## D-130 — Móveis de interior
- **Data:** 2026-11-16
- **Decisão:**
  - Tipo `moveis` (`interiores/moveis.py`): mesa (3), mesa longa, balcão, lareira, bancada, mó, cama (3), baú, ervas. Mesmo ID e pegada.
  - Toda mesa e o balcão têm vela com ponto de luz; por isso ganharam `lights` no `props.yaml` (dado de apresentação).
  - Lareira sem fumaça (o cômodo é cortado). Fogo: tom claro só no pé da chama e brilho fraco; o laranja vem do sprite, não da soma do brilho.
  - `barril`, `caixote`, `sacos` e `banco` ficam com a arte do V5 (mesmo ID do lado de fora). Tear/fiandeira não entram: não há prop nem lugar no mapa.

## D-131 — Estrutura enterrada
- **Data:** 2026-11-16
- **Decisão:**
  - Blocos lisos de ardósia de 1 m em junta corrida, lajes de 2 × 2 m, só com rampas que já existiam (nenhuma cor nova).
  - Paredes desenhadas pelo cliente a partir da colisão (`ParedesEstrutura.java`): altas ao norte e a oeste só quando cobrem rocha; cortadas a 0,45 m no resto.
  - Chão próprio por área: `tile.<terreno>.<área>` no manifesto; o mapa continua dizendo "pedra".
  - Sem sombra projetada no subterrâneo. `luz_buraco` é um feixe frio pontilhado com poeira; `fibra` são fios de pedra escura que rompem as lajes.
  - Laje: arco aberto e cinco linhas paralelas. Nada de grade, painel, figura ou olho; não confirma V2/V3. `prop.entulho` e `prop.laje_simbolos` saem das fichas do V5 (só a estrutura os usa).
- **Pede aprovação do diretor** (V6.md).

## D-132 — Itens: ícones por modelo, câmera própria
- **Data:** 2026-11-16
- **Decisão:**
  - 43 modelos (`itens/modelos.py`), fichas por família (5 renders em vez de 43), ícone de 32×32 em `assets/arte/itens/`; `icone.<id>` no `arte.yaml` vence o provisório.
  - Câmera de ícone ortográfica de frente, com elevação por item e sem a correção vertical do mundo (o isométrico achatava papéis e roupas).
  - Ferramentas e armas copiam as proporções do kit humano sem importar `roupa.py` (não invalida o cache dos personagens).
  - `GameUi.ICON` de 40 para 32 px (1×, nítido); o tamanho final é do tema, no V7. Nenhum ícone brilha.

## D-133 — Luz viva
- **Data:** 2026-11-16
- **Decisão:**
  - Parâmetros em `assets/config/luz_viva.yaml` (o `daynight.yaml` é lista de horas e o `PropDef` é do núcleo).
  - Fogo que tremula por ruído suave, determinístico pela posição, preset pelo id do prop (ou prefixo).
  - Feixe de sol identificado pelos props `parede_x_janela`/`parede_y_janela`; sem estado (função da hora), então as capturas se repetem. "Detalhes: Baixo" tira só a poeira.
- **Limite conhecido:** o feixe não é bloqueado por móveis nem paredes.

## D-134 — V7 por subagentes em ondas, em Sonnet
- **Data:** 2026-11-16
- **Decisão:** a pedido do diretor, o V7 é orquestrado: onda 1 (peças do tema; base do cliente; ferramentas de verificação), onda 2 (as telas, cada grupo numa classe própria) e fechamento pelo orquestrador. Subagentes em Sonnet; o orquestrador define o contrato, olha as imagens, corrige, faz commit e mantém `PROGRESS.md`/`DECISIONS.md`. Dois agentes no mesmo módulo nunca rodam juntos (a compilação de um quebra a do outro).
- **Motivo:** o grosso é código de layout, que não pede o modelo mais caro. **Custo:** cada agente relê o código (~170–220 mil tokens cada na onda 1); o limite de 5 horas derrubou dois no meio e eles foram retomados do próprio histórico.

## D-135 — Tema por código, sem Dreamina
- **Data:** 2026-11-16
- **Decisão:** as peças do tema (`assets/ui/`, 43 PNG) saem de `GenerateUi` (`gradlew :tools:generateUi`), pixel a pixel na paleta, com a prancha `docs/capturas/v7/prancha_tema.png`. O manifesto (`assets/manifest/ui.yaml`) segue o formato comum; split, recuo, cores de tinta e ponto dos cursores ficam em `assets/config/ui.yaml`, porque o `AssetManifest` é do núcleo e não muda por causa de arte. A textura do pergaminho é um ladrilho à parte (`ui.papel_trama`, 128×128): dentro de um 9-patch ela esticaria em blocos.
- **Alternativa descartada:** a tarefa 1 do `V7.md` previa referências e materiais na Dreamina. 9-patches pequenos na paleta saem mais limpos por código; 0 créditos.

## D-136 — Escala da interface e tamanho da letra
- **Data:** 2026-11-16
- **Decisão:** `Escala`: k = max(1, ⌊altura/540⌋), Stages com `unitsPerPixel = 1/k` (SPEC-visual §8.2). A letra é gerada no tamanho físico 19 × altura/720 × tamanho de texto e entra no Stage com 1/k; o HUD, em pixels, usa o mesmo tamanho físico. Fontes e telas são refeitas quando a altura da janela muda.
- **Motivo:** na primeira versão a letra era 19 × k: em 1080p saía 33 % maior que em 720p e o painel tomava a tela.
- **Captura em resolução verdadeira:** a janela de captura vai sem moldura e sem redimensionar; assim o Windows não a encolhe ao monitor e 3840×2160 sai exato. Testado só nesta máquina.

## D-137 — Telas do V7: uma classe por tela, HUD próprio, um tema só
- **Data:** 2026-11-16
- **Decisão:**
  - Cada tela saiu de `GameUi`/`MenuUi` para `ui/telas/` (`GameUi` só delega; API pública mantida). O HUD saiu do `EtravaGame` para `Hud`, desenhado no Batch na mesma escala inteira das telas. Um `Tema` só, criado no `EtravaGame`.
  - HUD sem número permanente de vida: aparece com o mouse em cima e por 2,5 s quando muda. Painel grande aberto esconde a plaquinha e as barras.
  - Caderno: um clique escolhe a anotação e mostra o detalhe na página direita; o segundo clique, Enter ou o botão marca. Antes um clique marcava.
  - Mantidas as 5 abas que o jogo tem (o `V7.md` falava em "diário", que não existe). Mochila sem "largar": o núcleo não tem o comando e o `core-sim` não muda por causa de interface.
  - A trama do pergaminho é ladrilhada dentro da moldura dos painéis.
  - Cursores do tema pelo alvo sob o mouse: falar, entrar, pegar, atacar, esperar (0,6 s ao salvar ou carregar), apontar.
- **Paralelismo:** menus e HUD foram feitos em cópias isoladas (git worktree) e juntados; as telas de `GameUi`, em sequência na árvore principal. Um conflito só, no `Foco`.

## D-138 — Luz do V8: tom das sombras por hora
- **Data:** 2026-11-16
- **Decisão:**
  - `daynight.yaml` ganhou `lift`: uma cor somada só aos valores escuros, no pós (`post.frag`). A noite volta a ser azul em vez de preta (a arte nova tem médios mais escuros que a do M8 e a multiplicação pelo céu apagava tudo), a alvorada ganha um pouco de bruma e o entardecer, sombra violeta sob a luz âmbar. Não vale dentro de casa nem no subterrâneo.
  - Tabela refeita: alvorada em dois passos (5h30 fria, 6h24 rosada), tarde dourada às 17h36, entardecer menos laranja (o azul subiu de 0,46 para 0,60: os pinheiros ficavam pretos), crepúsculo violeta às 19h24, noite às 20h24.
  - Contraste de dia de 1,02 para 1,05 e bruma pequena às 6h30: **medido pelo VT-03**. A bruma tira distância entre as partes escuras do jogador e o chão.
- **Achado:** com a tabela aprovada no V7 o VT-03 já falhava 1 de 112 (grama, 9h, 0,59). De dia, na grama, a margem é de 0,60 a 0,62 e oscila com o vento. Com a tabela nova passa 112/112 em duas rodadas seguidas, mas a folga continua curta.
- **Pede aprovação do diretor** (portão final).

## D-139 — Áudio gravado de licença livre no lugar da síntese
- **Data:** 2026-11-16
- **Decisão:** a pedido do diretor ("falta música e sons; pode baixar e usar"), no meio do V8:
  - **Música:** 24 faixas de Kevin MacLeod (incompetech.com, **CC BY 4.0, pede crédito**), várias por lugar: vila (4), noite (3), casa (2), taverna e festa (4), estrada (3), estrutura (4), combate (3), menu (1).
  - **Tocador:** música com `files` no manifesto é uma lista. Sorteia uma faixa, toca até o fim, deixa 12 a 28 s só com o ambiente e toca outra, sem repetir a anterior (no combate, 1,5 a 3,5 s).
  - **Efeitos:** 18 IDs com variações, de pacotes CC0 (Kenney, artisticdude, TinySized, EZduzziteh, CaveboyTup) e um uivo em domínio público (U.S. National Park Service). Novos: o lobo rosna e o vulto geme ao atacar (`sfx.combate.lobo` existia e não tocava; `sfx.combate.vulto` é novo).
  - **Ambientes:** 7 laços montados de gravações CC0 ou em domínio público (pássaros, grilos, vento, lareira, burburinho, masmorra).
  - Tudo sai de `python tools/scripts/audio_livre.py --baixar` para `assets/audio/livre/` e `assets/manifest/audio_livre.yaml`, que tem prioridade sobre `audio.yaml`. A síntese do M8 fica como reserva e continua valendo para os sons de fenômeno e o da derrota.
- **Limite:** quem escolheu não escuta. As faixas foram escolhidas por título, gênero e medida (duração, volume, ataques por segundo, brilho) e niveladas por RMS. Trocar uma faixa é mudar uma lista no script.
- **Custo:** `assets/audio/livre` tem 66 MB.
- **Alternativa descartada:** melhorar a síntese (ninguém a ouviu e o resultado é pobre); Freesound (pede conta para baixar).

## D-140 — Atlas pronto em disco e páginas no mesmo lote
- **Data:** 2026-11-16
- **Decisão:**
  - Montar o atlas na abertura levava 5,3 s (370 milhões de pixels de árvores). Agora o jogo grava o atlas indexado em `cache/atlas-CHAVE.bin` (21 MB) e, nas aberturas seguintes, lê em 0,4 s. A chave vem do nome, do tamanho e da soma de verificação de cada PNG: arte nova refaz sozinha. O pacote já leva um atlas pronto (`gradlew atlasPronto`, dentro do `distWin`).
  - As 8 primeiras páginas do atlas indexado saem no mesmo lote: a região aponta para a página 0 e a parte inteira de `u` diz a página (`paleta.frag`). Chamadas de desenho na festa à noite: 161 → 77.
  - O atlas RGBA (só brilhos) passa de 8192² para 4096²: 256 MB de textura a menos.
- **Limite:** o atlas pronto do pacote só serve em placa que aceita textura de 8192; nas outras o jogo monta o seu, como antes.

## D-141 — Fim da arte provisória do MVP (VT-06)
- **Data:** 2026-11-16
- **Decisão:** apagados `GenerateArt`, `CharacterArt`, `PropArt`, `BuildingArt`, `FurnitureArt`, `TileArt`, `RuinArt`, `ItemIcons`, `ArtKit`, `Canvas`, a tarefa `generateArt`, o `provisorio.yaml` e as pastas `assets/tiles`, `props`, `personagens` e `icones`. Fica `PixelArt` (retratos e ilustrações). `prop.vazio` foi para `assets/manifest/base.yaml`. O validador recusa entrada visual com origem na arte provisória (VT-06).
- **Achado:** os testes não rodavam de novo quando `content/` mudava (o que o M8 dizia ter feito não estava no Gradle); um teste do `ArcsTest` estava vencido desde o V4. Agora `content/`, `assets/manifest/` e `assets/config/` são entradas dos testes.

## D-142 — Fase E: plano da expansão (0.1.5 à 1.0)
- **Data:** 2026-11-16
- **Decisão:** a pedido do diretor, o que vem depois da Fase V foi planejado em `docs/expansao/` para execução por um orquestrador (Opus) com agentes menores. Versões: 0.1.5 Fundação (Fase P), 0.2 Estrada (R), 0.3 Segunda origem (F), 0.4 Sobrenatural (S), 0.5 Política (G). A versão com a arte e o áudio novos passa a se chamar 0.1.5, para não renumerar o roteiro do PRD §14.
- **Escolhas de arquitetura que valem registrar:** fluxos de sorteio separados por arco e por sistema (conteúdo novo não muda o Capítulo I de uma semente); lugar conhecido por ouvir falar; viagem trecho a trecho com o mundo simulando; notícia que viaja com as caravanas; epílogo do Capítulo I como carta para quem saiu; gente grande (Torek) como arco de mundo, não como NPC; atlas por conjunto de região; teto de 255 cores com orçamento por cultura.
- **Pendente:** as decisões de `docs/expansao/DECISOES-DO-DIRETOR.md`; a narrativa da 0.2 é proposta. Os cartões da Fase P e da 0.2 e os agentes não foram escritos (`QUADRO.md`).

## D-143 — Fase P: plano e cartões; a arquitetura conferida contra o código
- **Data:** 2026-11-20
- **Decisão:** escritos `docs/expansao/fase-p/PLANO.md` e os 27 cartões de P0 a P3, e os agentes em `.claude/agents/etrava-*.md`. Valem os padrões do plano para DD-01 (0.1.5), DD-02 (créditos no menu e no fim do epílogo), DD-03 (D-063, D-069, D-073, D-074 aprovadas) e DD-04 (nenhuma troca de faixa) — "padrão do plano, sem resposta do diretor".
- **Correções da `ARQUITETURA.md` §1 pelo código do dia:**
  1. A P1 não se prova pelo `stateHash` do jogador automático: o `Bot` usa `java.util.Random` e o passo de cada quadro, então o estado final depende da máquina. O núcleo se prova pelas crônicas de referência; o cliente, por comparação pixel a pixel do roteiro de capturas `v8` antes e depois (`tools/revisao/comparar_capturas.py`), mais `at16`, `vt01` e `vt03`.
  2. As crônicas de referência (§1.4) vêm para o começo da P1 (P1-00), com o gerador único de hoje, porque a P1 precisa delas; o P2-01 as regrava uma vez, de propósito, ao separar os fluxos.
  3. A troca de rumores está em `Story`, não em `Simulation`: `knowledge.Rumores` sai de `Story`. O `Caderno` fica para quando a 0.2 precisar.
  4. Fluxos acrescentados: `derrota` (horas desacordado), `trabalho` (fofoca do trabalho), `encontros:<area>` separado de `combate`.
  5. Teto de linhas depois da P1: `EtravaGame` ≤ 800 (não 600) e `Simulation` ≤ 600 — o que sobra (HUD, balões, ciclo de vida) não tem dono melhor.
  6. Créditos com regra no validador (VT-17): todo título CC BY do manifesto tem de estar em `content/creditos.yaml`.
- **Motivo:** cartão escrito em cima de uma suposição errada sobre o código volta duas vezes (`ORQUESTRACAO.md` §6).
- **Alternativa descartada:** tornar o `Bot` determinístico para usar o hash dele — é mudar comportamento do cliente dentro de uma fase que promete não mudar nada.

## D-144 — O caminho inteiro até a 1.0, relido contra a visão
- **Data:** 2026-11-20
- **Decisão:** a pedido do diretor, relidos inteiros o Ponto Seguro, a lore e o PRD contra o jogo e o plano da Fase E. Novos documentos em `docs/expansao/`: `LACUNAS.md` (o que faltava e para onde vai), `CRONOLOGIA.md` (o ano do mundo sem o jogador, 4 estações de 90 dias, os personagens-motores como arcos de mundo), `GANCHOS.md` (os 30 ganchos, as 6 histórias menores da lore, as exceções misteriosas e as cenas de tom, cada um com versão e tom), `TRILHAS.md` (clima e estações, cenas em grupo, casa, ofício, ritmo Explorador, acesso, ferramentas, lançamento) e `v0.6-a-v1.0.md` reescrito (0.6 Orra, 0.7 Selvar, 0.8 Cantões, 0.9 Nácre visitada, 1.0 com os 7 finais).
- **Escolhas que valem registrar:** a câmera livre e a 1ª/3ª pessoa do Ponto Seguro saem de vez por causa do 2D (DD-60); as 30 civilizações viram 6 jogáveis + ~12 só como dado até a 1.0 (DD-65); o padeiro dos dezessete degraus sai da 0.3 para a 0.7, em Selvar, onde a lore o põe; o mundo pode agir em camada alta desde o dia 1, mas o jogador só vê o que a camada do capítulo deixa.
- **Achado:** a distribuição de tom das histórias novas deixa a 0.3, 0.5, 0.6, 0.8 e 0.9 sem história leve suficiente; `GANCHOS.md` §6 obriga duas leves novas por versão.
- **Pendente:** DD-60 a DD-67 (padrões valem se o diretor não responder).
- **Alternativa descartada:** detalhar já os cartões da 0.6 em diante — nasceriam errados (`README.md`, "Detalhe decrescente").

## D-145 — P0: o que a primeira onda de agentes ensinou
- **Data:** 2026-11-20
- **Achados:** (1) as cópias de trabalho dos agentes nasceram de um commit do V7 (`5e06ed1`), não do `main`: faltavam o `v8_luz.yaml` e o áudio livre, e um teste antigo falhava. Os commits vieram para o `main` por cherry-pick. Os agentes passam a conferir a base antes de começar (regra nova em `.claude/agents/etrava-*.md`). (2) O contrato do P0-04 estava errado: mandava usar `irPerto`, que só olha 2 células; o ponto `57 47` fica dentro do celeiro. O `tp` agora procura em anéis de até 12 células e recusa com aviso. (3) O P0-03 parou certo onde o cartão proibia mexer (`EtravaGame`): o comando de console `creditos` foi feito na junção. (4) O P0-05 não era ajuste de luz: a sombra das árvores vem no sprite e cobre quem passa atrás; vira o P2-07.
- **Decisão:** cartão que precise de um comando de console para a própria captura lista o `EtravaGame` (ou, depois do P1-01, o `ComandosDeConsole`) em "Toca". Na P1 em diante, a conferência passa pelo agente `etrava-verificador` (no P0 o orquestrador rodou a aceitação direto, por ser pequena).

## D-146 — P1: monólitos partidos
- **Data:** 2026-11-20
- **Decisão:** `EtravaGame` 2.292 → 836 linhas (`etrava.client.app`: `Contexto`, `AcoesDoJogo`, `ComandosDeConsole`, `Automatico`, `Apresentador`, `Som`, `Atores`, `Entrada`, `Sessao`); `Simulation` 984 → 501 (`api.AcoesDoJogador` + `MotorDaSimulacao`, `world.TrocaDeArea`, `time.Avanco`, `npc.Agendas`, `knowledge.Rumores`, este saído de `Story`). Comportamento provado igual: 10 crônicas de referência idênticas e 24 capturas `v8` idênticas pixel a pixel depois de cada cartão.
- **Desvios aceitos:** o `EtravaGame` fica em 836 (meta 800): o que sobra é montagem da interface (`create`, `buildUi`) e desenho do HUD (`drawHud`, `drawBalloons`, `drawAvisos`), que viram cartão próprio quando um cartão de HUD da 0.2 precisar. O P1-10 renomeou os métodos movidos para português (aceito; a regra do agente agora manda manter o nome em cartão de mover). Ficou uma constante `SLEEPING` duplicada em `Rumores` e `Story`.
- **Achado de processo:** toda cópia de trabalho de agente nasceu do commit do V7 (`5e06ed1`); a regra de conferir a base (D-145) funcionou em todos os 13 cartões. Um agente (P1-11) terminou sem relatório; a aceitação foi rodada pelo orquestrador.
- **Alternativa descartada:** forçar o `EtravaGame` abaixo de 800 com uma classe "Interface" sem contrato escrito.

## D-147 — P2: rede de segurança
- **Data:** 2026-11-21
- **Decisão:**
  1. **Fluxos de sorteio** (`rng/Fluxos`): `arco:<id>`, `rumores`, `dialogo`, `trabalho`, `encontros:<area>`, `combate`, `derrota`. A condição `chance` cai em `dialogo` mesmo quando aparece numa agenda (hoje só existe em `dialogues/lauro.yaml`); se um arco passar a usar `chance` numa transição, ela não fica no fluxo do arco — rever quando acontecer. As crônicas de referência mudaram de história uma vez, no P2-01 (9 desfechos em 7 das 10).
  2. **Save 7**: `meta.rngStreams` no lugar de `rngState`. O modo legado de um save migrado é a **presença** do fluxo `legado`: nome ainda não criado devolve o gerador `legado` sem se registrar, então salvar e carregar não parte o fluxo. Partida nova não tem `legado`. O cartão foi ampliado para tocar `World.java` (sai o `rng`) e `Fluxos.java`.
  3. **Segunda regravação das crônicas**, só a linha `hash:`: o `stateHash` serializa o save, que mudou de formato. Estágios, horários e desfechos idênticos (conferido no diff). O plano dizia "regravadas uma vez".
  4. **Oclusão mais leve:** `SceneRenderer.OCCLUDED_ALPHA` 0,42 → 0,28. Na grama, o que lavava o jogador era a copa translúcida desenhada por cima, não a sombra assada (o diagnóstico do P0-05 estava errado). A sombra de prop separada (P2-07) entrou mesmo assim: é a ordem certa e custa 1 chamada por quadro.
  5. **Meta do VT-03 de 0,65 retirada:** 112/112 em duas rodadas, menor 0,63 (era 0,60). O piso agora é a roupa contra o chão (a oficina às 21h, sem árvore, dá o mesmo 0,63); subir pede arte, não é da Fase P. O mínimo do teste não mudou.
  6. **Fumaça:** `visitar tudo` fecha conversa e comércio antes de trocar de área (a semente 3 pegava o jogador automático numa conversa e a troca era recusada calada). O jogador automático fica parado durante a visita.
- **Achado de processo:** de novo, todas as cópias de trabalho nasceram em `5e06ed1`; a conferência de base segurou. Cartão que deixa testes vermelhos de propósito (P2-01 até o P2-02) não vai sozinho ao `main`: os seguintes partem do branch dele e a junção é em bloco.
- **Alternativa descartada:** baixar a opacidade de oclusão até a medida dar 0,65 — a figura já se lê bem em 0,28, e abaixo disso a copa some e quem cobre o jogador deixa de existir na tela.

## D-148 — P3: ferramentas de leitura; fim da Fase P
- **Data:** 2026-11-21
- **Decisão:** `gradlew :tools:roteiro [-Pnpc=…]`, `:tools:relatorio` e `:tools:desfechos` prontos. Frases de condição e efeito num só lugar (`tools/LeituraDeRegras`), usadas pelo roteiro e pelos diagramas de arco do relatório.
- **Glossário:** entram Rusk, Tarso, Tobiel, Ivo e Trovão (provisórios, já estavam no conteúdo aprovado no M7). Cadastro, Escritório, Traçado e República ficam como exceção do relatório (cabeçalhos do edital de Caldris).
- **Desvio aceito:** o relatório refaz a coleta de fontes de um fato em vez de chamar o validador (lá a coleta é estado privado montado durante a conferência). Risco: as duas contagens divergirem; hoje batem (nenhuma ramificação com menos de 2 fontes, nas duas).
- **Achado de conteúdo (para a 0.2):** sem o jogador, quase todo arco do Capítulo I cai sempre no mesmo desfecho — só `a1_nalia` (ambíguo 78 %, trágico 22 %) e `h2_divisa` (ambíguo 66 %, leve 34 %) variam. O ET-11 da 0.2 (≥ 2 desfechos padrão leves) hoje só teria `h2_divisa`.
- **Alternativa descartada:** abrir `NarrativeValidator` para expor as fontes — mudar o validador só para servir a um relatório, dentro da fase que prometia não mexer em regra.

## D-149 — 0.2 planejada; arquitetura conferida contra o código
- **Data:** 2026-11-21
- **Decisão:** `docs/expansao/v0.2/PLANO.md` (escopo, conferência, marcos R0–R8, ondas, ET-01 a ET-16, orçamento, corte, riscos) e 41 cartões (`R0.md` a `R4.md`); R5 a R8 com contrato resumido, detalhados ao abrir. Conferência feita por três leituras independentes (subagentes Opus, só leitura): 66 pontos; os que mudam o plano estão em `PLANO.md` §2 (G1–G5, M1–M12, C1–C6, E1–E10, A1–A9), e `ARQUITETURA.md` ganhou uma nota no topo das seções 2–6 e 13.
- **As escolhas que pesam:**
  1. **Save 8 = a 0.2 inteira** (o 7 foi da Fase P); campos novos sempre com padrão quando ausentes, sem salto de esquema dentro da versão. A tabela da §13 desloca (0.3 = 9, 0.4 = 10, 0.5 = 11).
  2. **Campo novo de YAML entra no record no mesmo commit** (o Jackson recusa campo desconhecido e apaga o arquivo inteiro sem erro visível); `ConteudoRealTest` exige zero problemas no conteúdo real.
  3. **Fim do Cap. I tem uma fonte só** (`chapters.yaml`, × ritmo como hoje). A regra de camada do Cap. I não endurece (`claim` não entra: mudaria conteúdo aprovado).
  4. **A carta de Pedra-Mansa é um documento entregue na chegada da caravana**, sem o efeito `approach` (que não existe).
  5. **Escassez vale para compra e venda** (senão abre lucro de ida e volta); `priceMods` ficam em duas camadas (global, política × por lugar).
  6. **`gradlew lutas` antes de mexer no combate**; o combate com lados parte em R4-04a (sem mudar resultado: tabela idêntica) e R4-04b (aliados).
  7. **Conjuntos de atlas (R2-08) condicionais**: na 0.2 só há a região de arte `ferrugem`; entra só se passar de 8 páginas.
- **R0 feito em parte:** R0-01 (5 saves de exemplo: esquema 6 dia 12 e dia 31 com epílogo, da `v0.1.5`; esquema 7 dias 3, 15, 31) e R0-04 (notas na arquitetura). Falta: DD-10 e DD-13 ([trava]) e a prancha (R0-03, depende do DD-10).
- **Processo:** sem o Fable, o planejamento foi partido em etapas e subagentes Opus (conferência em 3 leituras; cartões do R2 e do R3/R4 escritos por cópias do orquestrador e revisados: as ondas R3-c e R4-b tinham arquivo em comum e foram separadas).
- **Alternativa descartada:** escrever os cartões de R5 a R8 já — dependem do portão visual e das respostas do diretor.

## D-150 — Decisões do diretor da 0.2 (R0-02)
- **Data:** 2026-11-21
- **Decisão:** o diretor delegou as decisões ("pode ir tomando as decisões"). Respostas:

| DD | Resposta | Como |
|---|---|---|
| DD-10 [trava] | **A** — Brasa-Velha: cidade das Terras de Ferrugem dentro de uma fundição morta, com entreposto dos Cantões | delegada ao orquestrador |
| DD-11 | A — nome provisório | padrão do plano |
| DD-12 | A — Vessa | padrão do plano |
| DD-13 [trava] | **A** — quatro crianças na carroça de Avel; uma é Mina, em Brasa-Velha | delegada ao orquestrador |
| DD-14 | A — Avel não é alcançado | padrão do plano |
| DD-15 | A — Torek só pelos cobradores | padrão do plano |
| DD-16 | A — epílogo por carta para quem saiu | padrão do plano |
| DD-17 | A — pode sair antes do dia 30 | padrão do plano |
| DD-18 | A — lugar só no mapa depois de ouvir falar | padrão do plano |
| DD-19 | A — a companheira pode morrer (área letal, vulto) | padrão do plano |
| DD-20 | A — Dreamina até 1.200 créditos | padrão do plano |
| DD-21 | A — música nova livre | padrão do plano |

- **Motivo:** DD-10 A é o lugar que a `NARRATIVA.md` §2 já desenha por inteiro (arcos, NPCs, notícias); trocar pediria reescrever a narrativa e parar R2 e R6. DD-13 A dá ao B2 um rastro de Avel sem alcançá-lo (coerente com DD-14) e não confirma nada de camada V2: as quatro crianças são um fato de camada A/V1, dito por gente, nunca verificado no Cap. II.
- **Consequência:** a Mina volta ao R2-05 só como pessoa do R5 (a fatia segue com as quatro pessoas do cartão); nenhum marco para.
- **Alternativa descartada:** C no DD-13 (adiar o B2) — tiraria o único arco que liga a cidade nova à história do protagonista.

## D-151 — Prancha de estilo de Brasa-Velha aprovada com condições (R0-03); R0 fechado
- **Data:** 2026-11-21
- **Decisão:** por delegação do diretor, o orquestrador aprova `docs/visual/ferrugem_cidade/prancha.png`. Rampas novas: `tijolo`, `lousa`, `escoria`, `chapa` — **11 cores novas** (teto 14). Condições para o R2 (casas presas à casca da fundição e com acréscimo fora da caixa; chapa sobretudo enferrujada; Velha ≤ 0,42 de saturação; luva no kit humano) estão no fim do `PRANCHA.md` e valem como contrato do R2-02, R2-02b, R2-03 e R2-05.
- **Créditos:** 120 da Dreamina (4 imagens, teto 150).
- **Desvio aceito:** as construções da prancha saíram de um rasterizador isométrico em Python (`docs/visual/ferrugem_cidade/scripts/iso.py`), não do Blender — o construtor de prédio é contrato do R2-02. Prancha é referência; nenhum sprite do jogo sai desse script.
- **R0 fechado** (R0-01 a R0-04). Como o diretor delegou as decisões e pediu velocidade, o R0 não para sozinho: a prancha vai junto na parada do R1.
- **Alternativa descartada:** refazer a prancha até as casas ficarem boas — o defeito é de forma, e o R2-02 é o lugar de resolver forma no Blender.

## D-152 — R1 em andamento: decisões de junção (R1-01 a R1-08, R1-11, R4-01, R2-01)
- **Data:** 2026-11-21
- **Decisões:**
  1. **Crônicas de referência, só a linha `hash:`, mais duas vezes:** no R1-03 (a flag de lugar visitado mudou de nome, `visitou.lugar.<texto>` → `visitou.local.<id>`, como o contrato pede) e no R1-06 (`chapter = cap2` passa a ser gravado no fim do Cap. I). Estágios, horários e desfechos idênticos nos 10 arquivos, conferido por filtro. O PLANO dizia "crônicas sem mudança no R1"; o que não pode mudar é o mundo, e não mudou.
  2. **A carta de Pedra-Mansa é congelada no dia 30:** o texto montado com `letter:` fica em `world.epilogues["carta_cap1"]` (o mapa do save 8 já existia; sem campo novo). O R3-06 só entrega. Alternativa descartada: montar na entrega, que contaria o mundo do dia da chegada da caravana e não o fim do capítulo.
  3. **Remetente da carta:** "A2 em `fugiu`" do cartão não existe; vale `partiu` ou `averiguacao` (Avel fora da vila) → escreve a taberneira. Sem remetente: opinião da taberneira < 0 e Avel sem condição.
  4. **Migração 7→8 por tabela fixa** dos três textos de `place` do esquema 7 (a migração não tem o conteúdo). `Simulation.VISITED_PLACE` saiu.
  5. **`lutas` (R4-01):** teto = 5 min de combate (não de relógio do jogo); política padrão foge abaixo de 20 %. Empates de 4–10 % nos bandos humanos são fugas que o critério de 25 m não fecha na estrada — medida, não defeito; a comparação do R4 é sempre contra esta mesma régua.
  6. **`recarregar` (R1-11):** telas que guardam o `ContentDb` (itens, caderno, comércio) e os textos de interface ficam com o conteúdo antigo até reiniciar; falas, arcos, fatos e mapa trocam. Suficiente para escrever conteúdo; mexer em `EtravaGame.buildUi` não vale o risco agora.
- **Processo:** cartões em paralelo a partir de branches ainda não juntados (R1-03/R1-04/R1-07 partiram do R1-02) funcionaram; a junção só espera o `verificar` para não mexer na árvore durante o AT-16.

## D-153 — R1 fechado: decisões de junção (R1-05, R1-09, R1-10, R1-12, R2-02)
- **Data:** 2026-11-22
- **Decisões:**
  1. **ET-01 sem `playerChapter` na comparação:** chegar a um lugar fora da comarca abre o Cap. II para o jogador (R1-06). É efeito da chegada, como a área e a flag de visita; o teste confere à parte `cap1` parado e `cap2` na viagem. Alternativa descartada: pôr o destino de teste dentro da comarca (esconderia a interação).
  2. **Lugar de teste com `known: debug`:** a regra das duas fontes (R1-12) pegou o lugar provisório do R1-09, que só o console revela. Valor novo de `known` (além de `start` e lista de fatos), fora da regra; some com o lugar no R5. Alternativas descartadas: dar duas fontes de verdade (conteúdo que o jogador veria, proibido no R1-09); afrouxar a regra.
  3. **Perigo vazio removido:** `perigo_estrada_teste` (0 por hora, sem encontro) não provava nada e a regra 5 o recusa; o trecho de teste fica sem perigo. `dangers.yaml` vazio até o R5.
  4. **Explorador:** o prazo de um arco pessoal "esperando" fica `-2` em `ArcState.deadline` (sem campo novo no save; `pace = -1` já vai e volta em `meta.pace`). Arco pessoal sem fato citado esperaria para sempre: nenhum hoje; vira regra de validador se aparecer. O menu não lembra o Explorador entre jogos (`Settings.contemplativo` é boolean).
  5. **Kit de Brasa-Velha (R2-02):** `Montagem` e `ValidaConstrucoes` passaram a conhecer o tipo `predio` e a pasta `tools/blender/ferrugem_cidade/construcoes` (fora do "Toca", necessário: sem isso o render ia para `natureza/` e o validador não via as fichas). `props.yaml` aceita uma lista de luzes por prop: vale a da variante a.
  6. **`verificar` uma vez para R1-10 + R1-12 + R2-02** juntados em sequência (build verde entre um e outro), para poupar 20 min; se falhasse, separava.
- **Processo:** os agentes da sessão de 2026-11-21 morreram no meio; foram redespachados com o parcial apontado (diff salvo ou a mesma cópia de trabalho) e terminaram sem perda.

## D-154 — R2: decisões de junção (R2-02b, R2-03, R2-04, R2-05, R2-06)
- **Data:** 2026-11-22
- **Decisões:**
  1. **Brasa-Velha é lugar só de console por enquanto (`known: debug`):** o "sem `location:`" do R2-06 era anterior ao R1 e foi revogado. Lugar `debug` fica fora da regra das duas fontes (D-153) e agora também da de mundo conexo; o R6 dá fontes e rota de verdade. Alternativa descartada: rota provisória até a cidade (o cartão proíbe saída para a estrada).
  2. **O quarteirão é apertado (44 × 32 m), não 48 × 40:** a primeira versão lia como aldeia espalhada; a cidade "cresceu dentro da casca de uma fundição morta" (NARRATIVA §2.1). Vielas de 1,5–2,5 m, uma rua torta de 2,4 m, o pátio da escória (mercado) ocupando o resto. A "casca" usa as paredes lisas existentes (com enxaimel) como marcador; a definitiva é do R5.
  3. **Construções mais altas que a tabela:** `bv_casa_pratico` 6,5 m e `bv_casa_tijolo` 7,6 m (tabela: 5 m). Pegadas iguais; vale o `height` do props.
  4. **Construção sem porta (`sem_porta: true`)** na ficha para a Velha e o forno morto (VT-07); o galpão do forno de todos marca a entrada por uma abertura que o construtor ignora.
  5. **Quadro alto:** `nucleo/camera.py` calcula o deslocamento pela maior dimensão, mas o Blender mede pela largura; corrigido só no `predio.py` quando o quadro é mais alto que largo. Quem fizer objeto alto fora do `predio` precisa da mesma correção.
  6. **Sombra curta da Velha (`sombra_tamanho: 6`):** a sombra real de 18 m apagaria a chaminé toda vez que o jogador a pisasse (o cliente esmaece o sprite com o jogador dentro do retângulo).
  7. **Chão procedural:** escória e tijolo saem de `procedurais.py` (`piso_escoria`, `piso_tijolo`), não da textura da Dreamina; rampa `escoria_quente` só com cores existentes (0 cor nova). Tijolo de ~0,33 × 0,17 m (o cartão pedia 0,2 × 0,1: as juntas sumiam). A escória ainda é mais contrastada que o chão de Pedra-Mansa: o VT-03 do R2-07 decide.
  8. **Ferramentas sempre à mão:** `vara_ferro` (Juna) e `caderno` (Garran) entram no kit humano e em `SEMPRE_NA_MAO`; invalida o cache de render de toda a gente (o próximo `renderArt` completo refaz todos; Pedra-Mansa conferida igual, salvo ruído).
- **Voltas:** R2-02 (contrafortes tampando a porta), R2-03 (forno morto não lia como forno), R2-04 (escória lia como asfalto; tijolo sem fiada), R2-05 (Juna lia como criança; caderno invisível), R2-06 (duas: espalhado). Créditos da Dreamina no R2 desde o R2-01: 0.

## D-155 — ET-09 aprovado: a fatia de Brasa-Velha é a direção da arte em massa
- **Data:** 2026-11-22
- **Decisão:** o diretor aprovou a fatia ("ficou muito bom"). Os quatro pontos da parada vão para o R5, como sugerido: (1) escória com manchas menores e menos contraste; (2) marco alto (a Velha) esmaece só até ~0,6 quando cobre o jogador; (3) a casca da fundição em parede de tijolo em ruína, no lugar do enxaimel provisório; (4) luz do forno de todos mais larga à noite. Juna estreita e Dalva escura ficam como estão.
- **Motivo:** nenhum dos quatro impede a leitura (VT-03 32/32); todos são trabalho de arte do R5.
- **Alternativa descartada:** voltar os cartões do R2 antes de abrir o R3.

## D-156 — R3: decisões de junção (R3-01 a R3-07)
- **Data:** 2026-11-22
- **Decisões:**
  1. **Ordem no bloco de hora (R3-01):** `caravanas.hora` roda depois de `spreadRumors` e de `arcs.evaluate`, não "antes dos rumores" como dizia o cartão. A ordem que já existia (rumor, arcos) fica intocada; quem chega numa hora troca rumor na hora seguinte, o que não pesa no ET-08 (2 dias de folga; `NoticiaTest` verde).
  2. **Caixa do comerciante de caravana (R3-02):** só o estoque depende da chegada; o dinheiro do comerciante repõe como sempre. O contrato só falava de estoque; o caixa ficou como era.
  3. **ET-04 depende da semente:** a perda sorteada (40–80 %) faz duas chegadas `roubada` às vezes deixarem o sal pouco acima de 30 %. O teste usa semente fixa; a calibragem (faixa da perda ou `k`) fica para o R7, com a caravana real.
  4. **Pedágio (R3-04):** o cartão dizia "nenhum efeito nem condição", mas faltava comparar uma variável com o dia atual. O orquestrador acrescentou a condição `varDay` e o efeito `setVarDay` (arquivos de junção). Furar o pedágio não é fala nem flag: é atravessar a saída do mato, que agora tem `effects` (`Exit.effects`), e o ato `furou_pedagio` é visto por quem está perto. O validador confere ato e fato desses efeitos.
  5. **Carta (R3-06):** o dia em que a carta foi escrita vai no próprio mapa da carta pendente, não numa marca à parte. Sem caravana em 10 dias, a carta chega por um viajante: nunca fica pendente para sempre e nunca chega duas vezes.
  6. **Ir com a caravana (R3-05):**
     - `caravana:<id>` paga a passagem na partida; `caravana:<id>:trabalho` trabalha a viagem (`hours: trecho`, paga na chegada pelo `finishJob`, proporcional se interrompida). Sem dinheiro e com trabalho, o modo pago vira trabalho. A tela (R3-07) só manda o modo pago; trabalhar por escolha, com dinheiro no bolso, fica para quando a tela for mexida (R6 ou R8).
     - A caravana `parada` que sai em até 1 h conta como esperando: a máquina passa de `parada` a `viajando` no mesmo bloco de hora, então `esperando` nunca seria vista no extremo onde ela parou.
     - **Caravana perdida com o jogador junto:** igual ao roubo. O jogador cai no encontro no trecho e segue a pé; para o mundo a caravana continua `perdida` (2 ciclos). Motivo: o jogador estava lá, o assalto aconteceu com ele; sumir junto com a caravana tiraria o jogador do jogo por dias.
     - Interrupção no caminho segue a viagem a pé: o jogador fica onde está, com o `journey` guardado.
     - Textos das três recusas (`viagem.caravana_nao_esta`, `_sem_dinheiro`, `_sem_trabalho`) postos pelo orquestrador na junção (arquivo fora do "Toca").
- **Alternativa descartada:** voltar o R3-04 para o agente sem a condição de dia (o contrato mandava parar, e ele parou).

## D-157 — R3 aprovado; R4 aberto
- **Data:** 2026-11-22
- **Decisão:** o diretor mandou seguir e delegou as decisões ("qualquer decisão você toma"). As três decisões da parada do R3 ficam como propostas em D-156: caravana perdida com o jogador = emboscada; a tela só oferece ir pagando por enquanto; o ET-04 é calibrado no R7. R4 aberto: R4-02 (vocabulário) anda sozinho; depois R4-03 e R4-04a; depois R4-04b, R4-06, R4-07; depois R4-05; por fim R4-08.
- **Motivo:** o R4-02 toca todos os arquivos de junção; o R4-04a só pode ler `EnemyState.alvo` depois dele.
- **Alternativa descartada:** R4-02 e R4-04a juntos (o R4-04a depende do campo `alvo`).

## D-158 — R4: decisões de junção (R4-05, R4-07) e a meta do R4-08
- **Data:** 2026-11-23
- **Decisões:**
  1. **Morte de aliado (R4-05):** além do critério do jogador (área `lethal` ou inimigo `lethal`), morre também o aliado cuja ficha tem `downs: false`. Quem "conhecia" para a memória = relação declarada em qualquer dos dois NPCs. O `Combat` mudou uma linha (passa o `Story` ao `Aliados`), fora do "Toca": necessário para ato e memória.
  2. **Arrastado (R4-05):** o texto da crônica vem da chave `cronica.arrastado`; o conteúdo real (R6) escreve a frase com o nome dela. Sem aliado de pé, o `defeat` é o de antes (coluna "sozinho" do `lutas` idêntica à linha de base).
  3. **Folha de luta do aliado (R4-07):** se a folha do próprio NPC não tem `cair`, `dano` ou golpe, o cliente usa a folha `personagem.saqueador`. É reserva para NPC de teste: o corpo caído fica com cara de bandido. **A Vessa de verdade nasce no R5 com `papel: saqueador` na ficha do Blender**, e a própria folha dela tem golpe, dano e queda; a reserva não aparece no jogo.
  4. **Comando de depuração `grupo teste [NPC]`, `grupo cair`, `grupo levantar`** (R4-07, fora do "Toca"): faz de um NPC qualquer uma aliada de mentira, para capturas; nenhum dado de companheira no `content/` até o R6. Chaves `grupo.*` em `ui_pt_BR.properties`.
  5. **Meta do R4-08:** a frase da arquitetura ("60 a 75 % de vitória ou fuga bem-sucedida" com aliada na Luta 30) não pode ser lida ao pé da letra: sozinho a Luta 30 já tem 78 a 100 % de vitória + fuga, e a aliada pioraria a luta. Leitura adotada: **com aliada, Luta 30, vitória entre 60 e 75 % contra 3 saqueadores e contra 4 desertores** ("perigoso, mas sobrevivido": costuma vencer, nem sempre). Os 2 lobos ficam fora (sozinho já é 100 %); com aliada, só não podem cair abaixo de 95 %. O `lutas` passa a ler a ficha `aliada_lanca` de `content/allies.yaml` quando ela existe (a embutida fica como reserva).
     **Ajuste na calibragem:** nenhuma ficha põe 3 saqueadores e 4 desertores em 60–75 % ao mesmo tempo (o salto de 3 para 4 inimigos é estrutural). Meta final: a média de vitória das duas lutas de gente em 60–75 %, com 4 desertores ≥ 40 %. Ficha final: vida 62, dano 6,5, perícia 24, foge abaixo de 30 % (média 70,8 %; 96,5 % e 45 %). Relatório em `docs/expansao/v0.2/lutas_r4.md`.
- **Alternativa descartada:** vitória + fuga em 60–75 % (a aliada deixaria o jogador pior do que sozinho); trocar a folha do aliado caído pela própria em pé (parece que ela não caiu).

## D-159 — R4 aprovado; R5 aberto com 18 cartões
- **Data:** 2026-11-23
- **Decisão:** o diretor mandou continuar ("continua"): as três decisões da parada do R4 ficam como em D-158. Cartões do R5 escritos em `docs/expansao/v0.2/R5.md` (R5-01a a R5-17, quatro ondas). Pontos de escolha:
  1. **Vessa continua `papel: comum`** e ganha golpe, dano e queda por `animacoes_extra` (R5-09): o papel saqueador tiraria `sentar`, `conversar` e `dormir`, que ela usa como pessoa. Corrige o que D-158 §3 dizia.
  2. **As construções do R2 não são refeitas**; "Cadinho, entreposto, casa do prático" do resumo do PLANO §6 já existem. O que falta da cidade: portão, casa da Rota, casa dos fornos, fornos mortos `b`/`c`/sete, casca de tijolo em ruína (D-155 §3), paliçada.
  3. **O mapa da cidade inteira** (~96 × 72 m, a fatia no mesmo lugar) entra no R5 (R5-13): o resumo do PLANO não o listava, mas sem ele não há onde pôr as construções nem as agendas do R6.
  4. **Dezenove pessoas** = Mina, Belmiro, Rede, Teodoro, Quirino; Abdon, Silvana, Tisa, Vicente, Rui; Nonô, caravaneira, dois guardas, carroceiro; Caolho; três desertores. Guardas e desertores com `papel: saqueador` (lutam).
  5. **Itens:** 25 ícones no R5 com IDs provisórios; a entrada em `items.yaml` é do R6, que pode deixar de usar algum.
  6. Dreamina no R5: teto de 500 créditos (retratos 300, mapa da região 200).
- **Alternativa descartada:** refazer as construções do R2 junto com a massa (aprovadas no ET-09; refazer só por pedido).

## D-160 — R5-15: retratos de camada A aceitos de primeira
- **Data:** 2026-11-24
- **Decisão:** os 5 retratos de Brasa-Velha (Juna Calder, Garran, Mina, Belmiro, Rede Saran) saíram de uma rodada só (`tools/dreamina/retratos_r5.sh`, 5 × 30 = 150 créditos; total da 0.2: 360 de 1.200) e ficam como estão. O fundo muda de "aldeia rural" para "cidade de fundição de tijolo e ferro" no prompt; o resto do estilo é o do M7. Prancha ao lado de 4 de Pedra-Mansa em `docs/capturas/r5/retratos_r5.png`. Sem passe de Pixelorama: o importador já põe na paleta e nenhum pixel pediu retoque.
- **Diferenças aceitas (como no D-114):** a Juna sai de pele média, a ficha diz `pele_escura`; o lenço do Garran é de um azul mais vivo que o do sprite. Nenhuma atrapalha reconhecer.
- **Alternativa descartada:** gerar de novo a Juna para acertar a pele (30 créditos por um detalhe que o retrato de 96 × 128 quase não mostra).

## D-161 — R5: desvios aceitos na junção (R5-07, R5-11, R5-13, R5-14, R5-16)
- **Data:** 2026-11-24
- **Decisões:**
  1. **Portão de Brasa-Velha ao sul**, perto do canto sudoeste, e não a oeste (R5-13): o `bv_portao` só existe largo em x (não há `_y`) e a fatia ocupa o canto noroeste. A casa da Rota fica junto dele. Um portão a oeste pede a variante `bv_portao_y` (cartão de arte, se o diretor quiser).
  2. **Guardas da caravana com a lança comprida** da Vessa (`lanca`), não a `lanca_curta` (R5-07): a curta não está em `SEMPRE_NA_MAO` do render e some da mão. **Nonô sem fuligem no rosto**: não há peça para isso.
  3. **Spawns das portas a 1,9 m da face**, não a 0,7 m (R5-13): o spot da porta fica a 0,7 m e o `EXIT_RANGE` é 0,9 m; mais perto, quem sai do interior entraria de novo na hora.
  4. **Cartões novos na conferência:** R5-11b (casca de tijolo dos interiores: saíram com o enxaimel de Pedra-Mansa) e R5-14b/R5-14c (o "mato" da estrada eram centenas de fardos de feno; o jogo não tinha água: `tile.agua` e `tile.agua_rasa` novos, o rio do vau renomeado no tileset como a escória).
  5. **Mapa da região (R5-16):** a aba Região desenha a `map` da região (`ilustracao.mapa_regiao`); o `mapPos` dos cinco lugares foi refeito sobre o desenho. A 1ª geração pôs o vau num ramo fora do caminho e foi descartada (2 × 60 créditos). Dreamina na 0.2: 480 de 1.200.
  6. **`ChaosTest`** salva a cada 1/60 passos em vez de 1/150 (R5-14): com o conteúdo novo, a semente 2 ficava sem nenhum salvamento. O teste fica mais exigente, não menos.
- **Alternativa descartada:** mover a fatia do R2 para abrir espaço a oeste (as coordenadas do VT-03 e as capturas aprovadas mudariam).

## D-162 — R5-17: atlas em 7 páginas; os conjuntos por região (R2-08) ficam para a 0.3
- **Data:** 2026-11-24
- **Decisão:** com toda a arte da 0.2, o atlas tem 266 sprites em **7 páginas** indexadas de 8192² (+ 1 RGBA): acima do aviso (6), abaixo do teto (8) do `v0.2/PLANO.md`. Pela regra do PLANO §5 (R2-08 só entra no R5 se passar de 8), os conjuntos de atlas por região vão para a 0.3, quando Caldris trouxer o segundo conjunto. O desempenho não pede antes: bench em 1920 × 1080, Brasa-Velha inteira à noite vista de longe, 864 FPS de média e 521 no 1 % pior, 37 chamadas por quadro.
- **Também:** tarefa `gradlew :game-client:bench -Parea=… -Pcmds="…;…"` (tela cheia, `--debug` para os comandos), para não medir à mão.
- **Alternativa descartada:** fazer o R2-08 agora "por garantia" (mexe no manifesto de asset e no `core-sim` sem necessidade medida).

## D-163 — R5 aprovado; moinho com as pás fora do beiral; R6 aberto
- **Data:** 2026-11-24
- **Decisão:** o diretor mandou continuar depois da parada do R5, com um defeito apontado: as pás do moinho de Pedra-Mansa (`casa_moinho`) entravam no telhado. As quatro aprovações da parada do R5 ficam como propostas (cidade e estrada como direção do R6; portão ao sul; guardas com a lança comprida e Nonô sem fuligem; atlas em 7 páginas).
  1. **Moinho:** em `tools/blender/construcoes/casa.py`, o cubo das pás sai a `beiral + 0,45 m` da parede (antes 0,25 m, menos que o beiral de 0,3 m) e ganha um eixo de madeira até a parede. Campo opcional `pas.afastamento` para quem quiser outro valor. Só o sprite `casa_moinho` mudou (quadro 492 × 349 → 507 × 357, âncora ajustada; pegada igual).
  2. **R6 aberto:** cartões em `docs/expansao/v0.2/R6.md`.
- **Alternativa descartada:** encurtar as pás (o moinho ficaria fraco na silhueta da vila).

## D-164 — Abertura do R6: decisões de formato
- **Data:** 2026-11-24
- **Decisão:** as dez decisões da §0 de `docs/expansao/v0.2/R6.md`. As principais:
  1. Arco que começa tarde = estágio `dormente` com prazo (o motor não tem `startDay`).
  2. **O fato ganha `chapter:`** (padrão `cap1`), e o validador confere cada fato contra as camadas do capítulo dele; hoje só olha o `cap1`, o que barraria o "eram quatro" conferido do Cap. II.
  3. **Balanço da estação** entra reaproveitando o epílogo (mesmo formato, mesma entrega); é o primeiro da ordem de corte.
  4. `CapituloTest`: em vez de exigir `letter` nulo, exige que ou nenhum ou todos os fragmentos tenham `letter`.
  5. Cão de guarda usa a folha do lobo até um cartão de arte no R8; o desertor usa `desertor_a`.
  6. Nomes novos, provisórios: **Tavo** (o fundidor que criou Mina, morto) e **Ezequiel** (morto do forno, só citado). A NARRATIVA não dava nome a eles e as falas pedem.
- **Alternativa descartada:** campo `startDay` no arco (mexe no motor sem necessidade; o estágio dormente já funciona em `h4_posto` e `e3_sacerdote`).

## D-165 — R6 na junção: o Cap. II anda em paralelo desde o dia 1; referências do Cap. I regeradas
- **Data:** 2026-11-24
- **Decisão:**
  1. **Os arcos do Cap. II correm no mesmo relógio do mundo** (dias do mundo, D-164 §1): J2, J3 e J4 chegam a desfecho já nos primeiros 30 dias, enquanto o jogador vive o Cap. I. Coerente com "o mundo não gira em torno do protagonista". As crônicas de referência do Cap. I (`core-sim/src/test/resources/referencia/`) foram regeradas: **todo evento do Cap. I ficou idêntico**; só mudou o hash (cobre todos os arcos, por contrato de save) e entraram as linhas dos arcos novos. Leitura do ET-03: "os eventos do Cap. I não mudam", não "o arquivo não muda".
  2. **Nenhum estágio inicial tem crônica** (tirada de `b1_rota`, `b3_sal`, `j2_mapas`, `v1_vessa`): senão o dia 1 do Cap. I abria com notícia de Brasa-Velha.
  3. **R6-01b** (criado na junção): testes de contagem (arcos, NPCs, inimigos, encontros) atualizados; retrato só é exigido de NPC com `dialogue` (o mesmo critério do `ContentValidator`); `BalancoTest` usa cópia do conteúdo sem o `balanco_cap2.yaml`; `at13` pula os arcos do Cap. II, que não chegam a desfecho em 30 dias (o ET-15 do validador os cobre).
  4. **Desvios aceitos dos cartões:** o nó de comparar da Mina só abre com `eram_quatro` (o `avel_levou_as_criancas` tem uma fonte só, RF-123); a Juna ramifica por flag de arco, não por `knows`, pelo mesmo motivo; a Vessa sai no primeiro roubo (o `companion` não conta reincidência); o fato `garran_serviu_com_vessa` fica só em `facts/v1_vessa.yaml`; a cobrança no portão custa 2 moedas a pé.
- **Alternativa descartada:** prender os arcos do Cap. II até o fim do Cap. I (o motor não tem `startDay`, e Brasa-Velha ficaria parada esperando o jogador).

## D-166 — R6: junção da onda 3 parcial e do R6-06
- **Data:** 2026-11-25
- **Decisão:**
  1. **Lugares da estrada revelados por conversa no Posto.** O R6-06 deu dois fatos por lugar, mas cada um só com NPC que sabe; a regra RF-123 pede **um** fato com duas fontes **para o jogador**. Entraram duas conversas ambientes no Posto (`cobre_para_leste`, Ibbo e o viajante ao meio-dia; `a_ponte_que_caiu`, Vessa e Ibbo ao fim da tarde) com `brasa_velha_funde_cobre`, `estrada_um_dia` e `vau_ponte_caida`. Os três lugares perderam o `known: debug`.
  2. **Retratos da camada B emprestados, provisórios.** Os 10 NPCs de camada B de Brasa-Velha (Ilda, Teodoro, Quirino, Dalva, Abdon, Silvana, Tisa, Vicente, Rui, Nonô) usam o retrato de outro, marcado `provisório (D-166)` na ficha. A regra do validador fica (todo NPC com fala tem retrato, como no Cap. I). **Os 10 retratos próprios são cartão de arte do R8** (Dreamina + Pixelorama, ~300 créditos estimados).
  3. **O robô `trabalhador` não cruza viagem.** O atalho `EnterArea` do `WorkerPolicy` só vale no lugar atual e entre os lugares de partida (a vila e o Posto); o trabalho novo `fole_forno` levava o robô a Brasa-Velha sem viagem. Com isso, as 10 crônicas de referência do Cap. I ficaram com **todo evento do Cap. I idêntico**; entram só as linhas dos arcos novos e da caravana do sal.
  4. **A Tisa volta com flag:** a denúncia na fala da Rede agenda, em 240 h, `present` **e** `setFlag tisa_voltou` (a agenda dela lê a flag).
  5. **`p1_taxa` sem crônica no estágio inicial** (D-165 §2).
  6. **Gancho de chegada inteira:** `cargo[].intact` (lista de efeitos) roda quando a carga chega sem assalto ao seu destino; a caravana do sal soma `sal_chegou_inteiro` em Brasa-Velha (B1 e B3 leem). Só o hash das referências mudou.
  8. **O lugar que Avel diz (B2, A2 = `confessa`):** "Caldris", a região, sem cidade. A NARRATIVA pede "um nome de lugar" e não diz qual; Caldris já é da lore, aponta para a 0.3 (Fornal fica lá) sem fechar onde está a quarta criança.
  9. **B3: a chegada da caravana saiu da transição e foi para o sorteio do prazo de `sem_sal`** (peso 2; +1 com `protecao_da_rota` ≥ 0,5; +3 se o jogador serviu de guarda). A caravana do sal passa quase todo dia e a transição dava `caravana_chega` em 100 % das sementes; agora, 60 d × 20: leve 35 %, ambíguo 55 %, trágico 10 %. `braco_perdido` só exige a caravana fora da cidade no fim do prazo.
  7. Testes: contagens (arcos 32, inimigos 5, encontros 12; mercadores e trabalhos viram mínimo), `at13` pula os arcos do Cap. II por prefixo (`b*`, `j*`, `f*`, `p1_`, `v1_`), `CaravanaTest` assume a caravana do sal, teste da tela de viagem limpa as caravanas reais.
- **Alternativa descartada:** fazer os 10 retratos agora (o R6 é de conteúdo; os retratos não mudam fala nem agenda) e contar fonte de NPC (`learn who: npc`) como fonte do jogador (afrouxa a RF-123 para todo o jogo).

## D-167 — NPCs não ficam um em cima do outro
- **Data:** 2026-11-25
- **Decisão:** relato do diretor: em Pedra-Mansa, às vezes dois NPCs ficam no mesmo ponto exato (dois blocos de agenda com o mesmo `at`), e não dá para ver nem conversar com os dois. Correção no núcleo (`Agendas.separar`, chamada a cada passo): na área carregada, NPC parado a menos de 0,4 m de outro anda até a vaga livre mais perto, numa roda em volta (0,9 m e 1,6 m, 8 direções, em ordem fixa; o primeiro da lista fica no ponto). Determinístico; fora da área carregada nada muda. `SeparacaoTest`: dois postos no mesmo lugar se afastam; um dia inteiro na vila sem ninguém empilhado (os dois falham sem a correção). Referências: só o hash mudou.
- **Alternativa descartada:** espalhar os pontos nos mapas (não resolve agenda nova nem conjunto trocado por arco) e afastar só no desenho do cliente (a conversa continuaria pegando o NPC errado).
- **Adendo (VT-03):** com gente parada no ponto `rua` de Brasa-Velha à tarde e à noite, a grade `brasa_rua` reprovou 7 de 32 (a moldura de "chão em volta" pegava os NPCs). O VT-03 mede jogador contra chão; a grade foi para a mesma rua de escória, 4 m a oeste (`tp 32 17`): 144 medidas, 0 falha, pior destaque 0,63. Um ponto 4 m ao sul (`tp 36 21`, chão de tijolo) reprovava 10: descartado.

## D-168 — R6 aprovado; R7 aberto
- **Data:** 2026-11-25
- **Decisão:** o diretor respondeu "continua" à parada do R6: R6 aprovado, com D-165, D-166 e D-167. R7 aberto com os cartões de `docs/expansao/v0.2/R7.md`. Decisões de abertura: (1) Brasa-Velha, o vau e a estrada formam a comarca `cobre` (sair de Pedra-Mansa abre o Cap. II, como a ARQUITETURA pede; antes as três estavam em `pedra_mansa` por provisório do R2); (2) flag `esteve_fora` e var-dia `saiu_da_comarca` postas pelo motor, lidas pelas falas de ausência; (3) política `viajante` do jogador automático para o ET-10; (4) Sena acampa no vau a partir do dia 31, e Aurel e Avel lá em A2 = `averiguacao` (NARRATIVA §2.2 e §2.3, que o R6 não cobriu); (5) guardas da caravana passam a `members`.
- **Alternativa descartada:** deixar a comarca única (Cap. II só no dia 30) e marcar "esteve fora" por `knowsPlace` (vale para quem só ouviu falar do lugar).

## D-169 — R7 na junção
- **Data:** 2026-11-25
- **Decisão:**
  1. **Arco `v0_acampamento`** (em vez de mexer no A2, que é do Cap. I): no dia 31 devolve Sena (sempre) e, com A2 em `averiguacao`, Aurel e Avel ao mundo; as agendas do R7-04 os põem no vau. O A2 manda os três embora de vez, e o motor ignora a agenda de quem partiu (achado do R7-04).
  2. **A ausência é comentada primeiro:** Marta, Gil e Ibbo falam da ausência na primeira conversa depois de `esteve_fora`, antes do assunto da taxa. Antes, o comentário esperava a taxa resolvida (dia ~40) e quem volta no dia ~33 ouvia silêncio (ET-10).
  3. **Caravana do sal parada 22 h** (ARQUITETURA §3.1), não 8: chegava a cada 20 h e enchia a crônica. Desfechos 60 d × 20 por estágio: B1 pacto 95 % / recusa 5 %; B2 oren_leva_resposta 55 % / mina_some 45 %; B3 caravana_chega 35 % / sal_de_fora 20 % / racionado 40 % / braco_perdido 5 %; p1_taxa grão 30 % / resmungando 50 % / manda_embora 20 %. Cap. I igual.
  4. **Ler a carta mostra a carta.** O texto montado (carta do Cap. I, carta do balanço) ficava no mundo e a tela mostrava a descrição do item; `WorldView.documentText` e o cliente usam o texto guardado. Defeito que vinha desde o R3-06, achado na captura `r7`.
  5. **Textos:** "A caravana A caravana do sal" (crônica) e "A a caravana do sal" (aviso) corrigidos.
  6. **Robô `viajante`** dorme no Cadinho; antes dormia no entreposto, que o cão guarda à noite, e era derrotado quase toda madrugada (R7-02 voltou uma vez).
- **Alternativa descartada:** devolver Sena e Aurel por efeito agendado dentro do A2 (mexe em arco do Cap. I e nas referências).

## D-170 — R7 aprovado; R8 aberto
- **Data:** 2026-11-25
- **Decisão:** o diretor respondeu "continua" à parada do R7: R7 aprovado, com D-168 e D-169. R8 aberto com os cartões de `docs/expansao/v0.2/R8.md`. Decisões de abertura: (1) retratos próprios para os 14 emprestados (teto 490 créditos; total da 0.2 ≤ 970 de 1.200); (2) folha própria para o cão de guarda; (3) estacas no vau quando o F2 sai (`keyed` + `setProp estacas_vau`); (4) sem o R2-08, o "troca de região ≤ 3 s" do ET-12 vira "chegada de uma viagem ≤ 3 s"; (5) ET-13 pelo robô do cliente, que passa a viajar; a sessão humana de 3 h vai para o playtest (L2).
- **Alternativa descartada:** deixar os retratos emprestados na 0.2.0 (o playtest veria rostos repetidos em gente diferente).

## D-171 — Junção do R8: retratos aceitos, Pedra-Mansa fora do destino do robô, `viajar … seguir`
- **Data:** 2026-11-26
- **Decisão:** (1) os 14 retratos do R8-01 saíram na primeira tentativa (14 × 30 = 420 créditos; total da 0.2: 900 de 1.200) e ficam como estão, sem Pixelorama; diferenças aceitas: o boné do carroceiro saiu marrom (a ficha diz azul), a cartola do Teodoro é a da ficha. (2) Pedra-Mansa não tem saída de viagem (chega-se a pé a partir do Posto); o robô do R8-04 às vezes sorteia `pedra_mansa` e o jogo recusa, o que ele registra e segue — fica assim, porque é o que o contrato pede ("se o jogo recusar, registra e segue") e a tela de viagem do jogador já só oferece lugares com rota. (3) Para as capturas da viagem inteira, o console ganhou `viajar LUGAR seguir`, que manda seguir nas paradas do caminho como o jogador faz na tela de viagem (só `--debug`). (4) ET-12 "chegada de uma viagem" medida como o quadro em que a área muda (linha `ÁREA a -> b` no log): simulação, carga e primeiro desenho no mesmo quadro.
- **Alternativa descartada:** dar ao robô só destinos com rota a partir de onde está — mudaria o contrato do R8-04 sem ganho para o ET-13.

## D-172 — R8 aprovado; 0.2.0 fechada; nada de robô novo nem resistência longa por enquanto
- **Data:** 2026-11-26
- **Decisão:** o diretor respondeu "continue" à parada do R8: R8 e D-171 aprovados, etiqueta `v0.2.0`. A rodada de 3 h do robô (ET-13) **sai** da 0.2 sem ser refeita: o diretor não quer gastar agora com robô que joga nem com sessões longas de verificação ("talvez no futuro, quando o jogo estiver finalizado"). O `gradlew verificar` existente continua como portão; o robô fica como está, sem ampliações. Nos planos das próximas versões, critérios desse tipo vão para a 1.0.
- **Alternativa descartada:** refazer a rodada de 3 h antes de fechar (a de 10 min passou e a de 15 min não mostrou subida de memória).

## D-173 — 0.3 aberta: plano enxuto e decisões do diretor pelo padrão
- **Data:** 2026-11-26
- **Decisão:** `docs/expansao/v0.3/PLANO.md` escrito (marcos F0–F8, FT-01 a FT-12, teto de 900 créditos), sem a conferência em três leituras contra o código que a 0.2 teve: cada marco confere o seu pedaço ao abrir (D-172). Por delegação, padrões de `DECISOES-DO-DIRETOR.md` §3: DD-30 a segunda origem é Fornal; DD-31 a 0.3 antes da 0.4; DD-33 o protagonista de cada origem existe como morador comum nas outras; DD-34 níveis de Fornal são áreas ligadas por escada; DD-35 a moeda de Caldris entra aqui. **DD-32 (portão visual de Caldris) fica com o diretor**, depois da prancha do F0-03.
- **Alternativa descartada:** cartões de F1 a F8 escritos agora — nascem errados antes do portão visual e do F1 (README da expansão).

## D-174 — Portão visual de Caldris (DD-32) aprovado por delegação; F0 fechado
- **Data:** 2026-11-26
- **Decisão:** o diretor delegou as decisões da 0.3 ("sobre as decisões você toma"). A prancha `docs/visual/caldris/prancha.png` é aprovada com as condições do fim de `PRANCHA.md` (tijolo menos roxo que a referência; luz de gás nunca laranja; Fundo com 3+ andares ou chaminé viva; ficha de turno de latão no kit humano). 14 cores novas propostas (teto 22), gravadas só no F2. Prancha enxuta: referências e rampas, sem rasterizador isométrico; a prova de silhueta fica para o F2. Dreamina: 120 créditos (0.3: 120 de 900). Saves do esquema 8 gravados (F0-02). Também: o robô pode ser atualizado ao longo do projeto quando for barato (o diretor esclareceu D-172), mas a resistência de horas segue fora.
- **Alternativa descartada:** prancha isométrica em Python como a do R0-03 (~1.000 linhas de script) — o F2 faz a mesma prova com o kit de verdade.

## D-175 — Junção do F1: origens no motor na parada
- **Data:** 2026-11-27
- **Decisão:** F1 fechado para a parada. A volta do câmbio paga 80 % (o cambista ganha na volta, não na ida). Quem joga outra origem encontra o aprendiz em Pedra-Mansa como morador comum, com 3 conversas curtas com o Avel (`standIn`). Fornal fica `available: false` (só com `--debug`) até ter conteúdo (F5/F6). O correio entra com `news.yaml` sem portador real, para não mudar as crônicas do Cap. I. O aviso do jogo anterior que sobra depois do comando de depuração `origem` fica registrado e não é corrigido (não acontece pelo menu).
- **Alternativa descartada:** liberar Fornal na tela agora: seria uma sala vazia com o sprite do aprendiz.

## D-176 — F1 aprovado; F2 aberto (a fatia de Fornal)
- **Data:** 2026-11-28
- **Decisão:** o diretor respondeu "continua" à parada do F1: F1 e D-175 aprovados (câmbio de volta a 80 %, aprendiz como morador comum, Fornal `available: false`). Cartões do F2 em `docs/expansao/v0.3/F2.md`: pasta própria `tools/blender/caldris/` com tipo `predio_caldris` (não estende o `predio` de Brasa-Velha, para não arriscar a arte aprovada); 5 construções, 3 objetos de rua, 2 terrenos, 4 pessoas (o operário é o sprite do jogador da origem); área `fornal_fundo` ligada à `fornal_oficina`. Nomes de NPC ficam para o F6 (IDs por papel). Teto de 90 créditos no F2.
- **Alternativa descartada:** acrescentar andares ao `predio.py` de Brasa-Velha — mexe no construtor de arte já aprovada.

## D-177 — Junção do F2: a fatia de Fornal na parada (portão visual)
- **Data:** 2026-11-28
- **Decisão:** F2 na parada. (1) O lado sul da rua do Fundo fica **baixo** (parapeito com caixotes, bancas e postes, o Fundo descendo): um prédio de 10 m ao sul cobre ~15 m de chão na tela e a rua sumia; a densidade vertical fica no lado norte e no fundo da rua. (2) O vapor das construções `fn_*` sai branco-frio (`vapor`), pela lista própria no `Ambiente`. (3) A origem que não usa `personagem.aprendiz` desenha a própria folha, sem as roupas e camadas de mão do `config/jogador.yaml` (eram do aprendiz e apagavam o operário); camadas do operário ficam para quando a origem for jogável (F4/F5). (4) A laje e o paralelepípedo aceitos como estão (o paralelepípedo com `k` 1,25). Dreamina no F2: 90 créditos (0.3: 210 de 900).
- **Alternativa descartada:** fachadas dos dois lados com a oclusão cuidando (testada: o jogador ficava sempre atrás de uma parede transparente).

## D-178 — Portão visual de Caldris aprovado; F3 aberto
- **Data:** 2026-11-28
- **Decisão:** o diretor respondeu "continua" à parada do F2: FT-10 e D-177 aprovados (lado sul do Fundo baixo, vapor branco-frio, operário com a própria folha). Arte em massa de Caldris liberada para o F5. Cartões do F3 em `docs/expansao/v0.3/F3.md`: conjuntos de atlas pela pasta da **ficha** (as construções de Caldris dividem a pasta de PNG com Brasa-Velha); figurantes de fluxo no `core-sim` com fluxo de sorteio próprio, fora do save e do hash; 8 aparências de Fornal só com `parado` e `andar`. O `verificar` que o F2 não terminou roda na junção do F3.
- **Alternativa descartada:** figurantes só no cliente — a §8 da arquitetura quer posição na simulação para a rua cheia contar como testemunha (0.5).

## D-179 — Junção do F3: lote de 12 páginas, interiores no `comum`; F3 na parada
- **Data:** 2026-11-28
- **Decisão:** as folhas de personagem no atlas `comum` somam ~1,8 página; com `ferrugem` (7) a vila passaria do lote de 8 (D-140). Em vez de dividir `ferrugem` ou recortar bordas de quadro, o lote sobe para **12 páginas** (`paleta.frag` com `u_pag8..u_pag11`; o shader usa 13 unidades, o mínimo do GL é 16; com menos de 13 cai para 8 com aviso). Vila: 9 páginas; Fornal: 3. A pasta de ficha `interiores` passa a `comum` (as paredes de interior aparecem nas duas regiões). Figurantes com `papel: camada` (o validador não tem `figurante`). Chamadas por quadro: vila 64 → 16; Fundo com 60 figurantes + 20 figuras 174 → 12.
- **Alternativa descartada:** recortar a borda transparente de cada quadro (ganho incerto, mexe no desenho) e dividir `ferrugem` em dois conjuntos (reabre o F3-01).

## D-180 — F3 aprovado; F4 aberto (sistemas da origem); desgaste por tipo de item
- **Data:** 2026-11-28
- **Decisão:** o diretor respondeu "continua" à parada do F3: D-179 aprovado. Ele notou que Fornal "ainda está bem básica": está certo, o F2 era a fatia de prova (uma rua); a cidade inteira (Fundo e Meio completos, interiores, o Alto ao fundo, escadas, NPCs com agenda de turno) é o **F5**. A ordem do plano fica (F4 antes do F5): os lugares do F5 (quarto alugado, fábrica, assembleia) precisam das regras do F4 para não virarem cenário vazio. Cartões do F4 em `docs/expansao/v0.3/F4.md`. (1) **Desgaste por tipo de item** (`World.desgaste: item → 0..100`), não por exemplar: o inventário é `item → quantidade` e virar instância mexeria em mochila, comércio, contêiner e save de uma vez. (2) **Reputação por grupo** é valor guardado (efeito e condição `group`), separada da `reputation` antiga (média de opiniões), que fica como está. (3) Campos novos entram no **esquema 9** com padrão (a 0.3 não saiu). (4) Conteúdo do F4 é de prova, na oficina provisória e no Fundo; o F5 põe os lugares, o F6 o texto.
- **Alternativa descartada:** inverter F4 e F5 para encher a cidade primeiro — fica bonito antes, mas o F5 teria de voltar a cada lugar quando turno, aluguel e assembleia chegassem.

## D-181 — Junção do F4: retrato do Blender no lugar da Dreamina; cena de grupo não modal; F4 na parada
- **Data:** 2026-12-09
- **Decisão:** (1) A Dreamina recusou o retrato do supervisor (Seedream 5.5 pede VIP; o modelo sem VIP respondeu "sem créditos"). Retratos novos passam a sair de um **busto do próprio personagem no Blender** + pixelizador (`tools/blender/retratos/`); os 43 retratos da Dreamina ficam. A Dreamina é tentada de novo quando houver crédito. (2) A **cena de grupo não é modal**: o jogador anda e o mundo corre; a caixa só aparece quando há escolha, com o prazo contando (F4-08). (3) Grupos no caderno por **palavra** (hostil ≤ −50, desconfiado ≤ −15, neutro < 15, confia < 50, dos seus ≥ 50); aparecem os da região da origem e os que saíram do começo (F4-07). (4) O supervisor do turno vira NPC (`fn_supervisor`) com 3 falas; o turno é na caldeiraria do Fundo. Começos: turno 10, guarda −5 (o `GrupoReputacaoTest` ajustado ao 10). (5) A caixa de aluguel usa a arte do caixote até o F5. Crônicas do Cap. I: todo evento igual, só `hash:` regravada (NPC novo).
- **Alternativa descartada:** retrato pintado por script em Python/Pixelorama sem modelo — não casa com o sprite e não escala para os NPCs de Caldris do F5/F6.

## D-182 — Retratos: o diretor gera em IA externa a partir de prompt pronto
- **Data:** 2026-12-09
- **Decisão:** o diretor reprovou o retrato do Blender ("da forma que está não rola"). Retratos novos: eu escrevo prompt, estilo, proporção e caminho em `docs/arte/retratos-prompts.md`; o diretor gera na IA que quiser, salva em `arte-bruta/retratos/<id>.png`, e `importPortraits` reduz para 96×128 na paleta. O provisório do Blender (`renderRetrato`) fica só até a imagem chegar e é substituído sozinho; a origem dos retratos antigos (Dreamina) é preservada no manifesto. A outra via (pixel art mais realista por ferramenta/skill local) fica em aberto.
- **Alternativa descartada:** seguir com o busto do Blender — boneco 3D ao lado de retratos pintados.

## D-183 — F4 aprovado; retrato vazio até a imagem do diretor; F5 aberto com o elenco de Fornal
- **Data:** 2026-12-11
- **Decisão:** (1) O diretor mandou seguir: o F4 e D-181/D-182 ficam aprovados. (2) Enquanto a imagem não chega, o retrato de quem não tem é **vazio** (PNG escuro liso 96 × 128, `source: "Vazio: …"` no manifesto), não o busto do Blender; `importPortraits` troca o vazio como trocava o provisório. O `fn_supervisor` já passou para o vazio. (3) F5 em `docs/expansao/v0.3/F5.md`, com o elenco de Fornal (11 nomeados: Brenn Hask, Ilka Morn, Tavo Gerst, Jonas e Emil Kell, Rosa Trenk, Wern Adal, Hedda Lom, Gaspar Ruhl, Nena, Cabo Varn), nomes no padrão de Caldris (Juna Calder, Aurel Dask, Mara Voss). O começo e o aluguel saem da oficina provisória para o quarto do cortiço; a oficina ganha a bancada.
- **Alternativa descartada:** xadrez de asset ausente no diálogo (parece erro) ou esconder a moldura (muda o layout da conversa).

## D-184 — Junção do F5: paredes de Caldris, o Alto além de um vão, agenda sem dia da semana
- **Data:** 2026-12-11
- **Decisão:** (1) Os interiores de Fornal usam um conjunto de paredes próprio (`paredes_caldris`: o tijolo de Brasa-Velha na rampa e textura de Caldris, opção `cultura: caldris` em `interiores/paredes.py`); o enxaimel de Pedra-Mansa saiu de Fornal. (2) O Alto fica do outro lado de um **vão sem chão** ao norte do Meio: lê como longe e alto, e não como prédio vizinho. (3) O motor não tem condição de dia da semana; no F5 a assembleia acontece todo dia (Trenk na tribuna das 18 às 21) e os moradores trabalham no domingo. A condição `weekday` entra no F6, que precisa dela para a assembleia de quarta e a greve. (4) Atividades de agenda sem animação (`falar`, `rondar`) viram `conversar` e `vigiar`.
- **Alternativa descartada:** abrir um cartão de código no F5 só para o dia da semana — o F6 mexe na mesma agenda e no mesmo motor.

## D-185 — F5 aprovado; F6 e F7 correm juntos, com agentes em paralelo
- **Data:** 2026-12-11
- **Decisão:** O diretor mandou continuar (aprova D-184 e o F5) e pediu para "englobar mais coisas para finalizar logo". O F6 (conteúdo) e o F7 (clima, calendário, integração) viram um marco só, com uma parada no fim (`v0.3/F6.md`). Os cartões rodam em duas levas de agentes em worktrees separados; arquivos compartilhados (glossário, textos, notícias, capítulos) ficam com o orquestrador na junção, e a referência das crônicas é regravada uma vez só, depois da junção. No máximo 4 agentes por vez (D-179, memória).
- **Alternativa descartada:** F6 e F7 separados, com duas paradas — mais lento, e o F7 depende da mesma agenda e do mesmo calendário que o F6 abre.

## D-186 — Sculta testado; o Blender continua
- **Data:** 2026-12-15
- **Decisão:** O diretor propôs trocar o Blender pelo Sculta 0.4.6 (`sculta-3d`, modelador CSG em Rust/WASM). Medido num trabalho real (`objetos_pequenos`, 18 objetos, 1 processo, GPU HIP): o `renderArt` leva 15,6 s e 390 MB de pico; com o render desligado, a modelagem dos 18 leva **0,28 s**. O resto é o Cycles gerando os passes que o pixelizador lê (material, normal, profundidade, oclusão, detalhe, sombra, alfa; SPEC-visual §5.1). O Sculta modela o barril e o lampião em ~0,2 s, bem feitos, mas só ganha nesses 0,28 s (≤ 2 % do tempo). E não faz o resto: não renderiza nossos passes (o render dele é uma prévia de estúdio), não tem esqueleto nem animação (kit humano, 8 direções), nem texturas por nó. Trocar exigiria escrever um renderizador de passes próprio, que é onde está o custo.
- **Alternativa descartada:** Sculta só para modelar e Blender só para renderizar — o Blender abre de qualquer jeito, o ganho continua ≤ 2 %, e passaríamos a ter duas linguagens de modelo e uma conversão GLB no meio. Para acelerar o pipeline, o alvo é o render (amostras, passes juntos num render só, processos em paralelo), não a modelagem. Mais detalhe nos modelos também não depende de trocar a ferramenta: no Blender a geometria quase não custa tempo.

## D-187 — O render espera memória em vez de cair
- **Data:** 2026-12-15
- **Decisão:** A pedido do diretor, o `renderArt` só abre mais um Blender se houver `blender.reserva_mb` livres (padrão 2500 MB, em `local.properties`) e se o último aberto já tiver 3 s de vida (para a memória dele aparecer). Sozinho, abre sempre. Quem falha com outros abertos roda de novo, um por vez, no fim, no mesmo dispositivo (VT-16 intacto). Testado com reserva impossível: o segundo esperou o primeiro e os dois terminaram.
- **Alternativa descartada:** baixar `blender.processos` de vez — perde velocidade nos trabalhos leves, que são a maioria.

## D-188 — F6+F7 aprovados; F8 aberto com os remates
- **Data:** 2026-12-15
- **Decisão:** O diretor mandou continuar (aprova D-185 e a parada do F6+F7). F8 em `docs/expansao/v0.3/F8.md`. Remates decididos pelo orquestrador: (1) o Tavo Gerst de Fornal vira **Otmar Gerst** (Tavo é o fundidor morto de Brasa-Velha; o sobrenome, que é como o chamam, fica); (2) a carta de fim do Cap. I passa a ter remetente por origem (`letterFrom`; Fornal: Ilka Morn, senão Hedda Lom; ninguém, se as duas desgostam do jogador ou se foram); (3) os meses de Caldris são numerados de verdade (Primeiro … Duodécimo): a Companhia numera turnos, galpões e meses; (4) C3 entra no epílogo (`major: true`). Os retratos seguem vazios até a imagem do diretor (D-183).
- **Alternativa descartada:** retrato por busto do Blender para fechar a 0.3.0 — o diretor pediu as imagens dele (D-183).

## D-189 — O tempo do dia vai na luz, não num véu
- **Data:** 2026-12-15
- **Decisão:** O `gradlew verificar` reprovou no VT-03 com o clima do F8-02: 57 de 176 medidas abaixo do mínimo, e 0 no código de antes do clima. O véu de cor por cima da tela (nublado a 34 %) achatava o contraste de tudo, o jogador junto, e a folga do VT-03 é pequena em toda hora (0,62–0,65 para o mínimo de 0,60). Agora nublado, chuva e fumaça multiplicam a **luz ambiente** da cena de fora (`SceneRenderer.climaLuz`), onde o piso de presença (D-090) já segura a luz em quem aparece; o efeito some conforme a noite (nublado de madrugada é só madrugada). Por cima da tela ficam só os traços de chuva. Resultado: 0 falha no VT-03.
- **Alternativa descartada:** forçar sol nas capturas do VT-03 — esconderia o problema do jogador de verdade.

## D-190 — 0.3.0 fechada; Fase U (interface) antes da 0.4
- **Data:** 2026-12-15
- **Decisão:** O diretor mandou continuar (aprova a parada do F8; etiqueta `v0.3.0` criada) e pôs na frente de tudo a estética das telas, menus e interfaces, e a interface do combate, que hoje é uma frase com as teclas. Nova **Fase U** (`docs/expansao/fase-u/PLANO.md`): direção "ferro, couro e brasa", peças renderizadas no Blender por script com os mesmos IDs do tema (reskin por ID), barra de ação de combate com frascos de vida e fôlego, ícones, teclas e recarga visível. Marcos U0–U4, saída na 0.3.5. O U0 é portão visual: duas variantes em prancha, o diretor escolhe antes da produção.
- **Alternativa descartada:** retocar o `generateUi` (traço procedural) com cores novas — continua sendo caixa chapada; o pedido é "bonito de verdade".

## D-191 — Interface com uma estrutura e duas peles por região
- **Data:** 2026-12-15
- **Decisão:** O diretor não conseguiu escolher pelo texto e sugeriu "um leque de possibilidades, trocando a estética quando algo muda no jogo", deixando a decisão comigo. A interface tem **uma estrutura só** (posição das coisas, ícones, barra de ação, teclas) e **o material muda com a região**: **Ferrugem = ferro escurecido e couro** (oficina, vila, estrada), **Caldris = latão, cobre e feltro de fuligem** (fábrica, cidade). O menu usa a pele de Ferrugem. A troca acontece quando o jogador muda de região, nunca a cada tela. Região nova (0.4 em diante) ganha pele própria pelo mesmo script. U0 feito com peças do Blender (`tools/blender/ui/u0_pecas.py`, `u0_pixeliza.py`) montadas sobre capturas (`u0_telas.py`): `docs/capturas/u0/`.
- **Alternativa descartada:** trocar a estética a cada tela ou ao acaso — o jogador perde a referência de onde está cada coisa. E escolher uma pele só, A ou B — perde a chance de a interface contar onde se está.

## D-192 — U1: couro em ladrilho por baixo da moldura; contraste medido
- **Data:** 2026-12-15
- **Decisão:** Na junção do U1 as peles entraram no jogo, mas com moldura fina (a interface desenha 1 px de arte por px de tela em 720p) e miolo chapado. Correções: moldura do painel com 9 px e cantoneiras de 18 (split 20); o miolo de `painel_madeira`, `pergaminho`, `pergaminho_escuro` e `couro` é um ladrilho de couro/feltro sem emenda (`<id>_miolo.png`) que o `Tema` desenha repetido por baixo da moldura vazada (`ComMiolo`); `moldura_icone(_sel)` vazada (vai por cima do conteúdo na mochila e cobria o item). Contraste medido contra o pixel mais claro de cada miolo: tinta ≥ 6,7, tinta suave ≥ 5,0, títulos ≥ 5,0 (tinta suave de Ferrugem CEC0A6, de Caldris C6BAA0; título de Ferrugem F2B486). O kit fica isento da paleta v3 no VT-04 (decisão do agente do U1-01, mantida: brasa, latão e vidro são da interface, não do mundo).
- **Alternativa descartada:** dobrar a escala da interface em 720p — mexeria em todos os layouts e no texto.

## D-193 — U1b: interface numa tela virtual de 640×360
- **Data:** 2026-12-15
- **Decisão:** Seguindo a `REVISAO-U1.md`, a interface passa a ser desenhada numa tela virtual de 640×360 (`Escala.ALTURA_BASE = 360`; k = 2 em 720p, 3 em 1080p, 6 em 4K), o mesmo tamanho de pixel das maquetes do U0 e do mundo no zoom 2. Medido antes de decidir: com as 16 telas do roteiro `u1`, o texto ficou do mesmo tamanho físico (a fonte já era 19 × altura/720), as peças dobraram, os layouts (em linhas de fonte) se acomodaram e o `LimitesUi` deu 0 problemas. Sobre essa escala entram os componentes comuns do U1b (`docs/expansao/fase-u/U1b.md`): placa de título sobre a borda, plaquinhas de tecla no rodapé, véu escurecido atrás de painel modal, sombra no texto claro, losango de brasa no item em foco, vinheta interna no couro. O layout próprio de cada tela vem depois, tela por tela, com maquete e captura lado a lado.
- **Alternativa descartada:** só as peças em 2x e o layout em 1280×720 — duas escalas para manter, e espaçamentos e medidas fixas não acompanham. Inverte a alternativa descartada na D-192, que tinha medo de mexer em todos os layouts; medido, quase nada estoura.

## D-194 — U3: HUD e combate pela maquete, com as peças do kit
- **Data:** 2026-12-15
- **Decisão:** O diretor aprovou o U1b "por hora", com ressalva à estética de ferro antigo, e mandou continuar. O U3 monta o HUD da maquete `luta_ferrugem` do U0 com as peças que o kit do U1 já tinha. Entram: o medalhão do relógio com placas; a barra de ação com frascos de vida e fôlego, encaixes com ícone, tecla, recarga em setor, custo sem fôlego e tremida na recusa; a placa do inimigo com nome e aviso do golpe; números com contorno; a vinheta de perigo; e os avisos em fita. O `core-sim` não muda: a recarga e o custo vêm de `Combat` (`cooldownLeft`, constantes de custo). A crítica ao ferro fica registrada para um marco de pele próprio, que troca o material de todas as telas de uma vez, em vez de misturar dois materiais no mesmo HUD agora.
- **Alternativa descartada:** refazer as peças do HUD já sem ferro dentro do U3. O HUD ficaria com material diferente das telas do U1b, e a maquete aprovada deixaria de ser o contrato.

## D-195 — U2: telas do menu numa folha de couro sem ferro
- **Data:** 2026-12-17
- **Decisão:** O U2 monta o menu principal pela maquete do U0: logotipo com halo de brasa, lista em versalete sem caixas e faixa escura. Novo jogo, carregar, salvar, opções e pausa usam uma **folha** nova, desenhada em código (`Folha`): couro da pele escurecido, vinheta, contorno escuro e um fio de brasa apagada, sem moldura de ferro nem rebite. Atende à crítica do diretor ao "ferro antigo" sem esperar o marco de pele. A origem se escolhe em **cartões** com ilustração tirada de captura do próprio jogo (`tools/ilustracoes/origens.py`, recorte reduzido ao pixel da interface), porque o retrato do operário ainda está vazio (D-183) e não havia ilustração de Fornal.
- **Alternativa descartada:** a moldura de ferro do U1b (`ui.painel_madeira`) nessas telas. Repetiria o material que o diretor rejeitou, numa tela que ele vê toda vez que abre o jogo. O preço é o material misturado com as telas de jogo até o U4, que fica registrado para a parada.

## D-196 — U4: a folha de couro substitui o ferro em todas as telas, pelo tema
- **Data:** 2026-12-17
- **Decisão:** Com a folha aprovada no U2, o `Tema` passa a entregar, numa pele, a moldura, os poços, os botões, as abas, as molduras, os encaixes, as placas, as plaquinhas de tecla, a barra e a rolagem como folha de couro desenhada em código, com os mesmos IDs. As telas não mudaram de código para trocar de material. Os encaixes de equipamento ganham o poço de couro e mantêm só a silhueta da peça da pele. Ficam como estão o papel (caderno, documento, carta) e o vidro e a brasa do HUD (medalhão, frascos, encaixes de ação). A cor `desativado` sobe para passar o 4,5:1, e a versão aparece no menu por um recurso gerado pelo Gradle.
- **Alternativa descartada:** um kit novo de PNGs pelo Blender, sem ferro. Seria mais um ciclo de arte e pixelizador para peças que são, no fundo, couro escuro com um fio. O desenho em código já foi aprovado no olho no U2 e acompanha a pele e a escala sem regerar nada.

## D-197 — U5: a linguagem ornada da referência do diretor, letras sem arredondamento e ícones com acabamento
- **Data:** 2026-12-17
- **Decisão:** Antes de fechar a Fase U, o diretor trouxe uma imagem de referência feita por IA (`docs/fiz-com-IA.png`) e pediu que ela vire o padrão de todas as telas, com a conversa refeita e os ícones refeitos. A imagem é só referência; nada dela entra no jogo. Ficou assim:
  - **Peças:** `tools/art/ui_ornado.py` desenha pixel a pixel as peças de bronze envelhecido em `assets/ui/ornado/`: moldura de linha dupla com losango nos cantos e no meio das bordas, placa com pontas de losango, moldura de retrato, barra da opção escolhida, seta, caixinha de número, tecla, setas, aviso, divisórias, controle deslizante, medalhão e encaixes de ação.
  - **Tema:** o `Tema` as entrega pelos mesmos IDs, por cima da folha de couro do U4 (`Ornado`). Sem o PNG, vale a folha. O fio da folha passa de brasa para bronze e, aceso, para ouro velho.
  - **Conversa:** a primeira opção já vem acesa numa barra dourada com seta, e o mouse leva o destaque junto. O número fica numa caixinha. O rodapé troca "1–9 escolhe" por setas desenhadas (as teclas 1 a 9 continuam valendo). O retrato fica numa escala inteira e o painel tem a altura dele.
  - **Letras:** a fonte entra a 1/k, e o libGDX arredondava cada letra a um pixel de arte, o que comia espaços ("DATAVERNA") e soltava letras. Agora cada letra cai no pixel de tela (`setUseIntegerPositions(false)`).
  - **Ícones:** `tools/art/icones_acabamento.py` dá aos 65 ícones de item e aos 5 de luta contraste, luz do alto à esquerda e contorno sel-out, sempre a partir da base guardada em `tools/art/acabamento/icones/base/` e devolvendo cada pixel à paleta v3 (VT-04). Os encaixes de equipamento mostram a silhueta de um item de verdade.
- **Alternativa descartada:** um kit novo no Blender e no pixelizador. A linguagem da referência é de fios de 1 px, losangos e cantos, que o render e o pixelizador borram; desenhar por script dá o pixel exato e continua reprodutível. Também ficou de fora renderizar de novo os 65 itens: o desenho deles é bom, faltava acabamento.

## D-198 — 0.3.5 etiquetada; 0.4 aberta com plano enxuto e DD-40 a DD-43 pelos padrões
- **Data:** 2026-12-20.
- **Decisão:** etiqueta `v0.3.5` criada (U5 aprovado por "continua"). Aberta a 0.4 — Sobrenatural (`docs/expansao/v0.4/PLANO.md`, marcos S0–S6, testes ST-01 a ST-11). DD-40 a DD-43 respondidas pelos padrões de `DECISOES-DO-DIRETOR.md` §4: cinco práticas sem combate, custo redirecionável, custos sono/calor/lembrança/vigor/anos, V2 só indício.
- **Motivo:** decisões delegadas ao orquestrador; padrões já eram a recomendação.
- **Alternativa descartada:** perguntar ao diretor cada DD; abrir o S0 sem plano escrito.

## D-199 — S1: motor das práticas revisado e fechado
- **Data:** 2026-12-21.
- **Decisão:** (1) `fechar_corte` exige `oficio`, não `cura`: a habilidade `cura` não existe em `skills.yaml`. (2) `practice:` numa conversa começa quando ela fecha, como o trabalho, porque gasta horas. (3) Com o nó na mochila, o comando `Practice` pergunta se desvia (`redirect`); a prática `redirected` desvia sempre; pela conversa, desvia se houver nó. (4) O nó não se gasta; o material sim. Prática interrompida não faz, não cobra e não gasta material. (5) Sem ninguém para receber, o custo fica com quem fez; em `bystanders` ele é repartido. (6) Trocar a agenda de quem está de cama vale quando a pessoa sarar. (7) O humor da aflição pesa só na conversa com o afligido, nunca nos arcos nem na opinião guardada. (8) O `work` vale no pagamento do jogador; NPC não tem ganho simulado, só o fator consultável. (9) `no_de_cobre` e o conjunto `acamado` de Belmiro entram já, sem ninguém vender nem usar.
- **Motivo:** o custo nunca some (ARQUITETURA §9.1) e a escolha de jogá-lo em alguém é do jogador (DD-41).
- **Alternativa descartada:** habilidade nova `cura` (tela, origens e treino por uma prática só); executar a prática com a conversa aberta.

## D-200 — S2: gente adoecendo junto, prática vista e A1 sobre aflições
- **Data:** 2026-12-21.
- **Decisão:** (1) Estágio de arco ganha `onDay`: efeitos de cada virada de dia, com `when` opcional, também em desfecho. O efeito `sustain` mantém uma aflição em pelo menos N: a causa continua lá e o descanso não basta. (2) Com 2 ou mais NPCs em qualquer estágio de aflição no mesmo lugar, quem está acordado ao lado de um deles aprende `gente_adoecendo_em_<lugar>` na versão da sua facção; o rumor comum leva dali. Há fato para Pedra-Mansa, Brasa-Velha, Fornal e o Posto; estrada e vau não têm moradores. (3) Quem vê o jogador praticar julga (`pratica_vista`, −6; −3 para quem só ouviu), mas não liga isso à doença: a ligação é história da D1 (S4). (4) No A1, Nalia carrega insônia 3 (insônia), 6 (vozes, impasse) e 10 (de cama); de cama agora é o conjunto `acamado`, não o estágio do arco. No desfecho leve cada voluntário fica com 3, a partir da primeira noite, enquanto a árvore viver, inclusive o jogador. (5) Fato com a marca `assunto` é a primeira novidade que alguém conta; sem isso ficava atrás de mais de dez. (6) A recuperação do dia passou para antes da conferência dos arcos, para não criar uma conferência de prazos a mais.
- **Motivo:** ST-05: datas, arcos e desfechos das 10 crônicas idênticos; em 4 só mudou o `hash`, porque Nalia chega ao dia 30 com insônia no estado.
- **Alternativa descartada:** efeito condicional `if` (teria de ir para o save dos efeitos agendados); somar aflição por dia em vez de sustentar (a quantidade derivava com a duração sorteada do estágio).

## D-201 — O fim da demo em 10 etapas
- **Data:** 2026-12-21.
- **Decisão:** o diretor pediu um fim para a demo em até 10 etapas e falas variadas para todos os NPCs. Vale `docs/expansao/demo/PLANO.md`: duas origens, dois atos (Cap. I e II), fim no dia 60 com jogo livre depois, cerca de 20 aberturas de conversa por NPC em cada ato. Os marcos S3 a S6 da 0.4 entram nas etapas 1, 3, 9 e 10. Política (0.5) e o que vem depois ficam para depois da demo.
- **Alternativa descartada:** seguir até a 0.5 antes de entregar algo jogável do começo ao fim.

## D-202 — S3: práticas no caderno e sinais de aflição
- **Data:** 2026-12-21.
- **Decisão:** (1) A aba Práticas só aparece para quem sabe alguma. Ela mostra o que pede, o tempo, o custo e com quem ele fica; o primeiro aperto do botão mostra o preço e o segundo faz. (2) Se o custo passa adiante, a tela diz que passa, nunca para quem. (3) Aflição se vê por cor no corpo e no retrato (sem sono: apagado e frio; febre: corado), por uma frase sem gênero ao lado do nome e na conversa, e por ícone no HUD do jogador. Vale a aflição mais adiantada. (4) Um ícone por tipo de custo, desenhado por script em `ui_ornado.py`; não há ícone por prática.
- **Alternativa descartada:** ícone sobre a cabeça de quem está doente (viraria marcador); sprites próprios de doente (uma folha por personagem).

## D-203 — Aberturas de conversa
- **Data:** 2026-12-21.
- **Decisão:** (1) As aberturas ficam em `content/openings/<npc>.yaml`, por ato, e só trocam o texto do nó de início já ouvido: escolhas e efeitos não mudam. (2) As 20 por ato são sem condição; as do momento (hora, clima, doença, opinião, arco) vêm além delas e têm metade da chance de passar na frente. (3) O save guarda o que cada um já disse, sem mudar de versão: campo ausente é nada dito. O sorteio é efêmero e não mexe nos outros. (4) `only` para quem está de cama; `keep` para o nó que dá informação necessária (o despejo de Hedda). (5) Abertura não ensina fato. (6) Condição nova `weather`.
- **Alternativa descartada:** escrever as aberturas como nós de diálogo (repetiria as escolhas 20 vezes por personagem).

## D-204 — O medalhão do relógio mostra o céu
- **Data:** 2026-12-21.
- **Decisão:** o sol e a lua soltos sobre um disco vazio dão lugar a um céu em camadas (`ceu_*` em `tools/art/ui_ornado.py`): dia, crepúsculo e noite conforme a hora, astro que nasce e se põe atrás do horizonte, nuvem ou chuva do clima de hoje, serra na Ferrugem e chaminés em Caldris. O aro passa a ter a luz do alto à esquerda. Pedido do diretor; segue `docs/fiz-com-IA.png`.
- **Alternativa descartada:** só redesenhar o ícone do sol no mesmo disco (continuaria escuro ao meio-dia).

## D-205 — Etapa 3 da demo: o nó de cobre e as quatro práticas
- **Data:** 2026-12-21.
- **Decisão:** a compradora do nó é Celi, viúva nova que não dorme desde a morte de Damião; quem paga são Anselmo (divide o banco da praça com ela) e Lina (colhe no pomar dela). Vendedor (Evaristo) e andarilho de Orra entram como camada C, de passagem, por arcos de mundo. `achar_perdido` cobra uma lembrança: o motor tira do caderno um fato contado por quem o jogador mais quer bem (no empate, o mais antigo), sem dizer qual; ouvir de novo devolve. `needs.when` nas práticas (lugar e o que ainda há para achar) responde "Aqui não há nada para isso". `fazer_brotar` leva 6 horas e dá as ervas no mesmo dia (a espinha pedia 1 hora e colheita no dia seguinte: sem um objeto de horta no mapa, esperar um dia não teria onde aparecer). A aflição `fraqueza` não entrou: nenhuma prática do conteúdo custa força. O gancho 18 ficou de fora; o 29 é Rui cochilando, e a viúva de `achar_perdido` é a própria Celi (a gaita do marido).
- **Arte:** retratos pela Dreamina (Seedream 5.5, 2 imagens; ela voltou a responder), sprites e ícones pelo Blender (2 processos).
- **Alternativa descartada:** a compradora ser outra moradora ou alguém de Brasa-Velha (os vizinhos nomeados ficariam longe do jogador no Ato I); apagar o fato do caderno de vez (perderia a chance de reaprender).

## D-206 — Etapa 4 da demo: aberturas de Pedra-Mansa, do Posto e dos forasteiros
- **Data:** 2026-12-21.
- **Decisão:** 21 personagens ganham aberturas (cerca de 1.050 falas): Celi, Anselmo, Lina, Ciro, Lauro, Pipo, Bento, Gil, Tomé, Odila, Doran, Firmino, Avel, Ibbo, Tobias, Vessa, o viajante e Sena com 20+ por ato; Oren, Halden e o registrador como quem só passa (8+ por ato presente; Halden só no Ato I). As falas sem condição servem às duas origens; as de uma origem só vão em `any` com `aprendiz_de_avel` ou `operario_de_fornal`. Nós de início cujas escolhas dependem do texto ganham `keep: true` (Doran no machado, que ensina fato; Oren em Brasa-Velha; Avel depois do encontro) ou escolhas que se sustentam sozinhas (Celi "E o pomar?", Anselmo "Hoje não, obrigado.", Oren "Procura quem?", Halden "O que tem a árvore?"). Estágios que trocam a cena (de cama, oficina fria, briga) usam `only`. O aprendiz não tem diálogo e fica sem aberturas.
- **Alternativa descartada:** `keep: true` em todo nó de início com escolha dependente (Oren e Halden perderiam quase todas as aberturas).

## D-207 — Etapas 5 e 6 da demo: aberturas de Brasa-Velha, da Rota, das caravanas e de Fornal; frases de passante
- **Data:** 2026-12-21.
- **Decisão:** (1) Brasa-Velha, Rota e caravanas: 19 personagens (~940 falas); Abdon, Silvana e os dois guardas da caravana como quem só passa (10–12 por ato), a caravaneira e o carroceiro como elenco fixo. Fornal: 10 personagens (~520 falas); Jonas só no Ato I (some no c2_irmao). Agora todo personagem que conversa tem aberturas. (2) Regra do `keep`, ajustada: só para nó que se repete enquanto a escolha depende dele (cobrança com preço, recado, noite de despedida). Nó que ensina fato não precisa de `keep`, porque a primeira vez em cada nó sai inteira; reescreve-se a escolha para se sustentar sozinha (Adal e Trenk ficariam ~20 dias repetindo a mesma frase). (3) Nós que eram de uma vez só e prendiam a conversa ganham bandeira de "já contou": o agradecimento de Belmiro pelo sal (escondia a aula de fechar corte) e as novidades de Nena (rifa, gato). (4) Os figurantes de rua de Fornal respondem frases de `content/passantes.yaml` (56, por área e hora), sorteadas sem repetir no cliente; sem bloco para a área, as três genéricas.
- **Alternativa descartada:** frases de passante como aberturas de um NPC genérico (entrariam no save e no validador de personagem sem ganho); `keep` em todo nó que ensina fato.

## D-208 — Etapa 7 da demo: o fim da demo no dia 60
- **Data:** 2026-12-21.
- **Decisão:** (1) O cap2 declara `demoEnd: {afterDay: 60, epilogue: epilogues/fim_demo.yaml}` em `chapters.yaml`. No fim do dia 60 (× ritmo) o mundo monta o epílogo do Ato II com a regra de espaços do epílogo e solta `SimEvent.DemoEnded`; a bandeira `demo_encerrada` impede que saia de novo, e o texto fica em `world.epilogues["fim_demo"]` (sem campo novo no save). (2) O fim da demo toma o lugar do balanço da estação daquele dia e conta como ele: o balanço seguinte sai no dia 90. (3) Sai sempre em tela, onde o jogador estiver; o fim da demo não vira carta. (4) O epílogo tem 11 espaços: abertura e casa por origem (Avel e Nalia para o aprendiz; traçado, Emil e prensa para o operário), os arcos do Ato II (Rota, sal, carroça, taxa, Vessa, nó de cobre, inclusive se o jogador ainda leva o nó) e as práticas aprendidas, com fecho. (5) Página "Fim da demo · Ato II" com Seguir jogando, Créditos (volta à mesma página) e Sair do jogo; o autosave sai ao abrir. Comando de console `fimdemo` e roteiro de capturas `fim_demo`.
- **Alternativa descartada:** dar ao cap2 `endsAfterDay: 60` e um cap3 vazio (mudaria a camada do caderno e o teste de capítulos sem ganho); mostrar balanço e fim da demo em dias seguidos (duas páginas quase iguais); "Menu principal" na página (a interface do jogo não tem esse caminho hoje; o menu de pausa também só sai do jogo).

## D-209 — Etapa 8 da demo: começo, retratos de Fornal, VT-03 e acabamento
- **Data:** 2026-12-21.
- **Decisão:** (1) **Começo:** cada origem ganha `opening` em `content/origins/*.yaml`: uma página antes do primeiro passo, com três parágrafos que apontam o começo pelo próprio mundo (Avel e o eixo; o turno das seis e a multa das seis e meia), uma linha de como andar e conversar e as teclas no rodapé (J, I, M, T, Espaço). Não há marcador nem lista de tarefas. Os avisos "Anotado no caderno" e "Lugar anotado" passam a mostrar "(J)". (2) **Retratos de Fornal:** a Dreamina fez 2 (o operário e Hedda Lom, ~60 créditos) e respondeu "créditos insuficientes"; os outros 10 saíram como busto do Blender (`tools/blender/retratos/fn_*.yaml`), com a camisa na cor da peça de cima, porque o busto a desenhava por cima do paletó. São provisórios: ficam bem abaixo dos da Dreamina, e os prompts estão prontos em `docs/arte/retratos-prompts.md` e `tools/dreamina/retratos_fornal.sh`. (3) **VT-03:** a instabilidade vinha de três coisas: (a) um figurante parado na frente do jogador; agora, quando mais de 30 % do jogador está coberto por gente (máscara sem os outros personagens × com eles), a medida sai "coberto", sem contar como falha; (b) em Brasa-Velha, um marco alto translúcido (RF-023, alfa 0,6) cobria meio jogador; a grade foi 1 m para oeste (31, 17), na mesma rua de escória; (c) de dia o piso de presença dos personagens nunca agia (ambiente acima do teto 0,88), e as medidas ficavam coladas em 0,60. O teto sobe de forma contínua até 1 quando a noite acaba, e o `actor` do dia vai de 1,0 para 1,06; à noite e em interiores nada muda. A grade do Fundo roda sem figurantes (`multidao 0`). Resultado: 176 medidas, 0 falha, mínimo 0,62. (4) **Fim da demo:** "Sair do jogo" virou "Menu principal".
- **Alternativa descartada:** baixar o limite do VT-03 (é critério do PLANO); contar só os pixels totalmente à vista do jogador (cortava a borda e a grama nos pés; 34 falhas); dicas de tecla na primeira vez de cada ação (mais código e estado salvo para pouco ganho além da página de abertura).

## D-210 — Venda no ponto, respostas do jogador e retratos de Fornal
- **Data:** 2026-12-22 (pedido do diretor antes da etapa 9).
- **Decisão:** (1) **Venda:** cada comerciante declara onde vende (`at`); longe dali a escolha de comércio some e o robô também não compra. Marta ganhou uma conversa própria para a rua. O balcão do entreposto, que nenhum diálogo abria, passou a abrir; Ruhl e Nena agora vendem comida em Fornal. (2) **Respostas:** toda abertura (2.722) tem a resposta do jogador escrita para ela, no lugar da despedida fixa; perto de metade tem réplica do NPC, e a conversa segue. O validador cobra. (3) As perguntas que se repetem têm três redações (`alts`), alternadas por conversa; na primeira sai a original. (4) **Retratos:** a Dreamina voltou a aceitar; os 10 bustos do Blender em Fornal foram trocados.
- **Alternativa descartada:** uma lista geral de despedidas sorteadas (não conversaria com o que o NPC acabou de dizer); proibir a venda por área inteira para quem trabalha na rua (o Ibbo venderia na estrada toda).

## D-211 — Fornal maior, mobiliada e com gente fazendo coisa
- **Data:** 2026-12-22 (pedido do diretor antes da etapa 9).
- **Decisão:** (1) **Mapa:** o Fundo vai de 54×36 para 96×59 m (leste com armazém e pátio de carga; canal, duas pontes, cais e pátio na outra margem) e o Meio de 56×40 para 84×40 (quadra do traçado e galpão do carvão). Os pontos antigos não mudaram de lugar. (2) **Portas:** quatro interiores novos (dormitório, lavanderia, armazém, tornearia) e os cinco antigos mobiliados com 13 móveis novos do Blender. (3) **Figurantes:** além de passar, ficam: rodas, filas, trabalho, banco; entram e saem por portas, param nas bancas e não andam mais em fila indiana. Os 8 ganharam as animações de sentar, conversar e trabalhar. (4) **A ponte do canal fecha de verdade** no arco `m25_ponte` (prop com `livreEm`); a volta é pela ponte de tábuas, e os textos que diziam "pela escada" mudaram. (5) **O que fazer:** a prensa para já no primeiro turno (antes, no dia 3); o operário começa com três coisas no caderno; três trabalhos de meio dia (Emil, Lom, Trenk); a abertura e os passantes apontam lugares. Segue sem marcador de missão.
- **Motivo:** o diretor achou o mapa pequeno, as casas vazias, os figurantes "bugados" e não encontrou objetivo.
- **Alternativa descartada:** prédios na margem sul inteira (cobririam a rua de cima na tela); marcador ou lista de missões (PRD); dar agenda e nome aos figurantes.

## D-212 — Etapa 9 da demo: teste geral sem janela
- **Data:** 2026-12-22.
- **Decisão:** (1) `gradlew :tools:testeDaDemo` joga 60 dias × duas origens × 20 sementes × três jeitos (parado, trabalhador e o novo `CuriousPolicy`, que conversa, responde ao acaso e viaja) e falha por exceção, conversa sem saída, fim da demo ausente ou repetido, fome do trabalhador, dinheiro negativo ou save que carrega diferente. Fica fora do `verificar`. (2) `c1_prensa` termina trágica em 61 % das partidas: é o peso 3:2 desenhado no F6 ("o mais provável"), e cai de 13 para 8 em 20 quando o operário conversa. Fica como está. (3) O dinheiro sobra para quem só trabalha (~990 cobres ou ~300 fichas no dia 60): anotado para o teste com pessoas, sem mexer em preço por causa de um robô que não gasta.
- **Alternativa descartada:** rodar as 20 sementes pelo jogo com janela oculta (horas de máquina para conferir a mesma simulação).

## D-213 — Etapa 10 da demo: versão 0.4.0 e pacote
- **Data:** 2026-12-22.
- **Decisão:** (1) A etapa 10 começa antes de as duas pessoas jogarem (etapa 9), porque o pacote é o que elas vão usar. A etiqueta `v0.4.0` só sai depois do teste com gente e do outro PC. (2) Ícone na janela e no `Etrava.exe`: o E do logotipo, por script (`tools/art/icone_jogo.py`). (3) O zip leva `LEIA-ME.txt` (como abrir, aviso do Windows, controles, onde ficam os saves e os logs) e `LICENCAS.md`. (4) O menu dizia "Capítulo I · As coisas pequenas"; agora diz "Demo · Os primeiros sessenta dias". (5) `gradlew :game-client:testePacote` extrai o zip numa pasta com espaço e acento, sem Java no ambiente e com perfil vazio, e joga 40 s pelo `Etrava.exe`.
- **Alternativa descartada:** assinatura digital (certificado pago) para tirar o aviso do Windows; instalador (D-014).

## D-214 — Tons de pele iluminada no conversor de retratos
- **Data:** 2026-12-22.
- **Decisão:** a conversão de retratos ganha três tons entre o cobre e o laranja de fogo (`PELE_ILUMINADA` em `PixelArt`), e os 43 retratos com original foram reimportados (39 mudaram). Some a mancha laranja da boca da Marta. Antes e depois em `docs/capturas/demo10/retratos_antes_depois.png`. A paleta dos sprites não muda.
- **Alternativa descartada:** retocar o PNG da Marta à mão (regra da Fase V); trocar a medida de cor por OKLab (não resolvia: faltava o tom na paleta).

## D-215 — Vida no mapa: bichos e moradores de Brasa-Velha
- **Data:** 2026-12-22.
- **Decisão:** dez bichos (galinhas, galo, pintinho, pombo, corvo, gatos, ovelha, vira-lata) feitos no Blender por script (`tools/blender/criaturas/bichos.py`, fichas em `tools/blender/bichos/`) e distribuídos por `assets/config/fauna.yaml`. São só apresentação (`app/Fauna.java`): não entram no save nem na simulação, param com o jogo pausado e seguem a opção de detalhes do ambiente. Quem tem `quando:` só aparece com a história naquele ponto: o cachorro do pomar (`h1_frutas`) e o gato do telhado da caldeira (`m_gato`) passam a existir na tela.
- **Decisão:** Brasa-Velha ganha figurantes de passagem (cinco aparências `fig_brasa_*`, quatro faixas em `content/crowds.yaml`) e 24 falas curtas de passante.
- **Decisão:** no VT-05, `sentado` de `bicho.*` tem 8 quadros; a tabela de 4 descreve gente na cadeira.
- **Motivo:** pedido do diretor (dar mais vida ao mapa); no chão só havia gente.
- **Alternativa descartada:** bichos como NPCs do `core-sim` (entrariam em save, agenda e memória sem servir a nenhuma regra); figurantes em Pedra-Mansa (lá todo mundo tem nome).

## D-216 — Som, carinho e estrada com gente
- **Data:** 2026-12-22.
- **Decisão:** os bichos têm voz (`vozes:` em `assets/config/fauna.yaml`), ouvida até 14 m e só de dia; sons CC0 ou em domínio público, gerados por `tools/scripts/audio_livre.py --id=sfx.bicho`. Pombo só faz som de asa: não achei arrulho de licença livre.
- **Decisão:** clicar num bicho manso (gatos e o cachorro que Celi adota) leva o jogador até ele; o bicho senta, espera e responde, e o jogador murmura uma de quatro frases. Não muda nada na simulação além do passo, não dá recompensa e não vira missão.
- **Decisão:** a estrada ganha até três viajantes, só de dia; os trechos da Estrada do Cobre continuam vazios de propósito (lá se luta).
- **Correção:** o desenho de figuras, figurantes e bichos podia ser reaproveitado para um NPC quando chegava mais gente na área; jogador, NPCs e inimigos têm agora uma reserva própria (`Atores.gente`).
- **Alternativa descartada:** carinho como comando da simulação com efeito em humor ou reputação (mexeria no save e no equilíbrio por um enfeite).

## D-217 — Copas e mato balançam com o vento
- **Data:** 2026-12-22.
- **Decisão:** árvores, arbustos, capim e flores cedem com a rajada que já movia folhas e fumaça (`render/Vento.java`, `assets/config/vento.yaml`). O sprite é desenhado em faixas horizontais deslocadas um número inteiro de pixels de arte: o pé fica firme e nada borra. Para junto com o jogo e com a opção de detalhes do ambiente. Custo medido na vila em tela cheia: ~365 FPS com, ~400 sem.
- **Alternativa descartada:** renderizar quadros de balanço no Blender (dezenas de folhas a mais no atlas); deformar no shader (borra o pixel ou exige outro lote).

## D-218 — O trabalho se ouve
- **Data:** 2026-12-22.
- **Decisão:** cada trabalho soa no quadro em que a ferramenta bate (`app/Oficios.java`, `assets/config/oficios.yaml`): martelo, enxada, fardo, água, louça, papel, moedas. Volume pela distância; o ferreiro bate em séries com pausa. Sons CC0 dos pacotes já usados.
- **Alternativa descartada:** pôr o martelo no som de fundo da vila (tocaria à noite e longe da forja).

## D-219 — Varal ao vento e ratos em Fornal
- **Data:** 2026-12-22.
- **Decisão:** o varal ganhou pano de malha com 8 quadros de vento e lençol de linho claro (`tools/blender/caldris/varal.py`, tarefa `objetos_ao_vento`); mesma pegada e mesmo ID. À noite (20h30 às 5h) saem ratos perto dos postes da fila da sopa e do mercado e no cais; correm de quem chega (`bicho.rato`, `fauna.yaml`).
- **Motivo do módulo à parte:** o cache do render é por script; mexer em `moveis.py` refaria os outros 31 objetos de Caldris sem mudar nenhum. A forma `varal` de `moveis.py` ficou sem uso e sai quando aquele arquivo mudar por outro motivo.
- **Alternativa descartada:** balançar o varal com o `Vento.java` (moveria os postes junto).

## D-220 — Olhares e chuva no chão
- **Data:** 2026-12-22.
- **Decisão:** NPC ou figurante parado à toa vira para o jogador que chega a 2,3 m, perde o interesse em 5 a 9 s e volta ao que olhava; quem trabalha, dorme, senta ou luta não vira (`app/Olhares.java`). Só desenho: a direção na simulação não muda. Na chuva, gotas abrem anéis no chão (`render/Respingos.java`) e somem borboletas, mariposas, vaga-lumes e bandos no céu.
- **Alternativa descartada:** balão ou cumprimento em texto ao passar (repete e cansa).

## D-221 — A chuva tem som
- **Data:** 2026-12-22.
- **Decisão:** a chuva, que era muda, ganhou uma camada de som por cima do ambiente do lugar: cheia fora, abafada dentro de casa, nenhuma embaixo da terra. Volume pela força da chuva, no canal Ambiente. Gravação CC0 de Ylmir (opengameart.org/content/rain-loopable), montada em laço por `tools/scripts/audio_livre.py --id=amb.chuva`.
- **Alternativa descartada:** ruído sintetizado (soa a chiado).

## D-222 — Bicho sente a chuva
- **Data:** 2026-12-22.
- **Decisão:** na chuva forte, pombos e corvos vão embora e voltam quando ela passa; galinhas, ovelhas e cachorro se deitam; gatos de rua somem (`chuva: some` em `fauna.yaml`). Na chuva fina de Fornal nada muda, porque lá ela é o tempo normal.

## D-223 — Sons presos a lugares
- **Data:** 2026-12-22.
- **Decisão:** a forja, as lareiras e os fogões crepitam e o eixo do moinho range, com volume pela distância (`lugares` em `assets/config/oficios.yaml`; laços feitos por `audio_livre.py --id=amb.lugar`). A taverna fica de fora porque o som de fundo dela já traz o fogo.

## D-224 — Dois defeitos de desenho corrigidos
- **Data:** 2026-12-22.
- **Gente e bicho pretos:** o ator sem efeito herdava a cor do objeto desenhado antes dele. Depois de uma árvore escurecida da borda saía preto; depois de um objeto translúcido, translúcido. Agora o branco é definido sempre (`SceneRenderer.drawSorted`).
- **Cursor do tema em escala 3:** a imagem de 96 px era recusada (a libGDX pede potência de 2) e ficava a seta do sistema. O quadro agora cresce até 128 com margem transparente (`Tema.cursor`).

## D-225 — Som do mapa não segue para o menu
- **Data:** 2026-12-22.
- **Correção:** a chuva (D-221) e os sons de lugar (D-223) continuavam tocando no menu principal depois de sair do jogo. O menu agora pede silêncio aos dois, como já fazia com o ambiente.

## D-226 — O dia precisa de aposta e de susto: Mentira e imprevistos do trabalho
- **Data:** 2026-12-22. **Pedido do diretor:** "o jogo tá muito chato, deixa mais divertido, porém divertido não é igual a infantil".
- **Diagnóstico:** trabalhar era só pular quatro horas; o jogo de dados que a taverna inteira comenta era um sorteio de 38 % contado em texto; o dinheiro sobrava (perto de 990 cobres no dia 60) e não havia onde arriscar.
- **Decisão 1, Mentira:** jogo de blefe com três dados para cada um, dentro da conversa. Seis pessoas jogam (Lauro, Ciro, Ilka, Emil, Quirino, Teodoro), cada uma com ousadia, desconfiança e um gesto próprio quando blefa. Observação faz reconhecer o gesto mais cedo; Ofício permite virar um dado e ser pego. O dado de Lauro é mesmo viciado. Cada um tem um limite de perda por dia. Quem depena Ciro ouve dele a oferta da faca do pai.
- **Decisão 2, imprevistos:** 28 cenas curtas no meio dos trabalhos, cada uma uma vez por partida, com risco dito em palavras ("Vigor, arriscado") e consequência em paga, opinião, grupo ou item. A última escolha é sempre a sem risco. O primeiro serviço da partida sempre tem um; depois, 60 %.
- **Tom:** nada de pontos, conquista, contagem ou festa na tela. O que se ganha é dinheiro, opinião e vergonha.
- **Sem mudança no save:** só marcas e variáveis. Não se salva no meio da partida nem do serviço.
- **Descartado:** minijogo de martelo no ritmo (repetitivo e com cara de jogo de celular); mostrar a porcentagem exata; carta e xadrez (regras longas).

## D-227 — O mapa se examina
- **Data:** 2026-12-22. **Pedido do diretor:** "tem que dar mais detalhes ao jogo, os detalhes que são importantes, a riqueza do mapa".
- **Diagnóstico:** o PRD pede objetos que se inspecionam (RF-009) e uma camada a mais para quem observa bem (RF-184). Nenhum dos dois existia: o cenário era bonito e mudo.
- **Decisão:** 124 detalhes em `content/details/*.yaml`, cada um lido como diálogo narrado, sem retrato. O texto muda com hora, tempo, arco e o que o jogador fez. Vinte têm uma segunda camada por Observação; sem ela, fica só a pista de que há mais. Alguns ensinam um fato (fonte "olhos"), poucos têm escolha.
- **Objetos novos:** 25 vestígios feitos no Blender por script (`construcoes/vestigios.py`), postos 46 vezes. O `ContentDb` os soma à área na carga; os mapas e seus geradores não mudaram.
- **Alt mostra os nomes** do que há por perto; o que já se viu fica apagado. Não é marcador de missão: mostra tudo por igual, importe ou não.
- **Fios sem aviso:** alguns detalhes se ligam entre si (o cavalo riscado no batente, no mato e na pedra pequena), e nada no jogo diz que há um fio.
- **Leitor de regras mais rígido:** `time` com campo desconhecido agora é erro. Antes virava uma condição sempre verdadeira.
- **Sem mudança no formato do save:** só marcas (`visto.*`).
- **Descartado:** brilho ou ícone sobre as coisas (cara de caça ao tesouro); contador de detalhes vistos.

## D-228 — As pessoas reparam no que você mexeu
- **Data:** 2026-12-22. Continuação da D-227: o mapa passou a falar, mas ninguém reagia.
- **Decisão:** 46 reações de 37 pessoas a detalhes examinados ou mexidos (a carta da praça, o cavalo devolvido, o altar roubado, a gaveta de Trenk). Moram nas aberturas, com `now: true`: passam na frente das outras, uma vez só, e nunca na primeira conversa. Uma por conversa, para ninguém despejar três assuntos.
- **Limite:** são só fala. A consequência em opinião ou grupo já vem do próprio detalhe. Nenhuma confirma mistério: quem sabe, desconversa.
- **Descartado:** reação na hora, em balão (pareceria que a vila inteira vigia o jogador).

## D-229 — Dinheiro com destino
- **Data:** 2026-12-25. O trabalhador terminava o dia 60 com ~985 cobres e nada em que gastar.
- **Decisão:** cinco gastos ligados a gente, não a loja: rodada para a casa (Marta 12, Ilda 16, Ruhl 8), barril da festa (20), sal adiantado a Rede (60, volta em 48 h ou muda o desfecho do sal), caixa da greve (25, pesa no acordo) e coleta do rapaz ferido (10).
- **Descartado:** baixar os salários (pune quem está começando) e itens caros de vitrine.
- **Limite:** o robô não conversa, então os testes não medem quanto um jogador gasta de fato.

## D-230 — Correções da revisão de código e da leitura dos textos
- **Data:** 2026-12-25. Um agente revisou o código recente e outro leu 666 textos.
- **Decisão:** sete defeitos corrigidos (porta vence bicho e detalhe no clique; Esc na Mentira paga quem ganhou; Lábia da mesa só na primeira partida do dia; Esc no imprevisto vale a última escolha), 43 textos mudados e 28 condições acertadas. `onWin` nos encontros: segurar o portão de Brasa-Velha agora conta para a história.

## D-231 — O que dois estreantes não conseguiram fazer
- **Data:** 2026-12-25. Dois agentes jogaram os primeiros dias, um por origem, e deram 24 achados.
- **Dormir:** não havia como, a não ser apertar T de hora em hora. A cama do jogador, nas duas origens, oferece "(dormir até de manhã)" das 19 às 5 h; no Cadinho, Ilda aluga cama por 3. Efeito novo `sleep`.
- **Pergunta respondida some por 12 dias** quando a resposta não tem consequência, com qualquer redação. Trocar só a pergunta enganava: parecia nova e a resposta era a mesma. Descartado: escrever várias respostas para cada pergunta (são centenas, e o fato é um só).
- **Assembleia:** a cena pedida no meio da conversa espera a conversa fechar; antes acontecia sem o jogador.
- **Prensa:** a escolha marca o dia. A denúncia sai na quarta à noite, o conserto na manhã seguinte e o silêncio leva de 2 a 3 dias, com tempo de voltar atrás. Trenk também anota a queixa.
- **Turno:** falta e multa aparecem na tela, e a multa sai da próxima paga. Hask só cobra falta de quem faltou.
- **Calendário:** o ano das Terras de Ferrugem começa em Colheita; "Gelo" com maçã no pé não combinava.
- **Mapa:** região sem mapa desenhado (Fornal) mostra a lista dos lugares visitados, em vez do vale de Pedra-Mansa.
- **Outros:** Avel não conta como novidade o que nega (`quiet`); Celi continua dando serviço depois do cachorro; o caderno abre onde há algo escrito e para o relógio; 22 itens sem ícone usam um parecido até terem o seu.
- **Referência:** as cinco crônicas do trabalhador foram regravadas. Só o hash mudou, por causa do silêncio de Avel e do contador de serviços no Posto; sem os dois, a antiga confere.

## D-232 — O jogo se chama Dívida de Sal; a vila, Covelas; e há um executável que não envelhece
- **Data:** 2026-12-25, a pedido do diretor ("etrava é muito feio"; "coloca outro mais realista").
- **Jogo:** **Dívida de Sal**. Junta a Crise do Sal, a mecânica central (o preço passa de uma pessoa a outra) e o submundo que ele quer na 0.5. Uma busca rápida não achou jogo com esse nome na Steam; falta a busca de marca. Descartados: Sal e Ferrugem (perto de Salt and Sanctuary e de Rust), Nó de Cobre (é só um arco).
- **Vila:** **Covelas**, nome de povoado comum, que quer dizer "pequenas covas": a terra cede e há algo embaixo dela. Só o texto mudou: 148 trocas. O id `pedra_mansa` e os documentos antigos ficam.
- **Código:** pacotes, tarefas e variáveis continuam `etrava`. Saves antigos em `%APPDATA%\Etrava` continuam valendo; quem nunca jogou grava em `Divida de Sal`.
- **Executável:** `tools/atalho/criar.ps1` põe "Dívida de Sal.exe" na área de trabalho. Ele não leva o jogo dentro: compila o que mudou e abre; se o código estiver quebrado, abre a última versão que funcionou.
- **Referência:** crônicas regravadas; a única diferença é o nome da vila (e o hash).

## D-233 — A demo fecha maior, e só depois vem a loja
- **Data:** 2026-12-25. O jogo será pago, na Steam; nada de itch.io antes.
- **Decisão:** `demo/FECHAMENTO.md` (ordem até a etiqueta), `demo/FORNAL-GRANDE.md` (quatro bairros, 23 lugares, em ondas com portão visual) e `v0.5/PLANO.md` (o submundo como centro da 0.5; a política vira consequência). A etiqueta v0.4.0 espera a cidade.
- **Aprovado** pelo diretor em 2026-12-25.

## D-234 — A Rua das Lanternas sobe em degraus, e o que falta de arte aparece em cinza
- **Data:** 2026-12-25.
- **Traçado:** três trechos, cada um recuado para o norte em relação ao anterior, com casas só do lado norte e muro baixo ou quintal ao sul. Na câmera do jogo, uma casa tapa o que está a noroeste dela; assim nenhuma cobre a rua. Descartado: rua com casas dos dois lados (10 m de fachada escondem 15 m de rua) e largo recuado entre duas casas (metade dele sumiria).
- **Ligação:** pela boca do beco do bar e pela ponta leste do Fundo. No Fundo só entraram pontos; terreno e colisão conferidos iguais aos de antes. A saída do beco fica na boca, porque o fundo dele é tapado pelo cortiço.
- **Bloco cinza:** entrada `type: cinza` no manifesto (`cinza.yaml`) mais a pegada do prop; o cliente desenha a caixa com nome, andares e porta. Serve para as próximas ondas. Descartado: reusar as casas prontas (não mostraria o tamanho das novas).
- **Validador:** área sem o ponto `jogador` e com o centro bloqueado agora é erro. Sem isso, quem entrava sem ponto de chegada caía dentro de uma casa; o `ChaosTest` achou.

## D-235 — A Casa de Dona Celeste tem luz própria; a casa comum deixa de ser caixa
- **Data:** 2026-12-25. O "continua" do diretor valeu como aprovação do tamanho da rua (D-234).
- **Celeste:** sobrado que já foi rico: reboco caído no térreo, tijolo quente em cima, mansarda de lousa, duas janelas salientes de dois andares, pórtico com sacada. As cortinas ficam fechadas e a casa acende em rosa apagado (rampa `flor_rosa`); o resto da rua acende na cor do gás. Nenhum letreiro. Descartado: lanterna vermelha, que na paleta vira laranja e se confunde com a brasa das Terras de Ferrugem.
- **Casa do varal:** três andares baixos, telhado de duas águas com lousa faltando e remendo de chapa, chaminé de quatro bocas, vidro quebrado com trapo, roupa na corda. As outras três variações saem da mesma forma (`geminada`), mudando a ficha.
- **Construtor à parte** (`tools/blender/caldris/casa_noite.py`, tipo `casa_noite`): mexer em `predio_caldris.py` refaria todos os prédios prontos de Fornal. Nenhuma cor nova; pegada e colisão iguais às do mapa cinza.

## D-236 — Fornal tem dias de sol, e quase sempre é domingo
- **Data:** 2026-12-25, a pedido do diretor: "não precisa ser dark o tempo inteiro, pode ter um dia de luz onde a cidade pode respirar".
- **Achado:** o sorteio de Caldris não tinha sol nenhum. A cidade era escura por regra, não por acaso.
- **Motivo no mundo:** no domingo as caldeiras param e a fumaça baixa. Sol em 75 % dos domingos e em 14 % dos outros dias (`weatherByDay` em `regions.yaml`). O sorteio continua sem estado e fora do save; uma partida em andamento pode ver outro tempo do que veria antes.
- **Na tela:** só em Caldris, o sol multiplica a cena por até 1,4 depois da luz (tijolo escuro não clareia só com menos nuvem), a vinheta cai à metade, sai menos vapor e passam mais pássaros. De noite nada muda.
- **Na rua:** `crowds.yaml` aceita `dias` e `tempo`; no domingo de sol ninguém carrega nada no Fundo, no Meio e nas Lanternas. Vinte e duas falas novas, duas para cada um dos onze de Fornal.
- **Descartado:** clarear a cidade toda, sempre. O dia aberto só vale pelo contraste.

## D-237 — A Rua das Lanternas com arte: cada lugar se reconhece pela silhueta
- **Data:** 2026-12-25. Visual das duas primeiras fachadas aprovado pelo diretor.
- **Lugares:** o Coreto é azul gasto, com frontão e marquise de bicos de gás; os banhos, azulejo verde-água, arcos embaçados e chaminé; o barbeiro, o poste listrado; Azambuja, as três bolas de latão e vitrine com grade; a pensão, uma cama pintada na tabuleta e cobertor na janela de quem dorme de dia. Nenhum letreiro escrito.
- **Casas comuns:** andaime, janelas muradas, porão habitado e varal. Falha e remendo de telhado são sorteados por casa.
- **Nenhuma cor nova** na paleta; pegadas e colisões iguais às do mapa cinza.

## D-238 — Os onze móveis da noite
- **Data:** 2026-12-25.
- **O quê:** piano, sofá, biombo, palco, camarote, ringue, banheira, caldeira, cadeira de barbeiro, espelho e vitrine, em módulo próprio do Blender (`moveis_noite.py`), para não refazer a arte antiga. Couro, veludo, vidro e latão; quase nenhum ferro.
- **Mesmas pegadas** do mapa cinza. O palco e a caldeira têm luz própria. `cinza.yaml` ficou vazio.
- **Camarote sem teto:** com ele, os assentos sumiam.

## D-239 — Casas abertas: toda porta responde
- **Data:** 2026-12-25, a pedido do diretor: entrar em toda casa, falar com todos, ser ignorado, recusado ou posto para fora.
- **Decisão:** a promessa é "toda porta responde", não "toda casa abre". Três degraus: voz atrás da porta, cômodo, pessoa com conversa. Regras em `core-sim` (`Casas`), casas em dados (`casas.yaml`), projeto em `docs/expansao/demo/CASAS-ABERTAS.md`.
- **Piloto antes da massa:** cinco casas da Rua das Lanternas, com seis moradores novos (provisórios: nomes e falas pedem leitura do diretor).
- **Falas soltas:** quem não tem conversa escrita diz frases que não se repetem até acabarem. Cumprimentar todo dia abre a porta de quem só recebe conhecidos.
- **Estado no save sem campo novo:** flags e variáveis `casa.*`; saves antigos continuam abrindo.
- **Crônicas de referência regravadas:** só o hash mudou, pelos seis NPCs a mais; nenhum acontecimento.
- **Descartado:** interior gerado por sorteio (móvel sem dono não conta nada) e nome para cada figurante.

## D-240 — Conversa curta em cima da cabeça, e sem filtro
- **Data:** 2026-12-26, a pedido do diretor: nada de tela com retrato para conversa curta; falas agressivas, com racismo, preconceito, xenofobia e +18.
- **Passantes:** 258 frases novas, conforme quem fala, o lugar, a hora e a origem do jogador. Insistir irrita; na terceira vez a pessoa estoura e alguém ao lado comenta.
- **Gente com nome:** 207 recusas, próprias de cada um, no lugar do "Com você eu não falo" que todos diziam. Quem está de mal responde torto antes de aceitar conversa.
- **A tela fica para conversa de verdade.** Fala curta sem pergunta nem consequência vira balão; aviso e cobrança (`keep`, efeitos) continuam na tela.
- **Limites:** menor de idade tem baralho próprio, cobrado pelo validador e por teste (dois figurantes têm 15 anos). Ofensas a povos são as do mundo. Regras de escrita em `WRITING.md`.
- **Consequência:** o questionário de conteúdo da Steam precisa declarar isso (`FECHAMENTO.md`).

## D-241 — Gente nos lugares da noite
- **Data:** 2026-12-26.
- **O quê:** dez moradores com rotina, falas e recusas (Celeste, Lídia, Tadeu, Ruben, Azambuja, Cosme, Dita, Gerda, Aurélio, Davi) e fregueses na Casa, no Coreto e nos banhos. Nomes e falas provisórios.
- **Sem serviço ainda:** penhor, aposta, banho e cama são a próxima etapa.
- **Corpos:** usam os de figurantes até ganharem arte própria.
- **Nenhum menor** na Casa de Dona Celeste nem na rua à noite entre os figurantes.

## D-242 — O que se faz nos lugares da noite
- **Data:** 2026-12-26. O "continua" do diretor valeu como sim ao próximo passo da D-241.
- **Penhor** (`economy/Penhor`): deixa-se uma peça pelo preço que um comerciante pagaria; sete dias para resgatar, com um quarto a mais. Vencido, a peça fica dez dias na vitrine pelo dobro e depois some. Volta com o desgaste que tinha. Estado em variáveis, sem campo novo no save.
- **Barbeiro:** corte de dia; à noite, mesa de Mentira valendo até 20 e empréstimo de 10 por 14 em cinco dias. Vencido, um cobrador ronda a rua à noite; o que ele leva não abate a dívida.
- **Pensão:** cama a uma ficha. A bolsa pendurada pode ser roubada; dormir em cima dela dorme mal; guardar com Dita custa mais uma. Cinco bilhetes do homem do outro turno, um por noite dormida.
- **Banhos:** três águas, uma vez por dia. Passa uma hora, cura um pouco e tira cansaço; a de graça às vezes dá febre.
- **Coreto:** espetáculo que muda com o dia, vaia, aposta e desafio no ringue. A luta é conversa com testes em três assaltos: em tempo real, o Davi do ringue e o inimigo apareceriam ao mesmo tempo. Pancada de ringue nunca mata. Às quintas a luta é combinada; quem acerta duas é notado e não aposta mais nesse dia.
- **Casa de Dona Celeste:** conhaque e a mesa perto dos contramestres. Subir ao quarto ficou de fora: a história de Lídia (dívida, proteção, saída) merece arco próprio, e não um preço.
- **Efeitos novos:** `pass` (passam horas) e `pawn` (abre o balcão).
- **Retratos:** a Dreamina respondeu "sem créditos"; os sete são bustos do Blender, provisórios. Os pedidos estão prontos em `tools/dreamina/retratos_lanternas.sh`.

## D-243 — A rua fica no alto de uma cidade, e Covelas abre nove portas
- **Data:** 2026-12-26. O diretor mandou continuar e usar subagentes; quatro fizeram mapas, móveis e texto a partir de `COVELAS-CASAS.md`.
- **Bairro de baixo** (`render/Telhados`, `assets/config/telhados.yaml`): além do muro da Rua das Lanternas aparecem telhados, com janelas acesas à noite. Reaproveita a arte das casas, rebaixada e desenhada antes do chão. Só desenho: mapa e colisão iguais. Descartado: casas de verdade ao sul, que tapariam a rua (D-234).
- **Nove casas:** Doran, Anselmo, Lauro, Ciro, Firmino, Gil, Celi, Bento e Pipo, e a vazia. Cada uma mostra o que o dono não conta. Terreno, colisão e objetos da vila iguais.
- **Rotina:** quem dormia ou comia escondido na porta agora está dentro de casa. Doran almoça em casa e não no banco da praça; sem isso, a porta dele nunca abriria. Celi varre a casa vazia todo dia às 13 h.
- **Dono à porta** responde por ela, e quem entra com licença dele não é intruso (`Casas.quemAtende`).
- **Dormir à vista:** nove moradores e sete corpos de Fornal ganharam a animação; antes ficavam de pé ao lado da cama.
- **Sete móveis** da vila (armário, cadeira de balanço, roca, berço, ferramentas, potes e a lareira apagada).
- **Crônicas de referência regravadas:** nenhum arco mudou. O robô trabalhador deixou de passar pela vila às 22 h, quando já não há ninguém na rua.
- **Visita com dono:** a visita passou a guardar de qual casa é. Indo direto de uma casa a outra (só o console faz isso), a estima do primeiro dono era cobrada pelo segundo, que expulsava o jogador na hora. A fumaça achou.
- **Quadro de render mais largo** para quem dorme: 104 px em Anselmo e num corpo de Fornal; 120 × 112 em Bento e Firmino, cuja enxada e pá já saíam cortadas no alto do golpe.

## D-244 — A conta de Lídia, e o que Azambuja compra por baixo do balcão
- **Data:** 2026-12-26. O "continua" do diretor valeu como sim ao próximo passo da D-243.
- **Arco `l1_lidia`:** dívida, proteção e saída presas numa só. A Casa vendeu a aliança de Lídia há quatro anos e nunca abateu o dinheiro da conta; a mesma dona mente por ela ao homem que a procura. Sem o jogador ela fica (3 em 5) ou sai de madrugada (2 em 5).
- **O jogador** pode emprestar vinte fichas (ela só aceita como dívida, e paga), cobrar a aliança de Celeste ou entregar Lídia por oito fichas. Este é o único desfecho trágico, e só acontece pela mão dele.
- **Sem romance, resgate nem preço:** Lídia recusa presente, e nada na conversa sugere outra coisa.
- **Depois que sai,** ela dorme na cama da lavadeira quando esta levanta, lava com ela à tarde e trabalha nos banhos à noite.
- **Coisa roubada tem dono** (`economy/Roubado`): peça tirada de contêiner alheio fica marcada. Comerciante da mesma gente do dono não compra; o penhor não dá etiqueta.
- **Venda sem etiqueta:** só depois de Azambuja confiar (opinião 6; cada resgate em dia vale 3). Paga inteiro pelo que vem de longe e metade pelo que é de Fornal. Descartado: o dono achar a peça na vitrine, porque Azambuja não seria burro a esse ponto.
- **Três peças** que só valem dinheiro (relógio, castiçal, broche) e onde achá-las. O relógio também está no baú de Lauro.
- **Retrato** de Lídia: busto do Blender, provisório; pedido pronto em `tools/dreamina/retratos_lanternas.sh`.

## D-245 — As oito portas do Fundo e do Meio, e o traçado que esvazia duas
- **Data:** 2026-12-26. O "continua" do diretor valeu como sim ao próximo passo da D-244. Espinha em `docs/expansao/demo/FORNAL-CASAS.md`.
- **Cinco cômodos** (Brill, Olga Pruss, Rassen, Hask, Trenk) e **dois cortiços** que só respondem pela porta. O cortiço por dentro continua na onda 4 de `FORNAL-GRANDE.md`.
- **A porta de Hask** era um ponto no meio da rua, sem casa. Passou para a primeira casa do traçado, e Trenk mora na segunda, parede com parede. Descartado: construir uma casa nova na praça, que mudaria a colisão aprovada.
- **O traçado tem consequência que se vê:** nos quatro desfechos de `c3_tracado` as duas casas do lado leste ficam vazias. Os Brill vão para o cortiço; Olga vai para a casa dos Rassen, que ela xingava. O jogador não tem como impedir (C3).
- **Reservado que não é cama:** na casa de Trenk o limite é o canto do prelo.
- **Rotinas:** Hask janta em casa das 19 às 20 h; Trenk imprime em casa das 19 às 21 h. Os dois dormem à vista, em vez de sumir na rua.
- **Seis corpos próprios** para os moradores novos, em vez de figurantes repetidos. Quatro móveis novos: mesa de dormente, mudança amarrada (com estado), prelo e esteiras.
- **Crônicas de referência regravadas:** nenhum arco mudou; entraram as caixas de Olga.
- **Máquina:** `renderArt` rodado com `-Pprocessos=3`; o `local.properties` ainda diz 5, acima do limite combinado.

## D-246 — As catorze portas de Brasa-Velha
- **Data:** 2026-12-26. O "continua" do diretor valeu como sim ao próximo passo da D-245. Espinha em `docs/expansao/demo/BRASA-CASAS.md`.
- **Cinco cômodos** (Mina, Silvana, Teodoro, Quirino e a casa que Rui e Vicente dividem) e **nove portas que só respondem**. Descartado: abrir a casa de Juna, que vive nos fornos, e a de Nonô, porque o cão é do arco B2.
- **Rotinas mudadas** para que alguém esteja acordado em casa: Mina das 18 às 21 h, Silvana até 21h30, Teodoro das 17 às 19 h, Quirino das 22 à meia-noite, Rui até as 22 h. Sem isso, toda casa só teria gente dormindo.
- **A casa dos cobradores não tem tranca.** De dia se entra; às 19 h Rui acha quem está lá. Se a Rota sair da cidade, a casa fica aberta e vazia.
- **O reservado dos cobradores é meio quarto:** o lado de Vicente, além de um risco de giz.
- **As quatro pedras de Mina** são indício, sem dar fato nem confirmar nada: quem já sabe dos quatro da carroça entende.
- **Seis móveis novos** (cama de tijolo, caixão, estante de tijolos, mesa e varal de mapas, risco de giz) e **seis corpos** refeitos com a pose de dormir.
- **Banco de tijolo serve de assento** em toda Brasa-Velha: quem bebe perto de um deles se senta.
- **Móvel e objeto só ficam translúcidos** quando a pegada e a altura cobrem o jogador, não o quadro da imagem, que pode ter margem vazia. O fogareiro de chapa passou a iluminar.
- **Crônicas de referência regravadas:** só o hash mudou; nenhum arco foi afetado.

## D-247 — Pacote da demo com as casas, e o bench que não minimiza
- **Data:** 2026-12-26. O "continua" do diretor valeu como sim ao próximo passo da D-246.
- **Decisão:** o pacote 0.4.0 é refeito com as três ondas de casas; a versão não muda, porque a etiqueta `v0.4.0` ainda não saiu.
- **Decisão:** com `--bench`, a janela em tela cheia não minimiza ao perder o foco, e medida com janela 0x0 sai marcada como INVÁLIDO. O jogo normal continua minimizando.
- **Alternativa descartada:** medir com a janela oculta enquanto o diretor usa o PC (o número não se compara com os anteriores, em 1920×1080 e máquina livre).

## D-248 — O bench mede com a janela oculta
- **Data:** 2026-12-26. Pedido do diretor: não ocupar a tela principal dele.
- **Decisão:** `gradlew :game-client:bench` roda oculto, sem moldura, em 1920×1080; `-Ptela` mede em tela cheia. Substitui a alternativa descartada na D-247: as quatro cenas já medidas em 22/12 deram números próximos, então o método serve para comparar.
- **Cuidado:** fixar o zoom em `-Pcmds` (`zoom 1`). Com a janela já grande, o jogo abre mais perto e o FPS sai maior.
- **Alternativa descartada:** abrir no segundo monitor (1440×900, tamanho diferente, e ainda aparece e tira o foco).

## D-249 — O golpe tem peso (combate, etapa 1)
- **Data:** 2026-12-26. O "só continua" do diretor valeu como sim à próxima etapa de `demo/FECHAMENTO.md`, que põe o combate antes das ondas 2 a 4 de Fornal.
- **Aviso no chão:** uma cunha sai do inimigo para quem ele vai acertar e termina de encher quando o golpe sai. Descartado: arcos no limite do alcance; com seis inimigos viravam rabisco.
- **Impacto:** o mundo para de 0,05 a 0,11 s, e num bando os golpes comuns não param a tela mais de uma vez a cada 0,3 s. Só na tela: a simulação não muda.
- **Recuo:** o golpe pesado joga o inimigo 0,9 m para trás (vezes `recoil` do tipo), deixa-o 0,6 s sem reagir e corta o golpe anunciado. O golpe comum só sacode o desenho.
- **Motivo do comum não empurrar:** medido em 200 lutas por linha, 0,15 a 0,2 m por golpe tirava o alvo do alcance; contra três saqueadores, com Luta 30, a vitória caía de 15,5 % para 3 %. Sem isso, a tabela contra gente fica igual à de antes.
- **Aviso mais longo em bicho:** lobo de 0,35 para 0,45 s; cão de 0,40 para 0,45 s. A voz do bicho passou do acerto para o começo do golpe: também é aviso.
- **Som por material** (`som_por_item` e `som_por_inimigo` em `animacoes.yaml`): punho, corte, pancada e o corpo de terra do vulto. Fontes CC0 que já estavam no projeto.

## D-250 — Briga não é guerra (combate, etapa 2)
- **Data:** 2026-12-26. O "continua" do diretor valeu como sim, com pedido de usar subagentes. Contrato e espinha em `docs/expansao/demo/BRIGA.md`; quatro cartões (núcleo, tela, conteúdo, arte).
- **Gente cai, não morre**, em qualquer luta: fica desacordada 45 s, pode ser revistada uma vez e vai embora. Matar é um ato à parte, com confirmação na tela. Bicho e vulto continuam morrendo. O saque deixou de ser automático contra gente.
- **Encontro `brawl`:** punho por padrão, mesmo com arma equipada; X saca. O primeiro acerto com arma comete `puxou_arma`, e quem briga larga mais cedo. Garrafa e banquinho se agarram no chão, atordoam e quebram.
- **Perder uma briga custa pouco:** acorda no mesmo lugar, 1 h depois; dinheiro só se vai com quem rouba.
- **Três brigas:** bar de Fornal (sexta e sábado), Coreto e o cobrador de Cosme.
- **Dificuldade medida** (400 lutas, robô que esquiva bem, Luta 5, de punho): bar 49,5 %, Coreto 46,5 %, cobrador 69,3 %. Agarrando: 99,3, 98,8 e 87,3 %. As lutas comuns deram a mesma tabela de antes.
- **Placas:** com quatro ou mais inimigos à vista, só o alvo, o apontado e quem apanhou há pouco mostram o nome; os outros, uma barra fina.
- **Descartado:** subir o dano do punho (ficaria melhor que a faca) e trocar o ringue de Davi por luta em tempo real (D-242 continua).
- **Arte:** `golpe_soco` foi acrescentado às 12 folhas do jogador sem refazer os quadros antigos. Um `renderArt -Pforce` mudaria a queda do aprendiz, porque o kit mudou depois daquelas folhas.

## D-251 — Armas que se jogam diferente, e a guarda (combate, etapa 3)
- **Data:** 2026-12-26. O "continua" do diretor valeu como sim.
- **Faca:** alcance 1,4 m, um golpe a cada 0,4 s, pouco fôlego; dói 1,8 vez mais em quem arma um golpe ou está tonto. Dura 80 golpes em vez de 40, porque bate o dobro.
- **Martelo:** um golpe a cada 0,9 s, mais fôlego, e abre a guarda. Dano de 5 para 6.
- **Lança curta:** alcance 2,4 m; o golpe segura quem avança. A menos de 1,15 m, dói a metade. Não atravessa parede nem mesa. Dano de 6 para 7.
- **Cajado:** alcance 2 m, dano de 4 para 5. **Machadinha:** igual; é a arma sem truque.
- **Guarda, nova:** saqueador (25 %) e desertor (50 %) erguem os braços por 1,5 s depois de um golpe comum. Só passa um quarto do dano. Martelo, golpe pesado, empurrão e objeto de briga abrem a guarda, e o inimigo fica 1,2 s exposto. Sem guarda, quebrar guarda não significaria nada.
- **Quem não se guarda:** bicho, vulto e quem briga de soco, para não mexer na dificuldade da D-250.
- **A lança não se conseguia em lugar nenhum.** Agora está na banca do Posto e na parede de Azambuja (16 fichas, uma só).
- **Medido** (200 lutas por linha, robô): com o martelo inicial, tudo parecido com antes, menos três saqueadores com Luta 30, de 15,5 para 35 % de vitória. Com dano 7 ia a 46,5 %, e por isso ficou em 6.
- **Referência regravada:** nas dez crônicas só mudou o hash, por causa do estoque do Posto.
- **Descartado:** folha nova de guarda no Blender; o primeiro quadro do golpe já é a pose de braços erguidos.

## D-252 — Gente com medo (combate, etapa 4)
- **Data:** 2026-12-27. O "continua" do diretor valeu como sim.
- **Coragem:** quantos sustos o inimigo aguenta. Só a queda (ou a execução) de um companheiro do mesmo encontro assusta; rendição e fuga não, para não virar dominó. Quem aguenta, vacila 0,8 s e perde o golpe que armava; quem não aguenta rende-se ou foge.
- **Só gente.** Lobo, cão e vulto não se abalam: com o lobo se abalando, a caça de pele cairia pela metade.
- **Quem puxa o bando:** Cabeça do bando (estrada e Posto) e Cabo sem baixa (portão de Brasa-Velha) no lugar de um dos comuns; nas brigas, o brigão. A queda dele pesa mais e a placa com o nome nunca se esconde. Folhas que já existiam (`saqueador_b`, `desertor_b`).
- **Chefe não é mais forte.** Com vida 48 e dano 9, saqueador e cabeça davam 25,5 % de vitória com Luta 5, contra 62 % do bando antigo. Com vida 38 e dano 8 dão 51,5 %.
- **Medido** (200 lutas por linha): com Luta 60, mirar o cabo vence 73,5 % (três desertores comuns, 51 %). Com Luta 5 e 30, mirar o chefe não rende mais que bater no mais perto. Brigas de punho com Luta 5: bar 52 %, coreto 47 %.
- **Descartado:** coragem sorteada por pessoa (o jogador não teria como aprender a regra); barra de moral na tela (a palavra "vacilou" e a fala bastam).

## D-253 — A ferida que fica (combate, etapa 5)
- **Data:** 2026-12-27. O "continua" do diretor valeu como sim.
- **Quando:** quem apanha até ficar com menos de um terço da vida (luta ou briga) sai com a mão machucada. Vencendo ou perdendo. Pedir para parar antes disso evita.
- **O que custa:** a paga do trabalho cai para 60 % por três dias. Apanhar de novo renova, não soma. A cota do turno não muda: paga menor e multa pela mesma mão seria punir duas vezes.
- **Quem repara:** os 13 que dão serviço e o Belmiro, uma fala cada, na primeira conversa comum depois da surra (fala de história passa na frente). O aviso de fim de serviço diz por que veio menos.
- **Como:** uma aflição a mais (`mao_machucada`, origem `vigor`, que nenhuma prática usa hoje). Se um dia houver prática com custo de vigor, separar.
- **Descartado:** perda de dano na luta (castiga quem já está perdendo) e cura por item (o tempo basta na demo).

## D-254 — Mata funda e passagens pela beira (amostra em Covelas)
- **Data:** 2026-12-27. Pedido do diretor: demo mais bela, sem sistema novo.
- **Mata:** em Covelas, 30 tiles além da borda (eram 14), claros nos primeiros e escurecendo para um verde-azulado.
- **Passagem:** Covelas ↔ Posto ganha placa, cursor de caminho, nome na beira da tela, vão clicável e um escurecer na chegada, sem som de porta.
- **Só desenho** (`assets/config/passagens.yaml`): mapa, colisão e `core-sim` não mudam.
- **Medido** (borda oeste, 1920×1080, jogo oculto): de 383 para 307 quadros em média; pior 1 % de 226 para 147.
- **Fornal:** o diretor pediu replanejamento (parede invisível ao lado do cortiço, poucas casas e ruas). Fica como etapa 2 do plano, primeiro em mapa cinza; a regra "áreas aprovadas não mudam de colisão" de `FORNAL-GRANDE.md` deixa de valer. As ondas 2 a 4 ficam para depois da demo.

## D-255 — Fornal replanejada: o Fundo e o Meio em quarteirões
- **Data:** 2026-12-27. Etapa 2 do plano; o "continua" do diretor valeu como sim.
- **Problema:** parede invisível ao lado do cortiço, prédios soltos num tabuleiro, poucas ruas; o Meio pior.
- **Fundo:** de 96 × 59 para 112 × 84 m. Rua das Caldeiras, Rua do Cortiço, canal, cais, pátio das fábricas e Rua de Baixo, ligadas por travessas. O cortiço do jogador fica no meio de um quarteirão.
- **Meio:** de 84 × 40 para 96 × 70 m. Rua do Traçado, largo da assembleia e do mercado e Rua das Oficinas, com travessas e um pátio.
- **Fechamento:** nenhuma rua acaba no vazio (guarda-corpo, muro, grade, portão, canal); além das bordas, telhados (`telhados.yaml`).
- **Ruas paralelas afastadas:** um prédio de 10 m esconde cerca de 15 m atrás dele; no intervalo há quintais fechados.
- **Arte:** nenhuma nova. São as fachadas que já existiam (Fornal e Lanternas), emendadas; a variedade vem depois do sim no tamanho.
- **Preservado:** pontos, portas, interiores, gente e falas. Mudaram de lugar os objetos de examinar e dois bandos de bichos. Save antigo em Fornal que caia em parede volta ao ponto de chegada.
- **Descartado:** ruas paralelas coladas com a fachada do lado de cá esmaecida (a rua sumiria quase inteira).

## D-256 — Fornal com cor: dez fachadas novas
- **Data:** 2026-12-27. O "continua" do diretor valeu como sim ao tamanho (D-255).
- **O quê:** dez fichas `geminada` (5, 8 e 12 m) em cal, ocre, verde gasto, tijolo vermelho e chapa; telhado de lousa, telha ou chapa. Materiais novos em `casa_noite.py` e campos `cinta`, `telhado` e `descascado`.
- **Sem mudar o mapa:** mesmas pegadas. As portas que se abrem ficam no meio da fachada desenhada.
- **Mantido:** o cortiço do jogador, o bar, as oficinas com forja, a assembleia, a caldeiraria e as casas das Lanternas.
- **Descartado:** só variar a semente das fachadas antigas (continuaria tudo roxo).

## D-257 — Fornal cheio
- **Data:** 2026-12-27. O "continua" do diretor valeu como sim às cores (D-256).
- **O quê:** `Enchimento.java` espalha peças que já existiam, com semente fixa: soleiras, quintais e montes de carga. Vizinhas à porta são figurantes em `crowds.yaml`.
- **Colisão:** o que encosta nas fachadas não bloqueia; os montes bloqueiam um tile cada peça e o gerador recusa monte perto de ponto marcado.
- **Canto preto:** os blocos de telhados do leste começam 8 m para dentro do mapa; o chão cobre a sobra.
- **Descartado:** trouxas às portas (liam como mancha azul); arte nova.

## D-258 — Revisão por agentes: textos, falas e três bugs
- **Data:** 2026-12-27. O diretor pediu mais trabalho meu e menos do PC dele.
- **Save:** esquema 11. Quem estava no Fundo ou no Meio perde posição e caminho e é reposto pela agenda; quem vai no grupo fica.
- **Clique:** inimigo caído só recebe o clique se não houver gente no mesmo lugar.
- **Vão de saída:** do ponto para fora (0,5 m de folga, antes 2) e 2 m de lado (antes 3).
- **Não mexido:** sair da briga andando e a contagem da mão machucada, que são escolha do diretor.

## D-259 — Largar a briga custa o nome
- **Data:** 2026-12-27. Pedido do diretor: fugir dá má reputação, com gente falando de você e para você.
- **O que é fugir:** sair da área, ou ficar fora do alcance de todos, depois de alguém já ter vindo para cima. Entrar e sair sem ser notado não conta; pedir para parar (R) continua sendo perder, não fugir.
- **Preço:** ato `fugiu_briga` (quem viu -8, quem ouve -4), grupo `turno` -2, o fato corre como boato.
- **A boca do povo, sete dias:** passantes soltam frase sem ser clicados (`solto: true`, uma a cada 18 s) e respondem com desprezo ao clique; três conversas de rua; Ruhl, Emil, Davi, Aurélio e Cosme cobram, uma vez por fuga.
- **Cobrador incluído:** correr dele salva o bolso, mas a rua vê.
- **Descartado:** marcador ou número de reputação na tela; o que se vê é o jeito das pessoas.

## D-260 — GitHub sempre em dia
- **Data:** 2026-12-27. Pedido do diretor: todo commit sobe para `origin/main`, com as etiquetas.

## D-261 — As quatro pendências da revisão (delegadas)
- **Data:** 2026-12-27. "De resto você decide."
- **Mão machucada:** continua contando por virada de dia.
- **Feno do Posto:** o texto fundo dá pistas (marca de dedo, fardos aos pares), sem nome.
- **"Até mais.":** 19 escolhas viraram despedidas próprias de cada conversa.
- **Exames começando em "Alguém":** ficam; são poucos e distantes.

## D-262 — Polimento do fechamento da demo
- **Data:** 2026-12-27. O "continua" do diretor valeu como sim ao D-259/D-261; item 4 de `demo/FECHAMENTO.md` (as ondas 2 a 4 de Fornal ficaram para depois da demo, D-254).
- **Ícones:** os 22 itens sem arte ganharam modelo próprio (`itens/itens_oficio.yaml`).
- **Bilhete da paga:** um aviso só com os motivos (fome, cansaço, mão, imprevisto, cota, falta); o núcleo informa (`JobFinished.menos`). Saíram os avisos soltos de cota, desconto e mão.
- **Ícones de custo:** os desenhos existiam e o tema não os carregava (quadrado desde a S3).
- **Planta de Fornal:** desenhada por script a partir da colisão dos três mapas de rua; a tela do mapa mostra bairros e portas por onde se passou. Sem Dreamina. **Descartado:** ilustração pintada, que não bateria com as ruas.
- **Manhã em Covelas:** duas bancas e figurantes novos (5 aparências), fila no poço, feira e gente saindo para a lavoura, das 5 às 10 h; pouco de dia, ninguém à noite. As bancas são colisão nova; save antigo parado ali volta ao ponto de chegada. O formato do save não mudou.
- **Áudio:** `demo/OUVIR.md`, gerado dos manifestos.
