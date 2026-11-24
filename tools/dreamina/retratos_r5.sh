#!/usr/bin/env bash
# Retratos do R5-15 (camada A de Brasa-Velha), mesmo caminho do M7 (retratos_m7.sh): Dreamina -> arte-bruta/retratos.
# A roupa segue as fichas do Blender (tools/blender/personagens/<id>.yaml): o sprite manda no retrato.
# Depois: gradlew importPortraits. Uso: bash tools/dreamina/retratos_r5.sh [id ...]
cd "$(dirname "$0")/../.."
STY="Style: 16-bit pixel art game portrait, chunky clearly visible square pixels, limited muted palette of ochre, rust, faded olive green, warm grey and dark browns, strong readable shapes, flat shading with two or three tones per color, dark outline, warm lantern light from the upper left. No text, no watermark, no frame."
TAIL="bust, three-quarter view, plain flat dark brown background. Dark fantasy decaying foundry town of soot-black brick and rusted iron, late medieval, no modern items."
declare -A D
D[juna_calder]="a stooped broad-shouldered woman in her sixties, master of the town furnaces, dark skin, grey hair tied back under a dark red band across her forehead, a shawl of riveted iron sheet over her shoulders, long brick-red leather apron, thick leather gloves resting on an iron measuring rod, hard measuring eyes that weigh people like metal"
D[garran]="a tall thin man in his late forties, chief toll collector of the road guild at a town gate, pale skin, long lead-grey coat, black wide-brimmed hat, short black hair, a small faded blue kerchief at his neck, a leather ledger held open with a pencil, chin raised, courteous smile that does not reach his eyes"
D[mina]="a short sturdy young woman of twenty-six, foundry worker, medium skin, soot on her cheek, dark headscarf covering her hair, olive shirt with rolled sleeves, thick leather gloves, long pale leather apron, glancing sideways at the viewer, guarded and wary"
D[belmiro]="a thin stooped old man in his sixties, town bonesetter and burn healer, pale skin, thin grey hair, grey stubble, black waistcoat over a grey shirt with rolled sleeves, a worn leather bag of instruments across his chest, a grumbling sour mouth but tired kind eyes"
D[rede_saran]="a firm woman in her late thirties, caravan leader from the salt cantons, dark skin, black hair tied back, wide-brimmed straw hat, a short cape of muted indigo blue over an olive travelling shirt, belt of leather pouches, sun-creased eyes of someone always bargaining"
IDS=("$@"); [ ${#IDS[@]} -eq 0 ] && IDS=("${!D[@]}")
for id in "${IDS[@]}"; do
  out="arte-bruta/retratos/$id.png"
  [ -f "$out" ] && { echo "já existe: $id"; continue; }
  json=$(dreamina-canvas node create image --format json --non-interactive --model seedream_5.5 --mode t2i \
    --ratio 3:4 --resolution 1.5K --title "retrato $id" --prompt "Portrait of ${D[$id]}, $TAIL $STY" \
    --run --wait --credit-ceiling 35 2>&1)
  res=$(echo "$json" | grep -o '"resourceId":"[^"]*"' | head -1 | cut -d'"' -f4)
  if [ -z "$res" ]; then echo "FALHOU: $id"; echo "$json" | head -c 400; echo; continue; fi
  dreamina-canvas resource download "$res" -o "$out" --format json > /dev/null && echo "ok: $id"
done
