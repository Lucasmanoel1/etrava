#!/usr/bin/env bash
# R2-01: texturas de material de Brasa-Velha na Dreamina (canvas "ETRAVA arte"), t2i com Seedream 5.5.
# Só matéria-prima de luminância: o funil (gradlew :tools:importTextures) guarda o valor, nunca a cor;
# a cor sai das rampas `tijolo`, `chapa` e `escoria` da paleta. Nada daqui vira sprite.
# Originais em arte-bruta/texturas (fora do git). Teto do cartão: 150 créditos (35 por imagem).
# Uso: bash tools/dreamina/texturas_r2.sh [tijolo|chapa|escoria ...]
cd "$(dirname "$0")/../.."
TEX="seamless tileable texture, top-down orthographic view, flat even lighting, no shadows, no perspective, no objects, fills the whole frame edge to edge, muted desaturated colors, no text, no watermark."
declare -A P
P[tijolo]="Old fired brick wall texture seen straight on, running bond with staggered courses, uneven hand-made bricks of slightly different sizes, some bricks overfired almost black, worn crumbling corners, thick dark recessed mortar joints, soot stains. Dark red-brown. $TEX"
P[chapa]="Old corrugated iron roofing sheet texture seen straight on, parallel vertical corrugation waves evenly spaced across the whole frame, overlapping patched panels with rivet lines, heavy rust patches and thin rust streaks running down, dents. Dull grey and rust brown. $TEX"
P[escoria]="Packed foundry slag ground texture seen from above, crushed black glassy slag clinker in small lumps of 1 to 3 centimeters, trodden flat, a few glassy chips, dust and ash between the lumps. Near black with dark olive tints. $TEX"
IDS=("$@"); [ ${#IDS[@]} -eq 0 ] && IDS=(tijolo chapa escoria)
mkdir -p arte-bruta/texturas
gasto=0
for id in "${IDS[@]}"; do
  out="arte-bruta/texturas/$id.png"
  [ -f "$out" ] && { echo "já existe: $id"; continue; }
  json=$(dreamina-canvas node create image --format json --non-interactive --model seedream_5.5 --mode t2i \
    --ratio 1:1 --resolution 1.5K --title "R2 tex_$id" --prompt "${P[$id]}" --run --wait --credit-ceiling 35 2>&1)
  rid=$(echo "$json" | grep -o '"resourceId":"[^"]*"' | head -1 | cut -d'"' -f4)
  if [ -z "$rid" ]; then echo "FALHOU: $id"; echo "$json" | head -c 400; echo; continue; fi
  dreamina-canvas resource download "$rid" -o "$out" --format json > /dev/null && { echo "ok: $id"; gasto=$((gasto + 30)); }
done
echo "gasto estimado nesta rodada: $gasto créditos"
