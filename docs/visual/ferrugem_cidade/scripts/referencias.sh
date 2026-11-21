#!/usr/bin/env bash
# R0-03: referências de Brasa-Velha na Dreamina (canvas "ETRAVA arte"), t2i com Seedream 5.5.
# Só referência de clima, material e silhueta; nunca sprite. Teto do cartão: 150 créditos.
# Uso: bash docs/visual/ferrugem_cidade/scripts/referencias.sh [id ...]
cd "$(dirname "$0")/../../../.."
REF="plain flat light grey background, clean concept art, muted earthy desaturated palette (soot black, burnt brick red-brown, rust, slate grey, dull copper), soft even lighting, dark fantasy, late medieval, no modern items, no text, no watermark."
declare -A P
P[cidade_iso]="High isometric view (about 30 degrees elevation) of a small dark fantasy town of three hundred people grown inside the shell of a dead iron foundry: roofless brick furnace halls reused as houses, twelve squat brick furnace mouths of which only one glows with embers under an open shed, a very tall dead brick chimney towering above everything, low houses of burnt brick with lean-to roofs of corrugated rusty iron sheet and grey slate, heaps of black slag with weeds and small gardens on top, a palisade patched with old bent iron rails, narrow lanes of packed slag. Pixel art game environment concept, clear silhouettes. $REF"
P[rua]="High isometric view of one street corner of a dark fantasy foundry town: two-storey inn of burnt brick with a wooden balcony, a salt warehouse with a wide plank door and a blue cloth banner, a small brick house with a single-slope roof of rusty iron sheet patched with mismatched plates, short brick chimneys, soot stains above the windows, low arched windows, a slag heap turned into a vegetable garden, an old rail used as a fence post. Pixel art game environment concept, readable materials. $REF"
P[materiais]="Material study sheet, six square swatches in a grid seen from the front: weathered burnt brick wall with dark clinker bricks and pale mortar, rusted riveted iron plate, corrugated iron roofing sheet with rust streaks, grey slate roof tiles, black glassy slag with small weeds, dull oxidised copper with green verdigris. No labels. $REF"
P[gente]="Character turnaround reference of a foundry worker of a dark fantasy town, full body front, side and back views: heavy scorched leather apron to the shins, thick leather gloves to the elbow, a cloth kerchief tied over the head and another around the neck, rolled sleeves on a sooty linen shirt, sturdy boots, soot on the face and forearms, tired posture. Realistic proportions. $REF"
IDS=("$@"); [ ${#IDS[@]} -eq 0 ] && IDS=(cidade_iso rua materiais gente)
OUT=docs/visual/ferrugem_cidade/referencias
mkdir -p "$OUT"
gasto=0
for id in "${IDS[@]}"; do
  out="$OUT/$id.png"
  [ -f "$OUT/$id.jpg" ] && { echo "já existe: $id"; continue; }
  json=$(dreamina-canvas node create image --format json --non-interactive --model seedream_5.5 --mode t2i \
    --ratio 4:3 --resolution 1.5K --title "R0-03 ref_$id" --prompt "${P[$id]}" --run --wait --credit-ceiling 35 2>&1)
  rid=$(echo "$json" | grep -o '"resourceId":"[^"]*"' | head -1 | cut -d'"' -f4)
  cred=$(echo "$json" | grep -o '"credit[A-Za-z]*":[0-9.]*' | head -3 | tr '\n' ' ')
  if [ -z "$rid" ]; then echo "FALHOU: $id"; echo "$json" | head -c 600; echo; continue; fi
  dreamina-canvas resource download "$rid" -o "$out" --format json > /dev/null && { echo "ok: $id ($cred)"; gasto=$((gasto + 30)); }
  # guarda em JPG (o PNG de 1,5K pesa ~5 MB; é só referência)
  [ -f "$out" ] && python -c "import sys,os;from PIL import Image;Image.open(sys.argv[1]).convert('RGB').save(sys.argv[2],quality=90);os.remove(sys.argv[1])" "$out" "$OUT/$id.jpg"
done
echo "gasto estimado nesta rodada: $gasto créditos"
