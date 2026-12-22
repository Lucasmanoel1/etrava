#!/usr/bin/env bash
# Etapa 8 da demo: os retratos que faltam em Fornal (os 11 do elenco e o operário), com os prompts de
# docs/arte/retratos-prompts.md (o bloco ``` de cada seção "### <id>" ou "## <id>").
# Uso: bash tools/dreamina/retratos_fornal.sh [id ...]; depois gradlew :tools:importPortraits.
cd "$(dirname "$0")/../.."
IDS="${*:-operario fn_colega fn_gerst fn_jonas fn_emil fn_lom fn_ruhl fn_varn fn_adal fn_trenk fn_ambulante fn_supervisor}"
prompt() {
  awk -v id="$1" '
    /^##+ / { sec = ($2 == id) }
    sec && /^```/ { if (inb) exit; inb = 1; next }
    sec && inb { printf "%s ", $0 }' docs/arte/retratos-prompts.md
}
mkdir -p arte-bruta/retratos
for i in $IDS; do
  out="arte-bruta/retratos/$i.png"
  [ -f "$out" ] && { echo "já existe: $i"; continue; }
  p=$(prompt "$i")
  [ -z "$p" ] && { echo "SEM PROMPT: $i"; continue; }
  json=$(dreamina-canvas node create image --format json --non-interactive --model seedream_5.5 --mode t2i \
    --ratio 3:4 --resolution 1.5K --title "retrato $i" --prompt "$p" \
    --run --wait --credit-ceiling 35 2>&1)
  res=$(echo "$json" | grep -o '"resourceId":"[^"]*"' | head -1 | cut -d'"' -f4)
  if [ -z "$res" ]; then echo "FALHOU: $i"; echo "$json" | head -c 500; echo; continue; fi
  dreamina-canvas resource download "$res" -o "$out" --format json > /dev/null && echo "ok: $i"
done
