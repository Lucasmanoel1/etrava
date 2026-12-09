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
