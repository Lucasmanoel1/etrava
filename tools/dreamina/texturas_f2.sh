#!/usr/bin/env bash
# F2-01: texturas de material de Caldris (Fornal) na Dreamina (canvas "ETRAVA arte"), t2i com Seedream 5.5.
# Só matéria-prima de luminância: o funil (gradlew :tools:importTextures) guarda o valor, nunca a cor;
# a cor sai das rampas `tijolo_caldris`, `ferro_pintado` e a calçada da paleta. Nada daqui vira sprite.
# Originais em arte-bruta/texturas (fora do git). Teto do cartão: 90 créditos (30 por imagem).
# Uso: bash tools/dreamina/texturas_f2.sh [tijolo_caldris|paralelepipedo|ferro_rebite ...]
cd "$(dirname "$0")/../.."
TEX="seamless tileable texture, top-down orthographic view, flat even lighting, no shadows, no perspective, no objects, fills the whole frame edge to edge, muted desaturated colors, no text, no watermark."
declare -A P
P[tijolo_caldris]="Cold sooty brick wall texture seen straight on, running bond, small narrow factory bricks, soot-blackened with grime streaks running down from the top, thin recessed mortar joints, a few cracked and chipped bricks, dark desaturated grey-plum, not red. $TEX"
P[paralelepipedo]="Old cobblestone street texture seen from above, rounded granite setts in tight irregular rows, dark gaps between stones, worn smooth, a few darker wet patches, soot and grime. Dark grey. $TEX"
P[ferro_rebite]="Painted cast-iron plate texture seen straight on, riveted overlapping panels with rows of round domed rivets, thin seams, chipped paint exposing dull metal at the edges, light grime. Near black with dull grey-green tint. $TEX"
IDS=("$@"); [ ${#IDS[@]} -eq 0 ] && IDS=(tijolo_caldris paralelepipedo ferro_rebite)
mkdir -p arte-bruta/texturas
gasto=0
for id in "${IDS[@]}"; do
  out="arte-bruta/texturas/$id.png"
  [ -f "$out" ] && { echo "já existe: $id"; continue; }
  json=$(dreamina-canvas node create image --format json --non-interactive --model seedream_5.5 --mode t2i \
    --ratio 1:1 --resolution 1.5K --title "F2 tex_$id" --prompt "${P[$id]}" --run --wait --credit-ceiling 30 2>&1)
  rid=$(echo "$json" | grep -o '"resourceId":"[^"]*"' | head -1 | cut -d'"' -f4)
  if [ -z "$rid" ]; then echo "FALHOU: $id"; echo "$json" | head -c 400; echo; continue; fi
  dreamina-canvas resource download "$rid" -o "$out" --format json > /dev/null && { echo "ok: $id"; gasto=$((gasto + 30)); }
done
echo "gasto estimado nesta rodada: $gasto créditos"
