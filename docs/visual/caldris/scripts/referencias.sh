#!/usr/bin/env bash
# F0-03: referências de Fornal (Caldris) na Dreamina, t2i com Seedream 5.5, como o R0-03.
# Só referência de clima, material e silhueta; nunca sprite. Teto do cartão: 150 créditos.
# Uso: bash docs/visual/caldris/scripts/referencias.sh [id ...]
cd "$(dirname "$0")/../../../.."
REF="plain flat light grey background, clean concept art, muted desaturated palette (soot-dark purplish brick, black-green painted iron, dull brass, cold white steam, pale yellow-green gaslight), dark fantasy, early industrial age, no electricity, no cars, no modern items, no text, no watermark."
declare -A P
P[cidade_iso]="High isometric view (about 30 degrees elevation) of a monumental dark fantasy industrial city built in three stacked levels on a steep slope: at the bottom narrow crowded streets of soot-darkened brick tenements and factory halls with sawtooth roofs, many tall slender brick chimneys breathing white steam, iron stairs and covered bridges climbing to a middle level of workshops, a market and a meeting hall with a clock, and far above a pale stone upper level of grand institutional buildings with copper domes. Black-painted iron gas lamps with pale yellow-green flames along the streets, a canal with an iron bridge. Pixel art game environment concept, clear silhouettes. $REF"
P[rua]="High isometric view of one street corner in the lower level of a dark fantasy industrial city: a four-storey brick tenement with tiny iron balconies and laundry lines, the corner of a factory hall with tall arched windows and a riveted black iron door, a steaming pipe running along the wall, black iron gas lamp with a pale yellow-green flame, worn cobblestones with puddles, posters pasted on the wall, a narrow iron staircase going up to the next level. Pixel art game environment concept, readable materials. $REF"
P[quarto]="High isometric cutaway view of a small rented workers' room in a dark fantasy industrial city: bare soot-stained brick walls, two narrow iron beds, a small coal stove with a kettle, one tall window with grimy glass showing chimneys outside, a wall gas lamp with a pale yellow-green flame, a wooden crate used as a table, work boots and a lunch tin, a rent notice nailed to the door. Pixel art game environment concept. $REF"
P[gente]="Character turnaround reference of two factory workers of a dark fantasy industrial city, a man and a woman, full body front, side and back views: short wool jackets over collarless shirts, canvas trousers, flat caps or a head scarf, a brass shift token on a cord around the neck, heavy work boots, oil stains, the woman with a canvas apron and rolled sleeves, tired straight posture. Realistic proportions. $REF"
IDS=("$@"); [ ${#IDS[@]} -eq 0 ] && IDS=(cidade_iso rua quarto gente)
OUT=docs/visual/caldris/referencias
mkdir -p "$OUT"
for id in "${IDS[@]}"; do
  out="$OUT/$id.png"
  [ -f "$OUT/$id.jpg" ] && { echo "já existe: $id"; continue; }
  json=$(dreamina-canvas node create image --format json --non-interactive --model seedream_5.5 --mode t2i \
    --ratio 4:3 --resolution 1.5K --title "F0-03 ref_$id" --prompt "${P[$id]}" --run --wait --credit-ceiling 35 2>&1)
  echo "$id: $json" >> "$OUT/../referencias.log"
  rid=$(echo "$json" | grep -o '"resourceId":"[^"]*"' | head -1 | cut -d'"' -f4)
  if [ -z "$rid" ]; then echo "FALHOU: $id"; echo "$json" | head -c 600; echo; continue; fi
  dreamina-canvas resource download "$rid" -o "$out" --format json > /dev/null && echo "ok: $id"
  [ -f "$out" ] && python -c "import sys,os;from PIL import Image;Image.open(sys.argv[1]).convert('RGB').save(sys.argv[2],quality=90);os.remove(sys.argv[1])" "$out" "$OUT/$id.jpg"
done
