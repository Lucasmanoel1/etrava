#!/usr/bin/env bash
# Retratos de quem atende na Rua das Lanternas (D-242), mesmo caminho dos de Fornal. Roupa e idade seguem o corpo do mapa.
# Uso: bash tools/dreamina/retratos_lanternas.sh [id ...]; depois gradlew :tools:importPortraits.
cd "$(dirname "$0")/../.."
STY="16-bit pixel art game character portrait, chunky clearly visible square pixels, limited muted palette (soot black, dark brick red, cold grey, dark painted-iron green, dull brass), flat shading with two or three tones per color, dark outline. Bust in three-quarter view, head and shoulders down to the chest, centered, with empty margin around the head."
TAIL="Greenish gaslight from the upper left, deep shadows on the right side of the face. Dark fantasy, late 19th-century industrial feel, no modern items. No text, no watermark, no frame, no signature. Vertical 3:4 aspect ratio."
declare -A D
D[baltasar_azambuja]="An old man of 66, a pawnbroker. Pale skin, thin white hair, short white beard, small round glasses, a brass loupe hanging from his neck, dark worn coat over a grey waistcoat. Dry patient look. Background: blurred shop shelves with clocks."
D[cosme_rapp]="A man of 43, a barber. Pale skin, dark hair combed flat with oil, sharp thin moustache, dark waistcoat over a shirt with rolled sleeves, a white towel on the shoulder, a closed razor in the breast pocket. Too friendly smile. Background: blurred barbershop mirror."
D[dita_holm]="A tired woman of 45, keeper of a cheap boarding house. Pale skin, brown hair under a plain headscarf, dark circles under the eyes, grey wool shawl over a high-necked linen blouse, holding a candlestick. Background: blurred row of iron beds."
D[gerda_stamm]="A sturdy woman of 60, attendant of public baths. Pale ruddy skin, grey hair in a bun, strong jaw, bossy amused look, brown wool shawl over a high-necked blouse and a canvas apron, a big key on a cord. Background: blurred green tiles and steam."
D[celeste_moura]="A dignified woman of 58, owner of an evening house. Pale skin, grey hair pinned up with a dark comb, dark wine-red high-collared dress buttoned to the neck, black lace shawl, a pearl earring. Calm eyes that count everything. Background: blurred closed curtains and a piano."
D[aurelio_fink]="A thin man of 50, a variety theatre host. Pale powdered face, dark hair, waxed moustache, worn black tailcoat, crooked bow tie, dented top hat. Theatrical smile with sad eyes. Background: blurred stage curtain and gas footlights."
D[davi_roth]="A strong quiet man of 34, a prize fighter. Pale skin, cropped dark hair, broken nose, old scar on the brow, the left ear half missing and long healed, dark buttoned waistcoat over a thick shirt, cloth wraps on the hands. Gentle tired eyes. Background: blurred ring ropes and gaslight."
D[lidia_reck]="A woman of 31 with dark skin and black hair pinned up, plain high-necked linen blouse and a dark blue wool shawl, fully covered. Amused tired eyes, one eyebrow slightly raised, small closed smile. Background: blurred sofa and green lamp."
um() {
  out="arte-bruta/retratos/$1.png"
  [ -f "$out" ] && { echo "já existe: $1"; return 0; }
  json=$(dreamina-canvas node create image --format json --non-interactive --model seedream_5.5 --mode t2i \
    --ratio 3:4 --resolution 1.5K --title "retrato $1" --prompt "$STY ${D[$1]} $TAIL" --run --wait --credit-ceiling 35 2>&1)
  res=$(echo "$json" | grep -o '"resourceId":"[^"]*"' | head -1 | cut -d'"' -f4)
  if [ -z "$res" ]; then echo "FALHOU: $1"; echo "$json" | head -c 500; echo; return 1; fi
  dreamina-canvas resource download "$res" -o "$out" --format json > /dev/null && echo "ok: $1"
}
# o primeiro sozinho: se faltar crédito, para ali; os outros, três por vez
ids=(${@:-baltasar_azambuja cosme_rapp dita_holm gerda_stamm celeste_moura aurelio_fink davi_roth lidia_reck})
um "${ids[0]}" || exit 1
for ((i = 1; i < ${#ids[@]}; i += 3)); do for id in "${ids[@]:i:3}"; do um "$id" & done; wait; done
