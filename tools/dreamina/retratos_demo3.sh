#!/usr/bin/env bash
# Retratos da etapa 3 da demo (vendedor do nó e andarilho), mesmo caminho do R8 (retratos_r8.sh).
# Uso: bash tools/dreamina/retratos_demo3.sh [id ...]; depois gradlew importPortraits.
cd "$(dirname "$0")/../.."
STY="Style: 16-bit pixel art game portrait, chunky clearly visible square pixels, limited muted palette of ochre, rust, faded olive green, warm grey and dark browns, strong readable shapes, flat shading with two or three tones per color, dark outline, warm lantern light from the upper left. No text, no watermark, no frame."
TAIL="bust, three-quarter view, plain flat dark brown background. Dark fantasy decaying countryside road, late medieval, no modern items."
declare -A D
D[vendedor_no]="a man of forty-four, travelling pedlar, medium skin, short black hair, neat black moustache, brown leather wide-brimmed hat, red waistcoat over a white linen shirt with rolled sleeves, straw-coloured neckerchief, a big linen sack on his back, friendly smile that does not reach the eyes"
D[andarilho]="a thin man of sixty-one, wandering pilgrim, pale skin, long grey hair and long grey beard, pale undyed wool cloak over a grey shirt, black band on the arm, holding a wooden cane, the lost look of someone who forgot a word"
for id in "${@:-vendedor_no andarilho}"; do for i in $id; do
  out="arte-bruta/retratos/$i.png"
  [ -f "$out" ] && { echo "já existe: $i"; continue; }
  json=$(dreamina-canvas node create image --format json --non-interactive --model seedream_5.5 --mode t2i \
    --ratio 3:4 --resolution 1.5K --title "retrato $i" --prompt "Portrait of ${D[$i]}, $TAIL $STY" \
    --run --wait --credit-ceiling 35 2>&1)
  res=$(echo "$json" | grep -o '"resourceId":"[^"]*"' | head -1 | cut -d'"' -f4)
  if [ -z "$res" ]; then echo "FALHOU: $i"; echo "$json" | head -c 500; echo; continue; fi
  dreamina-canvas resource download "$res" -o "$out" --format json > /dev/null && echo "ok: $i"
done; done
