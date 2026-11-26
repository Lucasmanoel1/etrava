#!/usr/bin/env bash
# Retratos do R8-01 (os 14 emprestados de Brasa-Velha e da caravana), mesmo caminho do M7 (retratos_m7.sh): Dreamina -> arte-bruta/retratos.
# A roupa segue as fichas do Blender (tools/blender/personagens/<id>.yaml): o sprite manda no retrato.
# Depois: gradlew importPortraits. Uso: bash tools/dreamina/retratos_r8.sh [id ...]
cd "$(dirname "$0")/../.."
STY="Style: 16-bit pixel art game portrait, chunky clearly visible square pixels, limited muted palette of ochre, rust, faded olive green, warm grey and dark browns, strong readable shapes, flat shading with two or three tones per color, dark outline, warm lantern light from the upper left. No text, no watermark, no frame."
TAIL="bust, three-quarter view, plain flat dark brown background. Dark fantasy decaying foundry town of soot-black brick and rusted iron, late medieval, no modern items."
declare -A D
D[ilda]="a broad short woman in her mid fifties, tavern keeper, medium skin, grey hair under a blue head scarf, red shirt with rolled sleeves, long leather apron, firm steady hands holding a wooden tray, the look of someone who tells you to sit down before asking your name"
D[teodoro]="a tall thin man of fifty-two, seller of funerals to living people, pale skin, neat trimmed black moustache, black short hair, tall black hat, long black coat over a white linen shirt, a ledger book held in front of him, solemn expression at the wrong moment"
D[quirino]="a man of forty-one, travelling map seller, medium skin, unshaven stubble, messy chestnut brown hair, olive coat with many pockets and a red kerchief at the neck, a leather map tube slung over one shoulder, a too-eager swearing smile"
D[dalva]="a tall lean young woman of twenty-three, blacksmith of the second furnace shift, pale skin, a long red-orange braid over her shoulder, red kerchief at the neck, grey shirt with rolled sleeves, long leather apron, thick leather gloves to the elbow, a short hammer swung in one hand, impatient restless look"
D[abdon]="a fat old man of sixty-six, furnace master who only talks about money, pale skin, thin grey hair, grey moustache, wine-red waistcoat with a golden watch chain over a white shirt with rolled sleeves, short leather apron, a heavy coin purse on his belt, thumbs hooked in the belt, appraising look"
D[silvana]="a thin straight-backed woman of sixty-six, furnace mistress, medium skin, long grey braid, white long-sleeved shirt with a black mourning band on the arm, brown leather apron, hands joined in front, speaks the names of the dead without lowering her voice, stern calm face"
D[tisa]="a lean young woman of twenty-six, porter, dark skin, black braid, a pale straw-coloured cloth tied over the lower half of her face, worn brown shirt with rolled sleeves, a heavy linen sack of salt on her back, leaning forward under the weight, glancing sideways, tells nobody any names"
D[vicente]="a broad satisfied man of thirty-eight, toll collector of the road guild, medium skin, short blond hair and short blond beard, brown leather jerkin with a brass-yellow sash across the chest over a grey shirt, thumb in belt, chest out, the smile of a man who has just eaten lunch"
D[rui]="a thin tired stooped man of thirty-one, toll collector of the road guild, pale skin, messy black hair under a drooping brown cap, black stubble, brown leather jerkin with a brass-yellow sash across the chest over a grey shirt, shoulders slumped, eyes cast down at the ground"
D[nono]="a ten year old boy, furnace helper, medium skin, messy dark chestnut brown hair, rust-red short-sleeved shirt stained with soot, curious wide open eyes, mouth about to ask a question, soot smudges on the shirt"
D[caravaneira]="a stout broad woman of forty-five, salt caravan leader, medium skin, grey hair pulled back under a pale straw-coloured headscarf, an indigo blue vest over a white linen shirt with rolled sleeves, a bundle strap across her shoulder, no hat, no cape, heavy practical look of someone who carries loads"
D[carroceiro]="a bent old man of fifty-two, cart driver, pale skin, short grey hair under a blue cap, olive green shirt with rolled sleeves, a coil of straw-coloured rope over one shoulder, hunched from years on the driver seat, weathered patient face"
D[guarda_caravana_a]="a broad-shouldered tall man of thirty-four, caravan guard, medium skin, short chestnut brown hair, padded off-white wool gambeson over a brown shirt, blue neckerchief, holding a spear upright beside him, alert stern expression, heavy build"
D[guarda_caravana_b]="a woman of twenty-eight, caravan guard, pale skin, red-orange hair pulled back in a bun, padded off-white wool gambeson over a brown shirt, blue neckerchief, holding a spear upright beside her, alert narrow-eyed expression, slim build"
IDS=("$@"); [ ${#IDS[@]} -eq 0 ] && IDS=("${!D[@]}")
for id in "${IDS[@]}"; do
  out="arte-bruta/retratos/$id.png"
  [ -f "$out" ] && { echo "já existe: $id"; continue; }
  json=$(dreamina-canvas node create image --format json --non-interactive --model seedream_5.5 --mode t2i \
    --ratio 3:4 --resolution 1.5K --title "retrato $id" --prompt "Portrait of ${D[$id]}, $TAIL $STY" \
    --run --wait --credit-ceiling 35 2>&1)
  echo "$id: $json" >> arte-bruta/retratos_r8.log
  res=$(echo "$json" | grep -o '"resourceId":"[^"]*"' | head -1 | cut -d'"' -f4)
  if [ -z "$res" ]; then echo "FALHOU: $id"; echo "$json" | head -c 400; echo; continue; fi
  dreamina-canvas resource download "$res" -o "$out" --format json > /dev/null && echo "ok: $id"
done
