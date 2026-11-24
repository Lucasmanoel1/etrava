#!/usr/bin/env bash
# R5-16: a ilustração do mapa da região (aba "Região" do mapa), no estilo do mapa do vale do M7 (ilustracoes_m7.sh).
# Original em arte-bruta/ilustracoes; depois: gradlew importIllustrations. Uso: bash tools/dreamina/ilustracoes_r5.sh
cd "$(dirname "$0")/../.."
mkdir -p arte-bruta/ilustracoes
STY="Style: detailed 16-bit pixel art, chunky clearly visible square pixels, limited muted palette of ochre, rust, faded olive green, warm grey, dark browns and deep night blue, flat shading with two or three tones per color, dark fantasy, late medieval, melancholic and quiet. No text, no letters, no watermark, no frame, no people."
P="Top-down illustrated map on aged stained parchment of a wide rugged region, seen from straight above. In the lower left corner, a small rural valley: a tiny village of thatched houses among fields, a mill and small woods. A single dirt road runs from the village east to a crossroads trading post with a long house, in the lower middle of the map. From the trading post ONE road, the copper road, continues northeast in one unbroken line to the upper right corner. Halfway along it the road must cross a winding river that runs from the top edge to the bottom edge of the map, between the trading post and the town: exactly where the road meets the river there is a broken stone bridge, a shallow ford beside it, a toll barrier and a few small tents on the near bank. Past the river the same road climbs barren hills to a walled town of soot-dark brick in the upper right, with many tall brick furnace chimneys, one much taller than the rest, and grey slag heaps around the walls. No other roads branch off. Dry moorland with scattered rocks, dark pine woods along the edges, blank parchment margins. Hand-inked outlines, faded colors, small simple icons"
id=mapa_regiao
out="arte-bruta/ilustracoes/$id.png"
[ -f "$out" ] && { echo "já existe: $id"; exit 0; }
json=$(dreamina-canvas node create image --format json --non-interactive --model seedream_5.0_pro --mode t2i \
  --ratio 16:9 --resolution 2K --title "ilustracao $id" --prompt "$P. $STY" \
  --run --wait --credit-ceiling 80 2>&1)
res=$(echo "$json" | grep -o '"resourceId":"[^"]*"' | head -1 | cut -d'"' -f4)
if [ -z "$res" ]; then echo "FALHOU: $id"; echo "$json" | head -c 600; echo; exit 1; fi
credits=$(echo "$json" | grep -o '"maxCredits":[0-9]*' | head -1)
dreamina-canvas resource download "$res" -o "$out" --format json > /dev/null && echo "ok: $id ($credits)"
