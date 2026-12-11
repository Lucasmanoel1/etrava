# Retratos de NPC — prompts para gerar em qualquer IA de imagem

Desde 2026-12-09 a Dreamina está sem crédito (D-181) e o retrato do Blender não ficou bom. O caminho agora é: o diretor gera a imagem na IA que quiser, quantas vezes quiser, e o jogo converte.

## Passo a passo

1. Copie o **prompt** do NPC (abaixo) e cole na IA de imagem (ChatGPT, Gemini, Midjourney, Leonardo, Ideogram…).
2. Peça a imagem **em retrato vertical 3:4**: o ideal é 1296 × 1728 px, mas qualquer tamanho 3:4 a partir de 900 × 1200 serve. No Midjourney, acrescente `--ar 3:4`.
3. Gere até gostar. Confira:
   - a cabeça e os ombros ocupam o **meio**;
   - há **folga nas bordas**: a importação corta 6 % de cada lado, 8 % em cima e 4 % embaixo (a margem servia para tirar a marca d'água da Dreamina). Chapéu, cabelo e queixo não podem encostar na borda;
   - sem texto, moldura nem assinatura.
4. Salve a imagem como **PNG** em
   `C:\Users\midia\Desktop\Jogo\ETRAVA\arte-bruta\retratos\<id>.png`
   com o `<id>` exato do NPC (ex.: `fn_supervisor.png`). Se já existir um arquivo com esse nome, ele será substituído.
5. No IntelliJ: painel **Gradle** → `ETRAVA` → `tools` → `Tasks` → `assets` → **importPortraits** (ou no terminal: `gradlew :tools:importPortraits`).
   - O script reduz para **96 × 128 px** na paleta do jogo e grava em `assets/retratos/<id>.png`.
   - Ele também atualiza `assets/manifest/retratos.yaml`; o provisório do Blender é trocado sozinho.
6. Para ver o retrato: rode o jogo (`gradlew run --args="--debug"`) e converse com o NPC; para o supervisor, F1 → `origem fornal`. Ou me peça para conferir.

Os retratos de antes estão em `assets/retratos/` (ex.: `dalva.png`, `abdon.png`, `anselmo.png`). A imagem nova deve parecer da mesma família.

## Estilo (vale para todos)

- **Pixel art de jogo 16 bits**, pixels quadrados grandes e visíveis, poucas cores, sombra chapada em 2 ou 3 tons, contorno escuro.
- Busto em **três-quartos**: cabeça e ombros, às vezes até a cintura, com as mãos fazendo algo do ofício.
- Fundo com **cenário escuro e desfocado** do lugar da pessoa, nunca liso.
- **Nada de cara de IA**: nada brilhante ou plastificado, nada de pele lisa demais nem de beleza de capa.
- **Rosto com expressão e idade de verdade**: rugas, olheiras, cicatriz, se couber.
- **Dark fantasy**, do fim do medieval ao início industrial. Sem objeto moderno.

**Caldris (Fornal):** tijolo enegrecido de fuligem, ferro pintado de verde-escuro, latão fosco, vapor branco-frio e luz de lampião a gás esverdeada vindo de cima à esquerda.

**Ferrugem (Pedra-Mansa, Brasa-Velha):** ocre, ferrugem, oliva desbotado, cinza quente e marrons, com luz quente de lamparina vindo de cima à esquerda.

---

## fn_supervisor — o supervisor do turno (Fornal, Caldris)

- **Salvar como:** `arte-bruta/retratos/fn_supervisor.png`
- **Quem é:** 48 anos, supervisor do turno da caldeiraria. Responde à Companhia pela cota, não pelos homens. Ereto, queixo alto, passo medido. Não trabalha com as mãos.
- **Roupa (tem de bater com o sprite do jogo):**
  - chapéu alto preto;
  - colete quase preto com corrente de relógio de latão;
  - camisa cinza de manga longa;
  - calça escura;
  - sem avental e sem luva.
- **Corpo e rosto:** corpo largo, pele clara, cabelo ralo e grisalho, bigode grisalho largo.

**Prompt (em inglês, que a maioria das IAs entende melhor):**

```
16-bit pixel art game character portrait, chunky clearly visible square pixels, limited muted palette (soot black, dark brick red, cold grey, dark painted-iron green, dull brass), flat shading with two or three tones per color, dark outline. Bust in three-quarter view, head and shoulders down to the chest, centered, with empty margin around the head and hat.

A broad, upright man of 48, shift supervisor at a boiler works in a grim industrial company town. Pale weathered skin, thin greying hair at the temples, a wide grey moustache, heavy jaw, tired eyes with bags under them, chin slightly raised. Measured, unimpressed expression: a man who answers to the company for the quota, not for the workers. He wears a tall black top hat, a near-black waistcoat with a dull brass pocket-watch chain, a grey long-sleeved shirt buttoned to the collar. No apron, no gloves. One hand holds a small notebook with a pencil.

Background: blurred, dark interior of a boiler works, soot-black brick, riveted iron, faint white steam, a distant furnace glow. Cold greenish gaslight from the upper left, deep shadows on the right side of the face.

Dark fantasy, late 19th-century industrial feel, no modern items. No text, no watermark, no frame, no signature. Vertical 3:4 aspect ratio.
```

**Se a IA errar, ajuste assim:**
- Saiu liso ou "pintura digital": comece com `pixel art, low resolution, 128x170 pixels, upscaled with nearest neighbor`.
- Saiu bonito ou jovem demais: acrescente `aged, rough skin, not handsome, realistic proportions`.
- Faltou o chapéu ou o bigode: repita no fim: `tall black top hat, wide grey moustache`.
- Cores quentes demais: `cold color palette, greenish gaslight, no orange light`.

---

## Modelo para os próximos NPCs (o F5 e o F6 vão pedir vários)

Para cada NPC novo eu acrescento aqui uma seção igual à do supervisor, com:
- o `id` e o caminho para salvar;
- quem é;
- a roupa tirada da ficha do Blender (`tools/blender/personagens/<id>.yaml`), para o retrato bater com o sprite;
- o prompt pronto.

---

## O elenco de Fornal (F5-09)

Mesmo passo a passo do topo. Todos são de **Caldris** (luz de gás esverdeada). A roupa bate com o sprite do jogo (`docs/capturas/f5/elenco.png`). Enquanto a imagem não chega, o diálogo mostra o retrato vazio (D-183).

### operario — o operário (o jogador da origem Fornal)

- **Salvar como:** `arte-bruta/retratos/operario.png`
- **Quem é:** 30 anos, conserta as máquinas das fábricas; ouve a engrenagem antes de ela falhar.
- **Roupa:** boné azul de pala; cabelo preto bagunçado; paletó curto quase preto; camisa cinza arregaçada; lenço de linho no pescoço; ficha de latão no peito. Pele média.

```
16-bit pixel art game character portrait, chunky clearly visible square pixels, limited muted palette (soot black, dark brick red, cold grey, dark painted-iron green, dull brass), flat shading with two or three tones per color, dark outline. Bust in three-quarter view, head and shoulders down to the chest, centered, with empty margin around the head.

A wiry working man of 30, machine repairer in a grim industrial company town. Medium-brown skin, messy black hair under a faded blue flat cap, stubble, alert tired eyes, a small burn scar on one hand. He wears a near-black short work jacket over a grey shirt with rolled sleeves, an off-white linen kerchief at the neck, and a dull brass shift token pinned to the chest. He holds a small hammer.

Background: blurred dark machine workshop, soot-black brick, gears and pipes, faint white steam. Cold greenish gaslight from the upper left, deep shadows on the right side of the face. Dark fantasy, late 19th-century industrial feel, no modern items. No text, no watermark, no frame, no signature. Vertical 3:4 aspect ratio.
```

### fn_colega — Ilka Morn, colega de turno

- **Salvar como:** `arte-bruta/retratos/fn_colega.png`
- **Quem é:** 34 anos, operária da caldeiraria; jura que a prensa é sabotada.
- **Roupa:** lenço vermelho na cabeça com trança; paletó curto quase preto; camisa de linho arregaçada; ficha de latão. Pele clara, magra.

```
16-bit pixel art game character portrait, chunky clearly visible square pixels, limited muted palette (soot black, dark brick red, cold grey, dark painted-iron green, dull brass), flat shading with two or three tones per color, dark outline. Bust in three-quarter view, head and shoulders down to the chest, centered, with empty margin around the head.

A thin woman of 34, boiler-works shift worker, end-of-shift slumped shoulders. Pale skin with soot smudges, brown hair in a braid under a faded red headscarf, sharp suspicious eyes, thin lips pressed together. She wears a near-black short jacket over an off-white linen shirt with rolled sleeves and a dull brass shift token pinned to the chest.

Background: blurred interior of a boiler works, riveted iron, a heavy press machine, faint white steam. Cold greenish gaslight from the upper left, deep shadows on the right side of the face. Dark fantasy, late 19th-century industrial feel, no modern items. No text, no watermark, no frame, no signature. Vertical 3:4 aspect ratio.
```

### fn_gerst — Tavo Gerst, o velho do turno

- **Salvar como:** `arte-bruta/retratos/fn_gerst.png`
- **Quem é:** 68 anos, magro e curvado; acha que a máquina "cansa".
- **Roupa:** boné cinza de pala; barba grisalha cheia; paletó curto cinza; camisa de linho; ficha de latão; bengala.

```
16-bit pixel art game character portrait, chunky clearly visible square pixels, limited muted palette (soot black, dark brick red, cold grey, dark painted-iron green, dull brass), flat shading with two or three tones per color, dark outline. Bust in three-quarter view, head and shoulders down to the chest, centered, with empty margin around the head.

A thin stooped old man of 68, the oldest worker on the shift. Weathered pale skin, deep wrinkles, a full grey beard, thin grey hair under a grey flat cap, gentle watery eyes, the calm of someone who talks to machines. He wears a short grey jacket over a linen shirt, a dull brass shift token on the chest, and leans on a walking stick.

Background: blurred soot-black brick stairwell of a tenement, a gas lamp. Cold greenish gaslight from the upper left, deep shadows on the right side of the face. Dark fantasy, late 19th-century industrial feel, no modern items. No text, no watermark, no frame, no signature. Vertical 3:4 aspect ratio.
```

### fn_jonas — Jonas Kell

- **Salvar como:** `arte-bruta/retratos/fn_jonas.png`
- **Quem é:** 31 anos; aceita a transferência para "uma instalação distante".
- **Roupa:** boné azul; cabelo castanho bagunçado; barba por fazer; paletó curto quase preto; camisa de linho arregaçada; ficha de latão. Pele média.

```
16-bit pixel art game character portrait, chunky clearly visible square pixels, limited muted palette (soot black, dark brick red, cold grey, dark painted-iron green, dull brass), flat shading with two or three tones per color, dark outline. Bust in three-quarter view, head and shoulders down to the chest, centered, with empty margin around the head.

A man of 31, medium build, boiler-works worker. Medium skin, messy brown hair under a blue flat cap, unshaven stubble, a hopeful but uneasy half-smile, as if he has just accepted an offer he does not fully trust. Near-black short jacket, off-white linen shirt with rolled sleeves, dull brass shift token on the chest. He holds a folded paper.

Background: blurred dark street of a factory district, chimneys, gaslight. Cold greenish gaslight from the upper left, deep shadows on the right side of the face. Dark fantasy, late 19th-century industrial feel, no modern items. No text, no watermark, no frame, no signature. Vertical 3:4 aspect ratio.
```

### fn_emil — Emil Kell, o irmão

- **Salvar como:** `arte-bruta/retratos/fn_emil.png`
- **Quem é:** 27 anos, carregador do mercado, largo; irmão de Jonas.
- **Roupa:** faixa de lã crua na testa; mesmo cabelo castanho bagunçado e barba por fazer do irmão; colete marrom sobre camisa de linho arregaçada. Sem ficha. Pele média.

```
16-bit pixel art game character portrait, chunky clearly visible square pixels, limited muted palette (soot black, dark brick red, cold grey, dark painted-iron green, dull brass), flat shading with two or three tones per color, dark outline. Bust in three-quarter view, head and shoulders down to the chest, centered, with empty margin around the head.

A broad heavy-shouldered man of 27, a market porter. Medium skin, messy brown hair held by a band of undyed wool across the forehead, unshaven stubble, a stubborn jaw, worried angry eyes. He wears a brown waistcoat over an off-white linen shirt with rolled sleeves, strong forearms. He looks like the brother of a factory worker.

Background: blurred covered market under an iron roof, crates, gaslight. Cold greenish gaslight from the upper left, deep shadows on the right side of the face. Dark fantasy, late 19th-century industrial feel, no modern items. No text, no watermark, no frame, no signature. Vertical 3:4 aspect ratio.
```

### fn_trenk — Rosa Trenk, do sindicato

- **Salvar como:** `arte-bruta/retratos/fn_trenk.png`
- **Quem é:** 39 anos; fala pelo sindicato na assembleia.
- **Roupa:** cabelo castanho preso; paletó curto azul; faixa vermelha no braço; camisa de linho; ficha de latão.

```
16-bit pixel art game character portrait, chunky clearly visible square pixels, limited muted palette (soot black, dark brick red, cold grey, dark painted-iron green, dull brass), flat shading with two or three tones per color, dark outline. Bust in three-quarter view, head and shoulders down to the chest, centered, with empty margin around the head.

A woman of 39, medium build, a union speaker at a workers' assembly. Pale skin, brown hair pinned up, a firm mouth, steady eyes that have argued with foremen for years, a few early lines on the forehead. She wears a short dark-blue jacket over a linen shirt, a red armband on the left arm, and a dull brass shift token on the chest.

Background: blurred assembly hall with wooden benches and a speaker's platform, gaslight. Cold greenish gaslight from the upper left, deep shadows on the right side of the face. Dark fantasy, late 19th-century industrial feel, no modern items. No text, no watermark, no frame, no signature. Vertical 3:4 aspect ratio.
```

### fn_adal — Wern Adal, fiscal da Companhia

- **Salvar como:** `arte-bruta/retratos/fn_adal.png`
- **Quem é:** 45 anos, magro e alto; traz os editais; o único limpo do lugar.
- **Roupa:** casaco longo claro de lã crua; chapéu de aba da mesma cor; bigode grisalho aparado; pasta de couro com fecho de latão.

```
16-bit pixel art game character portrait, chunky clearly visible square pixels, limited muted palette (soot black, dark brick red, cold grey, dark painted-iron green, dull brass), flat shading with two or three tones per color, dark outline. Bust in three-quarter view, head and shoulders down to the chest, centered, with empty margin around the head.

A tall thin man of 45, a company inspector, the only clean person in a soot-covered district. Pale skin, short grey hair, a neatly trimmed grey moustache, polite cold expression. He wears a long pale undyed-wool coat and a matching brimmed hat, a linen shirt, and holds a leather document case with a brass clasp.

Background: blurred company office building facade with a large clock, gaslight. Cold greenish gaslight from the upper left, deep shadows on the right side of the face. Dark fantasy, late 19th-century industrial feel, no modern items. No text, no watermark, no frame, no signature. Vertical 3:4 aspect ratio.
```

### fn_lom — Hedda Lom, a senhoria

- **Salvar como:** `arte-bruta/retratos/fn_lom.png`
- **Quem é:** 58 anos, baixa; dona do cortiço, cobra o aluguel.
- **Roupa:** cabelo grisalho em coque; xale marrom; camisa de linho; saia quase preta; molho de chaves de latão no quadril.

```
16-bit pixel art game character portrait, chunky clearly visible square pixels, limited muted palette (soot black, dark brick red, cold grey, dark painted-iron green, dull brass), flat shading with two or three tones per color, dark outline. Bust in three-quarter view, head and shoulders down to the chest, centered, with empty margin around the head.

A short woman of 58, landlady of a workers' tenement. Pale skin, grey hair in a tight bun, a narrow suspicious look, thin lips, deep lines around the mouth. She wears a brown wool shawl over a linen blouse and holds a ring of three brass keys.

Background: blurred narrow tenement corridor, peeling plaster, numbered doors, a gas lamp. Cold greenish gaslight from the upper left, deep shadows on the right side of the face. Dark fantasy, late 19th-century industrial feel, no modern items. No text, no watermark, no frame, no signature. Vertical 3:4 aspect ratio.
```

### fn_ruhl — Gaspar Ruhl, dono do bar

- **Salvar como:** `arte-bruta/retratos/fn_ruhl.png`
- **Quem é:** 52 anos, largo e barrigudo.
- **Roupa:** careca com cabelo preto ralo na nuca; bigode preto; camisa cinza arregaçada; avental de linho claro; caneca de ferro.

```
16-bit pixel art game character portrait, chunky clearly visible square pixels, limited muted palette (soot black, dark brick red, cold grey, dark painted-iron green, dull brass), flat shading with two or three tones per color, dark outline. Bust in three-quarter view, head and shoulders down to the chest, centered, with empty margin around the head.

A broad pot-bellied man of 52, owner of a workers' bar. Pale ruddy skin, bald with thin black hair at the back, a thick black moustache, heavy-lidded eyes that have heard everything. Grey shirt with rolled sleeves, a long off-white apron, holding an iron mug and a rag.

Background: blurred bar interior with a wooden counter, shelves of bottles, gaslight and smoke. Cold greenish gaslight from the upper left, deep shadows on the right side of the face. Dark fantasy, late 19th-century industrial feel, no modern items. No text, no watermark, no frame, no signature. Vertical 3:4 aspect ratio.
```

### fn_ambulante — Nena, a ambulante

- **Salvar como:** `arte-bruta/retratos/fn_ambulante.png`
- **Quem é:** 40 anos; vende na rua do Fundo e no mercado do Meio.
- **Roupa:** lenço vermelho na cabeça; xale azul; saia oliva; cesto grande de palha no braço. Pele escura.

```
16-bit pixel art game character portrait, chunky clearly visible square pixels, limited muted palette (soot black, dark brick red, cold grey, dark painted-iron green, dull brass), flat shading with two or three tones per color, dark outline. Bust in three-quarter view, head and shoulders down to the chest, centered, with empty margin around the head.

A woman of 40, a street vendor. Dark skin, black hair under a red headscarf, quick shrewd eyes, a tired friendly half-smile. She wears a blue wool shawl over a linen blouse with rolled sleeves and carries a large straw basket of bread on her arm.

Background: blurred crowded factory street, chimneys, steam, gaslight. Cold greenish gaslight from the upper left, deep shadows on the right side of the face. Dark fantasy, late 19th-century industrial feel, no modern items. No text, no watermark, no frame, no signature. Vertical 3:4 aspect ratio.
```

### fn_varn — Cabo Varn, o guarda

- **Salvar como:** `arte-bruta/retratos/fn_varn.png`
- **Quem é:** 40 anos, largo; ronda o Fundo e o Meio.
- **Roupa:** capacete velho de ferro; capote longo azul-escuro; bigode preto; cassetete de madeira no cinto.

```
16-bit pixel art game character portrait, chunky clearly visible square pixels, limited muted palette (soot black, dark brick red, cold grey, dark painted-iron green, dull brass), flat shading with two or three tones per color, dark outline. Bust in three-quarter view, head and shoulders down to the chest, centered, with empty margin around the head.

A broad man of 40, a town guard corporal. Pale skin, short black hair, a black moustache, a bored hard face. He wears an old dented iron helmet, a long dark-blue greatcoat, a dark wooden belt with a wooden truncheon.

Background: blurred street at night with iron railings and stairs, gaslight. Cold greenish gaslight from the upper left, deep shadows on the right side of the face. Dark fantasy, late 19th-century industrial feel, no modern items. No text, no watermark, no frame, no signature. Vertical 3:4 aspect ratio.
```
