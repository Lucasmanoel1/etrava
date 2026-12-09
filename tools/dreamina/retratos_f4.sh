#!/usr/bin/env bash
# Retrato do F4-09 (o supervisor do turno de Fornal), mesmo caminho do R8 (retratos_r8.sh): Dreamina -> arte-bruta/retratos.
# A roupa segue a ficha do Blender (tools/blender/personagens/fn_supervisor.yaml). Caldris: tijolo escuro, ferro pintado, luz de gás.
# Depois: gradlew importPortraits. Uso: bash tools/dreamina/retratos_f4.sh [id ...]
cd "$(dirname "$0")/../.."
STY="Style: 16-bit pixel art game portrait, chunky clearly visible square pixels, limited muted palette of soot black, dark brick red, cold grey, painted iron green and dull brass, strong readable shapes, flat shading with two or three tones per color, dark outline, cold greenish gaslight from the upper left. No text, no watermark, no frame."
TAIL="bust, three-quarter view, plain flat dark grey-brown background. Dark fantasy industrial company town of soot-black brick, boilers and steam, gaslight, late nineteenth century feel, no modern items."
declare -A D
D[fn_supervisor]="a broad upright man of forty-eight, shift supervisor at a boiler works, pale skin, thin greying hair under a tall black hat, a near-black waistcoat with a brass watch chain over a grey long-sleeved shirt, no apron, chin raised, measured unimpressed look of a man who answers to the company for the quota, not for the men"
IDS=("$@"); [ ${#IDS[@]} -eq 0 ] && IDS=("${!D[@]}")
mkdir -p arte-bruta/retratos
for id in "${IDS[@]}"; do
  out="arte-bruta/retratos/$id.png"
  [ -f "$out" ] && { echo "já existe: $id"; continue; }
  json=$(dreamina-canvas node create image --format json --non-interactive --model "${MODELO:-seedream_5.5}" --mode t2i \
    --ratio 3:4 --resolution "${RES:-1.5K}" --title "retrato $id" --prompt "Portrait of ${D[$id]}, $TAIL $STY" \
    --run --wait --credit-ceiling 35 2>&1)
  echo "$id: $json" >> arte-bruta/retratos_f4.log
  res=$(echo "$json" | grep -o '"resourceId":"[^"]*"' | head -1 | cut -d'"' -f4)
  if [ -z "$res" ]; then echo "FALHOU: $id"; echo "$json" | head -c 600; echo; continue; fi
  dreamina-canvas resource download "$res" -o "$out" --format json > /dev/null && echo "ok: $id"
done
